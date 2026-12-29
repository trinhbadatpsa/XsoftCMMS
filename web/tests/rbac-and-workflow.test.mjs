import { test, before, after } from "node:test";
import assert from "node:assert/strict";
import { createAppServer, hashPassword } from "../server.mjs";
import { evaluateAdminRbacAccess } from "../../functions/rbac-guard.mjs";
import { provisionAdminClaim } from "../../scripts/set-admin-claim.mjs";
import { RBAC_ROLES, RBAC_MATRIX } from "../rbac-policy.mjs";

const TEST_ACCOUNTS = [
  { uid: "u-admin", email: "admin@xsoft.test", role: "ADMIN", passwordHash: hashPassword("TestPass!Admin1") },
  { uid: "u-support", email: "support@xsoft.test", role: "SUPPORT", passwordHash: hashPassword("TestPass!Supp1") },
  { uid: "u-finance", email: "finance@xsoft.test", role: "FINANCE", passwordHash: hashPassword("TestPass!Fin1") },
  { uid: "u-insurer", email: "insurer@xsoft.test", role: "INSURER", passwordHash: hashPassword("TestPass!Ins1") },
  { uid: "u-franchisee", email: "franchisee@xsoft.test", role: "FRANCHISEE", passwordHash: hashPassword("TestPass!Fran1") },
  { uid: "u-partner", email: "partner@xsoft.test", role: "PARTNER", passwordHash: hashPassword("TestPass!Part1") },
  { uid: "u-customer", email: "customer@xsoft.test", role: "CUSTOMER", passwordHash: hashPassword("TestPass!Cust1") },
];

let app;
let baseUrl;

before(async () => {
  app = createAppServer({ accounts: TEST_ACCOUNTS });
  await new Promise((resolve) => app.server.listen(0, "127.0.0.1", resolve));
  const addr = app.server.address();
  baseUrl = `http://127.0.0.1:${addr.port}`;
});

after(async () => {
  await new Promise((resolve) => app.server.close(resolve));
});

async function loginBearer(email, password) {
  const res = await fetch(`${baseUrl}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password }),
  });
  const data = await res.json();
  return { status: res.status, data };
}

test("Security headers enforce strict CSP on public, /admin, and no-store on API", async () => {
  const pubRes = await fetch(`${baseUrl}/`);
  assert.equal(pubRes.status, 200);
  const pubCsp = pubRes.headers.get("content-security-policy");
  assert.ok(pubCsp.includes("script-src 'self'"));
  assert.ok(pubCsp.includes("style-src 'self'"));
  assert.ok(!pubCsp.includes("firestore.googleapis.com"));
  assert.equal(pubRes.headers.get("x-content-type-options"), "nosniff");
  assert.equal(pubRes.headers.get("x-frame-options"), "DENY");
  assert.equal(pubRes.headers.get("referrer-policy"), "strict-origin-when-cross-origin");
  assert.equal(pubRes.headers.get("permissions-policy"), "camera=(), microphone=(), geolocation=()");

  const adminRes = await fetch(`${baseUrl}/admin`);
  const adminCsp = adminRes.headers.get("content-security-policy");
  assert.ok(adminCsp.includes("https://firestore.googleapis.com"));
  assert.ok(adminCsp.includes("https://identitytoolkit.googleapis.com"));

  const apiRes = await fetch(`${baseUrl}/api/workflows`);
  assert.equal(apiRes.headers.get("cache-control"), "no-store");
});

test("GET /api/workflows returns all 3 workflow trees (14, 7, 6 steps) and RBAC metadata", async () => {
  const res = await fetch(`${baseUrl}/api/workflows`);
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.trees.length, 3);
  assert.equal(body.trees[0].nodes.length, 14);
  assert.equal(body.trees[1].nodes.length, 7);
  assert.equal(body.trees[2].nodes.length, 6);
  assert.deepEqual(Object.keys(body.rbacMatrix), RBAC_ROLES);
  assert.ok(body.roleMeta.ADMIN);
});

test("POST /api/workflows/action enforces CSRF, auth (401), RBAC double-check (403), and state transitions (200)", async () => {
  const csrfRes = await fetch(`${baseUrl}/api/auth/csrf`);
  const { csrfToken } = await csrfRes.json();

  // Missing CSRF -> 403
  const noCsrf = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ treeId: "wo_settlement", nodeId: "shift_dispatch", decision: "approve" }),
  });
  assert.equal(noCsrf.status, 403);

  // Unauthenticated with valid CSRF -> 401
  const unauth = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-CSRF-Token": csrfToken },
    body: JSON.stringify({ treeId: "wo_settlement", nodeId: "shift_dispatch", decision: "approve" }),
  });
  assert.equal(unauth.status, 401);

  // FINANCE denied on shift_dispatch (allowed: ADMIN, SUPPORT, FRANCHISEE) -> 403
  const finLogin = await loginBearer("finance@xsoft.test", "TestPass!Fin1");
  const finDenied = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": finLogin.data.csrfToken,
      Authorization: `Bearer ${finLogin.data.token}`,
    },
    body: JSON.stringify({ treeId: "wo_settlement", nodeId: "shift_dispatch", decision: "approve", comment: "Try" }),
  });
  assert.equal(finDenied.status, 403);

  // SUPPORT approves shift_dispatch -> 200, node becomes completed, next nodes become active & edges solid-green
  const supLogin = await loginBearer("support@xsoft.test", "TestPass!Supp1");
  const okRes = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": supLogin.data.csrfToken,
      Authorization: `Bearer ${supLogin.data.token}`,
    },
    body: JSON.stringify({ treeId: "wo_settlement", nodeId: "shift_dispatch", decision: "approve", comment: "OK" }),
  });
  assert.equal(okRes.status, 200);
  const okBody = await okRes.json();
  const approvedNode = okBody.tree.nodes.find((n) => n.id === "shift_dispatch");
  assert.equal(approvedNode.type, "completed");
  const nextNode = okBody.tree.nodes.find((n) => n.id === "branch_approve");
  assert.equal(nextNode.type, "active");
  const nextEdge = okBody.tree.edges.find((e) => e.id === "e3");
  assert.equal(nextEdge.style, "solid-green");
  assert.match(okBody.auditEntry.after_hash, /^[0-9a-f]{64}$/);
  assert.match(okBody.auditEntry.before_hash, /^[0-9a-f]{64}$/);

  // Reject transitions to cancel and activates cancel branch
  const rejRes = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": supLogin.data.csrfToken,
      Authorization: `Bearer ${supLogin.data.token}`,
    },
    body: JSON.stringify({ treeId: "tech_kyc", nodeId: "kyc_verify_docs", decision: "reject", comment: "Missing cert" }),
  });
  assert.equal(rejRes.status, 200);
  const rejBody = await rejRes.json();
  assert.equal(rejBody.tree.nodes.find((n) => n.id === "kyc_verify_docs").type, "cancel");

  // Reset restores initial state
  const resetRes = await fetch(`${baseUrl}/api/workflows/action`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": supLogin.data.csrfToken,
      Authorization: `Bearer ${supLogin.data.token}`,
    },
    body: JSON.stringify({ treeId: "wo_settlement", nodeId: "shift_dispatch", decision: "reset" }),
  });
  assert.equal(resetRes.status, 200);
  const resetBody = await resetRes.json();
  assert.equal(resetBody.tree.nodes.find((n) => n.id === "shift_dispatch").type, "active");
});

test("Web RBAC /api/rbac/execute blocks CUSTOMER and restricts FINANCE to LEDGER", async () => {
  const cust = await loginBearer("customer@xsoft.test", "TestPass!Cust1");
  const custRes = await fetch(`${baseUrl}/api/rbac/execute`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": cust.data.csrfToken,
      Authorization: `Bearer ${cust.data.token}`,
    },
    body: JSON.stringify({ action: "LEDGER_SIM_IPN" }),
  });
  assert.equal(custRes.status, 403);

  const fin = await loginBearer("finance@xsoft.test", "TestPass!Fin1");
  const finOk = await fetch(`${baseUrl}/api/rbac/execute`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": fin.data.csrfToken,
      Authorization: `Bearer ${fin.data.token}`,
    },
    body: JSON.stringify({ action: "LEDGER_SIM_IPN" }),
  });
  assert.equal(finOk.status, 200);

  const finIns = await fetch(`${baseUrl}/api/rbac/execute`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": fin.data.csrfToken,
      Authorization: `Bearer ${fin.data.token}`,
    },
    body: JSON.stringify({ action: "APPROVE_INSURANCE" }),
  });
  assert.equal(finIns.status, 403);

  const finPartner = await fetch(`${baseUrl}/api/tools/execute`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-Token": fin.data.csrfToken,
      Authorization: `Bearer ${fin.data.token}`,
    },
    body: JSON.stringify({ action: "ROTATE_PARTNER_SECRET" }),
  });
  assert.equal(finPartner.status, 403);
});

test("Isolated cookie realms: /ops blocks FINANCE, grants SUPPORT Path=/ops cookie & audit hashes; /admin restricts FINANCE compliance statuses", async () => {
  // FINANCE cannot login to /ops
  const finOps = await fetch(`${baseUrl}/ops/api/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email: "finance@xsoft.test", password: "TestPass!Fin1" }),
  });
  assert.equal(finOps.status, 403);

  // SUPPORT logs into /ops and receives isolated cookie
  const supOps = await fetch(`${baseUrl}/ops/api/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email: "support@xsoft.test", password: "TestPass!Supp1" }),
  });
  assert.equal(supOps.status, 200);
  const opsCookie = supOps.headers.get("set-cookie");
  assert.ok(opsCookie.includes("Path=/ops"));
  assert.ok(opsCookie.includes("HttpOnly"));
  assert.ok(opsCookie.includes("SameSite=Strict"));
  assert.ok(opsCookie.includes("Max-Age=28800"));

  const auditRes = await fetch(`${baseUrl}/ops/api/audit`, {
    headers: { Cookie: opsCookie.split(";")[0] },
  });
  assert.equal(auditRes.status, 200);
  const auditBody = await auditRes.json();
  assert.ok(auditBody.entries.length > 0);
  assert.match(auditBody.entries[0].after_hash, /^[0-9a-f]{64}$/);
  assert.match(auditBody.entries[0].before_hash, /^[0-9a-f]{64}$/);

  // /ops cookie cannot access /admin realm
  const crossRealm = await fetch(`${baseUrl}/admin/api/me`, {
    headers: { Cookie: opsCookie.split(";")[0] },
  });
  assert.equal(crossRealm.status, 401);

  // FINANCE can login to /admin and update compliance only to IN_PROGRESS | SUBMITTED
  const finAdmin = await fetch(`${baseUrl}/admin/api/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email: "finance@xsoft.test", password: "TestPass!Fin1" }),
  });
  assert.equal(finAdmin.status, 200);
  const finCookie = finAdmin.headers.get("set-cookie");
  const { csrfToken: finCsrf } = await finAdmin.json();
  assert.ok(finCookie.includes("Path=/admin"));

  const finSubmitted = await fetch(`${baseUrl}/admin/api/compliance/cmp-iso-55001`, {
    method: "PATCH",
    headers: {
      "Content-Type": "application/json",
      Cookie: finCookie.split(";")[0],
      "X-CSRF-Token": finCsrf,
    },
    body: JSON.stringify({ status: "SUBMITTED" }),
  });
  assert.equal(finSubmitted.status, 200);

  const finApprovedDenied = await fetch(`${baseUrl}/admin/api/compliance/cmp-iso-55001`, {
    method: "PATCH",
    headers: {
      "Content-Type": "application/json",
      Cookie: finCookie.split(";")[0],
      "X-CSRF-Token": finCsrf,
    },
    body: JSON.stringify({ status: "APPROVED" }),
  });
  assert.equal(finApprovedDenied.status, 403);
});

test("Brute-force IP lockout returns 429 after more than 10 failed logins", async () => {
  const ip = "203.0.113.42";
  for (let i = 1; i <= 10; i++) {
    const r = await fetch(`${baseUrl}/api/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Forwarded-For": ip },
      body: JSON.stringify({ email: "admin@xsoft.test", password: "wrong" }),
    });
    assert.equal(r.status, 401);
  }
  const locked = await fetch(`${baseUrl}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-Forwarded-For": ip },
    body: JSON.stringify({ email: "admin@xsoft.test", password: "wrong" }),
  });
  assert.equal(locked.status, 429);
});

test("Cloud Functions evaluateAdminRbacAccess is fail-closed (401 / 403 / 200)", () => {
  assert.deepEqual(evaluateAdminRbacAccess(null, "DASHBOARD"), {
    allowed: false,
    httpStatus: 401,
    reason: "UNAUTHENTICATED_TOKEN",
  });
  assert.deepEqual(evaluateAdminRbacAccess({ uid: "u1" }, "DASHBOARD"), {
    allowed: false,
    httpStatus: 403,
    reason: "MISSING_OR_UNKNOWN_ADMIN_ROLE_CLAIM",
  });
  assert.deepEqual(evaluateAdminRbacAccess({ uid: "u1", adminRole: "HACKER" }, "DASHBOARD"), {
    allowed: false,
    httpStatus: 403,
    reason: "MISSING_OR_UNKNOWN_ADMIN_ROLE_CLAIM",
  });
  assert.deepEqual(evaluateAdminRbacAccess({ uid: "u1", adminRole: "FINANCE" }, "PARTNER_API"), {
    allowed: false,
    httpStatus: 403,
    reason: "ROLE_FINANCE_DENIED_MODULE_PARTNER_API",
  });
  for (const role of RBAC_ROLES) {
    for (const mod of RBAC_MATRIX[role]) {
      const res = evaluateAdminRbacAccess({ uid: "u-ok", adminRole: role }, mod);
      assert.equal(res.allowed, true);
      assert.equal(res.httpStatus, 200);
    }
  }
});

test("set-admin-claim CLI helper sets custom claim and revokes refresh tokens", async () => {
  const calls = [];
  const fakeAuth = {
    async setCustomUserClaims(uid, claims) { calls.push(["set", uid, claims]); },
    async revokeRefreshTokens(uid) { calls.push(["revoke", uid]); },
    async getUserByEmail(email) { return { uid: `resolved:${email}` }; },
  };
  const res = await provisionAdminClaim(fakeAuth, { email: "ops@xsoft.test", role: "SUPPORT" });
  assert.equal(res.uid, "resolved:ops@xsoft.test");
  assert.deepEqual(res.claims, { adminRole: "SUPPORT" });
  assert.equal(res.revokedRefreshTokens, true);
  assert.deepEqual(calls, [
    ["set", "resolved:ops@xsoft.test", { adminRole: "SUPPORT" }],
    ["revoke", "resolved:ops@xsoft.test"],
  ]);
});
