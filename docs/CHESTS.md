# The chests of a run

How a chest looks, opens and hands out what is in it, and which kinds there are. Prices, dealing and
income are in [LOOT.md](LOOT.md), the odds of each tier in [TIERS.md](TIERS.md).

## 1. What james decided (2026-12-27)

- **Everyone gets their own loot** from every chest: each player sees and gets different items, and takes as many of them as they want.
- **Our own chest models,** a different one for each rarity, with our own opening animation.
- **Items are presented and chosen,** with different animations for several items and for stacks.
- **More kinds:** a medical chest, a weapon chest, and a simple chest for ammo and supplies in the branches.
- **Laid out as in Risk of Rain 2:** low-level chests everywhere, a high-level one now and then, the best in secrets. But each gives **a couple or a few items, not one.**
- **After playtest six:** the first chests were "just a bit boring", too small and "too easy too miss" in the overworld. They "should fit minecraft style more but still be cool and have a coo unlock animation like ror2 or zelda". The medical one needs another look.
- **After playtest four:** drops clearly favour the sort of weapon you began with, without promising it. Item rarity, chest rarity and chest type go together more strictly (TIERS §3).

The rest is Claude's call: change it for a good reason and say why.

**With the Greed modifier** a bought chest opens once, for whoever pays first, and is empty for everyone else: [MODIFIERS.md](MODIFIERS.md) §3. Everything below is the game without it.

## 2. The kinds

| Chest | Tokens on layer 1 | Gives | Never |
|---|---|---|---|
| **Small** | 25 | 2: a passive, and a second passive or (1 in 4, while your Hotfix can still take one) an Update. Grade 1 | A weapon, a grenade, a scroll, a book, a Patch |
| **Weapon** | 55 | 2 weapons, to choose between or to carry both, with ammo for a gun. Grade 2. The first one you open in a run: a Rare or Legendary | A Common weapon, a book, a passive |
| **Medical** | 25 | 2 or 3: always an Update for your Hotfix and four Patches, now and then (30%) a Heart Piece. Six Patches and no Update once the Hotfix is at version 5 | Anything with a tier |
| **Large** | 75 | 3 passives. Grade 2 | Anything Common, a weapon |
| **Golden** | 190 | 4: two Rare or Legendary passives, another passive, a Heart Piece. Grade 3 | Anything Common, a weapon |
| **Supply** | Free | 3: ammo if you carry a gun, or food, two Patches, and grenades or a scroll. Now and then (12%) a spellbook you lack | A weapon, a passive |
| **Big chest** | Free | Three things to choose **one** from: a movement item (Tail Call among them), a Rare or Legendary weapon, a Rare or Legendary passive | |

**Weapons are in the weapon chest and nowhere else, and what you throw or read out is in the supply chests** (**Decided**, james, 2026-12-30: "move weapons and utilities out of the normal chest item pool and instead put them into a separate weapons chest",
"utilities should move into the restock chests that the director has access to that we place in branches"). The chests for Tokens are for collecting passives. **No Patches in them either** (james, same day: "the patch upgrades can remain in there but not the patch refils that should just be in the supplies chests"):
a small chest can hold an Update, and Patches come from supply chests, enemies, deliveries and the canteen. **The medical chest keeps its four Patches** (**Claude's call**, ask james: it is bought as healing, and without them it is empty once the Hotfix is at version 5).
**Claude's call:** "utilities" are grenades, scrolls and spellbooks; two weapons in a weapon chest, since it is the only one; a book only now and then, because it is kept and a branch has several supply chests (`LootTuning.SUPPLY_BOOK`).
The weapon in the shop, the big chest and a boss's reward never is a book either (`WeaponLoot.FIGHTING`).

A gun always brings ammo on top. Supply chests stand in branches, the big one opens with the first wool, the rest is dealt by the seed (LOOT).
**Every layer has fourteen for Tokens: nine small, one weapon, one medical, two large and one golden; in a third of runs one of the small ones is a second weapon chest** (since 0.2.2; [LOOT.md](LOOT.md), "Chests"). All of them cost a little less than a layer's three branches and its combat shrine pay,
and how often the better ones hold a Legendary grows with the layer ([TIERS.md](TIERS.md) §3b).

## 3. Opening one

1. **From far off** a shaft of light stands over every chest in the open that you haven't opened, in the colour of its kind, with a brighter piece running up it every three seconds. It fades as you come close and is gone once
   you have opened the chest, so what still shines is what is left. Hidden and secret chests have none: they only glint, and chime softly within 14 blocks.
2. Close by, the lid stirs and the price shows, red if you can't pay. Use it to pay. Too few Tokens: it rattles and stays shut.
3. **It strains** (0.4 s): your Tokens fly into it, each with a higher note, while it shakes harder, sinks, and thin rays come through the cracks.
4. **It bursts open** in its own way for each chest: it jumps, dust flies from under it, and rays fan out in the colour of the best thing inside **before** that comes up, so there is a moment to hope. The better it is, the longer the rays.
5. **The items are thrown out one after the other,** the best one last, each in a high arc **with a ribbon in the colour of its tier behind it,** as in Risk of Rain 2 (james, 2026-12-28). They fall into a row over the chest, or in front of a tall one, dip, and turn there slowly, each with a star of its colour behind it. Look at one, and a line above the hotbar says what it does; sneak for its whole card (HUD_AND_UI §2i).
6. **A click on an item takes it. Holding takes everything.** A click on the open chest takes the next one, the best last.
   **In the big chest you choose one:** a click takes it, the other two go. Holding does nothing there, so nobody loses the choice by accident.
7. What you leave stays in the chest for you until the layer ends. With a full inventory nothing is lost: it waits there, and a window asks what it should replace (COMBAT §2.2c).

| Contents | How it shows |
|---|---|
| One to three | They fly out in turn and fan out into a row |
| Four and more | The same, and the best hangs back a moment, then comes up in the middle, higher and larger |
| A stack | A small pile that grows as pieces jump into it, with a number that counts up. It is taken as one, and so is the same thing twice |
| Legendary | Its own sound and a beam that friends see from far off. Half a second after you saw it, the chat tells everyone |

**Rules**
- **They don't land on the ground** as in Risk of Rain 2 (**Claude's call**, james left it open). What is in the chest is yours alone and you take what you want of it, so it stays where your eyes already are, and nothing rolls off an edge.
- **Never in the way.** The first item comes within a second (golden 1.2), everything is up within 2.6 s (the big chest takes 3.3, it opens once). Supply chests skip the straining, because they are opened in a fight. No fixed camera, no screen, and you can walk off at any time.
- **The press that opens it doesn't count as holding,** or whoever lets go late never sees what was in it.
- **Only you see your chest open, and your items.** For your friends it stays shut, with its price (james after b6, 2026-12-29: a chest somebody else opened looked like one you had opened yourself). Before, they saw it open for about three seconds with the glow of its rarity.
  With Greed they still do, because then it is empty for them too. A Legendary is still told in the chat.
- **It works with a weapon in hand.** A click on a chest, a shrine or a shop shelf never swings or shoots.
- **Nothing gets lost:** the server rolls and pays once, on use, and writes it down before anything is shown. A disconnect, a death or leaving the run can't lose or double an item.

**Sounds** are Minecraft's own under our names (`chest.*` in `sounds.json`), one opening for each kind and one more note for each tier. A sound of our own only needs a new line there.

## 4. In code

| Piece | Where |
|---|---|
| Kinds: price, recipe, size, when the first item may come | `rooms/chest/ChestKind` |
| Who has what in which chest, opening, taking, saving | `rooms/chest/Chests`, one for each level, with a `Host` that says who pays and what is rolled. In a run that is `rooms/level/RunChests` |
| Which spot gets which kind | `rooms/level/ChestDeal` |
| What each client was told, how the model moves, the items in the air, hand and card | `rooms/chest/client` |
| The shaft, the glow, the rays and the ribbon | `rooms/chest/client/ChestLight` |
| Levels | `lootChest(...)` and `secret(id, x, y, z, facing, move)`. A level never says which kind stands where, except a supply chest |

- **One packet carries a player's whole list.** The items in the air are drawn, not entities, so there is nothing to clean up, see or steal.
- **The block has no state for "open",** because it is open for one player and shut for the next.
- **Most chests are bigger than a block:** `chest_part` cells round them are solid and hand every click on. A cell where the level has something of its own stays as it is. `LevelChecks` reports a spot without room for the large or the golden one, **or without room in front:** three blocks wide, and one more to step back. `Halls.chestFront` digs a dune or a bank of snow away there.
- **A gun on display once darkened every chest:** GeckoLib leaves the menu's light on after drawing an item. `mixin/client/ItemDisplayLightMixin` puts the world's light back.

**For the director** (AI_DIRECTOR §4, "Note on a chest"). `SiteLoot.dealt()` says which kinds stand where, `opened` and `left` what each player did with them, and a run announces every opening (`RunEvent.Got`).
`live.loot().chests().note(chest, player, text, lean, show)` puts a paper on the lid for one player: it leans towards a sort of weapon, or shows what is inside before they pay, and then that is what they get.
Price, kind and tier odds stay.

## 5. The models

GeckoLib Animated Model, **Block** type. This is the third set. james (2026-12-28): the models and textures of the second were "no good" and not cohesive, their sizes were fine, and so were all openings but the golden one.
**One workshop, `art/scripts/chest_kit.py`:** boards one pixel deep in a frame of metal bars, corner caps, a lid that rises in steps, a lining, and as the lock a dark plate with a **star** in it that shines in the chest's colour. The shrines (§5a) are made of the same parts.

| Model | Id | Size, px (w × h × d) | How it looks | How it opens |
|---|---|---|---|---|
| Small | `chest_small` | 20 × 17 × 17 | Oak in terracotta bars, a cream star | The lock drops off, the lid flies past its stop and swings back |
| Medical | `chest_medical` | 18 × 26 × 14 | A glass tank in an ivory frame, half full of glowing green that bubbles, a big white heart that beats on its front. Not a red cross: that sign is protected | The green rises to the top, the frame's halves tip apart, the glass slides down and the green falls into a puddle |
| Large | `chest_large` | 28 × 24 × 24 | Walnut in teal bars, two bolts held by a gold lock with a teal star | The star turns a quarter, the bolts slide apart, the lid goes up slowly, then all at once |
| Weapon | `chest_weapon` | 30 × 14 × 18 | A long case of walnut and steel, crossed swords on the lid, a red star between two locks, red padding inside | Two locks snap one after the other, the lid slams back, a rack rises |
| Golden | `chest_golden` | 24 × 28 × 24 | Red lacquer in gold on four feet, two clasps, the largest star | The star winds up, the clasps spring off, it holds its breath, the lid slams back, and **a gilded sun with nine rays unfolds** behind what comes up |
| Supply | `chest_supply` | 16 × 12 × 16 | A crate of pine slats in iron, a painted star. Parcels inside | The top slides aside |
| Big chest | `chest_big` | 44 × 34 × 30 | Stone blocks in terracotta with gold bands, the monument's squares, a lock of wool | The lock turns, chains drop, the lid grinds back |

- **Told apart from 25 blocks** by outline and by colour. The two colours that mean danger, orange and purple shots, are not used for glow.
- **The same in every world,** so you know a chest when you see one. The world is in what stands round it.
- **Same bones everywhere:** `root`, `body`, `lid` (medical: `door_left`, `door_right`), `lock`, `light`, `items` (where they rise from), `note`.
- **Same animations everywhere:**

| Animation | Length | Plays | |
|---|---|---|---|
| `idle` | 3 s | loop | Almost still. The tank bubbles, the golden star breathes |
| `near` | 0.4 s | hold | The lid stirs as you come close |
| `refuse` | 0.4 s | once | Rattles, too few Tokens |
| `strain` | 0.4 s | hold | The locks tremble harder and harder, the lid knocks, light through the cracks. While the Tokens fly in |
| `open` | 0.6 s, supply 0.3, golden 1.0, big 2.5 | once | A key at the moment items may rise, named `reveal` |
| `opened` | 2 s | loop | Open, with something still inside |
| `empty` | 0.5 s | hold | Light out, lid half down. Reads as done from far off |

**What code has to know**
- **`note`** is the director's paper, on every model. Code hides the bone unless there is a note.
- **`light`** is a white sheet that glows, for the crack under the lid (in the medical chest a green one behind the heart). Once a chest is open code hides it and draws a glow that rises out of it instead. It is on from `near` on and goes out in `empty`; the big chest's comes on 1.15 s into `open`.
- **`reveal`** is a custom instruction key in `open`. The file says `reveal;` with a semicolon, so accept both. Its times: small and supply 0.2 s, weapon 0.3, medical 0.35, large 0.4, golden 0.75, big 1.9. They stand in `ChestKind` too.
- `strain` and `refuse` start from the end of `near`, `open` from the end of `strain`, which is the same pose except in the medical chest: there the tank is full by then. Every animation sets every moving bone, so any can follow any other.
- **Nothing that opens stands between the player and what comes up.** Lids go back or to the sides.
- **How far an open one sticks out:** golden about 10 px on each side (its rays), medical 10, large 4 (its bolts), supply 10 px to its left, small 7 px to the front (its lock on the ground). Lids lean over the back: small 10 px, weapon 9, large 13. The big one's lock lands 11 px in front of it and its lid leans 15 px over the back.

All seven come from `art/scripts/chest_models.py`, geometry and animations included: it writes the same files Blockbench would. Blockbench loads and checks all of them without a warning.

Files: `geo/block/<id>.geo.json`, `animations/block/<id>.animation.json`, `textures/block/<id>.png` and `<id>_glowmask.png`, source in `art/models/<id>.bbmodel`.

## 5a. The shrines

james (2026-12-28): the mystery box and every shrine were not big enough and had no animations. Now each is a model at least two blocks wide, from the same workshop (`art/scripts/shrine_models.py`). Code: `rooms/shrine`.

| Model | Id | Size, px (w × h × d) | What it does |
|---|---|---|---|
| Mystery box | `shrine_box` | 36 × 26 × 23 | Midnight blue in ivory and gold, question marks that glow. Shut it hops now and then; the lid slams back for a gamble and the weapon rises out of it |
| Hammer (update) | `shrine_hammer` | 22 × 37 × 22 | Your weapon lies on the anvil and takes four blows, with the sparks and sounds on the same ticks |
| Reels (gamble) | `shrine_reels` | 24 × 38 × 20 | The lever goes down, three reels stop one after the other just before the light gives the tier away |
| Shrine of Combat | `shrine_combat` | 48 × 50 × 28 | A gong between red posts. A mallet strikes it, the fires leap up, and then it is dark for good |
| Challenge of the Mountain | `shrine_mountain` | 46 × 45 × 38, grown 63 high | A mountain on a table. Used, the old summit bursts and a higher one with a star comes through |

- **The Shrine of Chance has no model yet:** it is the reels (`chance_shrine`), which pull their lever for every try. Brief for the Blockbench queue: a shrine of its own, two blocks wide, that reads as a gamble from 25 blocks and is not mistaken for the weapon shrine.
- The box stands in the middle with the hammer to your left and the reels to your right, seven blocks wide in all: `Halls.weaponShrine`.
- **`shrine_part`** cells round each are solid and hand clicks on, like `chest_part`.
- What a model shows follows from its block (`open`, `used`), so somebody who comes later sees the right thing. Only `strike` and `pull` are sent by the server.
- The times in `LootTuning` (`UPDATE_TICKS`, `GAMBLE_TICKS`) and in `SiteLoot` (`GONG`, `SUMMIT`) belong to the animations. Change both.

## 6. Trying it

**Playground, CHESTS:** all seven in a row, free, and every button shuts them again: real loot, one item, four items, a stack, a Legendary, full inventory (a pack and a hotbar with no room for what is in them, to try the swap window), a friend opens one, Claude's note, from 25 blocks.
**Real loot of layer** rolls it as layer 1, 2 or 3 of a run would (layer 1 to begin with), and **What a layer pays** says in the chat what every world pays and what its chests and shops cost.
**Only the swap window:** `KC_SELFTEST_ONLY=swap`. **Only the texts:** `KC_SELFTEST_ONLY=item_lines`, the same way. **Alone:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=chests scripts/cloud-client.sh` clicks through all of that with the real use key. Rules: `ChestGameTests`.
**SHRINES** beside it has the gong and the mountain, and WEAPON SHRINE leads to the box. `KC_SELFTEST_ONLY=shrines` sets off all of them.

**Open**
1. Is opening one too slow? Ask james that first.
2. Is the shaft of light over each chest too much help, now that they stand somewhere else every run?
3. Is choosing one of three from the big chest the right treat for a first wool?
