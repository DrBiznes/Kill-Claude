# The monument and the wool stands

Built 2026-12-27 from the user's ask: *"really improve the monument itself"*, cool wool pedestals with an
animation and fireworks, and a sign that says to left-click the wool. Since 0.2.4 every layer has a monument of its
own: *"the monument in the frontier looks so out of place"*. Layer 1 keeps the garden sundial.

## The monument: what it does (`rooms/style/Monument`)

`Monument.build(site, s, cx, feet, cz, design)` builds it: inside a disc of radius 9 and up to 9 blocks high, facing
south. Its middle is the **corner** of block (cx, cz), so roads four wide (from -2 to 1) meet it evenly. A design is a
class in `style/monument`; it draws on a `Monument.Plan` and says which blocks do what. The work is the same everywhere:

| Part | Empty | What a wool does |
|---|---|---|
| Three sockets, 2x2x2 each | Clear blocks with a stitched outline, the south open | Fills with a giant wool, seen from across the map, with the wing's name on it |
| A bed and a band for each | Something of the design with no colour | Takes the wool's colour, outwards from the socket |
| Twelve hours | Dark or dull | Four light up per wool, with a rising chord |
| The middle | Asleep | **Second wool:** wakes |

So a player always knows where the wools go: three big clear cubes in a row, the same sign, the same show. Nothing a
design builds may wait in a colour some wool turns it into (`MonumentGameTests` catches it), and everything that changes
stays within what a last fight clears.

## Each layer's (`rooms/style/monument`)

| Layer | Design | What it is | What takes the colour | What wakes |
|---|---|---|---|---|
| The Terraces | `Sundial` | A garden sundial with the colour gone out of it, unchanged | Its flower beds bloom | The sun in its ring |
| The Sandbox | `SandMoulds` | Three red sand pies turned out of a bucket, paper flags, a pinwheel on a lolly stick, pale lines raked round them. Unseen lamps in the roofed hall | The raked lines, the flags, the top of each pie | The pinwheel's four colours |
| Cold Storage | `FrozenFountain` | The harbour's fountain, frozen as it ran: a snowed rim, a bowl on a column, three jets of ice falling onto the sockets | Each jet, as stained ice | The crown on the column |
| The Fine Print | `BannerPoles` | The castle's three banner poles in cane and card, glued down by their tabs, with printed banners | Each banner | The finials turn gold |
| The Frontier | `WaterTower` | The station's water tower beside the line: tall splayed legs with a cross, an eight-sided tank of staves with thin iron hoops, a pointed tin roof, the spout swung out over the rail, a ladder. Barrels for the sockets | One thin hoop each, in the wool's colour | Four lanterns under the deck |

## A wool stand (`rooms/style/WoolStand`)

`WoolStand.build(site, s, wing, x, feet, z, front)`: a pedestal under a small roofed gate. The wool turns
slowly over it and the sign hangs right above. It needs a flat 5 by 5, six blocks of air, and three blocks of open
floor in front. It registers the wool itself, so a level needs no other line. Steps, posts and pedestal come from the
branch's own `Look` (`s.look`); the roof tiles, the sign and the gray flower are the same everywhere, so a stand is
recognised in any branch.

## What happens (`rooms/level/show`)

- **Taking a wool**, 3.6 s: the gray flower in the floor gets its colour, the wool comes out of the gate and spins
  up, goes off with fireworks, and flies to whoever took it. Under a low ceiling the fireworks are smaller and have
  no tails, or they hide the room.
- **Placing one**, about 5 s: it flies from the hand and grows into the socket, then the bed, the hours, a beam and
  rockets. 7, 10 and 13 rockets for the first, second and third.
- **Shows are only for the eyes.** The wool counts from the click, so leaving, dying or a crash halfway loses
  nothing. Everything a show changes goes through `LiveSite.set`, so it is put back after the run.
- **Taking the monument away** (the finale does): call `LiveSite.clearMonument()` first. It ends a show that is still
  running and removes the name labels, the only entities the monument leaves standing.
- Fireworks are particles sent to the clients, not rockets: vanilla rockets hurt people near them.

## Clicking

A wool and a socket are `ClickBlock`s. **Either mouse button works, whatever is in the hand**, and the weapon stays quiet
for that press. Before this only right-click worked, and not at all with a weapon that uses right-click, because
in adventure mode vanilla never tells the server about a left click on a block.

## Trying it

- Every world's board in the playground has **Its monument**: a run of that layer that puts you before its monument with
  all three wools won: one is in your hand, and the next comes to it as you place one (`/killclaude run trial monument <map>`).
- `gradlew levelViews -Plevel=<id> -Pviews=monument*` draws it from a player's eyes, from the side and from across the court.
- Playground (`/killclaude run trial wool terraces` behind it), **Play a run** console, **Wool show**: starts a run in front of a wool with the other two already in your
  inventory. Take it, ride the lift behind it back, and place all three.
- `gradlew runRunSelfTest -Pshow=true` does the same with real clicks and saves pictures of each moment in
  `build/room-review/runs/`.
- The water tower's staves and hoops are a block of their own (`tank_stave`, drawn by `art/blocks/tank_stave.py`): vanilla has no thin hoop.
- `gradlew runRunSelfTest -Pshow=monuments` places all three wools in each of these by clicking, rings the bells and checks the monument goes.
