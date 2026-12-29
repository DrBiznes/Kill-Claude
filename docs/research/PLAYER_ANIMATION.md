# Mods for the player's animations

Looked at on 2026-12-28 for [../MOTION.md](../MOTION.md), for NeoForge 1.21.1. **Chosen: Player Animation Library** for our own moves, with **Fresh Animations and Touch'n Motion** below them (both james, 2026-12-28).

| Mod | License | For us |
|---|---|---|
| **Player Animation Library** 1.1.7 | MIT | Plays animation files on the player's body, in GeckoLib's format, so Blockbench works as for our enemies. A library: it does nothing by itself |
| Punchy! Moves 1.1 (beta) | All rights reserved, closed | Its animations come from resource packs, and it has a third-person camera of its own next to ours. No way found to start a move from our code |
| EMF, ETF | LGPL-3.0 | Lets resource packs animate the player. Has a public API for hooks, which our bridge uses |
| Fresh Animations, Player Extension | Their own terms: may be in a modpack, not in our jar | Good walking, swimming and falling. It moves the body after our library, so our moves need the bridge ([MOTION.md](../MOTION.md) §4) |
| EMF Compat (Core, Gliders, ...) | GPL-3.0 | Keeps poses of other mods alive under such a pack, one add-on per mod. Our code is GPL-3.0 since 2026-12-29, but its license has no permission to link with Minecraft, so its code still isn't copied into ours ([LICENSING.md](../LICENSING.md)). Its way of handing over the arms alone was tried against ours ([MOTION.md](../MOTION.md) §4). Gliders is for three glider mods, not for a glider of ours |
| EMF Compat: Better Combat | GPL-3.0 | Only carries Better Combat's own attacks, through another library than ours. Better Combat (all rights reserved) would have to be on client and server and take over our melee |
| Touch'n Motion | GPL-3.0 | Hands on levers and walls, feet on stairs, knows Sable. Needs EMF, ETF, Core and is made for the pack above. Tried from its source: its Modrinth page doesn't exist yet. GPL lets us put its file in a playtest pack if we also say where its source is |
| Create: Hypertube | Apache-2.0 | Needs Create, which we don't have. Its code may be reused with its notice. Nothing was copied |

**Tried** with our `motion_film` self-test: these mods as they are, and with Better Combat and its add-on. The game runs, but our moves don't show: no swing, no hands on the glider, a gun that hangs down. With our own bridge
they do. It uses only EMF's API and none of the GPL code, so it asks nothing of our license.

## How we use the library

Only `motion/client` and the picture tool `client/dev/MotionShots` import it. We don't bundle it: players install it. Modrinth gives its Fabric and NeoForge files the same version number, so
`gradle.properties` pins the file's id. It fades only while something plays, so stopping plays an empty move (`MotionClient.rest`).
