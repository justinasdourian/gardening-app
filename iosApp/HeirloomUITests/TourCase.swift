import XCTest

/// What the tour needs around its steps: a garden to start each part from, screenshots, Apple's accessibility
/// check, and finding things. A step that can't find something records a failure and the tour goes on, so one
/// run shows every problem.
class TourCase: XCTestCase {
    let app = XCUIApplication()
    /// The home screen, which shows Apple's permission question.
    let phone = XCUIApplication(bundleIdentifier: "com.apple.springboard")
    private let environment = ProcessInfo.processInfo.environment
    private var part = ""
    private var shots = 0
    private var audited = Set<String>()

    override func setUp() {
        continueAfterFailure = true
    }

    override func tearDown() {
        saveScreenshot("\(part)-99-end")
    }

    /// Closes the app and opens it on the sample garden, or on a fresh install with [isEmpty].
    func begin(_ name: String, isEmpty: Bool = false) {
        part = name
        app.terminate()
        resetGarden(isEmpty: isEmpty)
        app.launch()
    }

    /// Replaces the app's files with the sample garden, or with nothing.
    private func resetGarden(isEmpty: Bool) {
        guard let sample = environment["SAMPLE_GARDEN"] else {
            return XCTFail("The script didn't say where the sample garden is")
        }
        let files = FileManager.default
        let support = appContainer().appendingPathComponent("Library/Application Support")
        do {
            if files.fileExists(atPath: support.path) {
                try files.removeItem(at: support)
            }
            try files.createDirectory(at: support, withIntermediateDirectories: true)
            if !isEmpty {
                try files.copyItem(atPath: sample, toPath: support.appendingPathComponent("garden.db").path)
            }
        } catch {
            XCTFail("Couldn't set up the garden: \(error)")
        }
    }

    /// The app's data folder. The test runner is an app too, so the app's folder is beside its own.
    private func appContainer() -> URL {
        let apps = URL(fileURLWithPath: NSHomeDirectory()).deletingLastPathComponent()
        let folders = (try? FileManager.default.contentsOfDirectory(at: apps, includingPropertiesForKeys: nil)) ?? []
        for folder in folders {
            let about = folder.appendingPathComponent(".com.apple.mobile_container_manager.metadata.plist")
            if NSDictionary(contentsOf: about)?["MCMMetadataIdentifier"] as? String == "com.gardeningapp" {
                return folder
            }
        }
        XCTFail("The app has no data folder in \(apps.path)")
        return apps.appendingPathComponent("missing")
    }

    // MARK: Screenshots and Apple's check

    /// Saves the screen as the next step of this part and, with [audit], checks it for accessibility.
    func shot(_ name: String, audit: Bool = true) {
        shots += 1
        let number = String(format: "%02d", shots)
        saveScreenshot("\(part)-\(number)-\(name)")
        if audit {
            check(name)
        }
    }

    private func saveScreenshot(_ name: String) {
        guard let folder = environment["SHOTS_DIR"] else { return }
        let url = URL(fileURLWithPath: folder).appendingPathComponent("\(name).png")
        XCTAssertNoThrow(try XCUIScreen.main.screenshot().pngRepresentation.write(to: url))
    }

    /// Apple's audit of the screen [name]. What it finds is written to `audit.txt`.
    private func check(_ name: String) {
        guard audited.insert(name).inserted else { return }
        do {
            try app.performAccessibilityAudit(for: .all) { issue in
                self.note("audit.txt", "\(self.part) \(name): \(issue.compactDescription) | "
                    + "\(issue.element?.label ?? "no element") | \(issue.element?.frame ?? .zero)")
                return true
            }
        } catch {
            note("audit.txt", "\(part) \(name): the audit didn't run: \(error)")
        }
    }

    private func note(_ file: String, _ line: String) {
        guard let folder = environment["SHOTS_DIR"] else { return }
        let url = URL(fileURLWithPath: folder).appendingPathComponent(file)
        let old = (try? String(contentsOf: url, encoding: .utf8)) ?? ""
        XCTAssertNoThrow(try (old + line + "\n").write(to: url, atomically: true, encoding: .utf8))
    }

    // MARK: Finding things

    func elements(_ label: String) -> XCUIElementQuery {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label))
    }

    func elements(containing text: String) -> XCUIElementQuery {
        app.descendants(matching: .any).matching(
            NSPredicate(format: "label CONTAINS %@ OR value CONTAINS %@ OR placeholderValue CONTAINS %@", text, text, text)
        )
    }

    /// The first thing that says exactly [label], or else one that contains it, waited for.
    @discardableResult
    func find(_ label: String, wait: TimeInterval = 15) -> XCUIElement? {
        let exact = elements(label).firstMatch
        if exact.waitForExistence(timeout: 2) {
            return exact
        }
        let partial = elements(containing: label).firstMatch
        if partial.waitForExistence(timeout: wait) {
            return partial
        }
        miss(label)
        return nil
    }

    private func miss(_ label: String) {
        saveScreenshot("\(part)-missing-\(shots)")
        note("missing.txt", "\(part) after step \(shots): nothing says \(label)")
        note("screen-\(part)-\(shots).txt", app.debugDescription)
        XCTFail("Nothing on screen says \(label)")
    }

    func isShown(_ label: String, wait: TimeInterval = 3) -> Bool {
        elements(containing: label).firstMatch.waitForExistence(timeout: wait)
    }

    func tap(_ label: String) {
        find(label)?.tap()
    }

    /// The last thing that says [label], which is a dialog's or a sheet's button when the screen behind has one too.
    func tapLast(_ label: String) {
        guard find(label) != nil else { return }
        let all = elements(label)
        all.element(boundBy: max(all.count - 1, 0)).tap()
    }

    func press(_ label: String, seconds: TimeInterval = 1.2) {
        find(label)?.press(forDuration: seconds)
    }

    /// Scrolls until [label] is on screen above the keyboard, then taps it.
    func scrollAndTap(_ label: String) {
        scroll(to: label)?.tap()
    }

    @discardableResult
    func scroll(to label: String) -> XCUIElement? {
        let found = elements(label).firstMatch
        let keyboard = app.keyboards.firstMatch
        for _ in 0..<8 {
            if found.waitForExistence(timeout: 2), found.isHittable,
               !keyboard.exists || found.frame.maxY <= keyboard.frame.minY {
                return found
            }
            swipeUp()
        }
        return find(label, wait: 1)
    }

    /// A slow drag up, held at the end so nothing is still coasting at the next tap.
    func swipeUp() {
        drag(from: (0.5, 0.6), to: (0.5, 0.3))
    }

    func swipeDown() {
        drag(from: (0.5, 0.4), to: (0.5, 0.8))
    }

    func point(_ x: Double, _ y: Double) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
    }

    func drag(from: (Double, Double), to: (Double, Double), hold: TimeInterval = 0.05) {
        point(from.0, from.1).press(
            forDuration: hold, thenDragTo: point(to.0, to.1), withVelocity: .slow, thenHoldForDuration: 0.4
        )
    }

    /// Types into the field that says [label], clearing what it holds first.
    func type(_ text: String, into label: String) {
        guard let field = find(label) else { return }
        field.tap()
        if let old = field.value as? String, !old.isEmpty, old != field.placeholderValue {
            field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: old.count + 2))
        }
        app.typeText(text)
        // A new simulator's keyboard first explains swipe typing over itself.
        let tip = app.buttons["Continue"]
        if tip.waitForExistence(timeout: 2) {
            tip.tap()
        }
    }

    /// Puts the keyboard away, where it covers what comes next.
    func hideKeyboard() {
        if app.keyboards.firstMatch.exists {
            point(0.5, 0.12).tap()
        }
    }

    /// Closes a sheet or a page by the iPhone's swipe from the left edge.
    func swipeBack() {
        point(0.001, 0.5).press(forDuration: 0.05, thenDragTo: point(0.8, 0.5))
        Thread.sleep(forTimeInterval: 1)
    }

    /// Closes the sheet over the screen by tapping the dimmed part above it.
    func closeSheet() {
        point(0.5, 0.07).tap()
        Thread.sleep(forTimeInterval: 1)
    }

    func pause(_ seconds: TimeInterval) {
        Thread.sleep(forTimeInterval: seconds)
    }
}
