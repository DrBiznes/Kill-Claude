"""Counterweight: a vaulting staff with a great iron weight at its head, banded in brass, a teal bead let into each side.
python3 art/items/melee/counterweight.py"""
from _shared import Weapon, pose


def counterweight():
    w = Weapon("counterweight")
    # The weight: a squared block of iron, two brass bands, lit from the front.
    w.draw("""
..kkkkkkk..
.kHHHHHHhk.
kHHhhhhhhmk
gGGGGGGGggb
bbbbbbbbbbb
kHhhhhhhmmk
kHhhhhhhmmk
kHhhhhhhmmk
kHhhhhhhmmk
gGGGGGGGggb
bbbbbbbbbbb
kmmmmmmmmkk
.kkkkkkkkk.
""", {"g": 8, "G": 8, "b": 8, "k": 6.4, "*": 7.4}, (8, 29, 2.5))
    # The bead, standing out of the middle of the block.
    w.draw(".t.\ntwt\nqtq\n.q.", {"*": 8.6}, (8, 23, 6.5))
    # The ring it is hung by.
    w.draw(".gGg.\ng...g\ng...g\n.bgb.", {"*": 2}, (8, 32, 5.53))
    # Collar, shaft with two teal bands, and the leather.
    w.draw("kHHk\ngGGg\n.bb.", {"g": 3.6, "G": 3.6, "b": 3.6, "*": 3}, (8, 16.03, 6))
    shaft = ["mh"] * 2 + ["tt"] + ["mk", "km"] * 2 + ["Ll", "lL", "LL"] * 4 + ["km", "mk"] * 2 + ["tt"] + ["mh"] * 2
    w.draw("\n".join(shaft), {"t": 2.8, "L": 2.4, "l": 2.4, "*": 2}, (8, 13.03, 7.03))
    # The foot: a brass shoe to plant.
    w.draw("gGGg\nbggb\n.bb.\n.kk.\n.kk.", {"*": 3}, (8, -11, 6.03))
    pose(w, 2, third_scale=0.8, gui_scale=0.58, lift=4.8, first=(-36, 20, 16), first_scale=0.38, gui_shift=(-1.2, -1.2))


counterweight()
