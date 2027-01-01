"""Return Statement: a great axe shaped like the return key's arrow. A broad crescent in front, and behind it the arrow that goes up,
turns and comes back down, all edged in light. python3 art/items/melee/return_statement.py"""
from _shared import GRIP, Weapon, pose

# The head seen from its left: the blade's edge to the left (ahead), the turned arrow to the right (behind).
HEAD = """
.....ww..................
...wwtqhHHHHHHHHHHH......
..wtqqmmmmmmmmmmmmmH.....
.wtqqmmkkkkkkkkkkmmmH....
.wtqmmkkk......kkkmmH....
wtqmmkk..........kmmH....
wtqmkk...........kmmH....
wtqmkk...........kmmH....
wtqmmk........wwwwmmwwww.
wtqmmkk........wtqmmqtw..
.wtqmmkk........wtqqtw...
.wtqqmkk.........wttw....
..wtqqqmk.........ww.....
...wwtttq................
.....wwww................
"""


def return_statement(name, thrown=False):
    w = Weapon(name)
    if thrown:
        # While it is away only the loop of leather that held it is left in the hand.
        w.draw(".LL.\nL..L\nl..l\n.ll.", {"*": 1.6}, (8, 3, 6))
    else:
        w.draw(HEAD, {"w": 0.6, "t": 0.8, "q": 1.4, "H": 2.6, "m": 2, "k": 1.6, "*": 2}, (8, 32, -6))
        # Brass where the head sits on the shaft, and a clay rivet.
        w.draw("gGGg\nbggb\n....\n....\n....\n....\n....\n....\ngGGg\nbggb", {"*": 3.4}, (8, 30, 6))
        w.draw(".CC.\nCOCc\nCCcc\n.cc.", {"*": 4}, (8, 27, 6))
        pole = ["km", "mk", "km", "kk"] * 5 + ["km", "mh", "km"] + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]
        w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "*": 1.8}, (8, 30.5, 7.03))
        w.draw(".tt.\ngwtg\nbggb\n.bb.", {"w": 3, "t": 3, "*": 2.8}, (8, -3, 6))
    return w


def write(w, overrides=None):
    from _shared import CREDIT, held, in_hand
    w.write(held(in_hand((-36, 18, 14), 0.38, 2), ((-12, 0, 0), (0, 5.0, 0.5), 0.85), ((0, 70, -45), (-1.2, -1.2, 0), 0.55)), overrides=overrides, credit=CREDIT)


write(return_statement("return_statement"), [{"predicate": {"custom_model_data": 1}, "model": "killclaude:item/return_statement_thrown"}])
write(return_statement("return_statement_thrown", True))
