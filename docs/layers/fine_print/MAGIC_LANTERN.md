# The Magic Lantern, as built

The design is [README §4b](README.md). This page says how the branch stands in the game and where it left the design. Code: `rooms/content/fine_print/built/magic_lantern`, the boss in `enemy/boss/TallTaleEntity`, the blocks in `rooms/content/fine_print/PaperBlocks`.

**Where it is:** a branch of The Fine Print, with its own place in the land. On the playground's page FINE PRINT BRANCHES, and in every trial run of the world. No real run draws the world yet.

**Checked:** `levelViews` finds every spot reachable, given that the three solved rooms have a way through (the level says so with `site.link`, since no drawing of it shows a card moving). A robot (`runRunSelfTest -Pboss=branch/magic_lantern`) makes the solver's moves in rooms 1, 3 and 5 is where the model puts it after each, and has each plate in reach and in sight of its eyes from where it stands. It does not walk between handles. **james has played it once** (0.2.3): he did not know what the first room wanted and went over it with a wall jump. §2b is the answer to that; nobody has played it since.

## 1. Changes to the design (Claude's call)

| Design | Built | Why |
|---|---|---|
| A tall house | **A long house that climbs:** six stages in a row, each a step higher | The way out of a solved room is high on its right wall. That height is the next room's floor, so the house rises by itself, and from outside it is stairs of black card with a lens and a crooked chimney on the last block |
| The card moves after 1.0 s | **1.5 s** | Time to see the outline and get out of its way, or onto it. No room needs you to be fast (§2b) |
| A handle works both ways | **A handle is two plates,** one over the other: a small square for smaller, a big one for bigger | One block that does two things needs a rule for which. Two plates need none |
| Handles stand away from their cards, and you run | **Plates beside their shadow,** pressed from the floor and from on top of it (§2b) | Pressing and then being on a shadow 6 away within 1.5 s is a test of speed, in a puzzle, before you know that a shadow lifts |
| Room 5 takes 8 moves, among them a leap over the plank that only works with the chimney at its biggest | **5 moves:** the chimney hangs over the plates you need, so it goes first | Nobody could have seen that leap. What is in the way is now what it looks like |
| One handle on the floor puts all back | A plate with a round arrow by the way in of each stage | The same, with a sign of its own |
| The front of the strip | **A pane nobody passes,** with footlights along its foot | Without it you step off a shadow into the house and walk round every wall |
| You see it with your own eyes | **A camera from the side** on every stage (§2a) | On a strip 3 deep you stand inside the picture and can't read it |
| Handles stand on the floor | **Handles are plates in the screen** | From the side a handle on the floor hides whoever stands at it |
| Round 3: the lamps swing | **The two ledges sway,** 3 each way, a block at a time | The lamps don't move. What a player has to deal with is the same |
| Tall Tale as a puppet and its shadow | **Only the shadow** is there, as an entity that grows | The puppet would be a second model and nothing to hit |

## 2. How a stage works

`Shadows` is `lantern_rooms.py` in blocks. You look at the screen from the lamp: x right, y up. From the back: the screen (z 0), the strip you walk on (3 deep, 5 for the boss), the pane, then the house with the cards on rails and the lamp.

- A card has a pin and a few cells. At size 1, 2 or 4 each cell is a square that many blocks wide, that many times as far from the pin. So a card high over its pin goes **up** when it grows.
- A shadow is `shadow_blue` or `shadow_rose` blocks (`PaperBlocks.EdgedShadow`; plain `shadow` for the ledges of the boss) through the whole depth of the strip. Solid for players, enemies and loose bodies.
- A push shows the new outline on the screen for 1.5 s, gray in a white frame, then the shadow changes at once. **Who stands where it comes is set on top of it. What stood on one that goes, falls.**
- While a card of a stage is on its way, the other handles of that stage don't answer.
- The card itself hangs in the house in brown card, at size 1, nearer the lamp the bigger its shadow. From the prompter's box you see room 5's from the side.
- A stage's put-back plate also puts its loose crates back.

## 2a. How you see it

On a stage the camera stands in the house, 17 from the screen, and looks straight at it (docs/CAMERA.md §3b). The whole screen is in the picture; on the big stage it slides with you. Left and right walk you along the strip, forward and back across its depth. **The mouse moves a pointer over the picture, and you look, shoot and click where it is:** to push a handle, put the pointer on its plate from close by and click. In the prompter's box and the lobby you have your own eyes.

The cards on their rails and the lamp hang **behind** the camera, in the back half of the house, or a card would cover its own shadow. You see them from the prompter's box. On a stage a player never sees a card: to them a pair of plates makes a shadow smaller or bigger, and that is all they have to know.

## 2b. What tells you what to do

**Asked for** (james, after 0.2.3): "its also not quite clear whats going on with the shadows and stuff in that side scrolling layer like i wasnt really sure what to do". How is Claude's call. Skipping a room with a lucky item stays possible, and is meant to.

What each stage asks, in a sentence:

| # | It asks |
|---|---|
| 1 | Make the hill's shadow small, stand on it, and make it bigger twice from there: it carries you up to the door |
| 2 | Win the fight; a shadow made small drops whoever and whatever stood on it |
| 3 | Make both small: the wall is your step up onto the tower. From up there make the wall big again, let the tower lift you, and hop onto the wall |
| 5 | Make the chimney small, since it hangs over the plates on the plank. Make the house small, stand on it, and make it big from there: it is the lift |
| 6 | Light the other lamp while the wolf stands at the lit one, and hit the puppy |

What says so, without a wall of text:

- **The line at the top right is the stage's own:** *ride the shadow up to the lit door*, *win the shadow boxing fight*, *get over the wall of shadow*, *have the house carry you up*, *beat Tall Tale*. Until 0.2.4 it said *win the shadow boxing fight* from the door on, in a room with no fight.
- **The first card shows itself.** When the first of the party walks onto stage 1, the hill's shadow goes one size smaller and back by itself, each time with its outline first. Nobody is under it then and nothing can go wrong.
- **A shadow and its plates have one colour:** the first card of a stage is blue, the second rose. The shadow stays black, with a coloured edge round the whole shape and a coloured top where you stand. Its plates are that colour all over, and their sign is the size they make: a small square, a big one.
- **Few words, and big ones:** *smaller* and *bigger* left of the first pair of plates, where nobody who stands at them hides them. Where there are two cards each shadow has its name on it (*wall*, *tower*, *house*, *chimney*), which goes with it as it moves.
- **No move is a race.** Every pair of plates is beside its shadow, in reach from the floor and from on top of the shadow, so you press where you stand and are lifted. Until 0.2.4 rooms 1, 3 and 5 asked you to press on the floor and be on a shadow six blocks away 1.5 s later. The solver's way has no such run left in it.
- **Plates are never behind a shadow by accident.** A shadow sticks out towards the camera and hides what is just outside its edge, so plates keep one or two cells off. The one exception is the plank in room 5, and there it is the puzzle.
- **The outline of what comes is gray in a white frame,** a shadow that isn't there yet. White alone could not be seen on the lit screen.
- **The way out is lit and in the picture:** a brass sill and a lit lintel, the only light on the right wall. The minimap, which stood in front of it, is away while you see from the side.
- **Hints from Claude,** two or three a stage, the last one the answer ([ROOMS_AND_PUZZLES.md](../../ROOMS_AND_PUZZLES.md) §4b).
- **A plate has an outline** when the pointer is on it and you are close enough to press it (CAMERA §3b).

## 3. Rooms

| # | Room | What is there |
|---|---|---|
| 1 | The hill | Solved room 1: one card, one handle, 4 moves |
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
- Whether stage 1 now teaches itself, and whether stages 3 and 5 are clear without a hint (§2b).
- Whether three blocks of depth is enough to fight on in room 2.
- The spare room in `lantern_rooms.py` is not built.
