"""The logos the game shows while it starts (client/loading/Startup, docs/HUD_AND_UI.md §6e).

    python art/gui/loading_logos.py [the trailer at 1.6 seconds] [and at 4.2]

Writes src/main/resources/assets/killclaude/textures/gui/loading/{studio,publisher,mojang}.png. Pixel art, all three. The game draws these at whole multiples of their size, so every pixel stays square.
The two that are not ours are made again only
when the stills are given. Needs Pillow. Edit this script, not the PNGs.
"""
import sys
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude/textures/gui/loading"

CLAY, CLAY_DARK, CLAY_LIGHT = (217, 119, 87, 255), (168, 82, 58, 255), (240, 162, 131, 255)
IVORY, INK, GREY = (250, 249, 245, 255), (43, 42, 39, 255), (138, 133, 124, 255)

# Capitals, 5 wide and 7 high.
FONT = {
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "B": ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."],
    "C": [".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."],
    "D": ["####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "F": ["#####", "#....", "#....", "####.", "#....", "#....", "#...."],
    "G": [".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."],
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "M": ["#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"],
    "N": ["#...#", "##..#", "#.#.#", "#.#.#", "#..##", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "W": ["#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    "'": ["..#..", "..#..", ".#...", ".....", ".....", ".....", "....."],
    "!": ["..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#.."],
    " ": ["....."] * 7,
}


def width(text, size, gap=1):
    return len(text) * 5 * size + (len(text) - 1) * gap * size


def write(img, x, y, text, size, colour, gap=1, shadow=None):
    """Top left at x, y. Each pixel of a letter is a square of {@code size}."""
    for letter in text:
        for row, line in enumerate(FONT[letter]):
            for col, mark in enumerate(line):
                if mark != "#":
                    continue
                for dy in range(size):
                    for dx in range(size):
                        px, py = x + col * size + dx, y + row * size + dy
                        if shadow:
                            img.putpixel((px + size, py + size), shadow)
        x += (5 + gap) * size
    return x


def text(img, x, y, words, size, colour, gap=1, shadow=None):
    if shadow:
        write(img, x, y, words, size, colour, gap, shadow)
    at = x
    for letter in words:
        for row, line in enumerate(FONT[letter]):
            for col, mark in enumerate(line):
                if mark == "#":
                    for dy in range(size):
                        for dx in range(size):
                            img.putpixel((at + col * size + dx, y + row * size + dy), colour)
        at += (5 + gap) * size


def centred(img, y, words, size, colour, gap=1, shadow=None, middle=None):
    middle = img.width // 2 if middle is None else middle
    text(img, middle - width(words, size, gap) // 2, y, words, size, colour, gap, shadow)


def box(img, x0, y0, x1, y1, colour, corner=3):
    """A rectangle with its corners cut in steps."""
    for y in range(y0, y1):
        edge = min(y - y0, y1 - 1 - y)
        cut = max(0, corner - edge)
        for x in range(x0 + cut, x1 - cut):
            img.putpixel((x, y), colour)


def studio():
    """You're Absolutely Right! Games: what Claude says, in a speech bubble, as a company."""
    img = Image.new("RGBA", (160, 104), (0, 0, 0, 0))
    # The shadow and the tail first, then the bubble over them, with a lighter top edge.
    box(img, 13, 6, 151, 68, CLAY_DARK)
    for i in range(12):
        for x in range(30 - i // 2, 44 - i):
            img.putpixel((x + 2, 66 + i), CLAY_DARK)
    for i in range(12):
        for x in range(28 - i // 2, 42 - i):
            img.putpixel((x, 64 + i), CLAY)
    box(img, 10, 3, 148, 65, CLAY)
    for x in range(13, 145):
        img.putpixel((x, 4), CLAY_LIGHT)
    text(img, 17, 8, "YOU'RE", 1, IVORY)
    centred(img, 18, "ABSOLUTELY", 2, IVORY, shadow=CLAY_DARK, middle=79)
    centred(img, 37, "RIGHT!", 3, IVORY, shadow=CLAY_DARK, middle=79)
    centred(img, 71, "GAMES", 2, INK, gap=3, middle=98)
    centred(img, 94, "A WHOLLY OWNED SUBAGENT", 1, GREY)
    return img


def publisher(frame):
    """Microsoft Studios as the Xbox 360 Edition's trailer opens with it, black on white, made small until it is pixel art.

    @param frame a still of the trailer at about 1.6 seconds, 1280 wide (youtube.com/watch?v=rvlwWiskcLk). It is not kept here.
    """
    grey = Image.open(frame).convert("L")
    grey = grey.crop(grey.point(lambda v: 255 if v < 128 else 0).getbbox())
    w = 176
    h = round(grey.height * w / grey.width)
    small = grey.resize((w, h), Image.BOX)
    img = Image.new("RGBA", (w + 2, h + 2), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            if small.getpixel((x, y)) < 140:
                img.putpixel((x + 1, y + 1), (16, 16, 16, 255))
    return img


def mojang(frame):
    """Mojang's old logo, as the same trailer shows it after Microsoft's: red above, its name in orange below, on white.

    @param frame a still of the trailer at about 4.2 seconds
    """
    full = Image.open(frame).convert("RGB")
    full = full.crop(full.convert("L").point(lambda v: 255 if v < 235 else 0).getbbox())
    h = 88
    w = round(full.width * h / full.height)
    small = full.resize((w, h), Image.BOX)
    name = int(h * 0.82)  # the row where the name begins
    img = Image.new("RGBA", (w + 2, h + 2), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            if sum(small.getpixel((x, y))) < 600:
                img.putpixel((x + 1, y + 1), (233, 156, 100, 255) if y >= name else (223, 100, 82, 255))
    return img


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    studio().save(OUT / "studio.png")
    if len(sys.argv) > 2:
        publisher(sys.argv[1]).save(OUT / "publisher.png")
        mojang(sys.argv[2]).save(OUT / "mojang.png")
    print("wrote", OUT)
