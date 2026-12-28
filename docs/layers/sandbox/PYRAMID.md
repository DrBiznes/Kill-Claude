# The Buried Pyramid

The second building for the wide spot of The Sandbox (README §4). A map has this or The Toy Boat. **Claude's call,** all of it, and **not built yet.**

**The idea:** **a key comes out of its lock again, and the gate shuts behind it.** You never have enough keys for every gate, so the question is always which one you can spare. A small dungeon like Zelda's, but nothing in it is ever used up.

**It thinks where the boat fights.** A stepped pyramid out of a mould, half buried. 47 across, 24 high, cellars down to 14 below the sand.

## 1. How keys work

- **A lock** is a block in the wall with its gate's colour over it. Hit it or click it with a key in your pocket: the key goes in and the gate opens. Hit it again: the key comes out and the gate shuts.
- **Every gate has a lock on both sides,** so whoever takes the key along is never shut in.
- **The pocket belongs to the whole party.** The HUD shows how many keys are in it.
- **A red gate is the other way round:** open while its lock is empty, shut while a key is in it.
- **Never stuck:** a game test walks through every state anybody can get into and looks for a way out of each. A bell at the way in still puts all keys back.

## 2. The way through

| Room | What | What it teaches |
|---|---|---|
| **The door** | Buried. Hit the red spade and the sand runs off it | It is dug free |
| **One key** | One key on a stand, two gates in a row, and the way on is behind the second | Take the key back out |
| **The gallery,** a fight | Four gates, each with a niche behind it. One has shooters in it, one a supply | A gate also keeps things in. Shut the shooters away or let them out |
| **The five rooms,** the puzzle | Two keys, seven gates, one of them red. The third key lies in the far corner | Go round and come back for the key you left |
| **The cellar,** a fight | The floor's middle is a red gate over a pit | Pull the key when they stand on it |
| **The great gate** | Three locks, for all three keys. A supply before it | Collect what you left behind: the way back is short now |
| **The burial chamber** | **The Sphinx** | Below |

## 3. The Sphinx

A stone cat the size of a cart. It used to sit in the entrance and let everybody stroke it. **If it fits, it sits:** it can't walk past an open hole in a wall.

Four tunnels lead into the chamber's wall, each with a gate and a lock on a post well away from it.

**How it goes down:** open a tunnel and it goes in. Take the key out while it is inside, and the gate comes down on its tail. There it is, stuck, with its back to you.

| Round | What changes |
|---|---|
| 1 | One key. It goes into any open tunnel, and turns round in there for 3 s |
| 2 | It looks at the post first, and doesn't go in while somebody stands within 5 blocks of it. Hit the lock from further off: shots and thrown things count |
| 3 | It only goes in where it sees light at the other end. Tunnels are joined in pairs, so that takes both keys, and both have to come out while it is between the gates |

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Pounce** | 1.1 s, a disc of 3.2 | Jumps on it from anywhere | Step out |
| **Swipe** | 0.7 s, a fan of 100 degrees, 6 blocks | Its paw across the front | Be behind it |
| **Hairball** | 1.0 s, a line | A ball of sand that bursts into a ring of eight slow shots | Step off the line, then between them |

## 4. Model brief: the Sphinx

GeckoLib Animated Model, object id `sphinx`. Technical rules, the renovation's look and `box_1` to `box_3` as for the Grandfather (`art/scripts/grandfather.py`).

- **Who:** a cat of pale sandstone with a pharaoh's headcloth in faded blue and gold, big ears through the cloth, a chipped nose, long front paws and a tail with a sandstone tuft. It moves like a cat, not like a statue.
- **Size:** 2.6 blocks wide, 3 high to the top of its ears, 4.5 long without the tail. Hitbox 2.6 by 2.8. It has to fit a tunnel 3 wide and 3 high when it crouches.
- **The renovation:** a gray steel mask over its face (`box_1`), a gray collar with the cold lamp (`box_2`), a gray plate bolted to its back (`box_3`). They go one a round. Freed, it squints with pleasure.
- **Seen from** all sides. When it is stuck you see it from behind.

| Animation | Length | What |
|---|---|---|
| `idle` | 2.4 s, loop | Sits, tail round its paws, one ear turns |
| `move` | 0.8 s, loop | A prowl, low, shoulder blades moving. About 1.6 blocks a loop |
| `spawn` | 1.8 s | A statue lying with its paws out; sand falls off, it stands up and stretches |
| `crawl` | 0.8 s, loop | The same prowl at its lowest, no higher than 2.8 blocks |
| `look` | 1.0 s | Stops, head up, both ears forward: it has seen a hole |
| `telegraph_pounce`, `attack_pounce` | 1.1 s, 0.7 s | Crouches and wiggles its behind; flies stretched out, lands at 0.45 s. Code moves it |
| `telegraph_swipe`, `attack_swipe` | 0.7 s, 0.5 s | Lifts a paw; across the front, contact at 0.1 s |
| `telegraph_ball`, `attack_ball` | 1.0 s, 0.5 s | Heaves three times; out at 0.1 s |
| `yanked` | 0.7 s | The gate lands on its tail: shoots up, all legs out |
| `stunned` | 2 s, loop | Flat on its belly, tail held at the floor behind it, scrabbling |
| `break` | as the Grandfather | One gray part comes off |
| `freed`, `happy` | as the Grandfather | Shakes itself, yawns; lies on its back, paws in the air |
| `hurt`, `death` | the usual | |

It needs a glow mask: the lamp on `box_2`, and its eyes once it is freed.
