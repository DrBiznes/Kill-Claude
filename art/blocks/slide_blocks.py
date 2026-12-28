"""Models of the slide: the ice and the speed strip in eight heights, and the fifteen pieces of the sled. Run from the project's root.

The sled is three blocks wide and five long, nose towards +z. Its boards lie at the top of the blocks and its runners reach down
past the bottom of them, as far as FreeSled.RIDES, so that only the boards can bump into anything.
"""
import json
import os

ASSETS = "src/main/resources/assets/killclaude/"
SIDES = ("north", "south", "east", "west", "up", "down")


def save(path, data):
    os.makedirs(os.path.dirname(ASSETS + path), exist_ok=True)
    with open(ASSETS + path, "w", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def ice(name):
    for layers in range(1, 9):
        high = layers * 2
        faces = {s: {"uv": [0, 16 - high, 16, 16], "texture": "#side", "cullface": s} for s in SIDES[:4]}
        faces["up"] = {"uv": [0, 0, 16, 16], "texture": "#top", **({"cullface": "up"} if layers == 8 else {})}
        faces["down"] = {"uv": [0, 0, 16, 16], "texture": "#side", "cullface": "down"}
        save(f"models/block/{name}_{layers}.json", {
            "parent": "block/block",
            "textures": {"top": f"killclaude:block/{name}", "side": "minecraft:block/packed_ice", "particle": "minecraft:block/packed_ice"},
            "elements": [{"from": [0, 0, 0], "to": [16, high, 16], "faces": faces}]})


def box(a, b, texture, turn=None):
    size = [b[i] - a[i] for i in range(3)]
    flat = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
    out = {"from": a, "to": b, "faces": {s: {"uv": [0, 0, min(16, size[u]), min(16, size[v])], "texture": texture} for s, (u, v) in flat.items()}}
    if turn:
        out["rotation"] = turn
    return out


def sled(x, z):
    out = []
    board = "#middle" if x == 1 else "#side"
    nose, tail = z == 4, z == 0
    # Two boards to a block, with a gap between them; the nose is cut short at the sides, so it comes to a point.
    end = 16 if not nose else 14 if x == 1 else 8
    for a in (0.4, 8.4):
        out.append(box([a, 13, 2 if tail else 0], [a + 7.2, 16, end], board))
    if z in (1, 3):
        out.append(box([0, 10, 5], [16, 13, 9], "#beam"))
    if nose:
        out.append(box([0, 14, end - 3], [16, 18, end], "#beam"))
    if x != 1:
        inner = 5 if x == 0 else 8
        if not nose:
            out.append(box([inner, -7, 4 if tail else 0], [inner + 3, -4, 16], "#runner"))
        else:
            out.append(box([inner, -7, 0], [inner + 3, -4, 6], "#runner"))
            # The runner comes up in two bends to the end of the boards.
            out.append(box([inner, -7, 5], [inner + 3, -4, 15], "#runner", {"origin": [8, -5.5, 5], "axis": "x", "angle": -45}))
            out.append(box([inner, 0, 10.5], [inner + 3, 14, 13.5], "#runner"))
        if z in (1, 3):
            out.append(box([inner, -4, 5.5], [inner + 3, 10, 8.5], "#beam"))
    return {"parent": "block/block", "ambientocclusion": False,
            "textures": {"middle": "minecraft:block/spruce_planks", "side": "minecraft:block/mangrove_planks", "beam": "minecraft:block/stripped_dark_oak_log",
                         "runner": "minecraft:block/iron_block", "particle": "minecraft:block/mangrove_planks"},
            "elements": out}


if __name__ == "__main__":
    ice("slide_ice")
    ice("slide_boost")
    for x in range(3):
        for z in range(5):
            save(f"models/block/sled_{x}_{z}.json", sled(x, z))
    save("blockstates/sled_deck.json", {"variants": {f"x={x},z={z}": {"model": f"killclaude:block/sled_{x}_{z}"} for x in range(3) for z in range(5)}})
