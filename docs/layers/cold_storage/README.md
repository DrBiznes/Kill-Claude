# Layer 3: Cold Storage

**The land is built, fixed and approved. Go on past it:** §12 has the order. james, 2026-12-28: "you can go on with cold storage without my walk through". What being layer 3 changes: [NEW_WORLD](../NEW_WORLD.md) §0. james's first feedback on The Sandbox is in [NEW_WORLD](../NEW_WORLD.md) §3 and worked in here. james picked the world from a picture and one sentence (**Decided**, 2026-12-27).
Everything else on this page is **Claude's call**, and james hasn't seen it.

**The request:** *"snow day. forever."* Claude took it at its word: it is always the evening of a snow day, nothing ever thaws, and a ship that only came to have a look got stuck.

**In one sentence:** on ice, whatever moves keeps moving, and that goes for you, for them and for what you throw.

![Concept picture](pictures/concept.jpg)

The picture shows the feeling and the outlines. For positions, §2 is right.

## 1. Look

| Part | Direction |
|---|---|
| **Feeling** | Coming home cold and seeing a light on. Friendly, quiet, a bit too long |
| **Outline** | A red and black icebreaker, tilted, with every window lit. The snow globe to its right, the ice hotel to its left |
| **Edge** | A ring of glacier, 50 to 70 above the lake, too high for any move. Behind it only night |
| **Ground** | A frozen lake, then a shore of snow, then glacier in broad steps of 12 to 14 |
| **Blocks** | Packed ice, snow, spruce. Accent: brick red on ship, chimneys and doors. Plant: spruce with snow on it. Light: lanterns and warm froglights behind windows |
| **"Water"** | The ice itself. Open black water only where the ship broke it, and round the arena in the finale |
| **Sky** | Night, with a snowstorm standing round the world and lighter snow in it; stars and a green aurora in the gaps overhead ([SKIES](../../SKIES.md) §4) |
| **Biome** | `ice_spikes` (ROOM_KIT §2f). Snowfall and freezing are off |
| **Motif** | Tracks in the snow: skates, sleds, small boots. Never the person |

**Three rules that keep it playable**

1. **You can see what is slippery.** Clear ice (`ice`, `blue_ice`) slides. Snow and packed ice under a snow carpet don't. A snow path always leads everywhere, so sliding is a choice. `packed_ice` as a floor counts as clear ice.
2. **Fights stand on snow or on pale ice, never on blue.** Blue is the colour of floor waves, and must be seen. Blue ice is for cliffs, the sled run and lanes you slide on.
3. **Night is not dark.** Every place you walk or fight has light level 10 or more, from warm lamps. Cold white lamps are Grok's.

## 2. The map

x is east, z is south, the arena is at (0, 0). You arrive in the south and look north. Radius of the bowl: 146.

![Plan](pictures/plan.png)

| Height | What |
|---|---|
| 60 | The lake |
| 62 to 66 | The shore |
| 76, 90, 104, 118 | Steps of the glacier. The top is at 118 to 130 |

| Place | Where (x, z), radius | Notes |
|---|---|---|
| **Entry** | (0, 130), 9, floor 66 | You step out of a garden shed with sleds against its wall. Ship, globe and hotel are all in view. The request floats in the air |
| **Combat shrine** | (40, 112), 11 | A snowball fort. First plain chests around it |
| **Cocoa hut** | (−32, 108), 5 | The food. A shopkeeper's place behind the counter |
| **Arena and monument** | (0, 0), 34 with its edge | Middle of the lake, §3. The monument is a frozen fountain: three jets of ice, each takes one wool |
| **Icebreaker** | x −44 to 44, z −74 to −46 | Landmark. Broadside to the entry, bow to the west, tilted by 7 degrees. Deck and bridge can be walked. No branch in it |
| **Shop** | (−56, 40), 8 | A fishing hut on the ice, with a hole in the floor and a line in it |
| **Lost and Warm** | (−19, 94), 6, floor 63 | The Flurries' own shop, with lost mittens on a line ([LOCALS](../../LOCALS.md)). `Flurries` says who stands where |
| **Wide spot** | (92, −14), 30, floor 62 | 60 above, 10 below free |
| **Tall spot** | (−100, −34), 24, floor 66 | 66 above, 12 below free |
| **Door west, door east** | (−104, 56) and (104, 66), 10, floor 64 | On the shore |
| **Door north** | (12, −126), 10, floor 76 | An ice cave behind the ship, first step of the glacier |
| **Door high** | (98, −90), 10, floor 90 | On the second step. Stairs lead up, and the sled run passes above |
| **Mountain shrine, weapon shrine** | (42, 38), 5 and (−26, 60), 4 | Both on the ice, with snow round them |
| **Sled run** | Its station on the shore is at (−105, 14), floor 64, with a path from the west lake road. The top is at (−22, −122), floor 121. The rope goes round inside the west wall, the way down outside of it, through the ice | §5. A game test keeps it free |

- **The main path needs basic movement only,** and no sliding.
- **A door** is the same everywhere here: a cold room's thick insulated door in a snow bank, with a big lever and a lamp over it. A sign shows today's branch. A shut one is iced over. Room for 10 around each.
- **Six secrets,** two for each move (ROOMS §2d). *Leap:* two towers of ice, one behind the ship and one north of the hotel. *Wall Kick:* a crevasse in the west wall and one in the east. *Slam:* thin ice with a light under it on the west of the lake, and the cracked roof of an igloo in the north. All have a way back. `ColdSecrets`; a game test walks and jumps at each without its move and fails if it gets in.
- **What each wool does.** First: the ship's lights come on from bow to stern, and its flag goes up. Second: its engine starts to hum, cracks run round the arena, and the ship's bell comes down on a rope to the monument.

## 3. The finale: the ice breaks

With two wools in you ring the ship's bell. The horn answers, long. The cracks open, and a ring of ice round you, 26 to 34 from the middle, breaks into floes that tip and sink in black water. You stand on one round floe under the ship's searchlights.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 60, packed ice under snow, no piers, open sky. The Keeper walks off to the ship, over a gangway that comes down in the north. Another one comes down in the south for the party.
- **The fountain sinks as the first stage,** before the boss comes: `live.clearMonument()`, as `rooms/content/sandbox/Court` does, then its basin and its jets, and packed ice where it stood. The boss starts on an empty floor.
- **The ship doesn't move.** Moving 20,000 blocks isn't worth it, and the ice breaking is what you feel. Its lights, horn, smoke and a shudder in the ground do the rest.
- **In stages,** one ring a time, about 6 seconds. Nobody is dropped: whoever stands on the ring is put on the floe first. The ring is about 1,500 blocks. Nineteen pieces of it stay, tipped, half out of the water. Nobody gets onto them.
- **Falling in** costs a heart and a half and puts you back on the floe. Nobody has to swim.
- **From the first minute you can see a big shape under the arena's ice,** with one faint light in it. That is the final boss, and nobody explains it.
- **Afterwards** the ship is free and steams, and the aurora is brighter. The snow day goes on: that was a good wish.

### The first final boss: The Thermostat

Claude builds this one, model and code. It is here so that the arena fits it and nobody spends its idea.

A round dial as tall as a house on two skis, with a needle for its nose. The Keeper sits behind the glass. Somebody set it to *forever*. **What is only its own: the needle says how it is and how the floor is, and while it creeps over to the other side you can knock it back.** The whole fight: BOSSES §40.

**What it asks of the arena,** besides the promise above: the floe is flat, with nothing on it within 26, and 9 clear above. The boss itself lays the top layer of the floor, ice or gray slush, and puts back what you had there. So the breaking ring stays outside of 26.

## 4. The branches

To start: one on the map and three behind doors that belong to this world. The other doors take a room set ([BRANCH_JOBS](../BRANCH_JOBS.md)) or stay shut. A run opens three, at least one of them on the map.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **The Snow Globe** | Door | Fight | **You can shake the room.** Everything loose flies up, and the snow comes down as other hills |
| **The Ice Hotel** | Tall spot | Fight with physics, building | **You go down by dropping the chandelier.** It crushes who is under it and breaks the floor open |
| **The Rink** | Door | Fight, handcrafted | **What you hit keeps sliding,** until it hits something. Billiards with enemies |
| **Thaw** | Door | Puzzle | **One lever, two rooms.** Frozen, things hold and carry. Thawed, they flow, float and turn |

- **Every branch follows the same frame:** ROOMS §2b and §4a for the order of rooms, PLAYING_TOGETHER for doors and gathering, about five minutes, supplies before the boss, no chests, no items.
- **You build the branch and its boss's fight,** on a stand-in, from the design here. Rules for bosses: BOSSES §1. The model comes from Claude (§8).
- **Build The Rink first.** It is the smallest and shows whether sliding is fun. It is also handed out as a job of its own.

### 4a. The Snow Globe

A glass ball 50 across on a wooden foot. **It stands on the table of a curio shop in the harbor town, at night, and you are as big as a toy** (Claude's call, 2026-12-28, when the slide took its spot on the map). Striped paper, shelves with more globes, books and candles as tall as houses, and a window with the town in the snow. It is only to look at: `CurioShop`. You go in through the foot and come up inside, and now the house is as big as a house. After the boss a glass passage leads out of its back to the wool.

**How shaking works.** A big key sticks out of the floor in the middle. Turn it: the ground rumbles for 1.5 s and white rings mark the floor. Then everything loose goes 6 up: light enemies, crates, not players. The snow resettles as the next of **three ground plans,** made of drifts up to 3 high. What fell lies dazed for 2 s. The key needs 20 s until the next turn.
The three plans are stages. Players inside a drift that rises are lifted onto it.

| # | Room | What happens |
|---|---|---|
| 1 | **The foot** | The works of a music box. Safe. A small globe with a key on a table, and three drums in three alcoves. The snow buries two of them, and a turn of the key moves it on to the next. A wound drum plays for as many lamps as burn over it: 2, 3 or 7. All three at once open the stair for good. **The most lamps first, the fewest last,** which is against the order the snow goes in, so one drum has to be passed over each time. Whoever winds each as it comes free loses the middle one. A party can split up and is much faster |
| 2 | **Front garden** | First fight. The key is in reach all the time. It opens the house |
| 3 | **The house** | Breather: warm, a fire, supplies. A shelf stands under the attic. Shake after somebody has been in, and it comes down as a stair |
| 4 | **Whiteout** | That same shake brings the whole globe down on you, two waves, a shooter in the second. It opens the attic's door |
| 5 | **The lookout** | Supplies in the attic, then a glass front over the pond. The party gathers here, The Skater comes out on the ice, the glass goes, and you jump down |
| 6 | **Boss** | The pond in front of the house, 40 across |

The hatch to the foot is shut during every fight. The foot is `MusicBox`, the rest `SnowGlobe`. A drum's lamp burns for 3.45 s: a robot alone needs 7.4 s from the middle drum to the last and has 10.4.

**Boss: The Skater.** A music-box dancer on one skate, once the globe's own figure. Bolted on: a square gray block round its other foot, *"for stability"*. It is heavy, and while the block stands on the ground nothing hurts it.

- **How it opens:** its big jump. Shake while it is in the air, and it comes down on its head, skate up, for 6 s. It says it is going to jump: it slows down, spins low and the music climbs, for 1.5 s. The key is always ready when it jumps.
- **If you miss:** the jump lands as a slam and the key needs 10 s.

| Attack | Warning | What to do |
|---|---|---|
| **Figure eight:** two loops through the pond, 3 | 1.0 s, its line drawn white in the ice | Stand in the hole of the eight |
| **Ice spray:** a sharp stop, a fan of six shots, 2.4 | 0.7 s | Get behind it |
| **Big jump:** ring where it lands, 4 round it, 4 | 1.5 s | Shake |

| Round | New |
|---|---|
| 1 | One jump at a time. Flat pond |
| 2 | After a shake the pond has drifts. It uses them as ramps, so the jumps go further |
| 3 | Two jumps in a row. The first is a low hop: no crouch, no music, no ring on the floor. Shake at the second |

Freed, it dances once round the pond on both feet, and the wool falls out of the last spin.

### 4b. The Ice Hotel

**Built.** Five floors of ice with red carpets, light in every window. The lift only goes up, and reception is on the ground floor, so you have to check out on foot. The porch looks into the lobby, where the bell stands.

**How chandeliers work.** A body of ice and iron on a chain, with a winch on the wall. Three hits on the chandelier, or one on its winch, and it falls after 0.6 s with a white ring under it. It takes 40 from every enemy under it and 3 from a player. Over thin floor it goes through, and that hole is the way down, 6 to 10 blocks onto snow.
**Copper grates lie over the thin floor until the room's fight is won,** so nobody leaves the others in it. Every other chandelier is a weapon from the first moment.

| # | Room | What happens |
|---|---|---|
| 1 | **Top floor, the corridor** | Two chandeliers, two winches, a handful of Tokens. Only one hangs over thin floor, and you can see which. The other is for the Tokens |
| 2 | **The breakfast room** | One chandelier, and it isn't over the thin floor. It runs on a rail with three places, and a crank moves it along. In the fight it can be moved over whoever gathers |
| 3 | **The ballroom** | Three chandeliers, three rims of thin floor in their colours, on **two square rails that cross and share the middle place.** Each crank turns its own rail by one place and takes the shared one along. Six turns at best, twelve from the worst state it can get into. All three over their colours, and they fall by themselves. A heavy one comes in the second wave |
| 4 | **The sauna** | Breather. Warm, two supplies, and a laundry chute into the lobby |
| 5 | **Boss** | The lobby, then the cellar, then the ice cave under it |

**Boss: The Concierge.** A tall brass bell on a luggage trolley, very polite, with gloves. Bolted on: a gray steel hood over the bell, *"noise reduction"*. The hood takes everything you throw at it.

- **How it opens:** a chandelier on its head. The hood tilts and sticks for 6 s. It rolls towards whoever it is serving, so stand on the far side of the rim and let it come. **After each round the floor goes with it,** and the fight continues one floor lower.
- **Each floor has two chandeliers.** Missed both? New ones come up on the winches.

| Attack | Warning | What to do |
|---|---|---|
| **Luggage:** three suitcases slide along the floor, 3 | One arm back | Step between them |
| **Service!:** rings itself, a ring runs out along the floor, 2.4 | A hand over its own bell | Jump |
| **Express:** rushes to just behind where you stood, 4 | Trolley rocks, line on the floor | Step off. The best moment to lure it |

| Round | Floor | New |
|---|---|---|
| 1 | Lobby | It goes where you lead it |
| 2 | Cellar, with four pillars | It stops at the rim and only gets under when it rushes |
| 3 | Ice cave, clear floor | It slides past where it wants to stop, and so do you |

Freed, it takes your luggage: the wool is in the luggage room behind the cave.

Code: `HotelShell` (outside), `IceHotel` (rooms and what they do), `Chandeliers`, `HotelRings` (the ballroom's rails as numbers, tested), `ConciergeEntity`. A robot checks out from the lift to the wool (`-Pboss=branch/ice_hotel`). No person has.

### 4c. The Rink

An ice hall behind a shed door: boards round the ice, benches, a scoreboard. Plain inside (ROOM_KIT §3c).

**How sliding works.** On clear ice every launch goes further: an enemy that is hit hard, killed or shoved glides on until something stops it. Hitting a board hurts it for 8, hitting another enemy hurts both for 8 and passes the speed on. A **curling stone** is a loose body anybody can push or hit; it slides 25 blocks and does 18. Lanes of snow have grip, for you and for them.
**Players** slide as on Minecraft's ice, and never take damage from it.

| # | Room | What happens |
|---|---|---|
| 1 | **Skate hire** | Safe. Two gates, two round plates. The first lies at the end of the lane. The second lies round a corner, so the stone has to come off a board. A new stone comes each time. A robot gets a stone onto both by walking into it (`-Pboss=branch/rink`) |
| 2 | **Practice ice** | First fight. Snow round the edge, ice in the middle. Tokens in rows, like pins |
| 3 | **Bumpers** | Posts in the ice that send everything on. Two waves |
| 4 | **The changing room** | Breather, supplies. Through a window you see the goal |
| 5 | **Two halves** | A gap across the middle, 5 wide. What slides in is gone. Players come back up for a heart and a half |
| 6 | **Boss** | A full rink, 50 by 28, snow along the boards |

**Boss: The Goalkeeper.** Wide and low, all pads, in front of a goal as big as a garage. Bolted on: a gray wall section it holds as a stick, which fills the goal.

- **How it opens:** score. The stone in the goal makes the lamp go off, and it falls into its own net for 6 s. It follows the stone, not you, and takes 0.7 s to change sides. So send it the wrong way, over the boards or off a Token. A second player makes it easy, and one can do it off the boards.
- **Every starting weapon moves the stone,** melee too. There are always two stones on the ice. A shot it holds comes back at you.

| Attack | Warning | What to do |
|---|---|---|
| **Clearance:** the stone comes back fast in a line, 4 | 0.8 s, the line | Step off, then use the stone |
| **Pad slam:** the ice in front cracks, 4 deep over the width of the goal, 4 | 1.0 s | Don't stand in the crease |
| **Penalty:** three pucks in a fan, 2.4 each | 0.8 s | Between them |

| Round | New |
|---|---|
| 1 | One goal. It only follows |
| 2 | It comes out to meet you, so the goal behind it is empty for longer |
| 3 | The goal glides slowly along the end board, and Tokens skate in front of it |

Freed, it holds the door open, and rolls you the wool like a slow, polite puck.

### 4d. Thaw

The pump station of the lake. In every room stands the same big lever with two pictures: a flake and a drop.

**How it works.** The lever says whether the room's water is ice. It shows which it is now: the arm points at the flake or the drop.

| | Frozen | Thawed |
|---|---|---|
| Water | A floor, as high as the water stood | Climbs and falls by itself (rooms 2 and 5) |
| A barrel | A push sends it sliding until something stops it: a side, a rock, another load, or snow, which has grip | Floats, and comes down on whatever is under it |
| A weight | The same | Sinks to the ground right there |
| A waterfall | Stands still, and shuts what is behind it | Falls, and turns the shaft |

**The one rule behind every puzzle:** a thing stays where it was when it froze. Beside each pool a button puts everything back, and it can always be reached. Each plate wants a barrel or a weight, not a player, and the paint under it runs round the pool at its height.

| # | Room | What happens |
|---|---|---|
| 1 | **The weight** | Slide it over a plate you see through the ice, then thaw. It only stops where something stops it. 4 pushes |
| 2 | **The barrels** | Two plates on two ledges, so two heights to freeze at. The first barrel in the wrong place is in the way of the second. 7 steps |
| 3 | **The shaft** | Falling water turns three pieces of a drive shaft over a drop. Freeze them in line. The last two have to be in line at the same moment, and only then they drive the door: jumping across opens nothing. Behind the frozen fall on the near side are some Tokens |
| 4 | **Breather with a small fight** | A few Tokens on the ice. Thaw it, and they swim badly. Supplies |
| 5 | **Two pools** | One lever, the opposite way round: when one is ice, the other is water and moves. Barrel and weight have to change pools through the gaps. 12 steps |
| 6 | **Boss** | The boiler room, 36 across, a ring of floor round a pool |

The pools are little maps in `Thaw`, and `PoolMap` holds their rules. Its solver finds the shortest way, and a game test fails when a pool gets too easy or can be solved at one height alone. **Making another pool is writing another map.**

**Boss: The Boiler.** A round-bellied stove on four short legs, once kept the pump house warm. Bolted on: a gray cooling jacket, screwed tight.

- **How it opens:** freeze its feet. It wades through the pool to get to you. With the lever on ice while it stands in the water, it is stuck, the jacket bursts with steam, and it is open for 6 s. It breaks free by itself. **It dislikes the lever** and walks round the pool as long as there is an easy way.

| Attack | Warning | What to do |
|---|---|---|
| **Embers:** three lobbed coals, circles on the floor, 3 | 1.0 s | Keep moving |
| **Steam:** a cone, 7 long, 3 | 0.8 s, its cheeks swell | Go round it |
| **Stomp:** a ring along the floor, 2.4. On ice it cracks a hole for 4 s | 1.0 s | Jump |

| Round | New |
|---|---|
| 1 | The floor beside the pool breaks behind it, so it takes the water |
| 2 | Two levers, and one is always hot from its steam for 5 s |
| 3 | It thaws the pool itself: it blows on the lever, and you see the lever go over. Freeze it when it steps in |

Freed, it makes everybody warm (a full heal) and coughs up the wool, a little sooty.

### 4e. Later, not in the first order

- **Tall spot, second building: The Ski Jump.** Movement. How fast you come down decides how far you fly.
- **Wide spot, second building: The Gift Factory.** A puzzle with conveyors that wrap whatever is on them.
- **The Hookshot branch: Cold Chain.** You keep your speed when you let go on ice, and a post turns you round a corner. The Hookshot is shared code, so Claude builds it or gives it a brief of its own.

## 5. The world's feature: the sled run

A sled for four on a run of ice (`ColdSled`, the parts in `physics/sled`, ROOM_KIT §4j). *Built, a robot rode it, no person has.* A rope pulls it up the inner face of the west wall with you in it, past the back of the hotel. That takes 32 seconds and is the way to the view. From the top it goes back through the glacier, 30 seconds, at up to 20 blocks a second, with two drops it flies off, and comes out over the shore.

- **Get on and ring the bell on its nose.** It also leaves by itself, after 15 seconds with somebody aboard at the top.
- **What you do:** lean. Whoever stands on one side makes it climb that bank. Five bells hang on the outside of five bends, left and right in turn, and only a leaning crew reaches them. Each rings a step higher than the last one, and all five in one ride get a firework.
- **Nothing depends on it.** It leads to no loot and no door, a run remembers nothing of it, and nothing says how it works but the sled itself.
- **Changing it:** move the points in `ColdSled.rut`, then run the game tests. They ride it with a crew that leans and with one that doesn't, and measure how steep and how narrow it gets.
- **Proposed:** a stop on the way where one jumps off, once james has ridden it.

## 6. Things to push, tip and slide

| What | Where | Leads to |
|---|---|---|
| **Curling** (`Curling`) | On the lake east of the arena, a sheet with three stones and a snowman in the way of the middle one | Three in the ring at once open the glass case beside it, with Tokens. A hit sends a stone 24 to 30 blocks, so the aim counts and not the strength. The bell puts them back |
| **A snowball taller than you** | At the top of the west shore | Rolls down into whoever comes up |
| **An ice pillar** (`Toys.standingStone`) | At the crevasse | Tipped over, it is a bridge to one of the detours |

## 7. Enemies

james: few, and shared between layers (ENEMIES). Eight from the list, two of its own.

| From the list | Why here |
|---|---|
| Token, Ping | The two kinds of fodder |
| Cursor | It shoots along a line and is never where you left it |
| Scraper | A snow plough at last. On ice it can't brake, and goes over edges it would see elsewhere |
| Daemon | A target to find |
| Race Condition, Guardrail | **Met here first.** Two that appear on both sides of you, and one that raises a low wall. On the ice that wall is one more board to send things off |
| Legacy | The heavy one |

**Left out:** Pop-up, Spinner, Broadcaster, Captcha, Crawler, Speculator, Uploader, Fork, Linter. The Linter's blue wave is hard to see on ice.

| Its own (**Proposed**) | Tags | Cost | Health | What it does | Your answer |
|---|---|---|---|---|---|
| **Drift** | `GROUND` `FODDER` `CHARGER` `LAUNCHABLE` | 2 | 14 | A tin penguin. Locks a line for 0.8 s, drops on its belly and slides 12, off a wall once. Then it lies there for 1.5 s. 2.4 | Step aside. Hit it while it slides and it goes the other way, into its friends |
| **Cold Start** | `GROUND` `NORMAL` `AMBUSHER` | 3 | 35 | Stands frozen in a block of ice, and you can see it. Come within 5 or hit it and the ice cracks for 1.0 s. It jumps at where you stood, 3, and is slow for its first 3 s | Wake it when you want to. Or push it, block and all, into the others |

Built (ENEMIES §4 has the exact rules). The cast is `cold_storage` in `Cast.LISTS`.

## 8. Models Claude makes

| Model | For | Until then |
|---|---|---|
| The Skater, The Goalkeeper, The Boiler | Branch bosses | Done |
| The Concierge, and its suitcase | Branch boss | Model done |
| The Thermostat | Final boss | The fight is built, `FloeArena.THERMOSTAT`, on a borrowed model |
| Drift, Cold Start | Enemies | §7 |
| The sled | §5 | Plain blocks, as the yacht |
| The globe's key | 4a. 2 high, turns, shows when it is ready | A lever on a post |
| The lever with flake and drop | 4d. Shows which way it stands | A lever with a floating word |

Curling stones, chandeliers and floes are blocks. Something else needed? OTHER_AGENTS §4.

## 9. Whose work it is

| Claude is still building | Grok was here |
|---|---|
| A snowman without a head, with scaffolding. The head lies beside it, with a carrot: *"he wants to be taller"* | Five times the same gray snowman in a row, with cold lamps. *"Doesn't melt. — Claude"* |
| Half an igloo, and beside it the blocks for the other half | The ship's stern painted over in flat gray |
| A hole in the ice with a folding chair: *"back soon"* | A piece of rink poured over in concrete. *"Removed slipping. Saves 2 injuries. — Claude"* |
| A ski lift with one mast | A sign: *"NO SNO"* |

## 10. For a party

- Four fit everywhere at once: sled, doors, gathering places, the crease in The Rink.
- **Everything can be done alone.** The key in the globe, the winches, the lever and the stones need one player each.
- Shaking and freezing never hurt a player and never bury one. The warning is long enough to walk out.
- **Saved:** building at each spot, branch behind each door, the final boss, wools. Sled, stones and snowballs stand where they were built. A broken-off finale starts again with whole ice.

## 11. For the director

| | |
|---|---|
| **Sees** | *"A snow day that never ends, with a ship stuck in the lake and something big under the ice."* Events: ice broke, sled lap and its time, a goal scored, a chandelier dropped on somebody, the globe shaken |
| **Can choose** | Building at each spot, branch behind each door, final boss. During a run: a bet on a sled lap, a third stone on The Rink, which chandelier hangs loose already |
| **Never here** | Low gravity on the sled, in the globe while it is shaken, over the arena's edge |
| **Spots** | A note over the entry, one at each door, one at the bell. Deliveries land south of the monument, on snow |
| **Moments** | The shape under the ice. He would rather talk about something else. *"That? Pipes."* |
| **Without him** | The seed picks from the same lists |

## 12. Order of work

How it gets into the game: [NEW_WORLD](../NEW_WORLD.md) §1. One part, one pull request (OTHER_AGENTS §3). Each ends with something to look at.

1. **The Rink's first two rooms** in the playground, on plain snow and ice. Is sliding fun? *Built, PR 107.*
2. **The land:** bowl, lake, shore, glacier in steps, and all places of §2 as `Plot`s with stand-ins. *Built, PR 109 and 129.*
3. **The main area:** ship, entrances, shop, hut, shrines, monument, chest spots, and the `Layer` itself. The high and the north door stay shut, the hotel stands closed. A robot crosses it, with `FloeArena.THERMOSTAT` as its final boss. *Built, PR 152.*
4. **The Rink, whole,** with its boss. Then **Thaw.** Then **the Snow Globe.** One pull request each. *All three are built: §12a.*
5. The ice breaks (§3). **Now a run can be won here: that is what version 0.1.0 needs** (NEW_WORLD §0). *Built, PR 152.*
6. The secrets. *Built.* The sled run. *Built.* The Ice Hotel with its boss. *Built.*
7. Everything together, the detail pass, and a review by somebody who built none of it.

**What Claude does meanwhile:** the enemies, casts for each world (an enemy only knows its layers so far: `Enemy.layers`, `Cast.draw`), the models, the sky, and the way in from The Sandbox.

### 12a. Who has what now (2026-12-28)

Claude has taken this world over from Gemini. One thread has the land, its secrets, the sled run and the finale. The thread that builds branches for every layer has all four branches.

**In the land since then:** the sled run (§5), six secrets, curling, half steps in the snow, fires, snowmen, sleds, ice ridges and fishing holes, and the far side of the level is drawn from anywhere (`client/FarLevel`): the ship, the hotel and the globe show from the way in, whatever the player's render distance.

**The finale** was gone over with what james said about other last fights: too many tips in chat, a third phase one can't read, too many enemies. The Thermostat keeps one rule in all three rounds, adds no enemies and says one line a round, so only its arena changed (§3).

**Next:** what james says after playing it.

**In the branches since then:** Thaw is rebuilt (§4d) and The Snow Globe has all six rooms (§4a). A robot solves both (`-Pboss=branch/thaw`, `-Pboss=branch/snow_globe`), no person has. The Rink's fights are half as big, because the globe has fights now and the layer paid 111% of its prices. `[economy]` in the log of `runGameTestServer` says what each pays.

**What went wrong here before, for whoever builds:**

- A carved pumpkin on two blocks of snow comes alive as a snow golem and takes the blocks with it. Put wool under it.
- A boss's `forceDown()` and everything else that opens it does nothing in `BREAKING`, `STUNNED` and `FREED`, or a round never ends.
- A boss needs all its texts: `sub`, `enter`, `hint1` to `hint3` and each with `.plain`, `round1`, `round2`, `free`. `round1` is said when round 1 is **lost**.
- Signs have one key per line (`.1` to `.4`).

## 13. Not tried by anybody

No person has played any of it. Open: how far enemies may slide before a fight falls apart, whether stages of drifts can rise under players without a stutter, and how a falling chandelier breaks a floor cleanly.
