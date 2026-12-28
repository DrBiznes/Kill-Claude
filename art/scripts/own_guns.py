"""Writes the Rubber Duck Launcher, the Pop-Up Blocker and 404 (stand-ins until they are made in Blockbench, docs/ENEMIES.md §8).

Run from the repo root: python3 art/scripts/own_guns.py [name]   (needs Pillow)
"""
import sys

from gun_kit import DARK, GREY, LEFT, RIGHT, SCREEN, TEAL, WHITE, keys, save, static

YELLOW, LIGHT, BEAK, TILE, PINK = (255, 214, 58), (255, 232, 118), (238, 122, 42), (188, 226, 232), (240, 96, 96)
GRIP = ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)])

# A stretch of bathroom pipe with a duck for a sight and a tub of ducks below.
DUCK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -8], [3, 3, 9], WHITE, 0),
        ("tube", [-2.5, 1, -16], [5, 5, 8], YELLOW, 0),
        ("mouth", [-3, 0.5, -18], [6, 6, 2], TEAL, 0),
        ("bore", [-2, 1.5, -18], [4, 4, 1], DARK, 0.12),
        ("ring_1", [-2.5, 1, -9], [5, 5, 1], GREY, 0.2),
        ("ring_2", [-2.5, 1, -13], [5, 5, 1], GREY, 0.2),
        ("tap", [-0.5, 5, -2], [1, 1, 1], GREY, 0),
        ("tap_bar", [-1.5, 6, -2], [3, 1, 1], GREY, -0.1),
        ("stock_top", [-0.5, 4, 1], [1, 1, 6], GREY, 0),
        ("stock_bottom", [-0.5, 2, 1], [1, 1, 6], DARK, 0),
        ("butt", [-1, 1, 7], [2, 5, 1], DARK, 0.05),
        ("foregrip", [-1, -2, -14], [2, 3, 2], DARK, 0),
    ]),
    "duck": ("gun", [0, 6, -10], None, [
        ("duck_body", [-1.5, 6, -13], [3, 2, 4], YELLOW, 0),
        ("duck_tail", [-1, 7.5, -9.5], [2, 1, 1], LIGHT, 0),
        ("duck_head", [-1, 8, -14], [2, 2, 2], YELLOW, 0.15),
        ("duck_beak", [-0.5, 8.3, -15.2], [1, 1, 1], BEAK, -0.1),
    ]),
    "grip": GRIP,
    "magazine": ("gun", [0, 1, -4], None, [
        ("tub", [-2, -2, -6], [4, 3, 5], TILE, 0),
        ("tub_rim", [-2, 0.5, -6], [4, 1, 5], WHITE, 0.25),
    ]),
}

# An old monitor on a grip, its screen towards you: what flies out of the front is what it shows.
POPUP = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("case", [-3, 2, -9], [6, 5, 4], WHITE, 0),
        ("monitor", [-2, 3, -5.7], [4, 3, 1], SCREEN, 0.25),
        ("screen_left", [-3.5, 2.5, -8.5], [1, 4, 3], SCREEN, -0.1),
        ("screen", [2.5, 2.5, -8.5], [1, 4, 3], SCREEN, -0.1),
        ("lower", [-1, 1, -8], [2, 2, 10], DARK, 0),
        ("rail", [-1.5, 2.5, -13], [3, 3, 8], DARK, 0),
        ("slot_top", [-2.5, 5.2, -15], [5, 1, 10], WHITE, 0),
        ("slot_bottom", [-2.5, 1.8, -15], [5, 1, 10], WHITE, 0),
        ("slot_light", [-2, 3.5, -14], [4, 1, 9], TEAL, 0.05),
        ("cross_1", [1.8, 7, -7], [1, 1, 1], PINK, 0),
        ("dash", [0, 7, -7], [1, 1, 1], GREY, 0),
        ("antenna_l", [-2.5, 7, -8.5], [1, 4, 1], DARK, -0.3),
        ("antenna_r", [-1, 7, -8.5], [1, 3, 1], DARK, -0.3),
        ("foregrip", [-1, -1.5, -12], [2, 3, 2], DARK, 0),
    ]),
    "grip": GRIP,
    # A stack of windows waiting their turn.
    "magazine": ("gun", [0, 1, -4], [-6, 0, 0], [
        ("mag", [-1.5, -4, -5.5], [3, 5, 3], GREY, 0),
        ("page_1", [-1.5, 0, -5.8], [3, 1, 3], TEAL, 0.05),
        ("page_2", [-1.5, -2, -5.8], [3, 1, 3], TEAL, 0.05),
        ("mag_base", [-1.5, -5, -5.5], [3, 1, 3], DARK, 0.15),
    ]),
}

# A clean white pistol whose middle is missing. The muzzle hangs in the air where it should be.
LOST = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("slide_back", [-1.5, 3, -4], [3, 3, 6], WHITE, 0),
        ("frame", [-1, 2, -4], [2, 1, 6], DARK, 0),
        ("guard", [-0.5, -0.5, -4], [1, 1, 3], DARK, -0.1),
        ("guard_front", [-0.5, 0, -4], [1, 2, 1], DARK, -0.1),
        ("sight", [-0.5, 6, 0.5], [1, 1, 1], DARK, -0.15),
        ("edge_back", [-1.5, 3, -4.5], [3, 3, 1], TEAL, -0.25),
    ]),
    "front": ("gun", [0, 4.5, -9], None, [
        ("slide_front", [-1.5, 3, -12], [3, 3, 4], WHITE, 0),
        ("frame_front", [-1, 2, -11], [2, 1, 3], DARK, 0),
        ("edge_front", [-1.5, 3, -8.5], [3, 3, 1], TEAL, -0.25),
        ("bore", [-0.5, 4, -12.2], [1, 1, 1], TEAL, 0.1),
        ("sight_front", [-0.5, 6, -11.5], [1, 1, 1], TEAL, -0.2),
    ]),
    # Crumbs of what used to be between.
    "crumbs": ("gun", [0, 4.5, -6], None, [
        ("crumb_1", [-1.4, 4.6, -6.2], [1, 1, 1], WHITE, -0.15),
        ("crumb_2", [0.5, 3.2, -7], [1, 1, 1], TEAL, -0.25),
        ("crumb_3", [0.2, 5, -5.6], [1, 1, 1], WHITE, -0.3),
        ("crumb_4", [-0.8, 3, -5.8], [1, 1, 1], TEAL, -0.3),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [
        ("handle", [-1, -3.5, -0.5], [2, 6, 3], WHITE, 0),
        ("handle_side", [-1, -2.5, 0], [2, 4, 2], DARK, 0.08),
    ]),
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -4.5, -0.5], [2, 1, 3], DARK, 0.05), ("mag", [-0.5, -4, 0], [1, 5, 2], TEAL, -0.05)]),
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

GUNS = {
    "duck_launcher": (DUCK, sockets(3.5, -18.5, 7), animations(LEFT, lambda a: fire(a, 0.4, 9, 3, duck=SQUEEZE), 1.8, [0, -12, 3])),
    "popup_blocker": (POPUP, sockets(4, -15.5, 7), animations(LEFT, lambda a: fire(a, 0.2, 2, 1.2), 1.7, [0, -13, 4])),
    "not_found": (LOST, sockets(4.5, -12.5, 7), animations(AWAY, lambda a: fire(a, 0.5, 14, 1.5, front=SNAP), 1.5, [0, -12, 3], {"front": FLOAT, "crumbs": CRUMBS})),
}

if __name__ == "__main__":
    for gun in sys.argv[1:] or GUNS:
        save(gun, *GUNS[gun])
