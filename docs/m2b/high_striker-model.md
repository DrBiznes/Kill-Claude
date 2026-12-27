# High Striker model

Built to the brief in [BOSSES.md](../BOSSES.md) §12, in the same renovation style as the other bosses. Source
`art/models/high_striker.bbmodel`; runtime files `geo/entity/high_striker.geo.json`, `animations/entity/high_striker.animation.json`,
`textures/entity/high_striker.png` and `high_striker_glowmask.png` (256×256, box UV). 55 cubes, 11 bones, 17 animations. Previews:
[states](shots/high_striker-model.png), [poses](shots/high_striker-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own.

## The pad

| | Pixels | Blocks |
|---|---|---|
| Middle | z −40, centred | **2.5 in front of the entity** |
| Top | y 6 | **0.375 up** |
| Radius, bottom disc | 24, y 0 to 4 | 1.5 |
| Radius, raised disc with the ring | 21, y 4 to 6 | **1.31** |
| Glowing ring | 11.5 to 15.5 from the middle | 0.72 to 0.97 |

- Both discs are stepped, so the edge is up to 1.5 px outside or inside the circle.
- The pad only moves in these: `attack_hammer` (hops 3 px at 0.2 s), `strain` and `freed` (dips when patted), and `yanked`, where it is pressed flat
  to 2 px (0.13 blocks) all the way through. In every other animation its top is exactly at 0.375.
- It is under `root`, so it turns with the entity.

## The hammer

| | Middle of the mallet's head | Furthest point, with the steel block |
|---|---|---|
| Rest | 1.5 right, 0.65 up, 1.05 forward | 1.7 forward, 2.0 right |
| End of `telegraph_hammer` | 1.8 right, 3.6 up, 0.35 behind | 4.1 up |
| `attack_hammer` at 0.1 s, on the floor | **1.6 right, 0.65 up, 1.35 forward** | **2.0 forward, 2.2 right** |

The bare mallet reaches 1.9 forward and 2.05 right. The mallet itself covers 2 blocks, so the 5 block disc has to be a shock wave from the code,
starting where the mallet lands.

## Size

104 px (6.5 blocks) to the top of the bell's bracket, 40 px to the awning. The booth is 34 px wide, 38 px at the awning. With the pad it reaches 4 blocks
forward and 1.1 back. The clamp is 36 px wide, its weights between 3.1 and 4.3 blocks up.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `body` | `root` | 0, 8, 0 | — | booth, face, nose, awning, four feet |
| `pad` | `root` | 0, 0, −40 | — | both discs and the hose to the booth |
| `board` | `body` | 0, 40, 12 | — | board, rail, bracket |
| `puck` | `board` | 0, 42, 8 | — | the puck; it reaches the bell at +52 px |
| `bell` | `board` | 0, 102, 8 | — | the bell |
| `arm_left` | `body` | −20, 30, 0 | 10, 0, −8 | arm and hand |
| `arm_right` | `body` | 20, 30, 0 | 40, 0, 12 | arm, hand, mallet; the head stands on the floor |
| `box_1` | `arm_right` | 20, 4, 0 | — | steel block over the mallet's head |
| `box_2` | `body` | 0, 26, −14 | 0, 0, 2.5 | shutter with the lamp; hides the whole face |
| `box_3` | `board` | 0, 60, 8 | 0, 0, −3 | clamp, two weights, work order. The puck passes between its front plate and the board |

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 2.0 s | loop | Mallet taps the floor at 0.85 and 1.2 s |
| `move` | 0.8 s | loop | Waddles, a step at 0 and 0.4 s |
| `spawn` | 2.0 s | once | Drops in from 7.5 blocks up by itself, lands at 0.5, 1.05 and 1.25 s |
| `telegraph_hammer` | 0.9 s | hold | |
| `attack_hammer` | 0.6 s | once | Hits the floor at 0.1 s |
| `telegraph_pucks` | 0.9 s | hold | |
| `attack_pucks` | 0.5 s | once | Puck at the bell at 0.15 s |
| `telegraph_gust` | 1.0 s | hold | |
| `attack_gust` | 2.0 s | once | Blows from 0.1 to 1.7 s |
| `strain` | 1.0 s | loop | Pats the edge of the pad at 0.25 and 0.75 s |
| `yanked` | 1.0 s | loop | Puck leaves at once and hits the bell at 0.25 s: ring it then |
| `stunned` | 2.0 s | loop | |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's `box_*` on that tick. Ends in the rest pose |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Taps the pad at 1.15 s, bell at 1.4 s |
| `happy` | 4.0 s | loop | Beats time with hand and mallet at 0.45, 0.85, 1.25 and 1.65 s, a small ring at 2.75 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`.
- "Too low, and the puck stops halfway": there is no animation for that in the brief. `puck` can be moved in code, or ask for a `buzz`.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the 20 fps
  grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Measured in Blockbench every 0.05 s: nothing goes more than 2.3 px into the floor.
- At rest the steel block overlaps the edge of the pad by a pixel or two.
- In `happy` the left hand and the mallet beat time together but do not touch: the arm is too short.
- Looked at from the front, side, back and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.**
