import XCTest

final class AdaptAulaUITests: XCTestCase {
    private func shot(_ app: XCUIApplication, _ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    @MainActor
    func testAdaptChangeAndUndo() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-uiTests", "-AppleLanguages", "(es)", "-AppleLocale", "es_ES"]
        app.launch()
        XCTAssertTrue(app.buttons["Otras formas de empezar"].waitForExistence(timeout: 20))
        shot(app, "1-inicio")
        app.buttons["Otras formas de empezar"].tap()
        app.buttons["Probar con un ejemplo"].tap()

        XCTAssertTrue(app.buttons["Está bien, seguir"].waitForExistence(timeout: 10))
        shot(app, "2-revisar")
        app.buttons["Está bien, seguir"].tap()

        let adhd = app.buttons.containing(NSPredicate(format: "label CONTAINS 'TDAH'")).firstMatch
        XCTAssertTrue(adhd.waitForExistence(timeout: 10))
        XCTAssertFalse(app.buttons["Adaptar ficha"].isEnabled)
        adhd.tap()
        app.buttons.containing(NSPredicate(format: "label CONTAINS 'TEA'")).firstMatch.tap()
        shot(app, "3-elegir")
        app.buttons["Adaptar ficha"].tap()

        let question = app.buttons["block-question"].firstMatch
        XCTAssertTrue(question.waitForExistence(timeout: 20))
        sleep(1)
        shot(app, "4-ficha")
        app.buttons["Ampliar"].tap()
        sleep(1)
        shot(app, "4b-ampliada")
        app.buttons["Ver la página entera"].tap()
        app.buttons["block-text"].firstMatch.tap()
        app.scrollViews.buttons["Pictogramas"].firstMatch.tap()
        XCTAssertTrue(app.buttons["Guardar"].waitForExistence(timeout: 5))
        shot(app, "4c-pictogramas")
        app.buttons["Cancelar"].tap()
        app.swipeUp()
        question.tap()
        XCTAssertTrue(app.buttons["De elegir"].waitForExistence(timeout: 5))
        shot(app, "5-elegir-cambio")
        app.buttons["De elegir"].tap()
        XCTAssertTrue(app.buttons["Aceptar"].waitForExistence(timeout: 10))
        shot(app, "6-propuesta")
        app.buttons["Aceptar"].tap()
        XCTAssertTrue(app.buttons["Deshacer"].isEnabled)
        app.buttons["Deshacer"].tap()
        XCTAssertFalse(app.buttons["Deshacer"].isEnabled)

        let field = app.descendants(matching: .any)["instruction"].firstMatch
        field.tap()
        field.typeText("letra grande")
        app.buttons["Enviar"].tap()
        XCTAssertTrue(app.buttons["Aceptar"].waitForExistence(timeout: 10))
        shot(app, "7-escribir")
        app.buttons["Aceptar"].tap()
        app.buttons["Compartir PDF"].tap()
        sleep(3)
        shot(app, "8-compartir")
    }

    /// La primera vez: explica la descarga, la hace y deja la app con la IA lista.
    @MainActor
    func testFirstLaunchDownloadsTheModel() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-uiTests", "-sinModelo", "-downloadOffered", "NO", "-AppleLanguages", "(es)", "-AppleLocale", "es_ES"]
        app.launch()
        XCTAssertTrue(app.buttons["Descargar"].waitForExistence(timeout: 20))
        shot(app, "0-descarga")
        app.buttons["Ahora no"].tap()
        let note = app.buttons["modelNote"]
        XCTAssertTrue(note.waitForExistence(timeout: 5))
        sleep(1)
        shot(app, "0b-inicio-sin-ia")
        note.tap()
        app.buttons["Descargar"].tap()
        XCTAssertTrue(app.buttons["Empezar"].waitForExistence(timeout: 10))
        shot(app, "0c-lista")
        app.buttons["Empezar"].tap()
        XCTAssertTrue(note.waitForNonExistence(timeout: 5))
    }
}
