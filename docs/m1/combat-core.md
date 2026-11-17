# M1 — Combat core

Implements `CombatApi` (`combat/core/CombatCore`), installed synchronously from `CombatModule.init`.
Game-bus wiring is in `combat/core/ZoneRules`. Server thread only; nothing here touches client classes.

## Stats

- `value = (base + ΣADD) × ΠMULTIPLY`, cached per stat, recomputed lazily after a change.
- Modifiers are keyed by (source, stat); setting again replaces, `removeModifiers(source)` drops all of a source.
- Players: sheet keyed by UUID, so it survives respawn; dropped on logout (LOWEST priority, so other
  logout handlers can still read it). Other entities: keyed by identity, dropped on `EntityLeaveLevelEvent`,
  plus a sweep every 200 ticks. A removed entity gets a working but unstored sheet (no leaks).
- Non-players have `CRIT_CHANCE` base 0. Nothing is saved (M1).
- Called with a client-side entity, `stats()` returns a shared **read-only default** sheet. Stats are not
  synced to clients yet.

## Damage pipeline (`damage(DamageEvent)`)

0. Reject (`DamageResult.NONE`) if cancelled, client side, target dead, or target not in a combat zone.
1. Attacker modifiers: `amount × DAMAGE`. Crit: if `canCrit` and not already flagged, roll attacker
   `CRIT_CHANCE`; a crit multiplies by `CRIT_MULTIPLIER`. `noCrit()` clears the flag. No attacker: no
   roll (a pre-set `crit = true` uses the base ×2).
2. `ON_HIT` (owner attacker, other target), then `ON_CRIT` if crit. Re-check cancelled / target alive.
3. Defender modifiers: `amount × (1 − clamp(DAMAGE_REDUCTION, 0, 0.9))`.
4. `ON_DAMAGE_TAKEN` (owner target, other attacker). Stop if cancelled, amount ≤ 0, or target died meanwhile.
5. Apply: `invulnerableTime = 0`, then `target.hurt(killclaude:combat source, amount)`; causing entity =
   attacker, direct entity = `event.direct` (or the attacker). If vanilla refuses the hit the result is NONE.
6. Knockback: `event.knockback × attacker KNOCKBACK` added to velocity. Mobs: `hurtMarked`. Players: a
   motion packet is sent at once and the server-side velocity is put back (it would otherwise linger and
   stack into the next hit).
7. Hit-stop on the target for `hitStopTicks`.
8. `ON_KILL` (owner attacker, other target) if the target is dead after the hit.
9. `HitFeedbackPayload` to players tracking the target, the target and the attacker (no duplicates).
   Position is the target's upper body with a small random offset; amount is the damage handed to vanilla.

Triggers: handlers may edit `event.amount` / `event.cancelled`. A handler exception is logged and skipped.
`fireTrigger` and the pipeline's own triggers do nothing when `procDepth > MAX_PROC_DEPTH`; the hit itself
still lands, so a chain ends with a plain hit. The pipeline is re-entrant: a handler may call `damage`
again (use `proc(coefficient, depth + 1)`). A handler that sets `crit = true` itself must scale the amount.

## Damage type `killclaude:combat`

`scaling: never` (difficulty never changes it), `exhaustion: 0`. Tags (all `replace: false`):

| Tag | Effect |
|---|---|
| `bypasses_armor`, `bypasses_wolf_armor` | no armor reduction, no armor durability loss |
| `bypasses_enchantments` | Protection ignored |
| `bypasses_effects`, `bypasses_resistance` | Resistance effect ignored |
| `bypasses_shield` | cannot be blocked |
| `bypasses_cooldown` | i-frames ignored (we also zero `invulnerableTime`) |
| `no_knockback` | vanilla knockback off; ours is step 6 |
| `no_impact` | vanilla does not reset the target's velocity on hit; a hit without knockback keeps the player's momentum |

Not tagged `no_anger` (mobs still record who hit them) and not `bypasses_invulnerability` (creative
players and spawn protection are respected).

## Combat-zone rules (`CombatZones.isCombatZone`)

- **Only pipeline damage.** `LivingIncomingDamageEvent` (default priority) cancels everything that is not
  `killclaude:combat`, except `bypasses_invulnerability` sources (void, `/kill`). Players and mobs alike.
- **Max HP.** Transient modifier `killclaude:combat_max_health` on `MAX_HEALTH` so max health equals
  `Stat.MAX_HEALTH`. Applied with a full heal on login / dimension change / respawn into a zone (default
  priority) and re-checked every player tick, which also picks up stat changes and any missed route.
  Raising the stat does not heal; lowering clamps. Leaving removes the modifier and clamps health.
- **Hunger and regen are vanilla (M1b, 2026-11-16).** The food pin and the `LivingHealEvent` cancel
  are gone. Starving (`minecraft:starve`) and drowning (`minecraft:drown`) damage pass the
  only-pipeline rule. `CombatApi.heal` works anywhere and clamps to max health.
- `Stat.MAX_HEALTH` base is **20** (was 100).

## Hit-stop (server)

`hitStop(entity, ticks)` cancels the entity's `EntityTickEvent.Pre` for exactly that many of its ticks
(AI, movement, timers). Its velocity is parked and zeroed for the duration and given back on the last
frozen tick, so the launch plays out when the freeze ends. Repeated calls keep the longer duration.
Players are never frozen. Entries are dropped when the entity leaves the level and swept each server tick.

## Known limits

- A new or respawned `ServerPlayer` has 60 ticks of vanilla spawn protection; pipeline hits return NONE then.
- Player-vs-player hits follow vanilla PvP/team rules; creative and spectator players take no damage.
- Absorption hearts soak pipeline damage before health.
- Other max-health attribute modifiers (gear) add on top of `Stat.MAX_HEALTH`.
- `killed` is read after vanilla death handling: if something cancels the death and restores health
  (arena), `killed` is false and `ON_KILL` does not fire.
- Passengers of a frozen entity keep ticking.
