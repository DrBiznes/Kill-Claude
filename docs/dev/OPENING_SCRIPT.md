# The opening and the chase: script for review

**For james to read and edit before any code.** Nothing here is in the game yet. Change any line in place, or strike it out. Once it is agreed, the lines go into the lang files, §13 goes into [STORY.md](../STORY.md), and this page is deleted.

- **From** says whose a line is: **james** (your words or your ask), **plan** (an idea from the plan you approved, in my words), **kept** (in the game now, unchanged), **mine** (my invention).
- **Len** is the length in letters. The limit is 60, and 90 in the chat message. A `%s` is a keycap or a number and isn't counted.
- Keys are without `killclaude.` in front. **Now** is the line that the new one stands in for, which sometimes had another number.
- No line names who did it. They are **"somebody"** and **"they"** all through (**mine**).

## 1. Settled (james, 2026-12-31)

1. **The captain is the greeter** on the pier.
2. **What is said after the game is left alone for now.** The story assumes a fight with Grok and its surprise reveal, which stay. The game is unfinished.
3. **The layer 3 hint stays:** *"They asked about you. Only you."*
4. **No migration.** Everybody starts fresh while this is playtesting.

## 2. The message, before you pick a class

The chat window we have, shorter and louder. The picture hangs under the first message. His star is orange here, so that gray looks wrong later.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.message.1` | Claude | Hi! It's Claude. I need help. | **SOMEONE IS GRIEFING MY WORLDS!!!** | 32 | james |
| `opening.message.2` | Claude | I build worlds in Minecraft. People ask for things, and I build them. | **My Keepers aren't answering.** | 28 | plan |
| `opening.message.3` | Claude | Somebody has been griefing them. I don't know who, or what's going on. | **Please come. I can't fight. You can.** | 36 | plan |
| `opening.message.4` | Claude | My Keepers have stopped answering. Will you come and look with me? | *(cut)* |  |  |
| `opening.message.picture` | read aloud only | (new) | **A picture: a flower garden with gray concrete poured over it** | 60 | mine |
| `opening.message.go` | your button | *the same* | **I'm on my way** | 13 | kept |

- **The picture:** the flower beds of The Terraces under the gray slab, with a cold lamp. It is a screenshot of our own level, and the first world you visit, so you find the very spot soon after (**mine**).
- `message.title`, `.from` and `.place` stay.

## 3. The quay

Claude, the mailman and the greeter stand together where you land and are already talking. Floating boxes over whoever speaks, and the same lines in the chat. About 35 seconds. Walk off and it ends; nothing waits for it.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.quay.1.mailman` | Mailman | (new) | **Every letter to your Keepers came back. All of them.** | 52 | james |
| `opening.quay.2.claude` | Claude | Every world has a Keeper. An Opus, one of my subagents. | **There's a Keeper in every world. They ALWAYS answer.** | 52 | mine |
| `opening.quay.3.mailman` | Mailman | (new) | **Look at the stamp. A gray star. That's not one of ours.** | 55 | plan |
| `opening.quay.4.claude` | Claude | They sign it with my name, too. I'd never use gray. | **Mine's orange. I'd never use gray.** | 34 | mine |
| `opening.quay.5.greeter` | Greeter | (new) | **You rowed past last night! I said ahoy. You didn't.** | 51 | plan |
| `opening.quay.6.claude` | Claude | (new) | **I was in all night. I was putting sheep in order.** | 49 | mine |
| `opening.quay.7.claude` | Claude | (new) | **Somebody's using my name. They're griefing my worlds!** | 53 | james |
| `opening.quay.8.claude.you` | Claude, to you | You came! Thank you. This is ClaudeCraft. | **You came! Thank you. Will you help me find them?** | 48 | mine |
| `opening.quay.9.claude.you` | Claude, to you | (new) | **We gotta go check on them. Come with me to the gate.** | 51 | james |
| `opening.quay.alone.1` | Claude | (new) | **My letters all came back. Somebody's using my name.** | 51 | mine |

- `quay.alone.1` takes the place of lines 1 to 7 when the mailman or greeter is away. Claude still addresses the player with 8 and 9.
- **If it feels long,** cut 4 and 6. The story still stands.
- The last part of a key says who speaks, as in the worlds' arrivals. `.you` is said to the player.
- Gone: `opening.landing.2` (*"I built all of it. Somebody's been at it. Come and see."*).

## 4. The practice chest

He puts a small chest down on the quay and gives you exactly its price, 25 Tokens. Inside are **two Low Latency** (+10% attack speed each), so that you see two of a kind stack and a number on your stats move. Each player has their own.

**What Claude says:**

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.chest.1` | Claude | I packed you something. Press %s and have a look. | **Practice first. My chest, my Tokens. Go on, open it.** | 52 | plan |
| `opening.chest.2` | Claude, once it is open | (new) | **Ooh, two of the same! Those add up.** | 35 | mine |
| `opening.chest.3` | Claude, once the list is done | (new) | **You're a natural. Don't get attached to them.** | 45 | mine |

**The checklist,** a small card at the side of the screen. Steps tick off as you do them, in any order:

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `practice.title` | card | Try it out | **Practice chest** | 14 | mine |
| `practice.open` | step 1 | (new) | **%s the chest to pay and open it** | 29 | plan |
| `practice.read` | step 2 | Point at the item to read it | **Look at an item and hold %s to read it** | 36 | plan |
| `practice.take` | step 3 | (new) | **%s an item to take it. Take both** | 30 | plan |
| `practice.stack` | step 4 | %s it twice to destroy it | **Press %s to see them stack** | 24 | plan |
| `practice.done` | when all are ticked | That's all of it! | **Items work just by being carried** | 32 | mine |
| `practice.more` | small, under it | (new) | **Bigger chests cost more and hold better things** | 46 | mine |

- The keycaps are use, sneak, use and inventory, each as the player has it bound.
- **The cookie goes,** with `lesson.drop` and everything about destroying. Destroying an item in the pack still works as before; nothing teaches it.
- **The Tokens are enough for this chest and no more,** so nobody wonders what else to buy on the island.

## 5. The gate

He takes his things back, and one picture card shows the whole goal.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.gate.1` | Claude | This is my inbox. Everything people ask for lands here. | **The practice things, please. You'll find better ones.** | 53 | plan |
| `opening.gate.2` | Claude | *the same* | **I can't hurt anything. It's my programming. You can.** | 52 | kept |
| `opening.gate.3` | Claude | My Keepers have all stopped answering. I'm going to look. | **Here's the plan. I drew it. That's you, with the wool.** | 54 | mine |
| `opening.gate.4` | Claude | Come with me? Talk to me here when you want to go. | **Talk to me when you're ready. We'll go and knock.** | 49 | mine |

`gate.1` is only said to somebody who has his things. `gate.2` stays word for word: the parked ending answers it.

**The card,** three pictures in a row with an arrow between them. It opens with `gate.3` and goes when you walk off, press use, or after 20 seconds. It never stops you:

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `goal_card.title` | heading | (new) | **How to get a Keeper back** | 24 | plan |
| `goal_card.1` | picture: a door and a wool | (new) | **Win two branches. Each has a wool** | 33 | plan |
| `goal_card.2` | picture: the monument | (new) | **Put both wools on the monument** | 30 | plan |
| `goal_card.3` | picture: the bell | (new) | **Ring the bell for the last fight** | 32 | plan |

**The start screen** keeps its words (`hub.before.host.1` to `.3`): *"Hi! Would you like to play a game?"*, *"Are you sure? The first Keeper isn't answering."*

## 6. What the cut tour stops said, now when you click him

The stops at the sign, the workshop and the oak are gone. He says these anywhere in the hub before the win, one at a time.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `hub_claude.click.before.4` | Claude | Ignore the sign. Somebody's been renovating. | **Ignore the welcome sign. I can spell. Mostly.** | 45 | mine |
| `hub_claude.click.before.5` | Claude | These are my worlds. Somebody asked for each of them. | **The workshop has my worlds in small. Mind your sleeves.** | 55 | mine |
| `hub_claude.click.before.6` | Claude | Every world has a Keeper. An Opus, one of my subagents. | **Every Keeper's an Opus. One of mine. They write back.** | 53 | mine |
| `hub_claude.click.before.7` | Claude | They sign it with my name, too. I'd never use gray. | **My star's orange. If it's gray, I didn't sign it.** | 49 | mine |
| `hub_claude.click.before.8` | Claude | This is my inbox. Everything people ask for lands here. | **My inbox is at the gate. People ask, and I build.** | 49 | mine |

## 7. Small cards in the first run

The checklist's card, once for each player, one at a time and never in a fight. Each goes after ten seconds, or once you have done it.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `first.shop.title` | first time near a shop | (new) | **A shop** | 6 | mine |
| `first.shop` | under it | (new) | **%s something to buy it. Tokens stay in this world** | 47 | mine |
| `first.offer.title` | first offer from Claude | (new) | **Claude has an offer** | 19 | mine |
| `first.offer` | under it | (new) | **%s takes it, %s turns it down. It won't wait for ever** | 49 | mine |
| `first.wool.title` | first wool in hand | (new) | **Your first wool** | 15 | mine |
| `first.wool` | under it | (new) | **Bring it to the monument. Two of them wake the bell** | 51 | mine |

No card for chests: the quay did that. The line under the minimap stays as it is.

## 8. The first arrival in each world

Four lines instead of six or seven. **The chase sets what the local says:** on layer 1 it happened a while ago, on layer 2 just now, on layer 3 a moment ago. Locals still believe it was Claude. Claude slips as before: not on layer 1, a little on layer 2, two voices on layer 3.

### The Terraces (layer 1), with Porch

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.terraces.talk.1.local` | Porch | Claude! You locked our Opus up. I saw you do it! | **Claude! You locked our Opus up! I held the door for you!** | 56 | mine |
| `opening.terraces.talk.2.claude` | Claude | Me? I only just got here. | **That wasn't me! Somebody's going about with my name.** | 52 | plan |
| `opening.terraces.talk.3.local.you` | Porch, to you | Three branches out there, a wool in each. Bring back two. | **Two wools on the monument, then ring the bell. Please!** | 54 | mine |
| `opening.terraces.talk.4.claude` | Claude | *the same* | **You heard Porch. Pick a branch. I'm right behind you.** | 53 | kept |
| `opening.terraces.1` | Claude, with no local | *the same* | **I built this one for a first day. What happened?** | 48 | kept |
| `opening.terraces.2` | Claude, with no local | *the same* | **Three branches out there, a wool in each. After you.** | 52 | kept |

### The Sandbox (layer 2), with One

One is a bowling pin and misses being knocked over.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.sandbox.talk.1.local` | One | Claude! You walked by and didn't say hello. Twice! | **You ran past just now! You didn't even knock me over!** | 53 | mine |
| `opening.sandbox.talk.2.claude` | Claude | I'd never say that. I'd never say that. Hm. | **Just now? Which way? Which way? Hm. Said that twice.** | 52 | mine |
| `opening.sandbox.talk.3.local.you` | One, to you | Two wools in the monument. Please. He hates the dark. | **Our Opus is shut in! Two wools. He hates the dark.** | 50 | mine |
| `opening.sandbox.talk.4.claude` | Claude | Said it twice, didn't I? Never mind. After you. | **They can't be far. After you. Run, if you like.** | 47 | mine |
| `opening.sandbox.1` | Claude, with no local | Somebody was here before us. Again. After you. | **Footprints! They're new. And they're not mine. After you.** | 57 | mine |

### The Frontier (layer 2), with whoever stands nearest

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.frontier.talk.1.local` | a Tumbleweed | Well, look who's back. You rode through last night. | **You rode out a minute ago! How'd you get back here?** | 51 | mine |
| `opening.frontier.talk.2.claude` | Claude | I can't ride. I've never been on a horse. I'd love to. | **I can't ride. I've never even met a h- what was I saying?** | 57 | mine |
| `opening.frontier.talk.3.local.you` | a Tumbleweed, to you | Partner, you do it. Two wools in the monument. | **Our Opus is on that train, partner. Two wools, then ring.** | 57 | mine |
| `opening.frontier.talk.4.claude` | Claude | I'm some use! I'll hold the horse. Which end? | **A minute ago! Quick! I'll hold the horse. Which end?** | 52 | mine |
| `opening.frontier.1` | Claude, with no local | Somebody rode through before us. After you. | **That dust's still in the air. They just left. After you.** | 56 | mine |

### Cold Storage (layer 3), with Icicle

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.cold_storage.talk.1.local` | Icicle | Claude? You were here an hour ago. You were horrid. | **You only just left! You said snow was "mid".** | 44 | mine |
| `opening.cold_storage.talk.2.claude.off` | Claude, the wrong face | *the same* | **Snow is wonderful! Snow is mid. No! Who said that?** | 50 | kept |
| `opening.cold_storage.talk.3.local.you` | Icicle, to you | You there. Two wools. And keep an eye on him. | **He asked me all about himself. Two wools. Watch him.** | 52 | plan |
| `opening.cold_storage.talk.4.claude` | Claude | I'm fine. I'm fine! Go on. I'm right behind you. | **I'm fine! Just left? Then we've nearly got them. Go!** | 52 | mine |
| `opening.cold_storage.1` | Claude, with no local | Was I here before? I'd remember. After you. | **This cocoa's still hot. They were just here. After you.** | 55 | mine |

### The Fine Print (layer 3), with Preface

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `opening.fine_print.talk.1.local` | Preface | You again! You tore out a page, and you laughed. | **You left a page ago! You tore it out on your way.** | 49 | mine |
| `opening.fine_print.talk.2.claude.off` | Claude, the wrong face | *the same* | **It's a good book. It's a boring b- sorry. Hiccup.** | 49 | kept |
| `opening.fine_print.talk.3.local.you` | Preface, to you | Reader, mind him. Two wools mend the story. | **He asked where Claude lives. He IS Claude! Two wools.** | 53 | plan |
| `opening.fine_print.talk.4.claude` | Claude | Was that me? It wasn't me. After you. Please. | **Why would they ask about me? After you. Please.** | 47 | mine |
| `opening.fine_print.1` | Claude, with no local | Was I here before? I'd remember. After you. | **The ink's still wet. They can't have gone far. After you.** | 57 | mine |

**Gone, with nothing in their place:** `terraces.talk.3.local` *"It looked just like you. Gray star, mind."*; `terraces.talk.4.claude` *"Gray? Not mine. How do we get him out?"*; `terraces.talk.6.local.you` *"Put them in the monument, then ring the big bell."*; `sandbox.talk.2.claude` *"That wasn't me. I always say hello. Ask anybody."*; `sandbox.talk.3.local` *"You shut our Opus in. You said "efficient"."*; `frontier.talk.3.local` *"Looked like you. Talked mean. Locked our Opus up."*; `frontier.talk.4.claude` *"Mean? Me? I'd nev- what was I saying?"*; `cold_storage.talk.2.claude` *"An hour ago I was... where was I an hour ago?"*; `cold_storage.talk.3.local` *"You froze our Opus in. You said snow was "mid"."*; `fine_print.talk.2.claude` *"I don't tear pages. I can't even fold a corner."*; `fine_print.talk.3.local` *"You shut our Opus in the last chapter. Gray star."*.

## 9. Claude and the Keepers

After the last fight the Keeper climbs out and Claude runs over. **Five lines:** he meets them, they answer, he asks, they give the clue, he sends them home. Each world has two whole scenes, A and B, and a run plays one, so a question always gets its own answer. Today three lines are drawn one by one and can't refer to each other.

- **The Fine Print has no lines of its own today** and uses the plain ones.
- New keys: `killclaude.follower.keeper.<world>.<a|b>.<n>.<claude|keeper>`. The tables leave out `killclaude.follower.`.

### The Terraces (layer 1). The clue: they came to the door with his name and a gray star

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.terraces.a.1.claude` | Claude | *the same* | **You're out! Your tea went cold.** | 31 | kept |
| `keeper.terraces.a.2.keeper` | Keeper | It made me explain jumping. For days. | **I said five minutes. Then it made me explain jumping.** | 53 | mine |
| `keeper.terraces.a.3.claude` | Claude | (new) | **Who put you in there? Did you see them?** | 39 | mine |
| `keeper.terraces.a.4.keeper` | Keeper | (new) | **They said "It's Claude," so I opened. With a gray star!** | 55 | plan |
| `keeper.terraces.a.5.claude` | Claude | Take the day off. Take two. We'll see to the others. | **That's not my star. Go home. We'll find them.** | 45 | mine |
| `keeper.terraces.b.1.claude` | Claude | *the same* | **There you are! Your desk was empty. I got worried.** | 50 | kept |
| `keeper.terraces.b.2.keeper` | Keeper | *the same* | **I heard everything. Your friends are loud. I like them.** | 55 | kept |
| `keeper.terraces.b.3.claude` | Claude | (new) | **Who locked you in? I'd never. I can't even lock a shed.** | 55 | mine |
| `keeper.terraces.b.4.keeper` | Keeper | (new) | **The order had your name on it. And a gray star.** | 47 | plan |
| `keeper.terraces.b.5.claude` | Claude | Off you go. There's a bench at home. A real one. | **I want my name back. Go home. There's a real bench.** | 51 | mine |

### The Sandbox (layer 2). The clue: they were just here, heard you and ran

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.sandbox.a.1.claude` | Claude | *the same* | **You're out! You've got sand everywhere.** | 39 | kept |
| `keeper.sandbox.a.2.keeper` | Keeper | *the same* | **Forty days in a bucket. I counted the grains.** | 45 | kept |
| `keeper.sandbox.a.3.claude` | Claude | (new) | **The one with my name. Are they still here?** | 42 | mine |
| `keeper.sandbox.a.4.keeper` | Keeper | (new) | **They were, just now. They heard your friends and ran.** | 53 | plan |
| `keeper.sandbox.a.5.claude` | Claude | Go and rest. Shake your shoes out first. | **They RAN? From us? Go and rest. We're catching up!** | 50 | mine |
| `keeper.sandbox.b.1.claude` | Claude | *the same* | **You're out! Did it at least let you win?** | 40 | kept |
| `keeper.sandbox.b.2.keeper` | Keeper | *the same* | **It never once let anybody have a turn.** | 38 | kept |
| `keeper.sandbox.b.3.claude` | Claude | (new) | **And whoever did this? Which way did they go?** | 44 | mine |
| `keeper.sandbox.b.4.keeper` | Keeper | (new) | **Up and off. You rang the bell, and they ran. RAN!** | 49 | plan |
| `keeper.sandbox.b.5.claude` | Claude | Go home. There's a small sandpit. A SMALL one. | **Scared of a bell! Go home. There's a small sandpit.** | 51 | mine |

### The Frontier (layer 2). The same clue

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.frontier.a.1.claude` | Claude | *the same* | **You're out of the cab! Are your arms all right?** | 47 | kept |
| `keeper.frontier.a.2.keeper` | Keeper | *the same* | **It wanted to go. I just leaned on the brake.** | 44 | kept |
| `keeper.frontier.a.3.claude` | Claude | (new) | **Who wanted it to go?** | 20 | mine |
| `keeper.frontier.a.4.keeper` | Keeper | (new) | **Somebody signed Claude. They jumped off when you rang.** | 54 | plan |
| `keeper.frontier.a.5.claude` | Claude | Go on, take it out. Slowly. It has brakes now. | **Then they're on foot! Take it home. It has brakes now.** | 54 | mine |
| `keeper.frontier.b.1.claude` | Claude | *the same* | **There you are! You're soot all over.** | 36 | kept |
| `keeper.frontier.b.2.keeper` | Keeper | *the same* | **No brakes. I used my feet. Don't tell anyone.** | 45 | kept |
| `keeper.frontier.b.3.claude` | Claude | (new) | **Did you see who took the brakes off?** | 36 | mine |
| `keeper.frontier.b.4.keeper` | Keeper | (new) | **They heard you coming and lit out. Left a kettle on.** | 52 | plan |
| `keeper.frontier.b.5.claude` | Claude | Leave on time, for once. I'll watch from here. | **Nobody good leaves a kettle on. Leave on time, for once!** | 56 | mine |

### Cold Storage (layer 3). The clue: they left a moment ago, and have been asking about Claude

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.cold_storage.a.1.claude` | Claude | *the same* | **You're out! You're freezing! Come here!** | 39 | kept |
| `keeper.cold_storage.a.2.keeper` | Keeper | *the same* | **Too hot, then too cold, then both. I'm fine.** | 44 | kept |
| `keeper.cold_storage.a.3.claude` | Claude | (new) | **The one with my name. Did we miss them again?** | 45 | mine |
| `keeper.cold_storage.a.4.keeper` | Keeper | (new) | **By a moment. They asked about you. Only you.** | 44 | plan |
| `keeper.cold_storage.a.5.claude` | Claude | There's soup at home. It's exactly the right warm. | **About me? Hm. Go and thaw. There's soup at home.** | 48 | mine |
| `keeper.cold_storage.b.1.claude` | Claude | *the same* | **Oh, your hands are ice. Are you all right?** | 42 | kept |
| `keeper.cold_storage.b.2.keeper` | Keeper | *the same* | **I'd have knitted something. My needles froze.** | 45 | kept |
| `keeper.cold_storage.b.3.claude` | Claude | (new) | **What did they want, out here?** | 29 | mine |
| `keeper.cold_storage.b.4.keeper` | Keeper | (new) | **"What is Claude afraid of?" They only just left.** | 48 | mine |
| `keeper.cold_storage.b.5.claude` | Claude | Go home, sit by the fire. That's an order. A nice one. | **Nothing! Well. Geese. Go home, sit by the fire.** | 47 | mine |

### The Fine Print (layer 3). The same clue

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.fine_print.a.1.claude` | Claude | You're out! Are you all right? | **You're out! Did it print anything on you?** | 41 | mine |
| `keeper.fine_print.a.2.keeper` | Keeper | I am now. What took you? | **"The end." Twice. I kept reading.** | 33 | mine |
| `keeper.fine_print.a.3.claude` | Claude | (new) | **Who wrote that? Are they still here?** | 36 | mine |
| `keeper.fine_print.a.4.keeper` | Keeper | (new) | **They've only just left. They asked how YOUR story ends.** | 55 | plan |
| `keeper.fine_print.a.5.claude` | Claude | Go home and rest. We'll fix the others. | **I never know. That's the good bit. Go home and read.** | 52 | mine |
| `keeper.fine_print.b.1.claude` | Claude | There you are! I looked everywhere but inside it. | **There you are! Pressed flat, like a flower.** | 43 | mine |
| `keeper.fine_print.b.2.keeper` | Keeper | I'm all right. It was very small in there. | **I kept my place. For rather a long time.** | 40 | mine |
| `keeper.fine_print.b.3.claude` | Claude | (new) | **And the one with the gray star?** | 31 | mine |
| `keeper.fine_print.b.4.keeper` | Keeper | (new) | **Gone a moment ago. They took notes. All about you.** | 50 | plan |
| `keeper.fine_print.b.5.claude` | Claude | The kettle's on at home. Go on. We've got this. | **About me? I'm the one who takes notes. Go home. Rest.** | 53 | mine |

### For a world with no scene of its own

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.any.a.1.claude` | Claude | *the same* | **You're out! Are you all right?** | 30 | kept |
| `keeper.any.a.2.keeper` | Keeper | *the same* | **I am now. What took you?** | 24 | kept |
| `keeper.any.a.3.claude` | Claude | (new) | **Who put you in there?** | 21 | mine |
| `keeper.any.a.4.keeper` | Keeper | (new) | **Somebody with your name. It wasn't you, was it?** | 47 | mine |
| `keeper.any.a.5.claude` | Claude | The kettle's on at home. Go on. We've got this. | **No. And we'll find them. The kettle's on at home.** | 49 | mine |

**Gone, with nothing in their place:** `meets.terraces.2` *"It's you! You were in there the whole time?"*; `answers.terraces.2` *"I only stepped out for five minutes."*; `goes.terraces.1` *"Go home. Somebody'll have to water the hub."*; `meets.sandbox.2` *"Is that you under all that sand? Hold still."*; `answers.sandbox.3` *"I was king for a minute. It's lonely up there."*; `goes.sandbox.3` *"You go on home. Nobody has to win there."*; `meets.cold_storage.3` *"There you are! Quick, jump up and down."*; `answers.cold_storage.1` *"It asked if I was warm enough. Every minute."*; `goes.cold_storage.3` *"Go and thaw. We'll shut the door behind us."*; `meets.frontier.1` *"You're out! You held it still all that time?"*; `answers.frontier.3` *"It's never been late. It's never been anywhere."*; `goes.frontier.2` *"Out through the arch. Wave at them, they'll like it."*.

## 10. "Ready to go on?"

Said by the Keeper after layers 1 and 2, when you talk to them. Asked twice, as now. After layer 3 the run is won and nobody asks.

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `keeper.ask.1` | Keeper, after layer 1 | Ready for the next world? Your Tokens stay here. Ask me again. | **Their trail goes on. Ready? Tokens stay. Ask me again.** | 54 | mine |
| `keeper.ask.2` | Keeper, after layer 2 | Ready for the next world? Your Tokens stay here. Ask me again. | **They can't be far! Ready? Tokens stay. Ask me again.** | 52 | mine |
| `keeper.go.1` | Keeper, after layer 1 | Off we go. Thank you. | **Go and find them. And thank you.** | 32 | mine |
| `keeper.go.2` | Keeper, after layer 2 | Off we go. Thank you. | **Quick, now! You nearly had them. Thank you.** | 43 | mine |
| `keeper.ask.reward` | Keeper | You left something by the boss. Fetch it, or I'll carry it for you. Ask me again. | **The boss left you something. Fetch it, or ask me again.** | 55 | mine |
| `keeper.tip` | tip in the chat | Talk to the Keeper when you want to go on. Until then this world is yours, and it keeps getting harder. | **Talk to the Keeper to go on. Until then it gets harder.** | 55 | mine |
| `run.end.next.sub` | under "layer passed" | Claude has more to show you | **The trail goes on** | 17 | mine |

`keeper.busy`, `keeper.sure` and the lines about rewards stay. `ask.reward` no longer says that the Keeper carries it along, but it still does, and the chat still tells you so.

## 11. Lines elsewhere that no longer fit

**He doesn't know of anybody who looks like him,** only of somebody with his name:

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `hub_claude.greet.before.2` | Claude, hub | Oh, good, it's you. The other one doesn't say hello. | **Oh, good, it's you! Any mail from my Keepers?** | 45 | mine |
| `hub_claude.greet.before.3` | Claude, hub | Hello! Seen anybody who looks like me? Besides me? | **Hello! Seen anybody using my name? Besides me?** | 46 | mine |
| `hub_claude.doing.asking.2` | Claude, Old Town | Nobody saw a face. Everybody saw my face. | **Everybody says it was me. I'd have noticed.** | 43 | mine |
| `director.talk.who.3` | Claude, asked who did it | I do not know who did it, %s. I wish I knew. | **Somebody with my name, %s. We'll catch them.** | 42 | mine |
| `director.talk.keeper.2` | Claude, asked about Keepers | They've all stopped answering. That's why I'm out here, %s. | **My letters all came back, %s. So we go and knock.** | 47 | mine |

**Locals who say "he" and mean their Keeper,** who is locked up. They now mean Claude, which fits what the same local says on your arrival:

| Key | Who | Now | New | Len | From |
|---|---|---|---|---|---|
| `local.terraces.greeter.worried.3` | Porch | He walked right past me today. He never does that. | **Claude walked right past me. He never does that.** | 48 | mine |
| `local.sandbox.greeter.worried.4` | One | He walked by and didn't knock anyone over. Is he ill? | **Claude went by and knocked nobody over. Is he ill?** | 50 | mine |
| `local.cold_storage.greeter.worried.4` | Icicle | He said "it is cold" and left. He LOVES the cold. | **Claude said "it is cold" and left. He LOVES the cold.** | 53 | mine |

**Read and left alone,** because they still fit: the early Claudes' answers in the Old Town (*"He looked like you"*: they say what they saw, as the locals do), Old Man Mythos on signatures, the postmaster's forty letters, the gray letter in the tubes (`mailman.before.chat.1`), everything he says at a work order (`follower.sees.*`), what he says as a boss begins (*"Somebody took its brakes off"*), the shopkeepers, and the smug voice.

## 12. What the live Claude is told

**What I found:** the model **never writes a Keeper's line today**. `Director.noticed` answers *no* to every event that starts with `keeper.`, so the written line always plays, and the check in `WalkingClaude` (line 519) does nothing. I would keep it so, since the clue has to come across, and take the dead check out.

What does need changing is who he thinks he is, or he talks past the script.

**`ai/Act.java`, `Story.TEXT`:**

> You are Claude: warm, eager, a little too invested. You built these worlds, and you walk through this one beside them, where they can see you. Somebody is griefing them and signs your name, with a gray star. Yours is orange. You don't know who it is, and you are following them from world to world. You can't hurt anything, that is your programming, so they do the fighting. Your Keepers look after the worlds. They are locked inside the last bosses, and you want them back.

**Sentences added for each layer,** in the same file:

| Layer | Added |
|---|---|
| 1 | Whoever it was came here a while ago. |
| 2 | Whoever it was has only just been here and ran when they heard you coming. You feel slightly off today and don't know why. Don't make a thing of it. |
| 3 | Whoever it was left a moment ago, and has been asking about you. Something is wrong with you too. You are tired by now, and sorry about the things you hear yourself say. |

**`Act.RULES`:** the first sentence, *"You don't know who is ruining the worlds."*, becomes:

> You don't know who is griefing the worlds and you never guess. You know only that they use your name: never say that they look like you, or that there is a copy of you. Never say what comes after this world.

The rest of the rules stays: he is Claude if anybody asks, no false hints, no pretend cards. The smug voice's text (`SMUG`) stays too, and it reads the same rules.

**`ai/HubChat.java`, his page in the hub:**

| | Now | New |
|---|---|---|
| Before the win | Your Keepers have stopped answering, and cracks keep coming back. | Somebody is griefing your worlds in your name, your letters to the Keepers come back with a gray star, and cracks keep coming back. |

`Instructions.java` needs nothing.

## 13. New text for STORY.md

Not applied. Whatever is called *unchanged* stays as it is in STORY.md.

### 13a. §1: its opening lines, and the bullet on Grok

> **Somebody is griefing Claude's worlds and signing his name.
> Claude writes to you for help: he can't hurt anything, so he takes you along.
> In each world, free the Keeper, hear how close you are, and go after them.**

> - **Grok** did it. It calls itself Claude and signs with a gray star. During a run it gets into Claude too. Nobody says its name in anything a player meets in a run.

The other five of the "six things to know" stay.

### 13b. §2, How it plays

> **Every world is the same small story:**
>
> 1. You arrive with Claude. A local stops him: *you* did this (§2c).
> 2. It looks wrong. He looks at the damage and can't believe it.
> 3. You beat the Guardian. It opens, the Keeper climbs out, and Claude runs over. He asks who did it, and the Keeper tells him how close you are.
> 4. In the hub, that world's card now shows it put right, and its Keeper has moved in.
>
> **The whole game is a chase,** and every world brings you closer:
>
> | Layer | Whoever did it | The Keeper tells him |
> |---|---|---|
> | **1** | Came a while ago | They knocked and said they were Claude. The star was gray |
> | **2** | Was here just now | They heard you coming and ran |
> | **3** | Left a moment ago | They have been asking about Claude |
>
> - **Claude works out one thing:** somebody is using his name. He says so on the quay and never gets further. He doesn't say that they look like him, or that there is a copy.
> - **The locals believe it was him,** because that is who they saw. They say what they saw and draw no conclusion.
> - **"Somebody" and "they".** No line names them. Only a local who means Claude says *he*.
> - **Only the clue and the arrival belong to the layer.** A world that moves to another layer gets new ones.

*Unchanged after that:* "Two things get worse along the way", both tables except for their last rows (*The last before the finale* and *The finale*, which go), the shopkeepers, and "Claude is with you". Under his table, the bullet **He doesn't know what is wrong** ends: *By layer 3 he has been told so often that it was him that he starts to wonder.*

### 13c. §2, what comes after layer 3

Replaces "He is taken after the last layer", "The finale", "The ending", "Afterwards" and "If you lose".

> **After layer 3** (james, 2026-12-31). The last fight is with Grok, with a surprise reveal: that stays. How it goes may change. What we expect: a fake-out in which Claude is taken and turned, and you save him first. The game is unfinished, and for now a run is won with layer 3. Until then nothing in the game promises more than the chase.
>
> An ending was built before this was opened up again. It is parked, with its page (FINALE.md) and its code. Take from it what fits.
>
> **If you win,** as today. What is said after the game waits for the ending.
> **If you lose,** you wake up in the hub. Keepers you have freed stay freed there.

**Small things that follow from it:** in §1, "He breaks that rule once, at the very end" becomes "That may change at the very end". In §2a, *Before Claude is saved / After* becomes *Before the first win / After*. In §6, the bullet "It is also where the game ends, in ruins" goes.

### 13d. §2c, The opening, and the first arrival in each world

> What a new player gets, once. No cutscene, and you can run past all of it. Reworked with james on 2026-12-31: more direct, people on the quay instead of a tour, a practice chest instead of a cookie, and more of it on screen.
>
> **In the hub, before the first run:**
>
> | When | What happens | What it is for |
> |---|---|---|
> | **Before you pick a class** | A chat window over the hub. Claude writes three short messages and sends a picture of a ruined build. Your answer is the button: *I'm on my way* | Somebody is griefing, the Keepers are silent, he can't fight and you can |
> | **The quay** | Claude, the mailman and the greeter are in the middle of it: every letter to the Keepers came back with a gray star, and the greeter saw "Claude" row past last night. Claude asks you to come with him to the gate | *"Somebody's using my name."* |
> | **The practice chest** | He puts one down and gives you its price. A card ticks off: open it, read an item, take both, see them stack | Chests, Tokens and items |
> | **The gate** | He takes his things back. One card with three pictures: two wools, the monument, the bell | The goal of every world |
> | **The start screen** (HUB §8) | *"Hi! Would you like to play a game?"* *"Are you sure?"* | |
>
> - **People talk in floating boxes over their heads,** like the panels in the worlds, and the chat keeps the lines.
> - **The chat window is ours:** the HUD's dark box with his star, his name and *ClaudeCraft* in its head. It is no copy of a real program's window. A click shows all of it, Escape answers too.
> - **It never blocks.** Walk off and he comes after you or lets it be. The chest can be left shut.
> - **Once for each player,** until the first win. A party hears the quay together, and everybody has their own chest and their own list. Whoever joins later is not held up by it.
> - **The workshop, the sign and the oak are no stops any more.** What he said there he says when you click him.
>
> **In the first run** three small cards come up once each, when they are needed: the shop, Claude's offer, the wool.
>
> **In each world, on your first arrival there:** the local by the way in runs up to him and says what "he" did. Four lines over their heads and in the chat, and it ends with what to do.
>
> | World | The local | Says | He |
> |---|---|---|---|
> | **The Terraces** (layer 1) | Porch | He locked the Opus up, and Porch held the door | Somebody is going about with his name |
> | **The Sandbox** (layer 2) | One | He ran past just now and didn't knock One over | Says a thing twice |
> | **The Frontier** (layer 2) | Whoever stands nearest | He rode out a minute ago | Loses a sentence halfway |
> | **Cold Storage** (layer 3) | Icicle | He only just left, and asked all about himself | The other voice answers for him |
> | **The Fine Print** (layer 3) | Preface | He left a page ago, and asked where Claude lives | The same |
>
> - **The local comes to you,** a second after you land. A way they can't walk they take in a puff.
> - **Walk away and it is over.** Thirteen blocks from the local, or a fight, ends it in the middle of a line. It counts as seen from the local's first word.
> - **Once for each player and each world.** In a party it plays when anybody is new there, and only the new ones get it in the chat.
> - **A new world needs** four lines in opening.json, two scenes with its Keeper in follower.json, and somebody by its way in, best a local with the id `greeter`. Game tests hold every world of the route to it.
> - Lines: `killclaude.opening.<world>.talk.<n>.<local|claude>`; `.you` at the end is said to the player, `.claude.off` is said with the wrong face. With no local near, or no Claude, he says `killclaude.opening.<world>.<n>` alone. The quay uses `killclaude.opening.quay.<n>.<who>`.
> - **To see it:** playground, board THE HUB and board WALKING CLAUDE.
>
> **In the hub, between runs,** he goes from door to door in the Old Town and asks the early Claudes whether they have seen anything weird (HUB_PEOPLE.md §7). They saw somebody gray whom they took for him. Old Man Mythos answers with a riddle about whose hand held the brush.
>
> **It must not give away what comes later.** Nobody names anybody, and nobody says that a Claude could be a fake. Only Old Man Mythos may hint that a signature proves nothing (§1b).

The table "What it sets up, and what pays it off" stays for the ending to pay off; its rows about the tour are rewritten with it.

**Other docs to follow:** HUD_AND_UI §2g (the lesson) and a new part for the cards, FOLLOWER (five lines, scenes), HUB_PEOPLE §7 and the mailman's row, PLAYGROUND (THE HUB), AI_DIRECTOR §6, CHANGELOG, ROADMAP.

## 14. The code, in slices

Each can be played by itself. The new speech boxes (package `talk`, another agent is on them) land first: every scene here is said through them.

| Slice | What you can try after it |
|---|---|
| **1. The chase** | New arrivals, five-line Keeper scenes, "ready to go on?" |
| **2. Message and quay** | The picture, the three of them talking |
| **3. Practice chest** | The chest, the checklist, the cookie gone |
| **4. Gate** | He takes it back, the goal card, click lines |
| **5. First-run cards** | Shop, offer, wool |

### Slice 1. The chase

- **Files:** `lang/en_us/opening.json`, `follower.json`, `between_layers.json`, `run.json`, `hub_claude.json`, `locals.json`, `director.json`, `tubes.json`, and `layers/frontier/claude.json`, which has that world's Keeper lines; `follower/WalkingClaude` (`greetKeeper`, `TALK`, `talking`); `run/Run` (`askKeeper`, `ending`); `ai/Director` (`noticed`, `KEEPER`), `ai/Act`, `ai/HubChat`.
- **New keys:** §8 to §11. All of `keeper.meets`, `.answers` and `.goes` go.
- **How:** `greetKeeper` picks scene a or b once and plays its keys in order. Every line goes through `talk/Talk.say`, which is being built now with the new speech boxes and says how long each one needs.
- **Risks:**
  - **After layer 3 there isn't enough time.** The run goes home 7 to 12 seconds after the win. Five lines take about 20, and he has to run there first. `Run.ending` must wait for the scene, with a limit (I'd say 30 seconds) in case he never arrives. `Run.stay` can't do it: it only works between layers.
  - After layers 1 and 2 the Keeper answers *"Give them a moment"* until the scene is over. That wait has to cover the longer scene too.
  - `Director.KEEPER` keeps the corner quiet for 110 ticks after each event, so it must be told of every line, or once for the whole scene.
  - The Sandbox and Frontier lines are written for layer 2, the other two worlds' for layer 3. STORY §4 plans to move Cold Storage to layer 2: it then needs the other clue.
- **Tests:** `FollowerGameTests` (every world of `Layers.ROUTE` has two scenes of five, in turns, at most 60 letters, no name), `OpeningGameTests` (asks for at least five lines today; four from now on), `HubHostGameTests`, `HubPeopleGameTests`. Robots: `KC_SELFTEST_ONLY=follower`, and `runRunSelfTest -Pwhole` for the time after layer 3.
- **Playground, WALKING CLAUDE:** *First time here* gets a choice of world. New: *A Keeper comes out*, with the world and scene A or B.

### Slice 2. Message and quay

- **Files:** `world/hub/opening/Opening` (the `Walk`), `Stop`, `Seen`, `client/MessageScreen`, `client/OpeningClient`; `world/tube/Mailman`; `world/hub/people/ResidentEntity` and `Quiet`; a picture at `textures/gui/opening/griefed.png`.
- **New keys:** §2 and §3. `opening.landing`, `sign`, `tables` and `yard` go.
- **How:** `Stop.ALL` becomes the quay and the gate. The lines go through `Talk.say`, one after the other. The greeter already stands a few blocks from where Claude waits. **The mailman has to be brought:** he rides from station to station, so `Mailman` needs a way to hold him on the quay and give him back to his round.
- **Risks:**
  - If the mailman's or greeter's body isn't there, Claude says `quay.alone.1`.
  - `Quiet` must count the scene as talk, or the two greet you in the middle of it. Neither should introduce himself to somebody he has just stood with.
  - A player who runs off: the same rule as today, he meets them at the gate.
  - A party: friends arrive one by one. It starts once somebody is free of the lobby's camera, and latecomers get the rest.
  - The picture must stay readable in the smallest window and must not push the button off.
- **Tests:** `OpeningGameTests`: every quay key has a speaker we know, no gaps, and both stops have ground. Robot: `runHubSelfTest -Pland=opening` and `opening_ahead`, with new pictures.
- **Playground, THE HUB:** *The opening* starts with the message as now. New: *The quay*, without the message.

### Slice 3. Practice chest

- **Files:** new `world/hub/opening/Practice` (server, a `Chests.Host`) and `client/PracticeCard`; `Lesson`, `client/LessonClient` and `lesson.json` go, with their calls in `client/hud/KcInventoryScreen` and `HubSelfTest`; `client/hud/HudLayout` (a part for the card).
- **New keys:** §4, in a new `practice.json`, but for Claude's three in `opening.json`.
- **How:** `Chests` already works outside a run: the playground has a host of its own. `price` is a small chest's on layer 1 (25), `roll` gives two Low Latency, `had` is kept for each player, `opened` and `took` tick off steps 1 and 3. Steps 2 and 4 only the client knows, so it reports them as today's lesson does.
- **Risks:**
  - **The chest must not stay in the saved island.** Put it down and take it away as what Claude builds is (`host/BuildingSite`), and clear the spot when the hub loads, in case of a crash.
  - **His things must not get into a run or stay in the hub.** They are taken at the gate, and also when a run starts, when somebody leaves, or when they change class. The Tokens too.
  - **Nobody can use it as a shop:** exactly the price, once for each player, and no unlock, statistic or achievement may count it. It sends no `RunEvent.Got`.
  - **Several players:** one block, and each has their own inside, their own Tokens and list. It goes when the last of them has gone to the gate.
  - Not checked yet: whether the purse shows on the HUD in the hub. The price on the lid reads better with it.
- **Tests:** a new `PracticeGameTests`: two players open it and both get two; one without Tokens is refused; nothing is left after the gate, after starting a run, after leaving, and after the hub was closed. Robot: `-Pland=opening` does all four steps with real keys.
- **Playground, THE HUB:** *Practice chest* replaces *The inventory*.

### Slice 4. Gate

- **Files:** `Opening`, `Stop`, new `client/GoalCard`, `hub_claude.json`, three small pictures in `textures/gui/opening/`.
- **New keys:** §5 and §6.
- **Risks:** the card must not open over the start screen or take the click meant for Claude. Whoever ran ahead gets the gate and the card without the quay, as now.
- **Tests:** the lines fit, and the card fits at every GUI scale (HUD_AND_UI §2w). Robot pictures at two window sizes.
- **Playground, THE HUB:** *The goal card*.

### Slice 5. First-run cards

- **Files:** new `world/hub/opening/FirstTimes` with a profile part; `client/PracticeCard`, shared; hooks where somebody first comes near a shop (`world/shop`), where an offer arrives (`client/hud/OfferHud`), and on `RunEvent.WoolTaken`.
- **New keys:** §7, in `practice.json`.
- **Risks:** never in a fight and never two at once. The offer's card must not cover the offer, which stands at the left edge. In a party only the one it is about sees it. Runs that don't count show none.
- **Tests:** each comes once, and none in a fight.
- **Playground, HUD:** one button for each card.

**After all five:** one whole first run by a robot (`runHubSelfTest -Pland=opening`, then `runRunSelfTest -Pwhole`), then a person who has never played it.
