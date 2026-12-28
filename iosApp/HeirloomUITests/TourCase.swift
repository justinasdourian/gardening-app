import XCTest

/// What the tour needs around its steps: a garden to start each part from, screenshots, Apple's accessibility
/// check, and finding things. A step that can't find something records a failure and the tour goes on, so one
/// run shows every problem.
class TourCase: XCTestCase {
    let app = XCUIApplication()
    /// The home screen, which shows Apple's permission question.
    let phone = XCUIApplication(bundleIdentifier: "com.apple.springboard")
    private let environment = ProcessInfo.processInfo.environment
    private(set) var part = ""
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
        // A part that stopped while sideways would leave the phone that way.
        XCUIDevice.shared.orientation = .portrait
        app.terminate()
        // A new simulator has no data folder until the app has run once.
        if appContainer() == nil {
            app.launch()
            app.terminate()
        }
        resetGarden(isEmpty: isEmpty)
        app.launch()
    }

    /// Replaces the app's files with the sample garden, or with nothing.
    private func resetGarden(isEmpty: Bool) {
        guard let sample = environment["SAMPLE_GARDEN"] else {
            return XCTFail("The script didn't say where the sample garden is")
        }
        let files = FileManager.default
        guard let container = appContainer() else {
            return XCTFail("The app has no data folder")
        }
        let support = container.appendingPathComponent("Library/Application Support")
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
    private func appContainer() -> URL? {
        let apps = URL(fileURLWithPath: NSHomeDirectory()).deletingLastPathComponent()
        let folders = (try? FileManager.default.contentsOfDirectory(at: apps, includingPropertiesForKeys: nil)) ?? []
        for folder in folders {
            let about = folder.appendingPathComponent(".com.apple.mobile_container_manager.metadata.plist")
            if NSDictionary(contentsOf: about)?["MCMMetadataIdentifier"] as? String == "com.gardeningapp" {
                return folder
            }
        }
        return nil
    }

    /// A small phone at the largest text leaves the map too little room to work on: a framed bed is too far off
    /// to tap its plantings, and the reminder bar covers much of the rest. The design review of PR 149 lists the
    /// fixes. Until they are in, steps after zooming to a bed there may miss. Remove this with them.
    func expectMapTrouble() {
        guard environment["TEXT_SIZE"] == "largest", app.frame.width <= 375 else { return }
        let options = XCTExpectedFailure.Options()
        options.isStrict = false
        // Only steps that can't find or tap something. An accessibility finding still fails the tour.
        let misses = ["Nothing on screen says", "No matches found", "Failed to get matching snapshot",
                      "keyboard focus", "hittab", "Failed to tap"]
        options.issueMatcher = { issue in misses.contains { issue.compactDescription.contains($0) } }
        XCTExpectFailure("The map on a small phone at the largest text", options: options)
    }

    // MARK: Screenshots and Apple's check

    /// Saves the screen as the next step of this part and, with [audit], checks it for accessibility.
    func shot(_ name: String, audit: Bool = true) {
        // Whatever the last step opened has finished sliding or fading in.
        if audit {
            pause(0.7)
        }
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

    /// Apple's audit of the screen [name]. What it finds is written to `audit.txt` and fails the run, except what
    /// [reasonToLeaveOut] names, which goes to `audit-left-out.txt`.
    private func check(_ name: String) {
        guard audited.insert(name).inserted else { return }
        do {
            try app.performAccessibilityAudit(for: .all) { issue in
                let found = "\(self.part) \(name): \(issue.compactDescription) | "
                    + "\(issue.element?.label ?? "no element") | \(issue.element?.frame ?? .zero)"
                guard let reason = self.reasonToLeaveOut(issue) else {
                    self.note("audit.txt", found)
                    self.note("audit-screen-\(self.part)-\(name).txt", self.app.debugDescription)
                    return false
                }
                self.note("audit-left-out.txt", found + " | " + reason)
                return true
            }
        } catch {
            note("audit.txt", "\(part) \(name): the audit didn't run: \(error)")
        }
    }

    private func reasonToLeaveOut(_ issue: XCUIAccessibilityAuditIssue) -> String? {
        guard let element = issue.element, element.exists, !element.frame.isEmpty else {
            return "Apple names no element, so there is nothing to change. Seen on text painted on the map."
        }
        let keyboard = app.keyboards.firstMatch
        if keyboard.exists, element.frame.maxY > keyboard.frame.minY - 60 {
            return "Part of Apple's keyboard and its suggestions"
        }
        if issue.auditType == .sufficientElementDescription, element.label.isEmpty {
            if element.frame.height < 10 {
                return "A sliver of a row, the rest of which is off the screen"
            }
            let named = app.buttons.allElementsBoundByIndex.contains {
                !$0.label.isEmpty
                    && ($0.frame.origin == element.frame.origin || $0.frame.contains(element.frame))
            }
            if named {
                return "A box on or inside a button that is named, as Material's date picker draws its buttons"
            }
        }
        guard issue.auditType == .hitRegion else { return nil }
        if element.frame.width >= 44, element.frame.height >= 44 {
            return "At least 44 points each way, Apple's own size for something to tap"
        }
        let label = element.label
        if label.hasPrefix("Zoom to ") || label == "Open ground" || label.hasSuffix(" inches")
            || label.contains(" inches, ") || label.contains(" feet, ") {
            return "On the map, where things are drawn at its zoom and pinching makes them bigger"
        }
        // A whole target is 44 points, so one this short is mostly off the screen.
        if element.frame.height < 20 {
            return "Cut off by the edge of a list or the screen"
        }
        return nil
    }

    func note(_ file: String, _ line: String) {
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
    func find(_ label: String, wait: TimeInterval = 10) -> XCUIElement? {
        let exact = elements(label).firstMatch
        let partial = elements(containing: label).firstMatch
        let deadline = Date().addingTimeInterval(wait)
        repeat {
            if exact.exists {
                return exact
            }
            if partial.exists {
                return partial
            }
            // The app offers notifications when it likes, over whatever the tour is looking for.
            if !label.hasPrefix("Turn on") {
                let later = app.buttons["Not now"]
                if later.exists {
                    later.tap()
                }
            }
            pause(0.5)
        } while Date() < deadline
        miss(label)
        return nil
    }

    func miss(_ label: String) {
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

    /// Taps the button that says exactly [label], where other things on screen hold the same word.
    func tapButton(_ label: String) {
        // A button with an icon reads as "what it acts on, label".
        // Or as "label: what it acts on" on iOS 18.
        let named = NSPredicate(
            format: "label == %@ OR label ENDSWITH %@ OR label BEGINSWITH %@",
            label, ", " + label, label + ": "
        )
        let button = app.buttons.matching(named).firstMatch
        if button.waitForExistence(timeout: 10) {
            // At the largest text it can be under the tab bar.
            for _ in 0..<3 where !button.isHittable {
                swipeUp()
            }
            button.tap()
        } else {
            miss(label)
        }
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
        let exact = elements(label).firstMatch
        let partial = elements(containing: label).firstMatch
        let keyboard = app.keyboards.firstMatch
        for _ in 0..<8 {
            let found = exact.exists ? exact : partial
            if found.waitForExistence(timeout: 2), found.isHittable,
               !keyboard.exists || found.frame.maxY <= keyboard.frame.minY {
                return found
            }
            // Higher than swipeUp(), so the drag starts above the keyboard.
            drag(from: (0.5, 0.45), to: (0.5, 0.22))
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

    func scrollToTop() {
        for _ in 0..<3 {
            swipeDown()
        }
    }

    func point(_ x: Double, _ y: Double) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
    }

    func drag(from: (Double, Double), to: (Double, Double), hold: TimeInterval = 0.05) {
        point(from.0, from.1).press(
            forDuration: hold, thenDragTo: point(to.0, to.1), withVelocity: .slow, thenHoldForDuration: 0.4
        )
    }

    /// Taps the field that says [label] and types over what it holds.
    func type(_ text: String, into label: String) {
        guard let field = find(label) else { return }
        field.tap()
        retype(text)
    }

    /// Replaces what the focused field holds with [text].
    func retype(_ text: String) {
        app.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 40) + text)
        dismissKeyboardTip()
    }

    /// Adds [text] to the field being edited, or else the last one on screen.
    func append(_ text: String) {
        let fields = app.descendants(matching: .any).matching(
            NSPredicate(format: "elementType == %d OR elementType == %d",
                        XCUIElement.ElementType.textField.rawValue, XCUIElement.ElementType.textView.rawValue)
        )
        if !app.keyboards.firstMatch.exists, fields.count > 0 {
            fields.element(boundBy: fields.count - 1).tap()
        }
        app.typeText(text)
        dismissKeyboardTip()
    }

    /// A new simulator's keyboard first explains swipe typing over itself.
    private func dismissKeyboardTip() {
        let tip = app.buttons["Continue"]
        if tip.waitForExistence(timeout: 1) {
            tip.tap()
        }
    }

    /// Presses the keyboard's return key, which puts a search field's keyboard away.
    func submit() {
        app.typeText("\n")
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
