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

## 3a. How a melee or thrown weapon looks (2026-12-28)

**Decided** (james): they are 3D like the wands and guns, and still low resolution, 16x, the way Wynncraft does it. The rest is **Claude's call**, awaiting playtest.

- **One pixel is one sixteenth of a block,** never finer. The colours are drawn pixel by pixel, no noise and no gradients.
- **A weapon is a few pixel drawings with thickness.** `art/items/melee_kit.py` cuts a drawing into boxes, and each letter has a colour and a thickness. Edges are thin (0.6), blades 1.4 to 2, fittings 2.6 to 3.4. The steps between them make it 3D.
- **The same materials on every one:** black steel, an edge of teal light that glows in the dark, brass where parts meet, brown leather where the hand goes, one spot of clay. Cream is for Force Push's rim and Reply All's front arrow. New colours go in the kit, so that the next weapon can have them.
- **The shape says which weapon it is,** in the slot too: a broad clipped blade, a ring with four swept teeth, a plate with two arrows, the reply-all icon on a pole.
- **Size:** 15 to 45 pixels long. In your own hand it stays in the right third of the screen.

**To make a new one:** a function in `art/items/melee_models.py` with its drawings and its poses, then `python art/items/melee_models.py <name>`, which writes the finished model and texture (64 x 64).
Handles stand upright and the edge faces north (-z). Keep two drawings from sharing a plane, or they flicker: move one by 0.03.
Then add its id to `dev/HeldScript` and run `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=held scripts/cloud-client.sh`. In a minute and a half it takes pictures of every weapon beside a wand and a gun: in your hand, from outside, swung, in the slots, on the ground.
A thrown weapon flies as the same model, in its `fixed` pose. While it is out, `chakram_thrown` stays in the slot and the hand.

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
  hits. A ping that rises with each bounce. The model is drawn in `art/items/melee_models.py` (§3a)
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

**Grenades** (stackable to 16, consumed on throw; LMB throws, RMB lobs short):
| Item | Effect |
|---|---|
| **Hard Reset** | Bouncy frag. Bounces twice, fuse 1.5 s, 45 damage in 4 blocks (AREA), falls off to 50% at the edge |
| **Rate Limiter** | Stasis charge. Sticks where it lands; for 5 s every enemy in 5 blocks is slowed 60% and enemy projectiles in range freeze in place, then shatter (deleted) |

Player things stay teal. Grenade telegraphs (fuse ring) are teal too, never white.

## 4a. Force Push (2026-12-27, awaiting playtest)

A Rare melee weapon, a ram with a broad plate. Code `combat/shove`, numbers in `ShoveTuning`, model from `art/items/melee_models.py` (§3a).

- **LMB,** held to repeat every 14 ticks: shoves everything within 4.2 blocks and 120° for 6 damage. **Light** enemies (`KcEnemy.isLaunchable`) are thrown where you aim.
  Into a wall: 22 more. Into another enemy: 16 to both, and that one flies on if it is light, up to three times.
- **Heavy** enemies and bosses hardly move. They take the force at once, 20 more, so it is never useless: 26 a shove is 37 a second, a little under the Blade.
- **RMB,** held for 16 ticks and let go: `--force`, 7 blocks, 60°, everything ×1.7. Let go early it is a plain shove.
- It never moves the player, so it opens no secrets.
- **For the director:** turns walls and crowds into weapons; best against many small enemies near something solid.
- Loose objects fly too (COMBAT_AND_ITEMS §2.7b).
- The range's targets don't move, so try the throws in the enemy lab.

## 4b. Reply All (2026-12-28, Claude's call, awaiting playtest)

The Legendary melee weapon: a glaive with the two arrowheads of a reply-all button for a blade. **The rule it changes: enemy shots are your ammunition.** Every other weapon wants you out of the line of fire, this one wants you in it.
Code `combat/reply`, numbers in `ReplyTuning`, model from `art/items/melee_models.py` (§3a).

- **LMB,** held to repeat every 10 ticks: 3.8 blocks, 150°, 18 damage. That is 36 a second, a little under the Blade, when nobody shoots at you.
- **Every enemy shot the swing meets** is gone. The first five go back: 14 damage to whoever fired, and a copy for 7 to each of the four others nearest, within 24 blocks. A sender who is dead or unknown is replaced by the nearest enemy.
- A swing catches shots in its first 5 ticks, so half of the time it doesn't: when you swing still counts. It reaches 0.8 blocks farther for shots than for enemies.
- **RMB:** once all the way round, 4.4 blocks, 24 damage, up to ten shots. Then 24 ticks before the next swing.
- **Any colour** goes back, parcels and sand too. Waves along the floor too, if they are shots by code (`KcEnemyProjectile`). Beams, blows and blasts don't.
- A reply always arrives, through walls too. It can set items off, at half their chance, as a hit that an item made.
- **The danger in it:** you have to stand in front of what shoots. What charges at you, and beams, still hurt.
- **For the director:** strongest against crowds that shoot (Spinners, Broadcasters, Uploaders), plain against those that don't (Tokens, Scrapers, Digger). Mix both, never only one.

**The model:** the reply-all icon on a pole of about 2.4 blocks, held at the leather in the middle. The front arrow is cream and the back one gold, both edged in teal light. The gold one's tail winds round the pole, and a clay seal holds the head. Its flat side faces the swing.

## 5. Spells

Redone on 2026-12-27: see [../MAGIC.md](../MAGIC.md). Still true from the first version: every cast fires `ON_CAST`, book charges
refill on `ON_ROOM_CLEAR` and from the playground's Refill button, statuses don't exist yet (Frost is vanilla Slowness, burns
are delayed hits in `combat/arsenal/DelayedHits`).

**Enemies answer back.** They notice players at 48 blocks, but one hurt by a player targets out to 96 for 10 s, so a camp can't
be cleared from outside its sight (`KcEnemyEntity.PROVOKED_RANGE`).

## 6. Blade combo feel (Zelda-style)

Playtest note (user, 2026-11-30): the 3-hit combo is fun but feels janky, the pips and the swing.
The fix is to make each hit readable on its own:
- hit 1 slashes right → left, hit 2 left → right, hit 3 is a full spin;
- hit 3 also leaps, where the movement keys point (user, 2026-12-27); with none held you stay where you stand;
- a sweep arc of teal particles is drawn along the real hit arc of each swing, at the height you hit;
- swing sound pitch rises 1.0 → 1.15 → spin whoosh + heavier hit sound;
- the first-person hand swings in the hit's direction (client, `combat/weapon/client`);
- the combo pips under the crosshair are removed.

## 7. Playground

The weapon range: a button for every weapon that can drop, targets with a damage meter, and **Old guns** for the benched builds. Chest rolls and the
Reroll Shrine are next to it ([../dev/PLAYGROUND.md](../dev/PLAYGROUND.md)).

## 8. Verified (2026-11-30)

- `gradlew runGameTestServer`: all 13 pass. New in `dev/ArsenalGameTests`, `ChakramGameTests`, `SpellGameTests` and `SummonGameTests`:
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

The odds, what happens when you carry a lot, and which supplies come up are in [../TIERS.md](../TIERS.md) §3. For weapons: the tier is rolled first, then the kind
(guns 45, wands 30, books 13, melee and thrown 12), then an item evenly within the kind.

- A gun from a chest comes with 3 magazines of bullets, at least 24 and at most 96.

**Reroll Shrine** (COMBAT §2.2a), block `killclaude:reroll_shrine`, code `RerollShrine`:
- Use it holding a gun. It takes the gun, shows others above itself for 3 s, and hands back a different
  one of the same tier, or one tier higher (25% on layer 1, then 30, 35, 40%). Starting guns are refused.
  The only gun of its tier always comes back one tier higher, and a Legendary as the other Legendary.
- Price: 15 Tokens, +10 for each use, half as much again on each further layer (`director/Economy`), per player, reset by `RerollShrine.newLayer(n)`.
- Payment goes through `RerollShrine.setWallet`, which the items module sets to its Token purse
  ([../m2b/items.md](../m2b/items.md)).
- If the player is gone when it finishes, the gun drops at the shrine, inside the run.

**Checked** (`dev/WeaponGameTests`): all 41 builds fire and do damage; each signature does what §2 says; the shrine
turns every gun into another pool gun; Far Lookup at 17 blocks; Cache Hit's refund; 4,000 rolls a tier; the shrine; the provoked
range. In a real client (`KC_SELFTEST_ONLY=weapons`): the console, the shrine through a real click, and
every pool gun held, fired and seen from the front. **Not checked:** feel, sound, balance in a real fight, co-op.
