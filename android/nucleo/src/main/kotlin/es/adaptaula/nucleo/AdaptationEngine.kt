package es.adaptaula.nucleo

import es.adaptaula.nucleo.AdaptException.Reason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** Reglas pedagógicas. Lo que se puede hacer sin IA se hace sin IA, y la IA trabaja bloque a bloque. */
class AdaptationEngine(private val model: TextModel?) {
    suspend fun adapt(
        raw: String, supports: Set<Support>, course: Int, drop: Int, pictograms: Boolean = false, pages: List<String> = emptyList(),
        progress: (Double) -> Unit = {},
    ): Worksheet {
        val source = SheetParser.parse(raw)
        val reader = reader(supports, course, drop, raw)
        val context = source.paragraphs.joinToString("\n")
        val steps = source.paragraphs.size + source.questions.size + 2.0
        val blocks = mutableListOf<Block>()

        for (paragraph in source.paragraphs) {
            coroutineContext.ensureActive()
            val block = Block(BlockKind.TEXT, SheetParser.sentences(paragraph).joinToString("\n"), source = paragraph)
            blocks += if (model == null) block else attempt { block.copy(text = reading(paragraph, model, reader)) } ?: block.copy(needsReview = true)
            progress(blocks.size / steps)
        }

        for (question in source.questions) {
            coroutineContext.ensureActive()
            val block = Block(BlockKind.QUESTION, question.text, question.options, source = question.text, answerLines = if (question.options.isEmpty()) 2 else 0)
            // Si la IA cambia las cifras o la tarea dos veces, se queda el original.
            blocks += if (model == null) block else (1..2).firstNotNullOfOrNull {
                attempt { model.question(question.text, QuestionFormat.OPEN, context, reader).text }?.takeIf { SheetGuard.keepsTask(question.text, it) }
            }?.let { block.copy(text = it) } ?: block.copy(needsReview = true)
            progress(blocks.size / steps)
        }

        if (model != null && context.isNotEmpty() && listOf(Support.DYSLEXIA, Support.EASY_READ, Support.LANGUAGE).any { it in supports }) {
            attempt { model.glossary(context) }?.let { blocks.add(0, Block(BlockKind.GLOSSARY, it.joinToString("\n"))) }
        }
        if (Support.EASY_READ in supports && source.questions.isNotEmpty()) {
            val example = SolvedExample.text(blocks.filter { it.kind == BlockKind.QUESTION })
            blocks.add(firstQuestion(blocks), Block(BlockKind.EXAMPLE, example))
        }
        coroutineContext.ensureActive()
        if (Support.AUTISM in supports) blocks.add(0, plan(blocks))
        var sheet = Worksheet(source.title, course, if (model == null) 0 else drop, supports, blocks, SheetLayout.make(supports), raw, pages)
        if (pictograms) sheet = sheet.addingPictograms()
        progress(1.0)
        return sheet.copy(notes = notes(sheet), changes = summary(sheet, model != null))
    }

    // Cambios pedidos por el docente

    suspend fun propose(command: SheetCommand, sheet: Worksheet): Proposal {
        var next = sheet
        var changed = emptySet<String>()
        when (command) {
            SheetCommand.PICTOGRAMS -> {
                next = sheet.addingPictograms()
                changed = (next.blocks - sheet.blocks.toSet()).map { it.id }.toSet()
                if (changed.isEmpty()) throw AdaptException(Reason.NO_PICTOGRAMS)
            }
            SheetCommand.NO_PICTOGRAMS -> next = sheet.copy(blocks = sheet.blocks.map { it.copy(pictograms = emptyList()) })
            SheetCommand.BIGGER_TEXT -> if (sheet.layout.fontSize < 22) {
                next = sheet.copy(layout = sheet.layout.copy(fontSize = sheet.layout.fontSize + 2, lineSpacing = sheet.layout.lineSpacing + 1))
            }
            SheetCommand.MORE_SPACE -> {
                changed = sheet.blocks.filter { it.kind == BlockKind.QUESTION && it.options.isEmpty() }.map { it.id }.toSet()
                next = sheet.copy(blocks = sheet.blocks.map { if (it.id in changed) it.copy(answerLines = it.answerLines + 2) else it })
            }
            SheetCommand.STEPS -> next = sheet.copy(layout = sheet.layout.copy(numberedSteps = true, checkboxes = true))
            SheetCommand.TWO_PARTS -> {
                val questions = sheet.blocks.indices.filter { sheet.blocks[it].kind == BlockKind.QUESTION }
                if (questions.size < 2 || sheet.blocks.any { it.kind == BlockKind.PAUSE }) throw AdaptException(Reason.NOTHING_TO_CHANGE)
                val pause = Block(BlockKind.PAUSE, "Pausa. Descansa y sigue con la segunda parte.")
                next = sheet.copy(blocks = sheet.blocks.toMutableList().apply { add(questions[(questions.size + 1) / 2], pause) })
                changed = setOf(pause.id)
            }
            SheetCommand.EXAMPLE -> {
                val questions = sheet.blocks.filter { it.kind == BlockKind.QUESTION }
                if (questions.isEmpty()) throw AdaptException(Reason.NOTHING_TO_CHANGE)
                val block = Block(BlockKind.EXAMPLE, SolvedExample.text(questions))
                val others = sheet.blocks.filter { it.kind != BlockKind.EXAMPLE }.toMutableList()
                others.add(firstQuestion(others), block)
                next = sheet.copy(blocks = others)
                changed = setOf(block.id)
            }
            SheetCommand.GLOSSARY -> {
                val model = model ?: throw AdaptException(Reason.NEEDS_AI)
                val block = Block(BlockKind.GLOSSARY, model.glossary(reading(sheet).ifEmpty { sheet.original }).joinToString("\n"))
                val others = sheet.blocks.filter { it.kind != BlockKind.GLOSSARY }.toMutableList()
                others.add(if (others.firstOrNull()?.kind == BlockKind.PLAN) 1 else 0, block)
                next = sheet.copy(blocks = others)
                changed = setOf(block.id)
            }
            SheetCommand.SIMPLER ->
                return rewriteAll(sheet, command.title, "Escríbelo más fácil de leer, con palabras más conocidas.", setOf(BlockKind.TEXT, BlockKind.QUESTION))
            SheetCommand.SHORTER ->
                return rewriteAll(sheet, command.title, "Escríbelo más corto. Conserva las ideas que hacen falta para contestar las actividades.", setOf(BlockKind.TEXT))
        }
        // Si la ficha ya lleva pictogramas, las partes nuevas también.
        if (sheet.hasPictograms && (command == SheetCommand.EXAMPLE || command == SheetCommand.GLOSSARY)) next = next.addingPictograms(changed)
        if (next == sheet) throw AdaptException(Reason.NOTHING_TO_CHANGE)
        return Proposal(command.title, next, changed)
    }

    suspend fun propose(command: BlockCommand, id: String, sheet: Worksheet): Proposal {
        val block = sheet.blocks.firstOrNull { it.id == id } ?: throw AdaptException(Reason.NOTHING_TO_CHANGE)
        val context = reading(sheet)
        val reader = reader(sheet)
        val warnings = mutableListOf<String>()
        val new = if (command == BlockCommand.MORE_SPACE) {
            block.copy(answerLines = block.answerLines + 2)
        } else {
            val model = model ?: throw AdaptException(Reason.NEEDS_AI)
            when (command) {
                BlockCommand.SIMPLER -> rewrite(block, "Escríbelo más sencillo.", model, reader)
                BlockCommand.SHORTER -> rewrite(block, "Escríbelo más corto.", model, reader)
                BlockCommand.HINT -> block.copy(hint = model.hint(block.text, context))
                else -> {
                    if (command != BlockCommand.GAP) {
                        if (SheetGuard.isCalculation(block.source ?: block.text)) throw AdaptException(Reason.NOTHING_TO_CHANGE)
                        warnings += "Comprueba que solo haya una respuesta correcta."
                    }
                    val format = when (command) {
                        BlockCommand.CHOICE -> QuestionFormat.CHOICE
                        BlockCommand.TRUE_FALSE -> QuestionFormat.TRUE_FALSE
                        else -> QuestionFormat.GAP
                    }
                    val draft = model.question(block.source ?: block.text, format, context, reader)
                    block.updated { it.copy(text = draft.text, options = draft.options, answerLines = 0) }
                }
            }.copy(needsReview = false)
        }
        val next = sheet.replacing(id) { new }
        if (next == sheet) throw AdaptException(Reason.NOTHING_TO_CHANGE)
        return Proposal(command.title, next, setOf(id), warnings + warnings(sheet, next, setOf(id)))
    }

    /** Petición libre. Con un bloque elegido cambia solo ese bloque. */
    suspend fun propose(instruction: String, id: String?, sheet: Worksheet): Proposal {
        if (id == null) SheetCommand.match(instruction)?.let { return propose(it, sheet) }
        val order = "${instruction.take(300)}. Si el cambio no afecta a este texto, déjalo igual."
        return rewriteAll(sheet, instruction, order, if (id == null) setOf(BlockKind.TEXT, BlockKind.QUESTION) else BlockKind.entries.toSet(), id)
    }

    // Piezas

    private suspend fun rewriteAll(sheet: Worksheet, title: String, order: String, kinds: Set<BlockKind>, only: String? = null): Proposal {
        val model = model ?: throw AdaptException(Reason.NEEDS_AI)
        var next = sheet
        val changed = mutableSetOf<String>()
        var failure: Exception? = null
        for (block in sheet.blocks.filter { it.kind in kinds && (only == null || it.id == only) }) {
            coroutineContext.ensureActive()
            val new = try {
                rewrite(block, order, model, reader(sheet))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failure = error
                continue
            }
            if (new.text == block.text) continue
            next = next.replacing(block.id) { new.copy(needsReview = false) }
            changed += block.id
        }
        if (changed.isEmpty()) throw failure ?: AdaptException(Reason.NOTHING_TO_CHANGE)
        val warnings = warnings(sheet, next, changed) + listOfNotNull("Alguna parte se ha quedado como estaba.".takeIf { failure != null })
        return Proposal(title, next, changed, warnings)
    }

    private suspend fun rewrite(block: Block, order: String, model: TextModel, reader: Reader): Block {
        val text = model.change(block.text, order, reader).joinToString("\n")
        if (block.kind == BlockKind.QUESTION && "__" in block.text && "__" !in text) throw AdaptException(Reason.EMPTY_ANSWER)
        return block.withText(text)
    }

    /** Al bajar de curso, la IA a veces quita una fecha que hace falta en las actividades. Entonces se usa la versión que solo aclara el texto. */
    private suspend fun reading(paragraph: String, model: TextModel, reader: Reader): String {
        val text = model.reading(paragraph, reader).joinToString("\n")
        if (reader.level == null || SheetGuard.numberWarning(paragraph, text) == null) return text
        return model.reading(paragraph, Reader(reader.rules)).joinToString("\n")
    }

    private suspend fun <T> attempt(work: suspend () -> T): T? = try {
        work()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    companion object {
        private fun reader(sheet: Worksheet) = reader(sheet.supports, sheet.course, sheet.drop, sheet.original)

        fun reader(supports: Set<Support>, course: Int, drop: Int, text: String): Reader {
            val target = Course.lowered(course, drop)
            val rules = Support.entries.filter { it in supports }.map { it.rule } +
                listOfNotNull("El alumno es adolescente. El tono debe ser adulto y sobrio.".takeIf { Course.isSecondary(course) })
            if (target >= course) return Reader(rules)
            return Reader(rules, Course.all[target], Curriculum.area(text)?.let { Curriculum.contents(it, target) })
        }

        fun reading(sheet: Worksheet) = sheet.blocks.filter { it.kind == BlockKind.TEXT }.joinToString("\n") { it.text }

        /** Los problemas conservan sus cifras. Si no son del curso elegido, se dice, para que el docente las cambie. */
        private fun notes(sheet: Worksheet): List<String> {
            if (sheet.drop <= 0 || Curriculum.area(sheet.original) != Curriculum.Area.MATHS) return emptyList()
            val target = Course.lowered(sheet.course, sheet.drop)
            return sheet.blocks.filter { it.kind == BlockKind.QUESTION }.mapIndexedNotNull { index, block ->
                Curriculum.beyond(block.text, target).takeIf { it.isNotEmpty() }?.let { "La actividad ${index + 1} tiene ${listed(it)}. No es de ${Course.all[target]}." }
            }
        }

        private fun listed(items: List<String>) = if (items.size < 2) items.joinToString() else "${items.dropLast(1).joinToString()} y ${items.last()}"

        private fun firstQuestion(blocks: List<Block>) = blocks.indexOfFirst { it.kind == BlockKind.QUESTION }.let { if (it < 0) blocks.size else it }

        private fun plan(blocks: List<Block>): Block {
            val questions = blocks.count { it.kind == BlockKind.QUESTION }
            val lines = buildList {
                if (blocks.any { it.kind == BlockKind.TEXT }) add("Leer el texto.")
                if (questions > 0) add(if (questions == 1) "Hacer 1 actividad." else "Hacer $questions actividades.")
                add("Entregar la ficha. He terminado.")
            }
            return Block(BlockKind.PLAN, lines.mapIndexed { index, line -> "${index + 1}. $line" }.joinToString("\n"))
        }

        private fun warnings(before: Worksheet, after: Worksheet, ids: Set<String>) = ids.mapNotNull { id ->
            val old = before.blocks.firstOrNull { it.id == id } ?: return@mapNotNull null
            val new = after.blocks.firstOrNull { it.id == id } ?: return@mapNotNull null
            SheetGuard.numberWarning(old.text, (listOf(new.text) + new.options).joinToString(" "))
        }

        private fun summary(sheet: Worksheet, usedAI: Boolean) = buildList {
            add(if (usedAI) "Textos y enunciados más claros" else "Una idea por línea, con las palabras del original")
            if (Support.DYSLEXIA in sheet.supports) add("Letra más grande y separada")
            if (Support.ADHD in sheet.supports) add("Pasos numerados con casilla de hecho")
            if (Support.AUTISM in sheet.supports) add("Un guion con lo que hay que hacer")
            if (sheet.blocks.any { it.kind == BlockKind.GLOSSARY }) add("Palabras difíciles explicadas")
            if (sheet.blocks.any { it.kind == BlockKind.EXAMPLE }) add("Un ejemplo resuelto")
            if (sheet.hasPictograms) add("Pictogramas de las palabras más importantes")
            if (sheet.drop > 0) add("Contenido bajado a ${Course.all[Course.lowered(sheet.course, sheet.drop)]}")
        }
    }
}
