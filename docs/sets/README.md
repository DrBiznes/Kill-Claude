# Themed sets: how to make one

What a set is and why: [ROOMS_AND_PUZZLES](../ROOMS_AND_PUZZLES.md) §3c. The first one, to copy from: [FIREWORK_SHED.md](FIREWORK_SHED.md). One set is one job that can be handed over by itself.
Everything here is **Claude's call** unless §3c says otherwise.

| Set | World | Twist | State |
|---|---|---|---|
| [The Firework Shed](FIREWORK_SHED.md) | The Terraces | Powder kegs | In runs, taking turns with the six handmade branches |
| [The Sand Works](SAND_WORKS.md) | The Sandbox | Moving belts that carry you and the enemies, and a target that turns them round | Built, waits for james to play it. Playground only |
| The Cold Store | Cold Storage | Slick lanes of ice: you slide, and what is hit slides on into walls and others | Gemini's, layers/BRANCH_JOBS.md §2 (comes with PR 83) |
| The Engine Room | The Cache | Steam valves: hit one, and a moment later a jet throws whoever stands there | Gemini's, the same page §3 |

Free to take: **lights that go out**, or a twist of your own that nobody above has. Agree on it before you build. Hooks and crumbling floors belong to handmade branches of The Sandbox.

## 1. What a set needs

| Part | How many | Rule |
|---|---|---|
| Look | 1 | A `Look` in the world's palette. Sealed and plain, no one-off props (ROOM_KIT §3c). Floors stay quiet: circles have to read on them |
| Twist | 1 | One sentence, no words needed to understand it, and every starting weapon can use it. It works in any order of rooms, and enemies suffer from it as much as you |
| First room | 1 | Teaches the twist where nothing can hurt you much. No enemies |
| Fight rooms | 6 or more | A layout takes three. Each asks something else of the twist. At least one with a second floor and one with a shape that isn't a box |
| Breathers | 2 | No fight. Supplies, and the twist as a small toy or puzzle |
| Room before the boss | 1 | Supplies |
| Boss rooms | 2 | Handmade, each boss beaten **with the twist** in three rounds (BOSSES §1). It fits the two to be different: one you bring the twist to, one you have to time |
| Sentence for the director | 1 | `RoomSet.says`: what it is, and one or two things he may change in a fight |
| Door in the main area | 1 | A front of its own whose outline says what is inside (`ShedFront`), with a slot named after the set. From The Sandbox on a general entrance does it |
| Wool color | 1 | One that no branch of that world has |

## 2. Sizes and doors

- A room is a method on a `Piece` (`rooms/sets/Piece`). It is written from its doorway at `(0, 1, 0)`, going north, first free row z −5. `enter`, `exit`, `fight` and `site.supply` do the doorways, gates and chests, so any two rooms fit.
- About 30 by 35 blocks for a fight room, up to 40 deep and 14 high. The whole branch stays within `Layout.WIDE` (170) of its origin and `Layout.HIGH` (48) up and down. Give the set an origin of its own on section corners, 512 blocks from the next.
- Seven to ten spawn markers, on the ground, in the air and one turret, never closer than 8 to the doorway. A fight's strength comes from its place in the branch, not from the room.
- `Layout` turns and mirrors rooms. So no bodies, chests, ziplines, launch pads or lifts in `Piece` yet: it refuses them. What only exists in the game goes through `Piece.at`.
- Nothing depends on which room came before. No room is dealt twice in a layout.

## 3. In code

1. `rooms/content/sets/<set>/`: the look, the rooms and one `RoomSet`. Bosses in `enemy/boss`. What the twist does during play is a class of its own, like `rooms/sets/KegRack`.
2. Add it to `Layouts.SETS` and one line to `Wings`. Runs, saving, the monument and the boss board then know it.
3. Texts in `src/main/lang/en_us/sets/<set>.json`.
4. A page here, with the table of rooms.

**It comes from the run's seed** (`Layouts.ofRun`), so a save holds nothing about it. A run's seed is picked so that the layout differs from the last one. Don't draw anything from the clock.

## 4. Done when

| Check | How |
|---|---|
| 300 layouts without a problem | `KC_LAYOUTS=300 ./gradlew runGameTestServer` |
| Each boss falls to the twist and to nothing else, with every starting weapon | A game test, as in `KegGameTests` |
| A robot takes two dozen layouts from door to wool | `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=sets KC_LAYOUTS=24 scripts/cloud-client.sh` |
| Whole runs, and one left and picked up again | `runRunSelfTest -Pruns=1 -Pwing=<set>`, then the same with `-Psave` |
| Pictures of every room looked at | `./gradlew levelViews -Plevel=<set>:<seed>` |
| james has played it | The board FIREWORK SHED in the playground is the pattern. Into runs only after that |

A layout that fails is a bug in a room or a joint. Mend that, don't skip the seed.
