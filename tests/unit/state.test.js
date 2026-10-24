/**
 * Unit Tests: State Management & Persistence Store
 * Validates default state contracts, storage persistence & sanitization,
 * reactive store mutations, subscription notifications, and automatic schedule recalculation.
 */

import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';

import { DEFAULT_STATE, getDefaultState } from '../../src/store/defaultState.js';
import {
  loadState,
  saveState,
  clearState,
  sanitizeState,
  getStorageBackend,
  setStorageBackend,
  STORAGE_KEY
} from '../../src/store/storage.js';

import {
  getState,
  getSchedule,
  setState,
  subscribe,
  resetState,
  setLocation,
  setCalculationSettings,
  setPrayerAdjustment,
  setGlobalOffset,
  setTheme,
  setLanguage,
  setActiveScreen,
  setWidgetMode,
  setAdhanSound,
  setRemindersEnabled,
  setReminderMinutesBefore,
  setSceneImagesEnabled,
  recalculateSchedule
} from '../../src/store/state.js';

describe('State Management Store - Unit Tests', () => {
  beforeEach(() => {
    // Reset state and storage before each test
    resetState();
  });

  describe('1. Default State Contract Compliance', () => {
    it('verifies DEFAULT_STATE matches PROJECT.md interface contract', () => {
      const state = DEFAULT_STATE;

      // Location contract
      assert.equal(state.location.name, 'New York, NY');
      assert.equal(state.location.latitude, 40.7128);
      assert.equal(state.location.longitude, -74.0060);
      assert.equal(state.location.timezone, 'America/New_York');

      // Calculation settings contract
      assert.equal(state.calculation.authority, 'NorthAmerica');
      assert.equal(state.calculation.madhab, 'shafi');
      assert.equal(state.calculation.highLatitudeRule, 'twilightAngle');
      assert.deepEqual(state.calculation.adjustments, {
        fajr: 0,
        sunrise: 0,
        dhuhr: 0,
        asr: 0,
        maghrib: 0,
        isha: 0
      });
      assert.equal(state.calculation.globalOffset, 0);

      // App preferences contract
      assert.equal(state.theme, 'dark');
      assert.equal(state.language, 'both');
      assert.equal(state.sceneImagesEnabled, true);
      assert.equal(state.activeScreen, 'times');
      assert.equal(state.widgetMode, 'now');
      assert.equal(state.adhanSound, 'makkah');
      assert.equal(state.remindersEnabled, true);
      assert.equal(state.reminderMinutesBefore, 15);
    });

    it('getDefaultState returns an independent mutable clone', () => {
      const clone1 = getDefaultState();
      const clone2 = getDefaultState();
      assert.notEqual(clone1, clone2);
      clone1.theme = 'light';
      assert.equal(clone2.theme, 'dark');
    });
  });

  describe('2. Storage Persistence & Schema Sanitization', () => {
    it('saves and reloads state from storage correctly', () => {
      const custom = getDefaultState();
      custom.location.name = 'London, United Kingdom';
      custom.location.latitude = 51.5074;
      custom.location.longitude = -0.1278;
      custom.calculation.authority = 'MuslimWorldLeague';
      custom.calculation.adjustments.fajr = 10;
      custom.theme = 'light';

      const saved = saveState(custom);
      assert.equal(saved, true);

      const loaded = loadState();
      assert.equal(loaded.location.name, 'London, United Kingdom');
      assert.equal(loaded.location.latitude, 51.5074);
      assert.equal(loaded.calculation.authority, 'MuslimWorldLeague');
      assert.equal(loaded.calculation.adjustments.fajr, 10);
      assert.equal(loaded.theme, 'light');
    });

    it('sanitizes corrupt or malformed storage entries gracefully', () => {
      const corrupt = {
        location: {
          name: '',
          latitude: 'invalid-number',
          longitude: 500 // Out of bounds
        },
        calculation: {
          authority: 'NonExistentAuthority123',
          madhab: 'invalid-madhab',
          highLatitudeRule: 'unknown-rule',
          adjustments: {
            fajr: 999, // Should clamp to 60
            maghrib: -120 // Should clamp to -60
          },
          globalOffset: 80 // Should clamp to 60
        },
        theme: 'neon-cyberpunk', // Invalid
        language: 'esperanto', // Invalid
        reminderMinutesBefore: -50 // Invalid
      };

      const sanitized = sanitizeState(corrupt);

      // Reverts invalid coordinates to default
      assert.equal(sanitized.location.name, DEFAULT_STATE.location.name);
      assert.equal(sanitized.location.latitude, DEFAULT_STATE.location.latitude);
      assert.equal(sanitized.location.longitude, DEFAULT_STATE.location.longitude);

      // Reverts invalid authority/madhab to defaults
      assert.equal(sanitized.calculation.authority, DEFAULT_STATE.calculation.authority);
      assert.equal(sanitized.calculation.madhab, DEFAULT_STATE.calculation.madhab);
      assert.equal(sanitized.calculation.highLatitudeRule, DEFAULT_STATE.calculation.highLatitudeRule);

      // Clamps adjustments to [-60, 60]
      assert.equal(sanitized.calculation.adjustments.fajr, 60);
      assert.equal(sanitized.calculation.adjustments.maghrib, -60);
      assert.equal(sanitized.calculation.globalOffset, 60);

      // Reverts invalid UI settings
      assert.equal(sanitized.theme, DEFAULT_STATE.theme);
      assert.equal(sanitized.language, DEFAULT_STATE.language);
      assert.equal(sanitized.reminderMinutesBefore, DEFAULT_STATE.reminderMinutesBefore);
    });

    it('recovers with DEFAULT_STATE if JSON in storage is completely unparseable', () => {
      const storage = getStorageBackend();
      storage.setItem(STORAGE_KEY, '{ invalid corrupt json string !!!');

      const loaded = loadState();
      assert.equal(loaded.location.name, DEFAULT_STATE.location.name);
      assert.equal(loaded.theme, DEFAULT_STATE.theme);
    });

    it('clearState removes persisted item from storage', () => {
      saveState({ theme: 'light' });
      clearState();
      const storage = getStorageBackend();
      assert.equal(storage.getItem(STORAGE_KEY), null);
    });
  });

  describe('3. Reactive Store & Subscriptions', () => {
    it('notifies subscribers upon state change', () => {
      let notified = false;
      let receivedState = null;

      const unsubscribe = subscribe((state) => {
        notified = true;
        receivedState = state;
      });

      setState({ theme: 'light' });

      assert.equal(notified, true);
      assert.equal(receivedState.theme, 'light');
      assert.equal(getState().theme, 'light');

      unsubscribe();
    });

    it('supports functional state updater in setState', () => {
      setState((prev) => ({
        calculation: {
          ...prev.calculation,
          globalOffset: 5
        }
      }));

      assert.equal(getState().calculation.globalOffset, 5);
    });

    it('unsubscribes listener cleanly', () => {
      let callCount = 0;
      const unsubscribe = subscribe(() => {
        callCount++;
      });

      setState({ language: 'arabic' });
      assert.equal(callCount, 1);

      unsubscribe();

      setState({ language: 'english' });
      assert.equal(callCount, 1, 'Unsubscribed listener should not receive further events');
    });

    it('resets state and schedule back to defaults', () => {
      setState({
        theme: 'light',
        language: 'arabic',
        location: { name: 'Makkah', latitude: 21.4225, longitude: 39.8262 }
      });

      resetState();

      const state = getState();
      assert.equal(state.theme, 'dark');
      assert.equal(state.language, 'both');
      assert.equal(state.location.name, 'New York, NY');
      assert.equal(state.location.latitude, 40.7128);
    });
  });

  describe('4. Action Helpers & Schedule Recalculation', () => {
    it('setLocation updates coordinates and triggers schedule recalculation', () => {
      const initialSched = getSchedule();

      setLocation({
        name: 'Makkah, Saudi Arabia',
        latitude: 21.4225,
        longitude: 39.8262,
        timezone: 'Asia/Riyadh'
      });

      const updatedState = getState();
      assert.equal(updatedState.location.name, 'Makkah, Saudi Arabia');

      const updatedSched = getSchedule();
      // Makkah has different prayer times and Qibla than New York
      assert.notEqual(updatedSched.fajr.getTime(), initialSched.fajr.getTime());
      assert.notEqual(updatedSched.qiblaBearing, initialSched.qiblaBearing);
    });

    it('setCalculationSettings updates authority and madhab', () => {
      setCalculationSettings({
        authority: 'Karachi',
        madhab: 'hanafi',
        highLatitudeRule: 'middleOfTheNight'
      });

      const state = getState();
      assert.equal(state.calculation.authority, 'Karachi');
      assert.equal(state.calculation.madhab, 'hanafi');
      assert.equal(state.calculation.highLatitudeRule, 'middleOfTheNight');
    });

    it('setPrayerAdjustment immediately recalculates shifted prayer time', () => {
      const initialFajr = getSchedule().fajr.getTime();

      // Apply +10 min offset to Fajr
      setPrayerAdjustment('fajr', 10);

      const state = getState();
      assert.equal(state.calculation.adjustments.fajr, 10);

      const updatedFajr = getSchedule().fajr.getTime();
      const diffMinutes = Math.round((updatedFajr - initialFajr) / 60000);
      assert.equal(diffMinutes, 10, 'Fajr should shift by exactly +10 minutes');
    });

    it('setGlobalOffset shifts all prayer times uniformly', () => {
      const initialSched = getSchedule();

      // Apply +5 min global offset
      setGlobalOffset(5);

      const updatedSched = getSchedule();

      const diffFajr = Math.round((updatedSched.fajr.getTime() - initialSched.fajr.getTime()) / 60000);
      const diffDhuhr = Math.round((updatedSched.dhuhr.getTime() - initialSched.dhuhr.getTime()) / 60000);
      const diffAsr = Math.round((updatedSched.asr.getTime() - initialSched.asr.getTime()) / 60000);
      const diffMaghrib = Math.round((updatedSched.maghrib.getTime() - initialSched.maghrib.getTime()) / 60000);
      const diffIsha = Math.round((updatedSched.isha.getTime() - initialSched.isha.getTime()) / 60000);

      assert.equal(diffFajr, 5);
      assert.equal(diffDhuhr, 5);
      assert.equal(diffAsr, 5);
      assert.equal(diffMaghrib, 5);
      assert.equal(diffIsha, 5);
    });

    it('updates UI preferences (theme, language, screens, widgetMode, adhanSound)', () => {
      setTheme('light');
      assert.equal(getState().theme, 'light');

      setLanguage('arabic');
      assert.equal(getState().language, 'arabic');

      setActiveScreen('calculation');
      assert.equal(getState().activeScreen, 'calculation');

      setWidgetMode('all');
      assert.equal(getState().widgetMode, 'all');

      setAdhanSound('madinah');
      assert.equal(getState().adhanSound, 'madinah');

      setRemindersEnabled(false);
      assert.equal(getState().remindersEnabled, false);

      setReminderMinutesBefore(30);
      assert.equal(getState().reminderMinutesBefore, 30);

      setSceneImagesEnabled(false);
      assert.equal(getState().sceneImagesEnabled, false);
    });

    it('recalculateSchedule refreshes schedule with specified evaluation date', () => {
      const summerDate = new Date('2026-06-21T12:00:00Z');
      recalculateSchedule(summerDate);

      const sched = getSchedule();
      assert.equal(sched.date.getFullYear(), 2026);
      assert.equal(sched.date.getMonth(), 5); // June (0-indexed)
    });
  });
});
