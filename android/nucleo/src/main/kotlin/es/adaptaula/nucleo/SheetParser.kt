package es.adaptaula.nucleo

import java.text.BreakIterator
import java.text.Normalizer
import java.util.Locale

internal val spanish: Locale = Locale.forLanguageTag("es-ES")

/** Minúsculas y sin tildes, para comparar palabras. */
internal fun plain(text: String) = Normalizer.normalize(text.lowercase(spanish), Normalizer.Form.NFD).replace(Regex("\\p{Mn}"), "")

internal fun words(text: String) = text.split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }

/** Separa el texto leído en título, lecturas y actividades. Sin IA, para que sea siempre igual. */
object SheetParser {
    fun parse(raw: String): SourceSheet {
        var title = ""
        val paragraphs = mutableListOf<String>()
        val questions = mutableListOf<SourceSheet.Question>()
        var paragraph = ""
        var inQuestion = false

        fun closeParagraph() {
            if (paragraph.isNotEmpty()) paragraphs += paragraph
            paragraph = ""
        }

        for (line in removingPersonalFields(raw).lines()) {
            val text = line.trim()
            if (text.isEmpty()) {
                closeParagraph()
                inQuestion = false
                continue
            }
            if (title.isEmpty() && paragraphs.isEmpty() && questions.isEmpty() && paragraph.isEmpty() && looksLikeTitle(text)) {
                title = text
                continue
            }
            val body = afterNumber(text)
            val option = afterLetter(text)
            if (body != null) {
                closeParagraph()
                questions += SourceSheet.Question(body)
                inQuestion = true
            } else if (option != null && questions.isNotEmpty()) {
                closeParagraph()
                questions[questions.lastIndex] = questions.last().let { it.copy(options = it.options + option) }
                inQuestion = true
            } else if (text.startsWith("¿")) {
                closeParagraph()
                questions += SourceSheet.Question(text)
                inQuestion = "?" !in text
            } else if (inQuestion && questions.isNotEmpty()) {
                val last = questions.last()
                questions[questions.lastIndex] =
                    if (last.options.isEmpty()) last.copy(text = "${last.text} $text")
                    else last.copy(options = last.options.dropLast(1) + "${last.options.last()} $text")
            } else {
                paragraph = joined(paragraph, text)
            }
        }
        closeParagraph()
        return SourceSheet(title.ifEmpty { "Ficha" }, paragraphs, questions)
    }

    private val personalField = Regex("^\\s*(nombre|apellidos?|alumn[oa]|fecha|n\\.?º de lista)\\b[^:_]{0,25}[:_]", RegexOption.IGNORE_CASE)

    /** Quita las líneas de «Nombre: …» antes de que el texto llegue a ningún otro sitio. */
    fun removingPersonalFields(raw: String) = raw.lines().filterNot { personalField.containsMatchIn(it) }.joinToString("\n")

    /** Nombres de persona frecuentes que aparecen en el texto. Pueden ser de un alumno o de un personaje: solo se avisa. */
    fun personNames(text: String): List<String> =
        Regex("\\p{Lu}\\p{Ll}+(?: (?:(?:de|del|la) )*\\p{Lu}\\p{Ll}+)*").findAll(text).map { it.value }
            .filter { plain(it.substringBefore(' ')) in firstNames }.distinct().toList()

    fun sentences(text: String): List<String> {
        val iterator = BreakIterator.getSentenceInstance(spanish).apply { setText(text) }
        val found = mutableListOf<String>()
        var start = iterator.first()
        while (true) {
            val end = iterator.next()
            if (end == BreakIterator.DONE) return found
            text.substring(start, end).trim().takeIf { it.isNotEmpty() }?.let { found += it }
            start = end
        }
    }

    private fun looksLikeTitle(text: String) = text.length <= 60 && !text.endsWith(".") && !text.startsWith("¿") && afterNumber(text) == null

    private fun afterNumber(text: String) = strip(Regex("^\\s*\\d{1,2}(?:[.)]-?|-)\\s+(?=\\S)"), text)

    private fun afterLetter(text: String) = strip(Regex("^\\s*[a-hA-H]\\s?\\)\\s*(?=\\S)"), text)

    private fun strip(pattern: Regex, text: String) = pattern.find(text)?.let { text.substring(it.range.last + 1) }

    private fun joined(first: String, second: String) = when {
        first.isEmpty() -> second
        // Palabra partida al final de una línea: «foto-» + «síntesis».
        first.endsWith("-") && second.first().isLowerCase() -> first.dropLast(1) + second
        else -> "$first $second"
    }

    private val firstNames = ("adrian aitana alba alejandra alejandro alex alicia alvaro ana andrea angel angela antonio ariadna asier aurora beatriz blanca bruno " +
        "candela carla carlos carlota carmen carolina celia cesar clara claudia cristian cristina daniel daniela dario david diego eduardo elena elias elsa emma " +
        "enrique erik eva fatima felipe fernando francisco gabriel gabriela gonzalo guillermo hector helena hugo iker ines irene isabel ivan izan jaime javier " +
        "jesus jimena joan joaquin jorge jose juan julia julio laia lara laura leire leo lola lorena lucas lucia luis luna manuel mar marc marcos maria mario marta " +
        "martin martina mateo miguel miriam mohamed monica nadia natalia nerea nicolas noa noelia nora nuria oliver olivia omar oscar pablo patricia paula pedro " +
        "pilar rafael raquel raul ricardo roberto rocio rodrigo ruben salma samuel sandra santiago sara saul sergio silvia sofia sonia teresa tomas valentina " +
        "valeria vega vera victor victoria yasmin youssef zoe").split(" ").toSet()
}
