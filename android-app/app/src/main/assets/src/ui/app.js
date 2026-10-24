/**
 * Root UI Application Coordinator
 * Subscribes to reactive state store (src/store/state.js), coordinates screen transitions,
 * manages the manual Time Adjustments modal, syncs theme attributes,
 * and maintains the 1-second real-time clock tick for countdowns and schedule progression.
 */

import { getState, setState, subscribe, recalculateSchedule, setActiveScreen, setTheme } from '../store/state.js';
import { renderTimesScreen, attachTimesScreenListeners } from './screens/timesScreen.js';
import { renderCalculationScreen, attachCalculationScreenListeners } from './screens/calculationScreen.js';
import { renderLocationScreen, attachLocationScreenListeners } from './screens/locationScreen.js';
import { renderSettingsScreen, attachSettingsScreenListeners } from './screens/settingsScreen.js';
import { renderBottomNav, attachNavigationListeners } from './components/navigation.js';
import { renderAdjustmentsModal, attachAdjustmentsModalListeners } from './components/adjustmentsModal.js';
import { SHARED_SVG_DEFS } from './components/scenes.js';

/**
 * Renders the top status bar.
 * @param {string} [clockTime='9:41']
 * @returns {string} HTML markup
 */
export function renderStatusBar(clockTime = '9:41') {
  return `
    <header class="status-bar" aria-label="Device Status Bar">
      <span class="status-bar-time">${clockTime}</span>
      <div class="status-bar-icons">
        <svg width="64" height="12" viewBox="0 0 64 12" aria-hidden="true">
          <rect x="0" y="8" width="3" height="4" rx="1" fill="currentColor"/>
          <rect x="5" y="6" width="3" height="6" rx="1" fill="currentColor"/>
          <rect x="10" y="3" width="3" height="9" rx="1" fill="currentColor"/>
          <rect x="15" y="0" width="3" height="12" rx="1" fill="currentColor"/>
          <rect x="37" y="0.5" width="24" height="11" rx="3" fill="none" stroke="currentColor" opacity=".5"/>
          <rect x="39" y="2.5" width="18" height="7" rx="1.5" fill="currentColor"/>
          <rect x="62" y="4" width="1.5" height="4" rx=".7" fill="currentColor" opacity=".5"/>
        </svg>
      </div>
    </header>
  `.trim();
}

/**
 * Pure rendering function producing the complete HTML shell of the web app.
 *
 * @param {Object} state - Current application state
 * @param {Object} [uiState] - Ephemeral UI state
 * @param {boolean} [uiState.isAdjustmentsOpen=false]
 * @param {boolean} [uiState.showAllCalculationMethods=false]
 * @param {string} [uiState.locationSearchQuery='']
 * @param {boolean} [uiState.useGps=false]
 * @returns {string} Complete HTML string
 */
export function renderApp(state, uiState = {}) {
  const resolvedState = state || getState();
  const activeScreen = resolvedState.activeScreen || 'times';
  const theme = resolvedState.theme || 'dark';

  const {
    isAdjustmentsOpen = false,
    showAllCalculationMethods = false,
    locationSearchQuery = '',
    useGps = false
  } = uiState;

  // Render appropriate screen content
  let screenContent = '';
  switch (activeScreen) {
    case 'calculation':
      screenContent = renderCalculationScreen(resolvedState, showAllCalculationMethods);
      break;
    case 'location':
      screenContent = renderLocationScreen(resolvedState, locationSearchQuery, useGps);
      break;
    case 'settings':
      screenContent = renderSettingsScreen(resolvedState);
      break;
    case 'times':
    default:
      screenContent = renderTimesScreen(resolvedState);
      break;
  }

  // Bottom navigation is visible on all primary tabs (or contextual)
  const bottomNavMarkup = renderBottomNav(activeScreen);

  // Time adjustments modal markup
  const modalMarkup = renderAdjustmentsModal(resolvedState, isAdjustmentsOpen);

  return `
    <div id="azan-app-root" class="app-viewport-wrapper" data-theme="${theme}">
      <!-- Embedded Shared SVG Definitions -->
      <svg width="0" height="0" style="position: absolute" aria-hidden="true">
        <defs>
          ${SHARED_SVG_DEFS}
        </defs>
      </svg>

      <!-- 44px Phone Frame Device Chassis -->
      <main class="phone-frame" role="application" aria-label="Azan Prayer Times App">
        ${renderStatusBar()}
        <div id="screen-viewport" style="flex: 1; display: flex; flex-direction: column; overflow: hidden; position: relative;">
          ${screenContent}
        </div>
        ${bottomNavMarkup}
      </main>

      <!-- Adjustments Modal Container -->
      <div id="modal-container">
        ${modalMarkup}
      </div>
    </div>
  `.trim();
}

/**
 * Initializes and mounts the interactive Azan application into a host DOM element.
 *
 * @param {HTMLElement} hostElement - DOM element container
 * @returns {Object} Application instance handle
 */
export function createApp(hostElement) {
  if (!hostElement || typeof hostElement !== 'object') {
    throw new TypeError('Valid host DOM element is required to mount Azan App.');
  }

  // Internal Ephemeral UI State
  const uiState = {
    isAdjustmentsOpen: false,
    showAllCalculationMethods: false,
    locationSearchQuery: '',
    useGps: false
  };

  let unsubscribe = null;
  let timerId = null;

  /**
   * Re-renders application markup and binds all interactive listeners.
   */
  function render() {
    const currentState = getState();
    hostElement.innerHTML = renderApp(currentState, uiState);
    attachListeners();
  }

  /**
   * Attaches interactive event handlers to the freshly rendered DOM nodes.
   */
  function attachListeners() {
    const currentState = getState();
    const activeScreen = currentState.activeScreen || 'times';

    // 1. Bottom Navigation
    const navBar = hostElement.querySelector('.bottom-nav-bar');
    if (navBar) {
      attachNavigationListeners(navBar, (tabId) => {
        if (tabId === 'times' || tabId === 'settings') {
          setActiveScreen(tabId);
        } else if (tabId === 'qibla') {
          // Navigating to Qibla highlights Qibla
          setActiveScreen('times');
        } else if (tabId === 'calendar') {
          setActiveScreen('times');
        }
      });
    }

    // 2. Screen-specific listeners
    const viewport = hostElement.querySelector('#screen-viewport');
    if (viewport) {
      if (activeScreen === 'times') {
        attachTimesScreenListeners(viewport, {
          onNavigate: (screenName) => setActiveScreen(screenName),
          onToggleReminder: (prayerKey) => {
            // Toggle notification bell preference
            const curr = currentState.remindersEnabled !== false;
            setState({ remindersEnabled: !curr });
          }
        });
      } else if (activeScreen === 'calculation') {
        attachCalculationScreenListeners(viewport, {
          onBack: () => setActiveScreen('times'),
          onToggleMoreMethods: () => {
            uiState.showAllCalculationMethods = !uiState.showAllCalculationMethods;
            render();
          },
          onSelectHighLatRule: () => {
            // Cycle between twilightAngle -> middleOfTheNight -> seventhOfTheNight
            const rules = ['twilightAngle', 'middleOfTheNight', 'seventhOfTheNight'];
            const currentRule = currentState.calculation?.highLatitudeRule || 'twilightAngle';
            const nextIdx = (rules.indexOf(currentRule) + 1) % rules.length;
            setState(s => ({
              calculation: {
                ...s.calculation,
                highLatitudeRule: rules[nextIdx]
              }
            }));
          }
        });
      } else if (activeScreen === 'location') {
        attachLocationScreenListeners(viewport, {
          onBack: () => setActiveScreen('times'),
          onSearch: (query) => {
            uiState.locationSearchQuery = query;
            render();
          },
          onToggleGps: () => {
            uiState.useGps = !uiState.useGps;
            render();
          },
          onSelectLocation: () => {
            // Automatically return to Times screen after location choice
            setActiveScreen('times');
          }
        });
      } else if (activeScreen === 'settings') {
        attachSettingsScreenListeners(viewport, {
          onNavigate: (screenName) => setActiveScreen(screenName),
          onOpenAdjustments: () => {
            uiState.isAdjustmentsOpen = true;
            render();
          },
          onRefresh: () => render()
        });
      }
    }

    // 3. Time Adjustments Modal listeners
    const modalContainer = hostElement.querySelector('#modal-container');
    if (modalContainer && uiState.isAdjustmentsOpen) {
      attachAdjustmentsModalListeners(modalContainer, () => {
        uiState.isAdjustmentsOpen = false;
        render();
      });
    }
  }

  // Subscribe to reactive store
  unsubscribe = subscribe((_nextState) => {
    render();
  });

  // Start 1-second real-time clock tick
  if (typeof setInterval !== 'undefined') {
    timerId = setInterval(() => {
      // Trigger dynamic schedule & countdown recalculation
      recalculateSchedule();
    }, 1000);
  }

  // Initial render
  render();

  return {
    destroy: () => {
      if (unsubscribe) unsubscribe();
      if (timerId) clearInterval(timerId);
      hostElement.innerHTML = '';
    },
    render,
    getState,
    navigate: (screen) => setActiveScreen(screen),
    openAdjustments: () => {
      uiState.isAdjustmentsOpen = true;
      render();
    },
    closeAdjustments: () => {
      uiState.isAdjustmentsOpen = false;
      render();
    }
  };
}
