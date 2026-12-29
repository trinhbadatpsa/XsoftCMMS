import http from "node:http";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  RBAC_MATRIX,
  ROLE_META,
  RBAC_ACTION_REQUIREMENTS,
  ADMIN_PORTAL_ROLES,
  OPS_PORTAL_ROLES,
  FINANCE_COMPLIANCE_STATUSES,
  allowedModulesFor,
  canExecuteAction,
  canPerformWorkflowStep,
} from "./rbac-policy.mjs";
import { cloneInitialTrees, cloneTreeById } from "./workflow-data.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.resolve(__dirname, "public");

const CSP_DEFAULT =
  "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; media-src 'self'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'";
const CSP_ADMIN =
  "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; media-src 'self'; connect-src 'self' https://firestore.googleapis.com https://identitytoolkit.googleapis.com; manifest-src 'self'; worker-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'";

const MIME_TYPES = Object.freeze({
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".mjs": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".jpg": "image/jpeg",
});

const BRUTE_FORCE_MAX_FAILURES = 10;
const BRUTE_FORCE_WINDOW_MS = 15 * 60 * 1000;
const SESSION_MAX_AGE_SECONDS = 28800; // 8 hours
const GENESIS_HASH = "0".repeat(64);

function sha256Hex(input) {
  return crypto.createHash("sha256").update(input).digest("hex");
}

function safeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

export function hashPassword(password, salt = crypto.randomBytes(16).toString("hex")) {
  const derived = crypto.scryptSync(String(password), salt, 32).toString("hex");
  return `${salt}:${derived}`;
}

export function verifyPassword(password, storedHash) {
  if (typeof storedHash !== "string" || !storedHash.includes(":")) return false;
  const [salt, expectedHex] = storedHash.split(":");
  if (!salt || !expectedHex) return false;
  const actualHex = crypto.scryptSync(String(password), salt, 32).toString("hex");
  return safeEqualHex(actualHex, expectedHex);
}

function parseCookies(cookieHeader) {
  const out = {};
  if (!cookieHeader) return out;
  for (const part of cookieHeader.split(";")) {
    const idx = part.indexOf("=");
    if (idx <= 0) continue;
    const key = part.slice(0, idx).trim();
    const val = part.slice(idx + 1).trim();
    out[key] = decodeURIComponent(val);
  }
  return out;
}

function applySecurityHeaders(res, pathname) {
  const isAdmin = pathname === "/admin" || pathname.startsWith("/admin/");
  res.setHeader("Content-Security-Policy", isAdmin ? CSP_ADMIN : CSP_DEFAULT);
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("X-Frame-Options", "DENY");
  res.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
  res.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
  if (
    pathname.startsWith("/api/") ||
    pathname.startsWith("/admin/api/") ||
    pathname.startsWith("/ops/api/")
  ) {
    res.setHeader("Cache-Control", "no-store");
  }
}

function sendJson(res, status, payload, extraHeaders = {}) {
  for (const [k, v] of Object.entries(extraHeaders)) {
    res.setHeader(k, v);
  }
  const body = JSON.stringify(payload);
  res.statusCode = status;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.setHeader("Content-Length", Buffer.byteLength(body));
  res.end(body);
}

function readJsonBody(req, limitBytes = 64 * 1024) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > limitBytes) {
        reject(Object.assign(new Error("PAYLOAD_TOO_LARGE"), { status: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      const raw = Buffer.concat(chunks).toString("utf8").trim();
      if (!raw) {
        resolve({});
        return;
      }
      try {
        const parsed = JSON.parse(raw);
        if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
          reject(Object.assign(new Error("INVALID_JSON_OBJECT"), { status: 400 }));
          return;
        }
        resolve(parsed);
      } catch {
        reject(Object.assign(new Error("MALFORMED_JSON"), { status: 400 }));
      }
    });
    req.on("error", reject);
  });
}

function loadAccountsFromEnv() {
  const raw = process.env.XSOFT_ACCOUNTS_JSON;
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function createAppServer(options = {}) {
  const csrfSecret =
    options.csrfSecret ||
    process.env.XSOFT_CSRF_SECRET ||
    crypto.randomBytes(32).toString("hex");

  const accounts = options.accounts || loadAccountsFromEnv();
  const accountsByEmail = new Map(
    accounts.map((acc) => [String(acc.email).toLowerCase(), acc])
  );

  // Isolated session realms
  const bearerSessions = new Map(); // token -> { uid, email, role, expiresAt }
  const adminSessions = new Map();  // sid -> { uid, email, role, expiresAt }
  const opsSessions = new Map();    // sid -> { uid, email, role, expiresAt }

  // Brute-force IP limiter
  const loginFailures = new Map(); // ip -> { count, lockedUntil }

  // Mutable workflow state in memory (resettable to canonical trees)
  let workflowTrees = cloneInitialTrees();

  // Immutable append-only audit logs with SHA-256 hash chain
  const opsAuditLog = [];
  const webRbacAudit = [];

  // Sample compliance items for /admin/compliance RBAC testing
  const complianceItems = [
    {
      id: "cmp-iso-55001",
      title: "Hồ sơ bảo trì định kỳ Chiller theo ISO 55001",
      status: "OPEN",
      updatedBy: "system",
      updatedAt: new Date().toISOString(),
    },
    {
      id: "cmp-ptw-q4",
      title: "Đối soát vật tư & chứng từ PTW quý IV",
      status: "IN_PROGRESS",
      updatedBy: "system",
      updatedAt: new Date().toISOString(),
    },
  ];

  function createCsrfToken(nonce = crypto.randomBytes(16).toString("hex")) {
    const sig = crypto.createHmac("sha256", csrfSecret).update(nonce).digest("hex");
    return `${nonce}.${sig}`;
  }

  function verifyCsrfToken(token) {
    if (typeof token !== "string") return false;
    const dotIdx = token.indexOf(".");
    if (dotIdx <= 0) return false;
    const nonce = token.slice(0, dotIdx);
    const sig = token.slice(dotIdx + 1);
    if (!nonce || !sig) return false;
    const expected = crypto.createHmac("sha256", csrfSecret).update(nonce).digest("hex");
    return safeEqualHex(sig, expected);
  }

  function appendAudit(logList, { actor, actorRole, action, target, details = {} }) {
    const beforeHash = logList.length > 0 ? logList[logList.length - 1].after_hash : GENESIS_HASH;
    const timestamp = new Date().toISOString();
    const recordCore = { actor, actorRole, action, target, timestamp, before_hash: beforeHash, details };
    const afterHash = sha256Hex(JSON.stringify(recordCore));
    const entry = {
      id: `aud-${logList.length + 1}`,
      actor,
      actorRole,
      action,
      target,
      timestamp,
      before_hash: beforeHash,
      after_hash: afterHash,
      details,
    };
    logList.push(Object.freeze(entry));
    return entry;
  }

  function getClientIp(req) {
    const forwarded = req.headers["x-forwarded-for"];
    if (typeof forwarded === "string" && forwarded.trim()) {
      return forwarded.split(",")[0].trim();
    }
    return req.socket?.remoteAddress || "unknown";
  }

  function checkIpLocked(ip) {
    const rec = loginFailures.get(ip);
    if (!rec) return false;
    if (rec.lockedUntil && Date.now() < rec.lockedUntil) return true;
    if (rec.lockedUntil && Date.now() >= rec.lockedUntil) {
      loginFailures.delete(ip);
      return false;
    }
    return false;
  }

  function recordLoginFailure(ip) {
    const prev = loginFailures.get(ip) || { count: 0, lockedUntil: 0 };
    const count = prev.count + 1;
    const lockedUntil = count > BRUTE_FORCE_MAX_FAILURES ? Date.now() + BRUTE_FORCE_WINDOW_MS : 0;
    loginFailures.set(ip, { count, lockedUntil });
    return { count, locked: lockedUntil > 0 };
  }

  function clearLoginFailures(ip) {
    loginFailures.delete(ip);
  }

  function readBearerSession(req) {
    const authHeader = req.headers.authorization || "";
    if (!authHeader.startsWith("Bearer ")) return null;
    const token = authHeader.slice(7).trim();
    const session = bearerSessions.get(token);
    if (!session) return null;
    if (Date.now() > session.expiresAt) {
      bearerSessions.delete(token);
      return null;
    }
    return session;
  }

  function readRealmCookieSession(req, cookieName, store) {
    const cookies = parseCookies(req.headers.cookie);
    const sid = cookies[cookieName];
    if (!sid) return null;
    const session = store.get(sid);
    if (!session) return null;
    if (Date.now() > session.expiresAt) {
      store.delete(sid);
      return null;
    }
    return session;
  }

  function issueBearerSession(account) {
    const token = crypto.randomBytes(24).toString("hex");
    const session = {
      uid: account.uid,
      email: account.email,
      role: account.role,
      expiresAt: Date.now() + SESSION_MAX_AGE_SECONDS * 1000,
    };
    bearerSessions.set(token, session);
    return { token, session };
  }

  function issueCookieHeader(name, value, pathScope) {
    return `${name}=${encodeURIComponent(value)}; Path=${pathScope}; HttpOnly; SameSite=Strict; Max-Age=${SESSION_MAX_AGE_SECONDS}`;
  }

  function authenticateAccount(email, password) {
    const acc = accountsByEmail.get(String(email || "").trim().toLowerCase());
    if (!acc) return null;
    if (!verifyPassword(password, acc.passwordHash)) return null;
    return acc;
  }

  function handleStatic(req, res, pathname) {
    const rel = pathname === "/" || pathname === "/admin" || pathname === "/ops"
      ? "index.html"
      : pathname.replace(/^\/+/, "");
    const resolvedPath = path.resolve(PUBLIC_DIR, rel);
    if (!resolvedPath.startsWith(PUBLIC_DIR + path.sep)) {
      sendJson(res, 403, { error: "FORBIDDEN_PATH" });
      return;
    }
    if (!fs.existsSync(resolvedPath) || !fs.statSync(resolvedPath).isFile()) {
      sendJson(res, 404, { error: "NOT_FOUND" });
      return;
    }
    const ext = path.extname(resolvedPath).toLowerCase();
    const contentType = MIME_TYPES[ext] || "application/octet-stream";
    const data = fs.readFileSync(resolvedPath);
    res.statusCode = 200;
    res.setHeader("Content-Type", contentType);
    res.setHeader("Content-Length", data.length);
    res.end(data);
  }

  const server = http.createServer(async (req, res) => {
    const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
    const pathname = url.pathname;
    const method = (req.method || "GET").toUpperCase();

    applySecurityHeaders(res, pathname);

    try {
      // Public CSRF token bootstrap
      if (method === "GET" && pathname === "/api/auth/csrf") {
        sendJson(res, 200, { csrfToken: createCsrfToken() });
        return;
      }

      // Public workflow metadata (read-only)
      if (method === "GET" && pathname === "/api/workflows") {
        sendJson(res, 200, {
          trees: workflowTrees,
          rbacMatrix: RBAC_MATRIX,
          roleMeta: ROLE_META,
        });
        return;
      }

      // Bearer console login (used by API clients and automated tests)
      if (method === "POST" && pathname === "/api/auth/login") {
        const ip = getClientIp(req);
        if (checkIpLocked(ip)) {
          sendJson(res, 429, { error: "IP_TEMP_LOCKED", retryAfterSeconds: 900 });
          return;
        }
        const body = await readJsonBody(req);
        const acc = authenticateAccount(body.email, body.password);
        if (!acc) {
          const failure = recordLoginFailure(ip);
          appendAudit(webRbacAudit, {
            actor: String(body.email || "unknown"),
            actorRole: "UNAUTHENTICATED",
            action: "CONSOLE_LOGIN_FAILED",
            target: "/api/auth/login",
            details: { ip, failCount: failure.count },
          });
          sendJson(res, failure.locked ? 429 : 401, {
            error: failure.locked ? "IP_TEMP_LOCKED" : "INVALID_CREDENTIALS",
          });
          return;
        }
        clearLoginFailures(ip);
        const { token, session } = issueBearerSession(acc);
        const csrfToken = createCsrfToken();
        appendAudit(webRbacAudit, {
          actor: session.uid,
          actorRole: session.role,
          action: "CONSOLE_LOGIN_OK",
          target: "/api/auth/login",
        });
        sendJson(res, 200, {
          token,
          csrfToken,
          user: { uid: session.uid, email: session.email, role: session.role },
        });
        return;
      }

      // /admin isolated session realm login
      if (method === "POST" && pathname === "/admin/api/login") {
        const ip = getClientIp(req);
        if (checkIpLocked(ip)) {
          sendJson(res, 429, { error: "IP_TEMP_LOCKED", retryAfterSeconds: 900 });
          return;
        }
        const body = await readJsonBody(req);
        const acc = authenticateAccount(body.email, body.password);
        if (!acc) {
          const failure = recordLoginFailure(ip);
          sendJson(res, failure.locked ? 429 : 401, {
            error: failure.locked ? "IP_TEMP_LOCKED" : "INVALID_CREDENTIALS",
          });
          return;
        }
        clearLoginFailures(ip);
        if (!ADMIN_PORTAL_ROLES.includes(acc.role)) {
          appendAudit(opsAuditLog, {
            actor: acc.uid,
            actorRole: acc.role,
            action: "ADMIN_PORTAL_DENIED",
            target: "/admin/api/login",
          });
          sendJson(res, 403, { error: "ADMIN_PORTAL_ROLE_DENIED" });
          return;
        }
        const sid = crypto.randomBytes(24).toString("hex");
        adminSessions.set(sid, {
          uid: acc.uid,
          email: acc.email,
          role: acc.role,
          expiresAt: Date.now() + SESSION_MAX_AGE_SECONDS * 1000,
        });
        appendAudit(opsAuditLog, {
          actor: acc.uid,
          actorRole: acc.role,
          action: "ADMIN_PORTAL_LOGIN",
          target: "/admin",
        });
        sendJson(
          res,
          200,
          { csrfToken: createCsrfToken(), role: acc.role, realm: "admin" },
          { "Set-Cookie": issueCookieHeader("xsoft_admin_sid", sid, "/admin") }
        );
        return;
      }

      // /ops isolated session realm login
      if (method === "POST" && pathname === "/ops/api/login") {
        const ip = getClientIp(req);
        if (checkIpLocked(ip)) {
          sendJson(res, 429, { error: "IP_TEMP_LOCKED", retryAfterSeconds: 900 });
          return;
        }
        const body = await readJsonBody(req);
        const acc = authenticateAccount(body.email, body.password);
        if (!acc) {
          const failure = recordLoginFailure(ip);
          sendJson(res, failure.locked ? 429 : 401, {
            error: failure.locked ? "IP_TEMP_LOCKED" : "INVALID_CREDENTIALS",
          });
          return;
        }
        clearLoginFailures(ip);
        if (!OPS_PORTAL_ROLES.includes(acc.role)) {
          appendAudit(opsAuditLog, {
            actor: acc.uid,
            actorRole: acc.role,
            action: "OPS_PORTAL_DENIED",
            target: "/ops/api/login",
          });
          sendJson(res, 403, { error: "OPS_PORTAL_ROLE_DENIED" });
          return;
        }
        const sid = crypto.randomBytes(24).toString("hex");
        opsSessions.set(sid, {
          uid: acc.uid,
          email: acc.email,
          role: acc.role,
          expiresAt: Date.now() + SESSION_MAX_AGE_SECONDS * 1000,
        });
        appendAudit(opsAuditLog, {
          actor: acc.uid,
          actorRole: acc.role,
          action: "OPS_PORTAL_LOGIN",
          target: "/ops",
        });
        sendJson(
          res,
          200,
          { csrfToken: createCsrfToken(), role: acc.role, realm: "ops" },
          { "Set-Cookie": issueCookieHeader("xsoft_ops_sid", sid, "/ops") }
        );
        return;
      }

      // CSRF Guard on all other mutating requests (POST / PATCH / DELETE)
      if (method === "POST" || method === "PATCH" || method === "DELETE") {
        const csrfHeader = req.headers["x-csrf-token"];
        if (!verifyCsrfToken(csrfHeader)) {
          sendJson(res, 403, { error: "INVALID_CSRF_TOKEN" });
          return;
        }
      }

      // Admin portal isolated routes
      if (pathname.startsWith("/admin/api/")) {
        const session = readRealmCookieSession(req, "xsoft_admin_sid", adminSessions);
        if (!session) {
          sendJson(res, 401, { error: "UNAUTHENTICATED_ADMIN_REALM" });
          return;
        }
        if (method === "GET" && pathname === "/admin/api/me") {
          sendJson(res, 200, { uid: session.uid, role: session.role, realm: "admin" });
          return;
        }
        if (method === "GET" && pathname === "/admin/api/compliance") {
          sendJson(res, 200, { items: complianceItems });
          return;
        }
        if (method === "PATCH" && pathname.startsWith("/admin/api/compliance/")) {
          const id = pathname.slice("/admin/api/compliance/".length);
          const item = complianceItems.find((c) => c.id === id);
          if (!item) {
            sendJson(res, 404, { error: "COMPLIANCE_ITEM_NOT_FOUND" });
            return;
          }
          const body = await readJsonBody(req);
          const nextStatus = String(body.status || "").toUpperCase();
          if (session.role === "FINANCE" && !FINANCE_COMPLIANCE_STATUSES.includes(nextStatus)) {
            appendAudit(opsAuditLog, {
              actor: session.uid,
              actorRole: session.role,
              action: "COMPLIANCE_STATUS_DENIED",
              target: id,
              details: { requestedStatus: nextStatus },
            });
            sendJson(res, 403, { error: "FINANCE_ONLY_IN_PROGRESS_OR_SUBMITTED" });
            return;
          }
          if (session.role !== "ADMIN" && session.role !== "FINANCE") {
            sendJson(res, 403, { error: "COMPLIANCE_WRITE_DENIED" });
            return;
          }
          const prevStatus = item.status;
          item.status = nextStatus || prevStatus;
          item.updatedBy = session.uid;
          item.updatedAt = new Date().toISOString();
          appendAudit(opsAuditLog, {
            actor: session.uid,
            actorRole: session.role,
            action: "COMPLIANCE_STATUS_UPDATED",
            target: id,
            details: { prevStatus, nextStatus: item.status },
          });
          sendJson(res, 200, { item });
          return;
        }
        if (method === "GET" && pathname === "/admin/api/audit") {
          sendJson(res, 200, { entries: opsAuditLog });
          return;
        }
        sendJson(res, 404, { error: "NOT_FOUND" });
        return;
      }

      // Ops portal isolated routes
      if (pathname.startsWith("/ops/api/")) {
        const session = readRealmCookieSession(req, "xsoft_ops_sid", opsSessions);
        if (!session) {
          sendJson(res, 401, { error: "UNAUTHENTICATED_OPS_REALM" });
          return;
        }
        if (!OPS_PORTAL_ROLES.includes(session.role)) {
          sendJson(res, 403, { error: "OPS_PORTAL_ROLE_DENIED" });
          return;
        }
        if (method === "GET" && pathname === "/ops/api/me") {
          sendJson(res, 200, { uid: session.uid, role: session.role, realm: "ops" });
          return;
        }
        if (method === "GET" && pathname === "/ops/api/audit") {
          sendJson(res, 200, { entries: opsAuditLog });
          return;
        }
        sendJson(res, 404, { error: "NOT_FOUND" });
        return;
      }

      // Bearer Console RBAC info
      if (method === "GET" && pathname === "/api/rbac/console") {
        const session = readBearerSession(req);
        if (!session) {
          sendJson(res, 401, { error: "UNAUTHENTICATED" });
          return;
        }
        sendJson(res, 200, {
          role: session.role,
          allowedModules: allowedModulesFor(session.role),
          roleMeta: ROLE_META,
          rbacActionRequirements: RBAC_ACTION_REQUIREMENTS,
        });
        return;
      }

      // Bearer Console RBAC & Tools execution
      if (method === "POST" && (pathname === "/api/rbac/execute" || pathname === "/api/tools/execute")) {
        const session = readBearerSession(req);
        if (!session) {
          sendJson(res, 401, { error: "UNAUTHENTICATED" });
          return;
        }
        const body = await readJsonBody(req);
        const action = String(body.action || "");
        const check = canExecuteAction(session.role, action);
        if (!check.allowed) {
          appendAudit(webRbacAudit, {
            actor: session.uid,
            actorRole: session.role,
            action: `DENIED_${action}`,
            target: pathname,
            details: { reason: check.reason },
          });
          sendJson(res, check.status, { error: check.reason, action });
          return;
        }
        const auditEntry = appendAudit(webRbacAudit, {
          actor: session.uid,
          actorRole: session.role,
          action,
          target: String(body.target || pathname),
          details: { module: check.requiredModule },
        });
        sendJson(res, 200, { ok: true, action, module: check.requiredModule, auditEntry });
        return;
      }

      // Workflow action endpoint (double-check RBAC_MATRIX + node.allowedRoles)
      if (method === "POST" && pathname === "/api/workflows/action") {
        const session = readBearerSession(req);
        if (!session) {
          sendJson(res, 401, { error: "UNAUTHENTICATED" });
          return;
        }
        const body = await readJsonBody(req);
        const treeId = String(body.treeId || "");
        const nodeId = String(body.nodeId || "");
        const decision = String(body.decision || "");
        const comment = String(body.comment || "").slice(0, 500);

        if (!["approve", "reject", "reset"].includes(decision)) {
          sendJson(res, 400, { error: "INVALID_DECISION" });
          return;
        }

        const treeIndex = workflowTrees.findIndex((t) => t.id === treeId);
        if (treeIndex < 0) {
          sendJson(res, 404, { error: "TREE_NOT_FOUND" });
          return;
        }
        const tree = workflowTrees[treeIndex];
        const node = tree.nodes.find((n) => n.id === nodeId);
        if (!node) {
          sendJson(res, 404, { error: "NODE_NOT_FOUND" });
          return;
        }

        // Mandatory DOUBLE check: RBAC_MATRIX[role].includes(node.requiredModule) && node.allowedRoles.includes(role)
        if (!canPerformWorkflowStep(session.role, node)) {
          appendAudit(webRbacAudit, {
            actor: session.uid,
            actorRole: session.role,
            action: `WORKFLOW_DENIED_${decision.toUpperCase()}`,
            target: `${treeId}/${nodeId}`,
            details: { requiredModule: node.requiredModule, allowedRoles: node.allowedRoles },
          });
          sendJson(res, 403, { error: "RBAC_DENIED", requiredModule: node.requiredModule });
          return;
        }

        if (decision === "reset") {
          const fresh = cloneTreeById(treeId);
          workflowTrees[treeIndex] = fresh;
          const auditEntry = appendAudit(opsAuditLog, {
            actor: session.uid,
            actorRole: session.role,
            action: "WORKFLOW_RESET",
            target: `${treeId}/${nodeId}`,
            details: { comment },
          });
          sendJson(res, 200, { ok: true, tree: fresh, auditEntry });
          return;
        }

        if (comment) {
          node.comments = (node.comments || 0) + 1;
        }

        if (decision === "approve") {
          node.type = "completed";
          for (const edge of tree.edges) {
            if (edge.from !== node.id) continue;
            const target = tree.nodes.find((n) => n.id === edge.to);
            if (!target) continue;
            if (target.type !== "cancel" && target.type !== "finish") {
              target.type = "active";
              edge.style = "solid-green";
            } else if (target.type === "finish") {
              edge.style = "solid-green";
            }
          }
        } else if (decision === "reject") {
          node.type = "cancel";
          for (const edge of tree.edges) {
            if (edge.from !== node.id) continue;
            const target = tree.nodes.find((n) => n.id === edge.to);
            if (!target) continue;
            if (target.type === "cancel" || /cancel|reject|retrain|suspend|internal/i.test(target.id)) {
              target.type = "active";
            }
          }
        }

        const auditEntry = appendAudit(opsAuditLog, {
          actor: session.uid,
          actorRole: session.role,
          action: `WORKFLOW_${decision.toUpperCase()}`,
          target: `${treeId}/${nodeId}`,
          details: { comment, nextStatus: node.type },
        });
        sendJson(res, 200, { ok: true, tree, auditEntry });
        return;
      }

      if (method === "GET") {
        handleStatic(req, res, pathname);
        return;
      }

      sendJson(res, 405, { error: "METHOD_NOT_ALLOWED" });
    } catch (err) {
      sendJson(res, err.status || 500, { error: err.message || "INTERNAL_ERROR" });
    }
  });

  return {
    server,
    getOpsAuditLog: () => [...opsAuditLog],
    getWebRbacAudit: () => [...webRbacAudit],
    resetState: () => {
      workflowTrees = cloneInitialTrees();
      loginFailures.clear();
    },
  };
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isMain) {
  const port = Number(process.env.PORT || 8090);
  const { server } = createAppServer();
  server.listen(port, "127.0.0.1", () => {
    console.log(`Xsoft CMMS Zero-Trust Workflow Server listening on http://127.0.0.1:${port}`);
  });
}
