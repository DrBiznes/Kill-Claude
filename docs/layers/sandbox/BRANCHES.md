# The Sandbox's two big branches

The buildings on the map: The Hourglass on the tall spot, The Toy Boat on the wide one. **Decided:** the two ideas (README §4). **Claude's call:** everything below. A robot has played both from the door to the wool. No person has.

**Try them:** the board **THE SANDBOX** in the playground, *from its door* or *the last fight*. Everyone who is there comes along. [Pictures](pictures/branches.jpg).

| | The Hourglass | The Toy Boat |
|---|---|---|
| **What is new** | The floor runs out | The deck tips to the heavier side |
| **So you** | Hit wheels to choose how high the floor is, for you and for them | Choose where the low side is, and get what slides there overboard |
| **Kind** | Fight | Fight with physics |
| **Boss** | The Egg Timer: stuck in the neck when it stands on the ring as the sand goes | The Skipper: open when it slides into the mast |
| **Wool** | white | blue |
| **Code** | `Hourglass` (the building), `HourglassSand` (what happens), the sand in `rooms/sand` (ROOM_KIT §4i) | `ToyBoat`, `BoatDecks`, the decks in `physics/deck` (ROOM_KIT §4j) |

**The bosses are built by their own thread.** Until they are in, three waves fight in their rooms, and the boss's idea is only taught, not needed. Neither branch lends a move: a walk and a jump get through both.

## 1. The Hourglass

| Room | What happens |
|---|---|
| **The well** | Nothing to fight. You stand on sand, hit a wheel and go down with it. At the bottom a second wheel fills the well, and the sand carries you up through the ceiling |
| **The lower glass** | Three waves. The sand comes, stays four seconds and runs out over 17. Low wheels fill it, high ones empty it. Turrets sit in bays you reach while it is high |
| **The figure** | The fight is won and a stone figure falls on the ring over the neck. Turn a high wheel: the sand goes, the figure sticks in the neck, and that opens the way out. **This is what opens the boss** |
| **The stair** | Outside, round the waist, with flyers and a view of the whole layer. A supply halfway. A fall puts you back on it |
| **The upper glass** | The last fight, on sand ten blocks deep, with two wheels |
| **The wool** | On a platform behind the glass, in sight during the whole fight. A line takes you down towards the castle |

## 2. The Toy Boat

| Room | What happens |
|---|---|
| **Steerage** | Nothing to fight. The floor rocks by itself, and tips under you as soon as you are on it. Something lashed to the middle sends you round one side |
| **The hold** | Three waves. Barrels fall out of three hatches on the line the floor turns about, and roll to the low side. Whoever slides into the gutter is out |
| **The trunk** | Stand on the brass side and a heavy trunk slides against the buffer there. That opens the door. **This is what opens the boss** |
| **The bow** | A stair up, and a cabin with a supply and windows on the deck. Safe until you step out |
| **The main deck** | The last fight: 37 by 21, open edges, one mast. A Token that goes overboard counts as beaten, a player is put back on the deck and loses 3 |
| **The wool** | On the stern, behind the glass. The deck lies still once it is won. A line takes you down |

**Measured by the robot:** standing five blocks from the middle tips the deck by about 12 degrees in a second and a half, and you slide two blocks in the next second. A walk is faster than that, sneaking holds on. On the cloud machine the server needed 15 to 21 ms a tick with eight bodies about.

## 3. For a party

- A deck asks where the whole party stands: four on one side tip it no further than one does, two and two keep it level. Enemies and barrels weigh little.
- Any one player can turn any wheel, for everybody. Whoever is under the sand when it rises is lifted.
- Every fight that shuts a door gathers the party first.
- A branch for one: no plate that needs a second pair of feet.

## 4. What a run remembers

The fights that are won, and two facts: `progress/hourglass_figure` (the figure sticks, the way out is open, the well is full) and `progress/boat_trunk` (the trunk's door is open). Sand, decks, barrels and the trunk itself stand as they were built. **Not tried yet:** leaving a run in the middle of one and coming back, because no saved run goes to The Sandbox.

## 5. For the director

| | |
|---|---|
| **Sees** | One sentence for each in `SandboxLayer`. About five minutes each. **Proposed** events: figure stuck, trunk home, overboard (who, and who shoved) |
| **Can choose** | **Proposed:** in the Hourglass how long the sand stays (`STAYS`), on the boat a swell of a few degrees (`TippingDeck.swell`) |
| **Never here** | Low gravity on the sand or on a deck. No knockback card on the main deck |
| **Spots** | The landing at the Hourglass's waist, the boat's cabin |
| **Moments** | Going down in the well, a teammate overboard. He already says a line when a wheel or the trunk is waiting |
| **Without him** | All of it runs as built |

## 6. For the detail pass

- The Hourglass, the well's walls (-92, 50 to 66, -56): bare rings. Scratched tally marks would suit it. Leave the wheels' plates free.
- The Hourglass, the foot (radius 23, 67 to 74): plain panels on the sides away from the door.
- The Toy Boat, the hold's side walls (70 to 85, 74 to 76): empty between the portholes. Nets and ropes, nothing that sticks out: the floor needs the room.
- The Toy Boat, the cabin (102 to 111, 83, -50): a chart table and a small ship's wheel nobody takes for one of the Hourglass's.
- The Toy Boat, the sand round the hull: a wave pushed up in front of the bow, no higher than 67.
- **Don't touch:** anything within two blocks of a deck, above or below; the glass; the gutters.
