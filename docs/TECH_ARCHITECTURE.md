# Tech Architecture (v0.3)

## 1. Platform

- **NeoForge, Minecraft 1.21.1, Java 21.** Chosen because it is where most large survival modpacks
  are and where my API knowledge is most reliable. Porting to 26.x later is possible; keep
  version-specific code behind thin wrappers.
- **GeckoLib** for animated entity models (authored in Blockbench).
- **Iron's Arms 'n Artifice** (required, `1.21.1-1.2.0`, plus its own dependency irons_lib) is our gun
  framework. Every run gun is built on it: its seven guns as base frames, modifier sets we bake in, and
  our own guns on its API. Its modifier screen is closed in runs (COMBAT §2.2, decided 2026-11-30).
  We ship none of its files. Iron's Spells 'n Spellbooks was evaluated and rejected; spells are ours.
  See [research/IRONS_MODS.md](research/IRONS_MODS.md). Pin its version in `gradle.properties` and keep
  every call to it behind `combat/gun/ArtificeBridge` (thin-wrapper rule).
- **Sable** (required since 2026-11-30, `dev.ryanhcode.sable:sable-neoforge-1.21.1`, pinned at `2.0.6`
  in `gradle.properties`, Maven `maven.ryanhcode.dev/releases`) is our physics engine. It provides sub-levels (moving block
  bodies on Rapier) for physics puzzles, the Tool Use tool and moving arena parts.
  - We don't use Create, Create Aeronautics or any Sable add-on.
  - Every call goes through `physics/SableBridge`.
  - PolyForm Shield license: we depend on it and never bundle or fork it.
  - See [research/SABLE.md](research/SABLE.md).
- No other gameplay dependencies without a research note in `docs/research/`.
- Required on both client and server (custom HUD, models, renderers). We register no keybinds; Iron's Arms' own Reload/modifier keys are the allowed exception (COMBAT §2).
- Mod id: `killclaude`.

## 2. Modules (packages)

| Package | Responsibility |
|---|---|
| `invite` | Playtime timer, chat consent flow, portal entity, admin commands |
| `world` | Hub and run dimensions, room stamping, cleanup |
| `isolation` | Inventory/state stash and restore, outside-gear blocking |
| `run` | Run state machine, party, layers, difficulty clock, revive |
| `layout` | Layer type and wing selection, hall-and-wing placement, validation |
| `rooms` | Layer kits, shell generator, room builder API, baked templates, metadata, puzzle controllers |
| `combat` | Stats, damage pipeline, triggers, statuses, weapons, abilities, tools |
| `physics` | Sable bridge, body registry per room, assembly from markers, kinematic paths, grab/launch, physics damage |
| `items` | Passive item registry, proc handlers |
| `enemy` | Entities, AI goals, projectile patterns, spawning what the Pacer asks for |
| `director` | The Pacer: intensity tracking, pacing states, wave timing, pickup and loot rolls, knobs and profiles, telemetry. Plain code, no model calls |
| `ai` | Providers, prompt builders, schemas (including Pacer knobs), budgets, fallbacks, memory, personas |
| `meta` | Unlocks, challenges, per-player save data |
| `client` | HUD, effects, damage numbers (no keybinds of our own) |
| `net` | Custom payloads |

## 2a. Models and animation (GeckoLib + Blockbench)

- All custom mobs, the boss, modelled projectiles and animated held weapons use **GeckoLib**.
- Authoring: Blockbench with the **GeckoLib Animation Utils plugin**, driven through the Blockbench MCP
  where possible. Export as a GeckoLib Animated Model.
- MCP: the `blockbench` server in `.mcp.json` points at `http://localhost:3000/bb-mcp`
  ([jasonjgardner/blockbench-mcp-plugin](https://github.com/jasonjgardner/blockbench-mcp-plugin)).
  Blockbench must be open with the plugin loaded.
- Files per entity, under `assets/killclaude/`:
  - `geo/entity/<name>.geo.json` — model
  - `animations/entity/<name>.animation.json` — animations
  - `textures/entity/<name>.png` — texture (plus `<name>_glowmask.png` for emissive parts)
- Standard animation set every enemy must have, with fixed names so code is uniform:
  `idle`, `move`, `telegraph_<attack>`, `attack_<attack>`, `hurt`, `death`, `spawn`.
  Telegraph animation length **is** the telegraph time in the combat rules, so timing is tuned in one place.
- Animation triggers are sent from the server (`triggerAnim`) so all clients see the same wind-up.
- Projectiles use small GeckoLib models with a looping spin and an emissive layer in the colour-language colour.

## 3. Dimensions

- `killclaude:hub` — void world, one pre-built Lobby structure. Adventure mode, no mob spawns, no block changes.
- `killclaude:run` — void world. Each run stamps its layers at a fresh offset; chunks from the last run
  are discarded when the run ends. One active run per server.

## 4. Isolation

- **Hub:** survival inventory stays on the player, untouched.
- **Entering a run:** snapshot inventory, armour, offhand, XP, health, hunger, effects → player data
  attachment → clear → give run kit. The run inventory is a full vanilla inventory (hotbar, main,
  armour, offhand) that players use freely. Restored on leaving the run by any route (win, wipe, disconnect, crash).
  The snapshot is written to disk immediately so a crash cannot eat items.
- **Other mods' slots** (Curios, Accessories, backpacks): never touched. Inside the run dimension:
  - strip attribute modifiers and effects that do not come from `killclaude`,
  - cancel item use / block interaction for non-`killclaude` items,
  - explicit compat hooks for Curios and Accessories to suspend their slots.
  Arbitrary mods can add power in ways we cannot see, so this is best-effort with a compat list. **Risk item.**
- **Positioning:** the mod is presented and supported as a **total conversion**. Dropping it into an
  existing modpack is unofficial: we try (Curios/Accessories suspension, attribute stripping) but do not
  advertise or promise it. The mod page and a first-launch message tell players to use a copy of their
  world, or at minimum make a backup first.
- Vanilla damage and XP are disabled in the run dimension; combat uses our own pipeline.
- **From M1b, vanilla hunger and natural regen are on in combat zones.** This replaces the M1 contract
  rules that pinned food at 17 and cancelled every `LivingHealEvent` that wasn't `CombatApi.heal`.
  Natural regen and food heals are allowed.
- Vanilla potions are removed from run loot. Our healing items call `CombatApi.heal`.
- **Armour:** worn armour points become a `DAMAGE_REDUCTION` modifier on the `StatSheet`. Our damage
  type still bypasses vanilla armour maths. Our armour sets add their stat modifiers and set bonuses
  the same way.
- **Inventory passives** (accessories and passive items) are found by scanning the inventory on
  change (`items` module). The scan rebuilds the item's `StatSheet` modifiers and trigger handlers,
  with diminishing returns per duplicate.
- **Building:** run dimension players are in adventure mode. The Build Kit uses the vanilla
  `can_break` / `can_place_on` item components with our block tags. Room reset tracks placed blocks.

## 5. Combat pipeline

```
input (held item LMB/RMB, movement combos) → action (weapon/spell/tool/move) → hit detection → DamageEvent
      → attacker modifiers → triggers (on-hit, on-crit…) → defender modifiers
      → apply → statuses → feedback packet (numbers, hit-stop, sound)
```

- Server-authoritative. Client predicts only its own animations and movement (double jump and the combo moves).
- Stats live in one `StatSheet` per player, rebuilt when items change.
- Items are data plus small handler classes registered against triggers. Proc chains carry a
  coefficient and a depth cap so loops cannot run away.
- Enemy projectiles are lightweight entities driven by pattern scripts (ring, spiral, aimed, wall-with-gap).

### 5a. Weapons, guns and spells (M1b plan)

Code lives in subpackages of `combat`, each with a `client/` subpackage where needed:

| Package | Contents |
|---|---|
| `combat/gun/**` | Iron's Arms integration: `ArtificeBridge`, our gun and modifier registrations, bullet-damage conversion, ammo rules, aim clamp |
| `combat/weapon/**` | Our own weapons: Blade (moved from `combat/kit`; the Repeater was removed 2026-11-30), Chakram, Gauntlets, Hammer, and the charge/beam guns Iron's Arms can't express |
| `combat/spell/**` | Wands, spellbooks, scrolls: `SpellDef` (school, cast type, numbers) + handler per spell |
| `run/kits` | Starting item sets (`StartingSet`). There are no classes (COMBAT §2.1) |
| `combat/arsenal/**` | Shared input path for our own weapons and spell items (`ActionItem`), delayed-hit queue |
| `combat/thrown/**` | Chakram and grenades |

- **Gun builds.** A build is a gun stack with a modifier set written by us, plus a name, lore and
  rarity. Builds are data (`GunBuild`: frame id, modifier ids, name key, rarity) resolved through
  `ArtificeBridge`.
- **Modifier screen locked.** `PlayerContainerEvent.Open` for `GunModifierMenu` is closed in every
  combat zone and run dimension, with no "room clear" exception. Modifier items are in no loot table.

- **Bullet damage.** In a combat zone a `LivingIncomingDamageEvent` handler runs at higher priority
  than the zone rule. It catches `irons_artifice:bullet`, cancels it and re-issues it as
  `Combat.api().damage(DamageEvent)` (attacker = bullet owner, direct = bullet, kind RANGED). Stats,
  crits, triggers, hit-stop and damage numbers then apply to guns.
- **Aim.** We clamp Iron's Arms' client-sent fire direction to the server-side look (small tolerance)
  in combat zones.
- **Spell items.**
  - Wands use vanilla `ItemCooldowns`, so the hotbar shows the sweep for free.
  - Spellbook charges are an item data component shown through the item bar, refilled by `ON_ROOM_CLEAR`.
  - Scrolls are stackable consumables.
  - All casting is server-side on use. Only animations are client-side.
- **Triggers.** New triggers `ON_SHOT`, `ON_RELOAD`, `ON_EMPTY` come from Iron's Arms events
  (`GunShootEvent.Post`, reload result, empty magazine). `ON_CAST` comes from our spell items.
- **Passive items → guns.** Use Iron's Arms attribute modifiers where an attribute exists, otherwise
  `ComposeShotEvent` / `BulletImpactEvent`.

**M1 contract and design calls:** see [m1/CONTRACT.md](m1/CONTRACT.md) (HP on vanilla health,
pipeline-only damage in combat zones, weapons as items, arena stash, module ownership).

### 5b. Physics (M1c plan)

| Class (in `physics`) | Job |
|---|---|
| `SableBridge` | The only class that imports `dev.ryanhcode.sable.*`. It assembles, removes, applies impulses and forces, adds joints, and answers "which body is this entity on?" |
| `PhysicsRegistry` | Maps an owner string (room id; `playground/...` today) → body ids. Removing an owner removes its bodies, those of owners under it, and stops their platforms. Memory only |
| `BodyAssembler` | Reads body, joint and path markers from a stamped room and builds the bodies through the bridge: blocks into a body, mass, hinge, path. `remove` takes a room's bodies out again (built 2026-12-01) |
| `KinematicMover` | Drives authored platforms along paths, before every physics substep. A path is a function of time (`shuttle`, `turntable`, `hold`); the platform is a normal body steered by `SableBridge.drive`, because Sable has no kinematic bodies for world space |
| `GrabController` | Tool Use's server-side hold spring, launch and shove (COMBAT §2.7a). The hold runs before every physics substep, after the platforms |
| `ToolUseItem` | The item: an `ActionItem` that maps RMB and LMB onto `GrabController`. Registered by `PhysicsModule` |
| `PhysicsDamage` | Every game tick: a fast loose body overlapping a living entity becomes a capped `DamageEvent` (kind `PHYSICS`), credited to whoever launched, shoved or holds it. It polls boxes; Sable's collision callbacks are per block type and do not report entities |
| `PlayerPush` | Every game tick: a walking player puts a small impulse into each light body in the way. Sable makes bodies solid to players but does not let players move them |
| `PhysicsTuning` | Every number of the above, in one file |

- **Everything server-side.** Clients get Sable's own sync. We send no custom packets for physics.
- **Room fit.** `PuzzleController.reset()` calls `PhysicsRegistry.reset(room)` before the room's
  own reset, then `BodyAssembler` rebuilds the bodies.
- **Tests.** One GameTest, `roomPhysicsSim` (`gradlew roomSim`), over every baked room with bodies:
  - stamp the room, simulate 30 s, and assert every body stays in the room's bounds and its
    sweep volume, and that a driven body reaches the far end of its path;
  - reset and assert every body is back.

## 6. Rooms

Full design: [ROOM_KIT.md](ROOM_KIT.md).

- **Layer kit → shell generator → bespoke room code** → baked `.nbt` + metadata JSON + map PNG +
  review renders → validator.
- The bake runs in datagen on an in-memory canvas, once per (room, layer type). No kit, shell or
  room code runs in a live game; it only stamps baked structures and reads metadata.
- Rooms are free-size and join at sockets through kit-built connector pieces. There is no cell
  grid. The layout may rotate a room in 90° steps and never mirrors it.
- A layer is a central hall plus three wings; `layout` picks and places them (ROOMS §3, ROOM_KIT §7).
- **Markers live in the metadata JSON**, not in the `.nbt`: sockets, spawns, chests, signs, named
  anchors, physics bodies, joints and paths.
- The party gate (ROOMS §3a) is a `rooms` controller: it counts players in the gate connector and
  sends the "Waiting for players" action-bar text. A kit may make it a lift (ROOM_KIT §7d).
- Puzzle logic is a `PuzzleController` registered by id and bound to named anchors. `reset()` is
  guaranteed by restamping the room's reset box from the baked structure.
- **Physics authoring** (ROOM_KIT §5a): rooms use kit physics pieces that write body, joint and
  path markers plus a sweep volume. `BodyAssembler` (§5b) builds them when the room is stamped.
  Each body marker carries its mass so every skin weighs the same.
- Build commands (the agent harness, ROOM_KIT §11): `gradlew roomNew`, `roomBake`, `roomShots`,
  `roomSim`, `roomCheck`. `roomBake [-Proom=<id>] [-Player=<layer>]`, `roomShots [-Proom=<id>]` and `roomSim [-Proom=<id>]` exist so far.
- **`gradlew runData` is the room bake.** The mod has no other datagen. The bake writes into
  `src/generated/resources/` itself; datagen's own output folder is `build/datagen-out/` (ROOM_KIT §9a).
- **Room code layout:** `rooms` itself holds what runs in play (`RoomLibrary`, `RoomStamper`,
  `RoomCommands`). The authoring side is in `rooms/kit`, `rooms/shell`, `rooms/def`,
  `rooms/content` and `rooms/bake`, and runs only in the bake.
- **Playtests use the playground**, a flat dev world where every test action is a button
  (`gradlew runPlayground`, [dev/PLAYGROUND.md](dev/PLAYGROUND.md)). Anything the user is meant to
  playtest gets a playground button in the same slice; the commands below are wiring.
- Dev commands (built so far for rooms: `room load`, `room markers`, `room wave`): `/killclaude room load <id> [layer]`, `room reset`, `room edit`, `room patch save`,
  `room note`, `room markers`, `layer gen <n> <seed>`, `run start`, `run skip`,
  `give item <id>`, `ai dryrun <checkpoint>` (prints the prompt and response without playing).

## 7. AI integration

- All model calls run on a worker pool, never on the server tick thread. Hard timeouts (Voice 4 s, Director 15 s).
- Director calls happen during natural pauses (layer transitions) and are requested early so the result is ready.
- Every call has a rule-based fallback returning the same schema.
- **The Pacer is not part of `ai`.** It lives in `director`, runs on the server tick (about once a
  second), is seeded and deterministic, and never waits on a model. The model only writes knob
  values, which `director` clamps (AI doc §2).
- Token usage and estimated spend are tracked per run and written to a log for tuning.

## 8. Persistence

| Data | Where |
|---|---|
| Unlocks, challenge progress, has-won flag | Player data attachment |
| Claude's memory note per player | Server saved data (world folder) |
| Stashed survival state | Player data attachment, flushed on write |
| Active run state | Memory only; a server restart ends the run and returns players to the hub |

## 9. Milestones

| # | Goal | Playtest question |
|---|---|---|
| M0 | Project skeleton, dimensions, invite → portal → hub → run → back, inventory stash | Is it safe to add to a real world? |
| M1 | **Combat slice:** 2 weapons, double jump, 3 enemies, HUD, test arena *(done; playtested: fun)* | Is hitting things fun? |
| M1b | **Weapons + spells slice:** Iron's Arms as a dependency (compat check against M1, bullet damage into our pipeline, aim clamp), its 7 guns + Token Stream as our first gun, Chakram, Spark Wand + 1 spellbook + Pulse and Interrupt scrolls, 4 starting item sets via `/killclaude arena <set>` (no classes), the modifier screen locked and the first pre-built guns, full vanilla inventory in the arena, Ability/Tool/Movement keys removed (no keybinds of our own), hunger and natural regen on, armour → damage reduction, 2 healing items (Hotfix, Patch) and 3 accessories. **Movement combos** Slam, Wall Kick, Leap (COMBAT §2.5), granted in the arena with `/killclaude arena grant <move>\|all` until big chests exist (M2); they fire `ON_MOVE`. **Heart Container + Heart Piece** items (COMBAT §2.10), also via `/killclaude arena give`. Stretch: Glider item and Scroll of Blink. HUD: slice 1 (vanilla back) is done; no other HUD work in M1b ([HUD_AND_UI.md](HUD_AND_UI.md) §5) | Do guns feel good in our arena? Is switching to spell items fun, or does it want a button? Do the four starting sets play differently? Do pre-built guns feel distinct? Do the combo moves misfire (Leap on sneak + jump)? |
| M1c | **Physics slice (Sable):** Sable as a dependency, with a compat check against M1/M1b (GeckoLib renderers, Iron's Arms bullets vs sub-levels, HUD, `HitStop`, arena stash). `physics` module: bridge, registry, assembler, kinematic mover. Tool Use tool, physics Weight Cube, crates, barrels and physics damage. Three test rooms reached from playground buttons ([dev/PLAYGROUND.md](dev/PLAYGROUND.md)): a Tool Use puzzle (stack + seesaw), a tool-free room (seesaw, swing set), and a combat arena with moving platforms and loose cover. GameTests for bounds and reset. **The spike must also answer what the room kit needs** (ROOM_KIT §13): can we set a body's mass, do players ride kinematic platforms smoothly enough for a lift, do walkers work on moving bodies, does buoyancy work | Is grabbing and throwing fun? Do fights on moving platforms feel fair? Is it stable with 2+ players? |
| M2a | **Room kit** ([ROOM_KIT.md](ROOM_KIT.md) §12 steps 1–8). Canvas, datagen bake and `/killclaude room load`. Onboarding kit. Shell generator and a specimen room. Review renders, photo-mode screenshots and a Nucleation spike. Bespoke API, markers, metadata and validator, with the M1 arena rebuilt as a room. Physics pieces, sweep volumes and `roomSim`, with the M1c test rooms rebuilt as kit rooms. A rough second kit to prove re-skinning. Connector pieces, party gate, lift and wing chaining. The agent harness: `roomNew`, `AGENTS.md`, `ROOM_AUTHORING.md` and the first wing brief | Do kit rooms look like one place? Can a second agent (Gemini) write a room that passes? |
| M2b | **Onboarding hall and the Hookshot wing** (ROOM_KIT §12 steps 9–11). Four wing rooms, at least one using physics. The **Hookshot as an item** found in the wing's first room (COMBAT §2.7). The hall: terrain, stations, monument and wool, lift gates, return shortcut, wool stages, a physics set piece. **Big chest** in the hall granting the movement upgrade party-wide, plus `requires` gating (ROOMS §4a). **Pacer v0** (intensity, wave timing, need-based health and ammo, telemetry). Patch and note commands. Map PNGs into **minimap v0** (HUD slice 2) | Is a wing fun? Does the hall work as a place to return to? |
| M2c | **Onboarding wings two and three** (ROOM_KIT §12 step 12), written from wing briefs through the harness. One is a combat wing and one a puzzle wing, so every core kind but parkour is covered | How long does a layer really take? Do rooms from different agents feel like one game? |
| M3 | 20 items, chests, shop, **Reroll Shrine**, statuses, the Onboarding Guardian (drops a Heart Container), Heart Pieces in secret chests. **Pacer v1** (loot rolls, elites, hall ambushes, profiles). More gun builds. HUD slices 3–4: minimap v1 (fog, markers, co-op reveal), tokens, pickup toast, party frames, Engagement bar, crosshair sprites | Do builds feel different? Does the Pacer keep fights tense without feeling unfair? |
| M4 | Voice + Director (wing choice, Pacer knobs, override barks) + memory + personas + fallbacks | Does Claude feel alive? What does a run cost? |
| M5 | Two more layer types (a kit and a hall each; shared wings re-baked in the new skins), the fake-out, the hijack pass as a bake variant (ROOM_KIT §8), the boss layer and Mecha Grok. Legal check on the parody before anything public (GAME_DESIGN §2.9) | Does the reveal land? Is a full run the right length? |
| M6 | Lobby, challenges, unlocks, polish. More layer types and wings as content updates | Do you want another run? |

M1 comes before rooms on purpose: if combat is not fun in an empty arena, nothing else matters.

**Order from here (updated 2026-11-30):** M1b slices 1a–6 → M1c → M2a → M2b → M2c → M3.
- M2a steps 1–4 (canvas, kit, shell, renders) need neither guns nor Sable, so they can run
  alongside M1b and M1c when there is a spare session.
- M2a's physics step waits for M1c. If the spike finds a Sable problem, the physics rooms wait and
  the rest of M2 goes ahead.
- The user's first look at the kit is the specimen room, before any real room is written.

**M1b progress** (code notes in [m1b/](m1b/)):

| Slice | Status |
|---|---|
| 1. Iron's Arms dependency, bullet damage → pipeline, aim clamp, starter ammo, `ON_SHOT`/`ON_RELOAD`/`ON_EMPTY`, G gated on room clear, classes `duelist`/`gunslinger` (`engineer` removed with the Repeater) via `/killclaude arena <class>`, `/killclaude arena give guns\|ammo\|modifiers\|item`, armour → `DAMAGE_REDUCTION`, `combat/kit` → `combat/weapon` | **Done 2026-11-21, awaiting playtest** ([m1b/guns.md](m1b/guns.md)) |
| 1a. Plan change 2026-11-30: lock the modifier screen in every zone (drop the "room clear" rule), remove `arena give modifiers` from play kits, first gun builds as baked modifier sets, rename class → starting set in code and commands | **Done 2026-11-30, awaiting playtest**: mixin lock, 30 builds, `run/kits/StartingSet` ([m1b/arsenal.md](m1b/arsenal.md)) |
| 1b. The arsenal: action-item input path, Chakram, 2 grenades, 5 wands, 3 spellbooks, 4 scrolls, Blade combo feel (no pips) | **Done 2026-11-30, awaiting playtest** ([m1b/arsenal.md](m1b/arsenal.md)) |
| 2. Token Stream (our first gun on the API, own art) | After 1a |
| 3. Chakram (Chakram set) | Done in 1b |
| 4. Spark Wand, a spellbook, Pulse and Interrupt scrolls (Wand set; Interrupt in every starting set) | Done in 1b (more than planned) |
| 5. Hotfix, Patch, 3 accessories, Heart Container + Piece | — |
| 6. Slam, Wall Kick, Leap + `arena grant` | — |

**M1c progress** (started early, 2026-11-30, because the user wanted to play with Sable):

| Slice | Status |
|---|---|
| 0. Sable dependency (2.0.6, NeoForge 21.1.266). `physics/SableBridge`: assemble, hinge to world, remove, add velocity, readout. Test props in the playground's physics yard (crate, iron block, 2x2x2, stack, beam, brick wall, hinged seesaw, Sable's jenga). GameTest `sableCrateFalls`. M1/M1b smoke test still passes with Sable installed | **Done 2026-11-30, awaiting playtest** ([dev/PLAYGROUND.md](dev/PLAYGROUND.md), findings in [research/SABLE.md](research/SABLE.md) §7) |
| 1. `PlayerPush`, physics damage (`PhysicsDamage`, kind `PHYSICS`) | **Done 2026-12-01, awaiting playtest.** GameTest `sableToolUse` |
| 2. Tool Use tool (`ToolUseItem`, `GrabController`): grab, hold, throw, shove | **Done 2026-12-01, awaiting playtest**: playground Physics console, **Tool Use** then **Crate** and **Targets**. GameTest `sableToolUse`, self-test `KC_SELFTEST_ONLY=physics`. Rules and numbers as built: COMBAT §2.7a |
| 3. `KinematicMover`, `PhysicsRegistry`, body mass override. Playground platform yard: shuttle, lift, turntable, cargo, Tokens on the shuttle, float test. The room kit's Sable questions answered, with GameTests `sableMassOverride`, `sablePlatformCarries`, `sableTurntableTurns`, `sableWalkerOnBody`, `sableBuoyancy` | **Done 2026-11-30 (ahead of 1 and 2), awaiting playtest** (answers in [research/SABLE.md](research/SABLE.md) §7a) |
| 4. The three test rooms (Tool Use puzzle, tool-free room, lift arena with loose cover), as kit rooms on the Rooms console | **Done 2026-12-01 with ROOM_KIT step 5b, awaiting playtest**: `dev/phys_tool`, `dev/phys_push`, `dev/phys_arena` |

**M2a progress** (started 2026-11-30, alongside M1b and M1c as planned; steps are ROOM_KIT §12,
and ROOM_KIT §0 lists exactly what exists):

| Step | Status |
|---|---|
| 1. Canvas, `.nbt` writer, datagen bake (`gradlew roomBake`), `/killclaude room load` | **Done 2026-11-30.** GameTest `roomSpecimenStamps` |
| 2. Onboarding kit v0 and the flat renders | **Done 2026-11-30.** The wall module follows the user's reference builds (ROOM_KIT §2c-1) |
| 3. Shell generator and the specimen room | **Done 2026-11-30. First look 2026-11-30:** the walls got a dark infill in the white frame, the props stand for now (ROOM_KIT §0) |
| 4. Photo mode, Nucleation spike | **Done 2026-11-30.** `gradlew roomShots` (`dev/RoomShots`). The spike is docs-only: [research/NUCLEATION.md](research/NUCLEATION.md) |
| 5. Bespoke API and markers, metadata, validator, the M1 arena as a room | **Done 2026-11-30. Playtested 2026-11-30:** too big at 53 wide, now 47 |
| 5b. Physics pieces | **Done 2026-12-01, awaiting playtest.** Body, hinge and path markers, `rooms/def/Phys` (crate, weight, loose cover, lift, shuttle, seesaw), `physics/BodyAssembler`, reset on the review pad, the physics validator group, `gradlew roomSim` (GameTest `roomPhysicsSim`). What is and is not built: ROOM_KIT §5a "As built" |
| 6. Rough second kit and the collision rule | **Done 2026-11-30.** Workshop greybox (`rooms/kit/WorkshopKit`), `-Player`, `skins.png`, the re-skin check (`rooms/bake/Reskin`), GameTest `roomSkinsCollideAlike`. Awaiting the user's look at both skins: Rooms console |
| 7–8. Connectors, harness | Not started |

- **The Onboarding hall is handcrafted, not generated** (user, 2026-11-30; ROOM_KIT §6). Claude
  builds it in code in the main session, as a bespoke file without the shell generator; the user
  edits it in-game through patches. That is M2b work, and the patch commands move ahead of it.
- **Rooms will be written by cheaper Opus agents** once the kit, the validator and the wing briefs
  exist (user, 2026-11-30; ROOM_KIT §11).
- **The collision rule covers everything a player can reach** (user, 2026-11-30; ROOM_KIT §5), so
  a room's shape is the same in every skin and a kit only chooses materials and what sits behind
  glass. Shape choices roll on a seed without the layer type in it.
- **The Nucleation experiment is not to be run** (user, 2026-11-30).
- **Sable is a first-class priority** (user, 2026-12-01): physics should be used often and in many
  different ways, so physics support goes ahead of the rest of the room kit. Order from here:
  M1c slices 1 and 2 (done), then ROOM_KIT step 5b (physics pieces, body markers, `roomSim`) and
  M1c slice 4 (the three test rooms, as kit rooms) (both done 2026-12-01), then ROOM_KIT step 7.

## 9a. Super stretch (only after the main game is finished and polished)

A small **Go backend**, self-hosted (TrueNAS), that servers opt into. Ideas:

- Leaderboards: fastest clear, highest Temperature, fewest items, per party size.
- Daily seed: everyone gets the same layout for a day, with its own board.
- Global Memorial Wall: epitaphs from other servers appear in your Lobby.
- Global stats Claude can quote ("only 4% of players get past this room").
- Run replays as shareable seeds + build summaries.

Constraints: opt-in, off by default, the game never depends on it, no chat logs or API keys ever
leave the server, and submitted runs need basic validation against cheating.

## 10. Risks

1. Outside-mod isolation is never perfect (see §4).
2. Trapping players in the hub can lock someone out of their survival world; the admin release command and config exist for this.
3. Custom animation volume. Each enemy needs a model, 4–6 animations and projectile visuals.
4. Content volume. The full plan is 7–8 layer types and about 14 wing types, which is well over 100
   rooms plus a kit and a hall per layer type. v1 is 3–4 layer types (about 50 rooms) and ~60 items.
   The prototype is one layer: a hall and 12 rooms. Shared wings and the layer kit are what make the
   rest affordable, so the kit has to be proven on Onboarding first.
6. Parody of a real product (Grok). Needs a legal check before public release (GAME_DESIGN §2.9).
5. Sable is intrusive (many mixins) and ships Rust natives. The risks are compat with GeckoLib and
   Iron's Arms, macOS/Linux natives, and performance with 4 players. The M1c spike answers these
   before any room depends on physics (research/SABLE.md §5).
7. Rooms written by more than one agent (Claude, Gemini) may drift in quality and style. The
   validator, the wing briefs and review by a second agent are the guard (ROOM_KIT §11); the
   user's playtest is the last word.
8. Physics is now part of every wing and hall (ROOM_KIT §5a). That raises the cost of risk 5: a
   Sable problem found late would touch many rooms, so M1c has to answer the kit's questions.
