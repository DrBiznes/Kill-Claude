# Tech Architecture (v0.1)

## 1. Platform

- **NeoForge, Minecraft 1.21.1, Java 21.** Chosen because it is where most large survival modpacks
  are and where my API knowledge is most reliable. Porting to 26.x later is possible; keep
  version-specific code behind thin wrappers.
- **GeckoLib** for animated entity models (authored in Blockbench).
- Required on both client and server (custom HUD, models, keybinds).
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
| `items` | Passive item registry, proc handlers |
| `enemy` | Entities, AI goals, projectile patterns, wave composer |
| `ai` | Providers, prompt builders, schemas, budgets, fallbacks, memory |
| `meta` | Unlocks, challenges, per-player save data |
| `client` | HUD, keybinds, effects, damage numbers |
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
  attachment → clear → give run kit. Restored on leaving the run by any route (win, wipe, disconnect, crash).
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
- Vanilla damage, hunger, natural regen and XP are disabled in the run dimension; combat uses our own pipeline.

## 5. Combat pipeline

```
input → action (weapon/ability/tool) → hit detection → DamageEvent
      → attacker modifiers → triggers (on-hit, on-crit…) → defender modifiers
      → apply → statuses → feedback packet (numbers, hit-stop, sound)
```

- Server-authoritative. Client predicts only its own animations and movement abilities.
- Stats live in one `StatSheet` per player, rebuilt when items change.
- Items are data plus small handler classes registered against triggers. Proc chains carry a
  coefficient and a depth cap so loops cannot run away.
- Enemy projectiles are lightweight entities driven by pattern scripts (ring, spiral, aimed, wall-with-gap).

**M1 contract and design calls:** see [m1/CONTRACT.md](m1/CONTRACT.md) (HP on vanilla health,
pipeline-only damage in combat zones, weapons as items, arena stash, module ownership).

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
| M1 | **Combat slice:** 2 weapons, double jump, 3 enemies, HUD, test arena | Is hitting things fun? |
| M2 | Room builder, Layer 1 with 8 rooms, layout generator, 1 tool | Is a layer fun? |
| M3 | 20 items, chests, shops, statuses, 1 Guardian | Do builds feel different? |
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
