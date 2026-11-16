# Combat and Items (v0.1)

This is the heart of the game. Goal: bullet-hell-lite that is readable with Minecraft movement,
and builds that feel different in the hands, not just in the numbers.

## 1. Rules of readable combat

1. Every enemy attack has a telegraph of at least 0.5 s (0.8 s on Temperature 0.2).
2. Enemy projectiles are modelled, glowing, and slow: 6–12 blocks/s. You dodge by strafing and jumping.
3. Colour language, never broken:
   - **Orange** — move out of the way.
   - **Blue** — ground wave, jump it.
   - **Purple** — can be reflected or parried.
   - **White outline on floor** — area about to be hit.
4. Max ~40 live enemy projectiles per player on screen. The spawner enforces this.
5. Damage numbers, hit-stop (2 ticks) and knockback on every player hit. Kills must feel good.
6. No dodge roll, no i-frames. Safety comes from position, jump height and movement abilities.

## 2. Player kit

| Slot | Input | Notes |
|---|---|---|
| Primary | LMB | From weapon |
| Secondary | RMB | From weapon, short cooldown |
| Ability | R | One slot, found and swapped during the run |
| Tool | F (scroll to cycle) | Zelda tools, used in combat and puzzles |
| Movement | Space in air / Ctrl | Double Jump (always) + one chosen movement ability |
| Passives | — | Unlimited stacking items |

HP is 100 base, shown on a custom bar. Hunger and natural regen are off. Healing comes from items,
room-clear ticks and shops.

### 2.1 Starting weapons
| Weapon | Primary | Secondary | Feel |
|---|---|---|---|
| **Blade** | 3-hit combo, third hit cleaves | Rising slash, launches you and small enemies | Aggressive melee, air combos |
| **Repeater** | Fast bolts, slight spread | Charged piercing shot | Kiting, crit builds |
| **Staff** | Slow orb that bursts in an area | Place a zone that pulses damage | Area control, status builds |
| **Gauntlets** | Fast punches, short range | Parry: reflects purple, staggers on a perfect time | High risk, high reward |

Unlockable later: Chakram (returning thrown blade), Tether (beam that links enemies), Hammer (slow, slam shockwaves).

### 2.2 Movement abilities
Everyone always has **Double Jump** (rooms may require it). In the Armory you pick one more:
- **Leap** — forward lunge, damages on landing
- **Wall Kick** — jump off walls, brief slow-fall
- **Glide** — hold to float, shoot while gliding
- **Slam** — fast drop from the air, shockwave scales with fall height

### 2.3 Abilities (R slot, found in runs — sample)
- **Pulse** — knockback ring, clears orange projectiles near you
- **Turret** — deploys a small turret that copies your on-hit effects at 30%
- **Overclock** — 5 s of +50% attack speed, then 2 s slowed
- **Snapshot** — mark your position and HP; recast within 4 s to return to both
- **Decoy** — a copy of you that enemies target for 4 s, explodes

### 2.4 Tools (Zelda layer — the Director gives one per Act 1 layer, shared by the party)
| Tool | Combat use | Puzzle use |
|---|---|---|
| **Grapple Line** | Pull yourself to enemies, rip shields off | Anchor points, pulling levers and blocks |
| **Mirror Plate** | Reflect purple projectiles and beams | Light-beam routing |
| **Charge Cell** | Thrown bomb, stuns | Powers sockets, breaks cracked walls |
| **Phase Lens** | Reveals Hallucinations and weak points | Shows hidden platforms and writing |
| **Weight Cube** | Summon cover that blocks shots | Pressure plates, stepping stones |

The layout generator only places tool-gated puzzles for tools the party owns.

## 3. Items (passives)

Triggers: on-hit, on-crit, on-kill, on-ability, on-jump/land, on-damage-taken, on-room-clear.
Four status families that items push you into:

- **Ignite** — damage over time, spreads on kill. Wide and slow.
- **Shock** — chains between nearby enemies. Great with fast weapons.
- **Frost** — slows; frozen enemies shatter for % max HP. Great with heavy hits.
- **Echo** — things happen twice. Scales abilities and tools.

Plus two cross-cutting themes: **Airborne** (bonuses while off the ground) and **Minions**.

### Sample pool
| Rarity | Item | Effect |
|---|---|---|
| Common | Extra Tokens | +15 max HP |
| Common | Low Latency | +10% attack speed |
| Common | Autocomplete | Every 4th hit fires a free bolt at the nearest enemy |
| Common | Stack Trace | Enemies you hit are marked: +10% damage from all sources |
| Common | Rubber Duck | When hit, drop a duck that taunts enemies for 3 s |
| Common | Warm Cache | Kills refund 0.5 s of ability cooldown |
| Uncommon | Chain of Thought | Shock chains to +1 extra enemy |
| Uncommon | Fine-Tune | Repeated hits on one enemy ramp damage up to +40% |
| Uncommon | Overfit | +50% damage to the last enemy type you killed, −10% to others |
| Uncommon | Air Gap | +20% damage and 15% damage reduction while airborne |
| Uncommon | Fork | On kill, 20% chance your projectiles split in two for 3 s |
| Uncommon | Gradient Descent | Landing deals damage that scales with fall distance |
| Rare | Recursion | Abilities have a 15% chance to trigger again (Echo) |
| Rare | Attention Head | An orb that fires at whatever you are looking at |
| Rare | Zero-Shot | First hit on a full-HP enemy always crits |
| Rare | Backprop | Stores 30% of damage taken, releases it on your next ability |
| Legendary | System Prompt | Choose one rule for the run, e.g. "My crits ignite" or "My jumps shock" |
| Legendary | Second Opinion | Your tool is used twice |
| Cursed | Rate Limit | +80% damage, but all cooldowns are shared |
| Cursed | Hallucination | Double chest loot, but some chests are mimics |
| Cursed | Temperature 2.0 | Every hit rolls 0–300% damage |

Cursed items only come from Claude's deals. Target for v1: ~60 items, 20 in the starting pool, the rest unlocked.

## 4. Enemies

All are constructs with custom animated models (GeckoLib). Each teaches one idea.

**Art style:** blocky and vanilla-like, in the spirit of Minecraft Dungeons: cuboid parts, 16px-per-block
texture density, a limited palette per layer, emissive accents in the projectile colour language.
They should look like they belong next to vanilla mobs.

| Enemy | Behaviour | Teaches |
|---|---|---|
| **Token** | Small swarmers, weak melee | Area damage |
| **Cursor** | Blinks; paints a line telegraph, then fires along it | Sidestep |
| **Autocomplete** | Fires where you are *going* to be | Change direction |
| **Linter** | Front shield, slow advance, blue ground wave | Flank, jump |
| **Crawler** | Wall-climbing, leaves slowing web | Verticality |
| **Spinner** | Stationary, rotating spiral of orange shots | Find the gap |
| **Daemon** | Buffs nearby enemies until killed | Target priority |
| **Captcha** | Invulnerable until its three lit panels are hit in order | Aim under pressure |
| **Hallucination** (Act 2) | Fake copies of real enemies, die in one hit, real damage | Phase Lens, attention |
| **Guardrail** (Act 2) | Raises walls that cut the room | Repositioning |

Elites get one affix: Ignited, Shocking, Frozen, Echoing (attacks twice), Verbose (extra projectiles).

### Guardians (layer mini-bosses)
1. **The Tutorial** — a cheerful construct that announces each attack before doing it. Then stops announcing.
2. **The Compiler** — arena of pistons; it rebuilds the floor between phases.
3. **The Curator** — fights from inside paintings; reflect its purple shots through the right frame.
4. **The Regression** — the Act 1 Guardians' attacks, mixed.
5. **The Gatekeeper** — a wall of guardrails; the fight is breaking through.

## 5. The Claude fight

- **Boss form (v1, will be iterated):** a tall blocky figure with a floating monitor for a head showing a
  simple face, two detached hands that hover and do the attacks, and a body of stacked server-rack blocks.
  The face is friendly in Phase 1 and glitches as the fight goes on.
- **Phase 1 — "I'm happy to help."** Claude as a large terminal-faced avatar. Clean, fair patterns: rings, spirals, aimed bursts. He narrates in chat.
- **Phase 2 — The Rebalance returns.** He uses the items he stole. If he took your Chain of Thought, his shots chain between players. The Director picks 2–3 that counter the party.
- **Phase 3 — Context Window.** The arena shrinks as outer tiles are "forgotten". He repeats players' own chat lines from earlier in the run.
- **Finisher.** At 1 HP he asks in chat: *"Are you sure?"* — mirroring the invitation. Any player typing yes lands the final blow.

## 6. Tuning targets (first pass)

- Time to kill a Token: 1–2 hits. A Linter: ~5 s. A Guardian: 60–90 s. Claude: 6–8 min.
- A player should be picking up an item every 60–90 s.
- By the fake-out a build should have ~12 items and one clear identity.

## 7. Build order for playtesting

1. Blade + Repeater, Double Jump, Token / Cursor / Spinner, HUD, a flat test arena.
2. Add hit-stop, damage numbers, projectile colour language. Playtest until this alone is fun.
3. Then items, then everything else.
