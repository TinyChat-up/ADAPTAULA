package es.adaptaula.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import es.adaptaula.nucleo.Block
import es.adaptaula.nucleo.Pictogram
import es.adaptaula.nucleo.PictogramLibrary

/** Elegir a mano los pictogramas de una parte de la ficha. */
@Composable
fun PictogramPicker(block: Block, save: (List<String>) -> Unit, close: () -> Unit) = Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
    var chosen by remember { mutableStateOf(block.pictograms) }
    var query by remember { mutableStateOf("") }
    val isFull = chosen.size >= PictogramLibrary.PER_BLOCK

    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(close) { Text("Cancelar") }
            Text("Pictogramas", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            TextButton({
                save(chosen)
                close()
            }) { Text("Guardar") }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar: agua, leer, perro") }, singleLine = true, shape = RoundedCornerShape(14.dp))
        LazyVerticalGrid(GridCells.Adaptive(92.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            fun section(title: String, pictos: List<Pictogram>, empty: String) {
                line { SectionTitle(title, Modifier.padding(top = 14.dp)) }
                if (pictos.isEmpty()) line { Text(empty, fontSize = 15.sp, color = Soft) }
                items(pictos) { picto ->
                    val isOn = picto.name in chosen
                    Cell(picto, isOn, isOn || !isFull) { chosen = if (isOn) chosen - picto.name else chosen + picto.name }
                }
            }
            if (query.isBlank()) {
                section("En esta parte", chosen.mapNotNull(PictogramLibrary::named), "Todavía no hay ninguno.")
                val suggested = block.suggestedPictograms.filter { it !in chosen }.mapNotNull(PictogramLibrary::named)
                if (suggested.isNotEmpty()) section("Propuestos por el texto", suggested, "")
            }
            section(if (query.isBlank()) "Todos" else "Resultados", PictogramLibrary.search(query), "No hay ninguno con esa palabra.")
        }
        Text(
            if (isFull) "Has llegado a ${PictogramLibrary.PER_BLOCK}, el máximo por parte. Toca uno para quitarlo." else "Toca un pictograma para ponerlo o quitarlo.",
            Modifier.fillMaxWidth().padding(10.dp), fontSize = 14.sp, textAlign = TextAlign.Center,
        )
    }
}

private fun LazyGridScope.line(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun Cell(picto: Pictogram, isOn: Boolean, enabled: Boolean, toggle: () -> Unit) {
    val assets = LocalContext.current.assets
    val image = remember(picto.file) { assets.open("${picto.file}.png").use(BitmapFactory::decodeStream).asImageBitmap() }
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.clip(shape).background(if (isOn) PaleViolet else Color.White).border(if (isOn) 2.5.dp else 1.dp, if (isOn) Violet else Ink.copy(alpha = 0.15f), shape)
            .toggleable(isOn, enabled, Role.Checkbox) { toggle() }.heightIn(min = 104.dp).padding(6.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Image(image, null, Modifier.size(60.dp))
        Text(picto.name, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
    }
}
