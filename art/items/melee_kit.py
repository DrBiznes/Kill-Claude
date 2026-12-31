"""Turns pixel drawings into 3D item models: the look of every melee and thrown weapon (docs/m1b/arsenal.md §3a).

A weapon is one or more drawings, one letter to a pixel and one pixel to a sixteenth of a block, so the texture is
exactly Minecraft's own density. A letter says the colour and how thick the weapon is there. The kit cuts each
drawing into as few boxes as it can, and paints their sides with the pixels at the edge of the drawing.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
# Letter -> colour. Capitals are the lighter ones. A weapon gives the thickness itself.
INK = {"k": (31, 30, 29), "m": (52, 51, 52), "h": (84, 83, 84), "H": (132, 129, 124)}
TEAL = {"q": (16, 140, 134), "t": (31, 212, 192), "w": (184, 255, 243)}
BRASS = {"b": (146, 92, 36), "g": (222, 166, 60), "G": (255, 222, 132)}
LEATHER = {"l": (70, 43, 33), "L": (114, 72, 49)}
CLAY = {"c": (156, 72, 50), "C": (217, 119, 87), "O": (244, 164, 128)}
CREAM = {"n": (164, 156, 142), "N": (214, 208, 194), "W": (246, 243, 234)}
STONE = {"r": (74, 72, 68), "s": (112, 108, 99), "S": (150, 145, 131), "e": (92, 104, 74)}
CHERRY = {"X": (232, 72, 80), "x": (196, 40, 54), "z": (146, 26, 42), "j": (72, 120, 58), "J": (118, 172, 84)}
STEEL = {"a": (148, 160, 174), "A": (212, 222, 232)}
NIGHT = {"f": (9, 11, 16), "d": (20, 23, 32), "D": (46, 53, 68)}
SILVER = {"v": (138, 150, 172), "V": (202, 212, 226), "M": (244, 248, 255)}
HOP = {"y": (31, 138, 60), "Y": (140, 242, 90), "u": (244, 255, 224)}
COLOURS = {**HOP, **CHERRY, **STEEL, **NIGHT, **SILVER, **INK, **TEAL, **BRASS, **LEATHER, **CLAY, **CREAM, **STONE}
GLOWS = set("tw")
# Where a drawing lies: which axis runs right, which runs down, which is its thickness, and their directions.
PLANES = {"side": ((2, 1), (1, -1), 0), "front": ((0, -1), (1, -1), 2), "top": ((0, 1), (2, 1), 1)}
NAMES = {(0, 1): "east", (0, -1): "west", (1, 1): "up", (1, -1): "down", (2, 1): "south", (2, -1): "north"}
# Which way a face's texture runs across and down.
FACE_AXES = {"north": ((0, -1), (1, -1)), "south": ((0, 1), (1, -1)), "east": ((2, -1), (1, -1)), "west": ((2, 1), (1, -1)),
             "up": ((0, 1), (2, 1)), "down": ((0, 1), (2, -1))}


class Weapon:
    def __init__(self, name, size=64):
        self.name, self.size, self.elements = name, size, []
        self.img = Image.new("RGBA", (size, size))
        self.x = self.y = self.row = 0

    def draw(self, art, thick, at, plane="side", turn=None, glows=GLOWS):
        """art: the drawing. thick: letter -> thickness. at: where its top left corner is, and the middle of its thickness.

        side: seen from the weapon's left, forward to the left. front: seen from ahead. top: seen from above, forward up.
        turn: (axis, angle, origin), in steps of 22.5 up to 45, the only ones the game allows.
        """
        rows = art.strip("\n").split("\n")
        w, h = max(map(len, rows)), len(rows)
        rows = [r.ljust(w, ".") for r in rows]
        if self.x + w > self.size:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        ox, oy = self.x, self.y
        assert oy + h <= self.size, f"{self.name}: the texture is full"
        self.x, self.row = ox + w, max(self.row, h)
        cell = {}
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                if c in ". ":
                    continue
                self.img.putpixel((ox + x, oy + y), COLOURS[c] + (255,))
                cell[x, y] = (thick[c] if c in thick else thick["*"], c in glows)
        left = set(cell)
        while left:
            x0, y0 = min(left, key=lambda p: (p[1], p[0]))
            best = None
            x1 = x0
            limit = h
            while (x1, y0) in left and cell[x1, y0] == cell[x0, y0]:  # the biggest box that starts here
                y1 = y0
                while y1 < limit and (x1, y1) in left and cell[x1, y1] == cell[x0, y0]:
                    y1 += 1
                limit = y1
                if best is None or (x1 + 1 - x0) * (y1 - y0) > best[0]:
                    best = ((x1 + 1 - x0) * (y1 - y0), x1 + 1, y1)
                x1 += 1
            _, x1, y1 = best
            left -= {(x, y) for x in range(x0, x1) for y in range(y0, y1)}
            self._box(cell, (x0, y0, x1, y1), (ox, oy), cell[x0, y0], at, plane, turn)

    def ball(self, at, faces, turn=None, glows=GLOWS):
        """A rounded stone: a cube whose faces each stand out by a pixel. faces: the square drawings for front, side and top."""
        n = len(faces[0].split())
        for art, plane in zip(faces, ("front", "side", "top")):
            (ra, rs), (da, ds), _ = PLANES[plane]
            corner = list(at)
            corner[ra] -= rs * n / 2
            corner[da] -= ds * n / 2
            self.draw(art, {"*": n + 2}, corner, plane, turn, glows)

    def _box(self, cell, rect, tile, kind, at, plane, turn):
        (ra, rs), (da, ds), ta = PLANES[plane]
        x0, y0, x1, y1 = rect
        t, glow = kind
        a, b = [0, 0, 0], [0, 0, 0]
        a[ra], b[ra] = sorted((at[ra] + rs * x0, at[ra] + rs * x1))
        a[da], b[da] = sorted((at[da] + ds * y0, at[da] + ds * y1))
        a[ta], b[ta] = at[ta] - t / 2, at[ta] + t / 2
        k = 16 / self.size

        def uv(u0, v0, u1, v1):
            return [round(n * k, 4) for n in (tile[0] + u0, tile[1] + v0, tile[0] + u1, tile[1] + v1)]

        def hidden(cells):
            return all(c in cell and cell[c][0] >= t for c in cells)

        # The side the drawing is seen from, and the other one, mirrored.
        seen = {"side": -1, "front": -1, "top": 1}[plane]
        faces = {NAMES[ta, seen]: {"uv": uv(x0, y0, x1, y1)}, NAMES[ta, -seen]: {"uv": uv(x1, y0, x0, y1)}}
        # The edges take the outermost row of pixels: which way they face, those pixels, and what lies beyond.
        for axis, sign, (u0, v0, u1, v1), beyond in (
                (ra, rs, (x1 - 1, y0, x1, y1), [(x1, y) for y in range(y0, y1)]),
                (ra, -rs, (x0, y0, x0 + 1, y1), [(x0 - 1, y) for y in range(y0, y1)]),
                (da, ds, (x0, y1 - 1, x1, y1), [(x, y1) for x in range(x0, x1)]),
                (da, -ds, (x0, y0, x1, y0 + 1), [(x, y0 - 1) for x in range(x0, x1)])):
            if all(c in cell and cell[c][0] >= t for c in beyond):
                continue  # covered by the weapon itself
            name = NAMES[axis, sign]
            (fu, us), (fv, vs) = FACE_AXES[name]
            face = {}
            if axis == da:  # the pixels run to the right in the drawing
                flip = us != rs if fu == ra else vs != rs
                turned = fu != ra
                if flip:
                    u0, u1 = u1, u0
            else:  # they run down
                flip = vs != ds if fv == da else -us != ds
                turned = fv != da
                if flip:
                    v0, v1 = v1, v0
            face["uv"] = uv(u0, v0, u1, v1)
            if turned:
                face["rotation"] = 90
            faces[name] = face
        for f in faces.values():
            f["texture"] = "#all"
        e = {"from": a, "to": b, "faces": faces}
        if turn:
            e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
        if glow:
            e["shade"] = False
            e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        self.elements.append(e)

    def write(self, display, overrides=None, light="side", credit="art/items/melee_models.py"):
        """light: how it is lit in a slot; "front" for a weapon that shows one flat side there."""
        (ASSETS / f"textures/item/{self.name}.png").parent.mkdir(parents=True, exist_ok=True)
        self.img.save(ASSETS / f"textures/item/{self.name}.png")
        tex = f"killclaude:item/{self.name}"
        for e in self.elements:
            assert all(-16 <= n <= 32 for n in e["from"] + e["to"]), (self.name, e["from"], e["to"])
        model = {"credit": credit, "gui_light": light, "textures": {"all": tex, "particle": tex}, "elements": self.elements, "display": display}
        if overrides:
            model["overrides"] = overrides
        (ASSETS / f"models/item/{self.name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")
        print(self.name, len(self.elements), "boxes")
