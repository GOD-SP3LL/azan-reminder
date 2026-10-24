/**
 * Empirical Adversarial Stress Test Suite: Milestone M2 (State Management & Services)
 * Author: Empirical Challenger (Milestone M2)
 *
 * Rigorously stress-tests:
 * 1. Corrupt JSON recovery & malformed data resilience in localStorage.
 * 2. Rapid concurrent state mutations, re-entrancy, and subscriber consistency.
 * 3. Minute adjustments updates (-60m to +60m) dynamically updating calculated schedule in store.
 * 4. Audio service safety in headless, mock, and failing Web Audio environments.
 * 5. Hijri leap year, lunar month boundaries, and calendar transition stress testing.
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

import {
  suggestAuthority,
  formatCoordinates,
  searchLocations,
  PRESET_LOCATIONS
} from '../../src/services/locationService.js';

import {
  formatHijriDate,
  formatGregorianDate,
  isRamadan,
  getHijriDate,
  HIJRI_MONTHS
} from '../../src/services/hijriService.js';

import {
  getAvailableSounds,
  playAdhanPreview,
  stopAdhanPreview,
  isPlaying,
  getCurrentPlayingSoundId
} from '../../src/services/audioService.js';

describe('Empirical Adversarial Stress Tests: Milestone M2', () => {
  beforeEach(() => {
    // Restore default storage backend and clean state
    setStorageBackend(null);
    resetState();
  });

  // =========================================================================
  // Challenge 1: Corrupt JSON & Malformed Storage Recovery
  // =========================================================================
  describe('Challenge 1: Corrupt JSON Recovery & Malformed Storage', () => {
    it('survives completely unparseable syntax, truncated JSON, and primitives in storage', () => {
      const storage = getStorageBackend();
      const corruptPayloads = [
        '{ truncated json without closing brace: ',
        'undefined',
        'null',
        '123456789',
        '"just a plain string"',
        '[1, 2, 3, "array instead of object"]',
        '{"location": ',
        '{"calculation": {"adjustments": {"fajr": NaN}}}',
        '',
        '<<< XML NOT JSON >>>'
      ];

      for (const payload of corruptPayloads) {
        storage.setItem(STORAGE_KEY, payload);
        const recovered = loadState();

        // Must recover safely to default state without throwing
        assert.ok(recovered, `Should recover for payload: ${payload}`);
        assert.equal(recovered.location.name, DEFAULT_STATE.location.name);
        assert.equal(recovered.location.latitude, DEFAULT_STATE.location.latitude);
        assert.equal(recovered.calculation.authority, DEFAULT_STATE.calculation.authority);
        assert.equal(recovered.theme, DEFAULT_STATE.theme);
        assert.equal(recovered.language, DEFAULT_STATE.language);
      }
    });

    it('sanitizes extreme out-of-range coordinates, NaN, and type violations', () => {
      const badState = {
        location: {
          name: '   ', // Empty after trim
          latitude: '999999', // Out of bounds
          longitude: -500, // Out of bounds
          timezone: 12345 // Bad type
        }
      };

      const sanitized = sanitizeState(badState);
      assert.equal(sanitized.location.name, DEFAULT_STATE.location.name);
      assert.equal(sanitized.location.latitude, DEFAULT_STATE.location.latitude);
      assert.equal(sanitized.location.longitude, DEFAULT_STATE.location.longitude);
      assert.equal(sanitized.location.timezone, DEFAULT_STATE.location.timezone);

      // Verify legitimate boundary coordinates are preserved
      const poleState = {
        location: {
          name: 'North Pole',
          latitude: 90,
          longitude: 180,
          timezone: 'UTC'
        }
      };
      const sanitizedPole = sanitizeState(poleState);
      assert.equal(sanitizedPole.location.latitude, 90);
      assert.equal(sanitizedPole.location.longitude, 180);

      const southPoleState = {
        location: {
          name: 'South Pole',
          latitude: -90,
          longitude: -180,
          timezone: 'UTC'
        }
      };
      const sanitizedSouth = sanitizeState(southPoleState);
      assert.equal(sanitizedSouth.location.latitude, -90);
      assert.equal(sanitizedSouth.location.longitude, -180);
    });

    it('rejects prototype pollution attempts and extraneous unexpected keys', () => {
      const maliciousPayload = JSON.parse(
        '{"calculation": {"authority": "Karachi", "adjustments": {"fajr": 15, "hacked": 999, "__proto__": {"polluted": true}}}, "__proto__": {"admin": true}}'
      );

      const sanitized = sanitizeState(maliciousPayload);

      // Check that only valid prayer adjustment keys exist
      const adjustmentKeys = Object.keys(sanitized.calculation.adjustments);
      assert.deepEqual(adjustmentKeys.sort(), ['asr', 'dhuhr', 'fajr', 'isha', 'maghrib', 'sunrise'].sort());
      assert.equal(sanitized.calculation.adjustments.fajr, 15);
      assert.equal(sanitized.calculation.adjustments.hacked, undefined);
      assert.equal(Object.prototype.polluted, undefined);
      assert.equal(Object.prototype.admin, undefined);
    });

    it('handles failing storage backends (QuotaExceededError, SecurityError) gracefully', () => {
      // Mock a storage backend that throws on setItem (e.g. storage full)
      const failingStorage = {
        getItem: () => null,
        setItem: () => {
          const err = new Error('QuotaExceededError');
          err.name = 'QuotaExceededError';
          throw err;
        },
        removeItem: () => {},
        clear: () => {}
      };

      setStorageBackend(failingStorage);

      // saveState should return false gracefully without throwing
      const saved = saveState(getDefaultState());
      assert.equal(saved, false);

      // setState in reactive store should catch and continue operating without crashing
      assert.doesNotThrow(() => {
        setTheme('light');
      });
      assert.equal(getState().theme, 'light');

      // Mock a storage backend that throws on getItem (e.g. SecurityError in iframe)
      const throwingReadStorage = {
        getItem: () => {
          const err = new Error('SecurityError: The operation is insecure');
          err.name = 'SecurityError';
          throw err;
        },
        setItem: () => {},
        removeItem: () => {},
        clear: () => {}
      };

      setStorageBackend(throwingReadStorage);
      const loaded = loadState();
      assert.equal(loaded.location.name, DEFAULT_STATE.location.name);
    });
  });

  // =========================================================================
  // Challenge 2: Rapid Concurrent Mutations & Subscriber Consistency
  // =========================================================================
  describe('Challenge 2: Rapid Concurrent Mutations & Subscriber Consistency', () => {
    it('maintains subscriber consistency under 200 rapid synchronous state mutations', () => {
      let notificationCount = 0;
      let lastObservedState = null;

      const unsubscribe = subscribe((state) => {
        notificationCount++;
        lastObservedState = state;

        // Subscriber invariant: schedule coordinates must match current location coordinates
        const sched = state.schedule;
        assert.ok(sched, 'Schedule must never be null');
        assert.ok(sched.fajr instanceof Date, 'Fajr must be a valid Date');
        assert.ok(sched.nextPrayerTime instanceof Date, 'nextPrayerTime must be a valid Date');
        assert.equal(typeof sched.timeRemainingSeconds, 'number');
        assert.ok(!isNaN(sched.timeRemainingSeconds), 'timeRemainingSeconds must not be NaN');
      });

      // Rapidly alternate state mutations
      for (let i = 0; i < 200; i++) {
        if (i % 4 === 0) {
          setTheme(i % 2 === 0 ? 'dark' : 'light');
        } else if (i % 4 === 1) {
          setPrayerAdjustment('fajr', (i % 60) - 30);
        } else if (i % 4 === 2) {
          setLanguage(i % 2 === 0 ? 'arabic' : 'english');
        } else {
          setGlobalOffset((i % 20) - 10);
        }
      }

      assert.equal(notificationCount, 200);
      assert.equal(getState().theme, lastObservedState.theme);
      unsubscribe();
    });

    it('resolves concurrent asynchronous mutations without data race corruption', async () => {
      const mutationPromises = [];

      // Launch 50 parallel asynchronous mutations
      for (let i = 0; i < 50; i++) {
        mutationPromises.push(
          new Promise((resolve) => {
            setTimeout(() => {
              setPrayerAdjustment('dhuhr', (i % 30));
              resolve(i);
            }, Math.floor(Math.random() * 20));
          })
        );
      }

      await Promise.all(mutationPromises);

      const state = getState();
      assert.ok(state.calculation.adjustments.dhuhr >= 0 && state.calculation.adjustments.dhuhr <= 30);
      assert.ok(state.schedule.dhuhr instanceof Date);
    });

    it('isolates faulty subscribers without crashing store or interrupting other listeners', () => {
      let healthyListener1Fired = 0;
      let healthyListener2Fired = 0;

      const unsub1 = subscribe(() => {
        healthyListener1Fired++;
      });

      const unsubFaulty = subscribe(() => {
        throw new Error('Fatal error inside buggy subscriber callback!');
      });

      const unsub2 = subscribe(() => {
        healthyListener2Fired++;
      });

      // Mutate state: should not throw despite faulty subscriber
      assert.doesNotThrow(() => {
        setTheme('light');
      });

      assert.equal(healthyListener1Fired, 1);
      assert.equal(healthyListener2Fired, 1);

      unsub1();
      unsubFaulty();
      unsub2();
    });

    it('handles subscriber unregistering during notification cycle cleanly', () => {
      let listener2CallCount = 0;
      let unsub1;

      unsub1 = subscribe(() => {
        // Listener 1 unregisters itself while notification is running
        unsub1();
      });

      const unsub2 = subscribe(() => {
        listener2CallCount++;
      });

      setState({ language: 'arabic' });
      assert.equal(listener2CallCount, 1);

      // Subsequent update should only invoke listener 2
      setState({ language: 'english' });
      assert.equal(listener2CallCount, 2);

      unsub2();
    });

    it('handles guarded re-entrant state updates from subscribers safely', () => {
      let callCount = 0;

      const unsub = subscribe((state) => {
        callCount++;
        // If theme is set to 'light' and screen is not yet 'settings', switch screen re-entrantly
        if (state.theme === 'light' && state.activeScreen !== 'settings') {
          setActiveScreen('settings');
        }
      });

      setTheme('light');

      assert.equal(getState().theme, 'light');
      assert.equal(getState().activeScreen, 'settings');
      assert.equal(callCount, 2, 'Initial update + one re-entrant update');

      unsub();
    });

    it('guarantees defensive copy: subscriber mutating received state cannot corrupt store', () => {
      const unsub = subscribe((snapshot) => {
        // Adversarial subscriber attempts to mutate store through received snapshot
        snapshot.location.latitude = 999;
        snapshot.calculation.adjustments.fajr = 999;
        snapshot.theme = 'neon';
      });

      setState({ theme: 'dark' });

      const storeState = getState();
      assert.equal(storeState.location.latitude, DEFAULT_STATE.location.latitude);
      assert.equal(storeState.calculation.adjustments.fajr, 0);
      assert.equal(storeState.theme, 'dark');

      unsub();
    });
  });

  // =========================================================================
  // Challenge 3: Minute Adjustments (-60m to +60m) Dynamic Recalculation
  // =========================================================================
  describe('Challenge 3: Minute Adjustments (-60m to +60m) Dynamic Recalculation', () => {
    it('empirically verifies exact -60m and +60m boundary offsets for all 6 prayers', () => {
      const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];

      for (const prayer of prayers) {
        // Reset state to clean defaults
        resetState();
        const baselineTime = getSchedule()[prayer].getTime();

        // 1. Lower boundary: -60 min
        setPrayerAdjustment(prayer, -60);
        let updatedTime = getSchedule()[prayer].getTime();
        let diffMinutes = Math.round((updatedTime - baselineTime) / 60000);
        assert.equal(diffMinutes, -60, `${prayer} should shift by exactly -60 minutes`);
        assert.equal(getState().calculation.adjustments[prayer], -60);

        // 2. Upper boundary: +60 min
        setPrayerAdjustment(prayer, 60);
        updatedTime = getSchedule()[prayer].getTime();
        diffMinutes = Math.round((updatedTime - baselineTime) / 60000);
        assert.equal(diffMinutes, 60, `${prayer} should shift by exactly +60 minutes`);
        assert.equal(getState().calculation.adjustments[prayer], 60);

        // 3. Clamping of out-of-bound values: -999 and +999
        setPrayerAdjustment(prayer, -999);
        assert.equal(getState().calculation.adjustments[prayer], -60);

        setPrayerAdjustment(prayer, 999);
        assert.equal(getState().calculation.adjustments[prayer], 60);
      }
    });

    it('compounds per-prayer adjustments with global offset accurately', () => {
      resetState();

      const baselineFajr = getSchedule().fajr.getTime();
      const baselineMaghrib = getSchedule().maghrib.getTime();

      // Per-prayer offset (+15 Fajr, -25 Maghrib) and global offset (+10)
      setPrayerAdjustment('fajr', 15);
      setPrayerAdjustment('maghrib', -25);
      setGlobalOffset(10);

      const updatedSched = getSchedule();
      const diffFajr = Math.round((updatedSched.fajr.getTime() - baselineFajr) / 60000);
      const diffMaghrib = Math.round((updatedSched.maghrib.getTime() - baselineMaghrib) / 60000);

      // Fajr should be +15 + 10 = +25 min
      assert.equal(diffFajr, 25);
      // Maghrib should be -25 + 10 = -15 min
      assert.equal(diffMaghrib, -15);
    });

    it('dynamically flips activePrayer, nextPrayer, and countdown when minute adjustment shifts boundary', () => {
      resetState();

      const fixedEvaluationDate = new Date('2026-07-21T12:00:00Z');
      recalculateSchedule(fixedEvaluationDate);

      const sched = getSchedule();
      const dhuhrTime = sched.dhuhr;

      // Set reference time to 2 minutes before Dhuhr
      const twoMinutesBeforeDhuhr = new Date(dhuhrTime.getTime() - 2 * 60 * 1000);

      // Recalculate with evaluationNow = 2 min before Dhuhr
      setState({}, { evaluationDate: fixedEvaluationDate, evaluationNow: twoMinutesBeforeDhuhr, forceRecalculate: true });

      let currentSched = getSchedule();
      assert.equal(currentSched.currentPrayer, 'sunrise');
      assert.equal(currentSched.nextPrayer, 'dhuhr');
      assert.equal(Math.round(currentSched.timeRemainingSeconds / 60), 2);
      assert.equal(currentSched.timeRemainingFormatted, 'in 2m');

      // Now apply -5 min adjustment to Dhuhr! (Dhuhr moves earlier by 5 minutes, so it is now in the PAST)
      setPrayerAdjustment('dhuhr', -5);
      // Force evaluate at same reference time and date
      setState({}, { evaluationDate: fixedEvaluationDate, evaluationNow: twoMinutesBeforeDhuhr, forceRecalculate: true });

      currentSched = getSchedule();
      // Active prayer must now flip to Dhuhr, and next prayer must become Asr!
      assert.equal(currentSched.currentPrayer, 'dhuhr');
      assert.equal(currentSched.nextPrayer, 'asr');
      assert.notEqual(currentSched.timeRemainingFormatted, 'in 2m');
    });

    it('safely handles non-integer and string input types in setPrayerAdjustment and setGlobalOffset', () => {
      setPrayerAdjustment('fajr', '45');
      assert.equal(getState().calculation.adjustments.fajr, 45);

      setPrayerAdjustment('sunrise', '-15');
      assert.equal(getState().calculation.adjustments.sunrise, -15);

      setPrayerAdjustment('dhuhr', 12.8);
      assert.equal(getState().calculation.adjustments.dhuhr, 13); // Rounded

      setPrayerAdjustment('asr', NaN);
      assert.equal(getState().calculation.adjustments.asr, 0); // Safe fallback to 0

      setPrayerAdjustment('maghrib', null);
      assert.equal(getState().calculation.adjustments.maghrib, 0);

      setPrayerAdjustment('invalid_prayer_key', 25);
      // Invalid prayer key ignored
      assert.equal(getState().calculation.adjustments.invalid_prayer_key, undefined);

      setGlobalOffset('10');
      assert.equal(getState().calculation.globalOffset, 10);

      setGlobalOffset(NaN);
      assert.equal(getState().calculation.globalOffset, 0);
    });
  });

  // =========================================================================
  // Challenge 4: Audio Service Safety in Headless / Mock Environments
  // =========================================================================
  describe('Challenge 4: Audio Service Safety in Headless & Mock Environments', () => {
    it('verifies all 4 regional adhan sound profiles have valid maqam data', () => {
      const sounds = getAvailableSounds();
      assert.equal(sounds.length, 4);

      const expected = {
        makkah: 'Hijaz',
        madinah: 'Bayati',
        alaqsa: 'Sikah',
        egypt: 'Rast'
      };

      for (const s of sounds) {
        assert.ok(s.id in expected, `Unexpected sound ID: ${s.id}`);
        assert.equal(s.maqam, expected[s.id]);
        assert.ok(s.name.length > 0);
        assert.ok(s.description.length > 0);
      }
    });

    it('safely handles 50 rapid sequential play/stop invocations without leaking timers', () => {
      for (let i = 0; i < 50; i++) {
        const sound = i % 2 === 0 ? 'makkah' : 'madinah';
        const started = playAdhanPreview(sound);
        assert.equal(started, true);
        assert.equal(isPlaying(), true);
        assert.equal(getCurrentPlayingSoundId(), sound);

        if (i % 3 === 0) {
          stopAdhanPreview();
          assert.equal(isPlaying(), false);
          assert.equal(getCurrentPlayingSoundId(), null);
        }
      }

      // Cleanup at end
      stopAdhanPreview();
      assert.equal(isPlaying(), false);
    });

    it('falls back to makkah motif when passed unknown sound identifier', () => {
      const started = playAdhanPreview('non_existent_adhan_sound');
      assert.equal(started, true);
      assert.equal(getCurrentPlayingSoundId(), 'makkah');
      stopAdhanPreview();
    });

    it('is completely safe when onEnd callback throws an uncaught error', async () => {
      let threw = false;

      // Play with a callback that throws
      playAdhanPreview('makkah', () => {
        threw = true;
        throw new Error('Exploding user onEnd callback');
      });

      // Stop adhan preview triggers onEnd; should not crash
      assert.doesNotThrow(() => {
        stopAdhanPreview();
      });

      assert.equal(threw, true);
      assert.equal(isPlaying(), false);
    });

    it('safely operates in simulated browser environment where Web Audio constructor throws', () => {
      // Temporarily mock global window with an AudioContext that throws NotAllowedError
      const originalWindow = globalThis.window;
      globalThis.window = {
        AudioContext: class ThrowingAudioContext {
          constructor() {
            throw new Error('NotAllowedError: The play() request was interrupted');
          }
        }
      };

      try {
        // playAdhanPreview should detect error, fallback to headless timer, and not crash
        let started = false;
        assert.doesNotThrow(() => {
          started = playAdhanPreview('alaqsa');
        });
        assert.equal(started, true);
        assert.equal(isPlaying(), true);
        stopAdhanPreview();
      } finally {
        // Restore environment
        if (originalWindow !== undefined) {
          globalThis.window = originalWindow;
        } else {
          delete globalThis.window;
        }
      }
    });
  });

  // =========================================================================
  // Challenge 5: Hijri Leap Year & Month Transition Stress Testing
  // =========================================================================
  describe('Challenge 5: Hijri Leap Year & Lunar Month Transitions', () => {
    it('accurately navigates Islamic New Year transition from 1447H to 1448H', () => {
      // 2026-06-15T12:00:00Z is 29 Dhu al-Hijjah 1447H (last day of 1447H)
      const lastDay1447 = new Date('2026-06-15T12:00:00Z');
      const metaLastDay = getHijriDate(lastDay1447);

      assert.equal(metaLastDay.year, 1447);
      assert.equal(metaLastDay.month, 12);
      assert.equal(metaLastDay.monthName, 'Dhu al-Hijjah');
      assert.equal(metaLastDay.monthNameAr, 'ذو الحجّة');
      assert.equal(metaLastDay.day, 29);
      assert.equal(metaLastDay.isRamadan, false);

      // 2026-06-16T12:00:00Z is 1 Muharram 1448H (first day of Islamic Year 1448H)
      const firstDay1448 = new Date('2026-06-16T12:00:00Z');
      const metaFirstDay = getHijriDate(firstDay1448);

      assert.equal(metaFirstDay.year, 1448);
      assert.equal(metaFirstDay.month, 1);
      assert.equal(metaFirstDay.monthName, 'Muharram');
      assert.equal(metaFirstDay.monthNameAr, 'محرّم');
      assert.equal(metaFirstDay.day, 1);
      assert.equal(metaFirstDay.isRamadan, false);
      assert.equal(metaFirstDay.formatted, '1 Muharram 1448H');
    });

    it('accurately formats Hijri leap year with 30 days in Dhu al-Hijjah (1443H and 1448H)', () => {
      // 1443H leap year: 2022-07-29T12:00:00Z is 30 Dhu al-Hijjah 1443H
      const leapDay1443 = new Date('2022-07-29T12:00:00Z');
      const meta1443 = getHijriDate(leapDay1443);
      assert.equal(meta1443.year, 1443);
      assert.equal(meta1443.month, 12);
      assert.equal(meta1443.day, 30);
      assert.ok(meta1443.formatted.startsWith('30 '));
      assert.ok(meta1443.formatted.endsWith('1443H'));
      assert.ok(meta1443.formatted.includes('Hijjah'));

      // Next day 2022-07-30T12:00:00Z transitions to 1 Muharram 1444H
      const newYear1444 = new Date('2022-07-30T12:00:00Z');
      const meta1444 = getHijriDate(newYear1444);
      assert.equal(meta1444.year, 1444);
      assert.equal(meta1444.month, 1);
      assert.equal(meta1444.day, 1);

      // 1448H leap year: 2027-06-05T12:00:00Z is 30 Dhu al-Hijjah 1448H
      const leapDay1448 = new Date('2027-06-05T12:00:00Z');
      const meta1448 = getHijriDate(leapDay1448);
      assert.equal(meta1448.year, 1448);
      assert.equal(meta1448.month, 12);
      assert.equal(meta1448.day, 30);
      assert.ok(meta1448.formatted.startsWith('30 '));
      assert.ok(meta1448.formatted.endsWith('1448H'));
      assert.ok(meta1448.formatted.includes('Hijjah'));
    });

    it('accurately verifies Ramadan entry and exit boundaries (1447H)', () => {
      // Day before Ramadan: 2026-02-17T12:00:00Z (29 Sha'ban 1447H)
      const dayBeforeRamadan = new Date('2026-02-17T12:00:00Z');
      assert.equal(isRamadan(dayBeforeRamadan), false);
      const metaBefore = getHijriDate(dayBeforeRamadan);
      assert.equal(metaBefore.month, 8);
      assert.equal(metaBefore.monthName, "Sha'ban");
      assert.equal(metaBefore.isRamadan, false);

      // Day 1 of Ramadan: 2026-02-18T12:00:00Z (1 Ramadan 1447H)
      const day1Ramadan = new Date('2026-02-18T12:00:00Z');
      assert.equal(isRamadan(day1Ramadan), true);
      const metaDay1 = getHijriDate(day1Ramadan);
      assert.equal(metaDay1.month, 9);
      assert.equal(metaDay1.monthName, 'Ramadan');
      assert.equal(metaDay1.day, 1);
      assert.equal(metaDay1.isRamadan, true);

      // Mid-Ramadan: 2026-03-04T12:00:00Z (15 Ramadan 1447H)
      const midRamadan = new Date('2026-03-04T12:00:00Z');
      assert.equal(isRamadan(midRamadan), true);
      assert.equal(getHijriDate(midRamadan).isRamadan, true);

      // Last day of Ramadan: 2026-03-19T12:00:00Z (30 Ramadan 1447H)
      const lastDayRamadan = new Date('2026-03-19T12:00:00Z');
      assert.equal(isRamadan(lastDayRamadan), true);
      assert.equal(getHijriDate(lastDayRamadan).month, 9);
      assert.equal(getHijriDate(lastDayRamadan).day, 30);

      // Eid al-Fitr (1 Shawwal 1447H): 2026-03-20T12:00:00Z
      const eidAlFitr = new Date('2026-03-20T12:00:00Z');
      assert.equal(isRamadan(eidAlFitr), false);
      const metaEid = getHijriDate(eidAlFitr);
      assert.equal(metaEid.month, 10);
      assert.equal(metaEid.monthName, 'Shawwal');
      assert.equal(metaEid.day, 1);
      assert.equal(metaEid.isRamadan, false);
    });

    it('evaluates Gregorian Leap Day (2028-02-29) and year boundary (2026-12-31 to 2027-01-01)', () => {
      // Leap Day Feb 29, 2028
      const leapDayGregorian = new Date('2028-02-29T12:00:00Z');
      const metaLeap = getHijriDate(leapDayGregorian);
      assert.ok(metaLeap.formatted.endsWith('H'));
      assert.equal(metaLeap.gregorianFormatted, 'Tuesday, February 29, 2028');

      // Year boundary Dec 31 -> Jan 1
      const dec31 = new Date('2026-12-31T12:00:00Z');
      const jan1 = new Date('2027-01-01T12:00:00Z');
      const metaDec = getHijriDate(dec31);
      const metaJan = getHijriDate(jan1);

      assert.equal(metaDec.gregorianFormatted, 'Thursday, December 31, 2026');
      assert.equal(metaJan.gregorianFormatted, 'Friday, January 1, 2027');
      assert.ok(metaDec.formatted.endsWith('H'));
      assert.ok(metaJan.formatted.endsWith('H'));
    });

    it('safely handles degenerate date inputs (null, undefined, invalid dates, NaN)', () => {
      const corruptInputs = [null, undefined, 'invalid-date', new Date('invalid'), NaN];

      for (const input of corruptInputs) {
        assert.doesNotThrow(() => {
          const formatted = formatHijriDate(input);
          assert.equal(typeof formatted, 'string');
        });

        assert.doesNotThrow(() => {
          const greg = formatGregorianDate(input);
          assert.equal(typeof greg, 'string');
        });

        assert.doesNotThrow(() => {
          const ramadan = isRamadan(input);
          assert.equal(typeof ramadan, 'boolean');
        });

        assert.doesNotThrow(() => {
          const meta = getHijriDate(input);
          assert.equal(typeof meta.day, 'number');
          assert.equal(typeof meta.month, 'number');
          assert.equal(typeof meta.year, 'number');
          assert.equal(typeof meta.formatted, 'string');
        });
      }
    });
  });
});
