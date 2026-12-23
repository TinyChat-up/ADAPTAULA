package es.adaptaula.app.ui

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import es.adaptaula.app.AppModel
import es.adaptaula.app.ModelStatus
import es.adaptaula.app.R
import es.adaptaula.app.TextReader
import es.adaptaula.nucleo.Sample
import es.adaptaula.nucleo.Worksheet
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(app: AppModel) {
    var showsAbout by remember { mutableStateOf(false) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.simbolo), null, Modifier.size(34.dp))
            Text("AdaptAula", Modifier.weight(1f).padding(start = 8.dp), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            IconButton({ showsAbout = true }) { Icon(painterResource(R.drawable.ic_info), "Información y privacidad") }
        }
        SheetsDrawing(Modifier.fillMaxWidth().height(210.dp).padding(top = 10.dp))
        MarkedTitle("La misma ficha,", Color.Transparent, Modifier.padding(top = 14.dp))
        MarkedTitle("a su medida", Color(0xFFF9B3A8))
        Text("Hazle una foto y elige qué necesita tu alumno.", Modifier.padding(top = 10.dp), color = Soft, textAlign = TextAlign.Center)
        Actions(app, Modifier.padding(top = 22.dp))
        if (app.download.status != ModelStatus.Unsupported && !app.hasAI) ModelNote(app.download, Modifier.padding(top = 14.dp))
        IconLine(R.drawable.ic_lock, "Tus fichas no salen del móvil", Modifier.padding(top = 14.dp))
        if (app.saved.isNotEmpty()) Recent(app, Modifier.padding(top = 30.dp))
    }
    if (showsAbout) AboutSheet(app) { showsAbout = false }
}

@Composable
private fun Actions(app: AppModel, modifier: Modifier) {
    val activity = LocalActivity.current
    var isMenuOpen by remember { mutableStateOf(false) }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(TextReader.MAX_PAGES)) { if (it.isNotEmpty()) app.readImages(it) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(app::readPdf) }
    val scanner = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages.orEmpty().map { it.imageUri }
        if (pages.isNotEmpty()) app.readImages(pages)
    }
    fun pickPhotos() = photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    fun scan() {
        val options = GmsDocumentScannerOptions.Builder().setPageLimit(TextReader.MAX_PAGES)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG).setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL).build()
        GmsDocumentScanning.getClient(options).getStartScanIntent(activity ?: return)
            .addOnSuccessListener { scanner.launch(IntentSenderRequest.Builder(it).build()) }
            // Sin servicios de Google no hay escáner, pero sí galería.
            .addOnFailureListener { pickPhotos() }
    }

    Column(modifier, Arrangement.spacedBy(10.dp)) {
        PrimaryButton("Hacer foto a una ficha", ::scan, icon = R.drawable.ic_photo_camera)
        Box {
            SecondaryButton("Otras formas de empezar", { isMenuOpen = true })
            DropdownMenu(isMenuOpen, { isMenuOpen = false }) {
                @Composable
                fun item(text: String, action: () -> Unit) = DropdownMenuItem({ Text(text) }, {
                    isMenuOpen = false
                    action()
                })
                item("Foto de la galería", ::pickPhotos)
                item("PDF") { files.launch(arrayOf("application/pdf")) }
                item("Escribir o pegar texto") { app.start("") }
                item("Probar con un ejemplo") { app.start(Sample.text) }
            }
        }
    }
}

@Composable
private fun Recent(app: AppModel, modifier: Modifier) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    SectionTitle("Tus fichas")
    app.saved.take(20).forEach { SavedRow(it, { app.open(it) }, { app.delete(it) }) }
}

@Composable
private fun SavedRow(sheet: Worksheet, open: () -> Unit, delete: () -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
            .combinedClickable(onLongClickLabel = "Borrar", onLongClick = { isMenuOpen = true }, onClick = open).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(sheet.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(sheet.createdAt)), fontSize = 14.sp, color = Soft)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null)
        DropdownMenu(isMenuOpen, { isMenuOpen = false }) {
            DropdownMenuItem({ Text("Borrar") }, {
                isMenuOpen = false
                delete()
            })
        }
    }
}

@Composable
private fun SheetsDrawing(modifier: Modifier) = Canvas(modifier) {
    fun DrawScope.bar(x: Float, y: Float, width: Float, height: Float, color: Color) =
        drawRoundRect(color, Offset(x.dp.toPx(), y.dp.toPx()), Size(width.dp.toPx(), height.dp.toPx()), CornerRadius(height.dp.toPx() / 2))

    fun sheet(centerX: Float, width: Float, height: Float, degrees: Float, fill: Color, content: DrawScope.(Float, Float) -> Unit) {
        val left = size.width.toDp().value / 2 + centerX - width / 2
        val top = (size.height.toDp().value - height) / 2
        val corner = CornerRadius(6.dp.toPx())
        rotate(degrees, Offset((left + width / 2).dp.toPx(), size.height / 2)) {
            drawRoundRect(fill, Offset(left.dp.toPx(), top.dp.toPx()), Size(width.dp.toPx(), height.dp.toPx()), corner)
            drawRoundRect(Ink, Offset(left.dp.toPx(), top.dp.toPx()), Size(width.dp.toPx(), height.dp.toPx()), corner, Stroke(2.dp.toPx()))
            bar(left + 15, top + 15, 74f, 9f, Ink)
            content(left + 15, top + 38)
        }
    }

    sheet(-72f, 126f, 164f, -8f, Paper) { x, y -> repeat(9) { bar(x, y + it * 11, 96f, 3f, Color(0xFF8B8880)) } }
    sheet(62f, 146f, 188f, 5f, Color.White) { x, y ->
        listOf(Teal, Coral, Lilac).forEachIndexed { row, color ->
            val top = y + row * 27
            drawRoundRect(color, Offset(x.dp.toPx(), top.dp.toPx()), Size(15.dp.toPx(), 15.dp.toPx()), CornerRadius(4.dp.toPx()))
            drawRoundRect(Ink, Offset(x.dp.toPx(), top.dp.toPx()), Size(15.dp.toPx(), 15.dp.toPx()), CornerRadius(4.dp.toPx()), Stroke(2.dp.toPx()))
            bar(x + 24, top + 5, 70f, 5f, Ink)
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(Ink, Offset(x.dp.toPx(), (y + 82).dp.toPx()), Size(116.dp.toPx(), 52.dp.toPx()), CornerRadius(6.dp.toPx()), Stroke(2.dp.toPx(), pathEffect = dash))
    }
}
