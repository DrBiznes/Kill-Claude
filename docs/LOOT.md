# Loot, money and difficulty

Asked for by the user 2026-12-27. This page owns the numbers; they live in `director/Economy.java`, so change both
together. First guesses, not playtested.

## The idea

1. **You earn in the branches and spend in the main area.** Branches hold no item or weapon chests.
2. **The main area is calm.** Nothing spawns there on its own. You choose the fights.
3. **You start with a few items.** One combat shrine near the start pays for about three small chests before the first
   branch. It works once, so it is a start and not an income.
4. **Nobody races for loot.** Every player pays for a chest and gets their own roll from it.

## Chests

They cost Tokens, show their price, and stand at spots the level lists. Everyone pays for themselves and has loot of their own in there. What each kind gives and how it opens: [CHESTS.md](CHESTS.md).

| Chest | Price | How many on The Terraces |
|---|---|---|
| Small | 10 | 6 to 7 |
| Weapon | 20 | 2 |
| Medical | 10 | 1 |
| Large | 25 | 2 |
| Golden | 60 | 1 |

**Which spots are used** is up to the seed (`ChestDeal`): 70% of them.
- The three open spots nearest the combat shrine always hold small chests, and one of the three nearest the final fight a medical one.
- Of all chests one in six is large, one in five a weapon chest, about one in eight medical. Large ones get the harder spots first.
- **Secrets** (`site.secret`, ROOMS §2d) hold the best two: a golden and a large chest, at spots that take two different moves. Then one large chest in the open is golden in one run out of ten.
  A map without secrets for two moves puts its golden chest at a hidden spot.

**What it all costs:** 259 Tokens a head for every chest of a map with secrets (200 seeds), 60 of it for the golden one. Two branches and the combat shrine pay about 215. So nobody can have everything, and it is close.

**Your first chest always holds a Rare or Legendary weapon** if it is a small, weapon or large one. A golden one rolls its own and counts as the first, a medical one doesn't.
From the first playtest (2026-12-27): "I didn't get any cool weapons".

The **big chest** is something else: free, opened by the first wool. Each player chooses **one of three** from it: a movement item they lack, a Rare or Legendary weapon with its ammo, or a Rare or Legendary passive (COMBAT §2.5).

## The shop

Three things float over their stands with name and price, so here you choose what you pay for: a passive, a weapon
(with ammo if it is a gun) and an accessory, at grade 2. The price follows the tier: a weapon 12, 20, 30 or 55, a passive 10, 15, 25 or 50, an accessory 8, 10, 20 or 40 ([TIERS.md](TIERS.md) §4). The seed picks them, they
are the same for everyone, and each player can buy each of them once. A stand empties when the whole party has bought.
Who stands behind the counter, the shelf put aside and the theme of the shelves: [SHOPKEEPERS.md](SHOPKEEPERS.md). It opens with the run. The sign on the counter: *Gift shop. One of each per new hire. No returns.*

Later (M3): more goods, ammo refills, a Heart Container.

## The canteen

Asked for by the user after playtest two (2026-12-27): "every layer needs a cheap food shop, I run out of food too
quickly". A small stand with a striped awning near the start of every main area. The menu never changes, and anyone can
buy as often as they like.

| Meal | Price |
|---|---|
| Bread x4 | 2 |
| Steak x3 | 4 |
| Patch: one charge for your Hotfix | 5 |

It won't sell you a Patch you can't use.

A branch pays about 100, so food should never cost you a chest. **A new layer** calls `rooms/style/Canteen.build` with
its own `Look`; the game test `everyMapSellsFood` fails for a map without one.

## Shrines

| Shrine | What it does |
|---|---|
| **Shrine of Combat** | Three waves (threat 14) around it. Clearing them pays everyone 16 Tokens, about 30 with what the enemies drop. Once per layer |
| **Challenge of the Mountain** | The final fight gets harder and gives a second set of its reward. Once per layer, and only before that fight |
| **Reroll Shrine** | As before ([m1b/arsenal.md](m1b/arsenal.md) §12) |

What a used mountain shrine does to the stand-in exam: enemies as for one more player, and another elite in every wave.
A real boss reads `run.mountains()` and scales itself.

The loot of the last fight goes along into the next layer, also what nobody had the time to pick up. What was left lying in the layer before that fight stays there.

## Income

| From | Tokens |
|---|---|
| An enemy | Its health / 16, at least 1 (Token 1, Cursor 3, Spinner 5) |
| A room cleared in a branch | 5 |
| Taking a branch's wool | 45 |
| A Token stash, down a side route in a branch | 8 |
| Shrine of Combat | 16 |

A branch should come to about 100. Everyone in the party is paid in full.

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

The world remembers the choice for the next run. Set on the class and party screen, in the chat when the host asks Claude for a run in the hub, and with
**Temperature** on the playground's PLAY A RUN board. The dial in the workshop, when it is built, calls `Temperature.choose` too.

**The number** (`Economy.difficulty`): `(1 + pace x (0.08 x branches + 0.025 x minutes in the main area)) x 1.15 ^ layers behind you`, from 1 to 2.5.
Branches and minutes count over the whole run. A branch is finished when its wool is taken. Reviving costs nothing.

**What it does:**
- Fights get that many times the enemies.
- 80% of the rise goes into enemy health, 40% into boss health, so that a boss stays about as long as it is fun.
- 40% goes into how hard enemies and bosses hit, times the level's own factor. It is applied in one place (`RunManager`, `ON_HIT`).
- Attack warnings never get faster.

**A run of 40 minutes,** worked out, not played: ten minutes a layer, four of them in the main area, two branches in each. Health and hits are what one enemy's are multiplied by.

| At the end of | Chilled: number, health, hits | Toasty | Meltdown |
|---|---|---|---|
| The start | 1.00, 1.00, 0.65 | 1.00, 1.00, 1.00 | 1.00, 1.00, 1.25 |
| Layer 1, 10 min | 1.13, 1.10, 0.68 | 1.26, 1.21, 1.10 | 1.39, 1.31, 1.45 |
| Layer 2, 20 min | 1.45, 1.36, 0.77 | 1.75, 1.60, 1.30 | 2.05, 1.84, 1.77 |
| Layer 3, 30 min | 1.84, 1.67, 0.87 | 2.35, 2.08, 1.54 | **2.50,** 2.20, 2.00 |
| Layer 4, 40 min | 2.31, 2.05, 0.99 | **2.50,** 2.20, 1.60 | 2.50, 2.20, 2.00 |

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
| `lootChest(id, x, y, z, facing, reach)` | `PLAIN`, `DETOUR` or `HIDDEN`. Have at least three plain ones near the combat shrine and one hidden |
| `secret(id, x, y, z, facing, move)` | A chest spot only that move leads to. At least two, for two different moves |
| `combatShrine(id, x, y, z, facing, spawns)` | About nine spawns in a ring, a third of them in the air |
| `mountainShrine(id, x, y, z, facing)` | |
| `supply(id, x, y, z, facing[, kind])` | `SUPPLY` (the default) or `MONEY`, a Token stash |
| `meal(id, x, y, z, meal)` | One dish of a canteen. `Canteen.build` places all three |
| `clerk(trade, x, y, z, faces, reach)` | Where the shopkeeper stands, and how far he may step to each side. Every shop needs one; the canteen brings its own |
| `goods(id, x, y, z, kind)` | One stand of a shop. The level picks the kind of thing, the seed picks which |

The position is the empty block the thing stands in. `LevelChecks` makes sure that it is open, has a floor and can be
reached. `rooms/content/onboarding/Finds` has helpers for paving a shrine and placing its spawns. Stashes and shrines are drawn by
`art/blocks/loot_blocks.py`, the chests are models.
