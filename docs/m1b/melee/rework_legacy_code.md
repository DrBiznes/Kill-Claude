# Legacy Code, reworked as a Rare (2026-12-31)

**Claude's call, awaiting playtest.** Asked for by james's rule for tiers ([../arsenal.md](../arsenal.md) §4f): a status builds
feed on, magic on the blade, a skill one sees. Numbers in `MeleeTuning`, code in `combat/melee/Plunge.java`.

| | What it does |
|---|---|
| LMB | Two swings for 48 and a smash for 60. Every hit opens a **wound** (bleed, `combat/status`): 8 over 4 s. Brackets and bits come off whom it cuts |
| RMB | A leap. Where you land, 66 within 4.5 blocks. Then old stone breaks out of the floor in two rings, out to 9.5 blocks: 34 and two wounds to whom the landing missed. 9 s |

- **The smash is no longer held back** for more. It comes down at once, and the wounds make up the difference.
- **The blade** has a green aura that rises off it.
- **No stone stands straight ahead,** so the way you look stays open.
- **The director** is told that its blows bleed and what the leap does (`ai/Facts`).
- **Ends:** stones not yet raised are dropped when the slab leaves the hand, and with death, leaving, a new level or the end of the fight (`Lingering`).

**Checked:** `legacyCodeIsHeavy` (the chain and its wounds, the landing, both rings, nothing beyond), the tier's damage a second,
and pictures a robot took from behind and from its own eyes. **Not checked:** a person playing it, two players, a boss,
uneven ground, the sound.
