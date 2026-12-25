#if DEBUG
import Shared
import UIKit

// The simulator has no camera. This one shows and returns the two sample pictures in a folder, front then back.
final class SampleCameraSource: NSObject, IosCameraSource {
    private let folder: String

    init(folder: String) {
        self.folder = folder
    }

    var hasCamera: Bool { true }

    var isAllowed: Bool { true }

    func ask(onAnswer: @escaping (KotlinBoolean) -> Void) {
        onAnswer(KotlinBoolean(bool: true))
    }

    func openCamera() -> IosCamera {
        SampleCamera(folder: folder)
    }
}

private final class SampleCamera: NSObject, IosCamera {
    private let pictures: [UIImage]
    private let preview = UIImageView()
    private var shots = 0

    init(folder: String) {
        pictures = ["front", "back"].compactMap {
            UIImage(contentsOfFile: "\(folder)/sample-packet-\($0).png")
        }
        super.init()
        preview.contentMode = .scaleAspectFill
        preview.clipsToBounds = true
        preview.image = pictures.first
    }

    var view: UIView { preview }

    func start() {}

    func stop() {}

    func setFlash(isOn: Bool) {}

    func takePhoto(onExposed: @escaping (UIImage?) -> Void, onPhoto: @escaping (UIImage?) -> Void) {
        let picture = pictures.isEmpty ? nil : pictures[shots % pictures.count]
        shots += 1
        DispatchQueue.main.async {
            onExposed(picture)
            onPhoto(picture)
            self.preview.image = self.pictures.isEmpty ? nil : self.pictures[self.shots % self.pictures.count]
        }
    }
}
#endif
