# Home-Screen Widgets Specification Report

**Project**: Azan Interactive Web Application & Home-Screen Widgets  
**Authoritative Sources**: `azan-widgets-dark.html`, `azan-widgets-light.html`, `azan-app-v1-dark.html`, `azan-app-v1-light.html`, `ORIGINAL_REQUEST.md`  
**Mining Date**: 2026-10-23  

---

## Executive Summary

The home-screen widget system provides an authentic mobile home-screen experience for the Azan web application. Formatted according to the standard Android / iOS 4×2 grid slot dimensions (380px × 180px), the widget operates in two distinct modes:
1. **"Now" Widget**: A rich two-column split featuring an animated/still atmospheric SVG scene on the left (140px × 148px) and active prayer details, next prayer countdown, elapsed progress bar, and Hijri/location footer on the right.
2. **"All Prayers" Widget**: A two-column full timetable displaying all 6 prayer checkpoints (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) with past prayer dimming, active prayer highlight pill with indicator dot, and dual-ended Gregorian/Hijri date and location footer.

Both widgets are available in both **Dark Mode** (`#1C1C1E` card on `#0A0A0B` / `#E9E9EC`) and **Light Mode** (`#FFFFFF` card on `#E9E9EC` / `#F2F2F7`), adhering to strict design tokens, typography (`Figtree` and `Amiri`), and smooth CSS keyframe animations with `@media (prefers-reduced-motion)` fallbacks.

---

## 1. Complete Widget Inventory

### 1.1 "Now" Widget (4×2 Grid, Horizontal Split)

- **Container Dimensions**: `width: 380px`, `height: 180px`, `box-sizing: border-box`.
- **Card Styling**:
  - Border radius: `20px` with `corner-shape: squircle`.
  - Padding: `14px 18px`.
  - Internal layout: `display: flex; gap: 14px;`.
  - Dark: Background `#1C1C1E`, border `1px solid rgba(255,255,255,0.08)`, box-shadow `0 10px 30px rgba(0,0,0,0.45)`, text `#FFFFFF`.
  - Light: Background `#FFFFFF`, border `1px solid rgba(0,0,0,0.08)`, box-shadow `0 8px 24px rgba(0,0,0,0.10), 0 1px 3px rgba(0,0,0,0.06)`, text `#1C1C1E`.
- **Left Column: Prayer Scene SVG**:
  - Rendered Dimensions: `width: 140px`, `height: 148px`, `flex-shrink: 0`.
  - ViewBox: `0 0 164 164`, `preserveAspectRatio="xMidYMid slice"`.
  - Border radius: `12px` with `corner-shape: squircle`.
  - 5 prayer scene variants: Fajr (dawn mist & crescent), Dhuhr (midday sun & clouds), Asr (golden light & sunbeams), Maghrib (sunset & water reflection), Isha (starry night & glowing mosque windows).
- **Right Column: Information Layout**:
  - Container: `flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: space-between;`.
  - **Header Switcher**:
    - Segmented buttons: `<button aria-pressed="true">Now</button>` and `<button aria-pressed="false">All Prayers</button>`.
    - Active button: `height: 30px; padding: 0 14px; border-radius: 8px; font-size: 12px; font-weight: 600;` (Dark: background `#3A3A3C`, text `#FFFFFF`; Light: background `#EBEBF0`, text `#1C1C1E`).
    - Inactive button: `height: 30px; padding: 0 10px; border-radius: 8px; background: transparent; font-size: 12px; font-weight: 600;` (Dark: text `#98989D`; Light: text `#6E6E73`).
  - **Body Section**:
    - **English Prayer Badge**: `font-size: 10px; font-weight: 700; letter-spacing: 0.16em; text-align: right; text-transform: uppercase;` Colored with the prayer accent token.
    - **Arabic Prayer Name**: `font-family: 'Amiri', serif; font-size: 38px; font-weight: 700; line-height: 1.15; text-align: right;`.
    - **Next Prayer & Countdown Row**: `display: flex; align-items: baseline; gap: 7px; justify-content: flex-end; font-size: 13px; margin-top: 2px; white-space: nowrap;`.
      - Next prayer Arabic name: `font-family: 'Amiri', serif; font-size: 16px;` (Dark: `#D1D1D6`; Light: `#3A3A3C`).
      - Next prayer time: `font-size: 13px;` (Dark: `#98989D`; Light: `#6E6E73`).
      - Countdown string: `font-size: 13px; font-weight: 600;` (Dark: `#FFFFFF`; Light: `#1C1C1E`), e.g., `"in 1h 33m"`.
    - **Elapsed Progress Bar**:
      - Outer track: `height: 4px; border-radius: 2px; margin-top: 8px;` (Dark: `background: rgba(255,255,255,0.14)`; Light: `background: rgba(0,0,0,0.10)`).
      - Inner fill: `height: 4px; border-radius: 2px;` Width set to dynamic percentage (e.g. `35%`), background colored with prayer accent token.
  - **Footer Section**:
    - Date & Location: `font-size: 11px;` (Dark: `#8E8E93`; Light: `#8A8A8E`).
    - Text: `[HijriDate] · [Location]`, e.g. `"6 Safar 1448H · New York, NY"`.

---

### 1.2 "All Prayers" Widget (4×2 Grid, Two-Column Schedule)

- **Container Dimensions**: `width: 380px`, `height: 180px`, `box-sizing: border-box`.
- **Card Styling**:
  - Border radius: `20px` with `corner-shape: squircle`.
  - Padding: `14px 20px`.
  - Internal layout: `display: flex; flex-direction: column; justify-content: space-between;`.
  - Dark: Background `#1C1C1E`, border `1px solid rgba(255,255,255,0.08)`, box-shadow `0 10px 30px rgba(0,0,0,0.45)`, text `#FFFFFF`.
  - Light: Background `#FFFFFF`, border `1px solid rgba(0,0,0,0.08)`, box-shadow `0 8px 24px rgba(0,0,0,0.10), 0 1px 3px rgba(0,0,0,0.06)`, text `#1C1C1E`.
- **Header Switcher**:
  - Segmented buttons: `<button aria-pressed="false">Now</button>` and `<button aria-pressed="true">All Prayers</button>`.
  - Active button on "All Prayers", inactive on "Now".
- **Two-Column Schedule Grid**:
  - Container style: `display: grid; grid-template-rows: repeat(3, auto); grid-auto-flow: column; grid-template-columns: 1fr 1fr; column-gap: 28px; font-size: 14px; font-variant-numeric: tabular-nums;`.
  - Column 1: Fajr, Sunrise, Dhuhr.
  - Column 2: Asr, Maghrib, Isha.
  - **Past Prayer Row**:
    - `display: flex; justify-content: space-between; padding: 5px 0; border-top: 1px solid rgba(255,255,255,0.08);` (Dark color: `#636366`; Light color: `#A1A1A6`).
    - Alignment spacer: `<span style="display: inline-block; width: 6px; margin-right: 8px"></span>`.
  - **Active Prayer Row (Highlighted Pill)**:
    - Container: `display: flex; justify-content: space-between; padding: 5px 8px; margin: 0 -8px; border-top: 1px solid transparent; border-radius: 8px; font-weight: 700;`.
    - Dark background: `rgba(255,255,255,0.09)`, text: `#FFFFFF`.
    - Light background: `rgba(0,0,0,0.06)`, text: `#000000`.
    - Indicator Dot: `<span style="display: inline-block; width: 6px; height: 6px; border-radius: 50%; margin-right: 8px; background: [PrayerAccentColor]"></span>`.
  - **Future Prayer Row**:
    - `display: flex; justify-content: space-between; padding: 5px 0; border-top: 1px solid rgba(255,255,255,0.08);` (Dark color: `#98989D`; Light color: `#636366`).
    - Alignment spacer: `<span style="display: inline-block; width: 6px; margin-right: 8px"></span>`.
- **Footer Section**:
  - Container: `display: flex; justify-content: space-between; font-size: 11px;` (Dark: `#8E8E93`; Light: `#8A8A8E`).
  - Left item: `<span>[GregorianDate] · [HijriDate]</span>` (e.g. `"July 21, 2026 · 6 Safar 1448H"`).
  - Right item: `<span>[Location]</span>` (e.g. `"New York, NY"`).

---

## 2. Widget Design System

### 2.1 Color Tokens Specification

| Token Role | Dark Mode Value | Light Mode Value | Description / Usage |
|---|---|---|---|
| Page Background | `#0A0A0B` | `#E9E9EC` / `#F2F2F7` | Wallpaper backdrop behind widgets |
| Card Background | `#1C1C1E` | `#FFFFFF` | Widget card surface |
| Card Border | `rgba(255, 255, 255, 0.08)` | `rgba(0, 0, 0, 0.08)` | 1px card boundary stroke |
| Card Box Shadow | `0 10px 30px rgba(0,0,0,0.45)` | `0 8px 24px rgba(0,0,0,0.10), 0 1px 3px rgba(0,0,0,0.06)` | Elevated card drop shadow |
| Primary Text | `#FFFFFF` | `#1C1C1E` (`#000000` on active row) | Headings, active values, countdown |
| Secondary Text | `#98989D` | `#6E6E73` | Inactive buttons, target prayer times |
| Muted / Footer Text | `#8E8E93` | `#8A8A8E` | Dates, city name, subtitles |
| Past Prayer Row Text | `#636366` | `#A1A1A6` | Dimmed passed prayers in schedule |
| Arabic Subtitle Text | `#D1D1D6` | `#3A3A3C` | Arabic name of next prayer |
| Toggle Active Pill | `#3A3A3C` | `#EBEBF0` | Active button background in segmented control |
| Toggle Inactive Pill | `transparent` | `transparent` | Inactive button background |
| Progress Bar Track | `rgba(255, 255, 255, 0.14)` | `rgba(0, 0, 0, 0.10)` | 4px progress bar trough |
| Active Schedule Row Bg | `rgba(255, 255, 255, 0.09)` | `rgba(0, 0, 0, 0.06)` | Pill highlight around active prayer row |
| Row Divider Stroke | `rgba(255, 255, 255, 0.08)` | `rgba(0, 0, 0, 0.08)` | Border top between schedule rows |

### 2.2 Prayer Accent Tokens

| Prayer | Dark Mode Accent | Light Mode Accent | Theme Role / Semantic Association |
|---|---|---|---|
| **Fajr** | `#E8A0BF` | `#B83A72` | Dawn rose / magenta twilight |
| **Sunrise (Shuruq)** | Neutral / Accent | Neutral / Accent | Transition between Fajr and Dhuhr |
| **Dhuhr** | `#8FD0FF` | `#1569B0` | Bright sky blue / high noon |
| **Asr** | `#F2B15A` | `#9A5B00` | Warm golden amber / afternoon sun |
| **Maghrib** | `#FF7A59` | `#C23B1F` | Sunset orange-red / dusk horizon |
| **Isha** | `#8E9CFF` | `#4553C7` | Indigo violet / starry night sky |

### 2.3 Typography Matrix

| Element | Font Family | Size | Weight | Line Height | Letter Spacing | Alignment | Case |
|---|---|---|---|---|---|---|---|
| Widget Toggle Button | `'Figtree', sans-serif` | `12px` | 600 | 1.0 | normal | center | Titlecase |
| Prayer Name Badge | `'Figtree', sans-serif` | `10px` | 700 | 1.0 | `0.16em` | right | UPPERCASE |
| Active Prayer Name | `'Amiri', serif` | `38px` | 700 | 1.15 | normal | right | Arabic script |
| Next Prayer Arabic | `'Amiri', serif` | `16px` | 400 | 1.0 | normal | right | Arabic script |
| Next Prayer Time | `'Figtree', sans-serif` | `13px` | 400 | 1.0 | normal | right | AM/PM format |
| Next Countdown | `'Figtree', sans-serif` | `13px` | 600 | 1.0 | normal | right | "in Xh Ym" |
| Footer Metadata | `'Figtree', sans-serif` | `11px` | 400 | 1.0 | normal | left/space-between | Mixed |
| Schedule Prayer Name | `'Figtree', sans-serif` | `14px` | 400 / 700 | 1.0 | normal | left | Titlecase |
| Schedule Prayer Time | `'Figtree', sans-serif` | `14px` | 400 / 700 | 1.0 | tabular-nums | right | AM/PM format |

---

## 3. SVG Scene Integration Inside Widgets

### 3.1 Framing, Viewport, and Cinematic Letterboxing

- **Rendered Size**: `<svg width="140" height="148" ...>`
- **Internal Coordinate Space**: `viewBox="0 0 164 164"` with `preserveAspectRatio="xMidYMid slice"`.
- **Corner Curvature**: `border-radius: 12px; corner-shape: squircle; flex-shrink: 0;`.
- **Cinematic Letterbox Borders**:
  - Top bar: `<rect width="164" height="9" fill="#000000"/>`
  - Bottom bar: `<rect y="155" width="164" height="9" fill="#000000"/>`
  - Visible scenic canvas between bars: 146px height (y = 9 to 155).
- **Global Scene Composite Filters**:
  Every prayer scene renders three atmospheric overlay layers over the artwork:
  1. **Color Grade**: `<rect width="164" height="164" fill="url(#grade)" opacity=".2" style="mix-blend-mode: soft-light"/>`
     - `#grade` gradient: `x1=0 y1=0 x2=0 y2=1`, stop 0 `#1E6F8C`, stop 1 `#FF8A3D`.
  2. **Film Grain**: `<rect class="gr" x="-12" y="-12" width="188" height="188" filter="url(#grain)" opacity=".2" style="mix-blend-mode: overlay"/>`
     - `#grain` filter: `feTurbulence` (type="fractalNoise", baseFrequency="0.95", numOctaves="2", seed="11") + `feColorMatrix`.
  3. **Vignette**: `<rect width="164" height="164" fill="url(#vig)"/>`
     - `#vig` radial gradient: cx=0.5 cy=0.5 r=0.75, stop 0.55 `#000000` (opacity 0), stop 1 `#000000` (opacity 0.7).

### 3.2 Shared Vector Asset Library (`#mosq`)

Defined in a hidden SVG `<defs>` block:
```xml
<g id="mosq">
  <rect x="0" y="-18" width="86" height="18"/>
  <path d="M22 -18 A22 22 0 0 1 66 -18 Z"/>
  <rect x="42" y="-48" width="2" height="9"/>
  <rect x="4" y="-58" width="5" height="40"/>
  <path d="M3 -58 L6.5 -70 L10 -58 Z"/>
  <rect x="3" y="-46" width="7" height="2.5"/>
  <rect x="77" y="-52" width="5" height="34"/>
  <path d="M76 -52 L79.5 -63 L83 -52 Z"/>
  <rect x="76" y="-42" width="7" height="2.5"/>
  <path d="M12 -18 A8 8 0 0 1 28 -18 Z"/>
  <path d="M58 -18 A8 8 0 0 1 74 -18 Z"/>
</g>
```
The graphic is scaled and translated into each scene:
- Fajr: `transform="translate(70 142) scale(.62)" fill="#0D0C28"`
- Dhuhr: `transform="translate(38 126) scale(.92)" fill="#F6F1E4"`
- Asr: `transform="translate(30 128) scale(1)" fill="#52301F"`
- Maghrib: `transform="translate(8 120) scale(.55)" fill="#14091F"`
- Isha: `transform="translate(30 128) scale(.95)" fill="#05070F"`

### 3.3 Scene Composition & Animation Inventory

| Scene | Sky Gradients / Background | Visual Elements & Geometry | CSS Keyframe Animations |
|---|---|---|---|
| **Fajr** | `#g1`: Linear (y1=0 to y2=1) `#0A1330` → `#3B3F82` → `#D98AA0` → `#F6C48E` → `#FBE3B8` | 7 white star circles, crescent moon path, 3 overlapping mountain silhouette paths (`#7A74A8`, `#46427E`, `#1B1A45`), 2 mist ellipses with `#blur`, mosque silhouette, 2 bird silhouette paths | `.tw` (twinkling stars, 3s, staggered delays 0 to -4.2s), `.pulse` (dawn glow, 6s), `.drift` & `.drift2` (mountain mist drifting, 14s & 19s), `.fly` (birds gliding across sky, 16s), `.gr` (film grain jitter, 0.5s) |
| **Dhuhr** | `#g2`: Linear `#1F66C0` → `#4F9BDD` → `#A5D3F2`<br>`#r2`: Radial `#FFFFFF` → `#FFF3C8` (cx=0.7 cy=0.18) | Sun circle (`#FFFDF0` r=9) + 2 lens flare circles, 2 cloud clusters (white ellipses), sand ground (`#EBD9AE`), heat shimmer wavy path, shadow ellipse, white mosque with golden crescent circle (`#E8B84F`) | `.pulse` (sun flare, 6s), `.drift` & `.drift2` (clouds drifting, 14s & 19s), `.shim` (heat shimmer wave, 3.2s), `.gr` (grain jitter) |
| **Asr** | `#g3`: Linear `#2D5F9E` → `#E6B070` → `#F7D79A`<br>`#r3`: Radial `#FFE9B8` → `#FFC878` (cx=0.78 cy=0.34) | 4 rotating sunbeam ray polygons, sun circle (`#FFF1CC`), warm drifting cloud ellipses, sand ground (`#B77A45`), elongated afternoon shadow polygon (`#5B3A26`), brown mosque, 5 floating dust mote circles | `.pulse` (sun glow, 6s), `.spin` (rotating sunbeam polygon rays, 50s linear infinite, transform-origin: 128px 56px), `.drift` & `.drift2` (clouds, 14s & 19s), `.float` (floating dust motes, 7s, staggered delays -1s to -4s), `.gr` (grain jitter) |
| **Maghrib** | `#g4`: Linear `#1D1B4B` → `#7A2F6E` → `#E2553F` → `#FF9A4A` → `#FFD27A`<br>`#r4`: Radial `#FFD08A` → `#FF8A4A` | 3 blurred dusk cloud ellipses, setting crescent moon path, setting sun half-disk entering horizon, sea water gradient `#w4` (`#A5413A` to `#1A1030`), 4 water sunbeam reflection bars, horizon glow ellipse, shoreline mosque, 2 flying birds | `.pulse` (horizon glow, 6s), `.drift` & `.drift2` (sunset clouds, 14s & 19s), `.shim` (water reflection shimmer, 3.2s, staggered delays 0 to -2.4s), `.fly` (roosting birds, 16s, delay -6s), `.gr` (grain jitter) |
| **Isha** | `#g5`: Linear `#030712` → `#0E1C45` → `#2A3A78` | Angled milky way nebula haze ellipse (rotate -25deg), lunar halo circle with blur, bright crescent moon, 8 twinkling star circles, shooting meteor line (`stroke-linecap="round"`), dark ground (`#060A18`), mosque with 5 lit windows, street post and warm flickering lantern halo | `.pulse` (lunar halo, 6s), `.tw` (twinkling stars, 3s, staggered delays 0 to -4.9s), `.shoot` (meteor streak, 8s ease-in infinite), `.flick` (mosque window & lantern flicker, 3.4s, staggered delays 0 to -2s), `.gr` (grain jitter) |

### 3.4 Animation Keyframes Reference

```css
@keyframes tw { 0%, 100% { opacity: 0.2 } 50% { opacity: 1 } }
@keyframes pulse { 0%, 100% { opacity: 0.55 } 50% { opacity: 1 } }
@keyframes drift { 0% { transform: translateX(-14px) } 100% { transform: translateX(14px) } }
@keyframes fly { 0% { transform: translateX(-30px) } 100% { transform: translateX(190px) } }
@keyframes shim { 0%, 100% { opacity: 0.3; transform: scaleX(0.8) } 50% { opacity: 0.95; transform: scaleX(1.1) } }
@keyframes float { 0%, 100% { transform: translateY(0); opacity: 0.2 } 50% { transform: translateY(-8px); opacity: 0.9 } }
@keyframes flick { 0%, 100% { opacity: 0.95 } 45% { opacity: 0.6 } 60% { opacity: 1 } }
@keyframes shoot { 0% { opacity: 0; transform: translate(-20px, -10px) } 3% { opacity: 1 } 10% { opacity: 0; transform: translate(70px, 34px) } 100% { opacity: 0; transform: translate(70px, 34px) } }
@keyframes spin { 0% { transform: rotate(0deg) } 100% { transform: rotate(360deg) } }
@keyframes gr { 0% { transform: translate(0, 0) } 25% { transform: translate(-6px, 4px) } 50% { transform: translate(5px, -5px) } 75% { transform: translate(-4px, -3px) } 100% { transform: translate(0, 0) } }
@media (prefers-reduced-motion: reduce) {
  .tw, .pulse, .drift, .drift2, .fly, .shim, .float, .flick, .shoot, .spin, .gr { animation: none }
}
```

---

## 4. Widget Simulator Requirements

Requirement R3 of the project demands a dedicated interactive widget simulator embedded in the web application.

### 4.1 Functional Requirements

1. **Dual Widget View Switcher**:
   - The user must be able to switch between the **"Now"** widget view and the **"All Prayers"** widget view.
   - Clicking the segmented buttons (`Now` / `All Prayers`) directly on the widget card triggers the switch.
   - External controls in the simulator header or dock can also switch views.
2. **Side-by-Side or Mobile Wallpaper Canvas**:
   - The simulator can render the widget on a stylized mobile home screen wallpaper (dark wallpaper `#0A0A0B` / light wallpaper `#E9E9EC`) or side-by-side comparison mode (e.g. showcasing both Dark and Light variants, or all 5 prayer states simultaneously).
3. **Live State Synchronization**:
   - **Active Location**: Updating city/coordinates in the Location screen immediately updates widget location text ("New York, NY", "Makkah, Saudi Arabia", etc.) and recalculates all times.
   - **Calculation Method & High Latitude Rule**: Changing authority (ISNA, MWL, Umm al-Qura, Karachi, etc.) or high-latitude adjustment updates times instantly across the widget.
   - **Asr Juristic Method**: Switching between Standard (Shafi'i/Maliki/Hanbali) and Hanafi shifts the Asr time and progress percentage in real time.
   - **Manual Minute Adjustments**: Shifting any prayer (-60 to +60 minutes) updates both the widget target time and schedule rows immediately.
   - **Theme Synchronization**: The widget respects the application's appearance setting (`Auto`, `Light`, `Dark`). When in `Auto`, it responds to `prefers-color-scheme`.
   - **Scene Images Toggle**: If the user turns off "Scene images" in Settings, the widget cleanly switches from the animated SVG to a minimal tinted gradient surface or icon fallback.
4. **Real-Time Clock & Dynamic Ticking**:
   - The widget simulator contains a 1-second interval tick updating:
     - Real-time countdown string: `in Xh Ym` (and optionally seconds in simulator debug view).
     - Progress bar fill: elapsed percentage calculated as:
       $$\text{Progress} = \frac{\text{CurrentTime} - \text{CurrentPrayerStartTime}}{\text{NextPrayerStartTime} - \text{CurrentPrayerStartTime}} \times 100\%$$
     - Boundary transitions: When the current time reaches the next prayer time, the active prayer advances automatically, and the corresponding animated SVG scene swaps in.
5. **Interactive Preview Override Controls (Developer / Demo Mode)**:
   - To enable instant inspection of all 5 prayer scenes without waiting for the actual time of day, the simulator should provide a "Force Prayer Preview" selector (`[Fajr, Dhuhr, Asr, Maghrib, Isha]`) to preview any prayer's scene, color palette, and progress bar on demand.

---

## 5. Data Contract Between Main App State and Widgets

To ensure decoupled, robust integration between the calculation engine, state store, and widget components, the following data contracts are established:

### 5.1 TypeScript Data Contracts

```typescript
export type PrayerId = 'fajr' | 'sunrise' | 'dhuhr' | 'asr' | 'maghrib' | 'isha';

export type WidgetMode = 'now' | 'all-prayers';

export type WidgetTheme = 'dark' | 'light';

export interface PrayerEntry {
  id: PrayerId;
  name: string;             // English label, e.g. "Fajr", "Sunrise", "Dhuhr"
  badgeName: string;        // Uppercase, e.g. "FAJR", "DHUHR"
  arabicName: string;       // Arabic script, e.g. "الفجر", "الظهر"
  time: Date;               // Exact adjusted timestamp
  formattedTime: string;    // Formatted 12-hour AM/PM string, e.g. "4:10 AM"
  accentColor: string;      // Resolved hex color token for current theme
  isPast: boolean;          // True if current time is after this prayer
  isActive: boolean;        // True if this is the currently active prayer
  isNext: boolean;          // True if this is the immediate upcoming prayer
}

export interface WidgetDateInfo {
  gregorianDate: Date;
  gregorianFormatted: string; // e.g. "July 21, 2026"
  hijriFormatted: string;     // e.g. "6 Safar 1448H"
  nowFooterString: string;    // e.g. "6 Safar 1448H · New York, NY"
}

export interface WidgetCountdownInfo {
  targetPrayerId: PrayerId;
  targetArabicName: string;   // e.g. "الشروق", "العصر"
  targetTimeFormatted: string;// e.g. "5:43 AM"
  remainingMs: number;
  formattedCountdown: string; // e.g. "in 1h 33m"
  progressPercent: number;    // Clamped between 0 and 100
}

export interface WidgetState {
  theme: WidgetTheme;
  mode: WidgetMode;
  locationName: string;       // e.g. "New York, NY"
  dateInfo: WidgetDateInfo;
  activePrayer: PrayerEntry;  // Currently reigning prayer for "Now" widget
  countdown: WidgetCountdownInfo;
  prayers: PrayerEntry[];     // Full list of 6 prayer checkpoints for "All Prayers"
  showSceneImages: boolean;   // From user settings
  prefersReducedMotion: boolean;
}
```

### 5.2 Next Prayer Resolution Rules for "Now" Widget

| Active Prayer State | Scene Displayed | Next Prayer Target (English) | Next Prayer Target (Arabic) | Progress Interval Basis |
|---|---|---|---|---|
| **Fajr** (Fajr to Sunrise) | Fajr Dawn Mist | Sunrise | الشروق | $\frac{\text{now} - \text{fajr}}{\text{sunrise} - \text{fajr}}$ |
| **Post-Sunrise / Duha** (Sunrise to Dhuhr) | Fajr or Morning Scene | Dhuhr | الظهر | $\frac{\text{now} - \text{sunrise}}{\text{dhuhr} - \text{sunrise}}$ |
| **Dhuhr** (Dhuhr to Asr) | Dhuhr Bright Sky | Asr | العصر | $\frac{\text{now} - \text{dhuhr}}{\text{asr} - \text{dhuhr}}$ |
| **Asr** (Asr to Maghrib) | Asr Golden Afternoon | Maghrib | المغرب | $\frac{\text{now} - \text{asr}}{\text{maghrib} - \text{asr}}$ |
| **Maghrib** (Maghrib to Isha) | Maghrib Sunset | Isha | العشاء | $\frac{\text{now} - \text{maghrib}}{\text{isha} - \text{maghrib}}$ |
| **Isha** (Isha to Fajr next day) | Isha Starry Night | Fajr | الفجر | $\frac{\text{now} - \text{isha}}{\text{fajr}_{\text{tomorrow}} - \text{isha}}$ |

---

## Features Discovered

| # | Category | Feature | Description | Inputs | Outputs | Error Behavior | Discovered Via |
|---|---|---|---|---|---|---|---|
| 1 | Widget Layout | 4×2 "Now" Widget | 380px × 180px card with 140×148 SVG scene on left and prayer details on right | Active prayer, next prayer time, progress %, Hijri date, location | Rendered interactive card | Falls back to static colors if SVG fails | `azan-widgets-dark.html:49`, `azan-widgets-light.html:49` |
| 2 | Widget Layout | 4×2 "All Prayers" Widget | 380px × 180px card with 2-column full timetable (3 rows per column) | Array of 6 prayer items with status (past, active, future) | Rendered timetable with active row pill | Defaults to all standard rows if active not found | `azan-widgets-dark.html:170`, `azan-widgets-light.html:170` |
| 3 | Widget Controls | Mode Segmented Switcher | 30px height toggle pill between "Now" and "All Prayers" | User click / tap | Changes active mode state, toggles view | Retains previous mode on invalid state | `azan-widgets-dark.html:63`, `azan-widgets-light.html:63` |
| 4 | Design System | Dark Mode Theme | Dark surface `#1C1C1E`, text `#FFFFFF`, accent colors `#E8A0BF`, `#8FD0FF`, `#F2B15A`, `#FF7A59`, `#8E9CFF` | Theme setting `'dark'` | Applies dark tokens & shadows | Fallback to dark if unknown | `azan-widgets-dark.html:41-49` |
| 5 | Design System | Light Mode Theme | Light surface `#FFFFFF`, text `#1C1C1E`, accent colors `#B83A72`, `#1569B0`, `#9A5B00`, `#C23B1F`, `#4553C7` | Theme setting `'light'` | Applies light tokens & shadows | Fallback to light if specified | `azan-widgets-light.html:41-49` |
| 6 | Scene Graphics | Shared Mosque Vector Def | Centralized `<g id="mosq">` in `<defs>` defining dome, minarets, spires | `use href="#mosq"` with translate & scale | Mosque silhouette | Gracefully omitted if def is missing | `azan-widgets-dark.html:47`, `azan-widgets-light.html:47` |
| 7 | Scene Graphics | Atmospheric Filters | Vignette radial gradient, color grading linear gradient, Gaussian blur, film grain turbulence | Scaled SVG rect overlays with mix-blend-modes | Subtle cinematic realism | Ignored on unsupported browsers | `azan-widgets-dark.html:43-46` |
| 8 | Scene Graphics | Fajr Dawn Mist Scene | Dawn gradient `#g1`, 7 twinkling stars, crescent moon, 3 mountain silhouettes, 2 mist layers, birds | Fajr prayer active | Rendered dawn scene | Falls back to static rect | `azan-widgets-dark.html:50-61` |
| 9 | Scene Graphics | Dhuhr Midday Sun Scene | Azure sky gradient `#g2`, sun disk, lens flare, 2 drifting cloud banks, dunes, heat shimmer wave | Dhuhr prayer active | Rendered noon scene | Falls back to static rect | `azan-widgets-dark.html:74-85` |
| 10 | Scene Graphics | Asr Golden Sun Scene | Late afternoon sky `#g3`, rotating sunbeam rays, drifting clouds, dunes, long raking shadow, dust motes | Asr prayer active | Rendered golden scene | Falls back to static rect | `azan-widgets-dark.html:98-108` |
| 11 | Scene Graphics | Maghrib Sunset Scene | Dusk sky `#g4`, setting moon, setting sun entering sea horizon `#w4`, 4 water shimmering reflections, shore mosque | Maghrib prayer active | Rendered sunset scene | Falls back to static rect | `azan-widgets-dark.html:121-134` |
| 12 | Scene Graphics | Isha Starry Night Scene | Midnight sky `#g5`, angled milky way haze, haloed moon, 8 twinkling stars, shooting meteor streak, lit windows, lantern | Isha prayer active | Rendered night scene | Falls back to static rect | `azan-widgets-dark.html:147-158` |
| 13 | Scene Animations | 11 CSS Keyframe Effects | `.tw`, `.pulse`, `.drift`, `.drift2`, `.fly`, `.shim`, `.float`, `.flick`, `.shoot`, `.spin`, `.gr` | CSS keyframe definitions | Continuous subtle animations | Disabled by prefers-reduced-motion | `azan-widgets-dark.html:13-34` |
| 14 | Accessibility | Reduced Motion Support | `@media (prefers-reduced-motion: reduce)` sets `animation: none` on all animated elements | OS accessibility flag | Halts CPU/GPU intensive animations | Default behavior on motion preference | `azan-widgets-dark.html:34` |
| 15 | Typography | Amiri Arabic Script | Font family `'Amiri', serif` for 38px active prayer and 16px next prayer | Arabic prayer strings | Elegant classical Naskh typography | Fallback to serif | `azan-widgets-dark.html:9, 66-67` |
| 16 | Typography | Figtree Sans Typography | Modern geometric sans-serif for numbers, labels, countdown, footers | Latin strings & numbers | Clean modern interface typography | Fallback to sans-serif | `azan-widgets-dark.html:9, 41` |
| 17 | Typography | Tabular Numbers | `font-variant-numeric: tabular-nums` in schedule rows | Numerical time strings | Consistent column width for numbers | Fallback to proportional numbers | `azan-widgets-dark.html:172` |
| 18 | Schedule Display | Active Prayer Highlight Pill | `margin: 0 -8px; padding: 5px 8px; border-radius: 8px; background: rgba(...)` with 6px indicator dot | Active prayer matching current time | Expanded visual focus pill | Defaults to normal row if no match | `azan-widgets-dark.html:172` |
| 19 | Schedule Display | Past Prayer Dimming | Font color `#636366` (dark) / `#A1A1A6` (light) | `isPast === true` | Visual de-emphasis of completed prayers | Normal color if time calculation unavailable | `azan-widgets-dark.html:172` |
| 20 | Schedule Display | Alignment Spacers | 6px wide empty inline span preceding prayer name in non-active rows | Row rendering | Matches indicator dot width for column alignment | Missing spacer causes 14px shift | `azan-widgets-dark.html:172` |
| 21 | Progress Indicator | Dynamic Progress Bar | 4px height bar with calculated fill % and prayer accent background | Start time, end time, current time | Visual indication of time elapsed | Clamped to 0% - 100% | `azan-widgets-dark.html:68` |
| 22 | Simulator Sync | Live Reactive Engine | Synchronizes widget directly with app location, method, adjustments, theme | Main app reactive state store | Instant widget re-render on any change | Retains last valid state on error | `ORIGINAL_REQUEST.md:45-49` |

---

## Edge Cases

| # | Feature | Input / Condition | Observed Behavior & Expected Resolution |
|---|---|---|---|
| 1 | "Now" Widget Next Prayer | Active prayer is Fajr | Next prayer shown is **Sunrise (`الشروق`)** at 5:43 AM, not Dhuhr. The countdown and progress bar measure time remaining until sunrise. |
| 2 | "Now" Widget Next Prayer | Active prayer is Isha | Next prayer is **Fajr of the following day**. Calculation must cross the midnight boundary ($+24\text{h}$) to compute countdown and elapsed progress accurately without producing negative durations. |
| 3 | Time Between Sunrise and Dhuhr | Post-sunrise / Duha period | In traditional schedules, Sunrise is not a formal fard prayer. The widget should either display Sunrise with a morning-adapted graphic or display the upcoming Dhuhr prayer countdown. |
| 4 | Manual Minute Adjustments | Offset applied to prayer (e.g. Fajr +15 min) | The adjusted time immediately reflects across both the "All Prayers" table and the "Now" countdown/progress calculations without page reload. |
| 5 | High Latitude White Nights | Midnight twilight where Fajr/Isha don't occur | Calculation engine applies high-latitude rule (Angle-based, Middle of Night, One-Seventh), preventing `NaN` or invalid dates in the widget. |
| 6 | Schedule Grid Row Alignment | Active prayer has 6px dot + 8px margin; non-active rows don't | Non-active rows must render `<span style="display: inline-block; width: 6px; margin-right: 8px"></span>` to preserve exact alignment with the active prayer text. |
| 7 | Active Pill Expansion | Active prayer row has `margin: 0 -8px; padding: 5px 8px;` | Negative margins expand the background highlight without shifting the outer grid boundaries or disturbing column spacing. |
| 8 | Progress Bar Extreme Values | Current time exactly matches prayer time (0%) or next prayer time (100%) | Progress percentage is strictly clamped between `0%` and `100%` to prevent overflow or visual glitches. |
| 9 | Accessibility / Motion | OS `prefers-reduced-motion: reduce` active | All 11 CSS animation classes (`.tw`, `.pulse`, `.drift`, `.drift2`, `.fly`, `.shim`, `.float`, `.flick`, `.shoot`, `.spin`, `.gr`) are disabled via `animation: none`. All SVG scenes remain visually pristine as static artwork. |
| 10 | Scene Images Disabled | User turns off "Scene images" in Settings | The 140×148 left column in "Now" widget renders a clean minimal fallback (e.g., solid prayer accent gradient card or subtle mosque vector) instead of the animated SVG illustration. |
| 11 | Locale / Language Switcher | User selects Arabic or English in Settings | In "All Prayers" widget, English labels ("Fajr", "Dhuhr") can adapt or show bilingual strings ("Fajr / الفجر"). In "Now" widget, English badge and Arabic large title are always paired. |
| 12 | Rapid Toggle | Rapid clicking between "Now" and "All Prayers" | Transition occurs instantaneously with zero layout shift because both modes share the identical 380px × 180px card bounding box. |
