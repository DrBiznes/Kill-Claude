# The chest system: a brief for one thread

Work for after playtest two (ROADMAP §3). One thread owns all of it: models, code, sounds, dealing. It starts here. Nothing below is built unless it says so.
What is built today, with its numbers, is in [LOOT.md](LOOT.md). As parts get built, move their numbers there and shorten this page.

## 1. What james decided (2026-12-27)

- **Everyone gets their own loot** from every chest: each player sees and gets different items, and takes as many of them as they want.
- **Our own chest models,** a different one for each rarity, with our own opening animation.
- **Items are presented and chosen,** with different animations for several items and for stacks.
- **More kinds:** a medical chest, a weapon chest, and a simple chest for ammo and supplies in the branches.
- **Laid out as in Risk of Rain 2:** low-level chests everywhere, a high-level one now and then, the best in secrets. But each gives **a couple or a few items, not one.**

The rest is Claude's call: change it for a good reason and say why.

## 2. What there is already

| Part | State | Where |
|---|---|---|
| Own loot for every player, rolled and paid for each | **Built** | `rooms/level/SiteLoot.open` |
| Several items in one chest | **Built.** Small 2, large 3, golden 4, and ammo with a gun | `director/LootRolls` |
| Which spots are used and how big the chest is, from the seed | **Built.** Three sizes | `SiteLoot.deal`, `director/Economy` |
| Spots in a level | **Built.** `PLAIN`, `DETOUR`, `HIDDEN` | `Site.lootChest` |
| The look | A plain block with two states, drawn by a script | `rooms/block/LootBlock`, `art/blocks/loot_blocks.py` |
| The opening | None. A sound, sparks, and the items fly at you | `SiteLoot.toss` |
| The big chest | An ordinary block, opened by the first wool. Gives Slam, Wall Kick or Leap | `rooms/level/LiveSite`, `run/Run` |

So the rules stand. The work is the look, the opening, two new kinds and the dealing.

## 3. The kinds

Prices and contents are first guesses. The **grade** (1 to 3) says how good a chest's odds are. What an
item's tier means, the odds of each grade, and what the chest thread needs from them (§10) are in [TIERS.md](TIERS.md).

| Chest | Tokens | Gives | Where |
|---|---|---|---|
| **Small** | 10 | 2: grade 1. A weapon or a passive, and something small | Everywhere |
| **Weapon** | 20 | 2: grade 2. Always a weapon, and an accessory. Ammo if it is a gun | Everywhere, fewer |
| **Medical** | 10 | 2 or 3: an Update or Patches for your Hotfix, a scroll, sometimes a Heart Piece | Everywhere, fewer. One near the finale |
| **Large** | 25 | 3: grade 2. A weapon, a passive, and an accessory or consumable | Now and then |
| **Golden** | 60 | 4: grade 3. A Rare or Legendary weapon, two passives, a Heart Piece | In secrets. In the open about once in ten runs |
| **Supply** | Free | Healing, and ammo for the guns you carry or food | Only in branches |
| **Big chest** | Free | A move for the whole party | One per layer, after the first wool |

**Dealing, for each layer**
- About 11 chests in the open, as now: half small, the rest weapon, medical and large, with large about one in six.
- Two more in secrets (ROOMS §2d), one golden and one large. Only at spots this party's moves can open. `deal` needs to know the move, which the run's seed already settles.
- As now: the three open spots nearest the combat shrine are small, and a player's first chest holds a Rare or Legendary weapon. A medical chest never counts as that first chest.
- Two secrets and a branch's pay of about 100 Tokens have to fit together. Print what 200 seeds deal and cost before settling on prices.

## 4. Opening one

**For the player**
1. Close by, the lid stirs and the price shows. Use it to pay. Too few Tokens: it rattles and stays shut.
2. The lid opens, in its own way for each chest. Light in the colour of the best thing inside comes out **before** the item does, so there is a moment to hope.
3. The items rise one after the other, the best one last, and stop in an arc over the chest, turning slowly. Look at one to read its name, rarity and what it does, in the
   same card the game shows elsewhere (HUD_AND_UI).
4. **Use on an item takes it. Holding use takes everything.** You get all of them. Choosing means what you take first, and leaving what you don't want.
5. What you leave stays in the chest for you until the layer ends. With a full inventory nothing is lost: it waits there.

**Decided** (james, 2026-12-27): players "take as many as they want but see and recieve different items".

| Contents | How it shows |
|---|---|
| One item | Straight up, one slow turn |
| Two or three | They rise in turn and fan out into an arc |
| Four and more | The same, and the best hangs back a moment, then comes up in the middle, higher and larger |
| A stack | A small pile that grows as pieces jump into it, with a number that counts up. It is taken as one |
| Twice the same thing | Shown as one, with ×2 |
| Legendary | Its own sound and a beam that friends see from far off |

**Rules**
- **Never in the way.** The first item can be taken within a second, everything within 2.5 s (the big chest may take longer, it opens once), and holding use skips to the end. No fixed camera, no screen, and you can walk off at any time.
- **Only you see your items.** Friends see the chest open for you, and the glow of its rarity, so they know what you had. For them it is still shut, with its price.
- **Handing over** works as today: take it, then drop it.
- **Nothing gets lost:** the server rolls and pays once, on use, and writes it down before anything is shown. Lag, a disconnect or a death can't lose or double an item.

## 5. In code

| Piece | How |
|---|---|
| The block | `LootBlock` gets a block entity with a GeckoLib model. The block keeps `FACING`; the shape stays simple |
| Who has opened it | Per player, so it can't be a block state. The server keeps it (`SiteLoot.had`) and tells each client. `USED` goes |
| The items in the air | Drawn by the client from one packet with the player's list. No item entities, so no clean-up and nothing for others to see or steal |
| Taking | Client asks for entry *n*, the server checks distance and that it is still there, then gives it. The list lives in `SiteLoot`, and goes with the run on every exit route |
| Kinds | One enum in place of `Size`: price, recipe (`LootRolls.Source`), block, colour, model |
| Levels | `lootChest` stays as it is, plus `secret(id, pos, facing, move)`. `HIDDEN` goes when The Terraces has secrets. A level never says which kind stands where, except the supply chest |
| Supplies and the big chest | The same block entity, presentation and packets |

Common code never touches the renderer; it has to run on a dedicated server. The shop's floating goods can use the same card later.

**Without waiting for models:** build it with plain stand-ins that have the right bones, as the bosses do. The real models then drop in.

**For the director** (AI_DIRECTOR §4, "Note on a chest"). He sees which chests stand where, their kind, price and grade, who opened what and what was left behind. He may put a note on one, for one player: it
leans towards a sort of weapon, or that player sees what is inside. Price, grade, kind and tier odds stay. **The lid needs a place for his note,** on every model. Without him, the stand-in does the same.

## 6. The models

GeckoLib Animated Model, **Block** type, made in Blockbench. They join the queue in [ENEMIES.md](ENEMIES.md) §8, which has one program and one thread. Each delivery is model and texture first, then animations.
Made in this order:

| # | Model | Id | Size, px (w × h × d) | How it looks | How it opens |
|---|---|---|---|---|---|
| 1 | Small | `chest_small` | 11 × 9 × 9 | A cream parcel box of thin birch, terracotta corners, a round latch | The lid flips up with a pop |
| 2 | Large | `chest_large` | 16 × 13 × 13 | A long trunk of dark wood with teal straps and two latches | Latches one, two, then the lid swings heavily |
| 3 | Golden | `chest_golden` | 14 × 20 × 14 | A round-topped casket in warm gold on four feet, a glowing seam | It rises off its feet, the seam runs round, and it opens like petals |
| 4 | Weapon | `chest_weapon` | 16 × 7 × 10 | A long flat case, red felt inside | Falls open towards you, with a rack lifting out |
| 5 | Medical | `chest_medical` | 12 × 16 × 8 | A white cabinet with a green heart and rounded edges. Not a red cross: that sign is protected | Two doors, then a tray slides out |
| 6 | Supply | `chest_supply` | 13 × 10 × 13 | A plain open-slatted crate with a rope handle | The top slides aside. Quick, for the middle of a fight |
| 7 | Big chest | `chest_big` | 44 × 34 × 30 | Stone and terracotta, the monument's shapes, a wool-shaped lock | The lock turns, chains drop, the lid grinds back, light fills the clearing |

- **All but the big one fit one block** when shut, so any kind fits any spot. Open lids may stick out. The big chest has its own place in each level.
- **Told apart from 25 blocks** by outline alone, and by colour second. The two colours that mean danger, orange and purple shots, are not used for glow.
- **The same in every world,** so you know a chest when you see one. The world is in what stands round it.
- **Same bones everywhere:** `root`, `body`, `lid` (golden: `petal_1` to `petal_4`; medical: `door_left`, `door_right`), `light`, `items` (where they rise from).
- **Same animations everywhere:**

| Animation | Length | Plays | |
|---|---|---|---|
| `idle` | 3 s | loop | Almost still. Golden breathes light |
| `near` | 0.4 s | hold | The lid stirs as you come close |
| `refuse` | 0.4 s | once | Rattles, too few Tokens |
| `open` | 0.6 s, golden 1.0, big 2.5 | once | A key at the moment items may rise, named `reveal` |
| `opened` | 2 s | loop | Open, with something still inside |
| `empty` | 0.5 s | hold | Light out, lid half down. Reads as done from far off |

**What code has to know**
- **`note`** is the director's paper, on every model. Code hides the bone unless there is a note.
- **`light`** is white and glows, so code can tint it in the colour of the best thing inside. It is on from `near` on and goes out in `empty`; the big chest's comes on 1.15 s into `open`.
- **`items`** is an empty bone at the place where things rise from. In the medical chest it sits on the tray and comes out with it.
- **`reveal`** is a custom instruction key in `open`. The file says `reveal;` with a semicolon, so accept both. Its times: small and supply 0.2 s, weapon 0.3, medical 0.35, large 0.4, golden 0.75, big 1.9.
- `open` and `refuse` start from the end of `near`. Every animation sets every moving bone, so any can follow any other; only `root` is moved by `refuse` and `open` alone, and both end at rest.
- **How far an open one sticks out:** golden about 10 px on each side, weapon 10 px to the front, medical 5 px to the front, supply 8 px to its left. The big one's lock lands 11 px in front of it and its lid leans 15 px over the back.
- The big chest's lock is a block of plain wool, a bone of its own (`lock`).

All seven come from `art/scripts/chest_models.py`.

Files: `geo/block/<id>.geo.json`, `animations/block/<id>.animation.json`, `textures/block/<id>.png` and `<id>_glowmask.png`, source in `art/models/<id>.bbmodel`.

## 7. In which order

1. The block entity, per-player state and packets, with stand-ins. Today's three sizes play as before.
2. The presentation of §4, for one item, several, a stack. Sounds.
3. Weapon and medical chests, dealing, prices, the 200-seed print-out.
4. Secrets: `secret(...)` and dealing by move. The spots themselves come from the layer 1 thread (dev/BIG_ROUND §2), so agree on that one call first.
5. Models as they arrive, supply chest and big chest last.

**Playground:** a row with every kind, free to open and a button that refills it; buttons for "one item", "four items", "a stack", "a Legendary" and "full inventory"; a button that shows
it as a friend sees it.

## 8. Done when

1. Two players open the same chest at the same moment and each sees and gets only their own loot. A game test covers the rules; two clients cover the look.
2. A disconnect, a death, a wipe or the end of the run with a chest half emptied loses and doubles nothing, and leaves nothing in the world.
3. Every seed out of 200 puts its secret chests where that party's move gets to.
4. A robot run is clean, and a dedicated server starts.
5. Someone who didn't build it can tell the seven apart on a screenshot from 25 blocks.
6. james has opened one of each. Too slow is the most likely complaint, so ask that first.
