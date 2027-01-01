# The invite lobby

Main menu > Host Multiplayer takes you to the hub's port, where your party stands in a row on the quay in front of a fixed camera, with the jetty, the sea and the Context Window behind them ([HUB.md](HUB.md) §2e).
The host sends friends an invite code, everybody picks their starting items, and each walks into the hub when they like, the host first.
There is no server of ours in it: the host's own game is the server, and [e4all](https://modrinth.com/mod/e4all)
connects the friends to it, directly where their networks allow. In a party you can talk: [VOICE.md](VOICE.md).

## 1. How it plays

1. **Host:** Host Multiplayer on the main menu. You stand at the hub's way in and e4all starts by itself.
2. **The invite code copies itself** the moment there is one (asked by james, 2026-12-29). It is short, such as `ABCD-EFGH`. It stands on the plate of the place the next friend will take,
   and a click on that plate copies it again ([HUD_AND_UI.md](HUD_AND_UI.md) §2h). Outside the lobby the chat and the line over the hotbar say the same, from the pause menu's *Invite friends*
   or from the postmaster, whose office is a few steps along the quay ([HUB_PEOPLE.md](HUB_PEOPLE.md) §4).
3. **Friends:** Join a friend on the main menu ([HUD_AND_UI.md](HUD_AND_UI.md) §6). A code in their clipboard is already filled in; otherwise they paste it.
   The screen says what the connection is doing, and they appear in the row.
4. **Seats.** Four play; everybody else watches ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)), and gets this same screen without a place in the row.
   **With more than four in the game,** a strip across the top says who plays and who watches (james, 2026-12-31: only then). Anybody gives up their own seat or takes a free one,
   and the host clicks a name to move it. With four or fewer there is no strip, and whoever just wants to watch says so at the gate. A watcher always has **Take a seat**.
5. Everyone picks one of three kits. It shows in their hand and on their plate. How hard the run gets is asked at the gate, not here ([HUB.md](HUB.md) §8a).
6. **The host presses Play when they like.** Until then the friends' button reads "Waiting for host". After that each friend
   presses **Play** for themselves, and nobody waits for anybody (**Decided**, james, 2026-12-28). Being ready is asked at the gate, before a run.
7. **Play changes nothing but the view:** you face the hub already, so the camera comes half a circle round you, from the sea to the island, and over your shoulder into your own view ([CAMERA.md](CAMERA.md) §4), and you walk off.
   No loading, nobody is moved, and those who still pick stay where they stand.
8. **Whoever joins later** gets the same screen and can press Play at once. While a run is on the button reads **Watch the run**:
   they watch it, and play the next one with what they picked ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)).
9. **Straight into the hub, without the screen,** go those who lost the connection to a run and are taken back to it, and nobody else.
10. **If the host starts a run while somebody is still picking,** they are waited for like everybody else, and come along when the gate opens.

Decisions:

- **A real place in the hub, not a stage of its own** (**Decided**, user, 2026-12-26), so that the invite runs straight into the game.
- **Up to four players**, because the levels are. Eight people in all, which is Minecraft's own limit for an opened world, and enough for four against four
  (**Decided**, james, 2026-12-31).
- **Nobody walks around in the hub before the host does** (**Decided**, james, 2026-12-28).
- **The row has four places, and you keep yours** (**Claude's call**, 2026-12-30). A party fills them from the middle: the host left of the middle, the first friend right of it, then the two outside.
  Nobody is moved when somebody comes or goes, and the empty places are where the screen shows that friends can come. It replaces a row that was centred again every time.
- **Whoever plays alone, in a game closed to others, stands in the middle.** If they open it from the pause menu while they pick, they step to their place.
- **The camera looks out to sea, and the party faces the hub** (**Claude's call**, 2026-12-30). Before, it looked inland at the square, with the port behind it and out of the picture.
- **Chat stays usable** (Enter, or slash for a command: [HUD_AND_UI.md](HUD_AND_UI.md) §6d), and Escape opens the pause menu.
- **Singleplayer goes through the same screen** (**Decided**, james, 2026-12-27): you pick your starting items and press Play, but nothing opens to others and no code shows (`Home.Door.SOLO`).
- **Someone who came in by Singleplayer** can still invite: the pause menu has **Invite friends**.

### 1a. Everyone needs the same build

**Without the mod, or with another build of it, nobody gets in** (james, 2026-12-28: "stop people without the mod from joining the server"; the same build: **Claude's call**, because two builds can differ in what they send without noticing).
They are turned away before they reach the hub, with a screen that says what to do:

- **Without the mod:** that this is a Kill Claude game, and to ask the host for their pack, with its version.
- **With another build:** both versions, theirs and the host's.

The version is the one in `Build.NAME`, such as `0.1.0-39f3f902`: number and commit, with `-edited` if it was built from changed files. **So the host has to play from the same build as the pack they sent.**
In code: `join/SameBuild`, and `SameBuildMixin` for players without NeoForge, whom it would otherwise turn away with its own text.

### 1b. The playground

**Decided** (james, 2026-12-28): several can be in one playground. The host presses **Invite friends** in the pause menu, and friends join as they do for the game. There is no row and no Play button:
they land on the plaza. What is shared there is in [dev/PLAYGROUND.md](dev/PLAYGROUND.md), "Several players". A fifth can come too, and only watches runs.

### Losing the connection in the middle of a run

The friend joins again with the same address and lands in the hub. A second later the run takes them back to the party with
their items, Tokens, heart containers, moves and tools. Tokens the party was paid in the meantime are theirs too.

- **They come back beside whoever is standing**, whatever branch that is in, also on the ride down to the finale.
- **Someone who left mid-fight watches the rest as a ghost** and stands up when it is won, so leaving is no way out.
  *Claude's call.*
- **If only ghosts are left, the run waits 45 seconds** for someone who dropped out alive, and puts them straight back in
  the fight. Then it is over.
- **What they carried of the party's** (a wool) counts as the party's. Nobody has to wait for them at a gate.
- Quitting to the menu looks the same as a dropped connection. When the **host** leaves, the run ends for all.

In code: `run.RunPack` is what a player has, `Run.dropped` and `Run.comeBack` are the way out and back.

## 2. e4all: what we depend on

**Decided** (james, 2026-12-30): e4all in place of e4mc, of which it is a fork. It connects players directly, peer to peer, where e4mc sent everything through its author's relay, and
it can carry Simple Voice Chat.

| | |
|---|---|
| License | LGPL 3.0 or later: we require it and the pack downloads it. It is not inside our jar |
| Version | 3.0.0-beta.3, pinned exactly in `gradle.properties`. **A beta that changes fast** |
| Needed on | Everyone. A friend joins through e4all's own connection, not through an address Minecraft could open |
| Invite codes | A short one (`ABCD-EFGH`) from e4all's invite service, which e4all makes only when asked (we ask), and a long one (`v1_...`) that needs no service at all. We show the short one and fall back to the long one after six seconds |
| Route | Direct between the players. e4all 3 has no relay and no setting for one: where their networks allow no direct route, the two can't play together (below) |
| Voice | Only over a direct route ([VOICE.md](VOICE.md)) |
| Downloads | None: its network library for Windows, macOS and Linux is in its jar |

**The risks.** It is a beta by one author, without an API: we read its session and its chat lines and drive its join screen (§3), so any update can break invites.
If its invite service is down, hosts get the long code, which is long to paste but works. If two networks allow no direct route, those two can't play together.

**When no direct route is found** (first seen 2026-12-31: both tries timed out after 15 seconds). "Relays are disabled" in the log is how e4all is built, not something we or its config set.
In order: try again; let the other one host; both turn off any VPN; allow Java through the host's firewall. A VPN that puts both on one network (Tailscale and the like) with the long code
should also get round it (untried). A relay would mean another mod or our own build of e4all: **Open**, ask james first.

**Two faults of a failed join, and what we do** (e4all 3.0.0-beta.3, the newest on 2026-12-31). Check both whenever `e4all_version` changes:

- Its second try put Minecraft's `Connection` into a second channel, which Netty refuses, so it failed at once. `mixin/ConnectionRetryMixin` allows it; the game test `joinConnectionCanBeTriedAgain` checks it.
- The failure it then handed Minecraft had a cause without a message, which crashed the connecting thread: "Connecting to the server" stayed for good. `mixin/client/ConnectFailMixin` shows e4all's own message, and a screen with a way back for anything else that gets out of that thread.

Other limits: the code changes every time; friends need a real Minecraft account (e4all can let others in with its "offline mode", which we leave off); when the host quits,
the game ends for all.

## 3. How it is built

| Class | Job |
|---|---|
| `lobby.Lobby` | Server: the row, starting items, letting each go. Registers behind `Home.Door.LOBBY`, `SOLO` and `LATE`; the hub itself comes from `Hub.enter` |
| `lobby.LobbyStage` | The four places in the row, the order they fill in, and the camera: where it stands and how far down it looks in a window of a given height |
| `lobby.client.LobbyClient` | The camera while you pick, holding your own player in place, and hiding the HUD. The way into the player's eyes is `camera.client.EntranceFilm` |
| `lobby.client.LobbyScreen` | The plates, the invite on the next empty one, the dock with kits and Play ([HUD_AND_UI.md](HUD_AND_UI.md) §2h) |
| `world.hub.opening.client.MessageScreen` | Claude's message, which a new player gets over the lobby's camera before the cards ([STORY.md](STORY.md) §2c). `LobbyClient` asks `OpeningClient.before` each time it would open the class screen |
| `lobby.client.InviteLink` | The only class that knows e4all: hosting, and `InviteLink.Joining` for the friend's side |

- **e4all has no API.** It starts whenever a world opens to LAN, so `InviteLink` does that, asks its session to make a short code (by default e4all waits for a click on a chat line), then reads it every tick.
  The long code is only in its chat message, as what a click would copy, so `ChatComponentMixin` lets us read that; we match its translation keys, never its English text.
- **Its chat lines that our screens say already are not shown** (that the world is hosted, the code, its welcome). Every other line of its stays: it may be the reason something fails.
- **Joining** goes through its join screen, which we never show: `InviteLink.Joining` makes one, puts the code in, presses its button and reads its status line, all by reflection,
  and `JoinFriendScreen` shows that line. If the screen has changed and that fails, theirs is shown as it is, so a friend still gets in.
- **Re-test invites whenever `e4all_version` changes:** host, copy, join from a second machine, lose the connection, join again.
- **An error after the code** is left alone: it concerns one friend's route or the voices, and the world is still open.
  No code within 20 seconds shows as "No invite code yet" with **Try again**.
- **The camera is a client-only entity.** While the game looks through it, vanilla ignores movement keys.
  The server also puts anyone who moves back in place.
- **The game holds its own player on their place too** (`LobbyClient.tick`). While it looks through another camera it does not tell the server where its player is, so if they fall on their own screen,
  through a chunk that has not arrived yet, the server never learns of it and never puts them back: the row then showed everybody but you.
- **Sets** go through `run.kits.Loadouts`, shared with the hub and the start of a run.
- **Dedicated servers** don't need e4all. Leave it off them: it would put the server on the internet by itself.
  Our Gradle server runs leave it out.

## 4. Not done

- **Nobody has been invited through e4all yet.** A host gets both kinds of code (checked on james's PC, 2026-12-30). The robots join over this machine, and the cloud can't reach another player: sending a code and joining by it are untried.
  **This is the first thing to try in 0.2.3**, with a friend on another network.
- The failure screen was seen in a client that joined its own closed game (2026-12-31). e4all made no second try there, so that has not run against a real join.
- No kick button. The host has Minecraft's `/ban` and `/whitelist`.

## 5. Testing

Two robot clients go through the menus and the lobby together and check it. Start the host, then the guest:

```bash
./gradlew runLobbyHost
./gradlew runLobbyGuest                      # joins over this machine
./gradlew runLobbyLate                       # a third, once the two are in the run: it picks, and watches
./gradlew runLobbyGuest -Paddress=<code>     # joins through e4all, with the code the host shows
```

Where nothing can be reached, `-Dkillclaude.dev.inviteLink=<anything>` (dev builds only; in `JAVA_TOOL_OPTIONS` for a Gradle run) makes the host act as if that code had arrived, to look at its plate.

**Pictures of the screen, for looking at:** `scripts/cloud-client.sh runMenuSelfTest -Ponly=lobby` hosts a game and photographs the party's screen with a party of one to four and the invite in each state
(getting a code, the code, just copied, failed, closed, a guest's view), at six window sizes; `-Psizes=854x480@0,1920x1080@3` picks others, and `KC_SCREEN` has to be as large as the largest. The friends and the invite are made up on that client
(`LobbyClient.pretend`), so it checks nothing. Pictures: `build/selftest/menu/screenshots/lobby_<size>_<state>.png`. The ordinary `runMenuSelfTest` also photographs the camera's way round after Play, as `entrance_1` to `_4`.

The host also shows its body's moves, and the guest checks that they arrive ([MOTION.md](MOTION.md)). Each logs `Lobby self-test: PASS`. Screenshots are in `build/lobbytest/<host|guest>/screenshots`. These runs
skip Mojang's login check so that they work without accounts; a released build cannot.

Two clients through whole runs (shops, chests, ghosts, worn items, the finale), with one of them losing the connection:

```bash
./gradlew runRunSelfTest -Pguest          # -Pruns, -Pseed as usual; -Pguest=drops: only the lost connections, =last: only runs that hang on one player
./gradlew runRunGuest                     # once the first logs "open to the guest"
```

The same two commands with `-Pguest=watch` on the first: the guest watches a run, loses the connection, leaves, comes back, comes late, and drops out while the levels are being built.

Two clients in one playground (inviting, a shared switch, a run together and back, watching and leaving):

```bash
./gradlew runPlaygroundHost
./gradlew runPlaygroundGuest             # in any order; each logs [partytest] PASS
```

**When a friend can't join,** set `debugLogging = true` in `config/e4all/e4all.toml` on both computers, try once, and take `logs/latest.log` from both. The host's says which addresses the code held and whether the friend's packets arrived.

A cloud session cannot reach e4all's invite service or another player, so invites themselves are not tested there. `-PnoVoice` on any client run leaves Simple Voice Chat out.
