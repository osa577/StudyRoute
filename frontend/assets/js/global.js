/* Shared application shell and UI utilities. */
(() => {
  "use strict";

  const paths = {
    cap: '<path d="M2 9l10-5 10 5-10 5L2 9zM6 11v6c3 3 9 3 12 0v-6M22 9v6"/>',
    dashboard:
      '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
    book: '<path d="M4 19V5a2 2 0 012-2h14v16H6a2 2 0 000 4h14M8 7h8"/>',
    route:
      '<circle cx="6" cy="5" r="2"/><circle cx="18" cy="19" r="2"/><path d="M6 7v6a3 3 0 003 3h6a3 3 0 003-3V5M15 8l3-3 3 3"/>',
    debt: '<path d="M3 17l6-6 4 4 8-10M16 5h5v5M3 21h18"/>',
    recovery:
      '<path d="M3 12a9 9 0 109-9 9 9 0 00-6 2.3L3 8M3 3v5h5M12 7v5l3 2"/>',
    simulator:
      '<path d="M4 4v16M4 9h8l5-5h3M12 9l5 5h3M17 1l3 3-3 3M17 11l3 3-3 3"/>',
    calendar:
      '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M7 3v4M17 3v4M3 10h18"/>',
    chart: '<path d="M3 3v18h18M8 16v-4M13 16V8M18 16V5"/>',
    settings:
      '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2"/>',
    logout: '<path d="M10 4H4v16h6M9 12h12M17 8l4 4-4 4"/>',
    menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
    panel:
      '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M9 4v16M16 9l-3 3 3 3"/>',
    check: '<path d="M5 12l4 4L19 6"/>',
    lock: '<rect x="5" y="10" width="14" height="11" rx="2"/><path d="M8 10V7a4 4 0 018 0v3"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 7h.01"/>',
    close: '<path d="M6 6l12 12M6 18L18 6"/>',
  };

  const icon = (name) =>
    `<svg class="icon" viewBox="0 0 24 24" aria-hidden="true">${paths[name] || paths.info}</svg>`;

  const navigation = [
    [
      "Workspace",
      [
        ["dashboard", "Dashboard"],
        ["subjects", "Subjects & Topics", "book"],
        ["route", "Learning Route"],
        ["debt", "Learning Debt"],
        ["recovery", "Recovery Planner"],
        ["simulator", "What-If Simulator"],
        ["calendar", "Study Calendar"],
        ["analytics", "Analytics", "chart"],
      ],
    ],
    [
      "Account",
      [
        ["settings", "Settings"],
        ["logout", "Logout"],
      ],
    ],
  ];

  const layout = document.querySelector(".app-layout");

  if (!layout) return;

  const sidebar = document.querySelector(".app-sidebar");
  const header = document.querySelector(".app-header");
  const page = layout.dataset.page;

  // Maintain separation between live and mock preview pages.
  const live = layout.dataset.mode === "live";

  const available = live
    ? {
        dashboard: "dashboard.html",
        subjects: "subjects-live.html",
        route: "route-interactive-live.html",
        debt: "debt-detector.html",
        recovery: "recovery-planner.html",
        calendar: "study-planner.html",
        simulator: "what-if-simulator.html",
        settings: "profile.html",
      }
    : {
        route: "route-generator.html",
        subjects: "subjects-topics.html",
      };

  sidebar.innerHTML = `
        <div class="brand">
            <span class="brand-mark">${icon("cap")}</span>
            <div class="brand-copy">
                <div class="brand-name">StudyRoute</div>
                <span class="brand-tagline">
                    Better Plans. Clearer Paths.<br>
                    Smarter Learning.
                </span>
            </div>
        </div>

        <nav aria-label="Main navigation">
            ${navigation
              .map(
                ([group, items]) => `
                <p class="nav-heading">${group}</p>

                <ul class="nav-list">
                    ${items
                      .map(
                        ([key, label, symbol]) => `
                        <li>
                            ${
                              available[key]
                                ? `
                                <a class="nav-item"
                                   href="${available[key]}"
                                   ${page === key ? 'aria-current="page"' : ""}
                                   aria-label="${label}"
                                   title="${label}">
                                    ${icon(symbol || key)}
                                    <span class="nav-label">${label}</span>
                                </a>
                            `
                                : live && key === "logout"
                                  ? `
                                <button class="nav-item nav-logout"
                                        type="button"
                                        data-auth-logout>
                                    ${icon("logout")}
                                    <span class="nav-label">Logout</span>
                                </button>
                            `
                                  : `
                                <span class="nav-item pending"
                                      title="${label} — pending">
                                    ${icon(symbol || key)}
                                    <span class="nav-label">${label}</span>
                                    <span class="nav-status">Soon</span>
                                </span>
                            `
                            }
                        </li>
                    `,
                      )
                      .join("")}
                </ul>
            `,
              )
              .join("")}
        </nav>

        <div class="sidebar-note">
            StudyRoute · ${live ? "Live account" : "Development preview"}<br>
            Shared design system V3.0
        </div>
    `;

  header.innerHTML = `
        <div class="header-left">
            <button class="btn btn-icon desktop-nav"
                    aria-label="Collapse sidebar"
                    aria-expanded="true"
                    aria-controls="app-sidebar">
                ${icon("panel")}
            </button>

            <button class="btn btn-icon mobile-nav"
                    aria-label="Open navigation"
                    aria-expanded="false"
                    aria-controls="app-sidebar">
                ${icon("menu")}
            </button>

            <div class="header-context">
                Workspace /
                <strong>${
                  page === "route"
                    ? "Learning Route"
                    : page === "subjects"
                      ? "Subjects &amp; Topics"
                      : page === "settings"
                        ? "Settings"
                        : page === "dashboard"
                          ? "Dashboard"
                          : page === "calendar"
                            ? "Study Calendar"
                            : page === "simulator"
                              ? "What-If Simulator"
                              : "StudyRoute"
                }</strong>
            </div>
        </div>

        <div class="header-right">
            ${
              live
                ? '<span class="badge badge-neutral" data-account-name>Account</span>'
                : `
                    <span class="badge badge-neutral">Mock preview</span>
                    <button class="btn btn-outline" data-preview-info>
                        ${icon("info")} About preview
                    </button>
                `
            }
        </div>
    `;

  const mobile = header.querySelector(".mobile-nav");
  const desktop = header.querySelector(".desktop-nav");
  const overlay = document.querySelector(".nav-overlay");
  const main = document.querySelector(".app-main");

  function closeDrawer(restore = true) {
    layout.classList.remove("drawer-open");
    mobile.setAttribute("aria-expanded", "false");
    main.inert = false;

    if (restore) mobile.focus();
  }

  mobile.addEventListener("click", () => {
    layout.classList.add("drawer-open");
    mobile.setAttribute("aria-expanded", "true");
    main.inert = true;
    sidebar.querySelector("a")?.focus();
  });

  overlay.addEventListener("click", () => closeDrawer());

  desktop.addEventListener("click", () => {
    const collapsed = layout.classList.toggle("sidebar-collapsed");

    desktop.setAttribute("aria-expanded", String(!collapsed));
    desktop.setAttribute(
      "aria-label",
      collapsed ? "Expand sidebar" : "Collapse sidebar",
    );
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && layout.classList.contains("drawer-open")) {
      closeDrawer();
    }

    if (event.key === "Tab" && layout.classList.contains("drawer-open")) {
      const links = [
        ...sidebar.querySelectorAll("a[href],button:not(:disabled)"),
      ];

      if (
        links.length === 1 ||
        (event.shiftKey && document.activeElement === links[0]) ||
        (!event.shiftKey && document.activeElement === links.at(-1))
      ) {
        event.preventDefault();
        (event.shiftKey ? links.at(-1) : links[0])?.focus();
      }
    }
  });

  matchMedia("(min-width:1024px)").addEventListener("change", (event) => {
    if (event.matches && layout.classList.contains("drawer-open")) {
      closeDrawer(false);
    }
  });

  const dialog = document.querySelector("#preview-dialog");

  // Preview controls are not present on live account pages.
  header
    .querySelector("[data-preview-info]")
    ?.addEventListener("click", () => dialog?.showModal());

  const toastRegion = document.querySelector("#toast-region");

  function notify(message) {
    // Keep feedback visible without covering the workspace.
    const existing = [...toastRegion.children];

    while (existing.length >= 2) {
      const candidate = existing.find(
        (t) => !t.contains(document.activeElement),
      );

      if (!candidate) break;

      candidate.remove();
      existing.splice(existing.indexOf(candidate), 1);
    }

    const toast = document.createElement("div");
    toast.className = "toast";

    const text = document.createElement("span");
    text.textContent = message;

    const close = document.createElement("button");
    close.type = "button";
    close.setAttribute("aria-label", "Dismiss notification");
    close.innerHTML = icon("close");

    let timer;

    const clear = () => clearTimeout(timer);

    const remove = () => {
      clear();
      toast.remove();
    };

    const schedule = () => {
      clear();

      if (!toast.matches(":hover") && !toast.contains(document.activeElement)) {
        timer = setTimeout(remove, 6500);
      }
    };

    close.addEventListener("click", remove);
    toast.addEventListener("pointerenter", clear);
    toast.addEventListener("pointerleave", schedule);
    toast.addEventListener("focusin", clear);
    toast.addEventListener("focusout", () => queueMicrotask(schedule));

    toast.append(text, close);
    toastRegion.append(toast);
    schedule();
  }

  document.querySelectorAll("[data-icon]").forEach((el) => {
    el.innerHTML = icon(el.dataset.icon);
  });

  window.StudyRouteUI = Object.freeze({
    icon,
    notify,
    openDialog: (element) => element.showModal(),
    closeDialog: (element) => element.close(),
  });
})();
