# The Ghostwriter, as built

The Fine Print's first final boss. The design is [README §3](README.md#3-the-finale-the-last-page). This page says how it stands and where it left that design. Everything here is **Claude's call** and no person has played it.

**Where it is:** playground only, page THE GHOSTWRITER, on a bare court of its own (`LastPage.COURT`, in `Layers.COURTS`). No run goes there. Once the land has its castle, `LastPage.GHOSTWRITER` goes into the layer's `finals`, and the court and its page can go.
**What it looks like:** The Thermostat's model stands in. The real one is in the Blockbench queue (`ghostwriter`, hitbox 4 × 6). Roller and flying letters are plain boxes drawn by `GhostwriterRenderer`.
**Checked:** two game tests (`ghostwriter`), and a robot with the real client won all three rounds: `scripts/cloud-client.sh runRunSelfTest -Pboss=finale/trial_0/trial_1/ghostwriter`, pictures in `build/room-review/boss/`.

![Page about to turn, the roller, the crease turning, and the press open](pictures/ghostwriter.jpg)

## 1. What it needs of the map

Only the promise of BOSSES §1a: a middle, a radius and a flat floor (`ExamYard`). The crease, the rail and its lamps go **into** the floor, so the court stays flat, and every block is put back when it is free or removed. So it can fight in any layer's arena. The land's court must not have a crease of its own inside the radius.

## 2. The court

- **The crease** runs through the middle, along z at first (the book's fold). The press sits 13 from it, in the east.
- **The rail** lies parallel to the crease under the press, 25 long, with three stops 10 apart. **The stop that is lit is where it takes the next page.**
- **A letter** is 4 × 4 and 2 high, black card with a cream face. It is solid: cover from the roller, and something to stand on. Eight at most, then the oldest crumbles. One that the press rolls over crumbles too.

## 3. One cycle: two attacks, then the page

| Step | Warning | What happens |
|---|---|---|
| **Capital** | 1.2 s, a white square on each player | A letter comes down and stays. 5, and whoever was under it stands on top. It never prints across the crease or on itself |
| **Ink roller** | 1.1 s, the half page white | Runs along the crease over the half the nearest player is on, 1.1 blocks a tick. 4 below knee height (0.75). For 4 blocks behind a letter it is still in the air |
| **Full stops** | 1.0 s, five discs | A drop each, 3, and a puddle for 6 s that slows by half (`PatchEntity.Kind.INK`). Up to three are on players |
| **The page turns** | 2.0 s, crease lit, white squares where letters will land | See §4 |

A cycle is a capital and one of the other two, in changing order, then the page. Roller and full stops take turns.

## 4. The page

- **Everything changes sides at once:** letters, puddles, and everybody who stands on the floor of the court. The press stays.
- **Whoever is in the air when it turns stays** on their side. That is the one way to be hit: a letter that lands where they come down does 4 and they stand on top. *The design said "an outline hurts", and with everybody carried nobody could ever be in one. A jump as the way to stay gives the outlines a meaning and the player a choice.*
- **The ride is a move, not a throw.** You are set down at the mirrored place 0.6 s after everything lifted, looking the way you looked. *A real throw as in The Page Turner would be better. It waits until that one has shown whether being thrown is fun.*
- **A letter that reaches into the press's footprint lands on it** and bursts. One is enough, two from three players on. It is open for 7.5 s. A letter that lands within a block or two only rattles its plate.
- **On course:** when enough letters are going to land on it, a teal ring lies round the press during the warning, and its words beat. *The design said gold. Teal is what this game uses everywhere for "this can be done now".*

## 5. The rounds

| Round | New |
|---|---|
| 1 | It sits still. **Its first letter goes to the place that lands beside it,** and the page comes straight after: a near miss with a rattle, before anybody has to do anything. Over it stands "Turn it on itself!" until a letter has opened it once |
| 2 | It rolls to the next stop after each attack, back and forth. The lit stop is two moves ahead: where it will be for the page |
| 3 | Before each cycle the crease turns by a quarter, clockwise from above, and the press swings round with it on its half. Letters stay where they are, so they land somewhere new |

160 health a round. Waits between attacks: 1.5 s, 1.2 s, 0.9 s.

## 6. Not built yet

- **The words its letters come from** are drawn by chance from a list (`TypeCase.WORDS`). The director choosing it comes with the director's part.
- **What the director sees** beyond hits: who was carried by a page.
- **Driven** (FINALE §3): the `drive_*` part, with the roller as its charge.
- **Reloading in the middle of a fight** puts the press back, but letters that lay there stay as blocks.
- **Sounds** are borrowed.
