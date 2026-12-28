# Finders Keepers

Branch job **J2** (belongs to [The Cache](../../cache/README.md) §7c). Claude's lost-property office: shelves, signs, long corridors, and five golden things on a low dark central plinth.

This is the **first playable two-room slice**: Room 1 (*The Counter*), Room 2 (*Shelves A to F*), and a temporary wool room at the south end so the branch runs door-to-wool end-to-end.

## How it works

1. **Five golden things** (`GoldenThings.ALL`: *spoon*, *duck*, *crown*, *trophy*, *teapot*) sit on a low dark `DEEPSLATE_TILE_SLAB` plinth in each fight room, laid down with `GoldenThings.put` at pickup delay `0` so Evictors can grab them.
2. **Evictor thieves:** real `EvictorEntity` thieves emerge from wall holes marked with a glowing lamp overhead and run `EvictorEntity.steal(unblockedWorldHoles, gone)`. They pick up a golden thing, carry it overhead without attacking, and flee toward the nearest open hole.
3. **Hit to drop, walk over to return:** hitting an Evictor makes it drop the golden thing natively (`EvictorEntity.hurt`). `TreasureHeist.init()` listens to `ItemEntityPickupEvent.Pre` scoped strictly to items tagged `kc_fk_golden`: it always sets `TriState.FALSE` (so a golden thing never lands in a player's bag), and if the item is off its plinth slot it teleports it back to the plinth with a chime and particles.
4. **No chat, no floating labels:** theft, drop, return, loss, and shelf tipping each have distinct sounds (plus the golden thing overhead and the empty space on the plinth). Shelf letters **A–F** are vanilla `DARK_OAK_WALL_SIGN` blocks mounted on the aisle-facing ends of each shelf.
5. **Mutually exclusive tippable shelves (Room 2):** each of the two wall holes (`west` and `east`) has an upright dark oak shelf right beside it with an interactive lever. Tipping one shelf shuts that hole (`Site.Stage`), immediately lifts the other shelf back up (`site.unstage`), and updates all live Evictors' hole lists via `evictor.steal(...)` so you choose which side to watch.
6. **Payout & persistence:** when a room's waves clear, every saved treasure pays `Economy.pay(BASE_TOKENS_PER_SAVED, site.run.layer())` Tokens (`5` on layer 1, `8` on layer 2) to every player in the run. Lost treasure indices are persisted in `site.facts()` (`fk_lost_<fightId>`) so anything lost stays lost if everybody leaves and comes back.

## Rooms in this slice

| # | Room | Bounds (local) | What happens |
|---|---|---|---|
| — | Lobby | `(0, 0, 1)` | Standard `Halls.lobby`, facing south |
| 1 | **The Counter** | `x -12..12, z 18..44, y 1` | Low dark plinth at `(0, 1, 31)`, reception counter in north-west, two opposite wall holes at `(-12, 1, 31)` and `(12, 1, 31)`, one Evictor thief from each hole, and 4 Tokens in between. Clears -> opens `counter_out` |
| 2 | **Shelves A to F** | `x -16..16, z 54..88, y 1` | Low dark plinth at `(0, 1, 71)`, shelf rows A–F with dark oak wall signs, 2 wall holes at `(-16, 1, 71)` and `(16, 1, 71)` with mutually exclusive tippable shelves beside each, 2 waves (`Token`, `Pop-up`, `Speculator`, `Linter` via `Asks`) + Evictor thieves from unblocked holes. Clears -> opens `shelves_out` |
| — | Temporary wool room | `(0, 102, 1)` | `Halls.woolRoom` so the 2-room slice can be played and robot-tested door-to-wool |

## Constants (`TreasureHeist`)

| Constant | Value | Meaning |
|---|---|---|
| `BASE_TOKENS_PER_SAVED` | `5` | Layer-1 Tokens per saved treasure passed to `Economy.pay` (5 on L1 = up to 25; 8 on L2 = up to 40) |
| `THIEF_SPAWN_INTERVAL` | `140` | Ticks (7 s) between dedicated Evictor spawns in Room 2 |
| `MAX_THIEVES_BASE` | `1` | Base simultaneous Evictors in Room 2 (+1 per extra party member) |

## What is tested

- `FindersKeepersGameTests.levelChecksPass`: verifies `LevelChecks.run(FindersKeepers.build())` and `LevelChecks.unguarded(FindersKeepers.build())` both return empty.
- `FindersKeepersGameTests.evictorAndGoldenPickupReturn`: verifies real `EvictorEntity.steal`, `GoldenThings.put` pickup delay `0`, `ItemEntityPickupEvent.Pre` cancellation (`TriState.FALSE`), and teleport-return to plinth when dropped.
- `FindersKeepersGameTests.mutualExclusionShelfTipping`: verifies tipping west shuts west and tipping east shuts east while lifting west back up so at most one hole is shut.
- `FindersKeepersGameTests.economyPayAndFactsPersistence`: verifies `Economy.pay` layer scaling (`25` on L1, `40` on L2) and `Facts` persistence of lost treasure indices across re-entry.
- Playground boards: `FindersKeepersStation` (`District.PLOTS`, slot 36: **From door** and **Room 2: Shelves**) and `GoldenThingsStation` (slot 28).

## What is open

- Remaining rooms of the full 6-room branch: Room 3 (*The Cloakroom* breather), Room 4 (*The Turntable* rotating plinth + 4 holes), Room 5 (*The Scales* gather/supplies), Room 6 (*The Vault* + boss *The Magpie* on stand-in).
- Tuning `THIEF_SPAWN_INTERVAL` and `BASE_TOKENS_PER_SAVED` after james playtests Rooms 1 & 2.

## For the detail pass

- Replace the stand-in lever beside each tippable shelf with a physical pushable/hittable shelf prop or Sable hinged body if physics tipping feels better in playtesting.
- Add more lost-property office clutter (tagged crates, coat hooks, misplaced items with Claude's notes) outside the fight lanes once the layout is locked.
- Replace the temporary wool room at `z = 102` with Rooms 3–6 and The Magpie's vault.
