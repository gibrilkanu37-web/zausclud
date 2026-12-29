# Small game kit

One file of general-purpose helpers for a canvas game: a screen that lowers its own sharpness when a phone is slow, pointer and keyboard input, particles, sound made in code, and saving that survives blocked storage. No game in it.

`import { Screen, Pointer, Sound, Particles, store, ease } from './kit.js'`, then bundle with esbuild into one HTML file.

For an upright phone game (added 29 December 2026, before any contest theme was known): `Stage` draws in fixed units on any screen, `Loop` steps the rules evenly, `Finger` never loses a quick tap, `Music` plays patterns, `seeded` repeats a level.

Three tools, each explained in its first lines. They need Node, and `npm i esbuild playwright`.

- `node kit/build.mjs <game folder>` makes one `index.html`, fonts inside, and a `.zip`.
- `node kit/robots.mjs <rules.js> [games]` lets robots that do not think play the rules, to find the cheat before a player does.
- `node kit/look.mjs <index.html> <picture folder>` opens the page at four sizes, taps, holds and drags, and reports errors, scrolling and speed.

`print.js` gives any picture the look of a three-ink print: overprinting, dot screens, plates that sit a little off, paper. Draw with ink amounts (`ink(1, 0, .4)`), then `new Press(drawing, shown, { paper, a, b, c }).print(seconds, scale)`. Works without WebGL too, in a plainer way. Added 29 December 2026, 13:42 UTC, before any contest theme was known.
