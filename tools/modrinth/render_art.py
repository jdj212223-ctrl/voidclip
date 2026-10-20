"""Renders VoidClip's Modrinth art: a raycast Level 0 corridor. Needs numpy + pillow."""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = os.path.dirname(os.path.abspath(__file__))
FONT = "/System/Library/Fonts/Supplemental/Courier New Bold.ttf"


def corridor(w, h, seed=3, end=34.0):
    rng = np.random.default_rng(seed)
    ys, xs = np.mgrid[0:h, 0:w]
    f = 0.9 * h
    dx = (xs - w / 2) / f
    dy = -(ys - h * 0.46) / f
    # Too wide, too tall: walls at x=±1.6, floor -1, ceiling +1.9
    with np.errstate(divide="ignore", invalid="ignore"):
        tw = np.where(np.abs(dx) > 1e-6, 1.6 / np.abs(dx), np.inf)
        tf = np.where(dy < 0, -1.0 / dy, np.inf)
        tc = np.where(dy > 0, 1.9 / dy, np.inf)
    t = np.minimum(np.minimum(tw, tf), np.minimum(tc, end))
    hx, hy, hz = dx * t, dy * t, t
    img = np.zeros((h, w, 3))

    wall = (t == tw) & (t < end)
    floor = (t == tf) & (t < end)
    ceil = (t == tc) & (t < end)
    back = t >= end

    stripe = (np.floor(hz * 3 + hy * 1.5) % 6 == 0)
    img[wall] = [198, 180, 92]
    img[wall & stripe] = [184, 167, 85]
    img[wall] *= (1 - 0.25 * np.clip((-0.4 - hy[wall]) / 0.6, 0, 1))[:, None]  # damp creeping up

    img[floor] = [150, 131, 68]
    img[floor] *= (0.85 + 0.15 * rng.random(floor.sum()))[:, None]

    img[ceil] = [222, 219, 202]
    grid = (np.abs(((hz * 2) % 1) - 0.5) < 0.03) | (np.abs(((hx * 2) % 1) - 0.5) < 0.03)
    img[ceil & grid] = [190, 188, 172]
    light = ceil & (np.abs(hx) < 0.45) & (((hz + 1) % 4) < 1.2)
    img[light] = [255, 255, 246]

    img[back] = [198, 180, 92]
    door = back & (np.abs(hx) < 0.55) & (hy < 0.6)
    img[door] = [6, 6, 6]

    # light falloff + yellow haze with distance
    lit = 0.78 + 0.22 * np.cos(2 * np.pi * (hz + 0.4) / 4)
    lit[light] = 1.25
    img *= lit[..., None]
    fog = np.clip(t / end, 0, 1)[..., None] ** 1.3
    img = img * (1 - fog * 0.75) + np.array([120, 108, 56]) * fog * 0.75
    img[door] = [5, 5, 5]

    img += rng.normal(0, 6, img.shape)  # grain
    r = np.sqrt(((xs - w / 2) / (w / 2)) ** 2 + ((ys - h / 2) / (h / 2)) ** 2)
    img *= (1 - 0.65 * np.clip((r - 0.55) / 0.8, 0, 1) ** 1.5)[..., None]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def title(im, text, size, y, sub=None):
    d = ImageDraw.Draw(im)
    font = ImageFont.truetype(FONT, size)
    tw = d.textlength(text, font=font)
    x = (im.width - tw) / 2
    glow = Image.new("RGBA", im.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.text((x, y), text, font=font, fill=(0, 0, 0, 220))
    im.paste(glow.filter(ImageFilter.GaussianBlur(size // 6)), (0, 0), glow.filter(ImageFilter.GaussianBlur(size // 6)))
    d.text((x - 3, y), text, font=font, fill=(255, 60, 60))   # chromatic split
    d.text((x + 3, y), text, font=font, fill=(60, 220, 255))
    d.text((x, y), text, font=font, fill=(245, 240, 215))
    if sub:
        sf = ImageFont.truetype(FONT, size // 4)
        sw = d.textlength(sub, font=sf)
        sx, sy = (im.width - sw) / 2, y + size * 1.15
        shadow = Image.new("RGBA", im.size, (0, 0, 0, 0))
        ImageDraw.Draw(shadow).text((sx, sy), sub, font=sf, fill=(0, 0, 0, 255))
        shadow = shadow.filter(ImageFilter.GaussianBlur(6))
        im.paste(shadow, (0, 0), shadow)
        im.paste(shadow, (0, 0), shadow)
        d.text((sx, sy), sub, font=sf, fill=(245, 238, 206))


def main():
    banner = corridor(1920, 1080)
    title(banner, "VOIDCLIP", 190, 120, "it is never quiet here")
    banner.save(os.path.join(OUT, "banner.png"))

    icon = corridor(512, 512, seed=5, end=22.0)
    icon.save(os.path.join(OUT, "icon.png"))

    gallery = corridor(1920, 1080, seed=9, end=60.0)
    title(gallery, "LEVEL 0", 120, 800, "the carpet is wet. the lights hum. you are alone. mostly.")
    gallery.save(os.path.join(OUT, "gallery_level0.png"))
    print("written to", OUT)


if __name__ == "__main__":
    main()
