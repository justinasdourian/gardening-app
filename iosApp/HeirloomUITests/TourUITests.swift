import XCTest

/// Walks every screen on a sample garden, for people to look over. `scripts/test-ios.sh ... tour` runs it,
/// and only the tour's workflow does. Parts run in name order, and each starts from the same garden.
final class TourUITests: TourCase {
    /// A fresh install: the welcome, the empty screens, her first bed, planting and harvest.
    func testA_EmptyAndFirstHarvest() {
        begin("empty", isEmpty: true)
        shot("welcome", audit: false)
        find("Add your first bed")
        pause(3)
        shot("garden")
        tap("Seeds")
        find("Add your first packet")
        shot("seeds")
        tap("To do")
        shot("todo")
        tap("History")
        shot("history")
        tap("To do")
        tap("Settings")
        find("About Heirloom")
        shot("settings")
        swipeBack()
        tap("Garden")

        tap("Add your first bed")
        find("Add Bed 1 here")
        shot("add-bed")
        tap("Add Bed 1 here")
        find("Done")
        shot("new-bed-editing")
        tap("Done")
        find("Zoom to Bed 1")
        shot("one-empty-bed")

        plant("Tomato", on: "Open ground", method: "Planted", shots: false)
        answerPrompt(allow: false)
        tap("Settings")
        find("About Heirloom")
        shot("settings-blocked")
        swipeBack()

        select("Tomato")
        logHarvest()
        for moment in 1...4 {
            shot("first-basket-\(moment)", audit: false)
            pause(0.6)
        }
        pause(4)
        shot("after-first-harvest")
    }

    func testB_Garden() {
        begin("garden")
        find("Zoom to Tomato bed")
        // The map can be found while the launch screen still covers it.
        pause(3)
        shot("map")
        drag(from: (0.5, 0.6), to: (0.65, 0.68))
        shot("panned")
        app.pinch(withScale: 1.8, velocity: 1)
        shot("zoomed")
        tap("Fit all beds")
        pause(1)
        tap("Zoom to Herb box")
        pause(1)
        shot("small-plantings")
        app.pinch(withScale: 2.0, velocity: 1)
        pause(1)
        shot("small-plantings-close")
        tap("Fit all beds")
        pause(1)

        // Press and hold open ground, below the beds once the map is pushed up. A short screen needs two pushes.
        // Kept above the reminder bar, which is tall at the largest text.
        for _ in 0..<3 {
            drag(from: (0.5, 0.6), to: (0.5, 0.25))
        }
        point(0.5, 0.45).press(forDuration: 1.2)
        shot("add-bed")
        // A drag that starts on the card, which closed the app once on a short screen.
        drag(from: (0.5, 0.65), to: (0.6, 0.7))
        shot("add-bed-card-dragged")
        tap("Add Bed")
        shot("bed-added")
        drag(from: (0.5, 0.65), to: (0.6, 0.7))
        tap("Rotate")
        shot("bed-moved-turned")
        tap("Rename")
        shot("rename")
        append(" Pots")
        tapLast("Save")
        shot("renamed")
        tap("Remove")
        shot("remove-dialog")
        tapLast("Remove")
        shot("removed")

        tap("Fit all beds")
        pause(1)
        press("Zoom to Tomato bed")
        find("Remove")
        shot("edit-planted-bed")
        tap("Remove")
        shot("cant-remove")
        tap("Show plantings")
        shot("highlight")
    }

    func testC_Plantings() {
        begin("plantings")
        zoom(to: "Root bed", showing: "Bean")
        let spot = newPlanting(below: "Bean, Provider")
        shot("new-size")
        spot?.press(forDuration: 1.0, thenDragTo: spot?.withOffset(CGVector(dx: 70, dy: 0)) ?? point(0.5, 0.5))
        shot("new-moved")
        finishPlanting("Turnip", method: "Sown")
        answerPrompt(allow: false)
        shot("sown")
        // Frame the bed again, so the new planting's neighbors are there to tap.
        zoom(to: "Root bed", showing: "Turnip")

        // Dragging the first one right left its place free again.
        newPlanting(below: "Bean, Provider")
        finishPlanting("Onion", method: "Planted")
        // The map pans to the new planting once the form and keyboard have gone.
        pause(1)
        shot("planted")
        zoom(to: "Root bed", showing: "Onion")

        newPlanting(below: "Turnip, ")
        tapButton("Next")
        type("Le", into: "e.g. Tomato")
        shot("crop-list")
        app.typeText("ek")
        scrollAndTap("Planted")
        pickTomorrow()
        shot("planned-form")
        scrollAndTap("Save")
        shot("planned")
        zoom(to: "Root bed", showing: "Leek")

        select("Leek")
        shot("planned-tray")
        tap("Cancel plan")
        shot("cancel-dialog")
        tapLast("Cancel plan")
        shot("canceled")

        zoom(to: "Salad bed", showing: "Kale")
        select("Kale")
        shot("tray")
        find("Kale, Lacinato")?.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).press(
            forDuration: 1.2, thenDragTo: point(0.6, 0.8)
        )
        shot("moved-off-bed")
        select("Kale")
        tap("Clear")
        shot("clear-sheet")
        // The sheet's Clear is under the fold at the largest text, more than one swipe down on a small phone.
        scroll(to: "Cancel")
        swipeUp()
        tapLast("Clear")
        // An audit would outlast the message that holds Undo.
        shot("cleared", audit: false)
        tap("Undo")
        shot("clear-undone")

        zoom(to: "Tomato bed", showing: "Cherokee Purple")
        select("Cherokee Purple")
        tap("Details")
        shot("details")
        swipeUp()
        shot("details-scrolled")
        scrollAndTap("Edit notes")
        shot("notes")
        append(" Stake it sooner.")
        shot("notes-typed")
        tapLast("Save")
        shot("notes-saved")
        tap("Details")
        // Edit is at the foot of the details, and "Edit notes" above it would answer to the same word.
        scroll(to: "Clear planting")
        tapButton("Edit")
        shot("edit-planting")
    }

    func testD_Seeds() {
        app.launchEnvironment["SCAN_SAMPLES"] = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("shared/src/commonTest/resources/scan").path
        begin("seeds")
        tap("Seeds")
        find("Search seeds")
        pause(1)
        shot("list")
        type("carr", into: "Search seeds")
        shot("search")
        retype("zzz")
        shot("search-nothing")
        // With little room the offer to add it is below, and a drag has to bring it above the keyboard.
        drag(from: (0.5, 0.45), to: (0.5, 0.2))
        pause(1)
        shot("search-nothing-scrolled")
        retype("")
        submit()

        scrollAndTap("Cherokee Purple")
        // Edit packet is under the fold at the largest text, where iOS doesn't list it yet.
        find("Days to maturity")
        shot("packet")
        swipeUp()
        shot("packet-scrolled")
        scrollAndTap("Edit packet")
        shot("packet-edit")
        swipeUp()
        shot("packet-edit-scrolled")
        tap("Close")
        closeSheet()

        // The row is read by what it shows; "Open Tomato" is only its action.
        scrollAndTap("Tomato, 1 packet")
        shot("crop-sheet")
        tap("Rename Tomato")
        append(" plants")
        shot("crop-rename")
        tapLast("Rename")
        shot("crop-renamed")
        closeSheet()

        type("Lettuce", into: "Search seeds")
        submit()
        tap("Buttercrunch")
        scroll(to: "Delete packet")
        shot("packet-used-up")
        scrollAndTap("Delete packet")
        shot("delete-dialog")
        tapLast("Delete")
        shot("deleted")
        // The keyboard is put away, so tap the search field again before clearing it.
        append(" ")
        retype("")
        submit()

        scan()
        refuseCamera()
    }

    func testE_Todo() {
        begin("todo")
        tap("To do")
        find("Calendar")
        pause(1)
        shot("list")
        swipeUp()
        shot("list-scrolled")
        swipeDown()
        tap("Calendar")
        // The list and the calendar share how far they are scrolled.
        scrollToTop()
        shot("calendar")
        tap("Next month")
        shot("calendar-next-month")
        tap("Previous month")
        tap("List")

        tap("Thin 2 plantings")
        shot("group-open")
        scrollAndTap("Mark 2 done")
        // An audit would outlast the message that holds Undo.
        shot("group-done", audit: false)
        tap("Undo")
        shot("group-undone")
        scrollToTop()
        scrollAndTap("Thin 2 plantings")

        scrollAndTap("Pinch off flowers")
        shot("reminder-sheet")
        tap("Edit")
        tapButton("Next week")
        shot("remind-later")
        scrollAndTap("Save")
        shot("moved-later")
        scrollToTop()

        scrollAndTap("Check for cabbage worms")
        shot("own-reminder")
        tapButton("Done")
        shot("marked-done")
        scrollToTop()

        scrollAndTap("Clear reminders")
        // The Undo message lies over the foot of the list, and Apple reads a row under it as having no
        // description. The same rows are checked on the list above.
        pause(1)
        shot("cleared-earlier", audit: false)

        tap("Garden")
        zoom(to: "Tomato bed", showing: "Basil")
        select("Basil")
        tap("Details")
        scrollAndTap("Add a reminder")
        shot("add-reminder")
        scrollAndTap("New reminder")
        type("Mulch", into: "Reminder")
        shot("new-reminder")
        scrollAndTap("Add reminder")
        shot("reminder-added")
    }

    func testF_Harvests() {
        begin("harvests")
        zoom(to: "Tomato bed", showing: "Zucchini")
        select("Zucchini")
        shot("tray")
        logHarvest(details: "Three small ones", shots: true)
        for moment in 1...4 {
            shot("pop-\(moment)", audit: false)
            pause(0.5)
        }
        pause(3)
        shot("logged")

        // The tray covers Fit all beds.
        tap("Close")
        zoom(to: "Herb box", showing: "Parsley")
        shot("narrow-baskets")
        app.pinch(withScale: 2.0, velocity: 1)
        pause(1)
        shot("narrow-baskets-close")

        zoom(to: "Tomato bed", showing: "Cherokee Purple")
        select("Cherokee Purple")
        tap("Details")
        scroll(to: "Log harvest")
        shot("harvest-list")
        scrollAndTap("First one")
        shot("harvest-edit")
        append(" Again.")
        scrollAndTap("Save")
        shot("harvest-edited")
        // The added words land wherever the tap left the cursor.
        scrollAndTap("First one")
        scrollAndTap("Delete harvest")
        shot("harvest-delete-dialog")
        tapLast("Delete")
        shot("harvest-deleted")
        closeSheet()

        // The tray covers the tabs.
        tapButton("Close")
        tap("History")
        find("Search crops")
        shot("history")
        swipeUp()
        shot("history-scrolled")
        type("Beet", into: "Search crops")
        submit()
        tap("Chioggia")
        shot("history-details")
        scrollAndTap("Undo clear")
        shot("clear-undone")
    }

    func testG_Settings() {
        begin("settings")
        tap("Settings")
        find("About Heirloom")
        shot("top")
        tap("Reminders")
        find("Usual reminders")
        shot("reminders")
        swipeUp()
        shot("reminders-bottom")
        swipeDown()
        if isShown("Off in your phone") {
            tap("Off in your phone")
            _ = XCUIApplication(bundleIdentifier: "com.apple.Preferences").wait(for: .runningForeground, timeout: 20)
            pause(3)
            shot("phone-settings", audit: false)
            app.activate()
        }
        for type in ["Plant", "Harvest", "Thin", "Fertilize"] {
            timing(of: type)
        }
        scroll(to: "Check for cabbage worms")
        tap("Check for cabbage worms")
        shot("own-reminder")
        closeSheet()
        scrollAndTap("Reset to app defaults")
        shot("reset-dialog")
        tap("Keep mine")
        swipeBack()
        tap("Timing suggestions")
        find("Suggest timing")
        shot("timing-suggestions")
        tap("Your zone")
        find("Pick your zone")
        shot("zone-sheet")
        closeSheet()
        swipeBack()
        tap("Animations")
        tap("Harvest basket")
        shot("basket-off")
        swipeBack()
        swipeBack()
        zoom(to: "Tomato bed", showing: "Zucchini")
        select("Zucchini")
        logHarvest()
        shot("harvest-without-basket")
    }

    func testH_Phone() {
        begin("phone")
        find("Zoom to Tomato bed")
        turn(.landscapeLeft)
        shot("landscape-map")
        turn(.portrait)
        shot("back-to-portrait")

        zoom(to: "Tomato bed", showing: "Cherokee Purple")
        select("Cherokee Purple")
        turn(.landscapeLeft)
        shot("landscape-tray")
        // A button clipped by the edge of the short tray takes no tap, so go to its end first.
        swipeUp()
        swipeUp()
        scrollAndTap("Details")
        shot("landscape-details")
        scrollAndTap("Edit")
        shot("landscape-form")
        swipeUp()
        shot("landscape-form-scrolled")
        turn(.portrait)
        shot("form-back-to-portrait")

        XCUIDevice.shared.press(.home)
        pause(2)
        app.activate()
        shot("from-background")
        app.terminate()
        app.launch()
        find("Zoom to Tomato bed")
        shot("after-closing")

        app.terminate()
        XCUIDevice.shared.orientation = .landscapeLeft
        app.launch()
        pause(3)
        shot("opened-sideways", audit: false)
        turn(.portrait)
    }

    /// The script turns Reduce Motion on before this one.
    func testI_ReducedMotion() {
        begin("motion", isEmpty: true)
        shot("welcome", audit: false)
        pause(3)
        shot("empty-garden", audit: false)
        begin("motion")
        zoom(to: "Tomato bed", showing: "Zucchini")
        select("Zucchini")
        logHarvest()
        for moment in 1...3 {
            shot("pop-\(moment)", audit: false)
            pause(0.5)
        }
    }

    // MARK: Steps used by more than one part

    private func select(_ crop: String) {
        find(crop + ", ")?.tap()
        if !isShown("Details") {
            find(crop + ", ")?.tap()
        }
    }

    /// Frames [bed], then pinches closer until [crop]'s planting can be tapped, as large text needs.
    private func zoom(to bed: String, showing crop: String) {
        // Opening the app again frames every bed, from wherever the map was left.
        app.terminate()
        app.launch()
        // A name tapped while the launch screen still covers the map frames nothing.
        pause(3)
        let names = app.buttons.matching(NSPredicate(format: "label BEGINSWITH %@", "Zoom to "))
        for name in names.allElementsBoundByIndex {
            note("zoom-frames.txt", "\(part) \(bed): \(name.label) \(name.frame)")
        }
        tap("Zoom to " + bed)
        pause(2)
        // On a small phone the largest text leaves the map so little room that part of a framed bed is off it,
        // so look around before pinching closer, which only helps a planting too small to be read.
        for pinches in 0..<3 {
            if pinches > 0 {
                app.pinch(withScale: 1.6, velocity: 1)
                pause(1)
            }
            if lookAround(for: crop) { return }
        }
    }

    /// Drags the map to each side of where it is, until [crop]'s planting can be tapped. Ends where it began
    /// when it never can.
    private func lookAround(for crop: String) -> Bool {
        let planting = elements(containing: crop + ", ").firstMatch
        // A sliver at the edge of the map is listed too, and a tap on it goes to whatever covers it.
        // Nor is one found under the next reminder's bar, where a tap opens To do.
        var isFound: Bool {
            planting.waitForExistence(timeout: 2) && planting.isHittable
                && !isUnderReminderBar(planting.frame.midY)
                && min(planting.frame.width, planting.frame.height) >= 40
        }
        if isFound { return true }
        // Each drag starts where the last one left the map: above, below, back, then left, right and back.
        let drags: [(Double, Double)] = [(0, 0.25), (0, -0.25), (0, -0.25), (0, 0.25),
                                           (0.3, 0), (-0.3, 0), (-0.3, 0), (0.3, 0)]
        for (x, y) in drags {
            drag(from: (0.5 - x / 2, 0.47 - y / 2), to: (0.5 + x / 2, 0.47 + y / 2))
            pause(1)
            // On a slow Mac a drag can land as a tap, and the tray it opens covers the map.
            if app.buttons["Close"].exists {
                app.buttons["Close"].tap()
            }
            if isFound { return true }
        }
        return false
    }

    private func turn(_ orientation: UIDeviceOrientation) {
        XCUIDevice.shared.orientation = orientation
        pause(2)
    }

    private func answerPrompt(allow: Bool) {
        guard isShown("Turn on notifications", wait: 5) else { return }
        shot("notification-prompt")
        tap("Turn on")
        let button = phone.buttons[allow ? "Allow" : "Don’t Allow"]
        if button.waitForExistence(timeout: 20) {
            button.tap()
        } else {
            XCTFail("The phone never asked about notifications")
        }
    }

    /// Adds a 1-foot or smaller planting to open ground and saves it.
    private func plant(_ crop: String, on ground: String, method: String, shots: Bool) {
        let spot = find(ground)?.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
        spot?.tap()
        if !app.buttons["Next"].waitForExistence(timeout: 3) {
            spot?.tap()
        }
        finishPlanting(crop, method: method)
    }

    private func isUnderReminderBar(_ y: CGFloat) -> Bool {
        // The bar is read as one sentence, not by the words it shows.
        let spoken = NSPredicate(format: "label CONTAINS %@ OR label BEGINSWITH %@",
                                 "this week. Next: ", "Next reminder: ")
        let bar = app.descendants(matching: .any).matching(spoken).firstMatch
        return bar.exists && y > bar.frame.minY - 10
    }

    /// Starts a planting on the ground under [neighbor], and says where it tapped.
    @discardableResult
    private func newPlanting(below neighbor: String) -> XCUICoordinate? {
        var spot: XCUICoordinate? {
            find(neighbor)?.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 1.3))
        }
        // At large text the next reminder's bar lies over the foot of the map, and a tap on it opens To do.
        for _ in 0..<3 {
            guard let y = spot?.screenPoint.y, isUnderReminderBar(y) else { break }
            drag(from: (0.5, 0.55), to: (0.5, 0.4))
            pause(1)
        }
        let first = spot
        first?.tap()
        if app.buttons["Next"].waitForExistence(timeout: 3) { return first }
        // A tap on a bed seen from far off frames it instead, which moves the neighbor.
        pause(1)
        let second = spot
        second?.tap()
        return second
    }

    private func finishPlanting(_ crop: String, method: String) {
        tapButton("Next")
        find("e.g. Tomato")
        shot("form-\(crop.lowercased())")
        type(crop, into: "e.g. Tomato")
        scrollAndTap(method)
        scrollAndTap("Save")
    }

    /// Picks tomorrow in the form's date field.
    private func pickTomorrow() {
        let format = DateFormatter()
        format.locale = Locale(identifier: "en_US")
        format.dateFormat = "MMM d, yyyy"
        scrollAndTap(format.string(from: Date()))
        let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
        format.dateFormat = "MMMM d, yyyy"
        // As the keyboard leaves, and then with the picker up.
        shot("date-tapped", audit: false)
        find("Change to next month")
        pause(2)
        shot("date-picker")
        if !isShown(format.string(from: tomorrow), wait: 5) {
            tap("Change to next month")
        }
        tap(format.string(from: tomorrow))
        tap("OK")
    }

    private func logHarvest(details: String? = nil, shots: Bool = false) {
        if !isShown("Log harvest") {
            tap("Details")
        }
        scrollAndTap("Log harvest")
        if shots {
            shot("harvest-form")
        }
        if let details {
            type(details, into: "e.g. a big bowl")
        }
        scrollAndTap("Save")
    }

    private func scan() {
        tap("Scan a packet")
        shot("camera-front", audit: false)
        tap("Take photo")
        find("Back of the packet")
        shot("camera-back")
        tap("Take photo")
        // Reading two photos can take a slow Mac longer than the usual wait.
        find("Filled in from your photos", wait: 30)
        shot("scanned")
        swipeUp()
        shot("scanned-duplicate")
        swipeUp()
        shot("scanned-bottom")
        tap("Close")
        shot("scan-closed")

        scrollAndTap("Scarlet Nantes")
        scrollAndTap("Edit packet")
        scrollAndTap("Scan to fill in")
        tap("Take photo")
        find("Back of the packet")
        tap("Take photo")
        find("blank field")
        shot("scan-to-fill")
    }

    /// The sample camera turned down, to see what the app says then.
    private func refuseCamera() {
        app.terminate()
        app.launchEnvironment["SCAN_REFUSED"] = "1"
        app.launch()
        tap("Seeds")
        tap("Scan a packet")
        pause(1)
        shot("camera-refused")
    }

    private func timing(of type: String) {
        let row = elements(containing: type).firstMatch
        if !row.waitForExistence(timeout: 3) || !row.isHittable {
            swipeUp()
        }
        row.tap()
        shot("timing-\(type.lowercased())")
        closeSheet()
    }
}
