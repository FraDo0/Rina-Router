#!/usr/bin/env python3
"""Regenerate the Rina Route launcher icons from the source logo.

Source : design/Rina-Router.png (1024x1024, transparent PNG).
Output : app/src/main/res/mipmap-<density>/{ic_launcher,ic_launcher_round,
         ic_launcher_background,ic_launcher_foreground,ic_logo}.png
         play-store-icon-512.png (repo root, Play Console icon)

Requires Pillow:  python3 -m pip install pillow
Run from the repo root:  python3 tools/generate_launcher_icons.py
"""

import os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "design", "Rina-Router.png")
RES = os.path.join(ROOT, "Rina Route", "app", "src", "main", "res")
PLAY_ICON = os.path.join(ROOT, "play-store-icon-512.png")

DENSITIES = [("mdpi", 1), ("hdpi", 1.5), ("xhdpi", 2), ("xxhdpi", 3), ("xxxhdpi", 4)]

LEGACY_DP = 48    # legacy launcher bitmap
ADAPTIVE_DP = 108 # adaptive icon canvas
ART_DP = 96       # artwork size inside the adaptive canvas (fills the 72dp mask region)

MONO_THRESHOLD = 120  # luminance above the dark field that counts as emblem
MONO_MARGIN = 0.08    # crop the tile's bright rim away (fraction of the tile)

PLAY_SIZE = 512  # Play Console icon asset


def circle_mask(size):
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    return mask


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, "PNG", optimize=True)
    print(" ", os.path.relpath(path, RES), img.size)


def monochrome_mask(tile):
    """Silhouette of the emblem + ring for Android 13+ themed icons.

    The artwork is a rounded-square tile whose border is a bright rim. For the
    themed (monochrome) layer only the ring and the emblem matter, so the rim
    is cropped away and everything brighter than the dark field is kept.
    """
    w, h = tile.size
    px = tile.load()
    margin = int(w * MONO_MARGIN)
    mask = Image.new("L", (w, h), 0)
    mp = mask.load()
    for y in range(h):
        for x in range(w):
            if x < margin or x >= w - margin or y < margin or y >= h - margin:
                continue
            r, g, b, a = px[x, y]
            if a >= 40 and (0.2126 * r + 0.7152 * g + 0.0722 * b) >= MONO_THRESHOLD:
                mp[x, y] = 255
    mask = mask.filter(ImageFilter.GaussianBlur(radius=max(1.0, w * 0.003)))
    return mask.point(lambda v: 255 if v >= 140 else 0)


def main():
    src = Image.open(SRC).convert("RGBA")
    alpha = src.getchannel("A")
    bbox = alpha.point(lambda p: 255 if p > 8 else 0).getbbox()
    if bbox is None:
        raise SystemExit("source logo is fully transparent")
    tile = src.crop(bbox)  # drop the transparent margin around the artwork
    print("artwork cropped to:", tile.size)

    mono = monochrome_mask(tile)

    for name, d in DENSITIES:
        folder = os.path.join(RES, "mipmap-" + name)

        legacy = int(round(LEGACY_DP * d))
        art = tile.resize((legacy, legacy), Image.LANCZOS)
        save(art, os.path.join(folder, "ic_launcher.png"))

        # In-app logo: the same tight crop under its own name, so the
        # adaptive-icon XML in mipmap-anydpi-v26 cannot shadow the bitmap
        # when the UI loads it with painterResource().
        save(art, os.path.join(folder, "ic_logo.png"))

        round_art = art.copy()
        round_art.putalpha(
            Image.composite(round_art.getchannel("A"), Image.new("L", (legacy, legacy), 0), circle_mask(legacy))
        )
        save(round_art, os.path.join(folder, "ic_launcher_round.png"))

        canvas = int(round(ADAPTIVE_DP * d))
        inner = int(round(ART_DP * d))

        foreground = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        save(foreground, os.path.join(folder, "ic_launcher_foreground.png"))

        background = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        art_layer = tile.resize((inner, inner), Image.LANCZOS)
        background.paste(art_layer, ((canvas - inner) // 2, (canvas - inner) // 2), art_layer)
        save(background, os.path.join(folder, "ic_launcher_background.png"))

        # themed icon layer: white glyph on transparency (the system tints it)
        themed = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        glyph = Image.new("RGBA", (inner, inner), (255, 255, 255, 0))
        glyph.putalpha(mono.resize((inner, inner), Image.LANCZOS))
        themed.paste(glyph, ((canvas - inner) // 2, (canvas - inner) // 2), glyph)
        save(themed, os.path.join(folder, "ic_launcher_monochrome.png"))

    # Play Store icon: the whole source canvas - transparent margin included -
    # scaled to 512x512, which is the layout the existing asset uses.
    play = src.resize((PLAY_SIZE, PLAY_SIZE), Image.LANCZOS)
    play.save(PLAY_ICON, "PNG", optimize=True)
    print(" ", os.path.relpath(PLAY_ICON, ROOT), play.size)


if __name__ == "__main__":
    main()
