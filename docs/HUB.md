# The hub worlds: how they work

What the two hubs mean and look like is in [STORY.md](STORY.md) §6. What the hub offers a player is in [GAME_DESIGN.md](GAME_DESIGN.md) §2.2.
This doc says how it is built. Everything here is Claude's call unless marked.

## 1. One place, two dimensions

| | Before the first win | After it |
|---|---|---|
| Dimension | `killclaude:hub_before` | `killclaude:hub` |
| Time, sky | A cold evening that stands still; the haze is grayed in `client/RunSky` | Morning, warm |
| Biome | `windswept_hills`: gray-green grass | `forest`: fresh green |
| People | Claude, the gardener, the baker, four teachers | Claude, six residents, four teachers |

- `Home.claudeSaved` decides which one you get. Whoever still stands in the old one when a run is won is moved to the new one, with a title and a line.
- Both come from one plan, `rooms/content/hub/HubPlan`. A flag `off` changes the materials, and `renovations()` adds what is wrong. Change a building once and both follow.
- It is a `Site` like any level, so `levelViews -Plevel=hub` and `-Plevel=hub_before` show it in seconds and check it.
- Nobody spawns here but the people `Hub` puts there. Weather is off only in our own save.

## 2. The island

You arrive in the south and look north at the tree, with the gate behind it.

| Where | What |
|---|---|
| The way in | Claude's early builds, oldest first, the same in both versions: dirt house, cobblestone castle, oak house, and something under a sheet |
| The arrival | **The meeting place.** A copper strip under the pergola where a party waits, and a wooden landing stage behind it, out over the clouds |
| Middle | The big cherry and its square |
| North, up the stairs | The gate, Claude, and the wall of requests |
| East | The class hall: a bay and a teacher for each class |
| West | Claude's house: kitchen, long table, hearth, a round library tower |
| South-east | Practice range with three dummies |
| South-west | Pond |
| North-east | The stargazer's lookout |

**What is wrong in the first one:** gray concrete patches and tuff bricks, cold lamps, scaffolding with work orders signed Claude, a sign that says WELCOM TO TO, a gate
whose halves miss each other, a bridge over a lawn, a cottage built into a cottage, a door in a field, a waterfall that stops halfway. About one thing in ten, never where it is in the way of playing.
**The word Grok appears nowhere.** Claude calls it "the renovations". Claude himself is always right: his skin, his lines and what he does.

## 3. What you can do

- **Pick a class.** Click a teacher. You carry that set at once and can try it on the dummies. `run/kits/Loadouts` remembers it for each player, also between sessions.
- **Start a run.** Click Claude three times: the offer, "Are you sure?", and he hands you the first request card and opens the gate for two minutes.
  The run starts when everybody in the hub stands in the gate. While a run is going he says so and opens nothing.
- **Talk.** Every line fits on a sign, about 60 characters, and nobody explains the plot (STORY §2b). The people after the win have three to five lines each. The two before it are copies, like the shopkeepers in the layers: they have one, and repeat it. Now and then they freeze.
- **Fall off.** The clouds bring you back. Nothing can hurt you for good, and you never get hungry here.
- **Meet your friends.** The party invite happens at the arrival (**Decided**, james, 2026-12-27: a physical place in the hub, so the game starts without a cut). `HubPlan.MEET` is the middle of the row,
  `MEET_CAMERA` and `MEET_LOOK` are the picture. Keep what lies between them clear. The invite itself is in [LOBBY.md](LOBBY.md).
- Furniture can't be used, only doors.

Still to come: the logbook, challenge board, temperature dial, memorial wall and hub monument (GAME_DESIGN §2.2), and the Keepers moving in (STORY §6).

## 4. Trying and testing it

- **Playground:** GO TO, New things, the board THE HUB: Before, The first win, After. The green button beside the arrival leads back.
- **Robot:** `scripts/cloud-client.sh runHubSelfTest` plays from the main menu to a first win and photographs everything (`client/dev/HubSelfTest`). About four minutes.
- **The board's buttons:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=hub scripts/cloud-client.sh`.
- **Skins:** `python3 art/scripts/claude_skins.py` paints them all, with `skinkit.py`.
