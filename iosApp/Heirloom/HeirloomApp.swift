import Shared
import SwiftUI

@main
struct HeirloomApp: App {
    var body: some Scene {
        WindowGroup {
            SharedScreen().ignoresSafeArea()
        }
    }
}

/// The shared Compose screen inside SwiftUI.
private struct SharedScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        ProofViewControllerKt.proofViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
