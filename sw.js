const CACHE='fugth-apply-v1';const ASSETS=['./','./index.html','./styles.css','./app.js','./schema.json','./engine.js','./jobs.json','./tools/resume.mjs','./favicon.svg','./manifest.webmanifest','./practice.html'];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('fugth-apply-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{if(e.request.method!=='GET'||!ASSETS.some(p=>new URL(p,self.registration.scope).href===e.request.url))return;e.respondWith(fetch(e.request).catch(()=>caches.match(e.request)))});
