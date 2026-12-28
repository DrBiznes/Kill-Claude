# Layer 3: The Cache

**The land, the tide, the bell, the secrets and the finale are built. What is left: §12a.** What being layer 3 changes: [NEW_WORLD](../NEW_WORLD.md) §0. james's first feedback on The Sandbox is in [NEW_WORLD](../NEW_WORLD.md) §3 and worked in here. james picked the world from a picture and one sentence (**Decided**, 2026-12-27).
Everything else on this page is **Claude's call**, and james hasn't seen it.

**The request:** *"sunken treasure but i can breathe."* Claude built the bottom of the sea with the treasure on it, and then had to put the sea somewhere. It comes and goes.

**In one sentence:** water lifts what floats, and you decide how high it stands.

![Concept picture](pictures/concept.jpg)

The picture shows the feeling and the outlines. For positions, §2 is right.

## 1. Look

| Part | Direction |
|---|---|
| **Feeling** | Finding a secret place. Big, green, quiet, with one warm light from above |
| **Outline** | A chest as big as a house in a shaft of sun. A shipwreck hanging on chains to its left, a round copper pump tower to its right |
| **Edge** | The cavern's own wall, and a ceiling with one round hole in it, 38 in radius, straight over the chest |
| **Ground** | Pale sand in low steps, a mound under the chest, rock shelves round the wall |
| **Blocks** | Prismarine and stone in wide beds, dark oak, sand. Accent: gold on chests, copper on machines. Plant: coral in groups of one colour, tall kelp. Light: the shaft of sun, and warm lanterns |
| **"Water"** | The sea, §3. Three thin falls come down from the hole's rim |
| **Sky** | Only through the hole: bright noon. The cavern has a green haze that never hides the far wall. **Built** (`client/sky/CacheScene`), and it lights the floor too: nothing here needs a lamp to be seen. `levelViews` shows daylight, `roomShots` the real thing |
| **Biome** | `warm_ocean` (ROOM_KIT §2f) |
| **Motif** | Labels. Claude has put a tag on everything he hid: *"spoon. nice one"* |

**Three rules that keep it playable**

1. **Nobody has to swim or dive, and nobody can drown.** Fights never stand in water deeper than one block. james found jumping in water odd (PLAYTESTS), so water is for floating things and for getting across.
2. **A cavern, not a cave.** Every place you walk or fight has light level 10 or more. Cave noises are off.
3. **Teal, blue, purple and red belong to attacks where you fight.** Prismarine and coral stay in walls, ceiling and terrain. Fight floors are sand, planks or plain stone. Gold is never a fight floor either: orange warnings vanish on it.

**Chests are always honest.** Everybody expects a mimic here. There is none in the main area, ever: a player must be able to trust a chest (STORY §3).

## 2. The map

x is east, z is south, the chest is at (0, 0). You arrive in the south and look north. Radius of the cavern: 140.

![Plan](pictures/plan.png)

| Height | What |
|---|---|
| −30 | The lost city in the deep, §5a |
| 26 | The grotto under the blue hole |
| 38 | Bottom of the lagoon |
| 44 | The sand |
| 48 | The mound, and the arena in the chest |
| 58 | The entry's ledge |
| 78 | The shelf in the north-east |
| 170 to 110 | The ceiling, highest in the middle |

| Place | Where (x, z), radius | Notes |
|---|---|---|
| **Entry** | (0, 126), 9, floor 58 | You come out of a crack in the wall onto a wooden ledge. The chest stands straight ahead in its light. The request floats in the air |
| **Combat shrine** | (40, 106), 11, floor 44 | In a ring of old cannons. First plain chests around it |
| **Food** | (−30, 102), 5 | A galley stove under a sail. A shopkeeper's place behind the counter |
| **Chest, monument, arena** | (0, 0). Outside 66 by 62, 24 high without the lid | §4. The monument is its lock: three keyholes on the south side, each takes one wool |
| **Lagoon** | A ring from 46 to 57 round the mound | §3. A causeway in the south is dry at every tide |
| **Tide wheel** | (16, 74), 4 | A ship's wheel on a pump, in view of the causeway |
| **Shop** | (66, 64), 8 | Under an upturned rowing boat |
| **Finest Findings** | (−22, 86), 6 | The Bottlings' own shop, a huge corked bottle beside it ([LOCALS](../../LOCALS.md)). `Bottlings` says who stands where |
| **Wide spot** | The hull hangs over x −118 to −59, z −52 to −14, lowest point 54 | 40 above, and the sand under it stays free. A gangway leads up from the south-east |
| **Tall spot** | (98, −14), 22, floor 46 | 60 above, 14 below free. Shape the ceiling so |
| **Door west, door east** | (−106, 52) and (110, 54), 10, floor 46 | In the cavern's wall |
| **Door north** | (0, −116), 10, floor 46 | Behind the chest, between two anchors |
| **Door high** | (96, −84), 10, floor 78 | On the shelf. A stair along the wall leads up, the bell stops there |
| **Elevator and blue hole** | (56, −88), 14 | §5. The deep under it is 31 wide all round |
| **The iron whale** | x −116 to −76, z 2 to 18 | §5b. Its mouth is open towards the west road |
| **Mountain shrine** | (−34, 64), 5 | In view of the lock |
| **Weapon shrine** | (74, −112), 4, floor 26 | In the grotto, reached by the bell or a long stair |

- **The main path needs basic movement only,** at low and at high tide.
- **A door** is the same everywhere here: a round copper hatch with a wheel, in a ring of rock. A sign shows today's branch. A shut one is grown over with coral. Room for 10 around each.
- **Six secrets,** two for each move (ROOMS §2d), all with a way back. **Built** (`CacheFinds`). *Leap:* a crow's nest on a mast in the sand, level with the entry's ledge, and a pallet of cargo on a chain beside the high shelf. *Wall Kick:* a crack in the west wall and one in the south-east wall, each up to a room with a barred window. *Slam:* a lid on a rock in the lagoon, bare at every tide, and one in the grotto.
- **What each wool does.** First: a key turns in the lock, and the first two chains between lid and ceiling pull tight. Second: the lock falls off, the chains start to hum, and the lid opens by a crack. Gold light comes out. **Built** (`CacheChest.wools`), without the hum; the lock lies on the mound afterwards.

## 3. The tide

**The party sets it,** at the tide wheel. Not a clock: nobody waits for water. It takes about 4 seconds, with a horn and foam at the edge first.

| | Low | High |
|---|---|---|
| Lagoon | Ankle-deep at 39 | Up to 43, the edge of the sand |
| You can reach | The lagoon's floor, all the way round through a tunnel under the causeway, and a den in the mound's north side with a chest | Two rafts have come up and lie as bridges to the west and to the east |

- **Built** (`CacheTide`, `CacheLagoon`). Each layer is worked out from the land itself, so water goes to the nearest wall and no further. The run takes it out again. The back of the den is above high water: nobody is caught in it. The older `Tide` is for the playground's plot.
- **No branch, shop, shrine or secret depends on it.** It opens shortcuts and one chest.
- **Water that moves is expensive.** The ring is about 3,600 blocks wide open, times 4 high: **15,000 blocks, and that is the limit.** One layer of blocks a second, laid as full source blocks without neighbour updates, and none left behind (PLAYTESTS: the tower's water did). Everything else about the sea, such as the falls and the far pools, stands still.
- **Try this first.** If it stutters, the ring gets narrower. It is not worth a worse frame.
- **When the finale starts** the tide goes low by itself and stays there.

## 4. The finale: the chest opens

*A chest too big to open alone.* With two wools in you ring the ship's bell beside the lock. Four chains pull, dust comes down, and the lid goes up in three jerks. The front falls outwards and becomes the ramp you walk in on. When you are all inside, it closes behind you. The sun shines straight in.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 48, dark oak planks, no piers, open above. Coins and treasure only against the walls, outside the 26. The Keeper walks out over the ramp to the light.
- **In stages.** The lid is about 6,000 blocks in three positions. If that is too many at once: chains, dust, and the lid gone behind it.
- **Party:** the usual countdown at the bell. Who is not inside is put on the ramp.
- **Afterwards** the lid stays open, and in the middle lies what the treasure was all along: a small box with a tag, *"for whoever comes"*. In it are cookies.

### The first final boss: The Collector

Claude builds this one, model and code. It is here so that the arena fits it and nobody spends its idea.

A huge octopus of copper with a diving helmet for a head, sunk in the middle of the floor. The Keeper looks out of the helmet's window. It has collected the whole room and will not share. **What is only its own: its arms come up through the floor, each with something it took,** an anchor, a hose, a bell, a stolen idol, and fights with that.
Hit an arm until it lets go, and you have one weapon less against you. When every hand is empty, the head heaves itself up to see what is wrong. Many small things, where The Thermostat is one big one. The whole fight: BOSSES §42.

**What it asks of the arena,** besides the promise above: nothing on the planks within 20 of the middle, and 10 clear above. It changes no block.

## 5. The world's feature: the elevator

**Decided** (james, 2026-12-28): the elevator "is a cool idea", and The Cache should "go more 20,000 leagues under the sea like the disneysea ride". Everything in §5 to §5c is Claude's call from there. **It is our own drawing:** no Nautilus, no names, no shape from the film or the ride.

A little submarine for four, copper and riveted iron, on four toothed rails that run from the high shelf to the bottom of the deep. One great round window to the south, one to the west, doors to the north and the east. Four stops: the shelf at 78, the sand at 44, the grotto at 26 and the lost city at −30.

- **Built** (`CacheBell`), out of blocks. It goes round by itself and rests 5 s at each stop. A small bell on a post at every stop calls it. No lever: a ride that stops where you expect it won over one that might not.
- **Going through the water is the moment.** Under the hole's lip water falls from springs in the rock all round the shaft, and the cabin sinks through the middle of it, dry.
- **Nothing depends on it** but the deep, and it always comes back there by itself. Stairs lead to the shelf and to the grotto.
- **Rings and rails keep 6 blocks from its middle.** At 5.7 their corners caught the cabin on its way up.

### 5a. The deep

**Built** (`CacheDeep`). A closed chamber under the grotto, 45 high, that you only see from the elevator and from its floor.

1. **The reef:** shelves of coral with lights in them, weed hanging from their edges.
2. **The wrecks,** three of them, on crags. Somebody left a light on in each.
3. **What sank them.** A squid at the south wall. Its eye (a Sable body) follows the cabin all the way. At its height the cabin stops with a clang and is shaken for 3 seconds. Then it lets go, and the cabin falls the rest of the way, slower than a jump, so nobody in it is lifted off the floor. Two of its arms sway by themselves.
4. **The lost city:** a round square with a basin, houses up the walls with their lights on, a temple with a loot chest, a clam with a pearl.

It is dry. Whoever jumps down the shaft lands in the basin, unhurt. Its blue haze belongs to `client/SeaLight`.

### 5b. The iron whale

**Built** (`CacheWhale`). Somebody's submarine on the west sand, 40 long. You walk in through its mouth, over its jaw. A salon with four round windows, armchairs and books, and **an organ:** press the keys and it plays the first bars of Bach's Toccata in D minor. Behind it the engine and a loot chest. It blows from its blowhole every eleven seconds, and its screw still turns.

### 5c. Iron, copper and brass

**Built** (`CacheIron`). You arrive through a round hatch as high as a house, with the chest in the middle of it. Copper lamps with globes along the paths, mains and risers with gauges along the cavern's wall, and a great drill in the rock in the north-west. Our own blocks do the work: hull plate, sea glass, brass panel, brass wave trim (ROOM_KIT §2e). Chains hang straight.

### 5d. The torpedo tubes

**Decided** (james, 2026-12-28): "the torpedo tubes do sound cool though". What stands out in this layer, and what makes it fun to cross (ROOM_KIT §4f, §4l). Where they stand is Claude's call.

**Built** (`CacheTubes`). Walk into the back of a tube, three pings, and you fly across the cavern sitting on a torpedo. Three of them make a round:

| From | To | |
|---|---|---|
| (−22, 116), west of the round gate | The high shelf, (85, −84) | 4 seconds, past the chest's east side |
| The high shelf, (94, −75) | Beside the iron whale, (−76, 38) | 5 seconds, over the lid of the chest and through the sun |
| (−54, 32), near the whale | The east door, (90, 52) | 4 seconds, past the chest's front |

- **Copper rings in the ground** show where each one lets you off. Everything can be walked to as well.
- **Jumping off early is allowed,** so a good jump may reach the cargo pallet beside the shelf without Leap. That is fine: it is harder than Leap.

## 6. Things to push, tip and float

Not built yet.

| What | Where | Leads to |
|---|---|---|
| **Barrels** (`Toys.barrel`) | On the slope beside the combat shrine | Down into whoever comes up. In water they float |
| **A leaning anchor** (as `Toys.standingStone`) | North edge of the lagoon | Tipped, it is a bridge at any tide |
| **A cannon on wheels** | Under the wreck | Push it into place and light it: it opens a crate on a ledge. One shot, no fighting with it |

## 7. The branches

To start: two on the map and two behind doors that belong to this world. The other doors take a room set ([BRANCH_JOBS](../BRANCH_JOBS.md)) or stay shut. A run opens three, at least one of them on the map.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **The Wreck** | Wide spot | Fight, building | **Pull a winch and the whole ship rolls over.** The wall is the floor now |
| **The Pump House** | Tall spot | Fight with physics, building | **The arena floats.** You pump, and the raft you fight on rises to the next floor |
| **Finders Keepers** | Door | Fight, handcrafted | **They don't want you, they want the gold.** You defend it |
| **Sonar** | Door | Puzzle | **It is dark, and sound shows what is there,** for three seconds |

- **Every branch follows the same frame:** ROOMS §2b and §4a for the order of rooms, PLAYING_TOGETHER for doors and gathering, about five minutes, supplies before the boss, no chests, no items.
- **You build the branch and its boss's fight,** on a stand-in, from the design here. Rules for bosses: BOSSES §1. The model comes from Claude (§9).
- **Build Finders Keepers first.** It is the smallest, and also handed out as a job of its own.

### 7a. The Wreck

**Decided by Claude, built.** It hangs on chains over the sand. Under its bow stands a cargo cage: that is the way in, and it is only open when a run has the ship. Inside it is as big as it looks from outside, and much longer.

**How rolling works.** Winches come in two colours. A red one rolls the ship a quarter turn to its red side, a green one to its green side. The side walls are painted in the same colours, so you know what will be the floor before you pull. From red to green it always goes over the keel.
The ship groans for 0.7 s and goes over. You come off the floor at the same place of the ship and drop onto the new one. The view turns with it ([CAMERA](../../CAMERA.md) §3a). Enemies are put on the new floor and lie dazed for 2 s. Shots in the air are gone.
**Loose cannons** have lanes, marked by pale boards. After every roll each one runs down its lane to the other end: 20 for enemies, 4 for players.
**How it looks.** Dark timber with brass knees where ribs and decks meet, the world's band along both sides, and round windows onto the sea. When the ship lies on a side, you walk over them. Hatches with light in the deck. No window where a cannon has its lane.
**Every bulkhead has one tunnel, and it is at floor height on only one side.** On the others you see it high in a wall. That is the lock of the whole branch.

| # | Room | What it teaches | What happens |
|---|---|---|---|
| 1 | **The captain's cabin** | Rolling, and the order of it | Safe. A glass sea chest with a key in it is nailed to the red side, and the locked door is on the red side too. Only on the green side does the chest hang high enough to fall and burst. So: green, take the key, and all the way over to red |
| 2 | **Gun deck** | Cannons | First fight, four lanes, winches at the stern and in the middle. The way out needs the keel |
| 3 | **The galley** | Thinking ahead | No enemies, supplies. On the bulkhead hangs a flat glass box with a brass ball in it. It rolls as the ship does, always to the end, never up. In a black hole it is lost and a new one comes from the top. In the green ring it opens the door. **Eight rolls at least,** and no state without a way home. With nobody in the galley the ball goes back to the start |
| 4 | **The long hold** | Both at once | Two waves, two lanes, crates on every side: whoever hides behind one loses it in the next roll |
| 5 | **The forecastle** | | Supplies |
| 6 | **Boss** | | The main hold, 40 long, with the mast |

**Boss: The Figurehead.** The wooden lady from the bow, who has climbed down and now runs the ship. Bolted on: a gray steel anchor on a short chain round her waist, *"so that nothing moves any more"*.

- **How she opens:** roll the ship while the anchor is out of the floor. She falls over with it on top of her, for 6 s. While it is dug in she stands through any roll. It comes out for the swing and the rush, from a third of a second into the warning until she has dug it in again: a pull as soon as she winds up is in time.
- **A pair of winches** needs 7.5 s until it works again in this fight. There are two pairs.

| Attack | Warning | What to do |
|---|---|---|
| **Anchor swing:** a half circle, 8 far, 4 | 1.0 s, the arc on the floor | Step back out of it. The anchor is out: roll |
| **Bow wave:** rushes in a line, shoulder first, 4 | 1.0 s | Step off. The anchor is out: roll |
| **Splinters:** five shots in a fan, 2.4 | 0.7 s | Between them. The anchor stays dug in |

| Round | New |
|---|---|
| 1 | Keel down |
| 2 | She rolls it onto the red side herself. The mast lies across the room |
| 3 | On the green side. Thrown, she catches the mast and hangs there by one hand: roll again, or hit her until she lets go (45). After 7.5 s she climbs down by herself |

Freed, the ship lies down on its keel and stays there: a straight walk to the wool.

**In code** (`rooms/content/branches/wreck`): the ship stands three times side by side, one copy for each side it can lie on (`Side`, `Hull`). A roll teleports everybody to the same spot in another copy (`Ship`). `Hull.set` and `Hull.box` take the ship's own numbers and build all three. `BallMaze` is the galley's puzzle as pure numbers, tested. A robot does all of it with nothing but the winches: `-Pboss=branch/wreck`. **No person has played it,** and nobody has tried it with a party.

### 7b. The Pump House

A round copper tower, 60 high, with portholes and an old steam pump beside it. It was meant to empty the sea.

**How it looks inside.** Riveted verdigris plates between brass ribs, round windows where the tower's portholes are, and four copper mains from the cellar to the top. Over the basin the tower is open up to the lantern in its roof.

**How rising works.** The shaft is 24 across. A handle on the wall starts the pump, and after 4 s to get aboard the water rises, and on it a **raft, 13 across**, a body that moves on a set path. Nobody can be left behind: you swim up with the water, whoever has been overboard for 2 s is put back on the raft, and it never leaves without anybody.
On the way pipes burst. While one runs, the raft stands still. A valve that is hit shut springs open again after a while, so all of a set have to be shut at once. The last three blocks wait until everything that came through the portholes is gone.

| # | Room | What happens |
|---|---|---|
| 1 | **The boiler cellar** | Three glass tanks that hold 8, 5 and 3, with the first one full. A valve beside each pours it into the tank on that side, until the one is empty or the other full. The pump wants 4 in both big ones, at the orange line. 7 pours at best, and every state leads back to the start. Safe |
| 2 | **The first ride** | Pings. One valve, then two on opposite sides that stay shut for 7 s |
| 3 | **The gallery** | A ring round the shaft, 4 wide, with the raft in the middle. Walkers on the ring, two waves. Supplies, and the second handle |
| 4 | **The second ride** | Two opposite valves that stay shut for only 4 s, then three that stay for 6.5 s |
| 5 | **Boss** | The basin, 24 across, which is what the tower holds. Its floor closes under the raft |

`PumpTanks` is the cellar, with a solver a game test asks. `PumpRaft` is the rides: another burst is one more `Burst` in its list.

**Boss: The Siphon.** A happy round pump with a hose for a nose. Bolted on: a flat gray drain box over its middle that swallows whatever you give it.

- **How it opens:** feed it something too big. When it breathes in, everything loose floats towards the hose. Shove a barrel into the way and it sticks: the Siphon swells up, the box springs open, for 6 s. **It breathes in whenever the basin is full,** so the barrels swim. New ones come through a hatch.
- **Every starting weapon moves a barrel,** and so do your feet.

| Attack | Warning | What to do |
|---|---|---|
| **Breathing in:** pulls you too, 3 when you touch the hose, and lets go | 1.2 s | Run across the pull, or push a barrel ahead of you |
| **Jet:** a line of water that sweeps a third of the room, 3 | 0.9 s, line on the floor | Jump over it or stand behind it |
| **Puddles:** four lobbed drops, circles, 2.4 | 1.0 s | Keep moving |

| Round | New |
|---|---|
| 1 | Water knee-deep, barrels on it |
| 2 | It moves about on the basin's rim, so the barrel has to come from the right side |
| 3 | It spits the first barrel out again. Hold the second one ready |

Freed, it gives everybody a gentle shower, and out of the hose pops the wool. Dry, somehow.

### 7c. Finders Keepers

Claude's lost-property office: shelves, labels, long corridors. Dark wood below, cream panels above, and in every bay a cabinet with what people left somewhere. The turning floor has a round hall of its own, and the boss is in a strongroom of iron and brass.

**How it plays.** In a fight room stands a **pile of treasure:** five golden things on a plinth. Thieves come out of holes with a lamp over them, take one each, carry it over their head and make for the nearest hole. **They don't attack while they carry.** Hit one and it drops the thing; walk over it and it goes back by itself.
**The thief is built:** `EvictorEntity.steal(holes, gone)` sends an Evictor for the things and off to a hole. It only takes item entities, so make the golden things those.
Other enemies fight you as always, so it is always a choice: him or the thief. The room is won when the waves are over. **What you saved pays:** each thing left is Tokens for everybody. Losing all five loses nothing but the money, and nobody can fail.

| # | Room | What happens |
|---|---|---|
| 1 | **The counter** | One plinth, two holes on opposite sides, a thief from each, and a few Tokens in between. A first real choice, with little to lose |
| 2 | **Shelves A to F** | Two holes. Corridors between shelves, and shelves that can be pushed over to shut one |
| 3 | **The cloakroom** | Breather, supplies. A window into the vault |
| 4 | **The turntable** | A ring of belts round the plinth carries you, the thieves and what they drop. A lever on either side turns it the other way, off from the hole a thief is making for. Four holes, two waves |
| 5 | **The scales** | Safe, with supplies. Nine golden things, one is only brass and weighs less. The scales work twice. Leave the one you mean alone on a pan and ring: the right one opens the door, after a wrong one another is brass |
| 6 | **Boss** | The vault, round, 38 across |

**Boss: The Magpie.** A big mechanical bird that once brought lost things back. Bolted on: a gray cage round its body, with a lock, in which it keeps everything.

- **How it opens:** let it be greedy. It lands and picks up shiny things. With two it flies low and slowly, with three it can't take off: the cage door won't shut, and it is open for 6 s. The heavy golden things lie round the vault and can be pushed, kicked or shot in front of it. A decoy of brass doesn't count, and you see that it is dull.
- **Every hit while it carries something** makes it drop one. So don't shoot it while you are feeding it.

| Attack | Warning | What to do |
|---|---|---|
| **Dive:** along a line, 4 | 0.9 s | Step off. It lands at the end of it, and picks up what lies there |
| **Feathers:** a ring of eight, slow, 2.4 | 0.8 s | Through a gap |
| **Clatter:** throws down one thing it holds, circle, 4 | 1.0 s | Out of the circle. It lies there now, for its next landing |

| Round | New |
|---|---|
| 1 | Enough gold everywhere |
| 2 | Thieves come as well, and take the gold away from both of you |
| 3 | Three pieces are left. It circles above one, with a white ring of 8 on the floor below it, and lands when nobody stands in the ring |

Freed, it brings back what it took from you: the wool, and one of your own buttons.

### 7d. Sonar

A station for listening to the sea. **It is dark in here on purpose:** the one place in this world where rule 2 of §1 doesn't hold, and the entrance says so.

**How it looks.** A station of iron and brass with barrel vaults, as in *20,000 Leagues Under the Sea*, and windows onto a dim sea. The door's ear is the narrow end of a brass horn. Pale floors where there is a fight, dark ones where the ring is the light.

**How it works.** Ring a bell with any hit: a ring of light runs out over the floor, 8 blocks a second. **What it has passed is lit for 3 s,** and whatever listens hears it when the ring gets there, not before. A bell it reaches rings too. A bell **wrapped in felt** only thuds, and the first hit takes the felt off. Every edge you can fall from is dimly lit. Nothing a puzzle needs hides in the dark only: it glows, so it works at any brightness.

| # | Room | What happens |
|---|---|---|
| 1 | **The first bell** | Safe. The door listens, and the bell at the entrance is too far off. Another hangs near the door, out of reach. The one between them stands in felt behind a shelf |
| 2 | **The bridge** | A way over the water that is only there where the ring has just been: walk right behind it. The second half is longer than one ring lasts, and has a bell halfway |
| 3 | **The tune** | Four chimes on rails, two bells in two corners. A chime sounds when the ring reaches it, so how far off it is decides when. Over each bell stands the tune it wants. One arrangement of 256 plays both |
| 4 | **Listening** | A small fight. The ring dazes for 1.5 s and draws the outline of what it reaches |
| 5 | **The copy** | Two floors with glass between them. The ring shows the way on the left one. The right one is the way, over water, and it is the mirror image. Gold marks the outer side of both. Then supplies |
| 6 | **Boss** | The basin hall, 36 across, four bells |

**Boss: The Angler.** A round copper fish that floats, with a lamp on a rod, once the night light of this place. Bolted on: a flat gray shutter over its lamp, and so everything went dark.

- **How it opens:** ring a bell when it opens its shutter to look for you. Its big eye gets the whole light, and it lies on the floor for 6 s. You hear it coming, it hums, and the hum gets higher just before it looks.
- **With the shutter down** the bell shows where it is, no more.

| Attack | Warning | What to do |
|---|---|---|
| **Look:** a cone of cold light. If it finds you, three quick shots, 2.4 | The hum climbs for 1.2 s, the shutter opens | Ring the nearest bell, or get out of the cone |
| **Snap:** a bite out of the dark, 4 | 1.0 s, a white ring on the floor and a click | Step off |
| **Bubbles:** six slow, bright ones that burst when hit, 2.4 | 0.8 s | They also light the room for a moment |

| Round | New |
|---|---|
| 1 | Four bells |
| 2 | Two bells wear felt, and each bell that blinds it is wrapped up afterwards |
| 3 | All four wear felt. Two lamps in the dark, and only the real one hums |

Freed, it takes the shutter off itself, and the whole branch lights up behind you. The wool hangs on its rod.

**In the code:** `SonarWave` is a room's sound: bells, what listens, and the light. `SonarBridge`, `SonarTune` and `SonarCopy` are rooms 2, 3 and 5. `client/sky/SonarDark` takes the light away where no lamp reaches. The two fights are dim, not dark: warnings, enemies and players must always be visible.

### 7e. Later, not in the first order

- **Tall spot, second building: The Lighthouse.** Movement. The beam goes round, and its light is what you walk on.
- **Wide spot, second building: The Sunken Library.** A small dungeon of locks and keys, half flooded.
- **The Hookshot branch: Catch and Release.** The anchors are fish, and they swim. The Hookshot is shared code, so Claude builds it or gives it a brief of its own.

## 8. Enemies

james: few, and shared between layers (ENEMIES). Eight from the list, one of its own.

| From the list | Why here |
|---|---|
| Token, Pop-up | The two kinds of fodder. The Pop-up drifts like a bubble |
| Speculator | It shoots where you will be |
| Crawler | It climbs walls, and here are the best ones |
| Broadcaster, Captcha | **Met here first.** A ring of shots with one gap, and a thing that only opens when its three panels are hit in order: a lock, in a world of chests |
| Daemon, Legacy | A target to find, and the heavy one |

**Left out:** Ping, Cursor, Spinner, Uploader, Scraper, Fork, Linter, Race Condition, Guardrail. So this world and Cold Storage share only the Token, the Daemon and the Legacy.

| Its own (**Proposed**) | Tags | Cost | Health | What it does | Your answer |
|---|---|---|---|---|---|
| **Evictor** | `GROUND` `FODDER` `SWARMER` `LOBBER` `LAUNCHABLE` | 2 | 16 | A hermit crab in a filing box. Picks up the nearest loose thing, a barrel, a dropped Token, the treasure in Finders Keepers, and carries it over its head. If you come close, it throws it, 3, after 0.7 s. With nothing to carry it pinches, 1.6 | Hit it and it drops the thing. Killed, it gives back a little more money than it took |

Built (ENEMIES §4 has the exact rules). The cast is `cache` in `Cast.LISTS`. For Finders Keepers call `steal(holes, gone)` on it: then it is the thief.

## 9. Models Claude makes

| Model | For | Until then |
|---|---|---|
| The Siphon, The Magpie, The Angler | Branch bosses | Done |
| The Figurehead, and the deck cannon | Branch boss, prop | Models done |
| The Collector | Final boss | The fight is built, `HoardArena.COLLECTOR`, on a borrowed model |
| The elevator | §5 | A cabin of blocks on rails, built. A model of its own is not needed |
| The winch | 7a. Shows whether it is ready | A lever on a post |
| The pump handle | 7b | The same |
| The bell | 7d, the tide and the finale | Minecraft's own bell |
| Five golden things: spoon, duck, crown, trophy, teapot | 7c. Easy to tell from brass | **Made:** items `golden_spoon` and so on, `GoldenThings.put` lays one down |

Something else needed? OTHER_AGENTS §4.

## 10. Whose work it is

**Built** (`CacheWorks`), all of it.

| Claude is still building | Grok was here |
|---|---|
| A reef painted in only as far as his ladder reaches | Five times the same gray treasure chest in a row, all empty. *"More treasure. — Claude"* |
| Half a sea serpent, and the other half laid out in bones: *"which end is up?"* | A gray concrete pier into dry sand, with cold lamps |
| A crate of labels: *"sort these"* | Part of the wreck's hull patched with flat gray |
| A second blue hole, one block deep | A sign: *"NO DIVEING"* |

## 11. For a party, and for the director

- Four fit everywhere at once: bell, raft, winches, doors, the ramp into the chest.
- **Everything can be done alone.** Rolling, pumping, ringing and defending need one player. In Finders Keepers the number of thieves grows with the party.
- Rolling never hurts by itself, and nobody lands in a wall: each hold has a safe spot for every side.
- **Saved:** building at each spot, branch behind each door, the final boss, wools, the tide. Bell, barrels and the anchor stand where they were built. A broken-off finale starts again with the chest shut.

| | |
|---|---|
| **Sees** | *"The bottom of the sea without the sea, and a treasure chest the size of a house."* Events: the tide turned and by whom, the ship rolled, a treasure saved or lost, somebody jumped out of the swinging bell |
| **Can choose** | Building at each spot, branch behind each door, final boss. During a run: the tide, once, with a warning; a sixth golden thing in Finders Keepers; a bet on how many are saved |
| **Never here** | Low gravity in the bell, in a rolling ship, on the raft. Taking away light in Sonar |
| **Spots** | A note over the entry, one at each door, one at the lock. Deliveries land on the causeway |
| **Moments** | The chest. He knows what is in it and is bad at keeping it to himself. *"It's not gold. I said nothing."* |
| **Without him** | The seed picks from the same lists |

## 12. Order of work

How it gets into the game: [NEW_WORLD](../NEW_WORLD.md) §1. One part, one pull request (OTHER_AGENTS §3). Each ends with something to look at.

1. **The tide** in the playground: a ring of water at full size, up and down, with the server's tick time beside it. **Finders Keepers' first two rooms** with it. *Built, PR 128 and 130.*
2. **The land:** cavern, ceiling with its hole, mound, lagoon, shelves, and all places of §2 as `Plot`s with stand-ins. Pictures from the entry and from above, and one with the ceiling taken off. *Built, PR 132.* Its fixes: §12a.
3. **The main area:** chest, lock, entrances, shop, food, shrines, chest spots, and the `Layer` itself. The high and the north door stay shut, the wreck hangs there closed. A robot crosses it, with `HoardArena.COLLECTOR` as its final boss. *Built, PR 148.*
4. **Finders Keepers, whole,** with its boss. Then **the Pump House.** Then **Sonar.** One pull request each. *Built.*
5. The chest opens (§4). **Now a run can be won here: that is what version 0.1.0 needs** (NEW_WORLD §0). *Built, PR 157.*
6. The secrets. The bell's shaft, its three stops and the grotto. *Both built.* The Wreck with its boss, last because it is three rooms for each room. *Built.*
7. Everything together, the detail pass, and a review by somebody who built none of it.

**What Claude does meanwhile:** the enemy, casts for each world (an enemy only knows its layers so far: `Enemy.layers`, `Cast.draw`), the models, the bell's code, and the way in from The Sandbox.

### 12a. Steps 3 to 5, looked at (Claude, 2026-12-28, PRs 148, 153, 154, 156 and 157)

**They are in the trunk,** with my fixes. **Start from the trunk, not from your old branches.** A robot won it, from arrival to The Collector. It teleports and its hits are magic, so it says nothing about fun or whether a room can be solved. No person has played it.

**Good. Keep it:** the land with its new walls and kelp, the chest and how it opens, the way Finders Keepers works, and all three bosses' moves.

**Fixed for you, so that you see it coming next time:**

- **Nobody could get into The Pump House.** A branch on the map needs `site.buildings.put`, and the arrivals `gate_<id>` and `in_<id>`. A test asks for them now.
- **The Pump House had cut away the tower's wall.** Its inside is 12.2 wide and the shaft was 12. The shaft is 14 now.
- **Its stair doors ate the stairs:** an opened door turns all its cells to air. They are hatches over the holes now.
- **Winning Finders Keepers crashed the server.** A branch's `wool` must be one of the sixteen wools. It was a gold block, now it is yellow wool.
- **The last fight could not be started:** the bell hung outside `examTrigger`. And the monument stood in the middle of it: `clearMonument()` only takes the shows away, the blocks are your stage's work.
- A boss needs all its texts: `sub`, `enter`, `hint1` to `hint3` and each with `.plain`, `round1`, `round2`, `free`. `round1` is said when round 1 is **lost**.
- **The Cache paid 144% of its prices.** The limit is 110%. I made the fights of all three branches smaller. `[economy]` in the log of `runGameTestServer` says what each pays.

**Since then:** Claude has gone over the main land: rock in beds, dunes and shelves, beaches, the reef, the tide, the bell, the secrets, §10 and what each wool does. **All branches are redone in a thread of their own.** The Pump House rises now (§7b): a robot plays it from its door to the boss, no person has. Sonar is dark and has its puzzles (§7d): a robot solves all four on foot (`-Pboss=branch/sonar`), no person has. Finders Keepers has its turntable and a puzzle before the boss (`-Pboss=branch/finders_keepers`). The Wreck rolls (§7a, `-Pboss=branch/wreck`). Left on the land: the things of §6.

## 13. Not tried by anybody

No person has played any of it. Open: whether the tide moves without a stutter on a normal computer, whether swapping a hold under players feels like rolling, and whether a closed cavern this big needs a shorter view distance.
