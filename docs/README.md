# The docs: what each one settles

Start here if you are an agent picking up work. Read [ROADMAP.md](ROADMAP.md) for what is happening now, then only
the docs your task touches. In a chat of your own, with no other threads: [dev/ONE_CHAT.md](dev/ONE_CHAT.md).

## Which doc wins

Each fact lives in one place. If two docs disagree, the one listed here for that subject is right: fix the other.
If a doc and the code disagree on a **number**, the code is right. If they disagree on **intent**, ask or raise it.

| Subject | Doc |
|---|---|
| What we work on now, what is next, what is undecided | [ROADMAP.md](ROADMAP.md) |
| What is open source and what is reserved. Read it before copying in anything made by others: the repository is public | [LICENSING.md](LICENSING.md) |
| What changed for players in each version, shown in the game, and how to write a line of it | [CHANGELOG.md](CHANGELOG.md) |
| What james said in each playtest, what was done, what is open | [PLAYTESTS.md](PLAYTESTS.md) |
| What the game is: the player's journey, how a run is built, core systems | [GAME_DESIGN.md](GAME_DESIGN.md) |
| The whole run from layer 1 to the end: which worlds on which layer, both endings, the loop, layer 7 | [WHOLE_GAME.md](WHOLE_GAME.md) |
| Our direction: what we take from Zelda, Risk of Rain 2 and the others, and what to match | [GAME_DESIGN.md](GAME_DESIGN.md) §1a, physics as a way to play in §1b |
| The story, each world's look, Grok's look, both hubs | [STORY.md](STORY.md) |
| Fighting, weapons, spells, movement, tools, items, enemies | [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) |
| Ordinary enemies: spawn tags, when they appear, modifiers, the list, the model queue | [ENEMIES.md](ENEMIES.md) |
| The finale of the game: the way home and the last fight | [FINALE.md](FINALE.md) |
| The boss of each branch, the final bosses of a layer | [BOSSES.md](BOSSES.md) |
| Every spell: numbers, and how effects are drawn | [MAGIC.md](MAGIC.md) |
| The three magic styles, and a brief for every spell | [MAGIC_BRIEFS.md](MAGIC_BRIEFS.md) |
| The utility items: the ten, their tiers, where they come from | [UTILITIES.md](UTILITIES.md) |
| The shopkeepers: looks, behaviour, lines, and what is settled about a shop beforehand | [SHOPKEEPERS.md](SHOPKEEPERS.md) |
| The locals of each layer, what they say, and the shop they run | [LOCALS.md](LOCALS.md) |
| Chests, prices, money, shrines, difficulty steps: the numbers | [LOOT.md](LOOT.md) |
| Tiers: what each means, the odds, the tier of every item, stacking | [TIERS.md](TIERS.md) |
| The chests: kinds, models, opening | [CHESTS.md](CHESTS.md) |
| Run modifiers (as Risk of Rain 2's artifacts): how they are switched and shown, Greed, adding one | [MODIFIERS.md](MODIFIERS.md) |
| What a layer is made of, branches, puzzles, combat room rules | [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) |
| A themed set of combat rooms: its rooms, how it is laid out and checked | [sets/README.md](sets/README.md) for making one, [layers/onboarding/FIREWORK_SHED.md](layers/onboarding/FIREWORK_SHED.md) for the first, [layers/sandbox/SAND_WORKS.md](layers/sandbox/SAND_WORKS.md) for the second (paused) |
| Playing as a party: doors, dying, dropping out, what each branch must have for it | [PLAYING_TOGETHER.md](PLAYING_TOGETHER.md) |
| How to build a level in code, and how it is checked | [ROOM_KIT.md](ROOM_KIT.md) |
| How one chat works alone: where it starts, where it works, how it hands over | [dev/ONE_CHAT.md](dev/ONE_CHAT.md) |
| Who builds what when several agents make one layer, and what past rounds taught us (§9) | [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) |
| How an agent who isn't Claude works here, and asks for what it needs | [dev/OTHER_AGENTS.md](dev/OTHER_AGENTS.md) |
| Combat branches and room sets that can be built as a job of their own | [layers/BRANCH_JOBS.md](layers/BRANCH_JOBS.md) |
| The prompts james gives to agents from elsewhere | [dev/HANDOFF_PROMPTS.md](dev/HANDOFF_PROMPTS.md) |
| The threads of the big round (chats in one Claude project), what each owned, who merged | [dev/BIG_ROUND.md](dev/BIG_ROUND.md) |
| The brief of each thread in that round. Still the fullest description of each job | [dev/BRIEFS.md](dev/BRIEFS.md) |
| Everything particular to one layer | `layers/<layer>/`, now [layers/onboarding/](layers/onboarding/README.md) |
| **Future plans.** The permanent layer 4, and the run's other ending, which unlocks a modifier. james has read it and his changes are in it; the world may change after playtests, the structure and the other ending are meant to stay (ROADMAP §3, point 6) | [layers/new_world/](layers/new_world/README.md) |
| **Future plans.** A world for layer 3 that goes out with layer 4, and an idea kept for later | [layers/latent_space/](layers/latent_space/README.md), [layers/benchmark/](layers/benchmark/README.md) |
| The Frontier's design, a world that is built | [layers/frontier/](layers/frontier/README.md), with LAND.md and GAMES_AND_FINALE.md beside it |
| What a world's theme has to give it | [STORY.md](STORY.md) §4, *Theme first* |
| **Future plans.** Worlds that are only a start: a pirate sea, science fiction with the speeder, a samurai tower out of an anime, a floating island ecosystem | [layers/high_seas/](layers/high_seas/README.md), [layers/outpost/](layers/outpost/README.md), [layers/training_arc/](layers/training_arc/README.md), [layers/floating_point/](layers/floating_point/README.md) |
| **Future plans.** What is parked for worlds to come, and room for a world with its own gravity | [ROADMAP.md](ROADMAP.md) §3c, [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) §6a |
| The Pacer (code) and Claude (model) as directors | [AI_DIRECTOR.md](AI_DIRECTOR.md) |
| How the live director is built, tested, and what builders bring for it | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) |
| Which items a run can give, how the rest are unlocked, the collection | [UNLOCKS.md](UNLOCKS.md) |
| Achievements: their names, the toast, the chat line and the list | [ACHIEVEMENTS.md](ACHIEVEMENTS.md) |
| Claude himself coming along in a run: what he does there, and how other code reaches him | [FOLLOWER.md](FOLLOWER.md) |
| The Subagents: the ranch's pets, what each does, skins, how they are found and kept | [SUBAGENTS.md](SUBAGENTS.md) |
| The ranch between runs: food, play things, clothes, ranch life, the ranch in a party | [RANCH.md](RANCH.md) |
| How the two hubs are built and tested | [HUB.md](HUB.md) |
| HUD and menus | [HUD_AND_UI.md](HUD_AND_UI.md) |
| The camera: tilt, shakes, the view over the shoulder, films | [CAMERA.md](CAMERA.md) |
| How the player's body moves, seen from outside | [MOTION.md](MOTION.md) |
| Skies, horizons and weather | [SKIES.md](SKIES.md) |
| Sound and music | [SOUND.md](SOUND.md) |
| Inviting friends | [LOBBY.md](LOBBY.md) |
| Voice chat | [VOICE.md](VOICE.md) |
| PvP: its own hub, modes, kits and maps | [PVP.md](PVP.md) |
| Modules, pipelines, saving, risks | [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) |
| Saving a run: what a builder must do | [dev/SAVING.md](dev/SAVING.md) |
| What a player keeps between runs: how to add to it | [dev/PROFILE.md](dev/PROFILE.md) |
| What a played run records for balancing, and the report | [dev/PLAYTEST_STATS.md](dev/PLAYTEST_STATS.md) |
| The test world and its buttons, self-tests | [dev/PLAYGROUND.md](dev/PLAYGROUND.md) |
| Sending a build to a friend | [dev/PLAYTEST_PACK.md](dev/PLAYTEST_PACK.md) |
| Working in a cloud session | [dev/CLOUD.md](dev/CLOUD.md) |

**Code notes** say how finished code works and what was tested: [m1/](m1/CONTRACT.md) (combat core, HUD, enemies, models),
[m1b/](m1b/arsenal.md) (guns, weapons, spells; a new melee weapon: [melee-kit.md](m1b/melee-kit.md)), [m2b/](m2b/items.md) (items, Hookshot). Read the one for the module you change.
Plans mentioned in them may be old.

**Research** on outside mods is in `research/`: [Iron's mods](research/IRONS_MODS.md), [Sable](research/SABLE.md), [Diorama](research/DIORAMA.md),
[Perspective API](research/PERSPECTIVE_API.md), [sound mods and newer music](research/SOUND_MODS.md), [Minecraft Cursor](research/MINECRAFT_CURSOR.md), [CTM maps](research/CTM_MAPS.md), [Nucleation](research/NUCLEATION.md) (not adopted).

**[archive/](archive/README.md) is history.** Never build from it.

## How sure is it?

Say how sure a decision is, with a date. Four words, used the same way in every doc:

| Word | Means | What an agent may do |
|---|---|---|
| **Decided** | james said so | Build it. Only james changes it |
| **Claude's call** | We chose, james can veto | Build it. Change it for a good reason, and write down why |
| **Proposed** | Waiting for james's yes or no | Build on it only where it is cheap to redo |
| **Open** | Nobody has chosen | Pick a default, keep it easy to change, and list it in ROADMAP |

No label means Claude's call. "Built" is not a decision: it says the thing exists, not that james likes it. "Awaiting playtest" means only
robots have tried it.

## Keeping the docs clean

1. **One writer per doc at a time.** The thread doing the work owns its own doc. Shared docs (everything in capitals at the top
   level, and AGENTS.md) take small, targeted edits; a rewrite is one thread's job.
2. **Change the text, don't stack notes on it.** When a plan changes, rewrite the passage as if it had always been so. No "v0.4 changes"
   lists, no crossed-out plans. Git remembers.
3. **Status lives in ROADMAP** and nowhere else. A design doc says what a thing is, not whether it is finished.
4. **Point, don't copy.** Numbers sit next to the code notes or in the doc that owns them.
5. **A plan that is finished or dropped moves to `archive/`** with a line at the top saying what replaced it.
6. Section numbers are cited in code comments. Keep them when you edit; if one goes, search `src` for it.
