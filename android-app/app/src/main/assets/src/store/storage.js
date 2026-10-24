/**
 * Persistence Manager for Application State
 * Handles localStorage reading, writing, fallback in-memory storage, and schema sanitization.
 */

import { DEFAULT_STATE, getDefaultState } from './defaultState.js';
import { AUTHORITIES } from '../core/authorities.js';
import { clampAdjustment } from '../core/types.js';

export const STORAGE_KEY = 'azan_app_state_v1';

/**
 * In-memory fallback storage when localStorage or window is unavailable (e.g. Node.js environment)
 */
class MemoryStorage {
  constructor() {
    this._store = new Map();
  }

  getItem(key) {
    return this._store.has(key) ? this._store.get(key) : null;
  }

  setItem(key, value) {
    this._store.set(key, String(value));
  }

  removeItem(key) {
    this._store.delete(key);
  }

  clear() {
    this._store.clear();
  }
}

const memoryStorageInstance = new MemoryStorage();
let activeStorage = null;

/**
 * Resolves the active storage backend (localStorage or in-memory fallback).
 * @returns {{ getItem: Function, setItem: Function, removeItem: Function, clear?: Function }}
 */
export function getStorageBackend() {
  if (activeStorage) {
    return activeStorage;
  }
  try {
    if (typeof window !== 'undefined' && window.localStorage) {
      // Test storage accessibility (handles incognito mode quota or security restrictions)
      const testKey = '__azan_storage_test__';
      window.localStorage.setItem(testKey, '1');
      window.localStorage.removeItem(testKey);
      return window.localStorage;
    }
    if (typeof globalThis !== 'undefined' && globalThis.localStorage) {
      return globalThis.localStorage;
    }
  } catch (e) {
    // Fall back to memory storage on SecurityError or QuotaExceededError
  }
  return memoryStorageInstance;
}

/**
 * Sets an explicit storage backend (useful for isolated unit testing).
 * @param {Object|null} backend
 */
export function setStorageBackend(backend) {
  activeStorage = backend;
}

/**
 * Validates and sanitizes a raw state object, merging missing or corrupt properties with DEFAULT_STATE.
 * @param {any} raw
 * @returns {typeof DEFAULT_STATE}
 */
export function sanitizeState(raw) {
  const fallback = getDefaultState();
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return fallback;
  }

  // 1. Location
  const location = {};
  if (raw.location && typeof raw.location === 'object') {
    location.name = typeof raw.location.name === 'string' && raw.location.name.trim().length > 0
      ? raw.location.name.trim()
      : fallback.location.name;

    const lat = Number(raw.location.latitude);
    location.latitude = !isNaN(lat) && lat >= -90 && lat <= 90 ? lat : fallback.location.latitude;

    const lng = Number(raw.location.longitude);
    location.longitude = !isNaN(lng) && lng >= -180 && lng <= 180 ? lng : fallback.location.longitude;

    if (typeof raw.location.timezone === 'string') {
      location.timezone = raw.location.timezone;
    } else {
      location.timezone = fallback.location.timezone;
    }
  } else {
    Object.assign(location, fallback.location);
  }

  // 2. Calculation Settings
  const calculation = {};
  const knownAuthorities = Object.keys(AUTHORITIES);
  if (raw.calculation && typeof raw.calculation === 'object') {
    const auth = raw.calculation.authority;
    calculation.authority = knownAuthorities.includes(auth) ? auth : fallback.calculation.authority;

    const madhab = raw.calculation.madhab;
    calculation.madhab = ['shafi', 'hanafi'].includes(madhab) ? madhab : fallback.calculation.madhab;

    const rule = raw.calculation.highLatitudeRule;
    calculation.highLatitudeRule = ['middleOfTheNight', 'seventhOfTheNight', 'twilightAngle'].includes(rule)
      ? rule
      : fallback.calculation.highLatitudeRule;

    calculation.adjustments = {};
    const prayerKeys = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
    const rawAdj = raw.calculation.adjustments || {};
    for (const key of prayerKeys) {
      calculation.adjustments[key] = clampAdjustment(rawAdj[key] || 0);
    }

    const gOffset = Number(raw.calculation.globalOffset);
    calculation.globalOffset = clampAdjustment(isNaN(gOffset) ? 0 : gOffset);
  } else {
    Object.assign(calculation, fallback.calculation);
  }

  // 3. UI / App Settings
  const validThemes = ['auto', 'light', 'dark'];
  const theme = validThemes.includes(raw.theme) ? raw.theme : fallback.theme;

  const validLanguages = ['arabic', 'english', 'both'];
  const language = validLanguages.includes(raw.language) ? raw.language : fallback.language;

  const sceneImagesEnabled = typeof raw.sceneImagesEnabled === 'boolean'
    ? raw.sceneImagesEnabled
    : fallback.sceneImagesEnabled;

  const validScreens = ['times', 'calculation', 'location', 'settings'];
  const activeScreen = validScreens.includes(raw.activeScreen) ? raw.activeScreen : fallback.activeScreen;

  const validWidgetModes = ['now', 'all'];
  const widgetMode = validWidgetModes.includes(raw.widgetMode) ? raw.widgetMode : fallback.widgetMode;

  const validAdhanSounds = ['makkah', 'madinah', 'alaqsa', 'egypt'];
  const adhanSound = validAdhanSounds.includes(raw.adhanSound) ? raw.adhanSound : fallback.adhanSound;

  const remindersEnabled = typeof raw.remindersEnabled === 'boolean'
    ? raw.remindersEnabled
    : fallback.remindersEnabled;

  const rawReminderMins = Number(raw.reminderMinutesBefore);
  const reminderMinutesBefore = !isNaN(rawReminderMins) && rawReminderMins >= 0 && rawReminderMins <= 120
    ? Math.round(rawReminderMins)
    : fallback.reminderMinutesBefore;

  return {
    location,
    calculation,
    theme,
    language,
    sceneImagesEnabled,
    activeScreen,
    widgetMode,
    adhanSound,
    remindersEnabled,
    reminderMinutesBefore
  };
}

/**
 * Loads and sanitizes application state from storage.
 * @returns {typeof DEFAULT_STATE}
 */
export function loadState() {
  try {
    const storage = getStorageBackend();
    const rawStr = storage.getItem(STORAGE_KEY);
    if (!rawStr) {
      return getDefaultState();
    }
    const parsed = JSON.parse(rawStr);
    return sanitizeState(parsed);
  } catch (err) {
    // If JSON parsing fails or storage access fails, recover cleanly with default state
    return getDefaultState();
  }
}

/**
 * Saves current application state to storage.
 * Strips any runtime transient properties (e.g. calculated schedule) before serialization.
 * @param {Object} state
 * @returns {boolean} True if successfully saved, false otherwise
 */
export function saveState(state) {
  try {
    if (!state || typeof state !== 'object') {
      return false;
    }
    // Extract only persistent state schema
    const persistentData = sanitizeState(state);
    const storage = getStorageBackend();
    storage.setItem(STORAGE_KEY, JSON.stringify(persistentData));
    return true;
  } catch (err) {
    return false;
  }
}

/**
 * Clears saved state from storage.
 */
export function clearState() {
  try {
    const storage = getStorageBackend();
    storage.removeItem(STORAGE_KEY);
  } catch (e) {
    // Ignore clear errors
  }
}
