# Layers, branches and puzzles

What a layer is made of and the rules its spaces follow. How to build one in code is in [ROOM_KIT.md](ROOM_KIT.md); who builds which
part is in [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md); how each world looks is in [STORY.md](STORY.md) §4; what is
particular to layer 1 is in [layers/onboarding/README.md](layers/onboarding/README.md).

"Wing" in code, older notes and the rules below means **branch**.

## 1. What is authored and what is shuffled

- Every space is built by hand in code and is the same every time. Nothing a player has to solve is made at runtime.
- **Shuffled per run:** the worlds, which three branches are open, which chest spots are used and what is in them, enemy mixes, the move in the
  big chest.
- A branch keeps its rooms and their order. A slot in it may have alternates later.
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
| Branch entrances | One for each branch the world has. Each says from outside what is inside. The ones not open this run are visibly shut |
| Big chest | The movement upgrade. Free, opens with the first wool |
| Chests you pay for | More spots than a run uses, from plain sight to well hidden |
| Combat shrine | One clearing near the entry, before the first branch |
| Mountain shrine | One, in view of the finale arena |
| Shop, Reroll Shrine | One of each, near the middle |
| Secrets | Hidden chests, a Heart Piece, a bonus objective, easter eggs |

**Rules**
- **It is calm.** Enemies do not keep spawning (**Decided**). Fights here are ones you start: the combat shrine, the finale.
- **It changes.** Every wool does something you can see: colour returns, water moves, a way opens.
- **It has height, routes and cover.** No flat plain with boxes on it. No spot is more than about 40 blocks from something.
- **It is quick to cross.** From the middle to an edge in about 25 seconds at a sprint, less with a zipline, a launch pad or a shuttle.
- **Edges are nature:** cliffs, void, water. Never an invisible wall where another edge would do.
- **Something big moves,** and it is a physics body (§5a).
- Players may split up here. They come together for a branch and for the finale (§3a).

### 2b. Branches

- About four rooms on **one idea**, in the order of §4a: introduce, practise, twist, exam.
- **The exam is the branch's own boss** (**Decided**): three rounds, beaten with what the branch taught, or pure fighting in a combat branch. Rules in
  `BOSSES.md`, which arrives with the boss work.
- After the boss: the wool, then a fast way back to the main area.
- **No item or weapon chests** (**Decided**). A branch gives money, plus supply spots with ammo and healing: on side routes and just before
  the boss. The one item a branch may hand out is the tool it teaches (COMBAT §2.7).
- At least one fight and at least one room without enemies in every branch.
- At least one room where physics matters without a tool.

| Build | What it is |
|---|---|
| **Sealed** | A chain of rooms with no outside, standing somewhere out of sight. Its entrance in the main area is a building front, a cave, a lift. Windows show a lit scene behind the glass, never the real world |
| **Building** | Stands in the main area. Its outside, its floors and its windows are real |

| Kind | What it is |
|---|---|
| **Puzzle** | One puzzle family (§5) built up over the rooms |
| **Idea** | Built round a tool found in its first room |
| **Combat** | An arena shape and an enemy lesson that escalate |
| **Parkour** | The movement moves, moving platforms |
| **Novelty** (later, rare) | A classic map idea with our twist: a dropper you steer, a glider course, an ice boat race, mini golf with a physics ball |

- Every branch belongs to one world and is built from its materials. Puzzle logic, physics pieces and enemy lessons are shared code.
- A world has at least four branches. At least three must need no tool from elsewhere, so that three can always open.

### 2c. How much there is

| | Main areas | Branches |
|---|---|---|
| Layer 1 | 1 | 6 |
| First complete run | 4 worlds and The Weights | At least 18 |
| Full | 8 worlds and The Weights | About 32 |

## 3. Choosing what a run gets

1. Layer 1 is Onboarding. The others are drawn from the pool without repeats. Layer 4 gets the hijack pass (§8).
2. Three branches open per layer. Code filters first: only tools the party has, not the same three as last run, at least one building if the world has
   any. Then the Director picks, or a weighted random without a model (AI_DIRECTOR §4). Today it is plain random (`layout/Wings.deal`).
3. The seed picks chest spots, enemy mixes and the big chest's move.
4. A game test deals many seeds and checks that every layer gets three branches that can be finished.

### 3a. The party gate

- A branch's entrance stays shut until every party member stands in it. Ghosts count. Everyone sees **"Waiting for players 2/3"**.
- The finale starts the same way.
- The way back out of a branch is open to anyone.

## 4. Puzzle design rules

1. One idea per room. Solvable in 1–3 minutes once understood.
2. The room resets cleanly: a reset button is always reachable, and no state can be made unsolvable.
   Reset also removes blocks players placed with the Build Kit and restores the room's buildable blocks.
3. Every puzzle has a **combat pressure variant** for Act 2 (same puzzle, enemies trickling in).
4. Hints only come when a player asks Claude in chat. Each room has two authored hint tiers (a nudge, then a clearer pointer); Claude rephrases them in character. No hint ever states the solution, and nothing prompts players to ask.
5. Ghost players see extra information, so death still contributes.
6. Co-op puzzles must be solvable solo (Weight Cube or a timer stands in for the second player).

## 4a. Zelda progression (the core puzzle philosophy)

Every mechanic follows **introduce → practise → twist → exam**, and later rooms require what earlier rooms gave you.

| Step | Where | What happens |
|---|---|---|
| Introduce | First room of the branch | You get the thing in a safe room that cannot be left without using it once. No enemies, no timer. |
| Practise | Next 1–2 rooms of the branch | The same idea with a little pressure or a second step. |
| Twist | A later room of the branch | The mechanic used in a way you did not expect (grapple an *enemy* to cross; reflect a shot onto a switch). |
| Exam | The branch's boss | Can't be beaten without the branch's idea. Then the wool. |
| Final | The layer's Guardian, in the main area | Draws on the branches the party finished (COMBAT §4). Always winnable without the third. |
| Combine | Later layers | Branches may require older tools alongside their own, but only tools the party owns (§3). |

A branch *is* this table: its rooms are written in this order and never shuffled.

Rules that make this work with shuffled rooms:

- **Double Jump is everyone's from the start.** Provisional until playtests settle it (ROADMAP §6), but build on it.
- **Slam, Wall Kick and Leap** come from the big chest, one per layer, in random order (COMBAT §2.5). On layer 1 no branch may need one,
  because any branch can be a party's first. Shortcuts and secrets may use them.
- **Tools are found in branches and kept for the rest of the run.** A later branch may be easier with one. It may only need one if it is
  offered solely to parties that have it.
- **The Glider** is loot and never gates anything.
- Projectile mechanics are taught the same way: a quiet room with one Spinner before any room mixes it with other enemies; one purple shot and a switch before reflection is ever needed under fire.
- The hijacked layer assumes what the party owns and stops teaching. That contrast is part of the tone shift.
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
| Hidden information | Phase Lens reveals a code written elsewhere in the layer | *The Redacted Room* |
| Traversal | Grapple anchors, wall kicks, timed platforms | *The Atrium* |
| Sequence and sound | Note blocks play an order to repeat | *Call and Response* |
| Observation | Two near-identical rooms, find the differences | *Diff* |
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

**The Tool Use branch (not built; the tool is, COMBAT §2.7a).** More rooms are listed than a branch uses.

| Step | Room | Idea |
|---|---|---|
| Introduce | *Hello, World* | The exit is blocked by one crate. You can't leave without grabbing it once. No enemies |
| Practise | *Stack Overflow* | Stack crates to reach a high door. Too few crates if you waste one by throwing it into the pit |
| Practise | *Load Balancer* | A seesaw that needs exactly the right mass. Carry crates of different weights onto it |
| Twist | *Hot Potato* | Throw explosive barrels at a cracked wall before their fuse runs out |
| Twist | *Umbrella* | Hold a crate overhead as a moving roof through a corridor of droppers |
| Twist | *Pull the Rug* | Yank the platform an enemy turret stands on into the void |
| Exam | *Return to Sender* (capstone) | An elite that throws debris. Its weak point can only be hit by throwing the debris back. Holds the wool |

Rooms combine Tool Use with older tools in later layers: grab a Charge Cell crate and throw it
into a socket; Hookshot onto a platform you threw.

Act 2 corrupts them: the Diff room has a third copy that lies, the note blocks play slightly wrong,
a Layer 1 room is stamped upside down with the door on the ceiling.

## 6. Combat room design rules

- Each arena has a shape idea: pit, pillars, ring, two-level, corridor. Cover matters because there is no dodge.
- Spawn markers are authored; the **Pacer** (plain code, AI doc §2) fills them from a threat budget
  set by layer, difficulty and party size, and times the waves by how the party is doing. Claude can
  bias the mix but not the budget.
- **Supply spots,** not chests: ammo and healing on side routes and before the boss (§2b). In the main area, hide chests off the obvious route:
  behind a waterfall, up a wall-kick ledge, under a floor. Exploring pays.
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
- **Act 2.** The Director can trigger a set-piece event in authored arenas:
  - a section of floor detaches and falls,
  - gravity briefly weakens,
  - every loose object gets a shove.

  Each event is telegraphed, and each arena lists which events it allows.

## 7. Special rooms

- **The Exit (fake):** the largest, prettiest room in the game. Built to look like an ending.
- **Wildcard rooms:** authored shells with a live AI element. Listed in the AI doc.
- **Secret rooms:** cracked walls and Lens-only doors. Some unlock challenges or hold a bonus objective.
- **Signs and books.** Hints, jokes and lore are vanilla signs and written books, CTM style. The text
  is authored and Claude may rephrase it in character, but it never gives a solution (rule 4).

## 8. The hijack pass

Layer 4 is an ordinary world, taken over. A transform over the finished level: sculk and blackstone spreading in, lights out, props broken, signs in
the other hand, worse the deeper you go. **It never changes what a player can stand on or bump into.** One room may be stamped wrong on purpose, if it was built
for that. Not built yet; how it should look is in STORY §3.
