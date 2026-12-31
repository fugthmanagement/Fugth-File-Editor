import fs from 'node:fs';import crypto from 'node:crypto';
const vi=process.argv.indexOf("--version");const version=vi>=0?Number(process.argv[vi+1]):(fs.existsSync("content/update-manifest.json")?JSON.parse(fs.readFileSync("content/update-manifest.json","utf8")).version:1);if(!Number.isInteger(version)||version<1||version>100000)throw Error("Invalid content version");
const files={};
for(const name of ['schema.json','jobs.json']){const bytes=fs.readFileSync(name);files[name]={path:name,bytes:bytes.length,sha256:crypto.createHash('sha256').update(bytes).digest('hex')};}
const m={format:'fugth-apply-data-v1',version,minBuild:130,engineMajor:1,files};
const out=JSON.stringify(m,null,2)+'\n';
if(process.argv.includes('--check')){if(fs.readFileSync('content/update-manifest.json','utf8')!==out)throw Error('Data manifest is stale');}else fs.writeFileSync('content/update-manifest.json',out);
