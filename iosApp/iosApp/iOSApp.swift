import SwiftUI
import Shared

/// Hosts the shared Compose Multiplatform game (the same Kotlin UI as Android).
struct ComposeView: UIViewControllerRepresentable {
    let onFirstFrame: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        // Store screenshots: `simctl launch … -route timeAttack` opens that screen directly.
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-route"), i + 1 < args.count {
            Nav.shared.navigate(r: args[i + 1])
        }
        return MainViewControllerKt.MainViewController(onFirstFrame: onFirstFrame)
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// The same picture as the launch screen. It covers the game until Compose has drawn, because the empty Compose
/// view is white and would flash between the launch screen and the menu.
struct LaunchCover: View {
    var body: some View {
        ZStack {
            Color("LaunchBackground").ignoresSafeArea()
            Image("LaunchLogo")
        }
        .accessibilityHidden(true)
    }
}

@main
struct iOSApp: App {
    @Environment(\.scenePhase) private var scenePhase
    @State private var gameIsDrawn = false

    init() {
        FirebaseTelemetry.start()
    }

    var body: some Scene {
        WindowGroup {
            ZStack {
                ComposeView(onFirstFrame: { withAnimation(.easeOut(duration: 0.25)) { gameIsDrawn = true } })
                    .ignoresSafeArea()
                if !gameIsDrawn { LaunchCover().transition(.opacity) }
            }
            .preferredColorScheme(.dark)
        }
        .onChange(of: scenePhase) { phase in
            AppLifecycle.shared.update(isActive: phase == .active)
        }
    }
}
