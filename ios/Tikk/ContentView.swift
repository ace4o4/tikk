import SwiftUI
import UIKit
import UniformTypeIdentifiers

struct ContentView: View {
    @Environment(TikkStore.self) private var store
    @State private var selectedTab = "Today"
    @State private var selectedTask: TikkTask?
    @State private var showingNewTask = false
    @State private var showingOnboarding = false
    @State private var showingLoadError = false

    var body: some View {
        TabView(selection: $selectedTab) {
            HomeView(selectedTask: $selectedTask, showingNewTask: $showingNewTask)
                .tabItem { Label("Today", systemImage: "checkmark.circle") }
                .tag("Today")
            PlansView()
                .tabItem { Label("Plans", systemImage: "scope") }
                .tag("Plans")
            StatsView()
                .tabItem { Label("Stats", systemImage: "chart.bar.xaxis") }
                .tag("Stats")
            SettingsView()
                .tabItem { Label("Settings", systemImage: "slider.horizontal.3") }
                .tag("Settings")
        }
        .tint(Color(hex: "#5B7CFF"))
        .sheet(isPresented: $showingNewTask) {
            TaskEditorView()
                .presentationDetents([.large])
        }
        .sheet(item: $selectedTask) { task in
            TaskEditorView(task: task)
                .presentationDetents([.large])
        }
        .fullScreenCover(isPresented: $showingOnboarding) {
            OnboardingView {
                store.data.onboardingComplete = true
                showingOnboarding = false
            }
        }
        .onAppear {
            showingOnboarding = !store.data.onboardingComplete
            showingLoadError = store.loadError != nil
        }
        .alert("Saved data could not be read", isPresented: $showingLoadError) {
            Button("Keep existing file", role: .cancel) {}
            Button("Start fresh", role: .destructive) {
                store.replaceUnreadableDataWithFreshStart()
            }
        } message: {
            Text("Tikk could not read its saved data: \(store.loadError ?? "unknown error"). The original file is being preserved. Choose Start fresh only if you want to replace it.")
        }
    }
}

private struct HomeView: View {
    @Environment(TikkStore.self) private var store
    @Binding var selectedTask: TikkTask?
    @Binding var showingNewTask: Bool
    @State private var selectedListID: UUID?
    @State private var selectedDate = Calendar.current.startOfDay(for: .now)

    private var visibleTasks: [TikkTask] {
        let tasks = store.data.tasks
            .filter { Calendar.current.isDate($0.dueDate, inSameDayAs: selectedDate) }
            .sorted {
                if $0.isDone != $1.isDone { return !$0.isDone }
                if $0.priority != $1.priority { return $0.priority > $1.priority }
                return $0.title.localizedCaseInsensitiveCompare($1.title) == .orderedAscending
            }
        guard let selectedListID else { return tasks }
        return tasks.filter { $0.listID == selectedListID }
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack {
                        Button {
                            selectedDate = Calendar.current.date(byAdding: .day, value: -1, to: selectedDate) ?? selectedDate
                        } label: {
                            Image(systemName: "chevron.left")
                        }
                        .accessibilityLabel("Previous day")
                        Spacer()
                        DatePicker("Selected day", selection: $selectedDate, displayedComponents: .date)
                            .labelsHidden()
                            .datePickerStyle(.compact)
                        Spacer()
                        Button {
                            selectedDate = Calendar.current.date(byAdding: .day, value: 1, to: selectedDate) ?? selectedDate
                        } label: {
                            Image(systemName: "chevron.right")
                        }
                        .accessibilityLabel("Next day")
                    }
                    .listRowBackground(Color.clear)
                }

                Section {
                    HStack(alignment: .center, spacing: 14) {
                        ZStack {
                            Circle().fill(Color(hex: "#5B7CFF").opacity(0.16))
                            Text("🫧").font(.system(size: 31))
                        }
                        .frame(width: 58, height: 58)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(greeting).font(.headline)
                            Text("One tick at a time.")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text("\(store.currentStreak)🔥")
                            .font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 11)
                            .padding(.vertical, 8)
                            .background(.thinMaterial, in: Capsule())
                    }
                    .listRowBackground(Color.clear)
                    .padding(.vertical, 4)
                }

                Section {
                    let total = visibleTasks.count
                    let completed = visibleTasks.filter(\.isDone).count
                    VStack(alignment: .leading, spacing: 9) {
                        HStack {
                            Text(Calendar.current.isDateInToday(selectedDate) ? "Today's progress" : "Daily progress")
                                .font(.subheadline.weight(.semibold))
                            Spacer()
                            Text("\(completed) / \(total)")
                                .font(.subheadline.monospacedDigit())
                                .foregroundStyle(.secondary)
                        }
                        ProgressView(value: total == 0 ? 0 : Double(completed) / Double(total))
                            .tint(Color(hex: "#5B7CFF"))
                    }
                    .listRowBackground(Color.clear)
                }

                Section {
                    if store.data.lists.count > 1 {
                        Picker("List", selection: $selectedListID) {
                            Text("All lists").tag(Optional<UUID>.none)
                            ForEach(store.data.lists) { list in
                                Text("\(list.emoji) \(list.name)").tag(Optional(list.id))
                            }
                        }
                        .pickerStyle(.menu)
                    }

                    if visibleTasks.isEmpty {
                        ContentUnavailableView(
                            "A little breathing room",
                            systemImage: "sparkles",
                            description: Text("Add a task when you’re ready.")
                        )
                        .listRowBackground(Color.clear)
                    } else {
                        ForEach(visibleTasks) { task in
                            TaskRowView(task: task) {
                                store.toggleTask(task.id)
                            } onOpen: {
                                selectedTask = task
                            } onToggleSubtask: { subtaskID in
                                store.toggleSubtask(taskID: task.id, subtaskID: subtaskID)
                            }
                            .swipeActions {
                                Button(role: .destructive) {
                                    store.deleteTask(task.id)
                                } label: {
                                    Label("Delete", systemImage: "trash")
                                }
                            }
                        }
                    }
                } header: { Text(selectedDate.formatted(date: .complete, time: .omitted)) }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Tikk")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showingNewTask = true
                    } label: {
                        Image(systemName: "plus")
                            .fontWeight(.semibold)
                    }
                    .accessibilityLabel("Add task")
                }
            }
        }
    }

    private var greeting: String {
        switch Calendar.current.component(.hour, from: .now) {
        case 5..<12: return "Good morning"
        case 12..<17: return "Good afternoon"
        default: return "Good evening"
        }
    }
}

private struct TaskRowView: View {
    let task: TikkTask
    let onToggle: () -> Void
    let onOpen: () -> Void
    let onToggleSubtask: (UUID) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            HStack(spacing: 12) {
                Button(action: onToggle) {
                    Image(systemName: task.isDone ? "checkmark.circle.fill" : "circle")
                        .font(.title3)
                        .foregroundStyle(task.isDone ? Color(hex: "#5B7CFF") : Color.secondary)
                }
                .buttonStyle(.plain)
                Button(action: onOpen) {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(task.title)
                            .strikethrough(task.isDone)
                            .foregroundStyle(task.isDone ? .secondary : .primary)
                        if !task.notes.isEmpty {
                            Text(task.notes).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(.plain)
                if task.priority > 0 {
                    Image(systemName: "flag.fill")
                        .font(.caption)
                        .foregroundStyle(task.priority > 1 ? .red : .orange)
                }
                if task.repeatFrequency != .never {
                    Image(systemName: "repeat")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            if !task.subtasks.isEmpty {
                ForEach(task.subtasks) { subtask in
                    Button {
                        onToggleSubtask(subtask.id)
                    } label: {
                        HStack(spacing: 9) {
                            Image(systemName: subtask.isDone ? "checkmark.square.fill" : "square")
                                .foregroundStyle(subtask.isDone ? Color(hex: "#5B7CFF") : Color.secondary)
                            Text(subtask.title)
                                .strikethrough(subtask.isDone)
                                .foregroundStyle(.secondary)
                        }
                        .font(.subheadline)
                        .padding(.leading, 34)
                    }
                    .buttonStyle(.plain)
                }
            }
            if let reminderAt = task.reminderAt {
                Label(reminderAt.formatted(date: .omitted, time: .shortened), systemImage: "bell")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .padding(.leading, 34)
            }
        }
        .padding(.vertical, 5)
    }
}

private struct TaskEditorView: View {
    @Environment(TikkStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    let task: TikkTask?

    @State private var title: String
    @State private var notes: String
    @State private var listID: UUID?
    @State private var dueDate: Date
    @State private var hasReminder: Bool
    @State private var reminderAt: Date
    @State private var priority: Int
    @State private var repeatFrequency: TaskRepeat
    @State private var subtasksText: String
    @State private var planID: UUID?
    @State private var milestoneID: UUID?
    @State private var reminderError: String?

    init(task: TikkTask? = nil) {
        self.task = task
        _title = State(initialValue: task?.title ?? "")
        _notes = State(initialValue: task?.notes ?? "")
        _listID = State(initialValue: task?.listID)
        _dueDate = State(initialValue: task?.dueDate ?? .now)
        _hasReminder = State(initialValue: task?.reminderAt != nil)
        _reminderAt = State(
            initialValue: task?.reminderAt
                ?? Calendar.current.date(bySettingHour: 18, minute: 0, second: 0, of: .now)
                ?? .now
        )
        _priority = State(initialValue: task?.priority ?? 0)
        _repeatFrequency = State(initialValue: task?.repeatFrequency ?? .never)
        _subtasksText = State(initialValue: task?.subtasks.map(\.title).joined(separator: "\n") ?? "")
        _planID = State(initialValue: task?.planID)
        _milestoneID = State(initialValue: task?.milestoneID)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Task") {
                    TextField("What needs doing?", text: $title)
                    TextField("Notes (optional)", text: $notes, axis: .vertical)
                        .lineLimit(2...5)
                    Picker("List", selection: $listID) {
                        ForEach(store.data.lists) { list in
                            Text("\(list.emoji) \(list.name)").tag(Optional(list.id))
                        }
                    }
                    DatePicker("Due date", selection: $dueDate, displayedComponents: .date)
                    Picker("Priority", selection: $priority) {
                        Text("Normal").tag(0)
                        Text("Important").tag(1)
                        Text("Urgent").tag(2)
                    }
                    Picker("Repeat", selection: $repeatFrequency) {
                        ForEach(TaskRepeat.allCases) { frequency in
                            Text(frequency.title).tag(frequency)
                        }
                    }
                }
                Section("Reminder") {
                    Toggle("Remind me", isOn: $hasReminder)
                        .onChange(of: hasReminder) {
                            guard hasReminder else { return }
                            Task {
                                do {
                                    let granted = try await ReminderScheduler.requestPermission()
                                    if !granted {
                                        reminderError = "Allow notifications for Tikk in Settings to receive reminders."
                                    }
                                } catch {
                                    reminderError = error.localizedDescription
                                }
                            }
                        }
                    if hasReminder {
                        DatePicker("Time", selection: $reminderAt, displayedComponents: .hourAndMinute)
                    }
                }
                Section("Plan") {
                    Picker("Link to plan", selection: $planID) {
                        Text("None").tag(Optional<UUID>.none)
                        ForEach(store.data.plans.filter { !$0.isAchieved }) { plan in
                            Text(plan.title).tag(Optional(plan.id))
                        }
                    }
                    if let planID, let plan = store.data.plans.first(where: { $0.id == planID }) {
                        Picker("Milestone", selection: $milestoneID) {
                            Text("None").tag(Optional<UUID>.none)
                            ForEach(plan.milestones) { milestone in
                                Text(milestone.title).tag(Optional(milestone.id))
                            }
                        }
                    }
                }
                Section("Subtasks") {
                    TextField("Add one subtask per line", text: $subtasksText, axis: .vertical)
                        .lineLimit(3...7)
                }
                if task != nil {
                    Section {
                        Button("Delete task", role: .destructive) {
                            if let task { store.deleteTask(task.id) }
                            dismiss()
                        }
                    }
                }
            }
            .navigationTitle(task == nil ? "New task" : "Edit task")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveTask() }
                        .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
            .onAppear {
                if listID == nil { listID = store.data.lists.first?.id }
            }
            .onChange(of: planID) {
                milestoneID = nil
            }
            .alert("Reminders unavailable", isPresented: Binding(
                get: { reminderError != nil },
                set: { if !$0 { reminderError = nil } }
            )) {
                Button("OK", role: .cancel) { reminderError = nil }
            } message: {
                Text(reminderError ?? "")
            }
        }
    }

    private func saveTask() {
        let subtasks = subtasksText.components(separatedBy: .newlines)
        if var updated = task {
            updated.title = title.trimmingCharacters(in: .whitespacesAndNewlines)
            updated.notes = notes
            updated.listID = listID ?? store.data.lists[0].id
            updated.dueDate = Calendar.current.startOfDay(for: dueDate)
            updated.reminderAt = hasReminder ? reminderDate : nil
            updated.priority = priority
            updated.repeatFrequency = repeatFrequency
            updated.planID = planID
            updated.milestoneID = milestoneID
            let oldSubtasks = updated.subtasks
            updated.subtasks = subtasks
                .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
                .filter { !$0.isEmpty }
                .map { text in oldSubtasks.first(where: { $0.title == text }) ?? TikkSubtask(title: text) }
            store.updateTask(updated)
        } else {
            store.addTask(
                title: title,
                notes: notes,
                listID: listID ?? store.data.lists[0].id,
                dueDate: dueDate,
                reminderAt: hasReminder ? reminderDate : nil,
                priority: priority,
                repeatFrequency: repeatFrequency,
                subtasks: subtasks,
                planID: planID,
                milestoneID: milestoneID
            )
        }
        dismiss()
    }

    private var reminderDate: Date {
        let time = Calendar.current.dateComponents([.hour, .minute], from: reminderAt)
        return Calendar.current.date(
            bySettingHour: time.hour ?? 18,
            minute: time.minute ?? 0,
            second: 0,
            of: dueDate
        ) ?? dueDate
    }
}

private struct PlansView: View {
    @Environment(TikkStore.self) private var store
    @State private var showingNewPlan = false
    @State private var planTitle = ""
    @State private var selectedPlanID: UUID?
    @State private var milestoneTitle = ""
    @State private var showingMilestone = false

    var body: some View {
        NavigationStack {
            List {
                if store.data.plans.isEmpty {
                    ContentUnavailableView(
                        "Make room for a big goal",
                        systemImage: "scope",
                        description: Text("Break a plan into small milestones.")
                    )
                    .listRowBackground(Color.clear)
                }
                ForEach(store.data.plans) { plan in
                    Section {
                        HStack {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(plan.title).font(.headline)
                                if let targetDate = plan.targetDate {
                                    Text("Target \(targetDate.formatted(date: .abbreviated, time: .omitted))")
                                        .font(.caption).foregroundStyle(.secondary)
                                }
                            }
                            Spacer()
                            if plan.isAchieved {
                                Image(systemName: "checkmark.seal.fill").foregroundStyle(.green)
                            } else {
                                Text("\(plan.milestones.filter(\.isDone).count)/\(plan.milestones.count)")
                                    .font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                            }
                        }
                        if !plan.milestones.isEmpty {
                            ProgressView(
                                value: Double(plan.milestones.filter(\.isDone).count),
                                total: Double(max(1, plan.milestones.count))
                            )
                            .tint(Color(hex: "#5B7CFF"))
                        }
                        ForEach(plan.milestones) { milestone in
                            Button {
                                store.toggleMilestone(planID: plan.id, milestoneID: milestone.id)
                            } label: {
                                Label(milestone.title, systemImage: milestone.isDone ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(milestone.isDone ? .secondary : .primary)
                                    .strikethrough(milestone.isDone)
                            }
                        }
                        Button {
                            selectedPlanID = plan.id
                            showingMilestone = true
                        } label: {
                            Label("Add milestone", systemImage: "plus")
                                .font(.subheadline)
                        }
                    } header: {
                        Text(plan.isAchieved ? "Completed" : "In progress")
                    }
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Plans")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        planTitle = ""
                        showingNewPlan = true
                    } label: { Image(systemName: "plus") }
                    .accessibilityLabel("Add plan")
                }
            }
            .alert("New plan", isPresented: $showingNewPlan) {
                TextField("Plan name", text: $planTitle)
                Button("Cancel", role: .cancel) {}
                Button("Create") { store.addPlan(title: planTitle, targetDate: nil) }
            } message: {
                Text("What would you like to work toward?")
            }
            .alert("New milestone", isPresented: $showingMilestone) {
                TextField("Milestone", text: $milestoneTitle)
                Button("Cancel", role: .cancel) { milestoneTitle = "" }
                Button("Add") {
                    if let selectedPlanID {
                        store.addMilestone(planID: selectedPlanID, title: milestoneTitle)
                    }
                    milestoneTitle = ""
                }
            }
        }
    }
}

private struct StatsView: View {
    @Environment(TikkStore.self) private var store

    private var week: [WeekDayStat] {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM-dd"
        return Array((0..<7).compactMap { offset in
            guard let date = Calendar.current.date(byAdding: .day, value: -offset, to: .now) else { return nil }
            let key = formatter.string(from: date)
            let completed = store.data.dailySnapshots.first(where: { $0.date == key })?.completedCount ?? 0
            return WeekDayStat(date: date, completed: completed)
        }.reversed())
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack(spacing: 0) {
                        StatTile(value: "\(store.currentStreak)", label: "day streak", symbol: "flame.fill", tint: .orange)
                        Divider().frame(height: 65)
                        StatTile(value: "\(store.data.tasks.filter(\.isDone).count)", label: "tasks done", symbol: "checkmark.circle.fill", tint: Color(hex: "#5B7CFF"))
                        Divider().frame(height: 65)
                        StatTile(value: "\(store.data.plans.filter(\.isAchieved).count)", label: "plans reached", symbol: "scope", tint: .green)
                    }
                    .padding(.vertical, 8)
                    .listRowBackground(Color.clear)
                }
                Section("This week") {
                    ForEach(week) { day in
                        HStack {
                            Text(day.date.formatted(.dateTime.weekday(.wide)))
                            Spacer()
                            Text(String(repeating: "●", count: min(day.completed, 10)))
                                .foregroundStyle(Color(hex: "#5B7CFF"))
                                .lineLimit(1)
                            Text("\(day.completed)")
                                .font(.caption.monospacedDigit())
                                .foregroundStyle(.secondary)
                                .frame(width: 24, alignment: .trailing)
                        }
                    }
                }
                Section("A little celebration") {
                    Label(
                        store.currentStreak > 0 ? "You showed up \(store.currentStreak) days in a row." : "Every small step counts.",
                        systemImage: "sparkles"
                    )
                    .foregroundStyle(.secondary)
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("Your progress")
        }
    }
}

private struct WeekDayStat: Identifiable {
    let date: Date
    let completed: Int
    var id: Date { date }
}

private struct StatTile: View {
    let value: String
    let label: String
    let symbol: String
    let tint: Color

    var body: some View {
        VStack(spacing: 6) {
            Image(systemName: symbol).foregroundStyle(tint)
            Text(value).font(.title3.bold()).contentTransition(.numericText())
            Text(label).font(.caption2).foregroundStyle(.secondary).multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
    }
}

private struct SettingsView: View {
    @Environment(TikkStore.self) private var store
    @State private var showingBackupExporter = false
    @State private var showingBackupImporter = false
    @State private var backupDocument = TikkBackupDocument(data: .fresh)
    @State private var showingNewList = false
    @State private var listName = ""
    @State private var listEmoji = "🗂️"
    @State private var backupError: String?

    var body: some View {
        NavigationStack {
            Form {
                Section("Appearance") {
                    Toggle("Dark appearance", isOn: Binding(
                        get: { store.data.darkMode },
                        set: { store.data.darkMode = $0 }
                    ))
                }
                Section("Lists") {
                    ForEach(store.data.lists) { list in
                        HStack {
                            Text(list.emoji)
                            Text(list.name)
                            Spacer()
                            if list.name != "Today" {
                                Button(role: .destructive) {
                                    store.deleteList(list.id)
                                } label: {
                                    Image(systemName: "minus.circle")
                                }
                                .buttonStyle(.plain)
                                .accessibilityLabel("Delete \(list.name)")
                            }
                        }
                    }
                    Button {
                        listName = ""
                        listEmoji = "🗂️"
                        showingNewList = true
                    } label: {
                        Label("Add list", systemImage: "plus")
                    }
                }
                Section("Your data") {
                    Button {
                        backupDocument = TikkBackupDocument(data: store.data)
                        showingBackupExporter = true
                    } label: {
                        Label("Export backup", systemImage: "square.and.arrow.up")
                    }
                    Button {
                        showingBackupImporter = true
                    } label: {
                        Label("Restore backup", systemImage: "square.and.arrow.down")
                    }
                    Text("Your data stays on this device unless you export a backup.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                Section("About") {
                    LabeledContent("Version", value: Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0")
                    Text("No ads. No tracking. Just a little progress, one tick at a time.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Settings")
            .fileExporter(
                isPresented: $showingBackupExporter,
                document: backupDocument,
                contentType: .json,
                defaultFilename: "Tikk-Backup"
            ) { result in
                if case .failure(let error) = result { backupError = error.localizedDescription }
            }
            .fileImporter(
                isPresented: $showingBackupImporter,
                allowedContentTypes: [.json],
                allowsMultipleSelection: false
            ) { result in
                do {
                    guard let url = try result.get().first else { return }
                    let accessed = url.startAccessingSecurityScopedResource()
                    defer { if accessed { url.stopAccessingSecurityScopedResource() } }
                    let restored = try JSONDecoder().decode(TikkData.self, from: Data(contentsOf: url))
                    store.restore(restored)
                } catch {
                    backupError = error.localizedDescription
                }
            }
            .alert("New list", isPresented: $showingNewList) {
                TextField("List name", text: $listName)
                TextField("Emoji", text: $listEmoji)
                Button("Cancel", role: .cancel) {}
                Button("Create") { store.addList(name: listName, emoji: listEmoji) }
            }
            .alert("Backup error", isPresented: Binding(
                get: { backupError != nil },
                set: { if !$0 { backupError = nil } }
            )) {
                Button("OK", role: .cancel) { backupError = nil }
            } message: {
                Text(backupError ?? "")
            }
        }
    }
}

private struct OnboardingView: View {
    let onContinue: () -> Void

    var body: some View {
        VStack(spacing: 22) {
            Spacer()
            Text("🫧").font(.system(size: 82))
                .accessibilityLabel("Bloop the mascot")
            Text("One tick at a time.")
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
            Text("A calm place for your tasks, plans, and little wins. Your data stays on this device.")
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 28)
            Spacer()
            Button(action: onContinue) {
                Text("Let’s begin")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(Color(hex: "#5B7CFF"), in: RoundedRectangle(cornerRadius: 16))
                    .foregroundStyle(.white)
            }
            .padding(.horizontal, 24)
            .padding(.bottom, 20)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }
}

struct TikkBackupDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var data: TikkData

    init(data: TikkData) {
        self.data = data
    }

    init(configuration: ReadConfiguration) throws {
        guard let contents = configuration.file.regularFileContents else {
            throw CocoaError(.fileReadCorruptFile)
        }
        data = try JSONDecoder().decode(TikkData.self, from: contents)
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        return FileWrapper(regularFileWithContents: try encoder.encode(data))
    }
}

private extension Color {
    init(hex: String) {
        let digits = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: digits).scanHexInt64(&value)
        self.init(
            .sRGB,
            red: Double((value >> 16) & 0xFF) / 255,
            green: Double((value >> 8) & 0xFF) / 255,
            blue: Double(value & 0xFF) / 255,
            opacity: 1
        )
    }
}
