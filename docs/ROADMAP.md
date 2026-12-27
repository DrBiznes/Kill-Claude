# Roadmap

The one place that says what is happening. Last rewritten 2026-12-27, during playtest two. The coordinator, or the thread that lands
something, updates it in the same pull request.

## 1. Where we are

**james is playing playtest two** (started 2026-12-27): layer 1 on The Terraces, built in PR 16. More feedback will come, so this list is not finished.

**What it told us so far**

| Liked | To change | Where it goes |
|---|---|---|
| The Drop Tower: "very fun", good with the double jump, great parkour, and the boss was fun too | Food runs out too quickly. **Every layer gets a cheap food shop** (**Decided**) | Built, PR 16 |
| Damage, "well balanced for the most part" | Two copies of one item don't stack in the inventory: a Rate Limit bracelet from a chest and one from the shop | Fixed, PR 16 |
| The new double jump | The chairlifts. A cool idea, but the lift with chain blocks over it looks bad. **Our own chairlift**, on a real rope | §2, jobs |
| | The double jump may make the other moves pointless. **Split** into a simple one for everyone and the Rare item Tail Call (**Decided**) | Built: TIERS §7. A robot has played it, no person has |
| | A branch is always at the same place on the map. More of that should be random | §5 |
| | More kinds of enemies | §3, step 3 |

**Leave weapon damage alone** (**Decided**): some weapons are too strong against today's few weak enemies, but nothing is tuned until there are more enemies, more layers and a multiplayer test.

**Playtest one** (2026-12-27) led to all of this build: one new map, prettier branches, a boss for each, paid chests, new magic, a better Hookshot, the faster double jump and the total conversion.

## 2. Now: the build for playtest two

Layer 1 rebuilt as a whole. The brief is [layers/onboarding/README.md](layers/onboarding/README.md).

**Everything is combined in PR 16,** branch `claude/project-thread-d92x34`, "Playtest two". It is a whole run on The Terraces, from the starting sets to the finale.

| In the build | From |
|---|---|
| The Terraces: land, branch entrances, Host Tower, shop, easter eggs, finale arena | PRs 16, 18, 21, 22 |
| The six branches' new look | PR 20 |
| The bosses of all six branches, and The Tutorial | PR 14 |
| Chests, money, shrines, difficulty; six reworked guns and real ammo | PRs 13, 8 |
| Magic: three wands, two books, three scrolls. Ours; Iron's Spells is not added | PR 15 |
| Double jump, Hookshot | PRs 17, 11 |
| Monument and wool stands | PR 19 |
| Menu in its two states, own save, invite lobby, story, docs | PRs 7, 10, 9, 12 |

**Since james began to play** PR 16 also has The Tutorial in the finale, a canteen that sells cheap food, and accessories that stack. They see these only in a newer build.

**Now, from the playtest.** Fixes go into PR 16's branch. The jobs may take longer than the playtest.

| | Work | Notes |
|---|---|---|
| Job | **A chairlift of our own:** a rope with a seat that moves along it | james suggests taking the rope from Create Aeronautics, as MIT. **Read that repository's licence before copying a line:** code and art may differ, and we haven't confirmed it. Write ours if it doesn't allow it. No dependency on Create (TECH §1) |
| Job | **Is the code ready for many agents?** Reviewed. The rules for adding features are in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) §3 | The clean-up it calls for is **Proposed**, §3 step 2 |
| Job | **Tiers and rarity:** one system for weapons, spells, items and chests ([TIERS.md](TIERS.md)) | Built, PR 25. Goes into PR 16 |
| Job | **The new UI:** HUD, token, buttons, inventory. james approved the direction and leaves the rest to us (**Decided**, 2026-12-27). They'd like some movement or a timer in the difficulty faces | Being built by the thread "Redesign the game's UI", which writes it into HUD_AND_UI |

**Paused by james** (2026-12-27): the hub worlds, on `claude/project-thread-t4zze3`. Only james resumes them. They come up again after the playtest (§3).

**Until it is merged, PR 16's branch is the trunk.** Start new layer 1 work from it and send fixes to it, not to the older branches.

### Getting it into `main`

Only after the playtest, and only on james's word.

1. **Bring PR 16 up to date.** Playtest fixes go into its branch, then what the older branches still hold: the last commits of 12 (docs only, aimed at PR 16's branch).
2. **Point PR 17 at `main`.** It is aimed at the docs branch.
3. Build, game tests and one robot run on PR 16.
4. **Merge PR 16 alone, with "Create a merge commit".** Never "Squash" or "Rebase": those make new commits, and every other branch would then clash with `main`.
5. The PRs it fully contains should then show as merged by themselves. **Check, don't assume:** one that stays open still holds something. Look at what, then merge it or close it.
   Don't merge the others one by one first; it is the same work fourteen times over.
6. New branches start from `main` again.

If the playtest goes badly, nothing has touched `main`, and the parts can still be merged one at a time.

## 3. Next: after playtest two

james wants larger orchestration and independent development from here. The order after step 1 is Claude's call.

1. **Take in playtest two's feedback** (§1), with the jobs in §2, and then, before any new world, **finish these three** (**Decided**, james, 2026-12-27: "don't forget about them"):

   | Finish | Where it is |
   |---|---|
   | **Multiplayer:** the invite lobby | PR 10 |
   | **Total conversion:** menu, save, everything that still shows Minecraft | PR 7 |
   | **Hub worlds:** one place in two states (STORY §6) | Paused. Draft on `claude/project-thread-t4zze3`, no PR yet |

   They belong together: the menu opens the hub, and a lobby party lands in it. Finished means a person has tried each, two people for the lobby.
2. **The clean-up** (**Proposed**, from the code review): one thread, once the playtest's feedback, the open threads and PR 16 are merged. Nobody else changes these files meanwhile.

   | # | What | Then can start |
   |---|---|---|
   | 1 | Checks run on every pull request, the robot reports tick time, the Plateau and the Campus are deleted | |
   | 2 | The robot, the tests and the game's text split by feature | |
   | 3 | An enemy, a boss and a branch are each one entry in a list | Enemies |
   | 4 | `LiveSite` split up | |
   | 5 | A layer is one definition, and a run crosses two of them | The Sandbox |

3. **Enemies** (**Decided** that we do it, james, 2026-12-27): about fifteen new enemies, each its own design, with tags that let fights swap them freely, and modifiers that fit all of them.
   The plan, the jobs and the Blockbench queue are in [ENEMIES.md](ENEMIES.md). It touches none of the files of step 1, so it may run **beside** it, but never holds it up. With step 2, its first job (E1) is part 3 of the clean-up. It comes before
   the second world, which needs it.
4. **Tools, secrets and chests** (**Decided**, james, 2026-12-27). Three jobs. They may start beside step 1, and are done before the second world, because it is built on them.

   | Job | Brief | Who |
   |---|---|---|
   | **Tools stay in their branch** | COMBAT §2.7, "What the change takes" | Small. With whoever has the Line of Sight branch |
   | **Secrets** reached with Slam, Wall Kick and Leap: the checks first, then six or more spots on The Terraces | ROOMS §2d | One level thread |
   | **The chest system:** own models, opening, own loot for everyone, medical and weapon chests, dealing the secret ones | [CHESTS.md](CHESTS.md) | One thread for all of it |

5. **Our own building blocks, and the minimap** (**Decided** that we do both, james, 2026-12-27).

   | Job | Brief | When |
   |---|---|---|
   | **Building blocks:** a black and yellow stripe, and a family of border and trim blocks | ROOM_KIT §2e | Any time from now. **Done before the second world is built,** so its builders have them |
   | **The minimap,** from the mod Diorama. A minimap only, no world map, and a view without the roof underground | HUD_AND_UI §3 | After clean-up part 4, because every level has to say whether it has a roof. The speed test can be done sooner |

6. **The second world, The Sandbox (desert), and a run that crosses two layers.** The world is **Decided** (james, 2026-12-27); its look is in STORY §4.
   Everything so far is one layer. Leaving a layer, arriving in the next, carrying a
   build and a rising difficulty are untested and matter more than a third world. Built with the method in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md).
7. **Two more worlds,** then the fake-out, the hijacked layer and the boss layer. That is the first complete run.
8. **Claude's voice** (AI_DIRECTOR §3–§5), unlocks and the logbook, more items and weapons. These touch few level files, so they can run
   beside 3 to 7.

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

None of it holds up the playtest. Add a row, with what we assume meanwhile, when something needs them.

| Question | We assume meanwhile |
|---|---|
| **Branch entrances:** how much of the map is random? (**Proposed**, ROOMS §3b) | Today's fixed entrances on The Terraces. Settle it before The Sandbox's terrain is laid out |
| May a branch have a secret with a chest? (ROOMS §2d) | One at most, from the second world on |

## 6. Open, for a playtest to answer

- How long does a layer take? The targets are guesses.
- Revive when a room is cleared (now), or only when a branch is?
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
