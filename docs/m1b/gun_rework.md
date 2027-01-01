# The gun rework: how a gun of ours is made

For whoever builds one. The pool is in [arsenal.md](arsenal.md) §2.
**Decided** (james, 2026-12-31): the damage is good and stays. What is weak is how cool the guns are. About 40 in all, more of our own, weird and memorable, each with an identity, effects and a way to fire; low tiers grounded, Legendaries
that feel legendary; our models as good as Iron's Arms'; everything inside Iron's Arms' system. **Claude's call:** everything else on this page. Our guns are our own ideas, never another game's weapon.

## 1. One folder for one gun

A gun has an id (`full_stop`), a package (`fullstop`) and a class name (`FullStop`). These files are its own, and nothing else has to change:

| File | What |
|---|---|
| `src/main/java/com/killclaude/combat/gun/own/fullstop/FullStop.java` | The gun: extends `OwnGun`. Its profile, trick, look of a shot, hits and kills, sentence for the director |
| `.../fullstop/FullStopTuning.java` | Its numbers |
| `.../fullstop/FullStopGameTests.java` | What it does, tested. Batch `gun_full_stop` runs by itself |
| `.../fullstop/<Something>Shot.java` | What it shoots, if that isn't a bullet: extends `OwnShot` |
| `.../fullstop/client/FullStopClient.java` | Renderers of its shots, drawings the server asks for. Nothing outside `client` may touch it |
| `src/main/lang/en_us/guns/full_stop.json` | Name, `.desc`, `.lore`, its modifier's name and line, subtitles |
| `src/main/sounds/guns/full_stop.json` | What its sounds are made of |
| `art/scripts/guns/full_stop.py` | Writes model, textures and animations. Edit it, not what it writes |
| `src/main/resources/assets/killclaude/` `geo/item`, `animations/item`, `models/item`, `textures/item` `/full_stop*` | Written by the script |
| `.../killclaude/geo/gun/full_stop/`, `textures/gun/full_stop/` | Models and pictures of its shots and effects, written by the script |

**Don't touch** the lists (`OwnGuns`, `OwnGunClients`), the kit (`own/*.java`, `own/client/*.java`, `gun_kit.py`, `kit_sprites.py`), `GunBuilds`, `GunLadder`, `GunGlowLayer`, `gun_balance.csv`, `ShotModule`, `KcSounds` or another gun's folder.
Others work at the same time. If the kit lacks something, write it in your own folder and say so in your report.
Don't change a gun's id, its tier, its tags, or `modifier()`: saved games hold them. The name people see may change.

## 2. What a gun can do

In `OwnGun`, all with a comment in the code:

- `profile()`: magazine, slots, reload, fire mode, recoil, sounds of the reload. A modifier needs a slot: one for the trick, one for each of `extras()`.
- `shape(ShotComponentMap)`: the trick. Either `shoots(c, KIND)`, a shot of our own in place of the bullet, or effects on Iron's Arms' bullet (`ShotComponents.ON_SHOT`, `ON_HIT`, `POST_HIT_EFFECTS`, `PIERCING`, `RICOCHET`).
  `ShotMath` has what tricks need: `multiply`, `add`, `scaleDamage`, `secondary` (damage that isn't the bullet), `enemiesNear`, `grow`.
- `extras()`: Iron's Arms' modifiers built in (`GunMods`). When you replace one by an effect of your own, take it out; each brings its own look.
- `power()`: multiplies the bullet. The knob for §5.
- `dress(ShotProfile)`: flash, tracer and impact. The default is its tier's step (§3).
- `onHit`, `onKill`: on the server, after a hit of this gun landed. `hit.kind` tells the shot (`RANGED`) from its blast (`AREA`). Damage dealt in here answers here again: check the kind, or it never ends.
- `charge()`: how many steps its payoff takes (§4).
- `moves()`: it has a `living` animation. Every Legendary does.
- `init(gameBus)`: listeners. Clear any map on logout and on server stop.

A field `static final ShotKind<MyShot> KIND = ShotModule.kind("my_shot", MyShot::new)` and `static final ... SHOOT = sound("full_stop", "shoot")` register themselves. They stand **above** `GUN` in the class.
Entity ids: `<gun>_<what>`, so that no two are the same.

**A Common stays as simple as it is now.** Guns converted from a frame may fire quite differently, as long as §5 holds.

## 3. What a tier looks like

| | On the gun | A shot | A hit | Besides |
|---|---|---|---|---|
| **Common** | No glow at all, even where the texture has some | Iron's Arms' flash, yellow trail, a stock sound | Nothing of its own | One plain trait. Not dull: well made and a joke one gets |
| **Uncommon** | A small accent, dim and steady | Tracer in its colour | | One quirk one sees |
| **Rare** | A glow that builds with its charge or magazine | Its colour in the flash, a sound of its own | Its own impact, picture and sound | A state one can read off the gun. Shake up to a quarter |
| **Legendary** | Always our model, always moving, a glow that breathes and rises with its charge | Its own flash, projectile and sound | Its own impact, **and its own kill** | A big payoff that comes by itself every so many shots or hits. No new key. Shake up to half |

- `GunLadder` gives every gun its step, by tier and colour. The 21 on Iron's Arms' frames get their whole look from it (`pool(...)` in `GunBuilds`). `GunGlowLayer` does the model.
- **Colour.** Each gun has its own (`OwnGun.colour`). Teal is only a small accent now, or everything is grey and teal again.
- **It must stay readable.** Effects are at the muzzle, at the hit and behind the shooter's aim, never over the crosshair. Three people may have the same gun: nothing fills the room for longer than a second, except a Legendary's payoff.
- **Both views.** One plays from behind by default, and with V from one's own eyes. A tall or wide gun hides the right half of the screen there: keep the top near y 7 and the width within 6. Our guns are also drawn smaller in one's own eyes: a new one gets its number in `FIRST_PERSON` in `art/scripts/guns/gun_kit.py`.

## 4. The kit

Server (`combat/gun/own`), nothing in it hurts anybody:

| Call | Does |
|---|---|
| `GunSprite.of(gun, "bang", life, size)` | A picture of the gun's own, `textures/gun/<gun>/bang.png`: a square, or a strip of squares from top to bottom that plays once. No registration |
| `GunSprite.kit("impact", life, size)` | One every gun has, white, to be tinted: `flash`, `star`, `impact`, `ring`, `spark`, `puff`, `soft`, `beam` |
| `.tint(rgb)` `.growing(times)` `.glowing()` `.onFloor()` | Colour; size at the end; adds light instead of covering; lies down |
| `GunFx.show(level, sprite, at)`, `(…, count, spread, speed)`, `GunFx.fly(level, sprite, at, way)` | Shows it, to all |
| `GunFx.flash(sprites…)`, `GunFx.throwing(flash, sprite, count, speed)` | A muzzle flash of own pictures. In `dress`: `shot.components().set(ShotComponents.MUZZLE_FLASH, …)` |
| `GunLadder.tracer(shot, rgb)`, `.flash(shot, rgb)`, `.dress(shot, tier, rgb)` | The steps of the ladder one by one |
| `GunFx.sound(level, at, sound, volume, pitch)`, `GunFx.sound(shooter, …)` | For all, or only for the one who shoots |
| `GunFx.shake(shooter, tier(), part)` | Shakes the shooter's camera as far as the tier may |
| `GunFx.muzzle(shooter)` | Where a line starts. From the eyes it would fill the screen |
| `GunFx.tell(shooter, this, what, at, to, size, target)` | Calls `show` in the gun's client class, for everybody near. `what` is a number of your own |
| `Charge.add(shooter, this)` | One step to the payoff. **True: do it now**, the count is back at 0. The step before it sounds. `Charge.lose`, `Charge.part`, `Charge.set` |

What the charge shows needs no code: the glow rises, bones named `charge_1`, `charge_2`… light up one after the other (give them something glowing), and a texture `<gun>_charged.png` fades in over the gun.
`KcSounds.GUN_PAYOFF` is a sound for the payoff until yours is there.

Client (`combat/gun/own/client`), for the gun's own `client` folder:

| Class | For |
|---|---|
| `ModelShotRenderer` | A shot that is a small textured model: `draw(event, KIND, c -> new ModelShotRenderer<>(c, FullStop.GUN, "period", 1, 0))`. Extend it to move parts (`bend`) |
| `GunModel` | The same model anywhere one has a pose |
| `GunVisuals.add(at, life, drawing)` | A drawing in the world for some ticks: lines of light, a page, a web |
| `GunDraw` | `billboard`, `floor`, `ribbon` with `solid` or `lit` textures |

`lit` and `.glowing()` add light, so on a pale floor they turn white. What must keep its colour there gets a `solid` one under it. Big shapes that others use too: `combat/weapon/BigFx`.

## 5. The damage stays

`gun_balance_<id>` (in `GunBalanceGameTests`) really fires a gun, magazine after magazine, and compares it with `data/killclaude/dev/gun_balance.csv`, measured before the rework. Everything the target loses counts, whatever it comes from:

- **To one enemy alone:** within 5%. Four guns that roll dice have more room.
- **To two others beside it:** as little as you like, but at most 20% of the first number more than before.
- **How readily it sets items off:** within 15%. A shot counts by the fire rate, `secondary` damage counts half.

So **a new blast, burn, chain or payoff is paid for out of the hit itself.** A payoff every sixth shot that adds five shots' damage: `power()` goes down to 6/11 of what it was. The test knows `charge()` and fires until the payoff has come a whole number of times.
Change `power()` and the tuning, never the csv. If fire rate, magazine or reload change, only the sum has to come out the same.

## 6. Making and looking at a model

`python3 art/scripts/guns/<id>.py` writes everything; `gun_kit.py` says at its top how a gun is written. The bar is Iron's Arms' own guns: real materials, small parts, turned boxes, no empty flat sides.

- **Materials:** `metal`, `wood`, `plastic`, `rubber`, `cloth`, `paper` shade themselves, with worn edges and grain; `glow(rgb)` shines in any colour. `drawn(material, {"k": rgb}, east=(...))` draws on top. Plain colours are flat, and what our first eight guns still suffer from.
- **`detail=2`** in `save` gives a unit two pixels. With `fine=True` a drawing has a letter for each of them. More than 2 no longer looks like Minecraft. `size=256` if the texture is full.
- **Turned boxes:** two more entries in the box, `[x, y, z]` degrees and a pivot. Two boxes in one plane flicker: give one an inflate of 0.02.
- **Bones** that have to be there: `gun`, `grip`, `magazine`, and `sockets(...)`. Everything that moves by itself is a bone of its own.
- **Animations:** `idle`, `equip`, `fire`, `reload`, and `living` for what always moves. `living` moves only bones that `idle` leaves alone. `reload` lasts as long as the gun's `RELOAD_TICKS`. Code that hides a bone or lights it is in `client`.
- **Shots and pictures:** `save_shot(gun, name, bones)`, `save_sprite(gun, name, frames)`; `letters(rows, colours)` makes a picture from a drawing.

Look at it without the game: `python3 art/scripts/gun_preview.py -o out.png full_stop full_stop/period`. Iron's Arms' own beside it: `<their>.geo.json=<their>.png`. It shows no hands, no glow, no animation.

In the game, on a machine without a display (`docs/dev/CLOUD.md`):

```bash
KC_GUNS=full_stop KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=own_guns scripts/cloud-client.sh
```

About a minute. It fires at a crowd, reloads, then fires seen from in front and from behind, a picture every tick or two in `run/screenshots/`. Look at the flash, at a hit, and at how much of the screen the gun hides.
In the playground: GUNS and RARE GUNS have every gun, GUN TIERS gives a whole tier at once and charges the one you hold.

## 7. Before you hand over

```bash
./gradlew runGameTestServer -Ptests=gun_balance_full_stop,own_gun_full_stop,FullStopGameTests,ItemTextGameTests,SoundGameTests
```

`own_gun_<id>` checks that nothing is missing. If your `.desc` has numbers, `GunTests.says` checks them. Change `fact()` when the gun does something else now; it is what the live director knows.
Say what you saw in pictures and what nobody has heard or played.

**The ten that came from a frame,** built 2026-12-31 and not yet played. Flame War, Packet Storm, Cold Cache, Spray and Pray and Hot Take still shoot real Iron's Arms bullets, slowed to a fifth of their speed, with a flying model over each (`own/BulletCostume`).

| Gun | What it is |
|---|---|
| Edge Case, Legendary | A brass briefcase that unfolds into a gun. Dice bounce and leave lines of light, and the web snaps shut |
| Long Context, Legendary | A lance fed by a paper scroll. It grows a segment for every enemy it goes through |
| Full Stop, Rare | A typewriter rifle. Three keys clack, the fourth slams a giant period |
| Breaking Change, Rare | A shotgun that cracks in half with each blast and snaps back together. It keeps its jump |
| Garbage Collector, Rare | A vacuum bin that sucks enemies in and spits out a pressed cube |
| Flame War, Rare | Two megaphones that shout burning speech bubbles |
| Packet Storm, Rare | A mail slot that fires a blizzard of crackling envelopes |
| Cold Cache, Uncommon | A mini-fridge pistol that fires ice cubes |
| Spray and Pray, Uncommon | A lawn sprinkler on a stock |
| Hot Take, Common | A toaster that fires toast |

The other eight, Token Stream to Uplink, keep what they do and get better models and effects. The Legendaries get a last pass in Blockbench ([../ENEMIES.md](../ENEMIES.md) §8).
