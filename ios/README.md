# AdaptAula para iPhone

App nativa en SwiftUI. Lee una ficha con la cámara, la adapta con el modelo de Apple Intelligence del propio iPhone y crea un PDF. No tiene servidor, cuentas, claves ni dependencias externas. Es independiente de la web de este repositorio.

## Requisitos

- Xcode 26 o posterior y iOS 26 o posterior.
- Con IA: iPhone con Apple Intelligence activada (15 Pro o posterior de los compatibles).
- Sin IA: funciona en modo básico. Cambia la letra, separa frases y ordena pasos, pero no reescribe ni baja el nivel.

Para probarla: abrir `AdaptAula.xcodeproj`, elegir el equipo en *Signing & Capabilities*, cambiar el identificador `es.adaptaula.app` si hace falta y ejecutar en un iPhone. El simulador de las pruebas en la nube no tiene Apple Intelligence.

## Cómo está hecha

| Carpeta | Qué hace |
|---|---|
| `Model/` | Ficha por bloques, lectura de la estructura, cambios propuestos y comprobaciones sin IA. |
| `AI/` | `AdaptationEngine` tiene las reglas pedagógicas. `PromptedTextModel` tiene las peticiones, iguales para cualquier modelo. `AppleTextModel` es el único archivo que usa Foundation Models. |
| `Capture/` | Escáner, Vision y PDF. |
| `Export/` | PDF en A4. También dice dónde queda cada bloque, para poder tocarlo en pantalla. |
| `Pictogramas/` | 350 imágenes de Mulberry Symbols, 11 propias de instrucciones (`picto-accion-*`) y `pictogramas.json`, el diccionario en español. |
| `Views/` | Pantallas. |

Decisiones:

- La IA trabaja bloque a bloque, porque el contexto del modelo es pequeño. Si un bloque falla, se queda el original y se avisa.
- Si la IA cambia una cifra, un hueco o la acción (rodear, unir…) de un enunciado, se descarta su versión.
- Los ejemplos resueltos están escritos a mano. En las pruebas, la IA daba la respuesta de la actividad del alumno.
- En los problemas de cálculo no se piden opciones a la IA, porque se equivoca al calcular.
- Al bajar de curso, `Curriculum` da a la IA los contenidos del ciclo. El currículo los fija por ciclos, no por cursos. Las cifras de los problemas no se cambian: si no son de ese nivel, se avisa.
- Los pictogramas vienen puestos en TEA y discapacidad intelectual, con la instrucción siempre en primer lugar.
- Ningún cambio del asistente se aplica hasta que el docente lo acepta, y se puede deshacer.
- El PDF no imprime el diagnóstico ni el nivel.
- Al modelo llega la necesidad («una idea por frase»), no el diagnóstico.
- La pantalla del resultado enseña las páginas reales del PDF, así que lo que se ve es lo que se imprime.
- Los pictogramas se eligen con un diccionario, sin IA. Si una palabra no está o es ambigua, no se pone dibujo. El docente puede añadir, cambiar o quitar.
- `ScriptedTextModel` solo existe en `DEBUG`, para las pruebas de pantalla.

## Licencia de los pictogramas

Son de [Mulberry Symbols](https://mulberrysymbols.org), © 2018-2026 Steve Lee, con licencia [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Se han convertido de SVG a PNG de 256 px y se les ha puesto nombre en español. Las imágenes y `pictogramas.json` conservan esa misma licencia. El crédito sale en «Información» y al pie de cada ficha con pictogramas. No se usa ARASAAC porque su licencia (CC BY-NC-SA) no permite el uso comercial.

## Pendiente antes de publicar

- Probar la calidad de las adaptaciones con fichas reales en un iPhone compatible. Las pruebas automáticas no miden eso.
- Dirección web de la política de privacidad y de soporte, para App Store Connect.
- Cuenta de desarrollador de Apple y firma.
- Anuncios y compra para quitarlos: no están. Cambiarían la declaración de privacidad.
