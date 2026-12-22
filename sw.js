/* Ferro : fonctionne hors connexion après la première ouverture */
const CACHE='ferro-v2-cache-v107';
const APP=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png','./icons/icon-maskable-512.png','./icons/apple-touch-icon.png','./icons/favicon-48.png','./assets/ferro-kangourou.svg'];

async function cacheExerciseImages(cache){
  try{
    const response=await fetch('./index.html',{cache:'no-store'});
    if(!response.ok)return;
    const html=await response.text();
    const marker='const EXO_INFO=new Map(`';
    const start=html.indexOf(marker);
    if(start<0)return;
    const from=start+marker.length, end=html.indexOf('`.split',from);
    if(end<0)return;
    const refs=new Set();
    for(const line of html.slice(from,end).split('\n')){
      const fields=line.split('|');
      if(fields.length!==6||!fields[1]||fields[1].trim()==='-')continue;
      const ref=fields[1].trim();
      const path='./exos/'+encodeURIComponent(ref)+(ref.toLowerCase().endsWith('.svg')?'':'.jpg');
      refs.add(path);
    }
    await Promise.all([...refs].map(async path=>{
      try{const hit=await cache.match(path);if(!hit)await cache.add(path)}catch(_){}
    }));
  }catch(_){}
}

self.addEventListener('install',e=>{
  e.waitUntil((async()=>{
    const cache=await caches.open(CACHE);
    await cache.addAll(APP);
    await cacheExerciseImages(cache);
    await self.skipWaiting();
  })());
});
self.addEventListener('activate',e=>{
  e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x.startsWith('ferro-v2-cache-')&&x!==CACHE).map(x=>caches.delete(x)))));
  self.clients.claim();
});
self.addEventListener('fetch',e=>{
  const r=e.request;if(r.method!=='GET')return;
  const u=new URL(r.url),mine=u.origin===location.origin,font=/fonts\.(googleapis|gstatic)\.com$/.test(u.hostname);
  if(!mine&&!font)return;
  if(mine&&r.mode==='navigate'){
    const app=/\/(index\.html)?$/.test(u.pathname),key=app?'./index.html':r;
    e.respondWith(fetch(r).then(res=>{
      if(res.ok){const cp=res.clone();caches.open(CACHE).then(c=>c.put(key,cp))}
      return res;
    }).catch(()=>caches.match(key).then(h=>h||caches.match('./index.html'))));
    return;
  }
  e.respondWith(caches.match(r).then(hit=>hit||fetch(r).then(res=>{
    if(res.ok||res.type==='opaque'){const cp=res.clone();caches.open(CACHE).then(c=>c.put(r,cp))}
    return res;
  })));
});
