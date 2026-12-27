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

| Work | Branch | State on 2026-12-27 |
|---|---|---|
| Own main menu, own save | `claude/project-thread-hid698`, PR 7 | Ready for review |
| Revolver ammo, and six reworked guns as the whole gun pool | `claude/project-thread-fdkuu9`, PR 8 | Ready for review; merge after PRs 12 and 13 |
| Story and design language | `claude/project-thread-v2867z`, PR 9 | **Proposed**, waiting for james |
| These docs | `claude/project-thread-q1mixc`, PR 12 | Contains PRs 7 to 11. Merge it after them |
| Main area: one new map | `claude/project-thread-d92x34`, PR 16, contains PR 9 | **The Terraces**: land ready, its sites still empty. Nobody has walked it yet |
| The six branches' new look | `claude/project-thread-c9g4ns` | Moving Parts first |
| Branch bosses and the finale | `claude/project-thread-hpc15u`, PR 14 | The Stargazer is ready for review |
| Chests, money, shrines, difficulty | `claude/project-thread-od1gk0`, PR 13 | Ready for review. Not yet placed on the new map |
| Hookshot | `claude/project-thread-wt9h55`, PR 11 | Ready for review |
| Invite lobby | `claude/project-thread-uzigto`, PR 10 | Ready for review, contains PR 7 |
| Magic, redone | `claude/project-thread-1tye31`, PR 15 | Ready for review, contains PR 12. Three wands, two books, three scrolls ([MAGIC.md](MAGIC.md)). We improve our own and take inspiration from the look of Iron's Spells; that mod is not added |
| Double jump and momentum | `claude/project-thread-11z374`, PR 17 | Ready for review, contains PR 12 |
| Monument and wool pickups | Not pushed yet | Started |
| Host Tower, arch, entry, shop, shrine sites, easter eggs | `claude/project-thread-6rg8o2`, PR @@ | Ready for review, contains PRs 13, 14, 16 and 18. Every site and what the detail pass should do: [SITES.md](layers/onboarding/SITES.md) |
| Finale arena | Not pushed yet | Started ([brief §4](layers/onboarding/README.md)) |
| **Combining it all on The Terraces** | `claude/project-thread-d92x34` | The terrain thread. Then a detail pass and an independent review |
| Hubs | `claude/project-thread-t4zze3`, a draft without a PR | Paused until playtest two's feedback is in, then first in line (§3) |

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
9. The Plateau and the Campus are gone from the menu of buttons, so nobody plays the wrong one.

## 3. Next: after playtest two

james wants larger orchestration and independent development from here. The order after step 1 is Claude's call.

1. **Take in playtest two's feedback,** and then, before any new world, **finish these three** (**Decided**, james, 2026-12-27: "don't forget about them"):

   | Finish | Where it is |
   |---|---|
   | **Multiplayer:** the invite lobby | PR 10 |
   | **Total conversion:** menu, save, everything that still shows Minecraft | PR 7 |
   | **Hub worlds:** one place in two states (STORY §6) | Draft on `claude/project-thread-t4zze3`, no PR yet |

   They belong together: the menu opens the hub, and a lobby party lands in it. Finished means a person has tried each, two people for the lobby.
2. **The second world, The Sandbox (desert), and a run that crosses two layers.** The world is **Decided** (james, 2026-12-27); its look is in STORY §4.
   Everything so far is one layer. Leaving a layer, arriving in the next, carrying a
   build and a rising difficulty are untested and matter more than a third world. Built with the method in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md).
3. **Two more worlds,** then the fake-out, the hijacked layer and the boss layer. That is the first complete run.
4. **Claude's voice** (AI_DIRECTOR §3–§5), unlocks and the logbook, more items and weapons. These touch few level files, so they can run
   beside 2 and 3.

Waiting for its moment: the Tool Use branch, the shop's stock, the minimap, grenades and weapons beyond the current set, new
enemy species. The old milestone names M0 to M6 are retired; what they covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md).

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

| Question | Until then we assume |
|---|---|
| Is the **story** right: every world is a request Claude granted, Grok "renovates" it and signs Claude's name? | Yes. All of layer 1 is being built on it |
| Do later runs keep the same story once Claude has been saved? | STORY §2, "Later runs" |

## 6. Open, for a playtest to answer

- How long does a layer take? The targets are guesses.
- Revive when a room is cleared (now), or only when a branch is?
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
