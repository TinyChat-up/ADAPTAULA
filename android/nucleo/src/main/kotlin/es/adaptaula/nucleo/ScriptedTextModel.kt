package es.adaptaula.nucleo

/** Respuestas fijas para las pruebas. La app solo la usa en su versión de depuración. */
class ScriptedTextModel : TextModel {
    override suspend fun reading(text: String, reader: Reader) =
        SheetParser.sentences(text).map { it.replace("elaboran", "fabrican").replace("denominado", "llamado") }

    override suspend fun question(text: String, format: QuestionFormat, context: String, reader: Reader) = when (format) {
        QuestionFormat.OPEN -> QuestionDraft(text)
        QuestionFormat.CHOICE -> QuestionDraft("¿Qué toman las plantas por las raíces?", listOf("Agua y sales minerales", "Luz del sol", "Oxígeno"))
        QuestionFormat.TRUE_FALSE -> QuestionDraft("Las plantas necesitan luz.", listOf("Verdadero", "Falso"))
        QuestionFormat.GAP -> QuestionDraft("Las plantas fabrican su propio ______.")
    }

    override suspend fun change(text: String, order: String, reader: Reader) = reading(text, reader)

    override suspend fun hint(question: String, context: String) = "Mira la primera frase del texto."

    override suspend fun glossary(text: String) = listOf("Fotosíntesis: así fabrican las plantas su alimento.")
}
