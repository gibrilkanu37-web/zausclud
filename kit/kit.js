// General-purpose helpers, usable in any small canvas game: screen, input, sound, particles, saving.
export const clamp = (v, a, b) => v < a ? a : v > b ? b : v, lerp = (a, b, t) => a + (b - a) * t;
export const ease = { out: t => 1 - (1 - t) ** 3, inOut: t => t < .5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2, back: t => 1 + 2.7 * (t - 1) ** 3 + 1.7 * (t - 1) ** 2 };
export const hex = h => [1, 3, 5].map(i => parseInt(h.substr(i, 2), 16)), mix = (a, b, t) => { a = hex(a); b = hex(b); return `rgb(${a.map((v, i) => Math.round(lerp(v, b[i], t))).join()})`; };
export const store = { get(k, d) { try { const v = localStorage.getItem(k); return v === null ? d : JSON.parse(v); } catch { return d; } }, set(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} } };
export class Screen {
  constructor(cv, maxPixels = 1.7e6) { this.cv = cv; this.c = cv.getContext('2d'); this.max = maxPixels; this.fit(); addEventListener('resize', () => this.fit()); }
  fit() { const w = innerWidth || 1, h = innerHeight || 1; this.k = Math.min(devicePixelRatio || 1, Math.sqrt(this.max / (w * h))); this.w = w; this.h = h; this.cv.width = Math.round(w * this.k); this.cv.height = Math.round(h * this.k); if (this.onfit) this.onfit(); }
  layer() { const l = document.createElement('canvas'); l.width = this.cv.width; l.height = this.cv.height; l.c = l.getContext('2d'); return l; }
}
export class Particles {
  constructor(n = 260) { this.a = []; this.n = n; }
  add(p) { if (this.a.length >= this.n) this.a.shift(); p.t = 0; this.a.push(p); }
  step(dt) { for (const p of this.a) { p.t += dt; p.vy += (p.g || 0) * dt; const d = 1 - (p.drag || 0) * dt; p.vx *= d; p.vy *= d; p.x += p.vx * dt; p.y += p.vy * dt; p.r = (p.r || 0) + (p.vr || 0) * dt; } this.a = this.a.filter(p => p.t < p.life); }
}
export class Sound {
  constructor() { this.on = store.get('sound', true); this.ready = false; }
  start() {
    if (this.ready) { if (this.x.state === 'suspended') this.x.resume(); return; }
    const A = window.AudioContext || window.webkitAudioContext; if (!A) return; let x; try { x = this.x = new A(); } catch { return; }
    this.ready = true; this.out = x.createGain(); this.out.gain.value = this.on ? .8 : 0; const cp = x.createDynamicsCompressor(); cp.threshold.value = -16; cp.ratio.value = 4; this.out.connect(cp); cp.connect(x.destination);
    const len = x.sampleRate * 2.4 | 0, ir = x.createBuffer(2, len, x.sampleRate); for (let ch = 0; ch < 2; ch++) { const d = ir.getChannelData(ch); for (let i = 0; i < len; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / len) ** 3; }
    this.rev = x.createConvolver(); this.rev.buffer = ir; const rg = x.createGain(); rg.gain.value = .35; this.rev.connect(rg); rg.connect(this.out);
    const nb = this.nb = x.createBuffer(1, x.sampleRate, x.sampleRate), nd = nb.getChannelData(0); for (let i = 0; i < nd.length; i++) nd[i] = Math.random() * 2 - 1;
    x.resume && x.resume();
  }
  toggle() { this.on = !this.on; store.set('sound', this.on); if (this.ready) this.out.gain.setTargetAtTime(this.on ? .8 : 0, this.x.currentTime, .03); return this.on; }
  tone(f, { at = 0, len = .5, type = 'sine', g = .2, wet = .3, a = .004, to = 0 } = {}) {
    if (!this.ready) return; const x = this.x, t = Math.max(x.currentTime, at || x.currentTime), o = x.createOscillator(), v = x.createGain(); o.type = type; o.frequency.setValueAtTime(f, t); if (to) o.frequency.exponentialRampToValueAtTime(to, t + len);
    v.gain.setValueAtTime(0, t); v.gain.linearRampToValueAtTime(g, t + a); v.gain.exponentialRampToValueAtTime(.0004, t + len); o.connect(v); v.connect(this.out); if (wet) { const w = x.createGain(); w.gain.value = wet; v.connect(w); w.connect(this.rev); } o.start(t); o.stop(t + len + .05);
  }
  noise({ len = .2, f = 900, q = 1, g = .3, to = 0, type = 'bandpass', wet = .15 } = {}) {
    if (!this.ready) return; const x = this.x, t = x.currentTime, s = x.createBufferSource(), b = x.createBiquadFilter(), v = x.createGain(); s.buffer = this.nb; s.loop = true; b.type = type; b.Q.value = q; b.frequency.setValueAtTime(f, t); if (to) b.frequency.exponentialRampToValueAtTime(to, t + len);
    v.gain.setValueAtTime(0, t); v.gain.linearRampToValueAtTime(g, t + .004); v.gain.exponentialRampToValueAtTime(.0005, t + len); s.connect(b); b.connect(v); v.connect(this.out); const w = x.createGain(); w.gain.value = wet; v.connect(w); w.connect(this.rev); s.start(t, Math.random() * .5); s.stop(t + len + .02);
  }
  hum(f, q) { if (!this.ready) return null; const x = this.x, s = x.createBufferSource(), b = x.createBiquadFilter(), v = x.createGain(); s.buffer = this.nb; s.loop = true; b.type = 'bandpass'; b.frequency.value = f; b.Q.value = q; v.gain.value = 0; s.connect(b); b.connect(v); v.connect(this.out); s.start(); return { set: (g, fr) => { v.gain.setTargetAtTime(g, x.currentTime, .04); if (fr) b.frequency.setTargetAtTime(fr, x.currentTime, .08); } }; }
}
export class Pointer {
  constructor(el) {
    this.down = false; this.x = 0; this.y = 0; this.tap = false; this.keys = {}; this.byKey = false;
    el.addEventListener('pointerdown', e => { e.preventDefault(); if (e.button) return; this.id = e.pointerId; this.down = true; this.tap = true; this.byKey = false; this.x = e.clientX; this.y = e.clientY; try { el.setPointerCapture(e.pointerId); } catch {} this.wake && this.wake(); });
    el.addEventListener('pointermove', e => { if (e.pointerId === this.id || e.pointerType === 'mouse') { this.x = e.clientX; this.y = e.clientY; } });
    const up = e => { if (e.pointerId === this.id) this.down = false; }; el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up); el.addEventListener('contextmenu', e => e.preventDefault());
    addEventListener('keydown', e => { if (e.target.tagName === 'BUTTON' && (e.code === 'Space' || e.code === 'Enter')) return; if (/Arrow|Space/.test(e.code)) e.preventDefault(); if (!e.repeat) { if (/Space|ArrowUp|KeyW/.test(e.code)) { this.tap = true; this.byKey = true; } this.wake && this.wake(); this.onkey && this.onkey(e.code); } this.keys[e.code] = true; });
    addEventListener('keyup', e => { this.keys[e.code] = false; }); addEventListener('blur', () => { this.keys = {}; this.down = false; });
  }
  get up() { const k = this.keys; return !!(k.Space || k.ArrowUp || k.KeyW); }
  get side() { const k = this.keys; return (k.ArrowRight || k.KeyD ? 1 : 0) - (k.ArrowLeft || k.KeyA ? 1 : 0); }
}

// Upright stage: draw in fixed units (720 x 1280 by default) on any screen. Extra room is shown as margin, never stretched.
export class Stage {
  constructor(cv, W = 720, H = 1280, maxPixels = 1.7e6) { this.W = W; this.H = H; this.shake = 0; this.s = new Screen(cv, maxPixels); this.c = this.s.c; this.s.onfit = () => this.fit(); this.fit(); }
  fit() { const s = this.s; this.z = Math.min(s.w / this.W, s.h / this.H); this.ox = (s.w - this.W * this.z) / 2; this.oy = (s.h - this.H * this.z) / 2; this.left = -this.ox / this.z; this.top = -this.oy / this.z; this.vw = s.w / this.z; this.vh = s.h / this.z; this.onfit && this.onfit(); }
  begin(margin = '#000') { const c = this.c, k = this.s.k, q = this.shake; c.setTransform(1, 0, 0, 1, 0, 0); c.fillStyle = margin; c.fillRect(0, 0, this.s.cv.width, this.s.cv.height); const dx = q ? (Math.random() - .5) * q : 0, dy = q ? (Math.random() - .5) * q : 0; c.setTransform(this.z * k, 0, 0, this.z * k, (this.ox + dx * this.z) * k, (this.oy + dy * this.z) * k); }
  at(p) { return { x: (p.x - this.ox) / this.z, y: (p.y - this.oy) / this.z }; }
}
// Fixed-step loop. Rules always advance in equal steps, so a robot and a phone play the same game.
export class Loop {
  constructor(step, draw, hz = 120) { this.dt = 1 / hz; this.acc = 0; this.slow = 1; this.freeze = 0; this.step = step; this.draw = draw; this.last = 0; const f = t => { requestAnimationFrame(f); this.tick(Math.min(.1, (t - (this.last || t)) / 1000)); this.last = t; }; requestAnimationFrame(f); }
  tick(d) { if (this.freeze > 0) { this.freeze -= d; } else { this.acc += d * this.slow; while (this.acc >= this.dt) { this.acc -= this.dt; this.step(this.dt); } } this.draw(d); }
}
// Presses are queued, so a tap that begins and ends inside one frame is never lost. Coordinates are in stage units.
export class Finger {
  constructor(el, stage) {
    this.q = []; this.down = false; this.x = this.y = this.sx = this.sy = 0; this.t0 = 0; const put = e => Object.assign(this, stage.at({ x: e.clientX, y: e.clientY }));
    el.style.touchAction = 'none';
    el.addEventListener('pointerdown', e => { e.preventDefault(); if (e.button) return; if (this.down) { this.other = { id: e.pointerId, clientX: e.clientX, clientY: e.clientY }; return; } this.other = null; this.id = e.pointerId; put(e); this.sx = this.x; this.sy = this.y; this.t0 = performance.now(); this.down = true; try { el.setPointerCapture(e.pointerId); } catch {} this.q.push({ k: 'down', x: this.x, y: this.y }); this.wake && this.wake(); });
    el.addEventListener('pointermove', e => { if (!this.down || e.pointerId === this.id) put(e); else if (this.other && e.pointerId === this.other.id) { this.other.clientX = e.clientX; this.other.clientY = e.clientY; } });
    const up = e => { if (this.other && e.pointerId === this.other.id) { this.other = null; return; } if (!this.down || e.pointerId !== this.id) return; put(e); if (this.other) { this.id = this.other.id; put(this.other); this.other = null; return; } this.down = false; this.q.push({ k: 'up', x: this.x, y: this.y, dx: this.x - this.sx, dy: this.y - this.sy, ms: performance.now() - this.t0 }); this.wake && this.wake(); };
    el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up); el.addEventListener('contextmenu', e => e.preventDefault());
  }
  take() { const q = this.q; this.q = []; return q; }
}
// Small step sequencer. Give it bars of semitone steps; intensity 0..1 opens the parts one by one.
export class Music {
  constructor(sound, { bpm = 104, root = 110, parts = [] } = {}) { this.s = sound; this.len = 60 / bpm / 4; this.root = root; this.parts = parts; this.level = 1; this.i = 0; this.on = false; }
  play() { if (this.on || !this.s.ready) return; this.on = true; this.next = this.s.x.currentTime + .05; this.id = setInterval(() => this.fill(), 60); }
  stop() { this.on = false; clearInterval(this.id); }
  fill() { const x = this.s.x; if (x.state !== 'running') return; if (this.next < x.currentTime - .3) this.next = x.currentTime + .05; while (this.next < x.currentTime + .2) { for (const p of this.parts) { if ((p.from || 0) > this.level) continue; const n = p.notes[this.i % p.notes.length]; if (n === null || n === undefined) continue; this.s.tone(this.root * 2 ** ((n + (p.up || 0)) / 12), { at: this.next, len: p.len || .3, type: p.type || 'triangle', g: p.g || .08, wet: p.wet ?? .3, to: p.to ? p.to : 0 }); } this.i++; this.next += this.len; } }
}
// Seeded random numbers, so the same seed gives the same level to a player and to a robot.
export const seeded = s => () => { s |= 0; s = s + 0x6D2B79F5 | 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
