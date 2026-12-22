# 🌙 Azan Reminder

<p align="center">
  <img src="android-app/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="108" height="108" alt="Azan Reminder Icon" style="border-radius: 24px; box-shadow: 0 8px 24px rgba(0,0,0,0.15);" />
</p>

<p align="center">
  <strong>A modern, offline, privacy-first Islamic prayer times, live Iqamath countdown, and Qibla compass application for Android.</strong>
</p>

<p align="center">
  <a href="https://github.com/GOD-SP3LL/azan-reminder/releases/latest"><img src="https://img.shields.io/github/v/release/GOD-SP3LL/azan-reminder?style=for-the-badge&logo=github&label=Release&color=0284C7" alt="Latest Release" /></a>
  <a href="https://github.com/GOD-SP3LL/azan-reminder/actions/workflows/android-build.yml"><img src="https://img.shields.io/github/actions/workflow/status/GOD-SP3LL/azan-reminder/android-build.yml?branch=master&style=for-the-badge&logo=githubactions&logoColor=white&label=Android%20CI" alt="Android CI Build" /></a>
  <a href="https://github.com/GOD-SP3LL/azan-reminder/releases"><img src="https://img.shields.io/github/downloads/GOD-SP3LL/azan-reminder/total?style=for-the-badge&logo=android&logoColor=white&color=16A34A&label=Downloads" alt="Total Downloads" /></a>
  <a href="https://github.com/GOD-SP3LL/azan-reminder/commits/master"><img src="https://img.shields.io/github/last-commit/GOD-SP3LL/azan-reminder?style=for-the-badge&logo=git&logoColor=white&color=F59E0B&label=Updated" alt="Last Commit" /></a>
</p>

<p align="center">
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/about/versions/nougat"><img src="https://img.shields.io/badge/MinSdk-24%20(Android%207.0%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="MinSdk 24" /></a>
  <a href="https://developer.android.com/about/versions/14"><img src="https://img.shields.io/badge/TargetSdk-34%20(Android%2014)-0EA5E9?style=for-the-badge&logo=android&logoColor=white" alt="TargetSdk 34" /></a>
  <a href="SECURITY.md"><img src="https://img.shields.io/badge/Privacy-100%25%20Offline-10B981?style=for-the-badge&logo=shield&logoColor=white" alt="100% Offline Privacy" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/GOD-SP3LL/azan-reminder?style=for-the-badge&color=2563EB" alt="License: MIT" /></a>
</p>

---

## 📥 Download v2.0.1

Get the latest signed release APK directly:

<p align="center">
  <a href="https://github.com/GOD-SP3LL/azan-reminder/releases/download/v2.0.1/Azan-Reminder-v2.0.1.apk">
    <img src="https://img.shields.io/badge/⬇️_Download_APK-v2.0.1-2563EB?style=for-the-badge&logo=android&logoColor=white" alt="Download Azan Reminder v2.0.1 APK" />
  </a>
</p>

> [!TIP]
> **First-Time Install Note:** When sideloading the APK, tap **"Scan app"** on the Google Play Protect prompt. Google scans and verifies the build in its cloud registry so future updates install smoothly.

---

## ✨ What's New in v2.0.1

- **🎯 Restored Classic Iqamath Rows inside Unified Adjustments:** Within the single `Prayer & Iqamath` Settings dialog (`Prayer & Iqamath Adjustments`), the `IQAMATH · MINUTES AFTER ADHAN` section now uses clean clickable rows (`Fajr 20 min >` .. `Isha 15 min >`) that open the focused delay picker (`- / +` stepper + `5m–30m` preset chips) with live parent sync on save.
- **🕌 Live Iqamath Countdown Engine & Circular Gauges:** Replaced the hero illustration card with [`HeroCountdownRingView`](android-app/app/src/main/java/com/azan/reminder/ui/views/HeroCountdownRingView.kt) and updated both Dark & Light [`AzanWidgetProvider`](android-app/app/src/main/java/com/azan/reminder/AzanWidgetProvider.kt) widgets (`Now` view) to count down live to the upcoming Fard Iqamath—sweeping `0% -> 100%` across post-Adhan Iqamath windows (`10m` down to `1m`, then per-second `59s..1s`) and wrapping cleanly to tomorrow's Fajr Iqamath after Isha.
- **🎨 Synchronized Active Prayer Accents:** Unified the current active prayer's palette across the hero countdown gauge, bottom Iqamath strip, all timetable Iqamath sub-times, and Settings/Adjustment dialogs—shifting automatically across Fajr, Sunrise, Dhuhr, Asr, Maghrib, and Isha.
- **⚙️ Unified Prayer & Iqamath Adjustments Tab:** Consolidated Adhan time offsets (`-60..+60m`) and per-prayer Iqamath delays (`0..60m`) into a single `Prayer & Iqamath` Settings row that opens one dual adjustment modal with live cross-linked clock previews and rapid-tap / hold-to-repeat steppers.
- **🔔 5-Minute Pre-Azan Countdown Service & Dual-Theme Notifications:** Adaptive light/dark lockscreen countdown notifications (`PrayerCountdownService`) paired with background widget tick scheduling during post-Adhan Iqamath windows.

See the full release history in [CHANGELOG.md](CHANGELOG.md).

---

## 📸 Previews & Screenshots

### ✨ v2.0.0 Iqamath & Adjustments UI Renders

| **Live Iqamath Countdowns (App & Widgets)** | **Unified Prayer & Iqamath Adjustments Modal** |
| :---: | :---: |
| <img src="docs/screenshots/v2_iqamath_countdown_preview.png" alt="v2.0.0 Iqamath Countdowns in App and Widgets" width="100%" /> | <img src="docs/screenshots/v2_unified_adjustments_preview.png" alt="v2.0.0 Unified Prayer and Iqamath Adjustments Dialog" width="100%" /> |

### ☀️ Light Mode (Device Captures)

| **Prayer Times** | **Qibla Compass** | **Prayer Calendar** | **Settings** |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/times_light.png" alt="Prayer Times (Light)" width="220" /> | <img src="docs/screenshots/qibla_light.png" alt="Qibla Compass (Light)" width="220" /> | <img src="docs/screenshots/calendar_light.png" alt="Prayer Calendar (Light)" width="220" /> | <img src="docs/screenshots/settings_light.png" alt="Settings (Light)" width="220" /> |

### 🌙 Dark Mode (Device Captures)

| **Prayer Times** | **Qibla Compass** | **Prayer Calendar** | **Settings** |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/times_dark.png" alt="Prayer Times (Dark)" width="220" /> | <img src="docs/screenshots/qibla_dark.png" alt="Qibla Compass (Dark)" width="220" /> | <img src="docs/screenshots/calendar_dark.png" alt="Prayer Calendar (Dark)" width="220" /> | <img src="docs/screenshots/settings_dark.png" alt="Settings (Dark)" width="220" /> |

### 📱 Native Android Home Screen Widgets (4x2)
<p align="center">
  <img src="docs/screenshots/widgets_showcase.png" alt="Native Android AppWidgets" width="100%" />
</p>

---

## 🌟 Core Features

- **⏱️ 100% Offline Prayer Calculations:** Computes astronomical prayer times locally with no remote API dependency.
- **🕌 Per-Prayer Iqamath Tracking:** Default and customizable post-Adhan Iqamath delays (`Fajr`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`) across hero cards, timetable rows, and home-screen widgets.
- **🧭 Smooth Qibla Compass:** Real-time device magnetometer & accelerometer orientation with true-north declination and figure-8 calibration.
- **📅 Hijri & Gregorian Calendar:** Dual-calendar view with Islamic dates, Sunni/Shafi'i observances, and weekly schedules.
- **📐 12 Global Calculation Authorities:**
  - Muslim World League (`MWL`)
  - Islamic Society of North America (`ISNA`)
  - Egyptian General Authority of Survey
  - Umm al-Qura University, Makkah
  - University of Islamic Sciences, Karachi
  - Moonsighting Committee Worldwide
  - Diyanet İşleri Başkanlığı (Turkey)
  - Dubai, UAE · Kuwait · Qatar · MUIS Singapore · Tehran
- **🕋 Asr Juristic & High-Latitude Rules:** Standard (`Shafi'i`/`Maliki`/`Hanbali`) and `Hanafi` shadow factors plus twilight angle, middle-of-the-night, and one-seventh adjustments.
- **🔔 Reliable Exact Reminders:** Powered by `AlarmManager`, boot rescheduling (`BootReceiver`), and 5-minute pre-Azan countdown foreground service.
- **🔒 Zero Telemetry & Privacy-First:** No accounts, no trackers, no third-party analytics SDKs; all math and coordinates stay strictly on-device.

---

## 🛠️ Architecture & Tech Stack

- **Language:** 100% Kotlin
- **UI:** ViewBinding, Material Components, ViewPager2, Custom Canvas Views (`HeroCountdownRingView`, `QiblaCompassView`, `CityMapArtView`), Vector Drawables
- **Sensors:** Android `SensorManager` with low-pass filtering and rotation matrices
- **Scheduling:** `AlarmManager` exact alarms, `PrayerCountdownService`, and `BootReceiver`
- **Widgets:** Dual-theme Light & Dark `AppWidgetProvider` (`Now` & `All Prayers` tabs) with dynamic bitmap gauges
- **Build System:** Gradle 8.2 + Android Gradle Plugin 8.2.2 (Java 17, Compile/Target SDK 34, Min SDK 24)

---

## 🚀 Building from Source

### Prerequisites
- JDK 17
- Android SDK 34 (Android 14)
- Git

### Build Instructions

1. Clone the repository:
   ```bash
   git clone https://github.com/GOD-SP3LL/azan-reminder.git
   cd azan-reminder
   ```

2. Build debug APK:
   ```bash
   cd android-app
   ./gradlew assembleDebug
   ```

3. Build release APK:
   ```bash
   ./gradlew assembleRelease
   ```
   *(If signing keys are not provided, Gradle falls back cleanly to unsigned release output).*

---

## 🤝 Contributing & Governance

- [Changelog](CHANGELOG.md) — release history and upgrade highlights
- [Contributing Guide](CONTRIBUTING.md) — development setup and pull request workflow
- [Security Policy](SECURITY.md) — supported versions and responsible vulnerability disclosure
- [License (MIT)](LICENSE)

---

<p align="center">
  Crafted with ❤️ for the global Muslim community by <a href="https://github.com/GOD-SP3LL">Mohd Hashir (GOD-SP3LL)</a>
</p>
