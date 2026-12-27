# Finders Keepers

Branch job **J2** (belongs to [The Cache](../../cache/README.md) §7c). Claude's lost-property office: shelves, labels, long corridors, and five golden things on a central plinth.

This is the **first playable two-room slice**: Room 1 (*The Counter*), Room 2 (*Shelves A to F*), and a temporary wool room at the south end so the branch runs door-to-wool end-to-end.

## How it works

1. **Five golden things** (*spoon*, *duck*, *crown*, *trophy*, *teapot*) sit on the central stone plinth in each fight room, rendered on stand-ins as floating gold block displays with floating labels.
2. **Thieves** (Token stand-ins until the Evictor model arrives) emerge from wall holes marked with a glowing lamp overhead, walk to the plinth, pick up one treasure each, and carry it overhead toward the nearest unblocked wall hole. **Thieves do not attack while stealing or carrying.**
3. **Hit to drop:** `TreasureHeist.init()` registers a `LivingDamageEvent.Post` listener scoped strictly to entities tagged `kc_fk_thief`. Any damage makes a carrying thief drop its treasure on the floor immediately and briefly stuns it from stealing again.
4. **Walk over to return:** walking within `RETURN_RADIUS` (1.8 blocks) of a dropped treasure returns it to the plinth with a chime.
5. **Tipping shelves (Room 2):** each of the two wall holes (`west` and `east`) has an upright dark oak shelf right beside it with an interactive lever. Using the lever tips the shelf (`Site.Stage`), sealing that hole, turning off its overhead lamp, and blocking thieves from spawning there or escaping through it.
6. **Payout:** when a room's waves clear, every saved treasure pays `TOKENS_PER_SAVED` (8) Tokens to every player in the run. Losing all five loses only the bonus money and never fails the room.

## Rooms in this slice

| # | Room | Bounds (local) | What happens |
|---|---|---|---|
| — | Lobby | `(0, 0, 1)` | Standard `Halls.lobby`, facing south |
| 1 | **The Counter** | `x -12..12, z 18..44, y 1` | Central plinth at `(0, 1, 31)`, reception counter on west, 1 east wall hole at `(12, 1, 31)`, 1 slow thief (Token stand-in, no other enemies). Clears -> opens `counter_out` |
| 2 | **Shelves A to F** | `x -16..16, z 54..88, y 1` | Central plinth at `(0, 1, 71)`, labelled shelf rows A–F, 2 wall holes at `(-16, 1, 71)` and `(16, 1, 71)` with tippable shelves beside each, 2 waves (`Token`, `Pop-up`, `Speculator`, `Linter` via `Asks`) + dedicated thieves from unblocked holes. Clears -> opens `shelves_out` |
| — | Temporary wool room | `(0, 102, 1)` | `Halls.woolRoom` so the 2-room slice can be played and robot-tested door-to-wool |

## Constants (`TreasureHeist`)

| Constant | Value | Meaning |
|---|---|---|
| `TOKENS_PER_SAVED` | `8` | Bonus Tokens per saved treasure paid to every player on room clear |
| `RETURN_RADIUS` | `1.8` | Horizontal walk-over distance to return a dropped treasure |
| `STEAL_RADIUS` | `2.0` | Horizontal distance at which a thief grabs a treasure |
| `ESCAPE_RADIUS` | `1.9` | Horizontal distance at which a carrying thief escapes into an unblocked hole |
| `SLOW_THIEF_SPEED` | `0.14` | Room 1 thief speed (blocks/tick, ~2.8 b/s) |
| `THIEF_SPEED` | `0.20` | Room 2 thief speed (blocks/tick, ~4.0 b/s) |
| `THIEF_SPAWN_INTERVAL` | `140` | Ticks (7 s) between dedicated thief spawns in Room 2 |
| `THIEF_STUN_TICKS` | `30` | Ticks (1.5 s) before a thief can steal again after dropping |
| `MAX_THIEVES_BASE` | `1` | Base simultaneous thieves in Room 2 (+1 per extra party member) |

## What is tested

- `FindersKeepersGameTests.levelChecksPass`: verifies `LevelChecks.run(FindersKeepers.build())` and `LevelChecks.unguarded(FindersKeepers.build())` both return empty.
- `FindersKeepersGameTests.stealHitDropAndReturn`: verifies stealing, dropping immediately via real `LivingDamageEvent.Post` on a tagged `TokenEntity`, and walk-over return within `RETURN_RADIUS`.
- `FindersKeepersGameTests.tippedShelfBlocksHole`: verifies tipping a shelf blocks its hole, reroutes thieves to the remaining open hole, handles both holes blocked, and pays `0` bonus Tokens when all 5 are lost.
- Playground board `FindersKeepersStation` (`District.PLOTS`, slot 36): **From door** and **Room 2: Shelves** jump button.

## What is open

- Remaining rooms of the full 6-room branch: Room 3 (*The Cloakroom* breather), Room 4 (*The Turntable* rotating plinth + 4 holes), Room 5 (*The Scales* gather/supplies), Room 6 (*The Vault* + boss *The Magpie* on stand-in).
- Tuning `THIEF_SPEED`, `THIEF_SPAWN_INTERVAL`, and `TOKENS_PER_SAVED` after james playtests Rooms 1 & 2.
- Swapping Token stand-ins for the **Evictor** (`CA1`) and gold blocks for the **five golden things** (`CA2`) once Claude's models arrive.

## For the detail pass

- Replace the stand-in lever beside each tippable shelf with a physical pushable/hittable shelf prop or Sable hinged body if physics tipping feels better in playtesting.
- Add more lost-property office clutter (tagged crates, coat hooks, misplaced items with Claude's notes) outside the fight lanes once the layout is locked.
- Replace the temporary wool room at `z = 102` with Rooms 3–6 and The Magpie's vault.
