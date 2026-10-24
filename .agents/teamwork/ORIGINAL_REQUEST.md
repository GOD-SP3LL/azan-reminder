# Original User Request

## 2026-10-23T20:34:42Z

Build a high-fidelity, interactive Web Application reproducing the Azan app and home-screen widgets faithful to the source HTML/SVG designs. The app must feature an error-free, industry-standard astronomical prayer calculation engine with comprehensive prayer time adjustment capabilities, interactive navigation, live scene animations, and widget simulators.

**Explicit Constraints:**
- **Zero Calculation Errors**: Prayer calculations must be verified against official authority ephemeris data. Use audited, industry-standard calculation algorithms (such as the battle-tested Batoulapps `adhan` engine).
- **Time Adjustment Feature**: Full support for manual per-prayer minute adjustments (offsets from -60 min to +60 min for Fajr, Sunrise, Dhuhr, Asr, Maghrib, and Isha) to accommodate local mosque timetables.
- **Hold Native APK Build**: Do NOT build the Android APK until explicitly instructed by the user after web UI verification is complete.

Working directory: `c:\Users\hashi\OneDrive\Documents\azan reminder`
Integrity mode: development

## Source Assets
- `azan-app-v1-dark.html` & `azan-app-v1-light.html` (4 app screens: Times, Calculation Method, Location, Settings)
- `azan-widgets-dark.html` & `azan-widgets-light.html` (Home-screen widgets: Now and All Prayers)
- `README-for-AI.md` (Design specifications, typography, and color tokens)

## Requirements

### R1. Rigorous Astronomical Calculation Engine & Time Adjustments
- Integrate the official, battle-tested `adhan` library (or audited equivalent) implementing high-precision Jean Meeus astronomical algorithms.
- Full support for recognized calculation authorities:
  - Islamic Society of North America (ISNA: Fajr 15°, Isha 15°)
  - Muslim World League (MWL: Fajr 18°, Isha 17°)
  - Egyptian General Authority of Survey (Fajr 19.5°, Isha 17.5°)
  - Umm al-Qura University, Makkah (Fajr 18.5°, Isha 90 min post-Maghrib / 120 min in Ramadan)
  - University of Islamic Sciences, Karachi (Fajr 18°, Isha 18°)
  - Moonsighting Committee Worldwide (seasonal twilight adjustments)
  - Diyanet İşleri Başkanlığı (Turkey) & Gulf 90 min
- Juristic Asr methods: Standard (Shafi'i, Maliki, Hanbali - shadow factor 1x) and Hanafi (shadow factor 2x).
- High Latitude adjustment rules (Angle-based, Middle of the Night, One-Seventh).
- **Manual Time Adjustment System**: Individual minute adjustment controls (-60 to +60 minutes) for each prayer (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha), as well as a global offset, persisting across sessions.
- Great-Circle Qibla direction calculation (bearing in degrees and cardinal direction relative to True North).

### R2. Interactive Multi-Screen Web Application
Faithfully implement all 4 screens in modern responsive HTML/CSS/JS (or React/Vue/Vite):
1. **Times Screen**: Location selector, Hijri date, active prayer card with live animated SVG scene, dynamic real-time countdown ("in 5h 6m"), progress bar, prayer schedule table with active prayer indicator dot and past prayer dimming, and Qibla bearing card.
2. **Calculation Method Screen**: Live preview strip showing calculated times, radio selector for calculation authorities with degree details, Asr segmented toggle (Standard vs Hanafi), and High latitude rule picker.
3. **Location Screen**: Interactive map preview with pulsing location beacon, "Use current location" toggle, auto-suggested method banner based on coordinates, search input, and saved locations list (New York, Makkah, Istanbul, London).
4. **Settings Screen**: Calculation method link, Asr calculation link, time adjustments link (opening modal to set minute offsets per prayer), location selector, prayer names language toggle (Arabic, English, Both), appearance toggle (Auto, Light, Dark), scene images toggle, prayer notifications/reminders toggle with "Remind me before" selector, and adhan sound selector with audio preview.
5. **Bottom Navigation**: Tab switching between Times, Qibla, Calendar, and Settings.

### R3. Home-Screen Widget Simulator
Dedicated widget simulator previewing the 4x2 widgets in real-time:
- Switch between **"Now"** widget (left animated/still SVG scene, right countdown and progress bar) and **"All Prayers"** widget (two-column full schedule).
- Synchronized live with active location, calculation method, time adjustments, and theme.

### R4. Theme, Visual Fidelity & Typography
- Faithful adherence to design tokens:
  - Dark: Background `#0A0A0B`, Card `#1C1C1E`, Text `#FFFFFF`, Secondary `#98989D`
  - Light: Background `#F2F2F7`, Card `#FFFFFF`, Text `#1C1C1E`, Secondary `#6E6E73`
  - Prayer accents: Fajr `#E8A0BF`/`#B83A72`, Dhuhr `#8FD0FF`/`#1569B0`, Asr `#F2B15A`/`#9A5B00`, Maghrib `#FF7A59`/`#C23B1F`, Isha `#8E9CFF`/`#4553C7`
- Preserve all 5 animated SVG scenes (Fajr dawn mist, Dhuhr bright sky, Asr golden afternoon, Maghrib sunset, Isha night) and CSS keyframe animations (`.tw`, `.pulse`, `.drift`, `.fly`, etc.), respecting `prefers-reduced-motion`.
- Fonts: Google Fonts `Figtree` and `Amiri`.

### R5. Persistence & Local Development Server
- State (selected location, custom coordinates, calculation method, Asr rule, per-prayer adjustments, theme preference, language preference) persisted in `localStorage`.
- Zero-friction local development server that boots immediately and allows instant previewing in any web browser.

## Acceptance Criteria

### Precision & Calculation Verification
- [ ] Programmatic unit tests compare computed prayer times against reference calculation tables for New York, Makkah, London, and Cairo across different dates.
- [ ] Changing calculation method or Asr rule immediately recalculates prayer times accurately.
- [ ] Applying manual minute adjustments (e.g., +2 min on Fajr, -3 min on Maghrib) immediately shifts displayed times and persists after page refresh.
- [ ] Qibla bearing mathematically matches Kaaba coordinates (21.4225° N, 39.8262° E) within ±0.1°.

### UI & Interaction Acceptance
- [ ] Local web server starts without errors and the web application opens cleanly in the browser.
- [ ] Seamless navigation between Times, Calculation Method, Location, and Settings screens.
- [ ] Dark and Light mode toggling matches the design handoff 1:1.
- [ ] Widget simulator accurately updates in real time with the active prayer and countdown.
- [ ] Audio preview plays when selecting adhan sounds in Settings.
- [ ] No native APK build is initiated.
