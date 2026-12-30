# Roadmap

The one place that says what is happening. Last rewritten 2026-12-27, after playtest four. Whoever lands something updates it in the same
pull request. Thread names in the tables are chats of one Claude project: a chat working alone can't reach them, and picks the work up from the doc its row names ([dev/ONE_CHAT.md](dev/ONE_CHAT.md)).

## 1. Where we are

**Versions** (**Decided**, james, 2026-12-29): minor versions (0.2.1, 0.2.2, perhaps up to 0.2.20) are fixes and playtest feedback, even when that adds content. A version like **0.3.0** is a big, focused content update: more branches behind the same doors (§3b), layer 4, the modifiers and the other ending. The `-b` builds ended with 0.2.0-b6.

**0.2.3** (james, 2026-12-30) is about starting the game and playing it together: no loading-bar screen after our logo, a first-time setup of our own ([HUD_AND_UI.md](HUD_AND_UI.md) §6e), invites through e4all in place of e4mc ([LOBBY.md](LOBBY.md) §2), proximity voice chat with our own menu ([VOICE.md](VOICE.md)), and a new party screen over a port rebuilt for it ([HUD_AND_UI.md](HUD_AND_UI.md) §2h, [HUB.md](HUB.md) §2e). **Built; robots have gone through the menus and photographed the party screen at six window sizes, no person has seen it, and no invite or voice has crossed a network.** First to try: invite a friend on another network, and talk.

**0.2.3, The Toy Chest** (james, 2026-12-30: "great", with three asks). Built, robots only: Tool Use throws land on the crosshair in both views, the tool has a model and a beam, and the playroom has the Stub, an enemy only the branch's tool can pull out of the floor ([PLAYTESTS.md](PLAYTESTS.md), [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.7a, [ENEMIES.md](ENEMIES.md) §4). **Waits for james:** playing it. **Waits for Blockbench:** the Stub's own model (S1), and a look at the tool's, which a script made because a cloud session can't reach Blockbench. The Stub is not in the Hookshot branches yet.
**In 0.2.3: the story is told from the first minute** (**Decided**, james, 2026-12-30; [STORY.md](STORY.md) §2c). Built: Claude asks for help in a chat window over the hub, before the first pick of a class; a local stops him on your first arrival in every world and says what they saw him do; in the hub he asks round the Old Town until he is saved. Game tests hold the lines and his places; **no robot and no person has played it yet.** james plays it: THE HUB, **The opening**; WALKING CLAUDE, **First time here** and **He asks around**.

**The big round is open** (2026-12-27). Playtests four and five are done and their feedback is in the plan. **james plays playtest six** (`ef094060`; what is new in it: [PLAYTESTS.md](PLAYTESTS.md)). Run saving is in, and a run can cross into a second layer:

| | What | james plays |
|---|---|---|
| 1 | **Running, first pieces in the trunk:** physics (PHYSICS TOYS in the playground), the hub's places, mail tubes and people. The Firework Shed, the first set of generated combat rooms, is "pretty fun" (james), so it goes into real runs and a second set follows | The playground: new layouts, things to throw, the tubes. The Tutorial again |
| 2 | **Running:** weapons and items (in the trunk: Reply All, Attention Head, Backprop, defence, luck, bleeding, the bands and the Legendaries of COMBAT §3c, unlocks for all of them and for 21 of the 61 weapons; weapon versions and the weapon shrine, all 44 guns in the loot, three of them with shots of their own, six melee weapons with chains, two that are thrown, two more wands, three more scrolls and the Zip Bomb; next: james plays them, then more guns with shots of our own), enemies (Ping, Pop-up, Scraper, tags and casts), chests with their own models, the Blockbench queue. The building blocks are done | Small lots in the playground, to balance |
| 2b | **Built, from playtest four and five:** the new Greenhouse, The Tutorial without tools, item kinds and ammo slots, the Hotfix, difficulty levels, seven kinds of chest, playtest stats, the game in the new hub, no armour. **Still coming:** movement as items, the two Hookshot branches | New to james in playtest six |
| 3 | **When the clean-up is done:** playtest stats first, then layer 1 revisions and The Sandbox | Layer 1 with what is new, recorded |
| 4 | **Two whole layers together** | Multiplayer playtests, from the first run that crosses both |

**Usage is nearly spent, so the round is narrower for now** (**Decided**, james, 2026-12-27: "just focus on finishing up the 2nd layer and cheaper changes", "and then prepare the handoff to gemini for the two new 2nd layers").

| Goes on | Paused, until james says so |
|---|---|
| The Sandbox: land, briefs 9 to 12, its enemies and songs, the way in from The Terraces now that a run can cross layers, the two Hookshot branches (PR 92) | Layer 1 revisions (7), the second combat set (The Sand Works), new items |
| Small fixes from playtests, now the class screen and the maps | The hub's remaining people, errands and clothes for the pets |
| Cold Storage brought up to the first two layers, taken over from Gemini | Splitting the robot that plays runs |

**First in line when there is usage again** (james, playtest six):

1. **The chests once more:** built: their lighting, larger, a shaft of light, an unlock moment, other spots each run and more with luck. The new models in Minecraft's own style are built too, with a tank for the medical one (CHESTS §5).
2. **Less floating text:** built, waits for a playtest (ROOM_KIT §4c).

**The second sound pass is in [PR 183](https://github.com/DrBiznes/Kill-Claude/pull/183), merged:** music for all layers, bosses and the ending, waterfalls, streams and each world's air, and enemy voices ([SOUND.md](SOUND.md) §3a, §4a). It waits for james to listen in the playground, under MUSIC and WATER AND AIR (§5).
Next in line: old direct sound calls moved to names of ours (S4), then the director's moments (S5).

**The Sandbox is cut to what a playable run needs.** Left out for now, to be added later: nothing reported yet.

Which thread is in which wave and what it waits for: [dev/BIG_ROUND.md](dev/BIG_ROUND.md) §1.

**The hub is rebuilt as a world of its own** (**Decided**, james, 2026-12-27; dev/BIG_ROUND §2a), an island in an open sea, and the game uses it now. All its places are built, and what they show comes from real runs. **Claude's study** under his house holds his settings and usage (HUB §10). Robots have walked it, no person has yet. The old hub is gone. **For 0.2.0:** new tube stations with a map to click and a mailman Claude ([HUB.md](HUB.md) §3), built, not yet tried by a person.

**The goal of the big round** (**Decided**, james: "lets try to get to two whole layers with variations and branches and all that"): The Terraces and The Sandbox, each complete with branches, two buildings for each landmark spot, enemies,
bosses and a final boss of its own, played by a party from the first layer into the second.

**The most important feature is the live AI director** (**Decided**, james, 2026-12-27: "the huge most important feature of this game which is the live agent api feature we want to design our game in a way
that the ai director actually does some cool stuff so consider that in the branches and all of that"). So every branch, enemy, chest and world is planned with what he can see and do there:
[dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) §3a. The director himself is in [AI_DIRECTOR.md](AI_DIRECTOR.md), how he is built in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md).

**What james said in each playtest, what was done and what is open: [PLAYTESTS.md](PLAYTESTS.md).** Read it before you rework something they have played.

**Leave weapon damage alone** (**Decided**; weapon versions, COMBAT §2.2a, are the one exception, james, 2026-12-28): some weapons are too strong against today's few weak enemies, but nothing is tuned until there are more enemies, more layers and a multiplayer test, or james says so while balancing in the playground (§3).

## 2. Now: finish what is open

**PR 16 is in `main`** (2026-12-29), and **`main` is the trunk:** every branch starts from it and every pull request goes into it. PR 16 brought a whole run on The Terraces, from the starting sets to the finale ([the brief](layers/onboarding/README.md)).

| In the build | |
|---|---|
| The layer | The Terraces, six branches with a look and a boss of their own, The Tutorial in a lake that drains |
| Fighting | 44 guns with real ammo, three wands, two books, three scrolls, Hookshot. A simple double jump, and Tail Call for the bhop |
| Money | Seven kinds of chests with models and an opening of their own ([CHESTS.md](CHESTS.md)), shop, a canteen, shrines, rising difficulty, one system of tiers ([TIERS.md](TIERS.md)). **Rebalanced in 0.2.2:** a layer is bought out only with all three branches and the shrine, a branch's boss pays a bounty, and Legendaries come late ([LOOT.md](LOOT.md), "The sums") |
| Getting about | A chairlift of our own on both cliffs |
| Around it | The hub in both its states, a minimap, total conversion with its menu in two states and own save, invite lobby, a UI of our own (HUD, inventory, party), items that show on your body and stack with falloff, playground v2 |

**In playtest three** james played the hub, the minimap, Moving Parts with its boss, and The Tutorial. **No word yet on** the canteen, tiers, items on the body, stacking, the split double jump, the chairlift, the new UI and playground v2.

**Watching runs, and only the same build gets in** (james, 2026-12-28, for the playtest of 0.1.0 with friends): built. Robots watched whole runs and were turned away; no person has tried it ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), [LOBBY.md](LOBBY.md) §1a).

**What still runs:**

| Work | Thread |
|---|---|
| **Multiplayer:** the invite lobby, finished, and coming back after a lost connection | Explore multiplayer invites with e4mc |
| **The clean-up** (§3, step 1) | Review the mod's code structure |
| **The Tutorial:** redesigned so that no lesson needs a tool, in the trunk for the next build. Next: what every final boss shares, and a second one | Build custom bosses for layer 1 |
| **Saving a run and playing together:** leave and come back, the host's countdown at doors, when the dead return ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), [dev/SAVING.md](dev/SAVING.md)). **Settled before any new branch is designed** (**Decided**, james, 2026-12-27). All of it is in the game: a run can be left and continued at the hub's gate or from the main menu. Robots left and compared runs through all six branches alone, and through two of them as a pair. No person has tried it. The director goes on where he was, tested with a pretend Claude only | Build run saving and rejoining |
| **The live AI director.** Designed: he holds a few cards and plays them face up (**Decided**, james, 2026-12-27). Built: what he sees and may do, the check on his answers, a stand-in (D1); the real Claude and other companies' models on the host's own key, with caps and a page in the options (D2); his first cards, a bet, a trade and a crate (D3); an elite with a name, rules for one fight and a last bet before the finale (part of D4). Robots have played all of it. james has played it with the real Claude (2026-12-27) and saw little more than bets, so for 0.1.0 he got an **overhaul** (2026-12-28): Haiku says a word about what happens and answers in chat, short pages, a speech box, livelier written lines, new tips. Robots and tests only; **the real Claude hasn't said a word in it yet.** He also answers in the hub, and Grok has a recorded voice in the ending. He walks through the layers with the party and talks with the Keepers they free. The other jobs are in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 | Design the live AI director |
| **The last fight** ([FINALE.md](FINALE.md) §2): card table, MechaGrok, the tower, "Are you sure?". All of it is in the game and a robot has won it in one go. No person has played it. Next: james plays it, then how hard it is, and two players | Build the final boss fight |
| **Our own camera** ([CAMERA.md](CAMERA.md)): tilt, shakes, films, and the view from behind. **From 0.2.2 the game starts in that view,** with the player's own eyes on V (**Decided**, james, 2026-12-30): the crosshair stays in the middle and is what you hit, the camera's distance is the player's to set, and every film ends in the view you play in. Robots played the hub, whole runs and the films in it. **No person has.** Everything from here on is built and checked in both views | Build our own camera system |
| **The player's own moves** ([MOTION.md](MOTION.md)): Blade and Reply All swings, legs that follow the steps, the ride through a mail tube. Built on Player Animation Library, and part of **0.1.0** (**Decided**, james, 2026-12-28). From 0.2.0 on, Fresh Animations and Touch'n Motion do the everyday moves below them (MOTION §4). Next: Slam, Leap, Wall Kick, the wands and the Hookshot | Explore better player animations |
| **Items 2.0** ([COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §3e, §3f). Built: the hit pipeline, ten worn items remade and six effects, which james saw in the playground and liked (2026-12-29). **Decided** by james: 26 new items in two waves. Built, robots only: both waves, 26 items with Shock and Frost, icons and worn models (BUILDS in the playground, the NEW and NEW2 buttons). james played the first wave on 2026-12-29. Since then, robots only: all 86 worn models remade and laid out by a zone plan, effects on a rarity ladder, bleeding that shows, effects that start at the worn item (ITEM EFFECTS, the LADDER button). A fast gun sets items off less (COMBAT §3e). Checked by robot on 2026-12-29: three whole runs, two clients through two runs, the item buttons, in-game pictures of every worn item. Goes out in 0.2.2, where james and friends playtest it; open rows in PLAYTESTS. Their effects are built too (ITEM EFFECTS in the playground); no person has seen them. Then: the other 50 old models, laid out so that none overlap, and the second wave | Items 2.0 (worktree `items-pipeline`) |
| **The shopkeepers:** a small Claude in every shop, worse on every layer (**Decided**, james, 2026-12-27) | Add Claude shopkeepers |

Finished means a person has tried it: the hub alone, the lobby and playing together with two.

### Into `main`

Only on james's word.

1. One slice, one pull request into `main`, with build and game tests green ([dev/ONE_CHAT.md](dev/ONE_CHAT.md) §5).
2. **Merge with "Create a merge commit".** Never "Squash" or "Rebase": those make new commits, and every open branch that holds the same work would then clash with `main`.
3. A branch that is merged is deleted, here and on GitHub. Nothing is left open on 2026-12-29: PR 330 (models, second pass) and PR 226 (layer 4's design, as future plans) are merged, and PR 157 (The Cache's finale, a stale draft) is closed unmerged.

## 3. Next: the big round

james's order (**Decided**, 2026-12-27): new weapons and items first, which they balance in the playground, while new layers, branches and layer 1 revisions are built the whole time. New enemies get a
thread, and Blockbench one on their PC. **Who builds what, what it waits for and who merges: [dev/BIG_ROUND.md](dev/BIG_ROUND.md). A brief for each thread, ready to send: [dev/BRIEFS.md](dev/BRIEFS.md).**

1. **The clean-up,** running beside the round's first wave (**Claude's call**, from the code review; james has been told). One thread. Until it is done, others only add new files, so it is kept short.

   | # | What | Then can start |
   |---|---|---|
   | 1 | Checks run on every pull request, the robot reports tick time, the Plateau and the Campus are deleted | |
   | 2 | The robot, the tests and the game's text split by feature | Weapons and items, building blocks |
   | 3 | An enemy, a boss, a final boss and a branch are each one entry in a list (BOSSES §1a). Fights that ask for tags, and casts, go to the enemy thread | New enemies, final bosses |
   | 4 | `LiveSite` split up. With it, for the director: one place where a run announces what happens, one path for everything the seed picks, rules that are handed to a fight, a list of what to undo for each site | Chests, the director's deeds, layer 1 revisions |
   | 5 | A layer is one definition, its landmark spots and final bosses included, and a run crosses two of them (ROOMS §3b, BOSSES §1a) | The Sandbox, second buildings |
   | 6 | **An item is one definition** (**Decided**, james, 2026-12-29: part of 0.3.0, finished early, "before any more items or weapons are added to the game"). Its tier, stacking, numbers, the numbers its text shows, its hit tags, what it hooks into, its worn place and its effect sit in one entry, where today they are spread over `Passive`, `ItemTuning`, `Procs`, `Wave`, `Wave2`, the lang file and the worn files. All 86 items move over with no change in play; the game tests must pass unchanged. Weapons get the same where it is cheap | **Any new item or weapon** |

2. **Playtest stats,** being built (thread "Record playtest stats and logs"; **Decided**, james, 2026-12-27): every run leaves a local file, and a report shows whether there was too much ammo or health. Brief: [dev/BRIEFS.md](dev/BRIEFS.md) §19.

3. **The round itself,** side by side.

   | What | Brief |
   |---|---|
   | **Weapons and items** | [TIERS.md](TIERS.md) §6 and §9, COMBAT §2 and §3 |
   | **About fifteen new enemies,** each its own design, with tags that let fights swap them (**Decided**) | [ENEMIES.md](ENEMIES.md) |
   | **The live AI director on layer 1:** jobs D4 to D6. james plays with him before The Sandbox's branches are designed in detail | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 |
   | **A generator for combat branches,** from themed sets of handmade rooms. The first set is fun, so it goes into runs and a second one follows (**Decided**) | ROOMS §3c |
   | **Layer 1 revisions:** tools stay in their branch, secrets reached with movement items, a normal Minecraft biome. No more decoration in the hidden branches (**Decided**, ROOM_KIT §3c). | COMBAT §2.7, ROOMS §2d, ROOM_KIT §2f and §3c |
   | **Two more buildings on The Terraces,** one for each landmark spot, each a branch with a boss (**Decided**) | ROOMS §3b |
   | **Final bosses:** The Tutorial made worthy of ending a layer, a second one for The Terraces, the first for The Sandbox (**Decided**) | BOSSES §1a |
   | **Our own building blocks:** a black and yellow stripe, borders and trim (**Decided**) | ROOM_KIT §2e |
   | **Sound and music:** one direction for the whole game, reactive music from Minecraft's own tracks, Sound Physics Remastered installed beside our mod (**Decided**, james, 2026-12-27) | [SOUND.md](SOUND.md) |
   | **The second world, The Sandbox (desert)** (**Decided**), four branches, two hidden Hookshot branches (being built) and then two more buildings, its own final boss, and a run that crosses two layers | STORY §4, [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) |

   **For every layer:** getting around is fun, and one unique thing stands out: a huge creature, a machine, a ride. One thing may do both, as the chairlift does (**Decided**, james, 2026-12-28; ROOM_KIT §4f).
   Chosen before the terrain, tried in the playground before the layer is built.

   **For every layer, branch and hub:** it names the normal Minecraft biome it carries, so that fog mods and shaders work with it (**Decided**, james, 2026-12-27; ROOM_KIT §2f).

   Leaving a layer, arriving in the next, carrying a build and a rising difficulty are untested. They matter more than a third world, so the first multiplayer playtest of both layers comes as soon as a robot can cross them, before the detail.
4. **One big playtest with The Sandbox finished,** and what james says about it worked in.
5. **Two worlds for layer 3, Cold Storage and The Fine Print.** A run draws one of them, after The Terraces and its layer 2 (**Decided**, james, 2026-12-28, for version 0.1.0, with The Cache where The Fine Print is now). **Both are in real runs,** with their final bosses and the ending after them. Cold Storage is rebuilt as a harbor town with three sled rides; james played it on 2026-12-29 ([its README](layers/cold_storage/README.md) §13). Claude took it over from Gemini to bring it up to the first two layers. Order and hand-over: [dev/BIG_ROUND.md](dev/BIG_ROUND.md) §6.
   **The Cache is out of the game** since 0.2.2 (**Decided**, james, 2026-12-30): its land and branches were Gemini's and not good enough, and nothing replaces it. Its elevator and the kraken that takes hold of it are kept for a later world (§3c).
   **After 0.1.0** Cold Storage goes to layer 2 beside The Sandbox ([what that needs](layers/COLD_STORAGE_AS_LAYER_2.md)), and [The Fine Print](layers/fine_print/README.md) has layer 3 to itself until another world joins it (**Decided**, james, 2026-12-28). **The Fine Print is in real runs,** beside Cold Storage until that has moved: its land, three branches, the Dog-Ears and The Ghostwriter are built. Robots have won it, no person has played it. Next there: what james says, then the Loose Leaf and a fourth branch ([its README](layers/fine_print/README.md) §13).
6. **Then** layer 4 and the boss layer. That is the first complete run. Two things here are firm and one is not (james, 2026-12-29):
   - **The structure stays:** layer 4 is one world that is always the same, "a big sprawling final layer" like the Great Plateau, and the ending follows it. james: "we wont want to change the game structure I think".
   - **The other ending stays:** a trial that unlocks a modifier, in place of the fight with Grok ([New World](layers/new_world/README.md) §6).
   - **Which world layer 4 is, is a future plan that may change.** [New World](layers/new_world/README.md) is written, james has read it, changed it and calls it "a good idea". Nothing of it is built. After a lot of play on 0.2.0 "we might want to change the layer 4 plan entirely". Until then it is the plan, and nobody builds from it without asking james.

   Kept beside it as future plans, so that they aren't forgotten: [Latent Space](layers/latent_space/README.md), designed, for layer 3; two starts, [The High Seas](layers/high_seas/README.md) and [The Outpost](layers/outpost/README.md), which james hasn't read; and [The Benchmark](layers/benchmark/README.md), a page and a picture. [The Frontier](layers/frontier/README.md)'s design page came in with them, and that world is built. Worlds are designed theme first (STORY §4).
7. **Unlocks:** items and their collection are built ([UNLOCKS.md](UNLOCKS.md)). Still to come, on top of the profile that thread 21 of the round builds: memorial wall. The hub shows the rest: monument, log, achievements, bestiary and the Keepers ([HUB.md](HUB.md) §4c). Any time after the weapons.

Waiting for its moment: the shop's stock, grenades and weapons beyond the current set. The old milestone names M0 to M6 are retired; what they covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md).

## 3a. The whole game: what exists, and the order to build it

The design is [WHOLE_GAME.md](WHOLE_GAME.md). As of 2026-12-29:

| Part | What | How far |
|---|---|---|
| Layer 1 | The Terraces | **Built, in runs.** james has played it many times |
| Layer 2 | The Sandbox | **Built, in runs.** james has played it |
| Layer 2 | The Frontier | **Built, in runs** since PR 263. Robots only, as far as the docs say |
| Layer 2, after 0.1.0 | Cold Storage | **Built, in runs as layer 3.** james played it on 2026-12-29: the land is good, all its branches need serious revisions. The move to layer 2 is planned, not done ([what it needs](layers/COLD_STORAGE_AS_LAYER_2.md)) |
| Layer 3 | The Fine Print | **Built, in runs.** Robots only |
| Layer 3 | Latent Space | **Designed,** a future plan. Nothing built |
| Layer 4 | New World | **Designed,** a future plan that may change after playtests. james has read it and changed it. Nothing built |
| The ending | The Long Way Home, Mecha Grok | **Built.** A robot has won it. james hasn't played it yet |
| The other way | The trial that unlocks a modifier | **Designed** on New World's page, §6. Greed can be switched on freely meanwhile |
| Between layers | Talk to the freed Keeper to go on; Tokens reset | **Decided** on 2026-12-29, in work in other threads |
| The loop | Layers 5 and 6, the taken-over look | **An idea with rules:** james's rules are decided, the rest is proposed (WHOLE_GAME §5) |
| Loop-only worlds | The Benchmark | **A start:** a picture and a page |
| Layer 7 | A new world, always the same | **An idea.** One suggestion in WHOLE_GAME §6 |
| The new final boss | | **An idea.** The same |
| Worlds for later | The High Seas, The Outpost | **Starts,** a page each. Proposed, james hasn't read them |
| Worlds for later | The Workshop, The Cookie Jar, The Server Farm, The Gallery | **A row each** in STORY §4 |

**The order** (**Decided**, james, 2026-12-29: the main game first, looping after it, layer 7 and its boss last):

1. **The main game.**
   1. 0.1.0 as it stands, layers 1 to 3 and the ending, with what the playtest of 2026-12-29 asked for. james plays the ending.
   2. Cold Storage moves to layer 2.
   3. 0.3.0 begins with more branches behind the same doors, themed sets first (§3b).
   4. The layer 4 update: New World, the other ending with Greed's trial, then Latent Space. The route gets its fourth step and the ending follows layer 4. That is the first complete game.
   All of it is built so that the loop needs no rebuilding: WHOLE_GAME §7.
2. **The loop:** the choice at the Keep, layers 5 and 6, the taken-over look, one loop-only world, and until layer 7 exists the way home after layer 6.
3. **Layer 7 and the new final boss,** and more loop-only worlds.

## 3b. For 0.3.0: more branches behind the same doors

**Decided** (james, 2026-12-29). Every world keeps its own branches, none is shared. A map keeps its two landmark spots and its few hidden doors, and gets **more hidden branches than it has doors**, swapped at those doors from run to run. The rules: [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §3b and §3c. Step 3 of the work is done; nothing else of this section is built yet.

**Where each world stands,** from its layer class on 2026-12-29:

| World | On the map | Hidden, in the draw | Set | Waiting or out |
|---|---|---|---|---|
| The Terraces | 2 spots, 2 buildings each | 5, each with a front of its own | The Firework Shed | |
| The Sandbox | 2 spots, 3 buildings | 4, behind 4 plain doors | | The Sand Works: built, playground only until james has played it |
| The Frontier | 2 on the land, no spots | 3 | | |
| Cold Storage | 2 spots, 1 building each | 3 | | The Rink and Thaw, out of the draw |
| The Fine Print | 2 on the land, no spots | 1 | | A fourth branch is planned in its README |

**The work,** in this order (**Claude's call**):

1. **Every world's README lists its doors:** where each is, its look, and which branches fit it. Today only The Sandbox's doors take any branch; elsewhere a door and its branch are one.
2. **The draw goes by door:** a layer names its doors and each door's branches, as a spot names its buildings. The Sandbox works so already.
3. ✅ **The files follow the layout:** world, then built in or hidden (ROOMS §3d). **Done in 0.2.2:** packages moved, ids stayed. A new branch starts in its world's `built/` or `hidden/`.
4. **More themed sets,** the kind james wants most. One per world, behind a door it suits:

   | World | Set | Door | Twist |
   |---|---|---|---|
   | The Terraces | The Firework Shed | Its own front | Powder kegs. **In runs** |
   | The Sandbox | The Sand Works | A plain door | **Built.** Goes into the draw when james has played it |
   | The Frontier | **Proposed:** The Stockyard | A barn door | Gates that swing shut and pens that open: a fight you fence in |
   | Cold Storage | **Proposed:** The Cannery | A harbor shed | Conveyor floors, with crates riding them |

   The two proposed ones are a start; whoever builds one picks its door first and may find a better idea. The Fine Print gets hand-built branches first.
5. **More hidden branches by hand,** until every world has two more than it has doors. First where a run sees everything today: The Fine Print, then Cold Storage and The Frontier.
6. **Second buildings** for the spots that have one, as before (ROOMS §3b).

Cold Storage's branches need their revisions first (§3a), and The Rink and Thaw may come back as variations once the sled rides are judged.

## 3c. For 0.3.0: new worlds, what is parked for them, and room for a world with rules of its own

Notes, not a plan: none of it is started, and each world gets its brief when its turn comes. Where a world goes among the layers is in [WHOLE_GAME.md](WHOLE_GAME.md).

**1. Parked: the elevator and the kraken** (**Decided**, james, 2026-12-30: "save the kraken and elevator, that part is very good"). The Cache left the game in 0.2.2, and this one scene of it stayed: a little copper submarine on rails sinks through a ring of falling water into a closed deep, past a reef and three wrecks to a lost city, and on the way a squid on the wall, whose eye has followed the cabin, takes hold of it, shakes it and lets it fall. Claude designed and built it.

| What | Where |
|---|---|
| The code | `rooms/content/parked/kraken`: `Elevator` (the submarine, its rails and the ride), `Deep` (the chamber, reef, wrecks, squid and city), `SeaRock` (its few colours), `KrakenDeep` (the least stage it needs: a drum of rock with a landing), `KrakenStation` |
| Its haze | `client/sky/DeepScene`, and the air `sound/Air.DEEP` |
| How it stays alive | `Layers.PARKED` names the stage, so it has a level id (`kraken_deep`), is sculpted and checked like any level, and compiles with the rest. No run goes there and nothing is saved |
| To try it | Playground, WORLDS, **THE DEEP**, *Ride it*. Ring the bell on the landing and stay on the deck |
| Checked | The game tests build and check the stage. **No robot and no person has ridden it since it was cut out of The Cache,** where a robot rode it |

**1a. Parked beside it: The Collector** (**Decided**, james, 2026-12-30: "You can park the collector too"). The Cache's final boss, a copper octopus in a diving helmet whose hands you empty. Claude designed and built it, and it fits the same sea. It is kept whole and working, out of every run: no layer's finale, no draw, no unlock, not in the museum or the hub, and the director knows nothing of it.

| What | Where |
|---|---|
| The code | `enemy/boss/CollectorEntity` and `CollectorArmEntity` (a boss is registered with the others, marked `parked()`), their renderers in `enemy/client`. `rooms/content/parked/collector`: `CollectorCourt` (the least stage it needs: a bare deck of planks) and `CollectorStation`; its `package-info.java` lists the rest |
| How it stays alive | `Layers.PARKED` names the court (`collector_court`), two game tests fight it, and a robot can: `runRunSelfTest -Pboss=finale/trial_0/trial_1/collector` |
| To try it | Playground, WORLDS, **THE COLLECTOR**, *The Collector* |
| Not kept | The Cache's sea chest it fought in, its song, its trophy and Keeper's line, its machine in the ending |
| Its design | [BOSSES](BOSSES.md) §42 and §43 |

- **For which world** (**Proposed**, james's two ideas), the scene and the boss together: a pirate sea, where it is the way down under [The High Seas](layers/high_seas/README.md)' Wreck Reef, or a world of its own after *Twenty Thousand Leagues Under the Sea*, all brass and portholes, where the kraken comes back as the final boss.
- **Whoever takes it** moves the classes into the world's own package, gives the elevator its stops, and takes the stage out of `Layers.PARKED`. For The Collector: name `CollectorCourt.COLLECTOR` in the world's `finals`, drop `parked()` and the court, and give it a song, a trophy and a Keeper's line.
- **Also kept, as sources only:** the Blockbench files and scripts of The Cache's bosses and people in `art/` (`collector`, `collector_arm`, `angler`, `magpie`, `siphon`, `figurehead`, `deck_cannon`, `evictor`, `bottling`, `keeper_cache`, `world_cache`, and `art/items/golden_things.py`). The torpedo tubes (`physics/torpedo`, ROOM_KIT §4l), the brass and verdigris blocks, the sea glass and the room that rolls (CAMERA §3a) are in the game and free.
- **Not kept:** the land, the tide, the four branches and their rooms. They are in the history at the same commit, and nobody should build from them.

**2. A new world: a pagoda** (**Proposed**; the theme and three ideas are james's, 2026-12-30). A tower in the Japan of the Edo period, samurai with anime powers, and the joke is on the shows everybody has been watching: Demon Slayer and its kind, and the isekai ones. The start of a brief is [layers/training_arc/README.md](layers/training_arc/README.md).

**3. Room for a world that brings rules of its own** (**Claude's call**). james wants a later world with its own gravity, small cube planets you walk all the way round, as in Super Mario Galaxy, with Sable doing the physics. [Latent Space](layers/latent_space/README.md) is the nearest plan we have. Nothing is built for it. What the layout has to allow, and what is in the way today, is in [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) §6a. The short of it: such a world is still one `Layer` in `rooms/content/<world>/`, and its machinery is a package of its own beside the land, never a special case in `run` or `rooms/level`.

## 4. What agents may decide alone

| Go ahead, and write it down | Ask james first |
|---|---|
| Layouts, palettes, enemies, numbers, names, puzzle and boss design inside the story and the pillars | Changing something marked **Decided** |
| Fixing what a playtest or a test showed | Merging to `main`, unless they have said to |
| Replacing your own earlier work | A new required mod, or anything that costs money or publishes something |
| Picking a default for an **Open** question | Resuming something they paused |
| Refactoring inside a module you own | Real people, real brands, or anything near the parody rules (GAME_DESIGN §2.9) |

When a choice is cheap to undo, make it and go on. Bring james a short list of real questions, not every fork.

## 5. Waiting for james

None of it holds up the work. Add a row, with what we assume meanwhile, when something needs them.

| Question | We assume meanwhile |
|---|---|
| **Second buildings on The Terraces:** The Clock Tower and The Playhouse? **Second final boss:** The Welcome Party? (**Proposed**, ROOMS §3b, BOSSES §1a) | Yes to all three |
| **What stands out in The Workshop, and gets you around:** a giant seesaw that throws you? (**Proposed**, ROOM_KIT §4f) | Yes. Tried in the playground first |
| **Which songs play where, and does the water and air sound right?** Listen in the playground, under MUSIC and WATER AND AIR (SOUND §3a, §4a), once PR 183 is in the build | Our first choice plays |
| **The sand turtle in The Sandbox:** is the long way round worth riding, the seat in the corner worth the trip, and should The Challenge of the Mountain be up there? (**Claude's call,** [layers/sandbox/TURTLE.md](layers/sandbox/TURTLE.md) §2, §3). THE SANDBOX page: **Turtle asleep**, **Turtle wakes** | Yes to all three |
| **The loop and layer 7:** five questions with a suggested answer each ([WHOLE_GAME.md](WHOLE_GAME.md) §8) | The suggestions. Nothing of it is built before the main game is done |
| May a branch have a secret with a chest? (ROOMS §2d) | One at most, from the second world on |
| **The next two sets:** The Stockyard, The Cannery? (**Proposed**, §3b) | Yes |

## 6. Open, for a playtest to answer

- Is each item's stacking curve right? (TIERS §5)
- **The money of 0.2.2:** does a layer feel tight in the right way, with two branches leaving the golden chest shut and the third paying for it? Is nine small chests of fourteen too many to walk to? Does a Legendary feel like a reward at about one a run, or too rare? ([LOOT.md](LOOT.md), "The sums"; [TIERS.md](TIERS.md) §3b) Worked out and tested by robots, not played.
- Greed, the first run modifier: is it fun that one fast player can empty the starter chests, and does a party of four find enough? ([MODIFIERS.md](MODIFIERS.md) §3) Needs two people.
- How long does a layer take? The targets are guesses.
- Are the countdowns at doors right (10 seconds, 3 if everyone is there), and is waiting as a ghost until the boss too long? ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)) Needs two people.
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
