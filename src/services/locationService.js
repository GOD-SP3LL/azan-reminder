/**
 * Location Service
 * Preset locations, search suggestions, coordinate formatting, and authority auto-suggestion.
 */

export const PRESET_LOCATIONS = {
  NewYork: {
    id: 'new-york',
    name: 'New York, NY',
    city: 'New York',
    country: 'United States',
    latitude: 40.7128,
    longitude: -74.0060,
    timezone: 'America/New_York',
    authority: 'NorthAmerica'
  },
  Makkah: {
    id: 'makkah',
    name: 'Makkah, Saudi Arabia',
    city: 'Makkah',
    country: 'Saudi Arabia',
    latitude: 21.4225,
    longitude: 39.8262,
    timezone: 'Asia/Riyadh',
    authority: 'UmmAlQura'
  },
  Istanbul: {
    id: 'istanbul',
    name: 'Istanbul, Turkey',
    city: 'Istanbul',
    country: 'Turkey',
    latitude: 41.0082,
    longitude: 28.9784,
    timezone: 'Europe/Istanbul',
    authority: 'Turkey'
  },
  London: {
    id: 'london',
    name: 'London, United Kingdom',
    city: 'London',
    country: 'United Kingdom',
    latitude: 51.5074,
    longitude: -0.1278,
    timezone: 'Europe/London',
    authority: 'MuslimWorldLeague'
  },
  Cairo: {
    id: 'cairo',
    name: 'Cairo, Egypt',
    city: 'Cairo',
    country: 'Egypt',
    latitude: 30.0444,
    longitude: 31.2357,
    timezone: 'Africa/Cairo',
    authority: 'Egyptian'
  }
};

export const PRESET_LOCATIONS_LIST = Object.values(PRESET_LOCATIONS);
export const LOCATIONS = PRESET_LOCATIONS_LIST;

// Extended global cities catalog for rich search suggestions
const ADDITIONAL_LOCATIONS = [
  {
    id: 'dubai',
    name: 'Dubai, United Arab Emirates',
    city: 'Dubai',
    country: 'United Arab Emirates',
    latitude: 25.2048,
    longitude: 55.2708,
    timezone: 'Asia/Dubai',
    authority: 'Dubai'
  },
  {
    id: 'karachi',
    name: 'Karachi, Pakistan',
    city: 'Karachi',
    country: 'Pakistan',
    latitude: 24.8607,
    longitude: 67.0011,
    timezone: 'Asia/Karachi',
    authority: 'Karachi'
  },
  {
    id: 'toronto',
    name: 'Toronto, Canada',
    city: 'Toronto',
    country: 'Canada',
    latitude: 43.6532,
    longitude: -79.3832,
    timezone: 'America/Toronto',
    authority: 'NorthAmerica'
  },
  {
    id: 'paris',
    name: 'Paris, France',
    city: 'Paris',
    country: 'France',
    latitude: 48.8566,
    longitude: 2.3522,
    timezone: 'Europe/Paris',
    authority: 'MuslimWorldLeague'
  },
  {
    id: 'kuala-lumpur',
    name: 'Kuala Lumpur, Malaysia',
    city: 'Kuala Lumpur',
    country: 'Malaysia',
    latitude: 3.1390,
    longitude: 101.6869,
    timezone: 'Asia/Kuala_Lumpur',
    authority: 'MuslimWorldLeague'
  },
  {
    id: 'jakarta',
    name: 'Jakarta, Indonesia',
    city: 'Jakarta',
    country: 'Indonesia',
    latitude: -6.2088,
    longitude: 106.8456,
    timezone: 'Asia/Jakarta',
    authority: 'MuslimWorldLeague'
  },
  {
    id: 'sydney',
    name: 'Sydney, Australia',
    city: 'Sydney',
    country: 'Australia',
    latitude: -33.8688,
    longitude: 151.2093,
    timezone: 'Australia/Sydney',
    authority: 'MuslimWorldLeague'
  },
  {
    id: 'doha',
    name: 'Doha, Qatar',
    city: 'Doha',
    country: 'Qatar',
    latitude: 25.2854,
    longitude: 51.5310,
    timezone: 'Asia/Qatar',
    authority: 'Qatar'
  },
  {
    id: 'kuwait-city',
    name: 'Kuwait City, Kuwait',
    city: 'Kuwait City',
    country: 'Kuwait',
    latitude: 29.3759,
    longitude: 47.9774,
    timezone: 'Asia/Kuwait',
    authority: 'Kuwait'
  }
];

const ALL_LOCATIONS = [...PRESET_LOCATIONS_LIST, ...ADDITIONAL_LOCATIONS];

/**
 * Auto-suggests calculation authority based on geographical coordinates bounding box.
 * @param {number} lat - Latitude in degrees
 * @param {number} lng - Longitude in degrees
 * @returns {string} Suggested authority ID
 */
export function suggestAuthority(lat, lng) {
  const latitude = Number(lat);
  const longitude = Number(lng);
  if (isNaN(latitude) || isNaN(longitude)) {
    return 'NorthAmerica';
  }

  // North America
  if (latitude >= 24 && latitude <= 50 && longitude >= -130 && longitude <= -65) {
    return 'NorthAmerica';
  }
  // Saudi Arabia & Arabian Peninsula
  if (latitude >= 16 && latitude <= 32 && longitude >= 34 && longitude <= 56) {
    return 'UmmAlQura';
  }
  // Turkey & surrounding region
  if (latitude >= 36 && latitude <= 42 && longitude >= 26 && longitude <= 45) {
    return 'Turkey';
  }
  // Egypt & Nile Valley
  if (latitude >= 22 && latitude <= 32 && longitude >= 25 && longitude <= 36) {
    return 'Egyptian';
  }
  // Pakistan / Indian Subcontinent
  if (latitude >= 20 && latitude <= 37 && longitude >= 60 && longitude <= 90) {
    return 'Karachi';
  }

  // Default international standard
  return 'MuslimWorldLeague';
}

/**
 * Formats coordinates into readable representation, e.g. "40.71° N, 74.01° W"
 * @param {number|Object} lat - Latitude number or { latitude, longitude } object
 * @param {number} [lng] - Longitude number
 * @returns {string}
 */
export function formatCoordinates(lat, lng) {
  let latitude = lat;
  let longitude = lng;

  if (typeof lat === 'object' && lat !== null) {
    latitude = lat.latitude != null ? lat.latitude : lat.lat;
    longitude = lat.longitude != null ? lat.longitude : lat.lng;
  }

  if (latitude == null || longitude == null || latitude === '' || longitude === '') {
    return '';
  }

  const numLat = Number(latitude);
  const numLng = Number(longitude);

  if (isNaN(numLat) || isNaN(numLng)) {
    return '';
  }

  const latDir = numLat >= 0 ? 'N' : 'S';
  const lngDir = numLng >= 0 ? 'E' : 'W';

  const latStr = Math.abs(numLat).toFixed(2);
  const lngStr = Math.abs(numLng).toFixed(2);

  return `${latStr}° ${latDir}, ${lngStr}° ${lngDir}`;
}

/**
 * Searches and filters preset and catalog locations by city name, country, or coordinates.
 * @param {string} query
 * @returns {Array<Object>}
 */
export function searchLocations(query) {
  if (!query || typeof query !== 'string' || query.trim().length === 0) {
    return [...PRESET_LOCATIONS_LIST];
  }

  const trimmed = query.trim();

  // Check if query is formatted coordinates: "40.71, -74.01" or "40.71 -74.01"
  const coordsMatch = trimmed.match(/^([-+]?\d{1,2}(?:\.\d+)?)\s*[, ]\s*([-+]?\d{1,3}(?:\.\d+)?)$/);
  if (coordsMatch) {
    const lat = parseFloat(coordsMatch[1]);
    const lng = parseFloat(coordsMatch[2]);
    if (lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180) {
      const suggestedAuth = suggestAuthority(lat, lng);
      return [
        {
          id: 'custom-coords',
          name: `Custom (${formatCoordinates(lat, lng)})`,
          city: 'Custom Location',
          country: 'Coordinates',
          latitude: lat,
          longitude: lng,
          authority: suggestedAuth
        },
        ...PRESET_LOCATIONS_LIST
      ];
    }
  }

  const q = trimmed.toLowerCase();
  return ALL_LOCATIONS.filter(loc => {
    return (
      loc.name.toLowerCase().includes(q) ||
      loc.city.toLowerCase().includes(q) ||
      loc.country.toLowerCase().includes(q)
    );
  });
}
