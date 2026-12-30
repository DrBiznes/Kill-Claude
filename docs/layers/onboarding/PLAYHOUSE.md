# The Playhouse

The second building for the house spot of The Terraces (ROOMS_AND_PUZZLES §3b). A map has this or the Greenhouse. That there is one is **Decided** (james, 2026-12-27); everything below is **Claude's call. Built** and crossed by a robot, not played by a person yet. Code: `rooms/content/onboarding/built/playhouse`, `enemy/boss/PrompterEntity`.

**The lesson was "speaking up".** The renovation gave everybody's lines to one loud voice. **The idea:** ropes on the post in the middle of the stage let scenery down. It is cover first, then it falls on enemies, and in the end it throws a voice back.

A round theatre with a stage in the middle and benches all round, 13 below the floor. **One stage for the whole branch,** so you come back to a place you know and it has changed: the scenery is a garden, then a harbour.

## 1. The way through

| Part | What | What it teaches |
|---|---|---|
| **Foyer** | A painted tree stands in the way, a rope of its colour hangs beside it | Hit a rope and its scenery moves |
| **Act one,** a fight | Four painted flats hang over the stage, four ropes on the post. Enemies come from the front benches, shooters among them | Scenery stops shots, and hurts whoever stands under it. A line on the floor in the rope's colour shows where |
| **The fall** | All four trapdoors open after the fight, with water below | It leads on. The curtain opens too, so nobody is shut in |
| **Under the stage,** a game | **Hecklers** (§1a): gray megaphones come up in five windows, and each window has a shutter on a rope | Pull while it takes its breath. Sooner is too soon: the lesson The Prompter asks for, without showing The Prompter |
| **Act two,** a fight | Trapdoors open in turn, two at a time. They glow for 1.5 s first | Drive enemies onto one: what falls is gone. A player who falls lands in the water and takes the stairs |
| **Act three** | **The Prompter,** 8 s after act two | Below |
| **The box of honour** | Its curtain opens on the wool, across from the way in | |

**Scenery:** a flat stays down 8 s and goes up by itself, so nobody has to tidy up. It does 30 to an enemy under it, 3 to a player, and pushes out whoever is still there.

## 1a. Hecklers

**Decided** (james, 2026-12-30): the puzzle under the stage trains dropping scenery during a breath, and it must not show the boss or its fight beforehand. Which game, and its numbers, are Claude's call. It took the place of a painted hill in five strips, a logic puzzle with one answer.

The board is five windows in front of a painted night sky. A handle hangs before each, in its colour, over a floor of the same colour.

- **A heckler** is a gray megaphone on a stand. It comes up in a window whose shutter hangs, waits 0.6 to 1.5 s, then takes its breath: it swells, its mouth blinks faster and faster, and the sound is the one The Prompter's breath has. Then it shouts.
- **A shutter** falls in 0.2 s, stays down 2.5 s and goes up by itself. Pulled as the heckler comes up, it is up again before the shout. So the breath is the moment, and a game test holds the numbers to that.
- **A shout into a shutter** lights one of seven footlights. **A shout that gets out** blows back whoever stands before that window, hurts nobody and puts one footlight out, but never one of an earlier round.

| Round | Footlights | What changes |
|---|---|---|
| 1 | 2 | One at a time, a breath of 2 s |
| 2 | 2 | A breath of 1.6 s, as long as The Prompter's |
| 3 | 3 | Two at a time, 0.7 s apart and at most two windows apart, so that somebody alone can reach both |

Seven lit opens the stairs and sets the stage for act two. Nobody below, nobody comes up. It takes about a minute without a miss, and the windows are picked anew every time.

**Not done:** it is the same for one player and for four. More at a time for a bigger party would be the first thing to try.

## 2. The Prompter

It sat in the box at the front of the stage and whispered to anybody who had lost their words. Now it shouts everybody's lines before they can. It never walks: it sinks into one trapdoor and comes up out of another. Every third thing it does is a shout.

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Shout** | 1.6 s, a wide fan on the floor | A wall of sound, 15 blocks far. Throws you back | Stand behind scenery |
| **Lines** | 0.8 s, three lines | Three sheets of paper | Step between |
| **Stamp** | 0.9 s, a ring | The boards jump, a ring low over the floor | Jump |

**How it goes down:** its own shout comes back from the flat in front of it. Then it lies on its back for 6 s.

| Round | What changes |
|---|---|
| 1 | Any flat that is down in front of it will do |
| 2 | It leaves for a place without scenery before it shouts, twice at most. The flat has to come down while it takes its breath |
| 3 | A shout blows the flat away, and it takes two in a row that come back. The second comes from another trapdoor and needs its own flat |

A flat blown away can be used again after 6 s. The others work meanwhile.

**Open:** it doesn't help in The Tutorial's fight yet (`Friend`, BOSSES), like the Grandfather.

## 3. Model brief: the Prompter (made)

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
