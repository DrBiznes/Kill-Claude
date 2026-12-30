# The Subagents

The pets of the ranch: small helpers you find in runs, keep, and take along one at a time. This page settles what they are, what each does, and how they are found and kept.

**2.0 is the plan on this page, and none of it is built.** **Decided** (james, 2026-12-30): "scrapped there current usage and turned them into permenant earnable ror2 equipments", "a hotkey activated new ability with custom animation or texture or effect or model coming from the subagent", on the F key, with "the rarity in skins and earnable styles and the ranch stuff it can do like monster hunter but changed for the new 2.0 style". Why: playtesters did not engage with pets that work by themselves.
What is marked **Claude's call** below is mine and james has not seen it played. **Every number is a first guess.**

**In the game today** is 1.0 (§9): pets that do a job by themselves. Its ranch, skins, clothes, errands, book and finding stay and are **built, awaiting playtest**. The code is `subagent`, its numbers `SubagentTuning`.

## 1. What they are

Little clay creatures, knee high, two dots for eyes and a line for a mouth. Very eager. Each has one job, wears its gear on its body, and reports back at too much length.

- **The one that comes along is your equipment** (**Decided**, james), as in Risk of Rain 2: one ability, used with a key, then a wait. One comes along with each player. The others stay at the ranch.
- **It does nothing by itself** (**Decided**, james: the old usage is scrapped). It follows, talks and waits to be called.
- **They never get stronger** (**Decided**, james, 2026-12-27): no levels. You collect kinds and skins, not power. What makes an ability stronger is found in the run and gone after it (§2a).
- **All nine kinds are equal** (**Claude's call**). No kind is rare. Rarity is in skins, paint and clothes (**Decided**, james).
- **It can't be hurt** (**Claude's call**). A pet that is knocked out would be a key that does nothing. It is never lost (**Decided**, james).

## 2. The kinds

Each kind is one ability. **The pet does it,** with its own animation and its gear, from where it flies (§3).

| Kind | On F | Where | Wait | Numbers |
|---|---|---|---|---|
| **Scout** | A machine gun burst at what your crosshair is on | From the pet, aimed | 30 s | 3 s, 60 damage in all, 24 blocks |
| **Torch** | A ring of fire that stays on the ground | Round you: it darts to you | 40 s | 5 blocks wide, 15 on the hit, then 4 a second for 5 s |
| **Rocket** | Four homing rockets: the first at your crosshair, the others each at another enemy | From the pet, aimed | 45 s | 20 each, 6 to whatever else stands within 2. Never hurtful to players |
| **Wizard** | Frost and lightning in turn. Frost: everything near you is slowed. Lightning: it starts at your crosshair and jumps through the wave | Frost round you, lightning from the pet | 35 s | Frost: 8 blocks, slower by half for 5 s, 10 damage. Lightning: 25 to the first, 15 to up to five more |
| **Medic** | Heals the whole party | Round you: it darts to you | 60 s | 3 hearts to everybody within 16 blocks, also outside a fight |
| **Distract** | Every enemy in the wave looks at it and its flags | Where the pet is | 45 s | 4 s, within 16 blocks. A boss looks for 1 s, and never while he attacks |
| **Fetch** | Flies through the room and brings everything lying there, and bullets with it | By itself, then back to you | 50 s | 24 blocks, and 12 bullets for your gun on top. Never items or weapons, and nothing a player threw away |
| **Carry** | Lifts the loose thing your crosshair is on, or the nearest, and throws it where you look | From the pet, aimed | 20 s | A Sable body within 12 blocks, thrown hard (`physics`, GAME_DESIGN §1b). With nothing to lift it throws itself: 20 damage |
| **Search** | Finds what is left to take: chests you haven't opened and shrines nobody has used show on the locator bar and the maps, hidden ones too | By itself: it flies up, turns once and comes back | 60 s | The nearest three, for the whole party, until each is opened or used. Calling it again adds the next three |

- **Search takes over the Site Map** (**Decided**, james, 2026-12-30: "remove our passive item that reveals chests and shrines on the map and move it to one of our new sub agents"). The passive item goes when Search is built (§7). It is the one kind that wins no fight, so taking it is a choice: loot for the party, or a hit on F. Its name and numbers are **Claude's call**.
- **Its hits count as yours** (**Decided**, james, 2026-12-27): you are the attacker in the damage pipeline, so your passive items work on them. What needs a certain weapon in your hand doesn't.
- **They hurt bosses, but only you open one.** `BossEntity.hurt` turns away the hit of any companion as the blow that opens it.
- **Two of the same kind in a party** each have their own wait.
- **The size of it:** a use should be worth about what a good grenade is, so that the key is a moment and not the build. Fights are not made harder because everybody has one.

### 2a. What the run can add (**Proposed**)

Passive items that work on the Subagent, in the normal chests, so that it belongs to a build and all power stays in the run. Three to begin with:

- **Second Opinion:** every third use happens twice.
- **Background Task:** the wait is a quarter shorter.
- **Auto-approve:** below a third of your health it goes off by itself, if it is ready.

Their tiers and numbers go into COMBAT_AND_ITEMS when they are built.

## 3. The key, and how it gets around

- **F calls it** (**Decided**, james). F is Minecraft's own key for swapping hands, and in a run it does nothing, because the off hand is the wool's (COMBAT §2). So we add no key of our own: the server takes the swap as "use your Subagent". Whoever moved that key in the options has it there. In the hub F stays Minecraft's.
- **The wait is seen in two places:** its face beside the hotbar, on the side away from the wool, with the sweep of an item's cooldown; and the pet itself, which bounces and holds its gear up when it is ready. A use that can't happen (no enemy for the Scout, nothing to heal) costs nothing and it shakes its head.
- **The wait runs everywhere in a run** and starts ready in each layer.
- **In a run it flies round you like a drone in Risk of Rain 2** (**Decided**, james, 2026-12-30). Not at your shoulder: "too many things around the player model already our effects and item models". It keeps 3 to 5 blocks from you and above head height, drifts, and never sits between you and your crosshair. It flies through nothing solid, and pops to you when it is further than 16 blocks or has lost you. It needs no walking and no pathfinding in a run.
- **An aimed ability comes from where the pet is,** at what your crosshair is on (**Decided**, james). If the pet can't see that from its place, it first flies to where it can, for half a second at most.
- **An ability that is not aimed** goes off where it makes sense (**Decided**, james: "can just go off on there own or the pet repositions to be near you"). Round you: it darts to you first, and that is its wind-up. Anywhere else: where the pet is. The table in §2 says which.
- **At the ranch they walk,** as built: the meadow, the toys and the greeting are where walking has room.
- **It is in nobody's way:** no shot, sword, door or pressure plate notices it, it pushes nothing, and nothing hurts it.
- **A few short lines**, over the hotbar. They can be hushed.
- **Animations:** each kind gets `ability`, and all get `fly` and `ready`, in `art/scripts/subagents.py`. The effect of each ability is its own: particles, a sound in `KcSounds`, and for the Rocket its rocket.

## 4. Finding one

- It sits in a quiet corner of the main area, mumbling over a task nobody remembers giving it: counting flowers, delivering a letter, waiting because it was told to wait. Helping takes less than a minute and needs no movement item. Then it walks with the party, bundle on its back, until the last boss.
- **Beat the layer's final boss and it is yours,** even if the run is lost later. It unpacks its bundle at the ranch.
- Everybody in the party gets one, also who lost the connection. If the run is lost before the final boss, the next one has one for certain.

**What 2.0 changes here** (**Claude's call**):

- **Everybody starts with one.** The Tutorial hands over a Scout in Clay before the first fight, so that nobody plays without the key.
- **Its kind shows at once,** by the gear it wears while it walks with you. The skin stays in the bundle until the ranch.
- **You can try it.** Click the helped one and it is yours for the rest of the run, in place of the one you brought, which goes home. One player at a time; click it again to give it back.
- **How often:** every second layer until you own all nine kinds, then one in three, and never more than three in a row without. The first run always has one on layer 1.
- **Missing kinds come first.** Everybody in the party gets the kind that was found, each in a skin of their own. Whoever has that kind in that skin already gets another kind.
- **No super rare ones.** A Legendary skin is announced to all instead.

**Built** (`subagent/Lost`, one for each layer of a run):

- **Each world has a task of its own** (`Lost.Task#of`), so the second find is not the first again. All use the corner as it is authored: its feet, five places round it and the letterbox. None is in a branch.
  - *The Terraces, flowers:* click each of five pots, and it counts along.
  - *The Sandbox, a sandcastle:* click each of five buckets, and each is one more block on its tower.
  - *The Frontier, a letter:* it gives you the letter, and its letterbox glitters within sight.
  - *Cold Storage, five fires:* light all five. The wind has each again after twelve seconds, so they have to burn at once.
  - *The Cache, a tune:* it sings four notes on five note blocks, and you play them back. A wrong one, and it sings again. Click it to hear it once more.
  - *Fine Print, waiting:* stay beside it for eight seconds.
  - A world nobody wrote down there gets flowers, a letter or waiting by seed. A new world should get a task of its own.
- **It is heard before it is seen,** from 30 blocks. It isn't on the map or the locator bar.
- **Corners are authored:** `site.lost(id, feet, letterbox)`. The run fills one or none and mows the grass round it. A new layer needs three or more, away from fights, paths and the monument. `LevelChecks` tests that everything about them can be reached. A layer without any counts for nobody.
- **Helped, it comes along** (`Lost.Here#follow`). It keeps within a few blocks of whoever in the main area is nearest and pops to their side from further than 20. It goes into no branch: it is gone while nobody is in the main area and back beside the first who returns. Nothing can hurt it, and no crosshair or blade stops at it.
- **Who decides:** one corner for the whole party. If anybody in it is owed one (`Herd.without`), there is one, otherwise the seed says. A layer that had one nobody helped doesn't count as one without.
- **At the ranch** a new one carries a bundle, first in line on the meadow. Click it, and it unpacks: only then its name and its skin show, and the album has it.
- **The director** hears that it was helped (`Happening.HELPED`). With 2.0 he also hears every use (§8a).

## 5. Skins, clothes and errands

- **Twelve skins,** on every kind. Common (55%): Clay, Cream, Terracotta. Uncommon (30%): Copper, Moss (only on The Terraces), Sand (only in The Sandbox). Rare (12%): Paper, First Draft. Legendary (3%): Starry.
- **Three are earned** as pots of paint for any of them: Gold (win a full run), Wool (finish every branch), Magma (win a full run on Meltdown). An album at the rancher shows what is missing.
- **Clothes:** a hat and a scarf each, six of both to begin with, and a name tag with up to 16 letters. Whoever owns a piece has it for all of theirs. They wear them in a run too, and everybody sees it. A Wizard takes its own hat off for another.
- **Errands:** while you play, one of those at home goes somewhere for each branch you finish, up to three. That counts when the run ends, won or lost, and after each layer. They wait at the ranch, hold up a parcel and hand it over when you click them. Three wait at most, and what they bring is always new:
  - **Shopping** brings a piece of clothing.
  - **Digging** brings something for the meadow: a trampoline that works, a campfire, a gnome that turns while you look away, a skeleton, crystals, a pinwheel.
  - **Travelling** brings a postcard, four from each world, with a real view of it.

26 things in all, so about ten runs until everything is there (**Claude's call**).

**Errands you send** (**Built**). In the book each of yours has three errand slots. Click one, and that is where it goes while you play; the same again lets it choose. Whoever was sent somewhere goes before the others, as long as that place still has something. Nobody has to: with no orders it is as it was.

**The errand board** (**Built**; `HubRanch#errands`, `client/RanchBoard`). Right of the rancher's desk, each player's own: a column for each errand with how much of it is brought home and the faces of those sent there, and under it how many wait on the meadow. Click a column and all of yours go there; the same again and they choose.

**Tricks** (**Built**; `Herd.One#trick`). One that has been along for a whole run waves, and one that has won a run with you spins. It shows its best trick when you take it along, when a fight is won, when it greets you at the ranch, and when you click it in the book. Tricks are for show and change nothing in a fight.

**Its record.** The book writes down for each one how many runs it was along for to their end, how many of those were won, and how many things it brought home (`Herd.One#runs`, `wins`, `errands`). With 2.0, also how often you called it.

## 6. The ranch

On the main island (**Decided**, james), HUB §2a's plot `ranch`. Up to twelve run around in their clothes, the rest nap in the barn. There are a ball, a barrel and a seesaw for them (GAME_DESIGN §1b).
They greet you with a report. Click one to take it along or send it home, without a menu. **Sneak and click one to pet it:** hearts, a line, a wave or its trick, and nothing else. The rancher is a Claude. Everybody sees their own at the ranch, and the ones that follow the others.

**With 2.0 the ranch is where you choose your key** (**Claude's call**): which ability you take into the run, and in which skin and clothes it is seen doing it.

- **A training dummy on the meadow.** F works at the ranch on the dummy only, so that every kind you own can be tried before a run. It counts the damage and has no wait.
- **Those at home exist only in their owner's game** (`client/RanchLife`), and so do the toys, the album and the paint. The server learns of a click and makes the one that comes along.
- **Toys:** walk into the ball to kick it. Two ride the seesaw, and whoever sits at the other end flies when you step on it. One runs on top of the rolling barrel. Nothing of it can be broken or pushed out.
- **The album** is a board of faces, one for each kind in each skin. A question mark is one you don't have.
- **The wardrobe:** click a hat or a scarf with one along, and it wears it. The same again takes it off. The desk at its right end writes name tags.
- **The postcards** hang on a board of their own.
- **Paint:** click a pot with one along, and it is painted. The same pot again washes it off. An empty pot says how it is earned.

### 6a. The rancher's book and the first visit

**Built** (james, 2026-12-29: "a ui or tutorial from the rancher claude if you walk into the ranch", "probably most importantly").

- **Click the rancher** and his book opens (`RanchBook`, `client/RanchBookScreen`; its look is HUD_AND_UI §2m). Left, a face for each of yours. Middle, the one you picked. Right, what it does, **Take along** or **Send home**, its name tag, and every hat, scarf and paint: what you own can be clicked, what you don't is a question mark.
- **With 2.0 the right page is the ability:** its name, what F does, the wait, and a short film of it. A kind you don't own yet is a page too, greyed, so that you know what to look for.
- **Any of yours can be dressed, painted and named from the book,** not only the one that is along.
- **Claude's line at the top is the help.** It says what the mouse is on, how a missing thing is earned, and for somebody new what to do next.
- **Two things stay on the meadow,** because they are moments: a new one opens its bundle there, and one that is back from an errand hands its parcel over there.
- **The first visit.** The rancher turns to whoever comes within 16 blocks for the first time and says one line. While you are at the ranch, three steps stand at the left edge until each was done: open his book, take one along, give one a name tag. With 2.0 a fourth: press F at the dummy.
- **Kept** in the profile part `ranch_lesson`, a bit for each step.
- **Playground:** *First visit* on the board RANCH. Robot: `KC_SELFTEST_ONLY=book`.

**What is kept.** On the player's own computer, as a part of the profile ([dev/PROFILE](dev/PROFILE.md)): the Subagents, wardrobe, paint, album, toys, postcards and errands.
In the run's save ([dev/SAVING](dev/SAVING.md)), with 2.0: a lost one you have helped, who has taken it, and how long each wait still is.

## 7. How 2.0 gets built

Each step is a pull request that works alone and has a button on the playground's board SUBAGENTS.

1. **The key and one ability:** F in a run, the Scout's burst, the face beside the hotbar, flying round you like a drone, `fly`, `ready` and `ability`. This is the slice james plays first. If the key is not fun here, the rest waits.
   **Built, awaiting playtest** (0.2.4). A kind is 2.0 once it has an `Ability` in `SubagentKind`: then it flies (`SubagentEntity#soar`), and F is its key (`Subagents#use`, from the swap of hands). The Scout's is `ScoutBurst`, its animation `burst`. The face is `client/AbilityHud`. Playground, board SUBAGENTS: **Call Scout**, **Small fight**, then F, or **Use it** and **Ready again**. Test: `scoutBursts`. Game tests have run it. **No client and no person has seen it fly, the face or the animations.**
2. **The other seven abilities, and Search,** the ninth kind: a bone `gear_search`, its faces in the album, and the Site Map taken out of `Passive`, the chests and COMBAT §3's table. `run/Locator` keeps the marks and learns to show them to a party.
3. **The old usage goes** (§9): the eight jobs, health and being knocked out. What a Carry still holds is put into its owner's pack when the save is loaded.
4. **Finding:** the Tutorial's Scout, the kind shown at once, taking the found one, the new rates, no super rare.
5. **The ranch:** the dummy, the book's ability page, the fourth step of the first visit, calls in the record. HUD_AND_UI §2m loses its gold edge for a super rare kind.
6. **Items for it** (§2a), if james says yes to them.
7. **The director** (§8a).

**Whoever owns Subagents keeps all of them.** A kind that was super rare is a kind like the others.

## 8. For whoever works on it

- **A new kind** is one line in `SubagentKind`, its ability, and a bone `gear_<id>` in the model. More than one bone: `gear_<id>_2`.
- **The model** comes from `art/scripts/subagents.py`, which paints the skins and also writes what Blockbench would export (`--check` compares that with the Token). A new skin is one line there and one in `SubagentSkin`.
- **`KcEnemyEntity.distract(lure, ticks)`** is open to others: an enemy that isn't doing anything stands and looks at the lure.
- **A new piece of clothing** is one line in `Clothes` and its blocks in `client/ClothesArt`: it is made of a few of Minecraft's own blocks squeezed small, so it needs no model. The wardrobe has a hook for each, so `HubRanch#HATS` grows with it.
- **Something new to dig up** is one line in `Find`, its place in `HubRanch#FINDS` and a drawing in `client/RanchFinds`.
- **A new world** gets four postcards: `Postcard`, and `art/scripts/postcards.py`, which makes them from pictures of the level.
- **Tests:** `SubagentGameTests`, `RanchGameTests`, and with a real client `KC_SELFTEST_ONLY=subagents`, `ranch`, `errands` and `lost`. `runRunSelfTest` helps every lost one it meets and counts what came home. With 2.0 the robot presses F in every fight, and the playtest stats count calls and their damage for each kind ([dev/PLAYTEST_STATS](dev/PLAYTEST_STATS.md)).

### 8a. The director (**Proposed**)

He learns who called which kind and what it did, as a `Happening`. That is enough for him to talk about it. Cards for later, each to be written in AI_DIRECTOR when it is built: he calls one by its name tag, he gives it a task of his own so that its wait is longer once, he takes it and the party gets it back in a short side room. None of them takes it away for good.

## 9. What is in the game today (1.0), until §7 replaces it

So that nobody reads the code against the plan above. `SubagentTuning` has the numbers.

- **The Scout is 2.0 already** (§7, step 1). All below is about the other seven.
- **The pet works by itself.** Fetch brings Tokens, bullets and food. Carry holds one thing out of your hand (save part `subagents`). Distract makes one enemy look. Torch, Rocket and Wizard shoot. Medic heals the most hurt.
- **Scout, Torch, Rocket, Wizard and Medic are super rare:** one find in ten, certain after twelve without.
- **It has 10 hearts,** loses one to any hit that touches it, and sits knocked out until the fight is won (`Fights`).
- **A find is one layer in three,** and its kind shows only at the ranch.
- **It walks behind you** in a run, climbs onto your shoulder when you are off the ground or ride something, and pops to your side when it is stuck.
- **F does nothing in a run** for whoever has one of these seven along.
