# BUILD PROMPT + PRD — "Tikk": Android To-Do App with Progress

You are a senior Android engineer. Build a complete, production-quality native Android app
from this PRD. Follow it exactly. Ask nothing — make sensible choices where details are missing
and list them at the end.

---------------------------------------------------------------
## 1. Product summary
Tikk is a clean, beautiful to-do app for Android. The user writes their own tasks, ticks them
when done, and instantly sees how much work is complete as a big animated progress ring with a
percentage (e.g. "7 of 10 done · 70%").

### Hard rules (non-negotiable)
- 100% free. NO ads, NO subscriptions, NO in-app purchases, NO paywalls, NO "Pro" features.
- NO account, NO login, NO analytics, NO tracking, NO crash-reporting SDKs.
- Do NOT add the INTERNET permission to the manifest. The app is fully offline.
- No bloat: only the features in this PRD. Release APK should stay under ~10 MB.

### Goals
- Adding a task takes under 3 seconds.
- The progress screen feels satisfying and motivating.
- Works instantly and fully offline.

### Non-goals (do NOT build)
Cloud sync, collaboration/sharing, AI features, calendar integration, social features, themes store.

---------------------------------------------------------------
## 2. User stories
- As a user, I can add a task by typing a title and pressing enter.
- As a user, I can tick a task as done and untick it.
- As a user, I can see a progress ring with % complete for Today and for each list.
- As a user, I can break a big task into subtasks, and the task shows its own % progress.
- As a user, I can organise tasks into lists (e.g. College, Work, Personal).
- As a user, I can edit, delete (with undo), and reorder tasks.
- As a user, I see a celebration when I hit 100%.
- As a user, I can see my progress on a home-screen widget.
- As a user, I can back up and restore my data to a file.

---------------------------------------------------------------
## 3. Features

### P0 — MVP (must ship)
1. Task CRUD: add (title required; notes optional), edit, delete.
2. Tick / untick with a satisfying animation + light haptic.
3. Swipe right = complete, swipe left = delete with "Undo" snackbar (5 s).
4. Drag-and-drop reorder (long-press handle).
5. Lists: create / rename / delete / colour + emoji per list. Default lists: "Today", "Personal".
6. Progress ring on Home: big animated circular ring, % in the centre, "X of Y done" below.
7. Per-list progress shown on each list chip/card (thin bar + %).
8. Subtasks inside a task; task row shows a mini progress bar ("2/5").
9. Completed tasks collapse into a "Completed (n)" section at the bottom.
10. 100% celebration: confetti burst + message "All done! 🎉" (only once per list per day).
11. Dark mode (default) + light mode + follow-system.
12. Empty states with friendly text ("No tasks yet — add your first one ✍️").

### P1 — next
13. Due date + optional reminder notification (ask POST_NOTIFICATIONS only when user sets one).
14. Priority (High / Medium / Low) with coloured dot; sort by priority.
15. Home-screen widget (Jetpack Glance): shows progress ring + top 3 open tasks, tap to tick.
16. Stats screen: today's %, current streak (days with 100%), last-7-days completion bar chart.
17. Backup / restore to a JSON file via Storage Access Framework (no internet).
18. "Clear completed" action per list.

### P2 — later (do not build now, keep architecture ready)
Recurring tasks, Hindi language, accent-colour picker, tablet layout.

---------------------------------------------------------------
## 4. Progress logic (implement exactly)
- Each top-level task counts as 1 unit.
- Task WITHOUT subtasks: contributes 1 if done, else 0.
- Task WITH subtasks: contributes (doneSubtasks / totalSubtasks).
  If the parent is ticked manually → all subtasks become done (contributes 1).
  If all subtasks are ticked → parent auto-completes.
- List progress % = round( sum(contributions) / numberOfTasks × 100 ).
- "Today" progress = tasks in the Today list + tasks from any list with due date = today.
- 0 tasks → show ring at 0% with text "Add a task to start".
- Progress must update instantly (reactive Flow), and the ring animates to the new value
  (animateFloatAsState, ~600 ms, FastOutSlowInEasing).
- Record a daily snapshot (date, total, done) for the stats screen.

---------------------------------------------------------------
## 5. Screens & UI design

### Visual style
- Material 3, dark-first, rounded and minimal.
- Background #0E0E12, surface #18181F, text #F2F2F5, secondary text #9A9AA8.
- Accent: purple #A55EFF (gradient #A55EFF → #6C5CE7 on the ring). Success: #2ECC71.
- Font: Inter or Plus Jakarta Sans (bundled, not downloaded). Big numbers bold.
- Corner radius 16 dp for cards, 24 dp for bottom sheets. Generous spacing (16/24 dp).

### Screen 1 — Home
- Top: greeting ("Good evening, Harish 👋" — name set in Settings) + date.
- Hero card: large progress ring (~180 dp) with "70%" centred, "7 of 10 done" below,
  and a motivational line that changes by % (0%: "Let's start!", 50%: "Halfway there 💪",
  100%: "All done! 🎉").
- Horizontal list chips with mini % (Today 70% · College 40% · Personal 100%).
- Task list of the selected list; completed section collapsed at the bottom.
- FAB "+" opens the Add Task bottom sheet.

### Screen 2 — Add / Edit Task (bottom sheet)
- Title field (auto-focus, keyboard open), "Add" on enter so the user can add many quickly.
- Optional row: notes, subtasks, list picker, due date, priority.

### Screen 3 — Task Detail
- Title, notes, subtasks checklist with its own progress bar, due date, priority, delete.

### Screen 4 — Lists
- Grid/list of lists with emoji, colour, progress bar, task count. Create / rename / delete.

### Screen 5 — Stats (P1)
- Today %, streak 🔥, 7-day bar chart, total tasks completed all-time.

### Screen 6 — Settings
- Your name, theme, haptics on/off, confetti on/off, backup, restore, about
  ("Free forever. No ads. No tracking.").

### Motion & feel
- Checkbox: scale-bounce + checkmark draw + strike-through fade on the title.
- Ring: smooth animated sweep; number counts up.
- Confetti at 100% (lightweight custom Canvas animation, no heavy library).
- Haptic tick on complete (HapticFeedbackType.LongPress or CONFIRM where available).

---------------------------------------------------------------
## 6. Tech stack & architecture
- Language: Kotlin. UI: Jetpack Compose + Material 3.
- Architecture: MVVM + Repository, single-activity, Navigation Compose.
- DI: Hilt (or manual DI if simpler — keep it light).
- Database: Room (with Flow). Preferences: DataStore.
- Async: Coroutines + Flow / StateFlow.
- Widget: Jetpack Glance. Notifications: AlarmManager/WorkManager for reminders.
- minSdk 26, targetSdk / compileSdk = latest stable.
- No network libraries (no Retrofit, no Firebase, no analytics).
- Package structure: data/ (db, dao, entities, repository), domain/ (progress calculator),
  ui/ (home, task, lists, stats, settings, components, theme), widget/, util/.

### Data model (Room)
TaskList(id: Long PK, name: String, emoji: String, colorHex: String, sortOrder: Int, createdAt: Long)
Task(id: Long PK, listId: Long FK, title: String, notes: String?, isDone: Boolean,
     completedAt: Long?, dueDate: LocalDate?, priority: Int (0 none,1 low,2 med,3 high),
     sortOrder: Int, createdAt: Long)
Subtask(id: Long PK, taskId: Long FK cascade, title: String, isDone: Boolean, sortOrder: Int)
DailyStat(date: LocalDate PK, total: Int, done: Int)

- ProgressCalculator must be a pure Kotlin class with unit tests for every rule in section 4.

---------------------------------------------------------------
## 7. Non-functional requirements
- Privacy: no INTERNET permission; data stays on the device only.
- Performance: cold start < 1 s on a mid-range phone; 60 fps list scrolling with 500 tasks.
- Reliability: no data loss on app kill; Room migrations defined (no destructive fallback).
- Accessibility: TalkBack labels on every control, the ring announces "70 percent complete",
  min touch target 48 dp, contrast AA.
- Edge-to-edge UI, supports Android 14/15 predictive back.

---------------------------------------------------------------
## 8. Build plan (do it in this order, make sure each phase compiles and runs)
Phase 1 — Project setup, theme, Room DB, repository, ProgressCalculator + unit tests.
Phase 2 — Home screen: progress ring, list chips, task list, add-task sheet, tick/untick.
Phase 3 — Subtasks, task detail, swipe actions + undo, drag reorder, completed section.
Phase 4 — Lists screen, per-list progress, confetti at 100%, haptics, empty states.
Phase 5 (P1) — Due dates, reminders, priority, widget, stats, backup/restore, settings.
Phase 6 — Polish: animations, accessibility pass, R8/minify, release build, app icon.

### Acceptance criteria
- Add 10 tasks, tick 7 → ring shows exactly 70% with "7 of 10 done".
- A task with 5 subtasks, 2 done (and 1 other task not done) → list shows 20%.
- Ticking all subtasks auto-completes the parent.
- Kill the app and reopen → everything persists.
- Manifest contains NO android.permission.INTERNET.
- Release APK < 10 MB, no ads/analytics libraries in dependencies.

---------------------------------------------------------------
## 9. Output I expect from you
1. Full Android Studio project (Gradle Kotlin DSL, version catalog).
2. All source code, resources, and a simple adaptive app icon (purple tick mark in a ring).
3. Unit tests for ProgressCalculator.
4. README with build steps and how to generate a signed release APK.
5. A short list of any assumptions you made.

Start with Phase 1, then continue phase by phase.