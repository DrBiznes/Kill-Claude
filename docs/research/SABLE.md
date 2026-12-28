# Research: Sable physics library (2026-11-20)

Question: can we use Sable's physics sub-levels for physics puzzles, a physics tool and moving combat
arenas, without Create or Create Aeronautics?

**Decision (user + Claude, 2026-11-20): yes.**
- Sable is a **required dependency** from M1c onwards. We don't use Create, Create Aeronautics or
  any Sable add-on.
- Every call to Sable goes through our `physics` module (`physics/SableBridge`), under the
  thin-wrapper rule.

## 1. What it is

| | |
|---|---|
| Repo | github.com/ryanhcode/sable (canonical; `cakeGit/sable` is a stale fork) |
| What | Library mod that adds **sub-levels**: block structures with their own chunks, entities and block entities, sitting at a dynamic position and orientation in a normal level. Physics run on **Rapier** (Rust, native library). Adds no survival content of its own; the only user-facing part is a `/sable` command |
| Version | 2.0.7 in source (2026-11-14); 2.0.6 on Maven (2026-10-03). MC 1.21.1, Java 21, NeoForge and Fabric |
| NeoForge | Built against 21.1.228. We're on 21.1.266, so this needs checking in the spike |
| Runtime deps | Veil, bundled jar-in-jar, so players don't install it separately. **Create isn't required**: it appears only as an optional compat target in the dev setup |
| Side | Required on client and server. Dedicated server is supported |
| Maven | `https://maven.ryanhcode.dev/releases`, artifact `dev.ryanhcode.sable:sable-common-1.21.1:<ver>` (wrap it in `exclusiveContent` for `dev.ryanhcode.sable*`) |
| Compat helper | Sable Companion (`dev.ryanhcode.sable-companion`). Iron's Arms already ships it jar-in-jar, which is a good sign for running the two together |
| License | **PolyForm Shield 1.0.0** (see §4) |

## 2. API we'd use (read in source, `dev.ryanhcode.sable.api.*`)

| Need | Sable API |
|---|---|
| Turn stamped room blocks into a moving body | `SubLevelAssemblyHelper.assembleBlocks(level, anchor, blocks, bounds)` → `ServerSubLevel`; `gatherConnectedBlocks(...)` for flood-fill |
| Push, throw, launch | `RigidBodyHandle.of(subLevel)`: `applyImpulseAtPoint`, `applyLinearImpulse`, `applyTorqueImpulse`, `addLinearAndAngularVelocity`, `getLinearVelocity`, `teleport(pos, quat)` |
| Continuous forces (hover, hold in the air) | `ForceGroup` / `ForceTotal` → `applyForcesAndReset` |
| Hinges, seesaws, doors, welds | `physics.constraint`: `RotaryConstraint*` (hinge), `FixedConstraint*` (weld), `FreeConstraint*`, `GenericConstraint*` with `ConstraintJointAxis` |
| Ropes and simple boxes without building a sub-level | `physics.object.rope.RopePhysicsObject`, `physics.object.box.BoxPhysicsObject` |
| Scripted platforms (rails, rotating rings) | A normal body whose velocity we replace before every physics substep (`SableBridge.drive`, §7a). `KinematicContraption` is not for this: it is a collider carried inside another body (Create contraptions) and draws nothing |
| Our per-tick logic (hold point, damage checks) | `SablePrePhysicsTickEvent` / `SablePostPhysicsTickEvent` |
| Collisions → gameplay | `BlockSubLevelCollisionCallback`, `BlockWithSubLevelCollisionCallback` |
| Mass and centre of mass per block | `BlockSubLevelCustomCenterOfMass`, `MassData`, block physics properties (datapack) |
| Which body an entity is on | `EntitySubLevelUtil.getTrackingSubLevel(entity)` |
| Clean-up | `ServerSubLevelContainer.removeSubLevel(x, z, reason)`, `getAllSubLevels()` |
| Keep a room's bodies simulating | Force-load tickets (`addForceLoadTicket`) |

**Entities** (wiki, "Working with Entities"):
- Players and mobs standing on a moving sub-level *track* it. They move with it and are networked
  relative to it.
- Entities spawned inside a sub-level plot are kicked out to world space by default. Tags change
  this: `#sable:retain_in_sub_level`, `#sable:destroy_with_sub_level`.

## 3. How it fits our rules

- **Server-authoritative.** Physics runs on the server and clients interpolate, which matches our
  model. Our `physics` module only runs gameplay logic (grab, punt, damage) on the server.
- **Room reset and every exit route.**
  - Each sub-level we create is registered to its room in `PhysicsRegistry` (room id → sub-level ids).
  - `PuzzleController.reset()` removes the room's bodies and re-assembles them from the baked
    template.
  - Run end, wipe, disconnect and crash recovery remove every registered body. Our dimension is
    discarded anyway, but we still clean up so a run-dimension offset can be reused.
  - No physics state is saved across a server restart (a restart ends the run, TECH §8).
- **Hand-made rooms.** Physics bodies are authored: body markers in the room's metadata say
  "assemble the blocks in this box as a body". Joint markers say "hinge here, axis X". Markers are
  metadata entries, not blocks (updated 2026-11-30, [ROOM_KIT.md](../ROOM_KIT.md) §4c). Bodies are
  never generated at runtime.
- **Validator.** It checks that marked bodies are connected and under the block cap. It also runs
  the simulation headless for N seconds in a GameTest and asserts nothing falls out of the room's
  bounds.

## 4. License (PolyForm Shield 1.0.0)

- Allowed: any purpose **except providing a product that competes with Sable** or with a product
  the licensor makes with it (for example Create Aeronautics).
- We're a roguelite that depends on it, not a physics library or an airship mod, so we don't compete.
- **What we do:**
  - Depend on Sable at runtime. Players install it, and our Modrinth page lists it as a required
    dependency.
  - We don't bundle or fork it.
  - We don't ship airship-style content (propellers, lift, flight). That keeps us clearly away
    from Aeronautics.
- If we ever ship a modpack: include the license URL and any `Required Notice:` lines.

## 5. Risks

1. **Intrusive.** The README warns of "extensive mixins" and many compatibility issues. The M1c
   spike must check it against GeckoLib renderers, Iron's Arms bullets (do they hit sub-levels?),
   our HUD and `HitStop`, and our arena stash/teleport.
2. **Native library.** Rapier ships as Rust natives. We know it works on Windows (our dev machine);
   Linux and macOS (Apple Silicon) still need checking before we tell anyone else to install it.
3. **Version churn.** It's at 2.0.x with frequent releases. Pin it in `gradle.properties`, and keep
   all Sable types out of our other modules.
4. **Performance with 4 players.**
   - Budget: at most 12 dynamic bodies per room and 64 blocks per body, with a hard cap per room.
   - Bodies only simulate in the room the party is in. The rest sleep or aren't assembled yet.
5. **Readability.**
   - Physics is chaotic. Combat rule 1 (telegraph everything) still applies: moving hazards get a
     floor telegraph or a sound cue first.
   - Physics damage is capped per hit, so a stray crate never one-shots a player.

## 7. Spike findings so far (2026-11-30, Sable 2.0.6)

Checked by GameTest, the playground self-test and its screenshots; not yet by a human playtest.

- **Loads on NeoForge 21.1.266** next to GeckoLib 4.9.3 and Iron's Arms 1.2.0. The jar carries Veil,
  the Rapier natives and sable-companion 1.6.0 jar-in-jar (the same companion version Iron's Arms
  ships), so the dependency is one non-transitive line.
- **The M1/M1b smoke test still passes** with Sable installed (arena stash, enemies, Blade, bullet
  damage through the pipeline).
- **Assembly works from plain blocks**: stamp blocks, call `assembleBlocks`, and the body falls,
  tumbles and comes to rest. 38 bodies at once ran without trouble on the dev machine.
- **A hinge to the world works** (`RotaryConstraintConfiguration`, second body `null`): the seesaw
  stays on its pin when every body is thrown upward.
- **Bodies render on the client** alongside GeckoLib enemies and our HUD.
- Sable's own `/sable` command is useful for testing (`spawn jenga`, `assemble area`, `joint add`,
  `physics impulse`).
- Noise, harmless so far: `Failed to apply tag physics properties. Unknown block: create:flywheel`
  on every data load, and a few `Received a sub-level movement packet for a non-existent sub-level`
  on the client when many bodies are removed in one tick.

**Added 2026-12-01 (M1c slices 1 and 2):**
- **Sable does not let a player push a body.** A body is solid to a player like blocks are. Our
  `PlayerPush` adds the push.
- **A body's world box is `SubLevel.boundingBox()`.** With the centre velocity from
  `RigidBodyHandle` that is enough for grab targeting, shove cones and physics damage, without
  Sable's collision callbacks (which are per block type and do not report entities).
- **Setting a velocity before each substep is a good hold spring.** A held plank crate settles
  0.03 blocks from its hold point (GameTest `sableToolUse`, and the self-test with a real client).
- **A vanilla raycast that hits a body answers in the body's own block grid**, millions of blocks
  away. Line-of-sight checks must ignore hits that are not near the ray.
- **A fake player in a GameTest does not keep its rotation** between ticks; set it every tick.

Still open (need a player): bullets vs bodies, pushing feel, `HitStop`, 2+ players, Linux and macOS
natives. Mass, platforms, walkers and buoyancy are answered in §7a.

## 7a. Room-kit answers (2026-11-30, Sable 2.0.6, M1c slice 3)

How each was checked: **GameTest** means a headless test in `dev/PhysicsGameTests` that
`gradlew runGameTestServer` runs every time; **self-test** means the playground self-test, with a
real client player; **source** means read in Sable's decompiled jar.

| Question | Answer | What was observed |
|---|---|---|
| Can we set a body's mass? | **Yes** | `SableBridge.setMass` scales every block of the body by one factor through Sable's `MassTracker`, then tells the solver. GameTest `sableMassOverride`: a plank block (0.5) and an iron block (4.0) both set to 5; the same impulse then gives both 0.198 b/s, and an untouched plank block 1.98 b/s, the expected 10x |
| Do platforms follow a path and stay level? | **Yes** | GameTests `sablePlatformCarries` and `sableTurntableTurns`: a shuttle ends within 0.15 blocks of its path's end with a crate and a Token landing on it; a turntable at 1 rad/s reads yaw 3.000 after 3 s, drifts 0.003 blocks after a sideways kick of 3 b/s, tilt 0 |
| Do loose bodies ride a platform? | **Yes, with slip** | Same GameTest: a crate on a deck that accelerates to 6.3 b/s travels 7.3 of the deck's 8 blocks. Friction carries it; hard starts slide it |
| Do our enemies stand on a moving body? | **Yes** | Same GameTest: an idle Token stays on the deck for the whole run, on the ground, and Sable reports it as tracking the body |
| Do our walkers path on a body? | **Yes** | GameTest `sableWalkerOnBody`: a Token 9 blocks from a player on a 13-block deck (so the path navigator, not direct steering, has to find the way) crosses it and bites. Tested on a body that holds still |
| Does buoyancy work? | **Yes** | GameTest `sableBuoyancy`: in water 4 deep a plank block comes to rest with its centre 0.02 below the surface; an iron block sinks to the floor. The native library has its own `buoyancy.rs`; fluids are sent to it as fluid colliders |
| Do players ride platforms? | **Yes, they are carried. Feel needs a playtest** | Self-test, real client player standing still for 5 s on each platform: shuttle carried 10.12 of the deck's 10.12 blocks, lift 7.94 of 7.94, turntable 3.81 blocks around its centre; slip 0.00 on all three, on the ground and tracking the body throughout. Not checked: walking, jumping and shooting while riding, camera smoothness, getting on and off at the docks, standing under a lift as it comes down, a second player |
| Do walkers fight on a *moving* body? | **Yes, in one run. Fairness needs a playtest** | Self-test: three Tokens dropped on the moving shuttle next to the player stayed on the deck, closed to 0.1-1.1 blocks and bit the player from 20 to 12 HP in 8 s. One Token was off the deck at the end. Loose crates dropped on the shuttle: 3 of 3 still aboard after 8 s, deck tilt 0 |

**How platforms work.** Sable 2.0.6 has no kinematic body for world space. A platform is an ordinary
body: before every physics substep `KinematicMover` asks `SableBridge.drive` to set the velocity
that puts the body on its path at the end of the substep (gravity taken out, turned to stay level).
Riders and cargo are carried by contact, as on any body. Platforms are set to mass 100 so cargo
barely nudges them inside a substep.

**Things the room kit has to respect** (found while testing):

1. **Physics is 32-bit, in world coordinates.** The test server builds its structures millions of
   blocks out; there a body's X and Z snapped to whole blocks and a platform with speed 13 b/s did
   not move. At 100,000 blocks the step is about 0.008. Keep every room that has bodies within a
   few thousand blocks of the dimension's origin: run-dimension offsets for rooms must be small.
2. **A body is put into storage when its chunk unloads**, and its id then answers "gone". Rooms the
   party is in are loaded anyway; anything simulated with nobody near (`roomSim`, a room being
   prepared) needs its chunks forced or Sable's force-load tickets.
3. **Bodies are saved with the world.** `PhysicsRegistry` is memory only, so after a restart old
   bodies are strays and a platform is a loose deck. Whoever owns a dimension removes all bodies in
   it on start (the playground does; run dimensions must).
4. **Impulses are in the body's own frame**, velocities in world space. The bridge converts.
5. **Sable steps physics twice per game tick by default** (`sub_level_substeps_per_tick`, server
   config). Our pre-physics listener runs once per substep.
6. **Default block masses come from Sable's block tags** (`#sable:light` 0.5: planks, logs, slabs;
   normal 1; heavy 2; an iron block measured 4). Our own blocks can get a mass from a datapack file
   under `data/<ns>/physics_block_properties/`, but the kit does not need that: body markers carry
   a mass and `setMass` applies it.
7. **A mass override is lost if Sable rebuilds the body's mass**, which it does when it recovers a
   body from a broken physics state or loads it from disk. We never load bodies from disk (point 3).

8. **What Sable collides with is the block's collision shape,** cut to its own block, as boxes. A shape of a few boxes is round enough to roll, but each step costs a barrel speed, so `physics/toys/Barrels` gives most of it back.
9. **An entity can live in a body's own grid** (tag `sable:retain_in_sub_level`): then it moves exactly with it on both sides, and a player riding it sees the world tilt with the body.
10. **A body that was in storage comes back** with its chunk, minutes later, on top of a new one. Whoever builds bodies again must first remove strays by name.
11. **Sable's rope** (`RopePhysicsObject`, checked 2026-12-28 by the tests in `physics/rope`): every piece is one block long whatever points you give it, only the first can be shorter
    (points half a block apart made a rope twice as long). It holds a weight of 0.5 as well as one of 30, and pulls one body behind another. It collides, also with the body it is tied to:
    with a thickness of 0.08 light bodies wound themselves up in it, so ours is 0.001. It must not start inside a floor or a body. It has no call to push it, so a person can't brush it aside: that part is ours, on the client.

## 6. Not adopted

- **Create / Create Aeronautics:** not needed. Our moving machinery is our own code on the Sable API.
- **Ragdolls.** Never for players: no knock-down state (decided 2026-11-20). Enemy death
  ragdolls on Sable are a later idea. Existing ragdoll libraries for Sable on NeoForge 1.21.1 get
  their own research note when we get there, not before M2.
- **Sable: Destructive** (MIT add-on, bodies break apart on impact): interesting for Act 2 ("the
  room falls apart"), but it would make rooms impossible to reset reliably. Revisit after M2.
