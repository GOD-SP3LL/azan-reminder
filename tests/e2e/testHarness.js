/**
 * tests/e2e/testHarness.js
 * Comprehensive Test Harness & Mathematical Reference Oracle for Azan E2E Tests
 * Contains audited Meeus ephemeris equations, authority parameters, Qibla geodesics,
 * contract validators, and asset/DOM inspectors.
 */

import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PROJECT_ROOT = path.resolve(__dirname, '../../');

// Kaaba Coordinates
export const KAABA_COORDS = {
  latitude: 21.4225241,
  longitude: 39.8261818,
};

// 12 Recognized Calculation Authorities & Angles
export const AUTHORITIES = {
  NorthAmerica: {
    name: 'Islamic Society of North America (ISNA)',
    fajrAngle: 15.0,
    ishaAngle: 15.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 1, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  MuslimWorldLeague: {
    name: 'Muslim World League (MWL)',
    fajrAngle: 18.0,
    ishaAngle: 17.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 1, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Egyptian: {
    name: 'Egyptian General Authority of Survey',
    fajrAngle: 19.5,
    ishaAngle: 17.5,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 1, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  UmmAlQura: {
    name: 'Umm al-Qura University, Makkah',
    fajrAngle: 18.5,
    ishaAngle: 0,
    ishaInterval: 90, // 90 min post-maghrib (120 in Ramadan)
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 0, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Karachi: {
    name: 'University of Islamic Sciences, Karachi',
    fajrAngle: 18.0,
    ishaAngle: 18.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 1, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'hanafi',
  },
  MoonsightingCommittee: {
    name: 'Moonsighting Committee Worldwide',
    fajrAngle: 18.0,
    ishaAngle: 18.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 5, maghrib: 3, fajr: 0, sunrise: 0, asr: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Turkey: {
    name: 'Diyanet İşleri Başkanlığı (Turkey)',
    fajrAngle: 18.0,
    ishaAngle: 17.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { sunrise: -7, dhuhr: 5, asr: 4, maghrib: 7, fajr: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Dubai: {
    name: 'Dubai / United Arab Emirates',
    fajrAngle: 18.2,
    ishaAngle: 18.2,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { sunrise: -3, dhuhr: 3, asr: 3, maghrib: 3, fajr: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Qatar: {
    name: 'Qatar',
    fajrAngle: 18.0,
    ishaAngle: 0,
    ishaInterval: 90,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 0, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Kuwait: {
    name: 'Kuwait',
    fajrAngle: 18.0,
    ishaAngle: 17.5,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 0, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Singapore: {
    name: 'Majlis Ugama Islam Singapura (MUIS)',
    fajrAngle: 20.0,
    ishaAngle: 18.0,
    ishaInterval: 0,
    maghribAngle: 0,
    methodAdjustments: { dhuhr: 1, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
  Tehran: {
    name: 'Institute of Geophysics, University of Tehran',
    fajrAngle: 17.7,
    ishaAngle: 14.0,
    ishaInterval: 0,
    maghribAngle: 4.5, // twilight angle post-sunset
    methodAdjustments: { dhuhr: 0, fajr: 0, sunrise: 0, asr: 0, maghrib: 0, isha: 0 },
    defaultMadhab: 'shafi',
  },
};

// Preset City Reference Coordinates
export const PRESET_LOCATIONS = {
  NewYork: { name: 'New York, NY', latitude: 40.7128, longitude: -74.006, timezone: 'America/New_York' },
  Makkah: { name: 'Makkah, Saudi Arabia', latitude: 21.4225, longitude: 39.8262, timezone: 'Asia/Riyadh' },
  London: { name: 'London, United Kingdom', latitude: 51.5074, longitude: -0.1278, timezone: 'Europe/London' },
  Cairo: { name: 'Cairo, Egypt', latitude: 30.0444, longitude: 31.2357, timezone: 'Africa/Cairo' },
  Istanbul: { name: 'Istanbul, Turkey', latitude: 41.0082, longitude: 28.9784, timezone: 'Europe/Istanbul' },
};

// 20 Reference Benchmark Fixtures (from Explorer 3 Report Section 8)
export const BENCHMARK_FIXTURES = [
  // City 1: New York (ISNA, America/New_York)
  { city: 'New York', date: '2026-03-20', fajr: '05:44', sunrise: '06:59', dhuhr: '13:04', asrShafi: '16:30', asrHanafi: '17:21', maghrib: '19:08', isha: '20:24', qibla: 58.48, cardinal: '58° NE' },
  { city: 'New York', date: '2026-06-21', fajr: '03:45', sunrise: '05:25', dhuhr: '12:59', asrShafi: '16:58', asrHanafi: '18:12', maghrib: '20:31', isha: '22:11', qibla: 58.48, cardinal: '58° NE' },
  { city: 'New York', date: '2026-09-22', fajr: '05:28', sunrise: '06:44', dhuhr: '12:50', asrShafi: '16:13', asrHanafi: '17:05', maghrib: '18:53', isha: '20:08', qibla: 58.48, cardinal: '58° NE' },
  { city: 'New York', date: '2026-12-21', fajr: '05:54', sunrise: '07:17', dhuhr: '11:55', asrShafi: '14:14', asrHanafi: '14:51', maghrib: '16:32', isha: '17:54', qibla: 58.48, cardinal: '58° NE' },
  { city: 'New York', date: '2026-07-21', fajr: '04:10', sunrise: '05:43', dhuhr: '13:03', asrShafi: '16:59', asrHanafi: '18:10', maghrib: '20:22', isha: '21:55', qibla: 58.48, cardinal: '58° NE' },

  // City 2: Makkah (UmmAlQura, Asia/Riyadh)
  { city: 'Makkah', date: '2026-03-20', fajr: '05:09', sunrise: '06:25', dhuhr: '12:28', asrShafi: '15:53', asrHanafi: '16:50', maghrib: '18:32', isha: '20:02', qibla: 324.89, cardinal: '325° NW' },
  { city: 'Makkah', date: '2026-06-21', fajr: '04:11', sunrise: '05:39', dhuhr: '12:22', asrShafi: '15:42', asrHanafi: '17:02', maghrib: '19:06', isha: '20:36', qibla: 324.89, cardinal: '325° NW' },
  { city: 'Makkah', date: '2026-09-22', fajr: '04:53', sunrise: '06:09', dhuhr: '12:13', asrShafi: '15:38', asrHanafi: '16:35', maghrib: '18:17', isha: '19:47', qibla: 324.89, cardinal: '325° NW' },
  { city: 'Makkah', date: '2026-12-21', fajr: '05:32', sunrise: '06:54', dhuhr: '12:19', asrShafi: '15:23', asrHanafi: '16:08', maghrib: '17:44', isha: '19:14', qibla: 324.89, cardinal: '325° NW' },
  { city: 'Makkah', date: '2026-07-21', fajr: '04:24', sunrise: '05:50', dhuhr: '12:27', asrShafi: '15:43', asrHanafi: '17:02', maghrib: '19:05', isha: '20:35', qibla: 324.89, cardinal: '325° NW' },

  // City 3: London (MuslimWorldLeague + SeventhOfTheNight, Europe/London)
  { city: 'London', date: '2026-03-20', fajr: '04:22', sunrise: '06:03', dhuhr: '12:09', asrShafi: '15:27', asrHanafi: '16:16', maghrib: '18:14', isha: '19:55', qibla: 118.99, cardinal: '119° SE' },
  { city: 'London', date: '2026-06-21', fajr: '03:40', sunrise: '04:43', dhuhr: '13:03', asrShafi: '17:25', asrHanafi: '18:40', maghrib: '21:22', isha: '22:25', qibla: 118.99, cardinal: '119° SE' },
  { city: 'London', date: '2026-09-22', fajr: '05:05', sunrise: '06:46', dhuhr: '12:54', asrShafi: '16:10', asrHanafi: '17:01', maghrib: '18:59', isha: '20:40', qibla: 118.99, cardinal: '119° SE' },
  { city: 'London', date: '2026-12-21', fajr: '05:59', sunrise: '08:04', dhuhr: '12:00', asrShafi: '13:38', asrHanafi: '14:07', maghrib: '15:53', isha: '17:51', qibla: 118.99, cardinal: '119° SE' },
  { city: 'London', date: '2026-07-21', fajr: '03:59', sunrise: '05:08', dhuhr: '13:08', asrShafi: '17:22', asrHanafi: '18:33', maghrib: '21:05', isha: '22:14', qibla: 118.99, cardinal: '119° SE' },

  // City 4: Cairo (Egyptian, Africa/Cairo)
  { city: 'Cairo', date: '2026-03-20', fajr: '04:32', sunrise: '05:59', dhuhr: '12:04', asrShafi: '15:30', asrHanafi: '16:24', maghrib: '18:06', isha: '19:24', qibla: 136.14, cardinal: '136° SE' },
  { city: 'Cairo', date: '2026-06-21', fajr: '04:08', sunrise: '05:54', dhuhr: '12:58', asrShafi: '16:32', asrHanafi: '17:50', maghrib: '19:59', isha: '21:33', qibla: 136.14, cardinal: '136° SE' },
  { city: 'Cairo', date: '2026-09-22', fajr: '05:16', sunrise: '06:43', dhuhr: '12:49', asrShafi: '16:15', asrHanafi: '17:09', maghrib: '18:52', isha: '20:09', qibla: 136.14, cardinal: '136° SE' },
  { city: 'Cairo', date: '2026-12-21', fajr: '05:14', sunrise: '06:47', dhuhr: '11:54', asrShafi: '14:41', asrHanafi: '15:23', maghrib: '16:59', isha: '18:23', qibla: 136.14, cardinal: '136° SE' },
  { city: 'Cairo', date: '2026-07-21', fajr: '04:26', sunrise: '06:07', dhuhr: '13:03', asrShafi: '16:38', asrHanafi: '17:51', maghrib: '19:55', isha: '21:25', qibla: 136.14, cardinal: '136° SE' },
];

// Design Tokens (Source from Explorer 1 & README-for-AI.md)
export const DESIGN_TOKENS = {
  dark: {
    bg: '#0A0A0B',
    card: '#1C1C1E',
    textPrimary: '#FFFFFF',
    textSecondary: '#98989D',
    border: 'rgba(255, 255, 255, 0.08)',
  },
  light: {
    bg: '#F2F2F7',
    card: '#FFFFFF',
    textPrimary: '#1C1C1E',
    textSecondary: '#6E6E73',
    border: 'rgba(0, 0, 0, 0.08)',
  },
  accents: {
    fajr: { dark: '#E8A0BF', light: '#B83A72' },
    dhuhr: { dark: '#8FD0FF', light: '#1569B0' },
    asr: { dark: '#F2B15A', light: '#9A5B00' },
    maghrib: { dark: '#FF7A59', light: '#C23B1F' },
    isha: { dark: '#8E9CFF', light: '#4553C7' },
  },
  keyframeClasses: [
    'tw', 'pulse', 'drift', 'drift2', 'fly', 'shim', 'float', 'flick', 'shoot', 'spin', 'gr'
  ],
  fonts: ['Figtree', 'Amiri'],
};

// -------------------------------------------------------------------------
// MATHEMATICAL REFERENCE IMPLEMENTATION (Jean Meeus Astronomical Equations)
// -------------------------------------------------------------------------

export function degToRad(deg) {
  return (deg * Math.PI) / 180.0;
}

export function radToDeg(rad) {
  return (rad * 180.0) / Math.PI;
}

export function normalizeAngle(angle) {
  let a = angle % 360.0;
  if (a < 0) a += 360.0;
  return a;
}

export function julianDay(year, month, day, hours = 0) {
  let y = year;
  let m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const a = Math.floor(y / 100);
  const b = 2 - a + Math.floor(a / 4);
  return (
    Math.floor(365.25 * (y + 4716)) +
    Math.floor(30.6001 * (m + 1)) +
    day +
    hours / 24.0 +
    b -
    1524.5
  );
}

export function solarCoordinates(jd) {
  const T = (jd - 2451545.0) / 36525.0;
  const L0 = normalizeAngle(280.46646 + 36000.76983 * T + 0.0003032 * T * T);
  const M = normalizeAngle(357.52911 + 35999.05029 * T - 0.0001537 * T * T);
  const e = 0.016708634 - 0.000042037 * T - 0.0000001267 * T * T;

  const mRad = degToRad(M);
  const C =
    (1.914602 - 0.004817 * T - 0.000014 * T * T) * Math.sin(mRad) +
    (0.019993 - 0.000101 * T) * Math.sin(2 * mRad) +
    0.000289 * Math.sin(3 * mRad);

  const sunTrueLong = L0 + C;
  const omega = 125.04 - 1934.136 * T;
  const lambda =
    sunTrueLong - 0.00569 - 0.00478 * Math.sin(degToRad(omega));

  const eps0 =
    23.4392911 -
    (46.815 * T) / 3600.0 -
    (0.00059 * T * T) / 3600.0 +
    (0.001813 * T * T * T) / 3600.0;
  const eps = eps0 + 0.00256 * Math.cos(degToRad(omega));

  const lambdaRad = degToRad(lambda);
  const epsRad = degToRad(eps);

  const sinDec = Math.sin(epsRad) * Math.sin(lambdaRad);
  const declination = radToDeg(Math.asin(sinDec));

  const y = Math.pow(Math.tan(epsRad / 2.0), 2);
  const l0Rad = degToRad(L0);
  const eot =
    4.0 *
    radToDeg(
      y * Math.sin(2 * l0Rad) -
        2 * e * Math.sin(mRad) +
        4 * e * y * Math.sin(mRad) * Math.cos(2 * l0Rad) -
        0.5 * y * y * Math.sin(4 * l0Rad) -
        1.25 * e * e * Math.sin(2 * mRad)
    ); // in minutes

  return { declination, equationOfTime: eot };
}

// Great-circle forward azimuth to Kaaba
export function calculateQibla(latitude, longitude) {
  const phiK = degToRad(KAABA_COORDS.latitude);
  const lambdaK = degToRad(KAABA_COORDS.longitude);
  const phi = degToRad(latitude);
  const lambda = degToRad(longitude);

  const deltaLambda = lambdaK - lambda;
  const y = Math.sin(deltaLambda);
  const x = Math.cos(phi) * Math.tan(phiK) - Math.sin(phi) * Math.cos(deltaLambda);
  let q = radToDeg(Math.atan2(y, x));
  q = (q + 360.0) % 360.0;

  // 8-point compass mapping
  let cardinal = 'N';
  if (q >= 22.5 && q < 67.5) cardinal = `${Math.round(q)}° NE`;
  else if (q >= 67.5 && q < 112.5) cardinal = `${Math.round(q)}° E`;
  else if (q >= 112.5 && q < 157.5) cardinal = `${Math.round(q)}° SE`;
  else if (q >= 157.5 && q < 202.5) cardinal = `${Math.round(q)}° S`;
  else if (q >= 202.5 && q < 247.5) cardinal = `${Math.round(q)}° SW`;
  else if (q >= 247.5 && q < 292.5) cardinal = `${Math.round(q)}° W`;
  else if (q >= 292.5 && q < 337.5) cardinal = `${Math.round(q)}° NW`;
  else cardinal = `${Math.round(q)}° N`;

  return { bearing: q, cardinal };
}

// High-precision solar hour angle
export function hourAngleForAltitude(latitude, declination, altitude) {
  const phi = degToRad(latitude);
  const delta = degToRad(declination);
  const alt = degToRad(altitude);

  const cosH = (Math.sin(alt) - Math.sin(phi) * Math.sin(delta)) / (Math.cos(phi) * Math.cos(delta));
  if (cosH > 1.0 || cosH < -1.0) {
    return NaN; // Sun does not reach this altitude (polar/high-latitude twilight phenomenon)
  }
  return radToDeg(Math.acos(cosH));
}

// Reference Prayer Calculator Oracle
export function computeReferencePrayerSchedule(params) {
  const {
    coords,
    date,
    authority = 'NorthAmerica',
    madhab = 'shafi',
    highLatitudeRule = 'middleOfTheNight',
    adjustments = { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    globalOffset = 0,
    isRamadan = false,
  } = params;

  const auth = AUTHORITIES[authority] || AUTHORITIES.NorthAmerica;
  const year = date.getFullYear();
  const month = date.getMonth() + 1;
  const day = date.getDate();

  const jd = julianDay(year, month, day, 12);
  const { declination, equationOfTime } = solarCoordinates(jd);

  // Solar Noon (UTC hours)
  const transitUTC = 12.0 - coords.longitude / 15.0 - equationOfTime / 60.0;

  // Sunrise / Sunset altitude: -0.8333 degrees (accounting for 34' refraction + 16' semi-diameter)
  const hHorizon = hourAngleForAltitude(coords.latitude, declination, -0.8333);
  let sunriseUTC = isNaN(hHorizon) ? transitUTC - 6.0 : transitUTC - hHorizon / 15.0;
  let sunsetUTC = isNaN(hHorizon) ? transitUTC + 6.0 : transitUTC + hHorizon / 15.0;

  // Fajr altitude
  let hFajr = hourAngleForAltitude(coords.latitude, declination, -auth.fajrAngle);
  let fajrUTC = isNaN(hFajr) ? NaN : transitUTC - hFajr / 15.0;

  // Isha altitude or interval
  let ishaUTC;
  if (auth.ishaInterval > 0) {
    const intervalMinutes = isRamadan && authority === 'UmmAlQura' ? 120 : auth.ishaInterval;
    ishaUTC = sunsetUTC + intervalMinutes / 60.0;
  } else {
    let hIsha = hourAngleForAltitude(coords.latitude, declination, -auth.ishaAngle);
    ishaUTC = isNaN(hIsha) ? NaN : transitUTC + hIsha / 15.0;
  }

  // Maghrib altitude
  let maghribUTC = sunsetUTC;
  if (auth.maghribAngle > 0) {
    let hMaghrib = hourAngleForAltitude(coords.latitude, declination, -auth.maghribAngle);
    maghribUTC = isNaN(hMaghrib) ? sunsetUTC : transitUTC + hMaghrib / 15.0;
  }

  // Asr altitude
  const shadowFactor = madhab === 'hanafi' ? 2 : 1;
  const deltaPhi = degToRad(Math.abs(coords.latitude - declination));
  const asrAltitude = radToDeg(Math.atan(1.0 / (shadowFactor + Math.tan(deltaPhi))));
  const hAsr = hourAngleForAltitude(coords.latitude, declination, asrAltitude);
  const asrUTC = transitUTC + hAsr / 15.0;

  // High Latitude Adjustments if Fajr/Isha are NaN
  const nightDuration = 24.0 - (sunsetUTC - sunriseUTC);
  if (isNaN(fajrUTC) || isNaN(ishaUTC)) {
    if (highLatitudeRule === 'seventhOfTheNight') {
      const portion = nightDuration / 7.0;
      if (isNaN(fajrUTC)) fajrUTC = sunriseUTC - portion;
      if (isNaN(ishaUTC)) ishaUTC = sunsetUTC + portion;
    } else if (highLatitudeRule === 'twilightAngle') {
      const fajrPortion = (nightDuration * (auth.fajrAngle / 60.0));
      const ishaPortion = (nightDuration * ((auth.ishaAngle || 18.0) / 60.0));
      if (isNaN(fajrUTC)) fajrUTC = sunriseUTC - fajrPortion;
      if (isNaN(ishaUTC)) ishaUTC = sunsetUTC + ishaPortion;
    } else {
      // Middle of the night (default)
      const portion = nightDuration / 2.0;
      if (isNaN(fajrUTC)) fajrUTC = sunriseUTC - portion;
      if (isNaN(ishaUTC)) ishaUTC = sunsetUTC + portion;
    }
  }

  // Convert decimal UTC hours to Date objects
  const toDate = (utcHours) => {
    const totalMinutes = Math.round(utcHours * 60);
    const d = new Date(Date.UTC(year, month - 1, day, 0, 0, 0, 0));
    d.setUTCMinutes(totalMinutes);
    return d;
  };

  const applyOffset = (baseDate, min) => {
    return new Date(baseDate.getTime() + min * 60000);
  };

  const methodAdj = auth.methodAdjustments || {};
  let fajrDate = applyOffset(toDate(fajrUTC), (methodAdj.fajr || 0) + (adjustments.fajr || 0) + globalOffset);
  let sunriseDate = applyOffset(toDate(sunriseUTC), (methodAdj.sunrise || 0) + (adjustments.sunrise || 0) + globalOffset);
  let dhuhrDate = applyOffset(toDate(transitUTC), (methodAdj.dhuhr || 0) + (adjustments.dhuhr || 0) + globalOffset);
  let asrDate = applyOffset(toDate(asrUTC), (methodAdj.asr || 0) + (adjustments.asr || 0) + globalOffset);
  let maghribDate = applyOffset(toDate(maghribUTC), (methodAdj.maghrib || 0) + (adjustments.maghrib || 0) + globalOffset);
  let ishaDate = applyOffset(toDate(ishaUTC), (methodAdj.isha || 0) + (adjustments.isha || 0) + globalOffset);

  const qiblaInfo = calculateQibla(coords.latitude, coords.longitude);

  return {
    date,
    fajr: fajrDate,
    sunrise: sunriseDate,
    dhuhr: dhuhrDate,
    asr: asrDate,
    maghrib: maghribDate,
    isha: ishaDate,
    qiblaBearing: qiblaInfo.bearing,
    qiblaCardinal: qiblaInfo.cardinal,
  };
}

// -------------------------------------------------------------------------
// SOURCE ASSET & DOM INSPECTORS
// -------------------------------------------------------------------------

export function readSourceFile(filename) {
  const filePath = path.join(PROJECT_ROOT, filename);
  if (!fs.existsSync(filePath)) {
    throw new Error(`Source file ${filename} not found at ${filePath}`);
  }
  return fs.readFileSync(filePath, 'utf-8');
}

export function inspectPrototypeAssets() {
  const appDark = readSourceFile('azan-app-v1-dark.html');
  const appLight = readSourceFile('azan-app-v1-light.html');
  const widgetDark = readSourceFile('azan-widgets-dark.html');
  const widgetLight = readSourceFile('azan-widgets-light.html');

  return {
    appDark,
    appLight,
    widgetDark,
    widgetLight,
  };
}

// -------------------------------------------------------------------------
// CONTRACT COMPLIANCE VALIDATORS
// -------------------------------------------------------------------------

export function validateCalculationSettings(settings) {
  if (!settings || typeof settings !== 'object') return false;
  const validAuthorities = Object.keys(AUTHORITIES);
  if (!validAuthorities.includes(settings.authority)) return false;
  if (!['shafi', 'hanafi'].includes(settings.madhab)) return false;
  if (!['middleOfTheNight', 'seventhOfTheNight', 'twilightAngle'].includes(settings.highLatitudeRule)) return false;
  if (!settings.adjustments || typeof settings.adjustments !== 'object') return false;

  const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
  for (const p of prayers) {
    if (typeof settings.adjustments[p] !== 'number') return false;
    if (settings.adjustments[p] < -60 || settings.adjustments[p] > 60) return false;
  }
  if (typeof settings.globalOffset !== 'number') return false;
  return true;
}

export function validateCalculatedSchedule(schedule) {
  if (!schedule || typeof schedule !== 'object') return false;
  if (!(schedule.fajr instanceof Date) || isNaN(schedule.fajr.getTime())) return false;
  if (!(schedule.sunrise instanceof Date) || isNaN(schedule.sunrise.getTime())) return false;
  if (!(schedule.dhuhr instanceof Date) || isNaN(schedule.dhuhr.getTime())) return false;
  if (!(schedule.asr instanceof Date) || isNaN(schedule.asr.getTime())) return false;
  if (!(schedule.maghrib instanceof Date) || isNaN(schedule.maghrib.getTime())) return false;
  if (!(schedule.isha instanceof Date) || isNaN(schedule.isha.getTime())) return false;
  if (typeof schedule.qiblaBearing !== 'number' || isNaN(schedule.qiblaBearing)) return false;
  if (typeof schedule.qiblaCardinal !== 'string' || schedule.qiblaCardinal.length === 0) return false;
  return true;
}

export function validateWidgetContract(data) {
  if (!data || typeof data !== 'object') return false;
  if (!['dark', 'light'].includes(data.theme)) return false;
  if (typeof data.locationName !== 'string') return false;
  if (!data.activePrayer || typeof data.activePrayer !== 'object') return false;
  if (!['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'].includes(data.activePrayer.id)) return false;
  if (!Array.isArray(data.schedule) || data.schedule.length < 5) return false;
  return true;
}

// -------------------------------------------------------------------------
// DYNAMIC IMPLEMENTATION LOADER (Progressive Testability)
// -------------------------------------------------------------------------

export async function tryLoadImplementationModule(moduleRelativePath) {
  const fullPath = path.join(PROJECT_ROOT, moduleRelativePath);
  if (fs.existsSync(fullPath)) {
    try {
      const mod = await import(pathToFileURL(fullPath).href);
      return { exists: true, module: mod };
    } catch (e) {
      return { exists: false, error: e };
    }
  }
  return { exists: false };
}
