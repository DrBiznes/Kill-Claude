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
| Sea of clouds | `client/CloudSea.java` |

Walk it: playground, **Play a run**, button **The Terraces**. Use a render distance of 18 or more, or the peak fades out.

## 1. The calls

- **One map replaces both the Plateau and the Campus.** One place you remember beats two you don't, and every hour of building
  goes into it. It keeps the best of both: the Plateau's height and clouds, the Campus's tower and dome. Runs still differ by
  which three of the six branches are open (20 sets, against 4 and 16), and by chests, shrines and loot.
- **The old maps stay in the game until this one has its buildings.** `terraces` is in `Levels.DRAFTS`: no run picks it by itself.
- **All six branches have their own fixed door** in a ring round the lake, so a branch is a place and not a lift.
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
| `entry` | 10, 128 | 38 | 11 | north | 9, 39, 115 | Where a run starts. Has the plain starting pedestals now. Wants the request sign and a landing worth arriving on. Five identical birches stand beside it on purpose (STORY §3) |
| `welcome_arch` | 0, 88 | 46 | 6 | south | 0, 47, 95 | The arch that reads *WELCOM*, over the middle road. Keep the road open, at least 7 wide |
| `host_tower` | -14, -66 | 56 | 23 | south | -10, 57, -41 | The Host Tower: the Keeper's desk, and the backdrop of the finale. Its face looks south over the lake. Free up to y 200 |
| `keeper_walk` | 0, -41 | 56 | 3 | north | 3, 57, -40 | Where the freed Keeper walks off. On the shore path, so nothing solid: a mark, a bench beside it |
| `load_test` | -78, 62 | 46 | 22 | east | -54, 47, 66 | Harbour warehouse. The stream widens into a basin just south-east of it, from about (-58, 81) on: put the quay there |
| `containment` | -106, -6 | 67 | 24 | east | -80, 68, -6 | Walled playground, on the western shelf under an old cherry |
| `line_of_sight` | -78, -98 | 90 | 18 | south | -76, 91, -78 | Observatory. The cliff behind it (north) is meant to be cut into; the horn stands over it |
| `moving_parts` | 78, -98 | 82 | 20 | south | 72, 83, -76 | Garden station. The cliff to the north and east is meant for its tunnel |
| `drop_tower` | 107, -26 | 67 | 28 | west | 77, 68, -30 | Fairground tower and pool. Tower centre at (107, -35): the pool lies south of it, z -26 to -2. Clear up to y 190; 8 deep is fine |
| `greenhouse` | 86, 68 | 46 | 32 | west | 40, 47, 68 | The dome. Its stairs run west to x 43 and that strip is flat too (radius 7 round (48, 68)). 13 below the floor is free: the ground is hollow under its skin |
| `combat_shrine` | 32, 88 | 46 | 11 | west | 19, 47, 86 | Open ground, first fight before any branch. `Finds.combat(..., 32, 88, 47, 9, WEST)` fits it |
| `mountain_shrine` | -40, -32 | 56 | 5 | east | -33, 57, -27 | Challenge of the Mountain, in view of the lake |
| `reroll_shrine` | 38, 36 | 56 | 4 | west | 33, 57, 32 | Reroll Shrine, in view of the old cherry on the shore |
| `shop` | 56, 12 | 56 | 8 | west | 46, 57, 11 | The shop |
| `big_chest` | 40, -24 | 56 | 4 | west | 35, 57, -22 | The free chest that opens on the first wool (`site.bigChest`), in view of the monument |
| `gust_west` | -52, -14 | 56 | 2 | east | -48, 57, -14 | Chairlift ([SITES.md](SITES.md)) up to the observatory, about (-62, 91, -84) |
| `gust_east` | 54, -36 | 56 | 2 | west | 50, 58, -34 | Chairlift up to the station, at (56, 84, -90) |
| `lookout` | -52, 124 | 38 | 6 | east | -44, 39, 124 | Lunch table for one, under the oldest cherry, over the clouds |
| `fishing_spot` | -148, 14 | 67 | 2 | east | -143, 68, 13 | End of a rock spit over the clouds |
| `spring` | 16, -122 | 96 | 5 | south | 14, 97, -115 | The source of all the water, highest place you can walk to by road |

**Chest spots** (radius 2, at least three high free; `chest_<n>`). 1, 2 and 4 are the plain ones near the combat shrine.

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

**For the boss:** `Site.examDelay` is the time from bell to fight. `Site.examBell` makes a finale start by hand; without it, walking into `examTrigger` does.

Stages: `lake_drained` (also dams the two streams; one layer at a time as `drain_<y>`), `island_bare` (what stands on it), `island_gone`, `walks_gone`
(with the bell stand), `steps_gone`, `steps_back`, `arena_fight`, `arena_won`. If the level has `tower_face_off`, `tower_face_angry` and `tower_face_smile`, the finale plays those too.

## 5. For whoever builds next

- The land is a skin about 7 thick and hollow inside. Cut into a cliff with `Halls.hall` or line what you carve.
- Cliffs lean and have ledges on purpose. Leave them visible above and beside a building.
- Keep the line from the entry to the tower's face clear: about 9 either side of a line from (10, 131) to (-14, -66).
- `land.top(x, z)` gives the ground anywhere, but only inside `Terraces.build`. Elsewhere use `s.top(...)`.

## 6. Notes for the detail pass

Builders: add yours at the end, with a position.

- Roads are bare. They want kerbs, a bench or two, signposts where they fork: (0, 80), (0, 41), (41, -8), (-41, -2).
- Plots have a rough lawn. Whatever a building leaves over should get the grass and flowers of the land round it.
- Flower beds run in drifts by noise. The story wants some tidy beds of one colour by the entry, with a gray slab poured over part of one.
- **The smiles.** None are built. Good cliffs for a big one: the fall's right-hand wall at (62, 70, -72), seen from the lake, and the stack at (-190, 96), seen from the lookout.
- Mist and sound at the foot of the fall (36, 57, -84) and where the water leaves the island (-84, 118).
- The harbour basin has lily pads all over it. Clear them where boats or crates go.
- Nothing moves yet. This map still owes its physics set piece (ROOM_KIT §5a).

- **Finale arena.** Free for detail: the grass between the stone edge (radius 35) and the ring road on the north and south sides, where low beds of one colour
  would frame the view. Keep them under two blocks high. The edge is broken on purpose where the streams cross, at (17, -31) and (-23, 25): those two mouths want reeds or a low
  sluice. The renovated end of the colonnade is the north-east one, round (28, -23): gray roof, a column that stops short, scaffolding, a work order. Its window below is at (19, 50, -19).
  Leave the bed, the piers and the wall plain.

From the branch entrances ([ENTRANCES.md](ENTRANCES.md)):

- The Greenhouse has no smile yet. The potting shed's gable at (49, 53, 80) would fit one.
- The playground's yard (-106, 68, -6) has swings, a seesaw and a sandpit but no edges to its lawn. It could take a path round the castle.
- The west end of the station's track stops at (58, 83, -107) in plain grass. It wants a shed or a stack of sleepers.
- The road meets the front paving with a hard change of blocks at (-60, 46, 62), (72, 82, -76) and (78, 67, -30).
- Nothing moves: the crane (-68, 47, 79), the carousel (91, 68, -12) and the train (78, 83, -107) are the best candidates for it.
- The two launch pads land at about (-62, 91, -84) and (62, 85, -88). Both spots are free.

## 7. What worked, for the next terrain

1. Agree the footprints with the builders **before** shaping. Every size here came from another thread, and changing a number was free.
2. Terraces as overlapping blobs with steep edges read better than hills from noise. Real ledges come from pushing the cliff in and out by height.
3. Few rock colours in wide beds. Sprinkled mixes look like dirt from 50 blocks away.
4. Shape by looking: a throwaway ray tracer over the `Volume` showed 12 views in 20 seconds, against minutes for real screenshots. It is a proper tool now: `gradlew levelViews`.
