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

They cost Tokens, show their price, and stand at spots the level lists. Use one and its loot flies to you; only you
can pick it up. A chest stays shut until everyone in the party has opened it.

| Chest | Price | Gives |
|---|---|---|
| Small | 10 | A weapon (45%, or 15% once you carry four) or a passive item, and an accessory, a consumable or healing |
| Large | 25 | A weapon (from four carried on, half the time a second passive), a passive and an accessory or consumable, at grade 2 |
| Golden | 60 | A Rare or Legendary weapon, two passives and a Heart Piece, at grade 3. Nothing Common |

A gun always comes with ammo on top.

**Your first chest always holds a Rare or Legendary weapon** and a passive, unless it is a golden one, which rolls its own.
From the first playtest (2026-12-27): "I didn't get any cool weapons". A chest then held a weapon 45% of the time and 9%
of those were Rare, so about 1 chest in 25 had one. Every loot tier's odds went up as well
([m1b/arsenal.md](m1b/arsenal.md) §12).

**Which spots are used** is up to the seed (`SiteLoot.deal`): 70% of them. The three open spots nearest the combat
shrine always hold small chests, one hidden spot always holds the golden one, and a quarter of all chests are large, at
the harder spots first.

The **big chest** is something else and stays: free, opened by the first wool. Slam, Wall Kick and Leap are becoming items (COMBAT §2.5), and what this chest gives instead is being settled there.

**After playtest two** the chests get their own models, two more kinds and secret spots: [CHESTS.md](CHESTS.md). This page describes what is built, and takes over the
numbers once that is.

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
| Golden Carrot x3 | 6 |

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

**Supply crates** in a branch give each player healing, plus ammo if they carry a gun or food if they don't.

## Difficulty

Chosen by the user 2026-12-27 over a full Risk of Rain 2 clock, which would punish care in puzzles and jumps.

- Starts at 1.0. **Each finished branch adds 0.15.** A branch is finished when its wool is taken.
- **A clock adds 0.025 a minute, only while someone alive is in the main area.** In a branch it stands still.
- **Each finished layer adds 0.15 more** (**Claude's call**), and nothing is taken back: the next layer begins as hard as the last one ended, and one step harder.
- It stops at 2.5. Reviving costs nothing.
- Fights get that many times the enemies, and half of the rise also goes into enemy health: at 1.5, 50% more
  enemies with 25% more health. The final exam's waves are fixed, so only their health rises.
- Two branches and eight minutes of looting give 1.5.

There is no meter on screen yet.

## For levels

| Call on `Site` | |
|---|---|
| `lootChest(id, x, y, z, facing, reach)` | `PLAIN`, `DETOUR` or `HIDDEN`. Have at least three plain ones near the combat shrine and one hidden |
| `combatShrine(id, x, y, z, facing, spawns)` | About nine spawns in a ring, a third of them in the air |
| `mountainShrine(id, x, y, z, facing)` | |
| `supply(id, x, y, z, facing[, kind])` | `SUPPLY` (the default) or `MONEY`, a Token stash |
| `meal(id, x, y, z, meal)` | One dish of a canteen. `Canteen.build` places all three |
| `clerk(trade, x, y, z, faces, reach)` | Where the shopkeeper stands, and how far he may step to each side. Every shop needs one; the canteen brings its own |
| `goods(id, x, y, z, kind)` | One stand of a shop. The level picks the kind of thing, the seed picks which |

The position is the empty block the thing stands in. `LevelChecks` makes sure that it is open, has a floor and can be
reached. `rooms/content/onboarding/Finds` has helpers for paving a shrine and placing its spawns. The blocks are drawn by
`art/blocks/loot_blocks.py`.
