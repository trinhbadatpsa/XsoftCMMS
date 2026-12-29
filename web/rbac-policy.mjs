import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const matrixPath = path.resolve(__dirname, "../shared/rbac-matrix.json");

/** @type {Readonly<{
 *   version: string,
 *   sourceOfTruth: string,
 *   roles: string[],
 *   modules: string[],
 *   roleMeta: Record<string, { labelVi: string, labelEn: string, scopeSummary: string, color: string }>,
 *   matrix: Record<string, string[]>,
 *   rbacActionRequirements: Record<string, { roles: string[], module: string, description: string }>
 * }>} */
const RAW_POLICY = JSON.parse(fs.readFileSync(matrixPath, "utf8"));

export const RBAC_ROLES = Object.freeze([...RAW_POLICY.roles]);
export const RBAC_MODULES = Object.freeze([...RAW_POLICY.modules]);
export const ROLE_META = Object.freeze(RAW_POLICY.roleMeta);
export const RBAC_MATRIX = Object.freeze(
  Object.fromEntries(
    Object.entries(RAW_POLICY.matrix).map(([role, mods]) => [role, Object.freeze([...mods])])
  )
);
export const RBAC_ACTION_REQUIREMENTS = Object.freeze(
  Object.fromEntries(
    Object.entries(RAW_POLICY.rbacActionRequirements).map(([action, req]) => [
      action,
      Object.freeze({
        roles: Object.freeze([...req.roles]),
        module: req.module,
        description: req.description,
      }),
    ])
  )
);

export const ADMIN_PORTAL_ROLES = Object.freeze(["ADMIN", "SUPPORT", "FINANCE"]);
export const OPS_PORTAL_ROLES = Object.freeze(["ADMIN", "SUPPORT"]);
export const FINANCE_COMPLIANCE_STATUSES = Object.freeze(["IN_PROGRESS", "SUBMITTED"]);

export function isKnownRole(role) {
  return typeof role === "string" && Object.prototype.hasOwnProperty.call(RBAC_MATRIX, role);
}

export function allowedModulesFor(role) {
  if (!isKnownRole(role)) return [];
  return [...RBAC_MATRIX[role]];
}

export function canAccessModule(role, moduleName) {
  if (!isKnownRole(role) || typeof moduleName !== "string") return false;
  return RBAC_MATRIX[role].includes(moduleName);
}

export function canExecuteAction(role, actionName) {
  if (!isKnownRole(role)) {
    return { allowed: false, status: 403, reason: "UNKNOWN_OR_UNAUTHORIZED_ROLE" };
  }
  const req = RBAC_ACTION_REQUIREMENTS[actionName];
  if (!req) {
    return { allowed: false, status: 400, reason: "UNKNOWN_ACTION" };
  }
  const roleAllowed = req.roles.includes(role);
  const moduleAllowed = canAccessModule(role, req.module);
  if (!roleAllowed || !moduleAllowed) {
    return {
      allowed: false,
      status: 403,
      reason: `ROLE_${role}_DENIED_ACTION_${actionName}`,
      requiredModule: req.module,
      requiredRoles: [...req.roles],
    };
  }
  return {
    allowed: true,
    status: 200,
    reason: "ALLOWED",
    requiredModule: req.module,
    requiredRoles: [...req.roles],
  };
}

export function canPerformWorkflowStep(role, node) {
  if (!isKnownRole(role) || !node) return false;
  const moduleOk = canAccessModule(role, node.requiredModule);
  const roleOk = Array.isArray(node.allowedRoles) && node.allowedRoles.includes(role);
  return moduleOk && roleOk;
}
