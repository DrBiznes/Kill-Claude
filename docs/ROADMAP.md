# Roadmap

The one place that says what is happening. Written 2026-12-27, just after playtest one. The coordinator, or the thread that lands
something, updates it in the same pull request.

## 1. Where we are

**Playtest one is done** (2026-12-27): the Plateau and Campus version of layer 1. We are building the version for playtest two. Claude says when it is ready.

**What it told us** (james, 2026-12-27)

| Liked | To change |
|---|---|
| "It was a lot of fun" | The main areas are "really not good right now": one new map, terrain first |
| How the branches play and are laid out | How they look: palettes, pillars, small flourishes |
| The Hookshot branch, and the floor that goes at its end | The Hookshot itself: aim, momentum, a real model, a better crosshair |
| | A boss of its own for every branch, "three times and you win" |
| | Items come from chests you pay for in the main area, never from branches |
| | No cool weapons turned up in the whole run |
| | Magic needs a redo: far better spells and effects |
| | Double jump went mostly unused. It should carry speed, like a bhop |
| | The starting revolver uses ammo |
| | No survival worlds: a total conversion with its own menu, hubs and invites |

## 2. Now: the build for playtest two

Layer 1 rebuilt as a whole. The brief is [layers/onboarding/README.md](layers/onboarding/README.md).

**Everything is combined in PR 16,** branch `claude/project-thread-d92x34`, "Playtest two". It is a whole run on The Terraces, from the starting sets to the finale. Robots have
played it, no person has.

| In the build | From |
|---|---|
| The Terraces: land, branch entrances, Host Tower, shop, easter eggs, finale arena | PRs 16, 18, 21, 22 |
| The six branches' new look | PR 20 |
| Stargazer, Hall Monitor, Stationmaster | PR 14, without its newest part |
| Chests, money, shrines, difficulty; six reworked guns and real ammo | PRs 13, 8 |
| Magic: three wands, two books, three scrolls. Ours; Iron's Spells is not added | PR 15 |
| Double jump, Hookshot | PRs 17, 11 |
| Monument and wool stands | PR 19 |
| Menu in its two states, own save, invite lobby, story, docs | PRs 7, 10, 9, 12 |

**Left before the playtest**

| Work | Who |
|---|---|
| The detail pass | Do the layer 1 detail pass, just started |
| A Moving Parts fight that once didn't end | Being looked for. The self-test now logs what a fight that doesn't end is waiting for |

**Not in it, and not needed for it:** the Dockhand (built, in PR 14), the High Striker, the Gardener and The Tutorial, whose fights have stand-ins.

**Paused by james** (2026-12-27): the hub worlds, on `claude/project-thread-t4zze3`. Only james resumes them. They come up again after the playtest (§3).

**Until it is merged, PR 16's branch is the trunk.** Start new layer 1 work from it and send fixes to it, not to the older branches.

### Getting it into `main`

Only after the playtest, and only on james's word.

1. **Bring PR 16 up to date.** Playtest fixes go into its branch, then what the older branches still hold: the last commits of 12 (docs only, aimed at PR 16's branch), and the Dockhand from 14 if it is ready.
   PR 14 clashes with it in a few files (`RunSelfTest`, `RunCommands`, `PlaygroundBuilder`), so its thread merges PR 16 into its own branch first.
2. **Point PR 17 at `main`.** It is aimed at the docs branch.
3. Build, game tests and one robot run on PR 16.
4. **Merge PR 16 alone, with "Create a merge commit".** Never "Squash" or "Rebase": those make new commits, and every other branch would then clash with `main`.
5. The PRs it fully contains should then show as merged by themselves. **Check, don't assume:** one that stays open still holds something. Look at what, then merge it or close it.
   Don't merge the others one by one first; it is the same work fourteen times over.
6. New branches start from `main` again.

If the playtest goes badly, nothing has touched `main`, and the parts can still be merged one at a time.

**Ready for playtest two when** all of it plays together in one build. james agreed to the list on 2026-12-27: new main area, prettier branches, the first new
boss, chests, magic and movement. The details are Claude's call.

1. A run starts from a button, on the new map, with any three of the six branches, and ends in the finale.
2. No item or weapon chest is left in a branch. Money comes in, chests in the main area take it.
3. Difficulty rises as decided (GAME_DESIGN §3).
4. The Stargazer is in. A branch or finale whose boss isn't finished keeps its old wave fight, so nothing waits for the last model.
5. The detail pass has been over the whole layer once.
6. The game tests pass, robot runs finish clean, and someone has looked at screenshots of every space.
7. The new magic is in, and Double Jump carries momentum and rewards chaining jumps.
8. A run gives an exciting weapon early.
9. **Start** always opens The Terraces. The Plateau and the Campus keep a button each, only to compare, and go after the playtest.

## 3. Next: after playtest two

james wants larger orchestration and independent development from here. The order after step 1 is Claude's call.

1. **Take in playtest two's feedback,** and then, before any new world, **finish these three** (**Decided**, james, 2026-12-27: "don't forget about them"):

   | Finish | Where it is |
   |---|---|
   | **Multiplayer:** the invite lobby | PR 10 |
   | **Total conversion:** menu, save, everything that still shows Minecraft | PR 7 |
   | **Hub worlds:** one place in two states (STORY §6) | Paused. Draft on `claude/project-thread-t4zze3`, no PR yet |

   They belong together: the menu opens the hub, and a lobby party lands in it. Finished means a person has tried each, two people for the lobby.
2. **Enemies** (**Decided** that we do it, james, 2026-12-27): about fifteen new enemies, each its own design, with tags that let fights swap them freely, and modifiers that fit all of them.
   The plan, the jobs and the Blockbench queue are in [ENEMIES.md](ENEMIES.md). It touches none of the files of step 1, so it may run **beside** it, but never holds it up. It comes before
   the second world, which needs it.
3. **Tools, secrets and chests** (**Decided**, james, 2026-12-27). Three jobs. They may start beside step 1, and are done before the second world, because it is built on them.

   | Job | Brief | Who |
   |---|---|---|
   | **Tools stay in their branch** | COMBAT §2.7, "What the change takes" | Small. With whoever has the Line of Sight branch |
   | **Secrets** reached with Slam, Wall Kick and Leap: the checks first, then six or more spots on The Terraces | ROOMS §2d | One level thread |
   | **The chest system:** own models, opening, own loot for everyone, medical and weapon chests, dealing the secret ones | [CHESTS.md](CHESTS.md) | One thread for all of it |

4. **The second world, The Sandbox (desert), and a run that crosses two layers.** The world is **Decided** (james, 2026-12-27); its look is in STORY §4.
   Everything so far is one layer. Leaving a layer, arriving in the next, carrying a
   build and a rising difficulty are untested and matter more than a third world. Built with the method in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md).
5. **Two more worlds,** then the fake-out, the hijacked layer and the boss layer. That is the first complete run.
6. **Claude's voice** (AI_DIRECTOR §3–§5), unlocks and the logbook, more items and weapons. These touch few level files, so they can run
   beside 2 to 5.

Waiting for its moment: the Tool Use branch, the shop's stock, the minimap, grenades and weapons beyond the current set. The old milestone names M0 to M6 are retired; what they covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md).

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
| The mix of the first 18 branches: 10 combat, 5 puzzle, 2 movement, 1 built round a tool (ROOMS §2c) | That mix. It matters when The Sandbox's branches are chosen |
| May a branch have a secret with a chest? (ROOMS §2d) | One at most, from the second world on |

## 6. Open, for a playtest to answer

- How long does a layer take? The targets are guesses.
- Revive when a room is cleared (now), or only when a branch is?
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
