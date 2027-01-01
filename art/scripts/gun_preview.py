"""Draws guns without the game: each from its right side, from in front and above, and over the shoulder of the one who holds it.

    python3 art/scripts/gun_preview.py [-o out.png] [name...]

A name is a gun of ours (token_stream), a model that belongs to one (long_context/lance), or a pair of files (some.geo.json=some.png), so that Iron's Arms' own can stand
beside them. Without a name: every gun of ours. It draws the model as it stands, no animation and no hands, with a plain light: how much something glows, or how it sits in
the hand, only the game shows (docs/m1b/gun_rework.md §6). Needs Pillow.
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude"
WIDE, HIGH = 430, 230
# Turn and tilt of the camera, in degrees.
VIEWS = [(90, 0), (140, 25), (30, 22)]


def turn(p, pivot, degrees):
    """As GeckoLib reads Bedrock's rotations: x, then y, then z, the first two the other way round."""
    x, y, z = (p[i] - pivot[i] for i in range(3))
    ax, ay, az = (math.radians(a) for a in degrees)
    ax, ay = -ax, -ay
    y, z = y * math.cos(ax) - z * math.sin(ax), y * math.sin(ax) + z * math.cos(ax)
    x, z = x * math.cos(ay) + z * math.sin(ay), -x * math.sin(ay) + z * math.cos(ay)
    x, y = x * math.cos(az) - y * math.sin(az), x * math.sin(az) + y * math.cos(az)
    return [x + pivot[0], y + pivot[1], z + pivot[2]]


def load(model, texture):
    """Every face as its four corners and its part of the texture."""
    geometry = json.loads(Path(model).read_text())["minecraft:geometry"][0]
    image = Image.open(texture).convert("RGBA")
    scale = image.width / geometry["description"].get("texture_width", image.width)
    bones = {b["name"]: b for b in geometry["bones"]}
    faces = []
    for bone in geometry["bones"]:
        if any(k in bone["name"].lower() for k in ("arm", "hand", "flash", "bullet_shell")):
            continue
        for cube in bone.get("cubes", []):
            o, s, grow = cube["origin"], cube["size"], cube.get("inflate", 0)
            x0, y0, z0 = (o[i] - grow for i in range(3))
            x1, y1, z1 = (o[i] + s[i] + grow for i in range(3))
            # From the upper left corner on, clockwise, as seen from outside.
            corners = {"north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
                       "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
                       "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], "down": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}
            uv = cube.get("uv")
            w, h, d = (math.floor(v) for v in s)
            for name, points in corners.items():
                if isinstance(uv, dict):
                    if name not in uv:
                        continue
                    (u, v), (uw, vh) = uv[name]["uv"], uv[name].get("uv_size", [1, 1])
                else:
                    a, b = uv
                    u, v, uw, vh = {"east": (a, b + d, d, h), "north": (a + d, b + d, w, h), "west": (a + d + w, b + d, d, h),
                                    "south": (a + 2 * d + w, b + d, w, h), "up": (a + d, b, w, d), "down": (a + d + w, b, w, d)}[name]
                if not uw or not vh:
                    continue
                points = [list(p) for p in points]
                if cube.get("rotation"):
                    points = [turn(p, cube.get("pivot", [0, 0, 0]), cube["rotation"]) for p in points]
                parent = bone
                while parent:
                    if parent.get("rotation"):
                        points = [turn(p, parent.get("pivot", [0, 0, 0]), parent["rotation"]) for p in points]
                    parent = bones.get(parent.get("parent"))
                faces.append((points, (u * scale, v * scale, uw * scale, vh * scale)))
    return faces, image


def between(a, b, f):
    return [a[i] + (b[i] - a[i]) * f for i in range(3)]


def draw(faces, texture, yaw, pitch):
    a, b = math.radians(yaw), math.radians(pitch)

    def view(p):
        x, y, z = p
        x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
        return [x, y * math.cos(b) - z * math.sin(b), y * math.sin(b) + z * math.cos(b)]

    seen = [([view(p) for p in points], uv) for points, uv in faces]
    xs, ys = [p[0] for f, _ in seen for p in f], [p[1] for f, _ in seen for p in f]
    middle = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    scale = min(14, (WIDE - 20) / (max(xs) - min(xs)), (HIGH - 30) / (max(ys) - min(ys)))
    pixels = []
    for f, (u, v, uw, vh) in seen:
        p, q = [f[1][i] - f[0][i] for i in range(3)], [f[3][i] - f[0][i] for i in range(3)]
        n = [p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]]
        light = 0.55 + 0.45 * min(1, abs(n[1] * 0.7 + n[2] * 0.55 + n[0] * 0.2) / (math.hypot(*n) or 1))
        nx, ny = max(1, round(abs(uw))), max(1, round(abs(vh)))
        for i in range(nx):
            for j in range(ny):
                at = int(u + uw * (i + 0.5) / nx), int(v + vh * (j + 0.5) / ny)
                if not (0 <= at[0] < texture.width and 0 <= at[1] < texture.height) or texture.getpixel(at)[3] < 40:
                    continue
                corners = [between(between(f[0], f[1], s / nx), between(f[3], f[2], s / nx), t / ny) for s, t in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                pixels.append((sum(c[2] for c in corners), [(WIDE / 2 + (c[0] - middle[0]) * scale, HIGH / 2 - (c[1] - middle[1]) * scale) for c in corners],
                               tuple(int(k * light) for k in texture.getpixel(at)[:3])))
    image = Image.new("RGB", (WIDE, HIGH), (132, 140, 150))
    pen = ImageDraw.Draw(image)
    for _, corners, colour in sorted(pixels, key=lambda p: p[0]):  # the nearest last
        pen.polygon(corners, fill=colour, outline=colour)
    return image


def files(name):
    if "=" in name:
        return name.split("=", 1)
    folder = "gun" if "/" in name else "item"
    return ASSETS / f"geo/{folder}/{name}.geo.json", ASSETS / f"textures/{folder}/{name}.png"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("names", nargs="*")
    parser.add_argument("-o", "--out", default="build/gun-preview.png")
    args = parser.parse_args()
    names = args.names or sorted(p.name[:-len(".geo.json")] for p in (ASSETS / "geo/item").glob("*.geo.json") if (ASSETS / "animations/item" / p.name.replace(".geo.json", ".animation.json")).exists()
                                 and (Path(__file__).parent / "guns" / p.name.replace(".geo.json", ".py")).exists())
    columns = 1 if len(names) == 1 else 2
    sheet = Image.new("RGB", (len(VIEWS) * WIDE * columns, HIGH * math.ceil(len(names) / columns)), (40, 40, 40))
    for i, name in enumerate(names):
        faces, texture = load(*files(name))
        x, y = i % columns * len(VIEWS) * WIDE, i // columns * HIGH
        for n, (yaw, pitch) in enumerate(VIEWS):
            sheet.paste(draw(faces, texture, yaw, pitch), (x + n * WIDE, y))
        pen = ImageDraw.Draw(sheet)
        pen.rectangle([x, y, x + len(VIEWS) * WIDE - 1, y + HIGH - 1], outline=(20, 20, 20), width=3)
        pen.text((x + 8, y + 6), Path(name.split("=")[0]).name.replace(".geo.json", ""), fill=(0, 0, 0))
    Path(args.out).parent.mkdir(parents=True, exist_ok=True)
    sheet.save(args.out)
    print(args.out)


if __name__ == "__main__":
    main()
