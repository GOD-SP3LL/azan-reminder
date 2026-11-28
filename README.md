# 🌙 Azan Reminder

<p align="center">
  <img src="android-app/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="108" height="108" alt="Azan Reminder Icon" style="border-radius: 24px; box-shadow: 0 8px 24px rgba(0,0,0,0.15);" />
</p>

<p align="center">
  <strong>A modern, offline, privacy-first Islamic prayer times and Qibla compass application for Android.</strong>
</p>

<p align="center">
  <a href="https://github.com/GOD-SP3LL/azan-reminder/releases/latest"><img src="https://img.shields.io/badge/Release-v1.1.20-0284C7?style=for-the-badge&logo=android" alt="Latest Release" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/about/versions/nougat"><img src="https://img.shields.io/badge/MinSdk-24%20(Android%207.0%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="MinSdk 24" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge" alt="License: MIT" /></a>
</p>

---

## 📥 Download

Get the latest release APK directly:

<p align="center">
  <a href="https://github.com/GOD-SP3LL/azan-reminder/releases/download/v1.1.20/Azan-Reminder-v1.1.20.apk">
    <img src="https://img.shields.io/badge/⬇️_Download_APK-v1.1.20-2563EB?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
</p>

> [!TIP]
> **First-Time Install Note:** When sideloading the APK, tap **"Scan app"** on the Google Play Protect prompt. Google will scan and verify the build as safe in their cloud registry, ensuring smooth subsequent updates.

---

## 📸 Screenshots

### ☀️ Light Mode

| **Prayer Times** | **Qibla Compass** | **Prayer Calendar** | **Settings** |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/times_light.png" alt="Prayer Times (Light)" width="220" /> | <img src="docs/screenshots/qibla_light.png" alt="Qibla Compass (Light)" width="220" /> | <img src="docs/screenshots/calendar_light.png" alt="Prayer Calendar (Light)" width="220" /> | <img src="docs/screenshots/settings_light.png" alt="Settings (Light)" width="220" /> |

### 🌙 Dark Mode

| **Prayer Times** | **Qibla Compass** | **Prayer Calendar** | **Settings** |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/times_dark.png" alt="Prayer Times (Dark)" width="220" /> | <img src="docs/screenshots/qibla_dark.png" alt="Qibla Compass (Dark)" width="220" /> | <img src="docs/screenshots/calendar_dark.png" alt="Prayer Calendar (Dark)" width="220" /> | <img src="docs/screenshots/settings_dark.png" alt="Settings (Dark)" width="220" /> |

### 📱 Native Android Home Screen Widgets (4x2 & 2x2)
<p align="center">
  <img src="docs/screenshots/widgets_showcase.png" alt="Native Android AppWidgets" width="100%" />
</p>

---

## ✨ Features

- **⏱️ 100% Offline Prayer Calculations:** Computes exact astronomical prayer times locally without requiring continuous internet access.
- **🧭 Smooth Qibla Compass:** Real-time device magnetometer & accelerometer orientation with true-north declination and figure-8 calibration.
- **📅 Hijri & Gregorian Calendar:** Dual-calendar view with upcoming Islamic dates and events.
- **🎨 Dynamic Sky Themes:** Contextual background illustrations that change dynamically based on the current prayer window (Fajr dawn, Dhuhr midday, Asr afternoon, Maghrib sunset, Isha night).
- **📐 7 Global Calculation Methods:**
  - Muslim World League (MWL)
  - Islamic Society of North America (ISNA)
  - Egyptian General Authority of Survey
  - Umm al-Qura University, Makkah
  - University of Islamic Sciences, Karachi
  - Moonsighting Committee Worldwide
  - Diyanet İşleri Başkanlığı (Turkey)
- **🕋 Asr Juristic Methods:** Standard (Shafi'i, Maliki, Hanbali) and Hanafi shadow multipliers.
- **🔔 Reliable Notifications:** Background prayer reminders powered by Android 14 `USE_EXACT_ALARM` and `AlarmManager`.
- **🧩 Native AppWidget:** 4x2 multi-prayer and compact single-prayer interactive home screen widgets.
- **🔒 Zero Telemetry & Privacy-First:** No accounts, no trackers, no external analytics, zero user data leaves your device.

---

## 🛠️ Architecture & Tech Stack

- **Language:** 100% Kotlin
- **UI:** ViewBinding, Material Components 3, ViewPager2, Vector Drawables
- **Sensors:** Android `SensorManager` with low-pass filtering and rotation matrices
- **Alarms:** `AlarmManager` with exact alarm scheduling and boot-completed reschedule broadcast receiver
- **Widgets:** Android `AppWidgetProvider` with `RemoteViews`
- **Build System:** Gradle 8.2 + Android Gradle Plugin 8.2.2 (Java 17 target)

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
   *(If signing keys are not provided, Gradle will automatically build with standard release optimization).*

---

## 🔒 Security & Privacy

Azan Reminder is built strictly with user privacy as a non-negotiable principle:
- **No Internet Required for Core Functions:** All astronomical calculations are performed locally using standard spherical trigonometry algorithms.
- **Location Permission:** Used solely on-device to retrieve coordinates for prayer time and Qibla angle math. Never sent to any remote server.
- **Keystore Protection:** Release signing keystores and passwords are never tracked or committed to this repository.

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

<p align="center">
  Crafted with ❤️ for the global Muslim community by <a href="https://github.com/GOD-SP3LL">Mohd Hashir (GOD-SP3LL)</a>
</p>
