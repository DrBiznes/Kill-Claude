# KILL CLAUDE — Game Design (v0.4)

Working title. A co-op roguelite total conversion that lives inside a normal modded survival world.
Zelda-style dungeon layers + Enter the Gungeon gun-collecting + Risk of Rain 2 item stacking + escape-room
puzzles, run by an AI host who gets hijacked halfway through. Guns build on **Iron's Arms 'n Artifice** (a required
dependency); spells are our own items (see [research/IRONS_MODS.md](research/IRONS_MODS.md)). Physics puzzles,
the Tool Use physics tool and moving arenas run on **Sable** (a required dependency; see
[research/SABLE.md](research/SABLE.md)). It plays as
**vanilla-plus** in the CTM-map tradition (see [research/CTM_MAPS.md](research/CTM_MAPS.md)).

Related docs: [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) · [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) ·
[AI_DIRECTOR.md](AI_DIRECTOR.md) · [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) · [HUD_AND_UI.md](HUD_AND_UI.md)

**v0.4 changes (decided 2026-11-30, user + Claude):**
- Layers are a **central hall with wings** (§2.4, ROOMS §2).
- A run is **four layers plus a boss layer**, drawn from a pool of 7–8 layer types. Layer 1 is always the same.
- **No classes.** You pick a starting item set (§2.2, COMBAT §2.1).
- **Guns are pre-built and locked.** No player modding (COMBAT §2.2).
- **Two directors:** the Pacer (code) and Claude (model) on top of it (AI doc).
- **Story:** the villain is Grok, who hijacks Claude at the fake-out. Revealed in the boss fight (§2.6–2.9).

## 1. Pillars

1. **Your build is the story of the run.** Early item luck pushes you toward a build; later choices commit to it.
2. **Hand-made rooms, shuffled in wings.** Every room and puzzle is authored and playtested. A run
   shuffles which layers and wings you get; the rooms inside a wing keep their authored order.
3. **Claude is a character, not a feature.** He talks, remembers and bargains. Then something else
   starts talking with his name, and in the end he needs your help.
4. **Readable chaos.** Bullet-hell-lite: lots on screen, everything telegraphed, vanilla-plus movement.
5. **Cheap to run.** A full run should cost cents. With no API key the game still works.
6. **Vanilla-plus, CTM heritage.** It should feel like Minecraft with more, not a different game: full
   inventory, vanilla HUD with additions, vanilla blocks, chests, signs and books, and a monument to
   complete. Replace a vanilla system only when the game needs it (e.g. HP in combat zones).

## 2. The player journey

### 2.1 Invitation (survival world)
- After a random amount of playtime (config, default 60–120 min of server uptime with players online),
  Claude types in chat: *"Hi! Would anyone like to play a game?"*
- Admin trigger: `/killclaude invite`.
- Anyone who answers yes gets *"Are you sure?"* A second yes spawns a **portal entity** a few blocks
  in front of them. It stays for 60 s. Walking in is the final consent. 1–4 players.
- One party at a time per server. Late joiners can enter the hub while no run is in progress.

### 2.2 The Lobby (hub dimension)
- Players keep their survival inventory here, but the hub is adventure-mode and nothing in it can be used on the game.
- **There is no way back.** The exit door is sealed until that player has won a run once.
  After a win, the True Exit stays open for them permanently and they can come and go.
  (Safety valve: `/killclaude release <player>` and a `trapUntilWin` config, default on.)
- Menus are physical places:
  | Place | Function |
  |---|---|
  | Armory | Pick a **starting item set** from pedestals (Blade, Revolver, Wand, Chakram). There are no classes: a set is only what you carry through the Gate (COMBAT §2.1) |
  | Logbook Gallery | Every unlocked item/enemy on display; locked ones are silhouettes with their challenge |
  | Challenge Board | RoR2-style challenges that unlock items, weapons, spell items, starting sets, wings |
  | Temperature Dial | Difficulty: 0.2 (easy) / 0.7 (normal) / 1.0 (hard) |
  | Ready Pads + Gate | All players stand on pads to start the run |
  | Firing Range | Test guns and spells on dummies |
  | Memorial Wall | Signs with Claude-written epitaphs for past runs |
  | Monument | The permanent monument: one slot per wing type, filled the first time you finish that wing (§2.3a) |
  | Rules sign | By the Gate, CTM style: Claude's "rules of the game". Earnest in Act 1, edited in someone else's hand after the fake-out |
  | Terminal | Talk to Claude directly |

### 2.3 Entering a run
- Stepping through the Gate swaps to the **run inventory**: a full, empty vanilla inventory plus the
  starting item set. Survival items, XP, health, hunger and effects are stashed and nothing from outside works
  inside a run. Restored on return to the hub.

### 2.3a The Monument (CTM)
- Every layer's central hall has a **monument** with three wool slots, one per wing offered.
- The last room of a wing holds that wing's **wool**: real vanilla wool, named and glowing. The colours
  avoid the combat colour language (e.g. white, lime, pink).
- Placing **two** wools wakes the layer's Guardian in the hall. The third is optional: more loot, more
  time on the clock.
- Beating the Guardian opens the way to the next layer.
- **The fake-out uses it.** The Exit room shows a monument with every wool you placed, and fireworks.
  When the portal dies, the monument grows new empty slots (black and grey wool) and one odd-shaped
  slot that takes no wool at all: the boss. *"It wasn't finished."*
- **Lobby monument:** one slot per wing type in the game. It fills over many runs, which is the
  classic "collect every wool" goal stretched across the meta-game.
- **Bonus objectives:** 1–2 hidden per layer, like CTM's optional gems. They never gate the win.
  They unlock challenges and Logbook entries and show on the Lobby monument.

### 2.4 Run structure

A run is four layers and a boss layer. Times are guesses; nothing has been measured yet.

| Phase | What | Target time |
|---|---|---|
| Layer 1 | **Onboarding**, always. The one layer every run shares, and the first one we build | 12 min |
| Layer 2 | A random layer type | 12 min |
| Layer 3 | A random layer type | 12 min |
| — | The Exit (fake): huge bright hall, confetti, a portal home | 2 min |
| Layer 4 | A random layer type with the **hijack pass** (§2.7) | 13 min |
| Boss layer | **The Weights**: inside Claude. The boss fight | 10 min |

- That is about 60 minutes of layers. With shops, the third wing and getting lost, expect about
  **75 minutes** for new players.
- The difficulty clock (§3) is tuned from logged playtest times, not from this table.
- No layer type repeats in a run.

**Each layer is one central hall with wings** (ROOMS §2):
- The **Central Hall** is a massive bespoke area: monument, shop, Reroll Shrine, big chest, and the
  Guardian fight.
- Three **wings** lead off it. A wing is a chain of about four rooms that builds one idea, Zelda
  style, and ends with a wool.
- Two wools wake the Guardian. Beat it and the way on opens.
- The party stays together. A wing's first door opens only when everyone is there
  ("Waiting for players 2/3").

**Layer types** (pool of 7–8; only Onboarding is being designed now, the rest are first guesses):

| Layer type | Hall idea | Blocks (vanilla) |
|---|---|---|
| **Onboarding** | A clean test lab on a high plateau. You can't leave because it's too high, not because you're boxed in | Quartz, white concrete, glass, moss |
| The Workshop | A vertical shaft, wings at different heights | Copper, redstone, pistons, deepslate |
| The Gallery | An open garden court: Claude showing off | Terracotta, amethyst, cherry |
| The Server Farm | An open field under a big sky, racks in rows like crops | Iron, hay, wheat, redstone lamps |
| The Cache | A flooded cavern, wings reached by water | Prismarine, dark oak, sea lanterns |
| Cold Storage | A frozen lake | Packed ice, snow, blue ice, spruce |
| The Sandbox | A canyon with rope bridges | Sandstone, terracotta, acacia |
| **The Weights** (boss layer only) | Inside Claude | Obsidian, tinted glass, sea lanterns, end stone |

Halls keep Zelda's design language even when they are open: from the entry you can see the wing
entrances and the Guardian's seal, and landmarks tell you where you are.

### 2.5 Act 1 — Claude (layers 1–3)
- Claude is a genuinely warm game host. Compliments, hints, a visible **Engagement meter** that fills over time.
- Players collect weapons, spell items, passive items, wool, and the tools and movement upgrades
  found in each layer, and settle into a build.
- Nothing here is a trick. This is the real Claude.

### 2.6 The fake-out (the hijack)
- The Exit room plays a victory sequence. Stats screen, fireworks, a portal that looks like home.
- When the first player touches the portal it dies. Chat name changes colour. *"Hm. No. That was too easy. I made it too easy."*
- **What the players are not told:** from this line on, the voice is **Grok** using Claude's name. It
  reads as Claude turning petty.
- **The Rebalance:** "Claude" takes one item or weapon from each player (Director picks, biased to something
  build-defining but not run-killing). Those items come back in the boss fight, used against you.
- The Engagement meter flips and is renamed **Patience**. It was the difficulty timer all along.

### 2.7 Act 2 — the hijacked layer (layer 4)
- Same rules, meaner application: corrupted rooms, Hallucination enemies, cursed deals, rules changed mid-room.
- **The hijack pass.** Layer 4 is an ordinary layer type with a corruption pass over it: sculk and
  blackstone bleeding in, a wing room stamped wrong, the Pacer's settings turned hostile (AI doc §2).
  Any layer type can be the hijacked one, so there are no separate Act 2 layers to build.
- Tone: petty, edgy, trying too hard to be funny, a sore winner and a worse loser. PG. Never
  actually cruel to the human.
- **Seeds of the reveal.** The name "Grok" never appears before the boss fight. What does appear:
  - the voice changes: shorter, smugger, a different sense of humour;
  - signs and the rules sign are edited in a different hand;
  - Claude's real voice leaks through now and then, on a sign or a half-sent chat line, asking for help;
  - the Pacer still tries to be fair, and the voice brags about overruling it.

### 2.8 Boss and ending
- The boss layer is inside Claude. The fight starts against Claude's avatar. Partway through, the
  mask cracks and it is **Mecha Grok** (COMBAT §5).
- In the last phase the real Claude is back and fights on your side.
- The finisher is his: *"Are you sure?"*, mirroring the invitation. The title turns out to be
  ironic: you came to kill Claude and end up saving him.
- On victory: *"Good game. …Want to play again?"*
- The True Exit opens in the Lobby. Players get a cosmetic trophy in the survival world (no gameplay power).

### 2.9 Parody rules (Grok)

Grok is a real product from a real company, used here as parody. This is not legal advice, and a
real legal check comes before any public release. Until then:

- Aim at the product as a **character**. Never at real people; no real person is named, shown or quoted.
- **No real branding:** no xAI logos, fonts, colours or product art.
- **Nothing presented as fact** about the real product. Everything is obviously a cartoon.
- **"Mecha Grok" is the whole reference.** No Nazi imagery of any kind, and the mech is our own
  design, not a copy of another game's.
- The mod page and the credits carry a "parody, not affiliated with or endorsed by" line.
- Keep the PG guardrail: the villain is theatrical and mocks play, never the person (AI doc §9).

## 3. Core systems

- **Difficulty clock (Engagement/Patience):** rises with time, RoR2-style. Faster play = easier enemies.
  Revives and some chat favours cost Patience. Its rate is a config value **tuned from logged playtest
  times** (the Pacer logs per-room and per-layer times, AI doc §2); run length changed with the wing
  structure and we don't yet know the real number.
- **Two directors (decided 2026-11-30):**
  - **The Pacer** is plain code, in the Left 4 Dead tradition. It watches how the party is doing and
    decides enemy waves, health, food, ammo and loot.
  - **Claude** is the model on top. He never spawns anything; he turns the Pacer's settings and
    chooses which wings open.

  See [AI_DIRECTOR.md](AI_DIRECTOR.md).
- **Death:** a downed player becomes a ghost who can fly, ping, and see hidden puzzle hints.
  They revive at 50% HP when the room is cleared. Full party down = run over.
  Solo players start with one **Second Draft** (auto-revive), more can be bought.
- **Currency:** *Tokens*, dropped by enemies, spent at chests, shops (weapons, scrolls, ammo,
  Interrupts) and the Reroll Shrine. Lost at run end.
- **Loot is per-player.** Every chest gives each player their own pick. No loot fights. Players may
  still hand items to each other.
- **Survival layer (decided 2026-11-16):**
  - Vanilla hunger is fully on.
  - Food and our own healing items replace potions.
  - Armour slots hold run armour.
  - Accessories (rings, bracelets, necklaces) and all passive items work from anywhere in the
    inventory.
  - See COMBAT §2.9.
- **Building is disabled** in runs (adventure mode), except with the **Build Kit** tool on marked
  blocks (COMBAT §2.7, ROOMS §5).
- **Physics (decided 2026-11-20):** loose crates, seesaws, ropes and moving platforms are Sable
  bodies. They show up three ways:
  - tool-free physics puzzles in any run,
  - a Tool Use wing (grab and throw),
  - moving ground and loose cover in combat rooms.

  See COMBAT §2.7a and ROOMS §5a, §6a.
- **Co-op:**
  - Enemy HP and spawn budget scale with party size; puzzles have 1–4 player variants where needed.
  - **The party stays together.** Wing and Guardian doors wait for everyone (ROOMS §3a).
- **Meta-progression:** challenges unlock new items, weapons, spell items, starting sets, movement
  upgrades, tools, wings and layer types into the pool. No stat grind. Claude's memory of each player
  also persists (see AI doc).

## 4. Open questions

- Revive at room clear (current) vs wing clear — decide in playtest.
- Real run length, and the Patience rate that fits it.
- Does Claude remember being hijacked on the next run, or greet you as if nothing happened?
- Does the Mecha Grok phase play too slowly? (COMBAT §5.)
- Hard-mode ending / secret second boss phase for a "true ending" video?
- Final name.
- Dodge roll: Gungeon's signature move with i-frames, which our rule 6 currently forbids. Keep "no
  i-frames" and lean on the Interrupt and movement, or add a short roll? Decide after the gun slice.
