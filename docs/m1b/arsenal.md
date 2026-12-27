# M1b — The arsenal: locked guns, the playtest pool, benched builds, thrown weapons, spells, Blade feel

Started 2026-11-30. Claude directs this part (user's call). Design source: COMBAT_AND_ITEMS §2.2–2.4.
Where this page and an older plan disagree, this page wins and COMBAT has been updated to match.

## 0. Decisions made here (2026-11-30)

1. **The modifier screen is closed by a mixin, not an event.** We cancel Iron's Arms' "open gun menu"
   packet on the server, so the screen never opens (no flicker, no item shuffling in the half-open
   menu). It is closed
   for every gun, everywhere (since 2026-12-27; before the total conversion, a survival player's own
   guns were left alone outside combat zones). G shows an action-bar line instead.
2. **Builds used only Iron's Arms' own modifiers at first.** Since 2026-12-25 five are ours (§2b).
3. **40 builds** (§2): the first 30 replaced the "12 builds" target, and 10 more came with our own gun
   and modifiers (2026-12-25).
4. **Excluded modifiers** (not in any build): Breaching Shell (breaks room blocks), Venom Capsule
   (poison does nothing in zones until our statuses exist), Bloodletting Tip (its health cost is
   cancelled in zones, so it would be free damage), Bayonet (its melee is vanilla damage, cancelled in
   zones), Spiral Tip (underwater only).
5. **Known stand-ins:** Incendiary Tip's burn and Frozen Jacket's freeze are vanilla fire and powder
   snow freeze. Their visuals and the freeze slow work; their vanilla damage ticks are cancelled in a
   zone. They become Ignite and Frost when statuses land (M3).
6. **Our weapons and spells use one input path** (§3): a held "action item" owns LMB/RMB in a zone,
   like the Blade. Cooldowns are the vanilla item cooldown (hotbar sweep). Charges are the item bar.
7. **Chakram follows Mojang's Throwing Disc** (announced Nov 2026 for the first 2027 drop: ricochets
   off hard blocks, hits several targets) plus our own return-and-catch rule (§4).
8. **The Blade combo reads like Zelda: no HUD.** The combo pips are removed. Each hit is told apart by
   its swing direction, its arc particles and a rising pitch; hit 3 is a spin (§6).
9. Art is placeholder: items borrow vanilla textures through their item models until Blockbench work.

## 1. The lock

| Piece | Where |
|---|---|
| Mixin on `ServerboundOpenModifierMenuPacket.handle` (HEAD, cancellable) | `com.killclaude.mixin.OpenModifierMenuMixin` |
| Policy (`GunLock.isLocked(player, gun)`) | `combat/gun/GunLock` |
| Tooltip: the "N Modifier Slots (Open: [G])" line is hidden on locked guns | `combat/gun/client/GunClient` |

The old `PlayerContainerEvent.Open` "room clear" rule is removed. `arena give modifiers` stays as a
dev command only; no kit or button hands out modifier items.

## 2. The gun pool and the benched builds

**Only six guns drop (2026-12-27).** After playtest one the user asked for fewer weapons with more work in
each. Each pool gun has one *signature*: a trick no other gun has (`combat/gun/Signatures`, numbers in
`OwnTuning`), with its own effects, sounds and glow. The list is the `pool(...)` lines in `GunBuilds`.

| Gun | Rarity | Frame | Signature | Also baked |
|---|---|---|---|---|
| Token Stream | Common | **ours**, SMG | **Streaming**: each hit in a row adds 3% damage, up to +75% after 25; the pitch climbs with it. 25 ticks without a hit ends the row | |
| Hot Path | Uncommon | Six Shooter | **Wildfire**: hits burn (1.5 every half second for 3 s). What dies burning flares: 8 damage within 4 blocks, and it lights its neighbours | Hair Trigger |
| Breaking Change | Rare | Blunderbuss | **Kickback**: the blast throws you the other way, so aiming down in the air is a jump. It breaks a fall. Speed you already have is kept | Blackpowder Charge, Lead Core |
| Full Stop | Rare | Arquebus | **Punctuation**: four shots, clicks count them down, the last does triple damage with a shockwave. A kill with the last one fills the magazine | Steel Core |
| Edge Case | Legendary | Blackpowder Revolver | **Bank Shot**: every bounce adds 50% damage (up to +150%) and turns at the nearest enemy in sight | Trick Bullet ×2, Voltaic Core, Hair Trigger |
| Long Context | Legendary | Musket | **Long Context**: one huge shot through everything in line, 40% stronger for each enemy it has been through (up to +200%) | Scope |

- **Glow** (`combat/gun/client/GunGlowLayer`): five of them use Iron's Arms models, so each is drawn again in
  its own colour over the bright parts of the texture: blue, gold, white, green, teal. The highlight map is
  made in memory from the installed texture; we still ship none of their files.
- **Kickback runs on the shooter's client**, which keeps the speed it has. The server only forgives the fall.
- **Pool rarity is set by hand.** The count of modifiers below is for the benched builds.
- **To bring a gun back**, turn its `build(...)` line into a `pool(...)` line. Give it a signature first.

The rest of this section is the **benched** list: still built and tested, but no chest, shrine or playground
button gives them (`/killclaude arena give benched` does).

A build = an Iron's Arms frame + modifiers baked into its slots + our name, lore line and rarity.
Baking fills the gun's own modifier container exactly the way the screen does (same component, same
patch rebuild), so a baked gun behaves as if a player had installed them. Data:
`combat/gun/GunBuilds` (`GunBuild` records). Stack component `killclaude:gun_build` = build id.

Rarity = modifier count, with a modifier of ours counting as two: Common 0–1, Uncommon 2, Rare 3,
Legendary 4+. Name colour is the vanilla
rarity colour (white, yellow, aqua, magenta).

| # | Build | Frame | Baked modifiers | Rarity | Reads as |
|---|---|---|---|---|---|
| 1 | Hello World | Blackpowder Revolver | Gun Oil | Common | The revolver, quicker to reload |
| 2 | Quick Reply | Six Shooter | Hair Trigger | Common | Fan the hammer |
| 3 | Long Poll | Musket | Scope | Common | Scoped single shot |
| 4 | Hard Stop | Flintlock Pistol | Lead Core | Common | Big knockback pistol |
| 5 | Batch Job | Blunderbuss | Steel Core | Common | Pellets pierce a line |
| 6 | Steady State | Clockwork Rifle | Buffer Spring | Common | Auto rifle with no blowback |
| 7 | Straight Line | Arquebus | Antigravity Powder | Common | No bullet drop |
| 8 | Live Wire | Blackpowder Revolver | Voltaic Core, Hair Trigger | Uncommon | Fast shots that chain |
| 9 | Deep Copy | Musket | Steel Core, Lead Core | Uncommon | One slow shot through a whole line |
| 10 | Air Gapped | Six Shooter | Wind Chamber, Gun Oil | Uncommon | Accurate in the air, quick reload |
| 11 | Cold Cache | Flintlock Pistol | Frozen Jacket, Gun Oil | Uncommon | Freezing shrapnel burst |
| 13 | Linked List | Arquebus | Chain Shot, Steel Core | Uncommon | Hit enemies get chained together |
| 14 | Pull Request | Musket | Hook Shot, Scope | Uncommon | Reels the target in |
| 15 | Spray and Pray | Clockwork Rifle | Scattershot, Gas Vent | Uncommon | Auto shotgun |
| 16 | Bounce Rate | Blackpowder Revolver | Trick Bullet, Antigravity Powder | Uncommon | Ricochets off walls |
| 17 | Heuristic | Six Shooter | Seeking Powder, Gun Oil | Uncommon | Homing revolver |
| 18 | Autopilot | Arquebus | Mechanical Repeater, Gun Oil | Uncommon | The 4-shot rifle, made automatic |
| 20 | Garbage Collector | Musket | Singularity Charge, Scope, Steel Core | Rare | Gravity well on hit |
| 21 | Spin Up | Clockwork Rifle | Mechanical Accelerator, Hair Trigger, Gas Vent | Rare | Damage ramps while you hold fire |
| 22 | Ghost in the Machine | Blackpowder Revolver | Soulfire Coin, Trick Bullet, Gun Oil | Rare | Soul coins to shoot for bonus damage |
| 23 | Broadcast Storm | Blunderbuss | Voltaic Core, Scattershot, Gas Vent | Rare | A cloud of chaining pellets |
| 24 | Freeze Frame | Arquebus | Frozen Jacket, Mechanical Repeater, Gun Oil | Rare | Auto freeze rifle |
| 25 | Flame War | Clockwork Rifle | Incendiary Tip, Scattershot, Hair Trigger | Rare | Burning bullet hose |
| 26 | Infinite Loop | Six Shooter | Enchanted Bullet ×2, Hair Trigger | Rare | Rarely uses ammo |
| 27 | Zero Day | Arquebus | Seeking Powder, Steel Core, Overcharged Powder, Scope, Voltaic Core | Legendary | Homing, piercing, chaining |
| 28 | Context Collapse | Musket | Singularity Charge, Blackpowder Charge, Lead Core, Steel Core | Legendary | Pull them in, then blow them up |
| 30 | Monolith | Clockwork Rifle | Mechanical Accelerator, Overcharged Powder, Frozen Jacket, Voltaic Core, Gun Oil | Legendary | Everything, at full auto |
| 32 | Verbose Mode | **Token Stream** | Scattershot, Buffer Spring | Uncommon | Even more bullets |
| 33 | Keep-Alive | **Token Stream** | **Cache Hit** | Uncommon | Kills keep it firing |
| 34 | Remote Call | Musket | **Far Lookup** | Uncommon | Better the farther away you are |
| 35 | Final Answer | Six Shooter | **Stop Sequence** | Uncommon | Count to six |
| 36 | Cold Start | Blackpowder Revolver | **First Token**, Frozen Jacket | Rare | A freezing opener after each reload |
| 37 | Random Seed | Clockwork Rifle | **High Temperature**, Gun Oil | Rare | Wildly uneven damage |
| 38 | Edge Network | Arquebus | **Far Lookup**, Scope | Rare | Four long shots |
| 39 | Stream of Consciousness | **Token Stream** | **Cache Hit**, **High Temperature**, Voltaic Core | Legendary | Chaining, uneven, rarely stops |

Bold = ours.

The starter revolver of the Revolver set stays the plain frame with the `starter` flag. The flag only
keeps it out of the Reroll Shrine: since 2026-12-27 it uses ammo, and the set brings 128 bullets.

## 2a. Token Stream, our first own gun (2026-12-25)

An SMG on Iron's Arms' API (`GunProfile` + `GunItem`), registered by us: `combat/gun/OwnGuns`, numbers
in `OwnTuning`. Weak, fast and wide.

| | |
|---|---|
| Damage | 3.5 a bullet (a Token has 12 HP: 4 bullets) |
| Fire delay | 2 ticks, automatic: 35 damage a second while everything hits |
| Spread | 4°, so it is a close-range gun on any map |
| Magazine, reload | 30 rounds (3 s of fire), 1.5 s |
| Modifier slots | 6, for our builds only |
| Hit-stop | None. A stop on every hit at this rate would freeze the target for good |

The model, texture, glow map and animations are written by `art/scripts/token_stream.py`: a white body, a
glowing barrel in an open cage, a line of text scrolling along each side and tokens stacked in the magazine.
No Blockbench was used.

## 2b. Our own modifiers (2026-12-25)

The six signatures are in §2. These are only on benched builds now.

`GunModifier`s registered by us in `combat/gun/OwnModifiers`. Like the others they are only ever baked
into builds: their items (`killclaude:<id>_modifier`) are in no loot table. Bullets carrying one leave a
teal trail.

| Modifier | Does |
|---|---|
| High Temperature | Each shot does a random 50–200% damage |
| First Token | The first shot of a full magazine does double damage |
| Stop Sequence | The last shot in the magazine does triple damage |
| Far Lookup | +2.5% damage for every block past 12, up to +100% at 52 blocks |
| Cache Hit | A kill puts 3 rounds back in the magazine |

## 3. Action items (our weapons, spells and grenades)

`combat/arsenal`: an `ActionItem` base class with `press`, `release` and `heldTick` hooks. The client
(`arsenal/client/ActionInputClient`) owns LMB/RMB while one is held in the main hand in a combat
zone, swallows vanilla attack/use, and sends press/release edges (`ArsenalInputPayload`). RMB is only
taken when the item has a secondary, so an offhand shield still raises under a wand without one.
The server re-reads the held item on every input and ticks held items. Everything is decided there.

## 4. Thrown weapons and grenades

**Chakram** (Chakram set; Uncommon as loot). Reworked 2026-11-30 after the first playtest (§9).

The Chakram is a **weapon class**: `ChakramItem` takes a `ChakramStats` record, and the entity reads
its stats from the item it was thrown from and draws that item. A new tier is one more registered item
with its own stats and art. The Chakram here is the base tier (`ChakramStats.BASE`). Direction (user
pick): **trick-shot ricochet**.

- LMB throws it flat along your look: 1.8 blocks/tick, no gravity for the first 14 blocks.
- **Ricochet:** it bounces off any solid block face (reflects), up to 3 times. Each bounce adds +25%
  damage and a little airtime. **Bank-shot assist:** after a bounce, if an enemy is in sight within
  35° of the new course and 14 blocks, it steers straight at it (a chime marks the lock). Bank shots
  are meant to land.
- **Cuts:** 9 damage, kind RANGED, to every enemy it passes, on the way out and on the way back. One
  enemy can be hit at most once every 5 ticks, so out + back = two hits, and a tight ricochet can
  hit the same enemy again. Hit box reaches 0.7 blocks up and down.
- **Return:** after its last bounce, 18 blocks out, or 1.5 s, it homes back to you through walls.
  RMB recalls it early.
- **Catch (the rule the first playtest couldn't read):** it is always caught on its own when it
  reaches you, then there's a 10-tick recovery (the hotbar sweep). **Perfect catch:** on the way back,
  within 4.5 blocks, the disc slows to 0.9 blocks/tick, grows, pulses and flashes, and you alone hear
  a bell. Press LMB then (or up to 3 ticks before) and it is caught out of the air and **thrown
  again at once** with no recovery. The old "airborne catch refunds the cooldown" rule is gone.
- While it's out, the hotbar icon turns into a hollow dashed ring (item property `killclaude:thrown`),
  not a fake cooldown. One in flight per Chakram item.
- If you die, leave or swap dimension it vanishes and the item is ready again. The item never leaves
  your inventory.
- **Feel:** the client flies its own copy of the disc between server updates (no 20 Hz stepping).
  Full-bright, banked into its course, spinning fast. A teal trail that brightens and sparks with
  each bounce. A rising-pitch slice on each enemy cut in one throw. Crit and spark bursts on banked
  hits. A ping that rises with each bounce. Placeholder art: `textures/item/chakram.png`
  (+ `chakram_thrown.png`), painted by script until Blockbench.
- **DPS (balanced against the other starting weapons, user call):** a plain throw at one enemy is
  2 × 9 per ~30-tick cycle ≈ 12 DPS. Perfect catches cut the cycle to ~20 ticks ≈ 18 DPS. Bank shots
  add +25% per bounce. For reference: Spark Wand ≈ 15 DPS (homing, ranged), Blade ≈ 35 (melee,
  in reach). The Chakram trades single-target DPS for crowd cutting and bank shots around cover.

**Bows:** Bows were cut on 2026-11-30 (user call): Blade, Chakram, guns and summoner cover the roster.

**Summoner** (COMBAT §2.3b; loot). Built 2026-11-30. The first companion is a **wolf** (user call,
for now). Little Claude and other companions come later. Code: `combat/summon`.

- **Wolf Whistle** (Uncommon): LMB summons a wolf beside you, with a howl and a teal puff. 5 s
  recharge cooldown. **Cap: 2 companions per player** across all summon items. At the cap, a whistle
  replaces the oldest wolf with a fresh one, which is also how you heal them.
- **Companion wolf** (`CompanionWolf`, a `Wolf` subclass): vanilla wolf model and renderer, teal
  collar, the vanilla angry face while hunting. Our own AI: hunt, else follow its owner (vanilla
  follow-owner, teleports if left behind). It hunts the whip-tagged enemy first, else the enemy
  nearest to it within 14 blocks of its owner. Bite: 4 damage (MELEE) every 16 ticks = 5 DPS a wolf,
  10 for a pair, through the pipeline with **the owner as attacker** (the wolf is the direct
  entity), so procs apply. 20 HP. It can't be petted, fed, bred or sat, drops nothing, and its owner
  gets no death message.
- **Tagging Whip** (Common): LMB cracks the nearest enemy in a 5-block, 40° reach: 5 damage (MELEE),
  12-tick cooldown, a teal lash line and a crack. The hit enemy is **tagged** for 5 s: your
  companions switch to it and deal +30% to it (13 DPS for a pair). A teal mote over it shows the tag.
  A new tag replaces the old one.
- **Allies:** companions implement `combat/PlayerAlly`. `KitTargeting.isValidTarget` rejects allies,
  so no player attack hits them, and they never target each other.
- **Every exit route removes them:** never saved (`noSave`, `shouldBeSaved` false), and each wolf
  removes itself on the tick its owner is dead, gone (logout), in another level, or out of a combat
  zone. A crash can't leave one behind.

**Grenades** (stackable to 8, consumed on throw; LMB throws, RMB lobs short):
| Item | Effect |
|---|---|
| **Hard Reset** | Bouncy frag. Bounces twice, fuse 1.5 s, 12 damage in 3.5 blocks (AREA), falls off to 50% at the edge |
| **Rate Limiter** | Stasis charge. Sticks where it lands; for 3 s every enemy in 4 blocks is slowed 60% and enemy projectiles in range freeze in place, then shatter (deleted) |

Player things stay teal. Grenade telegraphs (fuse ring) are teal too, never white.

## 5. Spells

As COMBAT §2.4. Built in this pass:

| Item | Kind | Numbers |
|---|---|---|
| Spark Wand | Wand, Shock | 7 ticks. Seeking spark, 5 dmg, 15% chain to a second enemy for 3 |
| Ember Wand | Wand, Ignite | 20 ticks. Firebolt 8 dmg + 2 splash in 2 blocks; burn 3 ticks of 1 |
| Frost Wand | Wand, Frost | 24 ticks. Cone of 5 shards, 3 dmg each, slow 2 s |
| Echo Wand | Wand, Echo | 30 ticks. Orb 7 dmg; the hit repeats 1 s later |
| Static Wand | Wand, Shock, Channel | Hold LMB: every 5 ticks arcs to up to 3 enemies in 10 blocks for 2; you move at 60% |
| Book of Cold Storage | Book, 1 charge | Every enemy projectile in 24 blocks freezes for 2 s, then shatters |
| Book of Fork Bomb | Book, 2 charges | Wind-up 0.5 s. Orb splits 1 → 2 → 4 → 8 explosions, 4 dmg each |
| Book of Firewall | Book, 3 charges | A 7-wide wall of fire 4 blocks ahead for 5 s; deletes orange projectiles, 2 dmg/0.5 s to walkers |
| Scroll of Interrupt | Scroll | Deletes every enemy projectile in 32 blocks, pushes enemies within 6 back. No damage |
| Scroll of Pulse | Scroll | Knockback ring 5 blocks; deletes orange projectiles in 5 |
| Scroll of Blink | Scroll | Teleport up to 8 blocks along your look, stopping before walls |
| Scroll of Snapshot | Scroll | Marks position and HP; 4 s later snaps you back to both |

- Spellbook charges are a data component shown as the item bar; they refill on `ON_ROOM_CLEAR`
  (and, until rooms exist, from the playground's Heal button).
- Statuses (Ignite, Shock, Frost, Echo) don't exist yet. Spells use plain pipeline hits, a vanilla
  Slowness stand-in for Frost, and a delayed-hit queue (`combat/arsenal/DelayedHits`) for Echo and burns.
- Every cast fires `ON_CAST`.
- Later: Book of Turrets, Book of Decoys, Scroll of Overclock, Scroll of Garbage Collect.

**Range (2026-12-25, for the Campus).** Wand bolts live 60 ticks instead of 40 and reach about 66 blocks
(was 44). Guns needed no change: an Iron's Arms bullet keeps full damage for hundreds of blocks, and its
spread is what limits it. **Enemies answer back:** they notice players at 48 blocks, but one hurt by a
player targets out to 96 for 10 s, so a camp can't be cleared from outside its sight
(`KcEnemyEntity.PROVOKED_RANGE`).

**Rarities:** Common: Pulse. Uncommon: Interrupt, Blink. Rare: Snapshot. (Wands and books are set on
their items in `SpellModule`.)

## 6. Blade combo feel (Zelda-style)

Playtest note (user, 2026-11-30): the 3-hit combo is fun but feels janky, the pips and the swing.
The fix is to make each hit readable on its own:
- hit 1 slashes right → left, hit 2 left → right, hit 3 is a full spin;
- a sweep arc of teal particles is drawn along the real hit arc of each swing, at the height you hit;
- swing sound pitch rises 1.0 → 1.15 → spin whoosh + heavier hit sound;
- the first-person hand swings in the hit's direction (client, `combat/weapon/client`);
- the combo pips under the crosshair are removed.

## 7. Playground

New console **Arsenal** with: Gun rack (the 30 Iron's Arms builds + ammo), Chakram set, Wand set, Spell items,
Weapons and grenades, Refill charges. Kits console's Gunslinger no longer gets a modifier item.

Console **Weapon loot** (2026-12-25), on the grass between the hub and the arena: Our guns (the 10 builds
with something of ours), a roll at loot tier 1, 2 and 3, and a working Reroll Shrine at its end.

## 8. Verified (2026-11-30)

- `gradlew runGameTestServer`: all 13 pass. New in `dev/ArsenalGameTests`:
  - `gunBuildsBake`: all 30 builds bake, with the right modifiers, rarity, build id and a full magazine;
  - `gunModifierLock`: G (through the real packet handler and the mixin) opens for a plain gun outside
    a zone, and stays shut for a build, and for a plain gun inside a zone;
  - `chakramRicochetsAndReturns`: hits a Token, bounces, comes back and is caught;
  - `grenadeExplodes`, `spellsWork` (Spark hits, a book spends and refills a charge, Interrupt
    deletes enemy shots), `startingSets`.
- Playground self-test: every Start set and Loot button answers `success 1`; no model or texture
  errors in the log.

Second weapons pass (2026-11-30), `gradlew runGameTestServer`: all 18 pass. New: `chakramPerfectCatch`,
`chakramBankShotAssist`, `summonCapAndExit` (cap 2, oldest replaced, wolves gone when the owner
dies), `whipTagsForWolf`, `companionsAreAllies` (no player target, gone on logout). Summoner floors are in the x−16 column. Changing dimension isn't testable with a fake player on the test
server. The playground self-test (client) was not run this pass.

**Not verified (needs the playtest):** how any of it feels: Chakram catch timing, grenade arcs, spell
readability, the Blade swing and hand motion, the guns' balance against our enemies, co-op.

Test notes: GameTests that need damage must stand inside the arena's bounds in the arena dimension
(the arena returns anyone outside them to its spawn), and keep a wide ring of chunks forced so a
returning chakram doesn't freeze in an unticked chunk.

## 9. First playtest (user, 2026-11-30)

- **Blade:** feels great. The Zelda-style combo (no pips, direction + sound + spin) is kept.
- **Wands:** feel great.
- **Chakram:** needs a lot of work. Specifics (asked 2026-11-30): aiming felt good and it always came
  back, but the catch was unreadable ("does it auto catch? does catching reduce the cooldown?"), the
  flight looked bad, and it felt weak and boring. Reworked (§4): Perfect catch, client flight, juice,
  bank-shot assist, DPS matched to the other starters. Second playtest (2026-11-30): "it all feels
  great". Kept as the base Chakram.
- Requests: a bow line with magic effects (COMBAT §2.3a; later cut, §10), a fourth weapon class in the Terraria
  sense, the summoner (COMBAT §2.3b), and companions from items, including a Claude-themed one.

## 10. Next weapons pass

1. Chakram rework from the user's playtest notes.
2. ~~Bows~~: Bows were cut on 2026-11-30 (user call): Blade, Chakram, guns and summoner cover the roster.
3. Summoner line and companions (COMBAT §2.3b): companion base, one summon item (a **wolf** for now,
   user call), one whip. **Built** (§4, Summoner): Wolf Whistle + Tagging Whip. Awaiting playtest.

Weapons are classes (COMBAT §2.3): each of these is the base weapon of its class. Many more unique
weapons and tiers per class come later.

## 11. Not done yet

- Gauntlets and Hammer (COMBAT §2.3), Content Filter shield.
- More of our own guns (COMBAT §2.2 lists them). Token Stream has placeholder art.
- The Reroll Shrine has a placeholder block model. No dud on the hijacked layer yet.
- Weights that react to how the run is going (Pacer v1). Today they depend on the loot tier alone.
- Real art for every item here.

## 12. Weapon loot and the Reroll Shrine (2026-12-25)

Code: `combat/loot`, numbers in `LootTuning`. It fills `director/LootRolls`' WEAPON and CONSUMABLE kinds,
so chests get it with no code of their own.

**An item's tier is the rarity its name shows.** There is no second list to keep in step.

| Loot tier | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| 1 | 30% | 45% | 22% | 3% |
| 2 | 10% | 40% | 38% | 12% |
| 3 | 0 | 15% | 57% | 28% |
| First chest you pay for ([../LOOT.md](../LOOT.md)) | 0 | 0 | 85% | 15% |

- The rarity is rolled first, then the kind, then an item evenly within the kind. Kind weights: guns 45,
  wands 30, books 13, melee and thrown 12. Summon items and the Rate Limiter are benched with the other guns. Supplies: scrolls 60, grenades 40.
- A rarity with nothing to offer goes to the one above, then to the one below.
- You are not offered a weapon or book you already carry.
- No spellbooks while you carry one weapon or fewer: a book can't carry a fight.
- A gun from a chest comes with 3 magazines of bullets, at least 24 and at most 96.

**Reroll Shrine** (COMBAT §2.2a), block `killclaude:reroll_shrine`, code `RerollShrine`:
- Use it holding a gun. It takes the gun, shows others above itself for 3 s, and hands back a different
  one of the same tier, or one tier higher (25% on layer 1, then 30, 35, 40%). Starting guns are refused.
  The only gun of its tier always comes back one tier higher, and a Legendary as the other Legendary.
- Price: 10 Tokens, +5 for each use, per player, reset by `RerollShrine.newLayer(n)`.
- Payment goes through `RerollShrine.setWallet`, which the items module sets to its Token purse
  ([../m2b/items.md](../m2b/items.md)).
- If the player is gone when it finishes, the gun drops at the shrine, inside the run.

**Checked** (`dev/WeaponGameTests`): all 41 builds fire and do damage; each signature does what §2 says; the shrine
turns every gun into another pool gun; Far Lookup at 17 blocks; Cache Hit's refund; 4,000 rolls a tier; the shrine; the provoked
range. In a real client (`KC_SELFTEST_ONLY=weapons`): the console, the shrine through a real click, and
every pool gun held, fired and seen from the front. **Not checked:** feel, sound, balance in a real fight, co-op.
