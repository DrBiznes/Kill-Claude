# Kill Claude

Co-op roguelite built on Minecraft. A **total conversion**: its own main menu and save, no survival worlds, not made to share an install with content mods.
NeoForge 1.21.1, Java 21, GeckoLib 4.9.x, Iron's Arms 'n Artifice (guns), Sable (physics; no Create), Perspective API (camera), Player Animation Library, EMF, Minecraft Cursor, Particle Rain (weather), e4mc, client only. Mod id `killclaude`,
base package `com.killclaude`.

**The start page for every agent** (Claude reads it through `CLAUDE.md`). Change it here, never in a copy. Under 12,000 characters.
**james** owns and playtests the game. **Claude directs it:** design, models and what goes together. **In a chat of your own? Read [docs/dev/ONE_CHAT.md](docs/dev/ONE_CHAT.md) next. Not Claude? [docs/dev/OTHER_AGENTS.md](docs/dev/OTHER_AGENTS.md) too.**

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
| The end of the game: the way home, the last fight (parked) | `docs/FINALE.md` |
| Enemies, elites, anything made in Blockbench | `docs/ENEMIES.md`, `docs/m1/enemies.md` |
| Weapons, spells, items, tools | `docs/COMBAT_AND_ITEMS.md`, `docs/UTILITIES.md`, and the code notes in `docs/m1b/`, `docs/m2b/` |
| The locals of a layer and their shop | `docs/LOCALS.md` |
| Chests, prices, item tiers, secrets | `docs/LOOT.md`, `docs/TIERS.md`, `docs/CHESTS.md`, `docs/ROOMS_AND_PUZZLES.md` §2d |
| **The live AI director** (most important), waves, drops, difficulty | `docs/AI_DIRECTOR.md`, `docs/dev/DIRECTOR_HARNESS.md`, `docs/GAME_DESIGN.md` §3 |
| Item unlocks, what a run can give | `docs/UNLOCKS.md` |
| The hub worlds | `docs/STORY.md` §6, `docs/HUB.md` |
| The Subagents and the ranch | `docs/SUBAGENTS.md`, `docs/RANCH.md` |
| Claude himself, in the hub and in a run | `docs/HUB_PEOPLE.md` §7, `docs/FOLLOWER.md` |
| Menus, HUD, invites, voice (parked) | `docs/HUD_AND_UI.md`, `docs/LOBBY.md`, `docs/VOICE.md` |
| Camera, player moves | `docs/CAMERA.md`, `docs/MOTION.md` |
| Sound and music | `docs/SOUND.md` |
| Modules, saving, dimensions, dependencies | `docs/TECH_ARCHITECTURE.md` |
| **Designing any branch, enemy, boss, chest or world**: what the director sees and does there | `docs/dev/ORCHESTRATION.md` §3a, `docs/dev/DIRECTOR_HARNESS.md` §7 |
| **Working alone,** or beside other agents | `docs/dev/ONE_CHAT.md`, `docs/dev/ORCHESTRATION.md` (§9) |

`docs/archive/` is history. Never build from it. Words: a layer has a **main area** and **branches** (code and older notes say *wing*, and *hub* or *hall* for the main area).
The **hub** is the place between runs.

## Build and run

```bash
./gradlew build          # compile + jar -> build/libs/killclaude-<version>.jar
./gradlew runClient      # dev client, opens on the game's main menu (game dir: run/)
./gradlew runPlayground  # dev client that opens the playground test world by itself (docs/dev/PLAYGROUND.md)
./gradlew playtestPack   # an .mrpack for a friend -> build/playtest/ (docs/dev/PLAYTEST_PACK.md)
scripts\playtest.cmd     # Windows, by double-click: version, .mrpack, play (docs/dev/PLAYTEST_BUTTON.md)
./gradlew runServer      # dedicated server, --nogui
./gradlew runGameTestServer          # all game tests, 4 minutes; -Ptests=<part of a name>,... for some, =failed, -Ptimes=<n>
./gradlew runMenuSelfTest # presses the main menu's buttons, with screenshots -> build/selftest/menu/
./gradlew runLobbyHost    # with runLobbyGuest: two robots go through the invite lobby (docs/LOBBY.md)
./gradlew levelViews -Plevel=<id>   # pictures of a level without a game, and its checks (-Pviews=<camera>,...) -> build/room-review/views/
./gradlew runRunSelfTest  # a robot plays whole runs (-Pruns=<n>, -Pseed=<first>) and checks nothing is left behind
./gradlew runRunSelfTest -Pboss=line_of_sight  # the robot fights that branch's boss instead -> pictures in build/room-review/boss/
./gradlew runRunSelfTest -Players=2 # each run goes on into a second layer (docs/dev/SAVING.md)
./gradlew runRunSelfTest -Pwhole    # as the hub starts a run: every layer, and what the profile keeps
./gradlew runRunSelfTest -Pguest  # with runRunGuest: two clients play whole runs, and one loses the connection (docs/LOBBY.md)
./gradlew roomShots -Proom=level:<id>   # screenshots of a level (ids: rooms/level/Levels) -> build/room-review/levels/
./gradlew playtestReport  # what ran out and what killed people, in runs played here -> build/playtest-report.html (docs/dev/PLAYTEST_STATS.md)
```

No display: `scripts/cloud-client.sh` (`docs/dev/CLOUD.md`).

A dev client is "up" when `run/logs/latest.log` shows
`Kill Claude client loaded` followed by `Sound engine started`.

Versions are pinned in `gradle.properties` (NeoForge, Parchment, GeckoLib). Change them there only.

## Code layout

`src/main/java/com/killclaude/` — one package per module; each `package-info.java` states its job.

| Package | Responsibility |
|---|---|
| `world` | The game's own save and where logins land (`Home`), the run stash and the test arena |
| `playground` | The dev test world and its menu (Q). A new page is one class marked `@PlaygroundStation`, in your own package |
| `lobby` | The invite lobby: row at the hub's way in, fixed camera, starting items, e4mc |
| `voice`, `setup` | Voice chat (parked, `docs/VOICE.md`); first-time setup |
| `join` | Turns away players without the mod or with another build |
| `watch` | Watching a run instead of playing: who joins mid run, and the bench in the hub |
| `run` | Run state machine, party, wools and finale, difficulty, revive, starting items |
| `layout` | Every layer as one definition (`Layers`), the branches (`Wings`), and what a seed picks from them |
| `rooms` | Sculpting (`sculpt`), layer styles (`style`), building blocks (`building`), a level's life in a run (`level`), the worlds (`content/<world>`: land, layer class, branches in `built/` and `hidden/`; `content/parked`), chests (`chest`), shrines (`shrine`), combat room sets (`sets`), the floor final bosses share (`finale`). `kit`, `shell`, `def`, `bake`: old test rooms, don't build with them |
| `combat` | Stats, damage pipeline, triggers, statuses (`status`), weapons, abilities, tools |
| `items` | Passive item registry, proc handlers |
| `talk` | Conversations |
| `subagent` | The pets: who has which, their body, their abilities |
| `ranch` | What runs pay, what is built, food, sewing |
| `follower` | Claude himself in a run: comes along, never fights |
| `physics` | Sable bridge (the only place that imports Sable), bodies per room, Tool Use grab, physics damage |
| `enemy` | Entities, AI goals, projectile patterns, spawning what the Pacer asks for |
| `director` | The Pacer: traditional (non-model) director for waves, pickups and loot |
| `ai` | The live director: what he sees, decides and plays, the stand-in (`docs/dev/DIRECTOR_HARNESS.md`). `ai/model`: the connection to Claude and others, the host's key, the money |
| `stats` | What happened in each run, and the report made from many |
| `sound` | Music: the one list of songs, what plays when, the jukebox; water and air; `KcSounds` for sounds with names of ours |
| `meta` | Unlocks, challenges, per-player save data |
| `credits` | The credits, after a win and on the main menu |
| `client` | Main menu and pause menu (`client/menu`), HUD, effects, damage numbers (our only keybinds in a run: Claude's offers) |
| `camera` | Tilt, shakes, the view from behind (V), films |
| `motion` | Player moves |
| `net` | Custom payloads |
| `dev` | Self-tests, robots, photo mode |

Entry points: `KillClaude` (common, `@Mod`) and `client/KillClaudeClient` (`@Mod(dist = CLIENT)`).

## Conventions

- **Client/server split.** Anything touching `net.minecraft.client` lives in `client` (or a
  `client` subpackage of a module) and is never referenced from common code. Must run on a dedicated server.
- **Two views.** Seen from behind by default, own eyes on V. Build and check both (`docs/CAMERA.md` §3).
- **Server-authoritative.** Gameplay state and damage are decided on the server. The client only predicts
  its own animations and movement abilities. Animation triggers go out from the server (`triggerAnim`).
- **Registries** use `DeferredRegister` in the module that owns the content, wired from the `KillClaude`
  constructor via the mod event bus. No static-init side effects.
- **A new feature gets its own package** and one line in `KillClaude`. Wiring rules: `docs/dev/ORCHESTRATION.md` §3.
- **Thin version wrappers.** Keep Minecraft/NeoForge-version-specific calls behind small helpers, for a later port.
- **AI calls** never run on the server tick thread; every call has a hard timeout and a rule-based
  fallback returning the same schema.
- **Dev commands** live under `/killclaude ...` (TECH_ARCHITECTURE §6).
- Every inside-run state change must be undoable on any exit route (win, wipe, disconnect, crash).
  The hub stash is written to disk immediately.
- Translation keys go in the feature's own file under `src/main/lang/en_us/` (the build joins them into one); no hard-coded player-facing strings. Playground labels, seen only by testers, are plain text in the page's class.
- Text naming a key or button shows its keycap (`docs/HUD_AND_UI.md` §1b).

## Models and animation (GeckoLib + Blockbench)

- **Only Claude's Blockbench thread makes models.** It works through one queue (`docs/ENEMIES.md` §8). Others write a brief and build on a stand-in meanwhile.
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
  ROADMAP §4 says what to ask first.
- **Anything the user should try gets a playground button** in the same slice ([docs/dev/PLAYGROUND.md](docs/dev/PLAYGROUND.md)). Don't ask them to type commands.
- **The trunk is `main`.** Branch from it, pull requests into it.
- `C:\hackerman\Kill-Claude` on the user's PC is where they play. Don't switch its branch, pull, build or stop a program there unless asked. Use a worktree.
- **Versions** (james, 2026-12-29): 0.2.1, 0.2.2 and so on are fixes and playtest feedback, new content included. 0.3.0 is a big content update. No `-b` builds. One `docs/CHANGELOG.md` entry each.
- When a plan changes, rewrite the passage. Don't stack notes on it. Status goes in ROADMAP only.
- Test what you changed, not everything: the table is in `docs/dev/ORCHESTRATION.md` §5a.
- Say what was checked and what wasn't: "A robot crossed it, no person has."
