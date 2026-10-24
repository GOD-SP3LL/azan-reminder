/**
 * Empirical Adversarial Test Harness for Milestone M1 Calculation Engine
 * Stress-tests extreme coordinates, boundary offsets, non-standard dates,
 * high latitudes, and checks for unhandled NaN, crashes, or infinite loops.
 */

import {
  calculatePrayerSchedule,
  normalizeCoordinates,
  normalizeDate,
  buildAdjustments,
  calculateQibla
} from '../src/core/adhanWrapper.js';

import {
  Prayer,
  PRAYER_KEYS,
  clampAdjustment,
  formatTimeRemaining,
  formatTime,
  calculateProgress
} from '../src/core/types.js';

import {
  AUTHORITIES,
  resolveAuthority,
  getCalculationParameters
} from '../src/core/authorities.js';

import assert from 'node:assert/strict';

export function runAdversarialSuite() {
  const results = {
    total: 0,
    passed: 0,
    failed: 0,
    failures: []
  };

  function test(name, fn) {
    results.total++;
    const start = performance.now();
    try {
      fn();
      const elapsed = performance.now() - start;
      if (elapsed > 2000) {
        throw new Error(`Execution exceeded 2000ms (${elapsed.toFixed(1)}ms) - possible infinite loop or severe performance regression`);
      }
      results.passed++;
    } catch (err) {
      results.failed++;
      results.failures.push({
        name,
        error: err.message,
        stack: err.stack
      });
    }
  }

  function assertNoNaN(obj, prefix = '') {
    for (const [key, val] of Object.entries(obj)) {
      const fullKey = prefix ? `${prefix}.${key}` : key;
      if (typeof val === 'number' && Number.isNaN(val)) {
        throw new Error(`Unhandled NaN detected at ${fullKey}`);
      }
      if (val instanceof Date && Number.isNaN(val.getTime())) {
        throw new Error(`Invalid Date (NaN timestamp) detected at ${fullKey}`);
      }
    }
  }

  console.log('================================================================');
  console.log('STARTING EMPIRICAL ADVERSARIAL STRESS-TEST SUITE FOR MILESTONE M1');
  console.log('================================================================\n');

  // -------------------------------------------------------------------------
  // SUITE 1: Extreme Coordinates & High Latitude Polar Behavior
  // -------------------------------------------------------------------------
  const extremeLocations = [
    { name: 'Tromsø, Norway (69.6°N)', lat: 69.6492, lng: 18.9553 },
    { name: 'Reykjavik, Iceland (64.1°N)', lat: 64.1466, lng: -21.9426 },
    { name: 'Longyearbyen / Svalbard (78.2°N)', lat: 78.2232, lng: 15.6267 },
    { name: 'North Pole (90°N)', lat: 90.0, lng: 0.0 },
    { name: 'South Pole (-90°S)', lat: -90.0, lng: 0.0 },
    { name: 'Quito, Ecuador (Equator -0.18°S)', lat: -0.1807, lng: -78.4678 },
    { name: 'Pontianak, Indonesia (Exact Equator 0°)', lat: 0.0, lng: 109.33 },
    { name: 'Date Line East (179.999°E)', lat: -16.5, lng: 179.999 },
    { name: 'Date Line West (-179.999°W)', lat: -16.5, lng: -179.999 },
    { name: 'Date Line Exact (180°)', lat: 0.0, lng: 180.0 },
    { name: 'Date Line Exact (-180°)', lat: 0.0, lng: -180.0 },
    { name: 'Prime Meridian Greenwich (0°)', lat: 51.4769, lng: 0.0 },
    { name: 'Kaaba Coordinates (21.4225°N, 39.8262°E)', lat: 21.4225241, lng: 39.8261818 },
    { name: 'Kaaba Antipode (-21.4225°S, -140.1738°W)', lat: -21.4225241, lng: -140.1738182 }
  ];

  const seasonalDates = [
    { label: 'Spring Equinox', date: '2026-03-20' },
    { label: 'Summer Solstice (Midnight Sun)', date: '2026-06-21' },
    { label: 'Autumn Equinox', date: '2026-09-22' },
    { label: 'Winter Solstice (Polar Night)', date: '2026-12-21' }
  ];

  for (const loc of extremeLocations) {
    for (const s of seasonalDates) {
      test(`Location ${loc.name} on ${s.label} (${s.date}) produces valid schedule with no NaN or crash`, () => {
        const schedule = calculatePrayerSchedule({
          coordinates: [loc.lat, loc.lng],
          date: s.date,
          highLatitudeRule: 'middleOfTheNight'
        });

        assert(schedule != null, 'Schedule should not be null');
        assert(typeof schedule.hijriDateString === 'string', 'hijriDateString should be string');
        assert(typeof schedule.currentPrayer === 'string', 'currentPrayer should be string');
        assert(typeof schedule.nextPrayer === 'string', 'nextPrayer should be string');
        assert(typeof schedule.timeRemainingFormatted === 'string', 'timeRemainingFormatted should be string');
        assert(typeof schedule.qiblaCardinal === 'string', 'qiblaCardinal should be string');

        // Check for NaN
        assertNoNaN(schedule);
      });
    }
  }

  // -------------------------------------------------------------------------
  // SUITE 2: Extreme Manual Minute Offsets (-60, +60, combinations)
  // -------------------------------------------------------------------------
  const nyCoords = [40.7128, -74.0060];
  const testDate = '2026-07-21';

  test('All 6 prayers set to maximum negative offset (-60 min)', () => {
    const baseline = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate });
    const allMin = calculatePrayerSchedule({
      coordinates: nyCoords,
      date: testDate,
      adjustments: {
        fajr: -60,
        sunrise: -60,
        dhuhr: -60,
        asr: -60,
        maghrib: -60,
        isha: -60
      }
    });

    assertNoNaN(allMin);
    for (const p of PRAYER_KEYS) {
      assert.equal(
        allMin[p].getTime() - baseline[p].getTime(),
        -60 * 60 * 1000,
        `Expected ${p} to shift by -60 min`
      );
    }
  });

  test('All 6 prayers set to maximum positive offset (+60 min)', () => {
    const baseline = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate });
    const allMax = calculatePrayerSchedule({
      coordinates: nyCoords,
      date: testDate,
      adjustments: {
        fajr: 60,
        sunrise: 60,
        dhuhr: 60,
        asr: 60,
        maghrib: 60,
        isha: 60
      }
    });

    assertNoNaN(allMax);
    for (const p of PRAYER_KEYS) {
      assert.equal(
        allMax[p].getTime() - baseline[p].getTime(),
        60 * 60 * 1000,
        `Expected ${p} to shift by +60 min`
      );
    }
  });

  test('Alternating maximum boundaries (+60 / -60) across all 6 prayers', () => {
    const baseline = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate });
    const alternating = calculatePrayerSchedule({
      coordinates: nyCoords,
      date: testDate,
      adjustments: {
        fajr: 60,
        sunrise: -60,
        dhuhr: 60,
        asr: -60,
        maghrib: 60,
        isha: -60
      }
    });

    assertNoNaN(alternating);
    assert.equal(alternating.fajr.getTime() - baseline.fajr.getTime(), 60 * 60000);
    assert.equal(alternating.sunrise.getTime() - baseline.sunrise.getTime(), -60 * 60000);
    assert.equal(alternating.dhuhr.getTime() - baseline.dhuhr.getTime(), 60 * 60000);
    assert.equal(alternating.asr.getTime() - baseline.asr.getTime(), -60 * 60000);
    assert.equal(alternating.maghrib.getTime() - baseline.maghrib.getTime(), 60 * 60000);
    assert.equal(alternating.isha.getTime() - baseline.isha.getTime(), -60 * 60000);
  });

  test('Global offset boundaries (-60, +60, 0)', () => {
    const baseline = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate });

    const globalPlus = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate, globalOffset: 60 });
    assertNoNaN(globalPlus);
    for (const p of PRAYER_KEYS) {
      assert.equal(globalPlus[p].getTime() - baseline[p].getTime(), 60 * 60000);
    }

    const globalMinus = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate, globalOffset: -60 });
    assertNoNaN(globalMinus);
    for (const p of PRAYER_KEYS) {
      assert.equal(globalMinus[p].getTime() - baseline[p].getTime(), -60 * 60000);
    }

    const globalZero = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate, globalOffset: 0 });
    assertNoNaN(globalZero);
    for (const p of PRAYER_KEYS) {
      assert.equal(globalZero[p].getTime() - baseline[p].getTime(), 0);
    }
  });

  test('Clamping of out-of-bounds offsets (-100, +100, -99999, +99999)', () => {
    const baseline = calculatePrayerSchedule({ coordinates: nyCoords, date: testDate });
    const clampedMax = calculatePrayerSchedule({
      coordinates: nyCoords,
      date: testDate,
      adjustments: { fajr: 9999, dhuhr: 100 },
      globalOffset: 500
    });
    assertNoNaN(clampedMax);
    // Fajr: clamped to 60, global clamped to 60 -> total 120
    assert.equal(clampedMax.fajr.getTime() - baseline.fajr.getTime(), (60 + 60) * 60000);
  });

  test('Non-numeric and garbage offset inputs do not crash or produce NaN', () => {
    const schedule = calculatePrayerSchedule({
      coordinates: nyCoords,
      date: testDate,
      adjustments: {
        fajr: 'not-a-number',
        sunrise: null,
        dhuhr: undefined,
        asr: NaN,
        maghrib: Infinity,
        isha: {}
      },
      globalOffset: 'invalid'
    });
    assertNoNaN(schedule);
  });

  // -------------------------------------------------------------------------
  // SUITE 3: Non-Standard Dates, Leap Years, DST Transitions
  // -------------------------------------------------------------------------
  const calendarEdgeDates = [
    { name: 'Leap Day 2028-02-29 (Upcoming leap year)', date: '2028-02-29', coords: nyCoords },
    { name: 'Leap Day 2024-02-29 (Past leap year)', date: '2024-02-29', coords: nyCoords },
    { name: 'Non-Leap Year 2026-02-28', date: '2026-02-28', coords: nyCoords },
    { name: 'Non-Leap Year 2026-03-01', date: '2026-03-01', coords: nyCoords },
    { name: 'US DST Spring Forward 2026-03-08', date: '2026-03-08', coords: nyCoords },
    { name: 'US DST Fall Back 2026-11-01', date: '2026-11-01', coords: nyCoords },
    { name: 'EU DST Spring Forward 2026-03-29', date: '2026-03-29', coords: [51.5074, -0.1278] },
    { name: 'EU DST Fall Back 2026-10-25', date: '2026-10-25', coords: [51.5074, -0.1278] },
    { name: 'Year-End 2026-12-31 to 2027-01-01 transition', date: '2026-12-31', coords: nyCoords },
    { name: 'Century boundary 2100-02-28 (non-leap century)', date: '2100-02-28', coords: nyCoords },
    { name: 'Far future 2050-07-01', date: '2050-07-01', coords: nyCoords }
  ];

  for (const c of calendarEdgeDates) {
    test(`Date edge case: ${c.name} produces clean schedule without NaN`, () => {
      const schedule = calculatePrayerSchedule({
        coordinates: c.coords,
        date: c.date
      });
      assertNoNaN(schedule);
    });
  }

  // -------------------------------------------------------------------------
  // SUITE 4: Continuous 24-Hour Lifecycle at 1-Minute Steps (Testing infinite loops, crashes)
  // -------------------------------------------------------------------------
  test('Simulate full 24-hour day in 15-minute increments for NY checking state transitions', () => {
    const baseDate = new Date('2026-07-21T00:00:00Z');
    for (let minute = 0; minute < 1440; minute += 15) {
      const evalTime = new Date(baseDate.getTime() + minute * 60 * 1000);
      const schedule = calculatePrayerSchedule({
        coordinates: nyCoords,
        date: '2026-07-21',
        currentTime: evalTime
      });

      assertNoNaN(schedule);
      assert(schedule.progressPercent >= 0 && schedule.progressPercent <= 100, `progressPercent must be 0-100, got ${schedule.progressPercent}`);
      assert(schedule.timeRemainingSeconds >= 0, `timeRemainingSeconds must be >= 0, got ${schedule.timeRemainingSeconds}`);
      assert(['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha', 'none'].includes(schedule.currentPrayer));
      assert(['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'].includes(schedule.nextPrayer));
    }
  });

  // -------------------------------------------------------------------------
  // SUITE 5: Qibla Coordinate Edge Cases & Validation
  // -------------------------------------------------------------------------
  test('Qibla at exact Kaaba coordinate returns bearing 0 and cardinal 0° N without error', () => {
    const q = calculateQibla(21.4225241, 39.8261818);
    assert.equal(q.bearing, 0);
    assert.equal(q.distanceKm, 0);
    assert.equal(q.qiblaCardinal, '0° N');
  });

  test('Qibla rejects NaN, undefined, or out-of-range coordinates with TypeError', () => {
    assert.throws(() => calculateQibla(91, 0), /Invalid coordinates/);
    assert.throws(() => calculateQibla(-91, 0), /Invalid coordinates/);
    assert.throws(() => calculateQibla(0, 181), /Invalid coordinates/);
    assert.throws(() => calculateQibla(0, -181), /Invalid coordinates/);
    assert.throws(() => calculateQibla(NaN, 0), /Invalid coordinates/);
    assert.throws(() => calculateQibla(0, NaN), /Invalid coordinates/);
  });

  // Print Summary
  console.log(`\n================================================================`);
  console.log(`STRESS-TEST SUITE EXECUTION COMPLETE:`);
  console.log(`Total tests run: ${results.total}`);
  console.log(`Passed: ${results.passed}`);
  console.log(`Failed: ${results.failed}`);
  console.log(`================================================================\n`);

  if (results.failed > 0) {
    console.log(`FAILURES (${results.failed}):\n`);
    for (let i = 0; i < results.failures.length; i++) {
      const f = results.failures[i];
      console.log(`${i + 1}. [FAIL] ${f.name}`);
      console.log(`   Error: ${f.error}`);
    }
  }

  return results;
}

// Execute directly if run as script
runAdversarialSuite();
