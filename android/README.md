# AdaptAula para Android

App nativa en Kotlin y Jetpack Compose. Hace lo mismo que la de [iPhone](../ios/README.md): lee una ficha, la adapta con Gemma 4 dentro del móvil y crea un PDF. No tiene servidor, cuentas ni claves.

## Requisitos

- Android 12 o posterior.
- Con IA: Google recomienda 8 GB de memoria para este modelo. La app lo permite desde 6 GB y avisa de que puede ir lento. Hacen falta 2,6 GB para descargarlo, solo con wifi.
- Sin IA: funciona en modo básico, como en iPhone.

Para probarla: abrir la carpeta `android/` en Android Studio y ejecutar en un móvil. También vale el archivo `adaptaula-android` que deja cada ejecución de *App Android* en GitHub Actions.

## Cómo está hecha

| Carpeta | Qué hace |
|---|---|
| `nucleo/` | Reglas pedagógicas, lectura de la estructura, peticiones a la IA, currículo y pictogramas. Kotlin sin Android, con sus pruebas. |
| `app/` | Pantallas, cámara, PDF, descarga del modelo y `GemmaTextModel`, el único archivo que usa LiteRT-LM. |

- Los pictogramas y su diccionario se toman de `ios/AdaptAula/Pictogramas`, para no tener dos copias. Se aplica la misma licencia CC BY-SA 4.0.
- Las reglas de `nucleo/` son una traducción de `ios/AdaptAula/Model` y `ios/AdaptAula/AI`. **Un cambio en una hay que hacerlo en la otra.** Una prueba falla si las peticiones a la IA dejan de ser iguales.
- La foto se lee con ML Kit, que envía a Google datos técnicos de uso, nunca la imagen ni el texto. Hay que declararlo en la ficha de Google Play.
- La descarga usa WorkManager y `Transfer`: sigue con la app cerrada y retoma los cortes. El gestor de descargas de Android se descartó porque entregó mal el archivo en una de tres pruebas.

```bash
./gradlew :nucleo:test            # reglas, sin móvil
./gradlew :app:assembleDebug      # app para instalar
```

## Pendiente antes de publicar

- Probar en móviles reales: calidad, memoria y tiempo con Gemma cargada. `GemmaTest` la prueba en un emulador, que no sirve para medir el tiempo de un móvil.
- Cuenta de Google Play, firma, política de privacidad y declaración de datos.
