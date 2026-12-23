// Copie Ferro (racine du dépôt) dans www/ et y ajoute le pont Android.
import {cpSync,rmSync,mkdirSync,readFileSync,writeFileSync} from 'node:fs';
rmSync('www',{recursive:true,force:true}); mkdirSync('www');
for(const f of ['assets','exos','fonts','icons','confidentialite.html','manifest.webmanifest'])cpSync('../'+f,'www/'+f,{recursive:true});
cpSync('node_modules/@capacitor/core/dist/capacitor.js','www/capacitor.js'); cpSync('natif.js','www/natif.js');
const h=readFileSync('../index.html','utf8'), a='</head><body>';
if(h.split(a).length!==2||!h.includes('window.FerroNatif'))throw new Error('index.html : point d\'accroche introuvable');
writeFileSync('www/index.html',h.replace(a,a+'\n<script src="capacitor.js"></script><script src="natif.js"></script>'));
