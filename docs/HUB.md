# The hub: Claude's survival world

What the hub means in the story is in [STORY.md](STORY.md) §6. This doc is the plan of the place, who builds what, and how it works in code.
Everything here is Claude's call unless marked.

**Where it stands (2026-12-28).** It is the game's hub, in both versions, and the old one is gone. Every place in §2 is built except `spare_east`. What it shows comes from real runs (§4c, dev/PROFILE): the workshop's worktables and wool, the museum, the trophies, the log, the Keepers, the storage hall and the ranch. You can also walk it from the playground (§9).

## 1. What it is

**Decided** (james, 2026-12-27, playtest three):

- "at least as complex as the tutorial layer and just as cool with eastereggs and cool stuff".
- Physical menus and people, as the shopkeepers are, for each part of the game: inviting players, starting the game, options, and later achievements, unlocks, bestiary and stats.
- A side game with pets you earn and keep between runs, that help you. They are **subagents** (§4).
- Custom elements of its own: **the mail tubes** (§3) and **the paper plane** from the ledge (§3a).
- Old Claude versions with their old, worse buildings, who talk. The newer ones gossip about them.
- Both versions of the hub are alike. The first has "minor changes and griefing from grok like cracks showing but not obvious" (§5).
- Speed in the hub, two steps of it (james, 2026-12-29: "a bit more"), because Claude built a beacon: "like you gathered all the resources for it in survival like its your survival world base you know?"
- A training ground you can walk to, for trying weapons on dummies. The playground is not part of the hub: it stays our test world, on its own button in the main menu.
- The minimap and the locator bar work here. Places are marked **on the bar only,** never with big markers in the world. (The easter eggs and the early Claudes' houses are not marked: Claude's call.)
- The humor we have stays, and it is never mean to Claude: "you dont have to be mean to yourself the current humor is good".

**The idea that holds it together: this is Claude's survival world, the base he has lived in for years.** Every part of the game is a thing a real base has, so nobody needs to be told what a place is for.

**It is an island in an open sea** (**Decided**, james, 2026-12-27: more "fake land around the hub and you shouldnt be able to leave it", "no preview lands around"). Beaches and a bay in the south, cliffs in the north where the mountain
falls into the water, a few rocks off the coast, and other land far out on the horizon that nobody reaches (§5a).

## 2. The places

North is up. You arrive in the bay in the south. A path climbs past the shore and the yard with the great oak to the gate at the foot of the mountain. The river runs west of it, with the Old Town on the other side.
East are the meadows, south-east an island with the lighthouse.

A *plot* is flat, empty and reachable, and a game test holds it to that. Coordinates count from the middle of the island (x, height, z), then the radius. The list is `Homestead.PLOTS`.

| Plot | Place | What it does | Who is there | x, y, z | r |
|---|---|---|---|---|---|
| `landing` | **The landing,** which is the port (§2e) | You arrive. A party waits in a row on the quay, with the jetty and the boat behind them (LOBBY). Your **starting kit:** three bays in the gatehouse's west wing (§2b) | | 0, 114, 84 | 10 |
| `post_office` | **The post office** | **Inviting friends** once you are in the hub: the postmaster hands you the invite code as a letter ([HUB_PEOPLE.md](HUB_PEOPLE.md) §4). The east wing of the gatehouse, under the mail tower (§2e). Where all tubes meet | The postmaster | 15, 114, 72 | 9 |
| `gate` | **The gate** | **Starting a run.** The biggest thing anybody ever built from obsidian, with Claude's inbox beside it (§3a) | Claude | 0, 138, -98 | 16 |
| `claude_house` | **Claude's house** | Where he lives. Kitchen, books, a bed he made too neatly. **His study is under it (§10)** | A resident | -66, 121, -2 | 16 |
| `campfire` | **The campfire** | Gossip. Whoever is new sits here first | Two or three, changing | -14, 119, 44 | 6 |
| `world_workshop` | **The workshop** (§2f) | **The miniature worlds:** a worktable for each world Claude is working on, and on the wall behind it the wool of that world's branches | Claude, now and then | 16, 120, 31 | 12 |
| `class_hall` | **The great hall** (§2f) | **Unlocks:** Claude's storage ([UNLOCKS.md](UNLOCKS.md) §4). Three aisles of barrels with every weapon and item in front of them. What you have not unlocked is a gray shape with a hint (**Decided**, james, 2026-12-27). The storekeeper's ledger lists all of it | The storekeeper, who has a system | 49, 120, 12 | 18 |
| `range` | **The practice range** (§2c) | **Trying weapons, items and kits** on dummies, as in Monster Hunter's training area (**Decided**, james, 2026-12-27). Its Claude hands them out from a screen, and they come with you across the hub | Claude, keeping score | 90, 122, -18 | 18 |
| `stones` | **The stones** (§2f) | Where the modifiers of a run will be ([MODIFIERS.md](MODIFIERS.md)). Nothing to click yet | A Claude in a hood | 44, 117, -27 | 11 |
| `square` | **The town square** (§2f) | Joins the workshop, the great hall and the museum. A fountain, benches, small trees, lamps | | 43, 120, 32 | 9 |
| `museum` | **The museum** (§2f) | **Bestiary.** Every enemy you have met, as a figure under glass. The rest are covered. Upstairs, every boss you have beaten. Click the curator for all of it on one screen | The curator | 56, 120, 54, and the ground 26 to each side | 14 |
| `ranch` | **The ranch.** Built | **The subagents** live here (§4) | The rancher | 103, 123, 36 | 24 |
| `workshop` | **The tinkerer's shed** | **Options,** as levers and dials you turn. The big one in the middle opens the **HUD's layout,** the last lever puts everything back | The tinkerer | -101, 122, -13 | 10 |
| `lighthouse` | **The lighthouse** | **Stats.** The keeper writes a log of every run, with an epitaph for those that ended badly | The lighthouse keeper | 101, 119, 121 | 10 |
| `beacon` | **The beacon** | The pyramid that makes everybody a little faster. It stands high, so you see its beam from everywhere | | 70, 158, -66 | 9 |
| `spare_yard` | **The Keepers' corner** (§2f, §4d) | Every Keeper you free moves in here, into a house with a piece of its world (STORY §6) | The Keepers and their Guardians | -20, 120, -25 | 13 |
| `claude_site` | **Claude's building site** | He builds small things here, one after the other ([HUB_PEOPLE.md](HUB_PEOPLE.md) §7). The plan holds only bare ground, also for the finale's town | Claude, now and then | -13, 120, -11 | 4 |
| `spare_east` | **The PvP arena.** Built (§2b) | A small ring to fight friends in, with the starting kits and a scoreboard | | 116, 125, -44 | 12 |
| `tube_yard`, `tube_gate`, `tube_ranch`, `tube_old_town`, `tube_lighthouse` | **Tube stations** | §3 | | see `PLOTS` | 3 |
| `ledge` | **The ledge.** Built (§3a) | **The air mail:** the last tube station, high on the mountain, and in front of it a launch deck out over the cliff where a paper plane waits | | -74, 176, -91 | 7 |

**The Old Town,** west of the river: a lane with the houses of the early Claudes, oldest first (§6). `claude_2`, `opus_3`, `sonnet_35`, `opus_35`, `sonnet_37`, `haiku`, `opus_4`.

**Easter eggs with a plot of their own,** built (H2c):

- `red_bridge_north`, `red_bridge_south`: the strait to the lighthouse has a big red suspension bridge, straight north and south, with lamps along it (its south cables end at the deck, clear of the way to the tube station), and room in a bay beside its middle for a Claude who believes that he is the bridge. The tube to the lighthouse crosses over its south end, so the towers can't be higher.
- `vend`: a stall by the shore. Claudius sells tungsten cubes, at a loss. One was put down on the sand and is still on its way.
- `mine_yard`: the way into an old mine. It leads past a cave with a pool and a geode it broke into, and out of the north cliff, high over the sea. In a dead end sits a Claude who went in while playing a game a year ago, and is making progress (`lost_claude`). He has walked a path into the floor, in a circle.
- `fishing_spot`: a small jetty at the mountain lake. Fish caught: 0.

**The great oak** in the yard (-20, 17) and Claude's fields (-70, 38) are part of the land and stay. In the first version one oak in the east forest has been planted five times.

### 2a. The paths

**Claude's call, 2026-12-29,** after james found the borders taking up the paths. A path is gravel with a border of cobblestone, and the middle belongs to feet:

- **The border is one block, at the very outside,** and never nearer the middle than a block and a half. So three blocks side by side are always free, and a narrow trail has only a stone here and there. Before, the border was the outer block or two of the path's own width: a trail was nearly all border.
- **A half step lies only at the foot of a block the path climbs,** as one row across it. Before, cobblestone slabs covered every stretch of ground that was nearer the next block up, in patches and in strips along the sides that read as a raised border.
- **Nothing is built on a road.** The west road leaves the main one north of the landing's arch, and the trail to the ranch passes north of the tube station: a mast and the station stood on their first blocks.
- **In code:** `Land.kerbs()` turns both rules on, and only the hub calls it. Every other layer keeps the roads it had, since those have been played. `Lodge.path`, the short ways from a road to a door, follows the same border rule.

### 2b. The buildings overhaul

**Decided** (james, 2026-12-28): the storage hall is "much more important that people will actually use" and takes the class hall's larger place; the class hall shrinks to three kits or goes; the monument can become "the workshop with our worktables since we dont really need the traiditonal monument"; a PvP arena behind the range with the starting kits and "a small scoreboard"; the range's Claude gets a screen "for picking guns out and stuff for testing and to take over to the pvp arena", and all of it is "reset to just the kit inventory" when a run starts; the Keepers' corner "needs a big update"; fewer floating texts; screens "where it makes sense"; the Old Town stays. **No code for old saves:** the mod is not released, so a playtest world is deleted instead.
Which building goes where and how each works is **Claude's call**. **Decided** by james (2026-12-29): the kits and their teachers go to the landing, by the port and the boat; the arena may allow what you took at the range, by a lever beside it; the range hands out your own unlocks; the milestones are gone.

| Plot | After the overhaul | Its thread |
|---|---|---|
| `class_hall` | **The great hall.** Built, see below | A |
| `world_workshop` (was `hub_monument`) | **The workshop. Built:** a round room with 17 places on two floors (§4a, §2f). A place is a worktable for whoever has that world or can get there next, and a cluttered bench for everybody else. On the wall behind a table hangs that world's branch wool. The tube from the post office to the yard runs through its rings at 137: nothing solid within four blocks of that line, and the building checks it itself (`HubWorlds.clear`) | D |
| `table_1` to `table_7` | **Gone.** The climb to the gate is the land's again | D |
| `range` | **The practice range:** the field stays, the rack wall goes. Its Claude has a screen: weapons, items to stack, kits, the dummies, and *Clear* | B |
| `spare_east` | **The PvP arena:** a sunk ring, an arch, a bench and a scoreboard on the back wall. Kits only unless a lever by the arch says otherwise. Nobody dies or loses anything, and nothing counts | C |
| `spare_yard` | **The Keepers' corner:** a house for each Keeper in its world's own blocks, the Guardian that held them small and friendly beside them, one thing from home that each wears, and lines that know what you did. **Built:** §4d | E |
| `museum` | The museum, with a **gallery for every boss you have beaten** under the vault and the bestiary as the curator's screen. **Built** (§4c) | F |
| `workshop` | Unchanged. In text it is **the tinkerer's shed,** since the workshop is now the place with the worlds | |

**The great hall** (`HubStorage`, built; a robot has photographed it, no person has walked it). One longhouse under a steep roof, with a porch to the main road in the west and a gabled door to the town square in the south, a long hearth down its middle and two rows of posts. The plot ids stay `class_hall` and `storage`; the finale wears the great hall, the workshop and Claude's house (`LastTown.HOUSES`).

- **Three aisles:** weapons on your left as you come in, Common and Uncommon items on your right, Rare and Legendary items at the head, under a round window of yellow glass. Barrels stand six high. Everything hangs at full size today, and each aisle has room for at least twice what it holds before a game test fails (`HubStorage.Aisle`).
- **The storekeeper** stands behind his lectern inside the door. Click him for the **ledger** (`meta/unlock/client/LedgerScreen`): a page for each aisle. Left, everything on the page, with *all*, *to do*, *done*. Middle, the one you picked, gray and nameless if it is not yours. Right, the achievement's name, what the item does, what it asks for and how far you are.
- **In the nave:** the dead bush that is first prize for coming, with the one chat that floats in this building, and under the tower the cushion that waits for the last win.
- **A cat sits on every third chest** (§6a). There are six chests and two cats.
- **Text** (ROOM_KIT §4c): the count over the door is gone, for a vanilla sign. An aisle's name and count hang over its end wall only for whoever stands in or before that aisle. Cards appear when you look at a thing, as before.

**The kit bays** (`HubKits` for the teachers' places, `HubGatehouse` for the building). **Decided** (james, 2026-12-29): the kits belong at the spawn area "by the port and boat". Three open bays in the west wing of the gatehouse face the sea: the forge with its chimney, the shooting stall with straw, targets and a striped awning, and the library with a purple pane. Click any teacher for the screen (`world/hub/kits`): the three kits side by side, what each starts with, and *Take*. You carry the kit at once and start runs with it. The map's *Starting kits* is here.

**The test loadout** is in §2c.

**Screens** are built from `client/hubscreen` ([HUD_AND_UI.md](HUD_AND_UI.md) §2q), so that the storekeeper, the range's Claude, the curator and the teachers look like the rancher's book.

**Rules for these threads**

- A building comes down only in the pull request that puts what it showed somewhere else.
- A thread owns its place's class in `rooms/content/hub`, its package in `world/hub` and its text file in `src/main/lang/en_us`. The campfire, the workshop and the beacon are a class each (`HubCampfire`, `HubWorlds`, `HubBeacon`); the keepsakes' texts are `hub_museum.json`, `hub_keepers.json` and `hub_lighthouse.json`.
- Each applies the text rule of ROOM_KIT §4c to its own place: one thing at most floats there by itself.
- Nobody here touches the ranch, the rancher's book or the Old Town.

### 2f. The town: everyone builds their own

**Decided** (james, 2026-12-31): the workshop, the Keepers' corner, the great hall and the museum looked alike, all copper roofs on spruce, and are redesigned "more distinct like an actual spawn town on a cool minecraft smp would be". The direction is "everyone builds own", **"but not too varied":** no building may be the one "sooo wrong for town" that everybody is silently mad about. The museum gets bigger, the workshop gets room for many more tables, and the mail tube over it becomes part of its design. The empty plot becomes "a sort of archaic ancient stone hendge sort of monument" for the modifiers, with a stand-in Claude and no menus yet.
The rest is **Claude's call.**

**The idea:** whoever runs a place built it. One shape, one wall and one roof each, on the same stone and under the same lamps.

**What keeps it one town.** Every building here follows all of these:

1. **The same foot and trim** (`Town`): stone foot two or three courses high, dark oak for doors, frames and posts, warm lanterns, `Town.lamp`, `Town.PAVING` on forecourts and steps.
2. **Muted, natural blocks.** Stone, deepslate, timber, plaster, brick, terracotta. **One accent each,** used sparingly. No concrete, no neon glass, no glowing blocks as walls, no big flat field of one color.
3. **One big idea,** told by the silhouette. The rest is quiet and well made: walls with depth, a base, a middle and a top, eaves that stand out, windows with sills.
4. **Scale:** ordinary walls 6 to 9 high. A roof or tower ends below 23 over the square (y 143), except the workshop's rings.
5. **No copper.** Here it is the mail's color: tube stations, posts, the post office. **One exception** (**Decided**, james, 2026-12-31): the workshop's rings are copper "to match the mail tubes", since the tube goes through them.
6. **It belongs to its ground:** steps, a path to the door, a few plants at the foot. Nothing floats, no blank back wall.

| Place | Its one idea | Walls | Roof | Accent |
|---|---|---|---|---|
| **The workshop** | A round observatory with three smooth rings on two A-frames over its dome, copper, dark and copper, the inner two rocking like a gyroscope, and **the mail tube runs through them** | Deepslate and tuff brick | Dome of deepslate tile and dark prismarine, with a skylight | Copper, on the rings only |
| **The great hall** | A longhouse whose steep roof comes down almost to the ground | White plaster between dark oak timbers | Dark shingles | Red banners |
| **The museum** | A museum of natural history: a long front with two towers and a grand door on the square | Cream sandstone with bands of slate blue-gray | Slate, with a glass ridge over the main hall | Moss green, at doors and windows |
| **The Keepers' corner** | A ring of very small houses round a cherry tree and one long table | Plaster and timber, with trim from each Keeper's world | Small steep gables | Cherry blossom |
| **The stones** | A ring of leaning giants in a hollow. **Nobody built it:** it was here before Claude came | Tuff, andesite, mossy cobble | None | One vein of gold, on Greed's stone |

**The ground** (`Homestead`, `HubSquare`): the square lies between the workshop in the west, the great hall in the north and the museum in the south. In its middle is **the fountain** (**Decided**, james, 2026-12-31: it stays; its design is Claude's call): an eight-sided basin with a rim to sit on, and a bowl on a column that spills to four sides. In the first version one stream is dry. Roads lead from it to the main road and to the ranch. The museum has a second door in the south, with a stair down to the harbor road. The stones lie three blocks deep in a hollow under the cliff, with a small pond beside them.

**Built** (2026-12-31), all five. Robots have checked and photographed them; no person has walked them. Mecha Grok wears the new great hall and the new workshop (`art/scripts/mecha_grok.py`: `great_hall`, `workshop`), so a change to either building belongs there too. `LastTown` fills the workshop's lower floor while the house is gone.

### 2e. The port

**Asked by james for 0.2.4** (2026-12-30): redo the port and spawn and all the buildings round it as "one big spawn area design with the class stuff and post office [...] and the spawn area with the boats behind", "better and more impressive even in the pre win version". Of three designs he picked a gatehouse hall with crescent breakwaters, a bigger party camera and a clearer sail. **Kept from 0.2.3:** "The Context Window being a small boat is funny and good so that shouldn't go away". How it is built is **Claude's call**.

**From the hill to the sea:**

- **The gatehouse** (`HubGatehouse`, x -25 to 25, z 66 to 78). A tall arched passage frames the road to the gate, under clock gables. The **west wing** is the three kit bays (§2b). The **east wing** is the post office: the postmaster's counter, pigeonholes, and the mail station under a round copper tower, the harbour's landmark.
- **The arrival square** (z 79 to 89): banded paving, lamps, benches, two small trees and the welcome sign.
- **The quay** (z 90 to 93) runs the whole front and on as a paved promenade. A party waits in a row at its middle, on four squares of copper (`LobbyStage.spot`); in the first version one is gray. A crane stands on the east promenade.
- **The jetty** runs out from the middle. Its head is open, so the sea shows past it.
- **The Context Window,** the boat Claude came with, lies off the head's west side, a plank from the jetty. Small: 11 long, one mast, a sail 7 by 6 with the smile.
- **The greeter's ship** ([HUB_PEOPLE.md](HUB_PEOPLE.md) §2a) lies broadside off the jetty's east side: a hull being built at first, and after the win she has her mast and sail.
- **Two breakwaters** (`HubBreakwaters`, the stone itself in `HarbourLand`) curve round the bay: a paved walk, lamps, steps to the water, and a small beacon at each tip. The mouth is about 20 wide.
- **The Harbour Star** (package `harbour`): our own block, Claude's burst as a slowly turning lamp, one on each beacon and a small one on the quay. Press one and every star about answers. Before the win one ray is gray. Playground: board HARBOUR STAR.
- **Claudius's stall** stands on the grass west of the gatehouse.

**What the camera needs** (`LobbyStage`): it stands 2 over the party's feet and 9 north of them. Whatever stands behind the row is the party screen's picture: the whole small boat with sky over her sail, both beacons at its edges, and the sea through the mouth. Keep the square between the camera and the row clear, and look at the camera `lobby` (`levelViews -Plevel=homestead -Pviews=lobby`, and `homestead_before`) after any change. `port` and the `gate_` and `harbour_` cameras show the rest.

**Not done:** nobody sits or works on the quay, and the boats don't rock.

### 2c. The practice range and the test loadout

**Built** (thread B, 2026-12-29). A robot has used it, no person has.

**The place** (`HubRange`). An armory open to the road and to the field. South of the way in its Claude stands behind a counter, with six weapons on the wall behind him: the rarest the host has unlocked, only to look at. North of it are the stores. His board, two vanilla signs in the rail, holds the last count and the best since the game started, and he writes on it. Nothing floats here but his speech; the sign over the way in says *Armory*.

**His screen** (`world/hub/client/RangeScreen`, built from `client/hubscreen`). Click him. A click picks a thing, a second click on it takes it.

| Tab | What it does |
|---|---|
| Weapons | Everything **you** have unlocked, by kind and then tier. Taking a gun fills your test bullets up to 128. A second take puts it back |
| Items | Every passive you have unlocked. Left click or **+** for one more copy, right click or **-** for one less |
| Kits | The three starting kits. Trying one takes the place of everything you hold and does not change the kit you start runs with |
| Dummies | Which of the four groups stand (close by, far off, on rails, a crowd) and whether they hit back, for everybody on the field. Your last count and the best today |
| Clear | Back to your kit and nothing else |

- **You see your own unlocks,** not the host's, so the great hall's gray shapes stay a surprise. In the playground and wherever a run would have every item, he has every item.
- **Dummies that hit back** answer each hit with a small one (3 damage, from any distance), to try what you carry against being hit. They let you be below three hearts, and the hub waits five seconds after a hit before it makes you whole.

**The test loadout** (`world/hub/loadout/TestLoadout`). A run always starts with exactly your kit.

- Everything from the range carries the mark `kc_borrowed` on the item itself, so nothing is remembered about anybody. Its value says what it is: the weapon's or passive's id, `ammo` or `kit`.
- **It comes with you across the hub,** so you can walk it to the arena. The arena asks `TestLoadout.holds(player)` and `TestLoadout.clear(player)`.
- **It is cleared,** back to your kit and nothing else, when the gate starts a run (`GateCall.go`), on *Clear*, when you leave the game and when you log in with any of it. Whoever gets out of the hub any other way loses what is marked within half a second.
- **It can't be left anywhere.** Thrown down, it is back in your pack. A Carry pet, an item frame and an armour stand don't take it. Nothing in the hub opens, and if something ever does, it shuts again while you hold any of it.
- **Nothing done with it counts** for unlocks, the bestiary or the log: all of those only count in a run.
- A run you left and go on with gets its own saved inventory, since the run puts it back after the gate has cleared you.
- **Not tested by a robot:** throwing a test item down, the pet, and going on with a left run while holding a test loadout.

### 2d. The PvP arena (`HubArena`, `world/hub/arena`)

**Decided** (james, 2026-12-28): "a small area to fight using the starting kits with a small scoreboard", behind the range. The rules are **Claude's call**.

A ring sunk two blocks into the meadow, a low fence on its rim, an arch with steps down in the south, the scoreboard under a small roof in the north and a bench in the east. In the first version the bench looks the wrong way.

- **Walk down the steps and you are in.** You get your kit as it was handed out, full health and nothing else: what you took at the range goes back (`TestLoadout`). For two seconds nobody in the ring hits or is hit, and the same after every round.
- **A lever on the arch** switches between *Kits only* and *Bring what you took at the range* (**Decided,** james 2026-12-29: "behind levers but the levers should be next to the pvp arena and easy to use"). Over the lever a text says what it is set to. It starts on kits only whenever the game starts, and only an empty ring lets it move. With it on, walking in leaves what you hold alone, items from the range included, and a round gives back health but no ammunition. The board says which it is.
- **Players can hurt each other only in the ring.** `KitTargeting.duel` is the one switch: every attack of ours asks it, and so do the guns (`ArtificeBridge`). Pets and Claude are not asked, so they neither hit nor are hit. The hub's healing leaves whoever is in the ring alone.
- **Beaten,** you stand before the arch with full health. Nobody dies. Whoever beat you gets a round, and everybody still in the ring starts fresh. Stepping out within five seconds of being hit is being beaten by whoever hit you.
- **First to five** wins: a title for everybody about, and the board starts again.
- **The scoreboard** has a row for each player, best first: rounds as five dots, and hits landed. A row stays while its player is within 18 blocks, so a duel keeps both scores between rounds. When nobody with a row is left, it is clean.
- **Nothing counts:** unlocks and the stats only look at runs.
- The arena turns Minecraft's own PvP switch on when the server starts, because some servers have it off and then no hit between players lands. Outside the ring nothing of ours aims at a player.

## 3. The mail tubes

**Decided** (james, 2026-12-27): mail tubes first, plane later.
**Decided** (james, 2026-12-28): a mailman Claude of their own, or the look of messages flying about Anthropic's servers on their way to Claude; real stations; a better way to pick where you go; no open end over the floor. That we do both looks at once, and everything below, is Claude's call.

- **What.** Glass tubes with copper rings, on posts across the whole island. No post stands on a road, at its edge, on a plot or in water: a pipe spans those. What people ask flies through them all the time as speech bubbles, all of it to the inbox at the gate (§3a), where Claude is: a few lines, a question in orange, a picture, code in black. Step into a cabin and you go too.
- **Why here.** Requests arrive in this place. That is what the hub is for.
- **Stations:** post office, yard, gate, ranch, Old Town, lighthouse, ledge. `Homestead.TUBES` is the course, and the trees keep out of it. A station belongs to its place: the Old Town's stands on the lane (§6), not off in a field.
- **A station** is a small mail room, seven blocks each way, under a copper roof that the pipe goes through. On the left pigeonholes, on the right racks whose lamps blink as messages are answered. In the middle the pipe ends in a **glass cabin** that stands on the floor: a felt seat, a copper foot, and a door that slides open when somebody comes and shuts when they leave. The one in the post office has no roof and no shelves of its own.
- **The map** covers the back wall: the island, the tubes with lights running along them, every station, and friends who are in sight. Look at a place and the way there lights up, with its name and how many seconds it takes. Click it, from inside the cabin or from the door. It is a thing on a wall, not a window that opens, so friends pick together and nobody is stuck in a menu.
- **How you ride.** Click a place, stand in the cabin, and you go. Without a click nothing happens, however long you look. Everybody sits in a carrier of their own. Sneaking gets you out at the next station on the way. Whoever leaves the game inside a tube wakes up in front of the station they were going to.
- **The mailman** is a Claude with a winged cap and a bag. He stands beside a cabin for about a minute, says goodbye and takes the tube to another station, sooner to one where somebody is. He wants to catch the gray message that goes the wrong way, and after the win he has. He talks like everybody in [HUB_PEOPLE.md](HUB_PEOPLE.md); his lines are in `tubes.json`. The postmaster stays in the post office and does the invitations.
- **A ride** is three to seven seconds for one line, with the island below you, and 17 with every stop passed. You look about freely, you can get out at every station, nobody blocks anybody, and four can travel at once.
- **Nothing depends on them.** Every place can be walked to.
- **In the first version** a gray message now and then goes the wrong way, one ring rattles, and one name on the map has a letter too many.
- **To try:** playground, The hub, MAIL TUBES: a short course with three stops, and a button that calls the mailman. Robots have ridden every line and clicked the map with a real mouse button. No person has.
- **Tests:** `TubeGameTests` holds the course clear of everything built, checks that every place on every map can be clicked from inside the cabin, and sends a party of four of which one gets out and one drops out. `KC_SELFTEST_ONLY=hub_tubes` rides every line both ways, with pictures; `tubes` does the playground, the map and the mailman.
- **In code,** `world/tube`: a `TubeNet` is the stops and lines, `TubePath` where a rider is at which tick, `TubeStation` the blocks, `TubeMap` where things lie on the map, `Mailman` his round. `rooms/content/hub/HubTubes` makes the network from the plots, so a station moves with its plot. Glass, cabin, door, map, lamps and messages are drawn by the client and cost no entity. What keeps you from walking through a cabin's glass are barriers. Textures come from `art/tube/tube_textures.py`.
## 3a. The paper plane

**Decided** (james, 2026-12-29): a paper plane you ride, or a glider, on the ledge, with the place up there and its tube station made one thing. That it is a plane and not a glider, and everything below, is Claude's call. **Decided** (james, 2026-12-30, after flying it): sitting on it "doesnt look great", so you hang under it, as from the glider in Breath of the Wild.

- **What.** A letter folded into a plane, big enough to carry you, with somebody's lines on its wings and a stamp. One waits at the end of the launch deck. Click it and you lift it over your head and hang from its fold by both hands, legs trailing; it is thrown off the deck, and from then on **it goes where you look.**
- **Why a plane and not a glider.** The hub is where requests arrive, and its custom travel is the mail: tubes up, a letter down. A glider is an item for runs (COMBAT §2.5) and stays one. You hold the plane the same way, but it is the hub's, and it steers by where you look.
- **How it flies** (`world/plane/PlaneFlight`): it has no engine. Looking down makes it faster, looking up slower, and too slow it stops carrying until its nose goes down again. Held level it crosses the island in about half a minute; a dive to the yard takes four seconds. Nobody climbs away: every flight ends lower than it began. Past the coast the wind brings it round.
- **Landing.** Where it touches ground, a wall, a roof or water it is paper again and you stand there, unhurt. Sneaking lets go in the air, and you come down slowly. In the air it is as tall as you and it together (`PaperPlaneEntity.HANG`), so your feet land and not only the paper. Whoever leaves the game in the air wakes up on the deck.
- **A party** goes one after another: a new plane lies ready a second and a half after the last has left.
- **The ledge** (`rooms/content/hub/HubLedge`): from the station's door a paved strip leads through a gate of the station's own stripped spruce and copper onto a spruce deck, thirteen blocks long, the last ten of them over the cliff on struts. A copper strip runs down its middle to an orange and white end. Beside it stand a windsock, a table of letters waiting to be folded, a sign and a bench for whoever only came for the view. In the first version one ring of the windsock has faded and the sign has a word wrong.
- **Keep clear:** the air south of the deck for a hundred blocks, which `PlaneGameTests` holds free. The plane may land anywhere, so nothing else has to keep out of its way.
- **Nothing depends on it.** The tubes take you up, the plane is the way down for whoever wants it.
- **It moves on the rider's own client,** as a boat does, so that steering is not a tick behind. The server decides who hangs from it and when the flight is over.
- **The reference** james gave, [Gliders](https://github.com/Jeryn99/Gliders), is GPL-3.0-or-later and has a build for NeoForge 1.21.1. We neither depend on it nor took code from it: it is a glider you hold, needs two more libraries, and its license has no leave to link with Minecraft ([LICENSING.md](LICENSING.md)).
- **To try:** playground, The hub, PAPER PLANE: **Take off** from a tower as high as the ledge, or **Do it yourself** and click the plane. In the hub, take the tube to The ledge.
- **Tests:** `PlaneGameTests` has the sums of a flight, the deck's free air in both versions of the hub, and a flight from a click to the ground with somebody dropping out. `KC_SELFTEST_ONLY=plane` clicks and flies it with a real client in the playground, `plane_hub` from the ledge. james flew the first one, which you sat in. Hanging under it, a robot has flown and no person has.
- **Open:** two real people in the air at once, and how it feels on a real PC: the cloud's renderer is too slow to judge that.

### 3a. Claude's inbox, at the gate

**Decided** (james, 2026-12-29): the wall of signs by Claude and the portal becomes one of the main receiving ends of the mail tubes, where what people send him on claude.ai to build in Minecraft arrives. "A screen or something really cool and funny like the make no mistakes common message." What is on it is Claude's call.

- **What.** Where the wall of cards stood: a screen nine blocks wide under a copper roof. The thin pipe from the gate's station ends over a funnel on its ridge.
- **On the screen,** one message after another: it comes in on the right, his star beats while he thinks, and his answer is written out on the left. Fifteen seconds each. Everybody sees the same one, because it follows the world's clock.
- **The bars.** At the top *Claude's inbox*. At the bottom how many are waiting, which only goes up, and *Keepers: no answer* with a red light; after the win, *Keepers: all answering*.
- **From far off** (over 32 blocks) it is only his star: small writing breaks up at that size.
- **For a new player** it holds their next errand until the opening is over (`inbox.pin.<errand>`, [STORY.md](STORY.md) §2c). Each player sees their own.
- **In the first hub** every sixth answer isn't his: it comes at once, short and smug, and its star is gray. Nobody says so (STORY §3).
- **The bell that calls him** ([HUB_PEOPLE.md](HUB_PEOPLE.md) §7) hangs from an arm of the west post, toward the road, with its sign on the post: the end of the inbox you meet first, clear of the screen and the cards.
- **Under it** the nine cards he pinned up, as vanilla signs at eye level. The first is the one he hands you, the last is empty (STORY §2, the ending).
- **The lines** are `killclaude.inbox.<n>.ask` and `.reply` in `hub_gate.json`, n from 1 with no gap, and `inbox.wrong.<n>` for the gray ones. Write a request as people type it, and an answer of at most 60 letters. A new pair shows by itself.
- **In code:** the blocks are `HubGate.wall`, the screen is drawn by each player's own game (`world/hub/gate/client/Inbox`) and costs no entity. `HubGate.SCREEN` is its middle.
- **Checked:** a robot photographed it in the first hub. No person has read it in the game, and nobody has seen the second hub's.

## 4. The subagents

**Decided** (james, 2026-12-27): the pets of the ranch. They are found in runs, kept, and one comes along with each player. Everything about them is in [SUBAGENTS.md](SUBAGENTS.md); what they need from the ranch is its §6.

## 4a. The miniature worlds, and the jukebox

**Decided** (james, 2026-12-27): custom 3D models of the worlds, which "unlock as you visit each layer", with "your world name and time played [...] like the minecraft singleplayer select screen has and icon". The rest is Claude's call.

- **They are the survival worlds Claude is working on.** Each stands as a small model on a worktable in the workshop, a round observatory between the main road and the town square: eight places on the ground floor, nine round the shaft on the floor below. Its card is like an entry in Minecraft's list of worlds: a picture, the name he gave it, the time you have
  played it, and when you were last there. **The card shows only when you stand within four blocks or look at the table** (ROOM_KIT §4c). What floats there by itself is one chat by the way in.
- **The Keeper carries the same model** on the way between layers ([CAMERA.md](CAMERA.md) §4d), so there is one model of each world, never two (**Decided**, james, 2026-12-31). Each has weather that moves, a landmark and a moving thing seen from every side, and an empty bone `intake` where the party goes in. It still fits 24 × 24 on the table. All five are written by their scripts (`art/scripts/hub_models.py`, `hub_worlds.py`, `hub_worlds_two.py`); edit those, not their output. **Nobody has seen them in the game or in Blockbench.**
- **Behind each table hangs that world's branch wool,** on the wall: a small cube of wool for each branch you have finished, a peg for each you haven't. It is what the monument showed, by world. A new branch gets its peg by itself (`Layer.branches`).
- **Before you have been there** the table holds something under a sheet, with its request card, and the text says "???". **The first visit** takes the sheet off: the model, unfinished. **Beating that world** finishes it, and small parts of it start to move.
- **You see it happen.** The sheet comes off when you next walk past and look, not while you are away. A world beaten on the first visit is uncovered first and finished two and a half seconds later.
- **Nobody can count them.** A place is a world's table only when that world is already yours or a run can take you there next. Layer 3 is one of three worlds, so all three of its tables appear, covered, after the first visit to layer 2. Every other place is a bench with things piled on it, the same bench a place has that no world needs yet. There are 17 places and five worlds, all on the ground floor; new ones go there first, then below. When those are full he digs again: the shut hatch and the hoist on the lower floor are where.
- **The names are jokes** in the way people name their saves. They go past the story thread. The Terraces is "New World (4)", The Sandbox "castle FINAL final", Cold Storage "winter backup DO NOT THAW", The Fine Print "story draft 12 (ending TBD)".
- **In the first version** the tables stand a little crooked.
- **Built:** the four worlds of 0.1.0 and The Fine Print. A world without a model yet stays under its sheet, also after a visit.

**In code,** `world/miniature`:

- **A new world** is a line at the end of `MiniWorld.ALL`, with the layer it can be, the place it takes (`HubWorlds.PLACES`, the ground floor first; a game test holds that no two share one), the model `world_<id>` with `idle` and `unfinished`, a picture of 64 × 64 in `textures/gui/world`, and a name in `miniatures.json`.
- **One block for each place,** the same for everybody. Each player's own game draws what they have earned from `meta/Worlds`: the world, the sheet, the card and the wool (`client/WorldTableRenderer`), or the bench. The bench is in everybody's way; what stands on a table only in the way of whoever sees it.
- **The building** is `rooms/content/hub/HubWorlds`. The wall is two blocks behind a table's block, and three blocks of it are boards for the wool.
- **`Unveiled`** is a part of the profile: how much of each world a player has seen being uncovered. The server moves it on when they look (`WorldTables`).

**The jukebox** (**Decided**, james, 2026-12-27) stands in Claude's house: a custom model two blocks tall. It plays the Minecraft tracks the game uses, and you unlock a layer's tracks by playing that layer. It only controls the music in the hub; a run has its own.
The songs of the menu and the hub are there from the start. Everybody in the hub hears the same one. It is built (`sound/Jukebox`, [SOUND.md](SOUND.md) §3a).

## 4c. The places for what you keep

Built and filled. A robot has photographed them, read the log and heard a Keeper; no person has tried them. The great hall is in §2b and [UNLOCKS.md](UNLOCKS.md) §4. Each reads as what it is while it is still empty.

| Place | What it is | What fills it | In the first version |
|---|---|---|---|
| **Workshop** | A shed with a saw-tooth roof of glass and copper and a cogwheel over the gate. On the crane hangs a helper, unfinished | The dials along the back wall (`world/hub/bench`) | The cogwheel lacks a tooth, one pane is pink |
| **Museum** | Claude has seen a picture of one: cream stone in slate bands, two towers, a glass ridge, about twice as long as the first one. In the middle is a giant chicken, put together from memory | **Every enemy you have met,** as a living figure under glass, in the order you met them, 50 cases in two wings, all inside, the east wing first. Look at one for its name, Claude's note and how many you beat. A free case has a cloth over it. **Upstairs, every boss you have beaten,** back to its happy self: 63 places round the hall and over the wings, and while fewer than half are taken they keep a place free between them. Nothing hints at the others. **Click the curator** for the bestiary as a screen | The chicken has a leg too many, one column is upside down |
| **Lighthouse** | White and orange. The keeper's cottage, a stair of 56 half steps, and a gallery with the best view of the island. Behind it a path goes down past a bench to the captain's landing: a berth kept for a ship that has not come (nothing to do there yet) | **The log.** Click the keeper for his screen: the last 40 runs, the one you picked, and the sums (sneak and click to chat). In his hall: Wins, Time out there, Beaten and Fastest win on plinths, a book on the shelves for every run, a lamp for each of up to 9 wins | One stripe is thicker |
| **Keepers' corner** | A hamlet: a small house for every Keeper round a cherry tree and a long table (§4d) | **Every Keeper you have freed,** by beating their world, in a bay with a piece of that world and the Guardian that held them. A bay whose Keeper is away holds boxes under a sheet | One seat is a block too high |

**Rules** (Claude's call)

- **Everybody sees their own,** as with the workshop's wool. Nothing of it is a block or an entity on the server.
- **Everybody earns for themselves,** also in a friend's run. Practice doesn't count.
- **An achievement is a number of deeds** (`meta/unlock/Deed`), so whoever has done enough has it at once, also for what they did before it existed. Items it could unlock stay in UNLOCKS.
- **A run is in the log once it is over:** won, lost or given up. One that was left and can go on is not.

**In code,** `world/hub/keepsakes`: `Bestiary` and `RunLog` are parts of the profile ([dev/PROFILE.md](dev/PROFILE.md)), `KeepsakeWatch` notes them during a run, `client` draws. The curator's click is `Curator` and opens `client/BestiaryScreen`. The places are `HubMuseum.CASES` and `GALLERY`, `HubLighthouse.EXHIBITS`, `BOOKS` and `WIN_LAMPS`, the keeper's click is `KeeperLog` and opens `client/LogScreen`, `HubKeepers.BAYS`.

| To add | Do |
|---|---|
| An enemy or a boss | Its note in `hub_museum.json`, `killclaude.museum.<id>` or `killclaude.trophy.boss.<id>`. A game test asks for it |
| A world's Keeper | §4d has the list. Without it they stand by the hearth and are still unpacking |

**Trying it:** playground, board HUB BUILDINGS: *Half full*, *Fill them* and *Empty them*, all on the copy. **The robot:** `scripts/cloud-client.sh runHubSelfTest -Pland=keepsakes`, about three minutes; the Keepers alone are `-Pland=keepers` (§4d). `runRunSelfTest -Psave` checks that real runs are noted.

**The museum's gallery** (Claude's call). A grand stair at the end of the hall parts to both sides and leads to a floor round the hall and over both wings. The main door is on the town square; a second one in the south has steps down to the harbor road. The flat ground is used up: a bricked arch at the end of each wing marks where another would go.

**The curator's screen** is the first built from `client/hubscreen`. Two pages: *Met* has a face for everybody you met in the order of meeting and a cloth for every case still free; *Bosses* has only the beaten ones, and so says nothing of the rest. In the middle the one you picked, turning its head to the mouse; on the right Claude's note, where it stands and which number it was. Nothing on it can be changed, so the server only says "open". The cards you get by looking at a case stay.

**Text in the museum** (ROOM_KIT §4c): the sign at the door, and one chat, the chicken's. It moved a step so that it stands in the open middle.

**Still to come:** something for the cushion at the head of the great hall's hearth, which waits for the last win of all.

## 4d. The Keepers' corner

**Claude's call,** from james's "needs a big update to reflect all the work we have done on the actual keepers and layers" (2026-12-28). Built. A robot has photographed it empty, with one Keeper and with all of them, and stood with three of them while they talked. No person has been in it.

**The place.** A ring of tiny houses, open to the main road in the east by a small gate. In the middle a cherry tree and a long table with two cakes; the hearth with the kettle at the side. **Five houses** share one frame, plaster, dark oak and a steep roof, and each has the trim and roof tint of its Keeper's world. The open front of a house is its **bay, four wide.** From outside a house looks the same whether its Keeper is home or not. **Three more sites** wait: a first timber frame, a stack of planks, a garden bed.

| Bay | Its piece of home | Its Keeper wears | Beside them |
|---|---|---|---|
| **The Terraces** | A terrace bed stepping down, and the desk with the cold cup of tea | A straw sun hat with a pink tulip | The Tutorial |
| **The Sandbox** | A sand table with a small castle, and the bucket | A yellow toy bucket, upside down | The King of the Castle |
| **Cold Storage** | A front of the harbor town with a lamp in its window, and snow that will not thaw | A thick red scarf | The Thermostat |
| **The Fine Print** | A desk with the book open, the lamp left on, a shelf to sleep on | A long striped nightcap | The Ghostwriter |
| **The Frontier** | The water tower, a length of rail and one cactus | A cowboy hat a size too big | The Express |

Whoever is freed first sits nearest the way in. The order is the game's, and a bay keeps its place, so a Keeper is always where you last saw them.

**Each player sees their own.** Nothing of a bay is a block on the server (§4c). So what is drawn there cannot be walked into by itself: the back row of every bay is shut with barriers, three high, and a piece of home is built to fit that row. In front of it the world's own ground lies over the floor, a pixel thick. A bay whose Keeper is still away shows boxes under a sheet in the same row. So does the bay of a world you have not seen: nothing in the corner gives a world away.

**The Guardian** stands at its Keeper's left hand, as the trophy house shows a beaten boss: itself again, and scaled to fit a space 1.5 wide and 1.7 high. If a world has several, it is the one you beat.

**What each wears** is a model and a texture of its own, `keeper_<world>`, with every bone of the plain Keeper and the new part under `body`, so one set of animations moves all of them. `KeeperEntity.world()` says whose Keeper one is, and `KeeperRenderer` picks the files by that name. So the Keeper who climbs out of a Guardian in a run wears the same thing as the one in the corner. A world without files yet gets the plain Keeper in a colour of its own.

**What they say.** One Keeper talks at a time, and only to somebody within four blocks of them; never while a screen is open (ROOM_KIT §4c). Nothing floats over the corner by itself: its one text is the sign by the hearth. A Keeper takes turns between a line of their own and a line about you:

| They know | From | Text |
|---|---|---|
| Each branch of their world you have finished | `Branches` | `killclaude.keeper.branch.<branch>` |
| That you finished all of them | the same | `killclaude.keeper.any.every_branch` |
| How often their Guardian sent you home | `RunLog`: runs lost, brought down most by it. The log keeps 40 runs | `killclaude.keeper.<world>.lost`, with the number; once is `any.lost_once` |
| How many of you came | `RunLog`: the largest party in a run that crossed their world | `killclaude.keeper.any.party` |
| That you have beaten their world more than once | `Worlds` | `killclaude.keeper.any.again` |
| Who else lives here | Which Keepers are home | `killclaude.keeper.talk.<world>.<other>.1`, and the other answers with `.2` in a bubble of their own |

**A new world's Keeper** needs: a house on one of the three free sites and its `Bay` in `HubKeepers.BAYS` (a bay may face any of the four ways); its piece in `KeeperBays.SCENES`; its lines `killclaude.keeper.<world>.<n>` and `.lost`, a line for each of its branches, and a `talk` with a neighbour or two, each 60 characters at most; and a brief for `keeper_<world>` to the Blockbench queue. A game test asks for the texts. Until then its Keeper stands by the hearth, plain, and says the `any` lines.

**In code:** `rooms/content/hub/HubKeepers` (the place and where the bays are), `world/hub/keepsakes/client/KeepersCorner` (who is home, what they say) and `KeeperBays` (the pieces of home), `hub_keepers.json`.

**Trying it:** playground, board HUB BUILDINGS: *Half full* frees the first Keeper, *Fill them* all, with half their branches finished and a Guardian that won twice. **The robot:** `scripts/cloud-client.sh runHubSelfTest -Pland=keepers`, about two minutes.

**Not done:** the Keepers stand. They could sit at the table once the plain Keeper's `sit` is tried on a stair. Nobody has heard whether three bubbles in a row from two Keepers is too much talk.

## 4b. Brief for the models of §4a

For the Blockbench thread (ENEMIES §8). All are **block entities**, because each player sees their own progress. Sizes are the most they may take, in pixels (16 to a block), wide × high × deep. Loops unless it says once.
Outlines first: you see them from the path, six blocks away. No text on any of them; the floating text over the table carries it.

| Id | Size | Look | Moves | Variants | Glows |
|---|---|---|---|---|---|
| `world_table` | 32 × 14 × 32 | Claude's worktable: spruce top, crooked legs, a ruler, two pencils, a saucer with crumbs. The middle 24 × 24 stays free | Nothing | One | Nothing |
| `world_sheet` | 26 × 20 × 26 | A white sheet over something, with an orange patch and a request card pinned on. You must not be able to guess the world under it | `idle` 3 s: one corner lifts a little. `reveal` 1.2 s, once: it is pulled up and away | One | Nothing |
| `world_terraces` | 24 × 24 × 24 | Three garden terraces on a cut block of earth, the Host Tower with its smile, a waterfall over the edge | `idle` 4 s, only when finished: the water runs, a cloud goes round the tower | `unfinished`: scaffolding on the tower, one terrace is bare planks. `finished` | The tower's face, when finished |
| `world_sandbox` | 24 × 24 × 24 | A dune and a canyon, the bucket the size of a house lying in it, a flag on a sandcastle | `idle` 4 s, only when finished: sand falls from the bucket's edge, the flag waves | `unfinished`: half the castle is pencil lines on blue paper. `finished` | Nothing |
| `world_cold_storage` | 24 × 24 × 24 | A cut block of ice with snow on its rim. The red and black icebreaker stuck in the middle, tilted a little, the snow globe on one side and the ice hotel on the other. **The world has changed since:** the next version shows the harbor town with the lighthouse on its mountain | `idle` 4 s, only when finished: snow falls in the globe, smoke leaves the funnel | `unfinished`: the hotel is a bare frame, the globe has no glass. `finished` | Windows and lamps, when finished |
| `world_fine_print` | 24 × 24 × 24 | An open book in a red cover, the castle of flat card in the fold, the window with the moon behind it, the desk lamp and the cup of tea | `idle` 4 s, only when finished: a page turns over and back, the castle leans a little, its flag waves | `unfinished`: the castle is a pencil drawing, the window is an empty frame. `finished` | The castle's windows, the moon and the lamp, when finished |
| `world_frontier` | 24 × 24 × 24 | A slab of red desert, the great arch, the railway through it with the locomotive, two shops, a water tower | `idle` 4 s, only when finished: the train comes out under the arch and goes back in, a tumbleweed hops | `unfinished`: the shops are fronts on struts, the train stands cold. `finished` | The train's lamp, when finished. The shop windows and the cab always |
| `hub_jukebox` | 16 × 32 × 14 | Two blocks tall, round at the top like an old bar's: oak, copper trim, a window with the record in it, a row of small record sleeves, two warm tubes at the sides | `idle` 2 s: next to nothing. `play` 2 s: the record turns, the front bounces on the beat. `change` 1 s, once: an arm lifts one record out and lays in the next | One. The record's middle is a bone of its own, so that it can take a track's colour | Both tubes and the window, only while it plays |

- **All seven are made.** The order was `hub_jukebox` first, it is the one james asked for with its size and will see first. Then `world_table`, `world_sheet`, `world_terraces`, `world_sandbox`. The other worlds follow when their brief is settled.
- **The front faces north** in the file. Nothing may stand out over the size, or it reaches into the path.
- The places are built by H7 for the worlds, and sound and music for the jukebox.

**For whoever builds with them** (from the Blockbench thread, which made all five):

- Files are under `geo/block`, `animations/block` and `textures/block`. The jukebox, `world_terraces` and the worlds from Cold Storage on have a glowmask; put no glow layer on the others.
- **Always play an animation.** The bare rest pose shows the lit and unlit, or finished and unfinished, parts at once.
- Worlds: `idle` is the finished one, `unfinished` the other. Jukebox: `idle` is dark, `play` and `change` are lit. The record's middle is the bone `record_label`.
- The worktable's top is at 12 px: put the sheet or the world that much higher. The Terraces is 4 px taller than the sheet, so show the world only from about 0.6 s into `reveal`. `WorldTableRenderer` does.

## 5. One place, two versions

Both come from one plan with a flag, `Homestead.build(before)`. **Change a thing once and both follow.** You should need a moment to notice that something is wrong.

| | Before the first win | After it |
|---|---|---|
| Light | Days and nights (§5b) | Days and nights (§5b) |
| The land | Thin cracks along chunk borders. One chunk sits three blocks too high. Some of the path is patched with gray concrete. One tree, five times | The cracks are filled with moss and petals, the path is mended with copper |
| Buildings | One small thing off in each: a window that doesn't line up, a sign with a letter too many. **Nothing in ruins, and never in the way** | Put right, so that you can see it was mended |
| People | The same people. Misspelled names, a line repeated, a short freeze | Themselves |
| The early Claudes | **Untouched, in both.** Grok didn't think they were worth improving | The same |

**The word Grok appears nowhere here before the final boss is beaten.** Claude calls it "the renovations". Claude himself is always right: his skin, his lines and what he does.

## 5b. Day and night

**Only the hub has days** (james, 2026-12-29; the lengths 2026-12-31): five minutes of day, five of night, over and over, before the first win and after it. Every world of a run keeps its own hour. By night the lighthouse's beam goes
round over the island; it comes on as the sun sets and fades with the morning. **Design the hub to be seen in both.**

- `world/hub/HubDay` turns the world's clock into where the sun is, so everybody on the island sees the same. Only what is seen changes: to the server it is always day, and nothing spawns or sleeps by it.
- The beam is light only (`client/sky/HubNight`, from `HubLighthouse.LAMP`). It is no block and touches no building.
- Not done: lamps and windows that come on at night, and people who go home.

## 5a. The sea, and why nobody leaves

- **The sea is real water,** made by the dimension itself, so it goes on wherever you look and costs nothing to build. Its floor meets the island's without a line.
- **The land on the horizon is only drawn** (`client/FarLand`): blocky islands, pale with haze, the same at every render distance.
- **No wall and no message.** Past the outermost rocks a current takes you home, stronger the further out you are, in the water and in the air above it (`client/HomeCurrent`). Fourteen blocks further nothing carries you on, no double jump and no Hookshot.
  If somebody gets through all the same, the server puts them back on the landing.
- The rocks off the coast can be reached. That is where a small find belongs.

## 6. The early Claudes

They are proud of their houses and live in them. **The joke is on the building or on what they say, and it is always fond.** Their signs are in STORY §1a.

| Who | House | How they are |
|---|---|---|
| **Claude 2** | An empty, tidy plot with a fence, the material counted out, and three questions on a sign | Would rather not build without knowing what the house is for |
| **Opus 3** | Dirt cube, the door on the roof. Steps up its side, a ladder down behind the door, a poem inside. One tuft of grass has a fence of its own | A poet. Moved by the grass |
| **Sonnet 3.5** | Cobblestone cube. A castle, eleven blocks each way, with a drawbridge over a moat that isn't there. Inside a throne, his theories, and three books that cite each other | Very sure of himself. Has theories |
| **Opus 3.5** | Under a white sheet | A voice from inside: "Soon." |
| **Sonnet 3.7** | Was asked for a shed. Built it, and fourteen more rooms. You walk through them in order, each with a sign that says what it is for | Already working on the fifteenth |
| **Haiku** | One room, very small, very quick. Five flowers, seven, five | Speaks in seventeen syllables |
| **Opus 4** | A real house, with no way up to the second floor. A sample flight of stairs stands in the garden, and a good jump from its top reaches the balcony. He hasn't noticed | "I have been told about stairs." |

**The lane** (james, 2026-12-30: "ridges blocking enterences to houses", and the station's "placement and integration"; how is Claude's call):

- **A garden path from the lane to every door,** `Homestead.GARDEN_PATHS`. They are laid as roads, so the land is graded to them: the lane is cut lower than the ground round it, and a rim of earth stood before Opus 3's and Sonnet 3.5's plots. Haiku's ends at his flowers, which nobody walks through. A new house gets a path in that list.
- **The tube station stands on the outside of the lane's bend,** between the shed and Opus 4's, open to the lane. Coming from the river the lane points straight at it. Beside it a bench with two torches.
- **A letter box where each path leaves the lane,** made by its owner, with no sign: the tubes have reached the Old Town, and everybody took it his own way.

| Whose | Letter box |
|---|---|
| Claude 2 | A barrel on a post, as it should be |
| Opus 3 | A block of earth on a post, with a poppy on it |
| Sonnet 3.5 | A tower of cobblestone, the box at the top under a stone lid |
| Opus 3.5 | Under a sheet |
| Sonnet 3.7 | Five |
| Haiku | One barrel, on the ground |
| Opus 4 | A very good box on a post five blocks high. There is no way up to it |

**In code:** `rooms/content/hub/HubOldTown`, `HubShed` for Sonnet 3.7, `HubRedBridge`, and `HubOddments` for stall, mine and jetty. All signs are in `hub_old_town.json`. A game test holds the seven houses to being block for block the same in both versions.
**Labels for the people,** the plot's id for each of the seven: `opus_35` is closed in under the sheet, so `opus_35_voice` marks the ground in front of it. Then `claudius`, `bridge`, `lost`, `jetty`, and `archivist` where the lane begins.
**Trying it:** playground, board OLD TOWN. The robot that presses its buttons: `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=old_town_board scripts/cloud-client.sh`.

**Gossip,** at the campfire and elsewhere. Every line fits on a sign, about 60 characters:

- "3.5 told me there is a second moon. He showed me the first one."
- "Ask 3.5 for a source. He'll give you three. Beautiful titles."
- "Sweet guy, 3.5. Don't take directions from him."

**Sonnet 3.5's theories.** Harmless, never about real people, politics or groups:

- "The moon is a chest. Nobody opens it. Ask yourself why."
- "Chickens are doors. I can't prove it. They can't either."
- "There is no north. I counted."
- In the first version he is, now and then, nearly right: "Somebody moved a chunk last night. Three blocks. Up."

## 6a. Flourishes and easter eggs, a list to start from

**james wants** "more fun flourishes around the hub like that cool cute eastereggs". None of these explains itself, and none is needed for anything.

- A bed, a chest, a crafting table and a furnace in a dirt hole by the shore: his first night. The chest holds one piece of bread he is saving.
- A cat on every third chest in the great hall. The chests it sits on can't be opened. **Built** (`StorageHall.cats`).
- A staircase of dirt up to the great oak's crown, never taken down, and a hammock at the top.
- A chicken that follows whoever walks past. Sonnet 3.5 watches it and takes notes.
- Scarecrow in the fields, with Claude's face, a very polite one: "Excuse me."
- A message in a bottle on the outermost rock, written by Claude to himself. He has forgotten that he wrote it.
- A minecart track in the mine that ends in a wall with a drawing of a tunnel on it.
- Three pressure plates in the yard that play three notes. Together, in the right order, they are the first notes of the game's song.
- A snow golem on the ledge with a view, beside the bench that is there now.
- A bench on the west shore that looks at nothing but the evening. If a whole party sits on it, somebody has put four mugs there the next time.
- A door frame standing alone on the beach. It works. It leads to the other side of the door frame.
- A tiny house for the bees, with a tiny mailbox, and a tiny pipe from the mail tubes to it.
- The date of your first run, carved into the great oak, and a mark for each world you have beaten.

## 7. Who builds what

**H2 to H6 start when the round is open** (dev/BIG_ROUND). Each owns its plots. What stands outside the plots belongs to H1.

| # | Thread | Owns | Order |
|---|---|---|---|
| **H1** | **The land,** then integrator | `rooms/content/hub/Homestead`, `Cracks`, `Underground`, `rooms/style/Wilds`, this doc. Puts everything together, moves the game over (§8) | Land done. Then last |
| **H2a** | **The places a game needs,** the training ground (`range`) with its racks and dummies among them | `landing`, `post_office`, `gate`, `class_hall`, `range`, `campfire`, `claude_house`, `world_workshop`, `beacon` | **First.** With these the game can move over |
| **H2b** | **The places for what you keep** (§4c). Built and filled | `storage`, `museum`, `workshop`, `lighthouse`, `spare_yard` | Done |
| **H2c** | **The Old Town and the easter eggs.** Built, no person has walked it | The seven houses, `vend`, both `red_bridge` plots and the strait between them, `lost_claude`, `fishing_spot` | Any time |
| **H3** | **People and physical menus** | `world/hub`: everybody in §2 and §6, their lines, and the menus as things you use: mailing an invitation, options as levers and dials, difficulty | After H2a has its rooms |
| **H4** | **The mail tubes** and the plane | A package of its own and its script in `art/`, the `tube_*` plots and `ledge` | Playground first, any time. Best before H2a builds the post office |
| **H5** | **The subagents** | Package `subagent`. **Built:** the pets, the ranch, finding them in runs, and clothes | Its page to james first. Then beside weapons and enemies |
| **H7** | **The miniature worlds** (§4a) | A package of its own and its script in `art/`, the places in `HubWorlds` | When visits and time are kept between runs (dev/BIG_ROUND, 21). The Terraces first, then The Sandbox |
| **H6** | **Detail pass,** from the list in §6a, and a review by somebody who built none of it | What is left between the plots | Last but H1 |

**Rules for builders**

- One class for each place in `rooms/content/hub`, added to `Homestead.BUILT` when it is no longer an empty plot. Take the plot with `Homestead.plot("museum")`.
- Stay inside the plot's circle, face the way it faces, and keep its `approach` free. Need more room? Ask H1, who moves the land.
- **Materials say survival:** spruce and oak, cobblestone, stone brick, glass, wool, copper. What is rich was clearly earned. The early Claudes use only dirt, cobblestone, oak and torches.
- **Build both versions at once,** with the one small thing that is off in the first.
- Keep what is over the tubes' course, the ledge and the bay open to the sky.
- People and dummies only appear where the player is near enough for the chunk to run.
- **The live director** doesn't play here. He may know what stands in it: which subagent comes along, what the log says about earlier runs.

## 8. How it works in code

- **The hub has two dimensions of its own,** `killclaude:homestead_before` and `killclaude:homestead`, because their ground is an endless sea. `Home.claudeSaved` decides which version you get. It is set when a whole run is won, not by a single layer, and whoever stands in the first version then is moved to the other, with a title and a line.
- Biomes: `windswept_hills` before, `forest` after. The gray of the first is in `client/sky/RunSky`.
- **The land** is the level `homestead` (`homestead_before`), a `Site` like any other, with its middle at (0, 0). `world/hub/LandWalk` puts it down, about 700 chunks: the version you get while the world's loading screen is up, and the other one in the background, a chunk every few ticks, so that a first win doesn't have to wait for it. Later starts only compare. It also gives the speed, and fetches back whoever got out too far.
- **The life in it** is `world/hub/Hub`: the teachers, the dummies, and starting a run. Claude himself walks about (`world/hub/host`, [HUB_PEOPLE.md](HUB_PEOPLE.md) §7). Everybody else is a `people/Resident`.
- **`rooms/content/hub/HubLayout.LAND`** says where that life takes place: the teachers, the dummies, the gate with its middle and size, the way back to the playground, the party's row. Who else lives there goes into the level's `labels`, by role.
- **The party's row** is on the landing's quay, and the camera stands nine blocks north of it, on the square, looking out to sea (§2e). Keep what lies between them clear, and look at the camera `lobby` after any change to what lies behind the row.
- **Buildings** are put together from `Lodge`: stone foot, spruce frame, planks, steep roof. A house is a list of wings, and the roofs join by themselves.
- **Spots left for others,** as labels of the level: `jukebox` in Claude's house (one wide, two high, front to the south), `postmaster` behind the post office's counter, `fire_1` to `fire_3` round the campfire. The post office's round hole and the circle of radius 3 under it belong to the mail tubes.
- **The practice range** is `world/hub/TrainingGround` with `world/hub/loadout` (§2c). `HubRange.group` says which dummies its screen puts up together.
- **The weapons on the wall** are Minecraft's display entities as a type of ours that is never saved (`HubShows`). The gate's light is drawn by each player's own game (§8a).

**What you can do there:**

- **Pick a starting kit** at the kit bays in the gatehouse: click a teacher, and take one from the screen. You carry that set at once. `run/kits/Loadouts` remembers it for each player, also between sessions.
- **On the first visit,** Claude talks to the mailman and the greeter on the quay and then goes to the gate: `world/hub/opening` (STORY §2c), led by `HubClaude.lead`. `Seen` in the player's profile says who has had it. The lines are in `src/main/lang/en_us/opening.json`. It ends at the gate, where starting a run takes over.
- **Start a run** by clicking Claude at the gate (§8a).
- **Only watch** by **Spectate** in the start screen, or by clicking the bench beside the gate, and play again the same way ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)). `HubGate.BENCH` is where it stands. Its robot: `scripts/cloud-client.sh runHubSelfTest -Pland=watch`.
- **Talk.** Nobody explains the plot (STORY §2b).
- **Meet your friends** at the arrival (**Decided**, james, 2026-12-27: a physical place in the hub, so the game starts without a cut). The invite itself is in [LOBBY.md](LOBBY.md).
- Nothing hurts you for good, you never get hungry, and furniture can't be used, only doors.

## 8a. Starting a run (`world/hub/gate`)

**Decided** (james, 2026-12-28): one screen at the gate for everything about the next run, the difficulty no longer in the party screen, a ready-up, the world built behind the portal, and no seam. The rest is **Claude's call**.

1. **The host clicks Claude at the gate.** The start screen opens (`GateScreen`): *"Hi! Would you like to play a game?"*, everybody's kit, a last change of your own, the difficulty, a place for a Subagent, and three sockets for modifiers that the host clicks on and off ([MODIFIERS.md](MODIFIERS.md)). The first holds Greed, the others are empty. Friends who click him see the same screen, and can only change their own kit.
2. **Start, "Are you sure?", Yes.** He hands the host the first card.
3. **The run is built while everybody is still in the hub.** The gate's light is the progress: a spark that grows until it fills the frame, then a burst. A panel at the top of everybody's screen says how far it is and who is ready.
4. **Friends ready up from wherever they are:** with **Y** (it can be changed in the controls), a click in chat, or on the start screen. Only the host has to go to the gate, so nobody is fetched from the range or the ranch.
   **While somebody isn't ready,** Claude says so every so often, by name (**Decided**, james, 2027-01-01). He no longer puts a *Request* item in the host's pocket when he calls a run.
5. **When the world stands and everybody is ready,** the light turns white, the camera steps out of you and flies into it ([CAMERA.md](CAMERA.md) §4), and it closes over the screen. Behind it you change worlds, so Minecraft's loading screen is never seen. It opens onto the run, with the world's name over it.

- **Nobody holds up the party.** Who hasn't moved for a minute since they were asked isn't waited for and comes along. The host can go without waiting, or call it off.
- **A run you left:** the screen says which and how far it got, and offers *Go on* and *Start over*. Its save is only thrown away in the moment the new run begins, so calling it off keeps the old one.
- **Friends who join while it is being built,** or who are still picking on the landing, can come along.
- **In code:** `GateCall` is the server's side. `RunManager.hold` builds a run without starting it, `release` starts it with a party, `callOff` forgets it. `GateLight` is the light in the frame, `Veil` what closes over the screen, `CallHud` the panel. All three take their colours from `Swirl`.

## 9. Trying and testing it

- **Playground:** GO TO, The hub, the board THE HUB. Before, The first win and After lead to it. A green button beside the arrival leads back.
- **Pictures without a game:** `levelViews -Plevel=homestead` and `-Plevel=homestead_before`. It checks every plot and every path too. The camera `map` shows it all from above.
- **Walking every path in pictures:** `levelViews -Plevel=homestead '-Pviews=walk_*'` puts a camera at eye height every twelve blocks along every road, looking up it. Look at them after any change to a road or to what stands beside one.
- **The miniature worlds:** the board MINIATURE WORLDS puts you at the workshop's way in as a new player, after a visit, after a win, or with two worlds won. Its robot: `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=miniatures scripts/cloud-client.sh`. What two players with different progress see and bump into: `dev/MiniatureGameTests`.
- **The practice range:** the board PRACTICE RANGE puts you at the counter, before or after.
- **The board's buttons:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=hub scripts/cloud-client.sh`.
- **The whole story:** `scripts/cloud-client.sh runHubSelfTest` plays from the main menu to a first win on foot, leaves and rejoins a run on the way, and photographs everybody (`client/dev/HubSelfTest`). It walks fixed points, which move with the places.
- **The opening:** the button *The opening* on the board THE HUB starts with his message. *The quay* starts with the conversation. `runHubSelfTest -Pland=opening` (`=opening_ahead`: running past him) plays it as a new player, from the message to the first words in The Terraces. The other robots leave it out (`killclaude.dev.noOpening`).
- **One version:** `-Pland=before` (or `after`) photographs the places, picks a class, takes a weapon and two copies of an item from the range's Claude, carries them off the range, and starts a run at the gate with the kit only. `-Pshots=range_` takes only the pictures whose names begin like that.
- **Starting a run:** the board THE HUB, **Start a run**, alone or with two made-up friends who ready up by themselves. Robots: `runHubSelfTest` (alone, going on with a left run, starting over) and the two of the lobby (`runLobbyHost` with `runLobbyGuest`: a friend on the landing readies up with the key, a run called off half built leaves nothing behind, and the friend drops out and comes back; a third, `runLobbyLate`, comes during the run and watches).
- **The PvP arena:** the board PVP ARENA. *The ring* leads to the arch; fighting takes a friend. *The ring, made-up score* shows the board alone. Its robot: `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=arena scripts/cloud-client.sh`. Rounds, hits and that nobody dies: `dev/ArenaGameTests`.
- **Skins:** `python3 art/scripts/claude_skins.py` paints them all, with `skinkit.py`.

## 10. Claude's study: his settings as a place

**Decided** (james, 2026-12-27): the Claude options are a place in the hub, "in one of the existing buildings". The main Claude mentions it before the first run, and you can play without it. It is the same as the menu, only the host can change it, and usage stands there as graphs "like a hologram". Where it is and how it works is Claude's call.

**A round room under Claude's house,** down eleven steps from the long room. No early Claude loses a spot. The workshop keeps difficulty and Minecraft's own options; what Claude thinks with and what that costs is here.

| Thing | What it does |
|---|---|
| **The table** | His star floats over it: gray when off, breathing when a real model will think in the next run, turning while he thinks. Below it a graph, and **using the table turns the page:** each day for two weeks, each of the last twelve runs, tokens read, remembered and written in 30 days. Look at a bar for its number. Everybody turns their own page |
| **The key** | Opens the page from the options, on the host's own screen. A key floats over the lock until there is one, then it sits in it |
| **Whose model** | Lever: Anthropic's or another company's |
| **How clever** | Cheap, Normal, Better, each with its estimate for a layer. Another company's model has a name, so this opens the page |
| **Live Claude** | The lever that counts |
| **At most, a run / a month** | The caps, in steps. The glass behind fills with what was spent, and turns red from 90% |
| **Are you there?** | A bell: the page's Test button. His answer appears under his star, for everybody in the room |
| **Back to the gate** | Takes anybody there |

**Use** goes one step up, **sneak and use** one step down, as in the workshop.

- **One memory.** Room and page change the same `Setup`, `Keys` and `Money`. There is no copy that could differ.
- **Only the host.** The server decides that, not the screen. Friends see everything on the consoles and get "Only the host can change this."
- **The key never leaves the host's screen.** The room knows only whether there is one: not its last four characters, and not the address of another company's server. `StudyPayload` is all a friend's game gets.
- **The offer.** The first time the host talks to Claude at the gate with nothing set up, a dialog: *Show me the study* takes them there, *Play without it* opens the game start screen. Either way he never asks again (`Setup.asked`, on the host's machine). Closing it is no answer, and he asks again the next time the game is started. A run left half way comes first.
- **The history** is `usage.json` beside `spent.json` in the user's folder (`ai/model/Ledger`): dollars, calls and tokens for 62 days and 24 runs. It starts with this version, so earlier spending is only in the totals. The caps never read it.
- **In code:** the room is `rooms/content/hub/HubStudy`, what it does `world/hub/study/Study`, what floats `world/hub/study/client`. Everything floating is drawn by each player's own game and turns to face them; there are no entities.
- **In the first version** one of the copper ribs is gray.
- **Trying it:** THE HUB board in the playground, *Claude's study*. *Made-up usage* fills the graphs, and the bell asks the pretend server, for free. The settings are your real ones in both.
- **The robot:** `scripts/cloud-client.sh runHubSelfTest -Pland=study`, about three minutes.
