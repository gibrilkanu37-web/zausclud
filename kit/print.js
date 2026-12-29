// Three-ink printing look for any canvas picture. Draw your picture with ink amounts instead of colours:
// red channel = amount of ink 1, green = ink 2, blue = ink 3, black = bare paper. ink(1, 0, .4) makes such a colour.
// The press then prints it on paper: real overprinting, dot screens for half amounts, plates that sit a little off, dry spots.
// Changing the inks repaints the whole picture at once. Works without WebGL too, in a plainer way.
import { hex } from './kit.js';
export const ink = (a = 0, b = 0, c = 0, alpha = 1) => `rgba(${Math.round(a * 255)},${Math.round(b * 255)},${Math.round(c * 255)},${alpha})`;
const VS = 'attribute vec2 p;varying vec2 u;void main(){u=p*.5+.5;gl_Position=vec4(p,0.,1.);}';
const FS = `precision highp float;varying vec2 u;uniform sampler2D t;uniform vec2 size,o1,o2,o3;uniform vec3 paper,i1,i2,i3;uniform float dot_,grain,time,wash;
float h(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
float plate(float v,vec2 q,float a,float s,float edge){float c=cos(a),d=sin(a);vec2 r=mat2(c,-d,d,c)*q/dot_;vec2 g=fract(r)-.5;float rad=length(g);
 float e=1.4/dot_;float need=sqrt(v/3.14159);if(v>.5)need=.7071-sqrt((1.-v)/3.14159);float on=v>.5?1.-smoothstep(-e,e,(sqrt((1.-v)/3.14159))-length(abs(g)-.5)):smoothstep(-e,e,need-rad);
 on=mix(on,v,smoothstep(.93,1.,v)+1.-smoothstep(.0,.05,v));on=mix(on,v,edge);float dry=n(q*.9+s)*.6+n(q*.13+s)*.4;return on*(1.-grain*smoothstep(.55,.95,dry));}
void main(){vec2 q=vec2(u.x,1.-u.y)*size;vec2 w=vec2(n(q*.012+time),n(q*.012+9.+time))-.5;
 float a=texture2D(t,u+(o1+w*wash)/size).r,b=texture2D(t,u+(o2-w*wash)/size).g,c=texture2D(t,u+(o3+w.yx*wash)/size).b;
 vec2 px=1.2/size;vec3 ed=smoothstep(.12,.4,abs(texture2D(t,u+vec2(px.x,0.)).rgb-texture2D(t,u-vec2(px.x,0.)).rgb)+abs(texture2D(t,u+vec2(0.,px.y)).rgb-texture2D(t,u-vec2(0.,px.y)).rgb));
 vec3 col=paper*(1.-.05*n(q*.5)-.035*n(q*vec2(.06,.5)));
 col*=mix(vec3(1.),i1,plate(a,q,.26,time*31.,ed.r));col*=mix(vec3(1.),i2,plate(b,q,1.31,time*31.+40.,ed.g));col*=mix(vec3(1.),i3,plate(c,q,.785,time*31.+80.,ed.b));
 gl_FragColor=vec4(col,1.);}`;
export class Press {
  // src: the canvas you draw on (keep it out of the page). out: the canvas people see. inks: { paper, a, b, c } as #rrggbb.
  constructor(src, out, inks, { off = 2.2, dot = 7, grain = .3, wash = 2, still = 7 } = {}) {
    Object.assign(this, { src, out, off, dot, grain, wash, still, kick: 0 }); this.set(inks);
    const g = this.g = out.getContext('webgl', { alpha: false, antialias: false, powerPreference: 'high-performance' });
    if (!g || !this.make()) { this.g = null; this.flat(); return; }
    out.addEventListener('webglcontextlost', e => e.preventDefault()); out.addEventListener('webglcontextrestored', () => this.make());
  }
  make() {
    const g = this.g, sh = (k, s) => { const o = g.createShader(k); g.shaderSource(o, s); g.compileShader(o); if (!g.getShaderParameter(o, g.COMPILE_STATUS)) { console.warn(g.getShaderInfoLog(o)); return null; } return o; };
    const v = sh(g.VERTEX_SHADER, VS), f = sh(g.FRAGMENT_SHADER, FS); if (!v || !f) return false; const p = g.createProgram(); g.attachShader(p, v); g.attachShader(p, f); g.linkProgram(p); if (!g.getProgramParameter(p, g.LINK_STATUS)) return false; g.useProgram(p);
    g.bindBuffer(g.ARRAY_BUFFER, g.createBuffer()); g.bufferData(g.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), g.STATIC_DRAW); const l = g.getAttribLocation(p, 'p'); g.enableVertexAttribArray(l); g.vertexAttribPointer(l, 2, g.FLOAT, false, 0, 0);
    g.bindTexture(g.TEXTURE_2D, g.createTexture()); for (const [k, x] of [[g.TEXTURE_WRAP_S, g.CLAMP_TO_EDGE], [g.TEXTURE_WRAP_T, g.CLAMP_TO_EDGE], [g.TEXTURE_MIN_FILTER, g.LINEAR], [g.TEXTURE_MAG_FILTER, g.LINEAR]]) g.texParameteri(g.TEXTURE_2D, k, x); g.pixelStorei(g.UNPACK_FLIP_Y_WEBGL, true);
    this.u = {}; for (const n of ['size', 'o1', 'o2', 'o3', 'paper', 'i1', 'i2', 'i3', 'dot_', 'grain', 'time', 'wash']) this.u[n] = g.getUniformLocation(p, n); return true;
  }
  set(inks) { this.inks = inks; this.v = Object.fromEntries(Object.entries(inks).map(([k, h]) => [k, hex(h).map(x => x / 255)])); if (this.g === null) this.flat(); }
  // scale = canvas pixels for one drawing unit, so dots keep their size on every screen. t = seconds; the plates shift a few times a second.
  print(t = 0, scale = 1) {
    const { src, out, g, u, v } = this; if (out.width !== src.width || out.height !== src.height) { out.width = src.width; out.height = src.height; }
    if (!g) { this.f.drawImage(src, 0, 0); return; } if (g.isContextLost()) return;
    const beat = Math.floor(t * this.still), r = k => { const s = Math.sin(beat * 12.9898 + k * 78.233) * 43758.5453; return (s - Math.floor(s) - .5); }, m = (this.off + this.kick) * scale;
    g.viewport(0, 0, out.width, out.height); g.texImage2D(g.TEXTURE_2D, 0, g.RGB, g.RGB, g.UNSIGNED_BYTE, src);
    g.uniform2f(u.size, out.width, out.height); g.uniform2f(u.o1, m * (.8 + r(1) * .5), m * (.3 + r(2) * .5)); g.uniform2f(u.o2, -m * (.7 + r(3) * .5), m * (.5 + r(4) * .5)); g.uniform2f(u.o3, r(5) * m * .5, r(6) * m * .5);
    g.uniform3fv(u.paper, v.paper); g.uniform3fv(u.i1, v.a); g.uniform3fv(u.i2, v.b); g.uniform3fv(u.i3, v.c);
    g.uniform1f(u.dot_, Math.max(3, this.dot * scale)); g.uniform1f(u.grain, this.grain); g.uniform1f(u.time, beat % 97); g.uniform1f(u.wash, this.wash * scale); g.drawArrays(g.TRIANGLES, 0, 3);
  }
  flat() { // no WebGL: the browser recolours the picture with a filter
    this.f = this.f || this.out.getContext('2d'); const { paper: p, a, b, c } = this.v, row = i => [a, b, c].map(k => (p[i] * k[i] - p[i]).toFixed(3)).join(' ') + ` 0 ${p[i].toFixed(3)}`;
    let s = document.getElementById('press-flat'); if (!s) { s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'); s.id = 'press-flat'; s.setAttribute('width', 0); s.setAttribute('height', 0); s.style.position = 'absolute'; document.body.append(s); }
    s.innerHTML = `<filter id="press-f" color-interpolation-filters="sRGB"><feColorMatrix values="${row(0)} ${row(1)} ${row(2)} 0 0 0 0 1"/></filter>`; this.out.style.filter = 'url(#press-f)';
  }
}
