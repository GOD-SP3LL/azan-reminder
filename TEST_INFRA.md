# E2E Test Infrastructure Specification

## 1. Executive Summary & Purpose

This document defines the End-to-End (E2E) testing infrastructure for the **Interactive Azan Web Application & Home-Screen Widget Simulator**. The testing framework is engineered to validate that all astronomical calculations, user preference state mutations, multi-screen user interfaces, animated SVG scenes, and real-time widget simulator synchronization conform strictly to `ORIGINAL_REQUEST.md` and `PROJECT.md`.

The test infrastructure operates under an **opaque-box paradigm**: tests interact exclusively with public module interfaces, DOM/HTML outputs, persisted state contracts, and observable behaviors without relying on private implementation details.

---

## 2. Architecture & Design Principles

### 2.1 Zero-Dependency Pure Node.js Test Runner
To ensure zero friction and rapid execution across any environment without complex build toolchains:
- The E2E runner (`tests/e2e/runner.js`) executes directly via standard Node.js:
  ```bash
  node tests/e2e/runner.js
  ```
- No external test frameworks (Jest, Mocha, Vitest) or runtime dependencies are required.
- Provides native support for asynchronous test suites (`async/await`), test timeouts, before/after hooks, and detailed colorized diagnostic output.
- Exits cleanly with status code `0` on 100% pass, and non-zero code on test failure.

### 2.2 Progressive Testability & Interface Contracts
In accordance with milestone progress (M1 through M6):
- Tests dynamically adapt to available implementation modules in `src/`.
- If an implementation file is present, tests verify the live module directly.
- When validating against specifications, tests execute against verified Jean Meeus ephemeris equations, the authoritative HTML/SVG source prototypes (`azan-app-v1-dark.html`, `azan-widgets-dark.html`), and interface contracts defined in `PROJECT.md`.
- No mock or facade tests: every test performs genuine mathematical, contractual, or structural validation.

### 2.3 Determinism & Repeatability
- Fixed reference dates (Spring Equinox, Summer Solstice, Autumn Equinox, Winter Solstice, July 21 Prototype Date).
- Fixed geographic coordinates for benchmark locations (New York, Makkah, London, Cairo, Istanbul).
- Kaaba reference coordinates: `21.4225241° N, 39.8261818° E`.
- Explicit timezones and timestamps to eliminate machine-specific locale variances.

---

## 3. The 4-Tier Test Hierarchy

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TIER 4: REAL-WORLD SCENARIOS                    │
│   Full user journeys: NY mosque offsets, traveler to Makkah,           │
│   London summer high-lat twilight, widget simulator 1s ticking         │
├────────────────────────────────────────────────────────────────────────┤
│                    TIER 3: CROSS-FEATURE PAIRWISE                      │
│   Combinatorial interactions: Authority × Asr × HighLat × Offsets      │
│   × Theme × Language × Widget Mode                                     │
├────────────────────────────────────────────────────────────────────────┤
│                   TIER 2: BOUNDARY & CORNER CASES                      │
│   Limit inputs: -60m/+60m clamping, midnight crossovers, leap years,   │
│   extreme latitudes (70°N), equator, Kaaba anti-meridian               │
├────────────────────────────────────────────────────────────────────────┤
│                      TIER 1: FEATURE COVERAGE                          │
│   Minimum 5 test cases per feature across all 27 features in           │
│   PROJECT.md (Ephemeris, Authorities, Asr, Qibla, 4 Screens, Widgets)  │
└────────────────────────────────────────────────────────────────────────┘
```

### 3.1 Tier 1: Feature Coverage (`tests/e2e/tier1_features.test.js`)
Systematically covers all 27 features with at least 5 distinct test cases per feature (minimum 135 test cases total):
1. **Astronomical Ephemeris Calculation**: Jean Meeus algorithms, Julian Day, solar declination, transit, sunrise/sunset, Fajr/Isha.
2. **12 Global Calculation Authorities**: ISNA, MWL, Egyptian, Umm al-Qura, Karachi, Moonsighting Committee, Diyanet Turkey, Dubai, Kuwait, Qatar, Singapore, Tehran.
3. **Juristic Asr Methods**: Standard Shafi'i/Maliki/Hanbali ($1\times$ shadow) vs Hanafi ($2\times$ shadow).
4. **High Latitude Adjustments**: Angle-based (`TwilightAngle`), Middle of the Night (`MiddleOfTheNight`), One-Seventh (`SeventhOfTheNight`).
5. **Manual Time Adjustment Pipeline**: Individual minute offsets ($-60$ to $+60$ min) for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha, and global offset.
6. **Qibla Bearing Calculation**: Great-circle forward azimuth within $\pm 0.1^\circ$ and 8-point compass cardinal direction.
7. **Zero Calculation Errors Verification**: Validation against 20 reference ephemeris benchmarks (New York, Makkah, London, Cairo).
8. **Persistent State Store**: Hydration and serialization with `localStorage` for all settings, offsets, and locations.
9. **Preset & Custom Locations**: Preset cities (NY, Makkah, Istanbul, London, Cairo), search, custom coordinates, and GPS simulation.
10. **Hijri Date Formatting**: Lunar date formatting via `Intl.DateTimeFormat` with `islamic-umalqura` calendar.
11. **Audio Preview Service**: Web Audio API / Audio playback for Adhan audio previews (Makkah, Madinah, Al-Aqsa, Egypt).
12. **Times Screen**: Hijri date, active prayer card, countdown, progress bar, schedule table, and Qibla card.
13. **Calculation Method Screen**: Live preview strip, calculation authority radio selector, Asr segmented toggle, high-lat picker.
14. **Location Screen**: Map preview with pulsing beacon, GPS toggle, auto-suggested method banner, search, saved locations.
15. **Settings Screen & Adjustments Modal**: Language toggle, appearance toggle, scene toggle, reminders, time adjustments modal.
16. **Bottom Navigation Bar**: Seamless tab switching between Times, Qibla, Calendar, and Settings.
17. **5 Animated SVG Scenes**: Fajr dawn mist, Dhuhr bright sky, Asr golden afternoon, Maghrib sunset, Isha night.
18. **Dark & Light Design Tokens**: Strict color fidelity (`#0A0A0B`/`#1C1C1E` dark, `#F2F2F7`/`#FFFFFF` light, prayer accents).
19. **Accessibility & Reduced Motion**: `@media (prefers-reduced-motion: reduce)` disabling all animations cleanly.
20. **Home-Screen Widget Simulator**: 4x2 widget preview toggling "Now" and "All Prayers".
21. **"Now" Widget (4x2)**: Left 140x148 animated/still scene, right countdown and progress bar.
22. **"All Prayers" Widget (4x2)**: Two-column full schedule, past prayer dimming, active prayer highlight pill and indicator dot.
23. **Live Reactive Widget Synchronization**: 1-second clock tick synchronizing widgets with location, calculation method, adjustments, and theme.
24. **Dev Server & Packaging**: Zero-friction local development server booting immediately without native tools.
25. **Hold Native APK Build**: Enforcement that NO native Android APK build is initiated.
26: **E2E Testing Suite**: Publication and execution of Tiers 1-4.
27: **Final Milestone Verification & Hardening**: 100% pass across all test suites.

### 3.2 Tier 2: Boundary & Corner Cases (`tests/e2e/tier2_boundaries.test.js`)
Stress tests boundary conditions, extreme values, and mathematical singularity handling:
- **Time Offset Boundaries**: Clamping and exact behavior at $-60$ min, $+60$ min, $0$ min, and out-of-range rejections ($<-60$, $>+60$).
- **Midnight Crossovers**: Late Isha rolling past 23:59 into next calendar day; early Fajr rolling before 00:00 into previous calendar day.
- **Calendar Boundaries**: Leap years (e.g. Feb 29, 2028), month boundaries (Dec 31 to Jan 1), daylight saving time transition dates.
- **Extreme Latitudes**: Polar circle coordinates ($66.5^\circ\text{ N}$ - Tromsø, Reykjavik $64.1^\circ\text{ N}$, North Pole $90^\circ\text{ N}$, Equator $0^\circ$).
- **Extreme Longitudes**: International Date Line ($180^\circ\text{ E/W}$), Kaaba anti-meridian ($180^\circ$ opposite Kaaba).
- **Invalid / Corrupt Inputs**: Malformed storage JSON, `NaN` coordinates, missing configuration fields.

### 3.3 Tier 3: Cross-Feature Combinations (`tests/e2e/tier3_pairwise.test.js`)
Tests orthogonal pairwise combinations of system features:
- Authority $\times$ Asr Method (e.g. Umm al-Qura + Hanafi Asr; ISNA + Standard Asr; Karachi + Standard Asr).
- High Latitude Rule $\times$ Summer Solstice in London (Angle-Based vs Middle of Night vs Seventh of Night).
- Manual Offsets $\times$ Active Prayer Countdown (Offsets causing immediate transition of active prayer and progress bar).
- Theme $\times$ Widget Mode (Dark mode "Now" widget vs Light mode "All Prayers" widget color fidelity).
- Language Preference $\times$ UI Render (Arabic typography in Amiri vs English in Figtree vs Both dual script).
- Ramadan Detection $\times$ Umm al-Qura (Automatic 120-minute Isha interval during Ramadan vs 90 minutes).

### 3.4 Tier 4: Real-World Application Scenarios (`tests/e2e/tier4_realworld.test.js`)
End-to-end user workflows simulating realistic operational use cases:
1. **User in New York aligns with Local Mosque**: User selects New York, notices local mosque has Fajr +5 min and Maghrib -3 min, opens Time Adjustments modal, sets offsets, checks Times Screen and Widget Simulator, verifies persistence after simulated reload.
2. **Traveler from New York to Makkah**: User switches location to Makkah, app triggers auto-suggested banner for Umm al-Qura method, user accepts, Qibla card points towards local Kaaba azimuth, times update immediately.
3. **London Summer Solstice High Latitude Resilience**: User in London on June 21 selects Muslim World League with `SeventhOfTheNight` rule; Fajr and Isha evaluate to valid non-NaN times without crashing.
4. **Widget Simulator Live Tick & Audio Preview**: User opens Widget Simulator, observes 1-second countdown progression, changes active theme to Light, tests Adhan audio preview for "Makkah" sound.

---

## 4. Test Runner Specifications (`tests/e2e/runner.js`)

### 4.1 CLI Interface
```bash
# Run all test suites across all 4 tiers
node tests/e2e/runner.js

# Run a specific tier
node tests/e2e/runner.js --tier=1
node tests/e2e/runner.js --tier=2
node tests/e2e/runner.js --tier=3
node tests/e2e/runner.js --tier=4

# Run tests matching a specific pattern
node tests/e2e/runner.js --filter="Qibla"

# Stop on first failure
node tests/e2e/runner.js --bail

# Verbose output with stack traces
node tests/e2e/runner.js --verbose
```

### 4.2 Assertion API Reference
The runner provides a comprehensive built-in assertion suite:
- `expect(actual).toBe(expected)`: Strict identity (`===`).
- `expect(actual).toEqual(expected)`: Deep equality for objects and arrays.
- `expect(actual).toBeCloseTo(expected, precision)`: Numeric proximity within $10^{-\text{precision}}$.
- `expect(actual).toBeGreaterThan(number)` / `toBeLessThan(number)`
- `expect(actual).toContain(itemOrSubstring)`: Array inclusion or substring match.
- `expect(actual).toMatch(regex)`: Regular expression pattern match.
- `expect(actual).toThrow(expectedError)`: Exception throwing validation.
- Negated forms: `expect(actual).not.toBe(...)`, `expect(actual).not.toContain(...)`, etc.

---

## 5. Directory Layout & Artifact Inventory

```
c:\Users\hashi\OneDrive\Documents\azan reminder\
├── TEST_INFRA.md                       # This infrastructure specification
├── TEST_READY.md                       # Readiness certification and test inventory
└── tests/
    └── e2e/
        ├── runner.js                   # Opaque-box test runner CLI
        ├── testHarness.js              # Shared test utilities, contracts & helpers
        ├── tier1_features.test.js      # Tier 1: 27 features × 5+ tests
        ├── tier2_boundaries.test.js    # Tier 2: Boundary value analysis
        ├── tier3_pairwise.test.js      # Tier 3: Combinatorial feature testing
        └── tier4_realworld.test.js     # Tier 4: End-to-end user journeys
```

---

## 6. Acceptance & Quality Gates

To achieve `TEST_READY` status:
1. All 4 test suite files and runner must exist and be free of syntax errors.
2. Tier 1 must provide $\ge 5$ tests per feature for all 27 features ($>135$ tests).
3. Tier 2, Tier 3, and Tier 4 must rigorously test boundaries, pairwise interactions, and end-to-end user workflows.
4. Running `node tests/e2e/runner.js` must execute all suites, display comprehensive diagnostics, and exit with code `0`.
