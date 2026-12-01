# M1 Combat Slice — shared contract and design calls

The contract code is the source of truth; this file records *why* and who owns what.
Each module adds its own notes beside this file (`docs/m1/<module>.md`).

## Design calls (director)

1. **Combat HP is vanilla health.** Inside a combat zone the combat core adds a transient max-health
   modifier so `getMaxHealth()` equals `Stat.MAX_HEALTH` and heals to full. *(Was 100 with a custom
   bar; since 2026-11-16 it is 20 with vanilla hearts, HUD_AND_UI v0.3.)* The HUD hides XP only. Death, syncing and
   client prediction come for free; leaving the zone removes the modifier (undoable by construction).
2. **Only pipeline damage counts in a combat zone.** Every hit is `Combat.api().damage(DamageEvent)`,
   applied with damage type `killclaude:combat`. Any other damage source (fall, vanilla mobs, fire…)
   is cancelled there, except void / `/kill`. No i-frames: `invulnerableTime` is zeroed per hit.
   *(M1b: hunger and natural regen are on; starving and drowning damage are allowed.)*
3. **Combat zone** = `CombatZones.isCombatZone` = the arena dimension for now (run dimension in M2).
4. **Weapons are real items** in the hotbar (Blade slot 1, Repeater slot 2). The held weapon decides
   what LMB/RMB do. Vanilla attack/use/break is suppressed while holding one in a combat zone.
5. **Arena has a minimal stash.** `/killclaude arena` snapshots inventory, XP, health, food, effects,
   game mode and position to a player attachment (saved to disk), clears, gives the kit, sets
   adventure mode. Any exit (leave command, death, logout/login, dimension change, crash) restores.
   This is a small stand-in for the M0 `isolation` module and will be replaced by it.
6. **Death in the arena** does not kill: lethal damage resets the player to the arena spawn at full HP
   and clears enemies. Downed/ghost/revive are M2+.
7. **Hit-stop** is 2 ticks by default: server freezes the *target's* tick; clients freeze the local
   player's swing/camera feel when they are attacker or target. Never freezes the whole server.
8. **Enemy projectiles are code-rendered** emissive cubes with a spin in the colour-language colour
   (no GeckoLib model yet). Blockbench work in M1 is only Token, Cursor, Spinner.
9. **Telegraph time** lives in `EnemyTimings` (server needs it; animations are client assets). The
   `telegraph_<attack>` animation must be exactly that long.
10. **Double jump** is client-predicted, server-validated (`AirJumpPayload`). Still provisional per
    ROOMS_AND_PUZZLES §4a.

## Ownership (one writer per path)

| Owner | Paths |
|---|---|
| director (contract) | `KcIds`, `KillClaude`, `client/KillClaudeClient`, `client/ClientCombatState`, `net/*`, `combat/{Stat,StatSheet,DamageEvent,CombatApi,Combat,CombatZones,ActionSlot,ProjectileColor}`, `enemy/{KcEnemy,KcEnemyProjectile,EnemyTimings}` |
| arena | `world/**`, `data/killclaude/dimension*/**`, `/killclaude` command root |
| combat-core | `combat/CombatModule` + `combat/core/**`, `data/**/damage_type/**` and its tags |
| player-kit | `combat/weapon/**` (was `combat/kit`, moved for M1b; incl. `client/`), item models/textures |
| enemies | `enemy/**` except the three contract files (incl. `client/`) |
| hud | `client/hud/**`, `client/fx/**` |
| models | `art/models/**`, `assets/killclaude/{geo,animations,textures}/entity/**` |

Contract files change only through the director. If a module needs a contract change it reports it
instead of editing.

## Enemy model contract

| Enemy | Hitbox (w × h) | Look | Attack anims |
|---|---|---|---|
| Token | 0.6 × 0.6 | Small hopping cube-critter, a chunky coin/chip with stubby legs and a bite | `telegraph_bite` 0.5 s, `attack_bite` |
| Cursor | 0.6 × 1.6 | Floating text-caret / pointer construct, hovers, no legs | `telegraph_beam` 0.8 s, `attack_beam` |
| Spinner | 1.0 × 1.4 | Stationary turret: heavy base, rotating head with emitters | `telegraph_spiral` 1.0 s, `attack_spiral` (loop) |

All also have `idle` (loop), `move` (loop), `hurt` 0.25 s, `death` 0.6 s, `spawn` 0.8 s.
Files: `geo/entity/<name>.geo.json`, `animations/entity/<name>.animation.json`,
`textures/entity/<name>.png` (64×64) and `<name>_glowmask.png`. Emissive accents are orange for
Spinner and Cursor (they fire orange), white for Token.

## Verification

`gradlew runGameTestServer` runs `dev/SmokeGameTests.combatSlice`: a fake player enters the arena,
is bitten by Tokens, kills Tokens with the Blade, sits through wave 4 (projectiles spawn, cap holds,
death reset fires), leaves, and gets its inventory and max health back. Server side only. The
game-test server cannot load datapack dimensions, so that run hosts the arena in the Nether via
`-Dkillclaude.dev.arenaDimension` (set in `build.gradle` for that run only). Nothing client-side
(HUD, models, telegraphs, damage numbers, input feel) is covered by an automated check.
