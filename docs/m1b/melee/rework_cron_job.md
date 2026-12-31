# Cron Job, reworked (Rare, BLEED)

Made 2026-12-31 (**Claude's call, awaiting playtest**). Code: `combat/melee/weapons/CronJob.java`, tests `dev/melee/CronJobGameTests`. The kit and its
rules: [../melee-kit.md](../melee-kit.md). A polearm: wide, and the one that keeps a place.

| | |
|---|---|
| **LMB** | Right, left: 4.6 blocks and 170° for 31. Then all the way round for 40. Every cut leaves a wound, 1 a second for 3 s |
| **On one enemy** | 54 a second with the wounds (measured 54.1) |
| **RMB** | Books a job where you stand. A great clock hangs at its far side. Ghost scythes reap within 5 blocks for 35, then every 1.5 s as the hand comes round, four runs; a fifth does 60, with four great scythes out of the sky. Each run pulls a little towards the middle and wounds |
| **Recharge** | 14 s |
| **Weak** | The job stays where it was booked; whoever walks out of it is safe. A boss is never pulled |

- **It is called off** when the weapon leaves the hand, on death, leaving or a new level.
- **The view stays open:** the clock stands high ahead of the spot (straight overhead nobody saw it), the whirling scythes pass above the heads and the great
  ones come down on the slants. No full ring on the floor until the last run, and that one is a flash of gold, not a warning.
- **Looks:** gold (`Palette.GOLD`). The blade's aura drips.
- **Model:** unchanged, from `art/items/melee_models.py`.
- **Not checked:** no person has played it. A clock booked facing a wall is hidden in it.
