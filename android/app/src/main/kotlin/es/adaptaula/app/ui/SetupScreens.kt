package es.adaptaula.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.adaptaula.app.AppModel
import es.adaptaula.app.R
import es.adaptaula.nucleo.Course
import es.adaptaula.nucleo.SheetParser
import es.adaptaula.nucleo.Support

@Composable
fun TopBar(title: String, back: () -> Unit, actions: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    IconButton(back) { Icon(painterResource(BackIcon), "Volver") }
    Text(title, Modifier.weight(1f).padding(start = 4.dp), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    actions()
}

@Composable
fun ReviewScreen(app: AppModel) = Column(Modifier.fillMaxSize().safeDrawingPadding()) {
    TopBar("Paso 1 de 2", app::back)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
        MarkedTitle("bien", Sun, before = "¿Se ha leído ", after = "?")
        Text("Toca el texto para corregirlo. Pon un número delante de cada actividad.", color = Soft)
        val names = remember(app.text) { SheetParser.personNames(app.text) }
        if (names.isNotEmpty()) NoteBox { IconLine(R.drawable.ic_warning, "Aparecen nombres: ${names.take(4).joinToString()}. Si alguno es de un alumno, bórralo.") }
        OutlinedTextField(
            app.text, { app.text = it }, Modifier.fillMaxWidth().heightIn(min = 260.dp).testTag("sheetText"),
            placeholder = { Text("Escribe o pega aquí la ficha") }, shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, focusedBorderColor = Ink, unfocusedBorderColor = Ink),
        )
    }
    BottomArea { PrimaryButton("Está bien, seguir", app::next, enabled = app.text.isNotBlank()) }
}

@Composable
fun OptionsScreen(app: AppModel) = Column(Modifier.fillMaxSize().safeDrawingPadding()) {
    TopBar("Paso 2 de 2", app::back)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(10.dp)) {
        SectionTitle("¿De qué curso es la ficha?")
        Courses(app, "Primaria", 0..5)
        Courses(app, "ESO", 6..9)
        if (!app.hasAI) ModelNote(app.download, Modifier.padding(top = 8.dp)) else if (app.course > 0) Level(app)
        SectionTitle("¿Qué necesita?", Modifier.padding(top = 12.dp))
        Text("Elige uno o varios. No sale impreso en la ficha.", fontSize = 15.sp, color = Soft)
        // El último hueco de la rejilla es el de los pictogramas.
        (Support.entries + null).chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                pair.forEach { support ->
                    val modifier = Modifier.weight(1f).fillMaxHeight()
                    if (support == null) PictogramsCard(app, modifier) else SupportCard(app, support, modifier)
                }
            }
        }
    }
    BottomArea { PrimaryButton("Adaptar ficha", app::adapt, enabled = app.supports.isNotEmpty() || app.drop > 0 || app.pictograms) }
}

@Composable
private fun Courses(app: AppModel, stage: String, range: IntRange) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(stage, Modifier.width(66.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    range.forEach { index ->
        val isOn = app.course == index
        Box(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (isOn) Ink else Color.White)
                .selectable(isOn, role = Role.RadioButton) { app.chooseCourse(index) }.semantics { contentDescription = Course.all[index] },
            Alignment.Center,
        ) { Text("${index - range.first + 1}.º", color = if (isOn) Color.White else Ink, fontWeight = FontWeight.Bold) }
    }
    // Para que los botones de ESO midan lo mismo que los de Primaria.
    repeat(6 - range.count()) { Box(Modifier.weight(1f)) }
}

@Composable
private fun Level(app: AppModel) {
    SectionTitle("¿A qué nivel la quieres?", Modifier.padding(top = 12.dp))
    val drops = (0..3).filter { it <= app.course }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        drops.forEach { drop ->
            SegmentedButton(
                app.drop == drop, { app.drop = drop }, SegmentedButtonDefaults.itemShape(drop, drops.size), icon = {},
                modifier = Modifier.semantics { if (drop > 0) contentDescription = "$drop cursos menos" },
                colors = SegmentedButtonDefaults.colors(activeContainerColor = Ink, activeContentColor = Color.White, inactiveContainerColor = Color.White),
            ) { Text(if (drop == 0) "El mismo" else "−$drop", maxLines = 1) }
        }
    }
    if (app.drop > 0) Text("Contenidos de ${Course.all[Course.lowered(app.course, app.drop)]}. Hazlo solo si lo marca su ACI.", fontSize = 15.sp, color = Soft)
}

@Composable
private fun SupportCard(app: AppModel, support: Support, modifier: Modifier) {
    val isOn = support in app.supports
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.heightIn(min = 92.dp).clip(shape).background(support.color).border(if (isOn) 2.5.dp else 0.dp, if (isOn) Ink else Color.Transparent, shape)
            .toggleable(isOn, role = Role.Checkbox) { app.toggle(support) }.padding(12.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        Row {
            Text(support.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            if (isOn) Icon(painterResource(R.drawable.ic_check_circle), null, Modifier.size(22.dp)) else Box(Modifier.size(22.dp).border(1.5.dp, Ink, RoundedCornerShape(11.dp)))
        }
        Text(support.detail, fontSize = 13.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun PictogramsCard(app: AppModel, modifier: Modifier) = Column(
    modifier.heightIn(min = 92.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
        .toggleable(app.pictograms, role = Role.Switch) { app.pictograms = it }.padding(12.dp).testTag("pictograms"),
    Arrangement.SpaceBetween,
) {
    Text("Pictogramas", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (app.pictograms) "Sí" else "No", Modifier.weight(1f), fontSize = 13.sp)
        Switch(app.pictograms, null, colors = SwitchDefaults.colors(checkedTrackColor = Violet))
    }
}

@Composable
fun WorkingScreen(app: AppModel) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(30.dp), Arrangement.spacedBy(22.dp), Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f))
        MarkedTitle("la ficha", Teal, before = "Adaptando ")
        LinearProgressIndicator({ app.progress.toFloat() }, Modifier.fillMaxWidth().height(8.dp), color = Ink, trackColor = Ink.copy(alpha = 0.12f))
        Text("Se hace dentro de tu móvil. La primera ficha tarda un poco más. No salgas de la app mientras tanto.", color = Soft, textAlign = TextAlign.Center)
        Box(Modifier.weight(1f))
        SecondaryButton("Cancelar", app::back)
    }
}
