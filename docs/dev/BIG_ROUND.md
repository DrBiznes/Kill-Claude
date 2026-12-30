# The big round: who builds what

The threads that work side by side after §2 of [../ROADMAP.md](../ROADMAP.md) is finished. **The order is james's** (**Decided**, 2026-12-27): "we can start a new round of orchestration
starting with new weapons and items which I will balance in the playground while the new layers and branches and layer 1 revisions are done the whole time. and a thread for new enemies and
the local computer thread for blockbench." The cut into threads is Claude's call. Status stays in ROADMAP. How to work side by side is in [ORCHESTRATION.md](ORCHESTRATION.md).

**The goal** (**Decided**, james, 2026-12-27): **two whole layers, The Terraces and The Sandbox,** with branches, two buildings for each landmark spot, enemies, bosses and final bosses of their own, played together by a party.

**A brief for every thread, ready to send: [BRIEFS.md](BRIEFS.md).**

**The round is open** (2026-12-27). james's condition, "wait to start big orchestration until my playtest three feedback is in too", is met: "im done with my playtest three". It is logged in [PLAYTESTS.md](../PLAYTESTS.md) and worked into the briefs.

**The clean-up's part that others waited for is in the trunk** (PR 80). A level thread works in its layer's package under `rooms/content`, its own files in `rooms/style`, and one line in `layout/Layers.java`. The shared files in `rooms/style`, `Layer`, `Wings` and `Levels` take small changes, agreed with the trunk keeper.

**The direction stays as it is** (**Decided**, james, 2026-12-27): [GAME_DESIGN.md](../GAME_DESIGN.md) §1a. This round makes more of the same game, not another one.

**Before a thread reworks something james has played, it reads [PLAYTESTS.md](../PLAYTESTS.md):** what they liked stays, what is open there is work for this round.

## 1. At a glance

| When | Threads | james plays |
|---|---|---|
| **Running** | 0. Clean-up · 4. Live AI director · 17. The Tutorial's redesign | **Playtest five:** The Tutorial's three new attacks |
| **Wave 1, running:** new files only | **20. Combat branch sets,** the first one · **14. Physics,** first on a playground plot · **H2a** and **H4** of the hub | New layouts at a button, things to throw, the mail tubes, the first places in the new hub |
| **Wave 2, running** | **1. Weapons and items** · **2. New enemies** · **21. Progress between runs,** which later hub pieces need · 6. Chests, now that 15 is in · 3. Blockbench, when james's PC is free | Lots of three to five things in the playground |
| **Wave 3, when 0 is done.** 15 is in | **19. Playtest stats,** running already · 7. Layer 1 revisions · 8. The Sandbox, terrain | Layer 1 with what is new in it, recorded |
| **As places come free** | 16. Second buildings on The Terraces · 13. Sound and music · the rest of the hub (§2a) | |
| **When The Sandbox has its site list** | 9. Its first two buildings · 10. Its hidden branches, beside 27's two · 11. Its bosses · 12. Its places and secrets | |
| **When a robot can cross both layers** | 8 puts it together. Fixes before anything new | **First multiplayer playtest of both layers,** recorded by 19 |
| **After that** | 18. The Sandbox's second buildings. Detail pass and review of The Sandbox | **Both layers whole, in multiplayer** |

**Done** when a party has played from the entry of The Terraces through The Sandbox's final boss, and in the next run met another building and another final boss.

## 2. The threads

Packages are under `src/main/java/com/killclaude/`.

| # | Thread | Builds | Waits for | Owns |
|---|---|---|---|---|
| 0 | **Clean-up** | The five parts in ROADMAP §3, step 1 | Running | All shared code until it is done, except what 15 and it have agreed on. Others work in new files |
| 1 | **Weapons and items** | The gaps in TIERS §6 and §9, a few at a time: Rare passives, a first Legendary passive, a Rare melee weapon, more guns, wands and books. Each with its playground button. Every passive names its stacking curve in code (`items/Stacking`), and its card says what more copies do (TIERS §5) | 0, parts 1 and 2 | `combat/`, `items/` without `items/tool`. Docs: COMBAT §2 and §3, TIERS §6, MAGIC |
| 2 | **New enemies** | The rest of job E1 first: fights that ask for tags, a layer's cast, the modifier's hooks. Then E2 to E6 of ENEMIES §6, on stand-in models | 0, part 3 | `enemy/` without `enemy/boss`, `director/Battle`. Doc: ENEMIES |
| 3 | **Blockbench,** on james's PC | The queue in ENEMIES §8, one model after another | A brief for each model. Its PC on, Blockbench open | `art/models`, and `geo`, `animations`, `textures` of those models |
| 4 | **Live AI director** | Jobs D2 to D6 of [DIRECTOR_HARNESS.md](DIRECTOR_HARNESS.md) §8, on layer 1 first. Reads the "For the director" part of every other thread's design before it is built | 0, parts 3 to 5 for D4. The rest is under way | `ai/`, `director/Pacer`. Docs: AI_DIRECTOR, DIRECTOR_HARNESS |
| 5 | **Building blocks. Done** | ROOM_KIT §2e, for 7 to 12 and 16 to use. A new colour or a new world's trim is made by whoever needs it | 0, part 2 | A package of its own, its script in `art/blocks` |
| 6 | **Chests** | [../CHESTS.md](../CHESTS.md), all of it | 0, part 4 | `rooms/level/SiteLoot`, a package of its own. Docs: CHESTS, LOOT |
| 7 | **Layer 1 revisions** | Tools stay in their branch (COMBAT §2.7). Secrets on The Terraces, and the checks that know the moves (ROOMS §2d). What the director changes in the six branches, with 4. **No more decoration in the four hidden branches** (ROOM_KIT §3c). **First of all the biome** (ROOM_KIT §2f), with the switches for spawning, weather and freezing that every later level needs | 0. Secrets agree on `secret(...)` with 6 first | `rooms/content/onboarding`, `rooms/style`, `items/tool`, `LevelChecks`, `Reachable`. Docs: `layers/onboarding/` |
| 8 | **The Sandbox: terrain, then integrator** | The brief with its first four branches, two landmark spots with room for either building, biome, ground shaped round the world's feature from 14, site list, sky. Later puts the whole layer together, and the run from layer 1 into it | 0, part 5. The yacht has been tried (14) | `rooms/content/sandbox` for the land, `client/RunSky`. Docs: `layers/sandbox/` |
| 9 | **The Sandbox: the first building at each landmark spot** | Two combat branches on the map, full detail, each with one floor idea nobody else has (ROOMS §2c, §3b) | 8's site list, 5 | Its own classes in `rooms/content/sandbox` |
| 10 | **The Sandbox: two hidden branches** | One handcrafted combat branch, its fights tied to a mechanic of their own (ROOMS §3c), and the Tool Use branch as the puzzle (ROOMS §5a). Plain inside; the work goes into rooms and fights (ROOM_KIT §3c) | The same | The same |
| 11 | **The Sandbox: bosses and final boss** | Four branch bosses and the first final boss, built so that others can follow (BOSSES §1a): design, briefs for 3, fights on stand-ins | The four branch ideas from 8 | `enemy/boss`, its arena classes. Doc: BOSSES |
| 12 | **The Sandbox: buildings and secrets** | The general entrances of the hidden branches, landmark, Claude's works in progress, shop and food, each with a shopkeeper's place behind the counter, shrines, secrets, easter eggs, its three enemies with 2 | 8's site list, 5 | Its own classes in `rooms/content/sandbox` |
| 13 | **Sound and music** | [../SOUND.md](../SOUND.md), all of it: the mod Sound Physics Remastered first, then names for sounds, reactive music from Minecraft's own tracks, and a pass over each lot from 1, 2, 4, 6 and the UI | 0, part 2. The first job needs nothing | `client/sound`, `sounds.json`. Doc: SOUND |
| 14 | **Physics and world features** | **First:** guns, spells, blasts and enemies' shots move loose bodies, and a few new pieces to throw, roll and tip (GAME_DESIGN §1b). Then the one thing that stands out in each layer (ROOM_KIT §4f): the sand yacht first, on a playground plot, then the bellows. Gives 8 its size and the line that places it | Nothing, for the pieces and the plot. The push from weapons touches `combat/`: after wave 2 starts, agreed with 1 | One package for each feature, its script in `art/`. Doc: ROOM_KIT §4 |
| 15 | **Saving a run and playing together** ("Build run saving and rejoining") | The save, the countdown at doors, the dead and the disconnected ([SAVING.md](SAVING.md), [../PLAYING_TOGETHER.md](../PLAYING_TOGETHER.md)). The rules stand before anyone designs a branch | Under way. Into `Run`, `RunManager`, `LiveSite` and `SiteLoot` in step with 0, parts 4 and 5 | `run/save`, `run/together`. Docs: those two |
| 16 | **Second buildings on The Terraces** | One more branch for the tower spot and one for the house spot, and the choice between them (ROOMS §3b) | 0, part 5. 7's biome, 5 | Its own classes in `rooms/content/onboarding`. Page: `layers/onboarding/LANDMARKS.md` |
| 17 | **Final bosses** | The Tutorial, redesigned so that no lesson needs a tool (**Decided**, playtest four); his three new attacks stay. The shape every final boss shares, a second one for The Terraces, bosses for 16's two buildings, briefs for 3 (BOSSES §1a) | The Tutorial: running. The rest: 0, part 3, and the two buildings' ideas from 16 | `enemy/boss`, its arena classes in `onboarding`. Doc: BOSSES |
| 18 | **The Sandbox's second buildings** | One more branch for each of its two spots, with bosses | A robot crosses both layers, and james has played them | Its own classes in `rooms/content/sandbox` |
| 19 | **Playtest stats** | Every run leaves a local file with what happened in it, and one command turns those files into a report for balancing (**Decided,** james, playtest three; how is in BRIEFS §19). Short, and before the round | 0 finished, and 15 connected to the run. **Not** the round being open | A package of its own, `stats/`, and its report script |
| 20 | **Combat branch sets** | The generator for combat branches, from handmade rooms (**Decided**, ROOMS §3c). The first set is fun (james, playtest five). Now into the run, then a second set | Into the run: 0, part 5, and 15 | Packages of its own: `rooms/sets` for the picking and joining, `rooms/content/<world>/hidden/<set>` for rooms, its boss classes in there too. Doc: ROOMS §3c |
| 21 | **Progress between runs** | One profile for each player that everything kept between runs goes into (TECH_ARCHITECTURE §8b). The jukebox, the miniature worlds, the subagents and later the unlocks all read it, so it is built once, small, and before them | Nothing, for the profile. Real numbers from runs: 15 connected | `meta/`. Doc: TECH_ARCHITECTURE §8b |
| 22 | **Hotbar and item slots** | Only weapons, consumables, utility and tools on the hotbar; ammo and passives elsewhere (**Decided**, playtest four) | Running | Where things land in the inventory, and its rules. Docs: COMBAT §2.9, HUD_AND_UI |
| 23 | **Healing and consumables** | Few, good kinds of healing, and grenades and utility with them, done again (**Decided**, playtest four; how is Claude's call) | Running | Consumables in `items/` and `combat/`. Docs: COMBAT, TIERS for their rows |
| 24 | **Difficulty levels** | Levels to choose from, and a curve like Risk of Rain 2's but a little faster, for runs of 30 to 45 minutes (**Decided**, playtest four) | Running | The difficulty numbers in `run/` and `director/`. Docs: GAME_DESIGN §3, LOOT |
| 25 | **The Greenhouse** | One big space for its puzzle, fights and boss (**Decided** that it is reworked; the shape is james's idea) | Running | `Greenhouse` and its boss. Docs: BOSSES §13 and §14, `layers/onboarding/BRANCHES.md` |
| 26 | **Movement as items** | Slam, Wall Kick and Leap become passive items, a branch can lend one, and the big chest is a choice of one from three (**Decided**, COMBAT §2.5) | Built, waits to be merged | `combat/` for the moves, `Run`'s part about them. Doc: COMBAT §2.5 |
| 27 | **Harder Hookshot branches** | Two hidden ones for The Sandbox, each with a boss (**Decided**, playtest four). First a bug: the Hookshot catches any part of a moving platform | Running, in the playground. Its place in the layer: 8 | The Hookshot in `items/tool`, its own classes in `rooms/content/sandbox` and `enemy/boss`. Docs: ROOMS §2c, BOSSES for its two |
| 28 | **No armour** | Armour leaves the game, and what it did for a tanky build moves to items (**Decided**, COMBAT §2.9) | Running | The armour rows in `items/ItemTiers`, `ItemLoot`, `combat/core/ZoneRules`. Docs: TIERS for its rows |

**The docs and this plan** stay with the thread "Clean up agent and plan docs".

- **Keep it to about eight at once,** the hub's threads counted in. More would wait on the trunk keeper. 5 and 19 are short and make room for the next. What is running ends soon, but for 4 and 15. 13 works in lots behind the others, so it can pause.
- **If something has to wait,** it is 18, then the second final boss, then 13. A run through two plain layers comes before a second version of anything.
- **Cold Storage and The Cache are not in this round.** Another agent builds them afterwards (§6). The Cache left the game in 0.2.2 (ROADMAP §3c).
- **Everyone designs for the director** (ORCHESTRATION §3a). A brief without that part isn't finished.

## 3. How james balances

- **Thread 1 hands over small lots,** three to five things, with a button for each and the weapon range beside it. james tries them, says what is off, and the numbers change. Then the next lot.
- **Numbers sit in one place per class,** so a change is one line, and the doc says what james asked for.
- **Old weapon damage may change now,** when james says so in the playground. Until then it stays (**Decided**).
- An enemy lot goes the same way: thread 2 tells thread 1 which new enemy is a good test for what.

## 2a. The hub, a world of its own

**Decided** (james, playtest three, 2026-12-27): the hub is "at least as complex as the tutorial layer and just as cool", and it is built "in the same way": one agent for terrain, trees, paths and topography, who leaves room for the buildings, then others for the rest.
The plan of the place and **who owns which plot are in [HUB.md](../HUB.md) §7.** The land and that plan are built, bare. Briefs: [BRIEFS.md](BRIEFS.md), "The hub".

| # | Thread | Starts | With whom outside the hub |
|---|---|---|---|
| H1 | **The land,** then integrator ("Rebuild the hub world bigger") | Land done. Then it takes in every piece and moves the game over | The trunk keeper |
| H2a | **The places a game needs** | **Built,** PR 51. The game can move over once these stand | |
| H4 | **The mail tubes,** the paper plane later | Wave 1, in the playground first. Best before H2a builds the post office | 14: how one places something of our own making |
| H3 | **People and physical menus** | When PR 51 is in | "Explore multiplayer invites with e4mc" for the invitation |
| H5 | **The subagents** | Its page goes to james first. Code only after their yes | 1, 2 and 15: how much they help, their code, what is saved. 3 for the models |
| H2b | **The places for what you keep** | As places come free. Shells first, since the unlocks come after the round | 19 for the lighthouse's stats |
| H2c | **The Old Town and the easter eggs** | Any time a place is free | |
| H7 | **The miniature worlds** on the path to the gate, with signs like Minecraft's world list | The Terraces' first, when a place is free. The Sandbox's when its terrain stands | 21 for visits and time played. 8 for The Sandbox's shape |
| H6 | **Detail pass,** then a review by somebody who built none of it | Last but H1 | |

**Files:** `rooms/content/hub` and `docs/HUB.md` belong to H1. Each other thread writes classes for its own plots. STORY §6 is changed by H1 for the look and by H3 for the lines.

## 4. Where they would meet

| Place | Who | Rule |
|---|---|---|
| Biome rules | 7, 13 | 7 blocks spawning, weather and freezing in all our dimensions. 13 decides on a biome's music and cave noises |
| `Site`, `LiveSite` | 4, 6, 7 | One record and one line each (ORCHESTRATION §3). Bigger changes: ask the trunk keeper |
| A run's save | 15, and 4, 6, 7, 8 | Whoever adds something a run must remember notes it as SAVING.md says, with a test |
| Kept between runs | 21, and 13, H5, H7, later the unlocks | One profile, owned by 21. Others add a part of their own to it and never a store of their own |
| What happened in a run | 19, 4, 15, 21 | All of them listen to the same events. 4's log says why the director did something, 19's file what happened, with or without him, 15's save what the run needs to go on |
| `SiteLoot` | 6, 4, 7 | 6 owns it. Director and secrets come in through a call 6 offers. 6 defines `secret(...)` in its first days |
| `LevelChecks`, `Reachable` | 7, and every level thread | 7 owns them. Others send what a check gets wrong |
| `enemy/boss` and `enemy/` | 11, 17 and 2 | Shared enemy classes belong to 2, what final bosses share to 17. 11 starts from 17's shape |
| Combat branches | 20, and 9, 10, 16, 18, 27 | 20 has the plain ones. The others are handcrafted, each round a mechanic of its own. Twists and floor ideas: ask 20 before you take one. **Taken:** powder kegs, conveyor belts (20); crumbling anchors, pulled drawers (27); the table in The Sandbox's brief (9, 10). Free: lights that go out |
| `rooms/level/Levels`, the list of branches | 0 until it is done, then 8, 16, 20 | One line each. A generated branch goes in as one entry, not one per layout |
| A push on loose bodies | 14, 1, 20 | One call, owned by 14. Until it is there, 20's barrels move by feet and by its own rooms |
| Waypoints and maps | "Add the Diorama minimap", and every level | A level names its places in its own list, the map draws them |
| `TutorialEntity`, `TutorialArena`, `KitTargeting` | 17 until The Tutorial is handed over, then 14 and 1 | Leave them alone until then |
| What lands in a player's inventory | 22, 23, 1, 6 | 22 sets the kinds (weapon, consumable, utility, tool, ammo, passive) and where each may go. Everybody else gives their thing a kind and writes no slot rule |
| Healing | 23, 6, 24, 4, 19 | 23 decides what heals and how much. 6 puts it into the medical chest, 4 offers it on his delivery card, 19 measures it. The canteen's food belongs to 23 too |
| Grenades | 23, 1 | 23 from now on. 1 makes weapons and passives |
| Difficulty | 24, 4, 6, H3, 19 | 24 owns level, curve and clock. 4's cap is on the product, 6's prices follow it, the dial in the hub and the party screen only show and set it, 19 writes the level into each file |
| The Greenhouse | 25, and 7, 17, 16 | 25 alone until it is done. It stays inside its footprint, because 16's Playhouse shares the spot. The Tutorial's Greenhouse lesson follows it, with 17 |
| Movement items | 26, and 1, 6, 7, every level | 26 owns the moves, their items and lending. 1 leaves movement passives to it. 6 puts them into chests by tier and fills two secrets for two different moves. Levels hold against all moves and need none |
| Less damage taken | "Remove armor from the game", and 1, 6, 24, 19 | No armour anywhere (COMBAT §2.9). That thread takes it out of loot, shops, slots, HUD and tiers, and checks the damage numbers without it. 1 fills the gap with passives, 6 leaves armour out of its chests |
| Starting kits and drops | 6, 1 | 6 favours the kit's kind of weapon. 1 gives each weapon its kind |
| A landmark spot | 16, and 7, 8, 9, 18 | The footprint is fixed in the site list. Who builds on it stays inside, and nothing outside leans on which building it is |
| The Hookshot | 27, and 7, 14 | 27 owns how it aims and throws. 7 only makes sure it stays in its branch. 14 says which part of a body can be caught |
| Blockbench | 2, 6, 11, 17, 27, hubs | Only through a brief in the queue. 3 keeps the order, bosses before enemies |
| The playground | All | Each its own board class |
| Sounds | 13, and everyone | Name your sound and point it at a Minecraft one. 13 makes it good, in `sounds.json` (SOUND §6) |
| Tiers and prices | 1, 6 | TIERS §3 and §4 and `director/Economy` belong to 6, the tier of an item to 1 |

## 5. Who merges

1. **One trunk.** `main`, once james has let PR 16 in. Until then PR 16's branch.
2. **One trunk keeper,** "Shape the layer 1 main terrain", as today. It merges finished pieces into the trunk, small and often, tests as ORCHESTRATION §5a says, and says when a new build is
   worth playing. It fixes seams and doesn't redesign anyone's work.
3. **A layer has its own integrator** (8 for The Sandbox). Threads 9 to 12 hand to it, and it hands the layer to the trunk keeper, first as terrain, then as a map that works.
4. **Before handing over,** merge the trunk into your own branch and run the tests there.
5. **Only james lets anything into `main`** (ROADMAP §4), and it is always a merge commit.

## 6. After the round: two more worlds

**Since 2026-12-28 these two are layer 3** (**Decided**, james), and no longer variants of layer 2. How it began (james, 2026-12-27): "layer 2 should have 3 different variants, sandbox and two more". They picked **Cold Storage** and **The Cache.** Gemini, in Antigravity, builds these two; Claude stays "the game director" and in charge of Blockbench and new enemies. In this order:

| | What | Who |
|---|---|---|
| 1 | **Layer 1 revisions, The Sandbox,** and the branches, enemies and items under way, with small playtest builds along the way | This round |
| 2 | **One big playtest with The Sandbox finished** | james |
| 3 | What james says about it, worked in | This round's threads |
| 4 | **The hand-over is ready:** a design document for each of the two worlds, which shared enemies they use and the one or two of their own, the models, the agent docs, and a short prompt ([HANDOFF_PROMPTS.md](HANDOFF_PROMPTS.md)). Drafts are written | "Plan two more layer 2 worlds" for the design and the prompt, "Clean up agent and plan docs" for the agent docs ([OTHER_AGENTS.md](OTHER_AGENTS.md)) |
| | **Combat branches as jobs of their own,** handmade ones and room sets for the generator (james: "i think we could also have gemini work on combat branches unique and procedural system too"). The jobs are listed in [BRANCH_JOBS.md](../layers/BRANCH_JOBS.md) | The same. "Build the combat branch generator" keeps the generator itself |
| 5 | james gives the prompt to Antigravity. Its work comes in one part at a time, through the same checks | Gemini built the first round. Claude has taken over since 2026-12-28 |

- **The documents can be written before step 2, but not frozen:** The Sandbox shows how a second layer plugs in, and james's words about it change what the next two should be.
- **What the hand-over needs from this round:** a layer as one definition, a list of worlds for a layer that the seed draws from, The Sandbox's page and code clean enough to copy, and a playtest with the lessons noted (ORCHESTRATION §9).
