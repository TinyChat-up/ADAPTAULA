import { createRequire } from "node:module";
import { dirname, join } from "node:path";
import { mkdir, cp, copyFile, access } from "node:fs/promises";
const require=createRequire(import.meta.url);
const root=dirname(require.resolve("pdfjs-dist/package.json"));
const out="public/local-pdf";
await mkdir(out,{recursive:true});
await copyFile(join(root,"build","pdf.worker.min.mjs"),join(out,"pdf.worker.min.mjs"));
for(const name of ["cmaps","standard_fonts","wasm","iccs"]){const source=join(root,name);try{await access(source);}catch(error){if(error.code==="ENOENT")continue;throw error;}await cp(source,join(out,name),{recursive:true});}
await copyFile(join(root,"LICENSE"),join(out,"LICENSE"));
console.log("Recursos PDF locales listos.");
