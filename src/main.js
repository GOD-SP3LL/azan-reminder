/**
 * Main Web Application Entry Point
 * Orchestrates the interactive Mobile App and the Home-Screen Widget Simulator,
 * keeping both in 100% reactive synchronization with real-time astronomical ephemeris.
 */

import { createApp } from './ui/app.js';
import { renderWidget, attachWidgetListeners } from './ui/widgets/widgetSimulator.js';
import {
  getState,
  setState,
  subscribe,
  recalculateSchedule,
  setTheme,
  setLocation,
  setCalculationSettings,
  resetToDefaults
} from './store/state.js';
import { LOCATIONS } from './services/locationService.js';
import { playAdhanAudio } from './services/audioService.js';

document.addEventListener('DOMContentLoaded', () => {
  const phoneContainer = document.getElementById('phone-app-mount');
  const widgetContainer = document.getElementById('widget-simulator-mount');
  const themeToggleBtn = document.getElementById('btn-toggle-theme');
  const citySelect = document.getElementById('select-quick-city');
  const authoritySelect = document.getElementById('select-quick-authority');
  const asrToggleBtn = document.getElementById('btn-toggle-asr');
  const openAdjustmentsBtn = document.getElementById('btn-open-adjustments');
  const testAdhanBtn = document.getElementById('btn-test-adhan');
  const resetBtn = document.getElementById('btn-reset-defaults');
  const widgetPrayerSelect = document.getElementById('select-widget-prayer');

  let appInstance = null;

  // 1. Mount Mobile Phone Application
  if (phoneContainer) {
    appInstance = createApp(phoneContainer);
  }

  // 2. Render and Sync Widget Simulator
  function updateWidget() {
    if (!widgetContainer) return;
    const currentState = getState();

    // Check if user chose a manual prayer preview for the widget
    const customPrayerKey = widgetPrayerSelect ? widgetPrayerSelect.value : '';
    let stateForWidget = currentState;

    if (customPrayerKey && customPrayerKey !== 'auto') {
      const prayers = currentState.schedule?.prayers || [];
      const chosenPrayer = prayers.find(p => p.key === customPrayerKey);
      if (chosenPrayer) {
        stateForWidget = {
          ...currentState,
          schedule: {
            ...currentState.schedule,
            activePrayer: chosenPrayer
          }
        };
      }
    }

    widgetContainer.innerHTML = renderWidget(stateForWidget, {
      theme: currentState.theme
    });

    attachWidgetListeners(widgetContainer, (newMode) => {
      setState({ widgetMode: newMode });
    });
  }

  // 3. Subscribe to reactive state changes
  subscribe((nextState) => {
    // Sync document background & theme data attribute
    document.documentElement.setAttribute('data-theme', nextState.theme);

    // Sync quick toolbar selectors
    if (citySelect) {
      const match = LOCATIONS.find(loc =>
        Math.abs(loc.latitude - nextState.location.latitude) < 0.01 &&
        Math.abs(loc.longitude - nextState.location.longitude) < 0.01
      );
      if (match) {
        citySelect.value = match.name;
      }
    }

    if (authoritySelect) {
      authoritySelect.value = nextState.calculation.authority;
    }

    if (asrToggleBtn) {
      asrToggleBtn.textContent = `Asr: ${nextState.calculation.madhab === 'hanafi' ? 'Hanafi (2x)' : 'Standard (1x)'}`;
    }

    if (themeToggleBtn) {
      themeToggleBtn.textContent = nextState.theme === 'dark' ? '☀️ Light Mode' : '🌙 Dark Mode';
    }

    updateWidget();
  });

  // 4. Initial Widget Render
  updateWidget();

  // 5. Quick Toolbar Event Listeners
  if (themeToggleBtn) {
    themeToggleBtn.addEventListener('click', () => {
      const current = getState().theme;
      setTheme(current === 'dark' ? 'light' : 'dark');
    });
  }

  if (citySelect) {
    citySelect.addEventListener('change', (e) => {
      const chosen = LOCATIONS.find(l => l.name === e.target.value);
      if (chosen) {
        setLocation(chosen);
      }
    });
  }

  if (authoritySelect) {
    authoritySelect.addEventListener('change', (e) => {
      setCalculationSettings({ authority: e.target.value });
    });
  }

  if (asrToggleBtn) {
    asrToggleBtn.addEventListener('click', () => {
      const currentMadhab = getState().calculation.madhab;
      setCalculationSettings({ madhab: currentMadhab === 'hanafi' ? 'shafi' : 'hanafi' });
    });
  }

  if (openAdjustmentsBtn && appInstance) {
    openAdjustmentsBtn.addEventListener('click', () => {
      appInstance.openAdjustments();
    });
  }

  if (testAdhanBtn) {
    testAdhanBtn.addEventListener('click', () => {
      playAdhanAudio(getState().adhanSound || 'makkah');
    });
  }

  if (resetBtn) {
    resetBtn.addEventListener('click', () => {
      if (confirm('Reset all prayer settings, location, and adjustments back to factory defaults?')) {
        resetToDefaults();
      }
    });
  }

  if (widgetPrayerSelect) {
    widgetPrayerSelect.addEventListener('change', () => {
      updateWidget();
    });
  }

  // 6. Real-time 1s Clock Tick for Widget
  setInterval(() => {
    recalculateSchedule();
    updateWidget();
  }, 1000);
});
