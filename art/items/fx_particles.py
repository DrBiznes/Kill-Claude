"""Draws the sprites of the item effects (items/fx, docs/COMBAT_AND_ITEMS.md §3d), and the particle files that list them.

Hard pixels at the game's own scale, 16 to a block. Teal is the player's colour, fire is fire-coloured, ice pale blue, dust and
smoke grey. Run from the repo root; needs Pillow. Edit here and re-run, never the PNGs.

    python art/items/fx_particles.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TEXTURES = ASSETS / "textures/particle"
PARTICLES = ASSETS / "particles"


def blank(n):
    return Image.new("RGBA", (n, n), (0, 0, 0, 0))


def art(rows, shades):
    """A square picture from rows of letters. '.' is nothing."""
    img = blank(len(rows))
    for y, row in enumerate(rows):
        assert len(row) == len(rows), row
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), shades[ch])
    return img


def cloud(n, radius, lumps, colours, seed, holes=0.0):
    """A lumpy puff, lit from above: colours are light, middle, dark. Holes eat into it as it thins."""
    rng = random.Random(seed)
    c = (n - 1) / 2
    blobs = [(c, c, radius)]
    for i in range(lumps):
        a = i * 2 * math.pi / lumps + rng.random()
        blobs.append((c + math.cos(a) * radius * 0.7, c + math.sin(a) * radius * 0.6, radius * (0.45 + 0.25 * rng.random())))
    img = blank(n)
    for y in range(n):
        for x in range(n):
            if not any(math.hypot(x - bx, y - by) <= br for bx, by, br in blobs) or rng.random() < holes:
                continue
            shade = 0 if y < c - radius * 0.25 else 2 if y > c + radius * 0.35 else 1
            img.putpixel((x, y), colours[shade])
    return img


def save(particle, frames):
    TEXTURES.mkdir(parents=True, exist_ok=True)
    PARTICLES.mkdir(parents=True, exist_ok=True)
    names = []
    for i, frame in enumerate(frames):
        frame.save(TEXTURES / f"{particle}_{i}.png")
        names.append(f"killclaude:{particle}_{i}")
    (PARTICLES / f"{particle}.json").write_text(json.dumps({"textures": names}) + "\n", encoding="utf-8")


def a(rgb, alpha=255):
    return rgb + (alpha,)


FIRE = {"w": a((255, 247, 204)), "y": a((255, 201, 58)), "o": a((244, 122, 32)), "r": a((198, 52, 22), 220)}
ICE = {"w": a((255, 255, 255)), "p": a((200, 238, 255)), "b": a((120, 192, 240)), "d": a((60, 134, 220), 220)}
BLOOD = {"l": a((214, 52, 52)), "r": a((160, 16, 24)), "d": a((96, 6, 16))}
TEAL = {"w": a((255, 255, 255)), "p": a((168, 255, 240)), "t": a((31, 212, 192)), "h": a((31, 212, 192), 150)}

# A tongue of fire, from full to burnt out.
save("fx_flame", [art(rows, FIRE) for rows in (
    ["...y....", "...yy...", "..yyyo..", ".oywyoo.", ".oywwyo.", "oyywwyyo", ".oyyyyo.", "..rooor."],
    ["....y...", "...oy...", "...yyo..", "..oywyo.", ".oywwyo.", ".oyywyo.", "..oyyo..", "...rr..."],
    ["..o.....", "......o.", "...yo...", "..oyyo..", "..yywyo.", ".roywyor", "..royor.", "...rr..."],
    ["........", "..r.....", ".....r..", "...o....", "..ooro..", "..royr..", "...rr...", "........"],
)])
save("fx_ember", [art(rows, FIRE) for rows in (["....", ".yw.", ".oy.", "...."], ["....", ".y..", "..o.", "...."], ["....", "....", ".r..", "...."])])

# Smoke behind a missile: thick, then thinning.
SMOKE = [a((214, 220, 222), 235), a((170, 178, 182), 225), a((120, 128, 134), 215)]
save("fx_smoke", [cloud(8, 2.0, 4, SMOKE, 1), cloud(8, 2.8, 5, SMOKE, 2, 0.12), cloud(8, 3.0, 5, SMOKE, 3, 0.4), cloud(8, 3.0, 5, SMOKE, 4, 0.68)])
# The puff under a double jump: a white cloud.
CLOUD = [a((255, 255, 255), 245), a((226, 244, 242), 235), a((168, 214, 210), 225)]
save("fx_cloud", [cloud(10, 3.0, 5, CLOUD, 5), cloud(10, 3.5, 5, CLOUD, 6), cloud(10, 3.6, 6, CLOUD, 7, 0.25), cloud(10, 3.6, 6, CLOUD, 8, 0.6)])
# Dust off the ground.
DUST = [a((206, 190, 160), 240), a((170, 152, 122), 230), a((128, 112, 90), 220)]
save("fx_dust", [cloud(10, 2.8, 5, DUST, 9), cloud(10, 3.4, 5, DUST, 10, 0.1), cloud(10, 3.6, 6, DUST, 11, 0.35), cloud(10, 3.6, 6, DUST, 12, 0.65)])

save("fx_frost", [art(rows, ICE) for rows in (
    ["..w..", ".bpb.", "wpwpw", ".bpb.", "..w.."],
    ["w...w", ".p.p.", "..w..", ".p.p.", "w...w"],
    [".....", "..b..", ".bpb.", "..b..", "....."],
)])
save("fx_drop", [art(["....", ".lr.", "lrrd", ".dd."], BLOOD), art(["....", "....", ".lr.", ".dd."], BLOOD)])
save("fx_spark", [art(rows, TEAL) for rows in (
    ["...w...", "...p...", "..twt..", "wpwwwpw", "..twt..", "...p...", "...w..."],
    ["t.....p", ".p...w.", "..ww...", "...w...", "...ww..", ".w...p.", "p.....t"],
    ["...t...", ".......", "..p.p..", "t.....t", "..p.p..", ".......", "...t..."],
)])


def flash(size, spike, core):
    """A star burst: four long spikes, four short ones, a white heart."""
    img = blank(16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            straight = min(abs(dx), abs(dy)) < 1 and r <= spike
            slant = abs(abs(dx) - abs(dy)) < 1 and r <= spike * 0.65
            if r <= core:
                img.putpixel((x, y), TEAL["w"])
            elif r <= core + 1.2:
                img.putpixel((x, y), TEAL["p"])
            elif straight or slant:
                img.putpixel((x, y), TEAL["t" if r > spike * 0.55 else "p"])
    return img


# Healing, in the pink the texts give it, and a piece of golden heart.
PINK = {"w": a((255, 235, 244)), "p": a((255, 122, 172)), "d": a((196, 58, 112))}
save("fx_plus", [art(rows, PINK) for rows in (["..p..", "..p..", "ppwpp", "..p..", "..d.."], [".....", "..p..", ".pwp.", "..d..", "....."])])
GOLD = {"w": a((255, 250, 214)), "y": a((255, 204, 64)), "d": a((188, 128, 20))}
save("fx_gold", [art(rows, GOLD) for rows in ([".y.y.", "ywyyy", "yyyyd", ".yyd.", "..d.."], ["..w..", "..y..", "wywyw", "..y..", "..w.."])])

save("fx_flash", [flash(16, 5, 2.6), flash(16, 7.6, 2.0), flash(16, 7.6, 0.8)])
