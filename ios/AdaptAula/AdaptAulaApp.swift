import SwiftUI

@main
struct AdaptAulaApp: App {
    @State private var app: AppModel
    @State private var download: ModelDownload

    init() {
        let download = ModelDownload.launch()
        _download = State(initialValue: download)
        _app = State(initialValue: AppModel.launch(download: download))
    }

    var body: some Scene {
        WindowGroup {
            HomeView()
                .environment(app)
                .environment(download)
                .tint(.black)
                .preferredColorScheme(.light)
                .onReceive(NotificationCenter.default.publisher(for: UIApplication.didReceiveMemoryWarningNotification)) { _ in
                    Task { await GemmaTextModel.shared.unload() }
                }
        }
        // iOS despierta la app cuando acaba la descarga; basta con que exista `ModelDownload.shared`.
        .backgroundTask(.urlSession(ModelDownload.sessionID)) {}
    }
}
