/* What-If Simulator page: scenario configuration, simulation, side-by-side comparison, accept and discard. */
(() => {
    'use strict';
    const api = window.StudyRouteSimulatorApi;
    const ui = window.SimUI;
    const {el} = ui;
    const $ = id => document.getElementById(id);

    const state = {schedules: [], baseSessions: [], scenarios: [], selectedId: null};
    const PARTS = {
        MISSED_SESSION: ['part-missed'],
        REDUCED_AVAILABILITY: ['part-availability'],
        INCREASED_AVAILABILITY: ['part-availability'],
        DEADLINE_CHANGE: ['part-deadline'],
        COMBINED: ['part-missed', 'part-availability', 'part-deadline']
    };
    const TYPE_LABEL = {
        MISSED_SESSION: 'Missed sessions', REDUCED_AVAILABILITY: 'Reduced availability',
        INCREASED_AVAILABILITY: 'Increased availability', DEADLINE_CHANGE: 'Changed deadlines', COMBINED: 'Combined changes'
    };

    // ------------------------------------------------------------ base schedule and form

    async function loadSchedules() {
        const all = await api.schedules.list();
        state.schedules = all.filter(s => s.scheduleStatus !== 'ARCHIVED');
        $('no-schedule').hidden = state.schedules.length > 0;
        $('sc-submit').disabled = state.schedules.length === 0;
        $('sc-base').replaceChildren(...state.schedules.map(s => el('option', {value: s.scheduleId,
            text: `${s.scheduleName} (${ui.label(s.scheduleStatus)}, ${s.startDate} → ${s.endDate})`})));
        const requested = Number(new URLSearchParams(location.search).get('schedule'));
        const preferred = state.schedules.find(s => s.scheduleId === requested)
            ?? state.schedules.find(s => s.scheduleStatus === 'ACTIVE') ?? state.schedules[0];
        if (preferred) {
            $('sc-base').value = String(preferred.scheduleId);
            await loadBase();
        }
    }

    const selectedBase = () => state.schedules.find(s => s.scheduleId === Number($('sc-base').value));

    async function loadBase() {
        const base = selectedBase();
        if (!base) return;
        state.baseSessions = await api.schedules.sessions(base.scheduleId);
        const candidates = state.baseSessions.filter(s => s.sessionStatus === 'PLANNED' || s.sessionStatus === 'MISSED');
        $('missed-empty').hidden = candidates.length > 0;
        $('missed-list').replaceChildren(...candidates.map(s => el('label', {className: 'sim-check'}, [
            el('input', {type: 'checkbox', value: s.sessionId, name: 'missed'}),
            `${ui.dateTime(s.startsAt)}–${ui.time(s.endsAt)} · ${s.activityTitle}`,
            s.sessionStatus === 'MISSED' ? ui.badge('MISSED') : null
        ])));
        $('override-list').replaceChildren();
    }

    function toggleParts() {
        const visible = PARTS[$('sc-type').value];
        ['part-missed', 'part-availability', 'part-deadline'].forEach(id => { $(id).hidden = !visible.includes(id); });
    }

    function periodRow(period = {startMinute: 1080, endMinute: 1200, preferred: false}) {
        const row = el('div', {className: 'sim-period'}, [
            el('input', {className: 'form-control', type: 'time', step: 300, 'aria-label': 'Start time', value: ui.inputFromMinutes(period.startMinute), dataset: {role: 'start'}}),
            el('input', {className: 'form-control', type: 'time', step: 300, 'aria-label': 'End time (00:00 = midnight)', value: ui.inputFromMinutes(period.endMinute), dataset: {role: 'end'}}),
            el('label', {className: 'sim-check'}, [el('input', {type: 'checkbox', dataset: {role: 'preferred'}, checked: period.preferred}), 'Preferred']),
            el('button', {type: 'button', className: 'btn btn-icon', 'aria-label': 'Remove period', text: '×', onclick: () => row.remove()})
        ]);
        return row;
    }

    function addOverride() {
        const base = selectedBase();
        if (!base) return;
        const today = ui.today();
        const min = base.startDate > today ? base.startDate : today;
        const periods = el('div', {className: 'sim-stack'});
        const date = el('input', {className: 'form-control', type: 'date', min, max: base.endDate, value: min, 'aria-label': 'Date to change'});
        const box = el('div', {className: 'sim-override'}, [
            el('div', {className: 'sim-actions'}, [date,
                el('button', {type: 'button', className: 'btn btn-secondary', text: 'Add period', onclick: () => periods.append(periodRow())}),
                el('button', {type: 'button', className: 'btn btn-outline', text: 'Remove date', onclick: () => box.remove()})]),
            el('p', {className: 'sim-hint', text: 'Loaded from your current availability. Edit it to describe the hypothetical day.'}),
            periods
        ]);
        const prefill = async () => {
            try {
                const current = await api.availability.list(date.value, date.value);
                periods.replaceChildren(...current.map(periodRow));
            } catch (e) { ui.handleError(e); }
        };
        date.addEventListener('change', prefill);
        $('override-list').append(box);
        prefill();
    }

    function addDeadline() {
        const row = el('div', {className: 'sim-period'}, [
            el('input', {className: 'form-control', type: 'number', min: 1, step: 1, placeholder: 'Task ID', 'aria-label': 'Task ID', dataset: {role: 'task'}}),
            el('input', {className: 'form-control', type: 'datetime-local', 'aria-label': 'New deadline', dataset: {role: 'deadline'}}),
            el('span'),
            el('button', {type: 'button', className: 'btn btn-icon', 'aria-label': 'Remove deadline change', text: '×', onclick: () => row.remove()})
        ]);
        $('deadline-list').append(row);
    }

    function collectChanges(type) {
        const parts = PARTS[type];
        const changes = {missedSessionIds: [], availabilityOverrides: [], deadlineOverrides: []};
        if (parts.includes('part-missed')) {
            changes.missedSessionIds = [...document.querySelectorAll('input[name="missed"]:checked')].map(i => Number(i.value));
        }
        if (parts.includes('part-availability')) {
            for (const box of $('override-list').children) {
                const date = box.querySelector('input[type="date"]').value;
                if (!date) throw new Error('Choose a date for every availability change.');
                const periods = [...box.querySelectorAll('.sim-period')].map(row => ({
                    startMinute: ui.minutesFromInput(row.querySelector('[data-role="start"]').value, false),
                    endMinute: ui.minutesFromInput(row.querySelector('[data-role="end"]').value, true),
                    preferred: row.querySelector('[data-role="preferred"]').checked
                }));
                if (periods.some(p => p.startMinute === null || p.endMinute === null || p.startMinute >= p.endMinute)) {
                    throw new Error(`Check the times on ${date}: each end time must be after its start time.`);
                }
                changes.availabilityOverrides.push({availableDate: date, periods});
            }
        }
        if (parts.includes('part-deadline')) {
            for (const row of $('deadline-list').children) {
                const taskId = Number(row.querySelector('[data-role="task"]').value);
                const local = row.querySelector('[data-role="deadline"]').value;
                if (!Number.isSafeInteger(taskId) || taskId <= 0 || !local) throw new Error('Enter a task ID and a new deadline for every deadline change.');
                changes.deadlineOverrides.push({taskId, newDeadline: new Date(local).toISOString()});
            }
        }
        return changes;
    }

    async function submitScenario(event) {
        event.preventDefault();
        const error = $('sc-error');
        error.hidden = true;
        const base = selectedBase();
        const type = $('sc-type').value;
        let changes;
        try {
            if (!base) throw new Error('Choose the original schedule.');
            if (!$('sc-name').value.trim()) throw new Error('Enter a scenario title.');
            changes = collectChanges(type);
        } catch (e) { error.textContent = e.message; error.hidden = false; return; }
        await ui.busy($('sc-submit'), async () => {
            try {
                const fresh = await api.schedules.get(base.scheduleId);   // latest version for stale detection
                const scenario = await api.simulations.create({
                    baseScheduleId: base.scheduleId, baseScheduleVersion: fresh.version, scenarioName: $('sc-name').value.trim(),
                    scenarioType: type, description: $('sc-desc').value.trim() || null, changes
                });
                await api.simulations.generate(scenario.scenarioId);
                window.StudyRouteUI.notify('Simulation ready. Nothing has been changed yet.');
                $('scenario-form').reset();
                $('override-list').replaceChildren();
                $('deadline-list').replaceChildren();
                $('sc-base').value = String(base.scheduleId);
                toggleParts();
                await loadScenarios(scenario.scenarioId);
            } catch (e) {
                ui.handleError(e, error);
                await loadScenarios().catch(() => {});   // a created DRAFT stays visible and can be re-run
            }
        });
    }

    // ------------------------------------------------------------ scenarios and results

    async function loadScenarios(selectId) {
        state.scenarios = await api.simulations.list();
        $('scenario-empty').hidden = state.scenarios.length > 0;
        if (selectId) state.selectedId = selectId;
        renderScenarioList();
        if (state.selectedId && state.scenarios.some(s => s.scenarioId === state.selectedId)) await showScenario(state.selectedId);
    }

    function renderScenarioList() {
        $('scenario-list').replaceChildren(...state.scenarios.map(s => el('button', {
            type: 'button', className: 'sim-scenario', 'aria-current': s.scenarioId === state.selectedId ? 'true' : null,
            onclick: () => showScenario(s.scenarioId).catch(e => ui.handleError(e, $('feedback')))
        }, [
            el('span', {}, [el('strong', {text: s.scenarioName}), el('br'),
                el('span', {className: 'sim-hint', text: `${TYPE_LABEL[s.scenarioType]} · ${ui.dateTime(s.createdAt)}`})]),
            ui.badge(s.scenarioStatus)
        ])));
    }

    async function showScenario(scenarioId) {
        state.selectedId = scenarioId;
        renderScenarioList();
        const scenario = await api.simulations.get(scenarioId);
        const generated = scenario.scenarioStatus === 'GENERATED' || scenario.scenarioStatus === 'ACCEPTED';
        const [comparison, simulated, original] = await Promise.all([
            generated ? api.simulations.comparison(scenarioId) : null,
            generated ? api.simulations.sessions(scenarioId) : [],
            api.schedules.sessions(scenario.baseScheduleId).catch(() => [])
        ]);
        renderResults(scenario, comparison, simulated, original);
        $('results').hidden = false;
    }

    function renderResults(scenario, comparison, simulated, original) {
        $('stale-banner').hidden = true;
        $('results-subtitle').replaceChildren(ui.badge(scenario.scenarioStatus), ` ${scenario.scenarioName} · ${TYPE_LABEL[scenario.scenarioType]}`,
            scenario.description ? ` · ${scenario.description}` : '');
        const banner = $('preview-banner');
        if (scenario.scenarioStatus === 'ACCEPTED') {
            banner.className = 'alert alert-success';
            banner.replaceChildren(`Applied on ${ui.dateTime(scenario.acceptedAt)} as a new active schedule. The original schedule was kept as history. `,
                el('a', {href: 'study-planner.html', text: 'Open study calendar'}));
        } else if (scenario.scenarioStatus === 'DISCARDED') {
            banner.className = 'alert alert-info';
            banner.textContent = 'Discarded. Nothing was changed.';
        } else {
            banner.className = 'alert alert-warning';
            banner.textContent = 'Preview only — this simulated schedule has not been applied. Your original schedule and data are unchanged.';
        }

        const actions = [];
        if (scenario.scenarioStatus === 'DRAFT' || scenario.scenarioStatus === 'GENERATED') {
            actions.push(el('button', {type: 'button', className: 'btn btn-outline', text: scenario.scenarioStatus === 'DRAFT' ? 'Run simulation' : 'Run again',
                onclick: e => regenerate(e.currentTarget, scenario)}));
            if (scenario.scenarioStatus === 'GENERATED') {
                actions.push(el('button', {type: 'button', className: 'btn btn-primary', text: 'Accept schedule', onclick: e => accept(e.currentTarget, scenario, comparison)}));
            }
            actions.push(el('button', {type: 'button', className: 'btn btn-secondary', text: 'Discard', onclick: e => discard(e.currentTarget, scenario)}));
        }
        $('results-actions').replaceChildren(...actions);

        if (!comparison) {
            $('comparison').replaceChildren(el('p', {className: 'empty-state', text: 'Run the simulation to see the alternative schedule.'}));
            return;
        }
        $('comparison').replaceChildren(
            el('div', {className: 'sim-compare'}, [
                metricsColumn('Original schedule', comparison.original, null, false),
                metricsColumn('Simulated schedule', comparison.simulated, comparison.original, true)
            ]),
            el('div', {className: 'sim-diff', 'aria-label': 'Differences'}, [
                chip('UNCHANGED', comparison.differences.unchangedSessions, 'unchanged'),
                chip('RESCHEDULED', comparison.differences.rescheduledSessions, 'rescheduled'),
                chip('ADDED', comparison.differences.addedSessions, 'added'),
                chip('REMOVED', comparison.differences.removedSessions, 'removed')
            ]),
            ...comparison.warnings.map(w => el('p', {className: 'alert alert-warning', text: w})),
            unscheduledBlock(comparison.unscheduledActivities),
            changesTable(comparison.changes),
            el('div', {className: 'sim-compare sim-mt'}, [
                sessionColumn('Original sessions', original.filter(s => s.sessionStatus === 'PLANNED' || s.sessionStatus === 'MISSED'), false, scenario),
                sessionColumn('Simulated sessions', simulated, true, scenario)
            ])
        );
    }

    function metricsColumn(title, plan, baseline, simulatedColumn) {
        const worse = (key, higherIsWorse = true) => baseline && (higherIsWorse ? plan[key] > baseline[key] : plan[key] < baseline[key]);
        const metric = (value, labelText, isWorse) => el('div', {className: 'sim-metric'}, [
            el('strong', {className: isWorse ? 'sim-worse' : null, text: value}), el('span', {text: labelText})]);
        return el('div', {className: 'sim-compare-col' + (simulatedColumn ? ' sim-simulated' : '')}, [
            el('h3', {text: title}),
            el('div', {className: 'sim-metrics'}, [
                metric(plan.totalSessions, 'Sessions', false),
                metric(ui.duration(plan.scheduledMinutes), 'Scheduled time', worse('scheduledMinutes', false)),
                metric(plan.deadlineConflicts, 'Deadline conflicts', worse('deadlineConflicts')),
                metric(ui.duration(plan.unscheduledMinutes), `Unscheduled (${plan.unscheduledActivities} activities)`, worse('unscheduledMinutes'))
            ])
        ]);
    }

    const chip = (type, count, text) => el('span', {className: 'badge ' + ({UNCHANGED: 'badge-neutral', RESCHEDULED: 'badge-warning', ADDED: 'badge-info', REMOVED: 'badge-danger'})[type],
        text: `${count} ${text}`});

    function unscheduledBlock(items) {
        if (!items?.length) return el('p', {className: 'alert alert-success', text: 'All remaining work fits into the simulated schedule.'});
        return el('div', {className: 'alert alert-warning', role: 'status'}, [el('div', {}, [
            el('strong', {text: 'Work that cannot be scheduled'}),
            el('ul', {className: 'sim-dialog-list'}, items.map(u =>
                el('li', {text: `${ui.typeLabel[u.activityType] || u.activityType}: ${u.title} — ${u.remainingMinutes} min. ${u.reason}`})))
        ])]);
    }

    function changesTable(changes) {
        if (!changes.length) return el('p', {className: 'sim-hint sim-mt', text: 'No session changes compared with the original schedule.'});
        const when = (start, end) => start ? `${ui.dateTime(start)}–${ui.time(end)}` : '—';
        return el('div', {className: 'table-wrapper sim-mt'}, el('table', {className: 'data-table'}, [
            el('caption', {className: 'sr-only', text: 'Session changes'}),
            el('thead', {}, el('tr', {}, ['Change', 'Activity', 'Original', 'Simulated', 'Reason'].map(h => el('th', {scope: 'col', text: h})))),
            el('tbody', {}, changes.map(c => el('tr', {}, [
                el('td', {className: 'sim-change-type'}, ui.badge(c.changeType)),
                el('td', {text: c.title}),
                el('td', {text: when(c.originalStart, c.originalEnd)}),
                el('td', {text: when(c.proposedStart, c.proposedEnd)}),
                el('td', {text: c.reason})
            ])))
        ]));
    }

    function sessionColumn(title, sessions, simulatedColumn, scenario) {
        const missed = new Set(scenario.changes.missedSessionIds);
        const cards = sessions.map(s => {
            const change = !simulatedColumn ? null : s.changeReason === 'Unchanged' ? 'UNCHANGED' : s.sourceSessionId ? 'RESCHEDULED' : 'ADDED';
            const start = simulatedColumn ? s.proposedStart : s.startsAt;
            const end = simulatedColumn ? s.proposedEnd : s.endsAt;
            return el('article', {className: 'sim-session', dataset: simulatedColumn ? {change} : {status: missed.has(s.sessionId) ? 'MISSED' : s.sessionStatus}}, [
                el('span', {className: 'sim-session-title', text: s.activityTitle}),
                el('span', {className: 'sim-session-meta'}, [`${ui.dateTime(start)}–${ui.time(end)}`,
                    simulatedColumn ? ui.badge(change) : (missed.has(s.sessionId) ? el('span', {className: 'badge badge-danger', text: 'Missed (hypothetical)'}) : ui.badge(s.sessionStatus))]),
                simulatedColumn && change !== 'UNCHANGED' ? el('span', {className: 'sim-hint', text: s.changeReason}) : null
            ]);
        });
        return el('div', {className: 'sim-compare-col' + (simulatedColumn ? ' sim-simulated' : '')}, [
            el('h3', {text: title}),
            el('div', {className: 'sim-day-list'}, cards.length ? cards : [el('p', {className: 'sim-hint', text: 'No sessions.'})])
        ]);
    }

    // ------------------------------------------------------------ actions

    function showStale(error) {
        const banner = $('stale-banner');
        banner.textContent = error.message + (error.code === 'STALE_SIMULATION' ? ' Your original schedule was not changed.' : '');
        banner.hidden = false;
        banner.focus?.();
    }

    async function regenerate(button, scenario) {
        await ui.busy(button, async () => {
            try {
                await api.simulations.generate(scenario.scenarioId);
                window.StudyRouteUI.notify('Simulation recalculated with your current data.');
                await loadScenarios(scenario.scenarioId);
            } catch (e) {
                if (e.status === 409) { showStale(e); await loadScenarios(scenario.scenarioId); } else ui.handleError(e, $('feedback'));
            }
        });
    }

    async function accept(button, scenario, comparison) {
        const items = [];
        const c = scenario.changes;
        if (c.missedSessionIds.length) items.push(`${c.missedSessionIds.length} session(s) will be marked as missed.`);
        c.availabilityOverrides.forEach(o => items.push(`Availability on ${o.availableDate} will be replaced (${o.periods.length ? o.periods.map(p => `${ui.clock(p.startMinute)}–${ui.clock(p.endMinute)}`).join(', ') : 'no study time'}).`));
        c.deadlineOverrides.forEach(d => items.push(`Task ${d.taskId} deadline will change to ${ui.dateTime(d.newDeadline)}.`));
        const check = scenario.requiresAcademicConfirmation ? el('input', {type: 'checkbox', id: 'confirm-academic'}) : null;
        const body = el('div', {}, [
            items.length ? el('ul', {className: 'sim-dialog-list'}, items.map(t => el('li', {text: t}))) : null,
            check ? el('label', {className: 'sim-check', for: 'confirm-academic'}, [check, 'I confirm these changes to my real records.']) : null
        ]);
        const ok = await ui.confirm('Accept simulated schedule',
            `A new active schedule with ${comparison.simulated.totalSessions} session(s) will replace your current one. The original schedule is kept as history.`,
            {confirmText: 'Accept and apply', body, requireCheck: check});
        if (!ok) return;
        await ui.busy(button, async () => {
            try {
                const base = await api.schedules.get(scenario.baseScheduleId);
                await api.simulations.accept(scenario.scenarioId, {
                    expectedBaseScheduleVersion: base.version, confirmAcademicChanges: !!check?.checked
                });
                window.StudyRouteUI.notify('Simulated schedule accepted and activated.');
                await Promise.all([loadSchedules(), loadScenarios(scenario.scenarioId)]);
            } catch (e) {
                if (e.status === 409) showStale(e); else ui.handleError(e, $('feedback'));
            }
        });
    }

    async function discard(button, scenario) {
        const ok = await ui.confirm('Discard scenario', `Discard "${scenario.scenarioName}"? Your original schedule and data stay unchanged.`,
            {confirmText: 'Discard', danger: true});
        if (!ok) return;
        await ui.busy(button, async () => {
            try {
                await api.simulations.discard(scenario.scenarioId);
                window.StudyRouteUI.notify('Scenario discarded. Nothing was changed.');
                await loadScenarios(scenario.scenarioId);
            } catch (e) { ui.handleError(e, $('feedback')); }
        });
    }

    // ------------------------------------------------------------ start

    async function start() {
        try {
            await ui.initShell();
            toggleParts();
            await Promise.all([loadSchedules(), loadScenarios()]);
            if (!state.selectedId && state.scenarios[0]) await showScenario(state.scenarios[0].scenarioId);
        } catch (e) { ui.handleError(e, $('feedback')); }
    }

    $('sc-type').addEventListener('change', toggleParts);
    $('sc-base').addEventListener('change', () => loadBase().catch(e => ui.handleError(e, $('feedback'))));
    $('add-override').addEventListener('click', addOverride);
    $('add-deadline').addEventListener('click', addDeadline);
    $('scenario-form').addEventListener('submit', submitScenario);
    start();
})();
