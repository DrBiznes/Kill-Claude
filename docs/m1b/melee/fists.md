# Fists

Worn on both hands: the second fist is drawn as long as the other hand is empty (`MeleeWeapon.pair`). Short reach, quick jabs; what a tier
gets is how much comes out of the punch. All numbers are Claude's call, awaiting playtest; none has been tried by a person.

| Weapon | What it does | Against its neighbours |
|---|---|---|
| **Knuckle Sandwich** (Common) | Cloth wraps. Jab, jab, straight: 12, 12, 16 (40 a second). RMB: an uppercut for 48 in front; light ones fly and hang a moment. 5 s | Plain: white blocks only, one thing in front of you |
| **Two Factor** (Uncommon) | Every blow lands twice (60% at once, 40% a moment later, with a tick over the head). Jab, jab, both: 12, 12, 22 (46 a second). RMB: two small phantom hands clap and a wave runs 7 blocks ahead, 40, holding them, and comes a second time. 8 s | One trick, one colour, reaches farther than the Sandwich |
| **High Voltage** (Rare) | SHOCK on every blow; the third arcs to 3 others for 14. Jab, jab, heavy: 16, 16, 22 (54 a second). RMB: a slam, 70 within 5 blocks, thunder from above, lightning that leaps to up to 8 more for 36. 11 s | An element that builds feed on, and it reaches a whole pack |
| **God Object** (Legendary) | A phantom hand throws each punch again (30% of it, and to whoever stands within 2.5 blocks); the third is two hands that clap. 22, 22, 33 (64 a second). RMB: two hands as tall as a house rise 13 blocks ahead, drag everyone within 13 blocks together, clap for 70, lift, and come down as fists for 110 within 8. 18 s. Earned by 10 defeated at once | The arena is its: hands of flat blocks as tall as the room |

**Good and bad at.** All four are bad at anything out of arm's reach until their skill is up. God Object's hands take two seconds to land:
whatever shoots has that long, and it keeps its recharge if the fists are put away in between (the hands are gone with them).

**For the director:** the Sandwich and Two Factor like single enemies and doorways, High Voltage packs that stand near each other, God Object
big crowds in open rooms.

**The hands** are `Fx.hand` (`kit/client/PhantomHand`): a forearm with a bracer, a palm with an eye, jointed fingers. Any weapon may use it.
