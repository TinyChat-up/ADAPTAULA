#if DEBUG
import Foundation

/// Respuestas fijas para las pruebas. No se incluye en la versión de la App Store.
struct ScriptedTextModel: TextModel {
    func reading(_ text: String, for reader: Reader) async throws -> [String] {
        SheetParser.sentences(text).map { $0.replacingOccurrences(of: "elaboran", with: "fabrican").replacingOccurrences(of: "denominado", with: "llamado") }
    }

    func question(_ text: String, format: QuestionFormat, context: String, for reader: Reader) async throws -> QuestionDraft {
        switch format {
        case .open: QuestionDraft(text: text)
        case .choice: QuestionDraft(text: "¿Qué toman las plantas por las raíces?", options: ["Agua y sales minerales", "Luz del sol", "Oxígeno"])
        case .trueFalse: QuestionDraft(text: "Las plantas necesitan luz.", options: ["Verdadero", "Falso"])
        case .gap: QuestionDraft(text: "Las plantas fabrican su propio ______.")
        }
    }

    func change(_ text: String, order: String, for reader: Reader) async throws -> [String] { try await reading(text, for: reader) }

    func hint(for question: String, context: String) async throws -> String { "Mira la primera frase del texto." }

    func glossary(for text: String) async throws -> [String] { ["Fotosíntesis: así fabrican las plantas su alimento."] }
}
#endif
