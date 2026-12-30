# The Firework Shed

The first themed set of combat rooms (ROOMS §3c). A branch from it is laid out anew from a seed. **On The Terraces it takes turns with the six handmade branches.** james: "pretty fun" (2026-12-27).
Everything here is **Claude's call**. What every set has to follow: [sets/README.md](../../sets/README.md).

## 1. What it is

The workshop where Claude made fireworks for a birthday and never stopped: bamboo, cream floors, paper windows. It belongs to The Terraces' garden, and it is sealed and plain inside (ROOM_KIT §3c).

**The twist: powder kegs.** Hit one and it goes off a second later, hurts what is near and sets off the next keg. A blow up close also bats it away, about eight blocks, so you can send it where you want it. Hit roughly toward a paper wall within seventeen blocks, it flies right there. Every starting weapon can
do it. Between fights the kegs come back, and a keg beside a paper wall tears it open. Numbers: `combat/keg/KegTuning`.

| Role | Rooms today | What is special |
|---|---|---|
| First, always | `fuse_room` | A paper wall and three kegs, no enemies. It teaches the twist |
| Fight, three of six | `packing_floor` | A wide floor with tables across it, a keg on both sides |
| | `drying_loft` | Two floors open in the middle, kegs along the upper edge |
| | `mixing_bowl` | A round room with a sunken floor: what falls in goes off among them |
| | `test_range` | A long lane with low walls, and something that shoots down it |
| | `chimney_hall` | A chimney fills the middle: nobody sees what comes round it. The way out is up on a terrace |
| | `rocket_rack` | A trench across the room, two bridges. A keg at the edge sends enemies down, and that beats them. You lose a heart and a half and come back up |
| Breather, one of two | `paper_store` | Supplies, and Tokens behind a paper wall |
| | `fuse_gallery` | Eight kegs in a row to a paper wall. Light the first and watch |
| Before the boss, always | `last_shelf` | Supplies |
| Boss, one of two | `proving_ground` | The Party Popper ([BOSSES.md](../../BOSSES.md) §17): bring kegs to it |
| | `round_yard` | The Catherine Wheel ([BOSSES.md](../../BOSSES.md) §18): time a keg as it rolls by |

Twelve rooms with the bosses'. A branch has seven of them.

## 2. How a layout is made

`rooms/sets/Layout`. The seed picks rooms, their order, whether each is mirrored, and the joint between two rooms: straight on, a passage, a corner, a longer corner that gets past a wide room, stairs up or down. It places them one after another and takes
another joint where two would touch. A fight's strength comes from its place in the branch (`RoomSet.strengths`), not from the room.

- **One layout is held at a time** (`Layouts`), so new ones don't fill the memory. `Levels.get("firework_shed")` gives the held one, and `firework_shed:<seed>` builds one for a look.
- **Building runs off the server thread.** The blocks replace the last layout's when the run is made.
- **New layout** never starts or ends its fights with the same room as the last one, and never has the same boss.

**In a run** the layout follows from the run's seed alone (`Layouts.ofRun`), so a save needs nothing more, unless a room was added to the set since. A new run without a seed of its own takes one whose layout starts and ends with other fights and
has another boss than the last (`Layouts.seedForRun`). Kegs are not saved: they are set up again. Torn paper walls are a fact and stay open.

**Its door** is on the doorstep, on the edge of the clouds to the right of where you arrive (`ShedFront`): a paper-windowed shed with one oversized rocket through its roof, and the lift under the rocket. A run opens three of the seven doors there. When this one is shut, the shed stands there all the same.

**In the finale** neither of its bosses comes to help yet (BOSSES §15): the friend from the other branch comes twice.

**In a party:** the same door and fight rules as every branch (PLAYING_TOGETHER). A keg hurts whoever stands in its ring, for little.

**For the live director:** `RoomSet.says` names the two things he may change in a fight: a keg delivered beside somebody, and damp fuses for a while. Neither is built.

## 3. Adding a room

1. Write it as a method on a `Piece`, in `rooms/content/onboarding/hidden/firework/FireworkShed`. Its doorway is at `(0, 1, 0)` and it goes north; the first free row is z −5. Call `enter`, `exit`, then `fight`, `keg` and `plug`.
2. Add it to the list of its role in `SET`. The shuffler does the rest.
3. No bodies, chests, ziplines, launch pads or lifts yet: `Layout` refuses them, because it can't turn them.
4. Look at it with `./gradlew levelViews -Plevel=firework_shed:<seed>`, then run the checks below. A layout that fails is a bug in a room or a joint. Mend that, don't skip the seed.

| Check | Command |
|---|---|
| Layouts without a game: every level check on each (12 by default) | `KC_LAYOUTS=300 ./gradlew runGameTestServer` |
| A robot from door to wool, boss included | `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=sets KC_LAYOUTS=8 scripts/cloud-client.sh` |
