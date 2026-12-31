# Swords

Claude's call, awaiting playtest. The rules all melee weapons keep are in [../melee-kit.md](../melee-kit.md).

## Bit Shift (Common)

**A greatsword whose blade is stepped** in three, each step shifted a pixel forward, with ones and noughts cut down it. No magic. Slow broad sweeps and a
chop (26, 26, 38) that lands low, as cracks and chips.

- **RMB held** (up to 3 s) guards: blows from the front do a fifth, walking is slow. **Let go** and it counters for 26, reach 4.2. Each blow caught on the
  guard shifts it left, which doubles it, up to twice (52, 104), and repeats the cut further out. A "x2" or "x4" says so. 8 s.
- Blows from behind, burns and bleeds are not caught.

## Merge Conflict (Uncommon)

**Two half blades fused,** green and red, with a jagged white seam and a crossed guard. Cuts are green from the right and red from the left (16, 16, 22).

- **RMB** lunges up to 7 blocks and stops just short of the first enemy ahead. A green and a red cut cross on the floor there (10 to whom it passes through),
  and 0.8 s later the X goes off for 34 to all within 3.5 blocks. 7 s.

Grander than Bit Shift by the colours and the delayed burst; no status, nothing that builds.

## Burn Rate (Rare)

**A wavy black blade with a glowing seam** and a coin for a pommel. Cuts 17, 17, and 25 that sets alight (BURN, 5 a second, 3 s), with a tongue of flame at
each side.

- **RMB** sends a wall of blocky flame 9 wide down the floor, 16 blocks: 32 once to each enemy and BURN 8 a second for 4 s. It is low in the middle and near
  by, so the way ahead stays clear, and tall at its ends and far off. Walls stop the columns that meet them. 13 s.
- Its item id is `burn_rate_blade`: the passive item Burn Rate has `burn_rate`. Both show the name "Burn Rate".
