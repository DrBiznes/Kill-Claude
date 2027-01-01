"""Writes Breaking Change, the shotgun that cracks in half: its model, its front half alone (it flies off with the last shell), and the cracks it leaves.

It has been broken before, and mended with gold. `front` is the half before the crack, moved by `BreakingChangeClient`; `front_kick` inside it by the animations.
Run from anywhere: python3 art/scripts/guns/breaking_change.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import LEFT, RIGHT, animations, drawn, equip, fire, glow, keys, metal, rubber, save, save_shot, save_sprite, sockets, static, wood

IRON, DARK, BRASS, WOOD, PAD = metal((74, 80, 98)), metal((50, 54, 68)), metal((204, 156, 70)), wood((92, 46, 28)), rubber((38, 34, 36))
GOLD, VEIN, HOLE, SHELL = glow((255, 180, 40)), glow((255, 200, 84)), (16, 14, 20), metal((182, 48, 40))
V = {"v": VEIN}


def veins(material, **faces):
    return drawn(material, V, fine=True, **faces)


FRONT = [
    ("barrel_left", [-2, 3, -21], [2, 2, 14], veins(IRON, west=("...........................", "v......v...................", ".vv...v.v........vv.......v", "...v.v...v......v..v....vv.")), 0.02),
    ("barrel_right", [0, 3, -21], [2, 2, 14], veins(IRON, east=("...........................", ".........v................v", "v......vv.v.......v.....vv.", ".vv..vv....v....vv.v...v...")), 0.02),
    ("rib", [-1, 5, -20], [2, 1, 13], DARK, -0.3),
    ("breech", [-2, 2, -10], [4, 3, 4], veins(IRON, east=("......vv", "..vvvv..", "vv......", "..v....."), west=("vv......", "..vv....", "....vvvv", ".....v..")), 0.2),
    ("mouth", [-2, 3, -22], [4, 2, 1], drawn(BRASS, {"k": HOLE}, fine=True, north=("........", ".kk..kk.", ".kk..kk.", "........")), 0.25),
    ("band", [-2, 2, -15], [4, 3, 1], BRASS, 0.12),
    ("sight", [-1, 5, -22], [2, 1, 1], BRASS, -0.3),
    ("fore", [-2, 1, -16], [4, 2, 8], veins(WOOD, east=("................", "...v............", "..v.vv..........", ".v....v........."), west=("................", "..........vv....", "........vv..v...", ".............v..")), 0.05),
    ("fore_tip", [-1, 1, -17], [2, 2, 1], BRASS, 0.1), ("fore_belly", [-1, 0, -15], [2, 1, 6], WOOD, 0.1),
    ("tooth_a", [-2, 4, -6], [2, 1, 1], IRON, 0.1), ("tooth_b", [0, 2, -6], [2, 1, 1], IRON, 0.1), ("tooth_c", [1, 3, -6], [1, 1, 1], IRON, 0.12),
]
SHOTGUN = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-2, 1, -5], [4, 4, 6], drawn(IRON, {"v": VEIN, "b": BRASS}, fine=True, east=("............", "..bbbbbbbb..", ".bb.....vbb.", ".b..vv.v..b.", ".b.v..v...b.", ".bb......bb.", "..bbbbbbbb..", "............"),
                                                             west=("............", "..bbbbbbbb..", ".bbv.....bb.", ".b..v.vv..b.", ".b...v..v.b.", ".bb......bb.", "..bbbbbbbb..", "............")), 0),
        ("receiver_top", [-1, 5, -4], [2, 1, 5], DARK, -0.1),
        ("tooth_a", [0, 4, -6], [2, 1, 1], IRON, 0.05), ("tooth_b", [-2, 2, -6], [2, 1, 1], IRON, 0.05), ("tooth_c", [-2, 3, -6], [1, 1, 1], IRON, 0.07),
        ("hammer_left", [-2, 5, 0], [1, 2, 1], BRASS, -0.12, [-34, 0, 0], [-1.5, 5, 0.5]), ("hammer_right", [1, 5, 0], [1, 2, 1], BRASS, -0.12, [-34, 0, 0], [1.5, 5, 0.5]),
        ("lever", [-1, 5, 0], [2, 1, 2], BRASS, -0.3),
        ("neck", [-1, 2, 0], [2, 3, 4], WOOD, 0.15, [-14, 0, 0], [0, 4, 0]),
        ("stock", [-1, 1, 3], [2, 4, 7], veins(WOOD, east=("..............", "..........v...", ".........v....", ".....v.vv.....", "......v.......", ".......v......", "..............", ".............."),
                                             west=("..............", "...v..........", "....vv........", "......v.vv....", ".......v...v..", "..............", "..............", "..............")), 0.25, [-14, 0, 0], [0, 4, 0]),
        ("stock_low", [-1, 0, 6], [2, 1, 4], WOOD, 0.25, [-14, 0, 0], [0, 4, 0]),
        ("butt", [-1, 0, 10], [2, 5, 1], PAD, 0.35, [-14, 0, 0], [0, 4, 0]),
        ("guard", [-1, -1, -4], [2, 1, 5], BRASS, -0.35), ("guard_front", [-1, -1, -4], [2, 3, 1], BRASS, -0.34), ("trigger", [-1, 0, -2], [2, 1, 1], DARK, -0.3, [20, 0, 0]),
    ]),
    # What shows when it is open, and holds the halves: light, and splinters that hang in it.
    "crack": ("gun", [0, 3, -6], None, [("core", [-2, 2, -6], [4, 3, 1], GOLD, -0.3), ("core_long", [-1, 3, -7], [2, 1, 2], GOLD, -0.1)]),
    "splinters": ("gun", [0, 3, -8], None, [
        ("s1", [-3, 5, -8], [1, 1, 1], IRON, -0.15, [30, 40, 10]), ("s2", [2, 5, -9], [1, 1, 1], VEIN, -0.28, [10, 20, 50]), ("s3", [2, 1, -7], [1, 1, 2], IRON, -0.2, [50, 10, 30]),
        ("s4", [-3, 1, -9], [1, 1, 1], VEIN, -0.25, [20, 60, 0]), ("s5", [0, 6, -8], [1, 1, 1], IRON, -0.2, [70, 20, 45]), ("s6", [-1, 0, -8], [1, 1, 1], WOOD, -0.2, [15, 30, 70])]),
    "front": ("gun", [0, 2, -6], None, []),
    "front_kick": ("front", [0, 2, -6], None, FRONT),
    "grip": ("gun", [0, 2, 0], [18, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0.05), ("heel", [-1, -4, 0], [2, 1, 3], BRASS, 0.12)]),
    # Two shells, in the hand and then in the breech.
    "magazine": ("gun", [0, 3, -5], None, [("shell_left", [-2, 3, -7], [2, 2, 2], SHELL, -0.2), ("shell_right", [0, 3, -7], [2, 2, 2], SHELL, -0.2),
                                          ("cap_left", [-2, 3, -5], [2, 2, 1], BRASS, -0.15), ("cap_right", [0, 3, -5], [2, 2, 1], BRASS, -0.15)]),
}


def shoot(arms):
    """The blast tears the front off, it hangs in the air for a moment, and is pulled back so hard that the whole gun jumps."""
    front = {"position": keys({0: [0, 0, 0], 0.05: [0, 0.8, -6.5], 0.16: [0, 1.1, -7], 0.27: [0, 0, 0.5], 0.33: [0, 0, 0]}),
             "rotation": keys({0: [0, 0, 0], 0.05: [10, 0, 14], 0.16: [14, 3, 20], 0.27: [0, 0, 0]})}
    bits = {"scale": keys({0: [0.2, 0.2, 0.2], 0.05: [1.3, 1.3, 1.3], 0.16: [1.6, 1.6, 1.6], 0.27: [0.1, 0.1, 0.1], 0.5: [0.1, 0.1, 0.1]}),
            "position": keys({0: [0, 0, 0], 0.16: [0, 0.6, -2], 0.27: [0, 0, 0]}), "rotation": keys({0: [0, 0, 0], 0.27: [0, 0, 70], 0.28: [0, 0, 0]})}
    gap = {"scale": keys({0: [1, 1, 1], 0.05: [0.8, 0.8, 6], 0.16: [0.55, 0.55, 7], 0.27: [1, 1, 1]})}
    shot = fire(arms, 0.5, 18, 5, front_kick=front, splinters=bits, crack=gap)
    shot["bones"]["root"] = {"rotation": keys({0: [0, 0, 0], 0.07: [18, 0, 0], 0.24: [7, 0, 0], 0.28: [-4, 0, -2], 0.36: [1.5, 0, 0], 0.5: [0, 0, 0]}),
                             "position": keys({0: [0, 0, 0], 0.07: [0, 0, 5], 0.24: [0, 0, 2], 0.28: [0, -0.3, -1], 0.5: [0, 0, 0]})}
    return shot


def load(arms):
    """One hand feeds two shells into the open crack, and the front is slammed shut."""
    grab, up = [-78, 20, 66], LEFT["rotation"]
    return {"animation_length": 1.5, "bones": {
        "right_arm": static(RIGHT),
        "left_arm": {"rotation": keys({0: up, 0.25: grab, 1.05: grab, 1.25: up}), "position": keys({0: LEFT["position"], 0.25: [2, -14, 0], 0.62: [2, -14, 0], 0.88: [1, -1, -3], 1.05: [1, -1, -3], 1.25: LEFT["position"]})},
        "magazine": {"position": keys({0: [0, -14, 6], 0.62: [0, -14, 6], 0.88: [0, 1, 2], 0.98: [0, 0, 0]}), "scale": keys({0: [0, 0, 0], 0.6: [0, 0, 0], 0.62: [1, 1, 1], 1.5: [1, 1, 1]})},
        "front_kick": {"rotation": keys({0: [0, 0, 0], 0.3: [-32, 0, 0], 1.08: [-32, 0, 0], 1.24: [3, 0, 0], 1.32: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 0.3: [0, 0, -1.5], 1.08: [0, 0, -1.5], 1.24: [0, 0, 0]})},
        "splinters": {"scale": static({"v": [0.1, 0.1, 0.1]})["v"]},
        "root": {"rotation": keys({0: [0, 0, 0], 0.25: [16, 0, 14], 1.08: [16, 0, 14], 1.24: [-4, 0, 4], 1.4: [0, 0, 0], 1.5: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 0.25: [0, 0.5, 1], 1.08: [0, 0.5, 1], 1.24: [0, 1, 0], 1.4: [0, 0, 0]})}}}


def moves():
    small = {"scale": {"vector": [0.1, 0.1, 0.1]}}
    everything = animations(LEFT, shoot, 1.5, [0, 8, 8], idle={"splinters": small}, reloaded=load(None))
    everything["animations"]["equip"]["bones"]["splinters"] = small
    return everything


# --- Cracks -------------------------------------------------------------------------------------------------------------------

def branches(seed, count, far):
    """Lines that zigzag outwards from the middle and split: [(points, wide)]."""
    rng, lines = random.Random(seed), []

    def grow(x, y, way, left, wide):
        points, side = [(x, y)], rng.choice((-1, 1))
        while left > 0:
            step = rng.uniform(0.12, 0.24)
            side, bent = -side, way + side * rng.uniform(0.2, 0.7)
            x, y, left = x + math.cos(bent) * step, y + math.sin(bent) * step, left - step
            points.append((x, y))
            if wide > 1 and rng.random() < 0.3:
                grow(x, y, way + rng.choice((-1, 1)) * rng.uniform(0.6, 1.1), left * 0.6, wide - 1)
        lines.append((points, wide))

    for i in range(count):
        grow(0, 0, i * math.tau / count + rng.uniform(-0.25, 0.25), far * rng.uniform(0.8, 1.05), 2)
    return lines


def crack(lines, side, part, inner, outer):
    """As much of the lines as `part` says: gold in a dark groove, two pixels near the middle and one at the ends."""
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    gold = set()
    for points, wide in lines:
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            for s in range(40):
                x, y = x0 + (x1 - x0) * s / 40, y0 + (y1 - y0) * s / 40
                r = math.hypot(x, y)
                if r > part:
                    continue
                px, py = int((x + 1) / 2 * side), int((y + 1) / 2 * side)
                thick = 2 if r < 0.5 and wide > 1 else 1
                gold |= {(px + a, py + b) for a in range(thick) for b in range(thick)}
    inside = lambda x, y: 0 <= x < side and 0 <= y < side
    for x, y in gold:
        for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            if inside(x + a, y + b):
                img.putpixel((x + a, y + b), outer)
    for x, y in gold:
        if inside(x, y):
            img.putpixel((x, y), inner)
    return img


def shard(turn):
    """A splinter, bright on one side."""
    img = Image.new("RGBA", (12, 12), (0, 0, 0, 0))
    a = turn * math.pi / 4
    for px in range(12):
        for py in range(12):
            x, y = px - 5.5, py - 5.5
            u, v = x * math.cos(a) + y * math.sin(a), -x * math.sin(a) + y * math.cos(a)
            if abs(v) < 2.4 * (1 - abs(u) / 5.5) + 0.2 and abs(u) < 5.5:
                img.putpixel((px, py), (255, 206, 92, 255) if v < 0 else (70, 74, 92, 255) if u < 1 else (176, 118, 34, 255))
    return img


if __name__ == "__main__":
    save("breaking_change", SHOTGUN, sockets(4, -23, 6), moves(), detail=2)
    save_shot("breaking_change", "front", {"front": ("root", [0, 0, 0], None, [(n, [o[0], o[1] - 3, o[2] + 14], s, c, i, *r) for n, o, s, c, i, *r in FRONT])}, detail=2, size=128)
    floor, burst = branches(5, 7, 1.15), branches(9, 9, 1.1)
    gold, groove = (255, 214, 110, 255), (46, 28, 20, 235)
    save_sprite("breaking_change", "fissure", [crack(floor, 96, 1, gold, groove)])
    save_sprite("breaking_change", "fissure_glow", [crack(floor, 96, 1, (255, 150, 20, 255), (70, 30, 0, 255))])
    save_sprite("breaking_change", "burst", [crack(burst, 64, part, (255, 236, 170, 255), (232, 146, 24, 255)) for part in (0.45, 0.85, 1, 1)])
    save_sprite("breaking_change", "shard", [shard(i) for i in range(4)])
