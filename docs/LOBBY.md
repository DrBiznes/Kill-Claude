# The invite lobby

Main menu > Host Multiplayer takes you to the hub, where your party stands in a row at the way in, in front of a fixed camera.
The host sends friends an invite link, everybody picks their starting items, and each walks into the hub when they like, the host first.
There is no server of ours in it: the host's own game is the server, and [e4mc](https://modrinth.com/mod/e4mc)
gives it an address the internet can reach.

## 1. How it plays

1. **Host:** Host Multiplayer on the main menu. You stand at the hub's way in and e4mc starts by itself.
2. **The invite link copies itself** the moment e4mc gives one (asked by james, 2026-12-29), and a card top right says so: *Invite link copied!*, the link,
   what to do with it, and **Copy link again**. The card stays while the host waits alone; once a friend is in the row it is one line with **Copy link**.
   Outside the lobby (pause menu > Invite friends, the playground) the chat and the line over the hotbar say the same.
3. **Friends:** Join a friend on the main menu ([HUD_AND_UI.md](HUD_AND_UI.md) §6). A link in their clipboard is already filled in; otherwise they paste it. They appear in the row.
4. Everyone picks one of three starting items. It shows in their hand and on their card. How hard the run gets is asked at the gate, not here ([HUB.md](HUB.md) §8a).
5. **The host presses Play when they like.** Until then the friends' button reads "Waiting for host". After that each friend
   presses **Play** for themselves, and nobody waits for anybody (**Decided**, james, 2026-12-28). Being ready is asked at the gate, before a run.
6. **Play changes nothing but the view:** you turn round to the hub, the camera comes over your shoulder into your own eyes ([CAMERA.md](CAMERA.md) §4), and you walk off.
   No loading, nobody is moved. Those who still pick move together in the row.
7. **Whoever joins later** gets the same screen and can press Play at once. While a run is on the button reads **Watch the run**:
   they watch it, and play the next one with what they picked ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)).
8. **Straight into the hub, without the screen,** go those who lost the connection to a run and are taken back to it, and whoever only watches.
9. **If the host starts a run while somebody is still picking,** they are waited for like everybody else, and come along when the gate opens.

Decisions:

- **A real place in the hub, not a stage of its own** (**Decided**, user, 2026-12-26), so that the invite runs straight into the game.
- **Up to four players**, because the levels are. A fifth can come in and watch.
- **Nobody walks around in the hub before the host does** (**Decided**, james, 2026-12-28).
- **The row is always centred,** so a host waiting alone is in the middle of the shot.
- **Chat stays usable** (Enter, or slash for a command: [HUD_AND_UI.md](HUD_AND_UI.md) §6d), and Escape opens the pause menu.
- **Singleplayer goes through the same screen** (**Decided**, james, 2026-12-27): you pick your starting items and press Play, but nothing opens to others and no address shows (`Home.Door.SOLO`).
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

## 2. e4mc: what we depend on

| | |
|---|---|
| License | MIT: we may require it, or ship it inside our jar |
| Version | 6.2.3, pinned in `gradle.properties`. NeoForge builds cover 1.20.2 and up |
| Needed on | The host. We require it on every client, which also lets e4mc connect two players directly |
| Relay | Run by e4mc's author. We found no published terms or uptime promise |
| Downloads | The first time someone hosts, e4mc fetches its network library from `natives.e4mc.link` |

**The risk is the relay.** If it is down, nobody can be invited until it is back; playing alone and
hosting on a home network still work. The [relay is open source](https://github.com/vgskye/e4mc-quiclime),
and e4mc's config (`config/e4mc/e4mc.toml`: `useBroker`, `relayHost`) can point at another one, so running
our own is the way out if we ever need it.

Other limits: the address changes every time; friends need a real Minecraft account; when the host quits,
the game ends for all.

## 3. How it is built

| Class | Job |
|---|---|
| `lobby.Lobby` | Server: the row, starting items, letting each go. Registers behind `Home.Door.LOBBY`, `SOLO` and `LATE`; the hub itself comes from `Hub.enter` |
| `lobby.LobbyStage` | The places in the row and the camera's, at the hub's way in |
| `lobby.client.LobbyClient` | The camera while you pick, and hiding the HUD. The way into the player's eyes is `camera.client.EntranceFilm` |
| `lobby.client.LobbyScreen` | Cards, item buttons, Play, the address ([HUD_AND_UI.md](HUD_AND_UI.md) §2h) |
| `world.hub.opening.client.MessageScreen` | Claude's message, which a new player gets over the lobby's camera before the cards ([STORY.md](STORY.md) §2c). `LobbyClient` asks `OpeningClient.before` each time it would open the class screen |
| `lobby.client.InviteLink` | The only class that knows e4mc |

- **e4mc has no API.** It starts whenever a world opens to LAN, so `InviteLink` does that. It reports only
  in chat, so `ChatComponentMixin` lets us read the message; we match its translation keys, never its English
  text. Re-test invites whenever `e4mc_version` changes.
- **An error after the address** is left alone: it concerns the direct route between players, and the relay
  still works. A relay that hangs up shows as "No invite link yet" with **Try again**.
- **The camera is a client-only entity.** While the game looks through it, vanilla ignores movement keys.
  The server also puts anyone who moves back in place.
- **Sets** go through `run.kits.Loadouts`, shared with the hub and the start of a run.
- **Dedicated servers** don't need e4mc. Leave it off them: it would put the server on the internet by itself.
  Our Gradle server runs leave it out.

## 4. Not done

- **Nobody has used the public relay yet**, and no two people have played together: only robots.
- No kick button. e4mc gives the host `/ban` and `/whitelist`.

## 5. Testing

Two robot clients go through the menus and the lobby together and check it. Start the host, then the guest:

```bash
./gradlew runLobbyHost
./gradlew runLobbyGuest                      # joins over this machine
./gradlew runLobbyLate                       # a third, once the two are in the run: it picks, and watches
./gradlew runLobbyGuest -Paddress=<address>  # joins through e4mc, with the address the host shows
```

Where no relay can be reached, `-Dkillclaude.dev.inviteLink=<anything>` (dev builds only; in `JAVA_TOOL_OPTIONS` for a Gradle run) makes the host act as if that link had arrived, to look at its card.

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

A cloud session cannot reach e4mc's relays. There, build the relay from its source, run it on `localhost`,
and set `useBroker = false` and `relayHost = "localhost"` in the host's `e4mc.toml`. Tested that way on
2026-12-27: a guest joined by the address and both robots passed.
