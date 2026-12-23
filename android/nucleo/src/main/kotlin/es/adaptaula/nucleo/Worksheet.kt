package es.adaptaula.nucleo

import kotlinx.serialization.Serializable
import java.util.UUID

/** Apoyos genéricos. Son un punto de partida: el docente puede combinarlos y nunca se imprimen en la ficha. */
@Serializable
enum class Support(val title: String, val detail: String, /** Regla que recibe el modelo. Describe la necesidad, no el diagnóstico. */ val rule: String) {
    DYSLEXIA("Dislexia", "Letra amplia, una idea por línea", "Usa palabras frecuentes y una sola idea por frase."),
    ADHD("TDAH", "Pasos cortos con casilla de hecho", "Usa frases cortas y directas. Quita los datos que no hacen falta para la tarea."),
    AUTISM("TEA", "Orden claro y lenguaje literal", "Usa lenguaje literal. No uses ironía, metáforas ni dobles sentidos."),
    EASY_READ("Discapacidad intelectual", "Lectura fácil con un ejemplo", "Escribe en lectura fácil: sujeto, verbo y complemento, y palabras muy conocidas."),
    LANGUAGE("TEL", "Frases sencillas y palabras explicadas", "Usa frases cortas en este orden: sujeto, verbo y complemento. Repite el nombre en lugar de usar pronombres. Evita la voz pasiva y las negaciones.");

    /** Apoyos en los que los pictogramas vienen puestos. El docente los puede quitar. */
    val startsWithPictograms get() = this == AUTISM || this == EASY_READ
}

object Course {
    val all = (1..6).map { "$it.º de Primaria" } + (1..4).map { "$it.º de ESO" }

    fun lowered(index: Int, drop: Int) = maxOf(0, index - drop)

    /** En Secundaria la letra y el tono no pueden ser infantiles, aunque baje el nivel. */
    fun isSecondary(index: Int) = index >= 6
}

@Serializable
enum class BlockKind { PLAN, GLOSSARY, EXAMPLE, TEXT, QUESTION, PAUSE }

@Serializable
data class Block(
    val kind: BlockKind,
    val text: String,
    val options: List<String> = emptyList(),
    val hint: String? = null,
    /** Texto de la ficha original del que sale este bloque. */
    val source: String? = null,
    val answerLines: Int = 0,
    /** La IA no pudo con este bloque y se ha dejado con el texto original. */
    val needsReview: Boolean = false,
    /** Nombres en `PictogramLibrary`. */
    val pictograms: List<String> = emptyList(),
    val id: String = UUID.randomUUID().toString(),
) {
    /** Qué hay que hacer en esta actividad. Si el enunciado no lo dice, se sabe por el tipo de respuesta. */
    val actions: List<String>
        get() {
            if (kind != BlockKind.QUESTION) return emptyList()
            val named = PictogramLibrary.matches(text).filter { it in PictogramLibrary.actions }
            return when {
                named.isNotEmpty() -> named
                options.isNotEmpty() -> listOf("marcar")
                "__" in text -> listOf("completar")
                answerLines > 0 -> listOf("escribir")
                else -> emptyList()
            }
        }

    val suggestedPictograms: List<String>
        get() = (actions + PictogramLibrary.matches(text).filter { it !in actions }).take(PictogramLibrary.PER_BLOCK)

    /** Hace un cambio y ajusta los pictogramas que ya tuviera, también los de instrucciones. */
    fun updated(change: (Block) -> Block): Block {
        val after = change(this).copy(pictograms = pictograms)
        if (pictograms.isEmpty()) return after
        val names = PictogramLibrary.updated(pictograms, text, after.text)
        val old = actions
        val new = after.actions
        if (old == new) return after.copy(pictograms = names)
        return after.copy(pictograms = (new + names.filter { it !in old && it !in new }).take(PictogramLibrary.PER_BLOCK))
    }

    fun withText(new: String) = updated { it.copy(text = new) }
}

@Serializable
data class SheetLayout(
    val fontSize: Double = 13.0,
    val tracking: Double = 0.0,
    val lineSpacing: Double = 4.0,
    val numberedSteps: Boolean = false,
    val checkboxes: Boolean = false,
) {
    companion object {
        fun make(supports: Set<Support>): SheetLayout {
            var layout = SheetLayout()
            if (Support.DYSLEXIA in supports) layout = layout.copy(fontSize = 15.0, tracking = 0.6, lineSpacing = 9.0)
            if (Support.EASY_READ in supports || Support.LANGUAGE in supports) {
                layout = layout.copy(fontSize = maxOf(layout.fontSize, 15.0), lineSpacing = maxOf(layout.lineSpacing, 7.0))
            }
            if (Support.ADHD in supports) layout = layout.copy(numberedSteps = true, checkboxes = true)
            return layout
        }
    }
}

@Serializable
data class Worksheet(
    val title: String,
    val course: Int,
    val drop: Int,
    val supports: Set<Support>,
    val blocks: List<Block>,
    val layout: SheetLayout,
    val original: String,
    /** Nombres de archivo de las páginas originales, para no perder dibujos, mapas o tablas. */
    val pages: List<String> = emptyList(),
    val attachOriginal: Boolean = false,
    val changes: List<String> = emptyList(),
    /** Avisos de lo que el docente tiene que mirar. */
    val notes: List<String> = emptyList(),
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
) {
    val hasUnreadBlocks get() = blocks.any { it.needsReview }
    val hasPictograms get() = blocks.any { it.pictograms.isNotEmpty() }

    /** Los pasos de la ficha en orden, para anticipar lo que viene. */
    val agenda: List<String>
        get() {
            val steps = (if (blocks.any { it.kind == BlockKind.TEXT }) listOf("leer") else emptyList()) + blocks.flatMap { it.actions }
            return steps.distinct().take(PictogramLibrary.PER_BLOCK - 1) + "terminado"
        }

    fun addingPictograms(only: Set<String>? = null): Worksheet {
        val agenda = agenda
        return copy(blocks = blocks.map { block ->
            if (block.pictograms.isNotEmpty() || only?.contains(block.id) == false) block
            else block.copy(pictograms = if (block.kind == BlockKind.PLAN) agenda else block.suggestedPictograms)
        })
    }

    fun replacing(id: String, change: (Block) -> Block) = copy(blocks = blocks.map { if (it.id == id) change(it) else it })
}

/** Lo que se ha leído de la ficha, antes de adaptar. */
data class SourceSheet(val title: String, val paragraphs: List<String>, val questions: List<Question>) {
    data class Question(val text: String, val options: List<String> = emptyList())
}
