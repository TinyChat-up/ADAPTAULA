import Foundation

/// Un pictograma con las palabras españolas que lo activan.
struct Pictogram: Codable, Identifiable, Equatable, Sendable {
    var name: String
    var file: String
    var words: [String]
    /// Palabras de las que hace falta al menos una: «hojas» solo es de planta si se habla de plantas.
    var context: [String]?

    var id: String { name }
}

/// Pictogramas Mulberry (CC BY-SA 4.0). Se eligen con un diccionario, no con IA: si una palabra no está, no se inventa un dibujo.
/// Los de instrucciones (rodear, unir, completar…) son dibujos propios.
enum PictogramLibrary {
    static let perBlock = 6
    /// Instrucciones de una actividad, en primer lugar para que siempre estén en el mismo sitio.
    static let actions: Set = ["leer", "escribir", "pensar", "rodear", "unir", "completar", "subrayar", "tachar", "marcar", "ordenar", "calcular",
                               "contestar", "copiar", "dibujar", "colorear", "recortar", "pegar", "escuchar", "clasificar", "buscar", "mirar", "contar"]
    static let credit = "Pictogramas: Mulberry Symbols © Steve Lee, CC BY-SA 4.0, mulberrysymbols.org"

    static let all: [Pictogram] = {
        guard let url = Bundle.main.url(forResource: "pictogramas", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return [] }
        return (try? JSONDecoder().decode([Pictogram].self, from: data)) ?? []
    }()

    private static let byWord = Dictionary(all.flatMap { picto in picto.words.map { ($0, picto) } }, uniquingKeysWith: { first, _ in first })
    private static let byName = Dictionary(all.map { ($0.name, $0) }, uniquingKeysWith: { first, _ in first })

    static func named(_ name: String) -> Pictogram? { byName[name] }

    static func url(_ picto: Pictogram) -> URL? { Bundle.main.url(forResource: picto.file, withExtension: "png") }

    /// Nombres de los pictogramas del texto, en el orden en que aparecen.
    static func matches(in text: String) -> [String] {
        let words = text.lowercased(with: Locale(identifier: "es_ES")).split { !$0.isLetter }.map(String.init)
        var names: [String] = []
        for word in words {
            guard let picto = byWord[word], !names.contains(picto.name) else { continue }
            if let context = picto.context, Set(context).isDisjoint(with: words) { continue }
            names.append(picto.name)
        }
        return names
    }

    /// Tras cambiar un texto quita los pictogramas de palabras que ya no están y añade los de las nuevas.
    /// Respeta los que el docente haya puesto o quitado a mano.
    static func updated(_ current: [String], from old: String, to new: String) -> [String] {
        guard !current.isEmpty else { return [] }
        let before = matches(in: old), after = matches(in: new)
        let kept = current.filter { !before.contains($0) || after.contains($0) }
        return Array((kept + after.filter { !before.contains($0) && !kept.contains($0) }).prefix(perBlock))
    }

    static func search(_ query: String) -> [Pictogram] {
        let clean = query.trimmingCharacters(in: .whitespaces)
        guard !clean.isEmpty else { return all }
        return all.filter { picto in
            ([picto.name] + picto.words).contains { $0.range(of: clean, options: [.caseInsensitive, .diacriticInsensitive, .anchored]) != nil }
        }
    }
}
