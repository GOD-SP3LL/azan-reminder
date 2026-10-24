/**
 * Default Application State
 * Strictly conforming to PROJECT.md § Interface Contracts
 */

export const DEFAULT_STATE = Object.freeze({
  location: Object.freeze({
    name: 'New York, NY',
    latitude: 40.7128,
    longitude: -74.0060,
    timezone: 'America/New_York'
  }),
  calculation: Object.freeze({
    authority: 'NorthAmerica',
    madhab: 'shafi',
    highLatitudeRule: 'twilightAngle',
    adjustments: Object.freeze({
      fajr: 0,
      sunrise: 0,
      dhuhr: 0,
      asr: 0,
      maghrib: 0,
      isha: 0
    }),
    globalOffset: 0
  }),
  theme: 'dark',
  language: 'both',
  sceneImagesEnabled: true,
  activeScreen: 'times',
  widgetMode: 'now',
  adhanSound: 'makkah',
  remindersEnabled: true,
  reminderMinutesBefore: 15
});

/**
 * Returns a deep clone of the default application state.
 * @returns {typeof DEFAULT_STATE}
 */
export function getDefaultState() {
  return JSON.parse(JSON.stringify(DEFAULT_STATE));
}
