/**
 * Unit Tests: Great-Circle Qibla Azimuth & Compass Accuracy
 * Validates forward azimuth to Kaaba within ±0.1° and 8-point compass mapping.
 */

import { describe, it } from 'node:test';
import assert from 'node:assert/strict';

import {
  calculateQibla,
  getCompassCardinal,
  KAABA_COORDINATES
} from '../../src/core/qibla.js';

describe('Great-Circle Qibla Azimuth & Compass Calculation', () => {
  it('computes New York Qibla direction within ±0.1° of 58.48° and returns 58° NE', () => {
    const qibla = calculateQibla(40.7128, -74.0060);
    assert.ok(
      Math.abs(qibla.bearing - 58.48) < 0.1,
      `New York Qibla bearing ${qibla.bearing} must be within ±0.1° of 58.48°`
    );
    assert.equal(qibla.bearingRounded, 58);
    assert.equal(qibla.cardinal, 'NE');
    assert.equal(qibla.qiblaCardinal, '58° NE');
    assert.ok(qibla.distanceKm > 10000 && qibla.distanceKm < 10500);
  });

  it('computes London Qibla direction within ±0.1° of 118.99° and returns 119° SE', () => {
    const qibla = calculateQibla(51.5074, -0.1278);
    assert.ok(
      Math.abs(qibla.bearing - 118.99) < 0.1,
      `London Qibla bearing ${qibla.bearing} must be within ±0.1° of 118.99°`
    );
    assert.equal(qibla.bearingRounded, 119);
    assert.equal(qibla.cardinal, 'SE');
    assert.equal(qibla.qiblaCardinal, '119° SE');
    assert.ok(qibla.distanceKm > 4500 && qibla.distanceKm < 5000);
  });

  it('computes Cairo Qibla direction within ±0.1° of 136.14° and returns 136° SE', () => {
    const qibla = calculateQibla(30.0444, 31.2357);
    assert.ok(
      Math.abs(qibla.bearing - 136.14) < 0.1,
      `Cairo Qibla bearing ${qibla.bearing} must be within ±0.1° of 136.14°`
    );
    assert.equal(qibla.bearingRounded, 136);
    assert.equal(qibla.cardinal, 'SE');
    assert.equal(qibla.qiblaCardinal, '136° SE');
    assert.ok(qibla.distanceKm > 1200 && qibla.distanceKm < 1400);
  });

  it('computes Makkah local Haram precinct Qibla bearing ~324.89° (325° NW)', () => {
    const qibla = calculateQibla(21.4225, 39.8262);
    assert.ok(
      Math.abs(qibla.bearing - 324.89) < 0.1,
      `Makkah Qibla bearing ${qibla.bearing} must be within ±0.1° of 324.89°`
    );
    assert.equal(qibla.bearingRounded, 325);
    assert.equal(qibla.cardinal, 'NW');
    assert.equal(qibla.qiblaCardinal, '325° NW');
  });

  it('handles exact Kaaba location coordinates gracefully', () => {
    const qibla = calculateQibla(KAABA_COORDINATES.latitude, KAABA_COORDINATES.longitude);
    assert.equal(qibla.bearing, 0);
    assert.equal(qibla.distanceKm, 0);
    assert.equal(qibla.cardinal, 'N');
    assert.equal(qibla.qiblaCardinal, '0° N');
  });

  it('verifies 8-point compass division for all 8 cardinal sectors', () => {
    assert.equal(getCompassCardinal(0), 'N');
    assert.equal(getCompassCardinal(20), 'N');
    assert.equal(getCompassCardinal(25), 'NE');
    assert.equal(getCompassCardinal(45), 'NE');
    assert.equal(getCompassCardinal(65), 'NE');
    assert.equal(getCompassCardinal(70), 'E');
    assert.equal(getCompassCardinal(90), 'E');
    assert.equal(getCompassCardinal(115), 'SE');
    assert.equal(getCompassCardinal(135), 'SE');
    assert.equal(getCompassCardinal(175), 'S');
    assert.equal(getCompassCardinal(180), 'S');
    assert.equal(getCompassCardinal(225), 'SW');
    assert.equal(getCompassCardinal(270), 'W');
    assert.equal(getCompassCardinal(315), 'NW');
    assert.equal(getCompassCardinal(350), 'N');
  });

  it('verifies 16-point compass division when requested', () => {
    assert.equal(getCompassCardinal(22.5, 16), 'NNE');
    assert.equal(getCompassCardinal(67.5, 16), 'ENE');
    assert.equal(getCompassCardinal(112.5, 16), 'ESE');
    assert.equal(getCompassCardinal(157.5, 16), 'SSE');
  });

  it('rejects invalid coordinates with descriptive TypeErrors', () => {
    assert.throws(() => calculateQibla(95, 10), /Invalid coordinates/);
    assert.throws(() => calculateQibla(-95, 10), /Invalid coordinates/);
    assert.throws(() => calculateQibla(20, 190), /Invalid coordinates/);
    assert.throws(() => calculateQibla(20, -190), /Invalid coordinates/);
    assert.throws(() => calculateQibla('invalid', 10), /Invalid coordinates/);
  });
});
