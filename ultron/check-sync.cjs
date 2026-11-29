const vm=require('node:vm'),fs=require('node:fs'),assert=require('node:assert/strict');
const db=new Map(),saves=new Map();let serial=0,tick;
const bridge={postMessage(msg){
  const update=JSON.parse(msg);
  for(const id of update.remove)db.delete(id);
  for(const row of update.put)db.set(row.id,row);
  bridge.onmessage({data:JSON.stringify([...db.values()])});
}};
const ctx={saved:{task:[{text:'revise IoT',done:false}]},persist(){},draw(){},location:{origin:'https://vedyya-ultron.robustdecor17.chatgpt.site'},document:{hidden:false},crypto:{randomUUID:()=>String(++serial)},UltronTasks:bridge,localStorage:{getItem:k=>saves.get(k),setItem:(k,v)=>saves.set(k,v)},setInterval:fn=>{tick=fn},addEventListener(){}};
ctx.window=ctx;vm.runInNewContext(fs.readFileSync('app/src/main/assets/sync.js','utf8'),ctx);
assert.equal(db.size,1);db.set('voice',{id:'voice',text:'buy milk',done:false});tick();
assert.equal(ctx.saved.task.length,2);ctx.saved.task[0].done=true;ctx.persist();
assert.equal(db.get('1').done,true);ctx.saved.task.splice(1,1);ctx.persist();assert.equal(db.has('voice'),false);
console.log('Task migration, voice additions, completion and deletion passed');
