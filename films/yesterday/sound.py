# The sound of the film, made from numbers: drums, steel, wind, one bell. python3 sound.py out.wav
import numpy as np,sys,wave
SR=44100;END=26.8;N=int(END*SR);rng=np.random.default_rng(4);L=np.zeros(N);Rr=np.zeros(N)
def put(x,t,g=1,pan=0):
    i=int(t*SR);
    if i<0:x=x[-i:];i=0
    x=x[:N-i];L[i:i+len(x)]+=x*g*(1-max(0,pan));Rr[i:i+len(x)]+=x*g*(1+min(0,pan))
T=lambda d:np.arange(int(d*SR))/SR
def lp(x,f):
    X=np.fft.rfft(x);q=np.fft.rfftfreq(len(x),1/SR);return np.fft.irfft(X/(1+(q/f)**4),len(x))
def hp(x,f):
    X=np.fft.rfft(x);q=np.fft.rfftfreq(len(x),1/SR);return np.fft.irfft(X*(q/f)**4/(1+(q/f)**4),len(x))
def drum(f=62,d=.9,h=1):t=T(d);return np.sin(2*np.pi*(f*t+f*.9*(1-np.exp(-t*26))/26*2))*np.exp(-t*5.2)+h*.5*lp(rng.normal(size=len(t)),900)*np.exp(-t*38)*2
def tick(d=.12):t=T(d);return hp(rng.normal(size=len(t)),2600)*np.exp(-t*48)*.5
def steel(b=1,d=1.5):
    t=T(d);x=np.zeros(len(t))
    for f,a,k in[(1180,.6,5),(1873,.8,6),(2741,.9,7),(3517,.7,9),(4620,.6,11),(6090,.5,14),(7930,.35,19)]:x+=a*np.sin(2*np.pi*f*(1+rng.uniform(-.012,.012))*t+rng.uniform(0,6))*np.exp(-t*k/b)
    return x*.28+hp(rng.normal(size=len(t)),3000)*np.exp(-t*70)*.9
def whoosh(d=.32,f0=500,f1=2600):
    n=int(d*SR);t=np.arange(n)/n;x=rng.normal(size=n);y=np.zeros(n);a=b=0
    for i in range(n):
        f=2*np.sin(np.pi*(f0+(f1-f0)*np.sin(np.pi*t[i]))/SR);b+=f*a;h=x[i]-b-.55*a;a+=f*h;y[i]=a
    return y*np.sin(np.pi*t)**2*.55
def pluck(f,d=1.6,g=.996):
    p=int(SR/f);b=lp(rng.uniform(-1,1,p*4),5000)[:p];o=np.empty(int(d*SR))
    for i in range(len(o)):
        o[i]=b[i%p];b[i%p]=g*.5*(b[i%p]+b[(i+1)%p])
    return o*np.minimum(1,(len(o)-np.arange(len(o)))/2000)
def bell(f=196,d=5):
    t=T(d);return sum(a*np.sin(2*np.pi*f*m*t)*np.exp(-t*k) for m,a,k in[(1,.8,.8),(2.0,.5,1.1),(2.41,.45,1.5),(3.01,.3,2),(4.2,.2,3),(5.43,.15,4)])*np.minimum(1,t*400)
def glass(d=1.6):
    x=np.zeros(int(d*SR))
    for _ in range(70):
        s=rng.uniform(0,.8)**1.6*1.0;t=T(.35);f=rng.uniform(2400,8800);k=np.sin(2*np.pi*f*t)*np.exp(-t*rng.uniform(16,40))*rng.uniform(.05,.3);i=int(s*SR);x[i:i+len(k)]+=k[:len(x)-i]
    return x
# room tone: evening wind
t=np.arange(N)/SR;w=lp(rng.normal(size=N),420)*1.3;w*=.10+.05*np.sin(t*.9)+.04*np.sin(t*2.3+1);L+=w;Rr+=np.roll(w,900)
B=.5
# drums: quiet pulse, then the fight at full speed, then nothing
for k in np.arange(1.6,5.9,B):put(drum(58,.8,.5),k,.42)
for k in(4.36,4.96):put(drum(48,1.3),k,.95);put(steel(.5,.7),k,.18)
for i,k in enumerate(np.arange(6.0,11.2,B/4)):
    a=[1,.25,.45,.3,.8,.25,.55,.4][i%8];put(drum(64 if i%8 in(0,4) else 92,.5,.8),k,a*.62,(-.3 if i%2 else .3)*(a<.6));put(tick(),k,.16 if i%2 else .3)
for k in np.arange(12.0,14.0,1.0):put(drum(50,.7,.2),k,.5);put(drum(50,.7,.2),k+.22,.34)
for i,k in enumerate(np.arange(14.0,16.2,B/4)):put(drum(70 if i%4==0 else 98,.45,.9),k,.3+.03*i);put(tick(),k,.2)
for k in(21.45,):put(drum(44,1.6),k,1.3)
for i,k in enumerate(np.arange(22.0,23.3,B/4)):put(drum(66 if i%4==0 else 94,.45,.9),k,.22+.05*i);put(tick(),k,.2)
# strings of the fight: five notes, A minor without the easy ones
S=[220,261.6,293.7,329.6,392,440,523.3,587.3]
for i,k in enumerate(np.arange(6.0,11.0,B/2)):put(pluck(S[[0,3,4,3,1,3,5,4,0,3,6,5,4,3,1,2][i%16]]),k,.36,.2 if i%2 else -.2)
for i,k in enumerate(np.arange(14.0,16.2,B/2)):put(pluck(S[[0,3,5,6,7,6,5,7,7][i%9]]),k,.38,.2 if i%2 else -.2)
for i,(k,n) in enumerate([(1.9,0),(2.9,3),(3.4,4),(11.6,1),(12.6,0),(13.2,3),(18.7,4),(19.35,3),(20.0,1),(20.6,0)]):put(pluck(S[n]/2,3.2,.998),k,.6);put(pluck(S[n],2.6,.997),k+.02,.24)
# steel
for k,b in[(0,1.5),(6.42,.8),(7.0,.9),(7.62,.9),(8.2,1.2),(10.02,1.7),(23.34,1.7)]:put(steel(b,1.9),k,.8*min(1.2,b),rng.uniform(-.2,.2));put(drum(46,1.1),k,1.0)
for k,d in[(1.55,.4),(6.0,.4),(6.33,.2),(6.86,.22),(7.5,.2),(8.08,.2),(8.66,.3),(9.36,.5),(10.7,.4),(14.24,.35),(14.62,.4),(15.08,.24),(15.3,.5),(16.24,.24),(16.7,.3),(21.1,.42),(22.9,.4),(23.2,.2)]:put(whoosh(d),k,.75,rng.uniform(-.4,.4))
for k in np.arange(14.42,15.55,.15):put(whoosh(.14,900,3200),k,.32,.3) # the blade turning in the air
put(steel(.7,.8),15.6,.35);put(drum(60,.5),15.22,.7);put(steel(.4,.5),15.22,.4)
# the cut: everything stops first
i0,i1=int(16.36*SR),int(16.42*SR);L[i0:i1]*=.0;Rr[i0:i1]*=0
put(steel(2.6,2.6),16.42,.75);put(drum(38,2.2),16.42,1.4);put(glass(),17.35,1.0,-.2);put(drum(42,1.4),17.35,.7)
put(bell(196),18.6,.42);put(bell(146.8),19.85,.42)
put(drum(44,1.2,1.3),16.8,.9);put(drum(40,2),23.6,1.0);put(pluck(110,2,.998),23.6,.7);put(pluck(164.8,2,.998),23.62,.5);put(steel(1.2,1.6),23.6,.35)
# a small room around it
for d,g in((.031,.22),(.047,.18),(.083,.14),(.127,.10),(.191,.07)):
    n=int(d*SR);a,b=L.copy(),Rr.copy();L[n:]+=b[:-n]*g;Rr[n:]+=a[:-n]*g
x=np.stack([L,Rr],1);x=np.tanh(x*.85);x*=.93/abs(x).max();f=int(.25*SR);x[-f:]*=np.linspace(1,0,f)[:,None]
w=wave.open(sys.argv[1],'wb');w.setnchannels(2);w.setsampwidth(2);w.setframerate(SR);w.writeframes((x*32767).astype('<i2').tobytes());w.close()
