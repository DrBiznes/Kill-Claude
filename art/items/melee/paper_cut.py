"""Paper Cut: a long razor folded from white paper, red along its edge and dripping, a red ribbon at its foot. python3 art/items/melee/paper_cut.py"""
from _shared import Weapon, pose


def paper_cut():
    w = Weapon("paper_cut")
    # The sheet: a dog-eared tip, creases that run across it, and the edge in front soaked red.
    w.draw("""
XX.......
XxWW.....
XxWWNn...
XxWWNNn..
XxWWWnnn.
.XxWWWNn.
.XxWWNNn.
.XxWNNWn.
.XxNNWWn.
.XxnWWWn.
.XxWWWNn.
XxzWWNNn.
XxzWNNWn.
.XxNNWWn.
.XxnWWWn.
.XxWWWNn.
..XxWNNn.
..XxNNWn.
..XxnWWn.
XxzXxWNn.
.z.XxNnn.
....Xxnz.
""", {"X": 0.6, "x": 0.9, "z": 0.9, "W": 1.4, "N": 1.6, "n": 1.2, "*": 1.4}, (8, 30, 3))
    # Drops that have left the edge.
    w.draw("X\n.\n.\n.\n.\n.\nx\nz\n.\n.\n.\n.\n.\n.\n.\n.\n.\nX\nx\nz", {"*": 1.2}, (8, 27, 1))
    # A guard of red wax, a grip wound in black and red, and the ribbon.
    w.draw("X.......\nxXXXXXXx\n.zzzzzzz\n.......z", {"*": 3.2}, (8, 8.03, 3.5))
    w.draw(".GG.\nGXxG\n.gg.", {"*": 4}, (8, 8.5, 6))
    w.draw("\n".join(["mX", "Xm", "xm"] * 2 + ["mX", "bb"]), {"*": 1.9}, (8, 4, 7))
    w.draw("gGg\n.bX\n..x\n.Xx\n.x.\nXz.\nx..", {"g": 2.6, "G": 2.6, "b": 2.6, "*": 0.9}, (8, -3, 7))
    pose(w, 0, third_scale=0.85, gui_scale=0.68, lift=4.8, gui_shift=(-0.4, -0.4))


paper_cut()
