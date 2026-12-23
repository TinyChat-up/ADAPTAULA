#if DEBUG
import Foundation

/// Respuestas fijas para las pruebas. No se incluye en la versión de la App Store.
struct ScriptedTextModel: TextModel {
    func rewrite(_ text: String, rules: [String]) async throws -> [String] {
        SheetParser.sentences(text).map { $0.replacingOccurrences(of: "elaboran", with: "fabrican").replacingOccurrences(of: "denominado", with: "llamado") }
    }

    func question(_ text: String, format: QuestionFormat, context: String, rules: [String]) async throws -> QuestionDraft {
        switch format {
        case .open: QuestionDraft(text: text)
        case .choice: QuestionDraft(text: "¿Qué toman las plantas por las raíces?", options: ["Agua y sales minerales", "Luz del sol", "Oxígeno"])
        case .trueFalse: QuestionDraft(text: "Las plantas necesitan luz.", options: ["Verdadero", "Falso"])
        case .gap: QuestionDraft(text: "Las plantas fabrican su propio ______.")
        }
    }

    func hint(for question: String, context: String, rules: [String]) async throws -> String { "Mira la primera frase del texto." }

    func glossary(for text: String, rules: [String]) async throws -> [String] { ["Fotosíntesis: así fabrican las plantas su alimento."] }

    func example(for questions: [String], rules: [String]) async throws -> String { "¿Qué necesita un pez para vivir?\nUn pez necesita agua." }
}
#endif
