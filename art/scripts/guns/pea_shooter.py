"""Writes the Pea Shooter (docs/layers/frontier/README.md 5a): no gun of a run, but made like one.

Run from anywhere: python3 art/scripts/guns/pea_shooter.py   (needs Pillow)
"""
from gun_kit import BARREL, BRASS, CREAM, GREY, INK, JAR, L, LEFT, PEA, RED, TEAL, animations, drawn, fire, keys, save, sockets

# The shooting gallery's .22: a small bright rifle with a lever, six peas in a jar on top, and what is left of its chain.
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

# Down and up again with the lever after every shot. The chain swings.
LEVER = {"rotation": keys({0: [0, 0, 0], 0.08: [0, 0, 0], 0.18: [-48, 0, 0], 0.32: [0, 0, 0]})}
SWING = {"rotation": keys({0: [0, 0, 0], 0.08: [26, 0, 0], 0.22: [-14, 0, 0], 0.36: [0, 0, 0]})}
HANG = {"rotation": keys({0: [-4, 0, 3], 1: [4, 0, -3], 2: [-4, 0, 3]})}

if __name__ == "__main__":
    save("pea_shooter", PEA_SHOOTER, sockets(4.5, -20, 6), animations(LEFT, lambda a: fire(a, 0.36, 3, 0.8, lever=LEVER, chain_1=SWING, chain_2=SWING), 0.8, [0, 13, 4], {"chain_1": HANG, "chain_2": HANG}))
