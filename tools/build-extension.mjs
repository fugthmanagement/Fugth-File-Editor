import fs from 'node:fs';import {execFileSync} from 'node:child_process';
fs.copyFileSync('schema.json','extension/schema.json');
fs.copyFileSync('tools/resume.mjs','extension/resume.mjs');
fs.writeFileSync('extension/engine-isolated.js','globalThis.FUGTH_ENGINE = '+fs.readFileSync('engine.js','utf8')+';\n');
execFileSync('python',['-c',"import zipfile,pathlib\nwith zipfile.ZipFile('FUGTH-Apply-Desktop.zip','w',zipfile.ZIP_DEFLATED) as z:\n for p in sorted(pathlib.Path('extension').glob('*')):\n  if p.is_file(): z.write(p,p.name)"]);
