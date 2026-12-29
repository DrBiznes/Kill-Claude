# Skies, horizons and weather

What is over each world, round it, and in the air. Code: `client/sky`. Looks only: nothing here changes how the game plays.

**The request** (james, 2026-12-28): *"what happened to the cool custom skyboxes and stuff like in the hub we have thouse clouds instead of the void and islands in the distance can we get that like fog instead thick
snow storm in the distance. We could even consider building a weather system."* What each world got is **Claude's call**, unless a line says otherwise.

## 1. Rules

- **Nobody ever sees that a world ends.** Something belongs behind it: clouds, a garden, a storm.
- **What is out there fits the world's one idea,** and nobody can go there.
- **Weather never decides a fight.** It hides no landmark you find your way by, and hurts nobody. Nothing falls under a roof.
- **Nothing hangs on Minecraft's own clouds.** Sodium draws clouds itself and never asks a mod. That is what happened to layer 1's sea of clouds: it was built, and nobody with Sodium ever saw it. Skies,
  horizons, storm walls and haze are drawn at NeoForge's render stages (`Skies`). Check changes with Sodium in `run/mods`, and take it out again: the game-test server does not start with it.

## 1a. Weather: one profile for each world

**The request** (james, 2026-12-29, after it rained on The Terraces): *"we dont need a dynamic weather system i just wanted weather profiles specific to layers"*, and *"we just override vanilla weather and make it
rain when in the desert occasionally or storm in the cold harbor occasionally on and off using the vanilla weather effects modified by particle rain mod."*

- **Each world has one fixed profile,** and a world without one is always clear. Nothing chooses weather during a run.
- **What falls is Minecraft's own weather, drawn by Particle Rain** (§7). A world only says how hard it comes down (`Scene.rain`, `Scene.thunder`), and its biome decides what that is: snow in Cold Storage's
  ice spikes, flying dust in The Sandbox's desert and The Frontier's badlands. We draw none of it ourselves any more.
- **The save's own weather never reaches a dimension of ours** (`CalmWeatherMixin`). Before, a rainy night in the overworld was handed on to the hub and to every run. To the server it is always clear there: no
  lightning, no snow that settles on a level.
- **Weather only makes things fall.** In our dimensions it doesn't dim the light or gray the sky and haze (`WeatherLightMixin`, `WeatherHazeMixin`): every world's light is set by hand.

| World | Profile |
|---|---|
| The Terraces | **Always clear.** Petals in the air |
| The Sandbox | Clear, and now and then a sandstorm (`Weather.SAND`) |
| The Frontier | Clear, and every few minutes a short thick dust storm (`Weather.DUST`). It waits while a fight, a race or a round is on |
| Cold Storage | It always snows. Now and then it blows up into a storm with thick snow (`Weather.SNOW`) |
| The Cache, The Fine Print, branches, the way home, the hub | Always clear |

When a storm comes follows from the world's clock, so a whole party has the same and nothing is sent. **Our own `assets/particlerain/particles.json` can change Particle Rain's rules** (it merges every pack's file): none is needed so far.

## 2. The Terraces

The sea of clouds, and out of it nine garden mountains with trees, falls and a house or two. A hot-air balloon goes round. Petals in the air. **Weather:** none, ever (james, 2026-12-29). The shower and its rainbow are gone.

## 3. The Sandbox

The garden the sandbox stands in, as big as it is for somebody ten centimetres tall: lawn, daisies, a white fence, the house with its back door open a crack, trees, a swing, sunflowers, a ball, a watering can, and a cat
asleep on the fence. Its tail swings. Where the canyon runs out you see earth. **Weather:** now and then a sandstorm: drifts of dust sweep by (`Dust`), grains fly (Particle Rain), and sky and
haze take the colour of sand. The big landmarks stay in sight.

## 4. Cold Storage

**A snowstorm stands round it on every side** (`StormWall`): seven sheets of driving snow 170 to 238 from the middle, the last one solid. It stands between the real blocks, so land may simply run into it. In it are two headlands and three
ships. Up to about 150 from the middle the air stays clear enough for the big landmarks. Whoever goes further is in the storm. **Weather:** it always snows (Particle Rain), and now and then it blows up into a storm. Seldom, a soft flash inside the storm (off with
Minecraft's *Hide Lightning Flashes*). Overhead the clouds have gaps, with stars and the aurora.

The lighthouse on the mountain throws a beam round (`ColdScene.LAMP` is its lamp, `Beam` draws it). The hub's lighthouse has the same beam by night ([HUB.md](HUB.md) §5b).

**Fixed on 2026-12-29:** the storm and the beam swung round with the camera. From the entities on, the game has the camera's turn in its own matrix, and ours brought it along a second time. `Skies` now
clears the game's matrix round everything a `Scene` draws. Whoever draws at a render stage with `BufferUploader`: do the same.

**Its two sled courses** (`VoidScene`) have nothing round them: stars on every side, below as well, and the aurora.

## 5. The Cache, and the rest

- **The Cache** has no sky and no weather. Shafts of light wander under the hole in the ceiling, always inside its radius, and motes drift. Under the grotto the haze turns deep blue and close, for the deep.
- **The way home and the last fight** (`HomewardScene`) have the sea of clouds and long clouds above, both in evening light. Far out float pieces of the worlds the run went through: a garden mountain, a sandbox
  with a castle, a glacier with the harbor's lighthouse, a sea floor with a copper bell. The way ahead stays empty for Claude's island. **A new layer gets a piece here too.**
- **Closed branches** have the plain sea of clouds outside.

## 6. How it works

| Part | What it does |
|---|---|
| `Scene` | One world: its sky, what is behind it, haze, light and what falls. Found by where the camera is |
| `Backdrop`, `FarMesh` | Draw big plain boxes far away, at any render distance |
| `FarLevel` | Draws the level itself once more in coarse blocks where no chunks are sent. All four worlds have it, so the other end is always there |
| `Dust` | Big thin drifts of dust on the wind, and a sky of the same colour |
| `Weather` | A world's profile (§1a), and how strong it is right now, 0 to 1. It follows from the world's clock, so a whole party has the same and nothing is sent |
| `Flakes` | Petals and motes: what is in the air and is not weather. Minecraft's *Particles* setting makes them fewer |

**In the playground** every world's page has **Weather**: as it comes, calm, full strength. It holds for everybody until the game is closed. In pictures: `roomShots -Pweather=full`.

**Checking borders:** `roomShots -Proom=level:<id>/borders` looks out over all four edges, from near each and from high up.

**A new world** needs a `Scene` in `Skies.SCENES`. Budget: what is on the horizon is one mesh, made once.

## 7. Particle Rain, tried on 2026-12-28

james asked for a trial of the mod [Particle Rain](https://modrinth.com/mod/particle-rain) as a new dependency. **Decided** (james, 2026-12-28, after a clip of both): we keep our own. **Changed** (james, 2026-12-29): Particle Rain draws what falls, on Minecraft's own weather, and it is a mod the game needs (§1a). The horizon, sky, storm walls and drifts of dust stay ours.

Tried: 4.0.5 for NeoForge 1.21.1 (MIT, client only, needs no other mod) with Sodium 0.8.13, in The Sandbox. It starts and draws a sandstorm, with grains in the colour of the ground.

| | Particle Rain | Ours |
|---|---|---|
| Steering it for each world | Through Minecraft's rain, which our worlds didn't have. Now each client sets it for the world it is in, and the dark sky that comes with rain is switched off (§1a). What falls follows from the biome and the block on the ground | Every world sets its own, in code |
| Same for a whole party | When it storms is the same. How it looks is each player's own config | Yes |
| Horizon, sky, storm walls | No | Yes |
| Time for a picture in the storm at two spots, without a graphics card, both run side by side | 276 and 175 ms | 129 and 101 ms |
| Ready made | Ripples on water, drops that run down walls, tumbleweeds, sounds of wind | Would have to be made |

The times only compare the two: a real graphics card is far faster, and was not tried.

## 8. Not done

- Whether it is smooth on a real graphics card: cloud sessions have none.
- Shader packs, and *Fabulous!* graphics.
- The director can't call the weather. It would be one more field for him to choose.
