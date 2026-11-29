(()=>{
  if(location.origin!=='https://vedyya-ultron.robustdecor17.chatgpt.site'||typeof saved==='undefined'||!Array.isArray(saved.task)||!window.UltronTasks||window.ultronAutoSync)return;
  window.ultronAutoSync=true;
  function rows(){
    for(const r of saved.task)if(!r.id)r.id=crypto.randomUUID?crypto.randomUUID():Date.now().toString(36)+Math.random().toString(36);
    return saved.task.map(r=>({id:r.id,text:r.text,done:!!r.done}));
  }
  const original=persist;
  let previous=JSON.parse(localStorage.getItem('ultron.sync.base')||'[]'),sent=null,timer;
  function delta(before,after){
    const old=new Map(before.map(r=>[r.id,JSON.stringify(r)]));
    const ids=new Set(after.map(r=>r.id));
    return {put:after.filter(r=>old.get(r.id)!==JSON.stringify(r)),remove:before.filter(r=>!ids.has(r.id)).map(r=>r.id)};
  }
  function send(){if(sent)return;sent=rows();original();UltronTasks.postMessage(JSON.stringify(delta(previous,sent)));}
  persist=function(){original();if(!sent)send();};
  UltronTasks.onmessage=e=>{
    const canonical=JSON.parse(e.data),local=rows(),pending=delta(sent||[],local);
    const merged=new Map(canonical.map(r=>[r.id,r]));
    for(const id of pending.remove)merged.delete(id);for(const r of pending.put)merged.set(r.id,r);
    saved.task=Array.from(merged.values());previous=canonical.map(r=>({...r}));sent=null;
    localStorage.setItem('ultron.sync.base',JSON.stringify(canonical));original();draw('task');
    if(pending.put.length||pending.remove.length)send();
  };
  send();timer=setInterval(()=>{if(!document.hidden)send();},2000);
  window.addEventListener('pagehide',()=>clearInterval(timer),{once:true});
})();