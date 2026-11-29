(() => {
    'use strict';
    const $ = id => document.getElementById(id);
    const content = $('dashboard-content'), loading = $('loading'), feedback = $('feedback'), refresh = $('refresh');
    const logout = document.querySelector('[data-auth-logout]');
    const redirect = notice => location.replace('login.html?notice=' + notice);
    const set = (id,value) => { $(id).textContent = String(value); };
    const percent = value => {
        if (typeof value !== 'number' || !Number.isFinite(value) || value < 0 || value > 100) throw new Error('Invalid progress response.');
        return value;
    };
    const format = value => percent(value).toLocaleString(undefined,{maximumFractionDigits:2}) + '%';
    function counts(p) {
        for (const k of ['totalTopics','completedTopics','inProgressTopics','notStartedTopics']) {
            if (!Number.isSafeInteger(p[k]) || p[k] < 0) throw new Error('Invalid topic counts.');
        }
        if (p.completedTopics+p.inProgressTopics+p.notStartedTopics !== p.totalTopics) throw new Error('Inconsistent topic counts.');
        percent(p.completionPercentage);
    }
    async function get(path) {
        const response = await fetch('/api/v1'+path,{credentials:'same-origin',cache:'no-store',headers:{Accept:'application/json'}});
        let payload;
        try { payload = await response.json(); } catch { throw Object.assign(new Error('Unexpected server response.'),{status:response.status}); }
        if (!response.ok || payload.success !== true) throw Object.assign(new Error(payload.error?.message || 'Could not retrieve dashboard information.'),{status:response.status});
        return payload.data;
    }
    function render(overall, subjects) {
        counts(overall);
        if (!Number.isSafeInteger(overall.totalSubjects) || overall.totalSubjects < 0 || !Array.isArray(subjects)) throw new Error('Invalid subject response.');
        subjects.forEach(counts);
        set('subjects-count',overall.totalSubjects); set('topics-count',overall.totalTopics); set('completed-count',overall.completedTopics);
        set('percentage',format(overall.completionPercentage)); set('ring-value',format(overall.completionPercentage));
        set('legend-completed',overall.completedTopics); set('legend-ongoing',overall.inProgressTopics); set('legend-not-started',overall.notStartedTopics);
        const a = overall.totalTopics ? overall.completedTopics/overall.totalTopics*100 : 0;
        const b = overall.totalTopics ? (overall.completedTopics+overall.inProgressTopics)/overall.totalTopics*100 : 0;
        $('ring').style.setProperty('--completed',a+'%'); $('ring').style.setProperty('--ongoing-end',b+'%');
        $('empty-overall').hidden = overall.totalTopics !== 0;
        $('empty-subjects').hidden = subjects.length !== 0;
        const nodes = subjects.map(p => {
            const row = document.createElement('div'); row.className='dash-subject';
            const top = document.createElement('div'); top.className='dash-subject-top';
            const heading = document.createElement('h3'); heading.textContent=p.subjectName;
            const value = document.createElement('strong'); value.textContent=format(p.completionPercentage); top.append(heading,value);
            const bar = document.createElement('div'); bar.className='progress-bar'; bar.setAttribute('role','progressbar'); bar.setAttribute('aria-label',p.subjectName+' completion'); bar.setAttribute('aria-valuemin','0'); bar.setAttribute('aria-valuemax','100'); bar.setAttribute('aria-valuenow',String(p.completionPercentage));
            const fill = document.createElement('span'); fill.style.width=percent(p.completionPercentage)+'%'; bar.append(fill);
            const detail = document.createElement('p'); detail.textContent=`${p.completedTopics} of ${p.totalTopics} completed · ${p.inProgressTopics} in progress`;
            row.append(top,bar,detail); return row;
        });
        $('subject-list').replaceChildren(...nodes);
    }
    let busy=false;
    function fail(error) { if(error.status===401) redirect('expired'); else { feedback.textContent=error.message||'Unable to load dashboard.'; feedback.hidden=false; } }
    async function load() {
        if(busy) return; busy=true; refresh.disabled=true; logout.disabled=true; feedback.hidden=true; content.hidden=true; loading.hidden=false;
        try {
            const profile=await window.StudyRouteAuth.profile();
            document.querySelector('[data-account-name]').textContent=profile.fullName;
            set('welcome','Welcome back, '+profile.fullName+'. Here is your learning progress.');
            const [overall,subjects]=await Promise.all([get('/progress/overall'),get('/dashboard/subjects')]);
            render(overall,subjects); content.hidden=false;
        } catch(error) { fail(error); }
        finally { loading.hidden=true; busy=false; refresh.disabled=false; logout.disabled=false; }
    }
    refresh.addEventListener('click',load);
    logout.addEventListener('click',async()=>{
        if(busy) return; busy=true; logout.disabled=true; refresh.disabled=true; feedback.hidden=true;
        try { await window.StudyRouteAuth.logout(); content.hidden=true; redirect('logout'); }
        catch(error) { fail(error); }
        finally {busy=false; logout.disabled=false; refresh.disabled=false;}
    });
    window.addEventListener('pageshow',e=>{if(e.persisted){content.hidden=true;load();}});
    load();
})();
