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
        // The simulator has no camera, so the UI test scans pictures from a folder.
        if let folder = ProcessInfo.processInfo.environment["SCAN_SAMPLES"] {
            let isRefused = ProcessInfo.processInfo.environment["SCAN_REFUSED"] != nil
            let camera = SampleCameraSource(folder: folder, isRefused: isRefused)
            GardenViewControllerKt.useCameraSource(source: camera)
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
        guard let windowScene = scene as? UIWindowScene else { return }
        window = UIWindow(windowScene: windowScene)
    }

    // A notification button wakes the app without showing it, and the scene connects all the same. Building the
    // screens then holds up the button's work, long enough for iOS to stop the app first.
    func sceneWillEnterForeground(_ scene: UIKit.UIScene) {
        guard let window, window.rootViewController == nil else { return }
        window.rootViewController = RootViewController()
        window.makeKeyAndVisible()
    }

    func sceneDidBecomeActive(_ scene: UIKit.UIScene) {
        GardenViewControllerKt.appDidBecomeActive()
    }
}

// iOS asks the window's root controller how the status bar looks, so this one holds the screens and answers.
final class RootViewController: UIViewController {
    private var areStatusIconsWhite = false

    override var preferredStatusBarStyle: UIStatusBarStyle {
        areStatusIconsWhite ? .lightContent : .darkContent
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        // Behind the screens until their first frame, so the launch screen's color doesn't flash away.
        view.backgroundColor = UIColor(named: "LaunchBackground")
        let screens = GardenViewControllerKt.gardenViewController { [weak self] areWhite in
            self?.areStatusIconsWhite = areWhite.boolValue
            self?.setNeedsStatusBarAppearanceUpdate()
        }
        addChild(screens)
        screens.view.frame = view.bounds
        screens.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(screens.view)
        screens.didMove(toParent: self)
    }
}
