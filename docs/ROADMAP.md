# Roadmap

The one place that says what is happening. Last rewritten 2026-12-27, after playtest three. The coordinator, or the thread that lands
something, updates it in the same pull request.

## 1. Where we are

**The big round is open** (2026-12-27). Playtest three is done and its feedback is in the plan. **The build for playtest four is ready** (`5594acc`; what is new in it: [PLAYTESTS.md](PLAYTESTS.md)). Run saving is in, the clean-up is still running, so the round starts in waves:

| | What | james plays |
|---|---|---|
| 1 | **Running, first pieces in the trunk:** physics (board PHYSICS TOYS), the hub's places, mail tubes and people. The Firework Shed, the first combat branch set, has a first version (PR 57) | The playground: new layouts, things to throw, the tubes. The Tutorial again |
| 2 | **Running:** weapons and items (first lot in the trunk: Force Push, Attention Head, Backprop, the Ensemble), enemies (Ping, Pop-up, Scraper, tags and casts), chests with their own models, the Blockbench queue. The building blocks are done | Small lots in the playground, to balance |
| 2b | **Running, from playtest four:** the Greenhouse and its boss, the hotbar and item slots, healing and consumables, difficulty levels | Each in the playground |
| 3 | **When the clean-up is done:** playtest stats first, then layer 1 revisions and The Sandbox | Layer 1 with what is new, recorded |
| 4 | **Two whole layers together** | Multiplayer playtests, from the first run that crosses both |

Which thread is in which wave and what it waits for: [dev/BIG_ROUND.md](dev/BIG_ROUND.md) §1.

**The hub is rebuilt as a world of its own** (**Decided**, james, 2026-12-27; dev/BIG_ROUND §2a). The island in its open sea and the nine places a game needs stand, and can be walked from the playground; no person has yet. **Claude's study** under his house holds his settings and usage (HUB §10). The game still uses the old hub. Next: moving the game over (HUB §8).

**The goal of the big round** (**Decided**, james: "lets try to get to two whole layers with variations and branches and all that"): The Terraces and The Sandbox, each complete with branches, two buildings for each landmark spot, enemies,
bosses and a final boss of its own, played by a party from the first layer into the second.

**The most important feature is the live AI director** (**Decided**, james, 2026-12-27: "the huge most important feature of this game which is the live agent api feature we want to design our game in a way
that the ai director actually does some cool stuff so consider that in the branches and all of that"). So every branch, enemy, chest and world is planned with what he can see and do there:
[dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) §3a. The director himself is in [AI_DIRECTOR.md](AI_DIRECTOR.md), how he is built in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md).

**What james said in each playtest, what was done and what is open: [PLAYTESTS.md](PLAYTESTS.md).** Read it before you rework something they have played.

**Leave weapon damage alone** (**Decided**): some weapons are too strong against today's few weak enemies, but nothing is tuned until there are more enemies, more layers and a multiplayer test, or james says so while balancing in the playground (§3).

## 2. Now: finish what is open

**Everything is combined in PR 16,** branch `claude/project-thread-d92x34`. It is a whole run on The Terraces, from the starting sets to the finale ([the brief](layers/onboarding/README.md)).

| In the build | |
|---|---|
| The layer | The Terraces, six branches with a look and a boss of their own, The Tutorial in a lake that drains |
| Fighting | Six guns with real ammo, three wands, two books, three scrolls, Hookshot. A simple double jump, and Tail Call for the bhop |
| Money | Paid chests, shop, a canteen with cheap food, shrines, rising difficulty, one system of tiers ([TIERS.md](TIERS.md)) |
| Getting about | A chairlift of our own on both cliffs |
| Around it | The hub in both its states, a minimap, total conversion with its menu in two states and own save, invite lobby, a UI of our own (HUD, inventory, party), items that show on your body and stack with falloff, playground v2 |

**In playtest three** james played the hub, the minimap, Moving Parts with its boss, and The Tutorial. **No word yet on** the canteen, tiers, items on the body, stacking, the split double jump, the chairlift, the new UI and playground v2.

**What still runs** and ends in PR 16. The round's first wave starts beside it, because it touches none of these files.

| Work | Thread |
|---|---|
| **Multiplayer:** the invite lobby, finished, and coming back after a lost connection | Explore multiplayer invites with e4mc |
| **The clean-up** (§3, step 1) | Review the mod's code structure |
| **The Tutorial's new attacks:** the ideas are with james. The fix that lets you hurt him is in the build for playtest four | Build custom bosses for layer 1 |
| **Saving a run and playing together:** leave and come back, the host's countdown at doors, when the dead return ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), [dev/SAVING.md](dev/SAVING.md)). **Settled before any new branch is designed** (**Decided**, james, 2026-12-27). All of it is in the game: a run can be left and continued at the hub's gate or from the main menu. Robots left and compared runs through all six branches alone, and through two of them as a pair. No person has tried it. The director goes on where he was, tested with a pretend Claude only | Build run saving and rejoining |
| **The live AI director.** Designed: he holds a few cards and plays them face up (**Decided**, james, 2026-12-27). Built: what he sees and may do, the check on his answers, a stand-in (D1); the real Claude and other companies' models on the host's own key, with caps and a page in the options (D2); his first three cards, a bet, a trade and a crate (D3). Robots have played all of it. **No person has, and no real model has been asked: that takes james's key.** The other jobs are in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 | Design the live AI director |
| **The shopkeepers:** a small Claude in every shop, worse on every layer (**Decided**, james, 2026-12-27) | Add Claude shopkeepers |

Finished means a person has tried it: the hub alone, the lobby and playing together with two.

**Until it is merged, PR 16's branch is the trunk.** Start new layer 1 work from it and send fixes to it, not to the older branches.

### Getting it into `main`

Only on james's word.

1. **Bring PR 16 up to date.** Playtest fixes go into its branch, then what the older branches still hold: the last commits of 12 (docs only, aimed at PR 16's branch).
2. Build, game tests and one robot run on PR 16.
3. **Merge PR 16 alone, with "Create a merge commit".** Never "Squash" or "Rebase": those make new commits, and every other branch would then clash with `main`.
4. The PRs it fully contains should then show as merged by themselves. **Check, don't assume:** one that stays open still holds something. Look at what, then merge it or close it.
   Don't merge the others one by one first; it is the same work fourteen times over.
5. New branches start from `main` again.

Nothing has touched `main` so far, so the parts can still be merged one at a time.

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

2. **Playtest stats,** as soon as the clean-up is done. Run saving, which it waited for too, is in. It comes before anything else that waits for those two (**Decided**, james, 2026-12-27): every run leaves a local file, and a report shows whether there was too much ammo or health. Brief: [dev/BRIEFS.md](dev/BRIEFS.md) §19.

3. **The round itself,** side by side.

   | What | Brief |
   |---|---|
   | **Weapons and items** | [TIERS.md](TIERS.md) §6 and §9, COMBAT §2 and §3 |
   | **About fifteen new enemies,** each its own design, with tags that let fights swap them (**Decided**) | [ENEMIES.md](ENEMIES.md) |
   | **The live AI director on layer 1:** jobs D4 to D6. james plays with him before The Sandbox's branches are designed in detail | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 |
   | **A generator for combat branches,** from themed sets of handmade rooms. One set first, more once james finds it fun (**Decided**) | ROOMS §3c |
   | **Layer 1 revisions:** tools stay in their branch, secrets reached with the moves, a normal Minecraft biome. No more decoration in the hidden branches (**Decided**, ROOM_KIT §3c). | COMBAT §2.7, ROOMS §2d, ROOM_KIT §2f and §3c |
   | **Two more buildings on The Terraces,** one for each landmark spot, each a branch with a boss (**Decided**) | ROOMS §3b |
   | **Final bosses:** The Tutorial made worthy of ending a layer, a second one for The Terraces, the first for The Sandbox (**Decided**) | BOSSES §1a |
   | **The chest system:** own models, opening, medical and weapon chests (**Decided**) | [CHESTS.md](CHESTS.md) |
   | **Our own building blocks:** a black and yellow stripe, borders and trim (**Decided**) | ROOM_KIT §2e |
   | **Sound and music:** one direction for the whole game, reactive music from Minecraft's own tracks, Sound Physics Remastered installed beside our mod (**Decided**, james, 2026-12-27) | [SOUND.md](SOUND.md) |
   | **The second world, The Sandbox (desert)** (**Decided**), four branches and then two more buildings, its own final boss, and a run that crosses two layers | STORY §4, [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) |

   **For every world:** at least one feature with a custom model that only it has and that you use, as The Terraces has its chairlift (**Decided**, james, 2026-12-27; ROOM_KIT §4f). Chosen before the
   terrain, tried in the playground before the world is built.

   **For every layer, branch and hub:** it names the normal Minecraft biome it carries, so that fog mods and shaders work with it (**Decided**, james, 2026-12-27; ROOM_KIT §2f).

   Leaving a layer, arriving in the next, carrying a build and a rising difficulty are untested. They matter more than a third world, so the first multiplayer playtest of both layers comes as soon as a robot can cross them, before the detail.
4. **After the round: two more worlds,** then the hijacked layer and the boss layer. That is the first complete run.
5. **Unlocks,** on top of the profile that thread 21 of the round builds: logbook, challenge board, temperature dial, memorial wall, hub monument, Keepers moving in. The new hub (dev/BIG_ROUND §2a) leaves a place for each. Any time after the weapons.

Waiting for its moment: the Tool Use branch, the shop's stock, grenades and weapons beyond the current set. The old milestone names M0 to M6 are retired; what they covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md).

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
| **The Sandbox's feature:** the sand yacht? **The Workshop's:** the bellows? (**Proposed**, ROOM_KIT §4f) | Yes to both. The yacht is tried in the playground first |
| **The third world:** The Workshop? (**Proposed**, dev/BIG_ROUND §2) | Yes, after this round. The goal now is two whole layers |
| **The combat branch generator:** is a layout of The Firework Shed fun, and does the next one feel different? (Playground, board FIREWORK SHED, once PR 57 is in the build) | It goes on to a full set, seven rooms to about eight and a second boss. No second set and no place in a run until the answer |
| **The Tutorial's own attacks:** the ideas "Build custom bosses for layer 1" sent | Nothing of them is built |
| **Movement from passive items** instead of one move per layer from the big chest? (PLAYTESTS, playtest four) It would change COMBAT §2.5, the secrets (ROOMS §2d) and the big chest | The moves stay as they are. **Build nothing new that only works with one move per layer,** and no way forward needs more than basic movement |
| May a branch have a secret with a chest? (ROOMS §2d) | One at most, from the second world on |

## 6. Open, for a playtest to answer

- Do passives need a row of their own? Each different one takes an inventory slot, and more than 25 are planned. Settle it before the new items fill the pool.
- Is each item's stacking curve right? (TIERS §5)
- How long does a layer take? The targets are guesses.
- Are the countdowns at doors right (10 seconds, 3 if everyone is there), and is waiting as a ghost until the boss too long? ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)) Needs two people.
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
