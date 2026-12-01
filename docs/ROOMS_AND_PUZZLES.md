# Rooms and Puzzles (v0.4)

Rooms are authored in code, baked to structure files and playtested. A run shuffles **layers and
wings**; the rooms inside a wing keep their authored order (decided 2026-11-30).
Nothing a player has to solve is generated at runtime. The building style takes cues from CTM maps
([research/CTM_MAPS.md](research/CTM_MAPS.md)): vanilla blocks, hidden chests, signs, a landmark area per layer.

## 1. Room shapes and sockets (free-size, decided 2026-11-30)

- **The 24-block cell grid is gone.** A room is whatever size and footprint its idea needs: an
  L-shape, an octagon, a round chamber, a split-level, a tall dropper shaft.
- Rooms join at **door sockets**, 3 wide × 4 high, on a wall face. A wing is a chain, so every wing
  room has an `in` and an `out` socket. The last room also has a `return` socket for the shortcut
  back to the hall.
- **Connectors** are short corridors built from the layer kit (§8). They join one room's `out` to
  the next room's `in` and absorb differences in height and direction.
- Layout only has to stop rooms overlapping. Each wing leaves the hall in its own direction or at
  its own height, so that check is cheap.
- Each room has a metadata file:

```json
{
  "id": "wing/hookshot/02_gap_a",
  "wing": "hookshot",
  "slot": 2,
  "alt": "a",
  "layers": ["onboarding", "workshop", "gallery"],
  "type": "puzzle",
  "bounds": [31, 14, 22],
  "sockets": { "in": "W", "out": "N" },
  "requires": ["double_jump", "hookshot"],
  "teaches": [],
  "players": [1, 4],
  "difficulty": 2,
  "unlock": null,
  "markers": { "spawns": 6, "chest": 1, "hint_sign": 2 }
}
```

- `layers` lists the layer types this room may be skinned for (§2b).
- `slot` is its place in the wing; `alt` names an alternate room for the same slot.

## 2. Layer anatomy: a central hall and its wings (decided 2026-11-30)

Every layer is one **Central Hall** with **wings** leading off it. It is a Zelda dungeon and a CTM
hub at once: a big place you keep returning to, and branches that each end in an objective.

### 2a. The Central Hall

- One massive, bespoke area per layer type. It is the layer's identity (GAME_DESIGN §2.4 lists the types).
- **It doesn't have to be a room.** A plateau you can't leave because it's too high, a vertical
  shaft with wings at different heights, an open field, a flooded cavern. Height, void, water and
  cliffs do the bounding, not walls.
- **Zelda design language stays.** From the entry you can see the wing entrances and the Guardian's
  seal. Landmarks tell you where you are.
- A fall off the edge follows the pit rule (§6a): damage and a respawn on the nearest ledge.
- What it holds:

| In the hall | Notes |
|---|---|
| Entry | Safe. Claude greets you |
| Monument | Three wool slots, one per wing offered. Two wake the Guardian (GAME_DESIGN §2.3a) |
| Wing gates | Three, each with a party gate (§3a) |
| Guardian | Fought in the hall, or in a part of it that opens up |
| Shop | Spend Tokens; Claude may offer a deal here |
| Reroll Shrine | Gamble a gun (COMBAT §2.2a) |
| Big chest | The layer's movement upgrade. Opens with the first wool (COMBAT §2.5) |
| Secrets | Hidden chests, a Heart Piece, a bonus objective |

- **It changes as you return.** Each wool placed changes something: a shortcut opens, the water
  drops, the Pacer sends an ambush (AI doc §2). Coming back should never feel like backtracking.

### 2b. Wings

- A wing is a chain of **about four rooms** (3–5) on one idea, in authored order, following §4a:
  introduce, practise, twist, capstone.
- The **capstone** room holds the wing's wool. A return shortcut then opens back to the hall.
- **Three wings are offered** per layer and **two wools** wake the Guardian. The third is optional:
  more loot, more Patience.

**Wing kinds:**

| Kind | How common | What it is |
|---|---|---|
| **Puzzle** | Core | One puzzle family (§5) built up over the rooms |
| **Idea** | Core | Built around a tool or mechanic found in its first room (COMBAT §2.7) |
| **Combat** | Core | An arena shape and an enemy lesson that escalate; ends in an elite fight |
| **Parkour** | Core | The movement system: double jump, wall kick, leap, slam, moving platforms |
| **Novelty** | Rare | A classic Minecraft map idea with a twist from our movement or combat (below) |

- Core wings are nearly every wing, and they mix: a puzzle wing has a fight in it, a combat wing has
  a traversal beat. First rule of thumb: every wing has at least one fight and at least one room
  with no enemies.
- **Novelty wings.** At most one is offered per layer, at least two core wings are always offered,
  and none appear on Layer 1 while we prototype.

| Novelty wing | Twist |
|---|---|
| Dropper | Steer with Double Jump and Slam; shoot targets on the way down |
| Glider course | Rings to fly through, turrets to dodge |
| Ice boat race | Against the clock, or a ghost boat Claude drives |
| Mini golf | The ball is a Sable body. Hit it with a shove or a thrown crate; fewer strokes, better loot |

  Not on the list: spleef and TNT run. They don't fit.

**Sharing wings between layers.**
- A wing is written against mechanics and shapes, not blocks. The layer kit skins it (§8), so the
  same wing can appear on several layer types.
- Each room lists the layer types it allows (`layers`). Not every wing fits every layer.
- Each layer type also gets 1–2 wings of its own.
- Later, a slot can have 2–3 alternate rooms (`alt`) so a repeated wing isn't identical.

### 2c. Counts and content targets

| Per layer | Count |
|---|---|
| Central Hall | 1 |
| Wings offered / needed | 3 / 2 |
| Rooms per wing | About 4 |
| Rooms seen | 8–12, plus the hall |
| Guardian | 1, in the hall |
| Treasure and secret rooms | Side rooms off a wing room or the hall |
| Wildcard | 0–1 per run, as a side room (AI doc §6) |

| Stage | Content |
|---|---|
| Prototype | Onboarding only: its hall and 3 wings (12 rooms) |
| v1 | 3–4 layer types and the boss layer, about 10 wing types |
| Full | 7–8 layer types, about 14 wing types |

## 3. Layout generation

1. **Pick layer types.** Layer 1 is Onboarding. Layers 2–4 are random from the pool with no
   repeats. Layer 4 gets the hijack pass (§8). The boss layer is fixed.
2. **Pick three wings** for each layer when the party arrives:
   - code filters by `layers`, tools owned, party size and not-seen-last-run;
   - at least two core wings, at most one novelty wing;
   - on layers 1–3, at least one idea wing with a tool the party lacks;
   - the Director picks from the filtered list (AI doc §4). Without a model, a weighted random pick.
3. **Pick an alternate** for each slot where there are several.
4. **Place.** The hall goes at the origin. Each wing is assigned a hall gate and chained outward
   with connectors. Check for overlap.
5. **Validate, then stamp:**
   - every socket is joined;
   - nothing is required before it's taught in this run;
   - each wool and each return shortcut is reachable.

### 3a. The party gate

- The connector into a wing's first room is a **party gate**. It stays shut until every party
  member is standing in it. Ghosts count.
- While anyone is waiting, everyone sees **"Waiting for players 2/3"** on screen (action bar,
  translation key, no hard-coded text).
- When it opens and the party goes through, it shuts behind them. The party is together for the
  whole wing and comes back by the return shortcut.
- The Guardian's seal uses the same gate.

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
| Introduce | First room of the wing | You get the thing in a safe room that cannot be left without using it once. No enemies, no timer. |
| Practise | Next 1–2 rooms of the wing | The same idea with a little pressure or a second step. |
| Twist | A later room of the wing | The mechanic used in a way you did not expect (grapple an *enemy* to cross; reflect a shot onto a switch). |
| Exam | The wing's capstone room | Can't be finished without the wing's idea. Holds the wool. |
| Final | The layer's Guardian, in the hall | Draws on the wings the party finished (COMBAT §4). Always winnable without them. |
| Combine | Later layers | Wings may require older tools alongside their own, but only tools the party owns (§3). |

A wing *is* this table: its rooms are written in this order and never shuffled.

Rules that make this work with shuffled rooms:

- **Double Jump is universal — PROVISIONAL, pending playtest.** It is taught in the first two rooms
  of Layer 1 and any room may require it.
- **Movement upgrades gate like tools** (COMBAT §2.5). Slam, Wall Kick and Leap come from the big
  chest in the hall of layers 1–3, in random order. It opens with the first wool, so wings entered
  after that may require the upgrade (`"requires": ["slam"]`, `"wall_kick"`, `"leap"`). Before it,
  only shortcuts and secrets may use it. The hall around the big chest is the upgrade's Introduce
  step. The Glider is loot and never gates a wing.
  - Until this is playtested and confirmed, build only the M1 arena and a handful of Layer 1 rooms,
    and tag every room that depends on it with `"requires": ["double_jump"]` so they can be found and reworked.
  - Alternative on the table: Double Jump becomes a sixth Tool ("Spring Boots") that only some runs
    get, with its own set of traversal rooms.
- **Tools are found in wings, and the Director chooses which wings open** (decided 2026-11-30).
  - A tool sits in the first room of its idea wing. The party chooses whether to take that wing.
  - Claude no longer hands out a tool. He picks the three wings on offer from a code-filtered list
    (§3, AI doc §4), so he still shapes the layer.
  - This rides on the existing layer checkpoint call, so it costs no extra tokens.
- Each room's metadata lists `requires` (tools/mechanics) and `teaches`. Inside a wing the authored
  order handles teaching. The layout generator only offers wings whose outside requirements the
  party already has **in this run**.
- Projectile mechanics are taught the same way: a quiet room with one Spinner before any room mixes it with other enemies; one purple shot and a switch before reflection is ever needed under fire.
- The hijacked layer assumes what the party owns and stops teaching. That contrast is part of the tone shift.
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
| *Barge* | A raft on water. Push off walls to steer it through a flooded hall *(buoyancy verified in M1c: wood floats, research/SABLE.md §7a)* |
| *Rolling Release* (combat-pressure variant) | A corridor where boulders roll down at telegraphed intervals. Dodge into side alcoves |

**Tool Use wing (an idea wing; Zelda steps from §4a). More rooms are listed than a wing uses, so
they are its alternates.**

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
  set by layer, Patience and party size, and times the waves by how the party is doing. Claude can
  bias the mix but not the budget.
- Chest and pickup positions are authored markers. What is inside is rolled by the Pacer.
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

**Decided 2026-11-30. The full design is in [ROOM_KIT.md](ROOM_KIT.md); this section is the
summary.** The goal: rooms on a layer look like they belong together, and every room is still its
own thing.

Three layers of authoring:

1. **Layer kit** (one per layer type, written once):
   - weighted block mixes for walls, floors and ceilings;
   - wall bays a few blocks wide: pilaster, alcove, window, pipe run, buttress;
   - trims, floor patterns, ceiling types, door frames, light fixtures, prop clusters;
   - connector corridors.
2. **Shell generator.** A room declares a footprint and a height profile. The generator skins it
   from the kit with a seeded rhythm (bay spacing, symmetry around doors), so shapes can be
   interesting without every wall being hand-placed.
3. **Bespoke pass.** Every room is still its own code file: the puzzle, the set piece, overrides to
   the shell ("this wall is one big window onto the void"). **Rule: each room has one thing that
   exists nowhere else.** Puzzles are complex enough that this pass is never optional.

Also:
- **Central halls are fully bespoke**, built with kit pieces so they match their wings.
- **Shared wings** work because of this split: the room file says what the room is, the kit says
  what it's made of (§2b).
- **Re-skin.** A shared room is baked once per layer type it allows, and every skin has identical
  collision, so a room plays the same everywhere (ROOM_KIT §5).
- **Wings are sealed.** A wing room has no outside and is placed out of the hall's sight. Windows
  and vista connectors show faked views (ROOM_KIT §7).
- **Markers** (spawns, chests, signs, physics bodies, joints and paths) are stored in the room's
  metadata, not as blocks (ROOM_KIT §4c).
- **Physics is first-class.** Anything that moves is a Sable body, built from ready physics pieces
  (seesaw, platform, swing, loose cover). Every wing has at least one tool-free physics room and
  every hall has a physics set piece (ROOM_KIT §5a).
- **The party gate** may be a walk-through chamber or a lift, chosen by the kit. Onboarding uses a
  lift down into the plateau (ROOM_KIT §7d).
- **The hijack pass** is a kit-level transform over an ordinary layer, run at bake time: sculk and
  blackstone bleeding in. A room stamped wrong is a layout step (ROOM_KIT §8).
- **Bake.** Rooms are baked to `.nbt` at build time with their metadata, a top-down map PNG and
  review renders, then checked by a validator (sockets, markers, reachability, kit rules, physics
  budget) (ROOM_KIT §9).
- **Review loop.** An agent reads the report and the pictures and fixes what is wrong → a second
  agent reviews → `/killclaude room load <id>` → you play it → notes → revise.
- **Patches.** `/killclaude room patch save` stores a block tweak you made in-game. Patches are an
  inbox: they get folded into code (ROOM_KIT §10).

Room, puzzle and encounter design is done at development time by coding agents (never by the
in-game models). The kit is a plain command-line harness, so any capable agent can write and
review rooms: Claude, or Gemini through Antigravity (ROOM_KIT §11).
