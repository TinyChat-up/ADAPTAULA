package es.adaptaula.app

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.adaptaula.nucleo.AdaptException
import es.adaptaula.nucleo.AdaptationEngine
import es.adaptaula.nucleo.Block
import es.adaptaula.nucleo.BlockCommand
import es.adaptaula.nucleo.Course
import es.adaptaula.nucleo.PictogramLibrary
import es.adaptaula.nucleo.PromptedTextModel
import es.adaptaula.nucleo.Proposal
import es.adaptaula.nucleo.ScriptedTextModel
import es.adaptaula.nucleo.SheetCommand
import es.adaptaula.nucleo.SheetParser
import es.adaptaula.nucleo.Support
import es.adaptaula.nucleo.TextModel
import es.adaptaula.nucleo.Worksheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen { HOME, REVIEW, OPTIONS, WORKING, RESULT }

class AppModel(application: Application) : AndroidViewModel(application) {
    /** Las pruebas de pantalla usan un modelo fijo: Gemma no cabe en el emulador. */
    var scripted: TextModel? by mutableStateOf(null)

    val download = ModelDownload(application, ModelFile.gemma, viewModelScope)
    val store = SheetStore(File(application.filesDir, "fichas"))
    val pdf = PdfExporter(application.assets, store::page)
    private val gemma = GemmaTextModel(application, download.file)
    private val reader = TextReader(application)
    private val preferences = application.getSharedPreferences("app", Application.MODE_PRIVATE)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var text by mutableStateOf("")
    private var pages = emptyList<String>()
    var supports by mutableStateOf(emptySet<Support>())
        private set
    var drop by mutableIntStateOf(0)
    var pictograms by mutableStateOf(false)
    var course by mutableIntStateOf(preferences.getInt(COURSE, 0).coerceIn(Course.all.indices))
        private set

    var sheet by mutableStateOf<Worksheet?>(null)
        private set
    var saved by mutableStateOf(emptyList<Worksheet>())
        private set
    var progress by mutableDoubleStateOf(0.0)
        private set
    var isReading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)

    var selected by mutableStateOf<String?>(null)
    var proposal by mutableStateOf<Proposal?>(null)
        private set
    var isThinking by mutableStateOf(false)
        private set
    private var undoStack by mutableStateOf(emptyList<Worksheet>())
    private var retry: (() -> Unit)? = null
    private var task: Job? = null

    /** La descarga se explica sola la primera vez, y nunca más. */
    var offersDownload by mutableStateOf(false)

    init {
        PictogramLibrary.load(application.assets.open("pictogramas.json").use { it.reader().readText() })
        store.clean()
        saved = store.load()
        offersDownload = download.status == ModelStatus.Missing && !preferences.getBoolean(OFFERED, false)
        preferences.edit { putBoolean(OFFERED, true) }
    }

    private val model: TextModel? get() = scripted ?: if (download.status == ModelStatus.Ready) PromptedTextModel(gemma) else null
    private val engine get() = AdaptationEngine(model)
    val hasAI get() = scripted != null || download.status == ModelStatus.Ready
    val canUndo get() = undoStack.isNotEmpty() && proposal == null && !isThinking

    fun unloadModel() = gemma.unload()

    fun removeModel() {
        gemma.unload()
        download.remove()
    }

    // Entrada

    fun start(text: String, pages: List<String> = emptyList()) {
        this.text = SheetParser.removingPersonalFields(text)
        this.pages = pages
        supports = emptySet()
        drop = 0
        pictograms = false
        screen = Screen.REVIEW
    }

    fun readImages(uris: List<Uri>) = read { reader.readImages(uris) }

    fun readPdf(uri: Uri) = read { reader.readPdf(uri) }

    private fun read(work: suspend () -> TextReader.Result) {
        isReading = true
        viewModelScope.launch {
            try {
                val result = work()
                start(result.text, withContext(Dispatchers.IO) { result.pages.map(store::addPage) })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = (error as? TextReader.Failure)?.message ?: "No se ha podido leer la ficha."
            } finally {
                isReading = false
            }
        }
    }

    // Opciones

    fun chooseCourse(index: Int) {
        course = index
        drop = minOf(drop, index)
        preferences.edit { putInt(COURSE, index) }
    }

    fun toggle(support: Support) {
        val before = supports.any { it.startsWithPictograms }
        supports = if (support in supports) supports - support else supports + support
        // Solo cuando cambia lo que toca: si el docente los quita a mano, no vuelven solos.
        val now = supports.any { it.startsWithPictograms }
        if (before != now) pictograms = now
    }

    fun next() {
        screen = Screen.OPTIONS
    }

    fun back() {
        when (screen) {
            Screen.HOME -> Unit
            Screen.REVIEW -> screen = Screen.HOME
            Screen.OPTIONS -> screen = Screen.REVIEW
            Screen.WORKING -> {
                cancelWork()
                screen = Screen.OPTIONS
            }
            Screen.RESULT -> {
                cancelWork()
                proposal = null
                screen = Screen.HOME
            }
        }
    }

    // Adaptar

    fun adapt() {
        progress = 0.0
        screen = Screen.WORKING
        task = viewModelScope.launch {
            try {
                val sheet = withContext(Dispatchers.Default) { engine.adapt(text, supports, course, drop, pictograms, pages) { progress = it } }
                open(sheet)
                persist()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = "No se ha podido adaptar la ficha. Prueba otra vez."
                screen = Screen.OPTIONS
            }
        }
    }

    fun cancelWork() {
        task?.cancel()
        task = null
        isThinking = false
    }

    fun open(sheet: Worksheet) {
        this.sheet = sheet
        undoStack = emptyList()
        proposal = null
        selected = null
        screen = Screen.RESULT
    }

    // Asistente

    fun ask(command: SheetCommand) = propose { engine, sheet -> engine.propose(command, sheet) }

    fun ask(command: BlockCommand, id: String) = propose { engine, sheet -> engine.propose(command, id, sheet) }

    fun ask(instruction: String) {
        val text = instruction.trim()
        val id = selected
        if (text.isNotEmpty()) propose { engine, sheet -> engine.propose(text, id, sheet) }
    }

    private fun propose(work: suspend (AdaptationEngine, Worksheet) -> Proposal) {
        val sheet = sheet ?: return
        if (isThinking) return
        retry = { propose(work) }
        proposal = null
        isThinking = true
        task = viewModelScope.launch {
            try {
                proposal = withContext(Dispatchers.Default) { work(engine, sheet) }
                isThinking = false
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                isThinking = false
                message = (error as? AdaptException)?.message ?: "La IA no ha podido hacer este cambio. Prueba con otras palabras."
            }
        }
    }

    fun accept() {
        val result = proposal?.result ?: return
        undoStack = undoStack + listOfNotNull(sheet)
        sheet = result
        proposal = null
        selected = null
        persist()
    }

    fun discard() {
        proposal = null
    }

    fun again() {
        retry?.invoke()
    }

    fun undo() {
        sheet = undoStack.lastOrNull() ?: return
        undoStack = undoStack.dropLast(1)
        selected = null
        persist()
    }

    // Cambios a mano

    fun edit(id: String, text: String) = change { it.replacing(id) { block -> block.withText(text).copy(needsReview = false) } }

    fun remove(id: String) {
        change { sheet -> sheet.copy(blocks = sheet.blocks.filter { it.id != id }) }
        selected = null
    }

    fun setPictograms(names: List<String>, id: String) = change { it.replacing(id) { block: Block -> block.copy(pictograms = names) } }

    fun setAttachOriginal(on: Boolean) = change { it.copy(attachOriginal = on) }

    private fun change(edit: (Worksheet) -> Worksheet) {
        val before = sheet ?: return
        if (proposal != null || isThinking) return
        val after = edit(before)
        if (after == before) return
        undoStack = undoStack + before
        sheet = after
        persist()
    }

    private fun persist() {
        val sheet = sheet ?: return
        runCatching { store.save(sheet) }.onFailure { message = "No se ha podido guardar la ficha." }
        saved = store.load()
    }

    fun delete(sheet: Worksheet) {
        store.delete(sheet)
        saved = store.load()
    }

    private companion object {
        const val COURSE = "course"
        const val OFFERED = "downloadOffered"
    }
}
