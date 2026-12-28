"""The torpedo of The Cache's tubes: four block models in a row, tail to nose, and its screw (docs/ROOM_KIT.md §4l).

    python art/physics/torpedo.py

Run from the repo root; needs Pillow. Edit here and re-run, never the output. It is drawn along z, in pixels: the tail is at 0, the nose at 64, and the middle
of the hull at x 8, y 8. Every box goes into the block that its middle lies in. The saddle is Tube.SADDLE over the middle.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
SIZE = 64
MID = 8
# Material -> (its tile, base, light, dark). A tile is 16 pixels wide; along the torpedo runs downwards.
IRON, BRASS, COPPER = ((70, 85, 94), (96, 113, 122), (44, 55, 62)), ((176, 138, 69), (224, 188, 104), (120, 88, 40)), ((184, 104, 78), (220, 142, 108), (128, 68, 52))
LEATHER, GREEN = ((112, 70, 48), (142, 94, 66), (72, 44, 34)), ((92, 146, 128), (92, 146, 128), (92, 146, 128))
TILES = {"iron": (0, 0), "brass": (1, 0), "copper": (2, 0), "leather": (3, 0), "band": (0, 1), "glass": (1, 1), "dial": (2, 1), "dark": (3, 1)}


def texture():
    img = Image.new("RGBA", (SIZE, SIZE))

    def fill(name, paint):
        tx, ty = TILES[name]
        for y in range(16):
            for x in range(16):
                img.putpixel((tx * 16 + x, ty * 16 + y), tuple(paint(x, y)) + (255,))

    def worn(tones, x, y):
        """A plate with a lit side, a shadow on the other, and a few scratches."""
        base, light, dark = tones
        n = (x * 7 + y * 13 + x * y * 3) % 23
        return light if x % 6 == 0 and n > 3 else dark if x % 6 == 5 or n == 1 else light if n == 2 else base

    # Rivets in pairs along both ends of a hull plate.
    fill("iron", lambda x, y: IRON[1] if y in (1, 10) and x % 6 in (1, 4) else IRON[2] if y in (0, 2, 11) and x % 6 in (1, 4) or y == 11 else worn(IRON, x, y))
    fill("brass", lambda x, y: worn(BRASS, x, y))
    fill("copper", lambda x, y: GREEN[0] if (x * 5 + y * 11 + x * y) % 19 == 0 else worn(COPPER, x, y))
    fill("leather", lambda x, y: LEATHER[2] if y % 4 == 3 else LEATHER[1] if (x + y * 3) % 7 == 0 else LEATHER[0])
    # A brass hoop: a rivet in the middle of each of its sides.
    fill("band", lambda x, y: BRASS[1] if y % 4 == 0 or y % 4 == 1 and x % 6 in (2, 3) else BRASS[2] if y % 4 == 3 or x % 6 in (1, 4) and y % 4 == 1 else BRASS[0])
    fill("glass", lambda x, y: (255, 246, 206) if x in (0, 1) and y in (0, 1) else (255, 206, 104) if x < 3 and y < 3 else (240, 164, 56))
    dial = ["bbbbb", "bwwkb", "bwkwb", "bwrwb", "bbbbb"]
    look = {"b": BRASS[0], "w": (240, 232, 210), "k": (40, 34, 30), "r": (190, 60, 44)}
    fill("dial", lambda x, y: look[dial[y][x]] if x < 5 and y < 5 else BRASS[0])
    fill("dark", lambda x, y: (52, 46, 44) if (x + y) % 3 else (38, 34, 33))
    out = ASSETS / "textures/block/torpedo.png"
    img.save(out)


class Torpedo:
    def __init__(self):
        self.parts = {}

    def box(self, x, y, z, w, h, d, mat, turn=None, faces="nsewud", part=None, glow=False, v0=0):
        """From its lowest corner. turn: (axis, angle) about the middle of the hull, or (axis, angle, origin)."""
        at = int((z + d / 2) // 16) if part is None else part
        z -= at * 16 if part is None else 0
        tx, ty = (n * 16 for n in TILES[mat])
        k = 16 / SIZE
        e = {"from": [x, y, z], "to": [x + w, y + h, z + d], "faces": {}}
        for f, name in zip("nsewud", ("north", "south", "east", "west", "up", "down")):
            if f not in faces:
                continue
            across, along = {"n": (w, h), "s": (w, h), "u": (w, d), "d": (w, d), "e": (h, d), "w": (h, d)}[f]
            across, along = min(16, across), min(16 - v0, along)
            face = {"uv": [round(n * k, 4) for n in (tx, ty + v0, tx + across, ty + v0 + along)], "texture": "#all"}
            if f in "ew":
                face["rotation"] = 90 if f == "e" else 270
            e["faces"][name] = face
        for corner in ("from", "to"):
            e[corner] = [round(n, 3) for n in e[corner]]
            assert all(-16 <= n <= 32 for n in e[corner]), e
        if turn:
            axis, angle, *origin = turn
            e["rotation"] = {"axis": axis, "angle": angle, "origin": origin[0] if origin else [MID, MID, 8]}
        if glow:
            e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            e["shade"] = False
        self.parts.setdefault(at, []).append(e)

    def drum(self, z0, z1, wide, mat, caps="ns", v0=0):
        """An eight-sided piece of the hull: four boxes through each other, whose ends never lie in one plane."""
        side = wide * 0.41421
        for i, (w, h, turn, faces) in enumerate(((wide, side, None, "ew"), (side, wide, None, "ud"), (wide, side, ("z", 45), "ew"), (side, wide, ("z", 45), "ud"))):
            cut = 0.03 * i
            self.box(MID - w / 2, MID - h / 2, z0 + cut, w, h, z1 - z0 - 2 * cut, mat, turn, faces + caps, v0=v0)

    def write(self):
        for part, elements in self.parts.items():
            model = {"credit": "art/physics/torpedo.py", "ambientocclusion": False, "textures": {"all": "killclaude:block/torpedo", "particle": "killclaude:block/torpedo"}, "elements": elements}
            (ASSETS / f"models/block/torpedo_{part}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")
            print(part, len(elements), "boxes")
        (ASSETS / "blockstates/torpedo.json").write_text(json.dumps({"variants": {f"part={p}": {"model": f"killclaude:block/torpedo_{p}"} for p in sorted(self.parts)}}, indent=2) + "\n")


def hull(t):
    # Stern, body and head. The hoops stand out by half a pixel and hide the joints of the plates.
    t.drum(2, 5, 4, "brass")
    t.drum(5, 9, 7, "iron", v0=3)
    t.drum(9, 13, 10, "iron", v0=3)
    t.drum(13, 16, 12, "iron", v0=3)
    t.drum(16, 18, 13, "band")
    t.drum(18, 30, 12, "iron", caps="")
    t.drum(30, 32, 13, "band")
    t.drum(32, 46, 12, "iron", caps="")
    t.drum(46, 48, 13, "band")
    t.drum(48, 53, 12, "copper", caps="s")
    t.drum(53, 57, 10, "copper", caps="s", v0=5)
    t.drum(57, 60, 7, "copper", caps="s", v0=9)
    t.drum(60, 62, 4, "brass", caps="s")
    t.box(7, 7, 62, 2, 2, 2, "brass", ("z", 45))
    # Four fins, and the ring round them that keeps the screw from biting.
    for w, h in ((14, 1), (1, 14)):
        t.box(MID - w / 2, MID - h / 2, 5.5, w, h, 6, "brass")
    t.box(2.4, 7.55, 11.5, 11.2, 0.9, 2.5, "brass")
    t.box(7.55, 2.4, 11.5, 0.9, 11.2, 2.5, "brass")
    for turn in (None, ("z", 45)):
        cut = 0.02 if turn else 0
        for s in (-1, 1):
            t.box(MID - 3.3, MID + s * 7.5 - 0.5, 4.5 + cut, 6.6, 1, 4 - 2 * cut, "band", turn)
            t.box(MID + s * 7.5 - 0.5, MID - 3.3, 4.5 + cut, 1, 6.6, 4 - 2 * cut, "band", turn)


def fittings(t):
    # The saddle: its top is 0.45 blocks over the middle.
    t.box(4.6, 13.9, 26, 6.8, 1.3, 12, "leather")
    t.box(5.2, 14, 23.5, 5.6, 2.6, 2.5, "leather")
    t.box(4.2, 13.4, 28.6, 7.6, 1.1, 1.4, "brass")
    t.box(4.2, 13.4, 34.6, 7.6, 1.1, 1.4, "brass")
    # Handlebars, with a gauge that the rider reads.
    t.box(7.2, 13.8, 43, 1.6, 4.6, 1.6, "brass")
    t.box(2.5, 18, 43.2, 11, 1.2, 1.2, "brass")
    for x in (1, 12.5):
        t.box(x, 17.8, 43, 2.5, 1.6, 1.6, "dark")
    t.box(5.5, 18.6, 43.6, 5, 5, 1.4, "brass", ("x", 22.5, [8, 18.6, 12]), faces="sewud")
    t.box(5.5, 18.6, 43.5, 5, 5, 0.1, "dial", ("x", 22.5, [8, 18.6, 12]), faces="n", glow=True)
    # Where the feet go.
    t.box(-1, 5.4, 40, 18, 1.2, 1.4, "brass")
    for x in (-1.4, 15.4):
        t.box(x, 5.1, 39.7, 2, 1.8, 2, "dark")
    # A pipe on either side of the keel.
    for s in (-1, 1):
        t.box(MID + s * 6.4 - 0.7, 7.3, 18.5, 1.4, 1.4, 12, "copper", ("z", 45 * s))
        t.box(MID + s * 6.4 - 0.7, 7.3, 31.5, 1.4, 1.4, 14, "copper", ("z", 45 * s))
    # Two lamps for eyes.
    for s in (-1, 1):
        x = MID + s * 6.3
        t.box(x - 0.8, 5.4, 48.6, 1.6, 5.2, 5.2, "brass", ("z", 45 * s))
        t.box(x - 1.1, 6.4, 49.6, 2.2, 3.2, 3.2, "glass", ("z", 45 * s), glow=True)


def screw(t, part, z):
    """Turns in the air, so it is a part of its own there."""
    t.box(6.8, 6.8, z, 2.4, 2.4, 2.4, "brass", part=part)
    c = z + 1.2
    for s in (-1, 1):
        t.box(6.4, MID + (1 if s > 0 else -6.2), z + 0.8, 3.2, 5.2, 0.8, "brass", ("y", 22.5 * s, [8, 8, c]), part=part)
        t.box(MID + (1 if s > 0 else -6.2), 6.4, z + 0.8, 5.2, 3.2, 0.8, "brass", ("x", -22.5 * s, [8, 8, c]), part=part)


texture()
torpedo = Torpedo()
hull(torpedo)
fittings(torpedo)
torpedo.parts[4] = list(torpedo.parts[0])  # the stern without its screw, for the flight
screw(torpedo, 0, 0)
screw(torpedo, 5, 0)
torpedo.write()
