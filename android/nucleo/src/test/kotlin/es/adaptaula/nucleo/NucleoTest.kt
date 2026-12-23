package es.adaptaula.nucleo

import kotlinx.coroutines.runBlocking
import kotlin.test.*
import java.io.File

private fun loadPictograms() = PictogramLibrary.load(File("../../ios/AdaptAula/Pictogramas/pictogramas.json").readText())

private suspend fun assertReason(reason: AdaptException.Reason, work: suspend () -> Unit) {
    val error = assertFailsWith<AdaptException> { work() }
    assertEquals(reason, error.reason)
}

class ParserTest {
    @Test fun separatesTitleReadingAndQuestions() {
        val sheet = SheetParser.parse(Sample.text)
        assertEquals("La fotosíntesis", sheet.title)
        assertEquals(1, sheet.paragraphs.size)
        assertEquals(listOf("Explica con tus palabras qué es la fotosíntesis.", "Cita tres elementos necesarios.", "Razona qué ocurriría si una planta no recibiera luz."), sheet.questions.map { it.text })
    }

    @Test fun joinsLinesCutByTheScanner() {
        val sheet = SheetParser.parse("El agua\nEl agua se eva-\npora con el\ncalor.\n\n1. Explica qué es\nla evaporación.\n2) Elige:\na) Sólido\nb) Líquido")
        assertEquals(listOf("El agua se evapora con el calor."), sheet.paragraphs)
        assertEquals("Explica qué es la evaporación.", sheet.questions[0].text)
        assertEquals(listOf("Sólido", "Líquido"), sheet.questions[1].options)
    }

    @Test fun removesPersonalFields() =
        assertEquals("El nombre de la planta: rosa", SheetParser.removingPersonalFields("Nombre: Marta Ruiz\nFecha: 3/2\nNombre ________\nEl nombre de la planta: rosa"))

    @Test fun questionWithoutNumber() = assertEquals(listOf("¿Qué comen los osos?"), SheetParser.parse("Lee.\n¿Qué comen\nlos osos?").questions.map { it.text })

    @Test fun numbersThatAreNotQuestions() {
        assertTrue(SheetParser.parse("Compras\nUn kilo cuesta\n3.50 euros en la tienda.").questions.isEmpty())
        val sheet = SheetParser.parse("Restas\n24 - 7 =\n1.º de Primaria")
        assertTrue(sheet.questions.isEmpty())
        assertEquals(listOf("24 - 7 = 1.º de Primaria"), sheet.paragraphs)
    }

    @Test fun findsPersonNames() {
        assertEquals(listOf("Marta Ruiz", "José"), SheetParser.personNames("Marta Ruiz y José visitan Roma. El Imperio Romano cayó."))
    }
}

class CommandTest {
    @Test fun recognisesUsualRequests() {
        assertEquals(SheetCommand.BIGGER_TEXT, SheetCommand.match("Pon la letra más grande"))
        assertEquals(SheetCommand.SIMPLER, SheetCommand.match("hazlo más fácil"))
        assertEquals(SheetCommand.GLOSSARY, SheetCommand.match("Explica las palabras difíciles"))
        assertEquals(SheetCommand.EXAMPLE, SheetCommand.match("añade un ejemplo"))
        assertEquals(SheetCommand.PICTOGRAMS, SheetCommand.match("ponle pictogramas"))
        assertEquals(SheetCommand.NO_PICTOGRAMS, SheetCommand.match("Quita los pictogramas"))
    }

    @Test fun leavesOtherRequestsToTheModel() {
        for (text in listOf("no pongas ningún ejemplo", "quita los pasos", "cambia las plantas por animales", "haz más fácil la pregunta dos", "cambia los pictogramas")) {
            assertNull(SheetCommand.match(text), text)
        }
    }

    @Test fun warnsWhenNumbersChange() {
        assertNull(SheetGuard.numberWarning("Tengo 24 cromos y 3,5 €", "Hay 3,5 € y 24 cromos"))
        assertNotNull(SheetGuard.numberWarning("Tengo 24 cromos", "Tengo cromos"))
        assertNotNull(SheetGuard.numberWarning("Tengo cromos", "Tengo 5 cromos"))
    }
}

class EngineTest {
    private val engine = AdaptationEngine(ScriptedTextModel())

    @BeforeTest fun setUp() = loadPictograms()

    private suspend fun sheet(vararg supports: Support, model: TextModel? = ScriptedTextModel(), text: String = Sample.text) =
        AdaptationEngine(model).adapt(text, supports.toSet(), 4, 1)

    @Test fun combinesSupports() = runBlocking {
        val sheet = sheet(Support.DYSLEXIA, Support.ADHD, Support.AUTISM, Support.EASY_READ)
        assertEquals("PLAN GLOSSARY TEXT EXAMPLE QUESTION QUESTION QUESTION", sheet.blocks.joinToString(" ") { it.kind.name })
        assertTrue(sheet.layout.checkboxes)
        assertTrue(sheet.layout.tracking > 0)
    }

    @Test fun worksWithoutAI() = runBlocking {
        val sheet = sheet(Support.ADHD, model = null)
        assertEquals(0, sheet.drop, "Sin IA no se puede bajar el nivel")
        assertFalse(sheet.hasUnreadBlocks)
        assertEquals(3, sheet.blocks[0].text.lines().size)
    }

    @Test fun keepsOriginalWhenAIFails() = runBlocking {
        val sheet = sheet(Support.ADHD, model = object : EchoModel() {
            override suspend fun reading(text: String, reader: Reader): List<String> = throw AdaptException(AdaptException.Reason.EMPTY_ANSWER)
            override suspend fun question(text: String, format: QuestionFormat, context: String, reader: Reader): QuestionDraft = throw IllegalStateException()
        })
        assertTrue(sheet.blocks.all { it.needsReview })
        assertEquals("Razona qué ocurriría si una planta no recibiera luz.", sheet.blocks.last().text)
    }

    @Test fun keepsOriginalWhenAIChangesANumber() = runBlocking {
        val sheet = sheet(Support.ADHD, text = "Problemas\n\n1. Ana tiene 24 cromos y pierde 7. ¿Cuántos le quedan?", model = object : EchoModel() {
            override suspend fun question(text: String, format: QuestionFormat, context: String, reader: Reader) = QuestionDraft("Ana tiene 20 cromos y pierde 7. ¿Cuántos quedan?")
        })
        assertEquals("Ana tiene 24 cromos y pierde 7. ¿Cuántos le quedan?", sheet.blocks[0].text)
        assertTrue(sheet.blocks[0].needsReview)
    }

    @Test fun blockChangeTouchesOnlyThatBlock() = runBlocking {
        val sheet = sheet(Support.ADHD)
        val id = sheet.blocks[1].id
        val proposal = engine.propose(BlockCommand.CHOICE, id, sheet)
        assertEquals(setOf(id), proposal.changed)
        assertEquals(3, proposal.result.blocks[1].options.size)
        assertEquals(0, proposal.result.blocks[1].answerLines)
        assertEquals(sheet.blocks - sheet.blocks[1], proposal.result.blocks - proposal.result.blocks[1])
    }

    @Test fun twoPartsAddsOnePause() = runBlocking {
        val result = engine.propose(SheetCommand.TWO_PARTS, sheet(Support.ADHD)).result
        assertEquals("TEXT QUESTION QUESTION PAUSE QUESTION", result.blocks.joinToString(" ") { it.kind.name })
        assertReason(AdaptException.Reason.NOTHING_TO_CHANGE) { engine.propose(SheetCommand.TWO_PARTS, result) }
    }

    @Test fun freeRequestNeedsAI() = runBlocking {
        val sheet = sheet(Support.ADHD, model = null)
        assertReason(AdaptException.Reason.NEEDS_AI) { AdaptationEngine(null).propose("cambia las plantas por animales", null, sheet) }
    }

    @Test fun secondaryKeepsAdultTone() {
        val reader = AdaptationEngine.reader(emptySet(), 7, 3, "")
        assertTrue(reader.rules.any { "adolescente" in it })
        assertEquals("5.º de Primaria", reader.level)
    }

    @Test fun everyCommandWithoutAIChangesSomething() = runBlocking {
        val sheet = AdaptationEngine(null).adapt(Sample.text, emptySet(), 4, 0)
        for (command in SheetCommand.available(sheet, hasAI = false)) assertNotEquals(sheet, AdaptationEngine(null).propose(command, sheet).result, command.name)
    }
}

class PictogramTest {
    @BeforeTest fun setUp() = loadPictograms()

    @Test fun eachWordHasOnePictogramAndEachPictogramItsImage() {
        assertTrue(PictogramLibrary.all.size > 300)
        val words = PictogramLibrary.all.flatMap { it.words }
        assertEquals(words.size, words.toSet().size)
        for (picto in PictogramLibrary.all) assertTrue(File("../../ios/AdaptAula/Pictogramas/${picto.file}.png").exists(), picto.name)
    }

    @Test fun findsWordsInOrderAndDoesNotGuess() {
        assertEquals(listOf("leer", "perro", "beber", "agua", "correr"), PictogramLibrary.matches("Lee el texto. Los perros beben agua. El perro corre."))
        assertEquals(emptyList(), PictogramLibrary.matches("Una democracia necesita leyes."))
        assertFalse("hojas" in PictogramLibrary.matches("Escribe en dos hojas."))
        assertTrue("hojas" in PictogramLibrary.matches("Las hojas de la planta"))
    }

    @Test fun pictogramsFollowTheText() {
        assertEquals(listOf("sol", "gato"), PictogramLibrary.updated(listOf("perro", "sol"), "El perro come pan", "El gato come pan"))
        assertEquals(emptyList(), PictogramLibrary.updated(emptyList(), "El perro", "El gato"), "Si no había, no se añaden")
    }

    @Test fun addAndRemoveWithoutAI() = runBlocking {
        val engine = AdaptationEngine(null)
        val sheet = engine.adapt(Sample.text, setOf(Support.ADHD), 4, 0)
        assertFalse(sheet.hasPictograms)
        val added = engine.propose(SheetCommand.PICTOGRAMS, sheet)
        assertTrue(added.result.hasPictograms && added.changed.isNotEmpty())
        assertEquals(sheet, engine.propose(SheetCommand.NO_PICTOGRAMS, added.result).result)
    }

    @Test fun instructionsGoFirst() {
        assertEquals("rodear", Block(BlockKind.QUESTION, "Con el agua y el sol, rodea la planta.").suggestedPictograms.first())
        assertEquals(listOf("marcar"), Block(BlockKind.QUESTION, "¿Qué beben los perros?", listOf("Agua", "Pan")).actions)
        assertEquals(listOf("escribir"), Block(BlockKind.QUESTION, "¿Qué beben los perros?", answerLines = 2).actions)
        assertEquals(emptyList(), Block(BlockKind.TEXT, "Lee y escribe.").actions)
    }

    @Test fun instructionPictogramFollowsTheFormat() = runBlocking {
        val engine = AdaptationEngine(ScriptedTextModel())
        val sheet = engine.adapt(Sample.text, emptySet(), 4, 0, pictograms = true)
        val id = sheet.blocks[2].id
        assertEquals("escribir", sheet.blocks[2].pictograms.first())
        assertEquals("marcar", engine.propose(BlockCommand.CHOICE, id, sheet).result.blocks[2].pictograms.first())
        assertEquals("completar", engine.propose(BlockCommand.GAP, id, sheet).result.blocks[2].pictograms.first())
    }

    @Test fun agendaShowsTheStepsInOrder() = runBlocking {
        val sheet = AdaptationEngine(null).adapt(Sample.text, setOf(Support.AUTISM), 4, 0, pictograms = true)
        assertEquals(BlockKind.PLAN, sheet.blocks[0].kind)
        assertEquals(listOf("leer", "contestar", "escribir", "pensar", "terminado"), sheet.blocks[0].pictograms)
    }
}

class CurriculumTest {
    private val farm = "Problemas\n\n1. En una granja hay 24 gallinas y el triple de conejos. Se venden 15 conejos. ¿Cuántos animales quedan?\n2. Una casa cuesta 12.500 euros y otra 3,5 veces más. Calcula el precio."

    @BeforeTest fun setUp() = loadPictograms()

    @Test fun recognisesTheArea() {
        assertEquals(Curriculum.Area.MATHS, Curriculum.area(farm))
        assertEquals(Curriculum.Area.ENVIRONMENT, Curriculum.area(Sample.text))
        assertEquals(Curriculum.Area.LANGUAGE, Curriculum.area("Rodea los sustantivos y subraya los verbos de cada oración."))
        assertNull(Curriculum.area("Lee el cuento."))
    }

    @Test fun findsMathsBeyondTheCourse() {
        assertEquals(listOf("multiplicar o dividir"), Curriculum.beyond("Hay el triple de conejos.", 1))
        assertEquals(emptyList(), Curriculum.beyond("Hay el triple de conejos.", 2))
        assertEquals(listOf("números mayores que 9999", "decimales"), Curriculum.beyond("Cuesta 12.500 euros y pesa 3,5 kilos.", 3))
        assertEquals(listOf("horas con minutos"), Curriculum.beyond("Sale a las 9:35.", 0))
        assertEquals(emptyList(), Curriculum.beyond("Sale a las 9:30 y hay 24 niños.", 0))
        assertEquals(emptyList(), Curriculum.beyond("El 25 % de 80.000", 5))
    }

    @Test fun loweringTellsTheModelTheContentsAndWarnsTheTeacher() = runBlocking {
        val reader = AdaptationEngine.reader(emptySet(), 5, 2, farm)
        assertEquals("4.º de Primaria", reader.level)
        assertEquals(Curriculum.contents(Curriculum.Area.MATHS, 2), reader.contents)
        assertNull(AdaptationEngine.reader(emptySet(), 5, 0, farm).level)
        val sheet = AdaptationEngine(ScriptedTextModel()).adapt(farm, emptySet(), 5, 2)
        assertEquals(listOf("La actividad 2 tiene números mayores que 9999 y decimales. No es de 4.º de Primaria."), sheet.notes)
    }

    @Test fun loweringNeverLosesADate() = runBlocking {
        val sheet = AdaptationEngine(object : EchoModel() {
            override suspend fun reading(text: String, reader: Reader) = listOf(if (reader.level == null) "El Imperio romano acabó en el año 476." else "El Imperio romano acabó.")
        }).adapt("Roma\n\nEl Imperio romano cayó en el año 476.\n\n1. ¿Cuándo cayó?", emptySet(), 6, 2)
        assertEquals("El Imperio romano acabó en el año 476.", sheet.blocks[0].text)
    }
}

class PromptTest {
    @BeforeTest fun setUp() = loadPictograms()

    private fun model(answer: String) = PromptedTextModel { answer }

    @Test fun cleansWhatTheModelAdds() =
        assertEquals(listOf("El agua hierve a ___ grados.", "Otra frase."), PromptedTextModel.clean("**NUEVO:** El agua hierve a \\_\\_\\_ grados.\n\n- Otra frase."))

    @Test fun choiceNeedsThreeDifferentOptions() = runBlocking {
        val good = model("¿Qué beben?\na) Agua.\nb) Leche.\nc) Zumo.").question("Di qué beben.", QuestionFormat.CHOICE, "", Reader())
        assertEquals(setOf("Agua.", "Leche.", "Zumo."), good.options.toSet())
        for (bad in listOf("¿Qué beben?\nAgua.\nLeche.", "¿Qué beben?\nAgua.\nAgua.\nLeche.", "Lo siento, no puedo.")) {
            assertReason(AdaptException.Reason.EMPTY_ANSWER) { model(bad).question("Di qué beben.", QuestionFormat.CHOICE, "", Reader()) }
        }
    }

    @Test fun glossaryKeepsOnlyWordsOfTheTextThatAreExplained() = runBlocking {
        assertEquals(
            listOf("Raíces: parte que está bajo tierra."),
            model("raíces: parte que está bajo tierra.\nvolcán: montaña.\nhojas: son las hojas.").glossary("Las raíces y las hojas"),
        )
    }

    @Test fun taskMustStayTheSame() {
        assertFalse(SheetGuard.keepsTask("Rodea los nombres propios.", "Identifica los nombres propios."))
        assertFalse(SheetGuard.keepsTask("Hierve a ___ grados.", "¿Cuándo hierve?"))
        assertFalse(SheetGuard.keepsTask("Explica qué es.", "Es un proceso. ".repeat(8)))
        assertTrue(SheetGuard.keepsTask("Une con flechas cada animal con su grupo.", "Conecta cada animal con su grupo."))
        // Respuestas reales de Gemma.
        assertFalse(SheetGuard.keepsTask("Cita tres elementos necesarios.", "Nombra tres cosas importantes."))
        assertTrue(SheetGuard.keepsTask("Cita tres elementos necesarios.", "Nombra tres cosas que son necesarias."))
        assertFalse(SheetGuard.keepsTask("Escribe una oración con un sustantivo común y otro propio.", "Escribe una frase con un nombre de cosa y un nombre de persona."))
        assertTrue(SheetGuard.keepsTask("Razona qué ocurriría si una planta no recibiera luz.", "¿Qué pasa si una planta no tiene luz?"))
        assertTrue(SheetGuard.keepsTask("Explica con tus palabras qué es la fotosíntesis.", "¿Qué es la fotosíntesis?"))
        assertTrue(SheetGuard.keepsTask("¿Cuántos son en total?", "¿Cuántos hay en total?"))
    }

    @Test fun exampleNeverUsesThePupilsActivity() {
        assertTrue(SolvedExample.text(listOf(Block(BlockKind.QUESTION, "Rodea los animales."))).startsWith("Rodea los colores"))
        assertTrue("5 + 2 = 7" in SolvedExample.text(listOf(Block(BlockKind.QUESTION, "Tengo 9 y pierdo 3. ¿Cuántos quedan?"))))
    }

    @Test fun noAnswersFromTheAIInCalculations() {
        val commands = BlockCommand.available(Block(BlockKind.QUESTION, "Tengo 9 cromos. ¿Cuántos quedan si pierdo 3?"))
        assertFalse(BlockCommand.CHOICE in commands || BlockCommand.TRUE_FALSE in commands)
    }

    /** Las dos apps tienen que pedir lo mismo a Gemma: cada frase de estas peticiones está también en la app de iPhone. */
    @Test fun promptsAreTheSameAsOnIPhone() {
        // Los datos que cambian se escriben distinto en Swift, \(dato), y en Kotlin, ${dato}.
        val data = Regex("\\\\\\([^)]*\\)|\\$\\{[^}]*\\}|\\$\\w+")
        fun long(path: String) = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"").findAll(File(path).readText()).map { it.groupValues[1] }
            .map { it.replace(data, "…") }.filter { it.length > 40 && !it.startsWith("^") }.toSet()
        val kotlin = long("src/main/kotlin/es/adaptaula/nucleo/PromptedTextModel.kt")
        val swift = long("../../ios/AdaptAula/AI/PromptedTextModel.swift")
        assertTrue(kotlin.size > 12)
        assertEquals(swift, kotlin)
    }
}

/** Repite el texto, salvo en lo que cambia cada prueba. */
private open class EchoModel : TextModel {
    override suspend fun reading(text: String, reader: Reader) = listOf(text)
    override suspend fun question(text: String, format: QuestionFormat, context: String, reader: Reader) = QuestionDraft(text)
    override suspend fun change(text: String, order: String, reader: Reader) = listOf(text)
    override suspend fun hint(question: String, context: String) = ""
    override suspend fun glossary(text: String) = emptyList<String>()
}
