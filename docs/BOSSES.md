# Bosses

Written 2026-12-27 from the user's ask: a custom boss for every branch, in the "three times and you
win" shape of a Zelda boss, with the Hookshot carrying the whole fight in its own branch. The layer's
finale comes on top of these. Who they are follows the story (STORY.md §5e): each is the friendly machine that taught its branch's lesson, with a renovation part bolted on. You tear the
part off in three rounds and it is itself again. **You never kill one.** Names are ours, and are translation keys.

## 1. Rules for every branch boss

1. **One idea: the one the branch just taught.** The boss is the branch's last exam.
2. **Three rounds.** Each round you *open* the boss using that idea, then hit it with whatever you carry until a piece
   of the renovation breaks off and the room changes. The third time, all of it is off and the helper is free.
3. **Every starting weapon reaches the opening,** melee too, from the place the round takes you to and not from below it (playtest three).
   **Opening it is the skill, damage is the build.** Shut, it takes nothing and says so (a clink, no
   number). Open, everything hurts it. A strong build ends a round in one opening, a weak one in two or
   three. No build skips a round: health stops at the end of the round it is in.
4. **Each round asks for the same idea in a harder way,** never a new one: do it, do it under a
   condition, do it while the floor is against you.
5. **It shows how.** The part to use glows orange-white and faces you when it can be used. If nobody has opened it for 25
   seconds, Claude gives a hint in chat.
6. **Only tools the player must have.** Two of three open branches are finished in any order, so a boss can rely on:
   the double jump, the starting items, and what its own branch hands out. Anything else makes it easier, never possible.
7. **Falling costs a heart and a half and a few seconds**, not the fight. Losing is losing to the boss.
8. 90 seconds to 2½ minutes for one player. Health +60% per extra player.
9. **It pays a bounty when it falls:** whatever its branch has left of the 200 Tokens a branch pays, but the 10 its wool gives. That is 35 for a boss after many fights and over 100 for one after few,
   half as much again on each further layer ([LOOT.md](LOOT.md), "Income"). Nothing to set for a new boss: put its fight in the level's `bosses`, and the level's fights decide the sum.

## 1b. Bullet hell, from the second layer on

**Asked for** (james, playtest of 2026-12-28): "more complex and difficult bullet hell segments for our layer 2 3 and especial when we build it layer 4 bosses", and of the Skipper: "almost perfect it just needs some seriously more intense bullet
hell sections". How it is done is **Claude's call:**

- **Every boss outside The Terraces has one** (`Barrage`), branch boss or final. The Terraces' bosses teach, and keep their own few shots. A boss seen only from the side (Tall Tale) has none.
- **It is a part of the fight, not an attack.** Every few seconds while the boss is up, 4 seconds of shots in a pattern come from it, on top of whatever else it does. One second of warning that is the same everywhere: a bell, an orange ring that
  closes on it, a flash. So the opening is still found the boss's own way, now with the floor against you.
- **It stops and its shots are gone the moment the boss is down.** Whoever opened it gets to hit it.
- **Six patterns, each with a way through that is seen, not guessed:** a spiral that turns back halfway, two spirals against each other, rings by turns fast and slow with every third one blue along the floor, a wall with one gate that goes round,
  petals, and fans at every player that come by turns with and without a shot in the middle. Orange and blue mean what they always mean.
- **A boss has three or four of them** (the table in `Barrage`). Round 1 knows the first, round 2 the first two, round 3 all. From round 2 every other one is two at once, always fans with something else, never two that both pin you down. The Mail Hook has only fans: on its narrow roof a ring with one gate has no way through.
- **Rests between them:** 9 s, 7 s, 5 s by round. A fifth shorter and one step thicker in the run's third layer and later (`BossEntity.setDepth`). The Skipper rests 0.6 of that, final bosses 0.8, The Express 0.75.
- **3 damage a shot.** Up to 90 shots a player in the air, against 40 anywhere else (COMBAT_AND_ITEMS §1 rule 4).
- **Layer 4's bosses** get kits of their own when they are built: a line each in the table, and `pace` below 0.6.
- **Not played by a person yet.** A game test sees one fire and stop. The numbers are first guesses.

## 1a. Final bosses: several for every layer

**Decided** (james, 2026-12-27): every layer has a custom final boss, and in time "multiple different final bosses for each layer", like the buildings at the landmark spots. "they dont need unique arenas or anything." So one is picked per run, and all
of a layer's share its finale arena. The rest is **Claude's call:**

- **Who picks:** the seed, from the layer's own list (`Layer.finals`). The run keeps it, so one that is left and picked up again has the same one. Once a layer has two: not the one you had last time. That part isn't built yet.
- **The arena is a plain promise:** a middle, a radius, whether it has piers, and where the Keeper goes afterwards (`Site.examFloor`). A boss uses nothing else of the map. What it needs, it sets through `FinaleFloor` and takes away again, piers
  too if it asks for them. Then any final boss can fight in any layer's arena, and adding one touches no terrain.
- **The same for all of them:** three rounds. The Keeper is inside and you can see them, and the last hit lets them out (`FinalBossEntity`). They walk to `examFloor.keeperGoes` and wait there: talking to them takes the party to the next layer, and nothing else does (GAME_DESIGN §2.3a). So that spot has to be somewhere a player can walk to and stand at. The Challenge of the Mountain makes it tougher and hit harder (`FinalBosses.fight`).
- **How it is beaten is its own.** It gets the list of finished branches and may use it or not. Whatever it asks for, everybody surely has: their weapons, the double jump, and what the fight itself puts on the floor. Never a branch's tool, because
  tools stay in their branches. The Tutorial uses the list for the bosses you freed (§15), and that is its unique thing, so no other one copies it.
- **Adding one:** its class on `FinalBossEntity`, its model, its texts (`entity.killclaude.<id>`, `killclaude.boss.<id>.enter`, `.round1`, `.round2`), one line in its layer's `finals`, and a button. `finale/<branch>/<branch>/<id>` in `RunCommands` starts
  that one with those branches finished.
- **They must differ in how you fight them,** not only in looks: one big thing, several small ones, one that moves the floor.
- **Its attacks are its own.** james, on The Tutorial sharing one with a branch boss: "a nice homage", but "it should at least get its own texture and look". So most of a final boss's attacks appear nowhere else, and one that is borrowed looks and sounds like this boss.
- **Each has one thing that is unique to it,** "a cool element" (james).
- **You know which one it is** before you ring: a poster at the bell and one line from Claude. Comes with a layer's second one.

| Layer | First | Second | Later |
|---|---|---|---|
| **The Terraces** | **The Tutorial** (§15). Built, with attacks of its own, and the bosses you freed come to help | **The Welcome Party** (**Proposed**): three party machines, and the Keeper is in one of them. Each round they mix themselves up like cups on a table. Hit the wrong one and it bursts into a fight; the right one opens. One against many, where The Tutorial is one big machine | More when both are fun |
| **The Sandbox** | **The King of the Castle** (§30). Built. Whoever stands highest is king: climb its towers, and it jumps after you | One line in `SandboxLayer`, its class and its model | |
| **Cold Storage** (layer 3) | **The Thermostat** (§40). A dial that swings between two tempers, and the floor with it: knock its needle back | | |
| **The Frontier** | **The Express** ([layers/frontier/GAMES_AND_FINALE.md](layers/frontier/GAMES_AND_FINALE.md), "The Express"). Built. A locomotive on a turntable that is yours: throw the levers so that it runs into the buffer, and the buffer moves in a different way in each round | | |

**Is it good enough to end a layer?** Ask of each: do you see it from far off before the fight? Does the arena change each round? Is there one moment you would tell a friend about? Does it look and sound bigger than any branch boss? Does the ending
last as long as it deserves?

## 2. The set

| Branch, and its lesson | Helper | The idea | How it opens | What changes each round |
|---|---|---|---|---|
| **Line of Sight**, "looking up" | **The Stargazer**, a floating telescope eye | Hookshot | You hook it and drag it out of the air | It stamps slabs of the floor away and others come back: three slabs, then two |
| **Containment**, "sharing the playground" | **The Hall Monitor**, a big toy guard with a gate for a shield | Pure combat | Bait its charge into a post | It loses the gate, then its patience: faster, longer strings |
| **Moving Parts**, "getting around" | **The Stationmaster**, a toy engine clamped to the pole in the shed | Riding platforms | Its coupling can only be knocked loose by someone level with it, off a lift | It climbs higher, and what you ride runs faster, then the other way |
| **Load Test**, "lifting with your knees" | **The Dockhand**, a crane claw on rails | Heavy things | It throws crates at you; push one onto a lit plate, it reaches for it and the press comes down | Fewer plates, and it starts taking crates back |
| **The Drop Tower**, "trying something scary" | **The High Striker**, a fairground strength machine | Height | Fall on its pad from high enough to ring the bell | It takes a higher stand each round, with more wind |
| **The Clock Tower**, "being on time" | **The Grandfather** ([its page](layers/onboarding/CLOCK_TOWER.md)), a grandfather clock | The hands of a clock you make leap | He hops over the hand when it is on time; ring a bell and it comes early | He hears leaps from far away, then there are two hands |
| **The Playhouse**, "speaking up" | **The Prompter** ([its page](layers/onboarding/PLAYHOUSE.md)), a prompter's box | Ropes that let scenery down | Its own shout comes back from scenery in front of it | It picks places without scenery, then the shout blows the flat away and takes two |
| **The Greenhouse**, "looking after something" | **The Gardener**, in the middle of its garden | Water level | Flood the garden and swim up to its bloom | It takes more valves, and roots hold them shut |
| **Garbage Collection** (The Sandbox), "letting go" | **The Sweeper**, a street sweeper that can't leave anything lying about | Hookshot, things that fall | It runs under whatever is about to fall; a weight on its lid opens it | One weight, then two soon after each other, then three |
| **Pull Request** (The Sandbox), "asking for help" | **The Stacker**, sitting on a pile of drawers | Hookshot, things you pull | From up on a wall drawer you pull it off the pile | The handle is in front, then behind, then there are two |
| **The Hourglass** (The Sandbox) | **The Egg Timer** (§26) | Sand that runs out | It gets stuck in the neck when it stands on the ring as the sand goes | It hops, then the glass runs by itself |
| **The Toy Boat** (The Sandbox) | **The Skipper** (§28) | A deck that tips | It slides into the mast | An anchor to knock loose, then waves |
| **The Buried Pyramid** (The Sandbox) | **The Sphinx** ([its page](layers/sandbox/PYRAMID.md)), a stone cat | Keys that come out again | It goes into an open tunnel, and the gate shuts on its tail | It looks who waits at the lock, then wants both ends open |
| **High Noon** (The Sandbox) | **Brain Freeze** (§36), an ice lolly | Sunlight | A beam from a mirror melts its ice | It ices the mirrors over, then the sun moves |
| **The Toy Chest** (The Sandbox) | **Jack** (§38), a jack-in-the-box | Throwing | A rally with one of his own crates | He hides under his lid, then his box rolls away |
| **The Heist** (The Frontier) | **The Mail Hook** ([its page](layers/frontier/README.md), §5e), a crane arm on a mail van | Hookshot, things that go past | Its claw holds one thing: a mail sack, thrown at it or left where it reaches | It keeps its claw shut between grabs, then there are no more posts and it throws its own mail |
| **Last Call** (The Frontier) | **The Player Piano** ([its page](layers/frontier/README.md), §5c), an upright that plays itself | Tool Use, kegs | A keg thrown into its open top tears the roll | It takes two kegs, then the bar's shutter is over its top and two more kegs on brass plates hold it up, as its branch's stockroom taught |
| **Layer finale** | **The Tutorial**, with the Keeper locked inside | None. The bosses you freed | Three rounds. In the first two a boss you freed comes to help you knock it over; the last is yours alone, with plain combat and the double jump | It tells you what to do, then lies about it, then says nothing. The last hit opens it and the Keeper climbs out |

One is pure combat (Hall Monitor), one is combat with height (High Striker), two are about the room (Stationmaster,
Gardener), two about a thing you handle (Stargazer, Dockhand). No two open the same way.

**Tools stay in their branches.** No other arena may need one, and the finale doesn't either: its Line of Sight lesson is a
handle you run up to and hit.

**Starting the finale.** Two wools of three are enough. The second one makes the monument ready, and the party
starts the finale there itself, so "one more branch, or go now?" is a real choice. Doing the third branch first gives the
finale's last round an easier way in.

**Build order:** the Stargazer first, with the shared boss code. Then the Hall Monitor, because it needs no
new room. The others follow with the branch rebuild after the story.

## 3. The Stargazer

A telescope that floats, in the observatory at the end of Line of Sight. It taught people to look up. Now it has a gray box
clamped round it and a cold lamp where its lens light was, and it stares at whoever comes in. The room: a round floor of **six slabs round a middle**, like the petals of a flower, over a drop. An anchor hangs over
each slab and one higher up in the middle, and the way out is above. The ledge by the entrance never goes.

**Reworked 2026-12-30** after james played it: hooking it down is "great", but "the bosses attacks and telegraphing is bad", and the arena should be in the fight more, "like platforms change during the fight more so you are
encouraged to swing around more using the hookshot during the platform change and attacks reworked around that". The three hooks are as they were. What it does to you, and the floor, are new. How is **Claude's call**.

**The idea: it takes the floor away, so the anchors are where you live.** Every attack is answered best from an anchor, and one of them takes the anchor.

**Shut:** it hovers about nine blocks up and turns to keep its eye on someone, slower than you can run round it. It can't turn while it warns or attacks.

| Attack | Warning | What it does | Answer |
|---|---|---|---|
| **Stare** | 1.2 s. A white fan on the floor shows all it will pass over, with a bright line on the edge it starts from | Its lamp draws that line on the floor, and the line goes round through the fan in 1.5 s, like a skipping rope. 3 damage, once | Jump it, or be on an anchor. Close under the lamp is safe |
| **Stamp** | 2 s. It rises and looks down. The slabs that will go crack, and a white fan fills on each | It stamps the air and the cracked slabs fall, with whoever stands on them. They are back later, and not the same ones | Walk to a slab that isn't cracked, or take an anchor. Hooking it down in those 2 s saves the floor |
| **Blackout** | 1.5 s. A thread of light from its lamp to the anchor, which sparks | The anchor you hang on goes dead for 5 s | Let go and take the next one |

It stamps when the floor has been left alone for 15 s, 10 s and 8 s by round. Whoever hangs from an anchor gets a Blackout, not twice in a row except with no floor and in round 3. Otherwise it stares.

**Three rounds**

| Round | Floor | What its stamp does | How to hook it | Teaches |
|---|---|---|---|---|
| 1 | All of it, with cover | Every other slab is gone for 8 s. The middle stays, so you can always walk | After a Stare its eye stays open, straining, for 3 s. **Hook the eye** | It can be hooked at all, and cracked floor falls |
| 2 | The middle is gone. Three slabs, every other one | All three go. For 4 s there is no floor, and it puts out anchors. Then the other three come | There is a **handle on the back** of the box. It can't turn while it stares: swing round it on the anchors | Hooking from the right place, and living on the anchors |
| 3 | Two slabs, across from each other | Both go. For 5.5 s there is no floor. Then the next two round come | It keeps out over the slabs and the drop. **Hook the handle on top from the air**: take an anchor, let go above it, fire. Your weight brings both of you down | Swinging and hooking together |

- **Hooked right**, it comes flying down the chain (rounds 1 and 2), or you fly to it and ride it down (round 3). It crashes
  on the nearest floor that is whole and lies open for 7 seconds. **Its floor holds still while it is down.** Hooked with no floor at all, the slabs that were due come back at once.
- **Falling** costs what it always does and puts you on the ledge by the entrance. From there two anchors are in reach, and in round 2 a slab touches the ledge half the time.
- **The mark** sits on the eye or handle, and shows only while the hook would hold from where you are: orange when it comes to
  you, teal in round 3 when you go to it. If the mark was there when you fired, it holds.
- **Down, it is solid.** You ride it down standing on its lid. When the last piece bursts it pushes you off, so it can lift.
- **Round 3 asks for level with it, not far above it** (built 2026-12-27): a robot letting go beside it missed four out of
  five times when it had to be above, because you fall while the hook flies.
- **Hooked wrong**, the hook clinks off, the right spot flashes, and a line says what to do instead.
- **What to do is shown on it** (james, playtest four: "telegraphing for what you need to do with the hookshot to beat him could be better"). Teal is always your turn.
  *When it can be hooked from where you are,* a teal ring sits round the eye or handle, with "Hook the eye!" over it. Round the eye the ring closes in as the time runs out.
  *Round 2:* the parts of the slabs from which the handle can be hooked are teal, and that turns with it. *Round 3, and whenever the floor is cracked through or gone:* the lit anchors sparkle. *After 8 seconds in a round without bringing it down,* words over it say
  what to do next. Claude explains each round 7 seconds into it, instead of after 25.
- **Slabs that come back** glitter for a second first, with a chime.
- **Who joins it:** round 1 two Tokens and a Ping, round 2 a Cursor and two Pop-ups, round 3 two Pings and a Pop-up. All of them can drop ammo and healing. One more for each friend. Any boss can name its own crowd (`Site.Boss.crowd`). They are only sent to slabs that are there.
- After each round a piece of the box comes off, the next few enemies drop in, and the floor that the next round does without cracks for 2.5 s, then goes: round 2 keeps the three slabs with the most people on them, round 3 the one it lay on and the one across. It does nothing for those five seconds.
- **Free:** the last piece falls and what is left of the floor goes with it. The Stargazer wakes up, floats to the
  way out and lights it for you. It stays there and watches you go. You leave by the ceiling anchors, as before.
- **In code:** the boss decides which pieces are there (`StargazerEntity`, "the floor"); the room knows what a slab is made of (`StargazerArena`). A room without slabs (`Arena.slabs()` is 0) gets the Stare only.
- **Checked:** three game tests. A robot with the real client and the real rope fights all three rounds (`runRunSelfTest -Pboss=line_of_sight`). No person has played the new fight.

Numbers (first guess): 110 health a round, Stare 3, crash 0.

## 4. Model brief: the Stargazer

GeckoLib Animated Model, object id `stargazer`, cubes only, box UV, texture 128×128, 16 px a block. Origin at
the feet centre, front −Z. Technical rules as in [m1/models.md](m1/models.md): `hurt` keys only
`root`, telegraphs end on the pose their attack starts from, keys on a 20 fps grid, no Molang.

**Look.** Two things that don't belong together, readable from 20 blocks, blocky like Minecraft Dungeons.
- *The helper:* a rounded, stubby brass-and-cream telescope crossed with a globe. A cube-built ball with stepped corners, a short
  wide lens barrel in front with one big kind eye in it, two small terracotta fins at the sides like ears, a simple smile (two dots
  and a line) on its belly. Cream `#EFE3CE`, terracotta `#B8623F`, birch `#D9C48E`, brass `#C8963E`. Eye: dark `#2B2A33` with a warm star-yellow glow
  `#FFD36B` and a white pupil.
- *The renovation:* a flat gray box in three pieces, square, too big, clamped on crooked. Plain gray `#73767B`, darker edges
  `#55585D`, visible bolts, almost no detail. A cold white lamp `#EAF6FF` on the brow and a paper work order stuck on one side.
- *The two handles* are what you hook, so they look like the hook points in the room: dark steel with amber `#FFB52E`, glowing.
- No logos and no real branding.

Hitbox 2.6 × 2.6. Ball about 32×32×32 px, centred at y 21; with the box no wider than 46 px.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,21,0 | the ball, the smile |
| `fin_left`, `fin_right` | `body` | at the ball's sides | the ears |
| `barrel` | `body` | 0,21,−14 | the lens barrel, slides 4 px in and out |
| `eye` | `barrel` | 0,21,−18 | iris and pupil; moves up to 3 px and scales |
| `lid_top`, `lid_bottom` | `barrel` | top and bottom of the barrel | cream lids that meet over the eye |
| `box_1` | `body` | 0,21,0 | the front: brow plate with the lamp, cheek plates round the barrel. Gone after round 1 |
| `box_2` | `body` | 0,21,0 | the back half of the box, with the work order. Holds `handle_back`. Gone after round 2 |
| `handle_back` | `box_2` | on its back face | a D-shaped grip, about 10 px across, sticking out 5 px |
| `box_3` | `body` | 0,37,0 | the lid of the box, on top. Holds `handle_top`. Gone at the end |
| `handle_top` | `box_3` | on its top face | the same grip, standing up |
| `cable_1`, `cable_2`, `cable_3` | `body` | under the ball | three short hanging tripod legs, 10–14 px, loose at the joint |

Each `box_*` must look finished with the others hidden, and so must the helper with all three hidden. Eye, lamp and
grips glow (glowmask).

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 4.0 s | loop | Bob 2 px, legs sway, eye looks about, one blink |
| `move` | 2.0 s | loop | Leans 8° forward, legs trail |
| `spawn` | 2.0 s | once | Drops in with its lids shut, stops, lids open, eye finds you |
| `telegraph_stare` | 1.2 s | hold | Leans back, barrel slides in, eye shrinks to a point |
| `attack_stare` | 1.0 s | once | Five recoils of the barrel, at 0, 0.2, 0.4, 0.6, 0.8 s |
| `telegraph_drop` | 0.9 s | hold | Rises 10 px and pulls its legs in |
| `attack_drop` | 0.5 s | once | Slams down 14 px, squashes, returns |
| `strain` | 1.0 s | loop | Barrel out, eye wide (1.35×), lids forced apart, trembling. Reads as "now" |
| `yanked` | 0.5 s | loop | Tipped 25° toward the front, legs streaming behind, eye wide |
| `stunned` | 2.0 s | loop | On the floor tipped 20° to a side, eye rolling, lids half shut, legs limp |
| `break` | 1.5 s | once | Shakes hard for 0.8 s, arches, bursts open at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Shudders, goes still, blinks twice, looks itself over, then a happy full turn |
| `happy` | 4.0 s | loop | Slow bob, fins waggle, lids curved up like a smile, now and then looks up at the ceiling |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 5. The Hall Monitor

A big wooden toy crossing guard, in the test chamber at the end of Containment. It taught people to share the playground. Now
its school gate is a riot shield, and nobody may pass. Pure combat: you need nothing but your feet and your weapons.

**The room:** the round test chamber, with six painted posts in a ring at radius 13 that slide in and out of the floor. They are
cover, and they are the way to open it.

**Shut:** it walks at you and everything clinks off it.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Charge** | 1.1 s, white line on the floor, locked | Runs the line until it meets a post or the wall | Stand so that a post is behind you, step off the line late |
| **Sweep** | 0.7 s, white fan, when you are close | Swings its arm across the front | Step back or get behind it |
| **Whistle** (from round 2) | 0.9 s, white ring | Blue waves run out along the floor | Jump |

**Opening it:** a charge into a post. It crashes, the post is knocked into the floor, and it sits there dazed for 7 seconds.
A charge that meets the wall only costs it a second.

| Round | It has | Charges in a row | Posts up |
|---|---|---|---|
| 1 | Gate, shoulder plates, helmet | 1 | All six |
| 2 | Shoulder plates, helmet | 2, the second after 0.6 s | Three, every other one |
| 3 | Helmet | 3, each after 0.6 s | Two, facing each other. Another two come up after each string |

**From round 2 it doesn't run at you through a post.** Hiding behind one worked in round 1; now the post has to be behind
you, and you step aside late. If you keep hiding it whistles.

It aims again before every charge, so in rounds 2 and 3 you line up the next post while dodging the last one.
**Free:** its helmet falls off, it blows a cheerful note, waves everyone through, and stands by the open door.

Numbers (first guess): 130 health a round, Charge 5, Sweep 4, Whistle 3. It runs at 16 blocks a second.

## 6. Model brief: the Hall Monitor

GeckoLib Animated Model, object id `hall_monitor`, cubes only, box UV, texture 128×128 (256×256 if it needs it), 16 px a
block, origin at the feet centre, front −Z. Same technical rules and same gray renovation colours, bolts, cold lamp and paper
work order as the Stargazer (§4). They must look like the same people did this.

**Look.**
- *The helper:* a chunky wooden toy guard, nutcracker proportions: big square head, barrel chest, short legs, mitten hands. Cream
  face with round terracotta cheeks, two dot eyes and a wide painted smile. Coat in terracotta `#B8623F`, cream sash
  across the chest, brass buttons and a brass whistle on a cord, a flat birch cap. A brass wind-up key in its back.
- *The renovation:* a gray barred gate held in front as a shield, too big and slightly crooked; two square gray shoulder plates; a
  gray box helmet with a slit and the cold lamp, hiding the whole face.
- No police look, no badges, no real branding.

Hitbox 2.2 × 3.6. About 58 px tall, body no wider than 36 px, the gate up to 44 px wide.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,14,0 | chest, sash, buttons |
| `head` | `body` | 0,38,0 | face, cap |
| `arm_left`, `arm_right` | `body` | at the shoulders | arms with mittens. Left holds the gate, right sweeps |
| `leg_left`, `leg_right` | `root` | at the hips | short legs |
| `key` | `body` | on its back | wind-up key, turns about Z |
| `whistle` | `body` | on the chest | whistle on its cord |
| `box_1` | `arm_left` | at the left hand | the gate. Gone after round 1 |
| `box_2` | `body` | 0,34,0 | both shoulder plates and the work order. Gone after round 2 |
| `box_3` | `head` | 0,38,0 | the helmet with the lamp. Gone at the end |

Each `box_*` must look finished with the others hidden, and so must the helper with all three hidden. Lamp and key hub glow.

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Stiff toy breathing, key ticks round |
| `move` | 1.0 s | loop | Heavy tin-soldier march, two steps |
| `spawn` | 2.0 s | once | Marches on the spot, stamps, raises the gate |
| `telegraph_charge` | 1.1 s | hold | Lowers behind the gate, paws the floor twice, key spins fast |
| `telegraph_again` | 0.6 s | hold | The same pose at the end, reached fast from a skid |
| `attack_charge` | 0.4 s | loop | Full run, leaning 20° forward |
| `telegraph_sweep` | 0.7 s | hold | Right arm far back, body twisted |
| `attack_sweep` | 0.5 s | once | Arm across the front, contact at 0.15 s |
| `telegraph_whistle` | 0.9 s | hold | Whistle to the mouth, chest swells |
| `attack_whistle` | 0.6 s | once | Blows and stamps, contact at 0.1 s |
| `skid` | 1.0 s | once | Heels in, arms wheeling, back to standing |
| `stunned` | 2.0 s | loop | Sitting on the floor, legs out, head rolling, key hanging slack |
| `break` | 1.5 s | once | Starts seated, shakes 0.8 s, bursts at 1.0 s, on its feet at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Pats itself, finds its cap, salutes, one happy hop |
| `happy` | 4.0 s | loop | Sways and waves people through with the right arm |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 7. The Stationmaster

A round little toy engine that ran the shuttles in Moving Parts. It taught people to get around. Now it is clamped to a pole
in the middle of the engine shed and runs the timetable for itself.

**The room:** the engine shed: radius 17, a turntable round the pole, three lifts with ledges at 8, 14 and 20 up. At 8 and at
14 two round decks circle the pole, so a sword can reach it. The gap from the ledge is under four blocks: a robot on real keys
missed every jump when it was five and a half.

**Shut:** it hangs on the pole at one ledge's height, turning to face someone. An amber coupling on its back holds it there.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Steam** | 1.0 s, white fan | A jet of steam across the front, at its own height | Be behind it, or ride past |
| **Luggage** | 0.9 s, white rings on the floor | Three trunks drop where people stand | Keep moving |
| **Whistle** (from round 2) | 0.9 s | The decks go half as fast again for 6 s | Watch your step |

**Opening it:** hit the coupling, with anything, from a deck at its height, or in a jump off one, while you are behind it. A ledge by the wall
or a jump from below doesn't count, so nothing is a way round the decks. A sword reaches it from the middle of a deck and closer: the
coupling is a weak spot of its own (`KitTargeting.WeakSpot`), with 2.6 blocks of reach around it, because the engine itself hangs on the far side of
the pole. A shot of any kind, bullet, bolt or beam, counts within one block of it: without that, one that was aimed well flew through the coupling into the pole. It can't turn from the start of an attack until it has its breath back, about 4¼ seconds. It slides down the pole, crashes on
the turntable and lies there for 7 seconds.

| Round | Where it hangs | What you ride |
|---|---|---|
| 1 | 8 up | The decks go round slowly |
| 2 | 14 up | Faster |
| 3 | Changes between 8 and 14 with every whistle | Faster still, and the other way after every whistle |

Its helpers are Cursors, which blink to wherever you stand, level with you. Tokens got stuck under the turntable. A room without ground spots for
helpers gets Cursors by itself.

A fall costs nothing here: you land on the turntable. **Free:** it rolls once round the turntable, whistling, and calls a lift
down for you.

## 8. Model brief: the Stationmaster

GeckoLib Animated Model, object id `stationmaster`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a stubby toy steam engine standing upright on its back bumper, like a round teapot: short fat boiler as a body, the smokebox
  door as its face with two dot eyes and a smile, a brass funnel on top wearing a flat station cap, four small birch wheels at the
  sides, two short piston rods as arms. Cream, terracotta, birch and brass. No likeness to any known engine character.
- *The renovation:* a gray clamp round its middle that holds it to the pole, a gray cowcatcher over its mouth, and a gray box on
  the funnel with the cold lamp. The coupling on the back of the clamp is dark steel with a glowing amber pin.

Hitbox 2.6 × 3.0. The pole passes 24 px behind the middle, so nothing but the clamp may reach further back.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,20,0 | boiler and face |
| `funnel` | `body` | 0,38,0 | funnel and cap |
| `arm_left`, `arm_right` | `body` | at the sides | piston rods |
| `wheel_1` to `wheel_4` | `body` | at each hub | wheels, turn about X |
| `box_1` | `body` | 0,10,−14 | the cowcatcher. Gone after round 1 |
| `box_2` | `funnel` | 0,42,0 | the box with the lamp. Gone after round 2 |
| `box_3` | `body` | 0,20,0 | the clamp. Gone at the end |
| `coupling` | `box_3` | on its back | the coupling and pin |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 2.0 s | loop | Chugs gently, puffs its sides |
| `move` | 0.8 s | loop | Climbing: wheels turn, body strains upward |
| `spawn` | 2.0 s | once | Slides down into place, clamp snaps shut |
| `telegraph_steam` | 1.0 s | hold | Draws in, sides swell, funnel tips back |
| `attack_steam` | 1.0 s | once | Blows out forward, trembling, 0.1 s to 0.8 s |
| `telegraph_luggage` | 0.9 s | hold | Both arms up, looks up |
| `attack_luggage` | 0.5 s | once | Arms slam down |
| `telegraph_whistle` | 0.9 s | hold | Rises, cap lifts |
| `attack_whistle` | 0.6 s | once | Shrill shake, cap spins |
| `yanked` | 0.5 s | loop | Sliding down, wheels spinning backward, arms up |
| `stunned` | 2.0 s | loop | Lying on its side, wheels turning slowly |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s, upright at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Looks at its own wheels, tries them, a happy bounce |
| `happy` | 4.0 s | loop | Rocks, puffs, tips its cap |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 9. The Dockhand

A toy crane that stacked the crates in Load Test, hanging from the rail over the yard. It taught people to lift with their
knees. Now a gray counterweight makes it throw things.

**The room:** the yard, 37 by 37, open floor. The press hangs in the middle, in two halves with the rail between them. On the floor
there is a plate on each of its four sides, seven blocks out. Six crates stand by the walls. A lit plate is bright, a plate with a crate on it green.

**Shut:** it hangs from the rail on a long chain, six blocks up, and runs along the rail to stay near someone.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Drop** | 1.0 s, white disc where it will land, 2.2 across from the middle | Throws a crate at you. The crate stays: it is yours now | Step out, then use it |
| **Swing** | 0.9 s, white line of 20 blocks through you | Swings low on its chain like a wrecking ball. Any direction, not only along the rail | Step off the line |
| **Snatch** (round 3) | 1.2 s, the claw opens over a crate | Takes the crate nearest a lit plate, and throws it next | Hit it and it lets go |

A swing comes once in round 1 and twice in a row after that. It never throws a crate onto a plate: the pushing is yours to do.

**Opening it:** push a crate onto a lit plate. The plate slides it under the press. It can't leave a crate alone: it rushes there and reaches
down for it, and the press comes down on it. The press stops well over a player's head, so it never hurts anyone. The Dockhand lies there for
7 seconds. The crates on the plates are used up.

| Round | Plates lit |
|---|---|
| 1 | All four, one is enough |
| 2 | Two across from each other, both needed. A plate that has had its crate stays green |
| 3 | One at a time, moving on every 12 seconds |

It throws a crate that is out of play, or else it fetches the one furthest from everybody. So there is always one to be had, and the fight can't get stuck.
**Free:** it goes back on its rail by the way out, and waves.

## 10. Model brief: the Dockhand

GeckoLib Animated Model, object id `dockhand`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a toy crane cab hanging from a trolley: a round-cornered cream cab with a big windscreen face (two dot eyes, a smile
  on the bumper under it), terracotta roof and a birch hard hat. Under it a thick brass arm ending in a three-fingered claw, like a
  mitten. The trolley has two brass wheels that sit on the rail.
- *The renovation:* a gray counterweight block strapped to its back, a gray shutter over the windscreen, and gray steel talons over the
  claw's fingers. Cold lamp on the shutter, work order on the counterweight.
- No real crane brand.

Hitbox 3.0 × 3.2. The top of the trolley wheels is 52 px up. The rail and any cable above that are the room's.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `trolley` | `root` | 0,50,0 | trolley and wheels. Stays level |
| `body` | `trolley` | 0,46,0 | the cab, swings from the trolley |
| `arm` | `body` | 0,22,0 | the arm |
| `claw_1`, `claw_2`, `claw_3` | `arm` | at each knuckle | the fingers |
| `box_1` | `arm` | 0,8,0 | the talons, open with the fingers. Gone after round 1 |
| `box_2` | `body` | 0,36,−14 | the shutter with the lamp. Gone after round 2 |
| `box_3` | `body` | 0,34,14 | the counterweight. Gone at the end |

If the talons must follow each finger, use `box_1a` to `box_1c` under the claws and say so in the notes.

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Sways, fingers flex |
| `move` | 1.0 s | loop | Rolls, cab trailing behind |
| `spawn` | 2.0 s | once | Rolls in and brakes, cab swings, claw snaps |
| `telegraph_drop` | 1.0 s | hold | Arm drawn up, claw shut round a load |
| `attack_drop` | 0.5 s | once | Claw springs open, cab bounces up |
| `telegraph_swing` | 0.9 s | hold | Cab swung far back, claw open |
| `attack_swing` | 1.0 s | once | Sweeps down and through, back up at the end |
| `telegraph_snatch` | 1.2 s | hold | Arm lowers, claw opens wide |
| `attack_snatch` | 0.5 s | once | Snaps shut and up |
| `strain` | 1.0 s | loop | Reaching down with the whole body for something, eager |
| `stunned` | 2.0 s | loop | Flat on the floor under the press, off its rail, fingers twitching |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Rises, tries its fingers one by one, claps them |
| `happy` | 4.0 s | loop | Sways and waves with the claw |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 11. The High Striker

A fairground strength machine that cheered for everybody, at the top of the Drop Tower. It taught people to try something scary. Now it only
counts the strong ones.

**The room:** the tower's deck, 25 across, with stands over its edge at 6, 10 and 14 up. The wool is in a cage until it is free.

**Shut:** it shuffles about the deck. If you are on a stand it comes and waits below the edge, its pad toward you.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Hammer** | 0.9 s, white disc round it, 5 blocks | Bangs its mallet on the deck | Be further off, or up on a stand |
| **Pucks** | 0.9 s, white rings at your feet | Shoots pucks up that come down on the rings. They reach the stands | Step out |
| **Gust** | 1.0 s, streaks across the deck | Blows two seconds one way, over deck and stands alike | Lean into it, or jump with it |

**Opening it:** land on its pad after a fall from the stand that is lit, or from as high. The puck flies up, the bell rings, and it is
dizzy for 7 seconds. Landing on the pad never hurts. Too low, and it buzzes and a line says so.
It never moves during an attack, so a telegraph is a good moment to jump. A net brings back whoever is blown off the tower.

| Round | The lit stand | Also |
|---|---|---|
| 1 | 6 up | |
| 2 | 10 up | Gusts |
| 3 | 14 up | Gusts more often, and it goes to another corner of the stand after each attack |

**Free:** it rings its own bell for you.

## 12. Model brief: the High Striker

GeckoLib Animated Model, object id `high_striker`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a toy strength tester: a round-cornered cream and yellow striped booth as a body, with two dot eyes and a smile, on four stubby birch
  feet. From its back rises a birch board with a brass rail, a red puck on it and a brass bell on top. In front, on the floor, a big round terracotta
  pad with a glowing amber ring: that is the part to use. Two short arms; the right one holds a wooden mallet.
- *The renovation:* a gray steel block over the mallet's head, a gray shutter over the face with the cold lamp, and a gray clamp with
  weights round the board, work order on it. No numbers or words on the board.

Hitbox 3.0 × 4.0. The board and bell may go up to 104 px. The pad is 48 px across, its middle 40 px in front (z −40) and 6 px high, and lies on the floor.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,8,0 | booth, face, feet |
| `pad` | `root` | 0,0,−40 | the pad. Stays on the floor |
| `board` | `body` | 0,40,12 | board and rail |
| `puck` | `board` | 0,42,8 | the puck, slides up 52 px |
| `bell` | `board` | 0,102,8 | the bell |
| `arm_left`, `arm_right` | `body` | at the sides | arms; the mallet is on the right one |
| `box_1` | `arm_right` | at the mallet's head | the steel block. Gone after round 1 |
| `box_2` | `body` | 0,26,−14 | the shutter. Gone after round 2 |
| `box_3` | `board` | 0,60,8 | the clamp with weights. Gone at the end. The puck goes past behind it |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 2.0 s | loop | Rocks, taps the mallet |
| `move` | 0.8 s | loop | Waddles, board swaying behind |
| `spawn` | 2.0 s | once | Drops in, bounces, the bell shakes |
| `telegraph_hammer` | 0.9 s | hold | Mallet high over its head, leaning back |
| `attack_hammer` | 0.6 s | once | Down on the floor at 0.1 s, everything jumps |
| `telegraph_pucks` | 0.9 s | hold | Squats, looks up, the puck trembles |
| `attack_pucks` | 0.5 s | once | Springs up, the puck shoots to the top and drops back |
| `telegraph_gust` | 1.0 s | hold | Draws a deep breath, swells |
| `attack_gust` | 2.0 s | once | Blows forward, trembling |
| `strain` | 1.0 s | loop | Looks up, pats its pad: come on |
| `yanked` | 1.0 s | loop | The pad is pressed flat, the puck shoots up by 0.25 s, the bell swings wildly |
| `stunned` | 2.0 s | loop | Sat down, leaning, dizzy, the bell still swinging |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Looks up at its bell, taps the pad with the bare mallet, rings it, delighted |
| `happy` | 4.0 s | loop | Claps, a small ring now and then |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 13. The Gardener

A flowerpot that looked after everything under the glass. It taught people to look after something. Now it only prunes.

**The room** (**Decided**, james, playtest four: one space for puzzle, fights and boss, and only the wool up top; the shape is Claude's call): a round garden 28 across, in a pond, on the floor of the dome.
Three valves stand round it. It floods four deep and drains by itself. What the place is and how it was built: layers/onboarding/BRANCHES.md §5a.

**You learn it first.** Three thirsty flowers in pots stand between the valves, and one after another asks for water. Each opens exactly as the Gardener does in the round of the same number, because both run on the same class
(`Waterworks`). A flower never attacks, so there is time to find out how. A bush grows in the middle after each flower: the third time it is the Gardener.

| | What you learn | Then |
|---|---|---|
| Flower 1 | Turn a valve, swim up, hit the bloom while it drinks | A fight in the garden |
| Flower 2 | One valve fills half, so turn a second before the water runs out | A bigger fight |
| Flower 3 | Roots hold all valves but one. A click pulls them off, the next turns the wheel | The Gardener, from the middle |

**Shut:** it is rooted in the middle and turns to face you. Its bloom is five blocks up on a stalk, out of reach from the floor.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Lash** | 0.9 s, white fan, 70 degrees, 9 blocks | Whips a leaf across the floor | Get out of the fan, or swim over it |
| **Seeds** | 0.9 s, bloom swells | A ring of slow seeds at the height you are at, two rings from round 2 | Between them |
| **Roots** | 1.0 s, white rings at your feet | Roots come up there. In round 3 they also hold a valve shut | Step off. Pull the roots off the valve with a click |

**Opening it:** turn valves until the garden is full. It bends its bloom down to drink. Hit it from the water and it is swamped (the bloom is a weak spot
of its own, for shots too): it flops over, the water runs out, and it lies there for 7 seconds.

| Round | Water | It stands for | Also |
|---|---|---|---|
| 1 | One valve fills it | 16 s after the last turn | |
| 2 | A valve fills half | 13 s | You need two |
| 3 | The same | 12 s | Roots hold valves shut |

A valve rests for 10 seconds after a turn. In round 3 one valve is always free of roots. A shot or a hit from the floor clinks.

**A valve shows its state by its shape** (`RoomBlocks.VALVE`), not by a light: a big red wheel with yellow marks can be turned, a gray one with its gauge at empty is resting, and one with roots across it is held. Water shoots from its pipe
when it turns. It takes either mouse button, with a weapon in hand too.

**Free:** the bud round the wool opens, the leaves up the giant flower light up, and Claude says where to go. If nobody has gone up, he says it again after 35 seconds and then every 50 (PLAYTESTS, playtest four).

**Afterwards everything is dry.** Water that spreads by itself soaks fences and stairs and leaves them so. `GardenLessons.water` sets every block of a layer and puts each back as it was built.

## 14. Model brief: the Gardener

GeckoLib Animated Model, object id `gardener`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a fat round terracotta flowerpot with two dot eyes and a smile and a birch rim, full of moss. Two big leaves for arms, the left one
  holds a small brass watering can. A thick green stalk rises from the pot and ends in a big daisy bloom, cream petals round a glowing amber heart:
  that is the part to use. A tiny straw hat sits on the pot's rim.
- *The renovation:* gray shears clamped on the right leaf, a gray shutter over the face with the cold lamp, and a gray concrete collar round the
  pot, work order on it.

Hitbox 2.6 × 5.6. The pot is about 40 px across and 34 px high; the heart of the bloom at 82 px.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `pot` | `root` | 0,0,0 | pot, face, hat |
| `stalk_1` | `pot` | 0,32,0 | lower half of the stalk |
| `stalk_2` | `stalk_1` | 0,54,0 | upper half |
| `bloom` | `stalk_2` | 0,78,0 | heart and petals, facing forward and a little up |
| `leaf_left`, `leaf_right` | `pot` | at the rim | leaves; the can is on the left one |
| `box_1` | `leaf_right` | at its tip | the shears. Gone after round 1 |
| `box_2` | `pot` | 0,18,−20 | the shutter. Gone after round 2 |
| `box_3` | `pot` | 0,10,0 | the collar. Gone at the end |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Stalk sways, leaves stir |
| `move` | 2.0 s | loop | Like idle, but watchful: bloom low and forward |
| `spawn` | 2.0 s | once | The pot settles, the stalk grows out of it, the bloom opens |
| `telegraph_lash` | 0.9 s | hold | Right leaf drawn far back, pot twisted |
| `attack_lash` | 0.8 s | once | Whips across from right to left, 0.1 s to 0.4 s |
| `telegraph_seeds` | 0.9 s | hold | Bloom closes and swells |
| `attack_seeds` | 0.5 s | once | Bursts open |
| `telegraph_roots` | 1.0 s | hold | Both leaves up, pot pressing down |
| `attack_roots` | 0.6 s | once | Leaves slap the ground |
| `strain` | 1.0 s | loop | Bends the bloom down and forward to 60 px high, drinking greedily |
| `stunned` | 2.0 s | loop | Stalk flopped over forward, the bloom near the floor, water dripping from it |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Straightens, sniffs, waters itself with the can |
| `happy` | 4.0 s | loop | Sways, waters left and right |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

**The thirsty flowers** (`sprout`) are its small sisters: the same skeleton, animations and texture without the face, the hat, the can and the renovation. The model is made from the Gardener's by `art/scripts/sprout.py`; don't edit it by hand.

## 15. The Tutorial

The world's own greeter, who told every new arrival what to press. Now the Keeper is locked inside it, and you can see them through a window.

**The room:** the finale arena (layers/onboarding/TERRAIN.md §4): a round floor with four piers. You ring the bell twice,
ride the island down, and it drops in when the gates open. The fight needs only a middle, a radius and the piers, so any final exam will do for it.
It takes the slot of the four waves.

**Its three lights go first, in every round.** (james, playtest of 2026-12-28: parts of the fight were confusing, and "you should have to destroy the three lanterns on its head first with the space jump thing each time before it starts
its special branch related attack".) Three lights sit round its head, out of reach from the floor: big, orange-white and beating, with a thin beam straight up and "JUMP AND HIT THE LIGHTS" over it while any burns (drawn by `TutorialRenderer` round
the old lamp bones; a model of their own is asked for in §16). Any hit from the air puts one out, off the Space key or from a double jump, and what was fired or thrown up there still counts when it lands up to 12 ticks later. While one burns, no friend
comes and it does not run at you. Until all are out there is always a Space key on the floor: it drops keys again whenever the last Space is gone.

**Then the bosses you freed come and help.** (james, 2026-12-27, after playtest four: tools stay in their branches and the Greenhouse is being remade, so the
Tutorial no longer repeats what a branch taught. **Decided** out of three ideas.) In rounds 1 and 2, when the third light is out it stands dizzy for 3 s and one of the bosses from the first two branches you finished comes in, without its gray box, and
sets something up. You do the rest, and The Tutorial goes over. The lights stay out for that round, however often it gets up again. **Round 3 is yours alone:** the third light brings it down, and they come back on each time it is up. Nobody needs a
tool, a movement item or something remembered from a branch: each friend says what to do in teal words over it, and Claude explains it once.

| Friend | What it sets up | What you do |
|---|---|---|
| **Stargazer** | Shines a circle of light on the floor, 3.3 blocks round. It moves after 16 s | Stand behind it, so The Tutorial walks in and stands in it for 0.4 s. It looks up and is dazzled |
| **Hall Monitor** | Stands there with a stop sign. The Tutorial's other attack becomes a run at you, 1.1 s line | Get the sign between you. A pier only stops it |
| **Stationmaster** | Rails across the middle, itself at one end | Lure The Tutorial onto the rails, then hit the Stationmaster. It runs to the other end and waits there for the next go. It only pushes players aside |
| **Dockhand** | Holds up a crate | Hit it. It flies the way you hit it, and finds The Tutorial if that is within 40 degrees |
| **High Striker** | Its plate, which throws you up, most of the way to The Tutorial | Come down on its bell. It stands still while you are in the air |
| **Gardener** | A big hand wheel | Turn it five times. Left alone it creeps back, one turn in 3.5 s. Then a wave goes over the whole floor and takes its feet away. It does nothing to players |
| **Party Popper** | Lobs three powder kegs onto the floor, a teal ring round each, and three more once they are gone | Hit one roughly at The Tutorial, with any weapon. It flies there and bursts after a second. A keg also works when The Tutorial just stands next to it. The burst also breaks the giant keys near it. Players lose 3 in it, as with any keg |
| Round 3, nobody | Nothing: the lights are all there is | Put them out again. The third brings it down |

- **They come once the lights are out,** and are ready 4 s later. The lights are what gives The Tutorial time to show its own attacks first. After a try that missed, or once it is up again, a friend rests 3.5 s and most of them move.
- **Its own attacks help you with it:** it stands dizzy for 3 s after an order that everybody got right or a mark hit back, which is the moment for the train, the crate or the wheel.
- **Nothing hurts a friend,** and weapons only aim at one that wants to be hit just now.
- **Only one branch freed:** that friend comes twice. At the end everybody who helped stands there and cheers.
- **A new branch boss** needs one line in `Friend` and its part in `FriendEntity` to help here. The Grandfather and the Prompter have none yet.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Stamp** | 0.9 s, white disc, 5.5 blocks | Bangs its foot down | Be further off |
| **Pointer** | 0.8 s, white line of 18 | Its pointer stabs across the floor | Step aside |
| **Questions** | 0.9 s, its screen flickers | Two rings of slow blue question marks | Between them, or a jump |
| **Do as I say** | 3.3 s, three bells | See below | See below |
| **Falling keys** | 1.4 s, a filling white square under each | Four to six giant keys drop one after another, onto players and around them. Each sends out a ring of eight blue shots | Out of the squares, then jump |
| **Spin** | 1.0 s, arms out | Turns for 5.5 s. Orange question marks fly off in a spiral with one gap, which leads to its back. Every 2 s a purple exclamation mark floats at somebody | Follow the gap. Hit the mark |

**Its own three.** Two of three attacks are ones that only it has. Every round starts with an order, then the keys, or the spin in round 2, so that nobody beats it without having seen them. All three are the tutorial itself, gone wrong.

- **Do as I say.** A screen before its belly gives everybody an order, and what you do in the 0.35 s after the last bell counts, for each player alone. *Round 1:* what it says is right:
  `JUMP`, `STAND STILL`, `GET BEHIND ME` or `GET IN FRONT`. *Round 2:* it lies, and the opposite is right: stay on the ground, keep moving, the other side of it. *Round 3:* the screen is blank and
  its body tells: a foot up is a jump, looking about is standing still, the pointer drawn back means get behind it, a scraping foot means get in front. In rounds 1 and 2 the pose goes
  with the words, so round 1 teaches it. Wrong costs 5. **If everybody gets it right, it is dizzy for 3 s.** Its shots vanish when an order starts, so nothing else has to be dodged.
- **Falling keys** stay for 14 s, up to six. They are solid, they stop shots, and you can stand on them. One of each lot is **Space, which throws up whoever steps on it**, high enough for
  the lamps, and with a double jump for the bell. It tramples any key it walks into. None lands on what a friend needs, or on a pier.
- **Spin.** Any hit sends the exclamation mark back, with any weapon. It ends the spin and leaves it dizzy for 3 s.

**What it says.** Round 1: a line on your screen tells you the right answer to every attack. Round 2: it tells you the wrong one. Round 3: nothing. What
is painted on the floor never lies.

**The end.** The last hit opens the window's door and the Keeper climbs out, waves, and walks up the steps towards the Host Tower while the run ends. The Tutorial is itself again and says hello to you by name.
Every level of the Challenge of the Mountain adds half to its health and a quarter to its damage.

**How it is built.** `TutorialEntity` against its `Arena`. `FriendEntity` is all seven helpers, on the bosses' own models. `TutorialArena` lays the rails and the plate on the shared `FinaleFloor` (§1a) and takes them away again, so a
level only names its floor (`Site.examFloor`: middle, radius, whether it has piers, where the Keeper goes). Without piers of its own, four come up
for the fight. Practice:
`killclaude run boss finale_a`, `finale_b`, `finale_c` and `finale_d`, which have every friend between them.

## 16. Model brief: The Tutorial

GeckoLib Animated Model, object id `tutorial`. Everything technical, and the renovation's look, as in §4 and §6.

**The lamps** (`art/scripts/tutorial_lamps.py`): `lamp_1` to `lamp_3` are what you hit, in every round (§15), and james found the gray cabinet lamps too easy to miss. So each is a fat round bulb, 12 px, orange-white and all of it
in the glowmask, in a brass cage on a short stalk that stands clear of the head. Code draws the glow, the beam and the words round the first cube of each bone.

**Look.**
- *The helper:* a big friendly greeter, like a round wooden wardrobe that learned to stand. A cream egg-shaped body with terracotta trim on two short
  birch legs with big feet, and a wide cream head with a screen for a face: two dot eyes and a smile on it. A brass bell on top. Two long arms with mitten hands, the
  right one holds a birch pointer as long as the body. In its belly a big round window with a birch frame, a small dim lit room behind it.
- *In the window:* the Keeper, 14 px tall: a small round soft figure in terracotta orange with two dot eyes and a tiny work apron. Our own shape: no logo and no
  letter anywhere.
- *The renovation:* gray bars over the window, gray steel boots, a gray cabinet with three cold lamps round the head like a helmet, open at the
  face. Work order on the cabinet's back. A gray handle on the back between the shoulders with an amber ring, and a coupling below it with an amber pin.

Hitbox 3.4 × 5.0. Up to 92 px high without the bell. It must read from 25 blocks away.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,14,0 | belly, window frame, back |
| `leg_left`, `leg_right` | `root` | at the hips | legs and feet |
| `head` | `body` | 0,58,0 | head and screen |
| `bell` | `head` | 0,80,0 | the bell |
| `arm_left`, `arm_right` | `body` | at the shoulders | arms; the pointer is on the right one |
| `keeper` | `body` | 0,24,−8 | the Keeper in the window |
| `door` | `body` | at the window's left edge | the window's glass and frame, swings open |
| `handle` | `body` | 0,52,16 | handle on the back. Shown only in the lesson that uses it |
| `coupling` | `body` | 0,32,16 | coupling and pin. The same |
| `lamp_1`, `lamp_2`, `lamp_3` | `head` | front left, front right, back | the cabinet's lamps. Go out one by one |
| `box_1a`, `box_1b` | `leg_left`, `leg_right` | at the feet | the boots. Gone after round 1 |
| `box_2` | `head` | 0,66,0 | the cabinet, without the lamps |
| `box_3` | `door` | at the window | the bars. Gone at the end |

The cabinet goes at the end of round 3 with the bars, because its lamps are round 3's lesson; put a gray shutter over the right half of the screen on
`box_2` that is gone after round 2, and the cabinet itself on `box_3b` under `head`, the bars on `box_3a` under `door`.

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Stands, sways, the Keeper knocks on the glass |
| `move` | 1.0 s | loop | Walks, heavy, the Keeper wobbles |
| `spawn` | 3.0 s | once | Rises out of the floor, waves, then the lamps come on and the wave stops halfway |
| `telegraph_stamp` | 0.9 s | hold | One foot up high |
| `attack_stamp` | 0.6 s | once | Down at 0.1 s |
| `telegraph_pointer` | 0.8 s | hold | Pointer drawn back at the shoulder |
| `attack_pointer` | 0.6 s | once | Stabs forward at 0.1 s |
| `telegraph_questions` | 0.9 s | hold | Arms spread, head back |
| `attack_questions` | 0.6 s | once | Head snaps forward |
| `telegraph_charge` | 1.1 s | hold | Head down, scraping a foot |
| `attack_charge` | 0.6 s | loop | Runs, head down |
| `strain` | 1.0 s | loop | Reaching up with both arms, back exposed |
| `yanked` | 0.5 s | loop | Tipping over backward, arms wheeling |
| `stunned` | 2.0 s | loop | Sat down hard, legs out, the Keeper waving at you from the window |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 5.0 s | once | The door swings open at 1.0 s, the Keeper climbs out to the floor in front by 3.0 s, both look at each other, then wave |
| `happy` | 4.0 s | loop | Stands and waves, door open, `keeper` gone: from here the Keeper is its own entity |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

**Also needed:** the Keeper as a model of its own, object id `keeper`, the same figure at 14 px, hitbox 0.6 × 0.9, with `idle` 2.0 s, `move` 0.6 s, `wave` 2.0 s and
`sit` 2.0 s loop. It walks off to the Host Tower after the fight, and later it lives in the hub.


## 17. The Party Popper

A boss of a themed set, [The Firework Shed](layers/onboarding/FIREWORK_SHED.md) (`PartyPopperEntity`). **Built.** james has fought it twice. The second time, with kegs that fly to it and harder hits: "perfect" (2026-12-27). Tokens come with each round, four, then four and a Cursor, then three and two Cursors: a couple more than james fought. Claude built it for one birthday and it never knew
when the party was over.

**Its lid is shut, and only a keg that bursts beside it opens it.** Every starting weapon can light a keg, and a test proves that each of them opens it. A lit keg that is batted at it stops against it instead of flying through.
**It draws them:** a keg that is hit roughly its way (40 degrees to each side) flies all the way to it, from up to 13 blocks with a blow and 8 with a shot. Nine kegs stand in its room. No other enemy does that, so the Catherine Wheel's kegs are as they were.

| Round | How it opens | What changes |
|---|---|---|
| 1 | One keg | |
| 2 | Two kegs within 8 seconds: the first cracks the lid, the second takes it off | A little faster, one more shell |
| 3 | The room's kegs are gone. Two of the five shells it sends at each player don't go off and lie there as kegs | Faster again |

| Attack | Told by | What to do |
|---|---|---|
| Stomp, 6 | 0.7 s, close | Step back or behind it |
| Ring of sparks, 4 each | 0.9 s | Jump over it, or slip between two. More of them each round |
| Mortar, 6 each | 1.1 s, then circles on the floor for 1.4 s; a green circle is a dud | Leave the circle, remember the green one |

**Still to come:** sounds.

## 18. The Catherine Wheel

The second boss of [The Firework Shed](layers/onboarding/FIREWORK_SHED.md) (`CatherineWheelEntity`, its room `RoundYard`). **Built.** james has fought it and likes the fight as it is (2026-12-27). Its model is §20. Claude let it off once and it is still going.

**It never stops rolling round its track, so the question is when, not where.** Eight kegs stand just inside the track. Light one about a second before the wheel comes by and it goes off beside it. A test beats all three
rounds that way, and never by touching the wheel. It is meant to feel unlike the Party Popper, who walks at you and is opened by bringing kegs to it.

| Round | What changes |
|---|---|
| 1 | One way round, at a steady speed |
| 2 | Faster, and it brakes and turns round. The brake is the moment to run to the keg ahead of it |
| 3 | Faster again, and it cuts straight across the middle. It lines up for 1.2 s with the line drawn on the floor |

| Attack | Told by | What to do |
|---|---|---|
| Rolling over you | You see it coming; its track is marked on the floor | Stay off the track |
| Sparks | 0.6 s, a fan on the floor; all round in round 3 | Jump over them, or stand behind a pillar |
| Turning round | It brakes for 0.8 s | |
| Across the middle | 1.2 s, a line on the floor | Leave the line. It never goes through a pillar |

A keg it rolls into is knocked aside and goes off behind it, so it doesn't open itself. Four pillars in the middle are cover.

## 19. Model brief: the Party Popper

GeckoLib Animated Model, object id `party_popper`, cubes only, 16 px a block, origin at the feet centre, front −Z. Technical rules and gray renovation parts as in §4 and §6. **Made** by `art/scripts/party_popper.py`,
exported from Blockbench. The fight's timing is in the lengths below.

**Look.**
- *The helper:* a party popper as big as a wardrobe, standing on two short bamboo legs, open end up. A cardboard tube, cream with orange and lime stripes, wider at the top. Round cheerful face on the front, two mitten arms. A pull string with a wooden bead hangs
  from its back. Paper streamers stick out at the top once the lid is off.
- *The renovation:* a gray iron lid pressed on its open top, held by two clamps, and an iron band across its face with the cold lamp. It has been holding in a bang for years, and it shows: it bulges.

Hitbox 2.2 × 3.6. About 58 px tall, no wider than 40 px.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,10,0 | the tube, its stripes, the face |
| `streamers` | `body` | 0,50,0 | paper streamers, hidden under the lid until it goes |
| `arm_left`, `arm_right` | `body` | at the shoulders | arms with mittens |
| `leg_left`, `leg_right` | `root` | at the hips | short legs |
| `string` | `body` | on its back | string and bead, swings |
| `bead` | `string` | 0,12,12 | the bead at its end |
| `cheeks` | `body` | 0,29,−14.5 | puff up when it holds its breath |
| `face`, `face_push`, `face_dizzy`, `face_glad` | `body` | at the face | holding it in, pushing, dizzy, glad. The animations show one of them |
| `bit_1` to `bit_12` | `body` | inside the tube | confetti. Hidden in the tube until `freed` |
| `box_1a`, `box_1b` | `body` | at the lid's sides | the clamps. Gone after round 1 |
| `box_2` | `body` | 0,52,0 | the lid. Gone after round 2 |
| `box_3` | `body` | at the face | the band with the lamp. Gone at the end |

Code hides the `box_*` bones and nothing else. The lamp and the bead glow.

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Breathes, and once nearly doesn't hold it: cheeks out, the lid rattles |
| `move` | 1.0 s | loop | Waddles, two steps |
| `spawn` | 2.0 s | once | Hops on the spot, lands, the lid jumps and is pressed down again |
| `telegraph_stomp` | 0.7 s | hold | One leg up high |
| `attack_stomp` | 0.5 s | once | Down, contact at 0.15 s |
| `telegraph_ring` | 0.9 s | hold | Squats, squeezes itself short and wide |
| `attack_ring` | 0.6 s | once | Springs up, contact at 0.15 s |
| `telegraph_mortar` | 1.1 s | hold | Leans back and pulls its own string tight |
| `attack_mortar` | 0.6 s | once | Lets go, fires from the top at 0.15 s |
| `stunned` | 2.0 s | loop | Sitting on the floor, legs out, the lid hanging open, top end going round |
| `strain`, `yanked` | 1.0 s, 0.5 s | loop | Every boss has them; this fight doesn't use them |
| `break` | 1.5 s | once | Starts seated, shakes 0.8 s, bursts at 1.0 s, on its feet at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Goes off at last: confetti out of the top, a long sigh, it is two pixels thinner |
| `happy` | 4.0 s | loop | Sways, claps |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

Until the model is wired in, the code plays the Hall Monitor's `sweep`, `whistle` and `charge` for these three. Changing the names is one line in `PartyPopperEntity.Attack`, done when the model goes in.

### 19b. Its shell

GeckoLib Animated Model, object id `popper_shell`, made by `art/scripts/popper_shell.py` (Claude's call, 2027-01-02, asked for by james: no more rings of dust). A picture only: the fight counts the ticks and does the harm.

- A ring of orange and red pixels, its outer edge the edge of the harm (2.3 blocks), with six little squibs that hop faster as the shell comes.
- A see-through fill grows from the middle. **Full means now.**
- A fat party cracker drops into it nose down in the last 0.6 s, then bursts into twenty pieces of confetti.
- A dud is the same in a sick green, and leaves its keg instead of bursting.

Animations: `fall` (1.4 s, played slower for a later shell), `burst` (0.6 s).

## 20. Model brief: the Catherine Wheel

GeckoLib Animated Model, object id `catherine_wheel`, the rest as in §19. **Made** by `art/scripts/catherine_wheel.py`, exported from Blockbench. The fight's timing is in the lengths below: don't change them.

**Look.**
- *The helper:* a wooden firework wheel taller than a player, rolling on its rim. An eight-sided rim in orange and slate, four bamboo spokes, a round paper lantern for a hub, with the same face on both sides, because it never knows which side you are on. Paper sails between the spokes show how fast it turns. The face stays upright while the wheel turns.
- *The renovation:* four gray rockets strapped to the rim that keep it going, and a gray clamp round the hub. What it needed was somebody to stop it.

Hitbox 2.4 × 3.0. The rim is 48 px across, the whole no wider than 16 px. It rolls toward −Z: the top of the wheel moves forward.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `tilt` | `root` | 0,0,0 | leans the whole wheel to one side, about Z |
| `wheel` | `tilt` | 0,24,0 | rim and spokes, turns about X |
| `box_1a`, `box_1b` | `wheel` | 0,24,0 | two rockets, opposite each other. Gone after round 1 |
| `box_2a`, `box_2b` | `wheel` | 0,24,0 | the other two. Gone after round 2 |
| `hub` | `tilt` | 0,24,0 | the hub, does not turn |
| `face`, `face_dizzy`, `face_glad` | `hub` | 0,24,0 | the face on both sides: alarmed while it rolls, dizzy when it's down, glad once free. The animations scale two of them to nothing |
| `pupils` | `face` | 0,25.5,0 | look where it is going |
| `flame_1a` to `flame_2b` | their `box_*` | at the nozzles | the rockets' fire. It grows before an attack, coughs while it's down, and goes with its rocket |
| `box_3` | `hub` | 0,24,0 | the clamp round the hub. Gone at the end |

Code hides the `box_*` bones and nothing else. The faces and the rockets' burning ends glow.

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 3.0 s | loop | Balances, rocking a little |
| `move` | 1.2 s | loop | One full turn, leaning into the bend |
| `spawn` | 2.0 s | once | Spins up from nothing |
| `telegraph_sparks` | 0.6 s | hold | Rolls on, leans away |
| `attack_sparks` | 0.5 s | once | Leans in, contact at 0.1 s |
| `telegraph_turn` | 0.8 s | hold | Locks and slides, nose down, fires out; tips back and winds up the other way |
| `attack_turn` | 0.4 s | once | Off the other way |
| `telegraph_dash` | 1.2 s | hold | Stands still and spins faster and faster |
| `attack_dash` | 0.4 s | loop | One full turn, tipped forward |
| `strain`, `yanked` | 1.0 s, 0.5 s | loop | Every boss has them; this fight doesn't use them |
| `stunned` | 2.0 s | loop | Leans over at about 28°, wobbling, barely turning |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s, upright at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Stands up straight, one slow turn, looks round |
| `happy` | 4.0 s | loop | Rocks from side to side |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

## 21. Model brief: The Tutorial's keys and marks

Four small models and a few more animations for The Tutorial itself. Box UV, 16 px a block, front −Z, origin at the bottom middle, no logos. All of them are
in. **Keep the sizes:** what is solid and what hits is set in code (`KeyCapEntity`, `MarkEntity`). `QuestionShape` draws the question marks standing still, because there can be forty of them.

| Object id | Size (px) | Look | Moving parts and animations |
|---|---|---|---|
| `tutorial_key` | 35 × 18 × 35 | A giant key off an old keyboard: a dark warm-gray skirt 35 wide and 7 high, on it a cream cap 29 wide and 11 high with a shallow dish on top. The clean-toy look of the helpers, one chipped corner | Bones `root`, `skirt`, `cap`, `legend`. `land` 0.4 s once: squashes at 0.05 s, springs back. `press` 0.3 s once: `cap` 4 px down and up. `idle` 2.0 s loop: still |
| `tutorial_mark` | 14 × 22 × 5 | An exclamation mark, thick and rounded in steps. **Purple** (`#B44DFF`): it can be hit back. A light rim, all of it in the glowmask | Bones `root`, `bar`, `dot`. `idle` 1.0 s loop: sways 12° and the dot bobs. `back` 0.4 s loop: spins head over heels |
| `tutorial_question` | 11 × 15 × 4 | A question mark in the same letters. All of it in the glowmask | Bones `root`, `hook`, `dot`. `idle` 1.0 s loop: sways 14° |

**Textures.** The key needs five: `tutorial_key_w`, `_a`, `_s`, `_d` and `_space`, the same except for the letter in near-black on the top and all four sides
(SPACE as the long bracket sign or the word, and an amber rim that glows: this one throws you up). The mark needs two: purple, and `tutorial_mark_back` in gold (`#FFD23C`).
The question mark needs two: orange (`#FF8A1E`, step aside) and blue (`#2E9BFF`, jump over). Colours are the game's language, so no others.

**For `tutorial`, in this order:**

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `telegraph_spin` | 1.0 s | hold | Winds up: body twisted a quarter turn, arms out, screen flickering |
| `attack_spin` | 1.0 s | loop | Arms out and leaning back. **Don't turn the body:** code turns the whole creature |
| `dizzy` | 1.0 s | loop | Sways in a circle, head lolling, arms down, eyes as spirals if the screen allows |
| `telegraph_keys` | 0.7 s | hold | Both arms up, looking at the sky |
| `attack_keys` | 0.6 s | once | Arms slam down at 0.1 s |
| `telegraph_order_jump` | 3.3 s | hold | One foot goes higher at each bell (0, 1.1, 2.2 s): the ground is about to shake |
| `telegraph_order_still` | 3.3 s | hold | Leans in with a hand over its eyes, head going slowly from side to side: it looks for movement |
| `telegraph_order_behind` | 3.3 s | hold | Pointer drawn back at the shoulder, whole body aimed forward: the front is bad |
| `telegraph_order_front` | 3.3 s | hold | Looks over its shoulder and scrapes a foot backward: the back is bad |
| `attack_order` | 0.6 s | once | Stands up straight with a jolt, as a teacher claps |

The four `order` poses must be told apart from 15 blocks away, from in front and from behind: in round 3 they are the only thing players have to go by.

## 22. The Sweeper

A little street sweeper from Garbage Collection. Claude asked it to tidy up once, and it has never stopped. Now a lid is bolted over its bin.

**The room:** round, radius 19. Six crumbling anchors in a ring, 10 above the floor, each with a weight of sand and a mark on the floor. After round 2 the outer ring of the floor, which is only sand, goes, and 14 blocks
round the middle are left. All six marks are on that part.

**Shut:** it walks after you. **When a weight cracks within 7 blocks of it, it drops what it does and trots under it.** That is its nature and your way in. Further off it doesn't notice, and the weight lands on nothing: you bring it
near a mark first, and that is the timing (james, playtest of 2026-12-28: from across the room "it will snap to it so it doesn't feel like you actually accomplished it"). It used to cross the whole floor in time, every time.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Sweep** | 0.7 s | A half circle in front of it, 4.8 blocks | Step back, or behind it |
| **Whistle** | 0.9 s, orange rings on the floor | Bags of sand come down where people stand | Keep moving |
| **Charge** | 1.1 s, a line on the floor | Straight ahead across the room | Step aside |

**Opening it:** hang on an anchor until it goes. One weight dents the lid, the dent stays for 11 seconds. Round 1 needs one, round 2 two, round 3 three. It sits there for 7 seconds, and any weapon reaches it.
A weight that comes too late counts as the first again.

**Free:** it sits down in the mess and doesn't mind. The floor comes back.

Numbers (first guess): 140 health a round, Sweep 4, bag 4, Charge 5.

## 23. Model brief: the Sweeper

GeckoLib Animated Model, object id `sweeper`. Everything technical, and the renovation's look, as in §4 and §6. Until then it wears the Hall Monitor's model.

**Look.**
- *The helper:* a stubby toy street sweeper on two short legs instead of wheels: a round bin for a body, two dot eyes and a smile under its rim, two big round brushes for hands, a small
  dustpan on its back like a tail. Faded blue tin, birch, a red stripe, sand in every corner.
- *The renovation:* a flat gray lid bolted over the bin with a cold lamp on it, a gray apron over the smile, a work order stuck to it.

Hitbox as the Hall Monitor's. The top of the lid is where weights land, so it is flat and wide, and nothing stands up from it but the lamp.

| Bone | Parent | Contents |
|---|---|---|
| `root` | — | empty; hurt and spawn |
| `body` | `root` | the bin, the face |
| `lid` | `body` | the bin's own lid under the gray one, opens backwards |
| `brush_left`, `brush_right` | `body` | arms with brushes; the brushes turn about Y |
| `leg_left`, `leg_right`, `pan` | `body` | legs, dustpan |
| `box_1` | `body` | the apron. Gone after round 1 |
| `box_2` | `lid` | the gray lid's front half, with the lamp. Gone after round 2 |
| `box_3` | `lid` | its back half. Gone at the end |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle`, `move` | 2.0 s, 0.6 s | loop | Brushes turn slowly; a busy little trot |
| `spawn` | 2.0 s | once | Sweeps its way in backwards, sees you, straightens up |
| `telegraph_sweep`, `attack_sweep` | 0.7 s hold, 0.5 s | once | Both brushes far to its right, then across |
| `telegraph_whistle`, `attack_whistle` | 0.9 s hold, 0.5 s | once | Leans back and swells, lid rattles; blows |
| `telegraph_charge`, `attack_charge` | 1.1 s hold, 0.6 s loop | | Scrapes a foot, brushes down in front; runs behind them |
| `stunned` | 2.0 s | loop | Sits, lid open, sand trickling out, eyes rolling |
| `break`, `hurt`, `freed`, `happy`, `death` | as the Hall Monitor | | `freed`: looks at the mess, reaches for a brush, thinks better of it, sits down |

## 24. The Stacker

It put everything of Claude's into drawers, the drawers on one pile, and itself on top. It can't come down any more without something falling over.

**The room:** round, radius 19, with the pile in the middle: three drawers, each 2 high and 6 across. **Four drawers in the walls,** each with an orange handle. A pulled one slides out 10 blocks,
5 up, stays 5 seconds and goes home. Over where each ends hangs an anchor: hook it, let go, and you land on the drawer. (james, 2026-12-31: "the sliding and resseting platforms should be a part of it".)

**Shut:** it sits on the pile, out of reach, and turns to face someone. Its own handle only shows while somebody is up at a drawer's height, so from the floor there is nothing to pull.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Hammer** | 0.9 s, only at somebody on the floor | Throws back whoever hugs the pile, and a blue ring runs out over the floor | Jump it |
| **Pucks** | 0.9 s, orange rings | Bags come down where people stand, on a drawer too | Keep moving |
| **Gust** | 1.1 s, blue line | A low beam turns through 115 degrees for 3 seconds, at its target's height | Jump it, or go round with it |
| **Slam** (from round 2) | 1.4 s, orange ring and knocking on your drawer | Sends your drawer home. At most every 12 seconds | Pull its handle first, or get off |

**The bullet hell** (§1b: rings, gates, flower) starts just outside the pile, at the height its target stands: the floor, or a drawer. (Before 2026-12-31 it flew over the top of the pile and could hit nobody.)

**Opening it:** pull a wall drawer, get up on it, hook the handle on the boss and hold on for half a second. It comes off the pile, which loses a drawer, and lies beside it for 7½ seconds, on the
floor, for any weapon. All wall drawers go home when it climbs back.

| Round | Pile | Handle |
|---|---|---|
| 1 | 3 | In front, under its nose |
| 2 | 2 | On its back. It turns more slowly than you get about |
| 3 | 1 | One on each side, and it sits square to the room. The second within 10 seconds of the first; with one pulled it stays put |

**Free:** it is on the floor and nothing fell over.

Numbers (first guess): 140 health a round, bags 4, Gust 4, ring and Hammer 3. No person has fought it in this shape.

## 25. The Stacker's model

**Built** 2026-12-31: `art/scripts/stacker.py` writes it. A small, wide tin clerk with long arms: a chest of three drawers for a body, a head like a card index with a face and a pencil behind one ear,
a brass stub out of each side for the handle to hang on. Bolted on: a stamp for the left hand (`box_1`, gone after round 1), a cold lamp on a stalk (`box_2`, after round 2), a gray filing frame
round the drawers (`box_3`, at the end). The animations are the usual ones with `telegraph_` and `attack_` for `hammer`, `pucks`, `gust` and `shut`.

**Still open: the handle's own model,** object id `hook_handle`: a D-shaped grip on a round plate, 16 px, in the orange of the hook points (`#FFB52E`, glowing) on dark steel. Bones `plate`, `grip`;
`grip` tips out 25° while it is held, by code. It now is a few boxes drawn by `HandleRenderer`.

## 26. The Egg Timer

The Hourglass's boss (`EggTimerEntity`). A round wind-up kitchen timer that taught people to take their time. Now it goes off at everybody. **Built.** No person has fought it.

**The room** (thread 9): the upper glass. The fight stands on high sand, 32 across. A dark ring lies over the neck in the middle and stays on top of the sand at every height. A wheel hangs on the wall to the east and to the west.

**It is too fat for the neck.** If it stands on the ring when the sand runs out, it gets stuck there for 7 seconds. Then the glass fills again and lifts everybody. This is the branch's lesson, *the floor runs out*, used as a weapon.
It is not opened from high sand, as the README first had it, because the Gardener is already opened that way with water.

**You learn it first,** in the lower glass: a heavy stone figure stands on the ring there. Turn the wheel, and it gets stuck in the neck and is your step to the way on.

| Round | How it gets about | Who empties the glass |
|---|---|---|
| 1 | Walks at you | You: any hit on a wheel empties it in 3 s. Stand by one with the ring between you and it |
| 2 | Only hops, to where you stood. After a hop it rests 2¼ s | You. Stand on the ring, step off when it jumps, then the wheel |
| 3 | Walks and hops | The glass, by itself, in 12 s, again and again. The wheels turn nothing. For its last 4 to 5 s it only walks after you, and the glass ticks |

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Clock hand** | 1.1 s, white line | A blue hand sweeps once round the whole room, low over the sand. Two of them from round 2 | Jump it |
| **Tick, tock** | 1.1 s, then 0.9 s each | The floor is a clock face. Every other hour strikes, then the hours between: 2, 3 and 4 beats | Step across to the next hour |
| **Hop** (from round 2) | 1.2 s, white disc of 3.2 | Lands on it | Step off |
| **Buzz** | 0.8 s, white disc of 4 | Rings at whoever stays close for 1½ s. Never twice in a row | Step back |

- **What to do is shown.** *When a wheel would catch it,* the ring lights up teal and "Turn a wheel!" stands over it. *In round 3,* "Keep it on the ring!" for as long as the ticking lasts. *After 8 seconds without an opening,* "Lead it onto the ring".
- **A wheel turned too early** costs about 10 seconds, no health. It can still step onto the ring in the first half second.
- **Nobody gets stuck:** the glass always fills again, and in round 3 it always runs out again.
- **Free:** the glass fills, it rides up with you, and the wheels are the room's again.

Numbers (first guess): 130 health a round, hand and hour 4, hop 5, buzz 3. **Saved:** nothing but that the branch is done. **The director sees** the rounds and who was hit by what; **never here:** low gravity, because a jump over the hand would take too long.

## 27. Model brief: the Egg Timer

GeckoLib Animated Model, object id `egg_timer`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a fat round kitchen timer with two short feet. A cream lower half that stands still and a terracotta upper half that turns on it, twelve birch notches round the seam and one brass pointer. Two dot eyes and a smile on
  the lower half. A brass wind-up knob on top, two small brass bells beside it like ears.
- *The renovation:* a gray digital clock strapped over its forehead with the cold lamp, always showing the wrong time in bars that are no real digits; a gray iron belt that makes it even fatter; gray clamps over both bells. Work order on its back.

Hitbox 3.0 × 3.4. About 46 px wide, 54 px high. The belt is what gets stuck, so it is the widest part. It must read from 25 blocks.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `body` | `root` | 0,8,0 | lower half, face |
| `dial` | `body` | 0,26,0 | upper half, notches, pointer. Turns about Y |
| `knob` | `dial` | 0,46,0 | the wind-up knob |
| `bell_left`, `bell_right` | `dial` | at their feet | the bells |
| `foot_left`, `foot_right` | `root` | at the ankles | the feet |
| `box_1a`, `box_1b` | `bell_left`, `bell_right` | at the bells | the clamps. Gone after round 1 |
| `box_2` | `body` | 0,30,−20 | the digital clock with the lamp. Gone after round 2 |
| `box_3` | `body` | 0,20,0 | the belt. Gone at the end |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 2.0 s | loop | Stands, the dial ticks on by one notch every half second |
| `move` | 0.8 s | loop | Waddles, two steps |
| `spawn` | 2.0 s | once | Winds itself up: the dial goes round once, bells ring |
| `telegraph_hand` | 1.1 s | hold | Leans back, the dial winds the wrong way |
| `attack_hand` | 1.0 s | loop | The dial goes round once a second, feet planted |
| `telegraph_tick` | 1.1 s | hold | Rises on its toes |
| `attack_tick` | 0.9 s | loop | Stamps at 0.05 s, rises again |
| `telegraph_hop` | 1.2 s | hold | Squats deeper and deeper |
| `attack_hop` | 0.7 s | once | Stretched in the air, lands squashed at the end. Code moves it |
| `telegraph_buzz` | 0.8 s | hold | The bells tremble |
| `attack_buzz` | 0.6 s | once | Shakes all over from 0.1 s |
| `strain` | 1.0 s | loop | Every boss has it; this fight doesn't use it |
| `yanked` | 0.5 s | loop | Sinking: arms-out panic with its feet, looking down |
| `stunned` | 2.0 s | loop | Stuck to the belt, tilted 8°, feet out of sight, wriggling |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s, pops up at the end |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | The dial runs down to nought, one clean *ding*, a happy hop |
| `happy` | 4.0 s | loop | Ticks calmly, sways |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

**Made** (`art/scripts/egg_timer.py`). The notches stand on the lower half and the pointer turns past them. The belt sits at 17 to 22 px, because the boss sinks 1.2 blocks and is to hang on it.

## 28. The Skipper

The Toy Boat's boss (`SkipperEntity`). A roly-poly sailor with a weighted bottom, who taught people to keep their balance. It can't fall over, but it slides. **Built.**

**james played the first version** (2026-12-27): "a confusing third phase with the anchor its not really clear and too many tips required in chat". There the thrown anchor set it *free* and a swell came on top. This is the second version. **No person has fought it.**

**The room** (thread 9): the boat's deck, 37 by 21, open edges, one mast in the middle. It tips sideways, up to about 12 degrees in 1½ s, to wherever players stand. The boss has no weight, or one player could never tip it.

**It opens when it slides into the mast.** Get the mast between you and it: the deck tips to your side and it comes sliding. It lies there for 7 seconds. A slow bump doesn't count.

**You learn it first** in a quiet room, where you tip the floor to slide a heavy trunk into a post.

| Round | What is new | What you see |
|---|---|---|
| 1 | Nothing holds it, except while it attacks | Arrows on the deck run the way it slides. They turn teal when the mast is at the end of them |
| 2 | **Its anchor sticks in the deck and holds it.** Three hits knock it loose, with any weapon, and it slides at once. After 8 s it throws it again | A tight chain, the anchor glowing teal in a teal ring, leaning further with every hit. The chain clanks when the deck pulls at it |
| 3 | **The anchor is gone. Waves come instead,** from one side and then the other, and tip the deck by themselves for 3 s | A ridge of sand rises along the high side for 2¼ s, and the arrows already show where it will slide. Stand with the wave and it goes fast, against it hardly at all |

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Rock** | 0.9 s, then 0.7 s, white line of 6 | Slams down in front, swings back and slams down behind. In round 3 in front once more | Beside it. Getting behind it is wrong |
| **Anchor** (round 2, whenever it has it) | 1.1 s, white disc of 2.2 | Lands there and sticks. The boss gets no further than 6 from it | Off the disc, then hit it |
| **Cannonballs** | 1.2 s, white lines | 4, 6 or 7 by round roll across the deck, from the high side to the low one. A wave brings 5 | Between the lanes |
| **Bullet hell** (§1b) | 1 s, a bell and a closing orange ring | The busiest in the game so far: the gate, the spiral, the weave and fans, lying on the deck as it tips. Not while it slides | Each pattern's own way through |

- **Sliding, it knocks you aside** for 3. Behind the mast you are safe, which is where you should be.
- **Few words:** "Slide it into the mast!" over it when it would work now, "Knock it loose!" over an anchor nobody has touched for 3 s. Claude says one line when it comes in, one after each round, and a hint only after a minute without an opening.
- **Its marks lie on the tipped deck,** not level in the air (`FloorMarks`).
- **For a party:** the deck goes where most of you stand. Four people on four sides tip nothing, so they have to talk. In round 2 one hits the anchor while the others stand right.

Numbers (first guess): 130 health a round, Rock 5, Anchor 4, balls and sliding 3. **Saved:** nothing but that the branch is done. **The director sees** the rounds, crashes and who went overboard; **never here:** low gravity, over open edges.

## 29. Model brief: the Skipper

GeckoLib Animated Model, object id `skipper`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a roly-poly toy: one big round wooden bottom like half a ball, a smaller round upper body, a round head. Cream face with terracotta cheeks, two dot eyes, a smile, a short birch beard. A terracotta jacket painted on, two rows of brass buttons,
  a flat cream sailor's cap. Short mitten arms. No legs at all.
- *The renovation:* a gray iron ring round its bottom like ballast, a gray box over the cap with the cold lamp, and a gray steel plate on its back with the work order, which the anchor's chain comes out of. The anchor itself is drawn by code while it is out; on the back plate it hangs as a
  bone.
- No navy, no badges, no real branding.

Hitbox 2.8 × 3.6. The bottom about 44 px across, 58 px high in all.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt and spawn |
| `tilt` | `root` | 0,0,0 | the whole figure rocks about this |
| `body` | `tilt` | 0,12,0 | bottom and jacket |
| `head` | `body` | 0,42,0 | face, beard, cap |
| `arm_left`, `arm_right` | `body` | at the shoulders | the arms |
| `anchor` | `body` | 0,28,18 | the anchor on its back. Code hides it while it is out |
| `box_1` | `head` | 0,56,0 | the box with the lamp. Gone after round 1 |
| `box_2` | `body` | 0,28,14 | the back plate. Gone after round 2, and the anchor with it |
| `box_3` | `body` | 0,8,0 | the iron ring. Gone at the end |

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 2.0 s | loop | Rocks a little |
| `move` | 1.0 s | loop | Rolls along, leaning into it |
| `spawn` | 2.0 s | once | Lies on its side, swings upright, overshoots, settles |
| `telegraph_rock` | 0.9 s | hold | Leans far back |
| `attack_rock` | 1.7 s | once | Down flat in front at 0.1 s, flat behind at 0.8 s, and up again |
| `attack_rock_thrice` | 2.4 s | once | Round 3: in front again at 1.5 s, and then up |
| `telegraph_anchor` | 1.1 s | hold | Swings the anchor round over its head |
| `attack_anchor` | 0.5 s | once | Lets go at 0.05 s, leans after it |
| `telegraph_balls` | 1.2 s | hold | One arm up, cheeks full |
| `attack_balls` | 0.6 s | once | Arm down at 0.1 s: *fire* |
| `slide` | 0.6 s | loop | Tipped back, arms wheeling. Code plays it while it slides |
| `strain`, `yanked` | 1.0 s, 0.5 s | loop | Every boss has them; this fight doesn't use them |
| `stunned` | 2.0 s | loop | Lying against the mast at 60°, head rolling |
| `break` | 1.5 s | once | Shakes 0.8 s, bursts at 1.0 s, swings upright |
| `hurt` | 0.25 s | once | `root` only |
| `freed` | 3.0 s | once | Rocks wide, slower and slower, stands dead still, salutes with its cap |
| `happy` | 4.0 s | loop | Rocks gently, as if at sea |
| `death` | 0.6 s | hold | Shrinks to nothing. Only for admin commands |

**Made** (`art/scripts/skipper.py`). It leans on its round edge: the script lifts it by as much as that would go into the deck.

## 30. The King of the Castle

The Sandbox's first final boss (`CastleKingEntity`, its floor `CastleArena`). A big sand mould that taught people to take turns on top of the heap. Then it got on top and stayed there. **Built,** and in The Sandbox's court. A robot has beaten it, no person has.

**Before it:** the bell knocks the castle down (**Decided**, james), and the bare court inside its wall is the arena (`Court`).

**It can't bear anybody being higher than it.** Its own attack, the bucket, turns out towers of sand with steps, each a double jump high. Climb one and it rages; last on top, and it jumps up there after you. Sand doesn't hold a king: the tower
goes, it sinks into the heap and is open for 7½ seconds, on the floor, for any weapon. **Its unique thing:** it builds the way it is beaten, out of the floor, and the arena is another one every time.

| Round | Where it stands | How high you must get |
|---|---|---|
| 1 | Strolls about in the middle | Two steps, 4 blocks. Up to two towers |
| 2 | On a hill of its own, 3 high. You see it from everywhere | Three steps, 6 blocks |
| 3 | The same | The same, but the sand is dry: a tower stands for 13 seconds and crumbles for the last 4. Up to three towers |

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Buckets** | 1.5 s, two or three white discs near you | The buckets come down one after another. Under each stays a step | Step off, then climb |
| **Moat** | 1.4 s, a white ring from 5 to 20 blocks out | The tide comes in all round it | Close to it, or up on the sand |
| **Bow!** | 1.3 s, its words | Its crown flies out as a ring at the height of your head, wherever you stand. Two of them in round 2, three in round 3 | Sneak until they have passed |
| **Flags** (from round 2) | 1 s, then 0.8 s each, white discs | "Mine!" Three or four times, a flag where each player stands | Keep moving |
| **Leap** | 2 s, white disc on the top step | It lands there and goes through | Get off. It comes down all the same once it has jumped, so there is no need to wait |
| **Sandstorm** (somebody stands on a step) | 1.5 s, then each line 0.7 s: its dust where it will leave from | Lines of sand toward that tower, one a beat, until the King leaps or nobody is up there for 2 s | Below |

**The sandstorm** (`SandStorm`, asked for by james, 2026-12-31: bullet hell "at multiple layers all synced to dodge between them", and more time before it jumps). The floor's own bullet hell stops while anybody is on a tower, and this takes its place. Every line is flat, 76° wide
and too dense to walk through, 3 damage a shot.

- **Climbing:** blue lines at shin height run from the floor up to the top step and down again, one every 0.9, 0.8, 0.7 s by round. Each reaches only who is on its step: be higher, lower, or in the air. In round 3 every fourth beat has two.
- **On top:** one every 1.1, 0.95, 0.85 s. **Blue** at the shins (jump), with one on the step below; **orange** at the head (sneak); from round 2 an orange **wall** with one gap, a step aside by turns left and right.
- **How long on top:** 6, 7.5, 8.5 s by round, with the storm on you. Off the top, the count runs back down at the same speed; it starts again with a new storm.
- **Camping on a lower step ends it:** after 18 s with nobody on top the King goes back to its other attacks for 10 s.
- **A hit costs health and doesn't push you,** so nobody is knocked off a tower by it. **Round 3:** no tower dries while a storm is on.

- **What to do is shown.** *After 8 seconds without an opening* a teal ring lies on every top step and "Get higher than it!" stands over it. "Bow! (sneak)" and "Here it comes! Off the tower!" while those last, and what to jump and sneak under while the storm does.
- **Nobody gets stuck:** with no tower standing, a bucket is always the next thing it does. A bucket or its hill lifts whoever is in the way on top.
- **For a party:** one goes up while the others keep below, and whoever is up is king. Two towers climbed at once get the same beat.
- **Free:** hill and towers go, the Keeper climbs out and walks off north.

Numbers (first guess): 160 health a round, buckets and Leap 5, the sandstorm 3, the rest 4. **Saved:** nothing; a finale broken off starts again. **The director sees** the rounds and who was hit by what; **never here:** low gravity, because the steps are the fight.

**What it needs of an arena:** 18 clear blocks round the middle, 8 up. It empties the space over the floor, so it can't fight in water (not at The Terraces).

## 31. Model brief: The King of the Castle

GeckoLib Animated Model, object id `castle_king`. Everything technical, and the renovation's look, as in §4 and §6. **Made** (`art/scripts/castle_king.py`).

**Look.**
- *The helper:* a sand mould come alive: a big upside-down toy bucket for a body, sand-coloured inside and faded terracotta outside, with a rim, castle battlements cut into its lower edge and a birch handle hanging in front like a chain of office. Two dot eyes and a smile under the rim, two mitten
  arms, one with a big birch spade. On top a paper crown, brass-coloured, a bit crooked. **In its belly a round window, and the Keeper behind it.**
- *The renovation:* a second crown of gray steel clamped over the paper one, with the cold lamp and four flat points; gray shoulder plates; a gray grille over the window, with the work order.

Hitbox 3.4 × 5.0. It must read as a king from 40 blocks: the crown is the widest thing at the top.

| Bone | Parent | Contents |
|---|---|---|
| `root`, `body` | —, `root` | empty; the bucket, the face, the window |
| `crown` | `body` | the paper crown. It leaves the head during Bow: code hides the bone |
| `arm_left`, `arm_right`, `spade` | `body`, `arm_right` | arms, spade |
| `foot_left`, `foot_right`, `handle` | `root`, `body` | feet, the bucket's handle |
| `box_1` | `body` | shoulder plates. Gone after round 1 |
| `box_2` | `body` | the grille. Gone after round 2: from then on you see the Keeper |
| `box_3` | `crown` | the steel crown. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle`, `move` | 2.0 s, 1.0 s, loops | Looks down on everybody; waddles, handle swinging |
| `spawn` | 2.0 s, once | Pushes up out of the heap, shakes off sand, puts its crown straight |
| `telegraph_bucket`, `attack_bucket` | 1.5 s hold, 0.4 s loop | Lifts the spade in both hands; pats the ground, once for each bucket |
| `telegraph_moat`, `attack_moat` | 1.4 s hold, 0.5 s once | Draws a circle round itself with the spade; stamps |
| `telegraph_bow`, `attack_bow` | 1.3 s hold, 0.5 s once | Points at the floor, chin up; flings the crown |
| `telegraph_flags`, `attack_flags` | 1.0 s hold, 0.8 s loop | A flag in each hand; stabs one down |
| `telegraph_leap`, `attack_leap` | 1.3 s hold, 0.8 s once | Stamps with rage, crouches; stretched in the air, belly first |
| `yanked`, `stunned` | 0.5 s, 2.0 s, loops | Sinking, arms up; in sand to the belly, crown over its eyes |
| `break`, `hurt`, `death` | as §16 | |
| `freed`, `happy` | 5.0 s once, 4.0 s loop | Opens the window, the Keeper is on the floor at 5.0 s; takes off its crown and holds it out |

When it is in, the names in `CastleKingEntity.Attack` and `attackNames` change, and `standIn` goes.

## 32. The Core Dumper

A boss of a themed set, [The Sand Works](layers/sandbox/SAND_WORKS.md) (`CoreDumperEntity`, its room `UnloadingBay`). **Built, not played.** A wind-up toy truck that carries sand to a castle that is long finished.

**Only a press opens it.** It drives to where you stood and parks there to wind itself up. Two long belts have a press at their far end. Stand on one, step aside, and turn the belts with the target once it has parked: they take it under the press.
Its horn turns the belts away from the presses before every drive, so they have to be turned each time.

| Round | What changes |
|---|---|
| 1 | The belt holds it until it arrives |
| 2 | It leaves when it is wound up. Every other time it tips out sand first |
| 3 | It drives twice before it parks |

| Attack | Told by | What to do |
|---|---|---|
| Drive, 7 | 1 s, a lane on the floor, its horn | Out of the lane |
| Sand, 5 a heap | 1 s, then circles for 1.3 s | Leave the circle |

## 33. Model brief: the Core Dumper

GeckoLib Animated Model, object id `core_dumper`, the rest as in §19. Until then it wears the Hall Monitor's model.

**Look.**
- *The helper:* a tin toy dump truck on four fat wheels, faded yellow and terracotta, longer than it is wide. The windscreen is its face: two sleepy round eyes, the grille a smile. A load of sand in the tipper. **A brass wind-up key on its left side, as big as a dinner plate:** everybody has to see from
  across the room whether it is winding.
- *The renovation:* gray plates over the bonnet, a gray lid on the tipper, a gray bumper with the cold lamp.

Hitbox 2.8 × 3.0. It may be 3.5 blocks long.

| Bone | Parent | Contents |
|---|---|---|
| `root`, `body` | —, `root` | empty; chassis, cab, face |
| `tipper` | `body` | tips backward, pivot at its rear edge. The sand is in it |
| `key` | `body` | the wind-up key, turns on its own axis |
| `wheel_1` to `wheel_4` | `root` | the wheels |
| `box_1` | `body` | bonnet plates. Gone after round 1 |
| `box_2` | `tipper` | the lid. Gone after round 2 |
| `box_3` | `body` | the bumper with the lamp. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle`, `move` | 2.0 s, 1.0 s, loops | Rattles on the spot, key turning slowly; trundles |
| `spawn` | 2.0 s, once | Rolls in backward, brakes, bounces |
| `telegraph_drive`, `attack_drive` | 1.0 s hold, 0.4 s loop | Rears back, honks; wheels spinning, nose down |
| `telegraph_dump`, `attack_dump` | 1.0 s hold, 0.7 s once | The tipper goes up; sand flies at 0.1 s |
| `parked` | 1.0 s, loop | Eyes shut, the key winds round once a second in clicks |
| `stunned` | 2.0 s, loop | Pressed flat to half its height, wheels splayed |
| `break`, `hurt`, `death` | as §19 | |
| `freed`, `happy` | 3.0 s once, 4.0 s loop | Pops back into shape, the key falls still, it sighs; rocks on its wheels |

When it is in, `CoreDumperEntity` plays `parked` while it stands (`RECOVER`), the names in `Attack` and `attackNames` change, and `standIn` goes.

## 34. The Bit Bucket

The second boss of [The Sand Works](layers/sandbox/SAND_WORKS.md) (`BitBucketEntity`, its room `SandPit`). **Built, not played.** A sand pail as big as a shed, stuck in the middle of its room. You throw things in and never see them again.

**It swallows whatever the belts bring, and only a toy brick jams it.** Four belts lead to it. A load hangs over one of them for 1.7 s, then drops: in turns a red brick and yellow sand, each with an outline in its color. Its horn turns the belts the way it likes: toward it for sand, away from it for a brick.
So every load has to be answered with the target. Sand that arrives washes a brick down, and it belches. A brick that was missed comes again after the next sand.

| Round | How it opens | What changes |
|---|---|---|
| 1 | One brick | |
| 2 | Two bricks, with no sand in between | Attacks faster, one more heap |
| 3 | The same | Its horn sounds a second time once a load has dropped, and turns the belts back |

| Attack | Told by | What to do |
|---|---|---|
| Spin, 7 | 0.9 s, a circle 6.5 round it. Only when somebody is that close | Step out |
| Sand, 5 a heap | 1 s, then circles for 1.3 s | Leave the circle |
| Belch, 6 | 1.2 s, a circle 9 round it. Only after it has had sand | Step out, or keep the sand away |
| Bite, 5 | A belt that runs toward it | Get off the belt |

It never moves, which is meant to feel unlike the Core Dumper: there you place the boss, here you sort what comes to it.
**The director sees** the rounds and who was hit by what. **A party:** one watches the loads, one stands by a target. Alone a target is never more than a few steps away.

## 35. Model brief: the Bit Bucket

GeckoLib Animated Model, object id `bit_bucket`, the rest as in §19. Until then it wears the Party Popper's model.

**Look.**
- *The helper:* a child's sand pail, upright and open at the top, wider there, faded terracotta outside and sand-coloured inside, battlements pressed into its foot. Round eyes below the rim, and **the rim itself is the mouth:** the front of it folds down like a lip when it eats. The handle lies behind it like a
  ponytail, a small spade stuck in the sand at its side. It has no legs: it stands in a heap of its own sand.
- *The renovation:* a gray steel hoop round its middle, a gray funnel on its rim that makes it swallow faster, and the cold lamp on the hoop.

Hitbox 3.4 × 3.6.

| Bone | Parent | Contents |
|---|---|---|
| `root`, `body` | —, `root` | the heap of sand; the pail and its face |
| `lip` | `body` | the front of the rim, folds down |
| `handle` | `body` | swings round over the top |
| `spade` | `body` | the spade at its side |
| `brick_1`, `brick_2` | `body` | red bricks stuck in its mouth. Code shows as many as it has |
| `box_1` | `body` | the lower hoop. Gone after round 1 |
| `box_2` | `body` | the funnel. Gone after round 2 |
| `box_3` | `body` | the upper hoop with the lamp. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle` | 2.0 s, loop | Looks round, smacks its lips |
| `spawn` | 2.0 s, once | Pushes up out of the sand |
| `telegraph_spin`, `attack_spin` | 0.9 s hold, 0.6 s once | Winds itself back, spade out; once round, contact at 0.1 s |
| `telegraph_throw`, `attack_throw` | 1.0 s hold, 0.6 s once | Sucks in sand, cheeks full; spits it up at 0.1 s |
| `telegraph_belch`, `attack_belch` | 1.2 s hold, 0.7 s once | Swells; belches in a ring at 0.1 s |
| `eat` | 0.5 s, once | Snaps at what the belt brings |
| `stunned` | 2.0 s, loop | Tipped forward, bricks sticking out, tongue hanging |
| `break`, `hurt`, `death` | as §19 | |
| `freed`, `happy` | 3.0 s once, 4.0 s loop | Tips over gently and pours it all out: bricks, sand, a lost shoe; rocks, handle swinging |

When it is in, the names in `BitBucketEntity.Attack` and `attackNames` change, and `standIn` goes.

## 36. Brain Freeze

High Noon's boss (`BrainFreezeEntity`). An ice lolly as big as a door that handed out lollies at noon, so that people took a break. Somebody bolted a cooling unit on it, and now it is frozen in a block of ice. **Claude's call. Built.** A robot beats it in 88 s, no person has fought it.

**The room:** High Noon's last yard, radius 18, four mirrors in the corners of a square, sun on two of them. It burns players as everywhere in the branch, and not the boss.

**It opens when its ice has melted.** Turn a mirror so that its beam crosses the floor, and stand on the far side of the beam: it walks straight at you, light or no light. Two seconds in the light and the ice is off for 7 seconds. In the shade it freezes over again, slowly.

| Round | What is new |
|---|---|
| 1 | Only the mirrors, which begin turned to the wall |
| 2 | **It ices the mirrors over.** A block of ice sits on them; one hit knocks it off, the next one turns the mirror. The round begins with both iced |
| 3 | **The sun moves.** It falls on one of the two mirrors and changes every 10 s, with the warm floor as a warning. Set both |

After every round the mirrors are back where they began.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Breath** | 1.1 s, white fan of 8, 70° wide | Cold air | Beside it |
| **Spikes** | 1.2 s, six white discs in a row | Ice grows out of the floor, one after the other | Off the row |
| **Frost** (round 2) | 1.5 s, white line to a mirror | Ices that mirror over | Off the line. You had time to use the light: it waits 14 s before the next |
| **Cold snap** (from round 2, every fourth) | 3.2 s, the whole yard white, teal rings round the mirrors in the sun: "Get in the sun!" | Everything that isn't in sunlight freezes | Into the light. The place you have kept out of all along |

- **What to do is shown:** the ice round it gets lower and thinner and drips, "It's melting!" over it, teal rings round iced mirrors, and after 10 s without an opening round the ones that shine.
- **For a party:** one turns, one leads. **The director** never takes the light away here.

Numbers (first guess): 130 health a round, 2, 2.3 and 2.7 s to melt, Breath and Spikes 4, Frost 3, Snap 5.

## 37. Model brief: Brain Freeze

GeckoLib Animated Model, object id `brain_freeze`. Everything technical, and the renovation's look, as in §4 and §6. **Made** (`art/scripts/brain_freeze.py`). **Code draws the block of ice round it,** so the model has none.

**Look.**
- *The helper:* an ice lolly standing on its stick: a tall body with a round top, terracotta over cream over sage in three soft wavy bands, a bite out of one upper corner. A birch stick below, which is its one leg; it hops. Two dot eyes, terracotta cheeks, a small smile, two short mitten arms, one holding a little birch tray.
- *The renovation:* a gray steel cooling unit clamped over the top like a hat, with fins, a fan and the cold lamp; a gray clamp round the stick; a gray plate with the work order on its back.

Hitbox 2.4 × 3.6. About 34 px wide, 58 high.

| Bone | Parent | Contents |
|---|---|---|
| `root`, `body` | —, `root` | empty; the lolly with its face |
| `stick` | `root` | the leg |
| `arm_left`, `arm_right`, `tray` | `body`, `arm_right` | arms, tray |
| `treats` | `tray` | three small lollies, for you. Only seen in `freed` and `happy` |
| `drips` | `body` | drops along its lower edge. Only seen in `stunned` |
| `box_1` | `body` | the back plate. Gone after round 1 |
| `box_2` | `stick` | the clamp. Gone after round 2 |
| `box_3`, `fan` | `body`, `box_3` | the cooling unit and its fan. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle`, `move` | 2.0 s, 0.8 s, loops | Shivers a little, fan turning; small stiff hops |
| `spawn` | 2.0 s, once | Drops in stick first, wobbles, stands |
| `telegraph_breath`, `attack_breath` | 1.1 s hold, 0.7 s once | Breathes in, cheeks full, leaning back; blows from 0.1 s |
| `telegraph_spikes`, `attack_spikes` | 1.2 s hold, 1.5 s once | Lifts itself off the floor; stamps the stick down at 0.05 s and stays bent forward |
| `telegraph_frost`, `attack_frost` | 1.5 s hold, 0.6 s once | Points the tray at a mirror; flicks it at 0.1 s |
| `telegraph_snap`, `attack_snap` | 3.2 s hold, 1.0 s once | Arms wide, fan faster and faster; claps at 0.1 s |
| `stunned` | 2.0 s, loop | Soft and leaning over, dripping, eyes in spirals |
| `strain`, `yanked`, `break`, `hurt`, `death` | as §29 | |
| `freed`, `happy` | 3.0 s once, 4.0 s loop | Shakes off the last frost, holds out its tray; sways |

## 38. Jack

The Toy Chest's boss (`JackEntity`). A jack-in-the-box who is meant to say boo, and now throws the furniture. *Return to Sender* (ROOMS §5a). **Claude's call. Built.** james has beaten the first version. The rally only a robot has played: 110 and 164 s with real throws and catches, one return missed on purpose.

**The room:** The Toy Chest's last one, radius 18, with its six loose crates. Everybody has Tool Use.

**You beat him in a rally** (james, 2026-12-31, of the first version, where one crate was enough: "its too easy [...] throwing the box and then him throwing it back and you gotta catch it"). A crate thrown at him while he looks out of his box he **catches** and throws **back** at whoever threw it, in a slow, high arc. **Catch it** with Tool Use and throw it again before the clock runs out. The last hit of the rally knocks him over the edge, and he hangs there for 7 seconds. The numbers are Claude's call.

| Round | Hits it takes | Time to throw it, once caught | What is new |
|---|---|---|---|
| 1 | 2 | 4 s | He is always out |
| 2 | 3 | 3.5 s | **He hides.** 3 s under his lid with a little tune, then out for 9½ s. Have a crate ready |
| 3 | 4 | 3 s | **His box has wheels.** Under the lid it rolls to another corner first, and he pops out there |

- **Faster each time:** his throw goes 9, 11, then 13 blocks a second along the floor, and is in the air for at least 1.1, 0.95, then 0.8 s.
- **A miss, a clock run out or a lost crate** ends the rally. He giggles for 1.5 s and the count starts again. You have 0.7 s after it lands to still catch it, and one thrown before the clock ran out may still arrive. One that hits you hurts as any crate does.
- **The catch is forgiving** (`GrabController.offer`): press or hold the button while you face the crate, up to 55° beside your look, and it is yours from 5 blocks away. It stops dead in your hand, so its speed can't break the grip. Only his return is caught like that. Every other crate still has to be on the crosshair.
- **While a rally runs** he stays out, stays where he is and does nothing else, his bullet hell included, and no other crate counts.
- **What you see:** a square over him for every hit it takes, teal for those he has had. While he winds up, a ring on the floor where it will come down. On its way "Catch it!" and a ring that closes in on the crate, white once it is in reach. In your hand a bar over the crate and a bigger one under "Throw it back!", red in the last second, with a tick that speeds up.
- The lid stops everything. Only a thrown or pushed crate counts, not one you hold (`physics/BodyTarget`), and it has to be a player's doing.
- **Nothing can be left over:** the easy catch lapses by itself after two ticks, and a rally whose crate or player is gone ends by its clock. In code: `JackEntity.Rally`.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Pitch** | 1.6 s, white line to where you stood, a crate rising over his head | Throws it. It hurts as any crate does, 6 at most | Step aside, then pick it up |
| **Glove** | 1.0 s, white line of 11 | A boxing glove on a spring | Step aside |
| **Roll** (round 3) | 1.3 s, a wide white line | The box rolls along it | Off the line |

- **How to begin is shown:** a teal ring round the nearest crate and "Throw it at him!" while he is out and no rally runs.
- He never takes a crate that somebody stands next to. Crates that leave the room come back.
- **For a party:** a crate for each to begin with, and anyone may catch what comes back. It goes to whoever threw last. **The director** never changes gravity or takes crates away here.

Numbers (first guess): 130 health a round, Glove 4, Roll 3.

## 39. Model brief: Jack

GeckoLib Animated Model, object id `jack`. Everything technical, and the renovation's look, as in §4 and §6. **Made** (`art/scripts/jack.py`). Box, lid, spring and glove are the model's; code only shows the wheels.

**Look.**
- *The helper:* a square toy box, sage sides with a cream frame, a spiral painted on the front, a crank with a terracotta knob on the right. A lid on a hinge at the back. Out of it a fat spring, and on the spring a round cheerful figure: cream face, two dot eyes, a big grin, a collar of terracotta and sage points, a soft cap with two brass bells, two mitten arms.
- *The renovation:* gray steel corners bolted on the box, a gray padlock on the lid, a gray plate with the work order on the front, and over the cap a gray box with the cold lamp.
- No clown make-up, nothing scary.

Hitbox 2.8 × 4.4. The box 44 px wide and 30 high, the figure up to 70.

| Bone | Parent | Contents |
|---|---|---|
| `root`, `box`, `lid`, `crank` | —, `root`, `box`, `box` | empty; the box; its lid; the crank |
| `spring_1` to `spring_3` | `box` | the spring. Each is stretched on its own, and the script puts the figure on the top end |
| `body`, `head`, `arm_left`, `arm_right`, `horn_left`, `horn_right` | `box`, `body`, `head` | the figure |
| `glove`, `glove_spring` | `box` | only seen in `attack_glove`, which has the glove's 11 blocks and its times from `JackEntity` |
| `box_1` | `box` | padlock and front plate. Gone after round 1 |
| `box_2` | `box` | the steel corners. Gone after round 2: wheels come out below |
| `wheels` | `box` | only from round 3 |
| `box_3` | `head` | the box with the lamp. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle`, `hidden` | 2.0 s, 0.5 s, loops | Sways on his spring; lid shut, box rattling, crank turning |
| `pop`, `duck` | 0.4 s, 0.3 s, once | Out with the arms up; in, and the lid falls shut |
| `spawn` | 2.0 s, once | The box drops in, the crank turns, he pops out at 1.6 s |
| `telegraph_pitch`, `attack_pitch` | 1.6 s hold, 0.6 s once | Both arms up under the crate; throws at 0.05 s |
| `telegraph_return`, `attack_return` | 1.1 s hold, 0.6 s once | Catches a crate in both mitts and is pushed back, lifts it over his head; tosses it at 0.05 s |
| `ready`, `giggle` | 0.8 s, loops | Arms out for the next one, bouncing; holds his belly and laughs, after a miss |
| `telegraph_glove`, `attack_glove` | 1.0 s hold, 0.95 s once | Winds up one arm; leans after it, glove furthest out at 0.25 s |
| `telegraph_roll`, `attack_roll` | 1.3 s hold, 0.4 s loop | Lid shut, box rocking on its wheels; rolling |
| `stunned` | 2.0 s, loop | Hanging over the front edge, arms down, bells swinging |
| `strain`, `yanked`, `break`, `hurt`, `death` | as §29 | |
| `freed`, `happy` | 3.0 s once, 4.0 s loop | Pops up as high as he can and says boo with open arms; bobs |

## 40. The Thermostat

Cold Storage's first final boss (`ThermostatEntity`, its floor `rooms/content/cold_storage/FloeArena`). It kept a small house warm. Then somebody set it to *forever* and locked it, and now it swings from too cold to too warm and finds no middle. **Claude's call.** Built. A robot wins all three rounds with the blade in 2½ minutes; no person has played it. In its own arena (`ColdArena`) it reads well in the pictures. To try it: The Thermostat on Cold Storage's board, or `/killclaude run boss finale_thermostat`.

A dial as tall as a house on two skis, blue on its right half and red on its left, with a needle for a nose. The Keeper sits behind the glass.

**Its unique thing: the needle is its health bar, its clock and its weak spot in one.** It stands in the cold or in the warm, and the whole floor is what the needle says. After two attacks **it turns itself over:** the needle creeps across the dial to the other side, glowing teal.
**Hit it in the face while it creeps and every hit knocks the needle back.** Three hits, and it is thrown right over the wrong end: the glass fogs, it doesn't know what it wants any more and lies open for 7½ seconds. Too late, and the needle arrives: a great blow, and the floor turns.

- **Any weapon, from the front.** From behind it clinks. A hit counts once every 5 ticks, whatever it does, so a fast gun doesn't skip the moment.
- **One hit more for each friend.**

| | Cold | Warm |
|---|---|---|
| Floor | Bare ice. You slide | Gray slush. You have grip |
| It | Slow and heavy | Quick |
| First attack | **Cold front** | **Heat lamp** |
| Second attack | **Icicles** | **Downhill** |
| When the needle arrives here | **Freeze:** everything within 11 of it | **Thaw:** everything further than 11 from it |

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Cold front** | 1.3 s, a white strip along the edge of the floor it comes from | A low wall of frost crosses the whole floor. Two in round 2, from two sides in round 3 | Jump over it |
| **Icicles** | 1.4 s, white discs, one on each player and four more | They come down and stay for 8 s. On ice they are something to stop against | Off the disc |
| **Heat lamp** | 1.1 s, a narrow white fan of 26 blocks, beside whoever it looked at | Its dial shines, and the beam turns through 120° in 3 s, over them and on | Run ahead of it, round behind the boss |
| **Downhill** | 0.8 s the first, 0.5 s each after, a white line | Skis across the floor three times | Beside the line |
| **Freeze**, **Thaw** | All the needle's way, filling in white: a disc round it, or everything but that disc | See above | Out, or in close |

| Round | What is new | What you see |
|---|---|---|
| 1 | It stands still while the needle creeps, 3.5 s | |
| 2 | **It skis round the floor while the needle creeps,** 4.5 s, always with its face to the middle | It goes to the edge first, and snow sprays from its skis |
| 3 | **It is both at once.** The floor is ice on one half and slush on the other, and cold and warm attacks take turns | A straight edge through the middle |

**Clear without a word of chat** (james, on the Skipper): the needle only ever moves for one reason, it glows only when hitting it does something, and every hit moves it. The words over it are "Knock it back!" while it creeps. Claude says one line at the start and one for each round.

- **Free:** the lock falls off, the needle settles in the middle, and the floor becomes what the level had there. The Keeper climbs out.
- **For a party:** one keeps its face turned, the others get in front too. It looks at whoever hit it last while the needle creeps, so it can be led.
- **Driven** (FINALE §3): its charge is Downhill, a groove of ice behind it.

Numbers (first guess): 160 health a round, Downhill, Freeze and Thaw 5, the rest 4. **Saved:** nothing; a finale broken off starts again. **The director sees** the rounds and who was hit by what. How often the needle was knocked back he doesn't see yet. **His:** which temper it starts in. **Never here:** low gravity, over a floor that makes you jump.

**What it needs of an arena:** a flat floor, 26 round the middle, 9 clear above it. It lays the floor's top layer anew (`FinaleFloor.set`, y −1) and takes away a snow carpet on it. It never opens a hole.

## 41. Model brief: The Thermostat

GeckoLib Animated Model, object id `thermostat`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* an old round wall thermostat come alive. A thick disc standing on its edge, cream enamel with a brass rim, a scale of ticks round it. **Its right half pale blue, its left half warm red** (so blue is on the left for whoever looks at it), with a flake and a sun. A brass needle from the middle, as long as the dial is wide, tip up. Under the needle's hub a round window
  with the Keeper behind it. Two dot eyes over the window and a smile under it. Two stubby mitten arms, a knitted scarf round the foot, and **two birch skis** on short legs. On the back a brass coil spring, visible.
- *The renovation:* a gray lock bar across the top of the dial with a label plate, on which **FOREVER** stands, and the cold lamp; a gray grille over the window with the work order; gray clamps round both skis.

Hitbox 3.4 × 5.0. The dial about 76 px across and 20 deep. **Its two halves and the needle must read from 40 blocks.**

| Bone | Parent | Contents |
|---|---|---|
| `root`, `body` | —, `root` | empty; disc, scale, face, window |
| `needle` | `body` | the needle, pivot at its hub on the front face. **Code turns it about Z,** 0 is straight up; no animation touches it |
| `door`, `keeper` | `body` | as §31 |
| `arm_left`, `arm_right`, `coil`, `scarf` | `body` | arms, spring, scarf |
| `ski_left`, `ski_right` | `root` | a leg and a ski each |
| `box_1a`, `box_1b` | `ski_left`, `ski_right` | the clamps. Gone after round 1: from then on it skis |
| `box_2` | `body` | the grille. Gone after round 2 |
| `box_3` | `body` | the lock bar. Gone at the end |

| Animation | Length | What it does |
|---|---|---|
| `idle`, `move` | 2.0 s, 1.0 s, loops | Ticks from side to side; skates, one ski after the other |
| `spawn` | 2.0 s, once | Comes up out of the floor on its edge, spins like a coin, stands |
| `telegraph_front`, `attack_front` | 1.3 s hold, 0.6 s once | Breathes in, body back; blows, contact at 0.1 s |
| `telegraph_icicles`, `attack_icicles` | 1.4 s hold, 0.5 s once | Both arms up, shivering; pulls them down |
| `telegraph_lamp`, `attack_lamp` | 1.1 s hold, 0.5 s loop | Leans back, squints; shines, leaning forward, trembling |
| `telegraph_run`, `attack_run` | 0.8 s hold, 0.3 s loop | Crouches over its skis; tucked right down |
| `telegraph_turn`, `attack_turn` | 6.0 s hold, 0.6 s once | Wobbles, arms clutching the dial, eyes on the needle; jumps and lands flat, contact at 0.15 s |
| `yanked`, `stunned` | 0.5 s, 2.0 s, loops | Reeling; on its back edge, skis in the air, the Keeper waving |
| `strain`, `break`, `hurt`, `death` | as §16 | |
| `freed`, `happy` | 5.0 s once, 4.0 s loop | As §31; sways, content |
| `drive_idle`, `drive_walk`, `drive_punch`, `drive_jump`, `drive_charge` | as the King's | Window open, no Keeper. It drives on its skis. Charging it is tucked right down |

## 42. The Collector

**Parked** (**Decided**, james, 2026-12-30: "You can park the collector too"). It was The Cache's final boss. That world left the game in 0.2.2, and the boss is kept whole for a world with a sea (ROADMAP §3c): **no run meets it,** and it is in no layer's finale, no unlock, not in the museum, and unknown to the director. Claude designed and built it; which world gets it is **Proposed**.

| What | Where |
|---|---|
| The boss and its arm | `enemy/boss/CollectorEntity` and `CollectorArmEntity`, registered in `EnemyEntities` as `parked()`; renderers in `enemy/client`; its barrage, film and words (`lang/en_us/parked/collector.json`) |
| Its stage | `rooms/content/parked/collector`: `CollectorCourt`, a bare round deck of planks, named in `Layers.PARKED`. The inside of The Cache's sea chest, where it used to fight, was not kept |
| The models' sources | `art/models/collector.bbmodel` and `collector_arm.bbmodel`, with `art/scripts/collector.py` and `collector_arm.py` |
| To try it | Playground, WORLDS, **THE COLLECTOR**, *The Collector*. Or `/killclaude run court collector` |
| Not kept | Its song, its trophy and Keeper's line in the hub, and its machine to drive in the ending. Whoever takes it gives it those |
| Checked | Two game tests (`collector`). A robot with the real client fights it: `runRunSelfTest -Pboss=finale/trial_0/trial_1/collector`. No person has played it |

It used to find what people had lost at sea and give it back. Then it stopped giving back.

An octopus of copper with a diving helmet for a head, sunk in the middle of the chest up to its window, and the Keeper looks out of that. Shut, nothing gets through the copper.

**Its unique thing: you don't fight it, you empty its hands.** Eight arms, and each one that comes up through the floor holds something it took. Hit an arm, with anything, until it lets go: one weapon less against you, and the thing lies there. **When every hand is empty it heaves itself up to see what is wrong,** looks at its arms, and is open for 7½ seconds.

| It holds | Telegraph | What it does | Answer |
|---|---|---|---|
| **Anchor** | 1.2 s, white line of 13 | Comes down along the line, and sticks for 1½ s | Beside it, then hit it |
| **Bell** | 1.1 s, white ring round it, 13 out | Rings: a ring runs out along the floor | Jump |
| **Hose** | 1.0 s, white fan of 14 | A jet that turns through 100°. It pushes more than it hurts | Behind it, or run ahead |
| **Idol** | 1.3 s, white discs | Shakes it, and gold rains on everybody, three times | Keep moving |

| Round | Hands | What is new | What you see |
|---|---|---|---|
| 1 | Anchor, bell, hose | They stay where they are | |
| 2 | Anchor, hose, bell, idol | **An arm goes under after each attack and comes up in another place** | White bubbles and light splinters where it will come |
| 3 | Two anchors, bell, hose, idol | **It wants its things back.** What an arm let go is fetched again after 12 s. Each thing only once | The thing lies there in a shrinking teal ring, with a hand feeling its way to it |

- **At most two attack at a time,** three with three players or more. The others only sway.
- **It pulls,** from round 2: *Mine!* 1.5 s, a white disc of 7 round the helmet while the floor draws you in, then it slaps down. 5. Walk away from it.
- **Not beaten while it was open?** It sinks again, and two arms come back with half their strength.
- **What to do is shown:** an arm shows how much it has left by how far its hand has opened, and it flinches with every hit. The words "Make it let go!" stand over the nearest arm only until the first one has let go. When it comes up: nothing, it is wide open and everybody sees that.
- **Free:** the arms push everything back out onto the floor, for whoever lost it. The Keeper climbs out through the window.
- **For a party:** everybody can take an arm. Arms get tougher with the party like a boss.
- **Driven** (FINALE §3): it walks on its own short arms, and its charge is a wheel, all arms rolled in.

Numbers (first guess): 100 health a round for the head, 34 for an arm. Anchor and *Mine!* 5, bell and gold 4, hose 1 each time. **Saved:** nothing. **The director sees** the rounds and what hit whom. Which things were let go he doesn't see yet. **His:** what the arms of round 3 hold. **Never here:** low gravity, because of the bell and the hose.

**What it needs of an arena:** a flat floor, 20 round the middle, 10 clear above it. It changes no block.

## 43. Model brief: The Collector

GeckoLib Animated Models, object ids `collector` and `collector_arm`. Everything technical, and the renovation's look, as in §4 and §6.

**Look.**
- *The helper:* a big round copper diving helmet, worn green in the creases, brass bolts and rims, one large round window in front with the Keeper behind it. Two dot eyes on a brow plate over the window and a smile stamped under it. Under the helmet a soft terracotta octopus skirt, and eight **short, fat, curled copper arms** with cream suckers, four before and four behind. It walks on these when it is driven. Round
  its neck a string of small finds: a spoon, a key, a button.
- *The renovation:* a gray clamp round the neck; a gray grille over the window with the work order; a gray box on the crown with the cold lamp and a coin slot.
- Not a kraken, nothing slimy: a toy.

Hitbox 3.4 × 5.0. Sunk, only what is above y 30 px shows, so face and window sit above that.

| Bone (`collector`) | Parent | Contents |
|---|---|---|
| `root`, `body`, `head` | —, `root`, `body` | empty; skirt; helmet, face |
| `door`, `keeper` | `head` | as §31 |
| `leg_1` to `leg_8`, each with `leg_n_tip` | `body` | the short arms |
| `box_1` | `body` | the clamp. Gone after round 1 |
| `box_2` | `head` | the grille. Gone after round 2 |
| `box_3` | `head` | the box on the crown. Gone at the end |

| Animation (`collector`) | Length | What it does |
|---|---|---|
| `idle`, `move` | 2.0 s, 1.0 s, loops | Bobs, looks about; waddles on its arms |
| `spawn` | 2.0 s, once | Turns up out of the floor like a screw, to where it is sunk. Code sets the height |
| `telegraph_mine`, `attack_mine` | 1.5 s hold, 0.6 s once | Arms spread wide, drawing in; slaps down, contact at 0.1 s |
| `yanked` | 0.7 s, once and hold | Heaves itself up, code moves it 30 px, eyes wide |
| `stunned` | 2.0 s, loop | Slumped over, turning its empty arms up and looking at them |
| `strain`, `break`, `hurt`, `death`, `freed`, `happy` | as §31 | |
| `drive_idle`, `drive_walk`, `drive_punch`, `drive_jump`, `drive_charge` | as the King's | Window open, no Keeper. Charging it rolls like a wheel |

**The arm,** `collector_arm`: comes straight up out of the floor, 5 blocks tall, 14 px thick at the foot and 8 at the tip, copper with cream suckers on its front. Hitbox 1.6 × 4.4. Bones `root`, `seg_1` to `seg_6` in a chain, `hand` at the end with `finger_1` to `finger_3`, and in the hand `hold_anchor`, `hold_bell`, `hold_hose`, `hold_idol`: **code shows one of them.**
The anchor 40 px, the bell 22, the hose's brass nozzle 26, the idol 18 and gold. The same four again under `root` as `drop_anchor` and so on, lying on the floor.

| Animation (`collector_arm`) | Length | What it does |
|---|---|---|
| `idle` | 3.0 s, loop | Sways |
| `rise`, `sink` | 0.8 s, 0.6 s, once and hold | Out of the floor; back into it |
| `telegraph_anchor`, `attack_anchor` | 1.2 s hold, 0.4 s once and hold | Far back; stretched out flat before it, 13 blocks long, at 0.15 s |
| `telegraph_bell`, `attack_bell` | 1.1 s hold, 0.6 s once | Holds it high; rings, contact at 0.1 s |
| `telegraph_hose`, `attack_hose` | 1.0 s hold, 0.4 s loop | Aims, swelling; sprays and shakes |
| `telegraph_idol`, `attack_idol` | 1.3 s hold, 0.5 s loop | Hugs it; shakes it over its head |
| `hurt` | 0.25 s, once | Flinches, on `seg_3` and up |
| `let_go` | 0.8 s, once and hold | The hand flies open, the arm goes limp and sinks |
| `reach` | 1.0 s, loop | Only the hand over the floor, feeling about |
