package es.adaptaula.app

import android.content.ComponentCallbacks2
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import es.adaptaula.app.ui.AdaptAulaApp

class MainActivity : ComponentActivity() {
    val app: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bar = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bar, bar)
        setContent { AdaptAulaApp(app) }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Android cierra antes las apps que ocupan mucho en segundo plano.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) app.unloadModel()
    }
}
