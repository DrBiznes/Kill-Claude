# What changed for players

One section per version, newest first. The game shows this file as it is: the main menu's **What's new** is built from it ([HUD_AND_UI.md](HUD_AND_UI.md) §6c). Whoever merges
into the shared branch adds the line. What james said about a version is in [PLAYTESTS.md](PLAYTESTS.md).

**How to write a line** (james, 2026-12-28: utilitarian and brief, to save room in the menu and here):

- **One change, one line, about 15 words at most.** No second sentence unless a player needs it to use the thing.
- **Say what is new or different, as a player meets it.** Not how it works, why, or what it looks like. No scene-setting.
- **Name first, in bold,** when the change has one: `- **The Clock Tower:** new building on The Terraces, with a boss.`
- **A fix from a playtest starts with `**(fix)**`** and says what is right now: `- **(fix)** You can sprint when hungry.`
- **Leave out** what only we see (refactors, tests, docs), and what the playground alone has unless a tester should try it: then end the line with *(playground)*.
- **Merge instead of adding.** If the version already has a line on the same thing, change that line.
- More than about eight lines in a version: group them under bold headings (`**Worlds**`, `**Bosses**`, `**Weapons**`, `**Screens**`, `**Fixes**`).
- **The format the game reads:** `## <version>, <date>` starts a version, and `## After <version>, being made` the one in work. A line that is all bold is a heading, `- ` a change,
  two spaces more a change under it. Commit ids and links to our docs are dropped; keep them out anyway.

## After 0.2.0-b4, being made

- **What's new:** this list, behind the page icon on the main menu.
- **The Frontier's town:** houses behind Main Street's fronts, hitching posts, six secrets, a trestle *(playground)*.
- **The Frontier's hidden branches have bosses:** The Player Piano, The Stamp Mill and The Mail Hook *(playground)*.
- **Boss music:** the song starts when the boss appears in its intro, and is loudest on its name.
- **The Frontier and The Fine Print:** songs and background sound of their own.
- **Five newer Minecraft songs** in those two worlds. The playtest pack brings them.
- **Starting options:** fullscreen, field of view 75, clear chat background. Chat opens with Enter or slash, not T.

## 0.2.0-b4, 2026-12-28

- **The Frontier:** a western world, from the stage stop to its last boss, The Express. You ride a horse. No run goes there yet *(playground)*.
  - Branches: The Derby (a race), Few-Shot (a shooting gallery), and Last Call, Short Fuse and The Heist.
- The licenses are inside the mod file.
- **(fix)** Claude no longer talks about a lake in worlds without one.
- **(fix)** A boss's intro is skipped once everybody has pressed jump. The screen counts who has.
- **(fix)** The camera move from picking a class into the hub can't be skipped.

## 0.2.0-b3, 2026-12-28

- **The Fine Print:** new layer 3 world, a pop-up storybook. Branches: The Paper Dragon, The Magic Lantern, The Page Turner. Last boss: The Ghostwriter.
- **Dog-Ears:** its locals. Their shop, The Footnote, sells **Regularization:** more damage for each different item you carry.
- **Outliner:** new enemy there. It draws a line around you, and what is inside pops up.
- The Fine Print has a miniature on the way to the hub's gate.

## 0.2.0, 2026-12-28

**New in the second build, 0.2.0-b2**
- **Achievements:** one for each locked item and weapon, with a toast. The whole list is in the pause menu. Minecraft's own are gone.
- **Modifiers:** rules for a whole run, switched on by the host at the gate. First one, **Greed:** a bought chest opens only for whoever pays first.
- **Boss intros:** every boss has a short film, about four seconds. Jump skips it, and nothing hurts you meanwhile.
- Sandstorms come over The Sandbox.

**Worlds**
- **The Clock Tower:** second building for The Terraces' tower spot, with a boss, The Grandfather. A run has it or the Drop Tower.
- **The Playhouse** (The Terraces, boss: The Prompter) and **The Buried Pyramid** (The Sandbox, boss: The Sphinx): two more second buildings.
- **Cold Storage is rebuilt:** a snowed-in harbor town under a mountain with a lighthouse.
  - **The Lighthouse:** new branch. Catch barrels to start the hoist, then sled 600 blocks down.
  - **Slippery Slope** and **Gradient Descent:** two new sled branches. The Rink and Thaw are out for now.
  - The sled on a rope is gone.
- **The Cache:** the elevator is a submarine that goes down to a lost city, and an iron whale lies on the west sand. Each holds a loot chest.
  - Its branches look like the inside of the Nautilus.
  - **Torpedo tubes:** walk into the back of one to ride across the cavern. Sneak to jump off.
- **Sand yacht** behind The Sandbox's castle: faster, and at full sail it digs loot crates out of the dunes.
- The hub's mail tubes have stations with a map to pick where you go.
- Every world has its own sky, horizon and weather, and a named loading bar.
- New models for all chests, the mystery box and the shrines.
- Ropes and chains hang and swing.

**Moving**
- **(fix)** You can sprint however hungry you are.
- New character animations: walking, swimming, stairs, reaching for levers.

**Tokens**
- **(fix)** Food costs about as much as a small chest.
- Every branch pays the same, fights or puzzles: 200 Tokens on layer 1. The wool pays what its rooms didn't.
- Enemies a boss calls for help pay almost nothing.
- Later layers pay more and charge more. Tokens carried over buy a little less.

**Weapons**
- Guns: **Rubber Duck Launcher**, **Pop-Up Blocker**, **404**.
- Blades: **Git Pull** (hooks an enemy to you), **Ban Hammer** (knocks them into walls), **Zero Latency** (sheathed and drawn).
- Thrown: **Cherry Picks** (right click calls them back), **Throw Exception** (a javelin), **Zip Bomb** (pulls enemies in).
- Wands: **Heavy Load**, **Dark Mode**. Scrolls: **Undo**, **Firewall**, **Meteor Shower**.

**Screens**
- **New main menu:** Claude's workshop. It changes after the first win. Continue says which layer your run is in.
- "Multiplayer" is now "Host Multiplayer".
- The pause menu is a floor plan.
- Item notifications are small tiles in the upper left. 16 more items show one.

**Fixes**
- **(fix)** The Terraces: the paths to The Firework Shed, the greenhouse and the garden station are clear.
- **(fix)** Taking a branch's wool ends every fight still open in it.
- **(fix)** A fight that keeps a way out shut says so, counts its enemies and marks them.
- **(fix)** Placing a wool has its own victory music.
- **(fix)** Everything you click works with a blade or a spell in hand.
- **(fix)** Shots hit the train boss's buckle, the Gardener's bloom and the Siphon's hose.
- **(fix)** Lifts and moving platforms no longer lag or bang when a room is played again.
- **(fix)** The shoulder view (V) aims right at moving things.
- **(fix)** Enemy shots and beams stop at crates and other moving things.
- **(fix)** The chairlift's leg rest is attached to its seat.

**Playground**
- Menu on Q, Minecraft's inventory on E with tabs for our things, a slide with a loose sled, a page of ropes, six songs.

## 0.1.0, 2026-12-28

The first version with a whole run: The Terraces, The Sandbox, then Cold Storage or The Cache, the drive home and the last fight.
