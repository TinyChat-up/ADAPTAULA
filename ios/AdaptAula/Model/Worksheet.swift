import Foundation

/// Apoyos genéricos. Son un punto de partida: el docente puede combinarlos y nunca se imprimen en la ficha.
enum Support: String, Codable, CaseIterable, Identifiable, Sendable {
    case dyslexia, adhd, autism, easyRead, language

    var id: String { rawValue }

    var name: String {
        switch self {
        case .dyslexia: "Dislexia"
        case .adhd: "TDAH"
        case .autism: "TEA"
        case .easyRead: "Discapacidad intelectual"
        case .language: "TEL"
        }
    }

    var detail: String {
        switch self {
        case .dyslexia: "Letra amplia, una idea por línea"
        case .adhd: "Pasos cortos con casilla de hecho"
        case .autism: "Orden claro y lenguaje literal"
        case .easyRead: "Lectura fácil con un ejemplo"
        case .language: "Frases sencillas y palabras explicadas"
        }
    }

    /// Apoyos en los que los pictogramas vienen puestos. El docente los puede quitar.
    var startsWithPictograms: Bool { self == .autism || self == .easyRead }

    /// Regla que recibe el modelo. Describe la necesidad, no el diagnóstico.
    var rule: String {
        switch self {
        case .dyslexia: "Usa palabras frecuentes y una sola idea por frase."
        case .adhd: "Usa frases cortas y directas. Quita los datos que no hacen falta para la tarea."
        case .autism: "Usa lenguaje literal. No uses ironía, metáforas ni dobles sentidos."
        case .easyRead: "Escribe en lectura fácil: sujeto, verbo y complemento, y palabras muy conocidas."
        case .language: "Usa frases cortas en este orden: sujeto, verbo y complemento. Repite el nombre en lugar de usar pronombres. Evita la voz pasiva y las negaciones."
        }
    }
}

enum Course {
    static let all = (1...6).map { "\($0).º de Primaria" } + (1...4).map { "\($0).º de ESO" }

    static func lowered(_ index: Int, by drop: Int) -> Int { max(0, index - drop) }

    /// En Secundaria la letra y el tono no pueden ser infantiles, aunque baje el nivel.
    static func isSecondary(_ index: Int) -> Bool { index >= 6 }
}

enum BlockKind: String, Codable, Sendable {
    case plan, glossary, example, text, question, pause
}

struct Block: Identifiable, Codable, Equatable, Sendable {
    var id = UUID()
    var kind: BlockKind
    var text: String
    var options: [String] = []
    var hint: String?
    /// Texto de la ficha original del que sale este bloque.
    var source: String?
    var answerLines = 0
    /// La IA no pudo con este bloque y se ha dejado con el texto original.
    var needsReview = false
    /// Nombres en `PictogramLibrary`.
    var pictograms: [String] = []

    /// Qué hay que hacer en esta actividad. Si el enunciado no lo dice, se sabe por el tipo de respuesta.
    var actions: [String] {
        guard kind == .question else { return [] }
        let named = PictogramLibrary.matches(in: text).filter(PictogramLibrary.actions.contains)
        if !named.isEmpty { return named }
        if !options.isEmpty { return ["marcar"] }
        if text.contains("__") { return ["completar"] }
        return answerLines > 0 ? ["escribir"] : []
    }

    var suggestedPictograms: [String] {
        let words = PictogramLibrary.matches(in: text).filter { !actions.contains($0) }
        return Array((actions + words).prefix(PictogramLibrary.perBlock))
    }

    /// Hace un cambio y ajusta los pictogramas que ya tuviera, también los de instrucciones.
    mutating func update(_ change: (inout Block) -> Void) {
        let before = self
        change(&self)
        pictograms = before.pictograms
        guard !pictograms.isEmpty else { return }
        pictograms = PictogramLibrary.updated(pictograms, from: before.text, to: text)
        let old = before.actions, new = actions
        guard old != new else { return }
        pictograms.removeAll { old.contains($0) || new.contains($0) }
        pictograms = Array((new + pictograms).prefix(PictogramLibrary.perBlock))
    }

    /// Cambia el texto y ajusta los pictogramas que ya tuviera.
    mutating func setText(_ new: String) {
        update { $0.text = new }
    }
}

struct SheetLayout: Codable, Equatable, Sendable {
    var fontSize: Double = 13
    var tracking: Double = 0
    var lineSpacing: Double = 4
    var numberedSteps = false
    var checkboxes = false

    static func make(for supports: Set<Support>) -> SheetLayout {
        var layout = SheetLayout()
        if supports.contains(.dyslexia) {
            layout.fontSize = 15
            layout.tracking = 0.6
            layout.lineSpacing = 9
        }
        if supports.contains(.easyRead) || supports.contains(.language) {
            layout.fontSize = max(layout.fontSize, 15)
            layout.lineSpacing = max(layout.lineSpacing, 7)
        }
        if supports.contains(.adhd) {
            layout.numberedSteps = true
            layout.checkboxes = true
        }
        return layout
    }
}

struct Worksheet: Identifiable, Codable, Equatable, Sendable {
    var id = UUID()
    var createdAt = Date()
    var title: String
    var course: Int
    var drop: Int
    var supports: Set<Support>
    var blocks: [Block]
    var layout: SheetLayout
    var original: String
    /// Páginas originales en JPEG, para no perder dibujos, mapas o tablas.
    var pages: [Data] = []
    var attachOriginal = false
    var changes: [String] = []
    /// Avisos de lo que el docente tiene que mirar.
    var notes: [String]?

    var hasUnreadBlocks: Bool { blocks.contains(where: \.needsReview) }
    var hasPictograms: Bool { blocks.contains { !$0.pictograms.isEmpty } }

    /// Los pasos de la ficha en orden, para anticipar lo que viene.
    var agenda: [String] {
        var steps = blocks.contains { $0.kind == .text } ? ["leer"] : []
        for action in blocks.flatMap(\.actions) where !steps.contains(action) { steps.append(action) }
        return Array(steps.prefix(PictogramLibrary.perBlock - 1)) + ["terminado"]
    }

    mutating func addPictograms(only ids: Set<UUID>? = nil) {
        for index in blocks.indices where blocks[index].pictograms.isEmpty && ids?.contains(blocks[index].id) != false {
            blocks[index].pictograms = blocks[index].kind == .plan ? agenda : blocks[index].suggestedPictograms
        }
    }
}

/// Lo que se ha leído de la ficha, antes de adaptar.
struct SourceSheet: Equatable, Sendable {
    struct Question: Equatable, Sendable {
        var text: String
        var options: [String] = []
    }

    var title: String
    var paragraphs: [String]
    var questions: [Question]
}
