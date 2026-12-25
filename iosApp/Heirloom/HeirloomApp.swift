import Shared
import UIKit

// A UIKit shell, so that the notification buttons are set up before launch finishes and work with no screen.
@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        var delay: Int32 = 0
        #if DEBUG
        // Lets the UI test see a notification without waiting for 10 AM.
        delay = ProcessInfo.processInfo.environment["NOTIFY_AFTER_SECONDS"].flatMap(Int32.init) ?? 0
        #endif
        GardenViewControllerKt.startNotifications(debugDelaySeconds: delay)
        #if DEBUG
        let environment = ProcessInfo.processInfo.environment
        if let folder = environment["SPIKE_FOLDER"], let output = environment["SPIKE_OUTPUT"] {
            VisionSpikeKt.spikeReadSamples(folder: folder, output: output)
        }
        #endif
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
        guard let windowScene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = GardenViewControllerKt.gardenViewController()
        window.makeKeyAndVisible()
        self.window = window
    }

    func sceneDidBecomeActive(_ scene: UIKit.UIScene) {
        GardenViewControllerKt.appDidBecomeActive()
    }
}
