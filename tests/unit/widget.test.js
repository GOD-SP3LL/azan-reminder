/**
 * Home-Screen Widget Simulator - Unit Tests (Milestone M4)
 * Verifies rendering fidelity, Dark and Light mode tokens, "Now" and "All Prayers" modes,
 * active prayer highlights, and countdown text.
 */

import { test, describe } from 'node:test';
import assert from 'node:assert/strict';

import {
  renderNowWidget,
  renderAllPrayersWidget,
  renderWidget,
  getWidgetAccentColor
} from '../../src/ui/widgets/widgetSimulator.js';

import { getDefaultState } from '../../src/store/defaultState.js';
import { calculatePrayerSchedule } from '../../src/core/adhanWrapper.js';

describe('Home-Screen Widget Simulator (Milestone M4)', () => {
  const baseState = getDefaultState();
  const schedule = calculatePrayerSchedule({
    coordinates: { latitude: 40.7128, longitude: -74.0060 },
    date: new Date(2026, 6, 21, 14, 0, 0),
    now: new Date(2026, 6, 21, 14, 0, 0),
    authority: 'NorthAmerica',
    madhab: 'hanafi'
  });
  const mockState = { ...baseState, schedule, theme: 'dark' };

  test('1. Accent Color Mapping', () => {
    // Dark theme accents
    assert.equal(getWidgetAccentColor('fajr', 'dark'), '#E8A0BF');
    assert.equal(getWidgetAccentColor('dhuhr', 'dark'), '#8FD0FF');
    assert.equal(getWidgetAccentColor('asr', 'dark'), '#F2B15A');
    assert.equal(getWidgetAccentColor('maghrib', 'dark'), '#FF7A59');
    assert.equal(getWidgetAccentColor('isha', 'dark'), '#8E9CFF');

    // Light theme accents
    assert.equal(getWidgetAccentColor('fajr', 'light'), '#B83A72');
    assert.equal(getWidgetAccentColor('dhuhr', 'light'), '#1569B0');
    assert.equal(getWidgetAccentColor('asr', 'light'), '#9A5B00');
    assert.equal(getWidgetAccentColor('maghrib', 'light'), '#C23B1F');
    assert.equal(getWidgetAccentColor('isha', 'light'), '#4553C7');
  });

  test('2. Renders "Now" Widget (Dark Mode)', () => {
    const html = renderNowWidget(mockState, { theme: 'dark' });

    assert.ok(html.includes('azan-widget-now'), 'Contains widget class');
    assert.ok(html.includes('data-widget-mode="now"'), 'Has correct mode attribute');
    assert.ok(html.includes('width: 380px'), 'Has exact 380px width');
    assert.ok(html.includes('height: 180px'), 'Has exact 180px height');
    assert.ok(html.includes('#1C1C1E'), 'Uses dark card background');
    assert.ok(html.includes('Now'), 'Contains Now tab button');
    assert.ok(html.includes('All Prayers'), 'Contains All Prayers tab button');
    assert.ok(html.includes('aria-pressed="true"'), 'Now tab is pressed');
    assert.ok(html.includes('New York, NY'), 'Displays city name');
  });

  test('3. Renders "Now" Widget (Light Mode)', () => {
    const html = renderNowWidget(mockState, { theme: 'light' });

    assert.ok(html.includes('data-theme="light"'), 'Sets light theme attribute');
    assert.ok(html.includes('#FFFFFF'), 'Uses light card background');
    assert.ok(html.includes('#1C1C1E'), 'Uses dark text in light mode');
    assert.ok(html.includes('#E5E5EA'), 'Uses light tab active background');
  });

  test('4. Renders "All Prayers" Widget (Dark Mode)', () => {
    const html = renderAllPrayersWidget(mockState, { theme: 'dark' });

    assert.ok(html.includes('azan-widget-all'), 'Contains all prayers widget class');
    assert.ok(html.includes('data-widget-mode="all"'), 'Has all mode attribute');
    assert.ok(html.includes('grid-template-columns: 1fr 1fr'), 'Uses 2-column grid');
    assert.ok(html.includes('Fajr'), 'Lists Fajr');
    assert.ok(html.includes('Sunrise'), 'Lists Sunrise');
    assert.ok(html.includes('Dhuhr'), 'Lists Dhuhr');
    assert.ok(html.includes('Asr'), 'Lists Asr');
    assert.ok(html.includes('Maghrib'), 'Lists Maghrib');
    assert.ok(html.includes('Isha'), 'Lists Isha');
    assert.ok(html.includes('#8FD0FF'), 'Highlights current prayer with active dot');
  });

  test('5. Renders "All Prayers" Widget (Light Mode)', () => {
    const html = renderAllPrayersWidget(mockState, { theme: 'light' });

    assert.ok(html.includes('data-theme="light"'), 'Sets light theme');
    assert.ok(html.includes('#1569B0'), 'Highlights current prayer with light mode blue');
    assert.ok(html.includes('#A1A1A6'), 'Uses light past prayer color');
  });

  test('6. renderWidget router delegation', () => {
    const nowHtml = renderWidget({ ...mockState, widgetMode: 'now' });
    assert.ok(nowHtml.includes('azan-widget-now'), 'Delegates to Now widget');

    const allHtml = renderWidget({ ...mockState, widgetMode: 'all' });
    assert.ok(allHtml.includes('azan-widget-all'), 'Delegates to All Prayers widget');
  });
});
