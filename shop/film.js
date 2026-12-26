
{
const W=720,H=1280,C={ind:'#1f2d8a',deep:'#141b4d',mid:'#3447b8',pale:'#8fa0f0',red:'#ff5630',yel:'#ffd23f',wh:'#ffffff'};
const SAMPLE={fam:'The Lantern Family',rows:[['3','exams passed'],['1','new baby, very loud'],['41','Sunday pots of rice'],['2','jobs found'],['7','arguments, all settled']],rem:'Grandma Isatu',goal:'Everybody at one table by December',sig:'Mama, Papa, Sia, Abu and the baby'};
const cl=(x,a=0,b=1)=>Math.max(a,Math.min(b,x)),out=x=>1-Math.pow(1-cl(x),3),back=x=>{x=cl(x);const s=1.7;return 1+(s+1)*Math.pow(x-1,3)+s*Math.pow(x-1,2)};
const BIG='"Archivo Black",Impact,sans-serif',TX='Archivo,Arial,sans-serif';
// scenes with start and length
function plan(d){const s=[{k:'cover',n:4}];d.rows.filter(r=>r[0]!==''&&r[1]).forEach((r,i)=>s.push({k:'count',n:3.6,r,i}));
 if(d.rem)s.push({k:'rem',n:4.4});s.push({k:'zero',n:4.4});if(d.goal)s.push({k:'goal',n:4.2});s.push({k:'end',n:5.2});let t=0;s.forEach(x=>{x.t=t;t+=x.n});s.total=t;return s}
function fit(c,str,font,max,size,min=28){for(;size>min;size-=2){c.font=`${size}px ${font}`;if(c.measureText(str).width<=max)break}return size}
function wrap(c,str,max){const o=[];let l='';for(const w of str.split(/\s+/)){const n=l?l+' '+w:w;if(c.measureText(n).width>max&&l){o.push(l);l=w}else l=n}if(l)o.push(l);return o}
function para(c,str,x,y,max,size,lh,font,p=1){c.font=`${size}px ${font}`;const L=wrap(c,str,max);L.forEach((l,i)=>{const q=out(p*1.6-i*.22);if(q<=0)return;c.save();c.beginPath();c.rect(x-10,y+i*size*lh-size,max+40,size*1.3);c.clip();c.fillText(l,x,y+i*size*lh+(1-q)*size*1.2);c.restore()});return L.length*size*lh}
const rnd=s=>{const x=Math.sin(s*127.1)*43758.5453;return x-Math.floor(x)};
function gara(c,t,a=1){ // tie-dye rosettes
 c.fillStyle=C.ind;c.fillRect(0,0,W,H);c.save();c.globalAlpha=a;
 for(let i=0;i<11;i++){const x=(i%3)*300+(Math.floor(i/3)%2)*150-20,y=Math.floor(i/3)*340+60,g=out(t/1.6-i*.05);
  for(let r=0;r<5;r++){const R=(26+r*27)*g;c.strokeStyle=r%2?C.mid:C.pale;c.globalAlpha=a*(r%2?.9:.55);c.lineWidth=r%2?13:5;c.beginPath();
   for(let k=0;k<=72;k++){const an=k/72*Math.PI*2+t*.05*(i%2?1:-1),w=R*(1+.09*Math.sin(an*9+i)+.05*(rnd(i*50+k%72)-.5));c[k?'lineTo':'moveTo'](x+Math.cos(an)*w,y+Math.sin(an)*w)}c.stroke()}}
 c.restore()}
function mark(c){c.save();c.translate(W/2,H/2);c.rotate(-.5);c.globalAlpha=.2;c.textAlign='center';c.font='120px '+BIG;c.fillStyle='#888';c.fillText('SAMPLE',0,-260);c.fillText('SAMPLE',0,120);c.fillText('SAMPLE',0,500);c.restore()}
const SC={
cover(c,d,t){gara(c,t);const p=back(t/.7);c.save();c.translate(W/2,600);c.scale(p,p);c.rotate(-.025);c.fillStyle=C.wh;c.fillRect(-290,-300,580,600);c.fillStyle=C.deep;c.textAlign='left';
 c.font='600 30px '+TX;c.fillText('Annual report',-246,-232);c.fillRect(-246,-206,492,5);
 c.font='1px x';const s=Math.min(84,fit(c,d.fam.split(' ').sort((a,b)=>b.length-a.length)[0]||'x',BIG,492,84));para(c,d.fam,-246,-110,492,s,1.04,BIG,(t-.5)*1.1);
 c.fillStyle=C.red;const y=out((t-1.1)/.5);c.save();c.beginPath();c.rect(-246,120,492,130);c.clip();c.font='138px '+BIG;c.fillText('2026',-252,238+(1-y)*140);c.restore();c.restore();
 c.globalAlpha=out((t-1.7)/.5);c.fillStyle=C.wh;c.font='600 30px '+TX;c.textAlign='center';c.fillText('Source: everybody at home',W/2,1010);c.globalAlpha=1},
count(c,d,t,s){const P=[[C.yel,C.deep,C.red],[C.red,C.deep,C.yel],[C.wh,C.deep,C.red],[C.deep,C.wh,C.yel],[C.pale,C.deep,C.wh]][s.i%5];c.fillStyle=P[0];c.fillRect(0,0,W,H);
 const raw=String(s.r[0]),n=parseFloat(raw.replace(/,/g,'')),num=isFinite(n)&&/^[\d,.]+$/.test(raw),q=out(t/1.3),v=num?(Number.isInteger(n)?Math.round(n*q).toLocaleString('en'):(n*q).toFixed(1)):raw;
 // one mark per thing counted
 const N=num?Math.min(120,Math.max(0,Math.round(n))):0;if(N){const cols=N<=5?N:N<=12?4:N<=48?7:12,g=(W-120)/cols,R=Math.min(g*.4,92),rowsN=Math.ceil(N/cols),y0=Math.max(130+R,330-(rowsN-1)*g/2);
  for(let i=0;i<N;i++){const b=back((t-.1-i/N*1.1)/.35);if(b<=0)continue;const x=60+g*(i%cols+.5),y=y0+Math.floor(i/cols)*Math.min(g,430/Math.max(1,rowsN-.4));c.save();c.translate(x,y);c.scale(b,b);c.rotate((rnd(i+s.i*9)-.5)*.5);c.fillStyle=P[2];c.beginPath();for(let k=0;k<40;k++){const a=k/40*6.283,w=R*(.86+.14*Math.cos(a*8));c.lineTo(Math.cos(a)*w,Math.sin(a)*w)}c.fill();c.fillStyle=P[0];c.beginPath();c.arc(0,0,R*.34,0,7);c.fill();c.restore()}}
 c.fillStyle=P[1];c.textAlign='left';const z=fit(c,num?(Number.isInteger(n)?n.toLocaleString('en'):raw):raw,BIG,W-110,360,90);c.font=z+'px '+BIG;c.fillText(v,50,930);
 para(c,s.r[1],58,1020,W-116,58,1.12,'600 58px '.slice(0,0)+TX,(t-.7)*1.4)},
rem(c,d,t){c.fillStyle=C.deep;c.fillRect(0,0,W,H);const f=1+.05*Math.sin(t*7)+.03*Math.sin(t*13),a=out(t/1.4);const g=c.createRadialGradient(W/2,470,10,W/2,470,430*f);g.addColorStop(0,'rgba(255,210,63,'+.5*a+')');g.addColorStop(1,'rgba(255,210,63,0)');c.fillStyle=g;c.fillRect(0,0,W,H);
 c.fillStyle=C.wh;c.fillRect(W/2-34,560,68,180);c.fillStyle=C.yel;c.save();c.translate(W/2,552);c.scale(a*(2-f),a*f);c.beginPath();c.moveTo(0,-130);c.bezierCurveTo(58,-50,42,0,0,0);c.bezierCurveTo(-42,0,-58,-50,0,-130);c.fill();c.fillStyle=C.red;c.beginPath();c.moveTo(0,-64);c.bezierCurveTo(26,-26,20,-4,0,-4);c.bezierCurveTo(-20,-4,-26,-26,0,-64);c.fill();c.restore();
 c.textAlign='center';c.fillStyle=C.wh;c.globalAlpha=out((t-.8)/.8);c.font='600 40px '+TX;c.fillText('We remember',W/2,860);const z=fit(c,d.rem,BIG,W-120,76,24);c.font=z+'px '+BIG;c.fillText(d.rem,W/2,950);c.globalAlpha=1},
zero(c,d,t){c.fillStyle=C.wh;c.fillRect(0,0,W,H);c.fillStyle=C.deep;c.textAlign='left';para(c,'Days we stood alone',58,250,W-110,78,1.06,BIG,t*1.2);
 const v=Math.round(365*(1-out((t-.6)/1.5)));c.textAlign='center';c.fillStyle=v?C.pale:C.red;const z=v>99?300:v>9?380:v?460:640;c.font=z+'px '+BIG;c.fillText(v,W/2,820+z*.18);
 const p=out((t-2.3)/.7);if(p>0){c.strokeStyle=C.deep;c.lineWidth=12;c.lineCap='round';c.beginPath();for(let i=0;i<=90*p;i++){const a=-1.9+i/90*6.7,r=1+i*.0012;c.lineTo(W/2+Math.cos(a)*285*r,725+Math.sin(a)*325*r)}c.stroke()}},
goal(c,d,t){c.fillStyle=C.yel;c.fillRect(0,0,W,H);c.fillStyle=C.deep;c.textAlign='left';c.globalAlpha=out(t/.4);c.font='600 42px '+TX;c.fillText('Target for 2027',58,240);c.globalAlpha=1;const h=para(c,d.goal,58,370,W-110,88,1.06,BIG,(t-.3));
 const n=out((t-1)/1.6);c.strokeStyle=C.red;c.lineWidth=20;c.lineJoin='round';c.lineCap='round';c.beginPath();const pts=[[60,1140],[190,1080],[300,1115],[430,980],[540,1010],[655,840]];const m=n*5;pts.forEach((p,i)=>{if(i<=m)c.lineTo(...p);else if(i-1<m){const a=pts[i-1],f=m-i+1;c.lineTo(a[0]+(p[0]-a[0])*f,a[1]+(p[1]-a[1])*f)}});c.stroke()},
end(c,d,t){gara(c,t+2,.8);const p=out(t/.6);c.fillStyle=C.wh;c.fillRect(60,330+(1-p)*900,600,620);c.save();c.beginPath();c.rect(60,330+(1-p)*900,600,620);c.clip();c.fillStyle=C.deep;c.textAlign='left';c.font='600 32px '+TX;c.fillText('Read and signed by',104,410+(1-p)*900);para(c,d.sig||d.fam,104,490+(1-p)*900,512,50,1.12,BIG,(t-.5));c.restore();
 const s=(t-1.7)/.22;if(s>0){const k=1+1.4*(1-out(s));c.save();c.translate(430,800);c.rotate(-.2);c.scale(k,k);c.globalAlpha=cl(s);c.strokeStyle=c.fillStyle=C.red;c.lineWidth=10;c.strokeRect(-190,-72,380,144);c.textAlign='center';c.font='54px '+BIG;c.fillText('APPROVED',0,8);c.font='600 28px '+TX;c.fillText('31 December 2026',0,48);c.restore()}
 c.globalAlpha=out((t-2.4)/.6);c.fillStyle=C.wh;c.textAlign='center';c.font='56px '+BIG;c.fillText('Happy New Year',W/2,1085);c.globalAlpha=1}
};
function draw(c,d,t,clean){const s=plan(d);t=cl(t,0,s.total-.001);const i=s.findIndex(x=>t<x.t+x.n),x=s[i],u=t-x.t;c.save();c.clearRect(0,0,W,H);SC[x.k](c,d,u,x);c.restore();
 const l=x.n-u;if(l<.28&&s[i+1]){const p=out(1-l/.28);c.save();c.beginPath();c.rect(0,H*(1-p),W,H);c.clip();c.save();SC[s[i+1].k](c,d,0,s[i+1]);c.restore();c.restore()}
 if(!clean)mark(c)}
// one tune, written for this film: plucked notes, a tick for each count, a thud for the stamp
function score(ac,dest,d,at){const s=plan(d),T=s.total,m=ac.createGain();m.gain.setValueAtTime(.8,at);m.gain.setValueAtTime(.8,at+T-1.4);m.gain.linearRampToValueAtTime(0,at+T);m.connect(dest);
 const pl=(t,f,g,len=.9,ty='triangle')=>{const o=ac.createOscillator(),v=ac.createGain();o.type=ty;o.frequency.value=f;v.gain.setValueAtTime(0,at+t);v.gain.linearRampToValueAtTime(g,at+t+.006);v.gain.exponentialRampToValueAtTime(.0008,at+t+len);o.connect(v);v.connect(m);o.start(at+t);o.stop(at+t+len+.02);return o};
 const hz=n=>220*Math.pow(2,n/12),B=.3,ch=[[3,7,10,15],[8,12,15,20],[5,8,12,17],[10,14,17,22]],pat=[0,2,1,3,2,1,3,2],q=s.find(x=>x.k==='rem');
 for(let i=0;i*B<T-1;i++){const t=i*B,soft=q&&t>=q.t&&t<q.t+q.n,c=ch[Math.floor(i/8)%4];if(soft&&i%2)continue;const f=hz(c[pat[i%8]]);pl(t,f,soft?.09:.17,1);pl(t,f*3.01,soft?.012:.03,.25,'sine');if(i%8===0)pl(t,hz(c[0]-24),.28,1.9,'sine');if(!soft&&i%4===2)pl(t,hz(c[0]-12),.12,.4)}
 s.forEach(x=>{if(x.k==='count'){const n=Math.min(14,parseInt(x.r[0])||1);for(let i=0;i<n;i++)pl(x.t+.15+i/n*1.1,1500+i*40,.05,.06,'square')}
  if(x.k==='end'){const o=pl(x.t+1.78,150,.9,.4,'sine');o.frequency.exponentialRampToValueAtTime(45,at+x.t+2.1)}});return T}
window.FILM={draw,plan,score,SAMPLE};
}
