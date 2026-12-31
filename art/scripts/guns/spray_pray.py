"""Writes Spray and Pray, a lawn sprinkler on a stock, and the drop of water it throws (docs/m1b/gun_rework.md §6).

Run from anywhere: python3 art/scripts/guns/spray_pray.py   (needs Pillow)
"""
import math

from PIL import Image, ImageDraw

from gun_kit import LEFT, animations, drawn, fire, glow, keys, metal, plastic, rubber, save, save_shot, save_sprite, sockets, wood

GREEN, DEEP, BRASS, BRASS_DARK = plastic((74, 158, 62)), plastic((44, 104, 46)), metal((218, 170, 74)), metal((150, 108, 46))
WOOD, YELLOW, RED, BLACK, WATER = wood((160, 110, 62)), plastic((244, 196, 44)), plastic((204, 62, 48)), rubber((38, 42, 40)), glow((70, 168, 255))
INK = {"k": (20, 40, 24), "h": (232, 252, 220), "d": (40, 88, 40), "y": (250, 212, 70), "w": (200, 236, 255)}


def coil():
    """A rolled up garden hose under the gun, where a magazine would be: two turns of short lengths round a brass hub."""
    cubes = [("hub", [-2, -1, -7], [4, 2, 2], BRASS_DARK, -0.1), ("hanger", [-1, 0, -7], [2, 3, 1], BRASS_DARK, -0.2)]
    for turn, x, r in ((0, -2, 2.6), (1, 1, 2.6)):
        for i in range(8):
            a = i * math.pi / 4
            y, z = math.sin(a) * r, math.cos(a) * r
            cubes.append((f"hose_{turn}_{i}", [x, -0.5 + y, -6.5 + z - 1], [1, 1, 2], GREEN if i % 4 else YELLOW, 0.14 if turn else 0.1,
                          [math.degrees(a) + 90, 0, 0], [x + 0.5, y, -6 + z]))
    return cubes


SPRINKLER = {
    "gun": ("root", [0, 0, 1.5], None, [
        # The pipe: a fat green hose barrel with brass couplings.
        ("barrel", [-1, 2, -12], [2, 3, 13], GREEN, 0.1), ("barrel_side", [-2, 3, -12], [4, 1, 13], DEEP, -0.1),
        ("coupling_front", [-2, 2, -12], [4, 3, 2], drawn(BRASS, {"k": (120, 84, 34)}, fine=True, east=("k.k.", "k.k.", "k.k.", "k.k.", "k.k.", "k.k."), west=(".k.k", ".k.k", ".k.k", ".k.k", ".k.k", ".k.k")), 0.12),
        ("coupling_back", [-2, 2, -2], [4, 3, 2], BRASS, 0.12),
        ("tap_stem", [-1, 5, -2], [1, 1, 1], BRASS_DARK, -0.15), ("tap_wheel", [-2, 6, -3], [3, 1, 3], drawn(RED, {"k": (130, 30, 24)}, fine=True, up=("k....k", "......", "..kk..", "..kk..", "......", "k....k")), -0.2),
        # A glass tube of water along the right side: the gun's one light.
        ("gauge", [1, 4, -9], [1, 1, 5], WATER, -0.05), ("gauge_cap_a", [1, 4, -10], [1, 1, 1], BRASS, 0.1), ("gauge_cap_b", [1, 4, -4], [1, 1, 1], BRASS, 0.1),
        ("saddle", [-2, 1, -9], [4, 1, 4], BRASS_DARK, -0.1),
        ("stock_neck", [-1, 1, 0], [2, 3, 3], WOOD, 0), ("stock", [-1, 0, 3], [2, 4, 5], drawn(WOOD, INK, fine=True, east=("..........", "..........", "...yyyyyy.", "..........", "..........", "..........", "..........", ".........."), west=("..........", "..........", ".yyyyyy...", "..........", "..........", "..........", "..........", "..........")), 0.02),
        ("butt", [-1, -1, 8], [2, 5, 1], BLACK, 0.1),
        ("feed", [-1, 0, -2], [1, 2, 1], GREEN, -0.1),
        ("trigger", [-1, -1, -3], [1, 2, 1], BRASS, -0.25), ("guard", [-1, -2, -5], [1, 1, 4], BRASS_DARK, -0.3),
        ("foregrip", [-2, 1, -11], [4, 1, 3], BLACK, 0.05),
    ]),
    # The impact sprinkler at the end: it turns a step and springs back with every shot.
    "head": ("gun", [0, 5, -13], None, [
        ("neck", [-1, 4, -14], [2, 1, 2], BRASS_DARK, 0.05), ("riser", [-1, 2, -14], [2, 3, 2], BRASS, -0.05),
        ("hub", [-1, 5, -14], [2, 2, 2], BRASS, 0.2), ("cap", [-1, 7, -14], [2, 1, 2], RED, -0.25),
        ("nozzle", [-1, 5, -17], [1, 1, 3], BRASS, -0.05, [8, 0, 0], [0, 5.5, -14]), ("nozzle_tip", [-1, 5, -18], [1, 1, 1], BLACK, 0.12, [8, 0, 0], [0, 5.5, -14]),
        ("nozzle_back", [0, 5, -12], [1, 1, 2], BRASS, -0.05), ("plug", [0, 5, -10], [1, 1, 1], RED, -0.05),
        ("arm_spring", [-3, 6, -14], [2, 1, 1], BRASS_DARK, -0.25), ("arm_spring_r", [1, 6, -14], [2, 1, 1], BRASS_DARK, -0.25),
    ]),
    "arm": ("head", [0, 7, -13], None, [
        ("lever", [1, 6, -17], [1, 1, 4], BRASS, -0.15, [0, -12, 0], [1.5, 6.5, -13]),
        ("spoon", [1, 5, -18], [2, 2, 1], YELLOW, -0.15, [0, -12, 0], [1.5, 6.5, -13]),
        ("weight", [-3, 6, -14], [2, 1, 2], BRASS_DARK, -0.1),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -4, -1], [2, 5, 3], GREEN, -0.02), ("handle_wrap", [-1, -3, -1], [2, 3, 3], BLACK, 0.08), ("handle_end", [-1, -5, -1], [2, 1, 3], YELLOW, 0.05)]),
    "magazine": ("gun", [0, 0, -6], None, coil()),
}

DROP = {"drop": ("root", [0, 0, 0], None, [("head", [-1, -1, -2], [2, 2, 2], WATER, -0.1), ("shine", [-1, 0, -2], [1, 1, 1], glow((214, 244, 255)), 0.02),
                                            ("body", [-1, -1, 0], [2, 2, 2], WATER, -0.45), ("tail", [-1, -1, 2], [2, 2, 2], WATER, -0.75)])}


def splash():
    """Water that bursts: drops that fly out and a ring that opens."""
    frames = []
    for f in range(4):
        img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
        pen = ImageDraw.Draw(img)
        r = 3 + f * 2.6
        if f < 3:
            pen.ellipse([12 - r, 14 - r * 0.45, 12 + r, 14 + r * 0.45], outline=(150, 210, 255, 220 - f * 50))
        for i in range(7):
            a = math.pi * (0.08 + i * 0.14)
            x, y = round(12 - math.cos(a) * r * 1.1), round(13 - math.sin(a) * r * 1.2 + f * f * 0.7)
            s = 2 if f < 2 else 1
            pen.rectangle([x, y, x + s - 1, y + s - 1], fill=(92, 176, 255, 255))
            pen.point((x, y), fill=(225, 245, 255, 255))
        frames.append(img)
    return frames


def fired(arms):
    """The head ticks round and the little arm claps back: the tsk of a sprinkler."""
    return fire(arms, 0.2, 2.5, 0.8, head={"rotation": keys({0: [0, 0, 0], 0.05: [0, -24, 0], 0.2: [0, 0, 0]})},
                arm={"rotation": keys({0: [0, 0, 0], 0.05: [0, -50, 0], 0.12: [0, 18, 0], 0.2: [0, 0, 0]})})


if __name__ == "__main__":
    save("spray_pray", SPRINKLER, sockets(5.5, -18, 8), animations(LEFT, fired, 1.5, [-3, -12, 2]), detail=2)
    save_shot("spray_pray", "drop", DROP, detail=2)
    save_sprite("spray_pray", "splash", splash())
