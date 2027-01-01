# A melee weapon of its own files, and how its effects look

Twenty-six of the forty melee weapons, all those made or made anew since the kit (2026-12-31), live in files of their own. Nothing else is edited to add one: it is found by
itself and gets its item, its place in the loot, its line for the director, its playground button, its unlock and its
tests. The rules of the chain and the skill are those of [arsenal.md](arsenal.md) §4c.
The other fourteen are the Blade, Reply All and the twelve in `MeleeModule` (arsenal §4c).

## The files

| File | What is in it |
|---|---|
| `combat/melee/weapons/<Name>.java` | A `MeleeWeapon` marked `@KitWeapon`: id, tier, family, chain, skill, tags, the director's sentence, numbers, drawings, aura, unlock. More classes beside it in `weapons/<id>/` if it grows |
| `art/items/melee/<id>.py` | Its model, drawn in pixels (arsenal §3a). `from _shared import ...`; run it from the repo root |
| `src/main/lang/en_us/melee/<id>.json` | `item.killclaude.<id>`, `.desc` (110 letters at most), `.more`, for a Legendary `.big` and `killclaude.achievement.<id>` |
| `dev/melee/<Name>GameTests.java` | Its own rules, on a `MeleeBench` |

`Semicolon` is the one to copy. `numbers()` holds, for every text with numbers in it, the numbers the code uses, in the
order the text says them.

## What the kit gives

- `Fx` (server): slashes, thrusts, rings, bursts of pixels, pillars, spikes, cracks, lightning, beams, chains, circling
  blades, flying things, drawings (on the floor, facing the camera, or standing as tall as a tower and falling), a
  storm over a circle and a darkening of the screen's edges. All of it is drawn in hard pixels and flat colours.
  Also a great tree of blocks, roots that crawl and break out as spikes, and falling leaves (`kit/client/TreeFx`), jointed phantom hands
  (`Fx.hand`, `PhantomHand`), whip lashes (`Fx.lash`, `LashFx`) and tumbling chunks of the floor's own blocks (`Fx.rubble`, `RubbleFx`).
- `Palette`: three flat colours, light to dark. Never enemy orange, never parry purple.
- `Kit` (server): who is around or in a line, where the player aims, a blow of the skill, pull, launch, stun. A boss is
  never held, thrown or dragged, and nobody can be stunned again at once.
- `Lingering`: what stays after the swing. It ends by itself when the player dies, leaves, changes level or leaves the
  fight. Every tick checks `body`; `end` always runs.
- `drawsSwing`: a weapon draws a hit of its chain itself, in place of the crescent or thrust, as the whips do.
- `pair` (worn on both fists) and `twin` (a second model, `<id>_off`): a second one in the other hand while that is empty.
- `Guard`: held up, it takes blows from the front first (Bit Shift). Lower it in `Special.end`.
- `skillDealsDamage`: false for a skill that only guards or helps, so the tests don't ask damage of it.
- `Move`: what hands and body do. `CAST` holds the weapon up, `PLANT` drives it into the floor, `WHIRL` turns once round.

## Rules

- **Damage.** On one enemy, everything that ordinary swings do, magic and burning included, is within a tenth of the
  tier's number a second: 40, 46, 54, 64 (`TierPower`). `KitWeaponGameTests` measures it.
- **Clean up.** Whatever a skill does to the player is undone in `Special.end`, or in a `Lingering`'s `end`.
- **The server decides.** An effect only shows.
- **Effects** are never a plain filled circle or outline on the floor: that is an enemy's warning (COMBAT §1). They never
  fill the middle of the view in first person.
- **A Common swing is one drawing, as the game's own sweep attack is** (**Decided**, james, 2027-01-01: the crescents of blocks were distracting). White pixels over
  two greys, no bursts, cracks or chips on an ordinary hit: only crumbs where it comes down on the floor. The shapes are in `kit/Swipe`, one for each kind of weapon,
  picked by family or by `MeleeWeapon.swipe()`; the frames are drawn by `art/fx/swipe_atlas.py`. Skills that cut use `Fx.swipe` too. The whip draws its cable as before.
- **Uncommon effects are flat pixel sprites too**, in the weapon's three colours, with the same shapes, reach and timing as before. A weapon calls
  `kit/UncommonFx` in place of `Fx`; `kit/client/UncommonFxClient` draws it, from sprites made by `art/fx/uncommon_atlas.py`. Flung rubble is still real blocks.
- **Rare effects are flat pixel art too** (**Decided**, james, 2027-01-01): same shapes, timing, reach and colours, drawn as animated sprites in the palette's three
  tones. A Rare weapon sends its effects through `kit/RareFx` instead of `Fx`; `kit/client/RareFxClient` draws them, from `art/fx/rare_atlas.py`.
- **A Legendary keeps its spectacle, drawn the same way:** flat animated sprites in the weapon's three colours, no blocks or bands. Its effects go through
  `kit/LegendaryFx` (the shapes and numbers of `Fx`), drawn by `kit/client/LegendarySprites` and `LegendaryFxClient`; the frames by `art/fx/legendary_atlas.py`.
- **A higher tier looks and plays grander.** Common: clean technique, no magic, `Palette.STEEL`. Uncommon: one trick and
  a small effect. Rare: a status of `combat/status` that builds feed on, magic seen on the blade (`aura()`), a skill one
  can see. Legendary: a skill that changes the whole arena, and magic on ordinary swings too.

## Seeing it

```bash
KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=melee_fx KC_HELD=semicolon scripts/cloud-client.sh
```

Named pictures (`run/screenshots/kc_fx_<id>_<behind|eyes>_<swing1..3|skill4..30>.png`) of its swings and skill, from
behind and from your own eyes. In the playground: the pages BLADES (one a tier), and WEAPON TRIALS → What I hold.

## The forty

Families: swords, heavy, spears, polearms, daggers, fists, whips.

| Family | Common | Uncommon | Rare | Legendary |
|---|---|---|---|---|
| Swords | Blade, Backslash, **Bit Shift** | Tab and Shift, **Merge Conflict** | **Backdraft** | Zero Latency |
| Heavy | Brute Force, **LGTM**, **Mechanical Keyboard** | Force Quit, **Kill Switch**, **Return Statement** | Legacy Code, Ban Hammer | Singularity |
| Spears | Pointer | Ping, **Breakpoint** | **Absolute Zero** | Hard Fork |
| Polearms | Git Pull, **Heap Dump** | **Counterweight** | Cron Job, **Five Nines** | Reply All, **Main Branch** |
| Daggers | **Semicolon** | **Off By One** | **Paper Cut** | **Split Brain** |
| Fists | **Knuckle Sandwich** | **Two Factor** | **High Voltage** | **God Object** |
| Whips | **Patch Cable** | **Tether** | Daisy Chain, **Observer** | |

Bold ones are new. 12 Common, 11 Uncommon, 10 Rare, 7 Legendary.
