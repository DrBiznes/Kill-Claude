# The Sand Works

**Paused half done** (james, 2026-12-27, to save usage). The second themed set, for The Sandbox's general doors. In the playground only, on the SAND WORKS board. No run deals it (`Wings.TRIAL`), and no person has played it.
How a set is made: [README.md](README.md). Everything here is **Claude's call**.

**Twist:** moving belts carry you and the enemies. Hit a target on a post, and every belt of the room turns round. Belts lead into chutes, which end an enemy and put a player back, and under presses.

| Part | Rooms | In code |
|---|---|---|
| First room | `first_belt`: a belt against you from wall to wall | `rooms/content/sets/sand/SandWorks` |
| Fights | `sorting_floor`, `roundabout` (round), `loading_dock` (two floors), `press_line`, `hopper` (round), `wash_trench` | the same |
| Breathers | `back_store`: a store behind a belt that runs against you. `run_up`: a gap too wide without a belt to run on | the same |
| Before the boss | `tool_shed` | the same |
| Boss | `unloading_bay`: the Core Dumper | `UnloadingBay`, `enemy/boss/CoreDumperEntity` |

Belts, targets and presses: `combat/belt`, numbers in `BeltTuning`. During a run: `rooms/sets/BeltRack`. A room lays them with `Piece.belt`, `turner`, `chute` and `press`.

**The Core Dumper** is a wind-up toy truck. It drives to where you stood and parks there to wind itself up. Its horn turns the belts away from the presses first, so you turn them once it has parked on one. A press opens it.
Round 1: the belt holds it until it arrives. Round 2: it also tips out sand, and leaves when it is wound up. Round 3: it drives twice before it parks. It stands on the Hall Monitor's model.

## Where to pick it up

1. **Three game tests in `BeltGameTests` failed in their only run:**
   - `aBeltCarriesWhatStandsOnIt`: the Token walked toward the player, against the belt. The player is a spectator now. Not run since.
   - `aRevolverHitsTheSwitch`: the target did not turn from 8 blocks. Cause not known. It may be a real fault: blade, wand and chakram work. The keg's test does the same from 6.
   - `theDumperIsBeatenByThePress`: it stayed parked in round 3. Cause not known. The robot did beat round 3 in the real room.
2. **Look at it in the game.** Only the ray-traced pictures of the rooms were looked at, before the ceiling was made paler. The robot's pictures were not, nor the moving belts, the targets and the presses.
3. **Still missing:** a second boss, a model brief for the truck and the target, a wool color agreed for The Sandbox (brown for now), a whole run with it, and saving.
4. Then james plays it.

**What was checked:** 300 layouts without a problem. The robot took three layouts from door to wool and beat the boss in each. It saw every fight room but `hopper`. Ten seconds of belts, turned twice, left one to three enemies standing.
