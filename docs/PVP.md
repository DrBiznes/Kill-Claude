# PvP: Red Team

A place for players to fight each other, with its own small hub, maps, modes and kits. **Nothing here is built** except the ring it replaces (§2a).
Written 2026-12-31 from a talk with james. **Decided**, **Claude's call**, **Proposed** and **Open** mean what [README.md](README.md) says.

## 1. What it is

**Decided** (james, 2026-12-31):

- The ring on the main island goes. A building or portal there takes you to a **second, smaller hub** that holds everything PvP.
- **Small groups:** 4v4 at most, mostly 1v1 and 2v2.
- **Maps** are recreations of classic maps from other games (§5), renamed.
- **The main game's tools are part of it:** the Hookshot, Tool Use (the gravity gun) and Sable physics.
- **Kits are built for you,** at several strengths, from the basics to fully built. No loadout editor at launch.
- **Movement is switched separately from the kit,** each move on or off, Double Jump included.
- **No progression to speak of:** at most a small cosmetic reward, such as an outfit for a Subagent.
- Not a huge system, but well made and well defined.

**Built elsewhere, so not planned here** (james, 2026-12-31): spectating, and the new player limit. Both are being made in other chats.

**The one rule** (**Claude's call**): nothing done here changes co-op. No unlocks, no stats, no damage number of a run.

## 2. The place

**Proposed:** it is called **Red Team**. A boat from where the ring is now takes you to it, since the main hub already travels by water.

| In it | What for |
|---|---|
| **Match boards,** one for each mode | Stand by one to join a side. The host picks map, kit level and moves |
| **Kit wall** | Every kit, on stands, with what is in it |
| **Practice ring** | Try a kit and the moves on dummies or a friend |
| **Trophy board** | Wins by mode, last match |
| **The boat home** | Back to the main hub |

Small enough to walk across in ten seconds.

### 2a. What the old ring hands on

The ring (`world/hub/arena`, [HUB.md](HUB.md) §2d) already has: rounds, first to five, a scoreboard, health and kit handed back each round, and **one switch for who can hurt whom**
(`KitTargeting.duel`), which every attack of ours and the guns ask. The match code grows from it. james's lever, *Bring what you took at the range* (**Decided**, 2026-12-29), moves to the practice ring.

## 3. Modes

**Claude's call** on all of it, **Proposed** until james has picked. A match is one map, two sides, rounds.

| Mode | Sides | A round is won by | Match | When |
|---|---|---|---|---|
| **Duel** | 1v1, 2v2 | Putting the other side down | First to 5 | Launch |
| **Crate Fight** | 1v1, 2v2 | The same, with **only Tool Use:** the weapons are what lies about. Crates, barrels, kegs | First to 5 | Launch |
| **Deploy** (bomb defusal, for the Counter-Strike maps) | 2v2 | Attackers plant a deploy at the site and it goes live, or defenders are put down or roll it back | First to 7, sides swap after 6; at 6 to 6 one last round | Second |
| **Wool Rush** | 3v3, 4v4 | Carrying the other side's wool home. You come back after 8 s | First to 3 | Third, needs large maps |

**Kept as ideas:** Hookshot-only duels, gun game, king of the monument, and a **Draft Duel** (the loser of a round picks one of three items first), which waits because launch is built kits only.

**In every mode:** beaten in a round, you watch until the next one. Nobody drops or loses anything. A player who leaves ends the match, with no win for anyone.

### 3a. The main game in PvP

**Claude's call.** Each is something a **map** gives, the same to both sides, so it can be seen and fought over.

| Thing | In PvP |
|---|---|
| **Hookshot** | On maps with hook points, everyone has it. Against a player it pulls you to them, never them to you |
| **Tool Use** | Lies on a stand at a contested spot. Whoever holds it gives up their weapon hand |
| **Loose things** | Crates and barrels on every map; our weapons already push them (COMBAT §2.7b) |
| **Physics pieces** | At most one set piece a map: a swinging bridge, a falling stone, a lift |
| **Subagents** | Off. Their abilities were made for enemies |

## 4. Kits and moves

### 4a. Kit levels

Both sides choose from the **same level**; each player picks their own kit in it.

| Level | What is in a kit |
|---|---|
| **Starter** | The starting sets as they are: Blade, Revolver, Wand ([COMBAT](COMBAT_AND_ITEMS.md) §2.1) |
| **Mid-run** | A better weapon, and 4 to 6 passives that start a build |
| **Full build** | The best weapon for it, and a finished build with copies: starter, multipliers and payoff |

The first full builds are the ones the game already names (COMBAT §3a): **Bleed, Crit, Chain, Missiles, Burnout, Sniper, Brawler.** **Sky** is offered only when its moves are on.
Their exact items and copies are set when they are built. A kit is one entry in a list, so adding one is small work.

- **Every item in a kit is tested against a player first.** Many were made for crowds or for enemies, and may do nothing or far too much.
- **No movement item is in a kit** (§4b).
- Ammunition refills every round. One Hotfix drink a round. No Tokens, chests or hunger.

### 4b. Moves

**Decided** that they are switched one by one; the list and defaults are **Claude's call**. The host sets them for the match, the same for both sides.

| Move | Default | Note |
|---|---|---|
| Double Jump | On | Switching it off is new code: today everyone always has it |
| Slam, Wall Kick, Leap | Off | |
| Tail Call (keeps your speed) | Off | |
| Glider | Off | |

A map may rule a move out where it breaks the map (Leap and a double jump cross 20 blocks).

## 5. Maps

**Decided** (james, 2026-12-31): use recreations of other games' maps, renamed, as large Minecraft servers do. james counts this as fair use. Claude would not rely on that:
no lawyer has looked, and the likely cost is a takedown of the public repository or a build. The legal look already owed before anything public (ROADMAP §6) covers this too.

**Claude's call:**

- **A new name and our own signs and colours** on every map. No logos, textures or sounds from the other game.
- **Every map gets a row in [ASSETS-LICENSE.md](../ASSETS-LICENSE.md)** (*Other people's work*) before its files are pushed: builder, page, their terms.
- **Where a builder says no redistribution, we ask them first** or take another build. That is their work, apart from the game's.
- **A wanted map with no usable build** we build ourselves from its layout.

### 5a. What we have and what to look at

**Opened on 2026-12-31** and drawn from above from their block data. **Nobody has walked any of them in a game.**

| Maps | Where the files are | Saved in | Permission |
|---|---|---|---|
| **Call of Duty:** Kill House, Shipment, Shoot House, Nuketown, Wet Work, Terminal, Firing Range, Summit, Strike, Intersection, Bloc | Modrinth pack [TaCZ: Modern Warfare](https://modrinth.com/modpack/tacz-modern-warfare), which names Qiuye_ and Cube Horizon as the builders | 1.20.1 | The pack says CC BY 4.0. That is the pack author's label: **check the builders' own pages** |
| **Counter-Strike:** Dust II, Nuke, Vertigo, Office | Modrinth pack [Counter-Strike Two](https://modrinth.com/modpack/counter-strike-two), which names [_codre_](https://www.planetminecraft.com/member/_codre_/) as the builder | 1.20.1 | The pack says GPL-3.0. The same: **check the builder's page** |
| **Call of Duty:** Hijacked, Overflow (and Summit, Nuketown) | Modrinth pack [Call of Duty in MC](https://modrinth.com/modpack/call-of-duty-in-mc) | Not checked | Pack is all rights reserved. Builders' pages are linked from it |
| **Halo:** Blood Gulch as [Pickle Gulch](https://github.com/PickleDotJAR/Pickle-Gulch-playable-Halo-Blood-Gulch-Minecraft-PvP-map) | GitHub | 1.17.1 | Read: free to use, credit, a link and their unchanged files when shared on |

**First picks** (**Proposed**, from the pictures only): **Kill House** and **Shipment** for 1v1, **Wet Work** and **Nuketown** for 2v2, **Dust II** and **Nuke** for Deploy (cut to one site each), **Pickle Gulch** for Wool Rush.

**Still wanted,** on sites that turn away automated visitors, so a person has to look: [de_lake](https://www.planetminecraft.com/project/cs-go-de-lake-1-16-5/), [Mirage](https://www.planetminecraft.com/project/mirage-cs-go/), [Inferno](https://www.planetminecraft.com/project/inferno-map-from-cs-go/),
[Cache](https://www.planetminecraft.com/project/cachede_cache-counter-strike-global-offensive/), Halo's Lockout and The Pit ([tag](https://www.planetminecraft.com/projects/tag/halo/)), and small aim maps. [Dust II on CurseForge](https://www.curseforge.com/minecraft/worlds/dusttwo) forbids unauthorised redistribution.

### 5b. Getting a map in

1. Open the world in 1.21.1, which updates old blocks. Look at it: signs, command blocks and datapack parts come out.
2. Cut out the arena and save it as structure files. Old test rooms are already stamped from structure files (`rooms/RoomStamper`); whether that serves a map this size is **not checked**.
3. Mark spawns, sites, hook points, crates and bounds in a small data file beside it.
4. Fence it in: nothing leaves the map, nothing is broken or placed.

**Tools that turn game files into maps.** [mc2source](https://github.com/skywalk1411/mc2source) (MIT) has converters the other way too: Source `.vmf`, Halo: Combat Evolved (no later Halo) and
some Call of Duty formats to schematics. Its Halo and CoD readers say they are tested only on made-up files. [ObjToSchematic](https://github.com/LucasDower/ObjToSchematic) turns a 3D model into blocks.
**Claude's call:** don't convert from the games' own files. That copies the developer's map itself, a much plainer copy than a builder's version, and the result still needs rebuilding by hand to play well.

## 6. Balance

- **PvP has its own damage numbers.** Weapon damage in the main game is left alone (**Decided**, ROADMAP §1), so one table scales damage between players and nothing else reads it.
- **Health is Minecraft's 20** (**Claude's call**), everyone the same before items.
- **Target time to put someone down,** landing everything (**Proposed**): 3 to 5 s at Starter, 2 to 4 s at Full build. Never one hit.
- **Stuns, freezes and slows** last half as long on players, and can't be chained.
- **Spawns** are out of sight of each other, with 2 s before anyone can be hurt, as the ring does now.
- Tune by playing. Each round records who won, with what kit, how long it took and what did the damage.

## 7. Rewards

**Decided:** small and cosmetic only. **Proposed:** a *Red Team* outfit for Subagents (hat, scarf, back piece, [SUBAGENTS](SUBAGENTS.md) §5b), given after 10 matches played to the end,
won or lost, so friends don't have to trade wins. The trophy board counts wins. No ranks, levels or unlocked kits.

## 8. When, and in what order

james's order of 2026-12-29 puts the main game first. **Open:** whether PvP waits for it. Until james says, nothing here is built.

| Slice | What | Done when |
|---|---|---|
| 1 | Matches: teams, rounds, kit and move choice, PvP damage table. Played in the old ring | Two people finish a match |
| 2 | One map brought in by §5b, start to end | It plays in Duel, and we know what a map costs |
| 3 | Red Team, the boat, the kit wall. The ring goes | |
| 4 | Starter and Mid-run kits, then Full builds; Crate Fight | |
| 5 | Deploy, then Wool Rush | |

Each slice gets a playground button. A robot can check rounds and rules; only people can say whether it is fun or fair.

## 9. Open questions

| Question | Assumed meanwhile |
|---|---|
| Is **Red Team** the name, and a boat the way there? | Yes |
| Are **Duel and Crate Fight** the right two to open with? | Yes |
| Does PvP wait for the main game? | Yes |
| Does a lost connection pause a match instead of ending it? | It ends |
