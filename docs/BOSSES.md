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
| **Moving Parts**, "getting around" | **The Stationmaster**, an engine in the shaft | Riding platforms | Three couplings, each only reachable from a moving platform at the right moment | It speeds up what you ride, then reverses it |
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
