// node kit/build.mjs <game folder> : bundles src/main.js and page.html into one index.html, and packs a .zip with index.html on top.
// page.html must contain <!--GAME--> where the script goes. @font-face lines may use url(font:<package path>.woff2); the file is then put inside the page.
import { build } from 'esbuild'; import fs from 'fs'; import path from 'path'; import { execFileSync } from 'child_process';
const dir = path.resolve(process.argv[2]), out = path.join(dir, 'dist'); fs.mkdirSync(out, { recursive: true });
const r = await build({ entryPoints: [path.join(dir, 'src/main.js')], bundle: true, minify: true, format: 'iife', target: 'es2020', write: false, nodePaths: [path.resolve('node_modules')] });
let html = fs.readFileSync(path.join(dir, 'page.html'), 'utf8').replace(/url\(font:([^)]+)\)/g, (_, f) => `url(data:font/woff2;base64,${fs.readFileSync(path.resolve('node_modules', f)).toString('base64')})`);
html = html.replace('<!--GAME-->', () => `<script>${r.outputFiles[0].text.replace(/<\/script/g, '<\\/script')}</script>`);
fs.writeFileSync(path.join(out, 'index.html'), html); const zip = path.join(dir, path.basename(dir) + '.zip'); fs.rmSync(zip, { force: true });
execFileSync('zip', ['-q', '-9', '-r', zip, '.'], { cwd: out }); console.log('index.html', (html.length / 1024 | 0) + ' KB', path.basename(zip), (fs.statSync(zip).size / 1024 | 0) + ' KB');
