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
   - We still hide XP in combat zones. It means nothing in a run.
2. **Vanilla-native art for everything we add.** Use vanilla GUI sprites (or ones drawn in their style),
   the vanilla pixel font with its shadow, and grey inventory-style panels with the bevelled
   light/dark edge. No flat colour rectangles, no custom fonts. If a widget would look out of place
   next to the hotbar, it's wrong.
3. **Let items carry their own state on the hotbar.** There are no ability slots or extra
   cooldown boxes: we have no combat keys, only items and input combos (COMBAT §2, §2.5).
   - weapon cooldown (Blade rising slash, Repeater charged shot) = vanilla item cooldown sweep;
   - wand cooldown = vanilla item cooldown sweep;
   - spellbook charges = item bar;
   - scrolls (including Interrupts) = stack count;
   - offhand shield charge = item bar;
   - gun magazine = Iron's Arms' ammo HUD.
4. **The centre belongs to the fight.** Only crosshair widgets go near it: Iron's Arms' reload and
   spread crosshair, our charge bar, combo pips and air-jump pips. They get redrawn as small vanilla-style
   sprites in the manner of the attack indicator.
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
|               ♥♥♥♥♥♥♥♥♥♥  (rows grow)      ▒▒▒▒▒▒▒▒▒▒ food                 |
|               armour                              air                       |
|     tokens    [ vanilla hotbar ]                                           |
+------------------------------------------------------------------------------+
```

| Addition | Shows | Where | Look |
|---|---|---|---|
| Hearts, food, armour, air | Vanilla | Vanilla | Vanilla |
| Ammo | Iron's Arms `ammo_hud` | Its default. With more heart rows it may collide, so check at 3 rows | Iron's Arms |
| Tokens | Currency | Left of the hotbar, where the offhand slot sits for right-handed players | Token item icon + count, drawn like a stack count |
| Pickup card | Name + one-line flavour, "Synergy!" | Top centre, ~2 s | Toast-style panel (the advancement toast frame) |
| Engagement / Patience | The difficulty clock | Under the boss bar | Vanilla boss-bar sprite style, thin |
| Party frames | Teammates' head, hearts, downed/ghost state | Top-left (co-op only) | Player head + mini heart row |
| Guardian / boss bar | Name + HP | Vanilla boss-bar slot | Vanilla boss bar |
| Minimap | §3 | Top-right, **below the vanilla effect icons** | Map-item-style frame |

## 3. Minimap (decided 2026-11-16)

A Zelda-style dungeon map, made by **stitching one top-down PNG per room template** at each room's
placed position in the layer.

> **Plan change 2026-11-30.** The 24-block cell grid is gone: rooms are free-size and a layer is a
> central hall with wings ([ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §1–3). The approach below
> still holds at 1 px per block, but read "cell position" as "block offset", and the hall is one
> large PNG. Open halls (a plateau, a field) and vertical halls need a rule for what the map
> shows; decide that with minimap v0. The party gate's "Waiting for players 2/3" text uses the
> vanilla action bar (ROOMS §3a).

### 3.1 Room PNGs: map-colour pixels, baked automatically

- The room bake step (builder API → `.nbt`) also writes
  `assets/killclaude/textures/gui/map/rooms/<layer>/<room_id>.png`, at **1 px per block**. There is
  one PNG per layer type the room is skinned for, because the colours differ ([ROOM_KIT.md](ROOM_KIT.md) §9a).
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
4. **The rest (M3):** tokens and shops land in M3; with them come the pickup toast, party frames, the
   Engagement bar, and the crosshair widgets redrawn as vanilla-style sprites.

M1b and M1c add no HUD beyond what their items carry on the hotbar.
