"""Paints the placeholder radiating coax (the leaky feeder, 2026-11-20; maintainer: thicker than coax, teal, not glowing).

The block texture is in the 3 px layout of tools/wire_assets.py: the jacket's four sides are 7 x 3 strips at rows 0, 3,
6 and 9, the end cap 3 x 3 at (7, 0), the middle cube's six faces in x 10..16, y 0..9. A teal jacket, shaded across
each strip, with the dark slots of a radiating cable every few pixels along it. The item icon is the maintainer's coax
icon recoloured teal. Writes textures/block/radiating_coax.png, textures/item/radiating_coax_icon.png and
models/item/radiating_coax.json. Both are placeholders until the maintainer draws them (doc/ModelDesignBounty.md).

    pip install pillow
    python tools/radiating_coax_texture.py
    python tools/wire_assets.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/radiocraft"

TEAL = (38, 140, 132)
SLOT = (14, 48, 46)


def shade(colour, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in colour) + (255,)


def block_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    across = (1.15, 1.0, 0.8)  # Light on the near edge of each strip, darker on the far one.
    for side in range(4):
        top = side * 3
        light = (1.05, 0.95, 0.9, 0.85)[side]
        for x in range(7):
            for y in range(3):
                colour = shade(TEAL, across[y] * light)
                if y == 1 and x % 3 == 1:  # The slots in the shield, down the middle of the jacket.
                    colour = SLOT + (255,)
                img.putpixel((x, top + y), colour)
    for x in range(3):  # End cap: jacket round a copper core.
        for y in range(3):
            img.putpixel((7 + x, y), (184, 115, 51, 255) if (x, y) == (1, 1) else shade(TEAL, 0.75))
    for i, (fx, fy) in enumerate([(10, 0), (13, 0), (10, 3), (13, 3), (10, 6), (13, 6)]):  # Middle cube faces.
        for x in range(3):
            for y in range(3):
                img.putpixel((fx + x, fy + y), shade(TEAL, across[y] * (1.0 - 0.05 * i)))
    img.save(ASSETS / "textures/block/radiating_coax.png")


def item_icon():
    src = Image.open(ASSETS / "textures/item/coax_wire_icon.png").convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    lums = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b, a in src.getdata() if a > 0]
    top = max(lums) if lums else 1.0
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            r, g, b, a = src.getpixel((x, y))
            if a == 0:
                continue
            lum = (0.299 * r + 0.587 * g + 0.114 * b) / top
            out.putpixel((x, y), shade(TEAL, 0.45 + 0.9 * lum)[:3] + (a,))
    out.save(ASSETS / "textures/item/radiating_coax_icon.png")
    with open(ASSETS / "models/item/radiating_coax.json", "w", newline="\n") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "radiocraft:item/radiating_coax_icon"}}, f, indent=2)


block_texture()
item_icon()
print("radiating coax texture, item icon and item model written")
