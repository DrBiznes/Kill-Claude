# The playground (dev test world)

Decided 2026-11-30 (user): playtests must not need typed commands. There is one flat test world with
things to do in it, and every test action is a button.

**Rule for every later slice:** anything the user is meant to playtest gets a button in the
playground in the same slice. A typed `/killclaude` command is wiring, not a way to play.

## Start it

```powershell
.\gradlew.bat runPlayground
```

- The first run creates a save called `kc_playground` (creative, cheats on, no mob spawning, fixed
  noon) and opens it. Later runs open it directly; there is no menu to click through.
- You land on the hub pad in adventure mode, facing the arena.
- The world is disposable. Delete `run/saves/kc_playground` to start over, or press **Rebuild**.
- `gradlew runClient` opens the game itself, on its main menu. Quitting the playground to the title shows
  the same menu.

Co-op on a dedicated server: `gradlew runPlaygroundServer`. It needs `enable-command-block=true` in
`run/server.properties`, and the Minecraft EULA accepted in `run/eula.txt`.

## What is in it

Dimension `killclaude:playground`: flat grass at Y 64, void biome (no mobs, no weather), permanent
noon. It is a combat zone (`CombatZones`), so weapons, enemies, our HP and the HUD all work.

| Place | Where | What |
|---|---|---|
| Hub pad | spawn `(0, 65, -36)`, facing south | Stone pad with the consoles around it |
| Arena | centre `(0, 0)`, south of the hub | The M1 arena floor, cover and spawn ring at the same coordinates as `killclaude:arena`, with **no walls** |
| Physics yard | west of the hub, `x -46..-17`, `z -52..-23` | Andesite pad with a yellow curb. Props drop on the lantern mark |
| Platform yard | east of the hub, `x 16..56`, `z -56..-20` | Diorite pad with an orange curb: a shuttle lane with a dock at each end, a lift with a tower, a turntable, and a glass water tank. Orange terracotta floor marks where a platform sweeps |

### Consoles

A console is a row of floor buttons with a sign behind each. Colours: red enemies, blue kits, green
player, purple physics, orange platforms, pink items.

| Console | Buttons |
|---|---|
| **Play a run** (right beside the spawn, on your right; white) | **Start** and **The Terraces** (a whole run on the layer 1 map, a new seed each), **The Plateau** and **The Campus** (the old maps, to compare), **Again** (same map and seed). **Wool show**: take one wool, place three. **Stargazer**, **Hall Monitor**, **Stationmaster**, **Dockhand**, **High Striker** and **Gardener**: straight to that boss, with what it needs; Again repeats it. **The Tutorial 1, 2 and 3**: straight to the bell of the last fight (ring it twice), each with other lessons in it (hook and charge; coupling and crate; fall, water and coupling). **Loot run**: The Terraces with 200 Tokens in your purse, at the combat shrine, to try chests and shrines. **Finale run**: the Terraces with two wools placed, on the island in front of the bell. Ring it twice: the lake drains, the island rides down and the last fight begins ([../layers/onboarding/TERRAIN.md](../layers/onboarding/TERRAIN.md) §4). The Challenge of the Mountain on the shore, pressed first, makes it harder. The first build of a map in a world takes some seconds; a bar shows it. You arrive on the entry pad with four starting sets on pedestals and a **Leave the run** button (press it twice). Your inventory is put away and comes back however the run ends. What to look for: [../archive/FIRST_PLAYABLE.md](../archive/FIRST_PLAYABLE.md) §8 |
| **Enemies** (ahead, left) | Token, Tokens x5, Cursor, Spinner, Wave 1–4, Clear |
| **Start set** (ahead, right) | Blade, Revolver, Spark Wand, Chakram: the four starting sets, each with a Scroll of Interrupt (each replaces your inventory) |
| **Loot** (ahead, right, after Start set) | The guns (all six that can drop + ammo), Spells (the three wands, two books and three scrolls of [../MAGIC.md](../MAGIC.md)), Blade & disc (Blade, Chakram, Hard Reset), Refill (spellbook charges + ammo). These add to your inventory ([../m1b/arsenal.md](../m1b/arsenal.md)) |
| **Weapon loot** (on the grass between the hub and the arena, purple) | Loot tier 1, 2 and 3 (one weapon and one supply roll each, as a chest would). The block at its end is a working **Reroll Shrine**: use it holding a gun that isn't a starting weapon. It costs Tokens: press **Tokens** on the Items console first ([../m1b/arsenal.md](../m1b/arsenal.md) §12) |
| **Player** (left of spawn) | Heal + food, Fight mode (adventure), Build mode (creative), Clear inventory, Rebuild playground |
| **Physics** (right of spawn, at the yard) | **Tool Use** (puts the physics tool in your hand), **Targets** (3 Tokens in the yard), Crate, Iron block, Big crate 2x2x2, Stack of 3, Beam, Brick wall (12 bodies), Seesaw (hinged), Jenga (Sable's own test), Kick (launch every body), Clear bodies |
| **Items** (ahead, left, one row past Enemies; pink) | Passives (one of each), Accessories (one of each), Healing, Heart container, Heart pieces (4), Tokens (+25), Hookshot (and takes you to its range), Chest loot (one tier-3 roll), Reset (hearts, Tokens and items) |
| **Platforms** (far left of spawn, on the hub's east edge) | Shuttle, Lift, Turntable, Cargo (3 crates on the shuttle), Tokens (3 on the shuttle), Float test (crate + iron block into the tank), Stop |
| **Moves** (behind the spawn, left; cyan) | Wall Kick, Slam, Leap (each on/off, with the title card), All moves, No moves (also air jumps back to 1), Air jumps (1 → 2 → 3), Jump course (takes you there) |
| **Locator** (behind the spawn, right; light blue) | Teammates (two stand-ins), Down A (teammate A downed on/off), Guardian, Big chest, Exit, Clear |
| **HUD** (across the path to the arena, brown) | Every part of the HUD with made-up numbers ([../HUD_AND_UI.md](../HUD_AND_UI.md) §2): Party (three friends; hold Tab for their builds), One down, Boss bar, Waves, Difficulty (a step up each press), Clock (stop and go), Item procs, Clear. Press E for the inventory with stats; give yourself Items first |
| **Rooms** (behind the spawn, far right; lime) | Specimen (the kit, clean), Specimen (deep in a wing), Arena room (the M1 arena as a kit room), then the three physics rooms: **Push room**, **Tool Use room**, **Lift arena**. Each stamps a baked room and puts you inside its door. **Press the same button again for the room's other skin**; the next room you load comes up in the skin you were last in. **Reset room** (the loaded room and its physics bodies back as baked), Room wave (enemies at the loaded room's spawn markers), Markers (show or hide them) |

**The rooms** (the older baked test rooms, not levels; [../archive/ROOM_KIT_v0.2.md](../archive/ROOM_KIT_v0.2.md)). A Rooms button stamps a baked room north of
the moves course, replacing the last one, and puts you two blocks inside its `in` door.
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
  2026-11-30 (53 was too big in the playtest; the open arena south of the hub is 48), and its
  two doors sit three blocks off centre.
- **Room wave** spawns 6 Tokens on ground markers, 2 Cursors on air markers and a Spinner on a
  turret marker, never within six blocks of you. It stands in for the Pacer. The Enemies console's
  **Clear** removes them; its other buttons still spawn in the open arena.
- **Markers** shows every marker and socket of the loaded room as a floating label; press again to
  hide them.
- Loading a room clears the enemies and the labels of the last one.
- Walk out of either door to get back to the hub: the south door faces it.
- The buttons load what is baked. After changing a kit or a room, run `gradlew roomBake` and
  restart the playground.

**Tool Use** (M1c slices 1 and 2, COMBAT §2.7a). Press **Tool Use**, then **Crate** a few times,
then walk into the yard.
- **Hold right mouse** on a crate within 8 blocks: it floats 2.5 blocks in front of you and
  follows your aim. Let go to drop it.
- **Left click while holding** throws it. **Left click with nothing held** shoves what is in front
  of you, crates and Tokens alike.
- **Targets** spawns three Tokens in the yard. A thrown crate hurts them (damage numbers show);
  aim at head height, a low throw skids along the floor. The Enemies console's Clear removes them.
- **Iron block** is too heavy for one player to grab. **Big crate** (mass 4) too; the Beam (2.5)
  only drags along the floor.
- **Walking into a crate** slides it ahead of you.
- Things to judge: is grabbing and throwing fun, is the hold steady or floaty, is 22 blocks/s
  the right throw, is the damage worth it, does pushing by walking feel right or annoying.

**Items** ([../m2b/items.md](../m2b/items.md)). Passives and accessories work by being carried, so press
the button and go and fight; throw them out of your inventory to lose the effect. The Token count
is left of the hotbar. The **Hookshot range** is west of the arena: orange floor, three anchors in a line
overhead, a tower with a ladder. Hold right mouse on an anchor, let go at speed just before it, and catch the next in
the air. Hold back to brake.
- What to judge: is the pull too fast or slow, does letting go keep enough speed, do the marks on
  the anchors tell you what it will catch, does it catch when you expect, do coins feel good to collect.

**The moves course** is behind the Moves console, north of the hub. It's there to try the moves and
watch the mobility strip beside the hotbar (HUD_AND_UI §2b):

| Piece | Where | Try |
|---|---|---|
| Wall-kick shaft | Left: two quartz walls 2 apart, 12 high, lantern floor | Jump in, then jump against alternate walls to climb. The Wall Kick slot lights while you touch a wall |
| Slam tower | Middle: stone bricks, 10 high, ladder on the south face | Climb, jump off, sneak in the air. Watch the height bar fill; spawn enemies in the arena to feel the shockwave |
| Leap gap | Right: two raised pads with a 6-block gap (terracotta floor) | Sprint along the near pad and jump. The Leap slot shows the cooldown veil afterwards |

**The jump course** is east of the arena; the Moves console's **Jump course** button takes you there. A loop of stone pads two blocks up, with
gaps of 8, 9, 8, 9 and 10, spaced so that jumping again the moment you land carries you round without a stop. The lantern lane beside it is flat, for
building speed. Sprint, jump, double jump late, then hold or press jump as you land and turn in the air.
- What to judge: do you *want* to jump now, does the speed build too fast or too slowly, can you steer it, does a landing ever kill your speed when you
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
| Tokens | Three Tokens dropped onto the shuttle. Stand on it first. The enemy console's buttons still spawn on the arena's rings | |
| Float test | A wooden crate and an iron block dropped into the tank | |
| Stop | Removes the platforms and everything these buttons dropped. The docks stay | |

**Clear bodies** on the physics console removes every body in the playground, platforms included.

- Dying resets you to the hub and clears the enemies, as in the arena.
- In Build mode you can break and place blocks; in Fight mode the playground is protected like a room.
- Feedback for each press shows in chat as grey `[@: ...]` lines.

## How it is built

| Class | Job |
|---|---|
| `world/Playground` | Ids, spawn, `enter`, dev-mode flag (`-Dkillclaude.dev.playground=true`) |
| `world/PlaygroundBuilder` | Stamps hub, arena (`ArenaBuilder.stampOpen`), yard and consoles. `BUILD_VERSION` bump = rebuild on next login |
| `world/PlaygroundCommands` | `/killclaude playground [rebuild\|prop <id>\|platform <id>\|kick\|clear\|bodies\|moves <id>\|locator <id>]` |
| `world/PlaygroundMarkers` | Locator test marks: stand-in teammates and objective lodestones, all under the `playground/` mark prefix |
| `world/PlaygroundEvents` | Dev mode: send players to the playground on login; mark the experimental-settings warning as answered |
| `client/dev/PlaygroundAutoJoin` | Dev mode: create or open the save from the title screen |
| `physics/PhysicsProps` | The test props (blocks stamped, then handed to `SableBridge`) |
| `physics/PlatformProps` | The test platforms: a deck, its mass, and its `KinematicMover` path. The yard's docks are built around its constants |
| `physics/PhysicsRegistry` | Who made which body. The playground's bodies sit under `playground/props` and `playground/platforms/...`, so Stop and Rebuild remove exactly those |

- **A button is a real command block.** Each button stands on a coloured ground block with a command
  block directly underneath, holding one plain command (`killclaude arena wave 2`,
  `execute as @p run killclaude arena gunslinger`, `killclaude playground prop crate`, ...). In Build
  mode you can dig one up and edit it; Rebuild puts the originals back.
- **Why the command block is under the ground block:** a button strongly powers the block it sits
  on, and a command block next to a strongly powered block fires too. With the buttons directly on
  the command blocks, one press ran its neighbours as well (found by the self-test).
- **Arena commands work in the playground.** `/killclaude arena spawn|wave|clear|heal|give|<kit>|rebuild`
  act on the playground when run there. Kits replace the inventory with no stash, because nothing in
  the playground is real.
- **Bodies do not survive a restart.** Sable saves bodies with the world, but which ones are ours and
  which are platforms is memory only. The first login after a server start removes whatever an
  earlier session left, so a saved platform never comes back as a loose deck.
- **Outside dev mode** the dimension exists but is empty, and `/killclaude playground` refuses to
  take a player there, so nobody wanders in from the game.

### Adding a button

Add a `button(...)` or `buttonSub(...)` line to the console in `PlaygroundBuilder.layout()`, add
`killclaude.playground.btn.<id>` (and `.sub`) to `en_us.json`, and bump `BUILD_VERSION`. Sign lines
fit about 14 characters. A new area gets its own console, base colour and floor pad.

## Self-test

```powershell
$env:KC_PLAYGROUND_SELFTEST='1'; .\gradlew.bat runPlayground
```

`dev/PlaygroundSelfTest` rebuilds the playground, presses every button the way a player would, logs
what each command block answered (`[selftest]` lines in `run/logs/latest.log`), saves a screenshot a
second to `run/screenshots/kc_selftest_NNN.png`, and closes the game. Run it after changing the
layout. Add new buttons to its script. It takes about four minutes.

In the platform yard it also plays a little: it stands the player on each platform for five seconds
and logs `PASS ride ...` or `FAIL ride ...` (how far the deck went, how far the player was carried,
how far they slipped), counts the cargo crates still on the shuttle, stands on the shuttle with
three Tokens and logs where they are and the player's health, and logs where the float-test bodies
came to rest. That says whether riding works at all. It does not say how riding feels.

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

**Tool Use only.** `$env:KC_SELFTEST_ONLY='physics'` instead runs just the Tool Use part, about
half a minute: the button hands over the item, then the same input edges a client sends grab a
crate, hold it, throw it and shove a second one, each logged as `[selftest] PASS tool use ...`.

**Items only.** `KC_SELFTEST_ONLY='items'` presses the Items console, checks the results and rides the
Hookshot to an anchor with the real client. About 20 seconds. `KC_SELFTEST_ONLY='hookshot'` swings its whole range
at speed and takes five screenshots a second, for looking at the marks and the model.

**Jumps only.** `KC_SELFTEST_ONLY='jumps'` has a robot press the real movement keys: single, double and chained jumps down the lane, then the jump
course. It logs how far and how fast each one went. About 40 seconds.

**Weapon loot only.** `$env:KC_SELFTEST_ONLY='weapons'` runs the Weapon loot console, a real click on the
Reroll Shrine, Token Stream held, firing, reloading and seen from the front, then the other five guns the same way. Under a minute.

**Runs only.** `KC_SELFTEST_ONLY='run'` presses the four Play a run buttons, takes the revolver from its
pedestal and leaves by the button, each time. About a minute.

**Whole runs.** `gradlew runRunSelfTest [-Pruns=<n>] [-Pseed=<first seed>]` has a robot finish runs on both maps
and check that nothing is left behind: `[runtest]` lines in the log, `DONE: n runs, 0 problems` at the end.
With three or more runs the last one is lost on purpose. About 45 seconds a run. Two can go side by side
with different seeds. `-Pwing=<id>` starts with that wing. `-Plaps=<n>` instead goes back and forth through Moving Parts and watches its platforms.
`-Pfinale=terraces` plays only that map's finale, every second time made harder as the Challenge of the Mountain does.

For clean review pictures of rooms, use `gradlew roomShots` instead (ROOM_KIT §9c): no HUD, the
room's own cameras, saved next to the bake's report.

## Not there yet

- Crates and the heavy cube are oak planks and an iron block: stand-ins until we have blocks of
  our own. No barrels yet.
- The puzzle rooms have no door logic: nothing locks or opens, the ledge and its door are the goal.
- No target dummy or DPS readout.
- The old `killclaude:arena` dimension and its stash still exist for the smoke test. The playground
  replaces it for everyday playtests.
