# High Noon and The Toy Chest

The Sandbox's two other hidden branches (README §4). **Claude's call:** everything below. james has not played either.

**Both are playable from door to wool, and a run can be dealt either.** Both end in a boss of their own.
**Try them:** the board **THE SANDBOX: BRANCHES** in the playground.
**Pictures:** [High Noon](pictures/high_noon.jpg), [The Toy Chest](pictures/toy_chest.jpg).

## 1. The light

The sun stands straight overhead, so light falls straight down and anything over your head is shade. It burns you and them alike.

- **The floor says it all:** bright burns now, warm burns in a second. You have a second in the light before it costs a heart, then a heart every 0.7 s. An enemy loses 7 or 9% every half second, whichever is more. A boss takes nothing from it: its own class decides (Brain Freeze melts).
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
| **The last yard** | Four mirrors, two of them lit. **Its boss is Brain Freeze** ([BOSSES](../../BOSSES.md) §36) |

**Its boss room:** middle (0.5, 1, 222.5), radius 18, 15 free above, fight `yard`, arrival `boss`, sun room `yard`. `BrainFreezeArena` puts the boss in.

**For a party:** doors and lift as everywhere; the lanes, the awnings and both door roofs hold four; one player can do all of it. No Slam, Wall Kick or Leap skips a door. **Saved** in the run: fights, and `melted` ice.

**For the director.** *Sees:* the sentence in `Wings`; worth telling: somebody cooked three at once, somebody burned four times. *Can choose* (not built): a slower or faster parasol. *Never here:* anything that takes the shade away, or darkness. *Spots:* a note at the door and in the porch; a crate can land in a dark lane. *Without him:* everything here.

## 3. The Toy Chest

You borrow Tool Use from a stand. Every room asks for a crate somewhere and never how it got there.

| Room | What happens |
|---|---|
| **Pull it down** | A crate on a shelf, a plate on the floor |
| **The holes** | A crate into each of three holes in the wall, the highest nine up |
| **The scales** | Every crate in the bin lifts your platform a third of the way to the door. Four crates, three needed (`rooms/toys/Scales`). Once won, the platform rides up and down for ever |
| **The umbrella** | Marbles pour down on three stretches of floor. Hold a crate over your head, then put it on the plate (`rooms/toys/Marbles`). **The floor has holes** (below), and there is no map in the room |
| **The playroom** | A fight with ten crates to throw. Its last wave ends with a **Stub** (ENEMIES §4): under the floor, and only hurt once Tool Use has pulled it out by the handle |
| **The last room** | Six crates, `chest_0` to `chest_5`. **Its boss is Jack** ([BOSSES](../../BOSSES.md) §38) |

**The holes in the marble room** (james, 2026-12-31: "you have to remember where to walk since you will be looking up anyways thats the challenge of this room now"). Five, in `ToyChest.HOLES`. A straight walk ends in one, whichever way you start, and beside each is a way of three blocks or more, piers counted. They are black with a white cloth round them, so the next stretch's holes are plain to see from the dry floor before it. Whoever falls loses 3 health and is back on the dry floor before that stretch, **with the crate they held**: without it they would have to go back through the marbles for another.

**Its boss room:** middle (0.5, **10**, 256.5), radius 18, 15 free above, fight `chest`, arrival `boss`. `JackArena` puts the boss in.

**For a party:** one plate, bin or hole is enough for all. A crate overhead covers only who stands under it, and there are four. **No move skips a room:** every door waits for its crate, and from the ledge of the scales you can always drop back down. A button by each door puts the crates back. **Saved:** `progress/tool`, `cubby/*`, `plate/*`, `progress/scales`, fights.

**For the director.** *Sees:* the sentence in `Wings`; worth telling: a crate over somebody's head, a throw into the top hole. *Can choose* (not built): what the toys look like. *Never here:* changing gravity, or taking crates away. *Without him:* everything here.

**Tool Use stays with you for the run** after you leave, as the Hookshot does. The Hookshot thread builds handing tools back.

## 4. Checked, and not checked

- **High Noon:** a robot with the real client went from door to wool, was burned, stayed whole in the shade, cooked enemies in every light, and melted both blocks of ice. It turns mirrors by clicking; a game test shows that a swing and a bullet hit such a block. It was moved through the parasol room in the shade, so nobody has jumped the gaps.
- **The Toy Chest:** a robot won every room with the real grab, carry and throw, from door to wool. Two seconds of marbles cost 5 hearts, the whole way round the holes under a crate nothing. It let itself fall down one and was back on the dry floor with its crate. A thrown crate took 7 of a Token's 12 health. It carries in small steps, and loses its grip now and then. It also won a whole Sandbox run with this branch behind a door (`-Pmap=sandbox -Pwing=toy_chest`).
- **0.2.3, the Toy Chest:** throws land on the crosshair in both views, the tool has a model and a beam, and the playroom has the Stub. Game tests throw at a Token and pull a Stub out; a robot with the real client threw from behind at a mark. james has played the branch; the holes and the rally only robots.
- **How hard they are:** unknown. The robot can't die.
- **Not checked:** no person has played High Noon. Two players at once in either.
- **For the detail pass:** whether a mirror's pointer is read from across the hall, and the beams, which look thin against pale walls.
- **Stand-ins:** mirror and golden sun are simple blocks from `art/blocks/sun_blocks.py`.
