# Building levels

How a level is written in code, checked and looked at. It describes **what exists**. What a layer should contain is in
[ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md); who builds which part is in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md).

There is no wall generator and no level editor. An agent sculpts every space in Java, looks at real screenshots, and does it again.

> The older plan, where rooms were baked to `.nbt`, is in [archive/ROOM_KIT_v0.2.md](archive/ROOM_KIT_v0.2.md). Its code (`rooms/bake`, `def`, `kit`,
> `shell`, and `content/dev`) still runs the dev test rooms and `roomBake`. **Never build a level with it.** The one class levels borrow is `kit/Mix`.
> Comments in that code cite sections that are gone from here (§4b, §4d, §7a, §7b, §11, §12): they mean the archived version.

## 1. How a level lives

```
build() in rooms/content/<layer>/   seeded, pure code, writes blocks and markers into a Site
        ↓  Levels.get(id)           off the server thread, once per game session (0.1 to 3 s)
Reachable, LevelChecks              every place can be reached and left again (game test)
        ↓
SiteStamper                         written into killclaude:run at the site's fixed origin, within a time budget per tick
        ↓
LiveSite                            the level during one run: doors, fights, bodies, stages, pits
        ↓  the run ends
only changed blocks are put back    the next run reuses the same blocks
```

- **A `Site` is one authored piece:** a main area with what stands in it, or one whole sealed branch.
- Coordinates are the site's own: x east, z south, y the block. "Feet" in a signature is the air block you stand in, one above the floor.
- **Seeded and pure.** The same code gives the same level every time. Take chance from `s.roll(x, y, z, salt)` or `Noise`, never from `Random` without a seed.
- **Each site has its own plot** in the run dimension, fixed in its constructor. Stay within a few thousand blocks of the origin: Sable calculates in
  32-bit floats. Taken today: the two maps at x 0, sealed branches at x 1024 and z 0, 384, 768, 1152.
- A first stamp of the biggest map takes about 10 s in a world, later ones 1 to 2 s.

### 1a. Work from big to small

1. **Massing.** Only the big shapes, plain blocks. Look at it from far, middle and near. Do you know what it is from its outline?
2. **Structure.** Floors, stairs, routes, doors, fights. It has to play before it is pretty.
3. **Detail.** Materials, light, props, signs. How much depends on the place: §3c.

Take pictures at each step and expect several rounds. A dull shape is not rescued by detail.

## 2. The layer's style

One package of shared parts per layer makes separate builders' work read as one place. STORY §4 and §5 say what it should look like.

| Where | What is in it |
|---|---|
| `rooms/style/Onb` | Layer 1's palettes (`Mix`), plants, trees, lamps, door frame, observation window, the face |
| `rooms/style/Halls` | Sealed rooms and corridors, gates, the entry lobby, the wool room, lifts, shuttles, turntables, crates, plates, tanks, hook anchors |

**Arrives with PR 20,** and is what new rooms should use. Details in `layers/onboarding/BRANCHES.md` §2 and §3:

| Where | What is in it |
|---|---|
| `rooms/style/Look`, `Looks` | What one place is made of. Set `s.look = Looks.RAILWAY` and every room, gate, lift, plate and lamp after it follows. Recolour a branch in one constructor |
| `rooms/style/Space` | `Space.build` empties a room and gives it posts, bays and a vault |
| `rooms/style/Props` | The small things: benches, awnings, clocks, flower beds, a renovation |
| `Halls.mouth` | Frames the opening where a passage enters a room |

### 2a. Palettes

- **Name materials, don't scatter blocks.** A `Mix` (`Mix.of`, `uniform`, `patches`, or a function of place and depth) is a named material, so a look
  is tuned in one place.
- Three main blocks, one accent, one plant, one light per world (STORY §4). Everything else is seasoning.
- Nothing you walk on may be ice, slime, soul sand or honey, unless that is the point of the place and it shows.
- **Fighting colours are reserved** where you fight: no orange, blue, purple, teal or red as light or trim there. Big in the terrain and on
  the skyline they are fine, as lava, ice or candy.

### 2b. Pieces

- A piece is a small function you call by hand: `Onb.lamp(s, x, y, z)`. Nothing places them for you.
- Every space of a layer uses that layer's door frame and lamp.
- A prop must never look like something you can use. Crates, plates, anchors, chests and buttons look the same in every world.
- **Pillars have a foot, a shaft and a top that carries something.** A flat stripe on a wall is not a pillar.
- A GeckoLib model may stand in where blocks can't do it. About five per layer at most.

### 2c. Depth

`s.depth` goes from 0 at a branch's door to 1 at its end. Palettes and plants answer to it, so you can tell how deep you are.

### 2d. The sky

Every world has a sky, a horizon and weather of its own: [SKIES.md](SKIES.md). They are drawn by `client/sky`, not built. A new world needs one class there. Time of day is one line in
`client/WorldTimes` (where the world stands, how high the sun is, what its sky is tinted with): sun, haze and light follow.

### 2e. Blocks of our own

**Decided** (james, 2026-12-27): "a like factory black a yellow diagonal stripe industrial block", "useful in puzzles and as a potential border", and "other designed border blocks more custom
texture blocks for you to use in the building phases". They don't want the stripe overused. The set and the rules are Claude's call.

All in `rooms/building/BuildingBlocks`. See them in the playground: **BLOCKS**, among the new things, beside the materials of The Terraces and The Sandbox.

| Block | In code | For |
|---|---|---|
| **Hazard stripe,** black and yellow diagonals | `HAZARD_STRIPE`, `HAZARD_STRIPE_SLAB`, `HAZARD_STRIP` | **It means "this part moves".** Lift edges, sliding walls, the rim of a floor that drops |
| **Edge strip** | `EDGE_STRIP_LIGHT`, `EDGE_STRIP_DARK` | The border of a platform or a path, in place of a row of slabs |
| **Panel** with a frame | `PANEL_LIGHT`, `PANEL_DARK`, `PANEL_SAND`, `PANEL_SLATE` (Cold Storage), `PANEL_BRASS` and `PANEL_VERDIGRIS` with rivets (free: made for The Cache) | Neighbours of one kind join into one large panel. Machine walls, puzzle boards |
| **Trim with a pattern** | `TERRACES` (flowers), `SANDBOX` (battlements), `COLD_STORAGE` (compass stars), `CACHE` (waves), each a band and a corner block | Door frames, the foot and top of pillars, a border let into a floor |
| **Clapboard** | `CLAPBOARD_WHITE`, `_RED`, `_OCHRE`, `_SLATE`, `_GRAY` | House walls in Cold Storage. The boards run on round corners |
| **Shingles** | `SHINGLES`, `SHINGLES_SNOWY`, each `.block()`, `.stairs()`, `.slab()` | Roofs in Cold Storage, bare or with snow |
| **Hull plate** and **sea glass** | `HULL_PLATE`, `SEA_GLASS` (joins like a panel) | Ship's iron and windows, free since The Cache left. `SeaView.window` and `.skylight` build a round window with a lit piece of sea behind it. Beside a drop it has to be `flush`, or its sill is a way round |
| **Clear glass** | `CLEAR_GLASS` (joins like a panel) | Glass that is big and should hardly be seen: a globe, a shop window |
| **Inset light,** neutral white | `INSET_LIGHT` (joins like a panel), `LIGHT_STRIP` | Light in a floor or a wall without a lamp |
| **Puzzle tile** | `PUZZLE_TILE.get().showing(Mark.OFF / ON / DONE)` | Line puzzles and plates (ROOMS §5), so that all puzzles speak one language. Each state has its own mark, not only its own colour |

**In a whole branch at once:** set `trim` in its `Look` (`style/Look`). Every wall, door frame and corridor mouth then carries the world's band. `deckRim` is the edge of its moving decks: the stripe, except in Moving Parts, where everything moves.

**Rules**

- **The stripe always means the same.** Players learn it once. So never as decoration, and at most one or two uses in a room.
- **Not on fight floors.** Its yellow is close to the orange that marks an attack.
- The diagonal runs on from block to block, round the corners of a wall and across slabs.

**Using them**

```java
s.box(x0, y0, z, x1, y1, z, BuildingBlocks.PANEL_DARK.get());                    // or in a Mix, like any block
Edges.border(s, BuildingBlocks.HAZARD_STRIP.get(), x0, feet, z0, x1, z1);        // round a rectangle of floor
Edges.outline(s, strip, Direction.DOWN, x0, y0, z0, x1, y1, z1, (x, y, z) -> …); // round any flat area; also on walls and ceilings
Edges.doorFrame(s, BuildingBlocks.TERRACES, x, feet, z, faces, width, height);   // posts, corners, lintel
BuildingBlocks.SANDBOX.along(Direction.Axis.X)                                   // one block of a band. Y stands upright
```

- **A strip lies in the cell in front of its surface,** one pixel thick, and nothing bumps into it: a player, an enemy or a crate goes over it as if it weren't there. It needs that cell to be free. On a moving deck
  it is one layer on top, so the body's box is one higher.
- **Panels join when the level is finished** (`Sculpt.connect`, which `Levels` calls). Look for a gap in a frame only at an inward corner: rectangles are what they are made for.
- `levelViews` shows panels without their frames. `roomShots` shows them as they are.
- **A new colour** is one line at the end of `art/blocks/building_blocks.py`, one in `BuildingBlocks` and its name in `building_blocks.json`. Every new world gets a trim of its own. Look at it on the plot before calling it done.

### 2f. The biome

**Decided** (james, 2026-12-27): layers and branches carry **normal Minecraft biomes**, "just for the metadata", so that biome fog mods and shaders work with them. **We make no biomes of our own.**

**Every layer, branch and hub names its biome in its brief.** `site.biome` puts it on every chunk of the `Site`. A sealed branch takes its world's biome unless it plays somewhere else, such as a cave.
No two worlds share one, or a fog mod can't tell them apart.

| World | Biome | |
|---|---|---|
| Onboarding | `cherry_grove` | Fresh green grass and turquoise water, nearest to what it has now. Compare with `meadow` in pictures |
| The Sandbox | `desert` | Dry: never rain |
| The Workshop | `basalt_deltas` | Brings drifting white ash and a gray haze |
| The Cookie Jar | `mushroom_fields` | |
| Cold Storage | `ice_spikes` | Open water freezes, see below |
| The parked deep (ROADMAP §3c) | `warm_ocean` | The clearest water. Free for a world under the sea |
| The Fine Print | `birch_forest` | Our own evening sky, no rain |
| The Server Farm | `sunflower_plains` | |
| The Gallery | `flower_forest` | |
| Floating Point (**Proposed**) | `meadow` | Crisp alpine green grass and clear bright sky; alternative `old_growth_spruce_taiga` |
| The finale: the road, the ruined hub | `windswept_hills`, as the hub before the win | |
| The hub | `windswept_hills` before the win, `forest` after | Built ([HUB.md](HUB.md)) |

First choices, Claude's call. A taken-over layer keeps its biome.

**What of a biome we keep**

| It brings | We | How |
|---|---|---|
| Id, temperature, whether it rains | **Keep.** This is what other mods and shaders read | |
| Colour of grass, leaves, water, sky, fog | **Keep, and choose blocks to go with it.** A look that needs another haze or light gets it in `client/RunSky`, for each world, never in a biome | |
| Particles, such as ash | Keep, if they don't hide a telegraph | Look at a fight |
| **Animals and monsters** | **Never** | Our own save switches spawning off by a game rule. A dedicated server doesn't, and until now only the empty biome saved us. So block it in code for all our dimensions |
| **Rain, snow, thunder** | **Off.** Weather is a choice of the level's builder | The weather cycle is off in our own save only. Force clear weather in our dimensions |
| **Freezing** | **Off** | In a cold biome open water turns to ice even without snowfall. It hangs on random ticks, so stop those in our dimensions. That also stops leaves falling and copper aging in a finished level |
| **Flowing water** | **Off in the run world** (`mixin/StillWaterMixin`) | Water and lava stay where a level puts them. A pool that thaws in Thaw ran out into the whole branch. So author falling water block by block (`Land.FALLING`), and fill every block a stage floods |
| **Music** | **Off.** Our own system decides (SOUND §3) | `SelectMusicEvent` |
| **Ambient sounds:** a loop in Nether biomes, and cave noises in dark places in nearly all | The loop may stay if it suits. Cave noises are off, except where a builder wants them | The sound thread |

**Atmospherics** and mods like it are something a player may install. We don't depend on it, copy from it or need it, and the game must look finished without. It is all rights reserved. Its page allows putting
it unchanged into a modpack with credit, and that is a question for the day we make one.

**Today:** The Terraces has a biome of our own, `killclaude:terraces`. The sealed branches are `minecraft:the_void`. The hub has its normal ones.

## 3. The tools

`rooms/sculpt`, no world access, so all of it can run in a test.

### 3a. Sculpt and Sdf

| Tool | Use |
|---|---|
| `Sdf` | Shapes: box, rounded, slabRound, sphere, ellipsoid, cylinder, cone, lathe, capsule, tube, torus, or your own function. Then `union`, `blend`, `cut`, `and`, `shell`, `grow`, `rough` |
| `s.fill`, `fillAir`, `carve`, `paint`, `room` | Put a shape in, only where it is empty, cut it out, change its material, make it a hollow with walls |
| `s.terrain(...)` | Ground from a height function: surface on the flat, rock on the steep |
| `s.paintTops` | Change the top layer: moss on ledges, paths |
| `s.box`, `set`, `clear`, `top` | Block by block |
| `s.flight`, `spiral`, `cable`, `ringRail` | Stairs, rails |
| `s.text`, `chat`, `workOrder` | Text and chat bubbles in the air (§4c). `sign`, `wallSign`, `hangingSign` where a real place has one |
| `Noise` | Smooth seeded noise for terrain and patches |

`Sculpt.connect()` runs by itself at the end: it joins panes and fences and stops leaves, vines and fluids from changing later.

### 3b. What makes it good

1. **One big idea,** readable from the silhouette. Each space has one thing that exists nowhere else.
2. **Three scales:** the mass, the structure on it, the small stuff. Quiet areas between busy ones.
3. **Walls have depth.** Nothing big is flat and one block thick.
4. **Light leads.** The brightest thing is where the player should go.
5. **Scale is for our movement.** Double jumps and slams want more room than a house has.
6. **Fights get calm floors.** Detail lives on walls and ceilings.
7. **Somebody was here.** It says something about who asked for this world (STORY).

### 3c. How much detail, and where

**Decided** (james, 2026-12-27, after the playtest): in the hidden branches "just the nicer walls are good enough", because "the special unique additions didnt really add much". "In the world built in ones they are good."

| Place | Detail |
|---|---|
| **Main area,** with every building front on it | Full. This is where the look of the world lives, with works in progress (below) |
| **Branch built into the map** (Drop Tower, Greenhouse) | Full, inside and out |
| **Hidden (sealed) branch** | **Good walls, posts, a ceiling, light, and stop.** One `Look` and `Space` with its bays give all of that. No unique props, no scenery behind windows, no easter eggs, no renovation set pieces. The time goes into the rooms, the puzzles, the fight and its boss |

- **Never saved on, anywhere:** what a player has to read. Attack warnings, puzzle parts and their state, edges you can fall off, exits, the way on. One big shape per room (§3b, 1) can be the puzzle or the arena itself.
- What stands in layer 1's hidden branches stays. Nothing is added to it.

**Works in progress** (**Decided**, james, 2026-12-27: "you are still building your worlds its just claude playing minecraft"). Every main area shows that Claude is not finished: scaffolding, a frame without walls, a roof half laid, a
chest and a crafting table beside it, a sign with a plan. Layer 1 keeps the ones it has. The rest is Claude's call:

- **Three to five in a world,** each a thing that would be nice when done. Not a mess, and never in the way.
- **Not to be mixed up with the renovation.** Claude's own: that world's blocks, tidy, warm light. The damage: a work order, flat gray over something finished, cold lamps, copies. **Scaffolding is Claude's** and no longer marks damage (STORY §3a).

## 4. What a Site can hold

Everything is a line on the `Site`. `rooms/level/Site.java` documents each one; this is the map.

| You want | Use |
|---|---|
| Where players arrive | `arrival("in", ...)`; every site needs `in`. A party stands two blocks apart beside and behind it (`ArrivalSpots`), so leave level ground there: a layer's map needs room for four, and a game test checks it |
| A way to somewhere else | `portals` with a `Portal`: party ones wait for everyone. `to` is an arrival, `wing:<slot>` or `back` |
| A fight | `fights` with a `Fight`: trigger box, doors to shut and open, spawns (`ground`, `air`, `turret`), threat budget, waves, elite |
| A door | `door(id, box, closed, startsShut)`, or `Halls.gate` |
| Something that changes: water, a bridge, the floor going | `stage(id, sculpt -> ...)`, then `LiveSite.stage(id)` and `unstage(id)` |
| Something to press | `interacts`, or a `Sensor` for stepping in or for a crate's weight. In a run any block works, whatever is in the hand. A block outside of one that listens for `RightClickBlock` has to be in the tag `clicked_in_a_fight` (buttons, levers, bells and the grindstone are), or melee weapons and spells swallow the click |
| A moving or loose thing | `body(...)`, usually through `Halls` (§5a) |
| A fall that puts you back | `pits` |
| A launch pad, a zipline | `launches`; `ZipLine.build(site, s, from, to, post)` (§4f) |
| A chairlift | `lift(...)` (§4e) |
| A Hookshot crossing | `hook(id, from, land, anchors...)` |
| An anchor that crumbles and falls, a sack that comes down | `weights` with a `Weight`, or `HookBranch.crumbling` and `sack`. `landed` says what happens where it hits (`rooms/hook/Weights`) |
| An orange handle for the Hookshot | `handles` with a `Handle`: what happens when it is pulled, and how long until it can be pulled again |
| A drawer: a platform that comes out when its handle is pulled, and goes back | `Drawers.add`. Leave its whole way free (`rooms/hook/Drawers`) |
| Wool, monument, big chest, weapon shrine | `wools`, `monument`, `bigChest`, `shrine`. With the monument work: `WoolStand.build` places a wool and `Monument.build` the monument, and both register themselves (`layers/onboarding/MONUMENT.md`) |
| Chests, spots, the finale | `chest(...)`, `pois`, `examSpawns`, `examTrigger`, `onExamStart` |
| Set up once per run, or when wool is placed | `onSetup`, `onWool` |
| A review picture | `camera(name, eye, look)` |

Arrives with PRs 13, 14 and 20: `supply(...)` for ammo, health and small piles of money, paid chests and shrines as entries on `Site`, bosses, and buildings that take a position,
as `DropTower.build(site, s, x, z, floor)`. Check `Site.java` before you add your own.

**Make a building movable.** Write it relative to a position and a floor height, never with fixed coordinates, so the ground can change under it.

### 4a. Routes the checker can't guess

It walks like a player: two blocks up, four across, ladders, water, stairs. Tell it the rest with `route` (one way) or `link` (both ways): a platform ride, a push, a dive.
Every such line is a promise nobody checks, so try it in the game.

### 4c. Text

**Decided** (james, playtests four and six, 2026-12-27): first "fewer signs and sign posts", then "there are too many text display entities now some should be vanilla signs like shop signs". So text is rare, and it comes in three kinds:

| Kind | For | Looks like |
|---|---|---|
| **A sign** | What would have one in a real place: a shop, a house, a lesson, a desk | Vanilla: `sign`, `wallSign`, `hangingSign`. No sign posts that point the way |
| **A chat with Claude** | What somebody asked for, beside what he built, and the request each world was built from | `s.chat`: two bubbles, the request on the right and his answer below it with his star. **Built** |
| **A renovation** | The same, where the culprit was at work (STORY §3) | `s.workOrder`: the answer takes the request wrong, and its star is **gray**. Never say so anywhere: players may notice |
| **Floating text** | What the game itself must explain and nothing else shows, one in a place | `s.text`: our dark box |

If the place explains itself, write nothing.

**In the hub** (**Decided**, james, 2026-12-28: "too many floating text messages in the hub only keep the most funny and best ones"): at most one thing floats over a building by itself. Everything else, drawn text included, appears when you look at it or stand within four blocks: a card over a worktable, a note at a case. One resident speaks at a time within earshot, and none while a screen is open. A speech bubble never shows through a wall (`client/SpeechBubble`).

```java
s.text(x, feet, z, "killclaude.sign.<level>.valve", 3);   // the game explains: our dark box
s.chat(x, feet, z, "killclaude.sign.<level>.turtle");     // the keys .ask and .reply
s.workOrder(x, feet, z, "killclaude.sign.<level>.order"); // the same, at a renovation
live.label("door", Component.translatable(...), 0xFAF9F5, at); // changes during a run; live.hide("door") takes it away
```

- **Where:** `x, feet, z` is the spot you would stand on. The text hangs there at eye level, turns to whoever looks, and shows from 20 blocks. It is hidden behind walls, so keep it two blocks in front of one.
- **It is a block** (`rooms/text`) that nobody sees, touches or bumps into. It fills the cell above `feet`: leave that one free. A level stamps it and puts it back like any other, in the hubs too.
- **Text that differs between players,** or has a picture in it, is drawn by its own renderer in the same box: `rooms/text/client/FloatingBox`. The miniature worlds do (HUB §4a).
- **One at a time.** If two can be read from one spot, one of them is too many. Names of places are the tracker's and the map's.
- **A chat:** the request in small letters without a full stop, as people type. The answer is one or two short sentences. Lines break by themselves.
- **A sign** cuts off what doesn't fit, without a word: about 15 letters to a line, 10 on a hanging one. The game test `signsShowEveryWord` measures them. A sign on a post says the same on both sides.
- **Look at them all:** `roomShots -Proom=level:<id>/texts`, or `/signs`, or `/signs/shop,desk` for some.

Texts and signs are translation keys, `killclaude.sign.<level>.1` and on. Four short lines at most. One that names a key or a button shows its cap: `%s` in the line and `Component.keybind`, never the name written out ([HUD_AND_UI.md](HUD_AND_UI.md) §1b).

### 4e. Chairlifts

`rooms/lift` runs a chairlift in any level: two wheels, a rope round them, and two-seat chairs that never stop. Whoever stands on the mat is picked up and is put down beside the
way at the other end. A jump throws you off with the chair's speed, sneaking lets you drop, and you can jump onto a chair that comes past.

```java
Lift lift = Lift.between("west", lowFeet, highFeet, support...);   // floor height at the middle of each wheel; supports are rope points over a tower
LiftStation.build(s, lift, bared);                                 // clears the way, then layer 1's stations and towers. Another world writes its own
site.lift(lift);                                                   // the rest comes by itself, routes included
```

- A station needs level ground 5 to each side and from 5 behind the wheel to `Lift.STATION` in front of it. There the floor must end: the rope starts to climb.
- The middles of the wheels and the supports belong on block centres. A beam goes one block above the rope, for the sheaves to hang from.
- Up to about 40 degrees looks right. A span hangs through by a fiftieth of its length.
- `LiftChecks` runs with the level checks: nothing in the way of chair, rider or rope, and both ends can be stood on and reached.
- Chairs are not entities. Both sides work out where they are from the game time (`LiftPath`), so a lift costs one entity and one more per rider. Speeds are constants there.
- Models and textures are ours, from `art/lift/chairlift_models.py`. The way the rope is drawn (`RopeMesh`) is adapted from Create Aeronautics, whose **code** is MIT and whose **assets are
  all rights reserved**: never copy a model or texture from it. The notice is in `META-INF/licenses/simulated-project.txt` and stays there.

### 4f. Two rules for every layer: fun to get around, and one thing that stands out

**Decided** (james, 2026-12-28), in place of the older rule that every world has one ride with a custom model:

1. **Getting around a layer is fun.** Crossing it is something you do, not a walk between places.
2. **Each layer has one unique thing that stands out.** "it could be a huge mob like a giant dragon or the block model chairlifts that combine getting around and the cool thing".

**One thing may do both,** as the chairlift does, and so far one does on every layer. It doesn't have to: a dragon asleep on a mountain is enough for the second rule, if the layer is fun to cross without it.

**For getting around** (james, 2026-12-28: "something cool like a zipline or launch pad or things like that to get around", "think about cooler ways to use physics not just moving platforms around this is a physics engine"):

- One ride per layer is enough. It needn't be a model of ours: launch pads, slopes, ropes and drops count too.
- A ride is quicker than walking, and good for something besides: loot, a short cut, a fight.
- **Physics should do something** that a platform on a path can't: tip, swing, throw, drag, float, break. A Sable body that only follows a line is a moving platform.

**For what stands out:**

- **Only this layer has it:** "not two replicas of the same thing". Look at the kinds in the table below first. The sled and the sand yacht were both a deck on a fixed track: that kind is used up.
- It is what you would tell a friend about: a creature, a machine, a place that does something. An ordinary building or a view isn't enough.

The rest of this section is Claude's call.

- **Both are chosen in the layer's brief, before the terrain,** with their size and place. The map is shaped round them: the chairlift works because there are cliffs.
- **Tried in the playground before the layer is built,** by a robot and by james. If it isn't fun there, it won't be in the layer.
- **What stands out does something,** and more than once: it takes you somewhere, or acts in the layer or in a fight. A thing to look at is an ornament.
- **It grows out of the layer's request and its toy** (STORY §4). Nobody should be able to move it to another layer.
- **A ride goes wrong gently:** you can always get off, nobody is stuck, it is back at its start for the next player, and it works for four.
- **Nothing depends on a ride** that can't be reached another way, unless it runs by itself as the chairlift does.
- The director may have one card for it (dev/DIRECTOR_HARNESS §7).

**Learning from other mods,** Create and Create Aeronautics above all: look at how their machines move, how chunky the parts are, how you see what drives what. **Then draw our own.** Never copy a model, texture
or sound. **Code only after reading that mod's licence,** file by file if need be, with its notice in `META-INF/licenses/`, as for the rope. In Aeronautics the code is MIT and all art is reserved. Every other
mod is unknown until someone has looked. We depend on neither.

So far one thing does both on every layer:

| World | Kind | What stands out, and gets you around | |
|---|---|---|---|
| **The Terraces** | Lift | The chairlift, up and down | Built, §4e. Nothing is added to it (james, 2026-12-28) |
| **The Sandbox** | Creature | **The sand turtle** (**Decided**, james, 2026-12-29). A hill behind the castle that gets up after the first wool and crawls round the whole north of the sandbox, with the big chest on its back. It carries you up to the corner seat, which nothing else reaches | Built, all blocks: `physics/turtle` and [its brief](layers/sandbox/TURTLE.md). It took the place of the sand yacht, which james found weak. No flying: Sable's licence is why we stay away from airships (research/SABLE.md §4) |
| **The Workshop** | Catapult | **The seesaw** (**Proposed**). A plank as long as a house over a log. Stand on the low end, somebody drops the anvil on the high one, and up you go. Alone, a rope lets the anvil go | A real body that tips and throws. Takes the place of the bellows, which was a launch pad with a picture on it |
| **Cold Storage** | Slide | **The ice slide** down the mountain. Up by hoist, then 600 blocks down on a loose sled, over the harbor, round the mountain and through it | Built, §4j and [its README](layers/cold_storage/README.md) §4a |
| **The hub** | Tube | **The mail tubes** (**Decided**, james, 2026-12-27; the paper plane later). Glass and copper tubes across the island, with request cards rushing through. Step in at a station and ride along | [HUB.md](HUB.md) §3 |

**Saved for later layers** (**Decided**, james, 2026-12-28). Take one of these for a new layer, not as a second ride for an old one:

- **A sand speeder** for a bigger, open desert, more like a mesa: a hover bike as in Star Wars, steered freely, no Sable.
- **A zipline** as a layer's own ride. Short ones inside a branch stay as they are.

**How every zipline is built** (james, playtest of 2026-12-28: "ziplines also need to be seriously improved in the sandbox and anywhere else we use them"): `ZipLine.build(site, s, from, to, post)` in `rooms/zip`, never by hand. It sets a post at either end (the upper one higher the steeper the line), a steel cable between their tops and a goal mark in the upper post. A trolley with a yellow bar waits on the cable; click it or the mark. You **hang** under the cable with both hands on the bar, start slowly, get faster the steeper it is (up to 30 blocks a second) and brake before the far post. Sneak lets go with the speed you had. Both sides work the ride out from the line, so it is smooth. `LevelChecks` fails a line that drags a head through rock. Try it: playground, ROPES, **Zipline**.
- **A glider.**

Later layers choose theirs in their brief.

### 4g. Physics toys

`physics/toys` holds things to roll, tip and ride (GAME_DESIGN §1b). They stand on the playground's PHYSICS TOYS plot. One call each, in `Toys`:

```java
Toys.barrel(level, at, Direction.Axis.X, owner);                      // lies along x, rolls along z
Toys.standingStone(level, base, Direction.SOUTH, 9, block, owner);    // tips over southwards and bridges a gap of 7
Toys.swing(level, seat, Direction.Axis.Z, 7, owner);                  // swings along z on 7 blocks of chain
```

| Toy | What it does | Give it |
|---|---|---|
| **Barrel** | Walk into it and it rolls, down steps of half a block too, and on for a long way on the flat. On a roll it hurts from 3 blocks a second on: at 5 it takes 18, and never more than 20. Players at most 6 | A lane with rails as high as it is, and something at the end that stops it |
| **Standing stone** | Two wide, one thick. Lean on its back and it goes over in about a second, faster with two. It grinds and dust marks where it will lie. It kills what is under it (up to 40, players at most 6), then it is a bridge two wide and one high | Level ground, or a gap at least 2 shorter than it is high. It falls one way only |
| **Swing** | Jump on, hold forward to swing higher, back to brake. Jump lets go and throws you on: a robot with a double jump came down 12 to 16 blocks past the beam, so make the landing long and as high as the start. For two | A beam on the block above its chains, nothing in the way 7 blocks to either side |

- The owner is the name they are tracked under: `PhysicsRegistry.remove(level, owner)` takes them away. **Not in a level yet:** `Site` gets its one line for each when the clean-up of `LiveSite` is through.
- **A run remembers nothing of them.** After a break they stand where they were built, a fallen stone too, so nothing may depend on one that has fallen.
- **For the director:** he sees who was crushed, by what and through whom (`PhysicsDamage.creditor`). He can put a bet on it. No low gravity where one of them is needed. (**Proposed**, not wired.)
- **A hinge jams** if a corner of the body turns against a block next to it. `SableBridge.assembleHinged` takes a shift for that: a twentieth of a block is enough.

**What hits a loose thing pushes it,** always through `physics/Push`: `at` for one hit, `cone` for a blade, `blast` for an explosion. A strength is mass times blocks per second, so light things fly and heavy ones stand; nothing gets faster than 12.
Weapons and spells call it from `combat/`; what each is worth is in `combat/LooseHits` (COMBAT_AND_ITEMS §2.7b).

### 4h. The sand yacht

**No layer has it any more:** the sand turtle took its place in The Sandbox (2026-12-29). It stays in the playground, and its `Rut` is the turtle's way too.

`physics/yacht`. The deck is a Sable body moved along a closed rut, so it can't get stuck or lost, and people stand, walk and fight on it. One call puts it in a world:

```java
Rut rut = new Rut(points, 0, 0.35, 0.69);        // the way, about a point a block, and where its landings are, as shares of it
Yacht yacht = Yacht.launch(level, rut, owner);   // lies at the first landing; PhysicsRegistry.remove(level, owner) takes it away
yacht.bell(pos, 1);                              // a bell at landing 1 calls it
```

| For the land | |
|---|---|
| **The yacht** | Deck 5 wide and 9 long, the mast 9 over it. The top of the deck is at the height of the way |
| **The rut** | A closed loop. It starts in the middle of a block, at a whole height, going south. `Rut.floor()` says how high the sand may be in each column; keep 11 blocks over it clear. `Rut.inTheWay(level)` must be empty: one jetty corner in the way threw a rider overboard |
| **How steep** | Up to 0.38 blocks a block was ridden. Not tried steeper |
| **Crests** | A wave of 25 blocks, 3 high, flies under full sail only. Flatter ones don't |
| **Bends** | The plot's tightest has a radius of 15. Not tried tighter |
| **Landings** | 18 level blocks each. The jetty is outside the rut, level with the deck, and leaves out every column of `floor()` |

- **Sail:** a third, two thirds, full: about 8, 14 and 20 blocks a second, more in a gust, which comes every 12 seconds. On the plot's 202 blocks a lap under full sail takes 11 seconds. Right-click the winch for more sail, sneak for less. With the sail down it runs on to the next landing it can stop at.
- **What it drags** (`Buried`, `Tow`): `yacht.buried(crates, digs)`. A crate lies in the sand beside the rut under a flag: white comes out under a third of the sail, orange under two thirds, red only under full sail. It then hangs behind the yacht as a body of its own and swings out in the bends. Stop at any landing and it breaks open. The rope you see is `Ropes.show`: a real one jerks the deck from under the crew, so `Tow.pull` does the work.
- **`Yacht.launch(..., home)`** makes it lie at another landing than the first. `Jetty.build` puts up a landing with its bell.
- **It comes back.** Five seconds without anybody aboard and it sails home alone; at another landing it waits half a minute. Whoever stands in its way is thrown aside, not hurt.
- **A run remembers only which crates were opened.** After a break it lies at home, so nothing may depend on where it was.
- **For the director** (**Proposed**, not wired): a gust when he likes, a bet on a lap. No low gravity while somebody is on it.
- **Not there yet:** a model of our own (it is made of plain blocks), enemies aboard.

### 4i. Sand that sinks and fills

`rooms/sand`. A round room whose floor is sand at any height, in quarters of a block, and wheels that move it. The Hourglass is made of three ([layers/sandbox/BRANCHES.md](layers/sandbox/BRANCHES.md)).

```java
SandGlass.author(site, s, new SandGlass.Shape("low", cx, cz, 75, 84, y -> 15, 0, RING, spout, 3, wheels));   // once the walls stand
SandGlass low = SandGlass.of(live, "low");
low.run(low.top(), 70);                              // fills in 70 ticks; run(0) empties at its own speed
low.onWheel((player, wheel) -> ...);                 // the wheels no longer act by themselves; null gives them back
```

- **It carries.** Whoever stands on it, or is in it, is on top of it. Falling onto it doesn't hurt. Tried up to about 3 blocks a second: a robot was never more than 2 blocks behind.
- **A wheel** turns when anything hits it, or on a right-click, for the whole party. Hang it no more than three blocks from where somebody can stand.
- **Leave the sand's room clear** from its lowest to its highest: only cells that are air belong to it.

### 4j. The sled

`physics/slide`. Nothing guides it: a free body on four springs that players steer. Walk onto it and you sit.

- **It waits.** An empty sled that `SledRun` or `FreeSled.set` puts somewhere is held exactly there until a player sits on it. Ice is ice, and four sleds left to themselves slid off the top (james, 2026-12-29).
- **What is seen** is a block and a half wide and three long, one model in its middle block (`art/models/sled.bbmodel`). Only that much bumps into things. The body is still fifteen blocks, three by five, for its weight alone: with them it turns and tips as james liked it. Its runners' springs stand 1.15 to the sides and 1.9 to the ends, as before.
- **Green helps, red is trouble,** on every ride. A `BOOST` is green ice with white arrows that run the way it pushes (`BoostBlock`). Whatever costs speed is marked red: a red ring goes along under each snowball. Nothing else on a slide is green or red.
- **Nothing hurts whoever sits on a sled** (james, 2026-12-31). The one danger is leaving the ice. Where there is ground round a slide, open it with `.strict()`: a sled that stands on anything else is put back, not only one that has fallen a long way.

```java
Chute chute = new Chute(List.of(new Point(x, y, z, half, Kind.OPEN), ...));   // the way down: banks itself, crosses over itself, GAP and BOOST for jumps
chute.build(foot, clear, setter);                                              // the ice
SledRun.open(level, chute, sleds, owner, snowballs).onFinish(...).onFall(...); // sleds at the top; SledRun.close(level, owner)
```

| For the course | |
|---|---|
| **How steep** | 0.13 is about 13 blocks a second, 0.45 gets to 20. Under 0.05 it slows down |
| **Width** | A half width of 5 to 6.5. The sled is 1.5 wide and its runners reach 1.15 to each side |
| **A jump** | A `BOOST` of 10 blocks, then up again by 1 or 2 over the last 9, then a `GAP` of 12. It flies about 30 blocks, so the ice beyond has to fall by 0.4 where it lands: flat ice there takes half its speed |
| **Open edges** | Only where falling is fair. A rider is put back a little before the place |

`-Ptests=sledRides` has robots steer it down every slide there is.

**Snowballs in the way** (`Snowballs`): at places you name one drops onto the ice 42 ahead of a ridden sled and rolls along in front of it. **A slide in empty space** is a class with a list of points on top of `rooms/content/cold_storage/hidden/sled/VoidCourse`: rails, coins, pins, a way back up and sleds for whoever fell come with it.

### 4j. A deck that tips

`physics/deck`. A floor that is one Sable body and turns about its long axis, which runs from west to east. Code decides how far, from who and what stands on which side, so it never swings about. The Toy Boat has four.

```java
TippingDeck.author(site, new TippingDeck.Shape("cargo", from, to, feet, 12));   // its floor of DeckModule.PLANKS, already sculpted
TippingDeck deck = TippingDeck.of(live, "cargo");
deck.tilt();                                         // degrees, above 0 when the south side is low
deck.swell(() -> 7 * Math.sin(t));                   // on top of what the weights ask for
deck.still(true);                                    // it has done its job
```

- **Room:** a deck of half width *w* dips by *w* / 5 at its edge at 12 degrees. The level check swings it all the way and names what is in its way. Give a small deck's gutter a pit that ends below its low edge.
- **On its planks feet slide** from 5 degrees on, slower than a walk; sneaking holds on. Loose blocks go from 2 degrees, so they show the way. `BossEntity` weighs nothing.
- **What is in the box of its blocks is fixed to it.** Loose bodies stand above the box and come after it in the level.
- **Flowers and grass in the bottom of the box that grow on the ground under it stay on the ground** (`SableBridge`). Taken along they broke and left their drops, as at layer 1's carousel. What grows on a block of the body goes with it.
- **Enemies walk on any body** (`physics/BodyNavigation`): straight at their goal and round what they bump into, because the path finder doesn't see a body's blocks. Not over gaps.
- **Who falls off is put back** by a pit, and the level has to say where to: `live.safeAt`, since a body is no ground it remembers. `BoatDecks` does both.

### 4k. Ropes and chains

**Decided** (james, 2026-12-28): **no slanted chains out of blocks.** Minecraft's chain only joins straight on, so a slanted one is a row of loose bits. This holds for
every world and every agent, and `LevelChecks` fails a level in which a chain block holds on to nothing at either end. Straight up and down, or straight along
between two blocks, the chain block is still right.

Everything else is a rope of our own (`physics/rope`), between any two points:

| | Built into a level | Tied during a run |
|---|---|---|
| Call | `s.rope(a, b, sag, look)` on the `Sculpt` | `Ropes.tie(level, owner, end, end, length, look)` |
| Ends | Two fixed points | `RopeEnd.at(point)` or `RopeEnd.on(body, point)`, in any mix |
| Does | Hangs, moves a little in the wind, and swings aside when somebody or a small body goes through it. No collision, holds nothing | A real rope in Sable's world. Slack until it is tight, then it pulls: a weight on a crane. `Ropes.show` is the same to look at and pulls nothing |
| Goes away | With the level | With its body, with `Ropes.cut`, or with everything of its owner (`PhysicsRegistry.remove`). Use an owner under `site/<id>` and every way out of a run cuts it |

- **Looks** (`RopeLook`): `ROPE`, `CHAIN` (as thick as Minecraft's), `HEAVY_CHAIN` (a ship's, half a block wide), `CABLE` (dark wire, for what must look tight).
- **`sag`** is how far the middle hangs below the straight line, in blocks. A tenth of the distance looks right; a line somebody slides down gets less. `RopeCurve.at` gives the points of the same curve.
- **Every end needs a block within 1.3 blocks of it,** on a face you can see. The game finds that block (`physics/rope/RopeAnchor`) and draws a **bolted iron plate with a staple** there, as wide as the rope asks, and one across the rope where it is tied to a body. An end written into the air is moved onto the nearest block when the level is built, and one that would go through a ceiling stops at it; the level check `ropeEnds` fails for any end still loose. Only the lower end of a rope that hangs straight down may be free. (james, 2026-12-28: the chains "arent attached to anything at the ends"; 12-29: still nothing, because the first plate was 4 pixels thick and only drawn within 0.3 of a block, which the hub gate's chains were not.)
- **Look at every end:** `roomShots -Proom=level:<id>/ropes` takes a close picture of both ends of every rope and chain in a level.
- A built rope needs one free cell on its way (air or water) and takes it when `connect()` runs, so what you build later in the same place doesn't matter. Don't let a rope pass through the box of a `Body`: the body would take that cell along.
- A rope only knows its ends. It hangs through a wall if you hang it through one; a tied one lies on the ground.
- Try them on the playground: **ROPES**.


### 4m. Yellow paint, and what can be pulled

**Decided** (james, playtest of 2026-12-28: "a new custom block we can use for goals everywhere our yellow paint"). Two blocks in `RoomBlocks`, for every layer:

- **`GOAL_MARK`**: yellow with a black target on top. It means *this is where it goes* (the place a trunk, crate or weight has to lie on) or *this is what you use* (the block in a zipline's post). Don't use gold, brass or wool for either, and don't use the mark for decoration.
- **`PULL_HANDLE`** (`PullHandleBlock.of(colour)`): a weight at the end of a chain, in the colour of what it moves, with arrows running down it. Every chain or rope that is pulled by a click ends in one. The click itself is still a `Site.Interact` on that block.

### 4l. Torpedo tubes

`physics/torpedo`. One line is one tube with its whole way through the air; it always lands in the same place.

```java
Tube tube = Tube.of("shelf", floor, land, 18);   // the block it stands on, the rider's feet at the end, and how far the way rises over the higher of the two
tube.build(set); tube.mark(set);                 // the tube, and the ring where it lets you off
Tubes tubes = new Tubes(List.of(tube), owner, torpedo -> torpedo.addTag(Site.RUN_TAG));   // tick it with the players who are near
```

- **How it goes:** walk into the back, a second and a half of pings, then off at up to 50 blocks a second. Sneak before the shot to get out; sneak in the air to jump off with the speed you have. One person a shot, the next one 3 seconds later.
- **At the end** you get off and the torpedo goes on by itself, as a loose Sable body: it skids, knocks over what is in its way and bursts after 2 seconds or at the first enemy. The burst does 24 to enemies, throws loose things about and never hurts a player.
- **For the land:** about 17 by 7 level blocks for the tube, 12 behind the landing for the torpedo. `tube.inTheWay(level)` must be empty; `VolumeView` reads a sculpted level. `TorpedoPlot`, the playground's, is the example: no world has tubes since The Cache left.
- **How it looks:** riveted iron, brass hoops and a copper head with two lamps, from `art/physics/torpedo.py`. It is four pieces of one block (`TorpedoBlock`), the same in the air and as a loose body. The screw turns in the air only.
- **Not there yet:** enemies that answer to being shot over.
- Try them on the playground: **TORPEDO TUBES**.

## 5. One world per branch

A branch belongs to one world and is built from its materials. What is shared is logic: puzzle parts, physics pieces, enemy lessons.

### 5a. Physics

Anything that moves is a **Sable body**: platforms, bridges, crates, swinging things. Doors and stages are blocks.
Background: [research/SABLE.md](research/SABLE.md), and TECH §5b for the classes.

- A body is the blocks in its box, taken out of the world when the site wakes. Give it a mass; the material doesn't matter. A driven body follows a `KinematicMover.Path`.
- Ready-made: `Halls.lift`, `shuttle`, `turntable`, `deck`, `crate`, `plate`, `heldPlate` with `heldDoor`, and `reset` for the button that puts them back.
- **Two kinds of plate.** `Halls.plate` stays down once a crate has touched it (Toy Chest). `Halls.heldPlate` is down only while a crate rests on it, and `Halls.heldDoor(site, door, onward, plates...)` is open only while all of its plates are down (Load Test; james, 2026-12-30: a crate that falls off "doesnt count"). The rules of a held plate, in `rooms/style/HeldPlates`, tests in `HeldPlateGameTests`:
  - **Only a crate holds it:** a loose body of a crate's mass or more with its middle over the copper. A corner on the edge is not enough. Players and enemies are too light, as on every plate, so no puzzle is solved by standing there.
  - **It comes up half a second after the crate has left** (`HeldPlates.RELEASE`, 10 ticks), so a crate that is knocked about doesn't make a door flicker. Then its light goes out and its door shuts. The reset button takes a crate off like anything else.
  - **Once somebody has gone through the door it stays open** for the rest of the run, and its plates stay lit: nobody is shut in behind it when a fight knocks the crate off or the crates are put to sleep behind the party (bodies exist only near players). That is the only part that is saved, as the fact `plate/<plate id>` for each of the door's plates. A run that is opened again before anyone went through has its crates where they started and the door shut.
  - **The door never comes down on anyone.** Whoever is in the doorway when it would shut has gone through. It waits while a crate is in the doorway.
  - `Halls.heldGate` is the same for a locker: it never stays open for good, and shuts on nobody (Last Call's stockroom).
  - Don't give a held door to a fight to lock as well.
  - **A block up, it asks for Tool Use,** as nothing is pushed up a step: Last Call's stockroom. And a plate may work something that is no door: The Player Piano's room reads `HeldPlates.down` for its two pedals (`LastCall.room`), tests in `LastCallGameTests`.
- `Halls.crate` uses its own block, `killclaude:push_crate`, from PR 20 on. Nothing else may look like it. How a walked crate goes and stops: GAME_DESIGN §1b, numbers in `PhysicsTuning` under "Walking into things".
- **Keep the space it sweeps empty.** The checker fails a platform that runs into the level.
- **Every platform that goes up and down is guarded underneath** (james, 2026-12-30: crates got under the lifts and stuck them). Nobody asks for it: a body whose path is straight up and down, with a floor under it, gets a `PlatformGuard` when it is built (`rooms/level/Guards`). Invisible `platform_guard` blocks fill the hole it leaves and the space under it, a block more as it rises and a block less ahead of it as it comes down, so the platform never meets one and everything else does: players, enemies, items, crates. A crate that is under the deck over a cell that is still open is pushed out sideways. So **under a lift that is up there is an invisible pillar:** put nothing there, no spawn, chest, plate or crate (the checker names it), and no way through. A lift with two cells of air or more under its lowest stop hangs free and has none. One that also goes sideways can't have one, and the checker fails it if it comes down to a floor. A path that is only set during the run needs its whole way in `site.laterPaths`, as the hoist and the scales have. Outside a level: `PlatformGuard.watch` right after the body is assembled.
- Something that can hurt needs a warning at least half a second before.
- **Every room with loose bodies has a reset** in reach. `LiveSite.resetBodies(prefix)` puts them back.
- Bodies exist only within 64 blocks of a player. **Take a body away before its chunks unload,** which `LiveSite.someoneMoved` does: otherwise Sable stores it and
  brings it back later on top of the new one. A platform stuck for three seconds is put back, with `[levels] ... was stuck` in the log.
- Enemies that walk don't spawn on moving bodies.

## 6. Main areas

- Up to about 256 × 256, about 128 high. A view of 160 blocks is the most that matters: vanilla shows ten chunks.
- Terrain first. The terrain's author owns the site class of the main area, and keeps a list in code of the places reserved for others: id, position, floor
  height, radius, facing. Builders read that list; nobody copies coordinates into prose.
- From the entry you see the landmark. From the landmark you see every open entrance.

## 7. Sealed branches

- They stand on their own plot, never seen from outside. `Halls.lobby` is the arrival with the way back, `Halls.woolRoom` the end.
- A window is glass in front of a lit scene.
- **To add one:** write its class in `rooms/content/<layer>`, give it one entry in `layout/Wings` (its level, boss, wool, colour and the sentence for the director), add its text in `src/main/lang/en_us/layers/<layer>/`, give it cameras, then run §9.

**The minimap:** set `site.mapInside = true`, or it shows your roof. A big building or a cave in an open level gets a box in `site.mapInsides` ([HUD_AND_UI.md](HUD_AND_UI.md) §3).

**Places to find again:** `site.place(id, x, y, z, item)`, the most important first, marks one on the locator bar and names it on the big map. Its name is `killclaude.hub.place.<id>`. For the hub; in a run the bar is for goals. A click on it on the big map takes you there: for a building pass where to arrive as well, in front of its door.
The big map shows a level up to the edge of its blocks, and the game test `mapsShowOneLevel` fails if two levels of a run stand so close that one shows on the other's map.

## 9. Checks

Run these before you say a level works.

| Command | Tells you |
|---|---|
| `gradlew runGameTestServer` | `levelsAreSound`: everything reachable, nowhere to get stuck. `everySeedDealsThreeWings` |
| `gradlew roomShots -Proom=level:<id>` | Real pictures from the level's cameras, in `build/room-review/levels/`. `level:<id>/<camera>` for one |
| `gradlew runRunSelfTest -Pruns=<n> -Pseed=<first>` | A robot plays whole runs and checks nothing is left behind. `-Pwing=<id>` starts with that branch |
| `gradlew runPlayground` | Play it: the white **Play a run** buttons |

In a cloud session, start everything but the game tests through the script: `scripts/cloud-client.sh roomShots -Proom=level:<id>`
([dev/CLOUD.md](dev/CLOUD.md)).

### 9b. What the checker covers

`LevelChecks` and `Reachable`: every arrival, chest, wool, button, portal, fight and spawn can be reached; no ground or turret spawn of a fight is walled in (fewer than 30 open cells round it); no place nobody can leave; bodies aren't empty and don't run into walls;
each Hookshot anchor is in range and in sight. **It does not know** whether a jump is fair, a fight is fun, or a place is ugly. The robot teleports between places, so
it doesn't know either.

`LevelChecks.unguarded` lists a wool that open air leads to without a door that starts shut. It must list none, or somebody with a movement item skips the branch. A branch built round a move calls `site.lend(move)` (COMBAT §2.5).
`LevelChecks.skips` lists what speed alone reaches that is meant to need a ride or the Hookshot (double jumps chained with a Tail Call, COMBAT §2.5). The game test
`speedSkipsNoWing` logs it for every level and fails only when it reaches a wool. A gap nobody can jump is 17 wide, or 3 up.

### 9c. Pictures

- Give a level enough cameras that you see every space from eye height, plus one or two from far for the outline.
- **Look at them.** Compare with STORY's look for that world, then with §3b. Fix the worst thing. Repeat.
- Have someone who didn't build it look too (ORCHESTRATION §6).
- Good before and after pictures go to the shared project files, so james sees them without starting the game.

## 14. Where things are

| Package | Holds |
|---|---|
| `rooms/sculpt` | `Volume` (sparse blocks), `Sdf`, `Noise`, `Sculpt` |
| `rooms/style` | The layer's palettes and pieces (§2) |
| `rooms/level` | `Site`, `Levels` (every level by id), `SiteStamper`, `LiveSite`, `Reachable`, `LevelChecks` |
| `rooms/content/onboarding` | Layer 1's levels, one class each |
| `layout/Layer`, `Layers`, `Wings` | A layer as one definition and how a run draws from it; the branches |
| `run/Run` | One run: who is where, wool, the big chest, the finale, dying and coming back |
| `director/Battle`, `Pacer`, `LootRolls` | Waves, drops, what is in a chest |

**Still built for one layer,** and first in line when a second world starts: the plots in §1.
