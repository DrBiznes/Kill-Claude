# Perspective API (our camera is built on it)

**Adopted 2026-12-28** as a client dependency. james's pick, for [../CAMERA.md](../CAMERA.md).

- <https://github.com/Leawind/Perspective-API>, on Modrinth as `perspective-api`. We use 1.5.0-beta for NeoForge 1.21.1.
- **License: MIT.** We don't bundle it: players install it, like our other dependencies.
- It gives a place to put views (*perspectives*), changes on top of any view (*modifiers*), an order of who has the camera (*overrides*) and a smooth way between two views.

## How we use it

Only `camera/client` imports it. Three views (Minecraft's own, over the shoulder, film) and two modifiers (movement, shake).

- **It takes over F5 unless told otherwise.** Its own switcher has a wheel and a tutorial. `OwnSwitcher` takes its place; it is found through `META-INF/services` and
  selected on the first client tick, because the API reads its saved choice after the game has started.
- **It sets Minecraft's camera type whenever the view changes,** so `VanillaView` remembers what F5 was on. Sable adds camera types of its own to F5, and they keep working.
- **Its state is the camera after NeoForge's events,** so recoil and `ImpactFx` are already in it. Its field of view is one frame old.
- The API is a beta and changed between 1.4, 1.5 and the version after. **The version is pinned:** the dev
  setup, the friends' pack and what the mod requires at startup all come from `gradle.properties`, and no other version starts. On a bump: run the `camera` and `camera_use` self-tests and look at the pictures.

## Why Camera Overhaul is not in our mod

It is GPL-3.0, which would make our whole mod GPL. So nothing was copied and its code was not read: what it does was written anew from what one sees.
Two camera mods add up, so take it out of the mods folder once ours is in the build.
