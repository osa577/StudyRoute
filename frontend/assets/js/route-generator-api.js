/** StudyRoute route-generator HTTP adapter. No UI or authentication bypass.
 * Serve the frontend from the same origin as Spring Boot when integrated.
 * The shared authentication layer must provide the CSRF token in memory.
 */
export class RouteApiError extends Error {
    constructor(status, code, message, details = []) {
        super(message); this.name = 'RouteApiError';
        this.status = status; this.code = code; this.details = details;
    }
}

export function createRouteApi({ fetchImpl = globalThis.fetch, getCsrfToken = () => null } = {}) {
    const base = '/api/v1';
    const id = value => {
        if (!Number.isSafeInteger(value) || value <= 0) throw new TypeError('Expected a positive safe integer identifier');
        return String(value);
    };
    const subjectScope = value => value == null ? '' : '?subjectId=' + id(value);
    const subjectBody = ({ subjectName, description = null }) => ({ subjectName, description });
    const topicBody = ({ topicName, description = null, estimatedMinutes }) => ({ topicName, description, estimatedMinutes });
    async function request(path, method = 'GET', body) {
        const headers = { Accept: 'application/json' };
        if (body !== undefined) headers['Content-Type'] = 'application/json';
        if (method !== 'GET' && method !== 'HEAD') {
            const token = await getCsrfToken();
            if (typeof token !== 'string' || !token.trim()) {
                throw new RouteApiError(0, 'CSRF_TOKEN_REQUIRED', 'Sign in and obtain a CSRF token before continuing.');
            }
            headers['X-CSRF-TOKEN'] = token;
        }
        let response;
        try {
            response = await fetchImpl(base + path, { method, headers, credentials: 'same-origin', cache: 'no-store',
                ...(body === undefined ? {} : { body: JSON.stringify(body) }) });
        } catch {
            throw new RouteApiError(0, 'NETWORK_ERROR', 'Unable to connect to StudyRoute.');
        }
        if (response.status === 204) return null;
        let payload;
        try { payload = await response.json(); } catch {
            throw new RouteApiError(response.status, 'INVALID_RESPONSE', 'The server returned an unexpected response.');
        }
        if (!response.ok || payload?.success !== true) {
            const error = payload?.error;
            throw new RouteApiError(response.status, error?.code ?? 'REQUEST_FAILED',
                error?.message ?? 'The request could not be completed.', error?.details ?? []);
        }
        return payload.data;
    }
    return Object.freeze({
        listSubjects: () => request('/subjects'),
        getSubject: subjectId => request('/subjects/' + id(subjectId)),
        createSubject: body => request('/subjects', 'POST', subjectBody(body)),
        updateSubject: (subjectId, body) => request('/subjects/' + id(subjectId), 'PUT', subjectBody(body)),
        deleteSubject: subjectId => request('/subjects/' + id(subjectId), 'DELETE'),
        listTopics: () => request('/topics'),
        listSubjectTopics: subjectId => request('/subjects/' + id(subjectId) + '/topics'),
        getTopic: topicId => request('/topics/' + id(topicId)),
        updateTopicProgress: (topicId, completionStatus) => {
            if (!['NOT_STARTED','IN_PROGRESS','COMPLETED'].includes(completionStatus))
                throw new TypeError('Invalid completion status');
            return request('/topics/' + id(topicId) + '/progress', 'PATCH', { completionStatus });
        },
        createTopic: (subjectId, body) => request('/subjects/' + id(subjectId) + '/topics', 'POST', topicBody(body)),
        updateTopic: (topicId, body) => request('/topics/' + id(topicId), 'PUT', topicBody(body)),
        deleteTopic: topicId => request('/topics/' + id(topicId), 'DELETE'),
        listPrerequisites: () => request('/prerequisites'),
        listTopicPrerequisites: topicId => request('/topics/' + id(topicId) + '/prerequisites'),
        listTopicDependents: topicId => request('/topics/' + id(topicId) + '/dependents'),
        createPrerequisite: (prerequisiteTopicId, dependentTopicId) => {
            id(prerequisiteTopicId); id(dependentTopicId);
            return request('/prerequisites', 'POST', { prerequisiteTopicId, dependentTopicId });
        },
        deletePrerequisite: (required, dependent) => request('/prerequisites/' + id(required) + '/' + id(dependent), 'DELETE'),
        getGraph: () => request('/learning-routes/graph'),
        generateRoute: ({ subjectIds = [], includeCompleted = false } = {}) => {
            if (!Array.isArray(subjectIds) || typeof includeCompleted !== 'boolean') throw new TypeError('Invalid route options');
            subjectIds.forEach(id);
            return request('/learning-routes/generate', 'POST', { subjectIds, includeCompleted });
        },
        getEligibleTopics: subjectId => request('/learning-routes/eligible-topics' + subjectScope(subjectId)),
        getBlockedTopics: subjectId => request('/learning-routes/blocked-topics' + subjectScope(subjectId)),
        validateGraph: () => request('/learning-routes/validate')
    });
}

/** Obtain a fresh masked token through the shared authentication endpoint. */
export async function getSharedCsrfToken(fetchImpl = globalThis.fetch) {
    let response;
    try {
        response = await fetchImpl('/api/v1/auth/csrf', {
            credentials: 'same-origin', cache: 'no-store', headers: {Accept: 'application/json'}
        });
    } catch { throw new RouteApiError(0, 'NETWORK_ERROR', 'Unable to connect to StudyRoute.'); }
    let payload;
    try { payload = await response.json(); } catch {
        throw new RouteApiError(response.status, 'INVALID_RESPONSE', 'Unexpected security response.');
    }
    if (!response.ok || payload?.success !== true || payload.data?.headerName !== 'X-CSRF-TOKEN'
        || typeof payload.data?.token !== 'string' || !payload.data.token.trim()) {
        throw new RouteApiError(response.status, payload?.error?.code ?? 'CSRF_TOKEN_REQUIRED',
            payload?.error?.message ?? 'Could not obtain a security token.');
    }
    return payload.data.token;
}
