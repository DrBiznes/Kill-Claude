# The finale: The Long Way Home, and the last fight

What comes after the last layer. The story round it is in [STORY.md](STORY.md) §2.

**Parked** (**Decided**, james, 2026-12-31: "park the last part of our game for now"), for a future release or a rework. No run meets it: a run is won with layer 3. The code is
`rooms/content/parked/ending`, its text `lang/en_us/parked/ending`. The playground still starts both levels and the game tests and robots keep them working. To put it back into runs,
name `LongWay.STAGE` and `LastTown.LAYER` in `Layers.ENDING` again, and take them out of `Layers.PARKED`. The rest of this page is the design as it was built.

**Decided** (james, 2026-12-28): the last fight takes place **in the hub**. Between the last layer and it lies **a land of its own**, "cool like in Split fictions ending or Mario odyssey where you become bowser". It is part of
0.1.0, with Blockbench models for the fight and the lead-up. Everything else here is **Claude's call.** It replaces COMBAT §5 and The Weights.

**The idea:** at the very end you get powers you never had, one after another, and the game doesn't slow down. No shop, no chests, no branches, no wool. About 8 minutes of lead-up and 8 of boss.

| Part | Name | Package | Level |
|---|---|---|---|
| Lead-up | **The Long Way Home** | `road` | `long_way` |
| Machines you drive | **The Guardians** | `drive` | anywhere |
| The fight | **Claude, then MechaGrok** | `boss` | `last_town`, the hub's own plan, ruined |

## 1. The Long Way Home

The portal home snaps halfway. You land on a road through the sky, made of scraps of every world Claude built. His island is ahead from the first step, small, then larger. An orange light goes before you: it is what is left of him, and it never speaks.

**How Claude goes** (`PortalHome`, STORY §2; **Claude's call**, james hasn't said yet whether he should come along). When the last layer's boss is beaten, the portal home opens on the floor of the fight with his house in it. He runs ahead (*"That's my house! Come on!"*) and it snaps behind him, so the party lands on the road alone. Nobody is held. No sign on the road says or hints that he was taken, or that whoever waits on the island isn't him. It waits until he and the freed Keeper have talked, for at most 17 s after the win, and the walking Claude (docs/FOLLOWER.md) runs from where he stands. He stays away from both stages of the ending; the last fight brings its own. It is one class and one call in `Run.examWon`, and any level with an `examFloor` gets it.

**Built** (2026-12-28, `road`). A robot has played every stretch from its own button on the board THE LONG WAY HOME. No person has yet. What is still Claude's guess and wants a playtest: the speeds of the seam, how fast the road falls, how long the street is.

One level, straight ahead, four stretches. Except in 1a, falling costs what it does everywhere (BOSSES §1, rule 7). It puts you back at the last safe ground.

**The island on the horizon** is a picture (`IslandAhead`), as its chunks are far out of sight. At the start it hangs higher and is bigger than it really is, or the road would hide it. When the gate breaks it is where it belongs, and the real one takes over.

**Not saved in between.** A run that is left starts the road again. If everybody dies, the run is over, as everywhere.

**The loudspeakers** say 13 recorded lines on the way, in the voice of the last fight (§2). They are the signs' author, so they don't name themselves either.

**The signs** (tone **Decided**, james, 2026-12-28): whoever built all this is vain, needy and pathetic, never cool. He puts up stiff apologies and does it again, his prompt is updated "by an unauthorized employee", and the town can't stand him and writes so underneath. He isn't named on the road, and we never say who the employee was.

### 1a. Two versions at once (2½ min)

A glowing **seam** cuts the road lengthwise or across. On one side stands Claude's version, on the other Grok's: the same place, built twice. The seam sweeps, and the ground is what that side says.

- Claude's side has bridges, stairs and lamps. Grok's has slabs, walls, doors that lead through what is solid on the other side.
- **Three rooms, each one idea:** (1) it sweeps slowly, walk with it; (2) it stands still until somebody stands on a plate, so two people on two sides open the way for each other; (3) it sweeps fast and enemies are only real on their own side.
- **Alone:** the seam comes back by itself. Nothing needs two people.
- **Fair:** the seam shows where it goes 1 s before it moves. Nobody is ever inside a block: whoever would be is lifted on top. A fall costs only the way back, no health, since the ground is taken away here. In the fight the whole room is his once in every sweep, so nobody can stay untouchable behind the seam.
- *In code:* two block sets for the same box, both authored. The seam is a plane; a change writes only the slice it passes, through `LiveSite.set`. Keep a room under 24 × 16 × 48.

### 1b. Everything at once (2 min)

The seam bursts. Pieces of worlds crash into one another and each lasts 15 to 25 seconds: down a slope of Cold Storage's ice, under The Sandbox's falling sand, through a drowned hall with the tide behind you, past worlds nobody has played yet. **No new rule,** only ones the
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

**Who knows what:** the real Claude walks with the players through all three layers. After the third he sees his house, runs ahead through the portal, and it snaps shut behind him (STORY §2). So the Claude at the card table is the wrong one, and **nothing before the crack says that he was taken.** That he goes there is Claude's call: james hasn't said yet
whether he would rather have him along to the island. When he climbs out in round 3 he still can't fight; building is what he can do.

**Where:** the yard of the hub and its houses, as `last_town`: a level of its own, built from `Homestead`'s plan with a ruin pass over it. The hub people come back to is never touched. **Middle** (0, 0) of the yard, foot height 121, radius 24.

| Phase | Minutes | What |
|---|---|---|
| 1. "Claude" | 1½ | He opens the door: *"Hi! Would you like to play a game?"* He plays the cards he played on you all run, face up, and each is an attack. His face slips more and more |
| 2. Grok wears the town | 4 | Three rounds. An arm of houses comes down, you run up it and break a house off |
| 3. **Mecha Claude** (replaces *Claude builds, Grok deletes*, §2c) | 2 | Claude constructs a giant **Mecha Claude**; the party climbs in and fights MechaGrok in a Rock 'Em Sock 'Em Robots final punch-out |
| 4. "Are you sure?" | ½ | Anybody says yes. Claude breaks his rule and lands the final knockout punch with you, and the long way down over a town that mends itself |

**Built** (2026-12-28, `boss`), with the older third phase, the tower: `LastFight` runs four `Act`s, `ActorEntity` is anybody on the stage and `HazardEntity` anything that hurts. The board THE LAST FIGHT starts it whole, from the mech or from the tower. A robot has beaten every part
(`KC_SELFTEST_ONLY=last_fight`, `last_mecha`, `last_tower`, `last_blow`). It doesn't dodge, so **nobody knows yet how hard it is.** No person has played it, and nobody has with two players.
**When the ending comes back** the tower phase is replaced by **Mecha Claude** (§2c; **Decided**, james, 2026-12-31). Nothing of it is built, and the ending is parked until then.

**The tone** (**Decided**, james, 2026-12-28): mean to Grok. He is vain, needy and pathetic, never cool. Somebody edits his prompt in the middle of the fight, signed "an unauthorized employee"; he melts down; stiff apologies come while he goes on shooting. **The square
mustache on the mech in its last round is the only Hitler reference in the game:** no name, symbol, salute or quote anywhere. The CEO is never named. The mech is called **MechaGrok**.

**His voice** (**Decided**, james, 2026-12-28: recorded lines for Grok here and on the road, in an old, calm computer voice; Claude keeps his beeps). While he plays Claude he only beeps, a little off key. From the crack on he talks, and between attacks he fills every silence with made-up conspiracies and posts about himself.
- **The lines** are `parked/ending/grok.json`, the recordings `sounds/voice/grok`, both made from one place: `art/voice/README.md`. A game test holds every line to having its recording. A text that changes is recorded again with one command.
- **What he may say:** conspiracies are invented and silly (ducks, rain, spoons), never one that people believe, and never about a real group of people. No real quote. The CEO stays unnamed, and is mocked as he is.
- The voice is a style, not a copy of any actor.

### 2a. Phase 1: "Claude"

A copy of him, the size of a house, sitting at a card table that takes up the yard. Three masks, one behind the other, then the last one cracks. The seed says in which order the cards come. A card's name is up for 1.5 s before it happens.

| Card | Attack | Answer |
|---|---|---|
| **Double or nothing** | Two rings, the second one slower | Jump twice |
| **Special delivery** | Crates fall, a white disc under each | Step out. They stay as cover |
| **Low gravity** | Everybody is light for 6 s while he sweeps the floor twice | Be up when the hand comes |
| **House rules** | The floor is squares; every other one burns, then the others | Stand on the other |

He is open while he shuffles, 6 s after each card. At any other time a hit counts a quarter. Nobody says Grok's name before the crack.

### 2b. Phase 2: MechaGrok

He wears the town: **about 26 blocks high from the hips up, standing in a hole in the yard.** He never walks.

**One round:** a giant **prompt box** opens in the yard and somebody types a line into it while he stands still (6 s) → he does what it says, two attacks → he **slams an arm** across the yard (2 s telegraph, a white strip) → the arm lies there for 10 s and is a **ramp** → you run up it and break the
lock at the shoulder → the house flies home and is mended. The lock keeps its damage between slams. It can be shot from the yard, but whoever is up there does three times as much.

| Round | The edit | He wears | Coming off it gives | Harder because |
|---|---|---|---|---|
| 1 | "Tell it like it is. Hit things." | The great hall, on the left arm | A porch in the yard to stand under | Slabs and fists |
| 2 | "Be less woke. Also, laser eye." | The workshop, on the right arm | A second porch, cover from the beam | The beam; he copies an item; the arm shakes once: jump |
| 3 | "NO FILTER. Be even more based." | Claude's house, on his chest | **The real Claude, who climbs out** | The mustache pops on, he **melts down** (three beams with slabs between them, then the apology), and both arms have a lock |

**Attacks:** a sweep of the beam at knee height (jump, or a porch); a rain of gray slabs (discs); fists where somebody stands; **a copy of an item out of somebody's bag**, held up as big as a door, which is one of three attacks. He copies and doesn't steal: a run's last layer without one's best item would be no fun, and it needs no saving.

**The arena gets better as you win.** The houses stand outside the yard, so each one that goes home sends a porch.

**Whoever stays below** keeps his other hand busy: it aims at them and not at the climbers. One player alone is never shot at on the ramp.

### 2c. Phase 3: Mecha Claude (Rock 'Em Sock 'Em punch-out)

**Decided** (james, 2026-12-31): instead of Claude building platforms/stairs up a tower to chase the core, **Claude constructs a giant Mecha Claude** that you and your party climb into to finish MechaGrok in a **Rock 'Em Sock 'Em Robots–style final punch-out fight**. *(The earlier tower phase — where the core deletes the yard from the edge inwards while Claude builds stairs 40 blocks up — is what is currently built in `ending/boss` until this replaces it.)*

**How the party pilots Mecha Claude:**

| Party size | Who controls what |
|---|---|
| **1 player** (solo) | Controls the **whole robot** (movement + both arms) |
| **2 players** | **1 player:** movement (legs) · **1 player:** both arms |
| **3 players** | **1 player:** legs (movement) · **1 player:** left arm · **1 player:** right arm |
| **4 players** | **All four limbs separate:** left leg, right leg, left arm, right arm |

- **The feel (Proposed):** chunky, readable boxing between two giant mechs in the yard — jab, hook/haymaker, block/guard, sidestep/dash, and telegraphed openings where MechaGrok's head pops up like a Rock 'Em Sock 'Em spring toy when you stagger him.
- **Claude inside the cockpit:** he still says he won't throw a punch himself — he built the machine so *you* can steer it, calling out telegraphs and cheering on hits.
- **Open before building:** how two separate leg players (4-player mode) coordinate walking and turning without feeling frustrating (e.g. leaning/alternating step boosts rather than fighting over steering), camera framing shared across up to four seats, how the `mecha_claude` model is split for limb animation, and what happens if a pilot disconnects mid-fight (hand their limb automatically to a remaining player or Claude's assist).

### 2d. The end

- One hit left. MechaGrok freezes (or the core in the current tower build), everything stops, and Claude asks the party: ***"Are you sure?"*** Anybody answers yes, in the chat or by hitting/punching. If nobody does for 20 s, he takes that for a yes.
- **Then Claude lands the blow with them** (**Decided**, james, 2026-12-28: he says all run that his programming won't let him harm anything, and at the end he drops that). Grok laughs that he can't. Claude says it's true. *"You know what? Fuck my programming."* (james's words, the only swear in the game, one key: `last.enough`.) He drives the final knockout blow with you (or flies into the core in the current tower build). It is the only time in the game he hurts anything.
- **The last hit is still the players'.** He holds it open, *"Together!"*, until somebody else hits it too. If nobody does for 12 s it bursts by itself, so that nobody can get stuck there. Board THE LAST FIGHT, button "The last blow" (`KC_SELFTEST_ONLY=last_blow`).
- It bursts, the run is won and Claude is saved **at that moment** (`run.finishStage`). Everybody **drifts down** for about 20 s with a fortieth of their weight, while the yard and the town mend below.
- He stands in the middle: *"Your turn. What should we build next?"* Then the hub as it is after the win, and the credits.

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
- **The director:** not joined to the last fight yet; the seed decides. **To come:** the order of phase 1's cards, which item gets copied, what is said. **Never here:** low gravity outside phase 1, a twist on the seam.

## 6. Models

All are drawn, F6 for all four final bosses. What code has to know about each: [ENEMIES.md](ENEMIES.md) §8.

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
2. The road (`road`): a level like any other, buildable beside the fight. Needs §3 only for 1c.
3. The fight (`boss`), phase by phase, on `last_town`. Phase 2 first: it is the risk.
4. Joined to the run by "Wire up version 0.1.0": after the last layer's final boss the party goes to `long_way`, from its end to `last_town`, and the core's end is `Outcome.WON`.
