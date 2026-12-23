package es.adaptaula.app

import android.content.Context
import androidx.core.content.edit
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import es.adaptaula.nucleo.ModelRequest
import es.adaptaula.nucleo.TextGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

/** Gemma 4 dentro del móvil, con el motor LiteRT-LM de Google. No hay red, clave ni coste. */
class GemmaTextModel(private val context: Context, private val file: File) : TextGenerator {
    // El motor solo admite una conversación a la vez.
    private val turn = Mutex()
    private var engine: Engine? = null

    override suspend fun answer(request: ModelRequest): String = turn.withLock {
        withContext(Dispatchers.IO) {
            // Una conversación por petición: el contexto es pequeño y así una ficha larga no lo llena.
            // La semilla cambia para que «Otra vez» no repita la misma respuesta.
            val config = ConversationConfig(
                systemInstruction = Contents.of(request.role),
                initialMessages = request.examples.flatMap { listOf(Message.user(it.question), Message.model(it.answer)) },
                samplerConfig = SamplerConfig(topK = 64, topP = 0.95, temperature = 0.3, seed = Random.nextInt(1, Int.MAX_VALUE)),
                thinkingConfig = ThinkingConfig(enableThinking = false),
            )
            loaded().createConversation(config).use { conversation ->
                buildString { conversation.sendMessageStream(request.prompt, maxOutputToken = 1024).collect { append(it.toString()) } }
            }
        }
    }

    /** Libera más de 1 GB. La siguiente petición vuelve a cargar el modelo. */
    fun unload() {
        if (!turn.tryLock()) return
        try {
            engine?.close()
            engine = null
        } finally {
            turn.unlock()
        }
    }

    private fun loaded(): Engine {
        engine?.let { return it }
        // Si la app se cerró mientras cargaba en la gráfica, el móvil no puede con ella: se usa el procesador.
        val preferences = context.getSharedPreferences("gemma", Context.MODE_PRIVATE)
        if (!preferences.getBoolean(LOADING, false)) {
            preferences.edit(commit = true) { putBoolean(LOADING, true) }
            runCatching { start(Backend.GPU()) }.onSuccess {
                preferences.edit { putBoolean(LOADING, false) }
                engine = it
                return it
            }
        }
        return start(Backend.CPU()).also { engine = it }
    }

    private fun start(backend: Backend): Engine {
        val engine = Engine(EngineConfig(file.path, backend, maxNumTokens = 4096, cacheDir = context.cacheDir.path))
        try {
            engine.initialize()
        } catch (error: Throwable) {
            runCatching { engine.close() }
            throw error
        }
        return engine
    }

    private companion object {
        const val LOADING = "loadingOnGPU"
    }
}
