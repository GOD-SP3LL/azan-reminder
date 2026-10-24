/**
 * Settings Screen Component
 * Configuration center for Calculation method, Asr calculation, Time Adjustments modal link,
 * Location selector, Prayer names language toggle (Arabic, English, Both), Appearance toggle (Auto, Light, Dark),
 * Scene images toggle, Prayer reminders toggle, Remind me before picker, and Adhan sound selector
 * with interactive audio preview button.
 */

import {
  setTheme,
  setLanguage,
  setSceneImagesEnabled,
  setRemindersEnabled,
  setReminderMinutesBefore,
  setAdhanSound
} from '../../store/state.js';
import { isPlaying, getCurrentPlayingSoundId, playAdhanPreview, stopAdhanPreview, ADHAN_SOUNDS } from '../../services/audioService.js';
import { AUTHORITY_METADATA } from '../../core/authorities.js';

const REMINDER_OPTIONS = [5, 10, 15, 20, 30];

/**
 * Computes human-readable adjustments summary (e.g. "+2 min" or "0 min")
 * @param {Object} adjustments
 * @param {number} globalOffset
 * @returns {string}
 */
function getAdjustmentsSummary(adjustments = {}, globalOffset = 0) {
  const values = Object.values(adjustments).map(v => Number(v) || 0);
  const sum = values.reduce((a, b) => a + b, 0) + (Number(globalOffset) || 0);
  if (sum > 0) return `+${sum} min`;
  if (sum < 0) return `${sum} min`;
  return '0 min';
}

/**
 * Renders Settings Screen.
 *
 * @param {Object} state - Application state
 * @returns {string} HTML markup
 */
export function renderSettingsScreen(state) {
  const calculation = state?.calculation || {};
  const location = state?.location || { name: 'New York, NY' };
  const theme = state?.theme || 'dark';
  const language = state?.language || 'both';
  const sceneImagesEnabled = state?.sceneImagesEnabled !== false;
  const remindersEnabled = state?.remindersEnabled !== false;
  const reminderMinutes = state?.reminderMinutesBefore || 10;
  const adhanSound = state?.adhanSound || 'makkah';

  // Authority label
  const authKey = calculation.authority || 'NorthAmerica';
  let authLabel = 'ISNA';
  if (authKey === 'NorthAmerica') authLabel = 'ISNA';
  else if (authKey === 'MuslimWorldLeague') authLabel = 'MWL';
  else if (authKey === 'Egyptian') authLabel = 'Egyptian';
  else if (authKey === 'UmmAlQura') authLabel = 'Umm al-Qura';
  else if (authKey === 'Karachi') authLabel = 'Karachi';
  else if (AUTHORITY_METADATA[authKey]?.name) {
    authLabel = AUTHORITY_METADATA[authKey].name.split('(')[0].trim();
  }

  // Asr label
  const asrLabel = (calculation.madhab === 'hanafi') ? 'Hanafi' : 'Standard';

  // Adjustments summary
  const adjSummary = getAdjustmentsSummary(calculation.adjustments, calculation.globalOffset);

  // Short location city name
  const cityName = location.name.split(',')[0].trim() || 'New York';

  // Adhan sound label
  const adhanProfile = ADHAN_SOUNDS.find(s => s.id === adhanSound) || ADHAN_SOUNDS[0];
  const adhanName = adhanProfile.name.split('(')[0].trim();

  // Audio preview playing state
  const isAudioActive = isPlaying() && getCurrentPlayingSoundId() === adhanSound;

  return `
    <div class="screen-scroll-container settings-screen-view">
      <!-- Top Title -->
      <div class="screen-large-title">Settings</div>

      <!-- GROUP 1: PRAYER TIMES -->
      <div class="section-header-title">PRAYER TIMES</div>
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <button type="button" id="btn-settings-calc" class="settings-nav-row" style="width: 100%;" aria-label="Calculation method: ${authLabel}">
          <div class="settings-row-title">Calculation method</div>
          <div class="settings-row-value">
            <span>${authLabel}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>

        <button type="button" id="btn-settings-asr" class="settings-nav-row" style="width: 100%;" aria-label="Asr calculation: ${asrLabel}">
          <div class="settings-row-title">Asr calculation</div>
          <div class="settings-row-value">
            <span>${asrLabel}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>

        <button type="button" id="btn-settings-adjustments" class="settings-nav-row" style="width: 100%;" aria-label="Time Adjustments: ${adjSummary}">
          <div class="settings-row-title">Adjustments</div>
          <div class="settings-row-value">
            <span>${adjSummary}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>

        <button type="button" id="btn-settings-location" class="settings-nav-row" style="width: 100%;" aria-label="Location: ${cityName}">
          <div class="settings-row-title">Location</div>
          <div class="settings-row-value">
            <span>${cityName}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>
      </div>

      <!-- GROUP 2: DISPLAY -->
      <div class="section-header-title">DISPLAY</div>
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <!-- Prayer Names Language -->
        <div class="settings-segmented-group">
          <div class="settings-row-title" style="margin-bottom: 8px;">Prayer names</div>
          <div class="segmented-control" role="group" aria-label="Prayer names language display">
            <button type="button" class="segmented-btn btn-lang ${language === 'arabic' ? 'active' : ''}" data-lang="arabic" aria-pressed="${language === 'arabic'}">Arabic</button>
            <button type="button" class="segmented-btn btn-lang ${language === 'english' ? 'active' : ''}" data-lang="english" aria-pressed="${language === 'english'}">English</button>
            <button type="button" class="segmented-btn btn-lang ${language === 'both' ? 'active' : ''}" data-lang="both" aria-pressed="${language === 'both'}">Both</button>
          </div>
        </div>

        <!-- Appearance (Theme) -->
        <div class="settings-segmented-group">
          <div class="settings-row-title" style="margin-bottom: 8px;">Appearance</div>
          <div class="segmented-control" role="group" aria-label="Visual appearance theme">
            <button type="button" class="segmented-btn btn-theme ${theme === 'auto' ? 'active' : ''}" data-theme="auto" aria-pressed="${theme === 'auto'}">Auto</button>
            <button type="button" class="segmented-btn btn-theme ${theme === 'light' ? 'active' : ''}" data-theme="light" aria-pressed="${theme === 'light'}">Light</button>
            <button type="button" class="segmented-btn btn-theme ${theme === 'dark' ? 'active' : ''}" data-theme="dark" aria-pressed="${theme === 'dark'}">Dark</button>
          </div>
        </div>

        <!-- Scene Images Toggle -->
        <div class="switch-control-row" style="border-top: 1px solid var(--border-card);">
          <div class="settings-row-title">Scene images</div>
          <button type="button" id="toggle-scene-images" class="toggle-switch ${sceneImagesEnabled ? 'on' : 'off'}" role="switch" aria-checked="${sceneImagesEnabled}">
            <div class="toggle-knob"></div>
          </button>
        </div>
      </div>

      <!-- GROUP 3: NOTIFICATIONS -->
      <div class="section-header-title">NOTIFICATIONS</div>
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <!-- Prayer Reminders Toggle -->
        <div class="switch-control-row">
          <div class="settings-row-title">Prayer reminders</div>
          <button type="button" id="toggle-reminders" class="toggle-switch ${remindersEnabled ? 'on' : 'off'}" role="switch" aria-checked="${remindersEnabled}">
            <div class="toggle-knob"></div>
          </button>
        </div>

        <!-- Remind Me Before -->
        <button type="button" id="btn-remind-before" class="settings-nav-row" style="width: 100%;" aria-label="Remind before: ${reminderMinutes} min">
          <div class="settings-row-title">Remind me before</div>
          <div class="settings-row-value">
            <span>${reminderMinutes} min</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M9 6l6 6-6 6"/>
            </svg>
          </div>
        </button>

        <!-- Adhan Sound Selector with Audio Preview -->
        <div class="settings-nav-row" style="width: 100%;">
          <div class="settings-row-title">Adhan sound</div>
          <div style="display: flex; align-items: center; gap: 8px;">
            <!-- Play/Pause preview button -->
            <button type="button" id="btn-play-adhan-preview" class="audio-preview-btn" aria-label="${isAudioActive ? 'Stop preview' : 'Play audio preview for ' + adhanName}">
              ${isAudioActive ? `
                <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor" stroke="none" aria-hidden="true">
                  <rect x="6" y="4" width="4" height="16" rx="1"/>
                  <rect x="14" y="4" width="4" height="16" rx="1"/>
                </svg>
              ` : `
                <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor" stroke="none" aria-hidden="true">
                  <polygon points="6,4 20,12 6,20"/>
                </svg>
              `}
            </button>
            <button type="button" id="btn-cycle-adhan-sound" class="settings-row-value" style="background: transparent; border: 0; cursor: pointer;" aria-label="Change adhan sound: ${adhanName}">
              <span>${adhanName}</span>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M9 6l6 6-6 6"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </div>
  `.trim();
}

/**
 * Attaches interactive listeners to Settings screen element.
 *
 * @param {HTMLElement} container
 * @param {Object} callbacks
 * @param {Function} [callbacks.onNavigate]
 * @param {Function} [callbacks.onOpenAdjustments]
 * @param {Function} [callbacks.onRefresh]
 */
export function attachSettingsScreenListeners(container, callbacks = {}) {
  if (!container) return;

  // Nav row links
  const calcBtn = container.querySelector('#btn-settings-calc');
  if (calcBtn && typeof callbacks.onNavigate === 'function') {
    calcBtn.onclick = () => callbacks.onNavigate('calculation');
  }

  const asrBtn = container.querySelector('#btn-settings-asr');
  if (asrBtn && typeof callbacks.onNavigate === 'function') {
    asrBtn.onclick = () => callbacks.onNavigate('calculation');
  }

  const locBtn = container.querySelector('#btn-settings-location');
  if (locBtn && typeof callbacks.onNavigate === 'function') {
    locBtn.onclick = () => callbacks.onNavigate('location');
  }

  const adjBtn = container.querySelector('#btn-settings-adjustments');
  if (adjBtn && typeof callbacks.onOpenAdjustments === 'function') {
    adjBtn.onclick = () => callbacks.onOpenAdjustments();
  }

  // Language buttons
  const langBtns = container.querySelectorAll('.btn-lang');
  langBtns.forEach(btn => {
    btn.onclick = () => {
      const lang = btn.getAttribute('data-lang');
      if (lang) {
        setLanguage(lang);
      }
    };
  });

  // Theme buttons
  const themeBtns = container.querySelectorAll('.btn-theme');
  themeBtns.forEach(btn => {
    btn.onclick = () => {
      const th = btn.getAttribute('data-theme');
      if (th) {
        setTheme(th);
      }
    };
  });

  // Scene images toggle
  const sceneToggle = container.querySelector('#toggle-scene-images');
  if (sceneToggle) {
    sceneToggle.onclick = () => {
      const isCurrentlyOn = sceneToggle.classList.contains('on');
      setSceneImagesEnabled(!isCurrentlyOn);
    };
  }

  // Reminders toggle
  const remindersToggle = container.querySelector('#toggle-reminders');
  if (remindersToggle) {
    remindersToggle.onclick = () => {
      const isCurrentlyOn = remindersToggle.classList.contains('on');
      setRemindersEnabled(!isCurrentlyOn);
    };
  }

  // Remind before cycle
  const remindBeforeBtn = container.querySelector('#btn-remind-before');
  if (remindBeforeBtn) {
    remindBeforeBtn.onclick = () => {
      const text = remindBeforeBtn.querySelector('span')?.textContent || '';
      const current = parseInt(text, 10) || 10;
      const idx = REMINDER_OPTIONS.indexOf(current);
      const nextIdx = (idx + 1) % REMINDER_OPTIONS.length;
      setReminderMinutesBefore(REMINDER_OPTIONS[nextIdx]);
    };
  }

  // Cycle adhan sound
  const cycleAdhanBtn = container.querySelector('#btn-cycle-adhan-sound');
  if (cycleAdhanBtn) {
    cycleAdhanBtn.onclick = () => {
      const sounds = ADHAN_SOUNDS.map(s => s.id);
      const text = cycleAdhanBtn.querySelector('span')?.textContent?.toLowerCase() || '';
      const currentIdx = sounds.findIndex(id => text.includes(id));
      const nextIdx = (currentIdx + 1) % sounds.length;
      setAdhanSound(sounds[nextIdx]);
    };
  }

  // Play audio preview button
  const playAudioBtn = container.querySelector('#btn-play-adhan-preview');
  if (playAudioBtn) {
    playAudioBtn.onclick = () => {
      if (isPlaying()) {
        stopAdhanPreview();
        if (typeof callbacks.onRefresh === 'function') callbacks.onRefresh();
      } else {
        const text = container.querySelector('#btn-cycle-adhan-sound span')?.textContent?.toLowerCase() || 'makkah';
        const matched = ADHAN_SOUNDS.find(s => text.includes(s.id)) || ADHAN_SOUNDS[0];
        playAdhanPreview(matched.id, () => {
          if (typeof callbacks.onRefresh === 'function') callbacks.onRefresh();
        });
        if (typeof callbacks.onRefresh === 'function') callbacks.onRefresh();
      }
    };
  }
}
