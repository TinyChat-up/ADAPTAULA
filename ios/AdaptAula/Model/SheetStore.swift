import Foundation

/// Fichas guardadas solo en este iPhone, cifradas mientras está bloqueado.
struct SheetStore: Sendable {
    let folder: URL

    init(folder: URL = URL.applicationSupportDirectory.appending(path: "Fichas")) { self.folder = folder }

    func load() -> [Worksheet] {
        let files = (try? FileManager.default.contentsOfDirectory(at: folder, includingPropertiesForKeys: nil)) ?? []
        return files.filter { $0.pathExtension == "json" }
            .compactMap { try? JSONDecoder().decode(Worksheet.self, from: Data(contentsOf: $0)) }
            .sorted { $0.createdAt > $1.createdAt }
    }

    func save(_ sheet: Worksheet) throws {
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        try JSONEncoder().encode(sheet).write(to: file(sheet.id), options: [.atomic, .completeFileProtection])
    }

    func delete(_ id: UUID) { try? FileManager.default.removeItem(at: file(id)) }

    private func file(_ id: UUID) -> URL { folder.appending(path: "\(id.uuidString).json") }
}
