package es.adaptaula.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import es.adaptaula.app.AppModel
import es.adaptaula.app.PdfExporter
import es.adaptaula.app.R
import es.adaptaula.app.Region
import es.adaptaula.nucleo.Block
import es.adaptaula.nucleo.BlockCommand
import es.adaptaula.nucleo.Proposal
import es.adaptaula.nucleo.SheetCommand
import es.adaptaula.nucleo.Worksheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ResultScreen(app: AppModel) {
    val context = LocalContext.current
    var showsOriginal by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var editing by remember { mutableStateOf<Block?>(null) }
    var picking by remember { mutableStateOf<Block?>(null) }
    val sheet = app.proposal?.result ?: app.sheet ?: return

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar("Tu ficha", app::back) {
            if (!showsOriginal) {
                IconButton({ zoom = if (zoom > 1) 1f else 1.8f }) {
                    Icon(painterResource(if (zoom > 1) R.drawable.ic_zoom_out else R.drawable.ic_zoom_in), if (zoom > 1) "Ver la página entera" else "Ampliar")
                }
            }
            IconButton(app::undo, enabled = app.canUndo) { Icon(painterResource(R.drawable.ic_undo), "Deshacer") }
            IconButton({ runCatching { share(context, app) }.onFailure { app.message = "No se ha podido crear el PDF." } }, enabled = app.proposal == null && !app.isThinking) {
                Icon(painterResource(R.drawable.ic_share), "Compartir PDF")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Adaptada", "Original").forEachIndexed { index, title ->
                    SegmentedButton(
                        showsOriginal == (index == 1), { showsOriginal = index == 1 }, SegmentedButtonDefaults.itemShape(index, 2), icon = {},
                        colors = SegmentedButtonDefaults.colors(activeContainerColor = Ink, activeContentColor = Color.White, inactiveContainerColor = Color.White),
                    ) { Text(title) }
                }
            }
            if (showsOriginal) {
                Original(app, sheet)
            } else {
                if (sheet.hasUnreadBlocks) NoteBox { IconLine(R.drawable.ic_warning, "La IA no ha podido con las partes marcadas. Están como en el original.") }
                SheetPreview(app, sheet, zoom)
                Text("Así saldrá impresa. Toca una parte para cambiarla.", Modifier.fillMaxWidth(), fontSize = 14.sp, color = Soft, textAlign = TextAlign.Center)
                Details(app, sheet)
            }
        }
        if (!showsOriginal) AssistantBar(app, { editing = it }, { picking = it })
    }
    editing?.let { BlockEditor(it, { text -> app.edit(it.id, text) }) { editing = null } }
    picking?.let { PictogramPicker(it, { names -> app.setPictograms(names, it.id) }) { picking = null } }
}

private fun share(context: Context, app: AppModel) {
    val sheet = app.sheet ?: return
    val name = sheet.title.replace(Regex("[/\\\\:?%*|\"<>\\n]"), " ").trim().take(60).ifEmpty { "Ficha" }
    val file = File(context.cacheDir, "pdf/${sheet.id}/$name.pdf").apply { parentFile?.mkdirs() }
    file.outputStream().use { app.pdf.write(sheet, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.pdf", file)
    val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(name, uri)
    context.startActivity(Intent.createChooser(send, "Compartir PDF"))
}

private class Rendered(val sheet: Worksheet, val pages: List<Bitmap>, val regions: List<Region>)

/** Las páginas reales del PDF. Encima de cada bloque hay un botón invisible para poder tocarlo. */
@Composable
private fun SheetPreview(app: AppModel, sheet: Worksheet, zoom: Float) {
    val context = LocalContext.current
    var rendered by remember { mutableStateOf<Rendered?>(null) }
    LaunchedEffect(sheet) { rendered = withContext(Dispatchers.IO) { render(context, app.pdf, sheet) } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth * zoom
        val scale = width / PdfExporter.WIDTH
        val result = rendered
        if (result == null) {
            Box(Modifier.fillMaxWidth().height(420.dp), Alignment.Center) { CircularProgressIndicator(color = Ink) }
            return@BoxWithConstraints
        }
        // Mientras se dibuja el cambio se ve la hoja anterior, atenuada y sin marcar nada.
        val isCurrent = result.sheet == sheet
        Column(Modifier.horizontalScroll(rememberScrollState(), enabled = zoom > 1), Arrangement.spacedBy(14.dp)) {
            result.pages.forEachIndexed { index, page ->
                Box(Modifier.shadow(6.dp, RoundedCornerShape(3.dp)).background(Color.White).size(width, scale * PdfExporter.HEIGHT)) {
                    Image(page.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, alpha = if (isCurrent) 1f else 0.4f)
                    result.regions.filter { it.page == index }.forEach { region ->
                        val block = sheet.blocks.firstOrNull { it.id == region.block } ?: return@forEach
                        val isSelected = app.selected == block.id
                        val shape = RoundedCornerShape(6.dp)
                        Box(
                            Modifier.offset(scale * region.rect.left, scale * region.rect.top).size(scale * region.rect.width(), scale * region.rect.height())
                                .background(if (isCurrent) tint(block, app.proposal) else Color.Transparent, shape)
                                .border(if (isSelected) 2.5.dp else 0.dp, if (isSelected) Violet else Color.Transparent, shape)
                                .clickable(enabled = app.proposal == null && !app.isThinking, onClickLabel = "Cambiar esta parte") { app.selected = if (isSelected) null else block.id }
                                .semantics {
                                    contentDescription = label(block)
                                    selected = isSelected
                                }
                                .testTag("block-${block.kind.name.lowercase()}"),
                        )
                    }
                    if (result.pages.size > 1) Text("${index + 1} de ${result.pages.size}", Modifier.align(Alignment.BottomEnd).padding(8.dp), fontSize = 12.sp, color = Soft)
                }
            }
        }
        if (!isCurrent) CircularProgressIndicator(Modifier.align(Alignment.TopCenter).padding(top = 180.dp).testTag("drawing"), color = Ink)
    }
}

// Transparentes, para que se lea el texto que hay debajo.
private fun tint(block: Block, proposal: Proposal?) = when {
    proposal != null && block.id in proposal.changed -> Violet.copy(alpha = 0.16f)
    block.needsReview -> Color(0x59FFCC00)
    else -> Color.Transparent
}

private fun label(block: Block) = (listOf(block.text) + block.options + listOfNotNull(
    block.hint?.let { "Pista: $it" },
    block.pictograms.takeIf { it.isNotEmpty() }?.joinToString(prefix = "Pictogramas: "),
)).joinToString("\n")

private fun render(context: Context, exporter: PdfExporter, sheet: Worksheet): Rendered {
    val file = File.createTempFile("vista", ".pdf", context.cacheDir)
    try {
        val regions = file.outputStream().use { exporter.write(sheet, it) }
        val pages = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
            (0 until pdf.pageCount).map { index ->
                pdf.openPage(index).use { page ->
                    Bitmap.createBitmap(page.width * 5 / 2, page.height * 5 / 2, Bitmap.Config.ARGB_8888).also {
                        it.eraseColor(android.graphics.Color.WHITE)
                        page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
        return Rendered(sheet, pages, regions)
    } finally {
        file.delete()
    }
}

@Composable
private fun Original(app: AppModel, sheet: Worksheet) {
    if (sheet.pages.isEmpty()) {
        Text(sheet.original, Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(10.dp)).border(2.dp, Ink, RoundedCornerShape(10.dp)).padding(16.dp))
    }
    sheet.pages.forEachIndexed { index, name ->
        val image = remember(name) { BitmapFactory.decodeFile(app.store.page(name).path)?.asImageBitmap() } ?: return@forEachIndexed
        Image(image, "Página original ${index + 1}", Modifier.fillMaxWidth().border(2.dp, Ink, RoundedCornerShape(4.dp)), contentScale = ContentScale.FillWidth)
    }
}

@Composable
private fun Details(app: AppModel, sheet: Worksheet) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SectionTitle("Qué ha cambiado")
    sheet.notes.forEach { IconLine(R.drawable.ic_warning, it, isBold = true) }
    sheet.changes.forEach { IconLine(R.drawable.ic_check, it) }
    if (sheet.pages.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Añadir la ficha original al final", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Útil si tiene dibujos, mapas o tablas. Comprueba que no lleve nombres.", fontSize = 14.sp)
            }
            Switch(sheet.attachOriginal, app::setAttachOriginal, colors = SwitchDefaults.colors(checkedTrackColor = Violet))
        }
    }
    Text("Revísala antes de repartirla: la IA puede equivocarse.", fontSize = 14.sp, color = Soft)
}

/** Escribir a la IA o elegir un cambio ya propuesto. Nada se aplica hasta aceptarlo. */
@Composable
private fun AssistantBar(app: AppModel, edit: (Block) -> Unit, pick: (Block) -> Unit) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Column(Modifier.fillMaxWidth().shadow(14.dp, shape).background(Color.White, shape).padding(vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
        val proposal = app.proposal
        when {
            app.isThinking -> Row(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Ink)
                Text("Preparando el cambio", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Chip("Parar", app::cancelWork)
            }
            proposal != null -> Review(app, proposal)
            else -> Compose(app, edit, pick)
        }
    }
}

@Composable
private fun Review(app: AppModel, proposal: Proposal) {
    Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(4.dp)) {
        Text(proposal.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
        Text(if (proposal.changed.isEmpty()) "Así quedaría la ficha." else "Lo cambiado está en morado.", fontSize = 15.sp, color = Soft)
        proposal.warnings.forEach { IconLine(R.drawable.ic_warning, it, isBold = true) }
    }
    Row(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        SecondaryButton("Descartar", app::discard, Modifier.weight(1f))
        SecondaryButton("Otra vez", app::again, Modifier.weight(1f))
        PrimaryButton("Aceptar", app::accept, Modifier.weight(1f))
    }
}

@Composable
private fun Compose(app: AppModel, edit: (Block) -> Unit, pick: (Block) -> Unit) {
    val sheet = app.sheet ?: return
    val block = sheet.blocks.firstOrNull { it.id == app.selected }
    // Sin nada elegido la barra ocupa lo mínimo, para que se vea la hoja.
    if (block != null) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Cambiar esta parte", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            TextButton({ app.selected = null }) { Text("Toda la ficha") }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
        if (block != null) {
            BlockCommand.available(block).filter { app.hasAI || !it.needsAI }.forEach { Chip(it.title, { app.ask(it, block.id) }) }
            Chip("Pictogramas", { pick(block) }, R.drawable.ic_image)
            Chip("Escribir a mano", { edit(block) }, R.drawable.ic_edit)
            Chip("Quitar", { app.remove(block.id) }, R.drawable.ic_delete)
        } else {
            SheetCommand.available(sheet, app.hasAI).forEach { Chip(it.title, { app.ask(it) }) }
        }
    }
    if (app.hasAI) Instruction(app)
}

@Composable
private fun Instruction(app: AppModel) {
    val focus = LocalFocusManager.current
    var instruction by remember { mutableStateOf("") }
    fun send() {
        if (instruction.isBlank()) return
        focus.clearFocus()
        app.ask(instruction)
        instruction = ""
    }
    Row(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
        TextField(
            instruction, { instruction = it }, Modifier.weight(1f).testTag("instruction"), placeholder = { Text("Pide un cambio con tus palabras") }, maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }), shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, focusedContainerColor = Color(0xFFF4F4F2), unfocusedContainerColor = Color(0xFFF4F4F2)),
        )
        IconButton(
            ::send, Modifier.padding(bottom = 4.dp).size(48.dp), enabled = instruction.isNotBlank(), shape = CircleShape,
            colors = IconButtonDefaults.iconButtonColors(Ink, Color.White, Ink.copy(alpha = 0.35f), Color.White),
        ) { Icon(painterResource(R.drawable.ic_arrow_upward), "Enviar") }
    }
}

@Composable
private fun BlockEditor(block: Block, save: (String) -> Unit, close: () -> Unit) {
    var text by remember { mutableStateOf(block.text) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Escribir a mano") },
        text = { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth()) },
        dismissButton = { TextButton(close) { Text("Cancelar") } },
        confirmButton = {
            TextButton({
                save(text.trim())
                close()
            }, enabled = text.isNotBlank()) { Text("Guardar") }
        },
    )
}
