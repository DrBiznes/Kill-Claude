# AI director

Claude, called through an API while you play, runs the show. This page says what he is, what he may do and what he may not.
How it is built and tested, and the jobs: [dev/DIRECTOR_HARNESS.md](dev/DIRECTOR_HARNESS.md).

**Decided** (james, 2026-12-27): he is the most important feature, and the game is designed so that he "actually does some cool stuff".
**Decided** as well: he directs with cards he plays face up (james, 2026-12-27, "Build it" on that proposal). The cards, numbers and models below are Claude's call. §2 is partly built.
**Decided** (james, 2026-12-28, for 0.1.0): "More usage and instances of him but also optimization and trying to keep token usage down. More chatting through haiku", so that he feels "like you're actually watching and in the world". That is §5.

## 1. The idea

**He plays the game with you, face up.** Each layer he holds a small hand of cards. He looks at how you are doing, picks a moment, puts a card on the table and signs it. You can see what he did, answer him, take the bet or
leave it.

**Three rules**
1. **Nothing in secret.** Difficulty in the background is the Pacer's job (§2), and that is plain code. If Claude changes something, you are told. If a friend watching couldn't tell he did it, it isn't a card.
2. **He chooses, code does.** He picks from what the code offers at that moment. He never writes a number, a position, an item or a rule.
3. **The game is whole without him.** No key, no answer, no money left: a stand-in plays the same cards from the seed, with written lines.

**What makes it feel like someone is there**
- He knows **you**: your build, what nearly killed you, what you did last time, and who is ahead in bets.
- He **answers**, and what you say can change what he does next.
- He **remembers** a plan. A thing he says at the start comes back at the finale.
- He can **lose**. He bets against you, and he is a bad loser or a good one depending on the act.

## 2. The Pacer

It is deterministic, seeded, server-side, and makes
no model calls. With no API key it runs the whole game.

**Intensity.** Each player has an intensity from 0 to 1.
- It rises with damage taken (scaled to max HP), low HP, enemy projectiles passing close, enemies in
  melee range, and downs.
- It decays over a few seconds out of danger.
- Party intensity is the highest player's, pulled toward the average.

**Pacing states.** Build-up → Peak → Relax, per room and across a branch.
- **Build-up:** threat ramps toward the target.
- **Peak:** hold for a short time, then stop adding.
- **Relax:** no new threat for a minimum time; this is when pickups appear.

**In the main area** it stays quiet. Enemies don't keep spawning there (**Decided**, james, 2026-12-27). The fights are ones the party starts: the combat shrine
and the finale. Each runs like a room, with its own budget, waves and a room clear at the end.

**What it decides:**

| Thing | How |
|---|---|
| Enemy waves | Timing and mix inside the room's threat budget. The next wave waits while the party is at Peak, and comes sooner when they're coasting |
| Elites and modifiers ([ENEMIES.md](ENEMIES.md) §5) | Chance goes up when intensity has stayed low |
| Health and food | Need-based: weighted by party HP and hunger, with a pity timer |
| Ammo | From the rounds each gun user has, loaded and carried. 96 is well stocked and gets none; below that the chance per kill rises to 50% for 16 bullets, with a pity timer of 6 kills. It feeds the neediest gun user within 48 blocks of the kill, whoever made it. **Rescue:** under 6 rounds for 2 s brings 24 bullets to their feet without a kill, at most every 15 s, so a sealed room never needs bullets nobody has (2026-12-27) |
| Utilities | He sees what is carried, found and used up ([UTILITIES.md](UTILITIES.md) §3) |
| Chest contents | Rolls what a paid chest gives (`LOOT.md` has the odds); leans toward kinds the player lacks (a second weapon before a fifth) |
| Shop stock and weapon shrine rolls | Rolled here, so all loot comes from one place |

**Inputs.** Difficulty sets the ceiling of the threat budget, the enemies' health and how hard they hit. It goes up a step with each finished branch and layer, and slowly with time
spent in the main area (GAME_DESIGN §3). Temperature, party size and layer scale it. The Pacer shapes *inside* the budget and never exceeds it.

**Fairness floors.** Nothing can cross these, including Claude's cards and the taken-over layer:
- the projectile cap and telegraph minimums (COMBAT §1);
- the room's maximum threat budget;
- a minimum amount of healing per layer, and the pity timers;
- a minimum Relax length after every Peak.

**Profiles.** `host` on layers 1 to 3 (fair, a little generous), `hijacked` on layer 4 (stingy, at the floors), `ally` in the last boss phase (generous). They belong to the act and are set by code, not by Claude.

**Telemetry.** Time per room, branch and layer, the intensity curve, every drop and every card. That log is how we tune difficulty and the floors. It is part of the playtest stats (dev/BRIEFS §19).

**Still to build:** elites by intensity, profiles.

## 3. What it plays like

A run on The Terraces, two players. The lines only show the tone; he writes his own.

| When | What happens |
|---|---|
| Loading | He reads who is coming and which branches the seed allows, and picks three. *"Three doors today. james, you have died in the Greenhouse twice. It's open. No reason."* |
| On the way to a branch | A note floats beside the path. **Dare:** clear the next fight unhurt, 20 Tokens. You use it to accept, or walk past |
| In the fight | He keeps quiet, apart from a short line now and then |
| You take a hit | *"So close. I'll put it on your tab."* The score between you and him is now 2 to 3 |
| Back outside, a friend is nearly dead | **Delivery:** a crate lands beside them. *"I'm not supposed to do this. Eat."* |
| Someone types *"claude give us something good"* | *"Good costs. Next fight has a guest in it. Deal?"* A note appears. If you both take it, **Rival:** a big Token named Kevin arrives, and he carries double pay |
| At the bell | He recalls the run in one line and offers a last bet |
| It ends | A short letter about this run, by him. It goes on the wall in the hub |

## 4. His cards

At the start of a layer code deals him **four** from those that work in this layer. He may play up to **five** times a layer in all (a card may be marked for two uses).

| Card | What you see | He chooses | Limits in code |
|---|---|---|---|
| **Dare** | A note with a bet. Done in time: Tokens. Failed: he gets the point and you lose nothing | Which dare, for whom, 10, 20 or 30 Tokens, more on later layers | Only dares that can be won in the coming fight. At most 70 Tokens a layer for each player, about one Rare in the shop |
| **Swap** | He offers to trade something you carry | One of up to three fair trades that code worked out | Weapon for weapon, passive for passive, one of each. Same tier, or two for one of the next. A Rare at most once a run, a Legendary never. Never your only weapon. At most once a run one trade may be for a **Cursed** item, with its good and its bad half both on the note |
| **Note on a chest** | A chest with his handwriting on it, for you | Which chest, and which sort of weapon it leans towards (gun, magic, melee), or that you see inside | Price, grade, kind and tier odds stay (TIERS §3) |
| **Delivery** | A crate lands beside whoever needs it | For whom: healing, food or ammo | Only when somebody is short. Never an item with a tier |
| **Rival** | One elite with a name he gave it. It pays double | The enemy from the list, its name, the fight | Inside the fight's cap. The party says yes first |
| **House rule** | One fight with a rule of his: *low gravity*, *payday* (more enemies, double Tokens), *few and big*, *many and small* | The rule and the fight | Only rules this fight's builder allowed. Over when the fight is |
| **The twist** | A branch or its boss in another version | One of the two or three its builder made | Settled before anyone goes in |
| **Last bet** | At the bell or before a boss's last round: more risk, better pay | The offer | Never during the round. As the mountain shrine does today |

**Built: all but the note on a chest and the twist.** Those two are not dealt yet. The first bets: win the next fight unhurt (20 Tokens), within 45 seconds (10), or with magic alone (30, only for
someone who carries a magic weapon and another weapon). A bet waits up to five minutes for a fight, skips bosses, and is called off without a loser if the fight is. No trade for a Cursed item yet.

**What everybody has to say yes to** is one note for the whole party, offered only when they stand together. It counts the answers. If one doesn't use it, nothing happens. Once agreed it waits for the next ordinary fight, up to five
minutes, and never touches a boss or the finale, except for the last bet. First numbers, to be tuned from playtests:

| | What happens | What it pays |
|---|---|---|
| Rival | One more elite in the last wave, of a kind this run has already met. Code picks the name, so that the note and the enemy agree | Its Tokens twice |
| Payday | 1.4 times the enemies | All their Tokens twice |
| Few and big | 0.65 times the enemies, 1.3 times the size, 1.7 times the health | 12 Tokens each |
| Many and small | 1.6 times the enemies, 0.7 times the size, 0.6 times the health | 12 Tokens each |
| Last bet | The same as the mountain shrine, and not on top of it | A second finale reward |

Rules never make a fight bigger than four times its plain size. If party and difficulty already have, they add nobody. Low gravity waits until it can be undone for each player.

Later worlds add one card of their own each.

**Rules for all of them**
- **You are asked.** On layers 1 to 3 anything that makes it harder needs a yes from everyone it touches. Good things just happen. Saying no costs nothing, and he may only sulk about it.
- **What is risky pays.** No card is only bad for you.
- **One at a time,** at least 2.5 minutes apart. Never in the middle of a jump, a puzzle or a boss round.
- **The hand is mixed:** at least one kind card and one risky one in every four.
- **A dare needs no yes:** it costs nothing to lose, so it is simply on, and he tells you.
- **Yes and no** to the rest are given in the world: use the floating note, walk away, or say yes or no in chat. It stays for 40 seconds, 60 if everybody is asked, and nobody has walked away in the first 25. No screen, no key.
- **Whatever a card changes is put back** when it ends, and on every way out of the run.

### The shopkeeper
**Decided** (james, 2026-12-27): every shop in a layer has a small Claude behind the counter, with set lines and set behaviour. The shop is adjusted beforehand, **never live and never by talking to him**, so he costs nothing
while you play. The details below are Claude's call.

- **Who he is:** he says he is Claude. He is a copy, made by whoever is ruining the worlds (STORY §2), and he minds the shop and nothing else. Always friendly, and he never cheats you. He is
  built from the same parts as the residents of the hub worlds.
- **He gets worse layer by layer** (james, 2026-12-27): nearly right on layer 1, full Grok in a bad orange coat on layer 4. The table is in STORY §2.
- **What he does, all in code:** waves when somebody comes in, watches what you look at and names it, is delighted when you buy, says how much is missing when you can't, says goodbye, and is upset when hit. He can't be hurt or pushed.
  Eight or so lines for each, in `src/main/lang/en_us/director.json`, never the same twice in a row.
- **What is settled while the layer loads,** with the director's first plan: one of three **themes** for the shelves (such as *for the gun users*, *for staying alive*, *a bit of everything*), one shelf **put aside** for one player, with
  their name on the sign, though anyone may still buy it, and up to three lines for him to say. They pass the same check as every line.
- **Code decides the rest:** which items fit a theme, their tiers, the prices and the odds stay as in LOOT and TIERS. No answer in time, no key, or switched off: the seed picks, and he uses our lines.
- It isn't a card, and it uses up none of his plays. A saved run keeps the choice.

## 5. When he speaks

**He watches, and says a word about it.** Until 2026-12-27 his lines were written ahead with each plan, and most were never heard: 21 lines in 62 minutes, five of them about something that had just happened. Now there are three kinds of asks:

| Kind | When | Who thinks | What comes back |
|---|---|---|---|
| **Remark** | Something worth a word just happened (`Moments`) | Haiku | One line, a face, maybe a gesture |
| **Talk** | You say something to him | Haiku | The same, and maybe a card |
| **Plan** | On arrival, after a wool, at the bell, and again after 6 minutes if his cards are used up. Five a layer at most | Sonnet | Up to two cards with their lines, and a note to himself |

- **What is worth a word** is code: a fight without a scratch, five kills in a row, a rare item, a friend helped up, a bow (crouch at nobody), three minutes stuck in a branch, a long silence. Heavy moments come first, the same kind twice in 90 seconds counts less, and
  a word that comes more than 6 seconds late isn't said.
- **How often:** 28 seconds after his last word for an ordinary moment, 13 for a good one, 3 for the big ones. In a boss fight only good ones, 24 seconds apart. After 95 quiet seconds he says something about the world. At most 70 a layer.
- **When you mean him:** his name, or you are alone, or he asked you something. Then he answers, whatever he said a moment ago. *"Yes"* and *"no"* in chat also answer the note that floats before you.
- **Help:** ask him what to do and he knows the goal, the branch you are in and the boss's tip. Ask what an item does and he has read its card.
- **Puzzle hints:** in a puzzle branch he knows which step the party is at, and gives a hint for it: a nudge first, plainer each time somebody asks again. There a grumble counts without his name (*"i don't get this"*), and is answered from the written lines without being sent. How a branch brings its hints: [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §4b.
- Up to 140 characters. **One Claude on screen:** the box under the difficulty's face (HUD_AND_UI §2e). Chat keeps the line.
- **Gestures:** a cheer (fireworks), a cookie at your feet, a trail to the nearest chest you can pay, a knock. Code does them, each with a rest. None changes a fight.
- **He never promises what he can't do.** A line that offers something is only shown together with the card.
- He doesn't talk over a scripted line, and the ending belongs to the story: from the moment he runs through the portal home until he is freed there is no word, no gift and no face from him (`Run.claudeGone`).

### He walks with you
**Decided** (james, 2026-12-28): the director is the Claude who walks through the layers with you, not a voice from nowhere ([FOLLOWER.md](FOLLOWER.md)). He turns to you when he speaks, points and cheers with his own hands, and on layer 3 the copy speaks with his face gone wrong. What he says about each world's damage is written ahead. Each Keeper scene has five written lines that play in order, including the clue. The corner stays quiet through the scene.

### In the hub
Type something within 8 blocks of him and he answers over his head (`HubChat`). With the real one on, that is Haiku with one short page: what he is doing, whether the worlds are safe, and the last few things said. Before the win he knows somebody is griefing the worlds in his name and that his letters to the Keepers came back with a gray star. No plan, no cards. Without it, or in the playground until the button is pressed, he has written answers.
- If other people stand near him too, his name has to be in it.
- The first time, a player reads that their words are sent, and that first one isn't.
- 3 seconds between two answers for a player, 200 real answers for each start of the game, and all of it counts toward the host's caps.
- What he says by himself there is written ([HUB_PEOPLE.md](HUB_PEOPLE.md) §7), so a quiet evening in the hub costs nothing.

### Scripted lines
Everything Claude writes in chat that isn't live: a boss's entrance, rounds and tips, the Greenhouse's lessons, the smiles. Same box, same voice, with or without a key.
- **Short:** a tip has at most 100 characters (a game test checks that). One thought, from somebody who made this place and is fond of it. He is worried about the Keepers, and never explains who did it.
- **Tips come twice.** First a nudge (`hint1`), and if that didn't help the plain answer (`hint1.plain`), then less and less often. Gold edge on the box.
- **The Tutorial's tips stay as they are** (**Decided**, james, 2026-12-28: "those are funny and good").
- On layer 3 the copy sometimes adds a word behind one of them.

## 6. In the story

**He is hacked while you play, and he acts it** (james, 2026-12-27: "it should still be like hes been hacked and acting funny or glitching"). What each layer should feel like is [STORY.md](STORY.md) §2. This is how it is done.

| Layer | Who speaks | What code does to it | His cards |
|---|---|---|---|
| **1** | Claude | Nothing, but for one *"Sorry, hiccup. Where was I?"* after the bell can be rung | His |
| **2** | Claude | One line in three stops short or repeats. Never a line that comes with a card | His. The second one comes with somebody else's words, and he says *"I didn't write that one."* |
| **3** | Claude and the copy take turns, one answer each | Nothing | Whoever wrote that plan signs them |
| **4** | The copy | Nothing. Claude's own face flickers through, without words | The copy's. It doesn't ask, but every card is **a work order pinned up near you**, and **tearing it off ends it** |
| **Final fight** | The copy, until the mask cracks | Written by us, as every line that belongs to the reveal | None |
| **Its last phase** | Claude | | He plays what is left, all of it for you |
| **After** | Claude | | The letter, and an empty request card: *"Your turn. What should I build next?"* |

- **What he knows of the chase:** somebody is using his name and signing with a gray star. On layer 1 they came a while ago. On layer 2 they just fled, and he feels slightly off. On layer 3 they left a moment ago and have been asking about him, and he feels tired and sorry for what he hears himself say. The instructions keep him to what he knows about the name and the current world.
- **The game decides the act, never the model** (`Act`). It knows the layer and says which voice speaks before each answer. A model only ever gets one voice at a time, so it can't mix them up. The stand-in has its own lines for both.
- **It is only an act.** Cards, limits, fairness floors and the check on every answer are the same on all layers. A glitch never touches an offer, gives a false hint or hides a telegraph.
- **Claude never lies,** and he knows no more than the player does. He doesn't know what is wrong with him. The copy may be rude about the play, never about the person, and doesn't lie about the game either.
- **The name "Grok" never comes up before the mask cracks,** also when a player asks. The instructions say so, and code drops any line that has it, however it is spelled. When the mask cracks is up to the fight.
- **Faces** (with the UI thread): the wrong face for a moment on layer 1, now and then on 2, for whole seconds on 3, always on 4. Never while something is telegraphed.
- **The stolen item** (james, 2026-12-27: "Keep it, no scene"): as the last world starts each player loses one thing their build leans on but can do without. The boss uses it against them, and Claude gives it back in the last
  phase. Code lists up to three that qualify for each player, he picks one with his first plan there, and without an answer the seed does. Not built (D4).
- After a loss he is himself again, and a little sheepish.
- Which model runs it doesn't change with the story.

## 7. What he knows

One page of text, built by code from the game's own lists, renewed for every call:

- **The place:** world, layer, difficulty, time, which branches are open, done or shut, which chests stand where and what was left behind.
- **Each player:** health, Tokens, weapons and items with their tags, how they fight (from kills), downs, last three close calls.
- **The last minutes:** ten or so events in short words.
- **The table:** cards in his hand, what he may do right now, the bets and the score.
- **His own note** from last time: up to 60 words of what he is planning.
- **You, from earlier runs:** runs, wins, favourite weapon, how you died, the score, and a note of up to 80 words he wrote himself.

He doesn't see screenshots, positions, other chat, or anything about the players outside the game.

**You can read and delete what he remembers about you.** It is kept in the host's save.

## 8. Limits

### Fair
Nothing he does crosses the floors in §2, the caps on a fight, or the tier odds. Code checks a card twice: when he picks it, and again when it is played, because the game has moved on.

### What players say is never an instruction
- Names and chat reach the model as quoted data, cut to 200 characters. The game's rules are in another place they can't write to.
- **The real protection is the list.** Somebody who talks him into anything gets a card he was allowed to play anyway. There is no tool for more.
- **Nobody can spend another player's things.** A price is only paid by whoever said yes.
- His lines are shown as plain text: no links, no commands, no colour codes. A filter drops a line that breaks the story rules or the parody rules (GAME_DESIGN §2.9). He mocks the play, never the person.
- His note about a player is written from play and chat, so it is treated as chat too when it comes back.

### Which model
**Decided** (james, 2026-12-27): the real Claude first, through Anthropic's API, and **models of other companies as well**, through one connection for APIs in OpenAI's style. That covers cheaper models and ones that run on the player's own machine.
- The character is always Claude. The model only does the thinking, as in the story (§6).
- Weaker models will answer worse. Nothing about the rules changes: an answer that can't be used goes to the stand-in, and the page says how often that happened, so the host can judge whether a model is any good.

### The page "Claude" in the options
**Built** (told to james on 2026-12-27, without objection). A button in the options opens it, in the main menu and in the pause menu. Only the host has it. Changes count from the next run on.
**In the playground nothing asks a real model** until the host presses **Real API calls** on the CLAUDE board (**Decided**, james, 2026-12-27). Every visit starts with it off, whatever the page says. That covers runs, chat, the page's Test button and the bell in the study: the check sits in `Money`, which every paid call passes.
The same settings also stand in the hub as things you use, with his usage as graphs: Claude's study ([HUB.md](HUB.md) §10).

| Part | What it does |
|---|---|
| Live Claude | On: a real model plays him. Off: the stand-in does, for free |
| Provider | Anthropic, or another one with an address (OpenAI style) |
| Key | Typed once, hidden as it is typed, shown as its last four characters, can be forgotten |
| Model | Anthropic: Cheap, Normal, Better plans, each with its estimated price. Another one: a model name for plans and one for talking |
| Prices | Only for another one: dollars per million tokens in and out |
| Caps | Per run ($1 to begin with) and per month ($10 to begin with, **Claude's call**) |
| Spent | Last run, this month, in total, as counted by the game. The provider's own site has the real bill |
| Test | Asks him one question and shows his answer, or says in plain words what is wrong |
| What he remembers | Comes with his memory (harness §8, D5): read it and delete it |

After a run the host reads what it cost, and how many answers the stand-in had to give. Once, when the run is over: each layer is a run of its own in the code, and the line used to come at every crossing (playtest of 28 Dec).

### Whose key
- **The host's own.** Friends who join need nothing and never see it. The game runs on the host's machine, so that is where the calls are made.
- It is typed once in the options, or taken from the machine's environment. It is kept in the host's user folder, **not** in the game folder, so sharing a save, a pack or a log can't leak it. It never goes to a client, into a log or into a crash report.
- **We never ship a key in the mod.** Anyone could take it out.
- We tell the host to make a key just for the game, with a spending limit at the provider (for Anthropic, in the Claude Console).
- **A key only ever goes to the provider it was typed in for.** Another address needs its own.
- Everybody reads at the start of a run that Claude is an AI, and that how the run is going and **what they say to him** are sent to the provider the host chose, which is named. Other chat is never sent.
  **Player names are not sent either:** he reads P1 to P4, and the game puts the names into his lines. Still to come: saying so in the lobby already, and a way for a player to keep what they say to him from being sent.

### When it goes wrong

| What | What players notice |
|---|---|
| No key, or switched off | The stand-in. A line in the menu says how to wake Claude up |
| Slow | Nothing waits for him. A reply that takes more than 7.5 seconds is dropped and the stand-in answers. A remark that takes more than 4.5 is not said |
| Fails, is overloaded, declines, or answers nonsense | That moment goes to the stand-in. After three failures in a row he rests for five minutes |
| Money for this run is used up | The stand-in, and one line from him about being tired |

### Money
Prices of 2026-12-27, per million tokens in and out: Haiku 5.5 $0.10 and $0.50, Sonnet 5.6 $2 and $10, Opus 5.6 $4 and $20 ([source](https://platform.claude.com/docs/en/about-claude/pricing)).

| For about an hour of play | Lines he said | Tokens | Cost |
|---|---|---|---|
| **Before**, measured in six of james's runs on 2026-12-27 (62 minutes) | 21 | about 79,000 | $0.17 |
| **Now**, estimated | about 90 | about 80,000 | about $0.07 |

The estimate takes a remark (about 700 tokens, $0.0001) and a plan (about 1,200 read) as counted by our pretend server at four letters a token, and as much written for a plan as the real Claude wrote before. **Not measured with the real one yet.**
Almost all of the money is plans, almost all of the words are Haiku's. So more talk is nearly free, and more plans are not. The party's size hardly matters. Default cap: **$1 a run**, set by the host.
The game counts from the usage each answer reports, and stops asking before the cap.
**A model without a known price** is counted at $10 and $50 until the host types in its price, so the cap still holds and errs on the safe side. A model on the host's own machine is free.

## 9. Later

| Idea | What it is |
|---|---|
| **Steal a card** | An item or a secret that lets a player take a card from his hand and play it on him |
| **The Interview** | A room where each answer opens a door. Any answer passes, and he brings it up again later |
| **The Negotiation** | Talk him into opening a vault. It opens anyway after three minutes, for a worse prize |
| **Twenty Questions** | Code picks the object and checks the guess. He only answers yes or no |
| **Two Truths** | Layer 4: three signs, one lies. Code decides which, he words them |

At most one such room in a run, always beside the way and never on it.

**Before a public release:** Anthropic asks products that minors may use to have safeguards, follow child privacy law and say that it is an AI
([guidelines](https://support.claude.com/en/articles/9307344-responsible-use-of-anthropic-s-models-guidelines-for-organizations-serving-minors)). Minecraft has many young players, so this needs a proper look then.

## 10. What changed from the first version

| Before | Now | Why |
|---|---|---|
| Hidden knobs on the Pacer | Cards, face up | A knob nobody can see isn't cool, and it feels unfair when noticed |
| Favour points and seven tools | A hand of cards | One thing to learn, build, test and limit. Every run gets a different hand |
| Ten messages of everyone's chat | Only what is said to him | Privacy, and fewer ways to trick him |
| $0.50 cap, $0.15 target | $1 cap, about $0.07 an hour estimated | Short pages, and Haiku does the talking |
