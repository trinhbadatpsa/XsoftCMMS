/* Xsoft CMMS Interactive Workflow & RBAC Console Client (CSP-Strict, pure DOM APIs). */
(function () {
  "use strict";

  const state = {
    trees: [],
    rbacMatrix: {},
    roleMeta: {},
    activeTreeId: null,
    activeTab: "diagram",
    previewRole: "AUTO",
    zoom: 0.85,
    selectedNodeId: null,
    csrfToken: null,
    bearerToken: null,
    sessionRole: null,
  };

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }

  function currentTree() {
    return state.trees.find((t) => t.id === state.activeTreeId) || state.trees[0] || null;
  }

  function currentNode() {
    const tree = currentTree();
    if (!tree) return null;
    return tree.nodes.find((n) => n.id === state.selectedNodeId) || null;
  }

  function setFeedback(message, isError) {
    const node = document.getElementById("action-feedback");
    node.textContent = message || "";
    node.className = isError ? "feedback feedback-err" : "feedback feedback-ok";
  }

  function renderSelectors() {
    const treeSelect = document.getElementById("tree-select");
    const treeOptions = state.trees.map((t) => {
      const opt = el("option", null, t.title);
      opt.value = t.id;
      if (t.id === state.activeTreeId) opt.selected = true;
      return opt;
    });
    treeSelect.replaceChildren(...treeOptions);

    const roleSelect = document.getElementById("role-preview-select");
    const autoOpt = el("option", null, "AUTO (Tự động)");
    autoOpt.value = "AUTO";
    const roleOpts = Object.keys(state.rbacMatrix).map((role) => {
      const meta = state.roleMeta[role] || {};
      const opt = el("option", null, `${role} — ${meta.labelVi || role}`);
      opt.value = role;
      if (role === state.previewRole) opt.selected = true;
      return opt;
    });
    roleSelect.replaceChildren(autoOpt, ...roleOpts);
  }

  function renderDiagram() {
    const tree = currentTree();
    if (!tree) return;
    document.getElementById("tree-title").textContent = tree.title;
    document.getElementById("tree-subtitle").textContent = tree.subtitle || "";
    document.getElementById("zoom-label").textContent = `${Math.round(state.zoom * 100)}%`;

    const container = document.getElementById("diagram-container");
    window.XsoftWorkflowRenderer.renderWorkflowTree(container, tree, {
      zoom: state.zoom,
      selectedNodeId: state.selectedNodeId,
      previewRole: state.previewRole,
      rbacMatrix: state.rbacMatrix,
      onSelectNode: (node) => {
        state.selectedNodeId = node.id;
        renderDiagram();
        renderInspector();
        openNodeModal(node);
      },
    });
  }

  function renderDocs() {
    const tree = currentTree();
    if (!tree) return;
    const table = el("table");
    const thead = el("thead");
    const hr = el("tr");
    ["Mã", "Bước", "Loại nút", "Phân hệ (requiredModule)", "Vai trò (allowedRoles)", "Mô tả"].forEach((h) => {
      hr.appendChild(el("th", null, h));
    });
    thead.appendChild(hr);
    table.appendChild(thead);

    const tbody = el("tbody");
    tree.nodes.forEach((node) => {
      const tr = el("tr");
      tr.appendChild(el("td", null, node.code));
      tr.appendChild(el("td", null, node.title));
      tr.appendChild(el("td", null, node.type));
      tr.appendChild(el("td", null, node.requiredModule));
      tr.appendChild(el("td", null, (node.allowedRoles || []).join(", ")));
      tr.appendChild(el("td", null, node.description || ""));
      tbody.appendChild(tr);
    });
    table.appendChild(tbody);
    document.getElementById("docs-container").replaceChildren(table);
  }

  function renderMatrix() {
    const tree = currentTree();
    if (!tree) return;
    const roles = Object.keys(state.rbacMatrix);
    const table = el("table");
    const thead = el("thead");
    const hr = el("tr");
    hr.appendChild(el("th", null, "Bước quy trình"));
    hr.appendChild(el("th", null, "Module"));
    roles.forEach((r) => hr.appendChild(el("th", "cell-center", r)));
    thead.appendChild(hr);
    table.appendChild(thead);

    const tbody = el("tbody");
    tree.nodes.forEach((node) => {
      const tr = el("tr");
      tr.appendChild(el("td", null, `${node.code} — ${node.title}`));
      tr.appendChild(el("td", null, node.requiredModule));
      roles.forEach((role) => {
        const ok = window.XsoftWorkflowRenderer.canRolePerformNode(role, node, state.rbacMatrix);
        const td = el("td", `cell-center ${ok ? "cell-ok" : "cell-deny"}`, ok ? "✓" : "—");
        tr.appendChild(td);
      });
      tbody.appendChild(tr);
    });
    table.appendChild(tbody);
    document.getElementById("matrix-container").replaceChildren(table);
  }

  function renderInspector() {
    const node = currentNode();
    const codeEl = document.getElementById("inspector-code");
    const titleEl = document.getElementById("inspector-title");
    const descEl = document.getElementById("inspector-desc");
    const metaEl = document.getElementById("inspector-meta");
    const jumpEl = document.getElementById("inspector-jump");

    if (!node) {
      codeEl.textContent = "Chọn một nút";
      titleEl.textContent = "Chi tiết bước quy trình";
      descEl.textContent = "Nhấp vào bất kỳ nút nào trên sơ đồ để xem metadata RBAC và thực hiện hành động.";
      metaEl.replaceChildren();
      jumpEl.classList.add("hidden");
      return;
    }

    codeEl.textContent = `#${node.code} • ${node.type}`;
    titleEl.textContent = node.title;
    descEl.textContent = node.description || "";
    const chips = [
      el("span", "meta-chip", `Phụ trách: ${node.owner || "—"}`),
      el("span", "meta-chip", `Module: ${node.requiredModule}`),
      el("span", "meta-chip", `Roles: ${(node.allowedRoles || []).join(", ")}`),
    ];
    if (node.rule) chips.push(el("span", "meta-chip", `Rule: ${node.rule}`));
    metaEl.replaceChildren(...chips);
    jumpEl.classList.remove("hidden");
    jumpEl.href = node.requiredModule === "OPS_OVERVIEW" || node.requiredModule === "ANOMALY" ? "/ops" : "/admin";
  }

  function openNodeModal(node) {
    document.getElementById("modal-title").textContent = `#${node.code} — ${node.title}`;
    const body = el("div");
    body.appendChild(el("p", null, node.description || ""));
    body.appendChild(el("p", "muted", `Loại: ${node.type} • Phân hệ: ${node.requiredModule} • Vai trò: ${(node.allowedRoles || []).join(", ")}`));
    if (node.rule) body.appendChild(el("p", "meta-chip", `Điều kiện tự động: ${node.rule}`));
    document.getElementById("modal-body").replaceChildren(body);
    document.getElementById("node-modal").classList.remove("hidden");
  }

  function closeNodeModal() {
    document.getElementById("node-modal").classList.add("hidden");
  }

  function switchTab(tabName) {
    state.activeTab = tabName;
    ["diagram", "docs", "matrix"].forEach((name) => {
      const btn = document.getElementById(`tab-${name}`);
      const sec = document.getElementById(`view-${name}`);
      const active = name === tabName;
      btn.classList.toggle("tab-active", active);
      btn.setAttribute("aria-selected", String(active));
      sec.classList.toggle("hidden", !active);
    });
    if (tabName === "diagram") renderDiagram();
    if (tabName === "docs") renderDocs();
    if (tabName === "matrix") renderMatrix();
  }

  async function loadWorkflows() {
    const res = await fetch("/api/workflows", { cache: "no-store" });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    state.trees = data.trees || [];
    state.rbacMatrix = data.rbacMatrix || {};
    state.roleMeta = data.roleMeta || {};
    if (!state.activeTreeId && state.trees.length > 0) {
      state.activeTreeId = state.trees[0].id;
    }
    renderSelectors();
    switchTab(state.activeTab);
    renderInspector();
  }

  async function performAction(decision) {
    const tree = currentTree();
    const node = currentNode() || (tree && tree.nodes[0]);
    if (!tree || !node) return;

    const headers = { "Content-Type": "application/json" };
    if (state.csrfToken) headers["X-CSRF-Token"] = state.csrfToken;
    if (state.bearerToken) headers["Authorization"] = `Bearer ${state.bearerToken}`;

    const comment = document.getElementById("inspector-comment").value.trim();
    const res = await fetch("/api/workflows/action", {
      method: "POST",
      headers,
      body: JSON.stringify({
        treeId: tree.id,
        nodeId: node.id,
        decision,
        comment,
      }),
    });
    const payload = await res.json().catch(() => ({}));
    if (!res.ok) {
      setFeedback(`Từ chối (${res.status}): ${payload.error || payload.message || "Không đủ quyền"}`, true);
      return;
    }
    if (payload.tree) {
      const idx = state.trees.findIndex((t) => t.id === payload.tree.id);
      if (idx >= 0) state.trees[idx] = payload.tree;
    }
    setFeedback(`Thành công: ${decision} tại bước #${node.code}`, false);
    renderDiagram();
    renderDocs();
    renderMatrix();
    renderInspector();
    closeNodeModal();
  }

  function bindEvents() {
    document.getElementById("tree-select").addEventListener("change", (ev) => {
      state.activeTreeId = ev.target.value;
      state.selectedNodeId = null;
      switchTab(state.activeTab);
      renderInspector();
    });

    document.getElementById("role-preview-select").addEventListener("change", (ev) => {
      state.previewRole = ev.target.value;
      renderDiagram();
      renderMatrix();
    });

    ["diagram", "docs", "matrix"].forEach((name) => {
      document.getElementById(`tab-${name}`).addEventListener("click", () => switchTab(name));
    });

    document.getElementById("btn-zoom-in").addEventListener("click", () => {
      state.zoom = Math.min(1.25, Number((state.zoom + 0.1).toFixed(2)));
      renderDiagram();
    });
    document.getElementById("btn-zoom-out").addEventListener("click", () => {
      state.zoom = Math.max(0.5, Number((state.zoom - 0.1).toFixed(2)));
      renderDiagram();
    });
    document.getElementById("btn-zoom-fit").addEventListener("click", () => {
      state.zoom = 0.68;
      renderDiagram();
    });
    document.getElementById("btn-zoom-reset").addEventListener("click", () => {
      state.zoom = 0.85;
      renderDiagram();
    });

    document.getElementById("btn-fullscreen").addEventListener("click", () => {
      const card = document.getElementById("view-diagram");
      if (!document.fullscreenElement && card.requestFullscreen) {
        card.requestFullscreen().catch(() => {});
      } else if (document.exitFullscreen) {
        document.exitFullscreen().catch(() => {});
      }
    });

    document.getElementById("btn-export-json").addEventListener("click", () => {
      const tree = currentTree();
      if (!tree) return;
      const blob = new Blob([JSON.stringify(tree, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${tree.id}-workflow.json`;
      a.click();
      URL.revokeObjectURL(url);
    });

    document.getElementById("btn-approve").addEventListener("click", () => performAction("approve"));
    document.getElementById("btn-reject").addEventListener("click", () => performAction("reject"));
    document.getElementById("btn-reset-node").addEventListener("click", () => performAction("reset"));
    document.getElementById("btn-reset-tree").addEventListener("click", () => performAction("reset"));

    document.getElementById("modal-approve").addEventListener("click", () => performAction("approve"));
    document.getElementById("modal-reject").addEventListener("click", () => performAction("reject"));
    document.getElementById("btn-close-modal").addEventListener("click", closeNodeModal);
    document.getElementById("modal-close-secondary").addEventListener("click", closeNodeModal);
    document.getElementById("modal-backdrop").addEventListener("click", closeNodeModal);

    document.querySelectorAll(".dock-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        const action = btn.getAttribute("data-dock");
        if (action === "status") switchTab("matrix");
        else if (action === "report") switchTab("docs");
        else if (action === "discuss") document.getElementById("inspector-comment").focus();
        else if (action === "tasks" || action === "create") {
          switchTab("diagram");
          document.getElementById("inspector-panel").scrollIntoView({ behavior: "smooth" });
        }
      });
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    bindEvents();
    loadWorkflows().catch((err) => {
      setFeedback(`Không thể tải sơ đồ quy trình: ${err.message}`, true);
    });
  });
})();
