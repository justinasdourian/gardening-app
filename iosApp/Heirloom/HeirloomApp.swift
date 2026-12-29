import Shared
import SwiftUI

// The shared framework has names such as Scene of its own.
@main
struct HeirloomApp: SwiftUI.App {
    var body: some SwiftUI.Scene {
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
