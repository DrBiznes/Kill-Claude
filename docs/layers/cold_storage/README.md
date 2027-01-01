# Layer 3: Cold Storage

**A harbor town on the early American east coast, snowed in,** with a mountain over it and a slide off the mountain. james, 2026-12-28: *"i think the main terrain of cold storage needs a complete redesign instead it should be like an old east coast really early america snowy harbor town"*, *"thick snow storm in the distance"*, *"we can do a slide on a real sable sled down a hill like a free physics object like the mario 64 penguin sliding levels"*, and later: *"I like the new refined cold storage I think the built in sled path and mountain needs to be bigger and craisier and we should also have a few hidden branch variations [...] custom floating in the void"*. What is his is **Decided.** The rest of this page is **Claude's call.**

**The request:** *"snow day. forever."* Claude took it at its word: it is always the evening of a snow day, nothing ever thaws, and a whaler that only came to have a look got stuck.

**In one sentence:** a town at the foot of the best sledding hill there ever was.

## 1. Look

| Part | Direction |
|---|---|
| **Feeling** | Coming home cold and seeing a light on. Friendly, quiet, a bit too long |
| **Outline** | The mountain with the lighthouse on it, and the slide on trestles over the bay. The whaler under it, the hotel to the left, a white steeple |
| **Edge** | Wooded hills round the harbor. In the north the bay opens to a frozen sea, and the storm stands behind it |
| **Ground** | The frozen harbor, piers, two streets one over the other, then woods |
| **Blocks** | Our own first: `CLAPBOARD_*` for walls, `SHINGLES` and `SHINGLES_SNOWY` for roofs (`style/Colonial`). Brick chimneys, granite, spruce. Light: warm windows and lamps |
| **Sky** | Night, with a snowstorm standing round the world and lighter snow in it; stars and a green aurora in the gaps ([SKIES](../../SKIES.md) §4). The lighthouse's beam goes round |
| **Biome** | `ice_spikes` (ROOM_KIT §2f). Snowfall and freezing are off |

**Three rules that keep it playable**

1. **You can see what is slippery.** Clear ice (`ice`, `blue_ice`) slides. Snow and packed ice under a snow carpet don't.
2. **Fights stand on snow, boards or pale ice, never on blue.** Blue is the colour of floor waves. Blue ice is for what you slide on.
3. **Night is not dark.** Every place you walk or fight has light level 10 or more, from warm lamps. Cold white lamps are Grok's.

## 2. The map

x is east, z is south, the arena is at (0, 0). You arrive in the south, on a hill over the town, and look north over roofs and masts to the mountain. `ColdStorage.PLOTS` has every place, `HarborLand` the ground and the roads, `HarborTown` the houses.

| Height | What |
|---|---|
| 60 | The frozen harbor |
| 63 to 66 | The front street, the piers, the boathouse |
| 70 to 77 | The high street, the church, the way in |
| 125 | The top of the mountain |

| Place | Where (x, z), floor | Notes |
|---|---|---|
| **Entry** | (0, 130), 76 | The whole harbor lies in front of you |
| **Combat shrine** | (40, 112), 71 | On the high street, plain chests around it |
| **Cocoa hut** | (−32, 108), 69 | The food |
| **Arena and monument** | (0, 0), 60 | Middle of the harbor, §3. A frozen fountain: a bowl on a column and three jets of ice, each falling onto one wool ([MONUMENT.md](../onboarding/MONUMENT.md)) |
| **Whaler** | x −44 to 44, z −74 to −46 | Three masts with shrouds and furled sails, moored to two posts. Bow to the west. Deck and hold can be walked. No branch in it |
| **Shop** | (−56, 40), 60 | A fishing hut on the ice, with a striped awning and a walk of boards out from its door |
| **Lost and Warm** | (−19, 94), 64 | The Flurries' own shop ([LOCALS](../../LOCALS.md)) |
| **The Lighthouse** (`wide_spot`) | Its boathouse at (74, −14), 63 | In at the foot of the mountain, out at the end of the slide, §4a |
| **The Ice Hotel** (`tall_spot`) | (−100, −34), 66 | White boards and lit windows outside, ice inside, §4b |
| **Door west, door east** | (−104, 56) and (104, 66), 66 | At the ends of the high street. Behind them is one of the sealed branches |
| **Mountain shrine, weapon shrine** | (42, 38) and (−26, 60), 60 | On the ice, each under a small roofed pavilion on a deck of boards with a walk out to it (`ColdPlaces.pavilion`) |

- **The main path needs basic movement only,** and no sliding.
- **A door** is a cold room's thick insulated door with a big lever and a lamp over it. A sign shows today's branch. A shut one is iced over.
- **Six secrets,** two for each move (ROOMS §2d, `ColdSecrets`). *Leap:* two granite stacks, at (72, 88) and (−72, 90). *Wall Kick:* the lofts of two warehouses, up the alley beside each, at (−62, 20) and (62, 30). *Slam:* a cellar under thin ice at (−34, 20), and the cracked roof of an igloo at (−61, −75). A game test tries each without its move.
- **What each wool does.** First: the ship's lights come on from bow to stern, and its flag goes up. Second: cracks run round the arena, and the ship's bell comes down on a rope to the monument.

## 3. The finale: the ice breaks

With two wools in you ring the ship's bell. The horn answers, long. The cracks open, and a ring of ice round you, 26 to 34 from the middle, breaks into floes that tip and sink in black water. You stand on one round floe under the ship's searchlights.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 60, packed ice under snow, no piers, open sky. The Keeper walks off to the ship, over a gangway that comes down in the north. Another one comes down in the south for the party.
- **The fountain sinks as the first stage,** before the boss comes: `live.clearMonument()`, as `rooms/content/sandbox/Court` does, then its rim and its jets, and packed ice where it stood. The boss starts on an empty floor.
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

Two on the map and three that take turns behind the two doors. A run opens three, at least one of them on the map.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **The Lighthouse** | The mountain | Physics puzzle, fight, ride | **The way out is a slide.** 600 blocks, by sled, round and through the mountain |
| **The Ice Hotel** | Tall spot | Fight with physics, building | **You go down by dropping the chandelier.** It crushes who is under it and breaks the floor open |
| **Slippery Slope** | Door | Ride, one fight | **One long run down a snowman** as tall as a tower, floating in nothing |
| **The Snow Globe** | Door | Fight | **You can shake the room.** Everything loose flies up, and the snow comes down as other hills |
| **Gradient Descent** | Door | Two rides, one fight | **Two short wild runs,** and ten pins at the end |


**What every ride shares.** Floating text at the start says how to ride. The sled is a free body on springs, for two, and nothing guides it (ROOM_KIT §4j). Walk onto one and you sit. Four of them wait at the top, held still until somebody sits, so four can race. **Green arrows on the ice push you on, and red marks what knocks you back. Nothing hurts you on a sled** (james, 2026-12-31): the challenge is staying on the ice. Whoever falls off gets a sled where they left the ice. Every ride has its branch's song from the first push on. Nobody has to be good at it: being quick or exact opens a chest, getting down opens the wool.

### 4a. The Lighthouse

| # | Room | What happens |
|---|---|---|
| 1 | **The boathouse** | The way in. The wool stands behind glass from the first minute |
| 2 | **The cooperage** | A hall in the hill. Barrels roll down two ramps, one over the other, in a lane of their own. The fight starts with the first step in. The way up is two flights of stairs beside the lane, and nobody walks in it |
| 3 | **The counterweight** | The lever stands at the foot of the lower ramp, beside the shutter, and opens it for 2 s. The ramp's rail is glass there, so the barrel is seen coming. A barrel that rolls over the open shutter falls into the basket. Five barrels, five lamps, and the hoist is ready: a title says so. Floating text at the lever and at the hoist says what each is for |
| 4 | **The summit** | Across the deck, through the barrels as they come out of the chute, to the hoist. **It waits at the bottom for the lever on its wall,** brings you to the foot of the lamp, and comes back down by itself once nobody stands on it. The lever also calls it down. Two waves in the snow, **and then The Yeti** (§7) |
| 5 | **The slide** | From the top over a jump of 30 blocks, on trestles over the ship and the sea, a second jump, round the back of the mountain, through a gully, and out beside the boathouse. **A sled that comes off the ice onto the mountain or into the sea is put back** a little before where it left. The cage opens, **and so does the boathouse's door:** the ride ends outside it, and a title says where the wool is |

**Why it changed** (james, 2026-12-29: "the ramps and parkour is a little strange and the copper lever is strange too [...] the waves didnt activate right when I entered [...] the elevator doesnt seem to come down"). The first hall had its lever two floors up, out of sight of the shutter, the way up led through the barrels' lane and over its rails, and no walkable way reached the deck. A rolling barrel now throws whoever it hits (`PhysicsTuning.ROLL_KNOCKBACK`).

No boss in three rounds: the mountain is it, and The Yeti guards its top. `Lighthouse`, `Slide`. Moving the points in `Slide` changes the ride; `sledRidesTheMountain` rides it and fails when it can't be done. Robot: `-Pboss=branch/lighthouse`.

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

Floating text says the rule once at the lift (hit a winch, and over thin floor the chandelier is the way down) and what each crank turns.

Code: `HotelShell` (outside), `IceHotel` (rooms and what they do), `Chandeliers`, `HotelRings` (the ballroom's rails as numbers, tested), `ConciergeEntity`. A robot checks out from the lift to the wool (`-Pboss=branch/ice_hotel`). No person has.

### 4c. Slippery Slope

A snowman 160 high floats among the stars, with branches for arms and a scarf in the wind. You start on his hat. About 790 blocks of ice go once round his head, over a jump past the carrot, through his chest, twice round his belly and into it.

- **Snowballs:** four times a ball two blocks high drops onto the ice 42 ahead and rolls along in front of you. Steer round it. Running into it costs most of your speed.
- **Coins** lie along the good line. Each pays everybody.
- **In the belly** a fight in two waves opens the cage. **A chest opens for whoever took less than 0:55.** The sign beside it says so.
- **A pipe goes back to the top,** for another try.

### 4d. Gradient Descent

Everything has the colour of its height: red at the top, violet at the bottom.

1. **The first ride** has two long jumps, and ends in a bowl, the local minimum. A fight there lets you out of it.
2. **The second ride** goes round a corkscrew and under itself, through a crowd of snowmen that may be run over, over a jump, and into **ten pins**. Getting down opens the cage. **Seven pins or more open a chest.**

Both courses are `rooms/content/cold_storage/hidden/sled`: `VoidCourse` holds what they share, and a third course is one more class with a list of points. Robots: `-Pboss=branch/slippery_slope`, `-Pboss=branch/gradient_descent`. Robots need 37 to 60 s for a ride and knock over 3 to 10 pins. No person has tried.

### 4e. The Snow Globe

A glass ball 50 across on a wooden foot. **It stands on the table of a curio shop in the harbor town, at night, and you are as big as a toy** (Claude's call, 2026-12-28, when the slide took its spot on the map). Striped paper, shelves with more globes, books and candles as tall as houses, and a window with the town in the snow. It is only to look at: `CurioShop`. You go in through the foot and come up inside, and now the house is as big as a house. After the boss a glass passage leads out of its back to the wool.

**How shaking works.** A big key sticks out of the floor in the middle. Turn it: the ground rumbles for 1.5 s and the camera shakes. Then everything loose goes 6 up: light enemies, crates, not players. The snow resettles as the next of **three ground plans,** made of drifts up to 3 high. What fell lies dazed for 2 s. The key needs 20 s until the next turn, counted down over it. With The Skater it works differently (below).
The three plans are stages. Players inside a drift that rises are lifted onto it.

| # | Room | What happens |
|---|---|---|
| 1 | **The foot** | The works of a music box. Safe. A small globe with a key on a table, and three drums in three alcoves. The snow buries two of them, and a turn of the key moves it on to the next. A wound drum plays for as many lamps as burn over it: 2, 3 or 7. All three at once open the stair for good. **The most lamps first, the fewest last,** which is against the order the snow goes in, so one drum has to be passed over each time. Whoever winds each as it comes free loses the middle one. A party can split up and is much faster |
| 2 | **Front garden** | First fight. The key is in reach all the time. It opens the house |
| 3 | **The house** | Breather: warm, a fire, supplies. A shelf stands under the attic, up against the ceiling |
| 4 | **Whiteout** | Shake after somebody has been in the house, and the whole globe comes down on you: two waves, a shooter in the second. **Winning brings the shelf down as a stair** and opens the attic's door. Nobody gets upstairs before (james, 2026-12-30: "you go back outside for wave two and then back inside") |
| 5 | **The lookout** | Supplies in the attic, then a glass front over the pond. The party gathers here, The Skater comes out on the ice, the glass goes, and you jump down |
| 6 | **Boss** | The pond in front of the house, 40 across |

**What the globe tells you** (james, 2026-12-29: "i didnt know to go under the snow globe", "no descriptions of whats happening", "no notification that i did it right"). A red runner leads from the shop's door to the arch in the foot, with its name over it. Floating text stands at the key, at each crank, at the shut stair, at the key in the garden and at the shelf. Each wind shows how many drums play, and the third gives a title and a bell. The stair was shut at its top by the pond's ice until 2026-12-29: whatever is laid on the globe's floor has to be laid before the stair's well is cut.

The hatch to the foot is shut during every fight. The foot is `MusicBox`, the rest `SnowGlobe`. A drum's lamp burns for 3.45 s: a robot alone needs 7.4 s from the middle drum to the last and has 10.4.

**Boss: The Skater.** A music-box dancer on one skate, once the globe's own figure. Bolted on: a square gray block round its other foot, *"for stability"*. It is heavy, and while the block stands on the ground nothing hurts it.

- **How it opens:** its big jump. Turn the key while it is in the air (1.6 s, outlined) and it comes down on its head, skate up, for 6 s. It crouches and the music climbs for 1.5 s first.
- **The key answers at once** and there is one turn for each jump. Too early and it jams until the next crouch. A turn in the last half second of the crouch counts, in rounds 1 and 2.
- **The words over the key say which it is:** wait, get ready, NOW, jammed, down. NOW also shows above the hotbar with a bell. A catch shakes the camera hard. (james, 2026-12-30: "its not clear what the timing window is [...] i can rarely get her while shes in the air")
- **If you miss:** the jump lands as a slam.

| Attack | Warning | What to do |
|---|---|---|
| **Figure eight:** two loops through the pond, 3 | 1.0 s, its line drawn white in the ice | Stand in the hole of the eight |
| **Ice spray:** a sharp stop, a fan of six shots, 2.4 | 0.7 s | Get behind it |
| **Big jump:** ring where it lands, 4 round it, 4 | 1.5 s | Shake |

| Round | New |
|---|---|
| 1 | One jump at a time. Flat pond |
| 2 | After a shake the pond has drifts. It uses them as ramps, so the jumps go further |
| 3 | A low hop before the big jump. The hop can't be caught, and a turn on it jams the key |

Freed, it dances once round the pond on both feet, and the wool falls out of the last spin.

### 4f. Later

**The Rink and Thaw are gone** (james, 2026-12-29: "I played the sled courses and they were a lot of fun so i guess get rid of them"). Their rooms, their bosses The Goalkeeper and The Boiler, and Thaw's pools are deleted; the last commit that had them is `1cb59f7a`. What stays is how ice slides (`IceSliding`, §1), which the lake and the curling sheet (§6) use.

- **Tall spot, second building: The Ski Jump.** Movement. How fast you come down decides how far you fly.
- **Wide spot, second building: The Gift Factory.** A puzzle with conveyors that wrap whatever is on them.
- **The Hookshot branch: Cold Chain.** You keep your speed when you let go on ice, and a post turns you round a corner. The Hookshot is shared code, so Claude builds it or gives it a brief of its own.

## 5. What stands out: the ice slide

What this layer is remembered for (**Decided**, james, 2026-12-28; ROOM_KIT §4f), and its ride. The slide is part of The Lighthouse (§4a), and it stays open: once somebody has been up there, the hoist and the sleds are there for the rest of the layer. The rope sled on rails that was here before is gone (james: "we can also get rid of the sled system").

## 6. Things to push, tip and slide

| What | Where | Leads to |
|---|---|---|
| **Curling** (`Curling`) | On the lake east of the arena, a sheet with three stones and a snowman in the way of the middle one | Three in the ring at once open the glass case beside it, with Tokens. A hit sends a stone 24 to 30 blocks, so the aim counts and not the strength. The bell puts them back |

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

**The Yeti** (james, 2026-12-29) is the last enemy of the fight on the lighthouse's mountain and is met nowhere else. 420 health, one bar, no rounds, never an elite. `YetiEntity`.

| Move | When | Warning | What to do |
|---|---|---|---|
| **Pound:** the snow within 5 of it, 5. Then icicles: one at each player's feet and six round it, 3 each | You are within 4 | 1.0 s, a ring. Orange circles under the icicles for 1.2 s | Jump the pound, then leave the circles |
| **Gallop:** along a line up to 16 long, 4, and it throws you aside, not along | You are 5 to 15 away, every other time | 1.0 s, the line | Step off. **At the end it sits winded for 2.5 s: hit it then** |
| **Snowball:** as big as a door, onto where you stood, circle of 2.6, 4 | You are further than 5 | 0.9 s, then an orange circle for 1.3 s | Walk out |

It stops its gallop before an edge, so nobody is run off the mountain.

## 8. Models Claude makes

| Model | For | Until then |
|---|---|---|
| The Skater | Branch boss | Done |
| The Concierge, and its suitcase | Branch boss | Model done |
| The Thermostat | Final boss | The fight is built, `FloeArena.THERMOSTAT`, on a borrowed model |
| Drift, Cold Start | Enemies | §7 |
| The sled | §4 | Done, as a block model: `art/models/sled.bbmodel` |
| The Yeti | 4a, §7 | See ENEMIES §8 |
| The globe's key | 4a. 2 high, turns, shows when it is ready | A lever on a post |
| The lever with flake and drop | 4d. Shows which way it stands | A lever with a floating word |

Curling stones, chandeliers and floes are blocks. Something else needed? OTHER_AGENTS §4.

## 9. Whose work it is

| Claude is still building | Grok was here |
|---|---|
| A snowman without a head, with scaffolding, on the ice between the hotel and the arena. The head lies beside it, with a carrot: *"he wants to be taller"* | Five times the same gray snowman in a row, with cold lamps. *"Doesn't melt. — Claude"* |

## 10. For a party

- Four fit everywhere at once: four sleds, doors, gathering places.
- **Everything can be done alone.** The barrels, the winches and the pins need one player each.
- **Saved:** building at each spot, branch behind each door, the final boss, wools. Sled, stones and snowballs stand where they were built. A broken-off finale starts again with whole ice.

## 11. For the director

| | |
|---|---|
| **Sees** | *"A snow day that never ends, with a ship stuck in the harbor and something big under the ice."* Events: ice broke, a chandelier dropped on somebody. **Not yet:** a ride and its time, pins |
| **Can choose** | Building at each spot, branch behind each door, final boss. **Proposed:** a bet on a ride's time |
| **Never here** | Low gravity on a sled or over the arena's edge |
| **Spots** | A note over the entry, one at each door, one at the bell. Deliveries land south of the monument, on snow |
| **Moments** | The shape under the ice. He would rather talk about something else. *"That? Pipes."* |
| **Without him** | The seed picks from the same lists |

## 12. What is built (2026-12-28)

Everything on this page. Robots have ridden all three slides, solved the barrels, been through the hotel and won whole runs. **No person has seen the new land yet.**

**What went wrong here before, for whoever builds:**

- A carved pumpkin on two blocks of snow comes alive as a snow golem and takes the blocks with it. Put wool under it.
- A boss's `forceDown()` and everything else that opens it does nothing in `BREAKING`, `STUNNED` and `FREED`, or a round never ends.
- A boss needs all its texts: `sub`, `enter`, `hint1` to `hint3` and each with `.plain`, `round1`, `round2`, `free`. `round1` is said when round 1 is **lost**.
- Signs have one key per line (`.1` to `.4`).

## 13. Not tried by anybody

No person has played any of it. Ask first: is the sled fun to steer, are the jumps fair, is the mountain ride too long or too short, and which of the two courses is better. Not tried by a robot either: two riders on one sled, and four sleds racing. **Since 2026-12-29 james has played** the final boss, the Lighthouse and its slide ([PLAYTESTS](../../PLAYTESTS.md)); nobody has played The Yeti, the hoist's lever or the smaller sled.
