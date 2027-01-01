# Heavy

Slow two-handed things: wide swings and a blow from above. All numbers are Claude's call, awaiting playtest; none has been tried by a person.
Brute Force, Force Quit, Legacy Code, Ban Hammer and Singularity are older and live in `combat/melee/MeleeModule`.

| Weapon | What it does | Against its neighbours |
|---|---|---|
| **LGTM** (Common) | A rubber stamp as big as a sledgehammer. Two swings (34), then a stamp (52) that leaves its print: 40 a second. RMB: a hop, and the stamp comes down ahead, 70 within 3 blocks, pinning for 0.8 s. 8 s | No magic: ink and dust. Where Brute Force charges, this jumps |
| **Mechanical Keyboard** (Common) | Quicker: 30, 30, 48. Keycaps come off when it is slammed down. RMB: slammed down, 11 keys fly in a 90 degree fan 9 blocks ahead, 48 to each enemy once. 8 s | The one heavy Common that reaches across a room |
| **Kill Switch** (Uncommon) | 39, 39, 60 overhead, which clicks the button: a 0.5 s stop near the impact. RMB: the button driven into the floor, 50 within 4.5 blocks all round, stopped 1.5 s. 9 s | The trick is the stop, behind you too |
| **Return Statement** (Uncommon) | 42, 42, 54. RMB hurls the axe 13 blocks (34), hold RMB and it spins there (12 every 0.35 s, up to 1.5 s), let go and it returns (34), dragging light ones back. 8 s | Range and gathering; no swinging while it is away |

**The hand is empty while the axe is out:** its item takes `custom_model_data` 1, whose model (`return_statement_thrown`) is only the
wrist loop. Putting it away, dying or leaving takes the component off again.

**For the director:** LGTM and Kill Switch like enemies that crowd in, the Keyboard and Return Statement open rooms with enemies apart.
