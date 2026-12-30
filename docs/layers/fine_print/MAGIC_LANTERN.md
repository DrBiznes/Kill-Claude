# The Magic Lantern, as built

The design is [README §4b](README.md). This page says how the branch stands in the game and where it left the design. Code: `rooms/content/fine_print/built/magic_lantern`, the boss in `enemy/boss/TallTaleEntity`, the blocks in `rooms/content/fine_print/PaperBlocks`.

**Where it is:** a branch of The Fine Print, with its own place in the land. On the playground's page FINE PRINT BRANCHES, and in every trial run of the world. No real run draws the world yet.

**Checked:** `levelViews` finds every spot reachable, given that the three solved rooms have a way through (the level says so with `site.link`, since no drawing of it shows a card moving). A robot (`runRunSelfTest -Pboss=branch/magic_lantern`) makes the solver's moves in rooms 1, 3 and 5 and is where the model puts it after each. It does not walk between handles. **james has played it once** (0.2.3): he did not know what the first room wanted and went over it with a wall jump. §2b is the answer to that; nobody has played it since.

## 1. Changes to the design (Claude's call)

| Design | Built | Why |
|---|---|---|
| A tall house | **A long house that climbs:** six stages in a row, each a step higher | The way out of a solved room is high on its right wall. That height is the next room's floor, so the house rises by itself, and from outside it is stairs of black card with a lens and a crooked chimney on the last block |
| The card moves after 1.0 s | **1.5 s** | Room 1 asks you to get from the handle onto a shadow 6 away and 2 up in that time. A second was the solver's guess. This is a thing to try |
| A handle works both ways | **A handle is two plates,** one over the other: a small square for smaller, a big one for bigger | One block that does two things needs a rule for which. Two plates need none |
| Room 1 has one handle, on the floor | **A second pair of plates beside the hill's shadow,** at its left end (§2b) | The floor handle alone asks you to press it and be on a shadow 6 away within 1.5 s, before you know that a shadow lifts. The first room should teach that, not test it |
| One handle on the floor puts all back | A plate with a round arrow by the way in of each stage | The same, with a sign of its own |
| The front of the strip | **A pane nobody passes,** with footlights along its foot | Without it you step off a shadow into the house and walk round every wall |
| You see it with your own eyes | **A camera from the side** on every stage (§2a) | On a strip 3 deep you stand inside the picture and can't read it |
| Handles stand on the floor | **Handles are plates in the screen** | From the side a handle on the floor hides whoever stands at it |
| Round 3: the lamps swing | **The two ledges sway,** 3 each way, a block at a time | The lamps don't move. What a player has to deal with is the same |
| Tall Tale as a puppet and its shadow | **Only the shadow** is there, as an entity that grows | The puppet would be a second model and nothing to hit |

## 2. How a stage works

`Shadows` is `lantern_rooms.py` in blocks. You look at the screen from the lamp: x right, y up. From the back: the screen (z 0), the strip you walk on (3 deep, 5 for the boss), the pane, then the house with the cards on rails and the lamp.

- A card has a pin and a few cells. At size 1, 2 or 4 each cell is a square that many blocks wide, that many times as far from the pin. So a card high over its pin goes **up** when it grows.
- A shadow is `shadow` blocks through the whole depth of the strip. Solid for players, enemies and loose bodies.
- A push shows the new outline white on the screen for 1.5 s, then the shadow changes at once. **Who stands where it comes is set on top of it. What stood on one that goes, falls.**
- While a card of a stage is on its way, the other handles of that stage don't answer.
- The card itself hangs in the house in brown card, at size 1, nearer the lamp the bigger its shadow. From the prompter's box you see room 5's from the side.
- A stage's put-back plate also puts its loose crates back.

## 2a. How you see it

On a stage the camera stands in the house, 15 from the screen, and looks straight at it (docs/CAMERA.md §3b). The whole screen is in the picture; on the big stage it slides with you. Left and right walk you along the strip, forward and back across its depth. **The mouse moves a pointer over the picture, and you look, shoot and click where it is:** to push a handle, put the pointer on its plate from close by and click. In the prompter's box and the lobby you have your own eyes.

The cards on their rails and the lamp hang **behind** the camera, in the back half of the house, or a card would cover its own shadow. You see them from the prompter's box. On a stage a player never sees a card: to them a pair of plates makes a shadow smaller or bigger, and that is all they have to know.

## 2b. What tells you what to do

**Asked for** (james, after 0.2.3): "its also not quite clear whats going on with the shadows and stuff in that side scrolling layer like i wasnt really sure what to do". How is Claude's call. Skipping a room with a lucky item stays possible, and is meant to.

What each stage asks, in a sentence:

| # | It asks |
|---|---|
| 1 | Make the hill's shadow small, stand on it, and make it bigger twice from there: it carries you up to the door |
| 2 | Win the fight; a shadow made small drops whoever and whatever stood on it |
| 3 | Leave the wall big, make the tower a step, send it growing and be on it: from its top you hop onto the wall and over |
| 5 | Shrink the house to get at the plank, grow it from the plank, and ride it to the top |
| 6 | Light the other lamp while the wolf stands at the lit one, and hit the puppy |

What says so, without a wall of text:

- **The line under the minimap is the stage's own:** *ride the shadow up to the lit door*, *win the shadow boxing fight*, *get over the wall of shadow*, *have the house carry you up*, *beat Tall Tale*. Until 0.2.4 it said *win the shadow boxing fight* from the door on, in a room with no fight.
- **The first card shows itself.** When the first of the party walks onto stage 1, the hill's shadow goes one size smaller and back by itself, each time with its white outline first. Nobody is under it then and nothing can go wrong. After that, what a white outline means and that a shadow changes size are known.
- **The first handle has two words:** *smaller* by the small square and *bigger* by the big one, floating beside the plates of stage 1's floor handle. Every later handle has only the squares.
- **A handle where you need it.** Stage 1 has a second pair of plates in the screen beside the left end of the hill's shadow, where no size of it covers them. Standing on the small shadow you press *bigger* and are lifted, and from up there you reach the same plate again. No run, no clock: the lift is the lesson. The floor handle's old way, press and run, still works.
- **The way out is lit:** every stage's door has a brass sill and a lit lintel, the only light on the right wall.
- **Hints from Claude,** two or three a stage, the last one the answer ([ROOMS_AND_PUZZLES.md](../../ROOMS_AND_PUZZLES.md) §4b).
- **The pointer** has an outline on a plate when you are close enough to press it (CAMERA §3b).

**Still as designed, and for james to say:** stages 3 and 5 keep their floor handles, and their last moves ask for a dash from a plate onto a small shadow inside 1.5 s (alone; with a friend one stays at the plate). Plates beside those shadows, as in stage 1, would take the dash out and shorten room 3 from 7 moves to 3.

## 3. Rooms

| # | Room | What is there |
|---|---|---|
| 1 | The hill | Solved room 1: one card, two handles (one on the floor, one beside the shadow), 4 moves |
| 2 | Shadow boxing | A fight, two waves. Two rows of shadow with a handle each. Enemies come in under and on top of them. **Three loose crates** stand on the big one: make it small and they come down on whoever is below (`PhysicsDamage`). The put-back plate puts them back |
| 3 | Wall and tower | Solved room 3: two cards, two handles, 7 moves |
| 4 | The prompter's box | Supplies, a desk, and a hole in the card to the next stage's house |
| 5 | The house and the chimney | Solved room 5: two cards, three handles, one on a plank, 8 moves |
| 6 | The big stage | 44 wide, 5 deep, two lamps. The boss. Behind its right wall the wool and the way back |

## 4. The boss: Tall Tale

A wolf's shadow on the strip. It only goes left and right. Its model (`art/scripts/tall_tale.py`) is flat and lies on the screen: a hand-puppet with its rods, a clamp on its snout. It grows as it nears the lamp, and its paw and jaws show on the screen where they will land. 140 health a round, three rounds.

**Its size is its strength.** One of two lamps is lit. It walks to that one and grows in four steps, to 3 times its size. Each lamp has a switch in the screen, 9 from its lamp towards the middle. **Light the other lamp while it stands at the lit one:** it is far from the light now, a puppy for 6 s, and can be hurt. Then it walks across and grows again. A switch pressed while it is still on its way only turns it round.

| Attack | Warning | What it does |
|---|---|---|
| Paw | White strip 14 wide where you are, 1 s | 5 to everyone in it, floor to ceiling. Get out of it |
| Howl | 1 s, a howl | Three rings run along the floor both ways from it. 2.4 for who is on the floor when one passes. Jump, or be on a ledge |
| Bite | White strip over one half of the stage, 0.9 s | 4 to who is on the floor of that half. The other half, or a ledge |

It attacks only when it has stopped.

| Round | What changes |
|---|---|
| 1 | It walks to the lit lamp and stays |
| 2 | It stops halfway and waits there until it has attacked once |
| 3 | The two ledges sway, and it attacks faster |

## 5. Still to do

- The side camera: a robot's client aims and hits with it (CAMERA §3b). How it is to walk, aim and fight with it by hand, nobody knows yet. A way to switch it off is not built.
- Whether stage 1 now teaches itself (§2b), and whether stages 3 and 5 want plates beside their shadows too.
- Whether 1.5 s is right, and whether three blocks of depth is enough to fight on in room 2.
- The spare room in `lantern_rooms.py` is not built.
