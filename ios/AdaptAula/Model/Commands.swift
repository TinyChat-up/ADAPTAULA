import Foundation

/// Cambios propuestos para toda la ficha.
enum SheetCommand: String, CaseIterable, Identifiable, Sendable {
    case simpler, pictograms, noPictograms, shorter, example, glossary, steps, twoParts, biggerText, moreSpace

    var id: String { rawValue }

    var name: String {
        switch self {
        case .simpler: "Más fácil de leer"
        case .pictograms: "Con pictogramas"
        case .noPictograms: "Quitar pictogramas"
        case .shorter: "Textos más cortos"
        case .example: "Añadir un ejemplo"
        case .glossary: "Explicar palabras"
        case .steps: "Dividir en pasos"
        case .twoParts: "Hacer en dos partes"
        case .biggerText: "Letra más grande"
        case .moreSpace: "Más espacio"
        }
    }

    var needsAI: Bool {
        switch self {
        case .simpler, .shorter, .glossary: true
        case .pictograms, .noPictograms, .example, .steps, .twoParts, .biggerText, .moreSpace: false
        }
    }

    static func available(for sheet: Worksheet, hasAI: Bool) -> [SheetCommand] {
        allCases.filter { (hasAI || !$0.needsAI) && $0 != (sheet.hasPictograms ? .pictograms : .noPictograms) }
    }

    /// Reconoce las peticiones habituales sin gastar una llamada. Lo demás lo interpreta el modelo.
    static func match(_ instruction: String) -> SheetCommand? {
        let text = instruction.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "es_ES"))
        let words = text.split(whereSeparator: { !$0.isLetter }).map(String.init)
        if words.count <= 6, words.contains(where: { $0.hasPrefix("pictogram") }), Set(words).isDisjoint(with: ["pregunta", "parrafo", "texto", "actividad"]) {
            if !Set(words).isDisjoint(with: ["quita", "quitar", "sin", "elimina", "borra"]) { return .noPictograms }
            if Set(words).isDisjoint(with: ["no", "menos", "cambia", "otros"]) { return .pictograms }
        }
        guard words.count <= 7, Set(words).isDisjoint(with: ["no", "sin", "quita", "quitar", "menos", "pero", "pregunta", "parrafo"]) else { return nil }
        func has(_ stems: String...) -> Bool { stems.contains { stem in words.contains { $0.hasPrefix(stem) } } }
        if has("letra"), has("grande", "mayor") { return .biggerText }
        if has("espacio"), has("mas", "deja") { return .moreSpace }
        if has("ejemplo") { return .example }
        if has("vocabulario", "glosario") || (has("palabra") && has("explic", "dificil")) { return .glossary }
        if has("paso") { return .steps }
        if has("partes", "pausa", "descanso") { return .twoParts }
        if has("cort", "acorta", "resum") { return .shorter }
        if has("facil", "sencill", "simpl") { return .simpler }
        return nil
    }
}

/// Cambios propuestos para el bloque que se ha tocado.
enum BlockCommand: String, CaseIterable, Identifiable, Sendable {
    case simpler, shorter, choice, trueFalse, gap, hint, moreSpace

    var id: String { rawValue }

    var name: String {
        switch self {
        case .simpler: "Más sencillo"
        case .shorter: "Más corto"
        case .choice: "De elegir"
        case .trueFalse: "Verdadero o falso"
        case .gap: "Completar huecos"
        case .hint: "Añadir una pista"
        case .moreSpace: "Más espacio"
        }
    }

    var needsAI: Bool { self != .moreSpace }

    static func available(for block: Block) -> [BlockCommand] {
        switch block.kind {
        case .question where SheetGuard.isCalculation(block.source ?? block.text): [.simpler, .hint, .moreSpace]
        case .question: [.simpler, .choice, .trueFalse, .gap, .hint, .moreSpace]
        case .text, .glossary, .example: [.simpler, .shorter]
        case .plan, .pause: []
        }
    }
}

/// Un cambio que el docente todavía no ha aceptado.
struct Proposal: Equatable, Sendable {
    var title: String
    var result: Worksheet
    var changed: Set<UUID>
    var warnings: [String] = []
}
