#!/usr/bin/env python3
"""The player's animations (docs/MOTION.md) -> src/main/resources/assets/killclaude/player_animations/motions.json

The format is Blockbench's own for GeckoLib, so a move can as well be drawn there and saved beside this file's output.

Degrees, from the player's own point of view:
  arms   x: -90 straight ahead, -180 straight up, + behind.  y: + to their right.  z: + swings the hand to their right
  waist  x: + leans ahead.  y: + turns the chest right.  z: + leans to their left. Carries chest and arms, not head and legs
  body   the same, for all of them: x 90 lies flat, face down
  item   x: + tips the weapon ahead; 65 makes it go on where the arm points
A bone that isn't named keeps doing what Minecraft has it do: legs go on walking under a blow.
"""
import json
import math
from pathlib import Path

from magic_motions import magic

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude/player_animations/motions.json"
WAIST = {"model": {"waist": {"pivot": [0, 12, 0]}}, "parents": {"torso": "waist", "right_arm": "waist", "left_arm": "waist"}}
STRIKE, SOFT = "easeOutCubic", "easeInOutSine"


def frames(keys):
    return {f"{tick / 20:.4f}": {"vector": list(v), "easing": ease} for tick, v, ease in keys}


def blow(hold, end, ease=STRIKE, **bones):
    """Keys are ticks. From `hold` on, the body goes back into whatever it does otherwise. A full turn ends with a jump from
    -360 to 0, or the body would unwind there."""
    out = {}
    for name, keys in bones.items():
        kind = "position" if name.endswith("_at") else "rotation"
        out.setdefault(name.removesuffix("_at"), {})[kind] = frames([(t, v, SOFT if i == 0 else ease) for i, (t, v) in enumerate(keys.items())])
    return {"loop": False, "animation_length": end / 20, "player_animation_library": {"endTick": hold}, "bones": out, **WAIST}


# Where the library turns a held item is the very end of the arm; the grip is a little way from there (pixels, in the item's own
# frame: its up and its depth). Turned about the wrong point the weapon comes out of the hand, so it is moved back by as much.
GRIP = (-2.4, 2.8)


def held(**bones):
    for name in ("right_item", "left_item"):
        if name in bones:
            up, deep = GRIP
            at = {}
            for tick, (x, _, _) in bones[name].items():
                a = math.radians(-x)
                dy = up - (up * math.cos(a) - deep * math.sin(a))
                dz = deep - (up * math.sin(a) + deep * math.cos(a))
                at[tick] = (0, round(dz, 2), round(-dy, 2))
            bones[name + "_at"] = at
    return bones


def swing(hold, end, **bones):
    """A blow of a weapon: eased at both ends, so that nothing snaps across, and the item stays in the hand."""
    return blow(hold, end, ease=SOFT, **held(**bones))


def sway(ticks, hide_item=False, **bones):
    """A loop. Each bone is (middle, how far to each side, where in the beat it begins: 0 to 1)."""
    out = {}
    for name, (middle, far, begin) in bones.items():
        kind = "position" if name.endswith("_at") else "rotation"
        keys = []
        for quarter in range(5):
            # Quarter waves with the ease of a sine: out, back, over, back.
            beat = (quarter / 4 + begin) % 1
            side = {0: 0, 0.25: 1, 0.5: 0, 0.75: -1}[beat]
            keys.append((ticks * quarter / 4, [m + side * f for m, f in zip(middle, far)], "easeOutSine" if side else "easeInSine"))
        out.setdefault(name.removesuffix("_at"), {})[kind] = frames(keys)
    if hide_item:
        out["right_item"] = out["left_item"] = {"scale": [0, 0, 0]}
    return {"loop": True, "animation_length": ticks / 20, "bones": out, **WAIST}


MOTIONS = {
    # Nothing moves. What played before fades into it (MotionClient.rest).
    "rest": {"loop": False, "animation_length": 0.3, "bones": {}},
    # Every blow of a weapon: a wind-up, the strike, which is through at the same moment as the first-person swing's
    # (MeleeHandClient), a follow-through past it, and rest. Eased at both ends, and no limb goes from one far side to the other:
    # what reads is the wind-up and the weight behind it, not how far an arm flies in one tick.
    # The Blade, a sword: from the shoulder, with the back foot in it.
    "blade_1": swing(5.5, 11,
        waist={0: (0, 5, 0), 1: (-5, 28, 3), 3.4: (10, -20, -3), 4.6: (12, -27, -3)},
        right_arm={0: (-60, 10, 10), 1: (-125, 28, 18), 2.2: (-95, 6, 4), 3.4: (-58, -28, 0), 4.6: (-45, -34, 0)},
        left_arm={0: (-10, 0, -10), 1: (-42, 8, -12), 3.4: (14, 0, -28), 4.6: (20, 0, -30)},
        right_leg={0: (0, 0, 0), 3.4: (-14, 0, 3)},
        left_leg={0: (0, 0, 0), 3.4: (14, 0, -3)},
        right_item={0: (35, 0, 0), 1: (30, 0, 0), 3.4: (65, 0, 0), 4.6: (70, 0, 0)}),
    "blade_2": swing(5.5, 11,
        waist={0: (8, -20, 0), 1: (9, -30, -3), 3.4: (-3, 22, 4), 4.6: (-5, 28, 4)},
        right_arm={0: (-52, -32, 0), 1: (-50, -40, 0), 2.2: (-80, -6, 0), 3.4: (-105, 28, 0), 4.6: (-114, 36, 0)},
        left_arm={0: (10, 0, -22), 1: (-20, 0, -8), 3.4: (14, 0, -32), 4.6: (18, 0, -34)},
        right_item={0: (65, 0, 0), 1: (68, 0, 0), 3.4: (52, 0, 0)}),
    "blade_3": swing(6.5, 12,
        body={0: (0, 0, 0), 1: (0, 25, 0), 5.4: (0, -360, 0), 5.41: (0, 0, 0)},
        body_at={0: (0, 0, 0), 1: (0, -1.5, 0), 3: (0, 0.5, 0), 5.4: (0, -1, 0)},
        waist={0: (4, 8, 0), 1: (8, 20, 0), 5.4: (10, -18, 0)},
        right_arm={0: (-70, 30, 0), 1: (-82, 55, 0), 3: (-85, 45, 0), 5.4: (-75, -12, 0)},
        left_arm={0: (-10, 0, -20), 3: (-10, 0, -60), 5.4: (15, 0, -35)},
        right_item={0: (52, 0, 0), 1: (62, 0, 0), 5.4: (65, 0, 0)}),
    "blade_rise": swing(8, 14,
        body_at={0: (0, 0, 0), 1.2: (0, -3, 0), 3.4: (0, 0, 0), 5: (0, 0.5, 0)},
        waist={0: (8, 0, 0), 1.2: (22, 20, 0), 3.4: (-10, -10, 0), 5: (-14, -12, 0)},
        right_arm={0: (-30, 0, 10), 1.2: (10, 8, 10), 2.3: (-75, 0, 4), 3.4: (-140, 0, 6), 5: (-162, 0, 8)},
        left_arm={0: (0, 0, -10), 1.2: (-30, 0, -8), 3.4: (25, 0, -22), 5: (30, 0, -24)},
        right_leg={0: (0, 0, 0), 3.4: (20, 0, 3)},
        left_leg={0: (0, 0, 0), 3.4: (-28, 0, -3)},
        right_item={0: (62, 0, 0), 3.4: (55, 0, 0)}),
    # Reply All is a long pole: both hands, slower.
    "reply_sweep": swing(8, 14,
        waist={0: (2, 6, 0), 1.8: (-2, 34, 3), 4.8: (10, -28, -3), 6.4: (11, -36, -3)},
        right_arm={0: (-58, 10, 0), 1.8: (-78, 25, 0), 4.8: (-62, -18, 0), 6.4: (-58, -24, 0)},
        left_arm={0: (-58, 22, 0), 1.8: (-74, 42, 0), 4.8: (-60, -6, 0), 6.4: (-56, -12, 0)},
        right_item={0: (55, 0, 0), 1.8: (60, 0, 0), 4.8: (66, 0, 0)}),
    "reply_round": swing(10, 17,
        body={0: (0, 0, 0), 1.8: (0, 30, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        waist={0: (4, 8, 0), 1.8: (8, 24, 0), 8: (10, -16, 0)},
        right_arm={0: (-68, 20, 0), 1.8: (-82, 35, 0), 8: (-72, -10, 0)},
        left_arm={0: (-60, 20, 0), 1.8: (-74, 40, 0), 8: (-58, 8, 0)},
        right_leg={0: (0, 0, 0), 1.8: (0, 0, 9), 8: (0, 0, 5)},
        left_leg={0: (0, 0, 0), 1.8: (0, 0, -9), 8: (0, 0, -5)},
        right_item={0: (56, 0, 0), 1.8: (63, 0, 0)}),
    # The weapons with a chain (combat/melee): chain_<Move>. How long each lasts stands in Move as well.

    # SWORDS: as the Blade, off the shoulder with a step, and over sooner.
    "chain_sword_right": swing(5, 10,
        waist={0: (3, 6, 0), 0.9: (-5, 28, 3), 3: (10, -20, -3), 4: (11, -26, -3)},
        right_arm={0: (-60, 10, 10), 0.9: (-122, 28, 18), 2: (-95, 6, 4), 3: (-60, -26, 0), 4: (-48, -34, 0)},
        left_arm={0: (-10, 0, -10), 0.9: (-40, 8, -12), 3: (16, 0, -28)},
        right_leg={0: (0, 0, 0), 3: (-16, 0, 3)},
        left_leg={0: (0, 0, 0), 3: (14, 0, -3)},
        right_item={0: (35, 0, 0), 0.9: (30, 0, 0), 3: (65, 0, 0), 4: (70, 0, 0)}),
    "chain_sword_left": swing(5, 10,
        waist={0: (8, -20, 0), 0.9: (9, -30, -3), 3: (-2, 22, 3), 4: (-4, 27, 3)},
        right_arm={0: (-52, -32, 0), 0.9: (-50, -42, 0), 2: (-80, -8, 0), 3: (-102, 26, 0), 4: (-112, 36, 0)},
        left_arm={0: (10, 0, -20), 0.9: (-18, 0, -8), 3: (14, 0, -32)},
        right_leg={0: (0, 0, 0), 3: (12, 0, 3)},
        left_leg={0: (0, 0, 0), 3: (-14, 0, -3)},
        right_item={0: (65, 0, 0), 0.9: (68, 0, 0), 3: (52, 0, 0)}),
    "chain_sword_down": swing(6.5, 13,
        body_at={0: (0, 0, 0), 1.6: (0, 0.8, 0), 3.8: (0, -2, 0)},
        waist={0: (0, 6, 0), 1.6: (-12, 16, 0), 3.8: (22, -8, 0), 5: (26, -10, 0)},
        right_arm={0: (-70, 5, 0), 1.6: (-155, 10, 4), 2.7: (-110, 2, 0), 3.8: (-62, -8, 0), 5: (-42, -10, 0)},
        left_arm={0: (-20, 0, -8), 1.6: (-50, 0, -25), 3.8: (20, 0, -30)},
        right_leg={0: (0, 0, 0), 3.8: (-28, 0, 3)},
        left_leg={0: (0, 0, 0), 3.8: (24, 0, -3)},
        right_item={0: (35, 0, 0), 1.6: (32, 0, 0), 3.8: (66, 0, 0), 5: (70, 0, 0)}),

    # KATANA: from the hip, the other hand at the sheath. The chest turns it, the arm stays low and level, and it ends still.
    "chain_draw_right": swing(5, 10,
        body_at={0: (0, -1, 0), 3: (0, -1.8, 0)},
        waist={0: (7, 12, 0), 1: (8, 26, 0), 3: (10, -18, 0), 4: (10, -22, 0)},
        right_arm={0: (-55, 5, 0), 1: (-78, 24, 8), 2: (-82, 6, 0), 3: (-76, -24, 0), 4: (-74, -30, 0)},
        left_arm={0: (-20, 22, -4), 1: (-28, 30, -4), 3: (10, 8, -12)},
        right_leg={0: (-8, 0, 4), 3: (-20, 0, 4)},
        left_leg={0: (8, 0, -4), 3: (18, 0, -4)},
        right_item={0: (55, 0, 0), 1: (58, 0, 0), 3: (66, 0, 0)}),
    "chain_draw_left": swing(5, 10,
        body_at={0: (0, -1, 0), 3: (0, -1.8, 0)},
        waist={0: (8, -16, 0), 1: (9, -28, 0), 3: (6, 16, 0), 4: (6, 20, 0)},
        right_arm={0: (-66, -30, 0), 1: (-68, -44, 0), 2: (-82, -10, 0), 3: (-84, 24, 0), 4: (-84, 32, 0)},
        left_arm={0: (10, 10, -10), 1: (-16, 24, -6), 3: (18, 0, -22)},
        right_leg={0: (-14, 0, 4), 3: (-10, 0, 4)},
        left_leg={0: (14, 0, -4), 3: (10, 0, -4)},
        right_item={0: (64, 0, 0), 3: (66, 0, 0)}),
    # Both hands, straight up over the head and straight down.
    "chain_draw_down": swing(6.5, 13,
        body_at={0: (0, 0, 0), 1.7: (0, 0.5, 0), 3.8: (0, -2.2, 0)},
        waist={0: (0, 0, 0), 1.7: (-12, 0, 0), 3.8: (22, 0, 0), 5: (24, 0, 0)},
        right_arm={0: (-70, 0, 0), 1.7: (-158, 0, -6), 2.8: (-112, 0, -6), 3.8: (-66, 0, -6), 5: (-52, 0, -6)},
        left_arm={0: (-70, 16, 0), 1.7: (-154, 0, 12), 2.8: (-110, 0, 12), 3.8: (-64, 0, 14), 5: (-50, 0, 14)},
        right_leg={0: (0, 0, 0), 3.8: (-28, 0, 3)},
        left_leg={0: (0, 0, 0), 3.8: (24, 0, -3)},
        right_item={0: (45, 0, 0), 1.7: (38, 0, 0), 3.8: (66, 0, 0)}),
    # Low, one hand on the sheath, for as long as it takes; and out.
    "chain_sheathe": swing(90, 96,
        body_at={0: (0, 0, 0), 5: (0, -3, 0)},
        waist={0: (6, 0, 0), 5: (20, -36, 0)},
        right_arm={0: (-50, -20, 0), 5: (-42, -44, 0)},
        left_arm={0: (-10, 0, 0), 5: (4, 20, -6)},
        right_leg={0: (0, 0, 0), 5: (-34, 0, 5)},
        left_leg={0: (0, 0, 0), 5: (28, 0, -5)},
        right_item={0: (60, 0, 0), 5: (105, 0, 0)}),
    "chain_quickdraw": swing(9, 16,
        body_at={0: (0, -3, 0), 2.8: (0, -2.2, 0)},
        waist={0: (20, -36, 0), 2.8: (12, 30, 0), 5: (10, 36, 0)},
        right_arm={0: (-42, -44, 0), 1.5: (-80, -8, 0), 2.8: (-90, 36, 0), 5: (-92, 46, 0)},
        left_arm={0: (4, 20, -6), 2.8: (22, 0, -34)},
        right_leg={0: (-34, 0, 5), 2.8: (-38, 0, 6)},
        left_leg={0: (28, 0, -5), 2.8: (30, 0, -6)},
        right_item={0: (95, 0, 0), 1.5: (68, 0, 0), 2.8: (65, 0, 0)}),

    # DUAL SWORDS, Tab in the right hand and Shift in the left: one cuts as the other comes up for its turn.
    "chain_cut_right": swing(4, 8,
        waist={0: (4, 6, 0), 0.8: (0, 24, 3), 2.8: (10, -22, -3), 3.6: (10, -26, -3)},
        right_arm={0: (-65, 20, 10), 0.8: (-115, 34, 18), 1.8: (-92, 8, 4), 2.8: (-55, -30, 0), 3.6: (-46, -34, 0)},
        left_arm={0: (-45, -18, -14), 0.8: (-40, -10, -18), 2.8: (-88, -34, -18)},
        right_item={0: (45, 0, 0), 2.8: (68, 0, 0)},
        left_item={0: (48, 0, 0), 2.8: (40, 0, 0)}),
    "chain_cut_left": swing(4, 8,
        waist={0: (4, -6, 0), 0.8: (0, -24, -3), 2.8: (10, 22, 3), 3.6: (10, 26, 3)},
        left_arm={0: (-65, -20, -10), 0.8: (-115, -34, -18), 1.8: (-92, -8, -4), 2.8: (-55, 30, 0), 3.6: (-46, 34, 0)},
        right_arm={0: (-45, 18, 14), 0.8: (-40, 10, 18), 2.8: (-88, 34, 18)},
        left_item={0: (45, 0, 0), 2.8: (68, 0, 0)},
        right_item={0: (48, 0, 0), 2.8: (40, 0, 0)}),
    "chain_cut_both": swing(5.5, 11,
        body_at={0: (0, 0, 0), 1.4: (0, 0.8, 0), 3.4: (0, -1.5, 0)},
        waist={0: (0, 0, 0), 1.4: (-10, 0, 0), 3.4: (18, 0, 0), 4.6: (20, 0, 0)},
        right_arm={0: (-70, 25, 8), 1.4: (-135, 34, 22), 2.4: (-105, 8, 6), 3.4: (-70, -26, 0), 4.6: (-52, -32, 0)},
        left_arm={0: (-70, -25, -8), 1.4: (-135, -34, -22), 2.4: (-105, -8, -6), 3.4: (-66, 26, 0), 4.6: (-48, 32, 0)},
        right_leg={0: (0, 0, 0), 3.4: (-22, 0, 4)},
        left_leg={0: (0, 0, 0), 3.4: (20, 0, -4)},
        right_item={0: (45, 0, 0), 3.4: (66, 0, 0)},
        left_item={0: (45, 0, 0), 3.4: (66, 0, 0)}),
    # Round and round, longer than anybody may dance. The server stops it.
    "chain_dance": blow(60, 64, ease="linear",
        body={t: v for i in range(15) for t, v in ((4 * i + 0.01 if i else 0, (0, 0, 0)), (4 * i + 4, (0, -360, 0)))},
        waist={0: (8, 0, 0), 1: (8, 0, 0)},
        right_arm={0: (-85, 80, 0), 1: (-85, 80, 0)},
        left_arm={0: (-85, -80, 0), 1: (-85, -80, 0)},
        right_item={0: (62, 0, 0), 1: (62, 0, 0)},
        left_item={0: (62, 0, 0), 1: (62, 0, 0)}),

    # DAGGERS: crouched and close. Short, sharp cuts from the elbow, the feet under the body.
    "chain_dagger_right": swing(4, 8,
        body_at={0: (0, -1, 0), 2: (0, -1.8, 0)},
        waist={0: (12, 10, 0), 0.7: (10, 20, 0), 2.4: (18, -18, 0), 3.4: (17, -20, 0)},
        right_arm={0: (-70, 12, 0), 0.7: (-95, 30, 8), 2.4: (-62, -20, 0), 3.4: (-60, -24, 0)},
        left_arm={0: (-55, 24, 0), 2.4: (-72, 30, 0)},
        right_leg={0: (-14, 0, 5), 2.4: (-22, 0, 5)},
        left_leg={0: (14, 0, -5), 2.4: (16, 0, -5)},
        right_item={0: (55, 0, 0), 2.4: (68, 0, 0)},
        left_item={0: (55, 0, 0), 2.4: (50, 0, 0)}),
    "chain_dagger_left": swing(4, 8,
        body_at={0: (0, -1, 0), 2: (0, -1.8, 0)},
        waist={0: (12, -10, 0), 0.7: (10, -20, 0), 2.4: (18, 18, 0), 3.4: (17, 20, 0)},
        left_arm={0: (-70, -12, 0), 0.7: (-95, -30, -8), 2.4: (-62, 20, 0), 3.4: (-60, 24, 0)},
        right_arm={0: (-55, -24, 0), 2.4: (-72, -30, 0)},
        right_leg={0: (-14, 0, 5), 2.4: (-16, 0, 5)},
        left_leg={0: (14, 0, -5), 2.4: (22, 0, -5)},
        left_item={0: (55, 0, 0), 2.4: (68, 0, 0)},
        right_item={0: (55, 0, 0), 2.4: (50, 0, 0)}),
    "chain_dagger_both": swing(5.5, 11,
        body_at={0: (0, -1, 0), 1.2: (0, -2.5, 0), 3: (0, -1, 0)},
        waist={0: (12, 0, 0), 1.2: (20, 0, 0), 3: (14, 0, 0)},
        right_arm={0: (-60, 20, 0), 1.2: (-45, 38, 6), 3: (-90, -24, 0), 4.2: (-88, -30, 0)},
        left_arm={0: (-60, -20, 0), 1.2: (-45, -38, -6), 3: (-80, 24, 0), 4.2: (-78, 30, 0)},
        right_leg={0: (-14, 0, 5), 3: (-26, 0, 5)},
        left_leg={0: (14, 0, -5), 3: (22, 0, -5)},
        right_item={0: (55, 0, 0), 3: (66, 0, 0)},
        left_item={0: (55, 0, 0), 3: (66, 0, 0)}),
    # One dagger, the other hand open ahead of it.
    "chain_slash_right": swing(5, 10,
        body_at={0: (0, -1, 0), 3: (0, -2, 0)},
        waist={0: (12, 10, 0), 0.9: (10, 24, 0), 3: (18, -20, 0), 4: (18, -24, 0)},
        right_arm={0: (-70, 14, 0), 0.9: (-100, 32, 10), 3: (-60, -24, 0), 4: (-55, -28, 0)},
        left_arm={0: (-55, 10, -12), 0.9: (-75, 18, -8), 3: (-25, 0, -30)},
        right_leg={0: (-16, 0, 5), 3: (-26, 0, 5)},
        left_leg={0: (16, 0, -5), 3: (20, 0, -5)},
        right_item={0: (55, 0, 0), 3: (68, 0, 0)}),
    "chain_slash_left": swing(5, 10,
        body_at={0: (0, -1, 0), 3: (0, -2, 0)},
        waist={0: (14, -14, 0), 0.9: (14, -24, 0), 3: (10, 18, 0), 4: (10, 22, 0)},
        right_arm={0: (-60, -28, 0), 0.9: (-56, -38, 0), 3: (-92, 24, 0), 4: (-96, 30, 0)},
        left_arm={0: (-30, 0, -24), 3: (-55, 16, -14)},
        right_leg={0: (-16, 0, 5), 3: (-18, 0, 5)},
        left_leg={0: (16, 0, -5), 3: (18, 0, -5)},
        right_item={0: (65, 0, 0), 3: (60, 0, 0)}),
    "chain_slash_down": swing(6.5, 13,
        body_at={0: (0, -1, 0), 1.6: (0, 0.8, 0), 3.8: (0, -3, 0)},
        waist={0: (8, 0, 0), 1.6: (-6, 10, 0), 3.8: (28, -6, 0), 5: (28, -6, 0)},
        right_arm={0: (-70, 10, 0), 1.6: (-140, 16, 6), 3.8: (-52, -10, 0), 5: (-46, -12, 0)},
        left_arm={0: (-55, 16, 0), 1.6: (-80, 30, 0), 3.8: (10, 0, -30)},
        right_leg={0: (-14, 0, 5), 3.8: (-42, 0, 5)},
        left_leg={0: (14, 0, -5), 3.8: (32, 0, -5)},
        right_item={0: (55, 0, 0), 1.6: (50, 0, 0), 3.8: (68, 0, 0)}),
    "chain_stab": swing(4, 9,
        body_at={0: (0, -1, 0), 1.8: (0, -1.8, 0)},
        waist={0: (10, 10, 0), 0.7: (8, 22, 0), 1.8: (17, -18, 0), 2.6: (16, -20, 0)},
        right_arm={0: (-52, 8, 0), 0.7: (-40, 6, 0), 1.8: (-88, 12, 0), 2.6: (-90, 14, 0)},
        left_arm={0: (-60, 24, 0), 0.7: (-74, 20, 0), 1.8: (-35, 20, -14)},
        right_leg={0: (-12, 0, 4), 1.8: (-24, 0, 4)},
        left_leg={0: (12, 0, -4), 1.8: (20, 0, -4)},
        right_item={0: (40, 0, 0), 0.7: (32, 0, 0), 1.8: (64, 0, 0)}),
    "chain_deep_stab": swing(6.5, 12,
        body_at={0: (0, -1, 0), 2.4: (0, -3, 0)},
        waist={0: (10, 10, 0), 1.2: (6, 30, 0), 2.4: (24, -24, 0), 3.6: (24, -28, 0)},
        right_arm={0: (-52, 8, 0), 1.2: (-30, 4, 0), 2.4: (-96, 18, 0), 3.6: (-98, 20, 0)},
        left_arm={0: (-60, 24, 0), 1.2: (-82, 16, 0), 2.4: (24, 0, -30)},
        right_leg={0: (-12, 0, 4), 2.4: (-40, 0, 4)},
        left_leg={0: (12, 0, -4), 2.4: (34, 0, -4)},
        right_item={0: (40, 0, 0), 1.2: (26, 0, 0), 2.4: (66, 0, 0)}),

    # The rapier: side on, one hand, the other held up behind. The front foot goes, the arm is straight.
    "chain_lunge": swing(4, 9,
        body_at={0: (0, -0.5, 0), 1.8: (0, -1.8, 0)},
        waist={0: (2, -20, 0), 0.7: (0, -12, 0), 1.8: (8, -34, 0), 2.6: (8, -35, 0)},
        right_arm={0: (-70, 24, 0), 0.7: (-55, 20, 0), 1.8: (-94, 32, 0), 2.6: (-95, 33, 0)},
        left_arm={0: (20, 0, -55), 0.7: (10, 0, -45), 1.8: (38, 0, -65)},
        right_leg={0: (-14, 0, 4), 1.8: (-34, 0, 4)},
        left_leg={0: (12, 0, -6), 1.8: (26, 0, -6)},
        right_item={0: (48, 0, 0), 0.7: (40, 0, 0), 1.8: (65, 0, 0)}),
    "chain_long_lunge": swing(6.5, 12,
        body_at={0: (0, -0.5, 0), 1.2: (0, -1, 0), 2.4: (0, -3.5, 0)},
        waist={0: (2, -20, 0), 1.2: (-4, -6, 0), 2.4: (18, -38, 0), 3.6: (20, -40, 0)},
        right_arm={0: (-70, 24, 0), 1.2: (-44, 16, 0), 2.4: (-106, 38, 0), 3.6: (-108, 39, 0)},
        left_arm={0: (20, 0, -55), 1.2: (0, 0, -40), 2.4: (52, 0, -60)},
        right_leg={0: (-14, 0, 4), 2.4: (-52, 0, 4)},
        left_leg={0: (12, 0, -6), 2.4: (42, 0, -6)},
        right_item={0: (48, 0, 0), 1.2: (32, 0, 0), 2.4: (66, 0, 0)}),

    # SPEARS, in both hands: drawn back along the hip, and the whole body behind the point. The item's angle keeps it level.
    "chain_thrust": swing(4, 9,
        body_at={0: (0, 0, 0), 1.8: (0, -1.2, 0)},
        waist={0: (4, 14, 0), 0.8: (0, 30, 0), 1.8: (10, -20, 0), 2.8: (11, -23, 0)},
        right_arm={0: (-45, 5, 0), 0.8: (-28, -6, 0), 1.8: (-84, 20, 0), 2.8: (-86, 21, 0)},
        left_arm={0: (-58, 30, 0), 0.8: (-70, 14, 0), 1.8: (-56, 50, 0)},
        right_leg={0: (0, 0, 0), 1.8: (-22, 0, 3)},
        left_leg={0: (0, 0, 0), 1.8: (20, 0, -3)},
        right_item={0: (22, 0, 0), 0.8: (8, 0, 0), 1.8: (60, 0, 0)}),
    "chain_long_thrust": swing(6.5, 12,
        body_at={0: (0, 0, 0), 2.4: (0, -2.5, 0)},
        waist={0: (4, 14, 0), 1.2: (-5, 40, 0), 2.4: (20, -28, 0), 3.6: (22, -32, 0)},
        right_arm={0: (-45, 5, 0), 1.2: (-20, -14, 0), 2.4: (-100, 28, 0), 3.6: (-102, 30, 0)},
        left_arm={0: (-58, 30, 0), 1.2: (-74, 6, 0), 2.4: (-40, 45, 0), 3.6: (-30, 40, 0)},
        right_leg={0: (0, 0, 0), 2.4: (-36, 0, 2)},
        left_leg={0: (0, 0, 0), 2.4: (32, 0, -2)},
        right_item={0: (22, 0, 0), 1.2: (2, 0, 0), 2.4: (64, 0, 0)}),
    "chain_skewer": swing(9.5, 15,
        body_at={0: (0, 0, 0), 1.2: (0, -2, 0)},
        waist={0: (10, 10, 0), 1.2: (24, -16, 0)},
        right_arm={0: (-45, 5, 0), 1.2: (-104, 16, 0)},
        left_arm={0: (-55, 30, 0), 1.2: (-88, 42, 0)},
        right_leg={0: (0, 0, 0), 1.2: (-30, 0, 3)},
        left_leg={0: (0, 0, 0), 1.2: (38, 0, -3)},
        right_item={0: (25, 0, 0), 1.2: (62, 0, 0)}),

    # FISTS: short and straight from the guard and back to it, the shoulder behind.
    "chain_jab_right": swing(3, 7,
        waist={0: (6, 10, 0), 0.6: (6, 20, 0), 1.6: (11, -22, 0), 2.4: (10, -16, 0)},
        right_arm={0: (-75, 0, 0), 0.6: (-55, 18, 0), 1.6: (-94, -8, 0), 2.4: (-88, -4, 0)},
        left_arm={0: (-85, 28, 0), 1.6: (-82, 40, 0)},
        right_leg={0: (-6, 0, 4), 1.6: (-12, 0, 4)},
        left_leg={0: (8, 0, -4), 1.6: (14, 0, -4)}),
    "chain_jab_left": swing(3, 7,
        waist={0: (6, -10, 0), 0.6: (6, -20, 0), 1.6: (11, 22, 0), 2.4: (10, 16, 0)},
        left_arm={0: (-75, 0, 0), 0.6: (-55, -18, 0), 1.6: (-94, 8, 0), 2.4: (-88, 4, 0)},
        right_arm={0: (-85, -28, 0), 1.6: (-82, -40, 0)},
        right_leg={0: (-6, 0, 4), 1.6: (-14, 0, 4)},
        left_leg={0: (8, 0, -4), 1.6: (10, 0, -4)}),
    # Both fists at once: drawn back to the ribs and driven out.
    "chain_punch_both": swing(5.5, 11,
        body_at={0: (0, 0, 0), 1.4: (0, -2, 0), 3.4: (0, -1.2, 0)},
        waist={0: (4, 0, 0), 1.4: (-8, 0, 0), 3.4: (20, 0, 0), 4.4: (18, 0, 0)},
        right_arm={0: (-75, 0, 0), 1.4: (-20, 20, 14), 3.4: (-98, -14, 0), 4.4: (-96, -14, 0)},
        left_arm={0: (-75, 0, 0), 1.4: (-20, -20, -14), 3.4: (-98, 14, 0), 4.4: (-96, 14, 0)},
        right_leg={0: (0, 0, 0), 3.4: (-24, 0, 5)},
        left_leg={0: (0, 0, 0), 3.4: (22, 0, -5)}),

    # WHIPS: the arm goes up and back, then comes forward, and the wrist cracks after it. The body hardly turns.
    "chain_lash_right": swing(4, 8,
        waist={0: (0, 6, 0), 0.9: (-7, 18, 0), 2: (6, -6, 0), 3: (9, -14, 0)},
        right_arm={0: (-60, 10, 0), 0.9: (-128, 24, 14), 2: (-96, 2, 0), 3: (-68, -22, 0)},
        left_arm={0: (-10, 0, -10), 2: (10, 0, -22)},
        right_item={0: (35, 0, 0), 0.9: (25, 0, 0), 2: (45, 0, 0), 3: (75, 0, 0)}),
    "chain_lash_left": swing(4, 8,
        waist={0: (0, -8, 0), 0.9: (-6, -18, 0), 2: (6, 4, 0), 3: (8, 14, 0)},
        right_arm={0: (-70, -20, 0), 0.9: (-112, -36, 0), 2: (-92, -6, 0), 3: (-72, 24, 0)},
        left_arm={0: (0, 0, -18), 2: (-10, 0, -20)},
        right_item={0: (40, 0, 0), 0.9: (28, 0, 0), 2: (45, 0, 0), 3: (74, 0, 0)}),
    "chain_lash_both": swing(5.5, 11,
        waist={0: (0, 10, 0), 1.6: (-9, 30, 0), 3: (10, -14, 0), 4.2: (13, -24, 0)},
        right_arm={0: (-70, 20, 0), 1.6: (-140, 30, 18), 3: (-90, 0, 0), 4.2: (-56, -26, 0)},
        left_arm={0: (-20, 0, -14), 1.6: (-70, 20, -8), 3: (20, 0, -30)},
        right_leg={0: (0, 0, 0), 3: (-16, 0, 3)},
        left_leg={0: (0, 0, 0), 3: (16, 0, -3)},
        right_item={0: (35, 0, 0), 1.6: (24, 0, 0), 3: (50, 0, 0), 4.2: (76, 0, 0)}),
    "chain_lash_down": swing(6.5, 13,
        waist={0: (0, 6, 0), 1.6: (-14, 16, 0), 3: (14, -8, 0), 4.4: (20, -10, 0)},
        right_arm={0: (-80, 6, 0), 1.6: (-160, 10, 6), 3: (-92, 0, 0), 4.4: (-64, -6, 0)},
        left_arm={0: (-20, 0, -12), 1.6: (-55, 0, -20), 3: (18, 0, -28)},
        right_leg={0: (0, 0, 0), 3: (-20, 0, 3)},
        left_leg={0: (0, 0, 0), 3: (18, 0, -3)},
        right_item={0: (35, 0, 0), 1.6: (25, 0, 0), 3: (48, 0, 0), 4.4: (74, 0, 0)}),
    # A weight on a chain (the lantern, the daisies): swung round overhead in one hand, and let fly across.
    "chain_flail_right": swing(6, 13,
        waist={0: (0, 8, 0), 1.6: (-7, 26, 5), 4: (9, -18, -4), 5.4: (11, -28, -4)},
        right_arm={0: (-70, 14, 0), 1.6: (-142, 34, 14), 2.8: (-112, 12, 6), 4: (-74, -18, 0), 5.4: (-58, -30, 0)},
        left_arm={0: (-10, 0, -12), 1.6: (-35, 0, -30), 4: (12, 0, -34)},
        right_leg={0: (0, 0, 0), 4: (-16, 0, 3)},
        left_leg={0: (0, 0, 0), 4: (16, 0, -3)},
        right_item={0: (35, 0, 0), 1.6: (25, 0, 0), 4: (65, 0, 0), 5.4: (72, 0, 0)}),
    "chain_flail_left": swing(6, 13,
        waist={0: (4, -10, 0), 1.6: (-5, -28, -5), 4: (6, 16, 4), 5.4: (8, 26, 4)},
        right_arm={0: (-75, -20, 0), 1.6: (-132, -34, -6), 2.8: (-108, -10, 0), 4: (-82, 20, 0), 5.4: (-70, 34, 0)},
        left_arm={0: (0, 0, -20), 1.6: (-20, 0, -30), 4: (16, 0, -30)},
        right_leg={0: (0, 0, 0), 4: (14, 0, 3)},
        left_leg={0: (0, 0, 0), 4: (-16, 0, -3)},
        right_item={0: (40, 0, 0), 1.6: (26, 0, 0), 4: (65, 0, 0), 5.4: (72, 0, 0)}),
    "chain_flail_round": swing(10, 17,
        body={0: (0, 0, 0), 1.8: (0, 28, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        waist={0: (0, 6, 0), 1.8: (-6, 16, 5), 8: (6, -14, -4)},
        right_arm={0: (-80, 20, 0), 1.8: (-135, 40, 14), 5: (-100, 50, 0), 8: (-75, -6, 0)},
        left_arm={0: (-10, 0, -20), 5: (-15, 0, -55), 8: (12, 0, -30)},
        right_leg={0: (0, 0, 0), 1.8: (0, 0, 9), 8: (0, 0, 5)},
        left_leg={0: (0, 0, 0), 1.8: (0, 0, -9), 8: (0, 0, -5)},
        right_item={0: (35, 0, 0), 1.8: (28, 0, 0), 8: (68, 0, 0)}),

    # GREATSWORDS AND HEAVY: slow off the mark, the hips first, and the weight carries on past. It lands at 6.
    "chain_slab_right": swing(11, 18,
        body_at={0: (0, 0, 0), 3.6: (0, -1, 0), 6.2: (0, -2, 0), 10: (0, -1.5, 0)},
        waist={0: (2, 8, 0), 3.8: (-9, 40, 5), 6.2: (8, -8, 0), 8: (17, -34, -4), 10: (18, -40, -4)},
        right_arm={0: (-50, 10, 0), 3.8: (-118, 36, 12), 6.2: (-86, 2, 0), 8: (-64, -22, 0), 10: (-56, -30, 0)},
        left_arm={0: (-50, 30, 0), 3.8: (-106, 60, 0), 6.2: (-82, 36, 0), 8: (-62, -2, 0), 10: (-54, -10, 0)},
        right_leg={0: (0, 0, 0), 3.8: (10, 0, 5), 6.2: (-24, 0, 5)},
        left_leg={0: (0, 0, 0), 3.8: (-10, 0, -5), 6.2: (22, 0, -5)},
        right_item={0: (32, 0, 0), 3.8: (28, 0, 0), 6.2: (62, 0, 0), 8: (68, 0, 0)}),
    "chain_slab_left": swing(11, 18,
        body_at={0: (0, 0, 0), 3.6: (0, -1, 0), 6.2: (0, -2, 0), 10: (0, -1.5, 0)},
        waist={0: (8, -24, 0), 3.8: (-5, -44, -5), 6.2: (8, 4, 0), 8: (14, 34, 4), 10: (15, 40, 4)},
        right_arm={0: (-55, -22, 0), 3.8: (-96, -46, 0), 6.2: (-84, -2, 0), 8: (-70, 30, 0), 10: (-64, 40, 0)},
        left_arm={0: (-55, 0, 0), 3.8: (-88, -12, 0), 6.2: (-80, 32, 0), 8: (-68, 54, 0), 10: (-62, 62, 0)},
        right_leg={0: (0, 0, 0), 3.8: (-10, 0, 5), 6.2: (20, 0, 5)},
        left_leg={0: (0, 0, 0), 3.8: (10, 0, -5), 6.2: (-24, 0, -5)},
        right_item={0: (58, 0, 0), 3.8: (34, 0, 0), 6.2: (62, 0, 0), 8: (66, 0, 0)}),
    # Up over the head, for as long as it takes.
    "chain_slab_raise": swing(70, 76,
        body_at={0: (0, 0, 0), 5: (0, -1, 0)},
        waist={0: (0, 0, 0), 5: (-16, 8, 0)},
        right_arm={0: (-60, 0, 0), 3: (-140, 0, -8), 5: (-172, 0, -10)},
        left_arm={0: (-60, 20, 0), 3: (-135, 0, 12), 5: (-167, 0, 14)},
        right_leg={0: (0, 0, 0), 5: (-12, 0, 6)},
        left_leg={0: (0, 0, 0), 5: (12, 0, -6)},
        right_item={0: (35, 0, 0), 5: (35, 0, 0)}),
    "chain_slab_down": swing(9, 17,
        body_at={0: (0, 0, 0), 2.4: (0, -3, 0), 4: (0, -3.2, 0)},
        waist={0: (-14, 0, 0), 1.2: (0, 0, 0), 2.4: (27, 0, 0), 4: (30, 0, 0)},
        right_arm={0: (-165, 0, -8), 1.2: (-125, 0, -8), 2.4: (-70, 0, -6), 4: (-56, 0, -6)},
        left_arm={0: (-160, 0, 12), 1.2: (-122, 0, 12), 2.4: (-68, 0, 12), 4: (-54, 0, 12)},
        right_leg={0: (-6, 0, 5), 2.4: (-34, 0, 5)},
        left_leg={0: (6, 0, -5), 2.4: (28, 0, -5)},
        right_item={0: (38, 0, 0), 2.4: (66, 0, 0), 4: (72, 0, 0)}),
    "chain_leap": swing(70, 76,
        waist={0: (10, 0, 0), 5: (-22, 0, 0)},
        right_arm={0: (-60, 0, 0), 3: (-140, 0, -8), 5: (-175, 0, -10)},
        left_arm={0: (-60, 20, 0), 3: (-135, 0, 12), 5: (-170, 0, 14)},
        right_leg={0: (0, 0, 0), 5: (-46, 0, 3)},
        left_leg={0: (0, 0, 0), 5: (32, 0, -3)},
        right_item={0: (35, 0, 0), 5: (30, 0, 0)}),
    "chain_plunge": swing(9, 17,
        body_at={0: (0, 0, 0), 2.4: (0, -2.5, 0)},
        waist={0: (-12, 0, 0), 1.2: (0, 0, 0), 2.4: (28, 0, 0), 4: (30, 0, 0)},
        right_arm={0: (-165, 0, -8), 1.2: (-122, 0, -8), 2.4: (-66, 0, -6), 4: (-56, 0, -6)},
        left_arm={0: (-160, 0, 12), 1.2: (-118, 0, 12), 2.4: (-64, 0, 12), 4: (-54, 0, 12)},
        right_leg={0: (-40, 0, 3), 2.4: (-45, 0, 4)},
        left_leg={0: (30, 0, -3), 2.4: (38, 0, -4)},
        right_item={0: (38, 0, 0), 2.4: (68, 0, 0)}),

    # POLEARMS: hands wide, the shaft across the body, turned by the hips. The butt end leads the way back.
    "chain_pole_right": swing(6, 13,
        body_at={0: (0, 0, 0), 4: (0, -1.2, 0)},
        waist={0: (2, 8, 0), 1.6: (-3, 34, 4), 4: (10, -24, -3), 5.4: (11, -34, -4)},
        right_arm={0: (-58, 10, 0), 1.6: (-82, 26, 0), 4: (-64, -18, 0), 5.4: (-58, -26, 0)},
        left_arm={0: (-62, 24, 0), 1.6: (-68, 44, 0), 4: (-70, -4, 0), 5.4: (-64, -12, 0)},
        right_leg={0: (0, 0, 0), 4: (-20, 0, 5)},
        left_leg={0: (0, 0, 0), 4: (18, 0, -5)},
        right_item={0: (55, 0, 0), 1.6: (60, 0, 0), 4: (66, 0, 0)}),
    "chain_pole_left": swing(6, 13,
        body_at={0: (0, 0, 0), 4: (0, -1.2, 0)},
        waist={0: (6, -16, 0), 1.6: (2, -36, -4), 4: (8, 22, 3), 5.4: (9, 32, 4)},
        right_arm={0: (-60, -18, 0), 1.6: (-64, -36, 0), 4: (-84, 22, 0), 5.4: (-82, 30, 0)},
        left_arm={0: (-60, 0, 0), 1.6: (-64, -14, 0), 4: (-72, 44, 0), 5.4: (-66, 50, 0)},
        right_leg={0: (0, 0, 0), 4: (16, 0, 5)},
        left_leg={0: (0, 0, 0), 4: (-20, 0, -5)},
        right_item={0: (62, 0, 0), 1.6: (65, 0, 0), 4: (60, 0, 0)}),
    "chain_pole_round": swing(10, 17,
        body={0: (0, 0, 0), 1.8: (0, 30, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        body_at={0: (0, 0, 0), 1.8: (0, -1.5, 0), 8: (0, -0.5, 0)},
        waist={0: (4, 8, 0), 1.8: (8, 24, 0), 8: (10, -16, 0)},
        right_arm={0: (-68, 20, 0), 1.8: (-82, 35, 0), 8: (-72, -10, 0)},
        left_arm={0: (-60, 20, 0), 1.8: (-74, 40, 0), 8: (-58, 8, 0)},
        right_leg={0: (0, 0, 0), 1.8: (0, 0, 10), 8: (0, 0, 5)},
        left_leg={0: (0, 0, 0), 1.8: (0, 0, -10), 8: (0, 0, -5)},
        right_item={0: (56, 0, 0), 1.8: (64, 0, 0)}),
    # Out, and then the whole back pulls.
    "chain_hook": swing(9, 14,
        waist={0: (4, 14, 0), 1: (-3, 32, 0), 2.6: (16, -24, 0), 7: (-16, 22, 0)},
        right_arm={0: (-45, 5, 0), 1: (-30, -6, 0), 2.6: (-96, 24, 0), 7: (-52, 2, 0)},
        left_arm={0: (-55, 30, 0), 1: (-68, 14, 0), 2.6: (-62, 48, 0), 7: (-68, 24, 0)},
        right_leg={0: (0, 0, 0), 7: (-22, 0, 3)},
        left_leg={0: (0, 0, 0), 7: (20, 0, -3)},
        right_item={0: (22, 0, 0), 1: (8, 0, 0), 2.6: (64, 0, 0), 7: (45, 0, 0)}),
    # Ban Hammer: back and low, then up through them. The server's blow lands at 7.
    "chain_ban": swing(12, 20,
        body_at={0: (0, 0, 0), 5: (0, -2.5, 0), 9: (0, 0.5, 0)},
        waist={0: (5, 8, 0), 4.6: (20, 42, 0), 7: (6, 2, 0), 9: (-12, -26, 0), 11: (-15, -30, 0)},
        right_arm={0: (-30, 0, 10), 4.6: (14, 18, 10), 7: (-66, 2, 4), 9: (-140, -14, 0), 11: (-156, -16, 0)},
        left_arm={0: (-30, 20, 0), 4.6: (-16, 52, 0), 7: (-68, 26, 0), 9: (-136, 10, 0), 11: (-150, 10, 0)},
        right_leg={0: (0, 0, 0), 4.6: (16, 0, 5), 9: (-18, 0, 4)},
        left_leg={0: (0, 0, 0), 4.6: (-24, 0, -5), 9: (20, 0, -4)},
        right_item={0: (60, 0, 0), 4.6: (70, 0, 0), 9: (52, 0, 0)}),
    # Skills. CAST: the weapon straight up over the head, and held.
    "chain_cast": swing(11, 16,
        body_at={0: (0, 0, 0), 2.5: (0, 0.5, 0)},
        waist={0: (0, 0, 0), 2.5: (-12, 0, 0), 9: (-14, 0, 0)},
        right_arm={0: (-60, 0, 0), 2.5: (-172, 0, -4), 9: (-178, 0, -4)},
        left_arm={0: (-20, 0, 0), 2.5: (-20, 0, -50), 9: (-25, 0, -62)},
        right_item={0: (35, 0, 0), 2.5: (10, 0, 0), 9: (8, 0, 0)}),
    # PLANT: up in both hands and down into the floor, on one knee.
    "chain_plant": swing(12, 18,
        body_at={0: (0, 0, 0), 3.5: (0, 1, 0), 5: (0, -4, 0)},
        waist={0: (0, 0, 0), 3.5: (-12, 0, 0), 5: (28, 0, 0)},
        right_arm={0: (-60, 0, 0), 3.5: (-162, 0, -10), 5: (-58, 0, -12)},
        left_arm={0: (-60, 20, 0), 3.5: (-162, 0, 14), 5: (-58, 0, 16)},
        right_leg={0: (0, 0, 0), 5: (-60, 0, 4)},
        left_leg={0: (0, 0, 0), 5: (45, 0, -4)},
        right_item={0: (40, 0, 0), 3.5: (130, 0, 0), 5: (150, 0, 0)}),
    # WHIRL: once round with the weapon held out.
    "chain_whirl": swing(10, 17,
        body={0: (0, 0, 0), 1.8: (0, 30, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        right_arm={0: (-80, 40, 0), 1.8: (-85, 60, 0), 8: (-85, 60, 0)},
        left_arm={0: (-70, -40, 0), 1.8: (-85, -60, 0), 8: (-85, -60, 0)},
        right_item={0: (60, 0, 0), 8: (62, 0, 0)}),
    # Cherry Picks: a flick from the shoulder, and an open hand that calls them.
    "chain_pick": blow(3.6, 7,
        waist={0: (0, 6, 0), 0.6: (-4, 18, 0), 1.8: (10, -20, 0)},
        right_arm={0: (-90, 0, 0), 0.6: (-160, 10, 10), 1.8: (-75, -12, 0)},
        left_arm={0: (0, 0, -5), 1.8: (15, 0, -15)}),
    "chain_pick_back": blow(8, 12,
        waist={0: (0, 0, 0), 1: (4, -18, 0), 5: (4, -18, 0), 7: (-8, 16, 0)},
        right_arm={0: (-60, 0, 0), 1: (-92, 16, 0), 5: (-92, 16, 0), 7: (-60, 0, 20)},
        left_arm={0: (0, 0, -5), 1: (20, 0, -20), 7: (0, 0, -30)}),
    # Throw Exception: drawn back beside the head for as long as it takes, thrown, and thrown from up in the air.
    "chain_aim": blow(194, 200,
        waist={0: (0, 0, 0), 5: (-8, 28, 0)},
        right_arm={0: (-90, 0, 0), 5: (-150, -28, 8)},
        left_arm={0: (-40, 0, 0), 5: (-88, 48, 0)},
        right_leg={0: (0, 0, 0), 5: (24, 0, 4)},
        left_leg={0: (0, 0, 0), 5: (-22, 0, -4)},
        right_item={0: (40, 0, 0), 5: (146, 0, 0)}),
    "chain_javelin": blow(5, 12,
        waist={0: (-8, 28, 0), 1.4: (18, -34, 0)},
        right_arm={0: (-150, -28, 8), 1.4: (-80, -10, 0), 4: (-40, -25, 0)},
        left_arm={0: (-88, 48, 0), 1.4: (30, 0, -25)},
        right_leg={0: (24, 0, 4), 1.4: (-20, 0, 4)},
        left_leg={0: (-22, 0, -4), 1.4: (26, 0, -4)},
        right_item={0: (146, 0, 0), 1.4: (80, 0, 0)}),
    "chain_vault": blow(12, 18,
        waist={0: (0, 0, 0), 4: (-16, 28, 0), 6.4: (24, -34, 0)},
        right_arm={0: (-60, 0, 0), 4: (-160, -28, 8), 6.4: (-70, -14, 0)},
        left_arm={0: (-30, 0, 0), 4: (-95, 40, 0), 6.4: (30, 0, -35)},
        right_leg={0: (0, 0, 0), 4: (-50, 0, 6), 6.4: (20, 0, 6)},
        left_leg={0: (0, 0, 0), 4: (-20, 0, -6), 6.4: (-30, 0, -6)},
        right_item={0: (40, 0, 0), 4: (146, 0, 0), 6.4: (80, 0, 0)}),
    # In a mail tube: flat out, one fist ahead. TubePose turns the body along the pipe.
    "tube_fly": sway(24, hide_item=True,  # it would stick out through the glass
        body=((90, 0, 0), (0, 0, 9), 0),
        head=((-62, 0, 0), (4, 0, 0), 0.25),
        right_arm=((-174, 0, -4), (4, 0, 2), 0),
        left_arm=((14, 0, -10), (6, 0, 3), 0.25),
        right_leg=((6, 0, 2), (11, 0, 0), 0),
        left_leg=((6, 0, -2), (-11, 0, 0), 0)),
    # Hanging from something held overhead.
    "glide": sway(36,
        body=((24, 0, 0), (3, 0, 4), 0),
        head=((-20, 0, 0), (3, 0, 0), 0.25),
        right_arm=((-184, 0, -24), (3, 0, 0), 0),
        left_arm=((-184, 0, 24), (3, 0, 0), 0),
        right_leg=((22, 0, 3), (9, 0, 0), 0.25),
        left_leg=((30, 0, -3), (-9, 0, 0), 0.25)),
    # On a zipline: both hands on the bar overhead, legs trailing.
    # The Hotfix: the hand at the mouth, tipping the flask, for as long as the drink lasts (HotfixItem). The head stays theirs.
    "drink": sway(8,
        right_arm=((-112, -34, 0), (5, 0, 0), 0),
        right_item=((38, 0, 0), (6, 0, 0), 0)),
    "zip_hang": sway(30,
        body=((-10, 0, 0), (3, 0, 3), 0),
        head=((8, 0, 0), (2, 0, 0), 0.25),
        right_arm=((-178, 0, -9), (2, 0, 1), 0),
        left_arm=((-178, 0, 9), (2, 0, 1), 0),
        right_leg=((-16, 0, 2), (7, 0, 0), 0.25),
        left_leg=((-26, 0, -2), (-7, 0, 0), 0.25)),
    # Pushing a crate (physics.PlayerPush): leant into it, both hands flat against it a little under the shoulders (the arms hang on the waist, so -102 on a waist leant 22 is 10 degrees under level). The legs are not named: they walk.
    "push": sway(12,
        waist=((22, 0, 0), (2, 0, 1.5), 0),
        right_arm=((-102, 0, 4), (3, 0, 0), 0.25),
        left_arm=((-102, 0, -4), (3, 0, 0), 0.75)),
    # Hanging under the paper plane, a hand on each side of its fold, legs trailing.
    "plane": sway(40,
        body=((10, 0, 0), (3, 0, 4), 0),
        head=((-12, 0, 0), (3, 0, 0), 0.25),
        right_arm=((-180, 0, -5), (2, 0, 2), 0),
        left_arm=((-180, 0, 5), (2, 0, 2), 0),
        right_leg=((16, 0, 3), (8, 0, 0), 0.25),
        left_leg=((26, 0, -3), (-8, 0, 0), 0.25)),
}

MOTIONS.update(magic(blow, sway))

if __name__ == "__main__":
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps({"format_version": "1.8.0", "animations": MOTIONS}, indent=1) + "\n")
    print(len(MOTIONS), "motions ->", OUT)
