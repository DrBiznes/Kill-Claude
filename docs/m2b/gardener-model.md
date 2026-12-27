# Gardener model

Built to the brief in [BOSSES.md](../BOSSES.md) §14, in the same renovation style as the other bosses. Source
`art/models/gardener.bbmodel`; runtime files `geo/entity/gardener.geo.json`, `animations/entity/gardener.animation.json`,
`textures/entity/gardener.png` and `gardener_glowmask.png` (256×256, box UV). 76 cubes, 18 bones, 16 animations. Previews:
[states](shots/gardener-model.png), [poses](shots/gardener-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own.

## Where the heart of the bloom is

Middle of the heart in blocks from the entity's position. The heart is 0.75 blocks across, the whole bloom about 2.25.

| Pose | Up | Forward | To the side | Lowest petal |
|---|---|---|---|---|
| `idle` | 5.11 to 5.17 | 0.2 to 0.3 | up to 0.16 either way | 4.0 |
| `move` start | 4.70 | 1.58 | 0.10 left or right as it sways | 3.6 |
| End of `telegraph_lash` | 5.09 | 0.69 | 0.36 right | 4.0 |
| End of `telegraph_seeds` | 5.26 | −0.07 (just behind) | 0 | 4.5 |
| End of `telegraph_roots` | 4.22 | 1.05 | 0 | 3.3 |
| `strain`, up (0 and 0.5 s) | **3.82** | **2.29** | 0 | 2.95 |
| `strain`, gulping (0.25 and 0.75 s) | **3.67** | **2.43** | 0 | 2.66 |
| `stunned` | **0.92 to 0.97** | **2.4** | under 0.1 | 0.2 |

With the water four deep, the heart in `strain` is just under the surface and the lower petals are well in it.

## The lash

The pot swings round and the right leaf stretches to 3.6 times its length. The shears keep their size.

| Time | Furthest point, with shears | Bare leaf | Height there | Direction |
|---|---|---|---|---|
| 0.1 s | 6.9 | 6.4 | 1.2 | 67° to its right |
| 0.15 s | **7.9** | **7.5** | 1.0 | 50° right |
| 0.2 s | 7.85 | 7.5 | 1.0 | 33° right |
| 0.25 s | 7.8 | 7.5 | 1.0 | 16° right |
| 0.3 s | 7.8 | 7.45 | 1.0 | straight ahead |
| 0.35 s | 7.8 | 7.4 | 1.0 | 17° left |
| 0.4 s | 6.95 | 6.4 | 1.1 | 32° left |

- Distances are in blocks from the middle of the pot. The bowl's wall is at 9, so the last block needs leaves or particles from the code.
- It crosses the 70° fan from 0.2 to 0.4 s, from its right to its left. To hit people as the leaf passes, check them against the direction above.
- The leaf slopes from the rim, 2 blocks up, to about 1 block up at the tip. Swimming at the top of a full bowl clears it.
- The pot itself turns up to 82° for this and is back at 0.8 s. Don't turn the entity meanwhile.

## Size

About 101 px (6.3 blocks) to the top petal in the rest pose. The pot is 38 px wide, 42 at the rim and 33 high; 48 px with the collar. The leaves spread to about 2.8 blocks to
the left and 3.8 to the right with the shears.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `pot` | `root` | 0, 0, 0 | — | pot, face, rim, moss, straw hat |
| `stalk_1` | `pot` | 0, 32, 0 | — | lower half |
| `stalk_2` | `stalk_1` | 0, 54, 0 | — | upper half, with the knot that covers the bend |
| `bloom` | `stalk_2` | 0, 78, 0 | 20, 0, 0 | heart, cup |
| `petal_1` to `petal_8` | `bloom` | round the heart | 0, 0, 45° apart | a front and a back petal each. Extra to the brief, so that the bloom can close and open |
| `leaf_left` | `pot` | −18, 31, 0 | 105, 68, 0 | leaf with the watering can |
| `leaf_right` | `pot` | 18, 31, 0 | 105, −68, 0 | leaf |
| `box_1` | `leaf_right` | 18, 5, 0 | — | shears |
| `box_2` | `pot` | 0, 18, −20 | 0, 0, −2.5 | shutter with the lamp; hides the whole face |
| `box_3` | `pot` | 0, 10, 0 | — | concrete collar, work order |

A leaf is built hanging straight down from its pivot: X lifts it (90 is level), then Y turns it.

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 3.0 s | loop | |
| `move` | 2.0 s | loop | Bloom low and forward |
| `spawn` | 2.0 s | once | Drops 1.5 blocks into place by 0.25 s, stalk up at 1.15 s, bloom open at 1.65 s |
| `telegraph_lash` | 0.9 s | hold | |
| `attack_lash` | 0.8 s | once | See above |
| `telegraph_seeds` | 0.9 s | hold | |
| `attack_seeds` | 0.5 s | once | Open at 0.1 s: let the seeds go from the heart, 5.0 up and 0.9 forward |
| `telegraph_roots` | 1.0 s | hold | |
| `attack_roots` | 0.6 s | once | Slap at 0.1 s |
| `strain` | 1.0 s | loop | A gulp at 0.25 and 0.75 s |
| `stunned` | 2.0 s | loop | The dripping water is for code: from the heart, as in the table |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's `box_*` on that tick. Ends in the rest pose |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Starts upright. Sniffs at 0.85 and 1.05 s, pours from 1.8 to 2.45 s |
| `happy` | 4.0 s | loop | Pours to its left from 0.6 to 1.1 s and ahead to its right from 2.2 to 2.7 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`.
- In `freed` it waters the ground at its own foot, with the bloom looking on: the leaf can't reach over its own moss.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the 20 fps
  grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Measured in Blockbench every 0.05 s: nothing goes more than 2 px into the floor, except the shears in the slap of `attack_roots` (3 px).
- Looked at from the front, side, back, above and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.**
