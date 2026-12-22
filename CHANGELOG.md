# Changelog

All notable changes to **Azan Reminder** are documented in this file.

## [v2.0.1] - 2026-12-23

### Changed
- **Restored Classic Iqamath Rows in Unified Adjustments Modal:** Updated the `IQAMATH · MINUTES AFTER ADHAN` section inside `Prayer & Iqamath Adjustments` (`dialog_adjustments.xml` / `item_iqamath_row.xml`) back to the clean clickable row list (`Fajr 20 min >` .. `Isha 15 min >`), opening `showIqamathPickerDialog` on tap and syncing the parent row immediately on save.
- **Version:** Bumped to `v2.0.1` (`versionCode 36`).

## [v2.0.0] - 2026-12-23

### Added
- **Iqamath Engine & Preferences:** Added per-prayer Iqamath offset storage (`0`–`60` min; defaults `Fajr: 20m`, `Dhuhr: 15m`, `Asr: 15m`, `Maghrib: 10m`, `Isha: 15m`) in `PrayerPreferences` and chronological lookup (`AstronomicalCalculator.findUpcomingIqamath`) with post-Adhan window tracking and tomorrow Fajr wrap-around.
- **Hero Circular Iqamath Counter (`HeroCountdownRingView`):** Replaced the static hero illustration card with an interactive widget-style circular progress ring counting down live to the upcoming Iqamath (`1h 34m`, `5m`, `59s..1s` under a minute) and displaying `PRAYER ADHAN -> IQAMATH` range info.
- **Home-Screen Widget Iqamath Countdowns:** Updated Dark (`AzanWidgetProvider`) and Light (`AzanWidgetProviderLight`) widgets (`Now` view) to count down to upcoming Iqamaths with lightweight background tick scheduling (`ACTION_WIDGET_IQAMATH_TICK`).
- **Unified Prayer & Iqamath Adjustments Modal:** Merged Prayer Time Adjustments (`-60` to `+60m`) and Iqamath Delays (`0` to `60m`) into a single `Prayer & Iqamath` Settings tab opening one scrollable dialog with live cross-linked clock previews and per-section reset pills.

### Changed
- **Synchronized Active Prayer Accent:** Unified accent colors across the Hero counter gauge, Iqamath strip, timetable `Iqamath` labels, Settings summary, and adjustment dialogs based on `schedule.currentPrayer`.
- **Stepper Responsiveness:** Upgraded `attachAdjustmentStepper` with immediate `ACTION_DOWN` stepping, throttled haptic IPC ticks (`>= 35ms`), hold auto-repeat (`280ms` delay, `50ms` cadence), instant click actions, and tabular numerals (`tnum`).
- **Version:** Bumped to `v2.0.0` (`versionCode 35`).

## [v1.1.21] - 2026-12-21
- Upgraded mosque sky and prayer scene rendering with WebP assets across all daily prayer windows (#4).
- Added 5-minute pre-Azan countdown foreground service (`PrayerCountdownService`) and dual light/dark lockscreen notifications & widgets (#7).
- Added hold-to-repeat adjustment stepper controls (#6).

## [v1.1.20] - 2026-11-28
- Redesigned dual-theme home-screen widgets (`Now` and `All Prayers`), startup stability fixes, and typography polish.

## [v1.1.5] - 2026-11-14
- Added high-latitude calculation rules, expanded Islamic calendar events, high-contrast theme refinements, and smooth segmented theme toggles.

## [v1.1.0] - 2026-11-14
- Initial public Android showcase with offline astronomical prayer times, Qibla compass, Hijri calendar, and interactive widgets.
