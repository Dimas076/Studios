#!/usr/bin/env python3
"""Pasang ikon Beryl. Pakai: python3 tools/apply_beryl_icon.py branding/beryl.png
Ikon: PNG persegi, minimal 512x512. Butuh Pillow (pip install pillow)."""
import os
import re
import sys

from PIL import Image, ImageDraw

RES = "app/src/main/res"
src = Image.open(sys.argv[1]).convert("RGBA")
if src.width != src.height or src.width < 512:
    sys.exit("Ikon harus persegi, minimal 512x512")
transparent = src.getchannel("A").getextrema()[0] < 255


def square(size, scale=1.0, bg=(0, 0, 0, 0)):
    out = Image.new("RGBA", (size, size), bg)
    inner = round(size * scale)
    art = src.resize((inner, inner), Image.LANCZOS)
    off = (size - inner) // 2
    out.alpha_composite(art, (off, off))
    return out


def circle(img):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, img.width - 1, img.height - 1), fill=255)
    out = Image.new("RGBA", img.size)
    out.paste(img, (0, 0), mask)
    return out


# Logo terang di latar gelap penuh: pisahkan logonya jadi lapisan transparan.
logo = None
if not transparent and sum(src.getpixel((2, 2))[:3]) < 60:
    alpha = src.convert("L").point(lambda v: 0 if v < 24 else 255 if v > 232 else v)
    logo = Image.new("RGBA", src.size, (255, 255, 255, 0))
    logo.putalpha(alpha)

if logo is not None:
    fg = Image.new("RGBA", (432, 432), (255, 255, 255, 0))
    inner = round(432 * 0.95)
    fg.alpha_composite(logo.resize((inner, inner), Image.LANCZOS), ((432 - inner) // 2,) * 2)
    fg.save(f"{RES}/drawable-nodpi/ic_launcher_foreground.png")
    # Ikon notifikasi/monochrome: dipotong pas ke logo.
    cut = logo.crop(logo.getchannel("A").getbbox())
    side = round(max(cut.size) * 1.3)
    mono = Image.new("RGBA", (side, side), (255, 255, 255, 0))
    mono.alpha_composite(cut, ((side - cut.width) // 2, (side - cut.height) // 2))
    mono.resize((96, 96), Image.LANCZOS).save(f"{RES}/drawable/ic_brand_notif_studios.png")
    old = f"{RES}/drawable/ic_brand_notif_studios.xml"
    if os.path.exists(old):
        os.remove(old)
else:
    square(432, 0.62 if transparent else 0.72).save(f"{RES}/drawable-nodpi/ic_launcher_foreground.png")
square(512).save(f"{RES}/drawable-nodpi/ic_brand_studios.png")
square(512).save(f"{RES}/drawable-nodpi/ic_launcher_brand_studios.png")
for name, px in dict(mdpi=48, hdpi=72, xhdpi=96, xxhdpi=144, xxxhdpi=192).items():
    img = square(px, bg=(255, 255, 255, 255))
    img.save(f"{RES}/mipmap-{name}/ic_launcher.webp", lossless=True)
    circle(img).save(f"{RES}/mipmap-{name}/ic_launcher_round.webp", lossless=True)

if not transparent:
    # Warna latar adaptive icon diambil dari pojok ikon.
    r, g, b, _ = src.getpixel((2, 2))
    path = f"{RES}/drawable/ic_launcher_background.xml"
    with open(path) as f:
        xml = f.read()
    with open(path, "w") as f:
        f.write(re.sub(r"#[0-9A-Fa-f]{8}", f"#FF{r:02X}{g:02X}{b:02X}", xml))
else:
    # Siluet putih untuk monochrome/notifikasi, menggantikan vektor lama.
    art = square(192, 0.66)
    mono = Image.new("RGBA", art.size, (255, 255, 255, 0))
    mono.putalpha(art.getchannel("A"))
    mono.save(f"{RES}/drawable/ic_brand_notif_studios.png")
    old = f"{RES}/drawable/ic_brand_notif_studios.xml"
    if os.path.exists(old):
        os.remove(old)

# Alias launcher default memakai adaptive icon.
path = "app/src/main/AndroidManifest.xml"
with open(path, encoding="utf-8") as f:
    manifest = f.read()
with open(path, "w", encoding="utf-8") as f:
    f.write(manifest.replace("@drawable/ic_launcher_brand_studios", "@mipmap/ic_launcher"))

print("Ikon terpasang." + ("" if transparent or logo is not None else " Catatan: monochrome tidak diubah (ikon tidak transparan)."))
