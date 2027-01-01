# The Subagents

The pets of the ranch: small helpers you find in runs, keep, and take along one at a time. This page settles what they are, what each does, and how they are found and kept.

**This page is the plan for 2.0.** Its ten kinds and finding are built and await a playtest (§7). **Decided** (james, 2026-12-30): "scrapped there current usage and turned them into permenant earnable ror2 equipments", "a hotkey activated new ability with custom animation or texture or effect or model coming from the subagent", on the F key, with "the rarity in skins and earnable styles and the ranch stuff it can do like monster hunter but changed for the new 2.0 style". Why: playtesters did not engage with pets that work by themselves.
What is marked **Claude's call** below is mine and james has not seen it played. **Every number is a first guess.**

**Outside a run everything is [RANCH.md](RANCH.md)** (**Decided**, james, 2026-12-31): food, play things, clothes and the ranch itself. Skins, book and finding are **built, awaiting playtest**. The code is `subagent`, its numbers `SubagentTuning`.

## 1. What they are

Little clay creatures, knee high, two dots for eyes and a line for a mouth. Very eager. Each has one job, wears its gear on its body, and reports back at too much length.

- **The one that comes along is your equipment** (**Decided**, james), as in Risk of Rain 2: one ability, used with a key, then a wait. One comes along with each player. The others stay at the ranch, and go on expeditions for its timber from there ([RANCH](RANCH.md) §2a).
- **It does nothing by itself** (**Decided**, james: the old usage is scrapped). It follows, talks and waits to be called.
- **They get a little stronger at the ranch** (**Decided**, james, 2026-12-31; it was "never"): the play things you build raise all your pets, and a treat raises one for a run ([RANCH](RANCH.md) §4, §6). Pets have no levels of their own, and clothes and skins give nothing. What a run adds is gone after it (§2a).
- **All ten kinds are equal** (**Claude's call**). No kind is rare. Rarity is in skins, paint and clothes (**Decided**, james). The long hunt is for outfits ([RANCH](RANCH.md) §5).
- **It can't be hurt** (**Claude's call**). A pet that is knocked out would be a key that does nothing. It is never lost (**Decided**, james).

## 2. The kinds

Ten kinds (**Decided**, james, 2026-12-30), each one ability, after the equipment of Risk of Rain 2. **The pet turns into the thing:** every use is something to watch, not only damage. How each looks is in §2b. The names, numbers and everything about how they behave are **Claude's call**.

| Kind | On F | Where | Wait | Numbers |
|---|---|---|---|---|
| **Fork** | Splits into four small clays that swarm the wave and shoot, then pile back together | From the pet | 30 s | 8 s, 80 damage in all. They go for your crosshair's enemy first |
| **Rocket** | A pod far too big for it empties twelve homing rockets, and the recoil flings it back | From the pet, aimed | 45 s | 8 each, 3 to whatever else stands within 2. Never hurtful to players |
| **Storm** | Flies up, puffs into a thundercloud and drops one huge bolt | Over your crosshair's enemy | 30 s | 60 to it, 15 within 3 blocks, and those stand stunned for 2 s. A boss takes the damage and isn't stunned |
| **Dragon** | Swallows you, and you steer a fireball that bowls enemies and crates over, then bursts | You | 40 s | 4 s, 15 to each it rolls through, 35 within 4 at the end. Nothing hurts you inside |
| **Black Hole** | Curls up and collapses: drags in enemies, loose things and pickups, then spits it all out | Where your crosshair is | 45 s | 4 s, pull within 8, 30 when it spits. Pickups land at your feet with 12 bullets on top. Never items or weapons, nothing a player threw away, and bosses don't budge |
| **Delivery** | Waves in a vending machine that falls out of the sky, then hands out cans | At your crosshair | 50 s | 50 to what it lands on, then three cans of 2 hearts each. A real Sable body: grab it, throw it. Gone after 12 s |
| **Sawblade** | Curls into a saw you throw: it cuts through the wave and comes back | From you, aimed | 30 s | 16 blocks out, 30 on the way out and 30 on the way back |
| **Parry** | Darts in front of you as a shield. Time it right | You | 30 s | A window of 0.75 s. A catch takes the whole hit, gives back three quarters of the wait, and your next hit sets off all your on-hit items |
| **Sprout** | Plants itself and blooms: heals who stands near, and pulls a ghost back up | Just in front of you | 60 s | 6 blocks, half a heart a second for 8 s. One ghost for each branch, never in the finale |
| **Search** | Becomes a radar dish, and a pulse sweeps out and lights what is left to take | Above you | 60 s | The nearest three chests you haven't opened or shrines nobody has used, hidden ones too, for the whole party, until each is opened or used. Calling it again adds the next three |

- **Search carries what the Site Map did** (**Decided**, james, 2026-12-30: "remove our passive item that reveals chests and shrines on the map and move it to one of our new sub agents"). The passive item is gone. It is the one kind that wins no fight, so taking it is a choice.
- **Sprout is the one exception to how the dead wait** (PLAYING_TOGETHER): it stands up one ghost at the flower, with half health. Alone it only heals.
- **No kind takes you anywhere a branch doesn't want you.** The Dragon rolls on the ground, falls into gaps and ends at a locked door. The vending machine doesn't hold down a pressure plate. A puzzle never needs a Subagent.
- **Its hits count as yours** (**Decided**, james, 2026-12-27): you are the attacker in the damage pipeline, so your passive items work on them. What needs a certain weapon in your hand doesn't. Hits that come many at once roll for items less.
- **They hurt bosses, but only you open one.** `BossEntity.hurt` turns away the hit of any companion as the blow that opens it.
- **Two of the same kind in a party** each have their own wait.
- **The size of it:** a use should be worth about what a good grenade is, so that the key is a moment and not the build. Fights are not made harder because everybody has one.
- **What the ranch makes of them** (§2d): the numbers above are with an empty ranch.
- **What the old nine become** (profiles keep them): Scout is Fork, Torch is Dragon, Wizard is Storm, Medic is Sprout; Fetch, Carry and Distract are each Black Hole, and a second one is another kind in the same skin. Rocket and Search stay.

### 2b. Look, animation, effect and gear (**Claude's call**, built, awaiting playtest)

- **The gear says the kind from 20 blocks:** each has its own outline and one colour, used for its effects and its face beside the hotbar.
- **Every use is three beats:** a wind-up that shows what is coming (half a second at most), the thing, and a small silly landing back into the pet.
- **None of them looks like an enemy warning** (COMBAT §1): no orange, ground-wave blue, parry purple or white floor outline.

| Kind, colour | Gear it wears | Animation | Effect and sound |
|---|---|---|---|
| **Fork**, lime | A green headset and three tiny clay heads peeking out of a satchel | Shakes, stretches wide and pops into four, each half size with one piece of the headset. At the end they run into each other and are one, dizzy | A lime blink where they split and join, small lime tracers. Four little voices saying "on it" over each other |
| **Rocket**, red | A launcher pod wider than it is, on its back, with a helmet | Plants its feet in mid air, the lid flips up, it shudders through the volley and tumbles backwards | Smoke trails that corkscrew, small red bursts. A rapid row of pops |
| **Storm**, pale yellow | A yellow rain hat and a lightning rod with a copper ball | Shoots upward, puffs up, and is a grey cloud with its two eyes. Squeezes, and the bolt drops. Rains down as itself and shakes dry | The room dims for a beat, one thick forked bolt, a scorch star on the floor, sparks on the stunned. A crack and a long roll |
| **Dragon**, gold | A dragon hood with two horns and a little tail | Opens its mouth far bigger than itself, gulps, and swells into the fireball with its face on the front. After the burst both tumble out | A gold and white ball with a tail of embers, crates flying, a ring burst at the end. A gulp, a roar, a small burp |
| **Black Hole**, black with a pink rim | A ring like a planet's round its middle, tilted | Tucks in its arms and legs, spins faster and shrinks to a dot. Unfolds after the spit, cheeks puffed | A black ball with a pink rim, dust and debris spiralling in, everything leaning toward it, then one ring outwards. A rising suck, a moment of silence, "ptoo" |
| **Delivery**, mint | A courier cap and a phone nearly its size | Calls, nods, waves both arms like a marshaller, ducks | A shadow that grows, a mint vending machine with its face on the front, a dent and dust where it lands, cans rattling out. A doorbell, a whistle, a heavy clunk |
| **Sawblade**, silver | A sawblade on its back like a shield, and goggles | Curls up round the blade, hops into your hand, is flung. Catches itself back and wobbles | A silver disc with its eyes spinning in the middle, sparks on whatever it cuts, a thin trail. A whine that falls and rises again |
| **Parry**, teal and ivory | A round shield on one arm and a colander for a helmet | Darts in front and squares up, eyes narrowed. On a catch it bows. On a miss it peeks out from behind the shield | A small pane of hexagons for the window. On a catch a white flash, two ticks of stillness, and a gold glint on your weapon until the next hit. One bright clang |
| **Sprout**, pink and leaf green | A flower pot worn as a hat, with a bud in it | Digs in, sits, and the bud opens into a flower taller than you with the pet as its middle. Folds up and pulls itself out, muddy | Petals and pollen drifting down, a soft ring on the ground where it heals, a stem of light under a ghost who stands up. A chime that climbs |
| **Search**, amber | A dish on a stalk and earmuffs | Flies up, unfolds the dish over its head, turns once, listening | An amber ring sweeping out through walls, a pip and a short beam at each find. A ping, and a higher one for each find |

**Models** (one brief each, for the Blockbench queue, ENEMIES §8): the gear above, one `gear_<id>` set each in `art/scripts/subagents.py`; and as models of their own the thundercloud, the dragon fireball, the black ball, the vending machine with its can, the saw disc, the shield pane and the big flower. The Fork's four are the pet's own model at half size.

**Skin and clothes go along** (james, 2026-12-30): whoever dressed and painted theirs recognises it in the shape. The part of a shape that is the pet wears its skin, the rest keeps the kind's colour; the clothes sit where they can. The Fork's four wear everything but the name tag. Which shape has what is Claude's call:

| Shape | Its skin | Its clothes |
|---|---|---|
| Fork's four | all of them | hat, scarf, back |
| Thundercloud | its head, looking out of the front | hat, scarf, back |
| Fireball | its face on the front, in a pale rim | hat, scarf, back |
| Black ball | its face on the front, in a pink rim | hat, scarf |
| Vending machine | its head up top, the side stripes | hat, scarf, back |
| Can | its face, the label's bands | hat |
| Saw | the hub | none: it spins |
| Rocket | the body between nose and fins | none: too small, and the pet is there, dressed |
| Parry pane | the rim | none: it must be seen through, and the pet is there, dressed |
| Flower | the heart of each petal | none: the pet sits in it, dressed |

The dish of Search is gear, so the pet has it all along. Synced with the shape (`subagent/Shape`), for the eye only.

**Both views** (CAMERA §3): seen through your own eyes, the Dragon shows from behind for as long as it lasts, and the Parry's pane stays thin enough to see the hit coming.

### 2d. What the ranch makes better

[RANCH](RANCH.md) §4 says what a player gets. What it does to each ability, in code and with a test each (`SubagentBoostGameTests`). **Claude's call.** In brackets: nothing built, every play thing at level 3, and the most there can ever be.

| Kind | Punch | Size | Linger |
|---|---|---|---|
| **Fork** | Damage of a shot | Who they notice: 24, 27.6, 31.2 blocks | 8 s, 9.2 s, 10.4 s, the last two with one more shot from each clay. Whole use with Punch: 80, 94, 106 |
| **Rocket** | Hit 8, 8.8, 10. Splash 3, 3.3, 3.75 | Blast radius 2, 2.3, 2.6 | Fuel for 4 s, 4.6 s, 5.2 s |
| **Storm** | 60, 66, 75, and 15, 16.5, 18.75 beside it | 3, 3.45, 3.9 blocks | Stun 2 s, 2.3 s, 2.6 s. A boss is still not stunned |
| **Dragon** | Roll 15, 16.5, 18.75. Burst 35, 38.5, 43.75 | The burst: 4, 4.6, 5.2 blocks. The ball is no wider, so it fits where you do | 4 s, 4.6 s, 5.2 s |
| **Black Hole** | Spit 30, 33, 37.5 | It pulls from 8, 9.2, 10.4 blocks. The spit still reaches 5 | 4 s, 4.6 s, 5.2 s |
| **Delivery** | Landing 50, 55, 62.5 | It hits within 1.6, 1.84, 2.08 blocks. The machine is as big as ever | Stays 12 s, 13.8 s, 15.6 s |
| **Sawblade** | 30, 33, 37.5 each way | A bigger saw: cuts 0.7, 0.8, 0.9 to each side | Flies 16, 18.4, 20.8 blocks out |
| **Parry** | Gives back 75%, 83%, 94% of the wait. Never all of it | A bigger pane, with room for a friend within 1.5 and 3 blocks: their hits are caught too | 15, 16, 17 ticks |
| **Sprout** | Heals 1, 1.1, 1.25 a second | 6, 6.9, 7.8 blocks | 8 s, 9.2 s, 10.4 s |
| **Search** | | Three finds, then four from 15% on, never five | |

- **The wait** is shortened once, when F is pressed, so the face beside the hotbar, the pet itself and what a Parry gives back all count from the same number.
- **The boosts are the owner's,** worked out by the server when F is pressed. With a pet a friend lent you, your own ranch counts.
- **A bigger Black Hole is no worse beside a gap:** whoever only the bigger one reaches stops at an edge.
- **Parry at half the percentage** means whole ticks: railway level 1 gives it nothing, levels 2 and 3 one tick.

### 2a. What the run can add (**Proposed**)

Passive items that work on the Subagent, in the normal chests, so that it belongs to a build. Three to begin with:

- **Second Opinion:** every third use happens twice.
- **Background Task:** the wait is a quarter shorter.
- **Auto-approve:** below a third of your health it goes off by itself, if it is ready.

Their tiers and numbers go into COMBAT_AND_ITEMS when they are built.

## 3. The key, and how it gets around

- **F calls it** (**Decided**, james). F is Minecraft's own key for swapping hands, and in a run it does nothing, because the off hand is the wool's (COMBAT §2). So we add no key of our own: the server takes the swap as "use your Subagent". Whoever moved that key in the options has it there. In the hub F stays Minecraft's.
- **The wait is seen in two places:** its face beside the hotbar, on the side away from the wool, with the sweep of an item's cooldown; and the pet itself, which bounces and holds its gear up when it is ready. A use that can't happen (no enemy for the Scout, nothing to heal) costs nothing and it shakes its head.
- **The wait runs everywhere in a run** and starts ready in each layer.
- **In a run it flies round you like a drone in Risk of Rain 2** (**Decided**, james, 2026-12-30). Not at your shoulder: "too many things around the player model already our effects and item models". It keeps 3 to 5 blocks from you and above head height, drifts, and never sits between you and your crosshair. It flies through nothing solid, and pops to you when it is further than 16 blocks or has lost you. It needs no walking and no pathfinding in a run.
- **An aimed ability comes from where the pet is,** at what your crosshair is on (**Decided**, james). If the pet can't see that from its place, it first flies to where it can, for half a second at most.
- **An ability that is not aimed** goes off where it makes sense (**Decided**, james: "can just go off on there own or the pet repositions to be near you"). Round you: it darts to you first, and that is its wind-up. Anywhere else: where the pet is. The table in §2 says which.
- **At the ranch they walk and play,** and everybody sees everybody's: they live on the server ([RANCH](RANCH.md) §9, §13).
- **It is in nobody's way:** no shot, sword, door or pressure plate notices it, it pushes nothing, and nothing hurts it.
- **A few short lines**, over the hotbar. They can be hushed.
- **Animations:** all have `fly`, `ready` and `no`, and each ability has its own (§2b), in `art/scripts/subagents.py`. So does its effect: particles, a sound in `KcSounds`, and its models.

## 4. Earning one

**Decided** (james, 2026-12-31): you go after the kind you want, each kind has a quest at its own place in a world, and doing a quest again is how you get more skins. The quests themselves, their places and every rule below are **Claude's call** until played. Several kinds share a world until there are more layers.

**Everybody starts with no Subagent** (**Decided**, james). All ten are earned, the Fork first:

| Kind | World and place | Quest | Flourish |
|---|---|---|---|
| **Fork** | The Terraces, under the cherry trees west of the welcome arch | It split into four and three ran off to hide. Walk up to each | All three within 45 s of the first |
| **Sprout** | The Terraces, up the garden steps | Its flower bed is dry. Open three sluices, and the water finds its way down | All three open within 45 s |
| **Rocket** | The Sandbox, the dune by the combat shrine | A launcher: shove a heavy block onto the raised end of a seesaw, and it flies | It lands on the marked target |
| **Black Hole** | The Sandbox, the north dunes | It wants everything in one place: roll six marbles into its pit | No marble leaves the dunes' floor or is reset |
| **Delivery** | The Frontier, the general store to the gang's camp | A parcel, on horseback, through two marked rock arches, before it goes cold | With a third of the time left |
| **Sawblade** | The Frontier, the foot of the rock spires | Knock out the wedges under a log pile in the right order, and the logs roll into its cart | No wrong wedge |
| **Dragon** | Cold Storage, the cocoa hut to the high street | Carry a flame and light the beacons. The wind has it in the open, walls keep it | The flame never goes out |
| **Storm** | Cold Storage, the whaler | Climb the rigging and raise a rod on each of the three masts | Nobody falls from the rigging |
| **Parry** | The Fine Print, by the inkwell | A paper catapult flings ink at it. Hit five blots back in a row | Five without one miss at all |
| **Search** | The Fine Print, both pages | Follow Claude's pencil notes in the margins to three torn pages | Within two minutes |

**Rules for every quest**

- About 2 to 4 minutes. One player can do it. It needs no movement item, no branch tool and no Subagent.
- It can't be lost for good: what goes wrong can be tried again at once.
- **One quest in a layer,** and it is always there. The Terraces has two, Fork's and Sprout's: **somebody in the party without a Fork gets the Fork's** (**Decided**, james). Else, as everywhere, the kind somebody in the party wants (the first in the party goes first), else one most of them lack, else any.
- **Several in one run** (**Decided**, james): each layer is its own quest, so a first run can earn the Fork on layer 1 and one each on layers 2 and 3. Each is yours once that layer's last boss falls, and waits in its bundle at the ranch.
- **The wanted board** is in the rancher's book: every kind, where it lives and a line of how. Click **Wanted** on one.
- **Won, it walks with the party** in its bundle, and can be borrowed for the rest of the run by a click.
- **Beat the layer's last boss and it is yours,** for everybody in the party, each in a skin of their own. A skin you don't have of it yet, so doing it again collects them. The flourish rolls the skin twice and keeps the rarer.
- A run lost before that boss keeps nothing (open question for james: should a won quest be kept?).
- It stays in the main area, apart from paths, chests and the monument. A physics thing in it has a reset.

**Built** (`subagent/Lost`, `subagent/quest`): a quest is one class, `<Kind>Quest`, and its place is `site.quest("<kind>", home, marks...)` in its level. What is true of each one is written under "As built". A world whose quests are not built keeps the older corner tasks: five flowers, a sandcastle, a letter, five fires or waiting, found by chance in one layer in two or three. When all ten are built, those go.

- **The director** hears that it was helped (`Happening.HELPED`).
- **Playground:** board *A LOST ONE*, a button for each quest.

### As built

**Fork** (`ForkQuest`, `rooms/content/onboarding/ForkHides`; no person has played it). The lost one stands on the lawn west of the arch, in sight of the road up from the gate. Three little ones hide within 12 blocks of it, behind hay bales, a barrel and an azalea. One squeaks and puffs lime every 3 s, so it can be found by ear and eye. Coming within 2.2 blocks finds it, whether or not the big one was spoken to, and it hops back to its side. Nothing is clicked and nothing can go wrong.

**Delivery** (`DeliveryQuest`, Claude's call, numbers first guesses). The lost one stands on the general store's walk beside the parcel (a tied green bundle); click it to take it. It stays warm 60 s. Ride under both arches with red flags, in either order (the south-west fin and the west wall), then up to the gang's camp; arches and camp count only on a horse. The action bar counts down, and a pale pillar stands over what is still to do. Cold, a fresh parcel is at the store. Flourish: 20 s or more left.

**Sawblade** (`SawbladeQuest`). The log pile and its cart are at the foot of the rock spires. Click a wedge and its pile rolls into the cart. The rule is shortest pile first; the lost one and a board say so. Three loads of three, four and five piles, in an order that differs from run to run. A wrong wedge and the load is stacked anew. Flourish: no wrong wedge.

**Rocket** (`RocketQuest`, south-east of the combat shrine). An iron block lies on a deck beside the raised half of a seesaw. Pushed off it onto the plank, it flings the rocket east: the further from the hinge, the further it flies (the deck's stripes match three rings in the sand). Any throw wins; the white ring is the flourish. Too near the hinge (under 0.6 blocks) does nothing. Iron that lands in the sand comes back by itself after 3 s, and a glowing block resets everything. The flight follows a set arc, not the plank's own physics.

**Black Hole** (`BlackHoleQuest`, a hollow in the long dune, east of the north door). Six glass marbles are pushed into a pit one block deep, which swallows each. A marble that leaves the hollow's floor, or a press of the glowing block after one was moved, costs the flourish. So does walking more than 60 blocks away with a marble moved, since they then go back to their places.

**Parry** (`ParryQuest`, `rooms/content/fine_print/QuestPlaces`). A card mat and a paper catapult on the sheets east of the inkwell. Standing on the mat is all it takes: the arm creaks and spits black ink for 0.8 s, then a blot flies at where you stand, 7 blocks a second. Any weapon or a bare hand sends it back. A blot that hits you or gets past is a miss: the row starts again and the flourish is gone. Leaving the mat starts the row again without a miss. The blot is black, a stand-in (`InkBlotEntity`) until it has a model.

**Search** (`SearchQuest`). A pencil note is a lectern, a torn page a white scrap with a sheet of paper floating over it. A note says where the next page blew, and pencil dots lead the way to it. Walking up to a note reads it and onto a page picks it up; a click does too. Each page leaves the next note beside it: east past the chess board, north-east behind the castle, then north-west. The two minutes of the flourish count from the first note.

**Dragon and Storm, Cold Storage** (`DragonQuest`, `StormQuest`, places in `ColdQuests`; no person has played them).

- **Dragon.** A stove by the cocoa hut and four beacons along the high street, to the east. The wind comes from the north: 5.5 s of lull, then 3 s of gust. Full, the flame lasts 2.5 s of gust in the open and grows again behind a wall (7 blocks to the north) or under a roof (6 up). Seven board windbreaks stand along the way, with boards on the ground where it is safe. The flame rides beside the carrier's right hand, shrinks as it weakens, and leans and streams south when the wind has it. A line over the hotbar shows its strength and which of the four it is: out of the wind, open, a gust is coming, the wind has it. Walking up lights a beacon. A flame gone out is had again by walking up to any fire that burns.
- **Storm.** The whaler's three masts, each the same way up: a ladder to the first yard, a plank out to a post, its ladder to the second yard, a plank back and a ladder to the mast head, where a click on the copper raises the rod. A drop of more than 4 blocks sets the climber back on the last boards, unhurt, and ends the flourish. A raised rod gives 12 s of slow falling for the way down. The lost one sits on the deck by the gangway.

**Sprout and the wanted board** (built, no person has played or seen them). Sprout: garden steps on the south-east lawn of The Terraces (`SproutGarden`), a cistern, three troughs and a dry bed. Each sluice has a lever (the gate takes the click too) and can be shut again; water reaches as far as the sluices are open from the top, and all three make the bed bloom. The 45 s of the flourish run between the first and the last of the three open sluices, so shutting and opening them again is another try. It is likely shorter than 2 minutes. The board is the page Wanted of the rancher's book; **Wanted** again takes the choice back.

## 5. Skins

- **Twelve skins,** on every kind. Common (55%): Clay, Cream, Terracotta. Uncommon (30%): Copper, Moss (only on The Terraces), Sand (only in The Sandbox). Rare (12%): Paper, First Draft. Legendary (3%): Starry.
- **Three are earned** as paints for any of them: Gold (win a full run), Wool (finish every branch), Magma (win a full run on Meltdown). An album in the rancher's book shows what is missing.
- **Tricks** (**Built**; `Herd.One#trick`). One that has been along for a whole run waves, and one that has won a run with you spins. Tricks are for show.
- **Its record.** The book writes down for each one how many runs it was along for to their end, how many were won, and how often you called it in runs that count.

### 5b. Clothes and outfits

[RANCH.md](RANCH.md) §5: five outfits in three tiers, twelve plain pieces, dyes for each pet, all from the ranch's sewing room (RANCH §15). Looks only. `Outfit` is what one wears, `ClothesCut` how it is sewn and dyed; whatever a pet turns into carries both (`Shape`). A whole Grand outfit gives its ability a theme (`GrandLook`), which keeps to §2b: a new ability gets it by itself if its shape is a `Dressed`.

## 6. The ranch

[RANCH.md](RANCH.md): what you do there, what your pets do there, and how it works in a party. The errands, boards and wardrobe of 0.2.4 are gone (RANCH §10). The meadow, barn, house and grounds stay (`HubRanch`, `RanchBarn`, `RanchHouse`, `RanchGrounds`, `RanchLand`).

## 7. How 2.0 gets built

Each step is a pull request that works alone and has a button on the playground's board SUBAGENTS.

1. **The key and one ability.** **Built** (0.2.4): F in a run, the face beside the hotbar, flying round you like a drone. A kind is 2.0 once it has an `Ability` in `SubagentKind`: then it flies (`SubagentEntity#soar`), and F is its key (`Subagents#use`, from the swap of hands).
2. **A first set of nine abilities.** **Built** (0.2.4) and replaced by step 4. The Site Map is gone; `SiteLoot#find` keeps what was found, as run facts.
3. **The old usage goes.** **Built** (0.2.4): no more jobs, health or being knocked out. What a Carry of an earlier version held in a saved run is put back into its owner's pack when the run goes on.
4. **The ten** (§2, §2b). **Built, awaiting playtest** (0.2.4): one class for each (`ForkSwarm`, `RocketBarrage`, `StormBolt`, `DragonRide`, `BlackHole`, `DeliveryDrop`, `SawbladeThrow`, `ParryGuard`, `SproutBloom`, `SearchPing`), gear, animations and prop models from `art/scripts/subagents.py`. Playground, board SUBAGENTS: a **Call** button for each, **Next skin** and **Next outfit**, **Small fight**, then F. Tests: `SubagentTestsA`, `SubagentTestsB`, `SubagentLookTests`. **Not covered by a test:** Search finding something, lifting a ghost, picking up a can, a Storm on a boss. **No person has seen any of it.**
   Short of §2b: sounds and particles are Minecraft's own; the room doesn't dim or fill out every beat; the Fork's four each wear the whole headset.
   As built: the Dragon bursts early when stopped dead, also against a plain wall. A Parry also stops further hits in the same window, but not burn ticks. A Black Hole or Sprout with nothing to do costs nothing.
5. **Finding**, the older corner tasks. **Built** (0.2.4), being replaced by the quests of §4.
6. **The ranch** is [RANCH.md](RANCH.md). It replaced the one of 0.2.4; the dummy, the book and the outfits were kept (its §10).
7. **Items for it** (§2a), if james says yes to them.
8. **The director** (§8a).

**Whoever owns Subagents keeps all of them.** A kind that was super rare is a kind like the others.

## 8. For whoever works on it

- **A new kind** is one line in `SubagentKind`, its ability, and a bone `gear_<id>` in the model. More than one bone: `gear_<id>_2`.
- **The model** comes from `art/scripts/subagents.py`, which paints the skins (each shape once per skin, `textures/entity/subagent/<shape>/`) and also writes what Blockbench would export (`--check` compares that with the Token). A new skin is one line there and one in `SubagentSkin`.
- **`KcEnemyEntity.distract(lure, ticks)`** is open to others: an enemy that isn't doing anything stands and looks at the lure.
- **A new piece of clothing** is one line in `Clothes` and its blocks in `client/ClothesArt`: it is made of a few of Minecraft's own blocks squeezed small, so it needs no model.
- **A new world** gets an outfit, its cloth and crest, and a wild grove with a find, a food and a dish ([RANCH](RANCH.md) §2, §2b, §5).
- **Tests:** `SubagentGameTests`, `RanchGameTests`, `RanchBuildGameTests`, and with a real client `KC_SELFTEST_ONLY=subagents`, `ranch`, `book`, `materials` and `lost`. `runRunSelfTest` helps every lost one it meets, and counts what came home and the timber paid (expeditions, so a fight must have been won). With 2.0 the robot presses F in every fight, and the playtest stats count calls and their damage for each kind ([dev/PLAYTEST_STATS](dev/PLAYTEST_STATS.md)).

### 8a. The director (**Proposed**)

He learns who called which kind and what it did, as a `Happening`. That is enough for him to talk about it. Cards for later, each to be written in AI_DIRECTOR when it is built: he calls one by its name tag, he gives it a task of his own so that its wait is longer once, he takes it and the party gets it back in a short side room. None of them takes it away for good.
