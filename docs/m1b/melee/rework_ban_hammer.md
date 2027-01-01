# Ban Hammer, reworked as a Rare (2026-12-31)

**Claude's call, awaiting playtest.** Asked for by james's rule for tiers ([../arsenal.md](../arsenal.md) §4f): a status builds
feed on, magic on the blade, a skill one sees. Numbers in `MeleeTuning`, code in `combat/melee/Ban.java`.

| | What it does |
|---|---|
| LMB, first | A wide blow for 46. Chips off the floor |
| LMB, second | Straight down for 69, and whoever it hits is **banned**: marked (`combat/status`, 10% more damage) for 6 s, with a no-entry sign over their head |
| RMB | The hammer goes up, and 0.6 s later a gavel 5 blocks tall has come down on whom you look at, up to 14 blocks. 90 within 2.8 blocks, 40 to the rest within 6.5, and all of them banned. Light ones fly, and a wall adds 40. 10 s |

- **The blade** has a red aura, its pixels drawing in on the head.
- **Against a boss** there is no push and no lift.
- **The gavel stands at a slant and leaves soon after it lands,** so that it does not wall off the middle of the view. It still crosses it for under a second.
- **The director** is told that it marks, strikes far and flings light ones into walls (`ai/Facts`).
- **Ends:** the signs go when the hammer leaves the hand, and with death, leaving, a new level or the end of the fight (`Lingering`).

**Checked:** `banHammerThrowsThemOut` (the gavel, the wave, the wall, the mark, the two blows), the tier's damage a second,
and pictures a robot took from behind and from its own eyes. **Not checked:** a person playing it, two players, a boss, the sound.
