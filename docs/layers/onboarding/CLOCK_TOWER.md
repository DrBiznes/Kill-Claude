# The Clock Tower

The second building for the tower spot of The Terraces (ROOMS_AND_PUZZLES §3b). A map has this or the Drop Tower. That there is one is **Decided** (james, 2026-12-27); everything below is **Claude's call**.

**The lesson was "being on time".** The renovation made it nine o'clock for good. **The idea:** you ring a bell, and the hands leap as many hours on as it has lamps. First that is a puzzle, once, then a weapon, and in the end what the boss doesn't expect.

**Why not the gear wheels that turn** (the first proposal): floors that carry you are Moving Parts' and the Drop Tower's. One clock that lies on its back does everything here, and is read at a glance.

## 1. The way up

Five round floors, each a dial, 12 blocks apart. A stair in the wall winds three quarters round from one to the next. Every floor has walls of its own, so you know how far up you are.

| Floor | What | What it teaches |
|---|---|---|
| 1, brick | **Puzzle,** six bells | The rule. Easy to get right |
| 2, copper | **Fight,** one hand going round, four bells | Jump the hand. Ring to sweep enemies away |
| 3, stone | **The big fight,** two hands, eight bells, three waves | A bell is always close, so ring often. Supplies |
| 4, dark oak | **Fight,** two hands, four bells with long leaps | Both hands leap far at once, so look where the other one is. Supplies |
| 5, white | **The Grandfather** | Below |
| Balcony | The wool, and a zip line down | Shutters keep out whoever climbs up the outside, and open when he is free |

**The bell puzzle.** Any bell may be first. It goes out, and the two hands point that many bells on from it, one each way. The next has to be one of those two. All out opens the door. With both hands on dark bells everything lights up
again, so nobody can be stuck. `Strikes` is the puzzle by itself, and a test counts the ways through.

**The floor shows the rule** (james, 2026-12-29, stuck on floor 1: "what am i supposed to even doo??"):
- A bell that may be rung next stands on green, has a green lamp over it and gives off green sparks. One a hand has yet to point at stands on copper. One that is out stands on dark stone.
- Words float over the middle of the dial: *Ring every bell once*, then *The hands jump one bell per lamp. Ring a green bell next*.
- A bell no hand points at says so over the hotbar, and the two green ones puff.
- A dead end shows red words, *Both hands point at dark bells. Starting over*, and smoke on the two dark bells. The hands stay put for four seconds before it lights up again.
- Claude's hints (ROOMS_AND_PUZZLES §4b) end with the order to ring by lamps. A test checks that order.

**One puzzle, not two** (**Decided**, james, 2026-12-30: "we also dont need two of the same puzzle in the clocktower"). Floor 3 was the same puzzle with eight bells. It is the tower's biggest fight now, and keeps its eight bells.

**A fight's hands are black with red heads,** and glow orange in a leap; the puzzle's are dark oak and brass (**Decided**, james, 2026-12-30: "it should be clear its not a puzzle and just a combat room"). The boss's floor has the red ones too: red is a hand that hurts.

**The hands in a fight** sweep at knee height, to the bells but not over them. The slow tick does 6 to enemies, a leap 16. Players take 3 and jump over. A bell rests 3 s after it was rung.

## 2. The Grandfather

A grandfather clock that has never been late. He walks after you, round the middle, and always hops over the hand when it comes on time.

| Attack | Warning | What | Answer |
|---|---|---|---|
| **Chime** | 1 s, ring | A ring of blue shots low over the floor | Jump |
| **Pendulum** | 0.9 s, half circle | A swing in front of him, 6 blocks | Get behind him, or away |
| **Cuckoo** | 0.7 s, three lines | Three orange shots | Step between |

| Round | How he goes down |
|---|---|
| 1 | Any leap that hits him |
| 2 | He hears a leap that comes from more than 100 degrees away. Wait until the hand is close, then ring |
| 3 | Two hands, and he can only hop over one. The other has to come right after |

He is down for 6 s. 120 health a round.

## 3. What we know

- **Checked:** a robot climbed it alone and in a whole run, 0 problems, one ring for each round of the boss. It rings at the right moment, so that says nothing about how hard he is.
- **Played:** james, 2026-12-29, alone, stuck on floor 1. What the floor shows since then was seen by a robot's pictures only.
- **Not checked:** nobody with a party.
- **Open:** he has no part in The Tutorial's fight yet (BOSSES, `Friend`). Until then other friends come.
- **Code:** `rooms/content/onboarding/built/clock`, `enemy/boss/GrandfatherEntity`, `dev/ClockRobot`. Map id `terraces.clock_tower.greenhouse`.
