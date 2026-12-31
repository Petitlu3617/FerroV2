// Essai sur téléphone virtuel : lance un vrai repos dans l'appli et vérifie que la sonnerie native part.
import {execFileSync} from 'node:child_process';
const ID='com.jappstudio.ferro.test', adb=(...a)=>execFileSync('adb',a,{encoding:'utf8',maxBuffer:64e6}), dors=ms=>new Promise(r=>setTimeout(r,ms));
adb('install','-r','-g','android/app/build/outputs/apk/debug/app-debug.apk');
adb('shell','am','start','-W','-n',ID+'/com.jappstudio.ferro.MainActivity'); await dors(15000);
function detail(){
  console.log('DÉTAIL plantages\n'+adb('logcat','-d','-b','crash').slice(-6000));
  console.log('DÉTAIL événements\n'+adb('logcat','-d','-b','events').split('\n').filter(l=>/am_(kill|proc_died|crash|anr|low_memory|proc_start|wtf)|killinfo/.test(l)&&/ferro|webview|killinfo|low_memory/i.test(l)).slice(-25).join('\n'));
  console.log('DÉTAIL journal\n'+adb('logcat','-d').split('\n').filter(l=>/lmkd|lowmemorykiller|FATAL|Fatal signal|has died|render process|RenderProcess|Ferro(Repos|Seance|GPS|Voix)|chromium: \[(ERROR|FATAL)/i.test(l)||/Killing.*(ferro|webview)/i.test(l)).slice(-40).join('\n'));
  console.log(adb('shell','cat','/proc/meminfo').split('\n').slice(0,3).join(' | '));
}
process.on('uncaughtException',e=>{ console.log('ÉCHEC '+e.message); try{detail()}catch(x){} process.exit(1) });
async function js(code){
  const pid=adb('shell','pidof',ID).trim(); adb('forward','tcp:9222','localabstract:webview_devtools_remote_'+pid);
  const page=(await (await fetch('http://127.0.0.1:9222/json')).json()).find(p=>p.type==='page');
  const ws=new WebSocket(page.webSocketDebuggerUrl); await new Promise((ok,ko)=>{ws.onopen=ok;ws.onerror=ko});
  const r=await new Promise(ok=>{ws.onmessage=m=>ok(JSON.parse(m.data));ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:code,returnByValue:true}}))}); ws.close();
  if(r.result.exceptionDetails)throw new Error(JSON.stringify(r.result.exceptionDetails)); return r.result.result.value;
}
async function repos(nom,ensuite){
  const debut=adb('shell','date','+%s.000').trim();
  await js(`document.querySelector('#t-play').click()`); await dors(2000);
  const actif=adb('shell','dumpsys','activity','services',ID).includes('isForeground=true'); ensuite(); await dors(19000);
  const j=adb('logcat','-d','-T',debut,'FerroRepos:V','AndroidRuntime:E','Capacitor/Console:E','*:S'), l=j.split('\n').filter(x=>/FerroRepos|minuteur natif|AndroidRuntime/.test(x)); console.log('\n== '+nom+' : service actif='+actif+'\n'+l.join('\n'));
  if(!actif||!l.some(x=>x.includes('bip lecture=true'))||!l.some(x=>x.includes('sonnerie lecture=true')))throw new Error(nom+' : pas de sonnerie');
  if(l.some(x=>/minuteur natif|AndroidRuntime.*FATAL/.test(x)))throw new Error(nom+' : erreur');
}
await js(`for(let i=0;i<5;i++)document.querySelector('[data-act="t-minus"]').click()`);
console.log('durée affichée',await js(`document.querySelector('#dock').innerText`));
const ouvrir=async()=>{ adb('shell','input','keyevent','224'); adb('shell','wm','dismiss-keyguard'); adb('shell','am','start','-W','-n',ID+'/com.jappstudio.ferro.MainActivity'); await dors(3000) };
/* Les services Google Play redémarrent (mise à jour) en plein repos : Ferro doit survivre et sonner. */
adb('root'); await dors(4000); adb('wait-for-device');
const pidAvant=adb('shell','pidof',ID).trim();
await repos('Services Google redémarrés',()=>{ console.log('services arrêtés :',adb('shell',"p=$(pidof com.google.android.gms.persistent com.google.android.gms); echo $p; kill -9 $p").trim()) });
const vivant=()=>{ try{return adb('shell','pidof',ID).trim()}catch(e){return ''} };
const regler=()=>js(`for(let i=0;i<40&&!/0:15/.test(document.querySelector('#dock').innerText);i++)document.querySelector('[data-act="t-minus"]').click()`);
if(vivant()!==pidAvant)console.log('NOTE : Android a fermé l\'écran de Ferro avec les services Google, la sonnerie est quand même partie');
/* Pire cas : l'écran de Ferro est fermé de force en plein repos, la sonnerie doit partir quand même. */
/* Les services Google peuvent redémarrer une 2e fois juste après et refermer Ferro : on rouvre, 5 fois au plus, jusqu'à ce qu'il reste ouvert. */
if(vivant()!==pidAvant){ let ok=false;
  for(let i=1;i<=5&&!ok;i++){ await ouvrir(); const p=vivant(); await dors(20000); ok=!!p&&vivant()===p; if(!ok)console.log('NOTE : Ferro refermé avec les services Google, réouverture '+i) }
  if(!ok)throw new Error('Ferro ne reste pas ouvert après le redémarrage des services Google');
  await regler() }
await repos('Écran de Ferro fermé par Android',()=>adb('shell','kill -9 $(pidof '+ID+')'));
await ouvrir(); await dors(12000); await regler();
/* Un repos lancé avant une réouverture doit pouvoir être arrêté. */
{ await js(`document.querySelector('#t-play').click()`); await dors(2000); adb('shell','kill -9 $(pidof '+ID+')'); await dors(1500); await ouvrir(); await dors(4000);
  const d=adb('shell','date','+%s.000').trim(); await js(`document.querySelector('#t-play').click()`); await dors(15000);
  const n=adb('logcat','-d','-T',d,'FerroRepos:V','*:S'); if(/lecture=true/.test(n))throw new Error('la pause après réouverture n\'arrête pas la sonnerie'); console.log('pause après réouverture : silence, OK');
  await js(`document.querySelector('[data-act="t-reset"]').click()`); await regler() }
for(let tour=1;tour<=1;tour++){
  await repos(tour+' Ferro à l\'écran',()=>{});
  await repos(tour+' Autre appli devant',()=>adb('shell','input','keyevent','3')); await ouvrir();
  await repos(tour+' Téléphone verrouillé',()=>adb('shell','input','keyevent','223')); await ouvrir();
}

const journal=(d,...t)=>adb('logcat','-d','-T',d,...t.map(x=>x+':V'),'AndroidRuntime:E','*:S').split('\n').filter(l=>l.includes(' Ferro')||/FATAL/.test(l));
const heure=()=>adb('shell','date','+%s.000').trim(), clic=q=>js(`document.querySelector('${q}').click()`);
const veille=()=>adb('shell','input','keyevent','223');

/* Tabata verrouillé : 2 tours de 20/10 */
await js(`location.hash='sports'; location.reload()`); await dors(6000);
await clic('[data-act="t-panel"]'); await js(`document.querySelector('[data-act="t-setmode"][data-m="tabata"]').click()`); await dors(500);
await js(`for(let i=0;i<6;i++){const b=document.querySelector('[data-act="tb-adj"][data-k="rounds"][data-d="-1"]'); if(b)b.click()}`);
let d=heure(); await clic('#t-play'); await dors(1500); veille(); await dors(68000);
let l=journal(d,'FerroSeance'); console.log('\n== Tabata verrouillé\n'+l.join('\n'));
const f=l.map(x=>(x.match(/bip (\d+)/)||[])[1]).filter(Boolean).join(' ');
if(f!=='880 880 880 1320 880 880 880 660 880 880 880 1320 880 880 880'||!l.some(x=>x.includes('finale lecture=true')))throw new Error('Tabata : suite inattendue '+f);
if(l.some(x=>+(x.match(/retard=(\d+)/)||[])[1]>400))throw new Error('Tabata : bip en retard');
await ouvrir(); console.log('après',await js(`document.querySelector('#dock').innerText`));

/* WOD AMRAP d'une minute, verrouillé */
await js(`document.querySelector('[data-act="sport"][data-s="crossfit"]').click()`); await dors(500);
console.log('\ntypes de WOD',await js(`[...document.querySelectorAll('[data-act="wod-type"]')].map(b=>b.dataset.t||b.dataset.v).join()`));
await js(`(document.querySelector('[data-act="wod-type"][data-t="amrap"]')||document.querySelector('[data-act="wod-type"][data-v="amrap"]')).click()`); await dors(300);
await js(`document.querySelector('#w-cap').value='1'`); d=heure(); await clic('[data-act="wod-start"]'); await dors(1500); veille(); await dors(74000);
l=journal(d,'FerroSeance'); console.log('\n== WOD verrouillé\n'+l.join('\n'));
if(l.map(x=>(x.match(/bip (\d+)/)||[])[1]).filter(Boolean).join(' ')!=='880 880 880 1320 660')throw new Error('WOD : suite inattendue');
await ouvrir();

/* Sortie GPS verrouillée : 1,2 km à vélo */
adb('emu','geo','fix','1.4442','43.6047'); 
await js(`document.querySelector('[data-act="sport"][data-s="velo"]').click()`); d=heure(); await clic('[data-act="g-start"]'); await dors(3000);
console.log('\n== GPS, avant verrouillage :',await js(`document.querySelector('#status').textContent`)); veille();
const etat=()=>js(`document.querySelector('#status').textContent+' | '+document.visibilityState`);
for(let k=1;k<=45;k++){ adb('emu','geo','fix','1.4442',String(43.6047+k*0.00027)); await dors(1700); if(k%15===0)console.log('verrouillé, '+k+' positions :',await etat()); }
const verrouille=await etat(); l=journal(d,'FerroGPS','FerroVoix'); console.log(l.join('\n'));
await ouvrir(); await dors(1500); const fin=await js(`document.querySelector('#status').textContent`); console.log('déverrouillé :',fin);
const km=+(fin.match(/([\d,.]+)\s*km/)||[])[1]?.replace(',','.'); if(!(km>1.1&&km<1.45))throw new Error('GPS : distance '+km+' au lieu de 1,35 km environ');
if(!l.some(x=>/FerroVoix.*1/.test(x)&&!/parti|go/i.test(x)))throw new Error('GPS : pas d\'annonce du premier kilomètre, verrouillé : '+verrouille);
await clic('[data-act="g-end"]'); await dors(2000); if(adb('shell','dumpsys','activity','services',ID).includes('isForeground=true'))throw new Error('GPS : service encore actif après la fin');
/* Dictée : le bouton micro ouvre l'écoute du téléphone, ou propose le clavier s'il n'y en a pas ; Ferro reste debout. */
await js(`localStorage.setItem('ferro-v2-lang','fr'); location.reload()`); await dors(6000); console.log('langue :',await js(`document.documentElement.lang`)); // la dictée n'existe qu'en français
await js(`document.querySelector('.nav [data-t="seance"]').click()`); await dors(800); await clic('.dit-mic'); await dors(5000);
console.log('\n== Dictée\ndevant :',adb('shell','dumpsys','activity','activities').split('\n').filter(x=>/ResumedActivity/.test(x)).map(x=>x.trim()).join(' ; '));
adb('shell','input','keyevent','4'); await dors(1500); await ouvrir(); console.log('message :',await js(`(document.querySelector('#dit-m')||{}).textContent`));
await js(`(()=>{document.querySelector('#dit-p').hidden=false;document.querySelector('#dit-f').hidden=false;document.querySelector('#dit-t').value='développé couché 60 kilos 10 répétitions';document.querySelector('#dit-f').requestSubmit()})()`); await dors(1500);
const note=await js(`document.querySelector('#dit-m').innerText`); console.log('noté :',note.replace(/\n/g,' / ')); if(!/60 kg × 10/.test(note))throw new Error('Dictée : série non notée');
console.log('\nTout fonctionne.');
