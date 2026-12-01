(() => {
    'use strict';

    const api = window.StudyRouteDebtApi;
    const ui = window.StudyRouteDebtUI;

    const $ = id => document.getElementById(id);
    const escape = ui.escape;

    let result = null;

    function subjectIds() {
        const value = $('subject-scope').value.trim();

        if (!value) return [];

        const ids = value.split(',').map(part => Number(part.trim()));

        if (ids.some(id => !Number.isSafeInteger(id) || id <= 0)) {
            throw new Error('Enter valid positive subject IDs.');
        }

        return [...new Set(ids)];
    }

    function percent(value) {
        return value === null || value === undefined
            ? 'Unknown'
            : `${Math.round(value * 100)}%`;
    }

    function render() {
        if (!result) return;

        $('debt-count').textContent = result.totalDebtTopics;
        $('eligible-count').textContent = result.eligibleCount;
        $('blocked-count').textContent = result.blockedCount;

        $('workload').textContent =
            ui.duration(result.totalEstimatedMinutes);

        const filter = $('priority-filter').value;

        const debts = result.debtTopics.filter(debt =>
            filter === 'ALL' || debt.priorityCategory === filter
        );

        $('empty').hidden = debts.length !== 0;

        $('debt-cards').innerHTML = debts.map(debt => {
            const category = debt.priorityCategory.toLowerCase();

            const reasons = debt.debtReasons.map(reason => `
                <span class="badge badge-neutral">
                    ${escape(ui.label(reason))}
                </span>
            `).join('');

            return `
                <article class="card ld-debt-card">

                    <div class="ld-card-top">
                        <div>
                            <h3>${escape(debt.topicName)}</h3>
                            <p class="ld-muted">
                                Subject #${escape(debt.subjectId)}
                                · Topic #${escape(debt.topicId)}
                            </p>
                        </div>

                        <span class="ld-priority ld-${escape(category)}">
                            ${escape(ui.label(debt.priorityCategory))}
                        </span>
                    </div>

                    <div class="ld-reasons">${reasons}</div>

                    <div class="ld-detail-grid">

                        <div>
                            <span class="ld-muted">Completion status</span>
                            <strong>${escape(ui.label(debt.completionStatus))}</strong>
                        </div>

                        <div>
                            <span class="ld-muted">Confidence</span>
                            <strong>
                                ${debt.confidenceLevel === null
                                    ? 'Unknown'
                                    : escape(debt.confidenceLevel) + '%'}
                            </strong>
                        </div>

                        <div>
                            <span class="ld-muted">Affected topics</span>
                            <strong>${escape(debt.impactCount)}</strong>
                        </div>

                        <div>
                            <span class="ld-muted">Priority key</span>
                            <strong>${escape(debt.priorityKey)}</strong>
                        </div>

                        <div>
                            <span class="ld-muted">Recovery action</span>
                            <strong>${escape(ui.label(debt.activityType))}</strong>
                        </div>

                        <div>
                            <span class="ld-muted">Estimated duration</span>
                            <strong>${escape(ui.duration(debt.estimatedMinutes))}</strong>
                        </div>

                    </div>

                    ${debt.eligible
                        ? '<span class="badge badge-success">Currently eligible</span>'
                        : `<div class="ld-blocked">
                            Blocked by prerequisite topics:
                            ${escape(debt.missingPrerequisiteIds.join(', '))}
                           </div>`}

                    <details class="ld-section">
                        <summary>View priority calculation</summary>

                        <div class="ld-detail-grid">
                            <div>
                                <span class="ld-muted">Urgency</span>
                                <strong>${percent(debt.scoring.urgencyScore)}</strong>
                            </div>

                            <div>
                                <span class="ld-muted">Importance</span>
                                <strong>${percent(debt.scoring.importanceScore)}</strong>
                            </div>

                            <div>
                                <span class="ld-muted">Dependency impact</span>
                                <strong>${percent(debt.scoring.impactScore)}</strong>
                            </div>

                            <div>
                                <span class="ld-muted">Confidence deficit</span>
                                <strong>${percent(debt.scoring.confidenceDeficit)}</strong>
                            </div>
                        </div>

                        <span class="ld-muted">Weighted recovery score</span>

                        <strong>${percent(debt.scoring.weightedScore)}</strong>

                        <div class="ld-meter">
                            <span style="width:${Math.max(0, Math.min(
                                100, debt.scoring.weightedScore * 100
                            ))}%"></span>
                        </div>
                    </details>

                    <button class="btn btn-outline"
                            type="button"
                            data-impact="${escape(debt.topicId)}">
                        View dependency impact
                    </button>

                </article>
            `;
        }).join('');
    }

    async function load(analyze = false) {
        $('loading').hidden = false;

        try {
            result = analyze
                ? await api.analyzeDebt(subjectIds())
                : await api.learningDebt();

            render();

            $('workspace').hidden = false;

            if (analyze) {
                window.StudyRouteUI.notify('Learning debt analysis completed.');
            }

        } finally {
            $('loading').hidden = true;
        }
    }

    $('analyze').addEventListener('click', event =>
        ui.run(event.currentTarget, () => load(true))
    );

    $('priority-filter').addEventListener('change', render);

    $('debt-cards').addEventListener('click', event => {
        const button = event.target.closest('[data-impact]');

        if (!button) return;

        ui.run(button, async () => {
            const impact = await api.dependencyImpact(
                Number(button.dataset.impact)
            );

            $('impact-summary').textContent =
                `${impact.impactCount} unique dependent topics found using BFS.`;

            $('impact-list').replaceChildren();

            for (const id of impact.affectedTopicIds) {
                const item = document.createElement('li');

                item.textContent = `Topic #${id}`;

                $('impact-list').append(item);
            }

            window.StudyRouteUI.openDialog($('impact-dialog'));
        });
    });

    $('close-impact').addEventListener('click', () =>
        window.StudyRouteUI.closeDialog($('impact-dialog'))
    );

    async function init() {
        try {
            await ui.init();
            await load();
        } catch (error) {
            ui.handleError(error);
            $('loading').hidden = true;
        }
    }

    window.addEventListener('pageshow', event => {
        if (event.persisted) location.reload();
    });

    init();
})();