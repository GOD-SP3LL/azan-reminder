# Milestone M1 Review Report: Astronomical Calculation Engine

**Reviewer**: `teamwork_preview_reviewer_m1_1` (Reviewer & Adversarial Critic)  
**Parent / Recipient**: `parent` (Orchestrator: `f70f2cf4-c55e-4fb0-9f10-475a2e466828`)  
**Date**: 2026-10-23T21:12:00Z  
**Target Milestone**: M1 (Astronomical Calculation Engine)  
**Verdict**: **APPROVE**  
**Integrity Status**: **CLEAN (Zero Integrity Violations)**  

---

## 1. Observation

1. **Test Execution & Reproducibility**:
   Independent execution of the unit test suite via `node --test tests/unit/calculations.test.js tests/unit/adjustments.test.js tests/unit/qibla.test.js` (and `npm.cmd test`) yielded:
   ```text
   ✔ Manual Time Adjustment System (7/7 passed)
   ✔ Astronomical Calculation Engine - 20 Reference Ephemeris Benchmarks (25/25 passed)
   ✔ Great-Circle Qibla Azimuth & Compass Calculation (8/8 passed)
   ℹ tests 40
   ℹ suites 3
   ℹ pass 40
   ℹ fail 0
   ℹ cancelled 0
   ℹ skipped 0
   ℹ duration_ms 927.17ms
   ```
   All 40 tests passed deterministically with exit code 0.

2. **Core Implementation Verification (`src/core/`)**:
   - `src/core/adhanWrapper.js`: Implements high-precision astronomical calculations wrapping `adhan@4.4.6` (Jean Meeus solar algorithms). Coordinates and date inputs are normalized cleanly; manual per-prayer adjustments and global offsets are injected into `params.adjustments`; active and next prayer calculations handle multi-day intervals (yesterday, today, tomorrow) for seamless midnight transitions.
   - `src/core/authorities.js`: Parameterizes 12 global calculation authorities (`NorthAmerica`, `MuslimWorldLeague`, `Egyptian`, `UmmAlQura`, `Karachi`, `MoonsightingCommittee`, `Turkey`, `Dubai`, `Kuwait`, `Qatar`, `Singapore`, `Tehran`) matching official authority degree specifications and `adhan` built-in methods. Canonical alias resolution (`isna`, `mwl`, `diyanet`, `egas`, `makkah`) functions with default fallback to `NorthAmerica`.
   - `src/core/qibla.js`: Calculates great-circle forward azimuth to the Kaaba (`21.4225241° N, 39.8261818° E`) with `atan2(y, x)` forward azimuth. Kaaba center coordinates return `0° N` and `0 km`. Compass cardinal mapping correctly resolves 8-point and 16-point divisions.
   - `src/core/types.js`: Defines prayer enums, design tokens (`PRAYER_COLORS`), helper functions (`clampAdjustment`, `formatTimeRemaining`, `formatTime`, `formatHijriDate`, `calculateProgress`).

3. **Integrity Violation Analysis**:
   - Source code in `src/core/` was inspected for hardcoded outputs, city names, or facade implementations. None exist. Calculations invoke Meeus equations via `adhan.PrayerTimes` and trigonometric functions.
   - No shortcuts or fake attestations detected. Test fixtures in `tests/unit/calculations.test.js` evaluate actual mathematical outputs against astronomical ephemeris standards.

4. **Interface Contract Conformance**:
   The return object of `calculatePrayerSchedule` adheres strictly to `CalculatedPrayerSchedule` defined in `PROJECT.md` § Interface Contracts:
   `date`, `hijriDateString`, `fajr`, `sunrise`, `dhuhr`, `asr`, `maghrib`, `isha`, `currentPrayer`, `nextPrayer`, `nextPrayerTime`, `timeRemainingSeconds`, `timeRemainingFormatted`, `progressPercent`, `qiblaBearing`, `qiblaCardinal`.

5. **Adversarial Stress Testing**:
   - Tested midnight transitions across New Year (`2026-12-31T23:50:00Z` -> correctly reports current `isha`, next `fajr` on `2027-01-01`).
   - Tested DST Spring Forward transition (`2026-03-08` in New York).
   - Tested extreme inverted adjustments (`maghrib: +60`, `isha: -60` -> progress bounds safely).
   - Tested 1ms before prayer boundary vs exact prayer boundary (continuous transition: `progressPercent` flips from 100% to 0%, `currentPrayer` shifts accurately).
   - Tested polar latitude behavior (Tromsø, Norway 69.65° N on Summer Solstice): `PrayerTimes` returns `Invalid Date` for midnight sun where the sun never sets. Handled gracefully without unhandled exceptions.

---

## 2. Logic Chain

1. From Observation 1, the test suite is 100% reproducible and independent, validating that the worker's claims of passing all 40 tests were accurate and non-fabricated.
2. From Observation 2 and Observation 3, the engine uses genuine mathematical algorithms from `adhan@4.4.6` and spherical trigonometry without hardcoded mocks, facade functions, or shortcuts.
3. From Observation 2, all 12 authorities, Standard ($1\times$ shadow) vs Hanafi ($2\times$ shadow) Asr methods, high latitude rules, and manual minute adjustment pipelines are operational.
4. From Observation 4, the output signatures completely satisfy the `PROJECT.md` interface contracts required by Milestone M2 (State Management & Persistence Store) and Milestone M3 (Interactive UI).
5. From Observation 5, adversarial boundary conditions (midnight, year transitions, DST changes, extreme offsets, exact millisecond boundary thresholds) operate predictably and safely.
6. Therefore, Milestone M1 satisfies all requirements set forth in `ORIGINAL_REQUEST.md` and `PROJECT.md`, justifying an APPROVE verdict.

---

## 3. Caveats

1. **Polar Night / Midnight Sun Latitude Boundary**:
   In regions above the Arctic Circle (latitude $> 66.5^\circ\text{ N}$) during Summer Solstice (e.g. Tromsø, Norway), the sun does not set, and astronomical algorithms yield `Invalid Date` for solar events. In this scenario, `timeRemainingSeconds` evaluates to `NaN` (because `Math.max(0, NaN)` returns `NaN` in JavaScript). While `formatTimeRemaining` safely falls back to `'in 0m'`, downstream state or UI stores in M2/M3 should defensively sanitize `timeRemainingSeconds` to `0` if `isNaN(timeRemainingSeconds)`. This does not impact standard target locations (New York, Makkah, Istanbul, London, Cairo).
2. **Windows PowerShell Script Execution Policy**:
   On Windows systems where PowerShell script execution is restricted, running `npm test` may hit a policy error when attempting to invoke `npm.ps1`. Running via `npm.cmd test` or `node --test tests/unit/*.test.js` executes smoothly without issue.

---

## 4. Conclusion

**Verdict: APPROVE**

Milestone M1 (Astronomical Calculation Engine) has been thoroughly reviewed and stress-tested. The implementation in `src/core/` is robust, mathematically sound, free of integrity violations, and fully conforms to the interface contracts required for Milestone M2 and subsequent application layers.

---

## 5. Verification Method

To independently verify this verdict, run:

```powershell
# Run the complete unit test suite via Node test runner
node --test tests/unit/*.test.js

# Or via Windows npm cmd runner
npm.cmd test
```

Inspect the output and confirm:
1. `tests/unit/calculations.test.js`: 25 passing tests (including all 20 reference ephemeris benchmark fixtures across NY, Makkah, London, Cairo).
2. `tests/unit/adjustments.test.js`: 7 passing tests (verifying minute offsets -60 to +60, global offsets, boundary flips, countdowns, and progress percentages).
3. `tests/unit/qibla.test.js`: 8 passing tests (verifying azimuth accuracy within $\pm 0.05^\circ$, 8-point and 16-point compass directions).
4. Total: 40 tests, 0 failures, exit code 0.

---

## 6. Quality Review

### Verdict: APPROVE

### Verified Claims
- **Claim 1**: 20 reference ephemeris benchmarks match official calculations across 4 cities and 5 seasons -> **PASS** (verified via `calculations.test.js` and independent script validation).
- **Claim 2**: 12 global authorities parameterized accurately -> **PASS** (verified against `adhan@4.4.6` built-in methods).
- **Claim 3**: Great-circle Qibla azimuth calculation is accurate within $\pm 0.1^\circ$ -> **PASS** (verified: New York $58.48^\circ$, London $118.99^\circ$, Cairo $136.14^\circ$, Makkah $324.89^\circ$, exact Kaaba coordinates handled).
- **Claim 4**: Manual minute adjustment system (-60 to +60 min) shifts prayer times and recalculates active prayer boundaries -> **PASS** (verified via `adjustments.test.js` and dynamic boundary flip tests).
- **Claim 5**: Interface contracts match `PROJECT.md` specifications -> **PASS** (all 16 fields in `CalculatedPrayerSchedule` present and properly typed).

### Coverage Gaps
- None. All requested components in `src/core/` and tests in `tests/unit/` were analyzed and tested.

### Unverified Items
- None.

---

## 7. Adversarial Review & Critic Findings

### Overall Risk Assessment: LOW

### Findings & Challenges

#### [Minor] Challenge 1: Polar Day / Midnight Sun `NaN` Sanitation
- **Assumption challenged**: Solar events always produce valid Date timestamps.
- **Attack scenario**: Observer location above Arctic Circle (e.g. Tromsø, Norway $69.65^\circ\text{ N}$) during June Summer Solstice.
- **Blast radius**: `ptToday.fajr` and subsequent prayer times evaluate to `Invalid Date`. While `calculateProgress` and `formatTimeRemaining` handle `NaN` gracefully (returning 0 and `'in 0m'`), `timeRemainingSeconds` produces `NaN` (`Math.max(0, NaN)` is `NaN`).
- **Mitigation for M2**: In `src/store/state.js` or `adhanWrapper.js`, ensure `timeRemainingSeconds: isNaN(diff) ? 0 : diff`. Non-blocking for M1 because none of the specified app locations (NY, Makkah, Istanbul, London, Cairo) are polar.

#### [Informational] Challenge 2: Inverted Manual Offsets Tolerance
- **Assumption challenged**: Per-prayer adjustments could be set such that Fajr $>$ Sunrise or Maghrib $>$ Isha.
- **Stress test result**: Tested adjustments `{ maghrib: +60, isha: -60 }`. The engine gracefully bounds progress to 100% and maintains consistent sequential state without throwing unhandled exceptions.

#### [Informational] Challenge 3: Exact Prayer Millisecond Boundary Transitions
- **Assumption challenged**: Evaluating `currentTime` at exact boundary millisecond ($t = t_{\text{fajr}}$) could cause off-by-one boundary flickering.
- **Stress test result**: Tested $t = t_{\text{fajr}} - 1\text{ms}$ vs $t = t_{\text{fajr}}$. At $-1\text{ms}$, active prayer is previous night's Isha (100% progress). At $0\text{ms}$, active prayer transitions immediately to Fajr (0% progress), next prayer becomes Sunrise. No dead zone or NaN.
