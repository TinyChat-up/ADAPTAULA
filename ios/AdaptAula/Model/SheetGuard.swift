import Foundation

/// Comprobaciones que no dependen de la IA.
enum SheetGuard {
    static func numbers(in text: String) -> [String] {
        let regex = try! NSRegularExpression(pattern: #"\d+(?:[.,]\d+)*"#)
        return regex.matches(in: text, range: NSRange(text.startIndex..., in: text))
            .compactMap { Range($0.range, in: text).map { String(text[$0]) } }
    }

    /// Cifras del original que ya no están, y cifras nuevas que antes no estaban.
    static func numberWarning(from before: String, to after: String) -> String? {
        let old = Set(numbers(in: before)), new = Set(numbers(in: after))
        let lost = old.subtracting(new).sorted(), added = new.subtracting(old).sorted()
        if !lost.isEmpty { return "Falta una cifra del original: \(lost.joined(separator: ", "))." }
        if !added.isEmpty { return "Hay una cifra que no estaba: \(added.joined(separator: ", "))." }
        return nil
    }

    /// El modelo a veces contesta con una negativa en lugar del texto.
    static func isRefusal(_ text: String) -> Bool {
        let start = text.prefix(60).lowercased()
        return ["lo siento", "no puedo", "sorry", "i can't", "i cannot", "como modelo", "como asistente"].contains { start.hasPrefix($0) }
    }
}
