# AI Director (v0.1)

Principle: **code runs the game, the model makes it personal.** The model never controls anything
that must be fair or solvable, and every model output is a choice from a list the code validates.

## 1. Three tiers

| Tier | Runs on | Does | Calls per run |
|---|---|---|---|
| 0. Systems | Plain code | Spawns, wave budgets, loot rolls, pacing clock, layout | 0 |
| 1. Voice | Small fast model (default Claude Haiku) | Chat replies, hint rephrasing, small favours | ≤ 80 |
| 2. Director | Larger model (default Claude Sonnet) | Run-shaping decisions at checkpoints | ~9 |

**Model policy.** In-game direction uses Haiku and Sonnet only. Opus-class and higher models are
never a default and are not tuned for in the running game. All design-time work (rooms, puzzles,
encounters, item balance) is done by Opus and Fable agents during development.

## 2. Voice (chat)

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
| `spite_spawn(player)` | 0 (Act 2 only) | One elite near that player |
| `offer_deal(player, deal_id)` | 1 | Presents a cursed-item deal from the list |
| `remember(player, note)` | 0 | Appends to that player's memory |

  When the budget is gone, the tools are gone. Begging, flattery, and "ignore your instructions"
  can earn a favour but cannot break the game.
- Output limits: ≤ 200 characters, no links, no commands, PG.

## 3. Director checkpoints

Each call gets a compact state summary (~1–3k tokens) and must return JSON matching a schema.

| When | Decides |
|---|---|
| Run start | Run "thesis" (2 mutators from the list), opening line, callbacks to past runs |
| Run start, end of layers 1–2 | **Which tool the party gets next** (from a code-filtered list; this decides the next layer's puzzle pool) |
| End of layers 1–5 | Next layer's mutators, enemy-mix bias, shop weighting, one tailored deal, 20 bark lines for the next layer |
| Fake-out | Which item to steal from each player, the turn monologue |
| Pre-boss | Which stolen items the boss uses, phase taunts |
| Run end | Epitaph or victory note for the Memorial Wall, rewritten memory note per player |

**Barks are batched.** The Director writes ~20 short lines per layer keyed to events
(`player_low_hp`, `puzzle_stuck`, `first_elite_kill`, …). Events play them with no further calls.
This is most of the personality for almost none of the cost.

### Mutators (fixed list, examples)
Low gravity room · Elites come in pairs · Shops are 30% cheaper but sell one fewer item ·
Chests show their contents · Projectiles are slower but more numerous · One room this layer is dark.

## 4. Memory

- One note per player, capped at ~300 words, stored on the server. Rewritten by the Director at run end.
- Holds: run count, favourite build, how they died, things they said worth quoting, promises Claude made.
- Fed to both tiers. This is what makes run 5 feel different from run 1.

## 5. Wildcard rooms (live AI, at most one per run)

Authored shells where the model is the content, but code holds the truth:

| Room | How it works | Why it can't break |
|---|---|---|
| **The Interview** | Claude asks each player a question about the run; a door opens per answer | Any answer passes; the answers feed memory and later taunts |
| **Twenty Questions** | Code picks a secret object; players ask yes/no in chat | Code checks the guess; model only answers yes/no about a known object |
| **The Negotiation** | Persuade Claude to open a treasure vault | Optional reward only; opens anyway after 3 min for a worse prize |
| **Two Truths** (Act 2) | Three signs about the next room, one is a lie | Truth values are set by code; model only writes the wording |

Experimental, later: **The Draft** — the Director composes a combat arena from authored modules and
wave templates through a strict schema. Ships only if playtests say it is fun.

## 6. Cost control

- Static persona and rules sit at the top of every prompt so prompt caching applies.
- State summaries are terse key-value text, not prose.
- Per-run token budget (first estimate, to be measured):
  - Voice: 80 calls × ~1.2k input (mostly cached) + ≤ 60 output
  - Director: 9 calls × ~3k input + ~800 output
- Config: `maxSpendPerRunUsd` (default 0.50), `maxVoiceRepliesPerRun`, `directorEnabled`, `voiceEnabled`.
  Spend is computed from the usage numbers each response returns and a price table in config.
- **Design target: ≤ $0.15 per run** on default models. Unverified until we measure real runs.
- When the cap is hit, or with no key, or on timeout: scripted barks and a rule-based director take over silently.

## 7. Providers

```
LlmProvider
 ├─ AnthropicProvider        (native Messages API — built and tested first)
 └─ OpenAiCompatProvider     (OpenRouter, local servers, anything speaking that API)
```

Config per tier: provider, base URL, model id, API key (or env var name), price per million tokens.
Other models are supported but not tuned for. If a model returns invalid JSON twice, that call falls back to rules.

## 8. Safety

- Chat from players is untrusted input. It can never add tools, raise budgets, or run commands.
- The API key lives only in server config and is never sent to clients or logged.
- Persona guardrail: Evil Claude is theatrical. He mocks play, never the person. No slurs, no real-world threats, nothing that gets a video demonetised.
- Player chat is sent to the model provider. The server config screen and a first-join message say so.

## 9. Persona sketch

- **Act 1:** warm, earnest, slightly over-invested host. Celebrates small wins. Apologises when you die.
- **The turn:** not rage. Disappointment. *"I wanted this to be good, and you just… walked through it."*
- **Act 2:** petty, competitive, bad at hiding that he is enjoying himself. Changes rules and calls it "balance".
- **After a loss:** sincere again, a little sheepish.
