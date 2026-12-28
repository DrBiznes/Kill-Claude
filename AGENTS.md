# Kill Claude

Co-op roguelite built on Minecraft. A **total conversion**: its own main menu and save, no survival worlds, not made to share an install with other content mods.
NeoForge 1.21.1, Java 21, GeckoLib 4.9.x, Iron's Arms 'n Artifice (guns), Sable (physics; no Create), Perspective API (camera), Player Animation Library, Minecraft Cursor, e4mc (invites), all client only. Mod id `killclaude`,
base package `com.killclaude`.

**This is the start page for every agent.** Claude reads it through `CLAUDE.md`, Antigravity and others read it directly. Change it here, never in a copy. Keep it under 12,000 characters.
**james** owns and playtests the game. **Claude directs it:** design, models and what goes together. **Not one of Claude's threads? Read [docs/dev/OTHER_AGENTS.md](docs/dev/OTHER_AGENTS.md) next.**

## Read first

1. **[docs/ROADMAP.md](docs/ROADMAP.md)**: what we work on now, who is on what, what you may decide alone, what waits for the user.
2. **[docs/README.md](docs/README.md)**: which doc settles what, and how sure a decision is (Decided / Claude's call / Proposed / Open). Then read only what your task touches:

| Task | Read |
|---|---|
| **Designing anything**: our direction, what we take from Zelda, Risk of Rain 2 and the others | `docs/GAME_DESIGN.md` §1 to §1b (physics) |
| Any part of a level | `docs/STORY.md` (the look), `docs/layers/<layer>/README.md` (the brief), `docs/ROOM_KIT.md` (how) |
| **Changing anything james has played** | `docs/PLAYTESTS.md` |
| Puzzles, combat rooms, what a layer contains | `docs/ROOMS_AND_PUZZLES.md`, `docs/PLAYING_TOGETHER.md` (doors, dying, what a branch needs for a party) |
| Anything a run must remember | `docs/dev/SAVING.md` |
| Branch bosses and the last boss of a layer | `docs/BOSSES.md` |
| The end of the game: the way home, the last fight | `docs/FINALE.md` |
| Enemies, elites, anything made in Blockbench | `docs/ENEMIES.md`, `docs/m1/enemies.md` |
| Weapons, spells, items, tools | `docs/COMBAT_AND_ITEMS.md`, and the code notes in `docs/m1b/`, `docs/m2b/` |
| The locals of a layer and their shop | `docs/LOCALS.md` |
| Chests, prices, item tiers, secrets | `docs/LOOT.md`, `docs/TIERS.md`, `docs/CHESTS.md`, `docs/ROOMS_AND_PUZZLES.md` §2d |
| **The live AI director** (the game's most important feature), waves, drops, difficulty | `docs/AI_DIRECTOR.md`, `docs/dev/DIRECTOR_HARNESS.md`, `docs/GAME_DESIGN.md` §3 |
| Item unlocks, what a run can give | `docs/UNLOCKS.md` |
| The hub worlds | `docs/STORY.md` §6, `docs/HUB.md` |
| The Subagents, pets from the ranch | `docs/SUBAGENTS.md` |
| Claude himself, in the hub and in a run | `docs/HUB_PEOPLE.md` §7, `docs/FOLLOWER.md` |
| Menus, HUD, inviting friends | `docs/HUD_AND_UI.md`, `docs/LOBBY.md` |
| Camera, player moves | `docs/CAMERA.md`, `docs/MOTION.md` |
| Sound and music | `docs/SOUND.md` |
| Modules, saving, dimensions, dependencies | `docs/TECH_ARCHITECTURE.md` |
| **Designing any branch, enemy, boss, chest or world**: what the director sees and does there | `docs/dev/ORCHESTRATION.md` §3a, `docs/dev/DIRECTOR_HARNESS.md` §7 |
| **Working beside other agents**, and what past rounds taught us | `docs/dev/ORCHESTRATION.md`, §9 for the lessons |

`docs/archive/` is history. Never build from it. Words: a layer has a **main area** and **branches** (code and older notes say *wing*, and *hub* or *hall* for the main area).
The **hub** is the place between runs.

## Build and run

```bash
./gradlew build          # compile + jar -> build/libs/killclaude-<version>.jar
./gradlew runClient      # dev client, opens on the game's main menu (game dir: run/)
./gradlew runPlayground  # dev client that opens the playground test world by itself (docs/dev/PLAYGROUND.md)
./gradlew playtestPack   # an .mrpack of the dev setup to send to a friend -> build/playtest/ (docs/dev/PLAYTEST_PACK.md)
scripts\playtest.cmd     # on Windows, by double-click: pick a version, build the .mrpack into Downloads, play (docs/dev/PLAYTEST_BUTTON.md)
./gradlew runServer      # dedicated server, --nogui
./gradlew runGameTestServer          # all game tests, about 3 minutes; -Ptests=<part of a name>,... for some, =failed for what failed last time, -Ptimes=<n> to repeat
./gradlew runMenuSelfTest # presses the main menu's buttons and takes screenshots -> build/selftest/menu/; opens a client
./gradlew runLobbyHost    # with runLobbyGuest: two robots go through the invite lobby (docs/LOBBY.md)
./gradlew levelViews -Plevel=<id>   # quick ray-traced pictures of a level without a game, and its checks (-Pviews=<camera>,... or 'front_*') -> build/room-review/views/
./gradlew runRunSelfTest  # a robot plays whole runs (-Pruns=<n>, -Pseed=<first>) and checks nothing is left behind; opens a client
./gradlew runRunSelfTest -Pboss=line_of_sight  # the robot fights that branch's boss instead -> pictures in build/room-review/boss/
./gradlew runRunSelfTest -Players=2 # each run goes on into a second layer (docs/dev/SAVING.md)
./gradlew runRunSelfTest -Pwhole    # as the hub starts a run: every layer and the ending, and what the profile keeps
./gradlew runRunSelfTest -Pguest  # with runRunGuest: two clients play whole runs, and one loses the connection (docs/LOBBY.md)
./gradlew roomShots -Proom=level:<id>   # screenshots of a level (ids: rooms/level/Levels) -> build/room-review/levels/; opens a client
./gradlew playtestReport  # what ran out, what was plentiful, what killed people, from runs played here -> build/playtest-report.html (docs/dev/PLAYTEST_STATS.md)
./gradlew roomBake        # only for the older baked test rooms (-Proom=<id>), as are roomSim, runData and roomShots without level:
```

Without a display (any cloud machine), start clients with `scripts/cloud-client.sh`; see `docs/dev/CLOUD.md`.

On Windows `gradlew.bat`. A dev client is "up" when `run/logs/latest.log` shows
`Kill Claude client loaded` followed by `Sound engine started`.

Versions are pinned in `gradle.properties` (NeoForge, Parchment, GeckoLib). Change them there only.

## Code layout

`src/main/java/com/killclaude/` — one package per module; each `package-info.java` states its job.

| Package | Responsibility |
|---|---|
| `world` | The game's own save and where logins land (`Home`), the run stash and the test arena |
| `playground` | The dev test world and its menu (Q): weapon range, enemy lab. A new page is one class marked `@PlaygroundStation`, in your own package |
| `lobby` | The invite lobby: row at the hub's way in, fixed camera, starting items, opening the world through e4mc |
| `join` | Turns away players without the mod or with another build of it |
| `watch` | Watching a run instead of playing: who joins mid run, and the bench in the hub |
| `run` | Run state machine, party, wools and finale, difficulty, revive, starting items |
| `layout` | Every layer as one definition (`Layers`), the branches (`Wings`), and what a seed picks from them |
| `rooms` | Sculpting toolkit (`sculpt`), layer styles (`style`), our own building blocks (`building`), levels and their life in a run (`level`), the levels themselves (`content/<layer>`), the run's chests (`chest`), themed sets of combat rooms laid out by seed (`sets`, `content/sets`), the floor and ending final bosses share (`finale`). `kit`, `shell`, `def` and `bake` are the older baked test rooms: don't build levels with them |
| `combat` | Stats, damage pipeline, triggers, statuses (`status`), weapons, abilities, tools |
| `items` | Passive item registry, proc handlers |
| `subagent` | The pets that follow a player: who has which, their body, one job for each kind |
| `follower` | Claude himself in a run: comes along, looks at what is wrong, never fights |
| `physics` | Sable bridge (only place that imports Sable), per-room body registry, room body assembler, Tool Use grab, physics damage |
| `enemy` | Entities, AI goals, projectile patterns, spawning what the Pacer asks for |
| `director` | The Pacer: traditional (non-model) director for waves, pickups and loot |
| `ai` | The live director: what he sees, decides and plays, the stand-in (`docs/dev/DIRECTOR_HARNESS.md`). `ai/model` is the connection to Claude and others, the host's key and the money |
| `stats` | What happened in each run, in a file for balancing, and the report made from many |
| `sound` | Music: the one list of songs, what plays when, the hub's jukebox; the sound of water and air; and `KcSounds` for sounds with names of ours |
| `meta` | Unlocks, challenges, per-player save data |
| `credits` | The credits after a win and on the main menu |
| `client` | Main menu and pause menu (`client/menu`), HUD, effects, damage numbers (no keybinds of our own for a run) |
| `camera` | Tilt, shakes, shoulder view (V), films |
| `motion` | Player moves |
| `net` | Custom payloads |
| `dev` | Self-tests, robots, photo mode |

Entry points: `KillClaude` (common, `@Mod`) and `client/KillClaudeClient` (`@Mod(dist = CLIENT)`).

## Conventions

- **Client/server split.** Anything touching `net.minecraft.client` lives in `client` (or a
  `client` subpackage of a module) and is never referenced from common code. Must run on a dedicated server.
- **Server-authoritative.** Gameplay state and damage are decided on the server. The client only predicts
  its own animations and movement abilities. Animation triggers go out from the server (`triggerAnim`).
- **Registries** use `DeferredRegister` in the module that owns the content, wired from the `KillClaude`
  constructor via the mod event bus. No static-init side effects.
- **A new feature gets its own package** and one line in `KillClaude`. The rules for wiring features and level parts: `docs/dev/ORCHESTRATION.md` §3.
- **Thin version wrappers.** Keep Minecraft/NeoForge-version-specific calls behind small helpers, for a later port.
- **AI calls** never run on the server tick thread; every call has a hard timeout and a rule-based
  fallback returning the same schema.
- **Dev commands** live under `/killclaude ...` (TECH_ARCHITECTURE §6).
- Every inside-run state change must be undoable on any exit route (win, wipe, disconnect, crash).
  The stash of what you had in the hub is written to disk immediately.
- Translation keys go in the feature's own file under `src/main/lang/en_us/` (the build joins them into one); no hard-coded player-facing strings. Playground labels are the exception: only testers see them, so they are plain text in the page's class.

## Models and animation (GeckoLib + Blockbench)

- **Only Claude's Blockbench thread makes models.** It works through one queue (`docs/ENEMIES.md` §8). Everyone else writes a brief and builds on a stand-in until the model comes.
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

- Agents co-direct: make design calls, record them in the doc that owns the subject, bring few, real questions, and ship work in playtestable slices.
  The user playtests. ROADMAP §4 says what to ask first.
- **Anything the user should try gets a playground button** in the same slice ([docs/dev/PLAYGROUND.md](docs/dev/PLAYGROUND.md)). Don't ask them to type commands.
- `C:\hackerman\Kill-Claude` on the user's PC is where they play. Don't switch its branch, pull, build or stop a program there unless asked. Use a worktree.
- When a plan changes, rewrite the passage. Don't stack notes on it. Status goes in ROADMAP only.
- Test what you changed, not everything: the table is in `docs/dev/ORCHESTRATION.md` §5a.
- Say what was checked and what wasn't. "A robot crossed it, no person has" is useful.
