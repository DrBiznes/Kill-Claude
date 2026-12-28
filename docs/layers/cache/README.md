# Layer 3: The Cache

**The land and the tide are built. First the fixes in §12a, then go on in the order of §12, without waiting.** What being layer 3 changes: [NEW_WORLD](../NEW_WORLD.md) §0. james's first feedback on The Sandbox is in [NEW_WORLD](../NEW_WORLD.md) §3 and worked in here. james picked the world from a picture and one sentence (**Decided**, 2026-12-27).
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
| **Sky** | Only through the hole: bright noon. The cavern has a green haze that never hides the far wall. **Built** (`client/SeaLight`), and it lights the floor too: nothing here needs a lamp to be seen. `levelViews` shows daylight, `roomShots` the real thing |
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
| **Diving bell and blue hole** | (56, −88), 14 | §5 |
| **Mountain shrine** | (−34, 64), 5 | In view of the lock |
| **Reroll Shrine** | (74, −112), 4, floor 26 | In the grotto, reached by the bell or a long stair |

- **The main path needs basic movement only,** at low and at high tide.
- **A door** is the same everywhere here: a round copper hatch with a wheel, in a ring of rock. A sign shows today's branch. A shut one is grown over with coral. Room for 10 around each.
- **Six secrets,** two for each move (ROOMS §2d). *Leap:* a ledge under the hole's rim beside the shelf, and the top of the wreck's mast. *Wall Kick:* a chimney in the west wall, and the gap between chest and mound. *Slam:* a cracked slab in the lagoon, bare only at low tide, and a rotten hatch in the grotto. All have a way back.
- **What each wool does.** First: a key turns in the lock, and the first two chains between lid and ceiling pull tight. Second: the lock falls off, the chains start to hum, and the lid opens by a crack. Gold light comes out.

## 3. The tide

**The party sets it,** at the tide wheel. Not a clock: nobody waits for water. It takes about 4 seconds, with a horn and foam at the edge first.

| | Low | High |
|---|---|---|
| Lagoon | Ankle-deep at 39 | Up to 43, the edge of the sand |
| You can reach | The lagoon's floor: two small tunnels, a chest, the cracked slab | Rafts have come up and lie as bridges to the west and to the east. A barrel floats to where its chest is |

- **No branch, shop or shrine depends on it.** It opens shortcuts, two of the chests, and the way to one secret.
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

## 5. The world's feature: the diving bell

A copper bell for four on a chain from the ceiling, over a round blue hole. It goes to three stops: the shelf at 78, the sand at 44, and through the hole down to the grotto at 26, where it is dark and lamps come on.

- **What you do:** a lever inside sends it to the next stop. **And it swings:** everybody runs to one side, then to the other, and at a wide swing you can jump out to two places nothing else reaches as easily. One is a chest.
- **Going through the water is the moment.** The hole is open water, and in the bell it stays dry. The blocks inside the bell are air, and what you see through the windows is water.
- **Built on what exists:** lifts as in Moving Parts, the swing from `Toys.swing`. Claude makes the model, you make the shaft, the stops and the grotto. If swinging and stopping don't go together, it only goes up and down.
- **Nothing depends on it.** Stairs lead to the shelf and to the grotto.
- **To try in the playground first.**

## 6. Things to push, tip and float

| What | Where | Leads to |
|---|---|---|
| **Barrels** (`Toys.barrel`) | On the slope beside the combat shrine | Down into whoever comes up. In water they float |
| **A leaning anchor** (as `Toys.standingStone`) | North edge of the lagoon | Tipped, it is a bridge at any tide |
| **A cannon on wheels** | Under the wreck | Push it into place and light it: it opens a crate on a ledge. One shot, no fighting with it |

## 7. The branches

To start: two on the map and two behind doors that belong to this world. The other doors take a room set ([BRANCH_JOBS](../BRANCH_JOBS.md)) or stay shut. A run opens three, at least one of them on the map.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **The Wreck** | Wide spot | Fight, building | **Let go of a chain and the whole ship rolls over.** The wall is the floor now |
| **The Pump House** | Tall spot | Fight with physics, building | **The arena floats.** You pump, and the raft you fight on rises to the next floor |
| **Finders Keepers** | Door | Fight, handcrafted | **They don't want you, they want the gold.** You defend it |
| **Sonar** | Door | Puzzle | **It is dark, and sound shows what is there,** for three seconds |

- **Every branch follows the same frame:** ROOMS §2b and §4a for the order of rooms, PLAYING_TOGETHER for doors and gathering, about five minutes, supplies before the boss, no chests, no items.
- **You build the branch and its boss's fight,** on a stand-in, from the design here. Rules for bosses: BOSSES §1. The model comes from Claude (§9).
- **Build Finders Keepers first.** It is the smallest, and also handed out as a job of its own.

### 7a. The Wreck

It hangs on four chains, bow down, half its planks gone. Inside it is as big as it looks from outside.

**How rolling works.** In each hold is a winch with a chain. Let go, and the ship groans for 2 s, everybody floats for a moment, and lies on another side. Every hold is built **three times: keel down, on its left side, on its right side,** and rolling swaps the stage. Players and enemies are put on the nearest free floor of the new side, and enemies lie dazed for 2 s.
Loose cannons slide across and hurt who is in their way: 20 for enemies, 4 for players. What was a door in the ceiling is a door in the wall now.

| # | Room | What happens |
|---|---|---|
| 1 | **The captain's cabin** | Safe. Everything is nailed down except a sea chest, and the door is in the ceiling, locked. One winch. On one side you can walk to the door, on the other the chest slides down and bursts open on its key. Work out the order |
| 2 | **Gun deck** | First fight, with a winch at each end. Cannons slide |
| 3 | **The galley** | Breather, supplies. On its side: you walk on cupboards |
| 4 | **The long hold** | Two waves, and the way out is only reachable on the right side. Shooters behind crates lose their cover when it rolls |
| 5 | **The forecastle** | Gather, supplies. The boss's shape against the light |
| 6 | **Boss** | The main hold, 40 by 24, open to the sun on one side |

**Boss: The Figurehead.** The wooden lady from the bow, half a boat long, who has climbed down and now runs the ship. Bolted on: a gray steel anchor on a short chain round its waist, *"so that nothing moves any more"*.

- **How it opens:** roll the ship while the anchor is not dug in. It loses its footing, slides down the new floor, and the anchor lands on top of it, for 6 s. It digs the anchor in most of the time, and pulls it out for each big attack.
- **The winch** needs 8 s until the next roll. There are two.

| Attack | Warning | What to do |
|---|---|---|
| **Anchor swing:** a half circle, 8 far, 4 | 1.0 s, the arc on the floor | Step back out of it. The anchor is out: roll |
| **Bow wave:** rushes in a line, shoulder first, 4 | 1.0 s | Step off |
| **Splinters:** five shots in a fan, 2.4 | 0.7 s | Between them. The anchor stays dug in |

| Round | New |
|---|---|
| 1 | Keel down |
| 2 | On its side. The mast lies across the room as a bar to jump and hide behind |
| 3 | On the other side. After a roll it grabs the mast, and you see it hang there by one hand: roll again, or hit the hand |

Freed, it climbs back to the bow and points forward, and the wool hangs from its hand.

### 7b. The Pump House

A round copper tower, 60 high, with portholes and an old steam pump beside it. It was meant to empty the sea.

**How rising works.** The tower's shaft is 24 across and full of water, and on the water lies a **raft, 14 across.** At each floor a **ring gallery** runs round the shaft, 4 wide, level with the raft. **Walking enemies stay on the galleries, flying ones come to the raft.** When a floor's fight is won, the pump is free: hit or use its handle, and the raft rises 10 in about 8 s to the next floor.
On the way things come through the portholes. The raft is a moving platform on a set path, with foam and water drawn under it: real floating would tip people off.

| # | Room | What happens |
|---|---|---|
| 1 | **The boiler cellar** | A small raft in a small shaft. The handle is on the wall, not on the raft, and a valve lets the water out again. Push a barrel against the valve, pump, and jump on before it is too high. Safe |
| 2 | **First floor** | A fight across the gap between raft and gallery. Barrels float in the gap and can be shoved into walkers' shins |
| 3 | **Rising** | Half a minute on the raft. Pings through the portholes, and one valve that lets water out until somebody hits it shut |
| 4 | **The keeper's room** | Breather on the gallery, supplies, a bed, a very wet book |
| 5 | **Third floor** | The raft is loose and drifts from side to side, so the way to the gallery moves. Two waves |
| 6 | **Boss** | The top basin under a glass roof, 38 across |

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

Claude's lost-property office: shelves, labels, long corridors. Plain inside (ROOM_KIT §3c).

**How it plays.** In a fight room stands a **pile of treasure:** five golden things on a plinth. Thieves come out of holes with a lamp over them, take one each, carry it over their head and make for the nearest hole. **They don't attack while they carry.** Hit one and it drops the thing; walk over it and it goes back by itself.
**The thief is built:** `EvictorEntity.steal(holes, gone)` sends an Evictor for the things and off to a hole. It only takes item entities, so make the golden things those.
Other enemies fight you as always, so it is always a choice: him or the thief. The room is won when the waves are over. **What you saved pays:** each thing left is Tokens for everybody. Losing all five loses nothing but the money, and nobody can fail.

| # | Room | What happens |
|---|---|---|
| 1 | **The counter** | One plinth, two holes on opposite sides, a thief from each, and a few Tokens in between. A first real choice, with little to lose |
| 2 | **Shelves A to F** | Two holes. Corridors between shelves, and shelves that can be pushed over to shut one |
| 3 | **The cloakroom** | Breather, supplies. A window into the vault |
| 4 | **The turntable** | The plinth stands on a turning floor, four holes, two waves |
| 5 | **The scales** | Gather, supplies |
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

**How it works.** A bell stands or hangs in every room. Ring it with any hit: a ring of light runs out over floor, walls and things, and **what it has touched stays visible for 3 s.** Your own surroundings, 4 round you, are always dimly lit, and so is every edge you can fall from. Nothing ever stands in the dark that hurts without a sound.

| # | Room | What happens |
|---|---|---|
| 1 | **The first bell** | Safe. The door is on the far side of a room full of shelves, and one ring isn't enough to get there. There is a second bell on the way. Find it before the picture fades |
| 2 | **Stepping stones** | A way over a shallow basin. Ring, remember, walk. Falling in costs only the time |
| 3 | **Echo** | Two bells, high and low. The high one shows ways, the low one shows what is wrong with them |
| 4 | **Listening** | A small fight: Crawlers click on the walls. The bell also dazes them for 1.5 s |
| 5 | **The copy** | What the bell shows is a picture on the wall. The room is its mirror image. Then supplies |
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
| 2 | It bites one bell off. It hangs lower, and must be reached with a jump |
| 3 | Two lamps in the dark. One is only the lamp. The real one hums |

Freed, it takes the shutter off itself, and the whole branch lights up behind you. The wool hangs on its rod.

**For the implementation:** light blocks laid in rings and taken away again, no shader. Telegraphs, enemies' eyes and other players must always be visible in the dark. Look at it with brightness at "Moody" and at "Bright": it must work at both.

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
| The Figurehead | Branch boss | The boss frame's stand-in |
| The Collector | Final boss | The fight is built, `HoardArena.COLLECTOR`, on a borrowed model |
| The diving bell | §5 | Copper blocks on a lift |
| The winch | 7a. Shows whether it is ready | A lever on a post |
| The pump handle | 7b | The same |
| The bell | 7d, the tide and the finale | Minecraft's own bell |
| Five golden things: spoon, duck, crown, trophy, teapot | 7c. Easy to tell from brass | **Made:** items `golden_spoon` and so on, `GoldenThings.put` lays one down |

Something else needed? OTHER_AGENTS §4.

## 10. Whose work it is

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
4. **Finders Keepers, whole,** with its boss. Then **the Pump House.** Then **Sonar.** One pull request each. *Built, but the second and third lack their main idea: §12a.*
5. The chest opens (§4). **Now a run can be won here: that is what version 0.1.0 needs** (NEW_WORLD §0). *Built, PR 157.*
6. The secrets. The bell's shaft, its three stops and the grotto. The Wreck with its boss, last because it is three rooms for each room.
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

**Change next, in this order, one pull request each:**

1. **Sonar is lit (§7d).** The branch is one idea: it is dark, and a sound shows for a moment what is there. Now every floor glows and a bell only slows enemies. Take the lights out, let each bell send a ring of light that shows floor, walls and enemies and fades, and give rooms 1, 2, 3 and 5 something that can only be solved with it. Remember that people must still see where they may stand: a dim edge on every drop.
2. **The Pump House doesn't rise (§7b).** It is three still floors with stairs, and the pump handles only make a sound. The brief: pumping lifts the water, the raft rises with you and the fight on it, and what floated before is now above you. The boss's room is 21 across and the brief says 38. If the tower can't hold that, tell me what fits. The text the director reads (`PumpHouse.WING`) must say what is there, not what is planned.
3. **Finders Keepers, room 4:** the turntable is a drawing on the floor. Let it turn: `physics/` has moving platforms, and step by step is fine.
4. Then step 6 of §12.

## 13. Not tried by anybody

No person has played any of it. Open: whether 15,000 blocks of water can move without a stutter, whether swapping a hold under players feels like rolling, and whether a closed cavern this big needs a shorter view distance.
