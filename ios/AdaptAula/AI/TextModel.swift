import Foundation

struct QuestionDraft: Equatable, Sendable {
    var text: String
    var options: [String] = []
    var hint: String?
}

enum QuestionFormat: String, Sendable { case open, choice, trueFalse, gap }

/// Lo único que la app necesita de un modelo de lenguaje. Permite cambiar de modelo sin tocar las pantallas.
protocol TextModel: Sendable {
    func rewrite(_ text: String, rules: [String]) async throws -> [String]
    func question(_ text: String, format: QuestionFormat, context: String, rules: [String]) async throws -> QuestionDraft
    func hint(for question: String, context: String, rules: [String]) async throws -> String
    func glossary(for text: String, rules: [String]) async throws -> [String]
    func example(for questions: [String], rules: [String]) async throws -> String
}

enum AdaptError: LocalizedError {
    case needsAI, emptyAnswer, nothingToChange, noPictogramsFound

    var errorDescription: String? {
        switch self {
        case .needsAI: "Este cambio necesita Apple Intelligence."
        case .emptyAnswer: "No ha salido un buen resultado. Prueba con otras palabras."
        case .nothingToChange: "No hay nada que cambiar aquí."
        case .noPictogramsFound: "No hay pictogramas para las palabras de esta ficha. Toca una parte y elígelos tú."
        }
    }
}
