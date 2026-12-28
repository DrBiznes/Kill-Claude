# Building a layer 3 world: what holds for both

For whoever builds [Cold Storage](cold_storage/README.md) or [The Cache](cache/README.md). After 0.1.0 also [The Fine Print](fine_print/README.md), which is only designed, and then Cold Storage [moves to layer 2](COLD_STORAGE_AS_LAYER_2.md). Their pages say what to build, this one how it gets into the game and what is still missing. Checked against the trunk at `92ba44f2`, 2026-12-27. If the code says otherwise, the code is right.

## 0. New on 2026-12-28: you are layer 3, and you don't wait

**Decided** (james): version 0.1.0 has three layers, The Terraces, The Sandbox, and then **Cold Storage or The Cache,** drawn by the seed. They were planned as variants of layer 2. Places, looks and branches stay as planned. What changes:

| | So |
|---|---|
| **The party has two layers behind it:** two weapons each, a handful of items, probably one or two movement items | Every room may ask for something from its first minute. The main path still needs basic movement only: nobody is sure to have a movement item |
| **Enemies have more health and hit harder,** about 1.6 to 2 times and 1.3 to 1.5 times on Toasty. The game does both by itself, for enemies and bosses | Write their numbers as for layer 1, as the briefs have them. Never raise them yourself |
| **What a room does to enemies doesn't grow by itself:** a stone, a board, a chandelier, a cannon. At a fixed 8 or 18 they would feel weak | Multiply that by `Economy.health(run.difficulty())`, and by 1 when there is no run (`RunManager.current()` is null). What it does to **players** stays as the brief says |
| **Up to two enemies in a wave have a modifier,** and two kinds in each world are met there for the first time (ENEMIES §4) | Comes by itself from the fight code. In every fight leave a way round for the Guardrail's wall and the Broadcaster's ring |
| **Chests and shops cost about 2.25 times as much as on layer 1,** rooms pay as much more | Comes by itself. Never write a price or a pay into your world |

**Nobody waits for james's walk any more** (james: "we want gemini to get more work done on it before the 0.1.0 playtest"). Do the steps in the order your brief has in §12, one pull request each, and base the next on the last if it isn't merged yet.

**What 0.1.0 needs from each world,** and nothing else comes before it:

1. **The main area,** complete enough to play: arrival, shop, food, shrines, chest spots, monument, lit paths, way to every open door.
2. **Three branches, whole, each with its boss** on a stand-in: one on the map, two behind doors. Doors without a branch are shut and are **not** slots of the level: `Layer.deal` throws when it has more slots than branches. The fourth building stands there closed.
3. **The finale** in its arena, with the world's own final boss, which is built (§1).
4. **The `Layer`** (§1, step 3), so that `/killclaude run start <id>` can be won from arrival to finale. A robot does it before you say it is done.

The fourth branch, the sled or the bell, and the detail pass come after that.

## 1. How a world plugs in

| Step | What | Copy from |
|---|---|---|
| **1. The land** | A class that returns a `Site`, with its places as `Plot`s. One line at the end of `ALL` in `rooms/level/Levels`, so that `levelViews -Plevel=<id>` knows it | `rooms/content/sandbox/Sandbox` |
| **2. A page of the playground's menu** | The world's page, its branches and its bosses are there by themselves. For a button to each part of the land, one `@PlaygroundStation` in your package that extends `WorldStation` | `SandboxStation`, `SandboxWalk` |
| **3. The layer** | `public static final Layer LAYER` in your package: id, landmark spots, land, branches, final bosses. One entry in `Layers.ALL`. Then take the line from step 1 out of `Levels`: a layer brings its own maps and branches | `Onboarding.LAYER` |
| **4. Its text** | `killclaude.map.<id>`, `killclaude.map.<id>.sub`, and `killclaude.wing.<branch>` with its `.sub` for each branch, in files of your own in `src/main/lang/en_us/layers/<id>/` | `layers/terraces/`, and the map's keys in `hud.json` |
| **5. A run on it alone** | `/killclaude run start <id>` plays it by itself. Give it a button | The button for The Terraces |

- **Level ids:** `cold_storage` and `cache`. No dots in an id: they separate the buildings.
- **A branch** is a `Wing` in the layer's list. A sealed one has a level of its own, a building has `null` there and stands in the land. The last text in it is the sentence the live director reads.
- **A new boss or model** needs a line in the shared list `EnemyEntities`. Add it at the end, with `.standIn(...)`, which borrows a finished model.
- **A final boss** fights on the `examFloor` of any map and brings what it needs. **Yours is built,** on a borrowed model: `List.of(FloeArena.THERMOSTAT)` for Cold Storage, `List.of(HoardArena.COLLECTOR)` for The Cache, both in the world's own package. Use it from the first day, and take its entry out of `FinalBosses.WAITING` in the same pull request. You build the arena and everything up to the bell and after the win; from the boss's arrival until the Keeper is out it is Claude's code. What each needs of its floor: BOSSES §40 and §42. Your world's board already lets you fight it in The Sandbox's court.
- **`LayerGameTests`** checks every layer in `ALL`. Read it before step 3.

**Places in the run world.** Physics wants small coordinates, and nothing may overlap. These were free; look before you use them.

| | Origin |
|---|---|
| Cold Storage | `(0, 48, -2048)`, its sealed branches `(-1024, 112, -384)`, `(-1024, 112, -800)`, `(-1024, 112, -1600)`, its sled courses `(-1024, 16, -1216)` and `(-1024, 32, -2176)` |
| The Cache | `(0, 48, -3072)`, its sealed branches `(1024, 112, -384)`, `(1024, 112, -768)` and on |
| Sets | The Cold Store `(-1536, 112, 0)`, The Engine Room `(-1536, 112, -512)` |

A branch built as a job of its own (BRANCH_JOBS) takes its world's first place.

## 2. What is not yours

**Leave `Layers.ROUTE` alone.** It says which worlds each layer of a run can be, and the seed picks one of them. Cold Storage and The Cache are both on it: every run ends in one of the two before the ending. So what you change is in real runs as soon as it is merged.

| Claude's side does | When | Until then |
|---|---|---|
| **Choosing between the two worlds by seed: built.** A run saves its choice (`Layers.draw`) | Done. `aLayerPaysForMostOfIt` checks that a world pays for 70 to 110% of what it sells: Cold Storage 86%, The Cache 91 to 95%, with the locals' shops | |
| **Enemies per world: built,** and so are Drift, Cold Start and the Evictor, on borrowed models (ENEMIES §4). The cast goes by the world's id, so **your `Layer` must be called exactly `cold_storage` or `cache`.** Then a fight there gets the right enemies by itself | In the trunk soon after 2026-12-27. No `DriftEntity` in your checkout? Take the trunk in again | The stand-ins your page names |
| A sky of its own for each world. **Both are built:** Cold Storage's night (`client/sky/NightSky`: stars, aurora, moonlight) and The Cache's green light (`client/sky/CacheScene`) | Done | `levelViews` always shows daylight: look at `roomShots` too |
| Models, final bosses, the sled, the diving bell | On request, OTHER_AGENTS §4 | Stand-ins |
| Merging | When the world can still be won from start to finish | Your pull request stays open |

**Nobody answers for a while?** Claude's threads can be out of usage for days. Go on: build on the stand-in, write the question into the pull request, start the next part that doesn't need the answer. Base it on your own last branch if it needs that, and say so. What you never do instead: merge, change shared code, or make the model yourself.

## 3. What The Sandbox taught

What comes out of playing The Sandbox goes **here**, and the two briefs get changed where it matters. james has played part of it so far; King of the Castle and the Egg Timer come next.

| Open until then | What the drafts assume |
|---|---|
| ~~Is a map of this size right?~~ | **Confirmed:** "a good size fun to walk across". Keep 290 across, and don't fill it up |
| Is a finale that takes the landmark apart worth its blocks? | Yes, under 15,000 blocks and in steps |
| Do four branches and a set feel like enough for a layer? | Yes |
| Is what stands out in the layer (the yacht there) used, or ridden once? | Used. If not, the sled and the bell get smaller |
| How hard is a layer, and how long? | About 20 minutes, today's difficulty steps |
| Which way of building did The Sandbox settle: classes, order, checks? | §1, as it is today |

**What james said** (playing The Sandbox, 2026-12-27), and what it means for you:

| james | So, in both worlds |
|---|---|
| "the sandbox is a good size fun to walk across" | The size stays |
| "make the earlier boat puzzles more complex you dont need a room introducing that you tilt the platform to one side thats obvious from interacting with it" | **No room only shows what a thing does.** Touching it shows that. Room 1 already asks for something: use it twice, use it under pressure, or use it where the first idea fails. The briefs' first rooms are rewritten for this |
| The ship boss "has a confusing third phase with the anchor its not really clear and too many tips required in chat to understand whats going on" | **A boss explains itself without a word of chat.** What opens it is visible on its body and in the room. Each round changes one thing you already know, and never adds a second way to open it. When something new counts, the boss shows it once before it can hurt you. Would you need a hint? Then change the fight |
| The Party Popper "was perfect", "no more enemies needed to spawn during the boss maybe a couple more" | One or two small enemies in a boss fight, not waves |
| Kegs "still doesnt fly far enough" | What you hit goes far enough to reach its target in one good hit, from where a player naturally stands. Test the distance |
| Chests "arent obvious enough they are tool small in the overworld and too easy too miss", and they should stand somewhere else each run, "predetermined spots and they only spawn in a few spots each time" | Another thread builds this. **You mark the places:** about three times as many as one run needs, on flat ground, each seen from a path. Use the chest code as it is on the day you build |
| "shop and chest prices need to change between layers" | Shared code. Never write a price into your world |

**Doesn't wait for it:** The Rink and Finders Keepers (BRANCH_JOBS, J1 and J2). They need no second layer.
