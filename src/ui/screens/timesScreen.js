/**
 * Times Screen Component
 * Hero active prayer card with animated SVG scene, dynamic real-time countdown,
 * progress bar, prayer schedule table with active dot and past prayer dimming,
 * location and Hijri date header, and Qibla bearing card.
 */

import { renderScene } from '../components/scenes.js';
import { formatTime, PRAYER_NAMES, PRAYER_COLORS, PRAYER_KEYS, Prayer } from '../../core/types.js';
import { formatHijriDate, formatGregorianDate } from '../../services/hijriService.js';
import { AUTHORITY_METADATA } from '../../core/authorities.js';

const DISPLAY_PRAYERS = [
  Prayer.Fajr,
  Prayer.Sunrise,
  Prayer.Dhuhr,
  Prayer.Asr,
  Prayer.Maghrib,
  Prayer.Isha
];

/**
 * Formats date into short format matching prototype: "Tue, July 21, 2026"
 * @param {Date} date
 * @returns {string}
 */
function formatShortDate(date) {
  try {
    const d = date instanceof Date && !isNaN(date.getTime()) ? date : new Date();
    const weekday = new Intl.DateTimeFormat('en-US', { weekday: 'short' }).format(d);
    const month = new Intl.DateTimeFormat('en-US', { month: 'long' }).format(d);
    const day = d.getDate();
    const year = d.getFullYear();
    return `${weekday}, ${month} ${day}, ${year}`;
  } catch (e) {
    return date ? date.toDateString() : '';
  }
}

/**
 * Renders the Times Screen markup.
 *
 * @param {Object} state - Application state
 * @returns {string} HTML markup
 */
export function renderTimesScreen(state) {
  const location = state?.location || { name: 'New York, NY', timezone: 'America/New_York' };
  const schedule = state?.schedule || {};
  const theme = state?.theme === 'light' ? 'light' : 'dark';
  const language = state?.language || 'both';
  const sceneImagesEnabled = state?.sceneImagesEnabled !== false;

  const evaluationDate = schedule.date instanceof Date ? schedule.date : new Date();
  const gregorianStr = formatShortDate(evaluationDate);
  const hijriStr = schedule.hijriDateString || formatHijriDate(evaluationDate);

  // Authority badge text (e.g. ISNA, MWL, etc.)
  const authorityKey = state?.calculation?.authority || 'NorthAmerica';
  const authMeta = AUTHORITY_METADATA[authorityKey];
  let authBadge = 'ISNA';
  if (authorityKey === 'NorthAmerica') authBadge = 'ISNA';
  else if (authorityKey === 'MuslimWorldLeague') authBadge = 'MWL';
  else if (authorityKey === 'Egyptian') authBadge = 'EGAS';
  else if (authorityKey === 'UmmAlQura') authBadge = 'Makkah';
  else if (authorityKey === 'Karachi') authBadge = 'Karachi';
  else if (authMeta?.name) {
    authBadge = authMeta.name.split(' ')[0];
  }

  // Active & Next prayer calculation
  const currentPrayerKey = schedule.currentPrayer || Prayer.Dhuhr;
  const nextPrayerKey = schedule.nextPrayer || Prayer.Asr;
  const countdownFormatted = schedule.timeRemainingFormatted || 'in 0m';
  const progressPercent = Math.min(100, Math.max(0, schedule.progressPercent || 0));

  // Current prayer accent color
  const palette = PRAYER_COLORS[theme] || PRAYER_COLORS.dark;
  const activeAccent = palette[currentPrayerKey] || palette.dhuhr;

  // Active prayer display titles
  const currentNames = PRAYER_NAMES[currentPrayerKey] || { en: 'Dhuhr', ar: 'الظهر' };
  const nextNames = PRAYER_NAMES[nextPrayerKey] || { en: 'Asr', ar: 'العصر' };

  // Formatted times
  const tz = location.timezone;
  const currentPrayerTime = schedule[currentPrayerKey] instanceof Date
    ? formatTime(schedule[currentPrayerKey], { timezone: tz })
    : '';
  const nextPrayerTime = schedule[nextPrayerKey] instanceof Date
    ? formatTime(schedule[nextPrayerKey], { timezone: tz })
    : '';

  // SVG Scene preview
  const sceneSvg = renderScene(currentPrayerKey, {
    width: 150,
    height: 162,
    enabled: sceneImagesEnabled,
    className: 'hero-scene-preview'
  });

  // Schedule Table rows
  const prayerIndices = {
    fajr: 0,
    sunrise: 1,
    dhuhr: 2,
    asr: 3,
    maghrib: 4,
    isha: 5
  };
  const activeIndex = prayerIndices[currentPrayerKey] ?? 2;

  const scheduleRowsMarkup = DISPLAY_PRAYERS.map((prayerKey) => {
    const idx = prayerIndices[prayerKey];
    const isPast = idx < activeIndex;
    const isActive = idx === activeIndex;
    const isUpcoming = idx > activeIndex;

    const names = PRAYER_NAMES[prayerKey] || { en: prayerKey, ar: '' };
    const pDate = schedule[prayerKey];
    const formattedTime = pDate instanceof Date ? formatTime(pDate, { timezone: tz }) : '--:--';

    // Dot indicator
    let dotMarkup = '<span class="schedule-dot-spacer"></span>';
    if (isActive) {
      dotMarkup = `<span class="schedule-dot" style="background: ${activeAccent}"></span>`;
    }

    // Language typography
    let nameMarkup = '';
    if (language === 'arabic') {
      nameMarkup = `<div lang="ar" class="schedule-name-ar" style="font-size: 16px;">${names.ar}</div>`;
    } else if (language === 'english') {
      nameMarkup = `<div class="schedule-name-en">${names.en}</div>`;
    } else {
      nameMarkup = `
        <div>
          <div class="schedule-name-en">${names.en}</div>
          <div lang="ar" class="schedule-name-ar">${names.ar}</div>
        </div>
      `;
    }

    // Bell notification icon (Sunrise does not have adhan notification bell)
    let bellMarkup = '<span style="width: 16px; display: inline-block;"></span>';
    if (prayerKey !== Prayer.Sunrise) {
      let bellStroke = 'var(--text-secondary-alt)';
      if (isActive) bellStroke = activeAccent;
      else if (isPast) bellStroke = 'var(--text-dimmed)';

      bellMarkup = `
        <button type="button" class="btn-toggle-reminder" data-prayer="${prayerKey}" aria-label="Toggle ${names.en} notification">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="${bellStroke}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z"/>
            <path d="M10 21h4"/>
          </svg>
        </button>
      `;
    }

    let rowClass = 'schedule-row';
    if (isActive) rowClass += ' active';
    else if (isPast) rowClass += ' past';
    else rowClass += ' upcoming';

    return `
      <div class="${rowClass}" data-prayer="${prayerKey}">
        <div class="schedule-row-left">
          ${dotMarkup}
          ${nameMarkup}
        </div>
        <div class="schedule-row-right">
          <span>${formattedTime}</span>
          ${bellMarkup}
        </div>
      </div>
    `;
  }).join('');

  // Qibla direction card content
  const qiblaDisplay = schedule.qiblaCardinal || `${Math.round(schedule.qiblaBearing || 58)}° NE`;

  return `
    <div class="screen-scroll-container times-screen-view">
      <!-- Location & Date Header -->
      <div class="location-header">
        <div>
          <button type="button" id="btn-times-location" class="location-pill-btn" aria-label="Select location">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="${palette.dhuhr}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z"/>
              <circle cx="12" cy="10" r="2.5"/>
            </svg>
            <span>${location.name}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 9l6 6 6-6"/>
            </svg>
          </button>
          <div class="location-date-sub">${gregorianStr} · ${hijriStr}</div>
        </div>
        <button type="button" id="btn-times-authority" class="authority-badge" aria-label="Calculation method: ${authBadge}">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M4 7h9M19 7h1M4 17h1M11 17h9"/>
            <circle cx="16" cy="7" r="2.5"/>
            <circle cx="8" cy="17" r="2.5"/>
          </svg>
          <span>${authBadge}</span>
        </button>
      </div>

      <!-- Hero Active Prayer Card -->
      <div class="card hero-card">
        ${sceneSvg}
        <div class="hero-content">
          <button type="button" class="hero-bell-btn" id="btn-hero-bell" aria-label="Prayer notification bell">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-primary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z"/>
              <path d="M10 21h4"/>
            </svg>
          </button>
          <div>
            <div class="hero-tag" style="color: ${activeAccent}">${currentNames.en}</div>
            <div lang="ar" class="hero-arabic-title">${currentNames.ar}</div>
            <div class="hero-next-row">
              <span lang="ar" class="hero-next-arabic">${nextNames.ar}</span>
              <span class="hero-next-time">${nextPrayerTime}</span>
              <span class="hero-countdown">${countdownFormatted}</span>
            </div>
            <div class="hero-progress-track">
              <div class="hero-progress-fill" style="width: ${progressPercent}%; background: ${activeAccent}"></div>
            </div>
          </div>
          <div class="hero-since-footer">${currentPrayerTime ? `Since ${currentPrayerTime}` : ''}</div>
        </div>
      </div>

      <!-- Prayer Schedule Table Card -->
      <div class="card-compact schedule-table-card">
        ${scheduleRowsMarkup}
      </div>

      <!-- Qibla Bearing Card -->
      <button type="button" id="btn-times-qibla" class="card-compact qibla-card" aria-label="Qibla direction: ${qiblaDisplay}">
        <div class="qibla-card-left">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="${palette.dhuhr}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9"/>
            <path d="M15.5 8.5l-2 5-5 2 2-5z"/>
          </svg>
          <span>Qibla direction</span>
        </div>
        <div class="qibla-card-right">
          <span>${qiblaDisplay}</span>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M9 6l6 6-6 6"/>
          </svg>
        </div>
      </button>
    </div>
  `.trim();
}

/**
 * Attaches interactive listeners to Times screen element.
 *
 * @param {HTMLElement} container
 * @param {Object} callbacks
 * @param {Function} [callbacks.onNavigate]
 * @param {Function} [callbacks.onToggleReminder]
 */
export function attachTimesScreenListeners(container, callbacks = {}) {
  if (!container) return;

  const locBtn = container.querySelector('#btn-times-location');
  if (locBtn && typeof callbacks.onNavigate === 'function') {
    locBtn.onclick = () => callbacks.onNavigate('location');
  }

  const authBtn = container.querySelector('#btn-times-authority');
  if (authBtn && typeof callbacks.onNavigate === 'function') {
    authBtn.onclick = () => callbacks.onNavigate('calculation');
  }

  const qiblaBtn = container.querySelector('#btn-times-qibla');
  if (qiblaBtn && typeof callbacks.onNavigate === 'function') {
    qiblaBtn.onclick = () => callbacks.onNavigate('qibla');
  }

  const heroBell = container.querySelector('#btn-hero-bell');
  if (heroBell && typeof callbacks.onToggleReminder === 'function') {
    heroBell.onclick = () => callbacks.onToggleReminder();
  }

  const rowReminderBtns = container.querySelectorAll('.btn-toggle-reminder');
  rowReminderBtns.forEach(btn => {
    btn.onclick = (e) => {
      e.stopPropagation();
      const prayer = btn.getAttribute('data-prayer');
      if (typeof callbacks.onToggleReminder === 'function') {
        callbacks.onToggleReminder(prayer);
      }
    };
  });
}
