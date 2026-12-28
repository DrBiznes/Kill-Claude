"""The page rooms of The Fine Print as a model: is a room solvable, and what is its shortest solution?

    python3 docs/layers/fine_print/page_rooms.py          every room below
    python3 docs/layers/fine_print/page_rooms.py 1 5      only these

A room is a list of openings, one for each number of turned leaves. An opening is six rows "left|right" of six cells each,
as you see it with your back to the way in: the crease is in the middle, the rims are outside.
C crate, o plate, # wall.

The rules (README, section 4c):
- The crease is a wall. You walk on one page, and on the rim outside it.
- You push a crate one cell, from the page or from the rim. Nobody pulls.
- Red on the right turns a leaf forward, red on the left turns one back. This model pulls only from a rim or while riding.
  In the game red is everywhere, also in the air: checked for rooms 1, 3 and 5, and no solution gets shorter.
- What lies on the leaf lands at the mirrored cell on the other side. So do you, if you stand on it. On the rim you stay.
- A leaf doesn't turn if a crate would land on a wall. You can't ride from a cell whose mirrored cell is a wall.
- What the leaf comes down on is pressed, stays in the book, and still weighs on its plate.
- The door opens while every plate has a crate. It is on one of the two rims.
"""
import sys
from collections import deque

ROOMS = {
    "1": ("right", """
......|...... ......|...... ....#.|...... .##.#.|...... ....#.|.....C ......|...###
......|...... ......|...... .o....|....## ......|...... ..##..|...... ......|......"""),
    "3": ("right", """
###...|...... ......|...... ......|...... ......|..C.#. ..#...|#####. ..#...|....#.
......|...... ......|...### ##....|...... ......|...... .####.|...... ..o...|......"""),
    "5": ("left", """
#.....|...... #..C..|...... ###..o|....#o #.....|....## ......|..C.#. ......|..#.#.
......|...... ......|...... ......|...... ..####|...... ...#..|###... ...#..|......"""),
    "spare_a": ("left", """
......|...#.o ......|...#.. ......|...#.. ......|...... ......|....C. ....#.|....##
......|...... ##....|...... ......|#..... ......|#..... ......|...... ......|......"""),
    "spare_b": ("left", """
......|....#o .o..C.|....#. ......|..C.#. ......|....#. .....#|...... .....#|####..
..###.|...... ####..|...... ......|.....# ......|..#..# ......|..#..# ......|..#..."""),
    "two_leaves": ("left", """
......|#..... ......|#..... ...#..|...... ...#..|..C##. ......|...... ....##|......
###...|...... #.....|...... #.....|..#... #.....|..#... #..o..|....## #.....|......
......|....#. ......|#...#. ......|#..... ......|...... ....#.|....#. ....#.|....#."""),
}
SIZE = 6
LEFT, RIGHT = 0, 1


def read(text):
    walls, crates, plates = set(), set(), set()
    openings = [line.split() for line in text.strip().splitlines()]
    for turned, rows in enumerate(openings):
        assert len(rows) == SIZE, "an opening has six rows"
        for row, both in enumerate(rows):
            left, right = both.split("|")
            for side, cells in ((LEFT, left[::-1]), (RIGHT, right)):  # Column 0 is at the crease.
                for column, sign in enumerate(cells):
                    spot = (2 * turned + side, column, row)
                    {"#": walls, "C": crates, "o": plates}.get(sign, set()).add(spot)
    return len(openings) - 1, walls, crates, plates


def walk(page, start, walls, crates):
    """Everywhere on this page and its rim you can get to. The rim is column SIZE."""
    seen, todo = {start}, [start]
    while todo:
        column, row = todo.pop()
        for c, r in ((column + 1, row), (column - 1, row), (column, row + 1), (column, row - 1)):
            if not (0 <= c <= SIZE and 0 <= r < SIZE) or (c, r) in seen:
                continue
            if (page, c, r) in walls or (page, c, r) in crates:
                continue
            seen.add((c, r))
            todo.append((c, r))
    return seen


def solve(door, text):
    leaves, walls, crates, plates = read(text)
    first = (0, RIGHT, frozenset(crates), (SIZE, 0))
    came = {}

    def settle(turned, side, things, at):
        return turned, side, things, min(walk(2 * turned + side, at, walls, things))

    first = settle(*first)
    came[first] = None
    todo = deque([first])
    while todo:
        state = todo.popleft()
        turned, side, things, at = state
        page = 2 * turned + side
        here = walk(page, at, walls, things)
        rim = (SIZE, 0) in here
        if rim and side == (RIGHT if door == "right" else LEFT) and plates <= things:
            steps = []
            while came[state]:
                state, step = came[state]
                steps.append(step)
            return steps[::-1], len(came)

        def reach(new, step):
            if new not in came:
                came[new] = (state, step)
                todo.append(new)

        for thing in things:
            if thing[0] != page:
                continue
            _, c, r = thing
            for dc, dr in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                to = (page, c + dc, r + dr)
                if (c - dc, r - dr) not in here or not (0 <= to[1] < SIZE and 0 <= to[2] < SIZE) or to in walls or to in things:
                    continue
                reach(settle(turned, side, things - {thing} | {to}, (c, r)), f"push ({c},{r}) to ({to[1]},{to[2]})")
        then = turned + (1 if side == RIGHT else -1)
        if not rim or not 0 <= then <= leaves:
            continue
        lands = 2 * then + 1 - side
        thrown = {t for t in things if t[0] == page}
        landed = {(lands, c, r) for _, c, r in thrown}
        if landed & walls:
            continue
        after = frozenset(things - thrown | landed)
        # On the rim you stay on your side, and the next page lies beside you.
        reach(settle(then, side, after, (SIZE, 0)), "TURN, stay on the rim")
        for c, r in here:
            if c < SIZE and (lands, c, r) not in walls:
                reach(settle(then, 1 - side, after, (c, r)), "RIDE the page")
    return None, len(came)


def main():
    failed = False
    for name in sys.argv[1:] or ROOMS:
        door, text = ROOMS[name]
        steps, states = solve(door, text)
        if steps is None:
            failed = True
            print(f"room {name}: NO SOLUTION, {states} positions\n")
            continue
        turns = sum(not s.startswith("push") for s in steps)
        print(f"room {name}: door {door}, {turns} turns and {len(steps) - turns} pushes, {states} positions")
        print("   " + "; ".join(steps) + "\n")
    sys.exit(failed)


if __name__ == "__main__":
    main()
