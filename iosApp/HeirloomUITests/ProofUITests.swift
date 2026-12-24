import XCTest

final class ProofUITests: XCTestCase {
    private let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")

    func testBedGesturesAndNotification() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launch()
        XCTAssertTrue(app.staticTexts["1,200 plants"].waitForExistence(timeout: 60))
        XCTAssertFalse(app.staticTexts["Back fence"].exists)
        saveScreenshot("1-open")

        app.buttons["Save"].tap()
        XCTAssertTrue(app.staticTexts["Back fence"].waitForExistence(timeout: 10))
        saveScreenshot("2-saved")

        let canvas = app.descendants(matching: .any)["bedCanvas"].firstMatch
        XCTAssertTrue(canvas.waitForExistence(timeout: 10))
        let start = canvas.value as? String
        canvas.pinch(withScale: 2, velocity: 2)
        let pinched = canvas.value as? String
        XCTAssertNotEqual(start, pinched, "The pinch didn't zoom the bed")
        saveScreenshot("3-pinched")

        let middle = canvas.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
        let corner = canvas.coordinate(withNormalizedOffset: CGVector(dx: 0.8, dy: 0.8))
        middle.press(forDuration: 0.1, thenDragTo: corner)
        XCTAssertNotEqual(pinched, canvas.value as? String, "The drag didn't pan the bed")
        saveScreenshot("4-dragged")

        app.buttons["Turn on"].tap()
        let allow = springboard.buttons["Allow"]
        XCTAssertTrue(allow.waitForExistence(timeout: 10))
        saveScreenshot("5-permission")
        allow.tap()
        // The banner shows only while the app is in the background.
        XCUIDevice.shared.press(.home)
        let banner = springboard.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", "May be ready to harvest."))
            .firstMatch
        XCTAssertTrue(banner.waitForExistence(timeout: 30), "No notification arrived")
        saveScreenshot("6-notification")

        app.terminate()
        app.launch()
        XCTAssertTrue(app.staticTexts["Back fence"].waitForExistence(timeout: 60), "The bed wasn't kept")
        saveScreenshot("7-restarted")
    }

    /// Writes the whole screen to the folder the workflow uploads.
    private func saveScreenshot(_ name: String) {
        guard let folder = ProcessInfo.processInfo.environment["SHOTS_DIR"] else { return }
        let file = URL(fileURLWithPath: folder).appendingPathComponent("\(name).png")
        XCTAssertNoThrow(try XCUIScreen.main.screenshot().pngRepresentation.write(to: file))
    }
}
