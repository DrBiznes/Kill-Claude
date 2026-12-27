# Research: Iron's Spells 'n Spellbooks and Iron's Arms 'n Artifice (2026-11-16)

Question: should we depend on either mod for spells or guns, or build our own?

**Decisions (user + Claude, 2026-11-16):**
- **Iron's Arms 'n Artifice: yes.** It is a required dependency. Our guns are built on its gun system, and
  its guns and modifiers are in our loot.
- **Iron's Spells 'n Spellbooks: no.** Our spells are our own items (see `COMBAT_AND_ITEMS.md` §2.4).

**Update 2026-11-30:** players never mod guns. We use the modifier system only to pre-build guns
(a base gun with a baked modifier set, our name and a rarity). Modifier items are not loot, and the
modifier screen is closed in runs. See `COMBAT_AND_ITEMS.md` §2.2. Where this note says modifiers
are loot, that is superseded.

## 1. What they are

| | Iron's Spells 'n Spellbooks (ISS) | Iron's Arms 'n Artifice |
|---|---|---|
| Repo | github.com/iron431/Irons-Spells-n-Spellbooks (branch `1.21`) | github.com/iron431/irons-artifice (branch `1.21.1`) |
| What | RPG magic: 113 spells in 9 schools, mana, spellbooks, scrolls, bosses, structures | Historical-fantasy guns: 7 guns + ~30 stackable modifiers |
| 1.21.1 version | `1.21.1-3.16.3` (NeoForge 21.1.200, GeckoLib 4.7.5.1) | `1.21.1-1.2.0` (tag `v1.21.1-1.2.0`, 2026-11-14; NeoForge `[21.1.221,)`, GeckoLib 4.9.3) |
| Required deps | GeckoLib, Curios, playeranimator, irons_lib | GeckoLib, irons_lib `[1.21.1-2.2.0,)` (+ sable-companion bundled jar-in-jar) |
| Mixins | 33 (LivingEntity, Player, Gui, Minecraft, chunk gen…) | 6 (crosshair, continueAttack, held-item renderer, drowned/skeleton AI, patrols) |
| Main line | 1.21.1 is the main branch | Main is MC 26.1.2; 1.21.1 is a port branch. The repo is ~4 months old |
| License | All Rights Reserved | All Rights Reserved (same text) |

**License (both):**
- Allowed: using the mod in a modpack, and "your own code that uses this code as a dependency".
- Not allowed: publishing a modified fork, or using or redistributing **any** of its assets.
- What we do: depend on Iron's Arms at runtime (players install it) and reference its items by
  registry id.
- What we don't do: ship its jar or any of its files, copy its code, or reuse its art for our own guns.
  Our guns need our own models, textures and sounds. That includes not using its Blockbench template.
- Before a public release, send the author a courtesy message saying we build on it.

## 2. Iron's Arms 'n Artifice: how we use it

Verified in its 1.21.1 source (commit e03c78c):

| Topic | What the code does | What we do |
|---|---|---|
| Gun API | `GunItem` + `GunProfile.builder(magazine, modifierSlots, reloadTicks, FireMode, ArmPoseKind, ShotComponentTemplate)`; examples in `gun/Guns.java`. GeckoLib renderer auto-wired, animations `idle/fire/reload/equip` | Register our guns in our own `DeferredRegister` with our own GeckoLib assets |
| Fire modes | `FireMode` is only `SEMI` and `AUTO` | Charge, beam and burst guns stay on our own M1 kit code for now |
| Ammo | Magazine on the gun stack (`MagazineContents`). Reload pulls Iron's Arms bullet items from the player's inventory. Creative skips ammo. `AmmoEvent.Consume` (cancellable) and `AmmoEvent.Amount` hook firing | Starter gun's infinite ammo via `AmmoEvent`. Bullets are ordinary stacks in the run inventory |
| Damage | `Bullet` calls vanilla `target.hurt()` with `irons_artifice:bullet` (a `RandomizableDamageSource`) | Our combat-zone rule cancels non-`killclaude:combat` damage, so we convert bullet hits into our `DamageEvent` |
| Modifiers | `GunModifier.apply(ShotComponentMap)`, `ModifierItem`; on-shot / on-hit / post-hit effect lists | We bake theirs, and a few of ours, into pre-built guns. Never loot (update 2026-11-30) |
| Attributes | 22 gun attributes (`irons_artifice:damage`, `spread`, `piercing`, `seeking`…) | Our passive items add attribute modifiers to these |
| Events | `ComposeShotEvent`, `GunAboutToShootEvent`, `GunShootEvent.Pre/Post`, `BulletImpactEvent` | Proc hooks for our triggers (`ON_SHOT`, `ON_RELOAD`, `ON_EMPTY`) |
| Aim | `ServerboundFireGunPacket(direction)` is not validated against the player's look | We clamp it in combat zones |
| UI | `ammo_hud` GUI layer above the hotbar; custom crosshair via a mixin on `Gui.renderCrosshair`; modifier screen on G; reload on R | Keep their ammo HUD and crosshair (they fit "vanilla HUD + additions"). Check that our M1 crosshair widgets still draw |
| Maven | group `io.redspace`, artifact `irons_artifice`; irons_lib comes from `code.redspace.io` | **Confirmed 2026-11-21:** both are published at `code.redspace.io/releases`, sources jar included. Its POM lists sable-companion, which it ships jar-in-jar, so we depend on it with `transitive = false` |

**Risks we accept, and how we handle them:**
- **1.21.1 is a port branch.** Pin the exact version in `gradle.properties` and keep every Iron's Arms
  call behind one bridge class (`combat/gun/ArtificeBridge`) so an API change touches few files. 1.2.0
  already shipped soft-breaking changes (`ValueModifier`, deprecated registries).
- **Survival-world content.** Illificer gunmen replace patrol leaders, drowned pirates ambush treasure
  chests, and drowned and skeletons can carry guns. That is Iron's Arms' survival content. Since the
  total conversion (2026-12-27) there is no survival world for it to appear in.
- **Its mixins touch the crosshair and attack input.** Our M1 input suppression and HUD were written
  without it. The first M1b task is to load it next to the M1 slice and check Blade, Repeater and HUD
  still behave.
- **Open bugs:** animation compatibility, and "laggy animation on long multiplayer server". Test that
  in co-op early.

## 3. Iron's Spells 'n Spellbooks: why not

1. **Footprint.** ~235 items, ~99 entities, 9 structures, an ore, overworld necromancer spawns,
   loot modifiers and a pocket dimension. None of it can be unregistered.
2. **Mixins in our paths:** `LivingEntity`, `Player`, `Gui`, `Minecraft`. Plus Curios and
   playeranimator as hard dependencies.
3. **Wrong model.** It is built around mana, spell levels, a spellbook in a Curios slot, slow
   long casts, and a spell-wheel button. We want spells as hotbar items with cooldowns, charges or
   single uses.
4. **Damage leaks.** It uses its own damage types, and several AoE entities bypass its own
   `SpellDamageEvent`.
5. **Untested on GeckoLib 4.9.** It is built against 4.7.5.

**Checked again on 2026-12-27** (james asked, with changed behaviour and our own spells in mind). The answer stands.
- It does run on 1.21.1 (latest `1.21.1-3.16.5`, 2026-12-19) next to Iron's Arms, which it shares a library with.
- The game has no mana (james), and mana, spell levels and the spellbook slot are what its casting is built on.
- Its licence lets our code depend on it but not reuse its art. Our own spells would need our own effects either way, so the
  mod would save us little and add Curios, playeranimator and its survival content.
- What james wants from it is the look: rune circles, layered lightning, beams. We drew our own ([../MAGIC.md](../MAGIC.md)).

**Ideas we keep from it:**
- Cast types: Instant, Wind-up, Channel.
- School → power/resist pairs. Our schools are the four status families.
- Pre-cast and on-cast hooks.
- Its scroll/spellbook split, as inspiration for our wand/book/scroll kinds.
