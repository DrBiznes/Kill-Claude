"""The Greenhouse's young flowers: the Gardener's stalk and bloom without its pot, leaves and boxes.

Run from the repository root after changing the Gardener's model:  python3 art/scripts/sprout.py
The bones keep their names, so the Gardener's animations and texture fit.
"""
import json

GEO = "src/main/resources/assets/killclaude/geo/entity/%s.geo.json"

model = json.load(open(GEO % "gardener"))
geometry = model["minecraft:geometry"][0]
geometry["description"]["identifier"] = "geometry.sprout"
bones = []
for bone in geometry["bones"]:
    if bone["name"].startswith(("leaf_", "box_")):
        continue
    if bone["name"] == "pot":
        bone.pop("cubes")
    bones.append(bone)
geometry["bones"] = bones
with open(GEO % "sprout", "w") as out:
    json.dump(model, out, indent="\t")
    out.write("\n")
