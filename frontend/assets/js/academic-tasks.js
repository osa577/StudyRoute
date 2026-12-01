(() => {
    'use strict';

    const api = window.StudyRouteDebtApi;
    const ui = window.StudyRouteDebtUI;

    const $ = id => document.getElementById(id);
    const escape = ui.escape;

    const dialog = $('task-dialog');
    const form = $('task-form');

    let allTasks = [];
    let visibleTasks = [];
    let editingId = null;
    let loadVersion = 0;

    const active = task =>
        ['PENDING', 'IN_PROGRESS'].includes(task.taskStatus);

    function statistics() {
        $('total-tasks').textContent = allTasks.length;

        $('active-tasks').textContent =
            allTasks.filter(active).length;

        $('overdue-tasks').textContent =
            allTasks.filter(task =>
                active(task) &&
                task.deadline &&
                new Date(task.deadline).getTime() < Date.now()
            ).length;

        $('completed-tasks').textContent =
            allTasks.filter(task =>
                task.taskStatus === 'COMPLETED'
            ).length;
    }

    function statusBadge(status) {
        const styles = {
            PENDING: 'badge-neutral',
            IN_PROGRESS: 'badge-info',
            COMPLETED: 'badge-success',
            CANCELLED: 'badge-neutral'
        };

        return `<span class="badge ${styles[status] || 'badge-neutral'}">
            ${escape(ui.label(status))}
        </span>`;
    }

    function render() {
        const search = $('search').value.trim().toLowerCase();

        const tasks = visibleTasks.filter(task =>
            task.title.toLowerCase().includes(search)
        );

        $('empty').hidden = tasks.length !== 0;

        $('task-rows').innerHTML = tasks.map(task => `
            <tr>
                <td>
                    <strong>${escape(task.title)}</strong>
                    <div class="ld-muted">
                        Subject #${escape(task.subjectId)}
                        ${task.topicId ? ' · Topic #' + escape(task.topicId) : ''}
                    </div>
                </td>

                <td>${escape(ui.label(task.taskType))}</td>

                <td>${escape(ui.date(task.deadline))}</td>

                <td>${escape(task.priorityLevel)}</td>

                <td>${escape(ui.duration(task.estimatedMinutes))}</td>

                <td>${statusBadge(task.taskStatus)}</td>

                <td>
                    <div class="ld-actions">
                        <button type="button" class="btn btn-outline"
                            data-action="edit" data-id="${escape(task.taskId)}">
                            Edit
                        </button>

                        ${active(task) ? `
                            <button type="button" class="btn btn-outline"
                                data-action="complete"
                                data-id="${escape(task.taskId)}">
                                Complete
                            </button>

                            ${task.taskStatus === 'PENDING' ? `
                                <button type="button" class="btn btn-outline"
                                    data-action="start"
                                    data-id="${escape(task.taskId)}">
                                    Start
                                </button>` : ''}

                            <button type="button" class="btn btn-outline"
                                data-action="cancel"
                                data-id="${escape(task.taskId)}">
                                Cancel
                            </button>` : ''}

                        <button type="button" class="btn btn-danger"
                            data-action="delete" data-id="${escape(task.taskId)}">
                            Delete
                        </button>
                    </div>
                </td>
            </tr>
        `).join('');
    }

    async function load() {
        const version = ++loadVersion;

        $('loading').hidden = false;

        try {
            const filter = $('task-filter').value;

            const tasks = await api.tasks();

            let selected;

            switch (filter) {
                case 'overdue':
                    selected = await api.overdueTasks();
                    break;

                case 'upcoming':
                    selected = await api.upcomingTasks(7);
                    break;

                case 'prioritized':
                    selected = await api.prioritizedTasks();
                    break;

                case 'all':
                    selected = tasks;
                    break;

                default:
                    selected = tasks.filter(task =>
                        task.taskStatus === filter
                    );
            }

            if (version !== loadVersion) return;

            allTasks = tasks;
            visibleTasks = selected;

            statistics();
            render();

            $('workspace').hidden = false;

        } finally {
            if (version === loadVersion) {
                $('loading').hidden = true;
            }
        }
    }

    function localDateTime(value) {
        if (!value) return '';

        const date = new Date(value);

        return new Date(
            date.getTime() - date.getTimezoneOffset() * 60000
        ).toISOString().slice(0, 16);
    }

    function openForm(task = null) {
        editingId = task?.taskId ?? null;

        form.reset();
        $('dialog-error').hidden = true;

        $('dialog-title').textContent =
            task ? 'Edit academic task' : 'Add academic task';

        if (task) {
            form.elements.title.value = task.title;
            form.elements.subjectId.value = task.subjectId;
            form.elements.topicId.value = task.topicId ?? '';
            form.elements.taskType.value = task.taskType;
            form.elements.deadline.value = localDateTime(task.deadline);
            form.elements.priorityLevel.value = task.priorityLevel;
            form.elements.estimatedMinutes.value = task.estimatedMinutes;
            form.elements.description.value = task.description ?? '';
        }

        updateDeadlineRequirement();

        window.StudyRouteUI.openDialog(dialog);
    }

    function updateDeadlineRequirement() {
        form.elements.deadline.required =
            ['ASSIGNMENT', 'EXAMINATION']
                .includes(form.elements.taskType.value);
    }

    form.elements.taskType.addEventListener(
        'change', updateDeadlineRequirement
    );

    $('add-task').addEventListener('click', () => openForm());

    $('cancel-task').addEventListener('click', () =>
        window.StudyRouteUI.closeDialog(dialog)
    );

    $('search').addEventListener('input', render);

    $('task-filter').addEventListener('change', () =>
        load().catch(error => ui.handleError(error))
    );

    $('refresh').addEventListener('click', event =>
        ui.run(event.currentTarget, load)
    );

    form.addEventListener('submit', async event => {
        event.preventDefault();

        const button = form.querySelector('button[type="submit"]');

        if (button.disabled) return;

        button.disabled = true;
        $('dialog-error').hidden = true;

        try {
            const fields = Object.fromEntries(new FormData(form));

            const payload = {
                subjectId: Number(fields.subjectId),
                topicId: fields.topicId
                    ? Number(fields.topicId)
                    : null,
                title: fields.title.trim(),
                description: fields.description.trim(),
                taskType: fields.taskType,
                deadline: fields.deadline
                    ? new Date(fields.deadline).toISOString()
                    : null,
                priorityLevel: Number(fields.priorityLevel),
                estimatedMinutes: Number(fields.estimatedMinutes)
            };

            if (editingId !== null) {
                await api.updateTask(editingId, payload);
            } else {
                await api.createTask(payload);
            }

            window.StudyRouteUI.closeDialog(dialog);
            window.StudyRouteUI.notify('Academic task saved.');

            await load();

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

    $('task-rows').addEventListener('click', event => {
        const button = event.target.closest('[data-action]');

        if (!button) return;

        const id = Number(button.dataset.id);

        ui.run(button, async () => {
            switch (button.dataset.action) {

                case 'edit':
                    openForm(await api.task(id));
                    return;

                case 'complete':
                    await api.updateTaskStatus(id, 'COMPLETED');
                    break;

                case 'start':
                    await api.updateTaskStatus(id, 'IN_PROGRESS');
                    break;

                case 'cancel':
                    if (!confirm('Cancel this academic task?')) return;

                    await api.updateTaskStatus(id, 'CANCELLED');
                    break;

                case 'delete':
                    if (!confirm('Permanently delete this academic task?')) return;

                    await api.deleteTask(id);
                    break;
            }

            window.StudyRouteUI.notify('Academic task updated.');

            await load();
        });
    });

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
        if (event.persisted) {
            location.reload();
        }
    });

    init();
})();