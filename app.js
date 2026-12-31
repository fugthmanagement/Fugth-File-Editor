import {extractSuggestions} from './tools/resume.mjs';
const $=id=>document.getElementById(id);
const schema=await fetch('./schema.json').then(r=>r.json()), engine=(0,eval)(await fetch('./engine.js').then(r=>r.text())), jobs=await fetch('./jobs.json').then(r=>r.json());
let profile={},mappings={},memory={},ignored={},autoTrust=false,autoOn=false,autoToken='',autoEpoch=0,attempted=new Set(),pass='',unlocked=false;const KEY='fugth-apply-encrypted-v1';
const msg=t=>$('status').textContent=t;
const element=(tag,text,parent)=>{let n=document.createElement(tag);if(text!==undefined)n.textContent=text;if(parent)parent.append(n);return n;};
const bytes=s=>new TextEncoder().encode(s),encode=b=>Array.from(new Uint8Array(b)),decode=b=>new Uint8Array(b);
async function keyFor(p,salt){let base=await crypto.subtle.importKey('raw',bytes(p),'PBKDF2',false,['deriveKey']);return crypto.subtle.deriveKey({name:'PBKDF2',salt,iterations:300000,hash:'SHA-256'},base,{name:'AES-GCM',length:256},false,['encrypt','decrypt']);}
function renderProfile(){
 $('schema').replaceChildren();for(const section of [...new Set(schema.filter(f=>f.mode!=='sensitive').map(f=>f.section))]){
 let d=element('details',undefined,$('schema'));element('summary',section,d);
 for(const f of schema.filter(f=>f.section===section&&f.mode!=='sensitive')){let l=element('label',f.title,d),inp=element(f.key==='resumeText'||f.key==='skills'||f.key==='duties'||f.key==='coverLetter'?'textarea':'input',undefined,l);inp.dataset.key=f.key;inp.autocomplete='off';inp.value=profile[f.key]||'';inp.addEventListener('input',()=>{profile[f.key]=inp.value;});}
 }}
function vaultUI(){ $('vaultControls').hidden=!unlocked;$('passphrase').value='';if(unlocked)renderProfile();else{$('schema').replaceChildren();$('suggestions').replaceChildren();$('plan').replaceChildren();} }
$('unlock').onclick=async()=>{try{
 let entered=$('passphrase').value;if(entered.length<10)throw Error('Use at least 10 characters.');
 if(!crypto.subtle)throw Error('HTTPS is required for encrypted storage.');
 let raw=localStorage.getItem(KEY);
 if(raw){let rec=JSON.parse(raw),key=await keyFor(entered,decode(rec.salt)),plain=await crypto.subtle.decrypt({name:'AES-GCM',iv:decode(rec.iv)},key,decode(rec.cipher)),data=JSON.parse(new TextDecoder().decode(plain));profile=data.profile||{};mappings=data.mappings||{};memory=data.memory||{};ignored=data.ignored||{};autoTrust=!!data.autoTrust;}else{profile={};mappings={};memory={};ignored={};autoTrust=false;}
 pass=entered;unlocked=true;vaultUI();msg('Vault unlocked. Changes are not persisted until Encrypt and save.');if(autoTrust)startAutoPractice();
 }catch(e){msg(e.message==='Use at least 10 characters.'?e.message:'Could not unlock. Check passphrase or HTTPS.');}};
async function saveVault(quiet=false){if(!unlocked)return;try{let salt=crypto.getRandomValues(new Uint8Array(16)),iv=crypto.getRandomValues(new Uint8Array(12)),key=await keyFor(pass,salt),safe=Object.fromEntries(schema.filter(f=>f.mode!=='sensitive').map(f=>[f.key,profile[f.key]||''])),cipher=await crypto.subtle.encrypt({name:'AES-GCM',iv},key,bytes(JSON.stringify({profile:safe,mappings,memory,ignored,autoTrust})));localStorage.setItem(KEY,JSON.stringify({salt:encode(salt),iv:encode(iv),cipher:encode(cipher)}));if(!quiet)msg('Encrypted profile saved on this browser.');}catch{msg('Could not save encrypted profile.');}}
$('save').onclick=()=>saveVault();
$('lock').onclick=()=>{stopAutoPractice();pass='';profile={};mappings={};memory={};ignored={};autoTrust=false;unlocked=false;$('demo').reset();vaultUI();msg('Vault locked.');};
$('clear').onclick=()=>{if(confirm('Permanently erase the local encrypted vault?')){localStorage.removeItem(KEY);$('lock').click();msg('Vault erased.');}};
document.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{document.querySelectorAll('[data-tab]').forEach(n=>n.classList.toggle('active',n===b));document.querySelectorAll('.panel').forEach(n=>n.hidden=n.id!==b.dataset.tab);});
$('go').onclick=()=>{try{const url=new URL($('url').value);if(url.protocol!=='https:'||url.username||url.password)throw Error();window.open(url.href,'_blank','noopener,noreferrer');}catch{msg('Paste a valid HTTPS job URL.');}};
for(const j of jobs){const a=element('a',undefined,$('jobList'));a.className='job';a.href=j.url;a.target='_blank';a.rel='noopener noreferrer';element('strong',j.title,a);element('small',j.employer,a);element('small',j.note+(j.deadline?(Date.parse(j.deadline)<Date.now()?' · Deadline passed':' · Deadline pending'):''),a);}
const allowed=f=>f.mode!=='sensitive';for(const f of schema.filter(allowed)){let o=element('option',f.title,$('learnKey'));o.value=f.key;}
$('stats').textContent=schema.length+' profile fields · '+new Set(schema.flatMap(f=>f.aliases)).size+' normalized question and label variants.';
$('remember').onclick=()=>{if(!unlocked){msg('Unlock profile before learning.');return;}let t=engine.normalize($('learnLabel').value);if(!t||t.length>250){msg('Enter an exact visible label.');return;}mappings[t]=$('learnKey').value;msg('Mapping remembered in this session. Save encrypted vault to persist.');};
$('forget').onclick=()=>{if(unlocked){mappings={};msg('Mappings removed; save to persist.');}};
$('resume').onchange=async()=>{if(!unlocked)return;const file=$('resume').files[0];if(!file||file.size>2e6||!/\.(txt|md)$/i.test(file.name)){msg('Choose a text resume up to 2 MB.');return;}let found=extractSuggestions(await file.text());$('suggestions').replaceChildren();for(let [k,v] of Object.entries(found)){if(!allowed(schema.find(f=>f.key===k)))continue;let l=element('label',undefined,$('suggestions')),cb=element('input',undefined,l);cb.type='checkbox';l.append(document.createTextNode(schema.find(f=>f.key===k).title));let inp=element('textarea',undefined,l);inp.value=v;cb.addEventListener('change',()=>{if(cb.checked){profile[k]=inp.value;renderProfile();}});inp.addEventListener('input',()=>{if(cb.checked)profile[k]=inp.value;});}msg('Review and check suggestions to import; save separately.');};
$('scan').onclick=()=>{stopAutoPractice();if(!unlocked){msg('Unlock the local profile first.');return;}let scan=engine.scan(schema,mappings,location.origin,location.href);if(scan.error){msg('Open the HTTPS workspace or localhost.');return;}let matched=scan.fields.filter(f=>f.mode!=='sensitive'&&f.key&&profile[f.key]&&f.index!==undefined&&document.querySelectorAll('input,textarea,select')[f.index]?.closest('#demo'));$('plan').replaceChildren();const checked=[];for(const f of matched){let l=element('label',undefined,$('plan')),c=element('input',undefined,l);c.type='checkbox';c.checked=f.mode==='safe';l.append(document.createTextNode(f.label+' → '+schema.find(x=>x.key===f.key).title+(f.mode==='review'?' (review)':'')));checked.push({c,f});}element('p',matched.length+' candidate fields. All others remain manual.',$('plan'));let fill=element('button','Fill selected',$('plan'));fill.onclick=async()=>{fill.disabled=true;let count=0;for(let {c,f} of checked){if(!c.checked||!unlocked)continue;let r=engine.applyOne(schema,mappings,location.href,f,profile[f.key],f.mode);if(r.ok)count++;await new Promise(ok=>setTimeout(ok,250));}msg('Filled '+count+' fields. Review manually; no submission.');fill.disabled=false;};};
$('demo').addEventListener('submit',e=>e.preventDefault());$('resetDemo').onclick=()=>{stopAutoPractice();$('demo').reset();$('plan').replaceChildren();msg('Practice reset.');};
function stopAutoPractice(){autoOn=false;autoEpoch++;if(autoToken){globalThis[autoToken]?.dispose();autoToken='';}$('autoToggle').textContent=autoTrust?'Resume auto practice':'Enable auto practice';}
function renderAutoMemory(){
 $('autoEntries').replaceChildren();for(const [label,e] of Object.entries(memory)){let row=element('div',undefined,$('autoEntries'));element('p',label+' → '+e.value,row);const del=element('button','Remove and ignore',row);del.onclick=()=>{stopAutoPractice();delete memory[label];ignored[label]=true;saveVault(true);renderAutoMemory();msg('Removed. This label will not automatically refill.');};}
 for(const label of Object.keys(ignored)){let row=element('div',undefined,$('autoEntries'));element('p','Ignored: '+label,row);let allow=element('button','Allow again',row);allow.onclick=()=>{delete ignored[label];saveVault(true);renderAutoMemory();};}
 const clear=element('button','Clear memory and revoke trust',$('autoEntries'));clear.onclick=()=>{if(confirm('Forget automatic practice answers and revoke permission?')){stopAutoPractice();memory={};ignored={};autoTrust=false;saveVault(true);renderAutoMemory();$('autoToggle').textContent='Enable auto practice';msg('Practice auto memory cleared.');}};
}
function practiceValue(f){const label=f.memoryLabel;if(ignored[label])return '';const e=memory[label];const value=e?.key===f.key?e.value:f.mode==='safe'?profile[f.key]:'';return engine.safeMemoryValue(value,f.key)?value:'';}
async function practiceFill(epoch){
 if(epoch!==autoEpoch||!autoOn||!unlocked||$('browser').hidden)return;
 let scan=engine.autoScan(schema,mappings,location.href,true);if(!scan.fields)return;
 let count=0;
 for(const f of scan.fields){if(epoch!==autoEpoch||!autoOn)break;const el=document.querySelectorAll('input,textarea,select')[f.index];if(!el?.closest('#demo'))continue;const id=[f.memoryLabel,f.index,f.option].join('|'),value=practiceValue(f);if(!value||attempted.has(id))continue;attempted.add(id);if(engine.autoApply(schema,mappings,location.href,f,value,true).ok)count++;await new Promise(ok=>setTimeout(ok,200));}
 if(count)msg('Auto filled '+count+' practice fields. Review manually.');
}
async function startAutoPractice(){
 if(!unlocked||!autoTrust||autoOn)return;autoOn=true;attempted=new Set();let epoch=++autoEpoch;autoToken='fugth_'+crypto.randomUUID().replaceAll('-','');
 const ready=engine.installWatcher(schema,mappings,location.href,autoToken,true);if(!ready.ok){stopAutoPractice();return;}
 $('autoToggle').textContent='Auto practice on';msg('Automatic practice memory enabled.');
 const work=async()=>{if(epoch!==autoEpoch||!autoOn||!unlocked)return;let drained=globalThis[autoToken]?.drain();if(!drained?.ok){stopAutoPractice();return;}let changed=0;for(const e of drained.entries){if(ignored[e.label]||!engine.safeMemoryValue(e.value,e.key))continue;if(memory[e.label]?.value!==e.value){memory[e.label]=e;changed++;}}if(changed){await saveVault(true);msg('Remembered '+changed+' practice answer(s).');renderAutoMemory();}await practiceFill(epoch);if(epoch===autoEpoch&&autoOn)setTimeout(work,650);};work();
}
$('autoToggle').onclick=async()=>{if(!unlocked){msg('Unlock profile before enabling auto memory.');return;}if(!autoTrust){if(!confirm('Enable automatic learning and filling on this local practice form? Use invented data only.'))return;autoTrust=true;await saveVault(true);}startAutoPractice();};
$('autoStop').onclick=()=>{stopAutoPractice();msg('Auto practice stopped.');};
$('autoMemory').onclick=()=>{stopAutoPractice();if(unlocked)renderAutoMemory();else msg('Unlock profile to review memory.');};
if('serviceWorker' in navigator)navigator.serviceWorker.register('./sw.js').catch(()=>{});
