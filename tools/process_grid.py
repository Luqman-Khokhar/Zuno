#!/usr/bin/env python3
"""Build the scroll animation strips (256x256 cells, feet on y=223) from 4x2 GPT grid sheets.
Usage: process_grid.py SRC_DIR OUT_DIR
Keeps the character and its stars, drops motion marks and specks. Never touches originals."""
import sys, json
from PIL import Image, ImageFilter

CELL, BASE = 256, 223
SIT_H = 168        # sitting height of the watching sheet; other phone sheets are matched to its body size
DIZZY_SCALE = 0.52  # shared by the dizzy sheets so standing and lying stay the same size
BODY = (203, 172, 253)
# (sheet, frame): box inside the frame to paint white before cutting, for generator artefacts
ERASE = {("d", 1): (172, 102, 215, 154)}

SRC = {
    "s1": "Chibi Alien Phone Animation Sheet-1.png",
    "s3": "Purple Alien Phone Animation Sheet-3.png",
    "s8": "Purple Alien Phone-Watching Animation Sheet-8.png",
    "d": "ZUNO_dizzy_spin.png", "f": "ZUNO_fall.png", "k": "ZUNO_knocked_out.png", "g": "ZUNO_get_up.png",
}
# name: (ms per frame, [(sheet, frame 1-8, mirrored)])
def seq(s, *n): return [(s, i, False) for i in n]
ANIMS = {
    "scroll_watch": (160, seq("s1", 1, 2, 3, 4, 5, 6, 7, 8)),
    "scroll_up": (150, seq("s3", 1, 2, 3, 4)),
    "scroll_down": (160, seq("s8", 3, 4, 6)),
    "scroll_peek": (300, seq("s3", 4, 5, 6)),
    "scroll_spin": (100, seq("d", 1, 2, 3, 4) + [("d", 3, True), ("d", 2, True)]),
    "scroll_fall": (110, seq("d", 6, 7, 8) + seq("f", 5, 6) + seq("k", 1)),
    "scroll_ko": (220, seq("k", 1, 2, 4, 5, 6)),
    "scroll_getup": (180, seq("k", 7, 8) + seq("g", 5, 6, 7, 8)),
}

def cut_bg(im):
    im = im.convert("RGBA"); w, h = im.size
    px = im.load(); seen = bytearray(w * h); stack = []
    for x in range(w): stack += [(x, 0), (x, h - 1)]
    for y in range(h): stack += [(0, y), (w - 1, y)]
    while stack:
        x, y = stack.pop()
        if x < 0 or y < 0 or x >= w or y >= h or seen[y * w + x]: continue
        if min(px[x, y][:3]) < 232: continue
        seen[y * w + x] = 1; stack += [(x+1,y),(x-1,y),(x,y+1),(x,y-1)]
    a = Image.new("L", (w, h), 255); ap = a.load()
    for y in range(h):
        for x in range(w):
            if seen[y * w + x]: ap[x, y] = 0
    near = a.filter(ImageFilter.MinFilter(3)).load(); lum = im.convert("L").load()
    for y in range(h):
        for x in range(w):
            if ap[x, y] and not near[x, y] and lum[x, y] > 205: ap[x, y] = 0
    im.putalpha(a); return im

def components(im):
    w, h = im.size; a = im.getchannel("A").load(); seen = bytearray(w * h); out = []
    for sy in range(h):
        for sx in range(w):
            if seen[sy * w + sx] or a[sx, sy] < 40: continue
            seen[sy * w + sx] = 1; stack = [(sx, sy)]; pts = []
            while stack:
                x, y = stack.pop(); pts.append((x, y))
                for nx, ny in ((x+1,y),(x-1,y),(x,y+1),(x,y-1),(x+1,y+1),(x-1,y-1),(x+1,y-1),(x-1,y+1)):
                    if 0 <= nx < w and 0 <= ny < h and not seen[ny * w + nx] and a[nx, ny] >= 40:
                        seen[ny * w + nx] = 1; stack.append((nx, ny))
            out.append(pts)
    return sorted(out, key=len, reverse=True)

def is_star(px, pts):
    yellow = sum(1 for p in pts if px[p][0] > 220 and px[p][1] > 170 and px[p][2] < 190)
    return len(pts) > 120 and yellow > 0.5 * len(pts)

def fill_smudges(im):
    """The dizzy sheets have pale lavender patches inside the body; paint them body colour."""
    px = im.load(); w, h = im.size
    for y in range(h):
        for x in range(w):
            r, gr, b, a = px[x, y]
            if a and b > 232 and 190 < r < 246 and 180 < gr < 232 and b - gr > 18: px[x, y] = BODY + (a,)

def even_colour(im):
    """Pull the mottled body purple of every sheet towards one flat colour."""
    px = im.load(); w, h = im.size
    def purple(p): return p[3] > 0 and p[2] > 225 and 130 < p[0] < 232 and 105 < p[1] < 212 and p[0] - p[1] > 15
    sample = [px[x, y] for y in range(0, h, 2) for x in range(0, w, 2) if purple(px[x, y])]
    if not sample: return
    med = [sorted(s[i] for s in sample)[len(sample) // 2] for i in range(3)]
    for y in range(h):
        for x in range(w):
            p = px[x, y]
            if not purple(p): continue
            d = max(abs(p[i] - med[i]) for i in range(3))
            k = 1.0 if d < 28 else max(0.0, (55 - d) / 27)
            px[x, y] = tuple(round(p[i] + (BODY[i] - p[i]) * k) for i in range(3)) + (p[3],)

cache = {}
def cell_of(src_dir, sheet, n):
    """Returns (cleaned crop, main body bbox, main body centre x) for frame n of a 4x2 grid."""
    if (sheet, n) not in cache:
        im = Image.open(src_dir + "/" + SRC[sheet]).convert("RGB")
        cw, ch = im.width // 4, im.height // 2
        c, r = (n - 1) % 4, (n - 1) // 4
        raw = im.crop((c * cw, r * ch, (c + 1) * cw, (r + 1) * ch))
        if (sheet, n) in ERASE: raw.paste((255, 255, 255), ERASE[(sheet, n)])
        f = cut_bg(raw)
        px = f.load(); comps = components(f); main = comps[0]
        keep = [main] + ([s for s in comps[1:] if is_star(px, s)] if sheet in "dfkg" else [])
        clean = Image.new("RGBA", f.size, (0, 0, 0, 0)); cp = clean.load()
        for pts in keep:
            for p in pts: cp[p] = px[p]
        even_colour(clean)
        if sheet in "dfkg": fill_smudges(clean)
        xs = [p[0] for p in main]; ys = [p[1] for p in main]
        cache[(sheet, n)] = (clean, (min(xs), min(ys), max(xs) + 1, max(ys) + 1), sum(xs) / len(xs))
    return cache[(sheet, n)]

def build(src_dir, out_dir, name, ms, frames):
    strip = Image.new("RGBA", (CELL * len(frames), CELL), (0, 0, 0, 0)); meta = []
    for i, (s, n, mirrored) in enumerate(frames):
        im, body, cx = cell_of(src_dir, s, n)
        if s in "dfkg": k = DIZZY_SCALE
        else:
            base = cell_of(src_dir, "s1", 1)[1]; ref = cell_of(src_dir, s, 1)[1]
            wr = (base[2] - base[0]) / (ref[2] - ref[0]); hr = (base[3] - base[1]) / (ref[3] - ref[1])
            k = SIT_H / (base[3] - base[1]) * (wr * hr) ** 0.5
        if mirrored:
            im = im.transpose(Image.FLIP_LEFT_RIGHT); cx = im.width - 1 - cx
        big = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
        cell = Image.new("RGBA", (CELL, CELL), (0, 0, 0, 0))
        ox, oy = round(CELL / 2 - cx * k), round(BASE - body[3] * k)
        cell.paste(big, (ox, oy), big)
        bb = big.getchannel("A").getbbox()
        if bb[0] + ox < 0 or bb[2] + ox > CELL or bb[1] + oy < 0: print("  clipped:", name, i, (bb[0] + ox, bb[1] + oy, bb[2] + ox))
        strip.paste(cell, (i * CELL, 0))
        meta.append({"index": i, "x": i * CELL, "y": 0, "w": CELL, "h": CELL, "durationMs": ms})
    strip.save(out_dir + "/" + name + ".png", optimize=True)
    json.dump({"image": name + ".png", "frameWidth": CELL, "frameHeight": CELL, "frameCount": len(meta),
               "facing": "right", "fps": round(1000 / ms, 1), "frames": meta}, open(out_dir + "/" + name + ".json", "w"), indent=2)
    print(name, len(meta), "frames")
    return strip

if __name__ == "__main__":
    for name, (ms, frames) in ANIMS.items():
        build(sys.argv[1], sys.argv[2], name, ms, frames)
