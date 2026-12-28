"""Writes the Token Stream's model, animations and texture (placeholder art until it is redone in Blockbench).

Run from the repo root: python3 art/scripts/token_stream.py   (needs Pillow)
"""
from gun_kit import DARK, GREY, LEFT, RIGHT, SCREEN, TEAL, WHITE, keys, save, static

# bone: (parent, pivot, rotation, [(name, origin, size, colour, inflate)]). TEAL and SCREEN parts also glow.
BONES = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1.5, 2, -8], [3, 3, 11], WHITE, 0),
        ("top_cover", [-1, 5, -8], [2, 1, 10], GREY, 0),
        ("lower", [-1, 1, -8], [2, 1, 9], DARK, 0),
        ("rail", [-0.5, 6, -7], [1, 1, 7], DARK, -0.1),
        ("rear_sight_l", [-1, 6, 0], [1, 1, 1], DARK, -0.15),
        ("rear_sight_r", [0, 6, 0], [1, 1, 1], DARK, -0.15),
        # The shroud is an open cage with the glowing barrel inside it.
        ("barrel", [-0.5, 3, -17], [1, 1, 9], TEAL, 0.05),
        ("shroud_top", [-1, 4.5, -15], [2, 1, 7], WHITE, 0),
        ("shroud_bottom", [-1, 1.5, -15], [2, 1, 7], DARK, 0),
        ("ring_1", [-1.5, 2, -10], [3, 3, 1], DARK, 0.05),
        ("ring_2", [-1.5, 2, -13], [3, 3, 1], DARK, 0.05),
        ("ring_3", [-1.5, 2, -16], [3, 3, 1], GREY, 0.05),
        ("brake", [-1, 2.5, -18], [2, 2, 1], DARK, 0.1),
        ("front_sight", [-0.5, 5.5, -15], [1, 1, 1], TEAL, -0.2),
        ("foregrip", [-1, -1, -13], [2, 3, 2], DARK, -0.05),
        ("stock_top", [-0.5, 4, 3], [1, 1, 6], GREY, 0),
        ("stock_bottom", [-0.5, 2, 3], [1, 1, 6], DARK, 0),
        ("butt", [-1, 1, 9], [2, 5, 1], DARK, 0.05),
        ("screen", [1, 3, -6], [1, 2, 6], SCREEN, -0.05),
        ("screen_left", [-2, 3, -6], [1, 2, 6], SCREEN, -0.05),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)]),
    # A clear magazine: tokens stacked in a cage.
    "magazine": ("gun", [0, 2, -6], [-8, 0, 0], [
        ("mag_back", [-1, -5, -4], [2, 7, 1], GREY, 0),
        ("mag_front", [-1, -5, -7], [2, 7, 1], GREY, 0),
        ("mag_base", [-1, -6, -7], [2, 1, 4], DARK, 0.1),
        ("token_1", [-1, 0, -6], [2, 1, 2], TEAL, -0.05),
        ("token_2", [-1, -1.5, -6], [2, 1, 2], TEAL, -0.05),
        ("token_3", [-1, -3, -6], [2, 1, 2], TEAL, -0.05),
        ("token_4", [-1, -4.5, -6], [2, 1, 2], TEAL, -0.05),
    ]),
}
SOCKETS = {
    "attachment_optic": ("gun", [0, 7, -4]),
    "attachment_muzzle": ("gun", [0, 3.5, -18.5]),
    "attachment_bayonet": ("gun", [0, 3, -15]),
}


def animations():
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


if __name__ == "__main__":
    save("token_stream", BONES, SOCKETS, animations())
