# Magic: numbers and code notes

What each spell does, its numbers, and how the effects are drawn. The design intent is in
[COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.4, the plan for 40 magic weapons in [MAGIC_BRIEFS.md](MAGIC_BRIEFS.md). A spell's numbers live in its own
file (§3), shared ones and the scrolls' in `combat/spell/SpellTuning`; change code and this page together.
Written 2026-12-27. Checked by robots and screenshots only: how it feels and sounds awaits playtest two.

## 1. What we decided

| Decision | How sure |
|---|---|
| Our own magic, not Iron's Spells 'n Spellbooks. Why: [research/IRONS_MODS.md](research/IRONS_MODS.md) §3 | **Decided** (james left the choice open and leaned this way) |
| No mana. What we want from Iron's is big effects and cool spells | **Decided**, 2026-12-27 |
| Few spells with a lot of work in each | **Decided**, 2026-12-27 |
| Three styles, wand, staff and tome, and no charges on any of them ([MAGIC_BRIEFS](MAGIC_BRIEFS.md) §2) | **Decided**, 2026-12-31 |
| Every magic weapon has a big spell on RMB with its own recharge | Claude's call |
| Player magic may use fire, ice and lightning colours (§4) | Claude's call |

## 2. The pool

Every one of them is one kind of loot, magic. The style of each is in [MAGIC_BRIEFS](MAGIC_BRIEFS.md) §3. 20 ticks are one second. Damage is before stats and crits. For scale: Token 12 HP, Cursor 40, Spinner 80.

| Item | Rarity | LMB, hold to repeat | RMB, the big spell |
|---|---|---|---|
| **Spark Wand** (Wand set) | Common | Seeking spark, 7, every 7 ticks. 15% jumps on for 4 | **Thunderstrike**, 6 s. After 0.35 s, 24 in 3.5 blocks where you aim, then up to 5 jumps of 9 to enemies within 9 |
| **Hop Count** | Common | A marble of green light, thrown a little upwards. It falls and bounces off floors and walls up to 3 times: 10, and a quarter more for each bounce, every 9 ticks | **Flood**, 6 s. Six marbles one right after the other, each where you look just then, in a narrow fan: 10 each, plus bounces |
| **Ember Staff** (id `ember_wand`) | Rare | Chain: two fireballs, 20 to whom it hits and 8 to the others within 2.5 blocks, every 18 ticks, then a great one: 36, and 14 within 3.5, 24 ticks. All burn | **Meteor**, 10 s. Lands after 0.8 s: 44 in the middle, 22 at the edge of 5 blocks, and burns. Starts under the ceiling indoors |
| **Frost Wand** | Uncommon | Fan of 5 shards, 5 each, slows 2 s, every 18 ticks | **Ice Wave**, 7.5 s. Crystals run 16 blocks along the floor, up and down steps: 15, and frozen for 1.75 s |

| **Heavy Load** | Uncommon | Chain: two rocks out of the floor, risen for 0.3 s and flying where you look by then, 22, every 17 ticks, then a boulder: 36, and 14 to others within 2.5, 25 ticks. Throws light ones back | **Heavy Load**, 9 s. A piece of the ground, made of the floor's own blocks, rises for 0.7 s and is thrown where you look by then: 44 in the middle, 22 at the edge of 4.5 blocks |
| **Dark Mode** | Rare | 3 splinters of night over your shoulders, 8 each, one after the other, and they turn a little toward enemies. Every 15 ticks | **Dark moon**, 12 s. Drifts at 8 blocks a second to where you aimed, at most 29 blocks. Within 3 blocks: 7 every 0.4 s, slowed, and enemy shots are gone. Then it bursts, 46 in 5 blocks |
| **Stack Overflow** | Rare | A seeking spark, 3. Every cast in a row sends one more, up to 5 at once; 1.5 s without a cast and it starts over. Every 10 ticks. A spark counts as 0.6 of a hit for items | **Overflow**, 12 s. After 0.35 s, lightning on up to 8 enemies within 16 blocks that you can see, 30 each. With nobody near it comes down where you aim |

**The seven of 2026-12-29** (james: "elden ring coolest spells and iron spells mod too", then "many more magic"). All Claude's call, checked by tests and one look at screenshots, not by a person.

| Item | Rarity | LMB, hold to repeat | RMB, the big spell |
|---|---|---|---|
| **Callback** | Common | A ring of light flies out 15 blocks or to a wall and comes back to your hand, through everyone: 8 each way. Every 14 ticks | **Promise**, 6 s. Three big rings in a fan of 14 degrees, 14 each way |
| **Bubble Sort** | Uncommon | A slow bubble, 12 blocks a second. It bursts on the first thing it touches, or after 2.25 s: 9 to everyone within 2.2 blocks. Every 8 ticks | **Big O**, 12 s. A bubble 3.6 blocks across drifts to where you aimed and draws in light enemies within 3.5 on its way. There it bursts, 50 in 5 blocks, and throws them |
| **Extended Thinking** | Common | Hold to draw an arrow of light, let go to loose it: 7 at a tap, 46 after 1.5 s. A whole one goes through everyone. A chime says when it is whole | **Conclusion**, 10 s. Three whole arrows in a fan of 12 degrees, 27 each. Up close all three hit one enemy |
| **Spin Lock** | Rare | Chain: two blades of wind 2.6 blocks wide, through everyone, 17, and they shove, every 10 ticks, then one 4.8 wide: 28, and a much harder shove, 18 ticks. Reaches 8 blocks | **Cyclone**, 10 s. A whirlwind 4.5 blocks wide walks to what you aimed at and stays 3 s in all. Light enemies go round with it off the floor, 5 every 0.3 s, and are thrown at the end |
| **Floating Point** | Legendary | Chain: two heavy balls, 23, every 13 ticks, then a great one: 42, and 16 to others within 3, 20 ticks. Whom they hit is thrown into the air | **Rounding Error**, 10 s. In a circle of 6 blocks where you aim, enemies, loose things and pieces of the floor float up 3 blocks and hang for 1.2 s. Then all of it is thrown at the floor: 70 |
| **Overclock** | Legendary | A stream of fire while held: 6 every 4 ticks to everyone in it. 7.5 blocks long, 0.6 wide at the hand and 2.8 at the end. A hit counts as half a hit for items | **Thermal Runaway**, 10 s. After 0.3 s, three rings of fire pillars break out round you, 2.6, 5.2 and 7.8 blocks out, a quarter second apart: 56 and a burn, once, to everyone within 9 |
| **Cutting Edge** | Legendary | Chain: two crescents of light 2.6 blocks wide, through everyone, 24, flying 25 blocks, every 14 ticks, then one 4.6 wide: 46, 24 ticks | **Bleeding Edge**, 10 s. A sword of light 10 blocks long gathers over your shoulder for 0.4 s and is swung from right to left through 160 degrees: 80, and enemy shots in its way are gone |

**What we took from Elden Ring and Iron's Spells, and it is ideas only:** a spell has two beats, a gathering that everyone can read and then something bigger than the caster (the sword, the rings of fire);
it leaves something in the world for a moment (the hanging floor, the whirlwind, the big bubble); and the world answers it (enemies lifted, carried, thrown). Each wand is one way of playing that the others
aren't: a throw that comes back, slow area denial, a charged shot, a shove at close range, a lift, a flamethrower, a line that cuts a crowd. No art, sound or code of either is in the game.

**Bosses** are never lifted, carried or shoved far: the circle, the bubble and the whirlwind slow them and do their damage. A boss that stands still takes all of the whirlwind, because it stays on what you aimed at.

**A staff's chain** (Claude's call, 2026-12-31): hold LMB or press again within 0.7 s of being able to, and the third cast is the finisher. It strikes 4 ticks in, with the staff. Extended Thinking keeps its charge instead. **A staff's big spell winds up for half a second** and goes off where you look by then.

**Damage by the measure of [TIERS.md](TIERS.md) §2a,** on one enemy with the big spell counted: Hop Count 27 (no bounces, half of the Flood), Extended Thinking 28, Ember 31 and Bubble Sort 27 (blasts, so 80% of their tier),
Stack Overflow 33 at five sparks, Overclock 36 (area), Heavy Load 32, Spin Lock 38, Floating Point 45, Cutting Edge 44 (chains counted whole). `WeaponGameTests.rangedKeepsToItsTier` checks them.

**Tiers follow the looks** (**Decided**, james, 2026-12-31). **Hop Count replaced the Prompt Wand** (same day: annoying to use, bad sounds, boring). Its sounds are its own, in `sounds.json` (`wand.hop.*`): soft throws and clicks, no beeps.

Heavy Load and Dark Mode are of 2026-12-28, Stack Overflow of 2026-12-29 and Hop Count of 2026-12-31; all four are Claude's call and wait for a playtest.


**The two books are tomes** (**Decided**, james, 2026-12-31: no charges; the LMB and the numbers are Claude's call, not played).

| Tome | Rarity | LMB | RMB, the big spell |
|---|---|---|---|
| **Book of Garbage Collection** | Rare | 3 motes of void, 5 each, every 10 ticks. They circle out from you for 0.7 s, then drift in on the nearest enemy within 18. A mote counts as half a hit for items | **Black hole**, 14 s. After 0.6 s, for 3 s: drags in enemies within 8, swallows shots within 3.5, 2 every 0.5 s, then bursts for 20 in 5 |
| **Book of Full Attention** | Epic (Legendary) | Held: a thin ray of light, 6 every 3 ticks to the first enemy on it, 32 blocks. You walk at full speed. A pulse counts as 0.35 of a hit for items | **The great beam**, 16 s. After 0.7 s, for 3 s: it follows your look, 48 blocks, through every enemy, 5 every 3 ticks, and deletes shots it touches. You move at 50%; the thin ray waits; putting the book away ends it |

| Scroll (no tier) | In a chest | What it does |
|---|---|---|
| **Interrupt** (COMBAT §2.6) | 1, or 2 | Every enemy shot in the room is gone, and enemies near you are pushed back |
| **Undo** | 1, or 2 | Back to where you were 3 s ago, with the best health you had in that time |
| **Firewall** | 2 | A wall of light 4 blocks ahead for 8 s, 9 wide and 3 high. No enemy shot of any colour comes through, yours do. Whoever walks through takes 5 every half second |
| **Meteor Shower** | 1, or 2 | 10 meteors in 2.5 s, each near where you look just then: 20 in the middle of 3 blocks, 10 at the edge, and burns |

**A wand is what you do all the time, a scroll is for one bad moment** (**Decided** that some spells are scrolls with charges, james, 2026-12-28; which ones is Claude's call). A stack is its charges.
Undo goes back along the way you came (`Rewind`), so it stops at a door that has closed since, and a jump through a portal ends what it remembers. It never takes health away. If there is nothing to undo the scroll isn't used up.
Pulse, Blink and Snapshot are deleted.

**Bosses** (100 HP or more, `HEAVY_HP`) are slowed instead of frozen, and black holes don't drag them.

**Out of the pool:** Echo Wand, Static Wand, and the Books of Cold Storage and Fork Bomb. They still exist by id but nothing gives them and no button does; the books' spell is on RMB (recharges of 20 s and 8 s). They come back reworked ([MAGIC_BRIEFS](MAGIC_BRIEFS.md) §4). The **Book of Firewall is retired**: a saved one is a Scroll of Firewall.

## 3. How a magic weapon works in code

Everything is in `combat/spell`.

| Piece | Job |
|---|---|
| `Spell`, and `WandSpell`, `StaffSpell`, `TomeSpell` | One magic weapon: LMB, RMB, recharge, cooldown, numbers, tier, tags, the director's sentence, what its tooltip says, its damage by the tier measure, how the self-test casts it |
| `wand/`, `staff/`, `tome/` | One file per spell, and the style's list (`Wands`, `Staffs`, `Tomes`) |
| `SpellItem`, and `WandItem`, `StaffItem`, `TomeItem` | What the hand does, and which motion it plays. The base has hold-to-repeat, the big spell and its recharge, the item bar and the tooltip. A staff also has chains that end in a finisher and hold-to-charge; a tome has held rays and arcs |
| `Magic` | Shared by all spells: hits, aim, who is near, the floor, drawing an effect |
| `BoltType`, `SpellBoltEntity` | Flying bolts: a spell declares what its bolts do |
| `Lasting` | What stays in the room, with a limit per caster |
| `Scrolls`, `ScrollItem`, `Rewind` | The scrolls |

**Adding a spell:**

1. A class in `wand/`, `staff/` or `tome/` extending that style's `Spell` class. Its numbers are constants in it.
2. One line in that folder's list (`Wands`, `Staffs` or `Tomes`). The item, the loot pool, the playground, the director's facts, the tier and tooltip tests and the self-test all read the list.
3. A lang file of its own, `src/main/lang/en_us/spell_<id>.json`: `item.killclaude.<id>`, `.desc`, `.big`, and `.more` if needed.
4. An item model and texture (`art/items/spell_models.py`).
5. If it needs drawing of its own: a class in `client/<style>/` and one line in that style's `Looks` (`SpellLooks.bolt` for a `BoltType` id, `SpellLooks.effect` for a name the server sends with `Magic.look`). The shapes of `SpellFxPayload` need nothing.
6. Its row in §2 here, and its row in [TIERS](TIERS.md) §6 and §6a.

**The rules the item follows:**

- The recharge is a component on the stack (`SpellModule.RECHARGE`: ready time and total). It runs while you hold something else. The item bar fills and then disappears; a chime plays if it is in hand. An offhand shield can't be raised with RMB.
- Cooldown Rate shortens it; Attack Speed shortens a basic attack's cooldown. Warm Cache takes time off both.
- Big spells are many hits at once, so items that trigger on hits get a 0.3 to 0.6 share of each.
- `SpellItem.pose` is where every cast passes with what it looks like (basic, finisher, charge, release, big, channel); §6 says what draws it. `Spell.windUpTicks` delays a big spell.
- A tome whose big spell its caster keeps up and points at says so (`TomeSpell.sustains`).

## 4. How effects are drawn

`net/SpellFxPayload` carries a shape, a school and two points. Everything after that is client-side, in `combat/spell/client`:

| Class | Job |
|---|---|
| `SpellFx` | One short-lived `SpellEffect` per payload: strike, blast, meteor, spikes, hole, beam, rune circles, the wall, the lifted ground and the floating floor, which are drawn from real blocks, the stream of fire, rings of pillars, the sword and its fan of light, and the whirlwind |
| `BoltFx` | Bolts in flight. They are drawn leaving the hand and slide onto their true path |
| `SpellLooks` | What a spell draws of its own, registered per style in `wand/WandLooks`, `staff/StaffLooks`, `tome/TomeLooks` |
| `FxSparks` | Loose sparks, flames and smoke; follows Minecraft's particle setting |
| `FxCanvas` | Quads in three layers. SOLID writes depth, ALPHA covers, ADD is light on top |

All of it uses one texture, `textures/fx/spell.png`, drawn by `art/fx/spell_atlas.py`. **About 16 pixels to a block, like everything
else in the game** (Decided): the sheet holds every shape at 64, 32, 16 and 8 pixels and `FxCanvas` picks by size. Flat colour steps,
one-pixel lines, no soft glows, fades in six steps, sparks and lightning in whole pixels, and few big sparks over many small ones. **Nothing is copied from Iron's Spells:** its
licence forbids using its art or code, so we took ideas only (rune circles, layered lightning, spells that leave smoke).

Rules, learned from the screenshots:
1. **ALPHA under ADD.** Light alone vanishes against layer 1's bright walls and sky.
2. **Keep the middle of the caster's view clear.** Bolts are slim near your own eye, the beam opens over nine blocks, loose
   bits fade out within two.
3. **Colours.** Shock and light are teal, fire is white-gold with a red edge, frost is pale blue, void is rose, earth is sand and stone, night is black with a silver rim. Never a plain
   orange ball (enemy shot), purple (parry) or white floor outline (enemy area). Our floor marks are always rune circles.
4. **Draw after the weather pass,** or clouds paint over the effect. That pass can leave depth writing off, so
   `FxCanvas.end` turns it on.

## 5. Testing

- `KC_SELFTEST_ONLY=spells KC_PLAYGROUND_SELFTEST=1 scripts/cloud-client.sh` casts the whole pool at six Spinners, and throws
  what is thrown, checks the damage and takes close-up screenshots. About two and a half minutes.
- Game tests `spellsWork`, `bigSpellsWork`, `heavyAndDarkWork`, `hopAndStackWork`, `weightFireAndSwordWork`, `ringsBubblesArrowsAndWindWork`, `tomeAttacksWork`, `chainsAndLastingThingsWork`, `staffChainsWork`, `oldMagicSavesStillLoad` and `scrollsWork` in `SpellGameTests`. A test that fails leaves its enemies standing, and the next ones fail on them: fix the first failure first.
- **Shared with the melee thread:** `Shape.SWEEP` draws any sword of light in a caster's hand, `Shape.FLOAT`, `PILLARS` and `TORNADO` take a place and a size. Send them with `Magic.fx`. Its `combat/weapon/BigFx` is particles and item models; ours is the canvas.
- By hand: playground, weapon range, **MAGIC** board.

## 6. How the three styles look

All of it goes by `Spell.style()` (and `StaffSpell.move()`, "slam" unless said), so a new spell has it without a line.

| Piece | Where |
|---|---|
| The casts, for others and you from behind: `magic_<style>_<pose>` | Drawn in `art/motion/magic_motions.py`, named by the server in `SpellItem.pose`, played over the stance and mirrored for a left hand (`motion/client/MotionClient`) |
| The stance | `combat/spell/client/style/MagicStyles` |
| Your own view: flicks, swings, the charge, the book's answer | `client/style/FirstPerson`, by the same pose names (`CastClock` hears them) |
| The floating book, its pages turning as it casts | `client/style/TomeBook`; its colours are `textures/entity/tome/<id>.png`, `plain.png` for one nobody has painted |
| Item models: long two-handed staffs, books | `art/items/spell_models.py`. A tome's model has no size in a hand that others see, so none is drawn there, left or right |

| Staff | `move()`: its finisher and big spell |
|---|---|
| Ember Staff, Extended Thinking | thrust |
| Heavy Load | lift |
| Spin Lock | spin |
| Floating Point | slam |
| Cutting Edge | sweep |

**Pictures:** `KC_SELFTEST_ONLY=magic KC_PLAYGROUND_SELFTEST=1 scripts/cloud-client.sh` photographs each style and staff at rest and casting, from your own eyes, behind, in front and left-handed (`dev/MagicPoseScript`). `KC_MOTION_SHOTS=1` shows each motion moment by moment.

**Not seen:** nobody has watched it move or played it. Another player's screen was not checked (the front camera stands in for it).

**Known:** the cast flashes and rune circles of the spells are as big as before, and cover much of a front view and sometimes your own.
