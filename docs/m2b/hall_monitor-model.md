# Hall Monitor model

Built to the brief in [BOSSES.md](../BOSSES.md) §6, in the renovation style of the
[Stargazer](stargazer-model.md): same plate, bolts, cold lamp and work order. Source `art/models/hall_monitor.bbmodel`; runtime files
`geo/entity/hall_monitor.geo.json`, `animations/entity/hall_monitor.animation.json`, `textures/entity/hall_monitor.png` and
`hall_monitor_glowmask.png` (256×256, box UV). 56 cubes, 12 bones, 17 animations. Previews:
[states](shots/hall_monitor-model.png), [poses](shots/hall_monitor-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own.

## Size

59 px (3.7 blocks) tall free, 60 px with the helmet. 37 px wide across the arms, 44 px across the shoulder plates. The gate is
43 px wide with its hinges and 38 px tall.

## Where the gate and hands are

Centres in blocks from the feet origin: side, up, forward.

| Pose | Gate | Left hand | Right hand |
|---|---|---|---|
| `idle` start | 0.25 left, 1.58, 1.47 | 0.97 left, 1.52, 1.06 | 1.05 right, 0.91, 0 |
| End of `telegraph_charge` and `telegraph_again` | 0.25 left, 1.25, 1.95 | 0.97 left, 1.21, 1.54 | 1.03 right, 1.35, 0.52 behind |
| `attack_charge` at 0.1 s | 0.28 left, 1.51, 1.96 | 0.99 left, 1.39, 1.55 | 1.05 right, 1.07, 0.10 |
| End of `telegraph_sweep` | 0.30 right, 1.46, 1.53 | 0.54 left, 1.38, 1.54 | 1.79 right, 2.02, 1.24 behind |
| `attack_sweep` contact, 0.15 s | 1.51 left, 1.38, 1.16 | 1.90 left, 1.31, 0.41 | 0.67 right, 1.75, **1.77** |
| `attack_sweep` at 0.25 s | 1.81 left, 1.44, 0.37 | 1.86 left, 1.38, 0.47 behind | 0.51 left, 1.66, 0.77 |
| `stunned` start | 0.21 left, 1.41, 1.49 | 0.93 left, 1.33, 1.09 | 1.56 right, 0.49, 0.31 |

- In a charge the front of the gate is about 2.1 blocks ahead of the feet. Stop it that far short of a post or the wall, or the
  gate goes into it.
- The whistle is at 2.82 up, 0.74 forward at the end of its telegraph, and 2.24 up, 1.33 forward at the blow (0.1 s).
- Seated, the chest centre is 1.03 up and the head 2.41 up, against 1.63 and 3.03 standing.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `body` | `root` | 0, 14, 0 | — | chest, barrel, skirt, belt, collar; sash, buttons and cord are painted |
| `head` | `body` | 0, 38, 0 | — | face, nose, cap |
| `arm_left` | `body` | −15.5, 34, 0 | **60, 0, 0** | sleeve, epaulette, cuff, mitten, thumb |
| `arm_right` | `body` | 15.5, 34, 0 | 0, 0, 4 | the same |
| `leg_left` / `leg_right` | `root` | ∓6, 14, 0 | — | trouser and boot |
| `key` | `body` | 0, 27, 8 | 0, 0, 18 | shaft, glowing hub, two wings |
| `whistle` | `body` | 0, 29, −9 | — | whistle; the cord stays painted on the chest when it goes to the mouth |
| `box_1` | `arm_left` | −15.5, 15, 0 | −60, 0, 4 | the gate |
| `box_2` | `body` | 0, 34, 0 | 0, 0, −2.5 | both shoulder plates, back strap, work order |
| `box_3` | `head` | 0, 38, 0 | 0, −4, 2.5 | helmet with slit and lamp |

The left arm is held forward at rest and the gate turned back by as much, so the gate stands upright. Every animation keeps it
upright through both bones, so an arm pose changed in code or by hand needs the gate changed with it. Once the gate is gone
the same pose reads as a hand held up for "stop". `freed` and `happy` let the arm down.

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 3.0 s | loop | Key ticks round in six steps |
| `move` | 1.0 s | loop | Feet land at 0 and 0.5 s |
| `spawn` | 2.0 s | once | Grows in over 0.2 s, stamps at 1.4 s, gate up at 1.7 s |
| `telegraph_charge` | 1.1 s | hold | Paws at 0.45 and 0.65 s |
| `telegraph_again` | 0.6 s | hold | Starts from the skid pose, ends on the same pose as `telegraph_charge` |
| `attack_charge` | 0.4 s | loop | Feet land every 0.2 s |
| `telegraph_sweep` | 0.7 s | hold | |
| `attack_sweep` | 0.5 s | once | Contact at 0.15 s, swinging from its right to its left; the gate swings aside |
| `telegraph_whistle` | 0.9 s | hold | |
| `attack_whistle` | 0.6 s | once | Blow and stamp at 0.1 s |
| `skid` | 1.0 s | once | Starts on the charge pose |
| `stunned` | 2.0 s | loop | Key hangs, wings up and down |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's `box_*` on that tick |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Starts standing. Cap at 1.0 s, salute 1.75 to 2.15 s, top of the hop at 2.5 s |
| `happy` | 4.0 s | loop | Two waves in the first 2 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`. Sitting and hopping move `body` and both legs.
- `break` always ends on its feet with the left arm at rest, also after the last round.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the
  20 fps grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Measured in Blockbench every 0.05 s: while it is worn the gate never goes more than 2 px into the floor, except in the shaking of `break`.
  Boot corners dip up to 2 px in a stride.
- Looked at from the front, side, back, above and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.** In round 1 the gate hides much of the right arm winding up for a sweep when seen from straight ahead,
  so the white fan on the floor has to carry that telegraph.
