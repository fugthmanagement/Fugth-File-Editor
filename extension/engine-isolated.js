globalThis.FUGTH_ENGINE = /* Runs in an isolated closure. Page data is metadata only, not a command channel. */
(function(){
'use strict';
const normalize=s=>String(s??'').replace(/([a-z])([A-Z])/g,'$1 $2').normalize('NFKD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[^a-z0-9]+/g,' ').trim();
const autocomplete={'given-name':'firstName','additional-name':'middleName','family-name':'lastName','name':'fullName','honorific-suffix':'suffix','email':'email','tel':'phone','tel-national':'phone','street-address':'street','address-line1':'street','address-line2':'street2','address-level2':'city','address-level1':'state','postal-code':'zip','country-name':'country','bday':'dob'};
const reject=/\b(password|passcode|captcha|recaptcha|hcaptcha|credit card|debit card|bank account|routing number|payment|pin|security question|signature|sign electronically|certify|certification statement|agree|consent|acknowledge|attest|criminal|conviction|arrest|felony|misdemeanor|race|ethnicity|gender|sex|veteran|disability|selective service|public records exemption|relatives|fired|terminated|citizenship|national origin|marital status|citizen|medical|health|religion|drug test|background check|sponsorship|authorized to work|tax id|taxpayer|identification number|identity number|social security last|last four|last 4|public records|exempt from public records|plaintiff|defendant|witness|pending case|case information|charges|pled guilty|guilt withheld|related to|discharged|discharge|confirm understanding|certification of truth|type your name below)\b/;
// Only stable identity/contact or explicitly recognized benign work answers are automatic.
const autoKeys=new Set(['firstName','middleName','lastName','preferredName','fullName','suffix','email','phone','street','street2','city','state','zip','country','county','linkedin','website','education','school','degree','major','skills','languages','certifications','weekends','overtime','evenings','nights','workType','hours','typingSpeed','adminYears','officeLevel','zoomLevel','clericalYears','customerServiceYears','wordLevel','excelLevel','outlookLevel','supervisoryYears','collegeCredits','degreeStatus','bilingual']);
const forbiddenAuto=/\b(login|log in|signin|sign in|signup|sign up|register|authentication|credential|username|user name|user id|account|reset|verification|verify|otp|one time|secret|token|security|reference|emergency|dependent|spouse|guardian|birth|dob|ssn|social security|consent|authorize|permission|signature|attest|certify|applicant statement|eeo|equal employment|self identification|affirmative action|voluntary disclosure|background check|employment eligibility|criminal history)\b/;
const allowedType=new Set(['text','email','tel','url','number','date','textarea','select-one','radio']);
function visible(el){
 if(!el?.isConnected||el.disabled||el.readOnly||el.closest('[hidden],[inert],[aria-hidden="true"],[aria-disabled="true"]'))return false;
 let q=el;while(q&&q.nodeType===1){const style=getComputedStyle(q);if(style.display==='none'||style.visibility==='hidden'||style.visibility==='collapse'||Number(style.opacity)===0)return false;q=q.parentElement;}
 const r=el.getBoundingClientRect();return r.width>=4&&r.height>=4;
}
function clean(s){return String(s??'').replace(/\s+/g,' ').trim().slice(0,250)}
function labelText(el){if(!el)return '';const copy=el.cloneNode(true);for(const control of copy.querySelectorAll?.('input,select,textarea,button,option,[aria-hidden=true]')||[])control.remove();return clean(copy.textContent);}
function labelOf(el){
 const label=[...el.labels||[]].map(labelText).filter(Boolean).join(' ');
 const labelled=clean((el.getAttribute('aria-labelledby')||'').split(/\s+/).map(id=>labelText(document.getElementById(id))).join(' '));
 const wrapper=el.closest('fieldset,[role=radiogroup],[role=group]');
 const group=clean(wrapper?.querySelector('legend')?.textContent||wrapper?.getAttribute('aria-label')||(wrapper?.getAttribute('aria-labelledby')||'').split(/\s+/).map(id=>labelText(document.getElementById(id))).join(' '));
 const own=label||labelled||el.getAttribute('aria-label')||'';
 if(el.type==='checkbox'&&group)return {label:clean(group+' — '+own),explicit:clean(group+' — '+own),option:clean(own||el.value)};
 return {label:clean(el.type==='radio'&&group?group:own||el.placeholder||el.name||el.id),explicit:clean(el.type==='radio'&&group?group:own||''),option:clean(el.type==='radio'?own||el.value:'')};
}
function classify(meta,schema,learn={}){
 const sections=new Map(schema.map(f=>[f.key,f]));
 const title=normalize(meta.label), name=normalize(meta.name), id=normalize(meta.id);
 const combined=[title,name,id,normalize(meta.autocomplete)].join(' ');
 if(!allowedType.has(meta.type)||!meta.visible||reject.test(combined)||/\b(?:cc|one time code|new password|current password)\b/.test(normalize(meta.autocomplete))||meta.type==='radio'&&!meta.explicit)return {key:null,reason:'manual / protected'};
 if(meta.existing)return {key:null,reason:'already filled'};
 let key=null,match='';
 const dangerous=/\b(?:ssn|social security|date of birth|birth date|birthdate|dob)\b/.test(combined);
 const ac=String(meta.autocomplete||'').trim().split(/\s+/).pop();
 if(autocomplete[ac]&&sections.has(autocomplete[ac])){key=autocomplete[ac];match='autocomplete';}
 const by=(label)=>schema.filter(f=>f.aliases.includes(label));
 if(!key){for(const v of [normalize(meta.explicit),title,name,id]){if(!v)continue;const hits=by(v);if(hits.length===1){key=hits[0].key;match='exact synonym';break;}if(hits.length>1)return {key:null,reason:'ambiguous label'};}}
 const learned=learn[title];
 if(learned&&!dangerous&&sections.get(learned)?.mode!=='sensitive'&&meta.explicit&&normalize(meta.explicit)===title){key=learned;match='learned exact label'}
 if(!key||!sections.has(key))return {key:null,reason:'unknown label'};
 const f=sections.get(key);
 if(dangerous&&f.mode!=='sensitive')return {key:null,reason:'conflicting sensitive label'};
 if(f.mode==='sensitive'&&(!meta.explicit||!by(normalize(meta.explicit)).some(x=>x.key===key)||meta.formOrigin&&meta.formOrigin!==meta.origin))return {key:null,reason:'sensitive field needs explicit label and same-origin form'};
 if(f.mode==='sensitive'&&!['text','tel','date','number'].includes(meta.type))return {key:null,reason:'unexpected sensitive field type'};
 if(meta.type==='email'&&key!=='email')return {key:null,reason:'type mismatch'};
 if(meta.type==='url'&&!['website','linkedin'].includes(key))return {key:null,reason:'type mismatch'};
 return {key,mode:f.mode,reason:match,canonical:key,tags:Array.isArray(f.tags)?f.tags.slice(0,8):[f.section]};
}
function placeholderOption(o){return !o||!o.value||/^(?:no answer|select|select one|select an option|please select|please choose|choose|choose one|choose an option)$/.test(normalize(o.textContent));}
function meta(el,index){
 const labels=labelOf(el),group=el.closest('fieldset,[role=group],section,[data-section]');
 const context=group?clean(group.getAttribute('aria-label')||group.querySelector('legend,h2,h3,h4')?.textContent||''):'';const options=el.tagName==='SELECT'?[...el.options].filter(o=>!o.disabled).map(o=>({label:clean(o.textContent),value:clean(o.value)})).slice(0,250):[];
 let formOrigin='';try{if(el.form)formOrigin=new URL(el.form.action||location.href,location.href).origin;else if(el.closest('[role=form]'))formOrigin=location.origin}catch{}
 return {index,type:el.tagName==='TEXTAREA'?'textarea':el.tagName==='SELECT'?el.type:el.type, ...labels,context,name:clean(el.name),id:clean(el.id),autocomplete:clean(el.getAttribute('autocomplete')),visible:visible(el),existing:['radio','checkbox'].includes(el.type)?!!el.checked:el.tagName==='SELECT'?!placeholderOption(el.options[el.selectedIndex]):!!String(el.value??'').trim(),options,origin:location.origin,formOrigin};
}
const nodes=()=>[...document.querySelectorAll('input,textarea,select')].slice(0,500);
function scan(schema,learn={},expectedOrigin=location.origin,expectedUrl=location.href){
 if(window.top!==window||location.origin!==expectedOrigin||location.href!==expectedUrl||(!location.href.startsWith('https://')&&location.hostname!=='localhost'&&location.hostname!=='127.0.0.1'))return {error:'Origin changed'};
 const els=nodes();return {url:location.href,origin:location.origin,fields:els.map(meta).filter(m=>m.visible).map(m=>({...m,...classify(m,schema,learn)}))};
}
function applicationPage(expectedUrl,practice=false){
 if(window.top!==window||location.href!==expectedUrl)return false;
 const u=new URL(location.href),local=practice&&(u.hostname==='appassets.androidplatform.net'||u.hostname==='localhost'||u.hostname==='127.0.0.1'||u.pathname.endsWith('/Fugth-File-Editor/')||u.pathname.endsWith('/Fugth-File-Editor/index.html'));
 if(u.protocol!=='https:'&&!local)return false;
 if(!local&&(/(?:^|[\/_-])(?:login|sign-?in|sign-?up|register|password|reset|account|auth|oauth|verify)(?:[\/_-]|$)/i.test(u.pathname)||/(?:[?&](?:action|mode|view|page|step)=)(?:login|signin|signup|register|password|reset|account|auth|verify)(?:&|$)/i.test(u.search)))return false;
 if(!local&&[...document.querySelectorAll('input[type=password],input[autocomplete="current-password"],input[autocomplete="new-password"]')].some(visible))return false;
 if(!local&&[...document.querySelectorAll('h1,h2,form button[type=submit],form input[type=submit]')].some(e=>visible(e)&&/^(sign in|log in|login|create account|reset password|forgot password|verify identity)$/.test(normalize(e.textContent||e.value))))return false;
 return true;
}
// Capture ordinary job questions only. Unknown labels are exact, context-bound
// memories, never inferred profile fields. Job-specific essays are saved for review.
const jobQuestion=/\b(job|work|working|employment|employer|experience|experienced|skill|skills|qualification|qualifications|education|degree|school|college|training|certificate|certifications|certification|software|computer|office|availability|available|schedule|shift|shifts|weekend|weekends|hours|typing|language|languages|proficient|proficiency|role|position|career|interview|salary|wage|pay|relocate|relocation|travel|supervisor|supervisory|leadership|industry|duties|responsibilities|achievement|achievements|occupation|professional|tools|programs|systems|transportation|commute|availability|referral source|hear about|hear of|find out about|learn about|heard about|computer programs|communication|software applications)\b/;
const contextual=/\b(this job|this role|this position|this employer|our company|our organization|our team|why|salary|wage|pay expectation|salary expectation|desired pay|relocat|relocate|relocation|start date|available to start|previous employer|prior employer|current employer|reference|supervisor name|reason for leaving|employment history)\b/;
const extraProtected=/\b(passphrase|password|pin code|secret|access code|recovery code|security code|authentication|captcha|verification|verify|otp|account|routing|iban|swift|card number|credit card|debit card|bank|payment|tax|ssn|social insurance|passport|driver s license|drivers license|driver license|license number|identity|identification|birth|dob|age|medical|disability|health|gender|sex|race|ethnicity|religion|citizen|citizenship|nationality|immigration|visa|sponsor|sponsorship|criminal|conviction|arrest|felony|misdemeanor|legal attestation|consent|agree|certify|attest|signature|authorization|authorize|background|drug|veteran|military service|selective service|marital|family|relative|relatives|dependent|reference|emergency|protected|eeo|equal opportunity|self identification|accommodation|conflict of interest|terminated|termination|fired|disciplinary|debarred)\b/;
const automaticTypes=new Set(['text','email','tel','url','number','select-one','radio','textarea','checkbox']);
function customLabel(m){const label=normalize(m.explicit),context=normalize(m.context);return 'question '+label+(context&&context!==label?' context '+context:'');}
function autoDescriptor(m,schema,learn={}){
 if(!m.visible||!m.explicit||!m.formOrigin||m.formOrigin!==m.origin||!automaticTypes.has(m.type))return null;
 const label=normalize(m.explicit),all=[label,m.name,m.id,m.autocomplete,m.context].map(normalize).join(' ');
 if(m.type==='radio'&&(!m.option||normalize(m.option)===label))return null;
 if(!label||forbiddenAuto.test(all)||reject.test(all)||extraProtected.test(all))return null;
 const c=classify({...m,existing:false},schema,learn);
 const def=schema.find(f=>f.key===c.key);
 if(def&&autoKeys.has(c.key)&&c.mode!=='sensitive'&&(def.aliases.includes(label)||learn[label]===c.key)){
  // Prevent one generic field from being reused in a named history section.
  if(/\b(previous|prior|current|former|employer|employment history|work history|education history|reference)\b/.test(normalize(m.context))&&['firstName','lastName','fullName','email','phone','street','city','state','zip','country','school','degree','major'].includes(c.key))return null;
  return {...c,memoryLabel:label,question:m.explicit};
 }
 if(c.mode==='sensitive'||!jobQuestion.test(label)||label.length<5||label.length>220||['email','tel','url'].includes(m.type))return null;
 // Exact ordinary custom questions; contextual prose is retained, but never sent automatically.
 if(customLabel(m).length>480)return null;
 const review=contextual.test(label)||contextual.test(normalize(m.context));
 return {key:'customQuestion',mode:review?'review':'safe',reason:'learned exact question',canonical:'customQuestion',tags:['application','custom-question',review?'review-only':'exact-match'],memoryLabel:customLabel(m),question:m.explicit};
}
function autoEligible(m,schema,learn={}){return !!autoDescriptor(m,schema,learn);}
function safeMemoryValue(value,key){
 const v=String(value??'').trim(),custom=key==='customQuestion';
 if((!autoKeys.has(key)&&!custom)||!v||v.length>(custom?1500:300)||/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/.test(v)||(!custom&&/[\r\n]/.test(v))||/\b\d{3}[- ]\d{2}[- ]\d{4}\b/.test(v)||/\b\d{9}\b/.test(v)||/\b\d{4}-\d{2}-\d{2}\b/.test(v)||/\b(?:password|passphrase|secret key|api key|bearer|social security|ssn)\s*[:=]/i.test(v))return false;
 if(/\b(?:\d[ -]?){13,19}\b/.test(v))return false;
 if(custom&&(/\b[^\s@]+@[^\s@]+\.[^\s@]+\b/.test(v)||/\b(?:\+?\d[ ().-]?){10,15}\b/.test(v)))return false;
 if(key==='email'&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v))return false;
 if(key==='phone'&&!/^[+()\d .-]{7,25}$/.test(v))return false;
 if((key==='linkedin'||key==='website')&&!/^https?:\/\//i.test(v))return false;
 return true;
}
function uniqueQuestion(el,c,schema,learn){
 const group=el.type==='radio';
 const matches=nodes().filter(x=>x!==el&&visible(x)).filter(x=>{const m=meta(x,-1);if(c.key==='customQuestion'?customLabel(m)!==c.memoryLabel:normalize(m.explicit)!==c.memoryLabel)return false;const d=autoDescriptor(m,schema,learn);return d&&d.memoryLabel===c.memoryLabel;});
 return matches.every(x=>group&&x.type==='radio'&&x.name===el.name&&x.form===el.form);
}
function memoryEntry(el,schema,learn,cleared=false){
 const all=nodes(),index=all.indexOf(el);if(index<0)return null;const m=meta(el,index),c=autoDescriptor(m,schema,learn);if(!c||!uniqueQuestion(el,c,schema,learn))return null;
 let value=el.type==='radio'?(el.checked?m.option:''):el.type==='checkbox'?(el.checked?'Yes':'No'):el.tagName==='SELECT'?(placeholderOption(el.options[el.selectedIndex])?'':el.options[el.selectedIndex].textContent.trim()):el.value;
 value=String(value??'').trim();
 if((!value&&!cleared)||value&&!safeMemoryValue(value,c.key))return null;
 return {label:c.memoryLabel,key:c.key,value,cleared:!value,mode:c.mode,type:m.type,origin:m.origin,index,question:m.explicit,context:m.context,fieldFingerprint:fingerprint(m),tags:c.tags||[]};
}
function installWatcher(schema,learn,expectedUrl,token,practice=false){
 if(!applicationPage(expectedUrl,practice)||!/^[a-zA-Z0-9_]{12,100}$/.test(token)||globalThis[token])return {ok:false};
 const pending=new Map(),edited=new WeakSet();
 const record=e=>{
  if(e.isTrusted!==true||!applicationPage(expectedUrl,practice))return;
  const el=e.target;if(!el||!el.matches?.('input,select,textarea'))return;
  if(practice&&document.getElementById('demo')&&!el.closest('#demo'))return;
  if(e.type==='blur'){if(!edited.has(el))return;}else if(['radio','checkbox'].includes(el.type)||el.tagName==='SELECT'){if(e.type!=='change')return;}else if(e.type!=='input'&&e.type!=='change')return;
  edited.add(el);const entry=memoryEntry(el,schema,learn,true);if(!entry)return;
  const index=entry.label+'|'+entry.key;
  if(pending.size>=200&&!pending.has(index))pending.delete(pending.keys().next().value);
  pending.set(index,{entry,ready:e.type==='input'?Date.now()+250:0});
 };
 const events=['input','change','blur'];
 const dispose=()=>{for(const t of events)document.removeEventListener(t,record,true);pending.clear();try{delete globalThis[token]}catch{}};
 for(const t of events)document.addEventListener(t,record,true);
 const api=Object.freeze({drain:(flush=false)=>{if(!applicationPage(expectedUrl,practice)){dispose();return {ok:false,entries:[]}}const entries=[];for(const [k,v] of pending){if(flush||v.ready<=Date.now()){entries.push(v.entry);pending.delete(k);}}return {ok:true,entries};},dispose});
 Object.defineProperty(globalThis,token,{value:api,configurable:true,enumerable:false});return {ok:true};
}
function autoScan(schema,learn,expectedUrl,practice=false){
 if(!applicationPage(expectedUrl,practice))return {error:'Not a trusted application document'};
 const all=nodes(),fields=all.map(meta).map(m=>{const c=autoDescriptor(m,schema,learn);return c?{...m,...c}:null;}).filter(Boolean),groups=new Map();
 for(const f of fields){if(!groups.has(f.memoryLabel))groups.set(f.memoryLabel,[]);groups.get(f.memoryLabel).push(f);}
 return {url:location.href,origin:location.origin,fields:fields.filter(f=>!f.existing&&groups.get(f.memoryLabel).every(g=>g===f||f.type==='radio'&&g.type==='radio'&&all[g.index].name===all[f.index].name&&all[g.index].form===all[f.index].form))};
}
function autoApply(schema,learn,expectedUrl,field,value,practice=false){
 if(!applicationPage(expectedUrl,practice)||!safeMemoryValue(value,field.key))return {ok:false,reason:'automatic protection'};
 const el=nodes()[field.index];if(!el||document.activeElement===el)return {ok:false,reason:'automatic field changed or active'};
 const current=meta(el,field.index),c=autoDescriptor(current,schema,learn);
 if(!c||!uniqueQuestion(el,c,schema,learn)||current.existing||c.key!==field.key||c.mode!==field.mode||c.memoryLabel!==field.memoryLabel||fingerprint(current)!==fingerprint(field))return {ok:false,reason:'automatic field changed'};
 if(c.key!=='customQuestion')return applyOne(schema,learn,expectedUrl,field,value,field.mode,true);
 if(c.mode!=='safe')return {ok:false,reason:'review only'};
 return setValue(el,current,value,c,true);
}
function jobPage(expectedUrl,practice=false){
 if(!applicationPage(expectedUrl,practice))return false;
 if(practice)return true;
 const u=new URL(expectedUrl);return /\b(apply|application|applications|candidate application)\b/.test(normalize(u.pathname))||[...document.querySelectorAll('h1,h2,legend,[role=heading]')].some(e=>visible(e)&&/\b(job application|employment application|apply for|application for|candidate application|job applicant)\b/.test(normalize(e.textContent)));
}
const reusableKeys=new Set(['firstName','middleName','lastName','preferredName','fullName','suffix','email','phone','street','street2','city','state','zip','country','county','linkedin','website','education','school','degree','major','skills','languages','certifications','typingSpeed','adminYears','officeLevel','zoomLevel','clericalYears','customerServiceYears','wordLevel','excelLevel','outlookLevel','supervisoryYears','collegeCredits','degreeStatus','bilingual']);
function resolveMemory(all,ignores,profile,host,f){
 const label=f.memoryLabel,key=f.key,ordinary=key==='customQuestion';
 if(!label||ignores[host]?.[label]||forbiddenAuto.test(label)||reject.test(label)||extraProtected.test(label)||ordinary&&f.mode!=='safe')return '';
 const valid=(l,e)=>e&&e.key===key&&!reject.test(l)&&!forbiddenAuto.test(l)&&!extraProtected.test(l)&&(!ordinary||l===label&&e.mode==='safe'&&!contextual.test(l))&&(e.cleared&&!e.value||safeMemoryValue(e.value,key));
 const local=all[host]?.[label];if(valid(label,local))return local.value||'';
 const stable=reusableKeys.has(key),exactReuse=ordinary||['weekends','overtime','evenings','nights','workType','hours'].includes(key)&&!contextual.test(label);
 if(stable||exactReuse){
  let blocked=false;const values=new Set();
  for(const [h,entries] of Object.entries(all)){if((h==='practice'||h==='https://appassets.androidplatform.net')!==(host==='practice'||host==='https://appassets.androidplatform.net'))continue;for(const [l,e] of Object.entries(entries)){if(!valid(l,e)||!stable&&l!==label)continue;if(ignores[h]?.[l]||e.cleared){blocked=true;continue;}values.add(e.value);}}
  if(blocked||values.size>1)return '';if(values.size===1)return [...values][0];
 }
 return !ordinary&&f.mode==='safe'&&safeMemoryValue(profile[key],key)?profile[key]:'';
}
function greenOutline(el){
 if(!el?.isConnected||!visible(el))return false;
 const old=el.style.getPropertyValue('outline'),priority=el.style.getPropertyPriority('outline'),offset=el.style.getPropertyValue('outline-offset'),offPriority=el.style.getPropertyPriority('outline-offset');
 el.style.setProperty('outline','2px solid #22c55e','important');el.style.setProperty('outline-offset','2px','important');
 setTimeout(()=>{if(el.style.getPropertyValue('outline').includes('34, 197, 94')||el.style.getPropertyValue('outline').includes('#22c55e')){if(old)el.style.setProperty('outline',old,priority);else el.style.removeProperty('outline');if(offset)el.style.setProperty('outline-offset',offset,offPriority);else el.style.removeProperty('outline-offset');}},2500);
 return true;
}
function markSaved(schema,learn,expectedUrl,entry,practice=false){
 if(!applicationPage(expectedUrl,practice))return {ok:false};
 const el=nodes()[entry.index];if(!el)return {ok:false};
 const now=memoryEntry(el,schema,learn,true);
 if(!now||now.label!==entry.label||now.key!==entry.key||now.value!==entry.value||now.fieldFingerprint!==entry.fieldFingerprint)return {ok:false};
 return {ok:greenOutline(el)};
}
function captureSafe(expectedUrl,practice=false){
 if(!applicationPage(expectedUrl,practice)||practice)return false;
 const sensitive=/\b(password|passcode|captcha|ssn|social security|date of birth|birth date|birthdate|dob|account number|routing number|credit card|debit card|one time code|otp|security question|taxpayer|passport|driver license number|identification number|signature|medical|disability|criminal history)\b/;
 return !nodes().map(meta).some(m=>m.visible&&(m.type==='password'||sensitive.test([m.label,m.name,m.id,m.autocomplete,m.context].map(normalize).join(' '))));
}
function fingerprint(f){return JSON.stringify([f.index,f.type,f.label,f.explicit,f.option,f.name,f.id,f.autocomplete,f.context,f.formOrigin,f.origin,f.options])}
function applyOne(schema,learn,expectedUrl,field,value,approvedMode='safe',automatic=false){
 if(top!==window||location.href!==expectedUrl||location.origin!==field.origin)return {ok:false,reason:'navigation changed'};
 const el=nodes()[field.index];if(!el)return {ok:false,reason:'field missing'};
 const current=meta(el,field.index);if(fingerprint(current)!==fingerprint(field)||!current.visible||current.existing)return {ok:false,reason:'field changed'};
 const c=classify(current,schema,learn);if(c.key!==field.key||c.mode!==field.mode||c.mode!==approvedMode)return {ok:false,reason:'mapping or permission changed'};
 return setValue(el,current,value,c,automatic);
}
function setValue(el,current,value,c,automatic=false){
 const v=String(value??'').trim();if(!v||v.length>20000)return {ok:false,reason:'empty / too long'};
 if(c.key==='ssn'&&!/^\d{3}-?\d{2}-?\d{4}$/.test(v))return {ok:false,reason:'invalid SSN format'};
 if(c.key==='dob'&&!/^\d{4}-\d{2}-\d{2}$/.test(v))return {ok:false,reason:'use ISO date'};
 if(el.type==='number'&&!/^-?\d+(\.\d+)?$/.test(v))return {ok:false,reason:'numeric field'};
 if(el.maxLength>0&&v.length>el.maxLength)return {ok:false,reason:'length mismatch'};
 let actual=v;
 if(el.tagName==='SELECT'){
   const matches=[...el.options].filter(o=>!o.disabled&&!placeholderOption(o)&&[normalize(o.textContent),normalize(o.value)].includes(normalize(v)));
   if(matches.length!==1)return {ok:false,reason:'no unique matching option'};actual=matches[0].value;
 }
 if(el.type==='checkbox'&&v!=='Yes')return {ok:false,reason:'unchecked answer needs no fill'};
 if(el.type==='radio'){
   if(![normalize(current.option),normalize(el.value)].includes(normalize(v)))return {ok:false,reason:'different option'};
   if([...document.querySelectorAll('input[type=radio]')].some(x=>x!==el&&x.name===el.name&&x.form===el.form&&x.checked))return {ok:false,reason:'radio group already filled'};
 }
 if(!automatic){el.scrollIntoView({block:'center',behavior:'smooth'});el.focus({preventScroll:true});}
 try{
   const proto=el.tagName==='SELECT'?HTMLSelectElement.prototype:el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;
   if(['radio','checkbox'].includes(el.type))Object.getOwnPropertyDescriptor(proto,'checked').set.call(el,true);
   else Object.getOwnPropertyDescriptor(proto,'value').set.call(el,actual);
   el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));
   const set=['radio','checkbox'].includes(el.type)?el.checked:el.value===actual;
   if(set&&c.mode!=='sensitive')greenOutline(el);
   return {ok:!!set,reason:set?'filled':'site rejected value'};
 }catch{return {ok:false,reason:'site control unsupported'}}
}
return {normalize,classify,scan,applyOne,applicationPage,jobPage,autoDescriptor,autoEligible,safeMemoryValue,resolveMemory,installWatcher,autoScan,autoApply,markSaved,captureSafe};
})()
;
