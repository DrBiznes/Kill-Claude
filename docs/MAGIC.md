# Magic: numbers and code notes

What each spell does, its numbers, and how the effects are drawn. The design intent is in
[COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.4. Numbers live in `combat/spell/SpellTuning`; change both together.
Written 2026-12-27. Checked by robots and screenshots only: how it feels and sounds awaits playtest two.

## 1. What we decided

| Decision | How sure |
|---|---|
| Our own magic, not Iron's Spells 'n Spellbooks. Why: [research/IRONS_MODS.md](research/IRONS_MODS.md) §3 | **Decided** (james left the choice open and leaned this way) |
| No mana. What we want from Iron's is big effects and cool spells | **Decided**, 2026-12-27 |
| Few spells with a lot of work in each | **Decided**, 2026-12-27 |
| Every wand has a big spell on RMB with its own recharge | Claude's call |
| Player magic may use fire, ice and lightning colours (§4) | Claude's call |

## 2. The pool

20 ticks are one second. Damage is before stats and crits. For scale: Token 12 HP, Cursor 40, Spinner 80.

| Item | Rarity | LMB, hold to repeat | RMB, the big spell |
|---|---|---|---|
| **Spark Wand** (Wand set) | Common | Seeking spark, 7, every 7 ticks. 15% jumps on for 4 | **Thunderstrike**, 6 s. After 0.35 s, 24 in 3.5 blocks where you aim, then up to 5 jumps of 9 to enemies within 9 |
| **Prompt Wand** | Common | A fast bolt straight where you look, 8, every 7 ticks. It doesn't seek | **Completion**, 6 s. After 0.2 s a lance along your look, 28 blocks or to the first wall: 30 to everyone on it |
| **Ember Wand** | Uncommon | Fireball, 17 to whom it hits, 7 to the others within 2.5 blocks, and burn, every 16 ticks | **Meteor**, 10 s. Lands after 0.8 s: 38 in the middle, 19 at the edge of 5 blocks, and burns. Starts under the ceiling indoors |
| **Frost Wand** | Uncommon | Fan of 5 shards, 5 each, slows 2 s, every 18 ticks | **Ice Wave**, 7.5 s. Crystals run 16 blocks along the floor, up and down steps: 15, and frozen for 1.75 s |

| **Heavy Load** | Uncommon | A rock breaks out of the floor beside you, rises for 0.3 s and flies where you look by then, 19, every 14 ticks. Throws light ones back | **Heavy Load**, 9 s. A piece of the ground, made of the floor's own blocks, rises for 0.7 s and is thrown where you look by then: 44 in the middle, 22 at the edge of 4.5 blocks |
| **Dark Mode** | Rare | 3 splinters of night over your shoulders, 8 each, one after the other, and they turn a little toward enemies. Every 15 ticks | **Dark moon**, 12 s. Drifts at 8 blocks a second to where you aimed, at most 29 blocks. Within 3 blocks: 7 every 0.4 s, slowed, and enemy shots are gone. Then it bursts, 46 in 5 blocks |
| **Stack Overflow** | Legendary | A seeking spark, 3.5. Every cast in a row sends one more, up to 5 at once; 1.5 s without a cast and it starts over. Every 10 ticks. A spark counts as 0.6 of a hit for items | **Overflow**, 12 s. After 0.35 s, lightning on up to 8 enemies within 16 blocks that you can see, 36 each. With nobody near it comes down where you aim |

**The seven of 2026-12-29** (james: "elden ring coolest spells and iron spells mod too", then "many more magic"). All Claude's call, checked by tests and one look at screenshots, not by a person.

| Item | Rarity | LMB, hold to repeat | RMB, the big spell |
|---|---|---|---|
| **Callback** | Common | A ring of light flies out 15 blocks or to a wall and comes back to your hand, through everyone: 8 each way. Every 14 ticks | **Promise**, 6 s. Three big rings in a fan of 14 degrees, 14 each way |
| **Bubble Sort** | Uncommon | A slow bubble, 12 blocks a second. It bursts on the first thing it touches, or after 2.25 s: 9 to everyone within 2.2 blocks. Every 8 ticks | **Big O**, 12 s. A bubble 3.6 blocks across drifts to where you aimed and draws in light enemies within 3.5 on its way. There it bursts, 50 in 5 blocks, and throws them |
| **Extended Thinking** | Uncommon | Hold to draw an arrow of light, let go to loose it: 8 at a tap, 54 after 1.5 s. A whole one goes through everyone. A chime says when it is whole | **Conclusion**, 10 s. Three whole arrows in a fan of 12 degrees, 30 each. Up close all three hit one enemy |
| **Spin Lock** | Rare | A blade of wind 2.6 blocks wide, through everyone, 13, and it shoves. Reaches 8 blocks. Every 8 ticks | **Cyclone**, 10 s. A whirlwind 4.5 blocks wide walks to what you aimed at and stays 3 s in all. Light enemies go round with it off the floor, 5 every 0.3 s, and are thrown at the end |
| **Floating Point** | Rare | A heavy ball, 16. Whom it hits is thrown into the air. Every 10 ticks | **Rounding Error**, 10 s. In a circle of 6 blocks where you aim, enemies, loose things and pieces of the floor float up 3 blocks and hang for 1.2 s. Then all of it is thrown at the floor: 60 |
| **Overclock** | Rare | A stream of fire while held: 5 every 4 ticks to everyone in it. 7.5 blocks long, 0.6 wide at the hand and 2.8 at the end. A hit counts as half a hit for items | **Thermal Runaway**, 10 s. After 0.3 s, three rings of fire pillars break out round you, 2.6, 5.2 and 7.8 blocks out, a quarter second apart: 44 and a burn, once, to everyone within 9 |
| **Cutting Edge** | Legendary | A crescent of light 2.6 blocks wide, through everyone, 22. Flies 25 blocks. Every 12 ticks | **Bleeding Edge**, 10 s. A sword of light 10 blocks long gathers over your shoulder for 0.4 s and is swung from right to left through 160 degrees: 80, and enemy shots in its way are gone |

**What we took from Elden Ring and Iron's Spells, and it is ideas only:** a spell has two beats, a gathering that everyone can read and then something bigger than the caster (the sword, the rings of fire);
it leaves something in the world for a moment (the hanging floor, the whirlwind, the big bubble); and the world answers it (enemies lifted, carried, thrown). Each wand is one way of playing that the others
aren't: a throw that comes back, slow area denial, a charged shot, a shove at close range, a lift, a flamethrower, a line that cuts a crowd. No art, sound or code of either is in the game.

**Bosses** are never lifted, carried or shoved far: the circle, the bubble and the whirlwind slow them and do their damage. A boss that stands still takes all of the whirlwind, because it stays on what you aimed at.

**Their damage by the measure of [TIERS.md](TIERS.md) §2a:** Callback 27.5 a second (both ways hit), Bubble Sort 26.7 and Overclock 29.4 (area, so 80% of their tier), Extended Thinking 33 (whole arrows, and one of the three of
Conclusion), Spin Lock 37.5, Floating Point 38, Cutting Edge 44.7. `WeaponGameTests.rangedKeepsToItsTier` checks them.

Heavy Load and Dark Mode are of 2026-12-28, Prompt Wand and Stack Overflow of 2026-12-29; all four are Claude's call and wait for a playtest.

**Damage was raised on 2026-12-29** so that a wand does what its tier should ([TIERS.md](TIERS.md) §2a): on one enemy, the big spell counted, Spark 24 a second, Prompt 28, Ember 26, Frost 30, Heavy Load 32, Dark Mode 36, Stack Overflow 38 at five sparks.
**Why these two:** wands had no Common to find and no Legendary. The Prompt Wand is the plain one: no seeking, so it does a Common's full 28 and asks you to aim. Stack Overflow is the one to build a run round: ten small hits a second set off every item that goes by hits, and it rewards never letting go.

| Book | Rarity | Charges | What it does |
|---|---|---|---|
| **Book of Garbage Collection** | Rare | 2 | Black hole for 3 s: drags in enemies within 8, swallows shots within 3.5, 2 every 0.5 s, then bursts for 20 in 5 |
| **Book of Full Attention** | Epic (Legendary) | 1 | A beam for 3 s that follows your look, 48 blocks, through every enemy: 5 every 3 ticks. Deletes shots it touches. You move at 50%. Putting the book away ends it |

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

**Out of the pool:** Echo Wand, Static Wand, Books of Cold Storage, Fork Bomb and Firewall. They still
exist by id but nothing gives them and no button does. Bring one back only with the same work the others got.

## 3. How a wand works in code

- `SpellItems.WandItem` takes LMB and RMB through the shared action-item path. An offhand shield can't be raised with RMB
  while a wand with a big spell is held.
- The recharge is a component on the stack (`SpellModule.RECHARGE`: ready time and total). It runs while you hold something
  else. The item bar fills and then disappears; a chime plays if the wand is in hand.
- Cooldown Rate shortens it. Warm Cache takes time off it as well as off the wand's cooldown.
- Big spells are many hits at once, so items that trigger on hits get a 0.3 to 0.6 share of each.
- Books refill on room clear, as before.
- Item models, book models and scroll icons come from `art/items/spell_models.py`.

## 4. How effects are drawn

`net/SpellFxPayload` carries a shape, a school and two points. Everything after that is client-side, in `combat/spell/client`:

| Class | Job |
|---|---|
| `SpellFx` | One short-lived object per payload: strike, blast, meteor, spikes, hole, beam, rune circles, the wall, the lifted ground and the floating floor, which are drawn from real blocks, the stream of fire, rings of pillars, the sword and its fan of light, and the whirlwind |
| `BoltFx` | Bolts in flight. They are drawn leaving the hand and slide onto their true path |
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
- Game tests `spellsWork`, `bigSpellsWork`, `heavyAndDarkWork`, `promptAndStackWork`, `weightFireAndSwordWork`, `ringsBubblesArrowsAndWindWork` and `scrollsWork` in `SpellGameTests`. A test that fails leaves its enemies standing, and the next ones fail on them: fix the first failure first.
- **Shared with the melee thread:** `Shape.SWEEP` draws any sword of light in a caster's hand, `Shape.FLOAT`, `PILLARS` and `TORNADO` take a place and a size. Send them with `Spells.fx`. Its `combat/weapon/BigFx` is particles and item models; ours is the canvas.
- By hand: playground, weapon range, **MAGIC** board.
