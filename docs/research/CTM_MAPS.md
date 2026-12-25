# Research: CTM maps as inspiration (2026-11-16)

Direction from the user: Kill Claude should feel **vanilla-plus**, Minecraft with more rather than a
different game, and take inspiration from classic and modern **Complete the Monument (CTM)** maps.

## 1. What a CTM is

**Classic** (the genre started with Vechs' *Super Hostile* series):
- Collect a set of objectives, traditionally the 16 wool colours.
- Each objective is found in its own area. You bring them back to a **Victory Monument** and place
  them in its slots.
- Played in survival, no cheats, with a few map-specific rules posted at the start.
- Typical features (from community knowledge; not every map does all of them):
  - spawner-heavy hostile areas;
  - branching areas reached from a central hub;
  - loot chests hidden off the main path, so exploring pays for your gear;
  - traps;
  - signs that carry the hints and the jokes;
  - the player bridging, pillaring and digging their own route.

**Modern:**
- Objectives aren't always wool, and the monument isn't always a physical structure.
- Maps lean into action-adventure: custom gear, custom enemies, datapack mechanics, written-book lore.
- Some are roguelites already:
  - *Roguefire CTM* is pitched as a deckbuilder roguelite CTM with 60+ cards and 280+ custom items.
  - *The Fractured Sky* is listed as a roguelike CTM with quests.
  - *The Escher Dimension* is a procedurally generated CTM shipped as a datapack.
- Size ranges from 16-objective hard maps to long runs like *Apiary CTM* (28 objectives, 10+ hours).

## 2. What we take

| CTM convention | Kill Claude version | Doc |
|---|---|---|
| Victory Monument with wool slots | **The Monument.** Each layer's central hall has one. Wools come from the ends of wings, and two wake the Guardian. The Lobby monument has a slot per wing type. The fake-out adds more slots (updated 2026-11-30) | GAME_DESIGN §2.3a |
| Optional objectives and gems | **Bonus objectives:** 1–2 hidden per layer. They never gate the win; they unlock challenges and Logbook entries | ROOMS §7 |
| Big branching areas | **A centre and wings:** every layer has a massive centre with wings branching off it, each ending in a wool. Since 2026-12-25 some layers are open fields whose branches are large buildings and cave mouths | ROOMS §2 |
| Spawner-heavy halls | **Spawner Hall:** a combat variant whose enemies come from breakable spawner constructs until you destroy them, instead of from waves | ROOMS §6 |
| Hidden loot chests | Vanilla chests tucked into normal rooms, not only Treasure rooms | ROOMS §6 |
| Signs for hints and jokes; modern written-book lore | Claude's signs and books: authored text Claude can rephrase, plus Claude's "rules" sign at the Gate | GAME_DESIGN §2.2, AI doc |
| Survival inventory, vanilla gear | **Full vanilla inventory in runs**, vanilla HUD, vanilla chests and items next to ours | COMBAT §2, TECH §4 |
| Players building their own route | **Build Kit** tool and the Construction puzzle family: break marked blocks, build a route on marked surfaces. Free building stays off | COMBAT §2.7, ROOMS §5 |
| Food, armour, survival pressure | Vanilla hunger on, armour slots used, healing items instead of potions, accessories carried in the inventory | COMBAT §2.9 |

## 3. What we don't take

- **Racing between players.** We're co-op, and loot is per-player.
- **Endless open worlds.** Open layers (2026-12-25) are one authored field about 256 blocks across that
  you can see from end to end. Everything is still hand-designed; runs shuffle what is open.
- **Unfair one-shot traps.** Rule 1 of combat (telegraphs) applies to traps too.

## Sources

- [What is a CTM? (orian34)](https://orian34.github.io/travelogues/posts/ctm)
- [Minecraft Maps CTM list for 1.21](https://www.minecraftmaps.com/ctm-maps-1-21)
- [Sportskeeda, best CTM maps 2025](https://sportskeeda.com/minecraft/best-minecraft-ctm-maps-2025)
- [Apiary CTM (CurseForge)](https://www.curseforge.com/minecraft/worlds/apiary-ctm)
- CTM Repository: ctmrepository.com (the community archive)

Map details above come from listing pages. None of the maps have been played for this note. Playing
one classic Super Hostile map and one modern datapack CTM would be worth an evening before Layer 1
rooms are built.
