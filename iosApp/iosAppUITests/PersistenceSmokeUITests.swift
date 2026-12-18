import XCTest

final class PersistenceSmokeUITests: XCTestCase {

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    @MainActor
    func testSeededExercisesCustomPatternAndSettingsPersistAcrossColdRelaunch() throws {
        let app = XCUIApplication()
        app.launch()

        // 1. Verify default seeded exercises render from Room KMP prepopulation.
        let homeTitle = app.staticTexts["Breathing Exercises"]
        XCTAssertTrue(homeTitle.waitForExistence(timeout: 15), "Expected Breathing Exercises title")

        let equalBreathing = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Equal Breathing"))
            .firstMatch
        XCTAssertTrue(equalBreathing.waitForExistence(timeout: 10), "Expected Equal Breathing seeded card")

        let boxBreathing = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Box Breathing"))
            .firstMatch
        XCTAssertTrue(boxBreathing.waitForExistence(timeout: 5), "Expected Box Breathing seeded card")

        // 2. Navigate to Custom tab and create a custom breathing pattern (Room persistence).
        let customTab = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "Custom"))
            .firstMatch
        XCTAssertTrue(customTab.waitForExistence(timeout: 5), "Expected Custom tab")
        customTab.tap()

        let createCard = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "New Pattern"))
            .firstMatch
        XCTAssertTrue(createCard.waitForExistence(timeout: 8), "Expected New Pattern card")
        createCard.tap()

        let patternName = "iOS Calm"
        let nameField = app.textViews
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Pattern Name"))
            .firstMatch
        XCTAssertTrue(nameField.waitForExistence(timeout: 8), "Expected Pattern Name text view")
        nameField.tap()
        nameField.typeText(patternName)

        let doneKey = app.keyboards.buttons["done"]
        let returnKey = app.keyboards.buttons["return"]
        if doneKey.exists && doneKey.isHittable {
            doneKey.tap()
        } else if returnKey.exists && returnKey.isHittable {
            returnKey.tap()
        }

        let saveButton = app.buttons["Save"]
        XCTAssertTrue(saveButton.waitForExistence(timeout: 5), "Expected Save button")
        saveButton.tap()

        let savedPatternPredicate = NSPredicate(format: "label CONTAINS[c] %@", patternName)
        let savedPatternCard = app.descendants(matching: .any).matching(savedPatternPredicate).firstMatch
        XCTAssertTrue(savedPatternCard.waitForExistence(timeout: 10), "Created custom pattern should appear")

        // 3. Open Settings, verify iOS-appropriate copy (no Google Play / Dynamic Color), and toggle a DataStore pref.
        let settingsButton = app.buttons["Settings"]
        XCTAssertTrue(settingsButton.waitForExistence(timeout: 5), "Expected Settings button")
        settingsButton.tap()

        let settingsTitle = app.staticTexts["Settings"]
        XCTAssertTrue(settingsTitle.waitForExistence(timeout: 8), "Expected Settings title")

        let googlePlayRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Google Play"))
            .firstMatch
        XCTAssertFalse(googlePlayRow.exists, "Google Play copy must not appear on iOS")

        let dynamicColorRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Dynamic Color"))
            .firstMatch
        XCTAssertFalse(dynamicColorRow.exists, "Dynamic Color copy must not appear on iOS")

        let startInstantlyPredicate = NSPredicate(format: "label CONTAINS[c] %@", "Start Instantly")
        let startInstantlySwitch = app.switches.matching(startInstantlyPredicate).firstMatch
        for _ in 0..<3 where !startInstantlySwitch.isHittable {
            app.swipeUp()
        }
        XCTAssertTrue(startInstantlySwitch.waitForExistence(timeout: 5), "Expected Start Instantly switch")
        let initialSwitchValue = (startInstantlySwitch.value as? String) ?? ""
        startInstantlySwitch.tap()

        let toggledExpectation = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "value != %@", initialSwitchValue),
            object: startInstantlySwitch
        )
        wait(for: [toggledExpectation], timeout: 5)
        let toggledValue = (startInstantlySwitch.value as? String) ?? ""
        XCTAssertNotEqual(initialSwitchValue, toggledValue, "Start Instantly toggle should change state")

        // Verify About screen shows App Store copy.
        let aboutRow = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "About Simple Breathe"))
            .firstMatch
        for _ in 0..<4 where !aboutRow.isHittable {
            app.swipeUp()
        }
        XCTAssertTrue(aboutRow.waitForExistence(timeout: 5), "Expected About Simple Breathe row")
        aboutRow.tap()

        let appStoreRate = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label CONTAINS[c] %@", "Rate on the App Store"))
            .firstMatch
        XCTAssertTrue(appStoreRate.waitForExistence(timeout: 8), "Expected Rate on the App Store on About screen")

        let backButton = app.buttons["Back"]
        XCTAssertTrue(backButton.waitForExistence(timeout: 5))
        backButton.tap()
        XCTAssertTrue(settingsTitle.waitForExistence(timeout: 5))
        backButton.tap()

        // 4. Cold relaunch and verify both Room custom pattern and DataStore toggle persisted to disk.
        app.terminate()
        app.launch()

        XCTAssertTrue(homeTitle.waitForExistence(timeout: 15), "Expected Breathing Exercises after cold relaunch")
        customTab.tap()
        let reloadedPattern = app.descendants(matching: .any).matching(savedPatternPredicate).firstMatch
        XCTAssertTrue(reloadedPattern.waitForExistence(timeout: 10), "Custom pattern must survive cold relaunch")

        settingsButton.tap()
        XCTAssertTrue(settingsTitle.waitForExistence(timeout: 8))
        let reloadedSwitch = app.switches.matching(startInstantlyPredicate).firstMatch
        for _ in 0..<3 where !reloadedSwitch.exists {
            app.swipeUp()
        }
        XCTAssertTrue(reloadedSwitch.waitForExistence(timeout: 5))
        XCTAssertEqual(
            (reloadedSwitch.value as? String) ?? "",
            toggledValue,
            "DataStore preference must survive cold relaunch"
        )

        // 5. Return to Default tab and smoke-test launching & exiting a breathing session.
        backButton.tap()
        let defaultTab = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "Default"))
            .firstMatch
        XCTAssertTrue(defaultTab.waitForExistence(timeout: 5))
        defaultTab.tap()

        XCTAssertTrue(equalBreathing.waitForExistence(timeout: 8))
        equalBreathing.tap()

        let pauseButton = app.buttons["Pause"]
        XCTAssertTrue(pauseButton.waitForExistence(timeout: 10), "Expected Pause button in active session")
        pauseButton.tap()

        let resumeButton = app.buttons["Resume"]
        XCTAssertTrue(resumeButton.waitForExistence(timeout: 5), "Expected Resume button after pausing")

        backButton.tap()
        XCTAssertTrue(homeTitle.waitForExistence(timeout: 8), "Expected return to Breathing Exercises after session exit")
    }
}
