import Foundation
import FoundationModels

/// Modelo de Apple, dentro del iPhone. No hay red, clave ni coste.
struct AppleTextModel: TextGenerator {
    enum Status: Equatable {
        case ready, notEnabled, downloading, unsupported
    }

    static var status: Status {
        let model = SystemLanguageModel.default
        switch model.availability {
        case .available:
            return model.supportsLocale(Locale(identifier: "es_ES")) ? .ready : .unsupported
        case .unavailable(.appleIntelligenceNotEnabled):
            return .notEnabled
        case .unavailable(.modelNotReady):
            return .downloading
        default:
            return .unsupported
        }
    }

    func answer(_ request: ModelRequest) async throws -> String {
        let examples = request.examples.map { "EJEMPLO\n\($0.question)\nRESPUESTA\n\($0.answer)" }
        let instructions = (["The person's locale is es_ES.", "You MUST respond in Spanish from Spain.", request.role] + examples).joined(separator: "\n")
        // Una sesión por petición: el contexto es pequeño y así una ficha larga no lo llena.
        // El modo permisivo es para transformar texto que ya existe (por ejemplo, un tema de guerra en Historia).
        let session = LanguageModelSession(model: SystemLanguageModel(guardrails: .permissiveContentTransformations), instructions: instructions)
        return try await session.respond(to: request.prompt, options: GenerationOptions(temperature: 0.3)).content
    }
}
