/* Live route workspace. Java supplies the learning order and eligibility; JS only renders. */
import { createRouteApi, getSharedCsrfToken } from "./route-generator-api.js";
(() => {
  "use strict";
  const api = createRouteApi({ getCsrfToken: () => getSharedCsrfToken() });
  const auth = window.StudyRouteAuth;
  const state = { subjects: [], topics: [], edges: [] };
  const $ = (id) => document.getElementById(id),
    notify = (msg) => window.StudyRouteUI.notify(msg);
  const node = (tag, text, cls) => {
    const n = document.createElement(tag);
    if (text !== undefined) n.textContent = text;
    if (cls) n.className = cls;
    return n;
  };
  const svg = (tag, attrs = {}, text) => {
    const n = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    if (text !== undefined) n.textContent = text;
    return n;
  };
  const button = (text, fn, cls = "btn-outline") => {
    const b = node("button", text, "btn " + cls);
    b.type = "button";
    b.addEventListener("click", fn);
    return b;
  };
  const topic = (id) => state.topics.find((t) => t.topicId === id),
    name = (id) => topic(id)?.topicName ?? "Unknown topic",
    subject = (id) =>
      state.subjects.find((s) => s.subjectId === id)?.subjectName ??
      "Unknown subject";
  const styles = {
    Completed: "success",
    "Ready to study": "info",
    Blocked: "neutral",
    Inconsistent: "warning",
  };
  const classes = {
    Completed: "completed",
    "Ready to study": "eligible",
    Blocked: "blocked",
    Inconsistent: "inconsistent",
  };
  const badge = (status) =>
    node("span", status, "badge badge-" + styles[status]);
  let selected = null;
  const viewport = $("graph-viewport"),
    graph = $("graph");
  let graphWidth = 460,
    graphHeight = 130,
    zoom = 1,
    fitMode = true,
    drag = null;
  const minZoom = 0.05,
    maxZoom = 2;
  function applyZoom(value, preserveCenter = true) {
    const x = (viewport.scrollLeft + viewport.clientWidth / 2) / zoom;
    const y = (viewport.scrollTop + viewport.clientHeight / 2) / zoom;
    zoom = Math.max(minZoom, Math.min(maxZoom, value));
    graph.style.width = `${graphWidth * zoom}px`;
    graph.style.height = `${graphHeight * zoom}px`;
    $("zoom-level").textContent = `${Math.round(zoom * 100)}%`;
    $("zoom-out").disabled = zoom <= minZoom + 0.0001;
    $("zoom-in").disabled = zoom >= maxZoom - 0.0001;
    if (preserveCenter) {
      viewport.scrollLeft = x * zoom - viewport.clientWidth / 2;
      viewport.scrollTop = y * zoom - viewport.clientHeight / 2;
    } else {
      viewport.scrollLeft = 0;
      viewport.scrollTop = 0;
    }
  }
  // Fit the whole diagram, including tall graphs, into the fixed-height canvas.
  function fitWhole() {
    fitMode = true;
    applyZoom(
      Math.min(
        1,
        viewport.clientWidth / graphWidth,
        viewport.clientHeight / graphHeight,
      ),
      false,
    );
  }
  $("zoom-in").addEventListener("click", () => {
    fitMode = false;
    applyZoom(zoom * 1.25);
  });
  $("zoom-out").addEventListener("click", () => {
    fitMode = false;
    applyZoom(zoom / 1.25);
  });
  $("zoom-fit").addEventListener("click", fitWhole);
  $("zoom-reset").addEventListener("click", () => {
    fitMode = false;
    applyZoom(1, false);
  });
  viewport.addEventListener("pointerdown", (e) => {
    if (
      e.pointerType !== "mouse" ||
      e.button !== 0 ||
      e.target.closest(".lr-node-interactive")
    )
      return;
    // Leave native scrollbar interaction alone.
    const rect = viewport.getBoundingClientRect();
    if (
      e.clientX >= rect.left + viewport.clientLeft + viewport.clientWidth ||
      e.clientY >= rect.top + viewport.clientTop + viewport.clientHeight
    )
      return;
    drag = {
      id: e.pointerId,
      x: e.clientX,
      y: e.clientY,
      left: viewport.scrollLeft,
      top: viewport.scrollTop,
    };
    viewport.setPointerCapture(e.pointerId);
    viewport.classList.add("lr-panning");
    e.preventDefault();
  });
  viewport.addEventListener("pointermove", (e) => {
    if (drag?.id !== e.pointerId) return;
    viewport.scrollLeft = drag.left - (e.clientX - drag.x);
    viewport.scrollTop = drag.top - (e.clientY - drag.y);
  });
  function endPan(e) {
    if (drag?.id !== e.pointerId) return;
    drag = null;
    viewport.classList.remove("lr-panning");
    if (viewport.hasPointerCapture(e.pointerId))
      viewport.releasePointerCapture(e.pointerId);
  }
  for (const type of ["pointerup", "pointercancel", "lostpointercapture"])
    viewport.addEventListener(type, endPan);
  viewport.addEventListener("keydown", (e) => {
    if (e.target !== viewport) return;
    const offsets = {
      ArrowLeft: [-50, 0],
      ArrowRight: [50, 0],
      ArrowUp: [0, -50],
      ArrowDown: [0, 50],
    };
    if (offsets[e.key]) {
      e.preventDefault();
      viewport.scrollBy(...offsets[e.key]);
    }
  });
  if (window.ResizeObserver)
    new ResizeObserver(() => {
      if (fitMode) fitWhole();
    }).observe(viewport);
  else
    window.addEventListener("resize", () => {
      if (fitMode) fitWhole();
    });
  function inspect(result, id) {
    selected = id;
    const area = $("node-details");
    area.replaceChildren();
    for (const g of graph.querySelectorAll(".lr-node-interactive")) {
      const active = Number(g.dataset.topicId) === id;
      g.classList.toggle("lr-selected", active);
      g.setAttribute("aria-pressed", String(active));
    }
    if (!result.scoped.includes(id)) {
      selected = null;
      area.textContent = "Select a topic to inspect it.";
      return;
    }
    const t = topic(id);
    area.append(
      node("h3", t.topicName),
      node(
        "p",
        `${subject(t.subjectId)} · ${t.estimatedMinutes} min · ${result.status.get(id)}`,
        "muted",
      ),
      node(
        "p",
        "Direct prerequisites: " +
          (result.incoming.get(id).map(name).join(", ") || "None"),
      ),
      node(
        "p",
        "Missing prerequisites: " +
          (result.status.get(id) === "Inconsistent"
            ? "See prerequisite chain; exact missing list not returned for completed topics."
            : result.missing(id).map(name).join(", ") || "None"),
      ),
      node(
        "p",
        "Direct dependent topics: " +
          (state.edges
            .filter(([a]) => a === id)
            .map(([, b]) => name(b))
            .join(", ") || "None"),
      ),
      node("p", t.description || "No description provided.", "muted"),
    );
  }
  function draw(result) {
    const graph = $("graph");
    graph.replaceChildren();
    const layers = new Map(),
      coords = new Map();
    for (const id of result.scoped) {
      const d = result.depth.get(id);
      if (!layers.has(d)) layers.set(d, []);
      layers.get(d).push(id);
    }
    let width = 460,
      height = 130;
    for (const [d, ids] of layers) {
      width = Math.max(width, ids.length * 236 + 28);
      height = Math.max(height, d * 108 + 96);
    }
    graphWidth = width;
    graphHeight = height;
    graph.setAttribute("viewBox", `0 0 ${width} ${height}`);
    graph.setAttribute("width", width);
    graph.setAttribute("height", height);
    if (fitMode) fitWhole();
    else applyZoom(zoom, false);
    const defs = svg("defs"),
      marker = svg("marker", {
        id: "arrow",
        viewBox: "0 0 10 10",
        refX: 9,
        refY: 5,
        markerWidth: 7,
        markerHeight: 7,
        orient: "auto",
      });
    marker.append(
      svg("path", { d: "M0 0L10 5L0 10z", fill: "var(--text-muted)" }),
    );
    defs.append(marker);
    graph.append(defs);
    if (!result.scoped.length) {
      graph.append(
        svg(
          "text",
          {
            x: width / 2,
            y: 65,
            "text-anchor": "middle",
            class: "lr-node-title",
          },
          "No topics to display",
        ),
      );
      return;
    }
    for (const [d, ids] of layers)
      ids.forEach((id, i) =>
        coords.set(id, {
          x: (width - ((ids.length - 1) * 236 + 208)) / 2 + i * 236,
          y: 20 + d * 108,
        }),
      );
    const edges = svg("g", { class: "lr-edge", "marker-end": "url(#arrow)" });
    for (const [a, b] of state.edges) {
      if (!coords.has(a) || !coords.has(b)) continue;
      const p = coords.get(a),
        q = coords.get(b),
        mid = p.y + 62 + Math.min(24, (q.y - p.y - 62) / 2);
      edges.append(
        svg("path", {
          d: `M${p.x + 104} ${p.y + 62} V${mid} H${q.x + 104} V${q.y}`,
        }),
      );
    }
    graph.append(edges);
    for (const id of result.scoped) {
      const p = coords.get(id),
        status = result.status.get(id),
        label = name(id),
        g = svg("g", {
          transform: `translate(${p.x} ${p.y})`,
          class: "lr-node-interactive",
          role: "button",
          tabindex: 0,
          "data-topic-id": id,
          "aria-pressed": "false",
          "aria-label": `${label}, ${status}`,
        });
      g.append(
        svg("title", {}, label),
        svg("rect", {
          width: 208,
          height: 62,
          rx: 10,
          class: "lr-node lr-node-" + classes[status],
        }),
        svg(
          "text",
          { x: 104, y: 25, "text-anchor": "middle", class: "lr-node-title" },
          label.length > 24 ? label.slice(0, 23) + "…" : label,
        ),
        svg(
          "text",
          { x: 104, y: 45, "text-anchor": "middle", class: "lr-node-status" },
          status,
        ),
      );
      g.addEventListener("click", () => inspect(result, id));
      g.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          inspect(result, id);
        }
      });
      graph.append(g);
    }
  }

  const content = $("route-content"),
    logout = document.querySelector("[data-auth-logout]");
  const account = document.querySelector("[data-account-name]");
  let busy = false,
    loaded = false,
    generation = 0,
    pendingEdge = null,
    lastResult = null;
  function notice(title, message, kind = "info") {
    $("route-notice").className = "alert alert-" + kind;
    $("route-state").textContent = title;
    $("route-message").textContent = message;
  }
  function controls() {
    $("refresh-live").disabled = busy;
    logout.disabled = busy;
    $("scope").disabled = busy || !loaded;
    $("include-completed").disabled = busy || !loaded;
    $("generate").disabled = busy || !loaded;
    $("open-edge").disabled = busy || !loaded || state.topics.length < 2;
    $("edge-form").querySelector("button[type=submit]").disabled = busy;
    $("cancel-edge").disabled = busy;
    $("edge-rows")
      .querySelectorAll("button")
      .forEach((b) => (b.disabled = busy || !loaded));
    $("topic-rows")
      .querySelectorAll("[data-progress-action]")
      .forEach((b) => (b.disabled = busy || !loaded));
  }
  function clear() {
    loaded = false;
    lastResult = null;
    content.hidden = true;
    selected = null;
    state.subjects = [];
    state.topics = [];
    state.edges = [];
    for (const id of [
      "graph",
      "route-list",
      "edge-rows",
      "topic-rows",
      "scope",
    ])
      $(id).replaceChildren();
    $("node-details").textContent = "Select a topic to inspect it.";
    account.textContent = "Account";
    controls();
  }
  function expired(error) {
    if (error.status === 401) {
      clear();
      location.replace("login.html?notice=expired");
      return true;
    }
    return false;
  }
  function setScope(previous) {
    const select = $("scope");
    select.replaceChildren(new Option("All subjects", ""));
    state.subjects.forEach((s) =>
      select.add(new Option(s.subjectName, String(s.subjectId))),
    );
    if ([...select.options].some((o) => o.value === previous))
      select.value = previous;
  }
  function renderEdges() {
    const rows = $("edge-rows");
    rows.replaceChildren();
    for (const [a, b] of state.edges) {
      const row = node("tr"),
        actions = node("td");
      actions.append(
        button(
          "Remove",
          () => {
            if (busy || !loaded) return;
            pendingEdge = [a, b];
            $("confirm-message").textContent =
              `Remove prerequisite “${name(a)} → ${name(b)}”?`;
            $("confirm-dialog").returnValue = "";
            $("confirm-dialog").showModal();
          },
          "btn-danger",
        ),
      );
      row.append(node("td", name(a)), node("td", name(b)), actions);
      rows.append(row);
    }
    $("edge-empty").hidden = state.edges.length > 0;
  }
  // The backend returns the entire scoped topological order (including completed topics).
  // Use that order only to position nodes; never recalculate eligibility or study order in JS.
  function present(result) {
    if (
      !result.valid ||
      result.hasCycle ||
      !Array.isArray(result.recommendedOrder) ||
      !Array.isArray(result.eligibleTopics) ||
      !Array.isArray(result.blockedTopics) ||
      !Array.isArray(result.inconsistentCompletedTopics)
    )
      throw new Error("Unexpected route response.");
    const scoped = result.recommendedOrder.map((r) => r.topicId),
      scopedSet = new Set(scoped);
    const byId = new Map(state.topics.map((t) => [t.topicId, t]));
    if (
      scopedSet.size !== scoped.length ||
      scoped.some((id) => !byId.has(id)) ||
      result.totalTopics !== scoped.length
    )
      throw new Error(
        "Academic records changed during loading. Refresh to retrieve a consistent view.",
      );
    const incoming = new Map(state.topics.map((t) => [t.topicId, []]));
    for (const [a, b] of state.edges) {
      if (!incoming.has(a) || !incoming.has(b))
        throw new Error(
          "Academic records changed during loading. Refresh to retry.",
        );
      incoming.get(b).push(a);
    }
    const depth = new Map();
    for (const id of scoped) {
      let d = 0;
      for (const parent of incoming.get(id)) {
        if (!depth.has(parent))
          throw new Error(
            "Prerequisite records changed during loading. Refresh to retry.",
          );
        d = Math.max(d, depth.get(parent) + 1);
      }
      depth.set(id, d);
    }
    const eligible = new Set(result.eligibleTopics),
      inconsistent = new Set(result.inconsistentCompletedTopics),
      missing = new Map(
        result.blockedTopics.map((b) => [b.topicId, b.missingPrerequisiteIds]),
      );
    const status = new Map();
    for (const id of scoped) {
      const t = byId.get(id);
      if (inconsistent.has(id)) status.set(id, "Inconsistent");
      else if (t.completionStatus === "COMPLETED") status.set(id, "Completed");
      else if (eligible.has(id)) status.set(id, "Ready to study");
      else if (missing.has(id)) status.set(id, "Blocked");
      else
        throw new Error("Progress changed during loading. Refresh to retry.");
    }
    const recorded = scoped.filter(
      (id) => byId.get(id).completionStatus === "COMPLETED",
    ).length;
    if (recorded !== result.completedTopics)
      throw new Error("Progress changed during loading. Refresh to retry.");
    const r = {
      scoped,
      incoming,
      depth,
      status,
      missing: (id) => missing.get(id) ?? [],
    };
    const total = result.totalTopics,
      completed = result.completedTopics,
      percent = total ? Math.round((completed / total) * 100) : 0;
    $("total").textContent = total;
    $("completed").textContent = completed;
    $("eligible").textContent = result.eligibleTopics.length;
    $("blocked").textContent = result.blockedTopics.length;
    $("percent").textContent = percent + "%";
    $("progress").setAttribute("aria-valuenow", percent);
    $("progress").firstElementChild.style.width = percent + "%";
    const remainingCount = total - completed;
    const remainingMinutes = scoped
      .filter((id) => byId.get(id).completionStatus !== "COMPLETED")
      .reduce((sum, id) => sum + byId.get(id).estimatedMinutes, 0);
    $("remaining").textContent =
      `${remainingCount} incomplete ${remainingCount === 1 ? "topic" : "topics"} · ${remainingMinutes} min remaining`;
    $("inconsistent").hidden = !inconsistent.size;
    $("inconsistent").textContent =
      "Recorded completed topics have missing prerequisite chains: " +
      [...inconsistent].map(name).join(", ") +
      ". Review these records.";
    $("route-error").hidden = true;
    $("graph-status").textContent = "Acyclic";
    $("graph-status").className = "badge badge-success";
    draw(r);
    inspect(r, selected);
    const list = $("route-list");
    list.replaceChildren();
    const order = result.recommendedOrder.filter(
      (item) =>
        $("include-completed").checked ||
        byId.get(item.topicId).completionStatus !== "COMPLETED",
    );
    if (!order.length)
      list.append(
        node(
          "li",
          total ? "No remaining topics in this scope." : "No topics yet.",
          "empty-state",
        ),
      );
    order.forEach((item, i) => {
      const t = byId.get(item.topicId),
        li = node("li"),
        copy = node("div", undefined, "lr-route-copy");
      copy.append(
        node("h3", item.topicName),
        node("p", `${subject(t.subjectId)} · ${item.estimatedMinutes} min`),
        badge(status.get(t.topicId)),
      );
      li.append(node("span", i + 1, "lr-step"), copy);
      list.append(li);
    });
    const rows = $("topic-rows");
    rows.replaceChildren();
    for (const id of scoped) {
      const t = byId.get(id),
        row = node("tr"),
        cell = node("td"),
        actions = node("td");
      const recorded = t.completionStatus ?? "NOT_STARTED";
      cell.append(badge(status.get(id)));
      const addAction = (label, next) => {
        const b = button(label, () => {
          if (busy || !loaded) return;
          mutate(
            () => api.updateTopicProgress(id, next),
            "Learning progress updated.",
            null,
            (message) =>
              notice("Progress update not completed", message, "warning"),
          );
        });
        b.dataset.progressAction = "true";
        b.setAttribute("aria-label", `${label}: ${t.topicName}`);
        b.disabled = busy || !loaded;
        actions.append(b);
      };
      // Readiness is derived from Java. Do not mark a blocked topic complete from this page.
      if (status.get(id) === "Ready to study") {
        if (recorded === "NOT_STARTED")
          addAction("Start studying", "IN_PROGRESS");
        addAction("Mark complete", "COMPLETED");
      }
      if (recorded !== "NOT_STARTED")
        addAction(
          recorded === "COMPLETED" ? "Reopen" : "Reset progress",
          "NOT_STARTED",
        );
      if (!actions.childNodes.length)
        actions.textContent = "Complete prerequisites first";
      row.append(
        node("td", t.topicName),
        node("td", subject(t.subjectId)),
        cell,
        node(
          "td",
          status.get(id) === "Inconsistent"
            ? "Review prerequisite chain"
            : r.missing(id).map(name).join(", ") || "None",
        ),
        node("td", recorded),
        actions,
      );
      rows.append(row);
    }
    $("topic-empty").hidden = total > 0;
  }
  function invalidGraph() {
    lastResult = null;
    $("route-error").hidden = false;
    $("route-error").textContent =
      "The Java backend reports an invalid prerequisite graph. Remove the conflicting relationships and refresh.";
    $("inconsistent").hidden = true;
    $("graph-status").textContent = "Invalid";
    $("graph-status").className = "badge badge-danger";
    for (const id of ["graph", "route-list", "topic-rows"])
      $(id).replaceChildren();
    for (const id of ["total", "completed", "eligible", "blocked", "percent"])
      $(id).textContent = "—";
    $("progress").firstElementChild.style.width = "0%";
    $("progress").removeAttribute("aria-valuenow");
    $("remaining").textContent = "Route unavailable.";
    $("node-details").textContent =
      "Graph unavailable until the error is resolved.";
    $("topic-empty").hidden = true;
  }
  async function load(previous = $("scope").value) {
    const ticket = ++generation;
    clear();
    notice(
      "Loading learning route",
      "Retrieving current academic records and Java route analysis.",
    );
    const profile = await auth.profile();
    const [subjects, topics, graph, validation] = await Promise.all([
      api.listSubjects(),
      api.listTopics(),
      api.getGraph(),
      api.validateGraph(),
    ]);
    if (ticket !== generation) return false;
    if (
      !Array.isArray(subjects) ||
      !Array.isArray(topics) ||
      !Array.isArray(graph?.nodes) ||
      !Array.isArray(graph?.edges) ||
      typeof validation?.valid !== "boolean" ||
      typeof validation?.hasCycle !== "boolean"
    )
      throw new Error("Unexpected academic response.");
    state.subjects = subjects;
    state.topics = topics;
    state.edges = graph.edges.map((e) => [
      e.prerequisiteTopicId,
      e.dependentTopicId,
    ]);
    setScope(previous);
    account.textContent = profile.fullName;
    renderEdges();
    if (validation.valid && !validation.hasCycle) {
      const result = await api.generateRoute({
        subjectIds: $("scope").value ? [Number($("scope").value)] : [],
        includeCompleted: true,
      });
      if (ticket !== generation) return false;
      lastResult = result;
      present(result);
    } else invalidGraph();
    loaded = true;
    content.hidden = false;
    if (fitMode && lastResult) fitWhole();
    notice(
      lastResult ? "Live route loaded" : "Invalid prerequisite graph",
      lastResult
        ? "Java calculates your learning order and eligibility. Prerequisites and progress are saved to your account."
        : "Review and remove invalid prerequisite relationships.",
      lastResult ? "success" : "warning",
    );
    return true;
  }
  async function refresh() {
    if (busy) return;
    busy = true;
    controls();
    try {
      await load();
    } catch (error) {
      clear();
      if (!expired(error))
        notice(
          "Unable to load learning route",
          error.message || "Refresh to retry.",
          "warning",
        );
    } finally {
      busy = false;
      controls();
    }
  }
  async function mutate(operation, success, dialog, showError) {
    if (busy || !loaded) return;
    busy = true;
    controls();
    let saved = false;
    try {
      await operation();
      saved = true;
      if (dialog?.open) dialog.close();
      if (await load()) notify(success);
    } catch (error) {
      if (!expired(error)) {
        if (saved) {
          clear();
          notice(
            "Change saved; refresh required",
            "The change was accepted but the route could not be reloaded. Refresh before editing again.",
            "warning",
          );
        } else
          showError(
            error.message || "Request failed. Refresh before retrying.",
          );
      }
    } finally {
      busy = false;
      controls();
    }
  }
  $("open-edge").addEventListener("click", () => {
    if (busy || !loaded) return;
    for (const id of ["required", "dependent"]) {
      $(id).replaceChildren(new Option("Select topic", ""));
      state.topics.forEach((t) =>
        $(id).add(
          new Option(
            `${t.topicName} — ${subject(t.subjectId)}`,
            String(t.topicId),
          ),
        ),
      );
    }
    $("edge-error").textContent = "";
    $("edge-dialog").showModal();
  });
  $("cancel-edge").addEventListener("click", () => {
    if (!busy) $("edge-dialog").close();
  });
  $("edge-dialog").addEventListener("cancel", (e) => {
    if (busy) e.preventDefault();
  });
  $("edge-form").addEventListener("submit", (e) => {
    e.preventDefault();
    if (busy || !loaded) return;
    const a = Number($("required").value),
      b = Number($("dependent").value);
    const fail = (message) => {
      $("edge-error").textContent = message;
    };
    fail("");
    if (!topic(a) || !topic(b) || a === b)
      return fail("Select two different topics.");
    mutate(
      () => api.createPrerequisite(a, b),
      "Prerequisite added.",
      $("edge-dialog"),
      fail,
    );
  });
  $("confirm-dialog").addEventListener("close", () => {
    const edge = pendingEdge;
    pendingEdge = null;
    if ($("confirm-dialog").returnValue === "confirm" && edge)
      mutate(
        () => api.deletePrerequisite(...edge),
        "Prerequisite removed.",
        null,
        (message) => notice("Removal not completed", message, "warning"),
      );
  });
  $("scope").addEventListener("change", refresh);
  $("generate").addEventListener("click", refresh);
  $("refresh-live").addEventListener("click", refresh);
  $("include-completed").addEventListener("change", () => {
    if (!busy && loaded && lastResult) present(lastResult);
  });
  logout.addEventListener("click", async () => {
    if (busy) return;
    busy = true;
    controls();
    try {
      await auth.logout();
      clear();
      location.replace("login.html?notice=logout");
    } catch (error) {
      if (!expired(error))
        notice("Sign-out failed", error.message || "Try again.", "warning");
    } finally {
      busy = false;
      controls();
    }
  });
  window.addEventListener("pagehide", () => {
    generation++;
    clear();
    if ($("edge-dialog").open) $("edge-dialog").close();
    pendingEdge = null;
    if ($("confirm-dialog").open) {
      $("confirm-dialog").returnValue = "cancel";
      $("confirm-dialog").close();
    }
  });
  window.addEventListener("pageshow", (e) => {
    if (e.persisted) {
      busy = false;
      refresh();
    }
  });
  refresh();
})();
