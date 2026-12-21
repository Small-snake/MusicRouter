import SwiftUI
import MusicShared

struct MusicView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }
    func updateUIViewController(_ viewController: UIViewController, context: Context) {}
}

@main struct MusicRouterApp: App {
    var body: some Scene { WindowGroup { MusicView().ignoresSafeArea() } }
}
