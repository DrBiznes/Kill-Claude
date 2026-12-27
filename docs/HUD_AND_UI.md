# HUD and UI (v0.3, direction only)

Status: **planning / prototyping.** The M1 HUD ([m1/hud.md](m1/hud.md)) is still in code. v0.3 replaces
its look; the code follows in small playtest slices (§5).

## 1. Direction

Decided 2026-11-16 (v0.2), revised the same day after playtest feedback (v0.3). The feedback was that
the M1 HUD **doesn't feel like Minecraft**: the flat custom health bar and boxes clash with the vanilla
hotbar and font.

1. **Vanilla HUD, plus a few additions that look vanilla.**
   - The vanilla **hearts, food, armour and air** stay, in their vanilla spots. Hearts come back too:
     combat drops to vanilla 20 HP and grows with heart containers ([COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.10).
     The custom 100-HP bar is retired.
   - The hotbar, item cooldown sweep, item bars, stack counts, selected-item name, chat, effects,
     titles and boss bar all stay.
   - We still hide XP in combat zones. It means nothing in a run, and we won't make it a mechanic:
     heart containers are the only levelling and Tokens the only currency (COMBAT §2.10). Its slot
     holds the **locator bar** (§2a).
2. **Vanilla-native art for everything we add.** Use vanilla GUI sprites (or ones drawn in their style),
   the vanilla pixel font with its shadow, and grey inventory-style panels with the bevelled
   light/dark edge. No flat colour rectangles, no custom fonts. If a widget would look out of place
   next to the hotbar, it's wrong.
3. **Let items carry their own state on the hotbar.** There are no ability slots or extra
   cooldown boxes: we have no combat keys, only items and input combos (COMBAT §2, §2.5).
   - weapon cooldown (Blade rising slash) = vanilla item cooldown sweep;
   - wand cooldown = vanilla item cooldown sweep;
   - spellbook charges = item bar;
   - scrolls (including Interrupts) = stack count;
   - offhand shield charge = item bar;
   - gun magazine = Iron's Arms' ammo HUD.
4. **The centre belongs to the fight.** Only crosshair widgets go near it: Iron's Arms' reload and
   spread crosshair, our charge bar and combo pips. They get redrawn as small vanilla-style
   sprites in the manner of the attack indicator. **Movement does not go there** (decided
   2026-11-30, user): it lives with the items, in the mobility strip beside the hotbar (§2b).
5. **Colour language is reserved.** No orange, blue, purple or white floor-outline look for
   decoration. Player things are teal; warnings are red.
6. **Scales with GUI scale; positions configurable** client-side.
7. **Combat zones only.** Outside a zone the vanilla HUD is untouched.

## 2. Screen layout

```
+------------------------------------------------------------------------------+
| [party frames]            [ boss / Guardian bar ]           [effects]  .----.|
| (co-op only)              [ Engagement / Patience ]                    |map ||
|                                                                        '----'|
|                          [ pickup card, ~2 s ]                               |
|                                                                              |
|                                   +                                         |
|                                 pips                                        |
|                                                                              |
|                     [ Iron's Arms ammo ]                                    |
|               ♥♥♥♥♥♥♥♥♥♥  (rows grow)  24  ▒▒▒▒▒▒▒▒▒▒ food                 |
|               armour                              air                       |
|               [=====☻=========▣========]  locator bar (XP bar slot)        |
|     tokens    [ vanilla hotbar ]  [^^][|↗][↓][⌒]  mobility strip          |
+------------------------------------------------------------------------------+
```

| Addition | Shows | Where | Look |
|---|---|---|---|
| Hearts, food, armour, air | Vanilla | Vanilla | Vanilla |
| Ammo | Iron's Arms `ammo_hud` | Its default. With more heart rows it may collide, so check at 3 rows | Iron's Arms |
| Tokens | Currency | Left of the hotbar, where the offhand slot sits for right-handed players | Token item icon + count, drawn like a stack count. **Built 2026-12-25** (`items/client/ItemHud`), hidden outside combat zones |
| Hookshot aim | Whether the hook would catch what you look at | Around the crosshair, only while holding the Hookshot | Small brackets. Built 2026-12-25 |
| Pickup card | Name + one-line flavour, "Synergy!" | Top centre, ~2 s | Toast-style panel (the advancement toast frame) |
| Engagement / Patience | The difficulty clock | Under the boss bar | Vanilla boss-bar sprite style, thin |
| Party frames | Teammates' head, hearts, downed/ghost state | Top-left (co-op only) | Player head + mini heart row |
| Guardian / boss bar | Name + HP | Vanilla boss-bar slot | Vanilla boss bar |
| Minimap | §3 | Top-right, **below the vanilla effect icons** | Map-item-style frame |
| Locator bar | Teammates and up to 2 objectives, by direction | The vanilla XP bar's slot | §2a |
| Mobility strip | Double Jump, Wall Kick, Slam, Leap | Right of the hotbar | §2b |

## 2a. Locator bar (decided 2026-11-30)

The XP bar's slot holds a locator bar, after the one vanilla added in 1.21.6. We are on 1.21.1, so
it is ours (`client/hud/LocatorBar`, fed by `run/Locator`). The minimap answers "where am I"; the
locator answers "which way do I turn".

**What it shows.**
- **Teammates:** every other player in the zone, as their face with a teal border. A downed
  teammate's border blinks red and draws on top of everything else: in co-op, "where do I go to revive"
  matters more than anything else on the bar.
- **Objectives:** at most **2** at once, the nearest. Icons: Guardian door (red skull), big chest,
  exit. The run or layout code adds them once the party knows about them (door seen, chest found);
  the locator never reveals what the map hasn't.
- Nothing to show → the bar is hidden. Solo with no objectives, the slot is empty.

**How to read it.**
- The bar spans **60° either side** of where you look; the centre notch is straight ahead.
- Further round than that, a marker **pins to the bar's end** with a pointer, so you know which way to
  turn. Behind you still reads as "turn left" or "turn right".
- **Up/down arrow** when the target is more than 20° above or below and 3+ blocks off level.
- Markers more than 48 blocks away are dimmed.
- **Distance in the level number's place.** Look straight at a marker (within 6 px of the centre) and
  its distance in blocks shows where the XP level number goes, in the vanilla outlined number style:
  teal for a teammate, red for a downed one or the Guardian, white otherwise. It's only a number,
  because that slot is narrow between the hearts and the food.

**Data.** The server sends the list every 4 ticks while it isn't empty (`LocatorPayload`), then
one empty update. Teammates the client has loaded are drawn at their smooth client position.

## 2b. Mobility strip (decided 2026-11-30)

Movement state sits beside the items, not at the crosshair (user call): a row of 22×22 slots drawn
in the hotbar's style (black edge, grey bevel, dark see-through well), level with the hotbar and
4 px to its right. For a left-handed player holding an offhand item, the strip
moves past the offhand slot.

**Slots, fixed order** so nothing shifts: Double Jump (always), then Wall Kick, Slam and Leap once
owned. Each slot has three looks:

| Look | Meaning |
|---|---|
| **Ready**: bright icon, teal frame, a 160 ms pop as it turns ready | Your input would do it *right now* |
| **Idle**: icon at 75% | Owned, not possible this instant |
| **Spent**: icon at 30% | Used up (air jumps gone) or on cooldown |

| Move | Ready when | Extra |
|---|---|---|
| Double Jump | Airborne with jumps left | With more than 1 air jump, a stack-count number shows jumps left (red at 0) |
| Wall Kick | Airborne, touching a wall you didn't just kick off | |
| Slam | Airborne, 2+ blocks above the floor | Item-bar style height bar while airborne (teal once high enough, full at 12 blocks: the shockwave stops growing there) |
| Leap | On the ground, sprinting, off cooldown | Vanilla item-cooldown veil while on cooldown |

The strip also teaches the input combos. We have no keybinds, so a slot lighting up the moment a combo
becomes possible is how players find the moves. The Iron's Arms ammo counter sits in the bottom-right
corner; check at narrow GUI widths that it doesn't collide with a full strip.

## 3. Minimap (decided 2026-11-16)

A Zelda-style dungeon map, made by **stitching one top-down PNG per room template** at each room's
placed position in the layer.

> **Plan change 2026-11-30.** The 24-block cell grid is gone: rooms are free-size and a layer is a
> central hall with wings ([ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §1–3). The approach below
> still holds at 1 px per block, but read "cell position" as "block offset", and the hall is one
> large PNG. Open halls and vertical halls need a rule for what the map
> shows; decide that with minimap v0. The party gate's "Waiting for players 2/3" text uses the
> vanilla action bar (ROOMS §3a).

> **Open layers (2026-12-25, ROOMS §2d).** The field is one large PNG, drawn like a vanilla map and
> centred on the player instead of on a room. Fog lifts per district. The centrepiece, open wing sites
> and discovered points of interest get icons. Inside a building the map switches to that floor.
> Open wing sites count as objectives for the locator bar once seen.

### 3.1 Room PNGs: map-colour pixels, baked automatically

- The room bake step (builder API → `.nbt`) also writes
  `assets/killclaude/textures/gui/map/rooms/<layer>/<room_id>.png`, at **1 px per block**. There is
  one PNG per floor ([ROOM_KIT.md](ROOM_KIT.md) §9a).
- Pixel colour = vanilla `MapColor` of the **highest solid block below the ceiling**, so the room is
  not just a picture of its roof. Vanilla map shading (darker/lighter by height difference to the
  north neighbour) gives depth for free.
- Tall rooms (2 cells high) bake one PNG per floor; the map shows the floor you're on.
- Door sockets are baked **open**. When the layout seals an unused socket, the client paints it over
  in wall colour at stitch time.
- No hand-painted art. A room changes → re-bake → the PNG changes.
- If the layout ever rotates or mirrors templates, the stitcher rotates the PNG to match.

### 3.2 Stitching and reveal (client)

- On entering a layer the server sends the layer graph once: room id, cell position, size, rotation,
  open sockets, room type. A small `net` payload.
- The client composes the full layer into one `DynamicTexture`. The minimap and the full map draw
  from it.
- **Fog of war** per room, shared by the party:
  - **unseen:** not drawn;
  - **known:** you saw its door or it's next to a visited room; drawn as a dim outline only;
  - **visited:** full colour.
- Markers, sprites in the vanilla map-decoration style:
  - you (teal arrow) and teammates (teal dots, a downed teammate blinks red);
  - type icons for Shop, Treasure and the Guardian door once known;
  - a "room cleared" tick.
- **North-up**, not rotating, like a Zelda dungeon map. The current room is centred and the map
  scrolls smoothly as you cross doors.

### 3.3 Two views

- **Corner minimap:** top-right, about 72×72 scaled px, map-item frame, showing the current room and
  its neighbours. It sits below the effect icons, which vanilla draws top-right, so it moves down
  when effects are active.
- **Full layer map: hold the Layer Map item** (decided 2026-11-20; we register no keybinds).
  - Every player gets one at the start of each layer. It sits in the inventory like a vanilla filled map.
  - Holding it in the main hand or offhand draws the whole layer centred, at a larger scale, with
    the room-type legend.
  - It's an overlay, not a `Screen`, so you can keep moving. Switch away to close it.
  - It can't be dropped, and it's restored if lost.

### 3.4 Later hooks

- **Layer 4, the hijacked layer:** the map lies. Tiles drawn at the wrong offset, rooms from Layers 1–3
  ghosting in. It costs only map-side work and sells the theme.
- The Phase Lens could reveal map secrets (hidden chests as `?` once found).

## 4. Iron's Arms HUD

Still open. How much of its ammo HUD and crosshair can be restyled through its client config, and how
much do we draw ourselves (hiding its `ammo_hud` layer)? Its default look is already close to vanilla,
so leave it alone unless it collides with three heart rows.

## 5. Slices

1. **Vanilla back — done 2026-11-16, awaiting playtest.**
   - Hearts, food, armour and air are unhidden. The 100-HP bar and all our cooldown slots are removed.
   - Weapon cooldowns are vanilla item cooldowns on the hotbar.
   - The Ability, Tool and Movement keybinds are gone.
   - Player max HP is 20 and M1 enemy damage is ×1/5. Hunger and food regen are on in zones.
   - Code notes: [m1/hud.md](m1/hud.md).
2. **Minimap v0 (M2, with the room builder).**
   - Bake the room PNGs and stitch the real layer graph.
   - Show the corner map, and the full map while holding the Layer Map item. No fog.
3. **Minimap v1 (M3):** layer-graph payload, fog of war, markers, co-op reveal.
4. **The rest (M3):** the Token count is built (2026-12-25); shops land in M3; with them come the pickup toast, party frames, the
   Engagement bar, and the crosshair widgets redrawn as vanilla-style sprites.
5. **Locator bar + mobility strip — done 2026-11-30, awaiting playtest.**
   - Locator bar (§2a) with teammates and objective marks; the playground's Locator console places
     stand-in teammates and objectives.
   - Mobility strip (§2b). The old cyan air-jump squares at the crosshair are gone.
   - First versions of Wall Kick, Slam and Leap exist so the strip has real moves to show
     (COMBAT §2.5). The playground's Moves console grants them.
   - Sprites are drawn by `art/gui/hud_sprites.py` into `textures/gui/sprites/hud/`; edit the
     script, not the PNGs.

## 6. Menus (2026-12-27)

The mod is a total conversion, so Minecraft's own menus are replaced (`client/menu`). What each button
does is in GAME_DESIGN §2.1.

- **Main menu** (`MainMenuScreen`). A column on the left; the Host Tower on the right, drifting slowly.
  Vanilla buttons and font, by the same rule as the HUD (§1).
- **Two looks,** picked from the save by `Menus.claudeSaved()`:
  | | Before Claude is saved | After |
  |---|---|---|
  | Logo | **ClaudeCraft**, as AI slop: a shiny purple fade, a crooked A, a mirrored E, a T with an extra bar, sparkles | **Kill Claude**, straight and warm |
  | Music | *Ward*, then *Taswell* on loop | *Wait*, then *Taswell* on loop |
  | Background | Purple tint | Clear daylight |
  | Line under the logo | `killclaude.menu.line.before.<n>` | `killclaude.menu.line.after.<n>` |
  To add a line, add the next number to the lang file; nothing else needs changing.
- **Why ClaudeCraft** (user, 2026-12-27). It is the name of the place where Claude shows off what he has
  built, and Grok has redone the sign. After the win Claude renames it Kill Claude (STORY §2a).
  The window title and the mod name are Kill Claude throughout.
- **Music** (user, 2026-12-27). `MenuMusic`: C418's tracks from the player's own Minecraft files; we ship no audio. It plays
  everywhere outside a world and in the invite lobby, under the Music slider. The song carries on from the
  menu into the lobby, through the loading screen, and stops when the party leaves for the game. (Minecraft stops music when a world loads and
  when you change dimension; two mixins hold it back for our songs only.) Coming
  back from a game starts it over.
- **When it switches.** `Run` calls `Home.saveClaude` on a win. Until there is a boss, winning the layer counts
  as beating the game. The flag is in the host's save, so a guest's own menu does not change yet.
- **Join a friend** (`JoinFriendScreen`). One address field.
- **Pause menu** (`KcPauseScreen`). Back to game, Settings, Mods, Save and quit. No advancements,
  statistics or Open to LAN.
- Ours extend vanilla's `TitleScreen` and `PauseScreen`, so a widget can still be added from
  `ScreenEvent.Init.Post`. `Menus` swaps only the exact vanilla classes.
- **Art.** The logos come from `art/logo/make_logo.py`; edit the script, not the PNGs. The background is six
  faces taken in the real level and put in vanilla's own panorama files, so Settings and the other vanilla
  screens show it too:
  `gradlew roomShots -Proom=level:campus/hero -Ppanorama`.
- The window is titled Kill Claude (`mixin/client/WindowTitleMixin`).
- **Dev builds** have two small buttons, top right: "Dev: worlds" opens other saves, and "Dev: flip look" shows the
  other version of the menu, music included, without winning.
- **Test:** `gradlew runMenuSelfTest` presses the buttons, opens the save both ways and takes screenshots
  of both looks.
