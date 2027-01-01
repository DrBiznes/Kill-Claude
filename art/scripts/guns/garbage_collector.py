"""Writes the Garbage Collector, a dustbin with a hose: its model, the cube of pressed rubbish it spits out, and what it sucks in.

Three lamps on the lid (`lamp_1` to `lamp_3`, lit by `GarbageCollectorClient`) say how full it is. With all three the next cube is a whole bale.
Run from anywhere: python3 art/scripts/guns/garbage_collector.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import LEFT, RIGHT, animations, cloth, drawn, fire, glow, keys, letters, metal, paper, plastic, rubber, save, save_shot, save_sprite, sockets, static

ZINC, RIB, STEEL, HOSE, HOSE_RIB = metal((132, 140, 144)), metal((98, 106, 114)), metal((78, 84, 96)), rubber((44, 42, 52)), rubber((66, 62, 78))
PAINT, BAG, PATCH, VOID, BRASS = plastic((92, 58, 138)), cloth((116, 92, 78)), cloth((146, 74, 66)), glow((178, 76, 255)), metal((196, 150, 72))
DARK, LINE, OFF = (22, 18, 30), (214, 206, 230), (54, 40, 66)

# Two arrows that chase each other: it takes, and it gives back.
SIGN = (".wwwwww.w.", "ww....www.", "w....wwww.", ".wwww....w", ".www....ww", ".w.wwwwww.")
JUNK = {"y": (232, 196, 66), "r": (196, 62, 54), "b": (78, 128, 186), "c": (170, 122, 76), "w": (226, 224, 214), "k": (30, 24, 40), "p": (190, 110, 255)}


def hose(i, z):
    """One bulge of the hose. Each is a bone, so that a lump can run through all of them."""
    return {f"hose_{i}": ("gun", [0, 3.5, z + 1], None, [
        ("fold", [-1.5, 2, z], [3, 3, 1], HOSE_RIB, 0.3), ("dip", [-1, 2.5, z + 1], [2, 2, 1], HOSE, 0.4)])}


BIN = {
    "gun": ("root", [0, 0, 1.5], None, [
        # A dustbin of ribbed zinc on its side, eight-sided.
        ("wide", [-2.5, 2, -12], [5, 3, 10], drawn(ZINC, {"w": LINE}, fine=True, east=SIGN, west=SIGN), 0),
        ("high", [-1.5, 1, -12], [3, 5, 10], ZINC, 0.02), ("core", [-2, 1.5, -12], [4, 4, 10], ZINC, 0.1),
        *[(f"rib_{part}_{z}", o, s, RIB, 0.2 + more) for z in (-12, -3) for part, o, s, more in (("wide", [-2.5, 2, z], [5, 3, 1], 0), ("high", [-1.5, 1, z], [3, 5, 1], 0.02), ("core", [-2, 1.5, z], [4, 4, 1], 0.1))],
        # A slot to look in: all that turns in there.
        ("slot_frame", [-1, 5, -10], [2, 1, 5], STEEL, 0.3),
        ("slot", [-1, 6, -10], [2, 1, 5], drawn(VOID, JUNK, fine=True, up=("kppk", "kypk", "kppk", "kprk", "kppk", "kbpk", "kppk", "kpwk", "kcpk", "kppk")), -0.2),
        ("bail_left", [-3.5, 3, -9], [1, 1, 4], STEEL, -0.25), ("bail_right", [2.5, 3, -9], [1, 1, 4], STEEL, -0.25),
        # Behind it the frame, with the grip and the stock.
        ("frame", [-1, 1, -3], [2, 2, 4], STEEL, 0.2), ("frame_top", [-1, 3, -2], [2, 1, 2], PAINT, 0.1),
        ("stock", [-1, 1, 1], [2, 2, 7], STEEL, -0.1, [-10, 0, 0], [0, 2, 1]), ("stock_rail", [-1, 3, 4], [2, 1, 3], PAINT, 0, [-10, 0, 0], [0, 2, 1]),
        ("butt", [-1, -1, 8], [2, 5, 1], HOSE, 0.3, [-10, 0, 0], [0, 2, 1]),
        ("guard", [-1, -1, -4], [2, 1, 5], STEEL, -0.35), ("guard_front", [-1, -1, -4], [2, 3, 1], STEEL, -0.34), ("trigger", [-1, 0, -2], [2, 1, 1], BRASS, -0.3, [15, 0, 0]),
        # Where the hose goes in, with a pipe that leads the air back out.
        ("collar", [-1.5, 2, -14], [3, 3, 2], STEEL, 0.15), ("collar_ring", [-2, 1.5, -13], [4, 4, 1], BRASS, 0.1),
        ("pipe", [2, 1, -15], [1, 1, 6], BRASS, -0.15), ("valve", [2, 2, -15], [1, 1, 1], PAINT, 0.15),
    ]),
    "lid": ("gun", [0, 6, -2], None, [
        ("lid_wide", [-2.5, 2, -2], [5, 3, 1], RIB, 0.3), ("lid_high", [-1.5, 1, -2], [3, 5, 1], RIB, 0.32), ("lid_core", [-2, 1.5, -2], [4, 4, 1], RIB, 0.35),
        ("panel", [-2, 4, -1], [4, 1, 1], drawn(STEEL, {"o": OFF}, fine=True, south=("oo.oo.oo", "oo.oo.oo")), 0.12), ("hinge", [-1, 5, -3], [2, 1, 2], BRASS, 0.1),
    ]),
    **{f"lamp_{i}": ("lid", [0, 5, 0], None, [("light", [x, 4, -1], [1, 1, 1], VOID, 0.16)]) for i, x in ((1, -2), (2, -0.5), (3, 1))},
    **hose(1, -16), **hose(2, -18),
    # A funnel of steel with a mouth that is never empty.
    "nozzle": ("gun", [0, 3.5, -18], None, [
        ("neck", [-1.5, 2, -20], [3, 3, 2], STEEL, 0.2),
        ("flare_wide", [-2.5, 2, -22], [5, 3, 2], ZINC, 0.1), ("flare_high", [-1.5, 1, -22], [3, 5, 2], ZINC, 0.12), ("flare_core", [-2, 1.5, -22], [4, 4, 2], ZINC, 0.2),
        ("lip_wide", [-2.5, 2, -23], [5, 3, 1], RIB, 0.4), ("lip_high", [-1.5, 1, -23], [3, 5, 1], RIB, 0.42), ("lip_core", [-2, 1.5, -23], [4, 4, 1], RIB, 0.5),
        ("throat", [-2, 1.5, -23], [4, 4, 1], drawn(DARK, {"v": VOID, "d": (72, 30, 110)}, fine=True, north=("........", "..dddd..", ".ddvvdd.", ".dvvvvd.", ".dvvvvd.", ".ddvvdd.", "..dddd..", "........")), 0.55),
        ("tooth_top", [-1, 6, -23], [2, 1, 1], PAINT, 0.1), ("tooth_low", [-1, 0, -23], [2, 1, 1], PAINT, 0.1),
    ]),
    "fist": ("gun", [0, 1, -14], [-10, 0, 0], [("handle_front", [-1, -2, -17], [2, 3, 2], PAINT, 0.05), ("strap", [-1, 1, -17], [2, 1, 2], BRASS, 0.2)]),
    "grip": ("gun", [0, 2, 0], [18, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], HOSE, 0.1), ("heel", [-1, -4, 0], [2, 1, 3], PAINT, 0.15)]),
    # The dust bag. It swells while the thing breathes in.
    "magazine": ("gun", [0, 1, -8], None, [("bag", [-2, -2, -11], [4, 3, 4], drawn(BAG, {"p": PATCH, "s": (210, 190, 150)}, fine=True, east=("........", ".sppps..", "..ppp...", ".sppps..", "........"), west=("........", "........", "....sps.", "....ppp.", "....sps.")), 0),
                                           ("bag_low", [-1, -3, -10], [2, 1, 2], BAG, 0.35), ("clip", [-2, 1, -10], [4, 1, 1], BRASS, 0)]),
}


def spit(arms):
    """A lump runs up the hose, the funnel opens like a mouth, and the lid jumps."""
    lump = lambda at: {"scale": keys({0: [1, 1, 1], at: [1.75, 1.75, 1.1], at + 0.09: [0.8, 0.8, 1], at + 0.2: [1, 1, 1]})}
    return fire(arms, 0.6, 14, 5, hose_1=lump(0.02), hose_2=lump(0.05),
                nozzle={"scale": keys({0: [1.5, 1.5, 0.8], 0.12: [1.7, 1.7, 0.7], 0.28: [0.8, 0.8, 1.2], 0.45: [1, 1, 1]})},
                lid={"rotation": keys({0: [0, 0, 0], 0.08: [-62, 0, 0], 0.26: [-50, 0, 0], 0.36: [8, 0, 0], 0.44: [-10, 0, 0], 0.52: [0, 0, 0]})},
                magazine={"scale": keys({0: [1, 1, 1], 0.1: [0.7, 0.55, 0.7], 0.6: [0.8, 0.7, 0.8]})})


def breathe(length=3.0):
    """No round goes in: it eats what lies about for two seconds, chews, and presses it into a cube."""
    gulps = [0.3 + 0.3 * i for i in range(6)]
    swell = {0: [0.8, 0.7, 0.8]}
    for i, t in enumerate(gulps):
        swell[round(t, 2)] = [0.85 + 0.09 * i, 0.8 + 0.09 * i, 0.85 + 0.09 * i]
        swell[round(t + 0.12, 2)] = [0.8 + 0.09 * i, 0.72 + 0.09 * i, 0.8 + 0.09 * i]
    lump = lambda late: {"scale": keys({0: [1, 1, 1], **{round(t + d, 2): v for t in gulps for d, v in ((late, [1.4, 1.4, 1]), (late + 0.12, [0.95, 0.95, 1]))}, 2.3: [1, 1, 1]})}
    shake = {0: [0, 0, 0], 0.2: [-5, 0, 0]}
    shake.update({round(0.3 + 0.15 * i, 2): [-5 + (0.9 if i % 2 else -0.9), 0, 1.2 if i % 2 else -1.2] for i in range(13)})
    shake.update({2.3: [6, 0, 10], 2.45: [9, 0, 10], 2.52: [-3, 0, 4], 2.72: [4, 0, 0], 3.0: [0, 0, 0]})
    left = LEFT["rotation"]
    return {"animation_length": length, "bones": {
        "right_arm": static(RIGHT),
        # At the end the hand comes back and gives the bin a slap.
        "left_arm": {"rotation": keys({0: left, 2.1: left, 2.35: [-88, 26, 62], 2.5: [-70, 26, 62], 2.7: left}), "position": keys({0: LEFT["position"], 2.1: LEFT["position"], 2.35: [3, 6, 2], 2.5: [1, 3, 0], 2.7: LEFT["position"]})},
        "root": {"rotation": keys(shake)},
        "nozzle": {"scale": keys({0: [1, 1, 1], 0.2: [1.25, 1.25, 0.9], **{round(t, 2): [1.35, 1.35, 0.85] for t in gulps}, **{round(t + 0.15, 2): [1.12, 1.12, 1] for t in gulps}, 2.3: [1, 1, 1]})},
        "hose_2": lump(0.03), "hose_1": lump(0.1),
        "lid": {"rotation": keys({0: [0, 0, 0], **{round(t + 0.1, 2): [-9, 0, 0] for t in gulps}, **{round(t + 0.2, 2): [0, 0, 0] for t in gulps}, 2.5: [-28, 0, 0], 2.62: [0, 0, 0]})},
        "magazine": {"scale": keys({**swell, 2.3: [1.35, 1.3, 1.35], 2.5: [0.9, 0.8, 0.9], 2.7: [1, 1, 1]})}}}


# --- The cube, and what flies about ---------------------------------------------------------------------------------------

def rubbish(side, seed):
    """One side of a cube: things pressed flat into each other, each lit from above and with a shadow at its edge."""
    rng = random.Random(seed)
    colours = [(112, 118, 126), (150, 156, 160), (166, 118, 70), (134, 92, 54), (214, 208, 190), (186, 58, 50), (70, 116, 170), (226, 184, 58), (86, 134, 84), (92, 70, 118)]
    grid = [[None] * side for _ in range(side)]
    for n in range(60):
        w, h = rng.randint(3, 9), rng.randint(2, 6)
        if rng.random() < 0.5:
            w, h = h, w
        x0, y0, c = rng.randint(-2, side - 2), rng.randint(-2, side - 2), rng.choice(colours)
        slant = rng.choice((-1, 0, 0, 1))
        for y in range(h):
            for x in range(w):
                px, py = x0 + x + slant * (y // 2), y0 + y
                if 0 <= px < side and 0 <= py < side:
                    light = 1.22 if y == 0 else 0.6 if y == h - 1 or x == w - 1 else 1.08 if x == 0 else 1
                    if (x + 2 * y + n) % 7 == 0:
                        light *= 0.86
                    grid[py][px] = tuple(max(0, min(255, int(v * light))) for v in c)
    return grid


def cube(seed, strap):
    """A box whose faces are drawings, as `drawn` wants them: every colour a letter of its own."""
    side, faces, names = 20, {}, {}
    for i, face in enumerate(("up", "down", "east", "north", "west", "south")):
        rows = []
        for row in rubbish(side, seed + i):
            line = ""
            for c in row:
                c = c or (60, 56, 66)
                line += names.setdefault(c, chr(0x100 + len(names)))
            rows.append(line)
        faces[face] = tuple(rows)
    lumps = [("can", [-3, 5, -4], [3, 1, 2], metal((172, 176, 182)), 0, [0, 24, 8]), ("can_ring", [-3, 5, -4], [1, 1, 2], plastic((190, 54, 48)), 0.08, [0, 24, 8], [-1.5, 5.5, -3]),
             ("card", [5, -2, -3], [1, 4, 5], paper((176, 128, 78)), -0.2, [0, 0, 9]), ("peel", [-6, 0, 1], [1, 3, 2], plastic((236, 200, 60)), -0.1, [20, 0, -12]),
             ("sock", [1, -6, 1], [2, 1, 3], cloth((96, 146, 190)), 0, [0, 30, 0]), ("pipe", [2, 2, 4], [1, 1, 3], metal((196, 150, 72)), 0, [18, 30, 0]), ("sheet", [-4, -3, -6], [4, 3, 1], paper((228, 222, 204)), -0.3, [0, 8, 14])]
    bands = [("strap_a", [-5, -5, -1], [10, 10, 2], strap, 0.2), ("strap_b", [-1, -5, -5], [2, 10, 10], strap, 0.22)]
    return [("press", [-5, -5, -5], [10, 10, 10], drawn((60, 56, 66), {k: c for c, k in names.items()}, fine=True, **faces), 0), *lumps, *bands]


SCRAPS = [("...ww...", "..wwww..", ".wwgww..", ".wgwwww.", "..wwwgw.", "..wwww..", "...ww...", "........"), ("........", "..ccccc.", "..cCCcc.", ".ccCCc..", ".cccccc.", "..ccccc.", "........", "........"),
          ("........", "...rr...", "..rRRr..", "..rRRr..", "..mrrm..", "..mmmm..", "...mm...", "........"), ("......y.", ".....yy.", "....yy..", ".y.yy...", ".yyyY...", "..yyyy..", "....yyy.", "........")]
COLOURS = {"w": (236, 230, 214), "g": (168, 162, 156), "c": (178, 130, 78), "C": (126, 88, 50), "r": (204, 60, 52), "R": (240, 226, 214), "m": (168, 172, 180), "y": (240, 204, 66), "Y": (150, 110, 40)}


def wind():
    """A curl of air that winds itself up. White: the gun tints it."""
    frames = []
    for i in range(4):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        for px in range(32):
            for py in range(32):
                x, y = (px + 0.5) / 16 - 1, (py + 0.5) / 16 - 1
                r, a = math.hypot(x, y), math.atan2(y, x)
                turn = (a / math.tau * 2 + r * 1.5 + i / 4) % 1
                v = max(0, 1 - abs(turn - 0.5) / 0.17) * min(1, r * 2.2) * max(0, 1 - max(0, r - 0.6) / 0.38)
                if v > 0.08:
                    img.putpixel((px, py), (255, 255, 255, round(v * 5) * 45))
        frames.append(img)
    return frames


def crunch():
    """Dust and bits that burst out of the press on all sides."""
    rng, frames = random.Random(4), []
    bits = [(rng.uniform(0, math.tau), rng.uniform(0.5, 0.95), rng.uniform(0.05, 0.1), rng.choice([(236, 230, 214), (178, 130, 78), (204, 60, 52), (240, 204, 66), (168, 172, 180)])) for _ in range(20)]
    puffs = [(rng.uniform(0, math.tau), rng.uniform(0.3, 0.62), rng.uniform(0.16, 0.28)) for _ in range(11)]
    for i in range(5):
        t = (i + 1) / 5
        img = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
        for px in range(48):
            for py in range(48):
                x, y = (px + 0.5) / 24 - 1, (py + 0.5) / 24 - 1
                for a, far, wide in puffs:
                    d = math.hypot(x - math.cos(a) * far * t ** 0.5, y - math.sin(a) * far * t ** 0.5) / (wide * (1.25 - 0.9 * t) + 0.01)
                    if d < 1:
                        img.putpixel((px, py), (168, 152, 172, 235) if d < 0.6 and y < 0.1 else (112, 96, 124, 235))
                for a, far, wide, c in bits:
                    if max(abs(x - math.cos(a) * far * t ** 0.6), abs(y - math.sin(a) * far * t ** 0.6)) < wide * (1.1 - 0.5 * t):
                        img.putpixel((px, py), c + (255,))
        frames.append(img)
    return frames


if __name__ == "__main__":
    save("garbage_collector", BIN, sockets(3.5, -24, 6), animations(LEFT, spit, 3.0, [0, 0, 0], reloaded=breathe()), detail=2)
    save_shot("garbage_collector", "cube", {"cube": ("root", [0, 0, 0], None, cube(20, metal((86, 82, 100))))}, detail=2, size=64)
    save_shot("garbage_collector", "bale", {"cube": ("root", [0, 0, 0], None, cube(40, VOID))}, detail=2, size=64)
    for name, s in zip(("paper", "card", "can", "peel"), SCRAPS):
        save_sprite("garbage_collector", name, [letters(s, COLOURS).transpose(turn) if turn is not None else letters(s, COLOURS) for turn in (None, Image.Transpose.ROTATE_90, Image.Transpose.ROTATE_180, Image.Transpose.ROTATE_270)])
    save_sprite("garbage_collector", "wind", wind())
    save_sprite("garbage_collector", "crunch", crunch())
