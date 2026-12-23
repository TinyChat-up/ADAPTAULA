import SwiftUI

@main
struct AdaptAulaApp: App {
    @State private var app = AppModel.launch()

    var body: some Scene {
        WindowGroup {
            HomeView()
                .environment(app)
                .tint(.black)
                .preferredColorScheme(.light)
        }
    }
}
