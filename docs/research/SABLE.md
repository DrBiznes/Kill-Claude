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
| Scripted platforms (rails, rotating rings) | `KinematicContraption` added to the pipeline, or a body driven by velocity/teleport each tick |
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

Still open (need a player): bullets vs bodies, standing and fighting on bodies, pushing, `HitStop`,
body mass, kinematic platforms, buoyancy, 2+ players, Linux and macOS natives.

## 6. Not adopted

- **Create / Create Aeronautics:** not needed. Our moving machinery is our own code on the Sable API.
- **Ragdolls.** Never for players: no knock-down state (decided 2026-11-20). Enemy death
  ragdolls on Sable are a later idea. Existing ragdoll libraries for Sable on NeoForge 1.21.1 get
  their own research note when we get there, not before M2.
- **Sable: Destructive** (MIT add-on, bodies break apart on impact): interesting for Act 2 ("the
  room falls apart"), but it would make rooms impossible to reset reliably. Revisit after M2.
