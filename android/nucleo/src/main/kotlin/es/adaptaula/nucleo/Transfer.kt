package es.adaptaula.nucleo

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Descarga un archivo grande y sigue por donde iba si se corta. */
object Transfer {
    /** El servidor no tiene el archivo. Volver a intentarlo no sirve. */
    class NotFound(code: Int) : Exception("Respuesta $code")

    /** Vuelve cuando `file` tiene `size` bytes. Si se corta, lanza `IOException`, y otra llamada continúa desde lo que ya hay. */
    fun fetch(url: String, file: File, size: Long, isActive: () -> Boolean) {
        if (file.length() > size) file.delete()
        val have = file.length()
        if (have == size) return
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 30_000
        connection.readTimeout = 30_000
        // Sin compresión: los bytes tienen que coincidir con los que se piden.
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (have > 0) connection.setRequestProperty("Range", "bytes=$have-")
        try {
            val code = connection.responseCode
            when {
                code == HttpURLConnection.HTTP_PARTIAL || code == HttpURLConnection.HTTP_OK -> Unit
                code in 400..499 && code != 408 && code != 429 -> throw NotFound(code)
                else -> throw IOException("Respuesta $code")
            }
            // Con 200 el servidor manda el archivo entero, aunque se le pida el resto.
            val resumes = code == HttpURLConnection.HTTP_PARTIAL
            var total = if (resumes) have else 0L
            connection.inputStream.use { input ->
                FileOutputStream(file, resumes).use { output ->
                    val buffer = ByteArray(1 shl 18)
                    while (total < size) {
                        if (!isActive()) throw IOException("Parada")
                        val count = input.read(buffer, 0, minOf(buffer.size.toLong(), size - total).toInt())
                        if (count < 0) throw IOException("Cortada en $total de $size")
                        output.write(buffer, 0, count)
                        total += count
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
