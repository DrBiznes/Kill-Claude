"""Draws worn items without Blockbench or the game: the model, texture and placement files, on a plain grey body.

Run from the repo root; needs Pillow and numpy.

    python art/items/worn/shots.py webhook tail_call     # shots/<id>.png: alone from four sides, then on the body
    python art/items/worn/shots.py --together <id> ...   # shots/together.png: those on one body; none named: shots/all.png

Faces are shaded much as in kit.js, glowing ones at full. It is not the game: no outer skin layer, no real light.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, "art/items")
from worn_overlaps import ASSETS, JOINTS, turn  # noqa: E402

SHOTS = Path("art/items/worn/shots")
LIGHT = {"up": 1, "down": 0.75, "north": 0.93, "south": 0.93, "east": 0.81, "west": 0.81}
BACKGROUND = (143, 163, 184)
# The player around each joint, and its colour.
BODY = {"head": ((-4, 0, -4), (4, 8, 4), (184, 144, 114)), "body": ((-4, -12, -2), (4, 0, 2), (102, 112, 124)),
        "right_arm": ((-1, -10, -2), (3, 2, 2), (122, 132, 143)), "left_arm": ((-3, -10, -2), (1, 2, 2), (122, 132, 143)),
        "right_leg": ((-2, -12, -2), (2, 0, 2), (74, 82, 96)), "left_leg": ((-2, -12, -2), (2, 0, 2), (66, 74, 87))}


def corners(a, b, face):
    """Top left, top right and bottom left of a face, as seen from outside."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
            "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
            "up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0))}[face]


def load(item):
    spec = json.loads((ASSETS / "worn" / f"{item}.json").read_text())
    model = json.loads((ASSETS / "models" / f"{spec['model'].split(':')[1]}.json").read_text())
    texture = np.array(Image.open(ASSETS / "textures" / f"{model['textures']['all'].split(':')[1]}.png").convert("RGBA"))
    return spec, model, texture


def quads(model, texture, place=None):
    """Every face as (three corners, texture piece). Without a place the model stands alone, around its middle."""
    height, width = texture.shape[:2]
    for element in model["elements"]:
        rotation = element.get("rotation")
        for face, data in element["faces"].items():
            points = []
            for p in corners(element["from"], element["to"], face):
                if rotation and rotation.get("angle"):
                    o = rotation["origin"]
                    p = turn(tuple(p[i] - o[i] for i in range(3)), rotation["axis"], rotation["angle"])
                    p = tuple(p[i] + o[i] for i in range(3))
                p = tuple(p[i] - 8 for i in range(3))
                if place:
                    scale = place.get("scale", [1, 1, 1])
                    p = tuple(p[i] * scale[i] for i in range(3))
                    tx, ty, tz = place.get("turn", [0, 0, 0])
                    p = turn(turn(turn(p, "x", tx), "y", ty), "z", tz)
                    p = tuple(p[i] + place["at"][i] + JOINTS[place["bone"]][i] for i in range(3))
                points.append(p)
            u0, v0, u1, v1 = data["uv"]
            piece = texture[round(v0 * height / 16):round(v1 * height / 16), round(u0 * width / 16):round(u1 * width / 16)]
            light = 1 if "neoforge_data" in element else LIGHT[face]
            yield points, (piece * np.array([light, light, light, 1])).astype(np.uint8)


def placed(item):
    spec, model, texture = load(item)
    return [q for place in spec["places"] for q in quads(model, texture, place)]


def mannequin():
    out = []
    for bone, (a, b, colour) in BODY.items():
        joint = JOINTS[bone]
        lo, hi = [a[i] + joint[i] for i in range(3)], [b[i] + joint[i] for i in range(3)]
        for face in LIGHT:
            shade = {"north": 0.8, "south": 0.8, "east": 0.9, "west": 0.6, "up": 1, "down": 0.6}[face]
            out.append((corners(lo, hi, face), np.array([[[*(int(c * shade) for c in colour), 255]]], np.uint8)))
    for x in (-3, 1):
        out.append((corners((x, 27, -4.02), (x + 2, 28, -4.02), "north"), np.array([[[44, 42, 40, 255]]], np.uint8)))
    return out


def draw(faces, yaw, pitch, target, span, size):
    """One orthographic view. Yaw 0 looks at the wearer's front."""
    big = size * 2
    a, b = math.radians(yaw), math.radians(pitch)
    out = np.array((math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)))  # towards the camera
    right = np.array((-math.cos(a), 0, -math.sin(a)))
    up = np.cross(right, -out)
    image = np.full((big, big, 3), BACKGROUND, np.uint8)
    depth = np.full((big, big), -1e9)
    scale = big / span
    for points, piece in faces:
        p = [np.array(q) - target for q in points]
        screen = [np.array((big / 2 + np.dot(q, right) * scale, big / 2 - np.dot(q, up) * scale)) for q in p]
        near = [np.dot(q, out) for q in p]
        e1, e2 = screen[1] - screen[0], screen[2] - screen[0]
        area = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(area) < 1e-6 or not piece.size:
            continue
        all_four = [screen[0], screen[1], screen[2], screen[1] + e2]
        x0, y0 = (max(0, int(min(c[i] for c in all_four))) for i in (0, 1))
        x1, y1 = (min(big, int(max(c[i] for c in all_four)) + 2) for i in (0, 1))
        if x1 <= x0 or y1 <= y0:
            continue
        xs, ys = np.meshgrid(np.arange(x0, x1) + 0.5 - screen[0][0], np.arange(y0, y1) + 0.5 - screen[0][1])
        u = (xs * e2[1] - ys * e2[0]) / area
        v = (ys * e1[0] - xs * e1[1]) / area
        z = near[0] + u * (near[1] - near[0]) + v * (near[2] - near[0])
        inside = (u >= 0) & (u <= 1) & (v >= 0) & (v <= 1) & (z > depth[y0:y1, x0:x1])
        h, w = piece.shape[:2]
        colour = piece[np.clip((v * h).astype(int), 0, h - 1), np.clip((u * w).astype(int), 0, w - 1)]
        inside &= colour[..., 3] > 25
        image[y0:y1, x0:x1][inside] = colour[..., :3][inside]
        depth[y0:y1, x0:x1][inside] = z[inside]
    return Image.fromarray(image).resize((size, size), Image.LANCZOS)


def sheet(views, columns, cell, file):
    out = Image.new("RGB", (columns * cell, math.ceil(len(views) / columns) * cell))
    for i, (faces, yaw, pitch, target, span, label) in enumerate(views):
        at = ((i % columns) * cell, (i // columns) * cell)
        out.paste(draw(faces, yaw, pitch, np.array(target), span, cell), at)
        ImageDraw.Draw(out).text((at[0] + 6, at[1] + 6), label, fill=(17, 17, 17))
    SHOTS.mkdir(parents=True, exist_ok=True)
    out.save(file)


def shot(item):
    spec, model, texture = load(item)
    alone = list(quads(model, texture))
    points = np.array([p for q, _ in alone for p in q])
    lo, hi = points.min(axis=0), points.max(axis=0)
    mid, span = (lo + hi) / 2, max(hi - lo) * 1.35
    views = [(alone, yaw, pitch, mid, span, label) for yaw, pitch, label in ((0, 0, "front"), (35, 25, "3/4"), (90, 0, "side"), (180, 20, "back"))]
    worn = mannequin() + placed(item)
    views += [(worn, yaw, pitch, (0, 19, 0), 44, "") for yaw, pitch in ((0, 5), (40, 20), (-90, 5), (150, 20))]
    sheet(views, 4, 320, SHOTS / f"{item}.png")


def together(items, file):
    worn = mannequin() + [q for item in items for q in placed(item)]
    sheet([(worn, yaw, pitch, (0, 19, 0), 44, "") for yaw, pitch in ((0, 5), (40, 20), (-90, 5), (90, 5), (180, 5), (140, 25))], 3, 480, file)


def main():
    args = sys.argv[1:]
    if args[:1] == ["--together"]:
        everything = sorted(p.stem for p in (ASSETS / "worn").glob("*.json"))
        together(args[1:] or everything, SHOTS / ("together.png" if args[1:] else "all.png"))
    else:
        for item in args:
            shot(item)


main()
