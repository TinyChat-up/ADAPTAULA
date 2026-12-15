import type { NextConfig } from "next";
import { packageFiles } from "./next.tracing";

/** Files the PDF rasteriser needs at run time that the tracer does not find by itself (checked by `scripts/smoke-raster.mjs`). */
// The package.json too: the rasteriser resolves it at run time to find `standard_fonts/`. From the package's physical directory,
// never through the `node_modules/pdfjs-dist` symlink of pnpm (next.tracing.ts).
const RASTER_FILES = packageFiles("pdfjs-dist", ["package.json", "legacy/build/pdf.worker.mjs", "standard_fonts/**/*"]);

/**
 * Read BY PATH at run time, so the tracer cannot find them: the compressed serverless Chromium the PDF export unpacks to /tmp on
 * first use, and the `browsers.json` that `playwright-core` requires as soon as it loads (without it the route's module fails to
 * load and every PDF is a 500). The sheet's stylesheet and fonts are found by the tracer on its own (listing them again only
 * duplicates entries). All are checked after every build by `scripts/smoke-pdf.mjs`, which also loads both packages from the
 * traced files alone.
 */
const PDF_FILES = [...packageFiles("@sparticuz/chromium", ["bin/*"]), ...packageFiles("playwright-core", ["browsers.json"])];

const nextConfig: NextConfig = {
  // Los E2E arrancan su propio `next dev` con otro directorio de build para no chocar con el servidor de desarrollo del docente/dev.
  distDir: process.env.NEXT_DIST_DIR || ".next",
  // Rasteriser of original pages (src/lib/materials/visuals/raster.ts): a native addon and pdf.js run from node_modules, unbundled.
  serverExternalPackages: ["pdfjs-dist", "@napi-rs/canvas"],
  // Sections that are not built (classes, templates, a help centre) left the navigation, and settings joined «Plan y cuenta»
  // (docs/UX.md § Mapa de rutas). Their old addresses still lead somewhere useful. Temporary (307): they may come back.
  async redirects() {
    return [
      { source: "/app/adaptar", destination: "/adaptar", permanent: false },
      { source: "/app/plantillas", destination: "/app", permanent: false },
      { source: "/app/ayuda", destination: "/como-funciona", permanent: false },
      { source: "/app/clases/:path*", destination: "/app/alumnos", permanent: false },
      { source: "/app/configuracion/:path*", destination: "/app/uso", permanent: false },
    ];
  },
  outputFileTracingIncludes: {
    // Keys are picomatch globs of the route path (a literal `[id]` would be a character class): one `*` per dynamic segment.
    // `scripts/smoke-raster.mjs` checks after every build that both traces really contain these files.
    "/api/materials/*/pages/*": RASTER_FILES,
    "/api/materials/*/visuals/*": RASTER_FILES,
    // Generating a sheet locates and crops the original's figures in the same request (and in the cron recovery): without these
    // files every page read failed there with `extraction_failed`.
    "/api/adaptations/*/run": RASTER_FILES,
    "/api/adaptations/*/visuals/*": RASTER_FILES,
    "/api/cron/adaptations": RASTER_FILES,
    "/api/adaptations/*/pdf": [...PDF_FILES, ...RASTER_FILES],
    // The analysis records its readiness report from the original's text layer (shadow mode): without these files it degrades to
    // «could not be computed», but it is checked like the rest so that a missing trace is seen at build time.
    "/api/materials/*/analysis/run": RASTER_FILES,
    "/api/cron/materials": RASTER_FILES,
  },
};

export default nextConfig;
