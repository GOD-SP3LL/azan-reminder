/**
 * Reactive Application State Store
 * Centralized store managing application preferences, reactive subscriptions,
 * automatic prayer schedule computation, and storage synchronization.
 */

import { DEFAULT_STATE, getDefaultState } from './defaultState.js';
import { loadState, saveState, clearState } from './storage.js';
import { calculatePrayerSchedule } from '../core/adhanWrapper.js';
import { clampAdjustment } from '../core/types.js';

// Internal state storage
let currentState = loadState();
let currentSchedule = computeScheduleForState(currentState);
const listeners = new Set();

/**
 * Computes prayer schedule for a given state object.
 * @param {Object} state
 * @param {Date|string|number} [evalDate]
 * @param {Date|string|number} [evalNow]
 * @returns {import('../core/types.js').CalculatedPrayerSchedule}
 */
function computeScheduleForState(state, evalDate = null, evalNow = null) {
  try {
    return calculatePrayerSchedule({
      coordinates: {
        latitude: state.location.latitude,
        longitude: state.location.longitude
      },
      date: evalDate || new Date(),
      now: evalNow || new Date(),
      authority: state.calculation.authority,
      madhab: state.calculation.madhab,
      highLatitudeRule: state.calculation.highLatitudeRule,
      adjustments: state.calculation.adjustments,
      globalOffset: state.calculation.globalOffset
    });
  } catch (err) {
    // Fallback if calculation fails
    return calculatePrayerSchedule({
      coordinates: {
        latitude: DEFAULT_STATE.location.latitude,
        longitude: DEFAULT_STATE.location.longitude
      },
      date: evalDate || new Date()
    });
  }
}

/**
 * Notifies all active subscribers with the current state and schedule.
 */
function notifyListeners() {
  const stateSnapshot = getState();
  for (const listener of listeners) {
    try {
      listener(stateSnapshot);
    } catch (e) {
      // Prevent faulty listener from interrupting other subscribers
    }
  }
}

/**
 * Returns current snapshot of application state, including calculated prayer schedule.
 * @returns {Object}
 */
export function getState() {
  return {
    ...currentState,
    location: { ...currentState.location },
    calculation: {
      ...currentState.calculation,
      adjustments: { ...currentState.calculation.adjustments }
    },
    schedule: currentSchedule
  };
}

/**
 * Returns the current calculated prayer schedule.
 * @returns {Object}
 */
export function getSchedule() {
  return currentSchedule;
}

/**
 * Updates application state via partial object or updater function.
 * Automatically recalculates prayer schedule if location or calculation settings change,
 * saves to storage, and notifies subscribers.
 * @param {Object|Function} partialOrUpdater
 * @param {Object} [options]
 * @param {Date} [options.evaluationDate] - Optional evaluation date for schedule
 * @param {Date} [options.evaluationNow] - Optional reference time for active prayer
 */
export function setState(partialOrUpdater, options = {}) {
  const prevLocation = currentState.location;
  const prevCalc = currentState.calculation;

  const updates = typeof partialOrUpdater === 'function'
    ? partialOrUpdater(getState())
    : partialOrUpdater;

  if (!updates || typeof updates !== 'object') {
    return;
  }

  // Merge updates deeply
  const nextLocation = updates.location
    ? { ...currentState.location, ...updates.location }
    : currentState.location;

  let nextCalculation = currentState.calculation;
  if (updates.calculation) {
    nextCalculation = {
      ...currentState.calculation,
      ...updates.calculation,
      adjustments: updates.calculation.adjustments
        ? { ...currentState.calculation.adjustments, ...updates.calculation.adjustments }
        : currentState.calculation.adjustments
    };
  }

  currentState = {
    ...currentState,
    ...updates,
    location: nextLocation,
    calculation: nextCalculation
  };

  // Check if schedule needs recalculation
  const locationChanged =
    prevLocation.latitude !== nextLocation.latitude ||
    prevLocation.longitude !== nextLocation.longitude;

  const calcChanged =
    prevCalc.authority !== nextCalculation.authority ||
    prevCalc.madhab !== nextCalculation.madhab ||
    prevCalc.highLatitudeRule !== nextCalculation.highLatitudeRule ||
    prevCalc.globalOffset !== nextCalculation.globalOffset ||
    JSON.stringify(prevCalc.adjustments) !== JSON.stringify(nextCalculation.adjustments);

  if (locationChanged || calcChanged || options.forceRecalculate || options.evaluationDate || options.evaluationNow) {
    currentSchedule = computeScheduleForState(
      currentState,
      options.evaluationDate,
      options.evaluationNow
    );
  }

  // Persist state
  saveState(currentState);

  // Notify subscribers
  notifyListeners();
}

/**
 * Subscribes a listener callback to state changes.
 * @param {Function} listener
 * @returns {Function} Unsubscribe function
 */
export function subscribe(listener) {
  if (typeof listener !== 'function') {
    return () => {};
  }
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/**
 * Resets application state to defaults, clears storage, recalculates schedule, and notifies listeners.
 */
export function resetState() {
  clearState();
  currentState = getDefaultState();
  currentSchedule = computeScheduleForState(currentState);
  saveState(currentState);
  notifyListeners();
}

/**
 * Forces a recalculation of the prayer schedule (e.g. on second/minute tick or simulator step).
 * @param {Date} [evaluationDate]
 * @param {Date} [evaluationNow]
 */
export function recalculateSchedule(evaluationDate, evaluationNow) {
  currentSchedule = computeScheduleForState(currentState, evaluationDate, evaluationNow);
  notifyListeners();
}

// -------------------------------------------------------------------------
// Action Helpers
// -------------------------------------------------------------------------

/**
 * Sets selected location.
 * @param {{ name: string, latitude: number, longitude: number, timezone?: string }} location
 */
export function setLocation(location) {
  if (!location || typeof location !== 'object') return;
  setState({ location });
}

/**
 * Sets calculation settings.
 * @param {Object} calculation
 */
export function setCalculationSettings(calculation) {
  if (!calculation || typeof calculation !== 'object') return;
  setState({ calculation });
}

/**
 * Sets minute adjustment (-60 to +60 min) for a specific prayer.
 * @param {'fajr'|'sunrise'|'dhuhr'|'asr'|'maghrib'|'isha'} prayer
 * @param {number} minutes
 */
export function setPrayerAdjustment(prayer, minutes) {
  const prayerKeys = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
  if (!prayerKeys.includes(prayer)) return;

  const clamped = clampAdjustment(minutes);
  setState(state => ({
    calculation: {
      ...state.calculation,
      adjustments: {
        ...state.calculation.adjustments,
        [prayer]: clamped
      }
    }
  }));
}

/**
 * Sets global minute offset (-60 to +60 min) across all prayers.
 * @param {number} minutes
 */
export function setGlobalOffset(minutes) {
  const clamped = clampAdjustment(minutes);
  setState(state => ({
    calculation: {
      ...state.calculation,
      globalOffset: clamped
    }
  }));
}

/**
 * Sets application visual theme.
 * @param {'auto'|'light'|'dark'} theme
 */
export function setTheme(theme) {
  if (['auto', 'light', 'dark'].includes(theme)) {
    setState({ theme });
  }
}

/**
 * Sets prayer name language display mode.
 * @param {'arabic'|'english'|'both'} language
 */
export function setLanguage(language) {
  if (['arabic', 'english', 'both'].includes(language)) {
    setState({ language });
  }
}

/**
 * Sets active screen.
 * @param {'times'|'calculation'|'location'|'settings'} activeScreen
 */
export function setActiveScreen(activeScreen) {
  if (['times', 'calculation', 'location', 'settings'].includes(activeScreen)) {
    setState({ activeScreen });
  }
}

/**
 * Sets widget simulator mode.
 * @param {'now'|'all'} widgetMode
 */
export function setWidgetMode(widgetMode) {
  if (['now', 'all'].includes(widgetMode)) {
    setState({ widgetMode });
  }
}

/**
 * Sets active Adhan sound preview.
 * @param {'makkah'|'madinah'|'alaqsa'|'egypt'} adhanSound
 */
export function setAdhanSound(adhanSound) {
  if (['makkah', 'madinah', 'alaqsa', 'egypt'].includes(adhanSound)) {
    setState({ adhanSound });
  }
}

/**
 * Sets reminder alerts enabled.
 * @param {boolean} remindersEnabled
 */
export function setRemindersEnabled(remindersEnabled) {
  setState({ remindersEnabled: Boolean(remindersEnabled) });
}

/**
 * Sets minutes before prayer for reminder alert.
 * @param {number} reminderMinutesBefore
 */
export function setReminderMinutesBefore(reminderMinutesBefore) {
  const mins = Math.max(0, Math.min(120, Math.round(Number(reminderMinutesBefore) || 0)));
  setState({ reminderMinutesBefore: mins });
}

/**
 * Sets scene images toggle enabled.
 * @param {boolean} sceneImagesEnabled
 */
export function setSceneImagesEnabled(sceneImagesEnabled) {
  setState({ sceneImagesEnabled: Boolean(sceneImagesEnabled) });
}
