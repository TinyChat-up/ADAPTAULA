import Foundation
import LiteRTLM

/// Gemma 4 dentro del iPhone, con el motor LiteRT-LM de Google. No hay red, clave ni coste.
actor GemmaTextModel: TextGenerator {
    static let shared = GemmaTextModel(file: ModelDownload.folder.appending(path: ModelDownload.fileName))

    private let file: URL
    private var engine: Engine?
    private var waiting = 0
    private var last: Task<Void, Never>?

    init(file: URL) { self.file = file }

    func answer(_ request: ModelRequest) async throws -> String {
        // El motor solo admite una conversación a la vez.
        let previous = last
        let work = Task {
            await previous?.value
            try Task.checkCancellation()
            return try await run(request)
        }
        last = Task { _ = try? await work.value }
        waiting += 1
        defer { waiting -= 1 }
        return try await withTaskCancellationHandler { try await work.value } onCancel: { work.cancel() }
    }

    /// Libera más de 1 GB. La siguiente petición vuelve a cargar el modelo.
    func unload() {
        if waiting == 0 { engine = nil }
    }

    private func run(_ request: ModelRequest) async throws -> String {
        let engine = try await loaded()
        // Una conversación por petición: el contexto es pequeño y así una ficha larga no lo llena.
        // La semilla cambia para que «Otra versión» no repita la misma respuesta.
        let conversation = try await engine.createConversation(with: ConversationConfig(
            systemMessage: Message(request.role, role: .system),
            initialMessages: request.examples.flatMap { [Message($0.question), Message($0.answer, role: .model)] },
            samplerConfig: try SamplerConfig(topK: 64, topP: 0.95, temperature: 0.3, seed: Int.random(in: 1..<Int(Int32.max))),
            thinkingConfig: ThinkingConfig(enableThinking: false)))
        defer { conversation.close() }
        var answer = ""
        for try await part in conversation.sendMessageStream(Message(request.prompt), maxOutputTokens: 1024) { answer += part.toString }
        try Task.checkCancellation()
        return answer
    }

    private func loaded() async throws -> Engine {
        if let engine { return engine }
        // Si la app se cerró mientras cargaba en la gráfica, el iPhone va justo de memoria: se usa el procesador, que gasta la mitad.
        let mark = "gemmaLoadingOnGPU"
        let usesGPU = !UserDefaults.standard.bool(forKey: mark)
        if usesGPU {
            UserDefaults.standard.set(true, forKey: mark)
            if let engine = try? await start(.gpu) {
                UserDefaults.standard.set(false, forKey: mark)
                self.engine = engine
                return engine
            }
        }
        let engine = try await start(.cpu())
        self.engine = engine
        return engine
    }

    private func start(_ backend: Backend) async throws -> Engine {
        let config = try EngineConfig(modelPath: file.path(percentEncoded: false), backend: backend, maxNumTokens: 4096, cacheDir: URL.cachesDirectory.path(percentEncoded: false))
        let engine = Engine(engineConfig: config)
        try await engine.initialize()
        return engine
    }
}
