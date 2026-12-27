# Item unlocks

Which items a run can give, how a player earns the rest, and where they look at them. The code is `meta/unlock`.

**Decided** (james, 2026-12-27): item unlocks in the style of Risk of Rain 2. More runs unlock more items, and certain items ask for certain things. There is "a good pool of starting items". A run uses the host's items, "so you can help new guys unlock stuff too". A place in the hub shows every item with a hint, and what you don't have yet is only a gray shape without a name.

The rest is Claude's call. **Built. Awaiting playtest.**

## 1. The rules

- **Always the host's items,** for everybody in the run, whoever has more. It is settled when the run begins, saved with it, and stays the same in every layer. A guest reads in the chat whose items these are and how many.
- **Everybody earns for themselves,** also in a friend's run. A guest who does what an item asks for keeps it at home.
- **An item without a condition is there from the start.** On 2026-12-27 that was 30 of 40. A game test keeps it at three in five or more, and keeps at least one item from the start in every tier of weapons, passives and accessories, so nobody rolls a Legendary and gets something worse.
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
| Tail Call | Rare | Defeat 25 enemies while you are in the air |
| Backprop | Rare | Go down 3 times |
| Frost Wand | Uncommon | Win the fight at 2 combat shrines |
| Force Push | Rare | Open a golden chest |
| Long Context | Legendary | Win a run |

The numbers are first guesses. A condition should teach something the item is about.

## 3. Lock an item

One line in `Unlocks`:

```java
lock("tail_call", Deed.AIR_KILLS, 25);
lock("gradient_descent", "drop_tower");   // a branch
```

The id is the passive's, the gun build's, or otherwise the item's. The hint, the shape on the wall, the progress and the count come by themselves. Chests, shop, shrine and the director's gifts leave it out until the host has it.

**Something new to count** is one more `Deed`, two lines in `lang/en_us/unlocks.json` (many, and once) and one case in `DeedWatch`. Every deed is counted from the start, also when no item asks for it, so a later item knows what somebody has done.

**A new way to give items** asks `ItemPool.allows(id)`. Leave the tier's odds alone.

## 4. The storage hall

On the new land, plot `storage` ([HUB.md](HUB.md) §2). `HubStorage` builds it; `meta/unlock/client/Collection` draws what hangs in it on each player's own screen.

- **Weapons** on the left, **passives** ahead, **accessories** on the right, common first. The walls have room for 27, 39 and 27. A game test fails when a wall is full.
- **An unlocked item** shows itself with an edge in its tier's colour. Look at it to read its name, tier and what it does.
- **A locked one** is a gray shape. Look at it for the hint and how far you are.
- Over the door stands how many you have.
- **The training ground** beside it has the weapons the host has unlocked.

## 5. Trying and testing it

- **Playground:** New things, ITEM UNLOCKS. Everything there is on a copy.
- **Its buttons:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=unlocks scripts/cloud-client.sh`.
- **The hall in the game:** `scripts/cloud-client.sh runHubSelfTest -Pland=unlocks` photographs it with nothing unlocked, earns one item and then all.
- **Game tests:** `UnlockGameTests`. 21,000 rolls never give a locked item and give every other one.
- **Not tried:** two real players with different unlocks in one run.
