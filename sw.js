/* Ferro : fonctionne hors connexion après la première ouverture */
const CACHE='ferro-v2-cache-v137'; // même numéro que FERRO_V dans index.html
const IMG='ferro-v2-cache-img-1'; // à augmenter seulement si une image change sans changer de nom
const APP=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png','./icons/icon-maskable-512.png','./icons/apple-touch-icon.png','./icons/favicon-48.png','./assets/ferro-kangourou.svg','./fonts/inter-latin.woff2','./confidentialite.html'];

/* Images recentrées en v133 : retéléchargées une seule fois (hors ligne, l'ancienne reste) */
const RECENTREES=new Set(["rd-bulgarian-split-squat.jpg", "rd-dumbbell-front-raise.jpg", "rd-hang-clean.jpg", "rd-one-arm-kettlebell-row.jpg", "rd-pistol-squat.jpg", "rd-push-jerk.jpg", "rd-push-up.jpg", "rd-snatch.jpg", "rd-split-squat.jpg", "rd-standing-hip-abduction.jpg", "rd1-banded-figure-4-stretch.jpg", "rd1-childs-pose.jpg", "rd1-cross-body-shoulder-stretch.jpg", "rd1-ecart-lateral-bas.jpg", "rd1-grand-ecart-depart.jpg", "rd1-releve-avant.jpg", "rd1-standing-forward-fold.jpg"].map(n=>'./exos/'+n));
async function rafraichirImages(){
  const cache=await caches.open(IMG);
  await Promise.all([...RECENTREES].map(async p=>{ try{ const r=await fetch(new Request(p,{cache:'reload'})); if(r.ok)await cache.put(p,r) }catch(_){} }));
}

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
    await rafraichirImages();
    await cacheExerciseImages(); // reprend les images déjà sur le téléphone, ne télécharge que les nouvelles
    for(const k of await caches.keys())if(k.startsWith('ferro-v2-cache-')&&k!==CACHE&&k!==IMG)await caches.delete(k);
  })());
});
self.addEventListener('fetch',e=>{
  const r=e.request;if(r.method!=='GET')return;
  const u=new URL(r.url),mine=u.origin===location.origin;
  if(!mine)return;
  if(r.mode==='navigate'){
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
