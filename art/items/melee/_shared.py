"""What the files here start with: the drawing kit and the poses of melee_models.py."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from melee_kit import Weapon  # noqa: E402
from melee_models import held, in_hand  # noqa: E402

CREDIT = "art/items/melee"

# A grip of leather in one hand's length, for draw(..., {"*": 1.8}, (8, top, 7)).
GRIP = "\n".join(["Ll", "lL", "LL"] * 2 + ["Ll"])


def pose(weapon, grip, third_scale=0.85, gui_scale=0.7, lift=5.0, first=(-38, 18, 14), first_scale=0.5, gui_shift=(0, 0)):
    """The usual poses: grip is the height, in the drawing, where the hand holds it."""
    weapon.write(held(in_hand(first, first_scale, grip), ((-12, 0, 0), (0, lift, 0.5), third_scale), ((0, 70, -45), (gui_shift[0], gui_shift[1], 0), gui_scale)), credit=CREDIT)
