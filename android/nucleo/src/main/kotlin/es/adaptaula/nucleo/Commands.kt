package es.adaptaula.nucleo

/** Cambios propuestos para toda la ficha. */
enum class SheetCommand(val title: String, val needsAI: Boolean = false) {
    SIMPLER("Más fácil de leer", true),
    PICTOGRAMS("Con pictogramas"),
    NO_PICTOGRAMS("Quitar pictogramas"),
    SHORTER("Textos más cortos", true),
    EXAMPLE("Añadir un ejemplo"),
    GLOSSARY("Explicar palabras", true),
    STEPS("Dividir en pasos"),
    TWO_PARTS("Hacer en dos partes"),
    BIGGER_TEXT("Letra más grande"),
    MORE_SPACE("Más espacio");

    companion object {
        fun available(sheet: Worksheet, hasAI: Boolean) =
            entries.filter { (hasAI || !it.needsAI) && it != (if (sheet.hasPictograms) PICTOGRAMS else NO_PICTOGRAMS) }

        /** Reconoce las peticiones habituales sin gastar una llamada. Lo demás lo interpreta el modelo. */
        fun match(instruction: String): SheetCommand? {
            val words = words(plain(instruction))
            fun any(vararg options: String) = words.any { it in options }
            fun has(vararg stems: String) = stems.any { stem -> words.any { it.startsWith(stem) } }
            if (words.size <= 6 && has("pictogram") && !any("pregunta", "parrafo", "texto", "actividad")) {
                if (any("quita", "quitar", "sin", "elimina", "borra")) return NO_PICTOGRAMS
                if (!any("no", "menos", "cambia", "otros")) return PICTOGRAMS
            }
            if (words.size > 7 || any("no", "sin", "quita", "quitar", "menos", "pero", "pregunta", "parrafo")) return null
            return when {
                has("letra") && has("grande", "mayor") -> BIGGER_TEXT
                has("espacio") && has("mas", "deja") -> MORE_SPACE
                has("ejemplo") -> EXAMPLE
                has("vocabulario", "glosario") || (has("palabra") && has("explic", "dificil")) -> GLOSSARY
                has("paso") -> STEPS
                has("partes", "pausa", "descanso") -> TWO_PARTS
                has("cort", "acorta", "resum") -> SHORTER
                has("facil", "sencill", "simpl") -> SIMPLER
                else -> null
            }
        }
    }
}

/** Cambios propuestos para el bloque que se ha tocado. */
enum class BlockCommand(val title: String) {
    SIMPLER("Más sencillo"), SHORTER("Más corto"), CHOICE("De elegir"), TRUE_FALSE("Verdadero o falso"),
    GAP("Completar huecos"), HINT("Añadir una pista"), MORE_SPACE("Más espacio");

    val needsAI get() = this != MORE_SPACE

    companion object {
        fun available(block: Block) = when (block.kind) {
            BlockKind.QUESTION ->
                if (SheetGuard.isCalculation(block.source ?: block.text)) listOf(SIMPLER, HINT, MORE_SPACE)
                else listOf(SIMPLER, CHOICE, TRUE_FALSE, GAP, HINT, MORE_SPACE)
            BlockKind.TEXT, BlockKind.GLOSSARY, BlockKind.EXAMPLE -> listOf(SIMPLER, SHORTER)
            BlockKind.PLAN, BlockKind.PAUSE -> emptyList()
        }
    }
}

/** Un cambio que el docente todavía no ha aceptado. */
data class Proposal(val title: String, val result: Worksheet, val changed: Set<String>, val warnings: List<String> = emptyList())
