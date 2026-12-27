// node film.js still 0.5 6.4 ... | node film.js film [from] [to]
const{chromium}=require('playwright');const{spawn}=require('child_process');const http=require('http'),fs=require('fs'),path=require('path');
const O=process.env.OUT||'/tmp/yesterday';fs.mkdirSync(O,{recursive:true});
(async()=>{const s=http.createServer((q,r)=>{const f=path.join(__dirname,path.basename(q.url.split('?')[0]));if(!fs.existsSync(f)){r.writeHead(404);return r.end()}r.writeHead(200,{'content-type':f.endsWith('.js')?'text/javascript':'text/html'});fs.createReadStream(f).pipe(r)}).listen(0);
const b=await chromium.launch({args:['--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']}),p=await b.newPage();p.on('console',m=>console.log(m.text().slice(0,600)));p.on('pageerror',e=>console.log('ERR',e.message));
await p.goto(`http://localhost:${s.address().port}/page.html`);await p.waitForFunction('window.ready');await p.evaluate('window.ready');const N=await p.evaluate('N');
const grab=i=>p.evaluate(i=>{frame(i);return document.getElementById('o').toDataURL('image/jpeg',.95)},i).then(d=>Buffer.from(d.split(',')[1],'base64'));
const[mode,...a]=process.argv.slice(2);const t0=Date.now();
if(mode=='still'){for(const t of a)fs.writeFileSync(`${O}/s_${(+t).toFixed(2)}.jpg`,await grab(Math.round(t*24)))}
else{const from=+(a[0]||0),to=+(a[1]||N);const f=spawn('ffmpeg',['-y','-f','image2pipe','-framerate','24','-c:v','mjpeg','-i','-','-c:v','libx264','-crf','17','-preset','medium','-pix_fmt','yuv420p',O+'/silent.mp4'],{stdio:['pipe','ignore','ignore']});for(let i=0;i<to;i++){const d=await grab(i);if(i>=from&&!f.stdin.write(d))await new Promise(r=>f.stdin.once('drain',r));if(i%60==0)console.log(i,((Date.now()-t0)/1000).toFixed(0)+'s')}f.stdin.end();await new Promise(r=>f.on('close',r))}
console.log('done',((Date.now()-t0)/1000).toFixed(0)+'s');await b.close();s.close()})()
