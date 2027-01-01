# Kill Claude: game design

A co-op roguelite for 1 to 4 players, and a **total conversion** of Minecraft: its own main menu, its own world, its own hub.
Zelda-style branches, Enter the Gungeon gun-collecting, Risk of Rain 2 item stacking and loot, and escape-room puzzles, run by an
AI host whose worlds somebody has ruined. It plays as **vanilla-plus**, in the tradition of CTM maps
([research/CTM_MAPS.md](research/CTM_MAPS.md)).

This doc says what the game is. What we are working on is in [ROADMAP.md](ROADMAP.md); every other doc is listed in
[README.md](README.md). The story is a small one, carried by the shopkeepers (**Decided**, james, 2026-12-27; STORY.md); everything else here is decided or Claude's call.

**Words we use.** A **run** is one attempt. A run crosses several **layers**. Each layer is one **world** with a **main area** and
**branches** ("wings" in code and older notes). A branch ends in a boss and a piece of **wool** for the **monument**. The **Guardian** is the boss
of the layer, fought in the main area; its fight is the **finale**. A layer can have several, one per run.

## 1. Pillars

1. **Your build is the story of the run.** Early item luck pushes you toward a build; later choices commit to it.
2. **Hand-made places, shuffled per run.** Every space, puzzle and fight is authored and playtested. A run shuffles which worlds
   and branches you get and what is in the chests; the rooms inside a branch keep their order. **One exception,** the plain combat branches: they are laid out anew each run, from handmade rooms (ROOMS §3c).
3. **Claude is a character, not a feature.** He talks, remembers and bargains. But somebody is hacking him while
   you play, and in the end he needs your help.
4. **Readable chaos.** Bullet-hell-lite: lots on screen, everything telegraphed, vanilla-plus movement.
5. **Cheap to run.** A full run should cost cents. With no API key the game still works.
6. **Vanilla-plus, CTM heritage.** It should feel like Minecraft with more, not a different game: full
   inventory, vanilla HUD with additions, vanilla blocks, chests, signs and books, and a monument to
   complete. Replace a vanilla system only when the game needs it (e.g. HP in combat zones).
7. **Every world is somewhere else.** Like the kingdoms of Mario Odyssey, no two look or feel alike, and the story says why
   (STORY §4).

## 1a. Our direction, and where it comes from

**Keep going the way we are going** (**Decided**, james, 2026-12-27: "what we have now is good so we should continue with our current design direction and philosophy"). New work should feel as if it had always been part
of this game. A better idea inside this direction is welcome. A new direction is james's to give.

**What we take from each.** The left side is james's: they named it, and quotes are their words. *What we take* is what the design docs already say. Where it says **reading**, it is Claude's guess at what james likes there.

| From | What we take | Not this | Match this |
|---|---|---|---|
| **Zelda** ("three times and you win sort of thing with a custom boss like in zelda games", "zelda floor layout") | A branch teaches one idea: introduce, practise, twist, exam. Its boss is the exam, in three rounds. A tool belongs to its branch ([ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §4a, [BOSSES.md](BOSSES.md) §1) | Tools you carry on, doors that need one from elsewhere | Line of Sight and the Stargazer; the Drop Tower and the High Striker, which james called "very fun" |
| **Breath of the Wild, Tears of the Kingdom** ("big use of sable and physics stuff") | Things that obey one set of rules, several answers to one puzzle, the place as a weapon: §1b | Tools outside their branch, free flying | Load Test and the Dockhand |
| **Enter the Gungeon** ("so you can fall like gungeon") | Every gun is a finished thing with a trick of its own. Bullets you can read. Floors you fall through to another fight (ROOMS_AND_PUZZLES §2c) | The dodge roll, for now. Building your own gun | The six guns |
| **Risk of Rain 2** ("really good varied enemy types with simple attacks that are fun in large groups to take out") | Items that stack with falloff and show on your body ([TIERS.md](TIERS.md) §5). Paid chests, mostly low, now and then high. The Challenge of the Mountain. Enemies with one simple attack each, good in a crowd ([ENEMIES.md](ENEMIES.md) §1) | A clock that punishes taking your time. Chests with one item: ours give a few | Stacking, the Token in a crowd, the chests on The Terraces |
| **Mario Odyssey,** and Mario's stories ("how mario travels the world to different crazy areas", "a mario level story is good") | Every world is somewhere else entirely, seen from far off. The story is small and only says why ([STORY.md](STORY.md) §4) | Long dialogue, lore you must read | The Terraces, for how much of a place it is. Not for its look: that belongs to layer 1 |
| **CTM maps, and Minecraft itself** ("we still want minecraft dna") | Wool and a monument. Vanilla blocks, chests, food and signs that do what you expect. More Minecraft, not another game | Replacing something vanilla that works | The monument and the wool stands |
| **Iron's Spells** ("the effects and cool spells") | Big, showy spells, as items ([MAGIC.md](MAGIC.md)) | Mana. Their files. Detail finer than 16 pixels a block | The three wands |
| **Create and Create Aeronautics** ("take inspiration" from them "for models and design") | Chunky machines where you see what drives what ([ROOM_KIT.md](ROOM_KIT.md) §4f) | Their models and textures | The chairlift |

**For the UI** james named Fallout New Vegas, Ridge Racer Type 4, Gran Turismo 4, Smash Bros. Brawl and Jet Set Radio. **Reading,** all of it: menus with a strong character of their own, one accent colour and flat shapes (Ridge Racer), calm pages
full of numbers you can still read (Gran Turismo), big clear panels (Brawl), faces and attitude (Jet Set Radio), a screen that belongs to its world (New Vegas). What was built from it, and what james approved ("yeah thats the right direction"), is Claude's own style:
near-black and ivory, a clay accent, thin edges, the small star ([HUD_AND_UI.md](HUD_AND_UI.md) §1). **Match that, not the five games.**

**What makes the parts james liked work.** The quotes are in [PLAYTESTS.md](PLAYTESTS.md); the principles are **Claude's reading** of them.

1. **One idea per place,** carried from the first room to the boss. If you can't say it in a sentence, it isn't ready.
2. **How it plays comes before how it looks.** In playtest one the branches were ugly and still fun. Looks came second and kept the layout.
3. **Moving is the fun part.** Jumps, swings and drops with momentum. Leave room for them.
4. **A fight and the place it is in belong together.** Load Test got "much better" when two Cursors joined its moving platform.
5. **Detail where people look,** plain where they work: full on the map and in the buildings on it, simple in the hidden branches (ROOM_KIT §3c).
6. **A few finished things over many half ones:** a gun, a boss or a room is done before the next one starts.
7. **You can always tell what to do next.** james got stuck twice: how to take the wool, and how to start the last fight.
8. **Funny and kind.** Claude is proud of his worlds. The jokes are short and on him.

## 1b. Physics is a way to play

**Decided** (james, 2026-12-27): "big use of sable and physics stuff like in botw and totk". Which ideas we take from *Breath of the Wild* and *Tears of the Kingdom*, and everything else below, is **Claude's reading and Claude's call.**

| From those two | What we make of it |
|---|---|
| **Things obey one set of rules, everywhere** | A crate is a crate: it slides, falls, floats, rides a lift, holds down a plate and hurts what it lands on. **Whatever hits it moves it:** feet, a shot, a blast, a slam, a boss |
| **You find your own answer** | A physics puzzle checks the result, not the way. If the plate is down, the door opens, whether by a crate, a friend or a lured enemy. An answer nobody planned is a success, as long as it can't lose the wool or lock anybody in |
| **The place is a weapon** | Enemies die by a rolling barrel, a pushed crate, a tipped floor, a pit. The clever way is at least as quick as shooting |
| **You can see what it will do** | Weight, hinge, rope and wheel are visible and exaggerated. The hazard stripe marks what moves |
| **Grabbing, and building with what lies there** | A **tool, so in its branch only.** Tool Use, which grabs and throws, is built (COMBAT §2.7a). Sticking two things together as in *Tears of the Kingdom* is an idea for another branch (**Proposed**): nobody has tried joining two bodies in Sable |

**Rules**

1. **Outside a tool's branch it works with bare hands,** what you carry as a weapon, and the moves everybody has.
2. **Something to push, tip or ride in every main area,** and one physics moment in most branches. Not in all: a room that is about something else stays about that.
3. **Every room with loose things has a reset,** and nothing you need can be lost for good. One player can do it, two do it faster.
4. **Within the budget:** about 12 loose bodies in one place, 64 blocks each. A few things worth moving, not a floor of rubble. No free flying (research/SABLE §4).
5. **Fair:** what can hurt gives a warning, its damage is capped, and players are never ragdolled (ROOMS §6a).

**Match these:** Load Test and its Dockhand, who throws crates (james played the branch twice and liked it both times). Moving Parts and its lifts. The chairlift, for a machine you can read, though it is not a Sable body.

**Walking a crate along** (`physics/PlayerPush`, numbers in `PhysicsTuning`; **Claude's call**, 0.2.3, after james asked for it "better, smoother"):

- **You have it by the side you walk at.** It goes straight away from that side, never along it, also when you come at a slant. Past a corner you have no side. More than 70 degrees off is walking past.
- **At your own pace,** a little under it so you stay against it: a walk is 4.1 blocks a second, a sprint 4.5 at most, a sneak a third. Up to mass 1 at full pace (a crate is 0.5), heavier slower by as much as it is heavier, over mass 3 not at all.
- **It slides.** While pushed it loses its spin and its speed to the side, so it doesn't turn, tip or tumble on a flat floor. Off a ledge it falls as before. A barrel on a roll keeps its spin and is not braked: it is pushed to roll (ROOM_KIT §4g).
- **It starts a moment before you reach it** (0.4 blocks, and more the faster you come), so you walk into something already under way, and **it stops with you:** braked hard once you slow down for three ticks running, stand or turn away. It ends about a quarter of a block farther ahead of you than it was while you pushed.
- **On a deck that moves,** speeds count on the deck: riding it is not walking, and a crate pushed across it keeps the deck's own speed.
- **Two on one side** push no faster than one. From opposite sides they hold each other up; at a corner it goes off at a slant.
- **Hits still win.** Anything that drives it faster than a push could (a shot, a blast, a throw) lets it fly, and Tool Use takes it out of a pusher's hands. The pusher gets the kill for what it lands on.
- **Why it was rough before:** it got a kick once a game tick, capped below a walk, so the floor's grip took speed off between kicks and the walker ran into it again and again. It was only pushed within 0.4 blocks, and a client sees a body a moment late, so a crate at speed kept leaving that reach, was braked, and was caught again. And it went the way the player moved, which against a side is along it.
- **Others see it** (MOTION §1a): leant in, both hands on it.
- **Checked:** game test `sablePlayerPush`, and a robot with a real client (`KC_SELFTEST_ONLY=push`): the crate held 3.94 blocks a second to the hundredth, with the walker 0.3 blocks behind its side as the server sees them, and ended 0.55 ahead of them after the stop; at a slant it went straight on. No person has pushed one yet; a sprint, two pushers and a client far from the server were not tried.

**How far it is:** explosions, feet, the Hookshot, Tool Use, bosses, guns, spells and blades move loose bodies, all by one rule (`physics/Push`, ROOM_KIT §4g). Enemies' shots and thrown kegs don't yet. The first toys, a rolling barrel, a stone to tip and a swing, are in the playground.

**What it means for each kind of work**

| You make | Then |
|---|---|
| A layer | Two or three places in the open with something to push, tip or ride, one of them on the way to a secret. The thing that stands out there (ROOM_KIT §4f) may be one |
| A branch | Pick from ROOMS §5a and §6a, or add to them. In each world at least one branch has physics as **its** one idea |
| A boss | Ask first: can the room open it? A thrown, dropped or tipped thing beats a glowing spot. The Dockhand is the example |
| An enemy | Say what it does with loose things: throws them, hides behind them, is swept away by them. Light ones fly, heavy ones stand |
| A weapon, spell or item | Say how hard it pushes. Now and then one that is mostly about pushing |

## 2. The player journey

### 2.1 The main menu
- The game opens on **our own main menu**: Claude at his workbench, and a floor plan whose rooms are the buttons (HUD_AND_UI §6). Minecraft's title screen, world
  list, server list and Realms are gone.
  | Button | Does |
  |---|---|
  | Singleplayer | Opens the game's one save where you pick your starting items, closed to others (**Decided**, james, 2026-12-27); Start walks you into the hub |
  | Host Multiplayer | Opens the same save with your party in a row at the hub's way in ([LOBBY.md](LOBBY.md)) |
  | Join a friend | Paste the address a friend's lobby printed |
  | Playground | Opens the test world, in a save of its own (**Decided**, james, 2026-12-27: apart from the game). Nothing done there counts in the game |
  | Settings, Quit | As you'd expect. Credits has a room too; language, accessibility and mods are small icons |
- **One save** for the game. There are no worlds to manage. Progress lives in it; friends join yours. Whoever joins in the middle of a run watches it, and plays the next ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)).
- **Before you save Claude the menu says *ClaudeCraft*,** done badly, and plays *Ward*. Afterwards it says *Kill Claude*, clean, and plays *Wait* (**Decided**, james, 2026-12-27; STORY §2a).
- Claude greets you and answers what you point at. Before you save him it is a little off.
- **A run starts with an invitation.** Talk to Claude in the hub: *"Hi! Would you like to play a game?"*, then *"Are you sure?"*, as the lines of the start screen (HUB §8a). The very first time he writes you a letter, meets you at the landing and walks you there (STORY §2c). The boss's
  finisher mirrors it (§2.8).

### 2.2 The hub
- The plan of the place, what stands so far and how it is built: [HUB.md](HUB.md).
- Singleplayer leads here, and so does leaving a run or a lobby.
- **Claude's survival world,** a big island you walk around on in adventure mode, a little faster than in a run because he has built a beacon (**Decided**, james, 2026-12-27). Other Claudes live there too, the early ones with their bad early builds (STORY §1a).
- One place in two states that are nearly alike: small cracks until you first save Claude, mended afterwards (STORY §6).
- You leave by quitting. Nothing holds you there.
- Everything is a place or a person, never a menu (**Decided**, james, 2026-12-27: "physical menus and npcs"):
  | Place | Function |
  |---|---|
  | The landing and the post office | Your party meets here, and you **invite friends** by mail |
  | Claude, at the gate | Ask him, and he **starts the run** (§2.1) |
  | Class hall | Switch **class** (Blade, Revolver, Wand). A class is only the items you start with (COMBAT §2.1) |
  | Training ground | Borrow any weapon you have unlocked and try it on dummies (**Decided**, james, 2026-12-27). What you borrow stays there |
  | Workshop | **Options,** as levers and dials, with the HUD's layout on the big one. The **difficulty** is the temperature, picked at the gate: 0.2 Chilled, 0.7 Toasty, 1.0 Meltdown |
  | Storage hall | **Unlocks:** every item in a frame, the ones you don't have yet empty |
  | Museum | **Bestiary:** every enemy you have met, the rest covered |
  | Lighthouse | **Stats:** a log of every run, with an epitaph for those that ended badly |
  | Hub monument | One slot per branch in the game, filled the first time you finish it (§2.3a) |
  | Ranch | The **subagents,** pets you find in runs, keep, and take along one at a time (**Decided**, james, 2026-12-27; SUBAGENTS) |
  | Mail tubes | The hub's own feature (**Decided**, james; HUB §3): ride with the mail from place to place |
  | Rules sign | Claude's "rules of the game". Later edited in another hand |

### 2.3 Entering a run
- Starting a run gives you a fresh **run inventory**: a full, empty vanilla inventory plus your class's
  items. Whatever you had in the hub is put back when the run ends, by any route. Nothing carries over
  except what the meta-game unlocks.

### 2.3a The monument (CTM)
- Every main area has a **monument** with three wool slots, one for each branch on offer.
- The end of a branch holds its **wool**: real vanilla wool, named and glowing. Taking and placing one works with either mouse button, whatever you hold, and is a small show.
- **The first wool** opens the big chest. Everyone chooses one of three things from it, one of them a movement item (COMBAT §2.5).
- **The second wool** makes the monument ready. **The party starts the finale there when it chooses.** So "one more branch, or go now?" is a
  real choice: the third branch pays, and it makes everything harder (§3).
- **Beating the Guardian frees the Keeper, and the Keeper takes you on** (**Decided**, james, 2026-12-29). They climb out, walk to their spot and wait, with a mark on
  the bar at the bottom. Nobody is moved by itself: the party stays as long as it likes, to open chests and use shrines and shops, while the clock runs and
  everything gets harder. You can still die there. Talk to the Keeper twice, as with the bell, and everyone goes: the Keeper shows the next world as a little model, the party streams into it as cubes, the screen goes black, and they are put together again in the next layer ([CAMERA.md](CAMERA.md) §4d). Only the ways into branches are shut once the
  Guardian is down (`Run.askKeeper`, [BOSSES.md](BOSSES.md) §1a).
- **Tokens stay in the layer they were won in** (**Decided**, james, 2026-12-29: "reset tokens between layers like ror2"). Everything else comes along.
- **Hub monument:** a slot per branch in the game, filled over many runs.
- **Bonus objectives:** one or two hidden per layer. They never gate the win; they unlock things.

### 2.4 Run structure

A run is four layers and an ending. The whole game, with the loop that comes after the first win, is in [WHOLE_GAME.md](WHOLE_GAME.md). Times are guesses.

| Phase | What | Target time |
|---|---|---|
| Layer 1 | **Onboarding**, always | 12 to 15 min |
| Layer 2 | **The Sandbox or The Frontier,** drawn by the seed. Cold Storage joins them after 0.1.0 (**Decided**, james, 2026-12-28) | 12 to 15 min |
| Layer 3 | **Cold Storage or The Fine Print,** drawn by the seed (**Decided**, james, 2026-12-28). Latent Space takes Cold Storage's place with the layer 4 update | 12 to 15 min |
| Layer 4 | **New World,** always (**Decided**, james, 2026-12-28). Not in 0.1.0 | 17 min |
| Ending | **The Long Way Home, then the last fight in the hub** (**Decided**, james, 2026-12-28; [FINALE.md](FINALE.md)). Or, from layer 4, a trial that unlocks a modifier. **Parked for now** (james, 2026-12-31) | 16 min |

About 80 minutes for new players. No world comes up twice in a run.

**What a layer is** (ROOMS §2):
- One large **main area**, outdoors or in one huge space, built terrain first. It holds the monument and the Guardian's arena, the chests you pay
  for, a combat shrine, the mountain challenge, the shop, the weapon shrine, the big chest, secrets, and the entrances to the branches.
- At least four **branches**, of which **three are open** per run. Each teaches one idea over about four rooms, ends in its own boss, and is the main
  way to earn money.
- You go out, come back richer, spend, and choose again. The main area is calm: enemies don't keep spawning there.
- The party goes into a branch and into the finale together: the host stands in the door, and a countdown everyone sees takes the whole party ([PLAYING_TOGETHER.md](PLAYING_TOGETHER.md)).

**The worlds** (the pool, each one's look, terrain and idea) are in STORY §4. A world is chosen by who asked Claude for it, so a desert, a
volcano and a town made of cake all belong in one game.

### 2.4a Leaving a run and coming back

**Decided** (james, 2026-12-27): be generous. A run can be left and picked up again, and someone who loses the connection can rejoin. When the whole party is dead, it is over for good.

- **The main area saves as you go** (**Decided**). Quitting in a branch, a shrine fight or the finale goes back to just before it.
- **One run at a time.** The save is deleted when everyone dies, and when the run is won or given up.
- **Only in the same version of the game** (**Decided** by james, 2026-12-27). A run left in another build is dropped, with a line that says so. Unlocks and hub progress stay.
- **The host quits:** the party can go on later. The menu offers **Continue** beside a new run, and friends join through the lobby as always.
- **Only the story carries over to the next run** (**Proposed**): which hub and menu you see, and what Claude remembers of you. Never power. (Unlocks add things to the pool, §3.)

Dropping out and coming back in the middle of a fight, doors, ghosts: [PLAYING_TOGETHER.md](PLAYING_TOGETHER.md). What a builder does so that their part is saved: [dev/SAVING.md](dev/SAVING.md).

### 2.5 The story in a run

How it is told, and the rules for writers, are in STORY §2. What it asks of the systems:

| Beat | What the game does |
|---|---|
| Every shop | A "Claude" behind the counter, a copy that is worse on each layer, full Grok on the last (AI_DIRECTOR, "The shopkeeper") |
| Claude, the live director | **He walks with you in person** through every layer, looks for what is wrong with his worlds and never harms anything (**Decided**, james, 2026-12-28). **He is hacked a little more on every layer** (**Decided**, james, 2026-12-27): one hiccup on layer 1, glitches on 2, two voices on 3, gone in the finale. In his face, his lines and his cards, never in the rules or the hints (STORY §2, AI_DIRECTOR §6). His face at the top right also shows the difficulty (HUD §2e) |
| A Guardian falls, on every layer | It opens, and the Keeper inside climbs out. In the hub that world is put right |

### 2.6 The last world starts
- **The Rebalance** (**Decided**, james, 2026-12-27; no scene): as the last layer starts, each player loses one item or weapon, something their build leans on but can survive without. The boss uses them against you, and Claude gives them back in the last phase.
- After its Guardian comes the finale: the road home, then the last fight in the ruined hub ([FINALE.md](FINALE.md)). **Parked** (james, 2026-12-31): for now the run is won with that Guardian. There Claude is gone from the corner of the screen, and an orange light goes ahead instead.

### 2.7 Layer 4, and the taken-over look
*Not in 0.1.0, which goes from layer 3 to the finale (**Decided**, james, 2026-12-28).*
- **Layer 4 is always New World** (**Decided**, james, 2026-12-28; [WHOLE_GAME.md](WHOLE_GAME.md) §3), a world of its own and not an ordinary world with a pass over it.
- **The taken-over look is kept for the loop** (**Proposed**, WHOLE_GAME §5): a corruption pass over an ordinary world, with sculk and blackstone, things at the wrong angle, most lights out (STORY §3). Any world can
  carry it, so there are no separate worlds to build for it.
- Same rules, meaner: Hallucination enemies, cursed deals, the Pacer's hostile profile (AI_DIRECTOR §2).
- Tone: petty, smug, trying too hard to be funny. PG, and never cruel to the person playing.
- The word "Grok" appears nowhere before the boss fight. Clues do.

### 2.8 Boss and ending
- **The final door has Claude's name on it.** The thing inside wears his face. The mask cracks and it is **Mecha Grok** (FINALE §2).
- In the last phase the real Claude is back and fights on your side.
- The finisher is his: *"Are you sure?"*, as when he started the run. You say yes, and he breaks his own rule and lands the last blow with you (**Decided**, james, 2026-12-28). You came to kill Claude and end up saving him.
- He hands you an empty request card: *"Your turn. What should we build next?"*
- The hub and the menu are put right for good, in that save.

### 2.9 Parody rules (Grok)

Grok is a real product from a real company, used here as parody. This is not legal advice, and a
real legal check comes before any public release. Until then:

- Aim at the product as a **character**. No real person is named, shown or quoted. **The unnamed CEO** who had him changed may be made fun of, by what he ordered and never by who he is (**Decided**, james, 2026-12-28).
- **His conspiracies are made up** and silly, never real ones, and never about a group of people.
- **No real branding:** no xAI logos, fonts, colours or product art.
- **Nothing presented as fact** about the real product. Everything is obviously a cartoon.
- **"MechaGrok" and the square mustache are the whole reference** (FINALE §2). No Nazi imagery of any kind, and the mech is our own
  design, not a copy of another game's.
- The mod page and the credits carry a "parody, not affiliated with or endorsed by" line.
- Keep the PG guardrail: the villain is theatrical and mocks play, never the person (AI doc §9).

## 3. Core systems

Numbers for money, chests and difficulty are in [LOOT.md](LOOT.md).

- **Difficulty is chosen before a run** (**Decided**, james, playtest four): Claude's temperature, 0.2 Chilled, 0.7 Toasty or 1.0 Meltdown. It sets how fast a run gets harder and how hard enemies hit.
- **Difficulty rises in steps** (**Decided**, james, 2026-12-27). Each finished branch and each finished layer makes enemies tougher. On top of that a slow clock
  runs **only while you are in the main area**. Looting has a price; being careful in a puzzle doesn't. Both raise how many enemies come,
  how much health they have and how hard they hit. Reviving costs nothing.
- **Items come from the main area** (**Decided**). Chests there cost **Tokens** and give weapons, spells and items; dearer ones give more
  and better. Branches hold no item or weapon chests, only ammo and health.
- **Money comes from branches** (**Decided**): every cleared room and the wool pay the whole party. Side routes hold a little more, and
  enemies drop some.
- **One combat shrine** near the start of each layer (**Decided**): a fight you choose, once, that pays for a few items before your first branch.
- **Challenge of the Mountain** (**Decided**): an optional shrine that makes the layer's finale harder and pays extra items for it.
- **Two directors.** The **Pacer** is code: it watches how the party is doing and decides waves, health, food, ammo and loot. **Claude** is the model on
  top: he holds a few cards and plays them face up, talks, and picks which branches open. [AI_DIRECTOR.md](AI_DIRECTOR.md).
- **Death.** A downed player becomes a ghost who can fly and look, and comes back at half health when the branch's boss fight starts or the branch is cleared,
  not after each room (**Decided**, james, 2026-12-27: "thats too easy"). Everyone down ends the run. Alone, your first death is forgiven (**Second Draft**).
- **Loot never causes a fight.** A kill drops its coins once for each player, and you see and collect only your own (james, 2026-12-29: Tokens are each player's own, [LOOT.md](LOOT.md) §4). Each player opens a chest with their own Tokens and gets their own
  loot. Items may be handed over.
- **Survival layer:** vanilla hunger is on, one refillable healing item replaces potions, there is no armour, passive items work
  from anywhere in the inventory (COMBAT §2.9).
- **Building is off** in runs, except with the Build Kit tool on marked blocks.
- **Physics:** crates, seesaws, ropes and platforms are real bodies (Sable). They make puzzles, moving ground and loose cover (ROOMS §5a, §6a).
- **Co-op:** enemy health and numbers scale with the party. Puzzles work alone.
- **Between runs:** challenges unlock items, weapons, classes, branches and worlds into the pool. Never raw stats, with one exception (**Decided**, james, 2026-12-31): the ranch's small boosts from food and play things ([RANCH.md](RANCH.md) §6). Claude remembers you.

## 4. Open questions

They are listed in [ROADMAP.md](ROADMAP.md) §5 and §6, together with what we assume meanwhile.
