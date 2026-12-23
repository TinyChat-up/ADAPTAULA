package es.adaptaula.app

import android.app.ActivityManager
import android.content.Context
import android.text.format.Formatter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import es.adaptaula.nucleo.Transfer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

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

/** Descarga la IA una sola vez. WorkManager la sigue aunque se cierre la app, y después de un corte continúa por donde iba. */
class ModelDownload(private val context: Context, val model: ModelFile, private val scope: CoroutineScope) {
    private val folder = checkNotNull(context.getExternalFilesDir("modelo")) { "No hay almacenamiento" }
    private val partial = File(folder, "descarga.part")
    val file = File(folder, "gemma-4-E2B-it.litertlm")

    private val manager = WorkManager.getInstance(context)
    private val memory = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.totalMem

    var status by mutableStateOf<ModelStatus>(ModelStatus.Missing)
        private set
    var progress by mutableDoubleStateOf(0.0)
        private set

    // Siempre el de Gemma: las pruebas usan un archivo pequeño.
    val size: String get() = Formatter.formatShortFileSize(context, ModelFile.gemma.size)

    /** Google recomienda 8 GB en Android. Con 6 GB funciona, pero más lento. Los móviles declaran algo menos de lo que tienen. */
    val isTight get() = memory < 7_000_000_000

    init {
        when {
            memory < 5_000_000_000 -> status = ModelStatus.Unsupported
            file.exists() -> status = ModelStatus.Ready
            else -> scope.launch {
                val works = manager.getWorkInfosForUniqueWorkFlow(WORK).first()
                if (status == ModelStatus.Missing && works.any { !it.state.isFinished }) follow()
            }
        }
    }

    fun start() {
        if (status != ModelStatus.Missing && status !is ModelStatus.Failed) return
        // El motor guarda además su propia caché.
        val missing = model.size + model.size / 2 - partial.length() - folder.usableSpace
        if (missing > 0) {
            status = ModelStatus.Failed("No hay sitio. Libera ${Formatter.formatShortFileSize(context, missing)} en el móvil y prueba otra vez.")
            return
        }
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf("url" to model.url, "size" to model.size, "sha256" to model.sha256, "partial" to partial.path, "file" to file.path))
            // Son 2,6 GB: nunca con datos móviles.
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .build()
        // Nunca dos a la vez sobre el mismo archivo.
        manager.enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
        follow(request.id)
    }

    fun cancel() {
        if (status != ModelStatus.Downloading) return
        status = ModelStatus.Missing
        manager.cancelUniqueWork(WORK)
        partial.delete()
    }

    fun remove() {
        if (status != ModelStatus.Ready) return
        file.delete()
        status = ModelStatus.Missing
    }

    private fun follow(id: UUID? = null) {
        status = ModelStatus.Downloading
        progress = 0.0
        scope.launch {
            while (status == ModelStatus.Downloading || status == ModelStatus.Checking) {
                val work = manager.getWorkInfosForUniqueWorkFlow(WORK).first().lastOrNull { id == null || it.id == id }
                val done = withContext(Dispatchers.IO) { partial.length() }
                // Puede haberse cancelado mientras tanto.
                if (status != ModelStatus.Downloading && status != ModelStatus.Checking) return@launch
                when (work?.state) {
                    WorkInfo.State.SUCCEEDED -> status = ModelStatus.Ready
                    WorkInfo.State.FAILED -> status = ModelStatus.Failed("La descarga ha fallado. Prueba otra vez.")
                    WorkInfo.State.CANCELLED -> status = ModelStatus.Missing
                    else -> {
                        progress = done / model.size.toDouble()
                        status = if (done >= model.size) ModelStatus.Checking else ModelStatus.Downloading
                    }
                }
                delay(700)
            }
        }
    }

    companion object {
        private const val WORK = "modelo"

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

/** Android para cada tarea a los 10 minutos como mucho. La siguiente continúa lo que falta. */
class DownloadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    // Una tarea parada puede tardar en soltar el archivo: la siguiente espera.
    override suspend fun doWork(): Result = turn.withLock { withContext(Dispatchers.IO) { download() } }

    private fun download(): Result {
        val model = ModelFile(inputData.getString("url")!!, inputData.getLong("size", 0), inputData.getString("sha256")!!)
        val partial = File(inputData.getString("partial")!!)
        try {
            Transfer.fetch(model.url, partial, model.size) { !isStopped }
        } catch (_: IOException) {
            return Result.retry()
        } catch (_: Transfer.NotFound) {
            return Result.failure()
        }
        if (!ModelDownload.matches(partial, model)) {
            partial.delete()
            return Result.failure()
        }
        return if (!isStopped && partial.renameTo(File(inputData.getString("file")!!))) Result.success() else Result.failure()
    }

    private companion object {
        val turn = Mutex()
    }
}
