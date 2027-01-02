# Loot, money and difficulty

Asked for by the user 2026-12-27. This page owns the numbers; they live in `director/Economy.java`, so change both
together. Rebalanced for 0.2.2 (james, 2026-12-30); james has not played these yet.

## The idea

1. **You earn in the branches and spend in the main area.** Branches hold no item or weapon chests.
2. **The main area is calm.** Nothing spawns there on its own. You choose the fights.
3. **You start with a few items.** One combat shrine near the start pays for the three small chests beside it before the first
   branch. It works once, so it is a start and not an income.
4. **Nobody races for loot.** Every player pays for a chest and gets their own roll from it, and collects their own coins.
5. **A layer is bought out only with all of it** (james, 2026-12-30: "it should be difficult to buy every chest on a layer without doing all three branches and the shrine of combat").
   Two branches leave the golden chest shut. The third pays for it, and makes everything after it harder: that is the choice ("The sums").

## Chests

They cost Tokens, show their price, and stand at spots the level lists. Everyone pays for themselves and has loot of their own in there. What each kind gives and how it opens: [CHESTS.md](CHESTS.md).

| Chest | Layer 1 | Layer 2 | Layer 3 | Layer 4 | On every layer | Until 0.2.2: layer 1, and how many |
|---|---|---|---|---|---|---|
| Small | 25 | 40 | 55 | 85 | 9, or 8 beside a second weapon chest | 15, and 4 or 5 |
| Weapon | 55 | 85 | 125 | 185 | 1, or 2 in a third of runs | 35, and 2 |
| Medical | 25 | 40 | 55 | 85 | 1 | 15, and 1 |
| Large | 75 | 115 | 170 | 255 | 2 | 45, and 2 or 3 |
| Golden | 190 | 285 | 430 | 640 | 1 | 120, and 1 |

**Every price and every pay is half as much again on each further layer** ("Income" below; prices round to 5). A price never changes within a layer.
Risk of Rain 2 lets prices climb with its clock instead. Here you save up for one chest across a branch, so its price must still be the same when you come back.

**Fourteen chests on every layer, at different spots each run** (james, 2026-12-27: "like in ror2 just have predetermined spots and they only spawn in a few spots each time"). A level lists at least twice as many spots, and the seed picks (`ChestDeal`).
- **Nine of the fourteen are small** (james, 2026-12-30: "too many rare chests on each layer right now", "more common and uncommon items should be received"). Before, half of a layer's chests were weapon, large or golden ones; now five in fourteen are.
- **Weapons are in weapon chests only** (james, 2026-12-30: "move weapons and utilities out of the normal chest item pool", "we want people mostly collecting the items"). A small, large or golden chest holds passives.
  Every layer has one weapon chest, and in about a third of runs a second one stands where a small chest would (`Economy.SECOND_WEAPON_CHEST`). Never three, and never at a spot of its own.
  Utility items are in a branch's supply chests ([CHESTS.md](CHESTS.md) §2).
- **Every layer has the same chests, so every layer costs the same to buy out:** 645 Tokens on layer 1, 675 with a second weapon chest. A new map needs no balancing for it.
- **Each world has one shrine spot,** and the seed puts a Shrine of Chance or a Copy Press on it, never both ("Shrines" below). It takes no chest's place.
- **Luck brings more:** one more chest for each point of the party's luck ([TIERS.md](TIERS.md) §3a), up to four, and a golden one in the open is likelier. What counts is the luck of whoever is there when the layer before is won: it goes along in the save (`Progress.luck`), so the layer deals the same chests whenever it is built again. Layer 1 has none.
- They stand at least 34 blocks apart as long as there are spots for it.
- Three of the five open spots nearest the combat shrine always hold small chests, and one of the three nearest the final fight a medical one.
- **Secrets** (`site.secret`, ROOMS §2d) hold the best two: the golden and one of the large chests, at spots that take two different moves. Then the large chest in the open is golden in one run out of twenty.
  A map without secrets for two moves puts its golden chest at a hidden spot and both large ones at the hardest spots left.

**The weapon chest comes in three rarities** (**Decided**, james, 2026-12-31: "it would be nice if the weapon chest could have different rarities it could spawn as too and be more likely to spawn as a red weapon chest in the later layers", then "build it" with these odds and one price). Each weapon chest a layer deals is one of them, and it shows which before you pay: its name in its colour up close, its light from far off.

| Weapon chest | Light | What's in it | Layer 1 | Layer 2 | Layer 3 and after |
|---|---|---|---|---|---|
| Ordinary | green (Uncommon) | two weapons, each Uncommon, or Rare 5 times in 100 on layer 1 and 20 after it | 92% | 75% | 60% |
| Rare | blue | a Rare, and an ordinary chest's weapon | 7.5% | 22% | 31% |
| Red | red (Legendary) | a Legendary, and an ordinary chest's weapon | 0.5% | 3% | 9% |

- **All three cost the same,** so a better one is a lucky find and the sums below hold.
- **This replaces "no chest promises a Rare or Legendary weapon"** (james, 2026-12-30: "rare and legendary weapons are supposed to be rare and legendary"): the promise is now rare instead. A red one is about as likely as a Legendary out of a weapon chest was.
- **The party's luck** raises both, as for the golden chest. The 5 and 20 in 100 are **Claude's call**.
- **Not done:** the three share one model, which is red, until each has its own (the Blockbench queue).
Until then a player's first chest of a run always held one, from the first playtest (2026-12-27): "I didn't get any cool weapons".

The **big chest** is something else: free, opened by the first wool. Each player chooses **one of three** from it: a movement item they lack, a Rare or Legendary weapon with its ammo, or a Rare or Legendary passive (COMBAT §2.5).

## The last boss

**Decided** (james, 2026-12-29): "the rewards from the layer final bosses should be better presented like in ror2 when you beat the layer boss it pops out of the
teleporter". Playtesters did not notice that the boss gave them anything, because it went straight into the pack. Only the final boss of a layer; a branch's boss gives the wool.

- **What:** for each player passive items and a Heart Container, at the better grade (`LootRolls.boss`), once more for every Challenge of the Mountain.
- **Passives first, a weapon seldom** (**Decided**, james, 2026-12-30: "layer final bosses should only reward one weapon at most sometimes no weapons and focus on reward our ror2 style items instead weapons should come from the shop or weapons chests on the layer usually"). Two passives, one of them Uncommon or better. About one time in three (`LootTuning.BOSS_WEAPON`, 35 in 100) a weapon comes with them; otherwise a third passive does. **Never two weapons,** also not with Challenges of the Mountain: the extra helpings are passives and containers.
- **A boss's weapon is a rarer one, more so later** (james: "they should be rarer weapons if coming from the bosses on later layers"): Uncommon or better on layer 1, Rare or better from layer 2 on, at the best grade's odds, so a Legendary is likeliest here on a late layer (`weapons/boss` in `WeaponLoot`). The numbers are **Claude's call**.
- **Until 0.2.3** it was always a weapon, a passive and a container.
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
(with ammo if it is a gun) and a second passive, never the same one, at grade 2. The price follows the tier: a weapon 25, 40, 65 or 120, a passive 20, 30, 50 or 100, and more on later layers as chests do ([TIERS.md](TIERS.md) §4). The seed picks them, they
are **different for each player** (**Decided**, james, 2026-12-30: "the random shop should be different for each person"), always **one weapon and no more** on a stand, and **each player can buy two of the three** (**Decided**, james, 2026-12-29, as the locals' shop sells one; `Economy.shopMost`). Every stand says so under its price: "Buy 2 of these 3". Prices don't rise.
A stand empties when nobody in the party can buy it any more.
- **Each player sees only their own three,** with their own prices; what you bought, or can't buy any more, disappears for you alone. A friend standing beside you sees other things on the same stands.
- **The same player finds the same things in the same run** (`SiteLoot.stock` with their id), whatever they carry, so a run that is left and continued keeps its shop. So it can offer a weapon you already carry (**Claude's call:** nothing more to save).
- Food and the locals' shelves are the same for everyone. The shopkeeper points at the seed's own goods, not at yours: **not done.**
- In code the entities over a stand carry a tag, and nobody else is told about them (`rooms/level/OnlyFor`).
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

**A helping costs a little less than a small chest, so you choose between them** (james, 2026-12-28: "food shops should cost more i dont really have to think about the tradeoff after doing one branch"). The prices are Claude's call.
They stayed where they were in 0.2.2 while chests got dearer (**Claude's call**): a layer's Tokens no longer buy everything, so every helping is already a chest left shut.
Bread cost 3 before: in james's own runs one branch paid about 200, and 16 Tokens bought bread for the rest of the run. A branch uses up one to three helpings, 15 to 45 of its 200: on Meltdown, james ate 11 Bread in Moving Parts, ran out during the boss and died with about 500 Tokens unspent. "thats a fine way to die i didnt manage my food good".
So the price doesn't starve anybody, going in with too little does. **A new layer** calls `rooms/style/Canteen.build` with
its own `Look`; the game test `everyMapSellsFood` fails for a map without one.

## Shrines

| Shrine | What it does |
|---|---|
| **Shrine of Combat** | Three waves (threat 14) around it. Clearing them pays everyone 25 Tokens, about 80 with what the enemies drop: the three small chests beside it. Once per layer |
| **Challenge of the Mountain** | The final fight gets harder and gives a second set of its reward. Once per layer, and only before that fight |
| **Weapon shrine** | Your weapon at this layer's version for 20 Tokens a version, or a random one for it: 15, 25 and 35 Tokens for a player's first three on a layer, then 100, 300, 900 (COMBAT §2.2a). In a party that plays with Greed the first three are 15, 35 and 55 ([MODIFIERS.md](MODIFIERS.md) §3) |
| **Shrine of Chance** | As in Risk of Rain 2 (james, 2026-12-30). One of the two things that can stand on the shrine spot. A try costs 20 Tokens, then 30, 40, 55: 1.4 times as much each time. 45 tries in 100 give nothing; the others a passive at the shop's odds (grade 2). After two items it has nothing left for you. Everyone has their own tries, prices and luck. The numbers are **Claude's call** (`Economy.CHANCE_*`) |
| **Copy Press** | The other thing on the shrine spot. A copy of the passive it shows for one of yours of the same tier, no Tokens. The deeper the layer, the better what it shows (COMBAT §2.2b) |

**The shrine spot** (james, 2027-01-01: one spot on each layer for both, and for other shrines later). The seed picks which stands there, half and half (`rooms/level/SpotShrines`; a new kind is one more value there). The maps mark it. A level authors it with `site.shrineSpot`, and `LevelChecks` keeps a 3 by 3 by 3 free with a row of floor in front. **It is out where you have to explore to find it, and so is the grove, on another side of the map** (james, 2027-01-02). Where exactly, and how it is dressed, is **Claude's call**:

| World | The spot, well out from where you arrive |
|---|---|
| The Terraces | A garden pavilion with red tile, out on the east side past the drop tower |
| The Sandbox | A beach umbrella and towel, in the far north-east of the tray |
| The Frontier | A card dealer's awning with a wheel of fortune, north-east in the badlands |
| Cold Storage | An ice shelter with soul lanterns, west of the middle of the globe |
| The Fine Print | A folded-paper roof with a ribbon bookmark and lanterns, up in the north-east of the page |

What a used mountain shrine does to the stand-in exam: enemies as for one more player, and another elite in every wave.
A real boss reads `run.mountains()` and scales itself.

The loot of the last fight goes along into the next layer, also what nobody had the time to pick up. What was left lying in the layer before that fight stays there.

## Income

**One equation for all layers** (**Decided**, james, 2026-12-28: "have it scale with an equation so we just fake the higher number and only balance for the first layer"): everything earned and everything sold is
`layer 1 x 1.5 ^ (layer - 1)` (`Economy.MORE_PER_LAYER`). **Balance layer 1 only.** Whatever pays or costs Tokens goes through `Economy.pay` or `Economy.price`; a plain number is a mistake.
The numbers below are Claude's call.

**A finished branch pays 200, whatever it is made of** (`BRANCH_PAY`), so nobody picks one for its money, and a new branch needs no balancing:

| From | Tokens on layer 1 |
|---|---|
| The fights: coins from enemies | 4 for each threat of a fight's budget. A branch that is all fighting reaches the limit, and each of its enemies pays less |
| Each room cleared | 8 |
| Each Token stash, down a side route | 15 |
| **The boss: its bounty** | Whatever is left of the 200 but 10, so at least 35. Paid the moment it falls |
| The wool | 10. In a branch without a boss, all that is left, at least 45: 150 at the Lighthouse, 137 on Slippery Slope, 123 on Gradient Descent (`Economy.WOOL_NO_BOSS`: the enemies there share only what is left under it) |
| Coins lying on the way, as on a sled course's ice (`site.lying`) | 1 each. They count towards the 200, with the stashes |

**A branch's boss pays a bounty** (james, 2026-12-30: "figuring out branch boss token drops or rewards", "it should be a big factor including the enemies in a branch"). Until 0.2.2 the end of a branch paid when the
wool was taken, and a boss gave nothing anybody saw. Now the boss hands over what its branch has left, in gold in the chat with a chime and a burst of sparks: "+93 Tokens: Boss bounty".
- **The less a branch has to fight on the way, the more its boss is worth:** 35 for the boss of Containment, whose rooms pay 108 in coins, and 106 for the Drop Tower's. On layer 3, 78 to 319. So the enemies and the boss
  of a branch are one sum, and neither can be farmed against the other.
- **The 200 stay** (**Decided**, james, 2026-12-30: "All branches can pay 200 that's fine"). A branch without a boss to kill, as The Lighthouse and the sled courses, pays the same 200 on finishing it ("regardless of if there's a boss you kill"): its wool pays what a bounty would have. A longer or harder branch pays no more: each finished branch makes the run harder by the same step, so each is worth the same, nobody picks one for its money, and a new one needs no balancing.
- A branch with two bosses pays half from each. One without a boss in the level's list (The Lighthouse, the sled courses, The Frontier's games) pays all of it with the wool, as before.
- **In code:** `Economy.bounty`, `Run.bossDown` from `LiveFights.finish`. What was paid is a fact of the place (`bounty`), so the wool pays the rest and no more, also after a save.

| Outside of branches | Tokens on layer 1 |
|---|---|
| Shrine of Combat | 25, and 56 in coins |
| A stash in the main area | 15 |
| The Sandbox's big chest | On the sand turtle's back, from the first wool on ([layers/sandbox/TURTLE.md](layers/sandbox/TURTLE.md)). The sand yacht's crates and their pay are gone |
| A smile, all five, the best catch | 3, 30 more, 8 |
| Claude's bets and his rules for a fight | 10 to 30, and 12 |
| A Carrot Cake eaten at the ranch | A tenth more of everything above and of what branches pay, for its player alone ([RANCH.md](RANCH.md) §3) |

- **A fight's coins are fixed before it starts** and dealt out by health (`Battle.share`), at least one each. More enemies, from a party or the difficulty, share the same coins. A payday and a rival pay on top.
  In a party of four on layer 1 there can be more enemies than coins; then a branch pays up to 11% more.
- **Everyone has their own coins** (james after b6, 2026-12-29: "in multiplayer tokens shouldnt be shared they should be individual by default"). A kill drops its coins once for every player in the fight, and each sees and collects only
  theirs (`items/CoinEntity`): nobody's counter moves because a friend walked over a coin. A player more than 32 blocks from the kill is paid their part at once, and so is one whose coins are left in a chunk that unloads.
  Up to b6 there was one set of coins and a collected one paid the whole party, which read as a shared purse. **What a player earns is the same as before, so no price changed for it.** `ItemTuning.OWN_COINS = false` is the old way.
  Rooms, wool, stashes, shrines and bets pay every player as they did. A coin that is nobody's still pays everyone.
- **An enemy nobody planned,** such as one that a boss calls, pays 1 (`STRAY_PAY`). By health, the bosses paid for being slow: in james's last run Moving Parts paid 330 before its wool, over 140 of it during the boss fight.
- **Luck** never touches prices or pay, only what is in a chest and how many there are ([TIERS.md](TIERS.md)).
- **Tokens stay behind when you go on to the next layer** (**Decided**, james, 2026-12-29): everybody starts a layer with none. Spend them before you talk to the Keeper, who says so
  when asked (GAME_DESIGN §2.3a). It never costs you the big thing, because on every layer one branch pays for anything that is sold, the golden chest too (`EconomyGameTests.oneBranchBuysAnything`).
- **A party changes nothing.** Everyone earns their own Tokens and pays for their own loot from every chest, so one player of four earns and spends what somebody alone does. More enemies come and share the same coins.
  There is no shared purse to choose; with the Greed modifier a chest is for one of them ([MODIFIERS.md](MODIFIERS.md) §3).

### The sums

**All three branches and the combat shrine buy every chest of a layer, with little to spare. Nothing less does.** (james, 2026-12-30.) The targets, for each player, in any party:

| What you did | Buys, of the layer's chests | Why |
|---|---|---|
| The shrine and one branch | A third to half (30 to 55%) | Enough to feel rich once |
| The shrine and two branches, the usual run | Four fifths at most (82%), and not all of them with Claude's bets on top | The golden chest stays shut |
| The shrine and all three | All of them, and at most 15% over | The third branch is what the golden chest costs |
| The same, against the chests and the shops | 95% at most | A purchase in a shop is a chest left shut |

- **The choice** (james: "a decision between time spent in a layer increasing the difficulty vs getting all chests and more powerful with the luck potential for a really good item"). A third branch is one more step
  of difficulty for the rest of the run, about 0.08 of 1.0 to 2.5, and the minutes it takes to walk to its door. It pays 200, about what the golden chest costs, and that chest is where a Legendary is likeliest ([TIERS.md](TIERS.md) §3b).
- **`EconomyGameTests.aLayerIsBoughtOutWithAllOfIt` fails if a world misses one of these,** for one, two and four players, over 40 seeds, and if a branch pays less than 95% or more than 115% of its 200. The sums are
  `director/LayerSums`, worked out from the fights as they are bought and the chests as they are dealt. The log has every world and branch: look for `[economy]`. Run it after changing a price, a pay, the number of chests, or after adding a branch or a world.
- **In the playground:** CHESTS, **What a layer pays**, says the same in the chat.

| For each player, alone or of four | The Terraces | The Sandbox | The Frontier | Cold Storage | The Fine Print |
|---|---|---|---|---|---|
| Combat shrine | 81 | 122 | 122 | 182 | 182 |
| Stashes in the main area | 30 | 23 | 0 | 68 | 0 |
| One branch | 200 | 301 | 300 | 450 | 450 |
| **Earned,** with all three | **711** | **1048** | **1022** | **1600** | **1532** |
| All chests | 645 | 1004 | 1004 | 1452 | 1471 |
| The shops | 133 | 223 | 202 | 356 | 350 |
| One branch buys, of the chests | 48% | 44% | 42% | 48% | 43% |
| Two | 79% | 74% | 72% | 79% | 74% |
| All three | 110% | 104% | 102% | 110% | 104% |
| All three, of the chests and the shops | 91% | 85% | 85% | 89% | 84% |

**Until 0.2.2** two branches bought everything, and the third was for nothing:

| Alone, before | The Terraces | The Sandbox | Cold Storage |
|---|---|---|---|
| Earned, with two branches, and with three | 506, 706 | 738, 1039 | 1139, 1589 |
| All chests, and the shop | 355 + 123 | 656 + 199 | 949 + 298 |
| Two branches bought, of the chests | 143% | 113% | 120% |
| Three | 199% | 158% | 167% |

- **A party of four** earns within 1% of this for each player: on layer 1 a fight can have more enemies than coins, and then a branch pays up to 11% more. Every chest costs each of them the same.
- The shops count as the two of the gift shop's three things that a player may buy, at the average price, and the locals' as one.
- It counts every coin as picked up and leaves out food (two helpings are 30 Tokens on layer 1), the weapon shrine, smiles and the best catch on The Terraces (53 in all), and Claude's bets (70 a layer at most, `Economy.DIRECTOR_MOST`).
- **Checked:** a robot's whole run (seed 100, three layers and the ending) was paid these bounties, wools, rooms and shrines to the Token, and its fourteen chests cost 645 on layer 1. It does not pick coins up, so what
  enemies drop is worked out and not measured. No person has played it.
- **What the playtests said before this:** in james's own runs of b4 he finished two branches a layer, earned about 480 on layer 1 and 770 on layer 2, spent 135 and 490 of it, mostly on small chests and food, and left the golden chest shut both times (`logs/runs`).
  A handful of runs, all before Tokens stayed behind: too few to balance by, so these numbers are worked out, not measured.

**Supply chests** in a branch give each player two Patches, ammo if they carry a gun or food if they don't, and two utility rolls: [CHESTS.md](CHESTS.md) §2.

**Since weapons left the chests** the sums above hold as they are: a second weapon chest makes a layer 30 Tokens dearer (all three branches then buy 105% of The Terraces' chests, two 75%).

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
