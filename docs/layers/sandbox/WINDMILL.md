# The Windmill

The second building for the tall spot of The Sandbox (README §4). A map has this or The Hourglass. **Claude's call,** all of it, and **not built:** james paused new branches (2026-12-28). The boss's model exists.

**The idea:** **you turn the wind.** Hit a paper fan and the wind blows from there, and everything in the mill goes the way it blows: sails, gears, and you in the air.

**It moves where the hourglass fights.** A toy windmill as they stick in every sandcastle: a tower of striped tin, 48 across at the sails and 58 high.

## 1. How the wind works

- **There is one wind for the whole room,** from one side or the other. The fan that blows spins and glows, the others stand still. Streaks in the air show the way.
- **Gears and sails turn with it,** the other way round when it turns. They take about a second to come round.
- **In the air it carries you:** a jump with the wind goes about 3 blocks further, one against it 2 shorter. On the ground it does nothing.
- **Any weapon turns a fan** from any distance, for everybody. A fall never costs more than the way back: nets and landings under every climb.

## 2. The way through

| Room | What | What it teaches |
|---|---|---|
| **The foot** | A gap too wide to jump, and two fans | With the wind behind you it isn't |
| **The gears** | Three big cogs lying flat, with gaps in them. The way out is where the wind doesn't take you | Ride one, turn the wind on it, step over |
| **The flour floor,** a fight | A round floor with an open edge and two fans | The wind pushes whoever is off the ground. Launched Tokens fly overboard |
| **The sails** | Outside. Buckets hang level from the four sails, which turn slowly past three landings | Up on one side, turn the wind at the top, down on the other |
| **The bin,** a fight | Flyers and a crosswind that turns by itself every 6 s, announced a second before | Fight with it |
| **The cap** | A supply, and a stair to the roof | |
| **The roof** | **The Weathercock** | Below |

## 3. The Weathercock

A tin cockerel on the pole in the middle of the roof. It used to say what the weather would be. Now it says what the weather has to be.

**It always faces into the wind.** Its front is all beak and blades. **The key of its clockwork is on its back.**

**How it goes down:** turn the wind so that its back is towards you, and hit the key three times before it comes round. It is wound too tight, spins, and falls off its pole.

| Round | What changes |
|---|---|
| 1 | Four fans, one on each side of the roof. The wind stays where you put it for 8 s |
| 2 | It holds against the wind and turns half as fast, and it crows a fan silent for 10 s: another has to do |
| 3 | It turns the wind itself every 5 s. The key takes three hits in all, no longer three in one go |

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Peck** | 0.8 s, a line of 12 | Shoots down its pole and stabs along the line | Step aside |
| **Feathers** | 0.9 s, three lines | Three tin feathers. The wind bends them | Be upwind |
| **Crow** | 1.1 s, a ring | A blue ring, low over the roof | Jump, and mind the wind |

The roof has a rail with gaps. Whoever is blown off lands in a net and climbs back within 5 s.

## 4. Model brief: the Weathercock

GeckoLib Animated Model, object id `weathercock`. Technical rules, the renovation's look and `box_1` to `box_3` as for the Grandfather (`art/scripts/grandfather.py`).

- **Who:** a cockerel of painted tin, red comb, a fan of tail feathers in faded stripes, wings of overlapping plates. It stands on one leg on a ball, and the ball sits on a pole. The pole is part of the level, the ball is part of the model.
- **Size:** 3 blocks high from the ball to the comb, 3.6 long from beak to tail, 1.6 wide with its wings shut. Hitbox 2.4 by 3.
- **The key:** a big brass clockwork key in the middle of its back, 1.2 blocks across, its own bone `key`, with the axle pointing backwards and up. It has to be seen from the floor behind it, over or between the tail feathers.
- **The renovation:** a gray steel beak guard (`box_1`), a gray comb with the cold lamp (`box_2`), gray plates over both wings (`box_3`). They go one a round. Freed, it ruffles itself and looks proud.
- **Seen from** all sides and from below: it stands about 1.5 blocks over the floor.

| Animation | Length | What |
|---|---|---|
| `idle` | 2 s, loop | Sways on its ball, head in small jerks, `key` turns slowly |
| `spawn` | 1.5 s | Folded up like a tin toy; opens plate by plate |
| `telegraph_peck`, `attack_peck` | 0.8 s, 0.5 s | Leans far back; stabs forward and down, contact at 0.1 s |
| `telegraph_feathers`, `attack_feathers` | 0.9 s, 0.5 s | Opens both wings; throws them forward, feathers leave at 0.1 s |
| `telegraph_crow`, `attack_crow` | 1.1 s, 0.7 s | Fills its chest, up on its toes; crows, contact at 0.05 s |
| `wound` | 0.4 s | The key jumps round half a turn, a shudder goes through the plates |
| `yanked` | 0.9 s | Spins on its ball three times, faster and faster, and topples off to its side |
| `stunned` | 2 s, loop | On its side on the floor, one leg in the air, `key` ticking back |
| `rise` | 0.8 s | From there back onto its ball |
| `break` | as the Grandfather | One gray part comes off |
| `freed`, `happy` | as the Grandfather | Crows softly; struts on the spot |
| `hurt`, `death` | the usual | |

It needs a glow mask: the lamp on `box_2`, and its eye once it is freed.
