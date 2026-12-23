import Foundation

/// Ejemplos ya escritos, uno por tipo de actividad.
/// No los hace la IA: al probarla, copiaba la actividad del alumno y le daba la respuesta.
enum SolvedExample {
    private static let byAction: [String: String] = [
        "rodear": "Rodea los colores: rojo, mesa, azul.\nSe rodea rojo y azul.",
        "unir": "Une cada cosa con su lugar: cama, horno. Cocina, dormitorio.\nCama se une con dormitorio. Horno se une con cocina.",
        "completar": "Completa: Para abrir la puerta uso la ______.\nPara abrir la puerta uso la llave.",
        "subrayar": "Subraya los colores: rojo, mesa, azul.\nSe subraya rojo y azul.",
        "tachar": "Tacha lo que no es un color: rojo, mesa, azul.\nSe tacha mesa.",
        "marcar": "¿Para qué sirve una llave?\n☒  Para abrir una puerta.\n☐  Para escribir.",
        "ordenar": "Ordena de menor a mayor: 8, 2, 5.\n2, 5, 8.",
        "calcular": "Tengo 5 lápices y me dan 2. ¿Cuántos lápices tengo?\n5 + 2 = 7. Tengo 7 lápices.",
    ]
    private static let general = "¿Para qué sirve una llave?\nUna llave sirve para abrir una puerta."

    static func text(for questions: [Block]) -> String {
        guard let first = questions.first else { return general }
        if SheetGuard.isCalculation(first.text) { return byAction["calcular"]! }
        return first.actions.lazy.compactMap { byAction[$0] }.first ?? general
    }
}
