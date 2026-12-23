package es.adaptaula.app

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class ModelFile(val url: String, val size: Long, val sha256: String) {
    companion object {
        /** Versión fija: si Google cambia el archivo, la app sigue descargando el que se ha probado. Es la misma que en iPhone. */
        val gemma = ModelFile(
            url = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/6e5c4f1e395deb959c494953478fa5cec4b8008f/gemma-4-E2B-it.litertlm",
            size = 2_588_147_712,
            sha256 = "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c",
        )
    }
}

sealed interface ModelStatus {
    data object Unsupported : ModelStatus
    data object Missing : ModelStatus
    data object Downloading : ModelStatus
    data object Checking : ModelStatus
    data object Ready : ModelStatus
    data class Failed(val reason: String) : ModelStatus
}

/** Descarga la IA una sola vez con el gestor de descargas de Android, que sigue aunque se cierre la app y retoma los cortes. */
class ModelDownload(private val context: Context, val model: ModelFile, private val scope: CoroutineScope) {
    private val folder = checkNotNull(context.getExternalFilesDir("modelo")) { "No hay almacenamiento" }
    private val partial = File(folder, "descarga.part")
    val file = File(folder, "gemma-4-E2B-it.litertlm")

    private val manager = context.getSystemService(DownloadManager::class.java)
    private val preferences = context.getSharedPreferences("descarga", Context.MODE_PRIVATE)
    private val memory = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.totalMem

    var status by mutableStateOf<ModelStatus>(ModelStatus.Missing)
        private set
    var progress by mutableDoubleStateOf(0.0)
        private set

    val size: String get() = Formatter.formatShortFileSize(context, ModelFile.gemma.size)

    /** Google recomienda 8 GB en Android. Con 6 GB funciona, pero más lento. Los móviles declaran algo menos de lo que tienen. */
    val isTight get() = memory < 7_000_000_000

    init {
        when {
            memory < 5_000_000_000 -> status = ModelStatus.Unsupported
            file.exists() -> status = ModelStatus.Ready
            preferences.contains(ID) -> follow(preferences.getLong(ID, 0))
        }
    }

    fun start() {
        if (status != ModelStatus.Missing && status !is ModelStatus.Failed) return
        // El motor guarda además su propia caché.
        val missing = model.size + model.size / 2 - folder.usableSpace
        if (missing > 0) {
            status = ModelStatus.Failed("No hay sitio. Libera ${Formatter.formatShortFileSize(context, missing)} en el móvil y prueba otra vez.")
            return
        }
        partial.delete()
        progress = 0.0
        val request = DownloadManager.Request(Uri.parse(model.url))
            .setTitle("La IA de AdaptAula")
            // Son 2,6 GB: nunca con datos móviles.
            .setAllowedOverMetered(false)
            .setAllowedOverRoaming(false)
            .setDestinationUri(Uri.fromFile(partial))
        val id = manager.enqueue(request)
        preferences.edit { putLong(ID, id) }
        follow(id)
    }

    fun cancel() {
        if (status != ModelStatus.Downloading) return
        manager.remove(preferences.getLong(ID, 0))
        forget()
        status = ModelStatus.Missing
    }

    fun remove() {
        if (status != ModelStatus.Ready) return
        file.delete()
        status = ModelStatus.Missing
    }

    private fun forget() {
        preferences.edit { remove(ID) }
    }

    private fun follow(id: Long) {
        status = ModelStatus.Downloading
        scope.launch {
            while (status == ModelStatus.Downloading) {
                val state = withContext(Dispatchers.IO) { read(id) }
                if (status != ModelStatus.Downloading) return@launch
                when (state?.first) {
                    DownloadManager.STATUS_SUCCESSFUL -> return@launch check()
                    null, DownloadManager.STATUS_FAILED -> {
                        manager.remove(id)
                        forget()
                        status = ModelStatus.Failed("La descarga ha fallado. Prueba otra vez.")
                    }
                    // El gestor de Android a veces informa de menos de lo que ya tenía.
                    else -> progress = maxOf(progress, state.second)
                }
                delay(700)
            }
        }
    }

    /** Estado y parte descargada. `null` si el usuario la ha borrado desde el aviso de Android. */
    private fun read(id: Long): Pair<Int, Double>? = manager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
        if (!cursor.moveToFirst()) return null
        val done = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
        cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) to done.coerceAtLeast(0) / model.size.toDouble()
    }

    private suspend fun check() {
        status = ModelStatus.Checking
        val isRight = withContext(Dispatchers.IO) { matches(partial, model) && partial.renameTo(file) }
        forget()
        if (!isRight) partial.delete()
        status = if (isRight) ModelStatus.Ready else ModelStatus.Failed("El archivo ha llegado incompleto. Prueba otra vez.")
    }

    companion object {
        private const val ID = "id"

        fun matches(file: File, model: ModelFile): Boolean {
            if (file.length() != model.size) return false
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(1 shl 20)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) } == model.sha256
        }
    }
}
