# Layer 1: Onboarding

The brief for the version built for playtest two. Status is in [../../ROADMAP.md](../../ROADMAP.md) §2; the method in
[../../dev/ORCHESTRATION.md](../../dev/ORCHESTRATION.md). The look is STORY §5 (approved by james).

**The request:** *"somewhere nice for a first day."* The first world Claude ever made: a warm garden campus in the sky, a bit too eager to help.

## 1. One map

One main area, **The Terraces** (level id `terraces`), replaces both the Plateau and the Campus (Claude's call, 2026-12-27, after james said the main areas aren't good). The old two are deleted. Where STORY §5c still says
two maps, this page is right: their best parts live on in the one.

Garden terraces climb a mountain above a sea of clouds. In the middle a **lake**, with the **Host Tower** on its north shore: the landmark, whose
face follows the nearest player. Six branch entrances stand in a ring around it, each a building that suits its lesson. Three are open per run.

| Place | Where | Notes |
|---|---|---|
| Entry | Below the lake | The request on a sign, the tower in full view, one renovated thing close by |
| Combat shrine | The first lawn, before any branch | Radius 11. A few plain chests within reach, so its money can be spent at once |
| Monument | An island in the middle of the lake | A garden sundial. Its flower beds take the colour of each wool |
| Finale arena | **The lake bed** | The party starts the finale at the sundial once two wools are in. The lake drains, the island goes, and The Tutorial climbs out |
| Mountain shrine, shop, weapon shrine, big chest | The lake shore | The mountain shrine in view of the arena. The shop and the canteen each get a shopkeeper behind the counter (ROOMS §2a), not built yet |
| Chests | 16 spots: plain, a detour, or hidden | More than a run uses. The dearer ones are harder to reach |
| Branch entrances | The ring | Below |

Positions and sizes are in the code's site list, `Terraces.PLOTS`. `TERRAIN.md`, beside this page, explains them and arrives with PR 16. **Builders start from that branch**
and add a site's id to `Terraces.BUILT` when its building is in.

## 2. The branches

| Branch | Kind | The lesson was | Its place | Its boss |
|---|---|---|---|---|
| **Moving Parts** | Parkour, sealed | "Getting around" | A garden railway station | The Stationmaster |
| **Containment** | Combat, sealed | "Sharing the playground" | A round walled playground | The Hall Monitor |
| **Load Test** | Physics puzzle, sealed | "Lifting with your knees" | A harbour warehouse on the stream | The Dockhand |
| **Line of Sight** | Idea (the Hookshot), sealed | "Looking up" | An observatory in the cliff | The Stargazer |
| **The Drop Tower** | Parkour and combat, building | "Trying something scary" | A fairground tower with a pool | The High Striker |
| **The Clock Tower** ([its page](CLOCK_TOWER.md)) | Puzzle and combat, building, instead of the Drop Tower | "Being on time" | A brick clock tower | The Grandfather |
| **The Playhouse** ([its page](PLAYHOUSE.md)) | Combat and puzzle, building, instead of the Greenhouse | "Speaking up" | A round theatre under thatch | The Prompter |
| **The Greenhouse** | Puzzle and fight, building | "Looking after something" | A glass dome with one enormous flower | The Gardener |
| **The Firework Shed** ([its page](FIREWORK_SHED.md)) | Combat, sealed, laid out anew from a themed set every run | | A paper-windowed shed at the edge of the clouds | The Party Popper or The Catherine Wheel |

- **What stays:** how they play. james liked it. Layouts may change where that makes them look or play better (**Decided**).
- **What changes:** palette, pillars, trim, light, a boss arena at the end, and no more item chests.
- Any branch can be a party's first. So none may need the Hookshot, or a move it doesn't lend (COMBAT §2.5).
- **The biome becomes a normal one** (**Decided**, james, 2026-12-27; ROOM_KIT §2f), for The Terraces and for its four sealed branches. Our own `terraces.json` goes, and what it gave the look (a warm haze,
  this green, this water) is found again in the blocks and in `RunSky`. It must look as good as now: compare pictures. The rules for spawning, weather and freezing come first, or the first chunk has sheep on it.
- **The Hookshot** is kept for the rest of the run in the playtest two build. After it, it **stays in Line of Sight** (**Decided**, james, 2026-12-27; COMBAT §2.7),
  and secrets opened by movement items take its place in the main area (ROOMS §2d).
- **Two more buildings** (**Decided**, james, 2026-12-27; ROOMS §3b): the Drop Tower's spot and the Greenhouse's each get a second one, and a run has one of the two. Both are built: the Clock Tower and the Playhouse. **A second final boss** too (BOSSES §1a).
- **No more detail in the four sealed branches** (**Decided**, james, 2026-12-27; ROOM_KIT §3c). What stands there stays. The Drop Tower, the Greenhouse, the fronts and the main area keep theirs, with the works in progress and the scaffolding: Claude is still building.
- Until a boss is finished its arena keeps the old wave fight.

## 3. The finale: The Tutorial

- The world's own greeter, with the Keeper locked inside. You can see the Keeper through a window; the last hit lets them out (STORY §5d).
- Three rounds. Two finished branches each open one. The last round can always be opened with plain fighting and the double jump; a third finished branch
  gives an easier way in.
- Beaten, it gives a Heart Container. With the mountain shrine used it is harder and gives more.
- Until it is built, three waves and two elites stand in for it (`director/Battle.exam`).

Bosses in detail: [BOSSES.md](../../BOSSES.md). Money and chests: [LOOT.md](../../LOOT.md).

## 4. Who builds what

| Part | Thread | Writes in | Its page |
|---|---|---|---|
| Terrain and site list (done), **then combining it all** in `Terraces.build` | Shape the layer 1 main terrain | `Terraces`, `Garden`, `sculpt/Land` | `TERRAIN.md` |
| Branch interiors, the Drop Tower and the Greenhouse, shared palettes and props | Build the playable layer 1 levels | `rooms/content/onboarding`, `rooms/style` | `BRANCHES.md` |
| Fronts of the four sealed branches | Build the layer 1 branch entrances | Its own classes | |
| Bosses and their arenas' moving parts, The Tutorial | Build custom bosses for layer 1 | Its own boss and arena classes | `docs/BOSSES.md` |
| Chests, shrines, pay, difficulty | Rework loot, money and challenges | `run`, `director`, its own classes | `docs/LOOT.md` |
| Hookshot | Improve the Hookshot | `items/tool` | [m2b/items.md](../../m2b/items.md) |
| Monument and wool | Improve the monument and wool pickups | `style/Monument`, `style/WoolStand`, `level/show` | `MONUMENT.md` |
| The finale arena on the lake bed | Build the layer 1 finale arena | Its own classes | |
| Host Tower (landmark, and the finale's backdrop), WELCOM arch, entry, shop building; easter eggs: five hidden smiles, a fishing spot over the clouds, a lunch table for one | Add layer 1 landmarks and easter eggs | `HostTower`, `Grounds`, `Traces`, `style/Cottage` | `SITES.md` |
| Detail pass | Do the layer 1 detail pass | | |
| Review | The same, after that. Someone who built none of it | | |

## 5. What to watch in playtest two

1. Does the main area feel like a place, and do you know where to go without a sign?
2. Is there enough money before the first branch, and something worth buying after each?
3. "One more branch, or start the finale?" Is that ever a hard choice?
4. Does each boss use what its branch taught, and is it clear how to open it?
5. Time per run. The guess is 12 to 15 minutes.
6. Frame rate with your usual shaders and view distance.
