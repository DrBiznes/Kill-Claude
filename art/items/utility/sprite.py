"""What the utility items' icons are drawn with (docs/UTILITIES.md). One script per item beside this one, run from the repo
root; needs Pillow.  '.' is transparent. Outline k, the letters are colours below."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
P = {"k": (31, 30, 29), "t": (31, 212, 192), "T": (168, 255, 240), "d": (22, 118, 108), "r": (206, 62, 58), "R": (246, 158, 142),
     "g": (156, 152, 144), "G": (224, 219, 208), "S": (58, 57, 54), "y": (236, 184, 72), "Y": (253, 235, 172), "w": (250, 249, 245),
     "l": (126, 186, 92), "c": (98, 148, 212), "v": (156, 116, 204)}


def item(name, rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), f"{name}: not 16x16"
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), P[ch] + (255,))
    img.save(ASSETS / f"textures/item/{name}.png")
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"killclaude:item/{name}"}}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=2) + "\n")
