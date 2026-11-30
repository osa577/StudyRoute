/* Study Calendar page: availability management, schedule generation, daily/weekly views and session status. */
(() => {
    'use strict';
    const api = window.StudyRouteSimulatorApi;
    const ui = window.SimUI;
    const {el} = ui;
    const $ = id => document.getElementById(id);
    const AVAILABILITY_DAYS = 14;

    const state = {availability: [], schedules: [], schedule: null, sessions: [], editing: null};

    // ------------------------------------------------------------ availability

    async function loadAvailability() {
        const from = ui.today();
        state.availability = await api.availability.list(from, ui.addDays(from, AVAILABILITY_DAYS - 1));
        renderAvailability();
    }

    function renderAvailability() {
        const byDate = new Map();
        state.availability.forEach(a => {
            if (!byDate.has(a.availableDate)) byDate.set(a.availableDate, []);
            byDate.get(a.availableDate).push(a);
        });
        const total = state.availability.reduce((sum, a) => sum + a.availableMinutes, 0);
        $('availability-total').textContent = total ? `Total: ${ui.duration(total)}.` : '';
        $('availability-empty').hidden = state.availability.length > 0;
        const days = [...byDate.entries()].map(([date, periods]) => {
            const minutes = periods.reduce((s, p) => s + p.availableMinutes, 0);
            return el('div', {className: 'sim-day'}, [
                el('div', {className: 'sim-day-head'}, [el('h3', {text: ui.dayLabel(date)}), el('span', {className: 'sim-hint', text: ui.duration(minutes)})]),
                ...periods.map(p => el('div', {className: 'sim-slot'}, [
                    el('span', {}, [el('span', {className: 'sim-slot-time', text: `${ui.clock(p.startMinute)}–${ui.clock(p.endMinute)}`}), ' ',
                        p.preferred ? el('span', {className: 'badge badge-info', text: 'Preferred'}) : null]),
                    el('span', {className: 'sim-actions'}, [
                        el('button', {type: 'button', className: 'btn btn-outline', text: 'Edit',
                            'aria-label': `Edit ${ui.dayLabel(date)} ${ui.clock(p.startMinute)}`, onclick: () => startEdit(p)}),
                        el('button', {type: 'button', className: 'btn btn-outline', text: 'Delete',
                            'aria-label': `Delete ${ui.dayLabel(date)} ${ui.clock(p.startMinute)}`, onclick: event => removeAvailability(event.currentTarget, p)})
                    ])
                ]))
            ]);
        });
        $('availability-list').replaceChildren(...days);
    }

    function startEdit(period) {
        state.editing = period;
        $('av-date').value = period.availableDate;
        $('av-start').value = ui.inputFromMinutes(period.startMinute);
        $('av-end').value = ui.inputFromMinutes(period.endMinute);
        $('av-preferred').checked = period.preferred;
        $('av-submit').textContent = 'Save changes';
        $('av-cancel').hidden = false;
        $('av-date').focus();
    }

    function resetForm() {
        state.editing = null;
        $('availability-form').reset();
        $('av-date').value = ui.today();
        $('av-submit').textContent = 'Add availability';
        $('av-cancel').hidden = true;
        $('av-error').hidden = true;
    }

    async function submitAvailability(event) {
        event.preventDefault();
        const error = $('av-error');
        error.hidden = true;
        const body = {
            availableDate: $('av-date').value,
            startMinute: ui.minutesFromInput($('av-start').value, false),
            endMinute: ui.minutesFromInput($('av-end').value, true),
            preferred: $('av-preferred').checked
        };
        if (!body.availableDate || body.startMinute === null || body.endMinute === null) {
            error.textContent = 'Enter a date, a start time and an end time.'; error.hidden = false; return;
        }
        if (body.startMinute >= body.endMinute) {
            error.textContent = 'The end time must be after the start time.'; error.hidden = false; return;
        }
        await ui.busy($('av-submit'), async () => {
            try {
                if (state.editing) await api.availability.update(state.editing.availabilityId, body);
                else await api.availability.create(body);
                window.StudyRouteUI.notify(state.editing ? 'Availability updated.' : 'Availability added.');
                resetForm();
                await loadAvailability();
            } catch (e) { ui.handleError(e, error); }
        });
    }

    async function removeAvailability(button, period) {
        if (!(await ui.confirm('Delete availability', `Delete ${ui.dayLabel(period.availableDate)} ${ui.clock(period.startMinute)}–${ui.clock(period.endMinute)}?`, {confirmText: 'Delete', danger: true}))) return;
        await ui.busy(button, async () => {
            try {
                await api.availability.remove(period.availabilityId);
                if (state.editing?.availabilityId === period.availabilityId) resetForm();
                window.StudyRouteUI.notify('Availability deleted.');
                await loadAvailability();
            } catch (e) { ui.handleError(e); }
        });
    }

    // ------------------------------------------------------------ generation

    async function submitGenerate(event) {
        event.preventDefault();
        const error = $('gen-error');
        error.hidden = true;
        const body = {
            scheduleName: $('gen-name').value.trim(),
            startDate: $('gen-start').value,
            endDate: $('gen-end').value,
            includeLearningTopics: $('gen-topics').checked,
            includeAcademicTasks: $('gen-tasks').checked,
            includeRecoveryActivities: $('gen-recovery').checked
        };
        if (!body.scheduleName || !body.startDate || !body.endDate) {
            error.textContent = 'Enter a name and the schedule dates.'; error.hidden = false; return;
        }
        await ui.busy($('gen-submit'), async () => {
            try {
                const result = await api.schedules.generate(body);
                renderGenerationResult(result);
                await loadSchedules(result.scheduleId);
                window.StudyRouteUI.notify(`Draft created with ${result.sessions.length} session(s).`);
            } catch (e) { ui.handleError(e, error); }
        });
    }

    function renderGenerationResult(result) {
        const items = [el('p', {className: 'alert alert-success', text:
            `Draft "${result.scheduleName}": ${result.sessions.length} session(s), ${ui.duration(result.scheduledMinutes)} scheduled. Activate it below to use it.`})];
        items.push(...problemList(result.unscheduledActivities, result.warnings));
        $('gen-result').replaceChildren(...items);
    }

    /** Unscheduled work and warnings are always shown, never hidden (FR-055). */
    function problemList(unscheduled, warnings) {
        const nodes = [];
        if (unscheduled?.length) {
            nodes.push(el('div', {className: 'alert alert-warning', role: 'status'}, [el('div', {}, [
                el('strong', {text: 'Not scheduled'}),
                el('ul', {className: 'sim-dialog-list'}, unscheduled.map(u =>
                    el('li', {text: `${ui.typeLabel[u.activityType] || u.activityType}: ${u.title} — ${u.remainingMinutes} min left. ${u.reason}`})))
            ])]));
        }
        warnings?.forEach(w => nodes.push(el('p', {className: w.code === 'DEADLINE_RISK' ? 'alert alert-danger' : 'alert alert-info', text: w.message})));
        return nodes;
    }

    // ------------------------------------------------------------ schedules

    async function loadSchedules(selectId) {
        state.schedules = await api.schedules.list();
        const select = $('schedule-select');
        select.replaceChildren(...state.schedules.map(s => el('option', {value: s.scheduleId,
            text: `${s.scheduleName} · ${ui.label(s.scheduleStatus)} · ${s.startDate} → ${s.endDate}`})));
        $('schedule-empty').hidden = state.schedules.length > 0;
        select.disabled = state.schedules.length === 0;
        const wanted = selectId ?? state.schedules.find(s => s.scheduleStatus === 'ACTIVE')?.scheduleId ?? state.schedules[0]?.scheduleId;
        if (wanted) { select.value = String(wanted); await loadSchedule(wanted); }
        else { state.schedule = null; $('schedule-view').replaceChildren(); $('schedule-actions').replaceChildren(); }
    }

    async function loadSchedule(scheduleId) {
        $('schedule-loading').hidden = false;
        try {
            const [schedule, sessions] = await Promise.all([api.schedules.get(scheduleId), api.schedules.sessions(scheduleId)]);
            state.schedule = schedule;
            state.sessions = sessions;
            if (!$('view-day').value || $('view-day').value < schedule.startDate || $('view-day').value > schedule.endDate) {
                const t = ui.today();
                $('view-day').value = t >= schedule.startDate && t <= schedule.endDate ? t : schedule.startDate;
            }
            renderSchedule();
        } finally { $('schedule-loading').hidden = true; }
    }

    function renderSchedule() {
        const s = state.schedule;
        const minutes = state.sessions.filter(x => x.sessionStatus !== 'CANCELLED').reduce((sum, x) => sum + x.durationMinutes, 0);
        $('schedule-summary').replaceChildren(ui.badge(s.scheduleStatus), ` ${s.startDate} → ${s.endDate} · ${state.sessions.length} session(s) · ${ui.duration(minutes)} · version ${s.version}`);
        const actions = [];
        if (s.scheduleStatus === 'DRAFT') actions.push(el('button', {type: 'button', className: 'btn btn-primary', text: 'Activate schedule', onclick: e => setStatus(e.currentTarget, 'ACTIVE')}));
        if (s.scheduleStatus !== 'ARCHIVED') {
            actions.push(el('a', {className: 'btn btn-outline', href: 'what-if-simulator.html?schedule=' + s.scheduleId, text: 'Simulate changes'}));
            actions.push(el('button', {type: 'button', className: 'btn btn-secondary', text: 'Archive', onclick: e => setStatus(e.currentTarget, 'ARCHIVED')}));
        }
        $('schedule-actions').replaceChildren(...actions);

        const mode = $('view-mode').value;
        $('day-picker').hidden = mode !== 'day';
        const byDay = new Map();
        state.sessions.forEach(x => {
            const d = ui.localDate(x.startsAt);
            if (!byDay.has(d)) byDay.set(d, []);
            byDay.get(d).push(x);
        });
        if (mode === 'day') {
            const day = $('view-day').value;
            const list = byDay.get(day) || [];
            $('schedule-view').replaceChildren(el('div', {className: 'sim-day-list'},
                list.length ? list.map(sessionCard) : [el('p', {className: 'empty-state', text: `No sessions on ${ui.dayLabel(day)}.`})]));
            return;
        }
        const start = weekStart();
        const days = [];
        for (let i = 0; i < 7; i++) {
            const date = ui.addDays(start, i);
            if (date > s.endDate) break;
            const list = byDay.get(date) || [];
            days.push(el('div', {className: 'sim-week-day' + (date === ui.today() ? ' sim-today' : '')}, [
                el('h3', {text: ui.dayLabel(date)}),
                ...(list.length ? list.map(sessionCard) : [el('span', {className: 'sim-hint', text: 'Free'})])
            ]));
        }
        const pager = el('div', {className: 'sim-actions'}, [
            el('button', {type: 'button', className: 'btn btn-outline', text: '← Previous week', disabled: start <= s.startDate,
                onclick: () => { $('view-day').value = ui.addDays(start, -7); renderSchedule(); }}),
            el('button', {type: 'button', className: 'btn btn-outline', text: 'Next week →', disabled: ui.addDays(start, 7) > s.endDate,
                onclick: () => { $('view-day').value = ui.addDays(start, 7); renderSchedule(); }})
        ]);
        $('schedule-view').replaceChildren(el('div', {className: 'sim-week'}, days), el('div', {className: 'sim-mt'}, pager));
    }

    /** Weeks are aligned to the schedule's first day so a 7-day plan shows as one week. */
    function weekStart() {
        const s = state.schedule;
        const day = $('view-day').value || s.startDate;
        const offset = Math.max(0, Math.floor((Date.parse(day) - Date.parse(s.startDate)) / 86400000));
        return ui.addDays(s.startDate, offset - (offset % 7));
    }

    function sessionCard(x) {
        const started = Date.parse(x.startsAt) <= Date.now();
        const canAct = state.schedule.scheduleStatus === 'ACTIVE' && x.sessionStatus === 'PLANNED';
        const actions = canAct ? el('div', {className: 'sim-actions'}, [
            started ? el('button', {type: 'button', className: 'btn btn-outline', text: 'Completed', onclick: e => setSession(e.currentTarget, x, 'COMPLETED')}) : null,
            started ? el('button', {type: 'button', className: 'btn btn-outline', text: 'Missed', onclick: e => setSession(e.currentTarget, x, 'MISSED')}) : null,
            el('button', {type: 'button', className: 'btn btn-outline', text: 'Cancel', onclick: e => setSession(e.currentTarget, x, 'CANCELLED')})
        ]) : null;
        return el('article', {className: 'sim-session', dataset: {status: x.sessionStatus}}, [
            el('span', {className: 'sim-session-title', text: x.activityTitle}),
            el('span', {className: 'sim-session-meta'}, [`${ui.time(x.startsAt)}–${ui.time(x.endsAt)}`, ' · ',
                ui.typeLabel[x.activityType] || x.activityType, ui.badge(x.sessionStatus)]),
            actions
        ]);
    }

    async function setStatus(button, status) {
        const s = state.schedule;
        if (status === 'ARCHIVED' && !(await ui.confirm('Archive schedule', `Archive "${s.scheduleName}"? Archived schedules are kept as history and cannot be edited.`, {confirmText: 'Archive', danger: true}))) return;
        await ui.busy(button, async () => {
            try {
                await api.schedules.setStatus(s.scheduleId, status, s.version);
                window.StudyRouteUI.notify(status === 'ACTIVE' ? 'Schedule activated. Any previous active schedule was archived.' : 'Schedule archived.');
                await loadSchedules(s.scheduleId);
            } catch (e) {
                ui.handleError(e, $('feedback'));
                if (e.code === 'SCHEDULE_CONFLICT') await loadSchedules(s.scheduleId);
            }
        });
    }

    async function setSession(button, session, status) {
        if (status === 'CANCELLED' && !(await ui.confirm('Cancel session', `Cancel "${session.activityTitle}" at ${ui.dateTime(session.startsAt)}?`, {confirmText: 'Cancel session', danger: true}))) return;
        await ui.busy(button, async () => {
            try {
                await api.sessions.setStatus(session.sessionId, status, state.schedule.version);
                window.StudyRouteUI.notify(`Session marked ${ui.label(status).toLowerCase()}.`);
                await loadSchedule(state.schedule.scheduleId);
            } catch (e) {
                ui.handleError(e, $('feedback'));
                if (e.code === 'SCHEDULE_CONFLICT') await loadSchedule(state.schedule.scheduleId);
            }
        });
    }

    // ------------------------------------------------------------ start

    async function start() {
        try {
            await ui.initShell();
            resetForm();
            const t = ui.today();
            $('gen-start').value = t;
            $('gen-end').value = ui.addDays(t, 6);
            await Promise.all([loadAvailability(), loadSchedules()]);
        } catch (e) { ui.handleError(e, $('feedback')); }
    }

    $('availability-form').addEventListener('submit', submitAvailability);
    $('av-cancel').addEventListener('click', resetForm);
    $('generate-form').addEventListener('submit', submitGenerate);
    $('schedule-select').addEventListener('change', e => loadSchedule(Number(e.target.value)).catch(err => ui.handleError(err, $('feedback'))));
    $('view-mode').addEventListener('change', () => state.schedule && renderSchedule());
    $('view-day').addEventListener('change', () => state.schedule && renderSchedule());
    start();
})();
