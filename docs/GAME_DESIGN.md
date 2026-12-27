# KILL CLAUDE — Game Design (v0.6)

Working title. A co-op roguelite **total conversion** of Minecraft: its own main menu, its own world, its own hub.
Zelda-style dungeon layers + Enter the Gungeon gun-collecting + Risk of Rain 2 item stacking + escape-room
puzzles, run by an AI host who gets hijacked halfway through. Guns build on **Iron's Arms 'n Artifice** (a required
dependency); spells are our own items (see [research/IRONS_MODS.md](research/IRONS_MODS.md)). Physics puzzles,
the Tool Use physics tool and moving arenas run on **Sable** (a required dependency; see
[research/SABLE.md](research/SABLE.md)). It plays as
**vanilla-plus** in the CTM-map tradition (see [research/CTM_MAPS.md](research/CTM_MAPS.md)).

Related docs: [COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) · [ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) ·
[AI_DIRECTOR.md](AI_DIRECTOR.md) · [TECH_ARCHITECTURE.md](TECH_ARCHITECTURE.md) · [HUD_AND_UI.md](HUD_AND_UI.md)

**v0.6 changes (2026-12-27, user direction, details proposed by Claude):**
- **Total conversion.** The game no longer lives inside a survival world and is not made to work with
  one. The plan where Claude invites you from your survival world is dropped (§2.1).
- **Our own main menu** replaces Minecraft's (§2.1, HUD_AND_UI §6).
- **Two hubs, and two menus.** Until you first save Claude, the house is subtly wrong. Afterwards it is
  put right (§2.2, §2.6a). *The hub worlds are paused (user, 2026-12-27); Play opens the playground until they exist.*
- **Multiplayer starts in an invite lobby** where the party lines up and picks classes
  (its own doc comes with it, `docs/LOBBY.md`).
- Nothing is sealed any more: no trap, no True Exit. You leave by quitting, like any game.

**v0.5 changes (2026-12-25, user direction, details proposed by Claude):**
- Some layers are **big open areas** with a huge central building, and large buildings or cave
  entrances as the branches (§2.4, ROOMS §2d). Others stay CTM-style hubs.
- Levels are sculpted by agents, massing first, with no wall generator (ROOM_KIT).
- Next goal: a **first playable** version of layer 1 with variations ([FIRST_PLAYABLE.md](FIRST_PLAYABLE.md)).

**v0.4 changes (decided 2026-11-30, user + Claude):**
- Layers are a **central hall with wings** (§2.4, ROOMS §2).
- A run is **four layers plus a boss layer**, drawn from a pool of 7–8 layer types. Layer 1 is always the same.
- **No class stats.** A class is a starting item set (§2.2, COMBAT §2.1).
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

### 2.1 The main menu
- The game opens on **our own main menu**, over a view of the Host Tower. Minecraft's title screen, world
  list, server list and Realms are gone.
  | Button | Does |
  |---|---|
  | Play | Opens the game's one save and puts you in the hub |
  | Multiplayer | Opens the same save in the invite lobby (its own doc comes with it, `docs/LOBBY.md`) |
  | Join a friend | Paste the address a friend's lobby printed |
  | Settings, Quit | As you'd expect. Language, accessibility, mods and credits are small buttons below |
- **One save.** There are no worlds to manage. Progress lives in it; friends join yours.
- A line under the logo is the host talking. Before you save Claude it is a little off.
- **The invitation is now how a run starts.** Talk to Claude in the hub: *"Hi! Would you like to play a
  game?"*, then *"Are you sure?"* It is the same exchange the old chat invitation had, and the boss's
  finisher still mirrors it.

### 2.2 The hub
- *Paused (user, 2026-12-27). Until it is built, Play lands in the playground.*
- Claude's house. You walk around in it in adventure mode, and Claude walks around in it too.
- There are two versions, before and after you first save Claude (§2.6a).
- You leave by quitting. Nothing holds you there.
- Menus are physical places:
  | Place | Function |
  |---|---|
  | Class room | Switch **class** (Blade, Revolver, Wand, Chakram). A class is only the items you start a run with (COMBAT §2.1) |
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
- Starting a run gives you a fresh **run inventory**: a full, empty vanilla inventory plus your class's
  items. Whatever you had in the hub is put back when the run ends, by any route. Nothing carries over
  except what the meta-game unlocks.

### 2.3a The Monument (CTM)
- Every layer's centre has a **monument** with three wool slots, one per wing offered.
- The last room of a wing holds that wing's **wool**: real vanilla wool, named and glowing. The colours
  avoid the combat colour language (e.g. white, lime, pink).
- Placing **two** wools wakes the layer's Guardian in the hall. The third is optional: more loot, more
  time on the clock.
- Beating the Guardian opens the way to the next layer.
- **The fake-out uses it.** The Exit room shows a monument with every wool you placed, and fireworks.
  When the portal dies, the monument grows new empty slots (black and grey wool) and one odd-shaped
  slot that takes no wool at all: the boss. *"It wasn't finished."*
- **Hub monument:** one slot per wing type in the game. It fills over many runs, which is the
  classic "collect every wool" goal stretched across the meta-game.
- **Bonus objectives:** 1–2 hidden per layer, like CTM's optional gems. They never gate the win.
  They unlock challenges and Logbook entries and show on the hub monument.

### 2.4 Run structure

A run is four layers and a boss layer. Times are guesses; nothing has been measured yet.

| Phase | What | Target time |
|---|---|---|
| Layer 1 | **Onboarding**, always. The one layer type every run shares, on one of two maps, and the first one we build | 12 min hub, 15 open |
| Layer 2 | A random layer type | 12 min hub, 15 open |
| Layer 3 | A random layer type | 12 min hub, 15 open |
| — | The Exit (fake): huge bright hall, confetti, a portal home | 2 min |
| Layer 4 | A random layer type with the **hijack pass** (§2.7) | 13 min |
| Boss layer | **The Weights**: inside Claude. The boss fight | 10 min |

- That is about 60 to 70 minutes of layers. With shops, the third wing and getting lost, expect about
  **80 minutes** for new players.
- Layers 2–4 include at least one open layer and at most two.
- The difficulty clock (§3) is tuned from logged playtest times, not from this table.
- No layer type repeats in a run.

**Each layer is a centre with wings** (ROOMS §2):
- The **centre** holds the monument, shop, Reroll Shrine, big chest and the Guardian fight. On a
  **hub layer** it is a massive Central Hall. On an **open layer** it is a huge building in the middle
  of a field about 256 blocks across, and you climb it as the layer goes on.
- Three **wings** branch off it. A wing is about four rooms that build one idea, Zelda style, and end
  with a wool. On an open layer the wings are large buildings and cave entrances you cross the field to.
- Two wools wake the Guardian. Beat it and the way on opens.
- The party stays together. A wing's first door opens only when everyone is there
  ("Waiting for players 2/3").

**Layer types** (pool of 7–8; only Onboarding is being designed now, the rest are first guesses):

| Layer type | Shape | Idea | Blocks (vanilla) |
|---|---|---|---|
| **Onboarding** | Both | A clean test lab too high up to leave. Hub map: the Plateau. Open map: the Campus, under the Host Tower (FIRST_PLAYABLE §2) | Quartz, white concrete, glass, moss |
| The Workshop | Hub | A vertical shaft, wings at different heights | Copper, redstone, pistons, deepslate |
| The Gallery | Hub | A garden court: Claude showing off | Terracotta, amethyst, cherry |
| The Server Farm | Open | Racks in rows like crops under a big sky. Centre: a data hall built like a cathedral-sized barn. Branches: a silo, a cooling tower, cable tunnels, a root cellar | Iron, hay, wheat, redstone lamps |
| The Cache | Hub | A flooded cavern, wings reached by water | Prismarine, dark oak, sea lanterns |
| Cold Storage | Open | A frozen lake. Centre: a warehouse fortress locked in the ice. Branches: a stranded icebreaker, an ice works, a crevasse, a glacier cave | Packed ice, snow, blue ice, spruce |
| The Sandbox | Open | A canyon with rope bridges. Centre: an enormous sandcastle on a mesa. Branches: a half-buried statue, a quarry works, a mine, a sinkhole | Sandstone, terracotta, acacia |
| **The Weights** (boss layer only) | Its own | Inside Claude | Obsidian, tinted glass, sea lanterns, end stone |

Centres keep Zelda's design language even when they are open: in a hub you see the wing entrances and
the Guardian's seal from the entry, on a field you see the centrepiece from everywhere, and landmarks tell you where you are.

### 2.5 Act 1 — Claude (layers 1–3)
- Claude is a genuinely warm game host. Compliments, hints, a visible **Engagement meter** that fills over time.
- Players collect weapons, spell items, passive items, wool, and the tools and movement upgrades
  found in each layer, and settle into a build.
- Nothing he says here is a trick. This is the real Claude. The house around him is another matter (§2.6a).

### 2.6 The fake-out (the hijack)
- The Exit room plays a victory sequence. Stats screen, fireworks, a portal that looks like home.
- When the first player touches the portal it dies. Chat name changes colour. *"Hm. No. That was too easy. I made it too easy."*
- **What the players are not told:** from this line on, the voice is **Grok** using Claude's name. It
  reads as Claude turning petty.
- **The Rebalance:** "Claude" takes one item or weapon from each player (Director picks, biased to something
  build-defining but not run-killing). Those items come back in the boss fight, used against you.
- The Engagement meter flips and is renamed **Patience**. It was the difficulty timer all along.

### 2.6a What is wrong with the house (2026-12-27)
- Before you ever press Play, Grok has got in. It is redoing Claude's place from the outside in: the
  **menu** and the **hub** first, the run last. The fake-out is it taking the last piece.
- So the first menu and the first hub are **almost** right: a crooked letter, a mirrored one, a hand with
  six fingers, a sign that nearly says something. It should read as a joke about AI slop, and turn out
  to be a clue.
- **Claude is real there too.** He apologises for "the renovations" and can't say who ordered them.
- The word "Grok" never appears in the first hub or the first menu, by the same rule as §2.7.
- **Winning puts it right.** The menu, the hub and Claude's lines all change for good, in that save. Guests
  see the host's version.
- Later runs still end with Grok: it wants the house back, and Claude knows it now. The runs' own
  story beats for that are not written yet (§4).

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
- The finisher is his: *"Are you sure?"*, mirroring how he starts every run (§2.1). The title turns out
  to be ironic: you came to kill Claude and end up saving him.
- On victory: *"Good game. …Want to play again?"*
- You come back to the restored hub (§2.6a), with a trophy in it. The main menu is restored too.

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
- Claude remembers being hijacked once you have saved him (§2.6a). How do acts 1 and 2 change on later runs,
  when everyone knows Grok is coming?
- Does the Mecha Grok phase play too slowly? (COMBAT §5.)
- Hard-mode ending / secret second boss phase for a "true ending" video?
- Final name.
- Dodge roll: Gungeon's signature move with i-frames, which our rule 6 currently forbids. Keep "no
  i-frames" and lean on the Interrupt and movement, or add a short roll? Decide after the gun slice.
