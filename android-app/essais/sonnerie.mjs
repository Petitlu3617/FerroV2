// Essai sur téléphone virtuel : lance un vrai repos dans l'appli et vérifie que la sonnerie native part.
import {execFileSync} from 'node:child_process';
const ID='com.jappstudio.ferro.test', adb=(...a)=>execFileSync('adb',a,{encoding:'utf8',maxBuffer:64e6}), dors=ms=>new Promise(r=>setTimeout(r,ms));
adb('install','-r','-g','android/app/build/outputs/apk/debug/app-debug.apk');
adb('shell','am','start','-W','-n',ID+'/com.jappstudio.ferro.MainActivity'); await dors(15000);
async function js(code){
  let pid=''; try{ pid=adb('shell','pidof',ID).trim() }catch(e){
    console.log('APPLI ARRÊTÉE\n'+adb('logcat','-d','-b','crash')+'\n'+adb('logcat','-d').split('\n').filter(l=>/FATAL|Fatal|has died|Killing|am_kill|lowmemory|lmkd|Force stop|crash|tombstone|SIG[A-Z]{3}|FerroRepos/i.test(l)).slice(-40).join('\n')); throw e } adb('forward','tcp:9222','localabstract:webview_devtools_remote_'+pid);
  const page=(await (await fetch('http://127.0.0.1:9222/json')).json()).find(p=>p.type==='page');
  const ws=new WebSocket(page.webSocketDebuggerUrl); await new Promise((ok,ko)=>{ws.onopen=ok;ws.onerror=ko});
  const r=await new Promise(ok=>{ws.onmessage=m=>ok(JSON.parse(m.data));ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:code,returnByValue:true}}))}); ws.close();
  if(r.result.exceptionDetails)throw new Error(JSON.stringify(r.result.exceptionDetails)); return r.result.result.value;
}
async function repos(nom,ensuite){
  adb('logcat','-c'); await js(`document.querySelector('#t-play').click()`); await dors(2000);
  const actif=adb('shell','dumpsys','activity','services',ID).includes('isForeground=true'); ensuite(); await dors(19000);
  const j=adb('logcat','-d','FerroRepos:V','AndroidRuntime:E','Capacitor/Console:E','*:S'), l=j.split('\n').filter(x=>/FerroRepos|minuteur natif|AndroidRuntime/.test(x)); console.log('\n== '+nom+' : service actif='+actif+'\n'+l.join('\n'));
  if(!actif||!l.some(x=>x.includes('bip lecture=true'))||!l.some(x=>x.includes('sonnerie lecture=true')))throw new Error(nom+' : pas de sonnerie');
  if(l.some(x=>/minuteur natif|AndroidRuntime.*FATAL/.test(x)))throw new Error(nom+' : erreur');
}
await js(`for(let i=0;i<5;i++)document.querySelector('[data-act="t-minus"]').click()`);
console.log('durée affichée',await js(`document.querySelector('#dock').innerText`));
await repos('Ferro à l\'écran',()=>{});
await repos('Autre appli devant',()=>adb('shell','input','keyevent','3'));
adb('shell','am','start','-W','-n',ID+'/com.jappstudio.ferro.MainActivity'); await dors(3000);
await repos('Téléphone verrouillé',()=>adb('shell','input','keyevent','223'));
console.log('\nTout sonne.');
