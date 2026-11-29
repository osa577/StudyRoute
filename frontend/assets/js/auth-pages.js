(() => {
    'use strict';
    const api = window.StudyRouteAuth;
    const page = document.body.dataset.authPage;
    const feedback = document.getElementById('feedback');
    const show = (message, kind = 'error') => { feedback.textContent = message; feedback.dataset.kind = kind; feedback.hidden = false; };
    const goLogin = reason => location.replace('login.html' + (reason ? '?notice=' + reason : ''));
    const formData = form => Object.fromEntries(new FormData(form));
    const checkPassword = (password, confirmation) => {
        if (password !== confirmation) throw new Error('Passwords do not match.');
        if ([...password].length < 12 || new TextEncoder().encode(password).length > 72 || !password.trim()) throw new Error('Password must contain at least 12 characters and at most 72 UTF-8 bytes.');
    };
    let busy = false;
    async function run(button, task, redirect401 = false) {
        if (busy) return;
        busy = true; button.disabled = true; feedback.hidden = true;
        try { await task(); }
        catch (error) {
            if (redirect401 && error.status === 401 && error.code === 'AUTHENTICATION_REQUIRED') { goLogin('expired'); return; }
            show(error.message || 'Unable to complete request.');
        } finally { busy = false; button.disabled = false; }
    }
    if (page === 'login' || page === 'register') {
        const notice = new URLSearchParams(location.search).get('notice');
        const messages = {registered:'Account created. Sign in to continue.',changed:'Password changed. Sign in with your new password.',logout:'You have been signed out.',expired:'Your session has ended. Sign in again.'};
        if (Object.hasOwn(messages,notice)) show(messages[notice],notice==='expired'?'error':'success');
        const form = document.getElementById('auth-form');
        form.addEventListener('submit', event => {
            event.preventDefault(); const data = formData(form);
            run(form.querySelector('button[type=submit]'), async () => {
                if (page === 'register') {
                    checkPassword(data.password,data.confirmPassword);
                    const {confirmPassword,...body} = data;
                    await api.register(body); form.reset(); goLogin('registered');
                } else {
                    await api.login(data); form.reset(); location.replace('dashboard.html');
                }
            });
        });
        return;
    }
    if (page !== 'profile') return;
    const content = document.getElementById('profile-content');
    const loading = document.getElementById('loading');
    const profileForm = document.getElementById('profile-form');
    const passwordForm = document.getElementById('password-form');
    const logout = document.querySelector('[data-auth-logout]');
    function render(profile) {
        profileForm.elements.fullName.value = profile.fullName;
        profileForm.elements.timezone.value = profile.timezone;
        document.getElementById('profile-email').value = profile.email;
        document.querySelector('[data-account-name]').textContent = profile.fullName;
        loading.hidden = true; content.hidden = false;
    }
    async function load() {
        try { render(await api.profile()); }
        catch (error) { loading.hidden = true; content.hidden = true; if (error.status === 401) goLogin('expired'); else show(error.message); }
    }
    profileForm.addEventListener('submit', event => {
        event.preventDefault();
        run(profileForm.querySelector('button'), async () => { render(await api.update(formData(profileForm))); show('Profile updated successfully.','success'); }, true);
    });
    passwordForm.addEventListener('submit', event => {
        event.preventDefault();
        run(passwordForm.querySelector('button'), async () => {
            const {currentPassword,newPassword,confirmPassword} = formData(passwordForm);
            checkPassword(newPassword,confirmPassword);
            await api.password({currentPassword,newPassword}); passwordForm.reset(); goLogin('changed');
        },true);
    });
    logout.addEventListener('click', () => run(logout,async () => {await api.logout(); content.hidden=true; goLogin('logout');},true));
    window.addEventListener('pageshow',event => {if (event.persisted) {content.hidden=true; load();}});
    load();
})();
