"""What the fists are drawn with: a gauntlet standing upright, knuckles up (that is the way it punches), worn from the cuff down.

The drawings are seen from the front (-z, the palm) and have thickness, so the fist is a block with knuckles, a thumb and plates on it.
"""
from _shared import pose
from melee_kit import COLOURS, Weapon  # noqa: F401

# Colours of these only; the shared kit keeps its own.
COLOURS.update({
    "1": (36, 86, 184), "2": (84, 156, 232), "3": (214, 244, 255),
    "4": (120, 84, 20), "5": (228, 176, 52), "6": (255, 232, 140), "7": (255, 251, 224),
})


class Fist(Weapon):
    def plate(self, art, thick, z=8.0, top=0.0, glows=frozenset("tw237"), x=0.0):
        """A drawing across the fist: centred on x, its top at height `top`, its middle at depth z."""
        wide = max(map(len, art.strip("\n").split("\n")))
        self.draw(art, {"*": thick}, (8 + wide / 2 + x, top, z), "front", None, glows)


def wear(weapon, grip, first=(-58, 14, 10), first_scale=0.52, gui_scale=0.9):
    """The poses of something worn on a fist: held at `grip`, knuckles forward."""
    pose(weapon, grip, third_scale=0.85, gui_scale=gui_scale, lift=3.0, first=first, first_scale=first_scale)
