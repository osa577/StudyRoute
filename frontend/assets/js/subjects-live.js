/* Authenticated academic workspace. Server is the only source of records. */
import {createRouteApi, getSharedCsrfToken} from "./route-generator-api.js";
(() => {
    'use strict';
    const api = createRouteApi({getCsrfToken: () => getSharedCsrfToken()});
    let subjects = [], topics = [], busy = false, loaded = false, generation = 0;
    const auth = window.StudyRouteAuth;
    const logout = document.querySelector('[data-auth-logout]');
    const content = document.getElementById('academic-content');
    let editing = null, deleting = null;
    const $ = id => document.getElementById(id);
    const normalize = value => value.trim().toLocaleLowerCase('en-US');
    const node = (tag, text, cls) => { const el = document.createElement(tag); if(text!==undefined) el.textContent=text; if(cls) el.className=cls; return el; };
    const action = (text, fn, danger=false) => { const b=node('button',text,`btn ${danger?'btn-danger':'btn-outline'}`); b.type='button'; b.addEventListener('click',fn); return b; };
    const notify = message => window.StudyRouteUI.notify(message);
    const edit = $('edit-dialog'), del = $('delete-dialog');
    function options(select, all=false) {
        const old=select.value; select.replaceChildren();
        if(all) select.add(new Option('All subjects',''));
        subjects.forEach(s=>select.add(new Option(s.subjectName,String(s.subjectId))));
        if([...select.options].some(o=>o.value===old)) select.value=old;
    }
    function render() {
        $('subject-count').textContent=subjects.length; $('topic-count').textContent=topics.length;
        $('duration-total').textContent=topics.reduce((sum,t)=>sum+t.estimatedMinutes,0)+' min';
        $('add-topic').disabled=busy||!loaded||subjects.length===0; $('add-subject').disabled=busy||!loaded;
        options($('subject-filter'),true);
        const list=$('subject-list'), rows=$('topic-rows'); list.replaceChildren(); rows.replaceChildren();
        const filteredSubjects=subjects.filter(s=>normalize(s.subjectName).includes(normalize($('subject-search').value)));
        if(!filteredSubjects.length) list.append(node('p','No matching subjects. Add a subject or change your search.','empty-state'));
        filteredSubjects.forEach(s=>{
            const item=node('article',undefined,'lr-subject-item');
            item.append(node('h3',s.subjectName),node('p',s.description||'No description','muted'),node('p',`${topics.filter(t=>t.subjectId===s.subjectId).length} topics`,'badge badge-info'));
            const actions=node('div',undefined,'lr-actions'); actions.append(action('View topics',()=>{$('subject-filter').value=String(s.subjectId); $('topic-search').value=''; render(); $('subject-filter').focus();}),action('Edit',()=>openEdit('subject',s)),action('Delete',()=>openDelete('subject',s),true)); item.append(actions); list.append(item);
        });
        const filter=$('subject-filter').value, term=normalize($('topic-search').value);
        const filteredTopics=topics.filter(t=>(!filter||String(t.subjectId)===filter)&&normalize(t.topicName).includes(term));
        filteredTopics.forEach(t=>{
            const tr=node('tr'), name=node('td'); name.append(node('strong',t.topicName),node('span',t.description||'','lr-topic-description'));
            tr.append(name,node('td',subjects.find(s=>s.subjectId===t.subjectId)?.subjectName ?? 'Unknown subject'),node('td',t.estimatedMinutes+' min'));
            const td=node('td'), actions=node('div',undefined,'lr-actions'); actions.append(action('Edit',()=>openEdit('topic',t)),action('Delete',()=>openDelete('topic',t),true)); td.append(actions); tr.append(td); rows.append(tr);
        });
        $('topic-empty').hidden=filteredTopics.length>0;
    }
    function openEdit(kind, item=null) {
        if (busy || !loaded) return; editing={kind,item}; const isTopic=kind==='topic';
        $('edit-form').reset(); $('edit-title').textContent=`${item?'Edit':'Add'} ${kind}`; $('edit-error').textContent='';
        $('subject-field').hidden=$('duration-field').hidden=!isTopic;
        $('edit-subject').required=$('edit-duration').required=isTopic;
        $('edit-subject').disabled=!isTopic||!!item; $('edit-duration').disabled=!isTopic;
        options($('edit-subject')); if(isTopic) $('edit-subject').value=String(item?.subjectId||$('subject-filter').value||subjects[0]?.subjectId);
        $('edit-name').value=item?.[isTopic?'topicName':'subjectName']||''; $('edit-description').value=item?.description||'';
        $('edit-duration').value=isTopic?item?.estimatedMinutes||60:''; edit.showModal(); $('edit-name').focus();
    }
    function notice(title,message,kind='info') {
        $('academic-notice').className='alert alert-'+kind;
        $('academic-state').textContent=title; $('academic-message').textContent=message;
    }
    function clear() {
        loaded=false; subjects=[]; topics=[]; content.hidden=true;
        $('subject-list').replaceChildren(); $('topic-rows').replaceChildren();
        document.querySelector('[data-account-name]').textContent='Account';
        $('add-subject').disabled=true; $('add-topic').disabled=true;
    }
    function controls() {
        $('academic-refresh').disabled=busy; logout.disabled=busy;
        $('add-subject').disabled=busy||!loaded; $('add-topic').disabled=busy||!loaded||!subjects.length;
        $('edit-form').querySelector('button[type=submit]').disabled=busy;
    }
    function expired(error) {
        if (error.status===401) { clear(); location.replace('login.html?notice=expired'); return true; }
        return false;
    }
    async function load() {
        const ticket=++generation; clear();
        notice('Loading academic records','Retrieving your current records from StudyRoute.');
        const profile=await auth.profile();
        const [nextSubjects,nextTopics]=await Promise.all([api.listSubjects(),api.listTopics()]);
        if(ticket!==generation) return false;
        if(!Array.isArray(nextSubjects)||!Array.isArray(nextTopics)) throw new Error('Unexpected academic response.');
        subjects=nextSubjects; topics=nextTopics; loaded=true;
        document.querySelector('[data-account-name]').textContent=profile.fullName;
        render(); content.hidden=false;
        notice('Live records loaded','Changes are saved to your StudyRoute account.','success');
        return true;
    }
    async function refresh() {
        if(busy)return; busy=true; controls();
        try { await load(); } catch(error) { clear(); if(!expired(error)) notice('Unable to load records',error.message||'Refresh to try again.','warning'); }
        finally {busy=false;controls();}
    }
    async function mutate(operation,success,dialog,showError) {
        if(busy||!loaded)return;
        busy=true; controls(); let saved=false;
        try {
            await operation(); saved=true;
            if(dialog?.open) dialog.close();
            if(await load()) notify(success);
        } catch(error) {
            if(!expired(error)) {
                if(saved) {clear();notice('Change saved; refresh required','The server accepted the change, but records could not be reloaded. Refresh before editing again.','warning');}
                else showError(error.message||'The request failed. Refresh before retrying if the connection was interrupted.');
            }
        } finally {busy=false;controls();}
    }
    $('edit-form').addEventListener('submit',e=>{
        e.preventDefault(); if(!editing||busy||!loaded)return;
        const {kind,item}=editing, isTopic=kind==='topic';
        const name=$('edit-name').value.trim(), description=$('edit-description').value.trim()||null;
        const sid=Number($('edit-subject').value), duration=Number($('edit-duration').value);
        const fail=message=>{$('edit-error').textContent=message;};
        fail('');
        if(!name||name.length>150) return fail('Enter a name between 1 and 150 characters.');
        if(isTopic&&(!subjects.some(s=>s.subjectId===sid)||!Number.isInteger(duration)||duration<1||duration>2147483647)) return fail('Select a subject and enter a valid positive whole-minute duration.');
        const body=isTopic?{topicName:name,description,estimatedMinutes:duration}:{subjectName:name,description};
        const operation=isTopic?(item?()=>api.updateTopic(item.topicId,body):()=>api.createTopic(sid,body)):(item?()=>api.updateSubject(item.subjectId,body):()=>api.createSubject(body));
        mutate(operation,`${isTopic?'Topic':'Subject'} ${item?'updated':'added'}.`,edit,fail);
    });
    $('cancel-edit').addEventListener('click',()=>{if(!busy)edit.close();});
    function openDelete(kind,item) {
        if(busy||!loaded)return;
        if(kind==='subject'&&topics.some(t=>t.subjectId===item.subjectId)){notify('Delete or resolve the subject’s topics before deleting this subject.');return;}
        deleting={kind,item}; $('delete-message').textContent=`Delete “${item.subjectName||item.topicName}” from your StudyRoute account?${kind==='topic'?' Related records may prevent deletion or be removed according to database rules. This cannot be undone.':''}`; del.returnValue=''; del.showModal();
    }
    del.addEventListener('close',()=>{
        const target=deleting; deleting=null;
        if(del.returnValue!=='confirm'||!target||busy||!loaded)return;
        const {kind,item}=target;
        mutate(()=>kind==='subject'?api.deleteSubject(item.subjectId):api.deleteTopic(item.topicId),
            `${kind==='subject'?'Subject':'Topic'} deleted.`,null,
            message=>notice('Deletion not completed',message,'warning'));
    });
    $('add-subject').addEventListener('click',()=>openEdit('subject')); $('add-topic').addEventListener('click',()=>openEdit('topic'));
    $('subject-search').addEventListener('input',render); $('topic-search').addEventListener('input',render); $('subject-filter').addEventListener('change',render);
    $('academic-refresh').addEventListener('click',refresh);
    logout.addEventListener('click',async()=>{
        if(busy)return;busy=true;controls();
        try {await auth.logout();clear();location.replace('login.html?notice=logout');}
        catch(error){if(!expired(error))notice('Sign-out failed',error.message||'Try again.','warning');}
        finally{busy=false;controls();}
    });
    edit.addEventListener('cancel',e=>{if(busy)e.preventDefault();});
    $('cancel-edit').addEventListener('click',e=>{if(busy)e.preventDefault();});
    window.addEventListener('pagehide',()=>{generation++;clear();if(edit.open)edit.close();if(del.open){del.returnValue='cancel';del.close();}});
    window.addEventListener('pageshow',e=>{if(e.persisted){busy=false;refresh();}});
    refresh();
})();
