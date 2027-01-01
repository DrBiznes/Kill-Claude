"""Five Nines: a war banner on a glaive. A broad blade with a storm's edge, a gold crossbar, and a blue standard that hangs from it
with five nines in white. python3 art/items/melee/five_nines.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS  # _shared has put art/items on the path

# The banner's blues: cloth in shade, cloth, and the light on the edge of the blade.
COLOURS.update({"u": (30, 66, 150), "U": (52, 112, 214), "i": (160, 228, 255)})


def five_nines():
    w = Weapon("five_nines")
    # The blade: a long head swept back, its front edge alight, a fang behind.
    w.draw("""
..i.......
..iw......
.iwAk.....
.iwAAk....
iwAAakk...
iwAaakuk..
iwAaakUuk.
iwAaakUUuk
iwAaakUukk
iwAAakuk..
.iwAakk.k.
.iwAakk.Uk
..iAak...k
..kmmk....
""", {"i": 0.7, "w": 0.9, "A": 1.4, "a": 1.8, "u": 1.6, "U": 1.6, "*": 2.2}, (8, 32, 2), glows=set("twi"))
    # The crossbar the cloth hangs from, gold, with a knob at its end.
    w.draw("""
gGGGGGGGGGGGGGgg.
bbbbbbbbbbbbbbbGg
...............b.
""", {"*": 2.8}, (8, 18.03, 5.5))
    # The cloth: white hem, five nines (as a die shows five), a swallow's tail.
    w.draw("""
WWWWWWWWWWWWW
WUUUUUUUUUUUW
WWWWUUUUUWWWW
WWUWUUUUUWUWW
WWWWUUUUUWWWW
WUUWUWWWUUUWW
WWWWUWUWUWWWW
WUUUUWWWUUUUW
WUUUUUUWUUUUW
WWWWUWWWUWWWW
WWUWUUUUUWUWW
WWWWUUUUUWWWW
WUUWUUUUUUUWW
WuWWuuuuuWWuW
ttttttttttttt
uuuuuu.uuuuuu
uuuu.....uuuu
uu.........uu
""", {"*": 0.9}, (8, 15.02, 9.02), glows=set("twi"))
    # The socket, the long pole with its grip, and a spiked foot.
    w.draw("gGGg\nbggb\n.kk.\n.gg.", {"g": 3.4, "G": 3.4, "b": 3.4, "*": 3}, (8, 18.06, 6))
    pole = ["km", "mk"] * 4 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk"] + ["gG", "bb"] + ["kH", "kh", "Hk"]
    w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "*": 1.8}, (8, 14.03, 7.04))
    pose(w, -5, third_scale=0.8, gui_scale=0.5, lift=6.0, first=(-36, 16, 18), first_scale=0.215, gui_shift=(-1.6, -0.8))


five_nines()
