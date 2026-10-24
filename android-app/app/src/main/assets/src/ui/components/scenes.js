/**
 * SVG Prayer Scenes Component
 * Faithful vector implementations of all 5 prayer scenes from source prototypes:
 * 1. Fajr: Pre-dawn dawn mist over mountains with crescent moon and twinkling stars
 * 2. Dhuhr: Bright midday sky with drifting clouds and heat shimmer above a white mosque
 * 3. Asr: Golden afternoon with rotating sunbeams and elongated mosque shadows
 * 4. Maghrib: Sunset glow over shimmering sea with shoreline mosque silhouette
 * 5. Isha: Starry night with shooting star, crescent moon, and illuminated flicking mosque
 */

/**
 * Shared SVG definitions (vignette, color grade, blur filter, film grain, and mosque vector symbol)
 */
export const SHARED_SVG_DEFS = `
  <radialGradient id="vig" cx="0.5" cy="0.5" r="0.75">
    <stop offset="0.55" stop-color="#000000" stop-opacity="0"/>
    <stop offset="1" stop-color="#000000" stop-opacity="0.7"/>
  </radialGradient>
  <linearGradient id="grade" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#1E6F8C"/>
    <stop offset="1" stop-color="#FF8A3D"/>
  </linearGradient>
  <filter id="blur" x="-30%" y="-100%" width="160%" height="300%">
    <feGaussianBlur stdDeviation="3"/>
  </filter>
  <filter id="grain" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="fractalNoise" baseFrequency="0.95" numOctaves="2" seed="11"/>
    <feColorMatrix type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 0.9 -0.35"/>
  </filter>
  <g id="mosq">
    <rect x="0" y="-18" width="86" height="18"/>
    <path d="M22 -18 A22 22 0 0 1 66 -18 Z"/>
    <rect x="42" y="-48" width="2" height="9"/>
    <rect x="4" y="-58" width="5" height="40"/>
    <path d="M3 -58 L6.5 -70 L10 -58 Z"/>
    <rect x="3" y="-46" width="7" height="2.5"/>
    <rect x="77" y="-52" width="5" height="34"/>
    <path d="M76 -52 L79.5 -63 L83 -52 Z"/>
    <rect x="76" y="-42" width="7" height="2.5"/>
    <path d="M12 -18 A8 8 0 0 1 28 -18 Z"/>
    <path d="M58 -18 A8 8 0 0 1 74 -18 Z"/>
  </g>
`;

/**
 * Common cinematic overlays applied to every scene (grade, grain, vignette, letterbox bars)
 */
const SCENE_OVERLAYS = `
  <rect width="164" height="164" fill="url(#grade)" opacity=".2" style="mix-blend-mode: soft-light"/>
  <rect class="gr" x="-12" y="-12" width="188" height="188" filter="url(#grain)" opacity=".2" style="mix-blend-mode: overlay"/>
  <rect width="164" height="164" fill="url(#vig)"/>
  <rect width="164" height="9" fill="#000000"/>
  <rect y="155" width="164" height="9" fill="#000000"/>
`;

/**
 * Fajr Scene SVG inner content
 */
export const FAJR_SCENE = {
  id: 'fajr',
  ariaLabel: 'Pre-dawn sky with mist over mountains and a minaret',
  defs: `
    <linearGradient id="g1" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#0A1330"/>
      <stop offset=".45" stop-color="#3B3F82"/>
      <stop offset=".72" stop-color="#D98AA0"/>
      <stop offset=".9" stop-color="#F6C48E"/>
      <stop offset="1" stop-color="#FBE3B8"/>
    </linearGradient>
    <radialGradient id="r1" cx=".5" cy=".72" r=".5">
      <stop offset="0" stop-color="#FFE0B0" stop-opacity=".9"/>
      <stop offset="1" stop-color="#FFB080" stop-opacity="0"/>
    </radialGradient>
  `,
  elements: `
    <rect width="164" height="164" fill="url(#g1)"/>
    <circle class="tw" style="animation-delay: -0.0s" cx="22" cy="24" r="0.9" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -0.7s" cx="58" cy="16" r="0.8" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -1.4s" cx="96" cy="28" r="1" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -2.1s" cx="132" cy="18" r="0.8" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -2.8s" cx="146" cy="44" r="0.7" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -3.5s" cx="40" cy="48" r="0.7" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -4.2s" cx="110" cy="50" r="0.6" fill="#FFFFFF"/>
    <path d="M30 30 A10 10 0 1 0 30 50 A8 8 0 1 1 30 30 Z" fill="#F7ECD2" opacity=".7"/>
    <rect class="pulse" width="164" height="164" fill="url(#r1)"/>
    <path d="M0 102 L28 80 L56 98 L92 70 L128 100 L164 84 L164 164 L0 164 Z" fill="#7A74A8" opacity=".9"/>
    <ellipse class="drift" cx="82" cy="108" rx="90" ry="7" fill="#FFFFFF" opacity=".35" filter="url(#blur)"/>
    <path d="M0 118 L38 94 L72 114 L112 92 L164 118 L164 164 L0 164 Z" fill="#46427E"/>
    <ellipse class="drift2" cx="82" cy="128" rx="90" ry="8" fill="#FFFFFF" opacity=".3" filter="url(#blur)"/>
    <path d="M0 142 Q40 126 82 138 T164 132 L164 164 L0 164 Z" fill="#1B1A45"/>
    <use href="#mosq" fill="#0D0C28" transform="translate(70 142) scale(.62)"/>
    <path class="fly" d="M0 50 q3 -3 6 0 q3 -3 6 0" stroke="#2A2650" stroke-width=".9" fill="none"/>
    <path class="fly" style="animation-delay: -7s" d="M0 62 q2.5 -2.5 5 0 q2.5 -2.5 5 0" stroke="#2A2650" stroke-width=".8" fill="none"/>
  `
};

/**
 * Dhuhr Scene SVG inner content
 */
export const DHUHR_SCENE = {
  id: 'dhuhr',
  ariaLabel: 'Bright midday sky with drifting clouds above a white mosque',
  defs: `
    <linearGradient id="g2" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#1F66C0"/>
      <stop offset=".55" stop-color="#4F9BDD"/>
      <stop offset="1" stop-color="#A5D3F2"/>
    </linearGradient>
    <radialGradient id="r2" cx=".7" cy=".18" r=".55">
      <stop offset="0" stop-color="#FFFFFF" stop-opacity=".95"/>
      <stop offset=".3" stop-color="#FFF3C8" stop-opacity=".5"/>
      <stop offset="1" stop-color="#FFF3C8" stop-opacity="0"/>
    </radialGradient>
  `,
  elements: `
    <rect width="164" height="164" fill="url(#g2)"/>
    <rect class="pulse" width="164" height="164" fill="url(#r2)"/>
    <circle cx="115" cy="30" r="9" fill="#FFFDF0"/>
    <circle cx="96" cy="48" r="4" fill="#FFFFFF" opacity=".12"/>
    <circle cx="80" cy="64" r="7" fill="#FFFFFF" opacity=".08"/>
    <g class="drift" fill="#FFFFFF" opacity=".92">
      <ellipse cx="36" cy="40" rx="20" ry="6"/>
      <ellipse cx="50" cy="35" rx="14" ry="7"/>
      <ellipse cx="26" cy="36" rx="10" ry="5"/>
    </g>
    <g class="drift2" fill="#FFFFFF" opacity=".75">
      <ellipse cx="124" cy="68" rx="18" ry="5"/>
      <ellipse cx="136" cy="64" rx="10" ry="5"/>
    </g>
    <rect y="124" width="164" height="40" fill="#EBD9AE"/>
    <path class="shim" d="M0 122 Q20 119 40 122 T80 122 T120 122 T164 122" stroke="#FFFFFF" stroke-opacity=".5" fill="none"/>
    <ellipse cx="80" cy="128" rx="42" ry="3" fill="#B49A62" opacity=".5"/>
    <use href="#mosq" fill="#F6F1E4" transform="translate(38 126) scale(.92)"/>
    <circle cx="77.5" cy="81.5" r="1.6" fill="#E8B84F"/>
  `
};

/**
 * Asr Scene SVG inner content
 */
export const ASR_SCENE = {
  id: 'asr',
  ariaLabel: 'Golden afternoon light with long mosque shadows',
  defs: `
    <linearGradient id="g3" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#2D5F9E"/>
      <stop offset=".55" stop-color="#E6B070"/>
      <stop offset="1" stop-color="#F7D79A"/>
    </linearGradient>
    <radialGradient id="r3" cx=".78" cy=".34" r=".55">
      <stop offset="0" stop-color="#FFE9B8" stop-opacity=".95"/>
      <stop offset="1" stop-color="#FFC878" stop-opacity="0"/>
    </radialGradient>
  `,
  elements: `
    <rect width="164" height="164" fill="url(#g3)"/>
    <rect class="pulse" width="164" height="164" fill="url(#r3)"/>
    <g class="spin" fill="#FFE9B8" opacity=".16">
      <polygon points="128,56 118,-40 138,-40"/>
      <polygon points="128,56 220,46 220,66"/>
      <polygon points="128,56 118,150 138,150"/>
      <polygon points="128,56 36,46 36,66"/>
    </g>
    <circle cx="128" cy="56" r="8" fill="#FFF1CC"/>
    <g class="drift" fill="#FFD9A0" opacity=".8">
      <ellipse cx="40" cy="48" rx="24" ry="5"/>
      <ellipse cx="54" cy="44" rx="14" ry="5"/>
    </g>
    <g class="drift2" fill="#FFE6B8" opacity=".6">
      <ellipse cx="96" cy="84" rx="22" ry="4"/>
    </g>
    <rect y="128" width="164" height="36" fill="#B77A45"/>
    <polygon points="116,128 30,128 -12,146 74,146" fill="#5B3A26" opacity=".5"/>
    <use href="#mosq" fill="#52301F" transform="translate(30 128) scale(1)"/>
    <g fill="#FFE9B8">
      <circle class="float" cx="30" cy="110" r=".9"/>
      <circle class="float" style="animation-delay: -2s" cx="60" cy="96" r=".8"/>
      <circle class="float" style="animation-delay: -4s" cx="100" cy="116" r="1"/>
      <circle class="float" style="animation-delay: -1s" cx="140" cy="100" r=".7"/>
      <circle class="float" style="animation-delay: -3s" cx="12" cy="90" r=".8"/>
    </g>
  `
};

/**
 * Maghrib Scene SVG inner content
 */
export const MAGHRIB_SCENE = {
  id: 'maghrib',
  ariaLabel: 'Sunset over a glowing sea with a mosque on the shore',
  defs: `
    <linearGradient id="g4" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#1D1B4B"/>
      <stop offset=".4" stop-color="#7A2F6E"/>
      <stop offset=".65" stop-color="#E2553F"/>
      <stop offset=".85" stop-color="#FF9A4A"/>
      <stop offset="1" stop-color="#FFD27A"/>
    </linearGradient>
    <radialGradient id="r4" cx=".5" cy=".72" r=".55">
      <stop offset="0" stop-color="#FFD08A" stop-opacity=".95"/>
      <stop offset="1" stop-color="#FF8A4A" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="w4" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#A5413A"/>
      <stop offset="1" stop-color="#1A1030"/>
    </linearGradient>
  `,
  elements: `
    <rect width="164" height="164" fill="url(#g4)"/>
    <rect class="pulse" width="164" height="164" fill="url(#r4)"/>
    <ellipse class="drift" cx="40" cy="70" rx="40" ry="3" fill="#FF9A6A" opacity=".5" filter="url(#blur)"/>
    <ellipse class="drift2" cx="120" cy="86" rx="36" ry="2.5" fill="#FFC27A" opacity=".5" filter="url(#blur)"/>
    <ellipse class="drift" cx="76" cy="54" rx="50" ry="3" fill="#B05A9A" opacity=".4" filter="url(#blur)"/>
    <path d="M132 22 A9 9 0 1 0 132 40 A7 7 0 1 1 132 22 Z" fill="#F7ECD2" opacity=".55"/>
    <path d="M62 118 A20 20 0 0 1 102 118 Z" fill="#FFE9B5"/>
    <rect y="118" width="164" height="46" fill="url(#w4)"/>
    <g fill="#FFD08A">
      <rect class="shim" x="68" y="121" width="28" height="1.6"/>
      <rect class="shim" style="animation-delay: -.8s" x="71" y="126" width="22" height="1.4"/>
      <rect class="shim" style="animation-delay: -1.6s" x="74" y="132" width="16" height="1.2"/>
      <rect class="shim" style="animation-delay: -2.4s" x="77" y="139" width="10" height="1"/>
    </g>
    <ellipse cx="82" cy="118" rx="80" ry="1.3" fill="#FFE2B0" opacity=".8" filter="url(#blur)"/>
    <use href="#mosq" fill="#14091F" transform="translate(8 120) scale(.55)"/>
    <path class="fly" d="M0 70 q3 -3 6 0 q3 -3 6 0" stroke="#2A1030" stroke-width=".9" fill="none"/>
    <path class="fly" style="animation-delay: -6s" d="M0 82 q2.5 -2.5 5 0 q2.5 -2.5 5 0" stroke="#2A1030" stroke-width=".8" fill="none"/>
  `
};

/**
 * Isha Scene SVG inner content
 */
export const ISHA_SCENE = {
  id: 'isha',
  ariaLabel: 'Starry night with a crescent moon and a lit mosque',
  defs: `
    <linearGradient id="g5" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#030712"/>
      <stop offset=".6" stop-color="#0E1C45"/>
      <stop offset="1" stop-color="#2A3A78"/>
    </linearGradient>
  `,
  elements: `
    <rect width="164" height="164" fill="url(#g5)"/>
    <ellipse cx="90" cy="50" rx="80" ry="10" fill="#8FA8FF" opacity=".14" filter="url(#blur)" transform="rotate(-25 90 50)"/>
    <circle class="pulse" cx="112" cy="42" r="28" fill="#CFE6FF" opacity=".14" filter="url(#blur)"/>
    <path d="M118 28 A14 14 0 1 0 118 56 A11 11 0 1 1 118 28 Z" fill="#F7ECD2"/>
    <circle class="tw" style="animation-delay: -0.0s" cx="20" cy="20" r="0.9" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -0.7s" cx="50" cy="36" r="0.8" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -1.4s" cx="80" cy="16" r="1" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -2.1s" cx="30" cy="64" r="0.7" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -2.8s" cx="66" cy="56" r="0.7" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -3.5s" cx="144" cy="30" r="0.8" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -4.2s" cx="150" cy="70" r="0.7" fill="#FFFFFF"/>
    <circle class="tw" style="animation-delay: -4.9s" cx="98" cy="70" r="0.6" fill="#FFFFFF"/>
    <line class="shoot" x1="40" y1="20" x2="54" y2="27" stroke="#FFFFFF" stroke-width=".9" stroke-linecap="round"/>
    <rect y="128" width="164" height="36" fill="#060A18"/>
    <use href="#mosq" fill="#05070F" transform="translate(30 128) scale(.95)"/>
    <g fill="#FFC878">
      <rect class="flick" x="46" y="117" width="3" height="6" rx="1.5"/>
      <rect class="flick" style="animation-delay: -1s" x="58" y="117" width="3" height="6" rx="1.5"/>
      <rect class="flick" style="animation-delay: -2s" x="70" y="117" width="3" height="6" rx="1.5"/>
      <rect class="flick" style="animation-delay: -2.5s" x="82" y="117" width="3" height="6" rx="1.5"/>
      <rect class="flick" style="animation-delay: -1.5s" x="94" y="117" width="3" height="6" rx="1.5"/>
    </g>
    <circle class="flick" cx="18" cy="140" r="12" fill="#FFB35C" opacity=".35" filter="url(#blur)"/>
    <circle class="flick" cx="18" cy="140" r="4.5" fill="#FFB35C"/>
    <rect x="17.4" y="144" width="1.2" height="16" fill="#05070F"/>
  `
};

export const SCENES = Object.freeze({
  fajr: FAJR_SCENE,
  sunrise: FAJR_SCENE, // Sunrise maps to Fajr dawn scene
  dhuhr: DHUHR_SCENE,
  asr: ASR_SCENE,
  maghrib: MAGHRIB_SCENE,
  isha: ISHA_SCENE,
  none: DHUHR_SCENE
});

/**
 * Renders an animated SVG scene for the given prayer.
 *
 * @param {'fajr'|'sunrise'|'dhuhr'|'asr'|'maghrib'|'isha'|'none'} prayerId
 * @param {Object} [options]
 * @param {number} [options.width=150] - Viewport render width
 * @param {number} [options.height=162] - Viewport render height
 * @param {boolean} [options.enabled=true] - Whether scene illustrations are enabled
 * @param {boolean} [options.includeSharedDefs=true] - Whether to embed shared defs
 * @param {string} [options.className=''] - Additional CSS classes
 * @returns {string} Fully valid, self-contained SVG markup
 */
export function renderScene(prayerId = 'dhuhr', options = {}) {
  const {
    width = 150,
    height = 162,
    enabled = true,
    includeSharedDefs = true,
    className = ''
  } = options;

  const key = String(prayerId).toLowerCase();
  const scene = SCENES[key] || DHUHR_SCENE;

  if (!enabled) {
    // Elegant fallback when scene images are toggled off by user
    return `
      <svg width="${width}" height="${height}" viewBox="0 0 164 164" preserveAspectRatio="xMidYMid slice" role="img" aria-label="Scene disabled placeholder" class="${className}" style="border-radius: 12px; corner-shape: squircle; display: block; flex-shrink: 0; background: var(--bg-card-elevated, #2C2C2E)">
        <rect width="164" height="164" fill="currentColor" opacity="0.05"/>
      </svg>
    `.trim();
  }

  const sharedDefsMarkup = includeSharedDefs ? SHARED_SVG_DEFS : '';

  return `
    <svg width="${width}" height="${height}" viewBox="0 0 164 164" preserveAspectRatio="xMidYMid slice" role="img" aria-label="${scene.ariaLabel}" class="${className}" style="border-radius: 12px; corner-shape: squircle; display: block; flex-shrink: 0">
      <defs>
        ${sharedDefsMarkup}
        ${scene.defs}
      </defs>
      ${scene.elements}
      ${SCENE_OVERLAYS}
    </svg>
  `.trim();
}
