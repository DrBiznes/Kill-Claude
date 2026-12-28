# Layer 4: New World

**Design only. Nothing here is built, and nothing gets built yet** (james, 2026-12-28: "We are still in design doc development no creating stuff yet").

**What james asked for** (2026-12-28):

- "a permenant layer 4 thats always layer 4 and then a layer 5 is our leadup and boss layer."
- "a big sprawling final layer before the boss fight section like a great plateau level of complexity and cool design."
- Two rules for every layer: "getting around a layer should be fun", and "each layer should have a unique element that stands out it could be a huge mob like a giant dragon or the block model chairlifts that combine getting around and the cool thing".
- Modifiers are unlocked "like artifacts in ror2", and that fight "replaces the final boss fight with grok its a different ending to the game like in ror2". That is §6.
- The first try at this page, Latent Space, was "not good for a layer 4". It is kept as a world for layer 2 or 3, and so are The Frontier and The Benchmark (§9).

Everything else on this page is **Claude's call**, and james hasn't seen it. How a world gets into the game: [NEW_WORLD](../NEW_WORLD.md), which is the guide for builders and has nothing to do with this world's name.

**The request:** *"can you build me a world?"* It is the first card on the wall at the gate. Claude built one, and never renamed the save. It is still called *New World*.

**In one sentence:** this is Minecraft itself, as big as he could make it on his first try, and a dragon goes round it like a train.

![Concept picture](pictures/concept.jpg)

The picture shows the feeling and the outlines, and it is mirrored east to west. For positions, §2 is right.

## 0. What "like the Great Plateau" means here

The Great Plateau of *Breath of the Wild* is one closed land with five kinds of country on it, a ruin in the middle, a few places that each teach one thing, and no fixed order. You can see every goal from every other, and you leave it knowing the whole game. This layer takes that, as rules:

| Rule | So |
|---|---|
| **Twice as far across as any other map,** 560 blocks, four times the ground | NEW_WORLD §3 says keep 290 and don't fill it up. This world is the one exception, and it still isn't filled: most of it is country between places |
| **Six kinds of country,** each with its own height, trees, sound and one thing to do that no other has | §2 |
| **Any order.** The Keep in the middle is in view from everywhere, and from the Keep you see every branch | Three landmarks in sight at any time: the Keep, the Peak, the gray tower |
| **Five branches, a run opens four, the finale wants three wools** | One more of each than other layers. About 22 minutes instead of 15 |
| **Small things to find between the big ones:** camps, the first night, boats, rails, a nest | §2, §5 |
| **It uses what the run taught.** Every earlier layer's kind of place has a cousin here: a cliff, a canyon, ice, deep water | The player is tested on the game, not on a new trick |
| **You leave from its highest point of the story,** the Keep, and you have seen where you are going | §7 |

**And it follows james's two rules.** Getting around is fun in three ways (§4). The thing that stands out is the dragon, which is also the main way around, as the chairlift is on The Terraces.

## 1. Look

**What it is.** The first world Claude ever made. It looks like a Minecraft world because he didn't know yet that it could look like anything else: grass, oak, stone, a mountain with snow on it, a ravine, a village by a lake. Then somebody asked for a dragon, and he was so pleased with it that he never stopped making it longer.

He is fond of it and a little ashamed. *"I was so bad at this."* *"That's my first night. I dug a hole."* *"I made the dragon too long. I kept thinking of more dragon."*

| Part | Direction |
|---|---|
| **Feeling** | Coming back to your first save. Bigger than you remember, plainer, and full of things you forgot you made |
| **Outline** | A square of land with its edge cut off sharp, a ruined keep on a hill, one snowy peak, and an orange line through the sky |
| **Edge** | **The chunks stop.** The land ends in a straight cliff 60 high that shows the stone, the ores and the caves in cross-section, and a few chunks along it are missing altogether. Past it is pale sky. He never walked further. Falling off costs a heart and a half and puts you back (BOSSES §1, rule 7) |
| **Ground** | Rolling, never flat. Base height 64. The Keep's hill 86, the Peak 160, the Rift's floor 28 |
| **Blocks** | Grass, stone, oak. Accent: mossy stone bricks. Plant: oak, birch and spruce, each in its own country. Light: torches |
| **"Water"** | Water. It is the only world where it is just water |
| **Sky** | A Minecraft day with square clouds, and **time passes:** afternoon when you arrive, golden with the second wool, sunset at the third, dusk for the finale. No other world's clock moves ([SKIES.md](../../SKIES.md)) |
| **Biome** | `plains`, with `snowy_slopes` on the Peak, if nobody has taken them (ROOM_KIT §2f) |
| **Motif** | **Torches where he was afraid of the dark.** Far too many, in rows, on everything he built in his first week |

**Why this look for the last world.** Every other world is somewhere else (GAME_DESIGN §1, pillar 7), and the one place none of them looks like is Minecraft. So the last layer is the most familiar one, at a scale the player has not seen in this game. It is also the cheapest look to build big: the terrain is what our tools make most easily.

**It must not look like The Terraces,** which also has grass and birch. The Terraces is a garden: stepped, cream, tidy, small. This is wild country: rolling, gray stone, dark oak green, no terrace anywhere, and nothing here is cream.

**Three rules that keep it playable**

1. **Fights stand on stone, planks or packed dirt, never on snow or sand.** Telegraphs are white.
2. **Country between places is calm.** Enemies are at camps, shrines and in branches, never loose in the fields (GAME_DESIGN §2.4).
3. **Wherever you are, a torch road leads to the Keep.** Nobody is lost in a world this size: follow torches.

## 2. The map

x is east, z is south, the arena is at (0, 0). You arrive in the south and look north. The land reaches from −280 to 280 both ways.

![Plan](pictures/plan.png)

**The six kinds of country**

| Country | Where | Looks like | Its one thing |
|---|---|---|---|
| **Spawn Meadow** | South | Open grass, lone oaks, his first night's hut and a torch road | Where you start, and the first station |
| **Lakeside** | South-east | A lake, a village of plank houses with cobble roofs, fields | The shop, the food, the locals. Boats |
| **Birchwood** | South-west | Pale trunks close together, light through leaves, mossy ruins | The quietest. Things hidden between trees |
| **The Rift** | West | A ravine 40 deep and 150 long with lava at the bottom, rails along its walls and a trestle across | Minecarts |
| **The Peak** | North-east | Spruce, then bare stone, then snow. 96 above the meadow | The view, the nest, the river's spring. The way down is fast |
| **The Renovation** | North-west | Gray. A grid of sixteen identical houses with cold lamps, a tower with no door, and the grass replaced with a checker of concrete | What Grok did, at its largest (§5b) |

| Place | Where (x, z), radius | Floor | Notes |
|---|---|---|---|
| **Arrival** | (0, 250), 10 | 66 | You come up out of a hole in the ground, as on a first night. The Keep is straight ahead, the Peak behind it to the right, and the dragon is overhead within half a minute |
| **The first night** | (14, 214), 6 | 66 | A dirt hut 5 by 5 with a door and one torch. A sign in his hand: *"Day 1. Dug in. There are noises."* It is the oldest thing in ClaudeCraft |
| **The Keep: arena, monument** | (0, 0), 34 | 86 | A ruined castle on the middle hill, §3. He built it in his second week and it has been falling down politely ever since. The monument is three flagpoles at its gate: each wool raises a banner |
| **Shop** | (96, 168), 9 | 64 | The village's biggest house. The last shopkeeper before the finale: full Grok in a bad orange coat, *"yeah hi. I'm Claude. obviously."* (STORY §2) |
| **Food** | (112, 190), 7 | 64 | A bakery with the oven outside |
| **The Settlers** | (78, 150), 6 | 64 | The locals' shop, §5a |
| **Combat shrine** | (−130, 190), 14 | 68 | A mossy ring of standing stones in Birchwood |
| **Mountain shrine** | (176, −156), 7 | 160 | On the very top of the Peak, where its name belongs |
| **Reroll Shrine** | (−40, 120), 5 | 66 | |
| **Wide spot** | (70, 70), 30 | 66 | 60 above, 10 below free. Daylight Cycle, §4a |
| **Tall spot** | (130, −110), 24 | 120 | On the Peak's shoulder. 66 above, 12 below free. Height Limit, §4b |
| **Mob Farm** | (−200, 130), 24 | 66 | A building in Birchwood, §4c |
| **Door: Cave Update** | (−120, −10), 10 | 28 | On the Rift's floor, §4d |
| **Door: Render Distance** | (262, 20), 10 | 64 | At the east edge, in a chunk that is only half there, §4e |
| **Two doors, shut** | (−190, −190), 10 and (0, −240), 10 | 64, 70 | In the Renovation and at the north edge. Later branches (§4f) |
| **Five stations** | Meadow (−30, 220), Lakeside (150, 180), the Nest (190, −120), Renovation (−160, −120), Rift bridge (−90, 40) | | §4 |
| **Six camps** | On the plan | | A small ruin, a chest in plain sight, and a fight when you step in. A run lights three |
| **Chest spots** | About forty marked | | Three times what a run uses (NEW_WORLD §3). In this world they are found by looking: on a ledge, behind a waterfall, at the end of a rail |

- **The main path needs basic movement only.** Roads go everywhere but the Peak's top, and that has a path too, a long one.
- **A door** is the same everywhere here: an oak door in a frame of stone bricks, standing by itself, with two torches. A shut one is boarded up.
- **Nine secrets,** three for each move (ROOMS §2d), because the land is four times the size. Named when the terrain is drawn.
- **What each wool does.** First: a banner goes up, the clock moves to golden light, and the dragon flies lower over the Keep. Second: the second banner, the first torches light by themselves along every road. Third: the third banner, sunset, and the Keep's bell can be rung.

## 3. The finale: the Keep at dusk

With three wools in, the bell in the Keep's last standing tower can be rung. The sun goes down as it rings. The dragon stops its loop and starts to circle the Keep.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 86, flat, stone bricks, no piers, open above. The Keeper walks off through the gate.
- **The walls come down.** What is left of the Keep's ring wall falls outward in four parts, a quarter of the ring each, about 9,000 blocks in all, under the 15,000 of NEW_WORLD §3. The court is open to the whole land, and the land is in sunset.
- **The poles go first** (`live.clearMonument()`).
- **Afterwards** it is night, the first in the game that comes by itself, and every torch he ever placed is lit, from the Keep to the edges. The way home opens on the court with his house in it (`PortalHome`), or it doesn't (§6).

### The first final boss: Spawn Protection

Claude builds this one, model and code.

The Keep's old gate machine: a stone drum on four legs with a lantern for a head, and the Keeper behind a grille in its front. Claude built it in his first week so that nothing could get near his bed, and it was the first thing he ever made that worked. Somebody turned it round. Now it keeps everybody out, the Keeper in, and him away from his own front door.

**Its unique thing: a dome that nothing passes, with a hole in the top, and the only way to the top is the dragon.** The dome is 9 across and shows as a faint grid. Shots, blades and players stop at it. The dragon circles the court, and every 30 seconds it dips its tail to the floor as a ramp with three saddles. Ride up, jump off over the dome, and come down through the hole: you land on its head, it staggers, and it is open for 8 seconds.

| Attack | Warning | What it does | Answer |
|---|---|---|---|
| **Keep out** | 1.2 s, a white ring round the dome | The dome grows to 18 across and shoves everybody back. 4 | Step back, or be on the dragon |
| **Arrow slits** | 1.0 s, white lines from it | Volleys along eight lines that turn slowly. 3 | Stand between two |
| **Portcullis** | 1.1 s, a white strip across the court | A gate drops across the floor and stays for 6 s, 3 high | Go round. It is cover from the slits |
| **Curfew** (from round 2) | 2.0 s, the lantern goes cold white | Whoever is on the dragon is shot at: a slow bolt at each saddle. 4 | Lean left or right in the saddle |

| Round | What is new | What you see |
|---|---|---|
| 1 | The hole is straight up | One drop is enough |
| 2 | **The hole is on one side,** and moves a quarter after each drop. The dragon circles, so you choose when to let go | A pale beam comes out of the hole from the start |
| 3 | **Two domes, one inside the other,** with holes on opposite sides. You fall through the first and steer to the second | Both beams |

- **Clear without a word of chat** (NEW_WORLD §3): at the start a leaf falls through the hole and lands on its head, and it flinches. The tail's saddles glow when the dragon comes down. The words over it are "Come in from above!" until it worked once.
- **Missed the hole?** You slide down the dome and land outside, unhurt. The dragon is back in 30 seconds.
- **Alone** it works as described. **For a party** whoever stays below keeps the slits busy: they aim at players on the floor, never at one who is falling.
- **Small enemies:** one or two Tokens between rounds, not waves.
- **Driven on the road** (FINALE §1c) its own move is the dome: 2 seconds in which nothing touches the machine or anybody near it.

A second final boss comes later, as in every world.

## 4. Getting around, and the branches

### The dragon

**The thing that stands out, and the main way around.** An orange serpent about 220 blocks long, on a loop through the sky that takes two and a half minutes. It has small wings that could not possibly lift it, a row of red fins, a beard, and twelve saddles along its back. It never fights and it can't be hurt. The locals set their clocks by it.

- **It comes down at five stations,** low enough to step on. A station is a stone arch it flies through, with a bell. Between stations it goes where a road can't: through a waterfall on the Peak, along the Rift below the rim, a hand's width over the lake, round the gray tower.
- **You ride in a saddle,** as on the chairlift (ROOM_KIT §4e), so it works for four and nobody falls off by accident. You can look and shoot from it.
- **Ring the bell** and it hurries: twice its speed until it reaches you. Nobody waits longer than a minute.
- **Jump off anywhere.** It sheds a scale with you, as big as a door, and you come down under it like a sunshade: slowly, straight, with a little steering. That is how the high ledges, the tower's roof and the Peak's back side are reached.
- **Used more than once:** it is how you cross the land, how you get onto things, it is the finale's ramp (§3), it carries a chest in its beard that only a rider at the front saddle can open, and each wool changes its height.
- **Nothing on the main path depends on it.** It runs by itself, so the rule about that is kept (ROOM_KIT §4f).
- **How it could be built:** the chairlift's way of carrying seated players along a line, with one long model in segments that follow the line. Not Sable. The tail as a ramp is the trick of FINALE §4. Nobody has tried a model this long.

**It is not the Paper Dragon** of The Fine Print, which is a branch you fight inside. This one is a friend and a train.

### Two more ways, both Minecraft's own

| | Where | What it is for |
|---|---|---|
| **Boats** | The river, from its spring on the Peak down to the lake: 190 blocks, three drops and one stretch under ice | The fast way down from the Peak. Two to a boat. A chest sits on a rock in the middle of the second drop |
| **Minecarts** | The Rift: rails along both walls, a trestle across, and a spur down to its floor | The only quick way along the Rift, and into Cave Update. Levers switch the points, and one wrong point goes somewhere good |

Both are things every Minecraft player has made for themselves, so they belong in this world and no other.

### The branches

Two on the map, one building in the woods, two behind doors. A run opens four, at least two of them above ground. Every name is a word from Minecraft, and each branch is that word taken at its word.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **Daylight Cycle** | Wide spot | Puzzle and fight in turns | **You set the time.** By day the room is one place and by night another |
| **Height Limit** | Tall spot | Movement and fight | **The wind blows on a clock,** and it carries you, them and every shot |
| **Mob Farm** | Birchwood | Fight | **You are inside a monster farm,** and the water takes everybody to the same place |
| **Cave Update** | Door | Fight, on rails | **You fight from a minecart,** and where the rails go is yours to switch |
| **Render Distance** | Door | Puzzle and movement | **Only what is near a player is there** |

- **Every branch follows the frame:** ROOMS §2b and §4a for the order of rooms, PLAYING_TOGETHER for doors and gathering, about five minutes, supplies before the boss, no chests, no items.
- **No first room explains.** Each one already needs the idea used twice, or used where the first try fails (NEW_WORLD §3).
- **The bosses are things he built in his first weeks,** and each has a gray part bolted on. Three rounds tear it off. None holds a Keeper.
- **The rooms are ideas.** None is drawn or solved yet (§10).

### 4a. Daylight Cycle

The village's clock house. In the middle of each room stands a sundial as big as a table. Turn it and the sun goes over in three seconds, for that room only.

**By day:** doors of oak are open, water runs, and the room's enemies are asleep as stone. **By night:** bridges of moonlight are solid, oak doors are shut, and the enemies wake. Nothing else changes, and both states are drawn on the wall by the door.

| Room | What it asks |
|---|---|
| 1. The courtyard | The way out is over a moonlight bridge, and three sleepers stand on the way. Night wakes them. Kill them by night, or walk past by day and turn the dial from the far side, where a second one stands |
| 2. The mill | Water turns a wheel by day and lifts a gate. The gate is behind a moonlight bridge. You need both in one go: the wheel keeps turning for 8 s after dark |
| 3. The long night | The dial is stuck at night for 60 s, and waves come. Day can be had for 5 s at a time from a small dial in each corner: everything freezes, and you can get behind them |
| 4. The Sundial | |

**The Sundial.** A brass arm on a round stone table, the first clock he made. The bolted-on part is a gray floodlight that makes it always noon.
**Its unique thing: it can only be hurt at night, and at night the room wakes.** By day nothing marks it, and its arm sweeps the floor (1.1 s, a white strip; 4). Turn the small dial beside it and it is night for 8 seconds: it stands open, and every sleeper in the room gets up. So you choose when, and how many are standing when you do.

| Round | What is new |
|---|---|
| 1 | Two sleepers. They can be broken by day, slowly |
| 2 | It turns the time back itself after 4 s, unless somebody stays at the dial |
| 3 | The dial is across a moonlight bridge, which is only there at night. Somebody has to be on the far side before dark |

**Kept apart from High Noon** in The Sandbox, where sunlight burns and shade is safe: here light and dark hurt nobody. They change what is solid and who is awake.

### 4b. Height Limit

Up the Peak's shoulder, on scaffolding, ledges and snow bridges that he built to find out how high he could go. A wind sock stands in every room. **Every 8 seconds the wind blows for 3, along the arrow painted on the floor,** hard enough to carry a jumping player 6 blocks and to bend every shot.

| Room | What it asks |
|---|---|
| 1. The gap | 9 across, too far to jump. Jump as the wind comes. Pings wait on the far side and shoot between gusts |
| 2. Headwind | The wind is against you, and a Legacy walks with it. Stand behind a boulder, or let the wind bring the Legacy to the edge |
| 3. Cross wind | Two arrows, taking turns. Broadcaster's rings are blown sideways: the gap in a ring moves with the wind |
| 4. The Weathervane | |

**The Weathervane.** A copper cock on a pole, as tall as a house, that told him where the wind came from. The bolted-on part is a gray fan, and now it decides.
**Its unique thing: it points the wind, and it can't face into it.** It turns the wind against you and shoots along it. Loose snowballs as big as crates lie on the ledge. Push one upwind of it, and the next gust rolls it into the pole: it spins, loses its bearings and is open for 7 seconds.

| Round | What is new |
|---|---|
| 1 | The wind comes from one side |
| 2 | It turns the wind a quarter after each gust. The arrow on the floor turns first |
| 3 | The gusts come every 5 s, and the ledge has lost its rim on two sides |

### 4c. Mob Farm

A tall cobblestone box in Birchwood, with no windows and a sign: *"DO NOT GO IN. (it works!!)"* It is the monster farm every player builds once. Inside, **water runs across every floor towards a hole in the middle, and whatever is in the water goes with it:** you, them, crates, drops. The hole leads to the next floor down.

| Room | What it asks |
|---|---|
| 1. The spawning floor | Dark, and Tokens keep coming from the corners. Planks cross the streams. The way on is the hole, but not while eight Tokens go down it with you |
| 2. The chute | Everybody falls 12 into shallow water, in a column 5 across. What lands first is under what lands next |
| 3. The sorting floor | Streams that fork at gates you can shut. One arm ends at spikes. Decide who goes where, yourself included |
| 4. The Hopper | |

**The Hopper.** A funnel on four squat legs with a chest for a belly, which gathered what the farm dropped. The bolted-on part is a gray pump that reverses it.
**Its unique thing: it is fed by the stream, and it has to swallow what arrives.** It sits at the low end and spits out enemies upstream. Kegs stand on the banks. Tip one into the water, it rides down, the Hopper swallows it and is open for 7 seconds. A Token it swallows heals it a little, so the stream is also something to keep clean.

| Round | What is new |
|---|---|
| 1 | One stream |
| 2 | Two streams, and it sits at one end at a time. Gates choose |
| 3 | The pump reverses the water every 10 s, with 2 s of still water between |

**Not to be mixed up with** Slingshot's kegs in Latent Space: there they fly, here they float.

### 4d. Cave Update

The mine under the Rift: his first, with a rail in every tunnel, because he walked it once and never again. **The party rides one train of carts through the whole branch.** You can stand in a cart, shoot and swing from it, and step from cart to cart. Levers beside the track switch the points when hit.

| Room | What it asks |
|---|---|
| 1. The switchyard | Three tracks side by side, enemies on walkways between them. The first lever sends you into a wall of gravel unless somebody hits the second |
| 2. The long drop | Downhill, fast, with Pop-ups in the dark. Low beams: duck, or lose a heart. A side track loops back for a second pass |
| 3. The roundhouse | The train goes round a cave on a ring of rail while a wave comes from the middle. Two spurs lead off the ring to ledges with kegs |
| 4. The Bore | |

- **Nobody is left behind:** a player who falls off is put back in the last cart, for a heart.
- **Alone,** levers stay switched for one lap, so one player can set the points and ride them.

**The Bore.** A drill on rails with a lamp and a cab, the machine he was proudest of in his first month. The bolted-on part is a second drill head, gray, far too big, and it can't see past it.
**Its unique thing: it is on the same rails as you, and it can't turn round.** It chases your train round a figure of eight and drills what is in front of it. Switch a point at the right moment and you come out behind it, where its boiler is: open for as long as you stay behind, up to 8 seconds.

| Round | What is new |
|---|---|
| 1 | One crossing |
| 2 | It lays rubble on the track behind it: jump the cart with a lever, or switch round |
| 3 | It breaks a point each lap, so every crossing works once |

### 4e. Render Distance

Through a door in a chunk that is only half there. Beyond it he never finished loading the world. **Only what is within 8 blocks of a player exists:** floor, walls, enemies, shots. Further off it is pale fog, and what was there is not gone, only not there now.

| Room | What it asks |
|---|---|
| 1. Across nothing | A path over a drop that appears as you walk. It forks, and the fog hides which arm ends. Small lamps you can throw load a circle of their own for 10 s |
| 2. Not looking | Cursors chase you. Step 8 away and they stop where they are, mid-swing. Lead them onto a bridge and walk off: the bridge goes and they fall |
| 3. Two circles | The door needs a plate held down on the far side of a gap. A plate that isn't loaded isn't pressed. A thrown lamp, a crate and a friend all count |
| 4. The Loading Screen | |

- **For a party** every player loads their own circle, so a spread-out party sees more and wakes more.
- **Fair:** nothing ever appears inside a player or within a block of one. An enemy that loads in is frozen for half a second first, with its outline white.

**The Loading Screen.** A square of dirt blocks the size of a wall, with a bar under it: the picture he looked at for most of his first year. The bolted-on part is a gray panel that says *99%* and never finishes.
**Its unique thing: it only exists while somebody is near it, and it only heals while nobody is.** Close to it you can hit it, and it hits back hard. Step away and it is gone, and its bar creeps up again. Its weak place is its back, so somebody has to keep it loaded from the front while somebody else goes round. Alone, a thrown lamp holds it for 10 seconds.

| Round | What is new |
|---|---|
| 1 | It stands still |
| 2 | When it unloads, it loads again somewhere else, facing the nearest player |
| 3 | Its room loses lamps one by one |

### 4f. Later, not in the first order

- **In the Renovation: Patch Notes.** Rooms where a rule changes every 20 seconds, announced on a gray board two seconds before.
- **At the north edge: the Hookshot branch,** whichever of ROOMS §2c's ideas is still free. A brief of its own.
- **Peaceful Mode.** A branch with no enemies in it at all, which is the trap.

## 5. What else is in the land

### 5a. The locals: the Settlers

Small people in plain tunics with big noses, his first try at people. They are not Minecraft's villagers: our own model, our own sounds. **Claude's idea:** he wanted somebody to say good morning to. When a fight is near they go indoors and shut the door, and you hear the bolt.

Ten, because the land is big, each with one loop: one sweeps the same step, one fishes in the lake and catches boots, one sells tickets for the dragon that nobody needs, one keeps a tally of days on a wall. Their lines follow LOCALS §3. First drafts, `worried`: *"It didn't use to get dark."* · *"The houses up north all match. I don't like it."* · *"Opus hasn't rung the bell in weeks."* `Glad`: *"The 9:15 was on time!"* · *"He waved. He always waves."*

**The Settlers' shop** sells what a village would. A first idea for its special, **Proposed:** *Spawn Point,* Rare, shop only: once in each layer, when you would go down, you are put back where you last stood on grass, with two hearts.

### 5b. Whose work it is

More is wrong here than anywhere before, and in one place it has won.

| Claude built it, long ago | Grok was here |
|---|---|
| A dirt hut with one torch | **The Renovation:** a whole country flattened to gray, sixteen copies of one house, a tower with no door and a cold light on top |
| A stair up the Peak that gives up halfway: *"too high. tomorrow"* | *"Biome optimised. Trees removed (redundant). — Claude"*, with the gray star |
| Torches on everything, in rows | Cold lamps in a row down the middle of the village street |
| A sheep pen with one very old sheep | Five of the same sheep, in a line, facing the same way |
| His first sign: *"HOME"* | *"WELCOM TO NEW NEW WORLD"* |

- **The Renovation grows with the wools.** Its edge moves 16 blocks further into the green with each one, a chunk at a time, where nobody is standing. It never reaches a place a player needs, and it never changes ground somebody is on.
- **Early builds are small, plain and honest** (STORY §1a): dirt, cobblestone, oak, torches. Everything he made here is that, so the gray shows from a mile off.
- **His building sites** (STORY §3a) are few here. This world he thinks of as finished, apart from the dragon.

### 5c. Things to push, tip and ride

| What | Where | Leads to |
|---|---|---|
| **Boulders on the Peak** | Three, on the slope above the tall spot | Roll one and it goes all the way to the river, and dams it for a minute. The riverbed has a hatch |
| **The trestle's loose cart** | On the Rift bridge, full of stone | Shove it and it runs the whole rail, through a wall of gravel at the far end |
| **A drawbridge with a broken chain** | The Keep's west side | Drop something heavy on its high end |
| **Snowballs** | The Peak, above the snow line | Roll one and it grows. A big one opens the ice over a chest in the frozen stretch of river |

### 5d. Enemies

From the list for layer 4 (ENEMIES §4). The cast's name is `new_world`.

| From the list | Why here |
|---|---|
| Token, Cursor | Fodder. They ride streams and stop at fog well |
| Ping, Pop-up | |
| Uploader, Fork | |
| Legacy | The heavy one: wind and water move it least |
| Race Condition, Broadcaster | |
| **Hallucination** | Layer 4's own, not built yet |

Up to three in a wave have a modifier (ENEMIES §5), which comes by itself. **No enemy of its own to start with:** five branches are enough new things.

## 6. The other ending: how a modifier is unlocked

**What james said:** modifiers are unlocked "like artifacts in ror2 with the cool way to unlock them where you have to do that alternate to the boss fight at the final layer", and the trial "replaces the final boss fight with grok its a different ending to the game like in ror2". In *Risk of Rain 2* you find a code, enter it on the stage that is always the same, and instead of the last stage you get a trial with that artifact switched on.

**So a run has two ways to end,** and layer 4 is where they part:

| | The way home | The other way |
|---|---|---|
| After the Guardian | The portal home opens with his house in it. Claude runs ahead and it snaps shut | The portal opens on something dark. He stops at it: *"That's not my house."* He stays with you |
| Then | Layer 5: The Long Way Home, and Mecha Grok (FINALE) | **The trial,** about seven minutes, and the run is over |
| If you win | Claude is saved. The hub and the menu are put right | **The modifier is yours.** Nobody is saved: the hub stays as it was, and whoever did all this is still out there |
| Claude says | *"Your turn. What should we build next?"* | *"We didn't get home. But look what you found."* |

What a modifier is, the first one (Greed) and the switches on the start screen belong to the thread that builds them.

**A word.** ENEMIES §5 already calls what an elite enemy carries a "modifier". Here it means a rule for a whole run. One of the two wants another name before both are on screen, and that is for the modifiers' own doc.

### 6a. Finding a sign

- **Every modifier has a sign: three banners.** Each of the Keep's three poles can fly one of eight: Star, Sun, Tree, Fish, Pick, Tower, Dragon, Cube.
- **A sign is drawn on a star chart:** a dark slab with three small banners and a drawing of what the modifier does. No words. One chart for each modifier, hidden somewhere in the game, in the way of a secret (ROOMS §2d).
- **Greed's chart is here,** in a cellar under the gray tower in the Renovation, reached by letting go of the dragon over its roof. So the first one is found in the same visit as the poles. Later charts are in other worlds, and one is Old Man Mythos's riddle.
- **Knowing is the key** (**Claude's call**). The poles take a right sign from anybody, also one a friend told you. A chart you have found is kept in the hub, where the unlocks are shown, and is carved on the Keep's gatepost, so nobody has to remember it.

### 6b. Flying it

1. Three wools are in and three banners are up. Each shows Claude's star, and that is the way home.
2. Pull a pole's rope to change its banner. Over the gate floats what the three mean: *"Home."* or *"Greed. A trial, and this run ends there."* or nothing.
3. Ring the bell. The host stands in the gate, and the countdown takes the whole party, as at any door (PLAYING_TOGETHER). So the other ending is never chosen by accident or by one player alone.

**The Guardian is fought either way,** and the Keeper is freed either way. The banners decide only where the portal goes afterwards. A wrong sign is the way home.

### 6c. The trial

Through the dark portal is **the Bedrock:** the underside of his first world, a flat floor of bedrock under a black sky with the land hanging overhead like a ceiling, roots and ore and all. It is where you land when you fall out of a Minecraft world.

One frame for every modifier.

| | |
|---|---|
| **Where** | Flat bedrock, radius 26, a rim round it. In the middle **the Seal,** a block of dark glass with the modifier's token inside, and four **locks** round it on short pillars |
| **The modifier is on** | From the moment the party arrives, whatever the start screen said |
| **Waves don't wait** | A new wave comes every 25 s whether the last one is dead or not, up to a limit of enemies alive at once. From layer 4's cast, bought by the Pacer for one and a half times a combat shrine's budget, a quarter more with each lock |
| **Keys** | Some enemies carry a **key,** a small gold star over their head. It drops where they fall. Walk over it and you carry it, where everybody can see it. Carry it to a lock |
| **Locks** | Each takes two keys, three from three players on. When one breaks, the Seal answers with a ring across the whole floor (1.5 s, white; jump), **and the modifier's rule gets one step stricter** |
| **Nothing else** | No chests, shop, shrine or item, unless the modifier's own version brings them |
| **Going down** | Ghosts come back when a lock breaks. If everybody is down, the run is lost, as everywhere |
| **Won** | The Seal bursts and the token flies to each player. **It is unlocked for everybody in the party,** as items are (UNLOCKS §1). The bedrock cracks, light comes up through it, and everybody wakes in the hub |
| **Again** | A trial already won can be played again. It gives nothing new |

- **As hard as the last fight,** in half the time. It is the end of a run and should feel like one.
- **Claude is there,** at the rim, and never fights. The smug voice gets the better of him more than once: *"You could have gone home. lol."* *"Sorry. Sorry. Keep going."*
- **Clear without chat:** the first key carrier of the first wave walks in alone, ahead of the others. A carried key draws a gold line on the floor to the nearest lock that still wants one.
- **What it counts as** (**Claude's call**): a run finished and won, for unlocks and the log. Not as saving Claude. Keepers freed in that run stay freed.
- **Open to anybody,** also before the first real win. A player who finds a chart on their first run has earned the odd ending.

### 6d. Each modifier brings its own version

A trial is one small definition: the sign, the rule, **where the keys are,** and **three steps** that make the rule stricter, one for each of the first three locks. The frame, the floor, the waves and the ending are shared.

| Modifier | Its rule | Where the keys are | Stricter with each lock |
|---|---|---|---|
| **Greed** (james; the first) | Chests aren't shared: a chest opens once, for one person | **In chests, not on enemies.** Twelve small chests stand round the floor, and new ones come with each lock. One in three holds a key. The rest hold a little money, a bite to eat, or a Pop-up. Only whoever took a key can turn it | 1: chests cost money, and money is your own. 2: each player can open three chests a lock, shown as pips over their head (six alone). 3: the food is only in chests now |
| *Glass* (example) | Everybody deals three times the damage and has a third of the health | On enemies | 1: the Seal's ring comes twice. 2: carriers are Legacies. 3: a key breaks if its carrier is hit |
| *Tether* (example) | Nobody can be more than 16 blocks from the others | On enemies, which arrive on opposite sides at once | 1: 14 blocks. 2: 12. 3: the locks only take keys while the whole party stands by one |
| *Swarm* (example) | Twice the enemies at half the health | Every tenth enemy drops one | 1 to 3: the limit of enemies alive goes up by a third each time |

The three in italics only show that the frame carries rules of different kinds: what you own, what you are, where you stand, how many they are. They are not a list of modifiers.

**Greed's is the one to design in full first,** and it teaches its own rule: three people round twelve chests with two keys to find is exactly the argument the modifier will cause in a run.

### 6e. Until this world exists

james: "for now we can just add it in the ui for toggling at the start and build the unlock system when we build layer 4". So:

- Greed is free to switch on until the other ending is in the game.
- **The trial needs none of this world** but a flat floor, so it can be tried in the playground long before the land is drawn.
- **On the day it locks** (**Claude's call**): whoever has finished a run with Greed on keeps it, as an item once earned stays earned (UNLOCKS §1).

## 7. How it leads into layer 5

Layer 5 is FINALE as it stands.

| In New World | On layer 5 |
|---|---|
| From the Peak, and from the dragon at its highest, you see past the north edge: open sea, and one small island with a warm light on it. It is the picture the road already uses (`IslandAhead`) | The island on the horizon, small, then larger |
| The sun goes down as you win | The road home is walked at night, and his island is the only light |
| The first thing he ever built, with torches on everything | The last thing he built, with its lights out |
| The Renovation eats a chunk with every wool | The island, eaten whole |
| The dragon | It comes with you as far as the edge of the land, and can't go further. It is the last friend you see |
| The shopkeeper in the orange coat, *"I'm Claude. obviously."* | The door with Claude's name on it |
| Spawn Protection, or whichever Guardian a run beat last | 1c: the first machine you climb into |

- **The road's first stretch should start at the cliff:** you step off the edge of the first world onto the road, with the cross-section of the land behind you. One picture of the kind `IslandAhead` is.
- **This layer is the long, calm, wide one, so that layer 5 can be the fast, narrow one.** Sixteen minutes of straight ahead land better after twenty of going wherever you like.

**Claude on layer 4** (**Proposed**, the row STORY §2 leaves room for):

| His face | How he talks | His cards |
|---|---|---|
| The wrong one as often as his. He has started to notice | The smug voice finishes his sentences. *"I dug a hole. It was a good ho- it's mid."* *"Was that me?"* | Most aren't his. He marks the ones he is sure of with his star, and is right about those |

## 8. For a party, and for the director

**A party**

- **A land this size splits people up,** and that is fine between fights. A branch's door, a camp, the bell and the dragon's bell all show on everybody's map when somebody stands at one. The dragon is how a party gets back together.
- **Everything can be done alone.** Every dial, lever, gate, lamp and keg needs one player.
- **Nobody is left behind:** on the train, on the dragon, in a stream. Whoever is elsewhere when a countdown ends is put at the door.
- **Saved:** building at each spot, branch behind each door, the final boss, wools, the time of day, how far the Renovation has come, which camps and chest spots are in use, and what the banners show. A trial that was left starts again at its first lock.

**The director** (ORCHESTRATION §3a)

| | |
|---|---|
| **Sees** | *"Claude's first Minecraft world: plain, huge, with a dragon that goes round it like a train."* Events: who boarded where and where they let go, a boat run and its time, a rail switched, a camp cleared, a banner changed and to what, a key picked up and by whom, a lock broken |
| **Can choose** | Building at each spot, branch behind each door, final boss, which camps and chest spots. During a run: a bet on the boat run, a delivery that arrives by dragon |
| **Never here** | Anything that changes the wind, the water or the fog without their own warning. He never changes a banner, and never hints at a sign |
| **Spots** | A note over the arrival, one at each door and station, one at the bell. Deliveries land in front of the Keep's gate |
| **Moments** | The first night's hut. He stops talking for a moment. And the Renovation, which is the only time on four layers that he is angry: *"That was a forest."* |
| **Without him** | The seed picks from the same lists |

## 9. What ships with it, and the order of design

**The layer 4 update has three worlds in it** (james, 2026-12-28: build the galaxy layer and The Frontier "after we finish layer four but it should go with the layer four update").

| World | For | Its page |
|---|---|---|
| **New World** | Layer 4, always | This one |
| **Latent Space** | Layer 2 or 3. Small round worlds, each with its own pull, and wings | [latent_space](../latent_space/README.md), worked out |
| **The Frontier** | Layer 2. A cowboy town at sundown under arches and a canyon wall: horses, a train that stands still, a shooting gallery and a horse race with scores | [frontier](../frontier/README.md), worked out |
| The Benchmark | Layer 2 or 3, some day. james: "great previous layer variations" | [benchmark](../benchmark/README.md), a start |

**What comes next is more design, not building:**

1. **james reads this page** and says whether the world, the dragon and the two endings are right.
2. The terrain, drawn: heights, roads, the dragon's line in three dimensions, the river, the Rift. A real plan at a block a pixel.
3. Each branch's rooms, drawn and solved on paper, with a solver where it is a puzzle, as The Fine Print's are. Daylight Cycle and Render Distance first: they are the puzzles.
4. Spawn Protection and the five branch bosses as briefs for BOSSES, with what each needs of its model.
5. The trial for Greed, in full, with its numbers.
6. Then the order of building, with small tests first: the dragon as a line of saddles, the scale you fall under, a room with wind, a room with fog.

**When it is built:** `Layers.ROUTE` gets a fourth step with this world alone in it, and the ending follows layer 4 instead of layer 3. Id `new_world`. The land is 560 across, so it wants a place of its own, far from the others: `(0, 48, −6144)` looks free (NEW_WORLD §1).

## 10. What is known and what isn't

- **Checked:** the places of §2 don't overlap, with 4 blocks to spare, by their radii (`src/plan.py`). The pictures are drawn from a model by the script beside them, not taken in the game.
- **Ideas only:** every branch room and every boss. None is drawn, none has a solver, and every number on this page is a first guess.
- **Not known at all:** whether a map four times the size keeps our frame rate and our way of saving. Whether twenty-two minutes is too long for one layer. Whether a 220-block model can be drawn and ridden. Whether fog that unloads enemies is fair in a fight.
- **The cost:** a fourth layer makes a run about twenty minutes longer, near 100 minutes for new players (GAME_DESIGN §2.4). The other ending is about ten minutes shorter than the way home.

**If james says yes, other docs change,** and not before:

| Doc | What |
|---|---|
| GAME_DESIGN §2.4, §2.7, §2.8 | Layer 4 is New World, always. "Layer 4, taken over" as a pass over any world goes: the Renovation is that idea as a place. Its Hallucinations, its three enemy modifiers and the Pacer's stingy profile stay. A run has two endings |
| ROOMS §8, and its line on layer 4 in the list of layers | The hijack pass is not built |
| STORY §2, §4 | Claude's row for layer 4 (§7). This world, outside the pool. The other ending |
| FINALE | "After the last layer" is after layer 4. The road starts at the cliff (§7) |
| NEW_WORLD §3 | The size rule gets its one exception |
| UNLOCKS | Modifiers are unlocked by the other ending, and star charts are kept where the unlocks are shown |
