#!/usr/bin/env node
/**
 * Zero-Trust Custom Claim provisioning CLI for Xsoft CMMS.
 * Usage:
 *   node scripts/set-admin-claim.mjs --uid <UID> --role <ADMIN|SUPPORT|INSURER|FINANCE|FRANCHISEE|PARTNER|CLEAR>
 *   node scripts/set-admin-claim.mjs --email <EMAIL> --role <ROLE> [--dry-run]
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const matrixPath = path.resolve(__dirname, "../shared/rbac-matrix.json");
const RAW_POLICY = JSON.parse(fs.readFileSync(matrixPath, "utf8"));
const VALID_ROLES = new Set([...RAW_POLICY.roles, "CLEAR"]);

function parseArgs(argv) {
  const args = { uid: null, email: null, role: null, dryRun: false };
  for (let i = 0; i < argv.length; i++) {
    const token = argv[i];
    if (token === "--uid" && argv[i + 1]) {
      args.uid = argv[++i].trim();
    } else if (token === "--email" && argv[i + 1]) {
      args.email = argv[++i].trim();
    } else if (token === "--role" && argv[i + 1]) {
      args.role = argv[++i].trim().toUpperCase();
    } else if (token === "--dry-run") {
      args.dryRun = true;
    }
  }
  return args;
}

export async function provisionAdminClaim(authClient, { uid, email, role, dryRun = false }) {
  if (!role || !VALID_ROLES.has(role)) {
    throw new Error(`Invalid --role. Allowed: ${[...VALID_ROLES].join(", ")}`);
  }
  if (!uid && !email) {
    throw new Error("Must provide either --uid or --email.");
  }

  let targetUid = uid;
  if (!targetUid) {
    const userRecord = await authClient.getUserByEmail(email);
    targetUid = userRecord.uid;
  }

  const nextClaims = role === "CLEAR" ? { adminRole: null } : { adminRole: role };
  if (dryRun) {
    return {
      uid: targetUid,
      claims: nextClaims,
      revokedRefreshTokens: false,
      dryRun: true,
    };
  }

  await authClient.setCustomUserClaims(targetUid, nextClaims);
  await authClient.revokeRefreshTokens(targetUid);
  return {
    uid: targetUid,
    claims: nextClaims,
    revokedRefreshTokens: true,
    dryRun: false,
  };
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isMain) {
  const parsed = parseArgs(process.argv.slice(2));
  if (!parsed.role || (!parsed.uid && !parsed.email)) {
    console.error("Usage: node scripts/set-admin-claim.mjs (--uid <UID> | --email <EMAIL>) --role <ADMIN|SUPPORT|INSURER|FINANCE|FRANCHISEE|PARTNER|CLEAR> [--dry-run]");
    process.exit(1);
  }
  if (parsed.dryRun) {
    console.log(JSON.stringify({
      mode: "dry-run",
      uid: parsed.uid || `(resolve:${parsed.email})`,
      claims: parsed.role === "CLEAR" ? { adminRole: null } : { adminRole: parsed.role },
      wouldRevokeRefreshTokens: true,
    }, null, 2));
    process.exit(0);
  }
  try {
    const { initializeApp, applicationDefault } = await import("firebase-admin/app");
    const { getAuth } = await import("firebase-admin/auth");
    initializeApp({ credential: applicationDefault() });
    const result = await provisionAdminClaim(getAuth(), parsed);
    console.log(JSON.stringify(result, null, 2));
  } catch (err) {
    console.error("Failed to provision custom claim:", err.message);
    process.exit(1);
  }
}
