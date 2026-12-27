# Layer 1 bosses (v0.2)

Written 2026-12-27 from the user's ask: a custom boss for every branch, in the "three times and you
win" shape of a Zelda boss, with the Hookshot carrying the whole fight in its own branch. The layer's
finale comes on top of these. Who they are follows the story proposal (STORY.md §5e, not yet approved by the
user): each is the friendly machine that taught its branch's lesson, with a renovation part bolted on. You tear the
part off in three rounds and it is itself again. **You never kill one.** Names are ours, and are translation keys.

## 1. Rules for every branch boss

1. **One idea: the one the branch just taught.** The boss is the branch's last exam.
2. **Three rounds.** Each round you *open* the boss using that idea, then hit it with whatever you carry until a piece
   of the renovation breaks off and the room changes. The third time, all of it is off and the helper is free.
3. **Opening it is the skill, damage is the build.** Shut, it takes nothing and says so (a clink, no
   number). Open, everything hurts it. A strong build ends a round in one opening, a weak one in two or
   three. No build skips a round: health stops at the end of the round it is in.
4. **Each round asks for the same idea in a harder way,** never a new one: do it, do it under a
   condition, do it while the floor is against you.
5. **It shows how.** The part to use glows orange-white and faces you when it can be used. If nobody has opened it for 25
   seconds, Claude gives a hint in chat.
6. **Only tools the player must have.** Two of three open branches are finished in any order, so a boss can rely on:
   the double jump, the starting set, and what its own branch hands out. Anything else makes it easier, never possible.
7. **Falling costs a heart and a half and a few seconds**, not the fight. Losing is losing to the boss.
8. 90 seconds to 2½ minutes for one player. Health +60% per extra player.

## 2. The set

| Branch, and its lesson | Helper | The idea | How it opens | What changes each round |
|---|---|---|---|---|
| **Line of Sight**, "looking up" | **The Stargazer**, a floating telescope eye | Hookshot | You hook it and drag it out of the air | The floor falls away, ring by ring |
| **Containment**, "sharing the playground" | **The Hall Monitor**, a big toy guard with a gate for a shield | Pure combat | Bait its charge into a post | It loses the gate, then its patience: faster, longer strings |
| **Moving Parts**, "getting around" | **The Stationmaster**, a toy engine clamped to the pole in the shed | Riding platforms | Its coupling can only be knocked loose by someone level with it, off a lift | It climbs higher, and what you ride runs faster, then the other way |
| **Load Test**, "lifting with your knees" | **The Dockhand**, a crane claw on rails | Heavy things | It drops crates at you; shove one onto the plate under it and the press comes down | Fewer crates, and it starts taking them back |
| **The Drop Tower**, "trying something scary" | **The High Striker**, a fairground strength machine | Height | Fall on its pad from high enough to ring the bell. Slam does it from lower down | The bell goes up a stage each round, with more wind |
| **The Greenhouse**, "looking after something" | **The Gardener**, in the crown of the giant flower | Water level | Turn a valve to float up to its flower | Higher water, smaller islands, roots that shut valves again |
| **Layer finale** | **The Tutorial**, with the Keeper locked inside | What you learned | Three rounds. Each of the first two finished branches gives one round its way in; the last always opens with plain combat and the double jump | It stops announcing its attacks. The last hit opens it and the Keeper climbs out |

One is pure combat (Hall Monitor), one is combat with height (High Striker), two are about the room (Stationmaster,
Gardener), two about a thing you handle (Stargazer, Dockhand). No two open the same way.

**Hookshot elsewhere.** You keep it for the rest of the run, so the other arenas may have one or two
hook points as a faster way up. The level check must pass without them. In the finale, having finished Line
of Sight means one round opens by hooking, as the Stargazer's first round does.

**Starting the finale.** Two wools of three are enough. The second one makes the monument ready, and the party
starts the finale there itself, so "one more branch, or go now?" is a real choice. Doing the third branch first gives the
finale's last round an easier way in.

**Build order:** the Stargazer first, with the shared boss code. Then the Hall Monitor, because it needs no
new room. The others follow with the branch rebuild after the story.

## 3. The Stargazer

A telescope that floats, in the observatory at the end of Line of Sight. It taught people to look up. Now it has a gray box
clamped round it and a cold lamp where its lens light was, and it stares at whoever comes in. The room is the one that is
there: a round floor in three rings over a drop, anchors in the ceiling, the way out above.

**Shut:** it hovers about nine blocks up and turns to keep its eye on someone, slower than you can run round it.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Stare** | 1.2 s, white line on the floor, locked | A fan of orange shots along the line, five times | Step off the line, or put cover between you |
| **Drop** (from round 2) | 0.9 s, white ring | It stamps the air: blue waves run out along the floor | Jump |
| **Blackout** (round 3) | 1.5 s, the anchor sparks | The anchor you hang on goes dead for 5 s | Let go and take the next one |

**Three rounds**

| Round | Floor | How to hook it | Teaches |
|---|---|---|---|
| 1 | All of it, with cover | After a Stare its eye stays open, straining, for 3 s. **Hook the eye** | It can be hooked at all |
| 2 | Outer ring gone | There is a **handle on the back** of the box. It can't turn while it stares: get round it, on foot or over an anchor | Hooking from the right place |
| 3 | Only the middle left | It keeps out over the drop. **Hook the handle on top from the air**: take an anchor, let go above it, fire. Your weight brings both of you down | Swinging and hooking together |

- **Hooked right**, it comes flying down the chain (rounds 1 and 2), or you fly to it and ride it down (round 3). It crashes
  and lies open for 7 seconds.
- **The mark** sits on the eye or handle, and shows only while the hook would hold from where you are: orange when it comes to
  you, teal in round 3 when you go to it. If the mark was there when you fired, it holds.
- **Down, it is solid.** You ride it down standing on its lid. When the last piece bursts it pushes you off, so it can lift.
- **Round 3 asks for level with it, not far above it** (built 2026-12-27): a robot letting go beside it missed four out of
  five times when it had to be above, because you fall while the hook flies.
- **Hooked wrong**, the hook clinks off and the right spot flashes.
- After each round a piece of the box comes off, a few Tokens drop in (they carry ammo and healing), and the next ring of
  floor cracks, then goes. It does nothing for those four seconds.
- **Free:** the last piece falls through the middle of the floor and takes it along. The Stargazer wakes up, floats to the
  way out and lights it for you. It stays there and watches you go. You leave by the ceiling anchors, as before.

Numbers (first guess): 110 health a round, Stare 2.4 a shot, Drop 3, crash 0.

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

**Opening it:** hit the coupling, with anything, while you are level with it and behind it: on a deck or a ledge, no more than
three blocks above or below. It can't turn from the start of an attack until it has its breath back, about 3½ seconds. From the floor it clinks, so a gun is no way round the lifts. It slides down the pole, crashes on
the turntable and lies there for 7 seconds.

| Round | Where it hangs | What you ride |
|---|---|---|
| 1 | 8 up | The decks go round slowly |
| 2 | 14 up | Faster |
| 3 | Changes between 8 and 14 with every whistle | Faster still, and the other way after every whistle |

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
