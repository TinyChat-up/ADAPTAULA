import type { Metadata } from "next";
import { Logo } from "@/components/ui/logo";
import { LocalStudio } from "@/components/local-adaptation/local-studio";
export const metadata: Metadata = { title: "Adaptar material", description: "Adapta el acceso a tus fichas de forma local, sin IA y sin enviar documentos." };
export default function LocalAdaptPage() {return <><header data-app-chrome className="border-b border-border bg-surface"><div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-5 py-5 sm:px-8"><Logo /><span className="rounded-full border border-border px-3 py-1 text-xs font-medium text-muted-foreground">Modo local</span></div></header><main id="contenido" className="mx-auto w-full max-w-7xl flex-1 px-4 py-8 sm:px-8"><LocalStudio /></main></>;}
