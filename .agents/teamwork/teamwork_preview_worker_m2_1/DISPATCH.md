## 2026-10-23T21:24:30Z
You are State Management & Services Worker for Milestone M2.
Your working directory is: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_worker_m2_1
You MUST read the original user request at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\ORIGINAL_REQUEST.md
You MUST read PROJECT.md at: c:\Users\hashi\OneDrive\Documents\azan reminder\PROJECT.md

File Ownership: You have EXCLUSIVE write ownership of:
- c:\Users\hashi\OneDrive\Documents\azan reminder\src\store\ (all files within)
- c:\Users\hashi\OneDrive\Documents\azan reminder\src\services\ (all files within)
- c:\Users\hashi\OneDrive\Documents\azan reminder\tests\unit\state.test.js
- c:\Users\hashi\OneDrive\Documents\azan reminder\tests\unit\services.test.js
DO NOT touch src/core/, tests/e2e/, or TEST_READY.md.

MANDATORY INTEGRITY WARNING:
DO NOT CHEAT. All implementations must be genuine. DO NOT hardcode test results, create dummy/facade implementations, or circumvent the intended task. A teamwork_preview_auditor will independently verify your work. Integrity violations WILL be detected and your work WILL be rejected.

Tasks for Milestone M2:
1. Implement src/store/defaultState.js:
   - Export DEFAULT_STATE conforming to PROJECT.md § Interface Contracts.
   - Initial location: New York, NY (40.7128, -74.0060).
   - Calculation settings: authority 'NorthAmerica', madhab 'shafi', highLatitudeRule 'twilightAngle', adjustments (fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0), globalOffset: 0.
   - theme: 'dark', language: 'both', sceneImagesEnabled: true, activeScreen: 'times', widgetMode: 'now', adhanSound: 'makkah', remindersEnabled: true, reminderMinutesBefore: 15.
2. Implement src/store/storage.js:
   - Provide safe loadState() and saveState(state).
   - Node-safe fallback (if window or localStorage is undefined, use memory storage).
   - Validate and sanitize loaded state; merge with DEFAULT_STATE so corrupt or missing keys are gracefully recovered.
3. Implement src/store/state.js:
   - Reactive store: getState(), setState(partialOrUpdater), subscribe(listener), resetState().
   - Maintain current calculated prayer schedule: whenever location, calculation parameters, or offsets change, recompute the schedule via src/core/adhanWrapper.js.
   - Provide convenient actions: setLocation, setCalculationSettings, setPrayerAdjustment(prayer, minutes), setGlobalOffset(minutes), setTheme, setLanguage, setActiveScreen, setWidgetMode, setAdhanSound.
4. Implement src/services/locationService.js:
   - PRESET_LOCATIONS: New York, Makkah, Istanbul, London, Cairo (with latitude, longitude, timezone, auto-suggested authority, e.g. Makkah -> UmmAlQura, London -> MuslimWorldLeague, Cairo -> Egyptian, New York -> NorthAmerica, Istanbul -> Turkey).
   - searchLocations(query): filters presets and provides search suggestions.
   - formatCoordinates(lat, lng): returns e.g. '40.71° N, 74.01° W'.
5. Implement src/services/hijriService.js:
   - Zero-dependency Hijri date formatting using Intl.DateTimeFormat with islamic-umalqura calendar.
   - Formats e.g. '6 Safar 1448H', 'Tuesday, July 21, 2026', and detects Ramadan.
6. Implement src/services/audioService.js:
   - Web Audio API synthesizer for Adhan audio preview (Makkah, Madinah, Al-Aqsa, Egypt).
   - Uses AudioContext oscillators with musical harmonic intervals and soft envelopes, allowing offline preview in browser without needing heavy external audio assets.
   - Exposes playAdhanPreview(soundId, onEnd), stopAdhanPreview(), isPlaying().
7. Implement tests/unit/state.test.js & tests/unit/services.test.js:
   - Validate state mutations, subscription notifications, localStorage persistence, offset updates recalculating schedule, location suggestions, Hijri date calculations, and audio service initialization.
8. Execute tests: npm test and node tests/e2e/runner.js (verify 100% pass).
9. Write handoff.md in your working directory and notify the orchestrator via send_message.
