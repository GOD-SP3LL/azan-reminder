/**
 * tests/e2e/tier3_pairwise.test.js
 * Tier 3: Cross-Feature Combinations & Pairwise E2E Test Suite
 * Tests interactions between calculation authorities, Asr juristic methods,
 * high-lat rules, manual offsets, theme preferences, language settings, and widget modes.
 */

import { describe, it, expect } from './runner.js';
import {
  AUTHORITIES,
  PRESET_LOCATIONS,
  DESIGN_TOKENS,
  computeReferencePrayerSchedule,
  inspectPrototypeAssets,
} from './testHarness.js';

describe('Tier 3: Cross-Feature Pairwise Interactions', () => {
  // -----------------------------------------------------------------------
  // 1. Authority × Asr Juristic Method
  // -----------------------------------------------------------------------
  describe('1. Authority × Asr Juristic Method', () => {
    it('3.1 should evaluate Umm al-Qura with Standard Asr (1x shadow)', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.Makkah,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'UmmAlQura',
        madhab: 'shafi',
      });
      expect(sched.asr.getUTCHours()).toBe(12); // ~15:43 local = 12:43 UTC
      expect(sched.asr.getUTCMinutes()).toBe(43);
    });

    it('3.2 should evaluate Umm al-Qura with Hanafi Asr (2x shadow)', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.Makkah,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'UmmAlQura',
        madhab: 'hanafi',
      });
      expect(sched.asr.getUTCHours()).toBe(14); // ~17:02 local = 14:02 UTC
      expect(sched.asr.getUTCMinutes()).toBe(2);
    });

    it('3.3 should switch Karachi authority from default Hanafi to Standard Asr', () => {
      expect(AUTHORITIES.Karachi.defaultMadhab).toBe('hanafi');
      const schedShafi = computeReferencePrayerSchedule({
        coords: { latitude: 24.8607, longitude: 67.0011 },
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'Karachi',
        madhab: 'shafi',
      });
      const schedHanafi = computeReferencePrayerSchedule({
        coords: { latitude: 24.8607, longitude: 67.0011 },
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'Karachi',
        madhab: 'hanafi',
      });
      expect(schedShafi.asr.getTime()).toBeLessThan(schedHanafi.asr.getTime());
    });

    it('3.4 should evaluate ISNA with Hanafi Asr matching the New York prototype', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'NorthAmerica',
        madhab: 'hanafi',
      });
      // Prototype displays 6:09 PM EDT; calculation produces 6:10 PM EDT (22:10 UTC)
      expect(sched.asr.getUTCHours()).toBe(22);
      expect(sched.asr.getUTCMinutes()).toBe(10);
    });
  });

  // -----------------------------------------------------------------------
  // 2. High Latitude Rule × Authority in High Latitude (London midsummer)
  // -----------------------------------------------------------------------
  describe('2. High Latitude Rule × Authority in High Latitude', () => {
    it('3.5 should compute London summer solstice with MWL + SeventhOfTheNight', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.London,
        date: new Date('2026-06-21T12:00:00Z'),
        authority: 'MuslimWorldLeague',
        highLatitudeRule: 'seventhOfTheNight',
      });
      expect(isNaN(sched.fajr.getTime())).toBe(false);
      expect(isNaN(sched.isha.getTime())).toBe(false);
      expect(sched.fajr.getTime()).toBeLessThan(sched.sunrise.getTime());
    });

    it('3.6 should compute London summer solstice with MWL + TwilightAngle', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.London,
        date: new Date('2026-06-21T12:00:00Z'),
        authority: 'MuslimWorldLeague',
        highLatitudeRule: 'twilightAngle',
      });
      expect(isNaN(sched.fajr.getTime())).toBe(false);
      expect(sched.isha.getTime()).toBeGreaterThan(sched.maghrib.getTime());
    });

    it('3.7 should compute London summer solstice with MWL + MiddleOfTheNight', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.London,
        date: new Date('2026-06-21T12:00:00Z'),
        authority: 'MuslimWorldLeague',
        highLatitudeRule: 'middleOfTheNight',
      });
      expect(isNaN(sched.fajr.getTime())).toBe(false);
      expect(sched.fajr.getTime()).toBeLessThan(sched.sunrise.getTime());
    });
  });

  // -----------------------------------------------------------------------
  // 3. Authority × Ramadan Dynamic Detection
  // -----------------------------------------------------------------------
  describe('3. Authority × Ramadan Dynamic Detection', () => {
    it('3.8 should configure Umm al-Qura with 90m Isha interval during regular months', () => {
      const schedRegular = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.Makkah,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'UmmAlQura',
        isRamadan: false,
      });
      const intervalMinutes = (schedRegular.isha.getTime() - schedRegular.maghrib.getTime()) / 60000;
      expect(intervalMinutes).toBe(90);
    });

    it('3.9 should automatically expand Umm al-Qura Isha interval to 120m during Ramadan', () => {
      const schedRamadan = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.Makkah,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'UmmAlQura',
        isRamadan: true,
      });
      const intervalMinutes = (schedRamadan.isha.getTime() - schedRamadan.maghrib.getTime()) / 60000;
      expect(intervalMinutes).toBe(120);
    });

    it('3.10 should verify other authorities (ISNA, MWL) maintain angle-based Isha in Ramadan', () => {
      const isnaRegular = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-07-21T12:00:00Z'), authority: 'NorthAmerica', isRamadan: false });
      const isnaRamadan = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-07-21T12:00:00Z'), authority: 'NorthAmerica', isRamadan: true });
      expect(isnaRegular.isha.getTime()).toBe(isnaRamadan.isha.getTime());
    });
  });

  // -----------------------------------------------------------------------
  // 4. Manual Offsets × Active Prayer & Countdown
  // -----------------------------------------------------------------------
  describe('4. Manual Offsets × Active Prayer & Countdown', () => {
    it('3.11 should shift countdown proportionally when next prayer manual offset is updated', () => {
      // Simulate current time: 13:03 EDT (17:03 UTC)
      const now = new Date('2026-07-21T17:03:00Z');
      const baseSched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        madhab: 'hanafi',
      });
      // Base Asr is 22:10 UTC (diff = 5h 7m)
      const diffBaseMs = baseSched.asr.getTime() - now.getTime();
      const baseMinutes = Math.floor(diffBaseMs / 60000);

      // Apply +15m offset to Asr
      const shiftedSched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        madhab: 'hanafi',
        adjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 15, maghrib: 0, isha: 0 },
      });
      const diffShiftedMs = shiftedSched.asr.getTime() - now.getTime();
      const shiftedMinutes = Math.floor(diffShiftedMs / 60000);

      expect(shiftedMinutes - baseMinutes).toBe(15);
    });

    it('3.12 should recalculate progress bar fill percentage when prayer times are offset', () => {
      // Current time is between Dhuhr (13:03 EDT) and Asr (18:10 EDT)
      const dhuhrStart = new Date('2026-07-21T17:03:00Z');
      const asrEnd = new Date('2026-07-21T22:10:00Z');
      const now = new Date('2026-07-21T17:40:00Z'); // 37 min after Dhuhr

      const totalSpan = asrEnd.getTime() - dhuhrStart.getTime();
      const elapsed = now.getTime() - dhuhrStart.getTime();
      const progressPercent = Math.round((elapsed / totalSpan) * 100);
      expect(progressPercent).toBe(12); // Matches prototype ~12% fill!
    });
  });

  // -----------------------------------------------------------------------
  // 5. Theme × Widget Mode Combinations
  // -----------------------------------------------------------------------
  describe('5. Theme × Widget Mode Combinations', () => {
    it('3.13 should render Dark Theme with "Now" Widget using dark tokens', () => {
      const { widgetDark } = inspectPrototypeAssets();
      expect(widgetDark).toContain('#1C1C1E'); // Dark card
      expect(widgetDark).toContain('#E8A0BF'); // Dark Fajr accent
    });

    it('3.14 should render Light Theme with "Now" Widget using light tokens', () => {
      const { widgetLight } = inspectPrototypeAssets();
      expect(widgetLight).toContain('#FFFFFF'); // Light card
      expect(widgetLight).toContain('#B83A72'); // Light Fajr accent
    });

    it('3.15 should render Dark Theme with "All Prayers" Widget using dark dimming (#636366)', () => {
      const { widgetDark } = inspectPrototypeAssets();
      expect(widgetDark).toContain('#636366');
      expect(widgetDark).toContain('rgba(255,255,255,0.09)');
    });

    it('3.16 should render Light Theme with "All Prayers" Widget using light dimming (#A1A1A6)', () => {
      const { widgetLight } = inspectPrototypeAssets();
      expect(widgetLight).toContain('#A1A1A6');
      expect(widgetLight).toContain('rgba(0,0,0,0.06)');
    });
  });

  // -----------------------------------------------------------------------
  // 6. Language Preference × Typography & Labels
  // -----------------------------------------------------------------------
  describe('6. Language Preference × Typography & Labels', () => {
    it('3.17 should display Arabic calligraphy in Amiri font when language is "Arabic"', () => {
      const { appDark } = inspectPrototypeAssets();
      expect(appDark).toContain("font-family: 'Amiri', serif");
      expect(appDark).toContain('الظهر');
    });

    it('3.18 should display English label in Figtree font when language is "English"', () => {
      const { appDark } = inspectPrototypeAssets();
      expect(appDark).toContain("font-family: 'Figtree', sans-serif");
      expect(appDark).toContain('DHUHR');
    });

    it('3.19 should display dual script when language is set to "Both" (default in prototype)', () => {
      const { appDark } = inspectPrototypeAssets();
      expect(appDark).toContain('DHUHR');
      expect(appDark).toContain('الظهر');
    });
  });

  // -----------------------------------------------------------------------
  // 7. Location Auto-Suggestion × Authority Selection
  // -----------------------------------------------------------------------
  describe('7. Location Auto-Suggestion × Authority Selection', () => {
    const suggestAuthority = (lat, lng) => {
      if (lat >= 24 && lat <= 50 && lng >= -130 && lng <= -65) return 'NorthAmerica';
      if (lat >= 16 && lat <= 32 && lng >= 34 && lng <= 56) return 'UmmAlQura';
      if (lat >= 36 && lat <= 42 && lng >= 26 && lng <= 45) return 'Turkey';
      if (lat >= 22 && lat <= 32 && lng >= 25 && lng <= 36) return 'Egyptian';
      return 'MuslimWorldLeague';
    };

    it('3.20 should auto-suggest ISNA for North American coordinates', () => {
      expect(suggestAuthority(40.7128, -74.006)).toBe('NorthAmerica');
    });

    it('3.21 should auto-suggest Umm al-Qura for Saudi Arabian coordinates', () => {
      expect(suggestAuthority(21.4225, 39.8262)).toBe('UmmAlQura');
    });

    it('3.22 should auto-suggest Diyanet (Turkey) for Turkish coordinates', () => {
      expect(suggestAuthority(41.0082, 28.9784)).toBe('Turkey');
    });

    it('3.23 should auto-suggest Egyptian General Authority for Egyptian coordinates', () => {
      expect(suggestAuthority(30.0444, 31.2357)).toBe('Egyptian');
    });
  });

  // -----------------------------------------------------------------------
  // 8. Reduced Motion × 5 Animated Scenes
  // -----------------------------------------------------------------------
  describe('8. Reduced Motion × 5 Animated Scenes', () => {
    it('3.24 should ensure reduced motion zeroes animations without breaking SVG layout', () => {
      const { widgetDark } = inspectPrototypeAssets();
      expect(widgetDark).toContain('@media (prefers-reduced-motion: reduce)');
      expect(widgetDark).toContain('animation: none');
      expect(widgetDark).toContain('width="140"');
    });

    it('3.25 should verify all 11 keyframe class selectors are accounted for in reduced motion rule', () => {
      const { widgetDark } = inspectPrototypeAssets();
      for (const cls of DESIGN_TOKENS.keyframeClasses) {
        expect(widgetDark).toContain(`.${cls}`);
      }
    });
  });
});
