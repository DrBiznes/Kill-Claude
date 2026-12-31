# Utility items

Used up when they work, one job each, and the thing you lean on because weapons are rare. These ten replace the grenades, the scrolls and the spellbooks, which are gone.

**Decided** (james, 2026-12-31): the old utilities and every tome are deleted; about ten utilities, all worth popping; scrolls are no longer a category; utilities have tiers and scale late into a run. He locked this roster.
**Claude's call:** everything under "Numbers and calls", the supply rules in §3 and the stack sizes. All of it can be changed.

## 1. The roster

| Item | Id | Tier | What it does |
|---|---|---|---|
| **Stop Button** | `stop_button` | Common | Every enemy shot in the room is gone and enemies near you are pushed back. No damage. In every starting set |
| **Logic Bomb** | `logic_bomb` | Common | LMB throws a charge that sticks. RMB sets off all of yours |
| **Honeypot** | `honeypot` | Common | A thrown decoy that draws enemies, then blows up |
| **Grep** | `grep` | Common | A pulse that shows enemies, chests and secrets through walls |
| **Thermal Paste** | `thermal_paste` | Uncommon | A puddle that spreads, slows and burns |
| **Launch Pad** | `launch_pad` | Uncommon | A pad that flings you and enemies into the air, only while a fight is on |
| **Safe Mode** | `safe_mode` | Uncommon | A dome that enemy shots can't enter. Yours go out |
| **Push to Prod** | `push_to_prod` | Rare | Mark a spot and a server rack crashes onto it, then stays briefly as a loose object |
| **Free Trial** | `free_trial` | Rare | A Legendary melee weapon or wand, at random, in the slot you used, for 10 s |
| **sudo** | `sudo` | Legendary | 8 s with no reloading and no waiting for wand big spells or melee specials |

**Not built:** Breakpoint (set a marker, snap back to it).

## 2. Rules for all of them

- **One fixed tier each.** There is no stronger copy of the same item.
- **Damage grows as enemy health does** (`UtilityPower.damage`, which is `Economy.health(difficulty)`), so a Common is still worth popping on layer 3. Damage below is as on layer 1.
- **Stack sizes:** Common 5, Uncommon 4, Rare 3, Legendary 2.
- **Used up only when it did its job.** A press with nothing to do costs nothing and clicks. Half a second between two of the same item.
- They sit in the hotbar (`ItemKind.UTILITY`), and the name is in the tier's colour.

## 3. Where they come from

- **A starting set** holds one Stop Button. **At the start of each layer** whoever has none is given one; it is never a second. With a full hotbar it lies at their feet, for them only. Leaving and going on from a save gives no other.
- **A branch's supply chest** holds two utility rolls for each player, at the layer's grade (layer 1 grade 1, layer 3 and later grade 3), tier first and then weight. On layer 1 about 8 in 10 are Common, on layer 2 about half, on layer 3 about 2 in 10.
- **An elite enemy** drops one a time in four, at the layer's grade, for whoever picks it up.
- **The director** sees what each player carries, what they find in chests and what they use up. **Not built:** handing one out himself.
- **The stats** count utilities got (`got`) and used (`utilities`), by id.

## 4. Numbers and calls (Claude's call)

| Item | Numbers | Calls made in the building |
|---|---|---|
| Stop Button | Shots up to 40 blocks, shove up to 7 | No shove on bosses or through walls. It throws loose things too, and that counts as doing its job |
| Logic Bomb | 35 damage, 3.5 radius (60% at the edge), fizzles after 60 s (blinks the last 5), 10 out at most | Sticks to floors, walls and enemies. The last throw leaves a detonator in the slot |
| Honeypot | 45 damage, 4.5 radius (half at the edge), bursts after 5 s, lures from 16 blocks | Bosses don't fall for it. It soaks up the enemy shots that reach it |
| Grep | 15 s; enemies within 64, chests and secrets within 96 | Red enemy, gold chest, green hidden chest, teal secret (orange and purple are shots). One at a time. Nothing to find costs nothing |
| Thermal Paste | 8 s; spreads from 1 to 4 radius in 2 s; 45% slow; burns 8 a second for 3 s | Players are not hurt or slowed |
| Launch Pad | Thrown up to 10 blocks, lies 12 s, 2 out each; players go up about 6 blocks, light enemies about 4 | In a run only while a fight is on within 32 blocks, so it skips no puzzle. The landing costs nothing |
| Safe Mode | 4 radius, 7 s (blinks the last 1.5) | Stops enemy shots only: bodies, blades and boss attacks go through |
| Push to Prod | 30 damage, marks up to 24 blocks, warns 1.2 s, the rack stays 6 s | Needs room above. Pushes players aside unhurt. The rack presses no plate |
| Free Trial | 10 s | One at a time. The loan can't be moved, kept or saved, and every way out of the run takes it back |
| sudo | 8 s | Covers melee specials as well as wands and guns. A magazine that is full when it ends stays full |

## 5. In code

`com.killclaude.utility`: `UtilityModule` registers all ten, `UtilityItem` is what they share, `UtilityPower` scales damage. Each item has a subpackage (class, client hook, its own `*GameTests`), a lang file (`src/main/lang/en_us/utility_<id>.json`) and an icon script (`art/items/utility/<id>.py`).
Supply is `LootRolls.supply` (chests), `Pacer.killed` (elites) and `Run.topUp` (the Stop Button); tests in `dev/SupplyGameTests`.
The playground's page **UTILITIES** gives a full slot of each.
