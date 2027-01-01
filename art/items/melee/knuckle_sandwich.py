"""Knuckle Sandwich: a fist in cream cloth wraps with a brass bar over the knuckles. python3 art/items/melee/knuckle_sandwich.py"""
from _fist import Fist, wear


def build():
    w = Fist("knuckle_sandwich")
    # The hand, wrapped: bands of cloth that cross.
    w.plate("""
WWNWWNWWN
NNNNNNNNN
WWWWnnWWW
NNNnnNNNN
WWnnWWWWW
NnnNNNNNN
nnWWWWWWn
""", 6.6, top=13)
    # Four knuckles, apart by a dark line.
    w.plate("""
WW.WW.WW.WW
NNkNNkNNkNN
""", 6.0, z=8.1, top=14.5)
    # The brass bar over them.
    w.plate("""
.GG.GG.GG.GG.
gGGgGGgGGgGGg
bbbbbbbbbbbbb
""", 2.2, z=4.6, top=14.02)
    # Thumb folded across the front.
    w.plate("""
NWWWWN.
nNNNNNn
.nnnnn.
""", 2.4, z=4.4, top=10, x=0.5)
    # The wrist, the strap and the loose end of cloth.
    w.plate("""
NNNNNNN
nWWWWWn
""", 5.6, top=6)
    w.plate("""
LLLLLLLLL
lllbgblll
LLLLLLLLL
""", 6.4, z=8.03, top=4.03)
    w.plate("""
NWWWWWN
WNNNNNW
.nNNNn.
""", 5.4, top=1)
    w.plate("""
WN
.W
.WN
..n
""", 0.8, z=11.6, top=3, x=4.2)
    wear(w, 7)


build()
