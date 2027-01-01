# Roadmap

The one place that says what is happening. Last rewritten 2026-12-31, for 0.2.5: what is built was taken out. Whoever lands something updates it in the same
pull request. Thread names in the tables are chats of one Claude project: a chat working alone can't reach them, and picks the work up from the doc its row names ([dev/ONE_CHAT.md](dev/ONE_CHAT.md)).

## 1. Where we are

**Versions** (**Decided**, james, 2026-12-29): minor versions (0.2.1, 0.2.2, perhaps up to 0.2.20) are fixes and playtest feedback, even when that adds content. A version like **0.3.0** is a big, focused content update: more branches behind the same doors (§3b), layer 4, the modifiers and the other ending. The `-b` builds ended with 0.2.0-b6.

**In the game** (§3a has the table): three layers of a run (the ending after them is parked, §3c), five worlds (The Terraces, The Sandbox, The Frontier, Cold Storage, The Fine Print), the hub as an island of its own, run saving, the invite lobby, watching, the live director with a stand-in, 86 passive items, our own camera, HUD, menus and fonts, music and sound for every layer, playtest stats.

**0.2.3** (james, 2026-12-30) gathers a day of work, local and from cloud chats, in one build ([CHANGELOG.md](CHANGELOG.md)):

| What | Where it is written | Who has tried it |
|---|---|---|
| **Saves in the game's own folder,** `killclaude/`: a deleted instance is a fresh start | [dev/PROFILE.md](dev/PROFILE.md) | Game tests. No person |
| **Starting and playing together:** first-time setup, invites through e4mc again (voice chat parked), a new party screen at a port | [HUD_AND_UI.md](HUD_AND_UI.md) §2h, §6e, [LOBBY.md](LOBBY.md), [VOICE.md](VOICE.md) | Robots through the menus. **No friend on another network has joined since the return to e4mc.** First to try: invite one |
| **The story from the first minute:** Claude's message, a local who stops him in every world, his asking round the Old Town | [STORY.md](STORY.md) §2c | Game tests. No robot, no person. THE HUB, **The opening**; WALKING CLAUDE, **First time here**, **He asks around** |
| **Loot:** weapons only from weapon chests and the shop, a shop of each player's own, Shrine of Chance, a last boss that leaves passives and one weapon at most | [LOOT.md](LOOT.md) | Game tests and robot runs |
| **The Toy Chest:** Tool Use aims true, has a model and a beam; the Stub | [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.7a, [ENEMIES.md](ENEMIES.md) §4 | Robots; nobody has seen the Stub's model in a game. **Waits for Blockbench:** a look at the tool's model. The Stub is not in the Hookshot branches yet |
| **The Stargazer** reworked round its floor and the Hookshot | [BOSSES.md](BOSSES.md) §3 | A robot. Rows wait in [PLAYTESTS.md](PLAYTESTS.md) |
| **The sand turtle,** The Playhouse's Hecklers, The Clock Tower's third floor, Load Test's plates, pushing crates | Each world's README | Robots |
| **Fonts:** display, small and Claude's voice | [HUD_AND_UI.md](HUD_AND_UI.md) §1a | Seen in a client. No person has read a screen in them |

**0.2.4** answers james's notes on 0.2.3, row by row in [PLAYTESTS.md](PLAYTESTS.md): The Heist as a Hookshot branch, Last Call's stockroom and the piano's new waves, the Few-Shot sets, The Express, a monument for each world, a side view that aims, a Magic Lantern that explains itself. Robots have been through them, no person.

**Subagents 2.0 is in 0.2.4 too** (**Decided**, james, 2026-12-30): the pets become equipment on the F key, and the Site Map's job moves to one of them. The plan and what of it is built: [SUBAGENTS.md](SUBAGENTS.md) §7.

**0.2.5** (james, 2026-12-31) gathers everything since 0.2.4 in one build ([CHANGELOG.md](CHANGELOG.md)). It builds and the game tests pass, but for a few that fail now and then (below). **No robot has been through the joined build yet, and no person has played it:** what a row says was tried on its own branch.

| What | Where it is written | Who has tried it |
|---|---|---|
| **The ranch redesigned:** food, play things that raise all pets, outfits for looks. Open for james: §11 | [RANCH.md](RANCH.md) | Robots. The picture review stopped part way: never looked at are the large GUI size, the dye pot and mirror, room levels 2 and 3, Grand outfits and clothes on pets, the garden, pets' life, anything from behind |
| **Forty melee weapons** in seven families, three new earned Legendaries, the magic redrawn in pixels | [m1b/melee-kit.md](m1b/melee-kit.md) | A robot's screenshots. james tried Zero Latency's time stop before the redraw |
| **Forty guns,** ten of them new | [m1b/gun_rework.md](m1b/gun_rework.md) | Robots |
| **Three magic styles,** 14 weapons. The books and scrolls are gone (**Decided**) | [MAGIC.md](MAGIC.md), [MAGIC_BRIEFS.md](MAGIC_BRIEFS.md) | Screenshots |
| **Ten utility items** in place of grenades, scrolls and books. **Not built:** the director handing one out, and Breakpoint | [UTILITIES.md](UTILITIES.md) | A robot; screenshots |
| **Weapon chests in three rarities** | [CHESTS.md](CHESTS.md) §2 | Game tests |
| **The way between layers:** the Keeper's little world and the cubes, polished miniatures. Still to do: a look in Blockbench at the pedestal, the Keeper's `unpack` and the five miniatures, the sounds by ear | [CAMERA.md](CAMERA.md) §4d, [HUB.md](HUB.md) §4a | A robot. Its checks of a boss film and of "renovated leads to the tables" fail |
| **Bosses:** The Stacker's look and drawers, the King of the Castle's sand, Jack's rally and the marble room's holes | [BOSSES.md](BOSSES.md) | Robots. The one in Pull Request crosses the step drawers at 8 s, not at the 6 s they have now |
| **Crates as slippery as ice,** plates that catch them; sleds that hurt nobody; Short Fuse, Load Test and Few-Shot repairs | [GAME_DESIGN.md](GAME_DESIGN.md) §1b, each world's README | Game tests, some robots |
| **Sitting out at the gate,** more than four in a lobby | [LOBBY.md](LOBBY.md) | Game tests |

**After 0.2.5, the ranch polished** (james, 2027-01-01): everybody starts with no Subagent and earns the Fork from a quest on The Terraces ([SUBAGENTS.md](SUBAGENTS.md) §4), the first visit teaches quests, sewing and dyes ([RANCH.md](RANCH.md) §8), and the porch steps are rebuilt. Old profiles are not carried over (**Decided**). **Only checked:** it compiles, and `levelViews` of the homestead and The Terraces report no problems. **No game tests, no robot and no person has run it** (james: no tests this time). First to run: the game tests, the `ranch`, `book`, `lost` and `subagents` robots, `runRunSelfTest`, and a look at the new lesson steps on screen.

**Expeditions and wild groves** (james, 2027-01-01, [RANCH.md](RANCH.md) §2): built. Checked: it compiles, the ranch, sewing, playground and level game tests, and a picture of each grove. **No robot and no person has played it:** not yet tried are hitting a node in a real run, the stove's second page, the Ranch page and the new chat lines. The numbers (2 runs, 3 timber, what a node gives) are first guesses. The signature dishes are served as home dishes until they have models.

**Tests that fail now and then:** `lifeplaybreaksoffanywhere` and `gamestower` (the pets at the ranch; a pet left up on the trampoline tower, a tower of crates that will not stand or fall; about one run in five, also on the ranch's own branch).

**The most important feature is the live AI director** (**Decided**, james, 2026-12-27: "the huge most important feature of this game which is the live agent api feature we want to design our game in a way
that the ai director actually does some cool stuff so consider that in the branches and all of that"). So every branch, enemy, chest and world is planned with what he can see and do there:
[dev/ORCHESTRATION.md](dev/ORCHESTRATION.md) §3a. The director himself is in [AI_DIRECTOR.md](AI_DIRECTOR.md), how he is built in [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md).

**What james said in each playtest, what was done and what is open: [PLAYTESTS.md](PLAYTESTS.md).** Read it before you rework something they have played.

**Leave weapon damage alone** (**Decided**; weapon versions, COMBAT §2.2a, are the one exception, james, 2026-12-28): some weapons are too strong against today's few weak enemies, but nothing is tuned until there are more enemies, more layers and a multiplayer test, or james says so while balancing in the playground.

**For every layer:** getting around is fun, and one unique thing stands out: a huge creature, a machine, a ride (**Decided**, james, 2026-12-28; ROOM_KIT §4f). Chosen before the terrain, tried in the playground before the layer is built.
**For every layer, branch and hub:** it names the normal Minecraft biome it carries, so that fog mods and shaders work with it (**Decided**, james, 2026-12-27; ROOM_KIT §2f).

## 2. Now: what is open

**`main` is the trunk:** every branch starts from it and every pull request goes into it.

**Built, and waiting for a person.** Finished means a person has tried it: the hub alone, the lobby and playing together with two.

| What | Where |
|---|---|
| **The chase:** arrivals, Keeper scenes and going on. WALKING CLAUDE, **First time here** and **A Keeper comes out** | [STORY.md](STORY.md) §2, §2c |
<<<<<<< HEAD
=======
| **The opening:** the message and quay, personal practice chest, goal card and first-run hints. THE HUB and HUD playground boards | [STORY.md](STORY.md) §2c |
>>>>>>> origin/claude/tutorial-opening
| The Fine Print and The Frontier: robots have won them | Their READMEs |
| Leaving a run and coming back; watching a run; only the same build gets in | [dev/SAVING.md](dev/SAVING.md), [PLAYING_TOGETHER.md](PLAYING_TOGETHER.md), [LOBBY.md](LOBBY.md) §1a |
| The hub's rebuilt town: workshop, great hall, museum, Keepers' corner, the stones | [HUB.md](HUB.md) §2f |
| The new harbour: gatehouse, breakwaters, party screen, the Harbour Star | [HUB.md](HUB.md) §2e |
| The view from behind, in whole runs and films | [CAMERA.md](CAMERA.md) |
| **The forty melee weapons:** feel, sound, balance, two players, how much of the view their magic covers. BLADES pages, WEAPON TRIALS → What I hold | [m1b/melee-kit.md](m1b/melee-kit.md) |
| Items 2.0: both waves, the worn models, the effects ladder. Open rows in PLAYTESTS | [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §3e, §3f |
| The director's overhaul for 0.1.0: **the real Claude hasn't said a word in it yet** | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) |
| The money of 0.2.2 and the loot of 0.2.3 | [LOOT.md](LOOT.md), "The sums" |
| Music, water and air: listen in the playground, MUSIC and WATER AND AIR | [SOUND.md](SOUND.md) §3a, §4a |

**Next, in this order** (**Claude's call**, after james's order of 2026-12-27 and 2026-12-29):

1. **The robots through the joined 0.2.5, then what its playtest says.**
2. **An item is one definition** (**Decided**, james, 2026-12-29: "before any more items or weapons are added to the game"). Its tier, stacking, numbers, the numbers its text shows, its hit tags, what it hooks into, its worn place and its effect sit in one entry, where today they are spread over `Passive`, `ItemTuning`, `Procs`, `Wave`, `Wave2`, the lang file and the worn files. All 86 items move over with no change in play; the game tests must pass unchanged. Weapons get the same where it is cheap. **No new item or weapon before it.** The melee weapons in files of their own are close to this already; the Blade, Reply All, the twelve in `MeleeModule` and the guns and wands are not.
3. **Cold Storage:** its branches' revisions after james's playtest of 2026-12-29 ([its README](layers/cold_storage/README.md) §13), then its move to layer 2 beside The Sandbox ([what that needs](layers/COLD_STORAGE_AS_LAYER_2.md)). The Fine Print then has layer 3 to itself until another world joins it; next there: the Loose Leaf and a fourth branch.
4. **0.3.0:** more branches behind the same doors (§3b), then layer 4 (§3).

**Also open, any time:**

| Work | Where |
|---|---|
| **The director:** jobs D4 to D6, and james plays with the real Claude | [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md) §8 |
| **Final bosses:** what every final boss shares, and a second one for The Terraces | [BOSSES.md](BOSSES.md) §1a |
| **The player's moves:** Slam, Leap, Wall Kick, the wands and the Hookshot | [MOTION.md](MOTION.md) |
| **About fifteen new enemies,** each its own design, with tags that let fights swap them (**Decided**) | [ENEMIES.md](ENEMIES.md) |
| **Layer 1 revisions:** tools stay in their branch, secrets reached with movement items. No more decoration in the hidden branches (**Decided**, ROOM_KIT §3c) | COMBAT §2.7, ROOMS §2d |
| **Sound:** old direct sound calls moved to names of ours (S4), then the director's moments (S5) | [SOUND.md](SOUND.md) |
| **Unlocks:** the memorial wall | [UNLOCKS.md](UNLOCKS.md), [HUB.md](HUB.md) §4c |
| **PvP, "Red Team":** designed, nothing built. **Much later** (**Decided**, james, 2026-12-31) | [PVP.md](PVP.md) |
| **The hub:** its remaining people (paused by james, 2026-12-27, until they say so) | [HUB_PEOPLE.md](HUB_PEOPLE.md) |
| **The opening:** message and quay, practice chest, gate, first-run cards | [dev/OPENING_SCRIPT.md](dev/OPENING_SCRIPT.md) §14 |
| **A first-time setup beyond 0.2.3's:** brightness, the view, language once we have a second | [HUD_AND_UI.md](HUD_AND_UI.md) §6e |

### Into `main`

Only on james's word.

1. One slice, one pull request into `main`, with build and game tests green ([dev/ONE_CHAT.md](dev/ONE_CHAT.md) §5).
2. **Merge with "Create a merge commit".** Never "Squash" or "Rebase": those make new commits, and every open branch that holds the same work would then clash with `main`.
3. A branch that is merged is deleted, here and on GitHub.

## 3. The way to the first complete game

1. **Layer 4 and the boss layer.** Two things here are firm and one is not (james, 2026-12-29):
   - **The structure stays:** layer 4 is one world that is always the same, "a big sprawling final layer" like the Great Plateau, and the ending follows it. james: "we wont want to change the game structure I think".
   - **The other ending stays:** a trial that unlocks a modifier, in place of the fight with Grok ([New World](layers/new_world/README.md) §6).
   - **Which world layer 4 is, is a future plan that may change.** [New World](layers/new_world/README.md) is written, james has read it, changed it and calls it "a good idea". Nothing of it is built. After a lot of play "we might want to change the layer 4 plan entirely". Until then it is the plan, and nobody builds from it without asking james.
2. **Kept beside it as future plans:** [Latent Space](layers/latent_space/README.md), designed, for layer 3; two starts, [The High Seas](layers/high_seas/README.md) and [The Outpost](layers/outpost/README.md), which james hasn't read; and [The Benchmark](layers/benchmark/README.md), a page and a picture. Worlds are designed theme first (STORY §4).

The old milestone names M0 to M6 are retired; what they covered is in [archive/MILESTONES_M0-M2.md](archive/MILESTONES_M0-M2.md). The big round of 2026-12-27 is over: its threads and briefs are in [dev/BIG_ROUND.md](dev/BIG_ROUND.md) and [dev/BRIEFS.md](dev/BRIEFS.md), as history.

## 3a. The whole game: what exists, and the order to build it

The design is [WHOLE_GAME.md](WHOLE_GAME.md). As of 2026-12-29:

| Part | What | How far |
|---|---|---|
| Layer 1 | The Terraces | **Built, in runs.** james has played it many times |
| Layer 2 | The Sandbox | **Built, in runs.** james has played it |
| Layer 2 | The Frontier | **Built, in runs** since PR 263. Robots only, as far as the docs say |
| Layer 2, after 0.1.0 | Cold Storage | **Built, in runs as layer 3.** james played it on 2026-12-29: the land is good, all its branches need serious revisions. The move to layer 2 is planned, not done ([what it needs](layers/COLD_STORAGE_AS_LAYER_2.md)) |
| Layer 3 | The Fine Print | **Built, in runs.** Robots only |
| Layer 3 | Latent Space | **Designed,** a future plan. Nothing built |
| Layer 4 | New World | **Designed,** a future plan that may change after playtests. james has read it and changed it. Nothing built |
| The ending | The Long Way Home, Mecha Grok | **Built, parked** (§3c): no run meets it. james hasn't played it |
| The other way | The trial that unlocks a modifier | **Designed** on New World's page, §6. Greed can be switched on freely meanwhile |
| Between layers | Talk to the freed Keeper to go on; Tokens reset | **Decided** on 2026-12-29, in work in other threads |
| The loop | Layers 5 and 6, the taken-over look | **An idea with rules:** james's rules are decided, the rest is proposed (WHOLE_GAME §5) |
| Loop-only worlds | The Benchmark | **A start:** a picture and a page |
| Layer 7 | A new world, always the same | **An idea.** One suggestion in WHOLE_GAME §6 |
| The new final boss | | **An idea.** The same |
| Worlds for later | The High Seas, The Outpost | **Starts,** a page each. Proposed, james hasn't read them |
| Worlds for later | The Workshop, The Cookie Jar, The Server Farm, The Gallery | **A row each** in STORY §4 |

**The order** (**Decided**, james, 2026-12-29: the main game first, looping after it, layer 7 and its boss last):

1. **The main game.**
   1. Layers 1 to 3, with what the playtest of 2026-12-29 asked for. A run is won with layer 3; the ending is parked for a later release or a rework.
   2. Cold Storage moves to layer 2.
   3. 0.3.0 begins with more branches behind the same doors, themed sets first (§3b).
   4. The layer 4 update: New World, the other ending with Greed's trial, then Latent Space. The route gets its fourth step, and the ending comes back after layer 4, as it was or reworked. That is the first complete game.
   All of it is built so that the loop needs no rebuilding: WHOLE_GAME §7.
2. **The loop:** the choice at the Keep, layers 5 and 6, the taken-over look, one loop-only world, and until layer 7 exists the way home after layer 6.
3. **Layer 7 and the new final boss,** and more loop-only worlds.

## 3b. For 0.3.0: more branches behind the same doors

**Decided** (james, 2026-12-29). Every world keeps its own branches, none is shared. A map keeps its two landmark spots and its few hidden doors, and gets **more hidden branches than it has doors**, swapped at those doors from run to run. The rules: [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §3b and §3c. The files already follow the layout: world, then built in or hidden (ROOMS §3d). Nothing else of this section is built yet.

**New branches go on with the Hookshot and Tool Use** (**Decided**, james, 2026-12-30: "more future layer branches should continue to expand on the hookshot and gravity gun"; the gravity gun is Tool Use). Those two tools are what our branches do that no other game's do, and each has only a few so far: the Hookshot in Line of Sight, Garbage Collection and The Sandbox's two, Tool Use in The Toy Chest and Last Call. So of the new branches in every world, on every layer, at least one is built round one of them, and each asks something of the tool that no earlier branch did: a new thing to hook or to throw, a new enemy that needs it (as the Stub does), a boss whose room changes round it (as the Stargazer's floor does). A later layer may ask for both in one branch. COMBAT §2.7 and §2.7a have the tools; [GAME_DESIGN.md](GAME_DESIGN.md) §1b has what physics is for.

**Where each world stands,** from its layer class on 2026-12-29:

| World | On the map | Hidden, in the draw | Set | Waiting or out |
|---|---|---|---|---|
| The Terraces | 2 spots, 2 buildings each | 5, each with a front of its own | The Firework Shed | |
| The Sandbox | 2 spots, 3 buildings | 4, behind 4 plain doors | | The Sand Works: built, playground only until james has played it |
| The Frontier | 2 on the land, no spots | 3 | | |
| Cold Storage | 2 spots, 1 building each | 3 | | The Rink and Thaw, out of the draw |
| The Fine Print | 2 on the land, no spots | 1 | | A fourth branch is planned in its README |

**The work,** in this order (**Claude's call**):

1. **Every world's README lists its doors:** where each is, its look, and which branches fit it. Today only The Sandbox's doors take any branch; elsewhere a door and its branch are one.
2. **The draw goes by door:** a layer names its doors and each door's branches, as a spot names its buildings. The Sandbox works so already.
3. **More themed sets,** the kind james wants most. One per world, behind a door it suits:

   | World | Set | Door | Twist |
   |---|---|---|---|
   | The Terraces | The Firework Shed | Its own front | Powder kegs. **In runs** |
   | The Sandbox | The Sand Works | A plain door | **Built.** Goes into the draw when james has played it |
   | The Frontier | **Proposed:** The Stockyard | A barn door | Gates that swing shut and pens that open: a fight you fence in |
   | Cold Storage | **Proposed:** The Cannery | A harbor shed | Conveyor floors, with crates riding them |

   The two proposed ones are a start; whoever builds one picks its door first and may find a better idea. The Fine Print gets hand-built branches first.
4. **More hidden branches by hand,** the Hookshot and Tool Use first (above), until every world has two more than it has doors. First where a run sees everything today: The Fine Print, then Cold Storage and The Frontier.
5. **Second buildings** for the spots that have one, as before (ROOMS §3b).

Cold Storage's branches need their revisions first (§3a), and The Rink and Thaw may come back as variations once the sled rides are judged.

## 3c. For 0.3.0: new worlds, what is parked for them, and room for a world with rules of its own

Notes, not a plan: none of it is started, and each world gets its brief when its turn comes. Where a world goes among the layers is in [WHOLE_GAME.md](WHOLE_GAME.md).

**1. Parked: the elevator and the kraken** (**Decided**, james, 2026-12-30: "save the kraken and elevator, that part is very good"). The Cache left the game in 0.2.2, and this one scene of it stayed: a little copper submarine on rails sinks through a ring of falling water into a closed deep, past a reef and three wrecks to a lost city, and on the way a squid on the wall, whose eye has followed the cabin, takes hold of it, shakes it and lets it fall. Claude designed and built it.

| What | Where |
|---|---|
| The code | `rooms/content/parked/kraken`: `Elevator` (the submarine, its rails and the ride), `Deep` (the chamber, reef, wrecks, squid and city), `SeaRock` (its few colours), `KrakenDeep` (the least stage it needs: a drum of rock with a landing), `KrakenStation` |
| Its haze | `client/sky/DeepScene`, and the air `sound/Air.DEEP` |
| How it stays alive | `Layers.PARKED` names the stage, so it has a level id (`kraken_deep`), is sculpted and checked like any level, and compiles with the rest. No run goes there and nothing is saved |
| To try it | Playground, WORLDS, **THE DEEP**, *Ride it*. Ring the bell on the landing and stay on the deck |
| Checked | The game tests build and check the stage. **No robot and no person has ridden it since it was cut out of The Cache,** where a robot rode it |

**1a. Parked beside it: The Collector** (**Decided**, james, 2026-12-30: "You can park the collector too"). The Cache's final boss, a copper octopus in a diving helmet whose hands you empty. Claude designed and built it, and it fits the same sea. It is kept whole and working, out of every run: no layer's finale, no draw, no unlock, not in the museum or the hub, and the director knows nothing of it.

| What | Where |
|---|---|
| The code | `enemy/boss/CollectorEntity` and `CollectorArmEntity` (a boss is registered with the others, marked `parked()`), their renderers in `enemy/client`. `rooms/content/parked/collector`: `CollectorCourt` (the least stage it needs: a bare deck of planks) and `CollectorStation`; its `package-info.java` lists the rest |
| How it stays alive | `Layers.PARKED` names the court (`collector_court`), two game tests fight it, and a robot can: `runRunSelfTest -Pboss=finale/trial_0/trial_1/collector` |
| To try it | Playground, WORLDS, **THE COLLECTOR**, *The Collector* |
| Not kept | The Cache's sea chest it fought in, its song, its trophy and Keeper's line, its machine in the ending |
| Its design | [BOSSES](BOSSES.md) §42 and §43 |

- **For which world** (**Proposed**, james's two ideas), the scene and the boss together: a pirate sea, where it is the way down under [The High Seas](layers/high_seas/README.md)' Wreck Reef, or a world of its own after *Twenty Thousand Leagues Under the Sea*, all brass and portholes, where the kraken comes back as the final boss.
- **Whoever takes it** moves the classes into the world's own package, gives the elevator its stops, and takes the stage out of `Layers.PARKED`. For The Collector: name `CollectorCourt.COLLECTOR` in the world's `finals`, drop `parked()` and the court, and give it a song, a trophy and a Keeper's line.
- **Also kept, as sources only:** the Blockbench files and scripts of The Cache's bosses and people in `art/` (`collector`, `collector_arm`, `angler`, `magpie`, `siphon`, `figurehead`, `deck_cannon`, `evictor`, `bottling`, `keeper_cache`, `world_cache`, and `art/items/golden_things.py`). The torpedo tubes (`physics/torpedo`, ROOM_KIT §4l), the brass and verdigris blocks, the sea glass and the room that rolls (CAMERA §3a) are in the game and free.
- **Not kept:** the land, the tide, the four branches and their rooms. They are in the history at the same commit, and nobody should build from them.

**1b. Parked: the ending** (**Decided**, james, 2026-12-31). The way home and the last fight, both built, out of runs until a future release or a rework. A run is won with its last layer. Where it is, how it stays working and how it goes back: [FINALE.md](FINALE.md). When it comes back, **Mecha Claude,** a co-op Rock 'Em Sock 'Em punch-out, takes the place of the tower (**Decided**, james, 2026-12-31; FINALE §2c).

**Winning layer 3 counts as saving Claude meanwhile** (**Decided**, james, 2026-12-31: leave it as built), so the hub, the menu and the credits change as they did after the last fight, and the credits go on naming Grok.

**2. A new world: a pagoda** (**Proposed**; the theme and three ideas are james's, 2026-12-30). A tower in the Japan of the Edo period, samurai with anime powers, and the joke is on the shows everybody has been watching: Demon Slayer and its kind, and the isekai ones. The start of a brief is [layers/training_arc/README.md](layers/training_arc/README.md).

**2a. A new world: a floating island ecosystem** (**Proposed**, 2026-12-31, for 0.3.0). One earth-chunk suspended in air with waterfalls pouring off multiple edges, a small forest on top, exposed roots and hanging rocks underneath, and smaller floating rocks linked by ancient chain bridges, built around Hookshot and Tool Use. The start of a brief is [layers/floating_point/README.md](layers/floating_point/README.md).

**3. Room for a world that brings rules of its own** (**Claude's call**). james wants a later world with its own gravity, small cube planets you walk all the way round, as in Super Mario Galaxy, with Sable doing the physics. [Latent Space](layers/latent_space/README.md) is the nearest plan we have. Nothing is built for it. What the layout has to allow, and what is in the way today, is in [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) §6a. The short of it: such a world is still one `Layer` in `rooms/content/<world>/`, and its machinery is a package of its own beside the land, never a special case in `run` or `rooms/level`.

## 4. What agents may decide alone

| Go ahead, and write it down | Ask james first |
|---|---|
| Layouts, palettes, enemies, numbers, names, puzzle and boss design inside the story and the pillars | Changing something marked **Decided** |
| Fixing what a playtest or a test showed | Merging to `main`, unless they have said to |
| Replacing your own earlier work | A new required mod, or anything that costs money or publishes something |
| Picking a default for an **Open** question | Resuming something they paused |
| Refactoring inside a module you own | Real people, real brands, or anything near the parody rules (GAME_DESIGN §2.9) |

When a choice is cheap to undo, make it and go on. Bring james a short list of real questions, not every fork.

## 5. Waiting for james

None of it holds up the work. Add a row, with what we assume meanwhile, when something needs them.

| Question | We assume meanwhile |
|---|---|
| **Second final boss on The Terraces:** The Welcome Party? (**Proposed**, BOSSES §1a) | Yes |
| **What stands out in The Workshop, and gets you around:** a giant seesaw that throws you? (**Proposed**, ROOM_KIT §4f) | Yes. Tried in the playground first |
| **Which songs play where, and does the water and air sound right?** Listen in the playground, under MUSIC and WATER AND AIR (SOUND §3a, §4a) | Our first choice plays |
| **The sand turtle in The Sandbox:** is the long way round worth riding, the seat in the corner worth the trip, and should The Challenge of the Mountain be up there? (**Claude's call,** [layers/sandbox/TURTLE.md](layers/sandbox/TURTLE.md) §2, §3). THE SANDBOX page: **Turtle asleep**, **Turtle wakes** | Yes to all three |
| **The loop and layer 7:** five questions with a suggested answer each ([WHOLE_GAME.md](WHOLE_GAME.md) §8) | The suggestions. Nothing of it is built before the main game is done |
| **Launch Pad** throws a player about 6 blocks up, which can clear low walls during a fight (UTILITIES §4). Fine, or lower? | Fine |
| **Push to Prod's rack** can be climbed for the 6 s it stays, outside fights too (UTILITIES §4). Fine, or only in a fight? | Fine |
| May a branch have a secret with a chest? (ROOMS §2d) | One at most, from the second world on |
| **The next two sets:** The Stockyard, The Cannery? (**Proposed**, §3b) | Yes |
| **PvP,** when it is taken up: its name and the two opening modes ([PVP.md](PVP.md) §9) | Red Team; Duel and Crate Fight |

## 6. Open, for a playtest to answer

- Is each item's stacking curve right? (TIERS §5)
- **A last boss that leaves passives** (0.2.3): does the end of a layer still feel like a reward with a weapon only about one time in three? ([LOOT.md](LOOT.md), "The last boss")
- **The money of 0.2.2:** does a layer feel tight in the right way, with two branches leaving the golden chest shut and the third paying for it? Is nine small chests of fourteen too many to walk to? Does a Legendary feel like a reward at about one a run, or too rare? ([LOOT.md](LOOT.md), "The sums"; [TIERS.md](TIERS.md) §3b) Worked out and tested by robots, not played.
- Greed, the first run modifier: is it fun that one fast player can empty the starter chests, and does a party of four find enough? ([MODIFIERS.md](MODIFIERS.md) §3) Needs two people.
- How long does a layer take? The targets are guesses.
- Are the countdowns at doors right (10 seconds, 3 if everyone is there), and is waiting as a ghost until the boss too long? ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)) Needs two people.
- Is Double Jump right as something everyone has from the start? Everything so far assumes it.
- Dodge roll, as in Gungeon, or stay with position and jumps?
- Is a slow Mecha Grok dull? (COMBAT §5)
- The final name, and a legal look at the parody before anything is public.
