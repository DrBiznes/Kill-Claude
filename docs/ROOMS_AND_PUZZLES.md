# Layers, branches and puzzles

What a layer is made of and the rules its spaces follow. How to build one in code is in [ROOM_KIT.md](ROOM_KIT.md); who builds which
part is in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md); how each world looks is in [STORY.md](STORY.md) §4; what is
particular to layer 1 is in [layers/onboarding/README.md](layers/onboarding/README.md).

"Wing" in code, older notes and the rules below means **branch**.

## 1. What is authored and what is shuffled

- Every space is built by hand in code and is the same every time. Nothing a player has to solve is made at runtime.
- **Shuffled per run:** the worlds, which three branches are open, which chest spots are used and what is in them, enemy mixes.
- A branch keeps its rooms and their order. **Except a combat branch from a themed set** (§3c): its rooms are handmade too, but which of them, and in what order, changes each run.
- A space is whatever size and shape its idea needs.

## 2. Layer anatomy

One **main area** that you keep returning to, and **branches** off it.

### 2a. The main area

One large place, up to about 256 blocks across, **built terrain first** (**Decided**, james, 2026-12-27): the ground, then what grows on it, then
the buildings that were given room. Each world finds its own form: garden terraces round a lake, the inside of a crater, a drowned
cavern. There is no longer a choice between "hub" and "open" layers.

**It must hold**

| Place | What it is for |
|---|---|
| Entry | Safe. From here you see the landmark, and which way is forward |
| Landmark | One huge thing seen from everywhere. You always know where you are |
| Monument | Three wool slots. The second wool makes it ready, and the finale starts here (GAME_DESIGN §2.3a) |
| Finale arena | Where the Guardian is fought. Best when it is a place you already know that changes |
| Branch entrances | Two landmark spots for the buildings, and a few doors for the hidden branches (§3b). The doors are the same every run; what is behind each changes. The ones not open this run are visibly shut |
| Big chest | Free, opens with the first wool. Each player chooses one of three: a movement item, a Rare or Legendary weapon or passive (COMBAT §2.5) |
| Chests you pay for | More spots than a run uses, from plain sight to well hidden. Mostly low-level, a better one now and then ([CHESTS.md](CHESTS.md)) |
| Combat shrine | One clearing near the entry, before the first branch |
| Mountain shrine | One, in view of the finale arena |
| Shop, weapon shrine | One of each, near the middle |
| Food shop | In every layer (**Decided**, james, 2026-12-27). A helping costs what a small chest does (LOOT, "The canteen") |
| A shopkeeper | **Every shop is staffed** by a small Claude (**Decided**, james, 2026-12-27), with set lines and no live calls. Leave them a place behind the counter: room to stand and turn, a clear view of the goods and of whoever comes in. What they do: AI_DIRECTOR, "The shopkeeper" |
| Secrets | Spots only a move gets you to, with the high-level chests (§2d). Also a Heart Piece, a bonus objective, easter eggs |

**Rules**
- **It is calm.** Enemies do not keep spawning (**Decided**). Fights here are ones you start: the combat shrine, the finale.
- **It changes.** Every wool does something you can see: colour returns, water moves, a way opens.
- **It has height, routes and cover.** No flat plain with boxes on it. No spot is more than about 40 blocks from something.
- **It is quick to cross.** From the middle to an edge in about 25 seconds at a sprint, less with a zipline, a launch pad or a shuttle.
- **Edges are nature:** cliffs, void, water. Never an invisible wall where another edge would do.
- **Claude is still building it** (**Decided**, james, 2026-12-27): a few works in progress, tidy and half done (ROOM_KIT §3c).
- **Something big moves,** and it is a physics body (§5a).
- **Getting around is fun** (**Decided**, james, 2026-12-28; ROOM_KIT §4f).
- **One unique thing stands out:** a huge creature, a machine, a ride. The chairlift is this and the rule above in one (**Decided**, the same).
- Players may split up here. They come together for a branch and for the finale (§3a). The party is all here or all in one branch.

### 2b. Branches

- About four rooms on **one idea**, in the order of §4a: introduce, practise, twist, exam.
- **The exam is the branch's own boss** (**Decided**): three rounds, beaten with what the branch taught, or pure fighting in a combat branch. Rules in
  [BOSSES.md](BOSSES.md).
- After the boss: the wool, then a fast way back to the main area.
- **No item or weapon chests** (**Decided**). A branch gives money, plus supply spots with ammo and healing: on side routes and just before
  the boss. The one item a branch hands out is the tool it teaches, and that stays in the branch (COMBAT §2.7).
- At least one fight and at least one room without enemies in every branch.
- At least one room where physics matters without a tool.
- **Something for the live director:** what he sees, two to four things he may change, a place to speak (dev/ORCHESTRATION §3a).

| Build | What it is |
|---|---|
| **Sealed** | A chain of rooms with no outside, standing somewhere out of sight. Its entrance in the main area is a building front, a cave, a lift. Plain on purpose: good walls and light, no decoration of its own (**Decided**, ROOM_KIT §3c) |
| **Building** | Stands in the main area. Its outside, its floors and its windows are real. Full detail |

| Kind | What it is |
|---|---|
| **Puzzle** | One puzzle family (§5) built up over the rooms |
| **Idea** | Built round a tool found in its first room and handed back at the end |
| **Combat, handcrafted** | Fighting tied deeply to one other mechanic, in rooms that teach it, build on it and test it, as the train in Moving Parts does |
| **Combat, from a themed set** | Laid out anew each run from handmade rooms (§3c) |
| **Parkour** | The movement moves, moving platforms |
| **Novelty** (later, rare) | A classic map idea with our twist: a dropper you steer, a glider course, an ice boat race, mini golf with a physics ball |

- **Every branch belongs to one world** and is built from its materials (**Decided**, james, 2026-12-29: no branch is shared between worlds). Puzzle logic, physics pieces, enemy lessons and the machinery of the sets are shared code.
- A world has at least four branches. None may need anything from another branch, so any three can open in any order.
- **A world has more hidden branches than doors** (**Decided**, james, 2026-12-29; §3b). So the same map is another run each time, and a new branch needs no new door.

### 2c. How much there is

| | Main areas | Branches |
|---|---|---|
| Layer 1 | 1 | 6, then 8 with the second building at each landmark spot (§3b) |
| The Sandbox | 1 | 6 to start, two of them Hookshot branches, then 8 the same way |
| First complete run | 4 worlds and the finale | 20, and the second buildings on top |
| Full | 8 worlds and the finale | About 32 |

**The mix for the first 20** (**Decided**, james, 2026-12-27: "that sounds good but make sure combat isnt boring like some combat branches should have an interesting
element in them not just basic combat rooms one after another"). Mostly combat, with floors like Zelda's dungeons that you can fall through as in Gungeon:

| | Combat | Puzzle | Movement | Tool first |
|---|---|---|---|---|
| Layer 1, as built | Containment | Load Test, The Greenhouse | Moving Parts, The Drop Tower | Line of Sight |
| Each of the next three worlds, to start | 3 | 1 | | |
| The Sandbox, on top | | | | Two with the Hookshot |
| **Total** | **10** | **5** | **2** | **3** |

- **More and harder Hookshot branches in later worlds** (**Decided**, james, playtest four: "the hookshot is really fun now we should def have more harder hookshot branches for the
  later layers"). The Sandbox gets two, both hidden. Claude's call for the rest: each world after it plans one, harder than the last and with one new idea for the Hookshot, on top of its
  four. Line of Sight stays the easy one. A layer opens at most one Hookshot branch in a run, so two of them never fill a run's three places. Nobody can be sure to have played Line of
  Sight first, so each still shows the Hookshot in one safe room.
  - **The Sandbox's two are built** and wait for james: [layers/sandbox/HOOK_BRANCHES.md](layers/sandbox/HOOK_BRANCHES.md).
  - **The Frontier's is The Heist** (its README §5e), a fight with one puzzle in it. Its new idea: what you hook goes past you, and it is a thing you carry and throw.
  - **Ideas for the later ones** (**Proposed**, nothing of them is built; whoever designs that world picks one and fits it to the world's look). Each adds one rule to what the player knows by then:

    | Idea | What is new | Why it is harder | A boss for it |
    |---|---|---|---|
    | **Load Balancing** | You are the counterweight. Hang on one end of a beam and the other rises; let go and it falls | Two places at once: where you hang decides where you can land | A pair of scales you tip until its guard side hangs high |
    | **Hot Reload** | Anchors go on and off in a rhythm you can hear | A chain in time with a beat. You wait in the air by swinging back | It is only open on the beat when every anchor is dark |
    | **Man in the Middle** | Enemies carry the anchors. Kill one too early and your way is gone | You fight and cross at the same time | It throws its anchors away, and you catch one in flight |
    | **Recursion** | A swinging anchor: you hook a thing that itself hangs on a rope, and it swings with you | Letting go at the right moment, twice in a row | A crane you climb hook by hook while it swings |

    In that order from easy to hard. Load Balancing leans on Sable and comes first in the playground, as a toy.

- **The second building of a spot** comes on top: on The Terraces two more fights, in The Sandbox whatever that spot doesn't have yet.
- **Any of them may have a tool,** a combat branch as much as a puzzle one. Tools stay in their branch, so nothing has to be rationed. Aim for
  one or two of a world's four, so that a tool stays a treat. The Hookshot branches come on top.
- **Some of the ten fights come from themed sets** (§3c). The first set has proved to be fun. The handcrafted ones are then the special ones.
- **No combat branch is a row of plain fights.** Each handcrafted one has one element nobody else has, in every room and in its boss, and at least one room that isn't a fight. If you
  can't say in one sentence what is new about it, it isn't ready to build. Usually that element is the floor:

| Floor idea | How it plays |
|---|---|
| Fall and climb | Holes in the floor drop you to a lower floor without hurting you. There is a fight down there, and a way back up |
| The floor goes | It breaks where you stand, or where a big enemy lands. With a shovel, where you dig |
| Lanes and pits | Narrow ways between pits. Shove them in before they shove you |
| Two floors at once | A gallery over a pit, and both shoot at each other |
| It turns, tips or floods | A ring that turns, a floor that tips to the heavier side, water that rises (§6a) |
| Locks and keys | A small dungeon round one hall. Its rooms open in any order and each changes the hall |

- **A puzzle branch doesn't need a tool either.** §5 has families that work with bare hands.

### 2d. Secrets

**Decided** (james, 2026-12-27): "we should still have secret areas in the main layer overworlds and maybe even in layers because we have our global movement
power up items that people can unlock. so we rely on those and we can place some high level chests there". After playtest two (ROADMAP §3). The rest is Claude's call.

| Move | A secret it opens | What keeps others out |
|---|---|---|
| **Wall Kick** | A shaft or a gap between two walls, with a ledge at the top | More than 3 up, no steps, no ride |
| **Leap** | A ledge or an island over a drop | Wider than the fastest double jump: 17 and up |
| **Slam** | A cracked lid in the floor with a hollow under it (`site.lid`) | Only a Slam breaks it, for the rest of the run |

- **Moves are items** (**Decided**, james, 2026-12-27; COMBAT §2.5), so nobody knows beforehand which ones a party has. **Every main area has at least two spots for each move,** six or more in all.
- **Two secrets per layer hold a chest, at spots for two different moves.** One player with the right item is enough for everybody. A party that has neither sees them and goes by: that is a reason to pick such an item. The other spots stay open to
  visit, with something small to find.
- **You see it before you can reach it.** A glint, a chest lid over an edge, a crack with light in it. You go past, find the item later, and
  remember.
- **Nothing you need is there.** Not a route, not a hint.
- **Every secret has a way back** that needs no move, for a friend who was pulled along and for a mistake.
- **In branches** (**Proposed**): at most one secret per branch, from the second world on, off to the side. Its chest would be
  the one exception to "no item chests in a branch" (§2b).
- **The checks learn moves.** A secret must be out of reach at the fastest double jump and in reach with its move (`Reachable`, `LevelChecks`). **Measured:**
  Leap and a double jump go 20 blocks, chained double jumps at most 14.5 with a Tail Call (COMBAT §2.5). So build a Leap gap 17 or 18 wide.
- **On The Terraces** the golden chest's three hidden spots can be walked to today. They become ordinary detours, and new secrets get built.

## 3. Choosing what a run gets

1. Layer 1 is Onboarding. The others are drawn from the pool without repeats. Layer 4 gets the hijack pass (§8).
2. Three branches open per layer. Code filters first: not the same three as last run, at least one building if the world has
   any. Then the Director picks, or a weighted random without a model (AI_DIRECTOR §4 and dev/DIRECTOR_HARNESS §6). Today it is plain random (`layout/Layer.deal`).
3. The seed picks chest spots, and enemy mixes.
4. A game test deals many seeds and checks that every layer gets three branches that can be finished.

### 3a. The party gate

The rules are in [PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), with a list of **what they mean for a branch**. In short:

- **The host leads** (**Decided**, james, 2026-12-27). Standing in the door starts a countdown everyone sees, stepping away stops it, and at zero the whole party goes. Out of a branch the same way.
- It counts for every branch, also those that stand on the map, and for the finale.
- **The dead come back at the boss fight and when the branch is cleared** (**Decided**), not after each room. So a branch takes about five minutes and has a safe place before its boss.

### 3b. Landmark spots and entrances

**Decided** (james, 2026-12-27): the branches built into the map are good, but the map shouldn't have the same ones every run. So **a layer has two landmark spots, and each has two buildings that can stand there.** One of the two is
picked per run.

| On the map | What is random |
|---|---|
| **Two landmark spots** | Which of its two buildings stands there. Each is a whole branch with a boss of its own and full detail (ROOM_KIT §3c) |
| **A few doors to the hidden branches** | Which are open, and which branch is behind each. The doors themselves never move |

**The doors stay, the branches behind them change** (**Decided**, james, 2026-12-29: "the hidden enterences can stay the same on each map", "we can have more than three different hidden variations we just swap them out at the same hidden branch doors"). A hidden branch is a **variation** of a door, as a building is a variation of its spot:

- **A door has a look, and a list of the branches that fit it.** A mine mouth leads to something underground, saloon doors to something indoors. A branch may be on the list of several doors of its world. A plain door of the world fits all of them.
- **A world has more hidden branches than doors.** To start, two more than it has doors (**Claude's call**).
- **A new hidden branch is an entry in its world's list and its doors' lists.** The map doesn't change.
- **A sign at the door shows what is behind it today.**
- **Some of the variations are themed sets** (§3c), on the list of a door they suit.

How, all **Claude's call**:

- **A run opens three branches,** from what this map holds: its two buildings and what stands behind its doors. At least one of the three is a building.
- **One spot, one footprint.** Both buildings fit the same ground, door side and floor height, and nothing outside it may lean on which one it is. But they differ in outline, so you see from the entry that today is different.
- **They differ in play too.** If one is about movement, the other is a fight.
- **On The Terraces** the five fronts of the hidden branches keep their own look, and each has one branch today. A second branch for a front has to fit that look. **In The Sandbox** the four doors are plain ones of that world, and any of its hidden branches can be behind any of them.
- **One building per spot is enough to start.** A layer works with that, and the second comes in without changing the map.

| The Terraces | Stands today | The second building (**Proposed**, the builder may find something better) |
|---|---|---|
| Tower spot, 15 each way and 33 to the south, 8 below, 68 above | The Drop Tower: movement | **The Clock Tower,** "being on time": bells that make the hands of a clock leap. **Built** ([its page](layers/onboarding/CLOCK_TOWER.md)) |
| House spot, 31 each way, 13 below, 40 above | The Greenhouse: water puzzle | **The Playhouse,** "speaking up". A round theatre with a fight in every act. Scenery comes down as cover, and trapdoors drop you under the stage, where hecklers in five windows have to be shut up, each during its breath. **Built** ([its page](layers/onboarding/PLAYHOUSE.md)) |

- **In code:** a map with a choice in it is one level for each combination, four for two spots. The first goes by the layer's own id, the others by one of their own (`terraces.clock_tower.greenhouse`, from `layout/Layer.maps`), or everything that keeps levels by id would hand out the wrong one. All of them go through
  `LevelChecks` and `Reachable`. The seed picks, or the director through the same path (`run/RunChoices`), before the map is built, and the save keeps the pick.
  **Built:** a second building is one more name in its spot's list (`Onboarding.LAYER`); the map's builder is told which stands where.

### 3c. Themed sets: combat branches that are different every run

**Decided** (james, 2026-12-27). Their idea: "instead of just creating a bunch of basic combat branches that are always the same we can ahve our basic combat branch generator so it never gets boring". They agreed to these rules:

- **A set belongs together:** a look, handmade rooms, enemies that suit it, one twist, and the bosses that fit. Rooms and bosses are only ever mixed **within** a set, so a branch still feels designed.
- **Nothing is invented at runtime.** The game picks and orders handmade rooms. **Boss rooms stay handmade.** Only the way there changes.
- **The twist is simple and works in any order:** conveyor floors, lights that go out, barrels everywhere.
- **It comes from the run's main seed,** so the whole party has the same branch, and a layout that breaks can be built again.
- **Robots try many layouts,** so nobody gets stuck in a bad one.
- **Handcrafted combat branches stay beside them,** fighting tied deeply to another mechanic. Puzzle, movement and landmark branches stay fully handmade as well.
- **A run has one or two handcrafted combat branches,** and generated ones with them.
- **They feed each other:** a mechanic that was fun in a handcrafted branch can become the next set's twist, in a simple version.
- **One set first,** in the playground, with a button for a new layout. More sets only once james finds that one fun. **They do** (playtest five: "pretty fun"), so it goes into real runs and a second set follows.

How, **Claude's call:**

- **The branch keeps its shape** (§2b): four rooms or so, one of them without enemies, a safe place with supplies before the boss, about five minutes, everything the party rules ask for (PLAYING_TOGETHER). Each room has a **role** (way in, fight, breather, before the boss), and a layout fills the roles.
- **One doorway for all rooms of a set,** same size, height and markings, so that any two fit. A room may still go up, down or round a corner.
- **It gets harder along the way,** whichever rooms come: the Pacer's budget grows with the place in the branch, not with the room.
- **A sealed branch, plain on purpose** (ROOM_KIT §3c). Landmark spots never come from a set.
- **The first set** has about eight rooms and two bosses. Fewer, and one recognises everything on the second visit.
- **The draw** has a seed of its own made from the run's, and is always made, so that adding a room changes no other choice of the run. Not the same rooms as last run, if it can be helped. The layout follows from the run's seed, so the save needs nothing more. The director may choose the set and the boss through the same path as the seed.
- **How it is checked:** every room alone, then hundreds of layouts by the level checks without a game, then a few dozen by a robot from door to wool. A layout that fails is a bug in a room or a joint: mend that, don't skip the seed.
- **The first set is The Firework Shed,** a workshop full of powder kegs: [layers/onboarding/FIREWORK_SHED.md](layers/onboarding/FIREWORK_SHED.md) has its rooms, how a layout is made and how to add a room. Ten rooms and two boss rooms. How to make another: [sets/README.md](sets/README.md).
- **Doors.** A set is a hidden branch like any other: one variation of a door it suits (§3b), drawn with the rest and never in every run (james, 2026-12-27: it was in every run at first). On The Terraces The Firework Shed has a front of its own. In The Sandbox a plain door takes The Sand Works as it is.
- **More sets, one in each of a few worlds** (**Decided**, james, 2026-12-29: "we want more laid out from a set each run combat branches thats one of the most interesting branch types", "one in a few layers as a hidden enterence variation. they should be on theme with the hidden door enterence"). At most one set per world to start, so that a run never opens two of them in one layer. The set's look starts from its door: decide the door first, then the rooms. Which worlds, and when: ROADMAP §3b.

### 3d. Where a branch lives in the files

**Claude's call** (2026-12-29), after james asked that the files follow the layout: world first, then built in or hidden. **The move was made in 0.2.2** (ROADMAP §3b, step 3); the last column says what is where today.

| What | Code, under `rooms/content/` | Its page, under `docs/layers/` | Today |
|---|---|---|---|
| A world: its land, its layer definition, its final boss's floor | `<world>/` | `<world>/README.md` | `onboarding/` (The Terraces), `sandbox/`, `frontier/`, `cold_storage/`, `fine_print/` |
| A building on a landmark spot ("built in") | `<world>/built/<branch>/` | `<world>/<BRANCH>.md` | Terraces: `drop_tower`, `greenhouse`, `clock`, `playhouse`. Sandbox: `hourglass`, `toy_boat`, `pyramid`. Cold Storage: `lighthouse`, `ice_hotel`. And those played on the land with a way in of their own: The Fine Print's `paper_dragon` and `magic_lantern`, The Frontier's `derby` and `few_shot` |
| A hidden branch behind a door | `<world>/hidden/<branch>/` | `<world>/<BRANCH>.md` | Terraces: `moving_parts`, `containment`, `load_test`, `line_of_sight`. Sandbox: `garbage_collection`, `pull_request`, `high_noon`, `toy_chest`. Cold Storage: `snow_globe`, `sled` (both courses). The Fine Print: `page_turner`. The Frontier: `last_call`, `short_fuse`, `heist` |
| A themed set: its rooms and boss rooms | `<world>/hidden/<set>/` | `<world>/<SET>.md` | `onboarding/hidden/firework`, `sandbox/hidden/sand` |
| A branch out of the draw | Stays where it is, and its layer class says so | | None: The Rink and Thaw were deleted in 0.2.2 |
| A scene or a boss kept for a world that doesn't exist yet | `parked/<scene>/`, named in `Layers.PARKED`. A boss's entity stays in `enemy/boss`, marked `parked()` | ROADMAP §3c | `parked/kraken/`, `parked/collector/`. So already |
| A world's own rules, if it has any (TECH_ARCHITECTURE §6a) | `<world>/rules/` | `<world>/README.md` | None yet |

- **`content/branches/` and `content/sets/` are gone.** Nothing is shared between worlds (§2c), so no branch needs a place outside its world.
- **What several branches of one world share stays in `<world>/`:** a look, a tool's stand, the horse. So does a door's front on the land, even one that only ever leads to one branch (`ShedFront`). A building's own outside goes with the building.
- **A package is named after the branch's id,** or after the thing where one package holds two branches (`sled`) or the id is long (`clock`, `firework`, `sand`).
- **Shared code stays where it is:** the machinery of the sets in `rooms/sets`, the building blocks, the puzzle and physics pieces. [sets/README.md](sets/README.md), how to make a set, stays too.
- **Ids don't change,** only packages. A saved run and the lang keys know a branch by its id.
- **The layer class is the one list:** which spot takes which buildings, which door takes which hidden branches, and what is out of the draw.

## 4. Puzzle design rules

1. One idea per room. Solvable in 1–3 minutes once understood.
2. The room resets cleanly: a reset button is always reachable, and no state can be made unsolvable.
   Reset also removes blocks players placed with the Build Kit and restores the room's buildable blocks.
3. Every puzzle has a **combat pressure variant** for the hijacked layer (same puzzle, enemies trickling in).
4. Hints come from Claude, when a player asks him or grumbles about the puzzle in chat (§4b). Every step of a puzzle branch has at least two written ones: a nudge, then a plainer pointer. Only the last one may give the answer away.
5. Ghost players see extra information, so death still contributes.
6. Co-op puzzles must be solvable solo (Weight Cube or a timer stands in for the second player).

## 4b. Steps: goals and hints

**A branch lists its steps once, and each step has two kinds of words** (**Claude's call**, 2026-12-29, after playtesters didn't know what a puzzle wanted of them):

| | Says | Who sees it |
|---|---|---|
| **The goal** | What to do, never how: *Shut the hecklers up*, *Beat The Prompter* | Everybody, always: the line under the minimap and the pause screen ([HUD_AND_UI.md](HUD_AND_UI.md) §2u) |
| **The hints** | How, a little plainer each time | Whoever asks Claude |

**Decided** (james, 2026-12-29: The Playhouse's bottom floor "needs a sign or better yet a hint in chat claude can give if you ask for it"). How it is built and worded is Claude's call.

- **Asking:** say anything to Claude that asks for help or complains, such as *"claude wtf this puzzle is too hard"*. Inside a puzzle branch his name isn't needed: *"hint"*, *"i'm stuck"* or *"i don't get it"* is enough.
- **The answer fits where the party is.** A branch lists its steps in order, and the first one still to do is the hint he gives. A step may hand him something live: under The Playhouse's stage he names the window to watch.
- **Asking again gets a plainer one.** First the nudge, then the pointer, then (if the step has a third) the answer. The count is per step and for the whole party.
- **With a key** the real Claude gets the written hint on his page and says it in his own words, with the order not to give away more. **Without one** the stand-in says the written line. A grumble that doesn't name him is always answered with the written line, and nothing of it is sent anywhere.
- In a boss fight the boss's own tip comes first (BOSSES).

**Adding steps to a branch** takes a list and its lines, and nothing in the director's or the HUD's code:

```java
site.hints(ID)                                                    // the branch's id: this site's own, or a building's
        .step("tree", live -> !live.facts().has(ID, "tree"))      // true while this step is still to do
        .step("strips", live -> !live.facts().has(ID, "strips"), live -> new Object[] {nextRope(live)})   // what %s stands for
        .step("boss", live -> !live.isCleared("play_three"))
        .step("wool", live -> true);
```

- Steps stand in the order they are done. A check is only asked once every step before it is done, so it needn't repeat them. Read from `live.facts()` and `live.isCleared`, which a run that is opened again still has.
- The lines are `killclaude.hint.<branch>.<step>.1`, `.2` and optionally more, in the branch's own lang file. At least two, 140 characters at most, whole sentences, in Claude's voice: he built the place and is fond of it.
- The goal is `killclaude.hint.<branch>.<step>.goal`, one for every step. 34 characters at most, no capital at the start and no full stop (the pause screen puts it after *Next:*). It names the thing to get done and leaves the way open: *break the orange floor*, not *drop two anchors on it*. It gets the step's `%s` too: *find the three keys (2 of 3)*. Two steps of one branch never share a goal, or the line wouldn't blink.
- A hint that names a button writes `[use]`, `[attack]` or `[sneak]`, so it shows the player's own cap ([HUD_AND_UI.md](HUD_AND_UI.md) §1b).
- Steps of a building count inside its box, all others in the whole level. Nothing is said for a branch whose wool is taken.
- **A branch played on the open land,** with no door and no building, gives its list a box of its own: `site.hints(ID).within(box(...))`. Its steps count in there and while the party plays it. The Derby and Few-Shot do (`FrontierRun.steps`).
- The game test `directorHintsAreWritten` reads every step of every level and fails on a missing or overlong goal or hint.
- **Look at them:** playground, HUD, **Goal lines** shows each written goal under the minimap, one a press.

**Have them:** every branch of The Terraces, The Sandbox, Cold Storage and Fine Print, and every branch of The Frontier. **Without:** the generated combat sets and the rounds of a boss. Without a list Claude falls back on the branch's one sentence, and the HUD says *Get the wool in* and the branch's name.

**Coarse on purpose:** a step can only be as fine as what the branch remembers. Magic Lantern keeps its cards and lamp in memory only, so its climb is one step with the boss; the sled rides have no step of their own; a page of Page Turner counts when somebody walks out of it. A fight that shuts no door (Moving Parts, the lower Drop Tower, Line of Sight's mast) stays the goal until it is won or a later fight starts. **No person has played any of these with the line on, and the hints were written from the code.**

## 4a. Zelda progression (the core puzzle philosophy)

Every mechanic follows **introduce → practise → twist → exam**, and later rooms require what earlier rooms gave you.

| Step | Where | What happens |
|---|---|---|
| Introduce | First room of the branch | You get the thing in a safe room that cannot be left without using it once. No enemies, no timer. |
| Practise | Next 1–2 rooms of the branch | The same idea with a little pressure or a second step. |
| Twist | A later room of the branch | The mechanic used in a way you did not expect (grapple an *enemy* to cross; reflect a shot onto a switch). |
| Exam | The branch's boss | Can't be beaten without the branch's idea. Then the wool. **Nothing before it shows the boss or its fight** (james, 2026-12-30): a room may train what the boss asks for, in other clothes. |
| Final | The layer's Guardian, in the main area | Draws on the branches the party finished (COMBAT §4). Always winnable without the third. |
| Carry on | Later layers | What carries over is your items and your skill, never a tool. A later branch may be harder, but never asks for a move it doesn't lend. |

A branch *is* this table: its rooms are written in this order and never shuffled. A mechanic that has to be taught needs that order, which is why a themed set (§3c) only has a twist that needs no teaching.

Rules that make this work with shuffled rooms:

- **Double Jump is everyone's from the start.** Provisional until playtests settle it (ROADMAP §6), but build on it.
- **Slam, Wall Kick and Leap are items** (**Decided**, COMBAT §2.5). No main path and no branch may need one, on any layer, unless the branch lends it at its door (`site.lend`). Shortcuts and secrets are built for them (§2d).
- **And none may break with one.** Anybody can have any move in their first branch. What must not be skipped has a door, a wall to the ceiling or a lid, not a wide gap.
- **Tools stay in the branch that teaches them** (**Decided**, COMBAT §2.7). Every branch starts from nothing and may be as odd as it likes.
- **The Glider** is loot and never gates anything.
- Projectile mechanics are taught the same way: a quiet room with one Spinner before any room mixes it with other enemies; one purple shot and a switch before reflection is ever needed under fire.
- The hijacked layer stops teaching. That contrast is part of the tone shift.
- **Hints are asked for, never pushed** (rule 4 above). Claude does not interrupt a stuck party and never gives the solution.
  The one exception is a boss: if nobody has opened it for a while, he drops a hint.

## 5. Puzzle families (vanilla mechanics)

| Family | Mechanism | Example room |
|---|---|---|
| Light routing | Beams bounced with the Mirror Plate onto receivers | *Hall of Mirrors* |
| Power routing | Charge Cells into sockets, limited cells | *Three Doors, Two Batteries* |
| Piston mazes | Floors and walls that shift on a rhythm | *Piston Bridge* |
| Weight and plates | Pressure plates, Weight Cube, mobs as weights | *Hold the Door* |
| Physics (tool-free) | Sable bodies anyone can use: push, stand on, tip over, balance (§5a) | *Seesaw*, *Swing Set* |
| Physics (Tool Use) | Grab, carry, stack and throw loose objects (§5a) | *Stack Overflow*, *Hello, World* |
| Hidden information | Phase Lens reveals a code written elsewhere in the branch | *The Redacted Room* |
| Traversal | Grapple anchors, wall kicks, timed platforms | *The Atrium* |
| Sequence and sound | Note blocks play an order to repeat | *Call and Response* |
| Observation | Two near-identical rooms, find the differences | *Diff* |
| Line puzzles | Draw one line through every tile of a panel or a floor, no tile twice. Bigger ones are walked, with the tiles falling behind you | *Attention* |
| Shapes that fit | Turn and push big pieces into the holes they belong in. One piece turns out to be a bridge, or a key seen from the side | *Square Peg* |
| Escape room | Several small locks feeding one door, clues spread around | *The Waiting Room* |
| Construction | Build Kit: break a fixed budget of marked blocks, build a route with them | *The Ascent* (exit high on the wall), *Bridge Budget* (exactly enough blocks to cross, if you don't waste any) |

**Construction rules.**
- The room's block budget is authored. Slack is +10% on Layer 1 and +0 by Layer 3.
- The validator checks that a route exists within the budget.
- Blocks can be placed only on `killclaude:build_surface`, so players can't build around the puzzle.
- A twist room: enemies that shoot placed blocks.

## 5a. Physics rooms (Sable, decided 2026-11-20)

All physics uses Sable sub-levels ([research/SABLE.md](research/SABLE.md)).

How bodies are declared, driven, reset and checked is in ROOM_KIT §5a. Budget: about 12 loose bodies in one place, 64 blocks each. Every
physics room has a reset within reach, and a reset puts every body back.

**Tool-free physics (any run).** Things you push, stand on and time. Players walking into a loose
body push it (we apply the impulse; Sable alone doesn't).

| Room | Idea |
|---|---|
| *Seesaw* | A hinged plank over a pit. Push a crate onto one end to raise the other to a ledge. Solo works; co-op is faster (one player stands as the weight) |
| *Swing Set* | Platforms hanging on ropes over a void. Time the jumps to the swing |
| *Counterweight* | Two platforms joined over a pulley. Stand on one and the other rises. Solo: load it with crates |
| *Domino* | A tall pillar on a hinge. Push it over and it becomes the bridge. If it falls wrong, reset |
| *Barge* | A raft on water. Push off walls to steer it through a flooded hall *(buoyancy verified in M1c: wood floats, research/SABLE.md §7a)* |
| *Rolling Release* (combat-pressure variant) | A corridor where boulders roll down at telegraphed intervals. Dodge into side alcoves |

**The Tool Use branch (not built; the tool is, COMBAT §2.7a). Planned as The Sandbox's puzzle branch** (Claude's call). More rooms are listed than a branch uses.

| Step | Room | Idea |
|---|---|---|
| Introduce | *Hello, World* | The exit is blocked by one crate. You can't leave without grabbing it once. No enemies |
| Practise | *Stack Overflow* | Stack crates to reach a high door. Too few crates if you waste one by throwing it into the pit |
| Practise | *Load Balancer* | A seesaw that needs exactly the right mass. Carry crates of different weights onto it |
| Twist | *Hot Potato* | Throw explosive barrels at a cracked wall before their fuse runs out |
| Twist | *Umbrella* | Hold a crate overhead as a moving roof through a corridor of droppers |
| Twist | *Pull the Rug* | Yank the platform an enemy turret stands on into the void |
| Exam | *Return to Sender* (capstone) | An elite that throws debris. Its weak point can only be hit by throwing the debris back. Holds the wool |

Its branch may bring its own Charge Cells: grab one and throw it into a socket.

The hijacked layer corrupts them: the Diff room has a third copy that lies, the note blocks play slightly wrong,
a Layer 1 room is stamped upside down with the door on the ceiling.

## 6. Combat room design rules

- Each arena has a shape idea: pit, pillars, ring, two-level, corridor. Cover matters because there is no dodge.
- Spawn markers are authored; the **Pacer** (plain code, AI doc §2) fills them from a threat budget
  set by layer, difficulty and party size, and times the waves by how the party is doing. Claude changes a
  fight only with a card you can see (AI_DIRECTOR §4), and never past the cap.
- **Supply spots,** not chests: ammo and healing on side routes and before the boss (§2b). In the main area, put some chests off the obvious route,
  behind a waterfall or round a corner, and the best ones in secrets (§2d). Exploring pays.
- **Spawner Hall.** Instead of waves, 2–4 spawner constructs keep producing enemies until they are
  destroyed.
  - The doors don't lock, so pushing through is a choice.
  - Spawners telegraph each spawn (rule 1), and each has a cap so it can't flood the room.
  - Classic CTM feel, under our readability rules.

### 6a. Physics in combat rooms (decided 2026-11-20)

Arenas may use Sable for movement and cover. Any party can use all of it; it never needs the
Tool Use.

- **Moving platforms.** Kinematic platforms on authored paths: lifts, platforms circling a pit, a
  slowly rotating ring arena. Players standing on them ride along (Sable entity tracking).
- **Tilting floors.** A floor on a hinge that tips toward the side with more weight. Party spacing
  matters.
- **Loose cover.** Crates and barrels that enemy shots and explosions push around. Cover degrades
  during a fight instead of being permanent.
- **Ledges and knock-off.** Shove, explosions and punted crates can knock enemies (and players)
  into pits.
  - A player falling into a pit takes damage and respawns on the nearest ledge. It isn't a down
    or a death (decided 2026-11-20).
  - Players are never knocked down or ragdolled.
- **Hazards.** Swinging pendulum blades and falling platforms, telegraphed under combat rule 7.
- **Enemies on moving ground.** Ground-walking AI on moving sub-levels is a risk. Until it's
  proven, moving-platform arenas use flyers and turrets (Cursor, Spinner) on the platforms, and
  walkers only on fixed ground.
- **On the hijacked layer** the director can trigger a set-piece event in authored arenas:
  - a section of floor detaches and falls,
  - gravity briefly weakens,
  - every loose object gets a shove.

  Each event is telegraphed, and each arena lists which events it allows.

## 7. Special rooms

- **Wildcard rooms:** authored shells with a live AI element. Listed in AI_DIRECTOR §9.
- **Secret rooms:** §2d. Some unlock challenges or hold a bonus objective.
- **Floating texts and books.** Hints, jokes and lore hang in the air as text or are in written books. Few signs (ROOM_KIT §4c). The text
  is authored and Claude may rephrase it in character, but it never gives a solution (rule 4).

## 8. The hijack pass

Layer 4 is an ordinary world, taken over. A transform over the finished level: sculk and blackstone spreading in, lights out, props broken, signs in
the other hand, worse the deeper you go. **It never changes what a player can stand on or bump into.** One room may be stamped wrong on purpose, if it was built
for that. Not built yet; how it should look is in STORY §3.
