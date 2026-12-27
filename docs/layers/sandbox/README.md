# Layer 2: The Sandbox

The brief. **Proposed** throughout, unless a line says otherwise: james has approved the world and its request, and hasn't seen this shape yet. The method is
[ORCHESTRATION.md](../../dev/ORCHESTRATION.md). Who builds what is in [BRIEFS.md](../../dev/BRIEFS.md), 8 to 12 and 27.

**The request:** *"the biggest sandcastle ever."* Claude took it at its word. It is a real sandbox, with a wooden frame 300 blocks long, and somebody has left their toys in it.

**In one sentence:** the canyon is where the sand for the castle came from.

A rough version stands in code: `rooms/content/sandbox/Sandbox.java`, level id `sandbox`. See it with `gradlew levelViews -Plevel=sandbox`. The land is a first pass; what stands on it are stand-ins in `Massing`. No run goes there.

## 1. Look

| Part | Direction |
|---|---|
| **Feeling** | Noon in the holidays. You are ten centimetres tall |
| **Outline** | A castle of three stacked buckets with a flag, an hourglass to its left, a toy boat to its right |
| **Edge** | The sandbox's own boards, 22 above the sand and too high for any move. The canyon runs out through a gap on each side |
| **Ground** | Pale sand in long dunes, higher towards the frame. Banded terracotta where it was dug away |
| **Blocks** | Sandstone, terracotta, acacia. Accent: red sandstone on battlements. Plant: acacia, with cactus and dead bush. Light: lanterns |
| **Toys** | Big and in plain paint: blue bucket, yellow spade, red and white boat. That is skyline colour (STORY §4 rule 6). Where you fight, the reserved colours stay away |
| **"Water"** | Falling sand. It runs over the rim in curtains and along the canyon's floor. It looks like a river and never pushes or drowns anybody |
| **Sky** | Blazing noon, deep blue, a hard short shadow. Needs a sky of its own in `client/RunSky` |
| **Biome** | `desert` (**Decided**, ROOM_KIT §2f) |
| **Motif** | Prints of a giant hand, patted into the sand |

Loose sand falls when a block beside it changes. So it is only ever the top layer over sandstone, and anything that overhangs is sandstone.

## 2. The map

x is east, z is south, the castle is at (0, 0). You arrive in the south and look north. All numbers are in `Sandbox.PLOTS`.

| Height | What |
|---|---|
| 72 | Castle hill and court |
| 60 to 66 | The sand: south shore, castle side, dunes in the north |
| 43 | A ledge halfway down the canyon, in places |
| 26 | Canyon floor |

| Place | Where | Notes |
|---|---|---|
| **Entry** | South, inside the frame | You climb in through a knothole in the board. The castle is straight ahead, the bridge leads to it. The request hangs in the air |
| **Combat shrine**, first chests, **lemonade stand** (food) | South shore | Everything before the first branch is on this side |
| **Bridge** | Over the canyon to the castle's gate | Lolly sticks and rope. 54 long, 7 wide, no jump |
| **Castle** | The middle | Landmark, monument and finale, §3 |
| **Bucket** | On the rim, east of the gate | As big as a house, on its side, pouring into the canyon. **The shop is inside,** with room for its keeper behind the counter. It rings when you hit it |
| **Spade** | South shore, stuck in upright | 60 high. A swing hangs from it over the canyon |
| **Tall spot** | North-west | Radius 24, floor 66. 60 above, 20 below free |
| **Wide spot** | North-east | Radius 30, floor 64. 40 above, 15 below free |
| **Four doors** to hidden branches | South shore, canyon west, canyon east, north dunes | §4 |
| **Mountain shrine, Reroll Shrine, big chest** | On the way round the castle | The mountain shrine in view of the gate |
| **Yacht's rut** | A loop through the north dunes | §5 |

- **The main path needs basic movement only.** Two ramps go down into the canyon and the bridge goes over it. Both branches in the canyon are reached on foot.
- **From the middle to the frame** is 146 blocks, about 26 seconds at a sprint. From the entry to the castle, 18.
- **Six secrets,** two for each move (ROOMS §2d). *Leap:* two needles of rock in the canyon, 17 from the rim. *Wall Kick:* two cracks in its wall, from the floor up to the ledge. *Slam:* a cracked lid under the bridge's south end, another in the north dunes. All have a walk back.
- **What each wool does:** the first turns the gray tower back to sand and raises a flag in its colour. The second tips the bucket further, so the river below runs twice as wide, raises a flag, and lowers the bell in the castle's hall.

## 3. The castle comes down

The monument stands in the castle's hall, open on four sides. With two wools in you ring the bell, and **you knock over the biggest sandcastle ever.** The three buckets slump round you, top first, and run out against the wall. When the dust
clears you stand in the open: a flat round court, radius 26, inside the castle's wall. That is the arena.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 72, no piers, a wall 10 high with a gate on each side, open sky. Brief 11 designs the first one. The Keeper walks off north, towards the dunes.
- **In stages,** as the lake on The Terraces: one ring of blocks a time, about 8 seconds. Nobody is hurt or buried: players are put down on the floor as the sand passes, and the floor is never sand.
- **Afterwards** Claude starts again. One small bucket is turned out in the middle, with a flag.
- **The bell warns once,** because the third wool can't be placed any more. As on layer 1.
- **To try before building on it:** the keep is about 15,000 blocks. If that stutters, the shell goes in fewer, larger steps behind dust.

## 4. The branches

Six to start: two on the map, four behind doors. A run opens three, at least one of them on the map and at most one with the Hookshot. Every one lends what it needs.

| Branch | Kind | What is new about it | Boss's way in, for 11 |
|---|---|---|---|
| **The Hourglass,** tall spot | Fight, building | **The floor runs out.** You fight on sand that sinks away through a hole, down to the next floor. Turn the glass over and it fills up again and lifts you back | Something only reachable while the sand is high |
| **The Toy Boat,** wide spot | Fight with physics, building | **The deck tips to the heavier side.** Where you stand decides where barrels and enemies slide, and a good shove sends them overboard | Make it slide into its own mast |
| **High Noon,** hidden | Fight, handcrafted | **Sunlight burns, shade is safe,** for you and for them. Shutters and mirrors move the light, so you cook them in it | Turn the light on it |
| **The Toy Chest,** hidden | Puzzle, Tool Use | **Tidying up.** Grab, stack, carry and throw what is lying about (ROOMS §5a). Any answer that works counts | Its own toys, thrown back (**Decided** by the plan: *Return to Sender*) |
| **Garbage Collection,** hidden | Hookshot, by 27 | An anchor crumbles soon after you grab it and falls as a heavy block | 27 |
| **Pull Request,** hidden | Hookshot, by 27 | You pull drawers out of the walls. They become ledges and bridges, and carry you back in | 27 |

- 9 and 10 may find better ideas, as long as one sentence says what is new. **Taken:** see ROOMS §2c, the Firework Shed's kegs, and this table.
- **Later, by 18.** Tall spot: **The Windmill,** climbing its turning sails. Wide spot: **The Buried Pyramid,** a small dungeon of locks and keys, dug free. One moves and one thinks, where the first two fight.
- **A door** is the same everywhere here: a gate turned out of a bucket, with a flag. The seed decides which branch is behind which door. Its name floats over it, and a shape on the flag says what kind it is. A shut one has a plank across. There is room for 10 around each.
- A combat branch from a themed set can take any door without changing the map.

## 5. Things to push, tip and ride

| What | Where | Leads to |
|---|---|---|
| **The sand yacht** | A loop through the north dunes, three landings: the castle's back gate, near the Hourglass, near the boat. | The far dunes, and the fourth door. Everything there can be walked to as well |
| **A standing stone** | On the canyon's rim | Tipped over, it is a short cut across a side arm |
| **A barrel lane** | Beside the combat shrine | Rolls down the dune into whoever comes up it |
| **A swing for two** | From the spade's handle | Over the canyon, to a chest |

**The yacht waits for james to ride it** (the SAND YACHT board). If it isn't fun, the rut goes and the dunes stay as they are: nothing depends on it. The world still needs a feature of its own then (ROOM_KIT §4f), and the spade's swing is first in line to be made big.

Its numbers are in ROOM_KIT §4h (deck 5 by 9, 11 blocks clear above, bends of 15 or more, up to 0.38 steep). The rut drawn today is a sketch and was not checked against `Rut`.

## 6. Whose work it is

| Claude is still building | Grok was here |
|---|---|
| Scaffolding on the south-east tower | The south-west tower, in flat gray, with cold lamps. *"Replaced sand with concrete. Lasts longer. — Claude"* |
| A second castle, pegged out with string: *"even bigger"* | Five copies of the same small sandcastle in a row |
| A giant sand turtle without a head: *"head tomorrow"* | A door in a dune that opens on sand |
| A bridge that is half across the canyon, with its sticks beside it | *"NO DIGING"* |

## 7. For a party

- Everything four people need at once has the room: bridge 7 wide, yacht deck for four, doors with 10 around them.
- A fall into the canyon costs nothing: it has a floor and two ramps. Over the frame's gaps there is a pit that puts you back.
- **Saved:** which building stands at each spot, which branch is behind which door, which final boss. A finale that was broken off starts again with the castle standing. The yacht and all toys stand where they were built.

## 8. For the director

| | |
|---|---|
| **Sees** | *"A sandbox the size of a town, with a castle you will knock over at the end."* Events: castle down, someone overboard from the yacht, swing let go, a stone tipped |
| **Can choose** | The building at each spot, the branch behind each door, the final boss. During a run: a gust for the yacht, a bet on a lap |
| **Never here** | Low gravity on the yacht, on the swing, or over the canyon |
| **Spots** | A note over the entry, one at each door, one at the bell. Deliveries land in front of the castle's gate |
| **Moments** | The bell: he hopes you won't knock it down. *"I only just finished it."* |
| **Without him** | The seed picks from the same lists |

## 9. Order of work

1. **james looks at the shape** and rides the yacht.
2. The run can cross layers ("Review the mod's code structure"). Then the way in from The Terraces, and a plain Sandbox a robot can cross.
3. Site list final, sizes agreed with 9 to 12 and 27. They start.
4. Dunes, canyon walls, plants, sky. Then combining, detail pass, review.

**Checked so far:** the level's own checks find nothing wrong, and one spot in the canyon has no way out yet. Nobody has walked it, not even a robot, and it has no buttons in the playground.

Pictures: [on arrival](pictures/arrive.jpg), [the map](pictures/map.jpg), [the court after the castle fell](pictures/fallen.jpg). `Sandbox.FALLEN` makes the last one.
