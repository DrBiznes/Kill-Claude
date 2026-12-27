# Dockhand model

Built to the brief in [BOSSES.md](../BOSSES.md) §10, in the same renovation style as the [Stargazer](stargazer-model.md),
[Hall Monitor](hall_monitor-model.md) and [Stationmaster](stationmaster-model.md). Source `art/models/dockhand.bbmodel`; runtime files
`geo/entity/dockhand.geo.json`, `animations/entity/dockhand.animation.json`, `textures/entity/dockhand.png` and
`dockhand_glowmask.png` (256×256, box UV). 54 cubes, 14 bones, 16 animations. Previews: [states](shots/dockhand-model.png),
[poses](shots/dockhand-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own.

## The talons are three bones: the renderer needs a change

There is no `box_1`. A single bone could not open with three fingers, so there are **`box_1a`, `box_1b` and `box_1c`**, one under each of
`claw_1`, `claw_2` and `claw_3`. They follow the fingers by themselves.

`BossRenderer` hides `box_1` by its exact name, so as it stands the talons would stay on for the whole fight. It has to hide
these three together when round 1 is lost.

## Claw reach

In blocks from the entity's position. "Lowest" is the lowest point of the claw, with talons / with bare fingers. Negative is below the feet.

| Pose | Middle of the palm | Lowest | Notes |
|---|---|---|---|
| `idle` start | 0.63 up | −0.09 / 0.09 | Dips to −0.19 |
| End of `telegraph_drop` | 0.79 up, 0.12 behind | 0.10 / 0.26 | Shut: hang the crate just under this |
| End of `telegraph_snatch` | −0.36, 0.18 behind | **−0.71 / −0.57** | Wide open, 1.95 across |
| `attack_snatch` at 0.1 s | −0.49, 0.24 behind | −1.19 / −1.03 | Snapped shut |
| `strain`, open (0 and 0.5 s) | −0.50, 0.27 behind | −0.96 / −0.81 | |
| `strain`, grabbing (0.25 and 0.75 s) | −0.85, 0.40 behind | **−1.63 / −1.43** | The furthest it ever reaches down |

`attack_swing`, along the rail:

| Time | Palm, forward | Palm, up | Lowest |
|---|---|---|---|
| 0 s | 1.71 behind | 0.73 | 0.07 / 0.19 |
| 0.1 s | 1.78 behind | 0.43 | −0.23 / −0.09 |
| 0.2 s | 1.43 behind | −0.14 | −0.76 / −0.62 |
| 0.3 s | 0.04 behind | −0.49 | −0.93 / −0.77 |
| 0.4 s | 1.45 ahead | −0.08 | −0.89 / −0.70 |
| 0.5 s | 1.92 ahead | 0.59 | −0.39 / −0.21 |
| 0.55 s | 1.95 ahead | 0.71 | −0.30 / −0.12 |

- The claw is lowest at 0.35 s, at −1.04. The furthest forward any talon gets is 2.6 blocks, at 0.55 s.
- **The model only reaches about a block below its feet.** Hanging six blocks up it can't touch anyone or a crate by itself, so the code has to
  lower the entity for a swing, a snatch and the grab under the press, or draw a cable above the trolley. With the feet 1.1 blocks above the
  floor the swing just clears it.

## Size

52 px (3.25 blocks) to the top of the trolley wheels. The cab is 32 px wide, 37 px with the straps. Front to back it is 48.5 px (3 blocks) with
the shutter and the counterweight, 32 px without. Lying down it is 38 px (2.4 blocks) tall, reaches 2.6 blocks forward and 1.5 back.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `trolley` | `root` | 0, 50, 0 | — | side plates and yoke |
| `wheel_front` / `wheel_back` | `trolley` | 0, 48, ∓7 | — | the two wheels; extra to the brief, so they can roll |
| `body` | `trolley` | 0, 46, 0 | — | hanger, cab, windscreen face, bumper with the smile, roof, hard hat |
| `arm` | `body` | 0, 22, 0 | — | shaft and palm. Half the shaft is up inside the cab, so the arm can run out |
| `claw_1` | `arm` | −4.33, 12, −2.5 | 0, 60, 0 | front left finger |
| `claw_2` | `arm` | 4.33, 12, −2.5 | 0, −60, 0 | front right finger |
| `claw_3` | `arm` | 0, 12, 5 | 0, 180, 0 | back finger |
| `box_1a` / `box_1b` / `box_1c` | `claw_1` / `_2` / `_3` | as its finger | — | talon |
| `box_2` | `body` | 0, 36, −14 | 0, 0, −2.5 | shutter with the lamp; the smile stays visible under it |
| `box_3` | `body` | 0, 34, 14 | 0, 0, 2.5 | counterweight, side straps, work order |

The rail runs front to back: it rolls and swings along the way it faces.

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 3.0 s | loop | |
| `move` | 1.0 s | loop | Faces the way it goes, cab trailing. The wheels turn as if the rail is on top of them |
| `spawn` | 2.0 s | once | Rolls in from 4.5 blocks behind by itself, braked at 1.0 s, claw snaps at 1.7 s |
| `telegraph_drop` | 1.0 s | hold | Claw shut from 0.4 s |
| `attack_drop` | 0.5 s | once | Let the crate go at once; the claw is open by 0.1 s |
| `telegraph_swing` | 0.9 s | hold | |
| `attack_swing` | 1.0 s | once | Dangerous from about 0.1 to 0.55 s |
| `telegraph_snatch` | 1.2 s | hold | |
| `attack_snatch` | 0.5 s | once | Shut at 0.1 s |
| `strain` | 1.0 s | loop | Grabs twice, at 0.25 and 0.75 s |
| `stunned` | 2.0 s | loop | Entity on the floor. Slumped back on its counterweight, arm limp in front, squashed a little |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's box on that tick. Ends in the rest pose, upright |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Starts in the rest pose. Rises 9 px, fingers at 0.5, 0.9 and 1.3 s, claps at 2.05, 2.3 and 2.55 s |
| `happy` | 4.0 s | loop | Waves from 0.9 to 2.7 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`.
- The trolley stays level except in `stunned` and `break`, where it is off the rail.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the 20 fps
  grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Measured in Blockbench every 0.05 s with the entity on the floor: `stunned` stays above it, `freed` dips 2 px and `break` 4 px into it.
  `happy` dips 4 px, which only matters if it is still on the floor by then.
- When the cab swings furthest, the hard hat touches the bottom of the trolley.
- Looked at from the front, side, back, above, below and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.** There is no Dockhand entity on the branch yet to compare with.
