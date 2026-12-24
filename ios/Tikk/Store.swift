import Foundation
import Observation
import WidgetKit

@MainActor
@Observable
final class TikkStore {
    static let appGroup = "group.com.tikk.app"
    private static let fileName = "TikkData.json"

    var data: TikkData {
        didSet { save() }
    }
    private(set) var loadError: String?
    private var preserveUnreadableFile = false

    init() {
        if let url = Self.dataURL, FileManager.default.fileExists(atPath: url.path) {
            do {
                let bytes = try Data(contentsOf: url)
                data = try JSONDecoder().decode(TikkData.self, from: bytes)
            } catch {
                data = .fresh
                loadError = error.localizedDescription
                preserveUnreadableFile = true
                NSLog("Unable to load Tikk data: %@", error.localizedDescription)
            }
        } else {
            data = .fresh
        }
        updateTodaySnapshot()
    }

    static var dataURL: URL? {
        FileManager.default
            .containerURL(forSecurityApplicationGroupIdentifier: appGroup)?
            .appendingPathComponent(fileName)
    }

    var todayTasks: [TikkTask] {
        let today = Calendar.current.startOfDay(for: .now)
        return data.tasks
            .filter { Calendar.current.isDate($0.dueDate, inSameDayAs: today) }
            .sorted {
                if $0.isDone != $1.isDone { return !$0.isDone }
                if $0.priority != $1.priority { return $0.priority > $1.priority }
                return $0.title.localizedCaseInsensitiveCompare($1.title) == .orderedAscending
            }
    }

    var currentStreak: Int {
        let completedDates = Set(data.dailySnapshots.filter { $0.completedCount > 0 }.map(\.date))
        let formatter = Self.dateFormatter
        var day = Calendar.current.startOfDay(for: .now)
        if !completedDates.contains(formatter.string(from: day)) {
            guard let yesterday = Calendar.current.date(byAdding: .day, value: -1, to: day),
                  completedDates.contains(formatter.string(from: yesterday)) else { return 0 }
            day = yesterday
        }
        var streak = 0
        while completedDates.contains(formatter.string(from: day)) {
            streak += 1
            guard let previous = Calendar.current.date(byAdding: .day, value: -1, to: day) else { break }
            day = previous
        }
        return streak
    }

    func addTask(
        title: String,
        notes: String,
        listID: UUID,
        dueDate: Date,
        reminderAt: Date?,
        priority: Int,
        repeatFrequency: TaskRepeat,
        subtasks: [String],
        planID: UUID?,
        milestoneID: UUID?
    ) {
        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanTitle.isEmpty else { return }
        let task = TikkTask(
            listID: listID,
            title: cleanTitle,
            notes: notes.trimmingCharacters(in: .whitespacesAndNewlines),
            dueDate: Calendar.current.startOfDay(for: dueDate),
            reminderAt: reminderAt,
            priority: priority,
            repeatFrequency: repeatFrequency,
            subtasks: subtasks
                .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
                .filter { !$0.isEmpty }
                .map { TikkSubtask(title: $0) },
            planID: planID,
            milestoneID: milestoneID
        )
        data.tasks.append(task)
        ReminderScheduler.schedule(task: task)
        updateTodaySnapshot()
    }

    func updateTask(_ updated: TikkTask) {
        guard let index = data.tasks.firstIndex(where: { $0.id == updated.id }) else { return }
        ReminderScheduler.cancel(taskID: updated.id)
        data.tasks[index] = updated
        ReminderScheduler.schedule(task: updated)
        updateTodaySnapshot()
    }

    func toggleTask(_ taskID: UUID) {
        guard let index = data.tasks.firstIndex(where: { $0.id == taskID }) else { return }
        let wasDone = data.tasks[index].isDone
        data.tasks[index].isDone.toggle()
        data.tasks[index].completedAt = data.tasks[index].isDone ? .now : nil
        if data.tasks[index].isDone {
            data.tasks[index].subtasks = data.tasks[index].subtasks.map {
                var subtask = $0
                subtask.isDone = true
                return subtask
            }
            completeLinkedMilestone(for: data.tasks[index])
            makeNextOccurrence(from: data.tasks[index])
            ReminderScheduler.cancel(taskID: taskID)
        } else if wasDone {
            data.tasks[index].subtasks = data.tasks[index].subtasks.map {
                var subtask = $0
                subtask.isDone = false
                return subtask
            }
            ReminderScheduler.schedule(task: data.tasks[index])
        }
        updateTodaySnapshot()
    }

    func toggleSubtask(taskID: UUID, subtaskID: UUID) {
        guard let taskIndex = data.tasks.firstIndex(where: { $0.id == taskID }),
              let subtaskIndex = data.tasks[taskIndex].subtasks.firstIndex(where: { $0.id == subtaskID }) else { return }
        data.tasks[taskIndex].subtasks[subtaskIndex].isDone.toggle()
        let allDone = data.tasks[taskIndex].subtasks.allSatisfy(\.isDone)
        data.tasks[taskIndex].isDone = allDone
        data.tasks[taskIndex].completedAt = allDone ? .now : nil
        updateTodaySnapshot()
    }

    func deleteTask(_ taskID: UUID) {
        ReminderScheduler.cancel(taskID: taskID)
        data.tasks.removeAll { $0.id == taskID }
        updateTodaySnapshot()
    }

    func addList(name: String, emoji: String) {
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanName.isEmpty else { return }
        data.lists.append(TikkList(name: cleanName, emoji: emoji.isEmpty ? "🗂️" : emoji))
    }

    func deleteList(_ listID: UUID) {
        guard data.lists.count > 1,
              let list = data.lists.first(where: { $0.id == listID }),
              list.name != "Today" else { return }
        guard let fallback = data.lists.first(where: { $0.id != listID })?.id else { return }
        data.tasks = data.tasks.map { task in
            var updated = task
            if updated.listID == listID { updated.listID = fallback }
            return updated
        }
        data.lists.removeAll { $0.id == listID }
    }

    func addPlan(title: String, targetDate: Date?) {
        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanTitle.isEmpty else { return }
        data.plans.append(TikkPlan(title: cleanTitle, targetDate: targetDate))
    }

    func addMilestone(planID: UUID, title: String) {
        guard let index = data.plans.firstIndex(where: { $0.id == planID }) else { return }
        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanTitle.isEmpty else { return }
        data.plans[index].milestones.append(TikkMilestone(title: cleanTitle))
    }

    func toggleMilestone(planID: UUID, milestoneID: UUID) {
        guard let planIndex = data.plans.firstIndex(where: { $0.id == planID }),
              let milestoneIndex = data.plans[planIndex].milestones.firstIndex(where: { $0.id == milestoneID }) else { return }
        data.plans[planIndex].milestones[milestoneIndex].isDone.toggle()
        let milestones = data.plans[planIndex].milestones
        data.plans[planIndex].isAchieved = !milestones.isEmpty && milestones.allSatisfy(\.isDone)
    }

    func restore(_ restoredData: TikkData) {
        ReminderScheduler.cancelAll()
        preserveUnreadableFile = false
        loadError = nil
        data = restoredData
        data.tasks.forEach(ReminderScheduler.schedule)
        updateTodaySnapshot()
    }

    func replaceUnreadableDataWithFreshStart() {
        guard preserveUnreadableFile else { return }
        preserveUnreadableFile = false
        loadError = nil
        data = .fresh
        updateTodaySnapshot()
    }

    func save() {
        guard !preserveUnreadableFile else { return }
        guard let url = Self.dataURL else {
            NSLog("Tikk shared data container is unavailable")
            return
        }
        do {
            try FileManager.default.createDirectory(
                at: url.deletingLastPathComponent(),
                withIntermediateDirectories: true
            )
            let encoder = JSONEncoder()
            encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
            try encoder.encode(data).write(to: url, options: .atomic)
            WidgetCenter.shared.reloadAllTimelines()
        } catch {
            NSLog("Unable to save Tikk data: %@", error.localizedDescription)
        }
    }

    private func makeNextOccurrence(from task: TikkTask) {
        guard task.repeatFrequency != .never else { return }
        let interval = task.repeatFrequency == .daily ? 1 : 7
        guard let nextDate = Calendar.current.date(byAdding: .day, value: interval, to: task.dueDate) else { return }
        var next = task
        next.id = UUID()
        next.dueDate = nextDate
        next.isDone = false
        next.completedAt = nil
        next.subtasks = task.subtasks.map { TikkSubtask(title: $0.title) }
        data.tasks.append(next)
        ReminderScheduler.schedule(task: next)
    }

    private func completeLinkedMilestone(for task: TikkTask) {
        guard let planID = task.planID, let milestoneID = task.milestoneID,
              let planIndex = data.plans.firstIndex(where: { $0.id == planID }),
              let milestoneIndex = data.plans[planIndex].milestones.firstIndex(where: { $0.id == milestoneID }) else { return }
        data.plans[planIndex].milestones[milestoneIndex].isDone = true
        let milestones = data.plans[planIndex].milestones
        data.plans[planIndex].isAchieved = !milestones.isEmpty && milestones.allSatisfy(\.isDone)
    }

    private func updateTodaySnapshot() {
        let today = Self.dateFormatter.string(from: .now)
        let completed = data.tasks.filter {
            Calendar.current.isDate($0.dueDate, inSameDayAs: .now) && $0.isDone
        }.count
        if let index = data.dailySnapshots.firstIndex(where: { $0.date == today }) {
            data.dailySnapshots[index].completedCount = completed
        } else {
            data.dailySnapshots.append(DailySnapshot(date: today, completedCount: completed))
        }
    }

    private static let dateFormatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone.current
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter
    }()
}
