import { MAX_SOURCE_LENGTH } from "./project";

/** PDF.js, text only, on-device. Workers and assets are served by Adaptaula itself. */
export async function extractPdfText(file:File):Promise<string>{
  if(file.size>15_000_000)throw new Error("El PDF supera los 15 MB.");
  const pdfjs=await import("pdfjs-dist");
  pdfjs.GlobalWorkerOptions.workerSrc="/local-pdf/pdf.worker.min.mjs";
  const loading=pdfjs.getDocument({data:new Uint8Array(await file.arrayBuffer()),cMapUrl:"/local-pdf/cmaps/",cMapPacked:true,standardFontDataUrl:"/local-pdf/standard_fonts/",wasmUrl:"/local-pdf/wasm/"});
  try{
    const pdf=await loading.promise;
    if(pdf.numPages>20)throw new Error("El PDF supera las 20 páginas. Divídelo primero.");
    const pages:string[]=[];
    for(let n=1;n<=pdf.numPages;n++){
      const page=await pdf.getPage(n);const content=await page.getTextContent();
      let text="";let lastY:number|undefined;
      for(const item of content.items){if(!("str" in item))continue;const y=item.transform[5];if(typeof y==="number"&&lastY!==undefined&&Math.abs(y-lastY)>3&&!text.endsWith("\n"))text+="\n";if(text&&!/\s$/.test(text)&&item.str)text+=" ";text+=item.str;if(item.hasEOL)text+="\n";lastY=typeof y==="number"?y:undefined;}
      pages.push(text.trim());page.cleanup();
    }
    const result=pages.join("\n\n").trim();
    if(!result)throw new Error("No hay texto seleccionable. Transcribe el material escaneado o usa una versión con texto.");
    if(result.length>MAX_SOURCE_LENGTH)throw new Error("El texto supera el límite. Divide el PDF.");
    return result;
  }finally{await loading.destroy();}
}
export async function readLocalImage(file:File):Promise<string>{
  if(!["image/png","image/jpeg","image/webp"].includes(file.type)||file.size>3_000_000)throw new Error("Selecciona PNG, JPG o WebP de hasta 3 MB.");
  return new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>typeof reader.result==="string"?resolve(reader.result):reject(new Error("Imagen no válida."));reader.onerror=()=>reject(new Error("No se pudo leer la imagen."));reader.readAsDataURL(file);});
}
