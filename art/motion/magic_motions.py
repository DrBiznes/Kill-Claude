"""The three magic styles (docs/MAGIC.md §6), part of player_motions.py.

Named magic_<style>_<pose>[_<move>], by style and never by spell, so a new spell needs none of its own.
So far only the *_idle stances and magic_tome_hidden are played (combat/spell/client/style/MagicStyles).

  wand  8 ticks a flick, 14 for the big one. One hand.
  staff  12 a swing, 16 a finisher that strikes at 4, 40 a big one that strikes at 20. Both hands.
  tome   10 a gesture, 40 a big one that strikes at 20, 76 one held 60 ticks past its strike at 14. The off hand.
"""


def magic(blow, sway):
    out = {}

    # --- wand: quick flicks from one hand, alternating ----------------------------------------------
    out["magic_wand_idle"] = sway(40, right_arm=((-48, 6, 0), (3, 0, 0), 0), right_item=((28, 0, 0), (4, 0, 0), 0.25))
    out["magic_wand_basic_1"] = blow(4, 8,
        waist={0: (0, 14, 0), 1.6: (6, -14, 0), 4: (3, -8, 0)},
        right_arm={0: (-108, 42, 0), 1.6: (-88, -14, 0), 4: (-72, -8, 0)},
        right_item={0: (10, 0, 0), 1.6: (82, 0, 0), 4: (60, 0, 0)})
    out["magic_wand_basic_2"] = blow(4, 8,
        waist={0: (8, -12, 0), 1.6: (-4, 10, 0), 4: (0, 6, 0)},
        right_arm={0: (-42, -24, 0), 1.6: (-122, 14, 0), 4: (-100, 10, 0)},
        right_item={0: (85, 0, 0), 1.6: (20, 0, 0), 4: (40, 0, 0)})
    out["magic_wand_big"] = blow(9, 14,
        waist={0: (0, 0, 0), 2: (-12, 20, 0), 4: (16, -16, 0), 9: (12, -10, 0)},
        right_arm={0: (-90, 0, 0), 2: (-178, 14, 10), 4: (-82, -6, 0), 9: (-82, -6, 0)},
        left_arm={0: (0, 0, -10), 2: (-35, 0, -35), 4: (28, 0, -45), 9: (20, 0, -35)},
        right_item={0: (40, 0, 0), 2: (0, 0, 0), 4: (78, 0, 0), 9: (72, 0, 0)})

    # --- staff: both hands on it --------------------------------------------------------------------
    # At rest it stands across the body: the right hand low by the hip, the left one higher up the shaft.
    out["magic_staff_idle"] = sway(48,
        waist=((3, 12, 0), (1.5, 0, 0), 0),
        right_arm=((-34, -16, 0), (2, 0, 0), 0),
        left_arm=((-62, 48, 0), (2, 0, 0), 0),
        right_item=((8, 0, 0), (2, 0, 0), 0.25))
    out["magic_staff_basic_1"] = blow(6, 12,
        waist={0: (0, 38, 3), 2.4: (14, -34, -3), 6: (10, -28, -2)},
        right_arm={0: (-112, 36, 14), 2.4: (-62, -30, 0), 6: (-52, -36, 0)},
        left_arm={0: (-104, 62, 0), 2.4: (-66, 14, 0), 6: (-56, 6, 0)},
        right_item={0: (22, 0, 0), 2.4: (72, 0, 0), 6: (78, 0, 0)},
        right_leg={0: (0, 0, 0), 2.4: (-14, 0, 3)},
        left_leg={0: (0, 0, 0), 2.4: (12, 0, -3)})
    out["magic_staff_basic_2"] = blow(6, 12,
        waist={0: (10, -36, -3), 2.4: (-2, 34, 3), 6: (0, 28, 2)},
        right_arm={0: (-56, -34, 0), 2.4: (-106, 34, 10), 6: (-112, 38, 12)},
        left_arm={0: (-60, 8, 0), 2.4: (-98, 62, 0), 6: (-104, 66, 0)},
        right_item={0: (78, 0, 0), 2.4: (36, 0, 0), 6: (28, 0, 0)},
        right_leg={0: (0, 0, 0), 2.4: (12, 0, 3)},
        left_leg={0: (0, 0, 0), 2.4: (-14, 0, -3)})
    # Held and gathering (up to 600 ticks, drawn by 20): turned side on, the head of the staff aimed, the hands drawn apart.
    out["magic_staff_charge"] = blow(620, 626,
        body_at={0: (0, 0, 0), 20: (0, -1.5, 0)},
        waist={0: (0, 10, 0), 20: (4, 52, 0)},
        right_arm={0: (-70, 0, 0), 20: (-92, -34, 0)},
        left_arm={0: (-70, 30, 0), 20: (-96, 62, 0)},
        right_leg={0: (0, 0, 0), 20: (18, 0, 4)},
        left_leg={0: (0, 0, 0), 20: (-22, 0, -4)},
        right_item={0: (40, 0, 0), 20: (84, 0, 0)})
    out["magic_staff_release"] = blow(6, 12,
        waist={0: (4, 52, 0), 1.6: (14, -20, 0), 6: (8, -12, 0)},
        right_arm={0: (-92, -34, 0), 1.6: (-58, -48, 0), 6: (-48, -44, 0)},
        left_arm={0: (-96, 62, 0), 1.6: (-94, 24, 0), 6: (-88, 24, 0)},
        right_leg={0: (18, 0, 4), 1.6: (-12, 0, 4)},
        left_leg={0: (-22, 0, -4), 1.6: (14, 0, -4)},
        right_item={0: (84, 0, 0), 1.6: (66, 0, 0)})
    out.update(_staff_strikes(blow, "finisher", up=2, strike=4, hold=9, end=16, big=False))
    out.update(_staff_strikes(blow, "big", up=7, strike=20, hold=30, end=40, big=True))

    # --- tome: the book floats, the off hand directs it ----------------------------------------------
    out["magic_tome_idle"] = sway(56,
        left_arm=((-34, -20, -8), (4, 2, 0), 0),
        right_arm=((-8, 0, 6), (2, 0, 1), 0.25))
    # The book is not held: it floats beside them (combat/spell/client/style/TomeBook), so what is in the hand is not drawn.
    # On its own, over whatever the arms do. Only the right hand's: a wool stays in the left.
    out["magic_tome_hidden"] = {"loop": True, "animation_length": 1, "bones": {"right_item": {"scale": [0, 0, 0]}}}
    out["magic_tome_basic_1"] = blow(5, 10,
        waist={0: (0, -12, 0), 2: (5, 16, 0), 5: (3, 10, 0)},
        left_arm={0: (-74, 46, 0), 2: (-98, -26, 0), 5: (-90, -20, 0)},
        right_arm={0: (-10, 0, 8), 2: (-18, 0, 18)})
    out["magic_tome_basic_2"] = blow(5, 10,
        waist={0: (8, 8, 0), 2: (-8, -6, 0), 5: (-4, -4, 0)},
        left_arm={0: (-38, -30, 0), 2: (-136, 6, 0), 5: (-124, 4, 0)},
        right_arm={0: (-10, 0, 8), 2: (-16, 0, 16)})
    out["magic_tome_channel"] = sway(10,
        waist=((5, 16, 0), (1, 1, 0), 0),
        left_arm=((-94, 8, 0), (3, 3, 0), 0.25),
        right_arm=((-20, 0, 22), (2, 0, 1), 0))
    out["magic_tome_big"] = blow(30, 40,
        body_at={0: (0, 0, 0), 7: (0, 1, 0), 17: (0, 2, 0), 20: (0, -1.5, 0)},
        waist={0: (0, 0, 0), 7: (-10, -8, 0), 17: (-16, -10, 0), 20: (18, 12, 0), 30: (12, 8, 0)},
        left_arm={0: (-40, -20, 0), 7: (-164, -24, 0), 17: (-184, -16, 0), 20: (-86, 6, 0), 30: (-86, 6, 0)},
        right_arm={0: (-10, 0, 8), 7: (-60, 0, 55), 17: (-72, 0, 66), 20: (10, 0, 36), 30: (6, 0, 28)},
        right_leg={0: (0, 0, 0), 20: (-20, 0, 4)},
        left_leg={0: (0, 0, 0), 20: (18, 0, -4)})
    # For a great spell the caster keeps up: raised, then pointing at it for as long as it lasts.
    out["magic_tome_sustain"] = blow(70, 76,
        waist={0: (0, 0, 0), 5: (-10, -8, 0), 11: (-14, -10, 0), 14: (10, 18, 0), 70: (10, 18, 0)},
        left_arm={0: (-40, -20, 0), 5: (-160, -24, 0), 11: (-182, -16, 0), 14: (-92, 6, 0), 70: (-92, 6, 0)},
        right_arm={0: (-10, 0, 8), 5: (-56, 0, 55), 11: (-68, 0, 64), 14: (-22, 0, 40), 70: (-22, 0, 40)},
        right_leg={0: (0, 0, 0), 14: (-18, 0, 4)},
        left_leg={0: (0, 0, 0), 14: (16, 0, -4)})
    return out


def _staff_strikes(blow, kind, up, strike, hold, end, big):
    """Five ways a staff comes down, each as a finisher (quick) and as a big spell (a wind-up that is held, then the strike)."""
    wait = strike - 3 if big else up  # the last moment before it goes
    k = 1.12 if big else 1.0

    def keys(first, raised, struck, after=None):
        out = {0: first, up: raised}
        if big:
            out[wait] = tuple(v * k if i == 0 else v for i, v in enumerate(raised))
        out[strike] = struck
        out[hold] = after or struck
        return out

    def legs(forward=-30, back=26):
        return dict(right_leg={0: (0, 0, 0), strike: (forward, 0, 4)}, left_leg={0: (0, 0, 0), strike: (back, 0, -4)})

    moves = {}
    moves["slam"] = dict(
        body_at={0: (0, 0, 0), up: (0, 0.8, 0), strike: (0, -2.8, 0), hold: (0, -2.6, 0)},
        waist=keys((-4, 8, 0), (-19, 6, 0), (30, -4, 0)),
        right_arm=keys((-120, 0, -6), (-182, 0, -10), (-54, -6, -4)),
        left_arm=keys((-120, 30, 0), (-178, 8, 16), (-56, 26, 8)),
        right_item=keys((30, 0, 0), (6, 0, 0), (84, 0, 0)), **legs())
    moves["sweep"] = dict(
        waist=keys((4, 30, 0), (0, 62, 8), (16, -62, -8), (14, -68, -8)),
        right_arm=keys((-90, 30, 0), (-106, 58, 16), (-72, -46, -6), (-68, -52, -6)),
        left_arm=keys((-86, 50, 0), (-96, 78, 0), (-70, 2, 0), (-66, -4, 0)),
        right_item=keys((55, 0, 0), (50, 0, 0), (82, 0, 0)), **legs(-22, 18))
    spin_end = strike + (8 if big else 5)
    moves["spin"] = dict(
        body={0: (0, 0, 0), up: (0, 48, 0), wait: (0, 62, 0), spin_end: (0, -360, 0), spin_end + 0.01: (0, 0, 0)},
        body_at={0: (0, 0, 0), wait: (0, -1.8, 0), spin_end: (0, 0, 0)},
        waist={0: (4, 10, 0), up: (10, 32, 0), spin_end: (12, -24, 0)},
        right_arm={0: (-70, 20, 0), up: (-92, 56, 0), spin_end: (-84, -14, 0)},
        left_arm={0: (-70, 40, 0), up: (-84, 72, 0), spin_end: (-78, 22, 0)},
        right_item={0: (55, 0, 0), up: (84, 0, 0)},
        right_leg={0: (0, 0, 0), up: (0, 0, 12), spin_end: (0, 0, 5)},
        left_leg={0: (0, 0, 0), up: (0, 0, -12), spin_end: (0, 0, -5)})
    # From low by the ground, up through them.
    moves["lift"] = dict(
        body_at={0: (0, 0, 0), up: (0, -3, 0), wait: (0, -3.4, 0), strike: (0, 1.4, 0), hold: (0, 1, 0)},
        waist=keys((10, 10, 0), (27, 30, 0), (-18, -12, 0)),
        right_arm=keys((-60, 0, 0), (-18, -6, 6), (-172, 0, -8)),
        left_arm=keys((-60, 30, 0), (-32, 34, 0), (-164, 2, 14)),
        right_item=keys((50, 0, 0), (76, 0, 0), (16, 0, 0)),
        right_leg={0: (0, 0, 0), up: (-26, 0, 6), strike: (6, 0, 3)},
        left_leg={0: (0, 0, 0), up: (24, 0, -6), strike: (-6, 0, -3)})
    # Drawn back to the hip, and driven at them with the whole body behind it.
    moves["thrust"] = dict(
        body_at={0: (0, 0, 0), strike: (0, -2, 0)},
        waist=keys((0, 26, 0), (-9, 52, 0), (26, -24, 0)),
        right_arm=keys((-60, -6, 0), (-30, -22, 0), (-100, 24, 0)),
        left_arm=keys((-76, 34, 0), (-78, 20, 0), (-86, 44, 0)),
        right_item=keys((66, 0, 0), (82, 0, 0), (86, 0, 0)), **legs(-36, 32))
    return {f"magic_staff_{kind}_{name}": blow(end - 8 if big else hold, end, **bones) for name, bones in moves.items()}
