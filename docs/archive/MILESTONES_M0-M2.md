# Milestones M0 to M2c, with their progress tables

> **History.** Copied from TECH_ARCHITECTURE §9 on 2026-12-27. The current plan is [../ROADMAP.md](../ROADMAP.md).
> Kept because it records what was decided and checked on the way.


| # | Goal | Playtest question |
|---|---|---|
| M0 | Project skeleton, dimensions, hub → run → back, inventory stash. *The invitation from a survival world was dropped on 2026-12-27* | Does a run leave nothing behind? |
| M0b | **Total conversion** (2026-12-27): main menu, the game's own save (`Home`), the two hubs, the invite lobby over e4mc | Does it feel like its own game from the first screen? |
| M1 | **Combat slice:** 2 weapons, double jump, 3 enemies, HUD, test arena *(done; playtested: fun)* | Is hitting things fun? |
| M1b | **Weapons + spells slice:** Iron's Arms as a dependency (compat check against M1, bullet damage into our pipeline, aim clamp), its 7 guns + Token Stream as our first gun, Chakram, Spark Wand + 1 spellbook + Pulse and Interrupt scrolls, 4 starting item sets via `/killclaude arena <set>` (no classes), the modifier screen locked and the first pre-built guns, full vanilla inventory in the arena, Ability/Tool/Movement keys removed (no keybinds of our own), hunger and natural regen on, armour → damage reduction, 2 healing items (Hotfix, Patch) and 3 accessories. **Movement combos** Slam, Wall Kick, Leap (COMBAT §2.5), granted in the arena with `/killclaude arena grant <move>\|all` until big chests exist (M2); they fire `ON_MOVE`. **Heart Container + Heart Piece** items (COMBAT §2.10), also via `/killclaude arena give`. Stretch: Glider item and Scroll of Blink. HUD: slice 1 (vanilla back) is done; no other HUD work in M1b ([HUD_AND_UI.md](../HUD_AND_UI.md) §5) | Do guns feel good in our arena? Is switching to spell items fun, or does it want a button? Do the four starting sets play differently? Do pre-built guns feel distinct? Do the combo moves misfire (Leap on sneak + jump)? |
| M1c | **Physics slice (Sable):** Sable as a dependency, with a compat check against M1/M1b (GeckoLib renderers, Iron's Arms bullets vs sub-levels, HUD, `HitStop`, arena stash). `physics` module: bridge, registry, assembler, kinematic mover. Tool Use tool, physics Weight Cube, crates, barrels and physics damage. Three test rooms reached from playground buttons ([dev/PLAYGROUND.md](../dev/PLAYGROUND.md)): a Tool Use puzzle (stack + seesaw), a tool-free room (seesaw, swing set), and a combat arena with moving platforms and loose cover. GameTests for bounds and reset. **The spike must also answer what level building needs** (ROOM_KIT §13): can we set a body's mass, do players ride kinematic platforms smoothly enough for a lift, do walkers work on moving bodies, does buoyancy work | Is grabbing and throwing fun? Do fights on moving platforms feel fair? Is it stable with 2+ players? |
| M2a | **Level tools** ([ROOM_KIT.md](../ROOM_KIT.md) §12 steps 1–6). Canvas, bake, stamping. Sculpting toolkit and headless renders. The field spike: the Campus in grey, walkable from a playground button. Onboarding style and one finished showpiece room. Markers, controllers, reset, validator. Physics markers and `roomSim` | Is a level this big fun to cross and fight in? Is the showpiece the quality we want? |
| M2b | **First playable** ([FIRST_PLAYABLE.md](FIRST_PLAYABLE.md), ROOM_KIT §12 steps 7–11). Layer 1 on two maps (the Plateau and the Campus) with a pool of six wings, the run loop, big chest and movement upgrades, `requires` gating (ROOMS §4a), Pacer v0, a stand-in Guardian made of existing enemies. Alongside it: a first batch of items including the **Hookshot**, and loot tiers for the weapons we have | Do you want to run it again? Hub or open: which is more fun? How long does a layer really take? |
| M2c | **Finish Onboarding** (ROOM_KIT §12 step 12). Playtest fixes, alternate rooms, the agent harness proven by a second agent, minimap v0 (HUD slice 2), patch and note commands | Do repeat runs feel different? Do rooms from different agents feel like one game? |
| M3 | The rest of the first 20 items, shop, **Reroll Shrine**, statuses, the Onboarding Guardian (drops a Heart Container), Heart Pieces in secret chests. **Pacer v1** (loot rolls, elites, hall ambushes, profiles). More gun builds. HUD slices 3–4: minimap v1 (fog, markers, co-op reveal), tokens, pickup toast, party frames, Engagement bar, crosshair sprites | Do builds feel different? Does the Pacer keep fights tense without feeling unfair? |
| M4 | Voice + Director (wing choice, Pacer knobs, override barks) + memory + personas + fallbacks | Does Claude feel alive? What does a run cost? |
| M5 | Three more layer types, each with its own style, centre and at least four wings: the Server Farm first (open), then one hub and one more. The fake-out, the hijack pass as a bake variant (ROOM_KIT §8), the boss layer and Mecha Grok. Legal check on the parody before anything public (GAME_DESIGN §2.9) | Does the reveal land? Is a full run the right length? |
| M6 | The rest of the hub's rooms, challenges, unlocks, polish. More layer types and wings as content updates | Do you want another run? |

M1 comes before rooms on purpose: if combat is not fun in an empty arena, nothing else matters.

**Order from here (updated 2026-12-25):** M2a and M2b come next, because the user wants a single layer
to run through. What is left of M1b and M1c is done alongside, in the order the first playable needs it:
- `PlayerPush` and physics damage (M1c slice 1) with the Load Test wing;
- Hotfix, Patch, accessories and hearts (M1b slice 5) and Token Stream (slice 2) with the item and
  weapon work;
- the Tool Use tool and its wing after the first playable.
- Work that needs new models (the real Guardian, new enemies) waits until the user has Blockbench open.
- The user's first look is the grey Campus, before anything is detailed. Work goes on while it waits
  for that look (ROOM_KIT §1a).

**M1b progress** (code notes in [m1b/](../m1b/)):

| Slice | Status |
|---|---|
| 1. Iron's Arms dependency, bullet damage → pipeline, aim clamp, starter ammo, `ON_SHOT`/`ON_RELOAD`/`ON_EMPTY`, G gated on room clear, classes `duelist`/`gunslinger` (`engineer` removed with the Repeater) via `/killclaude arena <class>`, `/killclaude arena give guns\|ammo\|modifiers\|item`, armour → `DAMAGE_REDUCTION`, `combat/kit` → `combat/weapon` | **Done 2026-11-21, awaiting playtest** ([m1b/guns.md](../m1b/guns.md)) |
| 1a. Plan change 2026-11-30: lock the modifier screen in every zone (drop the "room clear" rule), remove `arena give modifiers` from play kits, first gun builds as baked modifier sets, rename class → starting set in code and commands | **Done 2026-11-30, awaiting playtest**: mixin lock, 30 builds, `run/kits/StartingSet` ([m1b/arsenal.md](../m1b/arsenal.md)) |
| 1b. The arsenal: action-item input path, Chakram, 2 grenades, 5 wands, 3 spellbooks, 4 scrolls, Blade combo feel (no pips) | **Done 2026-11-30, awaiting playtest** ([m1b/arsenal.md](../m1b/arsenal.md)) |
| 2. Token Stream (our first gun on the API, own art) | **Built 2026-12-25, awaiting playtest**, with 5 modifiers of ours, 10 more builds, weapon loot tiers and the Reroll Shrine. Art is a scripted placeholder ([m1b/arsenal.md](../m1b/arsenal.md) §2a, §2b, §12) |
| 3. Chakram (Chakram set) | Done in 1b |
| 4. Spark Wand, a spellbook, Pulse and Interrupt scrolls (Wand set; Interrupt in every starting set) | Done in 1b (more than planned) |
| 5. Hotfix, Patch, 3 accessories, Heart Container + Piece | **Done 2026-12-25, awaiting playtest**, with the Hookshot, 11 passives and Tokens ([m2b/items.md](../m2b/items.md)) |
| 6. Slam, Wall Kick, Leap + `arena grant` | — |

**M1c progress** (started early, 2026-11-30, because the user wanted to play with Sable):

| Slice | Status |
|---|---|
| 0. Sable dependency (2.0.6, NeoForge 21.1.266). `physics/SableBridge`: assemble, hinge to world, remove, add velocity, readout. Test props in the playground's physics yard (crate, iron block, 2x2x2, stack, beam, brick wall, hinged seesaw, Sable's jenga). GameTest `sableCrateFalls`. M1/M1b smoke test still passes with Sable installed | **Done 2026-11-30, awaiting playtest** ([dev/PLAYGROUND.md](../dev/PLAYGROUND.md), findings in [research/SABLE.md](../research/SABLE.md) §7) |
| 1. `PlayerPush`, physics damage (`PhysicsDamage`, kind `PHYSICS`) | **Done 2026-12-01, awaiting playtest.** GameTest `sableToolUse` |
| 2. Tool Use tool (`ToolUseItem`, `GrabController`): grab, hold, throw, shove | **Done 2026-12-01, awaiting playtest**: playground Physics console, **Tool Use** then **Crate** and **Targets**. GameTest `sableToolUse`, self-test `KC_SELFTEST_ONLY=physics`. Rules and numbers as built: COMBAT §2.7a |
| 3. `KinematicMover`, `PhysicsRegistry`, body mass override. Playground platform yard: shuttle, lift, turntable, cargo, Tokens on the shuttle, float test. The room kit's Sable questions answered, with GameTests `sableMassOverride`, `sablePlatformCarries`, `sableTurntableTurns`, `sableWalkerOnBody`, `sableBuoyancy` | **Done 2026-11-30 (ahead of 1 and 2), awaiting playtest** (answers in [research/SABLE.md](../research/SABLE.md) §7a) |
| 4. The three test rooms (Tool Use puzzle, tool-free room, lift arena with loose cover), as kit rooms on the Rooms console | **Done 2026-12-01 with ROOM_KIT step 5b, awaiting playtest**: `dev/phys_tool`, `dev/phys_push`, `dev/phys_arena` |

**M2b progress** (2026-12-25): layer 1 is playable from start to finish on both maps with all six wings, **built and
robot-tested, awaiting the first playtest**. What was built differently: [FIRST_PLAYABLE.md](FIRST_PLAYABLE.md) §8 and
ROOM_KIT §14. Left over: alternate rooms, tuning after the playtest.

**M2a progress** (started 2026-11-30, alongside M1b and M1c as planned; steps are ROOM_KIT §12,
and ROOM_KIT §0 lists exactly what exists):

| Step | Status |
|---|---|
| 1. Canvas, `.nbt` writer, datagen bake (`gradlew roomBake`), `/killclaude room load` | **Done 2026-11-30.** GameTest `roomSpecimenStamps` |
| 2. Onboarding kit v0 and the flat renders | **Done 2026-11-30.** The wall module follows the user's reference builds (ROOM_KIT §2c-1) |
| 3. Shell generator and the specimen room | **Done 2026-11-30. First look 2026-11-30:** the walls got a dark infill in the white frame, the props stand for now (ROOM_KIT §0) |
| 4. Photo mode, Nucleation spike | **Done 2026-11-30.** `gradlew roomShots` (`dev/RoomShots`). The spike is docs-only: [research/NUCLEATION.md](../research/NUCLEATION.md) |
| 5. Bespoke API and markers, metadata, validator, the M1 arena as a room | **Done 2026-11-30. Playtested 2026-11-30:** too big at 53 wide, now 47 |
| 5b. Physics pieces | **Done 2026-12-01, awaiting playtest.** Body, hinge and path markers, `rooms/def/Phys` (crate, weight, loose cover, lift, shuttle, seesaw), `physics/BodyAssembler`, reset on the review pad, the physics validator group, `gradlew roomSim` (GameTest `roomPhysicsSim`). What is and is not built: ROOM_KIT §5a "As built" |
| 6. Rough second kit and the collision rule | **Done 2026-11-30.** Workshop greybox (`rooms/kit/WorkshopKit`), `-Player`, `skins.png`, the re-skin check (`rooms/bake/Reskin`), GameTest `roomSkinsCollideAlike`. Awaiting the user's look at both skins: Rooms console |
| 7–8. Connectors, harness | Not started |

- **The Onboarding hall is handcrafted, not generated** (user, 2026-11-30; ROOM_KIT §6). Claude
  builds it in code in the main session, as a bespoke file without the shell generator; the user
  edits it in-game through patches. That is M2b work, and the patch commands move ahead of it.
- **Rooms will be written by cheaper Opus agents** once the kit, the validator and the wing briefs
  exist (user, 2026-11-30; ROOM_KIT §11).
- **The collision rule covers everything a player can reach** (user, 2026-11-30; ROOM_KIT §5), so
  a room's shape is the same in every skin and a kit only chooses materials and what sits behind
  glass. Shape choices roll on a seed without the layer type in it.
- **The Nucleation experiment is not to be run** (user, 2026-11-30).
- **Sable is a first-class priority** (user, 2026-12-01): physics should be used often and in many
  different ways, so physics support goes ahead of the rest of the room kit. Order from here:
  M1c slices 1 and 2 (done), then ROOM_KIT step 5b (physics pieces, body markers, `roomSim`) and
  M1c slice 4 (the three test rooms, as kit rooms) (both done 2026-12-01), then ROOM_KIT step 7.

