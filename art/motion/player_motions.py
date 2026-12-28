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

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude/player_animations/motions.json"
WAIST = {"model": {"waist": {"pivot": [0, 12, 0]}}, "parents": {"torso": "waist", "right_arm": "waist", "left_arm": "waist"}}
STRIKE, SOFT = "easeOutCubic", "easeInOutSine"


def frames(keys):
    return {f"{tick / 20:.4f}": {"vector": list(v), "easing": ease} for tick, v, ease in keys}


def blow(hold, end, **bones):
    """Keys are ticks. From `hold` on, the body goes back into whatever it does otherwise. A full turn ends with a jump from
    -360 to 0, or the body would unwind there."""
    out = {}
    for name, keys in bones.items():
        kind = "position" if name.endswith("_at") else "rotation"
        out.setdefault(name.removesuffix("_at"), {})[kind] = frames([(t, v, SOFT if i == 0 else STRIKE) for i, (t, v) in enumerate(keys.items())])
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
    # Sitting in the fold of the paper plane, a hand on each wing.
    "plane": sway(40,
        body=((-8, 0, 0), (4, 0, 5), 0),
        body_at=((0, -9, 0), (0, 0.6, 0), 0.25),
        waist=((16, 0, 0), (4, 0, 0), 0.25),
        head=((6, 0, 0), (3, 0, 0), 0.5),
        right_arm=((-38, 0, 38), (4, 0, 5), 0),
        left_arm=((-38, 0, -38), (4, 0, 5), 0),
        right_leg=((-76, 9, 0), (3, 0, 0), 0),
        left_leg=((-76, -9, 0), (-3, 0, 0), 0)),
}

if __name__ == "__main__":
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps({"format_version": "1.8.0", "animations": MOTIONS}, indent=1) + "\n")
    print(len(MOTIONS), "motions ->", OUT)
