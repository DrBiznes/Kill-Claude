# High Noon and The Toy Chest

The Sandbox's two other hidden branches (README §4). **Claude's call:** everything below. james has not played either.

**High Noon is playable from its door to its wool. The Toy Chest is not finished:** §3 says where to go on.
**Try them:** the board **NOON AND TOYS** in the playground.
**Pictures:** [High Noon](pictures/high_noon.jpg).

## 1. The light

The sun stands straight overhead, so light falls straight down and anything over your head is shade. It burns you and them alike.

- **The floor says it all:** bright burns now, warm burns in a second. You have a second in the light before it costs a heart, then a heart every 0.7 s. An enemy loses 7 or 9% every half second, whichever is more. A boss takes nothing from it: its own class decides.
- **A golden sun** moves the shutters in the roof. **A mirror** sends light on along the floor, and each hit or click turns it an eighth. Swords, bullets, bolts and discs all work (`combat/StruckBlocks`).
- **Ice** melts after two seconds in a beam.

In code: `rooms/sun/SunRoom`. A level fills in a `SunRoom.Plan` and calls `build`. A boss asks `SunRoom.of(live, id)` for `lit(position)`, `beams()`, `isLit(mirror)`, and may `point` a mirror.

## 2. High Noon

| Room | What happens |
|---|---|
| **The awnings** | An open yard. Go from shade to shade. Then Tokens behind glass: only the shutter over them gets at them, and the door waits for that |
| **The shutters** | A fight in three waves. One of three strips of roof is open, a golden sun opens the next. The two lanes between are never lit |
| **The parasol** | No enemies. It turns over the whole room and you walk with its shade, over gaps in the floor. Tokens lie out in the sun |
| **The mirrors** | A fight in three waves. The door wants two blocks of ice gone: one in a straight line, one round a corner by way of a second mirror |
| **The last yard** | Four mirrors, two of them lit. For now an ordinary fight with an elite |

**For its boss** (*Turn the light on it*): middle (0.5, 1, 222.5), radius 18, 15 free above, fight `yard`, doors `yard_in` and `yard_out`, arrival `boss`, sun room `yard`. One `site.bosses.put` in `HighNoon.lastYard` swaps it in, and `Wings` gets its id.

**For a party:** doors and lift as everywhere; the lanes, the awnings and both door roofs hold four; one player can do all of it. No Slam, Wall Kick or Leap skips a door. **Saved** in the run: fights, and `melted` ice.

**For the director.** *Sees:* the sentence in `Wings`; worth telling: somebody cooked three at once, somebody burned four times. *Can choose* (not built): a slower or faster parasol. *Never here:* anything that takes the shade away, or darkness. *Spots:* a note at the door and in the porch; a crate can land in a dark lane. *Without him:* everything here.

## 3. The Toy Chest, and where to pick it up

You borrow Tool Use from a stand. Every room asks for a crate somewhere and never how it got there.

| Room | What happens | A robot |
|---|---|---|
| **Pull it down** | A crate on a shelf, a plate on the floor | won it |
| **The holes** | A crate into each of three holes in the wall, the highest nine up | won it |
| **The scales** | Every crate in the bin lifts your platform a third of the way to the door (`rooms/toys/Scales`) | **not yet:** its throws miss the bin |
| **The umbrella** | Marbles pour down. Hold a crate over your head, then put it on the plate (`rooms/toys/Marbles`) | never tried |
| **The playroom** | A fight with ten crates to throw | never tried |
| **The last room** | Six crates, `chest_0` to `chest_5`. An ordinary fight until its boss comes. Middle (0.5, 10, 256.5), radius 18, fight `chest` | never tried |

**Next, in order:**

1. `NoonRobot.toys`: carry each crate to the bin and let go over it instead of throwing. Standing at (-4, 1, 98.5) and looking west, the crate hangs over the bin. Then run `scripts/cloud-client.sh runRunSelfTest -Pruns=1 -Pwing=toy_chest` and fix what the last four rooms show. Look at their pictures.
2. Give the tool back at the door. It stays in your hands now (`ToolServer.grant`); the Hookshot thread is making `site.lendTool` for this.
3. Take "not finished" off the board (`NoonStation`) and this page.

## 4. Checked, and not checked

- **High Noon:** a robot with the real client went from door to wool, was burned, stayed whole in the shade, cooked enemies in every light, and melted both blocks of ice. It turns mirrors by clicking: **no test hits one with a weapon.** It was moved through the parasol room in the shade, so nobody has jumped the gaps. The robot can't die, so nothing says how hard it is.
- **Both:** the level checks, and all 264 game tests with both levels in. None is about the light or the scales alone.
- **Not checked:** no person has played either. Two players at once.
- **For the detail pass:** whether a mirror's pointer is read from across the hall, and the beams, which look thin against pale walls.
- **Stand-ins:** mirror and golden sun are simple blocks from `art/blocks/sun_blocks.py`.
