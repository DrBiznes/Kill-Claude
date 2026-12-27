# The Terraces: landmarks, small places and easter eggs

Built 2026-12-27. Everything on the site list of [TERRAIN.md](TERRAIN.md) §3 that is no branch, no monument and no finale. The look follows
[STORY.md](../../STORY.md) §5a, the renovation §3.

| What | Where in the code |
|---|---|
| One call that builds all of it, `Grounds.build` | `rooms/content/onboarding/Grounds.java` |
| The Host Tower | `rooms/content/onboarding/HostTower.java` |
| Easter eggs | `rooms/content/onboarding/Traces.java` |
| Shared look: walls, tiled roofs, round windows, pillars, benches, beds, renovation | `rooms/style/Cottage.java` |

`Grounds.build` runs after `growth` and before `finds`, because the shrines' own paving lies on top.

## 1. The Host Tower

The landmark, and the backdrop of the finale. It answers every question, so it wears a **headset**. About 100 blocks high.

| Floor | y | What is there |
|---|---|---|
| Hall | 57 | The Keeper's desk under the stair, nobody at it: cold tea, a dead plant, *"Back in five minutes"*. Shelves of requests round the wall |
| Balcony | 84 | Half-way up the stair, open to the south over the lake |
| Study | 102 | Behind the face: one bed, a work table, and the smile from the wrong side |
| Loft | 112 | Up a ladder. One chair and **the context window** |

- **The face** turns its eyes to the nearest player in front of it. The finale swaps it with the stages `tower_face_off`,
  `tower_face_angry` and `tower_face_smile`; while it is not its own face, the eyes stop following.
- **Renovated:** a gray box half-way round the shaft, scaffolding, a door on the third floor, a work order by the way in.

## 2. The places

| Site | What it is |
|---|---|
| `entry` | A round terrace with the gate you came through, the four starting sets, the **request sign**, and two tidy flower beds. One has a gray slab poured over half of it |
| `welcome_arch` | *WELCOM* on banners. The last letter lies in the bushes to the right. Low on purpose: from the entry you see the tower's face over it |
| `combat_shrine` | A practice ring with six standing stones for cover. The shrine is in the middle, enemies come in at radius 9 |
| `mountain_shrine` | The shrine in front of the mountain, one to twelve, with its curled horn |
| `reroll_shrine` | A small round pavilion |
| `big_chest` | A plinth on paving |
| `shop` | Finished building, no trade yet. The sign says *Opening hours: after the renovation* |
| `keeper_walk` | A ring in the paving, flush, and a bench east of it |
| `gust_west`, `gust_east` | **Chairlifts** instead of launch pads |

**The shop, for whoever writes the trade.** Goods stand in the empty blocks (56, 58, 8), (56, 58, 12) and (56, 58, 16), over chiseled
sandstone; `Grounds.SHOP_DISPLAYS` has them. The counter is at x 59, z 9 to 15, front to the west. The sign on it at (58, 57, 12) goes when it opens.

**Why chairlifts.** The way up is 70 blocks long. The game sends a player at most 3.9 blocks a tick of push, which carries 43. A zip line
goes both ways, can't miss, and shows from the shore that there is something up there.

| Lift | Below | Above |
|---|---|---|
| West, to the observatory | (-52, 57, -14) | (-62, 91, -84) |
| East, to the station | (54, 57, -36) | (56, 84, -90), not (62, -88): that is inside the station's plot |

## 3. Easter eggs

| Where | What | Gives |
|---|---|---|
| Past the playground (-132, -27) | **The first house Claude ever built**, signed Opus 3: dirt, with the door on the roof, and his poem inside | The poem |
| `lookout` | Lunch table for one. Use the lunch box | Four hearts, once for each player |
| `fishing_spot` | A line down into the clouds. Use the cauldron | Seven catches; the seventh is 5 Tokens for everyone |
| `spring` | *The source. It's open.* | |
| Everywhere | **Five smiles** | 2 Tokens each for everyone, 20 more for the fifth |

**The smiles are found by looking at them** for half a second, so the ones nobody can walk to count too.

| Smile | Where | Seen from |
|---|---|---|
| `doorstep` | The shop's paving | Right in front of it. The easy one, that tells you there are more |
| `cliff` | Beside the waterfall | The south shore, where the road reaches the lake |
| `peak` | A peak out in the clouds, south-west | The lunch table |
| `petals` | A bed of pink petals by the high road | The tower's context window |
| `pool` | The bottom of the spring's pool, glowing | The bank |

`cliff`, `peak` and `petals` are painted for one viewpoint: straight from there, stretched from anywhere else. `LevelChecks` fails if something is
built in the way of any of the five.

## 4. For the detail pass

- **Keep free:** the view from the entry over the arch to the face, and the five views in §3.
- The hall's ceiling at y 72 is plain, and so are the walls of the study at (-14, 102, -66).
- The shop's north and east sides (56 to 62, 57, 6) want barrels, a cart or a hedge.
- The practice ring could have a rack of wooden swords by its sign at (22, 47, 92).
- The chairlift ropes hang in the air without a wheel or a seat. A moving seat would be the nicest single addition.
- The mast tops at (-54, 65, -14) and (56, 65, -36) could carry a windsock.
- The first house stays as it is: only dirt, oak and a torch (STORY §1a).
- **Sounds:** a hum in the tower's study, a kettle in the shop, wind at the fishing spot.
