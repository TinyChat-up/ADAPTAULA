import Foundation

/// Apoyos genéricos. Son un punto de partida: el docente puede combinarlos y nunca se imprimen en la ficha.
enum Support: String, Codable, CaseIterable, Identifiable, Sendable {
    case dyslexia, adhd, autism, easyRead

    var id: String { rawValue }

    var name: String {
        switch self {
        case .dyslexia: "Dislexia"
        case .adhd: "TDAH"
        case .autism: "TEA"
        case .easyRead: "Discapacidad intelectual"
        }
    }

    var detail: String {
        switch self {
        case .dyslexia: "Letra amplia, una idea por línea"
        case .adhd: "Pasos cortos con casilla de hecho"
        case .autism: "Orden claro y lenguaje literal"
        case .easyRead: "Lectura fácil con un ejemplo"
        }
    }

    /// Regla que recibe el modelo. Describe la necesidad, no el diagnóstico.
    var rule: String {
        switch self {
        case .dyslexia: "Usa palabras frecuentes y una sola idea por frase."
        case .adhd: "Usa frases cortas y directas. Quita los datos que no hacen falta para la tarea."
        case .autism: "Usa lenguaje literal. No uses ironía, metáforas ni dobles sentidos."
        case .easyRead: "Escribe en lectura fácil: sujeto, verbo y complemento, y palabras muy conocidas."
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

    /// Cambia el texto y ajusta los pictogramas que ya tuviera.
    mutating func setText(_ new: String) {
        pictograms = PictogramLibrary.updated(pictograms, from: text, to: new)
        text = new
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
        if supports.contains(.easyRead) {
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

    var hasUnreadBlocks: Bool { blocks.contains(where: \.needsReview) }
    var hasPictograms: Bool { blocks.contains { !$0.pictograms.isEmpty } }

    mutating func addPictograms(only ids: Set<UUID>? = nil) {
        for index in blocks.indices where blocks[index].pictograms.isEmpty && ids?.contains(blocks[index].id) != false {
            blocks[index].pictograms = PictogramLibrary.suggestions(for: blocks[index].text)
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
