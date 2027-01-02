# The playground (dev test world)

Decided 2026-11-30 (user): playtests must not need typed commands. There is one flat test world with
things to do in it, and every test action is a button.

Decided 2026-12-28 (user): the buttons are in **one menu on a key**, as in Garry's Mod, and not on walls in the map. It opens on
what belongs to the place you stand in.

**Rule for every later slice:** anything the user is meant to playtest gets a button in the
playground's menu in the same slice. A typed `/killclaude` command is wiring, not a way to play.

## Start it

Press **Playground** on the main menu, or start straight into it:

```powershell
.\gradlew.bat runPlayground
```

- The first run creates a save called `kc_playground` (creative, cheats on, no mob spawning, fixed
  noon) and opens it. Later runs open it directly; there is no menu to click through.
- You land on the plaza in creative (**Decided**, user, 2026-12-28), looking at the arena.
- **With friends:** Escape, **Invite friends**, and send them the address. They land beside you ([../LOBBY.md](../LOBBY.md) §1b).
- It is apart from the game: Singleplayer opens another save, and winning a run here does not save Claude there.
- The world is disposable. Delete `run/saves/kc_playground` to start over, or press **Rebuild** (Player). It also builds itself
  again at login whenever its ground was changed.
- `gradlew runClient` opens the game itself, on its main menu. Quitting the playground to the title shows
  the same menu, and Play there opens the game's own save.

Co-op on a dedicated server: `gradlew runPlaygroundServer`. It needs the Minecraft EULA accepted in
`run/eula.txt`.

## What is in it

Dimension `killclaude:playground`: flat grass at Y 64, void biome (no mobs, no weather), permanent
noon. It is a combat zone (`CombatZones`), so weapons, enemies, our HP and the HUD all work.

### The menu

Press **Q** (the key for dropping things, whatever yours is; with Ctrl it still drops). Tap it to open and close the menu, or hold it and let go.

- **The inventory key stays the inventory** (**Decided**, user, 2026-12-28: "the inventory key can remain e and the playground menu only opens using Q"). In creative it is Minecraft's creative inventory, with five tabs of ours that fill themselves: guns, weapons and magic, items, supplies and tools, blocks (`items/CreativeTabs`). In fight mode it is what you carry, as in a run. The pause menu has **Playground menu** where a run has its map.
- **A world that has to load shows a bar at the top,** with its name and how far it is (`run/LoadingBar`). Whatever builds a level for a player uses it.
- **Game mode:** the three pictures under the list are creative, fight mode and spectator. Minecraft's own switch, F3 + F4, works as well (for the host). Enemies don't see a creative player and a double jump would be flying, so sending enemies, taking a move and the jump course put you in fight mode, and say so.
- **It opens where you are:** on the guns at the weapon range, on the enemies in the arena, on SLED RUN beside the sled. If you picked another page there, it comes back to that one. The bottom left of the screen
  names the place when you come to it.
- **In a run or in the hub** it opens on that world's page or on the hub's. A press there takes you back to the playground first and then does it, and **Back to the playground** is at the top.
- On the left are the parts of the playground, each with its pages; a star marks the part you are in. **Go there** takes you to the place a page is about.
- **Search** (Tab) looks through every button by its name, what it says and its page. Enter presses the first.
- **Used last** holds the last nine buttons you pressed.
- It stays open while you take things and turn switches, and closes when a button takes you somewhere. The world goes on behind it. What a button answers is at the bottom.
- **It reads the game's own lists.** Weapons, passives, everything else that is registered as an item or a block, gun parts, enemies, bosses, branches, room sets, worlds and Subagents have their buttons without anybody adding them:

  | Page | Read from |
  |---|---|
  | GUNS, RARE GUNS, MAGIC, BLADES: COMMON, UNCOMMON, RARE, LEGENDARY | `WeaponLoot` |
  | ONE ITEM, RARE ITEM, ITEMS BY KIND (one of each that suits a build tag) | `Passive` |
  | SUPPLIES, TOOLS + BENCHED (weapons that aren't in the loot are here), GUN PARTS, IRON'S ARMS, OUR BLOCKS, BLOCKS OF LEVELS (without an item: set down ahead of you) | the item and block registries, `RegistryStations` |
  | ENEMIES, LINE-UP | the entity registry |
  | Worlds, their BRANCHES, BOSS FIGHTS, room sets | `Layers`, `Layouts.SETS` |
  | **Minecraft items** | Minecraft's creative tabs |

  The game test `playgroundFillsItself` fails if anything registered is missing.

### Several players

Everyone has the menu, and anyone may press anything. Items, moves and going somewhere are for whoever pressed.

- **Everybody is op,** friends too, and cheats are always on: every command works for everyone, also on a dedicated playground server. The real game stays without cheats.
- **Switches are for all,** such as **Can't be hurt** and what FIGHT is set to. Everyone's open menu follows, and the others read who changed what.
- **A run takes along everybody who stands in the playground.** Whoever wants to stay behind presses **Only watch** (WATCHING) first.
- **A press in a run takes the whole party back,** and says who it was. Whoever only watches leaves alone, and the run goes on.
- **Going down in the arena** clears it only if nobody else is in it.
- **FRIENDS** (Start) takes you to a friend or brings everyone to you.

### The map

| Part | Where | What is there |
|---|---|---|
| **Start** | the plaza, spawn `(0, 65, -46)`, facing south | Pages: PLAY A RUN, PLAYER, FRIENDS |
| **Worlds and bosses** | | BOSS FIGHTS with every boss of the game, then for each world its own page, its branches, and what belongs to it: FIREWORK SHED and CHAIRLIFT, SAND WORKS. THE DEEP and THE COLLECTOR, a scene and a boss parked for a later world. At the end SHOPKEEPERS, LOCALS, A LOST ONE |
| **Weapon range** | east, `x 46..113`, `z -61..-28` | A lane 40 blocks long. GUNS, RARE GUNS, MAGIC, the four BLADES pages, WEAPON TRIALS, TARGETS |
| **Items and loot** | between plaza and range | A working **weapon shrine**. ONE ITEM, RARE ITEM, ITEMS BY KIND, WEAPON SHRINE, ITEMS, BUILDS, CHEST ROLLS, and all that is registered: SUPPLIES, TOOLS + BENCHED, GUN PARTS, IRON'S ARMS, OUR BLOCKS, BLOCKS OF LEVELS |
| **Enemy lab** | south of the plaza | The M1 arena at the same coordinates as `killclaude:arena`, with **no walls**. ENEMIES, FIGHT |
| **Moves** | east of the arena | The moves course and the jump course. MOVES, CAMERA, PLAYER MOVES |
| **Hookshot range** | west of the arena | Three anchors and a tower |
| **Physics yard** | west of the plaza, yellow curb | Props drop on the lantern mark |
| **Platforms** | south of the arena, orange curb | A shuttle lane, a lift with a tower, a turntable, a water tank |
| **Rooms and map** | north of the plaza | BAKED ROOMS are stamped there. LOCATOR |
| **The hub** | | THE HUB (**The opening** starts with Claude’s message, **The quay** starts with the conversation, **Practice chest** starts at the quay with the chest ready, **The goal card** shows the three pictures at the gate, STORY §2c. The board also leads to both hub worlds and Claude's study, [HUB.md](../HUB.md) §9, §10) and everything else that stands or lives there |
| **First-run cards** | | HUD (**First-run shop card**, **First-run offer card**, **First-run wool card**) |
| **The ending** | | THE LONG WAY HOME (whole or from any stretch, [FINALE.md](../FINALE.md) §1), THE LAST FIGHT, CREDITS, BE A GUARDIAN, THE BIG ARM |
| **New things** | | Everything else: CHESTS, CLAUDE, LINE-UP, MUSIC and more |

What has ground of its own stands in rows south of the platforms, each behind a gate with its name on it and a road in front, joined by an avenue at their west end. When a run ends you stand where you started it.

### Testing weapons

Stand at the yellow line. Take a weapon from the menu and shoot east.
- **WEAPON TRIALS** puts somebody before you with one press: **a crowd** of 15 of which some shoot, or **a boss**, one Legacy with 3000 health that is treated as a boss. **Zero Latency** has its two buttons, which hand it to you. **What I hold: a crowd** and **What I hold: a boss** try whatever is in your main hand (Zero Latency if it is empty).
- **GUNS** (Common and Uncommon), **RARE GUNS, MAGIC** and **BLADES: COMMON / UNCOMMON / RARE / LEGENDARY** hold every weapon a chest can drop, one button each; thrown weapons are on the BLADES page of their tier. They read the loot list (`WeaponLoot`), so a new weapon
  shows up by itself. **START SETS**, with the items and loot, replace your inventory; the others add to it.
- **TARGETS** puts up targets that can't die: **Row** (one each at 5, 10, 20, 30 and 40 blocks), **Crowd** (nine together at 10) or **Moving** (three speeds).
  **Target is a** goes through every enemy, because their sizes differ.
- The number over a target is damage per second. When you stop for a moment, chat says what the burst did: damage, hits, seconds.
- **Endless ammo** is a switch. **Refill** fills magazines and readies big spells.

### Testing enemies

- **ENEMIES** has one button for every enemy the mod registers, bosses aside. A new enemy shows up by itself.
- **FIGHT** says how it is sent: **How many** (1, 3, 6, or 3 with 10 Tokens, the crowd test of [../ENEMIES.md](../ENEMIES.md) §1), **Elite**, **Modifier** (goes round the five of [../ENEMIES.md](../ENEMIES.md) §5; never together with Elite), **Freeze** (they stand
  still, to look at them) and **Can't be hurt**. Also Wave 1 to 4 and Clear.
- **Mixed fight** is a fight as a room of a level would have it, another mix each time, and chat says what is coming. **Its size** goes from small to big, **Its enemies** goes round the worlds: The Terraces, The Sandbox, Cold Storage. Clear ends it.
- When a fight is over, chat says how long it took and what hurt you, and by how much. With **Can't be hurt** on it says what you would have taken.
- **LINE-UP** (New things) shows all enemies and bosses side by side, from 4 or from 20 blocks away.

### The other pages

| Page | Buttons |
|---|---|
| **SHOPKEEPERS** (Worlds) | **Layer 1 to 4** puts you in front of that layer's shopkeeper ([../SHOPKEEPERS.md](../SHOPKEEPERS.md)). On each counter: **Buy**, **Too poor**, **Buy again**. Walk up, look at the item, talk to him, hit him, walk off. **In the shop** starts a run on The Terraces at the shop, with 40 Tokens |
| **LOCALS** (Worlds) | The five peoples of the layers ([../LOCALS.md](../LOCALS.md)): in front whoever keeps their shop, behind them three at work. Walk up, talk to them. **Garden Shed**, **By the Bucket**, **Lost and Warm** and **Finest Findings** start a run at that shop, with 100 Tokens more. **A fight** makes them hide, **Opus is free** makes them cheer. The other five buttons give you what only they sell, Regularization among them. The Dog-Ears' shop gets its button, **The Footnote**, by itself once The Fine Print's land is among the maps |
| **CHESTS** (New things) | All nine chests of a run in a row ([../CHESTS.md](../CHESTS.md)), the weapon chest in its three rarities (green, blue Rare, red), free, and every button shuts them again. **Go to them**, **From 25 blocks** (can you tell them apart?), **Real loot**, **One item**, **Four items**, **A stack**, **A Legendary**, **They cost Tokens** (to be refused), **Full inventory**, **A friend opens** (what you see of it), **Claude's note**. **Greed** switches the modifier for this row ([../MODIFIERS.md](../MODIFIERS.md)): a chest then opens once, for whoever is first, and **A friend took them** shows how a taken one looks. Click an item to take it, hold to take all |
| **SHRINES** (New things) | The Shrine of Combat and the Challenge of the Mountain as models ([../CHESTS.md](../CHESTS.md) §5a). **Go to them**, **Ring the gong**, **Raise the mountain**. **Which shrine on new layers** steps through the seed's pick, Shrine of Chance and Copy Press, for the shrine spot of runs started afterwards ([../LOOT.md](../LOOT.md), "Shrines"). The mystery box is under WEAPON SHRINE |
| **SIDE VIEW** (New things) | The view from the side ([../CAMERA.md](../CAMERA.md) §3b). **Onto the strip** puts you before a white wall with seven targets, to both sides at three heights and one overhead, a lever, a button and two Hookshot anchors: the mouse is a pointer there, and what it is on is what you hit. Take weapons from the menu. **Targets again**, **Step out** |
| **MAGIC LANTERN** (New things) | The branch from any stage ([../layers/fine_print/MAGIC_LANTERN.md](../layers/fine_print/MAGIC_LANTERN.md)): **From its door**, **1 The hill**, **2 Shadow boxing**, **3 Wall and tower**, **4 The prompter's box**, **5 House and chimney**, **6 Tall Tale** |
| **BLOCKS** | Our own building blocks ([../ROOM_KIT.md](../ROOM_KIT.md) §2e): **The Terraces** and **The Sandbox** put you in front of them beside that world's materials, **What moves** in front of a lift and a sliding wall, **Puzzle tiles** steps every tile through off, on and done |
| **FIREWORK SHED**, **SAND WORKS** (Worlds) | Combat branches laid out anew each time ([../layers/onboarding/FIREWORK_SHED.md](../layers/onboarding/FIREWORK_SHED.md)). **New layout** builds one and puts you at its door; its number and rooms are in the chat. **Same again**, **Boss 1** and **Boss 2** (The Party Popper and The Catherine Wheel: the room before each). **Digit 1 to 4**, then **Play number**, for one by its number. In the branch, signs at the door and beside the wool do **New layout** and **Playground**. The first press builds The Terraces too, so it takes longest |
| **PLAY A RUN** | **Temperature**: how hard the next run is, Chilled, Toasty or Meltdown (LOOT, "Difficulty"). **Greed**: the modifier for the next run, on or off ([../MODIFIERS.md](../MODIFIERS.md)). **Start** and **The Terraces** (a new seed each: **Start** is a whole run, one layer after another with everything you have, as from the hub's gate; **The Terraces** is that one layer), **Again** (same map and seed). **Wool show**: take one wool, place three. **Loot run**: The Terraces with 200 Tokens in your purse, at the combat shrine, to try chests and shrines. **Finale run**: the Terraces with two wools placed, on the island in front of the bell. Ring it twice: the lake drains, the island rides down and the last fight begins ([../layers/onboarding/TERRAIN.md](../layers/onboarding/TERRAIN.md) §4). The Challenge of the Mountain on the shore, pressed first, makes it harder. The first build of a map in a world takes some seconds; a bar shows it. You arrive on the entry pad with a **Leave the run** button (press it twice). Your inventory is put away and comes back however the run ends. What to look for: [../archive/FIRST_PLAYABLE.md](../archive/FIRST_PLAYABLE.md) §8 |
| **BOSS FIGHTS** (Worlds) | Every boss of the game, straight to the fight, with what it needs. **Again** repeats the last one. **The Tutorial 1 to 4**: to the bell of the last fight (ring it twice), each with two other friends to help (Stargazer and Hall Monitor; Stationmaster and Dockhand; High Striker and Gardener; Party Popper and Hall Monitor) |
| **THE TERRACES**, **THE SANDBOX**, **COLD STORAGE** (Worlds) | **Play it**: only this layer, or with 400 Tokens at the combat shrine, with every move, in the shop, at the locals. Its last boss. **Its wild grove**: a run beside it ([../RANCH.md](../RANCH.md) §2b). **On to ...**: as if that boss were beaten, so you see the way out and arrive in the next world; from layer 3 it is the way home. **Walk it** (not The Terraces): on foot from four places, with nothing alive and no chests; the green button beside the way in leads back. The first press takes a few seconds. The Sandbox also has **Turtle asleep**, a run that begins beside its hill, and **Turtle wakes**, the same with the first wool going in after 5 seconds. |
| **TOY CHEST** (Worlds) | [../layers/sandbox/NOON_AND_TOYS.md](../layers/sandbox/NOON_AND_TOYS.md) §3. **The marble room**: at its near end, with the holes ahead. **Jack: round 1**, **round 2**, **round 3**: straight to that round of the rally |
| **THE DEEP** (Worlds) | **Ride it**: the elevator and the kraken that takes hold of it, all that is kept of The Cache (ROADMAP §3c). Ring the bell on the landing and stay on the deck. Nothing to fight, and it is in no run |
| **THE COLLECTOR** (Worlds) | **The Collector**: The Cache's last boss on a bare deck, parked with the kraken (ROADMAP §3c, BOSSES §42). Empty its hands. **Again** starts it once more. It is in no run |
| **... BRANCHES** (Worlds) | One line for each branch of that world: **from its door** on the left, **the boss** on the right. Everyone comes along. They read the layer's list, so a new branch is there by itself |
| **PLAYER** | Heal, Can't be hurt, Clear inventory, Creative, Fight mode (adventure), Spectator, Rebuild |
| **ITEMS** | Common, Uncommon, Rare, Legendary (one of each), **10 of each** (to feel how copies add up): all also show on your body, press F5 or open the inventory to see them. **Hotfix** (a new one), Patch, Update, **Lucky Seed** (press again for more), **Hurt me** (down to one heart), Heart container, Heart pieces (4), Tokens (+25), Reset (hearts, Tokens and items) |
| **BUILDS** | Whole builds to try with any weapon: **Bleed**, **Crit**, **Chain**. **Speed** is three each of Shortcut, Turbo Button and Low Latency. And a small item with the Legendary that makes it: **Missiles**, **Lightning**, **Big crits**, and **Both bands** ([../COMBAT_AND_ITEMS.md](../COMBAT_AND_ITEMS.md) §3a, §3c). The six that begin with **NEW** give the first wave of items 2.0, each with what it works with: Shock, Frost, Blasts, Sky, Bolts, Healing; the six with **NEW2** the second wave: Guns, Wands, Melee, Frost, Storm, Sky (§3f) |
| **ITEM EFFECTS** (Items and loot) | What shows an item going off ([../COMBAT_AND_ITEMS.md](../COMBAT_AND_ITEMS.md) §3d), each played ahead of you with nothing to fight. **LADDER** plays a Common, an Uncommon, a Rare and a Legendary side by side, smallest on the left, and **LADDER: older items** does the same with items from before 2.0. A button for each effect, named for its item; **Bleed: a wound** shows the wounds, beats and trail on a moving stand; **Worn flashes** plays the flash on each model you carry, one after another (look from behind, V); **Lucky Seed**, **High Confidence** and **Token Limit** play their mark over a stand (and the flash on the worn model if you carry it); **All head marks** puts every mark over one stand; **Running stand-in** sends a figure with ten items running, swinging and crouching across in front of you while its flashes go off. The guard buttons show as an edge flash in first person and as the arc or pane from behind (V). What to judge: do the four steps read, can you tell which item it was, is any too loud or too faint |
| **ONE ITEM**, **RARE ITEM** | Every Common and Uncommon passive, and every Rare and Legendary one, on a button of its own. They fill themselves |
| **CHEST ROLLS** | A whole chest, or what a chest of grade 1, 2 or 3 gives ([../TIERS.md](../TIERS.md) §3): one weapon, passive and supply each. |
| **WEAPON SHRINE** | Takes you to the shrine beside ITEMS with 200 Tokens, and with a gun, the Blade or a wand from layer 1. **Layer 1** to **4** set which layer it thinks it is on: what it gives, what an update brings, the prices, and the version of what the other pages roll ([../COMBAT_AND_ITEMS.md](../COMBAT_AND_ITEMS.md) §2.2a) |
| **COPY PRESS** (New things) | The Copy Press ([../COMBAT_AND_ITEMS.md](../COMBAT_AND_ITEMS.md) §2.2b). **Give me some** hands you about a layer's worth of passives, **Layer 1, 2 and 3 item** roll what it shows as a run would on that layer, **A Common**, **An Uncommon** and **A Rare** pick the tier, **No passives** empties you. Click the press to see what it wants, click again to trade, sneak and click for another of yours. What to judge: is it clear, is it worth a detour, should it cost something |
| **WATCHING** | Watching a run instead of playing it ([../PLAYING_TOGETHER.md](../PLAYING_TOGETHER.md)). **Watch a run** starts a practice run on The Terraces with a stand-in for a friend, who moves to another place every 12 seconds, and you watch. Click them to see through their eyes, and leave by the pause menu. **Only watch** does what the bench in the hub does; press it again to play |
| **MINIATURE WORLDS** (The hub) | The worktables in the hub's workshop ([../HUB.md](../HUB.md) §4a), on a copy of your progress that every button starts anew. **Nothing yet**, **After a visit** (the sheet comes off when you look at it), **After a win** (off, then finished), **Two worlds won**, and **After a visit** in the hub before Claude is saved |
| **MAIL TUBES** (The hub) | A short course of the hub's tubes ([../HUB.md](../HUB.md) §3). **Ride to the end** goes past one stop, sneak on the way to get out there; **Ride back**; **Do it yourself** puts you in front of a station: click a place on the map, step into the cabin; **Call the mailman** puts you at a stop where he comes out of the tube |
| **PAPER PLANE** (The hub) | The hub's paper plane ([../HUB.md](../HUB.md) §3a) on a tower as high as the ledge. **Take off** sits you in it and throws it: look where you want to go, down to get faster, sneak to let go. **Do it yourself** puts you on the deck behind it: click the plane. What to judge: is steering by looking enough, is it too slow or too fast, does landing feel right |
| **ROPES** (New things) | Our ropes and chains ([../ROOM_KIT.md](../ROOM_KIT.md) §4k). **Walk through** the four kinds: they swing aside. **Weights** hang on real ropes, **Shove them** or walk into them. **Two crates** on one rope: grab one with Tool Use and pull the other along. **Zipline** puts you on its tower (click the yellow bar), **Ride it** takes the bar for you. **New props**: goal marks, pull handles, the Token stash full and empty, a powder keg |
| **ITEM UNLOCKS** (The hub) | The way to the great hall and to the storekeeper's ledger, the list of achievements ([../ACHIEVEMENTS.md](../ACHIEVEMENTS.md)), unlock one item or all, start over, and whether runs here give every item or only yours ([../UNLOCKS.md](../UNLOCKS.md)). On a copy |
| **PEOPLE TALKING** (The hub) | **Claude and a Keeper**, **Claude and Porch**, and **Three at once** talk in front of you, wherever you stand ([../HUD_AND_UI.md](../HUD_AND_UI.md) §2y) |
| **HUB PEOPLE** (The hub) | The new hub's **Campfire**, **Post office** and **Claude's house**, before and after ([../HUB_PEOPLE.md](../HUB_PEOPLE.md)). Click people to talk. The post office's letter gets a made-up address here |
| **WALKING CLAUDE** (The hub) | Claude himself in the hub, at the chore you pick ([../HUB_PEOPLE.md](../HUB_PEOPLE.md) §7): he comes walking and begins. Click him twice and he goes to the gate. **Ring for him**: you stand at the bell and he is far off. **He comes along**: a run in either layer, with him in it ([../FOLLOWER.md](../FOLLOWER.md)). **First time here**: the same run in The Terraces, greeted as a new player is: Porch runs up to him and tells you what to do ([../STORY.md](../STORY.md) §2c). **Back from a run**, won or lost: he waits for you on the landing |
| **SUBAGENTS** (New things) | Calls any of the eight, which then follows you everywhere and into a run. Things for Fetch, a small fight, a knock-out, and all twelve skins on their steps |
| **THE RANCH** (The hub) | The ranch in the hub, on a copy of your progress. **A new player** (no pet, nothing learned or saved up), **The first visit**, **Step: quests**, **Step: sew** and **Step: dye** (beside the rancher with that step next), **Twenty pets** with all paints, **Three new pets** in bundles, **Everything there is**, **The first hub** with twenty pets. Building: **Some to build with**, **Rich in everything**, **Every world beaten** and **No world beaten** (levels 2 and 3 want bosses), **Win a branch** and **Beat a world's boss** (what they pay, in chat), **Wild finds** (some of every grove's), **A run passes** (the pets at home are out for one: timber on every second press), **The book's Ranch page**. Play things: **Trampolines**, **Sparring stage**, **Swimming pool** and **Railway**, each **not built** or **level 1** to **3**, **All play things, level 3**, **No play things**, and **Boosts at the dummy**, which goes through what you built, none, each play thing alone and the most there can be. Food: **A grown garden**, **A full pantry**, **Kitchen level 1** to **3**, **A run with the** loaf, turnover, stew, cake or feast, **A run with a wild dish**, **A run with a treat** (all on your boost sheet, here in the playground), **Eaten up**, **A run ended: 0** to **3** branches, **A new garden**. Clothes: **The sewing room** (three pets and all it takes), **Cloth for everything**, **Sewing room 1** to **3**, **All Grand** for each outfit (ten pets dressed in it; call one with F at the dummy), **The clothes rack** (every tier of every outfit side by side). Life, each with every play thing built: **Life: all at once** (16 pets, 3 minutes), **Life:** one group of it, **Life: one after the other** (the next idea at each press, seen from the best place), **Rare:** each rare moment now. A part of the ranch adds its own buttons with `RanchStation.more` |
| **A LOST ONE** (Worlds) | A run on The Terraces or The Sandbox that begins beside a lost Subagent, with the task you pick: flowers, a letter, or waiting. It is a whole run, so beating its last boss brings it home to the playground's ranch |
| **MUSIC** (New things) | A button for each place and each boss. The first press plays what the game has now, each further one the next choice, and its name comes up in the chat. *Next song* goes through a place's songs, *Next round* is a boss's next round, *Small fight* gets harder with each press. *Wool placed* is the victory piece, for the first and the second wool in turn. The jukebox stands beside it; *All records* unlocks them. What you heard last also counts in the runs you start from here |
| **WATER AND AIR** (New things) | A waterfall and a stream to walk up to, a button for each world's air, and *Exploring*, *In a branch*, *In a fight*: how far all of it steps back |
| **CREDITS** (The ending) | The credits ([../HUD_AND_UI.md](../HUD_AND_UI.md) §6a): **Roll them** as after a win, **Before a win** as from the main menu, without the ending. Your real ones come 8 seconds after you get home from a won run |
| **WORKBENCH** (The hub) | Minecraft's own options as dials and levers. Click turns up, sneak and click down. They are your real options and stay turned |
| **BOSS INTROS** (Worlds and bosses) | Every boss's film ([../CAMERA.md](../CAMERA.md) §4a) without the run that leads to it: the boss comes in where you look, stands a moment and is gone. Stand somewhere open. Jump skips. What to judge: does each one suit its boss, is any too long on the tenth viewing, can you read the name |
| **CAMERA** | Our camera ([../CAMERA.md](../CAMERA.md)): **Shoulder view** (V does the same), **Small shake**, **Big shake**, and the films without the way to them: **Entrance**, **Into the gate**, **Arrival**. **Boss intro** takes you to the Stargazer; walk into its room. What to judge: is the tilt subtle enough, can you fight with V on, are the films short enough |
| **PLAYER MOVES** | Your own body ([../MOTION.md](../MOTION.md)), best with **Shoulder view** on: **Blade, 3 hits**, and **Tube flight**, **Glider**, **Paper plane**, which stay until **Stop**. What to judge: do the hits read, do your legs look right to the side, which pose suits the plane |
| **MOVES** | Wall Kick, Slam, Leap (each cycles through 0, 1 and 3 copies of its item), Lent (all three as a branch lends them, on/off), All moves, No moves (also air jumps back to 1 and no Tail Calls), Air jumps (1, 2, 3), Tail Call (none, 1, 3), Jump course (takes you there) |
| **HOOKSHOT** | Take the Hookshot, go to the start pad |
| **PHYSICS** | **Tool Use** (puts the physics tool in your hand), **Targets** (3 Tokens in the yard), Crate, Iron block, Big crate 2x2x2, Stack of 3, Beam, Brick wall (12 bodies), Seesaw (hinged), Jenga (Sable's own test), Kick (launch every body), Clear bodies |
| **PHYSICS TOYS** (New things) | **Barrels** puts you on top of the ramp: walk into one. **Tip the stone**: walk against it until it goes, then cross. **Swing**: jump on, hold W, jump off on the way up, double jump. **Push a crate** puts you behind one: walk into it, also at a slant, stop, sprint, sneak; look at yourself from behind. **Bang**: crates fly. **Tokens** puts five where the barrels and the stone come down. **Tool Use**, **Reset**. What to judge: does the crate go evenly and stay where you leave it, does the pose look like pushing, does a barrel go where you want, does the stone take too long, does the swing throw you far enough, and is the camera that tilts with it fun or sickening ([../ROOM_KIT.md](../ROOM_KIT.md) §4g) |
| **THE FINE PRINT** (Worlds and bosses) | The storybook ([../layers/fine_print/README.md](../layers/fine_print/README.md)), played as a run of its own: start, last fight, shops, and **The castle**, **The Hollow**, **The loose sheets** to start there. What to judge: do you find your way, does the page read as a page, and is the castle going to sleep worth the wait. The Page Turner is behind the east door |
| **TURNING PAGE** (New things) | A page of The Fine Print's book ([../layers/fine_print/README.md](../layers/fine_print/README.md) §5). **Stand on the page**, **Turn the page** (a click on anything red does the same, with any weapon in hand), **Stand at the tab** to stay behind, **Tokens on the page**, **Reset**. The gold is only there at night, behind a hedge: put the small crate in its place by day and turn. What to judge: is being thrown fun or sickening, is it clear where you will land, does the crate puzzle feel clever, is throwing enemies fun |
| **PAGE ROOMS** (New things) | The first three puzzles of The Page Turner ([../layers/fine_print/README.md](../layers/fine_print/README.md) §4c): **One leaf, one parcel**, **The long way round**, **Two parcels**. Click a parcel to shove it, click anything red to turn the page, get a parcel onto the gold and leave through the golden door. **Next step** shows the way on from where you are, **Start over** does the same as the blue block. What to judge: do you find red without looking for it, do you see beforehand where things will land, is the second one a pleasant think or a chore, does the third need a hint |
| **SAND YACHT** (New things) | In no layer any more. **Get on** puts you at the winch: right-click it for more sail, sneak for less. **Landing 2** has a bell that calls the yacht. **Reset**. What to judge: is a lap fun, is it more fun with two, is full sail wild enough, is it worth going round for the crates ([../ROOM_KIT.md](../ROOM_KIT.md) §4h) |
| **SAND TURTLE** (New things) | The Sandbox's turtle by itself ([../layers/sandbox/TURTLE.md](../layers/sandbox/TURTLE.md)). **On the hill** puts you on the X. **Wake it**: the sand pours off and it gets up with you on it, the big chest on its back. **Ride it** puts you on its back as it crawls. **Stop 2** has a bell that calls it. **In its way** puts you in front of its head: it pushes you aside, and from beside the head you can walk on. **Reset** makes it a hill again. What to judge: is waking a moment, is riding it fun or only slow, do you stay on its back, does it read as a turtle made of blocks, is the chest up there worth a first wool |
| **TORPEDO TUBES** (New things) | **Climb in** puts you behind a tube: walk forward. **The way back** is the same on the far platform. Crates stand where the torpedo goes on without you. **Reset** puts them back. What to judge: is it fast enough, is jumping off early (sneak) fun ([../ROOM_KIT.md](../ROOM_KIT.md) §4l) |
| **SLED RUN** (New things) | A loose sled on a slide in the air: two long jumps, banked bends, a stretch without edges, speed strips and snowballs to run over. **Get on** puts you on one: W starts it, A and D steer, S brakes, space hops, sneak gets off. Four sleds wait at the top, two seats each, so you can race. Over the edge puts you back on the ice. **The end** to watch them come in. **Reset**. What to judge: is it fast enough, does steering feel right, are the jumps fun ([../ROOM_KIT.md](../ROOM_KIT.md) §4j) |
| **PLATFORMS** | Shuttle, Lift, Turntable, Cargo (3 crates on the shuttle), Tokens (3 on the shuttle), Float test (crate + iron block into the tank), Stop |
| **LOCATOR, MAP** | Marks for the locator bar and the minimap: Teammates (two stand-ins), Down A (teammate A downed on/off), Guardian, Big chest, Exit, **Shop icons** and **Shrine icons** (four each, in a row ahead of you), Clear. **Map view** (from the sky or inside; go into a baked room to compare), **Forget map** (blank, as a new run starts). In a run the level chooses the view ([../HUD_AND_UI.md](../HUD_AND_UI.md) §3) |
| **PLAYTEST STATS** | What runs leave behind ([PLAYTEST_STATS.md](PLAYTEST_STATS.md)): **Last run** says the last real one in the chat, **Made-up run** writes one to try it with, and the two **Report page** buttons make the page and give its link, the first from your own runs, the second with made-up ones too |
| **HUD** | Every part of the HUD with made-up numbers ([../HUD_AND_UI.md](../HUD_AND_UI.md) §2): Party (three friends; hold Tab for their builds), One down, Boss bar, Waves, Difficulty (a step up each press), Clock (stop and go), Pause screen, Goal lines (every goal a branch has written for the line under the minimap, one a press), Branch passed and Layer passed (the line at the top, §2x; another branch each second), Item procs (three), Late in a run (20 kinds of them for 15 seconds), Chat (seven lines for our chat: a friend's, Claude's, a tip, a long one, one to click; then press Enter), Text in the air (a renovation's chat, a text and one of Claude's own chats, five blocks ahead), Clear. Press E for the inventory with your stats; take items from the ITEMS board first |
| **BAKED ROOMS** | Specimen (the kit, clean), Specimen (deep in a wing), Arena room (the M1 arena as a kit room), then the three physics rooms: **Push room**, **Tool Use room**, **Lift arena**. Each stamps a baked room and puts you inside its door. **Press the same button again for the room's other skin**; the next room you load comes up in the skin you were last in. **Reset room** (the loaded room and its physics bodies back as baked), Room wave (enemies at the loaded room's spawn markers), Markers (show or hide them) |

**The rooms** (the older baked test rooms, not levels; [../archive/ROOM_KIT_v0.2.md](../archive/ROOM_KIT_v0.2.md)). A button stamps a baked room north of
the plaza, replacing the last one, and puts you two blocks inside its `in` door.
- The **specimen room** is a catalogue of the layer kit, not a room to play. North wall, left to
  right: alcove, window, light, observation window, planter. South wall: every prop. It has a
  pit, a split level with two steps, a coffered ceiling and a skylight.
- **The walls changed on 2026-11-30:** dark panels (gray concrete, smooth basalt) in the white
  quartz frame, after the first look found white on white too flat.
- **The Workshop skin** (press a room's button a second time) is the same room built from the second kit: copper
  frames, deepslate panels, grates for glass, copper bulbs. It is a greybox, there to show that a
  room re-skins and still plays the same, so judge "is it the same room" and not "is it pretty".
  Every ledge, step, prop and bit of floor litter is in the same place in both skins; the bake
  fails if one block collides differently (ROOM_KIT §5).
- **The physics rooms** (ROOM_KIT §5a; built 2026-12-01, not played yet). Their crates, lift and
  seesaw are real Sable bodies built from the room's markers. **Reset room**, or the stone button
  inside the two puzzle rooms, puts everything back.
  - **Push room:** the ledge is three blocks up, one more than a double jump. Walk into the crate
    to push it to the ledge and climb it. The seesaw with a crate on its far end is meant as a
    second way up. No tool needed.
  - **Tool Use room:** the ledge is four up, so it takes two crates stacked, and the crates sit on
    pillars. The room puts Tool Use in your inventory: pull the crates down (hold RMB) and stack
    them at the ledge. The iron cube is too heavy to lift; it can be dragged.
  - **Lift arena:** a combat room with loose crates for cover and a lift up to a gallery where the
    turrets stand. Press **Room wave** for enemies. Crates can be pushed, shoved and thrown.
  - What to look for: does pushing a crate feel controllable, does a crate stay where you put it,
    is the lift smooth to ride and to step on and off, do enemies cope with crates in the way.
- **Specimen (deep)** is the same room at depth 1.0, the capstone end of a wing: moss up the
  walls, moss carpet along them, overgrown planters, some ceiling panels out, and automatic
  dressing on.
- The **arena room** is the M1 arena rebuilt with the kit: the spawn ring, four tall pillars, low
  cover on the axes, glass-topped blocks further out, under a skylight. It is 47 wide since
  2026-11-30 (53 was too big in the playtest; the open arena south of the plaza is 48), and its
  two doors sit three blocks off centre.
- **Room wave** spawns 6 Tokens on ground markers, 2 Cursors on air markers and a Spinner on a
  turret marker, never within six blocks of you. It stands in for the Pacer. **Clear** (FIGHT)
  removes them; its other buttons still spawn in the open arena.
- **Markers** shows every marker and socket of the loaded room as a floating label; press again to
  hide them.
- Loading a room clears the enemies and the labels of the last one.
- Walk out of either door to get back to the plaza: the south door faces it.
- The buttons load what is baked. After changing a kit or a room, run `gradlew roomBake` and
  restart the playground.

**Tool Use** (M1c slices 1 and 2, COMBAT §2.7a). Press **Tool Use**, then **Crate** a few times,
then walk into the yard.
- **Hold right mouse** on a crate within 8 blocks: it floats 2.5 blocks in front of you and
  follows your aim. Let go to drop it.
- **Left click while holding** throws it. **Left click with nothing held** shoves what is in front
  of you, crates and Tokens alike.
- **Targets** spawns three Tokens in the yard. A thrown crate hurts them (damage numbers show);
  aim at head height, a low throw skids along the floor. **Clear** (FIGHT) removes them.
- **Iron block** is too heavy for one player to grab. **Big crate** (mass 4) too; the Beam (2.5)
  only drags along the floor.
- **Walking into a crate** slides it ahead of you.
- Things to judge: is grabbing and throwing fun, is the hold steady or floaty, is 22 blocks/s
  the right throw, is the damage worth it, does pushing by walking feel right or annoying.

**Items** ([../m2b/items.md](../m2b/items.md)). Passives work by being carried, so press
the button and go and fight; throw them out of your inventory to lose the effect. The Token count
is left of the hotbar. The **Hookshot range** has an orange floor, three anchors in a line
overhead, a tower with a ladder. Hold right mouse on an anchor, let go at speed just before it, and catch the next in
the air. Hold back to brake.
- What to judge: is the pull too fast or slow, does letting go keep enough speed, do the marks on
  the anchors tell you what it will catch, does it catch when you expect, do coins feel good to collect.

**The moves course** is behind the jump course, east of the arena. It's there to try the moves and
watch the mobility strip beside the hotbar (HUD_AND_UI §2b):

| Piece | Where | Try |
|---|---|---|
| Wall-kick shaft | Left: two quartz walls 2 apart, 12 high, lantern floor | Jump in, then jump against alternate walls to climb. The Wall Kick slot lights while you touch a wall |
| Slam tower | Middle: stone bricks, 10 high, ladder on the south face | Climb, jump off, sneak in the air, and jump as you land to shoot off. Watch the height bar fill; spawn enemies in the arena to feel the shockwave |
| Leap gap | Right: two raised pads with a 6-block gap (terracotta floor) | Sprint along the near pad and jump. The Leap slot shows the cooldown veil afterwards |

**The jump course** is east of the arena; **Jump course** (MOVES) takes you there. A loop of stone pads two blocks up, with
gaps of 8. Everyone can get round, one sprint and late double jump at a time. With a **Tail Call**, hold or press jump as you land and you go round without a stop.
The lantern lane beside it is flat, for building speed.
- What to judge: is the plain double jump still fun, does the Tail Call feel worth a Rare item, does the speed build too fast or too slowly, can you steer it, does a landing ever kill your speed when you
  felt you pressed in time, and does it run on nicely from a Hookshot throw.

**The locator marks:** teammate A stands in the physics yard and teammate B on top of the lift tower
(above you, so it gets the up arrow). Both are armour stands, invulnerable. Guardian is at the
arena's far side, Big chest in the platform yard's far corner, Exit floating 24 blocks above the
moves course. Each objective sits on a lodestone so you can see where it is. Only the nearest 2
objectives show at once. Look straight at a marker to see its distance above the bar.

**The platforms** (M1c slice 3, `physics/PlatformProps`). Pressing a platform's button again restarts
it from the beginning of its path.

| Button | What it starts | How to get on |
|---|---|---|
| Shuttle | A 5x5 copper deck that runs 16.5 blocks along the orange lane and back: 5.5 s each way, 2 s at each dock | Jump up the step onto either dock and walk across the gap |
| Lift | A 4x4 deck that rises 10 blocks beside the tower and comes back: 4 s each way, 3 s at each end | From the low dock on its west side. At the top, step north onto the tower. A ladder on the tower's west face is the other way down |
| Turntable | A round deck 7 across, just above the floor, one turn every 12.5 s. A row of copper bulbs runs from its centre to one edge | Jump on anywhere |
| Cargo | Three loose crates dropped onto the shuttle (it starts the shuttle if needed) | |
| Tokens | Three Tokens dropped onto the shuttle. Stand on it first. The enemy lab's buttons still spawn on the arena's rings | |
| Float test | A wooden crate and an iron block dropped into the tank | |
| Stop | Removes the platforms and everything these buttons dropped. The docks stay | |

**Clear bodies** (PHYSICS) removes every body in the playground, platforms included.

- Dying puts you back on the plaza and clears the enemies, as in the arena.
- In Build mode you can break and place blocks; in Fight mode the playground is protected like a room.
- What a button answers shows at the bottom of the menu.

## How it is built

| Class | Job |
|---|---|
| `world/Playground` | Ids, spawn, `enter`, dev-mode flag (`-Dkillclaude.dev.playground=true`) |
| `world/PlaygroundEvents` | Dev mode: send players to the playground on login; mark the experimental-settings warning as answered |
| `playground/Station`, `BasicStation`, `StationButton`, `Plot` | One page: its title, its buttons, and its own ground if it wants any |
| `playground/stations/` | The pages themselves, one class each |
| `playground/Stations` | Finds every class marked `@PlaygroundStation`, in any package. One that is a `Stations.Many` gives several pages, made from a list |
| `playground/stations/WorldStation`, `BranchBoards` | The pages of a world and of its branches |
| `playground/District`, `BoardLayout` | The parts and where they are; every station with its buttons, where its ground goes, and which page belongs to a place |
| `playground/menu/PlaygroundMenu` | The menu's server half: what is on it, what a press does, and bringing you back from a run first |
| `playground/menu/client/` | `MenuClient` (the key and the hint on the screen), `MenuScreen`, and `MenuRobot` for the self-test |
| `playground/Yards` | The ground that stays: plaza, roads, arena, range, yards, courses, and the gates of the rows |
| `playground/PlaygroundBuilder` | Puts it all together, and builds again when a plot or the ground changed |
| `playground/lab/` | The enemy lab, the targets and their damage meter, the two player switches |
| `playground/PlaygroundCommands` | `/killclaude playground [rebuild\|press <station> <button>\|prop <id>\|platform <id>\|kick\|clear\|bodies\|moves <id>\|locator <id>]` |
| `playground/PlaygroundMarkers` | Locator test marks: stand-in teammates and objective lodestones, all under the `playground/` mark prefix |
| `client/dev/PlaygroundAutoJoin` | Dev mode: create or open the save from the title screen |
| `physics/PhysicsProps` | The test props (blocks stamped, then handed to `SableBridge`) |
| `physics/PlatformProps` | The test platforms: a deck, its mass, and its `KinematicMover` path. The yard's docks are built around its constants |
| `physics/PhysicsRegistry` | Who made which body. The playground's bodies sit under `playground/props` and `playground/platforms/...`, so Stop and Rebuild remove exactly those |

- **A button runs as whoever pressed it,** with every permission: a plain command (`killclaude run start`, `@p` is the presser) or code of ours. The switches' states come back with every press.
- **The menu works only in the playground and its save.** The server checks that, so nobody gets at it in the game.
- **Arena commands work in the playground.** `/killclaude arena spawn|wave|clear|heal|give|<kit>|rebuild`
  act on the playground when run there. Kits replace the inventory with no stash, because nothing in
  the playground is real.
- **Bodies do not survive a restart.** Sable saves bodies with the world, but which ones are ours and
  which are platforms is memory only. The first login after a server start removes whatever an
  earlier session left, so a saved platform never comes back as a loose deck.
- **Outside dev mode** the dimension exists but is empty, and `/killclaude playground` refuses to
  take a player there, so nobody wanders in from the game.

### Adding a button or a page

**A new weapon, enemy or passive needs nothing.** Its button appears by itself.

**One more button on a page that exists:** add a `StationButton` line to that page's class in `playground/stations/`.

**Something new: write a page of your own, in your own package.** Nothing else has to be changed, so two threads never meet in a file. There is no list
to add it to, no coordinate to pick, no version to raise and no lang key.

```java
@PlaygroundStation
public final class LiftStation extends BasicStation {
    public LiftStation() {
        super("chairlift", "CHAIRLIFT", District.PLOTS, 10, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("ride", "Ride it", "on The Terraces", "killclaude run trial lift terraces"),
                StationButton.action("stop", "Stop", "the lift", player -> Lift.stop(player.serverLevel())));
    }
}
```

- **Buttons:** `command` runs a command as whoever pressed, `action` calls your code, `toggle` is a switch that shows its state.
  A label holds 30 characters, the line under it 24. `.with(stack)` puts an item's picture on it.
- **A new branch or boss needs nothing** either: `Layer.branches` and `Layer.finals` fill the pages. **A new world** has its page as soon as it is in `Layers`. It makes a class of its own, a `WorldStation` like `ColdStorageStation`, only for buttons no other world has.
- **Which district:** the one it belongs to: `WORLDS`, `HUB`, `ENDING`, one of the others, or `PLOTS`. In `WORLDS` each world has ten numbers of `order` (Cold Storage 30 to 39).
- **Ground of its own:** `ground()` gives width, height and depth, `build(level, plot)` builds on it with `plot.at(x, y, z)`, and
  `keep(level, plot)` runs once a second for what isn't saved with the world. Raise `version()` when `build` changes. `LineUpStation` is the example.
  It is given a free place in the rows, with a gate at its north end, and the menu opens on your page there.
- Labels are plain text on purpose: this is a test tool, not something a player of the game sees.
- `runGameTestServer` checks the menu (`playgroundLayout`: words fit, ids are unique, commands exist, each place opens its own page) and that pages fill themselves (`playgroundFillsItself`).

## Self-test

```powershell
$env:KC_PLAYGROUND_SELFTEST='1'; .\gradlew.bat runPlayground
```

`dev/PlaygroundSelfTest` rebuilds the playground, does what every button does, logs
what each answered (`[selftest]` lines in `run/logs/latest.log`), saves a screenshot a
second to `run/screenshots/kc_selftest_NNN.png`, and closes the game. Run all of it only after
changing the playground's own code: it takes about eight minutes in the cloud. For anything else, run one part (ORCHESTRATION §5a).

In the platform yard it also plays a little: it stands the player on each platform for five seconds
and logs `PASS ride ...` or `FAIL ride ...` (how far the deck went, how far the player was carried,
how far they slipped), counts the cargo crates still on the shuttle, stands on the shuttle with
three Tokens and logs where they are and the player's health, and logs where the float-test bodies
came to rest. That says whether riding works at all. It does not say how riding feels.

**Enemies only.** `KC_SELFTEST_ONLY='enemies'` poses the small enemies side by side, then lets each attack and die, with close-up shots. `KC_SELFTEST_ENEMIES='linter,legacy'` looks at those only, and for longer: one run stops at 240 pictures.

**The menu only.** `KC_SELFTEST_ONLY='menu'` presses the real key in every place and checks which page opens, then clicks a gun, a switch, a boss through the search, and a gun from inside that run. About four minutes.

**Places only.** `KC_SELFTEST_ONLY='boards'` stands in front of every gate for a picture, then tries the range, the enemy lab and the line-up.
`scripts/life-shots.sh cooking,parade` shows what the pets do at the ranch: each idea named begins, is filmed from where one sees it best, and its twelve pictures land on one sheet in `run/life` (`moves0` to `moves4`: their animations, `props`: what they hold). Name `moves0` first: the world is still loading during the first one. A second number is how many ticks each is watched: 200, and an idea with a long way to walk needs 750. `scripts/life-closeup.py . cooking out.jpg` cuts the same pictures closer. It is `KC_SELFTEST_ONLY='life'` with `KC_LIFE`. About two minutes.
`scripts/ranch-party.sh` starts two real games on one ranch: both see everybody's pets, the guest pats one of the host's, takes one of their own and kicks the ball; the buildings are the host's while boosts, garden, clothes and pantry stay each player's own; the host cooks for the guest; the guest leaves and comes back; and both go on a run with their own meal and boosts. Look for two `[ranchparty] ... PASS`. About five minutes. On Windows start the two tasks yourself with `KC_PARTY=ranch`, without an old playground world in `build/selftest/playground-host/saves` (reopening one can stop at Minecraft's backup prompt).
`KC_SELFTEST_ONLY='shrines'` rings the gong, raises the mountain, then has a weapon updated and gambled with the real key. Under a minute.
`KC_SELFTEST_ONLY='chat'` fills our chat, opens it on a command, scrolls, then moves and sizes it in the layout screen and opens it there. About a minute.
`KC_SELFTEST_ONLY='talk'` plays the three conversations of PEOPLE TALKING, from behind and through the player's eyes: `talk_*.png`. Two minutes.
`KC_SELFTEST_ONLY='stats'` presses the four buttons of PLAYTEST STATS.
`KC_SELFTEST_ONLY='crowd'` logs frame time with three other players and twelve enemies on screen (`[crowd]`). Two minutes.
`KC_SELFTEST_ONLY='road'` plays The Long Way Home from each of its buttons, about eight minutes. `KC_ROAD='versions'` (or `portal`, the end of the last layer in three worlds, or `portal_cache` for one of them, `rooms`, which crosses the first three on foot and wins their fight, `crash`, `boss`, `gate`, `shore`) plays one stretch, about two.
`KC_SELFTEST_ONLY='next_worlds'` walks Cold Storage from its buttons and back.
`KC_SELFTEST_ONLY='worlds'` presses every branch and boss button of every world, checks where it leads and that you come back to where you stood. About ten minutes; `world_terraces`, `world_sandbox`, `world_cold_storage` or `world_cache` is one of them, about three. `worlds_on` tries the **On to** buttons. It doesn't fight anybody.
`KC_SELFTEST_ONLY='street_hub'` presses every button under that tab, and `street_worlds`, `street_ending` and `street_plots` do the others.
This is the one to run after adding a page. About two minutes.

**Rooms only.** To look at a kit or room change without the whole four minutes:

```powershell
$env:KC_PLAYGROUND_SELFTEST='1'; $env:KC_SELFTEST_ONLY='rooms'; .\gradlew.bat runPlayground
```

It presses every Rooms button, each twice for the two skins: the two specimens with eight fixed
viewpoints each, the arena room with its markers and a wave, then the three physics rooms. After
each load it logs `[selftest] PASS rooms/<button>` if the right room is on the pad in the right
skin with the player inside it. For a physics room it also logs `PASS rooms/<button>: N physics
bodies after loading` and, after pressing **Reset room**, `... after a reset`: one live body for
each body marker. About five minutes. Bake first (`gradlew roomBake`).

**Locals only.** `KC_SELFTEST_ONLY='locals'` greets all four peoples, has them hide and cheer, then buys in all four locals' shops and visits everybody in the four worlds. About six minutes. With `KC_SELFTEST_LOCALS=board` it stops after the board, in under a minute.

**Shopkeepers only.** `KC_SELFTEST_ONLY='shopkeepers'` has all four greet, name a thing, sell, shrug, get hit and talk, with pictures. `KC_SELFTEST_ONLY='shop'` buys out the
shop of a real run, visits the food stand and checks that nobody is left behind. Two to three minutes each.

**Music only.** `KC_SELFTEST_ONLY='music'` plays every moment, a boss's rounds and a small fight, checks what really sounds, and uses the jukebox, the waterfall and each world's air. Four minutes.

**Building blocks only.** `KC_SELFTEST_ONLY='blocks'` takes pictures of the BLOCKS plot from near and far. About a minute.

**Room sets only.** `KC_SELFTEST_ONLY='sets'` plays layouts of The Firework Shed from door to wool, each a new one, and beats the boss with kegs. `KC_LAYOUTS` says how many (3). Six minutes for eight.

**Chairlift only.** `KC_SELFTEST_ONLY='chairlift'` rides the lift of the CHAIRLIFT plot up and down, checks that there is only one lift, and presses
the button that leads to The Terraces.

**Weapons on crates only.** `KC_SELFTEST_ONLY='pushes'` has a real client use a blade, Reply All, a gun and two wands on the crates of the physics toys. About 40 seconds.

**Sand yacht only.** `KC_SELFTEST_ONLY='yacht'` has a real client set the sail, ride with each one, leave, and ring the bell. About three and a half minutes. `yacht_tow` hooks all three crates and brings them to a landing. `torpedo` flies through both torpedo tubes and jumps off once.

**Sand turtle only.** `KC_SELFTEST_ONLY='turtle'` has a real client stand on the hill, wake it, ride a lap, step off and ring the bell at stop 2. About five minutes. It has not run to its end yet.

**Sled only.** `KC_SELFTEST_ONLY='sled'` has a real client ride SLED RUN from the top to the bottom with real keys. Under two minutes.

**The ranch only.** `KC_SELFTEST_ONLY='ranch'` looks at everything there, takes one along with a real click, dresses, paints and names it, and brings it home. It also shows a sample of both holograms. About two minutes.

**The rancher's book only.** `KC_SELFTEST_ONLY='book'` goes through the first visit, turns every page poor and rich, and pets one. About four minutes. `materials` presses what a branch and a boss pay, and opens the Ranch page poor and rich.

**The sewing room only.** `KC_SELFTEST_ONLY='sewing'` clicks each of its four things, sews, raises and dyes, and shows every tab with the mouse on something. `grand` looks at the rack from both sides and has each whole Grand outfit use four abilities at the dummy. `sewmodels` looks at the room at each level, its four things at work, and the three pieces of clothing that are models.

**The kitchen only.** `KC_SELFTEST_ONLY='kitchen'` clicks the stove, cooks and swaps dishes with the screen's own button, and shows the screen in all its states. About three minutes. `garden` picks every ripe bed and catches a fish with real clicks, then swims out from under the dock with the real keys. `KC_SELFTEST_BEHIND=1` does both from behind.

**The play things only.** `KC_SELFTEST_ONLY='play'` photographs all four at each level; `play_trampoline`, `play_stage`, `play_pool` and `play_railway` are one each. `play_use` plays on them: bounces, climbs, slides, dives, rings the bell, rides the train.

**A lost one only.** `KC_SELFTEST_ONLY='lost'` does each task with real clicks, meets it at the monument, and unpacks a bundle at the ranch. About five minutes.

**Subagents only.** `KC_SELFTEST_ONLY='subagents'` calls each, painted and dressed differently, has it use F beside a real client and takes pictures of what it turns into. About two minutes.

**The Sandbox only.** `KC_SELFTEST_ONLY='sandbox'` has a real client walk from the way in to the castle, fall into the canyon and come back. About a minute and a half.

**Physics toys only.** `KC_SELFTEST_ONLY='toys'` has a real client push a barrel, tip the stone, cross it, ride the swing and let go. About 80 seconds.

**Tool Use only.** `$env:KC_SELFTEST_ONLY='physics'` instead runs just the Tool Use part, about
half a minute: the button hands over the item, then the same input edges a client sends grab a
crate, hold it, throw it and shove a second one, each logged as `[selftest] PASS tool use ...`.

**Builds only.** `KC_SELFTEST_ONLY='builds'` puts the bleed, the crit and the chain build on in turn and gives six Spinners eight hits with each. 20 seconds.

**Defence only.** `KC_SELFTEST_ONLY='defence'` trips the Circuit Breaker in a crowd of Tokens and brings out the Failover Necklace's shield. 15 seconds.

**First lot only.** `KC_SELFTEST_ONLY='firstlot'` uses Attention Head and Backprop on real enemies, from your eyes and from outside. 30 seconds.

**Reply All only.** `KC_SELFTEST_ONLY='reply_all'` swings it in front of five Spinners that shoot, out of its own reach, and checks that they are hurt. 20 seconds.

**Melee pictures.** `KC_SELFTEST_ONLY=melee_fx KC_HELD=<ids>` photographs swings and skills from behind and from your own eyes ([../m1b/melee-kit.md](../m1b/melee-kit.md)).

**Melee chains only.** `KC_SELFTEST_ONLY='chains'` holds each weapon of `combat/melee` on six Spinners, then its special, from your eyes and from the front, and logs how far it carried its holder. About 50 seconds.

**What items look like when they go off.** `KC_SELFTEST_ONLY=procs` hits six still enemies with one set of items after another, five pictures a second ([../COMBAT_AND_ITEMS.md](../COMBAT_AND_ITEMS.md) §3d).

**Items only.** `KC_SELFTEST_ONLY='items'` presses the ITEMS page, checks the results and rides the
Hookshot to an anchor with the real client. About 20 seconds. `KC_SELFTEST_ONLY='hookshot'` swings its whole range
at speed and takes five screenshots a second, for looking at the marks and the model.

**Blade only.** `KC_SELFTEST_ONLY='blade'` has a robot swing the Blade with the real keys and checks that the third swing leaps where the
movement keys point. Under a minute.

**Jumps only.** `KC_SELFTEST_ONLY='jumps'` has a robot press the real movement keys: single, double and chained jumps down the lane with 0, 1, 3 and 64
Tail Calls, Leap, Slam, the wall-kick shaft, then the jump course with and without a Tail Call. It logs how far and how fast each one went. About two minutes.

**Weapon loot only.** `$env:KC_SELFTEST_ONLY='weapons'` runs the weapon rolls, a real click on the
Weapon shrine (an update and a gamble), Token Stream held, firing, reloading and seen from the front, then the other guns with a modifier of ours the same way. Under a minute.

**Runs only.** `KC_SELFTEST_ONLY='run'` presses the Play a run buttons, with the revolver picked by *Your class*
on the same page, and leaves by the button, each time. About a minute.

**Whole runs.** `gradlew runRunSelfTest [-Pruns=<n>] [-Pseed=<first seed>]` has a robot finish runs on both maps
and check that nothing is left behind: `[runtest]` lines in the log, `DONE: n runs, 0 problems` at the end.
With three or more runs the last one is lost on purpose. A whole run takes about 4 minutes in the cloud, launch included. Two can go side by side
with different seeds. `-Pwing=<id>` starts with that wing. `-Plaps=<n>` instead goes back and forth through Moving Parts and watches its platforms.
`-Pfinale=terraces` plays only that map's finale, every second time made harder as the Challenge of the Mountain does.

For clean review pictures of rooms, use `gradlew roomShots` instead (ROOM_KIT §9c): no HUD, the
room's own cameras, saved next to the bake's report.

## Not there yet

- Crates and the heavy cube are oak planks and an iron block: stand-ins until we have blocks of
  our own. No barrels yet.
- The puzzle rooms have no door logic: nothing locks or opens, the ledge and its door are the goal.
- The line-up shows only what counts as an enemy, so the Keeper from the last fight isn't in it.
- The old `killclaude:arena` dimension and its stash still exist for the smoke test. The playground
  replaces it for everyday playtests.
