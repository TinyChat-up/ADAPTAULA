package es.adaptaula.app

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import es.adaptaula.nucleo.Block
import es.adaptaula.nucleo.BlockKind
import es.adaptaula.nucleo.PictogramLibrary
import es.adaptaula.nucleo.SheetLayout
import es.adaptaula.nucleo.Worksheet
import java.io.File
import java.io.OutputStream

/** Franja de una página que ocupa un bloque, en puntos. */
data class Region(val page: Int, val block: String, val rect: RectF)

/** PDF en A4. No imprime el diagnóstico ni el nivel: el alumno no debe verse señalado por su ficha. */
class PdfExporter(private val assets: AssetManager, private val pageFile: (String) -> File) {
    /** Escribe el PDF y dice dónde ha quedado cada bloque. La pantalla enseña este mismo documento. */
    fun write(sheet: Worksheet, output: OutputStream): List<Region> {
        val document = PdfDocument()
        try {
            val writer = Writer(document, sheet.layout, sheet.hasPictograms)
            writer.newPage()
            writer.header(sheet.title)
            sheet.blocks.forEach(writer::draw)
            writer.close()
            if (sheet.attachOriginal) sheet.pages.forEach { writer.image(pageFile(it)) }
            document.writeTo(output)
            return writer.regions
        } finally {
            document.close()
        }
    }

    private inner class Writer(private val document: PdfDocument, private val layout: SheetLayout, private var showsCredit: Boolean) {
        val regions = mutableListOf<Region>()
        private var page: PdfDocument.Page? = null
        private lateinit var canvas: Canvas
        private var index = -1
        private var y = 0f
        private var step = 1
        private var block: String? = null

        private val width = WIDTH - MARGIN * 2
        private val bottom = HEIGHT - MARGIN
        private val spacing = layout.lineSpacing.toFloat()

        fun newPage() {
            page?.let(document::finishPage)
            index += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, index + 1).create()).also { canvas = it.canvas }
            y = MARGIN
            if (showsCredit) canvas.drawText(PictogramLibrary.CREDIT, MARGIN, HEIGHT - 24f, small(7f, Color.DKGRAY))
        }

        fun close() {
            page?.let(document::finishPage)
            page = null
            block = null
            showsCredit = false
        }

        fun header(title: String) {
            canvas.drawText("Nombre: ______________________________        Fecha: ______________", MARGIN, y + 11, small(11f))
            y += 30
            val text = lay(title, width, paint(bold = true, scale = 1.5f))
            place(text, MARGIN, y)
            y += text.height + 14
        }

        fun draw(block: Block) {
            this.block = block.id
            when (block.kind) {
                BlockKind.PLAN -> box("Qué voy a hacer", block, 0xFFF1ECFD.toInt())
                BlockKind.GLOSSARY -> box("Palabras clave", block, 0xFFE3F5F3.toInt())
                BlockKind.EXAMPLE -> box("Ejemplo", block, 0xFFFFF3C9.toInt())
                BlockKind.PAUSE -> {
                    rule()
                    pictograms(block.pictograms)
                    text(block.text, bold = true)
                    rule()
                }
                BlockKind.TEXT -> {
                    if (layout.numberedSteps) heading("Paso ${step++}. Lee")
                    pictograms(block.pictograms)
                    text(block.text)
                    y += 10
                }
                BlockKind.QUESTION -> question(block)
            }
        }

        private fun question(block: Block) {
            // Enunciado y espacio de respuesta van juntos en la misma página.
            val body = (listOf(block.text) + block.options + listOfNotNull(block.hint)).joinToString("\n")
            val needed = textHeight(body, bold = true) + block.answerLines * 28 + 40 + if (block.pictograms.isEmpty()) 0f else ROW
            if (y + needed > bottom && needed < bottom - MARGIN) newPage()
            heading(if (layout.numberedSteps) "Paso $step. Contesta" else "Actividad $step")
            step += 1
            pictograms(block.pictograms)
            text(block.text, bold = true)
            block.hint?.let { text("Pista: $it") }
            for (option in block.options) option(option)
            repeat(block.answerLines) {
                if (y + 28 > bottom) newPage()
                mark(y, y + 26)
                y += 26
                line(y)
            }
            y += 18
        }

        private fun option(option: String) {
            val size = layout.fontSize.toFloat()
            if (y + textHeight(option, inset = 14f) > bottom) newPage()
            canvas.drawRoundRect(RectF(MARGIN + 8, y + size * 0.2f, MARGIN + 8 + size * 0.85f, y + size * 1.05f), 2f, 2f, stroke(Color.BLACK, 1f))
            text(option, inset = 14f, start = size + 2)
        }

        private fun heading(title: String) {
            if (y + 60 > bottom) newPage()
            canvas.drawText(title, MARGIN, y + 12, small(12f, Color.DKGRAY, bold = true))
            if (layout.checkboxes) {
                canvas.drawText("Hecho", WIDTH - MARGIN - 56, y + 11, small(11f))
                canvas.drawRoundRect(RectF(WIDTH - MARGIN - 16, y, WIDTH - MARGIN - 2, y + 14), 3f, 3f, stroke(Color.BLACK, 1f))
            }
            mark(y, y + 16)
            y += 20
        }

        /** Una fila con el dibujo y su palabra debajo. */
        private fun pictograms(names: List<String>, inset: Float = 0f) {
            val found = names.take(PictogramLibrary.PER_BLOCK).mapNotNull(PictogramLibrary::named)
            if (found.isEmpty()) return
            if (y + ROW > bottom) newPage()
            val cell = (width - inset * 2) / PictogramLibrary.PER_BLOCK
            val label = small(11f).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, 500, false) }
            found.forEachIndexed { column, picto ->
                val x = MARGIN + inset + cell * column
                val image = assets.open("${picto.file}.png").use(BitmapFactory::decodeStream)
                fit(image, RectF(x + (cell - 52) / 2, y, x + (cell + 52) / 2, y + 52))
                val name = TextUtils.ellipsize(picto.name, label, cell - 2, TextUtils.TruncateAt.END).toString()
                canvas.drawText(name, x + cell / 2, y + 65, label)
            }
            mark(y, y + 70)
            y += ROW
        }

        private fun box(title: String, block: Block, fill: Int) {
            var size = 20 + textHeight(title, bold = true, inset = 14f) + textHeight(block.text, inset = 14f)
            if (block.pictograms.isNotEmpty()) size += ROW
            if (y + size > bottom && size < bottom - MARGIN) newPage()
            if (y + size <= bottom) {
                val frame = RectF(MARGIN, y, WIDTH - MARGIN, y + size)
                canvas.drawRoundRect(frame, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
                canvas.drawRoundRect(frame, 8f, 8f, stroke(0xFF737373.toInt(), 1f))
                mark(y, y + size)
            }
            y += 12
            val start = y
            text(title, bold = true, inset = 14f)
            pictograms(block.pictograms, inset = 14f)
            text(block.text, inset = 14f)
            y = maxOf(y, start + size - 12) + 16
        }

        private fun rule() {
            y += 4
            mark(y, y + 1)
            line(y)
            y += 12
        }

        /** Escribe línea a línea para que un texto largo pase de página sin cortarse. */
        private fun text(string: String, bold: Boolean = false, inset: Float = 0f, start: Float = 0f) {
            for (line in string.lines().filter { it.isNotEmpty() }) {
                val text = lay(line, width - inset * 2 - start, paint(bold))
                if (y + text.height > bottom) newPage()
                place(text, MARGIN + inset + start, y)
                mark(y, y + text.height)
                y += text.height + spacing
            }
        }

        /** Lo que va a ocupar `text`, con las mismas cuentas. */
        private fun textHeight(string: String, bold: Boolean = false, inset: Float = 0f): Float =
            string.lines().filter { it.isNotEmpty() }.sumOf { (lay(it, width - inset * 2, paint(bold)).height + spacing).toDouble() }.toFloat()

        private fun lay(string: String, width: Float, paint: TextPaint): StaticLayout =
            StaticLayout.Builder.obtain(string, 0, string.length, paint, width.toInt()).setLineSpacing(spacing, 1f).setIncludePad(false)
                .setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE).setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).build()

        private fun place(text: StaticLayout, x: Float, y: Float) {
            canvas.save()
            canvas.translate(x, y)
            text.draw(canvas)
            canvas.restore()
        }

        /** Apunta que el bloque actual ocupa esta franja de la página. */
        private fun mark(top: Float, bottom: Float) {
            val block = block ?: return
            val rect = RectF(MARGIN - 8, top - 4, WIDTH - MARGIN + 8, bottom + 4)
            val last = regions.lastOrNull()
            if (last?.block == block && last.page == index) last.rect.union(rect) else regions += Region(index, block, rect)
        }

        fun image(file: File) {
            val image = BitmapFactory.decodeFile(file.path) ?: return
            index += 1
            val page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, index + 1).create())
            canvas = page.canvas
            fit(image, RectF(24f, 24f, WIDTH - 24f, HEIGHT - 24f))
            document.finishPage(page)
        }

        private fun fit(image: Bitmap, area: RectF) {
            val scale = minOf(area.width() / image.width, area.height() / image.height)
            val left = area.centerX() - image.width * scale / 2
            val target = RectF(left, area.top, left + image.width * scale, area.top + image.height * scale)
            canvas.drawBitmap(image, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        private fun line(y: Float) = canvas.drawLine(MARGIN, y, WIDTH - MARGIN, y, stroke(Color.GRAY, 0.8f))

        private fun paint(bold: Boolean = false, scale: Float = 1f) = small(layout.fontSize.toFloat() * scale, bold = bold).apply {
            letterSpacing = (layout.tracking / layout.fontSize).toFloat()
        }

        private fun small(size: Float, color: Int = Color.BLACK, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = width
        }
    }

    companion object {
        const val WIDTH = 595
        const val HEIGHT = 842
        private const val MARGIN = 48f
        private const val ROW = 78f
    }
}
