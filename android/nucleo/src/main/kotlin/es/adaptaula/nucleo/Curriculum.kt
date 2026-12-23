package es.adaptaula.nucleo

/**
 * Contenidos del currículo de Primaria, resumidos.
 * El currículo los fija por ciclos (dos cursos), no por cursos: 1.º y 2.º comparten contenidos, y así cada pareja.
 * Fuentes: RD 157/2022, Orden de 30 de mayo de 2023 de Andalucía y currículo de la Comunitat Valenciana.
 */
object Curriculum {
    enum class Area(internal val contents: List<String>, internal val stems: List<String>) {
        LANGUAGE(
            listOf(
                "tipos de palabras, concordancia, punto y mayúscula, y textos cortos que cuentan, describen o dialogan",
                "sustantivos, determinantes, adjetivos, verbos y pronombres personales, ortografía básica, sinónimos y signos de puntuación",
                "partes de la oración, conjugación de los verbos, acentuación y textos que exponen o argumentan",
            ),
            listOf("sustantiv", "adjetiv", "verbo", "oracion", "silaba", "sinonim", "antonim", "ortograf", "sujeto", "predicad", "acentua", "tilde", "pronombre", "determinante"),
        ),
        MATHS(
            listOf(
                "números hasta 999, sumas y restas, metro, kilo y litro, horas y días, círculo, triángulo, cuadrado y rectángulo",
                "números hasta 9999, multiplicación y división, fracciones sencillas, medidas de longitud, masa y capacidad, minutos y perímetros",
                "números grandes, decimales, fracciones, porcentajes, potencias, áreas y coordenadas",
            ),
            listOf("cuant", "calcul", "suma", "resta", "multiplic", "divid", "division", "fraccion", "decimal", "problema", "triangul", "perimetr", "area", "porcentaj", "potencia", "numero"),
        ),
        ENVIRONMENT(
            listOf(
                "seres vivos, animales y plantas, partes del cuerpo, sentidos, hábitos sanos, estaciones, familia y localidad",
                "clasificación de los seres vivos, cadena alimentaria, huesos, músculos y órganos, materia y energía, relieve, Prehistoria y Edad Antigua",
                "la célula, aparatos del cuerpo, energías renovables, máquinas, Sistema Solar, la Constitución e historia reciente",
            ),
            listOf("planta", "animal", "cuerpo", "sangre", "celula", "ecosistem", "energia", "agua", "oxigen", "planeta", "clima", "relieve", "rio", "imperio", "romano", "siglo", "historia", "prehistor", "poblacion", "constitucion", "alimenta", "hueso", "musculo"),
        ),
    }

    /** Ciclo de Primaria (0, 1 o 2). `null` en ESO. */
    fun cycle(course: Int) = if (course < 6) course / 2 else null

    fun contents(area: Area, course: Int) = cycle(course)?.let { area.contents[it] }

    /** El área más probable por el vocabulario. `null` si no está claro: es mejor no decir nada que orientar mal a la IA. */
    fun area(text: String): Area? {
        val words = words(plain(text))
        val scores = Area.entries.map { area ->
            area to words.count { word -> area.stems.any { word.startsWith(it) } } + (if (area == Area.MATHS && SheetGuard.isCalculation(text)) 2 else 0)
        }.sortedByDescending { it.second }
        return scores[0].first.takeIf { scores[0].second >= 2 && scores[0].second > scores[1].second }
    }

    /** Contenidos de Matemáticas del texto que no se trabajan en ese curso. No depende de la IA. */
    fun beyond(raw: String, course: Int): List<String> {
        val cycle = cycle(course)?.takeIf { it < 2 } ?: return emptyList()
        val text = plain(raw)
        fun has(pattern: String) = Regex(pattern).containsMatchIn(text)
        val limit = if (cycle == 0) 999 else 9999
        return buildList {
            if (wholeNumbers(text).any { it > limit }) add("números mayores que $limit")
            if (has("\\d,\\d")) add("decimales")
            if (has("\\d ?%|por ciento|porcentaj")) add("porcentajes")
            if (has("[²³]|al cuadrado|al cubo|potencia")) add("potencias")
            if (has("\\barea\\b")) add("áreas")
            if (cycle == 0) {
                if (has("\\d ?[x×·:÷] ?\\d+ ?=") || has("\\b(multiplica|divide|reparte|triple|cuadruple)")) add("multiplicar o dividir")
                if (has("\\b\\d+/\\d+\\b|fraccion")) add("fracciones")
                if (has("\\b\\d{1,2}:(?!00|30)\\d{2}\\b|\\bminutos?\\b")) add("horas con minutos")
            }
        }
    }

    private fun wholeNumbers(text: String) = SheetGuard.numbers(text).mapNotNull { it.replace(".", "").substringBefore(',').toLongOrNull() }
}
