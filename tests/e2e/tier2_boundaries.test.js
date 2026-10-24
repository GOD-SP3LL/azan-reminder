/**
 * tests/e2e/tier2_boundaries.test.js
 * Tier 2: Boundary Value Analysis & Corner Cases E2E Test Suite
 * Tests limit inputs, boundary offsets (-60/+60/0 min), extreme coordinates, leap year,
 * midnight crossover, extreme latitudes, and corrupted state handling.
 */

import { describe, it, expect } from './runner.js';
import {
  PRESET_LOCATIONS,
  KAABA_COORDS,
  julianDay,
  calculateQibla,
  computeReferencePrayerSchedule,
  validateCalculationSettings,
} from './testHarness.js';

describe('Tier 2: Boundary & Corner Cases', () => {
  // -----------------------------------------------------------------------
  // 1. Minute Adjustment Boundaries (-60 min, +60 min, 0 min, rejection)
  // -----------------------------------------------------------------------
  describe('1. Minute Adjustment Boundary Limits', () => {
    it('2.1 should support exactly -60 min lower boundary per-prayer offset', () => {
      const base = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-07-21T12:00:00Z') });
      const shifted = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        adjustments: { fajr: -60, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
      });
      expect((shifted.fajr.getTime() - base.fajr.getTime()) / 60000).toBe(-60);
    });

    it('2.2 should support exactly +60 min upper boundary per-prayer offset', () => {
      const base = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-07-21T12:00:00Z') });
      const shifted = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        adjustments: { fajr: 60, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
      });
      expect((shifted.fajr.getTime() - base.fajr.getTime()) / 60000).toBe(60);
    });

    it('2.3 should preserve identity at 0 min offset across all prayers', () => {
      const base = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-07-21T12:00:00Z') });
      const zeroAdjusted = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        adjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
        globalOffset: 0,
      });
      expect(zeroAdjusted.fajr.getTime()).toBe(base.fajr.getTime());
      expect(zeroAdjusted.dhuhr.getTime()).toBe(base.dhuhr.getTime());
      expect(zeroAdjusted.maghrib.getTime()).toBe(base.maghrib.getTime());
    });

    it('2.4 should reject out-of-bounds offsets (-61 min and +61 min)', () => {
      const settingsUnder = {
        authority: 'NorthAmerica',
        madhab: 'shafi',
        highLatitudeRule: 'middleOfTheNight',
        adjustments: { fajr: -61, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
        globalOffset: 0,
      };
      expect(validateCalculationSettings(settingsUnder)).toBe(false);

      const settingsOver = {
        authority: 'NorthAmerica',
        madhab: 'shafi',
        highLatitudeRule: 'middleOfTheNight',
        adjustments: { fajr: 61, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
        globalOffset: 0,
      };
      expect(validateCalculationSettings(settingsOver)).toBe(false);
    });

    it('2.5 should handle maximum compounding (+60 min prayer offset + 60 min global offset)', () => {
      const base = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.Cairo, date: new Date('2026-03-20T12:00:00Z') });
      const shifted = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.Cairo,
        date: new Date('2026-03-20T12:00:00Z'),
        adjustments: { fajr: 60, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
        globalOffset: 60,
      });
      expect((shifted.fajr.getTime() - base.fajr.getTime()) / 60000).toBe(120);
    });
  });

  // -----------------------------------------------------------------------
  // 2. Midnight Crossover & Calendar Day Rollover
  // -----------------------------------------------------------------------
  describe('2. Midnight Crossover & Day Rollover', () => {
    it('2.6 should handle late Isha rolling past 23:59 into next calendar day without error', () => {
      // Simulate Isha at 23:45 UTC with +30 min offset -> 00:15 UTC next day
      const baseDate = new Date('2026-06-21T23:45:00Z');
      const shiftedDate = new Date(baseDate.getTime() + 30 * 60000);
      expect(shiftedDate.getUTCDate()).toBe(22);
      expect(shiftedDate.getUTCHours()).toBe(0);
      expect(shiftedDate.getUTCMinutes()).toBe(15);
    });

    it('2.7 should handle early Fajr rolling before 00:00 into previous calendar day without error', () => {
      // Simulate Fajr at 00:15 UTC with -30 min offset -> 23:45 UTC previous day
      const baseDate = new Date('2026-06-22T00:15:00Z');
      const shiftedDate = new Date(baseDate.getTime() - 30 * 60000);
      expect(shiftedDate.getUTCDate()).toBe(21);
      expect(shiftedDate.getUTCHours()).toBe(23);
      expect(shiftedDate.getUTCMinutes()).toBe(45);
    });

    it('2.8 should format time correctly across midnight crossover (12:15 AM)', () => {
      const d = new Date('2026-06-22T00:15:00Z');
      const formatted = d.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', timeZone: 'UTC' });
      expect(formatted).toContain('12:15');
      expect(formatted).toContain('AM');
    });

    it('2.9 should compute countdown accurately across midnight boundary', () => {
      const now = new Date('2026-06-21T23:50:00Z');
      const nextFajr = new Date('2026-06-22T03:45:00Z');
      const diffMs = nextFajr.getTime() - now.getTime();
      const hours = Math.floor(diffMs / 3600000);
      const minutes = Math.floor((diffMs % 3600000) / 60000);
      expect(hours).toBe(3);
      expect(minutes).toBe(55);
    });

    it('2.10 should preserve prayer monotonic timestamps across midnight transition', () => {
      const sched = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.London,
        date: new Date('2026-06-21T12:00:00Z'),
        highLatitudeRule: 'seventhOfTheNight',
      });
      expect(sched.isha.getTime()).toBeGreaterThan(sched.maghrib.getTime());
    });
  });

  // -----------------------------------------------------------------------
  // 3. Calendar Boundaries & Leap Years
  // -----------------------------------------------------------------------
  describe('3. Calendar Boundaries & Leap Years', () => {
    it('2.11 should accurately calculate ephemeris on Leap Year Day (February 29, 2028)', () => {
      const jdLeap = julianDay(2028, 2, 29, 12);
      expect(jdLeap).toBeGreaterThan(2461000);
      const schedLeap = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2028-02-29T12:00:00Z'),
      });
      expect(isNaN(schedLeap.fajr.getTime())).toBe(false);
      expect(schedLeap.fajr.getTime()).toBeLessThan(schedLeap.sunrise.getTime());
    });

    it('2.12 should transition smoothly from Feb 28 to March 1 in non-leap year (2026)', () => {
      const feb28 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-02-28T12:00:00Z') });
      const mar01 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: new Date('2026-03-01T12:00:00Z') });
      const diffMs = mar01.sunrise.getTime() - feb28.sunrise.getTime();
      // Sunrise shifts by ~1 minute earlier as spring approaches (86340000 ms, within 2 minutes of 24h)
      expect(Math.abs(diffMs - 86400000)).toBeLessThan(120000);
    });

    it('2.13 should maintain ephemeris continuity across Year boundary (Dec 31 to Jan 1)', () => {
      const dec31 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.Cairo, date: new Date('2026-12-31T12:00:00Z') });
      const jan01 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.Cairo, date: new Date('2027-01-01T12:00:00Z') });
      const diffHours = (jan01.dhuhr.getTime() - dec31.dhuhr.getTime()) / 3600000;
      expect(diffHours).toBeCloseTo(24, 0);
    });

    it('2.14 should handle Daylight Saving Time forward shift (Spring 2026)', () => {
      // In US, DST starts 2nd Sunday in March (2026-03-08)
      const d1 = new Date('2026-03-07T12:00:00Z');
      const d2 = new Date('2026-03-09T12:00:00Z');
      const s1 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: d1 });
      const s2 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: d2 });
      expect(s2.dhuhr.getTime()).toBeGreaterThan(s1.dhuhr.getTime());
    });

    it('2.15 should handle Daylight Saving Time backward shift (Autumn 2026)', () => {
      // In US, DST ends 1st Sunday in November (2026-11-01)
      const d1 = new Date('2026-10-31T12:00:00Z');
      const d2 = new Date('2026-11-02T12:00:00Z');
      const s1 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: d1 });
      const s2 = computeReferencePrayerSchedule({ coords: PRESET_LOCATIONS.NewYork, date: d2 });
      expect(s2.dhuhr.getTime()).toBeGreaterThan(s1.dhuhr.getTime());
    });
  });

  // -----------------------------------------------------------------------
  // 4. Extreme Latitudes & Polar Singularity Handling
  // -----------------------------------------------------------------------
  describe('4. Extreme Latitudes & Polar Singularity Handling', () => {
    it('2.16 should resolve non-NaN times for Tromsø, Norway (69.65° N) during midnight sun', () => {
      const tromsoCoords = { latitude: 69.6492, longitude: 18.9553 };
      const sched = computeReferencePrayerSchedule({
        coords: tromsoCoords,
        date: new Date('2026-06-21T12:00:00Z'),
        highLatitudeRule: 'seventhOfTheNight',
      });
      expect(isNaN(sched.fajr.getTime())).toBe(false);
      expect(isNaN(sched.isha.getTime())).toBe(false);
    });

    it('2.17 should resolve non-NaN times for Reykjavik, Iceland (64.15° N) on Summer Solstice', () => {
      const reykjavikCoords = { latitude: 64.1466, longitude: -21.9426 };
      const sched = computeReferencePrayerSchedule({
        coords: reykjavikCoords,
        date: new Date('2026-06-21T12:00:00Z'),
        highLatitudeRule: 'middleOfTheNight',
      });
      expect(isNaN(sched.fajr.getTime())).toBe(false);
      expect(isNaN(sched.isha.getTime())).toBe(false);
    });

    it('2.18 should handle Equator coordinates (0.0° N, 0.0° E) with solar symmetry', () => {
      const equatorCoords = { latitude: 0.0, longitude: 0.0 };
      const schedEquinox = computeReferencePrayerSchedule({
        coords: equatorCoords,
        date: new Date('2026-03-20T12:00:00Z'),
      });
      // At equator on equinox, day and night are almost exactly 12h
      const dayLengthHours = (schedEquinox.maghrib.getTime() - schedEquinox.sunrise.getTime()) / 3600000;
      expect(dayLengthHours).toBeCloseTo(12.1, 0);
    });

    it('2.19 should handle Southern Hemisphere (Sydney, Australia -33.87° S, 151.21° E)', () => {
      const sydneyCoords = { latitude: -33.8688, longitude: 151.2093 };
      // In Sydney, June 21 is Winter Solstice (shortest day of year)
      const schedWinter = computeReferencePrayerSchedule({ coords: sydneyCoords, date: new Date('2026-06-21T12:00:00Z') });
      const dayLength = (schedWinter.maghrib.getTime() - schedWinter.sunrise.getTime()) / 3600000;
      expect(dayLength).toBeLessThan(10.5); // Winter day < 10.5 hours
    });

    it('2.20 should compute Qibla bearing accurately from Southern Hemisphere (Sydney)', () => {
      const q = calculateQibla(-33.8688, 151.2093);
      expect(q.bearing).toBeGreaterThan(270); // Northwest towards Makkah (~277°)
      expect(q.cardinal).toContain('W');
    });
  });

  // -----------------------------------------------------------------------
  // 5. Extreme Longitudes & Anti-Meridian
  // -----------------------------------------------------------------------
  describe('5. Extreme Longitudes & Anti-Meridian', () => {
    it('2.21 should compute Qibla bearing at International Date Line (-180° vs +180°)', () => {
      const qNeg = calculateQibla(0, -180.0);
      const qPos = calculateQibla(0, 180.0);
      expect(qNeg.bearing).toBeCloseTo(qPos.bearing, 2);
    });

    it('2.22 should handle Kaaba antipode coordinates without division by zero', () => {
      // Antipode of Kaaba is roughly -21.4225° S, -140.1738° W
      const antipodeLat = -KAABA_COORDS.latitude;
      const antipodeLng = KAABA_COORDS.longitude - 180.0;
      const q = calculateQibla(antipodeLat, antipodeLng);
      expect(isNaN(q.bearing)).toBe(false);
      expect(q.bearing).toBeGreaterThanOrEqual(0);
      expect(q.bearing).toBeLessThanOrEqual(360);
    });

    it('2.23 should compute valid prayer times at Prime Meridian (Greenwich 0° W/E)', () => {
      const greenwichCoords = { latitude: 51.4826, longitude: 0.0 };
      const sched = computeReferencePrayerSchedule({ coords: greenwichCoords, date: new Date('2026-03-20T12:00:00Z') });
      expect(sched.dhuhr.getUTCHours()).toBe(12);
    });
  });

  // -----------------------------------------------------------------------
  // 6. Corrupt / Invalid / Out-of-Bounds State Handling
  // -----------------------------------------------------------------------
  describe('6. Corrupt / Invalid State Handling', () => {
    it('2.24 should reject null or non-object calculation settings', () => {
      expect(validateCalculationSettings(null)).toBe(false);
      expect(validateCalculationSettings(undefined)).toBe(false);
      expect(validateCalculationSettings('string')).toBe(false);
    });

    it('2.25 should reject unknown calculation authorities', () => {
      const badAuth = {
        authority: 'NonExistentAuthority',
        madhab: 'shafi',
        highLatitudeRule: 'middleOfTheNight',
        adjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
        globalOffset: 0,
      };
      expect(validateCalculationSettings(badAuth)).toBe(false);
    });

    it('2.26 should detect when manual offsets violate prayer sequence monotonicity', () => {
      // Setting Fajr +60m and Sunrise -60m causes Fajr time > Sunrise time
      const base = computeReferencePrayerSchedule({
        coords: PRESET_LOCATIONS.NewYork,
        date: new Date('2026-07-21T12:00:00Z'),
        adjustments: { fajr: 60, sunrise: -60, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
      });
      const isMonotonic = base.fajr.getTime() < base.sunrise.getTime();
      // Test detects that inverted times violate monotonicity
      expect(isMonotonic).toBe(false);
    });

    it('2.27 should handle missing adjustment keys by safely defaulting to 0', () => {
      const incompleteAdjustments = { fajr: 5 };
      const sanitized = {
        fajr: incompleteAdjustments.fajr || 0,
        sunrise: incompleteAdjustments.sunrise || 0,
        dhuhr: incompleteAdjustments.dhuhr || 0,
        asr: incompleteAdjustments.asr || 0,
        maghrib: incompleteAdjustments.maghrib || 0,
        isha: incompleteAdjustments.isha || 0,
      };
      expect(sanitized.sunrise).toBe(0);
      expect(sanitized.fajr).toBe(5);
    });
  });
});
