# The big round: a brief for each thread

Ready to send. The plan behind them is in [BIG_ROUND.md](BIG_ROUND.md): what waits for what, who owns which files. If a brief and a design doc disagree, the doc is right.

**The round is open** (2026-12-27). Who starts in which wave, and why, is in [BIG_ROUND.md](BIG_ROUND.md) §1. What you may touch: your own package, and small agreed changes in shared code (BIG_ROUND, top).

**To start a thread,** send it this, with the number and the name filled in:

> You are thread **<n>, <name>**, in the big round of Kill Claude. Your trunk is `<branch>`: start from it, on your own branch. Read `AGENTS.md`, then `docs/GAME_DESIGN.md` §1 and §1a to §1b (the direction, which stays as it is, and physics as a way to play), then `docs/dev/BRIEFS.md`: "For every thread" and your section. Then start.

**The trunk** is `claude/project-thread-d92x34` until PR 16 is in `main`, then `main`.

**Some of these are paused to save usage:** [ROADMAP.md](../ROADMAP.md) §1 says which. That list wins over this table.

| # | Send it to | Can start when |
|---|---|---|
| 0 | Review the mod's code structure | A layer is one definition and a run crosses into the next (PR 80, in the trunk). Paused: splitting the robot that plays runs; what is written lies in the project's shared folder `robot-split`. Until then new robot code goes into `dev/RunSelfTest` |
| 15 | Build run saving and rejoining | In the trunk (PR 59) |
| 4 | Design the live AI director | Running. Its job D4 waits for 0, parts 3 to 5 |
| **17** | Build custom bosses for layer 1 | The Tutorial without tools is in the trunk. Next: the shared shape of a final boss and the second one, once 0 is through |
| **20** | Build the combat branch generator | Running. With PR 89 the Firework Shed is in every run, behind its own door on The Terraces. Next: **The Sand Works** for The Sandbox, a toy quarry whose moving belts carry you and the enemies, with a switch that turns them round |
| **14** | Add more physics to play with | Running. Toys, Push, the push from weapons and the sand yacht are in the trunk. **james should ride the yacht** (board SAND YACHT): it stays **Proposed** until then. Next: the bellows, one line for a level to place toys and yacht |
| H2a | Build the new hub's main places | Done, in the trunk |
| H4 | Build the hub's mail tubes | The tubes are in the trunk. The paper plane comes later |
| **H3** | Fill the hub with characters. The settings house: Build Claude's settings house in the hub | Running |
| **1** | Add new weapons and items | Running. First lot in the trunk. Next: weapon hits push loose things, with 14's call |
| **2** | Add new enemies for the next layers | Running. Tags, casts and the first three enemies work, on `claude/project-thread-izb4gm`. Next: layer 2's enemies, then modifiers |
| 5 | Make new building blocks for layers | Done, handed to the trunk keeper. james hasn't looked yet |
| **3** | Make the new models in Blockbench | Running. Needs james's PC on with Blockbench open |
| **19** | Record playtest stats and logs | In the trunk. What a run crossing layers adds comes with 0 |
| **6** | Build the new run chests | In the trunk. No person has opened one |
| **22** | Rework the hotbar and item slots | In the trunk. No person has played it |
| **23** | Redo healing and consumables | In the trunk. No person has played it |
| **24** | Add difficulty levels like Risk of Rain 2 | In the trunk, names included. No person has played it |
| **25** | Rework the greenhouse and its boss | In the trunk. No person has played it |
| **26** | Turn movement unlocks into items | In the trunk. No person has played it |
| **28** | Remove armor from the game | In the trunk |
| **27** | Build harder Hookshot branches | **Built, waiting for james to play them:** board HOOK BRANCHES (PR 92). Their places in The Sandbox come with 8 |
| 7 | A new thread | Could start, but paused. The Greenhouse stays with 25 |
| **8** | Build The Sandbox, layer 2 | Running. Land and site list are in the trunk (`c78aabe3`). The dunes wait until james has ridden the yacht, the way in from layer 1 can be built now |
| **13** | Rework the game's sound and music | Running. Sound Physics, the music system and the jukebox are built (PR 93). **james picks the songs** on the board MUSIC. Next: the full list of sound names, the passes over each lot, the director's sounds, The Sandbox's songs |
| 16 | A new thread | 0, part 5; 7 has changed the biome; 25 is done with the Greenhouse |
| **9, 10, 11, 12** | A thread each | Running: the site list is in the trunk, every plot is tested to be flat, empty and in reach. Numbers in `Sandbox.PLOTS`, chests and secrets in `Finds`. Whoever builds on a plot takes its stand-in out of `Massing` |
| **21** | Keep player progress between runs | Done, in the trunk: visits, time played, wins and finished branches count in real runs |
| **H2c** | Build Old Town in the hub | In the trunk |
| **H7** | Add miniature worlds to the hub | In the trunk, with The Terraces |
| **H2b** | A new thread, if none has it | Now. It builds the workshop's room, H3 its dials |
| **H5** | Design the hub's Subagent pets | Running, the page for james. Code after their yes |
| H6 | A new thread | H2b, H2c, H3 and H7 are done |
| 18 | The thread that did 9 | A robot crosses both layers, and james has played them |

## For every thread

**The goal of the round** (james): two whole layers, The Terraces and The Sandbox, with branches, two buildings for each landmark spot, enemies, bosses and final bosses, played together in multiplayer.

0. **Keep the direction we have** (james: "what we have now is good"). [GAME_DESIGN.md](../GAME_DESIGN.md) §1 to §1b say what it is, what we take from Zelda, Risk of Rain 2, Gungeon, Mario and the others, and which finished parts to match. Read them first, whatever your job is.
1. **Read** what your section names, [ORCHESTRATION.md](ORCHESTRATION.md) §2 to §6 and §9, and whatever doc you will write in. Not everything. **Before you change something james has played,** read what they said of it in [PLAYTESTS.md](../PLAYTESTS.md).
2. **Before you build,** send your numbers to the threads your section names (ORCHESTRATION §2). Then go on without waiting for a yes.
3. **Write only in what is yours.** The table in BIG_ROUND §2 says what that is, §4 what happens where two meet.
4. **Make it for a party,** one to four players, and for one who dies or drops out ([PLAYING_TOGETHER.md](../PLAYING_TOGETHER.md)).
5. **Say what a run must remember** of it ([SAVING.md](SAVING.md)), and **what the live director sees and can do** with it (ORCHESTRATION §3a). In the design, not afterwards.
   **If it gives or takes** ammo, health, food or Tokens, tell 19 how, so the playtest stats count it. What a run announces already is in `run/RunEvent`.
6. **Small slices.** Everything james should try gets a playground button in the same slice. Hand each slice to the trunk keeper, "Shape the layer 1 main terrain". The threads of The Sandbox hand to 8.
7. **Test what you changed** (ORCHESTRATION §5a). Say what no person has tried.
8. **Decide the rest yourself** and write down why. What needs james is in ROADMAP §4. Only james lets anything into `main`.
9. **Read ORCHESTRATION §9,** what the rounds taught us: how bosses open, what floats, what may not be needed or skipped, how robots mislead.
10. **Your doc is part of the work.** Rewrite the passage, don't stack notes. Status goes to "Clean up agent and plan docs", which keeps ROADMAP and this page.

## 0. Clean-up

- **Still to do** (2026-12-27): the robot that plays runs, split by feature.
- **Goal:** many threads can work side by side without touching the same files. The game plays exactly as before.
- **Read:** ROADMAP §3 step 1, ORCHESTRATION §3, DIRECTOR_HARNESS §6, SAVING, ROOMS §3b, BOSSES §1a.
- **Do,** with the facts of a run first, because 15 needs them: parts 1 to 5 of ROADMAP §3. Hand over after each part, and tell the threads that waited for it.
- **Watch for:** in part 3, a final boss is an entry in a list as well, and a layer names several. In part 5, a map can have a choice in it (two buildings for one spot), made from the seed before the map is built, with an id for each combination.
- **Agree with:** 15 on the order in `Run`, `RunManager`, `LiveSite`, `SiteLoot`. 4 on events and choices.
- **Done when:** the same seed gives the same run as before, a robot wins it, all game tests pass, and a second, empty layer can be entered from the first.

## 1. Weapons and items

- **Goal:** james has something new to balance all the time while the layers are built.
- **Read:** TIERS §2, §5, §6, §6a and §9, COMBAT §2 and §3, MAGIC, `docs/m1b/arsenal.md`.
- **Starts in wave 2.** Until 0 is done, new things go into new classes.
- **Do:** lots of three to five things, the biggest gaps first (movement passives are 26's): Rare passives, the first Legendary passive, a Rare melee weapon. Then guns, wands and books. For each: a tier, tags, a stacking curve (`items/Stacking`) and what more copies do on its card, a
  sentence for the director, a button, a place on the weapon range.
- **First lot:** two Rare passives, one Legendary passive, one Rare melee weapon.
- **Kinds and grenades:** 22 owns where an item may go, 23 owns healing, grenades and utility. Give each weapon the kind of starting kit it belongs to, so that 6 can favour it.
- **Balance:** james says what is off in the playground, you change the numbers, then comes the next lot. Old weapon damage changes only when james says so.
- **Agree with:** 2, which new enemy is a good test for what. 6, prices and odds are theirs. 13, name your sounds and point them at Minecraft ones. 14, how hard each thing pushes (GAME_DESIGN §1b).
- **Done when:** the pool is near TIERS §9's numbers for the first complete run, and james has tried every lot.

## 2. New enemies

- **Goal:** fights that differ, from about fifteen enemies that each have their own idea. No variants. **Fifteen is enough** (james): layers share them, and not every enemy is on every layer (ENEMIES, top).
- **Read:** [ENEMIES.md](../ENEMIES.md), all of it. COMBAT §1 on telegraphs.
- **First, the rest of E1.** The clean-up made the list of enemies (PR 49), but not what uses it: **fights that ask for tags, a layer's cast, and an empty `Modifier` with its hooks** (ENEMIES §2, §3 and §5). Old fights must play as before. Hand it over by itself: 20's sets wait for the tags.
- **Do:** jobs E2 to E6, on stand-in models. Order: Ping and Pop-up, then Scraper, because layer 1 needs them. Then the ones from layer 2, for The Sandbox. Modifiers after the first six enemies.
- **First lot:** Ping, Pop-up and Scraper in the enemy lab, one, three, six and a crowd.
- **Agree with:** 3, the queue. 1, as above. 12, The Sandbox's own three: you give the frame, they are built there. 20, whose sets ask for enemies by tag: a new enemy with the right tags turns up there by itself, so tell 20 which one is ready. 17 and 11, base classes.
- **Physics:** each enemy's page says what it does with loose things, and at least two of the first nine use them, by throwing or by hiding behind them (GAME_DESIGN §1b).
- **Done when:** a robot fights every cast on both layers, and somebody who built none of it has looked at the mix.

## 3. Blockbench, on james's PC

- **Goal:** the models everybody else waits for, in the order that unblocks most.
- **Read:** ENEMIES §8 (the queue; you keep it), `docs/m1/models.md`, CHESTS §6. The `blockbench-use` skill before you drive the program.
- **Do:** one model after another. Model and texture first, handed over at once, then the animations.
- **Watch for:** Blockbench is one program and james's PC. Leave projects you didn't open alone, work in a worktree, and never touch the folder james plays in.
- **Done when:** the queue is empty. Say in each hand-over what code has to know.

## 4. The live AI director

- **Goal:** the most important feature of the game. A friend watching can tell that he did it, and it is funny.
- **Read:** your own [AI_DIRECTOR.md](../AI_DIRECTOR.md) and [DIRECTOR_HARNESS.md](DIRECTOR_HARNESS.md). STORY §2 for how he is hacked, layer by layer.
- **Do:** D2 and D3 now, D4 after the clean-up, D5, then D6 with james on layer 1.
- **Two hooks are yours** (0 leaves them to you): `FightRules`, handed to a fight, which touches `director/Battle` and so is agreed with 2; and `RunChoices`, for which 0 leaves a place in the layer definition.
- **New in this round:** four more things he may pick when a run is made, through the same path as the seed: the building at each landmark spot, the final boss, the shop's theme, and the set and boss of a generated combat branch (20).
- **Agree with:** every design thread. They send you their "For the director" part before they build. Answer quickly, or they go on without you.
- **Done when:** james has played whole runs with him on both layers, and with him switched off nothing is missing.

## 5. Building blocks

- **Goal:** blocks of our own for moving parts, borders and puzzles, early, because 7 to 12 and 16 build with them.
- **Read:** ROOM_KIT §2e and §2a.
- **Do:** the hazard stripe and the edge strip first, then the panel, the trim, the inset light, the puzzle tile. Drawn by a script in `art/blocks`. A wall of them all in the playground, beside the materials of both worlds.
- **Watch for:** the stripe always means "this part moves", and it is not overused (james).
- **Done when:** every block works from `Mix` and `Props`, and The Sandbox's colours are in. Short: then this thread ends.

## 6. Chests

- **Goal:** opening a chest is a small event, and each player gets their own loot.
- **Read:** [CHESTS.md](../CHESTS.md), all of it. TIERS §3, §4 and §10, LOOT, SAVING.
- **Do:** in the order of CHESTS §7. Push the call `secret(...)` in the first days, because 7 and 12 build on it.
- **Models:** all seven are finished, so no stand-ins.
- **Agree with:** 4, the director's note on a chest. 15, what is saved, and that loot lying about isn't lost.
- **Done when:** CHESTS §8.

## 7. Layer 1 revisions

- **Goal:** The Terraces after three playtests: what james asked for, and nothing that makes it busier.
- **Read:** `docs/layers/onboarding/`, ROOM_KIT §2f and §3c, ROOMS §2a, §2d and §3a, COMBAT §2.7. **All of [PLAYTESTS.md](../PLAYTESTS.md).**
- **Do,** in this order:
  1. The normal biome, with the switches for spawning, weather and freezing that every later level needs. Compare pictures: it must look as good as now.
  2. What playtest three showed and is still open (PLAYTESTS). The bosses' rooms, the arena's water and the map have threads of their own.
  3. Tools stay in their branch.
  4. Secrets for Wall Kick, Leap and Slam, and checks that know the moves. The call, from 6: `site.secret(id, x, y, z, facing, move)`, move being `Move.WALL_KICK`, `LEAP` or `SLAM`, the position the empty block the chest stands in, with floor under it. List every spot, two or more for each move. The seed fills two spots of two different moves, one golden and one large chest, because nobody knows beforehand which moves a party finds. Go through the six branches for anything a move can now skip.
  5. The director's twists for the six branches, with 4.
  6. Something to push, tip or ride in two places of the main area (GAME_DESIGN §1b), once 14 has the pieces. In the open, not in the hidden branches.
- **Watch for:** no more decoration in the hidden branches (james). Works in progress and scaffolding stay.
- **Not yours:** the second buildings (16), final bosses (17), chests (6), shopkeepers.
- **Done when:** a robot wins runs with every combination of branches, and all level checks pass with the new biome.

## 8. The Sandbox: terrain, then integrator

- **Goal:** the second world, *"the biggest sandcastle ever"*, somewhere else entirely than The Terraces. Then one run through both.
- **Read:** STORY §2 to §4, ORCHESTRATION §1, ROOM_KIT §1 to §4f, ROOMS §2 and §3b, `docs/layers/onboarding/TERRAIN.md` §7 for what the first one taught.
- **Do:**
  1. **The brief,** `docs/layers/sandbox/README.md`: look, outline, landmark, two landmark spots, four branches in one sentence each (three fights, one puzzle), beside 27's two hidden Hookshot branches. **Garbage Collection:** an anchor crumbles about a second and a half after you grab it and falls as a heavy block, so you keep moving and drop it on things. **Pull Request:** you hook handles to pull drawers out of the walls, which become ledges and bridges and carry you when they slide back. Nobody else takes the Hookshot, crumbling holds or drawers, the arena, the yacht's rut, two or three places with something to push, tip or ride (GAME_DESIGN §1b), three or more works in progress, the shopkeeper's place. Show james a page with
     pictures of the rough shape before the detail. That is the cheap moment to change it.
  2. **Ground:** dunes and a deep canyon, falling sand as its water. Topography, then biome (`desert`), then plants. A sky of its own, blazing noon.
  3. **The site list, early,** with entrances for four hidden branches, 27's two among them. Each landmark spot's footprint has to fit either of two buildings. **The main path needs only basic movement** (COMBAT §2.5): a world that used to count on a second or third move can't any more. Movement items get shortcuts and faster ways across the dunes and the canyon, and six or more secret spots.
  4. **The way from layer 1 into it,** with everything the party carries. A plain Sandbox a robot can cross is worth more than a pretty one.
  5. **Combine** what 9 to 12 bring, in small steps.
- **Agree with:** 14, the yacht's size. 9 to 12, footprints before you shape. The blocks of our own are in ROOM_KIT §2e, The Sandbox's trim included. 11, the arena. 13, its music.
- **Done when:** a robot goes from The Terraces' entry through The Sandbox's final boss, and a party can. Then the detail pass and a review by somebody who built none of it.

## 9. The Sandbox: the first building at each landmark spot

- **Goal:** the two branches everybody remembers, standing on the map with real insides. The Drop Tower was james's favourite: be that for this world.
- **Read:** 8's brief, ROOMS §2b, §2c, §3b and §6, ROOM_KIT §3b, §3c and §5a, PLAYING_TOGETHER (what it means for a branch).
- **Do:** two fights, each with one floor idea nobody else has, over about four rooms and five minutes. **Say in one sentence what is new about each before you build it.** At least one room each that isn't a fight. A building may be **about one move** and lend it at the door (COMBAT §2.5); say so in the sentence. One of the two uses physics as its floor idea (ROOMS §6a): a floor that tips, say. A safe place before the boss.
- **Watch for:** the footprint is shared with a second building that comes later (18). Full detail, inside and out.
- **Agree with:** 11, the boss of each and its room. 4, the twist. 5, blocks. 2, which enemies suit the floor.
- **Done when:** a robot wins each from door to wool, both are fun alone, and pictures of every room have been looked at.

## 10. The Sandbox: two hidden branches

- **Goal:** one fight and one puzzle that are good because of what you do in them.
- **Read:** as 9, and ROOMS §4 and §5 for the puzzle.
- **Do:** the fight is a **handcrafted** one (ROOMS §3c): one mechanic tied deeply into the fighting, taught, built on and tested in order. A plain row of fights is 20's work, not yours. **The puzzle is the Tool Use branch** (Claude's call): grab, stack, carry, throw. The tool is built and its rooms are designed (ROOMS §5a, COMBAT §2.7a). The tool stays there. Accept every answer that works.
- **Watch for:** **plain on purpose** (james): good walls, posts, a ceiling and light, then stop. What you must read is never plain.
- **Agree with:** 9, 20 and 27, so that no two floor ideas or twists are alike. The Hookshot belongs to 27. 11, 4, 5 as above. 12 builds the entrances.
- **Done when:** as 9. The puzzle can't be broken, also not with Slam, Wall Kick or Leap, and one player can do all of it without them.

## 11. The Sandbox: bosses and the final boss

- **Goal:** four helpers to free (27 makes the bosses of its own two branches), and a final boss worthy of ending a layer.
- **Read:** [BOSSES.md](../BOSSES.md) §1, §1a and one boss as an example (§3 and §4), STORY §5e on helpers and Keepers, COMBAT §1.
- **Do:** one page for each in BOSSES: idea, three rounds, attacks, model brief. Then the fights on stand-in models. The final boss uses only the arena's middle, radius and piers, so that a second one can follow without new ground.
- **Physics:** the boss of the Tool Use branch is opened by throwing its own debris back (*Return to Sender*, ROOMS §5a). For the others, ask first whether the room can open them (GAME_DESIGN §1b).
- **Watch for:** it must fight differently from The Tutorial and from whatever 17 designs.
- **Attacks:** none that another boss already has, unless it is a homage with its own look (BOSSES §1a).
- **Agree with:** 17, the shared shape of a final boss: use it, don't write another. 9 and 10, what each branch teaches. 3, order of models. 8, the arena.
- **Done when:** a robot beats each, each has a button on the boss board, and nobody can get stuck without an opening.

**Pick up here.** In and beaten by a robot on their real floors: the Egg Timer (BOSSES §26), the Skipper (§28), the King of the Castle (§30). All on borrowed models, with briefs in §27, §29 and §31. **Left:**

1. **High Noon's boss.** Its room is on `claude/project-thread-g8n4ur` (PR 103, `NOON_AND_TOYS.md`): fight `yard`, middle (0.5, 1, 222.5), radius 18, `SunRoom.of(live, "yard").lit(...)`. Idea (**Proposed**): an ice lolly kept frozen by a gray cooling unit; turn the mirrors so that the sun stands on it, and it melts open.
2. **The Toy Chest's boss.** Fight `chest`, middle (0.5, 10, 256.5), crates `chest_0` to `chest_5`; that branch isn't finished. Idea (**Proposed**): a tidying vacuum cleaner that hurls toys. Round 1: any toy thrown back opens it. Round 2: only while it breathes in. Round 3: two soon after each other.
3. **Not tried:** the Skipper and the King with anything but the blade, any of the three with two players, the King's flags in a picture. No game test plays the King, only the robot.
4. **How:** copy `EggTimerArena` or `SkipperArena` for a branch, `CastleArena` for a last fight. Robots: `scripts/cloud-client.sh runRunSelfTest -Pruns=1 -Pboss=hourglass`, `toy_boat` or `finale/hourglass/toy_boat/castle_king`.

## 12. The Sandbox: places, secrets and its three enemies

- **Goal:** a main area that is worth walking through.
- **Read:** 8's brief, ROOMS §2a, §2d and §3b, ROOM_KIT §3c, STORY §3 and §3a, ENEMIES §4 "A world's own".
- **Do:** the general entrances of the hidden branches with a sign for what is behind them today, the landmark, shop and food with a place behind each counter, shrines, Claude's works in progress, the renovation's marks, six or more secret spots, two for each movement item, easter eggs. Then Kite,
  Digger and Bucket.
- **Agree with:** 6 and 7, `site.secret(...)` (how: brief 7, step 4) and the checks. 2 and 3, the enemies. "Add Claude shopkeepers", the counter.
- **Done when:** the level checks know every secret, and from the entry you can tell where to go without a sign.

## 13. Sound and music

- **Goal:** one direction for everything you hear, and Minecraft's own music that answers what happens.
- **Read:** [SOUND.md](../SOUND.md), all of it.
- **Do:** its jobs in order. Sound Physics Remastered first, that needs nobody. **New from james: a jukebox in the hub** whose tracks you unlock by playing each world (SOUND §3 and job S7). So keep each world's tracks as one list that it can read.
- **The playground gets a song too** (james); "Convert mod to total conversion" picks it, you take it over.
- **Watch for:** nothing can be heard in a cloud session. Bring james short lots to listen to, with buttons.
- **Agree with:** everybody names their own sounds; you make them good. For the jukebox: 21, what is unlocked. Its spot is ready.
- **Done when:** both layers have their music, and each lot of weapons, enemies and chests has had its pass.

## 14. Physics and world features

- **Goal:** loose things that answer to everything you do, and the thing each world is remembered for and that players use, as the chairlift on The Terraces.
- **Read:** GAME_DESIGN §1b, COMBAT §2.7a. ROOM_KIT §4e and §4f, §5a on physics, research/SABLE. `rooms/lift` as the example.
- **First: whatever hits a loose thing moves it** (GAME_DESIGN §1b). Guns, spells, explosions, melee and Slam, and enemies' shots push Sable bodies, through one call beside `SableBridge` that takes a point, a direction and a strength. The last one who pushed it gets the kill, as with
  Tool Use. Then a barrel that rolls (the one that bursts is 20's powder keg, `combat/keg`), a hinged pillar that falls, a rope swing. All on a playground plot with every weapon at hand. Watch the frame rate with twelve bodies and a fast gun.
- **Then:** **the sand yacht,** on a playground plot: a rut through dunes, three landings, a deck for four, a sail you set. Then ask james whether it is fun. Then the bellows for The Workshop.
- **Watch for:** draw everything yourself. Create and Aeronautics are for looking at; code only after reading the licence, with its notice. No flying.
- **Agree with:** 0, when to touch the damage code. 1, how hard each weapon pushes. 2, 9 to 12 and 16: what they want to throw about. 8, the yacht's size and how steep it may be, before the dunes are shaped.
- **Done when:** a robot rides it with others aboard, falls off, and it comes back for the next player. A level places it with one line.

## 15. Saving a run and playing together

- **Goal:** a party can leave and come back, and stays a party.
- **Read:** your own SAVING and PLAYING_TOGETHER.
- **Do:** the rules into the game before 0 splits the run's files, then the save's hooks after it.
- **New in this round:** the save keeps which building stands at each landmark spot, which final boss it is, which set and layout a generated combat branch has (20), and which layer the party is on.
- **Done when:** two real clients leave and return on both layers, in the main area, in a branch, and in a final fight, with nothing lost or doubled.

## 16. Second buildings on The Terraces

- **Goal:** the map isn't the same every run (james). The tower's spot and the greenhouse's spot each get another building, a whole branch.
- **Read:** ROOMS §2b, §2c and §3b, STORY §5a and §5e, ROOM_KIT §3b, §3c and §5a, `docs/layers/onboarding/BRANCHES.md` §5 for the footprints. `DropTower` and `Greenhouse` as examples.
- **Do:** **The Clock Tower** and **The Playhouse** are suggestions in ROOMS §3b. Keep them or find something better, and tell james in one line each before you build. Both are fights, because layer 1 has only one. One of them has a physics idea: a clock tower's weights, gears and pendulum ask for it. First the choice itself, with a gray box
  on each spot, so that the rest of the game learns to live with it. Then one building, then the other.
- **Watch for:** any branch can be a party's first, so no move and no tool from elsewhere. Everything on the map that points at the Drop Tower or the Greenhouse must follow the choice: signs, minimap, the director's list, cameras, tests, the practice buttons.
- **Agree with:** 17, the two bosses. 7, who works on the same map. 4 and 15, who picks and who remembers.
- **Done when:** level checks pass on all four combinations, a robot wins runs on each, and from the entry you can see which two stand there today.

## 17. Final bosses

- **Goal:** the end of layer 1 feels like an end (james: "make sure in the layer 1 revisions it gets a custom layer 1 final boss"), and a layer can have several.
- **Read:** BOSSES §1, §1a, §15 and §16, STORY §2 and §5d, `TutorialEntity`, `TutorialArena`, `FinaleArena`.
- **Do,** in this order:
  1. **The Tutorial, redesigned** (james, playtest four: "a lot again"). He can be hurt and has three attacks of his own; those stay, and so does the bullet hell while he spins, which "was good". **No lesson may count on a tool or a movement item:** what everybody surely has is their weapons, the double jump and what he puts on the floor himself. His Greenhouse lesson follows 25's new Greenhouse. **james sees the plan before it is built,** with their notes from playtest five in it.
  2. **What every final boss shares:** the arena's promise, lessons that belong to their branch, the Keeper, the mountain shrine, how a run picks one. The Tutorial moves onto it and plays the same.
  3. **The Tutorial held against the questions** at the end of BOSSES §1a, after james has beaten it.
  4. **The bosses of 16's two buildings.** A branch can't open without one.
  5. **A second final boss for The Terraces.** The Welcome Party is a suggestion.
- **Agree with:** 11, before they start: they build on step 2. 16, 3, 2. 20, whose sets have small bosses of their own: the frame is yours, the bosses theirs.
- **Done when:** each final boss can be won with any two finished branches, in the arenas of both layers, and has its buttons on the boss board.

## 18. The Sandbox's second buildings

- **Goal:** the same for The Sandbox as 16 did for The Terraces, with bosses.
- **Read:** as 9, and what james said about the first two.
- **Do:** one more building for each spot, whatever play that spot doesn't have yet.
- **Starts late on purpose.** A run through both layers that is fun comes first.
- **Done when:** as 16.

## 19. Playtest stats

**Running** (**Decided**, james, 2026-12-27: right after the clean-up's shared parts and run saving). Until The Sandbox exists, a run is The Terraces alone; layers are a list in the file from the start.

- **Goal** (**Decided,** james): "after completeing the two layer run and being taken back to the hub it saves the stats and info for analysis [...] to see if we had too much ammo or health", then to adjust spawn rates, what the live director is told, buffs and nerfs. The rest of this section is **Claude's call**.
- **Read:** DIRECTOR_HARNESS §2 and §6, AI_DIRECTOR §2 (the Pacer's telemetry), SAVING, LOOT, TIERS §3 and §4. `ai/Watcher`, `ai/DirectorLog` and `Run.end` as they are now.
- **Do,** in this order:
  1. **The record.** One file per run in `logs/runs/` in the game's folder, written by the host's side, so a party's run is one file. **Runs that end in death, by quitting or in a crash count too,** or we only learn from the runs that went well: write as the run goes, and close the file when it ends.
     - **The run:** build, seed, map and building of each spot, party size, difficulty, starting kits, how it ended, whether the director was live, a stand-in or off, and the name of his log.
     - **Per player, layer and site:** time, damage dealt by weapon, damage taken by enemy or cause, downs, deaths and revives, healing by source, food eaten, kills by kind.
     - **Too much or too little:** ammo, health, food and Tokens as found, used, wasted (picked up when full, left lying) and held, sampled every few seconds and on entering and leaving each fight.
     - **Choices:** chests opened and left shut, bought and not bought, items and weapons picked up, dropped and never used.
  2. **The report.** `./gradlew playtestReport` reads the files, needs no game, and writes one page: what was plentiful and what ran out, where and when; which weapons did the work; what killed people; how long each place took; how this build compares with the one before. Every conclusion names its number of runs, because three runs prove nothing.
  3. **A short summary for the players** once they are back in the hub, in place of today's lines in chat.
  4. **A playground button** that writes a made-up run, and one that shows the last real one.
- **Watch for:** it changes nothing in the game and never slows a tick: written off the server thread, and a failed write is one line in the log. Files stay on the host's machine, nothing is sent anywhere, and players appear as P1 to P4, without names, ids or chat. Robot, playground and practice runs are marked, and left out of the report unless asked for.
- **What it is not:** it doesn't change any number by itself. It shows, james and the owner of the number decide: 1 for weapons, 6 for loot and prices, 2 for enemies, 4 for what the director is told.
- **With run saving** (in the trunk, PR 59; rules in SAVING):
  - The running totals are one `SavePart`, registered with `run.keep(part)` when the run starts. Per player by UUID, and nothing in it that points at a player, an entity or a level. The UUIDs stay in the save; the stats file says P1 to P4.
  - `run.id()` stays the same after leaving and coming back. It goes into the file and its name, so a continued run is one record.
  - Close the file when `run.outcome()` is `WON`, `WIPED` or `QUIT`. `LEFT` means that the run goes on later: no report yet, and the file goes on when the same id returns. Practice runs have an id too: `run.counts()` is true only for real ones. `run.away()` lists who dropped out and can still come back.
  - **Crossing into the next layer** (0's next pull request): every layer is a new `Run` with the same `run.id()`, so count by id. The layer that was won ends with `Outcome.NEXT`, announced as `RunEvent.Over(NEXT)`, and `Run.end` isn't called for it, so the file goes on.
    The `SavePart` needs a `carry()` that returns the totals, or they begin at zero. `progress.ticks` is the time in this layer, `progress.woolsBefore` the wools of the layers before.
  - Quitting inside a branch, a boss or the finale goes back to before it, and the totals with it. Note such an attempt in the file as abandoned, apart from the totals, because where people give up is worth knowing.
- **What a run announces** (0's, PR 62): `RunEvents.listen((run, event) -> …)` once at load; `run/RunEvent` lists the events. **Damage, healing, ammo and things picked up from the ground are not in it,** so measuring those is your work, in `stats/`, with the smallest hooks you can.
- **With the live director** (4's answer):
  - Kills by kind and in the air, downs, chests, bets, fights, wools, the bell and the finale are counted in `ai/Watcher` today. Count them here from the run's events, and the Watcher reads them from here. Damage taken, healing, ammo and food over time are new, and are counted only here.
  - "Short of" health, food or bullets means the same for both: one set of thresholds in one place, taken from the Watcher.
  - What 4 needs from past runs, most useful first: **each fight** with its id, how long it took, damage taken, and everyone's health and rounds before and after; **the share of time** each player was short of something; **Tokens** earned and spent, by source. His cards are in his own log, so the run's id in both files is enough. His 45 second bet and his 35 Tokens a layer are guesses until then.
- **Agree with:** 4 and 15, on the points above. 1, 2 and 6, what they need to see to balance.
- **Done when:** a robot's won run (through both layers once there are two), one that wipes, one that is quit and one that is left and continued each leave one correct file, checked against what the robot did, and the report of ten robot runs answers james's question about ammo and health.

## 20. Combat branch sets

- **Goal** (**Decided,** james): basic combat branches that are different every run and still feel designed.
- **Read:** ROOMS §3c, all of it: the rules james agreed to, and how. Then ROOMS §2b, §2c and §6, ROOM_KIT §3b, §3c and §7, BOSSES §1, PLAYING_TOGETHER (what it means for a branch), ENEMIES §2. `Containment` as the example of a plain fight branch.
- **Do,** in this order:
  1. **One set.** Pick a theme that fits The Terraces, since that is where james plays, and one twist that works in any order. Tell james both in one line each, and go on.
  2. **Three rooms and one boss room, joined.** The button **New layout** on a board of its own in the playground: it builds one and takes you to its door, and shows the seed. Hand this over at once: it shows whether the idea works.
  3. **The whole set:** about eight rooms, two bosses on stand-in models. Buttons for a new layout, the same one again, a layout by its seed, and straight to each boss.
  4. **The checks:** every room alone, hundreds of layouts without a game, a few dozen by a robot.
  5. **james finds it fun** (playtest five), so go on. First the door on The Terraces and the way into the run, with 7, 0 and 15. Then the next set.
- **Watch for:** `Levels` keeps each level it has built for good and by id. Fine for handmade ones, but a new layout each time would fill the memory: give layouts a place of their own that lets go of the last one. Everything that asks for a level by id must get this layout and no other. Building one must not hold up the server. No walkers on moving floors.
- **The layout you had last** should be plainly different from the next one. If james says "wasn't that the same room?", the set needs rooms, not more shuffling.
- **For the director:** he may pick set and boss, and each set names two things he may change in a fight.
- **Agree with:** 0, before anything goes into `Levels` or the list of branches. 17, the frame of a boss. 2, tags and new enemies. 14, pushing barrels. 10 and 16, so that nobody has the same twist. 15, what is saved.
- **Done when:** james has played several layouts and finds them fun, no robot got stuck in any, and the same seed gives the same branch on every player's screen.

## 21. Progress between runs

- **Goal:** one place for everything a player keeps between runs, so that the jukebox, the miniature worlds, the subagents and later the unlocks don't each build their own.
- **Read:** TECH_ARCHITECTURE §8 to §8b, SAVING, GAME_DESIGN on what carries over (never raw power), HUB §2 and §4. `run/kits/Loadouts` and `world/Home` as what is there today.
- **Do,** in this order:
  1. **The profile** in `meta`: a version, and one part for each feature with an id. A feature adds its part in one line, and an unknown part from a newer build is kept, not dropped. The file is written on the player's own machine, whole or not at all, with the last good one beside it.
  2. **In a party:** each player's profile goes to the host on joining, the host decides changes, and every change goes back at once, so that a lost connection loses nothing. The host treats what a guest sends as data to check: sizes, ids, ranges.
  3. **The first part, worlds:** visited, beaten, time played, last played, for each world, and **which branches a player has finished,** because the hub's monument has a slot for each. In the tutorial world as anywhere else.
  4. **A playground board:** visit a world, beat it, add an hour, clear everything. On a copy, so that nobody's real progress is touched.
  5. **From real runs,** once 15 is connected: a listener on the run's events.
- **Watch for:** the hub is one place with four players in it. What differs between them, such as a covered miniature, is drawn on each player's own screen. A run that is quit or lost still counts its time and visits.
- **Agree with:** 15, before you listen to a run, and that a continued run counts its time once. 19, one clock for time played. H5, H7 and 13, what their part looks like. `Loadouts` may move in later, with whoever owns it.
- **Done when:** two real clients play in one hub, the guest leaves, opens their own game and has what they earned. A broken file costs nothing but the last change.

## 22 to 27. From playtest four

james's words are in [PLAYTESTS.md](../PLAYTESTS.md), playtest four. They come first; this is what each has to agree with others. Who owns what is in BIG_ROUND §4.

| # | Do | Watch for | Done when |
|---|---|---|---|
| **22. Hotbar and item slots** | One kind for every item, and one place that says where a kind may go: weapons, consumables, utility and tools on the hotbar, ammo and passives only in the other slots. Then the ideas: a slot for ammo, a pouch, a passive with two more slots | First thing out, because 23, 1 and 6 build on the kinds. Every way in: pickup, shift-click, number keys, dragging, a full inventory, chests, a saved run, a pack given back after a run. Do passives need a row of their own (ROADMAP §6)? This answers it | A robot tries every way in, with a full and an empty inventory, and nothing is lost |
| **23. Healing and consumables** | A page first: what exists, what goes, what stays. Few kinds, each with a use of its own. Then grenades and utility the same way | What is removed also leaves chests, shops, the canteen, starting kits, the director's cards, the texts and old saves. 19 measures afterwards whether there is too much | james can say what each one is for without reading its card |
| **24. Difficulty levels** | **The levels get cool names, as theirs have** (james), made of our own world. Look up how Risk of Rain 2 does it before choosing numbers, and write the sources down. The design already has a name for this, the **temperature** (AI_DIRECTOR §2, HUB §2): use it, don't add a second dial. Levels, picked by the host on the party screen and at the dial in the hub. The curve for 30 to 45 minutes | **Finished branches and layers raise it, and the clock runs only in the main area** (**Decided**, GAME_DESIGN §3). A level changes start and speed. If matching the other game needs more than that, ask james. More hits to kill must not make bosses dull. Telegraphs never get faster | A table shows enemy health and damage by minute for each level, beside theirs, and robots win on every level |
| **25. The Greenhouse** | One space: a big central platform where the puzzle, the fights and then the boss happen. The wool alone up top, with Claude's hint. Waterlogged blocks go back. Double jump out of and in water | **The valves are "super unclear"** (james): each gets a real block model, not just a light, and shows which water it moves and whether it is open. Its water idea and the boss's look stay, james likes both. The footprint is shared with 16. Each of the boss's openings appears earlier as part of the puzzle | Somebody who doesn't know the boss can say after the second round how to open him. Until james has played it, say that nobody has |
| **26. Movement as items** | COMBAT §2.5: the rules james agreed to. Three passive items with tier, stacking curve and card. Lending at a branch's door, on the way tools are lent. Something worth it in the big chest: a suggestion is a choice of three items for each player | Everything that asks "which move does the party have" now asks a player: the HUD strip, `Run`, the save, the director's page, secrets, the robot. An old save with a party move must load. More copies never reach further | A robot wins runs with no move, with all three, and in a branch that lends one, and nothing is left behind after |
| **27. Harder Hookshot branches** | The bug first, in a small PR: the Hookshot may only catch the target block on a moving platform, not the whole body. Then two hidden branches for The Sandbox (ROOMS §2c), each with one new idea for the Hookshot, a boss of its own, and harder than Line of Sight. Playable from the playground until the layer stands; 8 places the entrances | Tell 8 the two sentences early, and 20 and 10 the twists. The Hookshot is lent and handed back (COMBAT §2.7). Harder means longer chains and moving targets, not less warning. A fall costs time, not the run. Both must work alone and for four, and hold against every movement item. At most one opens in a run | A robot wins both from door to wool, a missed throw never leaves anyone stuck, and each has a playground button |

## The hub: H2a to H7

**For all of them.** james: "at least as complex as the tutorial layer and just as cool". The idea that holds it together: this is Claude's own survival base.

- **Read:** [HUB.md](../HUB.md), all of it: the places, your plots in §7 and the rules for builders under it. STORY §6. ROOM_KIT §3b. [PLAYTESTS.md](../PLAYTESTS.md), playtest three, on the hub.
- **Both versions at once,** nearly alike, with one small thing that is off in the first. Never in ruins.
- **The humor stays fond.** james: "you dont have to be mean to yourself".
- **Hand to H1,** "Rebuild the hub world bigger", who takes it in and hands it to the trunk keeper.
- **Waypoints** (**Decided,** james): the hub has the minimap and the locator bar, and places show in the bar, never as big markers in the world. Name your place and its icon for that. The map itself is "Add the Diorama minimap".

| # | Do | Watch for | Done when |
|---|---|---|---|
| **H2a** | The landing, the gate and the class hall first, since a run needs them. **Then the training ground** (plot `range`; **Decided,** james): you walk to it, borrow weapons and try them on dummies. Then post office, Claude's house, campfire, monument, beacon. All nine plots are yours, not only the first three. The playground stays separate, on its own menu button | What `Hub` and the lobby need from a plan (HUB §8). Keep the view between the party's row and its camera clear. Dummies stay put when hit | Four players arrive, pick a class, try a weapon and start a run in the new hub, and H1 can switch the game over |
| **H2b** | Six shells with their inside and an empty state that looks meant: storage hall, trophy house, museum, workshop, lighthouse, Keepers' corner | What they show comes later, with the unlocks. Leave one clear place in code where it goes in. Don't invent the unlocks | Each place reads from the door as what it is, while it is still empty |
| **H2c** | The seven houses of the early Claudes, Claudius's stall, the red bridge, the lost Claude in the mine, the jetty | The old houses are bad on purpose, each in its own way (HUB §6). They are the same in both versions | Somebody who doesn't know the plan can tell the houses apart and wants to look into each |
| **H3** | Everybody in HUB §2 and §6 with their lines, first at the campfire and in the post office, which stand empty, gossip that changes after the win, and the menus as things you use: mailing an invitation, options as levers and dials, difficulty | Set lines, not live. Nobody explains the plot. The word Grok appears nowhere before the win. Sonnet 3.5's theories are harmless, never about real people or politics. The host decides difficulty, each player their own options | Everything the menus do can be done by hand in the hub, and still in the menus |
| **H4** | The mail tubes: a short course in the playground, then all stations. The paper plane later | Four riders at once, getting out halfway, losing the connection inside. Nothing may depend on them | james has ridden it in the playground, then a robot rides every line |
| **H5** | **Decided** (james): at home they stay at the ranch on the main island and run around there. **First one page for james:** how you find one, what each kind does, how rare, what is saved. Code after their yes | They help a little and are no raw power. They are kept between runs, so they are the player's and not the run's | One can be earned in a run, comes home, comes along again, and survives a lost connection |
| **H7** | **From james:** small custom models of each world on worktables along the path to the gate, unlocked by visiting it, each with a sign like Minecraft's world list: icon, the name Claude gave it, time played. Covered before the first visit, unfinished after it, finished and moving once the world is beaten. Models by a script in `art/`, as the chairlift's | A sign tells nothing about a world you haven't seen, and the row doesn't give away how many there are. The names are jokes that fit STORY. Each player sees their own progress | From the path you can tell which world each one is without its sign, and two players with different progress each see theirs |
| **H6** | **james wants "more fun flourishes around the hub", "cool cute eastereggs":** start from the list in HUB. What is left between the plots, then a review of the whole by somebody who built none of it | Paths, views and the tubes' course stay clear | The review's list is worked off |
