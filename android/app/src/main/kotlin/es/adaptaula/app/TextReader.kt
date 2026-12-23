package es.adaptaula.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** Lee el texto de fotos y PDF en el propio móvil. */
class TextReader(private val context: Context) {
    class Result(val text: String, val pages: List<ByteArray>)

    class Failure(message: String) : Exception(message)

    suspend fun readImages(uris: List<Uri>): Result = read {
        uris.take(MAX_PAGES).map { uri ->
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = SIDE.toFloat() / maxOf(info.size.width, info.size.height)
                if (scale < 1) decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
        }
    }

    suspend fun readPdf(uri: Uri): Result = read {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: throw Failure(UNREADABLE)
        // Se lee la imagen y no el texto interno: en muchos PDF el orden interno no es el de lectura.
        PdfRenderer(descriptor).use { pdf ->
            (0 until minOf(pdf.pageCount, MAX_PAGES)).map { index ->
                pdf.openPage(index).use { page ->
                    val scale = SIDE.toFloat() / maxOf(page.width, page.height)
                    Bitmap.createBitmap((page.width * scale).toInt(), (page.height * scale).toInt(), Bitmap.Config.ARGB_8888).also {
                        it.eraseColor(Color.WHITE)
                        page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
    }

    suspend fun read(open: () -> List<Bitmap>): Result = withContext(Dispatchers.IO) {
        val images = try {
            open()
        } catch (error: Exception) {
            throw error as? Failure ?: Failure(UNREADABLE)
        }
        if (images.isEmpty()) throw Failure(UNREADABLE)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = recognizer.use {
            images.map { image ->
                val lines = recognizer.process(InputImage.fromBitmap(image, 0)).await().textBlocks.flatMap { it.lines }
                layOut(lines.mapNotNull { line -> line.boundingBox?.let { line.text to it } }, image.height)
            }.joinToString("\n\n")
        }
        if (text.isBlank()) throw Failure("No se ha encontrado texto. Prueba con más luz y la ficha recta.")
        Result(text, images.map { ByteArrayOutputStream().apply { it.compress(Bitmap.CompressFormat.JPEG, 80, this) }.toByteArray() })
    }

    companion object {
        const val MAX_PAGES = 6
        private const val SIDE = 2000
        private const val UNREADABLE = "No se puede abrir este archivo."

        /** Un hueco vertical grande entre dos líneas separa párrafos. Un salto grande hacia arriba es otra columna. */
        fun layOut(lines: List<Pair<String, Rect>>, height: Int): String = buildString {
            var previous: Rect? = null
            for ((line, box) in lines) {
                previous?.let {
                    val gap = box.top - it.bottom
                    append(if (gap > minOf(it.height(), box.height()) * 0.9 || gap < -0.3 * height) "\n\n" else "\n")
                }
                append(line)
                previous = box
            }
        }
    }
}
