import colorsys, math, json
from PIL import Image
def lin(c): return ((c+0.055)/1.055)**2.4 if c>0.04045 else c/12.92
def lum(rgb): r,g,b=[lin(x) for x in rgb]; return .2126*r+.7152*g+.0722*b
def contrast(a,b):
    la,lb=lum(a),lum(b); hi,lo=max(la,lb),min(la,lb); return (hi+.05)/(lo+.05)
def hsl(rgb):
    r,g,b=rgb; h,l,s=colorsys.rgb_to_hls(r,g,b); return h*360,s,l
def rgb_of(h,s,l): return colorsys.hls_to_rgb((h%360)/360,l,s)
def hexc(rgb): return "#%02X%02X%02X"%tuple(round(max(0,min(1,x))*255) for x in rgb)
def clamp(x,a,b): return max(a,min(b,x))
def extract(img, light_inversion=True):
    g = img.convert("RGB").resize((4,4), Image.BILINEAR)
    cells=[]   # (quadrant, h,s,l)
    for y in range(4):
        for x in range(4):
            p=tuple(v/255 for v in g.getpixel((x,y)))
            h,s,l=hsl(p); q=(y//2)*2+(x//2)   # 0 TL,1 TR,2 BL,3 BR
            cells.append((q,h,s,l))
    valid=[c for c in cells if not (c[2]<0.15 or c[3]<0.08 or c[3]>0.92)]
    if not valid:
        bg=[hex2rgb("#1C1C22"),hex2rgb("#0E0E12"),hex2rgb("#1C1C22"),hex2rgb("#0E0E12")]
        return dict(fallback=True,mode="dark",bg=[hexc(c) for c in bg],accent="#E4E4E7",fg="#FFFFFF")
    # per-quadrant representative: saturation-weighted circular mean of valid cells
    reps={}
    for q in range(4):
        cs=[c for c in valid if c[0]==q]
        if not cs: continue
        w=[c[2] for c in cs]; W=sum(w)
        x=sum(math.cos(math.radians(c[1]))*wi for c,wi in zip(cs,w))/W
        y=sum(math.sin(math.radians(c[1]))*wi for c,wi in zip(cs,w))/W
        h=math.degrees(math.atan2(y,x))%360
        reps[q]=(h,sum(c[2]*wi for c,wi in zip(cs,w))/W,sum(c[3]*wi for c,wi in zip(cs,w))/W)
    # fill empty quadrants from nearest valid quadrant (horizontal, vertical, diagonal)
    nb={0:[1,2,3],1:[0,3,2],2:[3,0,1],3:[2,1,0]}
    for q in range(4):
        if q not in reps:
            reps[q]=next(reps[n] for n in nb[q] if n in reps)
    # distinct: if two quadrants are near-identical, keep both slots (mesh needs 4 corners) but note count
    def near(a,b): 
        dh=min(abs(a[0]-b[0]),360-abs(a[0]-b[0])); return dh<10 and abs(a[1]-b[1])<.08 and abs(a[2]-b[2])<.08
    distinct=[]
    for q in range(4):
        if not any(near(reps[q],reps[d]) for d in distinct): distinct.append(q)
    avgL=sum(reps[q][2] for q in range(4))/4
    avgLum=sum(lum(rgb_of(*reps[q])) for q in range(4))/4
    light = light_inversion and avgL>0.55
    lo,hi=(0.82,0.92) if light else (0.16,0.34)
    bg=[]
    for q in range(4):
        h,s,l=reps[q]
        s2=clamp(s*1.25,0.30,0.85)
        l2=lo+(clamp(l,0.08,0.92)-0.08)/(0.92-0.08)*(hi-lo)   # compress, keep order
        bg.append(rgb_of(h,s2,l2))
    # accent: highest-saturation valid cell
    best=max(valid,key=lambda c:(round(c[2],3),-abs(c[3]-0.6)))
    ah,as_,al=best[1],clamp(best[2],0.55,0.95),clamp(best[3],0.55,0.72)
    acc=rgb_of(ah,as_,al)
    fg=(0x11/255,)*3 if light else (1,1,1)
    return dict(fallback=False,mode="light" if light else "dark",avgL=round(avgL,3),avgLum=round(avgLum,3),
                distinct=len(distinct),bg=bg,accent=acc,fg=fg,valid=len(valid),
                accent_hsl=(round(ah),round(as_,2),round(al,2)))
def hex2rgb(h): return tuple(int(h[i:i+2],16)/255 for i in (1,3,5))
if __name__=="__main__":
    atlas=Image.open("public/vayu-covers.png").convert("RGB"); W,H=atlas.size
    names=["warm/golden hills","blue/ocean dusk","rust/canyon","sage/misty lake"]
    for i,n in enumerate(names):
        box=((i%2)*W//2,(i//2)*H//2,(i%2+1)*W//2,(i//2+1)*H//2)
        r=extract(atlas.crop(box))
        print("==",n,"| valid cells",r["valid"],"| mode",r["mode"],"| avgL",r["avgL"],"| avgLum",r["avgLum"],"| distinct",r["distinct"])
        print("  bg  TL,TR,BL,BR:",[hexc(c) for c in r["bg"]],[tuple(round(v,2) for v in (hsl(c)[0],hsl(c)[1],hsl(c)[2])) for c in r["bg"]])
        print("  accent",hexc(r["accent"]),"hsl",r["accent_hsl"])
        scr=(10/255,10/255,12/255)
        fgc=r["fg"]
        worst_fg=min(contrast(fgc,c) for c in r["bg"])
        lightest=max(r["bg"],key=lum)
        sc=lambda c:[.65*a+.35*b for a,b in zip(c,scr)]
        print("  white-on-bg worst %.1f (no scrim) / %.1f (35%% scrim)"%(worst_fg,min(contrast(fgc,sc(c)) for c in r["bg"])))
        print("  accent vs lightest bg %.1f (no scrim) / %.1f (35%% scrim); accent text on-accent best %s"%(contrast(r["accent"],lightest),contrast(r["accent"],sc(lightest)),"#111" if contrast((.07,.07,.07),r["accent"])>contrast((1,1,1),r["accent"]) else "#FFF"))
    # synthetic tests
    for name,color in {"bright yellow":(1,.9,0),"pale pastel":(.9,.85,.95),"crimson":(.75,.1,.2),"violet":(.4,.2,.8)}.items():
        im=Image.new("RGB",(64,64),tuple(round(c*255) for c in color)); r=extract(im)
        print("synthetic",name,"->",r["mode"],[hexc(c) for c in r["bg"]][:1],hexc(r["accent"]))
    print("B&W:",extract(Image.linear_gradient("L").convert("RGB")))
    print("black:",extract(Image.new("RGB",(64,64),(0,0,0)))["bg"])