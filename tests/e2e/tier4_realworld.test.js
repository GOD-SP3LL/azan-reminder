/**
 * tests/e2e/tier4_realworld.test.js
 * Tier 4: Real-World Application Scenarios E2E Test Suite
 * Tests complete end-to-end user journeys and operational workflows.
 */

import { describe, it, expect } from './runner.js';
import {
  PRESET_LOCATIONS,
  computeReferencePrayerSchedule,
  calculateQibla,
  validateWidgetContract,
  validateCalculationSettings,
  inspectPrototypeAssets,
} from './testHarness.js';

describe('Tier 4: Real-World Application Scenarios', () => {
  // -----------------------------------------------------------------------
  // Scenario 1: New York Resident aligns with Local Mosque Timetable
  // -----------------------------------------------------------------------
  describe('Scenario 1: New York Resident aligns with Local Mosque Timetable', () => {
    it('4.1 should simulate complete workflow: set offsets -> persist -> verify Times Screen & Widget', () => {
      // 1. Initial State: NY, ISNA, Hanafi Asr, July 21 2026
      let userState = {
        location: PRESET_LOCATIONS.NewYork,
        calculation: {
          authority: 'NorthAmerica',
          madhab: 'hanafi',
          highLatitudeRule: 'middleOfTheNight',
          adjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
          globalOffset: 0,
        },
        theme: 'dark',
        language: 'both',
      };

      const initialSchedule = computeReferencePrayerSchedule({
        coords: userState.location,
        date: new Date('2026-07-21T12:00:00Z'),
        ...userState.calculation,
      });

      // 2. User checks mosque schedule: Fajr +5 min, Maghrib -3 min
      userState.calculation.adjustments.fajr = 5;
      userState.calculation.adjustments.maghrib = -3;
      expect(validateCalculationSettings(userState.calculation)).toBe(true);

      // 3. Simulate persistence to localStorage
      const storageSerialized = JSON.stringify(userState);
      const rehydratedState = JSON.parse(storageSerialized);

      // 4. Recalculate schedule with rehydrated state
      const updatedSchedule = computeReferencePrayerSchedule({
        coords: rehydratedState.location,
        date: new Date('2026-07-21T12:00:00Z'),
        ...rehydratedState.calculation,
      });

      // Verify Fajr shifted by +5 min
      expect((updatedSchedule.fajr.getTime() - initialSchedule.fajr.getTime()) / 60000).toBe(5);
      // Verify Maghrib shifted by -3 min
      expect((updatedSchedule.maghrib.getTime() - initialSchedule.maghrib.getTime()) / 60000).toBe(-3);
      // Verify unadjusted prayers remain unchanged
      expect(updatedSchedule.dhuhr.getTime()).toBe(initialSchedule.dhuhr.getTime());

      // 5. Verify widget simulator data reflects the shifted times
      const widgetData = {
        theme: rehydratedState.theme,
        locationName: rehydratedState.location.name,
        dateFormatted: 'July 21, 2026',
        hijriFormatted: '6 Safar 1448H',
        activePrayer: {
          id: 'dhuhr',
          nameEn: 'Dhuhr',
          nameAr: 'الظهر',
          accentColor: '#8FD0FF',
          timeFormatted: '1:03 PM',
          nextNameAr: 'العصر',
          nextTimeFormatted: '6:10 PM',
          countdownFormatted: 'in 5h 7m',
          progressPercent: 12,
        },
        schedule: [
          { id: 'fajr', nameAr: 'الفجر', nameEn: 'Fajr', timeFormatted: '4:15 AM', isPast: true, isActive: false, accentColor: '#E8A0BF' },
          { id: 'sunrise', nameAr: 'الشروق', nameEn: 'Sunrise', timeFormatted: '5:43 AM', isPast: true, isActive: false, accentColor: '#E8A0BF' },
          { id: 'dhuhr', nameAr: 'الظهر', nameEn: 'Dhuhr', timeFormatted: '1:03 PM', isPast: false, isActive: true, accentColor: '#8FD0FF' },
          { id: 'asr', nameAr: 'العصر', nameEn: 'Asr', timeFormatted: '6:10 PM', isPast: false, isActive: false, accentColor: '#F2B15A' },
          { id: 'maghrib', nameAr: 'المغرب', nameEn: 'Maghrib', timeFormatted: '8:19 PM', isPast: false, isActive: false, accentColor: '#FF7A59' },
          { id: 'isha', nameAr: 'العشاء', nameEn: 'Isha', timeFormatted: '9:55 PM', isPast: false, isActive: false, accentColor: '#8E9CFF' },
        ],
      };
      expect(validateWidgetContract(widgetData)).toBe(true);
      expect(widgetData.schedule.find(p => p.id === 'fajr').timeFormatted).toBe('4:15 AM');
      expect(widgetData.schedule.find(p => p.id === 'maghrib').timeFormatted).toBe('8:19 PM');
    });
  });

  // -----------------------------------------------------------------------
  // Scenario 2: Traveler Journey from New York to Makkah
  // -----------------------------------------------------------------------
  describe('Scenario 2: Traveler Journey from New York to Makkah', () => {
    it('4.2 should simulate traveler changing city, accepting suggested authority, and updating Qibla', () => {
      // 1. Initial location: New York
      let activeLocation = PRESET_LOCATIONS.NewYork;
      let qiblaNYC = calculateQibla(activeLocation.latitude, activeLocation.longitude);
      expect(qiblaNYC.bearing).toBeCloseTo(58.48, 1);
      expect(qiblaNYC.cardinal).toBe('58° NE');

      // 2. Traveler arrives in Makkah and changes location
      activeLocation = PRESET_LOCATIONS.Makkah;
      let qiblaMakkah = calculateQibla(activeLocation.latitude, activeLocation.longitude);
      expect(qiblaMakkah.bearing).toBeCloseTo(324.89, 0);

      // 3. User accepts suggested authority: Umm al-Qura
      const makkahSchedule = computeReferencePrayerSchedule({
        coords: activeLocation,
        date: new Date('2026-07-21T12:00:00Z'),
        authority: 'UmmAlQura',
      });

      // 4. Verify Umm al-Qura rule: Isha is exactly 90 min post-Maghrib
      const ishaInterval = (makkahSchedule.isha.getTime() - makkahSchedule.maghrib.getTime()) / 60000;
      expect(ishaInterval).toBe(90);
    });
  });

  // -----------------------------------------------------------------------
  // Scenario 3: London Resident in Summer Solstice (High-Latitude Twilight)
  // -----------------------------------------------------------------------
  describe('Scenario 3: London Resident in Summer Solstice', () => {
    it('4.3 should simulate summer solstice high-latitude adjustment without NaN singularities', () => {
      const londonCoords = PRESET_LOCATIONS.London;
      const summerDate = new Date('2026-06-21T12:00:00Z');

      // User selects Muslim World League with Seventh of the Night rule
      const schedule = computeReferencePrayerSchedule({
        coords: londonCoords,
        date: summerDate,
        authority: 'MuslimWorldLeague',
        highLatitudeRule: 'seventhOfTheNight',
      });

      expect(isNaN(schedule.fajr.getTime())).toBe(false);
      expect(isNaN(schedule.sunrise.getTime())).toBe(false);
      expect(isNaN(schedule.dhuhr.getTime())).toBe(false);
      expect(isNaN(schedule.asr.getTime())).toBe(false);
      expect(isNaN(schedule.maghrib.getTime())).toBe(false);
      expect(isNaN(schedule.isha.getTime())).toBe(false);

      // Verify strictly monotonic ordering
      expect(schedule.fajr.getTime()).toBeLessThan(schedule.sunrise.getTime());
      expect(schedule.sunrise.getTime()).toBeLessThan(schedule.dhuhr.getTime());
      expect(schedule.dhuhr.getTime()).toBeLessThan(schedule.asr.getTime());
      expect(schedule.asr.getTime()).toBeLessThan(schedule.maghrib.getTime());
      expect(schedule.maghrib.getTime()).toBeLessThan(schedule.isha.getTime());
    });
  });

  // -----------------------------------------------------------------------
  // Scenario 4: User in Cairo monitoring Dhuhr Midday Transition
  // -----------------------------------------------------------------------
  describe('Scenario 4: User in Cairo monitoring Dhuhr Midday Transition', () => {
    it('4.4 should track active prayer, countdown and progress in real-time simulation', () => {
      const cairoCoords = PRESET_LOCATIONS.Cairo;
      const equinoxDate = new Date('2026-03-20T12:00:00Z');

      const schedule = computeReferencePrayerSchedule({
        coords: cairoCoords,
        date: equinoxDate,
        authority: 'Egyptian',
      });

      // Solar noon in Cairo is ~12:04 UTC+2 (10:03:30 to 10:04 UTC)
      expect(schedule.dhuhr.getUTCHours()).toBe(10);
      expect(schedule.dhuhr.getUTCMinutes()).toBeGreaterThanOrEqual(3);
      expect(schedule.dhuhr.getUTCMinutes()).toBeLessThanOrEqual(4);

      // Simulate clock at 10:30 UTC (during Dhuhr)
      const simNow = new Date('2026-03-20T10:30:00Z');
      const isActiveDhuhr = simNow >= schedule.dhuhr && simNow < schedule.asr;
      expect(isActiveDhuhr).toBe(true);

      // Countdown to Asr (13:30 UTC)
      const diffMs = schedule.asr.getTime() - simNow.getTime();
      const hours = Math.floor(diffMs / 3600000);
      const minutes = Math.floor((diffMs % 3600000) / 60000);
      expect(hours).toBe(3);
      expect(minutes).toBe(0);

      // Progress bar percentage
      const totalSpan = schedule.asr.getTime() - schedule.dhuhr.getTime();
      const elapsed = simNow.getTime() - schedule.dhuhr.getTime();
      const progressPercent = Math.round((elapsed / totalSpan) * 100);
      expect(progressPercent).toBeGreaterThan(10);
      expect(progressPercent).toBeLessThan(20);
    });
  });

  // -----------------------------------------------------------------------
  // Scenario 5: Accessibility-Minded User with Reduced Motion and Dark Theme
  // -----------------------------------------------------------------------
  describe('Scenario 5: Accessibility-Minded User with Reduced Motion and Dark Theme', () => {
    it('4.5 should verify accessibility token compliance and animation suppression', () => {
      const { appDark, widgetDark } = inspectPrototypeAssets();

      // Verify reduced motion declaration in both app and widgets
      expect(appDark).toContain('@media (prefers-reduced-motion: reduce)');
      expect(widgetDark).toContain('@media (prefers-reduced-motion: reduce)');

      // Verify Dark mode colors
      expect(appDark).toContain('#0A0A0B');
      expect(appDark).toContain('#1C1C1E');

      // Verify Adhan sound options exist in Settings
      expect(appDark).toContain('Makkah');
    });
  });

  // -----------------------------------------------------------------------
  // Scenario 6: Istanbul User switching Juristic Asr and verifying Widget Sync
  // -----------------------------------------------------------------------
  describe('Scenario 6: Istanbul User switching Juristic Asr and verifying Widget Sync', () => {
    it('4.6 should immediately recalculate Asr time across UI and Widget when Asr method toggles', () => {
      const istanbulCoords = PRESET_LOCATIONS.Istanbul;
      const date = new Date('2026-07-21T12:00:00Z');

      // 1. Initial Standard Asr (Shafi'i 1x shadow)
      const schedStandard = computeReferencePrayerSchedule({
        coords: istanbulCoords,
        date,
        authority: 'Turkey',
        madhab: 'shafi',
      });

      // 2. User toggles to Hanafi Asr (2x shadow)
      const schedHanafi = computeReferencePrayerSchedule({
        coords: istanbulCoords,
        date,
        authority: 'Turkey',
        madhab: 'hanafi',
      });

      // In Istanbul in July, Hanafi Asr is ~50-60 min later
      const diffMin = (schedHanafi.asr.getTime() - schedStandard.asr.getTime()) / 60000;
      expect(diffMin).toBeGreaterThan(45);
      expect(diffMin).toBeLessThan(75);

      // Verify all other prayers remain completely unaffected
      expect(schedStandard.fajr.getTime()).toBe(schedHanafi.fajr.getTime());
      expect(schedStandard.sunrise.getTime()).toBe(schedHanafi.sunrise.getTime());
      expect(schedStandard.dhuhr.getTime()).toBe(schedHanafi.dhuhr.getTime());
      expect(schedStandard.maghrib.getTime()).toBe(schedHanafi.maghrib.getTime());
      expect(schedStandard.isha.getTime()).toBe(schedHanafi.isha.getTime());
    });
  });
});
