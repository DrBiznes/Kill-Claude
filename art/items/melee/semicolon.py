"""Semicolon: a short knife, its blade the comma and a clay dot above the guard. python3 art/items/melee/semicolon.py"""
from _shared import GRIP, Weapon, pose


def semicolon():
    w = Weapon("semicolon")
    w.draw("""
....AA
...AAa
..AAaa
..AAaa
.AAaaa
.AAaaa
.AAaaa
.AAaah
..Aaah
..Aaah
..Aahh
.AAah.
.Aah..
""", {"A": 0.8, "*": 1.6}, (8, 18, 5))
    # The guard, the dot that stands out on both sides, and the grip.
    w.draw("kmmmmmk\n.kkkkk.", {"*": 3}, (8, 5.03, 4.5))
    w.draw(".CC.\nCOCc\nCCcc\n.cc.", {"*": 3.6}, (8, 8.5, 6))
    w.draw(GRIP, {"*": 1.8}, (8, 3, 7))
    w.draw("gG\nbb", {"*": 2.6}, (8, -4, 7))
    pose(w, -1, third_scale=0.85, gui_scale=1.0, lift=4.6)


semicolon()
