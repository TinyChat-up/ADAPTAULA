import Foundation

/// Contenidos del currículo de Primaria, resumidos.
/// El currículo los fija por ciclos (dos cursos), no por cursos: 1.º y 2.º comparten contenidos, y así cada pareja.
/// Fuentes: RD 157/2022, Orden de 30 de mayo de 2023 de Andalucía y currículo de la Comunitat Valenciana.
enum Curriculum {
    enum Area: String, CaseIterable, Sendable { case language, maths, environment }

    /// Ciclo de Primaria (0, 1 o 2). `nil` en ESO.
    static func cycle(_ course: Int) -> Int? { course < 6 ? course / 2 : nil }

    private static let contents: [Area: [String]] = [
        .language: [
            "tipos de palabras, concordancia, punto y mayúscula, y textos cortos que cuentan, describen o dialogan",
            "sustantivos, determinantes, adjetivos, verbos y pronombres personales, ortografía básica, sinónimos y signos de puntuación",
            "partes de la oración, conjugación de los verbos, acentuación y textos que exponen o argumentan",
        ],
        .maths: [
            "números hasta 999, sumas y restas, metro, kilo y litro, horas y días, círculo, triángulo, cuadrado y rectángulo",
            "números hasta 9999, multiplicación y división, fracciones sencillas, medidas de longitud, masa y capacidad, minutos y perímetros",
            "números grandes, decimales, fracciones, porcentajes, potencias, áreas y coordenadas",
        ],
        .environment: [
            "seres vivos, animales y plantas, partes del cuerpo, sentidos, hábitos sanos, estaciones, familia y localidad",
            "clasificación de los seres vivos, cadena alimentaria, huesos, músculos y órganos, materia y energía, relieve, Prehistoria y Edad Antigua",
            "la célula, aparatos del cuerpo, energías renovables, máquinas, Sistema Solar, la Constitución e historia reciente",
        ],
    ]

    static func contents(of area: Area, course: Int) -> String? { cycle(course).flatMap { contents[area]?[$0] } }

    private static let stems: [Area: [String]] = [
        .language: ["sustantiv", "adjetiv", "verbo", "oracion", "silaba", "sinonim", "antonim", "ortograf", "sujeto", "predicad", "acentua", "tilde", "pronombre", "determinante"],
        .maths: ["cuant", "calcul", "suma", "resta", "multiplic", "divid", "division", "fraccion", "decimal", "problema", "triangul", "perimetr", "area", "porcentaj", "potencia", "numero"],
        .environment: ["planta", "animal", "cuerpo", "sangre", "celula", "ecosistem", "energia", "agua", "oxigen", "planeta", "clima", "relieve", "rio", "imperio", "romano", "siglo", "historia", "prehistor", "poblacion", "constitucion", "alimenta", "hueso", "musculo"],
    ]

    /// El área más probable por el vocabulario. `nil` si no está claro: es mejor no decir nada que orientar mal a la IA.
    static func area(of text: String) -> Area? {
        let words = plain(text).split { !$0.isLetter }
        let scores = Area.allCases.map { area in
            let found = words.filter { word in stems[area]!.contains { word.hasPrefix($0) } }.count
            return (area, found + (area == .maths && SheetGuard.isCalculation(text) ? 2 : 0))
        }.sorted { $0.1 > $1.1 }
        return scores[0].1 >= 2 && scores[0].1 > scores[1].1 ? scores[0].0 : nil
    }

    /// Contenidos de Matemáticas del texto que no se trabajan en ese curso. No depende de la IA.
    static func beyond(_ text: String, course: Int) -> [String] {
        guard let cycle = cycle(course), cycle < 2 else { return [] }
        let text = plain(text)
        func has(_ pattern: String) -> Bool { text.range(of: pattern, options: .regularExpression) != nil }
        var found: [String] = []
        let limit = cycle == 0 ? 999 : 9999
        if wholeNumbers(in: text).contains(where: { $0 > limit }) { found.append("números mayores que \(limit)") }
        if has(#"\d,\d"#) { found.append("decimales") }
        if has(#"\d ?%|por ciento|porcentaj"#) { found.append("porcentajes") }
        if has(#"[²³]|al cuadrado|al cubo|potencia"#) { found.append("potencias") }
        if has(#"\barea\b"#) { found.append("áreas") }
        if cycle == 0 {
            if has(#"\d ?[x×·:÷] ?\d+ ?="#) || has(#"\b(multiplica|divide|reparte|triple|cuadruple)"#) { found.append("multiplicar o dividir") }
            if has(#"\b\d+/\d+\b|fraccion"#) { found.append("fracciones") }
            if has(#"\b\d{1,2}:(?!00|30)\d{2}\b|\bminutos?\b"#) { found.append("horas con minutos") }
        }
        return found
    }

    private static func wholeNumbers(in text: String) -> [Int] {
        SheetGuard.numbers(in: text).compactMap { Int($0.replacingOccurrences(of: ".", with: "").prefix { $0 != "," }) }
    }

    private static func plain(_ text: String) -> String {
        text.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "es_ES"))
    }
}
