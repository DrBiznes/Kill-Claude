# Building one layer with many agents

How several agents make one place without it looking like several places, and without undoing each other's work. The method is james's
(**Decided**, 2026-12-27): terrain first, then separate builders, then everything put together, then one detail pass. Layer 1's rebuild is the first use of it.

How to write a level is in [../ROOM_KIT.md](../ROOM_KIT.md). What a layer must contain is in [../ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §2.

## 1. The steps

| # | Step | Who | It ends with |
|---|---|---|---|
| 0 | **Brief** | Director | `docs/layers/<layer>/README.md`: the request, look, landmark, biome, **how getting around is fun, and the one thing that stands out** (ROOM_KIT §4f), Claude's works in progress (ROOM_KIT §3c), branches, what goes where, who does what |
| 1 | **Terrain** | One agent | Ground you can walk, with room kept free for every building, and the site list in code |
| 2 | **Build** | Several agents, side by side | Each part finished on its own, checked and photographed |
| 3 | **Combine** | Integrator | One branch where everything stands together and a run can be won |
| 4 | **Detail** | One agent | The whole layer gone over once by one pair of eyes |
| 5 | **Review** | Someone who built none of it | A short list of what is wrong, fixed or written down |
| 6 | **Playtest** | james | What to change |

### Step 1: terrain, in this order

1. **Topography.** Heights, water level, cliffs, the way through. In plain blocks.
2. **Biome.** The Minecraft biome it carries (ROOM_KIT §2f). Ground, rock, colour, light, sky.
3. **Plants, water, small natural things.**

The terrain agent **reserves, and does not build.** Open, level ground is left for every building, with the height and direction the builder needs. **Ask the
builders for their sizes before shaping**, and push the site list early: others can start as soon as it exists, long before the trees do.

**Lessons from the first one** are in `layers/onboarding/TERRAIN.md` §7 (arrives with PR 16): agree sizes first, overlapping terraces rather than noise hills, few rock colours in wide beds, and
many quick views while shaping.

**The site list lives in code,** not in prose. One entry per place: id, position of its middle, floor height, radius, which way it faces, how much is free
above and below. For chests also how hard it is to reach. If a place moves, the entry changes and every builder follows.

### Step 2: who builds what

| Part | Usually one agent for |
|---|---|
| Branches, inside | All of a layer's branches, or two or three each if there are many |
| Branch entrances and other buildings in the main area | All of them, so they form a family |
| Finale arena, monument and Guardian | One, together with the branch bosses |
| Chests, shrines, shop, money | One |
| Easter eggs and secrets | One, late, when it is known what is there |

**Which model** (**Decided**, james, 2026-12-29), so that layers can be bigger for less and still look good:

| Work | Model |
|---|---|
| The builds: base terrain of an area, every building, scenery, the map | **Sonnet 5.6.** It is good at building from blocks. Give it more of the work, the base terrain above all |
| The complex parts: puzzles inside branches, Sable physics within levels, complex details and additions in a layer | **An Opus agent** |
| Game direction: briefs, design calls, what goes together, review | **Opus 5.6** |

Prefer few agents with a whole thing each over many with a slice. Two agents who must agree on every wall are one agent.

### Step 3: combining

- **One integrator per layer.** It merges the builders' branches into its own, in small steps, and opens the one pull request to `main`. The terrain agent is the
  natural choice, since everything stands on its ground.
- After each merge: build and game tests. One whole robot run for each batch of merges (§5a).
- The integrator settles clashes and tells both sides. It doesn't redesign their work.
- Old and new can stand side by side until the new one is complete. Then the old one is **deleted**, with its buttons.

### Step 4: the detail pass

Every builder ends its own page with a section **"For the detail pass"**. One line each: where (site and coordinates), what is missing, and what must not be
touched. For example: *"Station front, north wall (76, 84, -110): bare. Clock or ivy. Keep the doorway clear."* A page about a hidden branch lists only what is hard to read.

The detail agent reads all of them, walks the layer, and works on what the eye meets first: seams between two builders' work, bare walls, light, the ground
around buildings, small signs of life. It changes no route, no fight floor and no numbers.

**It works on the main area and the branches built into it.** Hidden branches get no detail pass (**Decided**, ROOM_KIT §3c): there it only repairs what a player can't read, such as a dark exit, a plate that looks like floor, or
an attack warning lost against the wall.

## 2. Agree before you build

Most lost work came from two agents assuming different things. **Send one message with your numbers first**, to everyone your part touches:

- size, height, floor level, which side the door is on;
- what must stay clear, above and below;
- the method or record you will call, spelled exactly as it will be in code;
- what you do **not** do, and who does;
- which files you write in.

Then start. Say "I'm building this now, tell me only what to change". Whoever defines something shared pushes that small piece first and says so.

**Look for the gaps between parts**, not only inside your own. Two found in layer 1: the big chest had no place on the new map, and draining the
lake with the second wool would have made the third branch impossible. No single thread could see either.

## 3. Files

- **One writer per file.** A builder's code is in its own classes. It hooks into someone else's level through one line, such as `StargazerArena.build(site, s)`.
- **Shared lists take additions only:** `Wings`, `EnemyEntities`, `Levels`. Add your lines as one block. Don't sort or reformat.
- **The playground has no shared list.** Write a page of its menu in your own package ([PLAYGROUND.md](PLAYGROUND.md), "Adding a button or a page").
- To change a file someone else is working in, ask them for the change.
- `RoomBlocks` is only for blocks every layer uses, `KcIds` only for ids several modules need. A feature's own blocks and ids stay with it.
- **To know what happens in a run,** listen: `RunEvents.listen` (`run/RunEvent`). Don't poll the run and don't add a call to your feature in `Run`. If the run doesn't announce it yet, add an event with ids only.
- **Tests** go in the feature's own `GameTests` class. `dev/TestKit` has a floor, a player and a Token to test with, `dev/GunRange` a target to shoot at. **Text** goes in the feature's own file under `src/main/lang/en_us/`, in any folder; the build joins them and fails if two files have the same key.
- **Pages:** `docs/layers/<layer>/README.md` is the director's. Each builder writes its own page beside it (`TERRAIN.md`, `BRANCHES.md`, ...). Shared docs: see
  [../README.md](../README.md), "Keeping the docs clean".

**How a new feature is wired,** so that many can be added side by side (from the code review, 2026-12-27):

1. **Its own package,** with its own `DeferredRegister` and an `XxxModule.init` that `KillClaude` calls in one line. Renderers go in its `client` subpackage, wired from `KillClaudeClient`.
2. **Something levels can place** adds one record and a shorthand to `Site`, one-line calls in `LiveSite` and one line in `LevelChecks`. Its logic lives in its own package.
3. **A `Site` is shared by every run.** Nothing that changes during a run goes on it. Block changes go through `LiveSite.set`, which puts them back.
4. **Entities a run spawns** carry `Site.RUN_TAG`, are `noSave`, and survive their chunk unloading.
5. **An enemy, a boss or a branch** is one entry: `enemy/EnemyEntities` or `layout/Wings`. Renderers, fights, commands and the playground's menu read the list.
6. **Repeating level code** (`live.after` loops) checks `live.playersHere()` first. Reading a block on a map nobody is on loads its chunks.

### 3a. Made for the director

The live AI director is the most important feature of the game (**Decided**, james, 2026-12-27). He can only be interesting in places that give him something to see and to do. So **whoever designs a part
says what he sees and does there, in the design and not afterwards.** Six answers:

| | Question | Good | Bad |
|---|---|---|---|
| **Sees** | What does he know about it, and what does he hear while it is played? | An id, one sentence written for him, tags, usual minutes. Events: entered, nearly died, finished, something funny. Code works out "stuck" from the usual minutes | Every hit and every step |
| **Cards and choices** | Which of his cards work here (AI_DIRECTOR §4), and which one choice of its own does it have, with two or three versions? | Dare yes, low gravity no. A twist room in two versions, both built and tested, and you notice the difference | A number nobody feels, or free text that builds something |
| **Never here** | What would break this place? | Low gravity over a pit | Nothing listed, and found out by a player |
| **Spots** | Where can a note float, a delivery land, and he be seen? | Beside the way in, in view | On a jump, a hook route or a telegraph |
| **Moments** | Where does he have something to react to, or a place to appear? | A window he looks through, a sign he can write, a bet before the boss | A line every ten seconds |
| **Without him** | What happens with no key, no answer in time, or no money left? | The seed picks from the same list | A hole in the game |

What a branch, boss, enemy, item, chest or world must bring, in one table: [DIRECTOR_HARNESS.md](DIRECTOR_HARNESS.md) §7.

- **Every option is fair and can be finished,** in every combination. The checks try them all, so keep the lists short.
- **What he sees is written in code,** beside the definition of the thing, so that his list of what exists fills itself.
- **He chooses, code does it.** What he chose goes through the same path as the seed's choice, and is undone on every way out of a run.
- **The best test:** could a friend watching tell that he did it? If not, leave it out.

Who he is, his cards and his limits: [../AI_DIRECTOR.md](../AI_DIRECTOR.md).

## 4. Git

- **The trunk is `main`** (james, 2026-12-29). One chat working alone: [ONE_CHAT.md](ONE_CHAT.md).
- Each thread pushes to its own branch and to no other. Build on another thread's work by merging its branch.
- Push early: unpushed work can't be built on, and a cloud machine can disappear.
- Pull requests to `main` say which others they contain or must come after. **james approves what goes into `main`.**
- Never force-push over someone else's work.
- **When parts of one layer are combined on one branch,** it goes into `main` as one merge commit. Never squash it: the branches inside it would no longer
  be recognised and would all clash.

## 5. Machines

- Cloud sessions build, test and take pictures ([CLOUD.md](CLOUD.md)). They can't judge feel, sound or frame rate.
- **Blockbench is on james's PC,** one program for everyone, so one thread uses it at a time and leaves projects it didn't open alone. What it makes next is
  the queue in [../ENEMIES.md](../ENEMIES.md) §8.
- `C:\hackerman\Kill-Claude` is **where james plays.** Never switch its branch, pull, build or stop a program there unless james asks. Use a separate
  worktree under `.claude/worktrees/`.

### 5a. What to test

**A thread tests what it changed; the merging thread tests everything.** james, 2026-12-27: "we def dont need to test every playghround button every time".

| Changed | Run |
|---|---|
| Docs, art sources | Nothing |
| Any code | `runGameTestServer`, once, before handing over |
| A level | Also `levelViews -Plevel=<id>` |
| One branch | Also `runRunSelfTest -Pruns=1 -Pwing=<id>` |
| A boss, or the finale | Also `runRunSelfTest -Pboss=<branch>`, or `-Pfinale=terraces` |
| Run flow, `LiveSite`, physics | Also one whole robot run: `runRunSelfTest -Pruns=1` |
| A page of the playground's menu | Only that part: `KC_SELFTEST_ONLY=` with `items`, `pack`, `weapons`, `spells`, `physics`, `jumps`, `blade`, `hookshot`, `chairlift`, `hud`, `rooms` or `run`; `menu` for the menu itself, `boards` for new ground ([PLAYGROUND.md](PLAYGROUND.md)) |
| Anything aimed at or clicked in the world, or a film | Its part once more from behind, the view the game starts in: the same command with `KC_SELFTEST_BEHIND=1` ([CAMERA.md](../CAMERA.md) §3, §6) |
| The view from the side, or anything aimed at or clicked in a place that has it | `KC_SELFTEST_ONLY=side` ([CAMERA.md](../CAMERA.md) §3b) |
| The playground's own code | The full button test, about 8 minutes. The only time it is needed |

- **The merging thread:** build and game tests after each merge, one whole robot run for each batch.
- **Don't repeat a run that passed** when no code changed since. After a failure, run only what failed: `-Ptests=failed`. While you work on something, only its tests: `-Ptests=<name>` ([CLOUD.md](CLOUD.md)).
- **A test with a timeout of more than a few thousand ticks** uses `TestKit.eachTick`, not `helper.onEachTick`, which gets slower with every tick of the timeout. One that looks at every level uses `TestKit.inEveryLevel`.
- **Pull requests** get a build and the game tests by themselves, into any branch, unless they are drafts or only docs (comes with PR 31). Open unfinished work as a draft: a private repository has
  limited Actions minutes.
- **Keep `build/selftest/<seed>` and use the same seed again.** Building the maps takes about 18 seconds the first time, checking them about 1.

## 6. Done means

| For | Done when |
|---|---|
| Any level | What §5a asks for has passed, with a robot through it; you have looked at pictures of every space |
| Anything james should try | It has a playground button ([PLAYGROUND.md](PLAYGROUND.md)) |
| A branch, enemy, boss, chest or world | The director sees it and can use it (§3a), and it plays well without him |
| A branch or a boss | It meets the eight points in [PLAYING_TOGETHER](../PLAYING_TOGETHER.md), for one player and for four |
| Anything a run must remember | It is noted as [SAVING.md](SAVING.md) says, and a test covers it |
| A design decision | It is in the doc that owns it, with how sure it is |
| A part of a layer | Its page is written and has its "For the detail pass" section |
| The layer | Someone who built none of it has reviewed it from the pictures and the code, against STORY's look and ROOM_KIT §3b |

Say plainly what was **not** checked. "Robots crossed it, no person has" is useful. "Works" is not.

## 7. A brief for a builder

Copy this, fill it in, leave nothing implied.

```
Build:       <the part, in one sentence>
Read first:  GAME_DESIGN §1 to §1b (our direction, physics), STORY §<n>, layers/<layer>/README.md, ROOM_KIT, PLAYING_TOGETHER, dev/SAVING, <code to copy from>
It must:     <three to six things a player will notice>
Detail:      <full (main area, building on the map) or plain (hidden branch): ROOM_KIT §3c>
Physics:     <what can be pushed, tipped, ridden or thrown here, or none and why: GAME_DESIGN §1b>
Biome:       <a normal Minecraft one, ROOM_KIT §2f>
Your place:  site id <id>. Size, floor height and facing are in the site list
You own:     <files>. You hook in through <one line, where>
Party:       <door in and out, where four gather before the boss, where a pulled-in player lands, how one player does it (PLAYING_TOGETHER)>
Saved:       <what a run must remember of it, by which id (dev/SAVING). Usually only that it is done>
Shop:        <only for a layer: where the shopkeeper stands behind the counter of each shop (ROOMS §2a)>
Director:    <what he sees, what he can change, never here, spots, moments, without him (§3a)>
Not yours:   <what others do, and which thread>
Agree with:  <threads>, about <what>
Branch from: <branch>
Done when:   §6, plus <anything special>
Decide:      anything else. Write down why
```

## 8. Working without james

- Start from [../ROADMAP.md](../ROADMAP.md) §3, take the first thing nobody is on, and keep to its §4 on what needs asking.
- **Always leave something playable.** Before starting the next big thing, `main` or the open pull request must run from a button.
- Work that can't go on without an answer: pick the option that is easiest to undo, note it in ROADMAP §5, go on.
- Don't build three layers at once on a method that hasn't survived one. The third starts when the second stands as one map (BIG_ROUND §2).
- At the end of a stretch, update ROADMAP: what landed, what is next, what waits for james.

## 9. What the rounds taught us

Each of these cost a day or a playtest. They hold for every world and every agent.

**Working side by side**

- **A brief before a thread.** What to build, what to read, what is yours, who to agree with, when it is done (§7). Threads with a full brief came back with the right thing; one line of request came back with questions.
- **One writer, one integrator, one trunk.** Whoever builds hands to the integrator, who merges small pieces often and doesn't redesign them. Nobody merges their own work past it.
- **Shared code first and alone.** Split big shared files, and turn "add a case in six places" into one entry in a list, before ten agents need them.
- **Announce, don't hook.** Stats, director, saving and progress all listen to the same events of a run (§3).
- **Say your numbers, then go on.** Nobody waits for a yes on what can be undone.
- **The person's words go in the log, word for word** ([PLAYTESTS.md](../PLAYTESTS.md)), with what came of them. Only a commit makes a row "Built", only james makes it "Confirmed".

**Checking**

- **A robot is told the answer.** It turned the right valve every time, and james "just didnt know how to do this boss at all". A robot proves that something *can* be done, never that it explains itself or is fun.
- **Prove an opening with every starting weapon,** melee and gun, from the place you are meant to stand. Two bosses in a row had an opening nobody could hit.
- **Look at the pictures.** Checks passed on a door with slabs hanging across it and on a hole into the void under a lift.
- **Test what the player sees, not only what the server knows.** The Tutorial's body was drawn 113 degrees away from the one you could hit.
- **A test cleans up what it built,** and doesn't count on an empty floor. One left a stone floor in the air, and another failed now and then for a day.

**Building for a player**

- **A boss gets room,** never a small platform. **What opens him is met earlier in the branch,** in safety. If the wool isn't where he fell, Claude gives a hint after a while.
- **A thing you use looks like the thing.** A valve is a model with a wheel, not a light. It shows whether it is open and what it does.
- **Little text, and the right kind** (ROOM_KIT §4c): vanilla signs where a real place has one, chat bubbles for requests to Claude, floating text only where the game must explain something.
- **A fight leaves nothing behind,** water and waterlogged blocks included.
- **Walkers don't belong in a room with a big moving floor.** Use flyers. Look under every lift and platform for holes into the void.
- **Movement comes from items** (COMBAT §2.5). Main paths and branches need only basic movement, unless a branch lends a move at its door. Nothing can be skipped with one, because anybody may have any of them. **Tools stay in their branch** (COMBAT §2.7), so nothing outside may count on one, final bosses included.
- **Every item has a kind** (COMBAT §2, `items/ItemKind`), and the kind says where it may go. Give items through the inventory's own `add`. No chests or items in branches: they give money and supplies.
- **A move that carries you goes where the movement keys point,** and nowhere if none is held.
- **Final bosses have attacks of their own.** One borrowed from a branch gets its own look.
- **Name the places worth a waypoint** in your level's list. The map shows only the zone you are in.
- **Hidden branches are plain,** landmark buildings and the main area are rich (ROOM_KIT §3c).
