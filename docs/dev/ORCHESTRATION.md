# Building one layer with many agents

How several agents make one place without it looking like several places, and without undoing each other's work. The method is james's
(**Decided**, 2026-12-27): terrain first, then separate builders, then everything put together, then one detail pass. Layer 1's rebuild is the first use of it.

How to write a level is in [../ROOM_KIT.md](../ROOM_KIT.md). What a layer must contain is in [../ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §2.

## 1. The steps

| # | Step | Who | It ends with |
|---|---|---|---|
| 0 | **Brief** | Director | `docs/layers/<layer>/README.md`: the request, look, landmark, branches, what goes where, who does what |
| 1 | **Terrain** | One agent | Ground you can walk, with room kept free for every building, and the site list in code |
| 2 | **Build** | Several agents, side by side | Each part finished on its own, checked and photographed |
| 3 | **Combine** | Integrator | One branch where everything stands together and a run can be won |
| 4 | **Detail** | One agent | The whole layer gone over once by one pair of eyes |
| 5 | **Review** | Someone who built none of it | A short list of what is wrong, fixed or written down |
| 6 | **Playtest** | james | What to change |

### Step 1: terrain, in this order

1. **Topography.** Heights, water level, cliffs, the way through. In plain blocks.
2. **Biome.** Ground, rock, colour, light, sky.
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

Prefer few agents with a whole thing each over many with a slice. Two agents who must agree on every wall are one agent.

### Step 3: combining

- **One integrator per layer.** It merges the builders' branches into its own, in small steps, and opens the one pull request to `main`. The terrain agent is the
  natural choice, since everything stands on its ground.
- After each merge: build, game tests, one robot run. Then the next.
- The integrator settles clashes and tells both sides. It doesn't redesign their work.
- Old and new can stand side by side until the new one is complete. Then the old one is **deleted**, with its buttons.

### Step 4: the detail pass

Every builder ends its own page with a section **"For the detail pass"**. One line each: where (site and coordinates), what is missing, and what must not be
touched. For example: *"Station, north wall (76, 84, -110): bare. Clock or ivy. Keep the doorway clear."*

The detail agent reads all of them, walks the layer, and works on what the eye meets first: seams between two builders' work, bare walls, light, the ground
around buildings, small signs of life. It changes no route, no fight floor and no numbers.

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
- **Shared lists take additions only:** `Levels`, `Wings`, `en_us.json`, the consoles in `PlaygroundBuilder`. Add your lines as one block. Don't sort or reformat.
- `BUILD_VERSION` in `PlaygroundBuilder` goes up whenever the playground's layout changes. On a merge conflict take the higher number plus one.
- To change a file someone else is working in, ask them for the change.
- `RoomBlocks` is only for blocks every layer uses, `KcIds` only for ids several modules need. A feature's own blocks and ids stay with it.
- **Tests** go in the feature's own `GameTests` class, not in `SmokeGameTests`. In `en_us.json`, one block of lines per feature.
- **Pages:** `docs/layers/<layer>/README.md` is the director's. Each builder writes its own page beside it (`TERRAIN.md`, `BRANCHES.md`, ...). Shared docs: see
  [../README.md](../README.md), "Keeping the docs clean".

**How a new feature is wired,** so that many can be added side by side (from the code review, 2026-12-27):

1. **Its own package,** with its own `DeferredRegister` and an `XxxModule.init` that `KillClaude` calls in one line. Renderers go in its `client` subpackage, wired from `KillClaudeClient`.
2. **Something levels can place** adds one record and a shorthand to `Site`, one-line calls in `LiveSite` and one line in `LevelChecks`. Its logic lives in its own package.
3. **A `Site` is shared by every run.** Nothing that changes during a run goes on it. Block changes go through `LiveSite.set`, which puts them back.
4. **Entities a run spawns** carry `Site.RUN_TAG`, are `noSave`, and survive their chunk unloading.
5. **Repeating level code** (`live.after` loops) checks `live.playersHere()` first. Reading a block on a map nobody is on loads its chunks.

## 4. Git

- Each thread pushes to its own branch and to no other. Build on another thread's work by merging its branch.
- Push early: unpushed work can't be built on, and a cloud machine can disappear.
- Pull requests to `main` say which others they contain or must come after. **james approves what goes into `main`.**
- Never force-push over someone else's work.
- **When parts are combined on one branch, that branch is the trunk** until it is merged, and it goes into `main` as one merge commit. Never squash it: the branches inside it would no longer
  be recognised and would all clash.

## 5. Machines

- Cloud sessions build, test and take pictures ([CLOUD.md](CLOUD.md)). They can't judge feel, sound or frame rate.
- **Blockbench is on james's PC,** one program for everyone, so one thread uses it at a time and leaves projects it didn't open alone. What it makes next is
  the queue in [../ENEMIES.md](../ENEMIES.md) §8.
- `C:\hackerman\Kill-Claude` is **where james plays.** Never switch its branch, pull, build or stop a program there unless james asks. Use a separate
  worktree under `.claude/worktrees/`.

## 6. Done means

| For | Done when |
|---|---|
| Any level | Game tests pass; you have looked at pictures of every space; a robot run through it is clean |
| Anything james should try | It has a playground button ([PLAYGROUND.md](PLAYGROUND.md)) |
| A design decision | It is in the doc that owns it, with how sure it is |
| A part of a layer | Its page is written and has its "For the detail pass" section |
| The layer | Someone who built none of it has reviewed it from the pictures and the code, against STORY's look and ROOM_KIT §3b |

Say plainly what was **not** checked. "Robots crossed it, no person has" is useful. "Works" is not.

## 7. A brief for a builder

Copy this, fill it in, leave nothing implied.

```
Build:       <the part, in one sentence>
Read first:  STORY §<n>, layers/<layer>/README.md, ROOM_KIT, <code to copy from>
It must:     <three to six things a player will notice>
Your place:  site id <id>. Size, floor height and facing are in the site list
You own:     <files>. You hook in through <one line, where>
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
- Don't build three layers at once on a method that hasn't survived one. The second world starts when playtest two's answers are in.
- At the end of a stretch, update ROADMAP: what landed, what is next, what waits for james.
