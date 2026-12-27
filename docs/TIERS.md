# Tiers: how rare a thing is, and where it comes from

One system for weapons, spells, passives, accessories and armour. **This page owns the tier of every item,** built or planned, and the odds.
Prices are in [LOOT.md](LOOT.md), chests in [CHESTS.md](CHESTS.md), what an item does in [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md).

james left the setup to us (2026-12-27: "you decide how we set that up and sort weapons and items and all that stuff"), so all of it is Claude's call unless marked.
**Nothing here changes what an item does or how hard it hits** (**Decided**: weapon damage waits for more enemies, more layers and a multiplayer test).
§8 lists what the code does differently today.

## 1. Two words

| Word | Is about | Values |
|---|---|---|
| **Tier** | An item. How special it is | Common, Uncommon, Rare, Legendary |
| **Grade** | A source, such as a chest. How good its odds are | 1, 2, 3 |

The code and older notes say "loot tier 1 to 3" for grade. New text says grade.

## 2. What a tier means

A tier says **how much an item changes the way you play**. It is not a damage multiplier.

| Tier | Colour | A passive or accessory | A weapon or spell | In a run |
|---|---|---|---|---|
| **Common** | White | A number that is always useful. You never mind a fifth one | Does one thing well. A run can be won with it | Many |
| **Uncommon** | Green `5FE36B` | Something new happens, when you do a certain thing | Has a trick | Several per layer |
| **Rare** | Blue `4FA3FF` | You start playing for it | The trick decides how you fight | One to three per layer |
| **Legendary** | Gold `FFC83D` | A rule of the game changes for you | You build the run round it | Never certain, always remembered |

- **Deciding a new item's tier:** read its effect in one sentence. Only a number: Common. "When you...": Uncommon. If players would change what they do in every fight: Rare.
  If friends would come to look: Legendary.
- **The tier is written on the card as a word,** too, for anyone who can't tell the colours apart.
- **Why not Minecraft's colours:** its yellow and light purple sit close to our orange and purple, and those mean danger (COMBAT §1).
- **Starting weapons are Common,** all four. None is a better start than another.

**Without a tier:** Tokens, food, ammo, healing, scrolls, grenades, Heart Pieces and Containers, the moves (Slam, Wall Kick, Leap) and branch tools.
You use them up, or everybody gets them. Their names are white and they are drawn by weight (§3).

**Cursed** is not a fifth tier. It is a mark in dark red for a strong effect with a price. Only Claude's deals give it, no chest ever does.

## 3. The odds

**The tier is rolled first, then the kind, then the item.** So adding a tenth Common never makes Rares rarer, and nobody has to rebalance a table to add an item.

| Grade | | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|---|
| **1** | Weapon | 30 | 45 | 22 | 3 |
| | Passive, accessory | 80 | 16 | 3 | 1 |
| **2** | Weapon | 10 | 40 | 38 | 12 |
| | Passive, accessory | 35 | 50 | 13 | 2 |
| **3** | Weapon | 0 | 0 | 67 | 33 |
| | Passive, accessory | 0 | 62 | 30 | 8 |
| **First chest of a run** | Weapon | 0 | 0 | 85 | 15 |

- **Why weapons have better odds:** you hold one at a time and want an exciting one early. Passives add up, so their Rares have to stay rare.
- **A thin tier waits its turn.** A tier counts in full once it holds 4 passives, 4 accessories or 3 weapons. With fewer it gets that fraction of its share, and the rest goes to the tier below.
  Today there is one Rare passive, Zero-Shot. Without this rule it would be every Rare passive anyone finds. With it, grade 1 gives it 1% of the time, as today.
- **Kinds within a tier:** guns 45, wands 30, books 13, melee and thrown 12. Accessories: jewellery 3, armour 1.
- **Only what you can use.** An item that needs a gun or a wand is offered only to someone who carries one: Lazy Loading, Retry, Last Token, Warm Cache.
- **As now:** never a weapon you carry, and no book while you have one weapon or fewer.
- **Supplies** by weight, and a better grade gives a bigger stack, not a rarer one: Scroll of Pulse 30, Hard Reset 28, Interrupt 21, Blink 21.

**Fewer weapons once you have some.** By simulation, someone who opens every chest of today's layer 1 finds 8 weapons, out of a pool of 13. COMBAT §2.8 aims for 3 a layer, and a second
layer would run dry. So while you carry fewer than 4 weapons, nothing changes. From 4 on, a small chest rolls one 15% of the time instead of 45%, and a large chest gives a
second passive half the time. That comes to about 6 today. Weapon chests and golden chests always give one.

## 4. Where each grade is found

| Source | Grade | The promise |
|---|---|---|
| Small chest | 1 | Something useful |
| Weapon chest | 2 | A weapon, whatever you carry |
| Large chest | 2 | Better odds on everything in it |
| **Golden chest** | 3 | **A Rare or Legendary weapon, and nothing Common** |
| Medical chest, supply chest | | No tiers. Healing and supplies |
| Shop | 2 | You see it before you pay |
| Food shop | | No tiers. Cheap, in every layer |
| Reroll Shrine | | A gun of the same tier, or one higher |
| Final fight of a layer | 2 | A weapon, a passive and a Heart Container |
| Ordinary enemies | | Tokens and supplies, never an item |

- **Mostly low, now and then high,** as in Risk of Rain 2: of the 11 or so chests in the open, one in six is large.
- **Secrets hold the high-level ones:** one golden and one large per layer, at spots this party's moves open (ROOMS §2d). A golden chest in the open is a once in ten runs event.
- **The chest shows its grade, the light shows the tier.** From far off the model tells you how good the odds are. When the lid opens, the colour of the best item inside comes out first.
- **Everyone rolls for themselves,** and nobody sees what they can't take (**Decided**, CHESTS §1). A friend's Legendary is announced in chat with its name, so there is something to be happy or jealous about.

**The shop asks for the tier.** Flat prices make a Legendary weapon cost 20 Tokens. Once this is built:

| Tokens | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Weapon | 12 | 20 | 30 | 55 |
| Passive | 10 | 15 | 25 | 50 |
| Accessory | 8 | 10 | 20 | 40 |

## 5. Stacking

**The same item is always one stack,** wherever it came from. A Common passive should fill one slot, not five. So nothing that depends on the chest, the shop or the player may be written on the item.

| Kind | One slot holds | Each copy adds |
|---|---|---|
| Passive, a number or an amount | 64 | The same again |
| Passive, a chance | 64 | A chance of what is left: two of 15% are 28%, so never 100% |
| Passive, Rare or Legendary | 64 | Less than the first, and never nothing. Its card says what a second one does |
| Accessory | 64 | 70% of the one before |
| Weapon, spell, armour | 1 | Nothing. Two of the same don't add up |
| Scroll, grenade | 16 | |
| Healing | 8 | |

- **Every passive says what a second copy does** before it is built. "Nothing" is not an answer.
- **A second copy of a gun** is what the Reroll Shrine is for.
- **To watch:** Air Gap gives 15% less damage in the air per copy with no limit but the pipeline's 90%, and the new double jump keeps you in the air. Six copies reach it. Look at it when numbers are tuned.

## 6. Every item, sorted

**Bold** drops today. *Italic* is built but benched. The rest is planned.

**Weapons and spells**

| | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Guns | **Token Stream**, Hot Take, Rubber Duck Launcher | **Hot Path**, Cold Start, Beam Search | **Breaking Change**, **Full Stop**, Kernel Panic, Stochastic Parrot, Prompt Injector | **Edge Case**, **Long Context**, 404 |
| Melee, thrown | **Blade**, **Chakram** (was Uncommon), Gauntlets | Hammer | | |
| Wands | **Spark Wand** | **Ember Wand**, **Frost Wand**, *Echo Wand* | *Static Wand* | |
| Books | | *Fork Bomb*, *Firewall* | **Garbage Collection**, *Cold Storage* | **Full Attention** |
| Summoner | *Tagging Whip* | *Wolf Whistle* | | |
| Offhand | | Glider | Content Filter, Moderation Layer | Refusal |

The 35 benched gun builds keep the tier they have ([m1b/arsenal.md](m1b/arsenal.md) §2). One that comes back gets a trick first, and its tier from §2 above. The starting revolver is Common and never drops.

**Passives**

| Common | Uncommon | Rare | Legendary |
|---|---|---|---|
| **Headroom** | **Fine-Tune** | **Zero-Shot** | System Prompt |
| **Low Latency** | **Air Gap** | Recursion | Ensemble |
| **Stack Trace** | **Gradient Descent** | Last Token | Bottomless Context |
| **Warm Cache** | **Autocomplete** (was Common) | Attention Head | Second Opinion (needs a new effect) |
| **Lazy Loading** | Chain of Thought | Backprop | |
| **Retry** (was Uncommon) | Overfit, Fork, Ricochet Policy | Tail Call (**Proposed**, §7) | |
| Bigger Context | Rubber Duck (was Common) | | |

**Accessories and armour**

| | Common | Uncommon | Rare |
|---|---|---|---|
| Jewellery | **Checksum Ring**, **Rate Limit Bracelet** | **Heartbeat Pendant**, Sandbox Bracelet, Firewall Bracelet, Warm Standby Locket (was Rare) | Failover Necklace |
| Armour | **Chainmail** | **Iron**, Sandbox Set | Diamond, Overclocked Set, Legacy Set |

**No tier:** **Scrolls of Pulse, Interrupt and Blink**, *Snapshot*; **Hard Reset**, *Rate Limiter*; **Hotfix**, **Patch**, Rollback, Hot Reload, **Golden Apple**; **Heart Piece**, **Heart Container**;
Slam, Wall Kick, Leap; **Hookshot** and every other branch tool. **Cursed:** Rate Limit, Hallucination, Temperature 2.0.

**What moved, and why**
- **Chakram to Common:** it is a starting weapon, like the Blade and the Spark Wand.
- **Autocomplete and Retry swap:** a free bolt every fourth hit is something new happening, a chance to save a bullet is a number.
- **Rubber Duck to Uncommon,** by the same rule: something happens when you are hit.
- **Warm Standby Locket to Uncommon:** twice a small heal is nothing to play for.
- **Cut the Redundancy Ring** (planned): it is Headroom again, only worse.
- **Glider** goes with the offhand items. It never opens a secret (COMBAT §2.5).

**Gaps** the next items should fill, in this order: Rare passives, then a first Legendary passive, a Rare melee weapon, a Rare accessory.

## 7. Movement (Proposed, waiting for james)

james, 2026-12-27: "I like the new bhop double jump its good but i worry it makes some of our other movement items irrelevant should we update those to feel better too or maybe move this cool
bhop leap to a seperate rare or epic item and go back to a simple double jump".

**We suggest splitting it.** Until james answers, nothing changes in the game.

| | Everyone, from the start | **Tail Call**, a Rare passive |
|---|---|---|
| Double jump | Turns your speed to where the keys point, with a small push | A stronger push |
| Landing | An ordinary landing | Jump as you land and you keep your speed |
| Chaining | No | Yes. This is the bhop |
| A second copy | | A higher top speed |

- **Why:** the plain jump stays nice to use, the bhop becomes something to find, and Leap is the long jump again.
- **It also helps levels.** A chained double jump covers about 14 blocks today, a single one about 10. If the bhop is an item, ordinary gaps can be built for the single jump. Secrets still have to hold
  against the bhop, so ROOMS §2d keeps its 17.
- **The price:** a Rare passive turns up in few runs. So it also gets a playground button, and it is the first thing to put in an early challenge as an unlock.
- **Leap, Wall Kick and Slam** stay moves from the big chest: no tier, for the whole party.

## 8. What the code does differently today

For the thread that owns the loot code. None of it touches damage.

| # | Change | Where |
|---|---|---|
| 1 | Passives, accessories and armour roll the tier first, with §3's table. Today each has a weight, so every new Common makes Rares rarer | `items/ItemLoot`, and one shared table instead of `LootTuning.RARITY_WEIGHTS` |
| 2 | Thin tiers pass their share down. Today an empty weapon tier passes it **up** first | `WeaponLoot.pick` |
| 3 | Grade 3 weapons 0/0/67/33. Today 0/15/57/28 | `LootTuning` |
| 4 | Supplies drawn by weight, not by tier | `WeaponLoot` |
| 5 | Fewer weapons from 4 on | `LootRolls.roll` |
| 6 | Only what you can use | `ItemLoot` |
| 7 | New tiers: Chakram, Autocomplete, Retry, iron armour. None for scrolls, grenades, hearts, Hookshot, Tool Use | Where each is registered |
| 8 | Our colours and the word on the card. Minecraft's `Rarity` can be extended through NeoForge, so `getRarity()` can stay the one place a tier is kept | `GunBuilds.Tier` moves out of the gun package, because everything uses it |
| 9 | Shop prices by tier | `Economy`, `SiteLoot.stock` |
| 10 | Stacks of 64 for passives and accessories | `ItemTuning.PASSIVE_STACK`, `PassiveItem` |

**Tests:** 4,000 rolls for each grade match §3 within a point or two; every item that drops has a tier or is on the no-tier list; adding a made-up Common leaves the odds of a Rare as they were;
two of any stackable item from two sources make one stack.

## 9. How it grows

- **The odds stay the same in every layer.** Later layers feel richer because the pool is deeper, there are more Tokens and more of the chests are large. A Rare means the same in layer 1 and layer 4.
- **More large chests:** about one in six in layer 1, one in four from layer 3. First guess, to settle once a run crosses two layers.
- **Prices** rise with what a layer pays, so that a branch always buys about the same. That is measured when layer 2 exists.
- **One pool for all worlds.** A world may add items, never keep them to itself.
- **More enemies need no change here.** They pay Tokens by their health.
- **Unlocks** add items to a tier. They never change its odds.

| Items that drop | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Weapons and spells: now | 4 | 3 | 3 | 3 |
| Weapons and spells: first complete run | 6 | 9 | 9 | 6 |
| Passives: now | 6 | 4 | 1 | 0 |
| Passives: first complete run | 10 | 12 | 8 | 4 |
| Accessories and armour: now | 6 | 5 | 0 | 0 |
| Accessories and armour: first complete run | 8 | 10 | 5 | 0 |

(Four pieces of armour count as four.)

**Strength, for later.** When numbers are tuned, compare each weapon's damage over ten seconds in the same fight with the Blade's. Yardstick: Common 1, Uncommon 1.15, Rare 1.3, Legendary 1.5. Measured, not applied.
A bigger gap than that would make a Common find worthless.

## 10. For the chest models

What the chest thread needs from this page, on top of [CHESTS.md](CHESTS.md):

- **Model by kind and grade, never by what is inside.** Small is grade 1, weapon and large 2, golden 3. Medical and supply have none.
- **The light and the item's glow take the tier's colour** from §2, from the best item with a tier. Only supplies inside: white. Read the colour from the one place in code (§8), don't copy it.
- **Best last** means highest tier; a weapon goes before a passive of the same tier.
- **Two copies in one chest** show as one with ×2 and are taken as one stack.
- **Legendary** gets the sound, the beam and the line in chat. It is rare enough: about 6 in 10 players who open every chest of a layer see one, nearly always a weapon.
