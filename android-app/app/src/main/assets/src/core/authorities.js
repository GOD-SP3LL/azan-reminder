/**
 * Calculation Authorities Registry and Parameter Resolver
 * Supports 12 global calculation authorities with exact ephemeris parameters.
 */
import { CalculationMethod, CalculationParameters, Madhab, HighLatitudeRule, PolarCircleResolution } from 'adhan';

export const AUTHORITIES = Object.freeze({
  NorthAmerica: 'NorthAmerica',
  MuslimWorldLeague: 'MuslimWorldLeague',
  Egyptian: 'Egyptian',
  UmmAlQura: 'UmmAlQura',
  Karachi: 'Karachi',
  MoonsightingCommittee: 'MoonsightingCommittee',
  Turkey: 'Turkey',
  Dubai: 'Dubai',
  Kuwait: 'Kuwait',
  Qatar: 'Qatar',
  Singapore: 'Singapore',
  Tehran: 'Tehran'
});

export const AUTHORITY_METADATA = Object.freeze({
  [AUTHORITIES.NorthAmerica]: {
    id: AUTHORITIES.NorthAmerica,
    name: 'Islamic Society of North America (ISNA)',
    nameAr: 'الجمعية الإسلامية لأمريكا الشمالية',
    region: 'North America (USA, Canada)',
    fajrAngle: 15,
    ishaAngle: 15,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 1, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['isna', 'northamerica', 'north_america', 'na']
  },
  [AUTHORITIES.MuslimWorldLeague]: {
    id: AUTHORITIES.MuslimWorldLeague,
    name: 'Muslim World League (MWL)',
    nameAr: 'رابطة العالم الإسلامي',
    region: 'Europe, Far East, Global',
    fajrAngle: 18,
    ishaAngle: 17,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 1, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['mwl', 'muslimworldleague', 'muslim_world_league']
  },
  [AUTHORITIES.Egyptian]: {
    id: AUTHORITIES.Egyptian,
    name: 'Egyptian General Authority of Survey',
    nameAr: 'الهيئة المصرية العامة للمساحة',
    region: 'Egypt, Africa, Middle East, Syria, Lebanon',
    fajrAngle: 19.5,
    ishaAngle: 17.5,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 1, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['egyptian', 'egypt', 'egas']
  },
  [AUTHORITIES.UmmAlQura]: {
    id: AUTHORITIES.UmmAlQura,
    name: 'Umm al-Qura University, Makkah',
    nameAr: 'جامعة أم القرى - مكة المكرمة',
    region: 'Saudi Arabia, Arabian Peninsula',
    fajrAngle: 18.5,
    ishaAngle: 0,
    ishaInterval: 90,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['ummalqura', 'umm_al_qura', 'makkah', 'saudi']
  },
  [AUTHORITIES.Karachi]: {
    id: AUTHORITIES.Karachi,
    name: 'University of Islamic Sciences, Karachi',
    nameAr: 'جامعة العلوم الإسلامية بكراتشي',
    region: 'Pakistan, India, Bangladesh, Afghanistan',
    fajrAngle: 18,
    ishaAngle: 18,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Hanafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 1, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['karachi', 'uisk', 'pakistan']
  },
  [AUTHORITIES.MoonsightingCommittee]: {
    id: AUTHORITIES.MoonsightingCommittee,
    name: 'Moonsighting Committee Worldwide',
    nameAr: 'لجنة رؤية الهلال العالمية',
    region: 'Worldwide (seasonal twilight formula)',
    fajrAngle: 18,
    ishaAngle: 18,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 5, asr: 0, maghrib: 3, isha: 0 },
    aliases: ['moonsighting', 'moonsightingcommittee', 'moonsighting_committee', 'khalid_shaukat']
  },
  [AUTHORITIES.Turkey]: {
    id: AUTHORITIES.Turkey,
    name: 'Diyanet İşleri Başkanlığı (Turkey)',
    nameAr: 'رئاسة الشؤون الدينية التركية',
    region: 'Turkey, European Turkish diaspora',
    fajrAngle: 18,
    ishaAngle: 17,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: -7, dhuhr: 5, asr: 4, maghrib: 7, isha: 0 },
    aliases: ['turkey', 'diyanet', 'turkiye']
  },
  [AUTHORITIES.Dubai]: {
    id: AUTHORITIES.Dubai,
    name: 'Dubai / United Arab Emirates (IACAD)',
    nameAr: 'دائرة الشؤون الإسلامية والعمل الخيري بدبي',
    region: 'United Arab Emirates',
    fajrAngle: 18.2,
    ishaAngle: 18.2,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: -3, dhuhr: 3, asr: 3, maghrib: 3, isha: 0 },
    aliases: ['dubai', 'uae', 'emirates', 'iacad']
  },
  [AUTHORITIES.Kuwait]: {
    id: AUTHORITIES.Kuwait,
    name: 'Kuwait Ministry of Awqaf and Islamic Affairs',
    nameAr: 'وزارة الأوقاف والشؤون الإسلامية بالكويت',
    region: 'Kuwait',
    fajrAngle: 18,
    ishaAngle: 17.5,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['kuwait', 'awqaf_kuwait']
  },
  [AUTHORITIES.Qatar]: {
    id: AUTHORITIES.Qatar,
    name: 'Qatar Ministry of Awqaf and Islamic Affairs',
    nameAr: 'وزارة الأوقاف والشؤون الإسلامية بقطر',
    region: 'Qatar',
    fajrAngle: 18,
    ishaAngle: 0,
    ishaInterval: 90,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['qatar', 'awqaf_qatar']
  },
  [AUTHORITIES.Singapore]: {
    id: AUTHORITIES.Singapore,
    name: 'Majlis Ugama Islam Singapura (MUIS)',
    nameAr: 'المجلس الإسلامي لسنغافورة',
    region: 'Singapore, Malaysia, Indonesia',
    fajrAngle: 20,
    ishaAngle: 18,
    ishaInterval: 0,
    maghribAngle: 0,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 1, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['singapore', 'muis']
  },
  [AUTHORITIES.Tehran]: {
    id: AUTHORITIES.Tehran,
    name: 'Institute of Geophysics, University of Tehran',
    nameAr: 'مؤسسة الجيوفيزياء بجامعة طهران',
    region: 'Iran, Shia communities',
    fajrAngle: 17.7,
    ishaAngle: 14,
    ishaInterval: 0,
    maghribAngle: 4.5,
    defaultMadhab: Madhab.Shafi,
    methodAdjustments: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    aliases: ['tehran', 'iran', 'geophysics']
  }
});

/**
 * Normalizes input name or ID to a recognized authority key.
 * @param {string} identifier
 * @returns {string} Canonical authority key (defaults to 'NorthAmerica' if unrecognized)
 */
export function resolveAuthority(identifier) {
  if (!identifier || typeof identifier !== 'string') {
    return AUTHORITIES.NorthAmerica;
  }
  const clean = identifier.trim().toLowerCase().replace(/[-_ ]/g, '');

  for (const [key, meta] of Object.entries(AUTHORITY_METADATA)) {
    if (key.toLowerCase() === clean) return key;
    if (meta.aliases.some(alias => alias.toLowerCase().replace(/[-_ ]/g, '') === clean)) {
      return key;
    }
  }
  return AUTHORITIES.NorthAmerica;
}

/**
 * Creates an adhan CalculationParameters instance configured for the specified authority,
 * madhab, high latitude rule, and polar circle resolution.
 * @param {string} authorityKey
 * @param {string} [madhab='shafi']
 * @param {string} [highLatitudeRule='middleofthenight']
 * @param {string} [polarCircleResolution='AqrabBalad']
 * @returns {CalculationParameters}
 */
export function getCalculationParameters(authorityKey, madhab = 'shafi', highLatitudeRule = 'middleofthenight', polarCircleResolution = 'AqrabBalad') {
  const resolvedKey = resolveAuthority(authorityKey);
  const factory = CalculationMethod[resolvedKey];

  let params;
  if (typeof factory === 'function') {
    params = factory();
  } else {
    params = CalculationMethod.NorthAmerica();
  }

  // Resolve Madhab
  const m = String(madhab).toLowerCase();
  if (m === 'hanafi') {
    params.madhab = Madhab.Hanafi;
  } else {
    params.madhab = Madhab.Shafi;
  }

  // Resolve High Latitude Rule
  const h = String(highLatitudeRule).toLowerCase().replace(/[-_ ]/g, '');
  if (h === 'seventhofthenight' || h === 'oneseventh' || h === 'seventh') {
    params.highLatitudeRule = HighLatitudeRule.SeventhOfTheNight;
  } else if (h === 'twilightangle' || h === 'anglebased' || h === 'twilight') {
    params.highLatitudeRule = HighLatitudeRule.TwilightAngle;
  } else {
    params.highLatitudeRule = HighLatitudeRule.MiddleOfTheNight;
  }

  // Resolve Polar Circle Resolution (default: AqrabBalad closest latitude rule at 65° N/S)
  const p = String(polarCircleResolution || '').toLowerCase().replace(/[-_ ]/g, '');
  if (p === 'aqrabyaum' || polarCircleResolution === PolarCircleResolution.AqrabYaum) {
    params.polarCircleResolution = PolarCircleResolution.AqrabYaum;
  } else if (p === 'unresolved' || polarCircleResolution === PolarCircleResolution.Unresolved) {
    params.polarCircleResolution = PolarCircleResolution.Unresolved;
  } else {
    params.polarCircleResolution = PolarCircleResolution.AqrabBalad;
  }

  return params;
}

export { PolarCircleResolution };
