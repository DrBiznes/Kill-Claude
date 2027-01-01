# Combat and items

This is the heart of the game. Goal: bullet-hell-lite that is readable with Minecraft movement,
and builds that feel different in the hands, not just in the numbers.

## 1. Rules of readable combat

1. Every enemy attack has a telegraph of at least 0.5 s (0.8 s on Temperature 0.2).
2. Enemy projectiles are modelled, glowing, and slow: 6–12 blocks/s. You dodge by strafing and jumping.
3. Colour language, never broken:
   - **Orange** — move out of the way.
   - **Blue** — ground wave, jump it.
   - **Purple** — can be reflected or parried.
   - **White outline on floor** — area about to be hit.
   - Your own spells may be fire, ice or lightning, but never look like these four (MAGIC §4).
4. Max ~40 live enemy projectiles per player on screen. The spawner enforces this. The one exception is a boss's bullet hell (BOSSES §1b), which may fill the floor: up to 90.
5. Damage numbers, hit-stop (2 ticks) and knockback on every player hit. Kills must feel good.
6. No dodge roll, no i-frames. Safety comes from position, jump height, movement moves (§2.5), spells
   Interrupt scrolls (§2.6) and, for some builds, an offhand shield (§2.3). Gungeon's dodge roll is
   deliberately not imported (open question for playtest).
7. **Physics follows the same rules (decided 2026-11-20).**
   - Moving hazards (swinging blades, falling platforms, rolling boulders) telegraph like attacks:
     a floor outline or a sound cue at least 0.5 s before they can hit.
   - Physics damage goes through the pipeline as kind `PHYSICS` and is capped per hit (§2.7a), so a
     stray crate never one-shots anyone.

## 2. Player kit

**Direction (decided 2026-11-16).**
- **Vanilla-plus.** It should feel like Minecraft with more, in the spirit of classic and modern CTM maps
  ([research/CTM_MAPS.md](research/CTM_MAPS.md)). The full vanilla inventory, offhand, chests and HUD all work.
- Runs are about collecting weapons, Enter the Gungeon style, on top of RoR2-style passive-item stacking.
- **Guns are built on Iron's Arms 'n Artifice.** It is a required dependency. Every gun in a
  run is one we pre-built on its gun and modifier systems. Players never mod guns themselves (§2.2,
  decided 2026-11-30).
- **Spells are our own** and come as items. There is no spell button: you switch to a wand, staff, tome
  or scroll in the hotbar.
- We do **not** use Iron's Spells 'n Spellbooks.
- Background: [research/IRONS_MODS.md](research/IRONS_MODS.md).

Everything you fight with, and every tool, is an **item**. Switch with number keys or the scroll
wheel, the way Minecraft players already do. **We add no keybinds of our own for playing (decided 2026-11-16).** One exception since: yes and no to Claude's offer (HUD_AND_UI §2o).
Movement is vanilla controls plus input combos (§2.5). Weapon cooldowns show as the vanilla item
cooldown sweep on the hotbar.

**Exception: Iron's Arms' own keybinds (decided 2026-11-20).** Iron's Arms registers its own keys,
Reload (R) and the gun modifier screen (G). They belong to that mod, not to us, and that's fine:
every gun we add is registered through its API and uses its reload and its keys. The rule is that
*we* never register a keybind for a run; keys owned by a required dependency are allowed. Since 2026-11-30 the
modifier screen is closed everywhere in a run (§2.2), so the only one players use is Reload.
**Diorama's key for the map (M) is the second exception** (2026-12-27, HUD_AND_UI §3): the user asked for its map, and the key comes with it.
**Ready, in the hub (Y), is a key of our own** (**Decided**, james, 2026-12-28: "just a hotkey in the hub for party members"). It does nothing in a run, so fighting still needs no key of ours.
**The view over the shoulder (V)** is the second (**Decided**, james, 2026-12-28, [CAMERA.md](CAMERA.md) §3). It changes what you see, not what you can do, so fighting still needs none.

| Input | Does |
|---|---|
| LMB | Use the held item: attack, fire, cast |
| RMB | The held item's secondary, if it has one (Blade rising slash, wand alt-cast, Hookshot fire). Otherwise an offhand item works by vanilla rules (shield raises) |
| F | In a run it calls your Subagent's ability (**Decided**, james, 2026-12-30): the off hand is the wool's (§2). It stays Minecraft's own key, so it is no keybind of ours ([SUBAGENTS.md](SUBAGENTS.md) §3) |
| R | Reload the held gun (Iron's Arms binding) |
| Space in air | Double Jump; against a wall, Wall Kick once found (§2.5) |
| Sneak in air / Sprint + jump | Slam / Leap once found (§2.5) |

**Carrying (vanilla rules).**
- In a run you have the vanilla inventory: hotbar, 27 main slots (the pack) and the off hand, which is for a wool only. No armour slots (§2.9). It is
  a fresh run inventory; what you had in the hub is put back afterwards (TECH §4).
- **What an item is decides where it goes** (**Decided**, james, 2026-12-27 and 28: what you use sits in the hotbar only, "and then the inventory is for the ror2 style items and ammo"). Every item has one kind (`items/ItemKind`), and `items/PackRules` is
  the only place with slot rules:

  | Kind | What | Hotbar | Pack |
  |---|---|---|---|
  | Weapon | What you fight with all the time: blades, guns, magic, thrown, summoning | yes | **no** |
  | Consumable | Used up, or refilled by finding more: healing, food, scrolls, grenades, Heart Containers | yes | **no** |
  | Utility | Stays, with charges or a long recharge | yes | **no** |
  | Tool | Opens the way: Hookshot, Tool Use | yes | **no** |
  | Ammo | Bullets | **no** | yes |
  | Passive | Works by being carried: passives, Heart Pieces, gun modifiers | **no** | yes |
  | Other | The hub's cards | yes | yes |
  | Wool | A branch's wool | **no** | **no** |

  **A wool is carried in the off hand and nowhere else, and nothing else goes there** (**Decided**, james, 2026-12-29), so it never needs room in the pack. Whoever takes it gets it there, and only the monument takes it out: the inventory shows no off hand and no click reaches it (`PackRules.isLocked`). F doesn't move it:
  in a run it calls the Subagent. If that hand already holds a wool, the next one goes to a friend's, and with no free hand it waits and shows up when one is placed: what counts is that
  the party took it (`Run.handOver`). The monument takes it from either hand. This ends the offhand shield and Mirror Plate as written below until they get another slot.

  It holds for every way in: picking up, being given, clicking, dragging, shift-click, number keys, F. An item with no slot left stays on the
  ground, and a line says which part is full. A branch's tool waits until there is a slot, and says so too. A pack saved before the rule is put right by itself, and nothing is dropped for it.
- **The pack's 27 slots:** **24 for passives and ammo**, **3 only for ammo** (192 rounds, more goes into the others). **Decided**, james, 2026-12-28: passives
  stay in the pack, and no slot starts closed any more.
  By a count from the loot tables, someone who opens nearly everything carries about 21 different ones after two layers, besides their supplies, so from the third layer on you choose.
  **That is wanted** (**Decided**, james, 2026-12-28: "It's also fine if the inventory fills up"): balance items and loot around a pack that fills.
- **No limit on weapons but the hotbar** (**Decided**, james, 2026-12-28): "they will want to hold consumables and food and utilities and other stuff in there too so they will
  probably have to decide between the weapons vs other stuff anyways". Nine slots and the offhand for all of it, and no spare weapons in the pack. **Claude's call:** bullets stay in the pack, because
  only gun players would lose a slot to them. **Watch in playtests:** whether nine is too tight once somebody carries every kind of supply.
- **Swap Space adds 9 slots** to the pack (**Claude's call**, 2026-12-28, after james asked for "a rare or legendary tier item that adds another row to your pack"). It is a Rare, works once, and isn't offered to someone who has it.
  **It also gives +2% damage for every different item you carry,** itself among them (**Decided**, james, same day), because a row alone does nothing until the pack is full. It is the opposite of Overfitting: one of everything. About +40% by the end of the second layer; the 2% is a first guess.
  The row takes only what works by being carried, and new passives go there first, so everything that looks for weapons, ammo or supplies need not know of it. Without Swap Space it closes: what is in it comes back to the pack as far as there is room,
  and the rest stays, still works and can be taken out. It is one more compartment behind the offhand (`InventoryMixin`, slots 41 to 49), saved with the inventory. **To find passives, loop to `getContainerSize()`, not over `items`.** Numbers: `ItemTuning.PACK_AMMO`, `PackRules.ROW`.
- **Adding an item:** its class implements `ItemKind.Kinded` (`ActionItem` is a weapon unless it says otherwise), and it is given with
  `Inventory.add` or `PackRules.give` (§2.2c), never `setItem`. A game test fails for an item without a kind. `ItemKind.Bound` marks one that can't be thrown away.
- Otherwise organise it however you like. Scrolls stack to 16. Iron's Arms bullets are ordinary stacks in the pack, which is exactly how Iron's Arms reloads.
- Inventory management is part of the vanilla-plus feel. Opening the inventory doesn't pause the
  game, so CTM habits like "sort your hotbar before the next room" apply.

HP is **vanilla 20 (10 hearts)**, shown with vanilla hearts, and grows with heart containers (§2.10).
Every HP figure in this doc is on that scale. Write new ones in HP and think in hearts (2 HP = 1 heart). **Vanilla hunger is on** and food drives natural regen. The Hotfix replaces potions,
there is no armour, and passives do its work (§2.9).

### 2.1 Classes are starting item sets

The player picks a **class**, in the invite lobby or in the hub's class room, and can switch there between runs.
A class is a **starting item set** and nothing more: a weapon, a Hotfix (§2.9),
1 Scroll of Interrupt and 4 Bread (**Decided**, james, 2026-12-27: a bit of food in every kit).
- It is only what is in your inventory when the run starts. It has no stats and no restrictions.
- Everything else can be found by anyone during a run.
- Everyone has Double Jump; the other moves are items found during the run (§2.5).
- Code: `run/kits/StartingSet`, `/killclaude arena blade|revolver|wand` (renamed 2026-11-30).

| Set | Contents | Plays like |
|---|---|---|
| **Blade set** | Blade (M1) | Melee and air combos; rising slash launches enemies |
| **Revolver set** | Blackpowder Revolver, starter build (§2.2), 64 bullets | Mid-range, steady fire |
| **Wand set** | Spark Wand | Juggling cooldowns across several wands |

There was a fourth, the Chakram set. It went with the Chakram (**Decided**, james, 2026-12-28).

The Revolver set comes with one stack of 64 bullets on top of the loaded six (james, 2026-12-30: "only start with one stack of bullets not two"). The starting revolver uses ammo like
any other gun (user call, 2026-12-27; it used to be unlimited). After that the Pacer supplies it ("Ammo" in §2.2).
More sets can be unlocked later through challenges:
- **Shield set:** Flintlock Pistol + Content Filter shield (§2.3);
- **Gauntlets set:** Gauntlets.

### 2.2 Guns (Iron's Arms 'n Artifice)

**The gun is the item (decided 2026-11-30).** Enter the Gungeon style: every gun is a finished thing
with its own behaviour, and you build a run by collecting guns, not by tuning one.

**What we use from Iron's Arms:**
- its gun item, magazine, reload, recoil and animation systems;
- its modifier system, as **our build tool**: we bake modifiers into guns, and players never see the slots;
- its 7 guns, as base frames;
- its ammo HUD and gun crosshair.

**What we add:**
- **gun builds:** an Iron's Arms gun with a fixed modifier set, our name, our lore line and a rarity;
- our own guns, registered through its API (`GunProfile.builder(...)` + `GunItem`), with our art;
- a few modifiers of our own (`GunModifier`), used only inside builds;
- the glue that makes it fit a run.

We ship none of its files. Players install it, and we only reference its registry ids.

**No player modding.**
- The modifier screen is closed everywhere in a run. Pressing G does nothing but show a short
  action-bar message.
- Modifier items never drop and are never sold.
- Why:
  - nobody should be in a GUI during a run;
  - deep slots tie your power to one gun, which fights gun-collecting;
  - pre-built guns let us control tiers exactly.
- **The tier is chosen by hand,** from how much the gun changes a fight (TIERS §2). A Legendary needs a trick no other gun has.
- **How (decided 2026-11-30):** a mixin cancels Iron's Arms' open-menu packet for every gun in a
  combat zone and for our builds everywhere. Builds are baked into the gun's own modifier container,
  the same data the screen writes. Details: [m1b/arsenal.md](m1b/arsenal.md).

**The pool: 40 guns** (**Decided**, james, 2026-12-31: "like 40 guns total at most 45"). 19 have a model of ours, among them all five Legendaries: Edge Case, Long Context, 404, Ship It and Uplink. The other 21 are
one of Iron's Arms' seven frames with one to three locked modifiers, the everyday finds, and each frame is in at least one. **Rarity shows** (**Decided**, james: low tiers grounded, Legendaries with showstopping effects;
the steps are Claude's call, [m1b/gun_rework.md](m1b/gun_rework.md) §3). The list is in [m1b/arsenal.md](m1b/arsenal.md) §2. Beside them: the forty melee weapons (§2.3), Cherry Picks, Throw Exception, the magic pool, the grenades and the scrolls.

**Base frames** (Iron's Arms' seven guns; the plain versions are the low tiers. Rarities are our
first guess, tune in playtest):

| Gun | Rarity | Notes |
|---|---|---|
| Blackpowder Revolver | Starter / Common | 6-round revolver, Revolver set |
| Flintlock Pistol | Common | 1 shot, big hit, slow reload |
| Six Shooter | Common | Fast 6-round revolver |
| Blunderbuss | Uncommon | Shotgun spread, 2 shots |
| Musket | Uncommon | 1 shot, long range |
| Arquebus | Rare | 4 shots; the most modifier slots, so the frame for our biggest builds |
| Clockwork Rifle | Rare | The only AUTO gun, 10 rounds |

**Example builds** (modifier names as in [m1b/guns.md](m1b/guns.md)):

| Build | Frame | Baked modifiers | Rarity | Reads as |
|---|---|---|---|---|
| **Live Wire** | Blackpowder Revolver | Voltaic Core + Hair Trigger | Uncommon | Fast revolver whose shots chain |
| **Deep Copy** | Musket | Steel Core + Lead Core | Uncommon | One slow shot through a whole line |
| **Air Gapped** | Six Shooter | Wind Chamber + Gun Oil | Uncommon | Accurate in the air, quick reload |

Builds use Iron's Arms' own gun models, which is allowed: it is their item, with their art, under
our name and lore. Only guns we register ourselves need our own art.

**Our guns on their API** (AI-themed, our art).
- Iron's Arms only has **SEMI** and **AUTO** fire modes. Charge, beam and burst guns are not possible
  on it yet, so those stay our own weapon items on the M1 kit code (marked *own code*) until we know
  whether Iron's Arms can be extended.

| Gun | Rarity | Base | Behaviour |
|---|---|---|---|
| **Token Stream** | Common | Iron's Arms AUTO | SMG. Weak, fast, wide spread. First gun to prove the API. **Built 2026-12-25**, model redone 2026-12-27 |
| **Hot Take** | Common | Iron's Arms SEMI | A toaster that fires toast (`hello_world`). On a stand-in model since 2026-12-31 |
| **Rubber Duck Launcher** | Common | Iron's Arms SEMI | Bouncing ducks that burst after 2 bounces. **Built 2026-12-28** |
| **Pop-Up Blocker** | Uncommon | Iron's Arms AUTO | Windows that stick to an enemy; the fifth closes them all with a bang. **Built 2026-12-28** |
| **Cold Start** | Uncommon | Iron's Arms SEMI | Frost rounds. First shot after a reload freezes |
| **Kernel Panic** | Rare | Iron's Arms SEMI | A shell that goes off twice, the second blast wider and stronger. **Built 2026-12-29** (arsenal §2e) |
| **Stochastic Parrot** | Rare | Iron's Arms AUTO | Each shot copies a random other gun you carry |
| **Prompt Injector** | Rare | Iron's Arms SEMI | Dart. The tagged enemy fights for you for 4 s (not Guardians) |
| **404** | Legendary | Iron's Arms SEMI | Bullets vanish, then reappear right behind the nearest enemy. **Built 2026-12-28** |
| **Long Context** | Legendary | Musket build | One huge shot through everything in line, stronger for each enemy. **Built 2026-12-27** |
| **Beam Search** | Rare | Iron's Arms AUTO | Beam that forks to 3 enemies near the one it hits. **Built 2026-12-29** as a Rare (arsenal §2e) |
| **Ship It** | Legendary | Iron's Arms SEMI | Rocket with a huge blast, then 4 homing hotfixes. **Built 2026-12-29** |
| **Uplink** | Legendary | Iron's Arms AUTO | Marks a spot; a pillar of light comes down and follows the aim. **Built 2026-12-29** |

**Guns and passives.** A gun is fixed: what it does is decided when it drops. Passive items are the
whole-run build and apply to every gun you pick up. So swapping guns never costs you your build,
and the build-craft is which guns suit the passives you have.

**Fitting it into a run** (the M1b integration spike; Iron's Arms behaviour checked in its 1.21.1 source):
- **Damage.**
  - Iron's Arms bullets call vanilla `hurt()` with damage type `irons_artifice:bullet`, which our
    combat-zone rule would cancel today.
  - The fix: in a combat zone, convert each bullet hit into a `DamageEvent` (attacker = shooter,
    direct = bullet, kind RANGED, amount = their damage).
  - That way stats, crits, triggers, hit-stop and damage numbers all apply to guns.
- **Ammo.**
  - The magazine lives on the gun stack. Reloads pull from a shared pool of Iron's Arms bullet items
    in the player inventory.
  - Ammo pickups drop from enemies, and shops sell refills.
  - Bullets are ordinary inventory stacks (full vanilla inventory).
  - **No gun has unlimited ammo (user call, 2026-12-27).** The starting revolver reloads and runs dry like
    the rest. Players start with plenty and the Pacer keeps them fed, by need (AI_DIRECTOR §2).
  - Iron's Arms has an **in-air accuracy penalty** (`IN_AIR_PENALTY`). That matters with Double Jump:
    shooting mid-jump is less accurate. Kept for now, and the Wind Chamber modifier halves it. Watch
    it in the playtest.
- **Modifier side effects** (blackpowder explosions, voltaic chains, soulfire) are converted into the
  pipeline like bullets. Poison clouds don't work in zones until our own statuses exist. Details:
  [m1b/guns.md](m1b/guns.md).
- **Passive items → guns.**
  - Iron's Arms registers 22 gun attributes (`irons_artifice:damage`, `spread`, `piercing`,
    `seeking`, …).
  - Our passives add attribute modifiers to these where one exists. Otherwise they hook
    `ComposeShotEvent`, `GunShootEvent` or `BulletImpactEvent`.
- **Aim.** Iron's Arms trusts the client's fire direction. We clamp it to the server-side look in
  combat zones.
- **Readability.** Iron's Arms bullets are fast streaks. Enemy projectiles are slow, glowing orbs
  in the colour language, so they read differently. Our own guns have colours of their own, with teal as an accent (Claude's call, 2026-12-31).

### 2.2a Versions and the weapon shrine

**Decided** (james, 2026-12-28): weapons from later layers are stronger, you can upgrade a favourite, and the shrine that used to reroll guns is where that happens.

**Versions.** A weapon found on layer 2 is v2, on layer 4 v4. Each version adds 25% of the first one's damage, which is what a layer adds to enemy health, so a weapon you never touch
falls behind, by about a fifth a layer, and a plain new one can beat your fancy old one (**Decided**, james, 2026-12-29: early weapons should need their updates to keep up. The table is in [TIERS](TIERS.md) §2a). The version is part of its name, and its tooltip says what it adds. The first has no mark. Starting weapons have versions too.

**The weapon shrine.** One per layer, in its main area (ROOMS §2a): a big mystery box with a hammer on one side and three reels on the other (the models: CHESTS §5a). You use one with the weapon in your hand, and a card over it, readable from ten blocks, says what
you would get and what it **costs**: in gold, red with what you have if you can't pay, and there before you hold anything it takes (james after b6, 2026-12-29: "it should be clear how much the cost is"). The gamble's card also says what the next try will cost. There is no menu.
The combat and the mountain shrine say "Free" under their names.

| | Update | Gamble |
|---|---|---|
| What you get | The same weapon at this layer's version, for certain | A random weapon of the same tier, or one tier higher, at this layer's version. Higher 25, 30 and 35% of the time by layer; from Rare to Legendary 2, 5 and 10% ([TIERS](TIERS.md) §3b) |
| Price on layer 1's scale | 20 Tokens for each version it goes up | 15, 25, 35 Tokens for your first three on that layer. Then 100, 300, 900 |
| Takes | Any weapon, starting ones too | Guns, melee weapons and magic. No starting weapon |

- Prices rise by half on each further layer, like all others, and are per player.
- **Three gambles a layer each, then it is too dear to go on** (**Decided**, james, 2026-12-29: "limited to like three or four tries per person max and then become super cost prohibitive"). The fourth costs half of what a branch pays, the fifth more than a layer does
  (`Economy.REROLL_FAIR`, `REROLL_STEEP`, `REROLL_STEEPER`). Three and not four because every layer has a shrine: that is up to twelve in a run.
- The gamble is a show for everyone near: the lid slams back, your weapon rises out of the box, others flicker past slower and slower, and light in the tier's colour gives it away just before it lands. About 4 seconds. The update
  is four blows of a hammer on your weapon.
- Someone who gambles a melee weapon or magic and gets a gun gets bullets with it.
- The numbers, what each machine takes and the show are **Claude's call**, awaiting playtest. An older idea, a dud on the hijacked layer (a Rubber Duck, Tokens refunded), is not built.

Code: `combat/loot` (`WeaponVersions`, `WeaponShrine`). Odds and details: [m1b/arsenal.md](m1b/arsenal.md) §12.

### 2.2b The Copy Press

**Decided** (james, 2026-12-28): one per layer shows an item, and you swap passives of the same tier for copies of it, like Risk of Rain 2's 3D printer. It is how you steer towards a build (§3a).
**Built into every world** (james, 2026-12-30), and on the playground's board COPY PRESS. Its players' name is **Copy Press**, not the other game's word (**Claude's call**). No person has used one in a run.

The rest is **Claude's call**, awaiting playtest:
- **One for one, no Tokens, as often as you like.** What you lose is variety, and that is price enough.
- **It shows the same item to everyone:** Common 60%, Uncommon 30%, Rare 10%. Only passives the run can give (`ItemPool`); no Legendary, no move, no Swap Space.
- **It takes any other passive of that tier.** They can't be held, so it picks one and asks: click to see what it wants, click again to give it, sneak and click for another of yours.
  It starts with what you have fewest of and names moves last. After ten seconds it asks anew.
- Only the use button counts, whatever is in your hand, so a swing in a fight beside it gives nothing away.

With no slot for a new kind of item it asks what that should replace (§2.2c), on top of the one it takes.

**Where it stands** (**Claude's call**): in the main area, one spot per world, not moved by the seed. An empty building where there is one, else a few blocks of floor, two posts with a light and a sign. The maps mark it.

| World | Where |
|---|---|
| The Terraces | Outdoors, beside the way up from the gate, past the arch |
| The Sandbox | Outdoors, by the row of four castles |
| The Frontier | The print shop on Main Street, once the telegraph office's empty front |
| Cold Storage | A red harbor house right of the road up from where you arrive, the one with its door open |
| The Fine Print | Outdoors, beside the way up the fold |

The level says where (`Site.copyPress`), and `LevelChecks` keeps a 3 by 3 by 3 free there with a row of floor in front. The run places it and rolls the item (`SiteLoot`), the save keeps the item, and the run's end takes it away again.

Code: `items/trade`.

### 2.2c Items are personal, and a full pack swaps

**Decided** (james, 2026-12-28): items that work by being carried "are only recieved by those who opened the chest and can only be destroyed to make room for another item instead". No trading, no giving to a friend.
Weapons, food, scrolls, grenades, tools and ammo are not meant: they can be thrown down and shared as in Minecraft.

- **It is about everything of the kind Passive** (§2), so Heart Pieces too (**Claude's call**).
- **Thrown out, an item comes straight back,** and a line says why. If it has to lie on the ground, because the pack is full, only its owner can pick it up (`PackRules.give`).
- **Destroying** always takes the whole stack. In the inventory it takes two clicks (HUD_AND_UI §2g). Swap Space can't go while something is in its row.
- **With no room the swap window opens** (HUD_AND_UI §2k): the new thing beside your own, and one click on one of yours replaces it. The game goes on meanwhile, so it has to be quick (**Decided**, james: "optimize this", because of the timer).
- **What goes:** for an item one of your items, which is destroyed. For a weapon or anything else used from the hand (**Claude's call**), something from the hotbar, which only falls to the ground. Never a tool or the Hotfix.
- **Nothing happens before the click.** The new thing waits in the chest, on the shelf or on the ground, and nothing is paid. Walk away, close the window, or lose the chest, and all is as before.

| Where | With no room |
|---|---|
| Chest | A click on one thing asks for that. Holding for everything takes what fits, then asks for each item and weapon that is left |
| Shop, the locals' shop | Asks before it takes the Tokens, and shows the price |
| Copy Press | Asks, and still takes the one it wanted |
| On the ground: what the last fight or the director gave you | Look at it and click |
| Weapon shrine | Never needs room: it takes the weapon in your hand and gives one back |

Code: `items/swap/Swaps`. Whoever hands something out calls `Swaps.needed`, then `Swaps.offer` with what still has to be true and what hands it over. What can't ask uses `PackRules.give`, never `placeItemBackInInventory`, which would drop it for anyone.

### 2.3 Other weapons (our own)

**Weapons are classes, and each class gets many weapons (user call, 2026-11-30).** The classes are
guns, blades (melee), utility (grenades, scrolls, shields) and summoner
(bows were cut, §2.3a, and so were the Chakram and Force Push: **Decided**, james, 2026-12-28).
What exists today is the *base* weapon of each class. Later passes add many more, unique weapons and
tiers within each class (e.g. Blade variants, gun lines). How hard each tier hits, for melee and for ranged weapons, is in [TIERS](TIERS.md) §2a:
the three starting weapons are Common, and the revolver and the wand do 70% of the Blade's damage for being used from afar.

**There are forty melee weapons** in seven families (swords, heavy, spears, polearms, daggers, fists, whips): 12 Common, 11 Uncommon, 10 Rare, 7 Legendary. A higher tier is a grander one of its family ([m1b/arsenal.md](m1b/arsenal.md) §4f); a Legendary's RMB is a great move, seen across an arena (arsenal §4e). All but the Blade and Reply All go through a chain of hits that is data, and have a special on RMB (arsenal §4c).
The whole table is in [m1b/melee-kit.md](m1b/melee-kit.md). Below are the fourteen older ones; the twenty-six in files of their own are described in `m1b/melee/` (links in arsenal §4c).

| Weapon | Kind | Notes |
|---|---|---|
| **Blade** | Melee | M1 Blade: 3-hit combo, the third a spin that leaps where you are moving (not at all if you stand still), rising slash. Blade set |
| **Pointer** | Melee | Common, built 2026-12-28. A spear: four long thrusts at everyone in line. RMB: a charge |
| **Tab and Shift** | Melee | Uncommon, built 2026-12-28. Two curved swords: four quick cuts that carry you ahead. RMB: a spin you steer |
| **Legacy Code** | Melee | Rare, built 2026-12-28, reworked 2026-12-31. A slab of stone whose blows bleed. RMB: a leap that breaks the ground, then two rings of old stone |
| **Reply All** | Melee | Legendary, built 2026-12-28. A glaive that sends every enemy shot it meets back to its sender, with a copy to everyone around. RMB: all the way round; kept down, it keeps every shot that comes near and sends them all back at once (arsenal §4b) |
| **Git Pull** | Melee | Common, built 2026-12-28. A halberd with wide sweeps. RMB: a hook that brings light ones to you, and you to heavy ones |
| **Ban Hammer** | Melee | Rare, built 2026-12-28, reworked 2026-12-31. Two heavy blows, the second marks. RMB: a giant gavel falls on a far one; light ones fly, and a wall hurts them |
| **Zero Latency** | Melee | Legendary, built 2026-12-28, its magic reworked 2026-12-31. A katana, and a ghost blade that finishes every cut. RMB: sheathe it, wait for the glint, and time stops around you. LMB then dashes through the frozen, and every cut left hanging goes off at once. Right at the glint it lasts longer and ends in a slash across the arena (arsenal §4e) |
| **Singularity** | Melee | Legendary, built 2026-12-29. A sword as long as two people. RMB: a dark star drags everyone within 14 blocks to your feet, and the blade falls on them |
| **Hard Fork** | Melee | Legendary, built 2026-12-29. A great trident. RMB: thrown at the sky, it lands as big as a tower where you look, and the ground splits in two, then in four |
| **Backslash** | Melee | Common, built 2026-12-29. A sabre: three quick cuts. RMB: a wide cut and a leap back |
| **Brute Force** | Melee | Common, built 2026-12-29. A club: two slow blows. RMB held: a blow that grows from 40 to 100 |
| **Ping** | Melee | Uncommon, built 2026-12-29. A rapier: fast thin thrusts. RMB: to a far enemy, one hit, and back |
| **Force Quit** | Melee | Uncommon, built 2026-12-29. A great axe. RMB: triple to whoever has 35% health or less, and ready again after a kill |
| **Cherry Picks** | Thrown | Common, built 2026-12-28. Small picks that stay where they hit. RMB: all of them back through whoever stands in between (arsenal §4d) |
| **Throw Exception** | Thrown | Uncommon, built 2026-12-28. A javelin, through a whole row when aimed. RMB: a leap back and three in a fan |
| **Hard Reset / Rate Limiter / Zip Bomb** | Grenades | One to kill a crowd, one to hold it, one to pack it together: a bouncy frag, a stasis charge that slows enemies and freezes their projectiles, and one that drags light enemies in and bursts (arsenal §4) |
| **Gauntlets** | Melee | Planned: fast punches; RMB parry reflects purple, staggers on a perfect time. The four fist weapons that exist have no parry |

Melee weapons are found in runs like guns. They never use ammo.

**Offhand shield: Content Filter** (Rare, and part of the unlockable Shield set).
- An offhand item. Hold RMB to raise it (vanilla shield rule: it only works when the main-hand item
  has no RMB action of its own). So it pairs with most guns and scrolls, but not with the
  Blade. That trade-off is part of the build.
- Blocks enemy projectiles from the front. Each block drains its charge bar (the item bar); it refills
  over time and breaks for 5 s at zero.
- A block that lands within 0.3 s of raising is a **parry**: purple projectiles are reflected back at
  their shooter (rule 3), and any other projectile is deleted without draining charge.
- Rarer variants: *Moderation Layer* (wider arc), *Refusal* (parries also stagger), all Rare+.
- The Gauntlets keep their own melee parry. The Mirror Plate tool still handles beam routing and
  puzzle reflection.

### 2.3a Bows

There are none (**Decided**, james, 2026-11-30): melee, guns, spells and summoner cover the roster.

### 2.3b The summoner line and companions (decided 2026-11-30, first pieces built)

Melee, guns and spells cover three of Terraria's four classes. The fourth, **summoner**, is the next
weapon class. It is also how companions come in.
- **Summon items** (a staff, a whistle, a bell, ...) add a companion that follows you and fights on its
  own. **Whips** are the summoner's hand weapon: a reach strike that tags an enemy so your companions
  focus it.
- **Companions are items' doing, never permanent pets:** at least one item in the pool grants a
  companion. Ideas:
  - a wolf (user call, 2026-11-30: the first summon item summons a wolf, for now);
  - **Little Claude**: a small floating monitor-headed helper that zaps what you hit;
  - the Rubber Duck that taunts (already a passive, §3).
- **Rules (first guess):**
  - a cap of 2 companions per player;
  - their hits go through the pipeline with you as the attacker, so passives and procs apply
    (the **Minions** theme in §3);
  - they can be hurt and knocked out, and come back on room clear;
  - they exist only inside a run and are removed on every exit route, like the rest of run state.
- **Built (2026-11-30, [m1b/arsenal.md](m1b/arsenal.md) §4 Summoner):** the Wolf Whistle (summons a
  wolf, cap 2) and the Tagging Whip (tagged enemy: companions switch to it, +30% damage). The wolf is
  a vanilla-wolf subclass with our AI, not a GeckoLib model. Knock-out and come-back-on-room-clear wait
  for rooms; today a dead wolf is just gone until you whistle again.

### 2.4 Spells (items, no spell button)

Our own magic, with **no mana** (**Decided**, james, 2026-12-27). A spell should look like the biggest thing in the room.
Few spells, a lot of work in each. Numbers and how effects are drawn: [MAGIC.md](MAGIC.md).

**Three styles you feel apart** (**Decided**, james, 2026-12-31; how each moves is Claude's call). A **wand** flicks from one hand at full speed. A **staff** takes both: two casts and a finisher, or a held charge, and its big spell winds up for half a second. A **tome** floats open beside you while your other hand directs it.

To cast, you switch to a spell item and press a button:

| Kind | Buttons | Recharge | Role |
|---|---|---|---|
| **Wand**, **staff**, **tome** | LMB: the basic attack, unlimited. RMB: the **big spell** ([MAGIC_BRIEFS](MAGIC_BRIEFS.md) §2) | The big spell comes back by itself, also while you hold something else. The item bar shows it | Your main weapon if you build around spells. Carry two and juggle the big spells |
| **Scroll** | LMB | Single use, stacks to 16 | Cheap panic buttons |

| Spell item | Kind | School | What it does |
|---|---|---|---|
| **Spark Wand** | Wand | Shock | Seeking sparks. Big spell: **Thunderstrike**, lightning where you aim that jumps on through the crowd. Wand set |
| **Ember Staff** | Staff | Ignite | Two fireballs and a great one; they burst and burn. Big spell: **Meteor** |
| **Frost Wand** | Wand | Frost | A fan of ice that slows. Big spell: **Ice Wave**, crystals along the floor that freeze what they hit |
| **Book of Garbage Collection** | Tome | Void | Motes that drift in on enemies. Big spell: a black hole that drags them together, swallows their shots, then bursts |
| **Book of Full Attention** | Tome | None | A thin ray while held. Big spell: a huge beam that follows your look for three seconds |
| **Heavy Load** | Staff | Earth | Rocks out of the floor. Big spell: a whole piece of the ground, thrown |
| **Dark Mode** | Tome | Night | Splinters that find their target. Big spell: a dark moon that swallows shots and bursts |
| **Callback** | Wand | Light | A ring that flies out and comes back through everyone. Big spell: three big rings |
| **Bubble Sort** | Tome | Water | Slow bubbles that burst on what they touch. Big spell: a huge bubble that carries light enemies off and bursts |
| **Extended Thinking** | Staff | Light | Hold to draw an arrow, stronger the longer. Big spell: three whole arrows at once |
| **Spin Lock** | Staff | Wind | Blades of wind that shove. Big spell: a whirlwind that takes light enemies round with it |
| **Floating Point** | Staff | Weight | Balls that throw enemies into the air. Big spell: everyone in a circle floats up and is thrown at the floor |
| **Overclock** | Tome | Fire | A stream of fire. Big spell: rings of fire pillars round you |
| **Cutting Edge** | Staff | Light | Crescents through everyone. Big spell: a sword of light ten blocks long, swung across the room |
| **Scroll of Interrupt** | Scroll | None | Our "blank", §2.6 |
| **Scrolls of Undo, Firewall, Meteor Shower** | Scroll | | Back three seconds; a wall against shots; ten meteors ([MAGIC.md](MAGIC.md) §2) |

They are meant to be combined: a black hole gathers a crowd for a Meteor, an Ice Wave holds it still for a gun.

**Later:** 24 more ([MAGIC_BRIEFS](MAGIC_BRIEFS.md) §4).

You never swap items to dodge: jumps, Slam, Wall Kick and Leap are input combos that work whatever is in your hand (§2.5). The Glider is
something to hold, because that is traversal or a panic button.

### 2.5 Movement: input combos and movement items

**Decided** (james, 2026-12-27, after playtest four): movement comes from **passive items,** as in Risk of Rain 2, not from one unlock per layer. Everyone always has **Double Jump**. Slam, Wall Kick and Leap are items you
find, buy and choose like any other. No movement key. **Built,** awaiting playtest.

| Move | Input | Effect | How you get it |
|---|---|---|---|
| **Double Jump** | Space in the air | Second jump that turns you to where the keys point, with a small push | Always |
| **Slam** | Press sneak in the air, at least 2 blocks up | Fast drop; the shockwave scales with fall height. Breaks cracked floors. Jump as you land and you shoot off | **Drop Table** |
| **Wall Kick** | Space in the air while touching a wall | Kick off away from the wall, brief slow-fall. Keeps your speed along the wall and gives the double jump back | **Bounce Buffer** |
| **Leap** | Jump while sprinting, on the ground | Forward lunge that you can steer; damages on landing. Clears long gaps | **Skip Connection** |
| **Glide** | Hold the **Glider** item (main or offhand), hold Space while falling | Slow fall, steerable; you can still fire one-handed weapons | Item (Uncommon loot) |

**What james agreed to:**
- **What it gives:** every run moves differently, a movement item competes with damage when you choose, copies can stack, friends split roles, and chests hold more to be excited about.
- **Every main path works with basic movement.** Movement items open shortcuts, secrets and faster routes.
- **A branch built round one move lends it at the door,** and you hand it back when you leave, as with a tool (§2.7).

**Claude's call:**
- **An item belongs to one player.** Whoever has none still gets everywhere that matters, and a friend with one can fetch what is behind a secret.
- **More copies never reach further.** They make a move stronger, quicker to use again or add something to it. If two Leaps went further than one, no gap in any level would hold.
- **Anyone may have any move from the first chest on.** So a branch or a puzzle must hold against all of them, on layer 1 too: a door or a ceiling, not a wide gap.
- Lent and owned are kept apart: a lent move never counts as a copy, and leaving, dying or quitting takes back only the lent one.
- **All three are Uncommon passives** (TIERS §2: something new happens when you do a certain thing), so chests, the shop and the last fight have them like any other.
- **The big chest** is a choice of one from three, for each player: a movement item they don't have yet, a Rare or Legendary weapon, or a Rare or Legendary passive. So everyone is offered a move after the first
  wool, and nobody has to take it. Someone who has all three gets a second Rare passive to choose from.

| Item | What more copies do |
|---|---|
| **Drop Table** | The shockwave hits as hard again for each. Its size stays |
| **Bounce Buffer** | After a kick you hit 15% harder for 3 seconds, and 15% more for each copy. The kick stays |
| **Skip Connection** | The landing hits as hard again for each, and the next Leap is ready sooner: 1.5 s, then 1.15 s, never under 0.75 s. The distance stays |

**Lending.** `site.lend(Move.LEAP)` in a branch of its own, `site.lend("<branch>", Move.LEAP)` for one built into the main area. Everyone inside has the move, with a title that says so and names its input, and hands it
back on the way out. It is looked up again every tick from where a player is, so there is no way out that keeps it. **No branch lends one yet:** the first one built round a move will.

**The Glider** is ordinary loot. It's never required, and no secret counts on it. The Scroll of Blink is gone: with a double jump it crossed gaps nobody should cross.

Leap is **sprint + jump** (user call 2026-11-30, replacing sneak + jump, which misfired for players
who sneak to a ledge and then jump). Once you have Leap, every sprint jump off cooldown is a Leap;
during the cooldown a sprint jump is the vanilla one. Playtested 2026-11-30: feels great, and losing
plain sprint-jumping didn't get in the way. Keep it.

**In code.** Client-predicted like
Double Jump (`combat/weapon/client/MoveClient`); the server checks ownership and deals the landing
damage (`combat/weapon/MoveServer`). Numbers are in `Move.Tuning` and are first guesses.
- **Wall Kick:** a wall within 0.3 blocks of your side. Kicks up and away, with a slow fall for
  8 ticks. Not the same wall face twice in a row until you land, so a two-wall shaft is climbable
  by alternating sides but one wall is not. It takes the jump press, so it never also spends the air jump,
  and it refills it. Speed along the wall is kept, up to 0.5.
- **Slam:** a fresh sneak press, 2+ blocks above the floor. Drops at 1.6 blocks/tick. Shockwave
  damage 10 + 2 per block fallen, radius 2 + 0.25 per block, both capped at 12 blocks of fall. Jump within 6 ticks of
  landing and the height becomes speed: 0.35 + 0.03 per block, at most 0.65. The shockwave comes either way.
- **Leap:** a ground jump while sprinting becomes a lunge in the look direction. For 20 ticks it holds most of its
  speed and bends to the keys; holding back brakes. **1.5 s cooldown**
  (a design call, so Leap can't be chained into flight across the floor). Landing shockwave of 15
  damage in a 2-block radius.
- The first time you hold one of the items, a title names the move and its input.
- Moves are gone when the run ends, as every item is. They survive a death inside it, and leaving and going on with the run.

**Double Jump, and Tail Call** (**Decided**, james, 2026-12-27: "Split it"). The bhop of playtest two was good but made the other moves pointless. So everyone keeps a double jump
that turns your speed with a small push, and keeping speed through landings is a Rare passive, **Tail Call**. Numbers in blocks a tick (`combat/Momentum`), awaiting playtest:

| | Everyone | One Tail Call | More copies |
|---|---|---|---|
| A double jump adds up to | 0.12 | 0.22 | 0.22 |
| but never past | 0.5 | 0.65 | 0.667, 0.675 and so on, never 0.7 (TIERS §5) |
| Jump within 3 ticks of a fast landing | An ordinary jump | Keeps the landing speed, up to 0.9. Holding Space does it too | The same |

- **A double jump turns all your speed** to where the keys point. Turning back the way you came keeps half. The height is 2 blocks, whatever you carry.
- **For 20 ticks after it the speed holds up** while you hold a direction, and the keys bend the flight 5° a tick at no cost. Holding back brakes.
- **A press just before the ground waits for the ground** (2 ticks, or 4 with no double jump left), so a slightly early tap doesn't waste the double jump.
- **Water is like ground** (after playtest four): being in it gives the double jump back, and a press at the surface jumps off it, high enough for a bank one block up, with the double jump still to come. Half a block or more under, Space swims up as always.
- **With the Hookshot:** its own glide decides for 24 ticks after letting go. A double jump keeps the rope's speed and turns it, never raises it. Running on into hops needs a Tail Call.
- The view widens a little with speed, and the jump sounds higher the faster you go.

| Measured with a robot, centre to centre | Blocks |
|---|---|
| Sprint, jump, double jump | 9 |
| The same, chained without a Tail Call | 10.6 |
| The same with one Tail Call: first jump, then chained | 10, then 13.4 to 14.5 |
| Leap | 13.5 |
| Leap and a double jump | 20 |

**For levels:** what everyone can do is still two up and a gap of four. A gap nobody should jump is **17 wide or 3 up**, whatever they carry, and only Leap clears it.
64 Skip Connections go exactly as far as one (robot, to the tenth of a block). And no wool may be reached through open air without going through a door that starts shut: `LevelGameTests.noMoveSkipsAWing` checks every level.

### 2.6 Interrupt (our "blank", a scroll)

The **Scroll of Interrupt** is a consumable panic button. It deletes every enemy projectile in the
room (all colours) and pushes nearby enemies back. It deals no damage.
- It is an ordinary scroll, used by switching to it like any item. Minecraft players already swap
  items under pressure, so there's no dedicated key.
- All starting items include 1. Claude hands each player 1 more at the start of every layer ("in case you
  need a break"). Shops sell more, and they are an uncommon chest roll.
- It is why "no dodge roll" (rule 6) can stay true while patterns get denser.
- An Interrupt also resets timed puzzle hazards.

### 2.7 Tools (each belongs to its branch)

Tools are **items** (decided 2026-11-16). A tool is found in the first room of its branch
(ROOMS §2b), and every player gets their own copy. You hold it in the hotbar or offhand and use it with LMB/RMB like anything else.
Tool items can't be dropped or traded and are restored if lost, so a tool-gated room can never
soft-lock.

**A tool stays in its branch** (**Decided**, james, 2026-12-27: "all tools stay in their branches this also gives us more liberty in designing our
tools"). You hand it back on the way out and get it again if you go back in. Nothing outside the branch may ask for it or have a spot built for it.
What a run keeps is its moves (§2.5): those open the secrets of the main areas (ROOMS §2a).

- **So a tool may be as strong or as odd as its branch likes.** It has to be fun for four rooms and a boss, and it can't break anything else. The table below
  is a list of ideas, not a set to complete. A small one is as welcome: a snow shovel that digs the floor out from under enemies, say.
- **Two branches may share a tool,** but each teaches it from the start. No branch may count on another one having been played.

**How it is built** (in since 0.2.0-b6). A branch says `site.lendTool(Tool.HOOKSHOT, "hook")`, with the fact its stand marks, and the run looks up every tick which tool the
place a player is in lends (`ToolServer.lend`), so no way out can be missed: the exit, walking out, a ghost brought out, the finale, a disconnect. Going back in gives it
again. The Hookshot branches, The Toy Chest and Last Call do so. A robot handed the Hookshot back in Line of Sight and Garbage Collection on 2026-12-27; Tool Use has only been
through the game tests.

| Where | What changes |
|---|---|
| `items/tool/ToolServer` | A tool is owned for a place, not for the run. Each player hands it back on leaving, whatever the way: the exit, a ghost brought out, the finale starting, a disconnect. Let go of the rope first. Coming back in grants it again, if its stand was used |
| `LineOfSight.take`, `StargazerArena` | They grant for the branch. A short line on the way out says that it stays here |
| The finale | The Line of Sight round may not need a Hookshot in your hand. Default: you run behind The Tutorial and pull its handle by hand (BOSSES has the fight) |
| Other bosses' arenas | No hook points as a faster way up |
| Later branches | No room that combines two branches' tools, and no filter on which tools the party has (ROOMS §3) |
| *Second Opinion* ("Your tool is used twice"), Legendary passive | Works only inside some branches now, too little for a Legendary. Needs a new effect before it is built |
| `LevelChecks`, game tests, robot | One test per way out: no tool outside its branch. The robot expects no Hookshot in the finale |

| Tool (item) | How you use it | Combat use | Puzzle use |
|---|---|---|---|
| **Hookshot** (built, [m2b/items.md](m2b/items.md)) | Hold RMB: it fires, bites an anchor, enemy or physics body, and pulls until you let go. Holding it also catches the next target you sweep over, and letting go at speed throws you on. A creature that answers to the hook, such as the Stargazer, decides for itself: it slips off, reels you in, or holds (BOSSES §3). A thing the line brings and keeps, The Heist's mail sack (`HookCargo`), is thrown by the next press of either button and put down when you hold something else | Pull yourself to enemies, rip shields off | Anchor points, pulling levers and blocks |
| **Mirror Plate** | Offhand; raise like a shield | Reflect purple projectiles and beams | Light-beam routing |
| **Charge Cell** | Stackable; RMB throws, or place in a socket | Thrown bomb, stuns | Powers sockets, breaks cracked walls |
| **Phase Lens** | Hold RMB to look through it, like a spyglass | Reveals Hallucinations and weak points | Shows hidden platforms and writing |
| **Weight Cube** | RMB places, RMB again picks up. Once placed it's a Sable physics body: it can be pushed, knocked off ledges, and thrown with Tool Use | Cover that blocks shots | Pressure plates, stepping stones, seesaw weight |
| **Tool Use** (physics tool, new 2026-11-20) | Hold RMB to grab a loose physics object (*call*), LMB to launch it (*return*). LMB with nothing held is a short shove | Throw crates and barrels at enemies, hold a crate as a moving shield, shove light enemies off ledges | Stack, carry, balance, counterweight, knock things down (ROOMS §5a) |
| **Build Kit** | Refactor Pick + carried blocks | None: puzzle-only tool | Break marked blocks, carry them, build a route (ROOMS §5, Construction) |

**Build Kit.**
- A pickaxe (*Refactor Pick*) that can only break blocks tagged `killclaude:buildable`.
- The blocks it breaks go into your inventory as normal stacks. You can place them only on surfaces
  tagged `killclaude:build_surface`.
- It uses the vanilla adventure-mode components `can_break` / `can_place_on`.
- Building is otherwise disabled in runs: the run dimension is adventure mode.
- **No blocks as cover.** Build surfaces exist only in Construction rooms, never in combat rooms or
  Guardian arenas, so stored blocks can't be placed during a fight.

### 2.7a Tool Use and physics objects (decided 2026-11-20)

Our take on the physics-manipulator tool from classic physics shooters. It's built on Sable
(TECH §1, [research/SABLE.md](research/SABLE.md)) and is the tool behind the **physics route**:
it is meant for a Tool Use branch that isn't built yet (ROOMS §5a).

**Grab (*call*): hold RMB.**
- Range is 8 blocks. It only grabs bodies tagged `killclaude:grabbable`: crates, barrels, Weight
  Cubes, debris, room props.
- Never platforms, never fixed or kinematic parts, never players or enemies. One exception: an enemy that sits in the ground to be pulled out
  (`GrabTarget`, the Stub, ENEMIES §4). A grab on it pulls it out and holds nothing.
- The held object floats 2.5 blocks in front of you, pulled there by a spring force rather than
  teleported. It still collides, so it can't pass through walls and can be knocked out of your grip. Carried
  low against a step of one block it goes up over it by itself (`PhysicsTuning.HOLD_STEP`).
- Mass limit: up to 1.0 cube-mass lifts freely, up to 3.0 drags along the floor, anything heavier
  won't move.
- Two players grabbing the same object add their pull. Heavy co-op lifts are possible, and a solo
  route always exists (ROOMS §4 rule 6).
- Holding is the vanilla "use item" duration. Nothing new needs to be networked; the hold point is
  computed on the server.

**Launch (*return*): LMB while holding.**
- One impulse, with a 0.6 s cooldown shown on the hotbar as the vanilla item cooldown.
- **It lands on the crosshair** (**Claude's call,** 0.2.3; james, 2026-12-30: the branch "has some issues with aiming with our third person
  camera"). The throw goes from where the object floats to the point your look ends on, and is aimed above that by what the object falls on
  the way. So you aim at the enemy or the hole in the wall, not over it. All of the drop is allowed for up to 14 blocks, less and less up to 24,
  none beyond, and none with the look on nothing: a far throw is straight and falls short. An enemy is aimed at its middle, a small one high
  enough that the crate doesn't meet the floor first. A big one with one place to hit
  (`ThrowTarget`, the Player Piano's open top) takes every throw there that is aimed at it or just over it, from any distance.
- **Seen from behind, the crosshair looks through what you hold** (`CameraClient.through`, CAMERA §3). Until 0.2.3 its line ended on the crate
  in front of you, the look was turned onto that, and throws left about 17° to one side of the crosshair.
- **A square hit on a small enemy counts.** The crate shoved it along before the damage was worked out, and the two seemed to travel together.
  Now at most 6 blocks a second of the target's own speed is taken off the crate's (`PhysicsDamage`).

**What it looks like** (0.2.3, **Claude's call**; james asked for "a custom model and effect for our tool instead of just the placeholder").
- **In the hand:** Claude's own tool, lent out: an ivory housing with clay trim, and two jaws at the front that are a pair of curly braces
  seen from above. What they shut on is the argument of the call. Everything that glows is teal, as its crosshair is. The jaws shut and the
  core lights while it holds. Made by `art/items/tool_use_model.py`.
- **While it holds:** a thin teal beam from the jaws to the object, with lights running home along it, and a mark at each of the object's
  eight corners, turned as it is: the crosshair's four corners, in the world. Everybody sees everybody's (`ToolHoldPayload`,
  `physics/client/ToolUseClient`).
- **A grab, a throw, a shove:** teal dust on the object, a ring where it left and sparks along its way, rings that open out in front of you.
- **Sounds** are still Minecraft's own. Nobody has seen any of this move but a robot's screenshots.

**Shove: LMB with nothing held.**
- A short cone (4 blocks). It pushes physics objects and knocks back light enemies (Tokens, Cursors).
- No damage on its own.

**Physics damage.**
- A body hitting an entity faster than 6 blocks/s deals `PHYSICS` damage: `mass × (speed − 6) ×
  k`, capped at 6 HP on players and 20 HP on enemies.
- The thrower gets the kill and procs (attacker = the last player who launched or shoved it within
  3 s). That way physics hits get stats, crits and triggers like any other hit.
- Friendly fire follows the same zone rules as other damage.

**Combat role.** It's a utility weapon:
- weak damage unless the room provides heavy things,
- strong control (shield, knock-off, interrupting a Linter's advance with a crate).

Items may scale it later ("Echo": the launch fires twice).

**As built (2026-12-01, M1c slices 1 and 2; numbers in `physics/PhysicsTuning`, all untuned until a playtest).**
- **What can be grabbed.** Bodies have no tags yet, so the rule is: any loose body that is not a
  platform and not hinged to the world. The `killclaude:grabbable` tag becomes a flag on the room
  kit's body markers (ROOM_KIT §5a).
- **Mass and co-op.** One holder carries up to mass 1 and drags up to mass 3. Every extra holder
  adds the same again: two players carry up to 2 and drag up to 6. A plank crate is 0.5, a normal
  block 1, an iron block 4 (so one player cannot move it, two can drag it).
- **Hold.** The body heads for the hold point at 10 blocks/s per block of distance, at most 14
  blocks/s, and its spin is damped. The grip breaks if the body ends up more than 5 blocks from
  the hold point (a wall is in the way) or 11 from the holder.
- **Launch.** A body of mass 1 or less leaves at 22 blocks/s; heavier ones proportionally slower.
- **Shove.** A cone of about 40 degrees, 4 blocks. Bodies gain 9 blocks/s (less if heavier than
  1). Enemies with at most 40 max health are knocked back and up.
- **Damage** uses the body's speed relative to the target, and only while the body is coming at
  it. `k` is 1. The same body cannot hit the same target twice within 0.6 s. No crit: the cap is
  the point. A body swung into an enemy while held is the holder's hit. The thrower is safe from
  their own throw for 0.5 s.
- **Aim note:** a crate thrown at a small enemy's middle hits the floor first and skids. Aim at
  head height. Watch for this in the playtest; a little aim help may be wanted.
- **Walking into a body** pushes it (`PlayerPush`, GAME_DESIGN §1b): at the walker's own pace up to mass 1, slower by as much as it
  is heavier, and nothing over mass 3 moves. Not in the original list above; without it a crate in a doorway is a wall.
- **Platforms and hinged bodies deal no physics damage yet.** A moving hazard is authored and
  telegraphed (§1 rule 7); that arrives with the room kit's physics pieces.
- **Not built:** the Weight Cube and barrels as items, Echo, the hijack swap, Charge
  Cell on bodies, the item's own art and sounds (placeholders: an echo shard, vanilla sounds).

**Other tools on physics bodies.**
- Hookshot: pulls small loose bodies (mass up to 3) toward you. Anything bigger that moves needs an anchor on it. Built 2026-12-25 ([m2b/items.md](m2b/items.md)).
- Charge Cell: its explosion applies a radial impulse.
- Mirror Plate: doesn't interact.

**Hijacked-layer corruption.** Sometimes Tool Use hallucinates a call. The
object you launch is swapped for another loose object in the room. That's rare, telegraphed with a
glitch sound, and never used in a room where it could soft-lock the puzzle.

### 2.7b Weapons on loose objects (Claude's call 2026-12-27, no person has tried it)

Every weapon and spell a player uses pushes what is loose. It changes no damage. The numbers are in `combat/LooseHits`; a strength is mass times blocks per second, so
a crate (0.5) flies, a barrel (1.5) rolls and a standing stone (16) needs something big. What flies hurts by the rules above, in the name of whoever hit it.

| What | Strength |
|---|---|
| A bullet or a spell's bolt | A fifth of its damage, 0.8 to 5: one light shot nudges a crate, a burst drives it along |
| Blade: a swing, the spin, the rising slash | 4, 7, 5 |
| Reply All: a swing, all the way round | 4, 7 |
| Pointer: a thrust, the charge | 4, 8 |
| Tab and Shift: a cut, a turn of the dance | 2.5 |
| Legacy Code: a swing, the landing | 9, 14 |
| Git Pull, Ban Hammer: a swing | 6, 10 |
| Zero Latency: a cut, out of the sheath | 2.5, 6 |
| A javelin aimed to the end | 9 |
| Ember's splash, Full Stop's shockwave, Backprop, Interrupt | 3, 8, 8, 8 |
| Slam, a lightning strike, a grenade, a meteor | 10, 10, 12, 18 |
| Ice wave | 2 a row; a crate in its way is thrown |
| Black hole | Pulls light things in, then 12 |
| Full Attention's beam | 2 a hit |

A swing pushes the way you look, an explosion away from its middle and a little up. Walls protect. Moving platforms never budge.

### 2.8 Loot flow and synergies

- **Where items come from** (**Decided**, james, 2026-12-27): **chests you pay for in the main area**, with Tokens. They give weapons (gun, melee or
  thrown), spell items, passives, offhand items, and extras: food, healing, ammo, scrolls. Dearer chests give more and
  better. Branches hold none of it, only supply spots with ammo and healing. Shop, weapon shrine (§2.2a) and Guardian come on top.
- Target per layer: about 3 weapons, 1–2 spell items, 4–6 passives. Prices, amounts and odds: [LOOT.md](LOOT.md). The Pacer rolls all of
  it (AI_DIRECTOR §2).
- **Synergies.** Specific named pairs get a bonus and a "Synergy!" pop on pickup:
  - Rubber Duck + Rubber Duck Launcher: the ducks taunt.
  - Chain of Thought + Static Wand: +1 arc.
  - Recursion + Kernel Panic: the grenade explodes three times.

  Target: about one synergy per weapon.

### 2.9 Survival layer: hunger, healing, defence (decided 2026-11-16)

**Hunger is fully on in runs.** Vanilla food bar, exhaustion from sprinting and jumping, natural regen
when fed, starving when empty. **You can sprint however hungry you are** (**Decided**, james, 2026-12-28; `HungrySprintMixin`): an empty bar costs you healing, not your legs. Food is a resource you manage, CTM style. Our damage type keeps
`exhaustion: 0`, so getting hit doesn't drain hunger; moving and fighting do. At 20 HP, vanilla regen
is vanilla-strength again (half a heart per step). That's a lot stronger relative to max HP than it was
at 100 HP. Watch it in playtests; if fights get topped up mid-room, slow regen in combat zones, not
food. The goal is still that regen tops you up between rooms, not mid-fight.

**Food** drops from chests, some enemies and shops: vanilla food, plus a few of our own named foods
(e.g. *Cold Brew*: food + 10 s of +10% move speed; *Leftover Pizza*: big saturation, slow to eat).

**One healing item, the Hotfix, and it is a drink** (built 2026-12-27; a drink since 2026-12-29). james after playtest four: "we dont need so many different types of healing items", better versions of one
or items that improve it, "you decide". So it is both, and vanilla potions, golden apples and golden carrots never appear in runs.

| Item | What it does | Where from |
|---|---|---|
| **Hotfix** | Hold RMB and you drink, as from a vanilla potion: Minecraft's own drinking, in the hand and on the body, and its sound. After 1 s the drink heals you. It is never used up and can't be thrown away. Its icon shows the drinks left, red at 0 | Everyone starts with one |
| **Patch** | One charge back. With all charges full and hurt, it heals at once instead. If you need neither, it stays on the ground for a friend | Enemies, supply crates, deliveries, chests, the canteen |
| **Update** | The next version, and all charges | Chests only. Not offered at version 5 |

| Version | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Hearts a charge | 3 | 4 | 5 | 6 | 7 |
| Charges | 3 | 3 | 4 | 4 | 5 |

- **Everybody's Hotfix fills up** when a branch's wool is taken and when the finale begins. So a branch starts with a known amount of healing, and level design may count on it.
- **Why a drink** (**Decided**, james, 2026-12-29: "there should be a time required to use it like in dark souls", a potion with "a short drinking time using the vanilla minecraft drinking animation"). The first Hotfix was held for 0.6 s with either button and only notes to show for it, and it read as pressing three times. A drink is something every Minecraft player has done. Letting go early or changing the slot costs nothing; being hit doesn't stop it. Minecraft shows a drink only in the drinker's own hand, so the move `drink` (MOTION) raises the flask for friends and for the view over the shoulder.
- **You walk at 60% while you drink, and can't sprint** (**Claude's call**). Vanilla slows a drinker to 20%, which among bullets is standing still; full speed made the second it takes cost nothing. `ItemTuning.HOTFIX_DRINK_SPEED`, the time is `HOTFIX_USE_TICKS`.
- **The game says "drinks"**, the code and this doc say charges: they are the same thing.
- **Three passives make it better** (§3): *Backport* heals the friends near you as well, *Hot Reload* turns a heal into an attack, *Rollback* spends it on a hit that would have killed you.
- **For the director:** `Hotfix.charges(player)` of `Hotfix.capacity(player)`. "No healing left" means 0. A delivery of healing is Patches, and someone with an empty Hotfix counts as in need.
- **One more charge** for a run comes from a Fish Stew ([RANCH.md](RANCH.md) §3).
- **Saved** on the item itself, version and charges, so a run has nothing extra to remember. A run from an older build turns its Hotfixes into one and its Patches into charges.
- All healing goes through `CombatApi.heal`. Code `items/Hotfix`, numbers in `ItemTuning`.

The food bar is the slow way back between fights, the Hotfix the quick one inside them. Revive and death rules are unchanged.

**No armour** (**Decided**, james, 2026-12-27): "remove armor from the game no vanilla minecraft armor and just balance around our own damage system and ror2 style items". So no armour in chests, shops or kits, no armour slots and no armour bar, and no armour sets of our own. A run from before that still holds armour gets a Checksum Ring for each piece (`PackRules.tidy`).
What armour did, passives do now: less damage taken, more health, shields. All of it goes through `DAMAGE_REDUCTION` and the damage pipeline, with its cap of 90%. What the armour sets promised (shorter statuses, knockback immunity, faster cooldowns) can come back as passives.

**Defence is passives, carried in your inventory.** Necklaces, bracelets and rings are items like all the others, in the same tiers (**Decided**, james, 2026-12-28). They work
from **anywhere in your inventory**. No equipment slots, no Curios. Carrying is wearing.

| Item | Kind | Rarity | Effect |
|---|---|---|---|
| **Checksum Ring** | Ring | Common | +6% damage reduction |
| **Rate Limit Bracelet** | Bracelet | Common | Taking more than 6 damage (3 hearts) in 1 s: the excess is halved |
| **Rounding Ring** | Earring | Common | Every hit does a quarter of a heart less, but never less than that |
| **Grace Period** | Pin | Common | After 8 s without a hit, the next one does 30% less |
| **Sandbox Bracelet** | Bracelet | Uncommon | Statuses on you last 40% shorter |
| **Firewall Bracelet** | Bracelet | Uncommon | Enemy shots deal 15% less |
| **Backoff Anklet** | Anklet | Uncommon | Each hit within 4 s of the last does 8% less than that one, up to four times over |
| **Circuit Breaker** | Bracelet | Rare | A hit throws back everything within 5 blocks and wipes out enemy shots there. 10 s |
| **Heartbeat Pendant** | Necklace | Uncommon | After 5 s without being hit, regen 1 HP (half a heart) every 10 s |
| **Failover Necklace** | Necklace | Rare | A hit that would leave you with 3 hearts or less brings 4 golden hearts first, for 10 s. Again after a minute, or when a room is cleared. (It was a second life; Rollback does that now) |
| **Warm Standby Locket** | Necklace | Uncommon | The room-clear heal tick is doubled |

Rules:
- Every copy adds a little less than the one before, up to a limit of its own ([TIERS](TIERS.md) §5). Total damage reduction is still capped by the pipeline.
- Copies share one inventory slot, like every passive (playtest two; they used to take a slot each).
- In co-op you can hand an item to a teammate. Loot is still per-player, but giving is allowed.
- The Rebalance (GAME_DESIGN §2.6) can take one, and the boss wears it.

**Claude's call, veto at playtest:** all passive items in §3 follow the same rule: they're physical
items that work from anywhere in your inventory, and stacks of the same item are RoR2 stacking.

### 2.10 Max HP: heart containers

This is the only levelling in a run. There's no XP and no stat points. It's Zelda heart containers.

- **Start:** 10 hearts (vanilla 20 HP).
- **Heart Container:** +2 hearts, and fills your health, hunger and saturation when used (**Decided**, james, 2026-12-27). This is a consumable item: right-click
  to use. It's an item, not an instant pickup, so in co-op it can be handed to the teammate who needs it.
- **Heart Piece:** collect 4 and they combine into a container. Usually hidden in CTM-style secret
  chests, so exploring pays off.
- **Sources per layer:**
  - each Guardian drops 1 container;
  - about 1 Heart Piece is hidden per layer;
  - a shop sometimes sells a container at a steep Token price.
- **Expected curve:** 4 Guardians plus about 1 container from pieces gives about 20 hearts (2 full
  rows) at the boss. Three full rows (30 hearts) needs a lucky run: shop containers, Headroom,
  every piece found. Past three rows should be rare and feel like a story.
- Max HP is per run. It's stashed and restored like the rest of your state on exit.
- Enemy damage is tuned against this curve. Layer N enemies assume about 10 + 2(N−1) hearts, since the Guardian's container comes at the end of the layer.

## 3. Items (passives)

Passive items are physical inventory items: carry it and it works (§2.9). It also shows on your body, for everyone to see
(**Decided**, james, 2026-12-27; where each one sits: [m2b/items.md](m2b/items.md), "Worn on the body").

Triggers: on-hit, on-crit, on-kill, on-shot, on-reload, on-empty, on-cast, on-jump/land, on-damage-taken,
on-room-clear. Items reach guns through Iron's Arms gun attributes and shot events (§2.2), so every
item works with every gun.
Five status families that items push you into:

- **Bleed** — damage over time that adds up with every wound. For many hits, or many crits.
- **Ignite** — damage over time, spreads on kill. Wide and slow.
- **Shock** — chains between nearby enemies. Great with fast weapons.
- **Frost** — slows; frozen enemies shatter for % max HP. Great with heavy hits.
- **Echo** — things happen twice. Scales spells and tools.

Plus two cross-cutting themes: **Airborne** (bonuses while off the ground) and **Minions**.

**Built 2026-12-25, awaiting playtest** ([m2b/items.md](m2b/items.md)): Headroom, Low Latency,
Autocomplete, Stack Trace, Warm Cache, Lazy Loading, Fine-Tune, Air Gap, Gradient Descent, Retry,
Zero-Shot, Tail Call; Checksum Ring, Rate Limit Bracelet, Heartbeat Pendant; Heart Container,
Heart Piece. **Built 2026-12-27, awaiting playtest:** the Hotfix with Patch and Update, Backport, Hot Reload, Rollback; Failover Necklace, Circuit Breaker, Firewall Bracelet, Backoff Anklet, Rounding Ring, Grace Period, Cascading Failure, the three movement items of §2.5, and the ten items builds are made of (§3a). Bigger Context waits: Iron's Arms has no attribute for magazine size.

### Sample pool

What each tier means, the odds, and the tier of every item, weapons included: [TIERS.md](TIERS.md). It wins over the columns here.

| Rarity | Item | Effect |
|---|---|---|
| Common | Headroom (was Extra Tokens; Tokens are the currency now) | +1 heart (2 max HP) |
| Common | Low Latency | +10% attack speed |
| Common | Shortcut | **Built.** +12% movement speed, up to 36% |
| Common | Turbo Button | **Built.** +6% movement speed, attack speed and fire rate, up to 21% |
| Common | Memory Leak | **Built.** 15% chance that a hit makes the enemy bleed: 8 damage over 4 s, and bleeds add up |
| Common | High Confidence | **Built.** +10% crit chance |
| Common | Close Reading, Bullet Points, Spell Check | **Built.** 25% of the weapons you find are melee weapons, guns or magic for sure, on top of your starting set ([TIERS](TIERS.md) §3) |
| Uncommon | Lucky Seed | **Built.** +1 luck ([TIERS](TIERS.md) §3a): better finds, and every chance happens more often |
| Uncommon | Positive Feedback | **Built.** A crit gives 10% attack speed for 3 s, up to three times over |
| Uncommon | Burn Rate | **Built.** Enemies you defeat set everyone near them on fire |
| Uncommon | Webhook | **Built.** 10% chance that a hit calls a homing bolt for 300% of its damage |
| Uncommon | Bug Report | **Built.** +25% damage to enemies with two different effects on them |
| Rare | Swap Space | **Built.** +2% damage for every different item you carry, and a row of 9 more pack slots. Once (§2) |
| Rare | Segfault | **Built.** Crits make enemies bleed; whoever falls bleeding passes it on to everyone near |
| Legendary | Orphan Process | **Built.** Every enemy you defeat leaves three homing bolts behind |
| Uncommon | Autocomplete | Every 4th hit fires a free bolt at the nearest enemy |
| Common | Stack Trace | Enemies you hit are marked: +10% damage from all sources |
| Uncommon | Rubber Duck | When hit, drop a duck that taunts enemies for 3 s |
| Common | Warm Cache | Kills take 0.5 s off every magic weapon's cooldown and recharge |
| Common | Lazy Loading | Reload 30% faster |
| Common | Bigger Context | +50% magazine size |
| Uncommon | Chain of Thought | **Built.** 20% chance that a hit jumps on to three more enemies for 60% of its damage |
| Uncommon | Drop Table, Bounce Buffer, Skip Connection | **Built.** Slam, Wall Kick and Leap (§2.5) |
| Uncommon | Fine-Tune | Repeated hits on one enemy ramp damage up to +40% |
| Uncommon | Overfit | +50% damage to the last enemy type you killed, −10% to others |
| Uncommon | Air Gap | +20% damage and 15% damage reduction while airborne |
| Uncommon | Fork | On kill, 20% chance your projectiles split in two for 3 s |
| Uncommon | Gradient Descent | Landing deals damage that scales with fall distance |
| Common | Retry | 15% chance a shot uses no ammo |
| Uncommon | Ricochet Policy | Your projectiles bounce once more off walls |
| Rare | Recursion | Spell casts have a 15% chance to trigger again (Echo) |
| Rare | Last Token | The last shot in a magazine deals triple damage |
| Rare | Attention Head | **Built.** An orb that fires at whatever you are looking at, harder the longer you keep looking |
| Rare | Zero-Shot | First hit on a full-HP enemy always crits |
| Uncommon | Tail Call | Jump as you land and you keep your speed; double jumps push harder (§2.5) |
| Rare | Backprop | **Built.** Stores the damage you take ten times over. Your next hit, with anything, blasts it back |
| Legendary | Cascading Failure | Enemies you defeat explode for 60% of their full health, and whoever falls to that explodes too |
| Legendary | System Prompt | Choose one rule for the run, e.g. "My crits ignite" or "My jumps shock" |
| Legendary | Second Opinion | Needs a new effect: tools stay in their branch now (§2.7) |
| Legendary | Bottomless Context | Big spells come back 25% sooner; scrolls have a 25% chance not to be used up |
| Uncommon | Warm Boot Band | **Built.** A hit of 25 or more burns everyone within 4 blocks for 300% of it over 3 s. Again after 10 s |
| Uncommon | Cold Boot Band | **Built.** The same hit sets off an ice blast for 250% of it and slows the enemy. Again after 10 s |
| Legendary | Fan-Out | **Built.** Webhook, Autocomplete and Orphan Process send three bolts for every one |
| Legendary | Broadcast Storm | **Built.** Lightning strikes three enemies near you twice a second, 6 damage each, one more for every Chain of Thought. 10 s on, 10 s off |
| Legendary | Blast Radius | **Built.** All your hits explode for 40% of their damage, 3 blocks wide |
| Legendary | Critical Path | **Built.** Crits do 100% more damage |
| Legendary | Cherry-Pick | **Built.** Everything with a chance gets a second try (+2 luck) |
| Cursed | Rate Limit | +80% damage, but all cooldowns are shared |
| Cursed | Hallucination | Double chest loot, but some chests are mimics |
| Cursed | Temperature 2.0 | Every hit rolls 0–300% damage |

Cursed items only come from Claude's deals. Target for v1: ~60 items, a good part of them there from the start, the rest unlocked ([UNLOCKS.md](UNLOCKS.md)).

### 3a. Builds

james, 2026-12-27: "we need a bleed item too those cool proc items from ror2 that form the foundations of builds. we need to start thinking of build crafting." Everything below is **Claude's call**, awaiting playtest.

**What makes a build:** a *starter* that makes something happen, a *multiplier* that makes it happen more, and a *payoff* that turns it into more than damage. One item of a build is useful by itself, two are noticeably better
together, and four are a way to play. So every new item has to answer "what does it do for something I already carry?"

| Build | Starters | Multipliers | Payoff | Weapons that suit it | Still missing |
|---|---|---|---|---|---|
| **Bleed** | Memory Leak | Low Latency, Lucky Seed, Bug Report with Stack Trace | Segfault: it spreads. Cherry-Pick: nearly twice as many | Token Stream, Hot Path, Blade, Spark Wand | Mark and Sweep fills it (§3f) |
| **Crit** | High Confidence | Lucky Seed, Positive Feedback | **Critical Path:** every crit three times the hit. Segfault, Zero-Shot | Full Stop, Edge Case, Token Stream | A melee weapon that is about crits |
| **Chain** (lightning, close to them) | Chain of Thought | Low Latency, Lucky Seed, Cherry-Pick | **Broadcast Storm:** one more enemy for every Chain of Thought | Blade, Reply All: the storm reaches 8 blocks | A gun for close up. Load Balancer is its Rare (§3f) |
| **Missiles** | Webhook, Autocomplete | Lucky Seed, Low Latency, Retry | **Fan-Out:** three for every one. Orphan Process | Token Stream and Spark Wand for many, Long Context for huge ones | Return Call is its Rare (§3f) |
| **Burnout** (kills that go on) | Burn Rate, Warm Boot Band | Ember Staff, Hot Path, Bug Report | Cascading Failure, Orphan Process, **Blast Radius** | Ember Staff, Hot Path, Breaking Change | Overheat is its Common, Payload its multiplier (§3f) |
| **Sniper** (few, big hits) | Zero-Shot, the two bands | Fine-Tune, Attention Head, Critical Path | **Both bands from one shot:** 550% of it on top. Last Token (not built) | Full Stop, Long Context, Ember Staff's meteor | First Impression is its Common (§3f) |
| **Sky** | Drop Table, Bounce Buffer | Air Gap, Tail Call | Gradient Descent | Breaking Change | A second weapon. Jump Table, Hang Time and Terminal Velocity fill the rest (§3f) |
| **Brawler** (get hit, hit back) | Backprop, Circuit Breaker | Checksum Ring, Rounding Ring, Headroom | Backoff Anklet, Failover Necklace, Broadcast Storm | Blade, Reply All | Exception Handler fills it (§3f) |
| **Collector** (one of everything) | Swap Space | Every different item | +2% damage for each. Works with any weapon | Any | Package Manager (§3f) |
| **Medic** | Backport | Hot Reload | Rollback | Any; best with friends | Owned by the healing work |

**What this asks of the weapons**
- **The bands need one hit of 25 or more,** crit included, before what the enemy takes off. By the numbers in the code: every shot of Long Context (45), the fourth hit in a row of Full Stop (50), Ember Staff's meteor (28) and a Hard Reset grenade (45) do. The Blade's cleave (20), Reply All (18 to 24), the Spark Wand's big spell (18) and Full Stop's other shots (17) need a crit or a damage item. Token Stream (3.5), Hot Path (8) and Edge Case (10 before bounces) don't get there early.
- **Blast Radius, Memory Leak, Webhook and Chain of Thought live from the number of hits.** Token Stream does ten a second. Blast Radius pays by damage and not by hits, so it is no worse with a slow gun.
- **Broadcast Storm asks you to stand within 8 blocks.** Melee and Breaking Change do. No other gun rewards it.
- **Playing through all your weapons in turn has no item of its own.** Lazy Loading, Warm Cache and Hot Reload are what helps someone who carries several.

**Rules for how they set each other off** (code: `items/Procs`; how a hit travels: §3e)
- **A hit an item makes can start other items,** at half their chance. Nothing is started twice in one chain: a Webhook's bolt can start Chain of Thought, and that lightning can't start the Webhook again. After three steps a chain ends anyway.
- **Only a hit that landed starts anything.** One that a shield or a boss's rule stopped sets nothing off.
- **Bleeding and fire never start anything,** as they tick too often. What falls to them still counts as your kill.
- **A share of a hit is a share of what struck:** crit, bonuses and what the enemy is weak to included, and none of it twice. The enemy's own defence is not taken off first.
- **Every chance goes through luck,** so the Lucky Seed fits every build with a chance in it, and none without.

**What luck and bleed are worth.** With a gun that hits for 4, one Memory Leak adds 1.2 damage a hit (30%), a Webhook 1.2 (30%), Chain of Thought 0.5 for each of up to three others. A Lucky Seed lifts each of these by nearly half.
Fixed bleeds favour fast weapons, shares favour heavy ones; that is on purpose.

### 3b. What an item says

james, 2026-12-28: show what an item does while you look at it in a chest, and make numbers and what matters bold. Risk of Rain 2 keeps the numbers out of its pickup text; ours keeps the
one or two that decide whether you take it (**Claude's call**, awaiting playtest).

| Key (`item.killclaude.<id>`) | What it holds | Where it shows |
|---|---|---|
| `.desc` | What it does and the number that matters, in whole sentences: at most 110 letters, which is two lines of the box | Above the hotbar while you look at it in a chest, and first on the card |
| `.more` | The details: how long, how far, limits, cooldowns. On a weapon, what RMB does. Optional | The card |
| `.big` | A magic weapon's RMB spell | The card |
| `.stack` | What copies add, and of what. "Each copy: +4 bolt damage." or "2 copies: 26% chance. Limit: 90%." | The card |

A gun's short line is `killclaude.gun.<build>.desc`.

- **Plain text, with digits.** `items/ItemText` makes numbers bold white with what they count, and gives each effect its own colour everywhere: bleeding red, fire orange, cold blue, crits yellow, luck green,
  healing pink, golden hearts gold. A new effect gets its word and colour there. No formatting codes in the language files.
- **A weapon names its buttons** (james, 2026-12-29, after b6: "the base weapon blade doesnt say anything about right mouse boutton"). The short line of anything you attack or cast with starts with `LMB` or says where it
  comes in, and whatever has a second move says so under `RMB:` in `.more` or `.big`. A lang line writes the words `LMB` and `RMB`, never "right-click" or a key's name; `ItemText` draws them as the caps of the player's own attack and use buttons, so the two moves are found at a glance ([HUD_AND_UI.md](HUD_AND_UI.md) §1b). Guns don't: they all fire and aim the same way.
- **Who does what to whom** (james, 2026-12-30, on Thermal Throttle's "take 15% more from you": "15% more what thats confusing?"). Every number names what it counts:
  "you deal 20% more damage", "you take 15% less damage", "attack 10% faster". Never a bare "more", "less", "harder" or "softer". A chance is "Each hit has a 15% chance to". Enemies are killed and die;
  cooldowns are "Ready again after". An item that needs another says which. The limit was 80 letters until 0.2.3, and that is what squeezed these words out: if a sentence doesn't fit, move a detail to `.more`, not a word out of it.
- **A sentence stands alone.** No "the rest of it", "that" or "them" that needs the line before to make sense: the short line is read by itself above the hotbar.
- **No number by hand alone.** `ItemTextGameTests` compares the numbers in the texts with the ones the code uses. Change a number in the code, and it names the text to change. A new item adds its lines there.

### 3c. A small item and the Legendary that makes it

**Decided** (james, 2026-12-28): Legendaries are as big as Risk of Rain 2's red items, and "synergies of a smaller more common item you can stack and a red item is one of the best parts". Which ones is Claude's call, awaiting playtest.

| The small one, by the stack | The Legendary | From Risk of Rain 2 | Together |
|---|---|---|---|
| Webhook, Autocomplete | Fan-Out | AtG Missile and Pocket I.C.B.M. | Three bolts for one |
| Chain of Thought | Broadcast Storm | Ukulele and Unstable Tesla Coil | Each copy lets the storm reach one more, and its strikes jump on |
| High Confidence | Critical Path | Lens-Maker's Glasses and Laser Scope | More crits, each three times the hit |
| Memory Leak, Webhook, Chain of Thought, High Confidence | Cherry-Pick | 57 Leaf Clover | Every chance twice |
| Burn Rate | Cascading Failure, Orphan Process | Gasoline and Will-o'-the-wisp | One kill clears the room |
| Low Latency | Blast Radius | Soldier's Syringe and Brilliant Behemoth | Every hit an explosion |
| Warm Boot Band **and** Cold Boot Band | | Kjaro's and Runald's Bands | One big hit sets off both |

- **The hint of a locked Legendary names its partner** where it can (UNLOCKS §2): carry two Webhooks and Fan-Out is yours. So whoever has it has already played the small one.
- **A Legendary that does nothing alone is not offered alone.** That is only Fan-Out.
- **What Legendaries do can't start itself:** explosions start nothing at all, lightning starts other items at less than a third of their chance.

### 3d. The plain speed items, and what you see when an item goes off

**Three Commons for speed** (james, 2026-12-29: "a basic separate movement speed and attack speed common items like the soldiers syringe and hoof and then a combined like
mocha"). Low Latency was the one for attack speed already. New in 0.2.1, awaiting playtest:

| Item | Does | Limit | In Risk of Rain 2 |
|---|---|---|---|
| Low Latency | +10% attack speed and fire rate | 200% | Soldier's Syringe |
| **Shortcut** | +12% movement speed | 36% | Paul's Goat Hoof |
| **Turbo Button** | +6% movement speed, attack speed and fire rate | 21% | Mocha |

- **Movement speed has a low limit** (**Claude's call**). The Hoof has none, but our levels are built on how far you can jump: with both items at their limit a sprint is 57% faster, and what a
  secret keeps out of reach stays there (ROOMS §2d). It is vanilla's own attribute, so sprinting, the moves and the Tail Call all build on it. Nothing shows when they work: you feel them.
- **Low Latency keeps its 10%.** The Turbo Button is a little more than half of each of the other two, as the Mocha is.

**What you see** (james, 2026-12-29: "in ror2 when the bands go off you get a big fire burst around you going out in a ring it shows you your items working like missiles and ukulele
actually showing lightning chaining between enemies ... also for movement like a small cloud burst for double jump or just a small dust cloud"). He calls the effects the most important part of items 2.0.
james played bleed, crit and Fan-Out builds on 2026-12-29: the effects did not grow with the item's rarity, and bleeding looked weak. The ladder below, the bleeding and the worn flashes are the answer, and no person has seen them yet.

- **A kit of effects** (`items/fx`, drawn by `items/fx/client`). The server says what happened and where, in one payload. The client draws what has a shape (rings, ice, lightning, missiles) as quads,
  with the spells' `FxCanvas`, and what is loose (flames, smoke, dust, sparks) as particles of our own (`art/items/fx_particles.py`).

**The ladder** (**Decided**, james, 2026-12-29: the effects scale with rarity; the numbers are Claude's, in `items/fx/Ladder`):

| Tier | What it is | Shape reaches | Stays | Pieces at most | Glow | Own sound |
|---|---|---|---|---|---|---|
| Common | Small and local, a few particles, quiet | 0.6 blocks | 0.3 s | 8 | none | 0.4 |
| Uncommon | One clear shape | 1.2 | 0.6 s | 16 | 0.4 | 0.6 |
| Rare | A shape with light, or a second beat | 2 | 0.9 s | 32 | 1 | 0.8 |
| Legendary | Unmistakable across a room: a flash, a shape and an afterglow, with its own sound | 3.2 | 1.6 s | 64 | 2 | 1.1 |

A radius the game itself has (a blast's reach) is drawn as it is, whatever the tier. A Legendary that builds on a small item changes how that item looks.

| Legendary | Looks like |
|---|---|
| **Fan-Out** | A salvo out of its own pod: each missile has its own launch flash, is half again as big with a thick trail and a long streak, and bursts with a ring and a light that linger |
| **Orphan Process** | A column of light and a swirl out of the fallen, and the same heavy missiles |
| **Cascading Failure** | A fireball, spikes of light, a column, a second teal ring and cracked ground that glows on |
| **Blast Radius** | A small fireball with spikes and a glow on the ground (at most four a second) |
| **Broadcast Storm** | Thick forked lightning from the unit on your body, a flash where it strikes, a ring out to its range as it starts |
| **Critical Path** | Every crit: a gold cross-shaped starburst, a ring and a light, and the lens flashes (at most four a second) |
| **Cherry-Pick** | Two cherries swing up over you and burst in gold, with a bell, when the second try is what paid off (at most once a second) |
| **Deep Freeze** | The ice flies apart: shards, a cold wave to the real radius, frost left on the ground |
| **Power Surge** | A storm cloud stands for the three seconds with a stem of lightning and a ring at its range, and strokes come down from it on each enemy |
| **Terminal Velocity** | A cracked crater with slabs thrown up to the real reach, and a column of rings as you take off again |
| **Double Dispatch** | Three ghosts close in on the enemy and land as a second starburst |

| Effect | Looks like | Tier and who |
|---|---|---|
| **Fold back** | Gold streaks are drawn in to the struck enemy, then a gold and a teal wave go out to the reach | Rare: Backprop |
| **Fence** | A ten-sided fence of current snaps out to the reach, and a second ring follows | Rare: Circuit Breaker |
| **Beam** | One beam from the eye on you to whom you watch, on for as long as the focus holds: it slides over to a new target, thickens as it focuses (a white core and a star at full) and fades when the focus is lost | Rare: Attention Head |
| **Crosshair** | A red reticle closes on the enemy, then flashes | Rare: Zero-Shot |
| **Tracer** | A gold line from the revolver on you, and a gold diamond where it lands | Rare: Quick Draw |
| **Backwards spiral** | A spiral runs down over you and closes in a ring | Rare: Rollback |
| **Dome** | Gold hoops shut round you and pulse once more | Rare: Failover Necklace |
| **Balanced lightning** | Each jump thicker and more golden than the last, with a bigger flash | Rare: Load Balancer |
| **Lance** | A gold beam from you to what the last shot struck | Rare: Last Token |
| **Loop** | A violet ghost that closes in and turns in a circle | Rare: Recursion |
| **Parcel** | A box drops into your arms and pops in gold | Rare: Package Manager |
| **Segfault's spread** | The fallen bursts, a red ring shows the reach, and a gout arcs to each enemy it infects | Rare |
| **Turn** | A hook of light and a short stroke the new way, where the bolt's enemy fell | Rare: Return Call |
| **Running low** | A red ring beats at the feet twice a second with rising embers, and the handle on you glows. Your own ring beats wider, so you see it without looking down | Rare: Exception Handler |
| **Hanging** | Two thin teal arcs turn under the feet | Rare: Hang Time |
| **Spiral** | Three arms of water spun out to the radius | Uncommon: Flush |
| **Crescent** | A wave of light that travels out ahead of the blade, as wide as it hits | Uncommon: Follow-Through |
| **Chevrons** | Blue ones pointing down over a chilled enemy whose hit was softened; gold ones pointing up over a boss | Uncommon: Thermal Throttle, Root Access |
| **Pips** | A ring at your feet with one point for each enemy that counts, as the number rises | Uncommon: Under Load |
| **Jump ring** | Teal rings leave the feet and widen as they drop, to the real radius | Uncommon: Jump Table |
| **Fire burst**, **Ice shards** | One burst of fire round the one struck, with a thin ring running on to the four blocks it burns; ice out of the ground round them | Uncommon: the two bands |
| **Clover and tick** | A green clover on the worn seed, and a tick over the enemy whose roll the second try saved (for you alone, twice a second at most) | Uncommon: Lucky Seed |
| **Gauge** | A flash on the worn gauge and a little needle swinging to full over the enemy, on a crit it gave | Common: High Confidence |
| **Coins** | Tokens jump out of the jar; six coins drop onto the enemy and a gold ring goes out, on a crit it gave (once a second at most) | Rare: Token Limit |
| **Missile**, **Chain lightning** | A small rocket with a smoke trail; a jagged bolt that follows both ends | Uncommon: Webhook, Chain of Thought, Autocomplete |
| **Payload** | White spears to the rim on top of a blast's own | Uncommon: Payload, on any blast |
| **Heal**, **Gold** | A mote flies to you and breaks into pluses or golden hearts. Only when it gave something | Mark and Sweep, Unit Test, Checkpoint, Heap Space |
| **Arrows down**, **ring of tongues** | Chevrons driving into a ring at the reach; a thin ring of flame | Uncommon: Gradient Descent, Burn Rate |
| **Circled cross**, **rising arrows**, **hexagon** | Over the enemy the Bug Report counts against; one arrow by your hands for each step; a hexagon tightening on a fully tuned target | Uncommon: Bug Report, Positive Feedback, Fine-Tune (for you alone) |
| **Chasing arrows** | Two gold arcs circle you | Uncommon: Hot Reload |
| **Guard** | A thin arc close to you on the side the hit came from, never inside a block; a pane of hexagons if a bracelet or the anklet helped. In first person, a short teal flash on that edge of the screen | For you alone: the items that make a hit on you smaller |
| **Stamp**, **error lines**, **mote** | One small mark on the enemy; three red lines over a marked one; an orange mote to your hands | Common: First Impression, Stack Trace, Warm Cache |
| **Ignition** | A few flames up the body, once as it catches | Common: Overheat |
| **Crackle**, **passed-on lightning** | Arcs over a shocked body; one thin white strand to the next | Shock |
| **Frost**, **Frozen** | Ice growing up from the feet; a block of ice for the whole freeze | Frost |
| **Hit by tag** | Sparks, embers, frost or red drops on the target | Every hit with that tag |
| **Jump cloud**, **Landing dust** | A white cloud on a double jump; a ring of dust after a fall | Everyone |

- **Bleeding is a build and reads as one.** A wound is a red slash across the enemy. Every half second of bleeding pumps drops out of it, more with more wounds; drops fall off it in between, and it
  leaves a trail on the ground that lasts five seconds, denser and bigger the more wounds it has.
- **Effects come out of the worn model** (james, 2026-12-29: "missiles should come out of the missile launcher ... but not too much"). Single missiles and Autocomplete's shots leave the Webhook's launcher, a salvo Fan-Out's pod; Memory Leak's chip flicks red as it opens a wound;
  Chain of Thought's and Broadcast Storm's lightning start at their units; and a short flash shows on the bands, the bomb, the lens, the heat sink, the jar, the coil, the jump and landing models, the older items' own (the eye, the weight, the flame, the switch, the crosshair, the revolver, the red line, the bullet) and,
  while you are low, the handle. Never a standing glow otherwise. They start where the model is drawn, in any pose, on every place the item is worn (`items/fx/client/WornSpot` is told by the worn layer;
  for somebody not drawn just then it works from the `worn/` file with the limbs at rest). Your own in first person come from just off the edge of the screen on the item's side.
- **Marks over an enemy's head never overlap** (`items/fx/client/HeadMarks`): the error lines, the circled cross and both kinds of chevrons each take a place in a shallow arc over the head, higher tier to the left, a
  quarter smaller when there are more than three. A new mark over an enemy goes through the same place.
- **What lasts is told, not guessed** (`items/fx/AuraWatch`): the server watches whoever gets shock, a chill or a wound (and a player who is low or hanging) and tells everyone near their wounds, chills, freeze and shock as one
  number, when it changes and every half second while it stays. The client forgets it by itself if nothing more comes. Round your own head no crackle or ice is drawn.
- **A new item gets its hit for free** by having the tag (§3e). One target shows one sort at most every fifth of a second.
- **Colours:** teal (31, 212, 192) is the player's (§1) and is what neutral effects are; fire is fire-coloured, ice pale blue, so none of it can be taken for an attack.
- **A ring on the ground means "this far".** Everything of yours that hits an area draws one at its real radius: those above, Burn Rate and Circuit Breaker among them.
- **Right in front of your own eyes they fade out,** from three blocks to one. What lies at your feet (cloud, dust) fades later, or you would never see your own.
- **Who sees what.** What hits an enemy is seen by everyone near. What only tells you that your own item worked is sent to you alone, or four players' small signs would hide the fight: the guard,
  Warm Cache, Fine-Tune, Bug Report, Positive Feedback, the heals and the gold.
- **Drawn by `items/fx` only.** The four teal particles of `items/ProcFx` are no longer used by any item.
- **Blast Radius draws its shockwave at most four times a second** (`BLAST_RING_EVERY`).
- **Nothing is new for** items that only change a number, and for those that had a clear sign already (bleeding, burning, Rollback, Failover's golden hearts).
- **Try them** in the playground: the page ITEM EFFECTS plays each without a fight.
- **Not done:** a sign for Retry (the free shot is Iron's Arms'). Judge at playtest whether a full party late in a run is still readable.

### 3e. How a hit travels, and what items can ask of it

**Claude's call**, 2026-12-29, built for items 2.0. Robots have run it, no person has played it. Code: `combat/core/CombatCore`, `combat/DamageEvent`, `combat/status`.

**First everything that changes the hit, then it lands, then everything it sets off.** Before, both happened in one step and the order was whatever was written first.

| Step | What happens | Who is asked | Items there today |
|---|---|---|---|
| 1 | The weapon's version and the attacker's damage | | Every plain damage item |
| 2 | `MODIFY_HIT`: what makes this hit bigger | The attacker | Zero-Shot, Quick Draw, Fine-Tune, how hard a run's enemies hit |
| 3 | The crit, by chance or because step 2 said so | | High Confidence, Critical Path |
| 4 | `ON_WEAKNESS`: what makes any hit on this target bigger | The target | Stack Trace, Bug Report |
| | **Now the hit has its size** (`struck`). Shares and "a hit of 25 or more" go by this number | | |
| 5 | The target's damage reduction, then `ON_DAMAGE_TAKEN`: what makes it smaller or stops it | The target | The rings and bracelets, Backprop storing, enemy shields |
| 6 | It lands: health, knockback, hit-stop | | |
| 7 | `ON_HIT`, `ON_CRIT`, `ON_KILL`: what it sets off. They never change it | The attacker | Every proc |

- **An item says what its hit is.** Besides melee, ranged, area and status, a hit carries tags: item, explosion, lightning, bolt, fire, cold, bleed, over time (`combat/HitTag`; which item makes what: `Passive.hitTags`). A new item asks for a tag, "your explosions are a block wider", and never for another item's name. What shows a hit hangs on the same tags.
- **A hit remembers what led to it** (`DamageEvent.chain`), which is how nothing is set off twice. Kills are the exception on purpose: Cascading Failure and Orphan Process start a new chain with every enemy that falls, or a room would not clear itself.
- **Statuses are one list** (`combat/status/Status`): bleed, burn, cold, mark, shock. `Statuses` puts them on, counts them, and tells whoever listens. A new one is one more line there, and Bug Report counts it without being told: shock and frost came that way (§3f).
- **A weaker fire on a stronger one burns as the stronger.** Before, the first fire kept its strength whatever came after.
- **Every weapon has its own proc coefficient,** and every chance of an item is multiplied by it. Spells and melee moves have one each. **A gun's comes from how fast it lands hits** (`GunTuning.procCoefficient`; **Decided**, james, 2026-12-29: "we can slow down bleed a bit on these super fast and fast guns", after a bleed build on a machine gun was "too strong and fast"; the numbers are Claude's and no person has played them). Most of what items set off is worth the same whether a small hit or a big one started it, so a gun of many small hits got several times as much from every item.
  - **The rule:** hits a second over a whole magazine and its reload, pellets counted, modifiers included. At 2 a second or fewer the gun keeps 1. Above, it is (2 ÷ hits a second) to the power 0.75, never below 0.25. A faster gun still sets off more in a second, only no longer in step with its speed.
  - **What that gives:** Revolver, Flintlock, Musket, Arquebus 1 · Clockwork Rifle 0.77 · Six Shooter 0.71 · Token Stream 0.41 · Blunderbuss about 0.35 a pellet. In procs a second with everything hitting: Musket 0.3, Revolver 1.2, Six Shooter and Clockwork Rifle 2.2, Token Stream 2.7 (it was 6.7).
  - **A build that should not follow the rule** gets a number by hand in `GunTuning.PROC_COEFFICIENTS`. None does yet.
- **A bleed is 8 damage over 5 seconds** (it was over 4, same decision): the same wound, a fifth slower.

### 3f. Items 2.0: the new items

**Decided** by james, 2026-12-29: both waves below are what we add, the first wave first. The numbers are **Claude's call**, first guesses for playtest. An item is "built" only where the last column says so; status is in ROADMAP.

Every one answers the question of §3a, "what does it do for something I already carry?", and asks for a sort of hit or a status (§3e), never for another item by name. The pool goes from 60 to 86.

**Two new statuses** (`combat/status/Status`). Bug Report counts both.

| Status | What it does | Limits |
|---|---|---|
| **Shock** | A shocked enemy passes 25% of every hit it takes to the nearest other enemy within 6 blocks, as lightning. That lightning starts other items at a quarter of their chance, and never passes on from a second shocked enemy | Lasts 4 seconds. Bleeding and fire are not passed on |
| **Frost** | Each chill slows by 15% for 4 seconds. The fifth freezes the enemy solid for 2 seconds: it neither moves nor attacks | A boss is slowed and never frozen. After a freeze no chill takes for 6 seconds. The Cold Boot Band adds 2 chills |

**The first wave: fourteen that fill the holes of the builds table.**

| Item | Tier | One copy | More copies | For | Trigger or tag |
|---|---|---|---|---|---|
| **Overheat** | Common | 10% chance that a hit sets the enemy on fire: 3 damage a second for 3 seconds | Chance, up to 60% | Burnout | On hit, by chance |
| **First Impression** | Common | +50% damage to an enemy above 90% health | +50% each | Sniper | Modify hit |
| **Static Charge** | Common | Every 5th hit of your own shocks the enemy | Shock lasts 2 seconds longer each | Chain, Rapid | On hit, counted |
| **Frost Byte** | Common | 15% chance that a hit adds a chill | Chance, up to 60% | Frost | On hit, by chance |
| **Heap Space** | Common | A kill gives half a golden heart, up to 2 hearts. They fade 10 seconds after the last kill | +1 heart to the limit each | Brawler, melee | On kill |
| **Checkpoint** | Common | Clearing a room heals 2 hearts | +2 hearts each | Everyone | On room clear |
| **Unit Test** | Uncommon | A crit heals half a heart, once a second | Half a heart more each | Crit, Bleed | On crit |
| **Mark and Sweep** | Uncommon | An enemy that falls while bleeding heals 1 heart | +1 heart each | Bleed | On kill, asks for bleed |
| **Payload** | Uncommon | Your explosions reach 1 block further and hit 20% harder | +20% damage each; half a block each, up to 2.5 | Burnout, grenades | Asks for the explosion tag |
| **Jump Table** | Uncommon | A double jump sends out a ring: 6 damage within 3 blocks, and a push | +6 damage each | Sky | On jump |
| **Return Call** | Rare | A bolt that defeats its enemy flies on to the next one | One more enemy each | Missiles | Asks for the bolt tag |
| **Load Balancer** | Rare | Lightning jumps to 2 more enemies, and each jump hits 15% harder than the one before | +2 jumps each | Chain | Asks for the lightning tag |
| **Exception Handler** | Rare | Below 30% health: +40% damage and attack speed | +20% each | Brawler | Every tick |
| **Hang Time** | Rare | In the air: +25% attack speed and fire rate. A kill in the air gives the double jump back | +15% each | Sky | Every tick, on kill |

Notes on the first wave:
- **Four names changed on the way in,** because a wand, two guns and a gun modifier had them: Callback became Return Call, Freeze Frame became Frost Byte, Garbage Collector became Mark and Sweep, Cache Hit became Heap Space.
- **Built** (code: `items/Wave`; tests: `dev/WaveGameTests`). Robots have run it, no person has played it. Give them from BUILDS in the playground, the six buttons that begin with NEW.
- **Payload does not widen a grenade,** whose reach is Iron's Arms' own: it only hits harder there.
- **A frozen enemy is switched off the plain way** (Minecraft's no-AI flag). One that was in the middle of an attack may look odd when it thaws; to be seen in play.
- **Load Balancer is not what was first said.** "Lightning loses nothing as it jumps" meant nothing: Chain of Thought never lost any. So it grows as it goes. Broadcast Storm reaches 2 more enemies with it.
- **Payload reaches everything tagged an explosion:** Blast Radius, Cascading Failure, Backprop, Circuit Breaker, Gradient Descent, Jump Table's ring, and grenades. A new explosive item gets it without a line of code.
- **Healing is small and capped by time or by kills** (Unit Test once a second, Checkpoint once a room). The Medic build stays the one that heals a party.
- **Golden hearts of Heap Space and the Failover Necklace add up** and are one bar.

**The second wave: twelve, the big ones and the triggers nothing used.** Built (code: `items/Wave2`). Robots have run it, no person has played it. In the playground: BUILDS, the six buttons that begin with NEW2.

| Item | Tier | One copy | More copies | For | Trigger or tag |
|---|---|---|---|---|---|
| **Last Token** | Rare | The last shot of a magazine does 3 times its damage | 2 times more each | Guns, Sniper | On empty |
| **Recursion** | Rare | 15% chance that a spell lands a second time: every hit of it, a moment later | Chance, up to 60% | Magic | On cast |
| **Flush** | Uncommon | Finishing a reload blasts everyone within 3 blocks for 8 | +8 each | Guns up close, Payload | On reload, explosion |
| **Follow-Through** | Uncommon | Every third swing sends a wave 6 blocks ahead of the blade: 6 damage | +6 each | Melee | On swing |
| **Thermal Throttle** | Uncommon | Slowed and chilled enemies deal 20% less damage to you and take 15% more damage from you | +15% damage taken each; they deal up to 50% less | Frost | On weakness, asks for cold |
| **Root Access** | Uncommon | +20% damage to bosses | +20% each | Sniper | Modify hit |
| **Under Load** | Uncommon | +5% damage for each enemy within 6 blocks, up to 6 of them | +5% for each | Brawler | Every tick |
| **Package Manager** | Rare | Every fifth different item you get brings a free copy of a Common you carry | One more free item each | Collector | Counted as items arrive |
| **Deep Freeze** | Legendary | A hit of 25 or more shatters a frozen enemy: 20% of its health, at most 60. Everyone within 4 blocks takes half and 2 chills | +20% each | Frost, the bands, Sniper | On hit, asks for frozen |
| **Power Surge** | Legendary | A shocked enemy that falls leaves a storm for 3 seconds: 3 enemies within 5 blocks, 5 damage, twice a second | +5 each | Chain | On kill, asks for shock |
| **Terminal Velocity** | Legendary | Landings hit 3 times as hard and twice as far; a kill with one launches you again, with the double jump back | 1 time harder each | Sky | On land |
| **Double Dispatch** | Legendary | 10% of your hits land twice, and the second sets your items off again | Chance, up to 50% | Every proc build | On hit |

- **Two names changed on the way in:** Race Condition is an enemy, so the item is Double Dispatch; Stress Test is an achievement, so the item is Under Load.
- **Double Dispatch is the one to watch.** It multiplies every other item. Only a hit of your own hand is doubled, never an item's, and the second is never doubled again.
- **Recursion does not cast the spell again.** It lands every hit of that cast a second time, which a robot can check and which no spell has to know about. Whether it should be a real second cast, with its own flight, is open.
- **Terminal Velocity lands for itself.** Without Gradient Descent it does what one Gradient Descent would, three times as hard.
- **Root Access is for bosses only.** Elites have no mark an item could ask for yet.
- **Package Manager never pays twice for the same items:** it goes by the most different items you have had at once, and what you carry when you come back counts as had.
- **Their effects are stand-ins** until the effects agent has been through them: the shatter, the storm and the second landing most of all.

**Left out, on purpose.** Cursed items (Rate Limit, Temperature 2.0, Hallucination) come only from Claude's deals and belong to the director work. No item that is used with a key (vanilla-native controls). New weapons are the weapons list's.

**Looks.** Every new item gets an icon, a worn model and, where it does something in the world, an effect, in the style james approved on 2026-12-29 (`docs/m2b/items.md`, "Worn on the body"). Sonnet agents make them; none may overlap another item by more than a cubic pixel (`art/items/worn_overlaps.py`).

## 4. Enemies

The whole plan, with spawn tags, first layers, modifiers and the full list: [ENEMIES.md](ENEMIES.md). Built today: the **Token** (small walkers that bite), the
**Cursor** (blinks and shoots along a line) and the **Spinner** (stands and turns out a spiral), and a plain elite.

**Art style:** blocky and vanilla-like, in the spirit of Minecraft Dungeons: cuboid parts, 16 px a block,
a limited palette, emissive accents in the projectile colour language.
They should look like they belong next to vanilla mobs.

### Branch bosses

Every branch ends in a boss of its own: three rounds, opened with what the branch taught (**Decided**, james, 2026-12-27). The rules and the fights are in
[BOSSES.md](BOSSES.md). You free them, you don't kill them (STORY §5e).

### Guardians (the final boss of a layer, fought in the main area)

Every layer has one of its own, in time several with one picked per run, all in the same arena (**Decided**, james, 2026-12-27; BOSSES §1a).

The party starts the fight at the monument, once two wools are in (GAME_DESIGN §2.3a). Each throws out a weapon, an item and a Heart Container for every player ([LOOT.md](LOOT.md), "The last boss"). Inside each is that world's Keeper
(STORY §2).

| World | Guardian | Idea |
|---|---|---|
| Onboarding | **The Tutorial,** and a second one (BOSSES §1a) | A cheerful greeter that announces each attack before doing it. Then stops announcing |
| The Workshop | **The Compiler** | Arena of pistons; it rebuilds the floor between phases |
| The Gallery | **The Curator** | Fights from inside paintings; reflect its purple shots through the right frame |
| Any hijacked layer | **The Regression** | That world's own Guardian, with attacks from Guardians already beaten mixed in. Its Keeper is inside, as in every other |
| Others | Designed with their world | |

- **Finished branches feed the fight.** Each gives an opening taught there. It can always be won with two.

## 5. The boss fight: Claude, then Mecha Grok

It has a doc of its own, with the land before it: [FINALE.md](FINALE.md). Story: STORY §2. Parody rules: GAME_DESIGN §2.9.

## 6. Tuning targets (first pass)

- Time to kill a Token: 1–2 hits. A Linter: ~5 s. A Guardian: 60–90 s. Claude: 6–8 min.
- A player should be picking up an item every 60–90 s, and a new weapon or spell item every ~4 min.
- When the last world starts a build should have ~12 items, 5–7 weapons/spell items and one clear identity.
