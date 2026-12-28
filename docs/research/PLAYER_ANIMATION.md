# Mods for the player's animations

Looked at on 2026-12-28 for [../MOTION.md](../MOTION.md), for NeoForge 1.21.1. **Recommended, and used in the trial: Player Animation Library.**

| Mod | License | For us |
|---|---|---|
| **Player Animation Library** 1.1.7 | MIT | Plays animation files on the player's body, in GeckoLib's format, so Blockbench works as for our enemies. A library: it does nothing by itself |
| Punchy! Moves 1.1 (beta) | All rights reserved, closed | Its animations come from resource packs, and it has a third-person camera of its own next to ours. No way found to start a move from our code |
| EMF, ETF | LGPL-3.0 | Lets resource packs animate the player |
| Fresh Animations: Player Extension | All rights reserved. May be in a modpack, not in our jar | Good walking, swimming and falling, but **it overwrites our moves** (below) |
| EMF Compat (Core, Gliders, ...) | GPL-3.0 | Keeps poses of other mods alive under such a pack, one add-on per mod. Its code can't go into ours. Gliders is for three glider mods, not for a glider of ours |
| Touch'n Motion | GPL-3.0 | Hands on levers and walls, feet on stairs, knows Sable. Needs EMF, ETF, Core and is made for the pack above. **Not tried:** its Modrinth page did not exist that day |
| Create: Hypertube | Apache-2.0 | Needs Create, which we don't have. Its code may be reused with its notice. Nothing was copied |

**Tried:** our `motion` self-test with EMF 3.3.17, ETF 7.2.11, EMF Compat Core 2.4.0, Fresh Animations 1.11.3 and Player Extension 1.1. Turns of the whole body still show (lying flat in a tube). Arms and legs
don't: no swing, no hands on the glider. Players who bring such a pack will see that. Fixing it needs an add-on of our own.

## How we use the library

Only `motion/client` and the picture tool `client/dev/MotionShots` import it. We don't bundle it: players install it. Modrinth gives its Fabric and NeoForge files the same version number, so
`gradle.properties` pins the file's id. It fades only while something plays, so stopping plays an empty move (`MotionClient.rest`).
