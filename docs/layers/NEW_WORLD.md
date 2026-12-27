# Building a layer 2 world: what holds for both

For whoever builds [Cold Storage](cold_storage/README.md) or [The Cache](cache/README.md). Their pages say what to build, this one how it gets into the game and what is still missing. Checked against the trunk at `92ba44f2`, 2026-12-27. If the code says otherwise, the code is right.

## 1. How a world plugs in

| Step | What | Copy from |
|---|---|---|
| **1. The land** | A class that returns a `Site`, with its places as `Plot`s. One line at the end of `ALL` in `rooms/level/Levels`, so that `levelViews -Plevel=<id>` knows it | `rooms/content/sandbox/Sandbox` |
| **2. A board** | One `@PlaygroundStation` in your package, with a button for each part of the land | `SandboxStation`, `SandboxWalk` |
| **3. The layer** | `public static final Layer LAYER` in your package: id, landmark spots, land, branches, final bosses. One entry in `Layers.ALL`. Then take the line from step 1 out of `Levels`: a layer brings its own maps and branches | `Onboarding.LAYER` |
| **4. Its text** | `killclaude.map.<id>`, `killclaude.map.<id>.sub`, and `killclaude.wing.<branch>` with its `.sub` for each branch, in files of your own in `src/main/lang/en_us/layers/<id>/` | `layers/terraces/`, and the map's keys in `hud.json` |
| **5. A run on it alone** | `/killclaude run start <id>` plays it by itself. Give it a button | The button for The Terraces |

- **Level ids:** `cold_storage` and `cache`. No dots in an id: they separate the buildings.
- **A branch** is a `Wing` in the layer's list. A sealed one has a level of its own, a building has `null` there and stands in the land. The last text in it is the sentence the live director reads.
- **A new boss or model** needs a line in the shared list `EnemyEntities`. Add it at the end, with `.standIn(...)`, which borrows a finished model.
- **A final boss** fights on the `examFloor` of any map and brings what it needs. Until yours comes from Claude, put `Onboarding.LAYER.finals()` there, as `SandboxLayer` does. So the whole world can be won from the first day.
- **`LayerGameTests`** checks every layer in `ALL`. Read it before step 3.

**Places in the run world.** Physics wants small coordinates, and nothing may overlap. These were free; look before you use them.

| | Origin |
|---|---|
| Cold Storage | `(0, 48, -2048)`, its sealed branches `(-1024, 112, -384)`, `(-1024, 112, -768)` and on |
| The Cache | `(0, 48, -3072)`, its sealed branches `(1024, 112, -384)`, `(1024, 112, -768)` and on |
| Sets | The Cold Store `(-1536, 112, 0)`, The Engine Room `(-1536, 112, -512)` |

A branch built as a job of its own (BRANCH_JOBS) takes its world's first place.

## 2. What is not yours

**Leave `Layers.ROUTE` alone.** It is the fixed order of worlds a run crosses. Your world is in `ALL` and playable by itself; a run doesn't go there yet.

| Claude's side does | When | Until then |
|---|---|---|
| **Choosing between layer 2's worlds by seed,** saved with the run. Today `ROUTE` is one fixed order | Once a second layer 2 world is ready | Your world is started by itself |
| **Enemies per world: built,** and so are Drift, Cold Start and the Evictor, on borrowed models (ENEMIES §4). The cast goes by the world's id, so **your `Layer` must be called exactly `cold_storage` or `cache`.** Then a fight there gets the right enemies by itself | In the trunk soon after 2026-12-27. No `DriftEntity` in your checkout? Take the trunk in again | The stand-ins your page names |
| A sky of its own for each world. **Cold Storage's night is built** (`client/NightSky`: stars, aurora, moonlight). The Cache's haze is not | When the land stands | Today's sky. `levelViews` always shows daylight: for Cold Storage look at `roomShots` too |
| Models, final bosses, the sled, the diving bell | On request, OTHER_AGENTS §4 | Stand-ins |
| Merging, and adding your world to `ROUTE` | After james has played it | Your pull request stays open |

**Nobody answers for a while?** Claude's threads can be out of usage for days. Go on: build on the stand-in, write the question into the pull request, start the next part that doesn't need the answer. Base it on your own last branch if it needs that, and say so. What you never do instead: merge, change shared code, or make the model yourself.

## 3. What waits for The Sandbox

Both worlds go out up to their land, and stop there for james. What comes out of playing The Sandbox goes **here**, and the two briefs get changed where it matters. james has played part of it so far; King of the Castle and the Egg Timer come next.

| Open until then | What the drafts assume |
|---|---|
| ~~Is a map of this size right?~~ | **Confirmed:** "a good size fun to walk across". Keep 290 across, and don't fill it up |
| Is a finale that takes the landmark apart worth its blocks? | Yes, under 15,000 blocks and in steps |
| Do four branches and a set feel like enough for a layer? | Yes |
| Is the world's feature (the yacht there) used, or ridden once? | Used. If not, the sled and the bell get smaller |
| How hard is layer 2, and how long? | About 20 minutes, today's difficulty steps |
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
