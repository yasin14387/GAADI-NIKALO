/* ============================================================================
 * Nikalo Gaadi — Procedural Web Audio Synthesizer & Music Loop (audio.js)
 * 100% offline, zero external audio assets. Starts only after first user tap.
 * ============================================================================ */

(function () {
  let ctx = null;
  let unlocked = false;
  let paused = false;
  let musicTimer = null;
  let musicStep = 0;

  const PENTATONIC = [261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25];
  const MELODY_SEQ = [0, 2, 4, 2, 5, 4, 3, 2, 1, 3, 4, 5, 4, 2, 1, 0];

  function getSettings() {
    return (window.NG_STORAGE && window.NG_STORAGE.state.settings) || {
      sound: true,
      music: false,
      vibration: true
    };
  }

  function ensureContext() {
    if (!unlocked) return null;
    if (!ctx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return null;
      try {
        ctx = new AudioCtx();
      } catch (_err) {
        return null;
      }
    }
    if (ctx && ctx.state === 'suspended' && !paused) {
      ctx.resume().catch(() => {});
    }
    return ctx;
  }

  function unlock() {
    if (!unlocked) {
      unlocked = true;
      ensureContext();
      syncMusicState();
    } else if (ctx && ctx.state === 'suspended' && !paused) {
      ctx.resume().catch(() => {});
    }
  }

  function tone(freq, type, startOffset, duration, peakGain, endFreq) {
    const c = ensureContext();
    if (!c || paused) return;
    const now = c.currentTime + (startOffset || 0);
    const osc = c.createOscillator();
    const gain = c.createGain();
    osc.type = type || 'sine';
    osc.frequency.setValueAtTime(freq, now);
    if (endFreq && endFreq !== freq) {
      osc.frequency.exponentialRampToValueAtTime(Math.max(20, endFreq), now + duration);
    }
    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.linearRampToValueAtTime(peakGain || 0.14, now + Math.min(0.02, duration * 0.25));
    gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);

    osc.connect(gain);
    gain.connect(c.destination);
    osc.start(now);
    osc.stop(now + duration + 0.02);
  }

  function playTap() {
    if (!getSettings().sound) return;
    tone(520, 'triangle', 0, 0.065, 0.12, 740);
  }

  function playCarStart() {
    if (!getSettings().sound) return;
    tone(140, 'sawtooth', 0, 0.14, 0.06, 260);
    tone(280, 'triangle', 0.02, 0.16, 0.08, 460);
  }

  function playCarExit() {
    if (!getSettings().sound) return;
    tone(360, 'sine', 0, 0.18, 0.11, 660);
    tone(540, 'triangle', 0.06, 0.16, 0.08, 880);
  }

  function playBumpHonk() {
    if (!getSettings().sound) return;
    // Low thud
    tone(125, 'sine', 0, 0.12, 0.22, 48);
    // Realistic dual-tone car horn
    tone(392, 'sawtooth', 0.03, 0.13, 0.075, 385);
    tone(494, 'sawtooth', 0.03, 0.13, 0.065, 486);
    tone(392, 'sawtooth', 0.18, 0.16, 0.07, 382);
    tone(494, 'sawtooth', 0.18, 0.16, 0.06, 484);
  }

  function playGateOpen() {
    if (!getSettings().sound) return;
    tone(523.25, 'triangle', 0, 0.14, 0.14, 523.25);
    tone(659.25, 'triangle', 0.09, 0.14, 0.14, 659.25);
    tone(783.99, 'triangle', 0.18, 0.22, 0.15, 1046.5);
  }

  function playTowLift() {
    if (!getSettings().sound) return;
    tone(260, 'sine', 0, 0.28, 0.12, 820);
    tone(390, 'triangle', 0.08, 0.26, 0.09, 1040);
  }

  function playHint() {
    if (!getSettings().sound) return;
    tone(880, 'sine', 0, 0.12, 0.11, 1174);
    tone(1174, 'sine', 0.09, 0.18, 0.1, 1568);
  }

  function playCoin() {
    if (!getSettings().sound) return;
    tone(988, 'sine', 0, 0.08, 0.12, 1318);
    tone(1318, 'sine', 0.07, 0.15, 0.11, 1760);
  }

  function playWin() {
    if (!getSettings().sound) return;
    const notes = [523.25, 659.25, 783.99, 1046.5];
    for (let i = 0; i < notes.length; i++) {
      tone(notes[i], 'triangle', i * 0.09, 0.28, 0.14, notes[i] * 1.01);
    }
    tone(1046.5, 'sine', 0.36, 0.42, 0.13, 1318.5);
  }

  function playLose() {
    if (!getSettings().sound) return;
    const notes = [392, 349.23, 311.13, 261.63];
    for (let i = 0; i < notes.length; i++) {
      tone(notes[i], 'triangle', i * 0.12, 0.24, 0.13, notes[i] * 0.96);
    }
  }

  function startMusicLoop() {
    if (musicTimer !== null) return;
    musicTimer = window.setInterval(() => {
      if (paused || !unlocked || !getSettings().music) return;
      const c = ensureContext();
      if (!c) return;
      const idx = MELODY_SEQ[musicStep % MELODY_SEQ.length];
      const freq = PENTATONIC[idx];
      tone(freq, 'sine', 0, 0.26, 0.028, freq);
      if (musicStep % 4 === 0) {
        tone(freq * 0.5, 'triangle', 0, 0.36, 0.022, freq * 0.5);
      }
      musicStep++;
    }, 340);
  }

  function stopMusicLoop() {
    if (musicTimer !== null) {
      window.clearInterval(musicTimer);
      musicTimer = null;
    }
  }

  function syncMusicState() {
    if (unlocked && !paused && getSettings().music) {
      startMusicLoop();
    } else {
      stopMusicLoop();
    }
  }

  function setPaused(isPaused) {
    paused = Boolean(isPaused);
    if (paused) {
      stopMusicLoop();
      if (ctx && ctx.state === 'running') {
        ctx.suspend().catch(() => {});
      }
    } else {
      if (ctx && ctx.state === 'suspended' && unlocked) {
        ctx.resume().catch(() => {});
      }
      syncMusicState();
    }
  }

  window.addEventListener('pointerdown', unlock, { passive: true });
  window.addEventListener('keydown', unlock, { passive: true });

  window.NG_AUDIO = {
    unlock,
    playTap,
    playCarStart,
    playCarExit,
    playBumpHonk,
    playGateOpen,
    playTowLift,
    playHint,
    playCoin,
    playWin,
    playLose,
    syncMusicState,
    setPaused
  };
})();
