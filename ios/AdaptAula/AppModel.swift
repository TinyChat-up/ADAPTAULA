import Observation
import SwiftUI

enum Screen: Hashable { case review, options, working, result }

@MainActor @Observable
final class AppModel {
    var path: [Screen] = []
    var text = ""
    var pages: [Data] = []
    var supports: Set<Support> = [] {
        didSet {
            // Solo cuando cambia lo que toca: si el docente los quita a mano, no vuelven solos.
            let before = oldValue.contains(where: \.startsWithPictograms), now = supports.contains(where: \.startsWithPictograms)
            if before != now { pictograms = now }
        }
    }
    var drop = 0
    var pictograms = false
    var course: Int { didSet { UserDefaults.standard.set(course, forKey: "course") } }

    var sheet: Worksheet?
    var saved: [Worksheet] = []
    var progress = 0.0
    var isReading = false
    var message: String?

    var selected: UUID?
    var proposal: Proposal?
    var isThinking = false
    private(set) var undoStack: [Worksheet] = []
    private var retry: (() -> Void)?
    private var task: Task<Void, Never>?

    private let store: SheetStore
    private let makeModel: () -> (any TextModel)?

    init(store: SheetStore = SheetStore(), makeModel: @escaping () -> (any TextModel)?) {
        self.store = store
        self.makeModel = makeModel
        course = min(max(UserDefaults.standard.integer(forKey: "course"), 0), Course.all.count - 1)
        saved = store.load()
    }

    static func launch(download: ModelDownload) -> AppModel {
        #if DEBUG
        // Las pruebas de pantalla usan un modelo fijo: Gemma no cabe en el simulador.
        if ProcessInfo.processInfo.arguments.contains("-uiTests") {
            let folder = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)
            return AppModel(store: SheetStore(folder: folder)) { download.status == .ready ? ScriptedTextModel() : nil }
        }
        #endif
        return AppModel { download.status == .ready ? PromptedTextModel(generator: GemmaTextModel.shared) : nil }
    }

    var engine: AdaptationEngine { AdaptationEngine(model: makeModel()) }
    var hasAI: Bool { makeModel() != nil }
    var canUndo: Bool { !undoStack.isEmpty && proposal == nil && !isThinking }

    // MARK: Entrada

    func start(text: String, pages: [Data] = []) {
        self.text = SheetParser.removingPersonalFields(text)
        self.pages = pages
        supports = []
        drop = 0
        pictograms = false
        path = [.review]
    }

    func read(_ work: @escaping () async throws -> TextReader.Result) {
        isReading = true
        Task {
            defer { isReading = false }
            do {
                let result = try await work()
                start(text: result.text, pages: result.pages)
            } catch {
                message = error.localizedDescription
            }
        }
    }

    // MARK: Adaptar

    func adapt() {
        progress = 0
        path = [.review, .options, .working]
        let engine = engine, text = text, supports = supports, course = course, drop = drop, pictograms = pictograms, pages = pages
        task = Task {
            do {
                let sheet = try await engine.adapt(text, supports: supports, course: course, drop: drop, pictograms: pictograms, pages: pages) { value in
                    await MainActor.run { self.progress = value }
                }
                try Task.checkCancellation()
                open(sheet)
                persist()
                path = [.result]
            } catch is CancellationError {
            } catch {
                message = error.localizedDescription
                path = [.review, .options]
            }
        }
    }

    func cancelWork() {
        task?.cancel()
        task = nil
        isThinking = false
    }

    func open(_ sheet: Worksheet) {
        self.sheet = sheet
        undoStack = []
        proposal = nil
        selected = nil
    }

    // MARK: Asistente

    func ask(_ command: SheetCommand) { propose { try await $0.propose(command, on: $1) } }

    func ask(_ command: BlockCommand, on id: UUID) { propose { try await $0.propose(command, on: id, in: $1) } }

    func ask(_ instruction: String) {
        let text = instruction.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return }
        let id = selected
        propose { try await $0.propose(instruction: text, on: id, in: $1) }
    }

    private func propose(_ work: @escaping @Sendable (AdaptationEngine, Worksheet) async throws -> Proposal) {
        guard let sheet, !isThinking else { return }
        retry = { [weak self] in self?.propose(work) }
        proposal = nil
        isThinking = true
        let engine = engine
        task = Task {
            do {
                let result = try await work(engine, sheet)
                try Task.checkCancellation()
                proposal = result
                isThinking = false
            } catch is CancellationError {
            } catch {
                isThinking = false
                message = (error as? AdaptError)?.errorDescription ?? "La IA no ha podido hacer este cambio. Prueba con otras palabras."
            }
        }
    }

    func accept() {
        guard let proposal, let sheet else { return }
        undoStack.append(sheet)
        self.sheet = proposal.result
        self.proposal = nil
        selected = nil
        persist()
    }

    func discard() { proposal = nil }

    func again() { retry?() }

    func undo() {
        guard let last = undoStack.popLast() else { return }
        sheet = last
        selected = nil
        persist()
    }

    // MARK: Cambios a mano

    func edit(_ id: UUID, text: String) {
        change { sheet in
            guard let index = sheet.blocks.firstIndex(where: { $0.id == id }) else { return }
            sheet.blocks[index].setText(text)
            sheet.blocks[index].needsReview = false
        }
    }

    func remove(_ id: UUID) {
        change { $0.blocks.removeAll { $0.id == id } }
        selected = nil
    }

    func setPictograms(_ names: [String], on id: UUID) {
        change { sheet in
            guard let index = sheet.blocks.firstIndex(where: { $0.id == id }) else { return }
            sheet.blocks[index].pictograms = names
        }
    }

    func setAttachOriginal(_ on: Bool) { change { $0.attachOriginal = on } }

    private func change(_ edit: (inout Worksheet) -> Void) {
        guard let before = sheet, proposal == nil, !isThinking else { return }
        var after = before
        edit(&after)
        guard after != before else { return }
        undoStack.append(before)
        sheet = after
        persist()
    }

    private func persist() {
        guard let sheet else { return }
        do { try store.save(sheet) } catch { message = "No se ha podido guardar la ficha." }
        saved = store.load()
    }

    func delete(_ sheet: Worksheet) {
        store.delete(sheet.id)
        saved = store.load()
    }
}
