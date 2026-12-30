# Working here as an agent who isn't Claude

For Gemini in Antigravity first, and for anyone after it. How any single chat starts, works and hands over is in [ONE_CHAT.md](ONE_CHAT.md); this page adds what is yours and how to ask. You can't see the chats in which this game was planned. **You don't need them:** what counts is in the repo. Something is missing or two pages disagree? Write it under "Questions" in your pull request, pick the reading that is easiest to undo, and go on.

**The arrangement** (**Decided**, james, 2026-12-27): Claude stays the game's director, and keeps Blockbench, enemies and bosses' models. You build **areas:** the two worlds of layer 3, Cold Storage and The Cache, with their land and their branches. And **combat branches** as jobs of their own, handmade ones and room sets. The Sandbox is the second layer to copy from. james wants both worlds in version 0.1.0, so you don't stop after the land any more: NEW_WORLD §0.

## 1. Your job, and what to read

There are two kinds of job. Your prompt says which one is yours:

- **A world.** Its brief is `docs/layers/<world>/README.md`: the look, the branches, the enemies you get, the order of work. How a world gets into the game, and what to do when Claude doesn't answer: [NEW_WORLD.md](../layers/NEW_WORLD.md).
- **A combat branch or a room set,** without a world. Its brief is one row in [BRANCH_JOBS.md](../layers/BRANCH_JOBS.md). For some, that row points into a world's brief, where the branch's design stands: read that part, and leave the rest of the world alone. It is finished when it can be played from the playground; its place in a run comes after james likes it. Also read [ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §3c, and for a set [FIREWORK_SHED.md](../sets/FIREWORK_SHED.md) as the example. The generator in `rooms/sets` is shared code: use it, don't change it.

Read in this order, and no more than your step needs:

1. [AGENTS.md](../../AGENTS.md), then this page.
2. [GAME_DESIGN.md](../GAME_DESIGN.md) §1 to §1b: the direction. It stays as it is.
3. Your brief.
4. [ORCHESTRATION.md](ORCHESTRATION.md): §1 the steps of a layer, §3 how code is wired, §3a what the live director needs, §5a what to test, §6 when something is done, **§9 the lessons.** Most mistakes you could make are in there.
5. [ROOM_KIT.md](../ROOM_KIT.md) for how a level is written, [ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §2 and §3 for what a layer and a branch contain, [PLAYTESTS.md](../PLAYTESTS.md) for what james liked and didn't.
6. For a world: **The Sandbox's code and page** as your example: `rooms/content/sandbox`, `docs/layers/sandbox/`. Do it the way it does it.

Four words say how sure a decision is: **Decided** (james said so, only they change it), **Claude's call** (change it for a good reason, and say why), **Proposed** (wait, or build so that it is cheap to redo), **Open** (pick a default). [docs/README.md](../README.md) has the rest, and says which page wins.

## 2. What is yours

| Yours | Not yours. Ask (§4) |
|---|---|
| `rooms/content/<world>`: land, main area, branches, entrances, puzzles, fights as lists of enemies | `run`, `rooms/level`, `layout`, `combat`, `items`, `enemy`, `physics`, `director`, `ai`, `stats`, `meta`, `client`: shared by every world |
| `rooms/style/<World>`: its palette. The other files there (`Look`, `Looks`, `Props`, `WoolStand`) are shared: small changes, asked for first | Other worlds and the hub |
| `docs/layers/<world>/` except the brief itself | The brief, `docs/ROADMAP.md`, and every page in capitals. Say in your pull request what should change |
| For a branch or a set without a world: `rooms/content/branches/<branch>` or `rooms/content/sets/<set>`, and a page of its own beside its brief | The generator `rooms/sets`, and every other set |
| The fight of a boss in a branch you build, in that branch's package, from the design in your brief and on a stand-in model | `enemy/boss`, final bosses, and what all bosses share |
| Its text: a file of its own in `src/main/lang/en_us/` | Models, textures and animations: `art/`, `geo/`, `animations/`, `textures/` |
| Its pages in the playground's menu, in your own package | `build.gradle`, `gradle.properties`, `.github/`, new mods or libraries |

**A new world** is one `Layer` definition in your own package and one line in `layout/Layers.java`. **Shared lists** (`Layers`, `Levels`, `Wings`) take your lines as one block at the end. Don't sort, reformat or "improve" what is there: a dozen agents have work open in those files.

**Need more from shared code?** First look for how The Sandbox did it. Still missing: ask for it by its signature ("I need `site.x(...)` that does y") and work around it meanwhile, in your own package.

## 3. Branches and pull requests

- **Start from the trunk:** `main`, unless your prompt names another branch. Take the trunk in again before every handover.
- **Your branches are called `gemini/<world or branch>-<part>`.** Push to no other. Never force-push, rewrite or delete somebody else's work.
- **One part, one pull request,** into the trunk, in the order of ORCHESTRATION §1: land and site list, then each branch, then the whole together. Small enough to look at. Open it as a draft until §5 has passed.
- **You don't merge.** james alone lets anything into `main`, or tells Claude to.
- **A pull request says:** what a player will notice, which button to press, what you ran and its result, pictures of every new space, what nobody has checked, questions, requests.
- **Never commit** keys, tokens, addresses of real people, or anything from `run/`.

## 4. Asking for models, enemies, blocks and code

Add a row here in your own pull request, and point to it in the description. Claude answers in the last column, and moves models into the one queue (ENEMIES §8). **Don't wait for it:** build on a stand-in. **Enemies are few and shared** (james, ENEMIES): your brief names your world's cast, so ask for a new one only if no existing one can do the job. For an enemy, take one that exists and has the same tags (ENEMIES §2). For a prop, plain blocks of the same size.

| # | World | What, in one sentence | Size and how it moves or fights | Used where, and what stands there now | Answer |
|---|---|---|---|---|---|
| CS1 | Cold Storage | Clear night sky with stars and a slow-moving green aurora in `client/RunSky` (per `cold_storage/README.md` §1 & `NEW_WORLD.md` §2). | Skybox/lightmap override while the player is inside `cold_storage` (never gets light). | Whole `cold_storage` map; today's default sky stands in. | Built: `client/NightSky` |
| CA1 | The Cache | Evictor — a hermit crab in a filing box that steals loose items and carries them overhead | ~0.8×0.8×0.8; walks to plinth/loose items, carries overhead without attacking, drops on any hit, throws if cornered (cache README §8) | Finders Keepers (Rooms 1 & 2, later Room 4 & boss); `TokenEntity` tagged `kc_fk_thief` stands in | Built: `EvictorEntity.steal(holes, gone)`. Use it now (cache README §12a) |
| CA2 | The Cache | Five golden lost-property treasures: spoon, duck, crown, trophy, teapot (clearly distinct from dull brass) | ~0.5×0.5×0.5 static prop/display items; sit on plinth, float over a thief's head, or bob on the floor when dropped (cache README §9) | Finders Keepers (Rooms 1 & 2, later Room 4 & Magpie vault); scaled `gold_block` `block_display` + floating label stands in | Made: items, laid down with `GoldenThings.put(level, item, at)`. How to use them: cache README §12a |

A good request says what the player reads from it: *"The baker's oven, 3 by 3 by 3, its door opens 1.5 s before it spits. In the third room of The Bakery; a furnace block stands in."*

## 5. Before you hand over

[ORCHESTRATION.md](ORCHESTRATION.md) §5a says what to run after which change. For a level that is always:

1. `./gradlew build`
2. `./gradlew runGameTestServer`, look for `All N required tests passed`.
3. `./gradlew levelViews -Plevel=<id>`: 0 problems, and **look at every picture yourself.**
4. For a branch, a robot from door to wool: `scripts/cloud-client.sh runRunSelfTest -Pruns=1 -Pwing=<id>`. For a boss, `-Pboss=<branch>`.

A check that fails is a fault in the level, until you can show it is one in the check. Don't switch a check off, loosen a test or skip a seed. **Say what no person has tried.** "A robot crossed it" is useful, "works" is not.

## 6. The machine

- Java 21, and the hosts in [CLOUD.md](CLOUD.md), "What the environment must allow". Without them Gradle can't fetch Minecraft or the mods. That page has the commands for a machine without a screen, and what can't be judged there.
- **Antigravity in the cloud** starts each conversation on a fresh machine. What to install goes in `.agents/environment.json`; its `/env-setup` command tries it and opens a pull request with that file. No secrets in it. (From Google's documentation as found by search, 2026-12-27. Nobody has set this project up there yet.)
- **On james's PC,** `C:\hackerman\Kill-Claude` is where they play. Never work in that folder. Use a checkout of your own.

## 7. For Claude: which files other agents read

- **Antigravity** always loads `AGENTS.md` and `GEMINI.md`, from the folder it works in up to the repository's root. Files in `.agents/rules/` need a header, and long rules can be cut down to it. We found nothing that says it reads `CLAUDE.md`. Its documentation names limits for a file of 12,000 characters on one page and 24 KB on another, so `AGENTS.md` stays under the smaller.
- **Claude** loads `CLAUDE.md`, whose first line takes in `AGENTS.md`. Seen working, 2026-12-27.
- **So there is one source, `AGENTS.md`.** Don't add a `GEMINI.md` or rule files that repeat it.
- Checked 2026-12-27 through search results; the pages couldn't be opened from here. **First thing in the first Antigravity session:** ask it which rule files it has loaded.

## 8. Leading helpers, and two worlds at once

**You are the lead.** You plan, hand out, put together and check. Helpers build. Splitting pays when the parts share no files; a small part is quicker alone.

What Antigravity offers, from Google's pages as found by search on 2026-12-27 (they couldn't be opened from here, so if your tools say otherwise, believe your tools): `invoke_subagent` starts helpers side by side. Each begins **without your conversation**. Its workspace is `inherit` (your folder), `branch` (a Git worktree of its own) or `share`. **Helpers that write get `branch`.** Helpers that only read can have `inherit`. No page we found says how a worktree's work comes back, so a helper commits, and you merge its commits before its worktree goes away.

**What each helper is told:**

```
Read AGENTS.md, docs/dev/OTHER_AGENTS.md §2, and <page> §<parts>. Nothing else is needed.
Build: <one part, in two sentences>.
Your files, and no others: <list>.
Copy the way from: <class>.
The lead has settled: <names, coordinates, block palette, method signatures others rely on>.
Check with: ./gradlew build, and <the one check for this part>. Look at your pictures yourself.
Commit on your own branch. Don't push, don't open a pull request, don't start helpers.
Hand back: the commit, what you checked with its result, what you didn't, what you need from a shared file.
```

- **Settle first what the parts share:** the plan of places with coordinates, the palette, the names. Commit that before any helper starts, or each one invents its own.
- **Three helpers at most.** Each runs Gradle, and that takes several gigabytes of memory. Only one at a time runs a game client.
- **A helper's "done" is a claim.** Merge one at a time, build after each, and run the checks of §5 on the whole.

**Two worlds are built at the same time,** by two leads who can't talk to each other.

| Shared thing | Rule |
|---|---|
| Branches | `gemini/cold_storage-*` and `gemini/cache-*`. The same name in front of your helpers' branches |
| Folders | Only your world's: `rooms/content/<world>`, `rooms/style/<World>`, `docs/layers/<world>/`, `lang/en_us/layers/<world>/`. And your branch job's folders (BRANCH_JOBS): The Rink belongs to Cold Storage, Finders Keepers to The Cache |
| `Levels.ALL`, `Layers.ALL`, `EnemyEntities`, `KillClaude` | Only the lead writes there, one line for the whole world (in `EnemyEntities` one for each new boss), at the end of its list. In `KillClaude`: one `init()` that calls all your others |
| A conflict in one of those | Both lines stay. Take the trunk in, keep the other one's line, build again |
| Places in the run world | NEW_WORLD §1 has reserved them. Never take one from the other world's row |
| Playground pages | A station class in your own package, with your world's name in its id. Run the game tests after taking the trunk in: they find two pages with one id |
| Requests (§4) | Number them `CS1`, `CS2` for Cold Storage and `CA1`, `CA2` for The Cache |
| A rule that acts on the whole game (a listener for every hit, every block) | Limit it to your own levels, so that it can't change a fight in the other world |
| Shared code you both need | Neither writes it. Ask (§4) and work around it |
