import Foundation

struct QuestionDraft: Equatable, Sendable {
    var text: String
    var options: [String] = []
}

enum QuestionFormat: String, Sendable { case open, choice, trueFalse, gap }

/// Para quién se escribe. Describe necesidades y nivel, nunca el diagnóstico.
struct Reader: Equatable, Sendable {
    var rules: [String] = []
    /// Curso al que se baja el contenido. `nil` si se queda en el suyo.
    var level: String?
    var contents: String?
}

/// Lo que la app pide a la inteligencia artificial.
protocol TextModel: Sendable {
    func reading(_ text: String, for reader: Reader) async throws -> [String]
    func question(_ text: String, format: QuestionFormat, context: String, for reader: Reader) async throws -> QuestionDraft
    func change(_ text: String, order: String, for reader: Reader) async throws -> [String]
    func hint(for question: String, context: String) async throws -> String
    func glossary(for text: String) async throws -> [String]
}

/// Una petición ya escrita, igual para cualquier modelo.
struct ModelRequest: Equatable, Sendable {
    struct Turn: Equatable, Sendable { var question: String; var answer: String }

    var role: String
    var examples: [Turn] = []
    var prompt: String
}

/// Lo único que cambia de un modelo a otro: recibe una petición y devuelve texto.
protocol TextGenerator: Sendable {
    func answer(_ request: ModelRequest) async throws -> String
}

enum AdaptError: LocalizedError {
    case needsAI, emptyAnswer, nothingToChange, noPictogramsFound

    var errorDescription: String? {
        switch self {
        case .needsAI: "Este cambio necesita la IA. Si tu iPhone la admite, puedes descargarla en la pantalla de inicio."
        case .emptyAnswer: "No ha salido un buen resultado. Prueba con otras palabras."
        case .nothingToChange: "No hay nada que cambiar aquí."
        case .noPictogramsFound: "No hay pictogramas para las palabras de esta ficha. Toca una parte y elígelos tú."
        }
    }
}
