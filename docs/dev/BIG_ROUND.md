# The big round: who builds what

The threads that work side by side after §2 of [../ROADMAP.md](../ROADMAP.md) is finished. **The order is james's** (**Decided**, 2026-12-27): "we can start a new round of orchestration
starting with new weapons and items which I will balance in the playground while the new layers and branches and layer 1 revisions are done the whole time. and a thread for new enemies and
the local computer thread for blockbench." The cut into threads is Claude's call. Status stays in ROADMAP. How to work side by side is in [ORCHESTRATION.md](ORCHESTRATION.md).

**The goal** (**Decided**, james, 2026-12-27): **two whole layers, The Terraces and The Sandbox,** with branches, two buildings for each landmark spot, enemies, bosses and final bosses of their own, played together by a party.

**A brief for every thread, ready to send: [BRIEFS.md](BRIEFS.md).**

**When it starts** (**Decided**, james, 2026-12-27: "wait to start big orchestration until my playtest three feedback is in too"). All three, in this order:

1. james says their playtest three feedback is in.
2. It is logged in [PLAYTESTS.md](../PLAYTESTS.md).
3. It is worked into the briefs, and ROADMAP §1 says that the round is open.

Until then no new thread of this round starts, but for one. **What carries on:** the clean-up (0), run saving (15), the hub's land (H1), fixes from the playtest and whatever else already runs (ROADMAP §2).
**One new thread doesn't wait for it: 19, playtest stats** (**Decided**, james, 2026-12-27): it starts "immediately after the code structure cleanup is done and run saving is connected".

**The direction stays as it is** (**Decided**, james, 2026-12-27): [GAME_DESIGN.md](../GAME_DESIGN.md) §1a. This round makes more of the same game, not another one.

**Before a thread reworks something james has played, it reads [PLAYTESTS.md](../PLAYTESTS.md):** what they liked stays, what is open there is work for this round.

## 1. At a glance

| When | Threads | james plays |
|---|---|---|
| **Now** | What still runs (ROADMAP §2). 15. Saving and playing together · 0. Clean-up · H1. The hub's land | Playtest three |
| **When 0 is done and 15 is connected,** round open or not | 19. Playtest stats | Nothing new. Their runs are recorded from then on |
| **When the round is open** | 14. Physics and world features, in the playground, while 0 finishes · H2 to H6. The hub (§2a), as its site list allows | The new hub, bare land first |
| **Then, first** | 1. Weapons and items · 2. New enemies · 3. Blockbench · 4. Live AI director · 5. Building blocks · 7. Layer 1 revisions · 8. The Sandbox, terrain | New items and enemies in the playground, lot by lot |
| **As places come free** | 6. Chests · 17. Final bosses · 16. Second buildings on The Terraces · 13. Sound and music | Layer 1 with what is new in it |
| **When The Sandbox has its site list** | 9. Its first two buildings · 10. Its hidden branches · 11. Its bosses · 12. Its places and secrets | |
| **When a robot can cross both layers** | 8 puts it together. Fixes before anything new | **First multiplayer playtest of both layers,** recorded by 19 |
| **After that** | 18. The Sandbox's second buildings. Detail pass and review of The Sandbox | **Both layers whole, in multiplayer** |

**Done** when a party has played from the entry of The Terraces through The Sandbox's final boss, and in the next run met another building and another final boss.

## 2. The threads

Packages are under `src/main/java/com/killclaude/`.

| # | Thread | Builds | Waits for | Owns |
|---|---|---|---|---|
| 0 | **Clean-up** | The five parts in ROADMAP §3, step 1 | §2 finished and in the trunk, but for 15 | Everything, for that short time. Nobody else changes code, except 15 where the two have agreed on it |
| 1 | **Weapons and items** | The gaps in TIERS §6 and §9, a few at a time: Rare passives, a first Legendary passive, a Rare melee weapon, more guns, wands and books. Each with its playground button. Every passive and accessory names its stacking curve in code (`items/Stacking`), and its card says what more copies do (TIERS §5) | 0, parts 1 and 2 | `combat/`, `items/` without `items/tool`. Docs: COMBAT §2 and §3, TIERS §6, MAGIC |
| 2 | **New enemies** | Jobs E2 to E6 of ENEMIES §6, on stand-in models. (E1 is in the clean-up) | 0, part 3 | `enemy/` without `enemy/boss`, `director/Battle`. Doc: ENEMIES |
| 3 | **Blockbench,** on james's PC | The queue in ENEMIES §8, one model after another | A brief for each model. Its PC on, Blockbench open | `art/models`, and `geo`, `animations`, `textures` of those models |
| 4 | **Live AI director** | Jobs D2 to D6 of [DIRECTOR_HARNESS.md](DIRECTOR_HARNESS.md) §8, on layer 1 first. Reads the "For the director" part of every other thread's design before it is built | 0, parts 3 to 5 for D4. The rest is under way | `ai/`, `director/Pacer`. Docs: AI_DIRECTOR, DIRECTOR_HARNESS |
| 5 | **Building blocks** | ROOM_KIT §2e. Short, and early, because 7 to 12 use them | 0, part 2 | A package of its own, its script in `art/blocks` |
| 6 | **Chests** | [../CHESTS.md](../CHESTS.md), all of it | 0, part 4 | `rooms/level/SiteLoot`, a package of its own. Docs: CHESTS, LOOT |
| 7 | **Layer 1 revisions** | Tools stay in their branch (COMBAT §2.7). Secrets on The Terraces, and the checks that know the moves (ROOMS §2d). What the director changes in the six branches, with 4. **No more decoration in the four hidden branches** (ROOM_KIT §3c). **First of all the biome** (ROOM_KIT §2f), with the switches for spawning, weather and freezing that every later level needs | 0. Secrets agree on `secret(...)` with 6 first | `rooms/content/onboarding`, `rooms/style`, `items/tool`, `LevelChecks`, `Reachable`. Docs: `layers/onboarding/` |
| 8 | **The Sandbox: terrain, then integrator** | The brief with its first four branches, two landmark spots with room for either building, biome, ground shaped round the world's feature from 14, site list, sky. Later puts the whole layer together, and the run from layer 1 into it | 0, part 5. The yacht has been tried (14) | `rooms/content/sandbox` for the land, `client/RunSky`. Docs: `layers/sandbox/` |
| 9 | **The Sandbox: the first building at each landmark spot** | Two combat branches on the map, full detail, each with one floor idea nobody else has (ROOMS §2c, §3b) | 8's site list, 5 | Its own classes in `rooms/content/sandbox` |
| 10 | **The Sandbox: two hidden branches** | One combat, and the Tool Use branch as the puzzle (ROOMS §5a). Plain inside; the work goes into rooms and fights (ROOM_KIT §3c) | The same | The same |
| 11 | **The Sandbox: bosses and final boss** | Four branch bosses and the first final boss, built so that others can follow (BOSSES §1a): design, briefs for 3, fights on stand-ins | The four branch ideas from 8 | `enemy/boss`, its arena classes. Doc: BOSSES |
| 12 | **The Sandbox: buildings and secrets** | The general entrances of the hidden branches, landmark, Claude's works in progress, shop and food, each with a shopkeeper's place behind the counter, shrines, secrets, easter eggs, its three enemies with 2 | 8's site list, 5 | Its own classes in `rooms/content/sandbox` |
| 13 | **Sound and music** | [../SOUND.md](../SOUND.md), all of it: the mod Sound Physics Remastered first, then names for sounds, reactive music from Minecraft's own tracks, and a pass over each lot from 1, 2, 4, 6 and the UI | 0, part 2. The first job needs nothing | `client/sound`, `sounds.json`. Doc: SOUND |
| 14 | **Physics and world features** | **First:** guns, spells, blasts and enemies' shots move loose bodies, and a few new pieces to throw, roll and tip (GAME_DESIGN §1b). Then one custom-modelled feature for each world (ROOM_KIT §4f): the sand yacht first, on a playground plot, then the bellows. Gives 8 its size and the line that places it | Nothing: packages of its own, as `rooms/lift` was, and `physics`. A break during 0 | One package for each feature, its script in `art/`. Doc: ROOM_KIT §4 |
| 15 | **Saving a run and playing together** ("Build run saving and rejoining") | The save, the countdown at doors, the dead and the disconnected ([SAVING.md](SAVING.md), [../PLAYING_TOGETHER.md](../PLAYING_TOGETHER.md)). The rules stand before anyone designs a branch | Under way. Into `Run`, `RunManager`, `LiveSite` and `SiteLoot` in step with 0, parts 4 and 5 | `run/save`, `run/together`. Docs: those two |
| 16 | **Second buildings on The Terraces** | One more branch for the tower spot and one for the house spot, and the choice between them (ROOMS §3b) | 0, part 5. 7's biome, 5 | Its own classes in `rooms/content/onboarding`. Page: `layers/onboarding/LANDMARKS.md` |
| 17 | **Final bosses** | The Tutorial after james has fought it, the shape every final boss shares, a second one for The Terraces, bosses for 16's two buildings, briefs for 3 (BOSSES §1a) | 0, part 3. The two buildings' ideas from 16 | `enemy/boss`, its arena classes in `onboarding`. Doc: BOSSES |
| 18 | **The Sandbox's second buildings** | One more branch for each of its two spots, with bosses | A robot crosses both layers, and james has played them | Its own classes in `rooms/content/sandbox` |
| 19 | **Playtest stats** | Every run leaves a local file with what happened in it, and one command turns those files into a report for balancing (**Decided,** james, playtest three; how is in BRIEFS §19). Short, and before the round | 0 finished, and 15 connected to the run. **Not** the round being open | A package of its own, `stats/`, and its report script |

**The docs and this plan** stay with the thread "Clean up agent and plan docs".

- **Keep it to about eight at once.** More would wait on the trunk keeper. 5 and 19 are short and make room for the next. 13 works in lots behind the others, so it can pause.
- **If something has to wait,** it is 18, then the second final boss, then 13. A run through two plain layers comes before a second version of anything.
- **The third world** (**Proposed: The Workshop**) is not in this round. What went wrong in The Sandbox goes into its brief.
- **Everyone designs for the director** (ORCHESTRATION §3a). A brief without that part isn't finished.

## 3. How james balances

- **Thread 1 hands over small lots,** three to five things, with a button for each and the weapon range beside it. james tries them, says what is off, and the numbers change. Then the next lot.
- **Numbers sit in one place per class,** so a change is one line, and the doc says what james asked for.
- **Old weapon damage may change now,** when james says so in the playground. Until then it stays (**Decided**).
- An enemy lot goes the same way: thread 2 tells thread 1 which new enemy is a good test for what.

## 2a. The hub, a world of its own

**Decided** (james, playtest three, 2026-12-27): the hub is "at least as complex as the tutorial layer and just as cool", and it is built "in the same way": one agent for terrain, trees, paths and topography, who leaves room for the buildings, then others for the rest.
The cut below is **a first sketch.** "Rebuild the hub world bigger" plans the place, and its list replaces this one. It has started; H2 to H6 wait for its site list and for the round to be open.

| # | Thread | Builds | Waits for |
|---|---|---|---|
| H1 | **The land** ("Rebuild the hub world bigger") | The plan of areas, topography, trees, paths, the site list. Later puts the hub together. Both states from one plan, differing in small damage | Running |
| H2 | **Buildings and places** | A place for each part of the game: starting a run, the party's meeting place, starting items, options, and room for achievements, unlocks, bestiary and stats. The early Claudes' houses | H1's site list |
| H3 | **People and physical menus** | Somebody at each place who does its job, as the shopkeepers do theirs. The early Claudes, gossip, what changes after the win. Set lines, not live | H2's places. The shopkeepers are in |
| H4 | **The custom element** | One thing with a model of our own that you use, as the chairlift (ROOM_KIT §4f). Tried in the playground first | H1's plan, since the land is shaped round it |
| H5 | **The pets** | A side game: earn them, keep them between runs, they help you. "maybe a side game like monsterhunter has", so james sees the design first | A page of design. 1, 2 and 15: how much they help, their code, what is saved |
| H6 | **Details and easter eggs,** then a review by somebody who built none of it | As the detail pass on The Terraces | H2 to H4 |

**Files:** `rooms/content/hub` and `docs/HUB.md` belong to H1, who hands out classes. STORY §6 is changed by H1 for the look and by H3 for the lines.

## 4. Where they would meet

| Place | Who | Rule |
|---|---|---|
| Biome rules | 7, 13 | 7 blocks spawning, weather and freezing in all our dimensions. 13 decides on a biome's music and cave noises |
| `Site`, `LiveSite` | 4, 6, 7 | One record and one line each (ORCHESTRATION §3). Bigger changes: ask the trunk keeper |
| A run's save | 15, and 4, 6, 7, 8 | Whoever adds something a run must remember notes it as SAVING.md says, with a test |
| What happened in a run | 19, 4, 15 | All three listen to the same events. 4's log says why the director did something, 19's file what happened, with or without him, 15's save what the run needs to go on |
| `SiteLoot` | 6, 4, 7 | 6 owns it. Director and secrets come in through a call 6 offers. 6 defines `secret(...)` in its first days |
| `LevelChecks`, `Reachable` | 7, and every level thread | 7 owns them. Others send what a check gets wrong |
| `enemy/boss` and `enemy/` | 11, 17 and 2 | Shared enemy classes belong to 2, what final bosses share to 17. 11 starts from 17's shape |
| A landmark spot | 16, and 7, 8, 9, 18 | The footprint is fixed in the site list. Who builds on it stays inside, and nothing outside leans on which building it is |
| Blockbench | 2, 6, 11, 17, hubs | Only through a brief in the queue. 3 keeps the order, bosses before enemies |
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
