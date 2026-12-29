import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const matrixPath = path.resolve(__dirname, "../shared/rbac-matrix.json");
const RAW_POLICY = JSON.parse(fs.readFileSync(matrixPath, "utf8"));

export const ADMIN_RBAC_MATRIX = Object.freeze(
  Object.fromEntries(
    Object.entries(RAW_POLICY.matrix).map(([role, mods]) => [role, Object.freeze([...mods])])
  )
);

export const KNOWN_ADMIN_ROLES = Object.freeze([...RAW_POLICY.roles]);
export const KNOWN_ADMIN_MODULES = Object.freeze([...RAW_POLICY.modules]);

/**
 * Fail-closed Zero-Trust RBAC evaluator for Cloud Functions (Tier 3).
 * Never reads profile documents or preferredRole; evaluates signed Custom Claims only.
 *
 * @param {object|null|undefined} claims
 * @param {string} requiredModule
 * @returns {{ allowed: boolean, httpStatus: number, reason: string }}
 */
export function evaluateAdminRbacAccess(claims, requiredModule) {
  if (!claims || typeof claims.uid !== "string" || claims.uid.trim().length === 0) {
    return {
      allowed: false,
      httpStatus: 401,
      reason: "UNAUTHENTICATED_TOKEN",
    };
  }

  const role = claims.adminRole;
  if (typeof role !== "string" || !Object.prototype.hasOwnProperty.call(ADMIN_RBAC_MATRIX, role)) {
    return {
      allowed: false,
      httpStatus: 403,
      reason: "MISSING_OR_UNKNOWN_ADMIN_ROLE_CLAIM",
    };
  }

  if (typeof requiredModule !== "string" || !KNOWN_ADMIN_MODULES.includes(requiredModule)) {
    return {
      allowed: false,
      httpStatus: 403,
      reason: `ROLE_${role}_DENIED_MODULE_${String(requiredModule)}`,
    };
  }

  const allowedModules = ADMIN_RBAC_MATRIX[role];
  if (!allowedModules.includes(requiredModule)) {
    return {
      allowed: false,
      httpStatus: 403,
      reason: `ROLE_${role}_DENIED_MODULE_${requiredModule}`,
    };
  }

  return {
    allowed: true,
    httpStatus: 200,
    reason: "ALLOWED",
  };
}
