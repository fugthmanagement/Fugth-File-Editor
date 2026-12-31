const {chromium}=require('playwright'),http=require('http'),fs=require('fs'),path=require('path'),assert=require('assert/strict');
(async()=>{
const manifest=JSON.parse(fs.readFileSync('extension/manifest.json'));assert.deepEqual(manifest.permissions,['activeTab','scripting']);assert.equal(manifest.host_permissions,undefined);assert.equal(manifest.content_scripts,undefined);
const mime={'.html':'text/html','.js':'text/javascript','.mjs':'text/javascript','.json':'application/json','.css':'text/css'};
const server=http.createServer((q,r)=>{let f=path.join(process.cwd(),'extension',new URL(q.url,'http://127.0.0.1').pathname);try{r.setHeader('content-type',mime[path.extname(f)]||'text/plain');r.end(fs.readFileSync(f));}catch{r.statusCode=404;r.end();}});await new Promise(ok=>server.listen(0,'127.0.0.1',ok));
const b=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{}),args:['--no-sandbox']});
try{
 const ctx=await b.newContext(),form=await ctx.newPage(),popup=await ctx.newPage(),target='https://practice.fugth.invalid/';
 await form.route('**/*',r=>r.request().url()===target?r.fulfill({status:200,contentType:'text/html',body:fs.readFileSync('practice.html','utf8')}):r.abort());
 await form.goto(target);await popup.exposeFunction('mockTabs',async()=>[{id:7,url:form.url()}]);
 await popup.exposeFunction('mockScript',async({target,files,source,args})=>{assert.equal(target.tabId,7);assert.deepEqual(target.frameIds,[0]);if(files){assert.deepEqual(files,['engine-isolated.js']);await form.evaluate(fs.readFileSync('extension/engine-isolated.js','utf8')+'\nvoid 0');return [{result:null}];}const result=await form.evaluate(({source,args})=>(0,eval)('('+source+')')(...args),{source,args});return [{result}];});
 await popup.addInitScript(()=>{window.chrome={tabs:{query:()=>mockTabs()},scripting:{executeScript:o=>mockScript({...o,source:o.func?.toString(),func:undefined})}};});
 let errors=[];popup.on('pageerror',e=>errors.push(e.message));await popup.goto('http://127.0.0.1:'+server.address().port+'/popup.html');await popup.locator('#pass').fill('invented-extension-secret');await popup.locator('#unlock').click();await popup.locator('#workspace').waitFor();
 // use exact labels in native HTML popup
 await popup.locator('details').first().evaluate(e=>e.open=true);await popup.getByText('Identity',{exact:true}).click();await popup.getByLabel('First name',{exact:true}).fill('Taylor');await popup.getByLabel('Last name',{exact:true}).fill('Sample');
 await popup.locator('#save').click();await popup.waitForFunction(()=>document.querySelector('#status').textContent.includes('Saved encrypted'));assert(!(await popup.evaluate(()=>localStorage.getItem('apply-extension-vault-v1'))).includes('Taylor'));
 await popup.locator('#scan').click();await popup.getByRole('button',{name:'Fill selected',exact:true}).waitFor();await popup.getByRole('button',{name:'Fill selected',exact:true}).click();await popup.waitForFunction(()=>document.querySelector('#status').textContent.includes('Review and submit manually'));assert.equal(await form.locator('#first').inputValue(),'Taylor');assert.equal(await form.locator('#last').inputValue(),'Sample');assert.equal(await form.locator('#ssn').inputValue(),'');assert.equal(await form.locator('#pass').inputValue(),'');assert.deepEqual(errors,[]);
 console.log('PASS desktop extension popup, encrypted save, reviewed active-tab API flow (mock Chrome API with real Chromium target DOM), sensitive fields skipped.');
 }finally{await b.close();server.close();}
})().catch(e=>{console.error(e);process.exit(1)});
