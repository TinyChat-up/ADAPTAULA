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

    /// Un problema o una cuenta. Aquí la IA no propone respuestas, porque se equivoca al calcular.
    static func isCalculation(_ text: String) -> Bool {
        let clean = text.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "es_ES"))
        let asks = ["cuant", "calcula", "halla", "a que hora", "resuelve", "="].contains { clean.contains($0) }
        return asks && !numbers(in: text).isEmpty
    }

    /// El enunciado nuevo pide lo mismo: conserva las cifras, los huecos, la acción y algo del tema, y no se alarga contando la respuesta.
    static func keepsTask(from before: String, to after: String) -> Bool {
        guard numberWarning(from: before, to: after) == nil else { return false }
        if before.contains("__"), !after.contains("__") { return false }
        // Escribir, explicar o pensar se pueden decir de otra forma. Rodear o unir, no.
        let fixed: Set = ["rodear", "unir", "completar", "subrayar", "tachar", "marcar", "ordenar", "copiar", "dibujar", "colorear", "recortar", "pegar"]
        let old = fixed.intersection(PictogramLibrary.matches(in: before))
        guard old.isSubset(of: PictogramLibrary.matches(in: after)) else { return false }
        // «Cita tres elementos necesarios» no es «Nombra tres cosas importantes».
        let topic = stems(in: before)
        if !topic.isEmpty, topic.isDisjoint(with: stems(in: ". " + after)) { return false }
        return after.count <= before.count * 2 + 40
    }

    /// Principio de las palabras largas, sin la primera, que suele ser el verbo de la instrucción.
    private static func stems(in text: String) -> Set<String> {
        let clean = text.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "es_ES"))
        let words = clean.split(whereSeparator: \.isWhitespace).dropFirst().map { $0.filter(\.isLetter) }
        return Set(words.filter { $0.count >= 5 }.map { String($0.prefix(5)) })
    }

    /// El modelo a veces contesta con una negativa en lugar del texto.
    static func isRefusal(_ text: String) -> Bool {
        let start = text.prefix(60).lowercased()
        return ["lo siento", "no puedo", "sorry", "i can't", "i cannot", "como modelo", "como asistente"].contains { start.hasPrefix($0) }
    }
}
