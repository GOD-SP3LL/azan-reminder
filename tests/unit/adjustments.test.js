/**
 * Unit Tests: Manual Time Adjustment System (-60 to +60 min & Global Offset)
 * Validates minute shifts, lifecycle integration, active prayer transitions, countdowns, and progress %
 */

import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

import {
  calculatePrayerSchedule,
  buildAdjustments
} from '../../src/core/adhanWrapper.js';

import {
  Prayer,
  clampAdjustment,
  formatTimeRemaining,
  calculateProgress
} from '../../src/core/types.js';

describe('Manual Time Adjustment System', () => {
  const coords = { latitude: 40.7128, longitude: -74.0060 }; // New York
  const date = '2026-07-21';

  it('clamps adjustments within [-60, +60] range and handles edge cases', () => {
    assert.equal(clampAdjustment(15), 15);
    assert.equal(clampAdjustment(-30), -30);
    assert.equal(clampAdjustment(60), 60);
    assert.equal(clampAdjustment(-60), -60);
    assert.equal(clampAdjustment(75), 60, 'Values > 60 must clamp to 60');
    assert.equal(clampAdjustment(-120), -60, 'Values < -60 must clamp to -60');
    assert.equal(clampAdjustment('25'), 25);
    assert.equal(clampAdjustment(null), 0);
    assert.equal(clampAdjustment(undefined), 0);
    assert.equal(clampAdjustment(NaN), 0);
  });

  it('correctly builds composite adjustments from per-prayer and global offsets', () => {
    const adj = buildAdjustments({ fajr: 5, maghrib: -3 }, 2);
    assert.equal(adj.fajr, 7, 'Fajr should be 5 + 2 = 7');
    assert.equal(adj.maghrib, -1, 'Maghrib should be -3 + 2 = -1');
    assert.equal(adj.dhuhr, 2, 'Dhuhr should have global offset 2');
    assert.equal(adj.sunrise, 2);
    assert.equal(adj.asr, 2);
    assert.equal(adj.isha, 2);
  });

  it('shifts calculated prayer times by exact minute offsets (+5 min Fajr, -3 min Maghrib)', () => {
    const baseline = calculatePrayerSchedule({
      coordinates: coords,
      date,
      authority: 'NorthAmerica'
    });

    const adjusted = calculatePrayerSchedule({
      coordinates: coords,
      date,
      authority: 'NorthAmerica',
      adjustments: {
        fajr: 5,
        maghrib: -3
      }
    });

    const fajrDiffMs = adjusted.fajr.getTime() - baseline.fajr.getTime();
    const maghribDiffMs = adjusted.maghrib.getTime() - baseline.maghrib.getTime();
    const dhuhrDiffMs = adjusted.dhuhr.getTime() - baseline.dhuhr.getTime();

    assert.equal(fajrDiffMs, 5 * 60 * 1000, 'Fajr must shift by exactly +5 minutes');
    assert.equal(maghribDiffMs, -3 * 60 * 1000, 'Maghrib must shift by exactly -3 minutes');
    assert.equal(dhuhrDiffMs, 0, 'Dhuhr must not shift when no adjustment is applied');
  });

  it('tests maximum boundary offsets (+60 min and -60 min) for all 6 prayers', () => {
    const baseline = calculatePrayerSchedule({ coordinates: coords, date });

    const maxPositive = calculatePrayerSchedule({
      coordinates: coords,
      date,
      adjustments: {
        fajr: 60,
        sunrise: 60,
        dhuhr: 60,
        asr: 60,
        maghrib: 60,
        isha: 60
      }
    });

    const maxNegative = calculatePrayerSchedule({
      coordinates: coords,
      date,
      adjustments: {
        fajr: -60,
        sunrise: -60,
        dhuhr: -60,
        asr: -60,
        maghrib: -60,
        isha: -60
      }
    });

    const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
    for (const p of prayers) {
      assert.equal(
        maxPositive[p].getTime() - baseline[p].getTime(),
        60 * 60 * 1000,
        `+60 min offset failed for ${p}`
      );
      assert.equal(
        maxNegative[p].getTime() - baseline[p].getTime(),
        -60 * 60 * 1000,
        `-60 min offset failed for ${p}`
      );
    }
  });

  it('shifts all prayers uniformly when globalOffset is applied', () => {
    const baseline = calculatePrayerSchedule({ coordinates: coords, date });
    const globalShifted = calculatePrayerSchedule({
      coordinates: coords,
      date,
      globalOffset: 10
    });

    const prayers = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
    for (const p of prayers) {
      assert.equal(
        globalShifted[p].getTime() - baseline[p].getTime(),
        10 * 60 * 1000,
        `Global offset +10 min failed for ${p}`
      );
    }
  });

  it('dynamically flips active and next prayer state when adjustment moves prayer boundary', () => {
    // New York July 21, 2026:
    // Base Fajr: 04:10 EDT (08:10 UTC)
    // Base Sunrise: 05:43 EDT (09:43 UTC)
    //
    // At 04:12 EDT (08:12 UTC):
    const evalTime = new Date(Date.UTC(2026, 6, 21, 8, 12, 0));

    // Case A: Default (no adjustment) -> 08:12 UTC is AFTER Fajr (08:10)
    const baseSchedule = calculatePrayerSchedule({
      coordinates: coords,
      date,
      currentTime: evalTime
    });
    assert.equal(baseSchedule.currentPrayer, Prayer.Fajr);
    assert.equal(baseSchedule.nextPrayer, Prayer.Sunrise);

    // Case B: +5 min Fajr adjustment -> Fajr moves to 04:15 EDT (08:15 UTC)
    // 08:12 UTC is now BEFORE adjusted Fajr (08:15)!
    const shiftedSchedule = calculatePrayerSchedule({
      coordinates: coords,
      date,
      adjustments: { fajr: 5 },
      currentTime: evalTime
    });
    assert.equal(shiftedSchedule.currentPrayer, Prayer.Isha, 'Active prayer should remain Isha from prior night');
    assert.equal(shiftedSchedule.nextPrayer, Prayer.Fajr, 'Next prayer must be Fajr');
    assert.equal(shiftedSchedule.timeRemainingSeconds, 180, 'Time remaining should be exactly 3 minutes (180s)');
    assert.equal(shiftedSchedule.timeRemainingFormatted, 'in 3m');
  });

  it('correctly recalculates countdown and progress % based on adjusted times', () => {
    // New York July 21, 2026:
    // Dhuhr: 13:03 EDT (17:03 UTC)
    // Asr (Hanafi): 18:10 EDT (22:10 UTC)
    //
    // Test at 14:03 EDT (18:03 UTC) -> 1 hour into Dhuhr
    const evalTime = new Date(Date.UTC(2026, 6, 21, 18, 3, 0));

    const defaultSchedule = calculatePrayerSchedule({
      coordinates: coords,
      date,
      madhab: 'hanafi',
      currentTime: evalTime
    });

    assert.equal(defaultSchedule.currentPrayer, Prayer.Dhuhr);
    assert.equal(defaultSchedule.nextPrayer, Prayer.Asr);
    // Total interval: 17:03 to 22:10 = 307 minutes
    // Elapsed: 60 minutes
    // Progress: (60 / 307) * 100 = 19.5%
    assert.equal(defaultSchedule.progressPercent, 19.5);

    // Now shift Dhuhr by +30 min (moves Dhuhr to 17:33 UTC)
    const adjustedSchedule = calculatePrayerSchedule({
      coordinates: coords,
      date,
      madhab: 'hanafi',
      adjustments: { dhuhr: 30 },
      currentTime: evalTime
    });

    // New interval: 17:33 to 22:10 = 277 minutes
    // Elapsed: 18:03 - 17:33 = 30 minutes
    // Progress: (30 / 277) * 100 = 10.8%
    assert.equal(adjustedSchedule.progressPercent, 10.8);
  });
});
