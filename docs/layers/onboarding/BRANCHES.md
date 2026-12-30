# Layer 1 branches: rooms and look

Written 2026-12-27 after james's first playtest: the branches play well but look ugly. This is how they look now, what
they are built from, and what is left for the detail pass. The story and the reasons behind each theme are in
docs/STORY.md §5e, which james approved. Colours are still easy to change (§2).

Before and after pictures are in `pictures/`.

## 1. The six

All share cream or white walls, birch, warm lamps, one bright line on every edge you can fall off, and copper decks to
ride on. None has item or weapon chests: supply spots only (§4).

| Branch | Look | Walls and bays | Posts | Roof | Rooms, in order |
|---|---|---|---|---|---|
| **Moving Parts** | `RAILWAY`, a garden railway | Brick below, cream above, arched station windows | Spruce with a lamp | Barrel vault with roof lights | Shuttle gap over a broken viaduct, turntable, three lifts with a parked engine, shaft, **engine shed** |
| **Containment** | `PLAYGROUND`, a walled playground | White, round windows, shelves of toy blocks | One paint each, white bands | Painted sky | Sandpit, nature table, post hall with a roundabout, two floors, **chamber** |
| **Load Test** | `WAREHOUSE`, a quay warehouse | Mud brick and birch, high windows, racks of barrels | Timber, a few turns of rope, brick feet | Pitched, with trusses | One plate, step, ferry with a boat below, three plates, **yard** |
| **Line of Sight** | `OBSERVATORY`, cut into a cliff | Pale stone, a different star chart in every bay | White, slim, brass caps | Night sky | Gap, swing, moving mast, **round hall** with the falling floor |
| **The Drop Tower** | `FAIRGROUND`, a ride | Boards, yellow and white awnings | Four timber legs, braced | None: flags and bunting | Booth, climb round the striped mast, swing boats outside, **deck** |
| **The Greenhouse** | `GLASSHOUSE`, birch and glass | Mud brick drum | Birch ribs | The dome | Entrance stairs, rim, **the garden in its pond**, the giant flower with the wool |

**Bold** is where the branch's boss is fought (docs/BOSSES.md). The engine shed and the yard are new rooms. In both, an
ordinary fight stands in until the boss does.

Layout changes besides those: Line of Sight's side pad is three blocks lower, so the first gap cannot be jumped by way
of it. The Drop Tower's deck is 25 across instead of 19 and has three stands above it. The Greenhouse has
one room for everything (§5a).

**Renovations** (STORY §3): one stands in each sealed branch, a gray slab over the wall with a cold lamp and a work order. They stay, and none are added. The scaffolding beside them is Claude's own (STORY §3a).

**Push crates** are `RoomBlocks.PUSH_CRATE`: orange frame, pale panel, arrows. Nothing else may look like that. Once the
player stops, `PlayerPush` brakes them (`PhysicsTuning.PUSH_STOP`, blocks a second lost each second; lower slides on longer).

**The ferry in Load Test** has a pier on each side with a Cursor on it, sent when someone boards. It locks nothing.

**The plates in Load Test** are held plates (ROOM_KIT §5a): a door is open only while a crate stays on its plate, and the last room wants all three at once. Whatever knocks a crate off in a fight shuts the door again, so a plate has to be looked after. A door that somebody has gone through stays open.

## 2. Looks: what a place is made of

`rooms/style/Look` is a set of materials and two or three rules. `rooms/style/Looks` holds the six. An author sets
`s.look = Looks.RAILWAY` on the `Sculpt` and everything built after that uses it: rooms, passages, gates, lift cars,
decks, plates, pillars, planters, lamps. `Look.LAB` is the default and is the old lab of the deleted maps.

- **To recolour a branch**, change the block names in its constructor in `Looks`. Nothing else.
- `wall(cell)` decides one block of wall. It gets the height above the floor, how far along the bay it is, and whether it
  is the face or behind it. Override `bay(...)` to put something in the middle of a bay; air in the face makes a recess, and
  a light two blocks in glows through whatever is between.
- With `s.depth` over 0.25, rock rises from the floor along the walls as one mass with a mossy edge. It replaced the
  scattered patches, which looked like camouflage.

## 3. Space: a room with its architecture on

`Space.build(s, plan, vault, feet, bays)` empties a room and builds round it:

- **plan** is an upright shape (`Sdf.slabRound`, `Sdf.cylinder`); it may go deeper than `feet` for a drop.
- **vault** is `Space.barrel`, `Space.gable`, `Space.dome`, or null for a flat ceiling with beams.
- **bays** is `Bays.STRAIGHT` (8 blocks, counted from the middle) or `Bays.round(cx, cz, count)`. A door on an axis is always
  in the middle of a bay, so posts never stand in a doorway. In round rooms use few bays: about 9 blocks of wall each.
- Posts stand one block out from the wall (two at the foot, three at the head). Keep moving platforms three blocks clear.
  `LevelChecks` reports any that touch.
- `Halls.mouth(s, x, feet, z, in)` frames the opening where a passage enters a room, with the smile over it. Call it after the passages.
- A moving body takes *every* block in its box with it. A round platform must not lie flush in a floor: its box has corners.

`rooms/style/Props` has the small things: bench, lamp post, lantern, flower bed, bunting, awning, clock, signal, engine, viaduct,
luggage, toy blocks, hopscotch, barrels, truss, slung load, telescope, armillary, cloud, giant flower, leaf, renovation.
Props never look usable, and none use blocks that fall or spread.

## 4. Supply spots

`site.supply(id, x, y, z, facing)` marks ammo and health, and `site.supply(..., SupplyKind.MONEY)` a small pile of Tokens. Money is
for detours, supplies are for the main way and before a boss. What they give is in docs/LOOT.md.

## 5. The two that are buildings

`DropTower.build(site, s, x, z, floor)` and `Greenhouse.build(site, s, x, z, floor)` can stand on any map. (x, z) is the middle,
`floor` the ground block, and both doors face west.

| | Ground it needs | Below | Above |
|---|---|---|---|
| Drop Tower | 15 each way, 33 to the south for the pool | 8 | 68 |
| Greenhouse | 31 each way, stairs west to 43 | 3 | 40 |

Whatever shares the Greenhouse's spot may still use 13 below (ROOMS_AND_PUZZLES §3b).

## 5a. The Greenhouse's garden

Built anew after playtest four. **No person has played it yet,** only robots, alone. How the lessons and the boss work: BOSSES §13.

- **One space.** You come in on the rim and see all of it: the garden six blocks below, the pond round it, the valves, the flowers in pots, and the giant pink flower leaning over it with the wool in a bud.
- **In order:** flower 1, fight, flower 2, bigger fight, flower 3, the Gardener, then up nine leaves to the wool, 19 above the garden. The leaves can be climbed before that, but the bud is shut.
- **No signs inside.** Text floats over the flower whose turn it is, and over the wheels as long as they are new.
- **Nobody is stuck in the pond.** Stairs lead from it, and enemies that walk are put back on the grass.
- **What a run remembers** is one number, the flowers watered (`progress/garden`), and the fights won. `GardenLessons` works out the rest.

| The director | |
|---|---|
| **Sees** | Its sentence in `Wings`. Entered, a fight won, the boss's rounds, the branch finished, as in every branch. The flowers are not reported to him |
| **Cards and choices** | The cards for fights and for the boss. **Proposed**, not built: which flower is thirsty first |
| **Never here** | Low gravity, or anything that slows swimming: the water stands for a fixed time |
| **Spots** | On the rim beside the way in, in view of the whole garden |
| **Moments** | The bush in the middle growing, and the party walking past the way up to the wool |
| **Without him** | Everything here works from the seed and written lines |

## 6. For the detail pass

**The Greenhouse:** the yellow marks on a valve's wheel are meant as arrows and look like diamonds from the front. The label over a flower is small from the far side of the garden.

Nothing for the sealed branches: they are plain on purpose now (**Decided**, james, 2026-12-27; ROOM_KIT §3c). Report only what a player can't read.
