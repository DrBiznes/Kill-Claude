# The Sandbox's hidden Hookshot branches

Two branches that need the Hookshot from the first gap to the boss. **Decided:** that there are two, hidden, and harder than Line of Sight (james, playtest four:
"we should def have more harder hookshot branches for the later layers def add one more two as hidden options in layer 2"). **Claude's call:** everything below. james has not played them yet.

**Try them:** the board **THE SANDBOX: BRANCHES** in the playground. *From its door* plays the branch, *the boss* goes straight to the fight.

| | Garbage Collection | Pull Request |
|---|---|---|
| **What is new** | An anchor crumbles about two seconds after you grab it, and what hangs there falls | Orange handles: hold the hook on one and it pulls something out to you |
| **So you** | Swing on before it goes, and aim what falls | Make the way yourself, then hurry, because it slides back in |
| **Kind** | Swinging, one fight, boss | Thinking and timing, one fight, boss |
| **Boss** | The Sweeper ([BOSSES](../../BOSSES.md) §22) | The Stacker (§24) |
| **Pictures** | [rooms and boss](pictures/garbage_collection.jpg) | [rooms and boss](pictures/pull_request.jpg) |
| **Level, wool** | `garbage_collection`, brown | `pull_request`, red |

A run opens at most one of them ([ROOMS](../../ROOMS_AND_PUZZLES.md) §2c). Neither has a front of its own: any of the four doors of The Sandbox may lead to it (README §4).
**A run on The Sandbox can be dealt either** (`SandboxLayer`), behind any of its four doors.

## 1. What both share

- The Hookshot lies on a stand in the first room and opens the way when taken. It belongs to the branch. **Giving it back at the door** is written and paused (COMBAT §2.7 says where to pick it up); until then it stays in your hands in the playground.
- The first use is over a floor and not over a drop. After that a fall puts you back where you last stood.
- No chests, a small pile of Tokens on the way, one supply before the boss. What there is to read floats in the air.
- No Slam, Wall Kick or Leap is needed. Somebody at full speed from chained jumps can clear the bridge in Pull Request, and gets as far as the island in Garbage Collection. That is fine: they earned it, and nothing after it can be skipped that way.

## 2. Garbage Collection

The inside of a sandcastle. Claude made the anchors out of sand: *"They were cheaper."*

| Room | What happens |
|---|---|
| **The first one** | A gap with a floor under it and one crumbling anchor. It holds half a second longer than the others |
| **The chain** | Over a drop: three anchors, an island, two more. You can't rest on any. Letting go in flight carries you further than hanging on |
| **The plate** | The anchor hangs over a copper plate. The door opens when something heavy lands there, so for the first time you *want* it to fall |
| **The lid** | A thin floor under two anchors. One weight cracks it, a second within eight seconds goes through, and so do you. It is the only way on, and it is what the boss will ask for |
| **Sorting** | A fight in three waves with five weights on the ceiling and a mark on the floor under each. One hit takes 36: a Cursor is nearly gone |
| **The Sweeper** | Six weights in a ring, and somebody who runs under them by itself |

**How a weight works.** You hang on it for 36 ticks, the pull included, then it cracks, falls, and is back some seconds later. It hits 2.4 blocks around it. You take 3 if you stand under one; the mark on the floor turns red first.

## 3. Pull Request

A wall of drawers as high as a house. Claude put everything away: *"Every single thing."*

| Room | What happens |
|---|---|
| **The bridge** | An orange handle on the far wall. Hold the hook on it for half a second and a drawer nineteen long slides out to you, for four seconds. Run over |
| **The steps** | Two drawers, one from each side wall, and an anchor over the far end. The anchor is out of range from the ledge and from the first drawer. They stay out for six seconds and rattle before they go (james, 2026-12-31: eleven was "too much time to mess up") |
| **The tray** | A tray with an anchor on it hangs at the far side. Pull its handle, it comes to you, hook the anchor, and it takes you home over the drop |
| **Sorting** | A fight in three waves. Two handles in the walls each let a row of sacks fall on whoever stands under it |
| **The Stacker** | Somebody who sits on three drawers, pulled down from up on the four drawers in the walls |

**How a handle works.** Anything can own one: a drawer, a row of sacks, a boss. It shows when it can be pulled. If several people pull one, it comes out once.

## 4. For a party

- **Doors:** in and out together, as everywhere. Before each boss is a room without enemies where four can stand.
- **One player can do everything.** Each anchor holds one weight, but every player can hang on it, and the first one starts it. A group brings down three weights in round 3 faster than one player does.
- **Nobody is left behind.** Anchors come back after a few seconds, drawers and the tray can be pulled again from the side you start on.
- **Pulled into a fight** you land at that room's door.

## 5. Saving

Only the finished branch counts for the run. While you are in it, `live.facts()` holds under `progress` what must not shut again: `hook`, and in Garbage Collection `plate` and `lid`. A dent, a pulled drawer and a fallen weight are not kept.

## 6. For the director

| | |
|---|---|
| **Sees** | The sentence in `Wings`. Events worth having: a weight hit an enemy, somebody fell three times in the chain, a drawer went back in with somebody on it |
| **Can choose** | *Garbage Collection:* sand (as built) or old sand (anchors hold a third shorter, and give twice the Tokens). *Pull Request:* the step drawers stay six seconds, or four with a bet on it. **Not built** |
| **Never here** | Low gravity, wind, and anything that takes the tool in your hand |
| **Spots** | A note at the door and one over the stand. A crate can land in the middle of the fight room. Never over the chain, the steps or the tray |
| **Moments** | The first crumbling anchor: he knew. The last drawer of the Stacker: he had been looking for that |
| **Without him** | Everything here |

## 7. For the detail pass

They are hidden branches, so walls, posts, ceiling and light are enough (ROOM_KIT §3c). What may still be needed is legibility: whether you see from the ledge that a drawer has a handle, and whether you read a crumbling anchor as different from a normal one.

## 8. Checked, and not checked

- **Checked by a robot with the real client:** both branches from the door to the wool, every pull aimed, fired and held. Both bosses in three rounds, opened only with weights and handles. The levels' own checks find nothing.
- **Not checked:** no person has played either. Two players at once. How hard they are: a robot aims better than you do.
- **Stand-ins:** the Sweeper wears the Hall Monitor's model, and the handle is a few boxes. The Stacker has its own. Briefs: BOSSES §23 and §25.

**Start two robots at least 40 seconds apart:** they read the same launch files, and started together one gets the other's branch.

**In code:** `rooms/content/sandbox/hidden/garbage_collection` and `hidden/pull_request`, and what they share, `rooms/content/sandbox/HookBranch`. The parts any level can use are in `rooms/hook` (ROOM_KIT §4).
Robot: `gradlew runRunSelfTest -Pruns=1 -Pwing=garbage_collection` and `-Pboss=garbage_collection`, the same for `pull_request`. Tests: `HookBranchGameTests`.
