## 2026-10-23T21:46:25Z
You are Multi-Screen UI & Animations Worker for Milestone M3.
Your working directory is: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_worker_m3_1
You MUST read the original user request at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\ORIGINAL_REQUEST.md
You MUST read PROJECT.md at: c:\Users\hashi\OneDrive\Documents\azan reminder\PROJECT.md
You MUST read the UI Spec Miner report at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_spec_miner_survey_1\report.md
You MUST reference: azan-app-v1-dark.html and azan-app-v1-light.html in project root.

File Ownership: You have EXCLUSIVE write ownership of:
- c:\Users\hashi\OneDrive\Documents\azan reminder\src\ui\ (all files within)
- c:\Users\hashi\OneDrive\Documents\azan reminder\src\styles\ (all files within)
- c:\Users\hashi\OneDrive\Documents\azan reminder\tests\unit\ui.test.js
DO NOT touch src/core/, src/store/, src/services/, tests/e2e/, or TEST_READY.md.

MANDATORY INTEGRITY WARNING:
DO NOT CHEAT. All implementations must be genuine. DO NOT hardcode test results, create dummy/facade implementations, or circumvent the intended task. A teamwork_preview_auditor will independently verify your work. Integrity violations WILL be detected and your work WILL be rejected.

Tasks for Milestone M3:
1. Implement src/styles/:
   - tokens.css: Strict color fidelity from source HTML: Dark (#0A0A0B, card #1C1C1E, text #FFFFFF, secondary #98989D) and Light (#F2F2F7, card #FFFFFF, text #1C1C1E, secondary #6E6E73), prayer accents (Fajr #E8A0BF/#B83A72, Dhuhr #8FD0FF/#1569B0, Asr #F2B15A/#9A5B00, Maghrib #FF7A59/#C23B1F, Isha #8E9CFF/#4553C7).
   - animations.css: All 11 CSS keyframes (.tw, .pulse, .drift, .drift2, .fly, .shim, .float, .flick, .shoot, .spin, .gr) and @media (prefers-reduced-motion: reduce).
   - app.css: Layout, 44px phone frame, 20px squircle cards, 12px squircle scene containers, buttons, toggle switches, form inputs, modal backdrop.
2. Implement src/ui/components/:
   - scenes.js: Full SVG implementations of all 5 prayer scenes (Fajr dawn mist, Dhuhr bright sky, Asr golden afternoon, Maghrib sunset, Isha night) using vector definitions from prototype, gradient defs, filters, and animation classes.
   - adjustmentsModal.js: Modal dialog providing minute offset steppers/sliders (-60 to +60 min) for Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha, and global offset with immediate reactive updates.
   - navigation.js: 4-tab bottom navigation (Times, Qibla, Calendar, Settings) with active indicators and SVG icons.
3. Implement src/ui/screens/:
   - timesScreen.js: Location header, Hijri date, active prayer card with current SVG scene, countdown ("in Xh Ym"), progress bar, schedule table with active dot, Qibla card.
   - calculationScreen.js: Live preview strip, authority radio list (12 authorities with degree details), Asr segmented toggle (Standard vs Hanafi), high-lat picker.
   - locationScreen.js: Map preview with pulsing beacon, GPS toggle, auto-suggest banner based on coordinates, search input, saved locations list.
   - settingsScreen.js: Links, language toggle (Arabic, English, Both), appearance toggle (Auto, Light, Dark), scene images toggle, reminders toggle, adhan sound selector with audio preview button, and adjustments modal link.
4. Implement src/ui/app.js:
   - Root UI coordinator subscribing to state store (src/store/state.js), rendering active screen, managing adjustments modal, and running 1-second clock tick for countdowns.
5. Implement tests/unit/ui.test.js:
   - Unit tests validating component markup, SVG scene rendering, modal controls, and theme switching.
6. Verification:
   - Run npm test (ensure all unit tests pass)
   - Run node tests/e2e/runner.js (ensure all 193 E2E tests pass)
7. Write handoff.md in your working directory and notify orchestrator via send_message.
