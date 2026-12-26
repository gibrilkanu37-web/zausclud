const {chromium}=require('playwright'),fs=require('fs');
const GAME='file://'+__dirname+'/index.html', FPS=30;
const init=()=>{
  let s=1; window.seed=n=>{s=n>>>0}; Math.random=()=>{s=(s+0x6D2B79F5)|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
  window.requestAnimationFrame=()=>0; window.VT=0;
  class V extends OfflineAudioContext{constructor(){super(2,48000*75,48000);window.OC=this} get currentTime(){return window.VT} get state(){return 'running'} resume(){return Promise.resolve()}}
  window.AudioContext=V;
};
const bot=()=>{ // plays only with the game's own cut(); reads what a player sees
  window.nextAt=0; window.act=()=>{
    if(mode!=='play'||P.dash||P.rest>0||clock<nextAt)return;
    const risk=(x,y,a,b)=>{let r=0;for(const e of ghosts){if(e.down>0)continue;for(let k=e.i;k<e.r.cuts.length;k++){const n=e.r.cuts[k],d=n.t-e.lt;if(d<b&&d>a-.12&&segD(x,y,n)<24)r++}if(e.dash&&segD(x,y,e.dash)<24)r+=a<.1?1:0}return r};
    const beat=.42, c=[];
    const add=(x,y)=>{let dx=clamp(x,L,R)-P.x,dy=clamp(y,TOP,BOT)-P.y,d=Math.hypot(dx,dy);if(d<16)return;const m=Math.min(d,REACH)/d,s={x0:P.x,y0:P.y,x1:P.x+dx*m,y1:P.y+dy*m};
      let h=0,near=999;for(const l of lamps)if(!l.cut){if(segD(l.x,l.y,s)<21)h++;else near=Math.min(near,dist(s.x1,s.y1,l.x,l.y))}
      let gh=0;for(const e of ghosts)if(e.down<=0&&e.show>=1&&segD(e.x,e.y,s)<23)gh++;
      if(near===999)near=0;
      const left=lamps.filter(l=>!l.cut).length, fin=h>=left;
      c.push({x:s.x1,y:s.y1,v:h*60+gh*35-near*.12-(fin?0:risk(s.x1,s.y1,.1,beat+.2)*400)})};
    for(const l of lamps)if(!l.cut){add(l.x,l.y);const d=dist(l.x,l.y,P.x,P.y)||1;for(const e of[30,60])add(l.x+(l.x-P.x)/d*e,l.y+(l.y-P.y)/d*e)}
    for(let i=0;i<24;i++)for(const r of[90,150,210])add(P.x+Math.cos(i/24*6.283)*r,P.y+Math.sin(i/24*6.283)*r);
    c.sort((a,b)=>b.v-a.v); const here=risk(P.x,P.y,0,.5);
    if(c[0]&&(c[0].v>-60||here)){cut(c[0].x,c[0].y);nextAt=clock+beat}
  };
};
(async()=>{
  const b=await chromium.launch(), pg=await b.newPage({viewport:{width:1280,height:720},deviceScaleFactor:1.5});
  const errs=[];pg.on('pageerror',e=>errs.push(e.message));
  await pg.addInitScript(init); await pg.goto(GAME); await pg.evaluate(bot);
  // 1. find a real run: three hearts, no help, nine days won without a wound
  const found=await pg.evaluate(()=>{const real=draw;draw=()=>{};window.realDraw=real;mute=true;const out=[];
    for(let k=1;k<=400&&out.length<6;k++){seed(k);clock=0;nextAt=0;stop=0;slow=1;acc=0;begin();let n=0,hurtAt=0;
      while(n<30*70&&mode!=='over'&&day<11){act();tick(1/30);n++;if(hearts<3&&!hurtAt){hurtAt=day}if(hurtAt)break}
      if(!hurtAt&&day>=11)out.push([k,n/30,score])}
    draw=real;return out});
  console.log('runs without a wound (seed, seconds, score):',JSON.stringify(found),errs);
  if(process.argv[2]!=='film'||!found.length){await b.close();return}
  const seedN=+process.argv[3]||found[0][0];
  await pg.reload(); await pg.evaluate(bot);
  await pg.evaluate(()=>{document.getElementById('tools').style.display='none';
    const st=document.createElement('style');st.textContent='#cap{position:fixed;left:56px;top:0;bottom:0;width:300px;display:flex;align-items:center;font:700 34px/1.2 Georgia,serif;color:#1c1a22;text-wrap:balance;z-index:5;text-shadow:0 0 8px #f1e6d2,0 0 3px #f1e6d2}#end{position:fixed;inset:0;background:#f1e6d2;color:#1c1a22;display:none;flex-direction:column;align-items:center;justify-content:center;z-index:9;font-family:Georgia,serif;text-align:center}#end b{font-size:104px;line-height:1}#end p{font-size:30px;margin:26px 0 0}#end small{font-size:20px;margin-top:40px;line-height:1.6}';document.head.append(st);
    const c=document.createElement('div');c.id='cap';document.body.append(c);
    const e=document.createElement('div');e.id='end';e.innerHTML='<b>Yesterblade</b><p>Every enemy is you. So is the band.</p><small>Plays in any browser. Made in Freetown with AI tools. This run was played by a script.<br>Title and closing music added for this film.</small>';document.body.append(e)});
  const CAP={1:'Every cut plays a note.',2:'Tomorrow, your cuts return.',3:'They bring their notes with them.',4:'Past days play different instruments.',5:'Past days play different instruments.',6:'Five old fights, played together.',7:'',8:'You wrote the music you must survive.',9:'',10:'Nine of you are waiting.'};
  let n=0; const shot=async()=>{await pg.screenshot({path:`g/${String(n).padStart(5,'0')}.jpg`,type:'jpeg',quality:93});n++};
  for(let i=0;i<FPS*1.6;i++){await pg.evaluate(()=>{audio();VT+=1/30;tick(1/30);mode='play';music();mode='title'});await shot()}
  await pg.evaluate(k=>{seed(k);clock=0;nextAt=0;stop=0;slow=1;acc=0;begin()},seedN);
  let st;for(let i=0;i<FPS*62;i++){st=await pg.evaluate(CAP=>{act();VT+=1/30;tick(1/30);document.getElementById('cap').textContent=CAP[day]||'';return{day,mode,hearts,score}},CAP);if(st.day>=11||st.mode==='over')break;await shot()}
  console.log('end of run',JSON.stringify(st),'frames',n);
  await pg.evaluate(()=>{document.getElementById('end').style.display='flex';mode='play';window.eN=0});
  for(let i=0;i<FPS*4;i++){await pg.evaluate(()=>{VT+=1/30;music();const r=past.slice(-9);if(eN%9===0&&eN<81&&r[eN/9]&&r[eN/9].cuts.length)voice(r[eN/9].day,r[eN/9].cuts[0].note,200,.2);eN++});await shot()}
  const wav=await pg.evaluate(async T=>{const o=Object.getPrototypeOf(OC.constructor.prototype);const buf=await o.startRendering.call(OC);const N=Math.min(buf.length,Math.ceil(T*48000)),l=buf.getChannelData(0),r=buf.getChannelData(1),a=new Int16Array(N*2);let pk=0;for(let i=0;i<N;i++){const f=Math.min(1,(N-i)/72000);pk=Math.max(pk,Math.abs(l[i]),Math.abs(r[i]));a[2*i]=Math.max(-1,Math.min(1,l[i]*f))*32767;a[2*i+1]=Math.max(-1,Math.min(1,r[i]*f))*32767}let s='';const u=new Uint8Array(a.buffer);for(let i=0;i<u.length;i+=32768)s+=String.fromCharCode.apply(null,u.subarray(i,i+32768));return{pk,d:btoa(s)}},n/FPS);
  fs.writeFileSync('a.raw',Buffer.from(wav.d,'base64'));console.log('peak',wav.pk,'seconds',n/FPS,'errors',errs);
  await b.close();
})();
