# Daisy Chain, reworked (Rare, SHOCK)

Made 2026-12-31 (**Claude's call, awaiting playtest**). Code: `combat/melee/weapons/DaisyChain.java`, tests `dev/melee/DaisyChainGameTests`. The kit and its
rules: [../melee-kit.md](../melee-kit.md). A whip: far and narrow, and the one that joins a group up.

| | |
|---|---|
| **LMB** | 2 sweeps of 6.5 blocks and 70° for 36, then one of 100° for 52. Every cut shocks. The blade lashes out as a chain strung with daisy heads |
| **On one enemy** | 54 a second (measured 53.9) |
| **RMB** | Throws the chain, up to 12 blocks, at whoever you look at, or the nearest within 35° of your look. It runs on to the nearest within 6 blocks of the last, six enemies at most: 40 and a shock each, under great blooms. For 2 s a cut on one does 30% to the rest. Then it snaps taut, drags them into a heap and does 30 |
| **Recharge** | 10 s, 1.5 s if it caught nobody |
| **Weak** | One enemy alone gets little from it, the arc is narrow, a boss is strung and hurt but never dragged |

- **It ends** when the weapon leaves the hand, on death, leaving or a new level: nobody is yanked then, and the links are gone.
- **Why the 35°:** a straight line 1.2 wide missed anyone who aimed at the middle of a group, which is the obvious place to aim.
- **Looks:** white, daisy yellow and stalk green (`Palette.DAISY`, `Fx.Lash.DAISY`). The blade's aura rises from the last three links.
- **Model:** unchanged, from `art/items/melee_models.py`.
- **Not checked:** no person has played it. The blooms can stand near the crosshair in your own eyes when a group is straight ahead.
