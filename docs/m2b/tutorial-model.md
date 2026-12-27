# The Tutorial model

Built to the brief in [BOSSES.md](../BOSSES.md) §16. Source `art/models/tutorial.bbmodel`; runtime files
`geo/entity/tutorial.geo.json`, `animations/entity/tutorial.animation.json`, `textures/entity/tutorial.png` and
`tutorial_glowmask.png`. 103 cubes, 25 bones, 19 animations, box UV. The texture is 512×512, because the large faces did not fit on
256; the pixel size is the same as on the other bosses. Previews: [states](shots/tutorial-model.png), [poses](shots/tutorial-poses.png).
The Keeper's own model is in [keeper-model.md](keeper-model.md).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own. Measurements below are in blocks from the entity's position.

## Handle, coupling and lamps

The handle and the coupling both face straight back. Middle of each:

| Pose | Handle: up / behind | Coupling's pin: up / behind | Front lamps: up / forward / to the side | Back lamp: up / behind |
|---|---|---|---|---|
| `idle` | **3.2 / 1.4** | **2.0 / 1.34** | **5.1 / 0.9 / 1.38** | **4.85 / 1.25** |
| `move` | 3.2 to 3.35 / 1.24 | 2.0 to 2.1 / 1.26 | 5.0 to 5.15 / 1.1 / 1.1 to 1.6 | 4.8 to 4.9 / 1.0 |
| `strain` | **3.5 to 3.6 / 1.0** | 2.3 / 1.15 | 5.1 to 5.3 / 1.3 / 1.2 to 1.5 | 4.9 to 5.0 / 0.8 |
| `yanked` | 2.5 to 2.6 / 2.2 to 2.3 | 1.4 to 1.5 / 1.8 | 5.0 to 5.1 / −0.3 to −0.6 / 1.2 to 1.5 | 4.5 / 2.4 to 2.6 |
| `stunned` | 2.3 / 1.9 | 1.1 / 1.7 | 4.2 to 4.6 / 0.3 / 1.0 to 1.7 | 4.1 / 1.8 |

- The handle's ring is 0.9 blocks across, the pin 1.0 high, a lamp 0.56 across.
- `lamp_1` is front left, `lamp_2` front right, `lamp_3` the back.
- Under each lamp sits a dead one on `box_3b`. Hiding `lamp_N` leaves dark glass behind, not a hole.
- The middle of the window is 1.9 up and 1.0 forward in `idle`; 1.4 up and 0.7 forward in `stunned`.

## Reach

**Stamp.** The right foot lands at 0.1 s, 0.8 blocks forward and 1.15 to its right. The boot ends 1.6 blocks forward and 1.85 to
the right. The rest of the 5.5-block disc needs a shock wave from the code.

**Pointer.** It pushes out like a telescope, down the middle of the line and onto the floor.

| Time | How far the tip reaches | Tip's height |
|---|---|---|
| 0.05 s | 1.9 | 1.5 |
| 0.1 to 0.25 s | **18.3** | 0.26 |
| 0.3 s | 14.0 | 0.8 |
| 0.35 s | 9.5 | 1.0 |
| 0.4 s | 4.9 | 1.2 |

- It leaves the hand roughly 2.5 blocks up and slopes to the floor, so it is about 1.4 up half way along.
- The model's own bounds are far smaller than this. Widen the entity's culling box while `attack_pointer` runs, or the stick
  vanishes when the body is off screen.

## The end: where the Keeper goes

| Time in `freed` | What happens |
|---|---|
| 1.0 s | The door starts to open; wide open at 1.3 s |
| 2.4 s | The Keeper lands, 2.0 blocks in front |
| 2.85 s | A hop to **2.5 blocks straight ahead, on the floor**, turned round to face the Tutorial. There at **3.0 s**, and they look at each other |
| 3.55 to 3.85 s | Turns to face away from the Tutorial, the same way it faces |
| 3.75 to 4.95 s | Both wave |
| 5.0 s | Stands in the rest pose, same place |

Spawn the `keeper` entity when `freed` ends: 2.5 blocks ahead, with the Tutorial's own yaw, in `idle`. Both have the same size.
`happy` hides the Keeper by scale 0, so start it on the same tick.

## Size

86.7 px (5.4 blocks) with the cabinet, 91 px with the bell. The body is 44 px wide, 4.1 blocks over the arms. The pointer stands beside its
right arm.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `body` | `root` | 0, 14, 0 | — | belly, bow, the lit room behind the window |
| `leg_left`, `leg_right` | `root` | ∓9, 14, 0 | — | legs, feet |
| `head` | `body` | 0, 58, 0 | — | head, screen |
| `bell` | `head` | 0, 80, 0 | — | bell |
| `arm_left` | `body` | −25, 50, 0 | 0, 0, −6 | arm |
| `arm_right` | `body` | 25, 50, 0 | 14, 0, 6 | arm |
| `pointer` | `arm_right` | 26, 22, 0 | 150, 0, −6 | grip. Extra to the brief, like the next two |
| `pointer_rod` | `pointer` | 26, 22, 0 | — | the part that stretches |
| `pointer_tip` | `pointer_rod` | 26, −18, 0 | — | brass tip, undoes the stretch |
| `keeper` | `body` | 0, 24, −8 | — | the Keeper |
| `keeper_arm_left`, `keeper_arm_right` | `keeper` | ∓4.6, 32.5, −8 | 0, 0, ∓14 | arms, extra, for knocking and waving |
| `door` | `body` | −13, 31, −16 | — | glass and frame; +Y opens it |
| `handle` | `body` | 0, 52, 16 | — | handle |
| `coupling` | `body` | 0, 32, 16 | — | coupling and pin |
| `lamp_1`, `lamp_2`, `lamp_3` | `head` | ∓22, 82, −14; 0, 78, 20 | — | lamps |
| `box_1a`, `box_1b` | `leg_left`, `leg_right` | ∓9, 4, 0 | — | boots |
| `box_2` | `head` | 8, 68, −15 | 0, 0, −2 | shutter over the right half of the screen |
| `box_3a` | `door` | 0, 31, −18 | 0, 0, 2 | bars |
| `box_3b` | `head` | 0, 66, 0 | 0, 0, 1.5 | cabinet, dead lamps, work order |

Hide `handle` and `coupling` unless the lesson uses them.

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 3.0 s | loop | The Keeper knocks on the glass from 0.8 to 1.4 s |
| `move` | 1.0 s | loop | Feet come down at 0 and 0.5 s |
| `spawn` | 3.0 s | once | Up out of the floor by 1.0 s, waves from 1.4 s, lamps on at 2.05, 2.15 and 2.25 s, the wave stops at 2.2 s |
| `telegraph_stamp` | 0.9 s | hold | Its right foot |
| `attack_stamp` | 0.6 s | once | Down at 0.1 s |
| `telegraph_pointer` | 0.8 s | hold | |
| `attack_pointer` | 0.6 s | once | Out from 0.1 to 0.25 s. Don't turn the entity meanwhile |
| `telegraph_questions` | 0.9 s | hold | The flicker of the screen is for code |
| `attack_questions` | 0.6 s | once | Head forward at 0.1 s: first ring |
| `telegraph_charge` | 1.1 s | hold | Two scrapes |
| `attack_charge` | 0.6 s | loop | |
| `strain` | 1.0 s | loop | |
| `yanked` | 0.5 s | loop | Arms go round once per loop, so their end values are 360° on |
| `stunned` | 2.0 s | loop | |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's `box_*` on that tick. Ends in the rest pose |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 5.0 s | once | See above |
| `happy` | 4.0 s | loop | Door open, waves from 0.3 to 1.3 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

Only `spawn`, `hurt` and `death` key `root`.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the 20 fps
  grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Measured in Blockbench every 0.05 s: outside `spawn`, nothing goes more than 2 px into the floor.
- Looked at from the front, side, back and 25 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.**
