/* Ferro : fonctionne hors connexion après la première ouverture */
const CACHE='ferro-v2-cache-v90';
const APP=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png','./icons/icon-maskable-512.png','./icons/apple-touch-icon.png','./icons/favicon-48.png','./assets/ferro-kangourou.svg'];
self.addEventListener('install',e=>{ e.waitUntil(caches.open(CACHE).then(c=>c.addAll(APP))); self.skipWaiting() });
self.addEventListener('activate',e=>{ e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x.startsWith('ferro-v2-cache-')&&x!==CACHE).map(x=>caches.delete(x))))); self.clients.claim() });
self.addEventListener('fetch',e=>{
  const r=e.request; if(r.method!=='GET')return;
  const u=new URL(r.url), mine=u.origin===location.origin, font=/fonts\.(googleapis|gstatic)\.com$/.test(u.hostname);
  if(!mine&&!font)return;
  if(mine&&r.mode==='navigate'){ const app=/\/(index\.html)?$/.test(u.pathname), key=app?'./index.html':r; e.respondWith(fetch(r).then(res=>{ if(res.ok){ const cp=res.clone(); caches.open(CACHE).then(c=>c.put(key,cp)) } return res }).catch(()=>caches.match(key).then(h=>h||caches.match('./index.html')))); return }
  e.respondWith(caches.match(r).then(hit=>hit||fetch(r).then(res=>{ if(res.ok||res.type==='opaque'){ const cp=res.clone(); caches.open(CACHE).then(c=>c.put(r,cp)) } return res })));
});
