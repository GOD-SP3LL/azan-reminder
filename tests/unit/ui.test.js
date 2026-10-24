/**
 * Unit Tests: Milestone M3 Multi-Screen UI & Animations
 * Validates design tokens, CSS animations, 5 SVG prayer scenes,
 * Time Adjustments modal controls, bottom navigation, multi-screen markup,
 * theme switching, and root coordinator mounting.
 */

import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import {
  getState,
  setState,
  resetState,
  setLocation,
  setCalculationSettings,
  setPrayerAdjustment,
  setGlobalOffset,
  setTheme,
  setLanguage,
  setActiveScreen,
  setSceneImagesEnabled,
  setRemindersEnabled,
  setAdhanSound,
  recalculateSchedule
} from '../../src/store/state.js';

import { renderScene, SCENES, SHARED_SVG_DEFS } from '../../src/ui/components/scenes.js';
import { renderAdjustmentsModal, formatOffset, attachAdjustmentsModalListeners } from '../../src/ui/components/adjustmentsModal.js';
import { renderBottomNav, NAV_TABS } from '../../src/ui/components/navigation.js';
import { renderTimesScreen } from '../../src/ui/screens/timesScreen.js';
import { renderCalculationScreen } from '../../src/ui/screens/calculationScreen.js';
import { renderLocationScreen } from '../../src/ui/screens/locationScreen.js';
import { renderSettingsScreen } from '../../src/ui/screens/settingsScreen.js';
import { renderApp, renderStatusBar, createApp } from '../../src/ui/app.js';
import { Prayer, Madhab } from '../../src/core/types.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PROJECT_ROOT = path.resolve(__dirname, '../../');

describe('UI & Animations Suite - Milestone M3', () => {
  beforeEach(() => {
    resetState();
  });

  // -------------------------------------------------------------------------
  // 1. Design Tokens & CSS Keyframes Integrity
  // -------------------------------------------------------------------------
  describe('1. Design Tokens & Keyframes Fidelity', () => {
    it('verifies tokens.css contains required Dark and Light mode colors', () => {
      const tokensPath = path.join(PROJECT_ROOT, 'src/styles/tokens.css');
      assert.ok(fs.existsSync(tokensPath), 'tokens.css must exist');
      const css = fs.readFileSync(tokensPath, 'utf8');

      // Dark canvas & card
      assert.ok(css.includes('#0A0A0B'), 'must contain dark canvas #0A0A0B');
      assert.ok(css.includes('#1C1C1E'), 'must contain dark card #1C1C1E');
      assert.ok(css.includes('#FFFFFF'), 'must contain white text #FFFFFF');
      assert.ok(css.includes('#98989D'), 'must contain dark secondary text #98989D');

      // Light canvas & card
      assert.ok(css.includes('#F2F2F7'), 'must contain light canvas #F2F2F7');
      assert.ok(css.includes('#FFFFFF'), 'must contain light card #FFFFFF');
      assert.ok(css.includes('#6E6E73'), 'must contain light secondary text #6E6E73');

      // Prayer accents: Fajr, Dhuhr, Asr, Maghrib, Isha
      assert.ok(css.includes('#E8A0BF'), 'Fajr dark accent #E8A0BF');
      assert.ok(css.includes('#B83A72'), 'Fajr light accent #B83A72');
      assert.ok(css.includes('#8FD0FF'), 'Dhuhr dark accent #8FD0FF');
      assert.ok(css.includes('#1569B0'), 'Dhuhr light accent #1569B0');
      assert.ok(css.includes('#F2B15A'), 'Asr dark accent #F2B15A');
      assert.ok(css.includes('#9A5B00'), 'Asr light accent #9A5B00');
      assert.ok(css.includes('#FF7A59'), 'Maghrib dark accent #FF7A59');
      assert.ok(css.includes('#C23B1F'), 'Maghrib light accent #C23B1F');
      assert.ok(css.includes('#8E9CFF'), 'Isha dark accent #8E9CFF');
      assert.ok(css.includes('#4553C7'), 'Isha light accent #4553C7');
    });

    it('verifies animations.css contains all 11 CSS keyframes and prefers-reduced-motion', () => {
      const animPath = path.join(PROJECT_ROOT, 'src/styles/animations.css');
      assert.ok(fs.existsSync(animPath), 'animations.css must exist');
      const css = fs.readFileSync(animPath, 'utf8');

      const expectedClasses = ['.tw', '.pulse', '.drift', '.drift2', '.fly', '.shim', '.float', '.flick', '.shoot', '.spin', '.gr'];
      for (const cls of expectedClasses) {
        assert.ok(css.includes(cls), `animations.css must define class ${cls}`);
      }

      const expectedKeyframes = ['@keyframes tw', '@keyframes pulse', '@keyframes drift', '@keyframes fly', '@keyframes shim', '@keyframes float', '@keyframes flick', '@keyframes shoot', '@keyframes spin', '@keyframes gr'];
      for (const kf of expectedKeyframes) {
        assert.ok(css.includes(kf), `animations.css must define keyframe ${kf}`);
      }

      assert.ok(css.includes('@media (prefers-reduced-motion: reduce)'), 'must include prefers-reduced-motion media query');
      assert.ok(css.includes('animation: none'), 'reduced-motion must disable animations');
    });

    it('verifies app.css defines 44px phone frame, 20px squircle, and modal backdrop', () => {
      const appCssPath = path.join(PROJECT_ROOT, 'src/styles/app.css');
      assert.ok(fs.existsSync(appCssPath), 'app.css must exist');
      const css = fs.readFileSync(appCssPath, 'utf8');

      assert.ok(css.includes('44px'), 'must specify 44px frame radius');
      assert.ok(css.includes('20px'), 'must specify 20px card radius');
      assert.ok(css.includes('squircle'), 'must include squircle corner-shape');
      assert.ok(css.includes('.modal-backdrop'), 'must define modal backdrop');
      assert.ok(css.includes('.toggle-switch'), 'must define toggle switch');
      assert.ok(css.includes('.segmented-control'), 'must define segmented control');
    });
  });

  // -------------------------------------------------------------------------
  // 2. Animated SVG Prayer Scenes Component
  // -------------------------------------------------------------------------
  describe('2. Animated SVG Prayer Scenes Component', () => {
    it('renders valid self-contained SVG for all 5 prayers', () => {
      const prayers = ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'];

      for (const p of prayers) {
        const svg = renderScene(p, { width: 150, height: 162 });
        assert.ok(svg.startsWith('<svg'), `${p} scene must begin with <svg`);
        assert.ok(svg.endsWith('</svg>'), `${p} scene must end with </svg>`);
        assert.ok(svg.includes('viewBox="0 0 164 164"'), `${p} scene must have viewBox 0 0 164 164`);
        assert.ok(svg.includes('id="mosq"'), `${p} scene must embed mosque master graphic`);
        assert.ok(svg.includes('id="vig"'), `${p} scene must embed vignette gradient`);
        assert.ok(svg.includes('id="grade"'), `${p} scene must embed color grade gradient`);
      }
    });

    it('maps sunrise to fajr dawn scene gracefully', () => {
      const sunriseSvg = renderScene('sunrise');
      assert.ok(sunriseSvg.includes('id="g1"'), 'sunrise must use Fajr dawn gradient g1');
      assert.ok(sunriseSvg.includes('class="tw"'), 'sunrise must include twinkling stars');
    });

    it('verifies distinct graphic features in each scene', () => {
      // Fajr: mountains and pre-dawn moon
      const fajr = renderScene('fajr');
      assert.ok(fajr.includes('class="tw"'), 'Fajr has twinkling stars');
      assert.ok(fajr.includes('class="drift"'), 'Fajr has drifting mist');
      assert.ok(fajr.includes('class="fly"'), 'Fajr has flying dawn birds');

      // Dhuhr: midday sun, lens flares, and heat shimmer
      const dhuhr = renderScene('dhuhr');
      assert.ok(dhuhr.includes('cx="115" cy="30"'), 'Dhuhr has sun disk at 115, 30');
      assert.ok(dhuhr.includes('class="shim"'), 'Dhuhr has heat shimmer');

      // Asr: rotating sunbeams and long shadows
      const asr = renderScene('asr');
      assert.ok(asr.includes('class="spin"'), 'Asr has rotating sunbeams');
      assert.ok(asr.includes('class="float"'), 'Asr has floating dust motes');

      // Maghrib: sunset over water and wave reflections
      const maghrib = renderScene('maghrib');
      assert.ok(maghrib.includes('id="w4"'), 'Maghrib has sea water gradient w4');
      assert.ok(maghrib.includes('class="shim"'), 'Maghrib has shimmering waves');

      // Isha: starry night, moon halo, shooting star, flicking windows
      const isha = renderScene('isha');
      assert.ok(isha.includes('class="shoot"'), 'Isha has shooting star meteor streak');
      assert.ok(isha.includes('class="flick"'), 'Isha has flicking mosque windows and lantern');
    });

    it('respects sceneImagesEnabled=false option with graceful placeholder', () => {
      const disabledSvg = renderScene('dhuhr', { enabled: false });
      assert.ok(!disabledSvg.includes('id="mosq"'), 'must not render complex vector artwork when disabled');
      assert.ok(disabledSvg.includes('Scene disabled placeholder'), 'must render clean placeholder');
    });
  });

  // -------------------------------------------------------------------------
  // 3. Time Adjustments Modal Component
  // -------------------------------------------------------------------------
  describe('3. Time Adjustments Modal Component', () => {
    it('formats positive, negative, and zero offsets correctly', () => {
      assert.equal(formatOffset(5), '+5 min');
      assert.equal(formatOffset(0), '0 min');
      assert.equal(formatOffset(-3), '-3 min');
      assert.equal(formatOffset('+10'), '+10 min');
    });

    it('renders adjustments modal markup with steppers for all 6 prayers and global offset', () => {
      const state = getState();
      const modalHtml = renderAdjustmentsModal(state, true);

      assert.ok(modalHtml.includes('modal-backdrop open'), 'modal must be open');
      assert.ok(modalHtml.includes('data-prayer="global"'), 'must contain global offset stepper');

      const expectedPrayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
      for (const p of expectedPrayers) {
        assert.ok(modalHtml.includes(`data-prayer="${p}"`), `modal must contain row for ${p}`);
      }

      assert.ok(modalHtml.includes('id="btn-reset-adjustments"'), 'must contain reset button');
      assert.ok(modalHtml.includes('id="btn-close-adjustments"'), 'must contain done/close button');
    });

    it('updates state reactively via simulated button clicks', () => {
      // Mock minimal DOM container with stable references
      const fajrIncBtn = {
        getAttribute: (attr) => attr === 'data-prayer' ? 'fajr' : (attr === 'data-action' ? 'inc' : null),
        onclick: null
      };
      const globalDecBtn = {
        getAttribute: (attr) => attr === 'data-prayer' ? 'global' : (attr === 'data-action' ? 'dec' : null),
        onclick: null
      };
      const closeBtnMock = { onclick: null };
      const resetBtnMock = { onclick: null };
      const backdropMock = { onclick: null };

      const container = {
        querySelector: (sel) => {
          if (sel === '#adjustments-modal-backdrop') return backdropMock;
          if (sel === '#btn-close-adjustments') return closeBtnMock;
          if (sel === '#btn-reset-adjustments') return resetBtnMock;
          return null;
        },
        querySelectorAll: (sel) => {
          if (sel === '.stepper-btn') {
            return [fajrIncBtn, globalDecBtn];
          }
          return [];
        }
      };

      let closed = false;
      attachAdjustmentsModalListeners(container, () => { closed = true; });

      // Click Fajr increment stepper
      assert.equal(getState().calculation.adjustments.fajr, 0);
      fajrIncBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.fajr, 1);

      // Click Global decrement stepper
      assert.equal(getState().calculation.globalOffset, 0);
      globalDecBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.globalOffset, -1);

      // Click Reset button
      resetBtnMock.onclick();
      assert.equal(getState().calculation.adjustments.fajr, 0);
      assert.equal(getState().calculation.globalOffset, 0);

      // Click Done button
      closeBtnMock.onclick({ stopPropagation: () => {} });
      assert.equal(closed, true);
    });
  });

  // -------------------------------------------------------------------------
  // 4. Navigation Bar Component
  // -------------------------------------------------------------------------
  describe('4. Bottom Navigation Component', () => {
    it('renders all 4 tabs with active indicator', () => {
      const navHtml = renderBottomNav('times');
      for (const tab of NAV_TABS) {
        assert.ok(navHtml.includes(`data-tab="${tab.id}"`), `nav must contain tab ${tab.id}`);
      }
      assert.ok(navHtml.includes('class="nav-tab-item active" data-tab="times"'), 'times tab must be active');
      assert.ok(navHtml.includes('home-indicator-pill'), 'must include home indicator');

      // Test settings active
      const settingsNavHtml = renderBottomNav('settings');
      assert.ok(settingsNavHtml.includes('class="nav-tab-item active" data-tab="settings"'), 'settings tab must be active');
    });
  });

  // -------------------------------------------------------------------------
  // 5. Times Screen Component
  // -------------------------------------------------------------------------
  describe('5. Times Screen Component', () => {
    it('renders location header, Hijri date, hero active card, schedule table, and Qibla card', () => {
      const state = getState();
      const html = renderTimesScreen(state);

      // Location header
      assert.ok(html.includes('New York, NY'), 'must display city name');
      assert.ok(html.includes('ISNA'), 'must display ISNA authority badge');

      // Hero active prayer card
      assert.ok(html.includes('hero-card'), 'must render hero-card');
      assert.ok(html.includes('hero-scene-preview'), 'must embed scene preview');
      assert.ok(html.includes('hero-progress-fill'), 'must render progress fill');

      // Schedule Table
      assert.ok(html.includes('schedule-table-card'), 'must render schedule table');
      assert.ok(html.includes('data-prayer="fajr"'), 'must include Fajr row');
      assert.ok(html.includes('data-prayer="dhuhr"'), 'must include Dhuhr row');
      assert.ok(html.includes('data-prayer="asr"'), 'must include Asr row');
      assert.ok(html.includes('data-prayer="maghrib"'), 'must include Maghrib row');
      assert.ok(html.includes('data-prayer="isha"'), 'must include Isha row');

      // Qibla direction card
      assert.ok(html.includes('Qibla direction'), 'must render Qibla direction card');
      assert.ok(html.includes('58° NE') || html.includes('NE'), 'must show bearing and cardinal');
    });

    it('adapts typography based on language preference (Arabic, English, Both)', () => {
      setLanguage('arabic');
      const arabicHtml = renderTimesScreen(getState());
      assert.ok(arabicHtml.includes('lang="ar"'), 'arabic mode must include lang=ar');

      setLanguage('english');
      const englishHtml = renderTimesScreen(getState());
      assert.ok(englishHtml.includes('schedule-name-en'), 'english mode must include schedule-name-en');

      setLanguage('both');
      const bothHtml = renderTimesScreen(getState());
      assert.ok(bothHtml.includes('schedule-name-en') && bothHtml.includes('schedule-name-ar'), 'both mode must include both scripts');
    });
  });

  // -------------------------------------------------------------------------
  // 6. Calculation Method Screen Component
  // -------------------------------------------------------------------------
  describe('6. Calculation Method Screen Component', () => {
    it('renders live preview strip, authority radios, Asr segmented toggle, and high lat rule', () => {
      const state = getState();
      const html = renderCalculationScreen(state);

      assert.ok(html.includes('preview-strip-card'), 'must render live preview strip');
      assert.ok(html.includes('Preview · New York, NY'), 'must display preview location');
      assert.ok(html.includes('Islamic Society of North America'), 'must list ISNA');
      assert.ok(html.includes('Fajr 15° · Isha 15°'), 'must show ISNA degrees');
      assert.ok(html.includes('Standard'), 'must render Standard Asr button');
      assert.ok(html.includes('Hanafi'), 'must render Hanafi Asr button');
      assert.ok(html.includes('High latitude rule'), 'must render high latitude rule picker');
    });

    it('toggles extended authorities list when showAllMethods is true', () => {
      const shortHtml = renderCalculationScreen(getState(), false);
      const fullHtml = renderCalculationScreen(getState(), true);

      assert.ok(!shortHtml.includes('Diyanet İşleri Başkanlığı'), 'short list does not show Turkey by default');
      assert.ok(fullHtml.includes('Diyanet İşleri Başkanlığı'), 'extended list includes Turkey (Diyanet)');
      assert.ok(fullHtml.includes('Majlis Ugama Islam Singapura'), 'extended list includes Singapore');
    });
  });

  // -------------------------------------------------------------------------
  // 7. Location Screen Component
  // -------------------------------------------------------------------------
  describe('7. Location Screen Component', () => {
    it('renders vector map with pulsing beacon, GPS toggle, auto-suggest banner, search, and saved cities', () => {
      const state = getState();
      const html = renderLocationScreen(state);

      assert.ok(html.includes('role="img" aria-label="Map showing the current location"'), 'must render vector map');
      assert.ok(html.includes('class="pulse"'), 'must include pulsing beacon');
      assert.ok(html.includes('Use current location'), 'must include GPS toggle row');
      assert.ok(html.includes('Suggested method applied'), 'must include auto-suggest banner');
      assert.ok(html.includes('input-location-search'), 'must include search field');
      assert.ok(html.includes('Makkah, Saudi Arabia'), 'must include Makkah preset');
      assert.ok(html.includes('Istanbul, Türkiye') || html.includes('Istanbul, Turkey'), 'must include Istanbul preset');
      assert.ok(html.includes('London, United Kingdom'), 'must include London preset');
    });

    it('filters location search results reactively', () => {
      const searchHtml = renderLocationScreen(getState(), 'Cairo');
      assert.ok(searchHtml.includes('Cairo, Egypt'), 'searching Cairo must display Cairo');
      assert.ok(!searchHtml.includes('Istanbul'), 'search filter must exclude Istanbul');
    });
  });

  // -------------------------------------------------------------------------
  // 8. Settings Screen Component
  // -------------------------------------------------------------------------
  describe('8. Settings Screen Component', () => {
    it('renders settings groups: prayer times, display, notifications, and audio preview', () => {
      const state = getState();
      const html = renderSettingsScreen(state);

      // Group 1
      assert.ok(html.includes('PRAYER TIMES'), 'must have PRAYER TIMES section');
      assert.ok(html.includes('btn-settings-calc'), 'must link to calculation');
      assert.ok(html.includes('btn-settings-asr'), 'must link to asr');
      assert.ok(html.includes('btn-settings-adjustments'), 'must link to adjustments');
      assert.ok(html.includes('btn-settings-location'), 'must link to location');

      // Group 2
      assert.ok(html.includes('DISPLAY'), 'must have DISPLAY section');
      assert.ok(html.includes('Prayer names'), 'must have prayer names control');
      assert.ok(html.includes('Appearance'), 'must have appearance control');
      assert.ok(html.includes('Scene images'), 'must have scene images toggle');

      // Group 3
      assert.ok(html.includes('NOTIFICATIONS'), 'must have NOTIFICATIONS section');
      assert.ok(html.includes('Prayer reminders'), 'must have reminders toggle');
      assert.ok(html.includes('Remind me before'), 'must have remind before picker');
      assert.ok(html.includes('Adhan sound'), 'must have adhan sound selector');
      assert.ok(html.includes('btn-play-adhan-preview'), 'must have adhan audio preview button');
    });
  });

  // -------------------------------------------------------------------------
  // 9. Root App Coordinator & Interactive Shell
  // -------------------------------------------------------------------------
  describe('9. Root App Coordinator & App Shell', () => {
    it('renders complete application frame, status bar, screen content, navigation, and modal', () => {
      const state = getState();
      const appHtml = renderApp(state);

      assert.ok(appHtml.includes('id="azan-app-root"'), 'must include root container');
      assert.ok(appHtml.includes('status-bar'), 'must include device status bar');
      assert.ok(appHtml.includes('phone-frame'), 'must include phone chassis');
      assert.ok(appHtml.includes('bottom-nav-bar'), 'must include bottom navigation');
      assert.ok(appHtml.includes('id="modal-container"'), 'must include adjustments modal container');
    });

    it('mounts and cleanly unmounts via createApp()', () => {
      const mockHost = {
        innerHTML: '',
        querySelector: (sel) => {
          if (sel === '.bottom-nav-bar') return null;
          if (sel === '#screen-viewport') return null;
          if (sel === '#modal-container') return null;
          return null;
        }
      };

      const app = createApp(mockHost);
      assert.ok(app, 'createApp must return instance');
      assert.ok(typeof app.destroy === 'function', 'app must have destroy method');
      assert.ok(typeof app.navigate === 'function', 'app must have navigate method');
      assert.ok(typeof app.openAdjustments === 'function', 'app must have openAdjustments method');

      app.destroy();
      assert.equal(mockHost.innerHTML, '', 'destroy must clear container');
    });

    it('recalculates countdowns reactively when time adjustments shift', () => {
      const initialSchedule = getState().schedule;
      const initialCountdown = initialSchedule.timeRemainingFormatted;

      // Adjust next prayer by +10 minutes
      const nextPrayer = initialSchedule.nextPrayer;
      if (nextPrayer && nextPrayer !== Prayer.None) {
        setPrayerAdjustment(nextPrayer, 10);
        const updatedSchedule = getState().schedule;
        assert.notEqual(updatedSchedule.timeRemainingSeconds, initialSchedule.timeRemainingSeconds);
      }
    });

    it('switches themes and sets data-theme attribute on root', () => {
      setTheme('light');
      const lightHtml = renderApp(getState());
      assert.ok(lightHtml.includes('data-theme="light"'), 'must apply light theme attribute');

      setTheme('dark');
      const darkHtml = renderApp(getState());
      assert.ok(darkHtml.includes('data-theme="dark"'), 'must apply dark theme attribute');
    });
  });
});
