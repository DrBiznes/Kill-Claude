"""Draws the water tower's staves (docs/layers/onboarding/MONUMENT.md): bare, with an iron hoop, and with a hoop in each of
the sixteen colours. Textures, models and the blockstate.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/blocks/tank_stave.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
WOOD = (190, 148, 92)
HOOPS = {
    "iron": (42, 40, 44),
    "white": (232, 236, 236), "orange": (241, 118, 19), "magenta": (189, 68, 179), "light_blue": (58, 175, 217),
    "yellow": (248, 197, 39), "lime": (112, 185, 25), "pink": (237, 141, 172), "gray": (118, 126, 132),
    "light_gray": (160, 160, 150), "cyan": (21, 137, 145), "purple": (121, 42, 172), "blue": (53, 57, 157),
    "brown": (114, 71, 40), "green": (84, 109, 27), "red": (176, 46, 38), "black": (20, 21, 25),
}


def shade(c, by):
    return tuple(max(0, min(255, int(v * by))) for v in c)


def stave(hoop):
    """Four boards a block, each with its own tone, a dark joint and a lit edge. The hoop is four texels, rivetted."""
    img = Image.new("RGBA", (16, 16))
    tones = (1.0, 0.88, 1.08, 0.94)
    for y in range(16):
        for x in range(16):
            board, at = x // 4, x % 4
            grain = 1 + (((x * 5 + (y // 3) * 11 + board * 7) % 5) - 2) * 0.03
            by = tones[board] * grain
            if at == 0:
                by *= 0.62
            elif at == 1:
                by *= 1.08
            c = shade(WOOD, by)
            if hoop is not None and 6 <= y <= 9:
                c = shade(hoop, {6: 1.25, 7: 1.0, 8: 1.0, 9: 0.72}[y])
                if y == 7 and x % 8 == 2:
                    c = shade(hoop, 0.6)
            elif hoop is not None and y == 10:
                c = shade(c, 0.6)
            img.putpixel((x, y), c + (255,))
    return img


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8", newline="\n")


def main():
    textures = ASSETS / "textures/block"
    variants = {}
    for band, colour in [("none", None), *HOOPS.items()]:
        name = f"tank_stave_{band}"
        stave(colour).save(textures / f"{name}.png")
        write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {
            "side": f"killclaude:block/{name}", "end": "killclaude:block/tank_stave_none"}})
        variants[f"band={band}"] = {"model": f"killclaude:block/{name}"}
    write(ASSETS / "blockstates/tank_stave.json", {"variants": variants})


main()
