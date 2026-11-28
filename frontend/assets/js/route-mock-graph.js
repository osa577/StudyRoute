/* Presentation-only mock graph. The assessed, authoritative algorithms are Java. */
(() => {
    'use strict';
    function analyze(topics, edges, completed, subjectId=null, includeCompleted=false) {
        const byId=new Map(topics.map(t=>[t.topicId,t]));
        const incoming=new Map(topics.map(t=>[t.topicId,[]]));
        const outgoing=new Map(topics.map(t=>[t.topicId,[]]));
        const degree=new Map(topics.map(t=>[t.topicId,0]));
        const seen=new Set();
        for(const [a,b] of edges){
            if(!byId.has(a)||!byId.has(b)||a===b||seen.has(`${a}:${b}`)) throw Error('Invalid prerequisite relationship.');
            seen.add(`${a}:${b}`); incoming.get(b).push(a); outgoing.get(a).push(b); degree.set(b,degree.get(b)+1);
        }
        const queue=topics.map(t=>t.topicId).filter(id=>degree.get(id)===0), order=[];
        const depth=new Map(topics.map(t=>[t.topicId,0]));
        for(let i=0;i<queue.length;i++){
            const a=queue[i]; order.push(a);
            for(const b of outgoing.get(a)){depth.set(b,Math.max(depth.get(b),depth.get(a)+1)); degree.set(b,degree.get(b)-1); if(degree.get(b)===0) queue.push(b);}
        }
        if(order.length!==topics.length) throw Error('Circular dependency: this relationship would create a cycle.');
        const done=new Set(completed), satisfied=new Map(), status=new Map();
        for(const id of order){const ready=incoming.get(id).every(a=>done.has(a)&&satisfied.get(a)); satisfied.set(id,ready); status.set(id,done.has(id)?(ready?'Completed':'Inconsistent'):ready?'Ready to study':'Blocked');}
        const scope=new Set(topics.filter(t=>subjectId===null||t.subjectId===subjectId).map(t=>t.topicId)), pending=[...scope];
        for(let i=0;i<pending.length;i++) for(const a of incoming.get(pending[i])) if(!scope.has(a)){scope.add(a);pending.push(a);}
        function missing(id){const visited=new Set([id]), q=[id], result=[]; for(let i=0;i<q.length;i++) for(const a of incoming.get(q[i])) if(!visited.has(a)){visited.add(a);q.push(a);if(!done.has(a)) result.push(a);} return result;}
        const scoped=order.filter(id=>scope.has(id));
        return {byId,incoming,outgoing,depth,status,scoped,route:scoped.filter(id=>includeCompleted||!done.has(id)),missing};
    }
    if(typeof module==='object'&&module.exports) module.exports={analyze}; else window.StudyRouteMockGraph=Object.freeze({analyze});
})();
