/* Appli Android : remplace ce que la page web ne sait pas faire seule. Chargé avant Ferro. */
(function(){
'use strict';
const cx=window.capacitorExports; if(!cx||!cx.Capacitor.isNativePlatform())return;
const F=cx.registerPlugin('Ferro'), Barres=cx.registerPlugin('SystemBars'), rien=()=>{};
const b64=d=>new Promise((ok,ko)=>{ const r=new FileReader(); r.onload=()=>ok(String(r.result).split(',')[1]||''); r.onerror=ko; r.readAsDataURL(d instanceof Blob?d:new Blob([d])) });
const MIME={json:'application/json',csv:'text/csv',png:'image/png',ics:'text/calendar',gpx:'application/gpx+xml'};
const pose=(o,k,v)=>{ try{Object.defineProperty(o,k,{value:v,configurable:true})}catch(e){} };
let arret=0;
window.FerroNatif={
  repos(o){ clearTimeout(arret); arret=0; return F.repos(o) },
  /* L'arrêt attend un instant : quand le repos est seulement modifié, le nouveau départ l'annule. */
  stop(){ if(!arret)arret=setTimeout(()=>{ arret=0; F.reposStop().catch(rien) },0) },
  /* Tabata et WOD : toute la suite des bips est donnée d'avance au téléphone. */
  seance:o=>F.seance(o),
  seanceStop(cle){ F.seanceStop({cle}).catch(rien) },
  /* Dictée des séries : le téléphone ouvre sa fenêtre d'écoute et rend le texte. */
  ecouter:o=>F.ecouter(o),
  titreSortie:'Sortie en cours', debutSortie:0,
  async enregistrer(o){ const x=String(o.filename).split('.').pop().toLowerCase(); await F.enregistrer({nom:o.filename,mime:MIME[x]||'application/octet-stream',base64:await b64(o.data)}) }
};
/* GPS : le téléphone garde chaque position, la page lit celles qu'elle n'a pas encore vues. */
let suivi=null, vu=0, lecture=null, encore=false;
async function lire(){
  if(lecture){ encore=true; return }
  lecture=1;
  try{ do{ encore=false; const r=await F.gpsLire({depuis:vu}); for(const p of r.points||[]){ if(p.n<=vu)continue; vu=p.n; if(suivi)suivi({timestamp:p.t,coords:{latitude:p.lat,longitude:p.lon,altitude:p.alt==null?null:p.alt,accuracy:p.acc}}) } }while(encore) }
  catch(e){ console.warn('gps',e) } finally{ lecture=null }
}
F.addListener('gps',lire);
document.addEventListener('visibilitychange',()=>{ if(!document.hidden&&suivi)lire() });
pose(navigator,'geolocation',{
  watchPosition(ok,ko){ suivi=ok; const N=window.FerroNatif;
    F.gps({titre:N.titreSortie,debut:N.debutSortie||Date.now()}).then(lire,e=>{ if(suivi===ok)suivi=null; ko&&ko({code:e&&e.code==='refus'?1:2,message:e&&e.message}) }); return 1 },
  clearWatch(){ suivi=null; F.gpsStop().catch(rien) }
});
/* Écran allumé */
const verrous=new Set(), ecran=()=>F.ecran({allume:verrous.size>0}).catch(rien);
pose(navigator,'wakeLock',{ async request(){ const s=new EventTarget(); s.release=async()=>{ if(verrous.delete(s)){ ecran(); s.dispatchEvent(new Event('release')) } }; verrous.add(s); ecran(); return s } });
/* Voix */
pose(window,'SpeechSynthesisUtterance',function(t){ this.text=t; this.lang='fr-FR' });
pose(window,'speechSynthesis',{ getVoices:()=>[], cancel:rien, speak:u=>{ F.parler({texte:u.text,langue:u.lang}).catch(rien) } });
/* Partage */
pose(navigator,'canShare',()=>true);
pose(navigator,'share',async o=>{ const f=o.files&&o.files[0], p={texte:[o.text,o.url].filter(Boolean).join(' ')}; if(f)Object.assign(p,{nom:f.name,mime:f.type,base64:await b64(f)}); await F.partager(p) });
/* Heure et boutons du téléphone lisibles, quel que soit le thème choisi */
let avant='';
function barres(){ const c=(getComputedStyle(document.querySelector('.nav')||document.body,document.querySelector('.nav')?'::before':undefined).backgroundColor.match(/[\d.]+/g)||[]).map(Number); if(c.length<3||c[3]===0)return;
  const st=c[0]*.299+c[1]*.587+c[2]*.114>140?'LIGHT':'DARK'; if(st!==avant){ avant=st; Barres.setStyle({style:st}).catch(rien) } }
window.addEventListener('load',()=>{ barres(); setTimeout(barres,800) });
document.addEventListener('click',()=>setTimeout(barres,250));
document.addEventListener('visibilitychange',()=>{ if(!document.hidden)barres() });
matchMedia('(prefers-color-scheme: dark)').addEventListener('change',()=>setTimeout(barres,250));
})();
