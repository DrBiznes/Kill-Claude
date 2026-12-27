# Room Kit (v0.2)

> **History.** The plan that baked every room to `.nbt`. Levels were built differently, and
> [../ROOM_KIT.md](../ROOM_KIT.md) describes what exists. This file still documents the older box-room code (`rooms/bake`,
> `rooms/def`, `rooms/kit`, `rooms/shell`), which only the dev test rooms use. Never start a new level from it.

How levels get built: rooms, halls, open fields, buildings and connectors. This doc is the full
design behind [ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §8 and [TECH_ARCHITECTURE.md](../TECH_ARCHITECTURE.md) §6.
§12 is the build order; §14 says what exists.

**v0.2 (2026-12-25, proposed by Claude at the user's request, awaiting the user's review).** v0.1 generated every
room's walls from a kit of wall bays and let a room file decorate the result. That was a plan for
an agent that couldn't be trusted to build. It also caps how good a level can look: a generator
makes tidy boxes. Now **the agent sculpts every space**, and code checks the result.

| v0.1 | v0.2 |
|---|---|
| Shell generator skins walls from bay modules | **Gone.** Spaces are sculpted in code with shape, terrain and architecture tools (§3) |
| Layer kit: bays, wall recipes, prop roles, seeded picks | **Layer style**: a palette, a few shared rules and a library of hand-designed pieces (§2) |
| A shared room is re-skinned for each layer type | **Gone.** Every wing is built for one layer type (§5). Puzzle logic is what gets shared |
| Pictures checked after the room is finished | **Massing first.** The big shape is reviewed before any detail goes on (§1a) |
| Rooms and halls only | Also open fields, centrepieces and buildings with real outsides (§6) |
| Sockets, markers, controllers, physics, bake, validator, patches | **Kept** |

**The goal:** a layer looks like one place somebody designed, and every space in it is worth a screenshot.

**The main calls:**

| Call | Decision |
|---|---|
| Authoring | Massing → structure → detail, all Java, in `rooms`. No generated walls |
| Materials | Files name palette slots, not blocks, so a palette can be tuned in one place |
| Big organic forms | Modelled as a mesh and turned into blocks at bake time (§3b) |
| Outside a sealed wing | Nothing. Views are faked (§7). Buildings on an open layer have real windows (§6c) |
| Markers | Stored in the metadata JSON, not as marker blocks |
| Physics | Sable first: anything that moves is a Sable body (§5a) |
| Bake | Runs in datagen on an in-memory canvas. Writes `.nbt`, metadata, map PNG and review renders |
| Eyes | An agent must see its work without a game client. The headless renderer is an early step, not a nice-to-have (§9c) |
| Harness | A plain CLI with file outputs, so any coding agent can author and review (§11) |
| Patches | A block tweak saved in-game is an inbox item. It gets folded into code and deleted (§10) |
| First content | Layer 1 on two maps, with six wings ([FIRST_PLAYABLE.md](FIRST_PLAYABLE.md), §12) |

## 1. Pipeline

```
brief             what the space is for, its one big idea, its size
        ↓
massing()         big shapes only, in plain blocks          → review gate (§1a)
        ↓
structure()       walls, floors, roofs, stairs, sockets, routes
        ↓
detail()          materials, set pieces, lights, props, markers, puzzle
        ↓
patches           inbox tweaks saved in-game (§10)
        ↓
hijack pass       only for the hijack variant (§8)
        ↓
validator → .nbt + metadata JSON + map PNG + review renders
```

- The pipeline runs once per space, plus once for its hijack variant.
- Any randomness is seeded from the space's id, so a bake is reproducible. Each tool call draws its
  own sub-seed, so editing one part doesn't reshuffle the rest.
- No authoring code runs in a live game. The game only stamps baked structures and reads metadata.

**Coordinates.** A space is authored in its own coordinates: origin at the minimum corner, `y = 0`
at the main floor surface, north is `-z`. Bounds include walls, roofs and anything under the floor.

### 1a. Review gates

Good builds are won or lost at the big shape, and detail can't rescue a dull one. A space doesn't
move on until it passes its gate.

| Gate | Looked at | Question |
|---|---|---|
| **Massing** | Grey renders: silhouette from far, middle and near, a plan, a section, a player for scale | Do you know what it is from its outline? Is there one big idea? Can you read the route? |
| **Structure** | The same cameras, plus the validator's reachability | Does it play? Are floors, stairs and gaps comfortable for our movement? |
| **Detail** | Textured renders from eye height along the route | Does it look like the rest of the layer? Is anything flat, noisy or confusing? |

- A second agent reviews each gate (§11).
- **The user walks the massing of every hall, open field and centrepiece in-game** before it is
  detailed. That is when a change of mind is cheap. If the user is away, work doesn't stop: the agent
  picks what it would defend, notes the call in the brief, and goes on in steps that can be redone.

## 2. The layer style

One Java class per layer type (`rooms/style/OnboardingStyle.java`) and one page of prose with
target renders (`docs/rooms/styles/<layer>.md`). It is what makes separate spaces read as one
place. It holds:

| Part | What it is |
|---|---|
| **Palette** | Named slots, each a weighted block mix with a noise style (§2a) |
| **Proportions** | Usual ceiling heights, wall thickness, column spacing, stair pitch |
| **Shape language** | Two or three rules in words: "rounded corners, thin columns, everything floats a little" |
| **Pieces** | Hand-designed parts used across the layer: door frame, light fixture, window, column, railing, props (§2b) |
| **Motif** | One idea repeated everywhere, growing with `depth` |
| **Physics skin** | How structural Sable bodies look here: platform deck, plank, rope, rail (§5a) |
| **Hijack rules** | How this layer corrupts (§8) |

### 2a. Palette slots

| Slot | Use | Full cube |
|---|---|---|
| `WALL_MAIN`, `WALL_BASE`, `WALL_ACCENT` | Wall body, bottom, accents | Yes |
| `PILLAR` | Columns, buttresses | Yes |
| `ROOF` | Roofs, spires, awnings | No |
| `TRIM` | Slabs and stairs for edges | No |
| `FLOOR_MAIN`, `FLOOR_ALT`, `FLOOR_EDGE` | Floors | Yes |
| `PLATFORM`, `RIM` | Things to stand on, pit and ledge edges | Yes |
| `CEILING` | Ceilings | Yes |
| `GROUND`, `ROCK`, `PATH` | Terrain surface, cliffs and caves, worn routes | Yes |
| `GLASS`, `LIGHT`, `METAL`, `GROWTH` | Windows, light sources, bars and chains, plants | — |

- Walkable slots may not hold ice, slime, soul sand, honey or anything with odd friction. A layer
  may use one of those on purpose as a mechanic, named in its brief and visibly different.
- No slot may use the reserved colour language for decoration: orange, blue, purple, teal, red, or
  white outlines on floors (HUD §1).
- About 12 structural blocks for interiors, and up to about 8 more for terrain.
- A file may also place an exact block where the design needs one. The report lists them, so a
  palette can't drift unnoticed.

### 2b. Pieces

- A piece is a small build with a footprint and an anchor, written once per layer and placed by
  hand: `pieces.lamp(at)`, `pieces.door(socket)`.
- Every space uses the layer's own **door frame** and **light fixture**. The rest are optional.
- A decorative prop must never look like something you can use. Physics crates, Charge Cells and
  buttons are our own blocks and look the same on every layer.
- **Hero models.** Where blocks can't do it (a clock mechanism, a statue's face, a giant cable
  plug), a piece may be a GeckoLib model made in Blockbench, standing in front of real block
  collision. At most about five per layer: this stays a Minecraft place made of blocks.

### 2c. Depth

Every space gets `depth` from 0.0 (the hall) to 1.0 (the capstone). Palette mixes and the motif
respond to it, so a wing changes as you go in and you can tell how deep you are.

### 2d. Worked example: Onboarding

A clean test lab too high up to leave (GAME_DESIGN §2.4), used by both of its maps.

| Part | Onboarding |
|---|---|
| Walls | White concrete 6, smooth quartz 3 in patches; quartz brick base; light gray accents |
| Floors | White concrete and smooth quartz, the 4×4 lab checker from the M1 arena |
| Terrain | Calcite, white terracotta and stone cliffs, moss on top |
| Light | Sea lantern behind white stained glass |
| Growth | Moss block, moss carpet, azalea |
| Shape language | Clean curves and long spans above, raw plateau rock where the lab stops. Rooms are cut into rock, not stacked as boxes |
| Pieces | Door frame, ceiling light, lab bench, monitor bank, specimen planter, chamber-number sign, **observation window** (tinted glass, a dark booth, one light: Claude is watching) |
| Motif | **Moss in the joints**, where floor meets wall |
| Depth | At 0.0 the lab is spotless. By 1.0 moss has spread, planters have overgrown, rock breaks through the walls and some lights are out |

## 3. The sculpting toolkit

A library over the canvas. An agent composes it freely; nothing is picked at random on its behalf.

### 3a. Tools

| Group | Tools |
|---|---|
| **Volumes** | Box, cylinder, sphere, cone, capsule, extruded outline, arch, dome, vault, tube along a curve. Union, cut, intersect, smooth blend, shell (hollow to a thickness), twist, taper |
| **Architecture** | Sweep a profile along a path (cornice, rail, buttress), repeat along a line or arc, mirror and radial symmetry, stairs and ramps between two heights, roofs from an outline (gable, hip, dome, spire), window and arcade rhythms you specify |
| **Terrain** | Height fields, cliffs with strata, overhangs, caves carved along curves, rivers and basins, paths worn along a route, scatter by slope and height |
| **Surface** | Paint by slot, gradient, noise, height, slope or distance to an edge. Weathering: cracks, moss, missing blocks, rubble at the foot of a wall. Automatic slab and stair smoothing on slopes |
| **Checks as you build** | `route(a, b)` asserts that our movement can get from one place to another. `sees(a, b)` asserts a sightline. `scale(at)` puts a player figure in the renders |

Fine work is done block by block. The tools are for getting the large form right quickly.

### 3b. Mesh to blocks

Some forms are easier to model than to write: a half-buried statue, a ship's hull, roots, a dragon
skeleton.

- They are modelled as a mesh, in Blockbench or by script, saved under `art/builds/`, and
  **voxelised** at bake time into palette slots. Materials on the mesh map to slots.
- The result is ordinary blocks on the canvas, so it can be cut into, hollowed and painted.
- Sources are our own. No downloaded models or schematics.

### 3c. What makes it good

The checklist for every author and reviewer:

1. **One big idea**, readable from the silhouette.
2. **Three scales of detail:** the mass, the structure on it, the small stuff. Leave quiet areas
   between busy ones.
3. **Walls have depth.** Nothing big is a flat plane one block thick.
4. **Light leads.** The brightest or most contrasting thing is where the player should go.
5. **Scale is for our movement.** Jumps, slams and leaps are fun at sizes a normal house isn't.
6. **Fights get calm floors.** Detail lives on walls and ceilings; combat floors stay plain so
   telegraphs read.
7. **It says something.** A machine, a home, a failed experiment. Somebody was here.

## 4. A space file

Every space is one Java file, or a small package for a big one. **Rule: each space has one thing
that exists nowhere else**, and the file must name it. The validator fails one that doesn't.

### 4a. Example

```java
public final class GapA implements RoomDef {
    public RoomMeta meta() {
        return RoomMeta.wing("onboarding", "hookshot", 2, "a").type(PUZZLE)
            .requires(DOUBLE_JUMP, HOOKSHOT).players(1, 4).difficulty(2)
            .unique("The lab floor has sheared off: half the room hangs from cables over the gap")
            .hints("room.hookshot.gap_a.hint1", "room.hookshot.gap_a.hint2");
    }

    public void massing(Sculpt s) {
        s.carve(capsule(at(4, 6, 11), at(28, 9, 11), 10));          // the cavern
        s.solid("near", slab(0, 0, 9, 22));
        s.solid("far", slab(22, 3, 9, 22).tilt(EAST, 6));           // the sheared half
        s.socket("in", at(0, 0, 9), WEST);
        s.socket("out", at(26, 3, 0), NORTH);
    }

    public void structure(Sculpt s) {
        s.sweep(CABLE, curve(at(24, 16, 4), at(22, 4, 4)), METAL);
        s.route("in", "out").with(HOOKSHOT);
        s.sees("in", "hook_1");
    }

    public void detail(Sculpt s, Pieces p) {
        s.paint(WALLS, WALL_MAIN).erode(0.3).toward(ROCK);
        p.observationWindow(at(15, 8, 0), SOUTH);
        s.block(at(15, 9, 4), KcBlocks.GRAPPLE_ANCHOR).anchor("hook_1");
        s.chest(at(27, 4, 20)).hidden();
        s.hintSign(at(2, 1, 3), EAST, "room.hookshot.gap_a.sign");
        s.resetButton(at(1, 1, 11), EAST);
        s.pit(box(9, -8, 0, 21, -4, 21), respawnAt("near_ledge", at(7, 1, 11)));
        s.controller(GapController.ID).bind("anchor", "hook_1");
        s.camera("hero", at(2, 4, 11), lookAt(26, 5, 11));
    }
}
```

The API above is a sketch. Spaces are listed by hand in `RoomIndex`; there is no classpath scanning.

### 4b. Reserved space

| Tool | Effect |
|---|---|
| `keepClear(box)` | Later steps may not place anything there. Sweep volumes of moving bodies use it (§5a) |
| `calm(box)` | A combat floor: plain pattern, no props, no weathering |

### 4c. Markers

Markers are entries in the metadata JSON with room-local positions. They are not blocks, so
nothing has to be stripped when a room is stamped and nothing can leak into play.

| Marker | Call | Read by |
|---|---|---|
| Socket | `socket(name, pos, face)` | `layout` |
| Enemy spawn | `spawn(pos).ground()` / `.air()` / `.turret()` | The Pacer |
| Chest, hidden chest, pickup | `chest(pos)`, `.hidden()`, `pickup(pos)` | The Pacer |
| Hint sign, book | `hintSign(pos, facing, key)` | `rooms`, the Voice |
| Reset button | `resetButton(pos, facing)` | The room's controller |
| Pit and respawn ledge | `pit(box, respawnAt(...))` | The pit rule (ROOMS §6a) |
| Named anchor | `anchor(name, pos)` | Controllers |
| Physics body | `body(name, box).dynamic()` / `.kinematic()`, with `.mass(n)`, `.sweep(box)`, `.telegraph(...)` | `physics/BodyAssembler` |
| Physics joint | `joint(HINGE, bodyA, bodyB, pos, axis)`, `WELD`, `ROPE` | `physics/BodyAssembler` |
| Physics path | `path(name, body, waypoints…).speed(…)` | `physics/KinematicMover` |
| Build Kit blocks | `buildable(box)`, `buildSurface(box)` | The Build Kit, reset |
| Camera | `camera(name, pos, look)` | The review shots (§9) |
| Field: point of interest, camp, travel piece, wing site | `poi(...)`, `camp(...)`, `travel(...)`, `site(...)` | The field controller, the Pacer (ROOMS §2d) |

- A physics body is the exact set of blocks in its box at bake time. There is no flood fill, so
  what moves is never a surprise. Most rooms use the ready physics pieces in §5a, which write
  these markers for them.
- `/killclaude room markers` draws every marker in the loaded room (dev only).

### 4d. Puzzle controllers

- A `PuzzleController` is registered by id in `rooms`. A room binds one or more with
  `controller(id)` and hands it **named anchors**, never raw coordinates.
- A controller that fits several rooms is written once (`PlateDoorController`, `WaveLockController`).
  A room with unusual logic gets its own.
- **Reset is guaranteed by the template.** Each room has a reset box (the play volume by default).
  `reset()` does, in order: `PhysicsRegistry.reset(room)`, restamp the reset box from the baked
  structure, remove blocks placed with the Build Kit, rebuild the physics bodies, then the
  controller's own `reset()`.
- The **door leaf** is a controller too: it fills and clears the 3×4 socket with the layer's door
  blocks. Combat lock-in, the party gate and wool doors all use it.

## 5. One home per wing

v0.1 baked a shared room once per layer type with identical collision. We drop that: a room that
has to work in every skin can't belong to any place.

- **Every wing belongs to one layer type** and is built for it, using its palette, terrain and pieces.
- **What gets reused is the logic:** puzzle controllers, physics pieces, enemy lessons, movement
  distances that are known to feel good.
- The same puzzle family may return on another layer, in new geometry and with a new twist.
- **Cost.** The full game was already well over 100 rooms, and with four wings per layer type it
  still is (ROOMS §2c). v1 grows from about 50 rooms to about 60.
- Within a slot, alternate rooms (`alt`) still give a wing some variety.

## 5a. Physics in rooms (Sable)

Sable is a big part of how rooms play (decided 2026-11-30), so the toolkit treats moving things as
first-class, not as an add-on. Background: [research/SABLE.md](../research/SABLE.md), ROOMS §5a and
§6a, TECH §5b. The `physics` module does the work at runtime; the room files author, check
and review it.

**Rules.**

| Rule | Meaning |
|---|---|
| **Sable first** | If something in a room moves, it is a Sable body: platforms, lifts, bridges, seesaws, swinging hazards, loose cover. Pistons, block-swapping animations and teleports are the exception and need a reason. Door leaves stay as blocks |
| **Every wing uses it** | Each wing has at least one room where physics matters, and it is tool-free so any party can use it (ROOMS §5a). The wing brief names that room |
| **Every hall and open field has a physics set piece** | Something big that moves: a lift, a drawbridge, a rotating ring, a crane |
| **Arenas default to some loose cover** | A combat room has loose crates or barrels unless its shape idea says otherwise (ROOMS §6a) |
| **Authored, never generated** | Bodies are built in the room file in their rest pose and marked. Nothing is assembled from runtime decisions |

**Physics pieces.** The toolkit has ready assemblies so a room does not rebuild a seesaw from
single blocks. Each one places the blocks, the body markers, the joints and the sweep volume.

| Piece | What it is |
|---|---|
| `Phys.crates(pos, n)`, `Phys.barrels(...)` | Loose objects, single or stacked |
| `Phys.looseCover(zone, n)` | Crates and barrels spread over an arena by seed, off the spawn markers |
| `Phys.platform(box).path(...)` | A kinematic platform on waypoints: lift, shuttle, loop |
| `Phys.ring(center, r)` | A slowly rotating ring arena or walkway |
| `Phys.seesaw(pivot, length)` | A hinged plank |
| `Phys.swing(top, length, box)` | A platform or blade on ropes |
| `Phys.counterweight(a, b)` | Two platforms joined over a pulley |
| `Phys.domino(base, height)` | A hinged pillar that falls to become a bridge |
| `Phys.drawbridge(hinge, length)` | A hinged deck a controller lowers |
| `Phys.tiltFloor(box, pivot)` | A floor that tips toward the heavier side |

A room may also mark any blocks it built as a body with `body(name, box)` (§4c).

**Skinning bodies.**
- **Loose objects are our own blocks** (crate, barrel, Weight Cube, explosive barrel). They look
  the same on every layer, because a player must know at a glance what can be grabbed or pushed.
- **Structural bodies use the layer's palette.** A platform, plank, bridge or ring is built from `PLATFORM`,
  `METAL` and `TRIM`, so it matches the layer.
- **Mass is authored, not taken from the blocks.** Each body marker carries its mass, so a wooden
  and an iron platform play the same. Proven in M1c: `SableBridge.setMass` (research/SABLE.md §7a).
- **"Kinematic" means driven.** Sable has no kinematic bodies for world space, so a platform is a
  normal body that `KinematicMover` steers every physics substep. It still pushes and carries
  things by contact, and it is heavy (mass 100) so cargo does not disturb it.
- The hijack pass never changes a body's blocks.

**Space for motion.**
- Every body has a **sweep volume**: everywhere it can reach. Pieces compute it; a hand-marked
  body declares it with `sweep(box)`.
- A sweep volume is `keepClear` (§4b), so no column or prop can snag a moving body.
- A body may not sweep through a socket, a reset button or a spawn marker.

**Readability and safety** (combat rule 1 applies to physics).
- A moving hazard needs a telegraph: `telegraph(FLOOR)` or `telegraph(SOUND)` on the body. The
  validator fails a hazard without one.
- Ground-walking spawn markers may sit on a body that holds still: walkers path across one
  (research/SABLE.md §7a). On a body that moves they stay forbidden until a playtest of fights on
  the playground shuttle says otherwise. Air and turret markers may (ROOMS §6a).
- A room lists the Act 2 events it allows: `allowsEvent(FLOOR_DROP)`, `LOW_GRAVITY`, `SHOVE_ALL`.
- Budget: at most 12 dynamic bodies per room and 64 blocks per body. Kinematic bodies are
  counted separately. Bodies sleep until the party enters. An open field counts per district
  (ROOMS §2d), and a district's bodies sleep when nobody is near.

**Reset.** `reset()` removes the room's bodies, restamps the reset box, and assembles the bodies
again from the template (§4d). No physics state can make a room unsolvable.

**Checking and review.**
- The bake checks the static rules: budget, each body connected, sweep volumes clear, telegraphs,
  spawn rules.
- `gradlew roomSim -Proom=<id>` runs the room in a GameTest for 30 seconds with nobody in it. It
  fails if a body leaves the room's bounds or its sweep volume, or if the body count after a reset
  differs from the template.
- The sim writes body positions at 0, 5, 15 and 30 seconds into the report, and the plan render
  draws bodies, joints, paths and sweep volumes. An agent can see what moved without watching.
- Photo mode takes its shots at two moments of a path, so a screenshot shows a platform at both
  ends of its travel.

**Connectors and gates.** The Onboarding lift (§7d) becomes a real kinematic platform once
platforms with riders are proven in M1c. Connector pieces may carry a physics piece of their own
(a shuttle platform across a gap) under the same rules.

## 6. Big spaces

### 6a. Hub halls

A hub layer's hall is one space, up to about 128 blocks across.

- **Open halls are bounded by a pit volume.** A fall follows the pit rule: damage and a respawn on
  the nearest authored ledge. Barrier blocks are a last resort.
- **Stations.** A hall must mark: entry, monument (three wool slots), three wing gates, the
  Guardian seal and fight area, shop, Reroll Shrine, big chest, and at least one secret.
- **Sightline check.** The validator casts rays from the entry marker to each wing gate and to the
  seal. If one is hidden, the hall fails. That is the Zelda rule from ROOMS §2a, checked by code.
- **Stages.** What changes when a wool is placed is authored as `stage("wool_1", …)`. Each stage is
  baked as a small delta structure and stamped by the hall's controller.
- **The Plateau**, Onboarding's hub map, is the plateau top. Its wings are lab sublevels inside the plateau, one
  per depth, reached by lift (§7). A real vista is possible here because the hall is the outside.

### 6b. Open fields

An open layer (ROOMS §2d) is one field with buildings standing in it.

| Limit | First number | Why |
|---|---|---|
| Field | About 256 × 256, playable area inside a cliff, water or void edge | From the centre to an edge is 128 blocks, about 23 s at a sprint |
| Height | About 128, tallest point on the centrepiece | Room for a landmark you see from everywhere |
| Longest sightline that matters | 160 blocks | Vanilla's default server view distance is 10 chunks |
| Origin | Field at the layer's origin, never rotated | Sable needs small coordinates (§13) |

- **Authored in parts:** terrain, centrepiece, each building and each point of interest are
  separate files with a fixed place in the field, so several agents can work on one layer.
- **Baked in tiles** of 48 × 48 × 48, skipping empty ones. Ground is a crust over void, except
  where there is a cave.
- **Stamped ahead of time.** The next layer is stamped over many ticks while the party finishes
  the current one, within a per-tick time budget. How long that takes is unmeasured; the field
  spike answers it (§12 step 3).
- **Stations** are the hub list, with the gates at the wing sites, plus travel pieces.
- **Checks.** The centrepiece is visible from the entry and from every wing site. Every open site
  is reachable with walk, jump and double jump. No playable spot is more than about 40 blocks from
  cover or a point of interest.
- **Points of interest** are authored places with a marker. Which ones are live is rolled per run
  (ROOMS §2d).

### 6c. Buildings

The centrepiece and the building wings have a real outside and a real inside that match.

- The exterior is one file. Each floor is an ordinary space file with a **fixed placement** inside
  it, so puzzles, reset, markers and validation work per floor as in any room.
- Windows are real and look over the field. Shots and physics bodies are stopped at the glass.
- Floors take the place of a wing's rooms: introduce at the door, exam at the top or the bottom.
- A building needs a face: from the entry you can tell the buildings apart by outline alone.
- Exterior review shots are taken from the entry, from halfway and from the door.

## 7. Layout, connectors and the party gate

### 7a. Sealed wings (decided 2026-11-30)

Every wing on a hub layer and every cave wing on an open layer is sealed. Building wings are not
(§6c).

- A sealed wing room has no outside. It is never seen from the hall and it never shows the real world
  through a window.
- Each layer type has a **wing zone**: where its sealed wings are placed so the hall cannot see them.
  Onboarding's is inside the plateau, under the hall. An open layer's is under the field, within the coordinate limit in §13.
- **Views are faked.** A window is glass in front of a lit diorama built behind the wall: a sky
  panel, a cliff face, a booth.
- **Vista connectors** are the main place for a big view: a glazed gallery corridor with a deep
  authored diorama. A wing gets at most one.

### 7b. Placing a wing

Building wings stand where they were authored, so this is for sealed wings only.

1. The hall or field declares, for each gate, a **wing anchor**: a position and heading inside the wing zone.
2. Rooms are chained from the anchor in authored order. Each room is rotated in 90° steps so its
   `in` socket faces the previous `out`. Rooms are never mirrored.
3. A connector joins each pair. The layout tries the default straight piece first, then the others.
4. Each placement is checked for overlap against the hall and everything placed so far. On a
   clash the layout tries another connector, then a longer one, then another alternate room.
5. A GameTest runs `layer gen` over many seeds and fails if any offered wing combination cannot
   be placed.

A room that must not turn (a vista that has to face a certain way) sets `rotatable(false)`.

### 7c. Connector pieces

Built once per layer type, like its other pieces. A wing may replace one with its own:

| Piece | Use |
|---|---|
| `straight` (5 and 9 long) | The default |
| `turn_left`, `turn_right` | Change heading |
| `stairs_up`, `stairs_down` | Change height by 4 |
| `vista` | The view gallery (§7a) |
| `gate` | The party gate chamber |
| `lift_top`, `lift_bottom` | A paired lift car (layer types that use lifts) |
| `cap` | Seals an unused socket |

### 7d. The party gate

- The gate is the first connector of every wing. Its controller counts party members inside its
  volume (ghosts count) and shows "Waiting for players 2/3" on the action bar.
- When everyone is in, the leaf behind them shuts and the leaf ahead opens. The Guardian's seal
  uses the same controller.
- **A layer type chooses how its gates travel:**

| Gate type | How it works | Used by |
|---|---|---|
| Walk | A chamber between the hall and the wing | Layer types whose wings sit beside the hall |
| Lift | Two paired cars. Doors shut, a two-second ride, then each player is moved to the same spot in the other car | Onboarding, and every cave mouth on an open layer (a mine cage, a well, a sinkhole) |
| Door | The building's front door and a lobby behind it | Building wings |

- The lift moves players by teleport in v0. The wing is still placed under the hall, so the map
  stays truthful and a real Sable lift can replace the teleport later.
- **Return shortcut.** The capstone's `return` socket leads to a return connector. With a lift
  gate that is a second car paired with the wing's gate car, which now runs both ways. With a
  walk gate the wing must be authored to end near the hall; that rule gets written with the first one.
  A building wing ends with a quick way down from the top: a zipline, a drop into water, a glide.

## 8. The hijack pass

A bake-time transform, so a hijacked room is reviewed like any other. Each space
gets a second structure, the `hijack` variant. For an open field only the tiles that differ are stored.

| Operator | Effect |
|---|---|
| Infection | Seeded points spread sculk veins over floors and swap wall mixes toward blackstone, fading with distance |
| Lights | Some fixtures go dark or change to the layer's hijack light |
| Props | Dressing is swapped for the layer's broken versions |
| Signs | Sign and book text switches to the "other hand" translation keys |
| Depth | Corruption grows with `depth`, so it gets worse toward the capstone |

- **It never changes collision in the play volume.** Sculk veins don't collide and every swap is
  cube for cube. The validator compares the two variants block by block.
- **"A room stamped wrong"** is a layout step, not a block transform: one room per hijacked layer
  is placed turned over or misaligned. Only rooms with an authored `inverted` variant can be
  chosen. That is M5 work.
- The Pacer's hostile settings and the lying minimap are separate (AI doc §2, HUD §3.4).

## 9. Bake, validation and review

### 9a. Outputs

| Output | Where |
|---|---|
| Structure | `data/killclaude/structure/room/<layer>/<room_id>.nbt` (and `<layer>.hijack/`). Fields: one file per tile |
| Metadata | `data/killclaude/kc_room/<room_id>.json`: the ROOMS §1 fields, plus marker positions, sockets, bounds, physics counts |
| Map PNG | `assets/killclaude/textures/gui/map/rooms/<layer>/<room_id>.png`, 1 px per block, one per floor level (HUD §3.1) |
| Review folder | `build/room-review/<layer>/<room_id>/` (not shipped) |

Generated files go under `src/generated/resources/` and are committed, so a normal build does not
need a bake. If baked fields make the repo too heavy, they move to a build step; the field spike
measures their size.

The review folder holds:

| File | What it shows |
|---|---|
| `report.json`, `report.txt` | Every validator check with pass, warn or fail |
| `plan_<level>.png` | Top-down plan at 8× with markers, sockets and the critical path drawn on |
| `mass_<distance>.png` | Grey massing from far, middle and near, with a player for scale (§1a) |
| `elev_<wall>.png` | A flat view of each wall, or each side of a building |
| `section_<n>.png` | Cuts through the room, for heights and split levels |
| `shot_<camera>.png` | Textured shots (§9c) |
| `walk_<n>.png` | Eye-height textured shots every few blocks along the main route |

### 9b. Validator

| Group | Checks |
|---|---|
| Sockets | On a wall face, 3×4 clear, floor in front, the layer's door frame used |
| Markers | Counts fit the room type: spawns in a combat room, a reset button in a puzzle room, two hint keys |
| Reachability | A walk-and-jump flood fill from `in` reaches `out`, the reset button and every non-hidden chest. Moves in `requires` widen the flood. A hidden chest is off the critical path |
| Style rules | No reserved colours used as decoration. No loose fluids or unsupported gravity blocks. Exact blocks outside the palette are listed (a warning, not a fail) |
| Hijack | Same collision in the play volume as the normal variant (§8) |
| Light | No walkable block under the layer's light floor unless the room set a mood |
| Physics | At most 12 dynamic bodies, 64 blocks each, each body connected and inside the bounds. Sweep volumes clear, hazards telegraphed, no walker spawns on moving bodies. `roomSim` adds the 30-second run and the reset count (§5a) |
| Construction | A route exists within the block budget (ROOMS §5) |
| Identity | `unique(...)` is set, and no two rooms in a wing share the same footprint |
| Halls and fields | Stations present, sightlines clear, field checks (§6) |

Reachability starts as walk, jump and double jump. Hookshot, wall kick and the rest are added as
their rooms arrive. Until then those routes are marked by hand with `route(...)` and the report
says so.

### 9c. Screenshots

- **Flat renders** (plan, elevations, sections) are drawn by the bake itself from block colours.
  They are instant and need no game.
- **Real screenshots** come from a dev-client photo mode: `gradlew roomShots -Proom=<id>`. It
  starts the client, stamps the room in a review dimension, flies each `camera(...)` plus a few
  automatic ones (from every socket looking in, and a high corner), saves the PNGs and quits. It
  uses a client window for about a minute per batch.
- **Textured shots without a client.** The agent has to see textures many times per space, and a
  cloud session may have no game window. So a headless renderer is part of the first build steps.
  Two ways to get there:
  - [Nucleation](https://docs.rs/crate/nucleation/latest) (Schem-at), a schematic engine that reads
    structure `.nbt` and renders PNGs from a resource pack. Needs a spike and a research note (§13).
  - If it doesn't fit, our own small renderer over the canvas and the vanilla block models.

  Photo mode stays as the final check, because only the real client shows our light and shaders.

### 9d. The review loop

1. An agent writes the massing, bakes it, looks at the grey renders and reworks it until it
   would defend it.
2. A second agent reviews the massing. For a hall, field or centrepiece the user walks it (§1a).
3. The first agent adds structure, fixes every validator fail, then adds detail and studies the
   walk shots. Expect several passes; the first one is never the final one.
4. The second agent reviews the space against the brief and the checklist (§3c).
5. `/killclaude room load <id>` or its playground button → the user plays it → notes → revise.

## 10. Patches and notes from the game

| Command | Effect |
|---|---|
| `/killclaude room edit <id>` | Loads the room in the review dimension in creative mode |
| `/killclaude room patch save [note]` | Diffs the room against its bake and writes `roompatches/<layer>/<room_id>.patch.json` in the project |
| `/killclaude room note <text>` | Saves a note with the player's position and the block they are looking at |
| `/killclaude room markers` | Shows the room's markers |

- A patch entry is a position, the block the bake had there, and the new block.
- The bake applies patches after detail and lists them in the report.
- **Patches are an inbox** (decided 2026-11-30). Whoever next works on the room folds each patch
  into the style or the space's file and deletes it. A one-off piece of decoration may stay as a patch.
- If the bake's block at a patched position has changed, the patch is **stale**: the bake warns
  and does not apply it.
- A patch that changes the play volume has to pass the validator like any other change.

## 11. The agent harness

Rooms are written by coding agents at development time (ROOMS §8). The kit is built so that any
agent with a shell can do the whole loop: Claude Code, Antigravity with Gemini, or another.
Existing Minecraft build tools were looked at and don't fit: they emit raw block lists or drive a
bot in a live world, with no palette, sockets, markers or validation.

**Everything is a command with file outputs.** There is no MCP server; one could wrap these later.

| Command | Does |
|---|---|
| `gradlew roomNew -Pid=<layer>/<wing>/<nn>_<name>` | Scaffolds a room file from the template and adds it to `RoomIndex` |
| `gradlew roomBake [-Proom=<id>] [-Player=<layer>] [-Pstage=massing]` | Bakes, up to a stage if asked, validates and writes the review folder. Exit code is non-zero on a fail |
| `gradlew roomShots -Proom=<id>` | Real client screenshots |
| `gradlew roomSim -Proom=<id>` | Runs the room's physics for 30 seconds and reports what moved (§5a) |
| `gradlew roomCheck` | Bakes everything and runs the layout GameTest |

**What an agent reads:**

| File | Contents |
|---|---|
| `AGENTS.md` (repo root) | Points to this doc and the authoring guide. Antigravity and other agents read it; `CLAUDE.md` covers Claude |
| `docs/ROOM_AUTHORING.md` | The how-to: API reference, the checklist (§3c), a worked room, common validator failures |
| `docs/rooms/styles/<layer>.md` | The **layer style** page: shape language, palette, target renders (§2) |
| `docs/rooms/<wing>.md` | The **wing brief**: the idea, the four steps (ROOMS §4a), what each room must do, and a status table |

**Roles (decided 2026-11-30).**
- Any agent may write any kind of room, hall or connector, and any agent may review.
- The validator is the hard gate. Nothing that fails it is merged.
- A room is reviewed by an agent other than the one that wrote it where possible. The reviewer
  reads the brief, the report and the pictures, and writes its verdict into the wing brief.
- Style and toolkit changes can affect many spaces, so they re-bake everything and need `roomCheck` to pass.
- **One author per big space.** One agent owns a field's terrain and massing, so it has one hand
  behind it. Others build the parts that stand in it.
- The user's playtest is the last word.

| Room status | Meaning |
|---|---|
| `massing` | The big shape is up for review (§1a) |
| `draft` | Written, may not pass |
| `valid` | Passes the validator |
| `reviewed` | A second agent has approved it against the brief |
| `played` | The user has played it and it stands |

## 12. Build order

Steps 1–6 are M2a, 7–11 are M2b, 12 is M2c (TECH §9). What the first playable contains is in
[FIRST_PLAYABLE.md](FIRST_PLAYABLE.md).

| # | Step | Shows that |
|---|---|---|
| 1 | Canvas, `.nbt` writer, datagen bake, tiled stamping, `/killclaude room load` with a playground button | Something written in code can be stamped and walked in |
| 2 | Volume and terrain tools, grey massing renders, the headless textured renderer | An agent can sculpt and see what it made |
| 3 | **The field spike:** the massing of the Campus and the Plateau, walkable from playground buttons with the M1 enemies. Measure stamp time, file size and frame rate | Is a level this size fun to cross and fight in? Can we afford it? First look review with the user |
| 4 | Onboarding style, architecture and surface tools, mesh to blocks. A **showpiece**: one room taken all the way to finished | Is this the quality bar? Second look review |
| 5 | Markers, metadata, controllers, reset, validator v0 | A space can be checked and reset by code |
| 6 | **Physics:** body, joint and path markers into `BodyAssembler`, the first physics pieces, sweep volumes, `roomSim` | Sable rooms can be authored, reset and checked like any other |
| 7 | Sockets, connector pieces, party gate, lift, wing chaining, `layer gen`, and the run loop | A layer can be generated, started, finished and restarted |
| 8 | **The Plateau** with three sealed wings: Moving Parts, Containment, Load Test | The first full run |
| 9 | **The Campus:** terrain and Host Tower to structure level, camps, points of interest, travel pieces | An open layer plays as a layer |
| 10 | The Drop Tower and the Greenhouse | Do buildings and sealed wings hold up next to each other? |
| 11 | The Hookshot wing (Line of Sight), then detail on every space | The first playable is done |
| 12 | `roomNew`, photo mode, `AGENTS.md`, `ROOM_AUTHORING.md`, patch and note commands, map PNGs into minimap v0, alternate rooms | Another agent can write a room unaided, and tweaks have a loop |

Step 6 builds on the platforms, hinges and mass control M1c has already proven. If a Sable problem turns
up, the physics rooms wait and the rest of the order still stands.

## 13. Open items

- **Field cost** (step 3): stamp time, baked file size, client frame rate, enemy pathfinding over
  long distances. If 256 × 256 is too heavy, shrink the field before cutting the centrepiece.
- **View distance.** A client set below 10 chunks can't see the centrepiece from the far edge. Warn,
  or put a beacon beam on it, which vanilla draws from further away.
- **Nucleation spike.** Does it read our `.nbt`, render our own blocks from the mod's assets, and
  run on the dev machine and in a cloud session? Write `docs/research/NUCLEATION.md` with the result.
- **Sable questions for the M1c spike**, which §5a depends on. Answered 2026-11-30; evidence in
  [research/SABLE.md](../research/SABLE.md) §7a:
  - Can we set a body's mass ourselves, whatever blocks it is made of? **Yes** (GameTest).
  - Do players ride kinematic platforms smoothly enough for a real lift? **Carried: yes**, with no
    slip on a shuttle, a lift and a turntable (self-test, a real client player standing still).
    **Smooth enough: needs the user's playtest** on the playground's Lift button.
  - Do ground-walking enemies work on moving bodies? **Standing and riding: yes. Pathing across a
    body that holds still: yes** (GameTests). On the moving shuttle three Tokens stayed aboard and bit the player (self-test,
    one run); whether such fights are fair needs a playtest.
  - Does buoyancy work (the *Barge* room, ROOMS §5a)? **Yes**: wood floats, iron sinks (GameTest).
  - Does the hookshot hit and hold a moving body? **Yes** (2026-12-25, robot with the real client in Line of
    Sight): it bites an anchor on a shuttle's mast, rides along and lands on the deck.
- **Limits M1c found, which level building must respect** (research/SABLE.md §7a):
  - Rooms with bodies must sit within a few thousand blocks of the dimension's origin: Sable
    simulates in 32-bit floats. The layout's placement offsets have to respect this.
  - `roomSim` must force-load the room's chunks: a body in an unloaded chunk goes into storage.
  - A run dimension removes every body in it when it starts: bodies are saved with the world.
- **Stacked wings on the map.** Onboarding's wings sit under the hall, so their plans overlap.
  The map shows the level you are on; decide the details with minimap v0 (HUD §3).
- **Return shortcuts for walk gates** (§7d).
- **Reachability for tools** (§9b): how far to take the movement model.
- **Where room-authoring code lives in the jar.** It sits in `rooms` for now and is unused at
  runtime. A separate source set would keep it out of the shipped jar.

## 14. What exists (kept up to date)

**Levels (2026-12-25).** Layer 1 is built with the v0.2 method, with these differences from the plan above:

| Plan | As built |
|---|---|
| Bake each space to `.nbt` | Levels are sculpted by seeded code when first needed (0.1–3 s, off the server thread) and stamped at fixed plots in the run dimension. Nothing big is committed, and between runs only changed blocks are put back. `.nbt` stays for box rooms |
| Headless textured renderer | Dropped. `gradlew roomShots -Proom=level:<id>` takes real client pictures of a level's cameras in about a minute, also in a cloud session |
| Wings chained from rooms by the layout | Each sealed wing is authored whole as one site |
| Validator in the bake | `LevelChecks` walks the level like a player (2 up, 4 across, plus lifts, ladders, water, authored routes) and fails on a chest, wool or fight nobody can reach, or a place nobody can leave |

| Package | Holds |
|---|---|
| `rooms/sculpt` | `Volume` (sparse blocks), `Sdf` shapes, `Noise`, `Sculpt` (fill, carve, paint, stairs, signs, connect) |
| `rooms/style` | `Onb` (Onboarding palette, trees, lamps, lab pieces), `Halls` (sealed rooms, gates, lifts, platforms, crates, plates, tanks) |
| `rooms/level` | `Site` (what a level is: portals, fights, chests, bodies, controllers), `Levels`, `SiteStamper`, `LiveSite` (one level during a run), `Reachable`, `LevelChecks` |
| `rooms/content/onboarding` | `Plateau`, `Campus`, `DropTower`, `Greenhouse`, `MovingParts`, `Containment`, `LoadTest`, `LineOfSight`, `StartingPedestals` |

Stamp cost: the Campus takes about 10 s the first time in a world, then 1–2 s. Physics bodies exist only
within 64 blocks of a player, because Sable needs their chunks ticking. **Take a body away before its chunks
unload** (`LiveSite.someoneMoved`): otherwise Sable stores it and brings it back later, on top of the new
one, and the two push each other off their paths. Strays are removed by name, and a platform stuck off its
path for three seconds is put back with a `[levels] ... was stuck` warning in the log.

**Hookshot crossings** are declared with `site.hook(id, from, land, anchors...)`. That makes them a route for the
reachability check, and `LevelChecks` tests that each anchor is in range and in sight, that the pull has room for
a player, and that the last one hangs over the landing. The robot then does every one with the real item.

To add a wing: write its class in `rooms/content/onboarding`, register it in `Levels` and `Wings`, add
its lang keys, give it `camera(...)`s, then run `roomShots`, the GameTests and `runRunSelfTest`.

**From v0.1 (branch `m2a-room-kit`, merged 2026-12-25).** The user's earlier room kit was finished
through step 5b before this version was written, and most of it is still what we need:

| Kept and used | Where |
|---|---|
| Player push, physics damage, Tool Use, body assembler | `physics/PlayerPush`, `PhysicsDamage`, `ToolUseItem`, `BodyAssembler` |
| Real-client photo mode, dev test rooms, `roomSim` | `dev/RoomShots`, `rooms/content/dev`, `dev/RoomGameTests` |
| `.nbt` bake with validator for box-shaped rooms | `rooms/bake`, `rooms/def` |

| Retired by v0.2, still in the tree for the dev rooms | Where |
|---|---|
| Wall bays, layer kits, shell generator, re-skin check | `rooms/kit`, `rooms/shell`, `rooms/bake/Reskin` |

New levels use none of the retired parts.
