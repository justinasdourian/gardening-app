import XCTest

/// Opens the empty garden, plants something, moves around the app and finds the planting after a restart.
final class GardenUITests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() {
        continueAfterFailure = false
    }

    override func tearDown() {
        // What was on screen at the end, to explain a failure.
        write(Data(app.debugDescription.utf8), to: "last-screen.txt")
        saveScreenshot("last-screen")
    }

    func testFirstPlanting() {
        app.launch()
        let firstBed = element("Add your first bed")
        saveScreenshot("01-empty")

        firstBed.tap()
        element("Add Bed 1 here").tap()
        // A new bed opens for editing.
        element("Done").tap()
        let bed = element("Zoom to Bed 1")
        saveScreenshot("02-bed")

        addPlanting()
        saveScreenshot("05-planted")

        checkMapGestures(bed)
        checkTabsAndSettings()

        app.terminate()
        app.launch()
        element("History").tap()
        element(containing: "Tomato")
        saveScreenshot("12-restarted")
    }

    /// A tap on open ground plants there when zoomed in, and zooms to the bed when not.
    private func addPlanting() {
        let next = app.buttons["Next"]
        element("Open ground").tap()
        if !next.waitForExistence(timeout: 3) {
            element("Open ground").tap()
        }
        element("Next").tap()
        element(containing: "e.g. Tomato").tap()
        app.typeText("Tomato")
        // A new simulator's keyboard first explains swipe typing over itself.
        let tip = app.buttons["Continue"]
        if tip.waitForExistence(timeout: 3) {
            tip.tap()
        }
        saveScreenshot("03-form")

        scrolled(to: "Planted").tap()
        saveScreenshot("04-filled")
        scrolled(to: "Save").tap()
        XCTAssertTrue(app.buttons["Save"].waitForNonExistence(timeout: 10), "The form didn't close")
    }

    /// The form's button, once the form is scrolled far enough to show it above the keyboard.
    private func scrolled(to label: String) -> XCUIElement {
        let button = app.buttons[label]
        let keyboard = app.keyboards.firstMatch
        for _ in 0..<5 {
            if button.waitForExistence(timeout: 2), !keyboard.exists || button.frame.maxY <= keyboard.frame.minY {
                return button
            }
            // Held at the end, so the form isn't still coasting when the button is tapped.
            screenPoint(0.5, 0.5).press(
                forDuration: 0.05, thenDragTo: screenPoint(0.5, 0.25), withVelocity: .slow, thenHoldForDuration: 0.5
            )
        }
        XCTFail("The form never showed \(label) above the keyboard")
        return button
    }

    private func checkMapGestures(_ bed: XCUIElement) {
        // Deselects the new planting, if saving left it selected, so the tab bar is back.
        if app.buttons["Details"].exists {
            screenPoint(0.5, 0.2).tap()
        }
        let beforePinch = bed.frame
        // Inward, since the map already shows the whole garden.
        app.pinch(withScale: 1.3, velocity: 1)
        XCTAssertNotEqual(beforePinch, bed.frame, "The pinch didn't zoom the map")
        saveScreenshot("06-pinched")

        let beforeDrag = bed.frame
        screenPoint(0.5, 0.6).press(forDuration: 0.05, thenDragTo: screenPoint(0.7, 0.7))
        XCTAssertNotEqual(beforeDrag, bed.frame, "The drag didn't pan the map")

        // From the very edge, where an iPhone's back swipe starts. With nothing open it moves the map.
        let beforeEdge = bed.frame
        screenPoint(0.001, 0.6).press(forDuration: 0.05, thenDragTo: screenPoint(0.4, 0.6))
        XCTAssertNotEqual(beforeEdge, bed.frame, "A drag from the left edge didn't pan the map")
        XCTAssertTrue(app.buttons["Settings"].exists, "A drag from the left edge left the map")
        saveScreenshot("07-dragged")
    }

    private func checkTabsAndSettings() {
        element("Seeds").tap()
        element("Add your first packet")
        saveScreenshot("08-seeds")
        element("To do").tap()
        saveScreenshot("09-todo")
        element("History").tap()
        element(containing: "Tomato")
        saveScreenshot("10-history")
        element("Garden").tap()

        element("Settings").tap()
        let about = element(containing: "About Heirloom")
        saveScreenshot("11-settings")
        screenPoint(0.001, 0.5).press(forDuration: 0.05, thenDragTo: screenPoint(0.8, 0.5))
        XCTAssertTrue(about.waitForNonExistence(timeout: 10), "The left edge swipe didn't close Settings")
        XCTAssertTrue(app.buttons["Settings"].waitForExistence(timeout: 10))
    }

    /// The first thing on screen with exactly this label, waited for.
    @discardableResult
    private func element(_ label: String) -> XCUIElement {
        wait(for: NSPredicate(format: "label == %@", label), label)
    }

    @discardableResult
    private func element(containing text: String) -> XCUIElement {
        let predicate = NSPredicate(
            format: "label CONTAINS %@ OR value CONTAINS %@ OR placeholderValue CONTAINS %@", text, text, text
        )
        return wait(for: predicate, text)
    }

    private func wait(for predicate: NSPredicate, _ name: String) -> XCUIElement {
        let found = app.descendants(matching: .any).matching(predicate).firstMatch
        XCTAssertTrue(found.waitForExistence(timeout: 30), "Nothing on screen says \(name)")
        return found
    }

    private func screenPoint(_ x: Double, _ y: Double) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
    }

    /// Writes the whole screen to the folder the workflow uploads.
    private func saveScreenshot(_ name: String) {
        write(XCUIScreen.main.screenshot().pngRepresentation, to: "\(name).png")
    }

    private func write(_ data: Data, to name: String) {
        guard let folder = ProcessInfo.processInfo.environment["SHOTS_DIR"] else { return }
        XCTAssertNoThrow(try data.write(to: URL(fileURLWithPath: folder).appendingPathComponent(name)))
    }
}
