# The Frontier: its two games and its last boss, as built

The design is [README.md](README.md) §4 and §5. This page says where the build differs from it, why, and what was checked. Everything here is **Claude's call** unless it says james. Numbers are in `Derby`, `Course`, `FewShot` and `ExpressEntity`.

## The Derby

- **The horse is Minecraft's own** (**Decided**, james, 2026-12-28), drawn by the vanilla renderer. Odds-On keeps his clockwork horse.
- **The steeplechase has four fences and the water, and none nearer than 16 blocks to the one before.** A horse at a gallop is in the air for about eleven blocks and needs half a second to gather for the next jump. The first build had two fences 9 apart and water 11 after a fence, and the robot ran into the second fence and waded the water on every lap: it lost by 11 seconds. Two fences stand in the infield for good. Two more go up across the track itself for heat 2 only (`Course.TRACK_FENCES`), where nobody can go round them.
- **Odds-On hops fences slowly.** He used to glide through them at full pace. Now his horse gathers itself at every fence and at the water (`Derby.HOP`), about a third of a second lost at each, so a rider who jumps well gains on him there. This is the honest half of "he cheats where you can see it coming".
- **A lost heat makes him 3% slower, down to 24%** (README: 12%). Eight lost heats, so that nobody is stuck at a wool for good.
- **He is the way in** (**Decided**, james, 2026-12-29: "just starting by using a button is also lame it should be through a local or through odds on himself"). The Derby's button and sign are gone. Between heats Odds-On waits on his horse in front of the ranch gate (`Derby.host`). A right click on him or his horse and he says what is next, in words that stand beside him; a second right click within twelve seconds takes him up on it and the count runs. Once heat 3 is won and he is not beaten, he offers the showdown instead. Few-Shot has the same in The Barker, who keeps a booth just behind the counter between rounds (`FewShot.host`) and goes to his stage for round 3.
- **The carrot is the sprint key** (**Decided**, james, 2026-12-29: a slot kept free for carrots "is kinda annoying", "built into a movement key"). The horse carries the six carrots (`FrontierHorse.carrots`), one grows back every five seconds, and the count and the key's name stand over the hotbar while you ride. So the sprint key no longer means gallop: a ridden horse always gallops, as Epona does. The same horse and the same key everywhere in The Frontier, not only in the race. The carrot item is left as the picture.
- **Hoops show the way** (**Decided**, james, 2026-12-29: "hoops like in gta that show you where to go"). A ring of gold stands across the line every 42 blocks (`Hoops`), glowing so that the next is seen through a rock. Your own next hoop sparkles green for you alone and chimes as you ride through. Nothing depends on them: the line is what counts, so a hoop missed costs nothing. **Where the last heat crosses itself,** at the ranch's gate, a hoop stands in the gate each time through, and the hoops within 50 blocks of it stand only while a rider is coming up to them: nobody going out sees a ring of the way home, or the other way about (james, 2026-12-30).
- **Odds-On faces the way he rides.** GeckoLib turns only what lives, and tin does not, so he slid sideways round every bend. `TinRenderer` now turns him and his horse; the gallery's machines stay as they were placed.
- **He is a sore loser: the showdown** (james, 2026-12-29: "he bumps you off your horse after mad you won and you fight him, or fight him while riding your horses"). **Claude's call:** on horseback, because it works alike with every weapon and uses what the race taught. Winning heat 3 no longer wins the branch. He shuts the gate, the infield's rails and the bales go down, and he charges: a second of warning with his line drawn red on the ground, fixed a third of a second before he goes. Whoever is in it is thrown off their horse and loses two hearts. After a charge he is out of breath and smokes for three and a half seconds, and a horse that is fed a carrot and ridden into him then is a hit. Three hits and one more for each rider, six at most. Each hit shortens his warning, and from the second on he charges twice before he smokes. Beaten, the branch is won. If the party leaves or dies, heat 3's button goes straight back to him (`Derby.owed`). He is tin and not a boss of docs/BOSSES.md: no three rounds, no health bar, no weapon touches him. A real boss needs a model with a boss's animations, which is a brief for the Blockbench thread if james wants more of him.
- **Everybody's place is on your own screen.** The line over the hotbar shows your place, the time, your gap to Odds-On, and in a party each other rider with the blocks they are ahead of you or behind (james: "track scores between players in coop to so they can compete"). The chalk board in the infield lists everybody in order as before.

| Checked | How |
|---|---|
| A plain rider wins every heat | The robot holds forward, looks nine blocks up the line, eats a carrot every three seconds and jumps the fences. It uses none of the tricks (no pull from his rocket, no bale jumped, no second barn door). Inside a real run it was home after 36.9 s, 51.0 s and 51.5 s, where Odds-On needs about 41, 56 and 57. In the playground, on a slower client, it won by one to two seconds |
| The showdown can be won | 2026-12-29: the playground robot rode out of his line each time and beat him without being thrown. It knows where his line is from the game itself, so this says the fight ends, not how hard it is |
| Not checked | No person has ridden the hoops, the sprint-key carrot or the showdown, and nobody has fought him in a party. His numbers (`Derby.CHARGE` and beside it) are first guesses. The overheating rocket of README §5b is not built, nor are the two Tokens in the Windows |

## Few-Shot

A western carnival gallery (james, 2026-12-30: "the shooting gallery should be much better with background settings and different target types that are appropriate for the settings that change between rounds"). How is **Claude's call**.

You shoot from a counter, over a dark pit with hay and barrels, through a striped proscenium with a row of bulbs and drawn red curtains. The board with the scores hangs over the arch. Behind it is a stage with a set for each round. **Between rounds the curtain comes down, the set is changed behind it and it goes up again** (about two seconds, in `Sets`), so the change is something you see. It happens as soon as the next round to shoot changes, while you still stand at the counter.

| Round | The set | Targets, and what each does | Mark |
|---|---|---|---|
| **1. The back bar** | A saloon at evening: the back bar with its mirror and BAR in lamps, lit windows, wheels of lamps, a piano and casks | **Bottles** stand on three shelves, 20, 30 and 50 by height; the barkeep restocks every 15 s. **Tin cans** slide down the bar from either end, 10, and one in the air is 30. A **golden bottle** is thrown over the bar twice, 150 | 1,000 |
| **2. The rail line** | Noon in the desert: a sun, banded buttes, saguaros, a water tower, a wind pump, a trestle and boulders | A **train** crosses the trestle with riders: bandits 40, townsfolk -100. Every second train pulls **dynamite** that takes everybody aboard with it, the townsfolk too, so count who rides first. The third pulls a **strongbox**, 150. **Bandits and townsfolk** rise behind the boulders for a second or so; a bandit behind a townsperson is 80 if you wait. **Tumbleweed** bounces across, 60. A red car or a red bar under somebody means shoot, a white one means spare | 2,200 |
| **3. The camp** | Night: a moon and stars, black hills and pines, two lit tents, a covered wagon and the fire | **The Barker** on his rail, as in README §5a (his parts 60, his cabinet 300), and six **lanterns** swaying on a rope, 20, which keep a streak alive while he thinks | 2,000 |

It gets harder as it goes: round 1 asks only for a steady hand, round 2 for looking before you shoot and leading a moving target, round 3 shoots back. The Pea Shooter fires where you aim with no drop, so every target is fair with it.

- **Targets the game moves** are tin (`TinEntity`), or one of Minecraft's blocks or items shown as it is (lanterns, dead bush, the train's cars, a honey bottle for the golden one). The flat tin people turn to face the counter, and bottles and cans are drawn a size up (`TinRenderer`). The duck models are not used any more.
- **The stage is close to the counter,** so the set fills the view and a target is about one and a half times as big to the eye as in the first cut. The marks were 1,400, 3,200 and 3,000 until james found the branch too hard to finish (2027-01-01); all three came down by about 30%, and the scores at which the Barker speeds up and opens his cabinet came down with them.
- **Every set writes the whole stage,** so nothing of one is left in the next. A test walks a line from each of four places at the counter to where targets come up and fails a set that hides them.
- **The music** is a rag of our own, [SOUND.md](../../SOUND.md) §3e. In a run it plays from the count to the bell; on the playground's walk too.
- **To look at it:** the playground's page for The Frontier has a button for each round (its set, and the rag); the MUSIC plot's *Barker* plays the rag by itself.

- **A round missed lowers its mark by 5%, down to half** (README: down to 75%). Worked out shot by shot: somebody who hits seven shots in ten passes the Barker's lowest mark, then 2,250, only one try in three, and at six in ten almost never. A branch that can't be lost by dying must not be one you can't finish.
- **The Barker's targets** are where the model draws them (measured in the game, `TinRenderer`), a little wider than the tin (0.75), and can be hit from a fifth of their second of warning.
- **Nobody fires a thirty-first shot.**
- **Everybody's score is on your own screen:** your score, the mark, your streak, your shots, and in a party each other shooter's score, the best first. The board on the far wall lists everybody as before.

| Checked | How |
|---|---|
| Every mark can be reached | A sure shot makes 3,980 against 1,200, 5,540 against 2,000, and reaches 3,000 with 13 shots left. Inside a real run, with the real gun, the robot made 4,660, 6,040 and 4,080 |
| Two shooters have a score each | Game test `twoShootersHaveAScoreEach`: the board lists both with the better first, and each screen names the other |
| Not checked | No person has shot it, seen the sets or the curtain at play, or heard the rag. Two real clients have not been seen side by side |

- **The Pea Shooter takes nothing away.** What you hold when a round starts is kept with you (in the player's own saved data) while the gun is in its place, and comes back to the same slot when the round ends, when you leave the land, die or disconnect, and at your next login if the game stopped under you. Until 0.2.1 it was moved to the first free slot, and with every slot full the weapon was lost. `theLentGunCostsNoWeapon` holds it.

## The Express

**Asked for** (james, after 0.2.3): "pretty good but the wall mechanic should be improved more variation and complexity between the three phases the challenge should be running between the levers to change the track direction while dodging the bullet hell and enemies so its almost there but i think a few more enemies and a bit more bullet hell and a bit more of the wall changing". Until 0.2.4 the buffer stood still for two rounds, so the fight was won from one lever. Now it moves in every round, each in its own way. The rest of the fight is as it was.

**Two signs, the same in every round.** Gold under a lever: the buffer stands on that track now. The shunter's lamp at a track's end, and its glow under that track's lever: the buffer goes there next. A lever turns the table to its own track, at any time but while the engine runs.

| Round | The table | The buffer | What you do |
|---|---|---|---|
| **1** | Still, unless you turn it | Goes to another track **each time the engine has run into it.** The lamp lights at the crash and the buffer moves when the engine gets up, 8 s later. Any of the three other tracks | Throw the gold lever, hit it while it is down, then go to the lamp's lever. About 14 s for that walk |
| **2** | The engine turns it a quarter after every attack, never onto the buffer's own track, and its whistle throws the levers back | Rolls **one track on, with the clock, between every two charges:** the lamp lights when a charge is over, and the buffer moves after the engine's next attack, about 5 s later | Be at the gold lever when the white strip shows, and throw it then. It is a different lever every time. About 11 s from the move to the strip |
| **3** | As round 2 | **One buffer only dents it.** It goes through, the spare stands at the lamp at once, and the engine comes straight back for a second charge: 8.5 s from the crash until it leaves. That crash opens it. The lamp is always lit, a quarter to one side or the other, and the buffer also goes there after a run into a shed | Throw the gold lever, then run a quarter of the yard to the lever that glows, and throw that one |

- **Why these three.** Round 1 teaches the two signs with all the time in the world. Round 2 is about the moment: a lever thrown early is turned away again. Round 3 is the run itself, with the clock on it. A quarter of the rim is 30 blocks, 5.5 s at a sprint, so 8.5 s leaves 3 s to see it and to dodge. The spare is never across the table: that is 43 blocks through the engine's steam.
- **Nothing is won by waiting.** Left alone in rounds 2 and 3 it never runs into the buffer: it turns past that track, and if the buffer is set down where the table points, it turns the table on (`expressLeftAloneNeverFindsTheBuffer`).
- **A dent is kept.** If the second charge of round 3 goes into a shed, the next crash still opens it.
- **Health 110 a round, against 160 for the other last bosses,** because it only opens after a charge into the buffer, which is every third thing it does. Its damage (charge 6, steam 4, cinders 3) is the README's, and its charge is as fast as the Thermostat's run (26 blocks a second), with two seconds of warning.
- **More coals by round:** three, four, five at once. In a party none is thrown at whoever stands nearest the gold lever, and one that is thrown at nobody never falls on that lever. The README wanted the charge "aimed at whoever is furthest from a lever", but the charge can only go where the table points, which is the whole fight. So the thing that is aimed spares the lever instead: somebody is always free to throw it.
- **Sparks off the rail, from round 2.** While it runs, shots leave the rail to both sides, 3 each, every fifth of a second in round 2 and a little oftener in round 3. Only over the middle of the table, between 3 and 13 blocks out, so none reaches whoever stands at a lever (21 out). The charge's white strip is their warning.
- **Its bullet hell is its own** (`ExpressEntity.barrageKit`): the gate first, a wall that goes round like its own, then fans, the spiral and rings, with 0.75 of the usual rest. Until 0.2.4 it had the three its name happened to give it, at the usual rest. The shots die about 19 blocks out and the levers stand at 21.6, so a lever is a place to breathe and the way between two levers is not: the straight line passes 15 from the middle.
- **Its crew.** When round 2 begins, a Token and one more for each player climb down by the track across from the buffer (it was one, or two for a party). When round 3 begins, the same again up to that number, and a Deadlock with them, two for three players or more. From round 2 every run into a shed brings one Token back, while fewer of its own are about than the party and one in round 2, and two in round 3. The fight's ordinary helpers come on top as for every boss (`BossBattle`). All of its own go when it is freed, and when the fight is lost.
- **Freed, it turns to whoever freed it,** and the Keeper climbs out on their side.
- **It has a seat for the way home** (`Machine.EXPRESS`, and a button on the playground's BE A GUARDIAN plot).
- **The block locomotive leaves the line when the fight starts** (the town's stage `engine_gone`).
- **Its film is its own:** along the rail at it, up its plough to the stack, then dead ahead.
- **For a party** nothing changes but the numbers: four players can stand at four levers, and then it is the moment that counts, the whistle, and who runs for the spare. Its health is +60% a player as for every boss.
- **The director** sees it as before: one boss, three rounds, its hint for the round as advice (`BossBattle.advice`). The hints say the two signs.
- **Playground:** The Frontier's plot has the last boss's button for round 1, and "The Express: round 2" and "round 3", which start the same fight with the earlier rounds lost.

| Checked | How |
|---|---|
| The rules of each round | Game tests, on a floor that only exists on paper: `expressBufferMovesAfterACrash` (round 1), `expressLeftAloneNeverFindsTheBuffer` (rounds 2 and 3: the buffer only goes where the lamp stood, a track on in round 2 and never across in round 3), `expressTakesTwoBuffersInRoundThree` (the first crash does not open it, the second charge leaves 170 ticks later, two Tokens and a Deadlock came and are gone afterwards), and `expressRunsIntoTheBuffer` as before, through all three rounds. Four times over, 2026-12-30 |
| The fight in its own yard | `./gradlew runRunSelfTest -Pboss=final/express`, once, 2026-12-30: the robot threw the real levers with real clicks, was through in 37 s with four crashes, two of them in round 3, and nothing of the buffer, lamp, rails or crew was left. It hits so hard that each round ended at its first opening, so it never saw the buffer roll on in round 2: only the game tests have |
| Not checked | No person has fought it since the change, alone or in a party. The 8.5 s of round 3, the sparks and the crew's numbers are first guesses. Nobody has seen whether the lamp's glow under a lever is read at a glance |

## What both games share

| | |
|---|---|
| **Their starters come in with a film** | Odds-On at a run's first heat and the Barker at its first round 3 have a boss's intro and name card, though they are tin and not bosses. Anything that implements `camera/Filmed` can have one: `Films.enters(entity, players)`, a storyboard in `Storyboards` under its `filmId()`, a line `killclaude.boss.<id>.sub`. The count runs 110 ticks longer that once, so the card is gone before "3". Space skips it for yourself. |
| **Heat 3's shut gate** | When Odds-On is home first he shuts the gate (`Derby.shutGate`). A hay cart stands against the outside of the fence five blocks south of it from the start of the heat (`Derby.cart`), and a horse walks up it and over. A title says so. |
| **Pay by how well it went** | The wool pays a whole branch's pay, as any branch without fights does, and winning the last heat or round adds up to a fifth of that on top (`FrontierRun.pay`). Nothing on top is every part won at its bare mark: a dead heat with Odds-On, a round's own mark. The whole fifth is every part half as good again: a tenth faster than he is, one and a half times the mark. The three parts are averaged. README §5 asked for 80% to 120%; it is 100% to 120% because `Economy.BRANCH_PAY` is what every finished branch pays and its test holds every branch to that. |
| **The winner's purse** | In a party, whoever wins a heat or a round has 10 Tokens of their own (`FrontierRun.PURSE`, raised with the layer like all pay). |
| **Records kept for good** | Each player's best time in each heat and best score in each round is in their profile (`GameRecords`, part `frontier_records`), and the board shows the best of those present as "Best ever". |

## A robot plays the games in a run

`./gradlew runRunSelfTest -Pboss=branch/games` starts a real run in The Frontier, presses each game's button, rides all three heats with the real keys and shoots all three rounds with the real gun, plays again what it loses, and takes each wool from its case (2026-12-29: all six won at the first try, both wools taken). The ordinary run robot still only starts each game and is told it won, because six heats and rounds are eight more minutes.
