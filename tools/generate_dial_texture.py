from pathlib import Path
import math, random
from PIL import Image, ImageDraw, ImageFilter

S=900
random.seed(42)
im=Image.new("RGB",(S,S),(2,3,5))
p=im.load()
cx=cy=450

# Graphite/carbon fibre instrument face
for y in range(S):
    for x in range(S):
        r=math.hypot(x-cx,y-cy)
        if r<447:
            glow=max(0,1-r/520)
            n=random.randrange(-2,3)
            v=int(5+7*glow+n)
            p[x,y]=(max(0,v-1),max(0,v),max(0,v+2))
d=ImageDraw.Draw(im,"RGBA")

# Fine carbon weave, kept subtle under the display
for y in range(100,810,14):
    for x in range(100,810,14):
        if (x-cx)**2+(y-cy)**2<365**2:
            d.line((x,y,x+8,y+8),fill=(110,120,135,24),width=2)
            d.line((x+8,y,x,y+8),fill=(0,0,0,90),width=2)

# Machined outer bezel and concentric grooves
for r,w,c in [(444,9,(145,151,163,255)),(435,5,(15,18,24,255)),(428,3,(80,87,99,255)),(416,3,(4,5,8,255)),(407,2,(100,106,118,180)),(398,3,(5,6,9,255))]:
    d.ellipse((cx-r,cy-r,cx+r,cy+r),outline=c,width=w)
for a in range(360):
    q=math.radians(a)
    r1,r2=411,424
    col=(170,178,190,70) if a%4==0 else (80,87,100,28)
    d.line((cx+math.cos(q)*r1,cy+math.sin(q)*r1,cx+math.cos(q)*r2,cy+math.sin(q)*r2),fill=col,width=1)

# Main red illuminated perimeter arcs
for inset,width,alpha in [(0,10,230),(13,3,180)]:
    d.arc((35+inset,35+inset,865-inset,865-inset),205,335,fill=(236,18,34,alpha),width=width)
    d.arc((35+inset,35+inset,865-inset,865-inset),25,155,fill=(236,18,34,alpha),width=width)

# Raised rectangular hour indices around the outer rim
for a in range(0,360,30):
    q=math.radians(a-90)
    x=cx+math.cos(q)*378
    y=cy+math.sin(q)*378
    major=(a%90==0)
    ww,hh=(25,62) if major else (12,34)
    if major:
        d.rounded_rectangle((x-ww/2-9,y-hh/2-10,x+ww/2+9,y+hh/2+10),radius=6,fill=(0,0,0,255),outline=(65,71,82,255),width=4)
        d.rounded_rectangle((x-ww/2,y-hh/2,x+ww/2,y+hh/2),radius=3,fill=(210,216,226,255),outline=(255,255,255,255),width=3)
        d.rectangle((x-ww/2+5,y-hh/2+7,x+ww/2-5,y+hh/2-7),outline=(55,62,74,255),width=2)
    else:
        d.line((x-math.cos(q)*hh/2,y-math.sin(q)*hh/2,x+math.cos(q)*hh/2,y+math.sin(q)*hh/2),fill=(150,157,170,235),width=5)

# Upper instrument pods: weather left, clear right (step counter intentionally removed)
for box in [(95,125,350,300),(550,125,805,300)]:
    d.ellipse(box,fill=(1,2,4,245),outline=(95,103,117,255),width=7)
    d.ellipse((box[0]+9,box[1]+9,box[2]-9,box[3]-9),outline=(20,24,32,255),width=5)
    d.arc((box[0]+3,box[1]+3,box[2]-3,box[3]-3),190,350,fill=(235,18,34,255),width=8)

# Opel emblem at top centre
d.ellipse((383,115,517,249),fill=(4,5,8,255),outline=(174,181,193,255),width=9)
d.ellipse((393,125,507,239),outline=(40,45,55,255),width=4)
d.line([(390,180),(510,180)],fill=(194,201,212,255),width=13)
d.polygon([(414,164),(479,164),(450,185),(485,185),(428,207),(449,184),(412,184)],fill=(218,224,232,255))
d.line([(414,164),(479,164),(450,185),(485,185)],fill=(255,255,255,255),width=3)

# Deep sculpted left and right gauge wells
for x in (150,750):
    box=(x-130,285,x+130,650)
    d.rounded_rectangle(box,radius=122,fill=(1,2,4,255),outline=(116,124,138,255),width=8)
    d.rounded_rectangle((box[0]+12,box[1]+12,box[2]-12,box[3]-12),radius=112,outline=(25,30,39,255),width=8)
    d.arc((box[0]+5,box[1]+5,box[2]-5,box[3]-5),115,245,fill=(190,197,208,200),width=4)
    d.arc((box[0]-9,box[1]-9,box[2]+9,box[3]+9),115,245,fill=(235,20,37,255),width=9)
    # inner engraved graduations
    for i in range(17):
        a=math.radians(135+i*5.6)
        r1,r2=145,165
        d.line((x+math.cos(a)*r1,465+math.sin(a)*r1,x+math.cos(a)*r2,465+math.sin(a)*r2),fill=(164,172,185,220),width=5)

# Lower recessed digital display bay
d.rounded_rectangle((235,650,665,855),radius=28,fill=(1,2,4,255),outline=(34,39,49,255),width=8)
d.line((255,665,645,665),fill=(100,107,120,130),width=3)
d.arc((230,625,670,885),5,175,fill=(210,18,34,235),width=5)
d.arc((230,625,670,885),185,355,fill=(65,72,85,220),width=3)

# Central hub shadow / metallic pivot seat for live analog hands
d.ellipse((400,385,500,485),fill=(0,0,0,255),outline=(65,72,84,255),width=8)
d.ellipse((411,396,489,474),fill=(8,10,14,255),outline=(190,22,38,255),width=8)
d.ellipse((426,411,474,459),fill=(1,2,4,255),outline=(125,133,146,255),width=5)

# vignette
shade=Image.new("RGBA",(S,S),(0,0,0,0))
sp=shade.load()
for y in range(S):
    for x in range(S):
        r=math.hypot(x-cx,y-cy)
        if r<450: sp[x,y]=(0,0,0,int(min(95,(r/450)**5*95)))
im=Image.alpha_composite(im.convert("RGBA"),shade)
out=Path("watchface/src/main/res/drawable-nodpi/dial_texture.png")
out.parent.mkdir(parents=True,exist_ok=True)
im.convert("RGB").resize((450,450),Image.Resampling.LANCZOS).save(out,format="PNG",optimize=True)
print(f"Generated {out} ({out.stat().st_size} bytes)")
