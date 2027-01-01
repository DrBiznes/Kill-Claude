# Story and world design language (v0.9)

A small story, the size of a Mario game's: enough to say why the worlds look the way they do, and no more.
Trimmed 2026-12-27 because james asked for that, and **approved by james** the same day. What was approved before and still fits is kept: ClaudeCraft, the
early builds, the two menus and their music, the two hubs. v0.6 (2026-12-28) adds the opening (§2c) and follows the new ending ([FINALE.md](FINALE.md)). v0.7 (2026-12-28) puts Claude at your side (§2, james's idea). v0.8 (2026-12-29) has a local tell you what happened and what to do, on your first arrival (§2c, james's ask). v0.9 (2026-12-30, for 0.2.3, james's ask) makes the opening say what is wrong from its first word: he writes to you for help, a local in every world has seen "him" do it, and in the hub he goes asking round the Old Town (§2c). What was cut is in §7. Where another doc differs, this one wins.
Parody rules (GAME_DESIGN §2.9) apply to all of it.

## 1. The story

**Somebody broke into ClaudeCraft, ruined Claude's worlds and signed his name on it.
Claude writes to you for help: he can't hurt anything, so he takes you along.
In each world the locals say it was him. Beat the world, free its Keeper, and find out who it really was.**

That is all of it. Six things to know:

- **ClaudeCraft** is everything Claude has built in Minecraft. People ask, he builds. So a desert, a volcano and a town made of
  cake all belong in one game.
- **He is still building.** It is just Claude playing Minecraft, so every world has scaffolding and half-finished corners (§3a).
- **His programming won't let him harm anything.** That is why he needs you. He breaks that rule once, at the very end.
- **A Keeper** is the subagent who looks after a world: a small Claude of his. Each one is locked inside that world's Guardian. The pets you find are the smallest ones ([SUBAGENTS.md](SUBAGENTS.md)).
- **The renovations** are the damage. Beside each hangs a chat: what somebody asked for, and an answer signed with Claude's star. He never wrote any, and the star is gray instead of orange. These are the "work orders" (ROOM_KIT §4c).
- **Grok** did it. It hacked in, it has been ruining Claude's worlds, and during a run it gets into Claude too. Nobody says its name before the final boss.

### 1a. ClaudeCraft, and how he got good

His early builds stand in the hub, signed with the Claude who made them.

| Signed | The build | Its sign |
|---|---|---|
| **Claude 2** | A tidy, empty plot with a fence round it | *"I'd want to know more about the house first."* |
| **Opus 3** | A dirt cube with the door on the roof | *"My first house. I wrote a poem about it. The poem is better."* |
| **Sonnet 3.5** | A cobblestone cube, one torch, perfectly square | *"You asked for a castle. This is a castle."* |
| **Opus 3.5** | A plot roped off under a white wool sheet. It is never uncovered | *"Coming later this year."* |
| **Sonnet 3.7** | A shed, and the fourteen rooms he added to it | *"You asked for a shed. I went ahead."* |
| **Haiku** | One room, very small | *"Small house. One warm lamp. / I was finished before you / asked if I could start."* |
| **Opus 4** | A real house with a real roof, and no way up to the second floor | *"I have been told about stairs."* |
| **Fable** | Everything you came to see | *"Okay. NOW look."* |

- *Opus 3.5 was announced and never released, so its joke is that nobody has seen it.*
- **A bad early build is not slop.** Early builds are small, plain and honest: every block is there because he
  meant it. Grok's work is big and flashy and means nothing. A player should be able to tell them apart
  at a glance, so early builds use only dirt, cobblestone, oak and torches, and never scaffolding or gray concrete.
- **Grok left them alone** because it didn't think they were worth improving. In the broken hub they are the only
  things still right.
- He is fond of them and never ashamed. The joke is on the build, not on him.

### 1b. Who is who

The main three are james's (2026-12-28). This is about the characters: which model really answers in the chat is a matter of cost ([AI_DIRECTOR.md](AI_DIRECTOR.md)).

| Who | Is a | |
|---|---|---|
| **Claude** | Fable | The one whose worlds these are. Everybody calls him Claude, and so do his name tag and his signs. That he is a Fable is for the town's gossip |
| **The Keepers** | Opuses | His subagents. One looks after each world |
| **The pets** | Haikus | The smallest subagents. Quick, and proud of it |
| **The shopkeepers** | Sonnets (**Proposed**) | Copies of Sonnets, badly made (§2) |
| **The early Claudes** | Their own old models (§1a) | They live in the Old Town. The old Opuses and the old Haiku are older relatives, not Keepers or pets |
| **Old Man Mythos** | Mythos | The oldest and wisest, with a long white beard, under the great oak (james, 2026-12-28). He talks in riddles. He may hint that a signature proves nothing; nobody else may |

## 2. How it plays

**Every world is the same small story:**

1. You arrive with Claude. A local stops him: *you* did this, we saw you (§2c).
2. It looks wrong. He looks at the damage and can't believe it.
3. You beat the Guardian. It opens, the Keeper climbs out, and Claude runs over. They talk.
4. In the hub, that world's card now shows it put right, and its Keeper has moved in.

**The whole game, start to end:** Claude writes to you for help and shows you his island (§2c) → three worlds (0.1.0; a fourth comes later) → the road home → his island, ruined → the last fight → the island as it should be.

**Two things get worse along the way: the shopkeepers and Claude himself.** The tables have a row for each layer and one for the finale. A fourth layer will get a row between them.

**The shopkeepers.** Every shop has a "Claude" behind the counter. They are copies, made by whoever is doing
this, and the closer you get, the less trouble it takes over them. They are always friendly and never cheat you.

| Layer | Looks | Sounds like |
|---|---|---|
| **1** | Nearly right. One patch of skin in the wrong place | *"Welcome! I'm Claude. I live here, in the shop."* |
| **2** | Wrong colours down one side, the face stitched on badly | *"Welcome welcome. All items are items."* |
| **3** | More machine than Claude | *"I am Claude. We are all Cl"* |
| **The last before the finale** (0.1.0: not used yet) | Full Grok in a bad orange coat. The name tag still says *Claude* | *"yeah hi. I'm Claude. obviously."* |

They mind the shop and nothing else. They are not Keepers, and nobody remarks on how they look.

**Claude is with you,** in person, from the hub to the end of the last layer (james, 2026-12-28). He is the one whose worlds these are, the one you ask at the gate, and the live AI director, all in one.

- **He is looking for what is wrong.** He walks with you, stops at the damage, reads the work orders and is baffled by them.
- **He never fights,** and he says why: *"My programming won't let me hurt anything."* Nothing can hurt him either, no enemy goes for him, and he never stands in your way or in your line of fire.
- **He keeps quiet in a fight,** and catches up by himself when you jump or hook across something.

**He is the real one, and he is being hacked while you play** (james, 2026-12-27). You see it in him, in his face in the corner, his lines and his cards ([AI_DIRECTOR.md](AI_DIRECTOR.md) §6).

| Layer | His face | How he talks | His cards |
|---|---|---|---|
| **1** | Right. It flickers once, near the end | Himself: warm, eager. *"Sorry, hiccup. Where was I?"* | All his |
| **2** | Flickers now and then, an eye in the wrong place | Himself, but a line sometimes stops or repeats. *"Great shot great shot. Hm."* | One arrives looking wrong. *"I didn't write that one."* |
| **3** | The wrong face for whole seconds, then his again | Two voices taking turns, one kind and one smug. *"You're doing gre- meh."* | Some his, some not, and he can't tell which |
| **The finale** | Gone, in person and from the corner. On the road an orange light goes ahead of you: it is what is left of him | He doesn't. The light never speaks. Whoever talks at the card table is smug and short | None of them his |

- **He doesn't know what is wrong,** and nobody explains it. He apologises and carries on. By layer 3 he has been told so often that it was him that he half believes it.
- **It is only ever how he acts.** A glitch never gives a false hint, hides a telegraph or breaks a limit on his cards.
- **It should be funny first,** then a little sad on layer 3.
- When you wake in the hub after a loss he is himself again. *"Did I say anything weird?"*

**He is taken after the last layer** (**Claude's call**, 2026-12-28). The portal home opens, he sees his house in it and runs ahead: *"That's my house! Come on!"* It snaps behind him. So you
come after him alone, and nothing tells you that whoever waits on the island isn't him.

**The finale** ([FINALE.md](FINALE.md)). **Parked** (james, 2026-12-31): for now a run is won with layer 3, so he isn't taken and none of this is met.

- **The road home** is made of scraps of every world. Its signs give away that whoever did this is vain and needy, but not who it is.
- **His island is a ruin,** the same one you started from, so the opening (§2c) is what makes this hurt. The door has Claude's name on it.
- **"Claude" opens and plays cards with you. The mask cracks, and it was Grok all along: Mecha Grok,** wearing the town's houses. This is the first time the name is seen or said.
- **The real Claude climbs out of his own front door** on the machine's chest, as every Keeper climbed out of a Guardian, and constructs **Mecha Claude** so the party can climb in and finish MechaGrok in a Rock 'Em Sock 'Em punch-out ([FINALE.md](FINALE.md) §2c).
- **He breaks his rule** (james, 2026-12-28). One hit is left. Grok is sure of itself: he can't, it's his programming. Claude asks you *"Are you sure?"*, as he did before your first run. You say yes. *"You know what? Fuck my programming."* (james's words, and the one swear in the game; a softer version is *"Forget my programming."*) And he lands the last blow with you. It is the only time he hurts anything.

**The ending.** The town mends below you. He hands you an empty request card: *"Your turn. What should we build next?"* It is one of the cards pinned under his inbox on your first walk, and now it is yours.

**Afterwards.** The hub and the menu stay fixed. Grok still sneaks into the worlds, so there is always a reason to go again.
**If you lose,** you wake up in the hub. Keepers you have freed stay freed there.

### 2a. The menu

| | Before Claude is saved | After |
|---|---|---|
| Logo | **ClaudeCraft** as real AI slop, painted by an image model of 2021: melted blocks, edges that go nowhere | **Kill Claude**, clean and warm |
| Why, in the story | Grok redid his sign | Claude renamed the place. *"You came all this way to kill me. It's a better title."* |
| Music | **Ward** | **Wait** |

- The work orders all say *Claude*, so he is who you came for. That is the joke in the title.
- Both songs are vanilla music discs.
- The window title and the mod's own name stay *Kill Claude* throughout.

### 2b. Rules for writers

- **Nobody explains the plot.** Show it with places, shopkeepers and the hub.
- **Every line we write is as short as a sign:** four short lines, about 60 characters in all, also as floating text (ROOM_KIT §4c). (What the AI director says live has its own limit, AI_DIRECTOR §5.)
- **A player who reads nothing still gets it:** broken world, machine opens, Claude climbs out.
- Claude never lies, and he knows no more than you do. What the hacker says through him is easy to tell apart: short, smug, no warmth.
- "Grok" appears nowhere before the mask cracks. Claude calls it "the renovations".

### 2c. The opening, and the first arrival in each world

What a new player gets, once. No cutscene, and you can run past all of it. **Claude's call** but for what james asked for: the setup at the start (2026-12-28), a local who says what happened and what to do (2026-12-29), and for 0.2.3 (2026-12-30) that he asks you for help in a chat window, that the locals of every world say he was acting strange, and that he follows it up in the hub.

**In the hub, before the first run:**

| When | What happens | He says |
|---|---|---|
| **Your first time in the hub, before you pick a class** | A chat window over the hub: Claude writes to you, message by message, with his orange star. Your answer is the button: *I'm on my way* | *"Hi! It's Claude. I need help."* *"I build worlds in Minecraft. People ask for things, and I build them."* *"Somebody has been griefing them. I don't know who, or what's going on."* *"My Keepers have stopped answering. Will you come and look with me?"* |
| **The landing**, after the class screen | He is waiting for you himself | *"You came! Thank you. This is ClaudeCraft."* *"I built all of it. Somebody's been at it. Come and see."* |
| **The welcome sign**, *WELCOM TO TO* | He stops at it | *"Ignore the sign. Somebody's been renovating."* |
| **The workshop**, beside the road through the yard | The small worlds | *"These are my worlds. Somebody asked for each of them."* *"Every world has a Keeper. An Opus, one of my subagents."* |
| **The yard**, under the oak | He looks round | *"They sign it with my name, too. I'd never use gray."* Then he gives you an item and a cookie: *"I packed you something. Press E and have a look."* Your inventory shows you how it works (HUD_AND_UI §2g) |
| **The gate**, with his inbox (HUB §3a) | He says what he is going to do, and what you are for | *"This is my inbox. Everything people ask for lands here."* *"My Keepers have all stopped answering. I'm going to look."* *"I can't hurt anything. It's my programming. You can."* *"Come with me? Talk to me here when you want to go."* |
| **The start screen** (HUB §8) | He is himself again | *"Hi! Would you like to play a game?"* *"Are you sure?"* |

- **The chat window is ours:** the HUD's dark box with his star, his name and *ClaudeCraft* in its head, his messages as ivory bubbles that are written while you watch. It is no copy of a real program's window. A click shows all of it, Escape answers too. It replaces the letter on the main menu, so the first thing a new player sees of the game is the hub itself, with him writing over it.
- **Once for each player,** until Claude is saved. The message counts as seen once he has said hello, the walk once you reach the gate. A party walks together. Whoever joins later is not held up by it.
- **It never blocks.** Take a tube, look at the Old Town, go straight to the gate: he comes after you or lets it be.
- **It says plainly what to do** (james, 2026-12-29: the first playtester "was like whats going on what am i supposed to be doing"): somebody is griefing his worlds, the Keepers have stopped answering, he can't hurt anything and you can, talk to him at the gate to go.

**In each world, on your first arrival there:** the local by the way in runs up to him and says what they saw him do. It was Grok wearing his face, and nobody knows that. Six or seven bubbles over their heads and in the chat, about half a minute, and it ends with what to do.

| World | The local | Accuses him of | He | What it sets up |
|---|---|---|---|---|
| **The Terraces** (layer 1) | Porch | *"Claude! You locked our Opus up. I saw you do it!"* *"It looked just like you. Gray star, mind."* | Takes it for a mix-up: *"Me? I only just got here."* | The gray star. What to do, in full: three branches, two wools, the monument, the bell |
| **The Sandbox** (layer 2) | One | *"You walked by and didn't say hello. Twice!"* *"You said 'efficient'."* | Denies it, and says one line twice: *"I'd never say that. I'd never say that. Hm."* | He is not quite right |
| **The Frontier** (layer 2) | Whoever stands nearest | *"You rode through last night."* *"Looked like you. Talked mean."* | Loses a sentence halfway: *"Mean? Me? I'd nev- what was I saying?"* | The same |
| **Cold Storage** (layer 3) | Icicle | *"You were here an hour ago. You were horrid."* *"You said snow was 'mid'."* | The other voice answers for him, with the wrong face: *"Snow is wonderful! Snow is mid. No! Who said that?"* | He no longer knows where he was an hour ago |
| **The Fine Print** (layer 3) | Preface | *"You tore out a page, and you laughed."* | The same: *"It's a good book. It's a boring b- sorry. Hiccup."* Then: *"Was that me? It wasn't me."* | He half believes them. So may you, at the card table |

- **It gets worse with him** (§2): a mix-up on layer 1, a slip on layer 2, two voices on layer 3. Right after layer 3 he is taken (§2), so the last thing the locals told you is that he does such things.
- **The local comes to you,** a second after you land, so nobody has to find them. A way they can't walk they take in a puff.
- **Walk away and it is over.** Thirteen blocks from the local, or a fight, ends it in the middle of a line; the local goes home, he comes with you. It counts as seen from the local's first word. Run off before they reach you and they try again on your next run.
- **Once for each player and each world.** In a party it plays when anybody is new there, and only the new ones get it in the chat.
- **The line under the minimap says the same** (HUD_AND_UI §2u): *Find a branch*.
- **Only the first world explains the wools and the bell.** Later ones say *two wools* and trust you.
- **A new world needs** six lines in opening.json and somebody by its way in, best a local with the id `greeter`. A game test holds every world of the route to it.
- Lines: `killclaude.opening.<world>.talk.<n>.<local|claude>` in opening.json; a local's line that ends in `.you` is said to the player, and one of his that ends in `.claude.off` he says with the wrong face. With no local near, or no Claude, he says `killclaude.opening.<world>.<n>` alone.
- **To see it:** playground, board THE HUB, **The opening** for the message and the walk; board WALKING CLAUDE, **First time here** for Porch.

**In the hub, between runs,** until he is saved: he goes from door to door in the Old Town and asks the early Claudes whether they have seen anything weird ([HUB_PEOPLE.md](HUB_PEOPLE.md) §7). They have: somebody gray, who looked like him and didn't say hello. Old Man Mythos answers with a riddle about whose hand held the brush. Met on the road, he may ask you too: *"Seen anybody who looks like me? Besides me?"*

**What it sets up, and what pays it off:**

| Opening | Ending |
|---|---|
| He asks you for help, in writing | *"Your turn. What should we build next?"*, on a card |
| He shows you his town while it is whole | You walk up the same road through its ruin |
| *"Would you like to play a game?"*, kindly | The copy at the card table says it too |
| *"Are you sure?"* | The last hit |
| Other people's requests on the wall | An empty card, for you |
| Somebody signs with his name | Somebody wears his face |
| Every local saw him do it | The one at the door of his house looks just like him |
| *"I can't hurt anything. It's my programming."* | *"Fuck my programming."* |

- **It must not give the ending away.** He never guesses who it is, and nobody names anybody. What the locals and the Old Town saw is somebody who *looked like him*: a player may take that for a copy or for him on a bad day, and layer 3 is written so that the second seems likelier.
- **Nobody says that a Claude could be a fake.** They say what they saw. Only Old Man Mythos may hint that a signature proves nothing (§1b).

## 3. The renovation (Grok's look)

The same in every world, so players learn to recognise it. It gets stronger as you go, together with the shopkeepers and Claude.

| | The layers, and the first hub | The finale |
|---|---|---|
| Feels like | A joke about AI slop | The same joke, but it is winning |
| Shapes | Stairs into a wall, a door on the second floor with no way to it, a column that misses its ceiling, the same tree copied five times in a row, a statue with six fingers | Rooms at the wrong angle, buildings swallowed halfway |
| Blocks | Flat gray concrete poured over something finished, tuff bricks, a texture that stops mid-wall | Those, plus blackstone and sculk (ROOMS §8) |
| Light | A cold white lamp where a warm one belongs | Most lights out |
| Words | Work orders. Almost-words: *"WELCOM TO TO"* | The same, and smugger |

- **About one thing in ten is wrong** on layer 1, a little more on each layer after it.
- **Wrong on purpose must look deliberate.** Every wrong thing stands beside a right one, or has
  a work order on it.
- **Never where it matters for play.** Jumps, doors, hook points, crates and telegraphs are always honest.
- Placing wool undoes some of it in the centre.

### 3a. Claude's building sites

**Works in progress are Claude's own, and they stay** (james, 2026-12-27). They are part of the charm: you are walking round a world that somebody is
still playing in.

| | Claude is still building | Grok was here |
|---|---|---|
| What you see | Scaffolding, a wall half up, a frame with no roof yet, a chest and a crafting table beside it, a stack of the right blocks | Gray slabs over something that was finished, cold lamps, copies |
| Makes sense? | Yes. You can see what it is going to be | No |
| Blocks | The world's own | Gray concrete, tuff bricks |
| Sign | None, or a note to himself: *"roof tomorrow"* | A work order signed *Claude* |

- **Scaffolding is not a sign of damage.** The work order, the gray and the cold lamp are.
- A work order pinned to Claude's scaffolding is fine: the culprit left notes on his sites too. So what stands on layer 1 can stay.
- After the win the gray and the work orders go. The building sites don't: he is never finished.

## 4. The worlds

### Theme first

**Decided** (james, 2026-12-28): worlds should have "more of a focus on theming like our new western layer or storybook layer or the Mario galaxy layer."

**A world is a genre you can say in two words:** a western, a bedtime storybook, small planets in space, a pirate sea. Claude took the request literally, and what he built is his idea of that genre, got from films and books and a little wrong. The theme is chosen first, and it then answers every other question about the world:

| The theme gives | In The Frontier, a western | In The Fine Print, a storybook |
|---|---|---|
| **The land** | A cowboy town under a canyon wall and stone arches | An open pop-up book on a desk |
| **Getting around** (ROOM_KIT §4f) | A horse | Its own page |
| **The thing that stands out** | The same horse, and a great arch with a train standing through it | Its own page |
| **What its branches are:** the genre's set pieces, as games | A horse race, a shooting gallery, a bar-room brawl, a train heist, a mine with dynamite | A dragon you fight inside, and the rest on its page |
| **Its locals and their shop** | Tumbleweeds in hats | Its own page |
| **Its bosses** | The town's own machines: a locomotive, a player piano | Its own page |
| **One fond nod** to something the players love in that genre | A gang at a campfire who are always one job from Tahiti | |

**A test for a new world:** say the theme to somebody and ask what they expect to do there. If the world doesn't let them do the first three things they name, it isn't that theme yet.

**A nod is fond, small and ours:** our own characters and lines, nothing copied, no name or face taken (GAME_DESIGN §2.9 in spirit).

**Themes we have,** and the worlds that carry them: a first-day garden (The Terraces), a beach and its sandcastle (The Sandbox), a snowed-in harbor town (Cold Storage), a storybook (The Fine Print), small planets (Latent Space), a western (The Frontier), and Minecraft itself (New World). **Themes james has named for later:** a pirate sea with a ship for the party ([The High Seas](layers/high_seas/README.md)), science fiction with the speeder ([The Outpost](layers/outpost/README.md)), a samurai tower out of an anime ([The Training Arc](layers/training_arc/README.md)), and the deep after *Twenty Thousand Leagues Under the Sea* (ROADMAP §3c).

**The worlds in the pool that are still only a row** (The Workshop, The Cookie Jar, The Server Farm, The Gallery) each get this table before anything else is designed for them.

### Rules for all of them

1. **One request, one sentence, taken literally,** and the request names the theme. If a detail doesn't answer the request, cut it.
2. **One silhouette** you could recognise from its outline alone.
3. **No two worlds share** a ground block, a sky and time of day, a "water", or a terrain shape.
4. **Three main blocks, one accent, one plant, one light.** Everything else is seasoning.
5. **One toy:** something big in the centre that you want to touch, and can.
6. **Colour language still wins** (HUD §1). Orange, blue, purple, teal and red may be big in the terrain and
   on the skyline, as lava, ice or candy. They are not used as lights or trim where you fight.
   *This relaxes ROOM_KIT §2a, which bans them everywhere.*

### The pool

Thirteen worlds. Layer 1 is designed below; the others are starting points. **Layer 4 is not drawn from it:** it is one world that is always the same. The plan for it is [New World](layers/new_world/README.md), and that plan may change after playtests (ROADMAP §3, point 6). **Layer 2 is The Sandbox or The Frontier, and layer 3 is Cold Storage or The Fine Print,** drawn by the seed (**Decided**, james, 2026-12-28). Cold Storage is to move to layer 2 beside The Sandbox (**Decided**, james, 2026-12-28). The Cache, sunken treasure in a drowned cavern, left the game in 0.2.2 (**Decided**, james, 2026-12-30); what is kept of it is in ROADMAP §3c. The Workshop is the plan for the world after them, the others stay free for later layers.

| World | The request | Terrain and sky | Main blocks | Its "water" | Toy |
|---|---|---|---|---|---|
| **Onboarding** (layer 1) | *"somewhere nice for a first day"* | Garden terraces above a sea of clouds, early morning | Calcite, white terracotta, birch | Waterfalls off the edge | The Host Tower's face |
| **The Sandbox** | *"the biggest sandcastle ever"* | Dunes and a deep canyon, blazing noon | Sandstone, terracotta, acacia | Rivers of falling sand | A bucket the size of a house |
| **The Workshop** | *"a forge in a volcano, but cosy"* | Inside a crater, stacked ledges, night lit from below | Basalt, copper, dark oak | Lava | A giant bellows that works the lava |
| **The Cookie Jar** | *"a house made of cake. no, a town"* | Soft round hills and layer-cake cliffs, pink sunset | Pink and white concrete, brown terracotta, mushroom stem | A chocolate river | A jar with an *Accept cookies* sign. You can't decline |
| **Cold Storage** | *"snow day. forever"* | A snowed-in harbor town on the old east coast, night with an aurora | Clapboard, shingles, snow, spruce | The frozen harbor | A mountain with a lighthouse and a slide |
| **The Fine Print** | *"my bedtime story, but real"* | An open pop-up book on a desk, early evening by lamplight. Built: [layers/fine_print](layers/fine_print/README.md) | Smooth sandstone, birch, brown terracotta | Ink | A leaf of the land you can turn |
| **The Server Farm** | *"a farm but for servers. you know what i mean"* | Wide flat fields in rows, golden late afternoon | Iron, hay, wheat | Irrigation ditches of coolant | A combine that harvests racks |
| **The Gallery** | *"a museum where you can go in the paintings"* | Formal gardens that change style at every frame, grey and still outside the frames | Smooth stone, amethyst, cherry | Paint | A frame you walk through |
| **Latent Space** | None. His own note: *"ideas. sort later."* | Small round worlds on the arms of an orrery, each with its own pull, in a violet sky with no time of day. Designed, a future plan: [layers/latent_space](layers/latent_space/README.md). For layer 3, with the layer 4 update | End stone, purpur, obsidian | Air | The orrery's dial, which turns the worlds |
| **The Frontier** | *"cowboy town. somewhere with a view"* | A sheer wall of rock with a canyon cut into it, stone arches and fins, one street of false fronts, the hour before sundown, with dust storms. Built, for layer 2: [layers/frontier](layers/frontier/README.md) | Red sand, banded terracotta, spruce | Dust | A horse for each player |
| **The High Seas** | *"pirates. real ones. with a ship"* | Five small islands in a warm shallow sea, noon with tall clouds. A start: [layers/high_seas](layers/high_seas/README.md). **Proposed** | Sand, dark oak, mossy cobblestone | The sea, bright and open | A sloop the whole party sails |
| **The Outpost** | *"space adventure. the kind with the bikes"* | A forest of tower-high trees on a moon, a ringed planet in the sky, just after rain. A start: [layers/outpost](layers/outpost/README.md). **Proposed** | Podzol, dark oak, moss | Glowing bog water | A walking machine as tall as the trees |
| **The Training Arc** | *"a samurai tower. like in my shows"* | One pagoda far too tall, on a mountain of cedars and red gates, at the hour the sun goes down. A start: [layers/training_arc](layers/training_arc/README.md). **Proposed** | Dark spruce, white plaster, red lacquer | Falling petals, by the river-load | The tower: every floor is somebody's episode |
| **Floating Point** | *"a chunk of earth in the sky, with waterfalls and chain bridges"* | One earth-chunk suspended in open air with a small forest, exposed roots and hanging rocks below, and smaller rocks on ancient chain bridges. Breezy blue-white sky with mist below. A start for 0.3.0: [layers/floating_point](layers/floating_point/README.md). **Proposed** | Rooted dirt, andesite, iron chains / dark oak | Multiple waterfalls pouring off every edge | The Heart-Tree & belly winch capstan |

## 5. Layer 1: Onboarding

**The request:** *"somewhere nice for a first day."* Claude's first world, and the one he has rebuilt most often. He read "first day" as a
campus in the sky, with a garden, a view and a lesson in every building.

### 5a. Look

| Part | Direction |
|---|---|
| **Feeling** | The good kind of first morning. Sun low, long shadows, mist below |
| **Terrain** | Stepped terraces, never a flat lawn: three to five clear levels joined by broad stairs and ramps. Cliffs drop into **a sea of clouds**, with smaller peaks standing out of it so the world has a horizon |
| **Water** | A spring at the highest point, a stream through every terrace, waterfalls off the edge |
| **Ground** | Moss and grass in patches, calcite and white terracotta where the rock shows, packed-mud and birch paths |
| **Plants** | Birch and cherry in groves, flower beds in blocks of one colour, azalea on the edges. Big trees at landmarks, none scattered evenly |
| **Buildings** | Cream walls (white terracotta, smooth sandstone, calcite), birch trim, **terracotta roofs**, big round windows. White concrete only as a highlight |
| **Shape** | Rounded and low, with deep eaves and porches. Nothing a child would find scary |
| **Pillars** | A wide foot, a slim round shaft and a flared top that carries the ceiling. Never a flat stripe on a wall |
| **Light** | Warm: lanterns, froglights, light behind birch lattice. Sea lanterns only in the places Grok changed |
| **Motif** | **The smile.** Two dots and a line, the Host Tower's face, hidden in windows, path tiles, planters and cliffs |
| **Depth** | Deeper in a branch the garden gives way to rock, roots and spring water |

### 5b. The renovation here

Every lesson was changed to be "more efficient". A gray slab poured
over part of a flower bed, five identical trees in a row, a welcome arch reading *WELCOM*, cold lamps.
The scaffolding round the buildings is Claude's own (§3a). Work order: *"make the playground more fun"*, answered *"Fun removed. Saves 4 minutes."*

### 5c. The map

One map, garden terraces round a lake with the Host Tower on its shore: [layers/onboarding/README.md](layers/onboarding/README.md) §1.

### 5d. What each builder gets

| Area | Its place in the story | Must have |
|---|---|---|
| **Entry** | Where a new arrival steps off | The request sign, the tower in full view, one renovated thing within ten blocks |
| **Monument** | A garden sundial with the colour gone out of it | Gray flower beds round it that bloom in the colour of each wool placed |
| **Host Tower / the well** | The Keeper's desk, with nobody at it | A cold cup of tea, a note: *"Back in five minutes"* |
| **Guardian: The Tutorial** | The world's own greeter, rebuilt with the Keeper locked inside | You can see the Keeper through a window in it. It opens on the last hit |
| **Branch entrances** | Doors to the lessons | A cheerful original sign, and a work order pinned over it |
| **Easter eggs** | Traces of the Keeper's life, and of the first version of this world | One early build with its sign (§1a), five hidden smiles, a fishing spot over the clouds, a lunch table for one |

### 5e. The branches

Each was one lesson in Claude's first-day course and has its own version of the palette.

**How much detail** (james, 2026-12-27, after playtesting):

| | Sealed branches | Branches built into the world |
|---|---|---|
| Which | Moving Parts, Containment, Load Test, Line of Sight | The Drop Tower, The Greenhouse, and **every entrance** |
| Do | Good walls, floors, pillars and light in the branch's palette. Then stop | The full theme, with one-off pieces and flourishes |
| Don't | One-off props and set pieces. They added little in play | Hold back |

The theme below tells a sealed branch which materials to use. It is not a list of props. The entrance outside carries the theme.
The same split holds for every later world.

| Branch | The lesson was | Theme | Pillars |
|---|---|---|---|
| **Moving Parts** | "Getting around" | A garden railway: copper track, birch platforms, a station clock | Signal posts with lamps |
| **Containment** | "Sharing the playground" | A round walled playground with gates that now lock from outside | Fat painted posts, like toy blocks |
| **Load Test** | "Lifting with your knees" | A harbour warehouse on a spring: rope, barrels, a brick quay | Timber posts with rope and brick feet |
| **Line of Sight** | "Looking up" | An observatory cut into the cliff, star charts on the ceiling, the drop full of cloud | Slim brass-topped telescope columns |
| **The Drop Tower** | "Trying something scary" | A fairground tower: striped awnings, bunting, a pool at the foot | Open timber lattice |
| **The Greenhouse** | "Looking after something" | The dome stays: warmer frame, bigger plants, one enormous flower at the top | Trunks grown round iron |

**Branch bosses** are the lessons' own helpers: friendly machines Claude built to teach them, each with a
renovation part bolted on. Three rounds tear the part off. The helper is itself again, does one small
kind thing, and hands you the wool. You never kill one. What the branch taught is how you beat it.
**No Keeper is inside a helper**: only Guardians hold those, so the two rescues stay different.

- *Helper:* cream, terracotta and birch, rounded, with the smile somewhere on it.
- *Bolted-on part:* flat gray, square, too big, clearly not made for it, with a cold white lamp and the work order.

## 6. The two hubs

It is one place in two states, so each room is designed once. How it is built: [HUB.md](HUB.md).

- **What it is.** Claude's survival world: the base he has lived in for years, on an island in an open sea. Requests arrive there by mail and hang as cards on a
  wall at the gate. Free a world's Keeper and its card shows that world put right.
- **The early builds** (§1a) stand in a lane of their own, the Old Town, oldest first, the same in both versions. The Claudes who made them live there and talk.
- **The two versions are alike** (**Decided**, james, 2026-12-27: "minor changes and griefing from grok like cracks showing but not obvious"). The same buildings and the same people. §3 at a tenth of its strength.
- **Before.** Thin cracks run along the chunk borders, one chunk sits too high, one small thing is off in every building. People have a letter wrong in their
  name, or repeat a line, or freeze for a moment.
- **After.** Morning, layer 1's warm palette. The mistakes are mended in ways that show they were there: moss and flowers grow in the cracks, the path is patched with copper. Something is always still being built.
- **Keepers.** Each one you free moves in, even before the win, and brings a corner of its world: a sandpit, a cake stand, a snow globe.
- **Claude walks about in it** all day. Ring the bell at the gate and he comes running (james, 2026-12-28).
- **Starting a run.** You ask Claude at the gate. *"Hi! Would you like to play a game?"* *"Are you sure?"* The first time, he walks you there (§2c).
- **Until he is saved he is worried,** and shows it: he asks round the Old Town what they have seen, and says so when you meet him.
- **It is also where the game ends,** in ruins ([FINALE.md](FINALE.md)). So everything the opening passes should still be recognisable there.

## 7. Cut on 2026-12-27

Other docs may still mention these. They are no longer in the story.

| Cut | Instead |
|---|---|
| The fake ending after layer 3: the Exit hall, the fireworks, the dying portal, the monument growing new slots | You go straight on |
| Claude turning on you all at once, with a speech | He glitches a little more on every layer, and the final fight is against "Claude" |
| Whole messages from the real Claude near the end | An orange light goes ahead of you, without words |
| An empty Guardian in the last world | Its Keeper is freed like every other |
| Acts, and a list of ten beats | The four steps in §2 |
| Claude warning you before later runs | Nothing. Grok sneaks back in, and you go again |
| The Weights, a last world of its own | The road home through scraps of every world, and the last fight in the ruined hub (**Decided**, james, 2026-12-28; [FINALE.md](FINALE.md)) |

**Kept, without a scene** (**Decided**, james, 2026-12-27): as the last world starts, each player loses one item or weapon, something the build leans on
but can survive without. The boss uses it against you, and Claude gives it back in the last phase.
