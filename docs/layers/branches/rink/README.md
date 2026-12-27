# The Rink (J1)

Handmade combat branch for **Cold Storage** (first two rooms slice; [Cold Storage brief](../../cold_storage/README.md) §4c, [BRANCH_JOBS](../../BRANCH_JOBS.md)).

**One idea:** On clear ice (`ice`, `packed_ice`, `blue_ice` without a snow layer on top), whatever you hit keeps sliding — curling stones glide ~25 blocks for **18** damage, and hard-hit, shoved, or killed enemies glide until hitting a rink board (**8**) or another enemy (**8** to both, passing speed on). Snow walkways give grip, and players slide natively on ice without taking sliding damage.

## What is built in this slice

- **Lobby** + **Room 1 (Skate hire):** Safe room with one curling stone on a pale `packed_ice` lane, snow walkways on both sides, low white-and-red rink lane boards, a reset button, and a round plate in front of the locked gate (`skate_out`). Landing a stone on the plate opens the gate and spawns a fresh stone back at the firing line.
- **Room 2 (Practice ice):** First fight room with snow walkways round the edge, pale `packed_ice` in the middle (no `blue_ice` on the fight floor), low white-and-red rink boards with wide gates, two curling stones, and ten Tokens lined up in four bowling-pin rows (`1-2-3-4`), plus a "New pins" button to replay immediately.
- **Playground board (`THE RINK`):** `Both rooms`, `1 Skate hire`, `2 Practice`, and `Reset rink` buttons, plus green `Playground` exit buttons inside both rooms.
- **Constants (`RinkTuning.java`):** All numbers (`WALL_DAMAGE = 8`, `ENEMY_DAMAGE = 8`, `STONE_DAMAGE = 18`, `STONE_RANGE = 25`, friction/launch tuning) live in one class.

## Pictures

![Lobby](pictures/lobby.png)
![Room 1: Skate hire (entry view)](pictures/hire_in.png)
![Room 1: Skate hire (plate view)](pictures/hire_plate.png)
![Room 2: Practice ice (entry view)](pictures/practice_in.png)
![Room 2: Practice ice (scoreboard view)](pictures/practice_far.png)

## What is tested

- `./gradlew build`: passed.
- `./gradlew runGameTestServer`: **All 278 required tests passed** (275 existing + 3 new Rink tests):
  - `RinkGameTests.rinkLevelIsSound`: `LevelChecks.run` passed with 0 problems, biome `ice_spikes`, `mapInside = true`, no `blue_ice` on Room 2's fight floor.
  - `RinkGameTests.curlingStoneSlidesAndHurts`: curling stone slid `32.19` blocks on clear `packed_ice` vs `0.31` blocks on `snow_block`, snow carpet over packed ice counted as grip, and the stone one-shot a Token (`18` authored damage, `12` HP Token).
  - `RinkGameTests.enemySlidesIntoWallAndEnemy`: hard-hit Token slid into a board for `+8.0` wall damage (`9.0` total with `1.0` initial hit); sliding one Token into a second dealt `8.0` to both and passed speed on so the second Token slid `4.20` blocks into the board and died.
- `./gradlew levelViews -Plevel=rink`: `0 problems`, 2525 standable spots, 0 traps; all five pictures inspected.
- **Not checked by a person yet:** feel of sliding speed, curling stone distance (`~32` blocks in the test vs `25` target — one constant in `RinkTuning.STONE_ICE_KEEP`), aiming with every starting weapon, sound, frame rate, and co-op play.

## Open / Next slice (after playtest)

- Rooms 3–6 (`Bumpers`, `The changing room`, `Two halves`, `Boss: The Goalkeeper`) and wiring into `Wings` once james confirms sliding feels fun.

## For the detail pass

- Hidden branch (ROOM_KIT §3c): kept plain on purpose. Only check readability of the pale `packed_ice` vs `snow_block` seam, the round plate contrast in Room 1, and warm lighting (>= 10) across both rooms.
