# Magic: three styles and 40 weapons

The plan and one brief per spell. **The three styles, tomes without charges and 40 magic weapons are Decided** (james, 2026-12-31).
Everything below that is Claude's call. A spell that is built moves its numbers to [MAGIC.md](MAGIC.md) and its own file in `combat/spell` (MAGIC §3); this page keeps what it is for.

## 1. What all magic shares

- **LMB** is the basic attack, unlimited. **RMB** is the big spell, which recharges by itself, also while you hold something else. No mana, no charges, no new keys.
- One tier ladder and one damage measure ([TIERS.md](TIERS.md) §2a), big spell counted. A style changes how damage arrives, never how much.
- Scrolls stay as they are: the limited-use spells.
- Colour and drawing rules of [MAGIC.md](MAGIC.md) §4. Bosses are never lifted, carried or shoved far.
- **A tier follows how impressive it looks** (Decided): Legendaries are the biggest spectacles.
- **Every spell has one trick no other spell has.** A recolour of another spell is not done.

## 2. The styles

| Style | How you play it | LMB | RMB | Hands |
|---|---|---|---|---|
| **Wand** | Fast and mobile, full walking speed | Hold for rapid aimed bolts | The big spell at once | One-handed flicks |
| **Staff** | Heavy and committed | A chain of two or three casts ending in a finisher, or a charge held and let go | A slam or a sweep, with a wind-up you can see | Both hands |
| **Tome** | Set up, then move and dodge | Sends out what keeps working: seekers, marks, fields, held rays | Something that stays in the room | The book floats open beside you; the off hand directs it |

The off hand model never matters to a tome: a wool may be in it.

## 3. The 16 we have

| Style | Spells |
|---|---|
| Wand | Spark Wand (C), Hop Count (C), Callback (C), Frost Wand (U), Stack Overflow (R) |
| Staff | Extended Thinking (C), Heavy Load (U), Ember Wand (R), Spin Lock (R), Floating Point (L), Cutting Edge (L) |
| Tome | Bubble Sort (U), Dark Mode (R), Book of Garbage Collection (R), Overclock (L), Book of Full Attention (L) |

Ids never change, so saved runs keep working. A moved spell keeps its numbers. "Ember Wand" may be renamed to fit its style in the restyle step.

**The two old books get an LMB and lose their charges:**

| Tome | LMB | RMB (was the whole book) | Recharge |
|---|---|---|---|
| Book of Garbage Collection | Small motes that circle outward, then drift in on the nearest enemy | The black hole | 14 s |
| Book of Full Attention | A thin ray of light while held | The great beam | 16 s |

## 4. The 24 new

C, U, R, L are the tiers. After these there are 11 Common, 12 Uncommon, 11 Rare, 6 Legendary: 13 wands, 14 staffs, 13 tomes.

### Wands

| Name | Tier | LMB | RMB | The trick |
|---|---|---|---|---|
| Bit Flip | C | Bolts that alternate fire and ice | One of each together: a burst of steam | You time which one lands |
| Echo Wand (benched, reworked) | U | A bolt whose hit repeats half a second later | A ring pulse that goes off three times | Damage arrives twice |
| Breadcrumb | U | Darts that leave a mote where they hit | Every mote flies to where you aim | You lay it out, then call it in |
| Handshake | U | Two hits in a row on different enemies tie them: each feels part of the other's damage | Ties everyone in view and yanks them together | Links enemies |
| Cross Talk | R | Two bolts from your sides that cross where you aim; both hitting is worth more | A dozen converge on one point | Aiming the distance matters |
| Middleware | R | A plain dart | Hangs a ring in the air: your shots through it come out three ways | A place that improves your own fire, a friend's too |
| Ensemble | R | A bolt | Two copies of you made of light cast when you cast, for 8 s | Three casters |
| Epoch | L | Star bolts; every hit hangs a star in the sky | All the stars come down | Saved up by playing well |

### Staffs

| Name | Tier | LMB | RMB | The trick |
|---|---|---|---|---|
| Bootloader | C | Two jolts, then a pulse that throws back | A pillar of lightning round you | Space when you need it |
| Backburner | C | Two short sweeps of flame, then a lobbed coal | A line of fire along the floor that stays | Cut a room in two |
| Permafrost | C | Two sweeps of ice, then a slam | A ring of spikes round you that freezes | Stops a rush |
| Downstream | U | Sweeping waves of water that push | One great wave that carries enemies to the wall | Moves a whole crowd |
| Ground Fault | U | The finisher plants a rod (three at most) | Lightning runs between the rods | You draw the shape |
| Scaffold | U | The finisher raises a column under an enemy and throws it up | A circle of columns you can stand on | Gives you height |
| Heat Sink | U | Hits build heat; the finisher lets it out | Lets out everything at once, around you | A meter you choose when to spend |
| Merge Conflict | R | A half of light, a half of night, and the finisher claps them together | Two walls of light and night shut across the room | Hits hardest what stands between |

### Tomes

| Name | Tier | LMB | RMB | The trick |
|---|---|---|---|---|
| Book of Footnotes | C | Paper darts that circle you, then fly one by one | A storm of pages | Stored shots while you dodge |
| Book of Bookmarks | C | Lays a sigil on the floor that zaps (three at most) | Every sigil erupts | Turrets |
| Book of Moths | C | Small moths that seek and bite, and leave a bleed | A cloud of them that stays | Never needs aim |
| Book of Cold Storage (benched, reworked) | U | Frost motes that hang where you send them and chill | A snowstorm in one place | A field you keep |
| Book of Fork Bomb (benched, reworked) | U | A seed that splits once | One that splits, and splits again, to eight | Better with room to spread |
| Book of Static (was Static Wand) | R | A held arc that stays on an enemy and grows | A net of arcs between everyone near | Holding pays |
| Book of Background Tasks | R | A small familiar fires when you do | Two more for 10 s | Company that casts |
| Book of Alignment | L | Three sigils turn over the book and fire together | Draws enemies into a line and sends one ray through them all | Arranges the room |

Book of Firewall does not come back: the Scroll of Firewall does its job.

## 5. Build order

| Step | What | Who | Ends with |
|---|---|---|---|
| 1 | **Foundation:** one file per spell, the three style classes, tomes in place of books | One Sonnet 5.6 agent | All 16 work as before, both old books as tomes; tests pass |
| 2 | **Restyle:** body and first-person animations for each style, the floating book, staff chains, models | One agent | **james playtests the three styles** |
| 3 | **New spells** | Three agents, one a style, each in its own worktree | Tests and screenshots, reviewed |
| 4 | **Wrap up:** playground board with all 40, tier tests, docs, release 0.3.0 | One agent | Playtest |
