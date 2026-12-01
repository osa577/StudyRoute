(() => {
    'use strict';

    const api = window.StudyRouteDebtApi;
    const ui = window.StudyRouteDebtUI;

    const $ = id => document.getElementById(id);
    const escape = ui.escape;

    const dialog = $('plan-dialog');
    const form = $('plan-form');

    let plans = [];
    let selectedPlan = null;
    let recalculateId = null;
    let selectionVersion = 0;

    function badge(status) {
        const styles = {
            DRAFT: 'badge-neutral',
            ACTIVE: 'badge-info',
            IN_PROGRESS: 'badge-info',
            COMPLETED: 'badge-success',
            ARCHIVED: 'badge-neutral',
            PENDING: 'badge-neutral',
            CANCELLED: 'badge-neutral'
        };

        return `<span class="badge ${styles[status] || 'badge-neutral'}">
            ${escape(ui.label(status))}
        </span>`;
    }

    function renderPlans() {
        $('plan-count').textContent = plans.length;

        $('active-count').textContent =
            plans.filter(plan => plan.planStatus === 'ACTIVE').length;

        $('completed-count').textContent =
            plans.filter(plan => plan.planStatus === 'COMPLETED').length;

        $('draft-count').textContent =
            plans.filter(plan => plan.planStatus === 'DRAFT').length;

        const filter = $('plan-filter').value;

        const filtered = plans.filter(plan =>
            filter === 'ALL' || plan.planStatus === filter
        );

        $('no-plans').hidden = filtered.length !== 0;

        $('plan-list').innerHTML = filtered.map(plan => `
            <button type="button" class="ld-plan-button"
                    data-plan-id="${escape(plan.recoveryPlanId)}"
                    aria-pressed="${selectedPlan?.recoveryPlanId === plan.recoveryPlanId}">

                <strong>${escape(plan.planTitle)}</strong>

                <span class="ld-muted">
                    ${escape(ui.date(plan.generatedAt))}
                </span>

                ${badge(plan.planStatus)}

            </button>
        `).join('');
    }

    function planAction(label, status) {
        return `<button class="btn btn-outline" type="button"
                        data-plan-status="${status}">
                    ${label}
                </button>`;
    }

    function itemAction(item, label, status) {
        return `<button class="btn btn-outline" type="button"
                        data-item-id="${escape(item.recoveryItemId)}"
                        data-item-status="${status}">
                    ${label}
                </button>`;
    }

    function renderItem(item, planStatus) {
        const actions = [];

        if (planStatus === 'ACTIVE') {

            if (item.recoveryStatus === 'PENDING') {
                if (item.eligible) {
                    actions.push(itemAction(item, 'Start', 'IN_PROGRESS'));
                    actions.push(itemAction(item, 'Complete', 'COMPLETED'));
                }

                actions.push(itemAction(item, 'Cancel', 'CANCELLED'));
            }

            if (item.recoveryStatus === 'IN_PROGRESS') {
                if (item.eligible) {
                    actions.push(itemAction(item, 'Complete', 'COMPLETED'));
                }

                actions.push(itemAction(item, 'Return to pending', 'PENDING'));
                actions.push(itemAction(item, 'Cancel', 'CANCELLED'));
            }
        }

        const active = ['PENDING', 'IN_PROGRESS']
            .includes(item.recoveryStatus);

        return `
            <article class="ld-recovery-item">

                <div class="ld-card-top">
                    <div>
                        <h3>${escape(item.activityTitle)}</h3>
                        <p class="ld-muted">Topic #${escape(item.topicId)}</p>
                    </div>

                    <span class="ld-priority ld-${escape(
                        item.priorityCategory.toLowerCase()
                    )}">
                        ${escape(ui.label(item.priorityCategory))}
                    </span>
                </div>

                <p>${escape(item.recommendation)}</p>

                <div class="ld-reasons">
                    ${badge(item.recoveryStatus)}
                    <span class="badge badge-neutral">
                        Key: ${escape(item.priorityKey)}
                    </span>
                    <span class="badge badge-neutral">
                        ${escape(ui.duration(item.estimatedMinutes))}
                    </span>
                </div>

                <p class="ld-muted">
                    Reason: ${escape(item.debtReason)}
                </p>

                ${active && !item.eligible
                    ? `<div class="ld-blocked">
                        Complete prerequisite topics first:
                        ${escape(item.missingPrerequisiteIds.join(', '))}
                       </div>`
                    : ''}

                ${active && item.eligible
                    ? '<p class="badge badge-success">Currently eligible</p>'
                    : ''}

                <div class="ld-actions">
                    ${actions.join('')}
                </div>

            </article>
        `;
    }

    function renderDetails() {
        if (!selectedPlan) {
            $('no-selection').hidden = false;
            $('plan-details').hidden = true;
            return;
        }

        const plan = selectedPlan;

        const total = plan.items.length;

        const progress = total
            ? Math.round(plan.completedCount / total * 100)
            : 0;

        const actions = [];

        if (plan.planStatus === 'DRAFT') {
            actions.push(planAction('Activate plan', 'ACTIVE'));
        }

        if (plan.planStatus === 'ACTIVE') {
            const unfinished = plan.items.some(item =>
                ['PENDING', 'IN_PROGRESS'].includes(item.recoveryStatus)
            );

            if (!unfinished) {
                actions.push(planAction('Complete plan', 'COMPLETED'));
            }
        }

        if (plan.planStatus !== 'ARCHIVED') {
            actions.push(planAction('Archive plan', 'ARCHIVED'));
        }

        $('plan-details').innerHTML = `
            <div class="ld-card-top">

                <div>
                    <h2>${escape(plan.planTitle)}</h2>
                    <p class="ld-muted">
                        Generated ${escape(ui.date(plan.generatedAt))}
                    </p>
                </div>

                ${badge(plan.planStatus)}

            </div>

            <div class="ld-detail-grid">

                <div>
                    <span class="ld-muted">Recovery activities</span>
                    <strong>${total}</strong>
                </div>

                <div>
                    <span class="ld-muted">Estimated workload</span>
                    <strong>${escape(ui.duration(plan.totalEstimatedMinutes))}</strong>
                </div>

                <div>
                    <span class="ld-muted">Completed activities</span>
                    <strong>${plan.completedCount} / ${total}</strong>
                </div>

                <div>
                    <span class="ld-muted">Completion progress</span>
                    <strong>${progress}%</strong>

                    <div class="ld-meter">
                        <span style="width:${progress}%"></span>
                    </div>
                </div>

            </div>

            <div class="ld-actions ld-section">

                ${actions.join('')}

                <button type="button" class="btn btn-outline"
                        data-action="recalculate">
                    Recalculate
                </button>

                <button type="button" class="btn btn-outline"
                        data-action="refresh">
                    Refresh
                </button>

            </div>

            ${plan.planStatus === 'DRAFT'
                ? '<p class="ld-muted">Activate this draft before updating item progress.</p>'
                : ''}

            <p class="ld-muted">
                Completing a recovery activity does not automatically update
                topic mastery. Update topic learning progress separately.
            </p>

            <h2>Recovery activities</h2>

            ${total
                ? plan.items.map(item =>
                    renderItem(item, plan.planStatus)
                  ).join('')
                : '<p class="empty-state">No recovery activities are required in this plan.</p>'}
        `;

        $('no-selection').hidden = true;
        $('plan-details').hidden = false;
    }

    async function selectPlan(id) {
        const version = ++selectionVersion;

        const plan = await api.recoveryPlan(id);

        if (version !== selectionVersion) return;

        selectedPlan = plan;

        renderPlans();
        renderDetails();
    }

    async function loadPlans() {
        plans = await api.recoveryPlans();

        renderPlans();

        $('workspace').hidden = false;
    }

    function openForm(recalculate = false) {
        form.reset();

        $('dialog-error').hidden = true;

        recalculateId = recalculate
            ? selectedPlan.recoveryPlanId
            : null;

        $('dialog-title').textContent = recalculate
            ? 'Generate revised recovery plan'
            : 'Generate recovery plan';

        if (recalculate) {
            form.elements.planTitle.value = selectedPlan.planTitle;
        }

        window.StudyRouteUI.openDialog(dialog);
    }

    function parseSubjectIds(value) {
        if (!value.trim()) return [];

        const ids = value.split(',').map(part => Number(part.trim()));

        if (ids.some(id => !Number.isSafeInteger(id) || id <= 0)) {
            throw new Error('Enter valid positive subject IDs.');
        }

        return [...new Set(ids)];
    }

    $('new-plan').addEventListener('click', () => openForm());

    $('close-dialog').addEventListener('click', () =>
        window.StudyRouteUI.closeDialog(dialog)
    );

    $('plan-filter').addEventListener('change', renderPlans);

    $('plan-list').addEventListener('click', event => {
        const button = event.target.closest('[data-plan-id]');

        if (!button) return;

        ui.run(button, () =>
            selectPlan(Number(button.dataset.planId))
        );
    });

    form.addEventListener('submit', async event => {
        event.preventDefault();

        const button = form.querySelector('button[type="submit"]');

        if (button.disabled) return;

        button.disabled = true;
        $('dialog-error').hidden = true;

        try {
            const fields = Object.fromEntries(new FormData(form));

            const payload = {
                planTitle: fields.planTitle.trim(),
                subjectIds: parseSubjectIds(fields.subjectIds)
            };

            const result = recalculateId !== null
                ? await api.recalculatePlan(recalculateId, payload)
                : await api.generatePlan(payload);

            ++selectionVersion;

            selectedPlan = result;

            window.StudyRouteUI.closeDialog(dialog);

            window.StudyRouteUI.notify('Recovery plan generated.');

            $('plan-filter').value = 'ALL';

            await loadPlans();

            renderDetails();

        } catch (error) {
            if (error.status === 401) {
                ui.handleError(error);
            } else if (dialog.open) {
                $('dialog-error').textContent = error.message;
                $('dialog-error').hidden = false;
            } else {
                ui.handleError(error);
            }

        } finally {
            button.disabled = false;
        }
    });

    $('plan-details').addEventListener('click', event => {
        const button = event.target.closest('button');

        if (!button || !selectedPlan) return;

        ui.run(button, async () => {
            const planId = selectedPlan.recoveryPlanId;

            if (button.dataset.action === 'recalculate') {
                openForm(true);
                return;
            }

            if (button.dataset.action === 'refresh') {
                await selectPlan(planId);
                return;
            }

            if (button.dataset.planStatus) {
                const status = button.dataset.planStatus;

                if (status === 'ARCHIVED' &&
                    !confirm('Archive this recovery plan?')) {
                    return;
                }

                const updated = await api.updatePlanStatus(planId, status);

                if (selectedPlan?.recoveryPlanId === planId) {
                    selectedPlan = updated;
                    renderDetails();
                }

            } else if (button.dataset.itemStatus) {
                const status = button.dataset.itemStatus;

                if (status === 'CANCELLED' &&
                    !confirm('Cancel this recovery activity?')) {
                    return;
                }

                await api.updateItemStatus(
                    Number(button.dataset.itemId),
                    status
                );

                if (selectedPlan?.recoveryPlanId === planId) {
                    await selectPlan(planId);
                }
            }

            await loadPlans();

            window.StudyRouteUI.notify('Recovery progress updated.');
        });
    });

    async function init() {
        try {
            await ui.init();
            await loadPlans();
        } catch (error) {
            ui.handleError(error);
        } finally {
            $('loading').hidden = true;
        }
    }

    window.addEventListener('pageshow', event => {
        if (event.persisted) location.reload();
    });

    init();
})();