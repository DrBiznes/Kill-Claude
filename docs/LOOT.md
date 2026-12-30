# Loot, money and difficulty

Asked for by the user 2026-12-27. This page owns the numbers; they live in `director/Economy.java`, so change both
together. Raised after playtest six; james has not played these yet.

## The idea

1. **You earn in the branches and spend in the main area.** Branches hold no item or weapon chests.
2. **The main area is calm.** Nothing spawns there on its own. You choose the fights.
3. **You start with a few items.** One combat shrine near the start pays for about three small chests before the first
   branch. It works once, so it is a start and not an income.
4. **Nobody races for loot.** Every player pays for a chest and gets their own roll from it, and collects their own coins.

## Chests

They cost Tokens, show their price, and stand at spots the level lists. Everyone pays for themselves and has loot of their own in there. What each kind gives and how it opens: [CHESTS.md](CHESTS.md).

| Chest | Layer 1 | Layer 2 | Layer 3 | Layer 4 | How many on The Terraces |
|---|---|---|---|---|---|
| Small | 15 | 25 | 35 | 50 | 5 |
| Weapon | 35 | 55 | 80 | 120 | 2 |
| Medical | 15 | 25 | 35 | 50 | 1 |
| Large | 45 | 70 | 100 | 150 | 2 |
| Golden | 120 | 180 | 270 | 405 | 1 |

**Every price and every pay is half as much again on each further layer** ("Income" below; prices round to 5). A price never changes within a layer.
Risk of Rain 2 lets prices climb with its clock instead. Here you save up for one chest across a branch, so its price must still be the same when you come back.

**Ten chests stand in the open, at different spots each run** (james, 2026-12-27: "like in ror2 just have predetermined spots and they only spawn in a few spots each time"). A level lists at least three times as many spots, and the seed picks (`ChestDeal`).
- **Luck brings more:** one more chest for each point of the party's luck ([TIERS.md](TIERS.md) §3a), up to four, and a golden one in the open is likelier. What counts is the luck of whoever is there when the layer before is won: it goes along in the save (`Progress.luck`), so the layer deals the same chests whenever it is built again. Layer 1 has none.
- They stand at least 34 blocks apart as long as there are spots for it.
- Three of the five open spots nearest the combat shrine always hold small chests, and one of the three nearest the final fight a medical one.
- Of all chests one in six is large, one in five a weapon chest, about one in eight medical. Large ones get the harder spots first.
- **Secrets** (`site.secret`, ROOMS §2d) hold the best two: a golden and a large chest, at spots that take two different moves. Then one large chest in the open is golden in one run out of ten.
  A map without secrets for two moves puts its golden chest at a hidden spot.

**Your first chest always holds a Rare or Legendary weapon** if it is a small, weapon or large one. A golden one rolls its own and counts as the first, a medical one doesn't.
From the first playtest (2026-12-27): "I didn't get any cool weapons".

The **big chest** is something else: free, opened by the first wool. Each player chooses **one of three** from it: a movement item they lack, a Rare or Legendary weapon with its ammo, or a Rare or Legendary passive (COMBAT §2.5).

## The last boss

**Decided** (james, 2026-12-29): "the rewards from the layer final bosses should be better presented like in ror2 when you beat the layer boss it pops out of the
teleporter". Playtesters did not notice that the boss gave them anything, because it went straight into the pack. Only the final boss of a layer; a branch's boss gives the wool.

- **What:** for each player a weapon, a passive item and a Heart Container, at the better grade (`LootRolls.Source.EXAM`), once more for every Challenge of the Mountain.
- **How it comes** (`rooms/level/show/RewardShow`): three seconds after the win, when the title "Passed" has gone, it bursts out of the freed boss, one thing every 9 ticks, flies a high arc and lands on a ring
  5 blocks around it. One player's share lands toward them, a party's on a side each.
- **How it lies:** glowing, with a big picture of it turning over it, its name in its tier's colour (with the owner's name in a party), under a shaft of light of that
  colour. It can't be picked up for its first two seconds, so nobody takes it without seeing it. Only its owner can pick it
  up, by walking into it. It never despawns. Chat names what the boss left, and the locator bar shows "Your reward" before it shows the Keeper.
- **A Heart Container never waits for room.** Walked into with a full pack, or brought along with one, it is used at once (`RewardShow.usedAtOnce`). Anything else
  without room lies there until its owner makes room, by a swap or by using something up.
- **Nobody loses it.** The Keeper tells whoever asks to go on that theirs still lies there, and at the crossing whatever is left goes into its owner's pack. The same
  when the run is saved to come back to, when a player loses the connection, and before the ending, where no Keeper is asked.
- **Not done:** if the server stops between the win and the next save, what was not picked up is not in that save.

## The shop

Three things float over their stands with name and price, so here you choose what you pay for: a passive, a weapon
(with ammo if it is a gun) and a second passive, never the same one, at grade 2. The price follows the tier: a weapon 20, 35, 55 or 100, a passive 15, 20, 40 or 80, and more on later layers as chests do ([TIERS.md](TIERS.md) §4). The seed picks them, they
are the same for everyone, and **each player can buy two of the three** (**Decided**, james, 2026-12-29, as the locals' shop sells one; `Economy.shopMost`). Every stand says so under its price: "Buy 2 of these 3". Prices don't rise.
A stand empties when nobody in the party can buy it any more.
**The locals of each world run a second shop** with three set shelves, one purchase each: [LOCALS.md](LOCALS.md) §4. In the sums below it counts as one purchase of the average price.
Who stands behind the counter, the shelf put aside and the theme of the shelves: [SHOPKEEPERS.md](SHOPKEEPERS.md). It opens with the run. The sign on the counter: *Gift shop. Pick two. No returns.*

Later (M3): more goods, ammo refills, a Heart Container.

## The canteen

Asked for by the user after playtest two (2026-12-27): "every layer needs a cheap food shop, I run out of food too
quickly". A small stand with a striped awning near the start of every main area. The menu never changes, and anyone can
buy as often as they like.

| Meal | Price on layer 1 |
|---|---|
| Bread x4 | 15 |
| Steak x3 | 20 |
| Patch: one charge for your Hotfix | 15 |

It won't sell you a Patch you can't use.

**A helping costs what a small chest does, so you choose between them** (james, 2026-12-28: "food shops should cost more i dont really have to think about the tradeoff after doing one branch"). The prices are Claude's call.
Bread cost 3 before: in james's own runs one branch paid about 200, and 16 Tokens bought bread for the rest of the run. A branch uses up one to three helpings, 15 to 45 of its 200: on Meltdown, james ate 11 Bread in Moving Parts, ran out during the boss and died with about 500 Tokens unspent. "thats a fine way to die i didnt manage my food good".
So the price doesn't starve anybody, going in with too little does. **A new layer** calls `rooms/style/Canteen.build` with
its own `Look`; the game test `everyMapSellsFood` fails for a map without one.

## Shrines

| Shrine | What it does |
|---|---|
| **Shrine of Combat** | Three waves (threat 14) around it. Clearing them pays everyone 20 Tokens, about 60 with what the enemies drop. Once per layer |
| **Challenge of the Mountain** | The final fight gets harder and gives a second set of its reward. Once per layer, and only before that fight |
| **Weapon shrine** | Your weapon at this layer's version for 20 Tokens a version, or a random one for it: 15, 25 and 35 Tokens for a player's first three on a layer, then 100, 300, 900 (COMBAT §2.2a). In a party that plays with Greed the first three are 15, 35 and 55 ([MODIFIERS.md](MODIFIERS.md) §3) |
| **Trade-in machine** | A copy of the passive it shows for one of yours of the same tier, no Tokens (COMBAT §2.2b). Only in the playground so far |

What a used mountain shrine does to the stand-in exam: enemies as for one more player, and another elite in every wave.
A real boss reads `run.mountains()` and scales itself.

The loot of the last fight goes along into the next layer, also what nobody had the time to pick up. What was left lying in the layer before that fight stays there.

## Income

**One equation for all layers** (**Decided**, james, 2026-12-28: "have it scale with an equation so we just fake the higher number and only balance for the first layer"): everything earned and everything sold is
`layer 1 x 1.5 ^ (layer - 1)` (`Economy.MORE_PER_LAYER`). **Balance layer 1 only.** Whatever pays or costs Tokens goes through `Economy.pay` or `Economy.price`; a plain number is a mistake.
The numbers below are Claude's call.

**A finished branch pays 200, whatever it is made of** (`BRANCH_PAY`), so nobody picks one for its money, and a new branch needs no balancing.
**Where no boss is the big moment at the end, the wool is** (**Decided**, james, 2026-12-30: "the boss is the usual pay out system for our branches at the end the big reward", and the player should be "rewarded properly" for the Cold Storage branches without one). Such a branch still pays 200 in all. Its wool pays 150 of them, and its enemies share what the rooms and the coins on the way leave of the other 50 (`WOOL_ALONE`). In james's run of 2026-12-29 the Lighthouse's wool paid 116, and Slippery Slope paid 258 with the coins on its ice, which were on top.

| From | Tokens on layer 1 |
|---|---|
| The fights: coins from enemies | 4 for each threat of a fight's budget. A branch that is all fighting reaches the limit, and each of its enemies pays less |
| Each room cleared | 8 |
| Each Token stash, down a side route | 15 |
| The wool | Whatever is left of the 200, at least 45. With no boss: 150 at the Lighthouse, 137 on Slippery Slope, 123 on Gradient Descent |
| Coins lying on the way, as on a sled course's ice (`site.lying`) | 1 each. They count towards the 200 |

| Outside of branches | Tokens on layer 1 |
|---|---|
| Shrine of Combat | 20, and 56 in coins |
| A stash in the main area | 15 |
| The Sandbox's big chest | On the sand turtle's back, from the first wool on ([layers/sandbox/TURTLE.md](layers/sandbox/TURTLE.md)). The sand yacht's crates and their pay are gone |
| A smile, all five, the best catch | 3, 30 more, 8 |
| Claude's bets and his rules for a fight | 10 to 30, and 12 |

- **A fight's coins are fixed before it starts** and dealt out by health (`Battle.share`), at least one each. More enemies, from a party or the difficulty, share the same coins. A payday and a rival pay on top.
  In a party of four on layer 1 there can be more enemies than coins; then a branch pays up to 11% more.
- **Everyone has their own coins** (james after b6, 2026-12-29: "in multiplayer tokens shouldnt be shared they should be individual by default"). A kill drops its coins once for every player in the fight, and each sees and collects only
  theirs (`items/CoinEntity`): nobody's counter moves because a friend walked over a coin. A player more than 32 blocks from the kill is paid their part at once, and so is one whose coins are left in a chunk that unloads.
  Up to b6 there was one set of coins and a collected one paid the whole party, which read as a shared purse. **What a player earns is the same as before, so no price changed for it.** `ItemTuning.OWN_COINS = false` is the old way.
  Rooms, wool, stashes, shrines and bets pay every player as they did. A coin that is nobody's, such as the one an Evictor adds, still pays everyone.
- **An enemy nobody planned,** such as one that a boss calls, pays 1 (`STRAY_PAY`). By health, the bosses paid for being slow: in james's last run Moving Parts paid 330 before its wool, over 140 of it during the boss fight.
- **Luck** never touches prices or pay, only what is in a chest and how many there are ([TIERS.md](TIERS.md)).
- **Tokens stay behind when you go on to the next layer** (**Decided**, james, 2026-12-29): everybody starts a layer with none. Spend them before you talk to the Keeper, who says so
  when asked (GAME_DESIGN §2.3a). It never costs you the big thing, because on every layer one branch pays for anything that is sold, the golden chest too (`EconomyGameTests.oneBranchBuysAnything`).

### The sums

Two branches and the combat shrine should buy most of what a layer sells, and never everything. `EconomyGameTests.aLayerPaysForMostOfIt` works it out from the fights as they are bought, over 40 seeds, for one, two and four
players. It fails if a branch pays less than 95% or more than 115% of its 200 , or a layer less than 70% or more than 110% of what it sells. It writes each branch to the log: look for `[economy]`. Run it after changing a price, a pay or the number of chests.

| Alone, at the usual pace | The Terraces | The Sandbox | Cold Storage | The Cache |
|---|---|---|---|---|
| Combat shrine | 76 | 114 | 171 | 171 |
| One branch | 200 | 301 | 455 | 450 |
| **Earned,** with two branches | **506** | **738** | **1148** | **1071** |
| All chests, and the shop | 355 + 123 | 656 + 199 | 949 + 298 | 953 + 301 |
| So it pays for | 106% | 86% | 92% | 85% |

The shop counts as the two of its three things that a player may buy, at the average price, and the locals' as one. Until 2026-12-29 it counted all three: 156, 246, 370 and 374.

The later worlds sell more, not dearer: their secrets hold two chests on top of the ten in the open, and The Terraces has no secrets. Before the equation a branch paid 195, 254, 532 and 419.
It counts every coin as picked up and leaves out food (two helpings are 30 Tokens on layer 1), the weapon shrine, a third branch and what you bring along.

**Supply chests** in a branch give each player two Patches, plus ammo if they carry a gun or food if they don't.

## Difficulty

**Decided** (james, playtest four): levels to choose from, and Risk of Rain 2's curve "but a little faster", for a run of 30 to 45 minutes.
Kept from before (james, 2026-12-27): the clock runs only in the main area, so care in puzzles and jumps costs nothing.

**The levels** (`run/Temperature`). The host picks one before a run. A run keeps its own, also when it is left and continued.

| Temperature | How fast it gets harder | An enemy's hit |
|---|---|---|
| **0.2, Chilled** (easy) | Half | x0.65 |
| **0.7, Toasty** (normal) | x1 | x1 |
| **1.0, Meltdown** (hard) | One and a half | x1.25 |

james asked for "cool names like ror2" (2026-12-27); these are **Claude's call**. The hint on each button also says easy, normal or hard.

The world remembers the choice for the next run. Set on the start screen at the hub's gate (HUB §8a), and with
**Temperature** on the playground's PLAY A RUN board. The dial in the workshop, when it is built, calls `Temperature.choose` too.

**The number** (`Economy.difficulty`): `(1 + pace x (0.08 x branches + 0.025 x minutes in the main area)) x 1.15 ^ layers behind you`, from 1 to 2.5.
Branches and minutes count over the whole run. A branch is finished when its wool is taken. Reviving costs nothing.

**What it does:**
- Fights get that many times the enemies.
- All of the rise goes into enemy health (80% until 2026-12-29: a weapon's version is worth 25% now, and health has to keep up with it, [TIERS](TIERS.md) §2a). 40% goes into boss health, so that a boss stays about as long as it is fun.
- 40% goes into how hard enemies and bosses hit, times the level's own factor. It is applied in one place (`RunManager`, `ON_HIT`).
- Attack warnings never get faster.

**A run of 40 minutes,** worked out, not played: ten minutes a layer, four of them in the main area, two branches in each. Health and hits are what one enemy's are multiplied by.

| At the end of | Chilled: number, health, hits | Toasty | Meltdown |
|---|---|---|---|
| The start | 1.00, 1.00, 0.65 | 1.00, 1.00, 1.00 | 1.00, 1.00, 1.25 |
| Layer 1, 10 min | 1.13, 1.13, 0.68 | 1.26, 1.26, 1.10 | 1.39, 1.39, 1.45 |
| Layer 2, 20 min | 1.45, 1.45, 0.77 | 1.75, 1.75, 1.30 | 2.05, 2.05, 1.77 |
| Layer 3, 30 min | 1.84, 1.84, 0.87 | 2.35, 2.35, 1.54 | **2.50,** 2.50, 2.00 |
| Layer 4, 40 min | 2.31, 2.31, 0.99 | **2.50,** 2.50, 1.60 | 2.50, 2.50, 2.00 |

**Risk of Rain 2, for comparison.** Alone: `(1 + 0.0506 x level x minutes) x 1.15 ^ stages`, with the level 1, 2 or 3 for Drizzle, Rainstorm and Monsoon. An enemy's level is
`1 + (that - 1) / 0.33`, and each level adds 30% health and 20% damage. Worked out for an hour with a stage every 12 minutes:

| Minute | Drizzle: health, damage | Rainstorm | Monsoon |
|---|---|---|---|
| 15 | 1.9, 1.6 | 2.7, 2.1 | 3.5, 2.7 |
| 30 | 3.1, 2.4 | 4.9, 3.6 | 6.8, 4.8 |
| 45 | 4.6, 3.4 | 7.8, 5.5 | 10.9, 7.6 |
| 60 | 7.5, 5.3 | 13.0, 9.0 | 18.6, 12.7 |

- **The same:** the form of the formula, the 1.15 for each layer, the paces of the three levels (half, one, one and a half), and that they all start alike.
- **Faster:** of the way to the top, Rainstorm has gone 14%, 33% and 56% after a quarter, half and three quarters of its hour. Our Toasty has gone 17%, 50% and 90% of its forty minutes.
- **Much flatter at the top, on purpose:** their players gain levels too, with more health and damage each time, and pile up far more items. Ours have 20 health and no levels.
- **Different:** Drizzle also heals faster and takes 38% less damage, Monsoon heals 40% slower. Ours changes only how hard enemies hit, because healing is being redone.
- **Sources:** the wikis' pages on difficulty ([Fextralife](https://riskofrain2.wiki.fextralife.com/Difficulty), [Fandom](https://riskofrain2.fandom.com/wiki/Difficulty), [wiki.gg](https://riskofrain2.wiki.gg/wiki/Difficulty)) and
  [levels](https://riskofrain2.fandom.com/wiki/Level), read through a search, not opened. They are made by fans. How long a usual run takes there is james's figure; no source gave one.

**Not known yet:** only layer 1 exists, so everything after it is arithmetic. A robot that can't die won on all three levels, which shows that nothing breaks, not that it is fair.

## For levels

| Call on `Site` | |
|---|---|
| `lootChest(id, x, y, z, facing, reach)` | `PLAIN`, `DETOUR` or `HIDDEN`. Have at least 30, on flat ground 5 × 5 facing where players come from (the check finds those without room for a big chest or without room in front), five plain ones near the combat shrine and one hidden |
| `secret(id, x, y, z, facing, move)` | A chest spot only that move leads to. At least two, for two different moves |
| `combatShrine(id, x, y, z, facing, spawns)` | About nine spawns in a ring, a third of them in the air |
| `mountainShrine(id, x, y, z, facing)` | Both shrines are three blocks wide and deep: flat ground 5 × 5, nothing within one block, two free in front |
| `Halls.weaponShrine(site, s, x, feet, z, faces, floor)` | Seven wide, three deep, five free above. Paves its own strip |
| `supply(id, x, y, z, facing[, kind])` | `SUPPLY` (the default) or `MONEY`, a Token stash |
| `meal(id, x, y, z, meal)` | One dish of a canteen. `Canteen.build` places all three |
| `clerk(trade, x, y, z, faces, reach)` | Where the shopkeeper stands, and how far he may step to each side. Every shop needs one; the canteen brings its own |
| `LocalStall.build(...)`, `local(...)` | The locals and their shop ([LOCALS.md](LOCALS.md) §6) |
| `goods(id, x, y, z, kind)` | One stand of a shop. The level picks the kind of thing, the seed picks which |

The position is the empty block the thing stands in. `LevelChecks` makes sure that it is open, has a floor and can be
reached. `rooms/content/onboarding/Finds` has helpers for paving a shrine and placing its spawns. Stashes are drawn by
`art/blocks/loot_blocks.py`, chests and shrines are models ([CHESTS.md](CHESTS.md) §5).
