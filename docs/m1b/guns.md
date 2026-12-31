# M1b — Guns slice 1: Iron's Arms in the arena

Code: `combat/gun/**`. Classes: `run/classes/StartingClass`. Numbers live in `GunTuning`; this page
mirrors it, so change both together. Design: COMBAT_AND_ITEMS §2.1–2.2, TECH §5a.

First playtest uses **Iron's Arms' own seven guns**. Token Stream, our first gun on its
API, came on 2026-12-25 ([arsenal.md](arsenal.md) §2a).

> **Plan change 2026-11-30, now in code** ([arsenal.md](arsenal.md)). Where this page and arsenal.md
> disagree, arsenal.md wins. The three changes (COMBAT §2.1–2.2, TECH §9 slice 1a):
> - no classes: these become starting item sets, and `StartingClass` / `arena <class>` get renamed;
> - no player modding: the modifier screen is closed everywhere, not only while enemies are near,
>   and the Revolver set no longer starts with a loose modifier;
> - guns are pre-built: modifier sets are baked onto gun stacks by us.

## Dependency

| What | Value |
|---|---|
| Maven | `https://code.redspace.io/releases`, group `io.redspace` (confirmed: the artifact itself is published there, no CurseMaven needed) |
| Iron's Arms | `irons_artifice:1.21.1-1.2.0`, pinned exactly in `gradle.properties`; mods.toml range `[1.21.1-1.2.0,1.21.1-1.3)` |
| irons_lib | `1.21.1-2.4.0` (Iron's Arms needs `[1.21.1-2.2.0,)`) |
| sable-companion | Shipped jar-in-jar inside Iron's Arms. Its POM also lists it, so the Gradle dependency is `transitive = false` |

Sources for reading: `irons_artifice-1.21.1-1.2.0-sources.jar` from the same Maven (unpacked locally
under `.gradle/irons/`, gitignored). We only read it; nothing of it ships.

## Files

| File | Job |
|---|---|
| `ArtificeBridge`, `OwnModifiers`, `own/**` | **The only code that imports Iron's Arms**, with `GunGlowLayer` on the client. The last two register Token Stream and our modifiers on its API ([arsenal.md](arsenal.md) §2a, §2b). The bridge does the rest: damage conversion, aim clamp, starter ammo, gun triggers, G gating, test hooks |
| `GunKit` | Gun, bullet and modifier stacks by id; starter flag. No Iron's Arms types in its signatures |
| `GunTuning` | Ids and numbers below |
| `GunModule` | Wiring; the `killclaude:starter` data component |
| `client/GunClient` | Starter tooltip line |

## Rules

| Rule | How |
|---|---|
| **Bullet damage → our pipeline** | `LivingIncomingDamageEvent` at HIGH (above `ZoneRules`). In a combat zone, damage types in the tag `killclaude:converted_in_combat` are cancelled. When a player caused them and the target isn't a player, they're re-issued as `Combat.api().damage(DamageEvent)` with attacker = shooter, direct = the bullet, amount = Iron's Arms' amount |
| Bullets | Kind `RANGED`, can crit. `sourceId` = the gun's item id. Hit-stop is none if the gun fires every ≤ 2 ticks (Token Stream), 1 tick at ≤ 5 (Clockwork Rifle), otherwise 2 |
| Modifier side effects | Blackpowder Charge explosions (`explosion`/`player_explosion`), Voltaic Core chains (`indirect_magic`), Soulfire (`irons_artifice:soul`): kind `AREA`, no crit, proc coefficient 0.5, no hit-stop. Without this they'd silently do nothing in a zone |
| Knockback | Iron's Arms applies its own bullet knockback after `hurt()`. Hit-stop parks it and releases it, so we add none |
| No friendly fire | Player bullets never hurt players in a zone |
| **Aim clamp** | `GunShootEvent.Pre`: the fire direction is rotated toward the server's view of the look until it's within **20°**. The server look is about a tick old, so 20° allows a fast flick and only stops shots aimed somewhere you aren't looking |
| **Starter guns use ammo** (user call, 2026-12-27; they were unlimited) | The `killclaude:starter` flag only marks a set's weapon, so the weapon shrine won't gamble it. The Revolver set brings `GunTuning.STARTING_BULLETS` (64, one stack) and `director/Pacer` supplies the rest |
| **G is locked** (replaced the room-clear rule, 2026-11-30) | Mixin on Iron's Arms' open-menu packet: refused for every gun in a zone and for our builds everywhere (`GunLock`), with an action-bar message. A `PlayerContainerEvent.Open` backstop closes the menu if anything else opens it |
| Triggers | `ON_SHOT` on `GunShootEvent.Post`. `ON_EMPTY` when that shot left the magazine empty. `ON_RELOAD` when a reload of the held gun finishes having loaded rounds (polled per player tick; Iron's Arms has no reload event) |
| Glass | Iron's Arms bullets always break `#c:glass_blocks` / panes. `ZoneRules` now cancels every `BreakEvent` in a zone unless the block is `killclaude:buildable` (empty for now; the Build Kit fills it). Blocks still show crack progress, but never break |

## Classes and commands

```
/killclaude arena                       enter with the M1 kit (Blade; the Repeater was removed)
/killclaude arena <class> [<players>]   enter as that class, or swap kit in place if already inside
/killclaude arena give guns             all 7 Iron's Arms guns (full magazines) + 128 bullets
/killclaude arena give ammo [<count>]   bullets (default 128)
/killclaude arena give modifiers        every Iron's Arms modifier item
/killclaude arena give item <item> [<count>]
```

| Class | Kit now | Missing |
|---|---|---|
| `duelist` | Blade | Scroll of Interrupt |
| `gunslinger` | Blackpowder Revolver (starter) + 1 random common modifier **as an item**, to install with G when the room is clear | Scroll of Interrupt |
| `mage` | refused: Spark Wand not built | everything |

Swapping class replaces the whole arena inventory. The stash is untouched.

**Common modifier pool** (Iron's Arms has no rarity, so this is Claude's first guess): Gun Oil (+25%
reload), Hair Trigger (+50% fire rate), Steel Core (+2 piercing), Lead Core (+25% damage, slower),
Overcharged Powder (+15% damage, faster bullets, more recoil), Wind Chamber (halves the in-air
accuracy penalty).

## Damage scale (for tuning)

Iron's Arms' numbers sit on a vanilla scale, which is ours. They pass through 1:1, before our DAMAGE
stat and crits. Bullet damage also falls off with bullet speed.

| Gun | Damage / shot | Fire delay | vs Token (12 HP) |
|---|---|---|---|
| Blackpowder Revolver | 10 | 10 ticks | 2 shots |
| Six Shooter | 8 | 3 | 2 |
| Flintlock | 20 | — (1 round) | 1 |
| Musket | 18 | — (1 round) | 1 |
| Blunderbuss | 22 split over 8 pellets | 1 | 1 at point blank |
| Arquebus | 12 | 20 | 1 |
| Clockwork Rifle (AUTO) | 7 | 4 | 2 |

For comparison: Blade hits 12.

**These are Iron's Arms' own numbers.** Since 2026-12-29 a bullet is multiplied on its way into our pipeline, so that guns do what their tier should: the table is in [arsenal.md](arsenal.md) §2d.

## Verified

- `gradlew runGameTestServer` passes, with Iron's Arms loaded. `SmokeGameTests.combatSlice` now
  continues after the mixed wave:
  - switches to the Gunslinger and checks the starter revolver;
  - lands a synthetic `irons_artifice:bullet` hit on a Token. Vanilla `hurt` returns false, the Token
    loses 5, and `ON_HIT` fires through the pipeline;
  - fires the real revolver at it. The bullet hits through the pipeline, `ON_SHOT` fires, and the
    magazine stays 6/6;
  - leaves, and no gun leaks into the inventory you had before.
- The fake test player's connection is set up with NeoForge's `NetworkRegistry.configureMockConnection`.
  irons_lib sends a payload at login without checking the channel, which threw on the old bare
  connection.
- `gradlew runClient` boots to the title screen with both mods and no errors.

**Not verified (needs the playtest):**
- gun feel;
- Iron's Arms' ammo HUD and crosshair next to our HUD and the Blade crosshair widgets;
- R and G in adventure mode;
- whether its first-person arms and animations fight our hit-stop or the client camera feel;
- recoil against the aim clamp;
- co-op.

## Known gaps

- **Poison does nothing in a zone.** Venom Capsule's cloud applies vanilla Poison, whose ticks have no
  attacker, so they're cancelled. That waits for our own status system (Ignite/Shock/Frost/Echo).
- Bloodletting Tip's self-cost (soul damage to the shooter) is cancelled, because it's a player target.
  So it is free in zones for now.
- Iron's Arms advancements (e.g. "Mag-Fed") are granted inside the arena and stay after you leave.
  Harmless for now.
- Blunderbuss pellets each make their own damage number (8 per shot).
