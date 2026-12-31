"""God Object: a gauntlet of white gold with an eye in it, spires over the knuckles, a broad winged cuff and a ring of light that stands
behind the wrist. python3 art/items/melee/god_object.py"""
from _fist import Fist, wear


def build():
    w = Fist("god_object")
    # The hand: white gold with an eye on the palm and on the back.
    w.plate("""
7776666677
6665555566
5555555555
4555555554
5555555554
4555555544
4444444444
""", 7.6, top=14)
    for z in (3.9, 12.1):
        w.plate("""
..4444..
.477774.
47711774
47711774
.477774.
..4444..
""", 0.9, z=z, top=13.54)
    # Knuckles, and a spire out of each: the middle ones longest.
    w.plate("""
77.77.77.77
66466466466
55455455455
""", 7.2, z=8.1, top=17)
    w.plate("""
.....7.....
.....7.....
...7.6.....
...7.6.7...
...6.5.7...
.7.6.5.6...
.6.5.5.6.7.
.6.5.4.5.6.
.5.4.4.4.5.
""", 2.4, z=8.04, top=25.8)
    # The ring behind the hand, broken into pieces of light.
    w.plate("""
.......7777777.......
....777.......777....
..77.............77..
.7.................7.
7...................7
7...................7
.....................
7...................7
7...................7
.6.................6.
..66.............66..
....66.........66....
""", 1.0, z=13.6, top=18.5)
    # Cuff: a band, the wings of it, and the lower rim.
    w.plate("""
6777777776
5666666665
4444444444
""", 7.0, z=8.02, top=7)
    w.plate("""
7.................7
67...............76
567.............765
4567...........7654
.4566666666666654.
..45555577555554..
...455517715554...
....4455115544....
.....44444444.....
""", 3.0, z=8.05, top=5.5)
    w.plate("""
66666666
55555555
44444444
""", 7.8, z=8.07, top=1.5)
    wear(w, 9, first_scale=0.36, gui_scale=0.62)


build()
