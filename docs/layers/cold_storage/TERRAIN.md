# Cold Storage: the land

Step 2 of [Cold Storage](README.md) (§12). Built on the same `Land` / `Sculpt` / `Site` pattern as [The Sandbox](../sandbox/README.md), with `origin = (0, 48, -2048)` ([NEW_WORLD](../NEW_WORLD.md) §1), level id `cold_storage`, biome `ice_spikes`.

**Walk it** from the **COLD STORAGE** board in the playground (`District.PLOTS`): buttons for *the way in*, *the lake*, *the icebreaker*, and *the glacier*, with a green return button inside the open entry shed.

## What is built

- **Ground ([`ColdLand`](../../../src/main/java/com/killclaude/rooms/content/cold_storage/ColdLand.java)):** frozen lake at `y = 60` (`PACKED_ICE` + translucent `LIGHT_BLUE_STAINED_GLASS` veins so nothing melts next to lamps), snow shore (`62–66`), stepped glacier bowl (`76, 90, 104, 118`; enclosing rim `118–130`, bowl radius `146`). Snow paths with warm lanterns and flush ochre froglights connect the entry to every plot—including a continuous snow crossing over the arena breaking ring and walkable ramps/switchbacks to `door_north` (`y = 76`) and `door_high` (`y = 90`).
- **Look ([`Frost`](../../../src/main/java/com/killclaude/rooms/style/Frost.java)):** `Frost.SKIN` (banded snow/packed-ice/blue-ice glacier cliffs, snow paths with smooth quartz slabs), snow-laden spruce trees (`Frost.spruce`), and warm lantern posts (`Frost.lamp`).
- **Stand-ins ([`ColdMassing`](../../../src/main/java/com/killclaude/rooms/content/cold_storage/ColdMassing.java)):** tilted red-and-black icebreaker in shallow open black water with Grok's gray stern patch, Snow Globe on `wide_spot`, 56-block Ice Hotel on `tall_spot`, frozen fountain monument (pale ice, no `BLUE_ICE`) over the sunken dark boss silhouette and warm light under the arena glass-ice, open-front entry shed, snowball fort, cocoa hut, fishing hut, four insulated doors, shrine plinths, Claude's headless snowman in scaffolding, and Grok's five gray snowmen with cold sea lanterns.
- **Plots:** all 12 plots in `ColdStorage.PLOTS` are levelled flat and empty in `ColdStorage.build(true)` and verified by `ColdStorageGameTests.coldStoragePlotsAreReady`.

## Pictures

- [Arrival from entry shed](pictures/arrive.png)
- [Hero view of the bowl](pictures/hero.png)
- [Map from above](pictures/map_above.png)
- [Icebreaker stand-in](pictures/ship.png)
- [Arena, frozen fountain, and dark shape under the ice](pictures/arena.png)
- [Glacier steps and high door](pictures/glacier.png)

## For the detail pass

- **Entry shed (`entry`, `(0, 66, 130)`):** stand-in shed and sleds; add the floating *"snow day. forever."* request and snow tracks (skates, sleds, small boots) once main-area pass begins. Keep `(0, 67, 130)` and the north exit `x -3..3, z 118..130` clear.
- **Icebreaker (`x -44..44, z -74..-46`):** stand-in hull; needs walkable deck stairs, bridge interior, rope/bell rigging, and the crow's nest Leap secret in Step 4.
- **Glacier switchback (`(110, 77, -56)` to `(98, 90, -79)`):** walkable snow ramp; add handrails/lantern rhythm and check clearance once the sled run (`Rut`) is routed in Step 3.
- **Sky & night lighting:** currently judged under today's default sky; re-check warm lamp balance once `RunSky` night + green aurora lands (`CS1` in `docs/dev/OTHER_AGENTS.md` §4).
