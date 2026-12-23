# Probar y publicar AdaptAula

No hace falta VS Code ni instalar ninguna IA. La app descarga Gemma ella sola la primera vez (2,6 GB, con wifi).

## Probar en el Mac

Hace falta un Mac con Apple Silicon (M1 o posterior), [Xcode 26](https://apps.apple.com/es/app/xcode/id497799835) y unos 40 GB libres.

1. Descarga el repositorio con [GitHub Desktop](https://desktop.github.com) y abre `ios/AdaptAula.xcodeproj`.
2. Espera a que Xcode baje el paquete LiteRT-LM. La primera vez tarda unos minutos.
3. Arriba, elige un simulador, como «iPhone 17», y pulsa ▶.
4. En la app, pulsa «Descargar». Cuando termine, pulsa «Otras formas de empezar» y «Probar con un ejemplo».

El simulador no tiene cámara: usa «Elegir foto de una ficha». La primera adaptación puede tardar un par de minutos, porque la IA se prepara. Las siguientes van más rápido.

### En tu iPhone

1. Conecta el iPhone al Mac y activa el modo de desarrollador en Ajustes, Privacidad y seguridad.
2. En Xcode, abre el proyecto, «Signing & Capabilities», y elige tu equipo. Si el identificador `es.adaptaula.app` está ocupado, cámbialo.
3. Elige tu iPhone arriba y pulsa ▶.

Si usas una cuenta gratuita y Xcode rechaza «Increased Memory Limit», quita esa línea de «Signing & Capabilities» solo para probar. Con la cuenta de pago tiene que estar.

## Probar en Android

Lo más rápido: abre este repositorio desde el móvil con tu cuenta de GitHub, entra en «Releases», descarga `app-debug.apk` y permite instalar apps de ese origen. La otra opción es abrir la carpeta `android/` en [Android Studio](https://developer.android.com/studio), conectar el móvil y pulsar ▶.

Google recomienda 8 GB de memoria para la IA. Con menos de 5 GB la app funciona en modo básico.

## Qué mirar en la prueba

Usa 10 fichas reales **sin nombres de alumnos**. Apunta cuántas repartirías con un retoque pequeño, cuánto tarda cada una y si la app se cierra. Con 7 o más, adelante.

## Publicar en App Store

1. Date de alta en el [Apple Developer Program](https://developer.apple.com/programs/). Es de pago y anual.
2. Publica `PRIVACIDAD.md` en una página web, con tu nombre y tu correo. Apple y Google piden el enlace.
3. En [App Store Connect](https://appstoreconnect.apple.com) crea la app con el identificador `es.adaptaula.app` y copia los textos de `APP-STORE.md`.
4. En Xcode elige «Any iOS Device», menú Product, Archive. Después, «Distribute App» y «App Store Connect».
5. Haz las capturas en el simulador de iPhone 17 Pro Max con Cmd + S.
6. Elige la compilación y pulsa «Enviar a revisión».

## Publicar en Google Play

1. Crea la cuenta en [Google Play Console](https://play.google.com/console/signup). Se paga una vez.
2. Si la cuenta es personal y nueva, Google exige [una prueba cerrada con 12 personas durante 14 días seguidos](https://support.google.com/googleplay/android-developer/answer/14151465?hl=es) antes de publicar. Conviene empezar ya.
3. En Android Studio, menú Build, «Generate Signed App Bundle», crea tu clave. **Guárdala fuera del repositorio y haz una copia.**
4. Sube el archivo `.aab`, copia los textos de `GOOGLE-PLAY.md` y rellena la seguridad de los datos como se indica ahí.
