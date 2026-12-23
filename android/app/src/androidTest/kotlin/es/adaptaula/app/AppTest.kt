package es.adaptaula.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import es.adaptaula.nucleo.AdaptationEngine
import es.adaptaula.nucleo.PictogramLibrary
import es.adaptaula.nucleo.Sample
import es.adaptaula.nucleo.ScriptedTextModel
import es.adaptaula.nucleo.SheetParser
import es.adaptaula.nucleo.Support
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

@OptIn(ExperimentalTestApi::class)
class FlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitUntilDoesNotExist(hasTestTag("drawing"), 20_000)
        rule.waitForIdle()
        Thread.sleep(700)
        val image = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(context.getExternalFilesDir("capturas"), "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun adaptChangeAndUndo() {
        rule.runOnUiThread { rule.activity.app.offersDownload = true }
        // El emulador puede no tener memoria para la IA; la explicación se ve igual.
        shot("0-descarga")
        rule.runOnUiThread { rule.activity.app.offersDownload = false }
        rule.waitForIdle()
        shot("1-inicio-sin-ia")
        rule.runOnUiThread { rule.activity.app.scripted = ScriptedTextModel() }

        rule.onNodeWithText("Otras formas de empezar").performClick()
        rule.onNodeWithText("Probar con un ejemplo").performClick()
        shot("2-revisar")
        rule.onNodeWithText("Está bien, seguir").performClick()

        rule.onNodeWithContentDescription("5.º de Primaria").performClick()
        rule.onNodeWithText("Adaptar ficha").assertIsNotEnabled()
        rule.onNodeWithText("TDAH").performScrollTo().performClick()
        rule.onNodeWithText("TEA").performScrollTo().performClick()
        rule.onNodeWithTag("pictograms").performScrollTo().assertIsOn()
        shot("3-elegir")
        rule.onNodeWithText("Adaptar ficha").assertIsEnabled().performClick()

        rule.waitUntilAtLeastOneExists(hasTestTag("block-question"), 20_000)
        shot("4-ficha")
        rule.onAllNodesWithTag("block-text").onFirst().performScrollTo().performClick()
        rule.onNodeWithText("Pictogramas").performScrollTo().performClick()
        shot("4c-pictogramas")
        rule.onNodeWithText("Cancelar").performClick()
        rule.onAllNodesWithTag("block-question").onFirst().performScrollTo().performClick()
        rule.onNodeWithText("De elegir").performScrollTo().performClick()
        rule.waitUntilExactlyOneExists(hasText("Aceptar"), 10_000)
        shot("5-propuesta")
        rule.onNodeWithText("Aceptar").performClick()
        rule.onNodeWithContentDescription("Deshacer").assertIsEnabled().performClick()
        rule.onNodeWithContentDescription("Deshacer").assertIsNotEnabled()

        rule.onNodeWithTag("instruction").performTextInput("letra grande")
        rule.onNodeWithContentDescription("Enviar").performClick()
        rule.waitUntilExactlyOneExists(hasText("Aceptar"), 10_000)
        rule.onNodeWithText("Aceptar").performClick()
        rule.waitForIdle()
        assertEquals(15.0, rule.activity.app.sheet!!.layout.fontSize, 0.0)
        assertEquals(rule.activity.app.sheet, rule.activity.app.store.load().first())
        shot("6-final")
    }
}

class OutputTest {
    private val exporter = PdfExporter(context.assets) { File(it) }

    @Before fun setUp() = PictogramLibrary.load(context.assets.open("pictogramas.json").use { it.reader().readText() })

    private fun sheet(vararg supports: Support, text: String = Sample.text, pictograms: Boolean = true) =
        runBlocking { AdaptationEngine(ScriptedTextModel()).adapt(text, supports.toSet(), 4, 0, pictograms) }

    @Test fun everyBlockCanBeTouchedOnThePage() {
        val sheet = sheet(*Support.entries.toTypedArray())
        val file = File(context.cacheDir, "prueba.pdf")
        val regions = file.outputStream().use { exporter.write(sheet, it) }
        val pages = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { it.pageCount }
        assertEquals(sheet.blocks.map { it.id }.toSet(), regions.map { it.block }.toSet())
        for (region in regions) {
            assertTrue(region.page < pages)
            assertTrue("${region.rect}", region.rect.top >= 0 && region.rect.bottom <= PdfExporter.HEIGHT)
        }
        for ((a, b) in regions.zipWithNext()) if (a.page == b.page) assertTrue(a.rect.bottom <= b.rect.top + 8)
    }

    @Test fun longSheetUsesSeveralPages() {
        val body = (1..60).joinToString(" ") { "Esta es la frase número $it de una lectura larga para comprobar las páginas." }
        val regions = File(context.cacheDir, "larga.pdf").outputStream().use { exporter.write(sheet(Support.DYSLEXIA, text = "Lectura\n\n$body\n\n1. Resume.", pictograms = false), it) }
        assertTrue(regions.maxOf { it.page } >= 2)
    }

    @Test fun readsARenderedSheet() = runBlocking {
        val image = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 44f }
        Canvas(image).apply {
            drawColor(Color.WHITE)
            drawText("El agua", 60f, 100f, paint)
            drawText("El agua se evapora con el calor.", 60f, 260f, paint)
            drawText("1. Explica qué es la evaporación.", 60f, 440f, paint)
        }
        val result = TextReader(context).read { listOf(image) }
        assertEquals(listOf("Explica qué es la evaporación."), SheetParser.parse(result.text).questions.map { it.text })
        assertEquals(1, result.pages.size)
    }

    @Test fun rejectsAChangedModel() {
        val file = File(context.cacheDir, "modelo").apply { writeText("modelo de prueba") }
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        assertTrue(ModelDownload.matches(file, ModelFile("", file.length(), hash)))
        assertFalse(ModelDownload.matches(file, ModelFile("", file.length(), "0".repeat(64))))
        assertFalse(ModelDownload.matches(file, ModelFile("", 3, hash)))
    }
}
