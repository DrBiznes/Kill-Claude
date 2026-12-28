# Cold Storage: the land

Step 2 of [Cold Storage](README.md) (§12 and §12a). Built on the same `Land` / `Sculpt` / `Site` pattern as [The Sandbox](../sandbox/README.md), with `origin = (0, 48, -2048)` ([NEW_WORLD](../NEW_WORLD.md) §1), level id `cold_storage`, biome `ice_spikes`, and night sky `client/NightSky`.

**Walk it** from the **COLD STORAGE** board in the playground (on the Worlds street): buttons for *the way in*, *the lake*, *the icebreaker*, and *the glacier*, with a green return button inside the open entry shed.

## What is built

- **Ground ([`ColdLand`](../../../src/main/java/com/killclaude/rooms/content/cold_storage/ColdLand.java)):** frozen lake at `y = 60` (pure `PACKED_ICE` outside snow paths and plots, including the arena's outer breaking ring `26 < r <= 34`, so sliding is consistent everywhere), snow shore (`62–66`), stepped glacier bowl (`76, 90, 104, 118`; enclosing rim `118–130`, bowl radius `146`) with crisp `SNOW_BLOCK` caps on all four flat shelves so the steps are countable from the entry. Snow paths with warm lanterns and flush ochre froglights connect the entry to every plot—including a continuous snow crossing over the arena breaking ring and walkable ramps/switchbacks to `door_north` (`y = 76`) and `door_high` (`y = 90`).
- **Look ([`Frost`](../../../src/main/java/com/killclaude/rooms/style/Frost.java)):** `Frost.SKIN` (calm pale `PACKED_ICE` glacier walls with rare vertical `BLUE_ICE` cracks/hollows and zero zebra stripes; snow paths with smooth quartz slabs), snow-laden spruce trees (`Frost.spruce`), and warm lantern posts (`Frost.lamp`).
- **Stand-ins ([`ColdMassing`](../../../src/main/java/com/killclaude/rooms/content/cold_storage/ColdMassing.java)):** tilted red-and-black icebreaker (~5-block deck list from starboard to port) in shallow open black water with Grok's gray stern patch, Snow Globe on `wide_spot`, stepped alpine Ice Hotel with SE clock/bell tower and columned red-carpeted portico on `tall_spot`, pale-ice frozen fountain monument (no `BLUE_ICE` in the fight arena) over the sunken dark boss silhouette and warm light under the arena's glass-ice window, open-front entry shed, snowball fort, cocoa hut, fishing hut, four tall brick-red insulated doors in sculpted snow banks with warm lintel bars and flanking lamp posts (readable from 40+ blocks), shrine plinths, Claude's headless snowman in scaffolding, and Grok's five gray snowmen with cold sea lanterns.
- **Plots:** all 12 plots in `ColdStorage.PLOTS` are levelled flat and empty in bare mode (`ColdStorage.build(true)`) and verified by `ColdStorageGameTests.coldStoragePlotsAreReady`.

## Pictures

- Daylight (`levelViews`): [arrival](pictures/arrive.png), [hero view](pictures/hero.png), [map from above](pictures/map_above.png), [Ice Hotel](pictures/hotel.png), [Icebreaker](pictures/ship.png), [arena & fountain](pictures/arena.png), [glacier & high door](pictures/glacier.png)
- Night (`roomShots` under `NightSky`): [Ice Hotel](pictures/hotel_night.png), [Icebreaker](pictures/ship_night.png), [arena & fountain](pictures/arena_night.png), [glacier & high door](pictures/glacier_night.png)

## For the detail pass

- **Entry shed (`entry`, `(0, 66, 130)`):** stand-in shed and sleds; add the floating *"snow day. forever."* request and snow tracks (skates, sleds, small boots) once main-area pass begins. Keep `(0, 67, 130)` and the north exit `x -3..3, z 118..130` clear.
- **Icebreaker (`x -44..44, z -74..-46`):** stand-in hull; needs walkable deck stairs, bridge interior, rope/bell rigging, and the crow's nest Leap secret in Step 4.
- **Glacier switchback (`(110, 77, -56)` to `(98, 90, -79)`):** walkable snow ramp; add handrails/lantern rhythm and check clearance once the sled run (`Rut`) is routed in Step 3.
