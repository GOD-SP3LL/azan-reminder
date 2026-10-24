# Handoff Report: Home-Screen Widgets Specification Mining

**Agent**: Widgets Spec Miner (`teamwork_preview_spec_miner_survey_2`)  
**Parent Agent**: `f70f2cf4-c55e-4fb0-9f10-475a2e466828`  
**Date**: 2026-10-23  
**Handoff Type**: Hard (Task Complete)  

---

## 1. Observation

Direct observations from analysis of the authoritative source files:
- **`c:\Users\hashi\OneDrive\Documents\azan reminder\azan-widgets-dark.html`** (179 lines):
  - Line 41: Outer showcase container `display: grid; grid-template-columns: 380px 380px; grid-auto-rows: 180px; gap: 28px 40px; background: #0A0A0B; font-family: 'Figtree', sans-serif`.
  - Lines 42-48: Hidden global SVG definitions: `#vig` radial gradient vignette, `#grade` linear gradient (#1E6F8C to #FF8A3D), `#blur` feGaussianBlur (stdDeviation="3"), `#grain` feTurbulence noise filter, and `#mosq` vector group of the traditional mosque silhouette.
  - Lines 49-72: Fajr "Now" widget card (`380px × 180px`, background `#1C1C1E`, border `rgba(255,255,255,0.08)`, box-shadow `0 10px 30px rgba(0,0,0,0.45)`, padding `14px 18px`). Left column is 140×148 SVG with dawn mist, mountains, crescent, stars, and birds. Right column displays segmented toggle (`Now` active at line 63: `background: #3A3A3C; color: #FFFFFF`), badge `FAJR` (`color: #E8A0BF`), Arabic name `الفجر` (`38px`, font-family `'Amiri'`), next prayer row (`الشروق 5:43 AM in 1h 33m`), 4px progress bar at 35% fill (`#E8A0BF`), and footer `6 Safar 1448H · New York, NY` (`color: #8E8E93`).
  - Lines 73-96, 97-119, 120-145, 146-169: "Now" widget cards for Dhuhr (`#8FD0FF`), Asr (`#F2B15A`), Maghrib (`#FF7A59`), and Isha (`#8E9CFF`).
  - Lines 170-175: "All Prayers" widget card (`380px × 180px`, background `#1C1C1E`, padding `14px 20px`). Switcher has `All Prayers` active (`#3A3A3C`), 2-column grid (`grid-template-rows: repeat(3, auto); grid-auto-flow: column; grid-template-columns: 1fr 1fr; column-gap: 28px; font-variant-numeric: tabular-nums`). Past prayers are `#636366`, future prayers are `#98989D`. Active prayer Dhuhr has highlight pill `background: rgba(255,255,255,0.09); color: #FFFFFF; font-weight: 700; margin: 0 -8px; padding: 5px 8px; border-radius: 8px` and 6px round dot `background: #8FD0FF`. Non-active rows have 6px empty inline spacer. Footer has dual-ended flex layout: left `July 21, 2026 · 6 Safar 1448H`, right `New York, NY`.
  - Lines 13-35: 11 CSS animation keyframes (`.tw`, `.pulse`, `.drift`, `.drift2`, `.fly`, `.shim`, `.float`, `.flick`, `.shoot`, `.spin`, `.gr`) and `@media (prefers-reduced-motion: reduce)` disabling all animations.
- **`c:\Users\hashi\OneDrive\Documents\azan reminder\azan-widgets-light.html`** (179 lines):
  - Light mode counterpart: background `#E9E9EC`, card `#FFFFFF`, card border `1px solid rgba(0,0,0,0.08)`, card shadow `0 8px 24px rgba(0,0,0,0.10), 0 1px 3px rgba(0,0,0,0.06)`, text `#1C1C1E`.
  - Active button background: `#EBEBF0`, text `#1C1C1E`.
  - Light prayer accents: Fajr `#B83A72`, Dhuhr `#1569B0`, Asr `#9A5B00`, Maghrib `#C23B1F`, Isha `#4553C7`.
  - Active prayer row in "All Prayers": `background: rgba(0,0,0,0.06); color: #000000; font-weight: 700;` with indicator dot `#1569B0`.
  - Past prayers text: `#A1A1A6`; future prayers text: `#636366`; footer text: `#8A8A8E`.
- **`c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\ORIGINAL_REQUEST.md`** (Lines 45-49, 74):
  - R3 explicitly specifies a dedicated home-screen widget simulator previewing 4×2 widgets in real-time, switching between "Now" and "All Prayers", synchronized live with active location, calculation method, time adjustments, and theme.

---

## 2. Logic Chain

1. **Dimensional Consistency**: Observations of both `azan-widgets-dark.html` and `azan-widgets-light.html` reveal that both "Now" and "All Prayers" widgets share identical outer bounding box dimensions (`380px` width × `180px` height) and border radius (`20px squircle`). Therefore, switching between "Now" and "All Prayers" can occur seamlessly in-place in the UI without causing layout shifts.
2. **SVG Viewport and Letterboxing**: Observations of the SVG tags show `width="140" height="148"` with an internal `viewBox="0 0 164 164"` and top/bottom black rects at y=0 and y=155 (each 9px high). This proves that the SVG artwork operates on a 164×164 canvas with 146px visible vertical aperture, letterboxed for a cinematic ratio.
3. **Typography & Script Pairing**: In the "Now" widget, the active prayer uses an English badge (`font-size: 10px; font-weight: 700; letter-spacing: 0.16em`) and large Arabic typography (`font-family: 'Amiri', serif; font-size: 38px`), paired with next prayer details in Arabic (`16px`) and time/countdown in Figtree (`13px`). This layout is carefully budgeted to fit inside the `204px` wide right column.
4. **Column Alignment in Schedule**: In the "All Prayers" widget, the active prayer includes a 6px circular dot with 8px margin right. To maintain rigid tabular alignment across both columns, all non-active rows incorporate a 6px empty inline spacer (`<span style="display: inline-block; width: 6px; margin-right: 8px"></span>`). Furthermore, the active row pill uses negative horizontal margins (`margin: 0 -8px; padding: 5px 8px`) so the pill expands without shifting column boundaries.
5. **Reactive State Dependency**: The widget simulator requires live updates from the astronomical calculation engine and user settings. Because manual minute adjustments (-60 to +60 min) shift prayer times, the widget data layer must consume adjusted timestamps rather than raw astronomical outputs, updating countdowns and progress bars each second.

---

## 3. Caveats

- **Post-Sunrise / Duha State**: The prototypes demonstrate "Now" cards for the 5 formal prayers (Fajr, Dhuhr, Asr, Maghrib, Isha). During the period between Sunrise and Dhuhr (approx. 6:00 AM - 1:00 PM), the "Now" widget should display the transition towards Dhuhr (e.g., Next: Dhuhr with countdown). The UI engineer can either retain the morning sunrise scene or use the Dhuhr scene with low progress fill.
- **Scene Images Toggle**: The main app Settings screen has a "Scene images" toggle. The widget prototype does not display a "no-image" variant; we recommend a clean accent gradient card or minimal mosque icon placeholder if scene images are disabled.
- **No caveats** regarding widget dimensions, color tokens, typography, CSS animations, or layout geometry — these are specified to the pixel and exact hex value in the source HTML files.

---

## 4. Conclusion

The home-screen widget specification is fully mined and comprehensively documented in `c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_spec_miner_survey_2\report.md`. Both "Now" and "All Prayers" widgets, their 4×2 squircle dimensions (380×180px), complete color matrices for Dark and Light modes, 5 animated SVG scene implementations with 11 CSS keyframes, reduced-motion fallbacks, simulator synchronization requirements, and rigorous TypeScript data contracts are completely specified and ready for implementation.

---

## 5. Verification Method

To independently verify the mined specification against the authoritative sources:
1. **Visual Inspection**:
   - Open `azan-widgets-dark.html` and `azan-widgets-light.html` directly in any web browser.
   - Inspect the 6 cards in each file using DevTools: verify `380px × 180px` dimensions, `140px × 148px` SVG sizes, squircle corners, and color tokens.
2. **CSS & Keyframe Verification**:
   - Check the 11 keyframe definitions (`tw`, `pulse`, `drift`, `drift2`, `fly`, `shim`, `float`, `flick`, `shoot`, `spin`, `gr`) in `azan-widgets-dark.html` lines 13-35.
   - Verify `@media (prefers-reduced-motion: reduce)` in line 34.
3. **Data Contract Cross-Check**:
   - Inspect `report.md` Section 5 to confirm that the `WidgetState`, `PrayerEntry`, and `WidgetCountdownInfo` contracts contain all necessary fields to render all UI elements observed in the HTML files.
