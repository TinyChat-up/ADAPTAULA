package es.adaptaula.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Un pictograma con las palabras españolas que lo activan. */
@Serializable
data class Pictogram(
    val name: String,
    val file: String,
    val words: List<String>,
    /** Palabras de las que hace falta al menos una: «hojas» solo es de planta si se habla de plantas. */
    val context: List<String>? = null,
)

/**
 * Pictogramas Mulberry (CC BY-SA 4.0). Se eligen con un diccionario, no con IA: si una palabra no está, no se inventa un dibujo.
 * Los de instrucciones (rodear, unir, completar…) son dibujos propios. El diccionario y los dibujos son los mismos de la app de iPhone.
 */
object PictogramLibrary {
    const val PER_BLOCK = 6
    const val CREDIT = "Pictogramas: Mulberry Symbols © Steve Lee, CC BY-SA 4.0, mulberrysymbols.org"

    /** Instrucciones de una actividad, en primer lugar para que siempre estén en el mismo sitio. */
    val actions = setOf(
        "leer", "escribir", "pensar", "rodear", "unir", "completar", "subrayar", "tachar", "marcar", "ordenar", "calcular",
        "contestar", "copiar", "dibujar", "colorear", "recortar", "pegar", "escuchar", "clasificar", "buscar", "mirar", "contar",
    )

    var all: List<Pictogram> = emptyList()
        private set
    private var byWord: Map<String, Pictogram> = emptyMap()
    private var byName: Map<String, Pictogram> = emptyMap()

    /** Se llama una vez al arrancar, con el contenido de `pictogramas.json`. */
    fun load(json: String) {
        all = Json.decodeFromString(json)
        byWord = all.flatMap { picto -> picto.words.map { it to picto } }.toMap()
        byName = all.associateBy { it.name }
    }

    fun named(name: String) = byName[name]

    /** Nombres de los pictogramas del texto, en el orden en que aparecen. */
    fun matches(text: String): List<String> {
        val words = words(text.lowercase(spanish))
        return words.mapNotNull { byWord[it] }
            .filter { picto -> picto.context?.any { it in words } != false }
            .map { it.name }.distinct()
    }

    /**
     * Tras cambiar un texto quita los pictogramas de palabras que ya no están y añade los de las nuevas.
     * Respeta los que el docente haya puesto o quitado a mano.
     */
    fun updated(current: List<String>, old: String, new: String): List<String> {
        if (current.isEmpty()) return emptyList()
        val before = matches(old)
        val after = matches(new)
        val kept = current.filter { it !in before || it in after }
        return (kept + after.filter { it !in before && it !in kept }).take(PER_BLOCK)
    }

    fun search(query: String): List<Pictogram> {
        val clean = plain(query.trim())
        return if (clean.isEmpty()) all else all.filter { picto -> (picto.words + picto.name).any { plain(it).startsWith(clean) } }
    }
}
