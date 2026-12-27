# Playtest stats: what a run leaves behind

For whoever balances something, and whoever adds something that gives or takes ammo, health, food or Tokens. The code is `stats`, its brief is [BRIEFS](BRIEFS.md) §19.
**Decided** (james, 2026-12-27): a finished run saves its stats "to see if we had too much ammo or health", to adjust spawn rates, what the live director is told, buffs and nerfs. The rest is **Claude's call**.

It measures and changes nothing. It shows; james and the owner of a number decide.

## Looking at it

| You want | Do |
|---|---|
| The report | `./gradlew playtestReport`, then open `build/playtest-report.html`. It doesn't start the game. Or the button "Report page" on the playground's PLAYTEST STATS board |
| Runs from another folder, such as a friend's or the playtest pack's | `-Pfrom=<folder>`, several with commas |
| Runs that nobody played for real | `-Pwith=playground,practice,robot,made_up`, or `-Pwith=all` |
| The last real run in the chat | "Last run" on the same board |
| To see it without playing | "Made-up run", then the "Report page" that counts made-up ones |

**Difficulty levels never mix:** with runs on more than one of them (`run.temperature()`), each has a part of the page of its own.

**Left out unless asked for:** runs started in the playground, practice (`run.counts()` is false), robots, made-up ones. The page says how many it left out.

**How the page judges** (first guesses, in `PlaytestReport.verdicts`), always by the median player:

| | Ran short | Too much |
|---|---|---|
| Bullets | short over 20% of the time with a gun | short under 5%, and plenty over 60% |
| Health | low over 20% of the time | low under 3%, and full over 70% |
| Food | hungry over 20% of the time | hungry under 2%, and 4 or more left at the end |
| Tokens | "all spent": under 5% left at the end | over 40% left at the end |

"Short" is `stats/Short`: 40% health, 8 food points, 32 rounds. The live director is meant to use the same. "Plenty" is where the Pacer stops dropping bullets (`Pacer.WELL_STOCKED`).
Under 5 runs, every line says that it is too few to go by.

## The files

`logs/runs/<date>-<map>-<run>.jsonl` in the game's folder, on the host's machine, so a party has one. A JSON object a line, only ever added to, written off the server thread. A crash loses half a minute at most, and the run
shows as "unfinished". A failed write is one line in the log. Nothing is sent anywhere. Players are P1 to P4: no names, ids or chat. The newest 1000 files stay.

| Line | When | Holds |
|---|---|---|
| `run` | It begins, goes on from a save (`again`), or comes to another layer | Run id, build (commit), kind, where it was started, difficulty level, layer with map, seed and branches |
| `director` | A second later | Who thinks for the live director. His own log is found by its time |
| `look` | Every 5 seconds | Place, health, food bar, bullets, Hotfix charges, food and Tokens of everybody, the difficulty and how hard enemies hit |
| `fight` | One is over | How long, how it ended, and for each player health and supplies before and after, damage, downs |
| `down`, `spared`, `up`, `arrived`, `dropped`, `wool_taken`, `wool_placed`, `mountain`, `finale` | It happens | Who, where, by what |
| `totals` | Every 30 seconds and at the end | All sums so far, by player, place and `stats/Measure`. The last one counts |
| `over`, `left` | It ends, or is put aside | How |

`t` is ticks since the run began, over all layers.

**With run saving** ([SAVING.md](SAVING.md)): the sums are the save part `stats`, so they go back together with the run. A `run` line with `again` says which tick it went back to; the reader drops what came after it and notes the
attempt as abandoned, with its place.

## Adding to it

| You add | You do |
|---|---|
| A way to heal | `Combat.api().heal(player, amount, "your_id")`, never `setHealth`. Without an id it counts as "other" |
| A way to get Tokens | Announce it (`RunEvent.Paid`, or `Got` with a price for spending), or `Tokens.add(player, amount, "your_id")`. What nobody told shows up as "other" |
| Loot | `Run.tellGot`, as before |
| A new supply | `stats/Supplies`, one place |
| Something that fills or uses the Hotfix | `Stats.chargesFound` and `Stats.chargesUsed`. Healing is counted in its charges, and a Patch is one |
| A weapon | Nothing, if its hits have the item's id as `sourceId` and it fires `ON_SHOT`, `ON_CAST` or `ON_SWING` |
| A cause of damage that is no enemy | A text `killclaude.stats.by.<id>` for the summary after a run |
| Another thing to count | A `Measure`, and a line in `StatsRecorder`. Never rename one: old files would lose it |

**What others read:** `RunStats.of(run).player(uuid)` has kills by kind and in the air, downs, and any sum. What a player keeps between runs is not here but in the profile ([PROFILE.md](PROFILE.md)).

## Known gaps

- What is left inside an opened level chest isn't counted as left lying.
- Natural healing while a regeneration effect runs counts as "regeneration".
- A boss that goes down without dying isn't in the kills. Its fight is.
- Bullets that come loaded in a new gun are in "held", not in "found".

## How it is tested

Three game tests (`stats/StatsGameTests`): the save part, going back, the report. The robot reads the file of every run it plays (`dev/StatsCheck`): its end, length, fights, breaks, and that every Token somebody has came from somewhere. It fires one shot, takes one hit, heals and eats once in each run, and checks what that counts as.
`runRunSelfTest -Psave` covers one that is left five times and won, one lost and one given up.
