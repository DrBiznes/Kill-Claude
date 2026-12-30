# The Sandbox's two big branches

The buildings on the map: The Hourglass on the tall spot, The Toy Boat on the wide one. **Decided:** the two ideas (README §4). **Claude's call:** everything below. A robot has played both from the door to the wool. No person has.

**Try them:** the board **THE SANDBOX: BRANCHES** in the playground, *from its door* or *the boss*. Everyone who is there comes along. [Pictures](pictures/branches.jpg).

| | The Hourglass | The Toy Boat |
|---|---|---|
| **What is new** | The floor runs out | The deck tips to the heavier side |
| **So you** | Hit wheels to choose how high the floor is, for you and for them | Choose where the low side is, and get what slides there overboard |
| **Kind** | Fight | Fight with physics |
| **Boss** | The Egg Timer: stuck in the neck when it stands on the ring as the sand goes | The Skipper: open when it slides into the mast |
| **Wool** | white | blue |
| **Code** | `Hourglass` (the building), `HourglassSand` (what happens), the sand in `rooms/sand` (ROOM_KIT §4i) | `ToyBoat`, `BoatDecks`, `BoatTrunks`, the decks in `physics/deck` (ROOM_KIT §4j) |

**The bosses are built by their own thread.** Until they are in, three waves fight in their rooms, and the boss's idea is only taught, not needed. Neither branch lends a move: a walk and a jump get through both.

## 1. The Hourglass

| Room | What happens |
|---|---|
| **The well** | Nothing to fight. You stand on sand, hit a wheel and go down with it. At the bottom a second wheel fills the well, and the sand carries you up through the ceiling |
| **The lower glass** | Three waves. The sand comes, stays four seconds and runs out over 17. Low wheels fill it, high ones empty it. Turrets sit in bays you reach while it is high. A bay is open to the middle: wood only outside the glass (0.2.1: they were shut boxes) |
| **The figure** | The fight is won and a stone figure falls on the ring over the neck. Turn a high wheel: the sand goes, the figure sticks in the neck, and that opens the way out. **This is what opens the boss** |
| **The stair** | Outside, round the waist, with a view of the whole layer. **Nothing to fight** (james, 2026-12-30: "you should just walk right up to the egg timer fight"; flyers came here before). A supply halfway. A fall puts you back on it |
| **The upper glass** | The last fight, on sand ten blocks deep, with two wheels |
| **The wool** | On a platform behind the glass, in sight during the whole fight. A line takes you down towards the castle |

## 2. The Toy Boat

| Room | What happens |
|---|---|
| **Steerage** | Nothing to fight. **Three trunks, one rope.** The floor sends all three to the side you stand on, and two belong on the yellow marks in the south, one in the north. A wheel over each lane ties its trunk to the floor: tie the odd one in the north, then walk south. All three on gold opens the door |
| **The hold** | Three waves. **Powder kegs** fall out of three hatches on the line the floor turns about, fuses lit, and roll to the low side. A fuse burns 8 to 11 seconds, twice TNT's: tip the keg into the gutter, where it does nothing, or under the Tokens, whom it hurts more (at least 24, or two fifths of their health; you lose 3 hearts within 3.5 blocks). It ticks faster as it runs out and a red ring shows its reach for the last second and a half. One that went off or overboard drops again. Fuses burn only during the fight. Whoever slides into the gutter is out |
| **The lashing** | **Three trunks, two ropes, and a floor that rocks by itself.** One belongs in the north, one in the south, and one in the middle, where nothing stops it: turn its wheel as it slides by. A third rope lets go of the first. **This is what opens the boss** |
| **The bow** | A stair up, and a cabin with a supply and windows on the deck. Safe until you step out |
| **The main deck** | The last fight: 37 by 21, open edges, one mast. A Token that goes overboard counts as beaten, a player is put back on the deck and loses 3 |
| **The wool** | On the stern, behind the glass. The deck lies still once it is won. A line takes you down |

**Decided** (james, playtest of 2026-12-27): no room only to teach that the floor tips, harder rooms before the boss, and fewer tips in the chat. The boat says nothing in the chat before its boss now; each room with trunks has one sign.

**Decided** (james, playtest of 2026-12-28): the trunks' places are **goal marks** (ROOM_KIT §4m), not brass. A **rope hangs from each wheel to its trunk**, slack while the wheel holds nothing and tight once it does. The hold got powder kegs for its plain barrels ("tnt that you want to slide off [...] with a higher explosion timer", `BoatKegs`). An enemy of the hold's fight that turns up in another room below deck is put back in the hold.

**The numbers** are in `ToyBoat.STOWAGE` and `LASHING`: which side each trunk belongs on, how many ropes, how far the floor rocks. What the trunks do is `BoatTrunks`. A trunk for the middle counts if its wheel is turned while it is within 1.1 blocks. Any weapon turns a wheel from any distance, and the wheel turns again after a second. A robot needed one try for each; how long people puzzle over them is not known.

**Measured by the robot:** standing five blocks from the middle tips the deck by about 12 degrees in a second and a half, and you slide two blocks in the next second. A walk is faster than that, sneaking holds on. On the cloud machine the server needed 15 to 21 ms a tick with eight bodies about.

## 3. For a party

- A deck asks where the whole party stands: four on one side tip it no further than one does, two and two keep it level. Enemies and barrels weigh little.
- Any one player can turn any wheel, for everybody. Whoever is under the sand when it rises is lifted.
- Every fight that shuts a door gathers the party first.
- A branch for one: no plate that needs a second pair of feet.

## 4. What a run remembers

The fights that are won, and three facts: `progress/hourglass_figure` (the figure sticks, the way out is open, the well is full) and `progress/boat_hold_in` and `progress/boat_trunk` (the doors behind the two rooms with trunks are open). Sand, decks, barrels and trunks stand as they were built. **Not tried yet:** leaving a run in the middle of one and coming back, because no saved run goes to The Sandbox.

## 5. For the director

| | |
|---|---|
| **Sees** | One sentence for each in `SandboxLayer`. About five minutes each. **Proposed** events: figure stuck, trunks home, overboard (who, and who shoved) |
| **Can choose** | **Proposed:** in the Hourglass how long the sand stays (`STAYS`), on the boat a swell of a few degrees (`TippingDeck.swell`) |
| **Never here** | Low gravity on the sand or on a deck. No knockback card on the main deck |
| **Spots** | The landing at the Hourglass's waist, the boat's cabin |
| **Moments** | Going down in the well, a teammate overboard. He already says a line when a wheel of the Hourglass is waiting |
| **Without him** | All of it runs as built |

## 6. For the detail pass

- The Hourglass, the well's walls (-92, 50 to 66, -56): bare rings. Scratched tally marks would suit it. Leave the wheels' plates free.
- The Hourglass, the foot (radius 23, 67 to 74): plain panels on the sides away from the door.
- The Toy Boat, the hold's side walls (70 to 84, 74 to 76): empty between the portholes. Nets and ropes, nothing that sticks out: the floor needs the room.
- The Toy Boat, the cabin (102 to 111, 83, -50): a chart table and a small ship's wheel nobody takes for one that can be turned.
- The Toy Boat, the sand round the hull: a wave pushed up in front of the bow, no higher than 67.
- **Don't touch:** anything within two blocks of a deck, above or below; the glass; the gutters.
