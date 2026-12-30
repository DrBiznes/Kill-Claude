# M2b — Items: Hookshot, healing, hearts, passives, Tokens

Built 2026-12-25 for the first playable (FIRST_PLAYABLE §5), awaiting playtest. Design:
COMBAT_AND_ITEMS §2.7, §2.9, §2.10, §3. Code: `items/**`. Numbers live in `ItemTuning` and
`HookMotion`; this page mirrors them, so change both together.

## What there is

**Hookshot.** Hold right mouse to fire, let go (or jump, or sneak) to let go of the hook.

| It hits | What happens |
|---|---|
| `killclaude:grapple_anchor` (block tag `killclaude:grapple_anchors`) | Pulls you there, and you hang while you hold |
| A light enemy (Token) | 2 damage, and it comes to you |
| Any other enemy | 2 damage, and you go to it |
| An anchor on a moving platform | The same as any anchor, wherever the platform has moved to |
| A loose physics body of mass 3 or less | It comes to you, and the mark is orange |
| Any other part of a platform, and heavy or hinged bodies | It slips off, and there is no mark. Only the anchor counts (**Decided**, james, 2026-12-27) |
| A boss with a handle (`HookTarget`) | The boss decides: it slips, you go to it, or it comes to you. The mark sits on the handle and shows only while it would hold ([../BOSSES.md](../BOSSES.md) §3) |
| Any other block | It slips off |

**Rebuilt 2026-12-27** after james's first playtest: more momentum, easier to use, a real model and a
better mark. Awaiting playtest.

*Aim.* Range 24 blocks. The hook goes to what the crosshair is on, or else to the nearest thing in a
cone round it: 9° for an anchor, 5° for an enemy or a loose body, and always within a block's miss up
close. It flies 5 blocks a tick and, once locked, cannot miss. A press that has caught nothing stays
live: keep holding and it fires when a target comes into the cone. After a catch the next shot can go
at once, mid-air; after a miss it waits 5 ticks. `HookAim` decides this for both the mark on the
screen and the shot.

*The mark* (`HookReticle`). Brackets sit on the target, not on the crosshair, and slide from one to
the next. Teal takes you there, gold with arrows brings it to you. A small teal diamond is every other
anchor in reach. A grey mark with a number is an anchor that is too far, up to 40 blocks.

*Momentum* (blocks a tick).

| What | How much |
|---|---|
| Pull | Starts at 0.6, gains 0.22 a tick, tops out at 1.45 |
| Sway | Sideways speed you came with bends the path; the movement keys add to it. Up to 0.6 |
| Letting go | You keep all of it, up to 1.35 flat and 0.95 up. In the playground one pull throws you about 12 blocks past the anchor |
| Late release | Up to 6 ticks after arriving, letting go still throws you. After that you drop straight down |
| Jump off | The same with more height (0.6 at least), and it doesn't use up an air jump |
| Sneak | Just lets go |
| Double jump | Keeps the rope's speed and turns it to the keys; with a Tail Call, landing and jumping at once keeps it going too (COMBAT §2.5) |
| Glide | For 24 ticks after letting go, holding the way you fly keeps the speed up; holding back brakes, also after bumping into something |

You hang 1.15 blocks under an anchor's grip and just short of it, and flying on takes you under the
block, never into it. On anything else you stop 1.2 blocks away. At most 3.5 s on one grip: a vanilla
dedicated server kicks a player who floats for 4 s. A grip gives your air jumps back.

*Look.* The launcher, the grapnel and the chain are built by `art/items/hookshot_model.py`. The hook
leaves the launcher when it is fired. The chain waves on the way out and is taut on the pull. The view
widens a little with speed, less with the FOV Effects setting turned down.

It is a **tool**: granted by a wing, never dropped, given back within a second if lost. Kept for the run today; it is to stay in its branch (COMBAT §2.7).

**Healing.** One item, the Hotfix, with charges and a version: COMBAT §2.9. `HotfixItem` is a vanilla drink (`UseAnim.DRINK`), not an action item, so the client needs no code for it but the walking speed in `ItemsClient`. `items/Hotfix` holds its state (`killclaude:hotfix` on the stack) and is the only
place that changes it. `RefillItem` is a Patch or an Update; both go into the Hotfix as they are picked up. Every heal goes through `CombatApi.heal`.
You see the effect of a heal at your feet and friends see hearts over your head: hearts at eye level hid the enemy.

**Hearts.** Heart Container: +2 hearts for the run, a full heal, full hunger and full saturation. Four Heart Pieces in one
inventory become a container.

**Tokens** are the currency. They are a number, not a stack in your inventory.
- An enemy is worth its max HP / 4, at least 1: Token 3, Cursor 10, Spinner 20. More on later layers, less in a party ([LOOT.md](../LOOT.md), Income). An elite pays more
  with no table to keep.
- It drops coins, which fly to anyone within 6 blocks. **A collected coin pays every player in the
  zone in full**, so nobody races a teammate.
- A coin stack taken from a chest is banked for the player who took it.

**Passives.** Carried in the pack, never on the hotbar, stack to 64. The table is for one copy; what more of them add is in [TIERS](../TIERS.md) §5.

| Item | Rarity | One copy |
|---|---|---|
| Headroom | Common | +1 heart |
| Low Latency | Common | +10% attack speed and gun fire rate |
| Shortcut | Common | +12% movement speed |
| Turbo Button | Common | +6% movement speed, attack speed and gun fire rate |
| Autocomplete | Uncommon | Every 4th hit fires a 4-damage bolt at the nearest enemy within 12 blocks |
| Stack Trace | Common | Enemies you hit take +10% from everyone for 5 s |
| Warm Cache | Common | A kill takes 0.5 s off every wand cooldown |
| Lazy Loading | Common | Reload 30% faster |
| Fine-Tune | Uncommon | +5% per hit in a row on one enemy, up to +40%. Forgets after 4 s |
| Air Gap | Uncommon | In the air: +20% damage, 15% less damage taken |
| Swap Space | Rare | +2% damage for every different passive you carry, itself among them, and a row of 9 more pack slots. Once (COMBAT §2, `items/Specials`) |
| Gradient Descent | Uncommon | Landing from more than 2.5 blocks: 2 damage per block fallen, 2.5 blocks around you |
| Drop Table | Uncommon | Slam: sneak in the air. COMBAT §2.5 for this and the next two; `Passive.move()` says which move an item gives |
| Bounce Buffer | Uncommon | Wall Kick: jump at a wall in the air. After a kick +15% damage for 3 s |
| Skip Connection | Uncommon | Leap: jump while sprinting |
| Retry | Common | 15% chance a shot uses no ammo |
| Pretraining, Overfitting, Frozen Weights, Token Limit, Regularization | Rare | Only in the locals' shops: `items/Specials`, numbers in [../LOCALS.md](../LOCALS.md) §4 |
| Zero-Shot | Rare | Your first hit on a full-health enemy crits |
| Tail Call | Uncommon | Jump as you land and you keep your speed; double jumps push harder. COMBAT §2.5. Runs on the client: `MovesPayload` carries the count |
| Attention Head | Rare | An orb over your right shoulder shoots the enemy you look at, twice a second, within 24 blocks. 3 damage, rising to 8 over six shots at the same enemy. Looking away for up to a second keeps it |
| Backprop | Rare | Stores ten times the damage you take, at most 60. Your next hit sets it off, 3.5 blocks round the enemy you hit |
| Backport | Common | After a Hotfix, you and every friend within 10 blocks get 2 more hearts over 4 s |
| Hot Reload | Uncommon | A Hotfix fills your guns, readies your wands and gives +30% attack speed and fire rate for 5 s |
| Rollback | Rare | A hit that would kill you uses up all your charges instead. You are back at 2 hearts for each, and safe for 1 s |
| Warm Boot Band | Uncommon | One hit of 25 or more, whatever did it: fire on everyone within 4 blocks, 300% of the hit over 3 s, on top of any other fire. Again after 10 s |
| Cold Boot Band | Uncommon | The same hit: an ice blast on that enemy for 250% of it, 60% slower for 3 s. Again after 10 s, on its own clock |
| Fan-Out | Legendary | `Procs.bolts`: three bolts instead of one from Webhook, Autocomplete and each of the Orphan Process's. Not offered to someone with none of them |
| Broadcast Storm | Legendary | `items/BroadcastStorm`. Starts when an enemy is within 8 blocks and in sight: 6 damage to the three nearest twice a second for 10 s, one more for each Chain of Thought. Then 10 s of rest. Its strikes start other items at 0.3 of their chance |
| Blast Radius | Legendary | Every hit goes off a tick later: 40% of it to everyone within 3 blocks, the enemy too. Bleeding and fire don't, and the blast starts nothing |
| Critical Path | Legendary | Crits do 100% more, so three times the hit |
| Cherry-Pick | Legendary | +2 luck: every chance gets a second try, and finds are better |
| Cascading Failure | Legendary | An enemy you defeat explodes: 60% of its full health, at most 80, to everyone within 4 blocks, loose objects thrown. Whoever falls to that explodes too, a fifth of a second later |
| Lucky Seed | Uncommon | +1 luck. What a point does: [TIERS](../TIERS.md) §3a |
| Memory Leak | Common | 15% chance that a hit makes the enemy bleed: 2 damage a second for 4 s, one tick every half second. Bleeds add up, each with its own time |
| High Confidence | Common | +10% crit chance |
| Positive Feedback | Uncommon | A crit: +10% attack speed and fire rate for 3 s, up to three times over. It chirps higher each time |
| Burn Rate | Uncommon | Who falls sets everyone within 4 blocks on fire: 3 damage a second for 4 s. Lit again, they only burn longer |
| Chain of Thought | Uncommon | 20% chance that a hit jumps on, up to three times, each time to the nearest enemy in sight within 6 blocks, for 60% |
| Webhook | Uncommon | 10% chance: a bolt rises behind you and homes in for 300% of the hit. If its enemy falls it takes the nearest one within 16 blocks. Goes through walls |
| Bug Report | Uncommon | +25% damage to an enemy with two different effects on it: bleeding, fire, slowed, or a Stack Trace mark, whoever left them. Not offered to someone who leaves none |
| Segfault | Rare | A crit always makes the enemy bleed. Who falls bleeding passes it on to everyone within 4 blocks, up to six bleeds |
| Orphan Process | Legendary | Who falls leaves three bolts behind that look for others within 16 blocks, 10 damage each |

**For the director,** one line each:
- *Lucky Seed:* good with anything that has a chance, and for finds. Early is best. Nothing in a fight for someone without crits or procs.
- *Memory Leak, Chain of Thought, Webhook:* what a fast weapon wants. Chain of Thought and Webhook also reward one very big hit.
- *High Confidence, Positive Feedback:* the way into crits. *Segfault:* what makes crits, or bleeding, clear a crowd.
- *Burn Rate, Orphan Process:* for crowds of small enemies; next to nothing against one alone.
- *Bug Report:* for someone who already has two ways to hurt over time or slow.
- *Attention Head:* free damage for someone who keeps their eyes on one enemy; helps while reloading or running, does little in a swarm.
- *Backprop:* for someone who gets hit a lot, or wants to: every mistake becomes an explosion.
- *Drop Table:* for someone who is up high a lot and fights crowds. *Bounce Buffer:* for someone who keeps moving near walls. *Skip Connection:* for closing in with a blade, or for getting away with a gun.
- *Backport:* for whoever stays close to friends; little for someone alone who heals at full food.
- *Hot Reload:* makes healing in the middle of a fight worth it. Best with a gun that is slow to reload.
- *Rollback:* a second life, but only while charges are left. Someone who has just used it has no healing: a Patch means a lot then.
- *Warm and Cold Boot Band:* for one hit of 25 or more every ten seconds. Good with a slow gun or a big spell, better together, little for a fast weapon.
- *Fan-Out:* only with a Webhook, Autocomplete or the Orphan Process, and then huge. *Broadcast Storm:* for someone who fights close; Chain of Thought widens it.
- *Blast Radius:* good with everything, best against crowds. *Critical Path:* for someone with crits, nothing without. *Cherry-Pick:* for whoever carries several chances.
- *Swap Space:* for whoever takes one of everything, and later for a full pack.
- *Cascading Failure:* clears crowds of small enemies, does nothing against one alone. One big enemy among small ones is a bomb for its friends.

What a run remembers of them is the item in the inventory. Backprop's store and the orb's focus are lost on leaving, on purpose.

**What keeps you alive.** Passives like the others, in a table of their own only here.

| Item | Rarity | Effect |
|---|---|---|
| Checksum Ring | Common | 6% less damage taken |
| Rate Limit Bracelet | Common | Past 6 damage within a second, the rest is halved |
| Heartbeat Pendant | Uncommon | After 5 s unhurt, 1 HP every 10 s |
| Rounding Ring | Common | 0.5 HP off every hit, after everything else. A hit still does 0.5 |
| Grace Period | Common | The first hit after 8 s unhurt does 30% less |
| Firewall Bracelet | Uncommon | Enemy shots (`KcEnemyProjectile`) do 15% less |
| Backoff Anklet | Uncommon | Each hit within 4 s of the last does 8% less than that one, up to four times over: the fifth in a row does 28% less |
| Circuit Breaker | Rare | A hit trips it: 4 damage and a throw to everything within 5 blocks, loose objects too, and enemy shots there vanish. 10 s. Heavy enemies are only nudged. It clicks when it is ready |
| Failover Necklace | Rare | A hit that would leave you with 6 HP or less brings 8 golden HP first, for 10 s. Ready after 60 s or a cleared room, with a hum |

**For the director:**
- *Rounding Ring:* best against many small hits. *Grace Period:* for whoever keeps their distance; the opposite of the Backoff Anklet, and good with it.
- *Firewall Bracelet:* against many who shoot; nothing against Tokens.
- *Backoff Anklet:* for someone in the thick of it. The first hit always lands in full, so one big hit is still a threat.
- *Circuit Breaker:* room to breathe in a swarm. For ten seconds after it trips, a swarm is dangerous again.
- *Failover Necklace:* saves someone from a string of hits, not from one enormous hit. Rollback is what saves from that.

A run remembers nothing of their cooldowns: after a break they are ready. Code: `items/Defences`, tests `dev/DefenceGameTests`, and `KC_SELFTEST_ONLY=defence` in a real client.

## Worn on the body

Every passive you carry shows on your player model, as in Risk of Rain 2 (**Decided**, james, 2026-12-27). Everyone sees it: you
in third person and in the inventory screen, your friends all the time. Weapons, spells, tools and healing don't show. Which spot an item
gets is Claude's call. Built 2026-12-27, awaiting playtest.

| Where | Item |
|---|---|
| Head | Headroom: a monitor on top. Zero-Shot: a crosshair over the right eye. Critical Path: a red lens over the left. Fan-Out: three rockets spread behind it |
| Beside the head | Attention Head, floating on the right; Cascading Failure, a warning sign floating on the left. Chain of Thought, three thoughts rising behind. Lucky Seed, a clover behind the right ear; Bug Report, a beetle on the back of the head. Rounding Ring in the left ear, Cherry-Pick over it. Broadcast Storm, a coil floating by the left hip |
| Shoulders | Air Gap right, Autocomplete left |
| Arms | Retry right with the Turbo Button on the front under it, Backprop left |
| Chest, belt, back | Heartbeat Pendant, Grace Period as a pin on the right, Failover Necklace at the collar, Hot Reload as a badge, Blast Radius as a round bomb, High Confidence as a small gauge, Burn Rate as two exhausts on the lower back, Orphan Process as three bolts floating behind, Fine-Tune as the buckle, Swap Space as a pocket beside it, Warm Cache as a backpack, Tail Call as a tail |
| Hands and wrists | Checksum Ring on the left hand, Rate Limit Bracelet on the right wrist. A second copy goes on the other side. Above them Firewall Bracelet right, Circuit Breaker left |
| Hips | Backport, Rollback |
| Thighs | Stack Trace and Drop Table right, Lazy Loading, Memory Leak and, at the back, Webhook left. Shortcut on the outside of the left, under Lazy Loading |
| Knees and shins | Bounce Buffer, a spring on each knee. Warm Boot Band a cuff on the outer side of the right shin, Cold Boot Band on the left: a whole ring ran into the other boot and everything on both legs. Positive Feedback on the right shin, Segfault on the left |
| Feet | Backoff Anklet on the left ankle, Low Latency on the outside of both, Gradient Descent on both toes, Skip Connection as wings on the heels |

The first fourteen new passives of Items 2.0 (`art/items/worn/wave1.js`) take what was left, since the belt and shins are full:

| Where | Item |
|---|---|
| Head | Static Charge, a Leyden jar on the left side. First Impression, a rosette, and Freeze Frame, a clapper board, on the right. Cache Hit, a chip on the back |
| Arms and shoulders | Overheat, a red heat sink, and Payload, a shell, on the right. Exception Handler, a red pull handle, on the left |
| Back | Checkpoint, a flag standing over the right shoulder. Callback's boomerang and Jump Table's sprung table, floating just behind |
| Thighs | Unit Test, a test tube, behind the right |
| Floating | Load Balancer, a balance on the left. Hang Time, a winged stopwatch, and Garbage Collector, a bin, on the right |

The twelve of the second wave (`art/items/worn/wave2.js`) use nothing on the head, which is full:

| Where | Item |
|---|---|
| Arms and shoulders | Follow Through, a blade's arc, and Root Access, a gold key with a # for its bit, off the right shoulder. Under Load, a pressure gauge in the red, off the left. Last Token, a gold cartridge, on the front of the right forearm. Flush, a red valve wheel, on the back of the left |
| Floating behind | Double Dispatch, an arrow over its ghost, straight behind. Recursion, a violet spiral, to the left of it. Thermal Throttle, a dial thermometer, to the right. Package Manager, a taped parcel, low on the right |
| Floating, Legendary | Deep Freeze, a jagged ice crystal, behind on the right. Power Surge, a coil throwing arcs, behind on the left. Terminal Velocity, a gold plumb weight with a white-hot tip, low behind on the left |

- **One of each shows,** however many you carry, except the ring and the bracelet.
- **Invisible players and spectators** show nothing.
- **Nothing shows in first person.** The view stays clear for fighting.

**The art** is being redone item by item, to read as real objects the way Risk of Rain 2's do. Ten old ones have it so far (Headroom, Critical Path,
Webhook, both Boot Bands, Chain of Thought, Blast Radius, Checksum Ring, Tail Call, Low Latency) and every new one; the rest are the flat-colour models of
`art/items/worn_models.py` until their turn. The style: a silhouette of several cuboids, the object its icon shows, its own texture at 2 texels
a player pixel with a lit and a shaded side, teal for what glows on the player's own tech, orange for fire, pale blue for cold.

**Adding one, or redoing one,** takes no code in the mod. It is a Blockbench *Java Block/Item* project, one per item, with the point that is pinned to the
body at (8, 8, 8) and -z forward. Cubes turn about one axis only, by 22.5 or 45 degrees: the game drops the whole model over any other angle.
1. Describe the cubes and their painted details in a script beside `art/items/worn/pilot.js`, and run `art/items/worn/kit.js` and then the script
   inside Blockbench, or without it: `node art/items/worn/kit_node.js <script> [<id> ...]`, which comes out the same. `kcWorn.build(id, cubes)` paints
   and packs the texture and writes `art/items/worn/<id>.bbmodel` (the source), `models/worn/<id>.json` (with full light on glowing cubes, which
   Blockbench's own export leaves out) and `textures/item/worn/<id>.png`. An item edited by hand afterwards is taken out of its script, or the next run
   writes over it.
2. Write `assets/killclaude/worn/<id>.json`: the model and its places. A place has a `bone` (`head`, `body`, `right_arm`, `left_arm`, `right_leg`,
   `left_leg`), `at` in pixels from the neck, shoulder or hip (x to the wearer's right, y up, -z forward), and if needed `turn` (degrees), `scale`,
   `copies` (shows from that many on). `name_lift` moves the player's name up for something tall on the head.
3. Take the item out of `MODELS` in `worn_models.py` if it is there.
4. Check that it runs into nothing: `python art/items/worn_overlaps.py <id>`.
5. Look at it: `python art/items/worn/shots.py <id>` draws it alone and on a plain body into `art/items/worn/shots/`, and `--together <id> ...`
   several at once. Those are not the game: `KC_WORN_SHOTS=1 scripts/cloud-client.sh` saves `run/screenshots/worn_*.png`, from all sides, on both
   player models.

The game test `everyPassiveIsWorn` fails while a passive has no file. In the game a missing one just isn't drawn.

In code: `ItemServer` counts, `items/worn/Worn` sends the counts to everyone near, `items/worn/client/WornLayer` draws.

## Decisions (Claude's, veto at playtest)

- **"Extra Tokens" is now Headroom.** Tokens are the currency, so the old name would read as money.
- **Backprop goes off on any hit,** not on the next spell, so it suits every weapon.
- **Items may set each other off** (COMBAT §3a), as in Risk of Rain 2, up to three steps deep and each only once in a chain. How a hit travels through all of them: COMBAT §3e.
- **What is locked** is in [../UNLOCKS.md](../UNLOCKS.md) §2.
- **Coins pay the whole party in full**, rather than splitting or going to the first one there.
- **Retry instead of Bigger Context.** Iron's Arms has an attribute for using no ammo and none for
  magazine size.
- **Low Latency speeds guns up too.** Otherwise it would do nothing for a gun player.
- **No armour** (**Decided**, james, 2026-12-27; COMBAT §2.9). A run saved with some opens as usual, and each piece becomes a Checksum Ring (`PackRules.tidy`).
- **Enemy damage stays as it was.** Armour stopped less than it seemed: it was one defensive find in four, and those finds are now mostly rings. Simulated from the loot tables, with a small
  chest at 40% for a defensive item and a large one at 50%:

  | Damage stopped on average | With armour | Without | A hit does |
  |---|---|---|---|
  | Layer 1, 7 small and 1 large chest | 9.5% | 7.2% | 3% more |
  | Layer 1, every chest and one defensive item from the shop | 14% | 10% | 5% more |
  | Three layers of the first | 23% | 14% | 11% more |
  | Three layers of the second | 31% | 17% | 20% more |

  So layer 1 needs nothing. Later layers need more defensive items or a smaller `Economy.HIT_SHARE`; decide once a run crosses two layers.
- **No vanilla shield in loot.** Our damage type goes past it, so it would be a trap.
- **Heart Pieces come from any chest, whole containers only from the exam**, which stands in for the
  Guardian.

## For other modules

| Call | Does |
|---|---|
| `ToolServer.grant(player, Tool.HOOKSHOT)` | Gives the tool and keeps it given |
| `RunItems.reset(player)` | Clears used containers, Tokens, granted tools and running heals. Call at run start and end; leaving a combat zone does it too. The inventory itself is the stash's job |
| `Tokens.balance` / `add` / `spend(player, amount)` | The purse. `spend` returns false and takes nothing if they can't afford it |
| `WeaponShrine.setWallet(Tokens::spend)` | Set by `ItemModule`, so the shrine costs Tokens everywhere, the playground included |
| `LootRolls` | Everything above is registered in `ItemLoot`: kinds `ITEM`, `HEALING`, `HEART` |

The Hookshot's pull runs on the player's own client, like our other movement; the server decides
what the hook caught and when it ends. Gun effects are transient modifiers on Iron's Arms
attributes, named by id. Item damage goes through the pipeline one proc step deeper, so items do not
set each other off without end (COMBAT §3a).

Icons and the Hookshot's marks are pixel art drawn by `art/items/item_sprites.py`. Edit there and run it again.

## Checked, and not checked

- **GameTests** (`dev/ItemGameTests` and `dev/HookshotGameTests`): hook on an anchor, on stone, on a Token and on a physics
  body; tool comes back; every passive (the gun ones only as far as the attribute: no gun was
  fired);
  Tokens; healing; hearts; loot.
- **Real client**, `KC_SELFTEST_ONLY=items`: every button of the Items console, a Hookshot ride to an
  anchor, the rope, the Token count, reset.
- **Real client**, `KC_SELFTEST_ONLY=healing`: the Hotfix drunk with the real key until it is empty, then a Patch, an Update and Backport, the last seen from the front.
  Its other rules are in `dev/HotfixGameTests`. **Not checked:** how it feels in a fight, its sounds, two players.
- **Real client**, `KC_SELFTEST_ONLY=hookshot`: an off-aim shot, the throw, the brake, the whole range at speed,
  and screenshots of the marks and the model. `runRunSelfTest -Pwing=line_of_sight` crosses every gap of the
  Hookshot wing, and its two small landings a second time letting go at full speed.
- **Worn items:** `dev/WornGameTests` (2). In a real client: all 18 from six sides, wide and slim, and alone. With two clients
  connected, each saw the other's items, and one taken away disappeared for the other. Not checked: beside long capes.
- **The bands, the Legendaries of COMBAT §3c:** `dev/PairGameTests` (5). No person has played with them, and their numbers are first guesses.
- **Attention Head, Backprop:** `dev/FirstLotGameTests`, and in a real client with `KC_SELFTEST_ONLY=firstlot`. No person has played with them.
- **Luck, bleeding and the procs:** `dev/ProcGameTests` (6), and in a real client `KC_SELFTEST_ONLY=builds`: the three builds on the board, each against six Spinners. No person has played with them, and their numbers are first guesses.
- **Failover Necklace:** one early client run showed too many golden hearts. The number was what three necklaces and a Rounding Ring give, and it never came back, so the likeliest cause is that the test had pressed its button too often. The self-test now says how many necklaces there were.
- **Not checked:** how any of it feels, sounds, two players, and jumping off the rope. The hook on a
  moving platform and from anchor to anchor is done by the run self-test in Line of Sight.

## Not built

The other tools, the shop, the rest of the passive pool, set bonuses, and an icon for "this passive
is active".
