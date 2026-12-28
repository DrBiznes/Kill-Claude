# The Paper Dragon, as built

The design is [README §4a](README.md). This page says how the branch stands in the game and where it left the design. Code: `rooms/content/branches/paper_dragon`, the boss in `enemy/boss/PaperDragonEntity`, the blocks in `rooms/content/fine_print/PaperBlocks`.

**Where it is:** a branch of The Fine Print, with its own place in the land. On the playground's page FINE PRINT BRANCHES, and in every trial run of the world. No real run draws the world yet.

**Checked:** `levelViews` finds every spot reachable; a robot (`runRunSelfTest -Pboss=branch/paper_dragon`) walks it from the tail to the wool. **No person has played it.**

## 1. Changes to the design (Claude's call)

| Design | Built | Why |
|---|---|---|
| In at the mouth, out at the tail | **In at the tail, towards the head** | Every room is then a walk against its breath, and the boss is where the breath comes from. Walking with the wind was the easy way round |
| A line 60 long | **A coil, square with round corners, round the boss court** | From every room's far end you are nearer the head. The court's walls are its own body |
| Folds 2 thick | **1 thick, 3 high** | A fold reads as a sheet of card standing up. 2 thick looked like a wall |
| The throat's flap | **None.** Folds alone do it | Two rules in the first room were one too many |
| The long run with a Legacy | **The belly:** loose lanterns and an elite | The lanterns are what the room is about, see §3 |
| A hole in the paper with a view | The last rib opens into the court itself | You see the whole head, awake |

## 2. Its breath

One clock for the whole body (`Breath`): in 5 s, held 1.5 s, out 3.5 s. All rooms breathe together.

- **In:** dust drifts to the head. Loose lanterns roll after it.
- **Held:** the creases that will rise turn white. Some rise every breath, some only on odd ones, some only on even ones.
- **Out:** the folds stand up in three steps, lifting whoever is on them. Then the gust leaves the head end at 32 blocks a second. Whoever has no fold within 7 blocks upwind takes 3 and is thrown. Enemies take 8 (scaled by difficulty) and are thrown further. After the hit it keeps pushing.
- **A fold has a gap.** The gust comes through it, so behind the gap is not shelter.
- Folds are blocks of ours (`paper_crease`, red line, white when lit) that become `card_brown`. **The crease does nothing when clicked:** the layer's `page_edge` is the block that turns.
- Folds only work where somebody is near. A fold that is up comes down when everybody leaves.

## 3. Rooms

| # | Room | Where | What is there |
|---|---|---|---|
| 1 | The tail | South, going east | Five creases, nothing alive. The third and fifth rise on alternate breaths |
| 2 | First ribs | East, going north | It has swallowed something: the room bulges. Two waves, three loose lanterns, a reset button |
| 3 | The heart | North, round | A lantern of cloth on four ropes. Three bellows on ledges 4 up: the only way up is to stand on the crease below when it rises. The lantern lights a third with each |
| 4 | The belly | West, going south | Two waves and an elite, four loose lanterns |
| 5 | The last rib | South-west corner | Supplies. A slanting way down into the court |
| 6 | The court | Middle, 42 across, open to the sky | The boss. Wool in the south-east nook, the way back in the north-east |

**Physics.** The lanterns are loose bodies (Sable, mass 0.4). Breathing in pulls them to the head, the gust flings them back down the room at 13 blocks a second, and a flung lantern hurts what it hits (`PhysicsDamage`). So a lantern left between you and the enemy is a shot the dragon fires for you, once a breath. The heart hangs on real ropes.

## 4. The boss

The head is **blocks**, built once on each side of the court and shown one at a time (`DragonCourt`). The entity is its face and stands on the nose. It is on the Figurehead's model until the Blockbench thread has made one (brief: a paper lion-dog mask with steel plates, `docs/ENEMIES.md` §8 has the queue). 150 health a round, three rounds.

| Attack | Warning | What it does |
|---|---|---|
| Snap | White line 11 long, 0.8 s | The face darts forward along it. 4 |
| Whiskers | White fan, 1 s | Low sweep, 9 round the nose. Jump it. 3 |
| **Breath**, every third | Creases turn white while it draws in, 2 s, and a fan | The lit creases rise, then it breathes at whoever it was aiming at. 5 to everyone in the fan with no fold between |

**How it opens.** If a risen fold stands on its aim within 8 of its nose, the breath comes back: the steel plates come off (the head changes to the open one), it is down for 6 s and can be hurt. So you stand behind the fold nearest its nose, and it must be aiming at you.

| Round | What changes |
|---|---|
| 1 | All six creases rise. Any place behind the near fold works |
| 2 | Only one half of the near fold rises, a different half each breath. You have to stand behind that half |
| 3 | Before each breath the head moves a quarter round the court. The white creases show where to |

## 5. Still to do

- The model of its face, and sounds of its own (it borrows the Breeze and bamboo doors).
- The gust should bend light things in the room (hanging lanterns sway).
- Balance: nobody has fought the waves with the gust on. The robot kills by number.
- Its place on The Fine Print's map, when there is one.
