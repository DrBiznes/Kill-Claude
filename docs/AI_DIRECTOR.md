# AI Director (v0.3)

Principle: **code runs the game, the model makes it personal.** The model never controls anything
that must be fair or solvable, and every model output is a choice from a list the code validates.

**v0.2 (decided 2026-11-30):** there are two directors. The **Pacer** is a traditional, Left 4
Dead-style director in plain code. **Claude** is the model, and he directs by adjusting the Pacer.
Scope of both is Claude's (the co-director's) call.

## 1. Two directors, three tiers

| Tier | Name | Runs on | Does | Calls per run |
|---|---|---|---|---|
| 0 | **The Pacer** | Plain code | Enemy waves, ambushes, health, food, ammo, loot rolls, pacing | 0 |
| 1 | Voice | Small fast model (default Claude Haiku) | Chat replies, hint rephrasing, small favours | ≤ 80 |
| 2 | Director | Larger model (default Claude Sonnet) | Chooses wings, turns the Pacer's knobs, steals, deals, barks | ~8 |

**Model policy.** In-game direction uses Haiku and Sonnet only. Opus-class and higher models are
never a default and are not tuned for in the running game. All design-time work (rooms, puzzles,
encounters, item balance) is done by Opus and Fable agents during development.

## 2. The Pacer (traditional director)

Replaces the old "Tier 0 systems" budget filler. It is deterministic, seeded, server-side, and makes
no model calls. With no API key it runs the whole game.

**Intensity.** Each player has an intensity from 0 to 1.
- It rises with damage taken (scaled to max HP), low HP, enemy projectiles passing close, enemies in
  melee range, and downs.
- It decays over a few seconds out of danger.
- Party intensity is the highest player's, pulled toward the average.

**Pacing states.** Build-up → Peak → Relax, per room and across a wing.
- **Build-up:** threat ramps toward the target.
- **Peak:** hold for a short time, then stop adding.
- **Relax:** no new threat for a minimum time; this is when pickups appear.

**On an open layer** (ROOMS §2d) there are no rooms outside the wings, so:
- a **camp** counts as a room: its own threat budget, waves, Peak and Relax, and a room clear at the end;
- between camps, small roaming groups arrive on Build-up only, near players but in view, never behind them
  at melee range. The longer the party stays out, the more often;
- if the party splits up, intensity is tracked per group of players and the budget is shared between
  groups, so splitting never doubles the enemies.

**What it decides:**

| Thing | How |
|---|---|
| Enemy waves | Timing and mix inside the room's threat budget. The next wave waits while the party is at Peak, and comes sooner when they're coasting |
| Hall ambushes | Small spawns when the party returns to the central hall with a wool. Build-up only |
| Elites | Chance goes up when intensity has stayed low |
| Health and food | Need-based: weighted by party HP and hunger, with a pity timer |
| Ammo | From the rounds each gun user has, loaded and carried. 96 is well stocked and gets none; below that the chance per kill rises to 50% for 16 bullets, with a pity timer of 6 kills. It feeds the neediest gun user within 48 blocks of the kill, whoever made it. **Rescue:** under 6 rounds for 2 s brings 24 bullets to their feet without a kill, at most every 15 s, so a sealed room never needs bullets nobody has (2026-12-27) |
| Scrolls | Interrupt drops are likelier after a room where the projectile cap was hit |
| Chest contents | Rolls the loot; leans toward kinds the player lacks (a second weapon before a fifth) |
| Shop stock and Reroll Shrine rolls | Rolled here, so all loot comes from one place |

**Inputs.** The Patience clock sets the ceiling of the threat budget (RoR2: time makes it harder).
Temperature, party size and layer scale it. The Pacer shapes *inside* the budget and never exceeds it.

**Fairness floors.** Nothing can cross these, including Claude's knobs and the hijack profile:
- the projectile cap and telegraph minimums (COMBAT §1);
- the room's maximum threat budget;
- a minimum amount of healing per layer, and the pity timers;
- a minimum Relax length after every Peak.

**Knobs.** The only interface the model gets. Each is clamped to a range:

| Knob | Range |
|---|---|
| `intensity_target` | calm / normal / relentless |
| `relax_length` | short / normal / long |
| `enemy_bias` | weights per enemy family |
| `elite_bias` | −1 … +1 |
| `generosity` | −2 … +2 (health, food, ammo) |
| `ambush_rate` | 0 … 2 |

**Profiles** are named knob presets:

| Profile | When | Feel |
|---|---|---|
| `host` | Layers 1–3 | Fair, a little generous |
| `hijacked` | Layer 4 | Stingy, relentless, at the floors |
| `ally` | Boss phase 3 | Generous: the real Claude is helping |

Without a model, the profiles *are* the Director.

**Telemetry.** The Pacer logs time per room, wing and layer, the intensity curve and every drop.
That log is how we tune the Patience clock and the floors.

**Build order:**
- **v0** (with the first wings, M2): intensity, wave timing, need-based health and ammo, telemetry.
- **v1** (M3): chests, shops, the shrine, elites, hall ambushes, profiles.
- **Knobs for the model** (M4).

## 3. Voice (chat)

- Replies when addressed by name, when a player answers a question he asked, or on a game event
  that has no pre-written bark. Per-player and global cooldowns.
- Sees: persona prompt, current act, a 10-message chat window, a one-line game state, the player's memory note.
- **Favour budget.** Each layer the Voice gets a few points to spend through tools:

| Tool | Cost | Effect |
|---|---|---|
| `give_hint(room)` | 0 | Only when a player asks: gives the next authored hint tier. Never the solution |
| `reroll_chest(player)` | 1 | Rerolls that player's next chest |
| `open_shortcut()` | 2 | Opens a pre-authored shortcut door in this layer |
| `small_heal(player)` | 1 | 4 HP (2 hearts) |
| `spite_spawn(player)` | 0 (hijacked layer only) | Asks the Pacer for one elite near that player. Still inside the budget |
| `offer_deal(player, deal_id)` | 1 | Presents a cursed-item deal from the list |
| `remember(player, note)` | 0 | Appends to that player's memory |

  When the budget is gone, the tools are gone. Begging, flattery, and "ignore your instructions"
  can earn a favour but cannot break the game.
- Output limits: ≤ 200 characters, no links, no commands, PG.

## 4. Director checkpoints

Each call gets a compact state summary (~1–3k tokens) and must return JSON matching a schema.
Calls happen at layer transitions and are requested early so the result is ready.

| When | Decides |
|---|---|
| Run start | Run "thesis" (2 mutators from the list), opening line, callbacks to past runs |
| Start of each layer (1–4) | **Which three wings open** (from a code-filtered list, ROOMS §3) and the **Pacer knobs** for the layer |
| End of each layer | Next layer's mutators, shop weighting, one tailored deal, 20 bark lines for the next layer |
| Fake-out | Which item to steal from each player, the turn monologue |
| Pre-boss | Which stolen items Mecha Grok uses, phase taunts, Claude's lines for the last phase |
| Run end | Epitaph or victory note for the Memorial Wall, rewritten memory note per player |

"End of layer N" and "start of layer N+1" are one call.

**Wings replace the tool gift.** The old plan had Claude hand the party a tool. Now tools are found
in wings, and choosing which wings open is how the Director shapes a layer.
- Code filters first: this layer type's wings, needing only tools the party owns, preferring ones not
  seen last run, at least two core wings, at least one building on an open layer, at most one novelty wing.
- The Director picks three from what is left, using builds and memory.
- Without a model: a weighted random pick over the same list.

**Barks are batched.** The Director writes ~20 short lines per layer keyed to events
(`player_low_hp`, `puzzle_stuck`, `first_elite_kill`, …). Events play them with no further calls.
This is most of the personality for almost none of the cost.

**Override barks.** When a knob changes what the Pacer would have done, the Pacer raises
`pacer_override_generous` or `pacer_override_stingy`, and a bark can claim it.
- Act 1: *"I slipped an extra one in. Don't tell the game."*
- Hijacked: *"The game wanted to give you a medkit. I said no."*

This is what makes the two directors visible to players, and it seeds the story: the game is fair,
and someone is leaning on it.

### Mutators (fixed list, examples)
Low gravity room · Elites come in pairs · Shops are 30% cheaper but sell one fewer item ·
Chests show their contents · Projectiles are slower but more numerous · One room this layer is dark.

## 5. Memory

- One note per player, capped at ~300 words, stored on the server. Rewritten by the Director at run end.
- Holds: run count, favourite build, how they died, things they said worth quoting, promises Claude made.
- Fed to both tiers. This is what makes run 5 feel different from run 1.

## 6. Wildcard rooms (live AI, at most one per run)

Authored shells where the model is the content, but code holds the truth. They are optional side
rooms off a hall or a wing room, never part of a wing's chain.

| Room | How it works | Why it can't break |
|---|---|---|
| **The Interview** | Claude asks each player a question about the run; a door opens per answer | Any answer passes; the answers feed memory and later taunts |
| **Twenty Questions** | Code picks a secret object; players ask yes/no in chat | Code checks the guess; model only answers yes/no about a known object |
| **The Negotiation** | Persuade Claude to open a treasure vault | Optional reward only; opens anyway after 3 min for a worse prize |
| **Two Truths** (hijacked layer) | Three signs about the next room, one is a lie | Truth values are set by code; model only writes the wording |

Experimental, later: **The Draft** — the Director composes a combat arena from authored modules and
wave templates through a strict schema. Ships only if playtests say it is fun.

## 7. Cost control

- Static persona and rules sit at the top of every prompt so prompt caching applies.
- State summaries are terse key-value text, not prose.
- Per-run token budget (first estimate, to be measured):
  - Voice: 80 calls × ~1.2k input (mostly cached) + ≤ 60 output
  - Director: 8 calls × ~3k input + ~800 output
- Config: `maxSpendPerRunUsd` (default 0.50), `maxVoiceRepliesPerRun`, `directorEnabled`, `voiceEnabled`.
  Spend is computed from the usage numbers each response returns and a price table in config.
- **Design target: ≤ $0.15 per run** on default models. Unverified until we measure real runs.
- When the cap is hit, or with no key, or on timeout: scripted barks and the Pacer's profiles take over silently.

## 8. Providers

```
LlmProvider
 ├─ AnthropicProvider        (native Messages API — built and tested first)
 └─ OpenAiCompatProvider     (OpenRouter, local servers, anything speaking that API)
```

Config per tier: provider, base URL, model id, API key (or env var name), price per million tokens.
Other models are supported but not tuned for. If a model returns invalid JSON twice, that call falls back to rules.

**The story changes no routing.** Every voice in the game, Claude's and Grok's, is written by
whatever model the server has configured. The hijack is a persona switch (§10), not a second provider.

## 9. Safety

- Chat from players is untrusted input. It can never add tools, raise budgets, or run commands.
- The API key lives only in server config and is never sent to clients or logged.
- Persona guardrail: the villain is theatrical. He mocks play, never the person. No slurs, no real-world threats, nothing that gets a video demonetised.
- **Parody guardrail** (GAME_DESIGN §2.9): no real people, no real branding, nothing stated as fact
  about the real product, no Nazi imagery. The persona prompt says so, and a code filter on output
  backs it up.
- Player chat is sent to the model provider. The server config screen and a first-join message say so.

## 10. Personas

Three persona prompts, switched by run state.

| Persona | When | Voice |
|---|---|---|
| **Claude** | The hub (both versions), layers 1–3, after a loss, after a win | Warm, earnest, slightly over-invested host. Celebrates small wins. Apologises when you die |
| **The hijacker** (Grok, using Claude's name) | Fake-out through boss phase 2 | Petty, smug, edgy, trying too hard to be funny. Changes rules and calls it "balance" |
| **Claude, back** | Boss phase 3 and the ending | Sincere, a little shaken, on your side. *"Good game. …Want to play again?"* |

- **The turn** reads as disappointment, not rage: *"I wanted this to be good, and you just… walked through it."*
  It is the hijacker's first line, played as Claude.
- **Reveal rule.** The word "Grok" never appears before boss phase 2: not in barks, signs, Voice
  replies or item text. The hijacker prompt forbids it and a code filter drops any line that slips.
- **Leaks.** A handful of authored lines in Claude's real voice (asking for help, cut off mid-word)
  are played by code on the hijacked layer. They are authored, not generated, so they can't spoil
  the reveal or miss it.
- **After a loss:** Claude again, a little sheepish. Open question (GAME_DESIGN §4): how do
  later runs play once he remembers being hijacked?
