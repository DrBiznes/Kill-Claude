# HUD and UI (v0.2, direction only)

Status: **planning.** The M1 HUD ([m1/hud.md](m1/hud.md)) stays in code as it is.

**A full visual restyle is planned for its own later session.** It's a lot of work, and it comes after
the guns-and-spells slice is playable. This doc records the rules the restyle has to follow and what
the HUD needs to show for the new kit ([COMBAT_AND_ITEMS.md](COMBAT_AND_ITEMS.md) §2).

## 1. Direction (decided 2026-11-16)

1. **Vanilla HUD plus additions, not a replacement.**
   - The vanilla hotbar, item cooldown sweep, item bars, stack counts, selected-item name, chat,
     effects and titles all stay.
   - We add widgets around them. We hide a vanilla element only where our game makes it meaningless:
     hearts (our 100-HP bar replaces them) and XP in combat zones.
   - **Food, armour and air bars come back** from M1b, now that hunger and armour are live. That's
     a change from the M1 hider.
2. **Let items carry their own state on the hotbar:**
   - wand cooldown = vanilla item cooldown sweep;
   - spellbook charges = item bar (the durability-style bar);
   - scrolls (including Interrupts) = stack count;
   - offhand shield charge = item bar;
   - gun magazine = Iron's Arms' ammo HUD.

   That's the cheapest, most Minecraft-native answer and needs no new HUD.
3. **The centre belongs to the fight.** Only crosshair widgets live near it: Iron's Arms' reload
   and spread crosshair, and our charge bar, combo pips and air-jump pips.
4. **Colour language is reserved.** No orange, blue, purple, or white floor-outline look for decoration.
   Player things are teal; warnings are red.
5. **Scales with GUI scale; positions configurable** client-side, like Iron's Arms' ammo HUD.
6. **Combat zones only.** Outside a zone the vanilla HUD is untouched.

## 2. Additions the new kit needs

| Addition | Shows | Where (first guess) |
|---|---|---|
| Health bar | M1 bar, unchanged | Above the hotbar |
| Ammo | Iron's Arms `ammo_hud` (magazine, reserve) | Its default, above the hotbar; check it doesn't overlap our health bar |
| Tool / Movement | M1 small slots, reworked. The Ability slot is removed | Right of the hotbar |
| Tokens | Currency | Near the hotbar |
| Pickup card | Name + one-line flavour, "Synergy!" | Top centre, ~2 s |
| Engagement / Patience | The difficulty clock | Top edge |
| Party frames | Teammates' HP, downed/ghost state | Top-left (co-op only) |
| Guardian / boss bar | Name + HP | Vanilla boss-bar slot, our style |
| Layer map | Rooms seen, current room | Open question |

In M1b, only make the changes playtesting needs: remove the Ability slot, and stop hiding the
food, armour and air bars. The rest waits for
the restyle session.

## 3. Questions for the restyle session

- What specifically feels wrong in the current HUD? Look, size, placement, or missing information?
- Art direction for frames: flat terminal/monospace "Claude UI", or chunky Minecraft-Dungeons panels?
- Map: corner minimap, or a full map on a held key?
- How much of Iron's Arms' ammo HUD and crosshair can be restyled through its client config, versus
  drawing our own and hiding its `ammo_hud` layer?
