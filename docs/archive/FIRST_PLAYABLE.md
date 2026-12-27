# First Playable: Layer 1 (v0.2)

> **History.** The build spec for the version james played in playtest one (2026-12-27): two maps, the Plateau and
> the Campus, and six wings. Both maps are being replaced by one. The current brief for layer 1 is
> [../layers/onboarding/README.md](../layers/onboarding/README.md). Code comments that say "FIRST_PLAYABLE §n" mean this file.

Written 2026-12-25 from the user's ask: a basic single-layer version of the game to run through a
few times, levels first, with variations, plus items and weapons. This is the build spec for
**M2b** (TECH §9). Level rules are in [ROOMS_AND_PUZZLES.md](../ROOMS_AND_PUZZLES.md) §2, the building
method in [ROOM_KIT.md](../ROOM_KIT.md). Names and numbers are first guesses.

> **Status 2026-12-25: built and robot-tested, not yet played by a person.** Both maps, all six
> wings, the run loop and the exam exist. Start one from the white **Play a run** console in the
> playground. §8 lists what differs from this spec, and what to look for in the first playtest.

## 1. What you play

1. Press **Start layer** in the playground. Pick a starting set (they exist: Blade, Revolver, Spark
   Wand, Chakram).
2. You arrive in Onboarding, on one of its **two maps**, with three of its wings open.
3. Clear any two wings and bring their wool to the monument. The first wool opens the big chest,
   which grants Slam, Wall Kick or Leap.
4. The second wool starts the **final exam**, a stand-in for the Guardian.
5. Win or wipe, you see your time and what you found, with buttons for **New seed** and **Same seed**.

Target: 12 minutes on the Plateau, 15 on the Campus. Playable solo and with a party of up to 4.

**What changes between runs:** the map (never the same one twice in a row), the wings on offer,
alternate rooms where they exist, live points of interest, chest contents, and which move the big
chest holds. With the pool below that is 4 sets of wings on the Plateau and 16 on the Campus.

## 2. The two maps

Both are Onboarding: same style (ROOM_KIT §2d), same story, same wing pool.

### 2a. The Plateau (hub layer)

- A clean lab built on top of a plateau far too high to leave. About 120 across, bounded by the drop.
- **Big idea:** the lab is cut open. A round shaft runs down the middle of the plateau, and you see
  the lab floors stacked inside the rock below you.
- The monument stands on a glass floor over the shaft. Three lifts at its rim go down to the wings.
- **First wool:** a drawbridge lowers to a ledge with the big chest. **Second wool:** the glass floor
  opens into the ring where the final exam is fought.
- **Physics set piece:** the drawbridge.

### 2b. The Campus (open layer)

- The same lab as a whole facility: a 256 × 256 high valley of moss, pale rock and white buildings,
  walled in by cliffs, with a drop on one side.
- **Centrepiece: the Host Tower.** About 90 high, white and curved, with a huge screen near the top
  showing Claude's simple face. It looks out over everything. You can climb it.

| Host Tower part | Opens | Holds |
|---|---|---|
| Atrium | From the start | Monument, shop spot, Reroll Shrine |
| Middle floors | First wool | Big chest, a balcony with a zipline across the valley |
| Crown | Second wool | The final exam, fought on the roof under the screen |

- **Four wing sites**, three open per run: two buildings and two cave mouths.

| Site | Kind | Look |
|---|---|---|
| **The Drop Tower** | Building wing | A tall open test rig, like a launch gantry |
| **The Greenhouse** | Building wing | An enormous glass dome with the plants winning |
| **The Freight Shaft** | Cave mouth | A mine cage in a cliff under a rusted crane |
| **The Storm Drain** | Cave mouth | A round concrete outfall at the end of a dry riverbed |

- **Between them:** 10 points of interest, about 6 live per run (chests, camps, a shrine, a secret
  each way), and 3 travel pieces: a zipline, a launch pad and a shuttle over the riverbed.
- **Physics set piece:** the freight crane, swinging a container you can ride.

## 3. The wing pool

Sealed wings can appear on either map. Building wings only stand on the Campus.
Every wing follows introduce → practise → twist → exam (ROOMS §4a).

| Wing | Kind | Rooms | Needs that isn't built |
|---|---|---|---|
| **Moving Parts** | Parkour, sealed | A slow shuttle over a drop → a turntable with gaps → lifts out of step with Cursors shooting → a climb up a shaft of all three | Nothing: shuttle, lift and turntable run today |
| **Containment** | Combat, sealed | Tokens in a pit arena → pillars and one Spinner → a two-level room with Cursors above → a sealed test chamber: three waves ending in an elite | An elite version of an existing enemy (size, colour, more HP) |
| **Load Test** | Physics puzzle, sealed | *Seesaw* → *Domino* → *Barge* → a tilting floor you balance with crates while Tokens climb on (ROOMS §5a) | `PlayerPush` |
| **Line of Sight** | Idea, sealed | Find the Hookshot, cross one gap → swing between anchors → grapple a moving platform → a room whose floor falls away | The Hookshot item |
| **The Drop Tower** | Parkour and combat, building | Base hall → inside of the gantry → a windy outside ledge → the top. Exit: dive into the pool at the foot | Nothing |
| **The Greenhouse** | Puzzle with a fight, building | Learn a sluice valve → raise water to float across → drain it to reach a door while enemies trickle in → flood the dome to the top | A water-level controller (stamped stages) |

- A wing joins the pool when it reaches `valid` and what it needs is merged. Three finished sealed
  wings are enough for the first version on the Plateau.
- The two wings that need nothing new are built first.

## 4. The final exam (stand-in Guardian)

The Tutorial (COMBAT §4) needs its own model, so until the user has Blockbench open:

- three announced waves of existing enemies, then two elites at once;
- each wave uses one lesson from a wing the party finished: platforms, height, or loose cover;
- Claude announces every wave before it comes, on an authored sign or chat line, which keeps the
  Guardian's joke alive.

**No new enemy species in this slice.** Token, Cursor and Spinner only, plus elite versions.

## 5. What it needs from other work

Each part has a fallback, so nothing waits for anything else.

| Work | Needed for the first playable | Until it lands |
|---|---|---|
| **Levels** | Everything in §2–§4, the run loop, Pacer v0 (waves, need-based health and ammo), `PlayerPush` | — |
| **Items** | **Hookshot.** Hotfix and Patch (healing). Heart Container and Heart Piece. 3 accessories. About 10 simple passive items from COMBAT §3. Tokens as currency. **Built 2026-12-25, awaiting playtest** ([m2b/items.md](../m2b/items.md)) | Chests give weapons, spells, vanilla food and ammo, which exist |
| **Weapons and gun modifiers** | A loot tier for every weapon, gun build and spell item we have, so chests and the Reroll Shrine can roll by layer. Token Stream. Tuning for longer ranges on the Campus. **Built 2026-12-25** ([m1b/arsenal.md](../m1b/arsenal.md) §12) | Equal-chance rolls over the existing 30 gun builds, wands, books, scrolls and throwables |
| **Enemies** | Elite versions without a new model | Plain enemies with more HP |

**Where they meet.** These are the only shared points, so the work can go on side by side:

- **Loot.** `director/LootRolls.roll(player, source, tier, seed)` returns item stacks. `source` is
  `CHEST`, `HIDDEN_CHEST`, `BIG_CHEST`, `SHRINE` or `EXAM`; `tier` is 1–3. Levels call it. Items and
  weapons register entries into it from their own modules.
- **Room clear.** The run module fires the `ON_ROOM_CLEAR` trigger for a cleared room or camp.
  Items listen; levels don't know who does.
- **Hookshot anchors** are the `killclaude:grapple_anchor` block. The item owns the block; the wing
  only places it.
- **Shared files.** Each area adds its lang keys as one block and gets its own playground console.

## 6. Build order

Steps refer to ROOM_KIT §12.

| Stage | You can |
|---|---|
| **A. Grey** (steps 1–3) | Walk both maps in plain blocks from a playground button and fight in them |
| **B. Loop** (steps 4–8) | Run the Plateau start to finish with three sealed wings, new seed each time |
| **C. Campus** (steps 9–10) | Run both maps, with the buildings and points of interest |
| **D. Finish** (step 11) | See every space detailed, with the Hookshot wing in the pool |

**Done when** a run can be finished and restarted ten times in a row from the buttons, across both
maps, with no soft-lock, no leftover blocks or bodies from the last run, and your inventory
restored after each. A GameTest builds many seeds and checks that every wool can be reached.

`gradlew runRunSelfTest` plays runs from start to finish that way (`dev/RunSelfTest`), and the GameTests
`levelsAreSound` and `everySeedDealsThreeWings` check the levels themselves. The robot is teleported
from place to place, so whether a jump is fair or a fight is fun still needs a person.

## 7. Not in this slice

New enemies, the real Guardian, the shop's stock, layers 2 and up, the Lobby, the hijack pass,
any AI model calls. The shop and shrine have their places in the maps; the shrine works once
weapon tiers land, the shop comes in M3.

## 8. As built (2026-12-25)

Design calls made while building. All are easy to change.

| Spec said | Built | Why |
|---|---|---|
| Load Test: Seesaw, Domino, Barge, tilting floor | Hold a plate with a crate, use a crate as a step, carry one across on a ferry, then three plates at once with Tokens in the way | A tilting floor and falling dominoes can settle unsolvable. Every room here has a reset, and plates stay down |
| The Greenhouse is flooded and drained | Three valves, each raises the water | Draining can strand a player |
| Host Tower lifts | They take you there at once, like the wing lifts | A moving lift through a 90-block tower was not worth the wait |
| Campus: 10 points of interest | 12, about 60% live per run | |
| Line of Sight ends in a room whose floor falls away | A boss, **the Stargazer** ([BOSSES.md](../BOSSES.md) §3): hook it down three times, and a ring of floor goes each round. You leave by the ceiling anchors. Falling puts you back on the entrance ledge | james asked for the Hookshot to run through the whole fight (2026-12-27). The Hookshot stays with you for the rest of the run |
| Shop | A place for it, no shop | M3 |
| Shrine | The Reroll Shrine block, priced in Tokens | Built by the weapons work |

**What changes between runs:** the map, which three wings are open and where the sealed ones sit,
live points of interest, chest contents, the move in the big chest, and enemy mixes. Rooms inside a
wing do not have alternates yet.

**Rules that hold everywhere**
- A pit or ledge you cannot get out of puts you back on safe ground after two seconds.
- Playing alone, your first death is forgiven (**Second Draft**) and the next ends the run. In a party
  you come back when a room is cleared, and the run ends when everyone is down.
- Leaving is a button on the entry pad, pressed twice. It works at any time in the run.
- Your own inventory is put away at the start and returned on every way out.

**What to look for in the first playtest**
1. Time per run on each map (target 12 and 15 minutes), and whether you want to go again.
2. Moving Parts: is riding the shuttle, lifts and turntable smooth, and are the gaps fair?
3. Load Test: is it clear what each crate is for, without a sign?
4. The Campus: is crossing it fun or a walk? Do the zip lines and launch pads land you well?
5. Line of Sight: is going from anchor to anchor fun, or is letting go and firing again too fast?
6. Fights: too few, too many, or too long? Token, Cursor and Spinner carry the whole layer.
7. The Stargazer: do you work out where to hook it by yourself, and is round 3 (from the air) exciting or annoying?
8. Frame rate on the Campus with your usual shaders and view distance.
