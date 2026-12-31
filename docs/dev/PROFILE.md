# What a player keeps between runs: the profile

For whoever adds something that outlives a run: unlocked music, subagents, unlocks, achievements, the bestiary, records. The code is `meta`. Why it is one profile, and not one store for each feature: [TECH_ARCHITECTURE](../TECH_ARCHITECTURE.md) §8b.

**Status:** built. Its parts are worlds, finished branches, unlocked items ([UNLOCKS.md](../UNLOCKS.md)), Subagents ([SUBAGENTS.md](../SUBAGENTS.md)), the ranch ([RANCH](../RANCH.md) §12: `ranch_built` with timber and levels, `ranch_pantry` with food, garden, dishes and what the last six runs did to them (§12b), cloth in `subagent_gear`, the first visit in `ranch_lesson`), which miniature worlds in the hub have been uncovered (HUB §4a), and the enemies met and the log of runs for the museum and the lighthouse ([HUB](../HUB.md) §4c). Real runs count.
**Status:** built. Its parts are worlds, finished branches, unlocked items ([UNLOCKS.md](../UNLOCKS.md)), Subagents ([SUBAGENTS.md](../SUBAGENTS.md)), the ranch ([RANCH](../RANCH.md) §12: `ranch_built` with timber and levels, `ranch_pantry`, cloth, clothes and dyes in `subagent_gear`, the first visit in `ranch_lesson`), which miniature worlds in the hub have been uncovered (HUB §4a), and the enemies met and the log of runs for the museum and the lighthouse ([HUB](../HUB.md) §4c). Real runs count.

## Add your part

One constant. There is no list to add it to and nothing to register.

```java
public static final ProfilePart<Tracks> PART = new ProfilePart<>("tracks", 1, Tracks.CODEC, Tracks.NONE);
```

| You want to | Call |
|---|---|
| Read it on the server | `Profiles.get(player, Tracks.PART)` |
| Change it on the server | `Profiles.change(player, Tracks.PART, tracks -> tracks.with("sweden"))` |
| Read it on the player's own screen, also in the main menu | `MyProfile.get(Tracks.PART)` |
| Know whether it has arrived, a moment after somebody joins | `Profiles.ready(player)` |

`meta/Worlds` is the example to copy.

**Rules**

1. **The value is immutable** and has an `equals`: a record.
2. **The data comes from somebody else's computer.** Your record's constructor puts numbers back into their range and drops ids that make no sense (`ProfilePart.isId`). Don't throw there: a part that can't be read is locked, not repaired.
3. **Keep ids you don't know,** if they look like ids. They may be from a newer build.
4. **The change is a function of the old value and nothing else.** It can run later (the profile is still on its way, or the player is away) and again (the connection was lost). So add to what you are given (`n -> n + 1`) instead of setting a number you worked out earlier, and take the time or a random number before you call.
5. **Only what a run was not balanced on.** Never raw power (GAME_DESIGN). The exceptions, by james: the Subagents that fight ([SUBAGENTS](../SUBAGENTS.md) §2) and the ranch's small boosts ([RANCH](../RANCH.md) §6).
6. **At most 24 KiB for a part.** A change that would go over is refused, with an error in the log.
7. **Raise the version when the shape changes,** and give the part an `Upgrade`. The id never changes.
8. **What differs between players is drawn on each one's own screen,** with `MyProfile`. The hub is one place with up to four players in it.

## How it works

- **The file** is `killclaude/players/<account>.dat` in the game's own folder, beside `config`, `mods` and `saves` (`world/GameFolder`; **Decided**, james, 2026-12-30: "all save data should stay within the instance if you delete the instance your saves are reset"). So it outlives worlds and updates, and a new instance in a launcher starts with nothing. The dev client's is `run/killclaude`. Until 0.2.3 it was `.kill-claude` in the user's own folder; nothing reads that any more, and nothing was carried over. It is written whole and then takes the old one's place; the one before stays beside it as `.old`. A damaged file is put aside as `.broken` and the one before counts.
- **On joining,** the player's game sends every part to the host. The host decides all changes, and each goes back at once.
- **A lost connection loses nothing.** Every change has a number. The host remembers it until the player's game says it has it, and makes it again when they are back. The number is stored with the part, so none is made twice. What is still owed is forgotten when the host closes the game.
- **An older build** neither reads nor writes a part or a file from a newer one. What is earned then counts for that visit only.
- **What is paid in a run** needs a note in the same part (`ranch/Receipt`: the run and what it paid for). Nothing is saved inside a branch, so a wool can be taken, the game quit, and the wool taken again.
- **Data of something that went** may be folded in on reading, without a new version: the errands' parcels in `subagents` became clothes (`Herd`). A 0.2.4 build can't read `ranch_lesson` once a later step is set, and shows the first visit again.
- **More said about an old thing without a new version:** how well a piece of clothing is sewn stands beside it in the same list (`flower_crown`, `flower_crown_fine`), because a build keeps ids it doesn't know. Dyes are a new field with a default. The build before reads both, but writes the part back without the dyes: only colours are lost by going back.
- **What has left the game** stays in the file under its id and is shown nowhere: no table, no bay, no trophy. The Cache, its branches and its bosses are the first (0.2.2). The lighthouse's log still names such a world, from the lang key `killclaude.map.<id>`, which stays. `aWorldThatLeftTheGameIsKept` checks that such a profile loads. A saved run needs nothing: it is dropped with its build ([SAVING](SAVING.md)).
- **What the host checks:** the number and size of parts, ids, how deep the data nests. The numbers inside are the part's own job (rule 2).
- **What nobody checks:** whether a player has earned what their file says. It is their own game and there is nobody to beat.
- **In the playground everything is a copy** and gone on leaving. Only there `Profiles.clearCopy` works.
- **One game at a time for each account.** Two open at once overwrite each other's last changes.

## Worlds

For each map id: visits, times beaten, seconds played, when last played, and the last run's id. `Worlds.visit`, `played` and `beaten` change them, for a player's id, so also for somebody who has dropped out.

- **Time played** counts each second a player is connected and in the run. A run that is left and continued counts each second once. A branch played again after quitting counts again, because it was played.
- **A visit** is a new run. Going on with a saved one is none.
- **Beaten** goes to everyone in the party at the win, and to those whose connection had dropped.

## Branches

The ids of the branches a player has ever finished, for the wool in the hub's workshop. `Branches.finish` adds one, and a second time changes nothing. The worktables ask on each player's own screen: `MyProfile.get(Branches.PART).has(id)`.

- **Finished** means that its wool was taken, for everyone in the party then and those whose connection had dropped. It stays finished when the run is lost.

## Real runs

`meta/RunWatch` looks at `RunManager.current()` once a second. It reads and never changes the run. Practice doesn't count (`run.counts()`). A run that was left ends as `LEFT`, which is neither won nor lost, and going on with it has the same `run.id()`.

- Time goes into the profile every ten seconds and at the end of a run. Closing the host's game in the middle loses up to ten seconds.
- The profile remembers only the last run in each world. Whoever plays another one there in between, at a friend's, gets a second visit when they go on with the first.

## Trying it

- **Playground:** the board YOUR PROGRESS in the street of new things. Alone: `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=progress`.
- **Two real games:** `scripts/cloud-client.sh runProfileHost` and `scripts/cloud-client.sh runProfileGuest`, side by side. The guest earns something at the host's, leaves, opens their own game and must still have it. Look for `[profiletest]` lines in both logs.
- **Real runs:** `runRunSelfTest -Psave` leaves a run five times, wins it, loses one and gives one up, and checks the profile each time. With `-Pguest` and `runRunGuest`, for both players.
- **Game tests:** `dev/ProfileGameTests`, about lost connections, damaged files, newer builds and nonsense from a guest.
