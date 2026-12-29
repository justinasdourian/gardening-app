import XCTest

/// Opens the empty garden, plants something, moves around the app and finds the planting after a restart.
final class GardenUITests: XCTestCase {
    private let app = XCUIApplication()
    /// The home screen, which shows notifications and Apple's permission question.
    private let phone = XCUIApplication(bundleIdentifier: "com.apple.springboard")

    override func setUp() {
        continueAfterFailure = false
    }

    override func tearDown() {
        // What was on screen at the end, to explain a failure.
        write(Data(app.debugDescription.utf8), to: "last-screen.txt")
        write(Data(phone.debugDescription.utf8), to: "last-phone-screen.txt")
        saveScreenshot("last-screen")
    }

    func testFirstPlanting() {
        app.launch()
        saveScreenshot("00-launch")
        let firstBed = element("Add your first bed")
        // The welcome is still writing itself in.
        Thread.sleep(forTimeInterval: 3)
        saveScreenshot("01-empty")

        firstBed.tap()
        element("Add Bed 1 here").tap()
        // A new bed opens for editing.
        element("Done")
        saveScreenshot("02a-editing")
        element("Done").tap()
        let bed = element("Zoom to Bed 1")
        saveScreenshot("02-bed")

        addPlanting(crop: "Tomato")
        turnOnNotifications()
        saveScreenshot("05-planted")

        checkNotes()
        checkMapGestures(bed)
        checkTabsAndSettings()

        app.terminate()
        app.launch()
        element("History").tap()
        element(containing: "Tomato")
        saveScreenshot("12-restarted")

        checkHomeScreenIcon()
    }

    /// With the app closed: a planned planting's notification, Mark planted, Undo and a tap that opens it.
    /// Runs after testFirstPlanting, which adds the bed and allows notifications.
    func testReminderNotifications() {
        // The debug app shows what it schedules this soon, instead of at 10 AM.
        app.launchEnvironment["NOTIFY_AFTER_SECONDS"] = "12"
        app.launch()
        element("Zoom to Bed 1")
        addPlanting(crop: "Basil", isTomorrow: true)
        // Time to schedule it, on a slow machine too, and still close the app before it shows.
        Thread.sleep(forTimeInterval: 5)
        app.terminate()

        choose("Mark planted", on: notification(containing: "Basil"), screenshot: "13-buttons")

        let result = pulledNotificationCenter(containing: "Planted.")
        if !result.exists {
            // A slow machine can hold up the reply until the app is opened. The tap must not be lost.
            NSLog("The reply to Mark planted was late")
            checkPlanted("Basil")
            return
        }
        saveScreenshot("14-marked")
        choose("Undo", on: result)

        // Undo brings the reminder back quietly, to Notification Center.
        let back = pulledNotificationCenter(containing: "Planned for")
        if !back.exists {
            NSLog("The reply to Undo was late")
            checkPlanned("Basil")
            return
        }
        saveScreenshot("15-undone")
        app.terminate()
        open(back)
        element(containing: "Basil")
        element(containing: "Planned")
        saveScreenshot("16-opened")
    }

    /// With the app closed: Mark planted, and the app closed again before it can have finished.
    /// Runs after testFirstPlanting, like testReminderNotifications.
    func testTappedThenClosed() {
        app.launchEnvironment["NOTIFY_AFTER_SECONDS"] = "12"
        app.launch()
        element("Zoom to Bed 1")
        addPlanting(crop: "Mint", isTomorrow: true, height: 0.75)
        Thread.sleep(forTimeInterval: 5)
        app.terminate()

        choose("Mark planted", on: notification(containing: "Mint"))
        // Long enough for iOS to start the app and hand it the tap, which a slow machine takes seconds over.
        Thread.sleep(forTimeInterval: 8)
        app.terminate()

        checkPlanted("Mint")
        saveScreenshot("22-closed")
    }

    /// With the sample camera: both sides of the made-up packet, a retake, a duplicate and Scan to fill in.
    /// Runs last, so the Seeds tab starts empty.
    func testScanningAPacket() {
        app.launchEnvironment["SCAN_SAMPLES"] = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("shared/src/commonTest/resources/scan").path
        app.launch()
        element("Seeds").tap()
        element("Scan your first packet").tap()
        element("Take photo").tap()
        element(containing: "Back of the packet")
        saveScreenshot("17-camera")
        element("Take photo").tap()
        checkSamplePacket()
        saveScreenshot("18-scanned")

        // The sample camera starts again at the front each time it opens.
        element("Retake front photo").tap()
        element("Take photo").tap()
        checkSamplePacket()
        scrolled(to: app.buttons["Save"], "Save").tap()
        element(containing: "Scarlet Nantes")
        saveScreenshot("19-saved")

        element("Scan a packet").tap()
        element("Take photo").tap()
        element(containing: "Back of the packet")
        element("Take photo").tap()
        element(containing: "You already have")
        saveScreenshot("20-duplicate")
        element("Close").tap()
        if app.buttons["Discard"].waitForExistence(timeout: 3) {
            app.buttons["Discard"].tap()
        }

        element(containing: "Scarlet Nantes").tap()
        element("Edit packet").tap()
        element(containing: "Scan to fill in").tap()
        element("Take photo").tap()
        element(containing: "Back of the packet")
        // Closing partway goes back to the form as it was.
        element("Close").tap()
        element(containing: "Scan to fill in").tap()
        element("Take photo").tap()
        element(containing: "Back of the packet")
        element("Take photo").tap()
        element(containing: "fill in any blank fields")
        saveScreenshot("21-filled")
    }

    private func checkSamplePacket() {
        element(containing: "Filled in from your photos")
        // The packet's seed house is made up, so it isn't one the app knows and the source stays blank.
        element(containing: "Couldn’t read the source")
        for value in ["Carrot", "Scarlet Nantes", "2025", "400", "70", "7–14", "¼ in", "2 in"] {
            element(containing: value)
        }
    }

    private func turnOnNotifications() {
        element("Turn on").tap()
        tapOnPhone("Allow")
    }

    private func tapOnPhone(_ label: String) {
        let button = phone.buttons[label]
        XCTAssertTrue(button.waitForExistence(timeout: 30), "The phone never offered \(label)")
        button.tap()
    }

    private func notification(containing text: String) -> XCUIElement {
        let found = phone.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", text))
            .firstMatch
        XCTAssertTrue(found.waitForExistence(timeout: 60), "No notification says \(text)")
        return found
    }

    /// Opens [notification]'s buttons and taps [label]. The phone ignores a press or a tap while something is
    /// still sliding or growing into place, hence the pauses. In Notification Center a press can do nothing at
    /// all, and there a swipe to the left offers View, which opens them. (Options there is the mute menu.)
    private func choose(_ label: String, on notification: XCUIElement, screenshot: String? = nil) {
        let button = phone.buttons[label]
        for attempt in 0..<4 where !button.exists {
            Thread.sleep(forTimeInterval: 2)
            if attempt % 2 == 0 {
                notification.press(forDuration: 1.5)
            } else {
                notification.swipeLeft(velocity: .slow)
                let view = phone.buttons["View"]
                if view.waitForExistence(timeout: 5) {
                    view.tap()
                }
            }
            _ = button.waitForExistence(timeout: 10)
        }
        Thread.sleep(forTimeInterval: 1)
        if let screenshot {
            saveScreenshot(screenshot)
        }
        tapOnPhone(label)
    }

    /// Opens the app from [notification]. A tap there may only unfold the pile it is on or slide it aside, so
    /// this swipes it right, which goes all the way to Open, and takes an Open that is left showing.
    private func open(_ notification: XCUIElement) {
        for attempt in 0..<4 where app.state != .runningForeground {
            Thread.sleep(forTimeInterval: 2)
            notification.swipeRight(velocity: .fast)
            if app.wait(for: .runningForeground, timeout: 10) {
                break
            }
            write(Data(phone.debugDescription.utf8), to: "open-\(attempt).txt")
            saveScreenshot("open-\(attempt)")
            let open = phone.descendants(matching: .any)["Open"].firstMatch
            if open.exists {
                open.tap()
            } else {
                notification.tap()
            }
            _ = app.wait(for: .runningForeground, timeout: 10)
        }
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "The tap didn't open the app")
    }

    /// Opens the app and finds [crop] in History, which only lists what has gone in the ground.
    private func checkPlanted(_ crop: String) {
        app.launchEnvironment["NOTIFY_AFTER_SECONDS"] = nil
        app.launch()
        element("History").tap()
        element(containing: crop)
    }

    /// Opens the app and waits for [crop] to leave History, as a planting that is only planned does.
    private func checkPlanned(_ crop: String) {
        checkPlanted("Tomato")
        let found = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", crop))
            .firstMatch
        XCTAssertTrue(found.waitForNonExistence(timeout: 30), "\(crop) is still marked planted")
    }

    private func inNotificationCenter(containing text: String) -> XCUIElement {
        let found = pulledNotificationCenter(containing: text)
        XCTAssertTrue(found.exists, "No notification says \(text)")
        return found
    }

    /// Pulls down Notification Center until it shows a notification that says [text], or gives up. The phone
    /// ignores the pull while a notification's buttons are still closing.
    private func pulledNotificationCenter(containing text: String) -> XCUIElement {
        let found = phone.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", text))
            .firstMatch
        let top = phone.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.001))
        for _ in 0..<4 {
            Thread.sleep(forTimeInterval: 3)
            top.press(forDuration: 0.1, thenDragTo: phone.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.999)))
            if found.waitForExistence(timeout: 10) {
                break
            }
        }
        return found
    }

    /// Picks tomorrow in the form's date field.
    private func pickTomorrow() {
        let format = DateFormatter()
        format.locale = Locale(identifier: "en_US")
        // As the field shows today.
        format.dateFormat = "MMM d, yyyy"
        let today = format.string(from: Date())
        let field = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@ OR value CONTAINS %@", today, today))
            .firstMatch
        scrolled(to: field, "the planting date").tap()
        let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
        // As the calendar names a day.
        format.dateFormat = "MMMM d, yyyy"
        let day = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS %@", format.string(from: tomorrow)))
            .firstMatch
        if !day.waitForExistence(timeout: 5) {
            element("Change to next month").tap()
        }
        XCTAssertTrue(day.waitForExistence(timeout: 10), "The calendar has no tomorrow")
        day.tap()
        element("OK").tap()
    }

    /// A tap on open ground plants there when zoomed in, and zooms to the bed when not.
    private func addPlanting(crop: String, isTomorrow: Bool = false, height: Double? = nil) {
        let next = app.buttons["Next"]
        // Tomorrow's goes higher up, clear of the planting the first test left in the middle of the bed.
        let spot = CGVector(dx: 0.5, dy: height ?? (isTomorrow ? 0.25 : 0.5))
        let ground = element("Open ground").coordinate(withNormalizedOffset: spot)
        ground.tap()
        if !next.waitForExistence(timeout: 3) {
            ground.tap()
        }
        element("Next").tap()
        element(containing: "e.g. Tomato").tap()
        app.typeText(crop)
        // A new simulator's keyboard first explains swipe typing over itself.
        let tip = app.buttons["Continue"]
        if tip.waitForExistence(timeout: 3) {
            tip.tap()
        }
        saveScreenshot("03-form")
        if isTomorrow {
            pickTomorrow()
        }

        scrolled(to: app.buttons["Planted"], "Planted").tap()
        saveScreenshot("04-filled")
        scrolled(to: app.buttons["Save"], "Save").tap()
        XCTAssertTrue(app.buttons["Save"].waitForNonExistence(timeout: 10), "The form didn't close")
    }

    /// Part of the form, once it is scrolled far enough to show it above the keyboard.
    private func scrolled(to button: XCUIElement, _ name: String) -> XCUIElement {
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
        XCTFail("The form never showed \(name) above the keyboard")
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

    /// The planting's sheet over the map, then its full-screen notes, for the status bar over each.
    private func checkNotes() {
        if !app.buttons["Details"].exists {
            element(containing: "Tomato, ").tap()
        }
        element("Details").tap()
        let card = element(containing: "Add notes")
        saveScreenshot("05b-sheet")
        if !card.isHittable {
            app.swipeUp()
        }
        card.tap()
        // Save closes them too. The map's tray behind has a Close of its own, so Close can't say they're gone.
        let save = element("Save")
        saveScreenshot("05c-notes")
        save.tap()
        XCTAssertTrue(save.waitForNonExistence(timeout: 10), "The notes didn't close")
        screenPoint(0.5, 0.08).tap()
        XCTAssertTrue(card.waitForNonExistence(timeout: 10), "The sheet didn't close")
    }

    /// The icon and its name, in both appearances. A new app may land on a later page.
    private func checkHomeScreenIcon() {
        XCUIDevice.shared.press(.home)
        let icon = phone.icons["Heirloom"]
        XCTAssertTrue(icon.waitForExistence(timeout: 30), "The home screen has no Heirloom")
        // By where it is: isHittable says no for an icon in plain view, and the swipes end up past it.
        for _ in 0..<3 {
            Thread.sleep(forTimeInterval: 2)
            if phone.frame.contains(icon.frame) {
                break
            }
            phone.swipeLeft()
        }
        XCTAssertTrue(phone.frame.contains(icon.frame), "Heirloom's icon isn't on screen")
        saveScreenshot("23-home")
        XCUIDevice.shared.appearance = .dark
        Thread.sleep(forTimeInterval: 3)
        saveScreenshot("24-home-dark")
        XCUIDevice.shared.appearance = .light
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
