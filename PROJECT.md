# Project: Interactive Azan Web Application & Widget Simulator

## Architecture
The application is structured into decoupled, modular layers with clean unidirectional data flow:
1. **Core Ephemeris & Calculation Engine (`src/core/`)**:
   - Encapsulates `adhan@4.4.6` high-precision astronomical algorithms (Jean Meeus).
   - Manages calculation authority parameters (ISNA, MWL, Egyptian, Umm al-Qura, Karachi, Moonsighting, Diyanet, etc.).
   - Evaluates Asr juristic methods: Standard (1x shadow) vs Hanafi (2x shadow).
   - High Latitude adjustment rules: Angle-based, Middle of the Night, One-Seventh.
   - Great-circle forward azimuth Qibla bearing calculation (Kaaba coordinates `21.4225° N, 39.8262° E`).
   - Manual minute adjustments pipeline: applies per-prayer minute offsets (-60 to +60 min) and global offsets directly before time quantization, preserving strict mathematical integrity.
2. **State Management & Persistence Store (`src/store/`)**:
   - Single source of truth for location, prayer calculation settings, minute adjustments, theme (Auto/Dark/Light), language (Arabic/English/Both), and audio/reminder preferences.
   - Transparently serializes and hydrates state from `localStorage`.
   - Dispatches reactive state updates to subscribers.
3. **Services Layer (`src/services/`)**:
   - Location management with geocoding search and saved locations (New York, Makkah, Istanbul, London, Cairo).
   - Audio synthesis / Web Audio API playback for Adhan sound previews.
   - Hijri date calculations utilizing native `Intl.DateTimeFormat` with `islamic-umalqura` calendar.
4. **Interactive Multi-Screen Application UI (`src/ui/`)**:
   - Times Screen, Calculation Method Screen, Location Screen, Settings Screen, Bottom Navigation.
   - Time Adjustments modal with intuitive steppers/sliders (-60 to +60 min) per prayer.
   - 5 Animated SVG scenes (Fajr dawn mist, Dhuhr bright sky, Asr golden afternoon, Maghrib sunset, Isha night) with 11 CSS keyframe animations, strictly respecting `prefers-reduced-motion`.
5. **Home-Screen Widget Simulator (`src/ui/widgets/`)**:
   - Interactive 4x2 widget simulator previewing "Now" and "All Prayers" widgets.
   - Real-time 1-second clock tick synchronizing countdown, progress bar, active prayer highlight, and current theme with main application state.
6. **Local Development Server & Packaging**:
   - Zero-friction local development server booting immediately without native build tools.
   - Native APK builds are explicitly on hold.

---

## Feature Inventory
Every feature extracted from `ORIGINAL_REQUEST.md` and the survey reports is mapped below:

| # | Feature | Description | Milestone | Source |
|---|---------|-------------|-----------|--------|
| 1 | Astronomical Ephemeris Calculation | Integrate audited `adhan` library implementing Jean Meeus solar/prayer algorithms | M1 | ORIGINAL_REQUEST §R1 |
| 2 | 12 Global Calculation Authorities | ISNA, MWL, Egyptian Survey, Umm al-Qura Makkah, Karachi, Moonsighting, Diyanet, etc. | M1 | ORIGINAL_REQUEST §R1 |
| 3 | Juristic Asr Methods | Standard (Shafi'i/Maliki/Hanbali, 1x shadow) and Hanafi (2x shadow) | M1 | ORIGINAL_REQUEST §R1 |
| 4 | High Latitude Adjustments | Angle-based, Middle of the Night, and Seventh of the Night rules | M1 | ORIGINAL_REQUEST §R1 |
| 5 | Manual Time Adjustment Pipeline | Per-prayer offsets (-60 to +60 min) for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha + global offset | M1 | ORIGINAL_REQUEST §R1 |
| 6 | Qibla Bearing Calculation | Great-circle forward azimuth to Kaaba (21.4225° N, 39.8262° E) within ±0.1° accuracy | M1 | ORIGINAL_REQUEST §R1 |
| 7 | Zero Calculation Errors Verification | Programmatic validation against 20 reference ephemeris benchmark fixtures (NY, Makkah, London, Cairo) | M1, E2E | ORIGINAL_REQUEST §AC |
| 8 | Persistent State Store | Hydration and synchronization with `localStorage` for all settings, offsets, and locations | M2 | ORIGINAL_REQUEST §R5 |
| 9 | Preset & Custom Locations | New York, Makkah, Istanbul, London, Cairo + search + custom coordinates + GPS simulation | M2 | ORIGINAL_REQUEST §R2 |
| 10 | Hijri Date Formatting | Accurate lunar date calculation via `Intl.DateTimeFormat(..., {calendar: 'islamic-umalqura'})` | M2 | ORIGINAL_REQUEST §R2 |
| 11 | Audio Preview Service | Web Audio API / Audio playback for Adhan audio previews (Makkah, Madinah, Al-Aqsa, Egypt) | M2 | ORIGINAL_REQUEST §R2 |
| 12 | Times Screen | Hijri date, active prayer card, animated SVG scene, countdown ("in Xh Ym"), progress bar, schedule table, Qibla card | M3 | ORIGINAL_REQUEST §R2 |
| 13 | Calculation Method Screen | Live preview strip showing calculated times, authority radio selector, Asr segmented toggle, high-lat picker | M3 | ORIGINAL_REQUEST §R2 |
| 14 | Location Screen | Interactive map preview with pulsing beacon, GPS toggle, auto-suggested banner, search, saved locations list | M3 | ORIGINAL_REQUEST §R2 |
| 15 | Settings Screen & Time Adjustments Modal | Links, language toggle (Arabic, English, Both), appearance toggle, scene images toggle, reminders, modal for offsets | M3 | ORIGINAL_REQUEST §R2 |
| 16 | Bottom Navigation Bar | Seamless tab switching between Times, Qibla, Calendar, and Settings with SVG icons | M3 | ORIGINAL_REQUEST §R2 |
| 17 | 5 Animated SVG Scenes | Fajr dawn mist, Dhuhr bright sky, Asr golden afternoon, Maghrib sunset, Isha night with 11 CSS keyframes | M3 | ORIGINAL_REQUEST §R4 |
| 18 | Dark & Light Design Tokens | Strict color fidelity: `#0A0A0B`/`#1C1C1E` dark, `#F2F2F7`/`#FFFFFF` light, prayer accents, Figtree & Amiri fonts | M3 | ORIGINAL_REQUEST §R4 |
| 19 | Accessibility & Reduced Motion | `@media (prefers-reduced-motion: reduce)` disabling all animations cleanly | M3 | ORIGINAL_REQUEST §R4 |
| 20 | Home-Screen Widget Simulator | Dedicated simulator previewing 4x2 widgets in real-time, toggling "Now" vs "All Prayers" | M4 | ORIGINAL_REQUEST §R3 |
| 21 | "Now" Widget (4x2) | Left 140x148 animated/still SVG scene, right countdown and progress bar | M4 | ORIGINAL_REQUEST §R3 |
| 22 | "All Prayers" Widget (4x2) | Two-column full schedule, past prayer dimming, active prayer highlight pill and indicator dot | M4 | ORIGINAL_REQUEST §R3 |
| 23 | Live Reactive Widget Synchronization | Real-time 1s clock tick synchronizing widgets with location, calculation method, minute adjustments, and theme | M4 | ORIGINAL_REQUEST §R3 |
| 24 | Dev Server & Packaging | Zero-friction local development server that boots immediately and allows instant previewing in browser | M5 | ORIGINAL_REQUEST §R5 |
| 25 | Hold Native APK Build | Enforcement that NO native Android APK build is initiated | M5 | ORIGINAL_REQUEST Constraints |
| 26 | E2E Testing Suite (Tiers 1-4) | Comprehensive opaque-box test suite published via `TEST_READY.md` covering all features | E2E Track | ORIGINAL_REQUEST §AC |
| 27 | Final Milestone Verification & Tier 5 Hardening | Pass 100% of E2E tests, followed by adversarial coverage hardening | M6 | Orchestrator Plan |

---

## Milestones

| # | Name | Scope | Dependencies | Status |
|---|------|-------|-------------|--------|
| E2E | E2E Testing Track | Test harness, test runner, Tiers 1-4 tests (Category-Partition, BVA, Pairwise, Real-world), publish `TEST_READY.md` | none | DONE |
| M1 | Astronomical Calculation Engine | High-precision ephemeris calculation module wrapping `adhan`, authorities, Asr methods, high-latitude rules, Qibla azimuth, manual offsets pipeline (-60 to +60 min), and 20 benchmark unit tests | none | DONE |
| M2 | State Management & Services | Reactive state store, `localStorage` persistence, location presets/search, Hijri formatting, and Web Audio API adhan preview player | M1 | DONE |
| M3 | Interactive Web App UI | 4 app screens (Times, Calculation, Location, Settings + Adjustments Modal), bottom navigation, 5 animated SVG scenes, dark/light themes | M2 | IN_PROGRESS |
| M4 | Home-Screen Widget Simulator | Dedicated 4x2 widget simulator ("Now" & "All Prayers"), real-time 1s sync with location, calculation, adjustments, and theme | M3 | PLANNED |
| M5 | Dev Server & Packaging | Zero-friction local development server, instant browser preview, application integration, native APK hold check | M4 | PLANNED |
| M6 | Final Milestone & Hardening | Pass 100% of E2E test suite (Tiers 1-4) from `TEST_READY.md`, followed by Tier 5 adversarial coverage hardening | M5, E2E | PLANNED |

---

## Interface Contracts

### 1. Calculation Engine ↔ State Store
```typescript
interface CalculationSettings {
  authority: 'NorthAmerica' | 'MuslimWorldLeague' | 'Egyptian' | 'UmmAlQura' | 'Karachi' | 'MoonsightingCommittee' | 'Turkey' | 'Dubai';
  madhab: 'shafi' | 'hanafi';
  highLatitudeRule: 'middleOfTheNight' | 'seventhOfTheNight' | 'twilightAngle';
  adjustments: {
    fajr: number;    // -60 to +60
    sunrise: number; // -60 to +60
    dhuhr: number;   // -60 to +60
    asr: number;     // -60 to +60
    maghrib: number; // -60 to +60
    isha: number;    // -60 to +60
  };
  globalOffset: number; // minutes
}

interface CalculatedPrayerSchedule {
  date: Date;
  hijriDateString: string;
  fajr: Date;
  sunrise: Date;
  dhuhr: Date;
  asr: Date;
  maghrib: Date;
  isha: Date;
  currentPrayer: 'fajr' | 'sunrise' | 'dhuhr' | 'asr' | 'maghrib' | 'isha' | 'none';
  nextPrayer: 'fajr' | 'sunrise' | 'dhuhr' | 'asr' | 'maghrib' | 'isha';
  nextPrayerTime: Date;
  timeRemainingSeconds: number;
  timeRemainingFormatted: string; // e.g. "in 5h 6m"
  progressPercent: number;        // 0 to 100
  qiblaBearing: number;           // degrees relative to True North
  qiblaCardinal: string;          // e.g. "58° NE"
}
```

### 2. State Store ↔ UI Components
```typescript
interface AppState {
  location: {
    name: string;
    latitude: number;
    longitude: number;
    timezone?: string;
  };
  calculation: CalculationSettings;
  theme: 'auto' | 'light' | 'dark';
  language: 'arabic' | 'english' | 'both';
  sceneImagesEnabled: boolean;
  activeScreen: 'times' | 'calculation' | 'location' | 'settings';
  widgetMode: 'now' | 'all';
  adhanSound: 'makkah' | 'madinah' | 'alaqsa' | 'egypt';
  remindersEnabled: boolean;
  reminderMinutesBefore: number;
}
```

### 3. State Store ↔ Home-Screen Widget Simulator
```typescript
interface WidgetDataContract {
  theme: 'dark' | 'light';
  locationName: string;
  dateFormatted: string;
  hijriFormatted: string;
  activePrayer: {
    id: 'fajr' | 'sunrise' | 'dhuhr' | 'asr' | 'maghrib' | 'isha';
    nameEn: string;
    nameAr: string;
    accentColor: string;
    timeFormatted: string;
    nextNameAr: string;
    nextTimeFormatted: string;
    countdownFormatted: string;
    progressPercent: number;
  };
  schedule: Array<{
    id: string;
    nameAr: string;
    nameEn: string;
    timeFormatted: string;
    isPast: boolean;
    isActive: boolean;
    accentColor: string;
  }>;
}
```

---

## Code Layout
```
c:\Users\hashi\OneDrive\Documents\azan reminder\
├── index.html                           # Root application & simulator entry point
├── package.json                         # Dependencies (adhan, dev tools)
├── server.js                            # Zero-friction dev server (or Vite config)
├── src/
│   ├── main.js                          # Main application bootstrap
│   ├── core/
│   │   ├── adhanWrapper.js              # Audited calculation wrapper
│   │   ├── authorities.js               # Authority presets and parameters
│   │   ├── qibla.js                     # Qibla forward azimuth calculation
│   │   └── types.js                     # Core types and interfaces
│   ├── store/
│   │   ├── state.js                     # Reactive store and dispatch
│   │   ├── storage.js                   # LocalStorage persistence manager
│   │   └── defaultState.js              # Default configurations
│   ├── services/
│   │   ├── locationService.js           # Presets and coordinate search
│   │   ├── audioService.js              # Web Audio API adhan sound player
│   │   └── hijriService.js              # Intl lunar calendar calculation
│   ├── ui/
│   │   ├── app.js                       # Top-level screen coordinator
│   │   ├── components/
│   │   │   ├── scenes.js                # 5 animated SVG scene components
│   │   │   ├── adjustmentsModal.js      # Time adjustments modal (-60 to +60 min)
│   │   │   └── navigation.js            # Bottom navigation bar
│   │   ├── screens/
│   │   │   ├── timesScreen.js           # Times screen
│   │   │   ├── calculationScreen.js     # Calculation method screen
│   │   │   ├── locationScreen.js        # Location screen
│   │   │   └── settingsScreen.js        # Settings screen
│   │   └── widgets/
│   │       ├── widgetSimulator.js       # Widget simulator controller
│   │       ├── widgetNow.js             # "Now" 4x2 widget
│   │       └── widgetSchedule.js        # "All Prayers" 4x2 widget
│   └── styles/
│       ├── tokens.css                   # Design tokens (dark & light)
│       ├── animations.css               # 11 CSS keyframes and reduced-motion
│       ├── app.css                      # App screens styling
│       └── widgets.css                  # 4x2 widget styling
└── tests/
    ├── e2e/                             # Dual Track: E2E test runner and specs
    │   ├── runner.js                    # Opaque-box E2E test runner
    │   ├── tier1_features.test.js       # Tier 1: Feature coverage
    │   ├── tier2_boundaries.test.js     # Tier 2: Boundary & corner cases
    │   ├── tier3_pairwise.test.js       # Tier 3: Cross-feature combinations
    │   └── tier4_realworld.test.js      # Tier 4: Real-world scenarios
    └── unit/
        ├── calculations.test.js         # 20 reference ephemeris benchmark tests
        ├── adjustments.test.js          # Minute adjustments tests (-60 to +60)
        ├── qibla.test.js                # Qibla accuracy tests (±0.1°)
        └── state.test.js                # State persistence tests
```
