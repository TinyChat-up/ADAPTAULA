import { z } from "zod";
import { PresentationSchema, type Presentation } from "@/lib/schemas/adaptation-context";
import { BlockIdSchema, MaterialDocumentSchema, type Block, type MaterialDocument, type ResponseSpec } from "@/lib/schemas/material-document";
import { sheetModel } from "@/lib/render/sheet-model";
import { activityLocations } from "@/lib/editor/selection";
import type { AssetSource, RenderNode } from "@/lib/render/model";

export const MAX_SOURCE_LENGTH = 100000;
export const MAX_BLOCKS = 55;
export const MAX_BLOCK_LENGTH = 3000;
export const LOCAL_CUES = ["none","read","write","circle","match","math","draw"] as const;
export type LocalCue = typeof LOCAL_CUES[number];
export const CUE_LABELS: Record<LocalCue,string> = {none:"Sin icono",read:"Lee",write:"Escribe",circle:"Rodea / marca",match:"Une",math:"Calcula",draw:"Dibuja / colorea"};
export const LOCAL_RESPONSES = ["none","lines","pauta","grid","box"] as const;
export type LocalResponse = typeof LOCAL_RESPONSES[number];
const ImageData = z.string().max(4300000).regex(/^data:image\/(?:png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/);
const LocalBlockSchema = z.object({
  id: BlockIdSchema, kind: z.enum(["context","activity"]), label: z.string().max(20),
  text: z.string().max(MAX_BLOCK_LENGTH), cue: z.enum(LOCAL_CUES),
  response: z.enum(LOCAL_RESPONSES), rows: z.number().int().min(1).max(12), image: ImageData.optional(),
});
export const LocalProjectSchema = z.object({
  version: z.literal(1), source: z.string().max(MAX_SOURCE_LENGTH), title: z.string().max(120),
  stage: z.enum(["primaria","eso","bachillerato"]), subject: z.string().max(80), grade: z.string().max(40),
  identity: z.boolean(), routine: z.boolean(), presentation: PresentationSchema,
  blocks: z.array(LocalBlockSchema).max(MAX_BLOCKS),
}).superRefine((project,ctx)=>{
  if(new Set(project.blocks.map(b=>b.id)).size!==project.blocks.length)ctx.addIssue({code:"custom",path:["blocks"],message:"Identificadores repetidos."});
  if(project.blocks.reduce((n,b)=>n+(b.image?.length??0),0)>16000000)ctx.addIssue({code:"custom",path:["blocks"],message:"Las imágenes ocupan demasiado espacio."});
});
export type LocalBlock = z.infer<typeof LocalBlockSchema>;
export type LocalProject = z.infer<typeof LocalProjectSchema>;
export type LocalPreset = "balanced"|"attention"|"reading"|"writing";
const BASE_PRESENTATION: Presentation = {font_scale:1.15,line_spacing:"relaxed",spacing:"wide",contrast:"normal",decoration:"reduced",max_tasks_per_page:null,color_independent:true,text_alternatives_for_visuals:true,answer_space:"standard"};
export function newProject(): LocalProject {return {version:1,source:"",title:"Mi ficha adaptada",stage:"primaria",subject:"",grade:"",identity:true,routine:false,presentation:{...BASE_PRESENTATION},blocks:[]};}
export function localPreset(preset:LocalPreset):Presentation {
  switch(preset){
    case "attention": return {...BASE_PRESENTATION,max_tasks_per_page:1,decoration:"none"};
    case "reading": return {...BASE_PRESENTATION,font_scale:1.5,line_spacing:"loose",contrast:"high"};
    case "writing": return {...BASE_PRESENTATION,font_scale:1.3,answer_space:"roomy"};
    default:return {...BASE_PRESENTATION};
  }
}
export function detectCue(text:string):LocalCue {
  const t=text.trim().toLocaleLowerCase("es");
  if(/^(lee|leer)\b/.test(t))return "read";
  if(/^(escribe|escribir|copia|redacta|responde|explica|completa)\b/.test(t))return "write";
  if(/^(rodea|marca|señala|subraya|selecciona)\b/.test(t))return "circle";
  if(/^(une|relaciona|empareja)\b/.test(t))return "match";
  if(/^(calcula|resuelve|suma|resta|multiplica|divide)\b/.test(t))return "math";
  if(/^(dibuja|colorea|pinta)\b/.test(t))return "draw";
  return "none";
}
export function makeLocalBlock(id:string,text:string,kind:LocalBlock["kind"]="activity",label=""):LocalBlock {
  const cue=kind==="activity"?detectCue(text):"none";
  const response:LocalResponse=cue==="write"?"lines":cue==="math"?"grid":cue==="draw"?"box":"none";
  return {id,kind,label,text,cue,response,rows:4};
}
const MARKER=/^\s*(?:actividad\s+)?(\d{1,3})[.)]\s+(.+)$/i;
export function parseLocalSource(source:string):LocalBlock[]{
  const text=source.replace(/\r\n?/g,"\n").replace(/\u00a0/g," ").trim();
  if(!text)throw new Error("Introduce el texto del material.");
  if(text.length>MAX_SOURCE_LENGTH)throw new Error("El material es demasiado largo. Divídelo en varias fichas.");
  const parts:Array<{text:string;label:string;kind:LocalBlock["kind"]}>=[];
  if(text.split("\n").some(line=>MARKER.test(line))){
    let current:string[]=[];let label="";let kind:LocalBlock["kind"]="context";
    const flush=()=>{const t=current.join("\n").trim();if(t)parts.push({text:t,label,kind});};
    for(const line of text.split("\n")){const match=line.match(MARKER);if(match){flush();label=match[1]!;current=[match[2]!];kind="activity";}else current.push(line);}
    flush();
  }else{
    // Do not guess whether an unnumbered paragraph is a reading or a question.
    for(const paragraph of text.split(/\n\s*\n/)){if(paragraph.trim())parts.push({text:paragraph.trim(),label:"",kind:"context"});}
  }
  if(parts.length>MAX_BLOCKS||parts.some(p=>p.text.length>MAX_BLOCK_LENGTH))throw new Error("Hay demasiados bloques o uno supera 3.000 caracteres. Divide el material con saltos o fichas más cortas.");
  return parts.map((p,i)=>makeLocalBlock("blk_local"+String(i+1).padStart(4,"0"),p.text,p.kind,p.label));
}
const trace=(origin:"original"|"structure"|"support")=>({origin,source_refs:[],decision_ids:[]});
function responseFor(b:LocalBlock):ResponseSpec{
  switch(b.response){case "lines":case "pauta":return {kind:"lines",lines:b.rows};case "grid":return {kind:"grid",rows:Math.max(3,b.rows)};case "box":return {kind:"box",size:b.rows<=3?"small":b.rows<=7?"medium":"large"};default:return {kind:"none"};}
}
/** The original MaterialDocument contract, not a second renderer. No analysis, provider, or inferred answers. */
export function localDocument(input:unknown):{document:MaterialDocument;assets:Record<string,AssetSource>;requiredVisuals:string[];project:LocalProject}{
  const project=LocalProjectSchema.parse(input);
  if(!project.blocks.length||project.blocks.some(b=>!b.text.trim()))throw new Error("Completa o elimina los bloques vacíos.");
  const blocks:Block[]=[];const assets:Record<string,AssetSource>={};const requiredVisuals:string[]=[];
  blocks.push({id:"blk_localtitle",type:"heading",level:1,text:project.title.trim()||"Mi ficha adaptada",trace:trace("structure")});
  if(project.routine)blocks.push({id:"blk_localroutine",type:"instruction",text:"Lee la consigna. Realiza la actividad. Revisa tu respuesta.",trace:trace("support")});
  let number=0;
  project.blocks.forEach((b,i)=>{
    const visualRef="vis_"+(i+1),imageId="blk_localimage"+(i+1);
    if(b.kind==="activity"){
      number++;blocks.push({id:b.id,type:"activity",label:b.label.trim()||String(number),prompt:b.text.trim(),response:responseFor(b),trace:trace("original"),...(b.image?{resource_block_ids:[imageId]}:{})});
    }else blocks.push({id:b.id,type:"paragraph",text:b.text.trim(),trace:trace("original")});
    if(b.image){assets[visualRef]={src:b.image};requiredVisuals.push(visualRef);blocks.push({id:imageId,type:"image",source:{kind:"original",visual_ref:visualRef},alt_text:"Imagen aportada por el docente",trace:trace("original")});}
  });
  const document=MaterialDocumentSchema.parse({schema_version:1,meta:{title:project.title.trim()||"Mi ficha adaptada",language:"es",stage:project.stage,grade:project.grade.trim()||null,subject:project.subject.trim()||null,topic:null},presentation:project.presentation,admin_fields:project.identity?[{type:"student_name",label:"Nombre"},{type:"date",label:"Fecha"}]:[],pages:[{blocks}],answer_key:[]});
  return {document,assets,requiredVisuals,project};
}
/** CLARO computes the sheet. Cues and writing guides are local display metadata only. */
export function localSheet(input:unknown){
  const {document,assets,requiredVisuals,project}=localDocument(input);
  const built=sheetModel({document,subjectName:project.subject.trim()||null,assets,requiredVisuals,deferred:[]},"student");
  const locations=activityLocations(document,built.model);
  const byKey=new Map(locations.map(l=>[l.key,project.blocks.find(b=>b.id===l.id)]));
  const decorate=(node:RenderNode):RenderNode=>{
    if(node.kind!=="activity")return node;
    const block=byKey.get(node.key);if(!block)return node;
    return {...node,...(block.cue==="none"?{}:{localCue:block.cue}),...(block.response==="pauta"?{localPauta:true as const}:{})};
  };
  return {document,model:{...built.model,pages:built.model.pages.map(p=>({...p,nodes:p.nodes.map(decorate)}))},validation:built.validation};
}
