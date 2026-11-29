/* Same-origin API client for shared authentication. No credential storage. */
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
        try { payload = await response.json(); } catch { throw Object.assign(new Error('Unexpected server response. Check that StudyRoute is running.'), {status:response.status}); }
        if (!response.ok || payload.success !== true) {
            throw Object.assign(new Error(payload.error?.message || 'Request failed.'), {status:response.status, code:payload.error?.code});
        }
        return payload.data;
    }
    async function mutate(path, method, body) {
        const csrf = await request('/auth/csrf');
        if (csrf?.headerName !== 'X-CSRF-TOKEN' || typeof csrf.token !== 'string' || !csrf.token) throw new Error('Could not obtain security token.');
        return request(path, method, body, csrf);
    }
    window.StudyRouteAuth = Object.freeze({
        register: data => mutate('/auth/register','POST',data),
        login: data => mutate('/auth/login','POST',data),
        profile: () => request('/students/me'),
        update: data => mutate('/students/me','PATCH',data),
        password: data => mutate('/students/me/password','PUT',data),
        logout: () => mutate('/auth/logout','POST')
    });
})();
