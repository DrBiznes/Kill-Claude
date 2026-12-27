# M1 — Test arena (`world` module)

> Everyday playtests now happen in the playground ([../dev/PLAYGROUND.md](../dev/PLAYGROUND.md)),
> which holds an open copy of this arena and runs these commands from buttons. This dimension and
> its stash stay for the smoke test. There are no survival worlds since 2026-12-27; read "survival state" below as the state you had in the hub.

Owner: arena agent. Code: `src/main/java/com/killclaude/world/`. Data:
`data/killclaude/dimension/arena.json`, `data/killclaude/dimension_type/arena.json`.

## What exists

| Class | Job |
|---|---|
| `ArenaModule` | Wiring (attachment registry on the mod bus, listeners and commands on the game bus) |
| `ArenaLayout` | All coordinates and sizes, `BUILD_VERSION`, spawn-ring maths, bounds test |
| `ArenaBuilder` | Stamps the arena; built version stored in `SavedData` `killclaude_arena` on the arena level |
| `ArenaStash` | NBT snapshot of a player's survival state (attachment `killclaude:arena_stash`) |
| `ArenaSession` | `enter` / `leave` / `restore`, kit hand-out |
| `ArenaSpawner` | Spawn by id, preset waves, clear |
| `ArenaEvents` | Exit-path listeners, death reset, toss block, out-of-bounds guard |
| `ArenaCommands` | `/killclaude` root + `arena` branch |

### Dimension `killclaude:arena`
- Flat generator with a single air layer in `minecraft:the_void`, `features: false`: completely empty,
  no structures, and the biome has no spawn entries, so **no vanilla mob ever spawns naturally**.
- Dimension type: `fixed_time: 6000` (permanent noon), skylight on, `ambient_light: 0.35`,
  `min_y 0`, `height 256`, overworld sky effects, beds/anchors off, no raids.
  The void biome has no precipitation, so weather is never visible.
- Game rules are global in vanilla, so none are changed. Nothing in the arena needs one.
- Adding the mod to an existing world adds the dimension on the next load (vanilla shows its
  "experimental settings" notice once).

### Arena geometry (`BUILD_VERSION = 1`)
The centre is the **block corner (0, 0)**, so everything mirrors exactly (block `b` mirrors to `-1 - b`).

| Thing | Value |
|---|---|
| Floor blocks | x, z in `-24..23` (48 × 48), block Y `64`, one flat layer |
| Standing Y | `65.0` |
| Centre / player spawn | `(0.0, 65.0, 0.0)`, yaw 0 (facing +Z) |
| Boundary wall | columns at x or z = `-25` and `24`; quartz bricks Y65, quartz Y66 (sea lantern every 6), barriers Y67..96 |
| Spawn ring | radius `16`, `16` slots every 22.5° starting at +X; grey ring line, sea lanterns at the slots |
| Overflow rings | radius `20` (same angles), then radius `13.5` (offset half a slot); unmarked |
| Centre mark | 2 × 2 sea lanterns, grey ring at radius 3 |
| Pillars | four 2 × 2 quartz pillars, 4 high, at blocks `6..7` on both axes (and mirrors) — about 9 blocks out |
| Low cover | four 4 × 1 walls, 1 high (jumpable), light-grey concrete: x `-2..1` at z `10` / `-11`, and z `-2..1` at x `10` / `-11` |
| Corner cover | four 2 × 2 blocks, 2 high (grey base, white glass top), at blocks `16..17` on both axes (and mirrors) |
| Floor pattern | 4 × 4 checker of white concrete / smooth quartz as a distance reference |

The wall is 2 blocks high but has barriers directly on top, so nothing can stand on or clear it.
Pillars are 4 high (double jump reaches about 2.5). If a player still ends up outside the walls,
below Y 60 or above Y 112, they are teleported to the arena spawn on the next tick.

Rebuild: bump `ArenaLayout.BUILD_VERSION`. The next entry (or `/killclaude arena rebuild`) clears
the old volume and stamps the new one.

## Commands (permission level 2)

```
/killclaude arena                         enter (executing player)
/killclaude arena enter [<players>]       enter, optional player selector
/killclaude arena leave [<players>]       leave, restore stash
/killclaude arena spawn token|cursor|spinner [<count 1..32>]
/killclaude arena wave [<n 1..4>]         no n: the wave after the last one, wrapping
/killclaude arena clear                   discard every KcEnemy / KcEnemyProjectile in the arena
/killclaude arena heal [<players>]        Combat.api().heal(player, maxHealth); food 20, saturation 5
/killclaude arena rebuild                 force re-stamp of the arena
/killclaude arena duelist|gunslinger|mage|thrower [<players>]   (M1b) enter as a class, or swap kit if inside
/killclaude arena give guns|ammo [n]|modifiers|item <item> [n]          (M1b) test loadouts, see ../m1b/guns.md
```

Waves: 1 = 6 Tokens; 2 = 2 Cursors + 4 Tokens; 3 = 1 Spinner + 4 Tokens; 4 = 1 Spinner + 2 Cursors + 6 Tokens.

Spawning: enemy types are looked up by id (`KcIds.TOKEN` …); an unregistered id gives a translated
error. Slots closer than 8 blocks (horizontal) to any non-spectator player are skipped; slots are
shuffled; enemies face the centre; `finalizeMobSpawn` runs with `MobSpawnType.COMMAND`. `spawn` and
`wave` need at least one player in the arena (so the chunks tick).

Other modules can add their own `/killclaude <x>` branches by registering another
`Commands.literal("killclaude")`; Brigadier merges them.

## Stash (CONTRACT design call 5)

`ArenaStash` holds: inventory (main, armour, offhand, selected slot), XP level/progress/total, health,
absorption, food data (level, saturation, exhaustion, timer), active effects, game mode, return
dimension + position + rotation. It is an `AttachmentType` with a codec and `copyOnDeath`.

**Invariant:** a player has the attachment exactly while their inventory is arena state.

Enter: close container (cursor stack and crafting grid go back into the inventory) → snapshot →
attach → clear inventory, effects, XP, reset food → adventure mode → teleport to arena spawn → kit
(Blade slot 0, Repeater slot 1, selected slot 0; unregistered items are skipped with a warning).
If the teleport is vetoed the snapshot is applied straight back.

Restore (`ArenaSession.restore`, the only way out): wipe cursor, crafting grid and inventory (arena
items are disposable) → teleport to the return position if still in the arena → load inventory,
strip any `killclaude:blade` / `killclaude:repeater`, XP, effects, game mode, food, absorption,
health clamped to `[1, max]` → remove the attachment. Health is applied again one tick later.
If the player cannot be moved out, the stash is kept and the kit handed back.

### Exit paths

| Route | Trigger | What happens |
|---|---|---|
| `/killclaude arena leave` | command | `restore`, teleport to saved position |
| Logout / kick / server stop | `PlayerLoggedOutEvent` (fires before the player file is written) | `restore` incl. teleport; the file on disk is the survival state |
| Crash while inside | `PlayerLoggedInEvent` (LOWEST) finds a stash | `restore` incl. teleport |
| Crash before any save after entering | — | player file still holds the pre-entry state and no stash; nothing to do |
| `/tp`, `/execute in`, portal, other mod | `PlayerChangedDimensionEvent` (LOWEST, after the combat core removed its max-health modifier) | `restore` in place; the player stays where they went |
| Real death + respawn (only if another mod un-cancels our death handling) | `PlayerRespawnEvent`; stash survives via `copyOnDeath` | `restore` in place |
| Anything else | `PlayerTickEvent` once a second: stash present but not in the arena | `restore` in place |
| Entering while inside | `enter` | refused, stash untouched |
| Entering with a stale stash outside | `enter` | `restore` first, then a fresh snapshot |

Why nothing is lost or duplicated:
- The stash and the cleared inventory live in the same player file, so a save holds both or neither.
- Real items are never dropped into the world: they move inventory → NBT → inventory.
- Tossing is cancelled in the arena (`ItemTossEvent`; the stack goes back into the inventory), kit
  item entities are refused by `EntityJoinLevelEvent` there, and kit items are stripped on restore.
- Anything picked up inside the arena is discarded on exit. That is intended: nothing in the arena is real.

Known gaps (accepted for M1):
- An operator who teleports straight into the arena without the command has no stash and keeps
  their survival inventory there. `/killclaude arena leave` sends them to the world spawn.
- Ender chest contents are not stashed (there is no ender chest in the arena).

## Death (design call 6)

`LivingDeathEvent` for a player in the arena is cancelled and health set to max immediately. At the
end of that server tick: all `KcEnemy` / `KcEnemyProjectile` are discarded, the player's effects are
cleared, they are teleported to the arena spawn and told `killclaude.arena.death`. The reset is
deferred to the end of the tick so no enemy is discarded in the middle of its own attack. `/kill`
inside the arena goes the same way. Enemy deaths are untouched.

## Notes for other modules
- Enemies: `finalizeSpawn` is called with `MobSpawnType.COMMAND`. Enemies must not despawn on
  Peaceful or when far from players (`removeWhenFarAway`), or the arena will look empty.
- Combat core: the saved health is restored at `EventPriority.LOWEST` of
  `PlayerChangedDimensionEvent` and once more a tick later, clamped to `getMaxHealth()`.

## Who may run the commands

Permission level 2, **or** the owner of a singleplayer world even with cheats off (director call after
the first playtest: the arena must be reachable from an ordinary survival world). On a dedicated
server it stays operator-only.
