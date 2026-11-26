#!/usr/bin/env python3
"""
Regenerates every VoidClip asset that isn't code: textures, sounds, and data/asset JSON.

    python3 -m venv .venv && .venv/bin/pip install numpy soundfile
    .venv/bin/python tools/gen_assets.py

Everything is procedural and seeded, so re-running produces identical files.
soundfile is needed because Minecraft only positions *mono* Ogg Vorbis, and ffmpeg's
built-in Vorbis encoder only writes stereo.
"""
import json
import os
import struct
import sys
import zlib

import numpy as np
import soundfile as sf

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "voidclip")
DATA = os.path.join(ROOT, "data", "voidclip")
MC_DATA = os.path.join(ROOT, "data", "minecraft")
NS = "voidclip"
SR = 22050


def path(*p):
    full = os.path.join(*p)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def write_json(obj, *p):
    with open(path(*p), "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


# =============================================================================== textures

def write_png(img, *p):
    img = np.clip(img, 0, 255).astype(np.uint8)
    h, w, c = img.shape
    if c == 3:
        img = np.concatenate([img, np.full((h, w, 1), 255, np.uint8)], axis=2)
    raw = b"".join(b"\x00" + img[y].tobytes() for y in range(h))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    with open(path(*p), "wb") as f:
        f.write(png)


def rng(seed):
    return np.random.default_rng(seed)


def base(color, n=16, noise=6, seed=0, alpha=255):
    r = rng(seed)
    img = np.zeros((n, n, 4), float)
    img[..., :3] = color
    img[..., :3] += r.normal(0, noise, (n, n, 1))
    img[..., 3] = alpha
    return img


def blotch(img, center, radius, delta, seed):
    r = rng(seed)
    h, w, _ = img.shape
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sqrt((xx - center[0]) ** 2 + (yy - center[1]) ** 2) + r.normal(0, 0.6, (h, w))
    mask = np.clip(1 - d / radius, 0, 1)[..., None]
    img[..., :3] += mask * delta
    return img


# ------------------------------------------------------------------------------- texture helpers (2.0)
# Every helper wraps around the edges, so a wall of the same block reads as one surface, not a grid.

def fbm(n, seed, beta=2.0, lo=1):
    """Tileable 1/f^beta noise in [-1, 1]. Built in frequency space, so it wraps by construction."""
    r = rng(seed)
    spec = np.fft.fft2(r.normal(0, 1, (n, n)))
    fy = np.fft.fftfreq(n)[:, None] * n
    fx = np.fft.fftfreq(n)[None, :] * n
    f = np.sqrt(fx ** 2 + fy ** 2)
    filt = np.where(f >= lo, 1 / np.maximum(f, 1e-6) ** (beta / 2), 0)
    out = np.real(np.fft.ifft2(spec * filt))
    return out / (np.max(np.abs(out)) or 1)


def wrap_dist(n, cx, cy, sx=1.0, sy=1.0):
    yy, xx = np.mgrid[0:n, 0:n]
    dx = np.minimum(np.abs(xx - cx), n - np.abs(xx - cx)) / sx
    dy = np.minimum(np.abs(yy - cy), n - np.abs(yy - cy)) / sy
    return np.sqrt(dx ** 2 + dy ** 2)


def stain(img, seed, cx, cy, radius, tint=(-34, -38, -44), ring=1.6, sy=1.0):
    """A water stain: a soft brown pool with a darker tide mark where it dried. Wraps."""
    n = img.shape[0]
    d = wrap_dist(n, cx, cy, 1.0, sy) + fbm(n, seed, 1.6) * radius * 0.35
    inside = np.clip(1 - d / radius, 0, 1) ** 0.7
    edge = np.exp(-((d - radius * 0.92) / 0.9) ** 2) * ring
    img[..., :3] += (inside * 0.55 + edge * 0.45)[..., None] * np.array(tint, float)
    return img


def surface(color, seed, grain=4.0, mottle=6.0, beta=2.2, n=16):
    """Flat colour with fine grain and a slower mottle. The base of every wall, floor and ceiling."""
    img = np.zeros((n, n, 4), float)
    img[..., :3] = color
    img[..., :3] += (rng(seed).normal(0, grain, (n, n)))[..., None]
    img[..., :3] += (fbm(n, seed + 1, beta) * mottle)[..., None]
    img[..., 3] = 255
    return img


def pile(img, seed, strength=9.0, tint=(1.0, 0.95, 0.85)):
    """Carpet fibre: short diagonal tufts, each a little lighter on top than underneath."""
    n = img.shape[0]
    r = rng(seed)
    tuft = r.normal(0, 1, (n, n))
    tuft = (tuft + np.roll(np.roll(tuft, 1, 0), 1, 1) * 0.6) / 1.6
    img[..., :3] += (tuft * strength)[..., None] * np.array(tint)
    return img


def grout(img, step, color, width=1, offset=0, shade=None):
    """Tile joints every `step` pixels, plus an optional per-tile tone so no two tiles match."""
    n = img.shape[0]
    if shade is not None:
        r = rng(int(shade))
        tiles = r.normal(0, 4, (n // step + 1, n // step + 1))
        for ty in range(0, n, step):
            for tx in range(0, n, step):
                img[ty:ty + step, tx:tx + step, :3] += tiles[ty // step, tx // step]
    for i in range(offset, n, step):
        img[i:i + width, :, :3] = color
        img[:, i:i + width, :3] = color
    return img


def speckle(img, seed, density, colors):
    r = rng(seed)
    mask = r.random(img.shape[:2]) < density
    pick = r.integers(0, len(colors), img.shape[:2])
    for i, c in enumerate(colors):
        m = mask & (pick == i)
        img[m, :3] = np.array(c, float) + r.normal(0, 4, (m.sum(), 1))
    return img


def ceiling(seed, color=(222, 219, 200)):
    """Acoustic tile in a T-bar grid: pitted, slightly yellowed, the bar catching the light."""
    t = surface(color, seed, grain=2.5, mottle=4)
    r = rng(seed + 2)
    for _ in range(22):  # fissures
        x, y = r.integers(0, 16, 2)
        L = r.integers(1, 3)
        t[y, x:x + L, :3] -= r.uniform(18, 34)
    t[0, :, :3] = (236, 234, 226)
    t[:, 0, :3] = (236, 234, 226)
    t[1, 1:, :3] -= 16  # the bar's shadow on the tile
    t[1:, 1, :3] -= 12
    return t


def wallpaper0(seed, base=(196, 178, 90)):
    """Level 0. Narrow vertical stripes and a small repeating motif, too faded to read."""
    t = surface(base, seed, grain=2.0, mottle=5, beta=2.6)
    for x in range(16):
        if x % 4 == 0:
            t[:, x, :3] += (9, 8, 3)
        elif x % 4 == 2:
            t[:, x, :3] -= (7, 7, 4)
    for y in range(0, 16, 4):
        for x in (1, 3) if (y // 4) % 2 == 0 else (3, 1):
            t[y + 1, (x + 4 * (y // 8)) % 16, :3] -= (12, 11, 6)
            t[y + 2, (x + 8 + 4 * (y // 8)) % 16, :3] -= (12, 11, 6)
    t[..., :3] += (fbm(16, seed + 9, 1.4) * 3)[..., None]
    return t


def surface_textures(out):
    # Level 0: the yellow. Stripes you only notice after an hour.
    out["yellow_wallpaper"] = wallpaper0(1)

    t = surface((150, 130, 66), 3, grain=3, mottle=7)
    t = pile(t, 4, 10)
    t = stain(t, 5, 4, 5, 5, tint=(-34, -32, -20), ring=1.0)
    t = stain(t, 6, 12, 12, 4, tint=(-26, -26, -14), ring=0.8)
    out["wet_carpet"] = t

    out["ceiling_tile"] = ceiling(6)
    t = ceiling(7)
    t = stain(t, 8, 9, 9, 5.5, tint=(-40, -52, -70), ring=1.8)
    out["stained_ceiling_tile"] = t

    t = ceiling(9, (210, 210, 204))
    t[3:13, 3:13, :3] = (150, 152, 150)
    for y in range(4, 13, 2):
        t[y, 4:12, :3] = (40, 42, 44)  # slots. dark behind them. something moves air through them.
    t[3, 3:13, :3] += 30
    t[3:13, 3, :3] += 30
    out["ceiling_vent"] = t

    t = wallpaper0(10, base=(170, 150, 76))
    for x, L in ((2, 15), (7, 9), (11, 16), (14, 6)):  # drips running down from the ceiling
        for y in range(16):
            if (y - 0) < L:
                t[y, x, :3] -= (26 + (L - y), 28 + (L - y), 26)
    t = stain(t, 11, 8, 3, 6, tint=(-40, -40, -30), ring=1.3)
    t = speckle(t, 12, 0.03, [(52, 58, 34), (38, 40, 28)])  # mould
    out["stained_wallpaper"] = t

    t = surface((92, 80, 46), 13, grain=3, mottle=10)
    t = pile(t, 14, 9)
    t = stain(t, 15, 6, 10, 6, tint=(-38, -36, -22), ring=1.4)
    t = speckle(t, 16, 0.06, [(24, 26, 18), (40, 44, 26)])
    out["rotten_carpet"] = t

    def concrete(color, seed, cracks=2):
        c = surface(color, seed, grain=5, mottle=9, beta=1.8)
        c = speckle(c, seed + 1, 0.04, [tuple(np.array(color) - 30), tuple(np.array(color) + 14)])
        r = rng(seed + 2)
        for _ in range(cracks):
            x, y = r.uniform(0, 16, 2)
            a = r.uniform(0, np.pi * 2)
            for _ in range(int(r.integers(5, 11))):
                c[int(y) % 16, int(x) % 16, :3] -= 22
                a += r.normal(0, 0.5)
                x += np.cos(a)
                y += np.sin(a)
        return c

    out["backrooms_concrete"] = concrete((136, 134, 128), 20)
    out["dark_concrete"] = concrete((54, 52, 49), 21, 3)
    t = concrete((124, 122, 116), 22, 1)
    t[7:9, :, :3] = (176, 152, 58)
    t[7:9, :, :3] += rng(23).normal(0, 6, (2, 16, 1))
    out["warehouse_floor"] = t
    t = concrete((132, 130, 124), 24, 1)
    t[:, 6:10, :3] = (198, 168, 52)  # paint, scuffed by tyres that were never here
    t[:, 6:10, :3] += (fbm(16, 25, 1.2)[:, 6:10] * 14)[..., None]
    out["parking_line"] = t

    t = surface((90, 97, 101), 26, grain=2, mottle=5)
    t[:, 0, :3] -= 25
    t[0, :, :3] -= 25
    t[:, 15, :3] += 12
    t[15, :, :3] += 12
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t[y, x, :3] = (160, 165, 168)
        t[y + 1, x, :3] = (60, 64, 66)
    r = rng(27)
    for _ in range(4):  # scratches
        x, y = r.integers(3, 13, 2)
        t[y, x:x + int(r.integers(2, 5)), :3] += 16
    out["industrial_panel"] = t

    t = surface((236, 236, 230), 28, grain=1.5, mottle=3)
    t = grout(t, 4, (186, 184, 172), shade=29)
    out["ceramic_tile"] = t
    t = surface((160, 208, 222), 30, grain=2, mottle=4)
    t = grout(t, 2, (220, 232, 234), shade=31)
    out["pool_tile"] = t

    t = surface((112, 22, 30), 32, grain=2, mottle=6)
    t = pile(t, 33, 6)
    for y in range(16):
        for x in range(16):
            d = abs((x % 8) - 4) + abs((y % 8) - 4)
            if d == 3:
                t[y, x, :3] = (172, 134, 60)
            elif d == 0:
                t[y, x, :3] = (150, 112, 50)
    out["hotel_carpet"] = t

    t = surface((192, 172, 138), 34, grain=1.5, mottle=4)
    for y in range(16):
        for x in range(16):
            d = abs((x % 8) - 4) + abs(((y + 4) % 8) - 4)
            if d in (2, 3):
                t[y, x, :3] += 11
            if d == 0:
                t[y, x, :3] -= 10
    out["hotel_wallpaper"] = t

    t = surface((80, 88, 102), 35, grain=3, mottle=5)
    t = speckle(t, 36, 0.18, [(62, 68, 80), (104, 110, 122), (70, 86, 96)])
    out["office_carpet"] = t
    out["office_wall"] = surface((206, 205, 197), 37, grain=1.5, mottle=3, beta=1.2)

    t = np.zeros((16, 16, 4), float)
    t[..., 3] = 255
    for x in range(16):
        t[:, x, :3] = (196, 30, 34) if (x // 4) % 2 == 0 else (230, 224, 212)
    t[..., :3] += rng(38).normal(0, 4, (16, 16, 1))
    t[::2, :, :3] -= 6  # canvas weave
    t = stain(t, 39, 8, 14, 5, tint=(-30, -34, -40), ring=1.0)
    out["carnival_stripe"] = t

    out["substrate"] = surface((7, 7, 8), 40, grain=1.5, mottle=1.5)

    # 2.0 levels
    t = surface((172, 182, 150), 41, grain=1.5, mottle=5)  # level 13: sage, yellowed by cigarettes that were never smoked
    for x in range(0, 16, 4):
        t[:, x, :3] -= (14, 12, 12)
    for y in range(2, 16, 8):
        t[y, 2, :3] = (190, 120, 110)
        t[y + 4, 10, :3] = (190, 120, 110)
    t[..., :3] += (fbm(16, 42, 2.4) * 5)[..., None] * np.array([1, 1, 0.6])
    out["apartment_wallpaper"] = t

    t = surface((96, 54, 44), 43, grain=2, mottle=6)
    t = pile(t, 44, 8)
    t = speckle(t, 45, 0.08, [(70, 40, 34), (120, 76, 58)])
    out["apartment_carpet"] = t

    t = surface((222, 220, 210), 46, grain=1.5, mottle=3)
    t[0:8, 8:16, :3] = (168, 166, 158)
    t[8:16, 0:8, :3] = (168, 166, 158)
    t[..., :3] += (fbm(16, 47, 1.6) * 6)[..., None]
    r = rng(48)
    for _ in range(3):  # scuffs
        x, y = r.integers(0, 16, 2)
        t[y, x:x + 3, :3] -= 30
    out["linoleum"] = t

    out["hospital_wall"] = surface((186, 206, 186), 49, grain=1.5, mottle=4, beta=1.4)

    t = surface((150, 178, 204), 50, grain=1.5, mottle=5)  # level 18: night-blue, with stars that don't line up
    for (x, y) in ((3, 2), (11, 6), (6, 11), (14, 13)):
        t[y, x, :3] = (236, 228, 170)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            t[(y + dy) % 16, (x + dx) % 16, :3] = (208, 204, 170)
    t[8:10, 1:5, :3] = (220, 224, 230)  # a cloud
    t[7, 2:4, :3] = (220, 224, 230)
    out["nursery_wallpaper"] = t

    t = surface((40, 58, 120), 51, grain=2, mottle=6)
    t = pile(t, 52, 7)
    t = speckle(t, 53, 0.05, [(190, 50, 46), (220, 190, 60), (60, 150, 70)])
    out["playroom_carpet"] = t

    t = surface((176, 136, 88), 54, grain=2, mottle=5)
    for y in range(0, 16, 2):
        t[y, :, :3] -= 6  # corrugation
    t[:, 0, :3] -= 26
    t[0, :, :3] -= 26
    t[:, 6:10, :3] = (198, 168, 120)  # tape
    t[:, 6, :3] -= 10
    t = stain(t, 55, 12, 12, 3, tint=(-30, -30, -26), ring=0.8)
    out["cardboard_box"] = t

    t = surface((34, 46, 84), 56, grain=2, mottle=5)
    t = pile(t, 57, 6)
    for y in range(16):
        for x in range(16):
            if (x + 2 * y) % 8 == 0 and (x // 4 + y // 4) % 2 == 0:
                t[y, x, :3] = (62, 150, 158)
            elif (x - y) % 8 == 4 and (y % 4 == 1):
                t[y, x, :3] = (190, 120, 52)
    out["terminal_carpet"] = t

    t = surface((214, 200, 172), 58, grain=1.5, mottle=4)
    t = grout(t, 8, (168, 152, 126), shade=59)
    t[2:4, 2:6, :3] += 10  # the polish catches a light that isn't there
    t[10:12, 10:14, :3] += 10
    out["mall_tile"] = t

    out["waiting_room_wall"] = surface((200, 192, 170), 60, grain=1.5, mottle=3, beta=1.4)

    # Locker: a door with louvres and a latch.
    t = surface((96, 112, 124), 61, grain=2, mottle=4)
    t[:, 0, :3] -= 30
    t[:, 15, :3] -= 30
    for y in range(2, 6):
        t[y, 4:12, :3] = (36, 40, 46) if y % 2 == 0 else (120, 136, 150)
    t[9:12, 12:14, :3] = (170, 176, 180)
    t[14, 2:14, :3] -= 20
    out["locker_front"] = t
    out["locker_side"] = surface((90, 104, 116), 62, grain=2, mottle=4)

    t = surface((36, 64, 46), 63, grain=2, mottle=5)
    r = rng(64)
    for _ in range(5):  # erased writing
        y = int(r.integers(3, 12))
        x = int(r.integers(2, 8))
        t[y, x:x + int(r.integers(3, 7)), :3] += 22
    t[0, :, :3] = (110, 80, 48)
    t[15, :, :3] = (110, 80, 48)
    t[14, 3:6, :3] = (230, 230, 220)  # a stub of chalk
    out["chalkboard_front"] = t
    out["chalkboard_side"] = surface((110, 80, 48), 65, grain=3, mottle=5)

    # Fixtures: only the 2..14 square is ever seen.
    t = surface((226, 220, 200), 66, grain=1, mottle=2)
    t[2, 2:14, :3] -= 18
    t[2:14, 2, :3] -= 18
    for y0 in (4, 9):
        t[y0:y0 + 2, 6, :3] = (24, 22, 20)
        t[y0:y0 + 2, 9, :3] = (24, 22, 20)
        t[y0 + 2, 7:9, :3] = (40, 38, 34)
    t[7, 7:9, :3] = (150, 146, 130)  # the screw
    out["outlet"] = t

    t = surface((182, 182, 176), 67, grain=1.5, mottle=3)
    for y in range(3, 13):
        if y % 2 == 1:
            t[y, 3:13, :3] = (30, 30, 32)
    t[2, 2:14, :3] += 20
    t = stain(t, 68, 8, 12, 4, tint=(-30, -30, -26), ring=0.6)
    out["wall_vent"] = t

    t = np.zeros((16, 16, 4), float)
    t[..., 3] = 255
    t[..., :3] = (14, 70, 30)
    exit_letters = {
        "E": ["111", "100", "110", "100", "111"],
        "X": ["101", "101", "010", "101", "101"],
        "I": ["1", "1", "1", "1", "1"],
        "T": ["111", "010", "010", "010", "010"],
    }
    x0 = 2
    for ch in "EXIT":
        glyph = exit_letters[ch]
        for gy, row in enumerate(glyph):
            for gx, bit in enumerate(row):
                if bit == "1":
                    t[6 + gy, x0 + gx, :3] = (170, 255, 180)
        x0 += len(glyph[0]) + 1
    t[5, 1:15, :3] = (40, 120, 60)
    t[11, 1:15, :3] = (40, 120, 60)
    out["exit_sign"] = t

    # Fluorescent troffer: two tubes behind a prismatic diffuser.
    def troffer(tube, diffuser, frame=(200, 200, 194)):
        p = surface(frame, 69, grain=1, mottle=1)
        p[2:14, 2:14, :3] = diffuser
        for x in (5, 6, 9, 10):
            p[2:14, x, :3] = tube
        p[2:14, 2:14, :3] += ((np.indices((12, 12)).sum(0) % 2) * 6)[..., None]  # prism texture
        p[2, 2:14, :3] -= 18
        p[2:14, 2, :3] -= 18
        return p

    out["fluorescent_light"] = troffer((255, 255, 250), (238, 238, 226))
    out["fluorescent_light_off"] = troffer((128, 128, 122), (104, 104, 98))
    out["emergency_light"] = troffer((255, 70, 54), (220, 40, 32), frame=(60, 20, 18))
    out["emergency_light_off"] = troffer((70, 16, 14), (56, 14, 12), frame=(60, 20, 18))

    t = surface((112, 116, 118), 70, grain=2, mottle=3)
    for x in range(16):
        shade = 1.0 - abs(x - 6) / 14
        t[:, x, :3] *= 0.75 + 0.4 * shade
    t[3, :, :3] -= 20
    t[12, :, :3] -= 20
    t = stain(t, 71, 4, 8, 3, tint=(-10, -26, -40), ring=0.8)  # rust
    out["pipe_side"] = t
    t = surface((70, 72, 74), 72, grain=2, mottle=2)
    yy, xx = np.mgrid[0:16, 0:16]
    rr = np.sqrt((xx - 7.5) ** 2 + (yy - 7.5) ** 2)
    t[(rr > 4) & (rr < 7.5)] = (120, 124, 126, 255)
    out["pipe_end"] = t

    # Level Fun. Everything cheerful, slightly faded, slightly wrong.
    t = surface((52, 34, 96), 80, grain=2, mottle=6)
    t = pile(t, 81, 6)
    t = speckle(t, 82, 0.2, [(236, 70, 110), (250, 214, 60), (60, 200, 210), (120, 220, 90), (240, 240, 240)])
    out["party_carpet"] = t

    def party_paper(seed):
        p = surface((240, 216, 154), seed, grain=1.5, mottle=4)
        dots = [(2, 2, (236, 120, 150)), (10, 4, (110, 170, 230)), (6, 10, (140, 210, 120)), (13, 13, (240, 170, 70))]
        for x, y, c in dots:
            p[y:y + 2, x:x + 2, :3] = c
        p[..., :3] += (fbm(16, seed + 3, 2.0) * 4)[..., None]
        return p

    out["party_wallpaper"] = party_paper(83)
    # The way out looks like more wall. A seam, a little dirt where hands have been, a handle you only feel.
    t = party_paper(83)
    t[:, 0, :3] -= 12
    t[:, 15, :3] -= 12
    t[0, :, :3] -= 12
    out["party_exit_door_upper"] = t
    t = party_paper(83)
    t[:, 0, :3] -= 12
    t[:, 15, :3] -= 12
    t[1:3, 12:14, :3] -= 18
    t = stain(t, 84, 13, 3, 3, tint=(-20, -20, -24), ring=0.3)
    out["party_exit_door_lower"] = t

    for name, col in (("balloon_red", (200, 36, 46)), ("balloon_yellow", (236, 200, 40)), ("balloon_blue", (40, 90, 210))):
        b_ = np.zeros((16, 16, 4), float)
        b_[..., :3] = col
        b_[..., 3] = 255
        yy, xx = np.mgrid[0:16, 0:16]
        b_[..., :3] *= (1.1 - 0.35 * (np.sqrt((xx - 5) ** 2 + (yy - 5) ** 2) / 12))[..., None]
        b_[4:6, 4:6, :3] = np.minimum(255, np.array(col) + 90)  # the shine
        b_[13:16, 7:9, :3] = (230, 230, 230)  # string
        out[name] = b_

    t = np.zeros((16, 16, 4), float)
    t[0, :, :3] = (235, 235, 235)
    t[0, :, 3] = 255
    cols = [(236, 70, 110), (250, 214, 60), (60, 200, 210), (120, 220, 90)]
    for i in range(4):
        for y in range(1, 7):
            w = 4 - (y * 4) // 7
            x0 = i * 4 + 2 - w // 2
            t[y, x0:x0 + max(1, w), :3] = cols[i]
            t[y, x0:x0 + max(1, w), 3] = 255
    out["streamer"] = t

    t = np.zeros((16, 16, 4), float)
    yy, xx = np.mgrid[0:16, 0:16]
    disc = (xx - 7.5) ** 2 + (yy - 7.5) ** 2 < 4.6 ** 2
    t[disc] = (246, 214, 50, 255)
    t[5:8, 6, :3] = (20, 20, 20)
    t[5:8, 9, :3] = (20, 20, 20)
    for x in range(5, 11):
        y = 9 + int(round(1.6 * np.sin((x - 4.5) / 6 * np.pi)))
        t[y, x, :3] = (20, 20, 20)
    out["smiley_decal"] = t

    # Level Brick: smooth plastic, studs on top, inlets underneath. Lit from everywhere, so no texture
    # carries much shading of its own: just the studs.
    def plastic(col, seed):
        side = np.zeros((16, 16, 4), float)
        side[..., :3] = col
        side[..., 3] = 255
        side[..., :3] += rng(seed).normal(0, 1.2, (16, 16, 1))
        side[0, :, :3] += 10
        side[15, :, :3] -= 14
        top = side.copy()
        bottom = side.copy()
        yy, xx = np.mgrid[0:16, 0:16]
        for cy in (4, 12):
            for cx in (4, 12):
                d = np.sqrt((xx + 0.5 - cx) ** 2 + (yy + 0.5 - cy) ** 2)
                ring = d < 2.9
                top[ring, :3] += 8
                top[(d < 2.9) & (d > 1.9) & (xx + yy > cx + cy), :3] -= 26  # the stud's shadow side
                top[(d < 2.9) & (d > 1.9) & (xx + yy < cx + cy - 1), :3] += 22  # and its lit edge
                bottom[ring, :3] -= 30
                bottom[d < 1.6, :3] -= 15
        return top, side, bottom

    for i_, (name, col) in enumerate((("plastic_red", (196, 40, 28)), ("plastic_blue", (13, 105, 172)), ("plastic_yellow", (245, 205, 48)),
                      ("plastic_green", (40, 127, 71)), ("plastic_grey", (163, 162, 165)), ("plastic_white", (242, 243, 243)),
                      ("baseplate", (163, 162, 165)), ("spawn_pad", (99, 95, 98)))):
        top, side, bottom = plastic(col, 150 + i_)
        out[name + "_top"], out[name + "_side"], out[name + "_bottom"] = top, side, bottom
    # The spawn pad's decal: a ring, a dot. It means "here". Nobody is.
    t = out["spawn_pad_top"]
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.sqrt((xx - 7.5) ** 2 + (yy - 7.5) ** 2)
    t[(d > 4.5) & (d < 6.2), :3] = (236, 236, 236)
    t[d < 1.6, :3] = (236, 236, 236)
    sky = np.zeros((16, 16, 4), float)
    sky[..., :3] = (152, 198, 240)
    sky[..., 3] = 255
    out["sky_panel"] = sky


def textures_2_4(out):
    """2.4: the laundromat, the stairwells, the server farm, the theatre."""
    # Laundromat floor: small black and white checks, the white ones gone grey where people stand.
    t = surface((206, 204, 196), 240, grain=1.5, mottle=5)
    for y in range(16):
        for x in range(16):
            if (x // 4 + y // 4) % 2:
                t[y, x, :3] = t[y, x, :3] * 0.16 + 10
    t = grout(t, 4, (120, 118, 110), shade=241)
    t = stain(t, 242, 4, 11, 3, tint=(-24, -24, -18), ring=1.0)
    out["laundromat_tile"] = t

    # Washing machine: white enamel, a round porthole, a strip of dead buttons.
    t = surface((226, 226, 220), 243, grain=1.2, mottle=3)
    t[0:3, :, :3] = (196, 198, 196)
    t[1, 2:5, :3] = (60, 64, 66)
    t[1, 11:14, :3] = (40, 120, 60)
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.sqrt((xx - 7.5) ** 2 + (yy - 9.0) ** 2)
    t[(d < 5.6) & (d >= 4.4), :3] = (172, 176, 180)
    glass = d < 4.4
    t[glass, :3] = (24, 30, 36)
    t[glass & (yy > 9), :3] = (40, 58, 70)   # water, or something, sitting in the drum
    t[(d < 3.0) & (d > 2.4) & (xx < 7) & (yy < 8), :3] = (110, 120, 130)  # the shine on the glass
    t[15, :, :3] -= 30
    out["washing_machine_front"] = t
    out["washing_machine_side"] = surface((218, 218, 212), 244, grain=1.2, mottle=3)

    # Stairwell: painted cinder block, two-tone, the paint line at the same height on every wall.
    t = surface((168, 176, 160), 245, grain=3, mottle=4)
    for y in (3, 7, 11, 15):
        t[y, :, :3] -= 22
    for y in range(16):
        off = 0 if (y // 4) % 2 == 0 else 4
        for x in range(16):
            if (x + off) % 8 == 0:
                t[y, x, :3] -= 18
    t[0:2, :, :3] = (150, 150, 72)  # the safety stripe
    out["stairwell_wall"] = t

    # Raised floor: grey tiles, perforated, cold air coming up through them.
    t = surface((150, 154, 158), 246, grain=1.2, mottle=3)
    t = grout(t, 8, (96, 100, 106), shade=247)
    for y in range(2, 16, 3):
        for x in range(2, 16, 3):
            if x % 8 and y % 8:
                t[y, x, :3] = (70, 74, 80)
    out["raised_floor"] = t

    # Server rack: black, rows of tiny lights. Most of them green. Not all of them.
    t = base((22, 24, 28), noise=2, seed=248)
    t[:, 0, :3] = (60, 62, 66)
    t[:, 15, :3] = (60, 62, 66)
    r = rng(249)
    for y in range(1, 15, 2):
        t[y, 1:15, :3] = (34, 36, 42)
        t[y + 1 if y < 14 else y, 2:12, :3] = (14, 15, 18)  # vent slot
        for x in (12, 13):
            v = r.random()
            t[y, x, :3] = (60, 230, 110) if v < 0.7 else (240, 170, 40) if v < 0.9 else (230, 40, 40)
    out["server_rack_front"] = t
    out["server_rack_side"] = surface((38, 40, 46), 250, grain=1.2, mottle=3)

    # Theatre: red carpet with a tired gold pattern, red velvet in heavy folds, a screen showing nothing.
    t = surface((112, 22, 30), 251, grain=2, mottle=6)
    t = pile(t, 252, 7)
    for y in range(16):
        for x in range(16):
            if (abs((x % 8) - 4) + abs((y % 8) - 4)) == 3:
                t[y, x, :3] = (150, 116, 52)
    out["theatre_carpet"] = t

    t = surface((120, 18, 26), 253, grain=1.5, mottle=4)
    for x in range(16):
        t[:, x, :3] *= 0.72 + 0.28 * (0.5 + 0.5 * np.cos(x / 16 * 2 * np.pi * 3))
    out["velvet_curtain"] = t

    out["projector_screen"] = surface((236, 238, 244), 254, grain=0.8, mottle=2, beta=1.2)


def block_textures():
    out = {}
    surface_textures(out)
    textures_2_4(out)

    beige = (196, 186, 160)
    t = base(beige, noise=3, seed=24)
    t[3:12, 3:13, :3] = (14, 16, 15)
    t[4:6, 4:7, :3] = (34, 38, 36)
    t[13, 10:13, :3] = (60, 60, 54)
    out["dead_computer_front"] = t
    out["dead_computer_side"] = base(beige, noise=3, seed=25)
    out["dead_computer_top"] = base((186, 176, 150), noise=3, seed=26)

    t = base((32, 36, 34), noise=3, seed=27)
    t[2:10, 2:14, :3] = (6, 30, 12)
    r = rng(28)
    for y in range(3, 10, 2):
        n = r.integers(3, 11)
        t[y, 3:3 + n, :3] = (60, 220, 100)
    for x in range(3, 13, 3):
        t[12, x, :3] = (200, 40, 30) if x % 2 else (220, 190, 40)
    out["console_front"] = t
    out["console_side"] = base((32, 36, 34), noise=3, seed=29)

    def door(color, seed, upper, decor=None):
        d = base(color, noise=4, seed=seed)
        d[:, 0, :3] -= 30
        d[:, 15, :3] -= 30
        if upper:
            d[0, :, :3] -= 30
            d[3:8, 3:13, :3] -= 18
        else:
            d[15, :, :3] -= 30
            d[2:13, 3:13, :3] -= 18
        if decor:
            decor(d)
        return d

    def hotel_upper(d):
        d[10:12, 6:10, :3] = (200, 168, 70)  # number plate. all the same number.
        d[6, 7:9, :3] = (30, 30, 30)

    def hotel_lower(d):
        d[0, 12:14, :3] = (200, 168, 70)  # handle

    out["hotel_door_upper"] = door((96, 58, 34), 30, True, hotel_upper)
    out["hotel_door_lower"] = door((96, 58, 34), 31, False, hotel_lower)

    exit_letters = {  # 3x5 pixel font
        "E": ["111", "100", "110", "100", "111"],
        "X": ["101", "101", "010", "101", "101"],
        "I": ["111", "010", "010", "010", "111"],
        "T": ["111", "010", "010", "010", "010"],
    }

    def exit_upper(d):
        d[1:8, 0:16, :3] = (10, 60, 22)
        x0 = 1
        for ch in "EXIT":
            glyph = exit_letters[ch]
            for gy, row in enumerate(glyph):
                for gx, bit in enumerate(row):
                    if bit == "1":
                        d[2 + gy, x0 + gx, :3] = (120, 255, 140)
            x0 += 4 if ch != "I" else 3
        d[11:13, 2:14, :3] = (190, 190, 186)  # push bar

    def exit_lower(d):
        d[12:15, 3:13, :3] = (60, 64, 60)  # kick plate

    out["exit_door_upper"] = door((34, 86, 52), 32, True, exit_upper)
    out["exit_door_lower"] = door((34, 86, 52), 33, False, exit_lower)

    def hub_upper(d):
        d[9:13, 6:10, :3] = (230, 230, 230)
        d[10:12, 7:9, :3] = (12, 12, 12)

    def white_frame(d):
        d[:, 0, :3] = (230, 230, 226)
        d[:, 15, :3] = (230, 230, 226)

    out["hub_door_upper"] = door((14, 14, 16), 34, True, lambda d: (hub_upper(d), white_frame(d), d.__setitem__((0, slice(None), slice(0, 3)), (230, 230, 226))))
    out["hub_door_lower"] = door((14, 14, 16), 35, False, white_frame)
    out["door_frame"] = base((70, 52, 38), noise=4, seed=36)

    t = np.zeros((16, 16, 4), float)
    r = rng(37)
    for _ in range(6):
        x, y = r.uniform(0, 16, 2)
        a = r.uniform(0, np.pi * 2)
        for s in range(14):
            xi, yi = int(x) % 16, int(y) % 16
            t[yi, xi] = (8, 8, 8, 235)
            a += r.normal(0, 0.6)
            x += np.cos(a)
            y += np.sin(a)
    out["bacteria_growth"] = t

    for name, img in out.items():
        write_png(img, ASSETS, "textures", "block", name + ".png")


def entity_textures():
    def skin(color, noise, seed, face=None, size=(64, 64)):
        r = rng(seed)
        h, w = size
        img = np.zeros((h, w, 4), float)
        img[..., :3] = color
        img[..., :3] += r.normal(0, noise, (h, w, 1))
        img[..., 3] = 255
        if face:
            face(img)
        return img

    # Head front face for the gaunt model lives at u 6..12, v 6..14.
    def eyes(color, y=9, xs=(7, 10)):
        def f(img):
            for x in xs:
                img[y, x, :3] = color
        return f

    def static(img):
        r = rng(99)
        mask = r.random(img.shape[:2]) < 0.08
        img[mask, :3] = 70

    def bacteria_face(img):
        static(img)
        img[9, 7, :3] = (190, 190, 180)
        img[9, 10, :3] = (190, 190, 180)

    def clown_face(img):
        r = rng(41)
        for y in range(64):
            for x in range(64):
                if (x // 4 + y // 4) % 5 == 0:
                    img[y, x, :3] = (200, 30, 30)
                elif (x // 4 + y // 4) % 7 == 0:
                    img[y, x, :3] = (40, 60, 190)
        img[6:14, 6:12, :3] = (246, 244, 236)
        img[8:10, 7, :3] = (10, 10, 10)
        img[8:10, 10, :3] = (10, 10, 10)
        img[11, 6:12, :3] = (210, 20, 20)
        img[12, 7:11, :3] = (210, 20, 20)
        img[10, 6, :3] = (210, 20, 20)
        img[10, 11, :3] = (210, 20, 20)

    def phantom(img):
        r = rng(42)
        for _ in range(30):
            x, y = r.integers(0, 64, 2)
            img[y:y + 3, x:x + 3, :3] -= 30
        img[8:10, 7, :3] = (40, 50, 60)
        img[8:10, 10, :3] = (40, 50, 60)

    def librarian(img):
        img[7, 7, :3] = (230, 230, 220)
        img[7, 10, :3] = (230, 230, 220)

    # Gaunt layout (see GauntModel): head 6x8x6 at (0,0), face at u 6..12 v 6..14; neck 2x3x2 at (44,0);
    # body 6x14x3 at (24,0), front u 27..33 v 3..17; arms 2x24x2 at (0,18) and (8,18); legs 3x16x3 at (16,20), (28,20).
    def gaunt(color, seed, grain=4, mottle=10, ribs=0, streaks=0.0):
        img = np.zeros((64, 64, 4), float)
        img[..., :3] = color
        img[..., :3] += rng(seed).normal(0, grain, (64, 64, 1))
        img[..., :3] += (fbm(64, seed + 1, 1.8) * mottle)[..., None]
        img[..., 3] = 255
        # Limbs darken toward the ends, the way skin does where it touches things.
        for u0, v0, w, h in ((0, 20, 8, 24), (8, 20, 8, 24), (16, 23, 12, 16), (28, 23, 12, 16)):
            fade = np.linspace(0, 1, h)[:, None, None] ** 2
            img[v0:v0 + h, u0:u0 + w, :3] -= fade * np.array(color) * 0.35
        if ribs:
            for v in range(5, 13, 2):
                img[v, 27:33, :3] -= ribs
            img[3:17, 30, :3] -= ribs * 0.6  # sternum
        if streaks:
            r = rng(seed + 2)
            for _ in range(int(40 * streaks)):
                u = int(r.integers(0, 64))
                v0 = int(r.integers(0, 50))
                L = int(r.integers(3, 12))
                img[v0:v0 + L, u, :3] -= r.uniform(6, 16)
        return img

    def face(img, fn):
        fn(img[6:14, 6:12])  # an 8-tall, 6-wide view of the face, row 0 = forehead
        return img

    def bacteria_face(f):
        f[3, 1, :3] = (120, 120, 112)  # two pinpricks, slightly too far apart
        f[3, 5, :3] = (120, 120, 112)

    def duller_face(f):
        f[3, 1, :3] -= 26
        f[3, 4, :3] -= 26
        f[6, 2:4, :3] -= 12  # a seam where a mouth might go

    def faceling_face(f):
        # Nothing. A slightly paler, perfectly smooth oval where a face should be.
        yy, xx = np.mgrid[0:8, 0:6]
        oval = ((xx - 2.5) / 2.6) ** 2 + ((yy - 3.8) / 3.6) ** 2 < 1
        f[oval, :3] += 14

    def phantom_face(f):
        f[2:5, 1, :3] = (70, 80, 96)  # eyes that run
        f[2:6, 4, :3] = (70, 80, 96)
        f[6:8, 2:4, :3] = (110, 118, 132)

    def clown_face(f):
        f[..., :3] = (232, 228, 216)
        f[3, 1, :3] = (10, 10, 10)
        f[3, 4, :3] = (10, 10, 10)
        f[2, 1, :3] = (60, 60, 120)
        f[2, 4, :3] = (60, 60, 120)
        f[6, 0:6, :3] = (170, 24, 28)  # the mouth is wider than the face
        f[5, 0, :3] = (170, 24, 28)
        f[5, 5, :3] = (170, 24, 28)
        f[4:6, 0, :3] += (-20, -60, -60)  # rouge, smeared

    def librarian_face(f):
        f[..., :3] = (150, 146, 138)
        f[3, 1:3, :3] = (232, 232, 222)  # slits
        f[3, 3:5, :3] = (232, 232, 222)

    def redacted_face(f):
        f[2:5, :, :3] = (16, 16, 16)  # a bar where the eyes are. You can only just see it.

    def partygoer_face(f):
        f[..., :3] = (244, 214, 56)
        f[2:4, 1, :3] = (16, 16, 16)  # =
        f[2:4, 4, :3] = (16, 16, 16)
        f[5, 0, :3] = (16, 16, 16)  # ) , the whole width of the face
        f[6, 1:5, :3] = (16, 16, 16)
        f[5, 5, :3] = (16, 16, 16)

    def clown_body(img):
        r = rng(146)
        for v in range(0, 64, 4):
            for u in range(16, 64, 4):
                if (u // 4 + v // 4) % 3 == 0:
                    img[v:v + 4, u:u + 4, :3] = np.array((150, 50, 46)) + r.normal(0, 8)
                elif (u // 4 + v // 4) % 5 == 0:
                    img[v:v + 4, u:u + 4, :3] = np.array((60, 70, 140)) + r.normal(0, 8)
        img[0:14, 0:24, :3] = (232, 228, 216)
        return img

    def librarian_body(img):
        img[3:5, 27:33, :3] = (210, 206, 196)  # collar
        img[0:14, 0:24, :3] = np.array((150, 146, 138)) + rng(147).normal(0, 3, (14, 24, 1))
        return img

    def ribs(img, delta, every):
        for u in range(1, 16, every):
            img[16:22, u, :3] += delta

    def hound_eyes(img):
        img[32, 9, :3] = (200, 20, 10)
        img[32, 12, :3] = (200, 20, 10)

    textures = {
        "bacteria": face(gaunt((14, 14, 16), 40, grain=3, mottle=6, streaks=1.5), bacteria_face),
        "duller": face(gaunt((104, 104, 98), 43, grain=3, mottle=8, ribs=10), duller_face),
        "faceling": face(gaunt((24, 24, 24), 44, grain=2, mottle=4), faceling_face),
        "void_phantom": face(gaunt((200, 210, 222), 45, grain=5, mottle=14, ribs=24, streaks=0.6), phantom_face),
        "clown": face(clown_body(gaunt((200, 196, 186), 46, grain=4, mottle=10, streaks=0.8)), clown_face),
        "librarian": face(librarian_body(gaunt((40, 30, 22), 47, grain=4, mottle=8)), librarian_face),
        "redacted": face(gaunt((3, 3, 3), 48, grain=1, mottle=1), redacted_face),
        "apparition": skin((0, 0, 0), 0, 49),
        "partygoer": face(gaunt((236, 204, 50), 148, grain=3, mottle=8), partygoer_face),
        # Hound head front at u 8..14, v 30..36. Ribs along the body's side (u 0..16, v 16..22).
        "hound": skin((26, 22, 20), 5, 50, lambda i: (hound_eyes(i), ribs(i, -10, 2))),
        "crawler": skin((58, 47, 40), 9, 51, lambda i: ribs(i, +14, 3)),
    }
    for name, img in textures.items():
        write_png(img, ASSETS, "textures", "entity", name + ".png")

    moth = np.zeros((32, 64, 4), float)
    moth[..., 3] = 255
    moth[..., :3] = (91, 74, 54)
    moth[..., :3] += rng(52).normal(0, 10, (32, 64, 1))
    moth[0:8, 0:16, :3] = (40, 32, 24)
    for y0 in (8, 16):
        moth[y0 + 2:y0 + 6, 4:10, :3] = (200, 184, 140)
        moth[y0 + 3:y0 + 5, 6:8, :3] = (20, 16, 12)
    write_png(moth, ASSETS, "textures", "entity", "deathmoth.png")

    # Noob: zombie/humanoid 64x64 layout. Default colours, flat plastic, a smile someone drew on.
    noob = np.zeros((64, 64, 4), float)
    regions = [((0, 0, 32, 16), (245, 205, 48)), ((16, 16, 40, 32), (13, 105, 172)),
               ((40, 16, 56, 32), (245, 205, 48)), ((0, 16, 16, 32), (40, 127, 71))]
    for (u0, v0, u1, v1), col in regions:
        noob[v0:v1, u0:u1, :3] = col
        noob[v0:v1, u0:u1, 3] = 255
        noob[v0:v1, u0:u1, :3] += rng(u0 + v0).normal(0, 1.5, (v1 - v0, u1 - u0, 1))
    for x in (10, 13):
        noob[10:12, x, :3] = (20, 20, 20)
    noob[13, 10:14, :3] = (20, 20, 20)
    noob[12, 9, :3] = (20, 20, 20)
    noob[12, 14, :3] = (20, 20, 20)
    write_png(noob, ASSETS, "textures", "entity", "noob.png")
    cracked = noob.copy()
    r = rng(160)
    for _ in range(7):  # splits, and black-and-white showing through them
        x, y = r.uniform(0, 56), r.uniform(0, 30)
        a = r.uniform(0, np.pi * 2)
        for k in range(int(r.integers(6, 14))):
            xi, yi = int(x) % 64, int(y) % 32
            if cracked[yi, xi, 3] > 0:
                cracked[yi, xi, :3] = (255, 255, 255) if (k + xi) % 3 == 0 else (0, 0, 0)
            a += r.normal(0, 0.7)
            x += np.cos(a)
            y += np.sin(a)
    write_png(cracked, ASSETS, "textures", "entity", "noob_cracked.png")

    # The Dither: 1-bit. Noise pushed through an ordered dither, so every pixel is either black or white.
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16
    field = (fbm(64, 161, 1.6) + 1) / 2
    yy, xx = np.mgrid[0:64, 0:64]
    field = np.clip(field * 0.9 - 0.12 + (np.sin(yy / 3) * 0.08), 0, 1)
    bits = field > bayer[yy % 4, xx % 4]
    dither = np.zeros((64, 64, 4), float)
    dither[..., :3] = np.where(bits[..., None], 255, 0)
    dither[..., 3] = 255
    dither[7:14, 27:34, :3] = 0
    dither[9:11, 28:30, :3] = 255  # head front at u 27..34, v 7..14: two white eyes, too far apart and not level
    dither[10:12, 32:34, :3] = 255
    dither[12:14, 29:33, :3] = 0
    write_png(dither, ASSETS, "textures", "entity", "dither.png")

    face = np.zeros((16, 32, 4), float)
    white = (246, 246, 236, 255)
    for x in (8, 9, 22, 23):
        face[3:6, x] = white
    for x in range(3, 29):
        y = int(9 + 3.5 * np.sin((x - 3) / 25 * np.pi))
        for yy in range(9, y + 1):
            if (x % 3) != 0 or yy in (9, y):
                face[yy, x] = white
    write_png(face, ASSETS, "textures", "entity", "smiler_face.png")


def gui_textures():
    n = 256
    yy, xx = np.mgrid[0:n, 0:n]
    r = np.sqrt(((xx - n / 2) / (n / 2)) ** 2 + ((yy - n / 2) / (n / 2)) ** 2)
    a = np.clip((r - 0.35) / 0.75, 0, 1) ** 1.6
    img = np.zeros((n, n, 4), float)
    img[..., 3] = a * 255
    write_png(img, ASSETS, "textures", "gui", "vignette.png")


# =============================================================================== sounds

def t(sec):
    return np.arange(int(SR * sec)) / SR


def noise(sec, seed):
    return rng(seed).normal(0, 1, int(SR * sec))


def band(x, lo, hi):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    spec[(f < lo) | (f > hi)] = 0
    return np.fft.irfft(spec, len(x))


def env(n, attack, release, sustain=1.0):
    e = np.full(n, sustain)
    a = int(SR * attack)
    r = int(SR * release)
    if a:
        e[:a] = np.linspace(0, sustain, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r)
    return e


def norm(x, peak=0.9):
    m = np.max(np.abs(x)) or 1
    return x / m * peak


def save(name, x, peak=0.9):
    sf.write(path(ASSETS, "sounds", name + ".ogg"), norm(x, peak).astype(np.float32), SR, format="OGG", subtype="VORBIS")


def periodic_noise(sec, seed, lo, hi):
    """Noise built from integer-period sinusoids, so it loops seamlessly."""
    n = int(SR * sec)
    spec = np.zeros(n // 2 + 1, complex)
    f = np.fft.rfftfreq(n, 1 / SR)
    sel = (f >= lo) & (f <= hi)
    spec[sel] = np.exp(1j * rng(seed).uniform(0, 2 * np.pi, sel.sum()))
    return np.fft.irfft(spec, n)


def sounds():
    # The hum. 6 s, every component periodic in 6 s, so the loop has no seam.
    tt = t(6)
    hum = (np.sin(2 * np.pi * 120 * tt) * 0.5 + np.sin(2 * np.pi * 240 * tt) * 0.25
           + np.sin(2 * np.pi * 60 * tt) * 0.35 + np.sin(2 * np.pi * 360 * tt) * 0.08
           + np.sign(np.sin(2 * np.pi * 120 * tt)) * 0.04)
    hum *= 1 + 0.05 * np.sin(2 * np.pi * (1 / 3) * tt)
    hum += norm(periodic_noise(6, 1, 2500, 6000), 0.03)
    save("ambient_hum", hum, 0.7)

    tt = t(4)
    d = (np.sin(2 * np.pi * 120 * tt) + 0.6 * np.sin(2 * np.pi * 60 * tt)) * env(len(tt), 1.2, 1.6)
    save("distant_hum", band(d, 40, 400), 0.6)

    tt = t(0.6)
    buzz = np.sign(np.sin(2 * np.pi * 120 * tt)) * 0.4 + noise(0.6, 2) * 0.3
    gate = (rng(3).random(len(tt) // 300 + 1) > 0.4).repeat(300)[:len(tt)]
    save("light_buzz", band(buzz * gate * env(len(tt), 0.005, 0.1), 80, 7000), 0.6)

    # Glitch: stuttering, bitcrushed fragments.
    n = int(SR * 1.2)
    g = np.zeros(n)
    r = rng(4)
    pos = 0
    while pos < n:
        seg = int(r.integers(200, 900))
        f0 = r.uniform(80, 1800)
        tt = np.arange(seg) / SR
        s = np.sign(np.sin(2 * np.pi * f0 * tt)) * r.uniform(0.2, 1)
        if r.random() < 0.4:
            s = r.normal(0, 0.6, seg)
        g[pos:pos + seg] = s[:max(0, min(seg, n - pos))]
        pos += seg
    g = np.round(g * 4) / 4
    save("noclip_glitch", g * env(n, 0.01, 0.2), 0.8)

    # The thud. Very loud. Very low. Body hitting a floor that wasn't there a second ago.
    tt = t(1.6)
    f = 35 + 70 * np.exp(-tt * 9)
    phase = 2 * np.pi * np.cumsum(f) / SR
    thud = np.sin(phase) * np.exp(-tt * 4.5)
    thud += band(noise(1.6, 5), 30, 260) * np.exp(-tt * 12) * 0.9
    thud += band(noise(1.6, 6), 800, 4000) * np.exp(-tt * 70) * 0.5
    thud = np.tanh(thud * 2.2)
    save("noclip_thud", thud, 0.98)

    n = int(SR * 1.5)
    rustle = band(noise(1.5, 7), 1200, 6000) * (rng(8).random(n // 400 + 1) ** 3).repeat(400)[:n]
    breath = band(noise(1.5, 9), 300, 1200) * np.sin(np.linspace(0, np.pi, n)) ** 2
    save("noclip_standup", rustle * 0.6 + breath * 0.8, 0.6)

    n = int(SR * 0.35)
    crinkle = band(noise(0.35, 10), 1500, 8000) * (rng(11).random(n // 120 + 1) ** 4).repeat(120)[:n]
    save("ui_rustle", crinkle * env(n, 0.01, 0.1), 0.7)

    tt = t(0.6)
    save("fizzle", band(noise(0.6, 12), 2000, 9000) * np.exp(-tt * 6), 0.5)

    # Bacteria: clicks and static. Something wet moving in the walls.
    n = int(SR * 2)
    clicks = np.zeros(n)
    r = rng(13)
    for _ in range(60):
        p = int(r.integers(0, n - 200))
        clicks[p:p + 40] += r.normal(0, 1, 40) * np.exp(-np.arange(40) / 8)
    static_ = band(noise(2, 14), 2000, 9000) * 0.15 * (0.5 + 0.5 * np.sin(np.linspace(0, 9, n)))
    # Under the clicks, something breathing through a mouth full of water. In, hold, out.
    tt = t(2)
    breath = band(noise(2, 140), 180, 900) * np.clip(np.sin(2 * np.pi * 0.5 * tt), 0, 1) ** 2
    breath *= 1 + 0.6 * (rng(141).random(n // 300 + 1) > 0.7).repeat(300)[:n]
    save("bacteria_ambient", clicks + static_ + breath * 0.5, 0.7)

    tt = t(1.0)
    f = 900 - 500 * tt
    scr = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * np.sin(2 * np.pi * 37 * tt)
    scr += band(noise(1.0, 15), 500, 5000) * 0.6
    save("bacteria_grab", np.tanh(scr * 1.5) * env(len(tt), 0.005, 0.3), 0.9)

    n = int(SR * 1.2)
    tear = band(noise(1.2, 16), 200, 7000) * (rng(17).random(n // 250 + 1) > 0.45).repeat(250)[:n]
    tt = t(1.2)
    thumps = sum(np.sin(2 * np.pi * 55 * (tt - s)) * np.exp(-(tt - s) * 18) * (tt > s) for s in (0.05, 0.42, 0.8))
    save("bacteria_rip", np.tanh(tear * 1.5 + thumps * 1.2), 0.9)

    tt = t(0.7)
    hb = sum(np.sin(2 * np.pi * 48 * (tt - s)) * np.exp(-(tt - s) * 22) * (tt > s) * a for s, a in ((0.0, 1.0), (0.18, 0.7)))
    save("heartbeat", hb, 0.9)

    n = int(SR * 0.8)
    wh = band(noise(0.8, 18), 400, 6000) * np.linspace(1, 0, n) ** 2
    save("smiler_vanish", wh[::-1] * env(n, 0.0, 0.05), 0.6)

    n = int(SR * 1.4)
    sc = noise(1.4, 19)
    out = sc.copy()
    for delay in (37, 53, 71):  # comb: pipe resonance
        out[delay:] += 0.7 * out[:-delay]
    out = band(out, 300, 6000) * (0.4 + 0.6 * rng(20).random(n // 600 + 1).repeat(600)[:n])
    save("crawler_scrape", out * env(n, 0.05, 0.3), 0.7)

    tt = t(1.6)
    saw = 2 * ((70 * tt) % 1) - 1
    growl = saw * (0.6 + 0.4 * np.sin(2 * np.pi * 25 * tt)) + band(noise(1.6, 21), 60, 900) * 0.6
    save("hound_growl", band(growl, 40, 1500) * env(len(tt), 0.2, 0.4), 0.8)

    tt = t(0.8)
    save("moth_flutter", band(noise(0.8, 22), 150, 2500) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 32 * tt))) * env(len(tt), 0.05, 0.2), 0.6)

    # It whispers. Not words: the shapes of words, with the voice taken out.
    wh = formant_voice(2.4, 23, f0=140, whisper=True)
    wh += np.roll(formant_voice(2.4, 24, f0=140, whisper=True), int(SR * 0.3)) * 0.5
    save("phantom_whisper", wh * env(len(wh), 0.2, 0.4), 0.5)

    # Calliope waltz in a minor key, a little out of tune, a little too fast.
    bpm = 168
    beat = 60 / bpm
    melody = [69, 72, 76, 75, 76, 72, 69, 71, 72, 71, 68, 64, 69, 72, 76, 77, 76, 74, 72, 71, 69, 68, 69, 0]
    bass = [45, 52, 52, 40, 47, 47, 45, 52, 52, 44, 52, 52]
    total = len(melody) * beat
    n = int(SR * total)
    music = np.zeros(n)

    def tone(midi, dur, start, amp, organ=True):
        if midi == 0:
            return
        fr = 440 * 2 ** ((midi - 69) / 12) * (1 + rng(midi).normal(0, 0.006))
        L = int(SR * dur)
        s = int(SR * start)
        tt_ = np.arange(L) / SR
        vib = 1 + 0.008 * np.sin(2 * np.pi * 6 * tt_)
        ph = 2 * np.pi * np.cumsum(fr * vib) / SR
        w = np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.3 * np.sin(3 * ph) if organ else np.sign(np.sin(ph)) * 0.5
        w *= env(L, 0.01, 0.05)
        e = min(n, s + L)
        music[s:e] += w[:e - s] * amp

    for i, m in enumerate(melody):
        tone(m, beat * 0.9, i * beat, 0.5)
    for i in range(len(melody)):
        tone(bass[i % len(bass)], beat * 0.5, i * beat, 0.35 if i % 3 == 0 else 0.2, organ=False)
    save("clown_music", band(music, 60, 6000), 0.8)

    n = int(SR * 3)
    b = band(noise(3, 24), 120, 700)
    shape = np.concatenate([np.sin(np.linspace(0, np.pi, n // 2)) ** 2, 0.7 * np.sin(np.linspace(0, np.pi, n - n // 2)) ** 2])
    save("thing_breath", b * shape, 0.7)

    tt = t(3)
    cluster = sum(np.sin(2 * np.pi * f0 * tt) for f0 in (61, 64.7, 92, 97.5, 131, 139))
    sting = (cluster * 0.4 + band(noise(3, 25), 100, 8000)) * (tt / 3) ** 2
    sting[-int(SR * 0.05):] = 0
    save("redacted_sting", np.tanh(sting * 2), 0.95)

    tt = t(0.4)
    f = 1200 * np.exp(-tt * 10) + 380
    save("pipe_drip", np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 14), 0.6)

    n = int(SR * 2.5)
    flow = band(noise(2.5, 26), 80, 900) * (0.6 + 0.4 * np.sin(2 * np.pi * 3.1 * t(2.5)) * rng(27).random(n))
    save("pipe_flow", flow * env(n, 0.4, 0.6), 0.5)

    tt = t(1.5)
    creak = 2 * ((np.cumsum(140 + 40 * np.sin(2 * np.pi * 1.3 * tt)) / SR) % 1) - 1
    creak = band(creak, 200, 3000) * env(len(tt), 0.05, 0.2) * 0.6
    clunk = np.sin(2 * np.pi * 90 * tt) * np.exp(-np.maximum(0, tt - 1.2) * 30) * (tt > 1.2)
    save("exit_door", creak + clunk, 0.8)

    sounds_2()
    sounds_2_4()


def lowpass(x, hz):
    a = np.exp(-2 * np.pi * hz / SR)
    y = np.zeros_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc = (1 - a) * x[i] + a * acc
        y[i] = acc
    return y


def room(x, seed, decay=0.6, taps=6, spread=0.08):
    """A cheap smear of early reflections and a tail, so 'distant' sounds have walls between them and you."""
    r = rng(seed)
    out = x.copy()
    for _ in range(taps):
        d = int(r.uniform(0.01, spread) * SR)
        g = r.uniform(0.2, 0.5)
        out[d:] += x[:-d] * g
    tail = band(noise(len(x) / SR, seed + 1), 80, 2500) * np.exp(-t(len(x) / SR) / decay) * 0.02
    return out + np.convolve(x, tail[: int(SR * decay)], mode="full")[: len(x)] * 0.15


def formant_voice(sec, seed, f0=118, syllables=None, whisper=False):
    """Speech-shaped sound with no words in it: a glottal buzz through moving vowel formants."""
    n = int(SR * sec)
    r = rng(seed)
    vowels = [(730, 1090, 2440), (270, 2290, 3010), (300, 870, 2240), (530, 1840, 2480), (570, 840, 2410), (440, 1020, 2240)]
    tt = t(sec)
    pitch = f0 * (1 + 0.08 * np.sin(2 * np.pi * 0.7 * tt + r.uniform(0, 6)) + 0.03 * band(r.normal(0, 1, n), 1, 6))
    phase = np.cumsum(pitch) / SR
    src = (r.normal(0, 1, n) * 0.6) if whisper else (2 * (phase % 1) - 1) ** 3 + r.normal(0, 0.05, n)
    out = np.zeros(n)
    syl = syllables or int(sec * 4)
    edges = np.sort(r.uniform(0, n, syl - 1)).astype(int)
    starts = np.concatenate([[0], edges])
    stops = np.concatenate([edges, [n]])
    for s0, s1 in zip(starts, stops):
        L = s1 - s0
        if L < 400:
            continue
        v = vowels[r.integers(0, len(vowels))]
        seg = sum(band(src[s0:s1], f * 0.85, f * 1.15) * a for f, a in zip(v, (1.0, 0.6, 0.25)))
        gap = r.random() < 0.2
        e = np.sin(np.linspace(0, np.pi, L)) ** 0.6 * (0.1 if gap else 1.0)
        out[s0:s1] += seg * e
    return out


def party_music():
    bpm = 124
    beat = 60 / bpm
    beats = 32  # eight bars, so it loops on the bar
    n = int(SR * beats * beat)
    tt = np.arange(n) / SR
    total = n / SR
    # The whole tape wobbles: three slow cycles per loop, so the loop is seamless.
    wob = 1 + 0.011 * np.sin(2 * np.pi * 3 / total * tt)
    music = np.zeros(n)

    def note(midi, start, dur, amp, shape, detune=0.0):
        s0 = int(SR * start)
        L = min(int(SR * dur), n - s0)
        if L <= 0:
            return
        f0 = 440 * 2 ** ((midi - 69 + detune) / 12)
        ph = 2 * np.pi * np.cumsum(f0 * wob[s0:s0 + L]) / SR
        if shape == "square":
            w = np.sign(np.sin(ph)) * 0.5
        elif shape == "saw":
            w = 2 * ((ph / (2 * np.pi)) % 1) - 1
        else:
            w = np.sin(ph) + 0.25 * np.sin(2 * ph)
        music[s0:s0 + L] += w * env(L, 0.005, min(0.08, dur / 2)) * amp

    prog = [(60, 64, 67), (55, 59, 62), (57, 60, 64), (53, 57, 60)]  # C G Am F
    melody = [72, 74, 76, 79, 76, 74, 72, 0, 71, 72, 74, 71, 67, 0, 67, 69,
              72, 72, 76, 76, 77, 76, 74, 72, 69, 72, 74, 72, 0, 72, 71, 72]
    for b_ in range(beats):
        t0 = b_ * beat
        chord = prog[(b_ // 8) % 4]
        # kick, every beat
        L = int(SR * 0.25)
        kt = np.arange(L) / SR
        k = np.sin(2 * np.pi * np.cumsum(50 + 90 * np.exp(-kt * 30)) / SR) * np.exp(-kt * 14)
        s0 = int(SR * t0)
        music[s0:s0 + L] += k[: n - s0] * 0.9
        if b_ % 2 == 1:  # clap on two and four
            Lc = int(SR * 0.12)
            music[s0:s0 + Lc] += band(rng(200 + b_).normal(0, 1, Lc), 900, 5000) * np.exp(-np.arange(Lc) / SR * 30) * 0.4
        for half in (0, 0.5):
            note(chord[0] - 24, t0 + half * beat, beat * 0.45, 0.45, "saw")  # bass, eighths
        for m in chord:
            note(m, t0 + beat * 0.5, beat * 0.3, 0.12, "square", detune=0.22)  # off-beat stabs, sharp
        if melody[b_]:
            note(melody[b_], t0, beat * 0.85, 0.22, "sine", detune=-0.3)  # the tune, flat
    # Through a wall: the top end is gone, the room around it remains.
    muffled = lowpass(lowpass(music, 900), 1400)
    out = muffled + room(muffled, 201, 0.6) * 0.3
    sf.write(path(ASSETS, "sounds", "party_music.ogg"), norm(out, 0.7).astype(np.float32), SR, format="OGG", subtype="VORBIS")


def sounds_2_4():
    # Level 15: a drum turning over in a machine nobody loaded. Thump, slosh, thump, a long whine as it spins up.
    tt = t(4.0)
    turn = 0.8 + 0.2 * np.sin(2 * np.pi * 0.25 * tt)
    thump = np.zeros(len(tt))
    for k in range(6):
        s0 = int(SR * (0.3 + k * 0.62))
        L = int(SR * 0.18)
        kt = np.arange(L) / SR
        thump[s0:s0 + L] += np.sin(2 * np.pi * 70 * kt) * np.exp(-kt * 22)
    slosh = band(noise(4.0, 260), 200, 1400) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.8 * tt)) ** 2 * 0.25
    whine_f = 180 + 520 * np.clip((tt - 2.6) / 1.4, 0, 1) ** 2
    whine = np.sin(2 * np.pi * np.cumsum(whine_f) / SR) * 0.12 * (tt > 2.6)
    x = (thump * 0.8 + slosh + whine) * turn * env(len(tt), 0.3, 0.6)
    save("amb_washer", lowpass(room(x, 261, 0.7, 8, 0.12), 2200), 0.55)

    # Level 40: a film projector in a booth, running with no film in it. A fast, dry clatter and a fan.
    tt = t(3.2)
    clat = np.zeros(len(tt))
    for k in range(int(3.2 * 24)):
        s0 = int(SR * k / 24)
        L = int(SR * 0.012)
        clat[s0:s0 + L] += band(noise(0.012, 262 + k % 7), 1200, 6000)[:L] * (0.7 + 0.3 * (k % 2))
    fan = band(noise(3.2, 270), 80, 600) * 0.3
    x = (clat * 0.6 + fan) * env(len(tt), 0.4, 0.6)
    save("amb_projector", lowpass(room(x, 271, 0.5, 6, 0.1), 3000), 0.5)


def sounds_2():
    # The Skin-Stealer stops pretending: a wet crack, then an inhale that goes on too long.
    tt = t(1.4)
    crack = band(noise(1.4, 100), 900, 7000) * np.exp(-tt * 40) * 1.4
    crack += band(noise(1.4, 101), 60, 400) * np.exp(-tt * 18)
    inhale = band(noise(1.4, 102), 500, 3200) * np.clip((tt - 0.12) / 1.1, 0, 1) ** 1.5 * (tt > 0.12)
    inhale *= 1 + 0.4 * np.sin(2 * np.pi * 23 * tt)
    save("skin_stealer_reveal", np.tanh((crack + inhale * 0.9) * 1.5) * env(len(tt), 0.0, 0.08), 0.75)

    # Shh. From behind the shelves. From the end of the hall.
    tt = t(1.3)
    sh = band(noise(1.3, 103), 1800, 6500) * np.sin(np.linspace(0, np.pi, len(tt))) ** 0.8
    save("librarian_shush", sh * (1 - 0.3 * (tt > 0.9)), 0.6)

    # Ventilation: air through a duct and a loose slat that rattles when the pressure changes.
    tt = t(3.0)
    air = band(noise(3, 104), 120, 1400) * (0.7 + 0.3 * np.sin(2 * np.pi * 0.4 * tt))
    rattle = np.zeros(len(tt))
    r = rng(105)
    pos = int(SR * 0.6)
    while pos < len(tt) - 400:
        rattle[pos:pos + 120] += band(r.normal(0, 1, 120), 1500, 5000) * np.exp(-np.arange(120) / 20)
        pos += int(r.uniform(0.02, 0.06) * SR) if pos < SR * 2.0 else int(r.uniform(0.1, 0.4) * SR)
    save("amb_vent", room(air * 0.5 + rattle * 1.2, 106) * env(len(tt), 0.5, 0.8), 0.6)

    # A door, far away, pulled shut by someone who didn't want to be heard doing it.
    tt = t(1.8)
    latch = band(noise(1.8, 107), 1500, 5000) * np.exp(-np.maximum(0, tt - 0.42) * 60) * (tt > 0.42) * 0.7
    thump = np.sin(2 * np.pi * 70 * tt) * np.exp(-np.maximum(0, tt - 0.4) * 14) * (tt > 0.4)
    save("amb_door_far", lowpass(room(thump + latch + band(noise(1.8, 108), 60, 300) * np.exp(-np.maximum(0, tt - 0.4) * 10) * (tt > 0.4), 109, 0.9), 1600), 0.7)

    # Three knocks. Then nothing. Sometimes a fourth, late.
    tt = t(2.2)
    k = np.zeros(len(tt))
    for s0 in (0.1, 0.38, 0.66, 1.75):
        m = tt > s0
        k += (np.sin(2 * np.pi * 160 * (tt - s0)) * 0.6 + band(noise(2.2, int(s0 * 100)), 200, 2000) * 0.5) * np.exp(-(tt - s0) * 35) * m * (0.45 if s0 > 1 else 1)
    save("amb_knock", lowpass(room(k, 110, 0.5), 2200), 0.7)

    # Footsteps, two rooms over, walking away from you. Or toward you; it's hard to tell.
    tt = t(3.2)
    fs = np.zeros(len(tt))
    r = rng(111)
    for i in range(6):
        s0 = 0.15 + i * 0.5 + r.uniform(-0.03, 0.03)
        m = tt > s0
        fs += band(noise(3.2, 112 + i), 80, 1800) * np.exp(-(tt - s0) * 30) * m * (1 - i * 0.12)
    save("amb_footsteps_far", lowpass(room(fs, 118, 0.7), 1400), 0.6)

    # Someone talking, too far off to make out. There's nobody else here.
    save("amb_murmur", lowpass(room(formant_voice(3.5, 119, f0=112), 120, 0.9), 1300) * env(int(SR * 3.5), 0.3, 0.5), 0.5)
    save("amb_murmur_2", lowpass(room(formant_voice(2.6, 121, f0=196), 122, 0.9), 1500) * env(int(SR * 2.6), 0.3, 0.5), 0.5)

    # A relay somewhere in the walls closes. The lights don't change.
    tt = t(0.9)
    click = band(noise(0.9, 123), 1200, 8000) * np.exp(-tt * 120)
    buzz = np.sign(np.sin(2 * np.pi * 60 * tt)) * 0.08 * np.exp(-tt * 4) * (tt > 0.02)
    save("amb_relay", room(click + band(buzz, 60, 3000), 124, 0.4), 0.7)

    # Two tones, the PA clearing its throat. Then an announcement nobody can make out.
    tt = t(4.6)
    chime = np.zeros(len(tt))
    for s0, f0 in ((0.0, 659.3), (0.55, 523.3)):
        m = tt > s0
        ph = 2 * np.pi * f0 * (tt - s0)
        chime += (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.12 * np.sin(3.01 * ph)) * np.exp(-(tt - s0) * 1.8) * m
    voice = np.zeros(len(tt))
    v = formant_voice(2.6, 125, f0=150)
    voice[int(SR * 1.8):int(SR * 1.8) + len(v)] = v[: len(tt) - int(SR * 1.8)]
    pa = band(chime * 0.5 + voice * 0.8, 300, 3200)  # through ceiling speakers
    save("amb_pa", room(pa, 126, 1.6, taps=10, spread=0.2), 0.6)

    # Wood under weight, in a room above a room that doesn't have a room above it.
    tt = t(2.0)
    f = 90 + 40 * np.sin(2 * np.pi * 0.7 * tt) + 15 * band(noise(2, 127), 1, 8)
    saw = 2 * ((np.cumsum(f) / SR) % 1) - 1
    gate = (np.abs(np.sin(2 * np.pi * 1.1 * tt)) > 0.3).astype(float)
    save("amb_creak", room(band(saw * gate, 150, 2500) * env(len(tt), 0.2, 0.4), 128, 0.4), 0.6)

    # A locker slammed at the far end of a hall.
    tt = t(1.6)
    slam = band(noise(1.6, 129), 200, 4000) * np.exp(-tt * 25) + sum(
        np.sin(2 * np.pi * fr * tt) * np.exp(-tt * d) * a for fr, d, a in ((311, 6, 0.5), (523, 9, 0.3), (877, 12, 0.2)))
    save("amb_locker", lowpass(room(slam, 130, 1.0, 8, 0.15), 2400), 0.7)

    # One shopping cart, one bad wheel, crossing a floor you can't see the end of.
    tt = t(3.4)
    wobble = (np.sin(2 * np.pi * 7.3 * tt) > 0.6).astype(float)
    cart = band(noise(3.4, 131), 300, 3500) * (0.3 + wobble) * np.sin(np.linspace(0, np.pi, len(tt))) ** 1.5
    save("amb_cart", lowpass(room(cart, 132, 1.2, 10, 0.2), 1800), 0.5)

    # Level Fun: a party in the next room. Upbeat, four to the floor, a little out of tune, through a wall.
    party_music()

    # A Partygoer laughs. Too high. The same laugh every time.
    gig = formant_voice(1.0, 150, f0=330, syllables=5)
    gig *= 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 7 * t(1.0)))
    save("partygoer_giggle", room(gig, 151, 0.4) * env(len(gig), 0.02, 0.2), 0.6)

    # Level Brick. A plastic figure falling over somewhere far off: a hollow clack and a short, round "uhf".
    tt = t(0.7)
    clack = band(noise(0.7, 170), 1500, 6000) * np.exp(-tt * 90) + np.sin(2 * np.pi * 880 * tt) * np.exp(-tt * 40) * 0.5
    f0 = 210 * np.exp(-tt * 1.8)
    grunt = np.zeros(len(tt))
    s0 = int(SR * 0.05)
    L = int(SR * 0.22)
    ph = 2 * np.pi * np.cumsum(f0[s0:s0 + L]) / SR
    src = (2 * ((ph / (2 * np.pi)) % 1) - 1) ** 3
    grunt[s0:s0 + L] = (band(src, 250, 450) + band(src, 600, 900) * 0.5) * np.sin(np.linspace(0, np.pi, L)) ** 0.7
    save("amb_oof", lowpass(room(clack + grunt * 1.3, 171, 0.6, 8, 0.2), 2500), 0.6)

    # The hum of a server with nobody on it.
    tt = t(4.0)
    srv = band(noise(4, 172), 80, 600) * 0.5 + np.sin(2 * np.pi * 120 * tt) * 0.06 + np.sin(2 * np.pi * 47 * tt) * 0.05
    ticks_ = np.zeros(len(tt))
    for k in range(9):
        p0 = int(rng(173 + k).uniform(0.2, 3.6) * SR)
        ticks_[p0:p0 + 60] += band(rng(180 + k).normal(0, 1, 60), 2000, 7000) * 0.6
    save("amb_server", (srv + ticks_) * env(len(tt), 0.8, 1.0), 0.35)

    # Eggshell, but plastic. A Noob splitting.
    tt = t(0.7)
    cr = np.zeros(len(tt))
    r = rng(174)
    for _ in range(14):
        p0 = int(r.uniform(0, 0.6) * SR)
        L = int(r.integers(40, 200))
        cr[p0:p0 + L] += band(r.normal(0, 1, L), 1800, 7000) * np.exp(-np.arange(L) / 30) * r.uniform(0.4, 1)
    save("noob_crack", cr, 0.8)

    # Something comes out: a burst of broken signal, a sweep down, a weight landing.
    tt = t(1.6)
    sweep = np.sign(np.sin(2 * np.pi * np.cumsum(1400 * np.exp(-tt * 3) + 60) / SR)) * np.exp(-tt * 2)
    crushed = np.round(band(noise(1.6, 175), 200, 8000) * 3) / 3 * np.exp(-tt * 4)
    held = np.repeat(crushed[::40], 40)[:len(tt)]  # sample-and-hold: a picture losing its lines
    boom = np.sin(2 * np.pi * 42 * tt) * np.exp(-tt * 5)
    save("dither_hatch", np.tanh(sweep * 0.5 + held + boom * 1.4), 0.9)

    # It's running. A dial-up screech with the carrier missing.
    tt = t(1.2)
    fm = np.sin(2 * np.pi * 900 * tt + 6 * np.sin(2 * np.pi * 37 * tt)) * (np.sin(2 * np.pi * 9 * tt) > -0.2)
    chase = np.repeat(fm[::6], 6)[:len(tt)] + np.round(band(noise(1.2, 176), 1000, 6000) * 2) / 2 * 0.4
    save("dither_chase", chase * env(len(tt), 0.05, 0.2), 0.7)

    # A television on behind a door. Between channels.
    tt = t(2.6)
    tv = band(noise(2.6, 133), 400, 5000) * (0.8 + 0.2 * np.sin(2 * np.pi * 15.7 * tt)) + np.sin(2 * np.pi * 15734 / 4 * tt) * 0.02
    save("amb_tv", lowpass(room(tv, 134, 0.3), 2000) * env(len(tt), 0.4, 0.6), 0.4)


SOUND_NAMES = ["ambient_hum", "distant_hum", "light_buzz", "noclip_glitch", "noclip_thud", "noclip_standup",
               "ui_rustle", "fizzle", "bacteria_ambient", "bacteria_grab", "bacteria_rip", "heartbeat",
               "smiler_vanish", "crawler_scrape", "hound_growl", "moth_flutter", "phantom_whisper", "clown_music",
               "thing_breath", "redacted_sting", "pipe_drip", "pipe_flow", "exit_door",
               "skin_stealer_reveal", "librarian_shush", "amb_vent", "amb_door_far", "amb_knock", "amb_footsteps_far",
               "amb_murmur", "amb_relay", "amb_pa", "amb_creak", "amb_locker", "amb_cart", "amb_tv",
               "party_music", "partygoer_giggle", "amb_oof", "amb_server", "noob_crack", "dither_hatch", "dither_chase",
               "amb_washer", "amb_projector"]
# Several files behind one sound event: Minecraft picks one each time.
VARIANTS = {"amb_murmur": ["amb_murmur", "amb_murmur_2"]}
STREAMED = {"ambient_hum", "clown_music", "party_music"}
SUBTITLES = {
    "ambient_hum": "Fluorescent hum", "distant_hum": "Something hums, far away", "light_buzz": "Light buzzes",
    "noclip_glitch": "Reality slips", "noclip_thud": "Heavy thud", "noclip_standup": "Getting up",
    "ui_rustle": "Rustling", "fizzle": "Light refuses", "bacteria_ambient": "Wet clicking",
    "bacteria_grab": "Something grabs", "bacteria_rip": "Tearing", "heartbeat": "Heartbeat",
    "smiler_vanish": "A smile goes out", "crawler_scrape": "Scraping in the pipes", "hound_growl": "Growling",
    "moth_flutter": "Fluttering", "phantom_whisper": "Whispering", "clown_music": "Carnival music",
    "thing_breath": "Breathing", "redacted_sting": "[REDACTED]", "pipe_drip": "Dripping", "pipe_flow": "Water in the pipes",
    "exit_door": "Heavy door",
    "skin_stealer_reveal": "Something stops pretending", "librarian_shush": "Shushing", "amb_vent": "Air in the vents",
    "amb_door_far": "A door closes somewhere", "amb_knock": "Knocking", "amb_footsteps_far": "Footsteps, far off",
    "amb_murmur": "Someone talking, far away", "amb_relay": "Something clicks in the walls", "amb_pa": "An announcement",
    "amb_creak": "Wood creaks", "amb_locker": "A locker slams", "amb_cart": "A cart rattles", "amb_tv": "Static behind a door",
    "party_music": "A party, next door", "partygoer_giggle": "Someone giggles =)",
    "amb_oof": "Plastic falls over, far away", "amb_server": "An empty server hums", "noob_crack": "Plastic cracks",
    "dither_hatch": "Something hatches", "dither_chase": "Signal screeching",
    "amb_washer": "A washing machine spins, empty", "amb_projector": "A projector clatters",
}


# =============================================================================== json

SIMPLE = ["yellow_wallpaper", "wet_carpet", "ceiling_tile", "backrooms_concrete", "dark_concrete", "warehouse_floor",
          "industrial_panel", "ceramic_tile", "pool_tile", "hotel_carpet", "hotel_wallpaper", "office_carpet",
          "office_wall", "carnival_stripe",
          "stained_ceiling_tile", "ceiling_vent", "stained_wallpaper", "rotten_carpet", "apartment_wallpaper",
          "apartment_carpet", "linoleum", "hospital_wall", "nursery_wallpaper", "playroom_carpet", "cardboard_box",
          "parking_line", "terminal_carpet", "mall_tile", "waiting_room_wall", "party_carpet", "party_wallpaper", "sky_panel",
          "laundromat_tile", "stairwell_wall", "raised_floor", "theatre_carpet", "velvet_curtain", "projector_screen",
          "substrate"]  # substrate last: it has no loot table
LIGHTS = ["fluorescent_light", "emergency_light"]
FACING = ["dead_computer", "console", "locker", "chalkboard", "washing_machine", "server_rack"]
# Thin plates on a wall: (name, [x0, y0, x1, y1] of the plate as seen from the front)
FIXTURES = [("outlet", [5, 3, 11, 13]), ("wall_vent", [2, 2, 14, 14]), ("exit_sign", [1, 5, 15, 11]),
            ("smiley_decal", [3, 3, 13, 13])]
CUTOUT = {"smiley_decal"}
DOORS = ["hotel_door", "exit_door", "hub_door", "party_exit_door"]
BALLOONS = ["balloon_red", "balloon_yellow", "balloon_blue"]
STUDDED = ["baseplate", "spawn_pad", "plastic_red", "plastic_blue", "plastic_yellow", "plastic_green", "plastic_grey", "plastic_white"]
EGGS = ["bacteria", "smiler", "crawler", "skin_stealer", "duller", "hound", "deathmoth", "void_phantom", "faceling",
        "thing_on_nine", "pool_creature", "clown", "librarian", "redacted", "partygoer", "noob", "dither"]
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}

LEVELS = [  # (biome, fog colour) in BackroomsLevel order
    ("level_0", 0xB8A659), ("level_1", 0x4A4C4E), ("level_2", 0x2E2A26), ("level_3", 0x1F1F22), ("level_4", 0x8E8F86),
    ("level_5", 0x5A3A30), ("level_6", 0x070707), ("level_7", 0x030303), ("level_8", 0x0A0908), ("level_9", 0x000000),
    ("level_10", 0x05060A), ("level_11", 0x3B3D40), ("level_37", 0xD8CE8E), ("level_94", 0x0E0807),
    ("level_188", 0x2B2015), ("level_324", 0xE6E2C6), ("level_999", 0x020A04), ("level_3999", 0xB8A659),
    ("level_end", 0x1A0000), ("hub", 0x6B6658),
    # 2.0, appended (they live on negative X)
    ("level_0_2", 0x5E5228), ("level_13", 0x5C5440), ("level_14", 0x9AA89A), ("level_18", 0x2A2638),
    ("level_19", 0x231A12), ("level_20", 0x2E2516), ("level_21", 0x0C1018), ("level_52", 0x8C8670),
    ("level_64", 0x5E564A), ("level_283", 0x77735F), ("level_fun", 0xF2D6E4), ("level_brick", 0x9CC8EE),
    # 2.4, appended
    ("level_15", 0x8A8C84), ("level_22", 0x3A3E36), ("level_26", 0x2A3438), ("level_33", 0x0A1420),
    ("level_40", 0x120406), ("level_55", 0x16140F),
]


def b(name):
    return f"{NS}:block/{name}"


def models():
    bs = os.path.join(ASSETS, "blockstates")
    bm = os.path.join(ASSETS, "models", "block")
    im = os.path.join(ASSETS, "models", "item")
    for n in SIMPLE:
        write_json({"variants": {"": {"model": b(n)}}}, bs, n + ".json")
        write_json({"parent": "minecraft:block/cube_all", "textures": {"all": b(n)}}, bm, n + ".json")
        write_json({"parent": b(n)}, im, n + ".json")
    for n in LIGHTS:
        write_json({"variants": {"lit=true": {"model": b(n)}, "lit=false": {"model": b(n + "_off")}}}, bs, n + ".json")
        write_json({"parent": "minecraft:block/cube_all", "textures": {"all": b(n)}}, bm, n + ".json")
        write_json({"parent": "minecraft:block/cube_all", "textures": {"all": b(n + "_off")}}, bm, n + "_off.json")
        write_json({"parent": b(n)}, im, n + ".json")
    write_json({"variants": {"axis=y": {"model": b("pipe")}, "axis=z": {"model": b("pipe"), "x": 90},
                             "axis=x": {"model": b("pipe"), "x": 90, "y": 90}}}, bs, "pipe.json")
    write_json({"parent": "minecraft:block/cube_column", "textures": {"end": b("pipe_end"), "side": b("pipe_side")}}, bm, "pipe.json")
    write_json({"parent": b("pipe")}, im, "pipe.json")
    for n in FACING:
        write_json({"variants": {f"facing={f}": {"model": b(n), "y": r} if r else {"model": b(n)} for f, r in ROT.items()}}, bs, n + ".json")
        top = b("dead_computer_top") if n == "dead_computer" else b(n + "_side")
        write_json({"parent": "minecraft:block/orientable",
                    "textures": {"front": b(n + "_front"), "side": b(n + "_side"), "top": top}}, bm, n + ".json")
        write_json({"parent": b(n)}, im, n + ".json")
    for n in DOORS:
        variants = {}
        for half in ("lower", "upper"):
            write_json({"parent": "minecraft:block/orientable",
                        "textures": {"front": b(f"{n}_{half}"), "side": b("door_frame"), "top": b("door_frame")}},
                       bm, f"{n}_{half}.json")
            for f, r in ROT.items():
                v = {"model": b(f"{n}_{half}")}
                if r:
                    v["y"] = r
                variants[f"facing={f},half={half}"] = v
        write_json({"variants": variants}, bs, n + ".json")
        write_json({"parent": "minecraft:item/generated", "textures": {"layer0": b(f"{n}_upper")}}, im, n + ".json")
    for n, (x0, y0, x1, y1) in FIXTURES:
        # Facing north means the wall is to the south, so the plate sits against z=16.
        uv = [16 - x1, 16 - y1, 16 - x0, 16 - y0]
        side = {"texture": "#plate", "uv": [x0, y0, x0 + 1, y1]}
        write_json({"parent": "minecraft:block/block", "textures": {"plate": b(n), "particle": b(n)},
                    **({"render_type": "minecraft:cutout"} if n in CUTOUT else {}),
                    "elements": [{"from": [x0, y0, 15], "to": [x1, y1, 16],
                                  "faces": {"north": {"texture": "#plate", "uv": uv},
                                            "south": {"texture": "#plate", "uv": uv, "cullface": "south"},
                                            "east": side, "west": side,
                                            "up": {"texture": "#plate", "uv": [x0, y0, x1, y0 + 1]},
                                            "down": {"texture": "#plate", "uv": [x0, y1 - 1, x1, y1]}}}]},
                   bm, n + ".json")
        write_json({"variants": {f"facing={f}": {"model": b(n), "y": r} if r else {"model": b(n)} for f, r in ROT.items()}}, bs, n + ".json")
        write_json({"parent": "minecraft:item/generated", "textures": {"layer0": b(n)}}, im, n + ".json")
    for n in STUDDED:
        write_json({"variants": {"": {"model": b(n)}}}, bs, n + ".json")
        write_json({"parent": "minecraft:block/cube_bottom_top",
                    "textures": {"top": b(n + "_top"), "side": b(n + "_side"), "bottom": b(n + "_bottom")}}, bm, n + ".json")
        write_json({"parent": b(n)}, im, n + ".json")
    # The party cake looks exactly like a vanilla candle cake until someone takes a bite.
    write_json({"variants": {f"bites={i}": {"model": "minecraft:block/candle_cake" if i == 0 else f"minecraft:block/cake_slice{i}"}
                             for i in range(7)}}, bs, "party_cake.json")
    write_json({"parent": "minecraft:item/cake"}, im, "party_cake.json")
    for n in BALLOONS:
        write_json({"variants": {"": {"model": b(n)}}}, bs, n + ".json")
        write_json({"parent": "minecraft:block/block", "textures": {"b": b(n), "particle": b(n)}, "elements": [
            {"from": [4.5, 5, 4.5], "to": [11.5, 14, 11.5], "faces": {f: {"texture": "#b", "uv": [3, 2, 10, 11]} for f in
                                                                      ("north", "south", "east", "west", "up", "down")}},
            {"from": [7.5, 0, 8], "to": [8.5, 5, 8], "faces": {"north": {"texture": "#b", "uv": [7, 11, 8, 16]},
                                                                "south": {"texture": "#b", "uv": [7, 11, 8, 16]}}}]}, bm, n + ".json")
        write_json({"parent": "minecraft:item/generated", "textures": {"layer0": b(n)}}, im, n + ".json")
    # Bunting: one double-sided plane across the middle of the block, hanging from the top.
    write_json({"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                "textures": {"s": b("streamer"), "particle": b("streamer")}, "elements": [
                    {"from": [0, 9, 8], "to": [16, 16, 8], "faces": {"north": {"texture": "#s", "uv": [0, 0, 16, 7]},
                                                                    "south": {"texture": "#s", "uv": [0, 0, 16, 7]}}}]},
               bm, "streamer.json")
    write_json({"variants": {f"facing={f}": {"model": b("streamer"), "y": r} if r else {"model": b("streamer")} for f, r in ROT.items()}}, bs, "streamer.json")
    write_json({"parent": "minecraft:item/generated", "textures": {"layer0": b("streamer")}}, im, "streamer.json")
    write_json({"variants": {"": {"model": b("bacteria_growth")}}}, bs, "bacteria_growth.json")
    write_json({"parent": "minecraft:block/carpet", "render_type": "minecraft:cutout",
                "textures": {"wool": b("bacteria_growth"), "particle": b("bacteria_growth")}}, bm, "bacteria_growth.json")
    write_json({"parent": b("bacteria_growth")}, im, "bacteria_growth.json")
    for e in EGGS:
        write_json({"parent": "minecraft:item/template_spawn_egg"}, im, e + "_spawn_egg.json")

    loot = os.path.join(DATA, "loot_table", "blocks")
    for n in SIMPLE[:-1] + LIGHTS + FACING + [f for f, _ in FIXTURES] + BALLOONS + STUDDED + ["pipe", "streamer"]:
        write_json({"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
                    "entries": [{"type": "minecraft:item", "name": f"{NS}:{n}"}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, loot, n + ".json")


def sounds_json():
    sj = {n: {"subtitle": f"subtitles.{NS}.{n}",
              "sounds": [{"name": f"{NS}:{f}", "stream": n in STREAMED} for f in VARIANTS.get(n, [n])]} for n in SOUND_NAMES}
    write_json(sj, ASSETS, "sounds.json")


def title(s):
    return " ".join(w.capitalize() for w in s.split("_"))


def lang():
    L = {"itemGroup.voidclip": "VoidClip", "voidclip.struggle": "struggle  [%s]"}
    names = {
        "yellow_wallpaper": "Yellow Wallpaper", "wet_carpet": "Wet Carpet", "ceiling_tile": "Ceiling Tile",
        "backrooms_concrete": "Concrete", "dark_concrete": "Dark Concrete", "warehouse_floor": "Warehouse Floor",
        "industrial_panel": "Industrial Panel", "ceramic_tile": "Ceramic Tile", "pool_tile": "Pool Tile",
        "hotel_carpet": "Hotel Carpet", "hotel_wallpaper": "Hotel Wallpaper", "office_carpet": "Office Carpet",
        "office_wall": "Office Wall", "carnival_stripe": "Carnival Canvas", "substrate": "Substrate",
        "fluorescent_light": "Fluorescent Light", "emergency_light": "Emergency Light", "pipe": "Pipe",
        "dead_computer": "Dead Computer", "console": "Console", "hotel_door": "Hotel Door", "exit_door": "Exit Door",
        "hub_door": "Hub Door", "bacteria_growth": "Black Growth",
        "stained_ceiling_tile": "Stained Ceiling Tile", "ceiling_vent": "Ceiling Vent", "stained_wallpaper": "Stained Wallpaper",
        "rotten_carpet": "Rotten Carpet", "apartment_wallpaper": "Apartment Wallpaper", "apartment_carpet": "Apartment Carpet",
        "linoleum": "Linoleum", "hospital_wall": "Ward Wall", "nursery_wallpaper": "Nursery Wallpaper",
        "playroom_carpet": "Playroom Carpet", "cardboard_box": "Cardboard Box", "parking_line": "Parking Line",
        "terminal_carpet": "Terminal Carpet", "mall_tile": "Mall Tile", "waiting_room_wall": "Waiting Room Wall",
        "locker": "Locker", "chalkboard": "Chalkboard", "outlet": "Outlet", "wall_vent": "Wall Vent", "exit_sign": "Exit Sign",
        "party_carpet": "Party Carpet", "party_wallpaper": "Party Wallpaper", "balloon_red": "Red Balloon",
        "balloon_yellow": "Yellow Balloon", "balloon_blue": "Blue Balloon", "streamer": "Streamer",
        "smiley_decal": "Smiley =)", "party_exit_door": "Party Wallpaper", "party_cake": "Cake",
        "baseplate": "Baseplate", "sky_panel": "Sky", "spawn_pad": "Spawn Pad", "plastic_red": "Red Plastic Brick",
        "plastic_blue": "Blue Plastic Brick", "plastic_yellow": "Yellow Plastic Brick", "plastic_green": "Green Plastic Brick",
        "plastic_grey": "Grey Plastic Brick", "plastic_white": "White Plastic Brick",
        "laundromat_tile": "Laundromat Tile", "washing_machine": "Washing Machine", "stairwell_wall": "Stairwell Wall",
        "raised_floor": "Raised Floor", "server_rack": "Server Rack", "theatre_carpet": "Theatre Carpet",
        "velvet_curtain": "Velvet Curtain", "projector_screen": "Projector Screen",
    }
    for k, v in names.items():
        L[f"block.{NS}.{k}"] = v
    ent = {"bacteria": "Bacteria", "smiler": "Smiler", "crawler": "Crawler", "skin_stealer": "Skin-Stealer",
           "duller": "Duller", "hound": "Hound", "deathmoth": "Deathmoth", "void_phantom": "Phantom",
           "faceling": "Faceling", "thing_on_nine": "The Thing on Level 9", "pool_creature": "Something in the Water",
           "clown": "Clown", "librarian": "Librarian", "redacted": "[REDACTED]", "apparition": "...", "partygoer": "Partygoer",
           "noob": "Noob", "dither": "The Dither"}
    for k, v in ent.items():
        L[f"entity.{NS}.{k}"] = v
        if k != "apparition":
            L[f"item.{NS}.{k}_spawn_egg"] = f"{v} Spawn Egg"
    for k, v in SUBTITLES.items():
        L[f"subtitles.{NS}.{k}"] = v
    L["death.attack.voidclip.taken"] = "%1$s was taken. Nothing was left on the carpet."
    L["death.attack.voidclip.taken.player"] = "%1$s was taken"
    L["death.attack.voidclip.found"] = "%1$s stopped walking"
    L["death.attack.voidclip.found.player"] = "%1$s stopped walking"
    L["death.attack.voidclip.redacted"] = "%1$s █████████"
    L["death.attack.voidclip.redacted.player"] = "%1$s █████████"
    L["death.attack.voidclip.party"] = "%1$s is part of the party now =)"
    L["death.attack.voidclip.party.player"] = "%1$s is part of the party now =)"
    L["death.attack.voidclip.caked"] = "%1$s became the cake =)"
    L["death.attack.voidclip.caked.player"] = "%1$s became the cake =)"
    for key, (t_, d) in ADVANCEMENTS.items():
        L[f"advancements.{NS}.{key}.title"] = t_
        L[f"advancements.{NS}.{key}.description"] = d
    write_json(L, ASSETS, "lang", "en_us.json")


ADVANCEMENTS = {
    "root": ("you noclipped", "You fell out of reality. The carpet is wet."),
    "you_saw_it": ("you saw it", "Look at one of them."),
    "it_saw_you_back": ("it saw you back", "Be held."),
    "you_got_away": ("you got away. this time.", "Struggle free. It won't follow. It will watch."),
    "the_hum_follows_you_home": ("the hum follows you home", "Come back out. Listen."),
    "stop_looking_at_the_corners": ("stop looking at the corners", "There's something in them. There isn't."),
    "you_can_still_hear_it": ("you can still hear it", "Five times now."),
    "there_is_nothing_here": ("there is nothing here", "Level 324."),
}
ADV_EVENT = {"root": "entered"}
ADV_ICON = {"root": "yellow_wallpaper", "you_saw_it": "bacteria_spawn_egg", "it_saw_you_back": "bacteria_growth",
            "you_got_away": "exit_door", "the_hum_follows_you_home": "fluorescent_light",
            "stop_looking_at_the_corners": "dark_concrete", "you_can_still_hear_it": "ceiling_tile",
            "there_is_nothing_here": "pool_tile"}


def advancements():
    for key in ADVANCEMENTS:
        display = {"icon": {"id": f"{NS}:{ADV_ICON[key]}"},
                   "title": {"translate": f"advancements.{NS}.{key}.title"},
                   "description": {"translate": f"advancements.{NS}.{key}.description"},
                   "frame": "goal" if key in ("you_can_still_hear_it", "there_is_nothing_here") else "task",
                   "show_toast": True, "announce_to_chat": False, "hidden": key != "root"}
        adv = {"display": display,
               "criteria": {"e": {"trigger": f"{NS}:event", "conditions": {"event": ADV_EVENT.get(key, key)}}}}
        if key == "root":
            display["background"] = f"{NS}:textures/block/yellow_wallpaper.png"
        else:
            adv["parent"] = f"{NS}:backrooms/root"
        write_json(adv, DATA, "advancement", "backrooms", key + ".json")


def world():
    for name, fog in LEVELS:
        write_json({"has_precipitation": False, "temperature": 0.7, "downfall": 0.0,
                    "effects": {"fog_color": fog, "sky_color": 0, "water_color": 0x6FB4C8, "water_fog_color": 0x2A4A58},
                    "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []},
                   DATA, "worldgen", "biome", name + ".json")
    write_json({"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False,
                "has_ceiling": True, "ambient_light": 0.0, "fixed_time": 6000, "monster_spawn_light_level": 0,
                "monster_spawn_block_light_limit": 0, "piglin_safe": False, "bed_works": False,
                "respawn_anchor_works": False, "has_raids": False, "logical_height": 256, "min_y": 0, "height": 256,
                "infiniburn": "#minecraft:infiniburn_overworld", "effects": f"{NS}:backrooms"},
               DATA, "dimension_type", "the_backrooms.json")
    write_json({"type": f"{NS}:the_backrooms",
                "generator": {"type": f"{NS}:backrooms",
                              "biome_source": {"type": f"{NS}:backrooms", "biomes": [f"{NS}:{n}" for n, _ in LEVELS]}}},
               DATA, "dimension", "the_backrooms.json")

    for n in ("taken", "found", "redacted", "party", "caked"):
        write_json({"message_id": f"{NS}.{n}", "exhaustion": 0.0 if n != "party" else 0.1, "scaling": "never"}, DATA, "damage_type", n + ".json")
    for tag in ("bypasses_armor", "bypasses_shield", "bypasses_effects", "bypasses_resistance", "bypasses_enchantments", "no_knockback"):
        write_json({"values": [f"{NS}:taken", f"{NS}:found", f"{NS}:redacted", f"{NS}:caked"]}, MC_DATA, "tags", "damage_type", tag + ".json")


def shaders():
    for i, amount in enumerate((0.0010, 0.0022, 0.0040), 1):
        write_json({"targets": ["swap"], "passes": [
            {"name": f"{NS}:wrongness", "intarget": "minecraft:main", "outtarget": "swap",
             "uniforms": [{"name": "Amount", "values": [amount]}]},
            {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"}]},
            ASSETS, "shaders", "post", f"wrongness_{i}.json")
    write_json({"blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
                "vertex": "sobel", "fragment": f"{NS}:wrongness", "attributes": ["Position"],
                "samplers": [{"name": "DiffuseSampler"}],
                "uniforms": [
                    {"name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]},
                    {"name": "InSize", "type": "float", "count": 2, "values": [1, 1]},
                    {"name": "OutSize", "type": "float", "count": 2, "values": [1, 1]},
                    {"name": "Time", "type": "float", "count": 1, "values": [0]},
                    {"name": "Amount", "type": "float", "count": 1, "values": [0.001]}]},
               ASSETS, "shaders", "program", "wrongness.json")
    with open(path(ASSETS, "shaders", "program", "wrongness.fsh"), "w") as f:
        f.write("""#version 150

// Barely-there warping. You'd swear the wallpaper pattern moved.
uniform sampler2D DiffuseSampler;
uniform float Time;
uniform float Amount;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    float t = Time * 6.2831853;
    vec2 uv = texCoord;
    uv.x += sin(uv.y * 21.0 + t) * Amount;
    uv.y += cos(uv.x * 15.0 + t) * Amount * 0.6;
    vec3 c = texture(DiffuseSampler, uv).rgb;
    // Faint ghost of the image, offset, as if your eyes aren't quite aligned.
    vec3 g = texture(DiffuseSampler, uv + vec2(Amount * 3.0, 0.0)).rgb;
    fragColor = vec4(mix(c, g, clamp(Amount * 60.0, 0.0, 0.25)), 1.0);
}
""")


def main():
    block_textures()
    entity_textures()
    gui_textures()
    models()
    sounds_json()
    lang()
    advancements()
    world()
    shaders()
    if "--new-sounds" in sys.argv:
        sounds_2_4()
    elif "--no-sounds" not in sys.argv:
        sounds()
    print("assets written to", os.path.normpath(ROOT))


if __name__ == "__main__":
    main()
