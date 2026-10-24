# Execution Plan — Azan Web Application

## Phase 0: Survey & Scope Mapping (Parallel Explorers)
- Explorer 1 (Design & UI Spec Miner): Inspect `azan-app-v1-dark.html` and `azan-app-v1-light.html` to extract exact screen layouts, components, CSS variables, tokens, fonts, and SVGs.
- Explorer 2 (Widget Spec Miner): Inspect `azan-widgets-dark.html` and `azan-widgets-light.html` to extract widget structures, layouts, SVG scenes, and real-time synchronization requirements.
- Explorer 3 (Astronomical & Engine Specialist): Investigate the `adhan` library integration, calculation authority parameters, Meeus algorithms, Asr shadow rules, High Latitude methods, time adjustments, Qibla calculation, and reference ephemeris data.

## Phase 1: Master Specification (PROJECT.md & TEST_INFRA.md)
- Synthesize all findings into `PROJECT.md` with:
  - Architecture & Module decomposition
  - Feature Inventory (every single requirement mapped)
  - Interface contracts (Calculation Engine <-> State/Storage <-> UI Controller <-> Widget Simulator)
  - Code Layout
- Formulate E2E Testing Strategy across Tiers 1 to 4.

## Phase 2: Dual Track Execution
- Track A (E2E Testing): Test harness, test runners, Tier 1-4 tests (Reference ephemeris comparisons for NY, Makkah, London, Cairo; UI state transitions; widget sync; offsets).
- Track B (Implementation Milestones):
  - M1: Astronomical Prayer Calculation Engine & Ephemeris Verification (with offsets & Qibla)
  - M2: State Management & LocalStorage Persistence (Locations, Offsets, Settings, Audio)
  - M3: Interactive Multi-Screen Web Application (Times, Calculation, Location, Settings + Navigation)
  - M4: Real-time Home-Screen Widget Simulator & Audio Preview
  - M5: Local Dev Server & Packaging (Zero-friction local dev server, instant browser preview)
  - M6: Final Milestone (100% E2E test pass + Tier 5 Adversarial Coverage Hardening)

## Phase 3: Victory Audit & Handover
- Request Victory Audit from Sentinel.
