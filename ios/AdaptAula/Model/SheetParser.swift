import Foundation
import NaturalLanguage

/// Separa el texto leído en título, lecturas y actividades. Sin IA, para que sea siempre igual.
enum SheetParser {
    static func parse(_ raw: String) -> SourceSheet {
        var title = ""
        var paragraphs: [String] = []
        var questions: [SourceSheet.Question] = []
        var paragraph = ""
        var inQuestion = false

        func closeParagraph() {
            if !paragraph.isEmpty { paragraphs.append(paragraph) }
            paragraph = ""
        }

        for line in removingPersonalFields(raw).components(separatedBy: .newlines) {
            let text = line.trimmingCharacters(in: .whitespaces)
            if text.isEmpty {
                closeParagraph()
                inQuestion = false
                continue
            }
            if title.isEmpty, paragraphs.isEmpty, questions.isEmpty, paragraph.isEmpty, looksLikeTitle(text) {
                title = text
                continue
            }
            if let body = afterNumber(text) {
                closeParagraph()
                questions.append(.init(text: body))
                inQuestion = true
            } else if let option = afterLetter(text), !questions.isEmpty {
                closeParagraph()
                questions[questions.count - 1].options.append(option)
                inQuestion = true
            } else if text.hasPrefix("¿") {
                closeParagraph()
                questions.append(.init(text: text))
                inQuestion = !text.contains("?")
            } else if inQuestion, var last = questions.last {
                if last.options.isEmpty { last.text += " " + text } else { last.options[last.options.count - 1] += " " + text }
                questions[questions.count - 1] = last
            } else {
                paragraph = joined(paragraph, text)
            }
        }
        closeParagraph()
        return SourceSheet(title: title.isEmpty ? "Ficha" : title, paragraphs: paragraphs, questions: questions)
    }

    /// Quita las líneas de «Nombre: …» antes de que el texto llegue a ningún otro sitio.
    static func removingPersonalFields(_ raw: String) -> String {
        raw.components(separatedBy: .newlines)
            .filter { $0.range(of: #"^\s*(nombre|apellidos?|alumn[oa]|fecha|n\.?º de lista)\b[^:_]{0,25}[:_]"#,
                               options: [.regularExpression, .caseInsensitive]) == nil }
            .joined(separator: "\n")
    }

    /// Nombres de persona que aparecen en el texto. Pueden ser de un alumno o de un personaje: solo se avisa.
    static func personNames(in text: String) -> [String] {
        let tagger = NLTagger(tagSchemes: [.nameType])
        tagger.string = text
        tagger.setLanguage(.spanish, range: text.startIndex..<text.endIndex)
        var names: [String] = []
        tagger.enumerateTags(in: text.startIndex..<text.endIndex, unit: .word, scheme: .nameType,
                             options: [.omitWhitespace, .omitPunctuation, .joinNames]) { tag, range in
            let name = String(text[range])
            if tag == .personalName, !names.contains(name) { names.append(name) }
            return true
        }
        return names
    }

    static func sentences(_ text: String) -> [String] {
        let tokenizer = NLTokenizer(unit: .sentence)
        tokenizer.string = text
        tokenizer.setLanguage(.spanish)
        return tokenizer.tokens(for: text.startIndex..<text.endIndex)
            .map { text[$0].trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }

    private static func looksLikeTitle(_ text: String) -> Bool {
        text.count <= 60 && !text.hasSuffix(".") && !text.hasPrefix("¿") && afterNumber(text) == nil
    }

    private static func afterNumber(_ text: String) -> String? {
        strip(#"^\s*\d{1,2}\s?[.)\-]+[ª.º]*\s+(?=\S)"#, from: text)
    }

    private static func afterLetter(_ text: String) -> String? {
        strip(#"^\s*[a-hA-H]\s?\)\s*(?=\S)"#, from: text)
    }

    private static func strip(_ pattern: String, from text: String) -> String? {
        guard let range = text.range(of: pattern, options: .regularExpression) else { return nil }
        return String(text[range.upperBound...])
    }

    private static func joined(_ first: String, _ second: String) -> String {
        if first.isEmpty { return second }
        // Palabra partida al final de una línea: «foto-» + «síntesis».
        if first.hasSuffix("-"), second.first?.isLowercase == true { return first.dropLast() + second }
        return first + " " + second
    }
}
