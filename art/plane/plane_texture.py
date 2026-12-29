"""The paper plane's texture (world/plane): the letter laid flat, 64 by 64. Across is the sheet from one wing tip to the
other, with the middle fold at 32; down is from the nose to the tail. Run from the repository's root."""
import random
from pathlib import Path
from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/entity/paper_plane.png")
PAPER, SHADE, FOLD, EDGE, INK, CLAY = (244, 239, 226), (226, 219, 203), (205, 197, 180), (188, 180, 164), (120, 126, 140), (217, 119, 87)
# Where the sides of the fold end and the wings begin: PlaneClient.SIDE of SIDE + WING, on each side of the middle.
SIDE = round(32 * 0.67 / (0.67 + 1.05))

rng = random.Random(7)
img = Image.new("RGBA", (64, 64), PAPER + (255,))
px = img.load()
for y in range(64):
    for x in range(64):
        inside = abs(x - 31.5) < SIDE
        c = SHADE if inside else PAPER
        if rng.random() < 0.06: c = tuple(v - 5 for v in c)
        px[x, y] = c + (255,)
    for x in (31, 32): px[x, y] = FOLD + (255,)
    for x in (31 - SIDE, 32 + SIDE): px[x, y] = FOLD + (255,)
    for x in (0, 63): px[x, y] = EDGE + (255,)
for x in range(64): px[x, 63] = EDGE + (255,)
# What somebody wrote: lines of words on both wings, shorter towards the nose, where the sheet is narrow.
for y in range(14, 58, 4):
    for start, end in ((3, 31 - SIDE - 2), (32 + SIDE + 3, 61)):
        x = start
        while x < end - 2:
            word = rng.randint(2, 6)
            for i in range(min(word, end - x)): px[x + i, y] = INK + (255,)
            x += word + 2
# The stamp, at the tail of one wing.
for y in range(49, 58):
    for x in range(52, 61):
        rim = x in (52, 60) or y in (49, 57)
        px[x, y] = (PAPER if rim and (x + y) % 2 else CLAY) + (255,)
for x, y in ((56, 51), (56, 55), (54, 53), (58, 53), (56, 53), (55, 52), (57, 54), (57, 52), (55, 54)): px[x, y] = PAPER + (255,)
OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT)
print("->", OUT)
