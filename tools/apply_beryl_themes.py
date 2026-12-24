#!/usr/bin/env python3
"""Ganti logo di semua tema ikon dengan logo Beryl.
Jalankan dari root repo: python3 tools/apply_beryl_themes.py  (butuh Pillow dan numpy)."""
import glob
import os

import numpy as np
from PIL import Image, ImageChops, ImageFilter

RES = "app/src/main/res"
SIZES = dict(mdpi=108, hdpi=162, xhdpi=216, xxhdpi=324, xxxhdpi=432)
N = 432

src = Image.open("branding/beryl.png").convert("L").point(
    lambda v: 0 if v < 24 else 255 if v > 232 else v
)
shape = src.crop(src.getbbox())


def mask(width):
    height = round(shape.height * width / shape.width)
    out = Image.new("L", (N, N), 0)
    out.paste(shape.resize((width, height), Image.LANCZOS), ((N - width) // 2, (N - height) // 2))
    return out


def gradient(top, bottom):
    """Gradasi vertikal RGBA selebar area logo."""
    column = Image.new("RGBA", (1, N))
    for y in range(N):
        t = min(max((y - 136) / 160, 0), 1)
        column.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)))
    return column.resize((N, N))


def layer(m, fill):
    out = fill.copy()
    out.putalpha(ImageChops.multiply(fill.getchannel("A"), m))
    return out


def solid(rgb, alpha, m):
    return layer(m, Image.new("RGBA", (N, N), rgb + (alpha,)))


def erase(img, box=(104, 138, 330, 308)):
    """Hapus logo lama: isi area di dalam bentuk ikon dengan warna sekitarnya."""
    data = np.array(img, dtype=np.float32)
    inside = img.getchannel("A").point(lambda v: 255 if v > 250 else 0)
    hole = np.array(inside.filter(ImageFilter.MinFilter(25))) > 0
    area = np.zeros_like(hole)
    left, top, right, bottom = box
    area[top:bottom, left:right] = True
    hole &= area
    data[hole] = data[~hole & (data[..., 3] > 250)].mean(axis=0)
    for _ in range(6000):
        avg = (
            np.roll(data, 1, 0) + np.roll(data, -1, 0) + np.roll(data, 1, 1) + np.roll(data, -1, 1)
        ) / 4
        data[hole] = avg[hole]
    img.paste(Image.fromarray(data.round().astype(np.uint8), "RGBA"))


NEON = dict(cyan=(0, 220, 255), violet=(165, 60, 255), silver=(190, 195, 225))

for path in sorted(glob.glob(f"{RES}/mipmap-xxxhdpi/ic_*_foreground.png")):
    name = os.path.basename(path)[3 : -len("_foreground.png")]
    img = Image.open(path).convert("RGBA")
    m = mask(208)
    if name == "monochrome":
        img = Image.new("RGBA", (N, N))
        m = mask(240)
    else:
        erase(img)

    shadow = m.filter(ImageFilter.GaussianBlur(6))
    shadow = ImageChops.offset(shadow, 0, 5)
    if "neon" in name:
        color = NEON[name.rsplit("_", 1)[1]]
        glow = m.filter(ImageFilter.GaussianBlur(9)).point(lambda v: min(255, v * 2))
        img.alpha_composite(solid(color, 140, glow))
        img.alpha_composite(layer(m, gradient((255, 255, 255, 255), (214, 220, 240, 255))))
    else:
        img.alpha_composite(solid((0, 0, 0), 90 if name == "monochrome" else 55, shadow))
        if name == "monochrome":
            fill = gradient((45, 45, 45, 255), (8, 8, 8, 255))
        elif name.endswith("glass_dark") and "clear" not in name:
            fill = gradient((232, 36, 66, 255), (150, 48, 64, 255))
        else:
            fill = gradient((255, 255, 255, 255), (255, 255, 255, 190))
        img.alpha_composite(layer(m, fill))

    for density, size in SIZES.items():
        img.resize((size, size), Image.LANCZOS).save(
            f"{RES}/mipmap-{density}/ic_{name}_foreground.png", optimize=True
        )

# Lapisan "themed icon" Android untuk varian glass dan neon.
mono = solid((255, 255, 255), 255, mask(208))
for density, size in SIZES.items():
    mono.resize((size, size), Image.LANCZOS).save(
        f"{RES}/mipmap-{density}/ic_glass_monochrome.png", optimize=True
    )
print("Semua tema ikon diperbarui.")
