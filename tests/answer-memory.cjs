const {chromium}=require('playwright'),fs=require('fs'),assert=require('assert/strict');
(async()=>{
const source=fs.readFileSync('engine.js','utf8'),schema=JSON.parse(fs.readFileSync('schema.json'));
const a='https://one.example',b='https://two.example',u=a+'/jobs/apply',v=b+'/jobs/apply';
const html=`<h1>Employment application</h1><form action="/jobs/apply">
<label>First name<input name="first"></label>
<label>Which office software packages have you used?<textarea name="custom1"></textarea></label>
<label>What is your preferred work schedule?<select name="custom2"><option value="">Choose</option><option value="a">Morning shift</option><option value="b">Evening shift</option></select></label>
<fieldset><legend>Which professional tools are familiar to you?</legend><label><input type="checkbox" name="tools" value="calendar">Calendar</label><label><input type="checkbox" name="tools" value="sheets">Spreadsheets</label></fieldset>
<div role="radiogroup" aria-label="Can you commute to a work site?"><label><input type="radio" name="commute" value="Y">Yes</label><label><input type="radio" name="commute" value="N">No</label></div>
<label>Why are you interested in this position?<textarea name="essay"></textarea></label>
<label>What is your work account password?<input name="password"></label>
<label>Work eligibility authorization<input name="auth"></label>
<label>Unknown custom answer<input name="unknown"></label>
<label>Office equipment experience<input name="clearme"></label>
<label>Office equipment experience<input name="duplicate"></label>
</form><form action="https://other.example/collect"><label>Office software experience<input name="other"></label></form>
<div role="form"><label>Which communication tools do you know?<input name="spa"></label></div>`;
const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{}),args:['--no-sandbox']});try{
const p=await browser.newPage();await p.route('**/*',r=>r.fulfill({status:200,contentType:'text/html',body:html}));await p.goto(u);
const evalEngine=(fn,args={})=>p.evaluate(({source,schema,fn,args})=>{const e=(0,eval)(source);return (0,eval)('('+fn+')')(e,schema,args)}, {source,schema,fn:fn.toString(),args});
const token='fugth_answer_memory_fixture';
assert((await evalEngine((e,s,x)=>e.installWatcher(s,{},location.href,x.token),{token})).ok);
await p.locator('[name=first]').fill('Test Applicant');
await p.locator('[name=custom1]').fill('Spreadsheet software\nCalendar software');
await p.locator('[name=custom2]').focus();await p.keyboard.press('End');
await p.locator('[name=tools][value=calendar]').check();await p.locator('[name=tools][value=sheets]').check();await p.locator('[name=tools][value=sheets]').uncheck();
await p.locator('[name=commute][value=Y]').check();
await p.locator('[name=essay]').fill('This role is interesting to me.');
await p.locator('[name=password]').fill('Do not save');
await p.locator('[name=auth]').fill('No');
await p.locator('[name=unknown]').fill('Not a question');
await p.locator('[name=clearme]').fill('Duplicate do not save');
await p.locator('[name=other]').fill('Cross origin blocked');
await p.locator('[name=spa]').fill('Calendar and email');
const drained=await p.evaluate(t=>globalThis[t].drain(true),token),entries=drained.entries;
assert(entries.some(x=>x.key==='firstName'&&x.value==='Test Applicant'));assert(entries.some(x=>x.question.includes('software packages')&&x.value.includes('\n')));
assert(entries.some(x=>x.value==='Evening shift'));assert(entries.some(x=>x.question.includes('Calendar')&&x.value==='Yes'));assert(entries.some(x=>x.question.includes('Spreadsheets')&&x.value==='No'));assert(entries.some(x=>x.question.includes('commute')&&x.value==='Yes'));assert(entries.some(x=>x.question.includes('interested')&&x.mode==='review'));assert(entries.some(x=>x.question.includes('communication tools')));
assert(!entries.some(x=>/password|eligibility|unknown|equipment|Cross origin/i.test(x.question+' '+x.value)));
const memory={[a]:Object.fromEntries(entries.map(e=>[e.label,e]))},ignores={};
await p.goto(v);
const plan=await evalEngine((e,s)=>e.autoScan(s,{},location.href));
for(const f of plan.fields){const val=await evalEngine((e,s,x)=>e.resolveMemory(x.memory,x.ignores,{},location.origin,x.f),{memory,ignores,f});if(val)await evalEngine((e,s,x)=>e.autoApply(s,{},location.href,x.f,x.val),{f,val});}
assert.equal(await p.locator('[name=first]').inputValue(),'Test Applicant');
assert.equal(await p.locator('[name=custom1]').inputValue(),'Spreadsheet software\nCalendar software');
assert.equal(await p.locator('[name=custom2]').inputValue(),'b');
assert(await p.locator('[name=tools][value=calendar]').isChecked());assert(!(await p.locator('[name=tools][value=sheets]').isChecked()));
assert(await p.locator('[name=commute][value=Y]').isChecked());assert.equal(await p.locator('[name=essay]').inputValue(),'');
assert.equal(await p.locator('[name=spa]').inputValue(),'Calendar and email');
const first=plan.fields.find(f=>f.key==='firstName');const conflicting={...memory,'https://third.example':{'given name':{...memory[a]['first name'],value:'Conflicting'}}};
assert.equal(await evalEngine((e,s,x)=>e.resolveMemory(x.memory,{}, {firstName:'Profile'},location.origin,x.f),{memory:conflicting,f:first}),'');
assert((await evalEngine((e,s,x)=>e.installWatcher(s,{},location.href,x.token),{token})).ok);
await p.locator('[name=first]').fill('');await p.locator('h1').click();const cleared=await p.evaluate(t=>globalThis[t].drain(true),token);assert(cleared.entries.some(e=>e.key==='firstName'&&e.cleared));const withClear={...memory,[b]:Object.fromEntries(cleared.entries.map(e=>[e.label,e]))};assert.equal(await evalEngine((e,s,x)=>e.resolveMemory(x.memory,{}, {firstName:'Profile'},location.origin,x.f),{memory:withClear,f:first}),'');
await p.evaluate(()=>{const f=document.createElement('label');f.textContent='What professional training have you completed?';const i=document.createElement('input');i.name='dynamic';f.append(i);document.querySelector('form').append(f);});
await p.locator('[name=dynamic]').fill('Office training');assert((await p.evaluate(t=>globalThis[t].drain(true),token)).entries.some(e=>e.value==='Office training'));
console.log('PASS custom job question memory: multiline, select, checkbox, radio, same-origin SPA, dynamic field, review-only, cross-site exact reuse, conflict and clear, sensitive and ambiguous excluded.');
}finally{await browser.close();}
})().catch(e=>{console.error(e);process.exit(1)});
