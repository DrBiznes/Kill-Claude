"""The rooms of The Magic Lantern as a model: is a room solvable, and what is its shortest solution?

    python3 docs/layers/fine_print/lantern_rooms.py          every room below
    python3 docs/layers/fine_print/lantern_rooms.py 3        only this one

You look at the screen from the front. x goes right from 0, y goes up from the floor at 0, one cell is one block.
A card has a pin on the screen and a few cells round it. At size s each of its cells is an s by s square, and its distance
from the pin is s times as far. A place is where your feet are.

The rules (README, section 4b):
- Shadows (letters) and ledges (#) are solid. You are 2 high and jump up 2. Across it is 5 with basic movement.
  Each room is also solved for 16 across, for people with fast items: height and walls must hold it together, not gaps.
- A handle moves its card one stop, up or down, of the sizes 1, 2, 4. It has a second's warning, so you may be anywhere
  within RUN across and 3 up or down of the handle.
- A handle is pressed from the cell in front of it. One with a list of places is in the screen beside a shadow, where the
  shadow never covers it, and is pressed from those places: the floor, and on top of the shadow at its sizes. The way
  printed for rooms 1, 3 and 5 makes every move from such a place: no run inside the warning is needed.
- A plate under a shadow can't be pressed until the shadow has gone.
- Who is where a shadow comes is set on top of it. Who loses the ground falls to the next one, unhurt.
"""
import sys
from collections import deque

WIDTH, HEIGHT = 26, 16
SIZES = (1, 2, 4)
UP, RUN = 2, 6
CALM, FAST = 5, 16  # How far across: a plain double jump, and the most that speed from items gives (ROOM_KIT, LevelChecks.skips).


def ledge(x0, x1, y0, y1=None):
    return {(x, y) for x in range(x0, x1 + 1) for y in range(y0, (y0 if y1 is None else y1) + 1)}


# cards: name -> (pin, cells, first stop). handles: (x, y, card) or (x, y, card, places to press it from).
# exit: where the door's sill is; the wall under it is added.
ROOMS = {
    "1": dict(cards={"a": ((7, 0), ((0, 1), (1, 1), (2, 1)), 2)},
              handles=[(5, 1, "a", [(5, 0), (7, 2), (7, 4)])],
              ledges=ledge(21, 21, 7, 9) | ledge(19, 20, 7), door=6),
    "3": dict(cards={"a": ((16, 0), ((0, 1), (1, 1)), 2), "b": ((10, 0), ((0, 2), (1, 2)), 2)},
              handles=[(7, 1, "a", [(7, 0), (10, 3)]), (8, 1, "b", [(8, 0), (10, 3), (10, 6)])],
              ledges=ledge(17, 17, 6, 9), door=9),
    "5": dict(cards={"a": ((14, 0), ((0, 1), (1, 1), (0, 2)), 2), "b": ((11, 2), ((0, 1), (0, 2)), 1)},
              handles=[(8, 1, "b", [(8, 0)]), (12, 3, "a", [(12, 3), (13, 3), (14, 3), (14, 6)]), (20, 1, "a", [(20, 0)])],
              ledges=ledge(16, 16, 7, 10) | ledge(12, 13, 2), door=9),
    "spare": dict(cards={"a": ((20, 0), ((0, 1), (1, 1), (2, 1)), 0), "b": ((14, 1), ((0, 1), (1, 2)), 2)},
                  handles=[(10, 0, "a"), (17, 7, "a"), (21, 0, "b")],
                  ledges=ledge(21, 21, 4, 7) | ledge(17, 18, 6) | ledge(15, 16, 2), door=7),
}


def shadow(card, stop):
    (px, py), cells, _ = card
    s = SIZES[stop]
    return {(px + cx * s + i, py + cy * s + j) for cx, cy in cells for i in range(s) for j in range(s)}


def stands(solid, x, y):
    return (0 <= x < WIDTH and 0 <= y < HEIGHT - 1 and (x, y) not in solid and (x, y + 1) not in solid
            and (y == 0 or (x, y - 1) in solid))


def settle(solid, x, y):
    while (x, y) in solid or (x, y + 1) in solid:
        y += 1
    while y > 0 and (x, y - 1) not in solid:
        y -= 1
    return (x, y) if y < HEIGHT - 1 else None


def jumps(solid, x, y, nx, ny, across):
    """Up at the near end, across at the top, down at the far end, with air for a body all the way."""
    dx = abs(nx - x)
    if ny - y > UP or dx + max(0, ny - y) > across + 1:
        return False
    top = max(y, ny) + (dx > 1)
    if top >= HEIGHT - 1:  # The room has a ceiling.
        return False
    side = 1 if nx > x else -1
    path = [(x, h) for h in range(y, top + 1)] + [(x + side * i, top) for i in range(1, dx + 1)]
    return all(p not in solid and (p[0], p[1] + 1) not in solid for p in path) and all((nx, h) not in solid for h in range(ny, top + 1))


def walk(solid, start, across):
    seen, todo = {start}, [start]
    while todo:
        x, y = todo.pop()
        for nx in range(max(0, x - across), min(WIDTH, x + across + 1)):
            if nx == x:
                continue
            for ny in range(0, min(HEIGHT - 1, y + UP + 1)):
                if (nx, ny) not in seen and stands(solid, nx, ny) and jumps(solid, x, y, nx, ny, across):
                    seen.add((nx, ny))
                    todo.append((nx, ny))
    return seen


def solve(room, across=CALM):
    names = sorted(room["cards"])
    fixed = room["ledges"] | ledge(WIDTH - 1, WIDTH - 1, 0, room["door"] - 1)
    door = (WIDTH - 1, room["door"])

    def solid(stops):
        return fixed.union(*(shadow(room["cards"][n], s) for n, s in zip(names, stops)))

    came, todo = {}, deque()

    def reach(stops, place, before, step):
        if place is None:
            return
        here = walk(solid(stops), place, across)
        key = stops, frozenset(here)  # Not one place of it: from a ledge you can get down, but not back up.
        if key not in came:
            came[key] = before, step
            todo.append((key, here))

    first = tuple(room["cards"][n][2] for n in names)
    reach(first, settle(solid(first), 0, 0), None, None)
    while todo:
        key, here = todo.popleft()
        if door in here:
            steps = []
            while came[key][0]:
                key, step = came[key]
                steps.append(step)
            return steps[::-1], len(came)
        for x, y, name, *beside in room["handles"]:
            at = [p for p in (beside[0] if beside else [(x, y)]) if p in here]
            if not at:
                continue
            i = names.index(name)
            for stop in (key[0][i] - 1, key[0][i] + 1):
                # The plate for bigger is over the one for smaller. One that is under a shadow can't be pressed.
                if not 0 <= stop < len(SIZES) or (x, y + (stop > key[0][i])) in solid(key[0]):
                    continue
                stops = key[0][:i] + (stop,) + key[0][i + 1:]
                after = solid(stops)
                # At the handle first: a solution that needs no run is the one to print.
                for px, py in at + sorted(p for p in here if abs(p[0] - x) <= RUN and abs(p[1] - y) <= 3):
                    reach(stops, settle(after, px, py), key, f"{name} to x{SIZES[stop]} from the handle at ({x},{y}), be at ({px},{py})")
    return None, len(came)


def draw(room):
    fixed = room["ledges"] | ledge(WIDTH - 1, WIDTH - 1, 0, room["door"] - 1)
    for y in range(12, -1, -1):
        row = ""
        for x in range(WIDTH):
            sign = "."
            for name, card in room["cards"].items():
                if (x, y) in shadow(card, card[2]):
                    sign = name
            if (x, y) in fixed:
                sign = "#"
            for hx, hy, *_ in room["handles"]:
                if (hx, hy) == (x, y):
                    sign = "!"
            row += "E" if (x, y) == (WIDTH - 1, room["door"]) else sign
        print("   " + row)


def main():
    failed = False
    for name in sys.argv[1:] or ROOMS:
        steps, states = solve(ROOMS[name])
        fast = solve(ROOMS[name], FAST)[0]
        print(f"room {name}: " + (f"{len(steps)} moves, {len(fast)} for fast people, {states} positions" if steps else "NO SOLUTION"))
        draw(ROOMS[name])
        for step in steps or ():
            print("   " + step)
        failed |= steps is None
        print()
    sys.exit(failed)


if __name__ == "__main__":
    main()
