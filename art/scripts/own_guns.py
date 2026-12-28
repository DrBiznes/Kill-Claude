"""Writes the Rubber Duck Launcher, the Pop-Up Blocker and 404 (docs/m1b/arsenal.md §2c), and the Pea Shooter (docs/layers/frontier/README.md 5a).

Run from the repo root: python3 art/scripts/own_guns.py [name]   (needs Pillow)
"""
import sys

from gun_kit import DARK, GREY, LEFT, RIGHT, SCREEN, TEAL, WHITE, drawn, keys, save, static

YELLOW, LIGHT, AMBER, BEAK, TILE = (255, 214, 58), (255, 232, 118), (226, 168, 34), (238, 122, 42), (188, 226, 232)
PLASTIC, PUTTY, PINK, INK, BRASS = (206, 200, 184), (168, 161, 146), (240, 96, 96), (30, 34, 40), (222, 166, 60)
L = {"T": TEAL, "D": DARK, "G": GREY, "W": WHITE, "Y": YELLOW, "l": LIGHT, "a": AMBER, "O": BEAK, "P": PINK, "k": INK, "p": PUTTY, "s": SCREEN, "B": BRASS}
GRIP = ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)])


def disc(name, y, r, z, d, colour, grow=0.0):
    """A short round piece along the barrel, of three boxes. `r` is a whole number from 2 up."""
    half, most = max(1, r // 2), r - 1
    return [(name + "_wide", [-r, y - half, z], [2 * r, 2 * half, d], colour, grow), (name + "_high", [-half, y - r, z], [2 * half, 2 * r, d], colour, grow + 0.02),
            (name + "_core", [-most, y - most, z], [2 * most, 2 * most, d], colour, grow + 0.04)]


def around(parent, middle, z, names, first, cubes):
    """The same cubes several times round a middle, each a bone of its own."""
    return {n: (parent, [0, middle, z], [0, 0, first + i * 360 / len(names)], cubes(i)) for i, n in enumerate(names)}


# A toy that somebody took seriously: a fat yellow barrel on a real receiver, a duck for a sight, and six more in a drum who look out.
DRUM = -2
DUCK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -9], [3, 3, 10], drawn(WHITE, L, east=("..........", ".D.DD.DD..", "TT........"), west=("..........", "..DD.DD.D.", "........TT")), 0),
        ("top_cover", [-1, 5, -8], [2, 1, 9], GREY, 0),
        *disc("tube", 3.5, 3, -16, 7, drawn(YELLOW, L, up=("." * 6, "l" * 6), down=("a" * 6,) * 7)),
        *disc("collar", 3.5, 4, -18, 2, TEAL, -0.12),
        ("bore", [-3, 0.5, -18], [6, 6, 1], drawn(TEAL, L, north=("TYYYYT", "YkYYkY", "YYOOYY", "YOOOOY", "kYYYYk", "TkkkkT")), 0.16),
        *disc("band", 3.5, 3, -10, 1, GREY, 0.2),
        ("strap", [-1, 6.2, -16], [2, 1, 6], AMBER, -0.1),
        ("bolt", [1.5, 3, -5], [1, 1, 2], GREY, -0.1),
        ("stock_top", [-0.5, 4, 1], [1, 1, 6], GREY, 0),
        ("stock_bottom", [-0.5, 2, 1], [1, 1, 6], DARK, 0),
        ("butt", [-1, 1, 7], [2, 5, 1], drawn(DARK, L, south=("YY", "YY", "..", "..", "..")), 0.05),
        ("foregrip", [-1, -2, -15], [2, 3, 2], DARK, 0),
        ("foregrip_cap", [-1, -2.6, -15], [2, 1, 2], YELLOW, 0.1),
    ]),
    "duck": ("gun", [0, 7, -12], None, [
        ("duck_body", [-1.5, 7, -14], [3, 2, 4], drawn(YELLOW, L, east=("....", "aaa."), west=("....", ".aaa")), 0),
        ("duck_tail", [-1, 8.3, -10.4], [2, 1, 1], LIGHT, 0),
        ("duck_head", [-1, 8.8, -14.4], [2, 2, 2], drawn(YELLOW, L, east=(".k", ".."), west=("k.", "..")), 0.2),
        ("duck_beak", [-0.5, 9, -15.6], [1, 1, 1], BEAK, 0),
    ]),
    "grip": GRIP,
    "magazine": ("gun", [0, 1, -4], None, [
        *disc("drum_front", DRUM, 4, -10, 1, TILE), *disc("drum_back", DRUM, 4, -5, 1, drawn(TILE, L, south=("TT", "TT"))),
        ("axle", [-1, DRUM - 1, -9], [2, 2, 4], TEAL, 0),
        ("clip", [-1, 1.4, -10], [2, 1, 6], GREY, 0.1),
    ]),
    **around("magazine", DRUM, -7, ["duck_%d" % i for i in range(1, 7)], 0, lambda i: [
        ("sitter", [-1, DRUM + 2.1, -8.5], [2, 2, 3], drawn(YELLOW, L, up=("kk", "..", "..")), 0),
        ("sitter_beak", [-0.5, DRUM + 3.7, -7.8], [1, 1, 1], BEAK, -0.05)]),
    **around("magazine", DRUM, -7, ["bar_%d" % i for i in range(1, 7)], 30, lambda i: [("bar", [-0.5, DRUM + 3, -9], [1, 1, 4], TILE, -0.35)]),
}

# An office computer with a trigger. What flies out of the slot in front is what the little monitor shows its owner.
PAGE = ("TTTPT"[1:], "WWWW", "WppW", "WWWW")
POPUP = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("case", [-1.5, 2, -9], [3, 2, 11], drawn(PLASTIC, L, east=("...........", ".G.G.G.G..."), west=("...........", "...G.G.G.G.")), 0),
        ("stripe", [-1.5, 1, -9], [3, 1, 10], PUTTY, -0.06),
        # The monitor: a bezel, and the tube that gets smaller towards the front.
        ("monitor", [-3, 2.8, -5], [6, 5, 2], drawn(PLASTIC, L, south=("......", ".TTTP.", ".ssss.", ".sTss.", "....T.")), 0),
        ("tube", [-2, 3.4, -8], [4, 4, 3], drawn(PUTTY, L, up=("DDDD", "....", "DDDD")), 0),
        ("tube_end", [-1, 3.6, -10], [2, 3, 2], PUTTY, 0),
        ("note", [3, 4.8, -4.9], [1, 2, 2], drawn(YELLOW, L, east=("..", "a."), west=("..", ".a")), -0.35),
        # A window that got out on its own.
        ("popup", [-5.2, 5.8, -5.6], [4, 3, 1], drawn(WHITE, L, south=("TTTP", "WppW", "WWWW"), north=("TTTT", "WWWW", "WWWW"), up=("TTTT",)), -0.2),
        ("feeder", [-1.5, 2, -15], [3, 2, 6], DARK, 0),
        ("slot_top", [-3, 4.6, -16], [6, 1, 7], drawn(PLASTIC, L, up=("......", ".G..G.")), 0),
        ("slot_bottom", [-3, 1.4, -16], [6, 1, 7], PLASTIC, 0),
        ("slot_light", [-2.5, 2.6, -15.5], [5, 2, 6], TEAL, -0.02),
        ("slot_left", [-3, 2.4, -16], [1, 2, 4], PUTTY, -0.05),
        ("slot_right", [2, 2.4, -16], [1, 2, 4], PUTTY, -0.05),
        ("window", [-2, 2.9, -17.2], [4, 1, 4], drawn(WHITE, L, up=("TTTP", "WWWW", "WppW", "WWWW")), -0.2),
        ("cable", [1.4, 3.2, -2], [1, 1, 4], DARK, -0.2),
        ("stock", [-0.5, 2, 2], [1, 1, 5], DARK, 0),
        ("butt", [-1, 0.5, 7], [2, 4, 1], drawn(PUTTY, L, south=("..", "DD", "DD", "..")), 0.05),
        ("foregrip", [-1, -1.6, -13], [2, 3, 2], PUTTY, 0),
    ]),
    "grip": GRIP,
    # Windows one behind the other, each a step lower, as they pile up on a desk.
    "magazine": ("gun", [0, 1, -4], [-6, 0, 0], [
        *[("page_%d" % (i + 1), [-2, -2 - 0.8 * i, -8 + 1.1 * (4 - i)], [4, 4, 1], drawn(WHITE, L, south=PAGE, north=("PTTT", "WWWW", "WppW", "WWWW"), up=("TTTT",), east=("T", "W", "W", "W"), west=("T", "W", "W", "W")), -0.1) for i in range(5)],
        ("mag_side", [-0.5, -3, -8.5], [1, 5, 6], DARK, -0.1),
        ("mag_base", [-1.5, -6.2, -8.4], [3, 1, 3], DARK, 0),
    ]),
}

# A fine white pistol whose middle was not found. The pieces that are left hang where they belong, every broken edge glows, and dots mark the rest.
LOST = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("slide_back", [-1.5, 3, -2], [3, 3, 5], drawn(WHITE, L, east=(".....", "BD.D.", "....."), west=(".....", ".D.DB", "....."), south=("...", ".T.", "...")), 0),
        ("slide_low", [-1.5, 3, -4], [3, 1, 2], WHITE, -0.01),
        ("slide_right", [0.5, 4, -3], [1, 2, 1], WHITE, -0.01),
        ("break_low", [-1.5, 3, -5], [3, 1, 1], TEAL, -0.2),
        ("break_right", [0.5, 4, -4], [1, 2, 1], TEAL, -0.2),
        ("break_left", [-1.5, 4, -3], [2, 2, 1], TEAL, -0.2),
        ("frame", [-1, 2, -4], [2, 1, 7], DARK, 0),
        ("frame_line", [-1, 2.6, -4], [2, 1, 6], BRASS, 0.06),
        ("guard", [-0.5, -0.5, -4], [1, 1, 3], BRASS, -0.2),
        ("guard_front", [-0.5, 0, -4], [1, 2, 1], BRASS, -0.2),
        ("trigger", [-0.5, 0.4, -2], [1, 2, 1], TEAL, -0.25),
        ("hammer", [-0.5, 5, 2.6], [1, 2, 1], BRASS, -0.1),
        ("sight_l", [-1.3, 6, 1], [1, 1, 1], DARK, -0.15),
        ("sight_r", [0.3, 6, 1], [1, 1, 1], DARK, -0.15),
    ]),
    "front": ("gun", [0, 4.5, -10], None, [
        ("slide_front", [-1.5, 3, -14], [3, 3, 4], drawn(WHITE, L, east=("....", ".D.D", "...."), west=("....", "D.D.", "....")), 0),
        ("slide_top", [-1.5, 5, -10], [3, 1, 1], WHITE, -0.01),
        ("slide_left", [-1.5, 3, -10], [1, 2, 2], WHITE, -0.01),
        ("edge_top", [-0.5, 5, -9], [2, 1, 1], TEAL, -0.2),
        ("edge_left", [-1.5, 3, -8], [1, 2, 1], TEAL, -0.2),
        ("edge_low", [-0.5, 3, -10], [2, 2, 1], TEAL, -0.2),
        ("frame_front", [-1, 2, -13], [2, 1, 3], DARK, 0),
        ("crown", [-1.5, 3, -15], [3, 3, 1], drawn(BRASS, L, north=("...", ".k.", "...")), 0.08),
        ("sight_front", [-0.5, 6, -13.5], [1, 1, 1], TEAL, -0.2),
    ]),
    # What is left of the piece between, and dots where its corners should be.
    "crumbs": ("gun", [0, 4.5, -6.5], None, [
        ("crumb_1", [-1.4, 4.6, -6.2], [1, 1, 2], WHITE, -0.15),
        ("crumb_2", [0.4, 3.1, -7.2], [1, 1, 1], TEAL, -0.2),
        ("crumb_3", [0.3, 4.9, -5.6], [1, 1, 1], WHITE, -0.25),
        ("crumb_4", [-0.9, 3, -5.8], [1, 1, 1], BRASS, -0.28),
        ("crumb_5", [-0.4, 4.2, -7.8], [1, 1, 1], WHITE, -0.3),
        *[("dot_%d" % i, [x - 0.5, y - 0.5, z - 0.5], [1, 1, 1], TEAL, -0.38) for i, (x, y, z) in enumerate((x, y, z) for x in (-1.5, 1.5) for y in (3, 6) for z in (-5, -6.5, -8))],
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [
        ("handle", [-1, -1.5, -0.5], [2, 4, 3], WHITE, 0),
        ("handle_side", [-1, -1, 0], [2, 3, 2], drawn(DARK, L, east=("..", ".B", ".."), west=("..", "B.", "..")), 0.1),
        # A slice is gone here too.
        ("handle_edge", [-1, -2.2, -0.5], [2, 1, 3], TEAL, -0.3),
        ("handle_low", [-1, -4, -0.5], [2, 1, 3], WHITE, 0),
    ]),
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -5, -0.5], [2, 1, 3], BRASS, 0.08), ("mag", [-0.5, -4.5, 0], [1, 5, 2], TEAL, -0.05)]),
}

# The shooting gallery's .22: a small bright rifle with a lever, six peas in a jar on top, and what is left of its chain.
RED, CREAM, BARREL, JAR, PEA, HUSK = (206, 58, 44), (244, 232, 204), (74, 86, 104), (204, 228, 226), (118, 190, 62), (168, 222, 98)
L |= {"R": RED, "C": CREAM, "b": BARREL, "e": PEA, "h": HUSK, "r": (150, 38, 30)}
PEAS = [(-0.9, 0), (0.9, 0), (0, 1), (-0.9, 2), (0.9, 2), (0, 3)]
PEA_SHOOTER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1, 2, -5], [2, 3, 6], drawn(BRASS, L, east=("......", ".kkk..", "......"), west=("......", "..RR..", "..RR..")), 0.05),
        ("barrel", [-0.5, 4, -19], [1, 1, 14], BARREL, 0.15),
        ("tube", [-0.5, 2.7, -16], [1, 1, 11], drawn(BRASS, L), -0.05),
        ("band_1", [-1, 2.4, -15], [2, 3, 1], BRASS, -0.05),
        ("fore_end", [-1, 2, -12], [2, 2, 7], drawn(RED, L, east=(".......", "CCCCCCC"), west=(".......", "CCCCCCC"), down=("rr",) * 7), 0.12),
        ("muzzle", [-1, 3.5, -20], [2, 2, 2], drawn(RED, L, north=("CC", "CC")), 0.05),
        ("bore", [-0.5, 4, -20.2], [1, 1, 1], INK, 0),
        ("sight_front", [-0.5, 5.5, -18.6], [1, 1, 1], TEAL, -0.2),
        ("sight_back", [-1, 5, -1], [2, 1, 1], drawn(BARREL, L, south=("b.",)), -0.1),
        ("hammer", [-0.5, 4.8, 0.8], [1, 1, 1], BARREL, -0.1),
        ("wrist", [-1, 2, 1], [2, 2, 3], RED, 0.05),
        ("stock", [-1, 0.6, 4], [2, 3, 5], drawn(RED, L, east=(".....", ".CC..", "....."), west=(".....", "..CC.", ".....")), 0.12),
        ("comb", [-1, 3.2, 4.5], [2, 1, 4], RED, -0.05),
        ("butt", [-1, 0.2, 9], [2, 4, 1], CREAM, 0.15),
        ("ring", [-0.5, -0.4, 7], [1, 1, 1], BRASS, 0),
    ]),
    "lever": ("gun", [0, 2, -2], None, [
        ("lever_front", [-0.5, 0, -2.5], [1, 2, 1], BRASS, -0.15), ("lever_low", [-0.5, -0.8, -2.5], [1, 1, 5], BRASS, -0.15), ("lever_back", [-0.5, -0.4, 1.7], [1, 2, 1], BRASS, -0.15),
        ("trigger", [-0.5, 0.6, -0.8], [1, 1, 1], BARREL, -0.25)]),
    "chain_1": ("gun", [0, -0.2, 7.5], None, [("link_1", [-0.5, -1.7, 7], [1, 2, 1], GREY, -0.2)]),
    "chain_2": ("chain_1", [0, -1.5, 7.5], None, [("link_2", [-0.5, -3, 7], [1, 2, 1], BARREL, -0.2)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -2, 0.4], [2, 4, 2], drawn(RED, L, east=("..", "C.", "..", ".."), west=("..", ".C", "..", "..")), -0.05)]),
    # The jar leans to the right, out of the way of the sights. Its glass is four posts, so that the peas can be counted.
    "magazine": ("gun", [0, 4, -3], [0, 0, -42], [
        ("foot", [-1.5, 5, -4.5], [3, 1, 3], BRASS, -0.05),
        ("lid", [-1.5, 10, -4.5], [3, 1, 3], RED, 0.05),
        *[("glass_%d" % i, [x, 6, z], [1, 4, 1], JAR, -0.32) for i, (x, z) in enumerate([(-1.7, -4.7), (0.7, -4.7), (-1.7, -2.3), (0.7, -2.3)])]]),
    **{"pea_%d" % (i + 1): ("magazine", [x, 6.5 + y, -3], None, [("pea_%d" % (i + 1), [x - 0.5, 6 + y, -3.5], [1, 1, 1], drawn(PEA, L, south=("h",), up=("h",)), 0.12 if x else 0.2)]) for i, (x, y) in enumerate(PEAS)},
}

def sockets(muzzle_y, muzzle_z, top):
    return {"attachment_optic": ("gun", [0, top, -3]), "attachment_muzzle": ("gun", [0, muzzle_y, muzzle_z]), "attachment_bayonet": ("gun", [0, 2, muzzle_z + 3])}


def equip(arms):
    return {"animation_length": 0.5, "bones": {**arms, "root": {
        "rotation": keys({0: [50, -20, 0], 0.35: [-4, 0, 0], 0.5: [0, 0, 0]}),
        "position": keys({0: [2, -12, 4], 0.35: [0, 0.5, 0], 0.5: [0, 0, 0]})}}}


def fire(arms, length, up, back, **more):
    return {"animation_length": length, "bones": {**arms, "root": {
        "rotation": keys({0: [0, 0, 0], round(length * 0.2, 3): [up, 0, 0], length: [0, 0, 0]}),
        "position": keys({0: [0, 0, 0], round(length * 0.2, 3): [0, 0, back], length: [0, 0, 0]})}, **more}}


def reload(length, left, down, mag_off, roll):
    """The left hand takes the magazine out, comes back with a full one and pushes it in. `length` is the gun's reload time."""
    at = lambda f: round(length * f, 3)
    grab = [-80, 20, 60]
    return {"animation_length": length, "bones": {
        "right_arm": static(RIGHT),
        "left_arm": {"rotation": keys({0: left["rotation"], at(.17): grab, at(.73): grab, at(.93): left["rotation"]}),
                     "position": keys({0: left["position"], at(.17): down, at(.33): [2, -16, 0], at(.5): [2, -16, 0], at(.67): down, at(.73): down, at(.93): left["position"]})},
        "magazine": {"position": keys({0: [0, 0, 0], at(.2): [0, 0, 0], at(.33): mag_off, at(.5): mag_off, at(.67): [0, 0, 0]})},
        "root": {"rotation": keys({0: [0, 0, 0], at(.17): [8, 0, roll], at(.63): [8, 0, roll], at(.68): [11, 0, roll], at(.93): [0, 0, 0]}),
                 "position": keys({0: [0, 0, 0], at(.17): [0, 1, 1], at(.63): [0, 1, 1], at(.68): [0, 1.6, 1], at(.93): [0, 0, 0]})}}}


def animations(left, fired, reload_s, mag_off, idle=None):
    arms = {"right_arm": static(RIGHT), "left_arm": static(left)}
    return {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, **({"animation_length": 2} if idle else {}), "bones": {**arms, **(idle or {})}},
        "equip": equip(arms), "fire": fired(arms), "reload": reload(reload_s, left, [2, -4, -6], mag_off, 18)}}


# The left hand of a pistol stays out of sight, as on Iron's Arms' six shooter.
AWAY = {"rotation": [-107.5, 0, 0], "position": [12, -8, 6]}
SQUEEZE = {"scale": keys({0: [1, 1, 1], 0.06: [1.25, 0.6, 1.25], 0.2: [0.9, 1.15, 0.9], 0.35: [1, 1, 1]})}
FLOAT = {"position": keys({0: [0, 0, 0], 1: [0, 0.35, -0.3], 2: [0, 0, 0]})}
CRUMBS = {"rotation": keys({0: [0, 0, 0], 1: [0, 0, 20], 2: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 1: [0, -0.3, 0], 2: [0, 0, 0]})}
SNAP = {"position": keys({0: [0, 0, 0], 0.05: [0, 0, 3.2], 0.4: [0, 0, 0]})}

# Down and up again with the lever after every shot. The chain swings.
LEVER = {"rotation": keys({0: [0, 0, 0], 0.08: [0, 0, 0], 0.18: [-48, 0, 0], 0.32: [0, 0, 0]})}
SWING = {"rotation": keys({0: [0, 0, 0], 0.08: [26, 0, 0], 0.22: [-14, 0, 0], 0.36: [0, 0, 0]})}
HANG = {"rotation": keys({0: [-4, 0, 3], 1: [4, 0, -3], 2: [-4, 0, 3]})}

GUNS = {
    "pea_shooter": (PEA_SHOOTER, sockets(4.5, -20, 6), animations(LEFT, lambda a: fire(a, 0.36, 3, 0.8, lever=LEVER, chain_1=SWING, chain_2=SWING), 0.8, [0, 13, 4], {"chain_1": HANG, "chain_2": HANG})),
    "duck_launcher": (DUCK, sockets(3.5, -18.5, 7), animations(LEFT, lambda a: fire(a, 0.4, 9, 3, duck=SQUEEZE), 1.8, [0, -12, 3])),
    "popup_blocker": (POPUP, sockets(4, -15.5, 7), animations(LEFT, lambda a: fire(a, 0.2, 2, 1.2), 1.7, [0, -13, 4])),
    "not_found": (LOST, sockets(4.5, -12.5, 7), animations(AWAY, lambda a: fire(a, 0.5, 14, 1.5, front=SNAP), 1.5, [0, -12, 3], {"front": FLOAT, "crumbs": CRUMBS})),
}

if __name__ == "__main__":
    for gun in sys.argv[1:] or GUNS:
        save(gun, *GUNS[gun])
