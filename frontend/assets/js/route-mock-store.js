/* Fictional preview only. Session storage is never used for actual student records. */
(() => {
    'use strict';
    const key = 'studyroute.routeMock.v1';
    const fixture = () => ({
        subjects: [{subjectId:101,subjectName:'Programming',description:'Java programming fundamentals'},{subjectId:102,subjectName:'PDSA',description:'Data structures and algorithms'}],
        topics: [
            {topicId:1001,subjectId:101,topicName:'Java Fundamentals',description:'Variables and basic syntax',estimatedMinutes:120},
            {topicId:1002,subjectId:101,topicName:'Conditionals',description:'Decision making',estimatedMinutes:45},
            {topicId:1003,subjectId:101,topicName:'Loops',description:'Iteration',estimatedMinutes:60},
            {topicId:1004,subjectId:101,topicName:'Arrays',description:'Indexed collections',estimatedMinutes:90},
            {topicId:1005,subjectId:102,topicName:'Data Structures',description:'Foundations',estimatedMinutes:120}
        ], edges:[[1001,1002],[1001,1003],[1002,1004],[1003,1004],[1004,1005]], completed:[1001,1002],nextSubject:103,nextTopic:1006
    });
    let storage = null;
    if (location.protocol === 'http:' || location.protocol === 'https:') {
        try { storage = window.sessionStorage; storage.setItem(key + '.probe','1'); storage.removeItem(key + '.probe'); } catch { storage = null; }
    }
    let state = fixture();
    if (storage) {
        try { const saved=JSON.parse(storage.getItem(key)); if(saved && Array.isArray(saved.subjects) && Array.isArray(saved.topics) && Array.isArray(saved.edges) && Array.isArray(saved.completed) && Number.isSafeInteger(saved.nextSubject) && Number.isSafeInteger(saved.nextTopic)) state=saved; } catch { /* reset malformed preview data */ }
    }
    function save() { if(storage) { try { storage.setItem(key, JSON.stringify(state)); } catch { storage=null; } } updateNotice(); }
    function updateNotice(){ const n=document.getElementById('mock-storage-notice'); if(n) n.textContent=storage?'Fictional data shared between these two pages in this browser tab. No live database connection. Closing the tab normally clears the preview.':'Fictional data only. Changes reset on navigation or refresh. Use the local HTTP preview for shared data.'; }
    function reset(){ Object.assign(state,fixture()); save(); }
    window.StudyRouteMock=Object.freeze({state,save,reset});
    updateNotice();
})();
