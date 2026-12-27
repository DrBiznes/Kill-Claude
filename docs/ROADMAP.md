# Roadmap

The one place that says what is happening. Last rewritten 2026-12-27, after playtest two. The coordinator, or the thread that lands
something, updates it in the same pull request.

## 1. Where we are

**Playtest three is ready** (2026-12-27, commit 3c4267a): both hubs, our own UI, the minimap, the chairlift, stacking items, playground v2. james plays it now. The order after it is james's (**Decided**, 2026-12-27):

| | What | james plays |
|---|---|---|
| 1 | **Playtest three** | The build on their PC |
| 2 | **What still runs** (§2) | |
| 3 | **The clean-up, with saving a run** (§3, step 1) | |
| 4 | **The big round** (§3). New weapons, items and enemies come first, in small lots | Each lot in the playground, while the layers get built |
| 5 | **Two whole layers together** | Multiplayer playtests, from the first run that crosses both |

**The goal of the big round** (**Decided**, james: "lets try to get to two whole layers with variations and branches and all that"): The Terraces and The Sandbox, each complete with branches, two buildings for each landmark spot, enemies,
bosses and a final boss of its own, played by a party from the first layer into the second.

**Playtest two** (2026-12-27) was layer 1 on The Terraces. james: "the playtest was good".

**The most important feature is the live AI director** (**Decided**, james, 2026-12-27: "the huge most important feature of this game which is the live agent api feature we want to design our game in a way
that the ai director actually does some cool stuff so consider that in the branches and all of that"). So every branch, enemy, chest and world is planned with what he can see and do there:
[dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) §3a. The director himself is in [AI_DIRECTOR.md](AI_DIRECTOR.md), how he is built in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md).

**What playtest two told us**

| Liked | To change | Where it goes |
|---|---|---|
| The Drop Tower: "very fun", good with the double jump, great parkour, and the boss was fun too | Food runs out too quickly. **Every layer gets a cheap food shop** (**Decided**) | Built |
| Damage, "well balanced for the most part" | Two copies of one item don't stack in the inventory: a Rate Limit bracelet from a chest and one from the shop | Fixed |
| The new double jump | The chairlifts. A cool idea, but the lift with chain blocks over it looks bad. **Our own chairlift**, on a real rope | Built |
| | The double jump may make the other moves pointless. **Split** into a simple one for everyone and the Rare item Tail Call (**Decided**) | Built, no person has played it (TIERS §7) |
| | A branch is always at the same place on the map. More of that should be random: **two buildings for each landmark spot** (**Decided**) | §3 |
| | More kinds of enemies | §3 |

**Leave weapon damage alone** (**Decided**): some weapons are too strong against today's few weak enemies, but nothing is tuned until there are more enemies, more layers and a multiplayer test, or james says so while balancing in the playground (§3).

**Playtest one** (2026-12-27) led to all of this build: one new map, prettier branches, a boss for each, paid chests, new magic, a better Hookshot, the faster double jump and the total conversion.

## 2. Now: finish what is open

**Everything is combined in PR 16,** branch `claude/project-thread-d92x34`. It is a whole run on The Terraces, from the starting sets to the finale ([the brief](layers/onboarding/README.md)).

| In the build | |
|---|---|
| The layer | The Terraces, six branches with a look and a boss of their own, The Tutorial in a lake that drains |
| Fighting | Six guns with real ammo, three wands, two books, three scrolls, Hookshot. A simple double jump, and Tail Call for the bhop |
| Money | Paid chests, shop, a canteen with cheap food, shrines, rising difficulty, one system of tiers ([TIERS.md](TIERS.md)) |
| Getting about | A chairlift of our own on both cliffs |
| Around it | The hub in both its states, a minimap, total conversion with its menu in two states and own save, invite lobby, a UI of our own (HUD, inventory, party), items that show on your body and stack with falloff, playground v2 |

**No person has played** what came in after playtest two: The Tutorial, the canteen, tiers, items on the body, stacking, the split double jump, the chairlift, the new UI, the hub, the minimap, playground v2.

**What runs now.** The big round waits for all of it (**Decided**, james, 2026-12-27: "when thats stuff all finished we can start a new round of orchestration"). It ends in PR 16.

| Work | Thread |
|---|---|
| **Multiplayer:** the invite lobby, finished, and coming back after a lost connection | Explore multiplayer invites with e4mc |
| **Saving a run and playing together:** leave and come back, the host's countdown at doors, when the dead return ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), [dev/SAVING.md](dev/SAVING.md)). **Settled before any new branch is designed** (**Decided**, james, 2026-12-27). The rules are written and the save file has tests; it goes into the run in step with the clean-up | Build run saving and rejoining |
| **The live AI director.** Designed: he holds a few cards and plays them face up (**Decided**, james, 2026-12-27). Job D1 is built, not in PR 16 yet: what he sees, what he may do, the check on his answers, a stand-in, a playground board. Playing a card only shows a preview so far. The other jobs are in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 | Design the live AI director |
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

1. **The clean-up,** between now and the round (**Claude's call**, from the code review; james has been told). One thread, and nobody else changes code meanwhile, so it is kept short.

   | # | What | Then can start |
   |---|---|---|
   | 1 | Checks run on every pull request, the robot reports tick time, the Plateau and the Campus are deleted | |
   | 2 | The robot, the tests and the game's text split by feature | Weapons and items, building blocks |
   | 3 | An enemy, a boss, a final boss and a branch are each one entry in a list (ENEMIES job E1, BOSSES §1a) | New enemies, final bosses |
   | 4 | `LiveSite` split up. With it, for the director: one place where a run announces what happens, one path for everything the seed picks, rules that are handed to a fight, a list of what to undo for each site | Chests, the director's deeds, layer 1 revisions |
   | 5 | A layer is one definition, its landmark spots and final bosses included, and a run crosses two of them (ROOMS §3b, BOSSES §1a) | The Sandbox, second buildings |

2. **The round itself,** side by side.

   | What | Brief |
   |---|---|
   | **Weapons and items** | [TIERS.md](TIERS.md) §6 and §9, COMBAT §2 and §3 |
   | **About fifteen new enemies,** each its own design, with tags that let fights swap them (**Decided**) | [ENEMIES.md](ENEMIES.md) |
   | **The live AI director on layer 1:** jobs D2 to D6. james plays with him before The Sandbox's branches are designed in detail | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 |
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
3. **After the round: two more worlds,** then the hijacked layer and the boss layer. That is the first complete run.
4. **Unlocks, and what the hub still lacks:** logbook, challenge board, temperature dial, memorial wall, hub monument, Keepers moving in ([HUB.md](HUB.md)). Any time after the weapons.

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
