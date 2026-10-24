/**
 * Unit Tests: 20 Official Reference Ephemeris Benchmarks & Astronomical Calculation Engine
 * Validates New York, Makkah, London, and Cairo across 5 key seasonal benchmark dates.
 */

import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

import {
  calculatePrayerSchedule,
  normalizeCoordinates,
  normalizeDate,
  Coordinates,
  PrayerTimes,
  CalculationMethod,
  Madhab,
  HighLatitudeRule,
  PolarCircleResolution
} from '../../src/core/adhanWrapper.js';

import {
  AUTHORITIES,
  AUTHORITY_METADATA,
  resolveAuthority,
  getCalculationParameters
} from '../../src/core/authorities.js';

import {
  Prayer,
  PRAYER_NAMES,
  PRAYER_COLORS,
  formatTime,
  formatHijriDate,
  formatTimeRemaining,
  calculateProgress
} from '../../src/core/types.js';

function format24h(date, timeZone) {
  return date.toLocaleTimeString('en-GB', {
    timeZone,
    hour12: false,
    hour: '2-digit',
    minute: '2-digit'
  });
}

describe('Astronomical Calculation Engine - 20 Reference Ephemeris Benchmarks', () => {
  const BENCHMARKS = [
    // City 1: New York (ISNA / NorthAmerica)
    {
      city: 'New York',
      lat: 40.7128,
      lng: -74.0060,
      tz: 'America/New_York',
      authority: 'NorthAmerica',
      date: '2026-03-20',
      season: 'Spring Equinox',
      expected: { fajr: '05:44', sunrise: '06:59', dhuhr: '13:04', asrStd: '16:30', asrHanafi: '17:21', maghrib: '19:08', isha: '20:24' }
    },
    {
      city: 'New York',
      lat: 40.7128,
      lng: -74.0060,
      tz: 'America/New_York',
      authority: 'NorthAmerica',
      date: '2026-06-21',
      season: 'Summer Solstice',
      expected: { fajr: '03:45', sunrise: '05:25', dhuhr: '12:59', asrStd: '16:58', asrHanafi: '18:12', maghrib: '20:31', isha: '22:11' }
    },
    {
      city: 'New York',
      lat: 40.7128,
      lng: -74.0060,
      tz: 'America/New_York',
      authority: 'NorthAmerica',
      date: '2026-09-22',
      season: 'Autumn Equinox',
      expected: { fajr: '05:28', sunrise: '06:44', dhuhr: '12:50', asrStd: '16:13', asrHanafi: '17:05', maghrib: '18:53', isha: '20:08' }
    },
    {
      city: 'New York',
      lat: 40.7128,
      lng: -74.0060,
      tz: 'America/New_York',
      authority: 'NorthAmerica',
      date: '2026-12-21',
      season: 'Winter Solstice',
      expected: { fajr: '05:54', sunrise: '07:17', dhuhr: '11:55', asrStd: '14:14', asrHanafi: '14:51', maghrib: '16:32', isha: '17:54' }
    },
    {
      city: 'New York',
      lat: 40.7128,
      lng: -74.0060,
      tz: 'America/New_York',
      authority: 'NorthAmerica',
      date: '2026-07-21',
      season: 'Prototype Date',
      expected: { fajr: '04:10', sunrise: '05:43', dhuhr: '13:03', asrStd: '16:59', asrHanafi: '18:10', maghrib: '20:22', isha: '21:55' }
    },

    // City 2: Makkah (Umm al-Qura)
    {
      city: 'Makkah',
      lat: 21.4225,
      lng: 39.8262,
      tz: 'Asia/Riyadh',
      authority: 'UmmAlQura',
      date: '2026-03-20',
      season: 'Spring Equinox',
      expected: { fajr: '05:09', sunrise: '06:25', dhuhr: '12:28', asrStd: '15:53', asrHanafi: '16:50', maghrib: '18:32', isha: '20:02' }
    },
    {
      city: 'Makkah',
      lat: 21.4225,
      lng: 39.8262,
      tz: 'Asia/Riyadh',
      authority: 'UmmAlQura',
      date: '2026-06-21',
      season: 'Summer Solstice',
      expected: { fajr: '04:11', sunrise: '05:39', dhuhr: '12:22', asrStd: '15:42', asrHanafi: '17:02', maghrib: '19:06', isha: '20:36' }
    },
    {
      city: 'Makkah',
      lat: 21.4225,
      lng: 39.8262,
      tz: 'Asia/Riyadh',
      authority: 'UmmAlQura',
      date: '2026-09-22',
      season: 'Autumn Equinox',
      expected: { fajr: '04:53', sunrise: '06:09', dhuhr: '12:13', asrStd: '15:38', asrHanafi: '16:35', maghrib: '18:17', isha: '19:47' }
    },
    {
      city: 'Makkah',
      lat: 21.4225,
      lng: 39.8262,
      tz: 'Asia/Riyadh',
      authority: 'UmmAlQura',
      date: '2026-12-21',
      season: 'Winter Solstice',
      expected: { fajr: '05:32', sunrise: '06:54', dhuhr: '12:19', asrStd: '15:23', asrHanafi: '16:08', maghrib: '17:44', isha: '19:14' }
    },
    {
      city: 'Makkah',
      lat: 21.4225,
      lng: 39.8262,
      tz: 'Asia/Riyadh',
      authority: 'UmmAlQura',
      date: '2026-07-21',
      season: 'Prototype Date',
      expected: { fajr: '04:24', sunrise: '05:50', dhuhr: '12:27', asrStd: '15:43', asrHanafi: '17:02', maghrib: '19:05', isha: '20:35' }
    },

    // City 3: London (MWL + SeventhOfTheNight)
    {
      city: 'London',
      lat: 51.5074,
      lng: -0.1278,
      tz: 'Europe/London',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight',
      date: '2026-03-20',
      season: 'Spring Equinox',
      expected: { fajr: '04:22', sunrise: '06:03', dhuhr: '12:09', asrStd: '15:27', asrHanafi: '16:16', maghrib: '18:14', isha: '19:55' }
    },
    {
      city: 'London',
      lat: 51.5074,
      lng: -0.1278,
      tz: 'Europe/London',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight',
      date: '2026-06-21',
      season: 'Summer Solstice',
      expected: { fajr: '03:40', sunrise: '04:43', dhuhr: '13:03', asrStd: '17:25', asrHanafi: '18:40', maghrib: '21:22', isha: '22:25' }
    },
    {
      city: 'London',
      lat: 51.5074,
      lng: -0.1278,
      tz: 'Europe/London',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight',
      date: '2026-09-22',
      season: 'Autumn Equinox',
      expected: { fajr: '05:05', sunrise: '06:46', dhuhr: '12:54', asrStd: '16:10', asrHanafi: '17:01', maghrib: '18:59', isha: '20:40' }
    },
    {
      city: 'London',
      lat: 51.5074,
      lng: -0.1278,
      tz: 'Europe/London',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight',
      date: '2026-12-21',
      season: 'Winter Solstice',
      expected: { fajr: '05:59', sunrise: '08:04', dhuhr: '12:00', asrStd: '13:38', asrHanafi: '14:07', maghrib: '15:53', isha: '17:51' }
    },
    {
      city: 'London',
      lat: 51.5074,
      lng: -0.1278,
      tz: 'Europe/London',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight',
      date: '2026-07-21',
      season: 'Prototype Date',
      expected: { fajr: '03:59', sunrise: '05:08', dhuhr: '13:08', asrStd: '17:22', asrHanafi: '18:33', maghrib: '21:05', isha: '22:14' }
    },

    // City 4: Cairo (Egyptian)
    {
      city: 'Cairo',
      lat: 30.0444,
      lng: 31.2357,
      tz: 'Africa/Cairo',
      authority: 'Egyptian',
      date: '2026-03-20',
      season: 'Spring Equinox',
      expected: { fajr: '04:32', sunrise: '05:59', dhuhr: '12:04', asrStd: '15:30', asrHanafi: '16:24', maghrib: '18:06', isha: '19:24' }
    },
    {
      city: 'Cairo',
      lat: 30.0444,
      lng: 31.2357,
      tz: 'Africa/Cairo',
      authority: 'Egyptian',
      date: '2026-06-21',
      season: 'Summer Solstice',
      expected: { fajr: '04:08', sunrise: '05:54', dhuhr: '12:58', asrStd: '16:32', asrHanafi: '17:50', maghrib: '19:59', isha: '21:33' }
    },
    {
      city: 'Cairo',
      lat: 30.0444,
      lng: 31.2357,
      tz: 'Africa/Cairo',
      authority: 'Egyptian',
      date: '2026-09-22',
      season: 'Autumn Equinox',
      expected: { fajr: '05:16', sunrise: '06:43', dhuhr: '12:49', asrStd: '16:15', asrHanafi: '17:09', maghrib: '18:52', isha: '20:09' }
    },
    {
      city: 'Cairo',
      lat: 30.0444,
      lng: 31.2357,
      tz: 'Africa/Cairo',
      authority: 'Egyptian',
      date: '2026-12-21',
      season: 'Winter Solstice',
      expected: { fajr: '05:14', sunrise: '06:47', dhuhr: '11:54', asrStd: '14:41', asrHanafi: '15:23', maghrib: '16:59', isha: '18:23' }
    },
    {
      city: 'Cairo',
      lat: 30.0444,
      lng: 31.2357,
      tz: 'Africa/Cairo',
      authority: 'Egyptian',
      date: '2026-07-21',
      season: 'Prototype Date',
      expected: { fajr: '04:26', sunrise: '06:07', dhuhr: '13:03', asrStd: '16:38', asrHanafi: '17:51', maghrib: '19:55', isha: '21:25' }
    }
  ];

  for (const b of BENCHMARKS) {
    it(`verifies ${b.city} on ${b.date} (${b.season}) against ephemeris benchmark`, () => {
      const scheduleStd = calculatePrayerSchedule({
        coordinates: { latitude: b.lat, longitude: b.lng },
        date: b.date,
        authority: b.authority,
        highLatitudeRule: b.highLatitudeRule,
        madhab: 'shafi'
      });

      const scheduleHanafi = calculatePrayerSchedule({
        coordinates: { latitude: b.lat, longitude: b.lng },
        date: b.date,
        authority: b.authority,
        highLatitudeRule: b.highLatitudeRule,
        madhab: 'hanafi'
      });

      assert.equal(format24h(scheduleStd.fajr, b.tz), b.expected.fajr, `Fajr mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleStd.sunrise, b.tz), b.expected.sunrise, `Sunrise mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleStd.dhuhr, b.tz), b.expected.dhuhr, `Dhuhr mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleStd.asr, b.tz), b.expected.asrStd, `Standard Asr mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleHanafi.asr, b.tz), b.expected.asrHanafi, `Hanafi Asr mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleStd.maghrib, b.tz), b.expected.maghrib, `Maghrib mismatch in ${b.city} on ${b.date}`);
      assert.equal(format24h(scheduleStd.isha, b.tz), b.expected.isha, `Isha mismatch in ${b.city} on ${b.date}`);
    });
  }

  it('verifies Makkah fixed 90 min interval for Isha in Umm al-Qura method', () => {
    const schedule = calculatePrayerSchedule({
      coordinates: { latitude: 21.4225, longitude: 39.8262 },
      date: '2026-03-20',
      authority: 'UmmAlQura'
    });
    const diffMinutes = Math.round((schedule.isha.getTime() - schedule.maghrib.getTime()) / 60000);
    assert.equal(diffMinutes, 90, 'Umm al-Qura Isha must be exactly 90 minutes after Maghrib');
  });

  it('verifies 12 calculation authorities resolution and distinct parameter generation', () => {
    const list = [
      'NorthAmerica', 'MuslimWorldLeague', 'Egyptian', 'UmmAlQura',
      'Karachi', 'MoonsightingCommittee', 'Turkey', 'Dubai',
      'Kuwait', 'Qatar', 'Singapore', 'Tehran'
    ];
    for (const id of list) {
      const resolved = resolveAuthority(id);
      assert.equal(resolved, id);
      const params = getCalculationParameters(id);
      assert.ok(params, `Failed to get params for authority: ${id}`);
    }
  });

  it('verifies authority alias resolution (e.g. isna, mwl, diyanet, egas)', () => {
    assert.equal(resolveAuthority('isna'), 'NorthAmerica');
    assert.equal(resolveAuthority('ISNA'), 'NorthAmerica');
    assert.equal(resolveAuthority('mwl'), 'MuslimWorldLeague');
    assert.equal(resolveAuthority('diyanet'), 'Turkey');
    assert.equal(resolveAuthority('egas'), 'Egyptian');
    assert.equal(resolveAuthority('makkah'), 'UmmAlQura');
  });

  it('verifies high latitude calculation rules avoid NaN during summer solstice', () => {
    // London latitude 51.5° N on Summer Solstice
    const schedule = calculatePrayerSchedule({
      coordinates: { latitude: 51.5074, longitude: -0.1278 },
      date: '2026-06-21',
      authority: 'MuslimWorldLeague',
      highLatitudeRule: 'SeventhOfTheNight'
    });
    assert.ok(!isNaN(schedule.fajr.getTime()), 'Fajr must not be NaN at high latitude');
    assert.ok(!isNaN(schedule.isha.getTime()), 'Isha must not be NaN at high latitude');
  });

  it('verifies Tromsø and Svalbard during Summer Solstice produce valid non-NaN schedules', () => {
    const polarLocations = [
      { name: 'Tromsø, Norway (69.6°N)', lat: 69.6492, lng: 18.9553 },
      { name: 'Longyearbyen / Svalbard (78.2°N)', lat: 78.2232, lng: 15.6267 }
    ];

    for (const loc of polarLocations) {
      const schedule = calculatePrayerSchedule({
        coordinates: { latitude: loc.lat, longitude: loc.lng },
        date: '2026-06-21',
        authority: 'NorthAmerica',
        highLatitudeRule: 'middleOfTheNight'
      });

      assert.ok(schedule != null, `${loc.name} schedule should not be null`);
      assert.ok(!isNaN(schedule.fajr.getTime()), `${loc.name} Fajr must not be NaN`);
      assert.ok(!isNaN(schedule.sunrise.getTime()), `${loc.name} Sunrise must not be NaN`);
      assert.ok(!isNaN(schedule.dhuhr.getTime()), `${loc.name} Dhuhr must not be NaN`);
      assert.ok(!isNaN(schedule.asr.getTime()), `${loc.name} Asr must not be NaN`);
      assert.ok(!isNaN(schedule.maghrib.getTime()), `${loc.name} Maghrib must not be NaN`);
      assert.ok(!isNaN(schedule.isha.getTime()), `${loc.name} Isha must not be NaN`);
      assert.ok(!isNaN(schedule.nextPrayerTime.getTime()), `${loc.name} nextPrayerTime must not be NaN`);
      assert.equal(typeof schedule.timeRemainingSeconds, 'number', `${loc.name} timeRemainingSeconds must be a number`);
      assert.ok(!isNaN(schedule.timeRemainingSeconds), `${loc.name} timeRemainingSeconds must not be NaN`);
      assert.ok(schedule.timeRemainingSeconds >= 0, `${loc.name} timeRemainingSeconds must be >= 0`);
      assert.notEqual(schedule.timeRemainingFormatted, 'NaN', `${loc.name} timeRemainingFormatted must not be NaN`);
      assert.equal(schedule.rawPrayerTimes.calculationParameters.polarCircleResolution, PolarCircleResolution.AqrabBalad);
    }
  });

  it('verifies coordinate normalization handles arrays and objects', () => {
    const c1 = normalizeCoordinates({ latitude: 40.7128, longitude: -74.0060 });
    const c2 = normalizeCoordinates({ lat: 40.7128, lng: -74.0060 });
    const c3 = normalizeCoordinates([40.7128, -74.0060]);
    assert.equal(c1.latitude, 40.7128);
    assert.equal(c2.longitude, -74.0060);
    assert.equal(c3.latitude, 40.7128);
    assert.throws(() => normalizeCoordinates(null), /Coordinates are required/);
  });
});
