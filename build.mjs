import {mkdir,cp,copyFile,access} from 'node:fs/promises';
const out='dist';
await mkdir(out+'/vendor',{recursive:true});
for(const f of ['index.html','styles.css','engine.mjs','app.mjs'])await copyFile(f,out+'/'+f);
const root='node_modules/pdfjs-dist';
for(const f of ['pdf.mjs','pdf.worker.mjs'])await copyFile(root+'/legacy/build/'+f,out+'/vendor/'+f);
for(const d of ['cmaps','standard_fonts','wasm','iccs']){try{await access(root+'/'+d);await cp(root+'/'+d,out+'/vendor/'+d,{recursive:true});}catch(e){if(e.code!=='ENOENT')throw e;}}
await copyFile(root+'/LICENSE',out+'/vendor/PDFJS-LICENSE');
console.log('Static build ready in dist. No server functions.');
