# Item unlocks

Which items a run can give, how a player earns the rest, and where they look at them. The code is `meta/unlock`.

**Decided** (james, 2026-12-27): item unlocks in the style of Risk of Rain 2. More runs unlock more items, and certain items ask for certain things. There is "a good pool of starting items". A run uses the host's items, "so you can help new guys unlock stuff too". A place in the hub shows every item with a hint, and what you don't have yet is only a gray shape without a name.

The rest is Claude's call. **Built. Awaiting playtest.**

## 1. The rules

- **Always the host's items,** for everybody in the run, whoever has more. It is settled when the run begins, saved with it, and stays the same in every layer. A guest reads in the chat whose items these are and how many.
- **Everybody earns for themselves,** also in a friend's run. A guest who does what an item asks for keeps it at home.
- **An item without a condition is there from the start.** Half or more are, which a game test checks, and at least one in every tier of weapons and passives, so nobody rolls a Legendary and gets something worse.
- **Every Legendary passive is locked but one** (**Decided**, james, 2026-12-28): Cascading Failure.
- **Every Legendary weapon is locked but one gun, one blade and one wand** (**Decided**, james, 2026-12-30; which three is Claude's call): Edge Case, Zero Latency and Stack Overflow. A game test checks it.
- **Unlocking never changes the odds of a tier** ([TIERS.md](TIERS.md) §9). It makes a tier more varied.
- **An item once earned stays earned,** also if its condition changes later.
- **Losing counts.** At least one condition comes to you by playing at all, and one by going down.
- **The playground gives every item,** and a run started there too, unless the board says otherwise.
- **Not part of it:** healing, scrolls, grenades, armour and what a class starts with.

## 2. What the locked ones ask for

| Item | Tier | What to do |
|---|---|---|
| Retry | Common | Finish 3 runs. Losing counts |
| Warm Cache | Common | Defeat 40 enemies with a wand or a spellbook in your hand |
| Lazy Loading | Common | Carry 5 weapons at once in a run |
| Checksum Ring | Common | Win a fight with two hearts or less left |
| Gradient Descent | Uncommon | Finish the branch The Drop Tower |
| Warm Boot Band | Uncommon | Hit for 40 damage or more at once, 20 times |
| Cold Boot Band | Uncommon | Defeat 15 enemies while they are slowed |
| Positive Feedback | Uncommon | Land 100 crits |
| Bug Report | Uncommon | Carry 10 different items at once |
| Frost Wand | Uncommon | Win the fight at 2 combat shrines |
| Backprop | Rare | Go down 3 times |
| Segfault | Rare | Defeat 25 enemies while they are bleeding |
| Attention Head | Rare | Defeat 3 bosses |
| Circuit Breaker | Rare | Win 3 fights with two hearts or less left |
| Swap Space | Rare | Carry 15 different items at once |
| Orphan Process | Legendary | Defeat 5 enemies within 3 seconds |
| Blast Radius | Legendary | Defeat 8 enemies within 3 seconds |
| Cherry-Pick | Legendary | Open 3 golden chests |
| Fan-Out | Legendary | Carry 2 Webhooks at once |
| Broadcast Storm | Legendary | Carry 2 Chains of Thought at once |
| Critical Path | Legendary | Carry 4 High Confidences at once |
| Reply All | Legendary | Defeat 6 bosses |
| Full Attention | Legendary | Defeat 150 enemies with a wand or a spellbook in your hand |
| Long Context | Legendary | Win a run |

**Weapons** (**Decided**, james, 2026-12-28, that more of them are unlocked; which and how is Claude's call):

| Weapon | Tier | What to do |
|---|---|---|
| Air Gapped | Uncommon | Defeat 15 enemies while you are in the air |
| Remote Call | Uncommon | Defeat 15 enemies from 20 blocks away or more |
| Heuristic | Uncommon | Defeat 100 enemies with a gun in your hand |
| Random Seed | Uncommon | Open a golden chest |
| Final Answer | Uncommon | Defeat 2 bosses |
| Pull Request | Uncommon | Finish 4 branches |
| Edge Network | Rare | Defeat 40 enemies from 20 blocks away or more |
| Flame War | Rare | Defeat 30 enemies while they are on fire |
| Freeze Frame | Rare | Defeat 30 enemies while they are slowed |
| Ghost in the Machine | Rare | Go down 5 times |
| Infinite Loop | Rare | Finish 10 runs. Losing counts |
| Garbage Collector | Rare | Defeat 6 enemies within 3 seconds |
| Context Collapse | Rare | Carry 20 different items at once |
| Zero Day | Rare | Land 300 crits |
| Monolith | Rare | Hit for 40 damage or more at once, 60 times |
| Stream of Consciousness | Rare | Defeat 400 enemies with a gun in your hand |
| Packet Storm | Rare | Win the fight at 5 combat shrines |
| 404 | Legendary | Defeat 100 enemies from 20 blocks away or more |
| Ship It | Legendary | Hit for 40 damage or more at once, 150 times |
| Uplink | Legendary | Defeat 50 enemies while you are in the air |
| Singularity | Legendary | Defeat 300 enemies with a melee weapon in your hand |
| Hard Fork | Legendary | Finish 8 branches |
| Split Brain | Legendary | Land 200 crits |
| God Object | Legendary | Defeat 10 enemies within 3 seconds |
| Main Branch | Legendary | Finish 10 branches |
| Cutting Edge | Legendary | Defeat 300 enemies with a wand or a spellbook in your hand |

With the Frost Wand, Long Context, Reply All and Full Attention above that is 30 weapons locked and 76 free, of 106. Every Common weapon is free. What is locked is what plays oddly or loudly, not simply what is strongest, so that a first run isn't weaker.
Of the forty melee weapons six are locked, all Legendary; the seventh, Zero Latency, is free. A melee weapon in a file of its own says itself what earns it (`earn()`), and a game test fails unless exactly its Legendaries do.
**New weapons below Legendary stay free until james has played them.** That goes for the Rubber Duck Launcher and Pop-Up Blocker, and for the blades, thrown weapons and wands of the same days. The twenty-four melee weapons of 2026-12-31 are such. Then Legacy Code is a good one to lock, with melee kills (`MELEE_KILLS`).
**A new Legendary weapon is locked from the start.**

The numbers are first guesses. A condition should teach something the item is about.

## 3. Lock an item

One line in `Unlocks`:

```java
lock("circuit_breaker", Deed.CLOSE_CALLS, 3);
lock("gradient_descent", "drop_tower");   // a branch
lock("fan_out", Passive.WEBHOOK, 2);      // so many copies of another item at once
```

The id is the passive's, the gun build's, or otherwise the item's. The hint, the shape on the wall, the progress and the count come by themselves. **It also needs a name:** every locked item is an achievement ([ACHIEVEMENTS.md](ACHIEVEMENTS.md)), `killclaude.achievement.<id>` in `lang/en_us/achievements.json`. Chests, shop, shrine and the director's gifts leave it out until the host has it.

**Something new to count** is one more `Deed`, two lines in `lang/en_us/unlocks.json` (many, and once) and one case in `DeedWatch`. Every deed is counted from the start, also when no item asks for it, so a later item knows what somebody has done.

**A new way to give items** asks `ItemPool.allows(id)`. Leave the tier's odds alone.

## 4. The great hall

On the hub's biggest plot, `class_hall` ([HUB.md](HUB.md) §2b). `HubStorage` builds it; `meta/unlock/client/Collection` draws what hangs in it on each player's own screen.

- **Three aisles:** weapons on the left as you come in, Common and Uncommon items on the right, Rare and Legendary items at the head, common first from the left. Each has barrels six high (`HubStorage.Aisle`).
- **Room for twice what there is.** Things hang with a barrel between them while they can, then side by side, and only then closer and smaller. A game test fails when an aisle has room for less than twice its things, or when they no longer fit at full size. Today that is 106 weapons and 53 items in aisles that hold 125 at full size and 423 at their smallest, and 32 rare items in one that holds 75 and 243. So an aisle fails its test at 125 or 75 things, and the answer then is to let them hang closer, which is one line of the test.
- **An unlocked item** shows itself with an edge in its tier's colour. Look at it to read its name, tier and what it does.
- **A locked one** is a gray shape. Look at it for the hint and how far you are.
- **An aisle's name and count** hang over its end wall for whoever stands in it. Nothing floats over the door.
- **The storekeeper's ledger** is the same as a list: click him. A page for each aisle, with *all*, *to do* and *done*. It reads the same data as the pause menu's Achievements.
- **The practice range** beside it hands out what **you** have unlocked, to try in the hub ([HUB.md](HUB.md) §2c).

## 5. Trying and testing it

- **Playground:** The hub, ITEM UNLOCKS: *Great hall* and *The ledger* lead there. Everything there is on a copy.
- **Its buttons:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=unlocks scripts/cloud-client.sh`.
- **The hall in the game:** `scripts/cloud-client.sh runHubSelfTest -Pland=unlocks` photographs it with nothing unlocked, earns one item and then all, and opens the ledger and the kit teachers' screen.
- **Game tests:** `UnlockGameTests`. 21,000 rolls never give a locked item and give every other one.
- **Not tried:** two real players with different unlocks in one run.
