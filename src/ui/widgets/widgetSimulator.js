/**
 * Home-Screen Widget Simulator Component (Milestone M4)
 * Faithful reproduction of azan-widgets-dark.html and azan-widgets-light.html
 *
 * Implements 4x2 AppWidget (380x180px, 20px squircle corners) with:
 * - "Now" Mode: Left 140x148 animated/still SVG scene, right prayer details, countdown & progress bar
 * - "All Prayers" Mode: 2-column prayer schedule table with past dimming & active highlight dot
 * - Strict Dark & Light token fidelity
 * - Real-time synchronization with reactive state store
 */

import { renderScene } from '../components/scenes.js';
import { PRAYER_NAMES, PRAYER_COLORS } from '../../core/types.js';

/**
 * Returns prayer accent color based on theme.
 * @param {string} prayerKey
 * @param {string} theme - 'dark' | 'light'
 * @returns {string} Hex color
 */
export function getWidgetAccentColor(prayerKey, theme = 'dark') {
  const isLight = theme === 'light';
  const accents = isLight ? {
    fajr: '#B83A72',
    sunrise: '#B83A72',
    dhuhr: '#1569B0',
    asr: '#9A5B00',
    maghrib: '#C23B1F',
    isha: '#4553C7'
  } : {
    fajr: '#E8A0BF',
    sunrise: '#E8A0BF',
    dhuhr: '#8FD0FF',
    asr: '#F2B15A',
    maghrib: '#FF7A59',
    isha: '#8E9CFF'
  };
  return accents[prayerKey?.toLowerCase()] || (isLight ? '#1569B0' : '#8FD0FF');
}

/**
 * Renders the 4x2 Home-screen Widget in "Now" mode.
 * @param {Object} state - Full AppState
 * @param {Object} options
 * @param {string} [options.theme] - 'dark' | 'light'
 * @param {boolean} [options.animated=true]
 * @returns {string} HTML markup
 */
export function renderNowWidget(state, options = {}) {
  const schedule = state?.schedule || {};
  const theme = options.theme || state?.theme || 'dark';
  const isLight = theme === 'light';

  const active = schedule.activePrayer || { key: 'dhuhr', name: 'Dhuhr', arabicName: 'الظهر' };
  const next = schedule.nextPrayer || { key: 'asr', name: 'Asr', arabicName: 'العصر', formattedTime: '6:09 PM', countdownText: 'in 5h 6m' };
  const activeKey = (active.key || 'dhuhr').toLowerCase();
  const nextKey = (next.key || 'asr').toLowerCase();
  const accentColor = getWidgetAccentColor(activeKey, theme);
  const progressPercent = Math.min(100, Math.max(0, schedule.progress || 25));

  const cityName = state?.location?.name || 'New York, NY';
  const hijriStr = schedule.hijriDate || '6 Safar 1448H';
  const footerText = `${hijriStr} · ${cityName}`;

  // Theme-specific styles
  const cardBg = isLight ? '#FFFFFF' : '#1C1C1E';
  const cardBorder = isLight ? 'rgba(0, 0, 0, 0.08)' : 'rgba(255, 255, 255, 0.08)';
  const cardShadow = isLight ? '0 10px 30px rgba(0, 0, 0, 0.08)' : '0 10px 30px rgba(0, 0, 0, 0.45)';
  const textColor = isLight ? '#1C1C1E' : '#FFFFFF';
  const tabActiveBg = isLight ? '#E5E5EA' : '#3A3A3C';
  const tabInactiveColor = isLight ? '#6E6E73' : '#98989D';
  const secondaryNextColor = isLight ? '#6E6E73' : '#98989D';
  const arabicNextColor = isLight ? '#3A3A3C' : '#D1D1D6';
  const progressTrackBg = isLight ? 'rgba(0, 0, 0, 0.08)' : 'rgba(255, 255, 255, 0.14)';
  const footerColor = isLight ? '#8A8A8E' : '#8E8E93';

  // SVG Scene
  const sceneSvg = renderScene(activeKey, {
    width: 140,
    height: 148,
    borderRadius: '12px',
    animated: options.animated !== false
  });

  return `
    <div class="azan-widget azan-widget-now" data-widget-mode="now" data-theme="${theme}" style="width: 380px; height: 180px; box-sizing: border-box; border-radius: 20px; corner-shape: squircle; background: ${cardBg}; border: 1px solid ${cardBorder}; box-shadow: ${cardShadow}; color: ${textColor}; padding: 14px 18px; display: flex; gap: 14px; font-family: 'Figtree', sans-serif; user-select: none;">
      <!-- Scene card on the left -->
      ${sceneSvg}

      <!-- Details panel on the right -->
      <div style="flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: space-between;">
        <!-- Tabs: Now (active) / All Prayers -->
        <div style="display: flex; align-items: center; gap: 6px;">
          <button class="widget-tab-btn" data-mode="now" aria-pressed="true" style="height: 30px; padding: 0 14px; border-radius: 8px; background: ${tabActiveBg}; color: ${textColor}; font-size: 12px; font-weight: 600; cursor: pointer; border: 0;">Now</button>
          <button class="widget-tab-btn" data-mode="all" aria-pressed="false" style="height: 30px; padding: 0 10px; border-radius: 8px; background: transparent; color: ${tabInactiveColor}; font-size: 12px; font-weight: 600; cursor: pointer; border: 0;">All Prayers</button>
        </div>

        <!-- Current & Next Prayer info -->
        <div>
          <div style="font-size: 10px; font-weight: 700; letter-spacing: 0.16em; text-align: right; color: ${accentColor}; text-transform: uppercase;">${active.name || activeKey}</div>
          <div lang="ar" style="font-family: 'Amiri', serif; font-size: 38px; text-align: right; font-weight: 700; line-height: 1.15;">${active.arabicName || PRAYER_NAMES[activeKey]?.ar || 'الظهر'}</div>
          <div style="display: flex; align-items: baseline; gap: 7px; justify-content: flex-end; font-size: 13px; margin-top: 2px; white-space: nowrap;">
            <span lang="ar" style="font-family: 'Amiri', serif; font-size: 16px; color: ${arabicNextColor};">${next.arabicName || PRAYER_NAMES[nextKey]?.ar || 'العصر'}</span>
            <span style="color: ${secondaryNextColor}; font-variant-numeric: tabular-nums;">${next.formattedTime || '6:09 PM'}</span>
            <span style="color: ${textColor}; font-weight: 600;">${next.countdownText || 'in 5h 6m'}</span>
          </div>
          <div style="height: 4px; border-radius: 2px; background: ${progressTrackBg}; margin-top: 8px; overflow: hidden;">
            <div style="width: ${progressPercent}%; height: 4px; border-radius: 2px; background: ${accentColor}; transition: width 0.3s ease;"></div>
          </div>
        </div>

        <!-- Footer: Hijri date + city -->
        <div style="font-size: 11px; color: ${footerColor}; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">${footerText}</div>
      </div>
    </div>
  `.trim();
}

/**
 * Renders the 4x2 Home-screen Widget in "All Prayers" mode.
 * @param {Object} state - Full AppState
 * @param {Object} options
 * @param {string} [options.theme] - 'dark' | 'light'
 * @returns {string} HTML markup
 */
export function renderAllPrayersWidget(state, options = {}) {
  const schedule = state?.schedule || {};
  const theme = options.theme || state?.theme || 'dark';
  const isLight = theme === 'light';

  const prayers = schedule.prayers || [
    { key: 'fajr', name: 'Fajr', formattedTime: '4:10 AM', isCurrent: false, hasPassed: true },
    { key: 'sunrise', name: 'Sunrise', formattedTime: '5:43 AM', isCurrent: false, hasPassed: true },
    { key: 'dhuhr', name: 'Dhuhr', formattedTime: '1:03 PM', isCurrent: true, hasPassed: false },
    { key: 'asr', name: 'Asr', formattedTime: '6:09 PM', isCurrent: false, hasPassed: false },
    { key: 'maghrib', name: 'Maghrib', formattedTime: '8:22 PM', isCurrent: false, hasPassed: false },
    { key: 'isha', name: 'Isha', formattedTime: '9:54 PM', isCurrent: false, hasPassed: false }
  ];

  const primaryAccent = isLight ? '#1569B0' : '#8FD0FF';
  const cityName = state?.location?.name || 'New York, NY';
  const dateFormatted = schedule.dateFormatted || 'July 21, 2026';
  const hijriStr = schedule.hijriDate || '6 Safar 1448H';

  // Theme-specific tokens
  const cardBg = isLight ? '#FFFFFF' : '#1C1C1E';
  const cardBorder = isLight ? 'rgba(0, 0, 0, 0.08)' : 'rgba(255, 255, 255, 0.08)';
  const cardShadow = isLight ? '0 10px 30px rgba(0, 0, 0, 0.08)' : '0 10px 30px rgba(0, 0, 0, 0.45)';
  const textColor = isLight ? '#1C1C1E' : '#FFFFFF';
  const tabActiveBg = isLight ? '#E5E5EA' : '#3A3A3C';
  const tabInactiveColor = isLight ? '#6E6E73' : '#98989D';
  const borderDivider = isLight ? 'rgba(0, 0, 0, 0.08)' : 'rgba(255, 255, 255, 0.08)';
  const pastPrayerColor = isLight ? '#A1A1A6' : '#636366';
  const upcomingPrayerColor = isLight ? '#6E6E73' : '#98989D';
  const activePillBg = isLight ? 'rgba(0, 0, 0, 0.05)' : 'rgba(255, 255, 255, 0.09)';
  const footerColor = isLight ? '#8A8A8E' : '#8E8E93';

  // Build 6 prayer list items
  const prayerRowsHtml = prayers.map((p, idx) => {
    const isCurrent = p.isCurrent;
    const hasPassed = p.hasPassed;

    if (isCurrent) {
      return `
        <div style="display: flex; justify-content: space-between; align-items: center; padding: 5px 8px; margin: 0 -8px; border-top: 1px solid transparent; border-radius: 8px; background: ${activePillBg}; color: ${textColor}; font-weight: 700;">
          <span style="display: flex; align-items: center;">
            <span style="display: inline-block; width: 6px; height: 6px; border-radius: 50%; margin-right: 8px; background: ${primaryAccent};"></span>
            ${p.name}
          </span>
          <span style="font-variant-numeric: tabular-nums;">${p.formattedTime}</span>
        </div>
      `;
    }

    const rowColor = hasPassed ? pastPrayerColor : upcomingPrayerColor;
    const borderTop = idx === 0 || idx === 3 ? '1px solid transparent' : `1px solid ${borderDivider}`;

    return `
      <div style="display: flex; justify-content: space-between; align-items: center; padding: 5px 0; border-top: ${borderTop}; color: ${rowColor}; font-weight: 500;">
        <span style="display: flex; align-items: center;">
          <span style="display: inline-block; width: 6px; margin-right: 8px;"></span>
          ${p.name}
        </span>
        <span style="font-variant-numeric: tabular-nums;">${p.formattedTime}</span>
      </div>
    `;
  }).join('');

  return `
    <div class="azan-widget azan-widget-all" data-widget-mode="all" data-theme="${theme}" style="width: 380px; height: 180px; box-sizing: border-box; border-radius: 20px; corner-shape: squircle; background: ${cardBg}; border: 1px solid ${cardBorder}; box-shadow: ${cardShadow}; color: ${textColor}; padding: 14px 20px; display: flex; flex-direction: column; justify-content: space-between; font-family: 'Figtree', sans-serif; user-select: none;">
      <!-- Header Tabs: Now / All Prayers (active) -->
      <div style="display: flex; align-items: center; gap: 6px;">
        <button class="widget-tab-btn" data-mode="now" aria-pressed="false" style="height: 30px; padding: 0 10px; border-radius: 8px; background: transparent; color: ${tabInactiveColor}; font-size: 12px; font-weight: 600; cursor: pointer; border: 0;">Now</button>
        <button class="widget-tab-btn" data-mode="all" aria-pressed="true" style="height: 30px; padding: 0 14px; border-radius: 8px; background: ${tabActiveBg}; color: ${textColor}; font-size: 12px; font-weight: 600; cursor: pointer; border: 0;">All Prayers</button>
      </div>

      <!-- 2-Column Prayer Grid -->
      <div style="display: grid; grid-template-rows: repeat(3, auto); grid-auto-flow: column; grid-template-columns: 1fr 1fr; column-gap: 28px; font-size: 14px; font-variant-numeric: tabular-nums;">
        ${prayerRowsHtml}
      </div>

      <!-- Footer: Date + Hijri Date on left, City on right -->
      <div style="display: flex; justify-content: space-between; font-size: 11px; color: ${footerColor};">
        <span>${dateFormatted} · ${hijriStr}</span>
        <span>${cityName}</span>
      </div>
    </div>
  `.trim();
}

/**
 * Universal Widget Simulator renderer.
 * Dynamically outputs either "Now" or "All Prayers" widget according to widgetMode.
 * @param {Object} state - Application state
 * @param {Object} [options]
 * @param {'now'|'all'} [options.mode] - Overrides state.widgetMode
 * @param {'dark'|'light'} [options.theme] - Overrides state.theme
 * @returns {string} HTML markup
 */
export function renderWidget(state, options = {}) {
  const mode = options.mode || state?.widgetMode || 'now';
  if (mode === 'all') {
    return renderAllPrayersWidget(state, options);
  }
  return renderNowWidget(state, options);
}

/**
 * Attaches interactive click listeners to widget tab buttons.
 * @param {HTMLElement} widgetElement
 * @param {Function} onModeChange - Callback invoked with ('now' | 'all')
 */
export function attachWidgetListeners(widgetElement, onModeChange) {
  if (!widgetElement) return;

  const tabButtons = widgetElement.querySelectorAll('.widget-tab-btn');
  tabButtons.forEach(btn => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      const targetMode = btn.getAttribute('data-mode');
      if (typeof onModeChange === 'function' && targetMode) {
        onModeChange(targetMode);
      }
    });
  });
}
