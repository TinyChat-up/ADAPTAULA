package es.adaptaula.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.adaptaula.app.AppModel
import es.adaptaula.app.Screen

@Composable
fun AdaptAulaApp(app: AppModel) = AdaptAulaTheme {
    BackHandler(app.screen != Screen.HOME) { app.back() }
    Box(Modifier.fillMaxSize().pastel()) {
        when (app.screen) {
            Screen.HOME -> HomeScreen(app)
            Screen.REVIEW -> ReviewScreen(app)
            Screen.OPTIONS -> OptionsScreen(app)
            Screen.WORKING -> WorkingScreen(app)
            Screen.RESULT -> ResultScreen(app)
        }
        if (app.isReading) {
            Column(
                Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.88f)).clickable(enabled = false) {},
                Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = Ink)
                Text("Leyendo la ficha", fontWeight = FontWeight.SemiBold)
            }
        }
    }
    if (app.offersDownload) ModelDownloadSheet(app.download) { app.offersDownload = false }
    app.message?.let { message ->
        AlertDialog(
            onDismissRequest = { app.message = null },
            confirmButton = { TextButton({ app.message = null }) { Text("Vale") } },
            text = { Text(message) },
        )
    }
}
