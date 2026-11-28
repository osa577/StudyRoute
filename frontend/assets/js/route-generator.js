/* Interactive preview: no HTTP API calls, no real student data. */
(() => {
    'use strict';
    const mock=window.StudyRouteMock, state=mock.state, analyze=window.StudyRouteMockGraph.analyze;
    const $=id=>document.getElementById(id), notify=msg=>window.StudyRouteUI.notify(msg);
    const node=(tag,text,cls)=>{const n=document.createElement(tag);if(text!==undefined)n.textContent=text;if(cls)n.className=cls;return n;};
    const svg=(tag,attrs={},text)=>{const n=document.createElementNS('http://www.w3.org/2000/svg',tag);for(const [k,v] of Object.entries(attrs))n.setAttribute(k,v);if(text!==undefined)n.textContent=text;return n;};
    const button=(text,fn,cls='btn-outline')=>{const b=node('button',text,'btn '+cls);b.type='button';b.addEventListener('click',fn);return b;};
    const topic=id=>state.topics.find(t=>t.topicId===id), name=id=>topic(id)?.topicName??'Unknown topic', subject=id=>state.subjects.find(s=>s.subjectId===id)?.subjectName??'Unknown subject';
    const styles={'Completed':'success','Ready to study':'info','Blocked':'neutral','Inconsistent':'warning'};
    const classes={'Completed':'completed','Ready to study':'eligible','Blocked':'blocked','Inconsistent':'inconsistent'};
    const badge=status=>node('span',status,'badge badge-'+styles[status]);
    let selected=null, pendingAction=null;
    const viewport=$('graph-viewport'), graph=$('graph');
    let graphWidth=460, graphHeight=130, zoom=1, fitMode=true, drag=null;
    const minZoom=0.05, maxZoom=2;
    function applyZoom(value, preserveCenter=true) {
        const x=(viewport.scrollLeft+viewport.clientWidth/2)/zoom;
        const y=(viewport.scrollTop+viewport.clientHeight/2)/zoom;
        zoom=Math.max(minZoom,Math.min(maxZoom,value));
        graph.style.width=`${graphWidth*zoom}px`;
        graph.style.height=`${graphHeight*zoom}px`;
        $('zoom-level').textContent=`${Math.round(zoom*100)}%`;
        $('zoom-out').disabled=zoom<=minZoom+0.0001;
        $('zoom-in').disabled=zoom>=maxZoom-0.0001;
        if(preserveCenter){viewport.scrollLeft=x*zoom-viewport.clientWidth/2;viewport.scrollTop=y*zoom-viewport.clientHeight/2;}
        else {viewport.scrollLeft=0;viewport.scrollTop=0;}
    }
    // Fit the whole diagram, including tall graphs, into the fixed-height canvas.
    function fitWhole(){fitMode=true;applyZoom(Math.min(1,viewport.clientWidth/graphWidth,viewport.clientHeight/graphHeight),false);}
    $('zoom-in').addEventListener('click',()=>{fitMode=false;applyZoom(zoom*1.25);});
    $('zoom-out').addEventListener('click',()=>{fitMode=false;applyZoom(zoom/1.25);});
    $('zoom-fit').addEventListener('click',fitWhole);
    $('zoom-reset').addEventListener('click',()=>{fitMode=false;applyZoom(1,false);});
    viewport.addEventListener('pointerdown',e=>{
        if(e.pointerType!=='mouse'||e.button!==0||e.target.closest('.lr-node-interactive'))return;
        // Leave native scrollbar interaction alone.
        const rect=viewport.getBoundingClientRect();
        if(e.clientX>=rect.left+viewport.clientLeft+viewport.clientWidth||e.clientY>=rect.top+viewport.clientTop+viewport.clientHeight)return;
        drag={id:e.pointerId,x:e.clientX,y:e.clientY,left:viewport.scrollLeft,top:viewport.scrollTop};
        viewport.setPointerCapture(e.pointerId);viewport.classList.add('lr-panning');e.preventDefault();
    });
    viewport.addEventListener('pointermove',e=>{if(drag?.id!==e.pointerId)return;viewport.scrollLeft=drag.left-(e.clientX-drag.x);viewport.scrollTop=drag.top-(e.clientY-drag.y);});
    function endPan(e){if(drag?.id!==e.pointerId)return;drag=null;viewport.classList.remove('lr-panning');if(viewport.hasPointerCapture(e.pointerId))viewport.releasePointerCapture(e.pointerId);}
    for(const type of ['pointerup','pointercancel','lostpointercapture'])viewport.addEventListener(type,endPan);
    viewport.addEventListener('keydown',e=>{if(e.target!==viewport)return;const offsets={ArrowLeft:[-50,0],ArrowRight:[50,0],ArrowUp:[0,-50],ArrowDown:[0,50]};if(offsets[e.key]){e.preventDefault();viewport.scrollBy(...offsets[e.key]);}});
    if(window.ResizeObserver)new ResizeObserver(()=>{if(fitMode)fitWhole();}).observe(viewport);
    else window.addEventListener('resize',()=>{if(fitMode)fitWhole();});
    function confirm(message,action){pendingAction=action;$('confirm-message').textContent=message;$('confirm-dialog').returnValue='';$('confirm-dialog').showModal();}
    $('confirm-dialog').addEventListener('close',()=>{if($('confirm-dialog').returnValue==='confirm'&&pendingAction)pendingAction();pendingAction=null;});
    function inspect(result,id){
        selected=id;const area=$('node-details');area.replaceChildren();
        for(const g of graph.querySelectorAll('.lr-node-interactive')){const active=Number(g.dataset.topicId)===id;g.classList.toggle('lr-selected',active);g.setAttribute('aria-pressed',String(active));}
        if(!result.scoped.includes(id)){selected=null;area.textContent='Select a topic to inspect it.';return;}
        const t=topic(id);area.append(node('h3',t.topicName),node('p',`${subject(t.subjectId)} · ${t.estimatedMinutes} min · ${result.status.get(id)}`,'muted'),node('p','Direct prerequisites: '+(result.incoming.get(id).map(name).join(', ')||'None')),node('p','Missing prerequisites: '+(result.missing(id).map(name).join(', ')||'None')),node('p','Direct dependent topics: '+(state.edges.filter(([a])=>a===id).map(([,b])=>name(b)).join(', ')||'None')),node('p',t.description||'No description provided.','muted'));
    }
    function draw(result){
        const graph=$('graph');graph.replaceChildren();
        const layers=new Map(), coords=new Map();
        for(const id of result.scoped){const d=result.depth.get(id);if(!layers.has(d))layers.set(d,[]);layers.get(d).push(id);}
        const width=Math.max(460,...[...layers.values()].map(l=>l.length*236+28)), height=Math.max(130,...[...layers.keys()].map(d=>d*108+96));
        graphWidth=width;graphHeight=height;graph.setAttribute('viewBox',`0 0 ${width} ${height}`); graph.setAttribute('width',width);graph.setAttribute('height',height);if(fitMode)fitWhole();else applyZoom(zoom,false);
        const defs=svg('defs'), marker=svg('marker',{id:'arrow',viewBox:'0 0 10 10',refX:9,refY:5,markerWidth:7,markerHeight:7,orient:'auto'});marker.append(svg('path',{d:'M0 0L10 5L0 10z',fill:'var(--text-muted)'}));defs.append(marker);graph.append(defs);
        if(!result.scoped.length){graph.append(svg('text',{x:width/2,y:65,'text-anchor':'middle',class:'lr-node-title'},'No topics to display'));return;}
        for(const [d,ids] of layers) ids.forEach((id,i)=>coords.set(id,{x:(width-((ids.length-1)*236+208))/2+i*236,y:20+d*108}));
        const edges=svg('g',{class:'lr-edge','marker-end':'url(#arrow)'});
        for(const [a,b] of state.edges){if(!coords.has(a)||!coords.has(b))continue;const p=coords.get(a),q=coords.get(b),mid=p.y+62+Math.min(24,(q.y-p.y-62)/2);edges.append(svg('path',{d:`M${p.x+104} ${p.y+62} V${mid} H${q.x+104} V${q.y}`}));}graph.append(edges);
        for(const id of result.scoped){const p=coords.get(id),status=result.status.get(id),label=name(id),g=svg('g',{transform:`translate(${p.x} ${p.y})`,class:'lr-node-interactive',role:'button',tabindex:0,'data-topic-id':id,'aria-pressed':'false','aria-label':`${label}, ${status}`});g.append(svg('title',{},label),svg('rect',{width:208,height:62,rx:10,class:'lr-node lr-node-'+classes[status]}),svg('text',{x:104,y:25,'text-anchor':'middle',class:'lr-node-title'},label.length>24?label.slice(0,23)+'…':label),svg('text',{x:104,y:45,'text-anchor':'middle',class:'lr-node-status'},status));g.addEventListener('click',()=>inspect(result,id));g.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();inspect(result,id);}});graph.append(g);}
    }
    function render(){
        const scope=$('scope'), old=scope.value;scope.replaceChildren(new Option('All subjects',''));state.subjects.forEach(s=>scope.add(new Option(s.subjectName,String(s.subjectId))));if([...scope.options].some(o=>o.value===old))scope.value=old;
        $('open-edge').disabled=state.topics.length<2;
        const error=$('route-error');let r;try{r=analyze(state.topics,state.edges,state.completed,scope.value?Number(scope.value):null,$('include-completed').checked);error.hidden=true;}catch(e){error.textContent=e.message;error.hidden=false;$('graph-status').textContent='Invalid';$('graph-status').className='badge badge-danger';$('graph').replaceChildren();$('route-list').replaceChildren();$('node-details').textContent='Graph unavailable until the error is resolved.';return;}
        $('graph-status').textContent='Acyclic';$('graph-status').className='badge badge-success';
        const count=s=>r.scoped.filter(id=>r.status.get(id)===s).length, completed=count('Completed')+count('Inconsistent'), total=r.scoped.length, percent=total?Math.round(completed/total*100):0;
        $('total').textContent=total;$('completed').textContent=completed;$('eligible').textContent=count('Ready to study');$('blocked').textContent=count('Blocked');$('percent').textContent=percent+'%';$('progress').setAttribute('aria-valuenow',percent);$('progress').firstElementChild.style.width=percent+'%';
        $('remaining').textContent=`${total-completed} incomplete topics · ${r.scoped.filter(id=>!state.completed.includes(id)).reduce((sum,id)=>sum+topic(id).estimatedMinutes,0)} min remaining`;
        const inconsistent=r.scoped.filter(id=>r.status.get(id)==='Inconsistent');$('inconsistent').hidden=!inconsistent.length;$('inconsistent').textContent='Recorded completed topics have missing prerequisite chains: '+inconsistent.map(name).join(', ')+'. Review these records.';
        draw(r);inspect(r,selected);
        const list=$('route-list');list.replaceChildren(); if(!r.route.length)list.append(node('li',total?'No remaining topics in this scope.':'No topics yet.','empty-state'));
        r.route.forEach((id,i)=>{const t=topic(id),li=node('li'),copy=node('div',undefined,'lr-route-copy');copy.append(node('h3',t.topicName),node('p',`${subject(t.subjectId)} · ${t.estimatedMinutes} min`),badge(r.status.get(id)));li.append(node('span',i+1,'lr-step'),copy);list.append(li);});
        const er=$('edge-rows');er.replaceChildren();state.edges.forEach(([a,b],i)=>{const row=node('tr'),actions=node('td');actions.append(button('Remove',()=>confirm(`Remove prerequisite “${name(a)} → ${name(b)}”?`,()=>{state.edges.splice(i,1);mock.save();render();notify('Prerequisite removed from mock workspace.');}),'btn-danger'));row.append(node('td',name(a)),node('td',name(b)),actions);er.append(row);});$('edge-empty').hidden=state.edges.length>0;
        const tr=$('topic-rows');tr.replaceChildren();r.scoped.forEach(id=>{const t=topic(id),row=node('tr'),status=node('td'),action=node('td'),done=state.completed.includes(id);status.append(badge(r.status.get(id)));action.append(button(done?'Reopen':'Mark complete',()=>{if(done)state.completed.splice(state.completed.indexOf(id),1);else state.completed.push(id);mock.save();render();notify('Mock progress updated.');}));row.append(node('td',t.topicName),node('td',subject(t.subjectId)),status,node('td',r.missing(id).map(name).join(', ')||'None'),action);tr.append(row);});$('topic-empty').hidden=total>0;
    }
    $('open-edge').addEventListener('click',()=>{for(const id of ['required','dependent']){$(id).replaceChildren(new Option('Select topic',''));state.topics.forEach(t=>$(id).add(new Option(`${t.topicName} — ${subject(t.subjectId)}`,String(t.topicId))));}$('edge-error').textContent='';$('edge-dialog').showModal();});
    $('cancel-edge').addEventListener('click',()=>$('edge-dialog').close());
    $('edge-form').addEventListener('submit',e=>{e.preventDefault();const a=Number($('required').value),b=Number($('dependent').value),error=$('edge-error');if(a===b){error.textContent='A topic cannot be its own prerequisite.';return;}if(state.edges.some(([x,y])=>x===a&&y===b)){error.textContent='This prerequisite already exists.';return;}try{analyze(state.topics,[...state.edges,[a,b]],state.completed);}catch(err){error.textContent=err.message;return;}state.edges.push([a,b]);mock.save();$('edge-dialog').close();render();notify('Prerequisite added to mock workspace.');});
    $('scope').addEventListener('change',render);$('include-completed').addEventListener('change',render);$('generate').addEventListener('click',()=>{render();notify('Mock learning route recalculated.');});$('reset').addEventListener('click',()=>confirm('Reset both mock pages to the original fictional records?',()=>{mock.reset();selected=null;render();notify('Mock workspace reset.');}));render();
})();
