import Foundation

enum TaskRepeat: String, CaseIterable, Codable, Identifiable {
    case never
    case daily
    case weekly

    var id: String { rawValue }

    var title: String {
        switch self {
        case .never: return "Does not repeat"
        case .daily: return "Every day"
        case .weekly: return "Every week"
        }
    }
}

struct TikkList: Identifiable, Codable, Equatable {
    var id = UUID()
    var name: String
    var emoji: String
    var colorHex: String = "#5B7CFF"
}

struct TikkSubtask: Identifiable, Codable, Equatable {
    var id = UUID()
    var title: String
    var isDone = false
}

struct TikkTask: Identifiable, Codable, Equatable {
    var id = UUID()
    var listID: UUID
    var title: String
    var notes = ""
    var isDone = false
    var completedAt: Date?
    var dueDate = Calendar.current.startOfDay(for: .now)
    var reminderAt: Date?
    var priority = 0
    var repeatFrequency: TaskRepeat = .never
    var subtasks: [TikkSubtask] = []
    var planID: UUID?
    var milestoneID: UUID?
}

struct TikkMilestone: Identifiable, Codable, Equatable {
    var id = UUID()
    var title: String
    var isDone = false
    var dueDate: Date?
}

struct TikkPlan: Identifiable, Codable, Equatable {
    var id = UUID()
    var title: String
    var notes = ""
    var targetDate: Date?
    var isAchieved = false
    var milestones: [TikkMilestone] = []
}

struct DailySnapshot: Identifiable, Codable, Equatable {
    var id: String { date }
    var date: String
    var completedCount: Int
}

struct TikkData: Codable {
    var lists: [TikkList]
    var tasks: [TikkTask] = []
    var plans: [TikkPlan] = []
    var dailySnapshots: [DailySnapshot] = []
    var darkMode = false
    var onboardingComplete = false

    static var fresh: TikkData {
        TikkData(lists: [
            TikkList(name: "Today", emoji: "☀️"),
            TikkList(name: "Personal", emoji: "🏠")
        ])
    }
}
