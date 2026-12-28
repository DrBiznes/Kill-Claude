# The Terraces: layer 1's land and site list (v0.1)

Written 2026-12-27 from the user's ask: rebuild layer 1's main area in stages, terrain first, then separate
builders, then one detail pass. **This is the terrain.** Look and theme come from [STORY.md](../../STORY.md) §5, which the
user has not approved yet, so every block choice sits in one file.

| What | Where |
|---|---|
| The level, id `terraces` | `rooms/content/onboarding/Terraces.java` |
| Blocks, trees, flowers, lamp | `rooms/style/Garden.java` |
| The terrain tool, reusable for other layers | `rooms/sculpt/Land.java` |
| Reserved places | `Terraces.PLOTS`, checked by the game test `levelsAreSound` |
| Grass, water and sky colours | `data/killclaude/worldgen/biome/terraces.json` |
| Sea of clouds | `client/sky/CloudSea.java` |

Walk it: playground, **Play a run**, button **The Terraces**. Use a render distance of 18 or more, or the peak fades out.

## 1. The calls

- **One map replaces both the Plateau and the Campus.** One place you remember beats two you don't, and every hour of building
  goes into it. It keeps the best of both: the Plateau's height and clouds, the Campus's tower and dome. Runs still differ by
  which two of the six handmade branches are open beside The Firework Shed, by the shed's own layout, and by chests, shrines and loot.
- **Runs use this map only.** The Plateau and the Campus are deleted.
- **All branches have their own fixed door,** the six handmade ones in a ring round the lake, so a branch is a place and not a lift.
- **The lake is the finale's arena.** The bed is the floor; the water is a stage.
- **Silhouette:** a pale mountain with a horn that curls over at the tip.

## 2. The shape

x is east, z is south, all in the level's own coordinates (`y` is a floor block; feet are one higher). You arrive in the
south at the bottom and look north and up. About 310 blocks across, open to the clouds in the south.

| Shelf | y | What is there |
|---|---|---|
| Doorstep | 38 | Entry, two lookouts |
| Lawn | 46 | First chests, combat shrine, Load Test (west), Greenhouse (east) |
| Shore | 56 | Lake and monument, Host Tower, shop, shrines |
| Shoulders | 67 | Containment (west), Drop Tower (east) |
| Station | 82 | Moving Parts (north-east) |
| Clifftop | 90 | Line of Sight (north-west) |
| Spring | 96 | The source, and a rock bridge over the fall |

**Roads** make one loop, up one side and down the other, with the lake in the middle and a way up to it from the south, west and east.
**Water:** spring (32, -113), fall at (36, -91), pool, lake, out in the south-west, a small fall, the harbour basin, off the edge at (-84, 118).

## 3. Site list

Every plot is flat, empty and at the end of a road. **When you build on one, add its id to `Terraces.BUILT`**, or the level check
reports your building. Build in your own file with one call from `Terraces.build`, after `growth`.

| Plot | x, z | Floor y | Radius | Front faces | Road ends at (feet) | For |
|---|---|---|---|---|---|---|
| `entry` | 10, 128 | 38 | 11 | north | 9, 39, 115 | Where a run starts. You pick your class in the hub, not here. Wants the request sign and a landing worth arriving on. Five identical birches stand beside it on purpose (STORY §3) |
| `welcome_arch` | 0, 88 | 46 | 6 | south | 0, 47, 95 | The arch that reads *WELCOM*, over the middle road. Keep the road open, at least 7 wide |
| `host_tower` | -14, -66 | 56 | 23 | south | -10, 57, -41 | The Host Tower: the Keeper's desk, and the backdrop of the finale. Its face looks south over the lake. Free up to y 200 |
| `keeper_walk` | 0, -41 | 56 | 3 | north | 3, 57, -40 | Where the freed Keeper walks off. On the shore path, so nothing solid: a mark, a bench beside it |
| `load_test` | -78, 62 | 46 | 22 | east | -54, 47, 66 | Harbour warehouse. The stream widens into a basin just south-east of it, from about (-58, 81) on: put the quay there |
| `containment` | -106, -6 | 67 | 24 | east | -80, 68, -6 | Walled playground, on the western shelf under an old cherry |
| `line_of_sight` | -78, -98 | 90 | 18 | south | -76, 91, -78 | Observatory. The cliff behind it (north) is meant to be cut into; the horn stands over it |
| `moving_parts` | 78, -98 | 82 | 20 | south | 72, 83, -76 | Garden station. The cliff to the north and east is meant for its tunnel |
| `drop_tower` | 107, -26 | 67 | 28 | west | 77, 68, -30 | Fairground tower and pool. Tower centre at (107, -35): the pool lies south of it, z -26 to -2. Clear up to y 190; 8 deep is fine |
| `greenhouse` | 86, 68 | 46 | 32 | west | 40, 47, 68 | The dome. Its stairs run west to x 43 and that strip is flat too (radius 7 round (48, 68)). 13 below the floor is free: the ground is hollow under its skin |
| `firework_shed` | 48, 126 | 38 | 8 | west | 31, 39, 126 | The Firework Shed, away from everything that could burn. Nothing behind it but clouds |
| `combat_shrine` | 32, 88 | 46 | 11 | west | 19, 47, 86 | Open ground, first fight before any branch. `Finds.combat(..., 32, 88, 47, 9, WEST)` fits it |
| `mountain_shrine` | -40, -32 | 56 | 5 | east | -33, 57, -27 | Challenge of the Mountain, in view of the lake |
| `reroll_shrine` | 38, 36 | 56 | 4 | west | 33, 57, 32 | weapon shrine, in view of the old cherry on the shore |
| `shop` | 56, 12 | 56 | 8 | west | 46, 57, 11 | The shop |
| `canteen` | -9, 69 | 46 | 5 | south | -8, 47, 77 | The food stand |
| `garden_shed` | -25, 65 | 46 | 6 | south | -25, 47, 72 | The locals' shop ([../../LOCALS.md](../../LOCALS.md)) |
| `big_chest` | 40, -24 | 56 | 4 | west | 35, 57, -22 | The free chest that opens on the first wool (`site.bigChest`), in view of the monument |
| `gust_west` | -52, -14 | 56 | 2 | east | -48, 57, -14 | Chairlift ([SITES.md](SITES.md)) up to the observatory, about (-62, 91, -85) |
| `gust_east` | 54, -36 | 56 | 2 | west | 50, 58, -34 | Chairlift up to the station, at (56, 83, -81) |
| `lookout` | -52, 124 | 38 | 6 | east | -44, 39, 124 | Lunch table for one, under the oldest cherry, over the clouds |
| `fishing_spot` | -148, 14 | 67 | 2 | east | -143, 68, 13 | End of a rock spit over the clouds |
| `spring` | 16, -122 | 96 | 5 | south | 14, 97, -115 | The source of all the water, highest place you can walk to by road |

**Chest spots** (radius 2, at least three high free; `chest_<n>`). A run uses about ten of the 34 ([LOOT.md](../../LOOT.md)); three of the five plain ones nearest the combat shrine always hold small chests.

| n | x, z | Floor y | Reach | Faces |
|---|---|---|---|---|
| 1 | 14, 76 | 46 | plain | south |
| 2 | -14, 82 | 46 | plain | east |
| 3 | 34, 116 | 38 | plain | west |
| 4 | 30, 66 | 46 | plain | south |
| 5 | 44, -12 | 56 | plain | west |
| 6 | -44, 14 | 56 | plain | east |
| 7 | -32, 92 | 46 | detour | north |
| 8 | -104, 30 | 67 | detour | east |
| 9 | -124, -36 | 67 | detour | east |
| 10 | 122, 8 | 67 | detour | west |
| 11 | 106, -90 | 82 | detour | west |
| 12 | -44, -112 | 90 | detour | south |
| 13 | 58, 118 | 38 | detour | west |
| 14 | 44, -92 | 56 | hidden | south |
| 15 | -48, -128 | 109 | hidden | east |
| 16 | 86, 122 | 32 | hidden | west |
| 17 | -54, -136 | 189 | hidden | south |
| 18 | 44, -136 | 118 | detour | south |
| 19 | 116, -120 | 118 | detour | south |
| 20 | -100, 84 | 46 | detour | east |
| 21 | -16, -92 | 56 | detour | south |
| 22 | -118, -104 | 117 | detour | east |
| 23 | 54, -86 | 82 | detour | west |
| 24 | -62, 28 | 46 | plain | east |
| 25 | 18, -54 | 56 | plain | east |
| 26 | 54, -58 | 56 | plain | north |
| 27 | 92, -54 | 67 | detour | south |
| 28 | -98, -84 | 90 | detour | south |
| 29 | 52, 46 | 46 | plain | east |
| 30 | -74, 92 | 47 | plain | east |
| 31 | 138, -22 | 67 | detour | west |
| 32 | -96, -52 | 67 | detour | east |
| 33 | 12, -84 | 56 | plain | south |
| 34 | -42, -64 | 56 | plain | south |

14 is behind the waterfall, 15 on the ledge under the horn, 16 on a shelf below the east meadow.

What stands on the sites that are no branch: [SITES.md](SITES.md).

## 4. The lake and the finale

Built: `rooms/content/onboarding/FinaleArena.java`, sizes agreed with the boss work (`docs/BOSSES.md`, The Tutorial). It has no plot
of its own, because the lake was never one. **In the story:** the First-Day Assembly, a round theatre Claude made for greeting newcomers. It lies
under the lake because the renovation had no use for it.

| Part | Where |
|---|---|
| Bed | Radius 26 round (0, 0), y 46, plain, two dark ring seams at 13 and 20.5, and a smile inside the inner one |
| Wall | 8 up. Sixteen bays between pillars: steps on the four compass sides, a round window on each diagonal, eight gates in between |
| Gates | 3 wide, 3 high. Birch bars until the fight starts. Enemies come out of them |
| Seats | The shelf at y 54, out to radius 33, under one block of water, with two curved rows of benches |
| Water | Top at y 55, shore at y 56 with a stone edge |
| Piers | 3 × 3, 5 high, at radius 17 on the diagonals, tops flat for Hookshot points |
| Island | Radius 9, floor y 56. The monument stands on it. Nothing hangs over it or over the bed |
| Boardwalks | 4 wide, on the four compass sides |
| Bell stand | Over the north boardwalk at z -12, just off the island |
| Colonnade | Four roofs at radius 33 to 39, to either side of the west and east boardwalks. North and south stay open for the view |

**How it starts.** With two wools in, the party stands on the island and rings the bell. The first ring only asks if you are sure, because a third
wool can't be placed afterwards. It also refuses while somebody still carries one. Then the monument and the boardwalks go, and the island rides down as the water
drains, 7 seconds. The windows turn cold, the gates open, and the waves begin. Whoever climbs into the seats during the fight is blown
back in. Winning brings the steps back and warms every window.

Fights left running elsewhere on the map (the Drop Tower, the Greenhouse) are called off, unpaid, when the ride starts.

Until it is rung, the bell calls every 3 seconds: it swings, it can be heard over the lake, a column of light stands over it, and whoever is near is told to
right-click it. Claude's line for the second wool says so too (`killclaude.run.wool2.bell`): in the second playtest james stood on the island, read "the exam
is open, right under you", and saw a full lake. It can be rung from either side.

The robot checks after the ride that no water is left between the walls and that nothing hangs where the island was.

**For the boss:** `Site.examDelay` is the time from bell to fight. `Site.examBell` makes a finale start by hand; without it, walking into `examTrigger` does.

Stages: `lake_drained` (also dams the two streams; one layer at a time as `drain_<y>`), `island_bare` (what stands on it), `island_gone`, `walks_gone`
(with the bell stand), `steps_gone`, `steps_back`, `arena_fight`, `arena_won`. If the level has `tower_face_off`, `tower_face_angry` and `tower_face_smile`, the finale plays those too.

## 5. For whoever builds next

- The land is a skin about 7 thick and hollow inside. Cut into a cliff with `Halls.hall` or line what you carve.
- Cliffs lean and have ledges on purpose. Leave them visible above and beside a building.
- Keep the line from the entry to the tower's face clear: about 9 either side of a line from (10, 131) to (-14, -66).
- `land.top(x, z)` gives the ground anywhere, but only inside `Terraces.build`. Elsewhere use `s.top(...)`.

## 6. The detail pass

Done 2026-12-27, in `rooms/content/onboarding/Details.java` unless named otherwise. Layout and fights are as they were.

| What | Where |
|---|---|
| Roads have a pale kerb (`Garden.PATH_EDGE`), go on under the WELCOM arch, and have a path to the shrines, the shop, the big chest and both chairlifts | `Details.paths` |
| A lawn no longer grows over paths: `Cottage.lawn` leaves packed mud alone. That had eaten the practice ring's floor | `Cottage`, `BranchFronts` |
| No signposts at the forks: the tracker and the map show the way (ROOM_KIT §4c) | |
| Beds of one colour between lake and ring road, azalea over the cliff rims, benches with a lantern | `Details` |
| The arch has a round opening, a timber beam and something growing up its good side | `Grounds.arch` |
| **Moving:** the carousel turns and can be ridden; the chairlifts run all the time | `BranchFronts.carousel`, `Grounds.lifts` |
| The waterfall comes all the way down in front of its cave. It used to end on a ledge, and whether the game hid the cave was luck | `Terraces.grotto` |
| Mist where falls land, made by each client | `client/fx/Spray`, `Terraces.SPRAY` |
| Timber on the inside walls of the Host Tower | `HostTower.timber` |
| Hedge and barrels at the shop, straw dummies at the practice ring, a path round the play castle, a smile on the potting shed, sleepers where the track ends | |

The level check walks every road from end to end on its own paving (`Site.roads`): a hedge, a tree or a bed across one fails it (james, 2026-12-28, on the way to The Firework
Shed). Moving a road is a line in `Terraces.shape`.
Cameras `walk_1` to `walk_23` stand at eye height on the roads. Judge the map from those.

**Left over:**
- The crane and the train stand still. A physics set piece (ROOM_KIT §5a) is still owed.
- The lake's two stream mouths, (17, -31) and (-23, 25), want reeds or a low sluice.
- Lily pads cover the west half of the harbour basin.
- Windsocks on the mast tops (-54, 65, -14) and (56, 65, -36).
- Sounds: a hum in the study, a kettle in the shop, wind at the fishing spot. Nothing can be heard in a cloud session.

## 7. What worked, for the next terrain

1. Agree the footprints with the builders **before** shaping. Every size here came from another thread, and changing a number was free.
2. Terraces as overlapping blobs with steep edges read better than hills from noise. Real ledges come from pushing the cliff in and out by height.
3. Few rock colours in wide beds. Sprinkled mixes look like dirt from 50 blocks away.
4. Shape by looking: a throwaway ray tracer over the `Volume` showed 12 views in 20 seconds, against minutes for real screenshots. It is a proper tool now: `gradlew levelViews`.
