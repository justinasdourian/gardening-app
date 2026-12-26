import Shared
import UIKit

// A UIKit shell, so that the notification buttons are set up before launch finishes and work with no screen.
@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        NSLog("HLDBG launch state=%d", application.applicationState.rawValue)
        var delay: Int32 = 0
        #if DEBUG
        // Lets the UI test see a notification without waiting for 10 AM.
        delay = ProcessInfo.processInfo.environment["NOTIFY_AFTER_SECONDS"].flatMap(Int32.init) ?? 0
        // The simulator has no camera, so the UI test scans pictures from a folder.
        if let folder = ProcessInfo.processInfo.environment["SCAN_SAMPLES"] {
            GardenViewControllerKt.useCameraSource(source: SampleCameraSource(folder: folder))
        }
        #endif
        GardenViewControllerKt.startNotifications(debugDelaySeconds: delay)
        return true
    }
}

// The shared framework has a Scene of its own, hence UIKit's full names.
final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(
        _ scene: UIKit.UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIKit.UIScene.ConnectionOptions
    ) {
        NSLog("HLDBG scene connects")
        guard let windowScene = scene as? UIWindowScene else { return }
        window = UIWindow(windowScene: windowScene)
    }

    // A notification button wakes the app without showing it, and the scene connects all the same. Building the
    // screens then holds up the button's work, long enough for iOS to stop the app first.
    func sceneWillEnterForeground(_ scene: UIKit.UIScene) {
        guard let window, window.rootViewController == nil else { return }
        NSLog("HLDBG screens built")
        window.rootViewController = GardenViewControllerKt.gardenViewController()
        window.makeKeyAndVisible()
    }

    func sceneDidBecomeActive(_ scene: UIKit.UIScene) {
        GardenViewControllerKt.appDidBecomeActive()
    }
}
