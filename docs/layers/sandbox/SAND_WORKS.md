# The Sand Works

**Built, on stand-in boss models.** The second themed set, for The Sandbox's general doors. In the playground only, on the SAND WORKS board. No run deals it (`Wings.SAND_WORKS`), and no person has played it.
How a set is made: [sets/README.md](../../sets/README.md). Everything here is **Claude's call**.

**Twist:** moving belts carry you and the enemies. Hit a target on a post, and every belt of the room turns round. Belts lead into chutes, which end an enemy and put a player back, and under presses.

| Part | Rooms | In code |
|---|---|---|
| First room | `first_belt`: a belt against you from wall to wall | `rooms/content/sandbox/hidden/sand/SandWorks` |
| Fights | `sorting_floor`, `roundabout` (round), `loading_dock` (two floors), `press_line`, `hopper` (round), `wash_trench` | the same |
| Breathers | `back_store`: a store behind a belt that runs against you. `run_up`: a gap too wide without a belt to run on | the same |
| Before the boss | `tool_shed` | the same |
| Boss, one of two | `unloading_bay`: the Core Dumper ([BOSSES.md](../../BOSSES.md) §32). You get it to park on a belt | `UnloadingBay`, `enemy/boss/CoreDumperEntity` |
| | `sand_pit`: the Bit Bucket ([BOSSES.md](../../BOSSES.md) §34). You sort what the belts bring it | `SandPit`, `enemy/boss/BitBucketEntity` |

Belts, targets and presses: `combat/belt`, numbers in `BeltTuning`. During a run: `rooms/sets/BeltRack`. A room lays them with `Piece.belt`, `turner`, `chute` and `press`.

Its wool is magenta: The Sandbox's Garbage Collection already has brown.

## What is left

1. **james plays it** from the SAND WORKS board. Numbers are first guesses: how fast belts are, how many enemies they end, how hard the two bosses are.
2. If they like it: the bosses' models (BOSSES §33 and §35), a place among The Sandbox's general doors, then a whole run with it and saving.

**What was checked:** 300 layouts without a problem. The robot took twelve layouts from door to wool and beat both bosses, the Core Dumper in nine and the Bit Bucket in three. It has now been in every fight room. Its pictures were looked at.
Ten seconds of belts, turned twice, left none to three enemies standing. **Not checked:** two players, and whether it is fun.
