# The monument and the wool stands

Built 2026-12-27 from the user's ask: *"really improve the monument itself"*, cool wool pedestals with an
animation and fireworks, and a sign that says to left-click the wool. The look follows
the layer 1 design language (a garden sundial with the colour gone out of it).

## The monument (`rooms/style/Monument`)

`Monument.build(site, s, cx, feet, cz)` builds all of it: a disc of radius 9 and up to 9 blocks high, facing
south. Its middle is the **corner** of block (cx, cz), so roads four wide (from -2 to 1) meet it evenly on all four sides.

| Part | Empty | What a wool does |
|---|---|---|
| Three sockets, 2x2x2 each | Clear blocks with a stitched outline | Fills with a giant wool, seen from across the map, with the wing's name on it |
| Flower beds round it | Gray soil and dead coral | Bloom outwards from the socket in the wool's colour |
| Twelve hour marks in the rim | Dark | Four light up per wool, with a rising chord |
| The sun in its ring | Black and gray | **Second wool:** turns gold and lights up |

Which bed belongs to which socket: left is the south-west, right the south-east. The middle one has
both northern beds and the edge of the dial.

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

- Playground (`/killclaude run trial wool terraces` behind it), **Play a run** console, **Wool show**: starts a run in front of a wool with the other two already in your
  inventory. Take it, ride the lift behind it back, and place all three.
- `gradlew runRunSelfTest -Pshow=true` does the same with real clicks and saves pictures of each moment in
  `build/room-review/runs/`.
