package es.adaptaula.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import es.adaptaula.app.AppModel
import es.adaptaula.app.BuildConfig
import es.adaptaula.app.ModelDownload
import es.adaptaula.app.ModelStatus
import es.adaptaula.app.R

/** Explica qué se descarga y cuánto ocupa antes de empezar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelDownloadSheet(download: ModelDownload, close: () -> Unit) = ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 16.dp), Arrangement.spacedBy(16.dp)) {
        Column {
            MarkedTitle("Descarga la IA", Color.Transparent)
            MarkedTitle("una sola vez", Teal)
        }
        Text("Es Gemma 4, una IA abierta de Google. Reescribe las fichas dentro de tu móvil y después funciona sin internet.")
        NoteBox(color = Paper) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                IconLine(R.drawable.ic_storage, "Ocupa ${download.size}")
                IconLine(R.drawable.ic_wifi, "Se descarga solo con wifi")
                IconLine(R.drawable.ic_lock, "Tus fichas no salen del móvil")
                if (download.isTight) IconLine(R.drawable.ic_warning, "Tu móvil tiene la memoria justa. Puede ir lento.")
            }
        }
        when (val status = download.status) {
            ModelStatus.Downloading -> {
                LinearProgressIndicator({ download.progress.toFloat() }, Modifier.fillMaxWidth().height(8.dp), color = Ink, trackColor = Ink.copy(alpha = 0.12f))
                Text("Descargando, ${percent(download)}. Puedes salir de la app. Si se para, comprueba el wifi y seguirá sola.", fontSize = 15.sp)
            }
            ModelStatus.Checking -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Ink)
                Text("Comprobando que ha llegado bien")
            }
            ModelStatus.Ready -> IconLine(R.drawable.ic_check_circle, "Ya está lista.", isBold = true)
            is ModelStatus.Failed -> IconLine(R.drawable.ic_warning, status.reason, isBold = true)
            ModelStatus.Missing, ModelStatus.Unsupported ->
                Text("Sin ella la app cambia la letra, separa las frases y pone pictogramas, pero no reescribe los textos ni baja el nivel.", fontSize = 15.sp, color = Soft)
        }
        when (download.status) {
            ModelStatus.Missing -> PrimaryButton("Descargar", download::start)
            is ModelStatus.Failed -> PrimaryButton("Probar otra vez", download::start)
            ModelStatus.Downloading -> SecondaryButton("Cancelar la descarga", download::cancel)
            ModelStatus.Ready -> PrimaryButton("Empezar", close)
            ModelStatus.Checking, ModelStatus.Unsupported -> Unit
        }
        if (download.status != ModelStatus.Ready) {
            TextButton(close, Modifier.align(Alignment.CenterHorizontally)) { Text(if (download.status == ModelStatus.Downloading) "Seguir en la app" else "Ahora no", fontSize = 16.sp) }
        }
    }
}

private fun percent(download: ModelDownload) = "${(download.progress * 100).toInt()} %"

/** Aviso corto en la pantalla de inicio y en las opciones mientras falta la IA. */
@Composable
fun ModelNote(download: ModelDownload, modifier: Modifier = Modifier) {
    var isOpen by remember { mutableStateOf(false) }
    if (download.status == ModelStatus.Unsupported) {
        NoteBox(modifier, Paper) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Adaptación básica", fontWeight = FontWeight.SemiBold)
                Text("Este móvil no tiene memoria para la IA. La app cambia la letra, separa las frases y ordena los pasos, con las palabras del original.", fontSize = 15.sp)
            }
        }
        return
    }
    val isBusy = download.status == ModelStatus.Downloading || download.status == ModelStatus.Checking
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Note).clickable { isOpen = true }.padding(14.dp).testTag("modelNote"),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                when (download.status) {
                    ModelStatus.Downloading -> "Descargando la IA, ${percent(download)}"
                    ModelStatus.Checking -> "Comprobando la IA"
                    is ModelStatus.Failed -> "La descarga se ha parado"
                    else -> "Falta descargar la IA"
                },
                fontWeight = FontWeight.SemiBold,
            )
            Text(if (isBusy) "Mientras, puedes hacer adaptaciones básicas." else "Hace falta para reescribir los textos y bajar el nivel.", fontSize = 15.sp)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null)
    }
    if (isOpen) ModelDownloadSheet(download) { isOpen = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(app: AppModel, close: () -> Unit) = ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    val context = LocalContext.current
    @Composable
    fun link(text: String, address: String) = TextButton({ context.startActivity(Intent(Intent.ACTION_VIEW, address.toUri())) }) { Text(text, color = Violet) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), Arrangement.spacedBy(10.dp)) {
        SectionTitle("Privacidad")
        Text("La foto se lee y se adapta dentro del móvil. AdaptAula no tiene servidor, no pide cuenta y no recoge datos.")
        Text("Para leer la foto usa ML Kit, de Google. Google recibe datos técnicos de uso, como el modelo de móvil, pero nunca la foto ni el texto.")
        Text("Las fichas se guardan solo en este móvil. Para borrar una, mantenla pulsada en la pantalla de inicio.")
        Text("No escribas nombres de alumnos. La app quita las líneas de nombre y fecha, y avisa si encuentra otros.")
        SectionTitle("Sobre la IA", Modifier.padding(top = 10.dp))
        Text("Usa Gemma 4, de Google, dentro de tu móvil. Puede equivocarse: revisa siempre la ficha antes de repartirla.")
        Text("AdaptAula no diagnostica ni decide medidas. Propone cambios y tú eliges.")
        Text("La IA se descarga una vez de Hugging Face. Esa web recibe la petición de descarga, como cualquier otra, pero nunca tus fichas. Gemma 4 y el motor LiteRT-LM tienen licencia Apache 2.0.")
        link("Gemma 4 en Hugging Face", "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm")
        link("Licencia Apache 2.0", "https://www.apache.org/licenses/LICENSE-2.0")
        if (app.download.status == ModelStatus.Ready) SecondaryButton("Borrar la IA y liberar ${app.download.size}", app::removeModel)
        SectionTitle("Pictogramas", Modifier.padding(top = 10.dp))
        Text("Son de Mulberry Symbols, © Steve Lee, con licencia Creative Commons BY-SA 4.0. Se han pasado a imagen y se les ha puesto nombre en español. Los de instrucciones, como rodear o unir, son nuestros.")
        link("mulberrysymbols.org", "https://mulberrysymbols.org")
        link("Ver la licencia", "https://creativecommons.org/licenses/by-sa/4.0/")
        Text("Versión ${BuildConfig.VERSION_NAME}", fontSize = 14.sp, color = Soft)
    }
}
