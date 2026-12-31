globalThis.FUGTH_ENGINE = /* Runs in an isolated closure. Page data is metadata only, not a command channel. */
(function(){
'use strict';
const normalize=s=>String(s??'').replace(/([a-z])([A-Z])/g,'$1 $2').normalize('NFKD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[^a-z0-9]+/g,' ').trim();
const autocomplete={'given-name':'firstName','additional-name':'middleName','family-name':'lastName','name':'fullName','honorific-suffix':'suffix','email':'email','tel':'phone','tel-national':'phone','street-address':'street','address-line1':'street','address-line2':'street2','address-level2':'city','address-level1':'state','postal-code':'zip','country-name':'country','bday':'dob'};
const reject=/\b(password|passcode|captcha|recaptcha|hcaptcha|credit card|debit card|bank account|routing number|payment|pin|security question|signature|sign electronically|certify|certification statement|agree|consent|acknowledge|attest|criminal|conviction|arrest|felony|misdemeanor|race|ethnicity|gender|sex|veteran|disability|selective service|public records exemption|relatives|fired|terminated|citizenship|national origin|marital status|citizen|medical|health|religion|drug test|background check|sponsorship|authorized to work|tax id|taxpayer|identification number|identity number|social security last|last four|last 4|public records|exempt from public records|plaintiff|defendant|witness|pending case|case information|charges|pled guilty|guilt withheld|related to|discharged|discharge|confirm understanding|certification of truth|type your name below)\b/;
const allowedType=new Set(['text','email','tel','url','number','date','textarea','select-one','radio']);
function visible(el){
 if(!el?.isConnected||el.disabled||el.readOnly||el.closest('[hidden],[inert],[aria-hidden="true"],[aria-disabled="true"]'))return false;
 let q=el;while(q&&q.nodeType===1){const style=getComputedStyle(q);if(style.display==='none'||style.visibility==='hidden'||style.visibility==='collapse'||Number(style.opacity)===0)return false;q=q.parentElement;}
 const r=el.getBoundingClientRect();return r.width>=4&&r.height>=4;
}
function clean(s){return String(s??'').replace(/\s+/g,' ').trim().slice(0,250)}
function labelOf(el){
 const label=[...el.labels||[]].map(x=>clean(x.innerText||x.textContent)).filter(Boolean).join(' ');
 const labelled=clean((el.getAttribute('aria-labelledby')||'').split(/\s+/).map(id=>document.getElementById(id)?.innerText||'').join(' '));
 const group=el.closest('fieldset')?.querySelector('legend')?.innerText||'';
 return {label:clean(el.type==='radio'&&group?group:label||labelled||el.getAttribute('aria-label')||el.placeholder||el.name||el.id),explicit:clean(el.type==='radio'&&group?group:label||labelled||el.getAttribute('aria-label')||''),option:clean(el.type==='radio'?label||el.getAttribute('aria-label')||el.value:'')};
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
 return {key,mode:f.mode,reason:match};
}
function placeholderOption(o){return !o||!o.value||/^(?:no answer|select|select one|select an option|please select|please choose|choose|choose one|choose an option)$/.test(normalize(o.textContent));}
function meta(el,index){
 const labels=labelOf(el);const options=el.tagName==='SELECT'?[...el.options].filter(o=>!o.disabled).map(o=>({label:clean(o.textContent),value:clean(o.value)})).slice(0,250):[];
 let formOrigin='';try{if(el.form)formOrigin=new URL(el.form.action||location.href,location.href).origin}catch{}
 return {index,type:el.tagName==='TEXTAREA'?'textarea':el.tagName==='SELECT'?el.type:el.type, ...labels,name:clean(el.name),id:clean(el.id),autocomplete:clean(el.getAttribute('autocomplete')),visible:visible(el),existing:el.type==='radio'?!!el.checked:el.tagName==='SELECT'?!placeholderOption(el.options[el.selectedIndex]):!!String(el.value??'').trim(),options,origin:location.origin,formOrigin};
}
const nodes=()=>[...document.querySelectorAll('input,textarea,select')].slice(0,500);
function scan(schema,learn={},expectedOrigin=location.origin,expectedUrl=location.href){
 if(window.top!==window||location.origin!==expectedOrigin||location.href!==expectedUrl||(!location.href.startsWith('https://')&&location.hostname!=='localhost'&&location.hostname!=='127.0.0.1'))return {error:'Origin changed'};
 const els=nodes();return {url:location.href,origin:location.origin,fields:els.map(meta).filter(m=>m.visible).map(m=>({...m,...classify(m,schema,learn)}))};
}
function fingerprint(f){return JSON.stringify([f.index,f.type,f.label,f.explicit,f.option,f.name,f.id,f.autocomplete,f.formOrigin,f.origin])}
function applyOne(schema,learn,expectedUrl,field,value,approvedMode='safe'){
 if(top!==window||location.href!==expectedUrl||location.origin!==field.origin)return {ok:false,reason:'navigation changed'};
 const el=nodes()[field.index];if(!el)return {ok:false,reason:'field missing'};
 const current=meta(el,field.index);if(fingerprint(current)!==fingerprint(field)||!current.visible||current.existing)return {ok:false,reason:'field changed'};
 const c=classify(current,schema,learn);if(c.key!==field.key||c.mode!==field.mode||c.mode!==approvedMode)return {ok:false,reason:'mapping or permission changed'};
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
 if(el.type==='radio'){
   if(![normalize(current.option),normalize(el.value)].includes(normalize(v)))return {ok:false,reason:'different option'};
   if([...document.querySelectorAll('input[type=radio]')].some(x=>x!==el&&x.name===el.name&&x.form===el.form&&x.checked))return {ok:false,reason:'radio group already filled'};
 }
 el.scrollIntoView({block:'center',behavior:'smooth'});el.focus({preventScroll:true});
 try{
   const proto=el.tagName==='SELECT'?HTMLSelectElement.prototype:el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;
   if(el.type==='radio')Object.getOwnPropertyDescriptor(proto,'checked').set.call(el,true);
   else Object.getOwnPropertyDescriptor(proto,'value').set.call(el,actual);
   el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));
   const set=el.type==='radio'?el.checked:el.value===actual;
   return {ok:!!set,reason:set?'filled':'site rejected value'};
 }catch{return {ok:false,reason:'site control unsupported'}}
}
return {normalize,classify,scan,applyOne};
})()
;
