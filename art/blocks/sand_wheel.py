"""The wheel that turns The Hourglass, and the sand it moves (docs/ROOM_KIT.md 4i). Models and block states, all on vanilla textures.

Run from the repository root:  python3 art/blocks/sand_wheel.py
"""
import json

ROOT = "src/main/resources/assets/killclaude/"
FACES = ("north", "south", "east", "west", "up", "down")


def save(path, what):
    json.dump(what, open(f"{ROOT}{path}.json", "w"), indent=2)


def box(a, b, texture, angle=0):
    out = {"from": list(a), "to": list(b), "faces": {f: {"uv": [0, 0, 16, 4] if f in ("north", "south") else [0, 0, 8, 4], "texture": "#" + texture} for f in FACES}}
    if angle:
        out["rotation"] = {"angle": angle, "axis": "z", "origin": [8, 8, 8]}
    return out


# A ship's wheel, 34 pixels from handle to handle: an eight-sided rim, four spokes that stick out over it, a brass hub. It looks north.
wheel = []
for angle in (0, 45):
    wheel += [box((3.2, 18, 5), (12.8, 21, 8.5), "rim", angle), box((3.2, -5, 5), (12.8, -2, 8.5), "rim", angle),
              box((-5, 3.2, 5), (-2, 12.8, 8.5), "rim", angle), box((18, 3.2, 5), (21, 12.8, 8.5), "rim", angle),
              box((-9, 7, 5.8), (25, 9, 7.8), "spoke", angle), box((7, -9, 5.8), (9, 25, 7.8), "spoke", angle)]
wheel += [box((4.5, 4.5, 4), (11.5, 11.5, 9), "hub"), box((6.5, 6.5, 2.5), (9.5, 9.5, 16), "hub")]
save("models/block/sand_wheel", {"parent": "minecraft:block/block", "ambientocclusion": False, "elements": wheel, "textures": {
    "particle": "minecraft:block/dark_oak_planks", "rim": "minecraft:block/dark_oak_planks", "spoke": "minecraft:block/stripped_acacia_log", "hub": "minecraft:block/gold_block"}})
save("blockstates/sand_wheel", {"variants": {"": {"model": "killclaude:block/sand_wheel"}}})

# Sand in quarters, and the same in dark for the ring.
variants = {}
for mark, texture in ((False, "sand"), (True, "brown_concrete_powder")):
    for parts in range(1, 5):
        name = f"sink_sand_{'mark_' if mark else ''}{parts}"
        high = parts * 4
        side = {"uv": [0, 16 - high, 16, 16], "texture": "#all"}
        faces = {f: {**side, "cullface": f} for f in ("north", "south", "east", "west")}
        faces["down"] = {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": "down"}
        faces["up"] = {"uv": [0, 0, 16, 16], "texture": "#all", **({"cullface": "up"} if parts == 4 else {})}
        save(f"models/block/{name}", {"parent": "minecraft:block/block", "textures": {"particle": f"minecraft:block/{texture}", "all": f"minecraft:block/{texture}"},
                                      "elements": [{"from": [0, 0, 0], "to": [16, high, 16], "faces": faces}]})
        variants[f"mark={str(mark).lower()},parts={parts}"] = {"model": f"killclaude:block/{name}"}
save("blockstates/sink_sand", {"variants": variants})

stream = {f: {"uv": [4, 0, 12, 16], "texture": "#all"} for f in ("north", "south", "east", "west")}
save("models/block/sand_stream", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": "minecraft:block/sand", "all": "minecraft:block/sand"},
                                  "elements": [{"from": [4, 0, 4], "to": [12, 16, 12], "faces": stream}]})
save("blockstates/sand_stream", {"variants": {"": {"model": "killclaude:block/sand_stream"}}})
