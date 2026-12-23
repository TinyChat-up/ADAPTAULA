import PDFKit
import UIKit
import Vision

/// Lee el texto de fotos y PDF en el propio iPhone.
enum TextReader {
    struct Result: Sendable {
        var text: String
        var pages: [Data]
    }

    enum Failure: LocalizedError {
        case unreadable, empty

        var errorDescription: String? {
            switch self {
            case .unreadable: "No se puede abrir este archivo."
            case .empty: "No se ha encontrado texto. Prueba con más luz y la ficha recta."
            }
        }
    }

    static let maxPages = 6

    static func read(images: [UIImage]) async throws -> Result {
        let pages = images.prefix(maxPages).compactMap(jpeg)
        guard !pages.isEmpty else { throw Failure.unreadable }
        return try await Task.detached(priority: .userInitiated) {
            let text = try pages.map(recognize).joined(separator: "\n\n")
            guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { throw Failure.empty }
            return Result(text: text, pages: pages)
        }.value
    }

    static func read(pdf url: URL) async throws -> Result {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        guard let document = PDFDocument(url: url), !document.isLocked, document.pageCount > 0 else { throw Failure.unreadable }
        let images = (0..<min(document.pageCount, maxPages)).compactMap { index -> UIImage? in
            guard let page = document.page(at: index) else { return nil }
            let size = page.bounds(for: .mediaBox).size
            let scale = 2000 / max(size.width, size.height, 1)
            return page.thumbnail(of: CGSize(width: size.width * scale, height: size.height * scale), for: .mediaBox)
        }
        // Se lee la imagen y no el texto interno: en muchos PDF el orden interno no es el de lectura.
        return try await read(images: images)
    }

    static func jpeg(_ image: UIImage) -> Data? {
        let side = max(image.size.width, image.size.height)
        guard side > 0 else { return nil }
        let scale = min(1, 2000 / side)
        let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: size, format: format).jpegData(withCompressionQuality: 0.8) { context in
            UIColor.white.setFill()
            context.fill(CGRect(origin: .zero, size: size))
            image.draw(in: CGRect(origin: .zero, size: size))
        }
    }

    private static func recognize(_ data: Data) throws -> String {
        let request = VNRecognizeTextRequest()
        request.recognitionLevel = .accurate
        request.recognitionLanguages = ["es-ES"]
        request.usesLanguageCorrection = true
        try VNImageRequestHandler(data: data).perform([request])
        let lines = (request.results ?? []).compactMap { line in line.topCandidates(1).first.map { ($0.string, line.boundingBox) } }
        return layOut(lines)
    }

    /// Un hueco vertical grande entre dos líneas separa párrafos.
    static func layOut(_ lines: [(String, CGRect)]) -> String {
        var text = ""
        var previous: CGRect?
        for (line, box) in lines {
            if let previous {
                let gap = previous.minY - box.maxY
                text += gap > min(previous.height, box.height) * 0.9 || gap < -0.3 ? "\n\n" : "\n"
            }
            text += line
            previous = box
        }
        return text
    }
}
