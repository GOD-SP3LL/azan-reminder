/**
 * Hijri & Gregorian Date Service
 * Zero-dependency lunar calendar calculation using native Intl.DateTimeFormat
 * with islamic-umalqura calendar support and Ramadan detection.
 */

export const HIJRI_MONTHS = Object.freeze([
  { id: 1, en: 'Muharram', ar: 'محرّم' },
  { id: 2, en: 'Safar', ar: 'صفر' },
  { id: 3, en: "Rabi' al-Awwal", ar: 'ربيع الأوّل' },
  { id: 4, en: "Rabi' al-Thani", ar: 'ربيع الثاني' },
  { id: 5, en: 'Jumada al-Awwal', ar: 'جمادى الأولى' },
  { id: 6, en: 'Jumada al-Thani', ar: 'جمادى الثانية' },
  { id: 7, en: 'Rajab', ar: 'رجب' },
  { id: 8, en: "Sha'ban", ar: 'شعبان' },
  { id: 9, en: 'Ramadan', ar: 'رمضان' },
  { id: 10, en: 'Shawwal', ar: 'شوّال' },
  { id: 11, en: "Dhu al-Qi'dah", ar: 'ذو القعدة' },
  { id: 12, en: 'Dhu al-Hijjah', ar: 'ذو الحجّة' }
]);

/**
 * Normalizes input to a valid Date object.
 * @param {Date|string|number} input
 * @returns {Date}
 */
function toDate(input) {
  if (!input) return new Date();
  if (input instanceof Date && !isNaN(input.getTime())) return input;
  const d = new Date(input);
  return isNaN(d.getTime()) ? new Date() : d;
}

/**
 * Formats a date into a standardized Hijri date string.
 * Example output: "6 Safar 1448H" or "7 Safar 1448H"
 * @param {Date|string|number} date
 * @param {string} [locale='en-US']
 * @returns {string}
 */
export function formatHijriDate(date, locale = 'en-US') {
  const d = toDate(date);
  try {
    const formatter = new Intl.DateTimeFormat(`${locale}-u-ca-islamic-umalqura`, {
      day: 'numeric',
      month: 'long',
      year: 'numeric'
    });

    const parts = formatter.formatToParts(d);
    let day = parts.find(p => p.type === 'day')?.value;
    let month = parts.find(p => p.type === 'month')?.value;
    let year = parts.find(p => p.type === 'year')?.value;

    // Handle environment where month is returned as numeric string
    if (month && /^\d+$/.test(month)) {
      const idx = parseInt(month, 10) - 1;
      if (HIJRI_MONTHS[idx]) {
        month = HIJRI_MONTHS[idx].en;
      }
    }

    if (day && month && year) {
      // Standardize format: "Day Month YearH"
      return `${day} ${month} ${year}H`;
    }

    // Direct string fallback
    const raw = formatter.format(d);
    return raw.replace(/\s*AH$/, 'H').trim();
  } catch (err) {
    return '';
  }
}

/**
 * Formats a Gregorian date into human-readable full date.
 * Example output: "Tuesday, July 21, 2026"
 * @param {Date|string|number} date
 * @param {string} [locale='en-US']
 * @returns {string}
 */
export function formatGregorianDate(date, locale = 'en-US') {
  const d = toDate(date);
  try {
    const formatter = new Intl.DateTimeFormat(locale, {
      weekday: 'long',
      month: 'long',
      day: 'numeric',
      year: 'numeric'
    });
    return formatter.format(d);
  } catch (err) {
    return d.toDateString();
  }
}

/**
 * Detects whether a given date falls within the holy month of Ramadan.
 * @param {Date|string|number} date
 * @returns {boolean}
 */
export function isRamadan(date) {
  const d = toDate(date);
  try {
    // 1. Check numeric month part
    const numFormatter = new Intl.DateTimeFormat('en-US-u-ca-islamic-umalqura', {
      month: 'numeric'
    });
    const parts = numFormatter.formatToParts(d);
    const mPart = parts.find(p => p.type === 'month')?.value;
    if (mPart && parseInt(mPart, 10) === 9) {
      return true;
    }

    // 2. Check localized month name
    const nameFormatter = new Intl.DateTimeFormat('en-US-u-ca-islamic-umalqura', {
      month: 'long'
    });
    const nameStr = nameFormatter.format(d).toLowerCase();
    if (nameStr.includes('ramadan') || nameStr.includes('ramaḍān') || nameStr.includes('رمضان')) {
      return true;
    }

    return false;
  } catch (err) {
    return false;
  }
}

/**
 * Returns comprehensive Hijri and Gregorian calendar metadata for a given date.
 * @param {Date|string|number} date
 * @param {string} [locale='en-US']
 * @returns {{
 *   day: number,
 *   month: number,
 *   monthName: string,
 *   monthNameAr: string,
 *   year: number,
 *   formatted: string,
 *   isRamadan: boolean,
 *   gregorianFormatted: string
 * }}
 */
export function getHijriDate(date, locale = 'en-US') {
  const d = toDate(date);
  const formatted = formatHijriDate(d, locale);
  const gregorianFormatted = formatGregorianDate(d, locale);
  const ramadan = isRamadan(d);

  let dayNum = 1;
  let monthNum = 1;
  let yearNum = 1448;

  try {
    const numFormatter = new Intl.DateTimeFormat('en-US-u-ca-islamic-umalqura', {
      day: 'numeric',
      month: 'numeric',
      year: 'numeric'
    });
    const parts = numFormatter.formatToParts(d);
    dayNum = parseInt(parts.find(p => p.type === 'day')?.value || '1', 10);
    monthNum = parseInt(parts.find(p => p.type === 'month')?.value || '1', 10);
    yearNum = parseInt(parts.find(p => p.type === 'year')?.value || '1448', 10);
  } catch (e) {
    // Fallback if parts parsing fails
  }

  const monthMeta = HIJRI_MONTHS[monthNum - 1] || HIJRI_MONTHS[0];

  return {
    day: dayNum,
    month: monthNum,
    monthName: monthMeta.en,
    monthNameAr: monthMeta.ar,
    year: yearNum,
    formatted,
    isRamadan: ramadan,
    gregorianFormatted
  };
}
