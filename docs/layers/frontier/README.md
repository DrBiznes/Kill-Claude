# The Frontier: a world for layer 2

**This is the first design, from 2026-12-28. The world has been built since** and is in runs on layer 2 (ROADMAP §3a). Where this page and the built world differ, [LAND.md](LAND.md), [GAMES_AND_FINALE.md](GAMES_AND_FINALE.md) and the code are right.

**What james asked for** (2026-12-28):

- "Get started on the western cowboy frontier town layer."
- "the two built in branches can be a horse race you have to win like Lon Lon ranch. The other should be a shooting gallery with three round you have to get a specific score we give you a specific simple pea shooter 22 tool gun thats the only one you can use for the shooting gallery."
- "Also track scores between players in coop to so they can compete."
- "The hidden branches are up to you." Then, having read them: "a couple hidden simple combat branches which I guess can be the heist and saloon brawl and the mine with dynamite fuse can be the puzzle branch."
- On the land: "cooler terrain though like an arches or Zion type look."
- On the train: "The horse for mobility is good and we don't need a rideable train the horse fulfills the one unique thing but a built train that doesn't move could still be cool."
- "We should save the speeder for a huge Endor forest style layer."
- "a few local reference the van der Lin gang talking about Tahiti references to rdr2."
- Earlier: a sandstorm instead of rain for "a future mesa western cowboy layer", and the two rules for every layer (ROOM_KIT §4f).

Everything else on this page is **Claude's call**, and james hasn't seen it. How a world gets into the game: [NEW_WORLD](../NEW_WORLD.md).

**The request:** *"cowboy town. somewhere with a view"*

**In one sentence:** everything here is a contest with a score on a board, and you ride to it.

![Concept picture](pictures/concept.jpg)

The picture shows the feeling and the outlines. For positions, §2 is right.

## 0. Three things to know first

| | |
|---|---|
| **It is for layer 2,** beside The Sandbox and Cold Storage | A run draws one world for each layer, so it never has this desert and The Sandbox's together. That settles STORY §4 rule 3 for the two. Its two branches on the map are games with a score, which is gentle enough for a second layer |
| **The horse is both of this world's two things** (**Decided**, james) | It is how you get around and it is what stands out (ROOM_KIT §4f). The train is built and stands still. The sand speeder is saved for a forest world |
| **Two of its branches can't be lost by dying,** only by a low score | New for the game. §5 says how a branch like that fails, pays and ends |

## 1. Look

**What it is.** Somebody asked for a cowboy town with a train, and Claude had only ever seen one in films. So he built the film, and then the view got away from him: one street of fronts with less behind them than you would think, a station, a ranch, and behind it all a wall of rock a hundred blocks high with a canyon cut into it, and stone arches wherever one would look good at sundown. He is very pleased with the big one.

| Part | Direction |
|---|---|
| **Feeling** | The last reel of a western. Long shadows, a piano somewhere, and everybody has a score to settle that is written on a board |
| **Outline** | **The Eye,** a stone arch 64 high with a train standing through it. Behind it the Rim, a sheer wall, pale on top. In front a row of square false fronts |
| **Edge** | Open desert that gets hotter and paler until it is glare. Ride into it and the horse turns round by itself after 20 blocks. On foot it costs a heart and a half and puts you back (BOSSES §1, rule 7) |
| **Ground** | In the way of Arches and Zion. **The Rim** closes the north: a sheer wall 100 high in stepped towers. **The Long Hall** is the canyon cut into it, 60 wide at its mouth, narrowing to **the Squeeze,** a slot 5 wide with the sky a line overhead. South of the Rim the ground is open so that you can gallop, and out of it stand **fins,** thin walls of red rock 40 to 60 high, with arches through them that a horse fits under. Spires, one balanced rock, one dry riverbed |
| **Blocks** | Red sand, terracotta in bands, spruce. The fins and arches are the dark reds, the Rim the pale bands with white on top, so the two never run together. Accent: iron rail. Plant: cactus. Light: oil lamps |
| **"Water"** | Dust. The riverbed is dry until the second wool, and then it runs for the rest of the layer |
| **Sky** | The hour before sundown, and it stays. Orange low, violet high, a big pale sun in the west, **and from the station it sets through the Eye.** **Dust storms:** every four minutes or so the air goes thick for 30 seconds and you see 14 blocks. The first world with weather ([SKIES.md](../../SKIES.md)); it wants the particles james named for it |
| **Biome** | `badlands`, if nobody has taken it (ROOM_KIT §2f) |
| **Motif** | **A board with chalk on it.** At the gallery, the ranch, the saloon, the station: who is ahead |

**It must not look like The Sandbox,** the other desert. That one is yellow, soft, round and at noon, and made of sand. This one is red, hard, sheer and at sundown, and made of rock and planks: walls, arches and slots. Nothing here is a dune and nothing here is sandstone.

**Three rules that keep it playable**

1. **Fights stand on planks, rail ballast or packed red earth,** never on pale sand. Telegraphs are white.
2. **A storm never comes into a fight, a race or a round.** It waits. Indoors there is no storm.
3. **A score is always in view while you are earning it,** yours and everybody's, and the mark to beat.

## 2. The map

x is east, z is south, the arena is at (0, 0). You arrive in the south and look north. The land reaches from −210 to 210 both ways: 420 across, larger than the 290 of NEW_WORLD §3, because a horse covers ground three times as fast as feet and the country has to be worth a gallop.

![Plan](pictures/plan.png)

| Place | Where (x, z), radius | Floor | Notes |
|---|---|---|---|
| **Arrival: the stage stop** | (0, 172), 8 | 64 | You climb down from a stagecoach at the bottom of Main Street. The request floats over it. The station's clock tower is straight ahead, the Rim fills the sky behind it with the Long Hall as a dark cut, and the Eye stands to the left with the sun in it. A horse is tied up for each player |
| **Main Street** | x 0, from z 160 to 40 | 64 | Twelve fronts to a side. What isn't a place below is a front with a locked door, a balcony and something to climb |
| **General store: shop** | (−18, 122), 7 | 64 | Its layer's shopkeeper (SHOPKEEPERS) |
| **Cantina: food** | (18, 130), 6 | 64 | |
| **Few-Shot: the shooting gallery** | (42, 88), 22 | 64 | The wide spot: 60 above, 10 below free. §5a |
| **Door: Last Call** | (−24, 86), 10 | 64 | The saloon's swing doors. §5c |
| **Wanted board: Reroll Shrine** | (−14, 60), 5 | 64 | Outside the sheriff's office |
| **The Lint Trap** | (20, 52), 6 | 64 | The locals' shop, §6a |
| **The Station: arena, monument** | (0, 0), 34 | 66 | A turntable in a yard, §4. The monument is the station's water tower beside the line: each wool paints one hoop of its tank ([MONUMENT.md](../onboarding/MONUMENT.md)) |
| **The Derby: the ranch** | (138, 62), 58 | 64 | A branch on the map, and it needs the room: an oval track 104 by 68, a barn, a paddock. §5b |
| **Combat shrine: the corral** | (−112, 124), 14 | 64 | A round pen of split rails on packed earth |
| **Boot Hill: mountain shrine** | (−152, −22), 7 | 96 | On top of a fin, among crooked crosses with jokes on them. The way up is the fin's own back: a ramp of bare rock 4 wide, and a horse will take it |
| **Door: Short Fuse** | (−122, −112), 10 | 70 | A mine mouth in the foot of the Rim. §5d |
| **Door: The Heist** | (−96, −4), 6 | 66 | The baggage car of the standing train, just east of the Eye. §5e |
| **The gang's camp** | (−72, 40), 8 | 64 | A fire, a wagon, six locals with a plan, between two fins with an arch in each. §6a |
| **A door, shut, and a tall spot kept free** | (52, −198), 10 and (−62, −72), 24 | 66, 66 | Later branches (§5f). The door is at the far end of the Squeeze, which is reason enough to ride in |
| **The Eye** | From (−112, −44) to (−112, 34) | 64 | The great arch, 7 thick, its opening 48 wide and 46 high. The railway and the train go through it. No fight is under it |
| **The Rim, the Long Hall, the Squeeze** | North of z −118. The hall's mouth at (20, −112) | 66 | The hall runs 60 blocks in and the Squeeze 40 more. **The Landing** is a fin that sticks out into the hall at floor 110, reached on foot by a path cut in the wall. A wooden trestle crosses the hall 40 up, from one tunnel mouth to the other |
| **The Windows** | South-east, x 90 to 200, z 135 to 200 | 64 | Five fins in rows with an arch in each: a slalom on a horse. The ranch's last heat goes through it |
| **The Hat** | (111, 129), 5 | 64 | A balanced rock on a thin neck (§6c) |
| **The Spires** | East, around (180, −60) | 64 | Four thin towers of rock, a chest on one |
| **Chest spots** | About thirty marked | | Three times what a run uses (NEW_WORLD §3): on a fin's top, under the trestle, on the Landing, in the hayloft, behind a front |

- **The main path needs basic movement only,** and never a horse. Everything on Main Street is a minute's walk from the stage stop.
- **A door** is the same everywhere here: a pair of swing doors in a plank frame, with a lamp over them. A shut one has a board nailed across: *"CLOSED. gone to lunch (1887)"*.
- **Six secrets,** two for each move (ROOMS §2d). *Leap:* from the water tower to the bank's roof, and from the Landing down onto the trestle. *Wall Kick:* up between two fronts to a balcony nobody can reach, and up the Squeeze between its walls to a ledge with the sky close. *Slam:* the saloon's cellar hatch, and a grave on Boot Hill that sounds hollow. All have a way back.
- **What each wool does.** First: a signal arm goes up, and the lamps along Main Street are lit. Second: the second arm, and **a flash flood:** a wall of water comes out of the Squeeze and down the Long Hall once, with ten seconds of rumble first, and then the riverbed is a river with two fords. It throws whoever it meets downstream and hurts nobody. Third, if a run takes it: the third arm, and the standing train blows its whistle, which nobody knew it could.

### Why it doesn't feel like another meadow with doors

It is a place people go to in order to win something: from the stage stop you can already read three boards. And every part of the land is a different ride: flat out across the open ground, in and out of the Windows, up a fin's back, and into the Squeeze at a walk with your knees against the rock.

## 3. The horse: getting around, and what stands out

**Decided** (james): the horse is both. How it works is Claude's call.

- **One for each player,** at the stage stop, and one at every hitching post after that. There is a post at every place in §2. Get off anywhere and your horse walks to the nearest post by itself.
- **Minecraft's own riding,** with three things added: a **gallop** on the sprint key, **six carrots** that each give a burst and grow back one every 5 seconds, and a **jump** that clears a fence 2 high if you are galloping.
- **You can shoot and swing from the saddle,** in the open. A horse can't be hurt. A hard hit throws you off gently, and you land on your feet.
- **Not in a fight's floor, a branch or the arena,** except in The Derby (§5b). A horse stops at the fence.
- **The land is made for it:** every arch is tall enough to gallop under, five chest spots want a jump from the saddle, a fin's back is a ramp, and the fords are too deep on foot until you know where they are.
- **Nothing on the main path depends on it** (ROOM_KIT §4f).
- **How it could be built:** a vanilla horse with our own model, speed and jump fixed so that every player's is the same, and no taming. Nobody has tried riding beside our own moves (MOTION), or four horses through one gate.
- **Our own model,** a plain blocky horse with a blanket in its rider's colour. Claude's Blockbench thread makes it.

### The train, which stands still

**Decided** (james): it is built and it doesn't move. A locomotive and eleven cars stand on the line into the station, with the middle of the train under the Eye. Claude laid the track before he had worked out where it should go, and the train has been about to leave ever since. **It rests on the ground** (james, 2026-12-30): its wheels stand on the sleepers, and the line has rails only where no train is.

- **It is a street that is a train:** you can walk its roofs from end to end. The caboose is a second shop window (the same shop, the same prices). A flat car carries two chest spots. The baggage car is a branch's door (§5e).
- **The line is a place too.** West of the Eye it turns north into a tunnel in the Rim, runs behind the cliff past windows cut in the rock, and comes out over the Long Hall on **the trestle,** 40 up. All of it can be walked, and the trestle is the view of the layer.
- **It is blocks,** with the locomotive as a model. Nothing here needs moving decks.
- **It moves once:** in the finale (§4).

## 4. The finale: the train comes in

With two wools in, two hoops of the tank are painted and the lamps under it are lit, and the bell can be rung. The locomotive that has never moved lets go of its cars, blows steam over half the town, and rolls the last 40 blocks onto the turntable.

- **Promise to every final boss** (BOSSES §1a): middle (0, 0), radius 26, floor 66, flat, planks and ballast, no piers, open above. It is the yard's **turntable.** The Keeper walks off down Main Street.
- **The water tower goes first** (`live.clearMonument()`).
- **The cars stay where they are,** under the Eye. The yard's own sheds and a fence of sleepers are the walls, about 3,000 blocks, under the 15,000 of NEW_WORLD §3.
- **Afterwards** the locomotive is itself again, backs up to its cars, and leaves at last: out through the Eye, into the tunnel, and across the trestle, with the Keeper driving and waving. It is the only time anybody sees it run. The way home opens on the turntable with his house in it (`PortalHome`).

### The first final boss: The Express

Claude builds this one, model and code.

The locomotive. The Keeper is in the cab, behind the firebox door, where the fireman should be. Somebody bolted a gray plough to its front and took its brakes off. It stood still for as long as the Keeper could hold it.

**Its unique thing: it is on rails, the rail is the turntable, and the turntable is yours.** It can only go where the table points. Four levers stand at the rim, a quarter apart, and throwing one turns the table to face it. Three tracks leave the yard into sheds, and the fourth ends at a **buffer stop.** When it charges (2 s, a white strip along the rail), be at the lever that faces the buffer: it runs into it, its plough buckles, and the firebox door hangs open for 8 seconds.

| Attack | Warning | What it does | Answer |
|---|---|---|---|
| **Charge** | 2.0 s, a white strip along the rail and beyond it | It runs the length of the table and off it, into whatever the rail points at. 6 on the rail. From a shed it comes back angrier and nothing is gained | Off the rail. Turn the table to the buffer first |
| **Steam** | 1.1 s, white fans to both sides | Jets from the cylinders, 5 long. 4 | Stand ahead of it or behind |
| **Cinders** | 1.0 s, white discs | Coals from the stack that burn on the floor for 5 s. 3 | Between them |
| **Whistle** (from round 2) | 1.5 s, a white ring | It throws every lever back to where it was a turn ago | Throw yours again, or wait to throw it late |

| Round | What is new | What you see |
|---|---|---|
| 1 | The table stands still unless you turn it. **The buffer goes to another track each time the engine has run into it** | Gold under the lever of the buffer's track. The shunter's lamp where it goes next |
| 2 | **It turns the table itself** a quarter after every attack, and whistles. The buffer rolls a track on between every two charges | The table's motor has been ticking since the start |
| 3 | **One buffer only dents it:** it goes through, the spare stands at the lamp at once, and it comes straight back. The second crash opens it | The lamp is always lit, and the engine smokes while it is dented |

As built, with the numbers and what was checked: [GAMES_AND_FINALE.md](GAMES_AND_FINALE.md), "The Express".

- **Clear without a word of chat** (NEW_WORLD §3): its first charge, before anybody has touched a lever, happens to point at the buffer, and it dents its plough and rocks. The lever that faces the buffer glows gold. The words over it are "Point it at the buffer!" until it worked once.
- **Alone** it works as described. **For a party** the charge is aimed at whoever is furthest from a lever, so somebody is always free to throw one.
- **Small enemies:** one or two Tokens between rounds, not waves.
- **Driven on the road** (FINALE §1c) its own move is the charge: a straight run of 20 blocks through anything Grok built.

## 5. The branches

Two on the map and three behind doors, and james chose what all five are: the two games, a simple fight, a puzzle and a fight with the Hookshot. A run opens three, at least one of them on the map.

| Branch | Where | Kind | What is new about it |
|---|---|---|---|
| **Few-Shot** (james) | Main Street | A game with a score | **A shooting gallery.** One small gun for everybody, three rounds, a mark to beat in each |
| **The Derby** (james) | The ranch | A game with a clock | **A horse race you have to win,** three heats against a rider who cheats |
| **Last Call** (james) | Door, the saloon | A simple fight | **A bar-room brawl:** everything in the room can be thrown |
| **Short Fuse** (james) | Door, the mine | The puzzle | **You choose when it goes off,** by how long you cut the fuse |
| **The Heist** (james) | Door, the baggage car | A fight with the Hookshot | **A train that moves,** and you hook what goes past it. This layer's Hookshot branch |

- **The three behind doors follow the frame:** ROOMS §2b and §4a for the order of rooms, PLAYING_TOGETHER for doors and gathering, about five minutes, supplies before the boss, no chests, no items.
- **No first room explains** (NEW_WORLD §3).
- **The bosses are the town's own machines,** each with a gray part bolted on. Three rounds tear it off. None holds a Keeper.

### How a branch with a score works

New for the game, and the same for Few-Shot and The Derby.

| | |
|---|---|
| **Three rounds, each with a mark** | The mark is on a board before the round starts. Reach it and the next round opens |
| **The best of the party counts** | A round is passed when **any one player** reaches the mark. So nobody is ever the reason a party is stuck, and a branch can be done alone |
| **Everybody's score is on the board** | Live, in the party's colours, in order. After each round the board shows who won it. That is the competition james asked for |
| **Nobody dies of a low score** | Miss the mark and the round is run again. Each new try lowers the mark by 5%, down to 75%, so a tired party still gets through |
| **Hearts still count** | What hits you in a round hurts as it does anywhere. Go down and you watch until the round ends, then you are up again |
| **Your build doesn't count** | Items, weapons and moves are put away inside. Everybody has the same gun or the same horse. It is the one place in a run where the new player and the one with forty items are level |
| **It pays like a branch,** by how well it went | From 80% of a branch's money at the bare mark to 120% at one and a half times the mark, shared as always. Whoever wins a round gets a small purse on top, their own |
| **It ends in a boss,** and the wool | The third round is against the branch's machine, with the same gun or the same horse |
| **Scores are kept** | For the run: on the boards in town, with a ribbon by the leader's name. For good: each player's best, in their profile (dev/PROFILE), shown on the same boards as *"Record"* and in the hub |

- **The director** reads the boards and may say one line about them, and may offer a bet on who wins a round (AI_DIRECTOR). He never changes a mark.
- **`EconomyGameTests.aLayerIsBoughtOutWithAllOfIt`** counts these two at 100%.

### 5a. Few-Shot: the shooting gallery

A long hall behind a front on Main Street, painted in fairground colours: *"FEW-SHOT. 30 SHOTS. NO REFUNDS."* It was the first thing Claude built in the town, to see whether he could make something fun out of not hurting anybody. Every target is tin.

**The Pea Shooter** is the branch's tool (COMBAT §2.7): a .22 gallery rifle on a chain. Everybody is lent one at the counter and hands it back at the door, and **it is the only thing that fires in here.**

| | |
|---|---|
| Shots | One at a time, where you aim, no spread, no drop within the hall |
| Loads | 6, then a reload of 0.8 s |
| A round | **30 shots.** The round ends when they are gone or the bell rings |
| Damage | None. It rings tin. It pushes loose things a very little (GAME_DESIGN §1b) |
| Its look | Small, bright, a cork-gun's cousin. Our own model, through the gun framework (m1b/guns.md) |

**Scoring.** Every target shows its points when hit. Hits in a row build a **streak:** ×2 from the third, ×3 from the sixth, ×4 from the tenth. A miss ends it. Tin people in bonnets are the townsfolk: −100 and the streak.

Each round has a set of its own behind a curtain, and its own targets. What each set holds and how its targets behave is in [GAMES_AND_FINALE.md](GAMES_AND_FINALE.md), "Few-Shot".

| Round | The set | Mark | What it asks |
|---|---|---|---|
| **1. The back bar** | A saloon: bottles on shelves, cans sliding, a golden bottle | **1,400** | Hold a streak. The top shelf is worth it only if you don't miss |
| **2. The rail line** | The desert at noon: a train, boulders, tumbleweed, dynamite | **3,200** | Look before you shoot. Thirty shots is fewer than there are targets |
| **3. The Barker** | A camp at night: the gallery's own machine rolls out on a rail | **3,000** | Everything from 1 and 2, while it shoots back |

**The Barker.** A tin showman on a rail with a megaphone, who called the scores. The bolted-on part is a gray cabinet on his back that rigs the game: targets that fold away a moment too soon.
**Its unique thing: your score is its health, and it only shows a target when it is about to shoot.** Its hat, its megaphone and its two hands are targets, each up for the 1.0 s of warning before a cork flies from that part (a white line; 3). Hit the target and the cork doesn't come. So the bold way is the high-scoring way.

| Part of the round | What is new |
|---|---|
| To 1,000 | One target at a time |
| To 2,000 | Two at once, and it rolls along the rail |
| To 3,000 | The cabinet on its back opens for 3 s after every fourth hit: 300, and it is the only way to the mark in thirty shots |

- **Clear without a word of chat:** the board over the arch shows the mark, your score and your shots left. A target you could have hit glows for a moment after it folds.
- **For a party** everybody shoots at once, each on their own lane's score, at the same targets. A target hit is hit for whoever was first. In round 3 the Barker has a target more for each player after the first.
- **Alone** it is as described.
- **Out of shots below the mark?** The round runs again, with the mark 5% lower.

### 5b. The Derby: the horse race

The ranch east of town, with a white-fenced oval, a barn and a paddock. A race you have to win, in three heats, in the way of the ranch race in *Ocarina of Time*: beat him, beat him again, and then he shuts the gate. The track, the rider and the cheating are our own.

**Everybody rides the ranch's horses,** all alike: the same speed, the same six carrots, the same jump. Not the horse you came on.

**Odds-On** is who you race: the ranch's starter, a tin jockey on a clockwork horse, built to fire the starting pistol and keep time. The bolted-on part is a gray rocket on the horse's rump, and since then he rides in every race and wins.
**His unique thing: he cheats where you can see it coming, and each cheat can be turned on him.** He rides a fixed line at a fixed pace, a little faster than a horse without carrots. His rocket fires on the straights, with a white flash 1 s before.

| Heat | The course | His cheat | How it is turned |
|---|---|---|---|
| **1. Twice round** | The oval, 2 laps, about 70 s | The rocket on both straights | Sit behind him when it fires and you are pulled along: a free carrot's worth. Pass him on the bend, where he is slow |
| **2. The steeplechase** | The oval and the infield: four fences, a water jump, through the barn. 2 laps | He drops hay bales behind him (white squares, 1 s). Hit one and you lose two carrots | Jump them: a bale jumped gives a carrot back. The barn has a second door that he doesn't use |
| **3. Out and back** | Out of the ranch gate, round the Hat, in and out of the Windows and under their last arch, through a ford, and home. About 2 minutes | **He shuts the ranch gate behind him** as he comes in ahead, or tries to. And his rocket no longer goes out | A hay cart stands by the fence as a ramp. At a gallop you clear the fence beside the gate. His rocket overheats if he is made to use it on a bend: stay beside him in the Windows and he runs wide of an arch |

- **Passed** when any player crosses the line before him. The board shows every rider's time and place. **A heat lost** is run again, and he is 3% slower each time, down to 12%.
- **What the mark is here:** his time. The board shows it as a ghost time before the heat.
- **Falls:** a fence taken too slowly stops your horse for 1.5 s. Nobody is thrown, and nothing in the first two heats can hurt you. In heat 3 two Tokens in the Windows can: hearts still count.
- **After heat 3** the rocket comes off and lands in the trough. Odds-On fires his starting pistol into the air, which is all he ever wanted to do, and hands over the wool.
- **For a party** all ride at once. Horses pass through each other, so nobody is blocked at a fence. **Alone** it is as described.
- **Records:** best time for each heat, kept for good.

**Not known:** whether Minecraft's riding is tight enough to race on. That is the first test (§9).

### 5c. Last Call

Through the saloon's doors, and it is larger inside. **A simple fight** (james): three rooms of enemies, a stockroom and a boss, and the one twist is what you fight with. **The tool is Tool Use** (COMBAT §2.7a), which is built: grab a thing and throw it. Here it grabs chairs, bottles, stools, a spittoon, a wagon wheel, and an enemy that is stunned.

| Room | What it asks |
|---|---|
| 1. The bar | Twelve Tokens and nothing to shoot with: weapons are checked at the door. Bottles break on one, a chair goes through three, and the long bar can be slid along by anybody who throws a keg at its end |
| 2. The balcony | A Legacy up on the gallery, throwing things down. The chandelier's rope is tied off by the stairs |
| 3. The card room | Four tables, four Speculators behind them. A table tipped on its edge is a wall that walks when you push it |
| 4. The stockroom | Nobody to fight. The bar's shutter is down across the way on, and two kegs lift it (below) |
| 5. The Player Piano | |

- **Things come back:** a barman who is never seen slides new bottles down the bar every few seconds, and chairs are put back between rooms.
- **Weapons are handed back for the boss's last round.**
- **Built so far** (0.2.4): the five rooms with kegs and chairs to throw, the stockroom and the piano as below. Bottles, the bar that slides, the chandelier, tables that tip and weapons checked at the door are not.

**The stockroom** (**Decided**, james, 2026-12-30: "the gravity gun should be used in at least one puzzle room during the branch"; the room is **Claude's call**). Last call, so the barman has pulled the shutter down: a copper grille in the doorway, with the porch seen through it.

- **The one idea: a keg's weight on a brass plate holds a shutter up, and only Tool Use gets a keg there.** The plates are a block up, where nothing is pushed. Each has a gold rim, a lamp over it and a gold line in the stone floor to the shutter it works, and plate and line light up while a keg rests on it. Take the keg off and it all goes out.
- **The turn (Claude's call; james, 2026-12-30: "a more complex puzzle since this is a layer 2"): three plates and two kegs.** The two plates before the bar's shutter need a keg each, and only one keg stands free. The other is behind bars in a lit locker on the left, which the third plate opens. So the first keg opens the locker, the second comes out, and then you see that the first one needn't stay where it is.
- **Nothing here can be lost.** The locker shuts on nobody (`Halls.heldGate`). If both kegs end up in it, or anywhere else, the button by the door puts them back. Once somebody has walked through, the bar's shutter stays up for the run (`Halls.heldDoor`). One player does it alone; a party does it quicker. Whoever hauls a keg in from the card room has earned the short way. Chairs are too light.
- **It trains what the piano asks in its last round and doesn't show the piano** (PLAYTESTS, the rule for every branch): the same shutter, the same plates, the same brass line. The piano asks only for the two plates, not for the locker.

**The Player Piano.** An upright that plays itself, from a paper roll. Claude built it because he wanted music and couldn't play. The bolted-on part is a gray amplifier, and now every note it plays leaves it as a shot.
**Its unique thing: it plays a tune, the tune is the attack, and it plays it again.** A phrase is eight notes in rows across the floor, with the paper roll over its head showing the next ones. The second time round you know where to stand. Throw something heavy into its open top and the roll tears: it is silent and open for 7 seconds.

| Round | What is new | Kegs |
|---|---|---|
| 1 | Two phrases, in turn | One into its top |
| 2 | The first phrase backwards, and the second. It has put two rolls in | **Two:** the first stops the tune and leaves it smoking for 15 seconds; a second in that time tears the roll. Left alone, it is whole again |
| 3 | The same two, with less rest. **The bar's shutter comes down over its top** on chains | **Two on the brass plates** either side of the stage hold the shutter up, as in the stockroom, and a third goes in. Each time it gets up again it stamps one pedal, in turn, and that keg flies off |

- **The order is james's** (2026-12-30): "1st wave is the current 2nd wave", then "you have to hit with two boxes", and the third "incorporates the puzzle from the earlier room". He called the fight before that "really good", so the tunes, their speed, the 7 seconds and the health are as they were.
- **Tool Use matters in every round:** one throw, two throws close together, then two kegs carried and one thrown while the rows sound. Six kegs stand in the room, and its button puts them back.
- **The shutter is real blocks.** In rounds 1 and 2 it hangs under the ceiling with four lamps that shine on the open top. In round 3 it is down over the top and dark whenever a plate is bare, and with both held it is back up with its lamps, a bell and sparks. A keg bounces off it. It goes back up with the piano: a fight that is lost leaves the room as it was.
- **A throw at the piano goes in its top** (`ThrowTarget`, COMBAT �2.7a). A throw used to go for whatever the look ended on: the piano's middle, or for whoever looked over it the wall behind. From eight places on the floor and at four heights 21 of 32 went in; now all 32 do (`LastCallGameTests`).
- **In the playground:** LAST CALL has the stockroom and the piano from each round. Robots: `runRunSelfTest -Pboss=branch/last_call` plays the branch, `-Pboss=buttons/last_call` presses the four buttons.
- **Not built:** the paper roll over its head that shows the next notes (the rows on the floor do), stools that slide in time, weapons handed back. `attack_reverse` exists in the model and the backwards phrase still plays `attack_phrase`.

### 5d. Short Fuse

The mine in the foot of the Rim, and **the world's puzzle branch** (james). **The tool is a bundle of dynamite sticks:** use throws a lit one where you look (about 8 blocks), sneak and use cuts the fuse to 1, 3 or 6 seconds, and a stick shows the seconds it has left. A blast breaks marked rock and moves anything loose (GAME_DESIGN §1b), and that goes for a stick that hasn't gone off yet.

| Room | What it asks |
|---|---|
| 1. Two rocks | Two gold rocks, 26 blocks apart, too far to throw at both from one place. One alone shuts again after 2.5 s. A long fuse at one, run, a short fuse at the other |
| 2. The ore cart | A loose cart in a trench has to reach the plate at its top end. Sticks thrown behind it, three or four of them |
| 3. The cave-in | A wave comes down a tunnel. Fuses laid ahead of them, cut to the time they take |
| 4. The Stamp Mill | |

- **Nothing is left to guess** (james, 2027-01-01, after playing it: "the puzzle doesnt work i cant throw or dont know what to do with the dynamite"). The rack puts the sticks in your hand, a line over the hotbar names the two buttons and the fuse, and each room's text says what to do.
- **A puzzle checks the result, not the way** (GAME_DESIGN §1b). **Sticks come back:** five from a rack by each door, and five more to whoever has none. Your own blast hurts you for 1 and throws you.

**The Stamp Mill.** Five iron stamps in a timber frame that crushed ore in a steady five-beat. The bolted-on part is a gray flywheel that makes it walk.
**Its unique thing: its stamps come down in an order you can read, and a stick under a stamp that is coming down goes off inside it.** Any other blast only rocks it. So you count the beat, and cut the fuse to it.

| Round | What is new |
|---|---|
| 1 | One, two, three, four, five, left to right, a second apart |
| 2 | It walks, slowly, and the order runs both ways |
| 3 | Two stamps come down together, and only one of them is cracked. The cracked one glows |

### 5e. The Heist

Through the baggage car's door, and inside is the same train on the day it ran: longer, and going fast through a canyon. You work forward, car by car, to the mail van behind the engine. **The layer's Hookshot branch** (james, after the 0.2.3 playtest: "add the hookshot [...] so it becomes a hookshot combat branch"). It lends the Hookshot at a stand by the way in. No other branch here lends it, so a run never opens two.

**What is new: the Hookshot takes what goes past the train.** Mail sacks hang on posts with a yellow lamp. A hooked sack flies to you and hangs at your hip, smaller and away from the crosshair, where everybody sees it. Either button throws it, and a ring shows where it will land. **A line holds one thing,** and so does the boss's claw: that is the branch in one sentence.

| Room | What it asks |
|---|---|
| The way in | Take the Hookshot, hook the sack on the high rack, throw it into the hopper in the floor. That opens the door. Nothing here can hurt you |
| 1. The passenger cars | A fight inside and on the roofs. A bell, and a red **signal arm** comes down the line over one half of the roof, then over the other: stand on the free half, duck, or jump high over it (4). Sacks on racks inside can be thrown at enemies (14) |
| 2. The mail run | The puzzle, below. No fight |
| 3. The dining car | A long room with the tables laid, a Legacy at the far end, and Kites at the windows on both sides. More sacks to throw |
| 4. The Mail Hook | |

**The mail run.** A flat car, half a car and a ledge, with two gaps of 16 blocks, one more than the fastest player jumps. A **mail scale** lies in the flat car's floor, and it works the signal:

- **Empty: yellow.** Posts with sacks go by, one every 3 seconds.
- **Weighed down: green.** Bridges go by with a hook over the middle of the line, one every 2.5 seconds. Hook one that comes, and it takes you over the gap. Hold on too long and it takes you back. A hook is seen for 3 seconds before it is in reach. Fired at from 22 down to 12 blocks ahead, 0.6 of a second, it carries you over; nearer than that it is too late. Let go within a quarter of a second of reaching it. In the air you steer: forward alone goes over the half car and off its other end. **While anybody is still before the first gap, bridges come one after another,** every 14 blocks and not every 40, so that nearly always one is at the right distance.

A sack has to get into the hopper on the ledge. So a weight stays behind on the scale, and the other sack is thrown over each gap ahead of whoever swings after it: two sacks, two throws, two swings. A sack, a crate or a player weighs enough, so a party can leave somebody on the scale, until that one wants to come too. When somebody steps off, the green lamps go out and the hooks hold nobody. The sack in the hopper opens the door and lays planks over both gaps for everybody.

- **It can't be lost:** the weight can be hooked out of the scale again, also from the half car, the hooks go both ways, and more mail always comes. A fall costs 3 and puts you back.

**The Mail Hook.** The arm on the mail van that snatched bags from posts as the train went by. The bolted-on part is a gray claw, and now it snatches whatever is on the roof.
**Its unique thing: it can only hold one thing.** Its claw comes down in a white circle, a full second after the circle shows. Whoever still stands there hangs out over the side for 2 seconds (3). Is a sack in the circle, lying there or in somebody's hands, it takes that, and with its claw full it is open for 7 seconds.

| Round | What is new | How it gets its sack |
|---|---|---|
| 1 | Posts go by on one side, one every 4.5 s | It snatches any sack thrown at it, or one in the circle |
| 2 | Posts on both sides. Its claw stays shut between grabs. It starts with a signal arm, which sweeps the half of the roof somebody stands on: go to the other half | A sack thrown at a shut claw comes back. Leave it in the circle, or throw it while it reaches |
| 3 | A tunnel, and no posts. It throws its own mail: a sack in its claw and a white circle where it lands (3) | The sack that missed you lies there for you. Or hook it out of the claw before it is thrown |

- **Nothing asks you to read:** every attack shows on the floor and comes as a thing you see, the tunnel is lit, and there is no Darkness. The old gantry was a line of floor with nothing coming, which only ducking avoided (james: "he just attacks forward and idk how to dodge that one").
- **Its bullets are only fans,** aimed at somebody: one step aside. A ring with one gate had no way through on a roof seven wide.
- **Nobody is left behind:** fall off and you are on the last car again.
- **Built as entities, not Sable bodies:** the sacks and what stands beside the line, so that both sides see them in the same place at 16 blocks a second. The crates are Sable, and on a bend they slide to the outside. No player is ever pushed.

### 5f. Later, not in the first order

- **Roundup: the Hookshot as a lasso** (ROOMS §2c). The Heist now has what goes past and what is thrown. Left for this one is the living end of the line: rope a steer and be pulled, or lead it. It would be a second Hookshot branch here, so a run may then open only one of the two.
- **Tall spot: The Clock Tower Job.** Up the inside of a bank's clock, on its wheels.
- **Draw.** A street where nobody may fire before the bell. *High Noon* is taken by The Sandbox.

## 6. What else is in the land

### 6a. The locals: the Drifters, and the gang

**Tumbleweeds with hats.** A ball of dry twigs on two boots, with a hat that tells you who it is: a bonnet, a bowler, a sheriff's, a ten-gallon. **The Keeper's idea:** tumbleweeds kept blowing through his town, and he felt bad that they never got to stay. When a fight is near they roll, and they are back when it is over.

Ten, each with one loop: the sheriff polishes a star that is too big for him, one sweeps dust off the dust, one waits for a stagecoach with a suitcase, the undertaker measures you. Their lines follow LOCALS §3. First drafts, `worried`: *"Train never left. Opus was the driver."* · *"Nobody rings the dinner bell no more."* `Glad`: *"He waved from the cab! Did you see?"*

**The Van der Lint gang** (james: "a few local reference the van der Lin gang talking about Tahiti"). Six Drifters round a fire west of town, who are plainly made of lint. They have a plan. It is always one job away, it always needs a little more money, and it ends in Tahiti. They never do anything about it, and they are no danger to anybody. Every line is ours: the nod is in what they talk about, and no name, face or sentence is taken from *Red Dead Redemption 2*.

| Who | Hat | One loop | Lines, at most 60 characters |
|---|---|---|---|
| **The Boss** | A fine black one, and a waistcoat | Walks up and down by the fire with a book | *"I got a plan. It just needs money."* · *"One more job. Then Tahiti."* · *"Have a little faith, friend."* |
| **The big tired one** | A battered one | Sits on a crate and writes in a journal | *"Sure. Tahiti."* · *"He said that last time."* · *"I'm fine. It's the dust."* |
| **The young one** | A flat cap | Reads, and asks questions | *"Where is Tahiti, even?"* · *"Do they got trains?"* |
| **The old one** | A straw one, asleep under it | Wakes, says his line, sleeps | *"I had a plan once."* · *"Mangoes. I'd like a mango."* |
| **The sour one** | A narrow one | Sharpens a knife that is a twig | *"The plan's fine. You're the problem."* |
| **The one with the boat** | A fisherman's | Stands by a rowing boat in the dry riverbed | *"You wanna go fishing?"* · *"Soon as there's a river."* |

- **`glad`,** once the Keeper is free: *"Opus says he'll drive us to the coast."* · *"Tahiti by train. That's the plan now."*
- **The river comes with the second wool,** and the one with the boat is in it within a minute, alone, very happy, going the wrong way.
- **The director** may have the Boss ask the party for money for the plan: one coin, for nothing. If a party pays him ten times over a run, the gang is gone from the camp on the next layer's postcard, which shows a beach. Nothing else comes of it.
- **Parody rules** (GAME_DESIGN §2.9) are about Grok. For this the rule is the same in spirit: a fond nod, our own characters, nothing copied, and a line in the credits.

**The Lint Trap** is the Drifters' shop on Main Street. A first idea for its special, **Proposed:** *Quick Draw,* Uncommon, shop only: the first shot after you have not fired for 3 seconds deals 60% more.

### 6b. Whose work it is

About one thing in six is wrong, as on any second layer (STORY §3).

| Claude is still building | Grok was here |
|---|---|
| A church with a front and no back yet, and the back lying beside it in numbered pieces | **A second Main Street,** gray, built straight across the first one at the bank, with every door on the wrong side |
| A water tower with the ladder still to come: *"ladder!!"* | The saloon's upstairs doors open onto a wall. *"Rooms consolidated. — Claude"*, with the gray star |
| A cactus he wasn't sure about, with three others beside it to compare | Five of the same cactus in a row |
| The railway's last 30 blocks, staked out with string | *"WELCOM TO TO FRONTEIR"* |

### 6c. Things to push, tip and ride

| What | Where | Leads to |
|---|---|---|
| **The water tower** | Behind the general store, on four legs | One leg is cracked. Knock it out and the tank tips into the street: a chest floats out of the horse trough |
| **A stagecoach with no horses** | At the top of the slope by Boot Hill | Shove it and it runs down, through the fence of a yard that has no gate |
| **A hand car** | On the line west of the Eye | Two can pump it up the line, through the tunnel behind the Rim and out onto the trestle. It is slow and it is funny, and the tunnel's windows have a chest between them |
| **The Hat** | A balanced rock south of the ranch | Three hard hits on its neck and the cap comes down and rolls. Where it stops it cracks open: a chest was inside it. In The Derby's last heat it is still up, and you ride round it |
| **Swinging signs** | Along Main Street | Hit one and it goes round its pole. Three in a row ring the bank's alarm, and the door opens |

### 6d. Enemies

From the list for layer 2 (ENEMIES §4). The cast's name is `frontier`.

| From the list | Why here |
|---|---|
| Token, Cursor | Fodder. Bar-room crowds |
| Ping | Fast over open ground, and beside a train |
| Spinner | A bullet-pattern for open ground |
| Speculator | It was always a card player |
| Linter, Daemon | |
| Legacy | The heavy one |
| Kite | The Sandbox's own, borrowed for the train: a thing in the sky that follows you. Only if its world agrees |

**Left out:** Uploader, Fork, Crawler, Digger and Bucket, so that this layer and The Sandbox don't feel alike.

| Its own (**Proposed**) | Health | What it does | Your answer |
|---|---|---|---|
| **Quickdraw** | 30 | Stands still with a hand at its hip for 1.2 s, a white line to you, then one fast shot. 4. Hit it while it waits and it fumbles: no shot, 2 s stunned | Shoot first. Or step behind anything |

One in a wave has a modifier on layer 2, which comes by itself.

## 7. For a party, and for the director

**A party**

- Four fit everywhere: Main Street is 9 wide, gates take four horses because horses pass through each other, every car's roof is 5 wide.
- **Everything can be done alone.** Every lever, fuse, sack and round needs one player.
- **Nobody is left behind:** on the train, in a race, in the mine. Whoever is elsewhere when a countdown ends is put at the door, horse and all.
- **Who is ahead** is shown, never hidden, and never costs the one behind anything.
- **Saved:** branch behind each door, the final boss, wools, whether the river runs, every score and time of the run. A round or a heat that was left starts again.

**The director** (ORCHESTRATION §3a)

| | |
|---|---|
| **Sees** | *"A film-set cowboy town at sundown, under a wall of rock and a great stone arch, with a train that never left, where everything is a contest."* Events: a round's scores and who won it, a heat's times, a streak of ten, a townsperson shot, somebody riding through the Eye, somebody caught by the flood, a coin given to the Boss |
| **Can choose** | Branch behind each door, final boss, which chest spots. During a run: a bet on a round or a heat, a prize for a record, when the next storm comes |
| **Never here** | A storm in a fight, a race or a round. Anything that changes a mark, a time or a score. Low gravity on a horse |
| **Spots** | A note over the stage stop, one at each board, one at the signal lever. Deliveries are on the train's flat car |
| **Moments** | The first time somebody stands under the Eye: *"I made that one too big. I like it."* And a party member's record: he reads it out, slowly, as if it were his own |
| **Without him** | The seed picks from the same lists |

## 8. Models Claude makes

| Model | For | Until then |
|---|---|---|
| The horse, in four blanket colours | §3 | A vanilla horse |
| The locomotive, standing and as The Express, with `drive_*` and a seat | §3, §4 | Blocks; any world's finished final boss in this arena |
| The Pea Shooter | §5a | A gun we have, with its numbers changed |
| The Barker, Odds-On and his clockwork horse, The Player Piano, The Stamp Mill, The Mail Hook | Branch bosses | The boss frame's stand-in |
| Tin targets: can, duck, bandit, townsperson, bottle | §5a | Blocks on item frames |
| Drifter, with ten hats | §6a | Cottagers |
| Quickdraw | §6d | A Cursor in another colour |

## 9. Order of design, then of work

**More design first,** as for New World:

1. **james reads this page** again: the land, and the branch with a score (§5).
2. The terrain, drawn: the Rim, the Long Hall, every fin and arch, the ranch's three courses at a block a pixel.
3. The gallery's three rounds as timed sheets: what pops up when, so that the marks can be worked out and not guessed.
4. The three hidden branches' rooms, drawn, and Short Fuse solved on paper with a solver.
5. The Express and the five branch bosses as briefs for BOSSES.

**Then, when building starts,** small tests in the playground before any land:

1. **A horse on a fenced oval** with carrots and one fence, against a ghost. Is riding tight enough to race on? **The Derby hangs on this.**
2. **The Pea Shooter and one row of ducks,** with a board. Is thirty shots fun, and can two players shoot at the same targets fairly?
3. **One fin with an arch, and a slot:** does a gallop under an arch feel good, and can the camera live in a slot 5 wide?
4. One room of Last Call with what is built already.
5. The land, the `Layer`, with another world's final boss, then the branches. **After three of them it can be let into runs,** as a third world for layer 2.

**In the run:** one more entry for layer 2 in `Layers.ROUTE`, which is Claude's side's to change (NEW_WORLD §2). Id `frontier`. A free place for it is chosen on the day.

## 10. What is known and what isn't

- **Checked:** the places of §2 don't overlap, with 4 blocks to spare, by their radii (`src/plan.py`). The picture is drawn from a model by a script, not taken in the game.
- **Ideas only:** every room, round, heat and boss. None is drawn or solved, and every number on this page is a first guess, the marks above all.
- **Not known at all:** whether riding works with our moves and camera; whether a branch that can't be lost by dying feels like a branch; whether records between runs make people replay or make them sour; whether the camera works in the Squeeze and under a 100-block wall; whether a dust storm is weather or only an annoyance.
- **Two desert worlds** are settled only as long as both stay on layer 2.

**If james says yes, other docs change,** and not before:

| Doc | What |
|---|---|
| STORY §4 | The pool's row for this world, with its layer |
| ROOMS §2b | A branch with a score: how it fails, pays and ends (§5) |
| COMBAT §2.7 | The Pea Shooter and the dynamite as tools |
| ROOM_KIT §4f | The horse in the table of layers as both of this world's things, and the sand speeder saved for a forest world (james) |
| LOCALS | The Drifters, and the gang as a set piece of its own |
| SKIES | The first weather |
| dev/PROFILE, HUB | Records kept for good, and a board for them in the hub |
