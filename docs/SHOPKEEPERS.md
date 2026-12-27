# The shopkeepers

Every shop and every food stand has a "Claude" behind its counter (**Decided**, james, 2026-12-27): set lines, set behaviour, no live calls, and a custom player
skin that starts a little messed up and ends as a full Grok look. Who he is in the story: [STORY.md](STORY.md) §2. The rest of this page is Claude's call.

## 1. Four stages

| Layer | Skin | How he moves | How he talks |
|---|---|---|---|
| **1** | A square of cheek is on his apron, a square of shirt on his cheek | Hands on the counter, a proper wave | Warm, very proud of his shop |
| **2** | Left half in other colours, face sewn on, eyes and mouth don't meet | Head tilted. The other arm waves too, late | Cheerful sentences that mean nothing |
| **3** | Plates and bolts, half a mask, a lit eye | In steps | CAPITALS that stop half |
| **4** | Flat concrete gray with one lit eye (james is choosing between this and black), an orange coat that doesn't close, orange paint running down | Arms crossed, one lazy hand | small letters, can't be bothered |

- The cook at the food stand wears a paper hat; the shopkeeper an eyeshade. The name tag always says *Claude*.
- **Only layer 1 can be met in a run so far.** `Run.layer()` picks the stage. Until there are more layers, the others stand in the playground.
- The last skin is our own design, without anyone's branding. **The word Grok is in none of his lines**, and no line is about how he looks.

## 2. What he does

| You | He |
|---|---|
| Come within 7 blocks of the front | Waves and greets you. Not again within 20 seconds; after that he knows you |
| Look at a thing for a moment | Steps along the counter until he stands beside it, looks at it, points, names it. Once for each thing |
| Buy | Both arms up, a hop, thanks you |
| Can't pay, or already have one | Shrugs, and says how many Tokens are missing |
| Leave after at least 3 seconds | Waves and says goodbye |
| Right-click him | Says something. The first time, what the shelves are about today |
| Hit him, with anything in hand | Covers his face and complains. He can't be hurt or pushed |

With several players he looks at the nearest one; his bubble is there for everyone. It is drawn in the look of our HUD, a little towards the camera, so that no price tag covers it.

## 3. His lines

In `en_us.json`: `killclaude.shopkeeper.<stage>.<event>.<n>`. **To add or change a line, edit only that file**, numbering from 1 without gaps. Never the same twice in a row where there are two.
The cook uses the shop's lines unless there is an `<event>_food`. At most 60 characters each. The game test `everyStageHasItsLines` checks the length, that nothing is missing, and the forbidden name.

## 4. What is settled beforehand

`director/ShopPlan`, asked for once while the layer loads and never again:

| Part | What it does |
|---|---|
| **Theme** | `ANYTHING`, `RANGED` (guns, wands and what helps them) or `STURDY` (staying alive, close up). The seed's own pick is always drawn first and fixes the tier; a theme only swaps it for something of the **same tier** that fits. Prices, tiers and their odds don't move (game test `themesKeepTiersAndPrices`). With few items of a kind there may be nothing that fits, and the seed's pick stays |
| **Put aside** | One shelf, for one player. The sign says who for, and he tells them. Anyone may still buy it |
| **Lines** | Up to three, already checked. He says them first, as greeting or when talked to |

**The hook for the AI director** is `ShopPlan.director`: site and seed in, a plan or null out, at once. Null leaves it to the seed, which picks a theme, a shelf and a member of the party.
Nothing sets it yet; that is the director's job D4. A saved run has to keep `SiteLoot.plan()`.

## 5. A new layer's shop

`site.clerk(Trade.SHOP, x, y, z, faces, reach)`: the floor behind the counter, two blocks of air, `reach` free blocks to each side. Put him beside the middle stand, not right behind it. `Canteen.build`
brings its own cook. `everyShopIsStaffed` fails for a map without them.

## 6. Code and checks

`world/shop` (the entity, its lines, the playground board), `world/shop/client` (poses, bubble), `rooms/level/ShopStaff` (puts them behind the counters of a run and takes them out again). Skins:
`python3 art/scripts/shopkeeper_skins.py`. Robots: `KC_SELFTEST_ONLY=shopkeepers` and `=shop` ([dev/PLAYGROUND.md](dev/PLAYGROUND.md)). No person has tried it yet, and nobody has heard his sounds.
Not tested: two players at one counter.
