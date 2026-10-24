/**
 * Calculation Method Screen Component
 * Live prayer preview strip, authority radio list (12 authorities with degree details),
 * Asr segmented toggle (Standard vs Hanafi), and High Latitude rule picker.
 */

import { formatTime, Madhab } from '../../core/types.js';
import { AUTHORITY_METADATA, AUTHORITIES } from '../../core/authorities.js';
import { setCalculationSettings } from '../../store/state.js';

// Authority display definitions
const PRIMARY_AUTHORITIES = [
  { id: 'MuslimWorldLeague', name: 'Muslim World League', degrees: 'Fajr 18° · Isha 17°' },
  { id: 'NorthAmerica', name: 'Islamic Society of North America', degrees: 'Fajr 15° · Isha 15°' },
  { id: 'Egyptian', name: 'Egyptian General Authority', degrees: 'Fajr 19.5° · Isha 17.5°' },
  { id: 'UmmAlQura', name: 'Umm al-Qura, Makkah', degrees: 'Fajr 18.5° · Isha 90 min after Maghrib' },
  { id: 'Karachi', name: 'Univ. of Islamic Sciences, Karachi', degrees: 'Fajr 18° · Isha 18°' },
  { id: 'MoonsightingCommittee', name: 'Moonsighting Committee', degrees: 'Seasonal adjustment' }
];

const EXTENDED_AUTHORITIES = [
  { id: 'Turkey', name: 'Diyanet İşleri Başkanlığı (Turkey)', degrees: 'Fajr 18° · Isha 17°' },
  { id: 'Dubai', name: 'Dubai / United Arab Emirates', degrees: 'Fajr 18.2° · Isha 18.2°' },
  { id: 'Kuwait', name: 'Kuwait Ministry of Awqaf', degrees: 'Fajr 18° · Isha 17.5°' },
  { id: 'Qatar', name: 'Qatar Ministry of Awqaf', degrees: 'Fajr 18° · Isha 90 min' },
  { id: 'Singapore', name: 'Majlis Ugama Islam Singapura (MUIS)', degrees: 'Fajr 20° · Isha 18°' },
  { id: 'Tehran', name: 'Institute of Geophysics, Tehran', degrees: 'Fajr 17.7° · Isha 14°' }
];

const HIGH_LAT_RULES = [
  { id: 'twilightAngle', label: 'Angle-based' },
  { id: 'middleOfTheNight', label: 'Middle of the night' },
  { id: 'seventhOfTheNight', label: 'One-seventh' }
];

/**
 * Formats time for preview strip into short format "4:10", "1:03", etc.
 * @param {Date} date
 * @param {string} timezone
 * @returns {string}
 */
function formatShortTime(date, timezone) {
  if (!(date instanceof Date) || isNaN(date.getTime())) return '--:--';
  const full = formatTime(date, { timezone });
  // Strip AM/PM suffix for the compact preview strip matching prototype
  return full.replace(/\s*[AP]M$/i, '').trim();
}

/**
 * Renders Calculation Method Screen.
 *
 * @param {Object} state - Application state
 * @param {boolean} [showAllMethods=false] - Whether extended authorities are displayed
 * @returns {string} HTML markup
 */
export function renderCalculationScreen(state, showAllMethods = false) {
  const calculation = state?.calculation || {};
  const location = state?.location || { name: 'New York, NY', timezone: 'America/New_York' };
  const schedule = state?.schedule || {};
  const tz = location.timezone;

  const currentAuthority = calculation.authority || 'NorthAmerica';
  const currentMadhab = calculation.madhab || Madhab.Shafi;
  const currentHighLat = calculation.highLatitudeRule || 'twilightAngle';

  // Preview strip times
  const fajrTime = formatShortTime(schedule.fajr, tz);
  const dhuhrTime = formatShortTime(schedule.dhuhr, tz);
  const asrTime = formatShortTime(schedule.asr, tz);
  const maghribTime = formatShortTime(schedule.maghrib, tz);
  const ishaTime = formatShortTime(schedule.isha, tz);

  // Authority radio rows
  const activeAuthoritiesList = showAllMethods
    ? [...PRIMARY_AUTHORITIES, ...EXTENDED_AUTHORITIES]
    : PRIMARY_AUTHORITIES;

  const theme = state?.theme === 'light' ? 'light' : 'dark';
  const checkmarkColor = theme === 'light' ? '#FFFFFF' : '#0A0A0B';

  const radioRowsMarkup = activeAuthoritiesList.map(auth => {
    const isSelected = auth.id === currentAuthority;
    return `
      <div class="authority-radio-item ${isSelected ? 'selected' : ''}" data-authority="${auth.id}" role="radio" aria-checked="${isSelected}">
        <div>
          <div class="authority-info-name">${auth.name}</div>
          <div class="authority-info-sub">${auth.degrees}</div>
        </div>
        <div class="radio-indicator ${isSelected ? 'selected' : ''}">
          ${isSelected ? `
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="${checkmarkColor}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12l5 5 9-10"/>
            </svg>
          ` : ''}
        </div>
      </div>
    `;
  }).join('');

  // Asr description
  const isStandardAsr = currentMadhab === Madhab.Shafi || currentMadhab === 'standard';
  const asrDesc = isStandardAsr
    ? "Shadow length equals 1× the object (Shafi'i, Maliki, Hanbali)."
    : "Shadow length equals 2× the object (Hanafi).";

  // High latitude rule label
  const activeHighLatRule = HIGH_LAT_RULES.find(r => r.id === currentHighLat) || HIGH_LAT_RULES[0];

  return `
    <div class="screen-scroll-container calculation-screen-view">
      <!-- Top Navigation Bar -->
      <div class="screen-top-bar">
        <button type="button" id="btn-calc-back" class="nav-back-btn" aria-label="Back to times">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M15 6l-6 6 6 6"/>
          </svg>
        </button>
        <div class="screen-title">Calculation Method</div>
        <div class="nav-spacer"></div>
      </div>

      <!-- Live Time Preview Strip -->
      <div class="card-compact preview-strip-card">
        <div class="preview-strip-header">Preview · ${location.name}</div>
        <div class="preview-strip-grid">
          <div class="preview-strip-col">
            <div class="preview-prayer-name">Fajr</div>
            <div class="preview-prayer-time">${fajrTime}</div>
          </div>
          <div class="preview-strip-col">
            <div class="preview-prayer-name">Dhuhr</div>
            <div class="preview-prayer-time">${dhuhrTime}</div>
          </div>
          <div class="preview-strip-col">
            <div class="preview-prayer-name">Asr</div>
            <div class="preview-prayer-time">${asrTime}</div>
          </div>
          <div class="preview-strip-col">
            <div class="preview-prayer-name">Maghrib</div>
            <div class="preview-prayer-time">${maghribTime}</div>
          </div>
          <div class="preview-strip-col">
            <div class="preview-prayer-name">Isha</div>
            <div class="preview-prayer-time">${ishaTime}</div>
          </div>
        </div>
      </div>

      <!-- Section: METHOD -->
      <div class="section-header-title">METHOD</div>
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <div class="authority-radio-list" role="radiogroup" aria-label="Calculation Authorities">
          ${radioRowsMarkup}
        </div>
        <button type="button" id="btn-toggle-more-methods" class="more-methods-btn" aria-expanded="${showAllMethods}">
          <span>${showAllMethods ? 'Show fewer methods' : 'More methods'}</span>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M9 6l6 6-6 6"/>
          </svg>
        </button>
      </div>

      <!-- Section: ASR CALCULATION -->
      <div class="section-header-title">ASR CALCULATION</div>
      <div class="card-compact" style="padding: 12px 16px; flex-shrink: 0;">
        <div class="segmented-control" role="group" aria-label="Asr juristic calculation method">
          <button type="button" id="btn-asr-standard" class="segmented-btn ${isStandardAsr ? 'active' : ''}" data-asr="shafi" aria-pressed="${isStandardAsr}">Standard</button>
          <button type="button" id="btn-asr-hanafi" class="segmented-btn ${!isStandardAsr ? 'active' : ''}" data-asr="hanafi" aria-pressed="${!isStandardAsr}">Hanafi</button>
        </div>
        <div class="control-caption">${asrDesc}</div>
      </div>

      <!-- Section: HIGH LATITUDE RULE -->
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <button type="button" id="btn-high-latitude-rule" class="settings-nav-row" style="width: 100%; border: 0;" aria-label="High latitude rule: ${activeHighLatRule.label}">
          <div class="settings-row-title">High latitude rule</div>
          <div class="settings-row-value">
            <span>${activeHighLatRule.label}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>
      </div>
    </div>
  `.trim();
}

/**
 * Attaches interactive listeners to Calculation screen element.
 *
 * @param {HTMLElement} container
 * @param {Object} callbacks
 * @param {Function} [callbacks.onBack]
 * @param {Function} [callbacks.onToggleMoreMethods]
 * @param {Function} [callbacks.onSelectAuthority]
 * @param {Function} [callbacks.onSelectMadhab]
 * @param {Function} [callbacks.onSelectHighLatRule]
 */
export function attachCalculationScreenListeners(container, callbacks = {}) {
  if (!container) return;

  const backBtn = container.querySelector('#btn-calc-back');
  if (backBtn && typeof callbacks.onBack === 'function') {
    backBtn.onclick = () => callbacks.onBack();
  }

  const moreBtn = container.querySelector('#btn-toggle-more-methods');
  if (moreBtn && typeof callbacks.onToggleMoreMethods === 'function') {
    moreBtn.onclick = () => callbacks.onToggleMoreMethods();
  }

  // Radio authority items
  const radioItems = container.querySelectorAll('.authority-radio-item');
  radioItems.forEach(item => {
    item.onclick = () => {
      const authId = item.getAttribute('data-authority');
      if (authId) {
        setCalculationSettings({ authority: authId });
        if (typeof callbacks.onSelectAuthority === 'function') {
          callbacks.onSelectAuthority(authId);
        }
      }
    };
  });

  // Asr buttons
  const asrStdBtn = container.querySelector('#btn-asr-standard');
  const asrHanafiBtn = container.querySelector('#btn-asr-hanafi');

  if (asrStdBtn) {
    asrStdBtn.onclick = () => {
      setCalculationSettings({ madhab: Madhab.Shafi });
      if (typeof callbacks.onSelectMadhab === 'function') {
        callbacks.onSelectMadhab(Madhab.Shafi);
      }
    };
  }

  if (asrHanafiBtn) {
    asrHanafiBtn.onclick = () => {
      setCalculationSettings({ madhab: Madhab.Hanafi });
      if (typeof callbacks.onSelectMadhab === 'function') {
        callbacks.onSelectMadhab(Madhab.Hanafi);
      }
    };
  }

  // High latitude rule cycle button
  const highLatBtn = container.querySelector('#btn-high-latitude-rule');
  if (highLatBtn) {
    highLatBtn.onclick = () => {
      if (typeof callbacks.onSelectHighLatRule === 'function') {
        callbacks.onSelectHighLatRule();
      }
    };
  }
}
