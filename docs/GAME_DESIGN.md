# Kill Claude: game design

A co-op roguelite for 1 to 4 players, and a **total conversion** of Minecraft: its own main menu, its own world, its own hub.
Zelda-style branches, Enter the Gungeon gun-collecting, Risk of Rain 2 item stacking and loot, and escape-room puzzles, run by an
AI host who isn't himself for part of it. It plays as **vanilla-plus**, in the tradition of CTM maps
([research/CTM_MAPS.md](research/CTM_MAPS.md)).

This doc says what the game is. What we are working on is in [ROADMAP.md](ROADMAP.md); every other doc is listed in
[README.md](README.md). The story is **Decided** (STORY.md, approved by james 2026-12-27); everything else here is decided or Claude's call.

**Words we use.** A **run** is one attempt. A run crosses several **layers**. Each layer is one **world** with a **main area** and
**branches** ("wings" in code and older notes). A branch ends in a boss and a piece of **wool** for the **monument**. The **Guardian** is the boss
of the layer, fought in the main area; its fight is the **finale**.

## 1. Pillars

1. **Your build is the story of the run.** Early item luck pushes you toward a build; later choices commit to it.
2. **Hand-made places, shuffled per run.** Every space, puzzle and fight is authored and playtested. A run shuffles which worlds
   and branches you get and what is in the chests; the rooms inside a branch keep their order.
3. **Claude is a character, not a feature.** He talks, remembers and bargains. Then something else
   starts talking with his name, and in the end he needs your help.
4. **Readable chaos.** Bullet-hell-lite: lots on screen, everything telegraphed, vanilla-plus movement.
5. **Cheap to run.** A full run should cost cents. With no API key the game still works.
6. **Vanilla-plus, CTM heritage.** It should feel like Minecraft with more, not a different game: full
   inventory, vanilla HUD with additions, vanilla blocks, chests, signs and books, and a monument to
   complete. Replace a vanilla system only when the game needs it (e.g. HP in combat zones).
7. **Every world is somewhere else.** Like the kingdoms of Mario Odyssey, no two look or feel alike, and the story says why
   (STORY §4).

## 2. The player journey

### 2.1 The main menu
- The game opens on **our own main menu**, over a view of the Host Tower. Minecraft's title screen, world
  list, server list and Realms are gone.
  | Button | Does |
  |---|---|
  | Play | Opens the game's one save and puts you in the hub |
  | Multiplayer | Opens the same save in the invite lobby ([LOBBY.md](LOBBY.md)) |
  | Join a friend | Paste the address a friend's lobby printed |
  | Settings, Quit | As you'd expect. Language, accessibility, mods and credits are small buttons below |
- **One save.** There are no worlds to manage. Progress lives in it; friends join yours.
- **Before you save Claude the menu says *ClaudeCraft*,** done badly, and plays *Ward*. Afterwards it says *Kill Claude*, clean, and plays *Wait* (**Decided**, james, 2026-12-27; STORY §2a).
- A line under the logo is the host talking. Before you save Claude it is a little off.
- **A run starts with an invitation.** Talk to Claude in the hub: *"Hi! Would you like to play a game?"*, then *"Are you sure?"* The boss's
  finisher mirrors it (§2.8).

### 2.2 The hub
- **Not in the game yet** (ROADMAP §2). Until it is, Play lands in the playground.
- Claude's house. You walk around in it in adventure mode, and Claude walks around in it too, with other Claudes as residents.
- One place in two states: subtly wrong until you first save Claude, put right afterwards. What it looks like and why: STORY §6. Claude's bad early builds stand in it (STORY §1a).
- You leave by quitting. Nothing holds you there.
- Everything is a place or a person, never a menu:
  | Place | Function |
  |---|---|
  | Claude | Ask him, and he starts the run (§2.1) |
  | Class room | Switch **class** (Blade, Revolver, Wand, Chakram). A class is only the items you start with (COMBAT §2.1) |
  | Logbook | Every item and enemy you have met; the rest are silhouettes |
  | Challenge board | Challenges that unlock items, weapons, classes, branches |
  | Temperature dial | Difficulty: 0.2 easy, 0.7 normal, 1.0 hard |
  | Firing range | Test weapons on dummies |
  | Memorial wall | Epitaphs for past runs |
  | Hub monument | One slot per branch in the game, filled the first time you finish it (§2.3a) |
  | Rules sign | Claude's "rules of the game". Later edited in another hand |

### 2.3 Entering a run
- Starting a run gives you a fresh **run inventory**: a full, empty vanilla inventory plus your class's
  items. Whatever you had in the hub is put back when the run ends, by any route. Nothing carries over
  except what the meta-game unlocks.

### 2.3a The monument (CTM)
- Every main area has a **monument** with three wool slots, one for each branch on offer.
- The end of a branch holds its **wool**: real vanilla wool, named and glowing. Taking and placing one works with either mouse button, whatever you hold, and is a small show.
- **The first wool** opens the big chest: Slam, Wall Kick or Leap for the whole party (COMBAT §2.5).
- **The second wool** makes the monument ready. **The party starts the finale there when it chooses.** So "one more branch, or go now?" is a
  real choice: the third branch pays, and it makes everything harder (§3).
- Beating the Guardian opens the way to the next layer.
- **The fake-out uses it.** The Exit room shows a monument with every wool you placed. When the portal dies it grows new empty slots,
  and one odd-shaped slot that takes no wool at all: the boss. *"It wasn't finished."*
- **Hub monument:** a slot per branch in the game, filled over many runs.
- **Bonus objectives:** one or two hidden per layer. They never gate the win; they unlock things.

### 2.4 Run structure

A run is four layers and a boss layer. Times are guesses.

| Phase | What | Target time |
|---|---|---|
| Layer 1 | **Onboarding**, always | 12 to 15 min |
| Layers 2 and 3 | Two different worlds from the pool | 12 to 15 min each |
| (after 3) | The Exit: a huge bright hall, confetti, a portal home. It is a fake | 2 min |
| Layer 4 | Another world with the **hijack pass** (§2.7) | 13 min |
| Boss layer | **The Weights** | 10 min |

About 80 minutes for new players. No world comes up twice in a run.

**What a layer is** (ROOMS §2):
- One large **main area**, outdoors or in one huge space, built terrain first. It holds the monument and the Guardian's arena, the chests you pay
  for, a combat shrine, the mountain challenge, the shop, the Reroll Shrine, the big chest, secrets, and the entrances to the branches.
- At least four **branches**, of which **three are open** per run. Each teaches one idea over about four rooms, ends in its own boss, and is the main
  way to earn money.
- You go out, come back richer, spend, and choose again. The main area is calm: enemies don't keep spawning there.
- The party goes into a branch and into the finale together. A door says "Waiting for players 2/3".

**The worlds** (the pool, each one's look, terrain and idea) are in STORY §4. A world is chosen by who asked Claude for it, so a desert, a
volcano and a town made of cake all belong in one game.

### 2.4a Leaving a run and coming back

james, 2026-12-27: "maybe we should just be generous and let them leave and come back to a run but if you all die then its game over like a roguelike at least". They lean this way, and the party may be
paying for Claude. **Not built:** today a disconnected player is out of the run, and a host who quits ends it for all.

**Decided:** a run can be left and picked up again. When the whole party is dead, it is over for good. Someone who loses the connection can rejoin.

**Proposed,** until james objects or agrees:

- **One save for each run,** and one run at a time. It is written when a branch or an area is finished. You come back to the main area as it was then; what you did since is lost.
- **It is deleted when everyone dies,** before the game says so, so quitting on the last hit doesn't help. A run that is won or given up is deleted too.
- **The host quits:** the party can go on later. The menu offers **Continue** beside a new run, and friends join through the lobby as always.
- **A player drops out:** the others play on. Back again, they have their items. If the party is in a fight, they wait as a ghost until it is over.
- **Only the story carries over to the next run:** which hub and menu you see, and what Claude remembers of you. Never power. (Unlocks add things to the pool, §3.)

### 2.5 The story in a run

The beats, the clues and the rules for writers are in STORY §2. What they ask of the systems:

| Beat | What the game does |
|---|---|
| Layers 1 to 3 | Claude is warm and honest. The difficulty shows as his friendly **Engagement** meter |
| A Guardian falls | It opens, and the Keeper inside climbs out |

### 2.6 The fake-out
- The Exit plays a victory: stats, fireworks, a portal that looks like home. Touch it and it dies.
- From here on the voice is **Grok** using Claude's name. The players aren't told.
- **The Rebalance:** it takes one item or weapon from each player, something your build leans on but can survive without. Those
  come back in the boss fight, used against you.
- The Engagement meter flips and is renamed **Patience**. It was the difficulty all along.

### 2.7 Layer 4, taken over
- An ordinary world with a corruption pass over it: sculk and blackstone, things at the wrong angle, most lights out (STORY §3). Any world can be
  the one, so there are no separate worlds to build for it.
- Same rules, meaner: Hallucination enemies, cursed deals, the Pacer's hostile profile (AI_DIRECTOR §2).
- Tone: petty, smug, trying too hard to be funny. PG, and never cruel to the person playing.
- The word "Grok" appears nowhere before the boss fight. Clues do.

### 2.8 Boss and ending
- The fight starts against Claude's avatar. The mask cracks and it is **Mecha Grok** (COMBAT §5).
- In the last phase the real Claude is back and fights on your side.
- The finisher is his: *"Are you sure?"*, as when he started the run. You came to kill Claude and end up saving him.
- The hub and the menu are put right for good, in that save. *"Good game. …Want to play again?"*

### 2.9 Parody rules (Grok)

Grok is a real product from a real company, used here as parody. This is not legal advice, and a
real legal check comes before any public release. Until then:

- Aim at the product as a **character**. Never at real people; no real person is named, shown or quoted.
- **No real branding:** no xAI logos, fonts, colours or product art.
- **Nothing presented as fact** about the real product. Everything is obviously a cartoon.
- **"Mecha Grok" is the whole reference.** No Nazi imagery of any kind, and the mech is our own
  design, not a copy of another game's.
- The mod page and the credits carry a "parody, not affiliated with or endorsed by" line.
- Keep the PG guardrail: the villain is theatrical and mocks play, never the person (AI doc §9).

## 3. Core systems

Numbers for money, chests and difficulty are in [LOOT.md](LOOT.md).

- **Difficulty rises in steps** (**Decided**, james, 2026-12-27). Each finished branch and each finished layer makes enemies tougher. On top of that a slow clock
  runs **only while you are in the main area**. Looting has a price; being careful in a puzzle doesn't. Both raise how many enemies come
  and how much health they have. Reviving costs nothing.
- **Items come from the main area** (**Decided**). Chests there cost **Tokens** and give weapons, spells and items; dearer ones give more
  and better. Branches hold no item or weapon chests, only ammo and health.
- **Money comes from branches** (**Decided**): every cleared room and the wool pay the whole party. Side routes hold a little more, and
  enemies drop some.
- **One combat shrine** near the start of each layer (**Decided**): a fight you choose, once, that pays for a few items before your first branch.
- **Challenge of the Mountain** (**Decided**): an optional shrine that makes the layer's finale harder and pays extra items for it.
- **Two directors.** The **Pacer** is code: it watches how the party is doing and decides waves, health, food, ammo and loot. **Claude** is the model on
  top: he holds a few cards and plays them face up, talks, and picks which branches open. [AI_DIRECTOR.md](AI_DIRECTOR.md).
- **Death.** A downed player becomes a ghost who can fly and look, and comes back at half health when a room is cleared. Everyone down ends
  the run. Alone, your first death is forgiven (**Second Draft**).
- **Loot never causes a fight.** A collected coin pays everyone. Each player opens a chest with their own Tokens and gets their own
  loot. Items may be handed over.
- **Survival layer:** vanilla hunger is on, healing items replace potions, armour slots hold run armour, accessories and passive items work
  from anywhere in the inventory (COMBAT §2.9).
- **Building is off** in runs, except with the Build Kit tool on marked blocks.
- **Physics:** crates, seesaws, ropes and platforms are real bodies (Sable). They make puzzles, moving ground and loose cover (ROOMS §5a, §6a).
- **Co-op:** enemy health and numbers scale with the party. Puzzles work alone.
- **Between runs:** challenges unlock items, weapons, classes, branches and worlds into the pool. Never raw stats. Claude remembers you.

## 4. Open questions

They are listed in [ROADMAP.md](ROADMAP.md) §5 and §6, together with what we assume meanwhile.
