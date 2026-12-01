# Room Kit (v0.2)

How rooms, halls and connectors get built. Decided 2026-11-30 (user + Claude). This doc is the full
design behind [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §8 and [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) §6.
§12 is the build order; §0 says what exists today.

## 0. What is built (2026-12-01)

Steps 1 to 6 of §12, including 5b, the physics pieces (2026-12-01; what of §5a exists is listed
there under "As built"). Everything else in this doc is still design.

| Built | Where |
|---|---|
| Canvas, structure writer, bake as a datagen provider, `gradlew roomBake [-Proom=<id>]` | `rooms/bake` |
| Onboarding kit v0: every slot, the wall module, six bays, door, floor, three ceilings, seven props, the moss motif and its depth response | `rooms/kit` |
| **Workshop kit, a greybox** (§2e): its own slots, window, forge-mouth and workbench bays, props and depth response | `rooms/kit/WorkshopKit` |
| **Shape is the room's, looks are the kit's** (§5): the shape seed, the fixed module numbers and bay weights, the prop moulds, the shared motif cells | `rooms/kit/LayerKit`, `Painter.shapeRoll` |
| Shell generator: zones from shape ops, envelope, runs, bay rhythm, sockets, pins, `bare`, risers, corner posts, pits | `rooms/shell` |
| Light fill | `rooms/bake/Lighting` |
| Bespoke API and markers: spawn, chest, pickup, hint sign, reset button, pit respawn ledge, anchor, camera, controller bindings, `keepClear`, `route` | `rooms/def/RoomBuilder`, `Marker` |
| **Physics in rooms** (§5a): body, hinge and path markers; the pieces `crate`, `crates`, `weight`, `looseCover`, `lift`, `shuttle`, `seesaw`; sweep volumes | `rooms/def/Phys`, `RoomBuilder.body` / `hinge` / `shuttle` |
| **Bodies at runtime:** built from the markers when a room is stamped, removed and rebuilt by a reset | `physics/BodyAssembler`, `rooms/RoomReview.reset` |
| **Physics validator group** and `gradlew roomSim [-Proom=<id>]` (GameTest `roomPhysicsSim`, writes `sim.txt`) | `rooms/bake/PhysicsChecks`, `dev/RoomGameTests` |
| **The three physics test rooms**, each in both skins | `rooms/content/dev/PhysLedge` (`dev/phys_push`, `dev/phys_tool`), `PhysArena` (`dev/phys_arena`) |
| Room metadata with the ROOMS §1 fields, play bounds, sockets, markers and skins | `data/killclaude/kc_room/<id>.json`, read by `rooms/RoomLibrary` |
| Validator: identity (and one footprint per wing), sockets, markers, reachability, kit rules, light, **re-skin**, **physics** | `rooms/bake/Checks`, `Reach`, `Reskin`, `PhysicsChecks` |
| Flat renders: plan with markers and the critical path, four elevations, two sections, `skins.png`; `report.txt` and `report.json` | `build/room-review/<layer>/<room>/` |
| `-Player=<layer>` on the bake | `rooms/bake/RoomBake` |
| Photo mode: `gradlew roomShots [-Proom=<id>]` | `dev/RoomShots`, `client/dev/RoomShotsClient` |
| The specimen room, clean and deep, and the **M1 arena rebuilt as a room**, each baked in both skins | `rooms/content/dev/Specimen`, `Arena` |
| `/killclaude room load`, `room reset`, `room markers`, `room wave` and the playground's **Rooms** console | `rooms/RoomCommands`, `RoomReview`, [dev/PLAYGROUND.md](dev/PLAYGROUND.md) |
| Nucleation, part 1: a docs-only evaluation | [research/NUCLEATION.md](research/NUCLEATION.md) |

**Not built yet, though the text below describes it:** Build Kit markers, `vista`, controllers
themselves (rooms can bind one, nothing runs it; reset exists only on the review pad), `link`,
`flush`, `whenKit`, `mood`, `reseed`, tall-wall tiers, vaulted and beamed ceilings, `roomNew`,
`roomCheck`, connectors, the hijack pass, patches, and the construction and hall validator
groups. Of §5a: the pieces `ring`, `swing`, `counterweight`, `domino`, `drawbridge`, `tiltFloor`,
`barrels`; `WELD` and `ROPE` joints; telegraphs; bodies that sleep until the party enters; crate
and weight blocks of our own.

**The user's review, 2026-11-30** (first look at the specimen room, arena playtest):
- **Walls:** white on white was too flat. The user's reference was sculk panels in white frames and
  left the call to Claude. Decision: Onboarding gets a **dark infill in the white frame** (§2c-1),
  and sculk in those same frames is kept for the hijack (§8).
- **Props:** fine for now as a rough pass.
- **Arena room:** make it a bit smaller. It is now 47 wide (was 53; M1 is 48). It is only a
  playtest room: the real Layer 1 centre is the handcrafted hall (§6), which the user wants as a
  complex, unique layout in the spirit of a Half-Life lab or a huge central hub.
- **Collision rule:** covers everything a player can reach, not only the play volume (§5).
- **Nucleation experiment:** not to be run. **The branch** stays local for now.

**Waiting on the user:** a look at the new dark walls and at the Workshop skin (Rooms console,
the three **Workshop** buttons), and the smaller arena.

**The goal:** rooms on a layer look like they belong together, and every room is still its own thing.

**The main calls:**

| Call | Decision |
|---|---|
| Authoring | Three passes: layer kit → shell generator → bespoke room file. All Java, in `rooms` |
| Rooms name roles, not blocks | A room uses material slots, bay roles and prop roles. The kit turns them into blocks |
| Re-skin | Each room is baked once per layer type it allows. No palette swap at runtime |
| Same room, same play | Every skin of a room has identical collision wherever a player can reach (§5) |
| Outside a wing | Nothing. Wings are sealed interiors out of the hall's sight. Views are faked (§7) |
| Markers | Stored in the room's metadata JSON, not as marker blocks |
| Physics | Sable first: anything that moves is a Sable body, and every wing and hall uses it (§5a) |
| Bake | Runs in datagen on an in-memory canvas. Writes `.nbt`, metadata, map PNG and review renders |
| Harness | The kit is a plain CLI with file outputs, so any coding agent can author and review rooms (§11) |
| Patches | A block tweak saved in-game is an inbox item. It gets folded into code and deleted (§10) |
| First content | The Onboarding hall and the Hookshot wing (§12) |

## 1. Pipeline

```
RoomDef.meta()    what the room is (wing, slot, layers, requires, players)
RoomDef.shape()   zones, sockets, pins                      ← the room file
        ↓
shell generator   skins walls, floors, ceilings from the kit ← per layer type
        ↓
RoomDef.build()   the bespoke pass: puzzle, set piece, markers
        ↓
dressing          kit props in the space left over
        ↓
patches           inbox tweaks saved in-game (§10)
        ↓
hijack pass       only for the hijack variant (§8)
        ↓
validator → .nbt + metadata JSON + map PNG + review renders
```

- The whole pipeline runs once per (room, layer type). A room that allows three layer types
  produces three structures.
- Every step is seeded from the room id and the layer type, so a bake is reproducible.
- No kit, shell or room code runs in a live game. The game only stamps baked structures and reads
  metadata.

**Coordinates.** A room is authored in its own space. North is `-z`.
- `(0, 0)` is the minimum corner of the **play volume** by convention. The envelope (below) sits at
  negative coordinates around it.
- **`y` is where feet go.** A zone with `floor(0)` has its floor block at `y = -1` and a player
  standing at `y = 0`. `ceiling(7)` puts the ceiling block at `y = 7`, so the room is 7 high.
- The baked structure's corner is the minimum corner of everything written. The metadata stores
  that corner as `origin`, so the game can turn a room-local position into a world one.

**Envelope.** Around the play volume every room has:

| Part | Thickness | Use |
|---|---|---|
| Wall | 1 | The inner face the player sees |
| Service depth | 3 behind the wall | Alcoves, window dioramas, hidden chests, pipe runs |
| Bay margin | 1 inside the wall | Pilasters and trims may stick out this far. Required routes stay out of it |
| Under the floor | 2 | Floor inlays, under-floor secrets |
| Over the ceiling | 3 | Coffers, vaults, light boxes |

## 2. The layer kit

One Java class per layer type (`rooms/kit/OnboardingKit.java`), written once. A kit contains:

| Part | What it is |
|---|---|
| **Slots** | Named materials, each a weighted block mix with a noise style (uniform, patches, height gradient) |
| **Wall recipe** | Datum heights: skirting, door-head line, cornice. Tall walls repeat the body with a string course |
| **Bays** | A wall slice a few blocks wide, written as a function of width and height. One per bay role |
| **Trims** | Skirting, cornice, inner and outer corner posts, ledge lips, pit rims, stairs, rails |
| **Floors** | Patterns as a function of position and distance to the wall |
| **Ceilings** | Flat, coffered, beamed, vaulted, skylight, open |
| **Door frame and door leaf** | The frame around every socket, and the blocks that fill it when shut |
| **Lights** | Ceiling panel, wall light, floor strip, and the spacing that keeps the room lit |
| **Props** | Small clusters with a footprint, one or more per prop role |
| **Connectors** | The baked corridor pieces (§7) |
| **Physics skin** | How this kit builds structural Sable bodies: platform deck, plank, rope, rail (§5a) |
| **Motif** | One idea repeated everywhere, with a `depth` response |
| **Hijack rules** | How this kit corrupts (§8) |

### 2a. Slots

Rooms may only use these names. Every kit provides all of them.

| Slot | Use | Must be a full cube |
|---|---|---|
| `WALL_MAIN`, `WALL_BASE`, `WALL_ACCENT` | Wall body, bottom course, accent band | Yes |
| `PILLAR` | Pilasters, columns | Yes |
| `TRIM` | Slabs and stairs for edges | No |
| `FLOOR_MAIN`, `FLOOR_ALT`, `FLOOR_EDGE` | Floor field, pattern partner, border | Yes |
| `PLATFORM` | Anything the bespoke pass builds for players to stand on | Yes |
| `RIM` | Pit and ledge edges | Yes |
| `CEILING` | Ceiling field | Yes |
| `BEAM` | Ceiling beams between coffers | Yes |
| `GLASS` | Windows, screens | — |
| `LIGHT` | Light source block | — |
| `METAL` | Bars, grates, chains | No |
| `GROWTH` | Plants and other soft clutter | No |
| `BACKING` | Outside of the envelope, never meant to be seen | Yes |

- Full-cube slots may not hold ice, slime, soul sand, honey or anything with odd friction or
  collision. That keeps movement identical across skins.
- The slots that need not be full cubes must still collide alike in every kit, because rooms and
  the shell place them where players go (§5): `TRIM` is a stair and a slab, `GLASS` and `LIGHT`
  are full cubes in both kits so far, `METAL` is iron bars, `GROWTH` is a carpet-thin film.
- No slot may use the reserved colour language for decoration: orange, blue, purple, teal, red, or
  white outlines on floors (HUD §1).
- A kit has at most about 12 structural blocks. A short palette is most of what makes a layer read
  as one place.

### 2b. Bay and prop roles

| Bay role | Meaning |
|---|---|
| `PLAIN` | Wall body, any width |
| `PILASTER` | The rhythm marker between panels. May use the bay margin |
| `ALCOVE` | A recess into the service depth |
| `WINDOW` | Glass with a lit diorama behind it (§7). Never a real opening |
| `LIGHT` | A wall light |
| `DOOR` | The frame around a socket, 5 wide |
| `FEATURE_A` | Unique to the kit, but it collides like `PLAIN`: the kit builds behind a full-cube pane |
| `FEATURE_B` | A shelf along the sill with things standing on it, under a lamp. The shape is shared; the kit says what the shelf and the things are |

| Prop role | Meaning |
|---|---|
| `TABLE`, `SEAT`, `STORAGE`, `MACHINE`, `GREENERY`, `SIGNAGE`, `CLUTTER` | Dressing. Each kit supplies its own version |

- A decorative prop must never look like something you can use. Physics crates, Charge Cells and
  buttons are our own blocks and look the same in every skin.
- **Every prop has a mould** (decided 2026-11-30, from the collision rule in §5): its box and what
  collides inside it are the same in every kit. A kit chooses the blocks, each with the same
  collision shape as the mould's.

| Prop | Box (wide, deep, high) | Mould |
|---|---|---|
| `TABLE` | 3 × 2 × 2 | Three top slabs, a flower pot on the left one, a rod on the right one, a stair seat in front of the middle |
| `SEAT` | 1 × 1 × 1 | One stair, back to the wall |
| `STORAGE` | 2 × 1 × 3 | Two columns of two full cubes under a bottom slab |
| `MACHINE` | 2 × 1 × 2 | Two columns of two full cubes |
| `GREENERY` | 1 × 1 × 2 | A full cube with a flower pot on it |
| `SIGNAGE` | 1 × 1 × 1 | A standing sign: no collision |
| `CLUTTER` | 1 × 1 × 2 | A full cube with three candles on it |

Shape families a kit can vary inside: any full cube, any slab, any stair, any potted plant (the
pot is the shape), end rod or lightning rod, candles of any colour, lantern or soul lantern.

### 2c. How one kit makes one place

1. **Same slots everywhere:** hall, wings and connectors all draw from the same mixes.
2. **Same datum heights:** the skirting, the door-head line and the cornice sit at the same heights
   in every room, so the lines carry through doors.
3. **One door frame** at every socket, and **one light fixture**.
4. **One motif.**
5. **Depth.** Every room gets `depth` from 0.0 (the hall) to 1.0 (the capstone). Mixes and the
   motif respond to it, so a wing changes as you go in and you can tell how deep you are.

### 2c-1. The wall module (decided 2026-11-30, from the user's reference builds)

The user supplied reference pictures of tileable wall and floor designs. What the kit takes from them:

| From the references | In the kit |
|---|---|
| A wall is one tile repeated: pilaster, panel, pilaster | The module is **pilaster 1 + panel 5**. A door bay is also 5 wide, so a door replaces exactly one panel |
| Real depth: the frame stands proud of the infill | Panels are **recessed one block** into the service depth. The pilaster's base and capital step one block into the bay margin |
| Stepped corners that close the opening like an arch | A corbel stair in each bottom corner of a panel, a stepped pair in each top corner |
| Pilasters with a base, detail blocks, bands and a capital | Base and capital courses, a detail block above and below, an accent band at the door-head line and every 5 above it |
| A sill and a lintel with a centre block | Both in the wall plane, with a keystone in the middle of each |
| The infill is a mix that can grade with height (moss creeping up) | `infill()` is a kit hook. Onboarding grows moss up the bottom courses as `depth` rises |
| Strong contrast between frame and infill (the sculk-in-white-frames picture) | **Decided 2026-11-30:** the frame is light and the infill dark. Onboarding: white quartz frame, gray concrete and smooth basalt panels. Sculk itself is not used: it is the hijack's material (§8), so the picture the user liked is what these walls turn into on a hijacked layer |
| Floors are symmetric tiles with cross bands and nodes | The floor follows the wall rhythm: a line under every pilaster, a node where two lines cross, an inset at each panel's centre, a border along the walls |
| Recessed floor detail | Not used on walkable floors: the collision rule (§5) and readable ground telegraphs come first |

- Special bays keep the panel frame and change what is in the recess, so every bay belongs to the
  same wall.
- Ceiling beams sit over the pilaster lines, so wall, floor and ceiling share one grid.
- `LayerKit` is a complete plain kit drawn from slots alone. A real kit sets the slots and
  overrides the pieces that give the layer its character.
- **The module is the game's, not the layer's** (decided 2026-11-30, from §5). Pilaster 1 + panel
  5, a light bay every third panel, the bay weights and the corbel and step shapes are fixed in
  `LayerKit` for every kit. A kit changes materials and what sits behind the panes.

### 2d. Worked example: the Onboarding kit

A clean test lab inside a high plateau (GAME_DESIGN §2.4).

| Slot | Mix |
|---|---|
| `WALL_MAIN` | Gray concrete 6, smooth basalt 3, in patches: the dark infill (§2c-1). Was white concrete and smooth quartz until 2026-11-30 |
| `WALL_BASE` | Quartz bricks |
| `WALL_ACCENT` | Light gray concrete |
| `PILLAR` | Quartz pillar |
| `TRIM` | Smooth quartz slab and stairs |
| `FLOOR_MAIN` / `FLOOR_ALT` | White concrete / smooth quartz, the 4×4 lab checker from the M1 arena |
| `FLOOR_EDGE`, `RIM` | Light gray concrete |
| `PLATFORM` | Smooth quartz |
| `CEILING` | White concrete, quartz block coffers |
| `GLASS` | White stained glass, clear glass for dioramas |
| `LIGHT` | Sea lantern behind white stained glass |
| `METAL` | Iron bars, chains |
| `GROWTH` | Moss block, moss carpet, azalea |
| `BACKING` | Calcite, white terracotta, stone (the plateau rock) |

| Part | Onboarding |
|---|---|
| Wall recipe | Quartz-brick sill and lintel courses, light gray accent band at the door-head line (the fifth course), chiseled quartz detail blocks on the pilasters |
| Bay module | Pilaster 1 + panel 5 (§2c-1) |
| `FEATURE_A` | **Observation window:** tinted glass with a dark booth and one light behind it. Claude is watching |
| `FEATURE_B` | **Planter:** a moss trough with azalea-leaf bushes under a grow-light (leaf blocks, not azalea plants: the shelf's things are full cubes in every kit) |
| Ceilings | Coffered with light panels by default. Skylight for rooms that ask |
| Props | Lab bench, monitor bank, specimen planter, storage lockers, chamber-number sign |
| Motif | **Moss in the joints.** Moss carpet where floor meets wall. Which floor blocks get litter is shared by every kit (§5); the carpet is Onboarding's |
| Depth | At 0.0 the lab is spotless. By 1.0 moss has spread up the base course, planters have overgrown and some light panels are out |

In code a kit is data plus small functions. Each wall piece draws in a local `Frame`: `u` along
the wall, `v` up from the floor, `d` for depth (0 is the wall plane, negative is behind it, 1 is
the bay margin), so a piece is written once and works on any wall.

```java
public final class OnboardingKit extends LayerKit {
    public void slots(SlotTable t) {
        t.put(Slot.WALL_MAIN, Mix.patches(Blocks.WHITE_CONCRETE, 6, Blocks.SMOOTH_QUARTZ, 3));
        t.put(Slot.WALL_BASE, Mix.of(Blocks.QUARTZ_BRICKS));
        // ... every slot
    }
    public Block stairs() { return Blocks.SMOOTH_QUARTZ_STAIRS; }

    /** Observation window: tinted glass, a dark booth, one lamp, and something watching. */
    public void featureA(Frame f) {
        recess(f);                                    // the shared panel frame
        for (int u = 1; u < f.w - 1; u++) {
            for (int v = 2; v <= 3; v++) {
                f.put(u, v, -1, Blocks.TINTED_GLASS.defaultBlockState());
                f.air(u, v, -2);
            }
        }
    }
}
```

### 2e. The Workshop kit (a greybox, built 2026-11-30)

`rooms/kit/WorkshopKit.java`. It exists to prove re-skinning (§12 step 6), not to look finished;
the real Workshop kit is M5 work and may keep none of it. Copper, deepslate and timber
(GAME_DESIGN §2.4).

| Part | Workshop greybox |
|---|---|
| Frame | Waxed cut copper base, sill and lintel; stripped spruce pilasters with chiseled copper detail blocks; an exposed-copper band |
| Infill | Deepslate bricks and tiles in patches. **Depth:** the bricks crack |
| Floor | Polished deepslate, deepslate tile lines and insets, a copper border |
| Ceiling | Deepslate tiles, spruce beams |
| `GLASS`, `LIGHT` | Waxed copper grate (a full cube you can see through) over a lit waxed copper bulb |
| `WINDOW` | A grate over a machine pit: pistons and rods on a copper bed |
| `FEATURE_A` | **Forge mouth:** a grate with a magma glow behind it |
| `FEATURE_B` | **Workbench:** a spruce-log bench with copper stock on it |
| Props | Copper bench with a pot and a rod, parts shelf, piston-and-grate press, a potted fern on a log, "Assembly Bay" sign, a copper block with candles |
| Motif | Sawdust: brown carpet along the walls |
| Light floor | 8 (the lab is 10) |

- **Waxed copper only.** Plain copper weathers in a live world, so a room would change under the
  players.
- **Copper bulbs, not redstone lamps.** A lit bulb keeps its light without power; a lamp goes out
  on the first block update.

## 3. The shell generator

### 3a. What a room declares

A room is a set of **zones**. A zone is a piece of floor plan with its own heights.

| Zone field | Values |
|---|---|
| Footprint | A block mask from shape ops: `rect`, `poly` (right-angled outline), `octagon`, `circle`, `ellipse`, with `union` and `cut` |
| Floor | A height. `pit(depth)` makes it a pit: nothing to stand on, open down to `depth` below that height |
| Ceiling | A height and a type, or `OPEN` |
| Wall mode | `FULL`, `PARAPET` (low wall, barrier above), `NONE` (the edge is a drop) |
| Floor pattern | A kit pattern, or `FLAT` for combat floors so ground telegraphs read cleanly |

How the listed shapes come out:

| Shape | Zones |
|---|---|
| L-shape | One zone, `poly` or two `rect`s in a `union` |
| Octagon, round | One zone, `octagon` or `circle` |
| Split-level | Two zones with different floor heights. The shell builds the riser between them |
| Tall shaft | One zone with a high ceiling. The wall recipe tiers it |
| Pit in the middle | A floor zone, then a `pit(depth)` zone declared after it. A later zone wins where two overlap |
| Balcony | A zone whose floor sits above another zone's floor, with a rail on the open edge |

Stairs, ramps and ladders between zones are declared with `link(zoneA, zoneB, STAIRS, at)` or
built by hand in the bespoke pass.

### 3b. Skinning rules

1. **Trace wall runs.** Walk each zone's boundary and split it into straight runs at corners. An
   edge between two zones with different floors is a riser; an edge to the outside is a wall.
2. **Place what is fixed:** the door bay around each socket, then anything the room pinned (§4b).
3. **Post the corners.** Every corner gets the kit's corner post.
4. **Fill the spans.** Each remaining span is filled with the kit's bay module.
   - The leftover length is split evenly between both ends of the span. There is never a ragged
     piece on one side.
   - A run with a socket is mirrored around the socket. Any other run is mirrored around its middle.
   - Two walls that face each other across a symmetric footprint get the same sequence.
5. **Choose panels.** Each panel in the module becomes `PLAIN`, `ALCOVE`, `WINDOW`, `LIGHT` or a
   feature bay by seeded weighted pick.
   - No two feature bays sit side by side.
   - Light bays are placed first, at the kit's spacing.
   - A mirrored run picks once and reflects.
6. **Short and stepped runs.** Runs under 3 blocks (curves, diagonals) get plain wall with
   continuous skirting and cornice. Round rooms get a pilaster at even steps around the arc.
7. **Tall walls.** Above the kit's tier height the body repeats with a string course between tiers,
   and upper tiers use fewer feature bays.
8. **Floors and ceilings.** The floor pattern is laid from the zone's centre so it is symmetric,
   with the kit's border along walls. The ceiling type sets its own lights.
9. **Light fill.** After the bespoke pass and dressing, the bake spreads block light the way the
   game does and hangs an **invisible light block** over every standing block that is under the
   kit's light floor (Onboarding 10, default 8).
   - Why: a ceiling panel seven blocks up gives light 6 at the floor, however many there are. The
     kit's fixtures are what a player sees; the invisible lights are what lights the floor.
   - They have no collision, so they do not touch the collision rule.
   - A room may set a darker mood on purpose (`mood(DIM)`, not built yet).

### 3c. Seeding

- Seed = hash of room id + layer type. Same room and kit, same result, on any machine.
- Each wall run draws from its own sub-seed, so editing one wall does not reshuffle the others.
- `reseed(n)` in the room file is allowed when a roll looks bad. Pinning is better.

## 4. The bespoke pass

Every room is one Java file. **Rule: each room has one thing that exists nowhere else**, and the
file must name it. The validator fails a room that does not.

### 4a. The room file

This is a sketch of the target API. For a room file that compiles today, read
`rooms/content/dev/Arena.java` and `Specimen.java`. The calls that exist:
- `shape()`: `zone`, `floor`, `ceiling`, `pit`, `flatFloor`, `dress`, `socket`, `wall(...).pin(...)` and `.bare(...)`.
- `build()`: `set`, `fill`, `clear`, `block`, `stairs`, `prop`, `keepClear`, and the markers
  `spawn(x, y, z)` with `.air()` or `.turret()`, `chest(x, y, z)` with `.hide()`, `pickup`,
  `anchor(name, ...)`, `hintSign(x, y, z, facing, key)`, `resetButton(x, y, z, facing)`,
  `pit(zone, ledgeName, x, y, z)`, `camera(name, x, y, z, lookX, lookY, lookZ)` and
  `controller(id).bind(role, anchorName)`.
- Positions are plain `x, y, z` numbers; the sketch's `at(...)` and `box(...)` helpers do not exist.

```java
public final class GapA implements RoomDef {
    public RoomMeta meta() {
        return RoomMeta.wing("hookshot", 2, "a").type(PUZZLE)
            .layers(ONBOARDING, WORKSHOP, GALLERY)
            .requires(DOUBLE_JUMP, HOOKSHOT).players(1, 4).difficulty(2)
            .unique("A glass floor over the gap: you see the drop before you see the anchors")
            .hints("room.hookshot.gap_a.hint1", "room.hookshot.gap_a.hint2");
    }

    public void shape(Shell s) {
        Zone near = s.zone("near", Shape.rect(9, 22)).floor(0).ceiling(14, COFFERED);
        Zone gap  = s.zone("gap", Shape.rect(13, 22).at(9, 0)).floor(NONE).ceiling(14, SKYLIGHT);
        Zone far  = s.zone("far", Shape.rect(9, 22).at(22, 0)).floor(3).ceiling(14, COFFERED);
        s.socket("in", near, WEST, 9);
        s.socket("out", far, NORTH, 4);
        s.wall(gap, NORTH).pin(FEATURE_A);     // the observation window looks over the gap
        s.wall(far, EAST).bare(2, 8);          // the bespoke pass builds this span
    }

    public void build(RoomBuilder b) {
        b.fill(box(9, -1, 8, 21, -1, 13), GLASS);
        b.anchor("hook_1", at(15, 9, 4));
        b.block(at(15, 9, 4), KcBlocks.GRAPPLE_ANCHOR);
        b.chest(at(27, 4, 20)).hidden();
        b.hintSign(at(2, 1, 3), EAST, "room.hookshot.gap_a.sign");
        b.resetButton(at(1, 1, 11), EAST);
        b.pit(gap, respawnAt("near_ledge", at(7, 1, 11)));
        b.controller(GapController.ID).bind("anchor", "hook_1");
        b.camera("hero", at(2, 4, 11), lookAt(26, 5, 11));
    }
}
```

Rooms are listed by hand in `RoomIndex`. There is no classpath scanning.

### 4b. Overriding the shell

| Tool | When | Effect |
|---|---|---|
| `pin(bay)` | In `shape()` | Fixes a bay at a place. The shell arranges the rhythm around it |
| `bare(from, to)` | In `shape()` | The shell leaves that span as plain backing for the bespoke pass |
| `flush(from, to)` | In `shape()` | Nothing may use the bay margin there, so a route can run along the wall |
| `keepClear(box)` | In `shape()` or `build()` | Dressing stays out |
| `dress(zone, density)` | In `shape()` | How much dressing a zone gets. `0` for arenas |
| Overwrite | In `build()` | The bespoke pass runs after the shell and wins |
| `whenKit(layer, …)` | In `build()` | An optional flourish for one skin. Decoration only |

### 4c. Markers

Markers are entries in the metadata JSON with room-local positions. They are not blocks, so
nothing has to be stripped when a room is stamped and nothing can leak into play.

| Marker | Call | Read by |
|---|---|---|
| Socket | `socket(name, zone, face, offset)` | `layout` |
| Enemy spawn | `spawn(pos).ground()` / `.air()` / `.turret()` | The Pacer |
| Chest, hidden chest, pickup | `chest(pos)`, `.hidden()`, `pickup(pos)` | The Pacer |
| Hint sign, book | `hintSign(pos, facing, key)` | `rooms`, the Voice |
| Reset button | `resetButton(pos, facing)` | The room's controller |
| Pit and respawn ledge | `pit(zone, respawnAt(...))` | The pit rule (ROOMS §6a) |
| Named anchor | `anchor(name, pos)` | Controllers |
| Physics body | `body(name, box)`, loose by default; `.kinematic()`, `.mass(n)`, `.sweep(box)` **(built)**; `.telegraph(...)` (not built) | `physics/BodyAssembler` |
| Physics joint | `hinge(body, pos, axis)`: a hinge to the world **(built)**. Body-to-body joints, `WELD`, `ROPE` (not built) | `physics/BodyAssembler` |
| Physics path | `shuttle(body, from, to, speed, dwell)`: there and back between two offsets **(built)**. Waypoint paths and turntables in rooms (not built; `KinematicMover` has the turntable) | `physics/KinematicMover` |
| Route | `route(from, to)`: tells the reachability check about a move it cannot model, one way **(built)** | The validator (§9b) |
| Build Kit blocks | `buildable(box)`, `buildSurface(box)` | The Build Kit, reset |
| Camera | `camera(name, pos, look)` | The review shots (§9) |
| Vista | `vista(face)` | The dressing pass and the kit's diorama (§7) |

- A marker that takes floor space (spawn, chest, pickup, sign, button, ledge) also keeps dressing
  off it.
- `hintSign` and `resetButton` place their block as well as the marker. A sign hangs on the block
  behind it if there is one, otherwise it stands. A reset button must have a block behind it.
- A physics body is the exact set of blocks in its box at bake time. There is no flood fill, so
  what moves is never a surprise. Most rooms use the ready physics pieces in §5a, which write
  these markers for them.
- `/killclaude room markers` shows every marker and socket of the loaded room as a floating
  label, and hides them again (dev only; the playground's **Markers** button).

### 4d. Puzzle controllers

- A `PuzzleController` is registered by id in `rooms`. A room binds one or more with
  `controller(id)` and hands it **named anchors**, never raw coordinates.
- A controller that fits several rooms is written once (`PlateDoorController`, `WaveLockController`).
  A room with unusual logic gets its own.
- **Reset is guaranteed by the template.** Each room has a reset box (the play volume by default).
  `reset()` does, in order: `PhysicsRegistry.reset(room)`, restamp the reset box from the baked
  structure, remove blocks placed with the Build Kit, rebuild the physics bodies, then the
  controller's own `reset()`.
- The **door leaf** is a controller too: it fills and clears the 3×4 socket with the kit's door
  blocks. Combat lock-in, the party gate and wool doors all use it.

## 5. Re-skinning a wing room

A room that lists `layers(ONBOARDING, WORKSHOP, GALLERY)` is baked three times.

| A room may assume | A room may not assume |
|---|---|
| Every slot, bay role and prop role exists | Any colour or block |
| Full-cube slots are full cubes with normal friction | That the bay margin is empty (unless `flush`) |
| Sockets are 3×4 and the door frame is 5 wide | What a feature bay looks like or how deep it is, beyond the service depth |
| The kit lights the room | Where the shell puts lights |
| Mechanism blocks and our own blocks are identical in every skin | That dressing appears anywhere in particular |
| The envelope sizes in §1 | Anything outside its own bounds |

- **The collision rule (user, 2026-11-30: everything reachable).** For one room, collision is
  identical in every skin **wherever a player can get to**, not only in the play volume. A wall
  recess is a ledge and a pilaster base is a step, so they count. The validator compares the
  skins block by block. Skins change how a room looks, never how it plays.
- A wing that belongs to one layer type only (ROOMS §2b) may use that kit's blocks directly.
- **A rough second kit comes early** (§12). One kit cannot show whether a room cheats on these rules.

**What the rule does to kits: shape is the room's, looks are the kit's.**

| Shared by every kit (in `LayerKit`) | The kit's own |
|---|---|
| The module: pilaster 1 + panel 5, a light bay every third panel, the bay weights | Every slot's blocks |
| The shape of each bay: the recess, corbels and steps, the alcove's niche, the door | What is behind a full-cube pane: window dioramas, `FEATURE_A`, light boxes |
| `FEATURE_B`'s shelf and how many things stand on it | What the shelf and the things are |
| Each prop's box and mould (§2b) | The prop's blocks |
| Which floor blocks get the motif's litter, and how that grows with depth | What the litter is (the `GROWTH` slot) |
| Which bay each panel is, and which prop dressing puts where | Everything that is only colour: mixes, moss or cracks on the infill, which lights are out |

- **Two seeds.** The look seed is the room id plus the layer type, as before. The **shape seed**
  is the room id alone. Anything that changes collision rolls on the shape seed
  (`Painter.shapeRoll`, `Frame.shapeRoll`): bay picks, dressing, motif litter, the things on the
  shelf. A kit that rolls collision on the look seed fails the check.
- **A kit may swap a block only for one with the same collision shape.** The table in §2b lists
  the shape families.
- This narrows what a feature bay can be. If the kits start to feel alike, the way out is more
  shared shapes with kit-chosen blocks (a third feature mould), not kit-private collision.

**The re-skin check as built** (`rooms/bake/Reskin`).
- "Reachable" is taken generously, so no tool or trick finds a place the check skipped: the open
  space connected to the play volume through anything that is not a full cube.
- For every block of that space and every block touching it, the collision shape and the block's
  friction, speed factor and jump factor must equal the first skin's.
- What sits behind a full-cube pane is out of reach and free.
- A fail names the count and the first differing block, lowest first: `3 reachable block(s)
  collide differently in [onboarding] and [workshop]. First at 18,1,16: potted_flowering_azalea_bush
  (0.375 x 0.375 x 0.375) in [onboarding], lantern (0.375 x 0.5625 x 0.375) in [workshop]`.
- The bake compares shapes as baked. The game then joins stairs and panes when it stamps a room;
  GameTest `roomSkinsCollideAlike` stamps two skins of the deep specimen and compares them in the
  world, after that.
- Not covered yet: the hijack variant (§8) and physics bodies (§5a), which do not exist.

## 5a. Physics in rooms (Sable)

Sable is a big part of how rooms play (decided 2026-11-30), so the kit treats moving things as
first-class, not as an add-on. Background: [research/SABLE.md](research/SABLE.md), ROOMS §5a and
§6a, TECH §5b. The `physics` module does the work at runtime; the room kit authors, skins, checks
and reviews it.

**Rules.**

| Rule | Meaning |
|---|---|
| **Sable first** | If something in a room moves, it is a Sable body: platforms, lifts, bridges, seesaws, swinging hazards, loose cover. Pistons, block-swapping animations and teleports are the exception and need a reason. Door leaves stay as blocks |
| **Every wing uses it** | Each wing has at least one room where physics matters, and it is tool-free so any party can use it (ROOMS §5a). The wing brief names that room |
| **Every hall has a physics set piece** | Something big that moves: a lift, a drawbridge, a rotating ring |
| **Arenas default to some loose cover** | A combat room has loose crates or barrels unless its shape idea says otherwise (ROOMS §6a) |
| **Authored, never generated** | Bodies are built in the room file in their rest pose and marked. Nothing is assembled from runtime decisions |

**Physics pieces.** The kit library has ready assemblies so a room does not rebuild a seesaw from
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
  the same in every skin, because a player must know at a glance what can be grabbed or pushed.
- **Structural bodies are skinned.** A platform, plank, bridge or ring is built from `PLATFORM`,
  `METAL` and `TRIM`, so it matches the layer.
- **Mass does not change with the skin.** Each body marker carries its mass. The collision rule
  (§5) covers bodies too: same shape, same mass, same joints in every skin. Proven in M1c:
  `SableBridge.setMass` makes a wooden and an iron body behave the same (research/SABLE.md §7a).
- **"Kinematic" means driven.** Sable has no kinematic bodies for world space, so a platform is a
  normal body that `KinematicMover` steers every physics substep. It still pushes and carries
  things by contact, and it is heavy (mass 100) so cargo does not disturb it.
- The hijack pass never changes a body's blocks.

**Space for motion.**
- Every body has a **sweep volume**: everywhere it can reach. Pieces compute it; a hand-marked
  body declares it with `sweep(box)`.
- The shell treats a sweep volume as `keepClear` and makes the walls beside it `flush`, so no
  pilaster or prop can snag a moving body.
- A body may not sweep through a socket, a reset button or a spawn marker.

**Readability and safety** (combat rule 1 applies to physics).
- A moving hazard needs a telegraph: `telegraph(FLOOR)` or `telegraph(SOUND)` on the body. The
  validator fails a hazard without one.
- Ground-walking spawn markers may sit on a body that holds still: walkers path across one
  (research/SABLE.md §7a). On a body that moves they stay forbidden until a playtest of fights on
  the playground shuttle says otherwise. Air and turret markers may (ROOMS §6a).
- A room lists the Act 2 events it allows: `allowsEvent(FLOOR_DROP)`, `LOW_GRAVITY`, `SHOVE_ALL`.
- Budget: at most 12 dynamic bodies per room and 64 blocks per body. Kinematic bodies are
  counted separately. Bodies sleep until the party enters.

**Reset.** `reset()` removes the room's bodies, restamps the reset box, and assembles the bodies
again from the template (§4d). No physics state can make a room unsolvable.

**Checking and review.**
- The bake checks the static rules: budget, each body connected, sweep volumes clear, telegraphs,
  spawn rules, equal bodies across skins.
- `gradlew roomSim -Proom=<id>` runs the room in a GameTest for 30 seconds with nobody in it. It
  fails if a body leaves the room's bounds or its sweep volume, or if the body count after a reset
  differs from the template.
- The sim writes body positions at 0, 5, 15 and 30 seconds into the report, and the plan render
  draws bodies, joints, paths and sweep volumes. An agent can see what moved without watching.
- Photo mode takes its shots at two moments of a path, so a screenshot shows a platform at both
  ends of its travel.

**As built (step 5b, 2026-12-01).**

| Part | What exists |
|---|---|
| Markers | `body`, `joint` (a hinge to the world) and `path` (a shuttle between two offsets) are entries in the room's metadata like any other marker. A body marker carries its box, `motion`, `mass`, block count and sweep volume |
| Pieces (`rooms/def/Phys`) | `crate`, `crates` (a stack), `weight`, `looseCover`, `lift`, `shuttle`, `seesaw`. The rest of the table above is not built |
| Loose objects | Oak planks (mass 0.5: Tool Use lifts it, walking pushes it) and an iron block (mass 3: drag or slow push only). **Stand-ins**, placed with `block()` so they are the same in every skin. Blocks of our own come later |
| A lift's deck | Replaces the floor blocks it stands in, so walking on is level. It runs from 0.05 above its rest pose to its full rise. A shuttle's deck stops 0.2 short of each dock |
| A seesaw | The plank is the **top** half of its blocks, half a block clear of the pin. Lying on the pin it could not tilt (found by `roomSim`) |
| `BodyAssembler` | Builds every body right after a room is stamped: the non-air blocks in the marker's box (the bake's invisible lights are skipped), then mass, hinge, path. Tracked in `PhysicsRegistry` under the room's owner string |
| Reset | `RoomReview.reset`: bodies out, the room stamped again, bodies built again. On the review pad only (the **Reset room** button, and a room's own stone button). Rooms in a run get it with controllers (§4d) |
| Sweep volumes | Dressing stays out of them. The bake fails anything solid inside one that is not the body or a block the piece allowed (a seesaw's pin). `flush` walls are not built: a pilaster in a sweep volume is a bake failure to fix by moving the piece |
| `route` | A lift and a shuttle tell the reachability check where a rider gets to. A puzzle that is solved by moving a crate marks the climb by hand |
| Bake checks (`rooms/bake/PhysicsChecks`) | Names unique; joints and paths name a body; each body has blocks, at most 64, in one connected piece, inside the play volume, with a mass; no block in two bodies; at most 12 dynamic bodies; a driven body has a path and a hinged or driven one a sweep volume; sweep volumes clear of blocks, floor markers and sockets; no ground spawn on any body; bodies, joints and paths identical in every skin. Warns if a loose body rests on nothing |
| `roomSim` | GameTest `roomPhysicsSim`: every baked room with bodies, first skin, 30 seconds, chunks forced. Fails if a body vanishes, leaves the room, leaves its sweep volume (one block of slack), a driven body does not get to the far end of its path, or the bodies are not all back after a reset. Writes `sim.txt` beside the bake's report: centre, distance moved, speed and tilt of every body at 0, 5, 15 and 30 seconds |
| The plan render | Body boxes in magenta (driven ones violet), sweep volumes as a thin outline, hinges as a magenta dot |

- **Not built:** telegraphs and hazards, `allowsEvent`, sleeping until the party enters, photo mode
  at two moments of a path, joints between two bodies, walker spawns on a body that holds still
  (the bake refuses a ground spawn on any body for now).
- **The budget counts every loose crate.** The lift arena's nine cover spots, three of them stacked
  two high, are exactly 12 bodies. If arenas want more loose cover than that, raise the budget
  after measuring; do not weld crates together.

**The three test rooms** (TECH §9, M1c slice 4), all in both skins:

| Room | What it tests | How it is solved |
|---|---|---|
| `dev/phys_push` (puzzle, tool-free) | Pushing a body by walking; a hinged body | The ledge is 3 up, one more than a double jump. Push the crate to the ledge's face and climb it. A seesaw with a crate on its far end is meant as a second way up |
| `dev/phys_tool` (puzzle, needs `tool_use`) | Grab, carry, stack, drag | The ledge is 4 up: two crates stacked. The crates stand on pillars too high to jump onto, so only Tool Use gets them. An iron cube that can only be dragged is the other possible bottom step |
| `dev/phys_arena` (combat) | Loose cover in a fight; a lift with riders; `looseCover` | A lift is the only way up to the gallery where the turret markers and a hidden chest are |

**Connectors and gates.** The Onboarding lift (§7d) becomes a real kinematic platform once
platforms with riders are proven in M1c. Connector pieces may carry a physics piece of their own
(a shuttle platform across a gap) under the same rules.

## 6. Central halls

**The Onboarding hall is handcrafted (user, 2026-11-30).** Layer 1's central room is not generated
by the room kit: it is a huge connecting area built by hand. The kit still gives it what makes it
part of the layer: the same slots and door frame at its wing gates, its station and wing-anchor
markers, and the hall checks below.

**Claude builds it in code (user, 2026-11-30).** "Handcrafted" means every part is placed on
purpose in a bespoke file, in the main session, not delegated to a room agent and not run through
the shell generator. The user then edits it in-game and the changes come back as patches (§10).
The tools in the table below are what that file is written with.

A hall is a bespoke file (`rooms/content/hall/OnboardingHall.java`) on the same canvas and bake.
It skips the automatic shell and calls kit pieces directly:

| Tool | Use |
|---|---|
| `kit.wallRun(from, to, height)` | Skin any line as a wall with the kit's rhythm: pavilions, gate houses, retaining walls |
| `kit.floor(mask, pattern)` | Lay a kit floor over any shape: plazas, paths |
| `kit.bay(role, at, facing)`, `kit.prop(role, at)` | Place single pieces |
| `Shell.room(...)` | Run the normal shell for an enclosed part of the hall (the shop, a gate house) |
| `Terrain.plateau(...)`, `cliff`, `field`, `basin`, `shaftWall` | Sculpt seeded terrain from the kit's `BACKING` and `GROWTH` slots |

- **Open halls are bounded by a pit volume.** A fall follows the pit rule: damage and a respawn on
  the nearest authored ledge. Barrier blocks are a last resort.
- **Stations.** A hall must mark: entry, monument (three wool slots), three wing gates, the
  Guardian seal and fight area, shop, Reroll Shrine, big chest, and at least one secret.
- **Sightline check.** The validator casts rays from the entry marker to each wing gate and to the
  seal. If one is hidden, the hall fails. That is the Zelda rule from ROOMS §2a, checked by code.
- **Stages.** What changes when a wool is placed is authored as `stage("wool_1", b -> …)`. Each
  stage is baked as a small delta structure and stamped by the hall's controller.
- **The Onboarding hall** is the plateau top. Its wings are lab sublevels inside the plateau, one
  per depth, reached by lift (§7). A real vista is possible here because the hall is the outside.

## 7. Layout, connectors and the party gate

### 7a. Wings are sealed (decided 2026-11-30)

- A wing room has no outside. It is never seen from the hall and it never shows the real world
  through a window.
- Each layer type has a **wing zone**: where its wings are placed so the hall cannot see them.
  Onboarding's is inside the plateau, under the hall.
- **Views are faked.** A `WINDOW` bay and a `vista(face)` wall are glass in front of a lit diorama
  built in the service depth: a sky panel, a cliff face, a booth.
- **Vista connectors** are the main place for a big view: a glazed gallery corridor with a deep
  authored diorama. A wing gets at most one.

### 7b. Placing a wing

1. The hall declares, for each gate, a **wing anchor**: a position and heading inside the wing zone.
2. Rooms are chained from the anchor in authored order. Each room is rotated in 90° steps so its
   `in` socket faces the previous `out`. Rooms are never mirrored.
3. A connector joins each pair. The layout tries the default straight piece first, then the others.
4. Each placement is checked for overlap against the hall and everything placed so far. On a
   clash the layout tries another connector, then a longer one, then another alternate room.
5. A GameTest runs `layer gen` over many seeds and fails if any offered wing combination cannot
   be placed.

A room that must not turn (a vista that has to face a certain way) sets `rotatable(false)`.

### 7c. Connector pieces

Baked per kit, like rooms, and skinned by the same shell:

| Piece | Use |
|---|---|
| `straight` (5 and 9 long) | The default |
| `turn_left`, `turn_right` | Change heading |
| `stairs_up`, `stairs_down` | Change height by 4 |
| `vista` | The view gallery (§7a) |
| `gate` | The party gate chamber |
| `lift_top`, `lift_bottom` | A paired lift car (kits that use lifts) |
| `cap` | Seals an unused socket |

### 7d. The party gate

- The gate is the first connector of every wing. Its controller counts party members inside its
  volume (ghosts count) and shows "Waiting for players 2/3" on the action bar.
- When everyone is in, the leaf behind them shuts and the leaf ahead opens. The Guardian's seal
  uses the same controller.
- **A kit chooses how its gate travels:**

| Gate type | How it works | Used by |
|---|---|---|
| Walk | A chamber between the hall and the wing | Layer types whose wings sit beside the hall |
| Lift | Two paired cars. Doors shut, a two-second ride, then each player is moved to the same spot in the other car | Onboarding |

- The lift moves players by teleport in v0. The wing is still placed under the hall, so the map
  stays truthful and a real Sable lift can replace the teleport later.
- **Return shortcut.** The capstone's `return` socket leads to a return connector. With a lift
  kit that is a second car paired with the wing's gate car, which now runs both ways. With a walk
  kit the wing must be authored to end near the hall; that rule gets written with the first walk kit.

## 8. The hijack pass

A bake-time transform, so a hijacked room is reviewed like any other. Each (room, layer type)
gets a second structure, the `hijack` variant.

| Operator | Effect |
|---|---|
| Infection | Seeded points spread sculk veins over floors and swap wall infill for sculk (and blackstone at the fringe), fading with distance. The frame stays: sculk panels in the layer's own frames is the look (user's reference, 2026-11-30; §2c-1) |
| Lights | Some fixtures go dark or change to the kit's hijack light |
| Props | Dressing is swapped for the kit's broken versions |
| Signs | Sign and book text switches to the "other hand" translation keys |
| Depth | Corruption grows with `depth`, so it gets worse toward the capstone |

- **It never changes collision in the play volume.** Sculk veins don't collide and every swap is
  cube for cube. The collision rule in §5 covers the hijack variant too.
- **"A room stamped wrong"** is a layout step, not a block transform: one room per hijacked layer
  is placed turned over or misaligned. Only rooms with an authored `inverted` variant can be
  chosen. That is M5 work.
- The Pacer's hostile settings and the lying minimap are separate (AI doc §2, HUD §3.4).

## 9. Bake, validation and review

### 9a. Outputs

| Output | Where |
|---|---|
| Structure | `data/killclaude/structure/room/<layer>/<room_id>.nbt` (and `<layer>.hijack/`) |
| Metadata | `data/killclaude/kc_room/<room_id>.json`: the ROOMS §1 fields, plus marker positions, sockets, bounds per skin, physics counts |
| Map PNG | `assets/killclaude/textures/gui/map/rooms/<layer>/<room_id>.png`, 1 px per block, one per floor level (HUD §3.1) |
| Review folder | `build/room-review/<layer>/<room_id>/` (not shipped) |

Generated files go under `src/generated/resources/` and are committed, so a normal build does not
need a bake.

- The bake is a datagen provider (`rooms/bake/RoomBake`), run by `gradlew roomBake`. It takes about
  10 seconds for the two specimen rooms.
- It writes its files itself. Datagen's own output folder is a throwaway under `build/`, because
  datagen deletes every file there that it did not write through its cache in the same run, which
  would wipe the other rooms on a one-room bake.
- A room removed from `RoomIndex` leaves its old files behind; delete them by hand.

The review folder holds:

| File | What it shows |
|---|---|
| `report.json`, `report.txt` | Every validator check with pass, warn or fail, then each wall's bay sequence in text and a block count |
| `plan.png` | Top-down plan at 12× with sockets and zone names drawn on (markers and the critical path later; one per level later) |
| `elev_<north\|east\|south\|west>.png` | A flat view of the walls on each side, seen from inside. Bay rhythm problems show here first |
| `section_x.png`, `section_z.png` | Cuts through the middle of the room, for heights and split levels |
| `shot_<camera>.png` | Real screenshots (§9c) |
| `skins.png` | Every skin of the room in one picture: a row per skin, its north and south elevations side by side. The same file is written into each skin's folder **(built; a version from real screenshots is not)** |

### 9b. Validator

| Group | Checks |
|---|---|
| Sockets | On a wall face, 3×4 clear, floor in front, door frame fits |
| Markers | Counts fit the room type: spawns in a combat room, a reset button in a puzzle room, two hint keys |
| Reachability | A walk-and-jump flood fill from `in` reaches `out`, the reset button and every non-hidden chest. Moves in `requires` widen the flood. A hidden chest is off the critical path |
| Kit rules | Only slot blocks, mechanism blocks and our own blocks. No reserved colours. No gravity blocks or loose fluids |
| Re-skin | The collision rule (§5), across all skins and the hijack variant: everything reachable |
| Light | No walkable block under the kit's light floor unless the room set a mood |
| Physics | At most 12 dynamic bodies, 64 blocks each, each body connected and inside the bounds. Sweep volumes clear, hazards telegraphed, no walker spawns on moving bodies, bodies equal across skins. `roomSim` adds the 30-second run and the reset count (§5a) |
| Construction | A route exists within the block budget (ROOMS §5) |
| Identity | `unique(...)` is set, and no two rooms in a wing share the same footprint |
| Halls | Stations present, sightlines clear (§6) |

**Built so far:** identity, sockets, markers, reachability, kit rules, light, re-skin (across
skins; §5 says how) and physics (§5a "As built" lists the checks; telegraphs are not checked).
The rest of the table arrives with its step.

**Reachability as built** (`rooms/bake/Reach`). A flood fill over the blocks a player can stand
on, from the `in` socket.
- A move goes to a standing block within 5 blocks, up at most 2 (Double Jump, which everyone has)
  or down any distance, with a clear lane three blocks high. Without `double_jump` in `requires`:
  within 3 and up 1.
- The numbers are a little short of what a player can do, so "reachable" means reachable in play.
  "Unreachable" may only need a move the model lacks.
- A fall into a pit zone is not a move.
- Fails: another socket, a reset button, a respawn ledge or a non-hidden chest that cannot be
  reached. Warns: a pickup, a hint sign or a ground spawn marker that cannot.
- A hidden chest is not required to be reachable; the report says when plain movement gets to one.
- The path from `in` to `out` is drawn on the plan.
- Hookshot, wall kick and the rest are added as their rooms arrive. Until then those routes are
  marked by hand with `route(from, to)` (built 2026-12-01): one way, from a standing block to a
  place the flood then carries on from. The report says how many routes the flood used. A lift
  and a shuttle mark their own.

**Kit rules as built.** No block that falls, no fluid, and no block whose id starts with a reserved
colour (orange, blue, purple, cyan, red). Blocks placed with `block()` are exempt. "Only slot
blocks" is not checked: kits still use blocks of their own for features and props.

### 9c. Screenshots

- **Flat renders** (plan, elevations, sections) are drawn by the bake itself from block colours.
  They are instant and need no game.
- **Real screenshots** come from a dev-client photo mode: `gradlew roomShots [-Proom=<id>]`
  (built). Bake first. For every skin of every chosen room it stamps the room on the playground's
  review pad, flies a spectator with the HUD hidden to each camera, and saves
  `shot_<camera>.png` into the review folder: the room's own `camera(...)` markers, one from two
  blocks inside every socket (`shot_socket_<name>.png`) and one from a high corner
  (`shot_corner.png`). Three rooms and 22 shots take about a minute. The original plan read: it
  starts the client, stamps the room in a review dimension, flies each `camera(...)` plus a few
  automatic ones (from every socket looking in, and a high corner), saves the PNGs and quits. It
  uses a client window for about a minute per batch.
- **Nucleation, part 1 done** ([research/NUCLEATION.md](research/NUCLEATION.md), docs only, nothing
  run). It has a headless renderer, but it does not read binary `.nbt`, has no camera position and
  no block light. So it cannot replace `roomShots` for views from inside; it may be worth an
  isometric cutaway later. The original idea read:
- **Nucleation** ([Schem-at/Nucleation](https://docs.rs/crate/nucleation/latest)) may replace the
  client for most shots. It is a schematic engine that reads structure `.nbt` and renders PNGs
  headlessly from a resource pack. That would make real-texture shots take seconds. It is a render
  backend only: rooms are still written against the kit. It needs a short spike and a research note
  before we rely on it (§13).

### 9d. The review loop

1. An agent writes or changes a room and runs the bake.
2. It reads the report and fixes every fail.
3. It reads the renders and screenshots and fixes what looks wrong.
4. A second agent reviews the room against the wing brief (§11).
5. `/killclaude room load <id> [layer]` → the user plays it → notes → revise.

## 10. Patches and notes from the game

| Command | Effect |
|---|---|
| `/killclaude room edit <id> [layer]` | Loads the room in the review dimension in creative mode |
| `/killclaude room patch save [note]` | Diffs the room against its bake and writes `roompatches/<layer>/<room_id>.patch.json` in the project |
| `/killclaude room note <text>` | Saves a note with the player's position and the block they are looking at |
| `/killclaude room markers` | Shows the room's markers |

- A patch entry is a position, the block the bake had there, and the new block.
- The bake applies patches after dressing and lists them in the report.
- **Patches are an inbox** (decided 2026-11-30). Whoever next works on the room folds each patch
  into the kit or the room file and deletes it. A one-off piece of decoration may stay as a patch.
- If the bake's block at a patched position has changed, the patch is **stale**: the bake warns
  and does not apply it.
- A patch that changes the play volume has to pass the validator like any other change.

## 11. The agent harness

Rooms are written by coding agents at development time (ROOMS §8). The kit is built so that any
agent with a shell can do the whole loop: Claude Code, Antigravity with Gemini, or another.
Existing Minecraft build tools were looked at and don't fit: they emit raw block lists or drive a
bot in a live world, with no kit, sockets, markers or validation.

**Everything is a command with file outputs.** There is no MCP server; one could wrap these later.

| Command | Does |
|---|---|
| `gradlew roomNew -Pid=wing/<wing>/<nn>_<name>` | Scaffolds a room file from the template and adds it to `RoomIndex` |
| `gradlew roomBake [-Proom=<id>] [-Player=<layer>]` | Bakes, validates and writes the review folder. Exit code is non-zero on a fail **(built)**. `-Player` writes one skin's files and skips rooms without that skin; every skin is still built in memory, so the re-skin check runs |
| `gradlew roomShots [-Proom=<id>]` | Real screenshots into the review folder **(built)** |
| `gradlew roomSim [-Proom=<id>]` | Runs the physics of every baked room that has bodies (or one) for 30 seconds and writes `sim.txt` into the review folder **(built)**. It is one of the game tests, so the others run with it: about five minutes. Bake first |
| `gradlew roomCheck` | Bakes everything and runs the layout GameTest |

**What an agent reads:**

| File | Contents |
|---|---|
| `AGENTS.md` (repo root) | Points to this doc and the authoring guide. Antigravity and other agents read it; `CLAUDE.md` covers Claude |
| `docs/ROOM_AUTHORING.md` | The how-to: API reference, the rules in §5, a worked room, common validator failures |
| `docs/rooms/<wing>.md` | The **wing brief**: the idea, the four steps (ROOMS §4a), what each room must do, and a status table |

**Roles (decided 2026-11-30).**
- **Who writes what (user, 2026-11-30).** The kit, the shell generator, the validator and the wing
  briefs are written in the main session. Once those exist (step 8), rooms are written by cheaper
  Opus agents, each from a wing brief, and checked by the validator and a reviewing agent.
- Any agent may write any kind of room or connector, and any agent may review.
- The validator is the hard gate. Nothing that fails it is merged.
- A room is reviewed by an agent other than the one that wrote it where possible. The reviewer
  reads the brief, the report and the pictures, and writes its verdict into the wing brief.
- Kit and shell changes affect every room, so they re-bake everything and need `roomCheck` to pass.
- The user's playtest is the last word.

| Room status | Meaning |
|---|---|
| `draft` | Written, may not pass |
| `valid` | Passes the validator |
| `reviewed` | A second agent has approved it against the brief |
| `played` | The user has played it and it stands |

## 12. Build order

Ends at the M2 goal: the Onboarding hall plus one wing.

| # | Step | Shows that |
|---|---|---|
| 1 | Canvas, `.nbt` writer, datagen bake, `/killclaude room load` **(done)** | A box written in code can be stamped and walked in |
| 2 | Onboarding kit v0 (slots, wall recipe, four bays, floor, ceiling, light) and the flat renders **(done)** | The kit reads as a lab |
| 3 | Shell generator: rectangles, then zones and the other shapes. A **specimen room** shows every bay and prop **(done; octagon, circle and ellipse are written but no room uses them yet; first look done 2026-11-30, see §0)** | First look review with the user |
| 4 | Photo mode screenshots. Nucleation spike alongside **(done: `roomShots`; the spike is docs-only so far)** | Agents can judge looks |
| 5 | Bespoke API, markers, metadata, validator v0. The M1 arena rebuilt as a room **(done; playtested 2026-11-30 and made smaller, 47 wide)** | Parity with what already plays well |
| 5b | **Physics in the kit:** body, joint and path markers into `BodyAssembler`, the first physics pieces (crates, loose cover, platform, seesaw), sweep volumes, `roomSim`. The three M1c test rooms rebuilt as kit rooms **(done 2026-12-01; §5a "As built"; not played yet)** | Sable rooms can be authored, reset and checked like any other |
| 6 | Rough second kit (Workshop greybox) and the collision rule **(done 2026-11-30: §2e, §5; every dev room bakes in both skins and passes the re-skin check)** | Re-skin works |
| 7 | Sockets, connector pieces, party gate, lift, wing chaining, `layer gen` | A chain of rooms can be walked as a party |
| 8 | `roomNew`, `AGENTS.md`, `ROOM_AUTHORING.md`, the Hookshot wing brief | Another agent can write a room unaided |
| 9 | **The Hookshot wing:** four rooms, its tool item, the wool. At least one room uses physics, such as grappling to moving platforms | Is a wing fun? |
| 10 | **The Onboarding hall:** terrain, stations, monument, lifts, wool stages, and its physics set piece | Does the hall work as a place to return to? |
| 11 | Patch and note commands. Map PNGs into minimap v0 | The tweak loop and the map |
| 12 | Wings two and three | The full Onboarding layer |

**Step 5b went ahead of step 7 (user, 2026-12-01: Sable is a first-class priority)** and is done.
Step 7 is next, unless the playtest of the three physics rooms asks for more pieces first.

M1c (the Sable slice) comes before M2, so step 5b builds on a proven `physics` module. If M1c
finds a Sable problem, 5b and the physics rooms wait and the rest of the order still stands.

## 13. Open items

- **The hall needs the patch loop early.** The Onboarding hall is built in code and then edited
  in-game by the user (§6), so `room edit` and `room patch save` (§10, step 11) should move ahead
  of the hall (step 10).
- **Kits have little room to differ in shape** now that the collision rule covers everything
  reachable (§5). Watch for it when the second real kit is written; the answer is more shared
  moulds, not kit-private collision.
- **The Workshop kit is a greybox** (§2e). Its look has not been designed or reviewed.
- **`skins.png` is flat elevations.** A version from `roomShots` (the same camera in every skin)
  would show more; the shots already land per skin under the same file names.
- **Props are a first pass.** Lockers are iron blocks and the monitor bank is tinted glass over
  iron. Accepted for now (user, 2026-11-30); revisit with real rooms, maybe with blocks of our own.
- **Light fill density.** Onboarding's light floor of 10 hangs about one invisible light per six
  floor blocks. Fine for now; revisit if rooms get large.
- **Nucleation, part 2: declined** (user, 2026-11-30). The experiment in
  [research/NUCLEATION.md](research/NUCLEATION.md) is not to be run; `roomShots` covers what we need.
- **Reachability's jump numbers** (§9b) are guesses on the safe side: 2 up and a 4-block gap for
  Double Jump. Measure the real ones on the playground's moves course and tighten them.
- **The arena room is 47 wide** (user, 2026-11-30: 53 was too big). Its doors are three blocks off
  centre, on opposite sides, because the middle of a 47 wall is a pilaster. A second playtest
  would confirm the size; it matters little, the room is a test piece.
- **Physics rooms are unplayed.** The three test rooms pass the bake and `roomSim`, and nobody has
  pushed a crate in one. Open until the playtest: whether pushing is controllable enough to park a
  crate at a wall, whether a tilted seesaw can be walked up, whether stepping on and off a lift
  set into the floor is smooth, and how enemies cope with loose crates.
- **Loose objects are vanilla stand-ins** (§5a). Crate, barrel and Weight Cube blocks of our own
  are still to be made; a planks block reads as "wall" until then.
- **`flush` is not built**, so a sweep volume that meets a pilaster is a bake failure, not
  something the shell fixes.
- **`roomSim` runs with every other game test.** If rooms multiply and five minutes becomes a
  nuisance, give it a run of its own.
- **Sable questions for the M1c spike**, which §5a depends on. Answered 2026-11-30; evidence in
  [research/SABLE.md](research/SABLE.md) §7a:
  - Can we set a body's mass ourselves, so skins weigh the same? **Yes** (GameTest).
  - Do players ride kinematic platforms smoothly enough for a real lift? **Carried: yes**, with no
    slip on a shuttle, a lift and a turntable (self-test, a real client player standing still).
    **Smooth enough: needs the user's playtest** on the playground's Lift button.
  - Do ground-walking enemies work on moving bodies? **Standing and riding: yes. Pathing across a
    body that holds still: yes** (GameTests). On the moving shuttle three Tokens stayed aboard and bit the player (self-test,
    one run); whether such fights are fair needs a playtest.
  - Does buoyancy work (the *Barge* room, ROOMS §5a)? **Yes**: wood floats, iron sinks (GameTest).
  - Does the hookshot hit and hold a moving body? Still open; it waits for the Hookshot item (M2b).
- **Limits M1c found, which the kit must build in** (research/SABLE.md §7a):
  - Rooms with bodies must sit within a few thousand blocks of the dimension's origin: Sable
    simulates in 32-bit floats. The layout's placement offsets have to respect this.
  - `roomSim` must force-load the room's chunks: a body in an unloaded chunk goes into storage.
  - A run dimension removes every body in it when it starts: bodies are saved with the world.
- **Stacked wings on the map.** Onboarding's wings sit under the hall, so their plans overlap.
  The map shows the level you are on; decide the details with minimap v0 (HUD §3).
- **Walk-kit return shortcuts** (§7d).
- **Reachability for tools** (§9b): how far to take the movement model.
- **Where room-authoring code lives in the jar.** It sits in `rooms` for now and is unused at
  runtime. A separate source set would keep it out of the shipped jar.
