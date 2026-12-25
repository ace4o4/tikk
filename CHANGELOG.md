# Changelog

## 1.2.2
- Fixed: app not opening on Android 8–12 phones.
- Isolated `android.graphics.RuntimeShader` strictly inside `@RequiresApi(33)` `AgslBloopRenderer` / `BloopShader`, behind the `BloopShaderRenderer` interface and `BloopShaderFactory.createOrNull()` so Android 8–12 never resolve the missing type.
- Added R8 keep rules to prevent inlining `AgslBloopRenderer` / `BloopShader` back into shared code, and added the `old-android-test.yml` emulator crash-check workflow (API 26, 28, 29, 30).

## 1.2.1
- Fixed: crash when sharing Tikk Wrapped.
- Added `cache-path` `shared/` entry to `file_paths.xml` so `FileProvider` resolves the generated PNG URI properly.
- Hardened Wrapped sharing with safe Canvas rendering (with Bloop), bitmap recycling, busy state, `ClipData` URI grant, `try/catch` error pill, "Save to gallery", clamped slide index, long-press pause, and swipe-down close.
- Improved Winter snow caps to hug each card's real rounded top corners with slope-based thickness, lumpy surface, contact line, and optional melting-lip overhangs.

## 1.2.0
- Tikk now runs on all phones from Android 8.0, with lighter effects on older devices.
- Added DeviceCapabilities & EffectsProfile (HIGH / MEDIUM / LOW tiers) with automatic fallbacks for blur, AGSL shaders, snow flake count/tilt, confetti, and BlurMaskFilter shadows.
- Added strict NewApi/InlinedApi lint enforcement, core library desugaring, OEM battery/autostart guidance card, and 2-crash Safe Mode in CrashLogger.

## 1.1.6
- Fixed: completed tasks disappearing / moving to another day.
- Every task (open or done) now stays strictly on its scheduled date; completedAt is used only for stats and streak timing.
- Made the Done (n) group collapsible (expanded by default) with 60% opacity on completed rows.

## 1.1.5
- Fixed: week slide animation no longer plays on task create, tick, untick, edit, or delete (now keyed strictly on selected week).
- Added spring + fade + SizeTransform(clip = false) transition when changing weeks via arrows, "Back to this week", or the week picker.

## 1.1.4
- Replaced horizontal swipe week navigation with arrow buttons (‹ / ›) and a clear "THIS WEEK" pill / relative week label.
- Added smooth left/right slide transitions between weeks and a "Back to this week" action.
- Changed "Carry over unfinished tasks" default to OFF so tasks stay on their exact day forever, and added a collapsible "Pending from earlier" section on Today with Done and Move to today actions.

## 1.1.3
- Fixed: days sometimes jumping into Earlier this week.
- Added singleton TodayProvider (synchronized to local time zone, never a placeholder) and pure partitionWeek() with sanity guard and debug logging.
- Fixed expandToday() and onDateRollover() to respect the Week starts on Sunday/Monday setting.

## 1.1.2
- Fixed: themes not applying; taps blocked by snow effect.
- Added singleton ThemeRepository with 300 ms cross-fade across all 7 themes (Light & Dark variants) and live mini-preview gallery cards.
- Made WinterSnowOverlay draw-only with root-level non-consuming pointer observation so buttons, checkboxes, tabs, and scrolling always work.

## 1.1.1
- Fixed: tasks no longer disappear at the start of a new day.
- Unfinished tasks now carry over automatically to Today (with "From yesterday" / "Carried over N days" labels), or appear in an Overdue section when carry-over is disabled in Settings.
- Completed tasks stay on their completion date across week boundaries, and dateless tasks live in an Anytime section.

## 1.1.0
- Quick add from anywhere: Glance Today (4x2) & Progress Orb (2x2) widgets, Quick Settings tile, App Shortcuts, Share target, and inline notification reply
- Smart offline natural language parser supporting English & Hinglish dates, times, priorities, tags, and repeat rules
- Recurring tasks with flexible schedules, lazy materialization, exceptions, and edit/delete scopes
- Custom themes gallery (Default, Midnight, Sakura, Mint, Sunset, Mono) plus animated Winter snow theme with physics
- Tikk Wrapped year-in-review story with local 1080x1920 shareable cards
- Robustness: startup database integrity check, backup re-read verification, adaptive frame-time quality, and automated CI checks

## 1.0.2
- Rewrote Status Island with smooth draw-phase droplet-to-capsule animation, zero recomposition jitter, and live today-only water progress
- Separated debug builds ("Tikk Dev", distinct icon tint, updates disabled) from release builds so both can be installed side-by-side

## 1.0.1
- Dynamic high refresh rate support (Auto, Smooth, Battery saver) with frame-rate-independent animations
- Redesigned tinted frosted-glass Status Island with live today-only water progress bar
- Calm time-based greeting on Home and ultra-thin 1.5 dp day progress lines
- Upgraded Task Detail edit screen with transactional Save button and discard prompt
- Hidden Bloop easter eggs (Dizzy/Crown Bloop, Hungry Bloop, and Made by Harish)
- Robust GitHub Releases update checker with SHA-256 and signing-certificate verification

