from pathlib import Path
import math
import random
from PIL import Image, ImageDraw, ImageFilter

# 900px master artwork; downsampled to the WFF 450-unit canvas.
S = 900
CX = CY = S / 2
random.seed(23)
im = Image.new("RGB", (S, S), (3, 4, 6))
pix = im.load()

# Deep graphite face with restrained radial illumination and fine grain.
for y in range(S):
    for x in range(S):
        dx, dy = x - CX, y - CY
        r = math.hypot(dx, dy)
        if r <= 450:
            glow = max(0.0, 1.0 - r / 500.0)
            grain = random.randrange(-3, 4)
            v = int(9 + 9 * glow + grain)
            pix[x, y] = (max(0, v - 1), max(0, v), max(0, v + 3))

# Carbon-fibre weave, confined to the main dial field.
weave = Image.new("RGBA", (S, S), (0, 0, 0, 0))
wd = ImageDraw.Draw(weave)
for y in range(95, 810, 13):
    for x in range(95, 810, 13):
        if (x-CX)**2 + (y-CY)**2 < 355**2:
            wd.line((x, y, x+8, y+8), fill=(120, 132, 148, 24), width=2)
            wd.line((x+8, y, x, y+8), fill=(0, 0, 0, 78), width=2)
weave = weave.filter(ImageFilter.GaussianBlur(0.45))
im = Image.alpha_composite(im.convert("RGBA"), weave)

# Machined outer bezel: dark steel, bright chamfer and recessed grooves.
metal = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(metal)
for rad, width, color in [
    (444, 10, (112, 119, 132, 245)),
    (437, 4, (13, 15, 20, 255)),
    (429, 5, (72, 79, 92, 245)),
    (421, 3, (5, 6, 8, 255)),
    (408, 2, (48, 54, 64, 230)),
    (400, 3, (2, 3, 5, 255)),
]:
    d.ellipse((CX-rad, CY-rad, CX+rad, CY+rad), outline=color, width=width)

# Fine radial machining marks on the steel lip.
for a in range(360):
    ang = math.radians(a)
    r1, r2 = 412, 425
    c = (195, 202, 214, 65) if a % 5 == 0 else (105, 112, 124, 28)
    d.line((CX+math.cos(ang)*r1, CY+math.sin(ang)*r1,
            CX+math.cos(ang)*r2, CY+math.sin(ang)*r2), fill=c, width=1)

# Central clock bezel is aligned with the live analog clock (center x=225, y=193 in WFF coordinates).
DIAL_CX, DIAL_CY = 450, 386
for rad, width, color in [
    (258, 7, (118, 126, 140, 245)),
    (249, 4, (8, 10, 14, 255)),
    (239, 3, (65, 72, 84, 235)),
    (229, 2, (3, 4, 6, 255)),
]:
    d.ellipse((DIAL_CX-rad, DIAL_CY-rad, DIAL_CX+rad, DIAL_CY+rad), outline=color, width=width)

# Satin radial brushing inside the central clock bezel.
face = Image.new("RGBA", (S, S), (0, 0, 0, 0))
fp = face.load()
for y in range(max(0, DIAL_CY-228), min(S, DIAL_CY+229)):
    for x in range(max(0, DIAL_CX-228), min(S, DIAL_CX+229)):
        rr = math.hypot(x-DIAL_CX, y-DIAL_CY)
        if rr < 228:
            grain = random.randrange(-5, 6)
            shade = int(13 + 7*(1-rr/228) + grain)
            fp[x, y] = (shade+3, shade+4, shade+7, 115)
im = Image.alpha_composite(im, face)

# Twin semi-circular gauge housings; leave center transparent for live data.
for gx in (154, 746):
    box = (gx-92, 286, gx+92, 690)
    d.rounded_rectangle(box, radius=88, fill=(7, 9, 13, 235),
                        outline=(96, 104, 118, 235), width=5)
    d.rounded_rectangle((box[0]+8, box[1]+8, box[2]-8, box[3]-8),
                        radius=80, outline=(24, 28, 35, 255), width=5)
    # brushed highlights along the outer shoulders
    d.arc((gx-100, 278, gx+100, 698), 195, 345,
          fill=(140, 148, 160, 100), width=2)

# Red instrument accents, restrained and symmetric.
for a in (0, 90, 180, 270):
    ang = math.radians(a-90)
    d.line((CX+math.cos(ang)*430, CY+math.sin(ang)*430,
            CX+math.cos(ang)*416, CY+math.sin(ang)*416),
           fill=(214, 36, 53, 235), width=5)

# Subtle edge vignette.
v = Image.new("RGBA", (S, S), (0, 0, 0, 0))
vp = v.load()
for y in range(S):
    for x in range(S):
        r = math.hypot(x-CX, y-CY)
        if r < 450:
            alpha = int(min(82, (r/450)**5 * 82))
            vp[x, y] = (0, 0, 0, alpha)
im = Image.alpha_composite(im, metal)
im = Image.alpha_composite(im, v)

out = Path("watchface/src/main/res/drawable-nodpi/dial_texture.png")
out.parent.mkdir(parents=True, exist_ok=True)
im.convert("RGB").resize((450, 450), Image.Resampling.LANCZOS).save(
    out, format="PNG", optimize=True
)
print(f"Generated {out} ({out.stat().st_size} bytes)")
