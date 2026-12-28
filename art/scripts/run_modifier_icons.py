"""The pictures of the run modifiers (docs/MODIFIERS.md): 16 x 16, one for each, drawn here so they can be drawn again.

    python3 art/scripts/run_modifier_icons.py

Writes src/main/resources/assets/killclaude/textures/gui/run_modifier/<id>.png.
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude/textures/gui/run_modifier"

# Greed: one gold coin with a keyhole in it. What is in the chest is locked away from everybody but one.
GREED = [
    "................",
    ".....oooooo.....",
    "...oohhhhhhoo...",
    "..ohhggggggggo..",
    "..ohgggkkgggdo..",
    ".ohgggkkkkgggdo.",
    ".ohgggkkkkgggdo.",
    ".ohggggkkggggdo.",
    ".ohggggkkggggdo.",
    ".ohgggkkkkgggdo.",
    ".ohgggkkkkgggdo.",
    "..oggggggggddo..",
    "..ogggggggdddo..",
    "...oodddddddo...",
    ".....oooooo.....",
    "................",
]
COLOURS = {
    ".": (0, 0, 0, 0),
    "o": (0x5A, 0x3A, 0x10, 255),
    "h": (0xFF, 0xE8, 0x8A, 255),
    "g": (0xFF, 0xC2, 0x1E, 255),
    "d": (0xC8, 0x86, 0x10, 255),
    "k": (0x3A, 0x24, 0x08, 255),
}


def draw(name, rows):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y)
        for x, c in enumerate(row):
            image.putpixel((x, y), COLOURS[c])
    OUT.mkdir(parents=True, exist_ok=True)
    image.save(OUT / f"{name}.png")


if __name__ == "__main__":
    draw("greed", GREED)
