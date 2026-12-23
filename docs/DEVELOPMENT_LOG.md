# Registro de desarrollo

## 2026-12-23 · App de iPhone

- Rama `claude/app-iphone` desde `main` (`af64210`). App nativa en `ios/`, independiente de la web: SwiftUI, Vision y Foundation Models, sin servidor ni dependencias. Decisiones y límites en [ios/README.md](../ios/README.md).
- La app parte de apoyos por diagnóstico, a petición del responsable. Se pueden combinar, el modelo recibe la necesidad y no el diagnóstico, y el PDF no imprime ninguno de los dos.
- CI nueva `.github/workflows/ios.yml`: compila en Release sin firmar y pasa pruebas en simulador. `vercel.json` desactiva el despliegue de esta rama.
- Simulado: las pruebas de pantalla usan un modelo fijo. Pendiente: calidad real del modelo de Apple en un iPhone compatible, firma y publicación.
- El resultado enseña las páginas reales del PDF y se toca cada parte sobre ellas. Pictogramas Mulberry (CC BY-SA 4.0) con diccionario español, sin IA. ARASAAC se descarta porque su licencia no permite el uso comercial.
- Prueba en ordenador de Gemma 4 E2B con fichas sintéticas: reescribe bien con peticiones cortas y un ejemplo dentro. Falla al escribir ejemplos resueltos, al calcular y al inventar frases falsas. Por eso los ejemplos están escritos a mano, en los problemas no hay preguntas de elegir y las peticiones viven en `PromptedTextModel`, comunes a cualquier modelo.
- TEL, pictogramas de instrucciones y contenidos por ciclo del currículo de Primaria (`Curriculum`). Las cifras de los problemas no se bajan solas: se avisa.
- El responsable elige Gemma 4 E2B como única IA en iPhone y Android. Sustituye a Foundation Models: `GemmaTextModel` con LiteRT-LM 0.21.0 y `ModelDownload`, que baja el modelo (2,6 GB, solo wifi, versión fija, SHA-256) la primera vez.
- App de Android nueva en `android/`: Kotlin y Compose, con las mismas reglas, peticiones y pictogramas. CI en `.github/workflows/android.yml`. Decisiones en [android/README.md](../android/README.md).
- Probado con Gemma de verdad en un emulador de Android y en un simulador de iPhone: descarga completa con SHA-256 y dos fichas adaptadas en cada uno. En Android, 26 y 28 s; en iPhone, 131 s la primera, con la carga, y 14 s la segunda. Un enunciado cambiaba lo que se pide («elementos necesarios» pasó a «cosas importantes»): ahora se descarta, se reintenta una vez y, si falla, queda el original. Se repite con `[gemma]` en el mensaje del commit. Sin validar: un móvil real (memoria, tiempo y calidad).
- El gestor de descargas de Android entregó mal el archivo en una de tres pruebas. Se sustituye por WorkManager y `Transfer`, con reanudación y un solo escritor. Dos descargas completas correctas después del cambio.
- Las dos apps se copian al repositorio privado `adaptaula-app`, a petición del responsable. Textos de tiendas, privacidad y guía en `tienda/`.
- Sin cambios en la web, Supabase, Stripe ni modelos de pago.
- Siguiente acción: instalar la app en un móvil real, descargar Gemma y valorar fichas reales sin datos de alumnado.

## 2026-11-22 · Revisión de la PR #122 · Rediseño comprobable

- Se retira la excepción para la resta. Los sinónimos y la separación en pasos pueden facilitar la lectura de la misma actividad, pero por sí solos no constituyen una recreación.
- La regresión de Lengua solo permite conservar toda la consigna en la recreación cuando se verifica un cambio de metodología. El caso acotado usa tarjetas y un tablero con las palabras y categorías que ya daba el original. Conserva la obligación de usar todas las palabras y deja su clasificación al alumno. Una copia, un tablero con categorías distintas o materiales ajenos a la actividad siguen bloqueados.
- La equivalencia semántica continúa pendiente. El incidente de producción sigue sin poder reproducirse con los códigos disponibles.

## 2026-11-22 · Hacer magia · Rechazos de consignas en recreación

- Rama `codex/corregir-rechazos-recreacion` desde `main` en `e44b1c4` (PR #121). Los códigos aportados corresponden a rechazo del verificador y agotamiento de la reparación. El estado externo `planner_schema` cubre también planes con esquema válido que no superan ese control.
- Regresiones sintéticas reproducidas antes de cambiar el código. La selección omitía los pasos impresos y podía aceptar una cifra incidental o contradictoria. El cálculo de similitud podía confundir una oración de datos que debía copiarse con una consigna copiada.
- El verificador reconoce cantidades exactas en instrucciones de selección y comprueba su coherencia con la clave. La excepción inicial para una resta se retiró en la revisión de la PR #122, descrita arriba. La revisión de equivalencia sigue pendiente.
- Ante estos errores se conserva la actividad para la única reparación disponible. La respuesta de reparación debe conservar los identificadores, objetivos y operaciones previos. Los trabajos nuevos usan el prompt v8 y los anteriores mantienen la versión fijada. El director V4 conserva su implementación.
- Pasaron 161 pruebas focalizadas de unidad e integración, 4 de PDF, typecheck y privacidad. Lint mantuvo un aviso preexistente. GitHub devolvió `Forbidden` en la consulta de PR abiertas.
- Los registros sin texto no permiten asignar los falsos positivos a las actividades de producción. La adaptación del incidente no se ha reproducido con material privado ni con una llamada de pago.

## 2026-11-22 · Análisis V4 solo para workspaces piloto

- Rama `claude/analisis-v4-workspace-piloto` desde `main` (`65dd48c`, con #120).
- `AI_ANALYSIS_V4_WORKSPACES`, vacío por defecto, selecciona v4 para los análisis nuevos de esos workspaces. V3 sigue siendo el predeterminado.
- `getAnalysisRuntime(workspaceId)`, `activeAnalyzer(workspaceId)` y `ANALYSIS_PROMPT_VERSION(workspaceId)` comparten la decisión. Así la caché nunca mezcla versiones y el registro guarda la versión real.
- `inWorkspaceList` pasa a `src/lib/config/workspace-list.ts`; `engine.ts` lo reexporta.
- Pruebas focalizadas: `tests/unit/analysis-v4-workspace.test.ts` (2). Pasan también las de análisis, el puente, la ruta, el entorno y las fronteras. Typecheck, lint y privacidad correctos. No se ha ejecutado la suite completa.
- Revisión de la PR #121: el trabajador respeta la versión fijada al encolar, aunque la configuración cambie después. Un trabajo sin versión sigue la configuración actual. Una versión que no se puede cumplir se bloquea antes de llamar a la IA (`bad_request`, sin reintento). Prueba focalizada: `tests/unit/analysis-job-pinned-version.test.ts` (4).
- No se ha activado ni llamado a ningún modelo. No hay migraciones.

## 2026-11-22 · Puente entre la aplicación y el director pedagógico

- Rama `claude/puente-director-hacer-magia` desde `main` (`74641a5`, con #119). [Comprobaciones y lo que falta](RECREATION.md#puente-con-la-aplicación--vista-previa-del-director).
- `directedSheet()` construye la ficha del director para una adaptación existente. Usa el análisis V4 de la adaptación, el original verificado por hash, el perfil sin cambios y el alcance por ficha. Sin modelo, sin persistencia y sin cuota.
- Ruta de vista previa `GET /api/adaptations/[id]/director-pdf`: solo profesorado y solo los workspaces de `DIRECTOR_PREVIEW_WORKSPACES`, vacío por defecto.
- El piloto funciona sin planificador cuando no hay sustituciones (enlaces = decisiones del director). Una sustitución o una imagen nueva se bloquean con su motivo.
- Pruebas focalizadas:
  - `tests/unit/directed-bridge.test.ts` (3): bloqueos del análisis, el workspace, lo curricular, el original, el perfil y la sustitución sin planificador;
  - `tests/pdf/directed-bridge.test.ts` (1): PDF real del recorrido con datos de aplicación.
- Además pasaron las del piloto, las de fronteras y las de entorno (36). Typecheck, lint de lo tocado y privacidad correctos. No se ha ejecutado la suite completa.
- Hacer magia, el analizador V3 predeterminado, las migraciones y producción no cambian.

## 2026-11-21 · Motor pedagógico 2.0, Fase 4.1 · Consignas claras y apoyos concretos

- Rama `claude/fase-4-1-consignas-apoyos` desde `main` (`f9b9eed`). Solo cambia el piloto del director. Hacer magia en producción no cambia. [Criterios](RECREATION.md#consignas-claras-y-apoyos-concretos--fase-41).
- Se resaltan las condiciones literales de cómo responder, nunca los datos. «Antes de entregar» sustituye al cuadro genérico «Orientación». El espacio se ajusta a la producción exigida, con un mínimo de 8 líneas para argumentar o redactar.
- Pruebas focalizadas, según la nueva metodología:
  - en `tests/unit/directed-recreation.test.ts` se adaptó una y se añadieron dos (espacio y comprobación final; ni datos ni decisiones del alumno resaltados);
  - en `tests/pdf/directed-recreation.test.ts` se añadió una y se ajustó la existente, que ya no espera «Orientación».
  - Pasan las 11 de unidad y las 3 de PDF del archivo.
- Typecheck correcto. Lint de los archivos tocados sin avisos. No se ha ejecutado la suite completa.
- Se revisaron a ojo las tres páginas del PDF de ejemplo en `.pdf-smoke/directed-fase-4-1/`.
- Fallo previo conocido, no relacionado: `pdf-preview-route.test.ts`.
- Revisión de la PR #119:
  - La orientación que no puede fabricarse sin añadir información se declara en la traza y en `checks.supports: "partial"`, en lugar de darse por aplicada.
  - La negrita del original se conserva literalmente al resaltar y al verificar.
  - Una prueba focalizada por caso. Pasan las 13 de unidad y las 3 de PDF del archivo. Typecheck y lint de los archivos tocados correctos.

## 2026-11-21 · Motor pedagógico 2.0, Fase 3B · Integración aislada del director

- Rama independiente desde `41fbc29`, con #117 integrada. [Recorrido y comprobaciones](RECREATION.md#integración-aislada-del-director--fase-3b).
- Las candidatas pasan por el planificador de recreación con correspondencia uno a uno y huellas. El ensamblador literal mantiene las actividades conservadas. La sustitución admitida usa el verificador y el compilador existentes. Un bloqueo devuelve sus motivos sin fabricar una ficha parcial.
- El recorrido técnico imprime con `sheetModel()`, CLARO y Chromium. Se comprobaron las condiciones de respuesta, los recursos, las etiquetas y cifras de un gráfico y la presencia de una imagen fijada. La revisión semántica queda pendiente incluso si se valida el PDF.
- Pasaron 167 pruebas focalizadas de unidad e integración y 106 pruebas de PDF. La comprobación de renderizador único y los dos nuevos casos PDF se verificaron también en el código final. Typecheck y privacidad aprobados. Lint con un aviso preexistente. El build completó con fuentes simuladas debido al bloqueo de Google Fonts.
- El fallo de `pdf-preview-route.test.ts` se reproduce en el árbol de `main`. El mock espera cuatro argumentos y recibe un quinto argumento opcional con valor `undefined`. La prueba aislada de borrado de cuenta pasó al repetirla con tiempo suficiente para inicializar PGlite.
- V3 sigue siendo el analizador predeterminado. La Fase 3B se ejecuta solo con análisis y planificación simulados. Hacer magia y la lectura de adaptaciones históricas siguen su ruta habitual.

## 2026-11-21 · Motor pedagógico 2.0, Fase 3A · Director pedagógico

- Desde `main` con la PR #116 integrada. `directPedagogy()` usa el análisis V4, el perfil por asignatura y la autorización por ficha. Devuelve una decisión por actividad y las obligaciones del original que protege. La sustitución se examina como propuesta y queda sujeta a verificación sobre la actividad fabricada.
- Los ensayos sintéticos cubren lectura, planificación, escritura, visuales, registro de ESO, incertidumbre, autorización y conservación de operaciones. Pasaron 92 pruebas focalizadas. La ejecución general obtuvo 2672 aprobadas, 18 omitidas, 1 pendiente y 1 fallo. Se reprodujo ese fallo en el árbol de `main`, en la aserción de argumentos de `pdf-preview-route.test.ts`.
- Typecheck, control de privacidad y rasterizado superados. Pasaron las 104 pruebas de PDF real y la comprobación de la traza. Lint general con un aviso preexistente. El build normal no pudo descargar Google Fonts y completó con fuentes simuladas.
- Hacer magia mantiene su recorrido y V3 sigue siendo el analizador predeterminado. [Contrato y conexión prevista en 3B](RECREATION.md#director-pedagógico--fase-3a).

## 2026-11-21 · Motor pedagógico 2.0, Fase 2 · Comprensión del original

- El analizador v4 guarda objetivos, operaciones, decisiones, datos, recursos, evaluación y condiciones por actividad. Las citas se contrastan con la transcripción y se enlazan a la actividad o a un recurso suyo. Las afirmaciones sin respaldo quedan pendientes. V4 se selecciona expresamente y el valor por defecto sigue siendo v3.
- El almacenamiento y la lectura histórica se mantienen sobre los contratos existentes. [Pipeline de IA](AI_PIPELINE.md#comprensión-pedagógica-por-actividad--motor-pedagógico-20-fase-2) documenta los límites de la evidencia y cómo consumir el contrato en la Fase 3.
- Pasaron 346 pruebas de unidad e integración, typecheck y el control de privacidad. Lint aprobó con un aviso anterior. El build normal no pudo descargar Google Fonts en este entorno. El mismo build completó con fuentes simuladas en local.

## 2026-11-21 · Fase 1 · Aprendizajes en el resumen pedagógico

- El resumen del editor agrupa los aprendizajes por asignatura y muestra los cuatro estados de autonomía. Las entradas históricas de `knows` se mantienen como «Sin valorar». Lo que queda por reforzar tiene su propia etiqueta. Con más de cuatro entradas, la lista aparece en un desplegable.
- Los enunciados se pasan solo al resumen del editor. La proyección general que usa la selección de perfil conserva sus campos. Pasaron ocho pruebas focalizadas y typecheck. Lint de los archivos tocados sin avisos. Entrega en la rama de la PR #115.

## 2026-11-21 · Fase 1 · E2E del alta directa y descarga de PDF

- Playwright en Chromium local, con PGlite y proveedores simulados. Pasaron 18 casos en escritorio y 18 en móvil. Incluyen alta y edición, autonomía, apoyos de un clic, V1, duplicación, permisos, límites Free, protección ante actualizaciones obsoletas, accesibilidad y reflujo.
- La primera ejecución detectó una aserción desactualizada en `profiles.spec.ts`. La prueba ahora comprueba que el resumen aparece tras añadir apoyos. Se repitió el archivo completo en ambos tamaños.
- Incluye un caso de Hacer magia en cada tamaño con creación del perfil desde el material, selección automática y descarga de un PDF comprobado con Chromium. Next.js usó fuentes de reserva por el bloqueo de Inter y Outfit en Google Fonts.

## 2026-11-21 · Fase 1 · Alta de perfiles más directa

- En `ProfileForm` y `ProfileBasics`, «Crear perfil» aparece junto a alias, etapa y curso. Los aprendizajes, apoyos, fortalezas y formas de responder se abren según se necesiten. El resumen aparece al añadir información relevante.
- `StartingPointCards` aplica cada propuesta con un clic al crear. El docente puede deshacer el último cambio. La edición conserva la aplicación por lotes, la sustitución confirmada y la personalización detallada.
- Typecheck, 45 pruebas unitarias de perfiles, renderizado aislado y control de privacidad superados. Lint con el aviso previo en `analysis-run-auth.test.ts`. Se actualizaron los selectores de E2E existentes para el nuevo recorrido. E2E sin ejecutar por petición del fundador. Entrega en la misma rama de la Fase 1 para revisión.

## 2026-11-21 · Motor pedagógico 2.0, Fase 1 · Perfil del alumno

- Base `48e945f` de `main`, que integra #114. Implementación en `codex/fase-1-perfil-pedagogico`. GitHub rechazó la consulta de PR por API.
- El formulario permite guardar solo alias, etapa y curso. En la misma pantalla se pueden añadir aprendizajes y aspectos por reforzar por asignatura, indicar autonomía, combinar apoyos, registrar fortalezas y barreras y marcar «Respuestas breves con apoyos». Se conservan los ajustes avanzados y las opciones que existían.
- Extensión opcional de V3 en el JSON actual. Se mantiene la compatibilidad V1–V3, los roles y las revisiones del registro. El contrato por asignatura queda en servidor. Se comprobó con servicios simulados que los campos nuevos quedan fuera de la entrada del planificador y que añadirlos a V3 conserva su plan. [ADR-061](ARCHITECTURE.md#adr-061--aprendizajes-por-asignatura-y-autonomía-en-el-perfil-v3-2026-11-21).
- Pasaron 100 pruebas focalizadas de unidad y PGlite y las 10 E2E de `profile-learning.spec.ts` repartidas entre escritorio y móvil. Cubren creación mínima, guardado y reapertura, autonomía, V1, duplicación, conflicto entre pestañas, permisos, teclado, Axe y reflujo a 320 px con fuente del 200 %. Typecheck y privacidad superados. Lint registró un aviso anterior. El build quedó bloqueado por la descarga de Inter y Outfit. Playwright usó las fuentes de reserva y servicios simulados.
- Queda pendiente la revisión de esta entrega. La fase siguiente conectará el análisis de actividades. La adaptación curricular sigue fuera de este cambio y conserva su prueba pendiente.

## 2026-11-21 · Cierre de la Fase 0 · Entrega y calidad pedagógica

- La consulta de estado lee el estado pedagógico de la versión recreada exacta con los permisos del usuario. En el panel de resultado y la vista docente se distinguen PDF disponible, controles superados y comprobaciones pendientes. La pantalla de recreación conserva el estado y el mensaje de las versiones ya guardadas.
- Las advertencias públicas de recreación se contrastan con un catálogo fijo. El aviso de flechas conserva su significado y el texto libre histórico recibe una explicación genérica. Se mantienen las comprobaciones del piloto y las observaciones del motor clásico. Calificar una respuesta abierta se trata como evaluación posterior del trabajo del alumno.
- La experiencia autónoma, las decisiones docentes excepcionales y el alcance de «Respuestas breves con apoyos» constan en [RECREATION.md](RECREATION.md#experiencia-definitiva-de-hacer-magia) y ADR-060. Siguiente fase tras revisar esta entrega: perfil pedagógico sencillo.
- En local pasaron 261 pruebas focalizadas, 4 pruebas PDF con Chromium y una E2E de los estados del motor clásico en escritorio, con datos ficticios y fuentes de reserva. Pasaron typecheck, privacidad y control de secretos. Lint registró un aviso previo en `analysis-run-auth.test.ts`. El build siguió bloqueado por la descarga de Inter y Outfit. GitHub rechazó la consulta de PR por API. Rama `codex/fase-0-verificacion-pedagogica`.

## 2026-11-21 · Motor pedagógico 2.0, Fase 0 · Estado de la verificación

- Reproducción en local con un plan sintético de una resta. La solución calculada era correcta, el razonamiento seguía pendiente y la versión se guardaba como `ready`. Una segunda regresión mostró que la consulta de estado omitía el informe guardado sobre la versión recreada.
- En `recreation/verify.ts`, `recreation/record.ts` y `adaptation/recreation/stages.ts`, los motivos de revisión se trasladan a la versión y al informe. Los avisos indican actividades y bloques. El servicio de estado lee el informe de la versión entregada dentro de los permisos habituales. Las respuestas abiertas conservan sus criterios de corrección privados. Los recursos imprescindibles ausentes siguen impidiendo la entrega.
- Verificación local con proveedores simulados. Pasaron 144 pruebas focalizadas, incluidas persistencia, permisos, lectura de la versión histórica y separación de claves. Pasaron cuatro pruebas PDF con Chromium, typecheck y controles de privacidad y secretos. Lint terminó con un aviso previo en `analysis-run-auth.test.ts`.
- Suite de unidad y BD: 2642 pruebas pasaron, 18 omitidas, una pendiente y un fallo en `pdf-preview-route.test.ts:30`. Reproducido por separado sobre el commit base `654ae19`: el espía recibe un argumento opcional adicional con valor `undefined`. El build queda pendiente en un entorno que pueda descargar Inter y Outfit de Google Fonts. E2E sin ejecutar.
- Alcance: rama `codex/fase-0-verificacion-pedagogica`, sin migraciones. La revisión semántica sigue pendiente. La continuidad y las condiciones de avance de las fases 1–6 están en [RECREATION.md](RECREATION.md). Siguiente paso: revisión de esta entrega.

## 2026-11-19 · Evidencia de relaciones y esquemas impresos en PDF (seguimiento de ADR-059)

- **Evidencia de las relaciones.** Antes bastaba con que la cita nombrara los dos extremos. Ahora tienen que estar en una misma oración afirmativa y unidos por algo más que una enumeración. La dirección y el significado de la flecha no se demuestran: se avisa (`diagram_relation_reading_unverified`), queda pendiente de revisión docente y la procedencia lo dice. El prompt v7 publicado no cambia: el mensaje de reparación explica el motivo exacto.
- **PDF real.** Una ficha con cadena larga, cadena corta, ciclo, jerarquía y cuatro grupos, impresa con el motor Chromium del producto, sin IA. El PDF destapó cuatro defectos que el HTML no mostraba, ya corregidos:
  - cajas de grupos partidas entre líneas;
  - palabras cortadas en columnas estrechas;
  - flechas → que no apuntaban a la caja siguiente al saltar de línea (ahora en columna, con ↓);
  - jerarquía con el padre repetido sobre cada hijo (ahora es un árbol).
- **Pruebas.** 6 unitarias nuevas, entre ellas las negativas: frase negativa, enumeración, oraciones distintas, ausencia y dirección no demostrada. Además, `tests/pdf/diagrams.test.ts` comprueba:
  - PDF válido y sin red;
  - cada esquema, entero en una página;
  - flechas legibles en el texto del PDF;
  - sin cajas partidas ni desbordes;
  - cada flecha entre su caja y la siguiente.
  
  Suite unitaria completa: solo falla `pdf-preview-route`, que ya fallaba en `main`.

## 2026-11-19 · Esquemas nuevos diseñados por Claude y dibujados por código (ADR-059)

- **Fallo de referencia.** La adaptación `60ff69f8…` falló en la planificación (`planner_schema`, `scheme_not_designed` en `ra_4`, 2 llamadas). El plan rechazado no se conserva (por diseño), así que se ha reproducido con un caso sintético.
- **Causa raíz.** El contrato v6 solo admitía esquemas copiados de una imagen del original. Además, el saneado borraba en silencio el esquema que no cumplía y la reparación pedía algo imposible.
- **Cambios.**
  - Contrato `diagrams` y planificador v7, usado en las adaptaciones nuevas.
  - Herramienta de dibujo `diagram` (cadena, ciclo, jerarquía y grupos).
  - Verificación por evidencia citada, asociación por identificadores y saneado sin descartes silenciosos en v7.
  - Compilador, auditoría de fidelidad y procedencia.
  - v1–v6 sin cambios.
- **Pruebas locales sin API.** `tests/unit/recreation-diagrams.test.ts` (15):
  - el fallo de v6 reproducido y su resolución en v7, en una sola llamada;
  - la actividad 4 con SU esquema dibujado por código y presente en el HTML que se imprime;
  - relaciones inventadas, formas inválidas y pistas, rechazadas;
  - asociación sin adivinar e intercambio de esquemas detectado;
  - ejemplos de Lengua (jerarquía) y Matemáticas (fracciones equivalentes).
- **Pendiente de validar en producción.** Ninguna generación real con v7.

## 2026-11-19 · Selección de recursos por correspondencia y auditoría por identidad (ADR-058)

- **Cambios.** `relations.ts` (esquema que corresponde a cada actividad, sin adivinar); `compile.ts` expone `links`; `fidelity.ts` verifica identidad de imágenes, esquemas y materiales; saneado v6+ sin adjuntar peticiones libres.
- **Pruebas locales sin API.** 7 nuevas con dos esquemas y actividades con recursos distintos (selección, ambigüedad, recurso intercambiado, rótulos de otro esquema, materiales intercambiados); área completa: 126.

## 2026-11-19 · Fidelidad entre el plan de Claude y el PDF (ADR-057)

- **Cambios.** Cantidades necesarias conservadas o declaradas como limitación; relaciones exactas siempre dibujadas o fallo previo; políticas congeladas por versión (v5 intacta); auditoría de fidelidad plan↔documentos; notas de traducción persistidas en el registro de la imagen.
- **Pruebas locales sin API.** `tests/unit/recreation-fidelity.test.ts` (11) y el área completa (118), fronteras, entorno y base de datos.

## 2026-11-19 · Agente de adaptación: herramientas que se adaptan al plan (ADR-056)

- **Cambios.** Registro y enrutado de herramientas (`tools.ts`); traducción del encargo a OpenAI; validador que distingue idea inválida de límite de herramienta; `custom_resources`; planificador v6; firmas de respuesta normalizadas en la comprobación de pistas.
- **Pruebas locales sin API.** `tests/unit/recreation-tools.test.ts` (11) y las del área, fronteras, entorno y base de datos.
- **Pendiente.** Componentes reutilizables: grupo con cantidad exacta, formatos de respuesta adicionales con solucionador, fabricantes de recursos personalizados.

## 2026-11-19 · `/demo/recreacion` ya no hace que Turbopack rastree el proyecto

- **Causa.** La página construía rutas con `process.cwd()` y una variable de entorno y leía ficheros con `fs`: Turbopack no podía acotar qué ficheros usa y trazaba todo el repositorio para el paquete de producción.
- **Cambios.** Sin `fs` ni rutas en tiempo de ejecución: los datos de la demostración (`src/app/demo/recreacion/data/`: línea, versión sin respuestas e imágenes en base64) se importan de forma estática y solo en desarrollo con `ADAPTAULA_DEMO=1` (`NODE_ENV` se resuelve al compilar: el paquete de producción ni los incluye). `ADAPTAULA_DEMO_DIR` se sustituye por `pnpm demo:recreacion <carpeta de evals/results/recreation>`, que copia esa ejecución a los datos estáticos.
- **Comprobaciones.** `pnpm build` sin avisos; sin los datos de la demostración en los paquetes de producción; registro de demostración regenerado y su prueba estable (los identificadores del almacén simulado ya no dependen del orden de llegada de las imágenes concurrentes). Sin llamadas de IA ni cambios en el motor, Claude, OpenAI ni el PDF.

## 2026-11-19 · Causa del fallo de «Hacer magia» v5 y coordinación del motor (ADR-055)

- **Causa demostrada.** `generated_assets.need_key` solo admite `(vis|dec|act)_N`: todas las imágenes aprobadas por la recreación se perdían al guardarse (3 PNG en Storage, 0 filas); el error se reintentaba pagando de nuevo y el brief redundante de Claude terminó fallando su esquema.
- **Cambios.** Clave conforme; brief construido desde el plan (sin llamada); comprobación previa de encargos y del tope de imágenes; `store_failed` explícito; causa técnica en el error y en el registro.
- **Pruebas.** Typecheck y lint; sin llamadas de pago.

## 2026-11-19 · Imágenes nuevas como apoyo pedagógico (ADR-054)

- **Cambios.** Planificador v5; sin reutilización de imágenes del original ni localizador en la recreación; peticiones imprescindibles si la actividad pide observarlas; sin reformular una imagen ausente (ficha incompleta); recursos no diseñados devueltos a Claude; deduplicación de peticiones idénticas; función y conceptos en el brief; hasta 5 peticiones por plan (tope de imágenes sin cambios).
- **Pruebas.** Sin ejecutar (por indicación): typecheck y lint.
- **Pendiente.** Validar con proveedores reales; regenerar el registro de demostración.

## 2026-11-19 · Recursos por actividad y orden de recuperación (PR #105)

- **Cambios.** Cada actividad apunta solo a SUS recursos; recuperación en orden original → OpenAI → esquema por código → reformulación mínima (solo frases que señalan) → incompleta. Opción A conectada en producción. Aviso de materiales por actividad. Originales visibles en pantalla.
- **Pruebas.** Solo typecheck y lint, por indicación; el registro de demostración queda por regenerar.
- **Siguiente.** Validar con una ficha real y, después, el estudio de costes.

## 2026-11-19 · Auditoría de «Hacer magia» y correcciones P0

- **Hallazgo.** OpenAI sí se llama (2 renders reales); la revisión las rechazó con un criterio excesivo y la ficha se entregó citando una imagen, flechas y tarjetas que no tenía. [Auditoría](qa/auditoria-recreacion/README.md).
- **Cambios.** `references.ts` (referencias a recursos inexistentes), `image_review` v2, `recreation_planner` v4, aviso a los materiales, arreglo de fronteras cliente/servidor. Sin migraciones ni despliegue.
- **Pendiente.** Opción A (originales localizados), esquema de flechas con el análisis real, validación con proveedores reales.

## 2026-11-18 · «Hacer magia» operativo con el motor de recreación (corrección de `planner_schema`)

- **Causa (ai_runs de producción).** Claude devolvía planes que cumplían el contrato, pero el verificador los rechazaba enteros por fallos mecánicos (referencias, columnas del tablero, operaciones, nivel del objetivo, una línea de la explicación) y la reparación pagada reproducía otros: dos llamadas y `planner_schema`.
- **Cambios.** `src/lib/recreation/repair.ts`: saneado determinista antes de verificar y rescate que elimina solo las actividades defectuosas si todos los objetivos y operaciones siguen trabajados (sin relajar comprobaciones esenciales, sin llamadas). `recreation_planner` v3 (enfoque automático/lúdico/estructurado, gamificación solo con función, exactitud). Selector «Enfoque de la adaptación». Una ficha incompleta no se entrega; un fallo definitivo devuelve la unidad (migración 038, aplicada). `HACER_MAGIA_ENGINE` por defecto `on`.
- **Pruebas.** Typecheck, lint, build y las pruebas focalizadas del motor y de cuotas. Sin E2E ni llamadas de pago: la generación real queda por validar con la primera ficha.

## 2026-11-18 · «Hacer magia» con el motor de recreación

- **Cambios.** Indicador `HACER_MAGIA_ENGINE`; motor fijado al crear; etapas de planificación y generación de la recreación (`src/lib/adaptation/recreation/`); migración 037 local; lector con RLS y pantalla de la ficha recreada en `/app/adaptaciones/[id]`; PDF de materiales (`?documento=materiales`); tarjeta de creación con un solo camino cuando está activo; imágenes de tarjetas en paralelo (3).
- **Pruebas.** Solo typecheck; no se ejecutaron suites por indicación. `tests/db/magic-recreation.test.ts` (14 casos) pasó antes de la pantalla.
- **Riesgos.** Sin validar con modelos reales ni E2E; límite de 300 s por etapa; coste por adaptación hasta ~1,8 $ de tope.
- **Siguiente.** Aplicar 037 con autorización, ejecutar `pnpm check` y E2E, probar en Preview con `pilot`.

## 2026-11-18 — PR #101 (cont.): respuestas solo en el servidor, revisión, tarjetas ilustradas, versiones y evaluación real preparada

Sobre la misma rama `claude/recreacion-plataforma`. ADR-052.

**Corregido:**
- la propuesta exponía `answer_key` a los miembros; ahora se separa en línea, versión visible (CHECK sin respuestas) e interno (solo servidor);
- un material sin comprobar se mostraba como listo; ahora tiene el estado «revisión», con un aviso sin respuestas;
- el motor de impresión no fijaba las imágenes de las tarjetas;
- no se podían recuperar versiones ni había idempotencia.

**Añadido:**
- tarjetas ilustradas (`for_cards`), con reutilización de ilustraciones aprobadas;
- restaurar versión;
- reserva y devolución de cupo;
- guion `pnpm eval:recreation` con bloqueos y libro de gasto (no ejecutado; ensayo 0 $ correcto).

**Pruebas:** BD 8 de acceso directo; plataforma 12; recorrido 8; verificador 24; evaluación 9; PDF 4; demostración 1.

**Pendiente:**
- autorización de la prueba real (techo ≈ 1,63 $, propuesta `--max-usd 2`);
- aplicar la migración;
- conexión a la base de datos.

[Informe](qa/recreacion-plataforma/README.md).

## 2026-11-18 — Recreación en la plataforma: explicación en pantalla, generar una vez, sin solucionarios

Rama `claude/recreacion-plataforma` sobre la PR #100. ADR-051.

- **Contrato:**
  - `explanation` (qué, por qué, cómo), redactada en la misma llamada y validada (sin respuestas ni diagnósticos, motivos ligados a necesidades);
  - `visual_style` común;
  - `sorting_board` ligado a su clasificación.
- **Piloto del estanque:** 7 actividades (antes 9), ilustración de contexto al inicio, tarjetas y tablero en una página.
- **Persistencia y vista:**
  - `RecreationRecord` y `MemoryRecreationStore`;
  - `loadRecreationView` sin acceso a IA;
  - `createRecreation` y `regenerateRecreation` con permisos, cupo, presupuesto, confirmación y versiones.
- **Pantalla:** `RecreationScreen` dentro de `AppShell`, más la demostración `/demo/recreacion` (solo con `ADAPTAULA_DEMO=1`).
- **Ya no se producen** la guía ni la clave en PDF.

**Pruebas:** 9 de plataforma (consultar 100 veces = 0 llamadas nuevas; regenerar controlado), 24 del verificador, 8 del recorrido, 1 del registro de demostración y 4 PDF. Capturas de escritorio y móvil.

**Pendiente:**
- aplicar la migración propuesta (con autorización);
- ruta `/app/recreaciones/[id]` con base de datos;
- evaluación real (peor caso 1,72 $).

[Informe](qa/recreacion-plataforma/README.md).

## 2026-11-18 — Recreación: colaboración Claude + OpenAI (simulada) y verificadores honestos

Rama `claude/recreacion-colaboracion` sobre `claude/recreacion-pedagogica` (PR #99). ADR-050.

- **Verificadores:** cifras respaldadas por su cita; secuencias por su base; `anchored` como «sin comprobar»; equivalencia por objetivo con el razonamiento siempre pendiente; pistas cruzadas parafraseadas y relaciones reveladas.
- **Planificador:** sobre `callStructured`, con tope de gasto y una reparación.
- **Recursos visuales:** decisión A/B/C con el pipeline existente `illustrate()`.
- **Materiales:** tarjetas recortables (`cut_cards`) y guía breve + clave y revisión con procedencia.
- **Recorrido completo simulado** (`MockProvider` con respuestas fijas y `MockImageProvider`).

**Pruebas:** 30 unitarias y 4 PDF nuevas; suites de unidad 2.021, BD 515 y PDF 100, correctas.

**Simulado:** plan, brief, revisión e imagen. **Sin llamadas de pago.**

**Pendiente:**
- autorización de la evaluación real (peor caso 2,58 $ para 6 recorridos);
- tabla o fila anfitriona para conectar con `generated_assets`, la cuota y `ai_runs`;
- revisor semántico sobre la ficha recreada.

[Informe](qa/recreacion-pedagogica/README.md).

## 2026-11-18 — Motor de recreación pedagógica: diseño y piloto aislado del estanque

Rama `claude/recreacion-pedagogica` desde `main` `ae1ba94`, independiente de las PR #97 y #98.

- **Implementado:**
  - contrato `recreation_plan@v1`;
  - verificador: alcance, objetivos y operaciones mínimas, citas literales, soluciones deterministas, pistas y novedad;
  - compilador a ficha del alumno y guía docente (`MaterialDocument`);
  - entrada minimizada y prompt `recreation_planner` v1 (no ejecutado);
  - piloto del estanque con 10 actividades nuevas, de selección, relación, orden, V/F, cálculo y respuesta breve, y el esquema `flow` desde datos.
- **Simulado:** el plan del piloto, escrito a mano con el contrato del modelo.
- **Probado:** 15 unitarias y 2 PDF; PDF de ejemplo en `docs/qa/recreacion-pedagogica/`.

La revisión página a página detectó y corrigió pistas cruzadas entre actividades que el verificador no puede ver. No se cambia «Hacer magia», ni se usan migraciones, IA de pago, merge ni despliegue.

- **Pendiente:**
  - evaluación del planificador con un modelo, con presupuesto autorizado;
  - revisor semántico sobre la ficha recreada;
  - conexión a versiones, cuotas y la interfaz;
  - hoja de recortables.

[Informe](qa/recreacion-pedagogica/README.md).

## 2026-11-13 — Cierre del perfil V3 en acceso y metodología

Rama limpia desde `651d130`: recuperados `b3fc2fc`, `4708703` y `c213b50f`, sin cambios del corpus ni hoja ciega. Reproducidos y corregidos el formato oral no declarado y los grupos de más de seis dimensiones; la nueva lógica de generación se limita a contextos con ámbito pedagógico, preservando el comportamiento histórico. Batería local 2.506 correctas, 18 omitidas y 1 pendiente; 74 focalizadas correctas, typecheck y lint sin errores (un aviso previo). Modelos simulados; sin E2E, IA de pago, migraciones remotas ni despliegues. La equivalencia semántica requiere revisión docente. [QA](qa/perfil-v3-hacer-magia/README.md).

## 2026-11-13 — Perfil V3 conectado a «Hacer magia»: adaptación de acceso o metodológica por ficha

- Sobre la rama de Codex `codex/perfil-v3-hacer-magia` (contrato conservado y ampliado en `pedagogical-scope.ts`). Sin migraciones, E2E ni llamadas de pago. [QA](qa/perfil-v3-hacer-magia/README.md).
- **Qué cambia.** Elección por ficha (acceso / metodológica) en la tarjeta de creación; `context.pedagogy` y tres resoluciones nuevas en `conflicts` (que el planificador v2 ya obedece); invariante de alcance de acceso; alternativa de respuesta según el perfil en `automatic-resolution`; un cambio de espacio de respuesta ya no se envía al generador; la curricular se rechaza en el servidor.
- **Privacidad.** El texto declarado, el nivel de referencia y las otras áreas no salen del servidor (probado).
- **Pruebas.** Casos A (lectura, acceso) y B (escritura, metodológica) de extremo a extremo con servicios simulados; curricular 5.º→3.º documentada como pendiente.
- **Pendiente.** Texto declarado hacia el planificador (versión nueva + cribado); autorización y transformación curricular; ejecutores de unir, completar y ordenar.

## 2026-11-13 — Perfil V3 y Hacer magia: contrato preparatorio

Base `651d130` (#94). Se añade selección exacta de área y verificación local de una autorización propuesta por objetivos y huella, sin habilitarla en el producto. La elección por ficha, la persistencia, la privacidad del texto libre, la transformación curricular y las pruebas A/B/C siguen pendientes. 43 pruebas unitarias focalizadas, typecheck y lint focalizado correctos. [Detalle](qa/perfil-v3-hacer-magia/README.md).

## 2026-11-13 — Perfil pedagógico: primera entrega

- Perfil V3 opcional por área, nivel orientativo sin inferencia, dos apartados de aprendizajes y preferencias de respuesta y adaptación; información nueva excluida del planificador y no equivale a autorización curricular.
- Se reutilizan fortalezas, barreras y tarjetas; V1/V2 conservados. La migración 036 permite V3 e impide que clientes antiguos degraden el perfil. Sin cambios en adaptaciones históricas.
- Pruebas focalizadas y de BD local; sin E2E, llamadas de pago, migraciones remotas ni despliegue. [Contrato, privacidad y despliegue](qa/perfil-pedagogico-v3/README.md).

## 2026-11-13 — Presupuesto: distinguir progreso parcial de ausencia de progreso

- La copia recuperada estaba limpia en `11ab50e`, sin procesos de pruebas/Claude ni cambios locales. `main` remoto estaba en `8ec2c23`; la corrección antigua de presupuesto ya estaba integrada. No se ha recuperado trabajo sin confirmar de la sesión interrumpida ni el artefacto real del estanque.
- Regresión PGlite primero: el primer apoyo excede el presupuesto, la reparación lo reduce pero sigue fuera de tolerancia; la firma anterior considera idéntico el fallo y se detiene en dos generaciones. Con la corrección se permite la tercera únicamente si el artefacto de reparación enlaza al anterior y **todas** las decisiones afectadas se han acortado, con el mismo presupuesto y tolerancia. Si falta evidencia o se mantiene/empeora el recuento, se conserva la parada. No se cambian presupuestos ni el máximo de tres generaciones; no se omiten auditorías, cobertura, protección de glosarios ni revisión posterior.
- Pruebas locales: PGlite reparación/revisor semántico **39/39**; unidad de glosario, auditoría y revisor **66/66**; otras pruebas focalizadas de recuperación **21/21** (con solapamiento); typecheck y lint focalizado correctos. Generadores simulados; sin E2E ni IA de pago. No se prueba la ficha real ni se garantiza que el modelo real acorte adecuadamente o preserve todo significado; si los controles fallan, se mantiene la parada honesta.
- Rama independiente sin migraciones, merge ni despliegue. La API de GitHub respondió `Forbidden` al consultar PR; comprobar publicación antes de darla por creada. Próximo paso: revisar esta corrección y, cuando se autorice, ensayar con la ficha real sin exceder los límites de coste.
## 2026-11-13 — Etapa 2.3: hoja ciega del corpus, datos históricos reales y propuesta de evaluación

- Solo documentación y herramientas de evaluación (`evals/support-semantic`, `docs/qa/etapa-2-3-semantica`, pruebas); sin cambios de lógica, sin migraciones, sin llamadas de pago, sin escritura en Supabase. `REVIEWER_V2_MODE=off` y `SUPPORT_SUBSTITUTION_MODE=dry_run`.
- **Datos históricos (lectura de solo lectura, solo recuentos).** No hay 40 documentos comparables: hay **11** con revisión de IA de v1 y documento guardados (7 materiales, 3 workspaces; **9** del workspace del piloto), 57 apoyos (máx. 8 por documento), los 11 `approved_with_warnings` (v1 nunca bloqueó). Referencia de coste: 0,0694 $ por adaptación entregada (revisión 0,0195; generación 0,0227, 3 de 11 regeneraron).
- **Hoja ciega** de los 27 apoyos sin ninguna etiqueta previa (ni motivo, ni juicio esperado, ni origen), mezclada con semilla fija; clave aparte sin etiquetas. Las etiquetas distinguen `human`, `human_ai_assisted` (un revisor, no dos) y `ai` (no es una etiqueta). Se retiran `corpus-revision.md/.json` (mostraban las etiquetas provisionales).
- **Estadística proporcional a la muestra** (`score.ts`): corpus exploratorio (15 legítimos, 8 que hacen la competencia): 0 falsos positivos solo acota la tasa por debajo del 18 %; 29 casos sin fallo acotan ≤ 10 %, 59 ≤ 5 %. Exigencias por escalón (piloto/por defecto), saltos confirmado→legítimo, cambios de entregabilidad y coste por adaptación entregada. Sustituye a los umbrales anteriores (≥ 40, ≥ 10, Wilson 0,85), que la muestra no permitía sostener.
- **Diseño (no implementado)** de una sola regeneración semántica y retirada determinista de un apoyo confirmado, con parada honesta si una necesidad esencial queda sin cubrir (`diseno-retirada-semantica.md`).
- **Pendiente.** Etiquetado humano; decisiones del diseño; evaluación pequeña (≈ 1 $, tope 3 $) solo con autorización expresa.

## 2026-11-13 — Etapa 2.3: revisión semántica de los apoyos (`pedagogical_reviewer@v2`), instalada y apagada

- Rama `claude/zealous-shannon-k7w4v4` desde `main` (`fcd7741`, con #90). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago (revisor, generador y planificador simulados). `SUPPORT_SUBSTITUTION_MODE` sigue en `dry_run`; no se tocó ninguna variable de Production. [QA](qa/etapa-2-3-semantica/README.md), ADR-048.
- **Cambios.** `prompts/pedagogical-reviewer/v2.ts` (v1 intacto); contrato `ReviewerFindingsV2` con `support_judgments` (≤ 12) y saneado limitado a errores formales (`reviewer-findings.ts`); contexto v2 con unidades, qué evalúa cada actividad y señales de la 2.1 (`review-context.ts`); política del servidor `support-semantic.ts` (confirmado / sospecha / legítimo / sin juzgar, selección determinista con más de 12 apoyos, restricciones fijas, banderas para la 2.2, estado de las necesidades); `REVIEWER_V2_MODE` (`off` por defecto | `shadow` | `on`, `env.server-schema.ts`, `.env.example`, `versions.ts` → v2 solo si se pide al crear la adaptación); orquestador: claves de artefacto propias para el v2, fusión solo en `on`, conexión con `attemptCorrection`/`planRepair`.
- **Decisiones del usuario aplicadas.** Corpus de 27 apoyos reales con etiquetas **provisionales** (a revisar por una persona con criterio pedagógico y de PT, no verdad de referencia) con competencia, motivo y necesidad; analogías como sospecha (solo confirmadas si demuestran resolver un ítem o sustituir la operación); `off`/`shadow`/`on`, `off` por defecto y nada activado en Production.
- **Ajustes obligatorios.** Límite de 8 → 12 juicios con criterio determinista y registro de lo no evaluado (nunca PASS); fallos de esquema/ids inventados/juicios ausentes nunca son aprobaciones y se conserva el reintento acotado de la #85; combinaciones de ambos interruptores probadas (shadow no repara; `dry_run` no sustituye en silencio; `on` + `on` sustituye una vez); coste máximo calculado (una sola llamada por revisión, 6 como máximo por adaptación, ≈ +0,11 $ en el peor caso, +0,007 $ típico: estimación a medir en shadow).
- **Pruebas.** `tests/unit/support-semantic.test.ts` (49) y `tests/db/support-semantic.test.ts` (23, PGlite con migraciones reales) con revisor simulado y los casos de estanque, célula, fracciones, números primos y seres vivos; la prueba de v1 (huella SHA-256) sigue verde.
- **Corrección tras la revisión de la PR #91.** `shadow` **no es transparente**: con una sola llamada v2, sus hallazgos generales (edad, tono, apoyos funcionales) se fusionan como siempre y pueden diferir de los de v1; una prueba con hallazgos generales distintos lo demuestra (un FAIL general que v1 no emitió hace que `shadow` no entregue donde `off` entrega). Lo que sí garantiza: los juicios semánticos no tienen consecuencias. Documentado (QA «Qué garantiza `shadow`»), marcado en el registro (`general_findings: "v2_call"`) y presentada la alternativa de dos llamadas (v1 decide, v2 mide; +0,026 $ por revisión) **sin implementarla: requiere autorización**.
- **Pendiente real (no probado).** La precisión y la consistencia del **modelo** real: nada de esto la mide. Siguiente acción: etiquetado definitivo del corpus, evaluación con el modelo real (autorización de gasto), `shadow` acotado y solo entonces decidir `on`.

## 2026-11-13 — PR #90: cuatro ajustes tras la revisión (interruptor, ediciones, cobertura, ensayo por defecto)

- **Interruptor efectivo.** La restricción previa (evidencia C) se llamaba desde `resolveAutomatically` sin mirar el interruptor. Pasa a `applySupportGuard`, al final de las resoluciones automáticas y por modo: `off` = comportamiento anterior; `dry_run` = la revisión no cambia y se anota qué haría; `on` = la añade (sin pisar restricciones, sobre los apoyos que la decisión llevará tras la variante segura de V2.2). Pruebas de extremo a extremo (revisión, lo que recibe el generador y registro) en los tres modos.
- **Ediciones previas.** `planRepair` sustituía la entrada entera de la revisión: ahora conserva acción, formato de respuesta, intensidad, nota, `support_requests`, motivo y todas las restricciones, y solo cambia los apoyos (si las seis restricciones no dejan sitio, no se sustituye). «Ya sustituida» se lee de los artefactos. Pruebas con una decisión editada y con la variante segura de una resolución autónoma de V2.2.
- **Cobertura real.** `coverageOf`: `same_activity` / `reachable_resource` / `presentation` / `none`; otra actividad con la misma dimensión no cubre nada (antes bastaba para necesidades medias y bajas). Resultado verificado en la ficha final: `applied` solo si el apoyo está en el documento y sirve todas las necesidades (`partial`, `not_generated`, `flagged`, `omitted`, `uncovered` si no).
- **Despliegue gradual.** `SUPPORT_SUBSTITUTION_MODE` por defecto `dry_run` (también el valor si falta la dependencia); `on` solo por activación explícita. Ciclos y costes acotados tras reinicios y reanudaciones: probado.
- Sin E2E, llamadas de pago ni migraciones.

## 2026-11-12 — Etapa 2.2: sustitución funcional de apoyos que revelan la respuesta

- Rama `claude/zealous-shannon-k7w4v4` desde `main` (`ba7c116`, #86–#89). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago. [QA](qa/etapa-2-2-sustitucion/README.md).
- **Qué.** Solo evidencia A (parte de la respuesta literal y fiable) o un rechazo `would_reveal_answer` provocan acción: reparación y **una** sustitución por un apoyo que sirva las mismas necesidades (vocabulario secundario, pregunta guía, recordatorio del procedimiento, ejemplo de otro ámbito; elegido por actividad y perfil, sin secuencia fija). B (estructural) viaja solo si ya se repara; C (léxica) es una restricción previa; ninguna añade llamadas.
- **Cobertura.** Nunca se editan `target`, `dimensions` ni `preserves`; un apoyo omitido o no generado no figura como aplicado (`elsewhere`/`none`); una necesidad esencial sin cobertura es la parada honesta de siempre.
- **Ciclos.** Dentro de las 3 generaciones: peor caso 1.ª → restricción → sustitución en la 3.ª; probado que no hay cuarta. Interruptor `SUPPORT_SUBSTITUTION_MODE` (`on`/`dry_run`/`off`).
- **Trazabilidad.** `support_resolution` (códigos e ids; `semantic_review: pending_2_3`) y su resultado verificado.
- **Pendiente.** Etapa 2.3 (revisor semántico); la analogía de la membrana no es literal.

## 2026-11-12 — Etapa 2.1: la auditoría de apoyos y la seguridad de evaluación, en un solo sitio (`support_audit@v2`)

- Rama `claude/zealous-shannon-k7w4v4` desde `main` (`18fa6d4`, con #86–#88). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago. [Medición y detalle](qa/bloque1-apoyos/README.md).
- **Medición (etapa 1).** 22 adaptaciones reales, solo lectura: el detector v1 acertaba en 2 de 5 casos relevantes; no veía que el ejemplo «→ Núcleo» daba la respuesta de un apartado; los dígitos sueltos daban falsos avisos; ya existía una protección bloqueante estrecha (`supportsDefiningEvaluatedConcepts`).
- **Cambio.** `assessment-safety.ts` es ahora el único sitio: conserva la protección bloqueante intacta y añade hallazgos que **solo avisan** (respuesta por apartados, ejemplo que resuelve un ítem, relación equivalente, datos completos de la tarea, componente asignado a su categoría, concepto evaluado), más lo legítimo registrado como `cleared` (tarjeta de criterio, coincidencia). Evidencias en `support-evidence.ts`; números y fracciones completos y reducidos. Decisión 1 aplicada: criterio para aplicar = válido; entregar concepto, clasificación o resultado = no.
- **Pruebas.** `support-safety-real-cases.test.ts` (20) y `support-audit.test.ts` (10) con los casos reales; la prueba de base de datos comprueba el registro v2. Solo `defines_listed_categories` bloquea.
- **Pendiente.** 2.2 (sustitución funcional: vocabulario secundario, preguntas guía, recordatorios del procedimiento, elegidos por actividad, aprendizaje y perfil) y 2.3 (revisor semántico sin llamada extra); la analogía de la membrana no es léxica.

## 2026-11-12 — Bloque 1: auditoría de apoyos que realizan el razonamiento del alumno (modo sombra)

- Rama `claude/zealous-shannon-k7w4v4` reiniciada desde `main` (`7912530`, con #86 y #87 integradas). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago. [QA](qa/bloque1-apoyos/README.md).
- **Qué.** `support_audit@v1` (`support-audit.ts`): determinista, sobre campos estructurados; avisa de glosarios o ideas clave que definen el concepto que evalúa una actividad que pide explicar, de ejemplos con los datos de la propia tarea y de apoyos con la respuesta. Se guarda en `deterministic_review.support_audit` (códigos e ids, `low_need_only`), fuera de la huella y con `try/catch`: **no bloquea, no cambia la ficha, no se muestra ni obliga al docente a nada**.
- **Pruebas.** `tests/unit/support-audit.test.ts` (10) con el glosario de 3a del estanque; caso en la canalización real en `tests/db/magic-never-review.test.ts`.
- **Límites.** Léxica (raíces de 5 letras): puede dar falsos avisos y no ve paráfrasis ni resolución indirecta. Siguiente: medir precisión, prevención en el plan para necesidades bajas y ámbito semántico del revisor (`pedagogical_reviewer@v2`).

## 2026-11-11 — Informe de preparación del análisis (paso 1, modo sombra)

- Rama `feature/informe-preparacion-analisis`, independiente de la PR #85 (revisor). Sin migraciones, sin llamadas a modelos, sin despliegue, sin E2E.
- Informe determinista en `materials.analysis_meta.readiness` (códigos, ids, estados y recuentos; esquema estricto, sin texto libre): capa de texto del PDF, fidelidad del análisis frente a lo que el original imprime, referencias, pistas de recuperación visual. **Solo registra: no bloquea ni cambia nada.** Un PDF escaneado es un hecho, no un veredicto.
- Compatibilidad de `analysis_meta` verificada (campo opcional y tolerante; caché y huellas intactas). Detalle, consultas de medición y pendientes: `docs/qa/informe-preparacion-analisis/README.md`.
- Pendiente: paso 2 (localización y verificación visual al terminar el análisis) y comprobación de viabilidad según el perfil.

## 2026-11-11 — Bloque 2 de calidad pedagógica: orden, proximidad, duplicación y paginación por ejercicios (estanque)

- Rama `claude/zealous-shannon-k7w4v4` sobre `main` (`d4bf153`). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago. [QA y diagnóstico](qa/bloque2-estanque/README.md).
- **Origen verificado de cada síntoma** (análisis y plan almacenados de la adaptación `60bc9629…`): `dec_8` (documento, `add_support`) iba al principio porque solo `extend` iba al final; `ctt_2` («Lee el texto con atención») es el título de su sección pero su id lo ordenaba tras la lectura `ctt_1`; `ctt_3` y `ctt_5` (tipo `other`) no se reubicaban y el análisis los copió también en `act_2.context` y `act_7.context`; `taskGroups` contaba partes de ejercicio como tareas sueltas.
- **Cambios** (`document.ts`, `task-groups.ts`, `render/model.ts`): encabezado o instrucción idéntico al título de su sección lidera la sección; `other` e `instruction` enlazados viajan con su actividad y el ejemplo resuelto va antes que esos datos (antes de una definición o fórmula, no); duplicación solo si es **idéntica** y verificada (no lectura, enlazada, misma página, sin `remove`): el texto se conserva y su copia en el contexto no se imprime; la lista de comprobación de documento con `self_check` cierra la ficha; cuotas por ejercicio (`groupedTaskQuotas`/`activityQuotas`), igual que `taskGroups` si no hay partes. Mismo ensamblado para el planificador actual y V2.2.
- **Pruebas.** `tests/unit/pond-order.test.ts` (24; plan v2 y v3 dan el mismo documento), `tests/pdf/pond-layout.test.ts` (16, PDF real con posición de cada línea: orden, adyacencia, sin duplicados, sin cortes, sin superposiciones, sin páginas vacías, tipografía y líneas sin reducir). Sin la corrección fallan 19 y 10. Ajustadas dos pruebas previas que fijaban el comportamiento anterior (texto suelto enlazado a una actividad; orden de ejemplo respecto a un texto explicativo, que se conserva). `pnpm test` 173 archivos / 2282 pruebas; `typecheck`, `lint` (solo el aviso previo de `analysis-run-auth.test.ts`), `build`, `smoke:raster`, `smoke:pdf` (20/96), secretos y privacidad: correctos.
- **Coste declarado.** Con 3 tareas por página y dos ejercicios de dos partes, la página lógica 2 del original pasa de dos a tres (antes partía 4a/4b); sin reducir tipografía ni espacio.
- **Pendiente (no abordado).** Bloque 1 (apoyos que resuelven la operación evaluada: aviso interno primero); espacio de respuesta (act. 2 sola en una hoja); valoración del valor de las imágenes; checks de severidad; validar en producción repitiendo el estanque tras desplegar.

## 2026-11-11 — Diagnóstico del estanque tras la PR #84: `reviewer_schema` y una re-petición acotada

- **Adaptación `8b7f5c69…` (producción, commit `bbcefa4`).** Planificador v2 (no V2.2; política de contexto 3 = código de la #84); plan sin avisos (el falso `needs_conflict` desapareció); **la política visual reconstruyó el esquema** (`attempts: locate, reconstruct, reconstruct_flow` → figura `flow` con las cuatro etiquetas: `corroborateFlow` se ejecutó y corroboró el PDF real en producción); revisión determinista `approved_with_warnings`; **falló la revisión IA**: respuesta de 842 tokens que no cumple el contrato JSON estricto (`reviewer_schema`, no reintentable). No es `visual_unavailable`. La versión 1 de la ficha quedó guardada sin revisión.
- **Causa.** La revisión se pide como JSON libre contra un contrato estricto (`delivery: "prompted"`, `.strict()`, `reason` ≤ 160); el rechazo se descartaba sin registrar el motivo y no se reintentaba (2 de 15 revisiones históricas, 24-oct y 11-nov). El campo exacto que incumplió no es recuperable: no se guarda la respuesta.
- **Cambio mínimo.** El rechazo guarda sus rutas y reglas (sin contenido); una respuesta malformada se vuelve a pedir **una** vez (llamada `repair`, registrada en `ai_runs`); la segunda falla como antes. Pruebas: `tests/db/reviewer-reask.test.ts`, `tests/unit/reviewer-rejection-detail.test.ts`.

## 2026-11-11 — «Hacer magia» autónomo: el estanque, conflictos, retenciones de V2.2 y perfil como centro

- Rama `feature/hacer-magia-autonomo` sobre `feature/agente-v22-activacion-workspace` (PR #83). Sin migraciones, sin despliegue, sin E2E, sin llamadas de pago.
- **Diagnóstico** (solo lectura de Supabase): la adaptación del estanque usó el planificador **anterior (v2)**, no V2.2. Parada `visual_unavailable` por un esquema de recuadros y flechas sin familia dibujable; avisos «Dos ayudas podrían contradecirse» = falso positivo del validador. Detalle y trazabilidad: `docs/qa/hacer-magia-autonomo/README.md`.
- **Cambios:** figura `flow` que solo se redibuja con evidencia del original (flechas como glifos de la capa de texto con su sentido, etiquetas —también partidas en líneas— y cajas dibujadas; probado con el PDF real del estanque; el texto y la descripción del análisis no son dos testigos); `needs_conflict` solo ante una violación real; resolución autónoma de decisiones retenidas por V2.2 (`autonomous-resolution.ts`) con comprobación de que conservar el original no deja una necesidad alta sin cubrir PARA ESA ACTIVIDAD (`reaches`; si la deja, parada honesta; misma corrección en `resolveAutomatically` y `losesCoverage`); política de contexto 3 (las fortalezas solo desempatan); justificaciones por decisión; 4 fortalezas nuevas.
- **Pruebas:** `tests/unit/hacer-magia-autonomo.test.ts` (23), más actualizadas las que fijaban el comportamiento anterior.
- Pendiente de validar en producción: repetir la ficha del estanque tras el despliegue. Pendiente de construir: `adaptation_planner@v4` evaluado, pantalla de consulta de decisiones, ampliación del perfil.

## 2026-11-11 — Integración final de V2.2 en `main` (PR única) y activación preparada

- **Migraciones y reglas ya aplicadas en Supabase `jidhormdauthfbpxxydt` (implementado y comprobado).** Historial de 35 migraciones (034 `agent_rules` y 035 `pilot_spend_ledger` incluidas); esquema remoto = migraciones 001–035 objeto a objeto; reversión de la 035 en `docs/qa/migraciones-034-035/reversion-035.sql`. Las 56 reglas están en `agent-rules/v2.2/` (bucket privado, sin política de lectura): rutas, tamaños y ETag iguales a los de la copia verificada por SHA-256. La verificación SHA-256 desde el servidor (`upload.ts --verify-remote`) la ejecuta el propietario.
- **Hallazgo.** Las PR #79–#82 estaban apiladas y se fusionaron en cascada: `main` solo recibió la #79. Esta PR incorpora `feature/agente-v22-activacion-workspace` (que contiene #80–#82) tras fusionar `main` en ella.
- **Workspace del piloto.** El UUID antiguo era el id de usuario de otra cuenta, no un workspace. El workspace verificado por usuario → membresía es `344d6bfc-7c4e-41ea-a9f6-84088edb4502` (propietario con último acceso el 2026-11-11, plan Max).
- **Imágenes.** `FLAG_AI_IMAGES_ENABLED` no se toca: el medidor de gasto solo existe para el workspace del piloto y solo allí se rechazan las imágenes de pago.
- Pendiente de validar en producción: despliegue en ACME con `FLAG_PLANNER_V3_PILOT=false`, comprobación del planificador actual, variables del piloto y primeras adaptaciones V2.2 desde la interfaz. Sin E2E ni llamadas de pago.

## 2026-11-10 — V2.2 sobre la plataforma desplegada, solo para un workspace (sin desplegar)

- Rama `feature/agente-v22-activacion-workspace` sobre #81. Sin migraciones aplicadas, sin merge, sin despliegues, sin llamadas de pago, sin E2E, sin tocar datos.
- **Fase A (Vercel).** Se desactivó la creación de Preview del proyecto (`previewDeploymentsDisabled`). Producción sin cambios (200 en portada, login y precios); variables de Production intactas. Los ocho Preview existentes siguen tras Vercel Authentication (302 al acceso de Vercel). **Sus variables no se pueden cambiar**: llevan las de producción. Pendiente de decisión: retirarlos o rotar las claves.
- **Código.** ADR-047: puerta `production-pilot`, gasto por workspace, mensaje de pausa, confirmaciones verificadas en servidor, avisos de #79 tras generar, contrato V3 tolerante y caché de las reglas estables.
- **Esquema.** `migration_history` vacío con tablas existentes: 001–033 presentes por sus objetos; 034 y 035 sin aplicar. No se ha reparado el historial (ver guía).

## 2026-11-06 — Piloto de V3 desde la interfaz: puerta, selector, versiones fijadas, libro de gasto e informe

- Rama `feature/agente-v22-piloto-interfaz` sobre `feature/agente-v22-planificador-v3` (PR #80), PR sin merge. Sin llamadas de pago, sin despliegues, sin migraciones remotas, sin reglas subidas, sin imágenes. **E2E no ejecutadas por indicación.**
- **Staging (solo lectura, 2026-11-06).** Un único proyecto Supabase de Adaptaula, en pausa; ningún staging. En Vercel, `NEXT_PUBLIC_SUPABASE_URL`, `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY`, `SUPABASE_SECRET_KEY` y `ANTHROPIC_API_KEY` son compartidas por Producción y Preview. Cada push a las ramas de #79 y #80 crea un Preview automático. Conclusión: **staging no es independiente**; hay que crearlo antes del piloto. `vercel.json` desactiva el despliegue automático de la rama nueva, para que abrirla no despliegue nada.
- **C1 · Puerta** (`v22/pilot-gate.ts`, `lib/pilots/backend.ts`). Exige flag, modo `local`/`staging`, entorno distinto de producción, workspace autorizado, backend exacto, origen de reglas y presupuesto. Reutiliza la comprobación del piloto de imágenes, sin cambiar su comportamiento.
- **C2 · Selector** (`planner-choice-field.tsx`). Solo en el workspace autorizado. El servidor lo vuelve a comprobar y lo rechaza (`forbidden`) antes de crear adaptación, reserva o trabajo.
- **C3 · Versiones.** `PLANNER_V3_PILOT` (v3, salida 12.000) y `pipeline_versions.rules` (versión y huella del paquete). `frozenRules` detiene la etapa si las reglas cargadas no son las fijadas. El pipeline general sigue en v2; la versión activa, en v1.
- **C4/C5 · Orquestador.**
  - `checkPlanDraft(3)` aplica las mismas correcciones y referencias que v2, y después `normalizePlanV3`.
  - El borrador guarda las reglas y precedentes usados (huellas e identificadores); la validación del plan guarda las declaraciones.
  - «Hacer magia» rechaza lo retenido y se detiene en la revisión del plan.
  - En la revisión, lo retenido empieza sin marcar, con motivo y pregunta; «Lo que queda en tus manos» muestra preguntas y barreras.
  - `ai_runs.rules_sha256` se registra.
  - El simulado de v3 queda conectado, para probar en local sin coste.
- **C7 · Libro de gasto** (`ai/spend.ts`, `ai/spend-ledger.ts`, migración 035). Cada petición HTTP de pago a Anthropic, fallback incluido, se cuenta con el endpoint gratuito y reserva su cota antes de enviarse:
  - admisión serializada por campaña;
  - lo pendiente o retenido cuenta entero;
  - el SDK no reintenta;
  - las imágenes de pago se rechazan;
  - se ignora en producción.

  `pilot-lib` reutiliza la misma cota.
- **C6 · Informe.** `ai_cost_report` y `ai_spend_summary` (solo `service_role`). `ai/cost-report.ts` agrupa por adaptación y fase, con el análisis aparte por material. `pnpm pilot:report` es de solo lectura, se niega con otro backend y escribe CSV/JSON en la carpeta privada; `--decisions` añade el registro de decisiones recalculado con la ficha generada.
- **C9 · Documentación.** ADR-046 (y nota en ADR-045), guía `qa/piloto-v22-interfaz` (estado de staging, pasos 🔒, perfiles ficticios, procedimiento, presupuesto, desactivación), plantilla de valoración (MD y CSV) y bancos y particiones. CLAUDE.md: el libro de gasto se añade a los usos permitidos de la clave de servicio.
- **Pruebas.**
  - `pnpm test`: 168 archivos, 2.211 correctas y 18 omitidas, sin fallos. Nuevas: `planner-v3-pilot` (unidad, 12), `planner-v3-pilot` (BD, 4), `pilot-spend-ledger` (BD, 4). Actualizada: `adaptation-planner-v3`.
  - Typecheck correcto; lint sin errores (el aviso previo).
  - Build, `smoke:raster`, `smoke:pdf`, `check:secrets` y `check:privacy` correctos.
- **Riesgos.**
  - Esquema v3 y tope de salida sin probar con el modelo real.
  - El recuento es una estimación: el margen no es una garantía matemática, y el límite de la consola es la segunda barrera.
  - Variables generales compartidas entre Preview y Producción.
- Siguiente acción: decidir la creación del proyecto Supabase de staging y la separación de variables en Vercel. Después, los pasos 🔒 de la guía, en orden.

## 2026-11-04 — Agente V2.2: garantías de gasto del piloto y compatibilidad con las ilustraciones

- Rama `feature/agente-v22-planificador-v3` (PR #80, sin merge). v3 inactiva. Sin llamadas a la API (ni siquiera al recuento), sin migraciones remotas, sin imágenes. **E2E no ejecutadas por indicación.**
- **Presupuesto.** Las estimaciones por caracteres y por página quedan como comprobación previa sin red; ya no autorizan una llamada.
  - `AnthropicProvider.countInputTokens` usa el endpoint oficial de recuento (gratuito; documentado como estimación «que puede diferir en una pequeña cantidad») con exactamente los parámetros de la llamada.
  - Antes de cada llamada de pago se reserva (recuento × 1,10 + 1.000 tokens) cobrado como escritura de caché, más `max_tokens`, contra el 80 % del presupuesto. El uso real liquida; error, uso desconocido o coste mayor conservan la reserva y detienen.
- **Llamadas no contabilizadas** (las tres se cierran en el piloto; el comportamiento por defecto de la aplicación no cambia):
  - los reintentos del SDK (por defecto 2: `maxRetries: 0` en el piloto);
  - el respaldo nativo → prompted de las salidas estructuradas (`promptedFallback: false` y modo fijo por salida);
  - las reparaciones y regeneraciones (`singleCall`).

  Un cliente medido registra cada petición.
- **Comando.** `--count-tokens` (solo recuento) y `--yes` (pago). La parte de red está en `pilot-run.ts`, probada con transporte falso.
- **Ilustraciones (solo análisis).** v3 puede pedir un apoyo visual por el flujo existente, y el consentimiento, el plan Max, la cuota, el límite por adaptación, el techo de 0,50 $ y la revisión se aplican dentro del servicio. Conexiones pendientes, documentadas en AGENTE_V22 (V1–V7):
  - el contrato no permite pedir una ilustración de forma explícita;
  - un apoyo esencial dependería de una imagen generada (DEC-013);
  - el brief y la revisión de la imagen no reciben la finalidad ni las preguntas de pista;
  - la escena de contexto la decide la política y no el planificador;
  - el registro no muestra el resultado visual.
- Pruebas:
  - focalizadas: 11 archivos, 242 correctas y 3 omitidas (necesitan la copia privada);
  - nueva `pilot-guarantees` (11);
  - typecheck correcto; lint sin errores (el aviso previo);
  - build y `check:privacy` correctos;
  - E2E y la suite completa no ejecutadas por indicación (solo pruebas focalizadas).
- Siguiente acción: autorizar o no la ejecución única del piloto con `--yes` (MAT-007, perfil A, 1 USD; límite seguro de 0,80 $).

## 2026-11-04 — Agente V2.2: selección de precedentes, salidas estructuradas y piloto acotado

- Rama `feature/agente-v22-planificador-v3` (PR #80, sin merge). v3 sigue inactiva. Sin llamadas a la API, sin subir las reglas a Supabase, sin migraciones remotas. **E2E no ejecutadas por indicación.**
- **Selección de precedentes.**
  - Los recursos posibles se derivan de necesidades activas → estrategias → recursos (`RESOURCES_BY_STRATEGY`).
  - E y R se envían con recurso general o habilitado; A y P, si son generales o tocan un recurso habilitado; los casos de control, solo sin necesidades.
  - Con las reglas reales:

    | Perfil | Casos | Bloque de reglas (tokens) |
    |---|---|---|
    | A | 43 → 30 | 61.700 → 51.400 (−17 %) |
    | B | 42 → 37 | −6 % |
    | C | 40 → 19 | −28 % |

  - El peor caso por llamada baja poco (0,46 → 0,42–0,45 $) porque lo domina la salida máxima.
- **Hueco cerrado.** El validador no exige que la estrategia sirva a la dimensión citada. En v3, una decisión así queda retenida (`strategy_not_for_need`), y el prompt v3 lo indica (huella actualizada; no se había usado en ninguna llamada).
- **Cobertura demostrada.**
  - `precedent-coverage.test.ts`: por construcción, en CI.
  - Con el índice real, en local: ningún excluido toca un recurso utilizable y ningún E/R utilizable falta.
- **Salidas estructuradas.**
  - Límites leídos en la documentación oficial.
  - `structured-limits.ts`: el esquema exacto de v3 tiene 11 opcionales (límite 24), 1 unión (límite 16) y ningún problema.
  - v3 pasa a entrega `auto`, con respaldo al prompt.
  - La compilación de la gramática solo se demuestra con una llamada real.
- **Piloto.**
  - `pnpm eval:adaptation:pilot`: análisis más planificador v3, una llamada cada uno, con cota previa y recalculada.
  - Sin `--yes` no llama; el material debe estar fuera del repositorio o en una carpeta ignorada.
  - MAT-007 (2 páginas, CC BY-SA 4.0 España) con el perfil A: **≤ 0,7647 $ ≈ 0,68 €**. Calculado con el comando sin `--yes` y sin clave.
- Pruebas:
  - `pnpm test`: 164 archivos, 2.179 correctas y 18 omitidas (las que necesitan la copia privada);
  - con la copia privada, 44/44 de reglas, v3 y cobertura;
  - typecheck correcto; lint sin errores (el aviso previo);
  - build, `check:privacy` y `check:secrets` correctos;
  - E2E y smoke no ejecutados por indicación.
- Siguiente acción: autorizar o no el piloto con `--yes` (MAT-007, perfil A, presupuesto ≤ 1 $), después de fijar el límite de gasto en la consola.

## 2026-11-04 — Agente V2.2: carga privada de la metodología y `adaptation_planner@v3`

- Base: rama `feature/integracion-agente-v22` (PR #79, sin merge), porque se necesitan su registro y sus validadores. Rama nueva `feature/agente-v22-planificador-v3`.
- Decisiones del responsable:
  - reglas y biblioteca en almacenamiento privado de Supabase, solo servidor, verificadas y sin registrar su contenido;
  - registro de decisiones recalculado bajo demanda;
  - presupuesto previsto de 10 €, sin llamadas reales autorizadas;
  - P8 se valora por el producto de cada actividad, sin igualar espacios;
  - MAT-007 y MAT-024 solo en pruebas privadas.
- **Fase A** (`src/lib/agent-rules/`):
  - `manifest-v22.ts`: 56 archivos, rutas, tamaños y SHA-256, comprobados contra el manifiesto del paquete. `package_sha256` `6eaf1113…`.
  - `loader.ts`: verifica cada byte y falla cerrado.
  - `sources.ts`: bucket privado con service role. `local-source.ts`: carpeta fuera de cualquier checkout.
  - `server.ts`: caché por proceso sin reintentar con reglas no verificadas.
  - `precedents.ts`: selección del laboratorio sin el filtro por perfil piloto.
  - `prompt-block.ts`: bloque delimitado, solo huellas en los registros.
  - Migración 034, solo local: bucket privado sin políticas de usuario y `ai_runs.rules_sha256`.
  - `scripts/agent-rules/upload.ts`: solo verifica, salvo con `--upload`.
  - Variables `AGENT_RULES_SOURCE` y `AGENT_RULES_DIR`.
- **Privacidad en la práctica.** El pre-commit bloqueó el commit de la fase A por dos identificadores (un nombre de archivo del paquete y una lista de claves públicas del catálogo). Se añadieron `--explain` (línea y huella, sin texto) y `allowed-units.json` (excepciones revisadas con motivo). No se usó `--no-verify`.
- **Fase B.**
  - `DraftAdaptationPlan v3` y `prompts/adaptation-planner/v3.ts`: el sistema de v2 sin cambios más el método; las reglas son la primera parte de la petición; el texto queda fijado por huella.
  - `plan-v3.ts`: normalización al plan v1, declaraciones cribadas y `withholdForTeacher`.
  - `planner.ts`: v3 falla cerrado sin reglas y guarda `rulesSha256`.
  - `pipeline.ts`: devuelve `declarations`; v1 y v2 sin cambios.
  - El registro muestra lo declarado aparte (`declared`, `declarations`).
  - Simulado v3 (`mock-v3.ts`).
  - Orquestación: origen de reglas conectado para v3, pero `checkPlanDraft` la rechaza hasta su activación. La versión activa sigue siendo la 1.
  - Arnés `eval:adaptation:planner` con `--planner-version 3 --rules-dir --profile A|B|C`.
  - El pre-vuelo con las reglas reales estima unos 69.000 tokens de entrada y un peor caso de unos 0,46 $ por llamada. Medido sin llamadas.
- Pruebas:
  - nuevas: `agent-rules` (12 en total; 1 necesita la copia privada), BD `agent-rules` (3), `adaptation-planner-v3` (23 en total; 1 necesita la copia privada) y excepciones de privacidad (1);
  - modificada: `adaptation-planner.test.ts` (v3 ya existe: se comprueba que no existe v4);
  - con la copia privada local, las 2 pruebas de reglas reales pasan; en CI se omiten;
  - `pnpm test`: 161 archivos, 2.163 correctas y 17 omitidas;
  - typecheck correcto; lint sin errores (el aviso previo);
  - build, `smoke:raster`, `smoke:pdf`, `check:secrets` y `check:privacy` (árbol y 79 cambios en 9 commits) correctos;
  - **E2E no ejecutadas por indicación: pendientes de validación posterior.**
- Documentado: los dos fallos E2E previos (`materials.spec.ts:110` y `:179`) en `docs/qa/e2e-fallos-preexistentes/`, y el riesgo residual de los resúmenes de P1–P8 que siguen en el historial de la #79 (valorado bajo; no se reescribe sin aprobación).
- Riesgos y límites:
  - la selección envía 40–43 de 45 precedentes;
  - las declaraciones de v3 no se persisten;
  - la calidad pedagógica de v3 con un modelo real no está evaluada;
  - el script de subida usa la clave de servicio fuera de `admin.ts` (herramienta de operador, no código de la app).
- Siguiente acción: autorizar o no la evaluación real (análisis de MAT-007 y MAT-024, más 6 llamadas al planificador; peor caso de unos 2,8 $ más los análisis) siguiendo [AGENTE_V22](AGENTE_V22.md).

## 2026-11-04 — Agente pedagógico V2.2: registro de decisiones, validadores y control de privacidad

- Base `11ab50e` (#78 integrada), sin PR abiertas al iniciar. Rama `feature/integracion-agente-v22` (idéntica a `main` al empezar). Encargo: integrar componentes del laboratorio V2.2 sin sustituir el pipeline ni crear un segundo generador.
- Fuentes leídas en local, **nunca versionadas**: bundle Git del laboratorio (8 commits, fases 1–4b, Python), reglas V2.2 congeladas (huella `fdda7e6d…` verificada) y materiales MAT-007 y MAT-024 con sus oráculos.
- Inventario y decisión en [AGENTE_V22](AGENTE_V22.md) y ADR-044.
  - Se integran el registro de decisiones, los validadores comprobables y los perfiles A/B/C como fixtures.
  - No se portan:
    - el extractor y el generador (ya existen el análisis y CLARO);
    - la verificación del PDF;
    - el gasto (ya existen `validatePdf` y `ai_runs`);
    - las autorizaciones HMAC (la revisión docente ya está autenticada).
- **Fase 0 · privacidad.** `scripts/privacy/`:
  - rutas reservadas;
  - huellas SHA-256 de 130 archivos privados;
  - 8.068 huellas truncadas de frases normalizadas (sin texto).

  Se ejecuta en pre-commit (`.githooks`, activado por `prepare`), en `pnpm test`, en `pnpm check:privacy` y en la CI (`.github/workflows/privacidad.yml`, commit a commit, sin secretos). Comprobado con copias locales: detecta la guía en mayúsculas y con cambios, el texto de un PDF real y un módulo del laboratorio.
- **Fase 1 · registro.** `decision-ledger.ts` y su esquema:
  - estado de cada decisión según la validación existente;
  - necesidades no aplicadas: «explicada» solo con evidencia tipada, si no «pendiente de revisión»;
  - barreras residuales solo demostrables;
  - «no necesita» separado de «sin valorar»;
  - prueba de pista con cobertura declarada.
- **Fase 2 · validadores.** `v22/checks.ts` y `v22/audit.ts`:
  - P8 determinista;
  - P2, P3, P4 y P7 parciales;
  - límite de palabras, medios condicionados y fugas aproximadas (`approximateLeak`).

  P1, P5 y P6 siempre quedan para el juicio docente. Es una auditoría aparte de `validatePlan` y de la revisión: no bloquea ni cambia el veredicto, la ficha o la entrega. `instructionPieces` se extrajo de `readingLoadReasonable` sin cambiar su comportamiento.
- **Fase 3 · regresión A/B/C.** Tres fichas sintéticas × tres perfiles con el pipeline simulado. Comprueba:
  - que C no recibe apoyos individuales;
  - que ninguna dimensión «no necesita» se usa;
  - que lo no justificado queda idéntico;
  - que se conservan los visuales necesarios y el veredicto;
  - la estabilidad.

  Hallazgo **pendiente**: `answer_space@v1` introduce diferencias P8 entre actividades comparables (Geografía `act_1/act_3`; Argumentación `act_2`), también con C. Se registra y se avisa, sin cambiar `answer_space` ni el generador.
- Pruebas:
  - nuevas: `private-content` (16), `decision-ledger` (9), `v22-checks` (16) y `v22-regression-abc` (24);
  - `pnpm test`: 158 archivos, 2.126 correctas y 15 omitidas;
  - PDF: 80/80;
  - typecheck correcto; lint sin errores (el aviso previo de `analysis-run-auth`);
  - build, `smoke:raster`, `smoke:pdf`, `check:secrets` y `check:privacy` (árbol y `origin/main..HEAD`) correctos;
  - E2E completa (Chromium 1243, `LANG=C.UTF-8`; 36,9 min): de 148, 138 correctas, 6 omitidas y 4 fallidas.
    - Las 4 fallidas son anteriores a esta PR: `materials.spec.ts:110` (la unidad de cuota del reanálisis queda en 1, no en 2) y `:179` (no aparece «Restaurar en la biblioteca»), en escritorio y móvil. Ambas fallan igual sobre `main` `11ab50e` (comprobado con checkout de `main`, en escritorio). Vienen del flujo de reanálisis y retirada de #77, que se entregó sin E2E. No se corrigen aquí porque quedan fuera del alcance.
    - Las 138 correctas incluyen dos repeticiones. `pdf-preview.spec.ts:42` en móvil agotó 180 s en la suite completa y pasó aislada (36 s), así que fue un tiempo de espera del entorno. Las pruebas de `materials.spec.ts` que la ejecución en serie había omitido tras el fallo pasaron al excluir las dos que fallan en `main` (28/28).
  - CI de privacidad verificada en GitHub: ejecución 41881372792 (`pull_request`, `success`). Revisó los archivos versionados y 32 cambios en 6 commits de `origin/main..HEAD`, con 130 huellas de archivo y 8.068 de frase. Leído en los logs del job. El paso de `push` solo corre en `main` y no se ha ejecutado todavía. Que la CI detecta material privado solo está comprobado en local, con el mismo script: no se ha forzado un fallo en GitHub para no publicar nada.
  - Revisión manual de privacidad de lo publicado (diff, mensajes de commit y cuerpo de la PR), buscando coincidencias de 5 palabras con las fuentes privadas:
    - ninguna con el texto de MAT-007 ni MAT-024 ni con sus oráculos;
    - el resto son identificadores, frases genéricas y una lista de palabras vacías del español;
    - se retiraron de `AGENTE_V22.md` los resúmenes propios del significado de P1–P8, que siguen en el historial de commits anteriores.
- Riesgos y límites:
  - una paráfrasis de un documento privado no se detecta, así que la revisión humana de la PR sigue siendo necesaria;
  - los validadores son heurísticos donde se declara «parcial»;
  - el registro no se persiste ni se muestra todavía;
  - los perfiles A/B/C del repositorio son datos ficticios (niveles por dimensión), no el documento de perfiles.
- Simulado: todo el pipeline. Probado: unidad, BD local, PDF y E2E local. Pendiente de validar en producción: nada se ha desplegado ni migrado. Sin IA de pago.
- Siguiente acción: decidir las cinco cuestiones de «Plan de conexión con el planificador» ([AGENTE_V22](AGENTE_V22.md)) y empezar por la etapa 1 (auditoría visible, sin IA ni migración).

## 2026-10-27 — «Hacer magia» bloqueada por un falso rechazo de vocabulario protegido (prt_6)

- Caso real, leído en Supabase producción con consultas de solo lectura: adaptación `2d78f548…` (célula, 1.º ESO, Max). Tres versiones con `deterministic_review` bloqueado por `protected_elements_preserved` FAIL en `prt_6`.
- `prt_6` es `required_vocabulary`, esencial, en `act_7` (actividad 4). Su valor es «Usar las palabras energía y nutrientes». La consigna original dice «… Usa las palabras energía y nutrientes.».
- Las tres versiones conservan esa frase y las dos palabras. La comprobación partía el valor por « y » y exigía «Usar las palabras energía» como texto literal, que ni el original imprime. Es un falso rechazo, no una pérdida de contenido. Por eso fallaban igual la reparación dirigida y la restauración del original.
- Corrección (`review-checks.ts`):
  - `requiredTerms` quita la introducción («usar las palabras…») y separa los términos;
  - solo se exige un término que la ficha original imprime; uno que no figura en su texto queda en WARN para la revisión semántica, nunca en PASS ni en FAIL;
  - el detalle dice qué falta: el recurso, la actividad, el término, el número o la cita.
- Ajuste: el vocabulario se busca solo en las actividades y recursos vinculados al elemento (o en toda la ficha si no hay vínculo), y por palabra completa (`containsTerm`). «energía» en otra actividad, o dentro de otra palabra, no cuenta como conservada.
- Reparación (`orchestrator.ts`): el mismo fallo determinista de conservación sobre las mismas decisiones, después de una reparación, ya no gasta otra generación. Se para con su diagnóstico.
- Advertencias del caso, sin cambios:
  - `answers_not_leaked` WARN: respuestas inferidas textuales que no se pueden excluir por coincidencia y piden revisión semántica. Por diseño.
  - `functional_supports_applied` WARN: la necesidad `visual_support` del perfil no quedó atendida. Es una observación pedagógica real.
  - El FAIL falso impedía que la revisión con IA llegara a resolverlas.
- Pruebas: `tests/unit/protected-vocabulary.test.ts` (regresión del caso y del término en otra actividad) y `adaptation-review.test.ts`, 33/33; los cuatro ficheros de unidad del generador y de «Hacer magia» que usan esta comprobación, 124/124. Typecheck y lint sin errores. Sin E2E, sin suites completas y sin IA.

## 2026-10-27 — Material con adaptaciones: reanálisis, retirada, eliminación y fallos explicados

- Base `8b322ec` (#76 integrada), rama `claude/variables-expuestas-repo-f2o2et`. Encargo: que un docente repita pruebas sin perder trabajo ni cuota y entienda por qué no se entrega una ficha.
- Diagnóstico. No se ha leído la ejecución real (sin registros ni BD de producción) ni se ha reproducido con IA de pago. Demostrado en el código: el diagnóstico de cada parada se guardaba pero la pantalla no lo mostraba. Las 9 «actividades» son entradas del análisis (apartados incluidos). [Consultas y guía](qa/ciclo-material-max/README.md).
- Migración 033 (sin aplicar):
  - `material_analysis_snapshots` y `get_adaptation_pipeline` con el análisis fijado;
  - `materials.archived_at` y `deletion_requested_at`;
  - `set_material_archived`;
  - `begin_material_deletion` y `finish_material_deletion`;
  - disparadores que impiden crear trabajo sobre un material en eliminación.
- Código:
  - `src/lib/materials/lifecycle.ts`, con la copia antes de `forceReanalysis`, la retirada y la eliminación recuperable;
  - acciones `setArchivedAction` y `purgeMaterialAction`;
  - `MaterialActions` y `ConfirmDialog` (detalles y casilla obligatoria);
  - ficha del material y lista con «Materiales retirados»;
  - `qualityDiagnosis` en el estado y `diagnosisLines` en los paneles de parada, bloqueo y fallo, con «Crear una adaptación nueva»;
  - `groupActivities` para contar actividades y apartados.
- Eliminado: `deleteMaterial` y `deleteMaterialAction`, sustituidas por la eliminación en dos pasos. La relación SQL `ON DELETE RESTRICT` no cambia.
- Pruebas: dos ficheros nuevos ejecutados una vez (8/8), typecheck y lint sin errores (un aviso previo). No se han ejecutado la suite completa, las E2E ni las capturas, por indicación. Riesgo: el listado lee columnas nuevas, así que **hay que aplicar 033 antes de desplegar**.

## 2026-10-26 — Perfiles: fortalezas declaradas, barreras contextuales y apoyos combinables

[PR #76](https://github.com/TinyChat-up/ADAPTAULA/pull/76), abierta sin merge.

- Base `7d3dc15`, #75 confirmada integrada y ninguna PR abierta al iniciar; rama `codex/perfiles-fortalezas-barreras`. Auditoría focalizada del formulario, catálogo, presets, persistencia y consumidores; issue #63 leída. [Decisiones, antes/después, perfil sintético y despliegue](qa/perfiles-dua/README.md).
- Once tarjetas y flujo progresivo sin pasos obligatorios adicionales. Se distinguen imágenes para comprender, accesibilidad visual y carga visual. Fortalezas/barreras opcionales de catálogo, sugerencias elegidas por el docente y resumen en tres bloques. Frecuencia de apoyo sin inferir capacidad ni reducir currículo. Presets históricos conservados, suma sin borrar, sustitución confirmada, veinte estados para deshacer; cerrar un área ya no borra dimensiones.
- JSONB V1/V2 compatible, `none` explícito distinto de no indicado, guardado/duplicación completos y contexto opcional de IDs sin alias ni texto libre. Revisión `updated_at` y escritura condicionada evitan sobrescrituras entre pestañas. Migración 032 impide degradación V2→V1 incluso desde clientes antiguos; aplicada dos veces solo en PGlite. Requiere autorización y aplicación antes del despliegue compartido. Sin conversión masiva y sin reversión destructiva a V1.
- Unidad/BD completa: **2.049 correctas, 13 omitidas**, 152 archivos; PDF **80/80**; E2E completa **142 correctas, 4 omitidas** en 18,6 min, con BD local hasta 031 al inicio. Tras reiniciar con 032, **10/10 E2E** de perfiles y escritura REST autenticada directa. El montaje inicial de la prueba histórica intentaba crear V1 degradando V2: 032 lo rechazó correctamente; se corrigió para insertar una fila V1 genuina. PGlite/guardas finales **6/6**. No se repite la E2E general.
- Typecheck, build, smoke raster/PDF y secretos correctos; lint sin errores, un aviso previo `_id`. Capturas reales con identidades ficticias en escritorio/móvil y cuotas locales del seed. Axe, teclado/foco, 320 px, texto 200 %, movimiento reducido y colores forzados; sin certificación WCAG ni sesión física con lector de pantalla.
- Sin IA pagada, cambios de modelos/prompts, CLARO, cuotas, Stripe, datos remotos, merge o despliegue. No se valida pedagógicamente el generador real ni se implementa el motor curricular #63. Siguiente: revisar la PR, autorizar 032 antes de habilitar V2, comprobar perfiles ficticios con docentes y después abordar el uso pedagógico de observaciones en el pipeline.

## 2026-10-26 — Imágenes: recuperar las marcas del original antes de pedir una ilustración

[PR #75](https://github.com/TinyChat-up/ADAPTAULA/pull/75), abierta sin merge.

- Base `268b4bf`, #74 integrada y sin PR abiertas al iniciar; rama `codex/imagenes-recuperacion-original`. El fundador aporta tres necesidades imprescindibles sin resolver, dos con `brief_rejected`. Se revisa el recorrido visual en código; no se consulta Supabase/Vercel ni se obtiene el análisis real de esa adaptación.
- Regresiones fallando antes del arreglo: números explícitos no reconocidos, número junto a una línea indicadora fuera del alcance de 4 mm, número duplicado oculto por la caja, elección ambigua entre gemelos mediante visión, figura truncada en el borde, brief A–D sin sus letras y ejes externos de una cuadrícula. Reparación conservadora de recuperación/validación, no cambios del currículo ni generación pagada.
- Motor v7 y rechazo de recortes antiguos parecidos que no contienen la caja completa; selección humana intacta. Parser literal compartido de letras, vértices/columnas y números de la descripción, líneas indicadoras y retículas verificadas desde píxeles. Códigos fijos de rechazo del brief guardados en el plan visual sin texto libre del proveedor.
- [Auditoría, límites y PDF sintéticos](qa/imagenes-recuperacion-original/README.md). 410 pruebas focalizadas de unidad/BD/boundaries (28 archivos) y 18 PDF (6 archivos) correctas; typecheck, build y comprobación de secretos correctos. Lint sin errores, con el aviso previo `_id`. Por instrucción expresa del fundador no se ejecutan E2E de ordenador/móvil ni capturas de interfaz. No se repite la suite general. Se inspeccionan los dos PDF reales de Chromium publicados como evidencia técnica sintética.
- No se publica el corpus previo ni se cambia un documento del usuario. Sin prompts/modelos, segundo renderer, cuotas/precios, migraciones, datos remotos, llamadas de pago, merge ni despliegue. No se acredita éxito de la adaptación remota ni calidad pedagógica del modelo real. Siguiente: revisar/integrar la PR y después un ensayo manual expresamente autorizado por el fundador; las adaptaciones bloqueadas no se reabren solas.

## 2026-10-26 — Ciencias: evaluación de apoyo contextual y transparencia del resultado

- Base `32c6ff2`, rama `codex/apoyos-visuales-ciencias`, #73 integrada y sin PR abiertas. Inspección local del PDF adjunto: tres páginas, una imagen de 577×341 repetida en 1 y 3. No se publica el archivo del usuario ni se atribuye su procedencia solo por el aspecto. El fundador indica consumo OpenAI cero; no se han inspeccionado servicios remotos.
- Regresión primero: pregunta abierta de ciencias con vocabulario explicado no intenta ilustrar. Se admiten candidatos abiertos/contextuales y apoyos de vocabulario/comprensión reales, sin sustituir figuras evaluadas, duplicar imágenes o forzar un dibujo decorativo. No se intenta el añadido si ya falta un visual imprescindible.
- Resumen privado por versión entregada: cuenta recursos distintos del documento actual, no solicitudes ni llamadas. La UI indica explícitamente cero ilustraciones IA cuando corresponde, sin inferir consumo cero. Mantiene consentimiento, plan, flags, cuota y revisión.
- [QA y límites](qa/ciencias-apoyos-visuales/README.md). Proveedores programados y dibujos sintéticos, sin IA pagada. Unidad/BD 2.005 correctas y 13 omitidas; PDF completo 78/78; E2E focalizadas 8/8 y completa 134 correctas/4 omitidas en 16,6 min. Typecheck/lint/build, smoke raster/PDF y secretos correctos; aviso lint previo. [PR #74](https://github.com/TinyChat-up/ADAPTAULA/pull/74), sin merge. Sin modelos/prompts nuevos, migraciones ni cambios comerciales. Solo se consultan metadatos GitHub: URL de capturas fijada a #72, Production posterior de #73 con otra URL; no se comprueba configuración ni runtime de Vercel/Supabase.

## 2026-10-26 — Reparación localizada con el apoyo que excedió su presupuesto

- Base `1a72c1c`, rama `codex/reparacion-glosario-presupuesto`, #72 integrada. El fundador aporta `generator_validation`, dos generaciones, y el glosario de 32 palabras frente a 24+6. Contador correcto: no era un fallo de Stripe/PDF.
- Regresión primero: prueba PGlite falla porque la segunda generación no recibe el apoyo anterior. La reparación ahora recibe solo el fragmento afectado como material no confiable, recuento y restricción vigente. Verificación determinista de términos preservados, diagnóstico `glossary_terms_preserved` y contabilidad de llamadas conservada.
- [Evidencias y límites](qa/glosario-presupuesto/README.md). Unidad/BD 1.999 correctas y 13 omitidas; regresiones 70/70 y control final de glosarios normalizados 17/17; PDF focalizadas 12/12 más 1 caso color/grises; E2E Hacer magia 6/6, typecheck/build/secretos correctos y lint sin errores (aviso previo `_id`). [PR #73](https://github.com/TinyChat-up/ADAPTAULA/pull/73) en borrador: E2E completa pendiente antes de integrar. Éxito local con respuesta manual programada de 22 palabras; no se acredita eficacia del modelo real ni se recupera automáticamente la adaptación de producción. Sin cambios de límites, prompts publicados, modelos, CLARO, migraciones ni servicios remotos.

## 2026-10-26 — Apoyos visuales Max con consentimiento por adaptación

- Base `33be83c`, rama `codex/max-apoyos-opt-in`. #67–#71 integradas y ninguna PR abierta al iniciar.
- Control explícito junto a «Hacer magia», cupo efectivo y máximo potencial. Contexto/fingerprint con elección, aviso persistente y rechazo de imágenes sin consentimiento incluso por vías alternativas. Free/Pro, agotamiento y disponibilidad se comprueban en servidor.
- Apoyo visible acotado: ejemplo de fracciones calculado y barra del ejemplo con datos/resultados distintos; escena de problema verbal solo ante barrera pertinente y sin cantidades exactas. Recursos opcionales rechazados se omiten; los imprescindibles mantienen el bloqueo.
- Corrección de integración local: la oferta consulta `workspace_usage` con la sesión del miembro, porque esa RPC exige identidad incluso al rol de servicio. Inserción de imágenes por actividad idempotente y sin IDs duplicados al compartir actividad.
- [QA, evidencia, comandos y límites](qa/max-apoyos-opt-in/README.md). Unidad/BD: 1.991 correctas y 13 omitidas; PDF: 76/76; E2E completa: 134 correctas y 2 omitidas en 20,3 min; control Max configurado adicional: 2/2. Typecheck, build, smoke raster/PDF y secretos correctos; lint sin errores, aviso previo `_id`. Los pasos de `check` usan binarios instalados por el fallo del lanzador pnpm. [PR #72](https://github.com/TinyChat-up/ADAPTAULA/pull/72), sin merge. Sin cambios de modelos/prompts, precios, migraciones, CLARO ni servicios remotos. No se ha generado ninguna ilustración mediante API de pago.

## 2026-10-26 — Las figuras del original no se leían al generar la ficha en producción

- Síntoma: «Hacer magia» paraba con «Una actividad depende de una imagen del material original» (ficha de la célula, esquema A–D). `material_visual_autolocations` guardaba `extraction_failed` en cada intento, con cero llamadas de visión.
- Causa: el lector de PDF (pdf.js + @napi-rs/canvas) necesita en ejecución su worker, `standard_fonts/` y su `package.json`. `next.config.ts` solo los incluía en las rutas de materiales, no en `api/adaptations/[id]/run`, `visuals/auto`, `cron/adaptations` ni `pdf`. Reproducido: `smoke-raster` con las rutas nuevas falla en la build anterior y pasa con el arreglo.
- Arreglo: trazas añadidas a esas rutas y `smoke-raster` las comprueba. Una ejecución con una página ilegible se guarda como `failed`, y un resultado `completed` con `extraction_failed` (lo que quedó guardado en producción) se vuelve a leer una vez (`runs.retry`) en lugar de reutilizarse.
- Pruebas: BD de visuales automáticos y escaneos 23/23 (con un caso nuevo); unidad y BD 1.974 correctas y 13 omitidas; build, `smoke-raster` y `smoke-pdf` correctos; typecheck; lint sin errores (un aviso previo). Pendiente: comprobarlo en producción con la ficha real. Sin migraciones.

## 2026-10-26 — Max se contrata desde su tarjeta (Stripe en modo prueba)

- Base `57695f1`, rama `claude/variables-expuestas-repo-f2o2et`. Decisión del fundador: quitar la prueba privada, contratar Max desde el plan, para cualquier docente (aún no hay usuarios externos), con Stripe en modo prueba e imágenes como en el piloto.
- Migración 031 nueva: `sync_max_subscription` (solo `service_role`, idempotente por evento, no sustituye otra suscripción vigente) y `workspace_plan` concede cinco imágenes a cualquier Max vigente. 030 se conserva; el catálogo no cambia.
- Checkout/webhook generales (`src/lib/billing/max.ts`, rutas `api/stripe/*`): `FLAG_MAX_PLAN_ENABLED` enciende la venta; solo claves de prueba; precio validado contra Max; el registro guarda el motivo de cada fallo con códigos propios. Eliminados `billing/pilot.ts`, el bloque «Prueba privada de Max» y sus pruebas; `STRIPE_PILOT_ENABLED` deja de usarse.
- UI: «Contratar Max» en la tarjeta de `/precios` y la landing (o «Entrar para contratar Max», «Tu plan actual»), y en «Plan y cuenta» con aviso de confirmación al volver de Stripe.
- Pruebas: BD `max-checkout` 3/3 y `billing-pilot` 6/6; unidad y BD 1.973 correctas y 13 omitidas; rutas Stripe simuladas 7/7; E2E focalizadas 10/10 y `max-checkout` 2/2 con servidor local con la venta encendida (Stripe simulado). Typecheck y build correctos, lint sin errores (un aviso previo). Suite E2E completa no ejecutada. Sin Stripe real, IA ni SQL remoto.
- Pendiente en producción: aplicar 031, `FLAG_MAX_PLAN_ENABLED=true`, revisar el precio de Stripe (el 503 del piloto apunta a él) y redeploy.

## 2026-10-26 — Cabecera pública con sesión y acceso al piloto Max desde Precios

- Base `b6b612b` (#67 integrada), rama `claude/variables-expuestas-repo-f2o2et`. Motivo: con sesión iniciada, «Ver planes» llevaba a `/precios`, cuya cabecera mostraba siempre «Entrar»; la docente creía haber perdido la sesión y no encontraba el piloto (solo estaba en `/app/uso`).
- La cabecera y el menú móvil públicos leen la sesión en servidor y muestran «Ir a la app» si la hay. Las páginas públicas entran en el `proxy` solo para refrescar la sesión (nunca redirigen).
- La tarjeta Max de `/precios` y de la landing enlaza a `/app/uso#piloto-privado` solo si `pilotOfferAvailable()` (servidor): propietario del workspace personal del piloto, configuración del piloto válida y migración 030 aplicada. Para cualquier otra cuenta, Pro y Max siguen sin poder contratarse. `pilotConfigFor()` comparte la regla con `/app/uso`.
- Pruebas: `pricing-truth` (unidad) cubre la tarjeta del piloto y su ausencia; `pricing-stage4` (E2E) comprueba que con sesión no aparece «Entrar» ni el enlace del piloto en una cuenta normal; `public-stage4b` 6/6. Unidad 1.548/1.548, typecheck y build correctos, lint sin errores (un aviso previo). Suite E2E completa no ejecutada (cambio acotado). Sin Stripe, IA ni SQL.

## 2026-10-23 — Piloto privado de Stripe TEST y Max, destino producción

- Autorización de destino: el fundador decide trabajar en producción; no se interpreta como activar cobros LIVE ni autorizar generación pagada. #66 integrada; base `e016d8b`, rama `codex/stripe-piloto-produccion`.
- Checkout privado, propietario/miembro único, sesión/origen/rate limit; precio TEST mensual/EUR/IVA incluido validado contra catálogo. Firma cruda y consulta del estado actual; RPC atómica, asociación e idempotencia, sin confiar en el retorno del navegador.
- Migración 030 nueva: solicitud privada con RLS, vínculo en suscripciones y resolver efectivo con caducidad a siete días, sin Cron ni cambio del catálogo. Cinco imágenes para el único piloto confirmado. No sobrescribe suscripciones previas.
- UI limitada a cuenta autorizada y desaparece si falta la migración; flags apagados. No cambia CLARO, modelos ni prompts.
- [Guía de despliegue, inspección y revocación](qa/stripe-piloto-produccion/README.md). No se ha conectado ningún servicio real ni aplicado SQL remoto. Cierre: unidad/BD 1.967 correctas y 13 omitidas; dominio final 38/38; PDF 75/75; E2E completa 134/134 en 18,6 min y UI privada adicional 2/2 (respuesta Stripe simulada); typecheck/build y smoke correctos, lint sin errores y un aviso previo. Pasos de `check` con binarios instalados. Se retiró el directorio generado del servidor auxiliar de captura antes de lint; no se cambiaron reglas para omitir errores de producto. Consulta pública del dominio facilitado bloqueada por túnel 403; no se acredita despliegue. [PR #67](https://github.com/TinyChat-up/ADAPTAULA/pull/67) abierta sin merge.


## 2026-10-23 — Piloto visual Max aislado, sobre #65

- Base `56c899f`, rama `codex/max-visuales-piloto`; #65 integrada, sin PR abiertas al iniciar.
- Auditoría acotada de 024/026, costes, política de Hacer magia, brief/revisión, almacenamiento y lectura. Cero imágenes y generación apagada en catálogo actual. SDK admite los modelos históricos; disponibilidad/documentación remota no verificada (red 403).
- Defectos reproducidos: figura matemática imprescindible derivada a ilustración contextual, uso OpenAI ausente contabilizado como cero, briefs con matemáticas/recuentos exactos y respuesta numérica aceptados; una comprobación parcial acreditaba dos elementos; SHA sin aprobación permitía leer una ilustración. Corregidos con pruebas que fallaban antes.
- Implementación: aislamiento de backend y workspace, exclusión de Vercel Production, cómputo defensivo de costes desconocidos también en fallos, consulta de aprobadas antes de reservar, exigencia de revisión persistida y distinción opcional/imprescindible. Panel existente con finalidad y revisión docente explícita. No hay migraciones, precios ni Stripe.
- Ejemplos: helper acotado de fracciones calculado con aritmética determinista; figura ligada a su ejemplo en CLARO. Se corrigió la confusión observada en el PDF donde esa barra aparecía bajo el ejercicio. No se activa selección automática de ejemplos ni se cambia el currículo.
- Seis parejas de PDF sintéticos, monocromo, dibujos manuales y mocks; ensayo real preparado con un marcador exclusivo previo al gasto, un máximo de dos intentos de imagen y presupuesto hasta 0,50 USD. No ejecutado; requiere autorización.
- [QA, evaluación, capturas y guía](qa/max-visuales/README.md). Cierre: unidad/BD 1.948 correctas y 13 omitidas; dominio 90/90; PDF 75/75 con regresión #65 y fases B/C; E2E completa 130/130 escritorio/móvil en 17,3 min; typecheck/build y smoke correctos; lint sin errores y un aviso previo. Pasos de `check` ejecutados con binarios instalados por el intento de reinstalación del lanzador pnpm. Sin servicios remotos ni IA pagada. [PR #66](https://github.com/TinyChat-up/ADAPTAULA/pull/66) abierta; no merge.


## 2026-10-23 — #64: maquetación pedagógica comprobada con PDF

- Base `fb314b2`, rama `codex/64-maquetacion-pedagogica`. Sin PR abiertas al comenzar; sin cambios en producción desplegada.
- Reproducción: tres pruebas unitarias fallan (campo Fracción con contexto, 15 filas por una resta de fracciones, reparto 4 + 1) y una prueba de PDF muestra la respuesta en otra hoja.
- Correcciones: `structure.ts`, `answer-space.ts` v2; reparto común `task-groups.ts` y `document.ts`; `model.ts`, `nodes.tsx`, `sheet.tsx` y CSS de CLARO agrupan unidades y cierre de tareas cortas (`material_renderer@v8`). Sin cambiar contenido matemático, tokens, modelos, prompts ni esquema persistido.
- Regresión detectada y resuelta durante el desarrollo: agrupar incondicionalmente unidades largas añadía una hoja en redacciones de 40 líneas. La estimación permite que continúen con las reglas previas; no se han regenerado líneas base para esconder el fallo.
- Nuevos fixtures propios, medidas en mm, PDF y PNG antes/después, variante motriz y grises. [QA y límites](qa/maquetacion-pedagogica-64/README.md). No se dispone del PDF privado de la issue; no se presenta como reproducido literalmente ni como validación pedagógica del generador.
- Verificaciones: unidad/BD 1.933 correctas y 13 omitidas; regresión final 7/7; PDF 66/66 (B y C incluidas); E2E completa 128/128 en 16,7 min, escritorio/móvil. Typecheck y build correctos; lint sin errores y un aviso previo ajeno. Sin regenerar líneas base PDF. `check:secrets` correcto sin valores secretos reales cargados. Código `bea206c`; [PR #65](https://github.com/TinyChat-up/ADAPTAULA/pull/65) abierta, sin merge.
- Siguiente: revisión docente del PDF y del caso autorizado concreto. #63 (contenido de representaciones) permanece separada; lanzamiento y staging no se declaran validados.

## 2026-10-23 — Lanzamiento comercial v1: primer preflight de solo lectura

- **Base:** `main` `c45b789`, rama `launch/preflight-v1-20261023`, seguimiento [#61](https://github.com/TinyChat-up/ADAPTAULA/issues/61).
- **Hallazgo:** `main` sin protección ni workflow GitHub Actions; falta checkout Stripe; páginas legales aún provisionales; ruta de borrado efectivo pendiente. Existen diagnósticos SQL de 025–029, pero faltaba el de 019 («Hacer magia»).
- **Cambios:** `scripts/staging/inspect-magic-019.sql` (solo metadatos/permisos de migración 019) y `docs/qa/lanzamiento-v1/README.md` (matriz de bloqueo y plan GO/NO-GO con referencia a diagnósticos existentes, sin duplicarlos).
- **Verificación:** los dos archivos están en la rama, la consulta contiene solo lectura y los procedimientos existentes se han contrastado con su código. **No ejecutados** tests locales, SQL remoto, staging, producción, Stripe ni IA; los resultados de ejecución continúan sin certificar.
- **Riesgos:** migraciones remotas, políticas RLS, Auth/correo y PDF Vercel sin comprobación en este preflight. Inconsistencia documental de precio Pro: tabla histórica en `docs/BILLING.md` frente a política comercial provisional de 24,90 €.
- **Decisión:** PR en borrador sin merge ni despliegue. Siguiente acción: confirmar proyecto y autorización de inspección solo lectura, obtener PASS/FAIL de 019/025–029, y desarrollar CI/protección de rama en PR independiente.


## 2026-10-23 — Urgente: la descarga del PDF fallaba desde la Fase C (`useId` en el símbolo)

- **Síntoma:** la E2E completa (al preparar la recuperación de la #12) falló en `claro-quality` y `document-review` al descargar el PDF. El servidor registraba `pdf_export_failed` en la etapa `html`, con «Invalid hook call» y «Cannot read properties of null (reading 'useId')» en `BrandSymbol`.
- **Causa:**
  - el PDF prerenderiza `MaterialSheet` con `react-dom/static`, fuera del React de la app, y allí un *hook* no funciona;
  - la Fase C (#58, ya en `main` y en producción) añadió `useId` al símbolo de la ficha;
  - las pruebas de unidad y PDF usan un solo React y no lo vieron;
  - la E2E completa de la Fase C no se pasó antes de fusionar.
- **Arreglo:**
  - `BrandSymbol` deja de tener *hooks*: los ids de los degradados vienen de un prefijo determinista (`idPrefix`, derivado del modo y del contraste de la ficha);
  - nueva prueba de unidad que falla si un componente de servidor de la ficha llama a cualquier *hook* de React;
  - otra que comprueba que el símbolo y sus degradados salen en el HTML del PDF.
- **Pruebas:**
  - E2E de `claro-quality`, `document-review` y `pdf-preview` en escritorio: 7/7, sin errores de exportación;
  - unidad de la ficha y del HTML de impresión: 60/60;
  - PDF: 64/64;
  - typecheck, lint y build correctos.
- **Segunda regresión de la Fase C, encontrada en la misma E2E:** con el texto al 200 % en una pantalla de 320 px, la página se desbordaba en horizontal (WCAG 1.4.10).
  - El logotipo, medido en `rem`, llegaba a unos 295 px. Ahora se encoge en su proporción al espacio que deja la cabecera.
  - Una palabra del titular en Outfit («documento») no cabía en su columna. Ahora parte la palabra, con guion donde el navegador puede.
  - Pasan `public-stage4b`, `pricing-stage4` y `brand-identity` en escritorio y móvil: 12/12.
- **Lección:** la regla de `AGENTS.md` (E2E completa antes de fusionar) existía por esto. Saltársela en la #58 llevó el fallo a producción.
## 2026-10-23 — «Hacer magia» ante fallos de base de datos: rechazo claro, sin nada a medias (recupera la #12)

- **Base:** `main` (`2bb6309`), rama `claude/hacer-magia-fallos`.
- **Revisión de la #12** (`b84d17e`, cerrada sin fusionar el 9 de octubre):
  - su diseño sigue siendo válido;
  - se reescribe sobre el código actual, sin *cherry-pick*.
- **Cambios respecto a la #12:**
  - la protección del arranque pasa a `startPlanning`, así que cubre también «Empezar» en la página, no solo el arranque justo tras crear;
  - el registro borra los literales del mensaje de la base de datos (antes lo guardaba tal cual);
  - se mantiene la detección de la firma truncada a 160 caracteres.
- **Garantías comprobadas contra el código actual:**
  - la reserva va dentro de `create_adaptation` (`atomicWithCreation`): un fallo no deja ni adaptación ni reserva;
  - la `request key` es estable por pantalla;
  - el job de planificación es único por etapa;
  - una adaptación sin job llega a su página con `start_planning`, y la página ofrece «Empezar».
- **Pruebas** (BD real en PGlite con las migraciones):
  - base de datos sin la 019;
  - conexión caída al crear;
  - respuesta perdida después de crear;
  - arranque fallido con reintento por el mismo clic y por «Empezar» dos veces;
  - «Empezar» con la base de datos caída;
  - limpieza del registro;
  - resultado: unidad y BD, 1925 correctas y 13 omitidas.
- **E2E completa** (entorno limpio, escritorio y móvil, con el arreglo de la #59 incluido): **128/128** en 33 min, sin ningún `pdf_export_failed`. La primera ejecución de esta rama, antes de ese arreglo, encontró las dos regresiones de la Fase C que corrige la #59.
- **Migración 019 en producción:** no verificada desde esta sesión, porque no hay credenciales de Supabase ni acceso al equipo de Vercel. La comprobación de solo lectura está en la PR.
- **Riesgos:**
  - `createAdaptationAction`, que ninguna pantalla usa, sigue sin esta protección;
  - un fallo en la consulta de estado de la página no forma parte de este cambio.

## 2026-10-23 — Fase C: identidad visual corporativa (ADR-041, `material_renderer@v7`)

- **Base:**
  - rama `claude/fase-c-marca`, desde la cabeza de la #56 (`d04c73c`), que sigue abierta y sin fusionar. Esta PR depende de ella;
  - sin IA de pago, sin tocar Supabase remoto, Stripe ni planes, y sin desplegar.
- **Fuente:** las dos imágenes oficiales (símbolo y logotipo) que entregó la persona responsable de la marca. No se inventa ni se altera ninguna.
- **Piezas** (`public/brand/`, `src/app/`):
  - SVG trazados con fidelidad medida contra el original:
    - logotipo: IoU de 0,996 o más por color, contorno con un error de ⅓ px o menos;
    - símbolo: silueta de 0,9992 y degradados con un error medio de 2,6/255;
  - logotipo horizontal, variantes en grises y en una tinta, PNG transparentes, favicon de 16, 32 y 48 px, `icon.svg`, `apple-icon` y manifiesto con 192 y 512 px.

  Las herramientas de trazado se quedaron fuera del proyecto: sin dependencias nuevas.
- **Plataforma:**
  - `<Logo>` con las piezas oficiales en la landing, el pie, el acceso, la bienvenida, la barra lateral (solo el símbolo si está plegada) y la cabecera móvil;
  - tokens: el azul marino de la marca como texto y primario fuerte, `#063f79` como primario, el azul de marca como acento y foco, y los colores de marca con variantes accesibles medidas;
  - «CLARO» desaparece de los textos para el docente;
  - la muestra de la landing lleva el símbolo, como la ficha real;
  - tras la revisión del responsable, la forma:
    - titulares en Outfit (IoU de 0,61 contra el logotipo, la primera de 14 tipografías);
    - pasos en los colores de «aula»;
    - «Hacer magia» en el azul de marca, distinto de las decisiones del docente;
    - franja de marca en la bienvenida y el pie.
- **Ficha:**
  - `BrandSymbol`, en línea y vectorial en el PDF, sin URL y dentro de la CSP, a 6 mm en la cabecera CLARO;
  - el acento CLARO pasa a ser el azul marino de la marca;
  - renderer v7.
- **Pruebas:**
  - E2E nueva `brand-identity.spec.ts` (escritorio y móvil):
    - piezas cargadas, con su proporción y su `alt`;
    - favicon y manifiesto, axe sin infracciones graves y sin desbordes;
    - el símbolo en la ficha;
  - ajustadas con revisión explícita: la galería PDF, el diseño de la ficha y la CSP de impresión, para admitir solo los degradados propios del símbolo;
  - unidad y BD: 1919 correctas y 13 omitidas;
  - PDF: 64/64. Las ocho fichas conservan sus hojas, y la de Matemáticas no tiene ninguna imagen rasterizada;
  - E2E: la de identidad (4/4, escritorio y móvil), que recorre landing, acceso, bienvenida, escritorio, barra lateral, «Hacer magia» y la ficha. La suite E2E completa no se ha pasado sobre el código final: se interrumpió en la 9 de 128, sin fallos, por decisión del responsable. Queda para el cierre antes de fusionar.
- **Regresión encontrada y corregida:** el acento sobre su fondo suave daba 4,41:1 en «Próximamente». Pasa a `#0060eb` (4,73:1).
- **Riesgos:**
  - la dependencia de la #56;
  - piezas trazadas desde imágenes rasterizadas (sustituibles por los originales vectoriales con los mismos nombres);
  - pantallas poco frecuentes que no se han revisado a mano con los colores nuevos.
- **Siguiente:**
  - fusionar la #56 y después esta PR;
  - la barra de la vista previa, con la descarga como acción principal.

## 2026-10-22 — Fase B, cierre de calidad de la PR #56: nunca menos espacio, cuadrículas por demanda y `material_renderer@v6`

- **Base.** La misma rama `claude/fase-b-editorial` y la [PR #56](https://github.com/TinyChat-up/ADAPTAULA/pull/56), sin fusionar. Sin IA de pago, sin tocar Supabase remoto, Stripe ni producción. CLARO sigue siendo el único diseño.
- **Casos que podían reducir el espacio original:**
  - cuadrícula heredada sin `rows` → 5 filas (35 mm, frente a los 66 de siempre);
  - 12 líneas → 8 y 20 de explicación → 12 (topes aplicados al total);
  - recuadro grande (120 mm) → cuadrícula de 5 filas;
  - «Operaciones y unidades» impreso → 5 filas.
- **Arreglo:** `capacityMm` mide la superficie en mm con el renglón y la casilla del perfil, y `atLeastOriginal` añade la diferencia al espacio principal en unidades enteras. Los topes solo limitan lo añadido.
- **Cuadrículas por demanda:**
  - sin el máximo de 12 de Primaria (seguridad del contrato en 60 filas; `grid.rows` y `lines` de campo hasta 60);
  - zonas equilibradas de hasta 12 filas enteras que continúan en otra hoja;
  - «Dibujo» (≥ 70 mm) y «Explicación» cuando el cálculo los pide; mostrar la división de la figura ya no suma también filas a las operaciones.
- **Paginación** (encontrado en la revisión real de 03):
  - una figura que pasa dentro de su actividad se contaba dos veces en la estimación de hoja: la 02 empezaba en la hoja 2 sin la figura A;
  - un campo de cuadrícula en zonas prohibía el corte entre zonas, y la «Respuesta» se partía de su unidad;
  - además, la hoja en que empieza una actividad se estima por su inicio que no se corta.
- **Renderer `material_renderer@v6`.** Cambia el contrato de lo impreso. No es clave de caché ni huella y no se guarda en los documentos: los históricos se leen igual.
- **Pruebas:**
  - unidad y BD: 1919 correctas y 13 omitidas (garantía física y cuadrículas por demanda);
  - PDF: 64/64, con tres casos límite medidos en papel. El de la forma de 03 falla sin el arreglo;
  - typecheck y lint correctos (un aviso previo ajeno);
  - E2E completa de escritorio y móvil en entorno limpio (`.next-e2e` y `test-results` borrados; app contra `fake-supabase` con migraciones reales sobre PGlite): 124/124 en 29,6 min, 62 en móvil, incluidos `pdf-preview`, `render`, `sheet-editor` y `visual-locator`.
- **Revisión real** de 03, 06 y 07 (análisis reales, sin IA): ver [QA](qa/fase-b-editorial/README.md).
- **Riesgos:** las estimaciones de hoja siguen siendo aproximadas, y 03 pasa a 5 hojas porque hay más espacio.
- **Siguiente:** revisión y fusión de la #56 por una persona; después, validación docente.

## 2026-10-22 — Fase B: identidad editorial única y espacios de resolución (`answer_space@v1`, ADR-040)

- **Base.** `main` con la #55 integrada (`9af6c6c`); rama `claude/fase-b-editorial`. Sin IA de pago ni migraciones, y sin tocar producción ni Stripe.
- **Identidad:**
  - CLARO por defecto en `buildRenderModel` y `standard` solo explícito;
  - la materia nunca se imprime por su clave;
  - casilla de cuadrícula como token de la etapa (7, 6 y 5 mm) y `roomy` (+20 %) para la motricidad fina o la letra grande.
- **Motor `answer_space@v1`** (`src/lib/adaptation/answer-space.ts`):
  - aplicado en `buildDocument` a las actividades literales y a las adaptadas;
  - cuadrícula solo para el cálculo escrito, con filas por operaciones;
  - problemas con datos, operaciones y respuesta (con hueco para la unidad) solo cuando hacen falta;
  - líneas por resultado pedido, explicación por curso, extensión indicada en las redacciones y recuadro grande para dibujar;
  - Sujeto/Predicado por oración;
  - `line` con N líneas da N líneas.
- **Estructura:**
  - campos en línea («A:, B:, C:, D:», «Flecha 1, Flecha 2, …») reconocidos y fuera del contexto, sin duplicar;
  - `marks.ts` reutiliza esa estructura.
- **Render y paginación:**
  - cuadrícula en SVG con casillas enteras;
  - partes del problema unidas;
  - el ejemplo previo ya no impide mantener junta la actividad;
  - la regla de tabla posterior solo se aplica cuando la tabla va después;
  - `heightMm` de los recortes;
  - repetición de figuras pequeñas o comparadas de una hoja anterior.
- **Contrato:** ampliado de forma opcional (`grid.rows`, `fields[].space = grid`, `unit`). El borrador de modelo no cambia.
- **Pruebas:**
  - unidad y BD: 1910 correctas y 13 omitidas;
  - PDF: 64/64 (galería de 8 fichas con medidas físicas y grises);
  - typecheck y lint correctos (un aviso previo ajeno);
  - antes/después de 03, 06 y 07 reales en local ([QA](qa/fase-b-editorial/README.md)).
- **Riesgos:**
  - las estimaciones de hoja física y de filas son aproximadas;
  - más hojas cuando el perfil limita las tareas por página.
- **Siguiente:** validación con docentes y una prueba real limitada con generación (autorizada aparte).

## 2026-10-22 — Validación real de la PR #55: análisis de 03, 06 y 07 (0,0930 USD)

- **Ejecución.**
  - STANDARD `anthropic:claude-sonnet-5-5`, `material_analyzer@v3`, una llamada por ficha.
  - Sin reintentos (SDK 0, reparación 0, regeneración 0), con tope de 10 000 tokens de salida y techo de 0,15 USD por llamada comprobado antes de llamar.
  - Coste registrado: 0,0930 USD de 0,50.
  - Sin PREMIUM, ilustraciones, adaptación, revisión de pago, OCR, Supabase remoto ni producción.
- **Resultado** ([QA](qa/figuras-originales/VALIDACION-REAL.md)):
  - el analizador identifica las 4 figuras, su página, su papel necesario y sus actividades, y nombra sus marcas;
  - 03 A y 03 B se localizan directamente;
  - 06 y 07 se perdían en `expectedMarks()`, que no reconocía letras con su parte entre paréntesis, números al inicio de cada paso ni campos en línea (fallo D, parser).
- **Corrección.** `marks.ts`, con reglas acotadas y pruebas negativas; sin tocar umbrales ni renderer. Tras ella, las cuatro figuras se aceptan con 0,90:
  - recortes idénticos al original;
  - legibles (la marca mínima impresa mide 3,2 mm o más);
  - junto a su consigna;
  - «Hacer magia» no llama al generador.

  La segunda pasada es en muestra.
- **Detectado para la Fase B:**
  - `answer_area: line` con `lines: 4` se convierte en 1 línea;
  - campos en línea impresos como texto;
  - cálculos sin cuadrícula;
  - paginación con mucho blanco.
- **Recomendación:** fusionar la #55. Confirmar con otra prueba real limitada sobre otras fichas.

## 2026-10-22 — Recuperación fiel de figuras originales (fichas 03, 06 y 07; `auto_visuals@v6`, ADR-039)

- **Base.** `main` con la [PR #54](https://github.com/TinyChat-up/ADAPTAULA/pull/54) integrada; rama `claude/figuras-originales`.
- **Problema.**
  - Una figura genérica nunca superaba 0,60 sin un modelo de visión.
  - El motor leía mal las dos columnas, las medidas y el texto de las cajas.
  - Una figura que precedía a su consigna, o un contorno vacío, quedaban fuera.
- **Cambios:**
  - `auto/marks.ts`: marcas esperadas derivadas solo del análisis;
  - `locate.ts`:
    - firma por marcas completas, únicas y legibles;
    - recorte que crece con sus marcas;
    - segmentos por columna y zona previa;
    - cajas propias por bordes finos;
    - contornos vacíos con marcas;
    - el candidato más interior gana;
    - motivos `marks_incomplete` e `illegible`;
  - `page-model.ts`: `textSegments`;
  - `service.ts` (auto): motor v6 y `FigureVerification` (identidad, fidelidad, pedagogía);
  - `AutoEvidenceSchema`: v6 y `marks.legible`.

  No hay migración, y los umbrales no cambian.
- **Pruebas:**
  - nuevas: unidad 14, BD 7 y PDF 3;
  - suite de unidad y BD: 1892 correctas y 13 omitidas;
  - PDF con Chromium: 52/52;
  - typecheck, lint (un aviso previo ajeno) y build correctos;
  - comparación local con las fichas reales: 4/4 figuras con píxeles idénticos ([QA](qa/figuras-originales/README.md));
  - E2E relevantes en escritorio y móvil (`visual-locator`, `magic-flow`, `render`, `document-workspace`): 13/14 a la primera.
    - El fallo fue un desborde transitorio de la lista de progreso a 320 px, en `document-workspace` móvil.
    - Al repetirlo una vez pasó. La rama no toca la UI.
- **Riesgos.**
  - El resultado depende de que el análisis nombre las marcas: la redacción real del analizador no está probada.
  - Siguen inciertos:
    - figuras que no son las primeras de su columna;
    - figuras gemelas;
    - escaneos.
- **Siguiente:** prueba real autorizada de 03, 06 y 07 con el análisis real.

## 2026-10-22 — E2E de escritorio y móvil: fallos previos cerrados y una regresión de la PR #53 corregida

- **Base.** La [PR #53](https://github.com/TinyChat-up/ADAPTAULA/pull/53) ya estaba integrada en `main` (`c1c1a96`): no admite commits. La rama `claude/hacer-magia-2` avanzó desde `main` y no se abrió una PR nueva sin autorización.
- **Reproducción, con Chromium 141.0.7390.37 (`/opt/pw-browsers/chromium`) y Playwright 1.63:**
  - los 4 fallos iniciales aparecen en `main`;
  - una línea base de `main` muestra 8 specs más con fallos previos;
  - `magic-flow` se detiene igual en `5476df9`.
- **Causas y correcciones:** ver [QA](qa/hacer-magia-2/E2E.md).
  - **Nombre de descarga «download».** Con el locale C, Chromium no escribe nombres con tildes; se reproduce sin Playwright. El navegador de las E2E se lanza con `LANG=C.UTF-8`, y el contrato de descarga se comprueba entero: `Content-Disposition`, nombre mostrado, nombre en Chromium y PDF que abre.
  - **Expectativas desfasadas** en `magic-flow`, `pricing`, `profiles`, `adaptation`, `teacher-workflow`, `materials` y `visual-locator`: etapas, cabecera editorial, desplegables, política 4A y copias.
  - **Datos incoherentes en `magic-flow`.** Una elección apoyada en una tabla necesita un modelo (ADR-023); el test la desliga en el análisis guardado y un test unitario valida el resultado.
  - **Carreras** (estilos emulados por CDP, keep-alive de `fake-supabase`).
  - **Visor PDF nativo**, ausente en Chromium headless.
  - **Caché `.next-e2e` obsoleta y compartida.**
- **Producto.** La PR #53 había reutilizado las clases `.ms-fields`/`.ms-field` del encabezado Nombre/Fecha, con lo que una ficha de una hoja salía en dos. Los campos de respuesta usan ahora `.ms-answer-field…`, con un test de regresión.
- **Pruebas:**
  - unidad y BD: 1871 correctas y 13 omitidas;
  - PDF real: 49/49;
  - typecheck, lint (un aviso previo ajeno) y build correctos;
  - E2E completas: 124/124 en escritorio y móvil (31,4 min; Chromium 141, `.next-e2e` limpia).
- **Sin llamadas de pago ni servicios remotos.**
- **Siguiente:** abrir una PR con estos ajustes cuando se autorice.

## 2026-10-21 — «Hacer magia» 2.0: recuperación localizada y estructura del original

- **Base y rama.** `origin/main` `5476df9`; #37 y #49–#52 MERGED. Rama `claude/hacer-magia-2`. Evidencia: prueba real v3 sobre `da04cf1` (3/8, 0,6674 USD). Originales y resultados fuera de Git.
- **Causas** (detalle en [QA](qa/hacer-magia-2/README.md)):
  - 01: comprobaciones sin atribución, o un bloque inválido que rompía el ensamblado, y por eso no había reparación posible;
  - 02, 04 y 05: el colapso de saltos simples en el render y la falta de campos y de ordenación;
  - 03: no hay especificación de polígono;
  - 06 y 07: `illustrationAvailability` devolvía «plan» con la función desactivada para todos;
  - 08: regeneración completa repetida con los mismos fallos.
- **Cambios:**
  - `generation-recovery.ts` (diagnóstico, criba y reparación local);
  - atribución en `generation-checks.ts`;
  - regeneración localizada con fusión en el orquestador (`GeneratorInput.only`);
  - guarda de firma sin progreso;
  - `structure.ts`, con las áreas `fields` y `sequence` y `<br>` estructural;
  - `support-policy.ts`, `assessment-safety.ts`;
  - `IllustrationWithheld` y `visualStopCode`, con copias nuevas.
- **Expectativas de pruebas cambiadas**, porque ahora menos generaciones son pagadas: «repair failed again» pasa a 2 generaciones; el límite de ciclos pasa a `[MAX-1, MAX]`; «the limit holds» se sustituye por «no progress… diagnosed».
- **Pruebas:**
  - `pnpm test`: 131 archivos, 1869 correctas y 13 omitidas;
  - PDF Chromium `tests/pdf/real-run-v3-matrix.test.ts`: 4/4;
  - typecheck correcto; lint sin errores (un aviso previo ajeno); `pnpm build` correcto.
  - E2E (`magic-flow`, `adaptation-states`, `render`; escritorio y móvil) con el Chromium instalado (`/opt/pw-browsers/chromium`, configuración temporal no versionada): 2 pruebas correctas, 4 fallidas y 4 sin ejecutar. Los fallos no proceden de esta rama. `magic-flow` espera las fases «Revisando el resultado»/«Lista», pero la copia de `main` dice «Comprobando el resultado»/«Ficha lista»; esta rama no toca esas fases. En `render`, el nombre de la descarga llega como «download» con este Chromium, que no es el que fija el proyecto. No se corrigen aquí.
- **Kit real v4, fuera de Git:**
  - una caché por modo y ejecución;
  - SHA-256 y rutas comprobados antes de gastar;
  - nunca reutiliza una salida;
  - topes por ficha y máximo de generaciones;
  - coste por etapa y comparación con 0,6674 USD.
- **Riesgos:**
  - la regla de evidencia de saltos puede unir líneas que el original separaba sin marca;
  - la poda solo actúa con repetición íntegra (≥ 0,8 por oración);
  - el borrador real de 01 no es recuperable, así que la mejora de 01 es probable, no demostrada.
- **Siguiente:**
  - prueba real con el kit v4, solo tras una autorización expresa;
  - polígonos acotados para 03;
  - decisión de producto sobre ilustraciones o entrega asistida para 06 y 07.

## 2026-10-20 — CLARO: coherencia estructural y legibilidad educativa

- Base `3e9dfd2`, #49, #50 y #51 confirmadas MERGED. Rama nueva `codex/claro-coherencia-visual`; [PR #52](https://github.com/TinyChat-up/ADAPTAULA/pull/52) abierta sin merge. Se congelaron ocho fichas sintéticas y sus referencias manuales en `017fe9e`; implementación fijada en `b203e69` antes de ejecutar cuatro fichas de reserva, sin adaptar reglas a sus resultados.
- Fallos antes/después: `0/0` aceptado en la marca cero; especificación resuelta con celda fuera de rango dibujada; figura separada de su consigna por un título (en el adversario PDF, hojas distintas); diez pares de etiquetas solapadas en recta densa. Tres unitarias y dos pruebas Chromium fallaron antes. La entrada inválida al renderer es una defensa adicional, no evidencia de un bypass de los loaders remotos.
- Se reutilizan MaterialSheet, SVG y CSS existentes, versión de renderer v5. Validación antes de dibujar, agrupación por referencias de uso exclusivo y rótulos de recta mayores alternados sobre/bajo el eje. Barras, cuadrículas, círculos, contenido, escala, sombreados y respuestas originales conservados. Sin cambio de modelo, prompt, política de aceptación de ilustraciones ni pipeline de Hacer magia.
- La célula mock sin números sigue como caso negativo explícito. Aviso docente `visual_semantics_unverified` para píxeles disponibles: disponibilidad técnica no prueba contenido. Evaluador de referencias manuales solo en `evals/claro-quality`, sin aprobar semántica de imágenes por alt, brief o revisión simulada. La comparación exacta no detecta toda respuesta parafraseada.
- Verificación local: 185 pruebas focalizadas (12 archivos), segundo lote 51 (cinco archivos, con solapamiento); 21 PDF reales, incluidos ocho documentos A4; repetición del corpus 10/10 para aislar medición de memoria; 10/10 E2E escritorio/móvil (visor, editor, comparación, conflictos, permisos y PDF), typecheck/build, lint sin errores (un aviso previo), escáner de secretos y diff-check. No suite completa ni Supabase/Vercel remoto.
- [QA, informe por ficha, PDFs antes/después y capturas](qa/claro-calidad/README.md). Las pruebas técnicas y las referencias escritas por el desarrollador no sustituyen revisión por docentes ni validan el generador real. Siguiente: evaluación docente de escala, espacios y esquema numerado; referencias verificadas por versión antes de ampliar aceptación automática. Sin merge.

## 2026-10-20 — Vista previa del PDF definitivo

- Base `origin/main` / `ef8c1bf`; comprobadas #49 y #50 fusionadas. Rama nueva `codex/vista-previa-pdf`; implementación `3d6379e`, [PR #51](https://github.com/TinyChat-up/ADAPTAULA/pull/51) publicada y abierta, sin merge. [Contrato, comandos, resultados y capturas](qa/vista-previa-pdf/README.md).
- Nueva acción «Vista previa de impresión» en ficha imprimible y editor guardado. Diálogo con PDF binario, contador físico, visor nativo y descarga del mismo Blob sin regenerar; vuelta a editar, preparación/error/reintento y alternativa de descarga sin visor. Sin automatizar preparación al entrar.
- Ruta de exportación existente: cabeceras de páginas/bytes/revisión desde el resultado validado, con privacidad/permisos intactos. Guardado/revisión explícitos, bloqueo de cambios pendientes y comprobación opcional de base (`version`) que devuelve `version_changed`/409 si otra versión sustituye a la abierta. Se conserva la cadena CLARO→HTML→Chromium→validatePdf; sin segundo compositor, dependencias, cuotas ni cambios de prompts/modelos.
- Integridad cliente: cuerpo completo, longitud, firma/cierre y revisión; una URL por vista, espera abortable acotada, liberación al cerrar/desmontar/cambiar y gracia de 60 s tras iniciar descarga. El abort del cliente no garantiza cancelar un render ya iniciado en servidor.
- Pruebas: 75/75 focalizadas unitarias/PGlite; 33/33 PDF Chromium real y revalidaciones acotadas tras fijar base. Caso exacto diez páginas lógicas→once físicas, tablas/figuras/claves, borrador tipografía/espaciado, revisión anterior y sin consumo ni mutación del original.
- Navegador Chromium 154 completo, motor PDF serverless 153: 16 casos escritorio/móvil verificados y uno tablet. Un fallo intermitente del caso previo de conflicto móvil al rellenar tras navegar se sincroniza con selección reactiva verificable: ambos tamaños pasan (2/2), sin cambiar la lógica del editor ni reintentos automáticos. Detalles de lotes/limitaciones en QA. Hash del Blob mostrado igual al descargado; navegación a hoja 11/zoom, recurso liberado y fallos inyectados. Capturas reales sin datos de alumnado.
- Typecheck, lint sin errores (un aviso previo), build, escáner de secretos y diff correctos. No suite completa, IA pagada, Supabase/Vercel remoto, Stripe, migración ni despliegue de producción. La 029 no se aplica.
- Límite: visor nativo dependiente del navegador; alternativa accesible comprobada, Safari/iOS y dispositivos físicos no comprobados. No validación pedagógica del generador ni del runtime Vercel. Siguiente acción: revisión/integración manual de esta PR y staging autorizado de PDF/infraestructura, sin merge automático.

## 2026-10-20 — Auditoría transversal y limpieza de prototipos obsoletos

- Base verificada: `origin/main` en `8a7e327`, PR #48 integrada; rama `codex/auditoria-limpieza-documentos`, [PR #49](https://github.com/TinyChat-up/ADAPTAULA/pull/49) abierta sin merge. La PR histórica #20 permanece abierta y no se modifica.
- [Informe y capturas actuales](qa/auditoria-2026-10-20/README.md): arquitectura, permisos, Storage, cuotas, datos, pedagogía, PDF, interfaz, dependencias y operación. Revisión local de módulos críticos y grafo de imports del código versionado; no certificación exhaustiva ni inspección de producción.
- Retirados `adaptation/corrections.ts`, `visuals/contracts.ts` y `ImageBriefSchema` antiguo, sin consumidores del producto y sustituidos por editor/ilustraciones actuales. Se retiran solo sus pruebas exclusivas. No se eliminan migraciones, prompts publicados, fixtures adversariales útiles, documentos, recursos de usuarios ni dependencias con uso legítimo.
- Corregidas afirmaciones de documentación que daban por implementados CSP global, cookies HttpOnly, Google, KaTeX, facturación/admin y CI. No se simula haber implementado esos controles.
- Riesgos pendientes: carrera de limpieza de Storage frente a finalización de una subida antigua (intercalación de código, sin incidente remoto observado); PDF en Vercel; capacidad/tiempo total de render; coherencia de figuras y etiquetas que los mocks no prueban. Una célula mock pide números que no están dibujados: prueba técnica útil, no evidencia pedagógica.
- Pruebas: 98/98 en primer lote de regresiones; 97/97 en integración/cuotas/Auth; 78/78 en contratos/visuales tras limpieza (con solapamientos). PDF real local 39/39; navegador 16/16 en escritorio/móvil con PGlite y proveedor simulado. Typecheck, build y escáner de secretos correctos; lint sin errores, un aviso previo. No se repite toda la suite.
- Navegador estándar no descargable por 403; E2E con Chromium serverless 153 ya disponible y argumentos seguros, configuración temporal fuera del repo. Un primer intento con aislamiento deshabilitado falló por ausencia de Origin y se descartó; no se debilitó el guard del producto.
- Dependencias: 0 advisories de producción; `braces@3.0.3` en herramientas de desarrollo presenta un aviso alto sin parche publicado. No se fuerza una actualización incompatible.
- Recomendados skills de ideación y aplicación a CLARO, más checklist pedagógico específico; Drive/Dropbox/Box son opcionales para archivos y no mejoran por sí mismos la pedagogía. No se instala ni activa ningún conector ni se llama a modelos pagados. Supabase/Vercel remoto, Stripe y producción intactos.
- Siguiente acción precisa: revisar esta PR; corregir A1 con prueba de concurrencia/recuperación antes de avanzar a la validación de infraestructura autorizada. No hay merge automático.

## 2026-10-20 — Descarga PDF recuperable ante una conexión interrumpida

- Base original: `origin/main` (`e37951a`), rama `codex/pdf-descarga-interrumpida`, [PR #48](https://github.com/TinyChat-up/ADAPTAULA/pull/48). Integrada después la PR #47 en `main` (`400fc96`) mediante resolución de conflictos de documentación; no se modificó su rama.
- Defecto reproducido: el servidor podía responder con cabeceras PDF y cerrarse la conexión antes de completar el cuerpo; `response.blob()` rechazaba y la interfaz quedaba en «Preparando el PDF…».
- Corrección: la lectura del cuerpo devuelve un error comprensible y el componente captura fallos inesperados del navegador para liberar el estado de espera. El renderer, CLARO, documentos y contratos PDF no cambian.
- Verificación local: prueba focalizada falló antes y pasó después (8/8); ESLint focalizado, typecheck, build y `git diff --check` correctos. No se repitió la suite completa ni se consumieron APIs de IA.
- Pendiente: ejecutar el PDF real de CLARO en Vercel con una ficha sintética cuando exista staging autorizado; esta corrección no lo valida.

## 2026-10-17 — Adaptaula 2.0, etapa 5B fase A

- Base `origin/main` en `e37951a` tras verificar #46 fusionada; rama `codex/adaptaula-2-staging-5b`. No se ejecutó la fase B: sin consultas a Supabase/Vercel de staging, migraciones remotas, correos ni llamadas de IA.
- `scripts/staging/inspect-schema.sql` comprueba en solo lectura borradores 025, cuotas 026, RLS y baja 027/028, firma vulnerable ausente y buckets privados. Tres tests PGlite prueban estado sano, 027 heredada antes/después de 028 y deriva comercial. Historia de migraciones se consulta aparte si existe; los objetos efectivos mandan.
- `scripts/staging/pdf-probe.mjs` prepara una descarga autenticada en Vercel con dos identidades ficticias y PDF sintético entregado; sin bandera/autorización/variables no conecta. Verifica 401/200/404, PDF A4, páginas, texto sintético, cabeceras y duración sin guardar contenido. La ruta PDF añade ID de solicitud y logs técnicos acotados; se retiró el detalle libre de errores de Chromium de logs.
- Prueba RLS real ampliada para denegar RPC directa de baja; **preparada, no ejecutada**. El procedimiento de staging cubre correo/redirects, Storage, cuotas, exportación y canales de baja. En la suite general aparecieron 8 fallos preexistentes: la prueba de ilustraciones suponía imágenes Max activas contra la política 026, y una prueba UI interpretaba una clase de hover como estilo principal. Se corrigieron **solo las fixtures/expectativas de test**, sin activar imágenes ni cambiar producto.
- Verificación local: typecheck, lint, build, escáner de secretos, 1803 pruebas aprobadas (13 omitidas), `smoke:raster` y `smoke:pdf` (39 pruebas, ruta PDF real local). Traza PDF: 343 ficheros/116,6 MB; pico RSS de Chromium local 170 MB entre 21 fixtures, duración de render máxima 215 ms. Son medidas de esta máquina, no de Vercel. Fase B y eliminación física pendientes. [Detalle](qa/adaptaula-2-etapa-5b/README.md).

## 2026-10-17 — Adaptaula 2.0, etapa 5A: exportación y solicitud de baja

- #45 fusionada en `5317031`; [PR #46](https://github.com/TinyChat-up/ADAPTAULA/pull/46) abierta desde `codex/adaptaula-2-datos-5a`. La evidencia disponible solo acredita 027 en PGlite; no se consultó ni modificó Supabase remoto. Se corrigió 027 para instalaciones nuevas y se añadió 028 para cerrar la firma insegura si un entorno ya tenía 027.
- `/app/uso` ofrece descarga JSON autenticada y solicitud de eliminación con frase de confirmación y contraseña reciente. Descarga de espacios personales de miembro único; contenido de compartidos excluido. RLS para filas y objetos, límite de tamaño/filas, rate limit y SHA-256; sin URL pública persistente. La solicitud queda en tabla propia, idempotente y de lectura exclusiva para el titular. No borra Auth ni documentos: el flujo completo depende de orquestación recuperable de Storage y revisión jurídica.
- El cron de subidas abandonadas ya existía. No se añaden purgas para borradores, PDFs, registros técnicos ni usuarios activos porque sus plazos no están aprobados. [QA, capturas y despliegue](qa/adaptaula-2-etapa-5a/README.md).
- La revisión de cierre reprodujo una vulnerabilidad: `authenticated` podía invocar directamente la RPC sin contraseña. Tras el arreglo solo `service_role` ejecuta la firma con ID derivado de Auth en servidor; se mantiene la verificación aislada de contraseña, el origen y la frecuencia. La versión heredada sin argumentos se elimina mediante 028. Las solicitudes preexistentes en un entorno que hubiera aplicado 027 deben revisarse manualmente; no se consideran verificadas por contraseña.
- Verificación de cierre: PGlite y E2E focalizados, Axe WCAG 2.2 AA y reflujo a 320 px/200 %, typecheck, lint, build, escáner de secretos y `git diff --check`. Los detalles y resultados están en [QA 5A](qa/adaptaula-2-etapa-5a/README.md). No se ha ejecutado la suite completa ni se ha probado Supabase o Vercel remoto.
- Sin modelos pagados, Stripe, Supabase remoto, usuarios reales ni cambios pedagógicos.

PR #45: integrada en `5317031` (base de 5A).

PR de esta entrega: [#44](https://github.com/TinyChat-up/ADAPTAULA/pull/44), abierta y sin merge.

Registro compartido entre Codex y Claude Code. Añadir una entrada por bloque: base, rama/PR, cambios, verificaciones, límites y siguiente acción. Nunca incluir secretos, materiales privados o datos del alumnado.

## 2026-10-17 — Adaptaula 2.0, etapa 4B: experiencia pública y primera ficha

- Base verificada: PR #44 fusionada en `c925c33`; rama nueva desde main. Se reutilizan Auth, componentes visuales, datos de planes, CLARO como referencia visual y la subida existente.
- Landing y «Cómo funciona»: demostración sintética con alternancia original/adaptación/comparación/revisión, cinco pasos reales, avisos honestos. Onboarding reducido a una pantalla con capacidades actuales de `workspace_usage` y primera subida por defecto. Auth reorganizada conservando acciones y seguridad.
- Verificación: 8 E2E focalizados (escritorio/móvil), 32 unitarias, typecheck, lint de área modificada, build y escáner de secretos correctos; capturas reales en [QA 4B](qa/adaptaula-2-etapa-4b/README.md). Sin paid AI, Stripe, Supabase remoto, cambios de modelos/prompts, datos reales ni recolección.
- Siguiente: integrar manualmente esta PR tras revisar los resultados; comprobar correos de Auth y precios efectivos en staging.

## 2026-10-17 — Adaptaula 2.0, etapa 4A: política comercial y límites reales

- Base comprobada: #43 fusionada en `5867d30`; rama `codex/adaptaula-2-planes-cuotas` desde main. No incluye 4B.
- Migración 026 idempotente y seed: cuotas Free 1/2, Pro 15/30, Max 30/50, perfiles 2/30/100 y páginas 5/15/25; precios 0/24,90/49,90 €/mes IVA incluido. Catálogo nuevo sin imágenes ni precios Stripe. Filas anteriores con referencias o IDs de Stripe preservadas y retiradas del catálogo; suscripciones y consumo intactos.
- `/precios` dinámica con tres planes, sin contratación ni importes anuales; cuenta con avisos de cuota real y renovación. Reflow de precios/cabecera corregido tras detectar desbordamiento al 200 %.
- Verificación: 134 pruebas focalizadas unitarias/PGlite y 14 E2E distintos superados; typecheck/build correctos; lint sin errores (un aviso preexistente); escáner de secretos correcto. Capturas reales de escritorio/móvil y limitaciones en [QA 4A](qa/adaptaula-2-etapa-4a/README.md).
- No se inspeccionaron clientes reales ni se aplicaron migraciones remotas. No APIs pagadas, Stripe, cambios de modelos/prompts ni validación pedagógica real. Las condiciones comerciales anteriores requieren revisión antes del despliegue autorizado.
- Siguiente: revisar e integrar 4A manualmente; después implementar 4B sobre main. No merge automático.

## 2026-10-17 — Adaptaula 2.0, etapa 3B: perfiles y Plan y cuenta

- **Base:** `origin/main` / `9f064ef`, #41 y #42 confirmadas MERGED por GitHub. Rama nueva `codex/adaptaula-2-perfiles-cuenta`. Entorno existente reutilizado con la skill de setup; ninguna dependencia nueva. Instrucciones, continuidad, arquitectura, UX, seguridad y guía local Next de formularios leídas.
- **Implementado:** directorio con búsqueda local por alias/filtro real de curso, capacidad del plan, áreas/intensidades progresivas y resumen existente. Conserva CRUD, duplicación y dimensiones. Lector sin controles de escritura; límite impide ofrecer duplicación. Cuenta con análisis/adaptaciones/perfiles separados, disponibles y periodo, edición validada de nombre propio y feedback, contraseña y cierre de sesión existentes.
- **Seguridad:** nombre mediante sesión, Zod, `profiles.full_name`, RLS y grants actuales. No acepta otro ID ni columnas del navegador, no usa admin y confirma fila antes del éxito. Perfil inexistente/inválido se rechaza antes de consultar adaptaciones. No cambia cuotas, precios, pipeline, modelos/prompts, CLARO, comparador, borradores, originales, RLS, Stripe ni Supabase remoto. Sin migraciones ni llamadas pagadas.
- **Defectos comprobados:** UUID inválido llegaba a la consulta del historial y daba error en vez de 404; corregido el orden de carga. Área de apoyos desbordaba con texto al 200 %: grid y texto acotados. Enlace inicial a `/forgot-password` redirigía por sesión activa: se usa `/reset-password`, que autentica y conserva Auth existente. Corregidas carreras del arnés al capturar URL/cerrar sesión y aserción del resumen que buscaba un nombre de preset inexistente.
- **Pruebas:** 82/82 focalizadas (seis archivos, PGlite), 26 escenarios E2E distintos aprobados (16 perfiles existentes + 10 perfiles/cuenta/workspace/editor actuales). Typecheck, lint completo y build PASS; único aviso lint previo `_id`. Escaneo de secretos PASS. Capturas reales en escritorio/móvil inspeccionadas; axe, teclado, colores forzados, movimiento reducido y 320 px/texto 200 %. Editor descarga PDF real de un documento sintético y conserva original/generada. No validación pedagógica de Hacer magia real ni suite completa.
- **Excepción de ensayo:** se interrumpió un intento del spec histórico `teacher-workflow` al esperar el encabezado antiguo «Actividades detectadas». No se cuenta como aprobado ni se cambia producto para satisfacerlo. Se completaron los recorridos vigentes `document-workspace` y `sheet-editor`; actualizar el spec histórico queda pendiente.
- **Evidencia:** [QA y seis capturas](qa/adaptaula-2-etapa-3b/README.md). Fixtures y cuentas sintéticas, PGlite/Supabase simulado local, STANDARD/PREMIUM mock, imágenes desactivadas. Sin credenciales nuevas ni servicios externos.
- **Límites:** búsqueda sobre perfiles cargados, sin paginación nueva ni versiones/autoguardado de perfiles. Nombre de app en `profiles`, sin sincronizar metadatos Auth. Entrega de correo y Auth/Vercel remoto no comprobados. Misma selección de seis materiales recientes desde un perfil; no se amplía su contrato.
- **Publicación:** [PR #43](https://github.com/TinyChat-up/ADAPTAULA/pull/43), abierta sin merge. Implementación `ed2616f`, documentación/capturas `7faf9dd`.
- **Siguiente:** revisar esta entrega 3B; después etapa 4 (pantallas públicas y política comercial) mediante migración y pruebas propias, manteniendo los precios/cuotas actuales hasta entonces.

## 2026-10-16 — Adaptaula 2.0, etapa 3A: mesa, biblioteca e historial

- **Base:** PR #41 MERGED comprobada en GitHub (`740e2db`), rama `codex/adaptaula-2-mesa-biblioteca-historial` desde main limpio. Leídos AGENTS/CLAUDE, estado, roadmap, producto, arquitectura y UX. #41 y otras PR no modificadas.
- **Implementación:** mesa reordenada por atención, nuevo material, trabajo, preparado y reciente, con uso real discreto. Biblioteca con búsqueda SQL por título, curso, filtros existentes y orden; controles secundarios en desplegable nativo, sin desbordamiento a 320 px/texto 200 %. Historial muestra origen, fechas, versión generada y accesos a comparar/editar/descargar según estado y rol. La ficha de material conserva su propia lista de adaptaciones. Fallo de consulta de adaptaciones ya no equivale a vacío.
- **Integridad:** materiales aún en subida excluidos siempre, incluso con URL manipulada; consultas scoped al workspace y RLS existente. Sin backend de adaptación nuevo, pipeline, CLARO, borradores, cuotas, RLS, migraciones, Stripe ni APIs de pago. Políticas Free/Pro/Max objetivo siguen para etapa 4; 3B queda pendiente.
- **Defectos reproducidos:** campos selectores y botones desbordaban en lectura ampliada; un enlace a una ancla de adaptaciones inexistente se retiró; título y acciones del historial se comprimían en una sola línea. El primer control nativo de filtros se cerraba durante la elección del curso por controlar React su estado `open`; se dejó bajo control nativo. Un ensayo de análisis simulado agotó una espera, luego el mismo escenario pasó sin cambios de pipeline.
- **Verificación:** 92 pruebas focalizadas/PGlite + 2 pruebas de acciones del historial, seis E2E escritorio/móvil distintos y dos repeticiones focalizadas de biblioteca tras ajustar el desplegable. Typecheck, lint, build y escaneo de secretos PASS; aviso previo `_id` de lint. Capturas inspeccionadas, axe, teclado/foco, colores forzados, reduced motion y 320 px/texto 200 %. Ver [QA y seis capturas](qa/adaptaula-2-etapa-3a/README.md). Los documentos y cuentas son sintéticos y la adaptación preparada, determinista; no validan modelos reales.
- **Publicación:** [PR #42](https://github.com/TinyChat-up/ADAPTAULA/pull/42), abierta y sin merge. Implementación `7248afe`, QA `323be71`.
- **Límites/siguiente:** biblioteca limitada a 200 resultados, historial a 100 recientes y ambos lo dicen. Falta paginación completa y explorador de todas las revisiones. Revisar 3A antes de 3B (perfiles y Plan y cuenta); etapa 4 comercial solo después. Sin merge automático.

## 2026-10-16 — Adaptaula 2.0, etapa 2B: comparación y edición contextual

- **Base:** `origin/main` / `330cb4f`, #40 MERGED confirmada. Rama nueva `codex/adaptaula-2-comparacion-editor`; no se modifica otra PR ni se hace merge. Continuidad, arquitectura, UX, QA anterior e instrucciones leídas; entorno existente reutilizado con la skill de setup, sin dependencias nuevas.
- **Implementado:** ruta privada `/comparar`, original y CLARO en paralelo/alternancia móvil, zoom/páginas independientes, generada frente a último borrador guardado y descarga de versión explícita. Editor existente dentro del workspace 2A, selección contextual por papel/teclado/selector, panel plegable, presentación global progresiva, acciones y feedback junto a los ajustes. Conserva guardado, recuperación, aviso pedagógico, deshacer/rehacer y PDF real.
- **Integridad:** misma proyección/renderer y CSS académico; props opcionales solo para navegación/selección en pantalla. Asociación de actividad verificada contra la proyección antes de habilitarla. No serializa claves/notas ni rutas privadas; borrador inválido no se presenta como descargable. Original y generada sin cambios. No schema, RLS, cuotas, precios, modelos/prompts, Stripe ni Supabase remoto.
- **Defectos reproducidos y corregidos:** recargar tras conflicto mediante Link a la misma URL retenía el estado local (prueba del botón real falló antes del arreglo); ahora recarga completa con confirmación nativa. Selector/alternancia desbordaban a 320 px/texto 200 %; contenedores acotados y controles con reflujo. Se verifican las dos vistas ampliadas.
- **Pruebas:** 144/144 focalizadas (11 archivos, incluye integración PGlite), 9/9 PDF focalizado; smoke PDF posterior incluye 39/39 pruebas (no sumar las 9 de nuevo), traza y petición real local. 12/12 E2E distintos (escritorio/móvil: comparación, permisos, conflicto, editor y workspace previos); recorrido principal repetido 2/2 tras último ajuste visual y ampliación de comprobación de texto. Typecheck, lint completo, build, smoke raster/PDF y escaneo de secretos PASS. No suite general de aplicación. Capturas reales inspeccionadas; axe, teclado/foco, reduced motion, colores forzados y reflujo. No certificación WCAG ni validación Vercel.
- **Evidencia:** [QA, ocho capturas y comandos](qa/adaptaula-2-etapa-2b/README.md). PDF propio de dos páginas, cuentas ficticias y proveedor simulado; documento generado sembrado como fixture determinista. La exportación es real; Hacer magia con modelos reales sigue sin validarse. Sin llamadas pagadas.
- **Límites:** páginas lógicas de CLARO pueden diferir de saltos físicos del PDF; último borrador de la base actual, sin historial visual completo/autosave; figuras/tablas/opciones/estructura protegidas. No se promete validación pedagógica del contenido escrito por un docente.
- **Publicación:** [PR #41](https://github.com/TinyChat-up/ADAPTAULA/pull/41), abierta y sin merge. Código `93a5e68`, QA `447a494`; preview Vercel pendiente al publicar.
- **Siguiente:** revisión de la PR 2B y, tras integración explícita, etapa 3 (mesa docente, biblioteca, perfiles, historial y cuenta). Mantener APIs pagadas y experimentos pospuestos.

## 2026-10-16 — Adaptaula 2.0, etapa 2A: workspace documental

- **Base:** `origin/main` / `a6474a7`; #39 MERGED verificada por API y Git. Rama nueva `codex/adaptaula-2-workspace`; #20 no se modifica. Leídos AGENTS/CLAUDE, continuidad, arquitectura, UX, seguridad y guías locales de Next. Reutiliza los fundamentos de etapa 1 y sus referencias de diseño, sin código externo ni dependencias nuevas.
- **Implementado:** `components/workspace/` compone original/panel sobre las rutas existentes. Visor privado de una página, zoom relativo al ancho, ajuste, navegación y recuperación ante error. Papel sólido y visible al recorrer el panel en escritorio; panel ocultable sin desmontar formularios/polling y acceso con foco al siguiente paso. Subida por arrastre/explorador, nombre/peso, cambio/quitar, validación y estados de red reales. Resumen determinista de apoyos del perfil; detalles secundarios progresivos. Retirado el visor antiguo, sin renderer paralelo.
- **Seguridad y estados:** los Server Components pasan solo cuatro metadatos del archivo al visor, nunca la fila completa. La cuenta de lectura observa el análisis sin despachar trabajos ni mostrar acciones de escritura. Se conserva autorización de servidor; ninguna modificación de RLS. Estado en cola sin animación de procesamiento ficticia.
- **Verificación:** 146/146 focalizadas (nueve archivos; componentes, importaciones, editor, materiales/cuotas/borradores PGlite), 9/9 PDF Chromium, 40/40 escenarios E2E distintos en lotes sobre escritorio/móvil. Componentes y recorridos afectados repetidos tras ajustes; no sumados de nuevo al total. Typecheck, lint y build PASS; un aviso previo `_id` en lint. Smoke raster/PDF PASS sobre artefacto local. Axe, teclado, foco, 320 px/texto 200 %, error/reintento del visor, permisos 404/401, rol lector, integridad SHA del original, editor guarda/recupera/deshace/rehace/descarga PDF.
- **Defectos reproducidos y resueltos durante la entrega:** carga del raster anterior a hidratación mantenía el estado «Cargando»; aviso largo desbordaba en 320 px/texto 200 %; serialización de `storage_path` en props no visibles (regresión E2E antes/después). Dos carreras del arnés se corrigen esperando redirect y consumo de reanálisis; fixture de documento listo sustituida por un MaterialDocument sintético válido. No se relajan cuotas, guardas o comprobaciones de PDF.
- **Evidencia:** [capturas reales, comandos, alcance y límites](qa/adaptaula-2-etapa-2a/README.md). Diez capturas con PDF propio de dos páginas, cuentas ficticias y proveedor simulado. El análisis fijo del doble no describe fielmente el PDF: no es validación pedagógica del generador ni revisión docente. El bloqueo visual simulado se conserva y no entrega PDF; la descarga se comprueba mediante el editor con documento determinista válido.
- **Límites:** raster existente a 110 ppp, sin OCR/capa de texto nueva ni medición de documentos grandes en Vercel. Zoom relativo al contenedor, no escala física. Editor, vista de adaptación y PDF siguen en sus rutas; el comparador y herramientas contextuales nuevas son **2B pendiente**. No prompts/modelos, pipeline, CLARO interno, cuotas/planes, Stripe, migraciones, Supabase remoto, APIs pagadas ni recopilación de correcciones.
- **Publicación:** [PR #40](https://github.com/TinyChat-up/ADAPTAULA/pull/40) abierta desde la rama indicada. Implementación/pruebas `7488ab9`, documentación/capturas `3c33eed`. Sin merge.
- **Siguiente:** revisar e integrar 2A antes de iniciar 2B sobre main actualizado. Reutilizar estos slots y el editor CLARO de #38; no implementar un segundo editor.

## 2026-10-15 — Adaptaula 2.0, etapa 1: fundamentos y navegación

- **Base:** `origin/main` / `7e5ef52`, PR #38 integrada y confirmada también por API. Rama nueva `codex/adaptaula-2-fundamentos`. #20 era la única PR abierta antes de esta entrega; no se modifica. Lectura de AGENTS/CLAUDE, estado, roadmap, producto, UX, arquitectura y guías locales Next 16.3.
- **Implementado:** tokens semánticos y superficies propias, componentes base renovados, lateral plegable con texto y preferencia SSR, ubicación por sección, navegación móvil flotante, diálogo accesible y cierre al pasar a escritorio. `ActionBar` en el editor CLARO existente, sin cambios de datos/renderer. Foco, contraste, reduced-motion/reduced-transparency, forced-colors, alto contraste y reflujo. Sin dependencia nueva.
- **Referencias:** navegador Chromium sobre Bencho y Apple. Red bloqueada inicialmente; tras guardar dominios preservando la configuración existente y aplicarse el acceso, las páginas se pudieron estudiar. `/blocks` de Bencho devuelve 404; catálogo en `/`, ejemplos concretos disponibles. Principios y decisiones en QA, ningún código/asset externo importado. API de GitHub también recuperada.
- **Pruebas:** 129/129 focalizadas (17 nuevas de componentes, contexto y contraste), 9/9 PDF Chromium, 8/8 E2E escritorio/móvil. Typecheck, lint y build PASS; solo aviso previo `_id`. Axe en recorridos existentes y preferencias, 320 px/texto 200 %, foco móvil no tapado, editor guarda/recupera/exporta y conserva original. Modelos simulados/fixtures sintéticos; ninguna validación pedagógica de Hacer magia real.
- **Correcciones de verificación:** resumen lateral visible al plegar por cascada CSS, corregido. Nombre accesible de Perfiles conservado en texto sr-only para no coincidir con selector amplio de campo de pruebas. Indicador local Next interceptaba el clic inferior de un test: botón verificado por teclado, indicador oculto solo en capturas. Tipos temporales generados por Next y caché aislada retirados antes del check final; dos llamadas React.createElement del test corregidas para lint. No se debilitan aserciones de permisos, cuotas o PDF.
- **Evidencias:** [QA, capturas y comandos](qa/adaptaula-2-etapa-1/README.md). Dirección integral en [ADAPTAULA_2.md](ADAPTAULA_2.md); ADR-030. Se actualizan producto, UX, roadmap y estado con alcance implementado/pending separado.
- **Límites:** modo claro; contexto del shell es de sección, no título/estado inventado de un job. Workspace completo, comparación, reorganización específica de pantallas y precios/cuotas nuevos quedan para etapas posteriores. Sin migraciones, prompts/modelos, consumo de APIs pagadas, Stripe, Supabase remoto, entrenamiento ni cambios de CSS/renderer de CLARO.
- **Publicación:** [PR #39](https://github.com/TinyChat-up/ADAPTAULA/pull/39) abierta desde `codex/adaptaula-2-fundamentos`. Commits de implementación `40d4e21` y `c7338d6`, evidencia `464f169`; sin merge.
- **Siguiente:** revisión humana de esta primera PR; etapa 2 desde main actualizado tras integración, concentrada en documento y herramientas contextuales. Sin merge automático.

## 2026-10-15 — Editor docente mínimo operativo

- **Base y rama:** `origin/main` / `b192735`, nueva `codex/editor-docente-claro`. El remoto ya incluía el merge de #37 al iniciar; no se modificó ni fusionó esa PR. Leídos AGENTS/CLAUDE, estado, roadmap, arquitectura, adaptación, UX y seguridad.
- **Reutilizado:** MaterialDocument, roles/workspace, loader de recursos privados, CLARO, exportación Chromium y guardas del PDF. Existían versiones/vista/PDF y edición del plan, pero no editor de la ficha entregada. `sheetModel` pasa a un módulo puro compartido/reexportado: sigue habiendo una única llamada de producción a `buildRenderModel`.
- **Implementado:** ruta `/app/adaptaciones/[id]/editar`, acceso desde vista, enunciados, cuatro ajustes de presentación, líneas/caja, vista A4 ajustable, undo/redo acotado, guardado/revisión, recuperación y PDF de esa revisión. Estado de cambios, errores conservando edición y rechazo de conflictos entre pestañas. La ficha generada y su PDF no cambian.
- **Persistencia:** migración 025, solo PGlite local: revisiones append-only separadas, base/autor/fecha/aviso, RLS de miembros, RPC autenticada con rol de escritura y bloqueo/versión optimista. Parches Zod cerrados, validados antes de guardar y de renderizar. Sin acceso admin nuevo ni cambios de cuota/AI runs.
- **Seguridad pedagógica:** todo enunciado cambiado requiere aviso/reconocimiento explícito de comprobación; nunca validado automáticamente. Sin edición de tablas, figuras, opciones, pasos, requisitos ni claves. La clave/notas se excluyen del cliente y del modelo de alumno. No se promete detectar errores/respuestas escritos manualmente. La numeración de CLARO permanece en una línea al ampliar texto.
- **Pruebas:** 94 focalizadas en ocho archivos; 9 PDF con Chromium real en dos archivos; 2 E2E desktop/mobile con guardado, recuperación, descarga y original intacto; controles sin incidencias graves/críticas de axe. Typecheck, lint y build PASS (aviso previo `_id` en lint). No suite completa ni validación pedagógica del generador real. Lint inicial incluyó la caché temporal de Next; retirada la salida generada, el comando normal pasó. Ajustes de tsconfig generados por Next retirados del diff.
- **Evidencia:** [alcance, comandos y capturas sintéticas](qa/editor-docente/README.md); PDFs y capturas adicionales en `/workspace/artifacts/editor-docente/`.
- **Límites:** sin autosave, historial navegable o publicación como versión canónica; páginas lógicas en pantalla y paginación física al exportar. Migración remota/despliegue pendientes. No APIs pagadas, Supabase remoto, Stripe, entrenamiento, prompts/modelos ni cambios de producción desplegada.
- **Publicación:** implementación `458d79e` publicada en `codex/editor-docente-claro`. La creación de PR devolvió `Forbidden` por GraphQL (`gh pr create`) y REST POST `/pulls`, incluso con ejecución de red autorizada. No hay número de PR confirmado ni merge. [Formulario de apertura](https://github.com/TinyChat-up/ADAPTAULA/pull/new/codex/editor-docente-claro); descripción preparada en `/workspace/artifacts/editor-docente/DESCRIPCION_PR.md`. Siguiente acción: abrir/revisar esta primera entrega y probar su uso con docentes antes de ampliar la edición.

## 2026-10-15 — Fase III: calidad pedagógica y referencias docentes (experimental)

- **Base y rama:** `origin/main` en `370a9d8`; la PR #36 está integrada. Rama nueva: `claude/fase-3-calidad-pedagogica`.
- **Material:**
  - 8 fichas originales y una guía docente enviadas por el usuario, extraídas en modo solo lectura **fuera de Git**, con sha-256
    registrados.
  - División fijada antes de leerlas en detalle: desarrollo 01, 02, 04, 06 y 08; reserva 03, 05 y 07.
  - La guía solo alimenta la clave de corrección.
  - Sin datos de alumnado.
- **Cambios** (`evals/pedagogical-quality/`):
  - `contract.ts`: referencia, original, adaptación, estado docente y resultado;
  - `evaluate.ts`: criterios A–E sobre `src/lib/adaptation/text.ts`;
  - `adapter.ts`: adaptador controlado, sin acceso a la clave;
  - `mutations.ts`: 16 tipos de error;
  - `figure-review.ts`: revisión humana de figuras ligada a material, página, región y recorte visto;
  - `cases.ts`, `fixtures.ts` (6 fichas propias), `metrics.ts` y `run.ts` (`pnpm eval:pedagogy`);
  - `tests/unit/pedagogical-quality.test.ts` y una prueba nueva en `tests/unit/boundaries.test.ts`.
- **Ajuste durante el desarrollo:**
  - El control de copia literal del plano fallaba porque la frase de una respuesta ya estaba impresa en otra pregunta.
  - Las frases impresas en el original pasan a ser datos, como los números.
  - Falsos bloqueos en desarrollo: 3/15 → 0/15.
- **Resultados** (referencias sintéticas provisionales; ninguna validada por un docente):
  - **Propias:** 37/37 errores verificables y 0/18 falsos bloqueos.
  - **Desarrollo:** 52/52, 0/15, fugas 12/12 y figuras 13/13.
  - **Reserva**, ejecutada una vez con la reserva congelada por sha-256: 28/29, 0/9, fugas 8/8 y figuras 7/7.
    - No detectado: tabla de gramática sin la petición de rasgos, porque la cabecera seguía impresa.
  - **Errores no verificables:** 0/14 detectados en total; todos llegan como pendientes para el docente.
- **Entregado al usuario fuera de Git:**
  - paquete de revisión `revision-docente-fase3.html`, con la referencia, la adaptación de referencia, la candidata puntuada y
    ejemplos incorrectos de cada ficha;
  - `ficha-evaluacion.csv`.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/pedagogical-quality.test.ts tests/unit/boundaries.test.ts tests/unit/figure-geometry-v2.test.ts tests/unit/adaptation-review.test.ts tests/unit/pedagogical-equivalence.test.ts`
    → **96/96 PASS**;
  - `pnpm typecheck` PASS;
  - `pnpm lint`: 0 errores (sigue el aviso previo `_id`);
  - `pnpm eval:pedagogy` sobre las propias, el desarrollo y la reserva.
  - No se ejecutaron suite completa, build, SQL, modelos de pago ni Stripe.
- **Riesgos:**
  - El mismo autor escribió referencias, adaptaciones, errores y reglas.
  - La reserva es pequeña.
  - Los patrones de fuga son manuales.
  - D y E siguen siendo humanos.
  - No se ha probado el generador real.
- **Siguiente acción:** registrar la revisión del docente (ROADMAP §12) y medir el generador contra las referencias revisadas.

## 2026-10-15 — Fase II: recuperación geométrica de figuras (prototipo)

- **Base y rama:** `origin/main` en `ae603e6`; la PR #35 está integrada. Rama nueva: `claude/fase-2-geometria-figuras`.
- **Corpus:** las diez fichas sintéticas externas, en copias y fuera de Git. Línea base Fase I reproducida: 1/10 candidatas y 0
  recortes.
- **Causas medidas en el marco enderezado:**
  - zonas a todo el ancho que colapsan con dos columnas (05);
  - etiquetas a más de 4 mm (01);
  - partes separadas (04);
  - firma de barra rota por una mota (02);
  - recta en la página sin enderezar (03);
  - sin evidencia para el reloj (08);
  - «Mirael» (10);
  - B sin leer por el OCR (09).
- **Cambios** (`evals/visual-location/geometry.ts`, `locate-v2.ts`, `geometry-cases.ts`, `geometry-eval.ts`):
  - localizador autónomo `figure_geometry@v2` (sin caja humana) con enderezado y coordenadas de vuelta al original;
  - zonas por columna y ancla tolerante de respaldo;
  - figura con sus partes y etiquetas, sin contar las letras de la consigna;
  - exclusión de reglas verticales y sombras de escáner;
  - recuadros vacíos solo si la consigna nombra un rectángulo;
  - firmas: barra (rechaza tablas y partes desiguales), recta (rechaza barras), esfera, polígono y cuadrícula.
- **Ajustes durante el desarrollo:**
  - métrica de etiquetas por centro de caja (la caja tipográfica es mayor que la tinta);
  - exigencia de todas las etiquetas para «correcta»;
  - restos OCR («|», «x=») no cuentan como texto corrido;
  - umbral de tinta central de la esfera (la prueba sintética lo detectó).
- **Resultados:**
  - **Corpus:** 9/10 correctas, 0 erróneas; 09 queda por OCR.
  - **Desarrollo geométrico:** 5/6 correctas, 5/5 negativas rechazadas.
  - **Reserva** (una vez, sin ajustar después): 2/6 correctas, 1 candidata en la negativa de respuesta dibujada, 4/5 negativas
    rechazadas.
  - **Recortes aprobados:** 0 en todas las ejecuciones.
  - **Rendimiento:** geometría 153 ms/página (mediana) en el corpus; pico RSS 509 MB.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/ocr-*.test.ts tests/unit/visual-location-*.test.ts tests/unit/figure-geometry-v2.test.ts tests/unit/boundaries.test.ts tests/unit/visual-boundaries.test.ts`
    → **144/144 PASS**;
  - `pnpm typecheck` PASS;
  - `pnpm lint`: 0 errores (sigue el aviso previo `_id`);
  - `pnpm eval:geometry` sobre el corpus, el desarrollo y la reserva.
  - No se ejecutaron suite completa, build, SQL, modelos de pago ni Stripe.
- **Riesgos:**
  - Las diez fichas y el desarrollo geométrico sirvieron para ajustar.
  - La reserva es pequeña y sintética.
  - La geometría no detecta respuestas dibujadas, por lo que el bloqueo semántico es imprescindible.
  - El reconocimiento de formas depende de palabras de la consigna.
- **Siguiente acción:** fase de calidad pedagógica (ROADMAP §11).

## 2026-10-15 — Fase I: mejora real del reconocimiento de fichas (piloto OCR)

- **Base y rama:** `origin/main` en `153721a`; la PR #34 está integrada. Rama nueva: `claude/fase-1-reconocimiento-ocr`.
- **Corpus:**
  - ZIP de diez fichas sintéticas adjuntado por el usuario y extraído fuera del repositorio;
  - originales en solo lectura, evaluación sobre copias y SHA-256 de los 35 ficheros verificado al terminar.
  - **Línea base reproducida exactamente:** 36/44 etiquetas, 7 perdidas, 1 confundida y 7 espurias; WER 11,6 % y CER 3,8 %;
    16/20 consignas encontradas, 15 asociadas, 1 sin verificar; 1/10 candidatas.
- **Diagnóstico con evidencia:**
  - PSM 8 inventa «Los» o «Lol» a partir de una C;
  - los 3 y 9 del reloj tocan sus marcas;
  - rayos y marcas del reloj se leen como N, A, 1 o 7;
  - Tesseract separa las columnas en bloques, pero el piloto las reagrupaba por altura;
  - «¿Cuántos» (30) y «Observa el» (0) se descartaban por confianza;
  - «Mirael» se lee unido incluso al releer.
- **Cambios** (`recognition.ts` con 15 pruebas, escritas antes de cada regla y vistas fallar, salvo la de la regresión, añadida con su corrección; `engine.ts`; `metrics.ts` y `run.ts` usan líneas de
  Tesseract): un componente equivale a un carácter (respaldo PSM 10), caja por altura, O/0 por fila, separación de marcas, rechazo
  de trazos rectos, texturas repetidas, relectura de letras sueltas, glifo con borde y escalado suave, líneas de Tesseract con orden
  por filas y palabras de baja confianza con contexto.
- **Descartado:** releer líneas con PSM 7. No mejoraba (WER 9,5 frente a 9,4 %) y añadía 16 llamadas y un worker.
- **Regresión detectada y corregida:** una «E» con confianza de palabra 9 en el fixture histórico degradado `answer_leak`. Ahora se
  exige confianza de palabra.
- **Resultados:**
  - **Corpus:**
    - etiquetas 43/44, con precisión 100 % y 0 espurias;
    - consignas 19/20 encontradas y asociadas, 0 incorrectas y 0 sin verificar (tolerante 20/20);
    - WER 9,4 % y CER 2,6 %;
    - llamadas 82 → 59;
    - pico RSS 565 → 558 MB;
    - mediana 1.991 → 2.094 ms.
  - **Adversariales de desarrollo:** etiquetas 15/25 → 24/25.
  - **Reserva** (ejecutada una sola vez): etiquetas 17/24 → 22/24, espurias 7 → 1, WER 11,4 → 4,5 %.
  - **Fixtures históricos (55):** sin regresiones en etiquetas, anclas ni WER; CER 1,6 → 1,5 %.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/ocr-*.test.ts tests/unit/visual-location-*.test.ts tests/unit/boundaries.test.ts` →
    **121/121 PASS**;
  - `pnpm typecheck` PASS;
  - `pnpm lint`: 0 errores (sigue el aviso previo `_id`);
  - `pnpm eval:ocr` sobre el corpus, los adversariales y los fixtures, todos `complete`.
  - No se ejecutaron suite completa, build, SQL, migraciones, modelos de pago ni Stripe.
- **Riesgos:**
  - Las reglas se diseñaron viendo las diez fichas, que no son independientes.
  - La evidencia independiente es una reserva pequeña y sintética.
  - Se rechazan «I» y «l» de palo.
  - Los tiempos y la memoria no se han medido en Vercel.
- **Siguiente acción:** Fase II de reconocimiento geométrico (ROADMAP §10).

## 2026-10-15 — Políticas legales y corpus de mejora autorizado (preparación, sin recolección)

- **Base y rama:** `origin/main` en `1d4d07c`; la PR #33 es ancestro. Rama nueva: `claude/politicas-legales-corpus`.
- **Lectura:** AGENTS, CLAUDE, PROJECT_STATUS, ROADMAP, PRIVACY, ARCHITECTURE, AI_PIPELINE y la QA de las diez fichas.
- **Auditoría del código:** subida, Storage, workspaces, borrados, envíos a la IA, logs, evals y páginas legales.
- **Discrepancias encontradas:**
  - no hay registro de aceptación ni autorizaciones;
  - los originales se guardan con sus metadatos;
  - no existen borrado de cuenta, exportación ni job de retenciones (solo la limpieza de subidas abandonadas);
  - los objetos de `generated-assets` no se borran al borrar la adaptación;
  - las llamadas a Anthropic y OpenAI no llevan parámetros de retención ni de región.

  Detalle en [AUDITORIA_DATOS.md](legal/AUDITORIA_DATOS.md).
- **Proveedores:**
  - Se consultó la documentación pública de Anthropic y OpenAI (retención, entrenamiento, ZDR y residencia) y la existencia de
    los DPA de Supabase y Vercel.
  - **No se comprobaron** los contratos aceptados ni la configuración de las cuentas; todo eso queda PENDIENTE.
- **Diseño** (ADR-028, [FINALIDADES_Y_CORPUS.md](legal/FINALIDADES_Y_CORPUS.md)):
  - finalidades A, B y C separadas;
  - autorización explícita por material, ligada a bytes, aviso, caducidad y retirada;
  - licencia de derechos de autor separada del permiso de datos personales;
  - exclusión total de datos del alumnado y de terceros (la seudonimización no cuenta como anonimización);
  - centros como responsables, con acuerdo específico para otros fines;
  - límite del desaprendizaje documentado;
  - registro del corpus con particiones separadas;
  - esquema y RLS propuestos, sin aplicar.
- **Código:**
  - `src/lib/schemas/improvement-corpus.ts` y `src/lib/corpus/admission.ts`, sin llamadores en producción;
  - `evals/corpus/` (sintético) y `.gitattributes` para conservar el SHA de las muestras;
  - borradores de `/privacidad` y `/terminos`, sin controles;
  - correcciones en `PRIVACY.md` y `AI_PIPELINE.md`.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/improvement-corpus.test.ts tests/unit/legal-pages.test.ts tests/unit/boundaries.test.ts` →
    **28/28 PASS**;
  - `pnpm typecheck` PASS;
  - `pnpm lint`: 0 errores (sigue el aviso previo `_id`);
  - `git diff --check` PASS.
  - No se ejecutaron suite completa, build, E2E, SQL, migraciones, modelos ni Stripe.
- **Riesgos:**
  - los textos legales son borradores sin validez de garantía;
  - la política del código depende de que nadie rellene sus campos sin la revisión jurídica;
  - los metadatos de los originales y las retenciones siguen sin resolver.
- **Siguiente acción:** revisión especializada ([lista](legal/REVISION_ESPECIALISTA.md)). En paralelo, Fase I técnica sobre
  fichas propias (ROADMAP §9).

## 2026-10-14 — Corrección focalizada de anclas y etiquetas tras diez fichas

- **Base y rama:** `origin/main` en `37c381b`, merge de PR #32, con `939b123` como ancestro verificado. Rama nueva `codex/corregir-anclas-etiquetas-ocr`. Leídos AGENTS/CLAUDE, estado, roadmap, arquitectura, piloto/prototipo e informe local de las diez fichas.
- **Reproducción antes del arreglo:** 17/24 pruebas iniciales fallaron: numeración/extensión de cajas penalizadas por sus centros, evidencia insuficiente o referencias contradictorias sin estado propio y palabras ordinarias convertidas en etiquetas. Regresiones adicionales para numeración en referencia, selección tolerante y agregación: 29 pruebas nuevas finales.
- **Cambios:** `evals/ocr-pilot/anchor-association.ts`, métricas y reporte separan hallazgo de asociación verificable. Soporte del mismo prefijo en región anotada, referencias coherentes, X dentro de referencia y límite vertical existente de 3 mm; mezcla de actividades, evidencia insuficiente o empate quedan sin verificar. Parser `instructionLabels()` exclusivo del prototipo exige enumeraciones explícitas completas, sin «es» inventada. Versiones audit3/proto3; motor y matcher intactos.
- **Mismo corpus:** manifiesto y diez imágenes originales byte a byte, fuera de Git. Veinte referencias coherentes sin cambios; proceden de generación sintética, no de doble anotación humana. Red bloqueada durante OCR, supervisor de 2 GiB/600 s. Ejecución completa en 11,872 s; pico RSS muestreado del grupo de procesos 540.114.944 bytes, no garantía absoluta de memoria ni medida Vercel.
- **Antes → después:** exacto 16 →16 encontradas; 0 →15 correctamente asociadas; 1 sin verificar por columnas y 4 omitidas. Tolerante 17 encontradas, 16 asociadas, 1 sin verificar y 3 omitidas. Texto/etiquetas/confianza/llamadas iguales por ficha en ambos modos: 36/44 etiquetas, WER 11,6 % y CER 3,8 %. Geometría sin cambios: 1/10 candidatas, 0 aprobaciones. La firma de recta ya fallaba: solo desaparece el requisito inventado que ocultaba ese bloqueo.
- **Verificación:** 100/100 pruebas focalizadas en siete archivos; typecheck PASS; lint sin errores y aviso previo `_id`; diff check PASS. Binarios locales equivalentes porque pnpm intentó reinstalar y escribir fuera del workspace. Sin suite completa, build ni evaluación histórica de 55 condiciones-página; el reporte audit2 queda identificado como histórico.
- **Límites y decisión:** MERGE como reparación del evaluador experimental. OCR real (C, palabras unidas), columnas, firmas y verificaciones semánticas siguen pendientes; no se activa Hacer magia ni se aprueba ningún recorte. Sin cambios de producción, geometría, reconocimiento, dependencias, UI, Supabase, Stripe, SQL o migraciones. No llamadas pagadas ni publicación del corpus/documentos.
- **Evidencia y publicación:** [comparación por ficha](qa/ocr-anclas-etiquetas/README.md). Salida local en `/workspace/ocr-correccion-anclas-20261014/`. Corrección `20fd658` publicada en la rama nueva; ningún documento del corpus añadido a Git. Crear la PR falló tanto con `gh pr create` (GraphQL) como con REST POST `/pulls`: `Forbidden`. No hay número de PR confirmado ni merge. [Formulario de PR preparado con la rama](https://github.com/TinyChat-up/ADAPTAULA/pull/new/codex/corregir-anclas-etiquetas-ocr); título y descripción listos en `DESCRIPCION_PR.md` dentro de la salida local. Siguiente acción: abrir/revisar esa PR antes de modificar otra variable.

## 2026-10-14 — Auditoría independiente del piloto OCR, PR #32

- **Base verificada:** misma rama `claude/piloto-ocr-local`, local y remota en `53ee15b`, main en `bafae45`. Leídos AGENTS/CLAUDE, estado, roadmap, arquitectura, QA #30, propuesta, piloto y prototipo #31. Dependencias instaladas con lockfile congelado; modelo local descargado una vez, SHA fijado comprobado. Ningún documento privado ni llamada de pago.
- **Reproducción previa:** 12 pruebas adversariales fallaron contra el piloto inicial: cuatro asociaciones de etiquetas incorrectas (detección compartida, confusión intermedia reutilizada, error junto a lectura correcta ocultado y duplicado contado repetidamente); ancla de otra columna considerada correcta; CER por unidades UTF-16; ruido estructurado de 1.024 glifos sin presupuesto; cuatro rutas de escape y caja normalizada que desbordaba la página.
- **Métricas corregidas:** asociación voraz uno a uno por distancia, con desempate por índices sin preferir el texto correcto. Cada detección cuenta una vez en precisión; duplicados y espurias no desaparecen. CER Unicode, WER/CER explícitos con denominadores y límites de trabajo; anclas con criterio de solapamiento y desvío de centros en X/Y. Corpus real: ancla humana `anchorTextIndex`, líneas humanas `instructionTextIndices` para evitar recuperar texto de otra consigna repetida y array de transcripción en orden humano. Los sintéticos mantienen referencia derivada del matcher como limitación orientativa.
- **Motor:** recorrido con stack tipado y descarte temprano de listas de píxeles de componentes grandes/motas; presupuestos de 12 Mpx, 20.000 componentes, 512 glifos y 64 reconocimientos de etiquetas. Agrupación cuadrática aún existente, ahora acotada. Timeout de 30 s por pasada de página y 30 s para la pasada completa de etiquetas; límite entre etapas de 10 min. Pruebas de guía unida, tamaños distintos, cajas fuera de borde, confusiones 1/I, 0/O y B/8. No se modifica el localizador de producción.
- **Privacidad/loader:** corpus fuera de cualquier checkout Git; rutas relativas y realpath, rechazo de escapes y symlinks externos; manifiesto ≤2 MB, archivos ≤20 MB, ≤30 páginas/documento, ≤150 páginas anotadas, límites de dimensiones antes de decodificar imágenes y renderizar PDF. Referencias sin tinta se rechazan como anotación inválida. Informes reales sin transcripciones, etiquetas/read, respuestas ni IDs/tipos libres; solo ordinales, estados, códigos y recuentos. Logs reales ordinales y error CLI genérico. Informes anteriores invalidados al iniciar; publicación solo tras completar y `run-status.json` exige `complete`; fallo sin reportes parciales. Pruebas con temporales sintéticos y un sentinel de privacidad.
- **Rotación/red:** pruebas analíticas ±3°/±4,5° a 150/300 ppp y dos reconocimientos Tesseract ±3° a 150/200 ppp de palabra cercana al borde. El centro vuelve al marco original; la AABB se expande al hacer doble rotación. En la primera reejecución un ajuste de referencia introdujo esa expansión en el orden de lectura: detectado y corregido antes de publicar. La ejecución final completa y las pruebas OCR corrieron con HTTP/HTTPS/TCP/TLS/fetch bloqueados mediante preload Node heredado por workers. No hay descarga durante el reconocimiento.
- **Resultado final vs 53ee15b:** 135 etiquetas correctas/135 detecciones/135 referencias, sin cambios en este conjunto; no se demuestra inflación de la cifra concreta. Anclas exactas 108/115 dentro de tolerancia (antes 109); tolerantes 111/115 (antes 113); las cajas parciales/desplazadas también penalizan. WER/CER global con etiquetas 4,0 %/1,7 % (antes 3,9 %/1,6 % implícitos); denominadores 2.120 palabras/11.245 caracteres. Candidatos 19/30, referencia 23/30, sobre 145 propuestas guionizadas, 115 negativas; 0 erróneos observados y 0 recortes aprobados. **Son 11 documentos ×5 condiciones dependientes**, no 55 muestras independientes. Informe regenerado; los denominadores añadidos después se derivan de sus ensayos guardados, sin repetir reconocimiento.
- **Rendimiento local:** pico RSS muestreado 1.089 MB (proceso completo), máximo 2.759 ms/página con etiquetas; 171 llamadas de etiquetas, máximo 18/página. La velocidad no es comparable con el contenedor anterior. Model/data: paquete spa declara MIT; Tesseract/core y upstream Tessdata Best Apache-2.0; procedencia y SHA documentados. Fronteras de imports verificadas; no se ejecutó build/file tracing ni prueba Vercel.
- **Verificación final:** 77/77 pruebas focalizadas en siete archivos (métricas, auditoría, loader, runtime OCR local, boundaries y las dos suites de visual-location); typecheck PASS; lint sin errores y con aviso previo en `analysis-run-auth.test.ts`; diff check PASS. No suite completa, build, SQL, migraciones, Supabase, Stripe ni cambios UI/producción.
- **Recomendación:** MERGE únicamente como piloto experimental. Memoria, decodificación de PDF comprimido y trabajo nativo no tienen cota absoluta por los temporizadores: usar proceso local aislado con límites del sistema, preferentemente PNG/JPEG saneados inicialmente. Identidad, integridad pedagógica y respuesta visual continúan no verificables; 8.2B.6 pendiente. Siguiente paso: 20–30 fichas autorizadas sin datos personales, anotadas por dos personas, separadas por origen con reserva independiente, antes de integrar OCR o pagar propuestas multimodales.

## 2026-10-14 — Piloto OCR local sin API de pago (viabilidad, no producción)

- **Base y rama:** `origin/main` en `bafae45`; la PR #31 es ancestro (`git merge-base --is-ancestor 1cee7ca origin/main`). Rama
  nueva: `claude/piloto-ocr-local`.
- **Leído antes de empezar:**
  - AGENTS y CLAUDE;
  - la propuesta 8.2B.7 auditada;
  - la QA de PR #30;
  - `evals/visual-location` tras la auditoría `91848b6`;
  - ROADMAP y PROJECT_STATUS.
- **Fase 1 · motor:**
  - Comparación documental de tesseract.js, Tesseract nativo, PaddleOCR/RapidOCR, docTR/EasyOCR, Surya y OCR en la nube.
  - Elegido **tesseract.js 7.0.0**: Apache-2.0, WASM y sin binarios nativos; es el único que podría ir en el mismo runtime Node.
  - Instalado como devDependency exacta, con `postinstall` bloqueado en `pnpm-workspace.yaml`.
  - Modelo `spa` 4.0.0_best_int (2,1 MB) descargado una vez desde jsDelivr a `evals/ocr-pilot/.cache/` (ignorada por Git), con
    el sha-256 fijado.
- **Fase 2 · prototipo** (`evals/ocr-pilot/`):
  - **Entrada:** el OCR solo recibe los píxeles del raster escaneado. La capa vectorial se usa únicamente para puntuar.
  - **Hallazgo 1:** la pasada de página (PSM 3 y PSM 11) pierde **todas** las etiquetas aisladas. Se añade una pasada que relee
    cada glifo aislado (PSM 8, lista blanca).
  - **Hallazgo 2:** sin enderezar, 3° mezcla líneas y 4,5° casi vacía la lectura. `rotateAuto` lo corrige a 3° y 4,5°, pero no
    a 8°. Las cajas se devuelven al marco de la página.
  - **Métricas:** palabras y caracteres (en orden de lectura enderezado, sin guiones bajos de los campos de rellenar), consignas,
    anclas exactas y tolerantes, etiquetas (leída, confundida, perdida, duplicada, espuria), desvíos y candidatos del prefiltro de
    #31 con la caja humana. Las de candidatos se calculan con la capa OCR y con la de referencia.
- **Fase 3 · resultados** sobre 11 fixtures **sintéticos** × 5 condiciones (limpio 300, escáner 300, escáner 150, girado +3° 200,
  degradado 200), con el motor «página + etiquetas»:
  - **Texto:** 100 % de palabras y caracteres en limpio y escáner; 97,6 % de palabras girado; 83 % de palabras (94,6 % de
    caracteres) degradado.
  - **Etiquetas:** 135/135, sin confusiones, duplicados ni espurias; desvío del centro con p90 de 0,09 mm.
  - **Anclas:** 109/115 exactas, 0 mal asignadas. Con el comparador tolerante, 113/115.
  - **Candidatos:** 19/30, frente a 23/30 con referencia (18/18 en limpio y escáner, 1/6 girado, 0/6 degradado). 0 erróneos y 0
    aceptados.
  - **Rendimiento:** 1,2–4,9 s por página (4 vCPU). RSS de 147 MB antes del motor, 259 MB con dos workers y pico de 1.076 MB.
  - **Tamaño de dependencia:** 47 MB más 2,1 MB de modelo.
  - **Informe:** `evals/ocr-pilot/results/report.md`, con desglose por tipo de documento.
- **Fase 4 · decisión: INVESTIGAR MÁS.**
  - El OCR deja de ser el cuello de botella en estos fixtures.
  - Los fallos restantes son de integración (enderezar antes del prefiltro) y del prefiltro (umbral de tinta frente al grano).
  - Sin corpus real ni prueba en Vercel no se puede afirmar utilidad. Un OCR correcto no prueba el contenido de la figura. No se
    autorizan recortes.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/ocr-pilot-metrics.test.ts tests/unit/boundaries.test.ts tests/unit/visual-location-prototype.test.ts tests/unit/visual-location-adversarial.test.ts`
    → **39/39 PASS**.
  - `pnpm typecheck` PASS.
  - `pnpm lint`: 0 errores; el aviso previo de `analysis-run-auth.test.ts` sigue ahí.
  - `git diff --check` PASS.
  - `pnpm eval:ocr`: 2 min 48 s.
  - No se ejecutan suite completa ni build (fuera del alcance autorizado). Tampoco modelos, OCR remoto, SQL, Stripe ni migraciones.
- **Riesgos:**
  - Los umbrales de la pasada de etiquetas y la degradación sintética se fijaron con estos fixtures.
  - La memoria y el tiempo en Vercel son desconocidos.
  - El *file tracing* del WASM y del modelo no está probado.
  - El comparador tolerante no está en producción y solo se ha probado aquí.
- **Siguiente acción:** corpus real autorizado (20–30 escaneos, fuera del repo) con `pnpm eval:ocr -- --corpus`, guardando fichas
  de reserva. Según el resultado, enderezar antes del prefiltro y probar en Vercel, o descartar.

## 2026-10-14 — Auditoría independiente de PR #31: propuesta y prototipo

- **Base/rama:** `origin/main` en `f827001`, rama de PR #31 `claude/fase-8-2b7-identificacion-figuras` en `1cee7ca` al empezar; árbol limpio. Se inspeccionaron AGENTS/CLAUDE, documentos compartidos, QA de PR #30, contrato, verificador, fixtures y arnés. La producción no se modifica.
- **Fallos reproducidos antes de corregir:** cuatro pruebas nuevas fallaron porque el verificador respondía `accepted`: núcleo borrado con etiquetas presentes, barra cuya tinta pasa de 3/8 a 5/8, figura de otra actividad tras omitir OCR de la segunda consigna, etiqueta borrada en píxeles que persiste como caja OCR. Se añaden pruebas de parte interna sin etiqueta y OCR confuso (`1/I`), duplicado y desplazado. Los originales recibían cajas derivadas del vector, no OCR real.
- **Corrección:** `candidate` expone solo el prefiltro geométrico; `crop` y `accepted` permanecen bloqueados al marcar identidad semántica, contenido completo y respuesta visual como no verificables. Se versiona el prototipo como `proto2`. Las métricas distinguen propuestas de figuras oráculo, candidatos y recortes aprobados; 0 aceptados implica cobertura 0, no precisión observada. No se cambia `src/`, análisis v3 ni la procedencia de PR #30.
- **Revisión de diseño:** propuesta y estado rebajan la independencia de análisis/OCR/píxeles, reconocen zonas amplias por anclas perdidas, OCR idealizado, SHA solo comparado en el prototipo, reintentos reales del analizador y límites léxicos de respuesta. Corrigen el denominador del experimento: ≥60 aceptados a ≥40 % exige ≥150 figuras elegibles; con 0/60 errores el límite binomial unilateral 95 % es 4,87 % solo bajo independencia. El siguiente piloto es OCR local y cajas humanas en 20–30 escaneos, sin llamadas API.
- **Verificación:** `pnpm exec vitest run tests/unit/visual-location-prototype.test.ts tests/unit/visual-location-adversarial.test.ts tests/unit/boundaries.test.ts tests/unit/visual-boundaries.test.ts` → **39/39 PASS**; `pnpm typecheck` PASS; `pnpm lint` sin errores y con un aviso previo en `analysis-run-auth.test.ts`; `git diff --check` PASS. No se ejecutan suite completa, compilación, modelos, OCR remoto, SQL, Stripe ni migraciones.
- **Límite y recomendación:** la propuesta multimodal + OCR puede servir para localizar candidatos, pero no tiene señal suficiente para aprobar dibujos o evitar respuestas visuales. PR #31 es mergeable solo como prototipo bloqueado y documentación de un experimento; fase 8.2B.6/8.2B.7 funcionales siguen pendientes. Priorizar piloto OCR sin gasto antes de más infraestructura.

## 2026-10-14 — Fase 8.2B.7: diseño de la identificación fiable de figuras en escaneos

- **Base verificada:** `git fetch origin main` → `f827001`. El HEAD de la PR #30 (`ccfbf3e`) y sus commits de auditoría (`d9f61a0`, `6ed59e8`) son ancestros de `main`. Rama nueva: `claude/fase-8-2b7-identificacion-figuras`.
- **Examinado:**
  - `MaterialAnalysis` v3 no guarda posición;
  - el analizador ya recibe el PDF o la imagen en una llamada multimodal;
  - `auto/locate.ts` (v5) exige ancla y zona;
  - `vision.ts` / `visual_locator@v1` solo suma acuerdo;
  - los escaneos se rechazan siempre;
  - las garantías de procedencia de la #30 se conservan;
  - fixtures A–J de `docs/qa/pr30`.
- **Propuesta:** [`docs/proposals/LOCALIZACION_FIGURAS_ESCANEOS.md`](proposals/LOCALIZACION_FIGURAS_ESCANEOS.md). Recomienda:
  - la propuesta de ubicación en el análisis inicial (A);
  - OCR local como capa de texto independiente en los escaneos;
  - un verificador por reglas.

  Se descartan la visión bajo demanda como vía principal (B: coste y latencia en cada adaptación), el detector sin modelo (C: falsos positivos de #30) y el modelo que verifica su propia propuesta (D: no es independiente). Las decisiones pendientes quedan enumeradas, sin ADR.
- **Prototipo aislado** (`evals/visual-location/`: `contract.ts`, `verify.ts`, `fixtures.ts`, `harness.ts`):
  - 11 hojas sintéticas, rasterizadas como un escaneo con grano, sombra y una con rotación de 1,5°;
  - capa de texto como OCR perfecto, o con pérdidas;
  - propuestas guionizadas;
  - no lo importa ningún módulo de `src/`.
- **Pruebas:**
  - `pnpm exec vitest run tests/unit/visual-location-prototype.test.ts` → **15/15 PASS**:
    - OCR perfecto: 42 propuestas, 0 falsos positivos, 0 falsos negativos, cobertura 6/6;
    - OCR con 50 % de pérdida de cajas cortas: 0 falsos positivos, 5 falsos negativos.
  - `boundaries`, `visual-boundaries` y `automatic-visuals` → 40/40 PASS.
  - `pnpm typecheck` PASS; `pnpm lint` 0 errores (el aviso previo).
  - Advertencia: el verificador se ajustó con esos mismos fixtures (caja de verdad, fuga en rótulos adyacentes, líneas de respuesta torcidas), así que son pruebas de regresión del contrato, no una precisión.
- **Límites:**
  - sin modelos reales, OCR real, migraciones, cambios de producción, UI, Stripe ni planes;
  - todos los costes y latencias son estimaciones; el único medido es el coste del análisis existente, en `COSTS.md`.
- **Siguiente acción:** decidir si se autoriza el experimento mínimo (sección 9 de la propuesta) y medir candidatos de OCR local en Vercel.

## 2026-10-14 — Cierre de alcance de PR #30: seguridad y procedencia

- **Base/rama verificadas:** `main` permanece en `1929849`; rama local, remota y referencia de #30 en `d9f61a0` al comenzar. Misma rama `claude/fase-8-2b6-escaneos`, sin otra PR ni merge. Entorno ya disponible; no cambia configuración, instalación ni dependencias.
- **Clasificación del diff completo frente a main:** SHA precargado incorrecto y aceptación por visión sin ancla son defectos anteriores a #30. Ambos se reprodujeron fallando contra `1929849` con las nuevas expectativas y pasan tras corregir. La aceptación geométrica de escaneos y sus activos/evidencia scan pertenecen exclusivamente al experimento de #30. No se ha comprobado la existencia de activos inseguros en producción.
- **Cierre de procedencia:** `visuals/service.ts` valida localizador completo, geometría, versión, método y evidencia positiva. Humano admite null explícito; automático requiere PDF, motor conocido, ancla/zona, señales completas y ausencia de scan. Activo y pin se vinculan a id/localizador/identidad/receta/ruta/hash; rutas pre-017 conservadas. `server.ts` consulta el padre completo bajo RLS. Los 24 casos iniciales de metadatos defectuosos dieron 20 fallos sobre d9; ampliados a 26, todos pasan. Son pruebas de respuestas defectuosas de persistencia: no se afirma que un usuario normal pueda insertar esas filas.
- **Identidad y simplificación:** `auto/locate.ts` exige ancla/zona incluso si existe acuerdo de visión; `auto/service.ts` usa v5 para invalidar decisiones anteriores. Se retiran `auto/scan.ts`, sus tipos/señales/dispatch y dos suites redundantes. `scan-case.ts` baja de 114 a 21 líneas. Se agrupan las integraciones en `scan-visuals.test.ts` y se elimina `scan-audit.test.ts`; los fixtures heredados ya no desactivan triggers. Se conservan A–J como evidencia histórica, C/I en integración y rechazo sin acceso a píxeles en el localizador real. No hay OCR, modelo nuevo ni pipeline alternativo.
- **Verificación del cierre (local, proveedores simulados):**
  - `pnpm exec vitest run tests/unit/visual-provenance.test.ts tests/unit/automatic-visuals.test.ts tests/unit/visual-raster.test.ts tests/unit/visual-boundaries.test.ts tests/unit/boundaries.test.ts tests/db/scan-visuals.test.ts tests/db/automatic-visuals.test.ts tests/db/visual-instances.test.ts tests/db/visual-locators.test.ts tests/db/pdf-export.test.ts tests/db/magic-visual-policy.test.ts` → **149 PASS, 11 archivos**.
  - `pnpm exec vitest run --config vitest.pdf.config.mts tests/pdf/scan-visuals.test.ts tests/pdf/automatic-visuals.test.ts tests/pdf/table-choice-substitution.test.ts` → **3 PDF PASS**. Célula con selección manual, fracciones automáticas y selección tabular; sin cambiar renderer.
  - `pnpm typecheck` PASS; `pnpm lint` 0 errores, aviso previo `_id` en `analysis-run-auth.test.ts`; `git diff --check` limpio.
  - Los dos fallos esperados contra main, las 20 aserciones iniciales contra d9 y las repeticiones no se suman al total final. Una regresión anterior esperaba producir un localizador con evidencia incompleta; se conserva el caso y ahora se comprueba el rechazo correcto antes de continuar su reconstrucción corroborada.
  - Sin suite completa, build, llamadas pagadas, SQL remoto, migraciones, Stripe ni cambios comerciales.
- **Documentos:** actualizados `PROJECT_STATUS.md`, `ROADMAP.md`, `ARCHITECTURE.md` (ADR-026 reducido a antecedente retirado; ADR-027 vigente), `VISUAL_RESOURCES.md` e [informe](qa/pr30/README.md). Los resultados históricos antes/después en `results.json` siguen referidos a ccfbf3e/d9, no al nuevo motor.
- **PR y bloqueo externo:** título y descripción exactos en [PR_DESCRIPTION.md](qa/pr30/PR_DESCRIPTION.md). Tanto lectura GraphQL como actualización REST `PATCH /repos/TinyChat-up/ADAPTAULA/pulls/30` devuelven `Forbidden`; no se pudieron cambiar los metadatos remotos. Git HTTPS permite publicar en la misma rama. No se afirma que el título/descripcion actuales de GitHub reflejen este cierre.
- **Recomendación:** **MERGE técnico exclusivamente como endurecimiento de seguridad/procedencia**, una vez aplicado/verificado el título y descripción. Todas las correcciones restantes aportan valor frente a main. **8.2B.6 permanece pendiente**. Los controles son de aplicación: no revocan el acceso legítimo del propietario a objetos históricos de Storage ni recuperan descargas/cachés previas. Falta validar producción, documentos reales y carga máxima en Vercel.
- **Siguiente acción concreta:** publicar este cierre en #30; aplicar/verificar los metadatos preparados desde un entorno con acceso a la API/UI de GitHub y revisar para integración humana con ese alcance. No desarrollar otra fase en este bloque.

## 2026-10-14 — Auditoría independiente y correcciones de PR #30

- **Base y alcance:** `main` en `1929849`; rama `claude/fase-8-2b6-escaneos`, HEAD auditado `ccfbf3e`, coincidente con remoto y `refs/pull/30/head`. Se corrige esa misma PR, sin fase nueva, otra PR ni merge. Entorno ya preparado; no se repite la suite completa.
- **Fallos reproducidos antes de corregir:** diez fixtures adversariales aceptados a 0,75 sin ancla independiente (A–I solicitados y J, pérdida de etiquetas). Nueve muestran selección equivocada, contaminación o pérdida; H muestra el límite de evidencia en un escaneo plausible. Fallan las diez aserciones de rechazo contra el código original. Otras tres pruebas PGlite demuestran entrega de decoración, reutilización de activos scan antiguos y aceptación de una fuente precargada con SHA distinto del localizador efectivo.
- **Correcciones de producción:** `auto/scan.ts` rechaza la localización sin evidencia independiente; `auto/locate.ts` y `auto/service.ts` cierran entradas alternativas por visión y corroboración de forma en páginas sin texto. Motor `auto_visuals@v4` invalida el resultado cacheado anterior. `visuals/service.ts` y `server.ts` consultan evidencia bajo RLS, bloquean activos automáticos scan antiguos en resolución, producción y pins y comprueban el SHA de la fuente precargada. Se conservan filas/bytes históricos y selección humana. Se elimina el recorrido de componentes del escaneo y se libera la caché de alta resolución entre páginas.
- **Pruebas añadidas o ajustadas:** `scan-adversarial`, `scan-location`, `scan-audit`, `scan-visuals`, harness PGlite, integración `magic-visual-policy` y PDF de célula con selección manual explícita. La integración demuestra parada sin entrega/descarga cuando falta la figura, ausencia de llamada a visión y cuota no consumida. El fixture de procedencia antigua modifica evidencia únicamente en PGlite; no se altera la inmutabilidad de producción.
- **Verificación:**
  - `pnpm exec vitest run tests/unit/scan-adversarial.test.ts tests/unit/scan-location.test.ts tests/db/scan-audit.test.ts tests/db/scan-visuals.test.ts tests/db/magic-visual-policy.test.ts`: **57 PASS**.
  - `pnpm exec vitest run tests/unit/automatic-visuals.test.ts tests/unit/visual-raster.test.ts tests/unit/boundaries.test.ts tests/unit/visual-boundaries.test.ts tests/db/automatic-visuals.test.ts tests/db/visual-locators.test.ts tests/db/visual-instances.test.ts tests/db/pdf-export.test.ts`: **97 PASS**.
  - `pnpm exec vitest run --config vitest.pdf.config.mts tests/pdf/scan-visuals.test.ts tests/pdf/automatic-visuals.test.ts tests/pdf/table-choice-substitution.test.ts tests/pdf/illustrations.test.ts`: **4 PDF PASS**. Inspección visual de célula: esquema y etiquetas completos junto a la actividad correcta; renderer sin cambios.
  - **154 pruebas focalizadas únicas en 13 archivos**, más los 4 PDF; la repetición de `scan-audit` tras ampliar comprobaciones de lectura rápida, bytes y corrección manual no suma casos nuevos.
  - Typecheck PASS; lint sin errores, un aviso previo en `analysis-run-auth.test.ts`; `git diff --check` limpio.
  - Sin suite completa, build, llamadas pagadas, SQL remoto, migraciones, Stripe ni cambios comerciales.
- **Evidencia y documentación:** [informe reproducible con fixtures y resultados antes/después](qa/pr30/README.md), `PROJECT_STATUS.md`, `VISUAL_RESOURCES.md`, ADR-027 en `ARCHITECTURE.md` y `ROADMAP.md`. La entrada original que sigue es histórica y sus afirmaciones de aceptación automática quedan sustituidas por esta auditoría.
- **Límites:** se rechazan automáticamente todos los escaneos sin texto, incluso la célula correcta. Se mantienen selección humana y localización anterior con capa de texto. No se certifican selecciones humanas arbitrarias, páginas híbridas/OCR falso, escaneos reales ni consumo máximo en Vercel. No se consultó producción ni se recuperan documentos ya descargados.
- **Decisión y siguiente acción:** **NO MERGE como Fase 8.2B.6 terminada**. Publicar las correcciones en la misma rama de #30; revisar la PR como restricción de alcance y protección contra entregas incorrectas. Antes de retomar la localización automática, definir una fuente independiente de identidad/asociación e integridad; esa implementación queda fuera de esta auditoría.

## 2026-10-14 — Fase 8.2B.6: localización conservadora de figuras en escaneos (histórico; aceptación retirada por la auditoría anterior)

- **Base verificada:** `git fetch origin main` → `1929849`. #27 (`bb38cd0`), #28 (`70fb9ea`) y #29 (`1929849`) están integradas. Rama nueva: `claude/fase-8-2b6-escaneos`. La rama y el trabajo de la PR #29 no se tocan.
- **Investigación:** `locate.ts` puntúa:
  - firma 0,30 (una figura genérica, 0);
  - zona de su actividad 0,25, que exige un ancla de la capa de texto del PDF;
  - unicidad 0,20;
  - limpieza 0,15;
  - visión 0,20.

  En un escaneo, `pageText` devuelve 0 cajas: no hay anclas y la «limpieza» no ve el texto escaneado. Una figura genérica nunca pasa de 0,35 sin visión, y una barra de 0,65. `MaterialAnalysis` v3 no guarda la posición de los visuales. Ya resuelto: figuras con anclas impresas (barra o recta con firma) y cualquier figura con acuerdo de visión. Fallaba: cualquier figura de una página sin capa de texto sin visión configurada.
- **Fallo reproducido antes de cambiar producción:** `tests/support/scan-case.ts` construye «La célula animal» escaneada: 150 ppp, una imagen por página, papel, grano, motas y la sombra del escáner. `locateVisuals` daba `vis_1` no aceptado, confianza 0,15, `low_confidence`, sin ancla → D y parada.
- **Implementación:**
  - `src/lib/materials/visuals/auto/scan.ts` (`locateOnScan`):
    - componentes conectados a resolución completa;
    - descarte de motas, tinta en el borde, marcos (cuatro lados y poco interior), manchas claras y filas de letras grandes;
    - unión de los trazos de un dibujo;
    - etiquetas cercanas al recorte;
    - holgura de 2,5 mm frente al texto;
    - límite de texto y de tamaño;
    - firma de barra cuando el análisis dice barra.
  - Exige además que el análisis liste un único visual en la página y que sea `required`.
  - `service.ts` (motor `auto_visuals@v3`) lo usa solo en páginas sin capa de texto, después del localizador con anclas. La visión no lo sobrescribe.
  - Las señales `scan` se guardan en la evidencia del localizador, sin texto del material.
  - Sin migraciones: el esquema ya admite `evidence` JSON.
- **Evidencia para aceptar:** análisis (único visual, imprescindible) + único dibujo de tamaño de figura y tinta oscura + recorte limpio. Confianza exactamente 0,75; ninguna señal parcial basta.
- **Pruebas:**
  - `tests/unit/scan-location.test.ts` (20):
    - el fallo anterior;
    - acierto en PDF y PNG, con IoU > 0,8 respecto al esquema;
    - recorte sin enunciado ni líneas de respuesta, a 200 ppp con margen;
    - adorno pequeño;
    - titular enorme y párrafo enmarcado junto a la figura;
    - figura en el borde;
    - negativos: dos figuras, adorno grande, sin figura, solo texto, texto pegado, varios visuales en el análisis, no `required`, barra que no lo es, recta numérica, página con capa de texto;
    - coordenadas válidas;
    - política: `exact_original_visual` en `act_1`, o parada `unresolved_visual`.
  - `tests/db/scan-visuals.test.ts` (5, PGlite con migraciones reales):
    - localizador `auto` con página, coordenadas, `page_box`, sha, motor y señales;
    - recorte en Storage y lectura con RLS;
    - imagen PNG;
    - ambigüedad → D sin filas;
    - nueva versión del original → D sin heredar;
    - recorte automático anterior equivocado → `auto_not_revalidated`.
  - `tests/pdf/scan-visuals.test.ts` (Chromium): el recorte fijado por sha es la figura de la actividad 1, antes de la actividad 2, sin peticiones ni scripts. PDF inspeccionado: una página con el esquema y sus números 1, 2 y 3.
- **Resultados:**
  - `pnpm exec vitest run` de las unitarias `scan-location`, `automatic-visuals`, `magic-visual-policy`, `visual-raster`, `visual-boundaries` y `boundaries`, y de db `scan-visuals`, `automatic-visuals`, `magic-visual-policy` y `visual-locators`: **144/144 PASS en 10 archivos**.
  - `vitest.pdf.config.mts`: `scan-visuals`, `automatic-visuals` e `illustrations` **3/3 PASS**.
  - `pnpm typecheck` PASS; `pnpm lint` 0 errores (el aviso previo en `analysis-run-auth.test.ts`).
  - No se ejecutó la suite completa.
- **Casos todavía ambiguos o fuera de alcance:**
  - varias figuras por página;
  - un adorno grande, o una mancha;
  - texto a menos de 2,5 mm;
  - rectas numéricas escaneadas;
  - páginas con varios visuales en el análisis.

  Riesgo residual documentado: una única letra enorme aislada, o texto que toca el dibujo, cuando el análisis afirma un solo visual. Sin OCR ni modelos de imagen; sin llamadas de pago, SQL remoto, Stripe ni cambios de planes. Validado solo con escaneos sintéticos.
- **Publicación:** implementación `71b6080` en `claude/fase-8-2b6-escaneos`, publicada en la [PR #30](https://github.com/TinyChat-up/ADAPTAULA/pull/30) hacia `main`, sin merge.
- **Siguiente acción:** revisar la PR; medir la cobertura con escaneos reales autorizados antes de ampliar el caso; no presentarlo como localización universal.

## 2026-10-14 — PR #29: redirección editorial como estudio pedagógico digital

- **Continuidad verificada antes de editar:** rama única `claude/variables-expuestas-repo-f2o2et`, actualizada y limpia en `6fa99fc25fa9a152febf882c0a0fbacfd0b84ae7`; la rama remota y `refs/pull/29/head` coinciden. Publicación comprobada con `git push --dry-run`. Se leen AGENTS, CLAUDE y el contexto compartido y se inspecciona el diff de Claude respecto a `main` (`70fb9ea`). PR #29 abierta y sin merge según el usuario; no se reinicia ni sustituye su rama.
- **Método:** capturas de diez pantallas × escritorio/móvil antes de modificar producto, decisión de sistema visual y rediseño sobre las primitivas existentes. Capturas finales comparadas visualmente; [galería versionada y método](qa/pr29/README.md), con copia ZIP entregada al usuario. Solo datos sintéticos y workspace local de prueba; no sesiones ni credenciales en los artefactos publicados.
- **Decisión ADR-025:** papel cálido, tinta y azul editorial; Inter en UI y Georgia del sistema en titulares públicos; filetes, numeración y jerarquía. Sin nuevos paquetes/fuentes, gradientes, halos, tarjetas flotantes ni animaciones ornamentales. Bordes de controles separados de los filetes decorativos. Contrastes sobre papel/blanco: tinta ≥12,96:1, texto secundario ≥5,73:1, enlaces ≥6,45:1 y borde de campo ≥3,31:1.
- **Portada:** dos hojas A4 legibles, con la misma tabla de animales, pregunta y opciones, sin marcar solución; demostración estática explícita. Copy de pasos y acceso conforme a Hacer magia o Revisar antes de crear, con descarga cuando la ficha esté lista. Tipografía, secciones públicas, navegación, acceso y CTA coherentes con el sistema.
- **Aplicación:** Inicio coloca atención y trabajos por delante de materiales/fichas, con una acción principal; cuotas y plan secundarios. Materiales, perfiles y adaptaciones pasan a filas. Subida, selección de perfil/modo y pantalla de adaptación enfatizan contenido y estado. Móvil conserva acciones visibles y diálogo nativo. Se corrige el reflujo con texto ampliado en cabecera, barra y acciones de filas.
- **Funciones de Claude conservadas:** rutas y redirecciones, retirada de «Próximamente», filtros, Plan y cuenta, estados, errores, cuotas y permisos. Sin cambios en `src/lib`, esquemas, SQL, Stripe, IA, pipeline, `components/material`, renderer ni PDF. Las clases de demo son exclusivamente web. Los grupos de rutas y límites de loading de ADR-024 conservan su protección del 404.
- **Archivos:** `globals.css`, primitivas UI, shell/navegación, Inicio/listas/Adaptar/uso, presentación de adaptación, componentes públicos y acceso. Nuevo `tests/e2e/editorial-interface.spec.ts`. Contexto actualizado en UX, PROJECT_STATUS, ARCHITECTURE y este registro; AGENTS/CLAUDE ya enlazan esos documentos.
- **Verificación final local:**
  - `pnpm typecheck` PASS. Al iniciar había tipos ignorados obsoletos de `.next/dev/types` de rutas retiradas por Claude; se regeneraron sin cambiar configuración ni producto.
  - `pnpm lint`: 0 errores, 1 aviso previo (`_id` en `tests/unit/analysis-run-auth.test.ts`).
  - **62/62 pruebas focalizadas, 8 archivos PASS**: boundaries, adaptation-web-boundaries, visual-boundaries, immediate-dispatch, next-tracing, pdf-single-renderer, pricing-truth y print-html. No se ejecutó toda la suite.
  - **4/4 Playwright PASS**, dos recorridos en escritorio 1440 y móvil 390: demo fiel/A4, movimiento reducido, salto al contenido y navegación pública; registro/perfil/subida válida e inválida/análisis simulado, revisión, estados de Inicio, filtros, menú con Escape/retorno de foco y resultado con fixture imprimible. Axe sin infracciones detectadas en las pantallas auditadas. Biblioteca a 320 px con texto al 200 % sin desbordamiento.
  - Sin desbordamiento horizontal en las diez pantallas capturadas a 1440/390; comprobación adicional de portada, Inicio, materiales, perfiles y Adaptar a 320/768/1280.
  - `pnpm build` PASS en el estado final: Google Fonts no bloquea esta sesión. No se cambia la carga de fuentes ni la red para conseguirlo. `git diff --check` PASS.

  Comandos portables (Chrome instalado para la configuración E2E por defecto):

  ```bash
  pnpm typecheck
  pnpm lint
  pnpm exec vitest run tests/unit/boundaries.test.ts tests/unit/adaptation-web-boundaries.test.ts tests/unit/visual-boundaries.test.ts tests/unit/immediate-dispatch.test.ts tests/unit/next-tracing.test.ts tests/unit/pdf-single-renderer.test.ts tests/unit/pricing-truth.test.ts tests/unit/print-html.test.ts
  pnpm exec playwright test tests/e2e/editorial-interface.spec.ts
  pnpm build
  ```

  En este cloud, Playwright utilizó configuración temporal equivalente con Chromium de `@sparticuz/chromium`, sin `--disable-web-security`, contra `next dev` y `fake-supabase.mjs` (PGlite). La configuración temporal solo cambia el binario disponible, escritorio a 1440, reportes y servidor ya iniciado. Los E2E generales desactualizados registrados por Claude no se reejecutan ni se corrigen aquí.
- **Límites:** QA local con proveedores simulados; no llamadas pagadas ni Supabase remoto. No se certifica Preview de Vercel, IA real ni accesibilidad con lector de pantalla. La ficha de resultado es un fixture sembrado, no una salida obtenida del modelo. El método de capturas explica la densidad reducida de la portada móvil larga para evitar un artefacto de teselas de Chromium.
- **Publicación autorizada:** commit sobre la misma rama y push para actualizar [PR #29](https://github.com/TinyChat-up/ADAPTAULA/pull/29), sin crear otra PR ni hacer merge.
- **Siguiente acción:** revisar galería y Preview de esa PR. Cualquier integración requiere una tarea posterior; después retomar el bloque de tests generales o la variante tabular del roadmap, por separado.

## 2026-10-13 — UI/UX: navegación sin pantallas vacías, «Plan y cuenta», «Adaptaciones» con filtros y movimiento

- **Base verificada:** `git fetch origin main` → `70fb9ea` (merge de PR #28; #25–#27 también integradas). La PR #25, de la rama `claude/variables-expuestas-repo-f2o2et`, ya estaba integrada (`6c91552`; en esta sesión la API de GitHub sí responde). Por eso la rama se reinicia desde `main` y este bloque va como cambio nuevo, sin apilarlo sobre historia ya integrada.
- **Petición:** mejorar la UI/UX sin romper nada, eliminar pantallas innecesarias y dar más dinamismo. Es solo presentación: sin migraciones ni cambios en datos, permisos, RLS, planes, cuotas, precios, IA, pipeline, renderer o PDF.
- **Pantallas retiradas:**
  - `/app/plantillas`, `/app/ayuda`, `/app/clases` y `/app/configuracion` eran pantallas «Próximamente» sin contenido; se elimina también `coming-soon.tsx`.
  - Redirigen (307, `next.config.ts`) a `/app`, `/como-funciona`, `/app/alumnos` y `/app/uso`. Comprobado con `curl`, también `/app/configuracion/facturacion` y `/app/clases/<id>`.
  - Configuración se funde en **«Plan y cuenta»** (`/app/uso`): uso del periodo, datos de la cuenta y ayuda.
  - Historial pasa a ser **«Adaptaciones»**, en la misma ruta y con filtros por estado (`?estado=`, recuento por filtro y `aria-current`).
- **Navegación:**
  - Escritorio: 5 entradas principales más «Plan y cuenta» (antes 8 + 2, tres de ellas vacías). La entrada activa lleva barra, fondo y `aria-current`.
  - Móvil: cabecera fija con el plan (enlaza a Plan y cuenta) y barra inferior con botón central y hoja «Más» animada.
- **Inicio:**
  - Cabecera con saludo y una línea que cambia según el estado.
  - Tarjetas con icono y barra, listas con icono y flecha, y la tarjeta entera de cada material como enlace.
  - Estado vacío con los tres pasos.
  - En el móvil, «Ver todas las adaptaciones» se lee «Ver todas» y conserva el nombre completo para lectores de pantalla.
- **Movimiento (`globals.css`, sin dependencias):**
  - Entrada de página (`app/app/(shell)/template.tsx`), `stagger`, `pop-in` y `meter-fill`.
  - `lift` al pasar el ratón y con el foco del teclado; botones con pulsación.
  - Esqueletos con brillo y `loading.tsx` en Inicio, Materiales, Perfiles, Adaptaciones y Plan y cuenta.
  - `reveal` en la web pública.
  - Regla: el texto solo se desplaza (`transform`), nunca cambia de opacidad. `prefers-reduced-motion` lo para todo. Ningún `loading.tsx` envuelve las rutas que deben responder 404 (ADR-024).
- **Web pública y acceso:** hero con vista previa del producto, cabecera fija, pasos con icono, tarjetas con icono, privacidad, CTA final, y login/registro/bienvenida a dos columnas. Copy, precios y promesas sin cambios (`pricing-truth` PASS).
- **Archivos:** `src/app/globals.css`, `src/components/ui/{button,feedback,layout}.tsx`, `src/components/app/*` (shell, navegación, barra móvil, pie, `page-skeleton.tsx`), `src/app/app/(shell)/{(inicio),materiales/(lista),historial,uso,alumnos,adaptar}/*`, `template.tsx`, `src/components/adaptation/adaptation-list.tsx`, `src/components/materials/uploader.tsx`, `src/components/marketing/*`, `src/app/(auth)/layout.tsx`, `src/app/app/bienvenida/page.tsx`, `next.config.ts`; documentación en `docs/UX.md`, `BILLING.md`, `ROADMAP.md`, `ARCHITECTURE.md` (ADR-024), `PROJECT_STATUS.md` y este registro.
- **Pruebas (locales, con PGlite y proveedores simulados; sin servicios remotos ni llamadas de pago):**
  - `pnpm typecheck` PASS.
  - `pnpm lint`: 0 errores y 1 aviso previo en `tests/unit/analysis-run-auth.test.ts`.
  - Unitarias de los 8 archivos afectados: 62/62 PASS (`boundaries`, `adaptation-web-boundaries`, `visual-boundaries`, `immediate-dispatch`, `next-tracing`, `pdf-single-renderer`, `pricing-truth`, `print-html`). No se ejecutó la suite completa.
  - **E2E Playwright** (escritorio 1280 y móvil 390, con axe y desbordamiento), servidor `next dev` con PGlite y Chromium 141 de `/opt/pw-browsers`:
    1. Primera pasada, sobre `1e94a8d` + UI: 46 PASS, 10 fallos (las mismas 5 pruebas en los dos tamaños) y 20 sin ejecutar, saltadas en serie tras esos fallos.
    2. Las 5 sobre `main` limpio (`70fb9ea`, sin la UI y con el servidor reiniciado desde cero): fallan igual, con el mismo error y en la misma línea.
    3. Pasada final sobre `main` + UI, excluyendo solo esas 5: 51 PASS y 5 fallos, también ajenos a la UI (explicados abajo). Las 10 pruebas saltadas en serie se ejecutaron aparte: 8 PASS, entre ellas `adaptation:77` (404 de otra cuenta) y `materials:267` (axe y desbordamiento) en móvil, más `magic-flow:140` con su fallo previo en los dos tamaños.
    4. Repeticiones: `adaptation:60` y `materials:145` en móvil, 3/3 PASS cada una; `free-plan:9` en escritorio, 1/2 PASS con la UI y 1/3 en `main` limpio.
  - `pnpm build` PASS: compila en 62 s y la lista de rutas ya no incluye `/app/plantillas`, `/app/ayuda`, `/app/clases` ni `/app/configuracion`.
  - Capturas antes/después de 13 pantallas, en escritorio y móvil.
- **Fallos E2E previos, ajenos a este bloque.** Todos se reproducen en `main` limpio, con el servidor reiniciado desde cero. Los tests son del 8-oct y la lógica cambió después.
  - Deterministas:
    - `adaptation-states:15`: el *seed* «lista con observaciones» ya no es imprimible con `render/readiness` (Hotfix 8.2A.1). La pantalla dice «La ficha no se puede mostrar completa todavía».
    - `magic-flow:50`, `:98` y `:140`: esperan la copy y el recorrido antiguos. Las fases eran «Revisando el resultado… Lista» y ahora (`bd83d80`) son «Organizando las actividades… Comprobando el resultado… Ficha lista». El aviso esperado era «La ficha necesita una revisión antes de estar lista» y ahora es «No hemos podido completar automáticamente esta ficha». Además, tras «Hacer magia» la prueba ya no llega a `/vista` con el doble simulado.
    - `render:39`: la app nombra bien el PDF («Descarga iniciada: Población y movilidad en Valdeloma.pdf»). Es el Chromium 141 *headless* del entorno el que da `download` como nombre sugerido de una descarga desde un `blob:`.
    - `visual-locator:47`: aparecen 3 enlaces «Localizar en el original» (vis_1–vis_3) donde el test espera uno, en modo estricto.
  - Intermitentes:
    - `materials:109`: carrera del test. Tras «Volver a analizar», `waitForAnalysis` encuentra el encabezado del análisis anterior y lee la cuota antes de que la acción reserve la unidad (9 en lugar de 10).
    - `free-plan:9`: a veces una adaptación de «Hacer magia» termina `blocked` (CTA «Revisar»), y el test solo acepta «Ver ficha|Ver progreso|Revisar adaptación».
    - `adaptation:60` y `materials:145`: carrera del helper `signUpAndOnboard`, que no espera a que termine el onboarding. La traza muestra el `goto` 22 ms después del POST: `/app/adaptar` → 307 `/app/bienvenida` → 307 `/app`. Arreglo de una línea: esperar `not.toHaveURL(/\/app\/bienvenida/)` tras «Entrar en Adaptaula».
  - Este bloque no modifica ningún test: todos los selectores de la E2E siguen valiendo.
- **Riesgos:**
  - La revisión manual con teclado y lector de pantalla sigue pendiente (Fase 7). axe solo cubre lo automatizable.
  - Las redirecciones son temporales (307) y se retiran cuando cada pantalla tenga contenido.
  - Cualquier `loading.tsx` nuevo debe respetar ADR-024 para no convertir 404 en 200.
- **Publicación:** la implementación (`5bb9cc1`) y este registro están en `claude/variables-expuestas-repo-f2o2et`, subidos por Git como *fast-forward* desde `1e94a8d`, que ya estaba en `main` a través de #25. A petición del usuario se abrió la [PR #29](https://github.com/TinyChat-up/ADAPTAULA/pull/29) hacia `main`. Sin merge.
- **Siguiente acción:**
  1. Revisar la PR #29 y, si se aprueba, integrarla. La integración la hace una persona.
  2. En un bloque propio, poner al día los E2E anteriores: la copy y el recorrido actuales de Hacer magia; un *seed* imprimible; esperar el estado «analizando» antes de leer la cuota; el nombre de descarga, comprobado en `Content-Disposition` o con el navegador fijado; localizar un visual concreto; aceptar «Revisar» en `free-plan`; y la espera tras el onboarding en `signUpAndOnboard`.
  3. Después, retomar la prioridad de Hacer magia del ROADMAP.

## 2026-10-13 — Fase 8.2B.5: selección única basada en tablas

- **Base verificada:** `git fetch origin main`, merge `bb38cd0` de **PR #27** y ascendencia de `4007e19`/`26904dc`. Rama nueva desde main actualizado: `phase8/seleccion-unica-tablas`. #27 ya está integrada; se corrige su estado en los documentos de continuidad. La consulta de PR abiertas por API sigue bloqueada (`Forbidden`), sin inferir su estado.
- **Fallo reproducido antes de producción:** fixture de animales/alimentación con tabla representada como imagen perdida terminaba sin sustitución; una tabla nativa no generaba necesidad visual y evitaba la corroboración. Dos pruebas fallaron antes del cambio (`/tmp/adaptaula-table-before.log`).
- **Implementación:** `adaptation/table-choice.ts` separa la relación entre celdas de la comprobación de fracciones, compartiendo controles literales en `single-choice.ts`. `materials/visuals/auto/table.ts` corrobora hash, página, cuadrícula, segmentos de bordes y texto de todas las celdas contra el PDF. La política exige evidencia también para tablas nativas y recortes listos; añade resultado tabular/evidencia al contrato visual, conserva tabla/opciones/consigna/ids/enlaces/clave y se detiene si falla. Prompt nuevo inmutable `visual-substitute/v4.ts`, salida estricta y códigos seguros; hasta dos intentos por actividad/ejecución, sin recibir clave ni aprobación intermedia. Las fracciones conservan v3; otros formatos v2.
- **Decisión/alcance (ADR-023):** solo consulta literal reconocida `Según la tabla, ¿qué {columna} corresponde a «{fila}»? Elige una opción.`, primera columna identifica filas, 2–6 columnas, 1–12 filas, sin celdas vacías, encabezados/filas ambiguos ni unidad separada, opciones textuales del vocabulario de la columna y una sola coincidente con clave `source`. Se rechazan inferencias, alternativas numéricas o ajenas a la columna, sinónimos/equivalencias, claves inferidas y modificaciones incompatibles. La tabla permanece necesaria para resolver la actividad.
- **Pruebas:** fixtures sintéticos y mocks en `tests/support/table-choice-case.ts`, unitarias/contrato de proveedor en `table-choice.test.ts` y `table-choice-prompt.test.ts`, orquestador real con PGlite local y fuente PDF en `tests/db/magic-visual-policy.test.ts`. Cubren dato correcto y otra fila/columna, celdas alteradas/ausentes/combinadas, encabezados ambiguos, dos o cero respuestas, clave contradictoria, filtración de solución, fuente inventada/no corroborada/hash cambiado, corrección válida en segundo intento y dos fallos con parada honesta. La integración verifica `ready` e imprimible o `blocked` sin entrega/consumo; registra versión 4 e intentos. Sin Supabase remoto.
- **Resultados:** **133 pruebas focalizadas en 10 archivos PASS** (132 juntas y revalidación del área al añadir un caso y endurecer bordes; no suite completa); **3 PDF Chromium PASS** (tabla, selección de fracciones y regresión de ficha de fracciones); `pnpm typecheck` PASS; `pnpm lint` sin errores, un aviso previo en `tests/unit/analysis-run-auth.test.ts`; `git diff --check` PASS. Comandos reproducibles:

  ```bash
  pnpm exec vitest run tests/unit/table-choice.test.ts tests/unit/table-choice-prompt.test.ts tests/unit/single-choice-substitution.test.ts tests/unit/single-choice-prompt.test.ts tests/unit/visual-substitution.test.ts tests/unit/pedagogical-equivalence.test.ts tests/unit/magic-visual-policy.test.ts tests/db/magic-visual-policy.test.ts tests/unit/boundaries.test.ts tests/unit/visual-boundaries.test.ts
  pnpm exec vitest run --config vitest.pdf.config.mts tests/pdf/table-choice-substitution.test.ts tests/pdf/single-choice-substitution.test.ts tests/pdf/automatic-visuals.test.ts
  pnpm typecheck
  pnpm lint
  ```

- **PDF inspeccionado:** `.pdf-smoke/table-choice-substitution/sheet.pdf`, una página con encabezados contrastados, filas alineadas, tabla/pregunta/opciones juntas, tres círculos vacíos, clave y notas docentes ausentes. No se modifica CLARO ni la tipografía. Se reutiliza la normalización del glifo de paréntesis de Inter únicamente en la extracción del test, no en producto.
- **Markdown actualizados:** PROJECT_STATUS, DEVELOPMENT_LOG, ROADMAP, ARCHITECTURE (ADR-023), VISUAL_RESOURCES y PROMPTS. AGENTS/CLAUDE siguen coherentes con sus enlaces al contexto compartido, sin duplicar el estado.
- **Riesgos y pendiente real:** la evidencia compara estructura y capa de texto del PDF con posición/tinta, **no OCR independiente de los glifos**; no certifica capas de texto falsas ni corrobora aquí la transcripción de pregunta/clave. Escaneos, tablas sin cuadrícula, celdas multilínea, tablas duplicadas y paráfrasis desconocidas se detienen. Cobertura conservadora, aún pendiente IA real y runtime Vercel. Sin migraciones, SQL remoto, llamadas de pago, cambios de Stripe/Max/planes/precios/cuotas ni auditoría económica. La compilación bloqueada por Google Fonts no se repite ni se cambia el producto para sortearla.
- **Publicación:** implementación `1cc8833`, rama `phase8/seleccion-unica-tablas` subida por Git HTTPS. `gh pr create --base main --head phase8/seleccion-unica-tablas` falla con `Post https://api.github.com/graphql: Forbidden`; **PR no creada desde este entorno**. [Abrir formulario de PR](https://github.com/TinyChat-up/ADAPTAULA/pull/new/phase8/seleccion-unica-tablas). Título preparado: «Fase 8.2B.5: selección única de tablas corroboradas»; descripción local en `/tmp/adaptaula-table-pr.md`. Sin merge.
- **Siguiente acción:** revisar esta rama/PR y el PDF; después ampliar solo una variante verificable de consulta con sus fixtures/evidencia. Validar IA real/Vercel en una tarea posterior autorizada, sin presentar mocks como validación remota.

## 2026-10-13 — Fase 8.2B.4: selección única en la sustitución visual

**Estado actualizado en 8.2B.5:** PR #27 integrada en `bb38cd0`, verificado por Git. Los detalles de publicación siguientes reflejan el bloqueo original de esa sesión.

- **Precondición verificada:** PR #26 integrada en `main` / `d665d5b`, comprobada con `git fetch origin main`, mensaje de merge y ascendencia de `65515a8`. La consulta por API sigue devolviendo `Forbidden`; no se infiere el estado de otras PR. Rama nueva: `phase8/seleccion-unica-automatica`.
- **Problema reproducido antes de modificar producción:** dos pruebas fallaban. Una imagen perdida con opciones A/B/C y clave `B` no permite al generador existente deducir su fracción; la sustitución rechazaba `select_option` con `no_equivalent_activity`. No era la parada `needs_decision` del planificador.
- **Contrato descubierto:** análisis sin campo estructurado de opciones, alternativas en texto y clave en `expected_answer`; documento con `choice`, `multiple`, ids y `answer_key`; renderer CLARO ya compatible. No hay migración ni versión nueva de esos contratos.
- **Implementación:** `src/lib/adaptation/single-choice.ts` extrae listas explícitas y valida coherencia matemática; `prompts/visual-substitute/v3.ts` propone geometría y conserva opciones, sin recibir clave. Integrado en `auto/assistants.ts`, `auto/policy.ts`, `pedagogical-equivalence.ts`, `substitution-feedback.ts` y `visual-policy.ts`. Se mantiene v2 para otros formatos y el máximo de dos intentos. La aplicación conserva claves, ids, enlaces y procedencia, con opciones en el contrato existente de respuesta.
- **Alcance deliberado (ADR-022):** lectura de fracción coloreada en barras/círculos, consigna reconocida, 2–8 alternativas fraccionarias en listas consecutivas A)…H), clave inequívoca. Se mantienen etiquetas/textos/orden, número de partes y una sola respuesta correcta. Se rechazan cambios de opciones/solución, pistas, complementos, claves ambiguas y transformaciones previas incompatibles. No implementa conversiones de preguntas abiertas, selección múltiple ni otros formatos.
- **Pruebas nuevas:** fixture y PDF sintéticos en `tests/support/single-choice-case.ts`; unitarias en `single-choice-substitution.test.ts` y `single-choice-prompt.test.ts`; integración con orquestador y migraciones reales sobre **PGlite local del entorno cloud**, sin Supabase remoto; PDF con Chromium en `tests/pdf/single-choice-substitution.test.ts`. Asistentes simulados en todos los casos.
- **Resultados:** `pnpm typecheck` PASS; ESLint focalizado en los 12 archivos TypeScript afectados PASS; 103 pruebas/8 archivos PASS; 2 PDF/2 archivos PASS; `git diff --check` PASS. Regresión existente de fracciones incluida. Comandos reproducibles:

  ```bash
  pnpm exec vitest run tests/unit/single-choice-substitution.test.ts tests/unit/single-choice-prompt.test.ts tests/unit/pedagogical-equivalence.test.ts tests/unit/magic-visual-policy.test.ts tests/unit/visual-substitution.test.ts tests/db/magic-visual-policy.test.ts tests/unit/boundaries.test.ts tests/unit/visual-boundaries.test.ts
  pnpm exec vitest run --config vitest.pdf.config.mts tests/pdf/single-choice-substitution.test.ts tests/pdf/automatic-visuals.test.ts
  ```

- **PDF inspeccionado:** una página, pregunta/barra/opciones juntas, círculos sin marcar, sin clave ni notas docentes. El extractor pdf.js representa el paréntesis alternativo de Inter como U+E082; el test normaliza ese glifo solo al comprobar texto extraído y verifica además el HTML literal. El paréntesis se ve correctamente en la página renderizada. No se cambia la tipografía del producto.
- **Documentación compartida actualizada:** PROJECT_STATUS, ROADMAP, ARCHITECTURE (ADR-022), VISUAL_RESOURCES, PROMPTS y este registro. AGENTS/CLAUDE ya enlazan estos documentos y conservan el protocolo común, sin duplicarlo.
- **Pendiente real:** eficacia del prompt con proveedores reales, calidad del análisis de nuevas fuentes y runtime en Vercel. La comprobación matemática prueba coherencia con análisis/clave, no que un original ilegible se haya transcrito correctamente. No se ejecutaron llamadas pagadas, SQL remoto, migraciones, Stripe ni cambios comerciales. No se repitió toda la suite ni la compilación bloqueada por Google Fonts.
- **Publicación:** implementación subida en `26904dc`, rama `phase8/seleccion-unica-automatica`. `gh pr create` falló con `Post https://api.github.com/graphql: Forbidden`: **PR no creada desde este entorno**. [Abrir el formulario de PR](https://github.com/TinyChat-up/ADAPTAULA/pull/new/phase8/seleccion-unica-automatica). Título preparado: «Fase 8.2B.4: selección única verificable en Hacer magia»; alcance y validación constan en esta entrada. Sin merge automático.
- **Siguiente acción:** revisar esta rama/PR; después diseñar un fixture y verificador para una segunda clase de selección única (lectura de un dato de tabla), preservando opciones, clave y trazabilidad. No habilitar selección genérica solo por la declaración de un modelo.

## 2026-10-13 — Sustitución pedagógica con corrección acotada

- **Base:** `main` / `6c91552`; inspeccionadas las integraciones #24 (equivalencia) y #25 (ilustraciones, contratos y costes). `origin/main` actualizado antes de crear la rama `phase8/sustitucion-pedagogica-acotada`.
- **Problema reproducido:** la sustitución podía convertir formatos cerrados en escritura, añadir una operación o perder restricciones; el segundo intento repetía la misma petición sin indicar el fallo. Ocho casos nuevos fallaban antes del cambio.
- **Implementación:** controles en `pedagogical-equivalence.ts`; códigos de rechazo permitidos en `substitution-feedback.ts`; prompt inmutable nuevo `visual-substitute/v2.ts`; conexión y corrección en `auto/assistants.ts` y `auto/policy.ts`. Máximo existente de dos intentos, sin reintentar una negativa explícita o error permanente como corrección pedagógica. Los errores transitorios mantienen el mecanismo de reintento del job.
- **Pruebas:** equivalencia y política visual unitarias, frontera del prompt/proveedor y orquestación sobre PGlite. Asistentes simulados; sin Anthropic/OpenAI reales. La integración comprueba rechazo → corrección → ficha imprimible y registros de ambos intentos.
- **Documentación:** nuevos `PROJECT_STATUS.md` y este registro; prioridades en `ROADMAP.md`, decisión ADR-021 en `ARCHITECTURE.md`, contrato en `VISUAL_RESOURCES.md` y `PROMPTS.md`; enlaces de continuidad en `AGENTS.md` y `CLAUDE.md`. Se reutilizan los documentos existentes en lugar de duplicar decisiones o próximos pasos.
- **Validación real pendiente:** rendimiento pedagógico del prompt v2 con modelos reales, imágenes generadas y Vercel. No se ejecutó SQL remoto, no hay migración nueva ni cambios de facturación.
- **Cierre de calidad:** por petición expresa del usuario se limita la verificación al área modificada, typecheck, lint y una regresión PDF; no se vuelve a ejecutar `pnpm check` completo. El bloqueo de red de Google Fonts sigue documentado, sin modificar fuentes del producto.
- **Resultados:** `pnpm typecheck` PASS; ESLint sobre los nueve archivos TypeScript afectados PASS; `pnpm exec vitest run tests/unit/pedagogical-equivalence.test.ts tests/unit/magic-visual-policy.test.ts tests/unit/visual-substitution.test.ts tests/db/magic-visual-policy.test.ts` **60/60 PASS**; `pnpm exec vitest run --config vitest.pdf.config.mts tests/pdf/automatic-visuals.test.ts` **1/1 PASS** (PDF real de dos páginas, geometría y espacios vacíos conservados). `git diff --check` PASS. Estos resultados no certifican llamadas reales ni el despliegue.
- **Riesgos:** controles lexicales conservadores (pueden rechazar paráfrasis válidas), no una demostración completa de equivalencia; los formatos cerrados sin representación compatible terminan honestamente. El límite de dos intentos es por actividad/ejecución; los reintentos técnicos del job siguen su presupuesto existente.
- **Publicación:** rama subida a GitHub; implementación y pruebas en `8ad483e`. `gh pr create --base main --head phase8/sustitucion-pedagogica-acotada` falló con `Post https://api.github.com/graphql: Forbidden` (también se bloquean consultas REST). **PR no creada**; [abrir el formulario de PR](https://github.com/TinyChat-up/ADAPTAULA/pull/new/phase8/sustitucion-pedagogica-acotada). No se ha realizado merge. El bloqueo es acceso a la API desde el entorno, no una prueba de credenciales inválidas.
- **Siguiente acción exacta:** abrir/revisar la PR de esta rama cuando esté disponible GitHub, leer estado y roadmap y comprobar main/PR abiertas. Después, reproducir con fixture una selección única que hoy requiere decisión y diseñar su ejecutor conservando opciones y clave; implementar solo ese formato.

## 2026-10-20 — Integridad de originales: corrección focalizada de A1

- Base `origin/main` / `8a7e327`; rama independiente `codex/integridad-originales`, [PR #50](https://github.com/TinyChat-up/ADAPTAULA/pull/50) abierta sin merge. La PR #49 seguía abierta: no se modifica ni fusiona. Su informe se leyó desde su rama local. [Detalle de implementación, pruebas y despliegue](qa/integridad-originales/README.md).
- Reproducción previa determinista sobre el cron real: falla al conservar `uploaded` pero borrar el objeto y contar una eliminación inexistente. La prueba pasa después del cambio.
- Migración 029: ventana técnica de dos horas y tabla privada de reclamaciones/rutas, RPC de finalización atómica y cleanup con lease/token. PostgreSQL resuelve el ganador bajo el lock del material; Storage siempre se llama fuera de esa transacción. Triggers impiden publicar o reutilizar identidades/rutas reclamadas. No se altera ningún original ni dato educativo de los fixtures.
- El worker conserva intentos/rutas ante fallos, verifica ausencia tras DELETE, cuenta solo filas confirmadas y recupera leases. Lápidas persistentes permiten barrer PUT tardíos sin doble conteo ni un plazo de retención inventado. Los rechazos de validación dejan seguimiento en lugar de borrar ciegamente; los materiales pendientes siguen ocultos en biblioteca.
- Ventana heredada conservadora al aplicar la migración; se retira el corte de 60 minutos incompatible con los tokens de 7200 s. Mensaje 410 de subida caducada, sin rediseñar la interfaz.
- Pruebas locales nuevas A–L con barreras, fallos inyectados, expiraciones controladas y PGlite; regresión de BD por los triggers nuevos, E2E escritorio/móvil de subida y dos crons, typecheck/lint/build. Recuentos finales y comandos en el QA; no confundir PGlite de una conexión con estrés multisesión de Supabase.
- Sin consultas o cambios Supabase/Vercel, SQL remoto, Stripe, modelos/prompt/pipeline modificados, IA pagada, cuentas reales ni merge. El backend no requiere una exploración visual de Product Design; se conserva la interfaz existente.
- Siguiente acción: revisión e integración manual, después staging autorizado con backup y cron/ingesta antiguos pausados y drenados, aplicar 029 y desplegar código compatible. No activar el cron antiguo como rollback ni borrar las lápidas. Sin migración, el flujo nuevo falla de forma cerrada.
