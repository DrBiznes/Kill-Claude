# Kill Claude

Co-op roguelite, a full total conversion (own main menu, own save, no survival worlds). NeoForge 1.21.1, Java 21, GeckoLib 4.9.x, Iron's Arms 'n Artifice
(gun framework, required dependency from M1b), Sable (physics sub-levels, required from M1c; no Create), e4mc (friends' invites, client only), mod id `killclaude`, base package `com.killclaude`.

Design and architecture live in `docs/` — read the relevant doc before changing a system, and record
design decisions there, not only in code:
- `docs/GAME_DESIGN.md`, `docs/COMBAT_AND_ITEMS.md`, `docs/ROOMS_AND_PUZZLES.md`, `docs/AI_DIRECTOR.md`
- `docs/STORY.md` — the story, each world's design language, layer 1's look and the two hubs. Read it before building or restyling any level, boss or hub
- `docs/FIRST_PLAYABLE.md` — **the current goal:** a single-layer version of the game (Onboarding, two maps, six wings) and what levels, items and weapons each owe it
- `docs/ROOM_KIT.md` — how levels get built: massing first, sculpting toolkit, layer styles, open fields and buildings, Sable physics pieces, bake and validator, the agent harness. No wall generator
- `docs/TECH_ARCHITECTURE.md` — modules, pipelines, milestones (current: **M2a** level tools, then **M2b** first playable, **M2c** finish Onboarding; leftover M1b and M1c slices run alongside)
- `docs/dev/PLAYGROUND.md` — the playground: the flat test world where every playtest action is a button. Anything the user is meant to playtest gets a button there; don't ask them to type commands
- `docs/HUD_AND_UI.md` — HUD direction (vanilla hearts/food + vanilla-styled additions, stitched room minimap) and the menus (§6)
- `docs/LOBBY.md` — the invite lobby: friends join through e4mc, pick starting sets, leave for the hub together
- `docs/research/` — evaluations of outside mods (`IRONS_MODS.md`: Iron's Arms adopted, Iron's Spells rejected; `SABLE.md`: Sable physics adopted; `CTM_MAPS.md`: vanilla-plus / CTM inspiration; `NUCLEATION.md`: headless room renders, evaluated on paper, not adopted)

## Build and run

```bash
./gradlew build          # compile + jar -> build/libs/killclaude-<version>.jar
./gradlew runClient      # dev client, opens on the game's main menu (game dir: run/)
./gradlew runPlayground  # dev client that opens the playground test world by itself (docs/dev/PLAYGROUND.md)
./gradlew runServer      # dedicated server, --nogui
./gradlew runGameTestServer
./gradlew roomBake       # bake rooms (-Proom=<id> for one, -Player=<layer> for one skin) -> src/generated/resources/ + build/room-review/ (docs/ROOM_KIT.md)
./gradlew roomShots      # real screenshots of baked rooms (-Proom=<id> for one) -> build/room-review/; opens a client
./gradlew roomShots -Proom=level:<id>   # the same for a level (plateau, campus, moving_parts, containment, load_test, line_of_sight) -> build/room-review/levels/
./gradlew runRunSelfTest  # a robot plays whole runs (-Pruns=<n>, -Pseed=<first>) and checks nothing is left behind; opens a client
./gradlew runMenuSelfTest # presses the main menu's buttons and takes screenshots -> build/selftest/menu/; opens a client
./gradlew runLobbyHost    # with runLobbyGuest: two robots go through the invite lobby (docs/LOBBY.md §5)
./gradlew roomSim        # runs baked physics rooms for 30 s (-Proom=<id> for one) -> sim.txt in build/room-review/; it is one of the game tests
./gradlew runData        # the same bake: the mod has no other datagen
```

In a Claude cloud session (Linux, no display), start clients with `scripts/cloud-client.sh`; see `docs/dev/CLOUD.md`.

On Windows use `gradlew.bat` from PowerShell/cmd. A dev client is "up" when `run/logs/latest.log` shows
`Kill Claude client loaded` followed by `Sound engine started`.

**Known environment issue (Claude sessions on the user's Windows machine):** Gradle fails immediately with
`java.io.IOException: Unable to establish loopback connection` because the JDK can't create its
internal AF_UNIX socket in the session temp dir. Fix by pointing it at a project-local dir:

```powershell
$env:JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir=C:\hackerman\Kill-Claude\.gradle\udtmp'
```

(`.gradle/` is gitignored; create `udtmp` inside it if missing.)

Versions are pinned in `gradle.properties` (NeoForge, Parchment, GeckoLib). Change them there only.

## Code layout

`src/main/java/com/killclaude/` — one package per module; each `package-info.java` states its job.

| Package | Responsibility |
|---|---|
| `world` | The game's own save and where logins land (`Home`), hub and run dimensions, room stamping, cleanup, the run stash, the test arena and the playground |
| `lobby` | The invite lobby: lineup, fixed camera, starting sets, opening the world through e4mc |
| `run` | Run state machine, party, layers, difficulty clock, revive |
| `layout` | Layer type and wing selection, hall-and-wing placement, validation |
| `rooms` | Sculpting toolkit (`sculpt`), layer styles (`style`), levels and their life during a run (`level`), the levels themselves (`content/onboarding`), and the older baked rooms (`bake`, `def`, `kit`) |
| `combat` | Stats, damage pipeline, triggers, statuses, weapons, abilities, tools |
| `items` | Passive item registry, proc handlers |
| `physics` | Sable bridge (only place that imports Sable), per-room body registry, room body assembler, Tool Use grab, physics damage |
| `enemy` | Entities, AI goals, projectile patterns, spawning what the Pacer asks for |
| `director` | The Pacer: traditional (non-model) director for waves, pickups and loot |
| `ai` | Providers, prompt builders, schemas, budgets, fallbacks, memory |
| `meta` | Unlocks, challenges, per-player save data |
| `client` | Main menu and pause menu (`client/menu`), HUD, effects, damage numbers (no keybinds of our own) |
| `net` | Custom payloads |

Entry points: `KillClaude` (common, `@Mod`) and `client/KillClaudeClient` (`@Mod(dist = CLIENT)`).

## Conventions

- **Client/server split.** Anything touching `net.minecraft.client` lives in `client` (or a
  `client` subpackage of a module) and is never referenced from common code. Must run on a dedicated server.
- **Server-authoritative.** Gameplay state and damage are decided on the server. The client only predicts
  its own animations and movement abilities. Animation triggers go out from the server (`triggerAnim`).
- **Registries** use `DeferredRegister` in the module that owns the content, wired from the `KillClaude`
  constructor via the mod event bus. No static-init side effects.
- **Thin version wrappers.** Keep Minecraft/NeoForge-version-specific calls behind small helpers so a
  later port touches few files.
- **AI calls** never run on the server tick thread; every call has a hard timeout and a rule-based
  fallback returning the same schema.
- **Dev commands** live under `/killclaude ...` (see tech doc §6).
- Every inside-run state change must be undoable on any exit route (win, wipe, disconnect, crash).
  The stash of what you had in the hub is written to disk immediately.
- Translation keys go in `assets/killclaude/lang/en_us.json`; no hard-coded player-facing strings.

## Models and animation (GeckoLib + Blockbench)

- Blockbench runs with the GeckoLib plugin and the Blockbench MCP (`.mcp.json`, `localhost:3000/bb-mcp`).
  Blockbench must be open for the `mcp__blockbench__*` tools to connect. Load the `blockbench-use`
  skill before driving it.
- Project format: **GeckoLib Animated Model** (`geckolib_model`), mod id `killclaude`, model type Entity.
  Run `geckolib_validate_model` before exporting.
- Runtime files under `src/main/resources/assets/killclaude/`:
  - `geo/entity/<name>.geo.json`
  - `animations/entity/<name>.animation.json`
  - `textures/entity/<name>.png` (+ `<name>_glowmask.png` for emissive parts)
- Editable sources: `art/models/<name>.bbmodel` (committed; `.bbmodel` is excluded from the jar).
- Fixed animation names on every enemy: `idle`, `move`, `telegraph_<attack>`, `attack_<attack>`,
  `hurt`, `death`, `spawn`. Telegraph animation length **is** the telegraph time.

## Working style

Claude co-directs: make design calls, record them in `docs/`, bring a short list of real questions,
and ship work in playtestable slices. The user playtests.
