# Stargazer model

Built to the brief in [BOSSES.md](../BOSSES.md) §4, under the shared rules in [m1/models.md](../m1/models.md).
Source `art/models/stargazer.bbmodel`; runtime files `geo/entity/stargazer.geo.json`,
`animations/entity/stargazer.animation.json`, `textures/entity/stargazer.png` and `stargazer_glowmask.png`
(128×128, box UV). 57 cubes, 16 bones, 15 animations. Previews: [states](shots/stargazer-model.png),
[poses](shots/stargazer-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo
mirrors X, as on the other enemies.

## Where the hook points are

Centres in blocks from the feet origin. "Forward" is the way it faces.

| Pose | `eye` | `handle_back` | `handle_top` |
|---|---|---|---|
| Rest, `idle` start | 1.31 up, 1.22 forward | 1.31 up, 1.62 behind | 2.75 up, centred |
| `strain` (round 1 opening) | 1.16 up, 1.46 forward | 1.48 up, 1.62 behind | 2.74 up, 0.14 forward |
| End of `telegraph_stare`, and at each shot | 1.62 up, 0.81 forward | 0.98 up, 1.76 behind | 2.77 up, 0.55 behind |
| `yanked` start | 0.70 up, 1.30 forward | 1.99 up, 1.47 behind | 2.62 up, 0.60 forward |
| `stunned` start | 1.09 up, 1.21 forward | 1.22 up, 1.62 behind | 2.48 up, 0.48 to one side |

The box is clamped on crooked, which puts `handle_back` 0.06 blocks off the centre line. Each grip is 10 px (0.63 blocks) wide.
`attack_stare` fires no shots any more (BOSSES §3): the lamp beam is drawn on the floor by the game.

## Bones

Pivots are the brief's. Rest rotation is what makes the box look clamped on and the legs splay; animations add to it.

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `body` | `root` | 0, 21, 0 | — | the ball, smile plate, brass cap and rear eyepiece |
| `fin_left` / `fin_right` | `body` | ∓15, 24, 0 | — | ear and brass hub |
| `barrel` | `body` | 0, 21, −14 | — | four rim bars and the dark socket |
| `eye` | `barrel` | 0, 21, −18 | — | iris and pupil, 10×10 |
| `lid_top` / `lid_bottom` | `barrel` | 0, 28, −21 / 0, 14, −21 | — | short lids; they close by **scaling in Y** |
| `box_1` | `body` | 0, 21, 0 | 0, 0, 3 | brow, lamp, cheeks, chin, front sides |
| `box_2` | `body` | 0, 21, 0 | 0, 2, −2.5 | back, back sides, work order |
| `handle_back` | `box_2` | 0, 21, 22 | — | pad, two posts, amber grip |
| `box_3` | `body` | 0, 37, 0 | 1.5, −5, −2 | the lid |
| `handle_top` | `box_3` | 0, 40, 0 | — | pad, two posts, amber grip |
| `cable_1` / `cable_2` / `cable_3` | `body` | ∓7, 8, −6 / 0, 8, 8 | 18, 0, ∓22 / −26, 0, 0 | legs of 12, 10 and 14 px |

`box_1` covers the smile. The first thing round 1 gives back is its face.

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 4.0 s | loop | Ears droop and the top lid sits low while it wears the box |
| `move` | 2.0 s | loop | |
| `spawn` | 2.0 s | once | Falls 6 blocks on `root`, stops at 0.7 s, lids open from 1.2 s |
| `telegraph_stare` | 1.2 s | hold | |
| `attack_stare` | 1.5 s | once | Holds the end of `telegraph_stare` for 1.3 s while the lamp beam goes round, then straightens up |
| `telegraph_drop` | 2.0 s | hold | The old one at 0.45 of its speed: it is the warning for the floor |
| `attack_drop` | 0.5 s | once | Bottom of the slam at 0.1 s, squash at 0.15 s |
| `telegraph_blackout` | 1.5 s | hold | `telegraph_stare`, tipped back to look up at an anchor |
| `attack_blackout` | 0.5 s | once | Holds that for 0.15 s, then straightens up |
| `strain` | 1.0 s | loop | |
| `yanked` | 0.5 s | loop | |
| `stunned` | 2.0 s | loop | Body sits 3 px lower; box corners sink a few px into the floor |
| `break` | 1.5 s | once | Bursts at 1.0 s: hide that round's `box_*` on that tick. The pieces rattle until then |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Starts from about the `stunned` height, without the tilt. Turns between 2.15 and 2.75 s |
| `happy` | 4.0 s | loop | Looks up at the ceiling from 2.3 to 3.2 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`, so `hurt` can run on its own controller.
- `freed` ends with the body turned 360° and `happy` holds that 360°, so blending from one to the other does not unwind
  the turn. Starting `happy` from anything else spins it round once, unless the transition is 0 ticks.
- Hiding `box_2` or `box_3` must hide its handle too.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the
  20 fps grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Looked at in Blockbench from the front, side, back, below and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.** Still to check there: the glow, and the legs, which hang up to 4.6 px below the feet origin at rest.
