# Tiers: how rare a thing is, and where it comes from

One system for weapons, spells and passives. Jewellery is a passive like any other (**Decided**, james, 2026-12-28). **This page owns the tier of every item,** built or planned, and the odds.
Prices are in [LOOT.md](LOOT.md), chests in [CHESTS.md](CHESTS.md), what an item does in [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md).

james left the setup to us (2026-12-27: "you decide how we set that up and sort weapons and items and all that stuff"), so all of it is Claude's call unless marked.
§2a says how hard a weapon of each tier hits, and what its versions do to that.
§8 says where it lives in code and what isn't built.

## 1. Two words

| Word | Is about | Values |
|---|---|---|
| **Tier** | An item. How special it is | Common, Uncommon, Rare, Legendary |
| **Grade** | A source, such as a chest. How good its odds are | 1, 2, 3 |

Older notes say "loot tier 1 to 3" for grade.

## 2. What a tier means

A tier says **how much an item changes the way you play**. For a weapon it also sets how hard it hits (§2a), by less than its trick is worth.

| Tier | Colour | A passive | A weapon or spell | In a run |
|---|---|---|---|---|
| **Common** | White | A number that is always useful. You never mind a fifth one | Does one thing well. A run can be won with it | Many |
| **Uncommon** | Green `5FE36B` | Something new happens, when you do a certain thing | Has a trick | Several per layer |
| **Rare** | Blue `4FA3FF` | You start playing for it | The trick decides how you fight | A few per layer, most of them promised (§3b) |
| **Legendary** | Red `FF5A4D` | A rule of the game changes for you | You build the run round it | About one in a run, late. Never certain, always remembered |

- **Deciding a new item's tier:** read its effect in one sentence. Only a number: Common. "When you...": Uncommon. If players would change what they do in every fight: Rare.
  If friends would come to look: Legendary.
- **The colours are Risk of Rain 2's,** white, green and red (**Decided**, james, 2026-12-28: "the same color coding as ror2"), with blue for Rare, because we have a tier more.
- **You see the tier before you read anything** (james, same day). In a chest an item flies out with a ribbon in its colour and keeps a star of it (CHESTS §3). In the pack and the hotbar it has a frame round its slot, thin for Common, and its card has an edge in its colour. Code: `items/client/TierLook`.
- **The tier is written on the card as a word,** too, for anyone who can't tell the colours apart.
- **Why not Minecraft's colours:** its yellow and light purple sit close to our orange and purple, and those mean danger (COMBAT §1).
- **Starting weapons are Common,** all three. None is a better start than another.

## 2a. How hard a tier hits

**Decided** (james, 2026-12-29, after a run with the Blade and a Legacy Code that carried it through layer 3): rarer weapons hit harder, an early weapon needs its updates to keep up, and melee, magic and guns
of one tier do about the same, "so one starting kit doesnt feel overpowered". The numbers are **Claude's call**, worked out from the code and not from fights.

**The measure:** damage a second on one enemy when everything lands, a magazine emptied and reloaded over and over, a big spell cast as often as it comes back. Version 1, no items.

| Tier | Melee | Ranged: guns, magic, thrown |
|---|---|---|
| Common | 40 | 28 |
| Uncommon | 46 | 32 |
| Rare | 54 | 38 |
| Legendary | 64 | 45 |

- **Ranged does 70% of melee.** It is paid for in safety: a blade has to stand where the shots are. Before this the guns did 6 to 27 a second and the wands about 18, against 40 to 56 for melee, which is why the Blade set felt so strong.
- **Magic whose shots find their own way does 85% of that** (Spark Wand, Stack Overflow). **A weapon whose every hit is a blast does 80%** on the one it was aimed at (Rubber Duck Launcher, Ember Staff, Bubble Sort, Overclock).
- **A step is about 15%,** and Legendary is 60% over Common. Before, Legendary melee was 40% over Common.
- **Everything is within a tenth of its number,** and tests fail if it isn't (`MeleeGameTests.chainsKeepToTheirTier`, `WeaponGameTests.rangedKeepsToItsTier`). The numbers are in `combat/loot/TierPower`.
- **Guns on Iron's Arms' frames** are multiplied up to it (`combat/gun/GunPower`, table in [m1b/arsenal.md](m1b/arsenal.md) §2d). A plain frame does 28, and a build's modifiers add to that, so pool guns sit at or above their tier's number.
- **Not measured this way:** Reply All (44 by itself, and 18 more for every shot sent back), and what a weapon does to a crowd. Area and reach are what the tricks are for.

**Versions** (COMBAT §2.2a). Each one adds **25%** of the first one's damage, and enemy health follows the difficulty in full (LOOT, "Difficulty"). Together:

| On layer | A weapon of that layer | One left at v1 | Before this change, v1 |
|---|---|---|---|
| 2 | as strong against its enemies as on layer 1 | about 20% behind | about 13% behind |
| 3 | the same | about 33% behind | about 23% behind |
| 4 | a little ahead | about 43% behind | about 31% behind |

So a weapon kept up to date at the shrine stays where it was, and an old favourite has to be updated or replaced. A v3 Common does more than a v1 Rare.

**The gaps the numbers showed,** and what filled them: every kind had a weapon in every tier except wands, with no Common but the starting one and no Legendary. Someone who starts with the wand gets half
their weapons as wands (§3), so in those two tiers they never did. **Prompt Wand** (Common, now Hop Count) and **Stack Overflow** (then Legendary) are new ([MAGIC.md](MAGIC.md) §2). Thrown weapons still have no Rare or Legendary;
nobody starts with one, so that waits.
**A wand's tier follows how impressive it looks** (**Decided**, james, 2026-12-31): the plain ones are low, the biggest spectacles are Legendary. The starting wand stays Common.
**Rare had one wand,** Dark Mode, so whoever started with the wand saw it again and again (james, 2026-12-29). Seven more wands came that day, three of them Rare: [MAGIC.md](MAGIC.md) §2.

**Without a tier:** Tokens, food, ammo, healing, Heart Pieces and Containers, and branch tools. Slam, Wall Kick and Leap are Uncommon passives (COMBAT §2.5).
You use them up, or everybody gets them. Their names are white and they are drawn by weight (§3).

**Cursed** is not a fifth tier. It is a mark in dark red for a strong effect with a price. Only Claude's deals give it, no chest ever does.

## 3. The odds

**The tier is rolled first, then the kind, then the item.** So adding a tenth Common never makes Rares rarer, and nobody has to rebalance a table to add an item.

| Grade | | Common | Uncommon | Rare | Legendary | Legendary until 0.2.2 |
|---|---|---|---|---|---|---|
| **1** | Weapon | 45 | 42 | 12.5 | 0.5 | 1 |
| | Passive | 80 | 16 | 3.5 | 0.5 | 1 |
| **2** | Weapon | 12 | 48 | 34 | 6 | 12 |
| | Passive | 36 | 50 | 12.5 | 1.5 | 2 |
| **3** | Weapon | 0 | 0 | 82 | 18 | 33 |
| | Passive | 0 | 64 | 30 | 6 | 8 |
| ~~First chest of a run~~ (gone 2026-12-30: no chest promises a Rare weapon) | Weapon | 0 | 0 | 95 | 5 | 15 |

**These are the odds of layer 3. Earlier layers give fewer Rares and far fewer Legendaries: §3b.**

- **A dearer chest has a floor under it** (james after playtest four: rarity of item and chest "should be paired better and matter more"). A large chest gives nothing Common, a weapon chest no Common weapon, a golden
  one two Rare or better passives. **Weapons are only in weapon chests since 2026-12-30** ([CHESTS.md](CHESTS.md) §2); what this page says of a small, large or golden chest's weapon is how it was. What the roll had below the floor comes up at the floor, on every layer.
- **More of what you began with** (james, same day: "not guarenteed but more significantly more often"; after b6: a weapon of another sort "should be the exception"). Three in four weapons are of your starting set's sort outright (`LootTuning.KIT_WEAPON`), if their tier has one you don't carry; the rest
  roll as for anyone. The tier is never touched. Of a small chest's weapons: melee 25% to 80% with the Blade, guns 39% to 85% with the revolver, magic 36% to 83% with the wand.
  **Whoever never picked a set counts as the Blade,** since that is what they are handed (b6: a friend with the Blade found Dark Mode three times).
  Passives with your sort's tag (§6a) come up 2.5 times as often within their tier. The shop has other things for each player, but rolls them for nobody in particular.
- **Three Commons pull a sort the same way** (james, b6: "like the default chance that's applied when picking a kit but you can stack it with items to really just go for melee or magic or guns").
  **Close Reading** for melee, **Bullet Points** for guns, **Spell Check** for magic. One makes 25% of your weapons its sort outright (`LootTuning.PULL`), more add less (§5), never past 90%.
  **The items roll first, and the starting set takes its three quarters of what they leave.** So an item of your own sort adds little (75% outright, 81% with one, 85% with two, never past 97.5%),
  and an item of another sort is the way out of your set: with the Blade, guns are 10% of your weapons, 32% with one Bullet Points, 45% with two, 63% with five. Items that ask for more than every roll share it in proportion.
  They count in chests and at the weapon shrine. **The starting set doesn't count at the shrine, the items do** (**Claude's call:** the shrine is where you go to change sort). A chest the director leans is left alone.
  Blade, two Close Readings and a Spell Check, 4,000 weapons: 69% melee, 27% wands, 4% guns from chests; 48%, 38% and 14% at the shrine.
- **Why weapons have better odds:** you hold one at a time and want an exciting one early. Passives add up, so their Rares have to stay rare.
- **A thin tier waits its turn.** A tier counts in full once it holds 4 passives or 3 weapons. With fewer it gets that fraction of its share, and the rest goes to the tier below.
  Seven Legendary passives are in the game, so the tier has its full share. A locked one counts too (UNLOCKS §1).
- **Kinds within a tier:** guns 45, magic 40, melee and thrown 30. Passives share a tier equally.
  Melee was 12 while there were 16 melee weapons; at 40 it is 30, so each comes up about as often as one did then (**Claude's call**, 2026-12-31).
  **A kind with one weapon in the tier counts half** (`LootTuning.LONE`, **Claude's call**): Dark Mode is the only Rare wand and was a third of all Rare weapons. Now about a fifth.
- **Only what you can use.** An item that needs a gun or a wand is offered only to someone who carries one: Lazy Loading, Retry, Last Token, Warm Cache. The shop shows the same goods to everyone, so there it doesn't apply.
- **Never a weapon you carry.** If you carry all of a tier, you get the tier above.
- **Not again what you left in a chest.** A run remembers every weapon it rolled for you (`combat/loot/Offered`, kept by the save). One of those comes again only when its tier has nothing else you don't carry. The shop and the weapon shrine don't look.
- **Utilities** roll their tier first, then by weight. Supply chests and elites roll them at the layer's grade ([UTILITIES.md](UTILITIES.md) §3).
- **Healing** from a small chest is an Update for your Hotfix, one chest in four, and a passive once it is version 5 (COMBAT §2.9). Patches are in supply chests, not in the chests for Tokens ([CHESTS.md](CHESTS.md) §2).

**Weapons a layer.** A weapon chest gives two, and a layer has one or two of them; with the shop's one, the big chest and the last boss that is 5 to 7 on offer, for COMBAT §2.8's aim of 3 taken.
Until 2026-12-30 small, large and golden chests held weapons too, less often from 4 carried weapons on.

## 3a. Luck

**Claude's call**, after james: chests and rewards should scale "with a luck factor that should be a new item too". Code: `combat/Luck`, over the stat `LUCK`.

- **0 is normal, and a first Lucky Seed is worth 1.** More copies add less, and never reach 4 (§5).
- **Each point is half another try, and the best try counts.** So luck multiplies small chances and hardly touches big ones:

| Points | A 1% chance | 5% | 15% | 40% | Rare or better, small chest | Rare or better, large chest |
|---|---|---|---|---|---|---|
| 0 | 1% | 5% | 15% | 40% | 4% | 15% |
| 1 | 1.5% | 7.4% | 22% | 54% | 5.9% | 22% |
| 2 | 2% | 9.8% | 28% | 64% | 7.8% | 28% |
| 3 | 2.5% | 12% | 33% | 72% | 9.7% | 33% |

- **Your own luck** counts for the tier of whatever is rolled for you (chests, drops), for your crits, and for every item that says "chance".
- **The party's luck,** its average, decides how many chests stand in a layer and how good they are (the chests own that rule: [CHESTS.md](CHESTS.md)). It is taken when the layer before is won, so it does nothing on layer 1.
- **Never for money.** Prices, Tokens and the shop's shelves don't know about luck, so a lucky player isn't also a rich one.
- **Six points are the most a tier's roll listens to** (`LootOdds.MOST_LUCK`, **Claude's call**): four tries. Lucky Seeds alone never get there, and a stack of Cherry-Picks can't turn every small chest into a golden one.
  Luck multiplies what the layer allows (§3b), so on layer 1 even six points make a small chest's Legendary one in 500.
- **A seeded roll stays the same roll.** Luck takes no extra number from the random source, and the same seed with more luck never gives a lower tier.

For code: `Luck.of(player)`, `Luck.party(players)`, `Luck.chance(chance, luck)`, `Luck.roll(player, chance)` for "does it happen", `Luck.best(random, luck)` for "how good", and `LootOdds.roll(grade, held, luck, random)`.

## 3b. By layer: Legendaries come late

**Decided** (james, 2026-12-30): "you shouldnt be seeing a red down there except very very rarely legendaries generally come later in the run like in ror2 in the later layers you get better chest quality but even
then not too much more", and they "should feel like a real reward like the red items in ror2". The numbers are **Claude's call**.

| Of a row's share in §3, a layer keeps | Layer 1 | Layer 2 | Layer 3 and after |
|---|---|---|---|
| Legendary | a tenth | two fifths | all |
| Rare | three fifths | four fifths | all |

What a layer doesn't keep goes to the tier below. A floor stays a floor: a golden chest's weapon is Rare or better on layer 1 too. The same holds for the shop's shelves, the big chest and the final boss.
Outside a run, as in the playground, the odds are layer 3's; CHESTS there has **Real loot of layer** to roll as layer 1 or 2.

**What somebody finds who opens everything** a layer has: all fourteen chests, the best of the big chest's three, and what the final boss leaves. Rolled 3,000 times each with the real chests (`EconomyGameTests.legendariesComeLate`, `[rarity]` in the log):

| Things with a tier | Common | Uncommon | Rare | Legendary | Legendary until 0.2.2 |
|---|---|---|---|---|---|
| Layer 1 | 9.2 | 10.8 | 6.0 | **0.09** | 1.80 |
| Layer 2 | 9.4 | 10.2 | 5.6 | **0.36** | 1.81 |
| Layer 3 | 9.4 | 9.5 | 5.7 | **0.92** | 1.81 |
| **A whole run** | 28 | 30.5 | 17.3 | **1.36** | **5.4** |

| Legendaries in one | Layer 1 | Layer 2 | Layer 3 | Until 0.2.2, any layer |
|---|---|---|---|---|
| Small chest | 0.002 | 0.004 | 0.008 | 0.016 |
| Weapon chest (since 2026-12-31: a red one's chance) | 0.005 | 0.03 | 0.09 | 0.144 |
| Large chest | 0.007 | 0.029 | 0.076 | 0.144 |
| Golden chest | 0.025 | 0.112 | 0.295 | 0.495 |
| Big chest, if you take the best | 0.019 | 0.087 | 0.222 | 0.372 |
| Final boss | 0.005 | 0.032 | 0.077 | 0.141 |
| First chest of a run (until 2026-12-30) | 0.004 | | | 0.164 |
| Three gambles on a Rare weapon (§4) | 0.06 | 0.14 | 0.27 | 0.58 to 0.73 |

- **So:** one player in eleven who opens everything sees a red on layer 1, one in three on layer 2, and layer 3 nearly always has one for somebody in a party. Whoever finishes two branches a layer and leaves the
  golden chests shut finds about 0.9 in a run. Before, it was nearly two a layer from the first layer on.
- **The golden chest is where to look.** A third of a layer's Legendaries are in it, and it is the chest that takes the third branch to pay for ([LOOT.md](LOOT.md), "The sums").
- **Rares hardly moved, and most are promised:** of layer 1's six, four are the first chest's weapon, the big chest's pick and the golden chest's two.
  Three in four finds on layer 1 are Common or Uncommon.
- **Most Legendary weapons are earned** ([UNLOCKS.md](UNLOCKS.md)): a new profile has three that can drop. The odds of the tier don't depend on it.
- **The weapon shrine was the leak.** A gamble came back one tier higher 25 to 40% of the time, from Rare to Legendary as from Common to Uncommon: three gambles on layer 1, for the price of three small chests,
  made a Legendary of the first chest's Rare weapon more often than not. That one step is now 2%, 5% and 10% by layer (`LootTuning.REROLL_LEGENDARY_CHANCE`); the steps below it are as they were.
- **The test fails** when a layer gives more than 0.15, 0.5 or 1.2 Legendaries to whoever opens everything, a whole run less than 0.6 or more than 1.8, or three gambles on layer 1 more than one in ten.
  A new chest, source or row of odds is counted by itself; a new way to get a Legendary that is no chest has to be added to it.

## 4. Where each grade is found

| Source | Grade | The promise |
|---|---|---|
| Small chest | 1 | Something useful, mostly Common |
| Weapon chest | by its rarity, not a grade ([LOOT.md](LOOT.md), "Chests") | Two weapons, whatever you carry, never a Common one |
| Large chest | 2 | Nothing Common |
| **Golden chest** | 3 | **Two Rare or Legendary passives, and nothing Common** |
| Big chest | 3 | One of three to choose: a movement item, or a Rare or Legendary weapon or passive |
| Medical chest, supply chest | | No tiers. Healing and supplies |
| Shop | 2 | You see it before you pay |
| Food shop | | No tiers. In every layer, a helping for the price of a small chest |
| Weapon shrine, gamble | | A weapon of the same tier, or one higher: 25 to 40% of the time by layer, and 2, 5 or 10% from Rare to Legendary (§3b) |
| Copy Press | | A copy of the passive it shows, for one of yours of the same tier. What it shows has odds of its own by layer (COMBAT §2.2b) |
| Final fight of a layer | 2 | A weapon, a passive and a Heart Container |
| Ordinary enemies | | Tokens and supplies, never an item |

- **Mostly low, now and then high,** as in Risk of Rain 2: of a layer's fourteen chests nine are small, two large and one golden ([LOOT.md](LOOT.md)).
- **Secrets hold the high-level ones:** one golden and one large per layer, at spots that take two different moves (ROOMS §2d). A golden chest in the open is a once in twenty runs event.
- **The chest shows its grade, the light shows the tier.** From far off the model tells you how good the odds are. When the lid opens, the colour of the best item inside comes out first.
- **Everyone rolls for themselves,** and nobody sees what they can't take (**Decided**, CHESTS §1). A friend's Legendary is announced in chat with its name, so there is something to be happy or jealous about.

**The shop asks for the tier:**

| Tokens on layer 1 | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Weapon | 25 | 40 | 65 | 120 |
| Passive | 20 | 30 | 50 | 100 |

A quarter more than until 0.2.2, as chests are dearer. A Legendary on a shelf is as rare as in a weapon or large chest of that layer.

## 5. Stacking

**The same item is always one stack,** wherever it came from. A Common passive should fill one slot, not five. So nothing that depends on the chest, the shop or the player may be written on the item.

| Kind | One slot holds |
|---|---|
| Passive | 64 |
| Weapon, spell | 1. Two of the same don't add up; an old one is what the weapon shrine is for |
| Utility item | 5, 4, 3 or 2 by tier |
| Hotfix | 1, and you only ever have one. Patches and Updates go into it as you pick them up |

**Carry as many as you find, and copies add up as in Risk of Rain 2** (**Decided**, james, 2026-12-27). The curves and limits below are **Claude's call**, awaiting playtest.
There are two, as there ([its item stacking](https://riskofrain2.wiki.gg/wiki/Item_Stacking)):

- **Linear:** every copy counts in full, for ever. For damage and health, where more is just more.
- **Up to L:** every copy adds something, each less than the one before, and all together never as much as L copies: `L·n / (n + L − 1)`. For what breaks the game at some amount: chances, damage taken, speed, cooldowns.

**One copy is always worth exactly one.** So a curve never changes the item itself, only what the next ones add.

| Item | Curve | 1 | 2 | 5 | 10 | Never reaches |
|---|---|---|---|---|---|---|
| Headroom, hearts | Linear | +1 | +2 | +5 | +10 | no limit |
| Autocomplete, bolt damage | Linear | 4 | 8 | 20 | 40 | no limit |
| Stack Trace, damage taken by the marked | Linear | +10% | +20% | +50% | +100% | no limit |
| Fine-Tune, the most it builds up to | Linear | +40% | +60% | +120% | +220% | no limit |
| Zero-Shot, on top of the crit | Linear | +0% | +50% | +200% | +450% | no limit |
| Gradient Descent, damage per block fallen | Linear | 2 | 4 | 10 | 20 | no limit |
| Air Gap, damage | Linear | +20% | +40% | +100% | +200% | no limit |
| Air Gap, less damage taken | Up to 2.5 | 15% | 21% | 29% | 33% | 37.5% |
| Drop Table and Skip Connection, damage where you land | Linear | ×1 | ×2 | ×5 | ×10 | no limit |
| Skip Connection, until the next Leap | Up to 2 | 1.5 s | 1.15 s | 0.9 s | 0.85 s | 0.75 s |
| Bounce Buffer, damage for 3 s after a kick | Linear | +15% | +30% | +75% | +150% | no limit |
| Low Latency | Up to 20 | +10% | +19% | +42% | +69% | +200% |
| Shortcut, movement speed | Up to 3 | +12% | +18% | +26% | +30% | +36% |
| Turbo Button, movement speed, attack speed and fire rate alike | Up to 3.5 | +6% | +9% | +14% | +17% | +21% |
| Lazy Loading | Up to 20 | +30% | +57% | +125% | +207% | +600% |
| Warm Cache, per kill | Up to 6 | 0.5 s | 0.9 s | 1.5 s | 2.0 s | 3 s |
| Retry | Up to 5 | 15% | 25% | 42% | 54% | 75% |
| Tail Call, top speed in blocks a tick | Up to 2 | 0.650 | 0.667 | 0.683 | 0.691 | 0.7 |
| Checksum Ring | Up to 4 | 6% | 10% | 15% | 18% | 24% |
| Close Reading, Bullet Points, Spell Check: weapons of their sort for sure (§3) | Up to 3.6 | 25% | 39% | 59% | 71% | 90% |
| Rate Limit Bracelet, cut past 3 hearts a second | Up to 1.8 | 50% | 64% | 78% | 83% | 90% |
| Attention Head, damage a shot at full focus | Linear | 8 | 16 | 40 | 80 | no limit |
| Backprop, times what you took, and the most it stores | Linear | ×10, 60 | ×20, 120 | ×50, 300 | ×100, 600 | no limit |
| Warm Boot Band, of the hit over 3 s | Linear | 300% | 600% | 1500% | 3000% | no limit |
| Cold Boot Band, of the hit | Linear | 250% | 500% | 1250% | 2500% | no limit |
| Fan-Out, damage of each bolt | Linear | ×1 | ×1.5 | ×3 | ×5.5 | no limit |
| Broadcast Storm, damage of each strike | Linear | 6 | 12 | 30 | 60 | no limit |
| Blast Radius, of every hit | Linear | 40% | 80% | 200% | 400% | no limit |
| Critical Path, on top of a crit's double damage | Linear | +100% | +200% | +500% | +1000% | no limit |
| Cherry-Pick, luck (§3a) | Linear | 2 | 4 | 10 | 20 | no limit |
| Swap Space, damage for each different item | Once | +2% | +2% | +2% | +2% | one copy |
| Cascading Failure, share of full health | Linear | 60% | 120% | 300% | 600% | no limit |
| Orphan Process, damage of each bolt | Linear | 10 | 20 | 50 | 100 | no limit |
| Lucky Seed, luck (§3a) | Up to 4 | 1 | 1.6 | 2.5 | 3.1 | 4 |
| Memory Leak, chance to bleed | Up to 6 | 15% | 26% | 45% | 60% | 90% |
| High Confidence, crit chance | Up to 8 | +10% | +18% | +33% | +47% | +80% |
| Positive Feedback, attack speed for each crit | Up to 6 | 10% | 17% | 30% | 40% | 60% |
| Burn Rate, damage a second | Linear | 3 | 6 | 15 | 30 | no limit |
| Chain of Thought, share of the hit | Linear | 60% | 120% | 300% | 600% | no limit |
| Webhook, share of the hit | Linear | 300% | 600% | 1500% | 3000% | no limit |
| Bug Report, more damage | Linear | +25% | +50% | +125% | +250% | no limit |
| Segfault, damage a second of each bleed | Linear | 2 | 4 | 10 | 20 | no limit |
| Heartbeat Pendant, half a heart every | Up to 5 | 10.0 s | 6.0 s | 3.6 s | 2.8 s | 2 s |
| Rounding Ring, hearts off every hit | Up to 4 | 0.25 | 0.4 | 0.63 | 0.77 | 1 |
| Grace Period, off the first hit | Up to 2.5 | 30% | 43% | 58% | 65% | 75% |
| Firewall Bracelet, off enemy shots | Up to 3 | 15% | 22% | 32% | 38% | 45% |
| Backoff Anklet, off each next hit | Up to 2.5 | 8% | 11% | 15% | 17% | 20% |
| Circuit Breaker, ready after | Up to 2.5 | 10 s | 7 s | 5.2 s | 4.6 s | 4 s |
| Failover Necklace, golden hearts | Linear | 4 | 8 | 20 | 40 | no limit |
| Backport, hearts over 4 s | Linear | 2 | 4 | 10 | 20 | no limit |
| Hot Reload, how long | Up to 4 | 5 s | 8 s | 12.5 s | 15.4 s | 20 s |
| Rollback, hearts for each charge | Linear | 2 | 4 | 10 | 20 | no limit |
| Pretraining, damage for each branch finished | Linear | +6% | +12% | +30% | +60% | no limit |
| Overfitting, damage for each copy in the biggest stack, 15 at most | Linear | +5% | +10% | +25% | +50% | no limit |
| Frozen Weights, damage for each heart you can have | Linear | +2% | +4% | +10% | +20% | no limit |
| Token Limit, crit chance for every 10 Tokens carried | Linear | +1% | +2% | +5% | +10% | 40% in all |

**Rules for a new item**

- It names its curve or it doesn't compile (`Passive`), and its card says what a second copy does (`item.killclaude.<id>.stack`) or the tests fail. "Nothing" is not an answer.
- Pick linear unless a large number of copies would make you unkillable, make something free or instant, or outrun the level. Then choose the limit first: what may 64 copies do at most?
- An effect that is two things may need two curves, as Air Gap has.

**Open:** every different item takes an inventory slot. With the 25 or more passives of the first complete run that fills the inventory, so they may need a row of their own.

## 6. Every item, sorted

**Bold** drops today. *Italic* is built but benched. The rest is planned.

**Weapons and spells**

| | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Guns | **Token Stream**, **Rubber Duck Launcher**, Hot Take | **Hot Path**, **Pop-Up Blocker**, Cold Start | **Breaking Change**, **Full Stop**, **Kernel Panic**, **Beam Search**, Stochastic Parrot, Prompt Injector | **Edge Case**, **Long Context**, **404**, **Ship It**, **Uplink** |
| Melee | **Blade**, **Backslash**, **Bit Shift**, **Brute Force**, **LGTM**, **Mechanical Keyboard**, **Pointer**, **Git Pull**, **Heap Dump**, **Semicolon**, **Knuckle Sandwich**, **Patch Cable**, Gauntlets | **Tab and Shift**, **Merge Conflict**, **Force Quit**, **Kill Switch**, **Return Statement**, **Ping**, **Breakpoint**, **Counterweight**, **Off By One**, **Two Factor**, **Tether** | **Backdraft**, **Legacy Code**, **Ban Hammer**, **Absolute Zero**, **Cron Job**, **Five Nines**, **Paper Cut**, **High Voltage**, **Daisy Chain**, **Observer** | **Zero Latency**, **Singularity**, **Hard Fork**, **Reply All**, **Main Branch**, **Split Brain**, **God Object** |
| Thrown | **Cherry Picks** | **Throw Exception** | | |
| Magic | **Spark Wand**, **Hop Count**, **Callback**, **Extended Thinking** | **Frost Wand**, **Heavy Load**, **Bubble Sort**, *Echo Wand* | **Ember Staff**, **Dark Mode**, **Spin Lock**, **Stack Overflow**, *Static Wand* | **Floating Point**, **Overclock**, **Cutting Edge** |
| Summoner | *Tagging Whip* | *Wolf Whistle* | | |
| Offhand | | Glider | Content Filter, Moderation Layer | Refusal |

The table names only the guns with a trick of their own. The other 35 builds that drop, with their tiers, are in [m1b/arsenal.md](m1b/arsenal.md) §2. None is Legendary. The starting revolver is Common and never drops.

**Passives**

| Tier | In the game | Planned |
|---|---|---|
| Common | **Headroom**, **Low Latency**, **Shortcut**, **Turbo Button**, **Stack Trace**, **Warm Cache**, **Lazy Loading**, **Retry**, **Backport**, **Memory Leak**, **High Confidence**, **Checksum Ring**, **Rate Limit Bracelet**, **Rounding Ring**, **Grace Period**, **Close Reading**, **Bullet Points**, **Spell Check** | Bigger Context |
| Uncommon | Moving: **Tail Call**, **Drop Table**, **Bounce Buffer**, **Skip Connection** (§7), **Air Gap**, **Gradient Descent**. The bands: **Warm Boot Band**, **Cold Boot Band**. The rest: **Fine-Tune**, **Autocomplete**, **Hot Reload**, **Chain of Thought**, **Lucky Seed**, **Positive Feedback**, **Burn Rate**, **Webhook**, **Bug Report**, **Heartbeat Pendant**, **Firewall Bracelet**, **Backoff Anklet** | Overfit, Fork, Ricochet Policy, Rubber Duck, Sandbox Bracelet, Warm Standby Locket |
| Rare | **Zero-Shot**, **Attention Head**, **Backprop**, **Rollback**, **Swap Space**, **Segfault**, **Failover Necklace**, **Circuit Breaker** | Recursion, Last Token |
| Legendary | **Cascading Failure**, **Orphan Process**, **Fan-Out**, **Broadcast Storm**, **Blast Radius**, **Critical Path**, **Cherry-Pick** | System Prompt, Bottomless Context, Second Opinion (needs a new effect) |

**Only in the locals' shops** ([LOCALS.md](LOCALS.md) §4), all Rare: **Pretraining**, **Overfitting**, **Frozen Weights**, **Regularization**, **Quick Draw**. No chest and no odds count them. **Token Limit** was the sixth, sold in The Cache; it is in the chests' Rare pool since that world left (**Claude's call**, 2026-12-30).

**Every item that moves you is Uncommon** (**Decided**, james, 2026-12-28), Tail Call too.

**No tier:** **Hotfix**, **Patch**, **Update**; **Heart Piece**, **Heart Container**;
**Hookshot** and every other branch tool. **Cursed:** Rate Limit, Hallucination, Temperature 2.0.

**What moved, and why**
- **Autocomplete and Retry swap:** a free bolt every fourth hit is something new happening, a chance to save a bullet is a number.
- **Rubber Duck to Uncommon,** by the same rule: something happens when you are hit.
- **Warm Standby Locket is Uncommon:** twice a small heal is nothing to play for.
- **Cut the Redundancy Ring** (planned): it is Headroom again, only worse.
- **Glider** goes with the offhand items. It never opens a secret (COMBAT §2.5).

Utility items have tiers of their own ([UTILITIES.md](UTILITIES.md)).

**Gaps** the next items should fill, in this order: more Common passives, a Rare and a Legendary weapon to throw, and what COMBAT §3a lists as missing from the builds.

## 6a. Whom an item suits

Every weapon and passive has tags. They are a hint for whoever chooses between items, first of all Claude as the director ([AI_DIRECTOR.md](AI_DIRECTOR.md)): an item suits someone whose weapons share a tag with it. Speed, Tanky and Healing go mostly by how someone plays or how hurt they are: only Merge Conflict (Speed) and Bit Shift (Tanky) carry one, and no weapon is Healing.
Swap Space has none, because it suits everyone alike. Chests use only the tag of your starting weapon (§3), shops none. Whether an item does anything at all for you is a separate question (`Passive.useful`, §3). **Claude's call.**

| Tag | Means | Weapons | Passives |
|---|---|---|---|
| Gun | A gun, or helps one | Token Stream, Hot Path, Breaking Change, Full Stop, Edge Case, Long Context, Rubber Duck Launcher, Pop-Up Blocker, Kernel Panic, Beam Search, 404, Ship It, Uplink, and the other builds | Low Latency, Lazy Loading, Retry, Hot Reload, Bullet Points |
| Magic | A wand, staff or tome, or helps one | Spark Wand, Hop Count, Callback, Ember Staff, Frost Wand, Heavy Load, Bubble Sort, Extended Thinking, Dark Mode, Floating Point, Overclock, Spin Lock, Stack Overflow, Cutting Edge | Warm Cache, Hot Reload, Spell Check |
| Melee | Blades and other close weapons | All forty melee weapons, Cherry Picks, Throw Exception | Low Latency, Backprop, Backoff Anklet, Broadcast Storm, Close Reading |
| Rapid | Many hits in a short time | Token Stream, Hot Path, Edge Case, Pop-Up Blocker, Beam Search, Uplink; Blade, Pointer, Backslash, Ping, Tab and Shift, Reply All, Zero Latency, Hard Fork, Semicolon, Off By One, Paper Cut, Split Brain, Knuckle Sandwich, Two Factor, High Voltage, Cherry Picks; Spark Wand, Hop Count, Callback, Bubble Sort, Dark Mode, Overclock, Spin Lock, Stack Overflow | Low Latency, Turbo Button, Autocomplete, Stack Trace, Fine-Tune, Retry, Memory Leak, Positive Feedback, Chain of Thought, Webhook, Pretraining, Overfitting, Fan-Out, Blast Radius |
| Heavy | Few hits, each a big one | Breaking Change, Full Stop, Long Context, Rubber Duck Launcher, Kernel Panic, 404, Ship It; Brute Force, Bit Shift, LGTM, Mechanical Keyboard, Force Quit, Kill Switch, Return Statement, Legacy Code, Ban Hammer, Singularity, Throw Exception; Ember Staff, Heavy Load, Extended Thinking, Floating Point, Cutting Edge | Zero-Shot, Attention Head, Pretraining, Overfitting, Frozen Weights, Warm Boot Band, Cold Boot Band, Critical Path |
| Area | Hits several at once | Hot Path, Breaking Change, Edge Case, Long Context, Rubber Duck Launcher, Pop-Up Blocker, Kernel Panic, Beam Search, Ship It, Uplink; Tab and Shift, Reply All, Git Pull, Legacy Code, Ban Hammer, Zero Latency, Singularity, Hard Fork, Merge Conflict, Backdraft, LGTM, Mechanical Keyboard, Kill Switch, Return Statement, Breakpoint, Absolute Zero, Heap Dump, Counterweight, Five Nines, Cron Job, Main Branch, Off By One, Paper Cut, Split Brain, God Object, Patch Cable, Tether, Daisy Chain, Observer; every wand but Spark Wand, Hop Count and Extended Thinking | Stack Trace, Warm Cache, Gradient Descent, Backprop, Cascading Failure, Circuit Breaker, Drop Table, Skip Connection, Burn Rate, Chain of Thought, Segfault, Orphan Process, Warm Boot Band, Broadcast Storm, Blast Radius |
| Crit | Better with crits | Full Stop | Zero-Shot, High Confidence, Positive Feedback, Segfault, Lucky Seed, Token Limit, Critical Path, Cherry-Pick |
| Chance | Goes off by chance: better with many hits, and with luck | Stack Overflow | Lucky Seed, Memory Leak, High Confidence, Chain of Thought, Webhook, Orphan Process, Retry, Token Limit, Fan-Out, Cherry-Pick |
| Effect | Leaves something on enemies, or makes use of it | Hot Path; Legacy Code, Ban Hammer, Backdraft, Absolute Zero, Cron Job, Five Nines, Paper Cut, High Voltage, Daisy Chain, Observer; Ember Staff, Frost Wand, Dark Mode, Floating Point, Overclock, Spin Lock | Memory Leak, Burn Rate, Bug Report, Segfault, Stack Trace, Warm Boot Band, Cold Boot Band |
| Air | For fighting in the air | Breaking Change, Counterweight | Air Gap, Gradient Descent, Tail Call, Drop Table, Bounce Buffer |
| Speed | For moving fast | Merge Conflict | Shortcut, Turbo Button, Tail Call, Attention Head, Bounce Buffer, Skip Connection, Grace Period |
| Tanky | More health, less damage taken | Bit Shift | Headroom, Air Gap, Attention Head, Backprop, Rollback, Checksum Ring, Rate Limit Bracelet, Heartbeat Pendant, Rounding Ring, Grace Period, Firewall Bracelet, Backoff Anklet, Circuit Breaker, Failover Necklace, Frozen Weights |
| Healing | Gives health back |  | Backport, Hot Reload, Rollback, Heartbeat Pendant |

A new item can't be added without at least one (`items/BuildTag`). A weapon gets its kind's tag by itself. Everything without a tier has none.

## 7. Movement (Decided)

james, 2026-12-27, on their own worry that the bhop makes the other movement finds irrelevant: **split it.** Both halves are built, awaiting playtest.

| | Everyone, from the start | **Tail Call**, a Rare passive |
|---|---|---|
| Double jump | Turns your speed to where the keys point, with a small push: 9 blocks | A stronger push: 10 blocks |
| Landing | An ordinary landing | Jump as you land and you keep your speed |
| Chaining | Hardly worth it: 10.6 blocks | This is the bhop: 13.4 to 14.5 blocks |
| More copies | | A slightly higher top speed, each worth half the last. 64 of them chain only 0.4 further than one |

Measured by a robot in the game. The speeds are in COMBAT §2.5.

- **Why:** the plain jump stays nice to use, the bhop becomes something to find, and Leap is the long jump again.
- **It also helps levels.** Ordinary gaps can be built for the single jump. Secrets still have to hold against the bhop, so ROOMS §2d keeps its 17.
- **The price:** a Rare passive turns up in few runs. So it also gets a playground button, and it is the first thing to put in an early challenge as an unlock.
- **Leap, Wall Kick and Slam** are Uncommon passives: Skip Connection, Bounce Buffer and Drop Table (COMBAT §2.5). Each got better: Leap holds its speed and steers (20 blocks with a double jump), jumping as a Slam
  lands turns its height into speed, and a Wall Kick keeps your speed and gives the double jump back.

## 8. In code

| What | Where |
|---|---|
| The tiers, their colours and words | `items/Tier`. The three coloured ones extend Minecraft's `Rarity` (`META-INF/enumextensions.json`), so an item's `RARITY` component is the one place its tier is kept |
| Which stacks have a tier | `items/ItemTiers.of`, null for things without one |
| What more copies are worth (§5) | `items/Stacking`, named by each entry in `Passive` |
| Whom an item suits (§6a) | `items/BuildTag`. `BuildTag.of(stack)` gives the tags of anything |
| The odds of §3, and what a layer keeps of them (§3b) | `director/LootOdds`. `LootOdds.onLayer` rolls as another layer would |
| Weapons | `combat/loot/WeaponLoot`. A new weapon is one `add` or `pool` line, with its tags |
| Passives | `items/ItemLoot`. A new passive is one entry in `Passive`, with its tier, its curve and its tags; if it needs a gun or a wand, one line in `Passive.useful` |
| Fewer weapons from 4 on, more of your own sort, what a chest never gives | `LootTuning`, `LootRolls.roll`, `WeaponLoot.pick` |
| Shop prices | `Economy.shopPrice` |
| The word on the card | `items/client/TierTooltip` |

**Not built yet:** secrets in a level. The call for them is there (LOOT).

**Tests** (`WeaponLootGameTests.weaponLootRolls`, `carriedLootRolls`, `ItemGameTests.lootStacks`): 4,000 rolls for each kind and grade match §3 within 3 points; everything that drops has a tier or is meant to have none;
more Commons leave the odds of a Rare as they were; a golden or large chest never holds a Common; dearer chests are better, and each starting set finds more of its own sort (`ChestGameTests.chestsKeepTheirWord`); two finds of a stackable item make one stack.
For §5 (`ItemGameTests.stackingCurves`, `WeaponGameTests.gunsWorkWithEverything`): one copy is worth one, each further copy adds something and never more than the last, limits hold, every card has its line, and with 64 of everything each gun still fires, hits and reloads.

## 9. How it grows

- **The odds get better with every layer, up to the third** (§3b). The chests themselves are the same on every layer: fourteen, nine of them small. A Rare means the same in layer 1 and layer 4; it is only found more often.
- **A fourth layer** has layer 3's odds until somebody decides otherwise: add a number to `LootOdds.LEGENDARY_BY_LAYER`.
- **Prices** rise with what a layer pays, so that a branch always buys the same. A test measures it ([LOOT.md](LOOT.md), The sums).
- **One pool for all worlds.** A world may add items, never keep them to itself.
- **More enemies need no change here.** They pay Tokens by their health, and more on each layer.
- **Unlocks** add items to a tier. They never change its odds: a locked item counts as one its tier has ([UNLOCKS.md](UNLOCKS.md)).

| Items that drop | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Weapons and spells: now | 4 | 3 | 4 | 3 |
| Weapons and spells: first complete run | 6 | 9 | 9 | 6 |
| Passives: now | 13 | 18 | 8 | 7 |
| Passives: first complete run | 16 | 23 | 13 | 8 |

**Strength, for later.** When numbers are tuned, compare each weapon's damage over ten seconds in the same fight with the Blade's. Yardstick: Common 1, Uncommon 1.15, Rare 1.3, Legendary 1.5. Measured, not applied.
A bigger gap than that would make a Common find worthless.

## 10. For the chest models

What the chest thread needs from this page, on top of [CHESTS.md](CHESTS.md):

- **Model by kind and grade, never by what is inside.** Small is grade 1, weapon and large 2, golden 3. Medical and supply have none.
- **The light and the item's glow take the tier's colour** from §2, from the best item with a tier. Only supplies inside: white. Read the colour from `Tier.color`, don't copy it.
- **Best last** means highest tier; a weapon goes before a passive of the same tier.
- **Two copies in one chest** show as one with ×2 and are taken as one stack.
- **Legendary** gets the sound, the beam and the line in chat. It is rare enough to be an event: about one for each player in a whole run (§3b).
