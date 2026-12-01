/* StudyRoute Learning Debt and Recovery API client. */
(() => {
    'use strict';

    async function request(path, method = 'GET', body, csrf) {
        const headers = { Accept: 'application/json' };

        if (body !== undefined) {
            headers['Content-Type'] = 'application/json';
        }

        if (csrf) {
            headers[csrf.headerName] = csrf.token;
        }

        const response = await fetch('/api/v1' + path, {
            method,
            headers,
            credentials: 'same-origin',
            cache: 'no-store',
            ...(body === undefined
                ? {}
                : { body: JSON.stringify(body) })
        });

        if (response.status === 204) {
            return null;
        }

        let payload;

        try {
            payload = await response.json();
        } catch {
            throw Object.assign(
                new Error('Unexpected server response.'),
                { status: response.status }
            );
        }

        if (!response.ok || payload.success !== true) {
            throw Object.assign(
                new Error(payload.error?.message || 'Request failed.'),
                {
                    status: response.status,
                    code: payload.error?.code
                }
            );
        }

        return payload.data;
    }

    async function mutate(path, method, body) {
        const csrf = await request('/auth/csrf');

        if (
            csrf?.headerName !== 'X-CSRF-TOKEN' ||
            typeof csrf.token !== 'string' ||
            !csrf.token
        ) {
            throw new Error('Could not obtain security token.');
        }

        return request(path, method, body, csrf);
    }

    function query(filters = {}) {
        const params = new URLSearchParams();

        Object.entries(filters).forEach(([key, value]) => {
            if (value !== undefined && value !== null && value !== '') {
                params.set(key, value);
            }
        });

        return params.size ? '?' + params.toString() : '';
    }

    window.StudyRouteDebtApi = Object.freeze({

        tasks: filters =>
            request('/academic-tasks' + query(filters)),

        task: id =>
            request('/academic-tasks/' + id),

        createTask: data =>
            mutate('/academic-tasks', 'POST', data),

        updateTask: (id, data) =>
            mutate('/academic-tasks/' + id, 'PUT', data),

        updateTaskStatus: (id, taskStatus) =>
            mutate('/academic-tasks/' + id + '/status',
                'PATCH', { taskStatus }),

        deleteTask: id =>
            mutate('/academic-tasks/' + id, 'DELETE'),

        overdueTasks: () =>
            request('/academic-tasks/overdue'),

        upcomingTasks: (days = 7) =>
            request('/academic-tasks/upcoming' + query({ days })),

        prioritizedTasks: () =>
            request('/academic-tasks/prioritized'),

        learningDebt: () =>
            request('/learning-debt'),

        analyzeDebt: (subjectIds = []) =>
            mutate('/learning-debt/analyze',
                'POST', { subjectIds }),

        dependencyImpact: topicId =>
            request('/learning-debt/impact/' + topicId),

        recoveryPlans: () =>
            request('/recovery-plans'),

        recoveryPlan: id =>
            request('/recovery-plans/' + id),

        generatePlan: data =>
            mutate('/recovery-plans/generate', 'POST', data),

        recalculatePlan: (id, data) =>
            mutate('/recovery-plans/' + id + '/recalculate',
                'POST', data),

        updatePlanStatus: (id, planStatus) =>
            mutate('/recovery-plans/' + id + '/status',
                'PATCH', { planStatus }),

        updateItemStatus: (id, recoveryStatus) =>
            mutate('/recovery-items/' + id + '/status',
                'PATCH', { recoveryStatus })
    });

    window.StudyRouteDebtUI = Object.freeze({

        escape(value) {
            return String(value ?? '').replace(
                /[&<>"']/g,
                character => ({
                    '&': '&amp;',
                    '<': '&lt;',
                    '>': '&gt;',
                    '"': '&quot;',
                    "'": '&#39;'
                })[character]
            );
        },

        label(value) {
            return String(value ?? '')
                .toLowerCase()
                .replaceAll('_', ' ')
                .replace(/^./, c => c.toUpperCase());
        },

        date(value) {
            if (!value) return 'No deadline';

            return new Date(value).toLocaleString();
        },

        duration(minutes) {
            const hours = Math.floor(minutes / 60);
            const remaining = minutes % 60;

            return hours
                ? `${hours}h ${remaining}m`
                : `${remaining}m`;
        },

        feedback(message, error = true) {
            const element = document.getElementById('feedback');

            if (!element) return;

            element.textContent = message;
            element.className = error
                ? 'alert alert-danger'
                : 'alert alert-success';

            element.hidden = false;
        },

        clearFeedback() {
            const element = document.getElementById('feedback');

            if (element) element.hidden = true;
        },

        handleError(error) {
            if (error.status === 401) {
                location.replace('login.html?notice=expired');
                return;
            }

            this.feedback(error.message || 'Unable to complete request.');
        },

        async init() {
            const auth = window.StudyRouteAuth;
            const profile = await auth.profile();

            const account = document.querySelector('[data-account-name]');

            if (account) account.textContent = profile.fullName;

            const logout = document.querySelector('[data-auth-logout]');

            logout?.addEventListener('click', async () => {
                logout.disabled = true;

                try {
                    await auth.logout();
                    location.replace('login.html?notice=logout');
                } catch (error) {
                    this.handleError(error);
                    logout.disabled = false;
                }
            });

            return profile;
        },

        async run(button, action) {
            if (button?.disabled) return;

            if (button) button.disabled = true;

            this.clearFeedback();

            try {
                return await action();
            } catch (error) {
                this.handleError(error);
            } finally {
                if (button) button.disabled = false;
            }
        }
    });
})();