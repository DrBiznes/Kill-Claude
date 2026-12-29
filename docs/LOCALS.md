# The locals, and each world's own shop

Asked for by james, 2026-12-28: people in every layer like those of Super Mario Odyssey and Donkey Kong Bananza. They stand about or do one simple thing over and over, with no schedule. The Keeper of that world designed them, and
they worry, because **their Opus hasn't been acting right.** They also run one shop in each layer that lets you steer your build, "but it should still be roguelike randomness for the most part".
That much is **Decided**. The rest is Claude's call. The four worlds in runs have theirs: a robot met everybody and bought from every shop, and no person has. The Fine Print's, the Dog-Ears, wait in the playground for their land.

## 1. The peoples

Each Keeper built their own out of what the world is made of, so each world has one shape you know from afar. About 1.1 blocks high, two dot eyes, short arms and legs.

| World | People | Shape | The Keeper's idea | When a fight is near |
|---|---|---|---|---|
| **The Terraces** | **Cottagers** | A small cream house with legs, under a terracotta roof that is too big, a chimney on it. The eyes are two round windows | "Everybody should feel at home." | Pulls the roof down to the feet. The chimney still smokes |
| **The Sandbox** | **Ninepins** | A painted wooden skittle with two bright bands | A toy nobody had left behind yet. There are nine, and they can never find the ninth | Falls over, stiff |
| **Cold Storage** | **Flurries** | A snowman the wrong way up, the biggest ball on top, a long scarf | He had only ever had snowmen described to him | The big ball drops over the rest |
| **The Fine Print** | **Dog-Ears** | A sheet of paper that walks, one corner folded over. Ruled, squared or letter paper | He couldn't bear folded corners, so he gave the corners somebody to belong to | Lies down flat |
| **The Cache** | **Bottlings** | A green glass bottle with a cork for a hat, a tag round the neck and a note inside. None of them can reach the note | Everything here gets a tag | Cork down, rolls on its side |

None of them is a Claude, so none can be taken for the shopkeepers of [SHOPKEEPERS.md](SHOPKEEPERS.md), who are false.

## 2. What they do

- **Eight or nine in each main area, one of them in the shop,** each at one spot with one loop: sweeps, waters, sits, digs, looks through a spyglass, walks to and fro over a few blocks. Not in branches or on the arena.
- **Never in the way:** you can walk through them, shots pass through them, nothing goes for them and nothing hurts them.
- **They look at you** when you come near and say one line. A right click gets another, never the same twice in a row. The bubble is the shopkeepers'.
- **In a fight within 24 blocks** they hide, as in §1, and say nothing.
- **When the last boss is beaten** they cheer, and from then on their lines are the glad ones.

## 3. How they talk

They call their Keeper **"our Opus"** or "Opus". They are worried about *him*, never about the player.

1. **At most 60 characters.** One thought, plain words.
2. **They know only what they saw:** he forgot a birthday, painted something gray, stopped saying good morning. Nobody knows he is locked up, nobody guesses who did it, and nobody hints that a Claude could be false (STORY §2b, §2c). **One exception** (james, 2026-12-29): Porch, by the way into The Terraces, saw it happen, and tells Claude so the first time a player arrives (STORY §2c). Her everyday lines keep to this rule.
3. **Each has one thing of their own** they talk about, and Opus comes up in it.
4. **Two sets of lines:** `worried`, and `glad` once he is free.
5. No name that STORY §2b forbids.

## 4. The world's own shop

The random shop sells what the seed likes. **This one always has the same kind of thing, so you can count on it.** A stall kept by a local, with three shelves:

| Shelf | What | Price on layer 1 |
|---|---|---|
| **The house special** | One item that is found nowhere else, always there | 60 |
| **The bundle** | A stack of one Common. The seed picks which, of three | 50 for three, 85 for five |
| **The pair** | Two of one Uncommon. The seed picks which, of three | 60 |

**One thing for each player, in each of these shops.** Once you have bought, the other two are closed to you. Prices rise with the layer as everywhere (`Economy.price`). A bundle or a pair that the host has not unlocked is passed over for the next in its list ([UNLOCKS.md](UNLOCKS.md)).

| World | Shop | Special | Bundle, one of | Pair, one of |
|---|---|---|---|---|
| **The Terraces** | **The Garden Shed.** Things that grow | **Pretraining** | 3 of Memory Leak, High Confidence, Stack Trace | Fine-Tune, Autocomplete, Burn Rate |
| **The Sandbox** | **By the Bucket.** Much of one thing | **Overfitting** | 5 of Low Latency, Stack Trace, Memory Leak | Chain of Thought, Webhook, Gradient Descent |
| **Cold Storage** | **Lost and Warm.** Things that keep you alive | **Frozen Weights** | 5 of Headroom, Checksum Ring, Rounding Ring | Heartbeat Pendant, Firewall Bracelet, Air Gap |
| **The Fine Print** | **The Footnote.** A bit of everything | **Regularization** | 5 of Headroom, High Confidence, Stack Trace | Fine-Tune, Gradient Descent, Heartbeat Pendant |
| **The Frontier** | **The Lint Trap.** One shot that counts | **Quick Draw** | 3 of High Confidence, Stack Trace, Low Latency | Fine-Tune, Lucky Seed, Air Gap |
| **The Cache** | **Finest Findings.** Luck and treasure | **Token Limit** | 5 of High Confidence, Low Latency, Memory Leak | Lucky Seed, Positive Feedback, Webhook |

**The six specials.** Each asks a question about the rest of your build.

| Item | Tier | What it does | Copies |
|---|---|---|---|
| **Pretraining** | Rare | +6% damage for every branch finished in this run | Linear |
| **Overfitting** | Rare | +5% damage for every copy in your biggest stack of one passive, 15 at most. The specials don't count | Linear |
| **Frozen Weights** | Rare | +2% damage for every heart you can have | Linear |
| **Token Limit** | Rare | +1% crit chance for every 10 Tokens you carry | Linear, but 40% in all at most |
| **Regularization** | Rare | +3% damage for every different passive or accessory you carry, itself among them | Linear, but 45% in all at most |
| **Quick Draw** | Rare | Your first hit after 3 seconds without one deals 60% more. Every pellet of that shot counts; burns and other items' hits don't reset it | Linear. **Claude's call:** the design proposed Uncommon, but every shop special is Rare and costs the same |

**Why it doesn't take over the run:**
- One purchase in each layer is at most three in a run, against about ten chests in every layer.
- It costs Tokens a chest would have cost. Two chosen Uncommons cost what one large chest and a small one do.
- You know the special before the run, but not the bundle or the pair.
- **A special comes from nowhere else:** no chest, no shrine, no gift or swap from the director, and the trade-in machine (COMBAT §2.2b) neither takes nor shows one (`Passive.shopOnly`).

## 5. Models

Five models, made by `art/scripts/townsfolk.py`: `cottager`, `ninepin`, `flurry`, `bottling`, `dog_ear`. Boxes only, box UV, 16 px a block, texture 128 × 64, about 18 px high, front −Z. No glow. The Bottlings are glass with holes in the texture, so they are drawn as cutout.

- **Three paints each,** `textures/entity/<name>_1.png` to `_3.png`. Cottagers: roof terracotta, moss, slate blue. Ninepins: red, blue, yellow bands. Flurries: three scarves. Bottlings: green, brown, clear. Dog-Ears: ruled, squared, letter paper.
- **Bones:** `root`, `body`, `arm_left`, `arm_right`, `leg_left`, `leg_right`, and what §1 names (`roof`, `head`, `cork`). Things in the hand and on the shopkeeper are bones that code shows one of: `hold_broom`, `hold_can` (a watering can), `hold_spade`, `hold_glass` (a spyglass), and `apron`.

| Animation | Length | |
|---|---|---|
| `idle` | 2.0 s loop | |
| `move` | 0.6 s loop | |
| `talk` | 1.0 s loop | |
| `wave` | 1.5 s | |
| `cheer` | 1.0 s loop | Hops, both arms up |
| `hide` | 0.4 s, holds | The last column of §1 |
| `sit` | 2.0 s loop | On the floor, legs kicking |
| `sweep`, `water`, `dig`, `look` | 2.0 s loop | With the thing of that name in hand |
| `read`, `iron` | 2.0 s loop | The Dog-Ears only: reads itself, and irons itself with `hold_iron` |

## 6. For a new layer

Everything about a layer's locals is in one class in the layer's own package, called when all else is built: `Cottagers` in The Terraces, `Ninepins` in The Sandbox, `Flurries` in Cold Storage, `Bottlings` in The Cache, `DogEars` in The Fine Print.

| Call | |
|---|---|
| `site.local(id, folk, paint, x, y, z, yaw, act)` | Somebody at one spot, on the ground nearest to `y`. Small plants make room. `yaw` 0 looks south, 90 west |
| `site.localWalks(id, folk, paint, x, y, z, toX, toY, toZ)` | Somebody who walks to and fro. Keep the way easy |
| `LocalStall.build(site, s, x, feet, z, faces, shop, folk, paint, look)` | The hut with its three shelves and its keeper, whose id is `keeper`. Flat ground five blocks round. The four shops are in `LocalShop`, the layer brings the `Look` |

- **Lines** are in `src/main/lang/en_us/locals.json`, as `killclaude.local.<site>.<id>.<worried|glad|buy|poor|had>.<n>`. To add one, add the next number. The shop's sign is `killclaude.sign.local.<shop>.<1 to 4>`.
- **To call one over for a scene:** `local.call(to)`, `there()`, `attend(at)`, `say(line, ticks)`, and `release()` sends them home. Called, they greet nobody. `Opening.Welcome` is the one use so far.
- **`LevelChecks`** makes sure that everybody stands on ground a player can reach. `LocalGameTests` asks for their lines.
- **To see them:** the board **LOCALS** in the playground, or `KC_SELFTEST_ONLY=locals` for the robot's pictures.
