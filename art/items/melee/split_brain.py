"""Split Brain: a great dagger forked in two, one tine lit teal and one rose, a crooked gap between them, an eye of both at the guard. python3 art/items/melee/split_brain.py"""
from _shared import GRIP, Weapon, pose
from melee_kit import COLOURS

# The other half's light: rose, dark to pale.
COLOURS.update({"u": (125, 13, 70), "p": (255, 92, 166), "P": (255, 230, 242)})
GLOW = set("twpP")


def split_brain():
    w = Weapon("split_brain", size=128)
    # The front tine (teal) and the back one (rose) part like the two halves of a brain, their outer edges in lobes.
    w.draw("""
...w...........
...wt..........
..wtqd.......P.
..wtqdD.....pP.
.wtqddD....upP.
..wtqdD...Dupp.
..wtqddf..DdupP
.wtqdfdD...fdupP
.wtqddDf..Ddupp.
..wtqdDD.fDdup..
..wtqdf..DddupP.
.wtqddfD.fDduppP
.wtqdfdD..Ddup..
..wtqddf.Dfdup..
..wtqdDf.DddupP.
.wtqddD.fDfddupP
.wtqdfD.Dddupp..
..wtqddfDfdup...
..wtqdDfddup....
...wtqddfdupP...
..wtqqddddppupP.
..ktqqdmddppuk..
...ktqdmddpuk...
....kqqmmuuk....
""", {"w": 0.6, "t": 0.8, "P": 0.6, "p": 0.8, "q": 1.4, "u": 1.4, "d": 1.8, "D": 2.2, "f": 2.4, "m": 2.6, "*": 2}, (8, 31.03, 1), glows=GLOW)
    # Guard: two curled lobes of black steel with brass seams.
    w.draw("""
.dDd.......dDd.
dDfDd.....dDfDd
Df.gGg...gGg.fD
dd..bgGGGgb..dd
.....bbbbb.....
""", {"g": 3.4, "G": 3.4, "b": 3.2, "*": 2.6}, (8, 9.03, 1))
    # The eye: half of it sees teal, half rose.
    w.draw(".ggg.\ngtwPg\ngqwpg\n.ggg.", {"*": 4.6}, (8, 9.5, 6), glows=GLOW)
    w.draw(GRIP, {"*": 1.9}, (8, 4, 7))
    w.draw(".gGg.\ntbGbp\nqtbpu\n.q.u.", {"t": 1.6, "q": 1.6, "p": 1.6, "u": 1.6, "*": 3}, (8, -3, 5.5), glows=GLOW)
    pose(w, 1, third_scale=0.9, gui_scale=0.58, lift=5.0, first_scale=0.46, gui_shift=(-0.6, -0.6))


split_brain()
