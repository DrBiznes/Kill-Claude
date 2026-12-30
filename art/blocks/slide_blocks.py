"""Models of the slide: the ice and the speed strip in eight heights. Run from the project's root.

The sled is drawn in Blockbench: art/models/sled.bbmodel.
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


def boost_states():
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    save("blockstates/slide_boost.json", {"variants": {f"facing={f},layers={n}": {"model": f"killclaude:block/slide_boost_{n}", **({"y": y} if y else {})}
                                                       for f, y in turns.items() for n in range(1, 9)}})


def boost_texture():
    """Green, with white arrows that run to the top of the picture, which is north on a block. Eight pictures, one pixel on each."""
    from PIL import Image
    frames = 8
    img = Image.new("RGBA", (16, 16 * frames))
    ground = [(26, 138, 62), (30, 150, 68), (34, 163, 74), (38, 176, 80), (42, 188, 86), (38, 176, 80)]
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                k = (y + f - (7 - min(x, 15 - x))) % 8
                img.putpixel((x, f * 16 + y), ((240, 255, 244) if k == 0 else (160, 245, 186) if k == 1 else ground[k - 2]) + (255,))
    img.save(ASSETS + "textures/block/slide_boost.png")
    with open(ASSETS + "textures/block/slide_boost.png.mcmeta", "w", newline="\n") as out:
        json.dump({"animation": {"frametime": 2}}, out)
        out.write("\n")


if __name__ == "__main__":
    ice("slide_ice")
    ice("slide_boost")
    boost_states()
    boost_texture()
