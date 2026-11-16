# M1 enemy models — Token, Cursor, Spinner

Owner: models. Sources `art/models/<name>.bbmodel` (GeckoLib Animated Model, Entity, mod id
`killclaude`, object id = name; each embeds `<name>.png` and `<name>_glowmask.png`).
Runtime files under `assets/killclaude/`: `geo/entity/<name>.geo.json` (identifier `geometry.<name>`,
format 1.12.0), `animations/entity/<name>.animation.json`, `textures/entity/<name>.png` and
`<name>_glowmask.png` (64×64, box UV, 16 px per block). All three pass `geckolib_validate_model`
with no warnings. Not yet seen in game — see "Unverified" at the bottom.

Coordinates below are model space as authored in Blockbench: pixels, origin at feet centre, Y up,
front = −Z (north). Offsets "in blocks" are px / 16, with "forward" meaning the entity's facing.
The exported geo mirrors X (Bedrock convention), so bones named `*_left` sit at +X in the JSON;
that is normal and only matters if code addresses a side by name.

## Shared

Palette (all three):

| Role | Base | Top face | Edge / outline | Underside |
|---|---|---|---|---|
| Casing (off-white) | `#DDE1E6` | `#F1F3F5` | `#A9B0BB` | `#8A92A0` |
| Steel (mid grey) | `#9AA1AD` | `#B2B8C2` | `#6F7785` | `#5B6270` |
| Graphite | `#3A3F4A` | `#4B515E` | `#272B33` | `#1F2228` |

Emissive: Token `#FFFFFF` with `#CFEFFF` ends; Cursor and Spinner `#FF8A1E`. Glowmask pixels are
byte-identical to the same pixels in the main texture; everything else in the mask is transparent.

Animation rules that hold for every enemy:

- `hurt` keys **only the `root` bone**, and no looping or attack animation keys `root`, so `hurt`
  can run on its own controller on top of anything without fighting it. `spawn` and `death` do key
  `root`.
- `telegraph_*` ends on exactly the pose `attack_*` starts from. Play attack straight after telegraph.
- `death` ends with `root` scale 0 (model gone) and holds. `spawn` starts at scale 0.
- Easings are GeckoLib keyframe easings (`easeOutBack` etc.), keyframes are on bones only, no Molang.
- Keyframes are on a 20 fps grid, so every key lands on a server tick.

## Token (`token`) — hitbox 0.6 × 0.6

Size: 10 px wide (legs), 8 px body, 9 px tall, 8 px deep.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0, 0, 0 | — (hurt / spawn / death only) |
| `rig` | `root` | 0, 0, 0 | — (hop and lunge translation) |
| `body` | `rig` | 0, 3, 0 | upper shell 8×5×8 with eye slit and upper teeth |
| `jaw` | `body` | 0, 4, 4 | lower jaw plate 8×2×8, hinged at the back |
| `leg_front_left` / `leg_front_right` | `rig` | ∓4, 2, −3 | 2×2×2 leg |
| `leg_back_left` / `leg_back_right` | `rig` | ∓4, 2, 3 | 2×2×2 leg |

| Animation | Length | Loop | Bones keyed | What it does |
|---|---|---|---|---|
| `idle` | 2.0 s | loop | body, jaw | Breathing bob, jaw chatters twice near the end |
| `move` | 0.4 s | loop | rig, body, jaw, legs | Hop: 2 px up, legs splay |
| `telegraph_bite` | **0.5 s** | hold | body, jaw, front legs | Dips, rears back 30°, jaw drops 45°, front legs paw up, body swells 12 % |
| `attack_bite` | 0.3 s | once | rig, body, jaw, front legs | Lunges 7 px (0.44 block) forward by 0.1 s, jaw snaps shut at 0.1 s, returns |
| `hurt` | 0.25 s | once | root | Squash and shake |
| `death` | 0.6 s | hold | root, body, jaw, legs | Flips on its back, jaw flops, shrinks to nothing |
| `spawn` | 0.8 s | once | root, jaw | Spins and scales in with a hop, one jaw snap |

Notes: the bite connects visually at 0.1 s into `attack_bite` (2 ticks). The lunge is animation
only — the entity does not move — so melee reach should allow for about 0.45 block of visual travel.
The white eye is 4×1 px on the front and a 2×2 px light on top.

## Cursor (`cursor`) — hitbox 0.6 × 1.6

Size: 8 px wide at the serifs (12 px across the fragments), y from 4 to 26 px (floats 4 px off the
floor at rest), 4 px deep.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0, 0, 0 | — (hurt / spawn / death only) |
| `body` | `root` | 0, 15, 0 | graphite I-beam bar (two 2×7×2 halves), top and bottom serifs 8×2×4 |
| `core` | `body` | 0, 15, 0 | 4×4×4 housing and the 2×2×2 emitter nozzle with an orange front face |
| `fragments` | `body` | 0, 15, 0 | — (orbit ring) |
| `frag_left` / `frag_right` | `fragments` | ∓5, 15, 0 | 2×4×2 fragment with orange front and back |

| Animation | Length | Loop | Bones keyed | What it does |
|---|---|---|---|---|
| `idle` | 4.0 s | loop | body, core, fragments, frag_* | 1 px bob every 2 s, caret "blink" squash every 2 s, core looks ±14°, fragments orbit once per loop, one 5 px high and one 5 px low |
| `move` | 1.0 s | loop | body, fragments, frag_* | Faster 1.5 px bob, 8° forward lean, fragments orbit once per second |
| `telegraph_beam` | **0.8 s** | hold | body, core, fragments, frag_* | Fragments drop level with the core (0.3 s) then slide forward to flank the nozzle; body leans back then 10° forward and rises 1.5 px; core pulses up to 1.4× |
| `attack_beam` | 0.5 s | once | body, core, fragments, frag_* | Recoil kicks peaking at 0.05, 0.20 and 0.35 s (one tick after shots at 0, 0.15, 0.30 s), then settles and fragments return |
| `hurt` | 0.25 s | once | root | Squash, shake, small knock back |
| `death` | 0.6 s | hold | root, body, core, frag_* | Topples sideways and drops, fragments fly off and vanish |
| `spawn` | 0.8 s | once | root, body, core, fragments, frag_* | Bar grows upward, core pops, fragments swing in |

Emitter: nozzle front face centre at rest is (0, 15, −4) px = **0.9375 blocks up, 0.25 blocks
forward** of the feet origin. At the end of `telegraph_beam` and at each shot it sits at about
(0, 15.8, −5.8) px, so spawn projectiles at roughly **1.0 block up, 0.35 blocks forward**.
At rest the three orange lights are staggered; lined up in a row at core height means "aiming".

## Spinner (`spinner`) — hitbox 1.0 × 1.4

Size: 16×16 px base, 21 px tall at rest (23 px with the head raised), 12 px wide across folded
arms, 22 px across extended arms.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0, 0, 0 | — (hurt / spawn / death only) |
| `base` | `root` | 0, 0, 0 | steel plate 16×4×16 with corner bolts, casing tier 12×3×12 |
| `neck` | `base` | 0, 7, 0 | graphite post 4×7×4 (2 px hidden in the tier so it can rise) |
| `head` | `neck` | 0, 12, 0 | casing head 8×7×8 with orange eye, graphite cap with orange top light |
| `arm_left` / `arm_right` | `head` | ∓4, 17, 0 | steel arm 2×5×4 and a 2×2×2 all-orange emitter tip |

| Animation | Length | Loop | Bones keyed | What it does |
|---|---|---|---|---|
| `idle` | 4.0 s | loop | head | Dormant: arms folded down, head sweeps ±20° |
| `move` | 4.0 s | loop | head | Identical to `idle` |
| `telegraph_spiral` | **1.0 s** | hold | neck, head, arm_* | Head rises 2 px (0.3 s), arms swing out to horizontal (0.25–0.6 s), head spins up from 103°/s to 257°/s and ends at 180° |
| `attack_spiral` | 1.4 s | loop | neck, head, arm_* | Head turns 360° per loop at constant speed (180° → 540°), head stays raised, arms pulse 4 times per turn |
| `hurt` | 0.25 s | once | root | Squash and small shake |
| `death` | 0.6 s | hold | root, neck, head, arm_* | Arms flail, head slumps forward and sinks, shrinks to nothing |
| `spawn` | 0.8 s | once | root, neck, head, arm_* | Base scales up, head rises out of the tier while turning to face front |

Emitters: with arms extended and the head raised (end of telegraph and all of `attack_spiral`) each
tip centre is **10 px = 0.625 blocks from the vertical axis, 20 px = 1.25 blocks above the feet**.
The two tips are 180° apart. At `attack_spiral` t = 0 the arms lie along the entity's local X axis
(left/right of its facing), with the head's eye facing backwards (yaw 180°).
Rotation rate is 360° / 1.4 s = 257.14°/s = 12.857° per tick. Folded (idle) tips are at
(∓5, 11, 0) px and should not fire.

## Unverified

- Nothing has been loaded in the game. Checks so far are Blockbench preview screenshots, the
  GeckoLib validator, and a script over the exported JSON and PNGs (names, lengths, loop modes,
  bone references, texture sizes, glowmask alignment).
- Spin direction of the Spinner head: in the Blockbench preview it turns counter-clockwise seen from
  above. Confirm in game before matching the projectile spiral direction to it; if it is mirrored,
  flip the sign in code rather than in the animation.
- Whether `hurt` layers cleanly depends on the renderer using a separate controller for it.
- `.bbmodel` files were written by the project codec, not reopened from disk.
