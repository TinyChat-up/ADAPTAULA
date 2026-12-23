package es.adaptaula.nucleo

/** Comprobaciones que no dependen de la IA. */
object SheetGuard {
    fun numbers(text: String) = Regex("\\d+(?:[.,]\\d+)*").findAll(text).map { it.value }.toList()

    /** Cifras del original que ya no están, y cifras nuevas que antes no estaban. */
    fun numberWarning(before: String, after: String): String? {
        val old = numbers(before).toSet()
        val new = numbers(after).toSet()
        val lost = (old - new).sorted()
        val added = (new - old).sorted()
        return when {
            lost.isNotEmpty() -> "Falta una cifra del original: ${lost.joinToString()}."
            added.isNotEmpty() -> "Hay una cifra que no estaba: ${added.joinToString()}."
            else -> null
        }
    }

    /** Un problema o una cuenta. Aquí la IA no propone respuestas, porque se equivoca al calcular. */
    fun isCalculation(text: String): Boolean {
        val clean = plain(text)
        return listOf("cuant", "calcula", "halla", "a que hora", "resuelve", "=").any { it in clean } && numbers(text).isNotEmpty()
    }

    // Escribir, explicar o pensar se pueden decir de otra forma. Rodear o unir, no.
    private val fixed = setOf("rodear", "unir", "completar", "subrayar", "tachar", "marcar", "ordenar", "copiar", "dibujar", "colorear", "recortar", "pegar")

    /** El enunciado nuevo pide lo mismo: conserva las cifras, los huecos, la acción y algo del tema, y no se alarga contando la respuesta. */
    fun keepsTask(before: String, after: String): Boolean {
        if (numberWarning(before, after) != null) return false
        if ("__" in before && "__" !in after) return false
        val old = PictogramLibrary.matches(before).filter { it in fixed }
        if (!PictogramLibrary.matches(after).containsAll(old)) return false
        // «Cita tres elementos necesarios» no es «Nombra tres cosas importantes».
        val topic = stems(before)
        if (topic.isNotEmpty() && stems(". $after").none { it in topic }) return false
        return after.length <= before.length * 2 + 40
    }

    /** Principio de las palabras largas, sin la primera, que suele ser el verbo de la instrucción. */
    private fun stems(text: String) = plain(text).split(Regex("\\s+")).drop(1).map { word -> word.filter { it.isLetter() } }.filter { it.length >= 5 }.map { it.take(5) }.toSet()

    /** El modelo a veces contesta con una negativa en lugar del texto. */
    fun isRefusal(text: String): Boolean {
        val start = text.take(60).lowercase(spanish)
        return listOf("lo siento", "no puedo", "sorry", "i can't", "i cannot", "como modelo", "como asistente").any { start.startsWith(it) }
    }
}

/**
 * Ejemplos ya escritos, uno por tipo de actividad.
 * No los hace la IA: al probarla, copiaba la actividad del alumno y le daba la respuesta.
 */
object SolvedExample {
    private val byAction = mapOf(
        "rodear" to "Rodea los colores: rojo, mesa, azul.\nSe rodea rojo y azul.",
        "unir" to "Une cada cosa con su lugar: cama, horno. Cocina, dormitorio.\nCama se une con dormitorio. Horno se une con cocina.",
        "completar" to "Completa: Para abrir la puerta uso la ______.\nPara abrir la puerta uso la llave.",
        "subrayar" to "Subraya los colores: rojo, mesa, azul.\nSe subraya rojo y azul.",
        "tachar" to "Tacha lo que no es un color: rojo, mesa, azul.\nSe tacha mesa.",
        "marcar" to "¿Para qué sirve una llave?\n☒  Para abrir una puerta.\n☐  Para escribir.",
        "ordenar" to "Ordena de menor a mayor: 8, 2, 5.\n2, 5, 8.",
        "calcular" to "Tengo 5 lápices y me dan 2. ¿Cuántos lápices tengo?\n5 + 2 = 7. Tengo 7 lápices.",
    )
    private const val GENERAL = "¿Para qué sirve una llave?\nUna llave sirve para abrir una puerta."

    fun text(questions: List<Block>): String {
        val first = questions.firstOrNull() ?: return GENERAL
        if (SheetGuard.isCalculation(first.text)) return byAction.getValue("calcular")
        return first.actions.firstNotNullOfOrNull { byAction[it] } ?: GENERAL
    }
}
