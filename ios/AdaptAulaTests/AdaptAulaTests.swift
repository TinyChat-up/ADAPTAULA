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
        XCTAssertTrue(AdaptationEngine.rules(supports: [], course: 7, drop: 3).contains { $0.contains("adolescente") })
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

    func testUnderstandsPictogramRequests() {
        XCTAssertEqual(SheetCommand.match("ponle pictogramas"), .pictograms)
        XCTAssertEqual(SheetCommand.match("Quita los pictogramas"), .noPictograms)
        XCTAssertNil(SheetCommand.match("cambia los pictogramas"))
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

private struct FailingModel: TextModel {
    func rewrite(_ text: String, rules: [String]) async throws -> [String] { throw AdaptError.emptyAnswer }
    func question(_ text: String, format: QuestionFormat, context: String, rules: [String]) async throws -> QuestionDraft { throw AdaptError.emptyAnswer }
    func hint(for question: String, context: String, rules: [String]) async throws -> String { throw AdaptError.emptyAnswer }
    func glossary(for text: String, rules: [String]) async throws -> [String] { throw AdaptError.emptyAnswer }
    func example(for questions: [String], rules: [String]) async throws -> String { throw AdaptError.emptyAnswer }
}

private struct WrongNumberModel: TextModel {
    func rewrite(_ text: String, rules: [String]) async throws -> [String] { [text] }
    func question(_ text: String, format: QuestionFormat, context: String, rules: [String]) async throws -> QuestionDraft { QuestionDraft(text: "Ana tiene 20 cromos y pierde 7. ¿Cuántos quedan?") }
    func hint(for question: String, context: String, rules: [String]) async throws -> String { "" }
    func glossary(for text: String, rules: [String]) async throws -> [String] { [] }
    func example(for questions: [String], rules: [String]) async throws -> String { "" }
}
