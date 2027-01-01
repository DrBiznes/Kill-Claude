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
| **Weapon** | 55 | 2 weapons, to choose between or to carry both, with ammo for a gun. Grade 2 | A Common weapon, a book, a passive |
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

**The weapon chest is ordinary, Rare or Red** (james, 2026-12-31), with a green, blue or red light and its name in that colour up close. What each holds and how often it stands, layer by layer: [LOOT.md](LOOT.md), "Chests". Until each has a model of its own they share the weapon chest's.

A gun always brings ammo on top. Supply chests stand in branches, the big one opens with the first wool, the rest is dealt by the seed (LOOT).
**Every layer has fourteen for Tokens: nine small, one weapon, one medical, two large and one golden; in a third of runs one of the small ones is a second weapon chest** (since 0.2.2; [LOOT.md](LOOT.md), "Chests"). All of them cost a little less than a layer's three branches and its combat shrine pay,
and how often the better ones hold a Legendary grows with the layer ([TIERS.md](TIERS.md) §3b).

## 3. Opening one

1. **From far off** a shaft of light stands over every chest in the open that you haven't opened, in the colour of its kind, with a brighter piece running up it every three seconds. It fades as you come close and is gone once
   you have opened the chest, so what still shines is what is left. Hidden and secret chests have none: they only glint, and chime softly within 14 blocks.
2. Close by, the lid stirs and the price shows, red if you can't pay. Use it to pay. Too few Tokens: it rattles and stays shut.
3. **It strains** (0.4 s): your Tokens fly into it, each with a higher note, while it shakes harder, sinks, and thin rays come through the cracks.
4. **It bursts open** in its own way for each chest: it jumps, dust flies from under it, and rays fan out in the colour of the best thing inside **before** that comes up, so there is a moment to hope. The better it is, the longer the rays.
5. **The items are thrown out one after the other,** the best one last, each as a **drop in the colour of its tier** with a ribbon behind it, so what it is can't be seen. It lands on the ground in front, flashes, and only then is there an item, which rises to about chest height in a thin column of its colour (james, 2026-12-30). Ammo, Patches and food have no tier and drop sand-coloured. Look at one, and a line above the hotbar says what it does; sneak for its whole card (HUD_AND_UI §2i).
6. **A click on an item takes it. Holding takes everything.** A click on the open chest takes the next one, the best last.
   **In the big chest you choose one:** a click takes it, the other two go. Holding does nothing there, so nobody loses the choice by accident.
7. What you leave stays in the chest for you until the layer ends. With a full inventory nothing is lost: it waits there, and a window asks what it should replace (COMBAT §2.2c).

| Contents | How it shows |
|---|---|
| One to three | They land in a row |
| Four and more | The same, and the best in front of the middle of the row, higher and larger |
| A stack | A small pile that grows as pieces jump into it, with a number that counts up. It is taken as one, and so is the same thing twice |
| Legendary | Its own sound and a beam that friends see from far off. Half a second after you saw it, the chat tells everyone |

**Rules**
- **They land, and then stay put** (james, 2026-12-30). Nothing rolls, so nothing goes over an edge. In the big chest nothing can be pointed at until all three have landed.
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

GeckoLib Animated Model, **Block** type. **One style for every chest, shrine and the Copy Press: puzzle blocks held shut by Claude's wax star** (james, 2026-12-30: tried on the small chest and the mountain first, then "looks great", now all of them).
Midnight blue blocks with ivory or metal caps on the outer corners, a round seal of orange wax with the star. Shut is a tight stack with dark seams, light in the seams is unsealing, blocks apart is done.
james the same day: **the weapon chest and the medical chest must be distinct from far off**, so their outlines are not boxes.

| Model | Id | Shut | Opening |
|---|---|---|---|
| Small | `chest_small` | Eight blocks, the seal on the front | The seal cracks, the upper four fly apart, a gold plate throws |
| Weapon | `chest_weapon` | Two huge swords crossed over a long red case, the seal on the crossing | The swords flip and stab into the ground on both sides |
| Medical | `chest_medical` | A big green heart on a vial of healing. No red cross: that sign is protected | The heart splits into two wings, a green jet goes up |
| Supply | `chest_supply` | A small pine crate, arrows and a parcel sticking out | The lid blocks flip off sideways, fast |
| Large | `chest_large` | Two teal steps | The top rises, turns and flies into four |
| Golden | `chest_golden` | A gold cube on stepped feet under a crown | The crown flies up over a gold sun with nine rays |
| Big chest | `chest_big` | Three ivory towers on a plinth, barred | The towers slide apart, their tops stand up as panels with stars |

- **Sizes** are in `ChestKind`, which follows the models.
- Glow is cream, white, teal or green, never the orange or purple of dangerous shots. **The same in every world.**
- **Bones code knows:** `lock`, `light`, `items`, `note`. **Animations**, the same on every model:

| Animation | Length | Plays | |
|---|---|---|---|
| `idle` | 3 s | loop | Almost still |
| `near` | 0.4 s | hold | It stirs as you come close |
| `refuse` | 0.4 s | once | Rattles, too few Tokens |
| `strain` | 0.4 s | hold | Harder and harder, light in the seams |
| `open` | 0.6 s, supply 0.3, golden 1.0, big 2.5 | once | A key named `reveal` at the moment items may leave (times in `ChestKind`; the file says `reveal;`, accept both) |
| `opened` | 2 s | loop | Open, with something still inside |
| `empty` | 0.5 s | hold | Reads as done from far off |

- The seams stay white while it strains and take the best item's colour just before it bursts.
- **Nothing that opens stands between the player and where the drops land.**

**Sources:** `art/scripts/puzzle_models.py` (small chest, mountain), `puzzle_chests.py` (weapon, medical, supply), `puzzle_chests_big.py` (large, golden, big), `puzzle_shrines.py` (the other shrines and the Copy Press). `chest_models.py` and `shrine_models.py` only lend parts to these now.
Files: `geo/block/<id>.geo.json`, `animations/block/<id>.animation.json`, `textures/block/<id>.png` and `<id>_glowmask.png`, source in `art/models/<id>.bbmodel`.

## 5a. The shrines

james (2026-12-28): at least two blocks wide, and animated. Code: `rooms/shrine`.

| Model | Id | What it does |
|---|---|---|
| Mystery box | `shrine_box` | Blue "?" plates and a "?" cube on top. The seal cracks, the lid folds back and the weapon rises out |
| Hammer (update) | `shrine_hammer` | A big hammer head with an up arrow over an anvil. Four blows, each knocking the base apart |
| Reels (gamble) | `shrine_reels` | A tall cabinet with a lever. Three reels stop one after the other, the crown springs open |
| Shrine of Combat | `shrine_combat` | A gong between posts. The blow breaks the seal off it, the fires leap up, then it is dark |
| Shrine of Chance | `shrine_chance` | A low gaming table with a big die. The dice are tossed on every try |
| Challenge of the Mountain | `shrine_mountain` | The tiers lift and turn like the rings of a lock, the summit goes up with its star |
| Copy Press | `shrine_press` | A screw press, the item in a window. The seal stamps down on a trade (COMBAT §2.2b) |

- The box stands in the middle with the hammer to your left and the reels to your right, seven blocks wide in all: `Halls.weaponShrine`.
- **`shrine_part`** cells round each are solid and hand clicks on, like `chest_part`.
- What a model shows follows from its block (`open`, `used`), so somebody who comes later sees the right thing. Only `strike` and `pull` are sent by the server.
- The times in `LootTuning` (`UPDATE_TICKS`, `GAMBLE_TICKS`) and in `SiteLoot` (`GONG`, `SUMMIT`) belong to the animations. Change both.

## 6. Trying it

**Playground, CHESTS:** all seven in a row, free, and every button shuts them again: real loot, one item, four items, a stack, a Legendary, full inventory (a pack and a hotbar with no room for what is in them, to try the swap window), a friend opens one, Claude's note, from 25 blocks.
**Real loot of layer** rolls it as layer 1, 2 or 3 of a run would (layer 1 to begin with), and **What a layer pays** says in the chat what every world pays and what its chests and shops cost.
**Only the swap window:** `KC_SELFTEST_ONLY=swap`. **Only the texts:** `KC_SELFTEST_ONLY=item_lines`, the same way. **Alone:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=chests scripts/cloud-client.sh` clicks through all of that with the real use key. Rules: `ChestGameTests`.
**SHRINES** beside it has the gong, the Shrine of Chance and the mountain, and WEAPON SHRINE leads to the box. `KC_SELFTEST_ONLY=shrines` sets off all of them.

**Open**
1. Is opening one too slow? Ask james that first.
2. Is the shaft of light over each chest too much help, now that they stand somewhere else every run?
3. Is choosing one of three from the big chest the right treat for a first wool?
