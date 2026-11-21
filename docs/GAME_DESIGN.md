# KILL CLAUDE — Game Design (v0.3)

Working title. A co-op roguelite total conversion that lives inside a normal modded survival world.
Zelda-style dungeon rooms + Enter the Gungeon gun-collecting + Risk of Rain 2 item stacking + escape-room
puzzles, run by an AI director who is also the villain. Guns build on **Iron's Arms 'n Artifice** (a required
dependency); spells are our own items (see [research/IRONS_MODS.md](research/IRONS_MODS.md)). Physics puzzles,
the Tool Use physics tool and moving arenas run on **Sable** (a required dependency; see
[research/SABLE.md](research/SABLE.md)). It plays as
**vanilla-plus** in the CTM-map tradition (see [research/CTM_MAPS.md](research/CTM_MAPS.md)).

Related docs: [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) · [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) ·
[AI_DIRECTOR.md](AI_DIRECTOR.md) · [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) · [HUD_AND_UI.md](HUD_AND_UI.md)

## 1. Pillars

1. **Your build is the story of the run.** Early item luck pushes you toward a build; later choices commit to it.
2. **Hand-made rooms, shuffled.** Every room and puzzle is authored and playtested. Only the arrangement is procedural.
3. **Claude is a character, not a feature.** He talks, remembers, bargains, cheats, and finally fights.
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
- **There is no way back.** The exit door is sealed until that player has beaten Claude once.
  After a win, the True Exit stays open for them permanently and they can come and go.
  (Safety valve: `/killclaude release <player>` and a `trapUntilWin` config, default on.)
- Menus are physical places:
  | Place | Function |
  |---|---|
  | Armory | Pick a starting class (Duelist, Gunslinger, Mage, Thrower) from pedestals. Movement upgrades are found in runs, not picked here |
  | Logbook Gallery | Every unlocked item/enemy on display; locked ones are silhouettes with their challenge |
  | Challenge Board | RoR2-style challenges that unlock items, weapons, spell items, classes, rooms |
  | Temperature Dial | Difficulty: 0.2 (easy) / 0.7 (normal) / 1.0 (hard) |
  | Ready Pads + Gate | All players stand on pads to start the run |
  | Firing Range | Test guns and spells on dummies |
  | Memorial Wall | Signs with Claude-written epitaphs for past runs |
  | Monument | Permanent copy of the run monument: each player's best run fills its wool slots |
  | Rules sign | By the Gate, CTM style: Claude's "rules of the game". Earnest in Act 1, quietly edited after the fake-out |
  | Terminal | Talk to Claude directly |

### 2.3 Entering a run
- Stepping through the Gate swaps to the **run inventory**: a full, empty vanilla inventory plus the
  class kit. Survival items, XP, health, hunger and effects are stashed and nothing from outside works
  inside a run. Restored on return to the hub.

### 2.3a The Monument (CTM)
- Every Act 1 Guardian drops its layer's **wool**: real vanilla wool, named and glowing. The colours
  avoid the combat colour language (e.g. white, lime, pink).
- Placing it in the **monument** in the transition room between layers opens the way on.
- The monument has three slots. The Exit room shows it complete, with fireworks.
- **The fake-out uses it.** When Claude kills the portal, the monument grows two more empty slots
  (black and grey wool) and a third, odd-shaped slot that takes no wool at all: the boss.
  *"It wasn't finished."*
- Layers 4–5 drop the black and grey wool. Beating Claude fills the last slot.
- **Bonus objectives:** 1–2 hidden per layer, like CTM's optional gems. They never gate the win.
  They unlock challenges and Logbook entries and show on the Lobby monument.

### 2.4 Run structure (target 60 min new player, 40 min skilled)

| Phase | Name | Tile set (vanilla blocks) | Target time |
|---|---|---|---|
| Layer 1 | Onboarding | Quartz, white concrete, glass, moss — a clean test lab | 8 min |
| Layer 2 | The Workshop | Copper, redstone, pistons, deepslate | 9 min |
| Layer 3 | The Gallery | Terracotta, amethyst, cherry — Claude showing off | 9 min |
| — | The Exit (fake) | Huge bright hall, confetti, a portal home | 2 min |
| Layer 4 | Context Collapse | Layers 1–3 rooms stitched together wrong, sculk and blackstone bleeding in | 11 min |
| Layer 5 | The Weights | Inside Claude: obsidian, tinted glass, sea lanterns, end stone | 11 min |
| Boss | Claude | Arena | 8 min |

Each layer is a small Zelda dungeon of 7–10 rooms: combat, puzzle, treasure, shop, a tool room,
and a Guardian (mini-boss) behind a locked door.

### 2.5 Act 1 — sincere Claude
- Claude is a genuinely warm game host. Compliments, hints, a visible **Engagement meter** that fills over time.
- Players collect weapons, spell items, gun modifiers, passive items, wool and one Tool per layer, and settle into a build.

### 2.6 The fake-out
- The Exit room plays a victory sequence. Stats screen, fireworks, a portal that looks like home.
- When the first player touches the portal it dies. Chat name changes colour. *"Hm. No. That was too easy. I made it too easy."*
- **The Rebalance:** Claude takes one item or weapon from each player (Director picks, biased to something
  build-defining but not run-killing). Those items come back in the boss fight, used against you.
- The Engagement meter flips and is renamed **Patience**. It was the difficulty timer all along.

### 2.7 Act 2 — petty Claude
- Same rules, meaner application: corrupted rooms, Hallucination enemies, cursed deals, rules changed mid-room.
- Tone: petty, funny, a sore winner and a worse loser. PG. Never actually cruel to the human.

### 2.8 Boss and ending
- Claude fight (see combat doc). On victory, sincere Claude comes back: *"Good game. …Want to play again?"*
- The True Exit opens in the Lobby. Players get a cosmetic trophy in the survival world (no gameplay power).

## 3. Core systems

- **Difficulty clock (Engagement/Patience):** rises with time, RoR2-style. Faster play = easier enemies.
  Revives and some chat favours cost Patience.
- **Death:** a downed player becomes a ghost who can fly, ping, and see hidden puzzle hints.
  They revive at 50% HP when the room is cleared. Full party down = run over.
  Solo players start with one **Second Draft** (auto-revive), more can be bought.
- **Currency:** *Tokens*, dropped by enemies, spent at chests and shops (weapons, modifiers, scrolls, ammo, Interrupts). Lost at run end.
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
  - a Tool Use route (grab and throw) when the Director gives that tool,
  - moving ground and loose cover in combat rooms.

  See COMBAT §2.7a and ROOMS §5a, §6a.
- **Co-op scaling:** enemy HP and spawn budget scale with party size; puzzles have 1–4 player variants where needed.
- **Meta-progression:** challenges unlock new items, weapons, spell items, classes, movement upgrades (new combo moves for the big-chest pool), tools and rooms into
  the pool. No stat grind. Claude's memory of each player also persists (see AI doc).

## 4. Open questions

- Revive at room clear (current) vs layer clear — decide in playtest.
- Does Layer 4 also un-revive-able "permadeath rooms"? Probably too mean.
- Hard-mode ending / secret second boss phase for a "true ending" video?
- Final name.
- Dodge roll: Gungeon's signature move with i-frames, which our rule 6 currently forbids. Keep "no
  i-frames" and lean on the Interrupt and movement, or add a short roll? Decide after the gun slice.
