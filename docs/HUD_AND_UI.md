# HUD and menus

How it should look and what exists. Code notes for the first version: [m1/hud.md](m1/hud.md).

## 1. Direction

**Decided** after the first playtest (2026-11-16): the HUD must feel like Minecraft. Flat custom bars next to the vanilla hotbar did not.

1. **Vanilla HUD, plus a few additions that look vanilla.**
   - The vanilla **hearts, food, armour and air** stay, in their vanilla spots. Health is vanilla
     20 HP that grows with heart containers ([COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2.10).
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
   - wand cooldown = vanilla item cooldown sweep, its big spell coming back = item bar;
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
| Hookshot aim | Whether the hook would catch, and what | On the target itself, only while holding the Hookshot | Brackets: teal takes you there, orange with arrows brings it to you. Small teal dots mark other anchors in reach; a grey mark with a distance is too far ([m2b/items.md](m2b/items.md)) |
| Pickup card | Name + one-line flavour, "Synergy!" | Top centre, ~2 s | Toast-style panel (the advancement toast frame) |
| Engagement / Patience (not built) | How far difficulty has risen (GAME_DESIGN §3) | Under the boss bar | Vanilla boss-bar sprite style, thin |
| Party frames | Teammates' head, hearts, downed/ghost state | Top-left (co-op only) | Player head + mini heart row |
| Guardian / boss bar | Name + HP | Vanilla boss-bar slot | Vanilla boss bar |
| Minimap (not built) | §3 | Top-right corner, the difficulty face under it | One-pixel edge |
| Prices | A paid chest's cost in Tokens | Floating above the chest | With the loot work |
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

## 3. Minimap (not built)

**Decided** (james, 2026-12-27): the mod **Diorama** as a minimap. No world map, and underground a view with the roof taken off. After playtest two (ROADMAP §3).
What follows was read from its code. **Nobody has run it with our mod yet.**

- **The mod:** MIT licence, 0.16.0 has a build for NeoForge 1.21.1, about 2 MB, client only.
- **Where:** a square in the top right corner in our one-pixel edge, with the difficulty face right under it. The frame is a texture (`classic_square.png`), so it can be restyled without code.
  The new HUD keeps that corner free until the map lands. Mockup: `/mnt/project-files/ui-direction/claudes-pick-2-hud.png`.
- **Our own markers,** through its addon API: teammates, the exit, objectives. Only what the party has already found.
- **Turned off:** full-screen map, waypoints, web map and their keys (M, B, U, = and -), coordinates, biome text, mob radar.
- **The roof:** it can cut the world just above your head, and by itself does so when there is no sky and at least 8 blocks of cover. That guesses wrong under a glass dome or in a hall with a thin roof.
  So **every level, or each part of one, says open or roofed,** and we set the view from that. Its API doesn't cover this yet: a mixin or a small fork.

| Step | What | Goes on if |
|---|---|---|
| 1 | Add it. Test speed and looks on The Terraces and in one branch with a roof | Both are good. Otherwise the fallback below |
| 2 | The roof switch | |
| 3 | Markers and frame | |

**Fallback:** a flat map drawn from the level's own data, which is in memory as a `Site`: one `MapColor` pixel per block, north up, the main area one picture and each sealed branch its own.

On the hijacked layer the map lies. Until there is one, the locator bar (§2a) says which way to turn.

## 4. Iron's Arms HUD

Still open. How much of its ammo HUD and crosshair can be restyled through its client config, and how
much do we draw ourselves (hiding its `ammo_hud` layer)? Its default look is already close to vanilla,
so leave it alone unless it collides with three heart rows.

## 5. What exists

| Built | Not yet |
|---|---|
| Vanilla hearts, food, armour, air; no XP | Map (§3) |
| Locator bar, mobility strip | Pickup card, party frames |
| Token count, Hookshot aim | Engagement / Patience bar |
| Damage numbers, hit effects | Our crosshair widgets as vanilla-style sprites |
| Main menu, join screen, pause menu, invite lobby screen ([LOBBY.md](LOBBY.md)) | Boss bar with rounds |

HUD sprites are drawn by `art/gui/hud_sprites.py`. Edit the script, not the PNGs.

## 6. Menus (2026-12-27)

Minecraft's own menus are replaced (`client/menu`). What each button
does is in GAME_DESIGN §2.1.

- **Main menu** (`MainMenuScreen`). A column on the left; the Host Tower on the right, drifting slowly.
  Vanilla buttons and font, by the same rule as the HUD (§1).
- **To change** (**Decided**, STORY §2a): before the win the logo reads *ClaudeCraft* as AI slop and *Ward* plays; after it, *Kill Claude* and *Wait*. The table is what is built now.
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
