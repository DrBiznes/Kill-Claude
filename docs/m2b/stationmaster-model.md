# Stationmaster model

Built to the brief in [BOSSES.md](../BOSSES.md) §8, in the renovation style of the [Stargazer](stargazer-model.md) and the
[Hall Monitor](hall_monitor-model.md). Source `art/models/stationmaster.bbmodel`; runtime files `geo/entity/stationmaster.geo.json`,
`animations/entity/stationmaster.animation.json`, `textures/entity/stationmaster.png` and `stationmaster_glowmask.png`
(256×256, box UV). 75 cubes, 13 bones, 16 animations. Previews: [states](shots/stationmaster-model.png),
[poses](shots/stationmaster-poses.png).

Coordinates are Blockbench space: 16 px a block, origin at the feet centre, Y up, front −Z. The exported geo mirrors X, as on
the other enemies. "Left" and "right" are its own.

## The pole, the clamp and the coupling

| At rest | Pixels | Blocks |
|---|---|---|
| Middle of the amber pin | z 44.5, y 17 | **2.78 behind the middle, 1.06 up**, centred |
| Pin, height | y 9 to 25 | 0.56 to 1.56 up |
| Clamp's back plate, outside | z 39 | 2.44 behind |
| Furthest back of all (coupling knuckles) | z 47 | **2.94 behind** |
| Opening for the pole | z 12 to 36, 24 px wide | 0.75 to 2.25 behind |
| Back of the engine itself | z 12 | 0.75 behind |

- Made for a pole one block thick, centred 24 px (1.5 blocks) behind the middle.
- In `idle`, `move`, `spawn`, the attacks, their telegraphs and `yanked` the clamp stays still round the pole while the engine
  moves inside it. The pin moves about 1 px at most, so one fixed hit point does for all of them. In `spawn` this holds once it is down, from 1.0 s.
- In those animations the engine reaches z 14.8 at most, in line with the pole. The pole's face is at z 16 when it stands square to the engine. Turned 45°, its corner is at
  z 12.7 and goes up to 2 px into the engine's back in the hardest leans.
- **Lying down, the clamp turns with the engine, so a pole in its old place would run through the clamp's bars.** In `stunned` and `break` move the engine
  about 2 blocks forward from where it hung, so that the pole is behind z 47. The brief has the clamp stay on until the end,
  so it is back round the pole when it climbs again.
- Against `StationmasterEntity` as it is now: `POLE` (1.5) and the arena's one-block pole fit the model. `coupling()` gives
  1.25 up and 1.6 behind, which is inside the pole; the pin is at **1.06 up and 2.78 behind**. `YANKED` ends at `POLE` from the pole, so
  the clamp and the pole cross while it lies there; about **3.5** from the pole clears it.
- `stunned` has the pin 0.19 right, 1.32 up and 2.78 behind.

## Size

55 px (3.4 blocks) tall with the box on the funnel. 44 px wide across the arms. The boiler is 30 px wide. The cowcatcher reaches 28 px
(1.75 blocks) ahead of the middle.

## Bones

| Bone | Parent | Pivot | Rest rotation | Contents |
|---|---|---|---|---|
| `root` | — | 0, 0, 0 | — | empty |
| `body` | `root` | 0, 20, 0 | — | boiler, face, bumper |
| `funnel` | `body` | 0, 38, 0 | — | funnel and cap |
| `arm_left` / `arm_right` | `body` | ∓19.5, 25, 0 | 48, 0, 0 | cylinder, rod, hand |
| `wheel_1` | `body` | −16.5, 6, −8 | — | front left |
| `wheel_2` | `body` | 16.5, 6, −8 | — | front right |
| `wheel_3` | `body` | −16.5, 6, 7 | — | back left |
| `wheel_4` | `body` | 16.5, 6, 7 | — | back right |
| `box_1` | `body` | 0, 10, −14 | 0, 0, −2.5 | cowcatcher; the smile is under it |
| `box_2` | `funnel` | 0, 42, 0 | 0, 6, 3.5 | box with the lamp; the cap is under it |
| `box_3` | `body` | 0, 20, 0 | 0, 0, 2 | clamp |
| `coupling` | `box_3` | 0, 17, 39 | — | coupling and pin; hidden along with `box_3` |

## Animations

| Animation | Length | Loop | Notes for code |
|---|---|---|---|
| `idle` | 2.0 s | loop | |
| `move` | 0.8 s | loop | Climbing. Move the entity itself; the animation stays in place |
| `spawn` | 2.0 s | once | Comes down from 6 blocks above by itself, in place at 1.0 s, clamp snaps shut at 1.4 s |
| `telegraph_steam` | 1.0 s | hold | |
| `attack_steam` | 1.0 s | once | Blows 0.1 to 0.8 s |
| `telegraph_luggage` | 0.9 s | hold | |
| `attack_luggage` | 0.5 s | once | Slam at 0.1 s |
| `telegraph_whistle` | 0.9 s | hold | Funnel and cap rise and turn |
| `attack_whistle` | 0.6 s | once | Shrill until 0.4 s |
| `yanked` | 0.5 s | loop | Move the entity down the pole; the animation stays in place |
| `stunned` | 2.0 s | loop | Lies on its left side |
| `break` | 1.5 s | once | Starts on the `stunned` pose. Bursts at 1.0 s: hide that round's `box_*` on that tick. Upright at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Starts upright. Looks at its wheels until 1.2 s, tries them, top of the bounce at 2.35 s |
| `happy` | 4.0 s | loop | Tips its cap from 2.55 to 2.95 s |
| `death` | 0.6 s | hold | Ends at `root` scale 0 |

- Only `spawn`, `hurt` and `death` key `root`.
- The brief's round trip of the turntable when it is free has no animation of its own. `move` turns the wheels but strains upward; if that looks wrong
  on the flat, ask for a `roll`.

## Checked and not checked

- `geckolib_validate_model`: no errors, no warnings. A script over the exports confirmed names, lengths, loop modes, the 20 fps
  grid, that each telegraph ends on its attack's first pose, and that glowmask pixels match the texture.
- Pole clearance, pin position and floor contact measured in Blockbench every 0.05 s. On the ground nothing goes more than 3 px into the floor.
- Looked at from the front, side, back, above, below and 20 blocks away, with the box pieces hidden one after another.
- **Not seen in the game.** The pole's place and thickness are taken from the arena code.
