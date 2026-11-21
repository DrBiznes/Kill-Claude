# Combat and Items (v0.6)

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
4. Max ~40 live enemy projectiles per player on screen. The spawner enforces this.
5. Damage numbers, hit-stop (2 ticks) and knockback on every player hit. Kills must feel good.
6. No dodge roll, no i-frames. Safety comes from position, jump height, movement moves (§2.5), spells
   Interrupt scrolls (§2.6) and, for some builds, an offhand shield (§2.3). Gungeon's dodge roll is
   deliberately not imported (open question for playtest).
7. **Physics follows the same rules (decided 2026-11-20).**
   - Moving hazards (swinging blades, falling platforms, rolling boulders) telegraph like attacks:
     a floor outline or a sound cue at least 0.5 s before they can hit.
   - Physics damage goes through the pipeline as kind `PHYSICS` and is capped per hit (§2.7a), so a
     stray crate never one-shots anyone.

## 2. Player kit (v0.5: classes, guns, spell items, vanilla inventory, survival layer)

**Direction (decided 2026-11-16).**
- **Vanilla-plus.** It should feel like Minecraft with more, in the spirit of classic and modern CTM maps
  ([research/CTM_MAPS.md](research/CTM_MAPS.md)). The full vanilla inventory, offhand, chests and HUD all work.
- Runs are about collecting weapons, Enter the Gungeon style, on top of RoR2-style passive-item stacking.
- **Guns are built on Iron's Arms 'n Artifice.** It is a required dependency. We use its existing guns
  and modifiers in our loot pools and register our own guns on its API.
- **Spells are our own** and come as items. There is no spell button: you switch to a wand, spellbook
  or scroll in the hotbar.
- We do **not** use Iron's Spells 'n Spellbooks.
- Background: [research/IRONS_MODS.md](research/IRONS_MODS.md).

Everything you fight with, and every tool, is an **item**. Switch with number keys or the scroll
wheel, the way Minecraft players already do. **We add no keybinds of our own (decided 2026-11-16).**
Movement is vanilla controls plus input combos (§2.5). Weapon cooldowns show as the vanilla item
cooldown sweep on the hotbar.

**Exception: Iron's Arms' own keybinds (decided 2026-11-20).** Iron's Arms registers its own keys,
Reload (R) and the gun modifier screen (G). They belong to that mod, not to us, and that's fine:
every gun we add is registered through its API and uses its reload and its keys. The rule is that
*we* never register a keybind; keys owned by a required dependency are allowed.

| Input | Does |
|---|---|
| LMB | Use the held item: attack, fire, cast |
| RMB | The held item's secondary, if it has one (Blade rising slash, wand alt-cast, Hookshot fire). Otherwise an offhand item works by vanilla rules (shield raises) |
| F | Vanilla swap with offhand |
| R | Reload the held gun (Iron's Arms binding) |
| G | Gun modifier screen (Iron's Arms). Only works while the room has no live enemies |
| Space in air | Double Jump; against a wall, Wall Kick once found (§2.5) |
| Sneak in air / Sneak + jump | Slam / Leap once found (§2.5) |

The M1 Ability (R), Tool (F) and Movement (Left Ctrl) keys are removed. There's no Interrupt key
either: it is a scroll.

**Carrying (vanilla rules).**
- In a run you have the full vanilla inventory: hotbar, 27 main slots, armour slots and offhand. It is
  a fresh run inventory; the survival inventory stays stashed (TECH §4).
- Organise it however you like. The hotbar is just what's in reach. No carry limit beyond inventory space.
- Scrolls stack to 16. Iron's Arms bullet items are ordinary stacks in the inventory, which is exactly
  how Iron's Arms reloads, so no special ammo slot is needed.
- Inventory management is part of the vanilla-plus feel. Opening the inventory doesn't pause the
  game, so CTM habits like "sort your hotbar before the next room" apply.

HP is **vanilla 20 (10 hearts)**, shown with vanilla hearts, and grows with heart containers (§2.10).
That replaced the old 100-HP custom bar on 2026-11-16. Every HP figure in this doc is on the 20-HP
scale (retuned 2026-11-20). Write new ones in HP and think in hearts (2 HP = 1 heart). **Vanilla hunger is on** and food drives natural regen. Healing items replace potions,
and armour slots and accessories are used (§2.9).

### 2.1 Starting classes

You pick a class in the Armory. The class only decides your **starting weapon** (plus one small
starting item; every class also starts with 1 Scroll of Interrupt). Everything else can be found by
anyone during a run. Every class gets Double Jump; the other movement upgrades are found during
the run (§2.5).

| Class | Starts with | Plays like |
|---|---|---|
| **Duelist** | Blade (M1) | Melee and air combos; rising slash launches enemies |
| **Gunslinger** | Blackpowder Revolver (Iron's Arms) + 1 random common modifier | Mid-range, reload rhythm, builds through gun modifiers |
| **Mage** | Spark Wand + 1 Pulse scroll | Juggling cooldowns across several wands |
| **Thrower** | Chakram | Ricochet angles and catching your own weapon |

The starting weapon never runs out. The Gunslinger's revolver ignores ammo (see "Ammo" in §2.2).
More classes can be unlocked later through challenges:
- **Sentinel:** Flintlock Pistol + Content Filter shield (§2.3);
- **Bruiser:** Gauntlets;
- **Engineer:** Repeater.

### 2.2 Guns (Iron's Arms 'n Artifice)

**What we use from Iron's Arms:**
- its gun item, magazine, reload, recoil, animation and modifier systems;
- its 7 guns;
- its ~30 modifiers, as loot;
- its ammo HUD and gun crosshair.

**What we add:**
- our own guns, registered through its API (`GunProfile.builder(...)` + `GunItem`);
- our own modifiers (`GunModifier`, `ModifierItem`);
- the glue that makes it fit a run.

We ship none of its files. Players install it, and we only reference its registry ids.

**Their guns in our pools** (rarities are our first guess, tune in playtest):

| Gun | Rarity | Notes |
|---|---|---|
| Blackpowder Revolver | Starter / Common | 6-round revolver, Gunslinger start |
| Flintlock Pistol | Common | 1 shot, big hit, slow reload |
| Six Shooter | Common | Fast 6-round revolver |
| Blunderbuss | Uncommon | Shotgun spread, 2 shots |
| Musket | Uncommon | 1 shot, long range |
| Arquebus | Rare | 4 shots, 7 modifier slots |
| Clockwork Rifle | Rare | The only AUTO gun, 10 rounds |

**Our guns on their API** (AI-themed, our art).
- Iron's Arms only has **SEMI** and **AUTO** fire modes. Charge, beam and burst guns are not possible
  on it yet, so those stay our own weapon items on the M1 kit code (marked *own code*) until we know
  whether Iron's Arms can be extended.

| Gun | Rarity | Base | Behaviour |
|---|---|---|---|
| **Token Stream** | Common | Iron's Arms AUTO | SMG. Weak, fast, wide spread. First gun to prove the API |
| **Hot Take** | Common | Iron's Arms SEMI | Shotgun, 6 pellets. Point-blank pellets ignite |
| **Rubber Duck Launcher** | Common | Iron's Arms SEMI | Bouncing ducks that burst after 2 bounces |
| **Cold Start** | Uncommon | Iron's Arms SEMI | Frost rounds. First shot after a reload freezes |
| **Kernel Panic** | Rare | Iron's Arms SEMI | Grenade that explodes twice (Echo) |
| **Stochastic Parrot** | Rare | Iron's Arms AUTO | Each shot copies a random other gun you carry |
| **Prompt Injector** | Rare | Iron's Arms SEMI | Dart. The tagged enemy fights for you for 4 s (not Guardians) |
| **404** | Legendary | Iron's Arms SEMI | Bullets vanish, then reappear right behind the nearest enemy |
| **Repeater** | Uncommon | *own code* | The M1 bolt caster. Alt-fire: charged piercing shot |
| **Long Context** | Uncommon | *own code* (charge) | Rail shot. Pierces everything. Damage grows with distance |
| **Beam Search** | Uncommon | *own code* (beam) | Beam that forks into 3 weaker beams on first hit (Shock) |

**Modifiers** are per-gun builds: each gun has 5–7 slots, edited with G when the room is clear.
Passive items are whole-run builds. The two stack, and that layering is the build-craft. Modifiers
drop from chests and are sold in shops. Ours join theirs, e.g. a "Chain of Thought" core that
makes shots chain Shock.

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
  - `AmmoEvent.Consume` is cancellable, which we can use for the starter gun's infinite ammo.
  - Ammo pickups drop from enemies, and shops sell refills.
  - Bullets are ordinary inventory stacks (full vanilla inventory). Still to decide in the spike: whether the
    starter gun reloads for free (no bullets used) or never needs reloading.
- **Passive items → guns.**
  - Iron's Arms registers 22 gun attributes (`irons_artifice:damage`, `spread`, `piercing`,
    `seeking`, …).
  - Our passives add attribute modifiers to these where one exists. Otherwise they hook
    `ComposeShotEvent`, `GunShootEvent` or `BulletImpactEvent`.
- **Aim.** Iron's Arms trusts the client's fire direction. We clamp it to the server-side look in
  combat zones.
- **Readability.** Iron's Arms bullets are fast streaks. Enemy projectiles are slow, glowing orbs
  in the colour language, so they read differently. Our own guns stay teal.

### 2.3 Other weapons (our own)

| Weapon | Kind | Notes |
|---|---|---|
| **Blade** | Melee | M1 Blade: 3-hit combo, cleave, rising slash. Duelist start |
| **Chakram** | Thrown | Returns to you. You can't throw again until you catch it, and catching it mid-air resets its cooldown. Bounces off walls once. Thrower start |
| **Gauntlets** | Melee | Fast punches; RMB parry reflects purple, staggers on a perfect time |
| **Hammer** | Melee | Slow; slam sends a shockwave along the ground |

Melee and thrown weapons are found in runs like guns. They never use ammo.

**Offhand shield: Content Filter** (Rare, and the Sentinel's start item).
- An offhand item. Hold RMB to raise it (vanilla shield rule: it only works when the main-hand item
  has no RMB action of its own). So it pairs with most guns, the Chakram and scrolls, but not with the
  Blade or Repeater. That trade-off is part of the build.
- Blocks enemy projectiles from the front. Each block drains its charge bar (the item bar); it refills
  over time and breaks for 5 s at zero.
- A block that lands within 0.3 s of raising is a **parry**: purple projectiles are reflected back at
  their shooter (rule 3), and any other projectile is deleted without draining charge.
- Rarer variants: *Moderation Layer* (wider arc), *Refusal* (parries also stagger), all Rare+.
- The Gauntlets keep their own melee parry. The Mirror Plate tool still handles beam routing and
  puzzle reflection.

### 2.4 Spells (items, no spell button)

To cast, you switch to a spell item and press LMB (RMB for an alt-cast where listed). There are three
kinds:

| Kind | Uses | Recharge | Role |
|---|---|---|---|
| **Wand** | Unlimited | Short cooldown per wand (vanilla item cooldown, shown as the hotbar sweep) | Spell "guns": your main attack if you build Mage |
| **Spellbook** | 1–3 charges | Charges refill on room clear (shown as the item bar) | Big, swingy spells you save for a bad room |
| **Scroll** | Single use, stacks to 16 | None | Cheap panic or utility buttons, mostly from shops and chests |

Every wand and book casts **one** spell. Each spell belongs to a **school** that is one of the four
status families (Ignite, Shock, Frost, Echo), or none. Items can boost a school ("Frost spells +1
charge"). Cast types are Instant, Wind-up (short, player-side telegraph) and Channel (hold LMB; it
ticks and slows you).

| Spell item | Kind | School | Cast | Effect |
|---|---|---|---|---|
| **Spark Wand** | Wand | Shock | Instant, 0.35 s | Seeking sparks; 15% chain to a second enemy. Mage start |
| **Ember Wand** | Wand | Ignite | Instant, 1 s | Firebolt that ignites and splashes small fire |
| **Frost Wand** | Wand | Frost | Instant, 1.2 s | Cone of 5 ice shards; frosted enemies slow |
| **Echo Wand** | Wand | Echo | Instant, 1.5 s | Orb that repeats its hit 1 s later |
| **Static Wand** | Wand | Shock | Channel | Arcs to up to 3 enemies while held; you move at 60% |
| **Book of Cold Storage** | Book, 1 | Frost | Instant | Freezes every enemy projectile in the room for 2 s, then they shatter |
| **Book of Fork Bomb** | Book, 2 | Echo | Wind-up | An orb that splits into 2, then 4, then 8 small explosions |
| **Book of Turrets** | Book, 2 | Echo | Instant | Deploys a turret that copies your on-hit effects at 30% |
| **Book of Decoys** | Book, 2 | — | Instant | A copy of you that enemies target for 4 s, then explodes |
| **Book of Firewall** | Book, 3 | Ignite | Wind-up | A short wall of fire that blocks orange projectiles and burns walkers |
| **Scroll of Pulse** | Scroll | — | Instant | Knockback ring, clears orange projectiles near you |
| **Scroll of Snapshot** | Scroll | Echo | Instant | Marks your position and HP; after 4 s you snap back to both |
| **Scroll of Overclock** | Scroll | — | Instant | 5 s of +50% attack speed and reload speed |
| **Scroll of Garbage Collect** | Scroll | — | Instant | Pulls in every Token and ammo pickup in the room; heals 1 HP (half a heart) per 5 enemy projectiles deleted within 6 blocks, up to 4 HP |
| **Scroll of Interrupt** | Scroll | — | Instant | Our "blank", §2.6 |

Core movement (jumps, slam, wall kick, leap) is **not** an item: it's input combos (§2.5), so you
never swap items to dodge. Extra mobility can be an item, though, such as a Blink scroll or the
Glider, because that's traversal or a panic button rather than your dodge.

### 2.5 Movement: input combos and Zelda-style upgrades (decided 2026-11-16)

No movement key and no Armory pick. Everyone always has **Double Jump**. The other moves are
**dungeon items found during the run**, Zelda style: once found, they're yours for the rest of the run,
and later rooms are built around them.

| Move | Input | Effect | How you get it |
|---|---|---|---|
| **Double Jump** | Space in the air | Second jump | Always |
| **Slam** | Press sneak in the air, at least 2 blocks up | Fast drop; the shockwave scales with fall height. Breaks cracked floors | Upgrade |
| **Wall Kick** | Space in the air while touching a wall | Kick off away from the wall, brief slow-fall. Doesn't use up the air jump | Upgrade |
| **Leap** | Jump while sneaking, on the ground | Forward lunge; damages on landing. Clears long gaps | Upgrade |
| **Glide** | Hold the **Glider** item (main or offhand), hold Space while falling | Slow fall, steerable; you can still fire one-handed weapons | Item (Uncommon loot) |

**Upgrades (Slam, Wall Kick, Leap).**
- Each Act 1 layer has one **big chest** on the main path holding that layer's upgrade. The order is
  random per run, so 3 layers give all 3.
- An upgrade is **party-wide**: when one player opens the big chest, everyone gets it, with a title
  card naming the move and its input. This keeps rooms gated on it fair in co-op.
- Not an inventory item, so it can't be dropped, lost or stolen by the Rebalance. It's run state
  (`run` module), undone on exit like everything else.
- Rooms after the big chest may require it (`"requires": ["slam"]`). Before it, only shortcuts and
  secrets may use it. Same rules as tools (ROOMS §3).
- Layers 4–5 assume all three.

**Glider and other mobility items** are ordinary loot: the Glider, a *Scroll of Blink* (short
teleport in the look direction), and the Hookshot (§2.7). They're never required on the main path
unless the layer gave them.

Open for playtest: Leap on sneak + jump may misfire for players who sneak to a ledge and then jump.
If it does, move Leap to "jump right after a sprint-sneak tap".

### 2.6 Interrupt (our "blank", a scroll)

The **Scroll of Interrupt** is a consumable panic button. It deletes every enemy projectile in the
room (all colours) and pushes nearby enemies back. It deals no damage.
- It is an ordinary scroll, used by switching to it like any item. Minecraft players already swap
  items under pressure, so there's no dedicated key.
- Every class starts with 1. Claude hands each player 1 more at the start of every layer ("in case you
  need a break"). Shops sell more, and they are an uncommon chest roll.
- It is why "no dodge roll" (rule 6) can stay true while patterns get denser.
- An Interrupt also resets timed puzzle hazards.

### 2.7 Tools (Zelda layer — the Director gives one per Act 1 layer, shared by the party)

Tools are **items** (decided 2026-11-16). When the Director gives the party a tool, every player gets
their own copy. You hold it in the hotbar or offhand and use it with LMB/RMB like anything else.
Tool items can't be dropped or traded and are restored if lost, so a tool-gated room can never
soft-lock.

| Tool (item) | How you use it | Combat use | Puzzle use |
|---|---|---|---|
| **Hookshot** (was Grapple Line) | RMB fires; hits an anchor or enemy and pulls | Pull yourself to enemies, rip shields off | Anchor points, pulling levers and blocks |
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

The layout generator only places tool-gated puzzles for tools the party owns.

### 2.7a Tool Use and physics objects (decided 2026-11-20)

Our take on the physics-manipulator tool from classic physics shooters. It's built on Sable
(TECH §1, [research/SABLE.md](research/SABLE.md)) and is the tool behind the **physics route**:
when the Director gives Tool Use, that layer's tool-gated rooms come from the physics pool.

**Grab (*call*): hold RMB.**
- Range is 8 blocks. It only grabs bodies tagged `killclaude:grabbable`: crates, barrels, Weight
  Cubes, debris, room props.
- Never platforms, never fixed or kinematic parts, never players or enemies.
- The held object floats 2.5 blocks in front of you, pulled there by a spring force rather than
  teleported. It still collides, so it can't pass through walls and can be knocked out of your grip.
- Mass limit: up to 1.0 cube-mass lifts freely, up to 3.0 drags along the floor, anything heavier
  won't move.
- Two players grabbing the same object add their pull. Heavy co-op lifts are possible, and a solo
  route always exists (ROOMS §4 rule 6).
- Holding is the vanilla "use item" duration. Nothing new needs to be networked; the hold point is
  computed on the server.

**Launch (*return*): LMB while holding.**
- One impulse along your look direction, with a 0.6 s cooldown shown on the hotbar as the vanilla
  item cooldown.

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

**Other tools on physics bodies.**
- Hookshot: pulls light bodies toward you, or pulls you toward heavy ones.
- Charge Cell: its explosion applies a radial impulse.
- Mirror Plate: doesn't interact.

**Act 2 corruption (Petty Claude).** Sometimes Tool Use hallucinates a call. The
object you launch is swapped for another loose object in the room. That's rare, telegraphed with a
glitch sound, and never used in a room where it could soft-lock the puzzle.

### 2.8 Loot flow and synergies

- **Loot.** Chests (still per-player picks) roll a weapon (gun, melee or thrown), a spell item, a gun
  modifier, a passive item, an accessory, an armour piece or an offhand item. They also hold
  vanilla-plus extras: food, healing items, ammo, scrolls. Target per Act 1 layer: 2 weapons, 1–2 spell items, 2–3 modifiers,
  4–6 passives, plus shop stock. Everything joins the Logbook and the Challenge Board unlock pool.
- **Synergies.** Specific named pairs get a bonus and a "Synergy!" pop on pickup:
  - Rubber Duck + Rubber Duck Launcher: the ducks taunt.
  - Chain of Thought + Static Wand: +1 arc.
  - Recursion + Kernel Panic: the grenade explodes three times.
  - Chakram + Ricochet Policy: two extra bounces.

  Target: about one synergy per weapon.

### 2.9 Survival layer: hunger, healing, armour, accessories (decided 2026-11-16)

**Hunger is fully on in runs.** Vanilla food bar, exhaustion from sprinting and jumping, natural regen
when fed, starving when empty. Food is a resource you manage, CTM style. Our damage type keeps
`exhaustion: 0`, so getting hit doesn't drain hunger; moving and fighting do. At 20 HP, vanilla regen
is vanilla-strength again (half a heart per step). That's a lot stronger relative to max HP than it was
at 100 HP. Watch it in playtests; if fights get topped up mid-room, slow regen in combat zones, not
food. The goal is still that regen tops you up between rooms, not mid-fight.

**Food** drops from chests, some enemies and shops: vanilla food, plus a few of our own named foods
(e.g. *Cold Brew*: food + 10 s of +10% move speed; *Leftover Pizza*: big saturation, slow to eat).

**Healing items replace potions.** Vanilla potions never appear in run loot. Brewing isn't possible
in runs, and outside potions are stashed at the Gate. Instead:

| Item | Use | Effect |
|---|---|---|
| **Hotfix** | Instant (0.5 s use) | Heal 5 HP (2.5 hearts) |
| **Patch** | 1 s use | Heal 8 HP (4 hearts) over 8 s. Stops if you're hit by an orange projectile |
| **Rollback** | Instant | Restore the HP you lost in the last 3 s |
| **Hot Reload** | Instant | Heal 3 HP and refill the held gun's magazine |
| **Golden Apple** (vanilla) | Eat | Rare; vanilla regen + absorption, as in survival |

Healing items stack to 8. They come from chests, shops and the Guardian, and there's a room-clear
heal tick. Revive and death rules are unchanged.

**Armour slots are used.** Armour is run loot:
- **Vanilla armour** (leather to diamond) found early. Armour points convert to our `DAMAGE_REDUCTION`
  (first guess: 2% per point, so full diamond = 40%; the pipeline caps total reduction at 90%).
  Toughness and enchantments do nothing in runs; our damage type bypasses vanilla armour maths.
- **Our armour sets** (Uncommon+), with points plus a stat line and a 2/4-piece set bonus.
  Examples: *Sandbox Set* (statuses on you last half as long; 4-piece: immune to the first status each
  room), *Overclocked Set* (+attack speed; 4-piece: kills refund 0.5 s of wand cooldowns), *Legacy Set*
  (heavy, high armour, −move speed; 4-piece: knockback immunity).

**Accessories: passive defence, carried in your inventory.** Necklaces, bracelets and rings work
from **anywhere in your inventory**. No equipment slots, no Curios. Carrying is wearing.

| Accessory | Kind | Rarity | Effect |
|---|---|---|---|
| **Checksum Ring** | Ring | Common | +6% damage reduction |
| **Redundancy Ring** | Ring | Common | +1 heart (2 max HP) |
| **Rate Limit Bracelet** | Bracelet | Common | Taking more than 6 damage (3 hearts) in 1 s: the excess is halved |
| **Sandbox Bracelet** | Bracelet | Uncommon | Statuses on you last 40% shorter |
| **Firewall Bracelet** | Bracelet | Uncommon | Orange projectiles deal 15% less |
| **Heartbeat Pendant** | Necklace | Uncommon | After 5 s without being hit, regen 1 HP (half a heart) every 10 s |
| **Failover Necklace** | Necklace | Rare | Once per room, a lethal hit leaves you at 1 HP instead |
| **Warm Standby Locket** | Necklace | Rare | The room-clear heal tick is doubled |

Rules:
- Duplicates stack with diminishing returns: each extra copy of the same accessory gives 70% of the one
  before. Total damage reduction is still capped by the pipeline.
- Because inventory space is the only limit, carrying ten rings is a choice that costs ten slots.
- In co-op you can hand an accessory to a teammate. Loot is still per-player, but giving is allowed.
- The Rebalance (fake-out) can take an accessory, and Claude wears it in the boss fight.

**Claude's call, veto at playtest:** all passive items in §3 follow the same rule: they're physical
items that work from anywhere in your inventory, and stacks of the same item are RoR2 stacking.
Accessories are just the defensive part of that pool, with jewellery looks.

### 2.10 Max HP: heart containers (decided 2026-11-16)

This is the only levelling in a run. There's no XP and no stat points. It's Zelda heart containers.

- **Start:** 10 hearts (vanilla 20 HP).
- **Heart Container:** +2 hearts, and heals you to full when used. This is a consumable item: right-click
  to use. It's an item, not an instant pickup, so in co-op it can be handed to the teammate who needs it.
- **Heart Piece:** collect 4 and they combine into a container. Usually hidden in CTM-style secret
  chests, so exploring pays off.
- **Sources per layer:**
  - each Guardian drops 1 container;
  - about 1 Heart Piece is hidden per layer;
  - a shop sometimes sells a container at a steep Token price.
- **Expected curve:** 5 Guardians plus about 1 container from pieces gives about 22 hearts (2 rows and
  a bit) at the boss. Three full rows (30 hearts) needs a lucky run: shop containers, Redundancy Rings,
  every piece found. Past three rows should be rare and feel like a story.
- Max HP is per run. It's stashed and restored like the rest of survival state on exit.
- Enemy damage is tuned against this curve. Layer N enemies assume about 10 + 2(N−1) hearts, since the Guardian's container comes at the end of the layer.

## 3. Items (passives)

Passive items are physical inventory items: carry it and it works (§2.9).

Triggers: on-hit, on-crit, on-kill, on-shot, on-reload, on-empty, on-cast, on-jump/land, on-damage-taken,
on-room-clear. Items reach guns through Iron's Arms gun attributes and shot events (§2.2), so every
item works with every gun.
Four status families that items push you into:

- **Ignite** — damage over time, spreads on kill. Wide and slow.
- **Shock** — chains between nearby enemies. Great with fast weapons.
- **Frost** — slows; frozen enemies shatter for % max HP. Great with heavy hits.
- **Echo** — things happen twice. Scales spells and tools.

Plus two cross-cutting themes: **Airborne** (bonuses while off the ground) and **Minions**.

### Sample pool
| Rarity | Item | Effect |
|---|---|---|
| Common | Extra Tokens | +1 heart (2 max HP) |
| Common | Low Latency | +10% attack speed |
| Common | Autocomplete | Every 4th hit fires a free bolt at the nearest enemy |
| Common | Stack Trace | Enemies you hit are marked: +10% damage from all sources |
| Common | Rubber Duck | When hit, drop a duck that taunts enemies for 3 s |
| Common | Warm Cache | Kills take 0.5 s off every wand cooldown |
| Common | Lazy Loading | Reload 30% faster |
| Common | Bigger Context | +50% magazine size |
| Uncommon | Chain of Thought | Shock chains to +1 extra enemy |
| Uncommon | Fine-Tune | Repeated hits on one enemy ramp damage up to +40% |
| Uncommon | Overfit | +50% damage to the last enemy type you killed, −10% to others |
| Uncommon | Air Gap | +20% damage and 15% damage reduction while airborne |
| Uncommon | Fork | On kill, 20% chance your projectiles split in two for 3 s |
| Uncommon | Gradient Descent | Landing deals damage that scales with fall distance |
| Uncommon | Retry | 15% chance a shot uses no ammo |
| Uncommon | Ricochet Policy | Your projectiles (and Chakram) bounce once more off walls |
| Rare | Recursion | Spell casts have a 15% chance to trigger again (Echo) |
| Rare | Last Token | The last shot in a magazine deals triple damage |
| Rare | Attention Head | An orb that fires at whatever you are looking at |
| Rare | Zero-Shot | First hit on a full-HP enemy always crits |
| Rare | Backprop | Stores 30% of damage taken, releases it on your next spell |
| Legendary | System Prompt | Choose one rule for the run, e.g. "My crits ignite" or "My jumps shock" |
| Legendary | Second Opinion | Your tool is used twice |
| Legendary | Bottomless Context | Spellbooks gain +1 charge; scrolls have a 25% chance not to be used up |
| Legendary | Ensemble | When you fire a gun, every other gun in your hotbar fires one free shot at 25% damage |
| Cursed | Rate Limit | +80% damage, but all cooldowns are shared |
| Cursed | Hallucination | Double chest loot, but some chests are mimics |
| Cursed | Temperature 2.0 | Every hit rolls 0–300% damage |

Cursed items only come from Claude's deals. Target for v1: ~60 items, 20 in the starting pool, the rest unlocked.

## 4. Enemies

All are constructs with custom animated models (GeckoLib). Each teaches one idea.

**Art style:** blocky and vanilla-like, in the spirit of Minecraft Dungeons: cuboid parts, 16px-per-block
texture density, a limited palette per layer, emissive accents in the projectile colour language.
They should look like they belong next to vanilla mobs.

| Enemy | Behaviour | Teaches |
|---|---|---|
| **Token** | Small swarmers, weak melee | Area damage |
| **Cursor** | Blinks; paints a line telegraph, then fires along it | Sidestep |
| **Autocomplete** | Fires where you are *going* to be | Change direction |
| **Linter** | Front shield, slow advance, blue ground wave | Flank, jump |
| **Crawler** | Wall-climbing, leaves slowing web | Verticality |
| **Spinner** | Stationary, rotating spiral of orange shots | Find the gap |
| **Daemon** | Buffs nearby enemies until killed | Target priority |
| **Captcha** | Invulnerable until its three lit panels are hit in order | Aim under pressure |
| **Hallucination** (Act 2) | Fake copies of real enemies, die in one hit, real damage | Phase Lens, attention |
| **Guardrail** (Act 2) | Raises walls that cut the room | Repositioning |

Elites get one affix: Ignited, Shocking, Frozen, Echoing (attacks twice), Verbose (extra projectiles).

### Guardians (layer mini-bosses)
1. **The Tutorial** — a cheerful construct that announces each attack before doing it. Then stops announcing.
2. **The Compiler** — arena of pistons; it rebuilds the floor between phases.
3. **The Curator** — fights from inside paintings; reflect its purple shots through the right frame.
4. **The Regression** — the Act 1 Guardians' attacks, mixed.
5. **The Gatekeeper** — a wall of guardrails; the fight is breaking through.

## 5. The Claude fight

- **Boss form (v1, will be iterated):** a tall blocky figure with a floating monitor for a head showing a
  simple face, two detached hands that hover and do the attacks, and a body of stacked server-rack blocks.
  The face is friendly in Phase 1 and glitches as the fight goes on.
- **Phase 1 — "I'm happy to help."** Claude as a large terminal-faced avatar. Clean, fair patterns: rings, spirals, aimed bursts. He narrates in chat.
- **Phase 2 — The Rebalance returns.** He uses the items and weapons he stole, translated into his own slow, telegraphed patterns. If he took your Chain of Thought, his shots chain between players. The Director picks 2–3 that counter the party.
- **Phase 3 — Context Window.** The arena shrinks as outer tiles are "forgotten". He repeats players' own chat lines from earlier in the run.
- **Finisher.** At 1 HP he asks in chat: *"Are you sure?"* — mirroring the invitation. Any player typing yes lands the final blow.

## 6. Tuning targets (first pass)

- Time to kill a Token: 1–2 hits. A Linter: ~5 s. A Guardian: 60–90 s. Claude: 6–8 min.
- A player should be picking up an item every 60–90 s, and a new weapon or spell item every ~4 min.
- By the fake-out a build should have ~12 items, 4–6 weapons/spell items, a few modifiers and one clear identity.

## 7. Build order for playtesting

1. Blade + Repeater, Double Jump, Token / Cursor / Spinner, HUD, a flat test arena. *(M1, done)*
2. Add hit-stop, damage numbers, projectile colour language. Playtest until this alone is fun.
3. Iron's Arms integration, classes, Chakram, wands/books/scrolls, Interrupt, the Slam / Wall Kick / Leap
   combos and heart containers (M1b, see TECH_ARCHITECTURE §9).
3a. Sable physics: Tool Use, physics Weight Cube and crates, moving platforms in the arena (M1c).
4. Then items, then everything else.
