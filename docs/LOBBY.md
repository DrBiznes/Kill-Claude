# The invite lobby

Main menu > Multiplayer opens the game's world with everyone standing in a row in front of a fixed camera.
The host sends friends an address, everybody picks a starting set, and the party leaves for the hub together.
There is no server of ours in it: the host's own game is the server, and [e4mc](https://modrinth.com/mod/e4mc)
gives it an address the internet can reach.

## 1. How it plays

1. **Host:** Multiplayer on the main menu. The lobby opens and starts e4mc by itself.
2. e4mc prints its address in chat, and the lobby adds what to do with it. The address is also at the top of
   the screen with a **Copy address** button.
3. **Friends:** Join a friend on the main menu, paste the address. They appear in the row.
4. Everyone picks one of the four starting sets. The weapon shows in their hand. Friends press **Ready up**.
5. The host's button reads "Waiting for 2" until all friends are ready, then **Go to the hub**. Alone, the
   host can go at once.
6. Whoever joins after that lands in the hub, with the set they used last or the Blade.

Decisions:

- **Up to four players**, because the levels are. A fifth is turned away at the door.
- **The host starts; there is no countdown.** A lone host who readied up would otherwise leave before
  their friends arrive.
- **The row is always centred,** so a host waiting alone is in the middle of the shot.
- **Chat stays usable** (T), and Escape opens the pause menu.
- **Someone who came in by Play** can still invite: the pause menu has **Invite friends** in the top right corner.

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
the game ends for all. Picking the run up again later is planned (GAME_DESIGN §2.4a).

## 3. How it is built

| Class | Job |
|---|---|
| `lobby.Lobby` | Server: the lineup, sets, ready, start. Registers behind `Home.Door.LOBBY` |
| `lobby.LobbyStage` | The set in `killclaude:lobby`, the places in the row, the camera's position |
| `lobby.client.LobbyClient` | The camera and hiding the HUD |
| `lobby.client.LobbyScreen` | Name cards, set buttons, Ready / Go, the address |
| `lobby.client.InviteLink` | The only class that knows e4mc |

- **e4mc has no API.** It starts whenever a world opens to LAN, so `InviteLink` does that. It reports only
  in chat, so `ChatComponentMixin` lets us read the message; we match its translation keys, never its English
  text. Re-test invites whenever `e4mc_version` changes.
- **An error after the address** is left alone: it concerns the direct route between players, and the relay
  still works. A relay that hangs up shows as "No address yet" with **Try again**.
- **The camera is a client-only entity.** While the game looks through it, vanilla ignores movement keys.
  The server also puts anyone who moves back in place.
- **Sets** go through `run.kits.Loadouts`, shared with the hub and the start of a run.
- **Dedicated servers** don't need e4mc. Leave it off them: it would put the server on the internet by itself.
  Our Gradle server runs leave it out.

## 4. Not done

- The hub isn't built yet, so the party lands in the playground for now, all on one spot.
- No kick button. e4mc gives the host `/ban` and `/whitelist`.

## 5. Testing

Two robot clients go through the menus and the lobby together and check it. Start the host, then the guest:

```bash
./gradlew runLobbyHost
./gradlew runLobbyGuest                      # joins over this machine
./gradlew runLobbyGuest -Paddress=<address>  # joins through e4mc, with the address the host shows
```

Each logs `Lobby self-test: PASS`. Screenshots are in `build/lobbytest/<host|guest>/screenshots`. These runs
skip Mojang's login check so that they work without accounts; a released build cannot.

A cloud session cannot reach e4mc's relays. There, build the relay from its source, run it on `localhost`,
and set `useBroker = false` and `relayHost = "localhost"` in the host's `e4mc.toml`. Tested that way on
2026-12-27: a guest joined by the address and both robots passed.
