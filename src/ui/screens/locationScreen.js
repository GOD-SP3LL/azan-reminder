/**
 * Location Screen Component
 * Vector map preview with pulsing beacon, GPS toggle, auto-suggested calculation
 * method banner based on coordinates, search input with live search filtering,
 * and saved locations list.
 */

import { searchLocations, formatCoordinates, suggestAuthority, PRESET_LOCATIONS_LIST } from '../../services/locationService.js';
import { setLocation, setCalculationSettings, setState } from '../../store/state.js';
import { AUTHORITY_METADATA } from '../../core/authorities.js';

/**
 * Generates the vector map preview SVG.
 * @param {'dark'|'light'} theme
 * @param {string} accentColor
 * @returns {string} SVG markup
 */
function renderMapPreview(theme = 'dark', accentColor = '#8FD0FF') {
  const isLight = theme === 'light';
  const mapBg = isLight ? '#EDEDF0' : '#2A2A2D';
  const waterFill = isLight ? '#CFE3F2' : '#15222E';
  const parkFill = isLight ? '#D6E8D5' : '#23332B';
  const roadStroke = isLight ? '#FFFFFF' : '#3A3A3E';
  const beaconColor = isLight ? '#1569B0' : '#8FD0FF';

  return `
    <svg width="358" height="150" viewBox="0 0 358 150" role="img" aria-label="Map showing the current location" style="border-radius: 20px; corner-shape: squircle; display: block; flex-shrink: 0">
      <rect width="358" height="150" fill="${mapBg}"/>
      <path d="M0 112 Q60 98 120 110 T240 102 T358 114 V150 H0 Z" fill="${waterFill}"/>
      <rect x="214" y="22" width="64" height="36" rx="8" fill="${parkFill}"/>
      <g stroke="${roadStroke}" stroke-linecap="round" fill="none">
        <path d="M0 42H358M0 78H358" stroke-width="5"/>
        <path d="M60 0V120M150 0V110M250 0V104M320 0V112" stroke-width="5"/>
        <path d="M0 100L358 20" stroke-width="3"/>
        <path d="M104 0V120M200 0V108M290 0V108M0 60H358" stroke-width="2"/>
      </g>
      <circle class="pulse" cx="180" cy="66" r="22" fill="${beaconColor}" opacity=".25"/>
      <circle cx="180" cy="66" r="8" fill="${beaconColor}" stroke="#FFFFFF" stroke-width="3"/>
    </svg>
  `.trim();
}

/**
 * Renders Location Screen.
 *
 * @param {Object} state - Application state
 * @param {string} [searchQuery=''] - Current search filter query
 * @param {boolean} [useCurrentLocation=false] - Whether GPS location is active
 * @returns {string} HTML markup
 */
export function renderLocationScreen(state, searchQuery = '', useCurrentLocation = false) {
  const theme = state?.theme === 'light' ? 'light' : 'dark';
  const currentLocation = state?.location || {
    name: 'New York, NY',
    latitude: 40.7128,
    longitude: -74.0060,
    timezone: 'America/New_York'
  };

  const formattedCoords = formatCoordinates(currentLocation.latitude, currentLocation.longitude);
  const suggestedAuthKey = suggestAuthority(currentLocation.latitude, currentLocation.longitude);
  const suggestedAuthName = AUTHORITY_METADATA[suggestedAuthKey]?.name?.split('(')[0]?.trim() || 'ISNA';

  // Subtitle for suggested method banner
  let regionDesc = 'common method for this region';
  if (suggestedAuthKey === 'NorthAmerica') regionDesc = 'common method for North America';
  else if (suggestedAuthKey === 'UmmAlQura') regionDesc = 'common method for Saudi Arabia';
  else if (suggestedAuthKey === 'Turkey') regionDesc = 'official method for Türkiye';
  else if (suggestedAuthKey === 'Egyptian') regionDesc = 'standard method for Egypt & Arab world';
  else if (suggestedAuthKey === 'Karachi') regionDesc = 'common method for Indian Subcontinent';

  const tzDisplay = currentLocation.timezone ? ` · ${currentLocation.timezone}` : '';
  const bannerSubtitle = `${suggestedAuthName} is the ${regionDesc}. ${formattedCoords}${tzDisplay}`;

  // Filtered locations
  const filteredList = searchLocations(searchQuery);

  const savedLocationsMarkup = filteredList.map(loc => {
    const isSelected = loc.latitude === currentLocation.latitude && loc.longitude === currentLocation.longitude;
    const defaultAuthName = AUTHORITY_METADATA[loc.authority]?.name?.split('(')[0]?.trim() || loc.authority || '';

    return `
      <div class="saved-location-row ${isSelected ? 'selected' : ''}" data-location='${JSON.stringify(loc)}' role="button" tabindex="0">
        <div>
          <div class="switch-label-title" style="${isSelected ? 'font-weight: 700;' : ''}">${loc.name}</div>
          <div class="switch-label-sub">${defaultAuthName}</div>
        </div>
        <div style="display: flex; align-items: center; gap: 6px;">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="var(--text-secondary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M9 6l6 6-6 6"/>
          </svg>
        </div>
      </div>
    `;
  }).join('');

  return `
    <div class="screen-scroll-container location-screen-view">
      <!-- Top Navigation Bar -->
      <div class="screen-top-bar">
        <button type="button" id="btn-loc-back" class="nav-back-btn" aria-label="Back to times">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M15 6l-6 6 6 6"/>
          </svg>
        </button>
        <div class="screen-title">Location</div>
        <div class="nav-spacer"></div>
      </div>

      <!-- Vector Map Preview with Pulsing Beacon -->
      <div class="map-preview-container">
        ${renderMapPreview(theme)}
      </div>

      <!-- "Use Current Location" Toggle Card -->
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        <div class="switch-control-row">
          <div>
            <div class="switch-label-title">Use current location</div>
            <div class="switch-label-sub">Updates automatically as you travel</div>
          </div>
          <button type="button" id="toggle-gps-location" class="toggle-switch ${useCurrentLocation ? 'on' : 'off'}" role="switch" aria-checked="${useCurrentLocation}">
            <div class="toggle-knob"></div>
          </button>
        </div>
      </div>

      <!-- Auto-Suggested Method Banner -->
      <div class="card-compact suggested-banner">
        <div class="banner-badge-icon">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="${theme === 'light' ? '#FFFFFF' : '#0A0A0B'}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M5 12l5 5 9-10"/>
          </svg>
        </div>
        <div>
          <div class="banner-title">Suggested method applied</div>
          <div class="banner-subtitle">${bannerSubtitle}</div>
        </div>
      </div>

      <!-- Search Input Box -->
      <div class="search-input-box">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="11" cy="11" r="6"/>
          <path d="M20 20l-4-4"/>
        </svg>
        <input type="text" id="input-location-search" class="search-field" placeholder="Search city or enter coordinates" value="${searchQuery}" aria-label="Search city or enter coordinates"/>
      </div>

      <!-- Saved Locations List -->
      <div class="section-header-title">SAVED LOCATIONS</div>
      <div class="card-compact" style="overflow: hidden; flex-shrink: 0;">
        ${savedLocationsMarkup || '<div style="padding: 16px; text-align: center; font-size: 13px; color: var(--text-secondary);">No locations found</div>'}
      </div>
    </div>
  `.trim();
}

/**
 * Attaches interactive listeners to Location screen element.
 *
 * @param {HTMLElement} container
 * @param {Object} callbacks
 * @param {Function} [callbacks.onBack]
 * @param {Function} [callbacks.onSearch]
 * @param {Function} [callbacks.onToggleGps]
 * @param {Function} [callbacks.onSelectLocation]
 */
export function attachLocationScreenListeners(container, callbacks = {}) {
  if (!container) return;

  const backBtn = container.querySelector('#btn-loc-back');
  if (backBtn && typeof callbacks.onBack === 'function') {
    backBtn.onclick = () => callbacks.onBack();
  }

  const gpsToggle = container.querySelector('#toggle-gps-location');
  if (gpsToggle && typeof callbacks.onToggleGps === 'function') {
    gpsToggle.onclick = () => callbacks.onToggleGps();
  }

  const searchInput = container.querySelector('#input-location-search');
  if (searchInput && typeof callbacks.onSearch === 'function') {
    searchInput.oninput = (e) => callbacks.onSearch(e.target.value);
  }

  const locationRows = container.querySelectorAll('.saved-location-row');
  locationRows.forEach(row => {
    row.onclick = () => {
      try {
        const raw = row.getAttribute('data-location');
        if (raw) {
          const loc = JSON.parse(raw);
          setLocation({
            name: loc.name,
            latitude: loc.latitude,
            longitude: loc.longitude,
            timezone: loc.timezone || 'UTC'
          });
          if (loc.authority) {
            setCalculationSettings({ authority: loc.authority });
          }
          if (typeof callbacks.onSelectLocation === 'function') {
            callbacks.onSelectLocation(loc);
          }
        }
      } catch (err) {}
    };
  });
}
