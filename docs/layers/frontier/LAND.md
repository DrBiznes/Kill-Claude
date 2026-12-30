# The Frontier: the land and the town, as built

What stands in the open world of The Frontier, outside its branches and its last fight. The design is [README.md](README.md) (it comes with the layer 4 update's pull request). This page says what was built from it, what was changed, and what is still missing. Code: `rooms/content/frontier`. Where the code says otherwise, the code is right.

x is east, z is south, the turntable is at (0, 0). Ground is y 64, the yard and the canyon floor are 66.

## 1. What is where

| Part | Class | What it is |
|---|---|---|
| The ground, the Rim, the Long Hall, the riverbed | `Frontier`, `Mesa` | Unchanged from the first cut |
| Fins, arches, the Eye, the Spires, the Hat | `Rocks` | Unchanged |
| **Main Street** | `Street` | Fronts with houses behind them, and flats. §2 |
| Stage stop, station, yard, train, mast | `Town` | The stage `engine_gone` takes the block locomotive off the line for the last fight |
| **Shrines,** big chest, chest spots, lost corners | `Places` | §3 |
| **Hitching posts** | `Posts` | §4 |
| **Secrets** | `Hideaways`, `Canyon` | §5 |
| **The trestle,** its stair tower, the Landing | `Canyon` | §6 |
| **What a wool changes** | `Wools` | §7 |
| **Dust storms that wait** | `Storms`, `client/sky/FrontierScene` | §8 |
| Who lives here | `Drifters` | Unchanged |

## 2. Main Street

**Claude's call:** he had only seen a cowboy town in films, so he built the film. A front that is a place has a house behind it. Every other front is a flat, held up from behind by two timbers, and that is the joke you find when you walk round one.

| Side | From the stage stop north |
|---|---|
| West | Hitching rail · road to the corral · Assay (flat) · **General store** · **Bank** (shut; gold on shelves behind bars) · **Saloon** (Last Call's doors) · road to the camp · **Sheriff** · Telegraph (flat) |
| East | **Stage line** · alley · **Hotel** · **Cantina** · Undertaker (flat) · Church (a front, a steeple, and its back in four numbered stacks) · Few-Shot's hall · road to the ranch · **The Lint Trap** (the Drifters' shop, below) |

- **General store:** three stands, the shopkeeper at the back, shelves.
- **Cantina:** the food counter. The wagon at the stage stop is gone.
- **Sheriff's office:** the wanted board is the **weapon shrine**, three machines along the back wall, seen from the street through a wide door.
- Every front has its name on a board on the false front and on a hanging sign over the walk. A hanging sign holds about ten letters to a line; a game test fails if a line is longer.
- **Something to climb:** crates at six fronts, up onto the awnings.
- **Lamps:** sixteen oil lamps along the street. They are dark until the first wool.
- **Grok was here, a little:** *"WELCOM TO TO FRONTEIR"* at the stage stop, and five of the same cactus. Claude's own four stand opposite, to compare. His second Main Street is there too: gray paving straight across the first one beside the bank, through the alley, and behind the bank six gray fronts with their doors, awnings and misspelt names all on the side that faces away.

## 3. Shrines and chests

| Shrine | Where | Notes |
|---|---|---|
| Combat | The corral, (-112, 124) | A round pen of rails on packed earth, a gate at each end |
| Mountain | On top of Boot Hill, (-152, -24), y 97 | Among crosses with jokes on them. The fin's back is a ramp four wide that a horse takes |
| Weapon | The sheriff's office, (-14, 60) | |

Chest spots: 36. The first cut's 34, one under the trestle, one in the east tunnel mouth. Not built: the two on the train's flat car (a car's deck is five wide and a chest spot wants seven) and one in the ranch's hayloft.

## 4. Hitching posts

Nineteen, one at every place (`Posts.ALL`). **Claude's call on how it works:** your horse is always yours. Left alone for five seconds it walks to the nearest post within 48 blocks. When you walk up to any post and your horse is out of sight (28 blocks), it is the one tied up there. Nothing moves during a heat of The Derby.

## 5. Secrets

Two for each move (ROOMS §2d). All six pass `SecretChecks`: out of reach for the fastest double jump, a way back without a move.

| Move | Where | Way back |
|---|---|---|
| Leap | From the water tower's tank (behind the bank, with a ladder) to **the bank's roof,** 18 across | Step off |
| Leap | From the trestle to **the Landing,** 17 across | Step off: 39 down, which the game allows |
| Wall Kick | **The alley** between the stage line and the hotel: up 8 between the walls to a loft with a barred window onto the street | Drop |
| Wall Kick | **A ledge in the Squeeze,** 9 up, with light in it | Drop |
| Slam | **The saloon's cellar hatch,** behind the saloon | Ladder |
| Slam | **A grave on Boot Hill** that sounds hollow | Ladder |

**Changed from the design:** the second Leap went from the Landing down onto the trestle. But the trestle is walked to, so that was no secret. Now the trestle is where you jump from.

## 6. The canyon

- **The trestle** crosses the Long Hall at z -140, 40 above its floor, with rails on it.
- **A stair tower** of five flights stands south of it. That is the way up.
- **The line behind the Rim is not dug.** The west tunnel mouth is boarded up after a few blocks: *"CLOSED. gone to lunch (1887)"*. The east one ends in a small room with a chest spot. **Claude's call:** 230 blocks of dark tunnel were not worth their blocks, and the hand car went with them.
- **The Landing** is a fin out of the east wall at z -165 to -160, its top a block lower than the deck.

## 7. What each wool does

`Wools.placed`, called by the run with the number of wools in. It is also called when a saved run comes back, and then the flood and the whistle do not happen twice (facts `flooded`, `whistled`).

| Wool | What happens |
|---|---|
| First | The mast's first arm goes up and turns green. The street's lamps are lit |
| Second | The second arm. **The flash flood:** ten seconds of rumble at the hall's mouth and a line of chat, then a front of spray runs from the end of the Squeeze down the hall and along the riverbed at 28 blocks a second. Whoever it meets is thrown downstream, off their horse, and not hurt. Behind it the bed fills in four reaches |
| Third | The third arm. The standing train whistles, with smoke |

- **The river** is one block deep, about 1,400 blocks of water. A game test checks that none of it has air beside it.
- **Two fords** of stones, at (86, -58) and (135, -33), a block higher than the bed. They are there before the river is.
- Not built: the one with the boat rowing off in it.

## In real runs

Since 0.2.0-b5 a run's second layer is The Sandbox or The Frontier, by the seed (`Layers.ROUTE`), and its model stands on the hub's sixth worktable (`MiniWorld.ALL`). The Derby and Few-Shot have no rooms and no enemies, so their wool pays a whole branch (`Economy.wool`). With that the layer pays for 81% of what it sells, as The Sandbox does for 82%.

## The Lint Trap and who you fight

- **The Lint Trap** is a room behind its front on Main Street: a counter with the three shelves, Pocket Fluff behind it on a step, hats on pegs. It sells **Quick Draw** ([LOCALS.md](../../LOCALS.md) §4): your first hit after 3 seconds without one deals 60% more. **Claude's call:** Rare, not Uncommon as first proposed, because every shop special is Rare and costs the same; and it counts hits, not shots fired, so a miss costs you nothing.
- **The cast** is the design's list (`Cast.LISTS`): Token, Cursor, Ping, Spinner, Speculator, Linter, Daemon, Legacy. No Kite, which lives only in The Sandbox. 
- **Nothing fights in the open land** outside the corral's combat shrine and the finale, as in every other world. The enemies come in the shrine, the branches and the Express.
- **Deadlock** is the layer's own enemy, the design's Quickdraw under another name, because the shop's item is Quick Draw ([ENEMIES.md](../../ENEMIES.md)). It stands still with a white line to you for 1.2 seconds and fires once; hit it first and it fumbles. With it a run draws eight of nine.
- Playground: **Next wool** on The Frontier's page (in a run started with *Play it*) does what the next wool does: lamps, then the flood, then the whistle. The weather button brings a dust storm. **The Lint Trap** on the LOCALS page starts a run at the shop.

## 8. Sky and storms

- **Sky** (`FrontierScene`): a dome of its own, orange low towards the sun, rose away from it, violet overhead. The sun is a pale disc placed so that from the middle of the yard it stands in the Eye. Evening light on everything the sky reaches.
- **Dust storms** follow from the world's clock (`Weather.DUST`), so a party sees the same one and nothing is sent for it.
- **A storm waits** while a fight, a heat or a round is on. The server says so every two seconds (`StormHoldPayload`), and a storm dies down within three seconds.
- **Changed from the design:** at its thickest you see about 30 blocks, not 14. SKIES §1 says weather hides no landmark you find your way by, and at 14 the next front was gone.
- The playground's Weather switch works on it.

## 9. Not known

- Nobody has walked any of it. Robots have not either.
- Whether a horse finds its way to a post round a building, or stands against a wall.
- How the flood looks. It is particles and a push; it was never seen in a client.
- Frame rate of the sky and the dust on a real graphics card.

## For the detail pass

- Main Street, both sides: the walls are plain planks. Trim, shutters, a second colour. Keep the doorways of the store (-7, 122), the cantina (7, 129 to 131), the sheriff (-7, 59 to 61) and the saloon clear.
- Backs of the flats (x 8 to 12 and -12 to -8): bare timbers. Paint pots, a ladder. Chest spots stand behind some: keep three blocks round each.
- The corral (-112, 124): bare earth. A trough, hay. Keep the inside of the rails flat.
- Under the trestle (x -18 to 62, z -142 to -134): the bents are single posts. Cross braces. Keep the road at x 18 to 26 clear.
- The trestle's east room (56 to 62, 107, -143 to -136): empty but for a barrel.
- Boot Hill's top (-152, 97, -24): five crosses. More, and a fence. Keep the cracked lid at (-153 to -151, 96, -30 to -28).
- The stage stop (0, 172): the coach is a box.
