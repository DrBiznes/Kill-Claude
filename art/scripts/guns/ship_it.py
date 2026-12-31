"""Writes Ship It (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/ship_it.py   (needs Pillow)
"""
from gun_kit import BOX, DARK, GREY, GRIP, HUM, L, LEFT, RED, TAPE, TEAL, WHITE, animations, disc, drawn, fire, keys, save, sockets

# A launch tube out of the post room: white, with a cardboard sleeve, tape round it and a label. The nose of the next release looks out in front.
SHIP = {
    "gun": ("root", [0, 0, 1.5], None, [
        *disc("tube", 5, 3, -18, 21, drawn(WHITE, L, up=("." * 6,) * 2 + ("GGGGGG",) + ("." * 6,) * 15 + ("GGGGGG",) + ("." * 6,) * 2)),
        # The sleeve: a label with what is inside and which way is up, a stamp that says how fast, tape over the top and round both ends.
        *disc("sleeve", 5, 3, -13, 11, drawn(BOX, L, east=("ttxxxxxxxtt", "ttWWWWWxxtt", "ttWkkkWxRtt", "ttWWWWWxRtt", "ttWkWkWxxtt", "ttxxxxxxxtt"),
                                             west=("ttxxxxxxxtt", "ttxkxxxkxtt", "ttkkkxkkktt", "ttxkxxxkxtt", "ttxkxxxkxtt", "ttxxxxxxxtt"),
                                             up=("tttttt",) * 2 + ("xxttxx",) * 7 + ("tttttt",) * 2, down=("tttttt",) * 2 + ("xxxxxx",) * 7 + ("tttttt",) * 2), 0.3),
        *disc("mouth", 5, 4, -20, 2, TEAL, -0.15),
        *disc("mouth_band", 5, 4, -18, 1, DARK, -0.05),
        # The back opens out, and it is hot in there.
        *disc("back", 5, 4, 2, 2, DARK, -0.1),
        ("vent", [-2, 3, 3.4], [4, 4, 1], TEAL, -0.3),
        # A frame to look through, with a dot of light in it.
        ("sight_post", [-0.5, 8, -8], [1, 2, 1], DARK, -0.1),
        ("sight_low", [-1.5, 9.6, -8.5], [3, 1, 1], DARK, -0.2), ("sight_high", [-1.5, 11.4, -8.5], [3, 1, 1], DARK, -0.2),
        ("sight_left", [-1.7, 9.8, -8.5], [1, 3, 1], DARK, -0.22), ("sight_right", [0.7, 9.8, -8.5], [1, 3, 1], DARK, -0.22),
        ("sight_front", [-0.5, 7.8, -17], [1, 2, 1], TEAL, -0.25),
        # The tag on its string, as on anything that leaves the post room.
        ("tag_string", [2.2, 1.6, -6], [1, 2, 1], TAPE, -0.38),
        ("tag", [2.2, -0.6, -7], [1, 3, 2], drawn(TAPE, L, east=("R.", "..", "kk"), west=(".R", "..", "kk")), -0.3),
        ("pad", [-1.5, 1.2, -1], [3, 1, 4], DARK, 0),
        ("foregrip", [-1, -1, -13], [2, 3, 2], DARK, 0),
        ("foregrip_cap", [-1, -1.6, -13], [2, 1, 2], BOX, 0.1),
        ("grip_bridge", [-1, 1, -3.4], [2, 1, 3], GREY, -0.05),
    ]),
    "grip": GRIP,
    # The rocket itself. It is what one puts in, from the front: a white release with a red band, four fins and a nose of light.
    "magazine": ("gun", [0, 5, -18], None, [
        ("rocket", [-1.5, 3.5, -21], [3, 3, 6], WHITE, 0),
        ("rocket_band", [-1.5, 3.5, -22], [3, 3, 1], RED, 0.1),
        ("fin_up", [-0.5, 6.4, -21.5], [1, 1, 2], RED, -0.1), ("fin_down", [-0.5, 2.6, -21.5], [1, 1, 2], RED, -0.1),
        ("fin_left", [-2.5, 4.5, -21.5], [1, 1, 2], RED, -0.1), ("fin_right", [1.5, 4.5, -21.5], [1, 1, 2], RED, -0.1),
        ("nose", [-1, 4, -24], [2, 2, 2], TEAL, 0),
        ("nose_tip", [-0.5, 4.5, -25], [1, 1, 1], TEAL, 0.05),
    ]),
}

# The rocket is gone the moment one fires, and the next slides up.
LAUNCH = {"position": keys({0: [0, 0, 0], 0.04: [0, 0, -40], 0.3: [0, 0, 14], 0.7: [0, 0, 0]}), "scale": keys({0: [1, 1, 1], 0.05: [0, 0, 0], 0.3: [1, 1, 1]})}

if __name__ == "__main__":
    save("ship_it", SHIP, sockets(5, -20.5, 12), animations(LEFT, lambda a: fire(a, 0.7, 16, 5, magazine=LAUNCH), 2.5, [0, 0, -14], living={"gun": HUM}))
