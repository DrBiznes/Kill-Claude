# M2b — Items: Hookshot, healing, hearts, passives, Tokens

Built 2026-12-25 for the first playable (FIRST_PLAYABLE §5), awaiting playtest. Design:
COMBAT_AND_ITEMS §2.7, §2.9, §2.10, §3. Code: `items/**`. Numbers live in `ItemTuning` and
`HookMotion`; this page mirrors them, so change both together.

## What there is

**Hookshot.** Hold right mouse to fire, let go (or jump, or sneak) to let go of the hook.

| It hits | What happens |
|---|---|
| `killclaude:grapple_anchor` (block tag `killclaude:grapple_anchors`) | Pulls you there, and you hang while you hold |
| A light enemy (Token) | 2 damage, and it comes to you |
| Any other enemy | 2 damage, and you go to it |
| A loose physics body of mass 3 or less | It comes to you |
| A heavier body, or a moving platform | You go to it, wherever it has moved to |
| Any other block | It slips off |

Range 24 blocks, hook 3 blocks a tick, you 1.1 blocks a tick, 60% of your speed kept on letting go,
at most 3.5 s on one grip. A vanilla dedicated server kicks a player who floats for 4 s, hence the cap.
Catching a grip gives your air jumps back.

It is a **tool**: granted by a wing, never dropped, given back within a second if lost.

**Healing.** Stacks to 8. Hotfix: 0.5 s use, 5 HP. Patch: 1 s use, 1 HP a second for 8 s, stopped by
an orange projectile.

**Hearts.** Heart Container: +2 hearts for the run and a full heal. Four Heart Pieces in one
inventory become a container.

**Tokens** are the currency. They are a number, not a stack in your inventory.
- An enemy is worth its max HP / 16, at least 1: Token 1, Cursor 3, Spinner 5. An elite pays more
  with no table to keep.
- It drops coins, which fly to anyone within 6 blocks. **A collected coin pays every player in the
  zone in full**, so nobody races a teammate.
- A coin stack taken from a chest is banked for the player who took it.

**Passives.** Carried anywhere in the inventory, stack to 16, and every copy counts in full.

| Item | Rarity | Per copy |
|---|---|---|
| Headroom | Common | +1 heart |
| Low Latency | Common | +10% attack speed and gun fire rate |
| Autocomplete | Common | Every 4th hit fires a 4-damage bolt at the nearest enemy within 12 blocks |
| Stack Trace | Common | Enemies you hit take +10% from everyone for 5 s |
| Warm Cache | Common | A kill takes 0.5 s off every wand cooldown |
| Lazy Loading | Common | Reload 30% faster |
| Fine-Tune | Uncommon | +5% per hit in a row on one enemy, up to +40% (+20% cap per extra copy). Forgets after 4 s |
| Air Gap | Uncommon | In the air: +20% damage, 15% less damage taken |
| Gradient Descent | Uncommon | Landing from more than 2.5 blocks: 2 damage per block fallen, 2.5 blocks around you |
| Retry | Uncommon | 15% chance a shot uses no ammo |
| Zero-Shot | Rare | Your first hit on a full-health enemy crits (+50% damage per extra copy) |

**Accessories.** The same, but each extra copy is worth 70% of the one before.

| Item | Rarity | Effect |
|---|---|---|
| Checksum Ring | Common | 6% less damage taken |
| Rate Limit Bracelet | Common | Past 6 damage within a second, the rest is halved |
| Heartbeat Pendant | Uncommon | After 5 s unhurt, 1 HP every 10 s |

## Decisions (Claude's, veto at playtest)

- **"Extra Tokens" is now Headroom.** Tokens are the currency, so the old name would read as money.
- **Coins pay the whole party in full**, rather than splitting or going to the first one there.
- **Retry instead of Bigger Context.** Iron's Arms has an attribute for using no ammo and none for
  magazine size.
- **Low Latency speeds guns up too.** Otherwise it would do nothing for a gun player.
- **Vanilla armour drops with the accessories**: chainmail at tiers 1–2, iron at 2–3.
- **No vanilla shield in loot.** Our damage type goes past it, so it would be a trap.
- **Heart Pieces come from any chest, whole containers only from the exam**, which stands in for the
  Guardian.

## For other modules

| Call | Does |
|---|---|
| `ToolServer.grant(player, Tool.HOOKSHOT)` | Gives the tool and keeps it given |
| `RunItems.reset(player)` | Clears used containers, Tokens, granted tools and running heals. Call at run start and end; leaving a combat zone does it too. The inventory itself is the stash's job |
| `Tokens.balance` / `add` / `spend(player, amount)` | The purse. `spend` returns false and takes nothing if they can't afford it |
| `RerollShrine.setWallet(Tokens::spend)` | Set by `ItemModule`, so the shrine costs Tokens everywhere, the playground included |
| `LootRolls` | Everything above is registered in `ItemLoot`: kinds `ITEM`, `ACCESSORY`, `HEALING`, `HEART` |

The Hookshot's pull runs on the player's own client, like our other movement; the server decides
what the hook caught and when it ends. Gun effects are transient modifiers on Iron's Arms
attributes, named by id. Item damage goes through the pipeline one proc step deeper, so items do not
set each other off without end.

Icons are pixel art drawn by `art/items/item_sprites.py`. Edit there and run it again.

## Checked, and not checked

- **GameTests** (`dev/ItemGameTests`, 13): hook on an anchor, on stone, on a Token and on a physics
  body; tool comes back; every passive and accessory (the gun ones only as far as the attribute: no gun was
  fired);
  Tokens; healing; hearts; loot.
- **Real client**, `KC_SELFTEST_ONLY=items`: every button of the Items console, a Hookshot ride to an
  anchor, the rope, the Token count, reset.
- **Not checked:** how any of it feels, sounds, two players, and the full crossing of the range. The hook on a
  moving platform and from anchor to anchor is done by the run self-test in Line of Sight.

## Not built

The other tools, the shop, the rest of the passive pool, set bonuses, and an icon for "this passive
is active".
