# App UI Specification & Architectural Extraction Report

**Project**: Azan Interactive Web Application  
**Author**: App UI Specification Miner (Survey Explorer 1)  
**Date**: October 23, 2026  
**Authoritative Sources Analyzed**:
- `azan-app-v1-dark.html` (Authoritative Dark Theme App Design)
- `azan-app-v1-light.html` (Authoritative Light Theme App Design)
- `azan-widgets-dark.html` & `azan-widgets-light.html` (Authoritative Prayer Scenes & Widget Simulator)
- `ORIGINAL_REQUEST.md` (System Requirements R1–R5, Acceptance Criteria)

---

## 1. Features Discovered

| # | Category | Feature | Description | Inputs | Outputs | Error Behavior | Discovered Via |
|---|----------|---------|-------------|--------|---------|----------------|----------------|
| 1 | Navigation | Bottom Navigation Bar | 4-tab persistent bottom bar (`Times`, `Qibla`, `Calendar`, `Settings`) with 84px height, active blue accent, and inactive grey. | Tab click / tap | Screen view transition; active tab highlight update | Invalid tab falls back to `Times` screen | `azan-app-v1-dark.html:73` |
| 2 | Navigation | Top Navigation Header | Screen header with back button (36x36 circle), centered title, and symmetric spacer. | Back button click | Transitions back to originating screen | Falls back to `Times` if history stack is empty | `azan-app-v1-dark.html:74-75` |
| 3 | Times Screen | Location & Hijri Date Bar | Displays active city (`New York, NY`), pin icon, dropdown chevron, Gregorian and Hijri date (`Tue, July 21, 2026 · 6 Safar 1448H`), and calculation badge (`ISNA`). | Tap location or badge | Navigates to Location or Calculation Method screen | Uses IP/default coordinates if geolocation fails | `azan-app-v1-dark.html:50-52` |
| 4 | Times Screen | Hero Active Prayer Card | High-impact 190px squircle card featuring animated SVG scene, active prayer name in Arabic calligraphy & English, next prayer countdown, and progress bar. | Real-time system clock & computed prayer times | Visual scene, countdown timer ("in 5h 6m"), elapsed time ("Since 1:03 PM"), progress bar % | Graceful clamp of progress to [0%, 100%] | `azan-app-v1-dark.html:52-73` |
| 5 | Times Screen | Prayer Schedule Table | 6-row schedule (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) with past prayer dimming, active row background highlight & indicator dot, and bell toggle. | Real-time clock & user notification preferences | Rendered rows with tabular numbers, English/Arabic names, active row pill | Fallback to unadjusted astronomical times | `azan-app-v1-dark.html:73` |
| 6 | Times Screen | Qibla Bearing Card | Compact card showing Kaaba direction relative to True North (`58° NE` for NY) with compass icon and chevron. | User coordinates & Kaaba coordinates (21.4225° N, 39.8262° E) | Great-circle bearing in degrees + cardinal direction | Defaults to Makkah bearing if location is unavailable | `azan-app-v1-dark.html:73` |
| 7 | Calculation Screen | Live Time Preview Strip | Horizontal strip showing calculated times for all 5 prayers across selected authority. | Calculation method selection, Asr rule, latitude | Immediate real-time recalculation of Fajr, Dhuhr, Asr, Maghrib, Isha | Retains previous valid calculation on calculation exception | `azan-app-v1-dark.html:74` |
| 8 | Calculation Screen | Authority Radio Selector | List of authorities with checkmark radio pills, display angles, and custom/more picker. | Radio item click | Updates active authority, recalculates all times, persists to storage | Invalid authority ID resets to default (ISNA) | `azan-app-v1-dark.html:74` |
| 9 | Calculation Screen | Asr Segmented Toggle | 2-way segmented control switching between Standard (1x shadow) and Hanafi (2x shadow). | Segment click | Immediate update of Asr time across all screens and widgets | Invalid value defaults to `standard` | `azan-app-v1-dark.html:74` |
| 10 | Calculation Screen | High Latitude Rule Picker | Selector for high-latitude twilights (`Angle-based`, `Middle of the night`, `One-seventh`). | Rule selection | Adjusts midnight/twilight compression at lat > 48° | Defaults to `angle-based` | `azan-app-v1-dark.html:74` |
| 11 | Location Screen | Interactive Map Preview | Stylized SVG vector map with coastlines, roads, parks, and pulsing circular location beacon. | Selected latitude and longitude | Map view with animated beacon at center | Renders fallback grid if SVG fails | `azan-app-v1-dark.html:75` |
| 12 | Location Screen | Geolocation Toggle | "Use current location" iOS-style switch with auto-update description. | Switch toggle event | Requests browser `navigator.geolocation.getCurrentPosition` | Prompts for permission; reverts to manual on denial | `azan-app-v1-dark.html:75` |
| 13 | Location Screen | Suggested Method Banner | Contextual banner showing authority recommended for coordinates (e.g. ISNA for North America). | Current coordinates & geocoded region | Recommended authority name & coordinate summary | Hides banner if region has no dominant authority | `azan-app-v1-dark.html:75` |
| 14 | Location Screen | Search Input & Saved Cities | Search field for city/coordinates and list of saved cities (Makkah, Istanbul, London). | Search text query or saved city row tap | Filters city database; updates active location | Shows "No locations found" on empty search | `azan-app-v1-dark.html:75` |
| 15 | Settings Screen | Time Adjustments Modal | Modal dialog offering minute offset steppers/sliders (-60 min to +60 min) for all 6 prayers + global. | Per-prayer minute slider/stepper adjustments | Immediate offset applied to prayer times, stored in `localStorage` | Clamped strictly between -60 and +60 minutes | `azan-app-v1-dark.html:76`, `ORIGINAL_REQUEST.md:9` |
| 16 | Settings Screen | Language Segmented Control | 3-way toggle (`Arabic`, `English`, `Both`) controlling prayer name typography in schedule and cards. | Segment tap | Changes prayer name display across all screens | Defaults to `both` | `azan-app-v1-dark.html:76` |
| 17 | Settings Screen | Appearance Control | 3-way toggle (`Auto`, `Light`, `Dark`) switching visual color tokens and assets. | Segment tap | Dynamically sets HTML/CSS root theme attribute | Defaults to `auto` (system preference) | `azan-app-v1-dark.html:76` |
| 18 | Settings Screen | Scene Images Toggle | Switch to enable/disable animated SVG illustration scenes on hero cards and widgets. | Switch toggle | Toggles scene rendering (collapses or shows subtle gradient) | Defaults to `true` | `azan-app-v1-dark.html:76` |
| 19 | Settings Screen | Notifications & Reminders | Switch for prayer notifications with "Remind me before" offset selector (e.g. 10 min). | Switch toggle and minute selector | Configures browser notification triggers before prayer time | Suppresses if browser notifications are blocked | `azan-app-v1-dark.html:76` |
| 20 | Settings Screen | Adhan Audio Preview Selector | Selector for adhan vocalists (Makkah, Madinah, Al-Aqsa, Egypt) with inline play/pause audio preview. | Adhan track tap / play button tap | Plays adhan audio preview through Web Audio / HTMLAudio | Handles audio play promise rejection (user gesture) | `azan-app-v1-dark.html:76`, `ORIGINAL_REQUEST.md:42` |
| 21 | Visual System | 5 Animated SVG Scenes | Fully vector animated scenes for Fajr, Dhuhr, Asr, Maghrib, Isha with film grain and vignette. | Active prayer state | Live SVG animation reflecting current prayer period | Halts animations under `prefers-reduced-motion` | `azan-widgets-dark.html:50-169` |

---

## 2. Edge Cases

| # | Feature | Input | Observed Behavior |
|---|---------|-------|-------------------|
| 1 | Time Adjustments | Setting Fajr adjustment to `+60m` when Sunrise is 50 min later | Fajr calculated time would exceed Sunrise. Calculation engine must warn or clamp, ensuring Fajr < Sunrise. |
| 2 | Time Adjustments | Negative offsets crossing midnight (e.g. Isha at 11:45 PM with +30m) | Offset correctly advances date to next day (00:15 AM) without breaking countdown or display. |
| 3 | Countdown Timer | Active prayer transitions exactly at 00s (e.g. 1:03:00 PM) | Seamless transition to next prayer card, swaps SVG scene, resets progress bar to 0%, changes table dot. |
| 4 | Asr Calculation | Latitude at extreme solar declination with Hanafi method | 2x shadow calculation results in sunset before Asr in polar regions; high latitude rule kicks in. |
| 5 | Geolocation | Geolocation permission denied or timed out | System retains last active location or falls back to New York (`40.7128° N, 74.0060° W`) with warning toast. |
| 6 | Theme Toggle | System dark mode set, but user overrides with "Light" in Settings | User explicit preference in `localStorage` overrides OS media query until reset to "Auto". |
| 7 | Reduced Motion | User has `prefers-reduced-motion: reduce` enabled in OS | All 11 CSS animation classes (`.tw`, `.pulse`, `.drift`, `.drift2`, `.fly`, `.shim`, `.float`, `.flick`, `.shoot`, `.spin`, `.gr`) are paused (`animation: none`). SVG renders statically. |
| 8 | Search Input | Coordinates entered in search box (e.g. `21.4225, 39.8262`) | Regex detects coordinate pattern, bypasses city database search, sets custom coordinates, calculates Qibla. |
| 9 | Audio Preview | Fast repeated tapping on different adhan sounds | Previous audio instance stops immediately, new audio buffers and plays cleanly without sound overlapping. |

---

## 3. Comprehensive Screen Inventory

The application architecture consists of a responsive single-page web shell supporting four primary screens, one modal dialog, and a persistent bottom navigation bar.

### Screen 1: Times Screen (`times`)
- **Viewport Dimension**: Standard 390px × 844px mobile viewport container with 44px border radius.
- **Status Bar (Top)**:
  - Time display: `9:41` (15px Figtree, weight 600, padding: 8px 28px 0).
  - Status Icons SVG (64px × 12px): 4 cellular signal bars, battery outline with filled capacity level and terminal cap.
- **Location & Date Header**:
  - Location pill: Map Pin icon (16px, System Accent stroke), text `New York, NY` (17px, weight 600), Chevron Down icon (16px). Tap navigates to Location Screen.
  - Gregorian & Hijri Date: `Tue, July 21, 2026 · 6 Safar 1448H` (12px, secondary text color `#8E8E93` / `#8A8A8E`).
  - Calculation Method Badge: Pill button with 8px radius, height 30px, padding 0 10px, background `#3A3A3C` (dark) / `#EBEBF0` (light). Contains sliders icon (14px) and text `ISNA`. Tap navigates to Calculation Method Screen.
- **Hero Active Prayer Card**:
  - Container: 190px height, 14px padding, 20px border-radius squircle, flex row with 14px gap.
  - Left Column (Scene Preview):
    - 150px × 162px SVG artwork (viewBox `0 0 164 164`), 12px squircle radius.
    - Displays one of 5 animated SVG scenes corresponding to the active prayer.
  - Right Column (Prayer Info & Countdown):
    - Bell notification button: 30px × 30px, 8px radius, centered 16px bell icon.
    - Prayer Name Tag: 10px Figtree, weight 700, letter spacing `0.16em`, right-aligned, prayer accent color (e.g. `DHUHR`).
    - Arabic Calligraphy Title: 40px Amiri font, weight 700, line-height 1.15, right-aligned (e.g. `الظهر`).
    - Next Prayer Preview Row:
      - Next prayer Arabic name: 16px Amiri (`العصر`).
      - Next prayer time: 13px Figtree (`6:09 PM`, secondary color).
      - Countdown tag: 13px Figtree, weight 600 (`in 5h 6m`).
    - Real-time Progress Bar:
      - 4px height, 2px radius. Track: `rgba(255,255,255,0.14)` (dark) / `rgba(0,0,0,0.10)` (light).
      - Active Fill: 4px height, width percentage dynamically matching elapsed time in prayer window, filled with prayer accent color.
    - Elapsed Time Footer: 11px secondary text (`Since 1:03 PM`).
- **Prayer Schedule Table Card**:
  - Container: 20px squircle radius, 4px padding, 1px border.
  - 6 Prayer Rows: `Fajr`, `Sunrise`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`.
  - Row Height: 52px, padding 0 12px, separated by 1px dividers (`rgba(255,255,255,0.08)` / `rgba(0,0,0,0.08)`).
  - Row Content Elements:
    - Indicator: 6px circular dot (active row: prayer accent color `#8FD0FF` / `#1569B0`; inactive row: 6px transparent spacer).
    - English Title: 15px Figtree (weight 600 for inactive, weight 700 for active).
    - Arabic Subtitle: 14px Amiri font (secondary color for active `#D1D1D6` / `#3A3A3C`).
    - Formatted Time: 16px Figtree, tabular numbers (`font-variant-numeric: tabular-nums`).
    - Notification Icon: 16px bell icon (active row: accent stroke; past/upcoming row: secondary stroke; Sunrise: 16px empty spacer).
  - Row Visual States:
    - Past prayer (elapsed): Dimmed text `#636366` (dark) / `#A1A1A6` (light).
    - Active prayer (current window): Elevated pill background (`rgba(255,255,255,0.09)` / `rgba(0,0,0,0.06)`), 12px radius, primary white/black text, active colored dot and bell icon.
    - Upcoming prayer: Normal text `#98989D` (dark) / `#636366` (light).
- **Qibla Bearing Card**:
  - Container: 52px height, padding 0 16px, 20px squircle radius.
  - Left: Compass icon (20px, system blue), label `Qibla direction` (15px Figtree, weight 500).
  - Right: Bearing angle & cardinal direction `58° NE` (14px, secondary color), Chevron Right icon (16px).
- **Persistent Bottom Navigation Bar**:
  - 84px height, 1px top border, padding 10px 8px 0.
  - 4 Navigation items: `Times`, `Qibla`, `Calendar`, `Settings`.
  - Icon (22px) + label (10px Figtree, weight 600).
  - Home indicator bar: 134px × 5px rounded bar, bottom 8px, opacity 0.8.

---

### Screen 2: Calculation Method Screen (`calculation`)
- **Top Navigation Bar**:
  - Circular back button: 36px × 36px, 18px radius, border, Chevron Left icon (18px).
  - Title: `Calculation Method` (17px Figtree, weight 600).
  - Right balance spacer: 36px width.
- **Live Time Preview Strip**:
  - Card container: 20px squircle radius, padding 12px 16px.
  - Header: `Preview · New York, NY` (11px secondary text).
  - 5 prayer time columns (`Fajr`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`):
    - Prayer Name: 10px Figtree, weight 600, secondary color.
    - Calculated Time: 13px Figtree, weight 700, tabular numbers.
    - Reactivity: Updates instantly whenever any method, Asr juristic rule, or offset is changed!
- **Section: METHOD**:
  - Section Header: 11px uppercase Figtree, weight 700, tracking `0.08em`.
  - Authority Radio Card (20px squircle radius, 1px border):
    - Rows (min-height 52px, padding 6px 16px, 1px divider):
      1. `Muslim World League`: `Fajr 18° · Isha 17°`
      2. `Islamic Society of North America`: `Fajr 15° · Isha 15°` (selected state in prototype)
      3. `Egyptian General Authority`: `Fajr 19.5° · Isha 17.5°`
      4. `Umm al-Qura, Makkah`: `Fajr 18.5° · Isha 90 min after Maghrib`
      5. `Univ. of Islamic Sciences, Karachi`: `Fajr 18° · Isha 18°`
      6. `Moonsighting Committee`: `Seasonal adjustment`
      7. `More methods >`: 44px row, text in accent blue with Chevron Right icon.
    - Radio Selector Component:
      - Unselected: 22px circle with 1.5px border `#8E8E93` (dark) / `#8A8A8E` (light).
      - Selected: 22px filled circle in accent blue (`#8FD0FF` / `#1569B0`), containing a 14px checkmark icon (`stroke: #0A0A0B` / `#FFFFFF`).
- **Section: ASR CALCULATION**:
  - Card Container: 20px squircle radius, padding 12px 16px.
  - Segmented Control:
    - Container track: 9px radius, 2px padding, background `#2C2C2E` (dark) / `#E5E5EA` (light).
    - Segment buttons (height 30px, 7px radius, 12px Figtree, weight 600):
      - `Standard`: Selected in prototype (`background: #636366; color: #FFFFFF` dark / `#FFFFFF; color: #1C1C1E` light).
      - `Hanafi`: Unselected (`background: transparent; color: #98989D` dark / `#6E6E73` light).
  - Juristic Description: 11px secondary text:
    - Standard: `Shadow length equals 1× the object (Shafi'i, Maliki, Hanbali).`
    - Hanafi: `Shadow length equals 2× the object (Hanafi).`
- **Section: HIGH LATITUDE RULE**:
  - Card row: 46px min-height, padding 6px 16px.
  - Left: `High latitude rule` (15px Figtree, weight 500).
  - Right: `Angle-based` (14px secondary) + Chevron Right (16px).

---

### Screen 3: Location Screen (`location`)
- **Top Navigation Bar**:
  - Circular back button (36px × 36px) + Centered Title `Location` (17px, weight 600).
- **Stylized Vector Map Preview**:
  - 358px × 150px SVG (viewBox `0 0 358 150`), 20px squircle border-radius.
  - Map background: `#2A2A2D` (dark) / `#EDEDF0` (light).
  - Water/River polygon: `#15222E` (dark) / `#CFE3F2` (light).
  - Park polygon: `#23332B` (dark) / `#D6E8D5` (light).
  - Road network: Vector path lines in 5px, 3px, and 2px stroke.
  - Location Beacon at `(180, 66)`:
    - Outer pulsing ring: 22px radius, fill accent blue, 25% opacity, CSS `.pulse` animation.
    - Center location pin dot: 8px radius, fill accent blue, 3px solid white stroke.
- **"Use Current Location" Toggle Card**:
  - Row (min-height 46px, padding 6px 16px):
    - Primary title: `Use current location` (15px, weight 500).
    - Subtitle: `Updates automatically as you travel` (11px secondary).
    - Switch toggle: 44px × 26px track, 13px radius. Active track fill `#8FD0FF` (dark) / `#1569B0` (light). 22px white knob at `left: 20px`.
- **Auto-suggested Method Banner**:
  - Container: 20px squircle radius, padding 12px 16px, 10px flex gap.
  - Checkmark badge: 28px circle, accent blue fill, 14px checkmark icon.
  - Content:
    - Title: `Suggested method applied` (13px Figtree, weight 600).
    - Subtitle: `ISNA is the common method for North America. 40.71° N, 74.01° W · EDT (UTC−4)` (11px secondary).
- **Search Input Field**:
  - 40px height, 12px radius, padding 0 12px, 8px gap.
  - Background: `#2C2C2E` (dark) / `#E5E5EA` (light).
  - Search icon: 18px stroke icon (magnifying glass).
  - Placeholder: `Search city or enter coordinates` (14px Figtree).
- **Section: SAVED LOCATIONS**:
  - Saved Cities Card (20px squircle radius, 1px border):
    1. `Makkah, Saudi Arabia` — Subtitle: `Umm al-Qura`
    2. `Istanbul, Türkiye` — Subtitle: `Diyanet`
    3. `London, United Kingdom` — Subtitle: `Muslim World League`
    - Each row features city name (15px weight 500), default authority (11px secondary), and Chevron Right icon (16px).

---

### Screen 4: Settings Screen (`settings`)
- **Top Header**:
  - Large screen title: `Settings` (30px Figtree, weight 700, padding 4px 6px 0).
- **Group 1: PRAYER TIMES**:
  - Card with 4 navigational items (46px min-height, padding 6px 16px, 1px divider):
    1. `Calculation method`: Value `ISNA` + Chevron Right.
    2. `Asr calculation`: Value `Standard` + Chevron Right.
    3. `Adjustments`: Value `0 min` (or active offset sum) + Chevron Right. (Triggers Time Adjustments Modal).
    4. `Location`: Value `New York` + Chevron Right.
- **Group 2: DISPLAY**:
  - Card with 3 configuration controls:
    1. `Prayer names`:
       - Segmented toggle with 3 options: `Arabic`, `English`, `Both`. Selected: `Both`.
    2. `Appearance`:
       - Segmented toggle with 3 options: `Auto`, `Light`, `Dark`. Selected: `Auto`.
    3. `Scene images`:
       - Row with title `Scene images` and iOS-style switch toggle (active).
- **Group 3: NOTIFICATIONS**:
  - Card with 3 notification controls:
    1. `Prayer reminders`:
       - Switch toggle (active).
    2. `Remind me before`:
       - Value `10 min` + Chevron Right.
    3. `Adhan sound`:
       - Value `Makkah` + Chevron Right (opens Adhan selector modal with audio preview).
- **Bottom Navigation Bar**:
  - Same 4-tab bar, with `Settings` tab highlighted in blue accent.

---

## 4. Visual Design System

### A. Color Tokens Matrix

| Semantic Token | Dark Mode (`#0A0A0B`) | Light Mode (`#F2F2F7`) | Context / UI Role |
|---|---|---|---|
| `bg-canvas-outer` | `#0A0A0B` | `#E9E9EC` | Outer page backdrop behind phone frame |
| `bg-canvas-app` | `#0A0A0B` | `#F2F2F7` | Inside app screen background |
| `bg-card` | `#1C1C1E` | `#FFFFFF` | Primary cards, schedule table, modal dialog |
| `bg-card-elevated`| `#2C2C2E` | `#E5E5EA` | Search input, segmented toggle track |
| `bg-badge` | `#3A3A3C` | `#EBEBF0` | Top ISNA badge, bell button, active widget tab |
| `border-card` | `rgba(255, 255, 255, 0.08)` | `rgba(0, 0, 0, 0.08)` | Standard 1px border on all cards and dividers |
| `border-subtle` | `rgba(255, 255, 255, 0.04)` | `rgba(0, 0, 0, 0.04)` | Inner secondary borders |
| `text-primary` | `#FFFFFF` | `#1C1C1E` | Primary titles, active values, button labels |
| `text-secondary` | `#98989D` / `#8E8E93` | `#6E6E73` / `#8A8A8E` | Subtitles, inactive tabs, captions, dates |
| `text-dimmed` | `#636366` | `#A1A1A6` | Past prayer rows in schedule table |
| `text-arabic-hero`| `#FFFFFF` | `#1C1C1E` | Active prayer Arabic calligraphy |
| `text-arabic-sub` | `#D1D1D6` | `#3A3A3C` | Next prayer Arabic text, table Arabic text |
| `row-active-bg` | `rgba(255, 255, 255, 0.09)` | `rgba(0, 0, 0, 0.06)` | Pill highlight behind current active prayer |
| `progress-track` | `rgba(255, 255, 255, 0.14)` | `rgba(0, 0, 0, 0.10)` | Countdown progress bar track |
| `accent-primary` | `#8FD0FF` | `#1569B0` | System blue accent, active tab, toggle track |
| `accent-fajr` | `#E8A0BF` | `#B83A72` | Dawn rose / magenta |
| `accent-dhuhr` | `#8FD0FF` | `#1569B0` | Midday sky azure |
| `accent-asr` | `#F2B15A` | `#9A5B00` | Afternoon golden amber |
| `accent-maghrib` | `#FF7A59` | `#C23B1F` | Sunset flame crimson |
| `accent-isha` | `#8E9CFF` | `#4553C7` | Night cosmos indigo |
| `home-indicator` | `#FFFFFF` (opacity 0.8) | `#1C1C1E` (opacity 0.8) | iOS home indicator pill |

### B. Typography Specifications

The design relies on two Google Fonts loaded via CDN:
1. **`Figtree`** (`sans-serif`): Weights `400`, `500`, `600`, `700`. Used for all UI text, numerals, countdowns, and tables.
2. **`Amiri`** (`serif`): Weights `400`, `700`. Used for all Arabic calligraphy and prayer names.

| Hierarchy Role | Font Family | Size | Weight | Line Height | Letter Spacing | Text Align / Transform |
|---|---|---|---|---|---|---|
| Screen Large Title | `Figtree` | `30px` | `700` | `1.2` | Normal | Left (`Settings`) |
| Top Nav Screen Title | `Figtree` | `17px` | `600` | Normal | Normal | Center |
| Location Name | `Figtree` | `17px` | `600` | Normal | Normal | Left |
| Arabic Hero Calligraphy | `Amiri` | `40px` (app) / `38px` (widget) | `700` | `1.15` | Normal | Right (`lang="ar"`) |
| Hero Category Pill | `Figtree` | `10px` | `700` | Normal | `0.16em` | Right / Uppercase |
| Table English Name | `Figtree` | `15px` | `600` / `700` | Normal | Normal | Left |
| Table Arabic Name | `Amiri` | `14px` | `400` / `700` | `1.1` | Normal | Left (`lang="ar"`) |
| Table Time Numeral | `Figtree` | `16px` | `600` / `700` | Normal | Normal | `font-variant-numeric: tabular-nums` |
| Status Bar Time | `Figtree` | `15px` | `600` | Normal | Normal | Left (`9:41`) |
| Settings Row Title | `Figtree` | `15px` | `500` | Normal | Normal | Left |
| Settings Row Value | `Figtree` | `14px` | `400` | Normal | Normal | Right |
| Section Header | `Figtree` | `11px` | `700` | Normal | `0.08em` | Left / Uppercase |
| Date / Caption | `Figtree` | `12px` / `11px` | `400` | Normal | Normal | Left |
| Tab Bar Label | `Figtree` | `10px` | `600` | Normal | Normal | Center |
| Segmented Button | `Figtree` | `12px` | `600` | Normal | Normal | Center |

### C. Corner Radii & Geometry
- **Outer Device Frame**: `border-radius: 44px`
- **Primary Group Cards & Hero Card**: `border-radius: 20px; corner-shape: squircle`
- **Scene SVG Artwork**: `border-radius: 12px; corner-shape: squircle`
- **Table Active Row Pill**: `border-radius: 12px`
- **Search Field**: `border-radius: 12px`
- **Segmented Control Outer Track**: `border-radius: 9px`
- **Segmented Control Inner Button**: `border-radius: 7px`
- **Top Badge / Bell Button / Widget Tab**: `border-radius: 8px`
- **Top Circular Nav Back Button**: `border-radius: 18px` (36px × 36px)
- **Toggle Switch Track**: `border-radius: 13px` (44px × 26px)
- **Toggle Switch Knob**: `border-radius: 50%` (22px × 22px)
- **Radio Selection Indicator**: `border-radius: 11px` (22px × 22px)
- **Table Active Indicator Dot**: `border-radius: 50%` (6px × 6px)
- **Countdown Progress Bar**: `border-radius: 2px` (4px height)
- **Home Indicator**: `border-radius: 3px` (134px × 5px)

### D. Box Shadows
- **Dark Mode Elevation**: `box-shadow: 0 10px 30px rgba(0,0,0,0.45)` (cards and phone chassis)
- **Light Mode Elevation**: `box-shadow: 0 8px 24px rgba(0,0,0,0.10), 0 1px 3px rgba(0,0,0,0.06)` (cards and phone chassis)
- **Toggle Switch Knob Shadow**: `box-shadow: 0 1px 3px rgba(0,0,0,0.3)`

---

## 5. Interactive Features Specification

### A. Time Adjustments Modal Dialog (R1 & R2)
- **Trigger**: Settings screen -> `Adjustments: 0 min >` row.
- **Visual Design**:
  - Backdrop: `position: fixed; inset: 0; background: rgba(0,0,0,0.6); backdrop-filter: blur(8px); z-index: 100`.
  - Sheet Container: Floating bottom sheet or centered dialog card (width: 358px, 20px squircle radius, `#1C1C1E` dark / `#FFFFFF` light).
  - Header:
    - Title: `Time Adjustments` (17px Figtree, weight 700).
    - Subtitle: `Fine-tune prayer times for your local mosque timetable` (12px secondary text).
    - Top right action button: `Done` (15px Figtree, weight 600, accent blue).
- **Controls & Adjusters**:
  - Global Offset Row: Slider & Stepper from `-60 min` to `+60 min`.
  - 6 Individual Prayer Rows:
    1. `Fajr`: Range `-60` to `+60 min` (Default: `0 min`).
    2. `Sunrise`: Range `-60` to `+60 min` (Default: `0 min`).
    3. `Dhuhr`: Range `-60` to `+60 min` (Default: `0 min`).
    4. `Asr`: Range `-60` to `+60 min` (Default: `0 min`).
    5. `Maghrib`: Range `-60` to `+60 min` (Default: `0 min`).
    6. `Isha`: Range `-60` to `+60 min` (Default: `0 min`).
  - Row UI Elements:
    - Prayer Name & Icon.
    - Decrement button (`-` 28px circular button), increment button (`+` 28px circular button).
    - Direct number input or slider.
    - Offset badge: e.g. `+2 min` or `-3 min` (or `0 min`).
  - Reset Button: `Reset all to 0 min` button at bottom.
- **Reactivity & Immediate Feedback**:
  - Adjusting any offset immediately updates the underlying prayer times across all screens, the Calculation preview strip, and widget simulators.
  - Persisted in `localStorage` under `timeAdjustments`.

### B. Segmented Toggles
1. **Asr Calculation**:
   - `Standard` (1x shadow, Shafi'i/Maliki/Hanbali) vs `Hanafi` (2x shadow).
   - Instant calculation recalculation upon selection.
2. **Prayer Names Language**:
   - `Arabic` (shows only Arabic calligraphy / name).
   - `English` (shows only English transliterated name).
   - `Both` (shows English + Arabic, as in default prototype).
3. **Appearance**:
   - `Auto` (queries `window.matchMedia('(prefers-color-scheme: dark)')`).
   - `Light` (forces light theme tokens).
   - `Dark` (forces dark theme tokens).

### C. Radio Authority Selectors
- Calculation Authority selection:
  - Radio button with 22px circle.
  - Selected state fills with accent blue and renders 14px checkmark icon (`stroke: #0A0A0B` / `#FFFFFF`).
  - Immediate update of prayer schedule and live preview strip.

### D. Audio Preview Controls (R2 & R4)
- Triggered by `Adhan sound` in Settings.
- Audio Selection Sheet/Dropdown:
  - Options: `Makkah (Ali Ahmed Mullah)`, `Madinah (Abdul Majeed Surayhi)`, `Al-Aqsa (Jerusalem)`, `Egypt (Sheikh Muhammad Rifat)`, `Soft Tone (Chime)`.
  - Preview Play/Pause Button: 32px circular button with SVG Play icon (`polygon points="5,3 19,12 5,21"`) or Pause icon (`rect x="6" y="4" width="4" height="16"`, `rect x="14" y="4" width="4" height="16"`).
  - Audio Engine: HTML5 `Audio` element with synthesized Web Audio API fallback for zero external dependency reliability.

---

## 6. Animated SVG Scenes Specification

All 5 prayer scenes share a common structural framing, atmospheric texture pipeline, and SVG definitions:

### A. Shared SVG Definitions (`<defs>`)
1. **Vignette Gradient (`#vig`)**:
   ```xml
   <radialGradient id="vig" cx="0.5" cy="0.5" r="0.75">
     <stop offset="0.55" stop-color="#000000" stop-opacity="0"/>
     <stop offset="1" stop-color="#000000" stop-opacity="0.7"/>
   </radialGradient>
   ```
2. **Color Grade Gradient (`#grade`)**:
   ```xml
   <linearGradient id="grade" x1="0" y1="0" x2="0" y2="1">
     <stop offset="0" stop-color="#1E6F8C"/>
     <stop offset="1" stop-color="#FF8A3D"/>
   </linearGradient>
   ```
3. **Atmospheric Blur Filter (`#blur`)**:
   ```xml
   <filter id="blur" x="-30%" y="-100%" width="160%" height="300%">
     <feGaussianBlur stdDeviation="3"/>
   </filter>
   ```
4. **Analog Film Grain Filter (`#grain`)**:
   ```xml
   <filter id="grain" x="0" y="0" width="100%" height="100%">
     <feTurbulence type="fractalNoise" baseFrequency="0.95" numOctaves="2" seed="11"/>
     <feColorMatrix type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 0.9 -0.35"/>
   </filter>
   ```
5. **Mosque Master Graphic Symbol (`#mosq`)**:
   Vector architectural silhouette: 86px width main hall with 22px central dome, 2 minarets (left 40px height with crescent spire, right 34px height with crescent spire), balconies, and twin arched portals.
6. **Cinematic Letterbox**:
   Every scene features twin 9px black bars at top and bottom (`<rect width="164" height="9" fill="#000000"/><rect y="155" width="164" height="9" fill="#000000"/>`), lending a cinematic aspect ratio to the artwork.

### B. Detailed Scene Specifications

#### 1. Fajr (Pre-Dawn Dawn Mist & Mountains)
- **Aria Label**: `"Pre-dawn sky with mist over mountains and a minaret"`
- **Sky Gradient (`#g1`)**: `#0A1330` (midnight navy) -> `#3B3F82` (twilight indigo) -> `#D98AA0` (dawn rose) -> `#F6C48E` (amber) -> `#FBE3B8` (gold).
- **Glow Gradient (`#r1`)**: Radial glow at horizon `cx=".5" cy=".72" r=".5"` (`#FFE0B0` 90% -> `#FFB080` 0%).
- **Key Graphical Elements**:
  - 7 Twinkling stars (`.tw`) with staggered delays (`-0.0s`, `-0.7s`, `-1.4s`, `-2.1s`, `-2.8s`, `-3.5s`, `-4.2s`).
  - Pre-dawn crescent moon (`#F7ECD2`, opacity 0.7).
  - Horizon pulse glow (`.pulse`).
  - Back mountain silhouette (`#7A74A8`).
  - Mountain mist layer 1 (`.drift`, blur filter, 35% opacity).
  - Mid mountain silhouette (`#46427E`).
  - Mountain mist layer 2 (`.drift2`, blur filter, 30% opacity).
  - Foreground valley ridge (`#1B1A45`).
  - Distant mosque (`#0D0C28`, scale 0.62).
  - Flying dawn birds (`.fly` animation, staggered delays).

#### 2. Dhuhr (Midday Clear Sky & Drifting Clouds)
- **Aria Label**: `"Bright midday sky with drifting clouds above a white mosque"`
- **Sky Gradient (`#g2`)**: `#1F66C0` (cerulean) -> `#4F9BDD` (sky blue) -> `#A5D3F2` (soft blue).
- **Sun Radial Gradient (`#r2`)**: `cx=".7" cy=".18" r=".55"` (`#FFFFFF` 95% -> `#FFF3C8` 50% -> transparent).
- **Key Graphical Elements**:
  - Midday sun disk at `(115, 30)` with radius 9 (`#FFFDF0`).
  - Lens flare circles at `(96, 48)` and `(80, 64)`.
  - Multi-ellipse drifting clouds (`.drift` and `.drift2`).
  - Sunlit courtyard ground (`#EBD9AE`).
  - Heat shimmer mirage wave (`.shim`, stroke `#FFFFFF`, 50% opacity).
  - Mosque ground shadow (`#B49A62`).
  - White mosque structure (`#F6F1E4`, scale 0.92) with golden minaret crescent (`#E8B84F`).

#### 3. Asr (Golden Afternoon & Rotating Sunbeams)
- **Aria Label**: `"Golden afternoon light with long mosque shadows"`
- **Sky Gradient (`#g3`)**: `#2D5F9E` (deep blue) -> `#E6B070` (golden amber) -> `#F7D79A` (honey).
- **Sun Radial Gradient (`#r3`)**: `cx=".78" cy=".34" r=".55"` (`#FFE9B8` 95% -> `#FFC878` 0%).
- **Key Graphical Elements**:
  - 4-beam rotating sun polygon cluster (`.spin` 50s rotating around sun center `128, 56`).
  - Afternoon sun disk at `(128, 56)` with radius 8.
  - Golden drifting clouds (`.drift` and `.drift2`).
  - Terra-cotta ground terrace (`#B77A45`).
  - Elongated Asr shadow polygon (`polygon points="116,128 30,128 -12,146 74,146"`).
  - Dark brown mosque silhouette (`#52301F`, scale 1.0).
  - 5 floating dust motes (`.float` vertical oscillation with staggered delays).

#### 4. Maghrib (Sunset Glow & Shimmering Sea)
- **Aria Label**: `"Sunset over a glowing sea with a mosque on the shore"`
- **Sky Gradient (`#g4`)**: `#1D1B4B` (violet) -> `#7A2F6E` (magenta) -> `#E2553F` (crimson) -> `#FF9A4A` (tangerine) -> `#FFD27A` (gold).
- **Sunset Radial Glow (`#r4`)**: `cx=".5" cy=".72" r=".55"` (`#FFD08A` 95% -> `#FF8A4A` 0%).
- **Water Gradient (`#w4`)**: `#A5413A` (crimson surface reflection) -> `#1A1030` (dark deep plum).
- **Key Graphical Elements**:
  - Sunset cloud streaks with blur filter (`.drift` and `.drift2`).
  - Setting crescent moon (`#F7ECD2`).
  - Half-sun sinking below horizon arch (`#FFE9B5`).
  - Sea water rect (`url(#w4)`).
  - 4 stepped shimmering wave reflection bars (`.shim` with staggered delays).
  - Shoreline mosque silhouette (`#14091F`, scale 0.55).
  - Returning birds flying across dusk sky (`.fly`).

#### 5. Isha (Starry Night & Illuminated Minaret)
- **Aria Label**: `"Starry night with a crescent moon and a lit mosque"`
- **Sky Gradient (`#g5`)**: `#030712` (black) -> `#0E1C45` (midnight sapphire) -> `#2A3A78` (nocturnal blue).
- **Key Graphical Elements**:
  - Milky Way nebula haze ellipse rotated -25° with blur filter (`#8FA8FF`, 14% opacity).
  - Moon halo glow circle (`.pulse`, blur filter).
  - Brilliant crescent moon path (`#F7ECD2`).
  - Starfield of 8 twinkling stars (`.tw` with staggered delays).
  - Shooting star meteor streak line (`.shoot` animation from `(40, 20)` to `(70, 34)` every 8s).
  - Deep night ground plinth (`#060A18`).
  - Silhouette mosque (`#05070F`, scale 0.95).
  - 5 warm illuminated arched windows flickering (`.flick` animation with staggered delays).
  - Minaret lantern post with warm light aura and flickering glow (`.flick`).

### C. Complete CSS Keyframe Animation Engine

```css
/* Animation classes */
.tw     { animation: tw 3s ease-in-out infinite; }
.pulse  { animation: pulse 6s ease-in-out infinite; }
.drift  { animation: drift 14s ease-in-out infinite alternate; }
.drift2 { animation: drift 19s ease-in-out infinite alternate-reverse; }
.fly    { animation: fly 16s linear infinite; }
.shim   { animation: shim 3.2s ease-in-out infinite; transform-box: fill-box; transform-origin: center; }
.float  { animation: float 7s ease-in-out infinite; }
.flick  { animation: flick 3.4s ease-in-out infinite; }
.shoot  { animation: shoot 8s ease-in infinite; opacity: 0; }
.spin   { animation: spin 50s linear infinite; transform-origin: 128px 56px; }
.gr     { animation: gr 0.5s steps(4) infinite; }

/* Keyframes */
@keyframes tw     { 0%, 100% { opacity: 0.2; } 50% { opacity: 1; } }
@keyframes pulse  { 0%, 100% { opacity: 0.55; } 50% { opacity: 1; } }
@keyframes drift  { 0% { transform: translateX(-14px); } 100% { transform: translateX(14px); } }
@keyframes fly    { 0% { transform: translateX(-30px); } 100% { transform: translateX(190px); } }
@keyframes shim   { 0%, 100% { opacity: 0.3; transform: scaleX(0.8); } 50% { opacity: 0.95; transform: scaleX(1.1); } }
@keyframes float  { 0%, 100% { transform: translateY(0); opacity: 0.2; } 50% { transform: translateY(-8px); opacity: 0.9; } }
@keyframes flick  { 0%, 100% { opacity: 0.95; } 45% { opacity: 0.6; } 60% { opacity: 1; } }
@keyframes shoot  { 0% { opacity: 0; transform: translate(-20px, -10px); } 3% { opacity: 1; } 10% { opacity: 0; transform: translate(70px, 34px); } 100% { opacity: 0; transform: translate(70px, 34px); } }
@keyframes spin   { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
@keyframes gr     { 0% { transform: translate(0, 0); } 25% { transform: translate(-6px, 4px); } 50% { transform: translate(5px, -5px); } 75% { transform: translate(-4px, -3px); } 100% { transform: translate(0, 0); } }

/* Accessibility & Reduced Motion */
@media (prefers-reduced-motion: reduce) {
  .tw, .pulse, .drift, .drift2, .fly, .shim, .float, .flick, .shoot, .spin, .gr {
    animation: none !important;
  }
}
```

---

## 7. State Requirements & Persistence Schema

### A. Persisted State Model (`localStorage`)

The state schema must be stored under a unified key (e.g. `azan_app_state_v1`) or individual keys for modularity:

```typescript
interface AzanPersistedState {
  // Location
  location: {
    name: string;            // e.g. "New York, NY"
    country: string;         // e.g. "United States"
    latitude: number;        // e.g. 40.7128
    longitude: number;       // e.g. -74.0060
    timezone: string;        // e.g. "America/New_York"
    useCurrentLocation: boolean; // default false / true
  };
  savedLocations: Array<{
    id: string;
    name: string;
    country: string;
    latitude: number;
    longitude: number;
    defaultMethod: string;
    isCustom?: boolean;
  }>;

  // Calculation parameters
  calculation: {
    authority: string;       // "ISNA" | "MWL" | "Egypt" | "Makkah" | "Karachi" | "Moonsighting" | "Turkey" | "Gulf"
    asrJuristic: "standard" | "hanafi"; // Standard (1x) vs Hanafi (2x)
    highLatitudeRule: "angle-based" | "middle-of-the-night" | "one-seventh";
  };

  // Time Adjustments (-60 to +60 minutes)
  adjustments: {
    fajr: number;            // -60 to +60
    sunrise: number;         // -60 to +60
    dhuhr: number;           // -60 to +60
    asr: number;             // -60 to +60
    maghrib: number;         // -60 to +60
    isha: number;            // -60 to +60
    global: number;          // -60 to +60
  };

  // Display Settings
  display: {
    prayerNamesLanguage: "both" | "english" | "arabic";
    appearance: "auto" | "light" | "dark";
    sceneImagesEnabled: boolean;
  };

  // Notifications
  notifications: {
    remindersEnabled: boolean;
    remindBeforeMinutes: number; // e.g. 10
    adhanSound: "makkah" | "madinah" | "alaqsa" | "egypt" | "tone" | "none";
    prayerToggles: {
      fajr: boolean;
      sunrise: boolean;      // typically false
      dhuhr: boolean;
      asr: boolean;
      maghrib: boolean;
      isha: boolean;
    };
  };

  // Widget Simulator Mode
  widgetSimulator: {
    activeTab: "now" | "all";
  };
}
```

### B. Transient Runtime UI State
```typescript
interface AzanRuntimeState {
  currentScreen: "times" | "calculation" | "location" | "settings" | "qibla" | "calendar";
  currentTime: Date;
  activePrayer: "fajr" | "sunrise" | "dhuhr" | "asr" | "maghrib" | "isha";
  nextPrayer: "fajr" | "sunrise" | "dhuhr" | "asr" | "maghrib" | "isha";
  countdownText: string;             // e.g. "in 5h 6m"
  elapsedText: string;               // e.g. "Since 1:03 PM"
  progressPercentage: number;        // e.g. 12
  prayerTimesFormatted: Record<string, string>; // e.g. { fajr: "4:10 AM", dhuhr: "1:03 PM", ... }
  qiblaBearing: number;              // e.g. 58.2
  qiblaCardinal: string;             // e.g. "NE"
  hijriDateFormatted: string;        // e.g. "6 Safar 1448H"
  gregorianDateFormatted: string;    // e.g. "Tue, July 21, 2026"
  isTimeAdjustmentsModalOpen: boolean;
  isAudioPreviewPlaying: string | null; // ID of playing track or null
  resolvedTheme: "dark" | "light";   // resolved theme considering system media query
}
```

---

## 8. Architectural Recommendations for Implementation

1. **Strict Separation of Concerns**:
   - `core/calculation/`: Astronomical math and Meeus algorithms (`adhan` engine wrapper) with pure functions.
   - `core/state/`: Central state store syncing with `localStorage`.
   - `components/scenes/`: Dedicated SVG components for Fajr, Dhuhr, Asr, Maghrib, Isha sharing `#mosq` and animation keyframes.
   - `components/screens/`: Times, CalculationMethod, Location, Settings screens.
   - `components/widgets/`: "Now" and "All Prayers" widget simulator.
2. **Precision Sync**:
   - Clock tick should fire every 1000ms.
   - Recalculation triggers only when minute changes, date rolls over, or settings/offsets change.
3. **1:1 Visual Parity**:
   - Retain exact SVG dimensions (164x164 viewbox scaled into 150x162 preview with `preserveAspectRatio="xMidYMid slice"`).
   - Use `Amiri` font specifically for Arabic strings with `dir="rtl"` or `lang="ar"`.
   - Ensure the 11 CSS keyframes are maintained in the global stylesheet.

---

*Report compiled by App UI Spec Miner. Ready for Phase 1 Master Specification integration.*
