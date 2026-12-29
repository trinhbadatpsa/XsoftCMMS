const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_engineer";
const BOB_UID = "bob_engineer";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const BACKEND_ONLY_COLLECTIONS = [
  "web_users",
  "web_sessions",
  "web_rbac_audit",
  "web_orders",
  "web_system_config",
  "ops_sessions",
  "psp_ipn_locks",
  "partner_api_keys",
  "notification_log",
  "ai_handoff_tickets",
];

function roleDb(uid, adminRole) {
  return testEnv
    .authenticatedContext(uid, adminRole ? { adminRole } : {})
    .firestore();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// ---------------------------------------------------------------------------
// Existing CMMS owner isolation & schema parity tests (preserved 100%)
// ---------------------------------------------------------------------------
test("Unauthenticated users cannot read or write assets, operationLogs, or workOrders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/assets`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/operationLogs`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/workOrders`).get());
});

test("Owner can create, list, and partially update TechnicalAsset without id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_ch1").set({
      userId: ALICE_UID,
      assetCode: "6.1",
      name: "Chiller 1",
      displayCode: "CH-01",
      systemIndex: 6,
      systemName: "HỆ THỐNG CHILLER",
      location: "Tầng hầm B1",
      model: "Daikin",
      serial: "SN-001",
      manufactureYear: "2022",
      cycleDays: 90,
      maintenanceCount: 2,
      repairCount: 0,
      lastMaintainedDate: "2026-10-01",
      nextDueDate: "2026-12-30",
      status: "OPERATIONAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/assets`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_ch1").update({
      maintenanceCount: 3,
      status: "ATTENTION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_bad").set({
      id: "asset_bad",
      userId: ALICE_UID,
      assetCode: "6.2",
      name: "Chiller 2",
      displayCode: "CH-02",
      systemIndex: 6,
      systemName: "HỆ THỐNG CHILLER",
      location: "B1",
      model: "Daikin",
      serial: "SN-002",
      manufactureYear: "2022",
      cycleDays: 90,
      maintenanceCount: 0,
      repairCount: 0,
      lastMaintainedDate: "",
      nextDueDate: "",
      status: "OPERATIONAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's operationLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/operationLogs`).doc("log_1").set({
      userId: ALICE_UID,
      formId: "bm_04_03_03",
      formCode: "BM.QT.KT.04.03.03",
      formTitle: "CHILLER 1",
      systemName: "HỆ THỐNG CHILLER",
      logDate: "2026-11-30",
      logTime: "08:30",
      checkedBy: "KTV A",
      readings: { f3: "ON", f4: "7.2" },
      aiSuggestedKeys: ["f3", "f4"],
      abnormalFlag: false,
      abnormalSummary: "",
      note: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/operationLogs`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/operationLogs`).doc("log_1").update({
      note: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("WorkOrder enforces terminal state lock once COMPLETED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/workOrders`).doc("wo_1").set({
      userId: ALICE_UID,
      assetId: "asset_ch1",
      assetName: "Chiller 1",
      systemName: "HỆ THỐNG CHILLER",
      title: "Bảo trì định kỳ Chiller 1",
      woType: "PM",
      priority: "HIGH",
      status: "OPEN",
      assigneeName: "Nguyễn Văn A",
      dueDate: "2026-12-15",
      checklistItems: ["Kiểm tra áp suất gas", "Vệ sinh dàn ngưng"],
      completedChecklistItems: ["Kiểm tra áp suất gas"],
      note: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/workOrders`).doc("wo_1").update({
      status: "COMPLETED",
      completedChecklistItems: ["Kiểm tra áp suất gas", "Vệ sinh dàn ngưng"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/workOrders`).doc("wo_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User profile blocks privilege escalation via preferredRole or admin flag", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Engineer",
      lastLoginAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      email: "alice@example.com",
      preferredRole: "ADMIN",
      lastLoginAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      email: "alice@example.com",
      admin: true,
      lastLoginAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Writes with updatedBy must match authenticated owner uid", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/workOrders`).doc("wo_ok").set({
      userId: ALICE_UID,
      assetId: "asset_ch1",
      assetName: "Chiller 1",
      systemName: "HỆ THỐNG CHILLER",
      title: "Kiểm tra bơm tuần hoàn",
      woType: "PM",
      priority: "MEDIUM",
      status: "OPEN",
      assigneeName: "Alice",
      dueDate: "2026-12-20",
      checklistItems: ["Đo dòng tải"],
      completedChecklistItems: [],
      note: "",
      updatedBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/workOrders`).doc("wo_spoof").set({
      userId: ALICE_UID,
      assetId: "asset_ch1",
      assetName: "Chiller 1",
      systemName: "HỆ THỐNG CHILLER",
      title: "Spoofed updatedBy",
      woType: "PM",
      priority: "MEDIUM",
      status: "OPEN",
      assigneeName: "Alice",
      dueDate: "2026-12-20",
      checklistItems: [],
      completedChecklistItems: [],
      note: "",
      updatedBy: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// ---------------------------------------------------------------------------
// Tier 4 Zero-Trust RBAC & Backend Lockout Tests (P2 + PROMPT 3)
// ---------------------------------------------------------------------------
test("All 10 backend-only collections reject read and write even for ADMIN claim", async () => {
  const adminDb = roleDb("admin_1", "ADMIN");
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  for (const col of BACKEND_ONLY_COLLECTIONS) {
    await assertFails(adminDb.collection(col).doc("doc_1").get());
    await assertFails(adminDb.collection(col).doc("doc_1").set({ secret: true }));
    await assertFails(unauthDb.collection(col).doc("doc_1").get());
  }
});

test("RBAC matrix enforcement across ADMIN, SUPPORT, INSURER, FINANCE, FRANCHISEE, PARTNER, USER, UNAUTH", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("ops_snapshots").doc("snap_1").set({ ok: true });
    await db.collection("ops_alerts").doc("alert_1").set({ title: "High temp", acknowledgedBy: null });
    await db.collection("anomaly_events").doc("anom_1").set({ metric: "pressure", acknowledgedBy: null });
    await db.collection("ops_audit_log").doc("audit_1").set({ action: "SEED" });
    await db.collection("anomaly_rules").doc("rule_1").set({ threshold: 80 });
    await db.collection("ledger_entries").doc("lg_1").set({ amount: 500000 });
    await db.collection("compliance_items").doc("cmp_1").set({ status: "OPEN", updatedAt: ts });
  });

  const dbs = {
    ADMIN: roleDb("u_admin", "ADMIN"),
    SUPPORT: roleDb("u_support", "SUPPORT"),
    INSURER: roleDb("u_insurer", "INSURER"),
    FINANCE: roleDb("u_finance", "FINANCE"),
    FRANCHISEE: roleDb("u_franchisee", "FRANCHISEE"),
    PARTNER: roleDb("u_partner", "PARTNER"),
    USER: roleDb("u_user", null),
    UNAUTH: testEnv.unauthenticatedContext().firestore(),
  };

  // ops_snapshots & ops_audit_log: ADMIN & SUPPORT read only
  for (const r of ["ADMIN", "SUPPORT"]) {
    await assertSucceeds(dbs[r].collection("ops_snapshots").doc("snap_1").get());
    await assertSucceeds(dbs[r].collection("ops_audit_log").doc("audit_1").get());
    await assertFails(dbs[r].collection("ops_audit_log").doc("audit_2").set({ forged: true }));
    await assertFails(dbs[r].collection("ops_snapshots").doc("snap_2").set({ forged: true }));
  }
  for (const r of ["INSURER", "FINANCE", "FRANCHISEE", "PARTNER", "USER", "UNAUTH"]) {
    await assertFails(dbs[r].collection("ops_snapshots").doc("snap_1").get());
    await assertFails(dbs[r].collection("ops_audit_log").doc("audit_1").get());
  }

  // ops_alerts & anomaly_events: SUPPORT can update ONLY acknowledgedBy & acknowledgedAt
  const ackTs = new Date(Date.now() - 1000);
  await assertSucceeds(
    dbs.SUPPORT.collection("ops_alerts").doc("alert_1").update({
      acknowledgedBy: "u_support",
      acknowledgedAt: ackTs,
    })
  );
  await assertFails(
    dbs.SUPPORT.collection("ops_alerts").doc("alert_1").update({
      title: "Tampered",
      acknowledgedBy: "u_support",
      acknowledgedAt: ackTs,
    })
  );
  await assertSucceeds(
    dbs.ADMIN.collection("anomaly_events").doc("anom_1").update({
      acknowledgedBy: "u_admin",
      acknowledgedAt: ackTs,
    })
  );
  await assertFails(dbs.FINANCE.collection("ops_alerts").doc("alert_1").get());

  // anomaly_rules: ADMIN read/write only
  await assertSucceeds(dbs.ADMIN.collection("anomaly_rules").doc("rule_1").set({ threshold: 85 }));
  await assertFails(dbs.SUPPORT.collection("anomaly_rules").doc("rule_1").set({ threshold: 99 }));
  await assertFails(dbs.SUPPORT.collection("anomaly_rules").doc("rule_1").get());

  // ledger_entries: ADMIN & FINANCE read only (INSERT-only via Admin SDK)
  await assertSucceeds(dbs.ADMIN.collection("ledger_entries").doc("lg_1").get());
  await assertSucceeds(dbs.FINANCE.collection("ledger_entries").doc("lg_1").get());
  await assertFails(dbs.FINANCE.collection("ledger_entries").doc("lg_2").set({ amount: 1 }));
  await assertFails(dbs.ADMIN.collection("ledger_entries").doc("lg_2").set({ amount: 1 }));
  await assertFails(dbs.SUPPORT.collection("ledger_entries").doc("lg_1").get());

  // compliance_items: ADMIN & FINANCE read, ADMIN write only
  await assertSucceeds(dbs.FINANCE.collection("compliance_items").doc("cmp_1").get());
  await assertFails(dbs.FINANCE.collection("compliance_items").doc("cmp_1").update({ status: "APPROVED" }));
  await assertSucceeds(dbs.ADMIN.collection("compliance_items").doc("cmp_1").update({ status: "APPROVED" }));
});

test("worker_device_health enforces owner whitelist and ADMIN/SUPPORT read", async () => {
  const workerDb = roleDb("worker_1", null);
  const supportDb = roleDb("support_1", "SUPPORT");
  const financeDb = roleDb("finance_1", "FINANCE");
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    workerDb.collection("worker_device_health").doc("worker_1").set({
      workerId: "worker_1",
      deviceModel: "Pixel 8",
      osVersion: "16",
      batteryPct: 88,
      storageFreeMb: 4096,
      appVersion: "7.2.0",
      healthy: true,
      reportedAt: ts,
    })
  );
  await assertFails(
    workerDb.collection("worker_device_health").doc("worker_1").set({
      workerId: "worker_1",
      adminRole: "ADMIN",
      reportedAt: ts,
    })
  );
  await assertSucceeds(supportDb.collection("worker_device_health").doc("worker_1").get());
  await assertFails(financeDb.collection("worker_device_health").doc("worker_1").get());
});

test("Order subcollections verify parent participation and block server-resolved fields", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_1").set({
      customerId: "cust_1",
      workerId: "worker_1",
      createdBy: "cust_1",
      status: "IN_PROGRESS",
    });
  });

  const custDb = roleDb("cust_1", null);
  const strangerDb = roleDb("stranger_1", null);
  const ts = new Date(Date.now() - 1500);

  await assertSucceeds(
    custDb.collection("orders/ord_1/sos_events").doc("sos_1").set({
      createdBy: "cust_1",
      message: "Khẩn cấp rò rỉ gas",
      auditResult: null,
      resolvedBy: null,
      createdAt: ts,
    })
  );
  await assertFails(
    custDb.collection("orders/ord_1/sos_events").doc("sos_tamper").set({
      createdBy: "cust_1",
      message: "Tampered result",
      auditResult: "APPROVED",
      resolvedBy: "admin",
      createdAt: ts,
    })
  );
  await assertFails(strangerDb.collection("orders/ord_1/service_images").doc("img_1").get());
});

test("RBAC_MATRIX maintains 1:1 parity across shared JSON, Web, Functions, and Android policy", async () => {
  const shared = JSON.parse(fs.readFileSync(path.resolve("./shared/rbac-matrix.json"), "utf8"));
  const webPolicy = await import("./web/rbac-policy.mjs");
  const fnGuard = await import("./functions/rbac-guard.mjs");
  const ktText = fs.readFileSync(
    path.resolve("./app/src/main/java/com/example/core/rbac/AdminRbacPolicy.kt"),
    "utf8"
  );

  assert.deepEqual(webPolicy.RBAC_ROLES, shared.roles);
  assert.deepEqual(webPolicy.RBAC_MODULES, shared.modules);
  assert.deepEqual(webPolicy.RBAC_MATRIX, shared.matrix);
  assert.deepEqual(fnGuard.KNOWN_ADMIN_ROLES, shared.roles);
  assert.deepEqual(fnGuard.KNOWN_ADMIN_MODULES, shared.modules);
  assert.deepEqual(fnGuard.ADMIN_RBAC_MATRIX, shared.matrix);

  for (const role of shared.roles) {
    assert.ok(ktText.includes(`${role}(`), `Missing role ${role} in AdminRbacPolicy.kt`);
  }
  for (const mod of shared.modules) {
    assert.ok(ktText.includes(`${mod},`), `Missing module ${mod} in AdminRbacPolicy.kt`);
  }
});
