"""Draws the AlarmSets launcher icon once and writes: vector foreground, legacy mipmaps, Play 512 PNG.
Shapes live in the 1024 px space of the reference image; SCALE fits them in the 66 dp safe circle.
Usage: python tools/make_icon.py app/src/main/res <play-icon-512.png>"""
import math, sys
from PIL import Image, ImageDraw

RES = sys.argv[1]          # app/src/main/res
PLAY = sys.argv[2]         # output path of the 512 px Play icon
SCALE = 0.088              # 1024-px units -> dp; content corner reaches ~33 dp from center
BG, TOGGLE, SAGE, MID, DARK, DEEP, AMBER = "#F7F5F1", "#1C1C1E", "#A6C49F", "#7A9E72", "#466B41", "#2F4A2B", "#E9A961"

CLOCK = (512, 403)
shapes = [  # (kind, color, params)
    ("ring", DARK, (*CLOCK, 134, 24)),
    ("rrect", DARK, (502, 232, 522, 262, 0)), ("rrect", DARK, (486, 218, 538, 238, 8)),
    ("line", DARK, (440, 522, 410, 553, 22)), ("line", DARK, (584, 522, 614, 553, 22)),
    ("line", DARK, (*CLOCK, 450, 367, 18)), ("line", DARK, (*CLOCK, 578, 337, 18)),
    ("disc", AMBER, (*CLOCK, 20)),
]
for cx in (415, 609):  # bells: half discs facing away from the clock center
    d = math.atan2(282 - CLOCK[1], cx - CLOCK[0])
    shapes += [("bell", DARK, (cx, 282, 50, d)),
               ("disc", DARK, (cx + 58 * math.cos(d), 282 + 58 * math.sin(d), 11))]
cards = [(557, DEEP, DARK, "on"), (646, DARK, MID, "off"), (734, MID, SAGE, "empty")]  # darkest next to the clock
for y, fill, bar, toggle in cards:
    cy = y + 36
    shapes += [("rrect", fill, (273, y, 750, y + 72, 18)), ("rrect", bar, (303, cy - 12, 525, cy + 12, 12))]
    if toggle == "empty":
        shapes.append(("rstroke", TOGGLE, (641, cy - 18, 721, cy + 18, 18, 6)))
    else:
        shapes.append(("rrect", TOGGLE, (638, cy - 21, 724, cy + 21, 21)))
        shapes.append(("disc", AMBER if toggle == "on" else SAGE, (703 if toggle == "on" else 659, cy, 14)))


def f(v): return f"{v:.1f}".rstrip("0").rstrip(".")


def rrect_path(x0, y0, x1, y1, r):
    if r == 0: return f"M{f(x0)},{f(y0)}H{f(x1)}V{f(y1)}H{f(x0)}Z"
    return (f"M{f(x0+r)},{f(y0)}H{f(x1-r)}A{f(r)},{f(r)} 0 0 1 {f(x1)},{f(y0+r)}V{f(y1-r)}"
            f"A{f(r)},{f(r)} 0 0 1 {f(x1-r)},{f(y1)}H{f(x0+r)}A{f(r)},{f(r)} 0 0 1 {f(x0)},{f(y1-r)}"
            f"V{f(y0+r)}A{f(r)},{f(r)} 0 0 1 {f(x0+r)},{f(y0)}Z")


def circle_path(cx, cy, r):
    return f"M{f(cx-r)},{f(cy)}a{f(r)},{f(r)} 0 1 0 {f(2*r)},0a{f(r)},{f(r)} 0 1 0 {f(-2*r)},0Z"


def xml_path(kind, color, p):
    if kind == "ring":
        return f'<path android:pathData="{circle_path(*p[:3])}" android:strokeColor="{color}" android:strokeWidth="{p[3]}"/>'
    if kind == "line":
        return (f'<path android:pathData="M{f(p[0])},{f(p[1])}L{f(p[2])},{f(p[3])}" android:strokeColor="{color}" '
                f'android:strokeWidth="{p[4]}" android:strokeLineCap="round"/>')
    if kind == "rstroke":
        return f'<path android:pathData="{rrect_path(*p[:5])}" android:strokeColor="{color}" android:strokeWidth="{p[5]}"/>'
    if kind == "rrect": d = rrect_path(*p)
    elif kind == "disc": d = circle_path(*p)
    else:  # bell
        cx, cy, r, a = p
        x0, y0 = cx + r * math.cos(a - math.pi / 2), cy + r * math.sin(a - math.pi / 2)
        x1, y1 = cx + r * math.cos(a + math.pi / 2), cy + r * math.sin(a + math.pi / 2)
        d = f"M{f(x0)},{f(y0)}A{r},{r} 0 0 1 {f(x1)},{f(y1)}Z"
    return f'<path android:pathData="{d}" android:fillColor="{color}"/>'


def write_foreground():
    paths = "\n        ".join(xml_path(*s) for s in shapes)
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Clock over three alarm cards. Also the monochrome layer: the launcher only uses its alpha -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <group android:pivotX="512" android:pivotY="512" android:scaleX="{SCALE}" android:scaleY="{SCALE}"
        android:translateX="-458" android:translateY="-458">
        {paths}
    </group>
</vector>
'''
    open(f"{RES}/drawable/ic_launcher_foreground.xml", "w", newline="\n").write(xml)


def render(size, mask):
    """The visible 72 dp of the adaptive icon, as a PNG of `size` px, masked to 'square'/'round'/None."""
    ss = 4; n = size * ss
    k = n / 72 * SCALE                       # 1024-px unit -> output px
    t = lambda x: (x - 512) * k + n / 2
    im = Image.new("RGBA", (n, n), BG); dr = ImageDraw.Draw(im)
    for kind, c, p in shapes:
        if kind == "ring":
            cx, cy, r, w = p; R = r + w / 2
            dr.ellipse([t(cx - R), t(cy - R), t(cx + R), t(cy + R)], outline=c, width=round(w * k))
        elif kind == "disc":
            cx, cy, r = p; dr.ellipse([t(cx - r), t(cy - r), t(cx + r), t(cy + r)], fill=c)
        elif kind == "line":
            x0, y0, x1, y1, w = p; h = w / 2
            dr.line([t(x0), t(y0), t(x1), t(y1)], fill=c, width=round(w * k))
            for x, y in ((x0, y0), (x1, y1)): dr.ellipse([t(x - h), t(y - h), t(x + h), t(y + h)], fill=c)
        elif kind == "rrect":
            x0, y0, x1, y1, r = p; dr.rounded_rectangle([t(x0), t(y0), t(x1), t(y1)], radius=r * k, fill=c)
        elif kind == "rstroke":
            x0, y0, x1, y1, r, w = p; h = w / 2
            dr.rounded_rectangle([t(x0 - h), t(y0 - h), t(x1 + h), t(y1 + h)], radius=(r + h) * k, outline=c, width=round(w * k))
        else:
            cx, cy, r, a = p
            pts = [(t(cx + r * math.cos(a + math.radians(d))), t(cy + r * math.sin(a + math.radians(d)))) for d in range(-90, 91, 3)]
            dr.polygon(pts, fill=c)
    if mask:
        m = Image.new("L", (n, n), 0); md = ImageDraw.Draw(m)
        if mask == "round": md.ellipse([0, 0, n - 1, n - 1], fill=255)
        else: md.rounded_rectangle([0, 0, n - 1, n - 1], radius=n * 0.18, fill=255)
        im.putalpha(m)
    return im.resize((size, size), Image.LANCZOS)


write_foreground()
for folder, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    render(px, "square").save(f"{RES}/mipmap-{folder}/ic_launcher.webp", lossless=True)
    render(px, "round").save(f"{RES}/mipmap-{folder}/ic_launcher_round.webp", lossless=True)
render(512, None).convert("RGB").save(PLAY)  # Play applies its own mask; no transparency allowed
print("ok")
