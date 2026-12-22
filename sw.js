/* Ferro : fonctionne hors connexion après la première ouverture */
const CACHE='ferro-v2-cache-v113'; // même numéro que FERRO_V dans index.html
const IMG='ferro-v2-cache-img-1'; // à augmenter seulement si une image change sans changer de nom
const APP=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png','./icons/icon-maskable-512.png','./icons/apple-touch-icon.png','./icons/favicon-48.png','./assets/ferro-kangourou.svg'];

async function cacheExerciseImages(){
  try{
    const cache=await caches.open(IMG);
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
      try{if(await cache.match(path))return;const old=await caches.match(path);if(old)await cache.put(path,old);else await cache.add(path)}catch(_){}
    }));
  }catch(_){}
}

self.addEventListener('install',e=>{
  /* cache:'reload' : ne jamais reprendre une ancienne page gardée 10 min par le navigateur */
  e.waitUntil(caches.open(CACHE).then(c=>c.addAll(APP.map(u=>new Request(u,{cache:'reload'})))).then(()=>self.skipWaiting()));
});
self.addEventListener('activate',e=>{
  e.waitUntil((async()=>{
    await self.clients.claim();
    await cacheExerciseImages(); // reprend les images déjà sur le téléphone, ne télécharge que les nouvelles
    for(const k of await caches.keys())if(k.startsWith('ferro-v2-cache-')&&k!==CACHE&&k!==IMG)await caches.delete(k);
  })());
});
self.addEventListener('fetch',e=>{
  const r=e.request;if(r.method!=='GET')return;
  const u=new URL(r.url),mine=u.origin===location.origin,font=/fonts\.(googleapis|gstatic)\.com$/.test(u.hostname);
  if(!mine&&!font)return;
  if(mine&&r.mode==='navigate'){
    const app=/\/(index\.html)?$/.test(u.pathname),key=app?'./index.html':r;
    e.respondWith((app?fetch(r.url,{cache:'no-cache'}):fetch(r)).then(res=>{
      if(res.ok){const cp=res.clone();caches.open(CACHE).then(c=>c.put(key,cp))}
      return res;
    }).catch(()=>caches.match(key).then(h=>h||caches.match('./index.html'))));
    return;
  }
  e.respondWith(caches.match(r).then(hit=>hit||fetch(r).then(res=>{
    if(res.ok||res.type==='opaque'){const cp=res.clone();caches.open(/\/exos\/.*\.jpg$/.test(u.pathname)?IMG:CACHE).then(c=>c.put(r,cp))}
    return res;
  })));
});
