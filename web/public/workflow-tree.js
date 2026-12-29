/* Pure DOM + SVG Interactive Workflow Tree Renderer (CSP-Strict, zero external libraries).
 * Uses exclusively createElement, createElementNS, textContent, and replaceChildren.
 */
(function (global) {
  "use strict";

  const SVG_NS = "http://www.w3.org/2000/svg";

  const NODE_DIMENSIONS = Object.freeze({
    completed: { w: 168, h: 92 },
    active: { w: 178, h: 98 },
    waiting: { w: 178, h: 92 },
    condition_pill: { w: 158, h: 56 },
    action_yellow: { w: 164, h: 54 },
    action_yellow_lock: { w: 176, h: 60 },
    condition_box: { w: 196, h: 120 },
    mini_event: { w: 146, h: 54 },
    notify: { w: 146, h: 54 },
    email: { w: 156, h: 58 },
    cancel: { w: 166, h: 58 },
    finish: { w: 168, h: 62 },
  });

  const LOCK_BADGE_TYPES = new Set([
    "action_yellow",
    "action_yellow_lock",
    "active",
    "waiting",
    "mini_event",
  ]);

  const STATUS_GLYPHS = Object.freeze({
    completed: "✓",
    active: "→",
    waiting: "◷",
    cancel: "✕",
    finish: "✓",
  });

  function createSvgEl(tag, attrs) {
    const el = document.createElementNS(SVG_NS, tag);
    if (attrs) {
      const keys = Object.keys(attrs);
      for (let i = 0; i < keys.length; i++) {
        el.setAttribute(keys[i], String(attrs[keys[i]]));
      }
    }
    return el;
  }

  function getNodeSize(type) {
    return NODE_DIMENSIONS[type] || NODE_DIMENSIONS.waiting;
  }

  function canRolePerformNode(role, node, rbacMatrix) {
    if (!role || role === "AUTO") return true;
    const mods = rbacMatrix && rbacMatrix[role];
    if (!Array.isArray(mods)) return false;
    const moduleOk = mods.includes(node.requiredModule);
    const roleOk = Array.isArray(node.allowedRoles) && node.allowedRoles.includes(role);
    return moduleOk && roleOk;
  }

  function wrapLines(text, maxChars, maxLines) {
    const words = String(text || "").split(/\s+/).filter(Boolean);
    const lines = [];
    let current = "";
    for (let i = 0; i < words.length; i++) {
      const candidate = current ? current + " " + words[i] : words[i];
      if (candidate.length <= maxChars) {
        current = candidate;
      } else {
        if (current) lines.push(current);
        current = words[i];
        if (lines.length === maxLines - 1) break;
      }
    }
    if (current && lines.length < maxLines) lines.push(current);
    if (lines.length === maxLines && words.length > 0) {
      const last = lines[maxLines - 1];
      if (last.length > maxChars - 1) {
        lines[maxLines - 1] = last.slice(0, maxChars - 1) + "…";
      }
    }
    return lines;
  }

  function buildArrowMarkers(defs) {
    const greenMarker = createSvgEl("marker", {
      id: "wf-arrow-green",
      viewBox: "0 0 10 10",
      refX: "8.5",
      refY: "5",
      markerWidth: "7",
      markerHeight: "7",
      orient: "auto-start-reverse",
    });
    greenMarker.appendChild(createSvgEl("path", { d: "M 0 1 L 10 5 L 0 9 z", fill: "#16a34a" }));
    defs.appendChild(greenMarker);

    const grayMarker = createSvgEl("marker", {
      id: "wf-arrow-gray",
      viewBox: "0 0 10 10",
      refX: "8.5",
      refY: "5",
      markerWidth: "7",
      markerHeight: "7",
      orient: "auto-start-reverse",
    });
    grayMarker.appendChild(createSvgEl("path", { d: "M 0 1 L 10 5 L 0 9 z", fill: "#94a3b8" }));
    defs.appendChild(grayMarker);
  }

  function buildEdgePath(fromNode, toNode, edge) {
    const fs = getNodeSize(fromNode.type);
    const ts = getNodeSize(toNode.type);
    const fromSide = edge.fromSide || (fromNode.type === "condition_box" && toNode.y > fromNode.y + 100 ? "bottom" : "right");
    const toSide = edge.toSide || (fromSide === "bottom" ? "top" : "left");

    let x1, y1, x2, y2, cx1, cy1, cx2, cy2;

    if (fromSide === "bottom" && toSide === "top") {
      x1 = fromNode.x + fs.w / 2;
      y1 = fromNode.y + fs.h;
      x2 = toNode.x + ts.w / 2;
      y2 = toNode.y;
      const midY = (y1 + y2) / 2;
      cx1 = x1;
      cy1 = midY;
      cx2 = x2;
      cy2 = midY;
    } else {
      x1 = fromNode.x + fs.w;
      y1 = fromNode.y + fs.h / 2;
      x2 = toNode.x;
      y2 = toNode.y + ts.h / 2;
      const dx = Math.max(42, Math.abs(x2 - x1) * 0.48);
      cx1 = x1 + dx;
      cy1 = y1;
      cx2 = x2 - dx;
      cy2 = y2;
    }

    const d = `M ${x1} ${y1} C ${cx1} ${cy1}, ${cx2} ${cy2}, ${x2} ${y2}`;
    const lx = (x1 + x2) / 2;
    const ly = (y1 + y2) / 2 - 7;
    return { d, lx, ly };
  }

  function addText(parent, text, attrs) {
    const t = createSvgEl("text", attrs);
    t.textContent = String(text);
    parent.appendChild(t);
    return t;
  }

  function renderNode(node, opts) {
    const size = getNodeSize(node.type);
    const isSelected = opts.selectedNodeId === node.id;
    const isAllowed = canRolePerformNode(opts.previewRole, node, opts.rbacMatrix);
    const g = createSvgEl("g", {
      class: `wf-node wf-node--${node.type}${isSelected ? " wf-node--selected" : ""}${!isAllowed ? " wf-node--locked" : ""}`,
      transform: `translate(${node.x}, ${node.y})`,
      tabindex: "0",
      role: "button",
      "data-node-id": node.id,
      "aria-label": `${node.code} ${node.title} (${node.type})`,
    });

    const rectRadius = node.type === "condition_pill" ? 28 : 12;
    g.appendChild(createSvgEl("rect", {
      class: "wf-node-bg",
      width: size.w,
      height: size.h,
      rx: rectRadius,
      ry: rectRadius,
    }));

    if (node.type === "completed" || node.type === "active" || node.type === "waiting") {
      // Top code + status glyph
      addText(g, `#${node.code}`, { class: "wf-node-code", x: 12, y: 19 });
      const statusText = STATUS_GLYPHS[node.type] || "◷";
      addText(g, statusText, {
        class: `wf-node-status wf-status--${node.type}`,
        x: LOCK_BADGE_TYPES.has(node.type) ? size.w - 34 : size.w - 14,
        y: 20,
        "text-anchor": "end",
      });

      // Title (up to 2 lines)
      const lines = wrapLines(node.title, 22, 2);
      for (let i = 0; i < lines.length; i++) {
        addText(g, lines[i], { class: "wf-node-title", x: 12, y: 38 + i * 15 });
      }

      // Avatar circle + owner
      g.appendChild(createSvgEl("circle", { class: "wf-avatar-bg", cx: 20, cy: size.h - 26, r: 9 }));
      addText(g, (node.avatar || "X").slice(0, 2), {
        class: "wf-avatar-text",
        x: 20,
        y: size.h - 23,
        "text-anchor": "middle",
      });
      addText(g, wrapLines(node.owner || "", 18, 1)[0] || "", {
        class: "wf-node-meta",
        x: 34,
        y: size.h - 23,
      });

      // Bottom bar: timestamp, attachments, comments
      addText(g, node.timestamp || "", { class: "wf-node-foot", x: 12, y: size.h - 7 });
      const counts = `📎 ${node.attachments || 0}  💬 ${node.comments || 0}`;
      addText(g, counts, { class: "wf-node-foot", x: size.w - 10, y: size.h - 7, "text-anchor": "end" });
    } else if (node.type === "condition_box") {
      addText(g, `◆ #${node.code}`, { class: "wf-node-code", x: 12, y: 20 });
      addText(g, wrapLines(node.title, 24, 1)[0] || "", { class: "wf-node-title", x: 12, y: 40 });
      g.appendChild(createSvgEl("rect", {
        class: "wf-rule-box",
        x: 10,
        y: 50,
        width: size.w - 20,
        height: 46,
        rx: 6,
      }));
      const ruleLines = wrapLines(node.rule || "true", 25, 2);
      for (let i = 0; i < ruleLines.length; i++) {
        addText(g, ruleLines[i], { class: "wf-rule-text", x: 16, y: 69 + i * 15 });
      }
      addText(g, node.owner || "Rule Engine", { class: "wf-node-foot", x: 12, y: size.h - 9 });
    } else if (
      node.type === "condition_pill" ||
      node.type === "action_yellow" ||
      node.type === "action_yellow_lock"
    ) {
      addText(g, "↳", { class: "wf-branch-badge", x: 11, y: size.h / 2 + 5 });
      const lines = wrapLines(node.title, 20, 2);
      const startY = lines.length === 1 ? size.h / 2 + 4 : size.h / 2 - 4;
      for (let i = 0; i < lines.length; i++) {
        addText(g, lines[i], { class: "wf-node-title-sm", x: 26, y: startY + i * 14 });
      }
      if (node.type === "action_yellow_lock") {
        addText(g, "RBAC", { class: "wf-lock-chip", x: 26, y: size.h - 8 });
      }
    } else {
      // mini_event, notify, email, cancel, finish
      const iconMap = {
        mini_event: "⚡",
        notify: "🔔",
        email: "✉️",
        cancel: "✕",
        finish: "✓",
      };
      addText(g, `${iconMap[node.type] || "•"} #${node.code}`, { class: "wf-node-code", x: 12, y: 20 });
      const lines = wrapLines(node.title, 20, 2);
      for (let i = 0; i < lines.length; i++) {
        addText(g, lines[i], { class: "wf-node-title-sm", x: 12, y: 38 + i * 14 });
      }
    }

    if (LOCK_BADGE_TYPES.has(node.type)) {
      g.appendChild(createSvgEl("circle", {
        class: isAllowed ? "wf-rbac-dot wf-rbac-dot--open" : "wf-rbac-dot wf-rbac-dot--closed",
        cx: size.w - 13,
        cy: 13,
        r: 10,
      }));
      addText(g, isAllowed ? "🔓" : "🔒", {
        class: "wf-rbac-glyph",
        x: size.w - 13,
        y: 17,
        "text-anchor": "middle",
      });
    }

    const selectHandler = function () {
      if (typeof opts.onSelectNode === "function") opts.onSelectNode(node);
    };
    g.addEventListener("click", selectHandler);
    g.addEventListener("keydown", function (ev) {
      if (ev.key === "Enter" || ev.key === " ") {
        ev.preventDefault();
        selectHandler();
      }
    });

    return g;
  }

  function renderWorkflowTree(container, tree, options) {
    const opts = options || {};
    const zoom = typeof opts.zoom === "number" ? opts.zoom : 0.85;
    const width = (tree.canvas && tree.canvas.width) || 1400;
    const height = (tree.canvas && tree.canvas.height) || 640;

    const svg = createSvgEl("svg", {
      class: "wf-svg-canvas",
      viewBox: `0 0 ${width} ${height}`,
      width: Math.round(width * zoom),
      height: Math.round(height * zoom),
      role: "img",
      "aria-label": tree.title || "Sơ đồ quy trình Xsoft CMMS",
    });

    const defs = createSvgEl("defs");
    buildArrowMarkers(defs);
    svg.appendChild(defs);

    // Subtle dot grid via pattern
    const pattern = createSvgEl("pattern", {
      id: "wf-dot-grid",
      width: "24",
      height: "24",
      patternUnits: "userSpaceOnUse",
    });
    pattern.appendChild(createSvgEl("circle", { cx: "2", cy: "2", r: "1", fill: "#cbd5e1" }));
    defs.appendChild(pattern);
    svg.appendChild(createSvgEl("rect", { width, height, fill: "url(#wf-dot-grid)" }));

    const nodesById = new Map();
    for (let i = 0; i < tree.nodes.length; i++) {
      nodesById.set(tree.nodes[i].id, tree.nodes[i]);
    }

    const edgesLayer = createSvgEl("g", { class: "wf-edges-layer" });
    for (let i = 0; i < tree.edges.length; i++) {
      const edge = tree.edges[i];
      const fromNode = nodesById.get(edge.from);
      const toNode = nodesById.get(edge.to);
      if (!fromNode || !toNode) continue;

      const style = edge.style || "dashed";
      const geom = buildEdgePath(fromNode, toNode, edge);
      const pathAttrs = {
        class: `wf-edge wf-edge--${style}`,
        d: geom.d,
        fill: "none",
        "marker-end": style === "dashed" ? "url(#wf-arrow-gray)" : "url(#wf-arrow-green)",
      };
      if (style === "solid-green") {
        pathAttrs.stroke = "#16a34a";
        pathAttrs["stroke-width"] = "2.1";
      } else if (style === "dashed-green") {
        pathAttrs.stroke = "#16a34a";
        pathAttrs["stroke-width"] = "1.8";
        pathAttrs["stroke-dasharray"] = "5 4";
      } else {
        pathAttrs.stroke = "#94a3b8";
        pathAttrs["stroke-width"] = "1.8";
        pathAttrs["stroke-dasharray"] = "5 4";
      }
      edgesLayer.appendChild(createSvgEl("path", pathAttrs));

      if (edge.label) {
        const labelText = String(edge.label);
        const estW = Math.max(46, labelText.length * 6.2 + 12);
        edgesLayer.appendChild(createSvgEl("rect", {
          class: "wf-edge-label-bg",
          x: geom.lx - estW / 2,
          y: geom.ly - 10,
          width: estW,
          height: 15,
          rx: 7,
        }));
        addText(edgesLayer, labelText, {
          class: `wf-edge-label wf-edge-label--${style}`,
          x: geom.lx,
          y: geom.ly + 1,
          "text-anchor": "middle",
        });
      }
    }
    svg.appendChild(edgesLayer);

    const nodesLayer = createSvgEl("g", { class: "wf-nodes-layer" });
    for (let i = 0; i < tree.nodes.length; i++) {
      nodesLayer.appendChild(renderNode(tree.nodes[i], opts));
    }
    svg.appendChild(nodesLayer);

    container.replaceChildren(svg);
    return svg;
  }

  global.XsoftWorkflowRenderer = Object.freeze({
    NODE_DIMENSIONS,
    LOCK_BADGE_TYPES,
    canRolePerformNode,
    renderWorkflowTree,
  });
})(window);
