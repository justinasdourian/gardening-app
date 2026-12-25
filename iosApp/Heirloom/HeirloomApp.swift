import Shared
import SwiftUI

@main
struct HeirloomApp: App {
    var body: some Scene {
        WindowGroup {
            SharedApp().ignoresSafeArea()
        }
    }
}

/// The shared Compose app inside SwiftUI.
private struct SharedApp: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        GardenViewControllerKt.gardenViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
