# Diorama (minimap and big map)

**Adopted 2026-12-27** as a client dependency, for the minimap ([../HUD_AND_UI.md](../HUD_AND_UI.md) §3). The user's pick.

- <https://github.com/SunkenInTime/diorama>, on Modrinth as `diorama-map`. We use 0.16.0 for NeoForge 1.21.1.
- **License: MIT**, (c) 2026 Dara Adedeji, one license for the whole repository, pictures included. We may use, change and ship it as long as its
  copyright and license text come with it. We don't bundle it: players install it, like our other dependencies, and its own jar carries the text
  (`LICENSE_diorama`). **If we ever bundle or fork it, that file has to come along.**

## How we use it

It has an addon API, but not for what we need most (choosing the cave view, nothing saved, none of its keys but one). So we set its settings at startup and mix
into five places (`mixin/client/map`):

| Where | What for |
|---|---|
| `MapSession.updateUnderground` | The level says whether the map looks inside |
| `WorldKey.current` | No world name, so nothing is written to disk and every run starts blank |
| `ServerRules.mapOff` | No map and no work outside our dimensions |
| `DioramaClient.<clinit>` | Of its keys only "open map" reaches the Controls screen, and `Minimap` answers it with our own screen |
| `MinimapHud.effectIconsStarting` | We move the effect icons ourselves |

The big map is a screen of ours that draws with its `MapViewport`, cut to the level.

Those are internals, so **the version is pinned**. On a bump: look at the map in The Terraces and in a branch, and at the Controls screen.

## Measured (cloud, 4 cores, no graphics card)

| | |
|---|---|
| Drawing it, render thread | From the sky 0.2 to 0.6 ms a frame, single frames up to 25 ms while new ground arrives. Inside 1 to 4 ms a frame, up to 14 ms, because the fog is worked out again as you see more |
| Drawing new ground | One thread of its own, busy for as long as there is something new |

It can draw ground on the graphics card instead, and turns that off by itself where the card is too slow, as it did here. Not measured on a real one.
