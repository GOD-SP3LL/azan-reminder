/**
 * Unit Tests: Services Layer (Location, Hijri Calendar, and Audio Preview)
 * Validates preset locations, geocoding search, authority suggestions,
 * lunar date formatting, Ramadan detection, and audio synthesizer lifecycle.
 */

import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

import {
  PRESET_LOCATIONS,
  PRESET_LOCATIONS_LIST,
  formatCoordinates,
  searchLocations,
  suggestAuthority
} from '../../src/services/locationService.js';

import {
  formatHijriDate,
  formatGregorianDate,
  isRamadan,
  getHijriDate,
  HIJRI_MONTHS
} from '../../src/services/hijriService.js';

import {
  getAvailableSounds,
  playAdhanPreview,
  stopAdhanPreview,
  isPlaying,
  getCurrentPlayingSoundId
} from '../../src/services/audioService.js';

describe('Services Layer - Unit Tests', () => {
  // -------------------------------------------------------------------------
  // 1. Location Service Tests
  // -------------------------------------------------------------------------
  describe('1. Location Service', () => {
    it('verifies PRESET_LOCATIONS contains all 5 required cities with correct metadata', () => {
      const { NewYork, Makkah, Istanbul, London, Cairo } = PRESET_LOCATIONS;

      // New York
      assert.equal(NewYork.city, 'New York');
      assert.equal(NewYork.latitude, 40.7128);
      assert.equal(NewYork.longitude, -74.0060);
      assert.equal(NewYork.timezone, 'America/New_York');
      assert.equal(NewYork.authority, 'NorthAmerica');

      // Makkah
      assert.equal(Makkah.city, 'Makkah');
      assert.equal(Makkah.latitude, 21.4225);
      assert.equal(Makkah.longitude, 39.8262);
      assert.equal(Makkah.timezone, 'Asia/Riyadh');
      assert.equal(Makkah.authority, 'UmmAlQura');

      // Istanbul
      assert.equal(Istanbul.city, 'Istanbul');
      assert.equal(Istanbul.latitude, 41.0082);
      assert.equal(Istanbul.longitude, 28.9784);
      assert.equal(Istanbul.timezone, 'Europe/Istanbul');
      assert.equal(Istanbul.authority, 'Turkey');

      // London
      assert.equal(London.city, 'London');
      assert.equal(London.latitude, 51.5074);
      assert.equal(London.longitude, -0.1278);
      assert.equal(London.timezone, 'Europe/London');
      assert.equal(London.authority, 'MuslimWorldLeague');

      // Cairo
      assert.equal(Cairo.city, 'Cairo');
      assert.equal(Cairo.latitude, 30.0444);
      assert.equal(Cairo.longitude, 31.2357);
      assert.equal(Cairo.timezone, 'Africa/Cairo');
      assert.equal(Cairo.authority, 'Egyptian');
    });

    it('verifies PRESET_LOCATIONS_LIST exports array of 5 presets', () => {
      assert.equal(Array.isArray(PRESET_LOCATIONS_LIST), true);
      assert.equal(PRESET_LOCATIONS_LIST.length, 5);
    });

    it('formats coordinates accurately into degree and cardinal format', () => {
      // New York (N, W)
      assert.equal(formatCoordinates(40.7128, -74.0060), '40.71° N, 74.01° W');
      // Makkah (N, E)
      assert.equal(formatCoordinates(21.4225, 39.8262), '21.42° N, 39.83° E');
      // Sydney (S, E)
      assert.equal(formatCoordinates(-33.8688, 151.2093), '33.87° S, 151.21° E');
      // Object input format
      assert.equal(formatCoordinates({ latitude: 51.5074, longitude: -0.1278 }), '51.51° N, 0.13° W');
      // Invalid input returns empty string
      assert.equal(formatCoordinates(NaN, NaN), '');
      assert.equal(formatCoordinates(null, null), '');
    });

    it('auto-suggests authority based on regional coordinates bounding boxes', () => {
      // North America (New York)
      assert.equal(suggestAuthority(40.7128, -74.0060), 'NorthAmerica');
      // Saudi Arabia (Makkah)
      assert.equal(suggestAuthority(21.4225, 39.8262), 'UmmAlQura');
      // Turkey (Istanbul)
      assert.equal(suggestAuthority(41.0082, 28.9784), 'Turkey');
      // Egypt (Cairo)
      assert.equal(suggestAuthority(30.0444, 31.2357), 'Egyptian');
      // Pakistan (Karachi)
      assert.equal(suggestAuthority(24.8607, 67.0011), 'Karachi');
      // International fallback (e.g. London / Tokyo / Sydney)
      assert.equal(suggestAuthority(51.5074, -0.1278), 'MuslimWorldLeague');
    });

    it('searches locations by city, country, or coordinate strings', () => {
      // Empty query returns presets
      const defaultResults = searchLocations('');
      assert.equal(defaultResults.length, 5);

      // Search by city
      const londonResults = searchLocations('london');
      assert.equal(londonResults.some(r => r.city === 'London'), true);

      // Search by country
      const turkeyResults = searchLocations('turkey');
      assert.equal(turkeyResults.some(r => r.country === 'Turkey'), true);

      // Search by coordinate pattern "40.71, -74.01"
      const coordResults = searchLocations('40.71, -74.01');
      assert.equal(coordResults[0].id, 'custom-coords');
      assert.equal(coordResults[0].latitude, 40.71);
      assert.equal(coordResults[0].longitude, -74.01);
      assert.equal(coordResults[0].authority, 'NorthAmerica');
    });
  });

  // -------------------------------------------------------------------------
  // 2. Hijri Calendar Service Tests
  // -------------------------------------------------------------------------
  describe('2. Hijri Calendar Service', () => {
    const testDate = new Date('2026-07-21T12:00:00Z');

    it('formats standardized Hijri date with suffix H', () => {
      const hijriStr = formatHijriDate(testDate);
      assert.equal(typeof hijriStr, 'string');
      assert.equal(hijriStr.endsWith('H'), true);
      assert.equal(hijriStr.includes('Safar'), true);
      assert.equal(hijriStr.includes('1448'), true);
    });

    it('formats Gregorian date string', () => {
      const gregStr = formatGregorianDate(testDate);
      assert.equal(gregStr, 'Tuesday, July 21, 2026');
    });

    it('detects Ramadan accurately across calendar months', () => {
      // 2026-02-25 is within Ramadan 1447H
      const ramadanDate = new Date('2026-02-25T12:00:00Z');
      assert.equal(isRamadan(ramadanDate), true);

      // 2026-07-21 is in Safar 1448H (not Ramadan)
      assert.equal(isRamadan(testDate), false);
    });

    it('returns comprehensive Hijri metadata via getHijriDate', () => {
      const meta = getHijriDate(testDate);
      assert.equal(meta.monthName, 'Safar');
      assert.equal(meta.monthNameAr, 'صفر');
      assert.equal(meta.year, 1448);
      assert.equal(meta.isRamadan, false);
      assert.equal(meta.gregorianFormatted, 'Tuesday, July 21, 2026');
    });

    it('exports all 12 Islamic lunar months in HIJRI_MONTHS', () => {
      assert.equal(HIJRI_MONTHS.length, 12);
      assert.equal(HIJRI_MONTHS[0].en, 'Muharram');
      assert.equal(HIJRI_MONTHS[8].en, 'Ramadan');
      assert.equal(HIJRI_MONTHS[11].en, 'Dhu al-Hijjah');
    });
  });

  // -------------------------------------------------------------------------
  // 3. Audio Preview Service Tests
  // -------------------------------------------------------------------------
  describe('3. Audio Preview Service', () => {
    it('returns 4 available adhan sound options', () => {
      const sounds = getAvailableSounds();
      assert.equal(Array.isArray(sounds), true);
      assert.equal(sounds.length, 4);

      const ids = sounds.map(s => s.id);
      assert.deepEqual(ids, ['makkah', 'madinah', 'alaqsa', 'egypt']);
    });

    it('manages playback state correctly in simulated/headless environment', async () => {
      assert.equal(isPlaying(), false);
      assert.equal(getCurrentPlayingSoundId(), null);

      let completed = false;
      const started = playAdhanPreview('makkah', () => {
        completed = true;
      });

      assert.equal(started, true);
      assert.equal(isPlaying(), true);
      assert.equal(getCurrentPlayingSoundId(), 'makkah');

      // Stop prematurely
      stopAdhanPreview();
      assert.equal(isPlaying(), false);
      assert.equal(getCurrentPlayingSoundId(), null);
    });

    it('triggers completion callback when playback naturally finishes', async () => {
      let callbackFired = false;

      playAdhanPreview('madinah', () => {
        callbackFired = true;
      });

      assert.equal(isPlaying(), true);

      // Wait for completion timer (capped at ~300ms in headless test mode)
      await new Promise(resolve => setTimeout(resolve, 350));

      assert.equal(callbackFired, true);
      assert.equal(isPlaying(), false);
    });
  });
});
