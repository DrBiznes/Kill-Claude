# The seven branch entrances (v0.1)

Written 2026-12-27. They stand on [The Terraces](TERRAIN.md), in the look each branch has inside (`rooms/style/Looks.java`,
[STORY.md](../../STORY.md) §5e). Built in `rooms/content/onboarding/BranchFronts.java`, one method each.

**The rule:** you can name the branch from its outline before you can read a sign.

| Branch | Building | Outline | Lift, or door |
|---|---|---|---|
| Moving Parts | A garden station, a train at its platform, a tunnel into the cliff | Clock tower | Under the tower |
| Containment | A round toy wall and a play castle | Pointed towers in a ring | In the castle |
| Load Test | A timber warehouse, a quay and a cargo boat | One big roof and a crane | Middle of the floor |
| Line of Sight | An observatory with its back in the cliff | Copper dome and a telescope | Under the dome |
| The Drop Tower | A fairground arch, two booths and a carousel in front of the tower | The tower, with its flags | The tower's own door |
| The Clock Tower | A brick path to its door | A square clock case with four dials and a green roof, on a round tower | The tower's own door |
| The Playhouse | Boards between tulips and lamps | A round white theatre with dark timbers, a thatched roof round an eye of glass, a flag | The gate, with a red carpet behind it |
| The Firework Shed | A bamboo shed with paper windows, small rockets by the door | One huge rocket through the roof | Under the rocket |
| The Greenhouse | A flower pergola, a potting shed and a watering can in front of the dome | The dome | The dome's own door |

## How the doors join

- A slot is named after its branch. Its door, label, arrival and portal are all `gate_<branch>`.
- The Firework Shed is a themed set's (ROOMS §3c) and has a file of its own, `ShedFront`. It is open in some runs and shut in others, like the rest.
- The sealed branches have the same glass lift car in the building as in the branch's lobby, in the same materials.
- A branch that is not in this run keeps its building, lights and yard. Only the door stays shut, with the label the run gives it.
- You come back out four blocks in front of the door, facing away from it.

## What every front has

- **Claude's own sign** on a board by the path, a lesson number and a cheerful line, with a work order on gray over the end of it.
- **One renovated patch**: gray concrete, one cold lamp and a second work order. The scaffolding by it is Claude's own work in progress (STORY §3a).
- **The smile**, somewhere on the station's tunnel, the fort, the warehouse gable, the observatory's sky, the fairground arch
  or the potting shed's gable.

## Look at it quickly

`gradlew levelViews -Plevel=terraces '-Pviews=front_*'` draws pictures without a game in about half a minute and runs the level's checks.
Signs and entities are missing from them. For the real thing: `gradlew roomShots -Proom=level:terraces/front_station`.
