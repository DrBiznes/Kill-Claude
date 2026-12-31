# Polearms in files of their own

Made 2026-12-31 (Claude's call, awaiting playtest). The kit and its rules: [../melee-kit.md](../melee-kit.md). Git Pull, Cron Job and Reply All are in
[../arsenal.md](../arsenal.md).

## Heap Dump (Common)

A great shovel. LMB: a wide blow each way (26), then a chop into the floor (42) that throws up a little of it. **RMB** scoops up the floor and flings
it in a 60° cone 9 blocks ahead: 34 to everyone in it, knocked back. Every 8 s. No magic: the chunks are real blocks of whatever floor it dug into.
Weak against what stands behind or beside you.

## Counterweight (Uncommon)

A staff with an iron weight. LMB: two heavy blows (23) and a full turn (30), all of which push far. **RMB** pole vaults up and ahead, then dives:
36 to everyone within 4.5 blocks, stunning those within 2.5 and tossing the rest. Each block fallen beyond 6 adds 5, up to 60, so a ledge is worth
looking for; a vault over flat ground does 36. No fall damage, also if it is put away in the air. Every 10 s.

## Five Nines (Rare, SHOCK)

A war banner on a glaive. LMB: two cuts (28), then a turn (34) with a bolt (10) on everyone it cuts, which shocks. **RMB** plants the standard ahead
and to the right: 30 to those within 4 blocks, then 8 s in which lightning strikes two enemies within 7 blocks every half second (14, shocks).
While its holder stands in that field they swing and walk 20% faster and take 20% less damage. Pennants mark the edge, with lightning jumping between
them at head height, so that nothing on the floor looks like an enemy's warning. It ends when the weapon leaves the hand. Every 16 s.

## New in the kit

`Fx.rubble` (shape `RUBBLE`, `kit/client/RubbleFx`): flung chunks of a real block that tumble, land and crumble, never drawn close to the eye.
`Fx.floor` says what the floor under a point is made of.
