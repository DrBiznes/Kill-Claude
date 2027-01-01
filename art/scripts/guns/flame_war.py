"""Writes Flame War: two megaphones over one another, and the burning speech bubbles they shout (docs/m1b/gun_rework.md §6). A volume meter at the back fills
with the shots; when it is full the next one is in capitals.

Run from anywhere: python3 art/scripts/guns/flame_war.py   (needs Pillow)
"""
import math
import random

from PIL import Image, ImageDraw

from gun_kit import LEFT, animations, drawn, fire, glow, keys, metal, plastic, rubber, save, save_sprite, sockets

RED, WHITE, STEEL, DARK, BLACK = plastic((208, 50, 40)), plastic((238, 232, 218)), metal((168, 170, 180)), metal((84, 82, 92)), rubber((40, 36, 42))
BRASS, FIRE, HOT, GOLD = metal((220, 170, 66)), glow((255, 104, 26)), glow((255, 196, 60)), plastic((246, 190, 44))


def horn(y, colour, trim):
    """One megaphone: mouthpiece, driver, a cone that widens in steps and a lip with fire down its throat."""
    mouth = drawn(BLACK, {"o": (255, 104, 26), "y": (255, 200, 70), "k": (30, 16, 16)}, fine=True, north=("kkkkkk", "kooook", "koyyok", "koyyok", "kooook", "kkkkkk"))
    name = "top" if y > 3 else "low"
    return [
        (name + "_driver", [-2, y - 1, -5], [4, 3, 4], DARK, -0.1), (name + "_driver_band", [-2, y - 1, -3], [4, 3, 1], BRASS, 0.05),
        (name + "_throat", [-1, y - 1, -9], [2, 2, 4], colour, 0.15),
        (name + "_cone", [-2, y - 2, -12], [4, 4, 3], drawn(colour, {"s": (255, 250, 240)}, fine=True, east=("......", "s.....", "s.....", "......", "......", "......", "......", "......"), west=("......", ".....s", ".....s", "......", "......", "......", "......", "......")), -0.2),
        (name + "_bell", [-2, y - 2, -15], [4, 4, 3], colour, 0.22),
        # The lip: four bars round the mouth, so that one looks in.
        (name + "_lip_up", [-3, y + 2, -16], [6, 1, 2], trim, -0.05), (name + "_lip_down", [-3, y - 3, -16], [6, 1, 2], trim, -0.05),
        (name + "_lip_left", [-3, y - 2, -16], [1, 4, 2], trim, -0.05), (name + "_lip_right", [2, y - 2, -16], [1, 4, 2], trim, -0.05),
        (name + "_fire", [-2, y - 2, -16], [4, 4, 1], mouth, 0.02), (name + "_tongue", [-1, y - 1, -17], [2, 1, 2], FIRE, -0.3), (name + "_tongue_b", [0, y, -16], [1, 1, 1], HOT, -0.2),
    ]


LOUD = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1, 1, -4], [2, 4, 7], DARK, 0.1),
        ("plate", [-2, 2, -1], [4, 2, 4], drawn(STEEL, {"k": (70, 66, 74)}, fine=True, east=("........", ".k.k.k..", "........", "........"), west=("........", "..k.k.k.", "........", "........")), -0.15),
        ("clamp_front", [-1, 1, -10], [2, 5, 1], BRASS, -0.05), ("clamp_back", [-1, 1, -7], [2, 5, 1], BRASS, -0.05),
        # The meter: a brass rail that faces the one who holds it, five lamps on it.
        ("meter", [-3, 5, 1], [5, 1, 1], BRASS, -0.15),
        ("stock_bar", [-1, 3, 3], [2, 1, 2], STEEL, -0.2), ("stock_low", [-1, 0, 3], [2, 1, 2], STEEL, -0.2),
        ("butt", [-1, 0, 5], [2, 4, 1], BLACK, 0.05), ("butt_pad", [-1, 1, 6], [2, 2, 1], RED, -0.1),
        ("trigger", [-1, -1, -2], [1, 2, 1], BRASS, -0.25), ("guard", [-1, -2, -4], [1, 1, 4], DARK, -0.3),
        ("foregrip", [-1, -4, -9], [2, 4, 2], BLACK, -0.05), ("foregrip_cap", [-1, -5, -9], [2, 1, 2], GOLD, 0.05),
    ]),
    "horn_top": ("gun", [0, 5.5, -5], None, horn(5.5, RED, WHITE)),
    "horn_low": ("gun", [0, 0.5, -5], None, horn(0.5, WHITE, RED)),
    **{f"charge_{i + 1}": ("gun", [0, 6, 2], None, [(f"lamp_{i + 1}", [-2.85 + i * 0.93, 5.8, 1], [1, 1, 1], FIRE if i > 2 else HOT, -0.06)]) for i in range(5)},
    "grip": ("gun", [0, 1, 0], [15, 0, 0], [("handle", [-1, -5, -1], [2, 6, 3], BLACK, 0), ("handle_end", [-1, -6, -1], [2, 1, 3], RED, 0.05)]),
    # The battery: what a megaphone runs out of.
    "magazine": ("gun", [0, -1, -5], None, [("cell", [-2, -2, -6], [4, 3, 3], drawn(GOLD, {"k": (60, 30, 20), "w": (255, 250, 230)}, fine=True, east=("......", ".wkkw.", ".kkkk.", "......", "......", "......"), west=("......", ".wkkw.", ".kkkk.", "......", "......", "......")), -0.05),
                                             ("cell_cap", [-2, -3, -6], [4, 1, 3], DARK, -0.12)]),
}


def flames(img, rng, box):
    """Tongues of fire that lick up round a shape."""
    pen = ImageDraw.Draw(img)
    x0, y0, x1, y1 = box
    for i in range(11):
        x = x0 + (x1 - x0) * i / 10 + rng.uniform(-1, 1)
        base = y0 + (y1 - y0) * (0.22 + 0.5 * abs(i - 5) / 5)
        tall = rng.uniform(5, 11)
        pen.polygon([(x - 3, base + 4), (x + rng.uniform(-2, 2), base - tall), (x + 3, base + 4)], fill=(232, 66, 20, 255))
        pen.polygon([(x - 1.5, base + 4), (x, base - tall * 0.45), (x + 1.5, base + 4)], fill=(255, 170, 36, 255))


# What is shouted: nothing one could not print.
SHOUTS = {
    "bang": ("..kk..kk..", "..kk..kk..", "..kk..kk..", "..kk..kk..", "..........", "..kk..kk..", "..kk..kk.."),
    "what": (".kkk...kk.", "k...k..kk.", "...k...kk.", "..k....kk.", "..k.......", ".......kk.", "..k....kk."),
    "swear": (".k.k....k.", "kkkkk..kkk", ".k.k..k.k.", "kkkkk..kk.", ".k.k....kk", ".......kkk", "........k."),
}


def bubble(shout, rng):
    """A speech bubble of 32 with a tail, on fire."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    flames(img, rng, (4, 6, 28, 30))
    pen = ImageDraw.Draw(img)
    pen.ellipse([3, 7, 28, 27], fill=(255, 246, 224, 255), outline=(60, 18, 10, 255), width=2)
    pen.polygon([(8, 24), (4, 31), (14, 26)], fill=(255, 246, 224, 255))
    pen.line([(7, 25), (4, 31), (13, 27)], fill=(60, 18, 10, 255), width=2)
    for y, line in enumerate(SHOUTS[shout]):
        for x, letter in enumerate(line):
            if letter == "k":
                img.paste((150, 30, 14, 255), (6 + x * 2, 10 + y * 2, 8 + x * 2, 12 + y * 2))
    return img


def capitals(rng):
    """The one in capitals: a jagged bubble with three marks."""
    img = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    flames(img, rng, (4, 8, 44, 44))

    def star(out, inner, colour):
        points = [(24 + math.cos(i * math.pi / 11) * (out if i % 2 == 0 else inner), 26 + math.sin(i * math.pi / 11) * (out if i % 2 == 0 else inner) * 0.82) for i in range(22)]
        ImageDraw.Draw(img).polygon(points, fill=colour)

    star(23, 16, (70, 14, 8, 255))
    star(20.5, 14.5, (255, 190, 40, 255))
    star(17, 13, (255, 248, 228, 255))
    pen = ImageDraw.Draw(img)
    for x in (13, 21, 29):
        pen.polygon([(x, 17), (x + 6, 17), (x + 5, 29), (x + 1, 29)], fill=(186, 26, 12, 255))
        pen.rectangle([x + 1, 32, x + 5, 35], fill=(186, 26, 12, 255))
    return img


def burst():
    """Where a shout lands: a flash of fire that turns to smoke."""
    rng, frames = random.Random(3), []
    for f in range(5):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        pen = ImageDraw.Draw(img)
        r = 6 + f * 2.4
        for colour, part in (((226, 60, 18), 1.0), ((255, 150, 30), 0.72), ((255, 236, 150), 0.42)):
            if f > 2 and part < 0.9:
                colour = (90, 66, 66)
            points = [(16 + math.cos(i * math.pi / 8) * r * part * (1 if i % 2 == 0 else 0.55), 16 + math.sin(i * math.pi / 8) * r * part * (1 if i % 2 == 0 else 0.55)) for i in range(16)]
            pen.polygon(points, fill=colour + (255 - f * 34,))
        for _ in range(f * 6):
            x, y = rng.randrange(32), rng.randrange(32)
            if img.getpixel((x, y))[3]:
                pen.rectangle([x, y, x + 1, y + 1], fill=(0, 0, 0, 0))
        frames.append(img)
    return frames


def spark():
    """A torn word that flies out of the horns."""
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    pen = ImageDraw.Draw(img)
    pen.polygon([(0, 2), (7, 0), (6, 5), (1, 7)], fill=(255, 244, 220, 255), outline=(230, 84, 24, 255))
    pen.line([2, 3, 5, 3], fill=(150, 30, 14, 255))
    return [img]


def fired(arms):
    """The horns kick in turn, as two who talk over each other."""
    return fire(arms, 0.2, 2, 1,
                horn_top={"position": keys({0: [0, 0, 0], 0.04: [0, 0.3, 1.4], 0.2: [0, 0, 0]})},
                horn_low={"position": keys({0: [0, 0, 0], 0.09: [0, -0.3, 1.4], 0.2: [0, 0, 0]})})


def lower(bones, by):
    """The whole gun but the handle sits lower in the hand, so that it hides less of the view."""
    for name, (parent, pivot, rotation, cubes) in bones.items():
        if name == "grip":
            continue
        moved = []
        for part, origin, size, colour, inflate, *turned in cubes:
            if turned:
                turned = [turned[0]] + [[p[0], p[1] - by, p[2]] for p in turned[1:]]
            moved.append((part, [origin[0], origin[1] - by, origin[2]], size, colour, inflate, *turned))
        bones[name] = (parent, [pivot[0], pivot[1] - by, pivot[2]], rotation, moved)
    return bones


if __name__ == "__main__":
    save("flame_war", lower(LOUD, 1.5), sockets(1.5, -17.5, 7), animations(LEFT, fired, 1.5, [-4, -10, 3]), detail=2)
    rng = random.Random(11)
    save_sprite("flame_war", "bubble", [bubble(s, rng) for s in SHOUTS])
    save_sprite("flame_war", "capitals", [capitals(rng), capitals(rng)])
    save_sprite("flame_war", "burst", burst())
    save_sprite("flame_war", "word", spark())
