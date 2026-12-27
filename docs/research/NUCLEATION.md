# Nucleation as a headless screenshot backend (spike, part 1)

Researched 2026-11-30 for the archived ROOM_KIT, §9c and §13. Not adopted. **Docs and source only: nothing was installed or
run.** Part 2 (the experiment at the end) needs the user's go-ahead, because it installs a package
from PyPI.

**Question:** can [Schem-at/Nucleation](https://github.com/Schem-at/Nucleation) render our baked
rooms to PNG with real textures, without starting the game client?

**Short answer:** probably yes, with one gap. It has a real headless renderer, but it does not
read the binary `.nbt` structures we bake, so the bake would have to write a second file for it.
`gradlew roomShots` (the dev-client photo mode) works today and takes about a minute for three
rooms, so this is an optimisation, not a blocker.

## Findings

| Question | Finding | Confidence |
|---|---|---|
| Reads vanilla structure `.nbt`? | **No.** Its formats are `.litematic`, `.schem`, `.mcstructure` (Bedrock), `.snbt` (Java structure as text), its own `.nusn`, and read-only `.schematic`. The SNBT reader wants `DataVersion`, `size`, a string `palette` and a `data` list, which is not our `blocks` + indexed-palette layout | From the formats doc and the importer source |
| Size limits | SNBT: 256 blocks per axis, 262,144 cells. The specimen (50 x 19 x 25) fits; the arena room (61 x 18 x 61 = 66,978) fits | From the source |
| Block entities | NBT is carried through | From the source |
| Renders images itself? | **Yes.** A native renderer on wgpu, PNG to a file or base64. Without a GPU it falls back to Mesa lavapipe, documented for Linux only | Windows without a GPU is unconfirmed; this machine has one |
| Textures | A resource pack ZIP. The docs' example loads the vanilla `client.jar` directly. Packs can be layered in Minecraft's priority order | Layering a mod's assets over vanilla is not documented, but should follow |
| Our own blocks | Driven by blockstate and model JSON with element rotation, and opaque, cutout and transparent layers, so stairs, slabs, glass and plants should work | Signs and other entity-rendered blocks are unconfirmed |
| Camera | Yaw, pitch, zoom and field of view; perspective or orthographic; an isometric preset; auto-fit. **No explicit position and look-at for stills** | A real limit for us: our cameras stand inside sealed rooms |
| Lighting | Ambient light, one directional light and baked ambient occlusion. **No block light or sky light** | Our invisible light blocks would do nothing, and a sealed room has no sun |
| How it is used | Python wheel with the renderer (`nucleation-0.14.1-cp312-abi3-win_amd64.whl`, CPython 3.12+). Rust crate with optional `wgpu` and `image` features. A CLI built from source. A Kotlin/JVM JAR. The npm/WASM build is the mesher only | From PyPI and the bindings doc |
| Licence, activity | MIT. 0.14.1 released 2026-11-29, five releases in the two weeks before. Very active, and the API is still moving (0.12 to 0.14 in a week) | |
| The separate `schematic-renderer` project | Three.js in a browser, AGPL-3.0, no headless mode. Not for us | |

## What it means for the room kit

- **It suits outside-in views, not our cameras.** With no camera position, and with ambient and
  directional light only, it would draw a sealed room as a lit box seen from outside. The use that
  fits is a **cutaway**: bake a copy without the ceiling and the envelope, and render it isometric.
  That would be a good picture for an agent, between the flat plan and a real screenshot.
- **It cannot replace `roomShots` for judging how a room feels from inside**: light, sightlines
  from a door, whether a recess reads. Those stay with the dev client.
- **Cost to try:** an SNBT writer beside `StructureWriter` (small), a ceiling-off variant of the
  canvas (small), and a Python 3.12 step in the harness (a new toolchain for every agent).
- **Risk:** the API churn. Pin the version exactly if we adopt it.

## Verdict

Keep `roomShots` as the screenshot path. Nucleation is worth one short experiment for isometric
cutaways, after the validator and the second kit (archived ROOM_KIT, steps 5 to 6), not before.

## The experiment (not run)

Export one room as "data"-flavour SNBT with the ceiling and envelope left out, then:

```powershell
py -3.12 -m venv .venv
```
```powershell
.venv\Scripts\pip install nucleation==0.14.1
```

```python
import nucleation as n
s = n.Schematic.load_from_file("room.snbt")
pack = n.ResourcePack.from_bytes(open("client-1.21.1.jar", "rb").read())
cfg = n.RenderConfig.create(1280, 720); cfg.set_isometric()
n.Renderer.render_to_file_with_pack(s, pack, cfg, "room.png")
```

The method names are from the Python API reference and need checking against the wheel. It passes
if the PNG shows the room with correct stairs, glass and our sea-lantern panels in under ten
seconds.

## Sources

- Formats: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/docs/features/formats-and-io.md>
- Importers: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/src/formats/manager.rs>
- SNBT reader: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/src/formats/structure_snbt.rs>
- Meshing and rendering: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/docs/features/meshing-and-rendering.md>
- CLI: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/docs/cli-scenes-and-video.md>
- Python API: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/docs/api-reference-python.md>
- Bindings: <https://raw.githubusercontent.com/Schem-at/Nucleation/master/docs/features/bindings-and-languages.md>
- PyPI files: <https://pypi.org/simple/nucleation/>
- Crate: <https://docs.rs/crate/nucleation/latest>
- Repo and releases: <https://github.com/Schem-at/Nucleation>, <https://github.com/Schem-at/Nucleation/releases>
- The browser renderer: <https://github.com/Schem-at/schematic-renderer>
