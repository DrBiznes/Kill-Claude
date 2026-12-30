# The Buried Pyramid

The second building for the wide spot of The Sandbox (README §4). A map has this or The Toy Boat. **Claude's call,** all of it. **Built** and crossed by a robot, not played by a person yet. Code: `rooms/content/sandbox/built/pyramid`, `enemy/boss/SphinxEntity`.

**The idea:** **a key comes out of its lock again, and the gate shuts behind it.** You never have enough keys for every gate, so the question is always which one you can spare. A small dungeon like Zelda's, but nothing in it is ever used up.

**It thinks where the boat fights.** A stepped pyramid out of a mould, half buried: 53 across, 27 high, rooms 14 below the sand.

## 1. How keys work

- **A lock** is a dark block between two of its gate's colour. Hit it or click it with a key in your pocket: the key goes in and the gate opens. Again: the key comes out and the gate shuts.
- **The pocket belongs to the whole party.** A line over the hotbar says how many keys are in it.
- **The first two locks go through the wall,** so you can take the key along from the other side. **In the five rooms a lock is on one side only,** and that is the riddle.
- **A gate under red** is the other way round: open while its lock is empty, shut by a key.
- **Never stuck:** the game test `pyramidShutsNobodyIn` walks through every state one player can get into and finds a way on from each. A bell in the first of the five rooms puts all keys back in the pocket.

## 2. The way through

| Room | What | What it teaches |
|---|---|---|
| **The door** | Buried. Hit the red spade and the sand is gone | It is dug free |
| **One key** | A key on a stand, two gates in a row, one key for both | Take the key back out |
| **The gallery,** a fight | Enemies come out of two niches, both under red. Two more niches hold a supply and the second key | A key also keeps things in: shut one side away and fight the other first |
| **The five rooms,** the riddle | Two keys, four gates, one open way. The third key lies at the far end | Go round, and come back for the key you left at the start. 8 turns of a key at best |
| **The great gate** | Three locks for all three keys, and it gives them back | Collect what you left behind |
| **The cellar,** a fight | Two trapdoors in the floor, each with a lock on a post. They glow before they open | Turn the key when they stand on it |
| **The burial chamber** | A supply, then **The Sphinx** | Below |

A run that is loaded again has its keys in the pocket and every gate shut. Found keys, the dug out door and the great gate are kept.

## 3. The Sphinx

A stone cat the size of a cart. **If it fits, it sits:** it can't walk past an open hole in a wall. Two blocks in the corners of its room have a tunnel each, with a gate at both ends. The locks are on posts in the corner across.

**How it goes down:** open a tunnel and it goes in. Take the key out while it is inside, and it is caught by the tail, flat on the floor in front of the gate, for 6 s.

| Round | What changes |
|---|---|
| 1 | It goes into any open tunnel and stays 3 s |
| 2 | Not while somebody stands within 5 blocks of the lock. Hit the lock from further off |
| 3 | Only where it sees light at the other end. Both gates have to be open for it to go in, and both shut to catch it |

After a tunnel, and at the start of a round, it wants no other for 5 s.

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Pounce** | 1.1 s, a disc of 3.2 | Jumps on it from up to 14 blocks away | Step out |
| **Swipe** | 0.7 s, a fan of 100 degrees, 6 blocks | Its paw across the front | Be behind it |
| **Hairball** | 1.0 s, a line of 9 | A ball of sand that bursts into a ring of eight slow shots | Step off the line, then between them |

## 4. Model brief: the Sphinx (made)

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
