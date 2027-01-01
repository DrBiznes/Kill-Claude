# Enemies

The plan for a reusable enemy system and for the enemies it will hold. james asked for it on 2026-12-27 (**Decided**):

- **Every enemy is its own design,** with its own attack, as in Risk of Rain 2. Simple attacks that are fun to fight in large groups.
- **Traits are tags for spawning,** not parts to build enemies from. Enemies whose attacks play alike share a tag, so a fight can ask for "a flying shooter" and get any
  of them. The more enemies we have, the more every old fight varies.
- **A modest cast, shared between layers** (**Decided**, james, 2026-12-27): "we also dont need too too many enemy variations like ror2 does it shares enemies between layers but not all enemies can be on all layers".
  So §4's list is about the size of it. After it, a new enemy has to earn its place: a fight needs an answer that no enemy asks for yet.
- Every enemy says **which layers it belongs to**, and **elemental modifiers** can go on any of them.

Every name, number and design below is Claude's call and a first guess.

**Built** (2026-12-27): the frame (§2, §3), every enemy of §4 but the Hallucination, and layer 2's five modifiers (§5). Robots have tried them, no person has. Branch bosses are in `BOSSES.md`.

## 1. Rules

1. **One simple attack each.** You understand an enemy the second time you see it. The difficulty comes from three simple things at once.
2. **Every enemy has one job,** and the answer to it is a movement, a target choice or a weapon choice. Two enemies may share a tag, but
   never an attack: a second charger must charge in its own way.
3. **Fun in a crowd.** Before an enemy is finished it is tested as six of itself, and as three among ten Tokens. It must die in a satisfying way both times.
4. **Weak ones keep coming, strong ones are few.** Fodder dies in one or two hits. A heavy is an event.
5. **They help you kill them.** Chargers run over their friends, Pop-ups burst among them, light ones can be launched and hooked. A clever player
   uses the crowd.
6. **COMBAT §1 always holds:** 0.5 s of telegraph or more, slow glowing shots, the colour language, 40 shots per player.
7. **Recognised by outline** from 20 blocks. No two share a silhouette.
8. **The director knows it:** one sentence written for him, and which builds find it hard or easy (dev/ORCHESTRATION §3a).

**Who they are.** The renovation sends a crew: machines it copied by the hundred, with nobody inside. That is why you may smash them, while branch bosses
are helpers you free (STORY §5e). A world may add one or two of its own (§4): bad copies of something that belongs there. All are ours: nothing is taken from another game
but the lesson that simple attacks add up.

## 2. Tags

An enemy carries one tag from each of the first three rows, and any that fit from the last.

| Kind | Tags | Used for |
|---|---|---|
| **Place** | `GROUND`, `FLYING`, `FIXED`. The Crawler is `GROUND`: it finds its wall by itself, so no level needs markers for one | Which spawn markers fit it |
| **Weight** | `FODDER`, `NORMAL`, `HEAVY` | How many, and how much of the budget |
| **Play** | `SWARMER`, `SHOOTER`, `CHARGER`, `LOBBER`, `BURSTER`, `BULLET_HELL`, `AMBUSHER`, `BLOCKER`, `SUPPORT`, `PUZZLE` | What the player has to do about it. **The one that makes enemies interchangeable** |
| **Extra** | `TELEPORTS`, `SHIELDED`, `LAUNCHABLE`, `SPLITS`, `NO_MODIFIER` | Rooms that want or can't take it; hooks, launches, modifiers |

**A fight asks for tags, not for names.** Its waves are a list of slots, and the Pacer fills each with any enemy that matches, is allowed on this layer and fits the budget:

```java
new Site.Fight(...).wave(many(FODDER, GROUND), one(SHOOTER, FLYING))   // the first wave. Tokens and a Cursor or a Ping today, other pairs later
                   .wave(two(FLYING, TELEPORTS))                        // the second. With fewer than the fight has, the last one repeats
                   .without(FLYING)                                     // a low ceiling
                   .only("cursor")                                      // a room that teaches one enemy
```

- A fight that names nothing gets a mix by §3. Most should.
- **`one`, `two`, `some(n)`** are for one player at the start of a run. They grow as the budget does, up to the enemy's `perWave`. **`many`** takes what they leave of the budget, at least one.
- **All of a slot are one kind,** so that a wave can be read.
- **If nothing matches,** the Extra tags are dropped, then Play, then Weight, the Place last. A slot is never left empty and never stops a room from opening.
- Adding an enemy means giving it the right tags. No level changes.
- **A room with a big moving floor has only flying enemies** (james, playtest three): give it `air` markers and no others.

**In code**

- **One class per enemy,** extending `KcEnemyEntity` with its own state machine, as the Token, Cursor and Spinner have. It can have several
  attacks, a fan telegraph (all the way round it is a disc), and a telegraph that moves with its owner (`telegraphOrigin`). Small flyers extend `FlyerEntity`, which glides round walls and lets a throw show.
- **One entry per enemy** in `enemy/EnemyEntities` (**built**): size, health, tags, cost, layers, limit per wave, a stand-in model, and the sentence for the director. Types, health and renderers
  are registered from it, and fights, the playground's board and `/killclaude arena spawn` find it by themselves. Bosses are entries too.

```java
public static final Enemy<ScraperEntity> SCRAPER = Enemy.of("scraper", ScraperEntity::new).size(1.2f, 1.1f, 0.6f).health(45).speed(0.3)
        .tags(GROUND, NORMAL, CHARGER).cost(4).perWave(2).says("A plough that runs you down in a straight line. ...").add();
```

- Small helpers may be shared where they are plumbing: walking to a spot in a fanned-out crowd, blinking to a clear place, telegraph shapes, `EnemyProjectiles`. **Don't build an attack kit** that
  enemies are put together from; that is how they all end up feeling the same.
- `director/Battle` does the shopping (**built**), `enemy/Asks` is what a fight wants, `enemy/Cast` who is about on the layer. `Site.Mode` (`GROUND`, `AIR`, `TURRET`) are the markers and match the Place tags.
- **The Token, Cursor and Spinner keep their classes** and must play exactly as before. james likes the fights as they are. A test holds what each seed brought when there were only those three.

## 3. When an enemy appears

| Rule | Value |
|---|---|
| `layers(2, 3)` | Seen on these layers and no others. The table is in §4 |
| **Where it belongs** | Most enemies are at home in several layers and worlds. Some aren't: a world's own stay there, and one that needs a floor of sand, a ceiling or open air says so. Layers and worlds are both in code (`Cast.Home`): a world with a list of its own goes by that, any other by the layer (**Claude's call**) |
| **The layer's cast** | Slots are filled from it. The run's seed draws six from those allowed, seven from layer 2 on, eight in a world with its own, which are always among them, what is new on the layer first, with two fodder (one on the ground, one flying), one stronger `SHOOTER`, one `CHARGER`, `LOBBER` or `BURSTER` and, from layer 2, one heavy and the Cursor, the Spinner or the Broadcaster: without one of those hardly anything there makes you dodge. So a layer has its own feel, and two runs differ. Layer 1 has exactly six so far, so all of them |
| **A new face** | An enemy's first wave in a run brings at most three of it, or one if it is stronger than fodder, and never another newcomer. The Token, Cursor and Spinner need no introduction. What a run has met is not saved: meeting it gently once more does no harm |
| Per wave | At most three kinds, two of them fodder, plus modifiers. A wave that buys a modifier keeps at least three enemies without one. Fodder on the ground comes first where there is ground: a wave all in the air is no fun with a sword. How strong and weak are mixed is by the same dice as before, because james likes those fights |
| `perWave` | A limit for each kind. It doesn't grow with the party yet: to be judged in the multiplayer test |
| Alive at once | 14 in a wave, and at most a quarter of the last one beside them. To be measured |
| Later layers | More of them and more health, through the difficulty steps (GAME_DESIGN §3), never faster telegraphs |

Everything a run plays today is layer 1. The playground's **Mixed fight** is shopped for like a level's, and **Its enemies** beside it says whose: The Terraces, The Sandbox or Cold Storage, with everyone at home there instead of a drawn cast.

## 4. The list

Costs compare with the Token (1), Cursor (3) and Spinner (5) that exist. Health and damage are for layer 1 before difficulty; players have 20.
**Model:** *built*, *script* (made without Blockbench, §7) or *Blockbench* (§8).

### Who is on which layer

Most are shared between some layers, few are on all of them, and each layer has something the one before it didn't.

| | 1 | 2 | 3 | 4 | Why |
|---|---|---|---|---|---|
| **Token**, **Cursor** | ● | ● | ● | ● | The two you always know |
| **Ping** | ● | ● | | ● | |
| **Pop-up** | ● | | ● | ● | Away for a layer, so that it is a surprise again |
| **Spinner** | ● | ● | | | The Broadcaster takes over from it, and the two must never meet |
| **Scraper** | ● | | ● | | |
| **Linter**, **Speculator**, **Daemon** | | ● | ● | | |
| **Uploader**, **Fork** | | ● | | ● | |
| **Legacy** | | ● | ● | ● | The only heavy one, and every layer from the second needs one |
| **Crawler** | | ● | | | Layer 2's own |
| **Kite**, **Digger**, **Bucket** | | ● | | | The Sandbox's own, see below |
| **Deadlock** | | ● | | | The Frontier's own, see below |
| **Captcha**, **Guardrail** | | | ● | | Layer 3's own |
| **Outliner** | | | ● | | The Fine Print's own, see below |
| **Race Condition**, **Broadcaster** | | | ● | ● | |
| **Hallucination** (not built) | | | | ● | Layer 4's own |

### From layer 1

| Enemy | Tags | Cost | Health | What it does | Your answer | In a crowd | Model |
|---|---|---|---|---|---|---|---|
| **Token** | `GROUND` `FODDER` `SWARMER` `LAUNCHABLE` | 1 | 12 | Walks up and bites | Anything with area | The classic pile | *built* |
| **Ping** | `FLYING` `FODDER` `SHOOTER` `LAUNCHABLE` | 1 | 8 | Hovers 3 up in a loose flock. They take turns: one single orange shot every 1.5 s for the whole flock and each player. 1.6. **The one that fired sinks down to you, tired, for 1.8 s** | Step off the line, then hit the one that comes down. Or look up and sweep | Six is a light rain, never a wall | *built, script* |
| **Pop-up** | `FLYING` `FODDER` `BURSTER` `LAUNCHABLE` `NO_MODIFIER` | 1 | 10 | Our little Jellyfish (james asked for Risk of Rain 2's, 2026-12-27). A window with loose cables that **swims at you in pushes**, a little more than half as fast as you walk. Within 2.6 blocks it stops, swells to more than half again its size over 1.2 s with a rising ping, and **bursts 3.5 round it**. 5, and 10 to its friends | Leave, a walk is enough, or shoot it. **Closed by a hit it never hurts a player** | Up to five. Closed by a hit it still bursts among its friends, 2.5 round it: **one shot into a cluster sets off the rest** | *built, script* |
| **Cursor** | `FLYING` `NORMAL` `SHOOTER` `TELEPORTS` | 3 | 40 | Blinks, aims, three shots along a line | Sidestep | Two or three from different sides | *built* |
| **Spinner** | `FIXED` `NORMAL` `BULLET_HELL` | 5 | 80 | Stands and turns out a spiral | Walk through the gap | One at a time: it is a wall you fight round | *built* |
| **Scraper** | `GROUND` `NORMAL` `CHARGER` | 4 | 45 | A low, wide plough. Locks a line for 1.0 s, runs up to 14 blocks. A wall at the end leaves it dazed for 2 s; at an edge it stops in time. 4 | Step off late, with a wall behind you | **Knocks its friends flying** and hurts them, 8. Hall Monitor's lesson, small | *built on a stand-in; Blockbench* |

**With loose things** (GAME_DESIGN §1b). A **Ping** and a **Pop-up** are light: anything thrown sweeps them away, and they can be thrown themselves. A **Scraper** is heavy and stands. Through `physics/Push`,
a Pop-up's burst moves crates and barrels (**built**), and a Scraper shoves what is on its line (**built**, no test yet). It is dazed by whatever stops it, so a crate too heavy for it is as good as a wall.

### From layer 2

| Enemy | Tags | Cost | Health | What it does | Your answer | In a crowd | Model |
|---|---|---|---|---|---|---|---|
| **Linter** | `GROUND` `NORMAL` `BLOCKER` `SHIELDED` | 4 | 50 | Slow to walk and to turn, with a shield over its front that stops hits, shots and thrown things. Every 4 s it stabs the floor, 0.8 s, and a straight blue wave runs out, 4 wide. 2.4 | Run round it (it does not turn while it stabs), hit it from above, or use a blast: **an explosion goes round the shield**, and what burns goes on burning | Friends shelter behind it | *built* |
| **Uploader** | `GROUND` `NORMAL` `LOBBER` | 3 | 30 | Keeps 8 to 16 away and lobs a parcel over cover. The circle appears where you stand when it leaves, and it lands 1.2 s later, 1.7 round. 3 | Keep moving, then hunt it down: up close it only backs off | Three make cover a bad place | *built* |
| **Speculator** | `GROUND` `NORMAL` `SHOOTER` | 3 | 35 | Shows a line for 0.7 s to where you will be if you go on like this, then three quick shots along your way. The guess is not corrected after the line shows. 2.4 each | Stop, or turn | Punishes running in circles | *built* |
| **Crawler** (**built**) | `GROUND` `NORMAL` `AMBUSHER` | 2 | 20 | Climbs the nearest wall, up to 2.7 over your floor, and throws a web 1.8 round that slows you by 40% for 2 s and lies there for 5 s. No damage at all. Without a wall it stays on the floor | Hit it: it falls and lies on its back for 1.5 s. Or leave the web | A web makes everyone else dangerous | *Blockbench* |
| **Fork** (**built**) | `GROUND` `NORMAL` `SWARMER` `SPLITS` | 3 | 36 | Hops up to you and snaps twice at a white wedge 2.7 long, left jaw then right, 0.6 s before the first. 2.4 each. Dying, it becomes two of 14 health with one bite of 1.6, and those become nothing | Step back past the wedge, or over to the left after the first bite. Keep some area for later | Killing one makes the crowd bigger for a moment, and the room waits for both halves | *script* |
| **Daemon** | `FLYING` `NORMAL` `SUPPORT` | 4 | 30 | Hides behind the others and plugs a cable into up to three friends within 11 blocks, the strong ones first: they take half damage. A new cable every 3 s. Nothing it does hurts you | Follow a cable, kill it first | The best target in the room | *built* |
| **Legacy** | `GROUND` `HEAVY` `BLOCKER` | 10 | 170 | A huge old machine nobody dares to switch off. Raises both arms for 1.2 s, slams the floor 4 round it, 5, and a blue wave runs out, 2.4 | One jump clears both. Then hit while its fists are stuck, 1.5 s | One alone, in a sea of Tokens. Its slam flattens them too | *built* |

### From layer 3

| Enemy | Tags | Cost | Health | What it does | Your answer | In a crowd | Model |
|---|---|---|---|---|---|---|---|
| **Race Condition** | `GROUND` `NORMAL` `AMBUSHER` `TELEPORTS` | 4 for a pair | 24 each | Always two: a fight buys one and it brings its twin. One blinks to your left, the other to your right, 0.7 s with raised blades over a white line 1.5 wide, both slash. They stand there for 0.9 s, then blink away. 2.4 each. One left alone goes on by itself | Step forward or back, not sideways. Then hit one while it stands | Pairs take turns with each other | *built* |
| **Broadcaster** | `GROUND` `NORMAL` `BULLET_HELL` | 6 | 70 | Walks slowly and sends out a ring of 28 every 3 s with one gap of 44°. **The gap is beside you,** now left, now right, and the floor is white everywhere but there for 0.8 s. 2 | Walk to the gap, or jump twice | Never with a Spinner: no layer has both | *built* |
| **Captcha** | `GROUND` `NORMAL` `PUZZLE` `SHIELDED` | 6 | 60 | Can't be hurt until its three lit panels are hit in the order of their pips. The wrong one lights them all again. One slow shot every 2.5 s meanwhile, 2. Solved, it stands open, stops shooting and backs away | Aim under pressure, from the front. **A blast or a thrown thing presses the next one,** at most every 1.25 s, so no build is ever stuck with one | One. It is the thing left standing | *built* |
| **Guardrail** | `GROUND` `NORMAL` `BLOCKER` | 5 | 60 | Raises a wall 1.45 high and up to 5 long across the way you are going, or between you two if you stand, for 6 s, 0.8 s white outline first. Killed before that, there is no wall. One wall at a time, always with a way round. It hurts nobody | Go round, double jump, or **use it as cover: no enemy shot goes through it, and yours do** | Splits a party | *built* |

### Layer 4, taken over

| Enemy | Tags | Cost | Health | What it does | Your answer | Model |
|---|---|---|---|---|---|---|
| **Hallucination** | As the original, `NO_MODIFIER` | Half its original | 1 | A copy of any enemy in the cast. Real damage, but no shadow and it flickers now and then | Sweep: only the real one casts a shadow | *script* (the original's model, seen through) |

The rest of the cast appears here in the taken-over look, a darker texture on the same models.

### A world's own

**Every world draws most of its cast from the shared list, and brings one or two of its own at most** (**Claude's call**, from james's rule above). They are tagged like the others, so they mix into any fight of that world, and are designed with its brief. The Sandbox has three, because their models were drawn before the rule; the next worlds don't:

| The Sandbox | Tags | Cost | Health | What it does | Your answer | Model |
|---|---|---|---|---|---|---|
| **Kite** | `FLYING` `FODDER` `CHARGER` | 2 | 14 | Circles 5 blocks up, points at where you stand for 0.8 s, dives along that line and sticks in the sand for 2 s. A flock dives one after another. 2.4 | A step aside, not along the line, then hit it while it's stuck | built |
| **Digger** | `GROUND` `NORMAL` `AMBUSHER` | 3 | 30 | A toy spade that swims under the sand as a moving bump. Circle under you for 0.8 s, up it comes, and you go up with it. 3. Then it stands about for 2 s | Keep moving, or stand on paths, planks and stone (block tag `too_hard_to_dig`). There it has to climb out, and is slow | built |
| **Bucket** | `GROUND` `NORMAL` `LOBBER` `SHIELDED` | 4 | 45 | A crab under an upturned sand bucket, going sideways round you. Shut, nothing hurts it. It lifts the bucket to throw a ball of wet sand: 2.4, and slow for 2 s | Hit it while it throws. A blast, a thrown thing or a launching hit takes the bucket off for good | built |

In code an enemy names its world with `own("sandbox")`: a world's own are always in its cast. No person has played the three yet.

### A tool's own: the Stub

**Asked for** (james, 2026-12-30, of The Toy Chest's fight): an enemy "you can only kill with using the tool by pulling it out of the ground that works for hookshot and this". **Claude's call:** a new enemy beside the Digger, not a changed Digger, because the Digger is in every fight of The Sandbox, and there most players hold no tool.

| | Tags | Cost | Health | What it does | Your answer | Model |
|---|---|---|---|---|---|---|
| **Stub** | `GROUND` `NORMAL` `AMBUSHER` | none | 24 | The Digger's cousin that never rests on top. It swims under any floor, also planks and stone, comes up under you as the Digger does (0.8 s, 3) and is gone again. **In the ground nothing hurts it:** hits clink off | Take its handle with the branch's tool. **Tool Use:** aim at it and grab, the crosshair turns teal on it. **The Hookshot:** it has a gold mark, as everything that comes to you. It flies out towards you and lies there for 4.5 s, open to everything, then digs in again | its own (§8, S1) |

- **No fight buys it** (no cost): without a tool nobody could end that fight. A room that lends a tool asks for it by name, `Fight.endsWith("stub")`. The Toy Chest's playroom does. The Hookshot branches don't yet: their robots and james come first.
- **In code:** `StubEntity` extends the Digger. It is a `HookTarget` and a `GrabTarget` (`physics`), the one kind of thing Tool Use takes hold of that is no loose body. It is never carried: a grab only pulls it out.
- **Checked:** a game test hits it in the ground, pulls it out with Tool Use, hurts it, and waits for it to dig in. The run robot pulls it by code, not with the tool. No test hooks it with the Hookshot, and no person has met it.
- **Try it:** PHYSICS and HOOKSHOT in the playground have a **Stub** button.

**Layer 3's two worlds** (**Decided**, james, 2026-12-28: a run draws one of them after The Sandbox). A world's list goes before the layer's, so the Ping and the Crawler are at home there although layer 3 has neither. Two of each list are met there for the first time (**Claude's call**). The lists are in `Cast.LISTS`, by the world's id (`cold_storage`, `fine_print`):

| World | From the shared list |
|---|---|
| **Cold Storage** | Token, Ping, Cursor, Scraper, Daemon, Legacy. New: Race Condition, Guardrail |
| **The Fine Print** (`fine_print`, not in runs yet) | Token, Pop-up, Cursor, Linter, Daemon, Legacy. New: Broadcaster, Captcha |

They share three, so the two feel different, and each has what a cast needs (§3). Their own are built, with models of their own (§8):

| Its own | Tags | Cost | Health | What it does | Your answer |
|---|---|---|---|---|---|
| **Drift** (Cold Storage) | `GROUND` `FODDER` `CHARGER` `LAUNCHABLE` | 2 | 14 | A tin penguin. Locks a line for 0.8 s, drops on its belly and slides 12, off a wall once. Then it lies there for 1.5 s. 2.4 | Step aside. Hit it while it slides and it goes the other way, faster, and takes 8 from each friend it meets. Then it hurts no player |
| **Cold Start** (Cold Storage) | `GROUND` `NORMAL` `AMBUSHER` | 3 | 35 | Stands in a block of ice. Come within 5 or hit it and the ice cracks for 1.0 s. It jumps at where you stood, circle of 1.6, 3. Slow for its first 3 s, then it jumps again every few seconds. After 25 s it wakes by itself, so nobody has to look for the last one | Wake it when you want to. Or push it, block and all: 9 far, 18 on ice, 8 for each it meets |

- **Deadlock** (The Frontier): `GROUND` `NORMAL` `SHOOTER`, 3, 30 health. A gunslinger, first designed as Quickdraw and renamed because the shop there sells Quick Draw. Walks up to 14 or nearer, then stands quite still for 1.2 s with a white line to where you are, and fires once along it, 40 blocks a second. 4. **Hit it while it waits and it fumbles:** no shot, 2 s stunned. It never draws on somebody it can't see. Your answer: shoot first, step off the line, or step behind anything. On the Cursor's model in leather brown until it has its own (`telegraph_draw` 1.2, `attack_draw`). The Frontier's list is `Cast.LISTS`: Token, Cursor, Ping, Spinner, Speculator, Linter, Daemon, Legacy.
- **Outliner** (The Fine Print): `GROUND` `NORMAL` `AMBUSHER`, 3, 30 health. A pencil that draws a circle of 3 round where you stand in 2.5 s; closed, what is inside pops up, 3, its friends too. All of it is in [layers/fine_print/README.md](layers/fine_print/README.md) §8.
- **The Yeti** (Cold Storage, `YetiEntity`) is a miniboss: no fight buys it, a fight is ended with it (`Site.Fight.endsWith("yeti")`), and it comes 3 s after that fight's last wave. Its moves are in [Cold Storage's README](layers/cold_storage/README.md) §7. Winded, it plays no `hurt`, as a boss that is down.
- **On ice:** while a Drift slides or a Cold Start is frozen, `KcEnemy.slidesByItself` is true. Whatever else makes enemies slide has to leave them alone then, or both rules hit.
- **Tried:** a robot fought five mixed fights in each (`KC_MIX_FIGHTS`, `MixGameTests`), all of them ended. The three did it no damage there: it never stands still. No person has played them, and the numbers are a first guess.

## 5. Modifiers

A modifier goes on **any** enemy that isn't tagged `NO_MODIFIER`, with no new code or model for that enemy.

**What every modified enemy gets:** 2.5 times the health (at least 60), 1.5 times the damage, a quarter bigger, a name with the modifier in it, a healing drop as elites have now, and
**a crown**: a small glowing shape floating over its head. One crown per modifier, shared by all enemies, told apart **by shape**, since the colours belong to attacks.
Cost: the enemy's own, plus 3. A Token is 4, a Cursor 6, a Legacy 13. (It was twice its own plus 3, and a wave with a modifier was then two or three enemies.)

Today's plain elite (`Modifiers.makeElite`) stays as the only kind on layer 1.

| Modifier | From | Crown | What it adds | Your answer |
|---|---|---|---|---|
| **Ignited** | Layer 2 | Flame | Leaves embers where it walks: white outline for 0.5 s, then orange for 3 s. Its hits burn you, one small hit a second for 3 s, 3 in all. Lit again, a burn lasts longer and never hurts more | Don't follow it, lead it |
| **Shocking** | Layer 2 | Bolt | Hit it and a white ring 3 wide appears round it for 0.8 s, then zaps. At most every 3 s | Hit and step back, or shoot |
| **Frozen** | Layer 2 | Icicles | Its hits slow you by 30% for 2 s. Dying, a ring 4 wide, 1.0 s, slows by 60%. Never a full stop | Don't stand over the body |
| **Echoing** | Layer 2 | Two rings | Where it attacked, a white disc appears and goes off 0.8 s later, and its shots are fired again from the same place. A pale ghost of it stands there until then | Don't step back to where you were |
| **Verbose** | Layer 2 | Speech bubble | Half as many shots again. One that doesn't shoot lets out a ring of six when it attacks | Give it room |
| **Overfitted** | Layer 4 | Target | After three hits from one weapon it takes 60% less from that weapon, until another one hits it or 4 s pass | Change weapons |
| **Poisoned** | Layer 4 | Broken heart | A ring 6 wide moves with it. Hit inside it and you can't heal for 5 s | Fight it from outside |
| **Redacted** | Layer 4 | Black bar | Friends within 8 blocks are drawn as black bars. Their telegraphs still show | Kill it first |

- **How many per wave:** one on layer 2, two on layer 3, three on layer 4. The Pacer sends them when a party is coasting (AI_DIRECTOR §2). One enemy has one modifier.
- The first four use the four **status families** the player's items and spells belong to (COMBAT §3), so both sides speak one language: burning looks the same on you and on them.
- **In code** (**built,** with the five from layer 2) a `Modifier` has hooks and nothing else: `onSpawn`, `onTick`, `onAttack`, `onShot`, `onHitPlayer`, `onHurt`, `onDeath`. If one needs to know which enemy it sits on, it is designed wrong. `Modifiers.add` puts one on the list, its name is
  `killclaude.modifier.<id>`, and from its layer on fights buy it, paid for with fodder that stays away.
- Pools and rings respect the shot limit and the telegraph minimums like everything else. They are all one entity, `PatchEntity`: white while it warns, then it goes off once or stays. A new one is a line in its `Kind`.
- **Statuses** are `combat/status/Statuses`: `burn`, `slow` and `bleed` (the only one that adds up), the same for players and enemies. The spells still have their own.
- **Crowns** are boxes drawn by `CrownRenderer`, with no model. They float over the name.

## 6. Who does what

One agent lays the ground, then four work side by side. The method is [dev/ORCHESTRATION.md](dev/ORCHESTRATION.md).

| Job | What | Owns | After | Done when |
|---|---|---|---|---|
| **E1. The frame** | §2 in code: the list, tags, fights that ask for tags. `Battle` buys from the list, with §3's layers, cast and limits. Stand-in models. An empty `Modifier` with its hooks | `enemy/`, `director/Battle` | **Done** | The old fights play the same. A new enemy is one class and one entry, and turns up in old fights by its tags |
| **E2. Modifiers and statuses** | §5. Burn, shock, slow and echo in the damage pipeline for players **and** enemies. Crowns, by script | `enemy/mod`, `combat/status` | E1 | **Layer 2's five are done,** every one of them on every enemy in a game test. Left: Shock and Echo as statuses for the player's side, and layer 4's three |
| **E3. The simple ones** | Ping, Pop-up and Fork (**built**), Hallucination, with scripted models (§7) | Their classes, entries and art scripts | E1 | Rule 3 in §1 tried for each |
| **E4. The strong ones** | Scraper, Linter, Uploader, Speculator, Legacy (all **built**) | Their classes and entries | E1 | The same |
| **E5. The odd ones** | Daemon, Crawler, Race Condition, Broadcaster, Captcha, Guardrail (all **built**) | The same | E1 | The same |
| **M. The models** | §8, in order, one after another | Blockbench, `art/models` | Can start any time | Each model is in the game and looked at |
| **E6. The mix** | Casts, new faces, modifiers by intensity, budgets. A robot fights every cast on every layer and we read what killed it | `director/` | E2 to E5 | **Begun:** a robot fights layers 1 and 2 (below). Left: layers 3 and 4, and a review by someone who built none of it |

- **Nobody waits for a model.** A stand-in is an existing model at another size and the floor telegraph, which is code. The model comes in later by its id and the stand-in line goes.
- **The robot that fights the mix** is `dev/MixGameTests`. Every full test has it fight one mix per layer. To read what a cast is like: `KC_MIX_FIGHTS=15 KC_MIX_ONLY=2-BLADE ./gradlew runGameTestServer` (`2-WAND`, `1-BLADE`
  and so on). It prints a `[mix]` line per fight and a table: how long, what hurt it, how long each kind lived. It circles and steps back, but reads no telegraphs, so compare its numbers with each other and not with a person's.
- **`EnemyEntities` takes additions only.** Everything else about an enemy is in its own files, so E3 to E5 don't meet.
- **Playground:** the enemy lab has a button for every enemy by itself, and sends one, three, six or a crowd, and **Mixed fight** sends what a level would ([dev/PLAYGROUND.md](dev/PLAYGROUND.md)). **Modifier** puts one of the five on whatever you send next. Still to add there: **Pretend layer**.
- The Sandbox's three belong to whoever builds that world.

## 7. Models without Blockbench

For shapes of up to about ten boxes. A Python script in `art/scripts/` writes the geometry, the animations, the texture and the glowmask, as the scripts in `art/scripts/guns` do for our guns. Commit
the script; edit it, not its output. Technical rules, palette and fixed animation names are as in [m1/models.md](m1/models.md) and [§8](#8-the-blockbench-queue).
Look at it in the game client from the front, the side and 20 blocks away.

`round_two_models.py` has the Ping, the Pop-up, the Fork, its half and the Scraper's stand-in. **It writes what Blockbench would export:** `--check` compares it with the Token, Cursor and Spinner that did come from there. So a model of boxes needs no
Blockbench, only somebody who looks at it. It writes the `.bbmodel` as well.

| Model | Boxes | Shape | Size of its box | Attack |
|---|---|---|---|---|
| **Ping** (**built**) | 9 | A round-cornered bead with one orange eye in front, a flat ring round it that spins, a crooked antenna | 0.6 × 0.6 | `shot`: telegraph 0.5 s, the ring tips up round the eye like a sight and closes, the eye swells |
| **Pop-up** (**built**) | 14 | A thin upright window, a dark title bar on top, a big orange cross in the corner, a blank smile, two buttons that both say OK, and four loose cables with orange plugs hanging under it | 0.9 × 0.8 | `swim`: once per push, it squashes and shoots forward, the cables trail. `burst`: telegraph 1.2 s, three breaths, each bigger, up to 1.6 times its size, cables standing out, the cross blinks. Closing, it folds to a line and then a dot |
| **Fork** (**built**) | 9 | Two Token-like halves joined by a glowing seam, two jaws side by side. The small one is one half | 1.0 × 0.9, half 0.6 × 0.6 | `snap`: telegraph 0.6 s, both jaws open. `death`: splits along the seam |
| **Crowns** (**built**) | 2 to 8 each | §5. Drawn by code | 0.7 wide | Turn slowly |
| **Hallucination** | none | Draws the copied enemy at 70%, tinted cold, no shadow, a flicker every few seconds | As the original | As the original |

## 8. The Blockbench queue

**Blockbench is one program on james's PC,** so there is one queue and one thread working through it. It needs that PC on with Blockbench open.
Today that thread is "Make the new models in Blockbench", through its own worktree on the PC. **It keeps the queue,** or hands it on whole.

**How it works:** a script in `art/scripts/` writes the `.bbmodel` and the textures, Blockbench validates and exports geometry and animations. Change the script, not its output.

| Script | Makes |
|---|---|
| `crew_models.py` | Token, Cursor, Spinner |
| `next_crew.py` | Legacy, Linter, Uploader |
| `next_crew_b.py` | Crawler, Daemon, Speculator, Race Condition |
| `next_crew_c.py` | Broadcaster, Captcha, Guardrail |
| `catherine_wheel.py` | The Catherine Wheel (BOSSES §20) |
| `party_popper.py` | The Party Popper (BOSSES §19) |
| `sandbox_crew.py` | Kite, Digger, Bucket |
| `stub.py` | The Stub (S1) |
| `tutorial_lamps.py` | The Tutorial's three lamps, into its model as it is (BOSSES §16) |
| `yeti.py` | The Yeti, Cold Storage's miniboss (james asked for it in the thread "Cold Storage changes", 2026-12-29) |
| `castle_king.py`, `egg_timer.py`, `skipper.py`, `brain_freeze.py`, `jack.py` | The Sandbox's five bosses (BOSSES §27 to §39) |
| `cold_crew.py` | Drift, Cold Start. It also makes the Evictor, whose runtime files left with The Cache |
| `art/items/melee_models.py` | The Blade and Reply All, and stand-ins for the weapons of arsenal §4c, item models too. The style every later melee weapon follows: [m1b/arsenal.md](m1b/arsenal.md) §3a |
| `townsfolk.py` | The locals: cottager, ninepin, flurry (LOCALS §5). It also makes the bottling, The Cache's, which is not in the game |
| `boss_kit.py` | Nothing by itself: surfaces, faces and animations written as poses, for the bosses and the cold crew above and whatever comes next. It writes the geometry and animations too |
| `art/items/tool_use_model.py` | Tool Use in the hand, open and shut. An item model, so it needs no Blockbench, like the Hookshot's (`art/items/hookshot_model.py`) |
| `chest_models.py` | The seven chests ([CHESTS.md](CHESTS.md) §5) |
| `townsfolk.py` | The locals of the four layers ([LOCALS.md](LOCALS.md) §5) |
| `hub_models.py` | The hub's jukebox, worktable, sheet, and the miniature Terraces and Sandbox (HUB §4b) |
| `hub_worlds.py` | The miniature Cold Storage. Writes the geometry and animations too. It still makes The Cache's, whose files are not in the game: don't add them back |
| `hub_worlds_two.py` | The miniature Fine Print and Frontier |
| `keeper_looks.py` | Six Keepers that can be told apart: the Keeper with one worn thing for each world (HUB §4d). Reads `keeper.bbmodel`, adds the bone `worn` |
| `skater.py` | Cold Storage's branch boss (its README §4) |
| `concierge.py` | The Concierge and the suitcase it throws (Cold Storage §4b) |
| `grandfather.py` | The Grandfather (The Clock Tower, The Terraces) |
| `prompter.py` | The Prompter (The Playhouse, The Terraces) |
| `sphinx.py` | The Sphinx (The Buried Pyramid, The Sandbox) |
| `weathercock.py` | The Weathercock (The Windmill, The Sandbox) |
| `branch_kit.py` | Nothing by itself: lifts a model wherever a pose would push it into the floor, and the usual `hurt` and `death` |
| `thermostat.py` | Cold Storage's final boss (BOSSES §41) |
| `collector_arm.py`, `collector.py` | The Collector and its arm. **Parked:** in no run, fought from the playground (ROADMAP §3c, BOSSES §42) |
| `figurehead.py`, `magpie.py`, `angler.py`, `siphon.py` | **Not in the game:** The Cache's branch bosses. Sources kept for a world with a sea (ROADMAP §3c) |
| `mecha_grok_arm.py`, `mecha_grok.py`, `false_claude.py`, `grok_core.py`, `rough_draft.py` | The finale's models ([FINALE.md](FINALE.md) §6) |
| `tutorial_drive.py` | The Tutorial's five `drive_*` moves, added to the model that exists. The King's are in `castle_king.py` |
| `mecha_kit.py` | Nothing by itself: house walls, roofs and slabs, a tighter texture layout, delivery for models of 8 px a block, and `unflicker`, which grows a box by a hair where two faces would share a plane |
| `tutorial_props.py`, `tutorial_moves.py` | The Tutorial's keys and marks; its ten moves for them, added to the model that exists |
| `paper_dragon.py`, `tall_tale.py`, `stapler.py`, `ghostwriter.py`, `outliner.py` | The Fine Print's three bosses, its final boss and its enemy ([its README](layers/fine_print/README.md) §9) |
| `horse.py`, `clockwork_horse.py`, `odds_on.py` | The Frontier's horse with its four blankets, and the race's cheat on his ([its README](layers/frontier/README.md) §8) |
| `express.py`, `quickdraw.py` | The Frontier's first final boss and its enemy |
| `tin_targets.py`, `barker.py` | Few-Shot's five tin targets and The Barker |
| `player_piano.py`, `stamp_mill.py`, `mail_hook.py` | The bosses of Last Call, Short Fuse and The Heist |
| `mail_sack.py` | The Heist's mail sack |
| `drifter.py` | The Drifters, The Frontier's locals, and their ten hats |
| `guns/pea_shooter.py` | The Pea Shooter, made like the guns of a run |
| `paper_kit.py` | Nothing by itself: surfaces painted with the game's own block pictures, and `twin`, by which boxes that look the same share one place in the texture |
| `ranch_kit.py` | Nothing by itself: what the ranch's models are built from. Materials, round shapes, moves, and with `--look` pictures of a model without Blockbench |
| `ranch_play.py` | The ranch's play things (batch R): `ranch_engine`, `ranch_cart`, `ranch_car`, `ranch_springboard`, `ranch_mat_2x3`, `_4x3` and `_5x5`, `ranch_ring_lamp`, `ranch_ring_bell`, `ranch_straw_head`, `ranch_bathing_ring` |
| `ranch_kitchen.py` | The ranch's kitchen and garden (batch R3): `ranch_stove`, `ranch_pot`, `ranch_dishes`, `dock_rod`, `ranch_fish`, `harvest_basket` |
| `ranch_sewing.py` | The ranch's sewing room (batch R4): `ranch_sewing_machine`, `ranch_loom`, `ranch_dye_pot`, `ranch_mirror` |
| `ranch_clothes.py` | Pets' clothes (batch R4): `clothes_ice_wings`, `clothes_leaf_cape`, `clothes_quill_cap` |
| `ranch_life.py` | What the pets play and work with (batch L): `ranch_ball`, `ranch_drum`, `ranch_banner`, `ranch_cup`, `ranch_referee`, `ranch_guitar`, `ranch_crate`, `ranch_roof_patch`, `ranch_rod`. `--pet` draws each on a pet |
| `ranch_blockbench.py` | Nothing by itself: takes the ranch's models through Blockbench, one after the other. Validates, draws and exports them, and touches no other tab |

**What code has to know**

- **The Paper Dragon** (`paper_dragon.py`, 4.6 × 4.2): the whole head, in the paper of its building. Its neck is fourteen hoops, `neck_1` to `neck_14`. In a fight `PaperDragonRenderer` lays them along a curve from the head to `neckBase`; without a neck base they lie as the animation has them. In round 3 the head goes round the court, and `neck` follows.
- **Tall Tale** (`tall_tale.py`): flat, drawn at twice its size on the screen, with its paw and its jaws as two pictures of their own (`tall_tale_paw.png`, `tall_tale_jaws.png`) where the attack lands. `TallTaleRenderer` does both.
- **The Stapler** (`stapler.py`, 2.6 × 2.2): `telegraph_bite` 1.0, `attack_leap` 0.6 (lands at 0.3), `stuck` (loop, jaw in the floor), `telegraph_strip` 0.8, `telegraph_clack` 1.0 (hits at 0.1 and 0.4), `telegraph_tab` 2.0 (its foot on the red). `stunned` is on its back.
- **The Ghostwriter** (`ghostwriter.py`, 4.0 × 6.0): `telegraph_capital` 1.2, `_roller` 1.1, `_stops` 1.0, `_page` 2.0. The `roller` is gone from 0.15 to 0.55 s of `attack_roller`, while the real one crosses the court. Its hood is `box_1` to `box_3`. The letters are blocks.
- **The Frontier's horse** (`horse.py`, 1.4 × 1.6, a vanilla horse's seat): `idle` 4.0, `walk` 1.0, `gallop` 0.5, `burst` 0.4, `graze` 5.0 and `swim` 1.0 are loops, `jump` is 0.9. Textures `horse` (red), `horse_teal`, `horse_gold`, `horse_plum`. Nothing on it glows: no glow layer. The bones and gaits are shared with `clockwork_horse.py`.
- **The clockwork horse** (`clockwork_horse.py`): `idle`, `gallop`, `rocket` 1.0 (the warning, while it runs), `boost` (loop, as long as it burns), `overheat` (loop), `jump` 0.9, `rocket_off` 1.6, `happy` (loop, without the rocket).
- **The tin targets** (`tin_targets.py`: `target_can`, `target_bottle`, `target_duck`, `target_bandit`, `target_townsfolk`): `idle`, `hit` 0.3 (holds: flat ones fold down backwards, the can is dented, the bottle is in pieces), `up` 0.25 (not the bottle). The gold duck is the texture `target_duck_gold`. No glow layer.
- **The Express** (`express.py`, 4.6 × 6.2, 11 long): `telegraph_charge` 2.0, then `attack_charge`, a loop for as long as it runs; `yanked` 0.6 is the crash into the buffer, and in `stunned` the plough is folded up and `firebox` hangs open behind. `telegraph_steam` 1.1, `telegraph_cinders` 1.0 (coals at 0.05, 0.25, 0.45 of the attack), `telegraph_whistle` 1.5 (0.1 to 0.7 of the attack). Its wheels go round once in `move`, which is 6.7 blocks. The Keeper stays in the cab and waves.
- **Quickdraw** (`quickdraw.py`, 0.8 × 1.9): `telegraph_draw` 1.2, `attack_draw` 0.6 (the shot at 0.05), `stunned` is a loop of 1.0. In the clear it holds nothing: `gun` shows only while it shoots, `loose` only while it fumbles.
- **The Barker** (`barker.py`, 2.8 × 4.2): for each of `hat`, `megaphone`, `left_hand`, `right_hand` a `telegraph_` of 1.0 (its target stands from 0.3), an `attack_` of 0.5 (the cork leaves at 0.05) and a `hit_` of 0.5, for a target hit in time. `cabinet_open` 3.0: he turns round, the doors are open from 0.55 to 2.55. `break` 2.0, `freed` 4.0, `happy`.
- **Odds-On** (`odds_on.py`): his origin is the top of the saddle and his legs hang below it, so he rides without an offset of his own. `idle`, `gallop`, `boost`, `overheat`, `beaten` and `happy` are loops that go with the horse's. `rocket` 1.0, `telegraph_bale` 1.0 then `attack_bale` 0.4 (the bale is gone at 0.1), `start` 1.4 (the pistol goes off at 0.8), `freed` 4.0 (at 2.5 and 3.0).
- **The Player Piano** (`player_piano.py`, 4.6 × 6): `telegraph_phrase` 1.0, then `attack_phrase`, a loop of 4.0 with a note every 0.5 s from 0 on (`key_1` to `key_8`, left to right for whoever faces it); `attack_reverse` is the same backwards. For another tempo play `attack_note` 0.4 for each note. `yanked` 0.6 is the hit into its open top, `stunned` the silence, `recover` 0.8 a new roll. The amplifier `box_1` is where shots come from.
- **The Stamp Mill** (`stamp_mill.py`, 5.6 × 7.4): `drop_1` to `drop_5`, 1.0 each, move one stamp and nothing else, so they need a controller of their own: it hangs and trembles, and is down at 0.8. `attack_stamp` 0.3 is the rest of the body, for that moment. A stick that goes off inside: `burst_1` to `burst_5`, with `yanked`, `stunned` and `recover` as above. Leave the second controller empty in those. **Code hides `crack_1` to `crack_5`** and shows the one that counts: no animation does it. `telegraph_beat` 1.0 before a new order; `move` 1.2 is two steps.
- **The Mail Hook** (`mail_hook.py`, 3 × 4.6): turn the whole model to its prey. `telegraph_grab` 1.0, `attack_grab` 0.4 (shut at 0.15, 4 to 5 blocks ahead of its middle). With a player: `carry` 0.6, `hold` (loop), `throw` 0.7 (lets go at 0.4); ride on the bone `held`. It hangs over its own left side. With a sack: `yanked` 0.7, `stunned`, `recover` 0.8. Its claw has long fingers with lit tips and a lamp on every side, so it is seen from across the car (james, 2026-12-29: nobody saw the hook).
- **The mail sack** (`mail_sack.py`, 1 × 1.25, 1.5 with its loop): `swing` turns about the top of the rope loop, 24 pixels above the model's origin, so put that point on the post or the claw. `idle` 2.4 (loop, on a post), `carried` 0.6 (loop, in front of whoever hooked it, and lying), `held` 1.6 (loop, in the claw). MAIL is on front and back in a red that glows, against the dark train.
- **The Drifters** (`drifter.py`): the townsfolk's bones and moves, and `roll` 0.8, a loop to follow `hide` with while they get away (one turn is 2.6 blocks). **Code shows one `hat_` bone and hides the rest:** `sheriff`, `bonnet`, `bowler`, `ten_gallon`, and the gang's `boss`, `battered`, `flat_cap`, `straw`, `narrow`, `fisher`. Paints `drifter_1` straw, `_2` brown, `_3` sage, `_4` lint. Loops of their own, with what they hold: `polish` (`hold_star`, `hold_rag`), `measure` (`hold_tape`), `read` (`hold_book`), `write` (`hold_book`, `hold_pencil`), `sleep`, `wait` (`hold_case`), `whittle` (`hold_knife`).
- **The six Keepers** (`keeper_looks.py`): `keeper_terraces` (sun hat with a tulip), `keeper_sandbox` (bucket), `keeper_cold_storage` (scarf), `keeper_cache` (diving mask and snorkel), `keeper_fine_print` (nightcap), `keeper_frontier` (cowboy hat). Geometry and texture each, 64 × 64, **no glow mask**, as the Keeper has none that glows. Every bone of the Keeper is there unchanged, and `keeper.animation.json` drives them all. The new bone is `worn`, under `body`; the scarf's end is `worn_end` and the nightcap's tail `worn_tail`, if code ever wants to swing them.
- **The Outliner** (`outliner.py`, 0.7 × 1.9): `telegraph_draw` 2.5 runs on the spot with its point on the floor; the code moves it, either way round. `sharpen` is a loop of 2 s.

**The ranch's models.** All in `entity`, geometry, animations and textures. Origin on the floor in the middle, front −Z. No glow mask unless it says so. **A bone that code turns or shows has no keys in any animation.**

- **The engine** (`ranch_engine`, 1.0 × 1.6 × 1.7): the origin is on the rails. Smoke leaves 25.7 px up and 7.5 px before the middle. `wheel_1` and `wheel_2` turn by minus for forward. The bone `rods` goes round once in `move`, which is one turn of the wheels and 1.57 blocks: set the wheels to −360° × time ÷ 0.8 there, or the rods leave their pins. `whistle` is steam from 0.05 to 0.5 s, out of the cab's roof and not the funnel. It blinks, and has a mouth for the whistle.
- **The car** (`ranch_car`, 1.0 × 0.9, 1.3 long, 1.57 with its couplings, which go into those of the next car): textures `ranch_car` (red), `ranch_car_cream`, `ranch_car_teal`. A lantern swings behind.
- **The cart** (`ranch_cart`, 1.05 × 0.8, as long as the car): lever and flag stick out over the 0.8, the flag to 1.7. In `move` the handle behind the lever is down at 0.2 s and the one before it at 0.6 s.
- **The springboard** (`ranch_springboard`, 1.0 × 0.4 × 3.0): the free end is in front (−Z), the fixed end behind. The plank's top is exactly 0.4 up and flat; only the clamp behind stands 1.5 px higher. It is three bones in a chain, `board`, `board_2` (from 6 px behind the middle) and `board_3` (from 8 px before it), so that it bends. In `spring` the tip is 6 px down at 0.1 s and 5 px up at 0.25 s.
- **The mats:** three models, not one, `ranch_mat_2x3`, `ranch_mat_4x3` and `ranch_mat_5x5`, wide × long, all 0.3 high. The cloth lies in rings, `mat_1` (outermost) to `mat_4`, `_5` and `_8`, each inside the one before, under the bone `mat`, which no animation moves. `bounce`: the middle is 9.6 px down at 0.1 s and 3 px over the top at 0.25 s, the edge stays. It needs half a block of room below.
- **The ring lamp** (`ranch_ring_lamp`, glow mask): it hangs, and its origin is 0.9 below the top of the hook. Shines to the front (−Z). `head` is code's; `sweep` swings the bones round it, 38° to each side, so use one or the other. Hide `light` when it is off. `flash` is brightest at 0.05 and 0.2 s.
- **The bell** (`ranch_ring_bell`): the bell hangs to its own left of the post. Struck at 0.05 and 0.35 s of `ring`.
- **The straw head** (`ranch_straw_head`): 0.81 wide with its mittens and 1.0 high with a hat. Show one of `hat_1` (straw), `hat_2` (bowler), `hat_3` (cap) or none. In `cheer` it hops twice, highest at 0.25 and 0.75 s. Give the ten different starting times.
- **The bathing ring** (`ranch_bathing_ring`): textures `ranch_bathing_ring` (yellow) and `ranch_bathing_ring_teal`. The ring is 1.1 across and 6 px high, the hole 9 to 10 px, open below; the head stands up to 0.8 and the beak 3 px out in front. The rocking is on a bone `ring`, which holds the head: hang a pet that sits in it on that.
- **The stove** (`ranch_stove`, glow mask; level 1 is 1.4 × 1.7, level 2 is 2.06 × 1.8, level 3 is 2.06 × 2.6): the top is 20 px up on all three, so the pot stands 1.25 blocks up, over the hobs at 9 px to each side on levels 2 and 3 and 4.5 px on level 1. The eyes are round plates on the front (`hobs`), a second pair is painted on the top. `cook`: the door rattles harder until each puff, the ring is a small bell on the front rail. Hide two of the three `level_` bones.
- **The pot** (`ranch_pot`, glow mask: specks in the broth): 0.8 without its handles and the spoon, which sticks out to 1.1. In `stir` the lid stands open on the back rim and the spoon goes round once a second. `done`: the lid leaves at 0.05 s, turns over once and is back at 0.45 s.
- **The dishes** (`ranch_dishes`): show one food, `plate` or `tin`, and `steam` or not; the foods are under a bone `food`. The feast lies on its own board on the plate. The stew's tail and the carrot sticks reach 0.6, not 0.5. `eaten` bites at 0.1, 0.35 and 0.6 s, the food is gone at 0.7 and stays gone while the animation holds.
- **The rod stand** (`dock_rod`): the rod leans to the front (−Z), so its front is the water and whoever fishes stands behind. 1.6 high. The tip is 9.5 px before the middle and 24 up, the line hangs 24 px down from it with a bone `float` at its end, and stays plumb while the rod bends. Its scale is nought in `idle`. `cast` and `bite` hold: `wait` goes on after the one, `pull` starts from where the other ends, right down at 0.1 s and jerking.
- **The fish** (`ranch_fish`): 0.74 long with its tail fin, 0.5 high with the back fin, the body alone 0.55 × 0.3. The great eye is on its own left. It rests with its belly at 0.
- **The harvest basket** (`harvest_basket`): rim at 0.46, 0.8 with everything in it. The flowers' own bone is `blooms`, under `flowers`, and stirs in `idle` (2.0 s). `gain` hops the bone `basket`, highest at 0.15 s.
- **The sewing machine** (`ranch_sewing_machine`): the wheel is at the right hand of whoever sits before it. The hanging strip is a bone `cloth_end` under `cloth`. In `sew` the cloth grows away behind the needle and the strip gets shorter until 1.4 s, then both slip back. The needle is down at 0.1 s and every 0.2 s after. `rod`, `spool` and `machine` move too.
- **The loom** (`ranch_loom`): the shuttle lies at the right hand and is over at 0.45 s of `weave`, back at 1.45. The beater is down at 0.75 and 1.75 s. Tint `cloth`; its pattern is lighter and darker gray.
- **The dye pot** (`ranch_dye_pot`): the pot is 1.06 × 0.95 without handles, 1.3 with them, and the paddle stands up to 1.4. Tint `dye` and `drips`; the bubbles are under `dye` and take its colour only if code tints them with it. In `dip` the plop is at 0.15 s and the drips have run by 0.8. The coals are nearly black with a few dull red ones, no glow mask.
- **The mirror** (`ranch_mirror`): 1.38 wide, 1.62 with the hat, 0.56 deep. The hat hangs on the post at the right hand of whoever looks in, so it stays while the glass tilts, and wobbles after it. `glint` is a bone under `glass`, seen from 3.4 to 4.3 s of `idle`.
- **The clothes** (`clothes_ice_wings`, `clothes_leaf_cape`, `clothes_quill_cap`): show one of `plain`, `fine`, `grand`. A bone's name can stand in a model only once, so everything under them ends in the look: `wing_left_fine`, `tip_left_fine`, `row_1_grand`, `quill_plain`. The animations move all three looks alike. What takes the dye hangs on bones whose names start with `dye_`, pale gray, so an undyed piece needs a colour too: ice `A6D6EA`, leaves `7AA84A`, felt `465894`. Each has one glow mask, and only `grand` has anything in it; on `dye_` bones it is white and wants the same tint. Left is the pet's own left (−X in Blockbench).
  - Wings: 23 × 14.5 × 2.7 px. Cape: the rows hang on each other, `row_3` under `row_2` under `row_1`; the collar of petals stands 2.5 px over the body. Cap: 11 × 11 × 10 px, quill at the right, tassel at the left.
- **Ranch life's props** (batch L): a pet that holds one stands behind it, at +Z, and looks the same way. All stand with y 0 at their foot, the tie excepted, so a `Prop`, which is placed by its middle, has to be let down by half the height.
  - `ranch_ball`: 11.5 px round, the bone `ball` turns about 5.75 up. `ranch_cup`: 0.5 wide with its ears. `ranch_crate`: 0.55 high when heaped, `load_1` apples, `load_2` carrots, `load_3` empty but for straw and a core.
  - `ranch_drum`: 0.7 wide and deep with the sticks and the strap (`strap`), which reach back to the pet. `beat`: left at 0.1 and 0.5 s, right at 0.3 and 0.7.
  - `ranch_banner`: the poles stand 12.1 px to each side, their red grips 3 to 6 px up, and no animation moves them. The cloth is not tied to them: if code tilts a pole, tilt the cloth too, or turn the whole model.
  - `ranch_referee`: the origin goes on the pet's front, 3 px up (0, 3, −3 on the body). The tie is 0.4 × 0.2, the whistle hangs 5 px below. `blow`: at the mouth from 0.2 to 0.6 s.
  - `ranch_guitar`: lies on its back, strings up, neck to the front. Turned by yaw −76 and roll 38 it sits across a pet. `ranch_roof_patch`: lies flat, outside up; `nailed` lands at 0.1, 0.3 and 0.5 s.
  - `ranch_rod`: upright. `rod` turns about the grip, 4 px up. It bends at `bend` and `bend_2`, and `tip`, 22.2 px up, hangs on those: take the line's start from the bone, not from a number. The jerks of `bite` are at 0.1, 0.3 and 0.5 s.

- **Legacy:** `attack_slam` is 2.0 s: down at 0.15 s, fists stuck until 1.65 s. Its fists reach 3.5 blocks wide in all.
- **Linter:** the pencil hits the floor at 0.1 s of `attack_wave` (0.6 s).
- **Uploader:** the parcel leaves at 0.1 s of `attack_lob` (0.5 s); the model hides its own from 0.15 s.
- **Crawler:** the head snaps forward at 0.1 s of `attack_web` (0.4 s). Its shape is nearly the same upside down; code turns it over for a ceiling.
- **Daemon:** a second loop, `linked` (2.0 s), for as long as its cable is on a friend. The plugs are out at 0.1 s of `attack_link` (0.5 s).
- **Speculator:** `telegraph_guess` and `attack_guess` lean to its own right, `telegraph_guess_left` and `attack_guess_left` to its left. Kicks at 0.05, 0.25 and 0.45 s of 0.6.
- **Broadcaster:** the horns snap open at 0.1 s of `attack_ring` (0.5 s). *Every fourth ring was to be purple, to be sent back. All are orange until something that only sends back purple is built (Reply All sends back any colour).*
- **Captcha:** the panels carry one, two and three pips, which is their order. Each lights with a bone of its own, `panel_1_lit` to `panel_3_lit`: code hides it once hit. `attack_shot` is 0.4 s, the shot at 0.05 s.
  Solved: `open` (0.8 s, holds), then the loop `opened` (2.0 s).
- **Guardrail:** both arms hit the floor in front of it at 0.1 s of `attack_raise` (0.6 s).
- **Kite:** `attack_dive` is a loop of 0.4 s for as long as it dives, nose slightly down; code turns the whole model along the line. `stuck` (2.0 s, loop) puts its nose 3 px into the floor.
- **Digger:** `move` and `telegraph_rise` show only the grip and a bump of sand (bone `bump`, part of the model), `idle` stands on the sand. It breaks through at 0.1 s of `attack_rise` (0.6 s) and lands at 0.35 s.
- **Bucket:** open from 0.3 s of `telegraph_throw` until 0.35 s of `attack_throw` (0.5 s); the ball leaves the claw at 0.1 s and the model hides its own from 0.15 s. Launched off: code hides the bone `bucket`, there is a whole crab under it.
- **Drift:** `attack_slide` (0.4 s, loop) and `lying` (1.5 s, loop) are flat on its belly, nose first. Code turns nothing.
- **Cold Start:** `idle` is the frozen pose, arms round itself. `attack_jump` is 0.8 s and lands at 0.45 s; code moves it.
- **King of the Castle:** code hides the bone `crown` while its rings are out. **Skipper:** code hides `anchor` while that is in the deck, and plays `slide`. **Jack:** `pop`, `duck` and `hidden` go with his lid, code shows `wheels` in round 3.
- **Mecha Grok, his arm, the false Claude:** drawn at 8 px a block, so shown at scale 2.
- **Mecha Grok:** the arms' origins go at (-8.75, 12, 0) and (8.75, 12, 0) blocks. `break_1` drops the bone `house_left`, `break_2` `house_right`, `break_3` `claude_house`: hide each once its break has played. `collapse` lets the core out at 0.6 s: hide `core`. The bone `mustache` is hidden until the last round; `mustache_on` (0.6 s, holds) moves nothing else, so it runs on a second controller. In `attack_beam` (2.4 s) the head goes from his left to his right, 0 to 2.0 s.
- **His arm:** the origin is the shoulder, exactly on the line of the upper side. In `rest` it ends 24 blocks out and 12 down and doesn't move. The floor is hit at 0.25 s of `slam`. `clamp_open` goes on a controller of its own while it rests; hide `lock` after it.
- **The false Claude:** hide `mask_1` to show the second mask, then `mask_2` for the third. `deal` lays the card down at 0.6 s, `attack_slam` hits at 0.1 and 0.45 s, `crack` splits at 1.6 s of 3.0.
- **The core:** its middle is 12 px above its origin. `attack_delete` fires at 0.05 s, `burst` comes apart at 0.55 s.
- **Thermostat:** the bone `needle` is code's alone, no animation keys it. `spawn` hides the skis until 1.45 s.
- **Driven machines** (Rough Draft, The Tutorial, King of the Castle, Thermostat): `drive_punch` lands at 0.15 s with the right arm, `drive_jump` is 1.0 s and lands at 0.75, `drive_charge` loops for as long as it charges. The Rough Draft's bone `seat` has its pivot where the driver sits.
- **Race Condition:** cut open on its own left. Code mirrors it for the other half. The cut lands at 0.15 s of `attack_slash` (0.5 s).

- **The locals:** code shows one `hold_` bone or none, and none in `sit`; all of them and `apron` are visible in the file. Three paints each, `<name>_1.png` to `_3.png`. In `hide` the cottager sinks 7 px into the floor, the ninepin lies down and needs a block of room.

- **The Skater:** `attack_jump` is the 1.3 s in the air and the landing; `attack_hop` (0.5 s) is round three's false one. `attack_eight` leans into the curves, so code turns it along its path.
- **The Concierge:** the cases on its trolley leave at 0.1 s of `attack_luggage` and are back at 0.5 s. It rings at 0.05 s of `attack_service`. `attack_express` is a loop of 0.4 s; `telegraph_express` ends leaning into it.
- **The suitcase** (`suitcase`, 0.9 × 0.65 × 0.4): lies flat, handle and tag to the front. `idle`, `slide` (0.4 s, loop), `stop` (0.4 s, once, holds).
- **The Grandfather:** the pendulum's weight is at its right side at 0.05 s of `attack_pendulum` and at its left at 0.2 s, 6 blocks from its middle in front and half a block over the floor, where it passes at 0.1 to 0.15 s. In `hop` the feet are 1.3 blocks up at 0.3 s. The cuckoo's hatch is 4.4 blocks up. `box_1` is the plate over the eyes, `box_2` the one under them, `box_3` the frame.
- **The Prompter:** `sink` ends 66 px down, all of it below the floor, and holds there; `rise` starts from that pose. `yanked` is played once (0.8 s) and ends in the pose `stunned` starts from. In `attack_lines` the three pages (`page_1` to `page_3`) leave at 0.1 s and are gone by 0.15 s, so that is where the shots begin: 1.8 blocks up, 2.7 ahead, 0.8 to its left. `telegraph_stamp` ends a block up on its hands. Its face lights up by itself in `freed` and `happy` (`shine`).
- **The Sphinx:** `idle` sits, and is 3.5 blocks high with its ears; everything it fights with starts and ends standing, 3 high. `crawl` is 2.5 high and 2.6 wide, tail behind it included. `yanked` ends in the pose `stunned` starts from; in both the tail lies straight back along the floor, its tip 5 blocks behind the origin at most. `attack_swipe` goes from its right to its left with the right paw. The body stays over the origin in `attack_pounce`: it leaves the floor from 0.1 to 0.45 s and code does the rest.
- **The Weathercock:** 3.6 high, 3.8 long and 2 wide with its wings shut, ball included; the origin is under the ball. `attack_feathers` throws forward, both wings swept in front. The key stands steeper than the tail and higher than its feathers, in a gap in the middle of the fan, so it is seen from the floor behind. `key` turns half a turn in `wound` and ends there, which looks the same as where it began. Its plates come off as `box_3a` and `box_3b`, one on each wing. `yanked` ends lying on its right side, as `stunned` and `rise` start.
- **The deck cannon** (`deck_cannon`): `idle`, and `roll` (0.4 s, loop, one turn of the wheels). It rolls muzzle first.

**Order.** A boss blocks a branch, an enemy with a stand-in blocks nothing. So:

1. The Tutorial's keys, marks and new animations ([BOSSES.md](BOSSES.md) §21): done. Then fixes to models that exist. The six branch bosses of layer 1 are done.
2. Whatever the hubs need: Claude, and the Keepers who live there.
3. The chests, second set ([CHESTS.md](CHESTS.md) §5): done.
4. Enemies, batch A, then B, then C.
5. The Sandbox: its bosses and final boss, then batch D. The King of the Castle, the Egg Timer, the Skipper, Brain Freeze, Jack and batch D: done. Left: the Sweeper (BOSSES §23), only once james has played it and likes it, and the hook's handle (§25).
6. The Terraces' second final boss, and the bosses of its two new buildings (BOSSES §1a, ROOMS §3b).
7. The first branch set's two bosses, the Catherine Wheel and the Party Popper: done.
8. The second set's two bosses, the Core Dumper and the Bit Bucket (BOSSES §33 and §35). Only once james has played them and likes them.
10. **The finale's models,** F1 to F6 ([FINALE.md](FINALE.md) §6): done, with seats in layer 3's two final bosses as well.
11. The miniature Cold Storage for the hub: done.
12. The melee and thrown weapons in 3D, Reply All among them: done.
13. Layer 3's final boss, the Thermostat (BOSSES §41): done. The Collector with its arm (§43) was done too; it left with The Cache and is parked (§42).
14. The four locals of the layers (LOCALS §5): done.
15. The branch bosses of Cold Storage: done. The Cache's three left with it. If a branch is reworked, its thread says here what its boss needs.
16. **The melee weapons with chains** ([m1b/arsenal.md](m1b/arsenal.md) §4c, style §3a). **Done** (2026-12-28): made in `art/items/melee_models.py`, seen in the game by a robot. No animation: the code swings them.
    - **Pointer** (`pointer`): a spear of about 2.9 blocks. The head is the mouse pointer, cream with a dark outline and an edge of teal light, its notch where the pole goes in. Leather in the middle, a clay foot.
    - **Tab and Shift** (`tab_shift`, and `shift` for the left hand): two curved swords of 1.6 blocks. The guard is a key of a keyboard, a wide one with Tab's arrows and a wider one with Shift's. The blades curve back like a shamshir.
    - **Legacy Code** (`legacy_code`): a slab of old stone, 2.8 blocks long and 0.7 wide, chipped at the top, moss low down, lines of code cut into both sides that still glow. It should look far too heavy.
17. **Three guns with shots of our own** ([m1b/arsenal.md](m1b/arsenal.md) §2c). **Done** (2026-12-28): `art/scripts/guns`, seen in the game by a robot. What was asked for:
    - **Rubber Duck Launcher** (`duck_launcher`): a toy that somebody took seriously. A wide short barrel of bright yellow, a clear drum with six ducks looking out, a teal collar at the muzzle.
    - **Pop-Up Blocker** (`popup_blocker`): office grey plastic with a small old monitor on top that faces the player. The magazine is a stack of windows with teal title bars.
    - **404** (`not_found`): an elegant pistol with pieces missing. Parts of the slide hang in the air where the rest should be, with teal edges. A Legendary, so it should look wrong on purpose.

18. **Seven weapons that stood in as code drawings** ([m1b/arsenal.md](m1b/arsenal.md) §4c, §4d, [MAGIC.md](MAGIC.md) §2). **Done** (2026-12-28): `art/items/melee_models.py` and `spell_models.py`, seen in the game by a robot. What was asked for:
    In the hand each has to read from the player's own eyes first, then in a slot. Teal is the light on all of them but the two wands.
    - **Git Pull** (`git_pull`): a halberd. The axe blade and the hook on its back are a branch that leaves the main line and comes back to it, with a round node at each joint. About 2.6 blocks.
    - **Ban Hammer** (`ban_hammer`): a judge's gavel grown to a war hammer. Clay and brass, the crossed-out circle glowing on both faces of the head. The heaviest thing in the game after Legacy Code.
    - **Zero Latency** (`zero_latency`): a katana with nothing on it that isn't needed. Long, narrow, dark, one line of light along the edge, a round guard, a cord of clay and cream. A Legendary by its restraint.
    - **Cherry Picks** (`cherry_picks`): three slim steel picks fanned out in one hand, a pair of shiny cherries hanging from them. The one in flight is drawn by code (`PickRenderer`), one pick with two cherries.
    - **Throw Exception** (`throw_exception`): a javelin whose head is an exclamation mark, a long clay blade and a bead behind it. In flight: `JavelinRenderer`.
    - **Heavy Load** (`heavy_load`): a stick far too thin for the boulder that is tied to its top with cord. Two small glowing eyes or runes in the stone.
    - **Dark Mode** (`dark_mode`): a black rod that holds a dark ball in a thin silver crescent. Black and silver, no purple.
    - **The seven wands of 2026-12-29,** delivered that day as drawings in `art/items/spell_models.py` like Dark Mode's, same ids and poses: **Callback** (`callback`), an ivory rod that holds a ring of
      light with a small brass ring inside it turned the other way; **Bubble Sort** (`bubble_sort`), a bubble pipe with a hoop and three bubbles leaving it; **Extended Thinking** (`extended_thinking`), a brass bow across the rod with an arrow of light drawn on it;
      **Spin Lock** (`spin_lock`), steel vanes wound round the head like a turbine; **Floating Point** (`floating_point`), a silver rod whose dark stone hangs free over the tip in a tilted ring; **Overclock** (`overclock`), a burnt
      rod with a heat sink for a head and fire between the fins; **Cutting Edge** (`cutting_edge`), the hilt of a sword with a short blade of light, a Legendary. Each has its own texture now, `textures/item/<id>.png`. Not yet seen in the game.

19. **The Legendary melee weapons, huge** ([m1b/arsenal.md](m1b/arsenal.md) §4e, style §3a). james, 2026-12-29: "proper huge models and cool models for these legendaries". Two are new and have stand-ins in `melee_models.py`, two get a bigger second version. All four also appear in the sky eight or nine times their size (`BigFx.giant`, the `fixed` pose), so they must read from 30 blocks as a silhouette.
    A model can't be longer than 48 pixels, so size comes from the poses: third person up to 1.5, and the hand pose pulled back so that the blade still fills only the right third. Keep the ids, the grip heights and the edge to the north.
    - **Singularity** (`singularity`): a sword as long as two people, about 4 blocks in the hand. Night-dark and broad, both edges light. Near the guard the blade has a round hole, and the light of the edges bends in around it as if it fell in. It should look as if it drinks light.
    - **Hard Fork** (`hard_fork`): a great trident of about 3.5 blocks whose head is a branch that forks and forks again: one shaft, two arms, four points, a round node at each joint like Git Pull's. The points are light.
    - **Zero Latency** (`zero_latency`): keep its restraint, but make it an odachi: half as long again, a longer grip for two hands.
    - **Reply All** (`reply_all`): the two arrowheads bigger and farther apart, so that the reply-all icon reads from across a room. About 3 blocks.
    - **Delivered 2026-12-29.** All four are 48 pixels long. For code: Zero Latency's grip is now at −2 to −14 (hand at −6, third person 1.25), Reply All's leather at 5 to −4 (hand at 0, third person 1.2); Singularity and Hard Fork keep the stand-ins' grips and third-person poses, and Singularity's first-person scale is 0.45. Seen in the playground's `held` run, in the hand, on the stands and as Hard Fork's giant in the sky. Opened in Blockbench the same evening: third-person heights now put the hand on the grip (the middle number of `translation` is −2.5 − (grip − 8) × scale), and what flickered or floated on the ten weapons, the wands and the guns is fixed.

20. **Six more melee weapons** ([m1b/arsenal.md](m1b/arsenal.md) §4c, style §3a). james, 2026-12-29: "many more melee". All have stand-ins in `melee_models.py` (`_stand_in`); keep the ids, the grip heights and the edge to the north. After job 19.
    - **Backslash** (`backslash`, Common): a sabre of 1.8 blocks whose blade leans like the character, with a knuckle guard of brass.
    - **Brute Force** (`brute_force`, Common): a club of 1.6 blocks, a keyboard's worth of keys hammered into its head as nails. Crude on purpose.
    - **Cron Job** (`cron_job`, Uncommon): a scythe of 2.6 blocks. Where blade meets shaft sits a small clock face, and the blade is its hand.
    - **Ping** (`ping`, Uncommon): a rapier of 2 blocks, a needle of light. The guard is rings of a signal going out, three of them, the widest nearest the hand.
    - **Force Quit** (`force_quit`, Rare): a great axe of 2.6 blocks. The blade is a window's corner with the cross of its close button cut clean through, glowing.
    - **Daisy Chain** (`daisy_chain`, Rare): a blade in five links on a chain, each link a small daisy-shaped plate with a brass middle, the last one a point. About 2.4 blocks held, and it should look as if it could go slack.
    - **Delivered 2026-12-29,** the `_stand_in` helper is gone. Hand heights are the stand-ins' except Daisy Chain, whose leather is at −4 to −13 (hand at −11, third person 0.95), so that five links fit above it. Cron Job's blade is 22 pixels to the north and Force Quit's 16, the widest of the melee weapons. Not yet seen in the game's `held` run.
21. **The five Legendary guns, a last pass** ([m1b/gun_rework.md](m1b/gun_rework.md)). Claude's call, 2026-12-31. For a local session with Blockbench, once their scripts in `art/scripts/guns` have made them: **Edge Case** (`edge_case`), **Long Context**
    (`long_context`), **404** (`not_found`), **Ship It** (`ship_it`) and **Uplink** (`uplink`). Shape and texture up to Iron's Arms' own, `living` and `reload` by hand. Bone and animation names stay, also `charge_1` and on. After that the `.bbmodel` in `art/models` is the source and the script goes.

**Waiting, after the jobs above: two weapon chests** ([CHESTS.md](CHESTS.md) §2). The Rare and the Red weapon chest (`chest_weapon_rare`, `chest_weapon_red`) share `chest_weapon`'s model and differ only by their light.
Each wants a look of its own that reads from far off, the Red one the richest, and the ordinary one should then stop being red. Same bones and animation names; in code, `ChestKind.model()`.

Bosses of any later world go before the enemies still waiting. **Hand in a job** as a brief of the kind below, in the doc that owns the design; the queue's order is changed here and nowhere else.

**Every delivery,** as the boss models do it: model and texture first, so code can go on, then the animations. `art/models/<name>.bbmodel`, geometry, animations, texture and
glowmask in their fixed places, preview pictures, and a line of notes on anything code has to know.

**The same for all enemies**

- GeckoLib Animated Model, boxes only, box UV, 16 px a block, texture 64×64 (128×128 for the Legacy), origin at the feet, front −Z. Run `geckolib_validate_model`.
- **The crew's look:** off-white casing, steel and graphite as the Token, Cursor and Spinner (palette in [m1/models.md](m1/models.md)), one glowing eye or light, and **one mistake that was copied
  into every one of them**: a leg too many, a bolt in the wrong place. Office things and tools, never weapons.
- The light is **orange** on what shoots or hits, **blue** on what makes a wave, **white** on what does neither.
- Bones: `root` (empty; only `hurt`, `spawn`, `death` move it), `body`, then the parts named below.
- Animations: `idle` 2.0 s, `move` 0.4 to 1.0 s, `hurt` 0.25 s, `spawn` 0.8 s, `death` 0.6 s, and `telegraph_` and `attack_` for each attack. The telegraph's length is the
  number given, and it ends in the pose the attack starts from.
- No real logos, no likeness to another game's monsters.

**Batch A: the first four, most different from what we have.** The Scraper's behaviour is built and it has a stand-in that can be fought, so it is no longer urgent. `art/models/scraper.bbmodel` can be opened and built on. Code needs its bones only by the animations' names, among them `dazed`.

| # | Model | Box (blocks) | Silhouette | Parts that move | Telegraph → attack |
|---|---|---|---|---|---|
| A1 | **Scraper** | 1.2 × 1.1 | A low wedge, twice as wide as high: a wide plough blade in front, a hunched box behind on four stubby wheels, two small eyes over the blade. Its mistake: a fifth wheel on its back | `blade`, `wheel_1`–`4`, `eyes` | `ram` 1.0 s: rolls back, blade down, wheels spin on the spot → full run (loop). Also `dazed` 2.0 s (loop): blade up, eyes rolling |
| A2 | **Legacy** | 2.4 × 3.6 | A towering cabinet of a machine, all shoulders, tiny head, two fists as big as its body, cables hanging. A warning note nobody can read on its chest. Its mistake: one arm is upside down | `head`, `arm_left`, `arm_right`, `fist_left`, `fist_right`, `cables` | `slam` 1.2 s: both fists overhead, leans back → down at 0.15 s, fists stuck for 1.5 s |
| A3 | **Linter** | 1.0 × 1.8 | A thin, upright fusspot behind a tall narrow shield with one slit, holding a red pencil like a spear. Its mistake: spectacles on the shield, not the face | `shield`, `arm`, `pencil`, `head` | `wave` 0.8 s: pencil up → stabs the floor |
| A4 | **Uploader** | 0.9 × 1.4 | A walking pillar box with a wide mouth on top and three thin legs, parcels sticking out. Its mistake: the address label is on upside down | `lid`, `legs_1`–`3`, `parcel` | `lob` 0.8 s: squats, lid opens → springs up, parcel out at 0.1 s |

**Batch B**

| # | Model | Box (blocks) | Silhouette | Parts that move | Telegraph → attack |
|---|---|---|---|---|---|
| B1 | **Crawler** | 0.9 × 0.5 | Flat and wide: a desk-lamp head on a body of tangled cable with six bent legs. Reads the same upside down | `head`, `leg_1`–`6` | `web` 0.6 s: head tips back → snaps forward |
| B2 | **Daemon** | 0.8 × 1.3 | A small hooded box that floats, hugging a glowing core, three plugs trailing. Sulky, not evil. White light | `hood`, `arms`, `core`, `plug_1`–`3` | `link` 0.6 s: holds the core up → plugs fly out. `idle` while linked glows harder |
| B3 | **Speculator** | 0.9 × 1.5 | A typewriter on two bird legs, its carriage sliding from side to side, a barrel where the paper comes out. Its mistake: every key is the same letter | `carriage`, `barrel`, `leg_left`, `leg_right` | `guess` 0.7 s: carriage slides to the side it will shoot at, and rings → recoil, three times |
| B4 | **Race Condition** | 0.6 × 1.7 | A tall thin runner, half a body: flat on one side as if cut from its twin. One long blade arm. One model, mirrored for the other | `arm`, `blade`, `legs`, `scarf` | `slash` 0.7 s: appears with the blade raised, holds still → one wide cut |

**Batch C**

| # | Model | Box (blocks) | Silhouette | Parts that move | Telegraph → attack |
|---|---|---|---|---|---|
| C1 | **Broadcaster** | 1.2 × 2.2 | Four loudspeaker horns back to back on a barrel with short legs, the horns one after the other higher | `horns`, `body`, `legs` | `ring` 0.8 s: draws in, horns fold → horns snap open |
| C2 | **Captcha** | 1.4 × 1.8 | A standing slab with a frame of nine tiles, three of which can light up, a small worried face on top, two hands holding the frame | `panel_1`–`3` (with glow each), `face`, `hand_left`, `hand_right` | `shot` 0.6 s: the face leans in → flash. `open` 0.8 s: the tiles fold away |
| C3 | **Guardrail** | 1.6 × 1.3 | A squat striped barrier on two feet, very sure of itself, with a lifting arm at each end | `arm_left`, `arm_right`, `feet` | `raise` 0.8 s: both arms go up → slam to the floor |

**Batch D: The Sandbox.** Bleached wood, tin and faded paint instead of the crew's casing.

| # | Model | Box (blocks) | Silhouette | Parts that move | Telegraph → attack |
|---|---|---|---|---|---|
| D1 | **Kite** | 1.2 × 0.5 | A flat diamond with a long tail of bows | `sail`, `tail_1`–`4` | `dive` 0.8 s: folds and points → a dart (loop). `stuck` 2.0 s (loop): nose in the sand, tail flapping |
| D2 | **Digger** | 0.8 × 1.4 | A toy spade standing on its blade with a face on it. Only the handle shows while it digs | `blade`, `handle`, `face` | `rise` 0.8 s: only the handle, turning → bursts up at 0.1 s |
| S1 | **Stub** (made) | 0.8 × 1.4 | A wooden toy peg with a face, hammered into the floor, and a big ring on its head to pull it out by. Only the ring and a bump show while it is in the ground. It must not be taken for the Digger: a ring, not a spade's grip | `peg`, `ring`, `face` | The Digger's names and times: `rise` 0.8 s. New: `pulled` 0.4 s (flies out, ring first), `stunned` (loop, on its side, ring spinning), `dig` 0.5 s (screws itself back in) |
| D3 | **Bucket** | 1.1 × 1.0 | An upturned bucket with six crab legs and two eyes in the gap. A real crab underneath when it comes off | `bucket`, `claw_left`, `claw_right`, `leg_1`–`6`, `eyes` | `throw` 0.8 s: bucket lifts, claw back → throws, bucket down again |

**Batch E: Cold Storage. Done.**

| # | Model | Box (blocks) | Silhouette | Parts that move | Telegraph → attack |
|---|---|---|---|---|---|
| E1 | **Drift** | 0.7 × 0.9 | A tin penguin with a wind-up key | `body`, `flipper_left`, `flipper_right`, `feet`, `key` | `slide` 0.8 s: leans back, key turning → flat on its belly (loop). `lying` 1.5 s (loop): on its belly, feet kicking |
| E2 | **Cold Start** | 0.9 × 1.7 | A tall crew machine with its arms round itself, shivering. The block of ice is drawn by code (`ColdStartRenderer`), 1.15 × 2.0 | `body`, `arm_left`, `arm_right`, `legs` | `jump` 1.0 s: shakes, crouches → in the air for 0.45 s, lands. `idle` is the frozen pose |

Seventeen models. The three we had took a page of notes each; the briefs above are meant to be enough to start, and the thread doing the work decides the rest.

**Batch R: The ranch's play things** ([RANCH.md](RANCH.md) §4). **All in the game** (`ranch/play/client`). Toys somebody made with care in a barn: painted timber, brass and tin, warm red, cream, copper green and clay, nothing sleek. 16 pixels a block. All are entities or props of ours, so no model needs `hurt`, `death` or `spawn`. Names in `geo/entity` start with `ranch_`. In the order they are wanted.

| # | Model | Size (blocks, wide × high × long) | What it is | Bones code uses | Animations | Used |
|---|---|---|---|---|---|---|
| R1 | **Engine** (`ranch_engine`) | 1.0 × 1.6 × 1.6 | A tank engine no taller than its driver: green boiler, brass dome, a tall funnel, a copper cab open at the back with a step to stand on. Two eyes and a line for its face on the front of the boiler, like theirs | `wheel_1`, `wheel_2` (turn about x, 0.5 across, code turns them), `funnel` (smoke leaves its top), `bell`, `seat` (the cab floor, 0.4 over the rails, 0.35 behind the middle) | `idle` 2.0 loop, puffing at the platform; `move` 0.8 loop, rods and a sway; `whistle` 0.6 | Railway 2 and 3, the front |
| R2 | **Car** (`ranch_car`) | 1.0 × 0.9 × 1.4 | An open wagon with two benches one behind the other, a brass rail round it, a coupling at both ends. Three paints: red, cream, teal | `wheel_1`, `wheel_2`, `seat_1` (0.38 before the middle), `seat_2` (0.38 behind), both 0.4 over the rails | `idle` 2.0 loop, `move` 0.8 loop: rattles | Railway 2 (two), 3 (three) |
| R3 | **Cart** (`ranch_cart`) | 1.0 × 0.8 × 1.4 | A mine cart somebody put cushions in, with a pump lever in the middle and a flag on a stick | `wheel_1`, `wheel_2`, `lever`, `flag`, `seat_1`, `seat_2` as in the car | `idle` 2.0 loop, `move` 0.8 loop: the lever pumps | Railway 1, alone |
| R4 | **Springboard** (`ranch_springboard`) | 1.0 × 0.4 × 3.0 | A bent plank with a cream mat at its end, on a brass roller and two coil springs | `board` (origin at its fixed end; it bends about there) | `idle` still, `spring` 0.7: down at 0.1, up at 0.25, then trembles out | Trampoline 3 (two), swimming pool 3 (two). Its top is where one walks, level with the platform's floor |
| R5 | **Trampoline mat** (`ranch_mat`) | 2 × 0.3 × 3, 4 × 0.3 × 3 and 5 × 0.3 × 5 | Dark blue cloth with a clay sunburst, springs all round | `mat` (its middle sinks) | `idle` still, `bounce` 0.6: 0.6 deep at 0.1, over the top at 0.25 | Trampoline 1 (4 × 3), 2 (three of 2 × 3), 3 (5 × 5). Lies in a frame of blocks |
| R6 | **Ring lamp** (`ranch_ring_lamp`) | 0.8 × 0.9 × 0.8 | A theatre lamp on a hook, tin outside, brass inside, four shutters | `head` (code turns it about y and x), `light` (glow mask) | `idle` still, `sweep` 4.0 loop, `flash` 0.4 | Sparring stage 3, four under the beam |
| R7 | **Bell** (`ranch_ring_bell`) | 0.6 × 0.9 × 0.4 | A brass bell on a post with a rope to pull | `bell`, `rope` | `idle` still, `ring` 0.8, struck at 0.05 and 0.35 | Sparring stage 2 and 3, at the ring's front corner. People ring it |
| R8 | **Straw head** (`ranch_straw_head`) | 0.6 × 0.9 × 0.6 | A scarecrow from the waist up on a stick: a straw sack with button eyes, a hat, two mitten hands. Four hats: straw, bowler, cap, none | `body`, `head`, `arms`, `hat_1` to `hat_3` (code shows one) | `idle` 3.0 loop, `cheer` 1.0 loop: arms up, hops; `boo` 1.0 loop | Sparring stage 3, the back rows of the benches, ten of them |
| R9 | **Bathing ring** (`ranch_bathing_ring`) | 1.1 × 0.4 × 1.1 | A rubber ring with a duck's head in front. Two paints: yellow, teal | `head` | `idle` 3.0 loop, rocking on water; `squeak` 0.3 | Swimming pool 1 to 3, one or two on the water. A pet sits in it |

**Batch L: Ranch life** ([RANCH.md](RANCH.md) §9). Props the pets play and work with at home. **All in the game** (`ranch/life/Prop`). The same toys' look as Batch R: painted timber, brass, warm red, cream, copper green and clay, 16 pixels a block, nothing sleek. All are props of ours: no `hurt`, `death` or `spawn`. A pet is 0.6 wide and 0.6 high without its gear, and its arms are two-pixel stubs, so what it holds floats in front of it or over its head. In the order they are wanted.

| # | Model | Size (blocks, wide × high × long) | What it is | Bones code uses | Animations | Used |
|---|---|---|---|---|---|---|
| L1 | **Ball** (`ranch_ball`) | 0.72 round | A patched leather ball, clay and cream, one patch sewn on crooked. As round as boxes get, and it has to look right from every side, because it really rolls | `ball` (origin in its middle, code turns it) | `idle` still | On the meadow, fetch, volleyball |
| L2 | **Fishing rod** (`ranch_rod`) | 0.1 × 1.4 × 0.3 | A stick with a cotton reel and a red cork. The line is drawn by code | `rod` (origin at its grip), `tip` (where the line begins), `reel` | `idle` 2.0 loop, `bite` 0.6 loop: the tip jerks | Fishing off the dock |
| L3 | **Apple crate** (`ranch_crate`) | 0.7 × 0.5 × 0.5 | A slatted crate, heaped. Three loads: apples, carrots, empty | `load_1` to `load_3` (code shows one) | `idle` still | Carried over the head from the field to the kitchen |
| L4 | **Winner's cup** (`ranch_cup`) | 0.4 × 0.5 × 0.3 | A tin mug somebody painted gold, with two ears and a star that is not quite in the middle | `cup` | `idle` still | The bout's winner, the race |
| L5 | **Referee's whistle and bow tie** (`ranch_referee`) | 0.4 × 0.2 × 0.1 | A striped bow tie with a brass whistle on a string, worn under the chin (front of the body at 3 pixels up) | `tie`, `whistle` | `idle` still, `blow` 0.8 | The sparring stage |
| L6 | **Drum** (`ranch_drum`) | 0.6 × 0.5 × 0.6 | A marching drum, red and cream with rope lacing, on a strap | `drum`, `stick_left`, `stick_right` | `idle` still, `beat` 0.8 loop | Whoever leads the parade |
| L7 | **Banner** (`ranch_banner`) | 1.6 × 1.4 × 0.1 | Two poles with a cloth between them, a hand-painted clay sunburst and wobbly bunting. No words | `pole_left`, `pole_right`, `cloth_1` to `cloth_3` | `wave` 1.6 loop | The parade, two carry it. The race's finish |
| L8 | **Little guitar** (`ranch_guitar`) | 0.3 × 0.2 × 0.8 | A cigar box with a neck and three strings | `guitar` | `idle` still, `strum` 0.4 loop | The singalong at the campfire |
| L9 | **Patch for the barn roof** (`ranch_roof_patch`) | 2.0 × 0.3 × 2.0 | Three crossed boards with bent nails and one that says nothing | `board_1` to `board_3` | `idle` still, `nailed` 0.6: they land one after the other | After the vending machine came through |

**Batch R3: the ranch's kitchen and garden** ([RANCH.md](RANCH.md) §3, §12b). **All in the game** (`ranch/food/client`). Props, not enemies: origin on the floor in the middle, front −Z, no `hurt`, `death` or `spawn`. **Look:** the ranch house's own things, warm: spruce, clay brick, copper, cream enamel, never the crew's casing. In this order.

| # | Model | Box (blocks) | Silhouette | Parts code shows or hides | Animations | Where |
|---|---|---|---|---|---|---|
| R3-1 | **The dishes** (`ranch_dishes`) | 0.8 × 0.5 | Nine dishes in one model, each on the same clay plate with a cream rim, readable from 4 blocks: a round loaf with a cut slice, a golden half-moon turnover, a deep bowl of stew with a fish tail sticking out, a carrot cake with a slice gone, the feast (a low board with a little of everything). For pets, on a small tin plate with a paw-less pixel face stamped in: apple slices in a fan, three fish bites on a stick, carrot sticks in a cup, a jar of honey oats | `plate`, `tin`; one of `loaf`, `turnover`, `stew`, `cake`, `feast`, `apple_slices`, `fish_bites`, `carrot_sticks`, `honey_oats`; `steam` (code hides it once cold) | `idle` 2.0 s (loop, only the steam moves), `serve` 0.6 s (drops the last 4 px, the plate rings, lands at 0.25 s), `eaten` 0.8 s (the food shrinks bite by bite, three bites, the plate stays) | On the long table in the ranch house, one for you and one for your pet |
| R3-2 | **The stove** (`ranch_stove`) | 2 × 1.6, level 3 up to 2.6 | A cast-iron stove that has a face without trying: two round hobs as eyes, the oven door as a mouth. It grows with the kitchen: small and black on four feet; a wide one of clay brick with copper rails; a cream enamel range with a copper hood and a clock | `level_1`, `level_2`, `level_3` (one shown), `fire` (glows), `door` | `idle` 2.0 s (loop, the fire breathes), `cook` 2.4 s (once: the door rattles, the lid of the pot is code's, puffs at 0.4, 1.0 and 1.6 s, a ring at 2.2 s) | Kitchen, north wall. A click opens the kitchen's screen |
| R3-3 | **The pot** (`ranch_pot`) | 0.8 × 0.8 | A copper pot with a lid too small for it and a long wooden spoon | `lid`, `spoon`, `broth` (glows a little) | `idle` 3.0 s (loop, the lid lifts once), `stir` 2.0 s (loop, for a pet at work, RANCH §9), `done` 0.6 s (lid jumps off at 0.1 s and falls back) | On the stove |
| R3-4 | **The rod stand** (`dock_rod`) | 1.0 × 1.4 | A rod in a stand made from half a barrel, a tin of bait beside it | `rod_1` to `rod_3` (bends), `line` (hidden until a cast), `reel` | `idle` 2.0 s (loop), `cast` 0.5 s (line out at 0.3 s), `wait` 1.0 s (loop), `bite` 0.4 s (bends right down), `pull` 0.6 s (fish out at 0.2 s) | End of the dock. A click casts |
| R3-5 | **The fish** (`ranch_fish`) | 0.6 × 0.3 | A plump river fish, silver and clay, one eye far too big | `body`, `tail`, `fin_left`, `fin_right` | `swim` 1.0 s (loop), `flap` 0.4 s (loop, in the air) | Under the dock while the pond has any, and in the air when caught |
| R3-6 | **The harvest basket** (`harvest_basket`) | 0.9 × 0.7 | A round basket of willow. What you have fills it | `wheat`, `carrots`, `apples`, `fish`, `flowers` | `idle`, `gain` 0.3 s (a hop) | By the kitchen door, each player's own pantry |

**Batch R4: the sewing room at the ranch** ([RANCH.md](RANCH.md) §5). **All seven are in the game** (RANCH §15). R4-1 to R4-4 are furniture: no hurt, death or spawn, and all face the way they are looked at from. Warm wood, brass and undyed linen, 16 pixels a block.

| # | Model | Box (blocks) | Silhouette | Parts that move | Animations and use |
|---|---|---|---|---|---|
| R4-1 | **Sewing machine** (`ranch_sewing_machine`) | 1.4 × 1.6, 0.9 deep | A black and gold machine with a round hand wheel, on an iron treadle table. A strip of cloth hangs off its front | `wheel`, `needle`, `treadle`, `cloth` | `idle` 4.0 (loop, cloth stirs). `sew` 1.6 (loop): treadle rocks, wheel turns twice, needle eight times, cloth creeps. Played when a piece is made or raised |
| R4-2 | **Loom** (`ranch_loom`) | 2.0 × 2.0, 1.0 deep | An upright frame with a half woven cloth on it and a bench board below | `beater`, `shuttle`, `warp_1`, `warp_2`, `cloth` | `idle` 4.0 (loop). `weave` 2.0 (loop): the shuttle goes over and back, the beater follows, the warps swap. `cloth` is a bone of its own with a pale texture, so that code can tint it in a world's colour |
| R4-3 | **Dye pot** (`ranch_dye_pot`) | 1.2 × 1.3 | A fat copper pot on three legs over coals, a wooden paddle in it, coloured drips down its side | `paddle`, `dye`, `bubble_1` to `bubble_3`, `drips` | `idle` 3.0 (loop, a slow bubble). `stir` 1.2 (loop). `dip` 1.0: a plop, a splash, the drips run. `dye` and `drips` are pale, code tints them. The coals must not be a bright orange floor |
| R4-4 | **Mirror** (`ranch_mirror`) | 1.3 × 2.2, 0.5 deep | An oval standing mirror on a swivel in a carved frame, a hat hung on one corner | `glass`, `hat` | `idle` 6.0 (loop, a glint crosses the glass). `tilt` 0.8. No real reflection: a soft pale picture of a room |

Clothes that blocks can't show well. Each hangs on the pet's bone `body` as the block version does (`subagent/client/ClothesLayer`), with its own origin where that piece's list has zero. Three looks in one model, as bones `plain`, `fine` and `grand`, of which code shows one. What takes the dye is a bone or texture of its own in pale gray; `grand` has a glow mask.

| # | Model | Box (pixels) | Silhouette | Parts that move | Animations |
|---|---|---|---|---|---|
| R4-5 | **Ice Wings** (`clothes_ice_wings`) | 22 × 14 × 3 | Two wings of long ice feathers. Plain has three a side, fine five and a rim of snow, grand seven, clear and lit from inside | `wing_left`, `wing_right`, each with `tip` | `idle` 3.0 (loop, breathes), `fly` 0.8 (loop, small beats) |
| R4-6 | **Leaf Cape** (`clothes_leaf_cape`) | 11 × 9 × 4 | Overlapping leaves in rows like scales, longer in the middle. Fine has blossoms along the hem, grand a collar of petals | `row_1` to `row_3` | `idle` 3.0 (loop), `fly` 1.0 (loop, the hem trails) |
| R4-7 | **Quill Cap** (`clothes_quill_cap`) | 12 × 10 × 10 | A scholar's cap with one great curved quill. In blocks the quill is a stair, and it should be a curve | `quill`, `tassel` | `idle` 4.0 (loop, the quill nods, the tassel swings) |

## 9. Open

- Does a flock of Pings read as fun or as nagging? They can be tried now.
- Are 20 alive at once too few for "large groups", or too many for four players' machines?
- Do modifiers belong on fodder at all, or only from cost 3 up?
