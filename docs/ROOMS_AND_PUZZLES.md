# Rooms and Puzzles (v0.3)

Rooms are authored in code, baked to structure files, playtested, and then shuffled per run.
Nothing a player has to solve is generated at runtime. The building style takes cues from CTM maps
([research/CTM_MAPS.md](research/CTM_MAPS.md)): vanilla blocks, hidden chests, signs, a landmark area per layer.

## 1. Room grid

- Cell size: 24 × 24 blocks, 12 high. Rooms are 1×1, 2×1, 2×2 cells, or tall (2 cells high).
- Door sockets sit at the centre of cell edges, 3 wide × 4 high. Unused sockets are sealed with wall.
- Each room has a metadata file:

```json
{
  "id": "workshop/piston_bridge",
  "layer": 2,
  "type": "puzzle",
  "size": [2, 1],
  "sockets": ["W", "E"],
  "requires": ["double_jump", "charge_cell"],
  "teaches": [],
  "players": [1, 4],
  "difficulty": 2,
  "unlock": null,
  "markers": { "spawns": 6, "chest": 1, "hint_sign": 2 }
}
```

## 2. Room types and counts per layer

| Type | Per layer | Notes |
|---|---|---|
| Entry | 1 | Safe, Claude greets you |
| Combat | 3–4 | Doors lock, waves spawn, doors open. One may be a **Spawner Hall** (§6) |
| Puzzle | 2 | One tool-free, one using an owned tool |
| Tool room | 1 | Act 1 only: Claude gives the party the tool he chose |
| Treasure | 1 | Off the main path, often behind a small puzzle |
| Shop | 1 | Spend Tokens; Claude may offer a deal here |
| Landmark Area | 1 | CTM-style set piece, 2×2 or 3×2 cells: loops, height, spawners, secret chests. Holds the Guardian key |
| Guardian | 1 | Behind a locked door; the key is elsewhere in the layer (usually the Landmark Area). Drops the layer's wool |
| Monument | 1 | Transition room between layers: place the wool to continue (GAME_DESIGN §2.3a) |
| Wildcard | 0–1 | Live AI room (see AI doc) |

Content target for v1: **~20 rooms per Act 1 layer, ~15 per Act 2 layer**, so each layer shows less
than half its pool per run. Start with 8 per layer for the first playable.

## 3. Layout generation

1. Seeded random walk on the grid for the critical path: Entry → … → Guardian.
2. Add 2–3 branches for Treasure, Shop, key room.
3. Lock the Guardian door; place the key at the end of a branch (always reachable — verified by graph search).
4. Fill each slot from the pool by type, socket fit, owned tools, party size, and not-seen-last-run.
5. Validate the whole graph, then stamp the structures.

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
| Introduce | Tool room / first room of a mechanic | You get the thing in a safe room that cannot be left without using it once. No enemies, no timer. |
| Practise | Next 1–2 rooms in the layer | The same idea with a little pressure or a second step. |
| Twist | A later room in the layer | The mechanic used in a way you did not expect (grapple an *enemy* to cross; reflect a shot onto a switch). |
| Exam | The layer's Guardian | The fight cannot be won without the layer's tool. |
| Combine | Later layers | Old tools are required alongside new ones (Layer 3 rooms assume the Layer 1 and 2 tools). |

Rules that make this work with shuffled rooms:

- **Double Jump is universal — PROVISIONAL, pending playtest.** It is taught in the first two rooms
  of Layer 1 and any room may require it.
- **Movement upgrades gate like tools** (COMBAT §2.5). Slam, Wall Kick and Leap come from each
  Act 1 layer's big chest, in random order. Rooms after the big chest may require the upgrade
  (`"requires": ["slam"]`, `"wall_kick"`, `"leap"`). Before it, only shortcuts and secrets may use it.
  The big chest's room is the upgrade's Introduce step. The Glider is loot and never gates the main path.
  - Until this is playtested and confirmed, build only the M1 arena and a handful of Layer 1 rooms,
    and tag every room that depends on it with `"requires": ["double_jump"]` so they can be found and reworked.
  - Alternative on the table: Double Jump becomes a sixth Tool ("Spring Boots") that only some runs
    get, with its own set of traversal rooms.
- **The Director chooses the party's tools.** At the start of each Act 1 layer Claude *gives* the
  party one tool (in character: a gift). There is no player choice. The next rooms are then drawn
  from the pool for that tool, so the tool decision shapes the layer.
  - Code first filters the candidates: not already owned, and not the tool this party got in the
    same slot in its last two runs. The Director picks from what is left, using build and memory.
  - Without AI, a weighted random pick over the same filtered list.
  - This rides on the existing layer checkpoint call, so it costs no extra tokens.
- Each room's metadata lists `requires` (tools/mechanics) and `teaches`. The layout generator orders
  rooms so nothing is required before it has been taught **in this run**, and places the tool room early on the critical path.
- Projectile mechanics are taught the same way: a quiet room with one Spinner before any room mixes it with other enemies; one purple shot and a switch before reflection is ever needed under fire.
- Act 2 assumes everything from Act 1 and stops teaching. That contrast is part of the tone shift.
- **Hints are asked for, never pushed** (rule 4 above). Claude does not interrupt a stuck party and never gives the solution.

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

**Authoring.**
- Moving parts are authored in the room like any other blocks, then marked:
  - a **body marker** means "assemble this connected region as one body",
  - a **joint marker** means "hinge / weld / rope here, on this axis",
  - a **path marker** gives the waypoints for kinematic platforms.
- When the room is stamped, `physics` assembles the bodies and registers them to the room.
- `reset()` removes them and assembles fresh ones from the template, so no physics state can make
  a room unsolvable.
- Metadata gains `"physics": { "bodies": 4, "kinematic": 1 }` so the layout generator and the
  performance budget can see the cost.
- Budget: at most 12 dynamic bodies per room and 64 blocks per body. Bodies sleep until the party
  enters the room.

**Tool-free physics (any run).** Things you push, stand on and time. Players walking into a loose
body push it (we apply the impulse; Sable alone doesn't).

| Room | Idea |
|---|---|
| *Seesaw* | A hinged plank over a pit. Push a crate onto one end to raise the other to a ledge. Solo works; co-op is faster (one player stands as the weight) |
| *Swing Set* | Platforms hanging on ropes over a void. Time the jumps to the swing |
| *Counterweight* | Two platforms joined over a pulley. Stand on one and the other rises. Solo: load it with crates |
| *Domino* | A tall pillar on a hinge. Push it over and it becomes the bridge. If it falls wrong, reset |
| *Barge* | A raft on water. Push off walls to steer it through a flooded hall *(depends on buoyancy, unverified in Sable)* |
| *Rolling Release* (combat-pressure variant) | A corridor where boulders roll down at telegraphed intervals. Dodge into side alcoves |

**Tool Use route (tool-gated, Zelda steps from §4a).**

| Step | Room | Idea |
|---|---|---|
| Introduce | *Hello, World* | The exit is blocked by one crate. You can't leave without grabbing it once. No enemies |
| Practise | *Stack Overflow* | Stack crates to reach a high door. Too few crates if you waste one by throwing it into the pit |
| Practise | *Load Balancer* | A seesaw that needs exactly the right mass. Carry crates of different weights onto it |
| Twist | *Hot Potato* | Throw explosive barrels at a cracked wall before their fuse runs out |
| Twist | *Umbrella* | Hold a crate overhead as a moving roof through a corridor of droppers |
| Twist | *Pull the Rug* | Yank the platform an enemy turret stands on into the void |
| Exam | Guardian | A Guardian that throws debris. Its weak point can only be hit by throwing the debris back |

Rooms combine Tool Use with older tools in later layers: grab a Charge Cell crate and throw it
into a socket; Hookshot onto a platform you threw.

Act 2 corrupts them: the Diff room has a third copy that lies, the note blocks play slightly wrong,
a Layer 1 room is stamped upside down with the door on the ceiling.

## 6. Combat room design rules

- Each arena has a shape idea: pit, pillars, ring, two-level, corridor. Cover matters because there is no dodge.
- Spawn markers are authored; the **wave composer** (plain code) fills them from a threat budget
  set by layer, Patience and party size. The Director can bias the mix but not the budget.
- Chest and pickup positions are authored markers. What is inside is rolled by code.
- **Hidden chests (CTM).** Most rooms, not only Treasure rooms, hide 0–1 vanilla chests off the obvious
  route: behind a waterfall, up a wall-kick ledge, under the floor. Exploring pays.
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

## 8. How rooms get built

Rooms are written with a small builder API in the mod's dev tools (fill, hollow box, pillar, palette
swap, socket, marker), baked to `.nbt` at build time, and checked by a validator (sockets aligned,
markers present, reset button reachable). Room, puzzle and encounter design is done at development time by Opus- and Fable-class agents
(never by the in-game models). Workflow: I write the room → `/killclaude room load <id>`
→ you play it → notes → I revise.
