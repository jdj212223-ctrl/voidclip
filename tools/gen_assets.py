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


def block_textures():
    out = {}
    # Level 0: the yellow. Faint chevrons, the damp creeping up from the floor.
    t = base((198, 180, 92), noise=3, seed=1)
    for y in range(16):
        for x in range(16):
            if (x + (y // 2)) % 6 == 0:
                t[y, x, :3] -= (14, 12, 6)
            if (x - (y // 2)) % 6 == 0:
                t[y, x, :3] -= (8, 7, 3)
    t = blotch(t, (11, 15), 6, (-28, -28, -18), 2)
    out["yellow_wallpaper"] = t

    t = base((152, 132, 68), noise=11, seed=3)
    t = blotch(t, (4, 5), 5, (-30, -28, -14), 4)
    t = blotch(t, (12, 11), 4, (-22, -22, -10), 5)
    out["wet_carpet"] = t

    t = base((224, 221, 203), noise=3, seed=6)
    r = rng(7)
    for _ in range(14):
        x, y = r.integers(1, 15, 2)
        t[y, x, :3] -= 40
    t[0, :, :3] -= 30
    t[:, 0, :3] -= 30
    out["ceiling_tile"] = t

    def panel(inner, frame=(196, 196, 190)):
        p = base(frame, noise=2, seed=8)
        p[2:14, 2:14, :3] = inner
        p[2:14, 7:9, :3] = np.array(inner) * 0.93
        return p

    out["fluorescent_light"] = panel((255, 255, 246))
    out["fluorescent_light_off"] = panel((118, 118, 114))
    out["emergency_light"] = panel((255, 52, 40), frame=(60, 20, 18))
    out["emergency_light_off"] = panel((70, 16, 14), frame=(60, 20, 18))

    out["backrooms_concrete"] = blotch(base((138, 136, 130), noise=8, seed=9), (5, 9), 4, (-12, -12, -12), 10)
    out["dark_concrete"] = base((52, 50, 47), noise=6, seed=11)
    t = base((118, 116, 110), noise=7, seed=12)
    t[7:9, :, :3] = (170, 150, 60)
    out["warehouse_floor"] = t

    t = base((90, 97, 101), noise=4, seed=13)
    t[:, 0, :3] -= 25
    t[0, :, :3] -= 25
    t[:, 15, :3] += 12
    t[15, :, :3] += 12
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t[y, x, :3] = (160, 165, 168)
    out["industrial_panel"] = t

    t = base((236, 236, 230), noise=2, seed=14)
    for i in range(0, 16, 4):
        t[i, :, :3] = (196, 196, 190)
        t[:, i, :3] = (196, 196, 190)
    out["ceramic_tile"] = t

    t = base((168, 214, 226), noise=3, seed=15)
    for i in range(0, 16, 2):
        t[i, :, :3] = (226, 236, 238)
        t[:, i, :3] = (226, 236, 238)
    out["pool_tile"] = t

    t = base((118, 24, 30), noise=5, seed=16)
    for y in range(16):
        for x in range(16):
            if abs((x % 8) - 4) + abs((y % 8) - 4) == 3:
                t[y, x, :3] = (178, 140, 62)
    out["hotel_carpet"] = t

    t = base((194, 174, 140), noise=3, seed=17)
    for y in range(16):
        for x in range(16):
            d = abs((x % 8) - 4) + abs(((y + 4) % 8) - 4)
            if d in (2, 3):
                t[y, x, :3] += 12
    out["hotel_wallpaper"] = t

    t = base((84, 91, 104), noise=9, seed=18)
    out["office_carpet"] = t
    out["office_wall"] = base((206, 206, 199), noise=3, seed=19)

    t = np.zeros((16, 16, 4), float)
    t[..., 3] = 255
    for x in range(16):
        t[:, x, :3] = (204, 30, 34) if (x // 4) % 2 == 0 else (236, 230, 220)
    t[..., :3] += rng(20).normal(0, 4, (16, 16, 1))
    out["carnival_stripe"] = t

    out["substrate"] = base((7, 7, 8), noise=2, seed=21)

    t = base((112, 116, 118), noise=3, seed=22)
    for x in range(16):
        shade = 1.0 - abs(x - 6) / 14
        t[:, x, :3] *= 0.75 + 0.4 * shade
    t[3, :, :3] -= 20
    t[12, :, :3] -= 20
    out["pipe_side"] = t
    t = base((70, 72, 74), noise=3, seed=23)
    yy, xx = np.mgrid[0:16, 0:16]
    rr = np.sqrt((xx - 7.5) ** 2 + (yy - 7.5) ** 2)
    t[(rr > 4) & (rr < 7.5)] = (120, 124, 126, 255)
    out["pipe_end"] = t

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

    textures = {
        "bacteria": skin((12, 12, 12), 3, 40, bacteria_face),
        "duller": skin((108, 108, 102), 6, 43, eyes((40, 40, 38))),
        "faceling": skin((20, 20, 20), 2, 44),
        "void_phantom": skin((200, 210, 222), 6, 45, phantom),
        "clown": skin((240, 238, 230), 4, 46, clown_face),
        "librarian": skin((42, 30, 20), 5, 47, librarian),
        "redacted": skin((2, 2, 2), 1, 48),
        "apparition": skin((0, 0, 0), 0, 49),
        # Hound head front at u 8..14, v 30..36.
        "hound": skin((26, 22, 20), 5, 50, lambda i: (i[32, 9].__setitem__(slice(0, 3), (200, 20, 10)),
                                                      i[32, 12].__setitem__(slice(0, 3), (200, 20, 10)))),
        "crawler": skin((58, 47, 40), 9, 51),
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
    save("bacteria_ambient", clicks + static_, 0.7)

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

    n = int(SR * 2.2)
    wh = np.zeros(n)
    r = rng(23)
    for _ in range(9):
        s = int(r.integers(0, n - 6000))
        L = int(r.integers(2500, 6000))
        lo = r.uniform(800, 1800)
        seg = band(r.normal(0, 1, L), lo, lo * 2.2) * np.sin(np.linspace(0, np.pi, L)) ** 2
        wh[s:s + L] += seg
    save("phantom_whisper", wh, 0.5)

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


SOUND_NAMES = ["ambient_hum", "distant_hum", "light_buzz", "noclip_glitch", "noclip_thud", "noclip_standup",
               "ui_rustle", "fizzle", "bacteria_ambient", "bacteria_grab", "bacteria_rip", "heartbeat",
               "smiler_vanish", "crawler_scrape", "hound_growl", "moth_flutter", "phantom_whisper", "clown_music",
               "thing_breath", "redacted_sting", "pipe_drip", "pipe_flow", "exit_door"]
STREAMED = {"ambient_hum", "clown_music"}
SUBTITLES = {
    "ambient_hum": "Fluorescent hum", "distant_hum": "Something hums, far away", "light_buzz": "Light buzzes",
    "noclip_glitch": "Reality slips", "noclip_thud": "Heavy thud", "noclip_standup": "Getting up",
    "ui_rustle": "Rustling", "fizzle": "Light refuses", "bacteria_ambient": "Wet clicking",
    "bacteria_grab": "Something grabs", "bacteria_rip": "Tearing", "heartbeat": "Heartbeat",
    "smiler_vanish": "A smile goes out", "crawler_scrape": "Scraping in the pipes", "hound_growl": "Growling",
    "moth_flutter": "Fluttering", "phantom_whisper": "Whispering", "clown_music": "Carnival music",
    "thing_breath": "Breathing", "redacted_sting": "[REDACTED]", "pipe_drip": "Dripping", "pipe_flow": "Water in the pipes",
    "exit_door": "Heavy door",
}


# =============================================================================== json

SIMPLE = ["yellow_wallpaper", "wet_carpet", "ceiling_tile", "backrooms_concrete", "dark_concrete", "warehouse_floor",
          "industrial_panel", "ceramic_tile", "pool_tile", "hotel_carpet", "hotel_wallpaper", "office_carpet",
          "office_wall", "carnival_stripe", "substrate"]
LIGHTS = ["fluorescent_light", "emergency_light"]
FACING = ["dead_computer", "console"]
DOORS = ["hotel_door", "exit_door", "hub_door"]
EGGS = ["bacteria", "smiler", "crawler", "skin_stealer", "duller", "hound", "deathmoth", "void_phantom", "faceling",
        "thing_on_nine", "pool_creature", "clown", "librarian", "redacted"]
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}

LEVELS = [  # (biome, fog colour) in BackroomsLevel order
    ("level_0", 0xB8A659), ("level_1", 0x4A4C4E), ("level_2", 0x2E2A26), ("level_3", 0x1F1F22), ("level_4", 0x8E8F86),
    ("level_5", 0x5A3A30), ("level_6", 0x070707), ("level_7", 0x030303), ("level_8", 0x0A0908), ("level_9", 0x000000),
    ("level_10", 0x05060A), ("level_11", 0x3B3D40), ("level_37", 0xD8CE8E), ("level_94", 0x0E0807),
    ("level_188", 0x2B2015), ("level_324", 0xE6E2C6), ("level_999", 0x020A04), ("level_3999", 0xB8A659),
    ("level_end", 0x1A0000), ("hub", 0x6B6658),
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
        top = b("dead_computer_top") if n == "dead_computer" else b("console_side")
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
    write_json({"variants": {"": {"model": b("bacteria_growth")}}}, bs, "bacteria_growth.json")
    write_json({"parent": "minecraft:block/carpet", "render_type": "minecraft:cutout",
                "textures": {"wool": b("bacteria_growth"), "particle": b("bacteria_growth")}}, bm, "bacteria_growth.json")
    write_json({"parent": b("bacteria_growth")}, im, "bacteria_growth.json")
    for e in EGGS:
        write_json({"parent": "minecraft:item/template_spawn_egg"}, im, e + "_spawn_egg.json")

    loot = os.path.join(DATA, "loot_table", "blocks")
    for n in SIMPLE[:-1] + LIGHTS + FACING + ["pipe"]:
        write_json({"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
                    "entries": [{"type": "minecraft:item", "name": f"{NS}:{n}"}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, loot, n + ".json")


def sounds_json():
    sj = {n: {"subtitle": f"subtitles.{NS}.{n}",
              "sounds": [{"name": f"{NS}:{n}", "stream": n in STREAMED}]} for n in SOUND_NAMES}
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
    }
    for k, v in names.items():
        L[f"block.{NS}.{k}"] = v
    ent = {"bacteria": "Bacteria", "smiler": "Smiler", "crawler": "Crawler", "skin_stealer": "Skin-Stealer",
           "duller": "Duller", "hound": "Hound", "deathmoth": "Deathmoth", "void_phantom": "Phantom",
           "faceling": "Faceling", "thing_on_nine": "The Thing on Level 9", "pool_creature": "Something in the Water",
           "clown": "Clown", "librarian": "Librarian", "redacted": "[REDACTED]", "apparition": "..."}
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

    for n in ("taken", "found", "redacted"):
        write_json({"message_id": f"{NS}.{n}", "exhaustion": 0.0, "scaling": "never"}, DATA, "damage_type", n + ".json")
    for tag in ("bypasses_armor", "bypasses_shield", "bypasses_effects", "bypasses_resistance", "bypasses_enchantments", "no_knockback"):
        write_json({"values": [f"{NS}:taken", f"{NS}:found", f"{NS}:redacted"]}, MC_DATA, "tags", "damage_type", tag + ".json")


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
    if "--no-sounds" not in sys.argv:
        sounds()
    print("assets written to", os.path.normpath(ROOT))


if __name__ == "__main__":
    main()
