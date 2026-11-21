# Tech Architecture (v0.3)

## 1. Platform

- **NeoForge, Minecraft 1.21.1, Java 21.** Chosen because it is where most large survival modpacks
  are and where my API knowledge is most reliable. Porting to 26.x later is possible; keep
  version-specific code behind thin wrappers.
- **GeckoLib** for animated entity models (authored in Blockbench).
- **Iron's Arms 'n Artifice** (required, `1.21.1-1.2.0`, plus its own dependency irons_lib) is our gun
  framework. We register our own guns and modifiers on its API and use its guns and modifiers as loot.
  We ship none of its files. Iron's Spells 'n Spellbooks was evaluated and rejected; spells are ours.
  See [research/IRONS_MODS.md](research/IRONS_MODS.md). Pin its version in `gradle.properties` and keep
  every call to it behind `combat/gun/ArtificeBridge` (thin-wrapper rule).
- **Sable** (required from M1c, `dev.ryanhcode.sable:sable-common-1.21.1`, 2.0.6+, Maven
  `maven.ryanhcode.dev/releases`) is our physics engine. It provides sub-levels (moving block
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
| `layout` | Seeded layer graph, room selection, validation |
| `rooms` | Room builder API, baked templates, metadata, puzzle controllers |
| `combat` | Stats, damage pipeline, triggers, statuses, weapons, abilities, tools |
| `physics` | Sable bridge, body registry per room, assembly from markers, kinematic paths, grab/launch, physics damage |
| `items` | Passive item registry, proc handlers |
| `enemy` | Entities, AI goals, projectile patterns, wave composer |
| `ai` | Providers, prompt builders, schemas, budgets, fallbacks, memory |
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
| `combat/weapon/**` | Our own weapons: Blade, Repeater (moved from `combat/kit`), Chakram, Gauntlets, Hammer, and the charge/beam guns Iron's Arms can't express |
| `combat/spell/**` | Wands, spellbooks, scrolls: `SpellDef` (school, cast type, numbers) + handler per spell |
| `run/classes` (or `meta`) | Class definitions: starting items |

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
| `PhysicsRegistry` | Maps room id (or arena session) → body ids. Removes everything on reset, run end, wipe, disconnect and server stop |
| `BodyAssembler` | Reads body, joint and path markers from a stamped room and builds the bodies through the bridge |
| `KinematicMover` | Drives authored platforms along paths in `SablePrePhysicsTickEvent` |
| `GrabController` | Tool Use's server-side hold spring, launch and shove (COMBAT §2.7a) |
| `PhysicsDamage` | Turns body–entity impacts into a capped `DamageEvent` (kind `PHYSICS`), crediting the last launcher |
| `PlayerPush` | Applies a small impulse when a player walks into a loose body |

- **Everything server-side.** Clients get Sable's own sync. We send no custom packets for physics.
- **Room fit.** `PuzzleController.reset()` calls `PhysicsRegistry.reset(room)` before the room's
  own reset, then `BodyAssembler` rebuilds the bodies.
- **Tests.** A GameTest per physics room:
  - stamp the room, simulate 30 s, and assert every body stays in the room's bounds;
  - reset and assert the body count matches the template.

## 6. Rooms

- Builder API → baked `.nbt` + metadata JSON at build time → validator.
- Puzzle logic is a `PuzzleController` per room type, attached by marker blocks, with a guaranteed `reset()`.
- Dev commands: `/killclaude room load <id>`, `room reset`, `layer gen <n> <seed>`, `run start`, `run skip`,
  `give item <id>`, `ai dryrun <checkpoint>` (prints the prompt and response without playing).

## 7. AI integration

- All model calls run on a worker pool, never on the server tick thread. Hard timeouts (Voice 4 s, Director 15 s).
- Director calls happen during natural pauses (layer transitions) and are requested early so the result is ready.
- Every call has a rule-based fallback returning the same schema.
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
| M1b | **Weapons + spells slice:** Iron's Arms as a dependency (compat check against M1, bullet damage into our pipeline, aim clamp), its 7 guns + Token Stream as our first gun, Chakram, Spark Wand + 1 spellbook + Pulse and Interrupt scrolls, 4 starting classes via `/killclaude arena <class>`, full vanilla inventory in the arena, Ability/Tool/Movement keys removed (no keybinds of our own), hunger and natural regen on, armour → damage reduction, 2 healing items (Hotfix, Patch) and 3 accessories. **Movement combos** Slam, Wall Kick, Leap (COMBAT §2.5), granted in the arena with `/killclaude arena grant <move>\|all` until big chests exist (M2); they fire `ON_MOVE`. **Heart Container + Heart Piece** items (COMBAT §2.10), also via `/killclaude arena give`. Stretch: Glider item and Scroll of Blink. HUD: slice 1 (vanilla back) is done; no other HUD work in M1b ([HUD_AND_UI.md](HUD_AND_UI.md) §5) | Do guns feel good in our arena? Is switching to spell items fun, or does it want a button? Do the four classes play differently? Do the combo moves misfire (Leap on sneak + jump)? |
| M1c | **Physics slice (Sable):** Sable as a dependency, with a compat check against M1/M1b (GeckoLib renderers, Iron's Arms bullets vs sub-levels, HUD, `HitStop`, arena stash). `physics` module: bridge, registry, assembler, kinematic mover. Tool Use tool, physics Weight Cube, crates, barrels and physics damage. Three arena test rooms via `/killclaude arena physics <puzzle\|sandbox\|platforms>`: a Tool Use puzzle (stack + seesaw), a tool-free room (seesaw, swing set), and a combat arena with moving platforms and loose cover. GameTests for bounds and reset | Is grabbing and throwing fun? Do fights on moving platforms feel fair? Is it stable with 2+ players? |
| M2 | Room builder (with physics markers), Layer 1 with 8 rooms, layout generator, 1 tool **as an item** (COMBAT §2.7, e.g. the Hookshot). **Big chest** granting the layer's movement upgrade party-wide, plus `requires` gating for it (ROOMS §4). Room bake also writes the top-down map PNG; **minimap v0** (HUD slice 2): corner map + Layer Map item, no fog | Is a layer fun? Can players find their way with the map? |
| M3 | 20 items, chests, shops, statuses, 1 Guardian (drops a Heart Container), Heart Pieces in secret chests. HUD slices 3–4: minimap v1 (fog, markers, co-op reveal), tokens, pickup toast, party frames, Engagement bar, crosshair sprites | Do builds feel different? |
| M4 | Voice + Director + memory + fallbacks | Does Claude feel alive? What does a run cost? |
| M5 | Layers 2–3, fake-out, Act 2, boss | Does the twist land? |
| M6 | Lobby, challenges, unlocks, polish | Do you want another run? |

M1 comes before rooms on purpose: if combat is not fun in an empty arena, nothing else matters.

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
4. Content volume: ~90 rooms and ~60 items for v1. The first playable needs about a quarter of that.
5. Sable is intrusive (many mixins) and ships Rust natives. The risks are compat with GeckoLib and
   Iron's Arms, macOS/Linux natives, and performance with 4 players. The M1c spike answers these
   before any room depends on physics (research/SABLE.md §5).
