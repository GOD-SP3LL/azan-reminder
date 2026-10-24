## 2026-10-23T20:48:42Z
You are Astronomical Calculation Engine Worker for the Azan interactive Web Application project.
Your working directory is: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_worker_m1_1
You MUST read the original user request at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\ORIGINAL_REQUEST.md
You MUST read PROJECT.md at: c:\Users\hashi\OneDrive\Documents\azan reminder\PROJECT.md
You MUST read the technical investigation report from Explorer 3 at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_explorer_survey_3\report.md

File Ownership: You have EXCLUSIVE write ownership of:
- c:\Users\hashi\OneDrive\Documents\azan reminder\package.json
- c:\Users\hashi\OneDrive\Documents\azan reminder\src\core\ (all files within)
- c:\Users\hashi\OneDrive\Documents\azan reminder\tests\unit\ (all files within)
DO NOT touch tests/e2e/, TEST_INFRA.md, or TEST_READY.md.

MANDATORY INTEGRITY WARNING:
DO NOT CHEAT. All implementations must be genuine. DO NOT hardcode test results, create dummy/facade implementations, or circumvent the intended task. A teamwork_preview_auditor will independently verify your work. Integrity violations WILL be detected and your work WILL be rejected.

Explicit Constraints:
- Zero calculation errors: Calculations must match audited Meeus equations and official authority ephemeris data.
- Manual time adjustment feature: Support -60 to +60 min per prayer (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) and global offset, correctly integrated into the prayer times lifecycle.
- Hold Native APK Build: Do NOT build Android APK.

Task:
1. Initialize package.json in project root with "type": "module" and install/vendor adhan@4.4.6 (or include audited zero-dependency adhan ESM module).
2. Implement src/core/adhanWrapper.js:
   - Clean, robust ESM module wrapping adhan.
   - Support 12 authorities (ISNA, MWL, Egyptian, UmmAlQura, Karachi, MoonsightingCommittee, Turkey/Diyanet, Dubai, Kuwait, Qatar, Singapore, Tehran).
   - Support Standard (Shafi'i/Maliki/Hanbali, 1x shadow) and Hanafi (2x shadow) Asr.
   - Support High Latitude rules (Middle of the Night, Seventh of the Night, Twilight Angle).
   - Implement the Manual Time Adjustment system: per-prayer minute offsets (-60 to +60 min) and global offset injected into calculation parameters so active prayer, next prayer, time remaining, and progress % reflect adjusted times accurately.
3. Implement src/core/qibla.js:
   - Great-circle forward azimuth calculation to Kaaba (21.4225241° N, 39.8261818° E) returning numeric bearing (0-360°) and compass cardinal (e.g. '58° NE') with accuracy within ±0.1°.
4. Implement src/core/types.js:
   - Type definitions and helper functions for prayer intervals, formatting, and countdown calculations.
5. Implement tests/unit/calculations.test.js & tests/unit/adjustments.test.js & tests/unit/qibla.test.js:
   - Programmatic unit tests validating against the 20 reference ephemeris benchmark fixtures for New York, Makkah, London, and Cairo from Explorer 3's report.
   - Validate minute adjustments (-60 to +60 min) shifting calculated times and active prayer state.
   - Validate Qibla bearing accuracy.
6. Execute the unit test runner and verify 100% of tests pass.
7. Document commands, outputs, and verified results in handoff.md in your working directory and notify the orchestrator via send_message.
