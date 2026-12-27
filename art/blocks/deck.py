"""The planks of a deck that tips (docs/ROOM_KIT.md 4j), on vanilla textures.

Run from the repository root:  python3 art/blocks/deck.py
"""
import json

ROOT = "src/main/resources/assets/killclaude/"


def save(path, what):
    json.dump(what, open(f"{ROOT}{path}.json", "w"), indent=2)


# Pale planks along the deck, so that sliding goes across their seams, and a dark row where it ends.
variants = {}
for edge, texture in ((False, "bamboo_planks"), (True, "stripped_spruce_log")):
    name = "deck_planks" + ("_edge" if edge else "")
    save(f"models/block/{name}", {"parent": "minecraft:block/cube_all", "textures": {"all": f"minecraft:block/{texture}"}})
    variants[f"edge={str(edge).lower()}"] = {"model": f"killclaude:block/{name}"}
save("blockstates/deck_planks", {"variants": variants})
