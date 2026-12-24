import SwiftUI

@main
struct TikkApp: App {
    @State private var store = TikkStore()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environment(store)
                .preferredColorScheme(store.data.darkMode ? .dark : nil)
        }
    }
}
