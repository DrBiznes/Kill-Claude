# M1b — The arsenal: locked guns, the gun pool, thrown weapons, spells, Blade feel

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
7. **The Chakram and Force Push are out of the game** (**Decided**, james, 2026-12-28), the Chakram's starting set too. git has their code, last in `5e708740`.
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

## 2. The gun pool

**All 44 builds drop** (**Decided**, james, 2026-12-28: "The base guns with custom locked modifiers are also good we can keep all of those that we ahve made").
From 2026-12-27 to then only six did, so there was nothing to choose between. Those six each have a *signature*: a trick no other gun has
(`combat/gun/Signatures`, numbers in `OwnTuning`), with its own effects and sounds. Three more shoot something of our own (§2c). The other 35 (below) are the everyday finds. The list is the `pool(...)` lines in `GunBuilds`.

| Gun | Rarity | Frame | Signature | Also baked |
|---|---|---|---|---|
| Token Stream | Common | **ours**, SMG | **Streaming**: each hit in a row adds 3% damage, up to +75% after 25; the pitch climbs with it. 25 ticks without a hit ends the row | |
| Hot Path | Uncommon | Six Shooter | **Wildfire**: hits burn (1.5 every half second for 3 s). What dies burning flares: 8 damage within 4 blocks, and it lights its neighbours | Hair Trigger |
| Breaking Change | Rare | Blunderbuss | **Kickback**: the blast throws you the other way, so aiming down in the air is a jump. It breaks a fall. Speed you already have is kept | Blackpowder Charge, Lead Core |
| Full Stop | Rare | Arquebus | **Punctuation**: four hits on an enemy in a row, and the fourth does triple damage with a shockwave. A miss starts the count again. Clicks count the row, which goes on through a reload. A kill with the big one fills the magazine | Steel Core |
| Edge Case | Legendary | Blackpowder Revolver | **Bank Shot**: every bounce adds 50% damage (up to +150%) and turns at the nearest enemy in sight | Trick Bullet ×2, Voltaic Core, Hair Trigger |
| Long Context | Legendary | Musket | **Long Context**: one huge shot through everything in line, 40% stronger for each enemy it has been through (up to +200%) | Scope |

- **Glow** (`combat/gun/client/GunGlowLayer`): every build on an Iron's Arms model is drawn again in a colour of its own
  over the bright parts of the texture, so two guns on one frame never look the same. The highlight map is
  made in memory from the installed texture; we still ship none of their files.
- **Full Stop counts hits, not rounds** (**Decided**, james, 2026-12-29: "its every fourth hit of an enemy in a row you cant miss inbetween"). Until then the last round of the magazine was the big one, hit or miss.
  A round that is gone without meeting an enemy is a miss, the big one at a wall too, and a low note says so. With every round on target it is the gun it was: about 40 a second.
- **Kickback runs on the shooter's client**, which keeps the speed it has. The server only forgives the fall.
- **Rarity is set by hand,** from how much a gun changes a fight (TIERS §2), not from its modifier count. So the four that were Legendary by count are Rare,
  and Random Seed is Uncommon: a Legendary needs a signature.
- **A new build** is one `pool(...)` line with a tier and tags, a colour in `GunGlowLayer`, its name, `.desc` and `.lore` in `guns.json`, and a sentence for the director in
  `ai/Facts`. Game tests ask for the texts. Its id can't have `_and_` or `_for_` in it, because trades are written with those.

A build = an Iron's Arms frame + modifiers baked into its slots + our name, lore line and rarity.
Baking fills the gun's own modifier container exactly the way the screen does (same component, same
patch rebuild), so a baked gun behaves as if a player had installed them. Data:
`combat/gun/GunBuilds` (`GunBuild` records). Stack component `killclaude:gun_build` = build id.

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
| 23 | Packet Storm | Blunderbuss | Voltaic Core, Scattershot, Gas Vent | Rare | A cloud of chaining pellets |
| 24 | Freeze Frame | Arquebus | Frozen Jacket, Mechanical Repeater, Gun Oil | Rare | Auto freeze rifle |
| 25 | Flame War | Clockwork Rifle | Incendiary Tip, Scattershot, Hair Trigger | Rare | Burning bullet hose |
| 26 | Infinite Loop | Six Shooter | Enchanted Bullet ×2, Hair Trigger | Rare | Rarely uses ammo |
| 27 | Zero Day | Arquebus | Seeking Powder, Steel Core, Overcharged Powder, Scope, Voltaic Core | Rare | Homing, piercing, chaining |
| 28 | Context Collapse | Musket | Singularity Charge, Blackpowder Charge, Lead Core, Steel Core | Rare | Pull them in, then blow them up |
| 30 | Monolith | Clockwork Rifle | Mechanical Accelerator, Overcharged Powder, Frozen Jacket, Voltaic Core, Gun Oil | Rare | Everything, at full auto |
| 32 | Verbose Mode | **Token Stream** | Scattershot, Buffer Spring | Uncommon | Even more bullets |
| 33 | Keep-Alive | **Token Stream** | **Cache Hit** | Uncommon | Kills keep it firing |
| 34 | Remote Call | Musket | **Far Lookup** | Uncommon | Better the farther away you are |
| 35 | Final Answer | Six Shooter | **Stop Sequence** | Uncommon | Count to six |
| 36 | Cold Start | Blackpowder Revolver | **First Token**, Frozen Jacket | Rare | A freezing opener after each reload |
| 37 | Random Seed | Clockwork Rifle | **High Temperature**, Gun Oil | Uncommon | Wildly uneven damage |
| 38 | Edge Network | Arquebus | **Far Lookup**, Scope | Rare | Four long shots |
| 39 | Stream of Consciousness | **Token Stream** | **Cache Hit**, **High Temperature**, Voltaic Core | Rare | Chaining, uneven, rarely stops |

Bold = ours.

The starter revolver of the Revolver set stays the plain frame with the `starter` flag. The flag only
keeps it from being gambled at the weapon shrine: since 2026-12-27 it uses ammo, and the set brings 64 bullets, one stack.

## 2a. Token Stream, our first own gun (2026-12-25)

An SMG on Iron's Arms' API (`GunProfile` + `GunItem`), registered by us: `combat/gun/OwnGuns`, numbers
in `OwnTuning`. Weak, fast and wide.

| | |
|---|---|
| Damage | 3 a bullet (a Token has 12 HP: 4 bullets) |
| Fire delay | 2 ticks, automatic: 30 damage a second while everything hits, 43 with Streaming full, 28 with the reload counted |
| Spread | 4°, so it is a close-range gun on any map |
| Magazine, reload | 30 rounds (3 s of fire), 1.5 s |
| Modifier slots | 6, for our builds only |
| Hit-stop | None. A stop on every hit at this rate would freeze the target for good |

The model, texture, glow map and animations are written by `art/scripts/token_stream.py`: a white body, a
glowing barrel in an open cage, a line of text scrolling along each side and tokens stacked in the magazine.
No Blockbench was used.

## 2b. Our own modifiers (2026-12-25)

The six signatures are in §2.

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

## 2c. Guns with shots of our own (2026-12-28)

**Decided** (james, 2026-12-28): "a bunch of custom fun and silly and cool and iconic guns like enter the gungeon with interesting bullet types but tehy should all just accept the basic bullet".
The numbers and rules are **Claude's call**, and nobody has played them yet.

| Gun | Rarity | Damage | Fire, magazine, reload | What flies |
|---|---|---|---|---|
| **Rubber Duck Launcher** (`duck_launcher`) | Common | 18 to everybody within 2.5 blocks | One a click, 0.5 s apart; 6; 1.8 s | A duck in an arc. It bounces twice with a quack and bursts on the third touch, or on the first enemy |
| **Pop-Up Blocker** (`popup_blocker`) | Uncommon | 5 a window | Automatic, 0.2 s apart; 20; 1.7 s | A window that sticks to whom it hits for 6 s. The fifth closes them all: 20 to everybody within 3 blocks. **Windows of several players count together** |
| **404** (`not_found`) | Legendary | 35 | One a click, 0.6 s apart; 8; 1.5 s | A 404. It is gone after 2 ticks or at a wall, turns up behind the nearest enemy within 24 blocks, walls or not, and hits. With nobody there the round goes back into the magazine |

- **How it works:** Iron's Arms does everything up to the shot, so spread, damage, versions, passives and ammo work as on any gun. One baked modifier says what flies (`ArtificeBridge.OWN_SHOT`). When the
  bullet would enter the world, `ArtificeBridge` leaves it out and puts our own shot there, with the same place, way and damage.
- **Code:** `combat/gun/shot`. `OwnShot` is the base: whom it may hit, what happens at a wall or an enemy, a hit and a splash. A splash is `AREA`, never crits and counts half for procs.
- **A new one:** a class on `OwnShot`, a line in `ShotModule` with its `Kind`, a renderer (plain boxes in code), a modifier in `OwnModifiers`, a profile in `OwnGuns`, numbers in `OwnTuning`, then a build as in §2.
- **They look teal** like all that is a player's. Close to your eyes a shot is drawn smaller, or it would hide what you aim at.
- **Models:** `art/scripts/own_guns.py`, on `gun_kit.py`, which `token_stream.py` uses as well. `drawn` in the kit puts pixel drawings on the faces of a box.
- **Checked** (`dev/OwnShotGameTests`, and `KC_SELFTEST_ONLY=own_guns` in a real client): bounces, the burst, five windows, the 404 behind a wall, the round that comes back, and pictures of each in the hand
  and in flight. **Not checked:** how they feel, how they sound, two real players' windows on one enemy.

## 2d. What a gun's bullets are multiplied by (2026-12-29)

Iron's Arms' frames are built for another game. Emptied and reloaded over and over they do 6 to 27 damage a second, where our melee weapons do 40 and more. So a bullet's damage is multiplied on its way
into our pipeline (`combat/gun/GunPower`, applied in `ArtificeBridge`), by a number that brings the plain frame to what a Common ranged weapon should do: 28 a second ([../TIERS.md](../TIERS.md) §2a). Claude's call.

| Frame | Theirs: damage, rounds, between shots, reload | A second, as theirs | Times | A shot now | A second now |
|---|---|---|---|---|---|
| Blackpowder Revolver | 10, 6, 0.5 s, 2 s | 12 | 2.3 | 23 | 28 |
| Six Shooter | 8, 6, 0.15 s, 1 s | 25 | 1.1 | 8.8 | 28 |
| Flintlock | 20, 1, 2 s | 10 | 2.8 | 56 | 27 |
| Musket | 18, 1, 3 s | 6 | 4.6 | 83 | 27 |
| Blunderbuss | 22 in 8 pellets, 2, 1.5 s | 27 | 1.0 | 22 | 27 |
| Arquebus | 12, 4, 1 s, 2.5 s | 7 | 3.8 | 46 | 28 |
| Clockwork Rifle | 7, 10, 0.2 s, 1.5 s | 20 | 1.4 | 9.8 | 28 |

- **A build of a higher tier** gets a little more on top: Uncommon 1.1, Rare 1.2. The steps are small because its modifiers are most of what makes it better.
- **The guns with a signature** change their frame's damage or speed themselves, so each has one number of its own in place of those two: Hot Path 1.0, Breaking Change 1.1, Full Stop 2.0, Edge Case 2.2, Long Context 1.9.
  That puts Full Stop at about 40 a second with its last round counted, Edge Case at 40 before any bounce, and Long Context at 85 a shot and 45 a second on the first enemy in line.
- **Only the bullet is multiplied.** What a modifier adds, a blast or a chain, stays as Iron's Arms made it.
- **Our own guns** (§2a, §2c) have their numbers in `OwnTuning` and are not in the table: Token Stream 28, Rubber Duck Launcher 22 (a blast), Pop-Up Blocker 32, 404 44, and the four of §2e.
- **The tooltip of Iron's Arms** still shows the frame's own damage.
- **Checked** by `WeaponGameTests.rangedKeepsToItsTier`, which reads the frames' numbers from Iron's Arms, so an update of theirs that changes a frame fails the test.

## 2e. The big ones (2026-12-29, Claude's call, awaiting playtest)

**Decided** (james, 2026-12-29): "more cooler custom guns like a missle launcher just a few more highest two tiers for guns". Which four, and their numbers, are Claude's call.
They are made like those of §2c: a shot of our own behind one baked modifier, and they take the basic bullet.

| Gun | Rarity | Damage | Fire, magazine, reload | What it does |
|---|---|---|---|---|
| **Kernel Panic** (`kernel_panic`) | Rare | 14, then 22 | One a click, 0.7 s apart; 4; 2 s | A shell in an arc. Where it lands it goes off: 14 within 3 blocks, and they fly up. It lies there, a ring closes on it, and 0.6 s later it goes off again: 22 within 4.5 blocks |
| **Beam Search** (`beam_search`) | Rare | 10 a pulse | Held, 5 pulses a second; 24; 1.6 s | A beam of 40 blocks that arrives at once. From whom it hits it forks to the 3 nearest others within 7 blocks, 5 each |
| **Ship It** (`ship_it`) | Legendary | 57, and 4 times 5.7 | One a click, 1 s apart; 2; 2.5 s | A rocket that gets faster as it flies. 57 within 2 blocks of the blast, falling to half at 4.5. Out of the blast come 4 hotfixes: small rockets that go up and out, then each to an enemy within 14 blocks, a different one if there are enough |
| **Uplink** (`uplink`) | Legendary | 12 a pulse | Held, 5 rounds a second; 20; 2 s | It only points. The first round marks the spot; half a second later a pillar of light comes down on it, a pulse to everybody within 2.5 blocks. Every round after that is another pulse and tells the pillar where you look: it walks there at 14 blocks a second. It goes when the rounds stop |

- **A second on the one aimed at:** Kernel Panic 30, Ship It 36 and Uplink 36, which is what a blast of their tier should do (80% of 38 and of 45, [../TIERS.md](../TIERS.md) §2a); Beam Search 38. `rangedKeepsToItsTier` checks it.
- **Why these tiers:** Kernel Panic and Beam Search decide where you aim, at the middle of a pack. With Ship It and Uplink you plan the fight round two rockets or round where the pillar stands, and the others see it from across the map.
  COMBAT §2.2 had planned Beam Search as Uncommon; a beam that forks is more than that.
- **What each is bad at:** Kernel Panic at whoever walks out between the blasts, Beam Search at one enemy alone, Ship It at whoever is still there after two rockets, Uplink at fast enemies, who outrun the pillar.
- **One tap of Uplink** still brings the pillar down once. Held, the three rounds before it is down only point.
- **A beam and a pillar are not things that fly.** One `BeamShot` or `PillarShot` stays in the world as long as its rounds come, and each round feeds it (`OwnShot.joins`). The beam is drawn on the client along its shooter's own eyes.
- **What they look like:** a crashed computer with a fat barrel, a white rifle round a rod of light with a fork at the muzzle, a launch tube in a cardboard sleeve, and a handset with a dish. All from `art/scripts/own_guns.py`.
  The big effects are `combat/weapon/BigFx`, which the Legendary melee weapons use too.
- **Sounds** are the game's own and Iron's Arms', pitched. Nobody has heard them yet.
- **Checked** (`dev/OwnShotGameTests`, and `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=own_guns KC_GUNS=kernel_panic,beam_search,ship_it,uplink scripts/cloud-client.sh`): both blasts, the fork, the rocket's blast and all four hotfixes, the pillar's coming down, its pulses and its going. **Not checked:** how they feel and sound, Uplink indoors under a low ceiling, two players' beams on one enemy.

## 3. Action items (our weapons, spells and grenades)

`combat/arsenal`: an `ActionItem` base class with `press`, `release` and `heldTick` hooks. The client
(`arsenal/client/ActionInputClient`) owns LMB/RMB while one is held in the main hand in a combat
zone, swallows vanilla attack/use, and sends press/release edges (`ArsenalInputPayload`). RMB is only
taken when the item has a secondary, so an offhand shield still raises under a wand without one.
The server re-reads the held item on every input and ticks held items. Everything is decided there.

## 3a. How a melee weapon looks (2026-12-28)

**Decided** (james): they are 3D like the wands and guns, and still low resolution, 16x, the way Wynncraft does it. The rest is **Claude's call**, awaiting playtest.

- **One pixel is one sixteenth of a block,** never finer. The colours are drawn pixel by pixel, no noise and no gradients.
- **A weapon is a few pixel drawings with thickness.** `art/items/melee_kit.py` cuts a drawing into boxes, and each letter has a colour and a thickness. Edges are thin (0.6), blades 1.4 to 2, fittings 2.6 to 3.4. The steps between them make it 3D.
- **The same materials on every one:** black steel, an edge of teal light that glows in the dark, brass where parts meet, brown leather where the hand goes, one spot of clay. Cream is for Reply All's front arrow. New colours go in the kit, so that the next weapon can have them.
- **The shape says which weapon it is,** in the slot too: a broad clipped blade, the reply-all icon on a pole.
- **Size:** 15 to 45 pixels long. In your own hand it stays in the right third of the screen.

**To make a new one:** a file `art/items/melee/<id>.py` with its drawings and poses ([melee-kit.md](melee-kit.md)). The older weapons are functions in `art/items/melee_models.py`; `python art/items/melee_models.py <name>` writes the finished model and texture (64 x 64).
Handles stand upright and the edge faces north (-z). Keep two drawings from sharing a plane, or they flicker: move one by 0.03.
For pictures of it held, add its id to `dev/HeldScript` (it lists the older weapons only) and run `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=held scripts/cloud-client.sh`. In a minute and a half it takes pictures of every weapon on that list beside a wand and a gun: in your hand, from outside, swung, in the slots, on the ground.

**In your own hand** (2026-12-28, after james: the first-person view of the new models was "off" and looked "weird"; awaiting playtest). Rules for the next one too:

- **Show the edge and the handle, not the flat side.** The weapon leans forward and in, its edge towards the middle of the screen, and the handle runs out of the picture at the bottom right, where the hand is. The first poses had the flat side to the camera and the handle outside the picture, so it looked like a sign that floats there.
- **`in_hand(rotation, scale, grip)`** in `melee_models.py` puts the drawing's height `grip` in the hand. Everything turns about that point.
- **A swing goes through poses of its own,** in `combat/arsenal/client/MeleeHandClient`: strike, stay there a moment, come back. It has its own clock, not vanilla's swing, and the next swing sets out from wherever the last one had got to. So the Blade's three hits are one movement: right to left, back again, all the way round.
- **The light goes the way the hand goes.** The arcs of the Blade and of Reply All are drawn from the right, like the swing. They ran the other way before.

## 4. Grenades and summons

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
| **Zip Bomb** | Sticks where it lands, drags light enemies in from 7 blocks for 1.2 s, then bursts: 40 to everyone within 3.5 (AREA). Heavy ones stand firm. 2026-12-28, awaiting playtest |
| **Rate Limiter** | Stasis charge. Sticks where it lands; for 5 s every enemy in 5 blocks is slowed 60% and enemy projectiles in range freeze in place, then shatter (deleted) |

Player things stay teal. Grenade telegraphs (fuse ring) are teal too, never white.

## 4b. Reply All (2026-12-28, Claude's call, awaiting playtest)

The Legendary melee weapon: a glaive with the two arrowheads of a reply-all button for a blade. **The rule it changes: enemy shots are your ammunition.** Every other weapon wants you out of the line of fire, this one wants you in it.
Code `combat/reply`, numbers in `ReplyTuning`, model from `art/items/melee_models.py` (§3a).

- **LMB,** held to repeat every 10 ticks: 3.8 blocks, 150°, 22 damage. That is 44 a second, about the Blade, when nobody shoots at you. A Legendary's 64 takes one shot sent back a second.
- **Every enemy shot the swing meets** is gone. The first five go back: 18 damage to whoever fired, and a copy for 9 to each of the four others nearest, within 24 blocks. A sender who is dead or unknown is replaced by the nearest enemy.
- A swing catches shots in its first 5 ticks, so half of the time it doesn't: when you swing still counts. It reaches 0.8 blocks farther for shots than for enemies.
- **RMB:** once all the way round, 4.4 blocks, 30 damage, up to ten shots. Then 24 ticks before the next swing.
- **RMB kept down** (2026-12-29, §4e), for up to 3 s: the glaive goes on turning overhead, and every shot that comes within 6 blocks, from any side, is kept: up to 24, which go round with it. Let go, and they go back one a tick, each to its sender with its copies, with a burst of 30 and 6 more for each shot to everyone within 7 blocks. Then 6 s of rest, only if it kept something. Change weapons and they are lost.
- **Any colour** goes back, parcels and sand too. Waves along the floor too, if they are shots by code (`KcEnemyProjectile`). Beams, blows and blasts don't.
- A reply always arrives, through walls too. It can set items off, at half their chance, as a hit that an item made.
- **The danger in it:** you have to stand in front of what shoots. What charges at you, and beams, still hurt.
- **For the director:** strongest against crowds that shoot (Spinners, Broadcasters, Uploaders), plain against those that don't (Tokens, Scrapers, Digger). Mix both, never only one.

**The model:** the reply-all icon on a pole of about 2.4 blocks, held at the leather in the middle. The front arrow is cream and the back one gold, both edged in teal light. The gold one's tail winds round the pole, and a clay seal holds the head. Its flat side faces the swing.

## 4c. Melee weapons with chains (2026-12-28, Claude's call, awaiting playtest)

**Decided** (james): more melee weapons, of a few kinds as in the Souls games, with three or four hits that differ and a special as in Elden Ring, each with a model of its own. Which weapons, and their numbers, are Claude's call.

**There are forty melee weapons.** Their families and tiers are in one table, [melee-kit.md](melee-kit.md), "The forty". Fourteen are written up in this doc: the Blade (§6), Reply All (§4b) and the twelve below.
The other twenty-six live in files of their own (`combat/melee/weapons`) and are written up in `melee/`: [swords](melee/swords.md), [heavy](melee/heavy.md), [spears](melee/spears.md), [polearms](melee/polearms.md) (Main Branch too),
[daggers](melee/daggers.md), [fists](melee/fists.md), [whips](melee/whips.md), [Cron Job](melee/rework_cron_job.md), [Daisy Chain](melee/rework_daisy_chain.md). How the older ones look now: [restyle](melee/restyle.md), [Zero Latency](melee/zero_latency.md).

The twelve: code `combat/melee`, numbers in `MeleeTuning`. For every chain weapon, these and the kit's: LMB held goes through the chain, RMB is the special. A press up to 8 ticks early still counts, so one can tap along. Attack speed shortens the chain, wind-ups too; cooldown rate shortens the special's recharge, which starts when it ends.

| | LMB | On one enemy | RMB |
|---|---|---|---|
| **Pointer,** a spear (Common) | 4 thrusts at whoever stands on the line you look along: 5 blocks, 17 each, the last 6 blocks and 28 | 40 a second | A charge of about 8 blocks. Everyone in line once, 34. 5 s |
| **Tab and Shift,** two curved swords (Uncommon) | Right, left, right, both: 3 blocks, 12 each, 19 for both. Each carries you a little ahead | 46 | Held, up to 2.5 s: you spin, walk a third faster and go where you like. 10 every 4 ticks to all within 3.2. 5 s |
| **Legacy Code,** a slab of old stone (Rare) | Two swings of 160° and 4.4 blocks for 48, 0.3 s after they begin. The third comes down in front, 5 blocks, 60. Every hit opens a wound: 8 over 4 s | 54 with the wounds | A leap. Where you land the ground breaks, 66 within 4.5 blocks, light enemies fly up. Then old stone breaks out in two rings, to 9.5 blocks, 34 and two wounds to whom the landing missed. 9 s ([melee/rework_legacy_code.md](melee/rework_legacy_code.md)) |
| **Git Pull,** a halberd with a hook (Common) | Right, left: 4.2 blocks and 150° for 24 each. Then all the way round for 33 | 40 | The hook flies 16 blocks, 23. Light ones land in front of you and stand still a moment; to heavy ones you fly yourself. 6 s, 1.5 s after a miss |
| **Ban Hammer** (Rare) | A wide blow for 46, 0.3 s after it begins, and one straight down for 69 that bans: marked, 10% more damage for 6 s | 54 with the mark | A gavel 5 blocks tall falls on whom you look at, up to 14 blocks: 90 within 2.8, 40 to the rest within 6.5, all of them banned. Light ones fly, and whoever meets a wall takes 40 more. 10 s ([melee/rework_ban_hammer.md](melee/rework_ban_hammer.md)) |
| **Zero Latency,** a katana (Legendary) | Two quick cuts for 25 and one from above for 40. The blade does 60% of each, and 0.3 s later its ghost does the other 40% | 64 | Held: into the sheath, and you walk slower. After 0.8 s it glints. Let go, and time stops within 10 blocks for 3 s: enemies and their shots hang where they are, a boss is at half speed. LMB dashes 5 to 9.5 blocks through whoever you look at and leaves a cut in the air, one about every 0.35 s. RMB again, or time running out, is the sheath: 0.5 s later everyone inside takes 40, and 25 more for each cut through them, up to three. Let go within 0.3 s of the glint it lasts 4.5 s, and 0.7 s after the cuts one last slash does 45 to all within 16 blocks. 12 s, 0.5 s if you let go too soon |
| **Singularity,** a sword as long as two people (Legendary) | Two swings of 160° and 5.2 blocks for 58, 0.3 s after they begin. The third comes down in front for 90 | 64 | The blade goes up and a dark star lights over it. For 1.7 s everyone within 14 blocks is dragged to your feet, light ones off theirs, heavy ones a step at a time, and you walk slowly. Then it falls: 120 within 6.5 blocks. 12 s |
| **Hard Fork,** a great trident (Legendary) | Two thrusts of 5.5 blocks for 27, then one of 6.5 for 45, at everyone on the line | 64 | Thrown at the sky. 0.8 s later it lands where you look, up to 28 blocks away, as big as a tower: 110 within 5.5 blocks. From there two cracks run out for 10 blocks and each splits in two for 10 more. 55 to whoever a crack runs under, once. 12 s |
| **Backslash,** a sabre (Common) | Two cuts of 3.4 blocks for 14 and a third for 20 | 40 | A cut of 180° and 4 blocks for 26, and a leap back of about 6 blocks. 4 s |
| **Brute Force,** a club (Common) | A swing for 36, 0.3 s after it begins, and one straight down for 54 | 40 | Held: you walk slower, and after 1.5 s it chimes. Let go: 40 at a tap, up to 100 at the chime, and then the floor jumps and light ones fly. 6 s |
| **Ping,** a rapier (Uncommon) | Three thrusts of 4.5 blocks for 13, 0.3 s each, then one of 5.2 for 22 | 46 | To the nearest enemy on the line you look along, up to 14 blocks: 40, and back to where you stood. 5 s, 1 s after a miss |
| **Force Quit,** a great axe (Uncommon) | Two swings for 39 and one from above for 60 | 46 | From above, 0.4 s after the press: 68 in a narrow arc, or three times that to whoever has 35% of their health or less. If it ends someone, 1.5 s instead of 10 s |

- **For balance:** a Common does about 40 a second on one enemy, an Uncommon 46, a Rare 54, a Legendary 64 ([../TIERS.md](../TIERS.md) §2a; `chainsKeepToTheirTier` checks it, and `KitWeaponGameTests` the files of their own). Until 2026-12-29 it was 40, 44, 50 and 56.
- **What each is bad at:** the spear at whatever comes from the side, the swords at anything out of arm's reach, the slab at whatever moves while it is still in the air, the halberd at nothing much, which is why it isn't stronger, the hammer when it misses, the katana while its sword is in the sheath, Singularity while its blade is up (anything that shoots has 1.7 s), Hard Fork at whoever has walked on by the time it lands. The sabre is short and its leap can end in a pit, the club is slow, the rapier hits one at a time, the axe is plain against the healthy.
- **For the director:** the spear likes rows and corridors, the swords crowds of small ones, the slab slow heavy ones and packs that stand together, the hook what keeps its distance, the hammer small ones near walls and edges, the katana being surrounded, Singularity crowds of light ones spread over a room, Hard Fork groups far off and rows; the sabre whatever hits back, the club single heavy ones, the rapier shooters that stand far apart, the axe a crowd already hurt.
- **Tab and Shift is one item and two swords.** The second is drawn in the other hand as long as that is empty.
- **Who counts as light:** whatever `isLaunchable` says, the same as for the slab.
- **A leap** lands when you do, however deep that is, and never hurts you. The player's own client moves them (`MeleePayload`), so it is smooth, and the server hits where it sees them.

**To make a new one:** a file of its own, `combat/melee/weapons/<Name>.java`, with its model, texts and tests beside it. Nothing else is edited ([melee-kit.md](melee-kit.md)).
An id must not contain `_and_` or `_for_`: the director's trades are written with them.

**The models** of the twelve, the Blade and Reply All come from `art/items/melee_models.py`, those of the files of their own from `art/items/melee/<id>.py`. The second sword of Tab and Shift is a model of its own, `shift`. The briefs for the older ones: [../ENEMIES.md](../ENEMIES.md) §8, jobs 16 and 18 to 20, all delivered.

## 4e. The great moves of the Legendaries (2026-12-29, Claude's call, awaiting playtest)

**Decided** (james, 2026-12-29): the Legendary melee weapons had weak abilities. They should have the coolness of Elden Ring's great weapons, "like rahdans thing where he pulls everyone in and giant magic stuff tied to the weapon and proper huge models".
We take the feeling and nothing else: the moves, names and models are ours.

- **A Legendary's RMB is seen across an arena.** Friends should turn round. Each of the first four has one thing no other weapon does: Singularity moves the whole room, Hard Fork strikes far away and spreads, Zero Latency stops time and lets you cut inside it, Reply All keeps a storm and lets it go. The three since: God Object's hands, Main Branch's tree, Split Brain's two giants ([melee/fists.md](melee/fists.md), [polearms](melee/polearms.md), [daggers](melee/daggers.md)).
- **The weapon itself appears, as big as a tower,** for Singularity and Hard Fork: the item's own model, nine and eight times its size, lit from within, falling from the sky. So a better model makes the move better by itself.
- **The numbers of TIERS §2a are untouched.** Every chain still does 64 a second on one enemy. The great moves are for crowds, come every 12 s, and the katana's ghost does a part of each cut, never more.
- **Players stay teal,** with black for Singularity (COMBAT §1). Lightning is only seen.
- **The effects** of the first four come from `combat/weapon/BigFx` (shared with the wands: `giant` draws an item of any size in the air) and, since the pixel restyle, from the melee kit's `Fx` ([melee-kit.md](melee-kit.md)). Both are light and noise only, never saved, and end by themselves; whoever calls them does the damage.
- **Models:** Singularity, Hard Fork and the two older ones got their huge models on 2026-12-29 (job 19, [../ENEMIES.md](../ENEMIES.md) §8).
- **Zero Latency stops time** (rework of 2026-12-31, the pilot of §4f; **Claude's call, awaiting playtest**; numbers in `ZeroLatencyTuning`):
  - **It says what to do by itself.** A clock face of teal marks stands round the field and goes out mark by mark, dust hangs still, the edge of your screen darkens, shots wear a halo, and one short line shows the two buttons.
  - **LMB is the dash** because it is the attack: it goes at whoever is nearest your look, so nobody has to aim at a place. Whoever your body passes is cut, once for each dash.
  - **The end has a breath before it.** The sword clicks in, everything trembles for 0.5 s, then all cuts go off together. After a perfect draw the sword itself, 16 blocks long, stands up in the sky ahead and comes down across the arena.
  - **Shots that hung there shatter** at the end. Called off, they fly on.
  - **Nobody can be left frozen** (`Stasis`): no enemy is changed, its next tick is only skipped, and that is asked for again every tick. Another weapon in the hand, death, leaving, a new level or more than 26 blocks from the middle calls it all off, and no cut goes off. Two who hold the same enemy each hold it for themselves. Players are never held. `Stasis` is there for other weapons too.
- **Magic you see while it is held** (`arsenal/client/WeaponAura`): a glow, tongues of light and motes along the blade, for everybody who sees you, thinner in your own hand. A Rare or Legendary gets one by a line in `ArsenalClient.auras`: three colours, a width, where its blade is and how its motes move. A thick blade also says how far its model reaches, or the pixels are buried in it. Zero Latency, Ban Hammer, Legacy Code and the weapons of the kit have one.
- **Not checked by a person.** Tests cover who is hit, for how much and when. How it looks was seen once, in pictures a robot took.

## 4f. Families, and what a tier gets (2026-12-31)

**Decided** (james, 2026-12-31): the higher tiers need abilities and magic that show their rarity, as in Elden Ring, and they are grander versions of the common weapon types. The lower tiers keep their models.
The pool was sixteen then. **Decided** (james, 2026-12-31): it grows to **forty**.

**Seven families:** swords, heavy, spears, polearms, daggers, fists, whips. Which weapon is which, by tier: [melee-kit.md](melee-kit.md), "The forty". 12 are Common, 11 Uncommon, 10 Rare, 7 Legendary.

**What a tier gets** (**Claude's call**):

- **Common:** clean technique, no magic.
- **Uncommon:** one trick and a small effect.
- **Rare:** an element or status (`combat/status`) that item builds can feed on, magic on the blade, and a magic skill that is seen.
- **Legendary:** its skill changes the whole arena, and the ordinary swings carry magic too.

**The rework of the older ones is built, awaiting playtest:** Zero Latency first, as the pilot that set how big the magic looks (james played its time stop and called it a pretty good pilot), then Ban Hammer, Daisy Chain, Legacy Code and Cron Job
([melee/](melee/rework_ban_hammer.md), `rework_*.md`). Every older skill is redrawn in the kit's pixels ([melee/restyle.md](melee/restyle.md)).

## 4d. Weapons one throws (2026-12-28, Claude's call, awaiting playtest)

**No more chakrams** (**Decided**, james, 2026-12-28), so nothing here is a disc that comes back by itself. Code `combat/thrown`, numbers in `ThrownTuning`, no ammo. What flies is an `OwnShot` (§2c) and is drawn in `gun/shot/client`.

| | LMB | On one enemy | RMB |
|---|---|---|---|
| **Cherry Picks** (Common) | Held: a small pick every 0.3 s, 9. It stays in the wall or the enemy it hits. Up to 12 are out, for 20 s at most | 30 a second, about 40 with calling them back | All of them fly back to your hand at once, through walls and everyone in between: 5 for each pick that passes |
| **Throw Exception,** a javelin (Uncommon) | Tapped: 20, stops at the first. Aimed for a second, until it chimes: 54, farther, through everyone in line | 33, aimed 34 | A leap up and back, and three of them in a fan from up there, 20 each. 8 s |

- **The javelin was lowered** on 2026-12-29, from 26 and 72: it did 43 a second from afar, a third over what an Uncommon ranged weapon should ([../TIERS.md](../TIERS.md) §2a).
- **The idea of the picks:** where you stand when you call them is the attack. Put twelve into the far wall and the crowd is between you and them.
- **For the director:** the picks like crowds with a wall behind them, the javelin rows, and whoever runs at you.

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

The weapon range: a button for every weapon that can drop and targets with a damage meter. Chest rolls and the
weapon shrine are next to it ([../dev/PLAYGROUND.md](../dev/PLAYGROUND.md)).

## 8. Verified (2026-11-30)

- `gradlew runGameTestServer`: all 13 pass. New in `dev/ArsenalGameTests`, `SpellGameTests` and `SummonGameTests`:
  - `gunBuildsBake`: all 30 builds bake, with the right modifiers, rarity, build id and a full magazine;
  - `gunModifierLock`: G (through the real packet handler and the mixin) opens for a plain gun outside
    a zone, and stays shut for a build, and for a plain gun inside a zone;
  - `grenadeExplodes`, `spellsWork` (Spark hits, a book spends and refills a charge, Interrupt
    deletes enemy shots), `startingSets`.
- Playground self-test: every Start set and Loot button answers `success 1`; no model or texture
  errors in the log.

Second weapons pass (2026-11-30), `gradlew runGameTestServer`: all 18 pass. New: `summonCapAndExit` (cap 2, oldest replaced, wolves gone when the owner
dies), `whipTagsForWolf`, `companionsAreAllies` (no player target, gone on logout). Summoner floors are in the x−16 column. Changing dimension isn't testable with a fake player on the test
server. The playground self-test (client) was not run this pass.

**Not verified (needs the playtest):** how any of it feels: grenade arcs, spell
readability, the Blade swing and hand motion, the guns' balance against our enemies, co-op.

Test notes: GameTests that need damage must stand inside the arena's bounds in the arena dimension
(the arena returns anyone outside them to its spawn), and keep a wide ring of chunks forced so that
nothing in flight freezes in an unticked chunk.

## 9. First playtest (user, 2026-11-30)

- **Blade:** feels great. The Zelda-style combo (no pips, direction + sound + spin) is kept.
- **Wands:** feel great.
- **Chakram:** needs a lot of work. Specifics (asked 2026-11-30): aiming felt good and it always came
  back, but the catch was unreadable ("does it auto catch? does catching reduce the cooldown?"), the
  flight looked bad, and it felt weak and boring. Reworked: Perfect catch, client flight, juice,
  bank-shot assist, DPS matched to the other starters. Second playtest (2026-11-30): "it all feels
  great". Taken out on 2026-12-28, after 0.1.0 (§0).
- Requests: a bow line with magic effects (COMBAT §2.3a; later cut, §10), a fourth weapon class in the Terraria
  sense, the summoner (COMBAT §2.3b), and companions from items, including a Claude-themed one.

## 10. Next weapons pass

1. ~~Bows~~: cut on 2026-11-30 (user call).
2. Summoner line and companions (COMBAT §2.3b): companion base, one summon item (a **wolf** for now,
   user call), one whip. **Built** (§4, Summoner): Wolf Whistle + Tagging Whip. Awaiting playtest.

Weapons are classes (COMBAT §2.3): each of these is the base weapon of its class. Many more unique
weapons and tiers per class come later.

## 11. Not done yet

- A melee parry (COMBAT §2.3 planned it for Gauntlets; the four fist weapons have none), Content Filter shield.
- More of our own guns (COMBAT §2.2 lists them).
- The weapon shrine has placeholder block models.
- Weights that react to how the run is going (Pacer v1). Today they depend on the loot tier alone.
- Real art for every item here.

## 12. Weapon loot, versions and the weapon shrine

Code: `combat/loot`, numbers in `LootTuning`. It fills `director/LootRolls`' WEAPON and CONSUMABLE kinds,
so chests get it with no code of their own.

The odds, what happens when you carry a lot, and which supplies come up are in [../TIERS.md](../TIERS.md) §3. For weapons: the tier is rolled first, then the kind
(guns 45, wands 30, books 13, melee and thrown 12), then an item evenly within the kind.

- A gun from a chest comes with 3 magazines of bullets, at least 24 and at most 96.

**Versions** (COMBAT §2.2a), code `WeaponVersions`:
- The component `killclaude:weapon_version`, missing on v1. `LootRolls` stamps every weapon it gives with the layer's version (`WeaponVersions.found`); a new way to hand out weapons has to call it too.
- Each version adds 25% of the first one's damage (`LootTuning.VERSION_DAMAGE`; 15% until 2026-12-29, [../TIERS.md](../TIERS.md) §2a).
- `CombatCore` multiplies a hit by the version of the weapon behind it, before crits and triggers. A gun's hit carries its stack (`DamageEvent.weapon`). For the rest the version is found by the hit's
  source id: the weapon in the hand, or else the best one carried, because a spell can land after you have switched. **A new weapon whose hits have another id than its item needs a line in `behind`.**

**Weapon shrine** (COMBAT §2.2a), blocks `reroll_shrine` (the box), `shrine_update` and `shrine_gamble`, code `WeaponShrine`:
- Levels place it with `Halls.weaponShrine`. A plate finds the box right beside it.
- The gamble gives a different weapon of the same tier, or one tier higher (25% on layer 1, then 30, 35, 40%), and none you carry as long as there is another. The kinds come up as in a chest.
  The only weapon of its tier comes back one tier higher.
- Update: 20 Tokens for each version. Gamble: 15, +10 for each use. Half as much again on each further layer (`director/Economy`), per player, reset by `WeaponShrine.newLayer(n)`.
- Payment goes through `WeaponShrine.setWallet`, which the items module sets to its Token purse
  ([../m2b/items.md](../m2b/items.md)).
- If the player is gone when it finishes, the weapon drops at the shrine, inside the run.

**Checked** (`dev/WeaponGameTests`): all 44 builds fire and do damage; each signature does what §2 says; the shrine
turns every gun into another weapon of the pool; Far Lookup at 17 blocks; Cache Hit's refund; 4,000 rolls a tier; the shrine; the provoked
range. In a real client (`KC_SELFTEST_ONLY=weapons`): the console, the shrine through a real click, and
every pool gun held, fired and seen from the front. **Not checked:** feel, sound, balance in a real fight, co-op.
