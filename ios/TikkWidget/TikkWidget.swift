import SwiftUI
import WidgetKit

private struct WidgetTask: Decodable {
    let title: String
    let isDone: Bool
    let dueDate: Date
}

private struct WidgetData: Decodable {
    let tasks: [WidgetTask]
}

private struct ProgressEntry: TimelineEntry {
    let date: Date
    let completed: Int
    let total: Int

    var progress: Double {
        total == 0 ? 0 : Double(completed) / Double(total)
    }
}

private struct ProgressProvider: TimelineProvider {
    func placeholder(in context: Context) -> ProgressEntry {
        ProgressEntry(date: .now, completed: 2, total: 5)
    }

    func getSnapshot(in context: Context, completion: @escaping (ProgressEntry) -> Void) {
        completion(makeEntry())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<ProgressEntry>) -> Void) {
        let entry = makeEntry()
        let refresh = Calendar.current.date(byAdding: .hour, value: 1, to: .now) ?? .now.addingTimeInterval(3600)
        completion(Timeline(entries: [entry], policy: .after(refresh)))
    }

    private func makeEntry() -> ProgressEntry {
        guard let url = FileManager.default
            .containerURL(forSecurityApplicationGroupIdentifier: "group.com.tikk.app")?
            .appendingPathComponent("TikkData.json") else {
            return ProgressEntry(date: .now, completed: 0, total: 0)
        }
        guard FileManager.default.fileExists(atPath: url.path) else {
            return ProgressEntry(date: .now, completed: 0, total: 0)
        }
        do {
            let bytes = try Data(contentsOf: url)
            let data = try JSONDecoder().decode(WidgetData.self, from: bytes)
            let today = data.tasks.filter { Calendar.current.isDateInToday($0.dueDate) }
            return ProgressEntry(date: .now, completed: today.filter(\.isDone).count, total: today.count)
        } catch {
            NSLog("Unable to read Tikk widget data: %@", error.localizedDescription)
            return ProgressEntry(date: .now, completed: 0, total: 0)
        }
    }
}

private struct ProgressWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: ProgressEntry

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack {
                Text("🫧").font(.title2)
                Spacer()
                Text("\(entry.completed)/\(entry.total)")
                    .font(.caption.monospacedDigit().weight(.semibold))
                    .foregroundStyle(.secondary)
            }
            Text(entry.total == 0 ? "A fresh start" : "Today's progress")
                .font(.headline)
                .lineLimit(1)
            ProgressView(value: entry.progress)
                .tint(Color(red: 0.36, green: 0.49, blue: 1))
            if family != .systemSmall {
                Text("One tick at a time.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .padding()
        .containerBackground(.background, for: .widget)
    }
}

@main
struct TikkProgressWidget: Widget {
    let kind = "TikkProgressWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: ProgressProvider()) { entry in
            ProgressWidgetView(entry: entry)
        }
        .configurationDisplayName("Tikk Progress")
        .description("A little reminder of how far you’ve come today.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}
