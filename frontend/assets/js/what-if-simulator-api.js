/* What-If Simulator: same-origin API client and small UI helpers shared by the study calendar and simulator pages.
   No credentials or student IDs are stored; identity comes from the server session. */
(() => {
    'use strict';

    async function request(path, method = 'GET', body, csrf) {
        const headers = {Accept: 'application/json'};
        if (body !== undefined) headers['Content-Type'] = 'application/json';
        if (csrf) headers[csrf.headerName] = csrf.token;
        const response = await fetch('/api/v1' + path, {
            method, headers, credentials: 'same-origin', cache: 'no-store',
            ...(body === undefined ? {} : {body: JSON.stringify(body)})
        });
        if (response.status === 204) return null;
        let payload;
        try { payload = await response.json(); }
        catch { throw Object.assign(new Error('Unexpected server response. Check that StudyRoute is running.'), {status: response.status}); }
        if (!response.ok || payload.success !== true) {
            const details = Array.isArray(payload.error?.details) ? payload.error.details : [];
            const detail = details.map(d => d.message).filter(Boolean).join(' ');
            throw Object.assign(new Error(detail || payload.error?.message || 'Request failed.'),
                {status: response.status, code: payload.error?.code, details});
        }
        return payload.data;
    }

    async function mutate(path, method, body) {
        const csrf = await request('/auth/csrf');
        if (csrf?.headerName !== 'X-CSRF-TOKEN' || typeof csrf.token !== 'string' || !csrf.token) {
            throw new Error('Could not obtain security token.');
        }
        return request(path, method, body, csrf);
    }

    const id = value => {
        if (!Number.isSafeInteger(value) || value <= 0) throw new Error('Invalid identifier.');
        return value;
    };
    const query = params => {
        const q = new URLSearchParams();
        Object.entries(params).forEach(([k, v]) => { if (v) q.set(k, v); });
        const text = q.toString();
        return text ? '?' + text : '';
    };

    window.StudyRouteSimulatorApi = Object.freeze({
        availability: Object.freeze({
            list: (from, to) => request('/study-availability' + query({from, to})),
            create: data => mutate('/study-availability', 'POST', data),
            update: (availabilityId, data) => mutate('/study-availability/' + id(availabilityId), 'PUT', data),
            remove: availabilityId => mutate('/study-availability/' + id(availabilityId), 'DELETE')
        }),
        schedules: Object.freeze({
            generate: data => mutate('/study-schedules/generate', 'POST', data),
            list: () => request('/study-schedules'),
            active: () => request('/study-schedules/active'),
            get: scheduleId => request('/study-schedules/' + id(scheduleId)),
            sessions: scheduleId => request('/study-schedules/' + id(scheduleId) + '/sessions'),
            setStatus: (scheduleId, scheduleStatus, expectedVersion) =>
                mutate('/study-schedules/' + id(scheduleId) + '/status', 'PATCH', {scheduleStatus, expectedVersion})
        }),
        sessions: Object.freeze({
            setStatus: (sessionId, sessionStatus, expectedScheduleVersion) =>
                mutate('/study-sessions/' + id(sessionId) + '/status', 'PATCH', {sessionStatus, expectedScheduleVersion})
        }),
        simulations: Object.freeze({
            list: () => request('/simulations'),
            create: data => mutate('/simulations', 'POST', data),
            get: scenarioId => request('/simulations/' + id(scenarioId)),
            generate: scenarioId => mutate('/simulations/' + id(scenarioId) + '/generate', 'POST'),
            sessions: scenarioId => request('/simulations/' + id(scenarioId) + '/sessions'),
            comparison: scenarioId => request('/simulations/' + id(scenarioId) + '/comparison'),
            accept: (scenarioId, data) => mutate('/simulations/' + id(scenarioId) + '/accept', 'POST', data),
            discard: scenarioId => mutate('/simulations/' + id(scenarioId) + '/discard', 'POST')
        })
    });

    /* ---------- UI helpers ---------- */

    /** Safe element builder: text is always assigned with textContent, never parsed as HTML. */
    function el(tag, props = {}, children = []) {
        const node = document.createElement(tag);
        for (const [key, value] of Object.entries(props)) {
            if (value === undefined || value === null || value === false) continue;
            if (key === 'text') node.textContent = String(value);
            else if (key === 'className') node.className = value;
            else if (key === 'dataset') Object.assign(node.dataset, value);
            else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2), value);
            else node.setAttribute(key, value === true ? '' : String(value));
        }
        (Array.isArray(children) ? children : [children]).forEach(child => {
            if (child === null || child === undefined || child === false) return;
            node.append(child instanceof Node ? child : document.createTextNode(String(child)));
        });
        return node;
    }

    let zone = 'Asia/Colombo';
    const fmt = options => new Intl.DateTimeFormat(undefined, {timeZone: zone, ...options});

    /** "HH:MM" from minutes after midnight; 1440 is shown as 24:00. */
    const clock = minutes => String(Math.floor(minutes / 60)).padStart(2, '0') + ':' + String(minutes % 60).padStart(2, '0');

    /** Minutes from an <input type="time"> value. For end times, 00:00 means midnight at the end of the day. */
    function minutesFromInput(value, isEnd) {
        if (!/^\d{2}:\d{2}$/.test(value || '')) return null;
        const [h, m] = value.split(':').map(Number);
        const total = h * 60 + m;
        return isEnd && total === 0 ? 1440 : total;
    }
    const inputFromMinutes = minutes => minutes === 1440 ? '00:00' : clock(minutes);

    /** Local calendar date (YYYY-MM-DD) of an instant in the student's timezone. */
    function localDate(instant) {
        const parts = fmt({year: 'numeric', month: '2-digit', day: '2-digit'}).formatToParts(new Date(instant));
        const get = type => parts.find(p => p.type === type).value;
        return `${get('year')}-${get('month')}-${get('day')}`;
    }
    const today = () => localDate(Date.now());
    function addDays(isoDate, days) {
        const d = new Date(isoDate + 'T00:00:00Z');
        d.setUTCDate(d.getUTCDate() + days);
        return d.toISOString().slice(0, 10);
    }
    const dayLabel = isoDate => new Intl.DateTimeFormat(undefined, {timeZone: 'UTC', weekday: 'short', day: 'numeric', month: 'short'})
        .format(new Date(isoDate + 'T00:00:00Z'));
    const time = instant => fmt({hour: 'numeric', minute: '2-digit'}).format(new Date(instant));
    const dateTime = instant => fmt({weekday: 'short', day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit'}).format(new Date(instant));
    const duration = minutes => minutes >= 60 ? `${Math.floor(minutes / 60)} h${minutes % 60 ? ' ' + (minutes % 60) + ' min' : ''}` : `${minutes} min`;

    const statusBadge = {
        DRAFT: 'badge-neutral', ACTIVE: 'badge-success', ARCHIVED: 'badge-neutral',
        PLANNED: 'badge-info', COMPLETED: 'badge-success', MISSED: 'badge-danger', CANCELLED: 'badge-neutral',
        GENERATED: 'badge-info', ACCEPTED: 'badge-success', DISCARDED: 'badge-neutral',
        UNCHANGED: 'badge-neutral', RESCHEDULED: 'badge-warning', ADDED: 'badge-info', REMOVED: 'badge-danger'
    };
    const label = value => String(value).charAt(0) + String(value).slice(1).toLowerCase().replaceAll('_', ' ');
    const badge = value => el('span', {className: 'badge ' + (statusBadge[value] || 'badge-neutral'), text: label(value)});
    const typeLabel = {TOPIC: 'Topic', ACADEMIC_TASK: 'Task', RECOVERY_ITEM: 'Recovery'};

    /** Loads the profile (timezone, name), wires logout and redirects to login when the session expired. */
    async function initShell() {
        const logout = document.querySelector('[data-auth-logout]');
        logout?.addEventListener('click', async () => {
            logout.disabled = true;
            try { await window.StudyRouteAuth.logout(); location.replace('login.html?notice=logout'); }
            catch (error) { window.StudyRouteUI.notify(error.message); logout.disabled = false; }
        });
        try {
            const profile = await window.StudyRouteAuth.profile();
            zone = profile.timezone || zone;
            const name = document.querySelector('[data-account-name]');
            if (name) name.textContent = profile.fullName;
            return profile;
        } catch (error) {
            if (error.status === 401) location.replace('login.html?notice=expired');
            throw error;
        }
    }

    function handleError(error, target) {
        if (error?.status === 401) { location.replace('login.html?notice=expired'); return; }
        const message = error?.message || 'Something went wrong.';
        if (target) { target.textContent = message; target.hidden = false; }
        else window.StudyRouteUI.notify(message);
    }

    /** Disables a button while an async action runs, preventing duplicate submissions. */
    async function busy(button, action) {
        if (button?.disabled) return undefined;
        if (button) { button.disabled = true; button.setAttribute('aria-busy', 'true'); }
        try { return await action(); }
        finally { if (button) { button.disabled = false; button.removeAttribute('aria-busy'); } }
    }

    /**
     * Accessible confirmation using the shared .modal component. Resolves true only on explicit confirmation.
     * {body} may contain extra nodes (e.g. a required checkbox); {requireCheck} disables confirm until checked.
     */
    function confirm(title, message, {confirmText = 'Confirm', danger = false, body = null, requireCheck = null} = {}) {
        return new Promise(resolve => {
            const ok = el('button', {type: 'button', className: 'btn ' + (danger ? 'btn-danger' : 'btn-primary'), text: confirmText});
            const cancel = el('button', {type: 'button', className: 'btn btn-secondary', text: 'Cancel'});
            const heading = el('h2', {text: title, id: 'sim-dialog-title'});
            const dialog = el('dialog', {className: 'modal', 'aria-labelledby': 'sim-dialog-title'}, [
                el('div', {className: 'modal-header'}, heading),
                el('div', {className: 'modal-body'}, [el('p', {text: message}), body]),
                el('div', {className: 'modal-footer'}, [cancel, ok])
            ]);
            const sync = () => { ok.disabled = !!requireCheck && !requireCheck.checked; };
            requireCheck?.addEventListener('change', sync);
            sync();
            const finish = value => { dialog.close(); dialog.remove(); resolve(value); };
            ok.addEventListener('click', () => finish(true));
            cancel.addEventListener('click', () => finish(false));
            dialog.addEventListener('cancel', event => { event.preventDefault(); finish(false); });
            document.body.append(dialog);
            dialog.showModal();
            cancel.focus();
        });
    }

    window.SimUI = Object.freeze({
        el, clock, minutesFromInput, inputFromMinutes, localDate, today, addDays, dayLabel, time, dateTime,
        duration, badge, label, typeLabel, initShell, handleError, busy, confirm, zone: () => zone
    });
})();
