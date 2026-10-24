/**
 * Audio Preview Service
 * Web Audio API synthesizer for Adhan audio preview (Makkah, Madinah, Al-Aqsa, Egypt).
 * Uses harmonic oscillator synthesis with soft acoustic envelopes for zero-asset offline playback.
 * Includes Node-safe headless fallback for automated test environments.
 */

export const ADHAN_SOUNDS = Object.freeze([
  {
    id: 'makkah',
    name: 'Makkah (Grand Mosque)',
    description: 'Resonant and inspiring melodic motif in Maqam Hijaz / Rast tradition',
    maqam: 'Hijaz'
  },
  {
    id: 'madinah',
    name: "Madinah (Prophet's Mosque)",
    description: 'Gentle, contemplative motif in Maqam Bayati tradition',
    maqam: 'Bayati'
  },
  {
    id: 'alaqsa',
    name: 'Al-Aqsa (Jerusalem)',
    description: 'Solemn and reverberant melodic motif in Maqam Sikah / Hijaz',
    maqam: 'Sikah'
  },
  {
    id: 'egypt',
    name: 'Egypt (Cairo tradition)',
    description: 'Classical, warm ornamentation in historic Al-Azhar tradition',
    maqam: 'Rast'
  }
]);

// Sound Motif Melodies (Note frequencies in Hz, start offset in sec, duration in sec)
const MOTIFS = {
  // Makkah: D4 -> F4 -> G4 -> A4 -> Bb4 -> A4 -> G4 (Maqam Hijaz)
  makkah: [
    { freq: 293.66, start: 0.0, dur: 0.6 },
    { freq: 349.23, start: 0.5, dur: 0.5 },
    { freq: 392.00, start: 0.9, dur: 0.6 },
    { freq: 440.00, start: 1.4, dur: 0.7 },
    { freq: 466.16, start: 2.0, dur: 0.8 },
    { freq: 440.00, start: 2.7, dur: 0.6 },
    { freq: 392.00, start: 3.2, dur: 1.2 }
  ],
  // Madinah: D4 -> Eb4 -> F4 -> G4 -> F4 -> Eb4 -> D4 (Maqam Bayati)
  madinah: [
    { freq: 293.66, start: 0.0, dur: 0.7 },
    { freq: 311.13, start: 0.6, dur: 0.6 },
    { freq: 349.23, start: 1.1, dur: 0.6 },
    { freq: 392.00, start: 1.6, dur: 0.8 },
    { freq: 349.23, start: 2.3, dur: 0.6 },
    { freq: 311.13, start: 2.8, dur: 0.7 },
    { freq: 293.66, start: 3.4, dur: 1.2 }
  ],
  // Al-Aqsa: C4 -> E4 -> G4 -> Ab4 -> G4 -> E4 -> C4 (Maqam Sikah/Hijaz)
  alaqsa: [
    { freq: 261.63, start: 0.0, dur: 0.7 },
    { freq: 329.63, start: 0.6, dur: 0.6 },
    { freq: 392.00, start: 1.1, dur: 0.7 },
    { freq: 415.30, start: 1.7, dur: 0.8 },
    { freq: 392.00, start: 2.4, dur: 0.6 },
    { freq: 329.63, start: 2.9, dur: 0.7 },
    { freq: 261.63, start: 3.5, dur: 1.2 }
  ],
  // Egypt: C4 -> D4 -> E4 -> F4 -> G4 -> F4 -> D4 -> C4 (Maqam Rast)
  egypt: [
    { freq: 261.63, start: 0.0, dur: 0.5 },
    { freq: 293.66, start: 0.4, dur: 0.5 },
    { freq: 329.63, start: 0.8, dur: 0.6 },
    { freq: 349.23, start: 1.3, dur: 0.6 },
    { freq: 392.00, start: 1.8, dur: 0.8 },
    { freq: 349.23, start: 2.5, dur: 0.5 },
    { freq: 293.66, start: 2.9, dur: 0.6 },
    { freq: 261.63, start: 3.4, dur: 1.2 }
  ]
};

// Internal playback state
let audioContextInstance = null;
let activeOscillators = [];
let activeGainNodes = [];
let currentPlaybackTimer = null;
let currentOnEndCallback = null;
let activePlayingSoundId = null;

/**
 * Returns available adhan preview sound options.
 * @returns {Array<{ id: string, name: string, description: string, maqam: string }>}
 */
export function getAvailableSounds() {
  return [...ADHAN_SOUNDS];
}

/**
 * Resolves or initializes the Web Audio API context.
 * Returns null in environments without Web Audio support (e.g. Node.js).
 * @returns {AudioContext|null}
 */
function getAudioContext() {
  if (typeof window === 'undefined') {
    return null;
  }
  const AudioContextClass = window.AudioContext || window.webkitAudioContext;
  if (!AudioContextClass) {
    return null;
  }
  if (!audioContextInstance || audioContextInstance.state === 'closed') {
    try {
      audioContextInstance = new AudioContextClass();
    } catch (e) {
      return null;
    }
  }
  return audioContextInstance;
}

/**
 * Returns whether an adhan preview is currently playing.
 * @returns {boolean}
 */
export function isPlaying() {
  return activePlayingSoundId !== null;
}

/**
 * Returns the ID of the currently playing sound, or null if idle.
 * @returns {string|null}
 */
export function getCurrentPlayingSoundId() {
  return activePlayingSoundId;
}

/**
 * Stops any currently playing adhan preview immediately.
 */
export function stopAdhanPreview() {
  // Clear completion timer
  if (currentPlaybackTimer) {
    clearTimeout(currentPlaybackTimer);
    currentPlaybackTimer = null;
  }

  // Gracefully stop active audio nodes
  const ctx = getAudioContext();
  const now = ctx ? ctx.currentTime : 0;

  for (const gain of activeGainNodes) {
    try {
      gain.gain.cancelScheduledValues(now);
      gain.gain.setValueAtTime(gain.gain.value, now);
      gain.gain.linearRampToValueAtTime(0, now + 0.05);
    } catch (e) {
      // Ignore audio ramp errors
    }
  }

  for (const osc of activeOscillators) {
    try {
      osc.stop(now + 0.06);
      osc.disconnect();
    } catch (e) {
      // Ignore osc errors
    }
  }

  activeOscillators = [];
  activeGainNodes = [];

  const hadSound = activePlayingSoundId !== null;
  activePlayingSoundId = null;

  if (hadSound && typeof currentOnEndCallback === 'function') {
    const cb = currentOnEndCallback;
    currentOnEndCallback = null;
    try {
      cb();
    } catch (e) {
      // Ignore callback errors
    }
  } else {
    currentOnEndCallback = null;
  }
}

/**
 * Plays a musical preview of the specified adhan sound.
 * @param {'makkah'|'madinah'|'alaqsa'|'egypt'} soundId
 * @param {Function} [onEnd] - Optional callback triggered when playback completes
 * @returns {boolean} True if playback started or was simulated successfully
 */
export function playAdhanPreview(soundId = 'makkah', onEnd = null) {
  // If already playing, stop previous preview first
  if (isPlaying()) {
    stopAdhanPreview();
  }

  const validIds = ['makkah', 'madinah', 'alaqsa', 'egypt'];
  const effectiveId = validIds.includes(soundId) ? soundId : 'makkah';
  const notes = MOTIFS[effectiveId] || MOTIFS.makkah;

  activePlayingSoundId = effectiveId;
  currentOnEndCallback = onEnd;

  const totalDuration = notes.reduce((max, n) => Math.max(max, n.start + n.dur), 0) + 0.5;

  const ctx = getAudioContext();
  if (!ctx) {
    // Headless / Node.js test environment: simulate playback using timer
    currentPlaybackTimer = setTimeout(() => {
      activePlayingSoundId = null;
      currentPlaybackTimer = null;
      if (typeof onEnd === 'function') {
        try {
          onEnd();
        } catch (e) {}
      }
      currentOnEndCallback = null;
    }, Math.min(totalDuration * 1000, 300)); // Cap simulated duration for test speed
    return true;
  }

  try {
    // Resume audio context if suspended by browser autoplay policy
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }

    const startTime = ctx.currentTime + 0.05;

    // Master volume bus
    const masterGain = ctx.createGain();
    masterGain.gain.setValueAtTime(0.4, startTime);
    masterGain.connect(ctx.destination);
    activeGainNodes.push(masterGain);

    // Synthesize notes with soft attack and warm overtone
    for (const note of notes) {
      const noteStart = startTime + note.start;
      const noteEnd = noteStart + note.dur;

      // Primary oscillator (fundamental pitch)
      const osc1 = ctx.createOscillator();
      osc1.type = 'sine';
      osc1.frequency.setValueAtTime(note.freq, noteStart);

      // Secondary harmonic overtone oscillator (warm acoustic coloring)
      const osc2 = ctx.createOscillator();
      osc2.type = 'sine';
      osc2.frequency.setValueAtTime(note.freq * 2, noteStart);

      // Note envelope gain
      const noteGain = ctx.createGain();
      noteGain.gain.setValueAtTime(0.001, noteStart);
      // Soft attack (0.12s)
      noteGain.gain.exponentialRampToValueAtTime(0.35, noteStart + 0.12);
      // Gentle decay/sustain
      noteGain.gain.setValueAtTime(0.3, noteEnd - 0.2);
      // Natural release
      noteGain.gain.exponentialRampToValueAtTime(0.001, noteEnd);

      // Overtone gain (lower amplitude)
      const overtoneGain = ctx.createGain();
      overtoneGain.gain.setValueAtTime(0.08, noteStart);

      osc1.connect(noteGain);
      osc2.connect(overtoneGain);
      overtoneGain.connect(noteGain);
      noteGain.connect(masterGain);

      osc1.start(noteStart);
      osc2.start(noteStart);
      osc1.stop(noteEnd + 0.05);
      osc2.stop(noteEnd + 0.05);

      activeOscillators.push(osc1, osc2);
      activeGainNodes.push(noteGain, overtoneGain);
    }

    // Schedule playback completion timer
    currentPlaybackTimer = setTimeout(() => {
      activePlayingSoundId = null;
      currentPlaybackTimer = null;
      activeOscillators = [];
      activeGainNodes = [];
      if (typeof currentOnEndCallback === 'function') {
        const cb = currentOnEndCallback;
        currentOnEndCallback = null;
        try {
          cb();
        } catch (e) {}
      }
    }, totalDuration * 1000);

    return true;
  } catch (err) {
    // If Web Audio throws, reset gracefully
    stopAdhanPreview();
    return false;
  }
}
