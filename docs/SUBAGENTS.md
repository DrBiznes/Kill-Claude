# The Subagents

The pets of the ranch: small helpers you find in runs, keep, and take along one at a time. This page settles what they are, what each does, and how they are found and kept.
**Decided** (james, 2026-12-27): the design as a whole, after one round of changes. **Every number is a first guess.** The code is `subagent`; its numbers are in `SubagentTuning` and the table below, change both together.

**Built, awaiting playtest:** finding one in a run, the ranch, keeping them between runs, all eight kinds, following you, being hurt and knocked out, twelve skins, errands and clothes, the rancher's book with its first visit (§6a), and the playground's SUBAGENTS and RANCH boards.
**The overhaul** james asked for on 2026-12-29 is planned in §9; the book is its first piece.

## 1. What they are

Little clay creatures, knee high, two dots for eyes and a line for a mouth. Very eager. Each has one job, wears its gear on its body, and reports back at too much length.

- **One comes along** with each player. The others stay at the ranch.
- **They never get stronger** (**Decided**, james): no levels. You collect kinds and skins, not power. Fights don't scale up because somebody has a strong one.
- **They can be hurt and knocked out, never lost** (**Decided**, james).

## 2. The kinds

**Helpers**

| Kind | What it does | Numbers |
|---|---|---|
| **Fetch** | Runs to Tokens, bullets, food and patches and brings a basket of them. Never items or weapons, and nothing a player threw away | Up to 14 blocks from you, 6 things a trip, 3 s between trips. (The page said 8 blocks; Tokens come by themselves from 6, so that was next to nothing) |
| **Carry** | Holds one thing out of your hand. Right click puts it in, takes it out, or swaps. It counts for nothing until you take it back | One slot. In a fight you have to sneak to reach the box, so that nobody hands over a weapon by accident |
| **Distract** | Waves its flags at one enemy, which stands and looks for a moment | 2 s, every 20 s, within 12 blocks. Never a boss, never an enemy that is already attacking. Two of them in a party share the wait |

**Super rare**

| Kind | What it does | Numbers |
|---|---|---|
| **Scout** | A machine gun: short bursts at one enemy, also from your shoulder. The whip's tag tells it whom | 5 damage a second at 16 blocks, as much as one wolf, a third of the Spark Wand |
| **Torch** | A flamethrower | About 3 a second to every enemy in the cone, 4 blocks long. It walks up to enemies within 9 blocks, so it is the one that gets hurt most |
| **Rocket** | One homing rocket at a time, with a small blast. The rocket is never hurtful to players | 12 damage every 4 s from 18 blocks, 5 to whatever else stands within 2 |
| **Wizard** | Turns between frost, which slows, and lightning, which jumps to three | A spell every 6 s from 14 blocks: 10 damage to the first, 5 to the others. Frost slows by almost half for 3 s |
| **Medic** | Heals the most hurt of the party below 60% | Half a heart every 10 s, only in fights, within 16 blocks. Two Medics share the wait |

- **Its hits count as yours** (**Decided**, james): you are the attacker in the damage pipeline, so your passive items work on them. What needs a certain weapon in your hand doesn't.
- **They hurt bosses, but only you open one.** `BossEntity.hurt` turns away the hit of any companion as the blow that opens it, and the Scout doesn't shoot at a boss that is shut.

## 3. Health and getting around

- **10 hearts.** Any hit takes one, and then nothing for a second. Enemies never aim at it: it is hurt by an attack that touches it or a shot that flies through it, and the shot flies on.
- **Knocked out** it sits down with a plaster over one eye. It gets up whole 3 seconds after the fight is won, in a boss fight at the very end. What Carry holds is safe.
- **What a fight is** (`Fights`): in a run, from `FightBegan` to `FightOver`, also between waves. Anywhere else, enemies within 16 blocks that are after somebody.
- **It walks behind you**, climbs onto your shoulder when you are off the ground for longer than a jump or ride something, and pops to your side when it falls behind or is stuck.
- **It is in nobody's way:** no shot, sword, door or pressure plate notices it, and it pushes nothing.
- **A few short lines**, over the hotbar. They can be hushed.

## 4. Finding one

- It sits in a quiet corner of the main area, mumbling over a task nobody remembers giving it: counting flowers, delivering a letter, waiting because it was told to wait. Helping takes less than a minute and needs no movement item. Then it walks with the party, bundle on its back, until the last boss.
- **Beat the layer's final boss and it is yours,** even if the run is lost later. It unpacks its bundle at the ranch, and only then you see kind and skin.
- **How often:** the first run always has one on layer 1. After that about one layer in three, and never more than three in a row without.
- **Super rare:** one find in ten, and certain after twelve without. Missing kinds come first, and never the same kind in the same skin twice.
- Everybody in the party gets a roll of their own, also who lost the connection. A super rare one is announced to all. If the run is lost before the final boss, the next one has one for certain.

**Built** (`subagent/Lost`, one for each layer of a run):

- **Each world has a task of its own** (2026-12-29, §9; `Lost.Task#of`), so the second find is not the first again. All use the corner as it is authored: its feet, five places round it and the letterbox. None is in a branch.
  - *The Terraces, flowers:* click each of five pots, and it counts along.
  - *The Sandbox, a sandcastle:* click each of five buckets, and each is one more block on its tower.
  - *The Frontier, a letter:* it gives you the letter, and its letterbox glitters within sight.
  - *Cold Storage, five fires:* light all five. The wind has each again after twelve seconds, so they have to burn at once.
  - *A tune* (no world's since The Cache left; the playground has it): it sings four notes on five note blocks, and you play them back. A wrong one, and it sings again. Click it to hear it once more.
  - *Fine Print, waiting:* stay beside it for eight seconds.
  - A world nobody wrote down there gets flowers, a letter or waiting by seed. A new world should get a task of its own.
- **It is heard before it is seen,** from 30 blocks. It isn't on the map or the locator bar.
- **Corners are authored:** `site.lost(id, feet, letterbox)`. The run fills one or none and mows the grass round it. A new layer needs three or more, away from fights, paths and the monument. `LevelChecks` tests that everything about them can be reached. A layer without any counts for nobody.
- **Helped, it comes along** (2026-12-29, §9; `Lost.Here#follow`). It keeps within a few blocks of whoever in the main area is nearest and pops to their side from further than 20. It goes into no branch: it is gone while nobody is in the main area and back beside the first who returns. Nothing can hurt it, and no crosshair or blade stops at it. What becomes of it is as before: yours when the layer's last boss is beaten, owed if the run ends first.
- **Who decides:** one corner for the whole party. If anybody in it is owed one (`Herd.without`), there is one, otherwise the seed says one in three. A new player starts with one owed. A layer that had one nobody helped doesn't count as one without.
- **Missing kinds come first within their group,** so all three plain kinds are found before the second of any, and the same with the five super rare ones.
- **At the ranch** a new one carries a bundle, first in line on the meadow. Click it, and it unpacks: only then its name, its gear and its skin show, and the album has it.
- **The director** hears that it was helped (`Happening.HELPED`), and nothing else. He has no card for it yet.

## 5. Skins, clothes and errands

- **Twelve skins,** on every kind. Common (55%): Clay, Cream, Terracotta. Uncommon (30%): Copper, Moss (only on The Terraces), Sand (only in The Sandbox). Rare (12%): Paper, First Draft. Legendary (3%): Starry.
- **Three are earned** as pots of paint for any of them: Gold (win a full run), Wool (finish every branch), Magma (win a full run on Meltdown). An album at the rancher shows what is missing.
- **Clothes:** a hat and a scarf each, six of both to begin with, and a name tag with up to 16 letters. Whoever owns a piece has it for all of theirs. They wear them in a run too, and everybody sees it. A Wizard takes its own hat off for another.
- **Errands:** while you play, one of those at home goes somewhere for each branch you finish, up to three. That counts when the run ends, won or lost, and after each layer. They wait at the ranch, hold up a parcel and hand it over when you click them. Three wait at most, and what they bring is always new:
  - **Shopping** brings a piece of clothing.
  - **Digging** brings something for the meadow: a trampoline that works, a campfire, a gnome that turns while you look away, a skeleton, crystals, a pinwheel.
  - **Travelling** brings a postcard, four from each world, with a real view of it.

26 things in all, so about ten runs until everything is there (**Claude's call**).

**Errands you send** (**Built**, 2026-12-29, §9). In the book each of yours has three errand slots. Click one, and that is where it goes while you play; the same again lets it choose. Whoever was sent somewhere goes before the others, as long as that place still has something. Nobody has to: with no orders it is as it was.

**The errand board** (**Built**, 2026-12-29, §9; `HubRanch#errands`, `client/RanchBoard`). Right of the rancher's desk, each player's own: a column for each errand with how much of it is brought home and the faces of those sent there, and under it how many wait on the meadow. Click a column and all of yours go there; the same again and they choose.

**Tricks** (**Built**, 2026-12-29, §9; `Herd.One#trick`). One that has been along for a whole run waves, and one that has won a run with you spins. It shows its best trick when you take it along, when a fight is won, when it greets you at the ranch, and when you click it in the book. Tricks are for show and change nothing in a fight. The spin is the animation `spin` in `art/scripts/subagents.py`.

**Its record.** The book writes down for each one how many runs it was along for to their end, how many of those were won, and how many things it brought home. It is only to read (`Herd.One#runs`, `wins`, `errands`). Runs before this was built are not counted.

## 6. The ranch

On the main island (**Decided**, james), HUB §2a's plot `ranch`. Up to twelve run around in their clothes, the rest nap in the barn. There are a ball, a barrel and a seesaw for them (GAME_DESIGN §1b).
They greet you with a report. Click one to take it along or send it home, without a menu. **Sneak and click one to pet it** (**Built**, 2026-12-29): hearts, a line, a wave or its trick, and nothing else. Nothing is counted. Those at home are petted in your own game; the one that is along is real, so the others see it. The rancher is a Claude. Everybody sees their own at the ranch, and the ones that follow the others.

- **Those at home exist only in their owner's game** (`client/RanchLife`), and so do the toys, the album and the paint. The server learns of a click and makes the one that comes along.
- **Toys:** walk into the ball to kick it. Two ride the seesaw, and whoever sits at the other end flies when you step on it. One runs on top of the rolling barrel. Nothing of it can be broken or pushed out.
- **The album** is a board of faces, one for each kind in each skin. A question mark is one you don't have.
- **The wardrobe:** click a hat or a scarf with one along, and it wears it. The same again takes it off. The desk at its right end writes name tags.
- **The postcards** hang on a board of their own.
- **Paint:** click a pot with one along, and it is painted. The same pot again washes it off. An empty pot says how it is earned.

### 6a. The rancher's book and the first visit

**Built** (james, 2026-12-29: "a ui or tutorial from the rancher claude if you walk into the ranch", "probably most importantly"). Everything the ranch can do was a click on something in the world, explained by signs. That stays, and one screen now has all of it.

- **Click the rancher** and his book opens (`RanchBook`, `client/RanchBookScreen`; its look is HUD_AND_UI §2m). Left, a face for each of yours. Middle, the one you picked. Right, what it does, **Take along** or **Send home**, its name tag, and every hat, scarf and paint: what you own can be clicked, what you don't is a question mark.
- **Any of yours can be dressed, painted and named from the book,** not only the one that is along. The wardrobe, the pots and the desk still work for the one that is along.
- **Claude's line at the top is the help.** It says what the mouse is on, how a missing thing is earned, and for somebody new what to do next.
- **Two things stay on the meadow,** because they are moments: a new one opens its bundle there, and one that is back from an errand hands its parcel over there. The book says so.
- **The first visit.** The rancher turns to whoever comes within 16 blocks for the first time and says one line. While you are at the ranch, three steps stand at the left edge until each was done: open his book, take one along, give one a name tag. Whoever owns none reads how the first one is found, and hears from him once more when it has moved in.
- **Kept** in the profile part `ranch_lesson`, a bit for each step. Nothing waits for it, and players who had Subagents before get it too.
- **Playground:** *First visit* on the board RANCH. Robot: `KC_SELFTEST_ONLY=book`.

**What is kept.** On the player's own computer, as a part of the profile ([dev/PROFILE](dev/PROFILE.md)): the Subagents, wardrobe, paint, album, toys, postcards and errands.
In the run's save ([dev/SAVING](dev/SAVING.md)): a lost one you have helped, who is knocked out, and what Carry holds. Only the last exists so far (save part `subagents`): whoever comes back finds it in their pack.

## 7. How it gets built

1. Fetch, Carry, Distract and the Scout. **Built.** The playground's board also lends one that you don't own; that one is forgotten when the game closes.
2. Torch, Rocket, Wizard and Medic. **Built.**
3. The ranch, the skins, and keeping them. **Built:** the profile part is `Herd`, the place `HubRanch`, the server's side `Ranch`.
4. Finding one in a run. **Built:** §4.
5. Errands and clothes. **Built:** §5. What each player has is `Things` inside `Herd`, who goes is `Herd#back`, and `Ranch` hands it over.

## 8. For whoever works on it

- **A new kind** is one line in `SubagentKind`, a `Job`, and a bone `gear_<id>` in the model. More than one bone: `gear_<id>_2`.
- **The model** comes from `art/scripts/subagents.py`, which paints the skins and also writes what Blockbench would export (`--check` compares that with the Token). A new skin is one line there and one in `SubagentSkin`.
- **`KcEnemyEntity.distract(lure, ticks)`** is open to others: an enemy that isn't doing anything stands and looks at the lure.
- **A new piece of clothing** is one line in `Clothes` and its blocks in `client/ClothesArt`: it is made of a few of Minecraft's own blocks squeezed small, so it needs no model. The wardrobe has a hook for each, so `HubRanch#HATS` grows with it.
- **Something new to dig up** is one line in `Find`, its place in `HubRanch#FINDS` and a drawing in `client/RanchFinds`.
- **A new world** gets four postcards: `Postcard`, and `art/scripts/postcards.py`, which makes them from pictures of the level.
- **Tests:** `SubagentGameTests`, `RanchGameTests`, and with a real client `KC_SELFTEST_ONLY=subagents`, `ranch`, `errands` and `lost`. `runRunSelfTest` helps every lost one it meets and counts what came home.

## 9. The overhaul (2026-12-29)

james: "significantly improve our subagent pet system across the game", with the ranch, how they are found, "what you can do with them back at the ranch like in monster hunter", whether they follow you, customization, and first of all the rancher's screen. What stays as decided: no levels and no power from the ranch (§1), none is ever lost.

What Monster Hunter's buddies have at home, and what we make of each (**Claude's call** unless marked):

| There | Here | State |
|---|---|---|
| A board to pick your buddy and its gear | The rancher's book (§6a) | **Built** |
| Sending buddies out for materials | **Errands you send** (§5): in the book you tell each one whether it shops, digs or travels. Those without orders go as before, so nobody has to | **Built** |
| The plaza where they live | **Time with them.** Each keeps a small record in the book: runs together, wins, what it brought home (**Built**, §5). Petting one is **built** (§6). Throwing the ball for it is not, and nobody asked for it yet | **Built** |
| The dojo | **Tricks, not strength** (§5): a wave after its first whole run with you, a spin after the first win. More tricks need more animations | **Built** |
| Scouting new buddies | **Finding them** (§4): a task of each world's own instead of the same three everywhere (**Built**). The one you helped walks with the party in its bundle until the last boss, in place of waiting at the monument (**Built**, §4) | **Built** |

**The ranch itself:** the rancher has a desk left of the way in, with his book open on it (`HubRanch#desk`, **built**); a click on the book is a click on him. The errand board stands right of it (**built**, §5). It waited for the hub's paths and borders, which are merged (PR 259). The yard's tube station belongs to the mail tube thread and the other buildings to the hub buildings plan: only the ranch and what is round it is ours.

**Order:** the book, then errands you send and time with them, then finding, then the ranch's blocks when the hub is free. Each is a pull request of its own that works alone.
