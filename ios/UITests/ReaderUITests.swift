import XCTest

final class ReaderUITests: XCTestCase {
    @MainActor func testReaderJourney() {
        continueAfterFailure = false
        let app = XCUIApplication()
        func tap(_ id: String) {
            let button = app.buttons[id].firstMatch
            XCTAssertTrue(button.waitForExistence(timeout: 10), "Missing button \(id)")
            button.tap()
        }
        func capture(_ name: String) {
            let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
            shot.name = name
            shot.lifetime = .keepAlways
            add(shot)
        }
        func printed(_ page: Int) -> XCUIElement {
            let image = app.images["printed-\(page)"].firstMatch
            XCTAssertTrue(image.waitForExistence(timeout: 10), "Missing printed page \(page)")
            return image
        }
        app.launch()
        XCTAssertTrue(app.buttons["open-book"].waitForExistence(timeout: 20))
        capture("Home")
        tap("open-book")
        let cover = printed(1)
        capture("Cover")
        cover.swipeLeft()
        _ = printed(2)
        tap("← Previous")
        tap("mode-Text")
        XCTAssertTrue(app.staticTexts["No text layer on this page"].waitForExistence(timeout: 5))
        tap("jump")
        let number = app.textFields["page-number"]
        XCTAssertTrue(number.waitForExistence(timeout: 5))
        number.tap()
        number.typeText("1247")
        tap("Go")
        XCTAssertTrue(app.staticTexts["text-1247"].waitForExistence(timeout: 10))
        capture("Text")
        tap("mode-Summary")
        XCTAssertTrue(app.staticTexts["summary-1247"].waitForExistence(timeout: 5))
        tap("bookmark")
        capture("Summary")
        tap("Settings")
        tap("Evening lamp")
        tap("Done")
        tap("Back to home")
        tap("Bookmarks")
        XCTAssertTrue(app.buttons["saved-1247"].waitForExistence(timeout: 5))
        capture("Bookmarks")
        tap("nav-Search")
        let search = app.textFields.firstMatch
        search.tap()
        search.typeText("Kurukshetra")
        XCTAssertTrue(app.buttons["hit-0"].waitForExistence(timeout: 15))
        capture("Search")
        tap("hit-0")
        XCTAssertTrue(app.staticTexts["text-15"].waitForExistence(timeout: 5))
        capture("Lamp")
        tap("Back to home")
        tap("nav-Gita")
        XCTAssertTrue(app.staticTexts["verse-1-1"].waitForExistence(timeout: 5))
        capture("Gita")
        tap("हिन्दी")
        tap("Next chapter →")
        XCTAssertTrue(app.staticTexts["verse-2-1"].waitForExistence(timeout: 5))
        tap("printed-gita")
        let gita = printed(1247)
        gita.doubleTap()
        let zoomed = XCTNSPredicateExpectation(predicate: NSPredicate(format: "value == %@", "250%"), object: gita)
        XCTAssertEqual(XCTWaiter.wait(for: [zoomed], timeout: 8), .completed)
        capture("Zoom")
        app.terminate()
        app.launch()
        tap("open-book")
        _ = printed(1247)
        XCTAssertEqual(app.buttons["bookmark"].label, "Remove bookmark")
    }
}
