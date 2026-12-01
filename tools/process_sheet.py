#!/usr/bin/env python3
"""Slice a mood walk sheet into ZUNO walk_sheet format (256x256 cells, one row, feet on y=223).
Usage: process_sheet.py SRC OUT_PREFIX [--row N --rows N] [--flip] [--ms N] [--drop i,j]
Writes OUT_PREFIX.png + OUT_PREFIX.json. Never touches originals."""
import sys, json, argparse
from PIL import Image, ImageFilter, ImageDraw, ImageChops

CELL, BASE, TARGET_H = 256, 223, 186

def cut_bg(im):
    im = im.convert("RGBA"); w, h = im.size
    px = im.load(); seen = bytearray(w * h); stack = []
    def bg(p): return p[0] >= 226 and p[1] >= 226 and p[2] >= 226
    for x in range(w):
        for y in (0, h - 1): stack.append((x, y))
    for y in range(h):
        for x in (0, w - 1): stack.append((x, y))
    while stack:
        x, y = stack.pop()
        if x < 0 or y < 0 or x >= w or y >= h or seen[y * w + x]: continue
        if not bg(px[x, y]): continue
        seen[y * w + x] = 1; stack += [(x+1,y),(x-1,y),(x,y+1),(x,y-1)]
    a = Image.new("L", (w, h), 255); ap = a.load()
    for y in range(h):
        for x in range(w):
            if seen[y * w + x]: ap[x, y] = 0
    # kill pale halo: light pixels touching removed bg
    near = a.filter(ImageFilter.MinFilter(3))
    lum = im.convert("L")
    ap, np_, lp = a.load(), near.load(), lum.load()
    for y in range(h):
        for x in range(w):
            if ap[x, y] and not np_[x, y] and lp[x, y] > 200: ap[x, y] = 0
    im.putalpha(a); return im

def segs(profile, min_gap=1):
    out, s, gap = [], None, 0
    for i, v in enumerate(profile):
        if v > 0:
            if s is None: s = i
            gap = 0; e = i
        elif s is not None:
            gap += 1
            if gap >= min_gap: out.append((s, e)); s = None
    if s is not None: out.append((s, e))
    return out

def occupancy(alpha, axis):
    w, h = alpha.size
    r = alpha.resize((w, 1), Image.BOX) if axis == "cols" else alpha.resize((1, h), Image.BOX)
    return [r.getpixel((i, 0)) if axis == "cols" else r.getpixel((0, i)) for i in range(w if axis == "cols" else h)]

ap = argparse.ArgumentParser()
ap.add_argument("src"); ap.add_argument("out")
ap.add_argument("--row", type=int, default=0); ap.add_argument("--rows", type=int, default=1)
ap.add_argument("--flip", action="store_true"); ap.add_argument("--ms", type=int, default=55)
ap.add_argument("--drop", default=""); ap.add_argument("--frames", type=int, default=0)
a = ap.parse_args()

im = cut_bg(Image.open(a.src))
alpha = im.getchannel("A")
rs = segs(occupancy(alpha, "rows"), min_gap=6)
if a.rows > 1:
    assert len(rs) >= a.rows, ("row split failed", rs)
    # merge to a.rows bands by largest gaps
    while len(rs) > a.rows:
        gaps = [(rs[i+1][0]-rs[i][1], i) for i in range(len(rs)-1)]
        _, i = min(gaps); rs[i:i+2] = [(rs[i][0], rs[i+1][1])]
    y0, y1 = rs[a.row]
else:
    y0, y1 = rs[0][0], rs[-1][1]
band = im.crop((0, y0, im.width, y1 + 1)); bal = band.getchannel("A")
cs = segs(occupancy(bal, "cols"), min_gap=3)
if a.frames:
    while len(cs) > a.frames:
        gaps = [(cs[i+1][0]-cs[i][1], i) for i in range(len(cs)-1)]
        _, i = min(gaps); cs[i:i+2] = [(cs[i][0], cs[i+1][1])]
print("frames found:", len(cs))
crops = []
for (x0, x1) in cs:
    c = band.crop((x0, 0, x1 + 1, band.height)); bb = c.getchannel("A").getbbox(); c = c.crop(bb)
    if a.flip: c = c.transpose(Image.FLIP_LEFT_RIGHT)
    crops.append(c)
drop = {int(i) for i in a.drop.split(",") if i != ""}
crops = [c for i, c in enumerate(crops) if i not in drop]
scale = TARGET_H / max(c.height for c in crops)
sheet = Image.new("RGBA", (CELL * len(crops), CELL), (0, 0, 0, 0)); frames = []
for i, c in enumerate(crops):
    nw, nh = max(1, round(c.width * scale)), max(1, round(c.height * scale))
    c = c.resize((nw, nh), Image.LANCZOS)
    col = occupancy(c.getchannel("A"), "cols"); tot = sum(col) or 1
    cx = sum(i2 * v for i2, v in enumerate(col)) / tot   # alpha centroid
    ox = round(CELL / 2 - cx); oy = BASE - nh
    cell = Image.new("RGBA", (CELL, CELL), (0, 0, 0, 0)); cell.alpha_composite(c, (max(0, min(ox, CELL - nw)), max(0, oy)))
    sheet.alpha_composite(cell, (i * CELL, 0))
    frames.append({"index": i, "x": i * CELL, "y": 0, "w": CELL, "h": CELL, "durationMs": a.ms})
sheet.save(a.out + ".png")
json.dump({"image": a.out.split("/")[-1] + ".png", "frameWidth": CELL, "frameHeight": CELL, "frameCount": len(frames),
           "facing": "right", "fps": round(1000 / a.ms, 1), "loop": True, "frames": frames}, open(a.out + ".json", "w"), indent=2)
print("wrote", a.out, len(frames), "frames, scale", round(scale, 3))
