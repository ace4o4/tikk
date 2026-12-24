<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/header-dark.svg">
  <img src="assets/readme/header-light.svg" alt="Tikk — One tick at a time. A calm to-do app with live progress, streaks and a tiny friend named Bloop." width="100%">
</picture>

<br/>

[![Latest release](https://img.shields.io/github/v/release/ace4o4/tikk?style=for-the-badge&color=5B7CFF&label=latest)](https://github.com/ace4o4/tikk/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/ace4o4/tikk/total?style=for-the-badge&color=B8A6FF)](https://github.com/ace4o4/tikk/releases)
![Android](https://img.shields.io/badge/Android-8.0%2B-7CE3B1?style=for-the-badge&logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-17%2B-111111?style=for-the-badge&logo=apple&logoColor=white)
![Kotlin](https://img.shields.io/badge/Android%3A%20Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)

**A calm, beautiful to-do app for Android and iOS — live progress, streaks, plans and a cute mascot named Bloop.**
<br/>Free forever · No ads · No tracking · Works offline

<br/>

<a href="https://github.com/ace4o4/tikk/releases/latest/download/Tikk.apk">
  <img src="https://img.shields.io/badge/Download%20for%20Android-5B7CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download Tikk for Android" height="44">
</a>
<a href="https://github.com/ace4o4/tikk/releases/latest/download/Tikk.ipa">
  <img src="https://img.shields.io/badge/Get%20iOS%20IPA-111111?style=for-the-badge&logo=apple&logoColor=white" alt="Get Tikk iOS IPA" height="44">
</a>

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/divider-dark.svg">
  <img src="assets/readme/divider-light.svg" width="100%" alt="">
</picture>

## ✦ What is Tikk?

Tikk is a to-do app that makes progress **feel good**. Write your tasks, tick them off, and watch today's progress fill up like water. Keep your streak alive, plan the big stuff, and let **Bloop** — a tiny clay friend — cheer you on.

No accounts. No ads. No subscriptions. Your tasks never leave your phone.

## ✦ Features

<table>
<tr>
<td width="50%" valign="top">

**💧 Live progress**<br/>
Every tick fills today's water progress bar. The Status Island drops in from the top, fills, and floats away.

</td>
<td width="50%" valign="top">

**🔥 Streaks**<br/>
Finish a task every day and keep the flame burning. Best streak, week circles and a full history.

</td>
</tr>
<tr>
<td valign="top">

**🗓 Your week, simply**<br/>
Big bold days. Today on top, the rest of the week below, past days quietly greyed out.

</td>
<td valign="top">

**🎯 Plans**<br/>
Big goals with milestones and a future timeline — next week, next month, someday.

</td>
</tr>
<tr>
<td valign="top">

**🔔 Gentle reminders**<br/>
Task reminders, a day-ending nudge you can schedule, and nothing that feels spammy.

</td>
<td valign="top">

**🛟 Backup & restore**<br/>
One file brings back everything — tasks, plans, history and your streak — even on a new phone.

</td>
</tr>
<tr>
<td valign="top">

**🫧 Bloop**<br/>
A clay mascot that reacts to your progress: sleepy, focused, cheering, celebrating.

</td>
<td valign="top">

**🔒 Private by design**<br/>
No ads, no analytics, no accounts. Internet is used only to check for updates.

</td>
</tr>
</table>

## ✦ Screenshots

<div align="center">

<!-- Add your screenshots to assets/screenshots/ with these names -->
<img src="assets/screenshots/home-light.png" width="23%" alt="Home (light)">
<img src="assets/screenshots/home-dark.png" width="23%" alt="Home (dark)">
<img src="assets/screenshots/stats.png" width="23%" alt="Stats">
<img src="assets/screenshots/plans.png" width="23%" alt="Plans">

</div>

## ✦ Meet Bloop

> Bloop was born from the very first tick ever made in Tikk — a tiny drop of sky that fell into a to-do list. Every task you finish gives Bloop a little energy. When your whole list is done, Bloop finally gets to dance.

Psst — Bloop has a few secrets. Try tapping it… a lot.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/divider-dark.svg">
  <img src="assets/readme/divider-light.svg" width="100%" alt="">
</picture>

## ✦ Install

1. **Android:** [Download the latest APK](https://github.com/ace4o4/tikk/releases/latest/download/Tikk.apk) on your Android phone. Open it and allow **"Install unknown apps"** for your browser when asked. If Play Protect shows a warning, tap **More details → Install anyway**.
2. **iOS:** [Download the latest IPA](https://github.com/ace4o4/tikk/releases/latest/download/Tikk.ipa) for App Store Connect or TestFlight distribution. This signed IPA is not intended for direct sideloading.
3. Open Tikk, say hello to Bloop, and add your first task.

**Updating:** Tikk checks for updates by itself (Settings → About → Check for updates). Your data stays safe — and you can always make a backup first.

## ✦ Built with

| | |
|---|---|
| **Language** | Kotlin |
| **UI** | Jetpack Compose · Material 3 · AGSL shaders |
| **Architecture** | MVVM · Repository · Coroutines & Flow |
| **Storage** | Room · DataStore |
| **Background** | WorkManager · AlarmManager |
| **Widget** | Jetpack Glance |
| **Releases** | GitHub Actions → signed APK → GitHub Releases |

## ✦ Build from source

```bash
git clone https://github.com/ace4o4/tikk.git
cd tikk
./gradlew assembleDebug      # installs as "Tikk Dev" next to the real app
```

Requires Android Studio (latest stable) and JDK 17.

## ✦ Releasing (for maintainers)

```bash
# 1. bump VERSION_CODE and VERSION_NAME in version.properties
# 2. add a "## x.y.z" section to CHANGELOG.md
git add . && git commit -m "Release x.y.z"
git tag vx.y.z && git push && git push origin vx.y.z
```

GitHub Actions builds the signed APK and publishes the release automatically. See [`docs/RELEASING.md`](docs/RELEASING.md).

## ✦ Roadmap

- [x] Live water progress & Status Island
- [x] Streaks, plans and stats
- [x] Backup & restore
- [x] In-app updates
- [ ] Hindi language
- [ ] Recurring tasks
- [ ] Tablet layout

## ✦ Contributing

Ideas, bugs and pull requests are welcome — open an [issue](https://github.com/ace4o4/tikk/issues) and say hi.

<!-- Add a LICENSE file and update this line, e.g. "Released under the MIT License." -->

<br/>

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/signature-dark.svg">
  <img src="assets/readme/signature-light.svg" alt="Harish" height="110">
</picture>

<sub>Made with care by Harish · One tick at a time.</sub>

</div>
