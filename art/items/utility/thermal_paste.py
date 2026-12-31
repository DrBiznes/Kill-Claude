"""The icon of thermal_paste, a tube squeezing out a blob; and the puddle it leaves (textures/entity), drawn by numbers."""
import math
import random

from PIL import Image

from sprite import ASSETS, P, item

item("thermal_paste", [
    "................",
    "..........kkk...",
    ".........kGGGk..",
    "........kGwGGGk.",
    ".......kGwGGGgk.",
    "......kttGGGgk..",
    ".....kTtttGgk...",
    "....kTttttgk....",
    "....kGtttdk.....",
    "....kgGtdk......",
    "...kkkgkk.......",
    "..kwwkk.........",
    ".kwwwwwk........",
    "kwGwwGwwk.......",
    "kGGGGGGGGk......",
    ".kkkkkkkk.......",
])

# A round, ragged blob: a bright rim so that its edge reads, pale paste inside with teal veins and white bubbles.
SIZE = 32
rng = random.Random(7)
img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
for y in range(SIZE):
    for x in range(SIZE):
        dx, dy = x - 15.5, y - 15.5
        a, d = math.atan2(dy, dx), math.hypot(dx, dy)
        edge = 14.2 + 0.9 * math.sin(a * 7) + 0.6 * math.sin(a * 11 + 2)
        if d > edge:
            continue
        if d > edge - 1.7:
            c = P["T"] + (255,)
        else:
            vein = math.sin(x * 0.55 + math.sin(y * 0.4) * 2) + math.sin(y * 0.6 + math.sin(x * 0.3) * 2)
            c = (P["t"] + (220,)) if vein > 0.7 else (P["d"] + (170,)) if vein < -0.5 else (P["g"] + (150,))
        img.putpixel((x, y), c)
for _ in range(14):
    a, d = rng.random() * math.tau, math.sqrt(rng.random()) * 11
    x, y = int(15.5 + math.cos(a) * d), int(15.5 + math.sin(a) * d)
    for ox, oy, key in ((0, 0, "w"), (1, 0, "G"), (0, 1, "G")):
        img.putpixel((x + ox, y + oy), P[key] + (255,))
(ASSETS / "textures/entity").mkdir(parents=True, exist_ok=True)
img.save(ASSETS / "textures/entity/thermal_paste_puddle.png")
