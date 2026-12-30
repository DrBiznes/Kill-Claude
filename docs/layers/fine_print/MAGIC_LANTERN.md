# The Magic Lantern, as built

The design is [README §4b](README.md). This page says how the branch stands in the game and where it left the design. Code: `rooms/content/fine_print/built/magic_lantern`, the boss in `enemy/boss/TallTaleEntity`, the blocks in `rooms/content/fine_print/PaperBlocks`.

**Where it is:** a branch of The Fine Print, with its own place in the land. On the playground's page FINE PRINT BRANCHES, and in every trial run of the world. No real run draws the world yet.

**Checked:** `levelViews` finds every spot reachable, given that the three solved rooms have a way through (the level says so with `site.link`, since no drawing of it shows a card moving). A robot (`runRunSelfTest -Pboss=branch/magic_lantern`) makes the solver's moves in rooms 1, 3 and 5 and is where the model puts it after each. It does not walk between handles. **No person has played it.**

## 1. Changes to the design (Claude's call)

| Design | Built | Why |
|---|---|---|
| A tall house | **A long house that climbs:** six stages in a row, each a step higher | The way out of a solved room is high on its right wall. That height is the next room's floor, so the house rises by itself, and from outside it is stairs of black card with a lens and a crooked chimney on the last block |
| The card moves after 1.0 s | **1.5 s** | Room 1 asks you to get from the handle onto a shadow 6 away and 2 up in that time. A second was the solver's guess. This is a thing to try |
| A handle works both ways | **A handle is two plates,** one over the other: a small square for smaller, a big one for bigger | One block that does two things needs a rule for which. Two plates need none |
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

On a stage the camera stands in the house, 15 from the screen, and looks straight at it (docs/CAMERA.md §3b). The whole screen is in the picture; on the big stage it slides with you. Left and right walk you along the strip, forward and back across its depth. The mouse turns you as always: to push a handle you face the screen and click its plate. In the prompter's box and the lobby you have your own eyes.

The cards on their rails and the lamp hang **behind** the camera, in the back half of the house, or a card would cover its own shadow. You see them from the prompter's box, and when you turn round on the strip in first person you would, but you are never in first person there.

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

- The side camera: a robot's client has it and its pictures are right. How it is to walk, aim and fight with it, nobody knows yet. A way to switch it off is not built.
- Whether 1.5 s is right, and whether three blocks of depth is enough to fight on in room 2.
- The spare room in `lantern_rooms.py` is not built.
