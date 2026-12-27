# The Keeper model

The figure from the Tutorial's window as a model of its own, to the brief at the end of [BOSSES.md](../BOSSES.md) §16. Source
`art/models/keeper.bbmodel`; runtime files `geo/entity/keeper.geo.json`, `animations/entity/keeper.animation.json`,
`textures/entity/keeper.png` and `keeper_glowmask.png` (64×64, box UV). 9 cubes, 6 bones, 4 animations. Previews:
[views](shots/keeper-model.png), [poses](shots/keeper-poses.png).

14 px high, the body 10 px wide and 8 deep with the apron. Same shape and size as in the Tutorial, so the change from one to the other at the end of
`freed` doesn't show. Where to spawn it is in [tutorial-model.md](tutorial-model.md).

Nothing on it glows: the glowmask is empty, and the renderer doesn't need a glow layer.

| Bone | Parent | Pivot | Rest rotation |
|---|---|---|---|
| `root` | — | 0, 0, 0 | — |
| `body` | `root` | 0, 2, 0 | — |
| `arm_left`, `arm_right` | `body` | ∓4.6, 8.5, 0 | 0, 0, ∓14 |
| `leg_left`, `leg_right` | `root` | ∓2.1, 2, 0 | — |

| Animation | Length | Loop | Notes |
|---|---|---|---|
| `idle` | 2.0 s | loop | Sways and breathes |
| `move` | 0.6 s | loop | Waddles, two steps a loop |
| `wave` | 2.0 s | once | Two small hops, waves with the right arm. Starts and ends in the rest pose, so it can be repeated |
| `sit` | 2.0 s | loop | Sits on the floor at the same spot, kicking its feet. For a seat, raise the entity to the seat's height |

It has no `hurt`, `death` or `spawn`: the brief asks for none.

`geckolib_validate_model`: no errors, no warnings. Nothing goes into the floor. **Not seen in the game.**
