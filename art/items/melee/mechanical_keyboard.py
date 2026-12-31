"""Mechanical Keyboard: a whole keyboard held by one end, every key standing proud of the board, its cable curling below.
python3 art/items/melee/mechanical_keyboard.py"""
from _shared import Weapon, pose

WIDE, TALL = 13, 28


def mechanical_keyboard():
    w = Weapon("mechanical_keyboard")
    board = [["D"] * WIDE for _ in range(TALL)]
    for y in range(TALL):
        board[y][0] = board[y][-1] = "h"
    for x in range(WIDE):
        board[0][x], board[-1][x] = "H", "h"
    board[0][0] = board[0][-1] = board[-1][0] = board[-1][-1] = "."
    w.draw("\n".join("".join(r) for r in board), {"*": 1.6}, (14.5, 32, 8))
    # The keys, each a cap of its own with a shaded foot: letters in cream, a few in clay, the space bar long down one side.
    caps = [["."] * WIDE for _ in range(TALL)]

    def cap(x, y, wide, tall, top, face, foot):
        for j in range(tall):
            for i in range(wide):
                caps[y + j][x + i] = top if j == 0 and i == 0 else foot if j == tall - 1 else face

    for row, y in enumerate(range(2, TALL - 2, 3)):
        for col, x in enumerate((1, 4, 7, 10)):
            if col == 3 and 3 <= row <= 5:
                continue
            accent = (row, col) in ((0, 0), (2, 1), (3, 0), (3, 1), (3, 2)) or (row == 6 and col == 3)
            cap(x, y, 2, 2, *(("O", "C", "c") if accent else ("M", "W", "n")))
    cap(10, 11, 2, 8, "M", "W", "n")
    w.draw("\n".join("".join(r) for r in caps), {"*": 3.4}, (14.5, 32.0, 8))
    # Where the hand holds: the end of the case wrapped in tape, and the cable, kinked, with its plug.
    w.draw("hHHHHHh\n.hHHHh.", {"*": 2.2}, (11.5, 4.03, 8))
    w.draw("\n".join(["Ll", "lL", "LL"] * 2 + ["Ll", "lL"]), {"*": 2}, (9, 2.03, 8.03))
    w.draw("..h\n.h.\nh..\nh..\n.h.\n..h\n..h\n.h.", {"*": 1}, (9.5, -5.97, 8))
    w.draw("aAa\nAGA\n.a.", {"*": 1.6}, (10.5, -13, 8), glows=set())
    pose(w, -1, third_scale=0.65, gui_scale=0.6, lift=4.6, first=(-34, 18, 12), first_scale=0.34, gui_shift=(-1, -1))


mechanical_keyboard()
