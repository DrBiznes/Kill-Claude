# Tech architecture

## 1. Platform

- **NeoForge, Minecraft 1.21.1, Java 21.** Chosen because our dependencies (Iron's Arms, Sable) are there
  and my API knowledge is most reliable. The mod is a total conversion: it is not made to share an
  install with other content mods. Porting to 26.x later is possible; keep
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
- **Diorama** (client only) draws the minimap and the big map ([HUD_AND_UI.md](HUD_AND_UI.md) §3). We mix into it: pin it exactly ([research/DIORAMA.md](research/DIORAMA.md)).
- **Perspective API** (client only) is what our camera is built on ([CAMERA.md](CAMERA.md)). Only `camera/client` imports it; pin it exactly ([research/PERSPECTIVE_API.md](research/PERSPECTIVE_API.md)).
- **Player Animation Library** (client only) plays the moves of the player's body ([MOTION.md](MOTION.md)). Only `motion/client` imports it. Below them, **Entity Model Features** with Fresh Animations and Touch'n Motion does the everyday ones (MOTION §4).
- **Minecraft Cursor** (client only) shows our mouse cursors ([HUD_AND_UI.md](HUD_AND_UI.md) §6b, [research/MINECRAFT_CURSOR.md](research/MINECRAFT_CURSOR.md)). No code of ours calls it.
- **e4all** (client only) opens an invited world to friends without port forwarding, peer to peer ([LOBBY.md](LOBBY.md)).
- **Simple Voice Chat** (client only, optional, never in our jar) carries voices in a party ([VOICE.md](VOICE.md)).
- **Sound Physics Remastered** (client only, optional): echo, and walls that muffle. Installed beside our mod, not bundled, and no code of ours calls it ([SOUND.md](SOUND.md) §2).
- No other gameplay dependencies without a research note in `docs/research/`.
- Required on both client and server (custom HUD, models, renderers). We register two keybinds: Ready in the hub (HUB §8a) and the view over the shoulder (CAMERA §3). Iron's Arms' own Reload/modifier keys and Diorama's map key are the other exceptions (COMBAT §2).
- Mod id: `killclaude`.

## 2. Modules (packages)

| Package | Responsibility |
|---|---|
| `world` | The game's own save and its doors (`Home`), the run stash, the test arena |
| `playground` | The dev test world: boards that fill themselves, weapon range, enemy lab ([dev/PLAYGROUND.md](dev/PLAYGROUND.md)) |
| `lobby` | The invite lobby ([LOBBY.md](LOBBY.md)) |
| `run` | Run state machine, party, wools and finale, difficulty, revive, starting items |
| `layout` | Which branches a run gets (`Wings`) |
| `rooms` | Sculpting toolkit, layer styles, levels and their life in a run, and the older baked test rooms (§6) |
| `combat` | Stats, damage pipeline, triggers, statuses, weapons, abilities, tools |
| `physics` | Sable bridge, body registry per room, assembly from markers, kinematic paths, grab/launch, physics damage |
| `items` | Passive item registry, proc handlers |
| `enemy` | Entities, AI goals, projectile patterns, spawning what the Pacer asks for |
| `director` | The Pacer: intensity, wave timing, pickup and loot rolls (AI_DIRECTOR §2). Plain code, no model calls |
| `ai` | *Not built.* Providers, prompt builders, the page he reads, his cards, checks, budgets, the stand-in, memory, personas |
| `meta` | *Mostly not built.* Unlocks, challenges, per-player save data |
| `client` | Main menu and pause menu (`client/menu`), HUD, effects, damage numbers (no keybinds of our own; Ready is in `world/hub/gate`, V in `camera/client`) |
| `camera` | Movement tilt, shakes, the view over the shoulder, films ([CAMERA.md](CAMERA.md)) |
| `motion` | Moves of the player's body, seen from outside ([MOTION.md](MOTION.md)) |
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

- `minecraft:overworld` — empty, and nobody goes there. The save is made from our own world preset
  (`killclaude:home`), which has no Nether or End.
- `killclaude:lobby` — the invite lobby.
- `killclaude:run` — void world the levels are stamped into, a slice per tick, before the party arrives (ROOM_KIT §1). One active run per server.
- `killclaude:playground` and `killclaude:arena` — for testing.
- `killclaude:homestead_before` and `killclaude:homestead` — the hub before and after the first win, an island in an endless sea ([HUB.md](HUB.md)).

Adventure mode everywhere, no mob spawns of vanilla's own.

## 4. The game's own world

A total conversion: no survival worlds, no modpack. `world/Home` owns this.

- **One save**, `saves/kill_claude`, which the main menu makes and opens. Adventure mode, cheats off.
- **Every login goes through a door.** `Home.Door` is `SOLO` (Singleplayer), `LOBBY` (Multiplayer), `CONTINUE` or `HUB`. The menu sets
  it before opening the world. The hub and the lobby each register their arrival with `Home.onArrive`.
  A door with no arrival falls back to the hub. When a lobby party moves on, the lobby sets the door back to `HUB`, so latecomers land in the hub.
- **Worlds made without the mod are left alone.** A save counts as ours if it has `Home`'s saved data,
  which is only written to a brand-new world. In any other world a release build turns players away a
  second after login with a message. A dev build only logs a warning.
- **`Home.claudeSaved` / `Home.saveClaude`** say whether this save has beaten the game. The hub and the
  menu both follow it.
- **Quitting a world could freeze for good at "Saving world"**, when some chunk was still being generated: a fault in Minecraft's own shutdown. `mixin/UnloadQueueMixin` fixes it.
- **No compatibility with other mods.** We don't plan for Curios, backpacks or outside gear. Iron's Arms' modifier screen is closed everywhere.
- **The playground has its own save,** `saves/kc_playground`, and skips all of this. The menu's Playground button and `runPlayground` open the same one.
  Ask `Playground.owns(server)` which of the two a world is, never `Playground.DEV_MODE`: that only says the client was started with `runPlayground`.
- **Entering a run:** snapshot inventory, armour, offhand, XP, health, hunger, effects → player data
  attachment → clear → give run kit. The run inventory is a full vanilla inventory (hotbar, main,
  offhand) that players use freely. The hub state is put back on leaving the run by any route
  (win, wipe, disconnect, crash). The snapshot is written to disk immediately so a crash cannot lose it.
- Vanilla damage and XP are disabled in the run dimension; combat uses our own pipeline.
- Vanilla hunger, natural regen and food heals are on in combat zones. (The M1 contract still says otherwise.)
- Vanilla potions are removed from run loot. The Hotfix and everything else that heals calls `CombatApi.heal`.
- **No armour** (COMBAT §2.9). Our damage type bypasses vanilla armour maths. Less damage taken comes from items, as `DAMAGE_REDUCTION` on the `StatSheet`.
- **Inventory passives** are found by scanning the inventory on
  change (`items` module). The scan rebuilds the item's `StatSheet` modifiers and trigger handlers,
  with the item's own curve for more copies (`items/Stacking`, TIERS §5).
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

### 5a. Weapons, guns and spells

Code lives in subpackages of `combat`, each with a `client/` subpackage where needed:

| Package | Contents |
|---|---|
| `combat/gun/**` | Iron's Arms integration: `ArtificeBridge`, our gun and modifier registrations, bullet-damage conversion, ammo rules, aim clamp |
| `combat/weapon/**` | Our own weapons: Blade (moved from `combat/kit`; the Repeater was removed 2026-11-30), Gauntlets, Hammer, and the charge/beam guns Iron's Arms can't express |
| `combat/spell/**` | Wands, staffs and tomes: one file per spell in `wand`, `staff`, `tome`, shared helpers in `Magic`, effects in `client` ([MAGIC.md](MAGIC.md) §3) |
| `utility/**` | The utility items ([UTILITIES.md](UTILITIES.md)) |
| `combat/spell/**` | Wands: `Spells` casts them, `SpellItems` are the items, numbers in `SpellTuning`, effects in `client` ([MAGIC.md](MAGIC.md)) |
| `run/kits` | Starting item sets (`StartingSet`). There are no classes (COMBAT §2.1) |
| `combat/arsenal/**` | Shared input path for our own weapons and spell items (`ActionItem`), delayed-hit queue |
| `utility/**` | The utility items ([UTILITIES.md](UTILITIES.md)) |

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
  - A magic weapon's recharge is an item data component shown through the item bar.
  - All casting is server-side on use. Only animations are client-side.
- **Triggers.** New triggers `ON_SHOT`, `ON_RELOAD`, `ON_EMPTY` come from Iron's Arms events
  (`GunShootEvent.Post`, reload result, empty magazine). `ON_CAST` comes from our spell items.
- **Passive items → guns.** Use Iron's Arms attribute modifiers where an attribute exists, otherwise
  `ComposeShotEvent` / `BulletImpactEvent`.

**M1 contract and design calls:** see [m1/CONTRACT.md](m1/CONTRACT.md) (HP on vanilla health,
pipeline-only damage in combat zones, weapons as items, arena stash, module ownership).

### 5b. Physics

| Class (in `physics`) | Job |
|---|---|
| `SableBridge` | The only class that imports `dev.ryanhcode.sable.*`. It assembles, removes, applies impulses and forces, adds joints, and answers "which body is this entity on?" |
| `PhysicsRegistry` | Maps an owner string (room id; `playground/...` today) → body ids. Removing an owner removes its bodies, those of owners under it, and stops their platforms. Memory only |
| `BodyAssembler` | Reads body, joint and path markers from a stamped room and builds the bodies through the bridge: blocks into a body, mass, hinge, path. `remove` takes a room's bodies out again (built 2026-12-01) |
| `KinematicMover` | Drives authored platforms along paths, before every physics substep. A path is a function of time (`shuttle`, `turntable`, `hold`); the platform is a normal body steered by `SableBridge.drive`, because Sable has no kinematic bodies for world space |
| `PlatformGuard` | Keeps things from under a platform that goes straight up and down: invisible `platform_guard` blocks under it that follow where the body is, and a push sideways for loose bodies under the deck (ROOM_KIT §5a). `rooms/level/Guards` decides which bodies of a level get one |
| `GrabController` | Tool Use's server-side hold spring, launch and shove (COMBAT §2.7a). The hold runs before every physics substep, after the platforms |
| `ToolUseItem` | The item: an `ActionItem` that maps RMB and LMB onto `GrabController`. Registered by `PhysicsModule` |
| `PhysicsDamage` | Every game tick: a fast loose body overlapping a living entity becomes a capped `DamageEvent` (kind `PHYSICS`), credited to whoever launched, shoved or holds it. It polls boxes; Sable's collision callbacks are per block type and do not report entities |
| `PlayerPush` | Every game tick: a walking player brings each light body in the way up to their pace, once. Sable makes bodies solid to players but does not let players move them |
| `PhysicsTuning` | Every number of the above, in one file |

- **Everything server-side.** Clients get Sable's own sync. We send no custom packets for physics.
- **In a level**, `LiveSite` owns the bodies: it builds them when a fight or puzzle starts and takes them out at the end (ROOM_KIT §5a). `BodyAssembler` serves the
  baked test rooms.
- **Sable wants small coordinates,** so level plots stay near the origin of the run dimension.
- **Tests.** One GameTest, `roomPhysicsSim` (`gradlew roomSim`), over every baked test room with bodies:
  - stamp the room, simulate 30 s, and assert every body stays in the room's bounds and its
    sweep volume, and that a driven body reaches the far end of its path;
  - reset and assert every body is back.

## 6. Rooms and levels

How to build one: [ROOM_KIT.md](ROOM_KIT.md). This is only how the parts fit.

| Class | Job |
|---|---|
| `rooms/sculpt` | `Volume` and the tools that shape it |
| `rooms/style` | A layer's pieces and palettes (`Onb`, `Halls`) |
| `rooms/content/<layer>` | The levels, one or more classes each |
| `rooms/level/Site` | An authored level: blocks plus markers. Never changes once built |
| `rooms/level/Levels` | Every level by id. Sculpted off the server thread the first time it is needed, then kept |
| `rooms/level/SiteStamper` | Puts a site into `killclaude:run`, a slice per tick |
| `rooms/level/LiveSite` | One site during one run, and what a level's code may do with it. Remembers every change and puts it back. The work is in its parts: `SiteSetup`, `LiveFights`, `LiveBodies`, `LiveGround`, `LivePortals`, `ZipRides`, `SiteChests`, `SiteLoot` |
| `rooms/level/LevelChecks`, `Reachable` | What must hold before anyone plays it. Runs as game tests |
| `layout/Layers`, `Layer` | Every layer as one definition: its map, landmark spots, branches and final bosses, and how the seed picks from them. `Layers.ROUTE` is what a run crosses: for each layer the worlds it can be, and the seed picks one. `Layers.ENDING` is what follows the last layer ([dev/SAVING.md](dev/SAVING.md), "The ending") |
| `layout/Wings` | The branches, one entry each |
| `run/RunChoices` | Everything settled before a layer begins. Whoever wants to choose instead of the seed, replaces it here |
| `run/Run` | The run: wools, finale, revive, win and wipe |

- **Levels are not baked.** There is no `.nbt` and no metadata file for them: the code is the level, and it is seeded and pure, so it comes out the same every time.
- **The baked rooms** (`rooms/kit`, `shell`, `def`, `bake`, `content/*` outside the layers) are an older system, kept only for small test rooms, mostly for physics. `roomBake`,
  `roomSim`, `runData` and `/killclaude room ...` belong to it. Don't build new levels with it.
- **Playtests use the playground** ([dev/PLAYGROUND.md](dev/PLAYGROUND.md)). Commands are only wiring: `/killclaude run start|again|quit|moves|set`,
  `/killclaude arena ...`, `/killclaude room load|markers|reset|wave`.

**A new world** is one `Layer` in its own package, named in `Layers`, and put on `ROUTE` once runs should go there. Until then "Start" by its map name plays it alone. **What it will still hit:** `RunSky` paints one sky,
and plots for the next layer have to be found close to the origin (§5b).

### 6a. A world with rules of its own

**Claude's call** (2026-12-30), for worlds to come (ROADMAP §3c): a world may change how the game is played there, as far as its own gravity. james's example is small cube planets you walk round, with Sable. None of it is built. This says where such a world goes and what it will run into, so that nothing built before it shuts the door.

**Where it lives.** By ROOMS §3d a world is `rooms/content/<world>/`, with `built/` and `hidden/` under it for its branches. A world with rules gets one more thing: **a package for its machinery, `rooms/content/<world>/rules/`** (or a module of its own, if other worlds will want it), with a `package-info.java` that says what the rule is. The land and the branches call into it. `run`, `rooms/level` and `physics` never ask "is this that world?"; they offer hooks, and the world uses them.

| Today | Helps | In the way |
|---|---|---|
| A world is one `Layer`, named in `Layers`, picked by the seed | The rule can hang on the layer: nothing else needs to know which worlds exist | `Layer` has no place for it. It needs one field, **what holds in this world**: its gravity, and what it turns off. Whoever builds the first such world adds it |
| Only `SableBridge` imports Sable, and `LiveSite` owns a level's bodies | One place to add a pull towards a point or a face, applied before every substep as the platforms and Tool Use's spring are | Sable's gravity is one vector for a whole dimension (`SableBridge.gravity`), and every layer of a run is in `killclaude:run`. So a world's own pull is a force on each of its bodies, with the dimension's taken out, not a setting |
| Every level is stamped near the origin of one dimension | | A world in a dimension of its own would get its gravity for nothing, but a run, its save and the stamper know one dimension. Not worth it for a weaker pull; perhaps for a world where down turns |
| A player's and a mob's pull is one number (`generic.gravity`) | A lighter world is cheap, and the director's *low gravity* already wants it undoable for each player | Turning "down" is not: movement, the camera, hit boxes, Sable's hold on a player and our moves (`motion`) all take down as −Y. It needs a library, or a trick: the planet turns under you |
| `LevelChecks` and `Reachable` walk a level before anyone plays it | | They walk with −Y as down and one jump height. A world with its own rule brings its own check, or the level fails |
| The minimap and the big map draw from above | | A cube planet has six tops. Such a world brings its own map, or none |
| Enemies ask the world's `Cast` | A world can name who lives there | Ground enemies path on a floor that is below them. Flyers and turrets are safe on any face |
| The director reads a world's knowledge (dev/ORCHESTRATION §3a) | The rule is one more thing a world tells him | *Low gravity* and anything else that touches the pull must be off there |

**The order to find out,** before anybody draws such a world: one planet on the playground with a pull towards its middle for loose bodies; then a player on it; then an enemy. Latent Space's page (its §4 and §8) has the cheap half: worlds that are only lighter.

## 7. AI integration (not built, except the Pacer)

How it will work: [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) . What holds whatever the design:

- Model calls run on their own threads, never on the server tick thread, with hard timeouts, and are asked for early.
- Every answer has a rule-based stand-in with the same shape.
- **The Pacer is not part of `ai`.** It lives in `director`, runs on the server tick, is seeded and deterministic, and never waits on a model.
- `ai` imports the game, never the other way round.

## 8. Persistence

| Data | Where |
|---|---|
| Unlocks, challenge progress, worlds visited, subagents: all that a player keeps between runs | The player's profile, a file on their own computer (§8b) |
| What Claude remembers about each player | Server saved data (world folder) |
| Has Claude been saved | `Home`'s saved data in the save folder; the menu reads the file directly |
| Hub inventory and state during a run | Player data attachment, flushed on write |
| Active run state | Memory only, today; a server restart ends the run and returns players to the hub |

### 8a. Saving a run

**Facts, not the world:** the seed builds the same levels again, and the save adds what the party did in them. One file in the host's save folder, code in `run/save`. How it is stored and what a new chest, shrine
or branch has to do: [dev/SAVING.md](dev/SAVING.md). What players get: GAME_DESIGN §2.4a.

The director saves his choices, his plan, the cards he has played and what he has spent of the run's limit. On coming back he is not asked, or paid, again for what he already chose. Never the key.

### 8b. What a player keeps between runs

**Claude's call.** Worlds visited and beaten, time played in each, subagents, and later unlocks, achievements, the bestiary and records all go into **one profile per player,** in `meta`. Nobody makes a store of their own for these. How to add a part, and how it works: [dev/PROFILE.md](dev/PROFILE.md).

- **It belongs to the player, not to the host's world.** Player data alone would stay in the save of whoever hosted, and a guest would come home with nothing. So each player's own game keeps their file, sends it to the host on joining, and gets every change back at once.
- **It is not the saved run.** A run's save is the party's, and is deleted when the run ends (§8a). The profile only ever grows. What was earned stays earned when a run is lost.
- **It is not the playtest stats** either. Those are files for us to read, and the game never does.
- **Which hub you see** stays with the host's world (`Home`), as today.

## 9. Milestones

Retired. What we work on is in [ROADMAP.md](ROADMAP.md); what M0 to M2 covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md).

## 9a. Super stretch (only after the main game is finished and polished)

A small **Go backend**, self-hosted (TrueNAS), that servers opt into. Ideas:

- Leaderboards: fastest clear, highest Temperature, fewest items, per party size.
- Daily seed: everyone gets the same layout for a day, with its own board.
- Global Memorial Wall: epitaphs from other servers appear in your hub.
- Global stats Claude can quote ("only 4% of players get past this room").
- Run replays as shareable seeds + build summaries.

Constraints: opt-in, off by default, the game never depends on it, no chat logs or API keys ever
leave the server, and submitted runs need basic validation against cheating.

## 10. Risks

1. **Only one layer has ever been played in a row.** Crossing to a second one touches the run, the sky, stamping and difficulty (§6).
2. **Content volume.** Eight worlds with a main area, about six branches and as many bosses each. The rebuild of layer 1 shows what one costs
   ([dev/ORCHESTRATION.md](dev/ORCHESTRATION.md)).
3. **Many agents, one place.** Quality and style can drift. The guards are the story's look, one detail pass, and a reviewer who built none of it.
4. **Beautiful but unplayable.** Sculpted ground can hide routes and telegraphs. Fight floors stay plain and `LevelChecks` walks the level. It doesn't know what is fun.
5. **Weight.** A large main area with trees, water, buildings and four players has not been measured on a real machine.
6. **Custom models.** Every boss needs a model and several animations, and Blockbench is one program on one PC.
7. **Sable** is intrusive (many mixins) and ships Rust natives. Physics is in most branches, so stick to what is proven ([research/SABLE.md](research/SABLE.md)) and test with
   four players.
8. **One save holds everything.** If it breaks, all progress goes with it. There is no backup or reset button yet.
9. **Invites depend on e4all,** a beta without an API, and on its invite service ([LOBBY.md](LOBBY.md) §2).
10. **Parody of a real product.** Needs a legal check before public release (GAME_DESIGN §2.9).
