# Layer 1 bosses (v0.1)

Written 2026-12-27 from the user's ask: a custom boss for every branch, in the "three times and you
win" shape of a Zelda boss, with the Hookshot carrying the whole fight in its own branch. The layer's
finale comes on top of these. Names, looks and lines are placeholders until the story lands; they are
translation keys, texture and separate bones, so they can change without touching a fight.

## 1. Rules for every branch boss

1. **One idea: the one the branch just taught.** The boss is the branch's last exam.
2. **Three rounds.** Each round you *open* the boss using that idea, then hurt it with whatever you carry. A
   round's share of its health is gone, a piece of it breaks off, and the room changes. The third time, it falls.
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

| Branch | Boss (working name) | The idea | How it opens | What changes each round |
|---|---|---|---|---|
| **Line of Sight** | **The Proctor**, a floating eye | Hookshot | You hook it and drag it out of the air | The floor falls away, ring by ring |
| **Containment** | **The Warden**, a heavy with a door for a shield | Pure combat | Bait its charge into a pillar | It loses the shield, then its patience: faster, longer strings |
| **Moving Parts** | **The Drive**, an engine in a shaft | Riding platforms | Three couplings, each only reachable from a moving platform at the right moment | It speeds up what you ride, and reverses it |
| **Load Test** | **The Hoist**, a crane claw on rails | Heavy things | It drops crates at you; shove one onto the plate under it and the press comes down | Fewer crates, and it starts taking them back |
| **The Drop Tower** | **The Countdown**, a rocket that won't launch | Height | Fall on its nose from the gantry or a launch pad. Slam does it from lower down | It climbs a stage each round, with more wind |
| **The Greenhouse** | **The Overgrowth**, a plant in the basin | Water level | Turn a valve to float up to its flower | Higher water, smaller islands, roots that shut valves again |
| **Layer finale** | **The Tutorial** (COMBAT §4) | What you learned | Three rounds. Each branch you finished gives one round its way in | It stops announcing its attacks |

Two are pure combat at heart (Warden, Countdown), two are about the room (Drive, Overgrowth), two about a tool or a thing you
handle (Proctor, Hoist). No two open the same way.

**Hookshot elsewhere.** You keep it for the rest of the run, so the other arenas may have one or two
hook points as a faster way up. The level check must pass without them. In the finale, having finished Line
of Sight means one round opens by hooking, as the Proctor's first round does.

**Build order:** the Proctor first, with the shared boss code. Then the Warden, because it needs no
new room. The others follow with the branch rebuild after the story.

## 3. The Proctor

A big eye hanging in the exam room of Line of Sight, watching you sit the test. The room is the one that
is there: a round floor in three rings over a drop, anchors in the ceiling, the way out above.

**Shut:** it hovers about nine blocks up, turning to keep its eye on someone. It turns slower than you can run.

| Attack | Telegraph | What it does | Answer |
|---|---|---|---|
| **Stare** | 1.2 s, white line on the floor, locked | A fan of orange shots along the line, five times | Step off the line, or put cover between you |
| **Drop** (from round 2) | 0.9 s, white ring | It stamps the air: blue waves run out along the floor | Jump |
| **Blackout** (round 3) | 1.5 s, the anchor sparks | The anchor you hang on goes dead for 5 s | Let go and take the next one |

**Three rounds**

| Round | Floor | How to hook it | Teaches |
|---|---|---|---|
| 1 | All of it, with cover | After a Stare its eye stays open, straining, for 3 s. **Hook the eye** | It can be hooked at all |
| 2 | Outer ring gone | The eye has a lid now. There is a **handle on its back**. It can't turn while it stares: get round it, on foot or over an anchor | Hooking from the right place |
| 3 | Only the middle left | It keeps out over the drop. **Hook the ring on top of it from the air**: take an anchor, let go above it, fire. Your weight brings both of you down | Swinging and hooking together |

- **Hooked right** (rounds 1 and 2), it comes flying down the chain at you and crashes. It lies open for 7 seconds.
- **Hooked wrong**, the hook clinks off and the right spot flashes.
- After each round a plate comes off, a few Tokens drop in (they carry ammo and healing), and the next ring of floor cracks,
  then goes. It does nothing for those four seconds.
- **Last round won:** it goes down through the middle of the floor and takes it along. You leave by the ceiling anchors, as before.

Numbers (first guess): 110 health a round, Stare 2.4 a shot, Drop 3, body crash 0.

## 4. Model brief: the Proctor

GeckoLib Animated Model, object id `proctor`, cubes only, box UV, texture 128×128, 16 px a block. Origin at
the feet centre, front −Z. Shared palette and rules as in [m1/models.md](m1/models.md): `hurt` keys only
`root`, telegraphs end on the pose their attack starts from, keys on a 20 fps grid, no Molang.

**Look.** One of the lab's own friendly things that something else has got hold of. Under the armour: a rounded off-white
casing (a cube with stepped corners), one large eye, small stubby cable ends below. It should look kind once the armour is
off. Over it: three pieces of black angular armour that don't fit, bolted on crooked, with thin cold-white light in the
seams. Chunky and readable from 20 blocks, Minecraft Dungeons style. No logos, no real branding.

Hitbox 2.6 × 2.6. Casing about 32×32×32 px, centred at y 21; with armour no wider than 46 px.

| Bone | Parent | Pivot | Contents |
|---|---|---|---|
| `root` | — | 0,0,0 | empty; hurt, spawn, death |
| `body` | `root` | 0,21,0 | the casing |
| `eye` | `body` | 0,21,−14 | dark socket, orange iris, white pupil; moves up to 3 px and scales |
| `lid_top`, `lid_bottom` | `body` | 0,31,−16 / 0,11,−16 | casing lids that meet over the eye |
| `armor_1` | `body` | 0,21,0 | brow and cheek plates round the eye. Gone after round 1 |
| `armor_2` | `body` | 0,21,0 | the back shell. Holds `handle_back`. Gone after round 2 |
| `handle_back` | `armor_2` | 0,21,17 | a D-shaped grip, orange, about 10 px across, sticking out 5 px |
| `armor_3` | `body` | 0,37,0 | a crown on top. Holds `handle_top`. Gone at the end |
| `handle_top` | `armor_3` | 0,40,0 | the same grip, standing up |
| `cable_1`, `cable_2`, `cable_3` | `body` | under the casing | three short hanging cables with plugs, 10–14 px |

Eye, grips and the armour's seams glow (glowmask).

| Animation | Length | Loop | What it does |
|---|---|---|---|
| `idle` | 4.0 s | loop | Bob 2 px, cables sway, eye looks about, one blink |
| `move` | 2.0 s | loop | Leans 8° forward, cables trail |
| `spawn` | 2.0 s | once | Drops in curled up with lids shut, stops, lids open, eye finds you |
| `telegraph_stare` | 1.2 s | hold | Leans back, eye shrinks to a point, brow comes down |
| `attack_stare` | 1.0 s | once | Five kicks, at 0, 0.2, 0.4, 0.6, 0.8 s |
| `telegraph_drop` | 0.9 s | hold | Rises 10 px and pulls its cables in |
| `attack_drop` | 0.5 s | once | Slams down 14 px, squashes, returns |
| `strain` | 1.0 s | loop | Eye wide (1.35×), lids forced apart, trembling. Reads as "now" |
| `yanked` | 0.5 s | loop | Tipped 25° toward the front, cables streaming behind, eye wide |
| `stunned` | 2.0 s | loop | On the floor tipped 20° to a side, eye rolling, lids half shut, cables limp |
| `break` | 1.5 s | once | Shakes hard for 0.8 s, arches, bursts open at 1.0 s |
| `hurt` | 0.25 s | once | `root` only |
| `death` | 3.0 s | hold | Shudders, goes still, the eye looks up once, softens, and it sinks out of sight |
