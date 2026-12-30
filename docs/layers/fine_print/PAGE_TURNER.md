# The Page Turner, as built

What stands in the game, and what differs from the design in [README §4c](README.md). Everything here is **Claude's call**. The rules of a page room are there, the engine is §5 there and `physics/page`.

**Where it is:** a branch of The Fine Print, behind the flap door in the east. On the playground's page FINE PRINT BRANCHES. The code is `rooms/content/fine_print/hidden/page_turner`, the boss is `enemy/boss/StaplerEntity`.

![A puzzle, the fight on a page, and The Stapler](pictures/page_turner.jpg)

## 1. The building

Five open books stand in a row on a shelf, with an aisle past them. The walls over your head are the backs of other books, none of them red, because red turns pages. The aisle is walled off beside each book: you go in at the south end of its rim and out through the door in the middle.

| # | Room | What it is |
|---|---|---|
| 1 | **One leaf, one parcel** | As solved |
| 2 | **Marginal gains** | A fight on a book 20 long, without a fold between the pages. They come in along the margins. Whoever comes over with the page takes 6 damage and is slow for two seconds |
| 3 | **The long way round** | As solved |
| 4 | **A slow chapter** | An armchair, a lamp and supplies |
| 5 | **Two parcels** | As solved. Its door is in the west |
| 6 | **The Stapler** | A book 30 long |

- **A room is 42 high.** A person is thrown nearly 20 blocks up, a parcel on the edge of a leaf nearly 40. Under a ceiling of 27 a parcel got stuck in it.
- **A golden door opens and shuts with the parcels,** as on paper, or a parcel that only passes over the gold would let you skip half the room. Once somebody has gone out through it, it stays open for everybody.
- **Claude and pets never block a page.** If they would land in a pop-up, they step onto the rim first. A player in that place still stops the page, and the place blinks.
- **The books are laid when somebody comes near** and taken away when nobody is, as a leaf is a physics body (`Books`).

## 2. Changes to the design

- **Room 4 has no puzzle.** The one in the design needs two leaves in a book, and the engine has one. It is still wanted: it is where you would find out that a pressed crate still weighs.
- **There is no ink at the edge** of the fight's book. Landing hard does the same job.

## 3. The Stapler

450 health over three rounds, and it takes damage only on its back.

| Attack | Warning | What it does |
|---|---|---|
| **Bite** | 1.0 s, white disc | Leaps up to 14 blocks, 5 damage within 2.4. **On the leaf it is stuck for 3 s** |
| **Strip** | 0.8 s, five lines | Staples in a fan, 2.4, with room between them |
| **Clack** | 1.0 s, disc | Slams shut twice, 2.4 within 8. A jump clears both |
| **Tab**, round 3 | 2.0 s | Turns the page itself |

- **Turn the page while it is stuck** and it lies on its back for 6 s. Not stuck, it is thrown like you and lands on its feet.
- **The thick page is the leaf.** On the bare page and on the rims its bite doesn't hold.
- **After a turn the red rests for 4 s,** or holding the button down would beat it.
- **Every other attack is a bite,** so there is always a next chance.
- **From round 2 its staples stay** as low posts, nine at most. One through the leaf sticks out on both sides, so it is there whichever way the page lies.
- **If you turn the page while you stand on it, you go over with it.** Whether that is the fun of it or a nuisance is the first thing to ask.

## 4. What is known

- **A robot** solved the three puzzles by the solver's steps, won the fight, turned the page on The Stapler once by the rules, and won all three rounds. After the first round it was knocked open for it.
- **No person has played it.** Not known: whether a fight on a page is readable, whether six seconds are enough after the walk over the fold, how it is with friends, and whether three puzzles in one branch are too many.
- **Ideas for later:** the two-leaf puzzle in room 4, a spare room from `page_rooms.py` as a second version of rooms 3 and 5, and something to find on the shelves.
