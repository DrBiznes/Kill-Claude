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

## 2. The kinds

| Chest | Tokens on layer 1 | Gives | Never |
|---|---|---|---|
| **Small** | 15 | 2: a weapon or a passive, and something small. Grade 1 | |
| **Weapon** | 35 | 2: a weapon and an accessory. Grade 2 | A Common weapon |
| **Medical** | 15 | 2 or 3: always an Update for your Hotfix and four Patches, now and then (30%) a Heart Piece. Six Patches and no Update once the Hotfix is at version 5 | Anything with a tier |
| **Large** | 45 | 3: a weapon, a passive, and an accessory or something to use up. Grade 2 | Anything Common |
| **Golden** | 120 | 4: a Rare or Legendary weapon, a Rare or Legendary passive, another passive, a Heart Piece. Grade 3 | Anything Common |
| **Supply** | Free | 2: ammo if you carry a gun, or food, and two Patches | Anything with a tier |
| **Big chest** | Free | Three things to choose **one** from: a movement item, a Rare or Legendary weapon, a Rare or Legendary passive | |

A gun always brings ammo on top. Supply chests stand in branches, the big one opens with the first wool, the rest is dealt by the seed (LOOT).

## 3. Opening one

1. **From far off** a shaft of light stands over every chest in the open that you haven't opened, in the colour of its kind, with a brighter piece running up it every three seconds. It fades as you come close and is gone once
   you have opened the chest, so what still shines is what is left. Hidden and secret chests have none: they only glint, and chime softly within 14 blocks.
2. Close by, the lid stirs and the price shows, red if you can't pay. Use it to pay. Too few Tokens: it rattles and stays shut.
3. **It strains** (0.4 s): your Tokens fly into it, each with a higher note, while it shakes harder, sinks, and thin rays come through the cracks.
4. **It bursts open** in its own way for each chest: it jumps, dust flies from under it, and rays fan out in the colour of the best thing inside **before** that comes up, so there is a moment to hope. The better it is, the longer the rays.
5. The items rise one after the other, the best one last, and stop in an arc over the chest, or in front of a tall one, turning slowly. Look at one for the card the game shows everywhere.
6. **A click on an item takes it. Holding takes everything.** A click on the open chest takes the next one, the best last.
   **In the big chest you choose one:** a click takes it, the other two go. Holding does nothing there, so nobody loses the choice by accident.
7. What you leave stays in the chest for you until the layer ends. With a full inventory nothing is lost: it waits there.

| Contents | How it shows |
|---|---|
| One to three | They rise in turn and fan out into an arc |
| Four and more | The same, and the best hangs back a moment, then comes up in the middle, higher and larger |
| A stack | A small pile that grows as pieces jump into it, with a number that counts up. It is taken as one, and so is the same thing twice |
| Legendary | Its own sound and a beam that friends see from far off. Half a second after you saw it, the chat tells everyone |

**Rules**
- **Never in the way.** The first item comes within a second (golden 1.2), everything is up within 2.6 s (the big chest takes 3.3, it opens once). Supply chests skip the straining, because they are opened in a fight. No fixed camera, no screen, and you can walk off at any time.
- **The press that opens it doesn't count as holding,** or whoever lets go late never sees what was in it.
- **Only you see your items.** Friends see the chest open for about three seconds with the glow of its rarity. Then it is shut again for them, with its price.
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
| The shaft, the glow and the rays | `rooms/chest/client/ChestLight` |
| Levels | `lootChest(...)` and `secret(id, x, y, z, facing, move)`. A level never says which kind stands where, except a supply chest |

- **One packet carries a player's whole list.** The items in the air are drawn, not entities, so there is nothing to clean up, see or steal.
- **The block has no state for "open",** because it is open for one player and shut for the next.
- **Most chests are bigger than a block:** `chest_part` cells round them are solid and hand every click on. A cell where the level has something of its own stays as it is. `LevelChecks` reports a spot without room for the large or the golden one.
- **A gun on display once darkened every chest:** GeckoLib leaves the menu's light on after drawing an item. `mixin/client/ItemDisplayLightMixin` puts the world's light back.

**For the director** (AI_DIRECTOR §4, "Note on a chest"). `SiteLoot.dealt()` says which kinds stand where, `opened` and `left` what each player did with them, and a run announces every opening (`RunEvent.Got`).
`live.loot().chests().note(chest, player, text, lean, show)` puts a paper on the lid for one player: it leans towards a sort of weapon, or shows what is inside before they pay, and then that is what they get.
Price, kind and tier odds stay.

## 5. The models

GeckoLib Animated Model, **Block** type, made in Blockbench. **The seven below are the first set, and they get replaced** (§5a). Until then code draws them larger: `ChestKind.scale`, 1.75 for small, weapon, medical and large, 1.4 for golden, 1.2 for supply.

| # | Model | Id | Size, px (w × h × d) | How it looks | How it opens |
|---|---|---|---|---|---|
| 1 | Small | `chest_small` | 11 × 9 × 9 | A cream parcel box of thin birch, terracotta corners, a round latch | The lid flips up with a pop |
| 2 | Large | `chest_large` | 16 × 13 × 13 | A long trunk of dark wood with teal straps and two latches | Latches one, two, then the lid swings heavily |
| 3 | Golden | `chest_golden` | 14 × 20 × 14 | A round-topped casket in warm gold on four feet, a glowing seam | It rises off its feet, the seam runs round, and it opens like petals |
| 4 | Weapon | `chest_weapon` | 16 × 7 × 10 | A long flat case, red felt inside | Falls open towards you, with a rack lifting out |
| 5 | Medical | `chest_medical` | 12 × 16 × 8 | A white cabinet with a green heart and rounded edges. Not a red cross: that sign is protected | Two doors, then a tray slides out |
| 6 | Supply | `chest_supply` | 13 × 10 × 13 | A plain open-slatted crate with a rope handle | The top slides aside. Quick, for the middle of a fight |
| 7 | Big chest | `chest_big` | 44 × 34 × 30 | Stone and terracotta, the monument's shapes, a wool-shaped lock | The lock turns, chains drop, the lid grinds back, light fills the clearing |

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
- **`light`** is a white sheet that glows, for the crack under the lid. Once a chest is open code hides it and draws a glow that rises out of it instead (not in the medical chest, whose sheet stands upright). It is on from `near` on and goes out in `empty`; the big chest's comes on 1.15 s into `open`.
- **`items`** is an empty bone at the place where things rise from. In the medical chest it sits on the tray and comes out with it.
- **`reveal`** is a custom instruction key in `open`. The file says `reveal;` with a semicolon, so accept both. Its times: small and supply 0.2 s, weapon 0.3, medical 0.35, large 0.4, golden 0.75, big 1.9.
- `open` and `refuse` start from the end of `near`. Every animation sets every moving bone, so any can follow any other; only `root` is moved by `refuse` and `open` alone, and both end at rest.
- **How far an open one sticks out:** golden about 10 px on each side, weapon 10 px to the front, medical 5 px to the front, supply 8 px to its left. The big one's lock lands 11 px in front of it and its lid leans 15 px over the back.
- The big chest's lock is a block of plain wool, a bone of its own (`lock`).

All seven come from `art/scripts/chest_models.py`.

Files: `geo/block/<id>.geo.json`, `animations/block/<id>.animation.json`, `textures/block/<id>.png` and `<id>_glowmask.png`, source in `art/models/<id>.bbmodel`.

## 5a. The second set of models: the brief

**For the Blockbench queue, not begun.** james: closer to Minecraft's own style, bigger, cooler, and another medical chest.

**One family, built like Minecraft's own chest:** a box with a lid that is a third of its height, a dark frame of one pixel round every face, planks or plates inside the frame, a lock in the middle of the front.
Someone who knows Minecraft must read "chest" at once, and then see what is different. Flat faces with 16 pixels to the block and few shades each; no thin sheets, no slopes, no small parts that only make noise.

| Model | Size, px (w × h × d) | How it looks | How it opens (0.6 s, golden 1.0) |
|---|---|---|---|
| Small | 20 × 17 × 17 | Minecraft's chest a size up: birch planks, terracotta frame, a round copper lock | The lock drops off, the lid flies up past its stop and swings back |
| **Medical** | 18 × 26 × 14 | **No cabinet any more.** A glass tank in an iron frame, half full of green, slowly bubbling, a big white heart lit from behind on its front. Not a red cross | The liquid rises to the top, the frame's two halves fold away, the glass slides down |
| Large | 28 × 24 × 24 | A double chest's weight: dark oak, teal copper frame, a heavy lock with a ring | The ring turns a quarter, the frame's bars slide apart, the lid goes up slowly, then all at once |
| Weapon | 30 × 14 × 18 | A long case of dark oak and iron bands, two locks, red wool inside | Both locks snap one after the other, the lid slams back and a rack rises out of it |
| Golden | 24 × 28 × 24 | Gold blocks on four feet, a lid in two halves, a lit gem as its lock | It lifts off its feet, turns once round itself, the halves fly apart and it lands |
| Supply | 16 × 12 × 16 | The crate as it is, in the family's frame | The top slides aside, 0.3 s |
| Big | as it is | Only its textures in the same hand | as it is |

- **Bones and animations keep their names and meaning** (§5), so in code only the sizes in `ChestKind` change, with `scale` back to 1. New: a bone `lock`, and `strain` (0.4 s, once: locks tremble, light through the cracks), for the time the Tokens fly in.
- **Nothing that opens may stand between the player and what comes up.** In the first set the golden chest's front petal does, so its items have to go above it.
- **Colours of the glow:** small ivory, weapon red, medical green, large teal, golden gold. Orange and purple are shots.
- **Check it** on the playground's CHESTS board from 25 blocks, and with `runRunSelfTest`, which photographs each kind in a level from close by and from 25 blocks.

## 6. Trying it

**Playground, CHESTS:** all seven in a row, free, and every button shuts them again: real loot, one item, four items, a stack, a Legendary, full inventory, a friend opens one, Claude's note, from 25 blocks.
**Alone:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=chests scripts/cloud-client.sh` clicks through all of that with the real use key. Rules: `ChestGameTests`.

**Open**
1. Is opening one too slow? Ask james that first.
2. Is the shaft of light over each chest too much help, now that they stand somewhere else every run?
3. Is choosing one of three from the big chest the right treat for a first wool?
