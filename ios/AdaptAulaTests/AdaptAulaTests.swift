import PDFKit
import XCTest
@testable import AdaptAula

final class ParserTests: XCTestCase {
    func testSeparatesTitleReadingAndQuestions() {
        let sheet = SheetParser.parse(Sample.text)
        XCTAssertEqual(sheet.title, "La fotosíntesis")
        XCTAssertEqual(sheet.paragraphs.count, 1)
        XCTAssertEqual(sheet.questions.map(\.text), ["Explica con tus palabras qué es la fotosíntesis.", "Cita tres elementos necesarios.", "Razona qué ocurriría si una planta no recibiera luz."])
    }

    func testJoinsLinesCutByTheScanner() {
        let sheet = SheetParser.parse("El agua\nEl agua se eva-\npora con el\ncalor.\n\n1. Explica qué es\nla evaporación.\n2) Elige:\na) Sólido\nb) Líquido")
        XCTAssertEqual(sheet.paragraphs, ["El agua se evapora con el calor."])
        XCTAssertEqual(sheet.questions[0].text, "Explica qué es la evaporación.")
        XCTAssertEqual(sheet.questions[1].options, ["Sólido", "Líquido"])
    }

    func testRemovesPersonalFields() {
        let text = SheetParser.removingPersonalFields("Nombre: Marta Ruiz\nFecha: 3/2\nNombre ________\nEl nombre de la planta: rosa")
        XCTAssertEqual(text, "El nombre de la planta: rosa")
    }

    func testQuestionWithoutNumber() {
        XCTAssertEqual(SheetParser.parse("Lee.\n¿Qué comen\nlos osos?").questions.map(\.text), ["¿Qué comen los osos?"])
    }

    func testDecimalAtLineStartIsNotAQuestion() {
        XCTAssertTrue(SheetParser.parse("Compras\nUn kilo cuesta\n3.50 euros en la tienda.").questions.isEmpty)
    }

    func testOperationsAndCoursesAreNotNumberedQuestions() {
        let sheet = SheetParser.parse("Restas\n24 - 7 =\n1.º de Primaria")
        XCTAssertTrue(sheet.questions.isEmpty)
        XCTAssertEqual(sheet.paragraphs, ["24 - 7 = 1.º de Primaria"])
    }

    func testKeepsParagraphGapsFromTheScan() {
        let lines: [(String, CGRect)] = [("Uno", CGRect(x: 0, y: 0.9, width: 1, height: 0.02)), ("dos", CGRect(x: 0, y: 0.875, width: 1, height: 0.02)), ("Tres", CGRect(x: 0, y: 0.8, width: 1, height: 0.02))]
        XCTAssertEqual(TextReader.layOut(lines), "Uno\ndos\n\nTres")
    }
}

final class CommandTests: XCTestCase {
    func testRecognisesUsualRequests() {
        XCTAssertEqual(SheetCommand.match("Pon la letra más grande"), .biggerText)
        XCTAssertEqual(SheetCommand.match("hazlo más fácil"), .simpler)
        XCTAssertEqual(SheetCommand.match("Explica las palabras difíciles"), .glossary)
        XCTAssertEqual(SheetCommand.match("añade un ejemplo"), .example)
    }

    func testLeavesOtherRequestsToTheModel() {
        XCTAssertNil(SheetCommand.match("no pongas ningún ejemplo"))
        XCTAssertNil(SheetCommand.match("quita los pasos"))
        XCTAssertNil(SheetCommand.match("cambia las plantas por animales"))
        XCTAssertNil(SheetCommand.match("haz más fácil la pregunta dos"))
    }

    func testWarnsWhenNumbersChange() {
        XCTAssertNil(SheetGuard.numberWarning(from: "Tengo 24 cromos y 3,5 €", to: "Hay 3,5 € y 24 cromos"))
        XCTAssertNotNil(SheetGuard.numberWarning(from: "Tengo 24 cromos", to: "Tengo cromos"))
        XCTAssertNotNil(SheetGuard.numberWarning(from: "Tengo cromos", to: "Tengo 5 cromos"))
    }
}

final class EngineTests: XCTestCase {
    private let engine = AdaptationEngine(model: ScriptedTextModel())

    private func sheet(_ supports: Set<Support>, model: (any TextModel)? = ScriptedTextModel(), text: String = Sample.text) async throws -> Worksheet {
        try await AdaptationEngine(model: model).adapt(text, supports: supports, course: 4, drop: 1)
    }

    func testCombinesSupports() async throws {
        let sheet = try await sheet([.dyslexia, .adhd, .autism, .easyRead])
        XCTAssertEqual(sheet.blocks.map(\.kind), [.plan, .glossary, .text, .example, .question, .question, .question])
        XCTAssertTrue(sheet.layout.checkboxes)
        XCTAssertGreaterThan(sheet.layout.tracking, 0)
    }

    func testWorksWithoutAI() async throws {
        let sheet = try await sheet([.adhd], model: nil)
        XCTAssertEqual(sheet.drop, 0, "Sin IA no se puede bajar el nivel")
        XCTAssertFalse(sheet.hasUnreadBlocks)
        XCTAssertEqual(sheet.blocks[0].text.components(separatedBy: "\n").count, 3)
    }

    func testKeepsOriginalWhenAIFails() async throws {
        let sheet = try await sheet([.adhd], model: FailingModel())
        XCTAssertTrue(sheet.blocks.allSatisfy(\.needsReview))
        XCTAssertEqual(sheet.blocks.last?.text, "Razona qué ocurriría si una planta no recibiera luz.")
    }

    func testKeepsOriginalWhenAIChangesANumber() async throws {
        let sheet = try await sheet([.adhd], model: WrongNumberModel(), text: "Problemas\n\n1. Ana tiene 24 cromos y pierde 7. ¿Cuántos le quedan?")
        XCTAssertEqual(sheet.blocks[0].text, "Ana tiene 24 cromos y pierde 7. ¿Cuántos le quedan?")
        XCTAssertTrue(sheet.blocks[0].needsReview)
    }

    func testBlockChangeTouchesOnlyThatBlock() async throws {
        let sheet = try await sheet([.adhd])
        let id = sheet.blocks[1].id
        let proposal = try await engine.propose(.choice, on: id, in: sheet)
        XCTAssertEqual(proposal.changed, [id])
        XCTAssertEqual(proposal.result.blocks[1].options.count, 3)
        XCTAssertEqual(proposal.result.blocks[1].answerLines, 0)
        XCTAssertEqual(proposal.result.blocks[0], sheet.blocks[0])
        XCTAssertEqual(proposal.result.blocks[2], sheet.blocks[2])
    }

    func testTwoPartsAddsOnePause() async throws {
        let sheet = try await sheet([.adhd])
        let result = try await engine.propose(.twoParts, on: sheet).result
        XCTAssertEqual(result.blocks.map(\.kind), [.text, .question, .question, .pause, .question])
        do {
            _ = try await engine.propose(.twoParts, on: result)
            XCTFail("No debe añadir otra pausa")
        } catch AdaptError.nothingToChange {}
    }

    func testFreeRequestNeedsAI() async throws {
        let sheet = try await sheet([.adhd], model: nil)
        do {
            _ = try await AdaptationEngine(model: nil).propose(instruction: "cambia las plantas por animales", on: nil, in: sheet)
            XCTFail("Debe pedir IA")
        } catch AdaptError.needsAI {}
    }

    func testSecondaryKeepsAdultTone() {
        let reader = AdaptationEngine.reader(supports: [], course: 7, drop: 3, text: "")
        XCTAssertTrue(reader.rules.contains { $0.contains("adolescente") })
        XCTAssertEqual(reader.level, "5.º de Primaria")
    }
}

final class PictogramTests: XCTestCase {
    func testEveryPictogramHasItsImageAndEachWordHasOnePictogram() {
        XCTAssertGreaterThan(PictogramLibrary.all.count, 300)
        for picto in PictogramLibrary.all {
            XCTAssertNotNil(PictogramLibrary.url(picto).flatMap { UIImage(contentsOfFile: $0.path) }, picto.name)
        }
        let words = PictogramLibrary.all.flatMap(\.words)
        XCTAssertEqual(words.count, Set(words).count)
    }

    func testFindsWordsInOrderAndDoesNotGuess() {
        XCTAssertEqual(PictogramLibrary.matches(in: "Lee el texto. Los perros beben agua. El perro corre."), ["leer", "perro", "beber", "agua", "correr"])
        XCTAssertEqual(PictogramLibrary.matches(in: "Una democracia necesita leyes."), [])
    }

    func testAmbiguousWordsNeedContext() {
        XCTAssertFalse(PictogramLibrary.matches(in: "Escribe en dos hojas.").contains("hojas"))
        XCTAssertTrue(PictogramLibrary.matches(in: "Las hojas de la planta").contains("hojas"))
    }

    func testPictogramsFollowTheText() {
        XCTAssertEqual(PictogramLibrary.updated(["perro", "sol"], from: "El perro come pan", to: "El gato come pan"), ["sol", "gato"])
        XCTAssertEqual(PictogramLibrary.updated([], from: "El perro", to: "El gato"), [], "Si no había, no se añaden")
    }

    func testAddAndRemoveWithoutAI() async throws {
        let engine = AdaptationEngine(model: nil)
        let sheet = try await engine.adapt(Sample.text, supports: [.adhd], course: 4, drop: 0)
        XCTAssertFalse(sheet.hasPictograms)
        let added = try await engine.propose(.pictograms, on: sheet)
        XCTAssertTrue(added.result.hasPictograms)
        XCTAssertFalse(added.changed.isEmpty)
        let removed = try await engine.propose(.noPictograms, on: added.result)
        XCTAssertEqual(removed.result, sheet)
    }

    func testInstructionsGoFirst() {
        var block = Block(kind: .question, text: "Con el agua y el sol, rodea la planta.", answerLines: 0)
        XCTAssertEqual(block.suggestedPictograms.first, "rodear")
        block = Block(kind: .question, text: "¿Qué beben los perros?", options: ["Agua", "Pan"])
        XCTAssertEqual(block.actions, ["marcar"], "Si no lo dice el enunciado, se sabe por el tipo de respuesta")
        XCTAssertEqual(Block(kind: .question, text: "¿Qué beben los perros?", answerLines: 2).actions, ["escribir"])
        XCTAssertEqual(Block(kind: .text, text: "Lee y escribe.").actions, [])
    }

    func testInstructionPictogramFollowsTheFormat() async throws {
        let engine = AdaptationEngine(model: ScriptedTextModel())
        let sheet = try await engine.adapt(Sample.text, supports: [], course: 4, drop: 0, pictograms: true)
        let id = sheet.blocks[2].id
        XCTAssertEqual(sheet.blocks[2].pictograms.first, "escribir")
        let choice = try await engine.propose(.choice, on: id, in: sheet).result
        XCTAssertEqual(choice.blocks[2].pictograms.first, "marcar")
        let gap = try await engine.propose(.gap, on: id, in: sheet).result
        XCTAssertEqual(gap.blocks[2].pictograms.first, "completar")
    }

    func testAgendaShowsTheStepsInOrder() async throws {
        let sheet = try await AdaptationEngine(model: nil).adapt(Sample.text, supports: [.autism], course: 4, drop: 0, pictograms: true)
        XCTAssertEqual(sheet.blocks[0].kind, .plan)
        XCTAssertEqual(sheet.blocks[0].pictograms, ["leer", "contestar", "escribir", "pensar", "terminado"])
    }

    @MainActor
    func testPictogramsStartOnOnlyWhereTheyHelpByDefault() {
        let app = AppModel(store: SheetStore(folder: FileManager.default.temporaryDirectory.appending(path: UUID().uuidString))) { nil }
        app.supports = [.adhd]
        XCTAssertFalse(app.pictograms)
        app.supports.insert(.autism)
        XCTAssertTrue(app.pictograms)
        app.pictograms = false
        app.supports.insert(.easyRead)
        XCTAssertFalse(app.pictograms, "Si el docente los quita, no vuelven solos")
    }

    func testUnderstandsPictogramRequests() {
        XCTAssertEqual(SheetCommand.match("ponle pictogramas"), .pictograms)
        XCTAssertEqual(SheetCommand.match("Quita los pictogramas"), .noPictograms)
        XCTAssertNil(SheetCommand.match("cambia los pictogramas"))
    }
}

final class CurriculumTests: XCTestCase {
    private let farm = "Problemas\n\n1. En una granja hay 24 gallinas y el triple de conejos. Se venden 15 conejos. ¿Cuántos animales quedan?\n2. Una casa cuesta 12.500 euros y otra 3,5 veces más. Calcula el precio."

    func testRecognisesTheArea() {
        XCTAssertEqual(Curriculum.area(of: farm), .maths)
        XCTAssertEqual(Curriculum.area(of: Sample.text), .environment)
        XCTAssertEqual(Curriculum.area(of: "Rodea los sustantivos y subraya los verbos de cada oración."), .language)
        XCTAssertNil(Curriculum.area(of: "Lee el cuento."))
    }

    func testContentsGoByCycle() {
        XCTAssertEqual(Curriculum.contents(of: .maths, course: 2), Curriculum.contents(of: .maths, course: 3))
        XCTAssertNotEqual(Curriculum.contents(of: .maths, course: 1), Curriculum.contents(of: .maths, course: 2))
        XCTAssertNil(Curriculum.contents(of: .maths, course: 6))
    }

    func testFindsMathsBeyondTheCourse() {
        XCTAssertEqual(Curriculum.beyond("Hay el triple de conejos.", course: 1), ["multiplicar o dividir"])
        XCTAssertEqual(Curriculum.beyond("Hay el triple de conejos.", course: 2), [])
        XCTAssertEqual(Curriculum.beyond("Cuesta 12.500 euros y pesa 3,5 kilos.", course: 3), ["números mayores que 9999", "decimales"])
        XCTAssertEqual(Curriculum.beyond("Sale a las 9:35.", course: 0), ["horas con minutos"])
        XCTAssertEqual(Curriculum.beyond("Sale a las 9:30 y hay 24 niños.", course: 0), [])
        XCTAssertEqual(Curriculum.beyond("El 25 % de 80.000", course: 5), [])
    }

    func testLoweringTellsTheModelTheContentsAndWarnsTheTeacher() async throws {
        let reader = AdaptationEngine.reader(supports: [], course: 5, drop: 2, text: farm)
        XCTAssertEqual(reader.level, "4.º de Primaria")
        XCTAssertEqual(reader.contents, Curriculum.contents(of: .maths, course: 3))
        XCTAssertNil(AdaptationEngine.reader(supports: [], course: 5, drop: 0, text: farm).level)
        let sheet = try await AdaptationEngine(model: ScriptedTextModel()).adapt(farm, supports: [], course: 5, drop: 2)
        XCTAssertEqual(sheet.notes, ["La actividad 2 tiene números mayores que 9999 y decimales. No es de 4.º de Primaria."])
    }

    func testLoweringNeverLosesADate() async throws {
        let text = "Roma\n\nEl Imperio romano cayó en el año 476.\n\n1. ¿Cuándo cayó?"
        let sheet = try await AdaptationEngine(model: ForgetfulModel()).adapt(text, supports: [], course: 6, drop: 2)
        XCTAssertEqual(sheet.blocks[0].text, "El Imperio romano acabó en el año 476.")
    }
}

final class PromptTests: XCTestCase {
    private func model(_ answer: String) -> PromptedTextModel { PromptedTextModel(generator: FixedGenerator(text: answer)) }

    func testCleansWhatTheModelAdds() {
        XCTAssertEqual(PromptedTextModel.clean("**NUEVO:** El agua hierve a \\_\\_\\_ grados.\n\n- Otra frase."), ["El agua hierve a ___ grados.", "Otra frase."])
    }

    func testChoiceNeedsThreeDifferentOptions() async throws {
        let good = try await model("¿Qué beben?\na) Agua.\nb) Leche.\nc) Zumo.").question("Di qué beben.", format: .choice, context: "", for: Reader())
        XCTAssertEqual(Set(good.options), ["Agua.", "Leche.", "Zumo."])
        for bad in ["¿Qué beben?\nAgua.\nLeche.", "¿Qué beben?\nAgua.\nAgua.\nLeche.", "Lo siento, no puedo."] {
            do {
                _ = try await model(bad).question("Di qué beben.", format: .choice, context: "", for: Reader())
                XCTFail(bad)
            } catch AdaptError.emptyAnswer {}
        }
    }

    func testGlossaryKeepsOnlyWordsOfTheTextThatAreExplained() async throws {
        let terms = try await model("raíces: parte que está bajo tierra.\nvolcán: montaña.\nhojas: son las hojas.").glossary(for: "Las raíces y las hojas")
        XCTAssertEqual(terms, ["Raíces: parte que está bajo tierra."])
    }

    func testTaskMustStayTheSame() {
        XCTAssertTrue(SheetGuard.keepsTask(from: "Une con flechas cada animal con su grupo.", to: "Conecta cada animal con su grupo."))
        XCTAssertFalse(SheetGuard.keepsTask(from: "Rodea los nombres propios.", to: "Identifica los nombres propios."))
        XCTAssertFalse(SheetGuard.keepsTask(from: "Hierve a ___ grados.", to: "¿Cuándo hierve?"))
        // Respuestas reales de Gemma.
        XCTAssertFalse(SheetGuard.keepsTask(from: "Cita tres elementos necesarios.", to: "Nombra tres cosas importantes."))
        XCTAssertTrue(SheetGuard.keepsTask(from: "Cita tres elementos necesarios.", to: "Nombra tres cosas que son necesarias."))
        XCTAssertFalse(SheetGuard.keepsTask(from: "Escribe una oración con un sustantivo común y otro propio.", to: "Escribe una frase con un nombre de cosa y un nombre de persona."))
        XCTAssertTrue(SheetGuard.keepsTask(from: "Razona qué ocurriría si una planta no recibiera luz.", to: "¿Qué pasa si una planta no tiene luz?"))
        XCTAssertTrue(SheetGuard.keepsTask(from: "Explica con tus palabras qué es la fotosíntesis.", to: "¿Qué es la fotosíntesis?"))
        XCTAssertTrue(SheetGuard.keepsTask(from: "¿Cuántos son en total?", to: "¿Cuántos hay en total?"))
        XCTAssertFalse(SheetGuard.keepsTask(from: "Explica qué es.", to: String(repeating: "Es un proceso. ", count: 8)))
    }

    func testExampleNeverUsesThePupilsActivity() {
        XCTAssertTrue(SolvedExample.text(for: [Block(kind: .question, text: "Rodea los animales.")]).hasPrefix("Rodea los colores"))
        XCTAssertTrue(SolvedExample.text(for: [Block(kind: .question, text: "Tengo 9 y pierdo 3. ¿Cuántos quedan?")]).contains("5 + 2 = 7"))
    }

    func testNoAnswersFromTheAIInCalculations() {
        let commands = BlockCommand.available(for: Block(kind: .question, text: "Tengo 9 cromos. ¿Cuántos quedan si pierdo 3?"))
        XCTAssertFalse(commands.contains(.choice))
        XCTAssertFalse(commands.contains(.trueFalse))
    }
}

final class OutputTests: XCTestCase {
    func testEveryBlockCanBeTouchedOnThePage() async throws {
        let sheet = try await AdaptationEngine(model: ScriptedTextModel()).adapt(Sample.text, supports: Set(Support.allCases), course: 4, drop: 0, pictograms: true)
        let document = PDFExporter.document(for: sheet)
        XCTAssertEqual(Set(document.regions.map(\.block)), Set(sheet.blocks.map(\.id)))
        let count = try XCTUnwrap(PDFDocument(data: document.data)?.pageCount)
        for region in document.regions {
            XCTAssertLessThan(region.page, count)
            XCTAssertTrue(PDFExporter.page.contains(region.rect), "\(region.rect)")
        }
        // Dos bloques de la misma página no se pisan.
        for (a, b) in zip(document.regions, document.regions.dropFirst()) where a.page == b.page {
            XCTAssertLessThanOrEqual(a.rect.maxY, b.rect.minY + 8)
        }
    }

    func testPictogramsPrintTheirNameAndCredit() async throws {
        let sheet = try await AdaptationEngine(model: nil).adapt(Sample.text, supports: [], course: 0, drop: 0, pictograms: true)
        let text = try XCTUnwrap(PDFDocument(data: PDFExporter.data(for: sheet))?.string)
        XCTAssertTrue(text.contains("raíces"))
        XCTAssertTrue(text.contains("Mulberry Symbols"))
    }

    func testPDFNeverShowsDiagnosisOrLevel() async throws {
        let sheet = try await AdaptationEngine(model: ScriptedTextModel()).adapt(Sample.text, supports: Set(Support.allCases), course: 4, drop: 2)
        let text = try XCTUnwrap(PDFDocument(data: PDFExporter.data(for: sheet))?.string)
        XCTAssertTrue(text.contains("fotosíntesis"))
        for word in Support.allCases.map(\.name) + ["Primaria", "ACI"] { XCTAssertFalse(text.contains(word), word) }
    }

    func testLongSheetUsesSeveralPagesAndLosesNothing() async throws {
        let body = (1...60).map { "Esta es la frase número \($0) de una lectura larga para comprobar las páginas." }.joined(separator: " ")
        let sheet = try await AdaptationEngine(model: nil).adapt("Lectura\n\n\(body)\n\n1. Resume.", supports: [.dyslexia], course: 0, drop: 0)
        let document = try XCTUnwrap(PDFDocument(data: PDFExporter.data(for: sheet)))
        XCTAssertGreaterThan(document.pageCount, 2)
        let text = (document.string ?? "").components(separatedBy: .whitespacesAndNewlines).joined(separator: " ")
        for number in [1, 30, 60] { XCTAssertTrue(text.contains("número \(number) "), "\(number)") }
    }

    func testReadsARenderedSheet() async throws {
        let image = UIGraphicsImageRenderer(size: CGSize(width: 1200, height: 800)).image { context in
            UIColor.white.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 1200, height: 800))
            let font = [NSAttributedString.Key.font: UIFont.systemFont(ofSize: 44)]
            ("El agua" as NSString).draw(at: CGPoint(x: 60, y: 60), withAttributes: font)
            ("El agua se evapora con el calor." as NSString).draw(at: CGPoint(x: 60, y: 220), withAttributes: font)
            ("1. Explica qué es la evaporación." as NSString).draw(at: CGPoint(x: 60, y: 400), withAttributes: font)
        }
        let result = try await TextReader.read(images: [image])
        let sheet = SheetParser.parse(result.text)
        XCTAssertEqual(sheet.questions.map(\.text), ["Explica qué es la evaporación."])
        XCTAssertEqual(result.pages.count, 1)
    }

    func testStoreRoundTrip() throws {
        let store = SheetStore(folder: FileManager.default.temporaryDirectory.appending(path: UUID().uuidString))
        let sheet = Worksheet(title: "Ficha", course: 0, drop: 0, supports: [.adhd], blocks: [Block(kind: .text, text: "Hola")], layout: .init(), original: "Hola")
        try store.save(sheet)
        XCTAssertEqual(store.load().map(\.blocks), [sheet.blocks])
        store.delete(sheet.id)
        XCTAssertTrue(store.load().isEmpty)
    }
}

@MainActor
final class DownloadTests: XCTestCase {
    private let data = Data("modelo de prueba".utf8)
    private let expected = "2e436303089640d3f1df51a72a7b4b7d7e6620c2dd066dbce7d63b74ca5a9a67"

    private func download(sha256: String? = nil, size: Int64? = nil, isSupported: Bool = true) throws -> ModelDownload {
        let folder = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let source = folder.appending(path: "origen")
        try data.write(to: source)
        let model = ModelFile(url: source, size: size ?? Int64(data.count), sha256: sha256 ?? expected)
        return ModelDownload(model: model, folder: folder, isSupported: isSupported, configuration: .default)
    }

    private func wait(for download: ModelDownload) async throws {
        for _ in 0..<100 where download.status == .downloading || download.status == .checking { try await Task.sleep(for: .milliseconds(100)) }
    }

    func testDownloadsChecksAndRemoves() async throws {
        let download = try download()
        XCTAssertEqual(download.status, .missing)
        download.start()
        try await wait(for: download)
        XCTAssertEqual(download.status, .ready)
        XCTAssertEqual(try Data(contentsOf: download.file), data)
        XCTAssertEqual(try download.file.resourceValues(forKeys: [.isExcludedFromBackupKey]).isExcludedFromBackup, true)
        download.remove()
        XCTAssertEqual(download.status, .missing)
        XCTAssertFalse(FileManager.default.fileExists(atPath: download.file.path))
    }

    func testRejectsAChangedFile() async throws {
        for download in [try download(sha256: String(repeating: "0", count: 64)), try download(size: 3)] {
            download.start()
            try await wait(for: download)
            guard case .failed = download.status else { return XCTFail("\(download.status)") }
            XCTAssertFalse(FileManager.default.fileExists(atPath: download.file.path))
        }
    }

    func testDoesNotStartWithoutSpaceOrMemory() throws {
        let full = try download(size: Int64.max / 4)
        full.start()
        guard case .failed(let reason) = full.status else { return XCTFail("\(full.status)") }
        XCTAssertTrue(reason.contains("Libera"))
        let old = try download(isSupported: false)
        old.start()
        XCTAssertEqual(old.status, .unsupported)
    }
}

/// La IA de verdad: la descarga (2,6 GB) y adapta una ficha con ella. Solo se ejecuta si se pide con `GEMMA=si`.
@MainActor
final class GemmaTests: XCTestCase {
    func testDownloadsGemmaAndAdaptsASheet() async throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["GEMMA"] == "si")
        executionTimeAllowance = 3600
        let start = Date.now
        let download = ModelDownload(model: .gemma, folder: ModelDownload.folder, isSupported: true, configuration: .default)
        download.start()
        while download.status == .downloading || download.status == .checking { try await Task.sleep(for: .seconds(1)) }
        XCTAssertEqual(download.status, .ready)
        print("GEMMA Descargada y comprobada en \(Int(-start.timeIntervalSinceNow)) s")

        let engine = AdaptationEngine(model: PromptedTextModel(generator: GemmaTextModel(file: download.file)))
        for (supports, drop) in [(Set([Support.adhd]), 0), (Set([Support.easyRead]), 2)] {
            let began = Date.now
            let sheet = try await engine.adapt(Sample.text, supports: supports, course: 4, drop: drop, pictograms: true)
            print("GEMMA --- \(supports), \(drop) cursos menos, \(Int(-began.timeIntervalSinceNow)) s")
            for block in sheet.blocks {
                for line in block.text.split(separator: "\n") { print("GEMMA [\(block.kind)\(block.needsReview ? ", SIN IA" : "")] \(line)") }
            }
            XCTAssertFalse(sheet.blocks.allSatisfy(\.needsReview), "La IA no ha contestado")
        }
    }
}

private struct FixedGenerator: TextGenerator {
    var text: String
    func answer(_ request: ModelRequest) async throws -> String { text }
}

/// Repite el texto, salvo en lo que cambia cada prueba.
private protocol EchoModel: TextModel {}
extension EchoModel {
    func reading(_ text: String, for reader: Reader) async throws -> [String] { [text] }
    func question(_ text: String, format: QuestionFormat, context: String, for reader: Reader) async throws -> QuestionDraft { QuestionDraft(text: text) }
    func change(_ text: String, order: String, for reader: Reader) async throws -> [String] { [text] }
    func hint(for question: String, context: String) async throws -> String { "" }
    func glossary(for text: String) async throws -> [String] { [] }
}

private struct FailingModel: EchoModel {
    func reading(_ text: String, for reader: Reader) async throws -> [String] { throw AdaptError.emptyAnswer }
    func question(_ text: String, format: QuestionFormat, context: String, for reader: Reader) async throws -> QuestionDraft { throw AdaptError.emptyAnswer }
}

private struct WrongNumberModel: EchoModel {
    func question(_ text: String, format: QuestionFormat, context: String, for reader: Reader) async throws -> QuestionDraft { QuestionDraft(text: "Ana tiene 20 cromos y pierde 7. ¿Cuántos quedan?") }
}

/// Al bajar de curso se olvida de la fecha.
private struct ForgetfulModel: EchoModel {
    func reading(_ text: String, for reader: Reader) async throws -> [String] {
        [reader.level == nil ? "El Imperio romano acabó en el año 476." : "El Imperio romano acabó."]
    }
}
