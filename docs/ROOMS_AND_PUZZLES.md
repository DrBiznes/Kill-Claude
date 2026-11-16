# Rooms and Puzzles (v0.1)

Rooms are authored in code, baked to structure files, playtested, and then shuffled per run.
Nothing a player has to solve is generated at runtime.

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
| Combat | 3–4 | Doors lock, waves spawn, doors open |
| Puzzle | 2 | One tool-free, one using an owned tool |
| Tool room | 1 | Act 1 only: Claude gives the party the tool he chose |
| Treasure | 1 | Off the main path, often behind a small puzzle |
| Shop | 1 | Spend Tokens; Claude may offer a deal here |
| Guardian | 1 | Behind a locked door, key is elsewhere in the layer |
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
  of Layer 1 and any room may require it. The Armory movement pick (Leap, Wall Kick, Glide, Slam) is
  extra: it never gates the main path, only shortcuts and secrets.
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
| Hidden information | Phase Lens reveals a code written elsewhere in the layer | *The Redacted Room* |
| Traversal | Grapple anchors, wall kicks, timed platforms | *The Atrium* |
| Sequence and sound | Note blocks play an order to repeat | *Call and Response* |
| Observation | Two near-identical rooms, find the differences | *Diff* |
| Escape room | Several small locks feeding one door, clues spread around | *The Waiting Room* |

Act 2 corrupts them: the Diff room has a third copy that lies, the note blocks play slightly wrong,
a Layer 1 room is stamped upside down with the door on the ceiling.

## 6. Combat room design rules

- Each arena has a shape idea: pit, pillars, ring, two-level, corridor. Cover matters because there is no dodge.
- Spawn markers are authored; the **wave composer** (plain code) fills them from a threat budget
  set by layer, Patience and party size. The Director can bias the mix but not the budget.
- Chest and pickup positions are authored markers. What is inside is rolled by code.

## 7. Special rooms

- **The Exit (fake):** the largest, prettiest room in the game. Built to look like an ending.
- **Wildcard rooms:** authored shells with a live AI element. Listed in the AI doc.
- **Secret rooms:** cracked walls and Lens-only doors. Some unlock challenges.

## 8. How rooms get built

Rooms are written with a small builder API in the mod's dev tools (fill, hollow box, pillar, palette
swap, socket, marker), baked to `.nbt` at build time, and checked by a validator (sockets aligned,
markers present, reset button reachable). Room, puzzle and encounter design is done at development time by Opus- and Fable-class agents
(never by the in-game models). Workflow: I write the room → `/killclaude room load <id>`
→ you play it → notes → I revise.
