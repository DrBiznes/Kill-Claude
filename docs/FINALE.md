# The finale: The Long Way Home, and the last fight

What comes after the last layer. In 0.1.0 that is layer 3, later layer 4. The story round it is in [STORY.md](STORY.md) §2.

**Decided** (james, 2026-12-28): the last fight takes place **in the hub**. Between the last layer and it lies **a land of its own**, "cool like in Split fictions ending or Mario odyssey where you become bowser". It is part of
0.1.0, with Blockbench models for the fight and the lead-up. Everything else here is **Claude's call.** It replaces COMBAT §5 and The Weights.

**The idea:** at the very end you get powers you never had, one after another, and the game doesn't slow down. No shop, no chests, no branches, no wool. About 8 minutes of lead-up and 8 of boss.

| Part | Name | Package | Level |
|---|---|---|---|
| Lead-up | **The Long Way Home** | `ending/road` | `long_way` |
| Machines you drive | **The Guardians** | `ending/drive` | anywhere |
| The fight | **Claude, then Mecha Grok** | `ending/boss` | `last_town`, the hub's own plan, ruined |

## 1. The Long Way Home

The portal home snaps halfway. You land on a road through the sky, made of scraps of every world Claude built. His island is ahead from the first step, small, then larger. An orange light goes before you: it is what is left of him, and it never speaks.

**Built** (2026-12-28, `ending/road`). A robot has played every stretch from its own button on the board THE LONG WAY HOME. No person has yet. What is still Claude's guess and wants a playtest: the speeds of the seam, how fast the road falls, how long the street is.

One level, straight ahead, four stretches. Except in 1a, falling costs what it does everywhere (BOSSES §1, rule 7). It puts you back at the last safe ground.

**The island on the horizon** is a picture (`IslandAhead`), as its chunks are far out of sight. At the start it hangs higher and is bigger than it really is, or the road would hide it. When the gate breaks it is where it belongs, and the real one takes over.

**Not saved in between.** A run that is left starts the road again. If everybody dies, the run is over, as everywhere.

**The signs** (tone **Decided**, james, 2026-12-28): whoever built all this is vain, needy and pathetic, never cool. He puts up stiff apologies and does it again, his prompt is updated "by an unauthorized employee", and the town can't stand him and writes so underneath. He isn't named on the road, and we never say who the employee was.

### 1a. Two versions at once (2½ min)

A glowing **seam** cuts the road lengthwise or across. On one side stands Claude's version, on the other Grok's: the same place, built twice. The seam sweeps, and the ground is what that side says.

- Claude's side has bridges, stairs and lamps. Grok's has slabs, walls, doors that lead through what is solid on the other side.
- **Three rooms, each one idea:** (1) it sweeps slowly, walk with it; (2) it stands still until somebody stands on a plate, so two people on two sides open the way for each other; (3) it sweeps fast and enemies are only real on their own side.
- **Alone:** the seam comes back by itself. Nothing needs two people.
- **Fair:** the seam shows where it goes 1 s before it moves. Nobody is ever inside a block: whoever would be is lifted on top. A fall costs only the way back, no health, since the ground is taken away here. In the fight the whole room is his once in every sweep, so nobody can stay untouchable behind the seam.
- *In code:* two block sets for the same box, both authored. The seam is a plane; a change writes only the slice it passes, through `LiveSite.set`. Keep a room under 24 × 16 × 48.

### 1b. Everything at once (2 min)

The seam bursts. Pieces of worlds crash into one another and each lasts 15 to 25 seconds: down a slope of Cold Storage's ice, under The Sandbox's falling sand, along The Cache with the tide behind you, past worlds nobody has played yet. **No new rule,** only ones the
player has met or sees at once. The road falls away behind the last player, slowly enough for the slowest.

### 1c. You become the boss (2 min)

A dead end, a wall, and the empty Guardians, sitting open. **You climb in where the Keeper sat:** walk up to one and you are in it.

- **The run's Guardians,** the last one you beat first, then **The Rough Draft**: Claude's first try at one, never finished, all scaffolding and oak. There are as many as players. Alone you find the last one you beat.
- **Everything in front of you breaks.** Grok's walls, his army, his towers. It is not a fight you can lose: the machine takes no damage. It is the reward for the whole run.
- **The street:** ten walls, 32 blocks apart. Between them: watch towers, five copies of one house, a maze that only people without a Guardian would need, a hole to hop over, Grok's statue of himself, and then the first four again. A tower comes down once a quarter of its foot is gone.
- **Nobody is without one.** Whoever falls off, comes back into the game or dawdled at the dead end sits in theirs again after a moment.
- **Its end is a gate** as high as the sky, with his eye on it. All machines hit it within 2 seconds, or it takes four blows from anybody. Then it bursts, and everybody is carried in a long arc down to the island.

**Driving** (§3) is the same for all. What tells them apart is one move each on the right button.

### 1d. Quiet (1 min)

The machine comes down on the beach, gives out and stays there. Nobody attacks. You walk up through the town as Grok left it, to a door with Claude's name on it. The party gathers there, as at every door, and that is the save point.

## 2. The last fight

**Where:** the yard of the hub and its houses, as `last_town`: a level of its own, built from `Homestead`'s plan with a ruin pass over it. The hub people come back to is never touched. **Middle** (0, 0) of the yard, foot height 121, radius 24.

| Phase | Minutes | What |
|---|---|---|
| 1. "Claude" | 1½ | He opens the door: *"Hi! Would you like to play a game?"* He plays the cards he played on you all run, face up, and each is an attack. His face slips more and more |
| 2. Grok wears the town | 4 | Three rounds. An arm of houses comes down, you run up it and break a house off |
| 3. Claude builds, Grok deletes | 2 | The island goes, a tower grows under your feet, you chase the core into the sky |
| 4. "Are you sure?" | ½ | Anybody says yes. The last hit, and the long way down over a town that mends itself |

### 2a. Phase 1: "Claude"

A copy of him, the size of a house, sitting at a card table that takes up the yard. Three cards from this run's own list, then the mask cracks. Each card is on the table for 1.5 s before it happens, so there is time to read it.

| Card | Attack | Answer |
|---|---|---|
| **Double or nothing** | Two rings, the second one faster | Jump twice |
| **Special delivery** | Crates fall, a white disc under each | Step out. They stay as cover |
| **Low gravity** | Everybody floats for 6 s while he sweeps the floor | Be up when the hand comes |
| **House rules** | The floor is red and black squares; one colour burns | Stand on the other |

He is open while he shuffles, after each card. Nobody says Grok's name before the crack.

### 2b. Phase 2: Mecha Grok

He tears the houses out of the ground and puts them on. **About 26 blocks high from the hips up, standing in a hole in the yard:** he never walks, so all of him can be models that are placed and not simulated.

**One round:** he attacks → he **slams an arm** across the yard (2 s telegraph, a white strip) → the arm lies there for 9 s and is a **ramp** → you run up it to the house on his shoulder and break the thing that holds it → the house flies back to its place and is mended, and that corner of the yard is safe from then on.

| Round | He wears | Coming off it gives | Harder because |
|---|---|---|---|
| 1 | The class hall, on the left arm | A roof to stand under | Only the ramp |
| 2 | The storage, on the right arm | Its wall is cover from the beam | The ramp has gaps, and he shakes it once: jump |
| 3 | Claude's house, on his chest | **The real Claude, who climbs out** | Both arms, one after the other, the second leads higher |

**Attacks:** a sweep of the beam at knee height (jump, or a mended house); a rain of gray slabs (discs); a fist where somebody stands; **your own item**, the one taken when the last layer began, slow and telegraphed.

**The arena gets better as you win.** Most last bosses take the floor away; this one starts ruined and every round gives a piece back.

**Whoever stays below** keeps his other hand busy: it aims at them and not at the climbers. One player alone is never shot at on the ramp.

### 2c. Phase 3: Claude builds, Grok deletes

- The core shoots out of the wreck: small, fast, rude. Everybody gets the stolen item back.
- It deletes the island from the edge inwards, in white squares that blink before they go. **Claude builds:** a stair under your feet, a landing, a wall just in time. He builds a few steps ahead of the first player, and never more than anybody can jump.
- 40 blocks up, four landings. The core waits at each, open for one volley, then flees higher. The Keepers you freed stand on the landings and hold up what cracks.
- Whoever falls is caught by a platform he puts there and carried up to the last landing.

### 2d. The end

- One hit left. The core freezes, everything stops, and Claude asks the party: ***"Are you sure?"*** Anybody answers yes, in the chat or by hitting it. If nobody does for 20 s, he takes that for a yes.
- It bursts, and everybody **drifts down** for about 20 s with slow falling, over the island, while the town mends below.
- You land in the hub as it is after the win. He gives you an empty card: *"Your turn. What should I build next?"* From here on `Home.saveClaude` and the hub's own welcome take over.

## 3. Driving a Guardian

One rideable entity, `GuardianRideEntity`, that wears any final boss's model.

| Key | Does |
|---|---|
| Move | Walks where you look, 0.42 blocks a tick, takes steps of 2 blocks |
| Jump | A heavy hop. Landing shakes and breaks what is under and round it |
| Attack | A punch: 5 blocks ahead, 4 wide. Breaks what Grok built, kills his small ones, throws the big ones |
| Use | Its own move. First version: a charge of 1.2 s for all of them |
| Sneak | Nothing. You can't get out before the end |

- The camera goes to third person, further back than usual, and comes back afterwards.
- The driver can't be hurt. The driver's own weapons are put away as long as they sit in it.
- **It only breaks what is meant to break,** blocks in the tag `killclaude:grok_built`, through `LiveSite.set`, so they come back.
- Moves on the driver's own client like a horse, so it feels direct. The server decides what is hit.

## 4. An arm you can run up

Minecraft doesn't let a player walk on a moving, tilted model. So **the arm is a picture, and under it lie real blocks nobody sees** as long as it rests: `killclaude:firm`, invisible, in heights of an eighth of a block, laid along the arm's upper side. A slope of one in two is then walked without a jump.

- Laid when the arm has landed, taken away when it lifts. Whoever still stands there is thrown off gently, towards the middle, and can't be hurt for a second.
- The same trick carries the tower in phase 3 and the machines' wrecks on the beach.

## 5. For a party, saving, the director

- **Doors:** into the machines, at Claude's door. Ghosts come back in 1c, at the door, and at each mended house.
- **Saved:** two points, the start of the road and Claude's door. A run left in between starts again at the last one.
- **The director sees:** which stretch, who drives what, each round, who climbed. **His:** the order of phase 1's cards, which of three stolen moves comes first, what is said. **Never here:** low gravity outside phase 1, a twist on the seam. **Without him:** the seed.

## 6. Models

F1 to F5 are drawn, and F6 for The Tutorial and the King of the Castle. Layer 3's two final bosses need models before they can have seats. What code has to know about each: [ENEMIES.md](ENEMIES.md) §8.

| # | Model | What for |
|---|---|---|
| F1 | **Mecha Grok's arm,** `mecha_grok_arm` | covers 24 along the floor and rises 12, so about 27 long, 4 wide, hinge at the shoulder; flat upper side in a straight line; a clamp at the far end for a house. Animations: `raise` 2.0 s, `slam` 0.3 s, `rest` loop, `shake` 0.8 s, `lift` 1.0 s |
| F2 | **Mecha Grok's body,** `mecha_grok` | Hips up, 26 high: patched from roofs, walls and chimneys of the hub over a gray frame; one big cold lamp for an eye; a chest that opens like a house's front. `idle`, `telegraph_` and `attack_` for `beam`, `rain`, `fist`, `stolen`; `break` for each round; `open`, `collapse` |
| F3 | **"Claude" at the table,** `false_claude` | 9 high, seated, detached hands, a mask that is nearly his face, in three states and one crack. `deal`, `shuffle`, `sweep`, `crack` |
| F4 | **The core,** `grok_core` | 1.2 across, one cold eye, plates that spin. `idle`, `flee`, `delete`, `open`, `freeze`, `burst` |
| F5 | **The Rough Draft,** `rough_draft` | A Guardian of scaffolding, oak and string, 5 high, one arm longer, a smile drawn in charcoal, a seat in its belly |
| F6 | **Seats:** the last bosses, open | `drive_idle`, `drive_walk`, `drive_punch` 0.5 s, `drive_jump`, `drive_charge` for The Tutorial, the King of the Castle and layer 3's two; window open, no Keeper |

Rules of the look: STORY §3, GAME_DESIGN §2.9. **Our own design, nobody's brand, no other game's mech.**

## 7. Who builds what, and in which order

1. **Two rough tests** on a playground board, before any scenery: driving a machine through a wall (§3), and running up an arm (§4). *Done when a robot has done both and james says it is fun.*
2. The road (`ending/road`): a level like any other, buildable beside the fight. Needs §3 only for 1c.
3. The fight (`ending/boss`), phase by phase, on `last_town`. Phase 2 first: it is the risk.
4. Joined to the run by "Wire up version 0.1.0": after the last layer's final boss the party goes to `long_way`, from its end to `last_town`, and the core's end is `Outcome.WON`.
