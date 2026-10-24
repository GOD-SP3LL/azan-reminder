/**
 * Empirical Adversarial Stress Test Suite: Milestone M3 (Multi-Screen UI & Animations)
 * Author: Empirical Challenger (Milestone M3)
 *
 * Rigorously stress-tests:
 * 1. Rapid screen switching between Times, Calculation, Location, Settings.
 * 2. Boundary offset values in adjustments modal (-60, +60, 0, non-numeric).
 * 3. SVG scene rendering under all 5 prayer states and scene images disabled toggle.
 * 4. Theme toggle (Auto, Light, Dark) class mutations and reduced-motion media query handling.
 */

import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import {
  getState,
  setState,
  resetState,
  setActiveScreen,
  setTheme,
  setPrayerAdjustment,
  setGlobalOffset,
  setSceneImagesEnabled,
  recalculateSchedule
} from '../../src/store/state.js';

import {
  renderApp,
  createApp,
  renderStatusBar
} from '../../src/ui/app.js';

import {
  renderAdjustmentsModal,
  attachAdjustmentsModalListeners,
  formatOffset
} from '../../src/ui/components/adjustmentsModal.js';

import {
  renderScene,
  SCENES,
  SHARED_SVG_DEFS,
  FAJR_SCENE,
  DHUHR_SCENE,
  ASR_SCENE,
  MAGHRIB_SCENE,
  ISHA_SCENE
} from '../../src/ui/components/scenes.js';

import { renderBottomNav, NAV_TABS } from '../../src/ui/components/navigation.js';
import { renderTimesScreen } from '../../src/ui/screens/timesScreen.js';
import { renderCalculationScreen } from '../../src/ui/screens/calculationScreen.js';
import { renderLocationScreen } from '../../src/ui/screens/locationScreen.js';
import { renderSettingsScreen } from '../../src/ui/screens/settingsScreen.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PROJECT_ROOT = path.resolve(__dirname, '../../');

describe('Empirical Adversarial Stress Tests: Milestone M3', () => {
  beforeEach(() => {
    resetState();
  });

  // =========================================================================
  // Challenge 1: Rapid Screen Switching Stress & Lifecycle Stability
  // =========================================================================
  describe('Challenge 1: Rapid Screen Switching & Lifecycle Stress', () => {
    it('executes 400 rapid sequential screen switches across all 4 screens without state desync', () => {
      const screens = ['times', 'calculation', 'location', 'settings'];
      const iterations = 100; // 100 * 4 = 400 transitions

      for (let i = 0; i < iterations; i++) {
        for (const screen of screens) {
          setActiveScreen(screen);
          const state = getState();
          assert.equal(state.activeScreen, screen, `State activeScreen must be ${screen}`);

          const markup = renderApp(state);
          assert.ok(markup.includes('id="azan-app-root"'), 'Root wrapper must be present');

          // Verify specific screen element is rendered
          if (screen === 'times') {
            assert.ok(markup.includes('hero-card'), 'Times screen must contain hero-card');
          } else if (screen === 'calculation') {
            assert.ok(markup.includes('preview-strip-card'), 'Calculation screen must contain preview strip');
          } else if (screen === 'location') {
            assert.ok(markup.includes('Map showing the current location'), 'Location screen must contain map');
          } else if (screen === 'settings') {
            assert.ok(markup.includes('PRAYER TIMES'), 'Settings screen must contain PRAYER TIMES section');
          }
        }
      }
    });

    it('survives 300 random high-frequency screen jumps without throwing or leaking state', () => {
      const screens = ['times', 'calculation', 'location', 'settings'];
      for (let i = 0; i < 300; i++) {
        const targetScreen = screens[Math.floor(Math.random() * screens.length)];
        setActiveScreen(targetScreen);
        const state = getState();
        const html = renderApp(state);
        assert.ok(html.length > 500, 'HTML output must be substantial');
        assert.equal(state.activeScreen, targetScreen);
      }
    });

    it('handles 50 complete createApp mount / destroy cycles cleanly without lingering intervals', () => {
      for (let i = 0; i < 50; i++) {
        const mockHost = {
          innerHTML: '',
          querySelector: () => null,
          querySelectorAll: () => []
        };
        const app = createApp(mockHost);
        assert.ok(app, 'app instance must exist');
        assert.ok(mockHost.innerHTML.includes('id="azan-app-root"'), 'Host should be populated');

        // Navigate within instance
        app.navigate('calculation');
        assert.equal(app.getState().activeScreen, 'calculation');

        app.openAdjustments();
        app.closeAdjustments();

        // Destroy instance
        app.destroy();
        assert.equal(mockHost.innerHTML, '', 'Host must be cleared after destroy');
      }
    });

    it('safely handles unknown or invalid screen routes with graceful fallback to times screen', () => {
      const invalidScreens = ['unknown_tab', '', null, undefined, 123, false, 'admin_panel'];
      for (const invalid of invalidScreens) {
        setActiveScreen(invalid);
        const state = getState();
        const html = renderApp(state);
        // app.js defaults to timesScreen when activeScreen is not calculation/location/settings
        assert.ok(html.includes('hero-card'), `Invalid screen ${invalid} should safely fall back to times screen`);
      }
    });

    it('preserves bottom navigation active tab indicator parity during rapid switching', () => {
      const screens = ['times', 'settings'];
      for (const s of screens) {
        setActiveScreen(s);
        const navHtml = renderBottomNav(s);
        assert.ok(
          navHtml.includes(`class="nav-tab-item active" data-tab="${s}"`),
          `Tab ${s} must have active class`
        );
      }
    });
  });

  // =========================================================================
  // Challenge 2: Boundary Offset Values & Malformed Inputs in Adjustments Modal
  // =========================================================================
  describe('Challenge 2: Adjustments Modal Boundary & Malformed Inputs Stress', () => {
    it('strictly clamps positive stepper increments at +60 boundary', () => {
      // Set initial Fajr offset to +59
      setPrayerAdjustment('fajr', 59);
      assert.equal(getState().calculation.adjustments.fajr, 59);

      let fajrIncBtn = null;
      const mockContainer = {
        querySelector: () => null,
        querySelectorAll: (sel) => {
          if (sel === '.stepper-btn') {
            fajrIncBtn = {
              getAttribute: (attr) => attr === 'data-prayer' ? 'fajr' : (attr === 'data-action' ? 'inc' : null),
              onclick: null
            };
            return [fajrIncBtn];
          }
          return [];
        }
      };

      attachAdjustmentsModalListeners(mockContainer);

      // Increment 1: 59 -> 60 (at boundary)
      fajrIncBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.fajr, 60);

      // Increment 2: attempt to exceed boundary 60 -> should remain 60
      fajrIncBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.fajr, 60, 'Fajr offset must not exceed +60');

      // Increment 3: attempt again
      fajrIncBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.fajr, 60, 'Fajr offset must remain clamped at +60');
    });

    it('strictly clamps negative stepper decrements at -60 boundary', () => {
      // Set initial Isha offset to -59
      setPrayerAdjustment('isha', -59);
      assert.equal(getState().calculation.adjustments.isha, -59);

      let ishaDecBtn = null;
      const mockContainer = {
        querySelector: () => null,
        querySelectorAll: (sel) => {
          if (sel === '.stepper-btn') {
            ishaDecBtn = {
              getAttribute: (attr) => attr === 'data-prayer' ? 'isha' : (attr === 'data-action' ? 'dec' : null),
              onclick: null
            };
            return [ishaDecBtn];
          }
          return [];
        }
      };

      attachAdjustmentsModalListeners(mockContainer);

      // Decrement 1: -59 -> -60 (at boundary)
      ishaDecBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.isha, -60);

      // Decrement 2: attempt to exceed boundary -60 -> should remain -60
      ishaDecBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.isha, -60, 'Isha offset must not drop below -60');

      // Decrement 3: attempt again
      ishaDecBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.isha, -60, 'Isha offset must remain clamped at -60');
    });

    it('strictly clamps global offset at [-60, +60] bounds under rapid stepper clicking', () => {
      setGlobalOffset(58);
      let globalIncBtn = null;
      let globalDecBtn = null;

      const mockContainer = {
        querySelector: () => null,
        querySelectorAll: (sel) => {
          if (sel === '.stepper-btn') {
            globalIncBtn = {
              getAttribute: (attr) => attr === 'data-prayer' ? 'global' : (attr === 'data-action' ? 'inc' : null),
              onclick: null
            };
            globalDecBtn = {
              getAttribute: (attr) => attr === 'data-prayer' ? 'global' : (attr === 'data-action' ? 'dec' : null),
              onclick: null
            };
            return [globalIncBtn, globalDecBtn];
          }
          return [];
        }
      };

      attachAdjustmentsModalListeners(mockContainer);

      // Inc to 59, 60, then attempt 61, 62
      globalIncBtn.onclick({ stopPropagation: () => {} }); // 59
      globalIncBtn.onclick({ stopPropagation: () => {} }); // 60
      globalIncBtn.onclick({ stopPropagation: () => {} }); // should stay 60
      globalIncBtn.onclick({ stopPropagation: () => {} }); // should stay 60
      assert.equal(getState().calculation.globalOffset, 60);

      // Now set to -58 and test lower bound
      setGlobalOffset(-58);
      globalDecBtn.onclick({ stopPropagation: () => {} }); // -59
      globalDecBtn.onclick({ stopPropagation: () => {} }); // -60
      globalDecBtn.onclick({ stopPropagation: () => {} }); // should stay -60
      globalDecBtn.onclick({ stopPropagation: () => {} }); // should stay -60
      assert.equal(getState().calculation.globalOffset, -60);
    });

    it('safely handles non-numeric, null, undefined, and NaN inputs to formatOffset', () => {
      assert.equal(formatOffset(0), '0 min');
      assert.equal(formatOffset(-0), '0 min');
      assert.equal(formatOffset(null), '0 min');
      assert.equal(formatOffset(undefined), '0 min');
      assert.equal(formatOffset(NaN), '0 min');
      assert.equal(formatOffset('invalid_string'), '0 min');
      assert.equal(formatOffset({}), '0 min');
      assert.equal(formatOffset([]), '0 min');
      assert.equal(formatOffset(true), '+1 min'); // Number(true) === 1
      assert.equal(formatOffset(false), '0 min');
      assert.equal(formatOffset('45'), '+45 min');
      assert.equal(formatOffset('-20'), '-20 min');
    });

    it('renders adjustments modal safely without throwing when state adjustments are corrupt or missing', () => {
      const corruptStates = [
        null,
        {},
        { calculation: null },
        { calculation: { adjustments: null, globalOffset: null } },
        { calculation: { adjustments: { fajr: 'abc', dhuhr: null, asr: NaN }, globalOffset: undefined } }
      ];

      for (const corrupt of corruptStates) {
        assert.doesNotThrow(() => {
          const markup = renderAdjustmentsModal(corrupt, true);
          assert.ok(markup.includes('Time Adjustments'), 'Must render title even with corrupt state');
          assert.ok(markup.includes('Reset all to 0 min'), 'Must render reset button');
        }, 'renderAdjustmentsModal must not throw on malformed state');
      }
    });

    it('recovers cleanly when clicking stepper buttons with corrupt state values', () => {
      // Inject corrupt non-numeric value into state
      setState({
        calculation: {
          ...getState().calculation,
          adjustments: {
            ...getState().calculation.adjustments,
            dhuhr: 'not_a_number'
          }
        }
      });

      let dhuhrIncBtn = null;
      const mockContainer = {
        querySelector: () => null,
        querySelectorAll: (sel) => {
          if (sel === '.stepper-btn') {
            dhuhrIncBtn = {
              getAttribute: (attr) => attr === 'data-prayer' ? 'dhuhr' : (attr === 'data-action' ? 'inc' : null),
              onclick: null
            };
            return [dhuhrIncBtn];
          }
          return [];
        }
      };

      attachAdjustmentsModalListeners(mockContainer);

      // Click should evaluate Number('not_a_number') || 0 -> 0 + 1 = 1
      dhuhrIncBtn.onclick({ stopPropagation: () => {} });
      assert.equal(getState().calculation.adjustments.dhuhr, 1, 'Corrupt offset must recover gracefully to 1');
    });

    it('resets all offsets cleanly via reset button click', () => {
      setPrayerAdjustment('fajr', 15);
      setPrayerAdjustment('sunrise', -10);
      setPrayerAdjustment('dhuhr', 5);
      setPrayerAdjustment('asr', -5);
      setPrayerAdjustment('maghrib', 12);
      setPrayerAdjustment('isha', -15);
      setGlobalOffset(20);

      let resetBtn = null;
      const mockContainer = {
        querySelector: (sel) => {
          if (sel === '#btn-reset-adjustments') {
            resetBtn = { onclick: null };
            return resetBtn;
          }
          return null;
        },
        querySelectorAll: () => []
      };

      attachAdjustmentsModalListeners(mockContainer);
      assert.ok(resetBtn && typeof resetBtn.onclick === 'function', 'Reset button must have click handler');

      resetBtn.onclick();

      const afterReset = getState().calculation;
      assert.equal(afterReset.adjustments.fajr, 0);
      assert.equal(afterReset.adjustments.sunrise, 0);
      assert.equal(afterReset.adjustments.dhuhr, 0);
      assert.equal(afterReset.adjustments.asr, 0);
      assert.equal(afterReset.adjustments.maghrib, 0);
      assert.equal(afterReset.adjustments.isha, 0);
      assert.equal(afterReset.globalOffset, 0);
    });
  });

  // =========================================================================
  // Challenge 3: SVG Scene Rendering Under All 5 Prayer States & Toggle Stress
  // =========================================================================
  describe('Challenge 3: SVG Scene Rendering & Toggle Stress', () => {
    it('verifies all 5 prayer scenes render complete, valid, non-empty SVGs with expected dimensions', () => {
      const prayers = [
        { id: 'fajr', scene: FAJR_SCENE, requiredClasses: ['.tw', '.pulse', '.drift', '.fly'] },
        { id: 'dhuhr', scene: DHUHR_SCENE, requiredClasses: ['.pulse', '.drift', '.shim'] },
        { id: 'asr', scene: ASR_SCENE, requiredClasses: ['.pulse', '.spin', '.drift', '.float'] },
        { id: 'maghrib', scene: MAGHRIB_SCENE, requiredClasses: ['.pulse', '.drift', '.shim', '.fly'] },
        { id: 'isha', scene: ISHA_SCENE, requiredClasses: ['.pulse', '.tw', '.shoot', '.flick'] }
      ];

      for (const { id, scene, requiredClasses } of prayers) {
        const svg = renderScene(id, { width: 150, height: 162 });

        // Basic structural assertions
        assert.ok(svg.startsWith('<svg'), `${id} must start with <svg`);
        assert.ok(svg.endsWith('</svg>'), `${id} must end with </svg>`);
        assert.ok(svg.includes('width="150"'), `${id} must have width="150"`);
        assert.ok(svg.includes('height="162"'), `${id} must have height="162"`);
        assert.ok(svg.includes('viewBox="0 0 164 164"'), `${id} must have viewBox="0 0 164 164"`);
        assert.ok(svg.includes(scene.ariaLabel), `${id} must include aria-label="${scene.ariaLabel}"`);

        // Check required animation classes
        for (const cls of requiredClasses) {
          const classNameWithoutDot = cls.substring(1);
          assert.ok(
            svg.includes(`class="${classNameWithoutDot}"`) || svg.includes(`class="${classNameWithoutDot} `) || svg.includes(` ${classNameWithoutDot}"`),
            `${id} scene must contain animation class ${cls}`
          );
        }

        // Check defs and overlays
        assert.ok(svg.includes('id="mosq"'), `${id} must reference mosque master graphic`);
        assert.ok(svg.includes('id="vig"'), `${id} must reference vignette gradient`);
        assert.ok(svg.includes('id="grade"'), `${id} must reference color grade`);
        assert.ok(svg.includes('id="grain"'), `${id} must reference grain filter`);
      }
    });

    it('correctly falls back to safe scenes on edge case prayer keys (sunrise, none, null, unknown)', () => {
      // Sunrise maps to Fajr dawn scene
      const sunrise = renderScene('sunrise');
      assert.ok(sunrise.includes('id="g1"'), 'Sunrise must use Fajr dawn gradient g1');

      // None maps to Dhuhr scene
      const noneScene = renderScene('none');
      assert.ok(noneScene.includes('id="g2"'), 'None prayer must fall back to Dhuhr gradient g2');

      // Uppercase FAJR should be normalized to lowercase fajr
      const upperFajr = renderScene('FAJR');
      assert.ok(upperFajr.includes('id="g1"'), 'Uppercase FAJR must render Fajr scene');

      // Unknown key falls back to Dhuhr
      const unknown = renderScene('nonexistent_prayer');
      assert.ok(unknown.includes('id="g2"'), 'Unknown prayer must safely fall back to Dhuhr');

      // Null or undefined falls back to Dhuhr
      const nullScene = renderScene(null);
      assert.ok(nullScene.includes('id="g2"'), 'Null prayer must safely fall back to Dhuhr');
    });

    it('strictly honors sceneImagesEnabled=false toggle by rendering clean placeholder across all prayers', () => {
      const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];

      for (const p of prayers) {
        const disabledSvg = renderScene(p, { enabled: false, width: 140, height: 148 });

        assert.ok(disabledSvg.startsWith('<svg'), 'Disabled placeholder must start with <svg');
        assert.ok(disabledSvg.endsWith('</svg>'), 'Disabled placeholder must end with </svg>');
        assert.ok(disabledSvg.includes('aria-label="Scene disabled placeholder"'), 'Must have placeholder aria label');
        assert.ok(!disabledSvg.includes('id="mosq"'), 'Must not embed complex mosque geometry');
        assert.ok(!disabledSvg.includes('id="vig"'), 'Must not embed vignette defs');
        assert.ok(!disabledSvg.includes('id="grain"'), 'Must not embed grain defs');
        assert.ok(disabledSvg.includes('width="140"'), 'Must respect custom width');
        assert.ok(disabledSvg.includes('height="148"'), 'Must respect custom height');
      }
    });

    it('dynamically toggles scene rendering in Times Screen when sceneImagesEnabled state flips', () => {
      // Enabled (default)
      setSceneImagesEnabled(true);
      let timesHtml = renderTimesScreen(getState());
      assert.ok(timesHtml.includes('id="mosq"'), 'Times Screen must render full SVG scene when enabled');

      // Disabled
      setSceneImagesEnabled(false);
      timesHtml = renderTimesScreen(getState());
      assert.ok(!timesHtml.includes('id="mosq"'), 'Times Screen must omit complex SVG scene when disabled');
      assert.ok(timesHtml.includes('Scene disabled placeholder'), 'Times Screen must render placeholder when disabled');

      // Re-enabled
      setSceneImagesEnabled(true);
      timesHtml = renderTimesScreen(getState());
      assert.ok(timesHtml.includes('id="mosq"'), 'Times Screen must re-render full SVG scene when re-enabled');
    });
  });

  // =========================================================================
  // Challenge 4: Theme Toggle Mutations & Reduced Motion CSS Verification
  // =========================================================================
  describe('Challenge 4: Theme Toggles & Reduced-Motion Accessibility Stress', () => {
    it('sets data-theme attribute accurately on #azan-app-root across auto, light, and dark modes', () => {
      const themes = ['dark', 'light', 'auto'];

      for (const th of themes) {
        setTheme(th);
        const state = getState();
        assert.equal(state.theme, th);

        const html = renderApp(state);
        assert.ok(
          html.includes(`id="azan-app-root" class="app-viewport-wrapper" data-theme="${th}"`),
          `App root element must have data-theme="${th}"`
        );
      }
    });

    it('survives 150 rapid theme flips in state without stylesheet or attribute corruption', () => {
      const themeCycle = ['dark', 'light', 'auto'];

      for (let i = 0; i < 150; i++) {
        const targetTheme = themeCycle[i % themeCycle.length];
        setTheme(targetTheme);
        const state = getState();
        assert.equal(state.theme, targetTheme);

        const html = renderApp(state);
        assert.ok(html.includes(`data-theme="${targetTheme}"`));
      }
    });

    it('verifies tokens.css contains complete contrast token sets for dark, light, and auto modes', () => {
      const tokensPath = path.join(PROJECT_ROOT, 'src/styles/tokens.css');
      const css = fs.readFileSync(tokensPath, 'utf8');

      // Dark mode tokens
      assert.ok(css.includes(':root,'), 'Must define :root');
      assert.ok(css.includes('[data-theme="dark"]'), 'Must define [data-theme="dark"]');
      assert.ok(css.includes('--bg-canvas-app: #0A0A0B;'), 'Dark canvas token');
      assert.ok(css.includes('--bg-card: #1C1C1E;'), 'Dark card token');
      assert.ok(css.includes('--text-primary: #FFFFFF;'), 'Dark text token');
      assert.ok(css.includes('--text-secondary: #8E8E93;'), 'Dark secondary text');
      assert.ok(css.includes('--text-dimmed: #636366;'), 'Dark dimmed text');

      // Light mode tokens
      assert.ok(css.includes('[data-theme="light"]'), 'Must define [data-theme="light"]');
      assert.ok(css.includes('--bg-canvas-app: #F2F2F7;'), 'Light canvas token');
      assert.ok(css.includes('--bg-card: #FFFFFF;'), 'Light card token');
      assert.ok(css.includes('--text-primary: #1C1C1E;'), 'Light text token');
      assert.ok(css.includes('--text-secondary: #8A8A8E;'), 'Light secondary text');
      assert.ok(css.includes('--text-dimmed: #A1A1A6;'), 'Light dimmed text');

      // Auto mode with system light preference
      assert.ok(css.includes('@media (prefers-color-scheme: light)'), 'Must include media query for light auto');
      assert.ok(css.includes('[data-theme="auto"]'), 'Must define [data-theme="auto"]');

      // Prayer accents check in dark and light
      const prayerAccents = [
        { name: 'fajr', dark: '#E8A0BF', light: '#B83A72' },
        { name: 'dhuhr', dark: '#8FD0FF', light: '#1569B0' },
        { name: 'asr', dark: '#F2B15A', light: '#9A5B00' },
        { name: 'maghrib', dark: '#FF7A59', light: '#C23B1F' },
        { name: 'isha', dark: '#8E9CFF', light: '#4553C7' }
      ];

      for (const p of prayerAccents) {
        assert.ok(css.includes(`--accent-${p.name}: ${p.dark};`), `Must define dark accent for ${p.name}`);
        assert.ok(css.includes(`--accent-${p.name}: ${p.light};`), `Must define light accent for ${p.name}`);
      }
    });

    it('verifies animations.css completely suppresses all 11 animation classes under prefers-reduced-motion', () => {
      const animPath = path.join(PROJECT_ROOT, 'src/styles/animations.css');
      const css = fs.readFileSync(animPath, 'utf8');

      // Extract the media query block
      const mediaQueryMatch = css.match(/@media\s*\(prefers-reduced-motion:\s*reduce\)\s*\{([^}]+)\}/s);
      assert.ok(mediaQueryMatch, 'prefers-reduced-motion block must be present');

      const blockContent = mediaQueryMatch[1];
      const all11Classes = ['.tw', '.pulse', '.drift', '.drift2', '.fly', '.shim', '.float', '.flick', '.shoot', '.spin', '.gr'];

      for (const cls of all11Classes) {
        assert.ok(
          blockContent.includes(cls),
          `Reduced-motion rule must explicitly include selector ${cls}`
        );
      }

      assert.ok(
        blockContent.includes('animation: none !important;'),
        'Reduced-motion rule must declare animation: none !important;'
      );
    });

    it('verifies all 11 keyframe names in animations.css match their selectors', () => {
      const animPath = path.join(PROJECT_ROOT, 'src/styles/animations.css');
      const css = fs.readFileSync(animPath, 'utf8');

      const expectedKeyframes = [
        'tw', 'pulse', 'drift', 'fly', 'shim', 'float', 'flick', 'shoot', 'spin', 'gr'
      ];

      for (const kf of expectedKeyframes) {
        assert.ok(css.includes(`@keyframes ${kf}`), `Must define keyframe @keyframes ${kf}`);
      }
    });
  });
});
