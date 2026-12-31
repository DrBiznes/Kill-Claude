# Utility items

Used up when they work, one job each, and the thing you lean on because weapons are rare. The ten below replace the grenades, the scrolls and the spellbooks, which are gone.

**Decided** (james, 2026-12-31): the old utilities and every tome are deleted; about ten utilities, all worth popping; scrolls are no longer a category; utilities have tiers and scale late into a run. He locked this roster.
**Claude's call:** the numbers, stack sizes, the elite drop rate, Launch Pad only in a fight, which weapon the Free Trial lends, that sudo also covers melee specials.

## 1. The roster

| Item | Id | Tier | What it does |
|---|---|---|---|
| **Stop Button** | `stop_button` | Common | Every enemy shot in the room is gone and enemies near you are pushed back. No damage. In every starting set |
| **Logic Bomb** | `logic_bomb` | Common | LMB throws a charge that sticks. RMB sets off all of yours |
| **Honeypot** | `honeypot` | Common | A thrown decoy that draws enemies, then blows up |
| **Grep** | `grep` | Common | A pulse that shows chests, secrets and hidden enemies through walls |
| **Thermal Paste** | `thermal_paste` | Uncommon | A puddle that spreads, slows and burns |
| **Launch Pad** | `launch_pad` | Uncommon | A pad that flings you and enemies into the air. Only while a fight is on, so it skips no puzzle |
| **Safe Mode** | `safe_mode` | Uncommon | A dome that enemy shots can't enter. Yours go out |
| **Push to Prod** | `push_to_prod` | Rare | Mark a spot and a server rack crashes onto it, then stays briefly as a loose object |
| **Free Trial** | `free_trial` | Rare | A Legendary melee weapon or wand, at random, in the slot you used, for 10 s. Gone on every way out of the run |
| **sudo** | `sudo` | Legendary | 8 s with no reloading and no waiting for wand big spells or melee specials |

**Not built:** Breakpoint (set a marker, snap back to it).

Today only the Stop Button does anything; the other nine are stubs that are not used up.

## 2. Rules for all of them

- **One fixed tier each.** There is no stronger copy of the same item.
- **Damage grows as enemy health does** (`UtilityPower.damage`, which is `Economy.health(difficulty)`), so a Common is still worth popping on layer 3.
- **Stack sizes:** Common 5, Uncommon 4, Rare 3, Legendary 2.
- **Used up only when it did its job.** A press with nothing to do costs nothing and clicks.
- They sit in the hotbar (`ItemKind.UTILITY`), and the name is in the tier's colour.

## 3. Where they come from

- **In a starting set:** one Stop Button.
- **A branch's supply chests:** one utility each, rolled by tier and then weight (`LootRolls.Kind.UTILITY`).

**Still to build (the supply plan):**
- Supply chests roll at the run's real grade (today always grade 1) and give two utility rolls.
- Elite enemies drop a utility about one time in four.
- At the start of each layer everyone is topped up to one Stop Button.
- The director sees what each player carries and can hand utilities out.

## 4. In code

`com.killclaude.utility`: `UtilityModule` registers all ten, `UtilityItem` is what they share, `UtilityPower` scales damage. Each item has a subpackage (class, client hook, its own `*GameTests`), a lang file (`src/main/lang/en_us/utility_<id>.json`) and an icon script (`art/items/utility/<id>.py`).
The playground's page **UTILITIES** gives a full slot of each.
