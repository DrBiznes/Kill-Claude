# Polearms in files of their own

Code `combat/melee/weapons/`, rules of the kit [../melee-kit.md](../melee-kit.md). All of this is **Claude's call**, awaiting playtest. Robots have used it; no person has.

## Main Branch (Legendary, earned by winning 10 branches)

A living greatstaff. Sweeps 30, 30 and a round one 48; a fifth of each comes a moment later from roots that break out under the one struck and anybody within 2 blocks of them.

RMB: a tree grows 14 ahead and 10 to the left (the right where there is no room), up to 17 tall, under any ceiling. Three times its roots crawl to every enemy within 22 blocks and run them through (25 each), then the crown falls on all of them (70). 7 seconds; every 20. Put away, the tree is gone at once.

The tree is drawn by `kit/client/TreeFx`: sent again every 3 ticks, so it ends when the server stops sending. It turns ghostly when close or looked straight at, so that it never hides a fight.
