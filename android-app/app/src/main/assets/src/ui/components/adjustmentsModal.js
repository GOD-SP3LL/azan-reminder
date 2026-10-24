/**
 * Manual Time Adjustments Modal Component
 * Provides intuitive stepper & slider controls for minute offsets (-60 to +60 min)
 * across all individual prayers (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) and global offset.
 */

import { setPrayerAdjustment, setGlobalOffset, setState } from '../../store/state.js';
import { PRAYER_NAMES } from '../../core/types.js';

const PRAYERS_LIST = [
  { key: 'fajr', nameEn: 'Fajr', nameAr: 'الفجر' },
  { key: 'sunrise', nameEn: 'Sunrise', nameAr: 'الشروق' },
  { key: 'dhuhr', nameEn: 'Dhuhr', nameAr: 'الظهر' },
  { key: 'asr', nameEn: 'Asr', nameAr: 'العصر' },
  { key: 'maghrib', nameEn: 'Maghrib', nameAr: 'المغرب' },
  { key: 'isha', nameEn: 'Isha', nameAr: 'العشاء' }
];

/**
 * Formats offset value to readable string, e.g. "+2 min", "-5 min", "0 min"
 * @param {number} val
 * @returns {string}
 */
export function formatOffset(val) {
  const num = Number(val) || 0;
  if (num > 0) return `+${num} min`;
  if (num < 0) return `${num} min`;
  return '0 min';
}

/**
 * Renders the HTML markup for the Time Adjustments modal.
 *
 * @param {Object} state - Current application state
 * @param {boolean} isOpen - Whether modal is open
 * @returns {string} HTML string
 */
export function renderAdjustmentsModal(state, isOpen = false) {
  const adjustments = state?.calculation?.adjustments || {
    fajr: 0,
    sunrise: 0,
    dhuhr: 0,
    asr: 0,
    maghrib: 0,
    isha: 0
  };
  const globalOffset = state?.calculation?.globalOffset || 0;
  const scheduleTimes = state?.schedule?.formatted || {};

  const rowsMarkup = PRAYERS_LIST.map(({ key, nameEn, nameAr }) => {
    const val = adjustments[key] ?? 0;
    const time = scheduleTimes[key] || '';

    return `
      <div class="adjustment-row" data-prayer="${key}">
        <div class="adjustment-label">
          <div class="adjustment-name">
            ${nameEn} <span lang="ar" style="font-family: var(--font-arabic); font-size: 13px; color: var(--text-secondary-alt); margin-left: 4px;">${nameAr}</span>
          </div>
          ${time ? `<div class="adjustment-current-time">Current: ${time}</div>` : ''}
        </div>
        <div class="adjustment-controls">
          <button type="button" class="stepper-btn btn-dec" data-action="dec" data-prayer="${key}" aria-label="Decrease ${nameEn} offset">−</button>
          <span class="adjustment-val-badge offset-badge-${key}">${formatOffset(val)}</span>
          <button type="button" class="stepper-btn btn-inc" data-action="inc" data-prayer="${key}" aria-label="Increase ${nameEn} offset">+</button>
        </div>
      </div>
    `;
  }).join('');

  return `
    <div id="adjustments-modal-backdrop" class="modal-backdrop ${isOpen ? 'open' : ''}" role="dialog" aria-modal="true" aria-labelledby="adjustments-modal-title">
      <div class="modal-sheet">
        <div class="modal-header">
          <div>
            <div id="adjustments-modal-title" class="modal-title">Time Adjustments</div>
            <div class="modal-subtitle">Fine-tune prayer times for your local timetable (-60 to +60 min)</div>
          </div>
          <button type="button" id="btn-close-adjustments" class="modal-done-btn" aria-label="Close adjustments">Done</button>
        </div>

        <!-- Global Offset -->
        <div class="adjustment-row" data-prayer="global" style="background: var(--bg-card-elevated); padding: 8px 10px; border-radius: 10px; border: 1px solid var(--border-subtle);">
          <div class="adjustment-label">
            <div class="adjustment-name" style="font-weight: 700;">Global Offset</div>
            <div class="adjustment-current-time">Applies to all prayer times</div>
          </div>
          <div class="adjustment-controls">
            <button type="button" class="stepper-btn btn-dec" data-action="dec" data-prayer="global" aria-label="Decrease global offset">−</button>
            <span class="adjustment-val-badge offset-badge-global">${formatOffset(globalOffset)}</span>
            <button type="button" class="stepper-btn btn-inc" data-action="inc" data-prayer="global" aria-label="Increase global offset">+</button>
          </div>
        </div>

        <!-- Individual Prayer Rows -->
        <div class="adjustments-list">
          ${rowsMarkup}
        </div>

        <!-- Reset Button -->
        <button type="button" id="btn-reset-adjustments" class="modal-reset-btn">Reset all to 0 min</button>
      </div>
    </div>
  `.trim();
}

/**
 * Attaches interactive listeners to adjustments modal container.
 *
 * @param {HTMLElement} container
 * @param {Function} [onClose]
 */
export function attachAdjustmentsModalListeners(container, onClose) {
  if (!container) return;

  const backdrop = container.querySelector('#adjustments-modal-backdrop');
  const closeBtn = container.querySelector('#btn-close-adjustments');
  const resetBtn = container.querySelector('#btn-reset-adjustments');

  if (closeBtn) {
    closeBtn.onclick = (e) => {
      e.stopPropagation();
      if (typeof onClose === 'function') onClose();
    };
  }

  if (backdrop) {
    backdrop.onclick = (e) => {
      if (e.target === backdrop) {
        if (typeof onClose === 'function') onClose();
      }
    };
  }

  if (resetBtn) {
    resetBtn.onclick = () => {
      setState(state => ({
        calculation: {
          ...state.calculation,
          adjustments: {
            fajr: 0,
            sunrise: 0,
            dhuhr: 0,
            asr: 0,
            maghrib: 0,
            isha: 0
          },
          globalOffset: 0
        }
      }));
    };
  }

  // Stepper buttons (+ and -)
  const stepperBtns = container.querySelectorAll('.stepper-btn');
  stepperBtns.forEach(btn => {
    btn.onclick = (e) => {
      e.stopPropagation();
      const prayer = btn.getAttribute('data-prayer');
      const action = btn.getAttribute('data-action');
      const delta = action === 'inc' ? 1 : -1;

      if (prayer === 'global') {
        setState(state => {
          const current = Number(state?.calculation?.globalOffset) || 0;
          const next = Math.max(-60, Math.min(60, current + delta));
          return {
            calculation: {
              ...state.calculation,
              globalOffset: next
            }
          };
        });
      } else if (prayer) {
        setState(state => {
          const current = Number(state?.calculation?.adjustments?.[prayer]) || 0;
          const next = Math.max(-60, Math.min(60, current + delta));
          return {
            calculation: {
              ...state.calculation,
              adjustments: {
                ...state.calculation.adjustments,
                [prayer]: next
              }
            }
          };
        });
      }
    };
  });
}
