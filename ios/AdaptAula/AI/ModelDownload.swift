import CryptoKit
import Foundation
import Observation

struct ModelFile: Sendable {
    var url: URL
    var size: Int64
    var sha256: String

    /// Versión fija: si Google cambia el archivo, la app sigue descargando el que se ha probado.
    static let gemma = ModelFile(
        url: URL(string: "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/6e5c4f1e395deb959c494953478fa5cec4b8008f/gemma-4-E2B-it.litertlm")!,
        size: 2_588_147_712,
        sha256: "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c")
}

/// Descarga la IA una sola vez. Sigue aunque se cierre la app y comprueba que el archivo ha llegado entero.
@MainActor @Observable
final class ModelDownload {
    enum Status: Equatable {
        case unsupported, missing, downloading, paused, checking, ready
        case failed(String)
    }

    nonisolated static let folder = URL.applicationSupportDirectory.appending(path: "Modelo")
    nonisolated static let fileName = "gemma-4-E2B-it.litertlm"
    static let sessionID = "es.adaptaula.app.modelo"
    static let shared = ModelDownload(
        model: .gemma,
        folder: folder,
        // Gemma necesita un iPhone de 6 GB, que declara algo menos.
        isSupported: ProcessInfo.processInfo.physicalMemory > 5_000_000_000,
        configuration: .background(withIdentifier: sessionID))

    static func launch() -> ModelDownload {
        #if DEBUG
        // Las pruebas de pantalla descargan un archivo pequeño del propio simulador.
        let arguments = ProcessInfo.processInfo.arguments
        if arguments.contains("-uiTests") {
            let folder = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)
            let source = folder.appending(path: "origen"), data = Data("modelo".utf8)
            try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            try? data.write(to: source)
            let hash = SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
            if !arguments.contains("-sinModelo") { try? data.write(to: folder.appending(path: fileName)) }
            return ModelDownload(model: ModelFile(url: source, size: Int64(data.count), sha256: hash), folder: folder, isSupported: true, configuration: .default)
        }
        #endif
        return shared
    }

    private(set) var status: Status
    private(set) var progress = 0.0

    let model: ModelFile
    nonisolated let file: URL
    private let partial: URL
    private let resumeFile: URL
    private let session: URLSession

    init(model: ModelFile, folder: URL, isSupported: Bool, configuration: URLSessionConfiguration) {
        self.model = model
        file = folder.appending(path: Self.fileName)
        partial = folder.appending(path: "descarga.part")
        resumeFile = folder.appending(path: "descarga.resume")
        let files = FileManager.default
        let delegate = DownloadDelegate(destination: partial)
        // Son 2,6 GB: nunca con datos móviles.
        configuration.allowsCellularAccess = false
        session = URLSession(configuration: configuration, delegate: delegate, delegateQueue: nil)
        if !isSupported {
            status = .unsupported
        } else if files.fileExists(atPath: file.path(percentEncoded: false)) {
            status = .ready
        } else {
            status = files.fileExists(atPath: resumeFile.path(percentEncoded: false)) ? .paused : .missing
        }
        delegate.onProgress = { [weak self] value in
            Task { @MainActor in self?.advance(to: value) }
        }
        delegate.onEnd = { [weak self] end in
            Task { @MainActor in await self?.finish(end) }
        }
        guard isSupported, status != .ready else { return }
        if files.fileExists(atPath: partial.path(percentEncoded: false)) {
            Task { await check() }
        } else {
            session.getAllTasks { [weak self] tasks in
                guard tasks.contains(where: { $0.state == .running }) else { return }
                Task { @MainActor in self?.status = .downloading }
            }
        }
    }

    func start() {
        guard status != .unsupported, status != .ready, status != .downloading, status != .checking else { return }
        let folder = file.deletingLastPathComponent()
        do {
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            let free = try folder.resourceValues(forKeys: [.volumeAvailableCapacityForImportantUsageKey]).volumeAvailableCapacityForImportantUsage ?? 0
            // El motor guarda además su propia caché.
            let needed = model.size + model.size / 2
            guard free > needed else {
                status = .failed("No hay sitio. Libera \((needed - free).formatted(.byteCount(style: .file))) en el iPhone y prueba otra vez.")
                return
            }
        } catch {
            status = .failed("No se ha podido preparar la descarga.")
            return
        }
        if let data = try? Data(contentsOf: resumeFile) {
            session.downloadTask(withResumeData: data).resume()
            try? FileManager.default.removeItem(at: resumeFile)
        } else {
            progress = 0
            session.downloadTask(with: model.url).resume()
        }
        status = .downloading
    }

    func pause() {
        guard status == .downloading else { return }
        session.getAllTasks { tasks in
            // Lo ya descargado llega en el error de cancelación y se guarda en `finish`.
            for task in tasks { (task as? URLSessionDownloadTask)?.cancel(byProducingResumeData: { _ in }) }
        }
    }

    func remove() {
        guard status == .ready else { return }
        try? FileManager.default.removeItem(at: file)
        progress = 0
        status = .missing
    }

    private func advance(to value: Double) {
        if status == .downloading { progress = value }
    }

    private func finish(_ end: DownloadDelegate.End) async {
        switch end {
        case .downloaded: await check()
        case .stopped(let resume, let wasCancelled):
            if let resume { try? resume.write(to: resumeFile) }
            if !wasCancelled {
                status = .failed(resume == nil ? "La descarga ha fallado. Prueba otra vez." : "Se ha cortado la conexión. Puedes seguir por donde iba.")
            } else {
                status = resume == nil ? .missing : .paused
            }
        }
    }

    private func check() async {
        status = .checking
        let partial = partial, model = model
        let isRight = await Task.detached { Self.matches(partial, model) }.value
        let files = FileManager.default
        do {
            guard isRight else { throw CocoaError(.fileReadCorruptFile) }
            var destination = file
            try? files.removeItem(at: destination)
            try files.moveItem(at: partial, to: destination)
            var values = URLResourceValues()
            // Se puede volver a descargar: no debe ocupar la copia de iCloud.
            values.isExcludedFromBackup = true
            try destination.setResourceValues(values)
            status = .ready
        } catch {
            try? files.removeItem(at: partial)
            status = .failed("El archivo ha llegado incompleto. Prueba otra vez.")
        }
    }

    nonisolated private static func matches(_ file: URL, _ model: ModelFile) -> Bool {
        guard let handle = try? FileHandle(forReadingFrom: file), let size = try? handle.seekToEnd(), Int64(size) == model.size else { return false }
        defer { try? handle.close() }
        var hash = SHA256()
        do {
            try handle.seek(toOffset: 0)
            while try autoreleasepool(invoking: {
                guard let data = try handle.read(upToCount: 8 << 20), !data.isEmpty else { return false }
                hash.update(data: data)
                return true
            }) {}
        } catch { return false }
        return hash.finalize().map { String(format: "%02x", $0) }.joined() == model.sha256
    }
}

private final class DownloadDelegate: NSObject, URLSessionDownloadDelegate, @unchecked Sendable {
    enum End: Sendable {
        case downloaded
        case stopped(resume: Data?, wasCancelled: Bool)
    }

    let destination: URL
    var onProgress: @Sendable (Double) -> Void = { _ in }
    var onEnd: @Sendable (End) -> Void = { _ in }
    // Solo se usan en la cola de la sesión, que va de uno en uno.
    private var isMoved = false
    private var percent = -1

    init(destination: URL) { self.destination = destination }

    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didWriteData: Int64, totalBytesWritten: Int64, totalBytesExpectedToWrite: Int64) {
        guard totalBytesExpectedToWrite > 0 else { return }
        let value = Double(totalBytesWritten) / Double(totalBytesExpectedToWrite)
        guard Int(value * 100) != percent else { return }
        percent = Int(value * 100)
        onProgress(value)
    }

    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didFinishDownloadingTo location: URL) {
        if let response = downloadTask.response as? HTTPURLResponse, !(200..<300).contains(response.statusCode) { return }
        // iOS borra el archivo al salir de aquí, así que se mueve ya.
        try? FileManager.default.removeItem(at: destination)
        isMoved = (try? FileManager.default.moveItem(at: location, to: destination)) != nil
    }

    func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: (any Error)?) {
        defer { isMoved = false }
        if error == nil, isMoved { return onEnd(.downloaded) }
        let error = error as NSError?
        onEnd(.stopped(resume: error?.userInfo[NSURLSessionDownloadTaskResumeData] as? Data, wasCancelled: error?.code == NSURLErrorCancelled))
    }
}
