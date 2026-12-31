"""The Harbour Star: Claude's burst as a lamp on a stand, built in Blockbench through its MCP server.

Run with Blockbench open:  python art/scripts/harbour_star.py
It makes a new project and writes the texture, glowmask, geometry, animations and art/models/harbour_star.bbmodel.
"""
import json
import pathlib
import random
import sys
import urllib.request

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/killclaude"
NAME = "harbour_star"
URL = "http://localhost:3000/bb-mcp"
_session = None
_id = 0


def rpc(method, params=None, notify=False):
    global _session, _id
    _id += 1
    body = {"jsonrpc": "2.0", "method": method}
    if params is not None:
        body["params"] = params
    if not notify:
        body["id"] = _id
    headers = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
    if _session:
        headers["mcp-session-id"] = _session
    reply = urllib.request.urlopen(urllib.request.Request(URL, json.dumps(body).encode(), headers), timeout=60)
    _session = reply.headers.get("mcp-session-id") or _session
    text = reply.read().decode("utf-8")
    if notify:
        return None
    if text.lstrip().startswith("{"):
        return json.loads(text)
    for line in text.splitlines():
        if line.startswith("data:"):
            data = json.loads(line[5:])
            if data.get("id") == _id:
                return data


def call(tool, args=None):
    out = rpc("tools/call", {"name": tool, "arguments": args or {}})
    result = out.get("result", {})
    text = "".join(c.get("text", "") for c in result.get("content", []))
    if "error" in out or result.get("isError"):
        sys.exit(f"{tool} failed: {out.get('error') or text[:800]}")
    return text


# Four swatches of 32x32: orange, cream, dark iron, brass.
ORANGE, CREAM, DARK, BRASS = (0, 0), (32, 0), (0, 32), (32, 32)


def textures():
    rng = random.Random(7)
    base = {ORANGE: (217, 119, 87), CREAM: (255, 232, 196), DARK: (48, 40, 38), BRASS: (176, 128, 62)}
    skin = Image.new("RGBA", (64, 64))
    glow = Image.new("RGBA", (64, 64))
    for (u, v), colour in base.items():
        for x in range(32):
            for y in range(32):
                k = rng.choice((-10, -4, 0, 0, 4, 10))
                px = tuple(max(0, min(255, c + k)) for c in colour) + (255,)
                skin.putpixel((u + x, v + y), px)
                if (u, v) in (ORANGE, CREAM):
                    glow.putpixel((u + x, v + y), px)
    folder = ASSETS / "textures/block"
    skin.save(folder / f"{NAME}.png")
    glow.save(folder / f"{NAME}_glowmask.png")
    return folder / f"{NAME}.png"


def cube(name, frm, to, swatch, rotation=None, pivot=None):
    c = {"name": name, "from": frm, "to": to, "uv_offset": list(swatch)}
    if rotation:
        c["rotation"] = rotation
        c["origin"] = pivot
    return c


def main():
    rpc("initialize", {"protocolVersion": "2025-03-26", "capabilities": {}, "clientInfo": {"name": "harbour-star", "version": "1"}})
    rpc("notifications/initialized", notify=True)
    skin = textures()

    # The tab the person had in front comes back at the end; an earlier run's own tab is closed.
    before = json.loads(call("risky_eval", {"code": "Project ? Project.uuid : ''"}))
    call("risky_eval", {"code": f"ModelProject.all.filter(p => p.name === '{NAME}').forEach(p => {{ p.select(); p.saved = true; p.close(true) }}); 1"})
    call("create_project", {"name": NAME, "format": "geckolib_model"})
    call("geckolib_set_project_settings", {"modid": "killclaude", "model_type": "Block", "model_identifier": NAME})
    call("risky_eval", {"code": "Project.box_uv = true; Project.texture_width = 64; Project.texture_height = 64; Project.box_uv"})
    call("create_texture", {"name": f"{NAME}.png", "width": 64, "height": 64, "data": str(skin).replace("\\", "/")})

    centre = [0, 20, 0]
    call("add_group", {"name": "root"})
    call("add_group", {"name": "stand", "parent": "root"})
    call("add_group", {"name": "face", "parent": "root", "origin": centre})
    call("add_group", {"name": "star", "parent": "face", "origin": centre})
    call("add_group", {"name": "odd_ray", "parent": "star", "origin": centre})
    call("add_group", {"name": "motes", "parent": "root", "origin": centre})

    def place(group, cubes):
        call("place_cube", {"elements": cubes, "group": group, "texture": f"{NAME}.png"})

    place("stand", [
        cube("foot", [-4, 0, -4], [4, 2, 4], DARK),
        cube("plinth", [-3, 2, -3], [3, 4, 3], BRASS),
        cube("stem", [-1, 4, -1], [1, 9, 1], DARK),
        cube("cradle", [-3, 9, -3], [3, 10, 3], BRASS),
    ])
    place("star", [
        cube("core", [-4, 16, -2], [4, 24, 2], ORANGE),
        cube("heart", [-2, 18, -3], [2, 22, 3], CREAM),
    ])
    # Twelve rays of uneven length, as the burst has them; the one that points down is short, over the stand.
    lengths = [12, 8, 11, 7, 12, 8, 6, 9, 11, 7, 10, 8]
    for i, length in enumerate(lengths):
        ray = cube(f"ray_{i}", [-1, 23, -1], [1, 20 + length + 2, 1], ORANGE, [0, 0, i * 30], centre)
        tip = cube(f"tip_{i}", [-1, 20 + length + 2, -1], [1, 20 + length + 4, 1], CREAM, [0, 0, i * 30], centre)
        place("odd_ray" if i == 2 else "star", [ray, tip])
    place("motes", [
        cube("mote_a", [17, 19, -1], [19, 21, 1], CREAM),
        cube("mote_b", [-19, 24, -1], [-17, 26, 1], CREAM),
        cube("mote_c", [-1, 13, 17], [1, 15, 19], CREAM),
    ])

    def spin(seconds, axis, turns, steps=4):
        keys = []
        for k in range(steps + 1):
            vec = [0, 0, 0]
            vec[axis] = 360 * turns * k / steps
            keys.append({"time": round(seconds * k / steps, 3), "rotation": vec})
        return keys

    call("create_animation", {"name": "idle", "loop": True, "animation_length": 24, "bones": {
        "star": spin(24, 2, 1), "motes": spin(24, 1, 3, 12)}})
    # Before the win it catches: it turns, sticks, jerks back a little and goes on.
    call("create_animation", {"name": "idle_before", "loop": True, "animation_length": 24, "bones": {
        "star": [{"time": t, "rotation": [0, 0, r]} for t, r in ((0, 0), (8, 120), (9.5, 120), (9.7, 104), (10, 104), (18, 240), (19.2, 240), (19.4, 262), (24, 360))],
        "motes": spin(24, 1, 3, 12)}})
    call("create_animation", {"name": "flare", "loop": False, "animation_length": 4, "bones": {
        "star": [{"time": t, "rotation": [0, 0, r], "scale": [s, s, s]} for t, r, s in ((0, 0, 1), (0.25, 40, 1.45), (0.5, 120, 1.15), (1, 320, 1.35), (2, 600, 1.2), (3, 690, 1.05), (4, 720, 1))],
        "motes": [{"time": t, "rotation": [0, r, 0], "scale": [s, s, s]} for t, r, s in ((0, 0, 1), (0.5, 180, 1.5), (2, 720, 1.5), (4, 1080, 1))]}})

    print(call("geckolib_validate_model"))
    for tool, path in (("geckolib_export_model", ASSETS / f"geo/block/{NAME}.geo.json"),
                       ("geckolib_export_animations", ASSETS / f"animations/block/{NAME}.animation.json")):
        print(call(tool, {"path": str(path).replace("\\", "/"), "overwrite": True, "max_content_length": 0}))
    model = call("risky_eval", {"code": "Codecs.project.compile()"})
    text = json.loads(model)
    if not isinstance(text, str):
        text = json.dumps(text)
    (ROOT / f"art/models/{NAME}.bbmodel").write_text(text, encoding="utf-8")
    call("risky_eval", {"code": f"const t = ModelProject.all.find(p => p.uuid === '{before}'); if (t) t.select(); 1"})


if __name__ == "__main__":
    main()
