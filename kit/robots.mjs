// node kit/robots.mjs <rules.js> [games] : plays the rules without a picture, with robots that do not think. If one of them wins often, the game is too easy to cheat.
// rules.js exports create(seed) -> state, step(state, input, dt), and result(state) -> null | { win, score }.
// input = { down, press, release, x, y }. It may also export robots = { name: (state, t, memory, rnd) => ({ down, x, y }) } for careful players.
import path from 'path'; import { pathToFileURL } from 'url'; import { seeded } from './kit.js';
const R = await import(pathToFileURL(path.resolve(process.argv[2]))), N = +process.argv[3] || 40, dt = 1 / 120, W = R.W || 720, H = R.H || 1280, MAX = R.MAX_SECONDS || 240;
const blind = {
  nothing: () => ({ down: false, x: W / 2, y: H / 2 }), hold: () => ({ down: true, x: W / 2, y: H / 2 }),
  holdLeft: () => ({ down: true, x: 60, y: H / 2 }), holdRight: () => ({ down: true, x: W - 60, y: H / 2 }),
  mash: (s, t) => ({ down: t * 8 % 1 < .5, x: W / 2, y: H / 2 }), slowTap: (s, t) => ({ down: t % .7 < .06, x: W / 2, y: H / 2 }),
  sweep: (s, t) => ({ down: true, x: W / 2 + Math.sin(t * 2.4) * W * .42, y: H * .75 }),
  scribble: (s, t, m, r) => { if (!(m.n > t)) { m.n = t + .1 + r() * .5; m.v = { down: r() < .6, x: r() * W, y: r() * H }; } return m.v; } };
const rows = []; for (const [name, bot] of [...Object.entries(blind), ...Object.entries(R.robots || {}).map(([k, f]) => ['* ' + k, f])]) {
  const g = []; for (let i = 0; i < N; i++) { const s = R.create(i + 1), m = {}, r = seeded(i * 977 + 5); let t = 0, was = false, e = null; while (t < MAX && !(e = R.result(s))) { const a = bot(s, t, m, r); R.step(s, { ...a, press: a.down && !was, release: !a.down && was }, dt); was = a.down; t += dt; } g.push({ win: !!(e && e.win), score: e ? e.score || 0 : R.score ? R.score(s) : 0, t }); }
  const mid = k => g.map(o => o[k]).sort((a, b) => a - b)[N >> 1]; rows.push({ robot: name, wins: Math.round(100 * g.filter(o => o.win).length / N) + '%', 'middle score': +mid('score').toFixed(1), 'middle seconds': +mid('t').toFixed(1) }); }
console.table(rows); console.log('* = a robot that plays with care. Every robot without the star should score far below it.');
