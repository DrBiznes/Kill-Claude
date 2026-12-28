# The Playhouse

The second building for the house spot of The Terraces (ROOMS_AND_PUZZLES §3b). A map has this or the Greenhouse. That there is one is **Decided** (james, 2026-12-27); everything below is **Claude's call** and **not built yet**.

**The lesson was "speaking up".** The renovation gave everybody's lines to one loud voice. **The idea:** ropes at the edge of the stage let scenery down and pull it up. It is cover first, then it falls on enemies, and in the end it throws a voice back.

A round theatre, 31 each way, 13 below the floor and 40 above. **One stage for the whole branch,** set anew for each act, so you come back to a place you know and it has changed.

## 1. The way through

| Part | What | What it teaches |
|---|---|---|
| **Foyer** | A rope by the closed curtain, and a painted tree over the way | Hit a rope: what hangs over its mark comes down. Again: it goes up |
| **Act one,** a fight | A garden set. Four ropes, four painted flats, shooters on the balcony | Scenery stops shots, and hurts whoever stands under it. Its shadow shows where |
| **The fall** | The floor's trapdoor opens after the bow | It leads on, so nobody can miss it |
| **Under the stage,** a puzzle | Five strips of a painted hill on counterweights. Every rope pulls one up and lets another down | The hill has to be whole. You see what is wrong, and every pull can be undone |
| **Act two,** a fight | A harbour set. Two traps open and shut in turn, and what falls through fights on below | Drive enemies onto a trap, or follow them |
| **Act three** | **The Prompter** | Below |
| **The bow** | The wool in the middle of the stage, the curtain opens on the garden | |

## 2. The Prompter

It sat in the box at the front of the stage and whispered to anybody who had lost their words. Now it shouts everybody's lines before they can. It never walks: it sinks into one trap of the stage and comes up out of another.

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Shout** | 1.6 s, a long breath, a wide fan on the floor | A wall of sound, 14 blocks far. Throws you back | Stand behind scenery |
| **Lines** | 0.8 s, three lines | Three sheets of paper | Step between |
| **Stamp** | 0.9 s, a ring | The boards jump, a ring low over the floor | Jump |

**How it goes down:** its own shout comes back from scenery that stands close in front of it.

| Round | What changes |
|---|---|
| 1 | Any flat that is down in front of it will do |
| 2 | It comes up where nothing stands. The flat has to come down while it takes its breath |
| 3 | A shout blows the flat away, and it shouts twice. The second one needs a flat too |

Between shouts all ropes work, and a flat blown away hangs up there again after 6 s, so nobody is ever without one.

## 3. Model brief: the Prompter

GeckoLib Animated Model, object id `prompter`. Technical rules, the renovation's look and `box_1` to `box_3` as for the Grandfather (`art/scripts/grandfather.py`).

- **Who:** a prompter's box that came alive: a round hood of cream painted wood like a seashell, open in front, with a small warm face in its shade. Two short arms in white gloves, one holds a dog-eared script. Under it a skirt of red velvet with a gold fringe down to the floor. No legs.
- **Size:** about 3 blocks wide, 3.5 high. Hitbox 2.6 by 3.4.
- **The renovation:** a gray steel megaphone clamped over its mouth (`box_1`), a gray band with the cold lamp over its brow (`box_2`), a gray frame round the hood (`box_3`). They go one a round. Freed, it has a small smile and whispers behind its glove.
- **Seen from** all sides, mostly from in front and a little below.

| Animation | Length | What |
|---|---|---|
| `idle` | 2 s, loop | Reads along in the script, lips moving |
| `spawn` | 1.5 s | Rises out of the floor, shakes out the velvet |
| `sink` | 0.5 s | Straight down until nothing is above the floor |
| `rise` | 0.5 s | Up again, hood last to settle |
| `telegraph_shout` | 1.6 s | A long breath: leans back, the hood swells, the script goes behind its back |
| `attack_shout` | 0.8 s | Throws itself forward, contact at 0.05 s, shakes |
| `telegraph_lines`, `attack_lines` | 0.8 s, 0.5 s | Rips three pages out; throws them, leaving at 0.1 s |
| `telegraph_stamp`, `attack_stamp` | 0.9 s, 0.5 s | Lifts itself 1 block by the arms; drops, contact at 0.1 s |
| `yanked` | 0.8 s | Its own shout hits it: the hood rings like a bell, it tips over backwards |
| `stunned` | 2 s, loop | On its back, gloves over where its ears would be |
| `break` | as the Grandfather | One gray part comes off |
| `freed`, `happy` | as the Grandfather | Whispers a line behind its glove, bows; sways, script held to its chest |
| `hurt`, `death` | the usual | |

It needs a glow mask: the lamp on `box_2`, and its face once it is freed.
