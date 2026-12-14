import math, hashlib, re, os, tomllib, glob
from PIL import Image, ImageDraw, ImageFilter, ImageChops
import numpy as np
S=512
PK='' + os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..')) + '/src/crates/vexmotion-effects/packages'
OUT='' + os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..')) + '/android-native/app/src/main/res/drawable-nodpi'

class G:
    def __init__(s):
        s.si=Image.new('L',(S,S),0); s.re=Image.new('L',(S,S),0)
        s.ds=ImageDraw.Draw(s.si); s.dr=ImageDraw.Draw(s.re)
    def k(s,v): return v*S/100.0
    def d(s,red): return s.dr if red else s.ds
    def poly(s,pts,red=False): s.d(red).polygon([(s.k(x),s.k(y)) for x,y in pts],fill=255)
    def circ(s,cx,cy,r,red=False,w=0):
        b=[s.k(cx-r),s.k(cy-r),s.k(cx+r),s.k(cy+r)]
        if w: s.d(red).ellipse(b,outline=255,width=max(1,round(s.k(w))))
        else: s.d(red).ellipse(b,fill=255)
    def ell(s,cx,cy,rx,ry,red=False,w=0):
        b=[s.k(cx-rx),s.k(cy-ry),s.k(cx+rx),s.k(cy+ry)]
        if w: s.d(red).ellipse(b,outline=255,width=max(1,round(s.k(w))))
        else: s.d(red).ellipse(b,fill=255)
    def rect(s,x0,y0,x1,y1,red=False,r=0,w=0):
        b=[s.k(x0),s.k(y0),s.k(x1),s.k(y1)]
        if w: s.d(red).rounded_rectangle(b,radius=s.k(r),outline=255,width=max(1,round(s.k(w))))
        else: s.d(red).rounded_rectangle(b,radius=s.k(r),fill=255)
    def line(s,pts,w,red=False):
        p=[(s.k(x),s.k(y)) for x,y in pts]; dd=s.d(red); ww=max(1,round(s.k(w)))
        dd.line(p,fill=255,width=ww,joint='curve')
        for x,y in (p[0],p[-1]): dd.ellipse([x-ww/2,y-ww/2,x+ww/2,y+ww/2],fill=255)
    def arc(s,cx,cy,r,a0,a1,w,red=False):
        s.d(red).arc([s.k(cx-r),s.k(cy-r),s.k(cx+r),s.k(cy+r)],a0,a1,fill=255,width=max(1,round(s.k(w))))
    def arrow(s,x0,y0,x1,y1,w=5,head=9,red=False):
        s.line([(x0,y0),(x1,y1)],w,red)
        a=math.atan2(y1-y0,x1-x0); 
        s.poly([(x1,y1),(x1-head*math.cos(a-0.5),y1-head*math.sin(a-0.5)),(x1-head*math.cos(a+0.5),y1-head*math.sin(a+0.5))],red)
    def sine(s,x0,x1,cy,amp,cycles,w,red=False,ph=0,n=60):
        pts=[(x0+(x1-x0)*i/n, cy+amp*math.sin(ph+2*math.pi*cycles*i/n)) for i in range(n+1)]; s.line(pts,w,red)

def star(g,cx,cy,r,n=5,ratio=0.45,red=False,rot=-90):
    pts=[]
    for i in range(n*2):
        a=math.radians(rot+i*180/n); rr=r if i%2==0 else r*ratio; pts.append((cx+rr*math.cos(a),cy+rr*math.sin(a)))
    g.poly(pts,red)

# ---------------- glyphs: each draws in a 0..100 box, v in [0,1) is a per-package variation
def g_rings(g,v):
    n=3+int(v*3)
    for i in range(n): g.circ(50,50,12+i*(34/n)*1.1,w=4.5,red=False)
    g.circ(50,50,8,red=True)
def g_wave(g,v):
    g.sine(12,88,42,13,1.5+v,6,False,0); g.sine(12,88,62,13,1.5+v,6,True,1.6)
def g_pixels(g,v):
    for i in range(3):
        for j in range(3):
            red=((i*3+j+int(v*9))%4==0)
            g.rect(18+i*22,18+j*22,34+i*22,34+j*22,red,2)
def g_mirror(g,v):
    g.poly([(46,18),(46,82),(14,82)]); g.poly([(54,18),(54,82),(86,82)],True)
    g.line([(50,12),(50,88)],3)
def g_spiral(g,v):
    pts=[(50+ (3+t*1.5)*math.cos(t*0.45+v*6.28), 50+(3+t*1.5)*math.sin(t*0.45+v*6.28)) for t in range(0,56)]
    g.line(pts,5); g.circ(50,50,5,True)
def g_sun(g,v):
    g.circ(50,50,15)
    for i in range(10):
        a=math.radians(i*36+v*20); g.line([(50+24*math.cos(a),50+24*math.sin(a)),(50+38*math.cos(a),50+38*math.sin(a))],4,i%2==0)
def g_bolt(g,v):
    g.poly([(58,10),(24,56),(46,56),(40,90),(76,40),(53,40)],True); g.line([(58,10),(24,56),(46,56)],2.2)
def g_checker(g,v):
    for i in range(4):
        for j in range(4):
            if (i+j)%2==0: g.rect(16+i*17,16+j*17,16+(i+1)*17-1,16+(j+1)*17-1,(i+j+int(v*4))%4==0,1)
def g_film(g,v):
    g.rect(22,10,78,90,False,5,w=4)
    for i in range(6): g.rect(26,16+i*12,34,24+i*12,True,1); g.rect(66,16+i*12,74,24+i*12,True,1)
    g.rect(40,30,60,70,False,2)
def g_lens(g,v):
    g.circ(50,52,32,w=5); g.circ(50,52,19,w=4,red=True); g.circ(50,52,8,red=True)
    g.rect(38,14,62,22,False,3)
def g_bars(g,v):
    hs=[22,46,70,38,58,80,34,52,26]
    for i,h in enumerate(hs):
        h=h*(0.8+0.4*((i*7+int(v*9))%5)/4.0); x=12+i*8.6; g.rect(x,50-h/2,x+5.5,50+h/2,i%3==1,2.5)
def g_speaker(g,v):
    g.poly([(14,40),(30,40),(48,24),(48,76),(30,60),(14,60)])
    for i in range(3): g.arc(50,50,14+i*11,-45,45,4,True)
def g_mic(g,v):
    g.rect(38,12,62,52,False,12); g.arc(50,46,22,0,180,4.5,True); g.line([(50,68),(50,84)],5,True); g.line([(36,86),(64,86)],5,True)
def g_drop(g,v):
    pts=[(50,10)]
    for t in range(0,181,6):
        a=math.radians(t); pts.append((50+27*math.sin(a)*(1 if t<=180 else 1), 62+27*math.cos(a)*-1*-1))
    g.poly([(50,8),(76,56)]+[(50+27*math.cos(math.radians(a)),60+27*math.sin(math.radians(a))) for a in range(0,181,8)]+[(24,56)])
    g.circ(41,64,6,True)
def g_flame(g,v):
    g.poly([(50,8),(70,36),(78,60),(70,82),(50,92),(30,82),(22,60),(32,38),(40,50)],True)
    g.poly([(50,46),(62,64),(58,80),(50,86),(42,80),(38,64)])
def g_eye(g,v):
    g.poly([(8,50)]+[(50+42*math.cos(math.radians(a)), 50-26*math.sin(math.radians(a))) for a in range(180,361,10)]+[(92,50)]+[(50+42*math.cos(math.radians(a)), 50+26*math.sin(math.radians(a))) for a in range(0,181,10)])
    g.circ(50,50,15,True); g.circ(50,50,6)
def g_star(g,v):
    star(g,50,52,36,5,0.42,True,-90+v*18); star(g,50,52,18,5,0.42,False,-90+v*18)
def g_arrows(g,v):
    g.arrow(14,36,74,36,6,16); g.arrow(86,64,26,64,6,16,True)
def g_magnify(g,v):
    g.circ(42,42,24,w=7); g.line([(60,60),(86,86)],9,True); g.circ(42,42,12,red=False)
def g_rotate(g,v):
    g.arc(50,50,30,200,340,7); g.arc(50,50,30,20,160,7,True)
    g.poly([(76,26),(86,44),(66,44)]); g.poly([(24,74),(14,56),(34,56)],True)
def g_cube(g,v):
    g.poly([(50,12),(84,31),(50,50),(16,31)]); g.poly([(16,31),(50,50),(50,90),(16,70)],True); g.poly([(84,31),(50,50),(50,90),(84,70)])
    g.line([(16,31),(50,50),(84,31)],1.8); g.line([(50,50),(50,90)],1.8)
def g_frame(g,v):
    for sx,sy in [(1,1),(-1,1),(1,-1),(-1,-1)]:
        x=50-sx*34; y=50-sy*34
        g.line([(x,y+sy*24),(x,y),(x+sx*24,y)],8,sx*sy>0)
    g.circ(50,50,9)
def g_prism(g,v):
    g.poly([(50,14),(80,70),(20,70)]); g.line([(8,52),(36,46)],4); 
    for i,r in enumerate([False,True,False]): g.line([(60,46),(90,40+i*9)],3.5,r)
def g_pulse(g,v):
    g.line([(8,50),(30,50),(38,22),(50,78),(60,38),(68,50),(92,50)],6,True); g.circ(8,50,4)
def g_snow(g,v):
    for i in range(3):
        a=math.radians(i*60+v*30); g.line([(50-38*math.cos(a),50-38*math.sin(a)),(50+38*math.cos(a),50+38*math.sin(a))],5,i==0)
    g.circ(50,50,7,True)
def g_cloud(g,v):
    g.circ(38,56,16); g.circ(56,46,20); g.circ(72,58,14); g.rect(26,56,82,72,False,8); g.line([(24,84),(70,84)],4,True)
def g_moon(g,v):
    g.circ(46,50,34); 
    # carve with red crescent edge
    g.dr.ellipse([g.k(56),g.k(24),g.k(110),g.k(78)],fill=0)
    g.ds.ellipse([g.k(56),g.k(24),g.k(110),g.k(78)],fill=0)
    star(g,74,30,8,4,0.35,True,-90)
def g_palette(g,v):
    g.circ(50,50,38)
    g.circ(36,40,6,True); g.circ(52,32,6,True); g.circ(68,42,6,True)
    g.dr.ellipse([g.k(52),g.k(60),g.k(84),g.k(92)],fill=0); g.ds.ellipse([g.k(52),g.k(60),g.k(84),g.k(92)],fill=0)
def g_sliders(g,v):
    for i,y in enumerate([28,50,72]):
        g.line([(14,y),(86,y)],4); k=24+((i*29+int(v*40))%52); g.circ(k,y,8,i==1)
def g_contrast(g,v):
    g.circ(50,50,36,w=5); g.dr.pieslice([g.k(14),g.k(14),g.k(86),g.k(86)],-90,90,fill=255)
def g_noise(g,v):
    import random
    r=random.Random(int(v*1e6))
    for i in range(34): g.circ(r.uniform(12,88),r.uniform(12,88),r.uniform(1.8,4.2),i%5==0)
def g_scan(g,v):
    for i in range(7): g.rect(14,14+i*11.5,86,14+i*11.5+5.5,i==int(v*7)%7 or i==5,2)
def g_glitch(g,v):
    g.rect(16,22,62,34); g.rect(30,22+0,84,34,True) if False else None
    g.rect(24,22,70,34,False); g.rect(38,46,88,58,True); g.rect(12,46,32,58); g.rect(20,70,66,82); g.rect(60,70,84,82,True)
def g_vignette(g,v):
    g.rect(14,14,86,86,False,14,w=7); g.rect(28,28,72,72,True,8,w=4); g.circ(50,50,6)
def g_diamond(g,v):
    g.poly([(50,10),(88,50),(50,90),(12,50)]); g.poly([(50,26),(72,50),(50,74),(28,50)],True)
def g_hex(g,v):
    pts=[(50+38*math.cos(math.radians(a)),50+38*math.sin(math.radians(a))) for a in range(30,390,60)]; g.poly(pts)
    pts=[(50+20*math.cos(math.radians(a)),50+20*math.sin(math.radians(a))) for a in range(30,390,60)]; g.poly(pts,True)
def g_bokeh(g,v):
    for (x,y,r,red) in [(34,40,18,False),(62,34,12,True),(66,62,20,False),(30,70,10,True),(50,52,6,False)]: g.circ(x,y,r,red,w=5 if r>9 else 0)
def g_ripple(g,v):
    g.circ(50,50,6,True)
    for i in range(3): g.arc(50,50,18+i*12,-60,60,4.5,i==1); g.arc(50,50,18+i*12,120,240,4.5,i==1)
def g_curl(g,v):
    g.poly([(16,14),(84,14),(84,60),(60,86),(16,86)]); g.poly([(84,60),(60,86),(60,56)],True)
def g_split(g,v):
    g.poly([(14,14),(86,14),(14,86)]); g.poly([(86,14),(86,86),(14,86)],True); g.line([(14,86),(86,14)],2)
def g_doors(g,v):
    g.rect(14,14,46,86,False,2); g.rect(54,14,86,86,True,2); g.circ(40,52,3.2,False) if False else None
def g_blinds(g,v):
    for i in range(6): g.rect(16,14+i*12.5,84,14+i*12.5+8,i%2==0,2)
def g_crop(g,v):
    g.rect(14,14,86,86,False,4,w=4); g.circ(50,50,24,True)
def g_card(g,v):
    g.rect(22,28,80,84,True,9); g.rect(18,16,76,72,False,9)
def g_tape(g,v):
    g.rect(10,24,90,76,False,8,w=4); g.circ(33,50,11,True); g.circ(67,50,11,True); g.rect(33,62,67,70,False,2)
def g_tv(g,v):
    g.rect(12,28,88,84,False,9,w=5); g.rect(22,38,78,74,True,5); g.line([(36,14),(50,28),(64,14)],4)
def g_radio(g,v):
    g.rect(12,34,88,84,False,8,w=5); g.circ(34,60,12,True); g.line([(56,52),(78,52)],4); g.line([(56,64),(78,64)],4); g.line([(28,34),(62,10)],4)
def g_echo(g,v):
    g.circ(26,50,9,True)
    for i in range(4): g.arc(26,50,18+i*14,-50,50,5-i*0.6,i%2==0)
def g_arch(g,v):
    g.poly([(14,88),(14,44)]+[(50+36*math.cos(math.radians(a)),44-36*math.sin(math.radians(a))) for a in range(180,-1,-10)]+[(86,44),(86,88)])
    g.poly([(32,88),(32,50)]+[(50+18*math.cos(math.radians(a)),50-18*math.sin(math.radians(a))) for a in range(180,-1,-10)]+[(68,50),(68,88)],True)
def g_key(g,v):
    g.circ(30,40,20,w=8); g.line([(44,54),(84,88)],8,True); g.line([(68,76),(78,66)],6,True); g.line([(76,84),(84,76)],6,True)
def g_leaf(g,v):
    g.poly([(14,86),(20,44),(48,16),(86,12),(80,50),(54,80)]); g.line([(14,86),(66,34)],4,True)
def g_mountain(g,v):
    g.poly([(8,84),(38,30),(60,64),(72,46),(92,84)]); g.poly([(38,30),(46,44),(38,40),(30,44)],True); g.circ(76,24,8,True)
def g_cup(g,v):
    g.rect(18,36,66,82,False,10); g.arc(68,56,14,-90,90,6); g.line([(30,14),(36,26)],4,True); g.line([(46,12),(52,26)],4,True)
def g_face(g,v):
    g.circ(50,36,18); g.poly([(14,90),(22,66),(50,58),(78,66),(86,90)],True)
def g_heart(g,v):
    pts=[]
    for t in range(0,361,8):
        a=math.radians(t); pts.append((50+3.0*16*math.sin(a)**3/1.6*0.9, 46-(13*math.cos(a)-5*math.cos(2*a)-2*math.cos(3*a)-math.cos(4*a))*2.2))
    g.poly(pts,True)
def g_gem(g,v):
    g.poly([(26,16),(74,16),(92,40),(50,88),(8,40)]); g.poly([(8,40),(92,40),(50,88)],True); g.line([(26,16),(36,40),(50,16),(64,40),(74,16)],2)
def g_robot(g,v):
    g.rect(22,30,78,78,False,8); g.circ(38,50,7,True); g.circ(62,50,7,True); g.line([(36,66),(64,66)],4,True); g.line([(50,30),(50,14)],4); g.circ(50,12,5,True)
def g_stairs(g,v):
    g.line([(10,74),(26,74),(26,58),(42,58),(42,40),(58,40),(58,24),(74,24),(74,40),(90,40)],6,True)
    g.line([(10,84),(90,84)],3)
def g_flip(g,v):
    g.rect(24,20,76,80,False,8); g.arc(50,50,34,200,340,5,True); g.poly([(80,30),(90,46),(70,44)],True)
def g_dots(g,v):
    for i in range(4):
        for j in range(4): g.circ(22+i*18.6,22+j*18.6,5.2-((i+j)%3)*0.9,(i+j)%5==0)
def g_squeeze(g,v):
    g.arrow(10,50,40,50,6,13); g.arrow(90,50,60,50,6,13,True); g.rect(42,26,58,74,False,3)
def g_pitch(g,v):
    g.arrow(30,82,30,22,6,13,True); g.circ(62,70,10); g.line([(72,70),(72,28),(88,34)],5)
def g_note(g,v):
    g.circ(34,72,12); g.circ(70,64,12); g.line([(44,72),(44,24),(80,16),(80,64)],5,True)
def g_whisper(g,v):
    g.circ(30,50,10,True)
    for i,y in enumerate([34,50,66]): g.line([(48,y),(48+14+i*10 if i!=1 else 76,y)],4.5)
def g_mega(g,v):
    g.poly([(14,40),(34,40),(80,16),(80,84),(34,60),(14,60)]); g.rect(20,60,34,82,True,3)
def g_vinyl(g,v):
    g.circ(50,50,38); g.circ(50,50,28,w=1.5,red=False) ; g.circ(50,50,13,True); g.dr.ellipse([g.k(47),g.k(47),g.k(53),g.k(53)],fill=0)
    g.ds.ellipse([g.k(47),g.k(47),g.k(53),g.k(53)],fill=0)
    # carve grooves
    g.ds.ellipse([g.k(26),g.k(26),g.k(74),g.k(74)],outline=0,width=3); g.ds.ellipse([g.k(20),g.k(20),g.k(80),g.k(80)],outline=0,width=2)
def g_shake(g,v):
    g.rect(32,32,68,68,False,5); g.line([(14,40),(24,40)],4,True); g.line([(10,54),(24,54)],4,True); g.line([(14,66),(24,66)],4,True)
    g.line([(76,36),(86,36)],4,True); g.line([(76,50),(90,50)],4,True); g.line([(76,62),(86,62)],4,True)
def g_target(g,v):
    g.circ(50,50,36,w=4.5); g.circ(50,50,22,w=4.5,red=True); g.circ(50,50,8,red=True)
    g.line([(50,8),(50,22)],4); g.line([(50,78),(50,92)],4); g.line([(8,50),(22,50)],4); g.line([(78,50),(92,50)],4)
def g_ghost(g,v):
    g.rect(14,30,50,66,False,5,w=3); g.rect(26,24,62,60,True,5,w=3.5); g.rect(40,18,76,54,False,5)
def g_pend(g,v):
    a=math.radians(24+v*14); x=50+40*math.sin(a); y=14+40*math.cos(a)
    g.line([(50,12),(x,y)],4); g.circ(x,y,13,True); g.circ(50,12,4)
def g_stretch(g,v):
    g.rect(24,32,76,68,False,4,w=4); g.arrow(8,50,24,50,5,10,True); g.arrow(92,50,76,50,5,10,True); g.line([(50,36),(50,64)],3)
def g_coin(g,v):
    g.ell(50,50,18,34,False); g.ell(50,50,9,24,True,w=3.5); g.arc(50,50,42,-30,30,4,True); g.arc(50,50,42,150,210,4,True)
def g_spin(g,v):
    g.poly([(50,18),(82,50),(50,82),(18,50)]); g.arc(50,50,42,-30,90,5,True); g.poly([(80,56),(90,36),(66,40)],True)
def g_tunnel(g,v):
    for i,s in enumerate([40,29,19,10]): g.rect(50-s,50-s,50+s,50+s,i%2==1,2,w=4)
def g_planet(g,v):
    g.circ(50,50,24); g.ell(50,50,42,12,True,w=4.5)
def g_jelly(g,v):
    pts=[(50+ (28+5*math.sin(a*5+v*6))*math.cos(math.radians(a)), 52+(28+5*math.sin(a*5+v*6))*math.sin(math.radians(a))) for a in range(0,361,6)]
    g.poly(pts); g.circ(40,42,6,True)
def g_skew(g,v):
    g.poly([(30,22),(88,22),(70,78),(12,78)]); g.poly([(36,32),(76,32),(64,68),(24,68)],True)
def g_bulge(g,v):
    for i in range(5): g.line([(14,24+i*13),(86,24+i*13)],2.5)
    g.circ(50,50,22,True); g.circ(50,50,13)
def g_haze(g,v):
    for i in range(4):
        pts=[(20+i*20+6*math.sin(t*0.5+i),14+t*3.6) for t in range(0,22)]; g.line(pts,4.5,i%2==1)
def g_reflect(g,v):
    g.poly([(30,14),(70,14),(76,46),(24,46)]); g.line([(10,52),(90,52)],3,True)
    g.poly([(24,58),(76,58),(70,72),(30,72)],True); g.poly([(30,76),(70,76),(66,82),(34,82)])
def g_tiles(g,v):
    for i in range(2):
        for j in range(2): g.rect(14+i*37,14+j*37,14+i*37+33,14+j*37+33,(i+j)==1,4); 
    g.circ(30.5,30.5,7,False) if False else None
def g_strips(g,v):
    for i in range(6): y=(8 if i%2==0 else -8); g.rect(14+i*12.5,28+y,14+i*12.5+9,76+y,i%3==1,2)
def g_kaleido(g,v):
    for i in range(8):
        a=math.radians(i*45+v*10); b=math.radians(i*45+45+v*10)
        g.poly([(50,50),(50+38*math.cos(a),50+38*math.sin(a)),(50+38*math.cos(b),50+38*math.sin(b))],i%2==0)
def g_split2(g,v):
    g.rect(12,22,46,78,False,3); g.rect(54,22,88,78,True,3)
def g_duo(g,v):
    g.circ(38,50,26); g.circ(62,50,26,True)
    g.ds.ellipse([g.k(36),g.k(24),g.k(64),g.k(76)],fill=0)
def g_poster(g,v):
    for i in range(5): g.rect(14+i*14.5,80-(i+1)*14,14+i*14.5+12,80,i%2==1,2)
def g_ruler(g,v):
    g.poly([(14,86),(14,18),(82,86)],False); g.poly([(26,70),(26,44),(52,70)],True)
    for i in range(4): g.line([(14,30+i*14),(22,30+i*14)],2.5)
def g_bubble(g,v):
    g.poly([(12,18),(88,18),(88,66),(48,66),(30,86),(34,66),(12,66)]); g.star if False else None
    g.line([(26,34),(74,34)],4,True); g.line([(26,48),(58,48)],4,True)
def g_hatch(g,v):
    g.rect(14,14,86,86,False,4,w=4)
    for i in range(6): g.line([(14+i*14,86),(40+i*10,60+ (0))],3,i%2==0) if False else None
    for i in range(1,7): g.line([(14,14+i*12),(14+i*12,14)],3.5,i%2==0); 
    for i in range(1,6): g.line([(86,14+i*12),(86-i*12,86)],3.5,False) if False else None
def g_outline(g,v):
    g.poly([(50,12),(86,40),(72,84),(28,84),(14,40)],False)
    g.dr.polygon([(g.k(50),g.k(26)),(g.k(72),g.k(44)),(g.k(63),g.k(72)),(g.k(37),g.k(72)),(g.k(28),g.k(44))],fill=255)
    g.ds.polygon([(g.k(50),g.k(26)),(g.k(72),g.k(44)),(g.k(63),g.k(72)),(g.k(37),g.k(72)),(g.k(28),g.k(44))],fill=0)
def g_emboss(g,v):
    g.rect(16,16,76,76,False,8); g.rect(24,24,84,84,True,8,w=4)
def g_swap(g,v):
    g.circ(36,42,24,True); g.circ(64,42,24); g.circ(50,66,24,w=6)
def g_gradient(g,v):
    for i in range(8): g.rect(12+i*9.5,50-(8+i*3.5),12+i*9.5+7.5,50+(8+i*3.5),i>=5,2)
def g_tone(g,v):
    g.circ(50,50,36); g.dr.pieslice([g.k(14),g.k(14),g.k(86),g.k(86)],90,270,fill=255); g.ds.pieslice([g.k(14),g.k(14),g.k(86),g.k(86)],90,270,fill=0)
def g_daynight(g,v):
    g.circ(50,50,34,w=5); g.dr.pieslice([g.k(16),g.k(16),g.k(84),g.k(84)],90,270,fill=255); star(g,70,32,9,5,0.4,False)
def g_pop(g,v):
    g.circ(50,50,36); g.dr.pieslice([g.k(14),g.k(14),g.k(86),g.k(86)],-60,20,fill=255); g.ds.pieslice([g.k(14),g.k(14),g.k(86),g.k(86)],-60,20,fill=0)
def g_therm(g,v):
    g.rect(40,10,60,62,False,10); g.circ(50,72,18,True); g.rect(46,34,54,70,True,3)
    for y in (22,34,46): g.line([(66,y),(80,y)],3.5)
def g_keyframe(g,v):
    g.poly([(50,12),(88,50),(50,88),(12,50)],True); g.poly([(50,30),(70,50),(50,70),(30,50)])
def g_slice(g,v):
    for i,x in enumerate([-12,10,-6,14,-10]): g.rect(18+x,16+i*14,82+x,26+i*14,i%2==1,2)
def g_blocks(g,v):
    g.rect(16,18,50,50); g.rect(54,18,84,38,True); g.rect(16,56,38,84,True); g.rect(42,58,84,84)
def g_page(g,v):
    g.rect(22,14,78,86,False,5); g.line([(32,30),(68,30)],4,True); g.line([(32,44),(68,44)],4); g.line([(32,58),(56,58)],4)
def g_swirl(g,v):
    pts=[(50+ (t*0.62)*math.cos(t*0.22+v), 50+(t*0.62)*math.sin(t*0.22+v)) for t in range(0,64)]; g.line(pts,6,True); g.line([(50+(t*0.62)*math.cos(t*0.22+v+3.14),50+(t*0.62)*math.sin(t*0.22+v+3.14)) for t in range(0,64)],6)
def g_clock(g,v):
    g.circ(50,50,38,w=5); g.line([(50,50),(50,26)],5,True); g.line([(50,50),(68,58)],5,True)
def g_iris(g,v):
    g.circ(50,50,38,w=5)
    for i in range(6):
        a=math.radians(i*60); g.line([(50+10*math.cos(a),50+10*math.sin(a)),(50+36*math.cos(a+1.0),50+36*math.sin(a+1.0))],5,i%2==0)
def g_shape(g,v):
    g.rect(12,16,88,84,False,6,w=4); star(g,50,52,24,5,0.45,True)
def g_whip(g,v):
    g.arrow(10,34,70,34,5,12); g.arrow(20,52,80,52,5,12,True); g.arrow(10,70,70,70,5,12)
def g_fade(g,v):
    for i in range(5): g.rect(14+i*14.5,18,14+i*14.5+12,82,False,3) if i<2 else (g.rect(14+i*14.5,18,14+i*14.5+12,82,True,3) if False else g.rect(14+i*14.5,18+i*4,14+i*14.5+12,82-i*4,i>=3,3))
def g_burn(g,v):
    g.poly([(14,86),(14,40),(30,28),(36,40),(50,14),(60,34),(72,24),(86,48),(86,86)]); g.poly([(30,86),(30,62),(42,52),(50,66),(62,50),(70,62),(70,86)],True)
def g_mosaic(g,v):
    for i in range(4):
        for j in range(3): g.rect(14+i*18.5,20+j*21,14+i*18.5+16,20+j*21+18,(i*3+j+int(v*5))%3==0,2)
def g_grid(g,v):
    for i in range(3): g.line([(14+i*36,14),(14+i*36,86)],3); g.line([(14,14+i*36),(86,14+i*36)],3)
    g.circ(50,50,10,True)
def g_dip(g,v):
    g.rect(12,20,40,80,False,3); g.rect(60,20,88,80,False,3); g.rect(38,20,62,80,True,2)
def g_flare(g,v):
    g.circ(36,36,10,True); g.circ(54,54,6); g.circ(70,70,12,w=4,red=True); g.circ(84,84,4); g.line([(14,14),(86,86)],2.5)
def g_leak(g,v):
    g.poly([(12,14),(58,14),(86,50),(40,86),(12,86)],True); g.poly([(12,14),(34,14),(60,50),(34,86),(12,86)])
def g_beat(g,v):
    g.circ(50,50,12,True); 
    for i in range(3): g.circ(50,50,22+i*10,w=3.5)
def g_strobe(g,v):
    for i in range(5): g.rect(12+i*16.5,24,12+i*16.5+9,76,i%2==0,2)
def g_flicker(g,v):
    g.circ(50,50,28,w=5); 
    for i in range(8): a=math.radians(i*45); g.line([(50+36*math.cos(a),50+36*math.sin(a)),(50+44*math.cos(a),50+44*math.sin(a))],3,i%2==0)
def g_rgbflash(g,v):
    g.circ(36,40,22,True); g.circ(64,40,22); g.circ(50,64,22,w=6)
def g_sharp(g,v):
    g.poly([(50,12),(86,82),(14,82)]); g.poly([(50,40),(66,72),(34,72)],True)
def g_doorsh(g,v): g_doors(g,v)
def g_denoise(g,v):
    g_noise(g,v); g.line([(12,86),(88,86)],5,True)
def g_enhance(g,v):
    g_face(g,v); star(g,78,22,10,4,0.35,True)
def g_loud(g,v):
    g.rect(14,58,24,84); g.rect(30,44,40,84); g.rect(46,30,56,84,True); g.rect(62,18,72,84,True); g.arc(80,50,16,-50,50,4)
def g_corona(g,v):
    g.circ(50,50,20,True)
    for i in range(12): a=math.radians(i*30); g.line([(50+26*math.cos(a),50+26*math.sin(a)),(50+(40 if i%2 else 34)*math.cos(a),50+(40 if i%2 else 34)*math.sin(a))],4)
def g_halation(g,v):
    g.circ(50,50,30,w=6); g.circ(50,50,38,w=3,red=True); g.circ(50,50,12)
def g_oldfilm(g,v):
    g.rect(14,18,86,82,False,4,w=4)
    for i in range(5): g.rect(18,26+i*11,24,32+i*11,True,1)
    g.line([(60,22),(52,40),(62,50),(54,78)],2.5)
def g_shine(g,v):
    star(g,50,50,38,4,0.22,False,-90); g.circ(50,50,6,True)
def g_spot(g,v):
    g.poly([(36,10),(64,10),(88,86),(12,86)],False); g.ell(50,86,38,8,True)
def g_god(g,v):
    g.circ(76,24,12,True)
    for i in range(5): a=math.radians(100+i*14); g.line([(76,24),(76+70*math.cos(a)*0.9,24+70*math.sin(a)*0.9)],5,i%2==0)
def g_streak(g,v):
    g.line([(8,50),(92,50)],5); g.circ(50,50,10,True); g.line([(26,50),(74,50)],3,True)
def g_blueprint(g,v): g_ruler(g,v)
def g_comic(g,v): g_bubble(g,v)
def g_halftone(g,v): g_dots(g,v)
def g_amber(g,v):
    g.rect(14,18,86,72,False,5,w=4); g.line([(24,38),(36,46),(24,54)],4,True); g.line([(42,56),(58,56)],4,True); g.rect(36,78,64,86,False,2)
def g_hgreen(g,v):
    g.rect(24,10,76,90,False,6,w=4); g.rect(32,18,68,52,True,2); g.circ(40,72,6); g.rect(56,68,68,76,False,1)
def g_interlace(g,v):
    for i in range(6): g.rect(14+(5 if i%2 else -5),16+i*11.8,86+(5 if i%2 else -5),16+i*11.8+6,i%2==0,2)
def g_led(g,v):
    for i in range(5):
        for j in range(5): g.circ(18+i*16,18+j*16,5.5,(i*5+j+int(v*3))%4==0)
def g_vhs(g,v): g_tape(g,v)
def g_chroma(g,v):
    g.rect(14,14,86,86,False,4,w=4); g.circ(50,44,14,True); g.poly([(24,86),(30,62),(50,56),(70,62),(76,86)],True)
def g_luma(g,v):
    g.rect(14,14,86,86,False,4,w=4); g.poly([(14,86),(86,14),(86,86)],True)
def g_removeblack(g,v):
    g.rect(14,14,86,86,True,4); g.circ(50,50,22,w=5)
    g.ds.ellipse([g.k(30),g.k(30),g.k(70),g.k(70)],fill=255)
def g_blur(g,v): g_rings(g,v)
def g_motion(g,v):
    g.circ(66,50,18,True)
    for i,y in enumerate([34,50,66]): g.line([(12,y),(44,y)],5-i*0.0)
def g_zoomblur(g,v):
    g.rect(34,34,66,66,True,3)
    for i in range(8):
        a=math.radians(i*45); g.line([(50+22*math.cos(a),50+22*math.sin(a)),(50+40*math.cos(a),50+40*math.sin(a))],4)
def g_pointshoot(g,v):
    g.rect(12,30,88,82,False,9); g.circ(50,56,17,True); g.circ(50,56,8); g.rect(22,20,38,30,False,2); g.circ(76,42,3.5,True)
def g_instant(g,v):
    g.rect(22,10,78,90,False,3); g.rect(28,16,72,64,True,2); g.line([(34,76),(60,76)],4)
def g_dust(g,v): g_noise(g,v)
def g_super8(g,v):
    g.rect(16,26,84,74,False,6,w=5); g.circ(36,46,9,True); g.circ(64,46,9,True); g.line([(24,66),(76,66)],3)
def g_neon(g,v):
    g.line([(20,70),(20,30),(50,70),(50,30)],7,True); g.line([(66,30),(66,70)],7,True); g.line([(84,30),(84,70)],7)
def g_city(g,v):
    for x,h in [(14,40),(28,64),(42,50),(56,74),(70,46),(82,58)]: g.rect(x,88-h,x+11,88,False,1); 
    for x,h in [(28,64),(56,74)]: g.rect(x+3,88-h+6,x+8,88-h+12,True,1)
def g_mint(g,v): g_cloud(g,v)
def g_spooky(g,v):
    g.poly([(22,86),(22,40)]+[(50+28*math.cos(math.radians(a)),40-28*math.sin(math.radians(a))) for a in range(180,-1,-12)]+[(78,40),(78,86),(66,76),(56,86),(44,76),(34,86)])
    g.circ(40,44,6,True); g.circ(60,44,6,True)
def g_fuzz(g,v):
    for i in range(10): g.arc(30+(i%5)*10,34+(i//5)*28,8,200,340,3.5,i%2==0)
def g_cartoon(g,v):
    g.circ(50,50,34); g.circ(38,42,6,True); g.circ(62,42,6,True); g.arc(50,56,16,20,160,4.5,True)
def g_vapor(g,v):
    g.circ(50,40,22,True); g.rect(14,64,86,68); g.rect(14,74,86,77); g.rect(14,83,86,85.5)
def g_dream(g,v): g_bokeh(g,v)
def g_tropical(g,v):
    g.line([(50,90),(50,40)],5); 
    for a in (-60,-20,20,60): 
        r=math.radians(a-90); g.poly([(50,40),(50+30*math.cos(r-0.35),40+30*math.sin(r-0.35)),(50+40*math.cos(r),40+40*math.sin(r)),(50+30*math.cos(r+0.35),40+30*math.sin(r+0.35))],a in (-20,20))
def g_autumn(g,v): g_leaf(g,v)
def g_winter(g,v): g_snow(g,v)
def g_landscape(g,v): g_mountain(g,v)
def g_bronze(g,v):
    g.circ(50,40,26,True); g.poly([(32,62),(68,62),(76,88),(24,88)])
def g_warm(g,v): g_sun(g,v)
def g_cool(g,v): g_snow(g,v)
def g_vibrance(g,v): g_palette(g,v)
def g_contrastpop(g,v): g_contrast(g,v)
def g_natural(g,v): g_leaf(g,v)
def g_blush(g,v): g_heart(g,v)
def g_lum(g,v): g_gem(g,v)
def g_cathedral(g,v): g_arch(g,v)
def g_plate(g,v):
    g.rect(14,24,86,76,False,4,w=4); g.sine(22,78,50,10,3,4,True)
def g_room(g,v):
    g.poly([(14,30),(50,12),(86,30),(86,80),(14,80)],False); g.rect(40,52,60,80,True,2)
def g_stadium(g,v):
    g.ell(50,60,40,18,False,w=5); g.ell(50,60,24,9,True); g.line([(22,40),(22,22)],4); g.line([(78,40),(78,22)],4); g.circ(22,18,5,True); g.circ(78,18,5,True)
def g_underwater(g,v):
    g.sine(10,90,34,6,2,5,False); g.sine(10,90,54,6,2,5,True,1); g.sine(10,90,74,6,2,5,False,2)
def g_bass(g,v):
    g.circ(50,50,34); g.circ(50,50,18,True); g.circ(50,50,6)
def g_bright(g,v): g_sun(g,v)
def g_dist(g,v):
    g.line([(10,50),(24,50),(30,18),(42,82),(54,18),(66,82),(72,50),(90,50)],5,True)
def g_lofi(g,v): g_tape(g,v)
def g_telephone(g,v):
    g.poly([(14,46),(14,36),(30,26),(70,26),(86,36),(86,46),(72,50),(68,40),(32,40),(28,50)]); g.rect(36,58,64,84,True,4)
def g_treble(g,v):
    g.line([(50,12),(50,66)],5); g.circ(42,72,12,True); g.arc(50,34,18,-90,150,5)
def g_chipmunk(g,v):
    g.circ(50,56,26); g.circ(30,28,10,True); g.circ(70,28,10,True); g.circ(42,54,4,False); g.circ(58,54,4,False)
def g_deep(g,v):
    g.arrow(50,12,50,70,7,16,True); g.circ(50,84,8)
def g_robotv(g,v): g_robot(g,v)
def g_sweet(g,v):
    g.circ(50,50,30,True); g.arc(50,56,16,20,160,5)

# ---------------- mapping
RULES=[
 # Aurora batch (make_aurora_effects.py): anchored so no older rule takes them first.
 (r'^vx-zoom-blur$',g_zoomblur),(r'^vx-direction-blur$',g_motion),(r'^vx-dream-haze$',g_dream),(r'^vx-pinch$',g_squeeze),(r'^vx-twirl$',g_swirl),
 (r'^vx-fisheye$',g_lens),(r'^vx-pond-ripple$',g_ripple),(r'^vx-melt$',g_drop),(r'^vx-liquid-swirl$',g_curl),(r'^vx-kaleidoscope$',g_kaleido),
 (r'^vx-mirror-horizon$',g_reflect),(r'^vx-split-slide$',g_split2),(r'^vx-vhs-tracking$',g_vhs),(r'^vx-scanline-tear$',g_scan),(r'^vx-digital-noise$',g_noise),
 (r'^vx-glitch-echo$',g_ghost),(r'^vx-halftone$',g_halftone),(r'^vx-pixelate$',g_pixels),(r'^vx-dither$',g_dots),(r'^vx-posterize$',g_poster),
 (r'^vx-film-grain$',g_fuzz),(r'^vx-dust-scratches$',g_dust),(r'^vx-film-burn$',g_burn),(r'^vx-cinema-gate$',g_film),(r'^vx-soft-glow$',g_halation),
 (r'^vx-light-leak$',g_leak),(r'^vx-neon-edge$',g_neon),(r'^vx-sun-flare$',g_flare),(r'^vx-sparkle-stars$',g_star),(r'^vx-prism-split$',g_prism),
 (r'^vx-vibrance$',g_vibrance),(r'^vx-rainbow-sweep$',g_gradient),(r'^vx-aurora-tint$',g_vapor),(r'^vx-oil-paint$',g_cartoon),(r'^vx-pencil-sketch$',g_hatch),
 (r'^vx-pop-art$',g_pop),(r'^vx-tile-mosaic$',g_tiles),(r'^vx-earthquake$',g_shake),(r'^vx-zoom-punch$',g_magnify),(r'^vx-roll-wobble$',g_pend),
 (r'^vx-strobe$',g_strobe),(r'^vx-lightning$',g_bolt),(r'^vx-heartbeat$',g_pulse),(r'^vx-float-bob$',g_jelly),(r'^vx-slide-loop$',g_arrows),
 (r'denoise',g_denoise),(r'enhance-voice',g_enhance),(r'loudness',g_loud),(r'de-hum',g_pulse),(r'noise-gate',g_scan),(r'punch-compressor',g_squeeze),(r'wide-stereo',g_split2),
 (r'cathedral',g_cathedral),(r'echo$',g_echo),(r'hall',g_arch),(r'plate',g_plate),(r'^room|small-room',g_room),(r'stadium',g_stadium),(r'^underwater$|underwater-voice',g_underwater),(r'canyon',g_mountain),(r'dreamy-space',g_bokeh),
 (r'^bass',g_bass),(r'^bright$',g_bright),(r'distorted',g_dist),(r'lofi|lofi-tape',g_lofi),(r'radio',g_radio),(r'telephone',g_telephone),(r'treble',g_treble),(r'vinyl',g_vinyl),(r'bit-crusher',g_stairs),(r'flanger',g_wave),(r'presence',g_sliders),
 (r'chipmunk',g_chipmunk),(r'^deep$',g_deep),(r'megaphone',g_mega),(r'^pitch',g_pitch),(r'^robot',g_robot),(r'^sweet',g_sweet),(r'alien-voice',g_robot),(r'deep-voice',g_pitch),(r'monster-voice',g_spooky),(r'podcast',g_mic),(r'walkie',g_radio),(r'whisper',g_whisper),
 (r'^sharpen',g_sharp),(r'breathing-zoom',g_beat),(r'card-shadow',g_card),(r'coin-flip',g_coin),(r'round-corners',g_crop),(r'spin-rotate',g_spin),(r'stretch-pulse',g_stretch),
 (r'blur-frame',g_blur),(r'gaussian',g_rings),(r'motion-blur',g_motion),(r'frosted',g_dots),(r'lens-blur',g_bokeh),(r'radial-focus',g_target),(r'spin-blur',g_rotate),(r'tilt-shift',g_blinds),(r'zoom-blur$',g_zoomblur),
 (r'camera-3d',g_cube),(r'camera-entrance',g_flip),(r'camera-handheld',g_shake),(r'camera-orbit',g_rotate),(r'camera-push-in',g_magnify),
 (r'color-wheels',g_palette),(r'^contrast$',g_contrast),(r'curves',g_sliders),(r'exposure',g_sun),(r'saturation',g_palette),(r'channel-swap',g_swap),(r'color-pop',g_pop),(r'day-for-night',g_daynight),(r'gradient-map',g_gradient),(r'hue-cycle',g_rotate),(r'vx-invert',g_contrast),(r'mono-tint',g_drop),(r'night-vision',g_eye),(r'solarize',g_sun),(r'split-tone',g_tone),(r'thermal',g_therm),(r'white-balance',g_therm),
 (r'chroma-key',g_chroma),(r'luma-key',g_luma),(r'remove-black',g_removeblack),(r'circle-crop',g_crop),
 (r'chromatic',g_rgbflash),(r'displace',g_wave),(r'fisheye',g_lens),(r'^pixelate',g_pixels),(r'bulge',g_bulge),(r'drunk',g_ghost),(r'glass-blocks',g_blocks),(r'heat-haze',g_haze),(r'jelly',g_jelly),(r'little-planet',g_planet),(r'skew',g_skew),(r'tunnel',g_tunnel),(r'water-reflection',g_reflect),(r'wave-warp',g_wave),
 (r'corona',g_corona),(r'halation',g_halation),(r'old-film',g_oldfilm),(r'letterbox',g_film),(r'polaroid',g_instant),
 (r'beat-pulse',g_beat),(r'^flash$',g_bolt),(r'flicker',g_flicker),(r'rgb-flash',g_rgbflash),(r'strobe',g_strobe),(r'exposure-pulse',g_pulse),(r'negative-flash',g_contrast),
 (r'^glitch$|block-glitch',g_glitch),(r'rgb-shift',g_rgbflash),(r'slice-shift',g_slice),
 (r'bloom-pulse',g_halation),(r'lens-flare',g_flare),(r'light-leak$',g_leak),(r'anamorphic',g_streak),(r'god-rays',g_god),(r'shine-sweep',g_shine),(r'spotlight',g_spot),
 (r'^crt$',g_tv),(r'halftone',g_dots),(r'scan-lines',g_scan),(r'vhs-tracking',g_tape),(r'amber',g_amber),(r'handheld-green',g_hgreen),(r'interlace',g_interlace),(r'led-screen',g_led),
 (r'beat-shake',g_shake),(r'impact',g_target),(r'prism-shake',g_prism),(r'^shake$',g_shake),(r'ghost-trails',g_ghost),(r'jitter',g_shake),(r'pendulum',g_pend),(r'zoom-pulse',g_zoomblur),
 (r'kaleido',g_kaleido),(r'^mirror$',g_mirror),(r'split-screen',g_split2),(r'mirror-quad',g_mirror),(r'strip-shift',g_strips),(r'tile-repeat',g_tiles),
 (r'duotone',g_duo),(r'film-grain',g_noise),(r'^glow',g_halation),(r'posterize',g_poster),(r'vignette',g_vignette),(r'blueprint',g_ruler),(r'comic-ink',g_bubble),(r'cross-hatch',g_hatch),(r'edge-outline',g_outline),(r'emboss',g_emboss),
 (r'^adjust',g_sliders),(r'lift-shadows',g_sliders),(r'matte-black',g_rect_matte if False else g_scan),
 (r'high-contrast-mono',g_contrast),(r'^silver$|silver-print',g_diamond),(r'ink-black',g_drop),
 (r'after-hours',g_moon),(r'bleach-bypass',g_contrast),(r'cool-blue',g_snow),(r'cyberpunk',g_city),(r'^film$',g_film),(r'indie',g_cloud),(r'^moody',g_moon),(r'^night$',g_moon),(r'noir',g_face),(r'sci-fi',g_hex),(r'teal-orange',g_tone),(r'wet-street',g_drop),(r'window-seat',g_doors),(r'moonlit',g_moon),(r'blockbuster',g_film),(r'desert',g_sun),(r'noir-blue',g_face),
 (r'contrast-pop',g_contrast),(r'^cool$',g_snow),(r'vibrance',g_palette),(r'^warm$',g_sun),
 (r'aquamarine',g_drop),(r'cloudless',g_cloud),(r'^fresh$',g_leaf),(r'golden-hour',g_sun),(r'linen',g_hatch),(r'soft-light',g_halation),(r'^vivid',g_palette),(r'walnut',g_cup),(r'whitewash',g_cloud),(r'clean-bright',g_sun),(r'crisp-pop',g_star),
 (r'classic-chrome',g_lens),(r'retro-70s',g_tape),(r'super-8',g_super8),(r'fuji-green',g_leaf),(r'tungsten',g_flame),
 (r'delicious',g_cup),(r'cafe-warm',g_cup),(r'fresh-bite',g_leaf),(r'sweet-treat',g_heart),
 (r'blush|rosy',g_heart),(r'luminous',g_gem),(r'natural',g_leaf),(r'golden-skin',g_face),(r'porcelain',g_gem),(r'soft-skin',g_face),
 (r'bronze',g_bronze),(r'falling-dust',g_noise),(r'instant-print',g_instant),(r'^mono$',g_contrast),(r'point-and-shoot',g_pointshoot),(r'^vhs$',g_tape),(r'vintage',g_tape),(r'cross-process',g_swap),(r'faded-print',g_instant),(r'gold-roll',g_film),(r'sepia',g_page),
 (r'^autumn',g_leaf),(r'landscape-pop',g_mountain),(r'^tropical',g_tropical),(r'alpine',g_mountain),(r'deep-forest',g_leaf),(r'misty',g_cloud),(r'winter-cool',g_snow),
 (r'city-lights',g_city),(r'mint-haze',g_cloud),(r'^neon',g_neon),(r'pink-fuzz',g_fuzz),(r'retro-cartoon',g_cartoon),(r'spooky',g_spooky),
 (r'^dreamy$',g_bokeh),(r'vaporwave',g_vapor),(r'cyber-pink',g_diamond),(r'pastel-dream',g_cloud),(r'sunset-haze',g_sun),
 (r'^dissolve$',g_fade),(r'fade-black',g_fade),(r'fade-white',g_fade),(r'blur-dissolve',g_rings),(r'film-burn',g_burn),(r'^mosaic$|pixel-dissolve|pixel-morph',g_mosaic),(r'burn-dissolve',g_burn),(r'dip-to-colour',g_dip),
 (r'^ripple$|ripple-cut',g_ripple),(r'mosaic-flip|checker-flip',g_checker),
 (r'glitch-transition|glitch-warp',g_glitch),(r'rgb-split-wipe',g_rgbflash),
 (r'flash-transition',g_bolt),(r'light-leak-flash',g_leak),(r'light-leak-transition',g_leak),
 (r'^doors',g_doors),(r'^push$',g_arrows),(r'^slide$',g_arrows),(r'bounce-push',g_whip),(r'slice-slide',g_slice),
 (r'^cube$',g_cube),(r'^spin$',g_spin),(r'^swirl$|swirl-cut',g_swirl),(r'flip-card',g_flip),
 (r'blinds',g_blinds),(r'clock-wipe',g_clock),(r'^iris',g_iris),(r'linear-wipe',g_split),(r'luma-wipe',g_luma),(r'shape-wipe',g_shape),(r'stripe-wipe',g_strobe),(r'wave-wipe',g_wave),(r'whip-pan',g_whip),
 (r'scale-out',g_tunnel),(r'zoom-blur-transition',g_zoomblur),(r'zoom-transition',g_magnify),
]
CATDEF={'Clean':g_pulse,'Space':g_echo,'Tone':g_sliders,'Voice':g_mic,'Basic':g_diamond,'Blur':g_rings,'Camera 3D':g_cube,'Color':g_palette,'Cutout':g_crop,'Distort':g_wave,'Film':g_film,'Flash':g_bolt,'Glitch':g_glitch,'Light':g_sun,'Retro':g_tape,'Shake':g_shake,'Split & Mirror':g_mirror,'Stylize':g_hex,'Adjust':g_sliders,'Black & White':g_contrast,'Cinematic':g_film,'Everyday':g_sun,'Food':g_cup,'Portrait':g_face,'Scenery':g_mountain,'Stylised':g_hex,'Vibe':g_bokeh,'Dissolve':g_mosaic,'Slide':g_arrows,'Spin':g_spin,'Wipe':g_split,'Zoom':g_magnify}
def pick(pid,cat):
    key=pid.replace('vexmotion.','').replace('vx-','vx-')
    for rx,fn in RULES:
        if re.search(rx,key) or re.search(rx,key.replace('vx-','')): return fn
    return CATDEF.get(cat,g_diamond)

def badge(g,kind):
    # a small mark in the top-left corner: what kind of thing it is
    if kind=='effect': star(g,11,11,7.5,4,0.4,True)
    elif kind=='filter': g.circ(11,11,6,w=2.4,red=True); g.circ(11,11,2.2,red=True)
    elif kind=='transition': g.poly([(5,5),(11,11),(5,17)],True); g.poly([(12,5),(18,11),(12,17)],True)
    else: g.rect(5,7,7.6,15,True); g.rect(9,4,11.6,18,True); g.rect(13,8,15.6,14,True)

def vgrad(top,bot,size=S):
    a=np.linspace(0,1,size)[:,None,None]; t=np.array(top,np.float32); b=np.array(bot,np.float32)
    return np.repeat((t+(b-t)*a),size,axis=1)
def render(pid,kind,cat):
    h=int(hashlib.sha1(pid.encode()).hexdigest(),16); v=(h%1000)/1000.0; v2=((h>>20)%1000)/1000.0
    g=G(); pick(pid,cat)(g,v)
    # slight per-package turn so no two icons share a pose
    rot=(v2-0.5)*12
    for name in ('si','re'): setattr(g,name,getattr(g,name).rotate(rot,resample=Image.BICUBIC,center=(S/2,S/2)))
    # glyph sits a little smaller than the tile
    for name in ('si','re'):
        im=getattr(g,name); box=Image.new('L',(S,S),0); small=im.resize((int(S*0.78),)*2,Image.LANCZOS); box.paste(small,(int(S*0.11),int(S*0.12))); setattr(g,name,box)
    g2=G(); badge(g2,kind)
    si=ImageChops.lighter(g.si,g2.si); re_=ImageChops.lighter(g.re,g2.re)
    # tile
    tile=Image.fromarray(vgrad((31,31,36),(10,10,12)).astype(np.uint8),'RGB').convert('RGBA')
    yy,xx=np.mgrid[0:S,0:S]/(S-1); glow=np.exp(-(((xx-.5)**2)+((yy-.75)**2))/0.06)
    arr=np.asarray(tile).astype(np.float32); arr[...,0]+=glow*74; arr[...,1]+=glow*6; arr[...,2]+=glow*14; tile=Image.fromarray(np.clip(arr,0,255).astype(np.uint8),'RGBA')
    # shadow
    sh=ImageChops.lighter(si,re_).filter(ImageFilter.GaussianBlur(S*0.012)); sh=ImageChops.offset(sh,int(S*0.012),int(S*0.02))
    shadow=Image.new('RGBA',(S,S),(0,0,0,255)); shadow.putalpha(sh.point(lambda p:int(p*0.6))); tile.alpha_composite(shadow)
    def fill(mask,top,mid,bot):
        a=np.linspace(0,1,S)[:,None,None]
        top,mid,bot=[np.array(c,np.float32) for c in (top,mid,bot)]
        col=np.where(a<0.45,top+(mid-top)*(a/0.45),mid+(bot-mid)*((a-0.45)/0.55)); col=np.repeat(col,S,axis=1)
        im=Image.fromarray(col.astype(np.uint8),'RGB').convert('RGBA'); im.putalpha(mask); return im
    tile.alpha_composite(fill(si,(250,251,255),(196,200,210),(110,114,126)))
    tile.alpha_composite(fill(re_,(255,70,86),(229,30,43),(120,6,24)))
    # top-edge highlight
    for m in (si,re_):
        hi=ImageChops.subtract(m,ImageChops.offset(m,0,int(S*0.012))); hl=Image.new('RGBA',(S,S),(255,255,255,255)); hl.putalpha(hi.point(lambda p:int(p*0.55))); tile.alpha_composite(hl)
    # frame and rounded corners
    mask=Image.new('L',(S*2,S*2),0); ImageDraw.Draw(mask).rounded_rectangle((0,0,S*2-1,S*2-1),radius=int(S*2*0.22),fill=255); mask=mask.resize((S,S),Image.LANCZOS)
    ring=Image.new('L',(S*2,S*2),0); ImageDraw.Draw(ring).rounded_rectangle((3,3,S*2-4,S*2-4),radius=int(S*2*0.22),outline=255,width=6); ring=ring.resize((S,S),Image.LANCZOS)
    edge=Image.new('RGBA',(S,S),(255,255,255,255)); edge.putalpha(ring.point(lambda p:int(p*0.16))); tile.alpha_composite(edge)
    tile.putalpha(ImageChops.multiply(tile.getchannel('A'),mask))
    return tile.resize((128,128),Image.LANCZOS)

def slug(pid): return 'pkg_'+re.sub(r'[^a-z0-9]+','_',pid.lower()).strip('_')
if __name__=='__main__':
    os.makedirs(OUT,exist_ok=True); rows=[]
    for f in sorted(glob.glob(PK+'/*/effect.toml')):
        d=tomllib.load(open(f,'rb'))['effect']; rows.append((d['id'],d['kind'],d['category']))
    seen={}
    for pid,kind,cat in rows:
        im=render(pid,kind,cat); p=f'{OUT}/{slug(pid)}.webp'; im.save(p,quality=88,method=6)
        hsh=hashlib.md5(im.tobytes()).hexdigest(); seen.setdefault(hsh,[]).append(pid)
    print(len(rows),'icons;', 'duplicates:',[v for v in seen.values() if len(v)>1])
    print(sum(os.path.getsize(f'{OUT}/{slug(p)}.webp') for p,_,_ in rows)//1024,'KB')
    # contact sheet (every 3rd) for a look
    import random
    pick_rows=rows[::3][:80]; cols=10; sh=Image.new('RGB',(cols*132,((len(pick_rows)+cols-1)//cols)*132),(20,20,22))
    for i,(pid,_,_) in enumerate(pick_rows):
        im=Image.open(f'{OUT}/{slug(pid)}.webp').convert('RGBA'); sh.paste(im,((i%cols)*132+2,(i//cols)*132+2),im)
    sh.save('/tmp/package_icons_sheet.png'); print('sheet',len(pick_rows))
