/**
 * Core Type Definitions, Enums, and Astronomical Calculation Helper Functions
 * Faithful to PROJECT.md § Interface Contracts
 */

export const Prayer = Object.freeze({
  None: 'none',
  Fajr: 'fajr',
  Sunrise: 'sunrise',
  Dhuhr: 'dhuhr',
  Asr: 'asr',
  Maghrib: 'maghrib',
  Isha: 'isha'
});

export const PRAYER_KEYS = Object.freeze([
  Prayer.Fajr,
  Prayer.Sunrise,
  Prayer.Dhuhr,
  Prayer.Asr,
  Prayer.Maghrib,
  Prayer.Isha
]);

export const PRAYER_NAMES = Object.freeze({
  [Prayer.Fajr]: { en: 'Fajr', ar: 'الفجر' },
  [Prayer.Sunrise]: { en: 'Sunrise', ar: 'الشروق' },
  [Prayer.Dhuhr]: { en: 'Dhuhr', ar: 'الظهر' },
  [Prayer.Asr]: { en: 'Asr', ar: 'العصر' },
  [Prayer.Maghrib]: { en: 'Maghrib', ar: 'المغرب' },
  [Prayer.Isha]: { en: 'Isha', ar: 'العشاء' }
});

export const PRAYER_COLORS = Object.freeze({
  dark: {
    [Prayer.Fajr]: '#E8A0BF',
    [Prayer.Sunrise]: '#A1A1A6',
    [Prayer.Dhuhr]: '#8FD0FF',
    [Prayer.Asr]: '#F2B15A',
    [Prayer.Maghrib]: '#FF7A59',
    [Prayer.Isha]: '#8E9CFF'
  },
  light: {
    [Prayer.Fajr]: '#B83A72',
    [Prayer.Sunrise]: '#6E6E73',
    [Prayer.Dhuhr]: '#1569B0',
    [Prayer.Asr]: '#9A5B00',
    [Prayer.Maghrib]: '#C23B1F',
    [Prayer.Isha]: '#4553C7'
  }
});

export const Madhab = Object.freeze({
  Shafi: 'shafi',
  Hanafi: 'hanafi',
  Standard: 'shafi'
});

export const HighLatitudeRule = Object.freeze({
  MiddleOfTheNight: 'middleofthenight',
  SeventhOfTheNight: 'seventhofthenight',
  TwilightAngle: 'twilightangle'
});

/**
 * Clamps a manual time adjustment value between specified limits (default -60 to +60 minutes).
 * @param {number} value
 * @param {number} min
 * @param {number} max
 * @returns {number} Clamped integer minutes
 */
export function clampAdjustment(value, min = -60, max = 60) {
  const num = typeof value === 'number' ? Math.round(value) : parseInt(value, 10);
  if (isNaN(num)) return 0;
  return Math.min(max, Math.max(min, num));
}

/**
 * Formats time remaining in seconds into human-readable countdown string.
 * Example: 18360s -> "in 5h 6m", 180s -> "in 3m", 0s -> "in 0m"
 * @param {number} diffSeconds
 * @returns {string} Formatted countdown string
 */
export function formatTimeRemaining(diffSeconds) {
  if (diffSeconds == null || isNaN(diffSeconds) || diffSeconds <= 0) {
    return 'in 0m';
  }
  const totalMinutes = Math.floor(diffSeconds / 60);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;

  if (hours > 0) {
    return `in ${hours}h ${minutes}m`;
  }
  return `in ${minutes}m`;
}

/**
 * Formats a Date object according to time zone and 12h/24h preferences.
 * @param {Date} date
 * @param {Object} [options]
 * @param {string} [options.timezone] - IANA time zone (e.g. 'America/New_York')
 * @param {boolean} [options.use24h=false]
 * @param {string} [options.locale='en-US']
 * @returns {string} Formatted time string
 */
export function formatTime(date, options = {}) {
  if (!(date instanceof Date) || isNaN(date.getTime())) {
    return '--:--';
  }
  const { timezone, use24h = false, locale = 'en-US' } = options;

  const intlOptions = {
    hour: 'numeric',
    minute: '2-digit',
    hour12: !use24h
  };
  if (timezone) {
    intlOptions.timeZone = timezone;
  }

  // en-GB gives 24h format with zero-padded hour if use24h is true
  const effectiveLocale = use24h ? 'en-GB' : locale;
  return date.toLocaleTimeString(effectiveLocale, intlOptions);
}

/**
 * Formats a Hijri date using native standard Intl.DateTimeFormat (Umm al-Qura lunar calendar).
 * Example output: "6 Safar 1448H"
 * @param {Date} date
 * @param {string} [locale='en-US']
 * @returns {string} Formatted Hijri date
 */
export function formatHijriDate(date, locale = 'en-US') {
  if (!(date instanceof Date) || isNaN(date.getTime())) {
    return '';
  }
  try {
    const formatter = new Intl.DateTimeFormat(`${locale}-u-ca-islamic-umalqura`, {
      day: 'numeric',
      month: 'long',
      year: 'numeric'
    });
    // Format returns e.g. "Safar 6, 1448 AH" or "6 Safar 1448 AH"
    const raw = formatter.format(date);
    // Standardize to "Day Month YearH"
    return raw.replace(/\s*AH$/, 'H');
  } catch (err) {
    // Fallback if calendar extension not supported
    return '';
  }
}

/**
 * Calculates current progress percentage between prayer start and end times.
 * @param {Date|number} current
 * @param {Date|number} start
 * @param {Date|number} end
 * @returns {number} Progress percentage from 0 to 100
 */
export function calculateProgress(current, start, end) {
  const c = current instanceof Date ? current.getTime() : Number(current);
  const s = start instanceof Date ? start.getTime() : Number(start);
  const e = end instanceof Date ? end.getTime() : Number(end);

  if (isNaN(c) || isNaN(s) || isNaN(e) || e <= s) {
    return 0;
  }
  if (c <= s) return 0;
  if (c >= e) return 100;

  const pct = ((c - s) / (e - s)) * 100;
  return Math.min(100, Math.max(0, Number(pct.toFixed(1))));
}
