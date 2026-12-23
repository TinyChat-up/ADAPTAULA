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
| `AI/` | `AdaptationEngine` tiene las reglas pedagógicas. `AppleTextModel` es el único archivo que usa Foundation Models. |
| `Capture/` | Escáner, Vision y PDF. |
| `Export/` | PDF en A4. |
| `Views/` | Pantallas. |

Decisiones:

- La IA trabaja bloque a bloque, porque el contexto del modelo es pequeño. Si un bloque falla, se queda el original y se avisa.
- Si la IA cambia una cifra de un enunciado al adaptar la ficha, se descarta su versión.
- Ningún cambio del asistente se aplica hasta que el docente lo acepta, y se puede deshacer.
- El PDF no imprime el diagnóstico ni el nivel.
- Al modelo llega la necesidad («una idea por frase»), no el diagnóstico.
- `ScriptedTextModel` solo existe en `DEBUG`, para las pruebas de pantalla.

## Pendiente antes de publicar

- Probar la calidad de las adaptaciones con fichas reales en un iPhone compatible. Las pruebas automáticas no miden eso.
- Dirección web de la política de privacidad y de soporte, para App Store Connect.
- Cuenta de desarrollador de Apple y firma.
- Anuncios y compra para quitarlos: no están. Cambiarían la declaración de privacidad.
