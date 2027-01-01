# What changed for players

One section per version, newest first. The game shows this file as it is: the main menu's **What's new** is built from it ([HUD_AND_UI.md](HUD_AND_UI.md) §6c). Whoever merges
into the shared branch adds the line. What james said about a version is in [PLAYTESTS.md](PLAYTESTS.md).

**How to write a line** (james, 2026-12-28: utilitarian and brief, to save room in the menu and here):

- **One change, one line, about 15 words at most.** No second sentence unless a player needs it to use the thing.
- **Say what is new or different, as a player meets it.** Not how it works, why, or what it looks like. No scene-setting.
- **Name first, in bold,** when the change has one: `- **The Clock Tower:** new building on The Terraces, with a boss.`
- **A fix from a playtest starts with `**(fix)**`** and says what is right now: `- **(fix)** You can sprint when hungry.`
- **Leave out** what only we see (refactors, tests, docs), and what the playground alone has unless a tester should try it: then end the line with *(playground)*.
- **Merge instead of adding.** If the version already has a line on the same thing, change that line. A new world or feature is one line: no list of its branches, bosses or parts.
- **A fix is listed only for something an earlier version had.** Mending what this same version added is not news: at most, correct that thing's line.
- More than about eight lines in a version: group them under bold headings, as 0.2.0 does. Put a new line under the heading that fits, newest first.
- **Version numbers** (james, 2026-12-29): a minor version, 0.2.1, 0.2.2 and on, is fixes and what a playtest asked for, new content included. A version like 0.3.0 is a big
  content update with one subject. Each has its own entry here. There are no `-b` builds any more; the last was 0.2.0-b6, and all of them are in `## 0.2.0`.
- **The format the game reads:** `## <version>` starts a version, with `, <date>` after it once it is out. A line that is all bold is a heading, `- ` a change,
  two spaces more a change under it. Commit ids and links to our docs are dropped; keep them out anyway.

## 0.2.6
- **Expeditions:** pets left at home bring timber back after two runs. Wools no longer pay it.
- **Wild groves:** one in each world, hit its nodes for outfit materials and food.
- **Five new dishes**, one from each world's grove, on a second page at the stove.
- **Outfits:** Fine and Grand now take what the world's grove gives.
- **No starting pet:** earn the Fork from a new quest on The Terraces.
- **Several pets a run:** one from each layer whose last boss you beat.
- **At the ranch,** the first visit now shows sewing, dyes and how pets are earned.
- **(fix)** The ranch house's porch steps reach the meadow, and you can walk them.

## 0.2.5
**Shrines**
- Each world has one shrine spot, with a Shrine of Chance or a Copy Press.
- The Copy Press shows better items on later layers, Legendaries included.
**Combat**
- **(fix)** Common melee weapons swing with simple white slashes, like the vanilla sweep.
- **(fix)** Uncommon melee effects are flat pixel sprites, in the same style.
- **(fix)** Rare melee weapon effects are flat animated pixel art, like the vanilla sweep.
- **(fix)** Legendary melee effects are flat, animated pixel art now.

**Multiplayer**
- **(fix)** Multiplayer: invite friends with a link you copy. Voice chat is out for now.

**Story and talk**
## 0.2.6
- **The opening** starts with Claude’s picture and a conversation on the quay. A practice chest teaches items and Tokens, the gate shows how to free a Keeper, and the first run gives hints as you need them.
- **The chase** gets closer with new arrival and Keeper conversations.
- **Speech boxes** look like the chats beside the builds, and show who is speaking.
- **(fix)** When people talk in turn, no box covers another or vanishes before you have read it.
- **People talking:** watch two or three of them talk. *(playground)*

**The ranch**
- **Ranch:** wools and bosses pay timber and cloth. Errands are gone.
- **Play things:** build trampolines, a sparring stage, a pool and a railway. Your pets get stronger.
- **Garden and kitchen:** branches make your garden grow. Cook a meal and a treat for runs.
- **The sewing room:** outfits in three tiers, plain hats and scarves, and dyes.
- **Ranch life:** everybody sees everybody's pets at home, with far more to do there.
- **Ranch pets:** fixed pets sometimes being thrown into the sky after playing.

**Melee**
- **Swings:** new animations, each kind of weapon moving its own way.
- **Attack sounds** are quieter, magic most of all.
- **Forty melee weapons,** up from sixteen, with daggers, fists and whips, and found far more often.
- **New Legendaries to earn:** Main Branch, Split Brain and God Object.
- **Zero Latency** stops time: dash through enemies, then every cut lands at once.
- **Ban Hammer, Legacy Code, Daisy Chain and Cron Job** are reworked Rares.
- **Git Pull** is now Common, and **Force Quit** Uncommon.
- **Swings and skills** are redrawn in Minecraft pixel art.
- **Playground:** try whatever you hold on a crowd or a boss. *(playground)*

**Guns**
- **Ten new guns** replace older builds, from a toaster to a dice-throwing briefcase. 40 guns drop now.
- **Legendary guns** each have their own look and a big payoff as you keep firing.
- **Eight guns** have new or repainted models and effects.
- **Higher tiers** stand out more; Common guns no longer glow.

**Magic**
- **Magic styles:** wand, staff and tome each cast their own way; a tome floats open.
- **Staffs:** two casts, then a bigger third; their big spells wind up first.
- **Hop Count:** a new wand of bouncing marbles, in place of the Prompt Wand.
- **Ember Wand** is now the Ember Staff.
- **Magic tiers:** Floating Point and Overclock are Legendary, Ember and Stack Overflow Rare, Extended Thinking Common. Damage follows.
- **All three styles** in one button on the magic board. *(playground)*

**Utilities and chests**
- **Ten new utility items** replace grenades, scrolls and spellbooks: fewer, stronger, in four tiers.
- **Supply chests** give two utilities, better deeper into a run, and strong enemies drop them.
- **Stop Button:** everyone has at least one at the start of each layer.
- **Weapon chests come in three rarities:** green, blue Rare and red. Red is likelier later.

**Worlds and bosses**
- **The ending is set aside for now:** a run is won after the third layer.
- **Between layers:** the Keeper shows the next world, and you go into it as cubes.
- **The miniature worlds** in the workshop have weather and moving parts.
- **The Stacker:** its own look, pulled down from up on new drawers in its walls.
- **King of the Castle:** hold out on top, jumping and sneaking, before he leaps up.
- **The Toy Chest:** the marble room has holes and no map. Learn the way first.
- **Jack** catches your crate and throws it back. Catch it and throw again before the clock runs out.
- **Crates:** slippery as ice. Walk into one or shoot it and it glides. Plates catch it.
- **The Lighthouse:** the hoist takes five barrels, and the hatch stays open 2 seconds.

**Playing and watching**
- **Sit out at the gate:** Claude's start menu has Spectate, and Play instead to come back.
- **More than four:** the kit screen shows who plays and who watches, and the host can swap them.

**Fixes**
- **(fix)** Nothing hurts you while you sit on a sled, and the view from behind follows it.
- **(fix)** The Lighthouse: a sled that leaves the ice is put back on it.
- **(fix)** Short Fuse: dynamite is thrown, shows its fuse, and each room says what to do.
- **(fix)** Short Fuse: the ore cart stays on its plate, and empty hands get more sticks.
- **(fix)** Pull Request: its drawers and tray slide back sooner.
- **(fix)** The Stacker's shots now come at your height.
- **(fix)** King of the Castle: his sand reaches you on the towers, at every height.
- **(fix)** Load Test: the last room's lift comes down flush with the floor.
- **(fix)** Few-Shot asks for fewer points: 1,000, 2,200 and 2,000.
- **(fix)** Leaving a run mid Few-Shot round no longer brings run items out.
- **(fix)** A lost run's screen says what killed you, not that your things are safe.
- **(fix)** Friends who rejoin keep what was unlocked for them while they were gone.

## 0.2.4
**Subagents 2.0**
- **Subagents are equipment:** yours flies beside you and turns into its ability on F. Everybody starts with a Fork.
- **Ten kinds:** Fork, Rocket, Storm, Dragon, Black Hole, Delivery, Sawblade, Parry, Sprout and Search. Your old ones became the nearest new kind.
- **Quests:** every other kind has its own quest in a world. Do it again for more skins.
- **The ranch:** a wanted board, a training dummy, and a tailor who sews five world outfits.
- **The Site Map is gone.** Search finds chests and shrines now.

**The hub**
- **The fountain:** the town square's well is now a fountain.
- **A new harbour:** one gatehouse for kits and mail, breakwaters with beacons, a clearer party screen.
- **The Harbour Star:** press one and the harbour answers.
- **The town is rebuilt:** a new workshop, great hall, museum and Keepers' corner, with day and night.
- **The lighthouse** keeps a log of your runs.
- **The workshop's roof rings** are round and smooth, on two new frames, and turn slowly.
- **Claude's bell** hangs on his inbox at the gate.

**The Frontier**
- **The Heist is a Hookshot branch,** with a new puzzle and a rebuilt Mail Hook.
- **Last Call has a Tool Use puzzle,** and The Player Piano uses it.
- **Few-Shot** has a new set and new targets each round.
- **The Express** is harder: the buffer moves every round.

**All worlds**
- **Chests and shrines are new:** puzzle blocks held shut by Claude's star.
- **The Copy Press** replaces the trade-in machine and stands in every world.
- **Each world has its own monument.**
- **Seen from the side, you aim with the mouse,** and The Magic Lantern shows what to do.

**Screens**
- **Windowed by default:** a new install no longer starts in fullscreen.
- **View setting:** its choices now read First person and Third person.
- **Prompts show your own keys** as pictures, and Claude has a new font.
- **HUD Layout:** more parts to move, resize and stack.
- **First-time setup** fits every screen and tests your microphone.

**Fixes**
- **(fix)** Hosting a game shows an invite code again.
- **(fix)** The Claudes in the hub answer when you hold a weapon.
- **(fix)** The Skater and The Snow Globe: the keys work at once and say when to use them.
- **(fix)** The Derby's last heat shows only your own hoops at the gate.
- **(fix)** The Frontier's train and cactus garden stand on the ground.
- **(fix)** Garden Shed sells Memory Leak and Autocomplete one at a time.
- **(fix)** The hub: the museum path, the ranch fence, the windmill's slope and the creek are tidied, and no tree blocks the red bridge. The waterfall bridge is gone.
- **(fix)** The rancher's lesson panel shows only beside him.
- **(fix)** Claude's house: the back console shows your use key, and the library has an enchanting table.

## 0.2.3
**The hub**
- **Days and nights:** 5 minutes each, also before your first win.
- **The red bridge** is rebuilt, straight, with lamps.
- **The lighthouse:** ask the keeper for your stats; big ones stand in his hall.
- **The lighthouse** has a landing on the sea, a path, a bench and rocks.

**Saves and starting**
- **Saves stay with the game:** your profile is in the game's own folder, `killclaude`. A new instance starts fresh. Earlier progress is not carried over.
- **First start:** our own setup asks about Claude's key, screen size, comfort and voice chat. Again under Options > Setup.
- **Claude writes to you** for help when you first reach the hub. The letter on the main menu is gone.
- **A local stops Claude** on your first visit to each world, and in the hub he asks round the Old Town.
- **(fix)** Minecraft's loading screens no longer show at the start, while a world loads or when you join a friend.

**Playing together**
- **Invites are short codes** like ABCD-EFGH, and friends connect to you directly. Everyone needs this version.
- **The party screen is new:** your party stands at the port, and the next empty place holds the invite code.
- **Voice chat:** talk to friends near you. J opens its menu, K mutes you. Needs Simple Voice Chat.
- **The port:** a quay, a jetty and a boardwalk to the post office, where the postmaster invites too.

**Loot**
- **A layer's last boss leaves items:** two or three, and a Heart Container. A weapon only now and then, never two, rarer on later layers.
- **Weapons come from weapon chests and the shop:** two in each weapon chest, one or two chests a layer.
- **The gift shop is your own:** every player finds other things there, one weapon among them.
- **Supply chests in branches** also hold grenades or a scroll, now and then a spellbook.
- **Shrine of Chance:** on some layers in place of a small chest. Each try costs more.
- **The Revolver kit starts with one stack of bullets,** not two.
- **The Lighthouse and the sled rides pay most of their Tokens at the wool.**
- **Chests and shops** show how many of an item you already carry.

**Worlds**
- **The sand turtle:** a hill in The Sandbox gets up on your first wool, the big chest on its back. Ride it to the Challenge of the Mountain.
- **The Stargazer's floor comes apart:** it stamps slabs away and puts out anchors, so swing. Jump its lamp.
- **The Stub:** new enemy in The Toy Chest. Pull it out by its handle with Tool Use before anything hurts it.
- **The Playhouse:** Hecklers under the stage. Drop a shutter while one takes its breath.
- **The Clock Tower's third floor is a fight.** Clock hands that hurt are black and red.
- **Load Test:** a plate is down only while a crate stays on it.
- **The Hourglass:** no fight on the stair.

**Moves, screen and tools**
- **Tool Use has a model and a beam,** and its throws land on the crosshair, from behind too.
- **Pushing crates is smoother,** and has a pose.
- **Fonts:** headings, small print and what Claude says each have a font of their own. Chat is smaller and holds twelve lines.
- **The inventory shows no off hand:** it is the wool's, and a wool can't be taken out.
- **Menus and HUD start smaller** on big screens: size 3 at 1080p.

**Fixes**
- **(fix)** Nothing gets under a lift: crates no longer jam lifts or the scales.
- **(fix)** Line of Sight's boss door stays shut until the fight before it is won.
- **(fix)** The Tutorial's train leaves no row of blocks across the floor.
- **(fix)** Item descriptions say what every number means.
- **(fix)** A crate thrown squarely at a small enemy hurts it.
- **(fix)** Claude has his eyes again on the main menu and in the hub's screens.

## 0.2.2
**Money, chests and rarity**
- **Tokens are tighter:** it takes all three branches and the Shrine of Combat to open every chest of a layer. Chests and shops cost more.
- **Fourteen chests a layer, nine of them small.** Legendaries are rare early and likelier with each layer; the golden chest is where to look.
- **A branch's boss pays a bounty** when it falls, most of what its wool used to pay.
- **The weapon shrine** seldom turns a Rare into a Legendary: 2% on layer 1, 10% on layer 3.
- **Legendary weapons are earned:** only Edge Case, Zero Latency and Stack Overflow drop from the start.

**Items**
- **26 new items,** and enemies can be shocked or frozen solid.
- **Every item has a new worn model,** and effects that grow with its rarity and start at the item.
- **Fast guns set items off less with each hit,** and a bleed takes 5 seconds, not 4.
- **Swapping with a full pack** shows both items side by side and how your stats change.
- **Under the items:** a hit is made bigger first and sets things off after it lands, two items no longer hand a hit back and forth, and a hit a shield stopped sets nothing off. A second, weaker fire no longer loses to the first.

**Worlds**
- **The Cache is gone:** layer 3 is Cold Storage or The Fine Print. Token Limit drops from chests.
- **The kraken's ride and The Collector are kept** for a later world with a sea, in no run *(playground: Worlds, THE DEEP and THE COLLECTOR)*.
- **The Sandbox's sand turtle:** a hill that wakes on the first wool and carries the big chest, in the yacht's place.
- **The Yeti:** a miniboss ends the fight on top of the Lighthouse.
- **The Lighthouse's hoist** waits for its lever, and comes back down by itself.
- **Sleds** are smaller, and wait at the top until you sit on one.
- **Speed strips** on every slide are green arrows. Red marks what hurts.
- **Cold Storage:** The Rink and Thaw are gone; the two sled courses have their doors.

**Screen and camera**
- **Third person:** the game starts in a view from behind, with the crosshair on what you hit. V changes to first person; hold V and scroll for the camera's distance.
- **Passed:** a branch or a layer passed is one line at the top of the screen for two or three seconds, not a title over the Keeper.
- **What to do next:** inside a branch the line under the minimap names the step you are at.
- **Loading:** the portal's light in place of Minecraft's loading screens, also while connecting to a friend.
- **Starting the game:** Mojang, Microsoft Studios and our own studio's logo go by, then our loading bar.
- **Render distance** starts at 18 chunks.

**The hub**
- **Paper plane:** you hang under it by your hands.
- **Tinkerer's shed:** the big dial opens the HUD layout; the last lever resets all options, on a second pull.
- **Old Town's tube station** stands on the bend of the lane, and every house has a letter box.
- **The Claudes' eyes blink and look about.** Just Expressions, the resource pack that does it, comes with the game.

**Fixes**
- **(fix)** A downed boss stays down when you hit it.
- **(fix)** The Lighthouse's door stands open once you are down the slide, with the wool inside.
- **(fix)** The chests beside Cold Storage's way in no longer stand in a house.
- **(fix)** Old Town: a path leads to every door. No rim of earth before Opus 3's and Sonnet 3.5's.
- **(fix)** The mail tubes are orange on both maps, not white.
- **(fix)** Tinkerer's shed: the roof has no gaps, and the crane's chain hangs from its beam.
- **(fix)** Old Man Mythos and Sonnet 5 sit on the ground, not in it.

## 0.2.1
**Weapons and items**
- **Legendary blades have great moves:** new **Singularity** and **Hard Fork**, and bigger RMBs on Zero Latency and Reply All.
- **Six more blades:** Backslash, Brute Force, Cron Job, Ping, Force Quit, Daisy Chain.
- **Seven new wands:** Callback, Bubble Sort, Extended Thinking, Spin Lock, Floating Point, Overclock, Cutting Edge.
- **Four big guns:** Kernel Panic and Beam Search (Rare), Ship It and Uplink (Legendary).
- **Full Stop:** the big hit is the fourth hit in a row. A miss starts the count again.
- **The Hotfix is a drink:** hold right click for a second to heal.
- **Close Reading, Bullet Points, Spell Check:** new Common items. Each makes melee weapons, guns or wands likelier to find, and is the way to another kind than your set's.
- **Shortcut, Turbo Button:** new Common items for movement speed, and for a little of movement and attack speed.
- **Items show when they go off:** missiles, lightning and blast rings are bright and easy to see.
- **Chests keep to your starting set:** about four in five weapons are of its kind.
**Runs**
- **First run:** a local stops Claude at the start of The Terraces and tells you where to go.
- **What to do next** is written under the minimap.
- **Between layers** the party goes up in beams of light and comes down on the other side.
- **A layer's last boss throws out its reward:** your weapon, item and Heart Container burst out of the boss and land around it, glowing, for you to pick up.
- **The weapon gamble:** three tries a layer at the usual price, then 100, 300, 900 Tokens.
- **The gift shop:** each player buys two of its three things.
- **The Heist:** a mail crane on the tender teaches the mail sack before the boss, and sacks have a gold outline.
**The hub**
- **Starting kits:** the three teachers moved to stalls at the landing, where you arrive.
- **The paper plane:** click it on the hub's ledge and fly down wherever you look. *(also in the playground)*
- **Claude's inbox:** the wall by the gate is a live screen of what people ask him, fed by the mail tubes.
- **The first walk** says what is going on and what to do.
- **The hub** is a step faster to walk, and the ring's lever says what it is set to.
**Screens**
- **Chat** is our own now: it matches the HUD and can be moved and sized with the rest.
- **HUD:** one look for every title, party frames, a bare Token counter and moves strip.
- **Inviting friends:** the invite link copies itself when you host, and Join a friend has its own screen that takes it from your clipboard.
- **Maps:** the mail tubes show on the minimap and the map.
**Fixes**
- **(fix)** A party arrives two blocks apart, not inside each other.
- **(fix)** The carousel leaves the flowers around it alone.
- **(fix)** The Hourglass: turrets in the lower glass are no longer shut inside wooden boxes.
- **(fix)** Chests favour your starting weapon even if you never picked one, and rarely repeat a weapon you left behind.
- **(fix)** HUD text fits small windows and large GUI scales.
- **(fix)** Item descriptions name their buttons, and the card has more room.
- **(fix)** The Heist: enemies under the train or on a roof are put back, a bend shows before the crates slide, and nothing pushes you.
- **(fix)** Hats and hair on a skin move with the head.
- **(fix)** Great hall: the cards over locked things no longer overlap, and there is a fifth row of barrels. The milestones are gone.
- **(fix)** The Clock Tower: bells you may ring next glow green, and the floor says why it starts over.
- **(fix)** Coins are your own: you see and collect only yours, and a friend's pickup no longer pays you.
- **(fix)** A chest a friend opens stays shut for you.
- **(fix)** Weapon shrine cards show the price from further off, and what the next gamble costs.
- **(fix)** The Frontier's games: their hosts start them, hoops mark the Derby's line, and a showdown follows heat 3.
- **(fix)** Claude in the hub no longer jumps a few blocks before he walks off.
- **(fix)** Old Man Mythos and the Sonnet at the campfire sit on the ground, not in it.
- **(fix)** Every rope and chain ends in a bracket you can see.
- **(fix)** The hub map no longer has a gray strip where sea should be.
- **(fix)** The tinkerer's shed: the pipe is off the dial, and no door stands in the yard.
- **(fix)** A Heart Container from the boss is used at once, so a full pack can't leave it behind.
- **(fix)** Few Shot: the weapon in your hand is no longer lost when the Pea Shooter is lent with a full pack.

## 0.2.0

**Worlds**
- **The Fine Print:** new layer 3 world, a pop-up storybook.
- **The Frontier:** new western world. A run's second layer is now The Sandbox or The Frontier.
- **Cold Storage is rebuilt:** a harbor town under a mountain, with three new sled branches. The Rink and Thaw are out for now.
- **The Cache:** a submarine elevator to a lost city, an iron whale, and torpedo tubes to ride.
- **Second buildings:** The Clock Tower and The Playhouse on The Terraces, The Buried Pyramid in The Sandbox, each with a boss.
- **Sand yacht** in The Sandbox: faster, and at full sail it digs up loot crates.
- The hub's mail tubes have stations with a map.
- Every world has its own sky, weather, songs and loading bar.
- **Weather:** each world has its own, drawn by the mod Particle Rain. Snow in Cold Storage, dust storms in the deserts.
- **The hub has day and night:** 7 minutes of day, 3 of night, and the lighthouse shines.
- **The hub is rebuilt:** the storage is the great hall, with a ledger at the storekeeper. The starting kits have a pavilion, the worktables a workshop, each Keeper a bay. The monument and the trophy house are gone.
- **The museum:** a gallery upstairs for every boss you have beaten, and the whole bestiary on the curator's screen.
- **Practice range:** its Claude hands out weapons, items and kits to try in the hub.
- **PvP arena:** a ring behind the range to fight friends in, kits only, with a scoreboard.
- **Lost Subagents** walk with you once helped, and each world's has a task of its own.
- **At the ranch:** sneak and click a Subagent to pet it. An errand board sends them all one way.
- **Ziplines are rebuilt:** you hang under a trolley, speed up downhill, and sneak lets go.
- **Toy Boat:** the hold's barrels are powder kegs.
- **Twelve newer Minecraft songs.** The playtest pack brings them.
- New models for all chests, the mystery box and the shrines.

**Runs**
- **Puzzle hints:** stuck in a puzzle branch? Say so in chat, or type *hint*. Claude answers, plainer each time.
- **Achievements:** one for each locked item and weapon. The list is in the pause menu.
- **Modifiers:** rules for a whole run, set by the host at the gate. First one, **Greed:** a bought chest opens only for whoever pays first.
- **Boss intros:** every boss has a short film. Jump skips it once everybody has pressed it.
- **Bosses** fire bullet patterns between their attacks from the second layer on. The Tutorial's lights go first in every round.
- **The Keeper takes you on:** after a layer's boss, talk to the freed Keeper to go to the next layer.
- Tokens stay behind when you go on to the next layer.
- Wool is carried in the off hand, and nothing else goes there.
- You can walk back out of a branch through its door and start another.
- A rolling barrel knocks you off your feet.
- **Tokens:** every branch pays the same, 200 on layer 1. Later layers pay and charge more. Food costs about as much as a small chest.
- New character animations.

**Weapons**
- Guns: **Rubber Duck Launcher**, **Pop-Up Blocker**, **404**.
- Blades: **Git Pull**, **Ban Hammer**, **Zero Latency**.
- Thrown: **Cherry Picks**, **Throw Exception**, **Zip Bomb**.
- **Weapon damage:** guns and wands hit much harder. Rarer weapons hit harder than common ones.
- **Versions:** each adds 25% damage, and later enemies have more health. Update old weapons at the shrine.
- Wands: **Prompt Wand**, **Heavy Load**, **Dark Mode**, **Stack Overflow**. Scrolls: **Undo**, **Firewall**, **Meteor Shower**.

**Screens**
- **Starting options:** fullscreen, field of view 75, clear chat background. Chat opens with Enter or slash, not T. Sprint is Shift, sneak is Ctrl.
- **New main menu:** Claude's workshop. Continue says which layer your run is in.
- **What's new:** this list, behind the page icon on the main menu.
- The pause menu is a floor plan.
- **The rancher's book:** click him to pick, dress, paint and name any Subagent you own.
- **HUD layout:** move and size each part of the HUD, from Options.
- **Claude's offers** also stand in the HUD: Y for yes, N for no.
- **New screens** for being down, for watching, and for the end of a run.
- Item notifications are small tiles in the upper left.

**Fixes**
- **(fix)** Luck brings more chests from the second layer on, as its items say.
- **(fix)** The Terraces always opens its tower or its house.
- **(fix)** The Tutorial's fight has a song with a beat.
- **(fix)** An achievement sounds short and soft.
- **(fix)** It never rains on The Terraces.
- **(fix)** Cold Storage: the snowstorm and the lighthouse beam stay where they are when you look round.
- **(fix)** You can sprint however hungry you are.
- **(fix)** Main menu: the little players stand clear of the trees, and tooltips no longer cover Claude's speech.
- **(fix)** The Terraces: the paths to The Firework Shed, the greenhouse and the garden station are clear.
- **(fix)** Taking a branch's wool ends every fight still open in it.
- **(fix)** A fight that keeps a way out shut says so and marks its enemies.
- **(fix)** Everything you click works with a blade or a spell in hand.
- **(fix)** Shots hit the train boss's buckle, the Gardener's bloom and the Siphon's hose.
- **(fix)** Lifts and moving platforms no longer lag or bang when a room is played again.
- **(fix)** The shoulder view (V) aims right at moving things.
- **(fix)** Enemy shots and beams stop at crates and other moving things.

## 0.1.0, 2026-12-28

The first version with a whole run: The Terraces, The Sandbox, then Cold Storage or The Cache, the drive home and the last fight.
