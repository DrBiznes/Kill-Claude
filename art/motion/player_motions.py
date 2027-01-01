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
    # The Blade. Its moments are those of the first-person swings (MeleeHandClient): back by 0.8, through by 3.4, held to 5.5.
    "blade_1": blow(5.5, 11,
        waist={0: (0, 10, 0), 0.8: (-4, 42, 4), 3.4: (14, -38, -4)},
        right_arm={0: (-60, 10, 10), 0.8: (-150, 25, 25), 2: (-95, 5, 0), 3.4: (-45, -50, 0)},
        left_arm={0: (0, 0, -10), 0.8: (-40, 10, -10), 3.4: (35, 0, -35)},
        right_item={0: (20, 0, 0), 0.8: (10, 0, 0), 2: (60, 0, 0), 3.4: (75, 0, 0)}),
    "blade_2": blow(5.5, 11,
        waist={0: (10, -30, 0), 0.8: (14, -48, -4), 3.4: (-6, 40, 6)},
        right_arm={0: (-50, -45, 0), 0.8: (-45, -60, 0), 2: (-85, 0, 0), 3.4: (-125, 55, 0)},
        left_arm={0: (20, 0, -25), 0.8: (-30, 0, 10), 3.4: (25, 0, -50)},
        right_item={0: (70, 0, 0), 0.8: (75, 0, 0), 3.4: (55, 0, 0)}),
    "blade_3": blow(6.5, 12,
        body={0: (0, 0, 0), 0.8: (0, 35, 0), 5.2: (0, -360, 0), 5.21: (0, 0, 0)},
        body_at={0: (0, 0, 0), 0.8: (0, -1.5, 0), 2.6: (0, 1, 0), 5.2: (0, -1, 0)},
        waist={0: (4, 10, 0), 0.8: (10, 25, 0), 5.2: (14, -22, 0)},
        right_arm={0: (-70, 30, 0), 0.8: (-85, 70, 0), 2.6: (-85, 55, 0), 5.2: (-75, -30, 0)},
        left_arm={0: (0, 0, -20), 2.6: (0, 0, -75), 5.2: (30, 0, -40)},
        right_item={0: (50, 0, 0), 0.8: (65, 0, 0)}),
    "blade_rise": blow(8, 14,
        body_at={0: (0, 0, 0), 0.8: (0, -3, 0), 3.4: (0, 0, 0)},
        waist={0: (10, 0, 0), 0.8: (28, 28, 0), 3.4: (-16, -14, 0)},
        right_arm={0: (-20, 0, 10), 0.8: (25, 0, 10), 2: (-80, 0, 0), 3.4: (-185, 0, 6)},
        left_arm={0: (0, 0, -10), 0.8: (-35, 0, 0), 3.4: (40, 0, -20)},
        right_leg={0: (0, 0, 0), 3.4: (28, 0, 3)},
        left_leg={0: (0, 0, 0), 3.4: (-38, 0, -3)},
        right_item={0: (60, 0, 0), 3.4: (55, 0, 0)}),
    # Reply All is a long pole: both hands, slower.
    "reply_sweep": blow(8, 14,
        waist={0: (4, 10, 0), 1.2: (0, 50, 4), 4.8: (12, -48, -4)},
        right_arm={0: (-60, 10, 0), 1.2: (-80, 30, 0), 4.8: (-62, -25, 0)},
        left_arm={0: (-60, 20, 0), 1.2: (-75, 50, 0), 4.8: (-60, -14, 0)},
        right_item={0: (55, 0, 0), 1.2: (62, 0, 0), 4.8: (68, 0, 0)}),
    "reply_round": blow(10, 17,
        body={0: (0, 0, 0), 1.3: (0, 40, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        waist={0: (6, 10, 0), 1.3: (10, 30, 0), 8: (12, -20, 0)},
        right_arm={0: (-70, 20, 0), 1.3: (-85, 40, 0), 8: (-70, -15, 0)},
        left_arm={0: (-60, 20, 0), 1.3: (-75, 45, 0), 8: (-55, 10, 0)},
        right_leg={0: (0, 0, 0), 1.3: (0, 0, 10), 8: (0, 0, 5)},
        left_leg={0: (0, 0, 0), 1.3: (0, 0, -10), 8: (0, 0, -5)},
        right_item={0: (55, 0, 0), 1.3: (66, 0, 0)}),
    # The weapons with a chain (combat/melee): chain_<Move>. How long each lasts stands in Move as well.
    # Pointer, a spear in both hands. The item's angle keeps it level while the arm goes back and out.
    "chain_thrust": blow(4, 9,
        waist={0: (4, 15, 0), 0.6: (0, 38, 0), 1.8: (10, -28, 0)},
        right_arm={0: (-45, 5, 0), 0.6: (-25, -10, 0), 1.8: (-88, 24, 0)},
        left_arm={0: (-55, 30, 0), 0.6: (-70, 10, 0), 1.8: (-45, 55, 0)},
        right_item={0: (20, 0, 0), 0.6: (2, 0, 0), 1.8: (64, 0, 0)}),
    "chain_long_thrust": blow(6.5, 12,
        body_at={0: (0, 0, 0), 2.4: (0, -2, 0)},
        waist={0: (4, 15, 0), 1: (-6, 50, 0), 2.4: (24, -38, 0)},
        right_arm={0: (-45, 5, 0), 1: (-15, -20, 0), 2.4: (-108, 34, 0)},
        left_arm={0: (-55, 30, 0), 1: (-75, 0, 0), 2.4: (40, 0, -30)},
        right_leg={0: (0, 0, 0), 2.4: (-38, 0, 2)},
        left_leg={0: (0, 0, 0), 2.4: (34, 0, -2)},
        right_item={0: (20, 0, 0), 1: (-6, 0, 0), 2.4: (66, 0, 0)}),
    "chain_skewer": blow(9.5, 15,
        waist={0: (10, 10, 0), 1.2: (26, -18, 0)},
        right_arm={0: (-45, 5, 0), 1.2: (-106, 16, 0)},
        left_arm={0: (-55, 30, 0), 1.2: (-88, 42, 0)},
        right_item={0: (20, 0, 0), 1.2: (62, 0, 0)}),
    # Tab in the right hand, Shift in the left.
    "chain_cut_right": blow(4, 8,
        waist={0: (4, 10, 0), 0.6: (0, 34, 4), 2.8: (12, -32, -4)},
        right_arm={0: (-60, 20, 10), 0.6: (-125, 40, 20), 2.8: (-50, -45, 0)},
        left_arm={0: (-30, -10, -15), 2.8: (-55, -45, -15)},
        right_item={0: (40, 0, 0), 2.8: (70, 0, 0)},
        left_item={0: (40, 0, 0), 2.8: (45, 0, 0)}),
    "chain_cut_left": blow(4, 8,
        waist={0: (4, -10, 0), 0.6: (0, -34, -4), 2.8: (12, 32, 4)},
        left_arm={0: (-60, -20, -10), 0.6: (-125, -40, -20), 2.8: (-50, 45, 0)},
        right_arm={0: (-30, 10, 15), 2.8: (-55, 45, 15)},
        left_item={0: (40, 0, 0), 2.8: (70, 0, 0)},
        right_item={0: (40, 0, 0), 2.8: (45, 0, 0)}),
    "chain_cut_both": blow(5.5, 11,
        body_at={0: (0, 0, 0), 1: (0, 1, 0), 3.4: (0, -1.5, 0)},
        waist={0: (0, 0, 0), 1: (-14, 0, 0), 3.4: (24, 0, 0)},
        right_arm={0: (-70, 30, 10), 1: (-150, 40, 25), 3.4: (-65, -38, 0)},
        left_arm={0: (-70, -30, -10), 1: (-150, -40, -25), 3.4: (-60, 38, 0)},
        right_item={0: (40, 0, 0), 3.4: (68, 0, 0)},
        left_item={0: (40, 0, 0), 3.4: (68, 0, 0)}),
    # Round and round, longer than anybody may dance. The server stops it.
    "chain_dance": blow(60, 64, ease="linear",
        body={t: v for i in range(15) for t, v in ((4 * i + 0.01 if i else 0, (0, 0, 0)), (4 * i + 4, (0, -360, 0)))},
        waist={0: (8, 0, 0), 1: (8, 0, 0)},
        right_arm={0: (-85, 80, 0), 1: (-85, 80, 0)},
        left_arm={0: (-85, -80, 0), 1: (-85, -80, 0)},
        right_item={0: (62, 0, 0), 1: (62, 0, 0)},
        left_item={0: (62, 0, 0), 1: (62, 0, 0)}),
    # Legacy Code: the wind-up is real, the server's blow lands at 6.
    # Fists: short and straight, the other hand up to guard.
    "chain_jab_right": blow(3, 7,
        waist={0: (4, 20, 0), 1.6: (10, -30, 0)},
        right_arm={0: (-60, 20, 0), 0.5: (-50, 30, 0), 1.6: (-92, -8, 0)},
        left_arm={0: (-85, 30, 0), 1.6: (-80, 45, 0)}),
    "chain_jab_left": blow(3, 7,
        waist={0: (4, -20, 0), 1.6: (10, 30, 0)},
        left_arm={0: (-60, -20, 0), 0.5: (-50, -30, 0), 1.6: (-92, 8, 0)},
        right_arm={0: (-85, -30, 0), 1.6: (-80, -45, 0)}),
    # Skills. CAST: the weapon straight up over the head, and held.
    "chain_cast": blow(11, 16,
        body_at={0: (0, 0, 0), 2.5: (0, 0.5, 0)},
        waist={0: (0, 0, 0), 2.5: (-14, 0, 0), 9: (-16, 0, 0)},
        right_arm={0: (-60, 0, 0), 2.5: (-178, 0, -4), 9: (-182, 0, -4)},
        left_arm={0: (-20, 0, 0), 2.5: (-20, 0, -55), 9: (-25, 0, -65)},
        right_item={0: (30, 0, 0), 2.5: (0, 0, 0), 9: (0, 0, 0)}),
    # PLANT: up in both hands and down into the floor, on one knee.
    "chain_plant": blow(12, 18,
        body_at={0: (0, 0, 0), 3.5: (0, 1, 0), 5: (0, -4, 0)},
        waist={0: (0, 0, 0), 3.5: (-14, 0, 0), 5: (28, 0, 0)},
        right_arm={0: (-60, 0, 0), 3.5: (-170, 0, -10), 5: (-55, 0, -12)},
        left_arm={0: (-60, 20, 0), 3.5: (-170, 0, 14), 5: (-55, 0, 16)},
        right_leg={0: (0, 0, 0), 5: (-60, 0, 4)},
        left_leg={0: (0, 0, 0), 5: (45, 0, -4)},
        right_item={0: (30, 0, 0), 3.5: (150, 0, 0), 5: (155, 0, 0)}),
    # WHIRL: once round with the weapon held out.
    "chain_whirl": blow(10, 17,
        body={0: (0, 0, 0), 1.3: (0, 40, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        right_arm={0: (-85, 60, 0), 8: (-85, 60, 0)},
        left_arm={0: (-85, -60, 0), 8: (-85, -60, 0)},
        right_item={0: (62, 0, 0), 8: (62, 0, 0)}),
    "chain_slab_right": blow(11, 18,
        waist={0: (4, 10, 0), 4.6: (-10, 55, 6), 8: (18, -50, -4)},
        right_arm={0: (-50, 10, 0), 4.6: (-120, 45, 15), 6.2: (-85, 5, 0), 8: (-60, -28, 0)},
        left_arm={0: (-50, 30, 0), 4.6: (-105, 70, 0), 6.2: (-80, 40, 0), 8: (-58, -10, 0)},
        right_item={0: (30, 0, 0), 4.6: (20, 0, 0), 6.2: (62, 0, 0), 8: (70, 0, 0)}),
    "chain_slab_left": blow(11, 18,
        waist={0: (10, -30, 0), 4.6: (-6, -60, -6), 8: (16, 50, 4)},
        right_arm={0: (-55, -20, 0), 4.6: (-95, -50, 0), 6.2: (-85, 0, 0), 8: (-68, 35, 0)},
        left_arm={0: (-55, 0, 0), 4.6: (-85, -15, 0), 6.2: (-80, 35, 0), 8: (-65, 60, 0)},
        right_item={0: (60, 0, 0), 4.6: (30, 0, 0), 6.2: (62, 0, 0), 8: (68, 0, 0)}),
    # Up over the head, for as long as it takes.
    "chain_slab_raise": blow(70, 76,
        waist={0: (0, 0, 0), 5: (-18, 8, 0)},
        right_arm={0: (-60, 0, 0), 5: (-190, 0, -10)},
        left_arm={0: (-60, 20, 0), 5: (-185, 0, 14)},
        right_item={0: (30, 0, 0), 5: (35, 0, 0)}),
    "chain_slab_down": blow(9, 17,
        body_at={0: (0, 0, 0), 2.4: (0, -2.5, 0)},
        waist={0: (-10, 0, 0), 2.4: (30, 0, 0)},
        right_arm={0: (-170, 0, -8), 2.4: (-68, 0, -6)},
        left_arm={0: (-165, 0, 12), 2.4: (-66, 0, 12)},
        right_leg={0: (0, 0, 0), 2.4: (-30, 0, 4)},
        left_leg={0: (0, 0, 0), 2.4: (26, 0, -4)},
        right_item={0: (45, 0, 0), 2.4: (68, 0, 0)}),
    "chain_leap": blow(70, 76,
        waist={0: (10, 0, 0), 5: (-24, 0, 0)},
        right_arm={0: (-60, 0, 0), 5: (-195, 0, -10)},
        left_arm={0: (-60, 20, 0), 5: (-190, 0, 14)},
        right_leg={0: (0, 0, 0), 5: (-50, 0, 3)},
        left_leg={0: (0, 0, 0), 5: (35, 0, -3)},
        right_item={0: (30, 0, 0), 5: (25, 0, 0)}),
    "chain_plunge": blow(9, 17,
        body_at={0: (0, 0, 0), 2.4: (0, -2.5, 0)},
        waist={0: (-10, 0, 0), 2.4: (30, 0, 0)},
        right_arm={0: (-170, 0, -8), 2.4: (-64, 0, -6)},
        left_arm={0: (-165, 0, 12), 2.4: (-62, 0, 12)},
        right_leg={0: (-40, 0, 3), 2.4: (-45, 0, 4)},
        left_leg={0: (30, 0, -3), 2.4: (38, 0, -4)},
        right_item={0: (45, 0, 0), 2.4: (70, 0, 0)}),
    # Git Pull, a halberd in both hands.
    "chain_pole_right": blow(6, 13,
        waist={0: (4, 10, 0), 1: (0, 46, 4), 4: (12, -46, -4)},
        right_arm={0: (-60, 10, 0), 1: (-85, 30, 0), 4: (-62, -25, 0)},
        left_arm={0: (-60, 20, 0), 1: (-78, 50, 0), 4: (-60, -14, 0)},
        right_item={0: (55, 0, 0), 1: (62, 0, 0), 4: (68, 0, 0)}),
    "chain_pole_left": blow(6, 13,
        waist={0: (8, -20, 0), 1: (4, -50, -4), 4: (8, 44, 4)},
        right_arm={0: (-60, -20, 0), 1: (-65, -40, 0), 4: (-85, 30, 0)},
        left_arm={0: (-60, 0, 0), 1: (-60, -20, 0), 4: (-75, 50, 0)},
        right_item={0: (62, 0, 0), 1: (66, 0, 0), 4: (62, 0, 0)}),
    "chain_pole_round": blow(10, 17,
        body={0: (0, 0, 0), 1.3: (0, 40, 0), 8: (0, -360, 0), 8.01: (0, 0, 0)},
        waist={0: (6, 10, 0), 1.3: (10, 30, 0), 8: (12, -20, 0)},
        right_arm={0: (-70, 20, 0), 1.3: (-85, 40, 0), 8: (-70, -15, 0)},
        left_arm={0: (-60, 20, 0), 1.3: (-75, 45, 0), 8: (-55, 10, 0)},
        right_leg={0: (0, 0, 0), 1.3: (0, 0, 10), 8: (0, 0, 5)},
        left_leg={0: (0, 0, 0), 1.3: (0, 0, -10), 8: (0, 0, -5)},
        right_item={0: (55, 0, 0), 1.3: (66, 0, 0)}),
    # Out, and then the whole back pulls.
    "chain_hook": blow(9, 14,
        waist={0: (4, 15, 0), 1: (-4, 40, 0), 2.6: (18, -32, 0), 7: (-20, 30, 0)},
        right_arm={0: (-45, 5, 0), 1: (-25, -10, 0), 2.6: (-100, 28, 0), 7: (-50, 0, 0)},
        left_arm={0: (-55, 30, 0), 1: (-70, 10, 0), 2.6: (-60, 50, 0), 7: (-70, 20, 0)},
        right_leg={0: (0, 0, 0), 7: (-24, 0, 3)},
        left_leg={0: (0, 0, 0), 7: (22, 0, -3)},
        right_item={0: (20, 0, 0), 1: (2, 0, 0), 2.6: (66, 0, 0), 7: (45, 0, 0)}),
    # Ban Hammer: far back and low, then up through them. The server's blow lands at 7.
    "chain_ban": blow(12, 20,
        body_at={0: (0, 0, 0), 5: (0, -2.5, 0), 9: (0, 0.5, 0)},
        waist={0: (6, 10, 0), 5: (24, 62, 0), 7: (6, 0, 0), 9: (-18, -40, 0)},
        right_arm={0: (-30, 0, 10), 5: (30, 20, 10), 7: (-70, 0, 0), 9: (-170, -20, 0)},
        left_arm={0: (-30, 20, 0), 5: (-15, 70, 0), 7: (-70, 25, 0), 9: (-165, 10, 0)},
        right_leg={0: (0, 0, 0), 5: (20, 0, 5), 9: (-20, 0, 4)},
        left_leg={0: (0, 0, 0), 5: (-28, 0, -5), 9: (22, 0, -4)},
        right_item={0: (60, 0, 0), 5: (75, 0, 0), 9: (50, 0, 0)}),
    # Zero Latency, one narrow sword.
    "chain_draw_right": blow(5, 10,
        waist={0: (4, 10, 0), 0.7: (-2, 38, 3), 3: (12, -36, -3)},
        right_arm={0: (-60, 10, 10), 0.7: (-140, 28, 20), 1.8: (-92, 5, 0), 3: (-48, -48, 0)},
        left_arm={0: (0, 0, -10), 0.7: (-60, 25, 0), 3: (25, 0, -25)},
        right_item={0: (20, 0, 0), 0.7: (10, 0, 0), 1.8: (60, 0, 0), 3: (75, 0, 0)}),
    "chain_draw_left": blow(5, 10,
        waist={0: (10, -30, 0), 0.7: (12, -46, -3), 3: (0, 40, 4)},
        right_arm={0: (-50, -45, 0), 0.7: (-48, -60, 0), 1.8: (-88, 0, 0), 3: (-105, 58, 0)},
        left_arm={0: (20, 0, -20), 3: (15, 0, -40)},
        right_item={0: (70, 0, 0), 0.7: (75, 0, 0), 3: (62, 0, 0)}),
    "chain_draw_down": blow(6.5, 13,
        body_at={0: (0, 0, 0), 1.2: (0, 1, 0), 3.8: (0, -2, 0)},
        waist={0: (0, 0, 0), 1.2: (-14, 6, 0), 3.8: (26, -4, 0)},
        right_arm={0: (-70, 0, 0), 1.2: (-185, 0, -6), 3.8: (-60, 0, -6)},
        left_arm={0: (-70, 15, 0), 1.2: (-180, 0, 12), 3.8: (-58, 0, 12)},
        right_leg={0: (0, 0, 0), 3.8: (-32, 0, 3)},
        left_leg={0: (0, 0, 0), 3.8: (28, 0, -3)},
        right_item={0: (30, 0, 0), 1.2: (35, 0, 0), 3.8: (68, 0, 0)}),
    # Low, one hand on the sheath, for as long as it takes; and out.
    "chain_sheathe": blow(90, 96,
        body_at={0: (0, 0, 0), 5: (0, -3, 0)},
        waist={0: (6, 0, 0), 5: (22, -48, 0)},
        right_arm={0: (-50, -30, 0), 5: (-38, -52, 0)},
        left_arm={0: (-10, 0, 0), 5: (10, 20, -6)},
        right_leg={0: (0, 0, 0), 5: (-38, 0, 5)},
        left_leg={0: (0, 0, 0), 5: (30, 0, -5)},
        right_item={0: (60, 0, 0), 5: (150, 0, 0)}),
    "chain_quickdraw": blow(9, 16,
        body_at={0: (0, -3, 0), 2.8: (0, -2, 0)},
        waist={0: (22, -48, 0), 2.8: (10, 58, 0)},
        right_arm={0: (-38, -52, 0), 1.5: (-90, 0, 0), 2.8: (-92, 62, 0)},
        left_arm={0: (10, 20, -6), 2.8: (30, 0, -45)},
        right_leg={0: (-38, 0, 5), 2.8: (-42, 0, 6)},
        left_leg={0: (30, 0, -5), 2.8: (34, 0, -6)},
        right_item={0: (110, 0, 0), 1.5: (62, 0, 0), 2.8: (65, 0, 0)}),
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
