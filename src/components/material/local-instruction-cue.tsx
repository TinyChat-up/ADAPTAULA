import { CUE_LABELS, type LocalCue } from "@/lib/local-adaptation/project";
export function LocalInstructionCue({cue}:{cue:Exclude<LocalCue,"none">}){
  const paths={read:"M3 5c4-1 7 0 9 2 2-2 5-3 9-2v14c-4-1-7 0-9 2-2-2-5-3-9-2z M12 7v14",write:"m4 20 1-5L16 4l4 4L9 19z M14 6l4 4M4 20l5-1",circle:"M20 12a8 8 0 1 1-16 0 8 8 0 1 1 16 0 M8 12l3 3 5-6",match:"M5 4v3 M19 17v3 M5 17v3 M19 4v3 M7 6l10 12 M7 18 17 6",math:"M5 3h14v18H5z M8 8h8 M8 12h1m6 0h1m-8 5h1m6 0h1",draw:"M20 5c-1-1-3-1-4 0L7 14l3 3 9-9c1-1 2-2 1-3z M7 14c-3 0-4 3-4 6 4 0 7-1 7-3"};
  return <div className="ms-local-cue"><svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path d={paths[cue]} fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"/></svg><span>{CUE_LABELS[cue]}</span></div>;
}
