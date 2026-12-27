# M1 player kit — Blade, Repeater, double jump, input

> **2026-11-30: the Repeater, its Bolt entity and the charge bar are removed.** Guns are Iron's Arms guns (COMBAT_AND_ITEMS §2.2). The Repeater sections below are history.

Code: `combat/weapon/**` (common) and `combat/weapon/client/**` (moved from `combat/kit` at the start of M1b) (client only). Numbers live in
`KitTuning`; the table below mirrors it. Change both together.

| File | Job |
|---|---|
| `KitModule` | Entry point: registries, network hooks, server events |
| `KitRegistry` | Blade and Repeater items, Bolt entity type, `heldWeapon(player)` |
| `KitServer` | Per-player state, input validation, swings, shots, cooldowns, air-jump validation |
| `KitTargeting` | Valid targets, cone and cylinder hit shapes, line-of-sight |
| `BoltEntity` | Repeater projectile; swept-ray collision on the server |
| `KitFx` | Server-sent particles and sounds; the teal particle colours |
| `client/KitClient` | Entry point: key mappings, renderer, tick hooks |
| `client/KitInputClient` | Input capture, vanilla suppression, charge and combo HUD mirrors |
| `client/AirJumpClient` | Predicted double jump and its momentum |
| `client/BoltRenderer` | Code-drawn teal streak |

## Tuning

Times are ticks (20 per second), distances blocks, speeds blocks per tick.

### Blade

| What | Value |
|---|---|
| Swing interval (hits 1 and 2) | 6 ÷ ATTACK_SPEED |
| Recovery after the cleave | 9 ÷ ATTACK_SPEED |
| Combo reset | 16 after the last swing started (or swing cooldown + 7 if that is longer) |
| Hits 1 and 2 | 12 damage, range 3.2, 110° arc, kind MELEE |
| Hits 1 and 2 knockback | 0.35 away, 0.1 up |
| Hit 3 (cleave) | 20 damage, range 3.8, **360° (a spin, since 2026-11-30)**, kind AREA, hit-stop 3 |
| Combo feedback | No HUD pips (removed 2026-11-30). Arcs drawn over 3–4 ticks, alternate directions, rising pitch, own first-person hand motion per hit ([../m1b/arsenal.md](../m1b/arsenal.md) §6) |
| Cleave knockback | 0.9 away, 0.25 up |
| Cleave step | client adds 0.45 forward to its own velocity |
| Point-blank | within 0.9 of the target's edge always hits, whatever the facing |
| Vertical reach | 1.0 below the feet to 2.6 above them; up to +1.5 in the direction of the pitch |
| Rising slash cooldown | 80 ÷ COOLDOWN_RATE |
| Rising slash | 15 damage, radius 2.6, from 1.0 below the feet to 3.5 above, kind MELEE |
| Rising slash, player | vertical velocity 0.95, keeps 60% of horizontal velocity, fall distance reset, air jump refunded |
| Rising slash, launchable enemy | impulse 0.9 straight up |
| Rising slash, other enemy | 0.3 away, 0.2 up |
| Primary lockout after rising slash | 3 |

### Repeater

| What | Value |
|---|---|
| Fire interval | 4 ÷ ATTACK_SPEED |
| Bolt | 5 damage, speed 2.4, range 32, spread 1.5°, no gravity, kind RANGED |
| Bolt knockback | 0.08 along the shot |
| Bolt hit-stop | 1 (not the default 2; see "Decisions") |
| Hitbox inflation for bolts | 0.25 on every side |
| Charge time | 5 minimum (server accepts 4), 20 full |
| Charged shot | 15 → 45 damage, linear from 5 to 20 ticks of charge; pierces every enemy once; stops on blocks |
| Charged shot flight | speed 3.6, range 48 |
| Charged knockback | 0.3 → 0.8 along the shot, plus 0.15 up |
| Charged hit-stop | 2, or 3 at full charge |
| Charged cooldown | 60 ÷ COOLDOWN_RATE, starts when the shot fires |

### Double jump

| What | Value |
|---|---|
| Air jumps | client assumes 1; server checks `Stat.AIR_JUMPS` |
| Upward velocity | 0.42 × 1.1 + jump boost |
| Speed along the ground | `combat/Momentum`, COMBAT_AND_ITEMS §2.5 |

## Input flow

1. Each client tick `KitInputClient` works out whether the kit owns the mouse: the player is alive, not a
   spectator, in a combat zone, and holds the Blade or Repeater in the main hand.
2. While it does, `InputEvent.InteractionKeyMappingTriggered` is cancelled for attack and use (both hands,
   no swing), so vanilla attacking, block breaking and item use never start. Swap-offhand clicks are
   discarded too, so F cannot move the weapon to the off hand.
3. The client polls the attack and use keys and sends `ActionInputPayload(slot, pressed)` only on edges.
   A release is sent when a screen opens, the weapon changes, or the player leaves the zone.
   - On a weapon change the releases go out one tick late, so they arrive after the vanilla hotbar-slot
     packet. Sent at once, the release would reach the server while it still saw the old weapon, and a
     Repeater charge would fire on the swap.
   - After a weapon switch a still-held LMB re-presses under the new weapon, so fire carries across a swap.
   - A still-held RMB does not: it must be released and pressed again. Otherwise swapping to the Blade
     while charging would fire a rising slash.
4. *(Removed 2026-11-16: the Ability/Tool/Movement keys. `ActionSlot` is now just PRIMARY and SECONDARY,
   and vanilla F swap-offhand is no longer swallowed while a weapon is held.)*
5. On the server `KitServer.onActionInput` checks alive, not spectator, in a zone, and re-reads the held
   weapon. A press acts at once (not on the next tick); `KitServer.tick` (player tick, server side) keeps
   held inputs going.
6. Server state per player is a transient map entry: held inputs, combo step, cooldown end ticks, charge
   start, air jumps used. It is dropped on logout, dimension change, respawn, on leaving the zone, and when
   the server stops. A weapon change clears held inputs, the charge and the combo.
7. Every cooldown start sends `CooldownPayload(slot, total, remaining)`. A weapon change sends PRIMARY
   cleared and SECONDARY set to the new weapon's remaining cooldown, because the two weapons' secondaries
   share one HUD slot but have separate cooldowns on the server.

Holding RMB counts as a buffer: with the Blade, a held RMB fires the rising slash the moment its cooldown
ends; with the Repeater, the charge starts the moment the cooldown ends.

Attack-speed scaling keeps the fractional tick: at 6.6 ticks per swing the swings land 7, 6, 7, 7, 6…
apart, so a 10% bonus is a real 10%.

## Predicted on the client, decided on the server

| Thing | Client | Server |
|---|---|---|
| Swings, shots, hits, damage, knockback | nothing | everything |
| Swing animation | plays when the server's `swing(hand, true)` arrives | sends it to everyone including the attacker |
| Swing and shot sounds and particles | plays what the server sends | sends them |
| Cooldowns | counts down what the server sent | owns them, in ticks |
| Charged-shot cooldown | shows a 60-tick cooldown the moment a valid charge is released | sends the real one; if it refused the shot it sends the true state |
| `chargeProgress` | counts ticks while RMB is held on the Repeater and SECONDARY shows ready | measures the charge itself between press and release |
| `comboStep` | advances 1→2→3→1 on each fresh PRIMARY `CooldownPayload` while the Blade is held; drops to 0 on the same timeout rule as the server, and on weapon change | owns the real step |
| Cleave forward step | adds the impulse to itself when its `comboStep` becomes 3 | nothing |
| Rising slash launch | receives the velocity (`hurtMarked`) | sets it from the client's last reported movement |
| Double jump | moves at once, plays its own puff and sound, sends `AirJumpPayload` | checks the count, resets fall distance, fires `ON_JUMP`, shows the puff to other players |
| Air jump refill on landing | on its own `onGround` | on `onGround` in the player tick, and on `LivingFallEvent` |
| Air jump refund from rising slash | on the fresh SECONDARY `CooldownPayload` while the Blade is held | when the slash fires |
| `ON_LAND` | nothing | fired on the air→ground change for players in a zone |

Notes on these:

- `comboStep` and the refund key off the cooldown payload, not off key presses. The server sends exactly
  one fresh PRIMARY cooldown (`remaining == total > 0`) per swing and one fresh SECONDARY cooldown per
  slash, so the client cannot count a swing the server refused. The weapon-change re-sync is never
  "fresh" in that sense unless it happens on the very tick the slash fired.
- `KitClient.init` chains onto `KcNetwork.onCooldown` (it calls the handler `KillClaudeClient` installed,
  then its own). This depends on `KillClaudeClient` assigning the hook before calling `KitClient.init`,
  which it does today.
- An air jump the server refuses (over the limit) is not undone: the player has already moved. It just
  does not reset fall distance or fire `ON_JUMP`.
- The double jump fires only on a new jump-key press while airborne, and never on the tick the player
  left the ground by jumping (the client records at the start of each tick whether it was grounded).
  Holding space does nothing. Walking off a ledge and pressing jump is the air jump.
- There is no lag compensation. The server uses its own view of the player's position and look at the
  moment the input arrives.

## Targets

Any living entity in the same level that is not a player, not an armor stand, not a spectator, and not dead
or removed. `KcEnemy` is not required. No PvP.

Melee needs line of sight from the attacker's eye to the target's middle or top. Bolts stop on any block
with a collision shape.

## Key conflicts

None. We register no keybinds (COMBAT_AND_ITEMS §2, decided 2026-11-16). From M1b, Iron's Arms brings its own Reload (R) and modifier-screen (G) keys; our guns use them.

## Decisions made here

- **Bolt hit-stop is 1 tick.** The pipeline default of 2 at five hits a second would freeze a target for
  half of every second it is under fire.
- **Blade cone is yaw-only.** Pitch never shrinks the shape; it only shifts the vertical band. Tokens at
  the feet and enemies launched just above the player are both inside it.
- **The cleave step is applied by the client**, as an addition to its own velocity. A server-set velocity
  would overwrite the player's real movement with a one-tick-old estimate.
- **Player colour is teal** (dust particles, bolt streak, item accents). Orange, blue, purple and white
  stay with the enemy colour language.
- **Items go in the vanilla Combat creative tab.** No new tab, so no new lang key.
- **Opening a screen while charging fires the shot.** The client only has "released" to send; the server
  cannot tell why. A weapon swap does cancel the charge, because the server sees the held item change.

## Not done in M1

- No client-side prediction of swing or shot effects; they wait for the server round trip.
- Other players do not see or hear a Repeater charging.
- The Repeater item texture is a placeholder; neither weapon has a 3D model.
