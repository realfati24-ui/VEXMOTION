import numpy as np, os, re, tempfile
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
"""Draws one picture per catalogue category (cat_<category>.webp) from an original scene; needs numpy and Pillow."""
from PIL import Image, ImageFilter, ImageDraw
S=192
rng=np.random.default_rng(7)
Y,X=np.mgrid[0:S,0:S].astype(np.float32)/(S-1)

def lerp(a,b,t): return a+(b-a)*t
def scene(night=False, seed=0):
    r=np.random.default_rng(seed)
    if night:
        top=np.array([.02,.04,.14]);hor=np.array([.10,.25,.45]);sun=np.array([.85,.92,1.0]);m=[(.05,.10,.20),(.03,.06,.14),(.01,.03,.08)]
    else:
        top=np.array([.18,.08,.35]);hor=np.array([1.0,.55,.25]);sun=np.array([1.0,.92,.6]);m=[(.45,.20,.35),(.25,.10,.25),(.10,.04,.14)]
    img=np.zeros((S,S,3),np.float32)
    t=np.clip(Y/0.62,0,1)[...,None]
    img[:]=lerp(top,hor,t**1.4)
    sx,sy=0.66,0.50
    d=np.hypot((X-sx)*1.0,(Y-sy)*1.0)
    glow=np.exp(-(d/0.22)**2)[...,None]
    img+=glow*(sun*0.55)
    disc=(d<0.085)[...,None]
    img=np.where(disc,sun,img)
    for i,col in enumerate(m):
        ph=r.uniform(0,6); base=0.60+i*0.07
        ridge=base-0.10*np.sin(X*7+ph+i)*0.5-0.05*np.sin(X*17+ph*2)-0.02*np.sin(X*41+ph)
        ridge=ridge-i*0.0
        img=np.where(((Y>ridge)&(Y<0.78))[...,None],np.array(col)*(0.9+0.2*Y[...,None]),img)
    # lake
    lake=(Y>=0.78)[...,None]
    yy=np.clip(((0.78-(Y-0.78)*0.9)*(S-1)).astype(int),0,S-1)
    xx=np.clip((X*(S-1)+np.sin(Y*90)*2).astype(int),0,S-1)
    refl=img[yy,xx]*0.7
    img=np.where(lake,refl,img)
    # stars
    for _ in range(40 if night else 14):
        x,y=r.integers(0,S),r.integers(0,int(S*0.35)); img[y,x]=np.maximum(img[y,x],0.9)
    return np.clip(img,0,1)

def blur(img,rad):
    im=Image.fromarray((np.clip(img,0,1)*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(rad))
    return np.asarray(im).astype(np.float32)/255
def lum(img): return (img*np.array([.299,.587,.114])).sum(-1,keepdims=True)
def sat(img,k): l=lum(img); return np.clip(l+(img-l)*k,0,1)
def contrast(img,k): return np.clip((img-.5)*k+.5,0,1)
def vig(img,k=.55): d=np.hypot(X-.5,Y-.5)[...,None]; return img*(1-k*np.clip(d*1.5,0,1)**2)
def grain(img,a=.07): return np.clip(img+rng.normal(0,a,img.shape[:2])[...,None],0,1)
def shift_ch(img,dx,dy=0):
    o=img.copy(); o[...,0]=np.roll(img[...,0],dx,1); o[...,2]=np.roll(img[...,2],-dx,1)
    if dy: o[...,1]=np.roll(img[...,1],dy,0)
    return o
def hue(img,deg):
    a=np.deg2rad(deg); c,s=np.cos(a),np.sin(a)
    T=np.array([[.299,.587,.114],[.596,-.274,-.322],[.211,-.523,.312]])
    Ti=np.linalg.inv(T); R=np.array([[1,0,0],[0,c,-s],[0,s,c]])
    return np.clip(img@(Ti@R@T).T,0,1)
def tint(img,col,k): return np.clip(img*(1-k)+np.array(col)*k,0,1)
def warp(img,fx,fy):
    xx=np.clip(((X+fx)*(S-1)).round().astype(int),0,S-1); yy=np.clip(((Y+fy)*(S-1)).round().astype(int),0,S-1); return img[yy,xx]
def zoomblur(img,k=.14,n=10):
    acc=np.zeros_like(img)
    for i in range(n):
        s=1+k*i/n; acc+=warp(img,(X-.5)*(1/s-1),(Y-.5)*(1/s-1))
    return acc/n
def spinblur(img,k=.22,n=10):
    acc=np.zeros_like(img)
    for i in range(n):
        a=k*(i/n-.5); c,s=np.cos(a),np.sin(a); dx,dy=X-.5,Y-.5
        acc+=warp(img,(c*dx-s*dy)+.5-X,(s*dx+c*dy)+.5-Y)
    return acc/n
def poster(img,n=4): return np.clip(np.floor(img*n)/(n-1),0,1)
def edges(img):
    l=lum(img)[...,0]; gx=np.abs(np.roll(l,-1,1)-l); gy=np.abs(np.roll(l,-1,0)-l); return (np.clip((gx+gy)*3.0-0.15,0,1))[...,None]
def pix(img,b=8): return np.kron(img[::b,::b],np.ones((b,b,1),np.float32))[:S,:S]
def bars(img,h=.14): o=img.copy(); o[:int(S*h)]=0; o[-int(S*h):]=0; return o

def wave(style):
    img=np.zeros((S,S,3),np.float32); img[:]=lerp(np.array([.05,.05,.07]),np.array([.14,.05,.08]),Y[...,None])
    n=34; w=S/n
    for i in range(n):
        p=i/(n-1)
        if style=='voice': amp=.12+.34*abs(np.sin(p*9+1))*np.exp(-((p-.5)/.45)**2)
        elif style=='space': amp=.10+.30*abs(np.sin(p*5))*(1-p*.5)
        elif style=='tone': amp=.10+.22*(np.sin(p*3.14)+.2*np.sin(p*20))**2
        else: amp=.18+.0*p
        x0=int(i*w+1); x1=int((i+1)*w-1); h=int(amp*S)
        cy=S//2
        col=np.array([1,.19,.28])*(.55+.45*(1-abs(p-.5)*2))
        img[cy-h:cy+h,x0:x1]=col
        if style=='space':
            for k in range(1,4): img[max(cy-h-k*9,0):cy-h-k*9+2,x0:x1]=col*.35/k; img[cy+h+k*9:cy+h+k*9+2,x0:x1]=col*.35/k
        if style=='clean': img[cy-2:cy+2,x0:x1]=col
    if style=='clean': img=np.where(rng.random((S,S,1))<.0,img,img)
    if style=='tone':
        for yv in (.3,.5,.7): img[int(yv*S):int(yv*S)+1]=.25
    return np.clip(img,0,1)

def card3d(base,yaw=.5,pitch=.15,border=True):
    asp=1.0; dist=2.2
    ray=np.stack([(X-.5)*asp,Y-.5,np.full_like(X,dist)],-1)
    cy,sy=np.cos(yaw),np.sin(yaw); cp,sp=np.cos(pitch),np.sin(pitch)
    def orient(v):
        x,y,z=v; y,z=y*cp+z*sp,-y*sp+z*cp; x,z=x*cy-z*sy,x*sy+z*cy; return np.array([x,y,z])
    ex=orient((1,0,0)); ey=orient((0,1,0)); n=np.cross(ex,ey); c=np.array([0,0,dist])
    f=ray@n; t=(n@c)/np.where(abs(f)<1e-6,1e-6,f)
    hit=ray*t[...,None]-c; u=hit@ex/asp*1.4+.5; v=hit@ey*1.4+.5
    ok=(t>0)&(u>=0)&(u<=1)&(v>=0)&(v<=1)
    xx=np.clip((u*(S-1)).astype(int),0,S-1); yy=np.clip((v*(S-1)).astype(int),0,S-1)
    out=np.zeros((S,S,3),np.float32); out[:]=np.array([.07,.07,.09])*(1-Y[...,None]*.3)
    pic=base[yy,xx]
    w=.07
    if border:
        e=np.minimum(np.minimum(u,1-u),np.minimum(v,1-v)); fr=(e<w)&ok
        shade=1.0+.4*np.where(np.minimum(u,v)<np.minimum(1-u,1-v),1,-1)*(e<w*.5)
        gold=np.array([.83,.65,.22]); pic=np.where(fr[...,None],np.clip(gold*(0.75+0.5*(1-e[...,None]/w))*shade[...,None],0,1),pic)
    return np.where(ok[...,None],pic,out)

def transition(kind):
    a=scene(False,1); b=scene(True,2); b=hue(b,0)
    if kind=='wipe':
        m=(X+.18*Y>.55); soft=np.clip((X+.18*Y-.55)*14+.5,0,1)[...,None]; o=a*(1-soft)+b*soft
        o=np.where((abs(X+.18*Y-.55)<.012)[...,None],1,o); return o
    if kind=='slide':
        o=np.roll(a,-int(S*.38),1)*0+0; o=a.copy(); sh=int(S*.45); o[:, :S-sh]=a[:, sh:]; o[:, S-sh:]=b[:, :sh]
        o[:, S-sh-1:S-sh+1]=.05; return o
    if kind=='spin':
        mix=spinblur(a,.5,14); m=(np.hypot(X-.5,Y-.5)<.38)[...,None]; return np.where(m,spinblur(b,.5,14),mix)
    if kind=='dissolve':
        noise=blur(np.repeat(rng.random((S,S,1)).astype(np.float32),3,2),5)[...,:1]; noise=(noise-noise.min())/(noise.max()-noise.min()); m=np.clip((noise-.5)*7+.5,0,1); return a*(1-m)+b*m
    if kind=='zoom':
        return zoomblur(a,.35,14)*.55+b*.45*np.clip(1-np.hypot(X-.5,Y-.5)[...,None]*1.2,.2,1)+zoomblur(a,.35,14)*.0
    if kind=='glitch':
        o=a.copy(); band=(np.floor(Y*14)%3==0)
        o=np.where(band[...,None],np.roll(b,18,1),o); return shift_ch(o,4)
    if kind=='light':
        w=np.exp(-((X-.5)/.2)**2)[...,None]; return np.clip(a*(1-X[...,None])+b*X[...,None]+w*1.0,0,1)
    if kind=='distort':
        o=warp(a,.04*np.sin(Y*30),0); o2=warp(b,.04*np.sin(Y*30+2),0); return np.where((X>.5)[...,None],o2,o)
    return a

def make(cat):
    base=scene(False,3)
    c=cat
    if c=='Animation':
        o=base.copy()*0.25; sc=.5
        for cx,al in [(.22,.25),(.36,.4),(.5,.65),(.66,1.0)]:
            u=(X-cx)/sc+.5; v=(Y-.5)/sc+.5
            mask=((u>=0)&(u<=1)&(v>=0)&(v<=1))[...,None]
            cp=base[(np.clip(v,0,.999)*(S-1)).astype(int),(np.clip(u,0,.999)*(S-1)).astype(int)]
            o=np.where(mask,o*(1-al)+cp*al,o)
        return o
    if c=='Cinematic': return bars(vig(contrast(tint(hue(base,-12),(.0,.35,.45),.18),1.25),.5),.15)
    if c=='Retro': return grain(vig(shift_ch(tint(sat(base,.75),(.9,.65,.4),.25),3),.5),.09)*np.where((np.floor(Y*S/3)%2==0)[...,None],1.0,.86)
    if c=='Everyday': return np.clip(sat(contrast(base,1.12),1.25)*1.06,0,1)
    if c=='Color': return hue(base,0)*(1-X[...,None])+hue(base,140)*X[...,None]
    if c=='Tone': return wave('tone')
    if c=='Wipe': return transition('wipe')
    if c=='Voice': return wave('voice')
    if c=='Space': return wave('space')
    if c=='Stylised': return np.clip(poster(base,4)*(1-edges(base)*.9),0,1)
    if c=='Stylize': return np.clip(poster(sat(base,1.3),3)*(1-edges(base)),0,1)
    if c=='Light':
        g=blur(np.clip(base-.45,0,1)*2,9); return np.clip(base+g*1.2,0,1)
    if c=='Film': 
        o=grain(tint(sat(base,.85),(.95,.8,.55),.15),.06); o[:, :10]=.04; o[:, -10:]=.04
        for k in range(6): o[int(k*S/6)+6:int(k*S/6)+16,2:8]=.75; o[int(k*S/6)+6:int(k*S/6)+16,-8:-2]=.75
        return o
    if c=='Shake': return np.clip((base+np.roll(base,6,1)*.8+np.roll(base,-6,1)*.8+np.roll(base,10,0)*.5)/3.1,0,1)
    if c=='Flash': r=np.exp(-((np.hypot(X-.5,Y-.45))/.35)**2)[...,None]; return np.clip(base*1.1+r*1.4,0,1)
    if c=='Distort': return warp(base,.035*np.sin(Y*26+X*6),.03*np.sin(X*22))
    if c=='Camera 3D': return card3d(base,.55,.12,True)
    if c=='Scenery': return np.clip(sat(contrast(hue(base,20),1.1),1.3),0,1)
    if c=='Portrait':
        o=blur(base,5); m=(np.hypot((X-.5)*1.2,(Y-.55))<.30)[...,None]; return np.where(m,np.clip(sat(base,1.1)*1.08,0,1),o*.8)
    if c=='Glitch':
        o=shift_ch(base,7,2); 
        for y0 in (30,80,130): o[y0:y0+10]=np.roll(o[y0:y0+10],25,1)
        return o
    if c=='Blur': return blur(base,6)
    if c=='Basic': return transition('dissolve')
    if c=='Split & Mirror':
        o=base.copy(); o[:,S//2:]=base[:,:S//2][:,::-1]; o[:,S//2-1:S//2+1]=1; return o
    if c=='Spin': return transition('spin')
    if c=='Slide': return transition('slide')
    if c=='Dissolve': return transition('dissolve')
    if c=='Cutout':
        chk=((np.floor(X*12)+np.floor(Y*12))%2==0)[...,None]; bg=np.where(chk,.78,.55)*np.ones((S,S,3),np.float32)
        m=(np.hypot((X-.5),(Y-.55))<.30)[...,None]; return np.where(m,base,bg)
    if c=='Clean': return wave('clean')
    if c=='Zoom': return transition('zoom')
    if c=='Vibe': return tint(hue(sat(base,1.4),-40),(1,.2,.6),.15)
    if c=='Black & White': return np.repeat(contrast(lum(base),1.25),3,2)
    if c=='Food': return np.clip(sat(tint(base,(1,.6,.2),.12),1.5)*1.08,0,1)
    if c=='Adjust': 
        o=base.copy(); o[:,S//2:]=np.clip(sat(contrast(base[:,S//2:],1.2),1.4),0,1); o[:,S//2-1:S//2+1]=1; return o
    return base

def slug(c): return re.sub(r'[^a-z0-9]+','_',c.lower()).strip('_')
if __name__=='__main__':
    import tomllib,glob
    cats=sorted({tomllib.load(open(f,'rb'))['effect']['category'] for f in glob.glob(ROOT + '/src/crates/concat-effects/packages/*/effect.toml')})
    out=ROOT + '/android-native/app/src/main/res/drawable-nodpi'; os.makedirs(out,exist_ok=True)
    sheet=Image.new('RGB',(S*6,S*6),(10,10,10))
    for i,c in enumerate(cats):
        im=Image.fromarray((np.clip(make(c),0,1)*255).astype(np.uint8))
        im.save(f'{out}/cat_{slug(c)}.webp',quality=82,method=6)
        sheet.paste(im,((i%6)*S,(i//6)*S))
    sheet.save(os.path.join(tempfile.gettempdir(), 'category_art_sheet.png')); print(len(cats),'images'); 
    print(sum(os.path.getsize(f'{out}/{f}') for f in os.listdir(out))//1024,'KB')
