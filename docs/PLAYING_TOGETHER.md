# Playing together

How a party stays one party: entering, staying together, dying, dropping out. For everyone who designs a branch, a boss or a main area. **Decided** means james said so on 2026-12-27; the times and what is marked **Claude's call** may change after a playtest with two people.

**Status:** in the game, on `claude/project-thread-tt3obl`. Two robots went through it; no two people have. **Not built yet:** saving, and what is marked so below.

## The rules

**The party is all in the main area or all in one branch** (**Decided**). The Drop Tower and the Greenhouse count as branches, though they stand on the map.

| Where | What happens |
|---|---|
| Main area | Split up as much as you like |
| A branch's door, in or out | The **host** standing in it starts a countdown everyone sees. At zero the whole party goes |
| A fight in a locked room, a boss | Pulls everyone in, with the same countdown |
| The finale | The bell, then the same countdown |
| Alone | No countdown and no waiting |

**The countdown** (the host leads: **Decided**. The times: **Claude's call**)

| | Someone is missing | Everyone is there |
|---|---|---|
| Door, finale | 10 seconds | 3 seconds |
| Locked fight | 5 seconds | At once |

- **The host stepping away calls it off.** Nobody else can start or stop it.
- **It is obvious:** a big number for everyone, wherever they are, with where it leads and who started it.
- **Somebody idle for a minute** is not waited for, and comes along. If the host is idle or a ghost, whoever stands there first leads.

**Dead** (**Decided**)

- You are a ghost until the branch's **boss fight** starts, or the branch is **cleared**. Not after each room: branches take about five minutes.
- If you went down in the main area, you come back five seconds after the last fight there (**Claude's call**: there is no boss to wait for). Leaving a branch unfinished doesn't bring back those who went down in it.
- In the finale nobody comes back until it is won.
- One exception: the Sprout stands up one ghost for each branch, never in the finale ([SUBAGENTS](SUBAGENTS.md) §2).
- Everyone dead: the run is over and its save is deleted.
- Alone, the first death is forgiven (Second Draft), as before.

**Disconnected**

- Nobody waits for you, and your things are kept.
- You come back at once, or as a ghost until the fight is over if one is going.
- **Dropping out never beats dying** (**Claude's call**): who was a ghost comes back as a ghost, and who dropped out of a fight with less than a third of their health counts as dead, as long as somebody else still stands.
- If the last one alive drops out, the run waits 45 seconds for them. Then the party goes back to the last save, which is before the branch, the same as when the host quits. That was a lost connection and no defeat.

**Watching** (james, 2026-12-28: "maybe a spectator mode if you join mid run", "a spectator mode you can turn on in the hub"; the rest is **Claude's call**)

- **Who joins while a run is going watches it.** At the end they are in the hub with everybody else and play the next one. Who was in the run and lost the connection comes back as a player.
- **Who only wants to watch** says so in Claude's start menu at the gate (**Spectate**, and **Play instead** to come back; there with four or fewer in the game) or clicks the bench beside the gate, and clicks it again to play. The run doesn't wait for them in the gate, and they come along when it starts.
- **You fly freely near the party,** at most 48 blocks from the player you follow, and go wherever they go. Click a player to see through their eyes, and sneak to let go. The pause menu has **Back to the hub**; you can go back in by joining again.
- **Watchers count for nothing:** no difficulty, loot, doors, votes or locked fights, and a run whose players are all dead is over.
- **A fifth player watches,** because the levels hold four. With more than four in the game, the party's screen swaps who plays and who watches ([LOBBY.md](LOBBY.md) §1).
- What you had in the hub is kept, as for a player in a run.

**Saving** (**Decided**): the main area saves as you go. Quitting in a branch, a shrine fight or the finale goes back to just before it. That someone can quit a losing fight and do the branch again is allowed.
You come back through the hub's gate, everyone together, or with Continue on the main menu. Claude's start screen offers *Go on* and *Start over*, and only whoever hosts can choose ([HUB.md](HUB.md) §8a).

## What it means for a branch

1. **One door in, one way out,** each with room for four people to stand. Also for a building on the map.
2. **A place to gather before the boss,** where nothing hurts you, and a boss room that holds four.
3. **Everything can be done by one player,** and by three with a ghost. No puzzle needs two people.
4. **Nobody can be shut out.** Every platform and lift comes back, and there is a way on for somebody who was behind when a door shut.
5. **Falling where a teammate got across** puts you on their side after a few tries (**Claude's call**, not built). So mark where each crossing ends.
6. **Being pulled into a fight** lands you at the room's entrance and never on a trap, a platform or an enemy. Name that spot.
7. **About five minutes** for the whole branch, because a ghost waits until the boss.
8. **Nothing in it is saved half done.** Only the finished branch is a fact ([dev/SAVING.md](dev/SAVING.md)).

## In code

| | |
|---|---|
| `run/together/Gather` | The countdown itself: who leads, how long. Knows no world. Tests: `TogetherGameTests` |
| `run/together/Countdowns` | All of a run's countdowns, who is idle, and what players see |
| A locked room or a boss | Nothing to do: `LiveSite` gathers for every `Fight` with `locks` or a `Boss` |
| A branch behind a lift | A `Portal` with `party` set |
| A branch that stands on the map | `site.buildings.put(id, new Site.Building(id, inside, door))`, a door `gate_<id>` and the arrivals `in_<id>` and `gate_<id>`. `inside` is everywhere the branch leads, also outside its walls. `gate_<id>` must not lie in it. The door stays shut until the wool is taken. Leaning on the shut door counts as standing at it, from either side: from outside it takes the party in, from inside it takes the party out again with the branch as they left it, and they can start another (**Decided**, james, 2026-12-29). Not during a fight in there. Whoever falls out goes back in by standing at the door. `LevelChecks` makes sure neither arrival stands where the door would take them straight back |
| Watching | `watch/Watchers`. `chose(uuid)`: only wants to watch. `isWatching(player)`: is watching the run now. `playing(players)`: everyone who plays. Count a run's players with `Run.party`, never with the players in the level. What everybody should read or hear goes to `Run.audience` |
| The dead | `Run.reviveAll` at a boss and at the wool, `Run.quiet` in the main area |
