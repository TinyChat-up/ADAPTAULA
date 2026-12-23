package es.adaptaula.app

import es.adaptaula.nucleo.Worksheet
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** Fichas guardadas solo en este móvil, en la carpeta privada de la app y fuera de la copia de seguridad. */
class SheetStore(private val folder: File) {
    private val json = Json { ignoreUnknownKeys = true }

    init { folder.mkdirs() }

    fun load(): List<Worksheet> = folder.listFiles { file -> file.extension == "json" }.orEmpty()
        .mapNotNull { file -> runCatching { json.decodeFromString<Worksheet>(file.readText()) }.getOrNull() }
        .sortedByDescending { it.createdAt }

    fun save(sheet: Worksheet) {
        val temporary = File(folder, "${sheet.id}.tmp").apply { writeText(json.encodeToString(sheet)) }
        check(temporary.renameTo(File(folder, "${sheet.id}.json")))
    }

    fun delete(sheet: Worksheet) {
        File(folder, "${sheet.id}.json").delete()
        sheet.pages.forEach { page(it).delete() }
    }

    fun addPage(data: ByteArray): String = "${UUID.randomUUID()}.jpg".also { page(it).writeBytes(data) }

    fun page(name: String) = File(folder, name)

    /** Borra las fotos de fichas que no se llegaron a adaptar. */
    fun clean() {
        val used = load().flatMap { it.pages }.toSet()
        folder.listFiles { file -> file.extension == "jpg" && file.name !in used }.orEmpty().forEach { it.delete() }
    }
}
