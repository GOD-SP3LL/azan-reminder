/**
 * High-Precision Astronomical Calculation Engine
 * ESM wrapper around adhan library (Jean Meeus astronomical algorithms)
 * Fully compliant with PROJECT.md § Interface Contracts
 */

import {
  Coordinates,
  PrayerTimes,
  CalculationMethod,
  CalculationParameters,
  Madhab as AdhanMadhab,
  HighLatitudeRule as AdhanHighLatitudeRule,
  PolarCircleResolution as AdhanPolarCircleResolution
} from '../vendor/adhan.esm.js';

import {
  Prayer,
  PRAYER_KEYS,
  clampAdjustment,
  formatTimeRemaining,
  formatHijriDate,
  calculateProgress
} from './types.js';

import {
  AUTHORITIES,
  AUTHORITY_METADATA,
  resolveAuthority,
  getCalculationParameters,
  PolarCircleResolution
} from './authorities.js';

import { calculateQibla } from './qibla.js';

/**
 * Normalizes input coordinates into an adhan Coordinates instance.
 * @param {Coordinates|{latitude: number, longitude: number}|[number, number]} input
 * @returns {Coordinates}
 */
export function normalizeCoordinates(input) {
  if (!input) {
    throw new TypeError('Coordinates are required for prayer time calculation.');
  }
  if (input instanceof Coordinates) {
    return input;
  }
  if (Array.isArray(input)) {
    const [lat, lng] = input;
    return new Coordinates(Number(lat), Number(lng));
  }
  const lat = input.latitude != null ? input.latitude : input.lat;
  const lng = input.longitude != null ? input.longitude : input.lng;
  if (lat == null || lng == null) {
    throw new TypeError('Coordinates must contain latitude and longitude numbers.');
  }
  return new Coordinates(Number(lat), Number(lng));
}

/**
 * Normalizes date inputs to a clean Date object representing the calendar date.
 * @param {Date|string|number} input
 * @returns {Date}
 */
export function normalizeDate(input) {
  if (!input) return new Date();
  if (input instanceof Date && !isNaN(input.getTime())) {
    return input;
  }
  if (typeof input === 'string') {
    const ymd = input.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (ymd) {
      return new Date(parseInt(ymd[1], 10), parseInt(ymd[2], 10) - 1, parseInt(ymd[3], 10), 12, 0, 0);
    }
  }
  const parsed = new Date(input);
  return isNaN(parsed.getTime()) ? new Date() : parsed;
}

/**
 * Builds total prayer time adjustments combining per-prayer offsets and global offset.
 * Offsets are strictly clamped to -60 to +60 minutes.
 * @param {Object} [adjustments={}]
 * @param {number} [globalOffset=0]
 * @returns {{ fajr: number, sunrise: number, dhuhr: number, asr: number, maghrib: number, isha: number }}
 */
export function buildAdjustments(adjustments = {}, globalOffset = 0) {
  const g = clampAdjustment(globalOffset);
  const result = {};

  for (const key of PRAYER_KEYS) {
    const userVal = clampAdjustment(adjustments[key] || 0);
    result[key] = userVal + g;
  }
  return result;
}

/**
 * Calculates complete prayer schedule adhering to PROJECT.md § CalculatedPrayerSchedule
 * @param {Object} options
 * @param {Coordinates|{latitude: number, longitude: number}|[number, number]} options.coordinates
 * @param {Date|string|number} [options.date]
 * @param {string} [options.authority='NorthAmerica']
 * @param {string} [options.madhab='shafi'] - 'shafi' (1x shadow) or 'hanafi' (2x shadow)
 * @param {string} [options.highLatitudeRule='middleOfTheNight']
 * @param {Object} [options.adjustments={}] - Per-prayer minute adjustments (-60 to +60)
 * @param {number} [options.globalOffset=0] - Global minute adjustment (-60 to +60)
 * @param {Date|number} [options.currentTime] - Specific evaluation time for active/next prayer (defaults to now)
 * @param {Date|number} [options.now] - Alias for options.currentTime
 * @returns {import('./types.js').CalculatedPrayerSchedule}
 */
export function calculatePrayerSchedule(options = {}) {
  const coords = normalizeCoordinates(options.coordinates);
  const targetDate = normalizeDate(options.date);

  const authority = options.authority || options.method || AUTHORITIES.NorthAmerica;
  const madhab = options.madhab || 'shafi';
  const highLatitudeRule = options.highLatitudeRule || 'middleOfTheNight';
  const polarCircleResolution = options.polarCircleResolution || PolarCircleResolution.AqrabBalad;

  const adjustments = buildAdjustments(options.adjustments, options.globalOffset);

  // Configure calculation parameters with polar circle resolution
  const params = getCalculationParameters(authority, madhab, highLatitudeRule, polarCircleResolution);
  if (!params.polarCircleResolution) {
    params.polarCircleResolution = PolarCircleResolution.AqrabBalad;
  }

  // Inject manual adjustments into parameters
  params.adjustments = {
    fajr: adjustments.fajr,
    sunrise: adjustments.sunrise,
    dhuhr: adjustments.dhuhr,
    asr: adjustments.asr,
    maghrib: adjustments.maghrib,
    isha: adjustments.isha
  };

  // Calculate today's prayer times
  const ptToday = new PrayerTimes(coords, targetDate, params);

  // Calculate yesterday and tomorrow for seamless 24h midnight transitions
  const year = targetDate.getFullYear();
  const month = targetDate.getMonth();
  const day = targetDate.getDate();

  const yesterdayDate = new Date(year, month, day - 1, 12, 0, 0);
  const tomorrowDate = new Date(year, month, day + 1, 12, 0, 0);

  const ptYesterday = new PrayerTimes(coords, yesterdayDate, params);
  const ptTomorrow = new PrayerTimes(coords, tomorrowDate, params);

  // Determine reference time for active and next prayer calculations
  const rawNow = options.currentTime != null ? options.currentTime : (options.now != null ? options.now : null);
  let refTime;
  if (rawNow != null) {
    refTime = rawNow instanceof Date ? rawNow : new Date(rawNow);
  } else {
    refTime = new Date();
  }

  const isValidDate = (d) => d instanceof Date && !isNaN(d.getTime());

  // Determine current active prayer, next prayer, and transition interval
  let currentPrayer = Prayer.None;
  let nextPrayer = Prayer.Fajr;
  let nextPrayerTime = isValidDate(ptToday.fajr) ? ptToday.fajr : targetDate;
  let intervalStart = isValidDate(ptYesterday.isha) ? ptYesterday.isha : targetDate;
  let intervalEnd = isValidDate(ptToday.fajr) ? ptToday.fajr : targetDate;

  const t = isValidDate(refTime) ? refTime.getTime() : Date.now();

  const fajrMs = isValidDate(ptToday.fajr) ? ptToday.fajr.getTime() : NaN;
  const sunriseMs = isValidDate(ptToday.sunrise) ? ptToday.sunrise.getTime() : NaN;
  const dhuhrMs = isValidDate(ptToday.dhuhr) ? ptToday.dhuhr.getTime() : NaN;
  const asrMs = isValidDate(ptToday.asr) ? ptToday.asr.getTime() : NaN;
  const maghribMs = isValidDate(ptToday.maghrib) ? ptToday.maghrib.getTime() : NaN;
  const ishaMs = isValidDate(ptToday.isha) ? ptToday.isha.getTime() : NaN;

  if (!isNaN(fajrMs) && t < fajrMs) {
    // Pre-dawn interval: active prayer is Isha of previous night
    currentPrayer = Prayer.Isha;
    nextPrayer = Prayer.Fajr;
    nextPrayerTime = ptToday.fajr;
    intervalStart = ptYesterday.isha;
    intervalEnd = ptToday.fajr;
  } else if (!isNaN(sunriseMs) && t < sunriseMs) {
    // Fajr interval
    currentPrayer = Prayer.Fajr;
    nextPrayer = Prayer.Sunrise;
    nextPrayerTime = ptToday.sunrise;
    intervalStart = ptToday.fajr;
    intervalEnd = ptToday.sunrise;
  } else if (!isNaN(dhuhrMs) && t < dhuhrMs) {
    // Sunrise interval
    currentPrayer = Prayer.Sunrise;
    nextPrayer = Prayer.Dhuhr;
    nextPrayerTime = ptToday.dhuhr;
    intervalStart = ptToday.sunrise;
    intervalEnd = ptToday.dhuhr;
  } else if (!isNaN(asrMs) && t < asrMs) {
    // Dhuhr interval
    currentPrayer = Prayer.Dhuhr;
    nextPrayer = Prayer.Asr;
    nextPrayerTime = ptToday.asr;
    intervalStart = ptToday.dhuhr;
    intervalEnd = ptToday.asr;
  } else if (!isNaN(maghribMs) && t < maghribMs) {
    // Asr interval
    currentPrayer = Prayer.Asr;
    nextPrayer = Prayer.Maghrib;
    nextPrayerTime = ptToday.maghrib;
    intervalStart = ptToday.asr;
    intervalEnd = ptToday.maghrib;
  } else if (!isNaN(ishaMs) && t < ishaMs) {
    // Maghrib interval
    currentPrayer = Prayer.Maghrib;
    nextPrayer = Prayer.Isha;
    nextPrayerTime = ptToday.isha;
    intervalStart = ptToday.maghrib;
    intervalEnd = ptToday.isha;
  } else {
    // Post-Isha interval (up to midnight / next day's Fajr)
    currentPrayer = Prayer.Isha;
    nextPrayer = Prayer.Fajr;
    nextPrayerTime = isValidDate(ptTomorrow.fajr) ? ptTomorrow.fajr : (isValidDate(ptToday.fajr) ? ptToday.fajr : targetDate);
    intervalStart = isValidDate(ptToday.isha) ? ptToday.isha : targetDate;
    intervalEnd = isValidDate(ptTomorrow.fajr) ? ptTomorrow.fajr : targetDate;
  }

  // Guard nextPrayerTime: ensure it is a valid Date
  if (!isValidDate(nextPrayerTime)) {
    nextPrayerTime = isValidDate(ptToday.fajr) ? ptToday.fajr : targetDate;
  }

  // Guard countdown calculation: if next prayer is undefined or Invalid Date, safely fallback so timeRemainingSeconds is an integer (0) and timeRemainingFormatted is valid, never NaN.
  const nextMs = isValidDate(nextPrayerTime) ? nextPrayerTime.getTime() : NaN;
  const refMs = isValidDate(refTime) ? refTime.getTime() : NaN;
  let timeRemainingSeconds = 0;
  if (!isNaN(nextMs) && !isNaN(refMs)) {
    timeRemainingSeconds = Math.max(0, Math.floor((nextMs - refMs) / 1000));
  }
  if (isNaN(timeRemainingSeconds)) {
    timeRemainingSeconds = 0;
  }

  const timeRemainingFormatted = formatTimeRemaining(timeRemainingSeconds);
  const progressPercent = calculateProgress(refTime, intervalStart, intervalEnd);

  // Compute Qibla bearing and cardinal
  const qibla = calculateQibla(coords.latitude, coords.longitude);
  const hijriDateString = formatHijriDate(targetDate);

  return {
    date: targetDate,
    hijriDateString,
    fajr: ptToday.fajr,
    sunrise: ptToday.sunrise,
    dhuhr: ptToday.dhuhr,
    asr: ptToday.asr,
    maghrib: ptToday.maghrib,
    isha: ptToday.isha,
    currentPrayer,
    nextPrayer,
    nextPrayerTime,
    timeRemainingSeconds,
    timeRemainingFormatted,
    progressPercent,
    qiblaBearing: qibla.bearing,
    qiblaCardinal: qibla.qiblaCardinal,
    // Additional helpful metadata
    qiblaDirection: qibla.cardinal,
    rawPrayerTimes: ptToday
  };
}

// Re-export core adhan primitives and metadata
export {
  Coordinates,
  PrayerTimes,
  CalculationMethod,
  CalculationParameters,
  AdhanMadhab as Madhab,
  AdhanHighLatitudeRule as HighLatitudeRule,
  AdhanPolarCircleResolution as PolarCircleResolution,
  AUTHORITIES,
  AUTHORITY_METADATA,
  resolveAuthority,
  calculateQibla
};
