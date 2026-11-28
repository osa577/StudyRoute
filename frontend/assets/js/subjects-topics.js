/* Temporary in-memory fixtures. No calls to production APIs or storage. */
(() => {
    'use strict';
    const mock = window.StudyRouteMock;
    const {subjects, topics, edges, completed} = mock.state;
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
        $('add-topic').disabled=subjects.length===0;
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
            tr.append(name,node('td',subjects.find(s=>s.subjectId===t.subjectId).subjectName),node('td',t.estimatedMinutes+' min'));
            const td=node('td'), actions=node('div',undefined,'lr-actions'); actions.append(action('Edit',()=>openEdit('topic',t)),action('Delete',()=>openDelete('topic',t),true)); td.append(actions); tr.append(td); rows.append(tr);
        });
        $('topic-empty').hidden=filteredTopics.length>0;
    }
    function openEdit(kind, item=null) {
        editing={kind,item}; const isTopic=kind==='topic';
        $('edit-form').reset(); $('edit-title').textContent=`${item?'Edit':'Add'} ${kind}`; $('edit-error').textContent='';
        $('subject-field').hidden=$('duration-field').hidden=!isTopic;
        $('edit-subject').required=$('edit-duration').required=isTopic;
        $('edit-subject').disabled=!isTopic||!!item; $('edit-duration').disabled=!isTopic;
        options($('edit-subject')); if(isTopic) $('edit-subject').value=String(item?.subjectId||$('subject-filter').value||subjects[0]?.subjectId);
        $('edit-name').value=item?.[isTopic?'topicName':'subjectName']||''; $('edit-description').value=item?.description||'';
        $('edit-duration').value=isTopic?item?.estimatedMinutes||60:''; edit.showModal(); $('edit-name').focus();
    }
    $('edit-form').addEventListener('submit',e=>{
        e.preventDefault(); const {kind,item}=editing, isTopic=kind==='topic';
        const name=$('edit-name').value.trim(), description=$('edit-description').value.trim(), sid=Number($('edit-subject').value), duration=Number($('edit-duration').value);
        const fail=message=>{$('edit-error').textContent=message;};
        if(!name||name.length>150) return fail('Enter a name between 1 and 150 characters.');
        if(isTopic){
            if(!subjects.some(s=>s.subjectId===sid)||!Number.isInteger(duration)||duration<1||duration>2147483647) return fail('Select a subject and enter a valid positive whole-minute duration.');
            if(topics.some(t=>t!==item&&t.subjectId===sid&&normalize(t.topicName)===normalize(name))) return fail('A topic with this name already exists in this subject.');
            const values={subjectId:sid,topicName:name,description,estimatedMinutes:duration}; if(item) Object.assign(item,values); else topics.push({topicId:mock.state.nextTopic++,...values});
        } else {
            if(subjects.some(s=>s!==item&&normalize(s.subjectName)===normalize(name))) return fail('A subject with this name already exists.');
            const values={subjectName:name,description}; if(item) Object.assign(item,values); else subjects.push({subjectId:mock.state.nextSubject++,...values});
        }
        mock.save(); edit.close(); render(); notify(`${kind==='subject'?'Subject':'Topic'} ${item?'updated':'added'} in mock workspace.`);
    });
    $('cancel-edit').addEventListener('click',()=>edit.close());
    function openDelete(kind,item) {
        if(kind==='subject'&&topics.some(t=>t.subjectId===item.subjectId)){notify('Delete or resolve the subject’s topics before deleting this subject.');return;}
        deleting={kind,item}; $('delete-message').textContent=`Delete “${item.subjectName||item.topicName}” from this temporary workspace?${kind==='topic'?' Its prerequisite links and mock completion record will also be removed.':''}`; del.returnValue=''; del.showModal();
    }
    del.addEventListener('close',()=>{ if(del.returnValue==='confirm'&&deleting){ const {kind,item}=deleting, list=kind==='subject'?subjects:topics, index=list.indexOf(item); if(index>=0){list.splice(index,1); if(kind==='topic'){ for(let i=edges.length-1;i>=0;i--) if(edges[i].includes(item.topicId)) edges.splice(i,1); const ci=completed.indexOf(item.topicId); if(ci>=0) completed.splice(ci,1); } mock.save();render();notify(`${kind==='subject'?'Subject':'Topic'} deleted from mock workspace.`);} } deleting=null; });
    $('add-subject').addEventListener('click',()=>openEdit('subject')); $('add-topic').addEventListener('click',()=>openEdit('topic'));
    $('subject-search').addEventListener('input',render); $('topic-search').addEventListener('input',render); $('subject-filter').addEventListener('change',render);
    render();
})();
