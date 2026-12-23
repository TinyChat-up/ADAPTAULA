package es.adaptaula.nucleo

data class QuestionDraft(val text: String, val options: List<String> = emptyList())

enum class QuestionFormat { OPEN, CHOICE, TRUE_FALSE, GAP }

/** Para quién se escribe. Describe necesidades y nivel, nunca el diagnóstico. */
data class Reader(
    val rules: List<String> = emptyList(),
    /** Curso al que se baja el contenido. `null` si se queda en el suyo. */
    val level: String? = null,
    val contents: String? = null,
)

/** Lo que la app pide a la inteligencia artificial. */
interface TextModel {
    suspend fun reading(text: String, reader: Reader): List<String>
    suspend fun question(text: String, format: QuestionFormat, context: String, reader: Reader): QuestionDraft
    suspend fun change(text: String, order: String, reader: Reader): List<String>
    suspend fun hint(question: String, context: String): String
    suspend fun glossary(text: String): List<String>
}

/** Una petición ya escrita, igual para cualquier modelo. */
data class ModelRequest(val role: String, val prompt: String, val examples: List<Turn> = emptyList()) {
    data class Turn(val question: String, val answer: String)
}

/** Lo único que cambia de un modelo a otro: recibe una petición y devuelve texto. */
fun interface TextGenerator {
    suspend fun answer(request: ModelRequest): String
}

class AdaptException(val reason: Reason) : Exception(reason.text) {
    enum class Reason(val text: String) {
        NEEDS_AI("Este cambio necesita la IA. Si tu móvil la admite, puedes descargarla en la pantalla de inicio."),
        EMPTY_ANSWER("No ha salido un buen resultado. Prueba con otras palabras."),
        NOTHING_TO_CHANGE("No hay nada que cambiar aquí."),
        NO_PICTOGRAMS("No hay pictogramas para las palabras de esta ficha. Toca una parte y elígelos tú."),
    }
}
