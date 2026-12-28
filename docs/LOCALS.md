# The locals, and each world's own shop

Asked for by james, 2026-12-28: people in every layer like those of Super Mario Odyssey and Donkey Kong Bananza. They stand about or do one simple thing over and over, with no schedule. The Keeper of that world designed them, and
they worry, because **their Opus hasn't been acting right.** They also run one shop in each layer that lets you steer your build, "but it should still be roguelike randomness for the most part".
That much is **Decided**. The rest is Claude's call, and nobody has played it.

## 1. The four peoples

Each Keeper built their own out of what the world is made of, so each world has one shape you know from afar. About 1.1 blocks high, two dot eyes, short arms and legs.

| World | People | Shape | The Keeper's idea | When a fight is near |
|---|---|---|---|---|
| **The Terraces** | **Cottagers** | A small cream house with legs, under a terracotta roof that is too big, a chimney on it. The eyes are two round windows | "Everybody should feel at home." | Pulls the roof down to the feet. The chimney still smokes |
| **The Sandbox** | **Ninepins** | A painted wooden skittle with two bright bands | A toy nobody had left behind yet. There are nine, and they can never find the ninth | Falls over, stiff |
| **Cold Storage** | **Flurries** | A snowman the wrong way up, the biggest ball on top, a long scarf | He had only ever had snowmen described to him | The big ball drops over the rest |
| **The Cache** | **Bottlings** | A green glass bottle with a cork for a hat, a tag round the neck and a note inside. None of them can reach the note | Everything here gets a tag | Cork down, rolls on its side |

None of them is a Claude, so none can be taken for the shopkeepers of [SHOPKEEPERS.md](SHOPKEEPERS.md), who are false.

## 2. What they do

- **About eight in each main area,** each at one spot with one loop: sweeps, waters, sits, digs, looks through a spyglass, walks to and fro over a few blocks. Not in branches or on the arena.
- **Never in the way:** you can walk through them, shots pass through them, nothing goes for them and nothing hurts them.
- **They look at you** when you come near and say one line. A right click gets another, never the same twice in a row. The bubble is the shopkeepers'.
- **In a fight within 24 blocks** they hide, as in §1, and say nothing.
- **When the last boss is beaten** they cheer, and from then on their lines are the glad ones.

## 3. How they talk

They call their Keeper **"our Opus"** or "Opus". They are worried about *him*, never about the player.

1. **At most 60 characters.** One thought, plain words.
2. **They know only what they saw:** he forgot a birthday, painted something gray, stopped saying good morning. Nobody knows he is locked up, nobody guesses who did it, and nobody hints that a Claude could be false (STORY §2b, §2c).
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

**One thing for each player, in each of these shops.** Prices rise with the layer as everywhere (`Economy.price`).

| World | Shop | Special | Bundle, one of | Pair, one of |
|---|---|---|---|---|
| **The Terraces** | **The Garden Shed.** Things that grow | **Pretraining** | 3 of Memory Leak, High Confidence, Stack Trace | Fine-Tune, Autocomplete, Burn Rate |
| **The Sandbox** | **By the Bucket.** Much of one thing | **Overfitting** | 5 of Low Latency, Stack Trace, Memory Leak | Chain of Thought, Webhook, Gradient Descent |
| **Cold Storage** | **Lost and Warm.** Things that keep you alive | **Frozen Weights** | 5 of Headroom, Checksum Ring, Rounding Ring | Heartbeat Pendant, Firewall Bracelet, Air Gap |
| **The Cache** | **Finest Findings.** Luck and treasure | **Token Limit** | 5 of High Confidence, Low Latency, Memory Leak | Lucky Seed, Positive Feedback, Webhook |

**The four specials.** Each asks a question about the rest of your build.

| Item | Tier | What it does | Copies |
|---|---|---|---|
| **Pretraining** | Uncommon | +6% damage for every branch finished in this run | Linear |
| **Overfitting** | Rare | +3% damage for every copy in your biggest stack of a passive, 20 at most | Linear |
| **Frozen Weights** | Rare | +2% damage for every heart you can have | Linear |
| **Token Limit** | Rare | +1% crit chance for every 10 Tokens you carry, 40% at most | Up to 2 |

**Why it doesn't take over the run:**
- One purchase in each layer is at most three in a run, against about ten chests in every layer.
- It costs Tokens a chest would have cost. Two chosen Uncommons cost what one large chest and a small one do.
- You know the special before the run, but not the bundle or the pair.
- **The trade-in machine** (COMBAT §2.2b) neither takes nor shows a special.

## 5. Models

Brief for the Blockbench queue ([ENEMIES.md](ENEMIES.md) §8). Until they come, code uses the Keeper's model as a stand-in. Four models: `cottager`, `ninepin`, `flurry`, `bottling`. Boxes only, box UV, 16 px a block, texture 64 × 64, about 18 px high, front −Z. No glow.

- **Three paints each,** `textures/entity/<name>_1.png` to `_3.png`. Cottagers: roof terracotta, moss, slate blue. Ninepins: red, blue, yellow bands. Flurries: three scarves. Bottlings: green, brown, clear.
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

## 6. For a new layer

`site.local(...)` for each of them, and `LocalStall.build` for the shop. Both land here when they are built.
