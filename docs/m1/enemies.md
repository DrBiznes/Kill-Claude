# M1 enemies — Token, Cursor, Spinner, projectiles, telegraphs

Owner: enemies module (`com.killclaude.enemy`, client code in `enemy/client`). Telegraph lengths live in
the contract file `EnemyTimings`; everything else below is a constant in the enemy's own class.

## Stats and timings

20 ticks = 1 s. "T" = value comes from `EnemyTimings`.

| | Token | Cursor | Spinner |
|---|---|---|---|
| Teaches | area damage | sidestep | find the gap |
| HP (`MAX_HEALTH`) | 12 | 40 | 80 |
| Hitbox | 0.6 × 0.6 | 0.6 × 1.6 | 1.0 × 1.4 |
| Movement | ground, ~5.1 blocks/s (`MOVEMENT_SPEED` 0.34) | hovers 1.2 above floor, ±0.08 bob, blinks | none, immovable |
| Launchable | yes | no | no |
| Attack | `bite` | `beam` | `spiral` |
| Trigger | target within 1.8 (horizontal), on ground, line of sight | after each blink | target within 24 |
| Pre-telegraph | — | AIM 10 ticks (tracks target) | — |
| Telegraph | 10 (T) | 16 (T), white floor line | 20 (T), white floor ring |
| Attack | lunge 0.45 b/tick, hit window first 3 ticks, state lasts 6 | 3 shots, 3 ticks apart | 80 ticks, 2 arms, volley every 3 ticks, 13° per volley |
| Damage (20-HP player, was ×5) | 1.6 MELEE `ATK_TOKEN_BITE` | 2.4 RANGED `ATK_CURSOR_BEAM` per shot | 2.0 RANGED `ATK_SPINNER_SPIRAL` per shot |
| Projectile | — | ORANGE, 12 b/s, lives to the end of the line | ORANGE, 7 b/s, 55 ticks (19 blocks) |
| Recover | 15–21 ticks (random, so a swarm desyncs) | 25 ticks, then blink | 40 ticks, rotation direction flips |
| Spawn / death | 16 (T) harmless / 12 (T) then particle pop | same | same |

All enemies: no drops, no XP, never despawn, fire-immune, no fall damage, no vanilla contact damage
(there are no vanilla goals at all), `MobCategory.MISC` (so peaceful difficulty and mob caps ignore them).

### Targeting
Nearest living, non-spectator player in the same level, only inside a combat zone (`CombatZones`), range 48.
Re-evaluated every 10 ticks; the current target is kept unless another player is at least 25 % closer.
Creative players are targeted (useful for testing; the damage pipeline decides whether they take damage).

## State machine

`KcEnemyEntity` runs one explicit machine instead of vanilla goals:

```
SPAWNING ──16t──> IDLE ──target──> MOVE / AIM ──> TELEGRAPH ──T──> ATTACK ──> RECOVER ──> MOVE / IDLE
                                                       any state ── health 0 ──> DYING ──12t──> removed
```

- All timing is `stateTicks`, incremented once per executed AI tick. Hit-stop cancels whole entity
  ticks, so a frozen enemy just does not advance: telegraphs can only get longer, never shorter.
- TELEGRAPH is a commitment: aim is locked when it starts, a hit does not interrupt it (no stagger in M1),
  and losing the target does not cancel it.
- Mid-attack state is not saved; a reloaded enemy restarts from IDLE (and does not replay `spawn`).

Per enemy:

- **Token** `IDLE → MOVE → TELEGRAPH → ATTACK → RECOVER → MOVE`. In MOVE it paths (vanilla ground
  navigation, re-path every 5 ticks) to a personal slot 1.3 blocks from the target, on its own side of
  the target and fanned out by an id-based offset of up to ±40°, so a swarm arrives as a loose arc.
  Vanilla entity pushing keeps them from stacking. The bite locks a direction, lunges along it, and
  damages the first player whose centre is within 0.75 (horizontal) of the Token during the first
  3 lunge ticks and whose feet are no more than 0.8 above the Token's. Reach from where the telegraph
  started is therefore about 2.0 blocks, straight ahead. Dodges: step back, sidestep (> 0.75 off the
  line), or be in the air (a jump started 3–8 ticks before the lunge, or any double jump).
- **Cursor** `IDLE → [blink] AIM → TELEGRAPH → ATTACK → RECOVER → [blink] AIM`. Blink picks a random
  point 8–12 blocks from the target (24 tries): chunk loaded, solid floor within reach, hover box free of
  blocks, line of sight from the body to the target's eyes and along the shot height. If none is found it
  attacks from where it is. It never chooses a spot closer than 8, so it is never closer than 6 by its own
  doing. Shots fly horizontally 1.0 above the floor the line is painted on, starting 0.6 along the line.
- **Spinner** `IDLE → TELEGRAPH → ATTACK (80t) → RECOVER (40t) → IDLE`. Horizontal velocity is zeroed
  every tick and `knockback` / `push` are no-ops, so nothing moves it; gravity still applies so it settles
  if spawned in the air.

### Spinner geometry (verified by arithmetic, not in game)
- Rotation 13° per 3 ticks = 1.51 rad/s; shot speed 7 b/s. Consecutive shots of one arm are 1.05 blocks
  apart radially and `r × 0.227` apart tangentially: centre spacing 1.4 at r = 4, **2.1 at r = 8**, 2.9 at
  r = 12. A player (0.6 wide) plus the shot hit box (0.55 wide) needs 1.15, so an arm can be walked
  through from about 6 blocks out, comfortably at 8+. Inside ~5 blocks it is effectively a wall.
- The two arms are 14.5 blocks apart radially along any ray, i.e. an arm sweeps past a fixed spot every
  2.1 s. Standing still at r = 8 a volley lines up with you on roughly two passes in three.
- Shots fly at floor + 0.9; the hit box spans floor + 0.625 … 1.175. A shot takes ~3.3 ticks to cross a
  standing player. A single jump has its feet above 1.175 for only 2 ticks (apex 1.25), so a **single
  jump does not reliably clear a shot**; a **double jump does** (well above 1.175 for 10+ ticks).
  Strafing through the gaps is the intended answer, double jump is the escape.

## Projectiles

One entity, `killclaude:enemy_projectile` (`EnemyProjectileEntity implements KcEnemyProjectile`), spawned
only through `EnemyProjectiles.spawn(...)`, which enforces the rules in one place:

- **Cap**: refuses when live `KcEnemyProjectile`s in the level ≥ `MAX_PROJECTILES_PER_PLAYER` (40) ×
  non-spectator players (at least 1). Refusal returns `null`; callers just skip the shot.
- **Speed** is clamped to 6–12 blocks/s. **WHITE** is rejected (telegraph colour, never a projectile).
- No gravity, constant velocity, limited lifetime, not saved, not summonable.
- Dies on the first collidable block on its path. Hits players only: any living non-spectator player
  whose box overlaps a 0.55 cube around the projectile centre; deals its damage through
  `Combat.api().damage` (`RANGED`, `direct` = the projectile, attacker = owner if still loaded) with a
  0.3 horizontal + 0.08 up knockback along its flight, then dies. It never collides with or hurts
  enemies, and cannot itself be hit.
- `ProjectileColor` and the ground-wave flag are synced. **Ground wave** (the BLUE pattern; unused in
  M1): velocity is flattened, the projectile snaps to the floor each tick, and it only hits players whose
  feet are within 0.5 of that floor, so a jump clears it. PURPLE is only a colour for now.
- Sync: the server sends spawn position + velocity once; client and server both integrate the same
  straight line (`updateInterval` 200 > any lifetime), so there are no position corrections to snap on.

`ProjectilePatterns` holds the direction math: `aimed`, `aimedFlat`, `ring(count, phase)`,
`spiralStep(arms, start, step, volley)`.

Rendering (`EnemyProjectileRenderer`, no model files): full-bright 0.35 cube in the colour with per-face
shading and a slow two-axis spin, a dark rim slightly larger than the cube (readable on white quartz), and
a pulsing translucent 0.61 shell. Ground waves draw as a low wide slab.

## Telegraph sync and rendering

Synced through `SynchedEntityData` on `KcEnemyEntity`:

| Field | Meaning |
|---|---|
| state (byte) | `EnemyState` ordinal |
| state ticks (int) | ticks elapsed in the current TELEGRAPH (0 otherwise), updated every tick during a telegraph |
| aim yaw (float) | direction locked at telegraph start |
| telegraph length (float) | line length, already cut at the first wall (max 20) |
| floor Y (float) | surface the telegraph is painted on; shots are placed relative to it |

The client keeps its own telegraph clock (`+1` per client tick, never behind the synced value) so the fill
is smooth, and a client that starts tracking mid-telegraph picks up the right progress.

`TelegraphRenderer` draws from `RenderLevelStageEvent` (`AFTER_ENTITIES`), iterating the level's entities,
**not** from the entity renderers — so the Cursor's line draws even when the Cursor is off-screen or
frustum-culled. Quads are translucent, unlit (full-bright), depth-tested without depth writes, polygon-offset
and lifted 2–3.5 cm off the floor. Each telegraph is four layers:

1. dark underlay, slightly larger than the shape — this is what makes a white telegraph readable on a
   white floor;
2. faint white of the whole shape (you see the full danger area from tick 0);
3. bright white fill growing with progress (along the line / outward across the ring);
4. over the last 5 ticks the whole shape blinks at full white.

Cursor line: 0.5 wide, from the Cursor to the first wall. Spinner ring: annulus radius 1.0–2.2 at its base.
The Token's bite has no floor telegraph; `telegraph_bite` is the tell.

## Animation

Names are the model contract's. Three controllers per enemy:

| Controller | Plays | Driven by |
|---|---|---|
| `base` | `idle` (loop); `move` (loop) while moving — Token only | client, from movement |
| `action` | `spawn`, `death` (both held on last frame) | synced state, so late trackers see them |
| `action` | `telegraph_<attack>` (held on last frame until the attack starts), `attack_<attack>`, `death` | server `triggerAnim` |
| `hurt` | `hurt` | server `triggerAnim`, on its own controller so a hit never cancels a telegraph |

`attack_spiral` is triggered as a loop and stopped with `stopTriggeredAnim` when the burst ends. No bone
is driven from code; the model's `head` bone is not auto-rotated.

## Known limits / first things to tune
- Spinner shot lifetime is 55 ticks (director call, was 70): one Spinner peaks at ~36 live shots, under the
  solo cap of 40. A Spinner plus Cursors can still hit the cap; aimed shots are then refused. Revisit the cap
  policy (evict oldest spiral shot) if that shows up in play.
- Token bite reach and jump window; Token speed versus player walk speed.
- Enemies are not solid: players can walk through a Spinner.
