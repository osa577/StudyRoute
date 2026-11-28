import { createRouteApi, RouteApiError } from './route-generator-api.js';

// Read-only milestone. All eligibility and validation results come from Java.
export async function loadLiveWorkspace(api) {
    // Authenticate first; don't issue the remaining requests on a 401.
    const subjects = await api.listSubjects();
    const [topics, graph, validation] = await Promise.all([
        api.listTopics(), api.getGraph(), api.validateGraph()
    ]);
    if (!Array.isArray(subjects) || !Array.isArray(topics) || !Array.isArray(graph?.nodes) ||
        !Array.isArray(graph?.edges) || typeof validation?.valid !== 'boolean' ||
        typeof validation?.hasCycle !== 'boolean') throw new Error('Unexpected academic response.');
    // Invalid graphs remain inspectable; don't ask the server to generate eligibility on them.
    const [eligible, blocked] = validation.valid && !validation.hasCycle
        ? await Promise.all([api.getEligibleTopics(), api.getBlockedTopics()]) : [null, null];
    if (validation.valid && !validation.hasCycle && (!Array.isArray(eligible) || !Array.isArray(blocked))) {
        throw new Error('Unexpected eligibility response.');
    }
    return { subjects, topics, graph, validation, eligible, blocked };
}

export function errorState(error) {
    if (error instanceof RouteApiError && error.status === 401) return ['Sign-in required', 'The Java API returned 401 Unauthorized. Shared login is not connected yet. No live records were loaded.'];
    if (error instanceof RouteApiError && error.status === 403) return ['Access denied', 'The server rejected access. Check the authenticated session and permissions.'];
    if (error instanceof RouteApiError && error.code === 'NETWORK_ERROR') return ['Backend unavailable', 'Check that Spring Boot is running and reopen this page from the same server.'];
    return ['Live data unavailable', 'The server returned an unexpected response. Refresh to retry. No mock records were substituted.'];
}

function initialize() {
    const $ = id => document.getElementById(id);
    const api = createRouteApi();
    const node = (tag, text, cls) => { const n = document.createElement(tag); n.textContent = text; if (cls) n.className = cls; return n; };
    const content = $('live-content'), retry = $('live-retry');
    function state(title, message, kind = 'info') {
        $('live-notice').className = 'alert alert-' + kind;
        $('live-state').textContent = title; $('live-message').textContent = message;
    }
    // Reuse the existing shared shell without modifying another feature's global.js.
    const headerBadge = document.querySelector('.header-right .badge');
    if (headerBadge) headerBadge.textContent = 'Live · read only';
    const info = document.querySelector('[data-preview-info]');
    if (info) { const icon = info.querySelector('svg'); info.replaceChildren(); if (icon) info.append(icon); info.append(' About live mode'); }
    const context = document.querySelector('.header-context strong');
    if (context) context.textContent = 'Live Learning Workspace';
    const nav = document.querySelector('a.nav-item[aria-current="page"]');
    if (nav) { nav.href = 'route-live.html'; nav.title = 'Live Learning Workspace'; }
    const subjectNav = document.querySelector('a.nav-item[href="subjects-topics.html"]');
    if (subjectNav) { subjectNav.removeAttribute('href'); subjectNav.removeAttribute('aria-current'); subjectNav.setAttribute('aria-disabled','true'); subjectNav.title = 'Open mock preview to edit fictional subjects'; subjectNav.classList.add('pending'); }
    const sidebarNote = document.querySelector('.sidebar-note');
    if (sidebarNote) sidebarNote.textContent = 'StudyRoute · Live read-only integration';
    function clear() {
        content.hidden = true;
        for (const id of ['live-subjects','live-topics','live-edges','live-blocked-list']) $(id).replaceChildren();
        for (const id of ['live-subject-count','live-topic-count','live-eligible-count','live-blocked-count','live-graph-status']) $(id).textContent = '—';
    }
    function render({subjects,topics,graph,validation,eligible,blocked}) {
        const topicNames = new Map(graph.nodes.map(n => [n.topicId,n.topicName]));
        const subjectNames = new Map(subjects.map(s => [s.subjectId,s.subjectName]));
        const name = id => topicNames.get(id) ?? 'Topic #' + id;
        const eligibleIds = new Set(eligible ?? []), blockedIds = new Set((blocked ?? []).map(b => b.topicId));
        $('live-subject-count').textContent = subjects.length;
        $('live-topic-count').textContent = topics.length;
        $('live-eligible-count').textContent = eligible?.length ?? '—';
        $('live-blocked-count').textContent = blocked?.length ?? '—';
        subjects.forEach(s => $('live-subjects').append(node('span',s.subjectName,'badge badge-info')));
        topics.forEach(t => {
            const row = document.createElement('tr');
            const label = eligibleIds.has(t.topicId) ? 'Ready to study' : blockedIds.has(t.topicId) ? 'Blocked' : t.completionStatus === 'COMPLETED' ? 'Completed (recorded)' : 'Not reported';
            row.append(node('td',t.topicName),node('td',subjectNames.get(t.subjectId) ?? 'Unknown subject'),node('td',t.estimatedMinutes),node('td',t.completionStatus ?? 'Not reported'),node('td',label));
            $('live-topics').append(row);
        });
        $('live-empty').hidden = topics.length > 0;
        graph.edges.forEach(e => { const row = document.createElement('tr'); row.append(node('td',name(e.prerequisiteTopicId)),node('td',name(e.dependentTopicId))); $('live-edges').append(row); });
        $('live-edge-empty').hidden = graph.edges.length > 0;
        const valid = validation.valid && !validation.hasCycle;
        $('live-graph-status').className = 'badge badge-' + (valid ? 'success' : 'danger');
        $('live-graph-status').textContent = valid ? 'Acyclic' : 'Invalid graph';
        (blocked ?? []).forEach(b => $('live-blocked-list').append(node('li',name(b.topicId) + ': ' + (b.missingPrerequisiteIds ?? []).map(name).join(', '))));
        $('live-blocked-empty').textContent = blocked === null ? 'Eligibility is unavailable for an invalid graph.' : 'No blocked topics reported.';
        $('live-blocked-empty').hidden = !!blocked?.length;
        content.hidden = false;
    }
    let generation = 0;
    async function refresh() {
        if (retry.disabled) return;
        const requestGeneration = ++generation;
        retry.disabled = true; clear(); state('Connecting to StudyRoute','Checking the authenticated session.');
        try {
            const data = await loadLiveWorkspace(api);
            if (requestGeneration !== generation) return;
            render(data); state('Live records loaded','Read-only data from the Java backend. Refresh to retrieve current records.','success');
        } catch(error) { if (requestGeneration === generation) { clear(); state(...errorState(error),'warning'); } }
        finally { if (requestGeneration === generation) retry.disabled = false; }
    }
    retry.addEventListener('click',refresh);
    // Clear visible private data before navigation, and re-authenticate after a back/forward cache restore.
    window.addEventListener('pagehide',() => { generation++; retry.disabled = false; clear(); });
    window.addEventListener('pageshow',event => { if (event.persisted) refresh(); });
    refresh();
}
if (typeof document !== 'undefined') {
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded',initialize,{once:true});
    else initialize();
}
