# The sand turtle

What stands out in The Sandbox, in place of the sand yacht.

**Decided** (james, 2026-12-29, after riding it in the playground: "its great no notes so cool"): the turtle goes in. **It stays blocks,** no model of ours ("it being blocks is fine"). The big chest is on its back. It "could also move a bit faster". It "needs to
really be integrated into the sandbox terrain", which may be "a much bigger change to the terrain of the sandbox like a path that goes all around the map and to an area you couldnt get to before with some shrine of the mountain or something up there".
No big swing: "you can ride this new turtle along its track anyways". "Maybe a few more ziplines." No branch changes, and none of their designs. **Everything else here is Claude's call.**

**Why:** the yacht "feels very weak compared to the cool thing from the other levels" and "takes up a lot of space in the level with very little benefit" (james).

**The idea:** the layer already had Claude's headless sand turtle, with the note *"Head tomorrow."* Tomorrow comes. **The hill you walked over gets up.**

## 1. What it does

| When | What |
|---|---|
| **Before the first wool** | A hill behind the castle, on the road to the north door. On top a red X in the sand, beside it Grok's *NO DIGING*. Nothing says it is more than a hill |
| **The first wool** | Claude finishes the head. The sand pours off, the hill rises three blocks with whoever stands on it, and **the layer's big chest** is sitting on its shell |
| **From then on** | It crawls its round by itself, as a sea turtle does: in heaves, low, dragging a track through the sand. It rests a few seconds at each stop, and a bell there calls it |
| **The bell of the finale** | It goes to its bed and lies down |

- **It is the big chest's place.** The plot `big_chest` is gone. The chest is a reward for the first wool now, not for finding it.
- **You ride it,** and that is the layer's ride. Four people stand and fight on its back. It is low, so you step off anywhere, and a front flipper is the ramp up.
- **It leaves people alone, but for its head** (james, 2026-12-30). You ride by standing on it, and the physics carries you: nobody is put on its shell. Whoever stands right in front of its head as it comes is pushed aside, in a lane 7 wide. Its sides, flippers and the front of its shell to either side of the head are for getting on.
- **It crawls, it doesn't walk.** No legs to balance, which is what makes it buildable: the shell is one Sable body on a line, as the yacht's deck was. What it adds to a deck on a track is that it is a creature, a place, and an event of the run.

## 2. The long way round

A round through the whole north of the sandbox, **about 475 blocks** and under two minutes, in place of the yacht's loop of 462. The canyon keeps it out of the south: it is 34 deep, and the south shore is full. All of it is in `TurtleWay`.

| Stop | Where | What is there |
|---|---|---|
| **The bed** | Behind the castle, (-27, -81) | Where it sleeps and wakes. The request stands beside the hill: *"a turtle!! a giant one"*, *"Head tomorrow."* |
| **East** | (30, -81) | The road to the north door, and the way to the wide spot |
| **The seat** | The north-east corner, (125, -124), six blocks up a dune | §3 |
| **West** | (-77, -106), north of the tall spot | The Hourglass or what stands there |

- From the seat it runs west along the north boards, behind the north door, and comes down again.
- **The west bend is not in the corner.** A bend it can take reaches from the north boards down to the tall spot's edge, so it turns at x -77.
- **It climbs at one in ten** at most, and its tightest bend has a radius of 22.5.
- **Its track is part of the land:** a drag mark with flipper furrows to either side, and dunes round it. No rails, no kerb.
- **A stop** is a bell on a post, boards and a parasol, 16 to 20 blocks to the right of the way.
- **Every plot, door and building spot stays where it is,** but the mountain shrine's (§3). Four chest spots, the lost Subagent's spot, three groves and two tufts moved aside. The small turtle Claude had patted out on the south shore is gone: the hill is that turtle.
- **The frame keeps its size.**

## 3. The seat

Sandboxes have a board across each corner to sit on. This one's north-east corner has one, on a dune piled into the corner, and the turtle is the way up.

**Decided** (james, 2026-12-30, after seeing it in a run): the corner "looks weird like the sand isnt slopping up to it", it must "properly slope up to the corner thing with sand" and not have "nothing beneath it". The rules that made the pit under it are dropped: "ignore the previous rules you can change the area and move stuff".

- **A triangle of the frame's wood,** about 35 along each board, its edge 5 blocks from the turtle's line. Its top is at 77: **6 over the turtle's lane, 17 over the beach, and 5 under the frame's top.** The climb to the frame's top itself would have been twice as long as the corner has room for.
- **The turtle stops beside it.** From its back it is 0.8 up and about a block across: a small jump.
- **Up there: The Challenge of the Mountain** (plot `mountain_shrine`, `Reach.DETOUR`), moved from its spot west of the castle. You look down on the whole sandbox and the castle you are about to knock over. It is a pilgrimage now: the first wool, then the ride.
- **A zipline leads down** from a lifeguard's tower on the seat to behind the castle, at (22, -45).
- **It lies on sand** (`Seat.dune`). The whole corner is one dune, piled against both boards of the frame and running out towards the castle at about one in two. Its sand is three under the board's top all round.
- **The turtle's lane is a level cut across that dune.** Under the board's edge the lane's sand goes on for ten blocks, because the flippers pass there: a shadow under a thick plank, with the dune behind it.
- **Where the way climbs,** the land beside it falls away at one in three for up to 44 blocks, a long dune's back and not a bank (`TurtleWay.ground`).
- **The frame's boards are the same height all round.** Whoever gets onto the frame's top may walk round and drop on.
- **Can a move get up?** Not a jump or two: the board's face is three blocks, and the level's own reach check finds no way. A Wall Kick or a weapon's vault does it. That is meant: the movement item comes out of the big chest, which the turtle brings.
- **It bends a rule** (ROOM_KIT §4f): "nothing depends on a ride that can't be reached another way, unless it runs by itself as the chairlift does". The turtle runs by itself.
- **The shrine's old spot** keeps its three sand mountains as scenery, and the zipline from the rim there down to the west canyon door (PLACES §3) is where it was.
- `Seat` builds it. `Turtle.brushes` checks the turtle's real blocks against it, leaning and hopping: the head passes with about half a block to spare.

## 4. Getting around

The turtle is the ride. The lines do the fast part. **Proposed,** beside the two that exist:

| Line | From, to |
|---|---|
| The mirror of today's | The east rim down to the east canyon door |
| From the spade | The spade's handle across the canyon. Perhaps |

All through `ZipLine.build` (ROOM_KIT §4f). **Improving the lines waits** for james's word on their rebuild of 2026-12-28, which he hasn't ridden yet.

## 5. For a party, saved, and for the director

- **For a party:** the back holds four. One player's first wool wakes it for all. The chest opens for each player as every big chest does.
- **Saved:** whether it is awake (the fact `progress/turtle`), who has ridden it (`turtle/rode`), and the chest as every chest. Where it is on its round is not: a run that is picked up again finds it at its bed, awake or as a hill.
- **Undone on every way out:** it is a body of the run's world and goes with it.
- **The director sees:** it woke (`RunEvent.TurtleWoke`), and each player's first ride (`RunEvent.Rode`). Both are in the stats file. His two cards for the yacht, the gust and the bet on a lap, are gone.
- **Never here:** low gravity on its back.

## 6. How it is built

`physics/turtle`, all of it blocks. Try it on the playground page SAND TURTLE.

- **The hill is only blocks.** The turtle's own lie sunk under a dune. Waking takes the dune off in rings (3 s), makes the body, and lifts it 3 blocks (2 s).
- **Five bodies:** the shell with head and tail, and four flippers that sweep and lift with each heave.
- **The way** is a `Rut`, as the yacht's was. It heaves every 1.8 s, leans about a degree, and rests 6 s at a stop. Every number is in `TurtleTuning`.
- **The game's real big chest stands on its back.** `Chests` and its drawing reckon in the grid of a body a chest stands on. A level says `site.bigChestComes`, and `SiteLoot.bigChestAt` puts the run's big chest there when the turtle is up. Until then there is no chest: nothing shines, nothing opens, no mark. Afterwards the locator's mark follows it.
- **In a run** it is `TurtleRun`. The hill is part of the built level. With nobody in the main area for 5 seconds it is taken out, and lies at its bed when somebody comes back.
- **The yacht** is out of the layer. `physics/yacht` and the playground page SAND YACHT stay: the `Rut` is the turtle's too.

## 7. Order of work

1. **Done:** the playground page. james rode it.
2. **Done:** the turtle in the layer: waking on the first wool, the chest, saving, the finale. The yacht and its crates out.
3. **Done, roughly:** the land: the long way round, the track, the seat and its shrine, the line down.
4. **Done** (2026-12-30, for 0.2.3): the corner. A dune under the seat and round it, long backs beside the climb, the raised boards gone, a tower on four legs.
5. **Next:** the track still reads as paving where its half steps are slabs, and the hill is still stepped.
6. The other lines of §4.

## 8. Checked, and not

**Checked** on a server (2026-12-30, all 506 game tests): the hill has no step over one block; the first wool wakes it and the run's big chest is on it; a run picked up again finds it awake; at the bell it goes to bed; ending the run leaves no body and the hill as built; its
whole way is clear and no steeper than one in ten; its real blocks never touch the seat; four armour stands on its back slid 0.002 blocks at 10 blocks a second. The level's own checks find nothing wrong.

**james rode it** in the playground at the first speed, 4.3 blocks a second on average and 8 at most, and asked for more. It goes 5.5 and 10 now.

**Not checked:** a person or a game client on it since 0.2.3, where it pushes only from in front of its head and puts nobody on its shell: getting on from the front to either side of the head, and being on the hill as it wakes, have only the physics now. A person or a game client on it in a run. The climb with someone on its back: nobody has ridden a slope. The jump onto the seat, the line down, the chest and its mark as a player sees them. Four players. The map with The Buried Pyramid on the wide spot, where the
way passes 12.6 blocks from the spot's edge. The robots for a whole run (`RunSelfTest`, `TurtleRunRobot`) were rewritten and not run.
