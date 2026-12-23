package es.adaptaula.app

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import es.adaptaula.nucleo.AdaptationEngine
import es.adaptaula.nucleo.PictogramLibrary
import es.adaptaula.nucleo.PromptedTextModel
import es.adaptaula.nucleo.Sample
import es.adaptaula.nucleo.Support
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

/** La IA de verdad: la descarga (2,6 GB) y adapta una ficha con ella. Solo se ejecuta si se pide con `-e gemma si`. */
class GemmaTest {
    private fun log(text: String) = text.lines().forEach { Log.i("GEMMA", it) }

    @Test fun downloadsGemmaAndAdaptsASheet() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("gemma") == "si")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PictogramLibrary.load(context.assets.open("pictogramas.json").use { it.reader().readText() })

        val start = System.currentTimeMillis()
        val download = withContext(Dispatchers.Main) { ModelDownload(context, ModelFile.gemma, MainScope()).also { it.start() } }
        var shown = -1
        while (download.status == ModelStatus.Downloading || download.status == ModelStatus.Checking) {
            val percent = (download.progress * 10).toInt()
            if (percent != shown) log("Descarga ${percent * 10} %")
            shown = percent
            delay(1000)
        }
        assertEquals(ModelStatus.Ready, download.status)
        log("Descargada y comprobada en ${(System.currentTimeMillis() - start) / 1000} s")

        val engine = AdaptationEngine(PromptedTextModel(GemmaTextModel(context, download.file)))
        for ((supports, drop) in listOf(setOf(Support.ADHD) to 0, setOf(Support.EASY_READ) to 2)) {
            val began = System.currentTimeMillis()
            val sheet = engine.adapt(Sample.text, supports, course = 4, drop = drop, pictograms = true)
            log("--- $supports, $drop cursos menos, ${(System.currentTimeMillis() - began) / 1000} s")
            sheet.blocks.forEach { log("[${it.kind}${if (it.needsReview) ", SIN IA" else ""}] ${it.text}") }
            assertFalse("La IA no ha contestado", sheet.blocks.all { it.needsReview })
        }
    }
}
