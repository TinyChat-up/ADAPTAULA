package es.adaptaula.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.adaptaula.app.R
import es.adaptaula.nucleo.Support

val Ink = Color(0xFF080808)
val Soft = Color(0xFF3D3D42)
val Paper = Color(0xFFFBF7EE)
val Teal = Color(0xFF9CD3D0)
val Coral = Color(0xFFF59D8F)
val Lilac = Color(0xFFC5B4EA)
val Sky = Color(0xFFA9CDF2)
val Sun = Color(0xFFFFE07A)
val Violet = Color(0xFF6433E8)
val PaleViolet = Color(0xFFF1ECFD)
val Note = Color(0xFFFFEDB0)

val Support.color
    get() = when (this) {
        Support.DYSLEXIA -> Teal
        Support.ADHD -> Coral
        Support.AUTISM -> Lilac
        Support.EASY_READ -> Sun
        Support.LANGUAGE -> Sky
    }

@Composable
fun AdaptAulaTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Color.White, secondary = Violet, onSecondary = Color.White, secondaryContainer = PaleViolet, onSecondaryContainer = Ink,
        background = Color.White, onBackground = Ink, surface = Color.White, onSurface = Ink, onSurfaceVariant = Soft,
        surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFF4F4F2),
        outline = Soft,
    ),
    content = content,
)

fun Modifier.pastel() = background(Color.White).drawBehind {
    fun blob(color: Color, x: Float, y: Float) {
        val center = Offset(size.width * x, size.height * y)
        val radius = size.width * 0.95f
        drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, radius), radius, center)
    }
    blob(Color(0xFFC4EFEA), 0f, 0.14f)
    blob(Color(0xFFDDD3F7), 1f, 0.34f)
    blob(Color(0xFFFFE6DA), 0.4f, 0.78f)
}

/** Título con una parte marcada, como con un rotulador. */
@Composable
fun MarkedTitle(marked: String, color: Color, modifier: Modifier = Modifier, before: String = "", after: String = "") {
    val style = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, color = Ink)
    Row(modifier.semantics(mergeDescendants = true) { heading() }) {
        if (before.isNotEmpty()) Text(before, style = style)
        Text(marked, Modifier.drawBehind {
            drawRect(color, Offset(0f, size.height - 20.dp.toPx()), Size(size.width, 14.dp.toPx()))
        }.padding(horizontal = 4.dp), style = style)
        if (after.isNotEmpty()) Text(after, style = style)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null) = Button(
    onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, RoundedCornerShape(14.dp),
    ButtonDefaults.buttonColors(Ink, Color.White, Ink.copy(alpha = 0.35f), Color.White),
    contentPadding = PaddingValues(horizontal = 10.dp),
) {
    icon?.let { Icon(painterResource(it), null, Modifier.padding(end = 8.dp).size(22.dp)) }
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = OutlinedButton(
    onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
    colors = ButtonDefaults.outlinedButtonColors(Color.White, Ink), border = BorderStroke(1.5.dp, Ink), contentPadding = PaddingValues(horizontal = 6.dp),
) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }

@Composable
fun Chip(text: String, onClick: () -> Unit, @DrawableRes icon: Int? = null) = Surface(onClick, shape = CircleShape, color = PaleViolet, contentColor = Ink) {
    Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        icon?.let { Icon(painterResource(it), null, Modifier.size(18.dp)) }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun IconLine(@DrawableRes icon: Int, text: String, modifier: Modifier = Modifier, isBold: Boolean = false) = Row(modifier, Arrangement.spacedBy(10.dp)) {
    Icon(painterResource(icon), null, Modifier.size(20.dp))
    Text(text, fontSize = 15.sp, fontWeight = if (isBold) FontWeight.SemiBold else FontWeight.Normal)
}

@Composable
fun NoteBox(modifier: Modifier = Modifier, color: Color = Note, content: @Composable () -> Unit) =
    Box(modifier.fillMaxWidth().background(color, RoundedCornerShape(12.dp)).padding(14.dp)) { content() }

/** Barra de botones fija abajo. */
@Composable
fun BottomArea(content: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { content() }

val BackIcon = R.drawable.ic_arrow_back
