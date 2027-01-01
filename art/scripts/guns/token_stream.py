"""Writes the Token Stream. Stream of Consciousness is this model too (`GunBuilds`), and there its brass tokens and its counter glow.

Run from anywhere: python3 art/scripts/guns/token_stream.py   (needs Pillow)
"""
from gun_kit import (LEFT, RIGHT, disc, drawn, glow, keys, letters, metal, rubber, save, save_sprite, static, wood)

# A coin changer that somebody gave a stock: walnut and blued steel, a brass coin slot on top, a pierced jacket round a brass barrel, and a curved magazine with
# a slit that shows the tokens stacked in it. Only the little counter is teal.
BLUED, BLUED_DARK = metal((62, 70, 90)), metal((38, 42, 56))
STEEL = metal((128, 136, 150))
BRASS, BRASS_DARK = metal((206, 158, 74)), metal((142, 102, 52))
WALNUT, GRIPPED = wood((116, 68, 40)), rubber((50, 40, 40))
COIN = {"c": (255, 214, 104), "C": (196, 142, 52), "k": (30, 28, 40), "t": (26, 242, 217), "w": (170, 255, 242), "d": (10, 62, 66)}

# The side of the receiver: a brass plate with three coins stamped in it, and the counter.
SIDE_R = drawn(BLUED, COIN, east=("...........", ".dtwd...cC.", ".dddd....C.", "..........."), west=("...........", ".cC.cC.cC..", ".CC.CC.CC..", "..........."))
JACKET = drawn(BLUED, COIN, east=(".......", ".k.k.k.", "......."), west=(".......", ".k.k.k.", "......."))
SLIT = ("kk", "cc", "Ck", "cc", "Ck", "cc")

BONES = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1.5, 2, -8], [3, 3, 11], SIDE_R, 0),
        ("belly", [-1, 1, -8], [2, 1, 9], BLUED_DARK, -0.02),
        # On top: the slot a token goes in, with a token half in it.
        ("cover", [-1, 5, -7], [2, 1, 8], BRASS_DARK, -0.08),
        ("slot", [-0.5, 5.3, -5], [1, 1, 4], BLUED_DARK, -0.02),
        ("coin_in", [-0.5, 5.6, -4], [1, 2, 2], drawn(glow((236, 176, 70)), COIN, east=("cc", "cC"), west=("cc", "Cc")), -0.3),
        # What glows on Stream of Consciousness, and only there: a Common glows nowhere.
        ("lamp", [1.5, 4, -3], [1, 1, 1], glow((26, 242, 217)), -0.3),
        ("lamp_left", [-2.5, 4, -3], [1, 1, 1], glow((26, 242, 217)), -0.3),
        *[("mag_glint_%d" % i, [-0.5, -1.2 - 1.6 * i, -7.45 - 0.2 * i], [1, 1, 1], glow((255, 198, 84)), -0.2) for i in range(2)],
        ("rear_sight", [-0.5, 6, 0], [1, 1, 1], BLUED_DARK, -0.2),
        ("front_sight", [-0.5, 4.3, -15], [1, 1, 1], BRASS, -0.25),
        ("bolt_knob", [1.5, 3.5, -1], [1, 1, 1], STEEL, -0.05),
        # The barrel in its pierced jacket, and a cup of a muzzle.
        ("jacket", [-1, 2.5, -14], [2, 2, 6], JACKET, 0.16),
        ("jacket_ring", [-1, 2.5, -15], [2, 2, 1], BRASS, 0.32),
        ("barrel", [-0.5, 3, -18], [1, 1, 4], BRASS, 0.1),
        *disc("muzzle", 3.5, 2, -19, 2, BLUED_DARK, -0.28),
        ("muzzle_lip", [-1, 2.5, -19.4], [2, 2, 1], BRASS, -0.05),
        # Wood where the hands are.
        ("forend", [-1, 0.8, -14], [2, 2, 6], WALNUT, 0.02),
        ("forend_cap", [-1, 0.8, -15], [2, 2, 1], BRASS_DARK, 0.04),
        ("stock_neck", [-1, 2, 3], [2, 2, 3], WALNUT, -0.1),
        ("stock", [-1, 1, 5], [2, 3, 4], WALNUT, 0),
        ("butt", [-1, 0.6, 9], [2, 4, 1], BRASS, 0.05),
        ("trigger_guard", [-0.5, -0.4, -3], [1, 1, 3], BRASS_DARK, -0.28),
        ("trigger", [-0.5, 0.2, -1.5], [1, 2, 1], STEEL, -0.3),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WALNUT, -0.02), ("handle_cap", [-1, -4, 0], [2, 1, 3], BRASS_DARK, -0.02)]),
    "magazine": ("gun", [0, 2, -6], [-7, 0, 0], [
        ("mag_well", [-1, 0, -7], [2, 2, 4], BLUED_DARK, 0.14),
        ("mag_upper", [-1, -3, -7], [2, 3, 3], drawn(BLUED, COIN, east=("kcc", "kCk", "kcc"), west=("cck", "kCk", "cck")), 0),
        ("mag_lower", [-1, -6, -7.6], [2, 3, 3], drawn(BLUED, COIN, east=("kcc", "kCk", "kcc"), west=("cck", "kCk", "cck")), -0.02, [-10, 0, 0], [0, -3, -6]),
        ("mag_base", [-1, -7, -8.2], [2, 1, 4], BRASS, 0.08, [-10, 0, 0], [0, -3, -6]),
    ]),
}
SOCKETS = {
    "attachment_optic": ("gun", [0, 6, -4]),
    "attachment_muzzle": ("gun", [0, 3.5, -19.5]),
    "attachment_bayonet": ("gun", [0, 2, -15]),
}


def moves():
    arms = {"right_arm": static(RIGHT), "left_arm": static(LEFT)}
    down = [2, -4, -6]  # left hand under the magazine
    return {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, "bones": arms},
        "equip": {"animation_length": 0.5, "bones": {**arms, "root": {
            "rotation": keys({0: [50, -20, 0], 0.35: [-4, 0, 0], 0.5: [0, 0, 0]}),
            "position": keys({0: [2, -12, 4], 0.35: [0, 0.5, 0], 0.5: [0, 0, 0]})}}},
        # One shot every 2 ticks: a short shake that ends before the next one restarts it.
        "fire": {"animation_length": 0.1, "bones": {**arms, "root": {
            "rotation": keys({0: [0, 0, 0], 0.04: [0.8, 0, 0], 0.1: [0, 0, 0]}),
            "position": keys({0: [0, 0, 0], 0.04: [0, 0, 0.8], 0.1: [0, 0, 0]})}}},
        "reload": {"animation_length": 1.5, "bones": {
            "right_arm": static(RIGHT),
            "left_arm": {"rotation": keys({0: LEFT["rotation"], 0.25: [-80, 20, 60], 1.1: [-80, 20, 60], 1.4: LEFT["rotation"]}),
                         "position": keys({0: LEFT["position"], 0.25: down, 0.5: [2, -16, 0], 0.75: [2, -16, 0], 1.0: down,
                                           1.1: down, 1.4: LEFT["position"]})},
            "magazine": {"position": keys({0: [0, 0, 0], 0.3: [0, 0, 0], 0.5: [0, -14, 4], 0.75: [0, -14, 4], 1.0: [0, 0, 0]}),
                         },
            "root": {"rotation": keys({0: [0, 0, 0], 0.25: [8, 0, 18], 0.95: [8, 0, 18], 1.02: [11, 0, 18], 1.4: [0, 0, 0]}),
                     "position": keys({0: [0, 0, 0], 0.25: [0, 1, 1], 0.95: [0, 1, 1], 1.02: [0, 1.6, 1], 1.4: [0, 0, 0]})}}},
    }}


# A token knocked out of an enemy, seen turning: face, three quarters, edge, three quarters.
FACE = ("..kkkk..", ".kccccCk", "kccccccC", "kccCCccC", "kccCCccC", "kccccccC", ".kccccCk", "..CCCC..")
TURN3 = ("...kkk..", "..kccCk.", "..kccccC", "..kcCccC", "..kcCccC", "..kccccC", "..kccCk.", "...CCC..")
EDGE = ("...kk...", "...cC...", "...cC...", "...cC...", "...cC...", "...cC...", "...cC...", "...CC...")

if __name__ == "__main__":
    save("token_stream", BONES, SOCKETS, moves())
    save_sprite("token_stream", "coin", [letters(rows, COIN) for rows in (FACE, TURN3, EDGE, TURN3, FACE, TURN3)])
