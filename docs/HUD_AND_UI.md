# HUD and menus

How it should look and what exists. Code notes for the first version: [m1/hud.md](m1/hud.md).

## 1. Direction

The games james named for it: GAME_DESIGN §1a. What we made of them, and what new screens match, is below.

**Decided** (user, 2026-12-26): our own UI, still pixel art at Minecraft's size, still clearly Minecraft underneath. It replaces
the rule from the first playtest that everything must look vanilla.

1. **Vanilla shapes, our skin.** Hearts, food, air, hotbar, cooldown sweeps, item bars and stack counts stay and
   sit where they always do. Our skin replaces the pictures under `assets/minecraft`, which the game loads by itself like a
   resource pack: every vanilla menu gets it without being rebuilt, and a player's own pack still goes on top.
2. **Three surfaces.**
   - **HUD:** a near-black, slightly see-through box, ivory text, an edge **one pixel** thick. Never thicker.
   - **Pages** (inventory, party list, chests): ivory, dark text, oat slots and thin oat lines.
   - **Buttons:** dark with a clay edge, solid clay under the mouse. Not ivory: vanilla writes on them in white.
3. **Palette** (`client/hud/Ui`): slate `1F1E1D` `30302E` `4D4C48`, ivory `FAF9F5`, oat `E3DACC` `C9BFAE`, clay `D97757`
   `F0A283` `A64F36`, health `8FC4B3`, danger `E5484D`. Items carry the colour of their tier: ivory, green, blue, red. Every slot with one has a thin frame in it, and its card an edge (`items/client/TierLook`).
   The edge can take another colour in each layer; for now it is clay everywhere (`Ui.EDGE`).
4. **The small star** (7x7, our own drawing) means "Claude": a round won, a goal, "wait" while it pulses. **No big logo**, and
   none on the Token. It is a separate sprite, so it can be swapped.
5. **Colour language in the world is reserved.** Orange belongs to enemy attacks, so clay stays in the UI and off the floor.
6. **The centre belongs to the fight.** Only crosshair widgets go near it. Movement lives beside the hotbar (§2b).
7. **Items carry their own state on the hotbar:** cooldown sweep, item bar, stack count. No extra ability slots; we have no
   combat keys, only items and input combos (COMBAT §2, §2.5).
8. **XP is hidden in combat zones.** Its slot holds the locator bar (§2a).
9. **Combat zones only.** Elsewhere there is the skin and nothing else.

## 1a. Fonts (`client/hud/Fonts`)

**Decided** (james, 2026-12-30, from a page of candidates): "silkscreen bold, minecraft body, and tiny 5 and whatever you want your own voice font to be you should decide that". Asked for "better typography and hierarchy and readability of our uis and tooltips and custom menus and dialog bubbles". The voice font is **Claude's call**. It was Newsreader, a smooth book serif, until james (2026-12-31): "really out of place with our other fonts and the style of the game … it doesnt need to be pixel art but so high resolution serif looks out of place".

| Role | Font | Looks | For |
|---|---|---|---|
| **Display** | Silkscreen Bold | Capitals only, 5 pixels high, strokes 2 thick, about 7 wide a letter | Screen titles, headings, names as a headline: a boss, a layer or a branch, an item at the head of its card, a verdict. About five words at most |
| **Body** | Minecraft's own | 7 pixels high, about 6 wide | Sentences, descriptions, buttons, what you type. Everything not named in another row |
| **Small** | Tiny5 | 5 pixels high, lowercase 4, about 4.5 wide | The chat, labels, stats and their numbers, counters, timers, key hints, the seed, the gray line under something |
| **Voice** | New Century Schoolbook, 10 pixel: a pixel serif | On the body font's pixel grid, capitals a pixel taller, with feet | What Claude himself says, and nothing else: his bubble, the line under his clock, his offers, his letters. You know who is talking before you read a name |

- **Why these:** four pixel fonts on one grid, so they stand in one row. Only one has serifs, and only one character speaks in it.
- **How to use one:** `Fonts.display(text)`, `Fonts.small(text)`, `Fonts.voice(text)` give the text in that font; body text needs nothing. Ask the width of the text you draw (`font.width(component)`), never of its bare words: the fonts differ in width.
- **Display is never bold** as well: Minecraft's bold draws every letter twice and smears it. It keeps the scale the heading had (2 for most), which makes it a quarter wider and a little lower than before, so a heading whose words we don't control goes through `Ui.fitted` (§2w).
- **Small in place of shrinking.** Text that was Minecraft's font drawn at 50 to 80% is Small at full size: the same height, and whole pixels at every GUI scale. Rows of it stand 7 apart (`Fonts.SMALL_LINE`) where the body font's stand 9.
- **Voice needs rows 10 apart.** Its capitals and tails reach further than the body font's.
- **A letter a font lacks** (the star, other alphabets) is drawn in Minecraft's font, so every language still shows. Display has only Latin letters; Small has Greek and Cyrillic too.
- **Not in a font of ours:** Minecraft's own widgets (the words on a button, a typing box, the name line of a tooltip), damage numbers, the loading screens (no font is loaded yet, §6), and the playground's menu.
- **Left in the body font for now:** an item's stat lines on its card and in its tooltip (they are written with its description in code the server shares, with nothing that marks which line is a stat), the mood's name on the clock (no room for Display), a boss's name where a film is skipped and Minecraft's title shows it, and words in the world: prices, cues, holograms.
- **The files:** `assets/killclaude/font/` holds `display.json`, `small.json`, `voice.json` and two `.ttf`; the voice's letters are `textures/font/voice.png`, made by `art/fonts/voice_font.py`. The `.ttf` are under the SIL Open Font License, the voice under X.Org's permissive notice; the notices are in `META-INF/licenses/` and the table in ASSETS-LICENSE.md. A resource pack can replace any of them.
- **Screens built beside the font work were brought over in 0.2.3:** the party screen (kit names and "copy" in Small, the big Play in Display), the first start (page title in Display, the page count in Small), the voice page (title in Display, "Friends" in Small) and Claude's message in the hub (his words in Voice, the place in Small). A new screen starts from the table above.
- **Checked:** all three were seen drawn in a client in the cloud, at GUI scale 2. The four screens above compile and were not looked at in a client. **No person has read a screen in them yet.**

## 1b. Keycaps (`client/hud/KeyCaps`)

**Decided** (james, 2026-12-31): prompts and tooltips show the actual keycaps and mouse buttons instead of writing RMB and LMB. **Any text a player reads that names a key or a button shows its cap,** and the cap of what that player has it bound to. How the caps look is **Claude's call**.

| Where the text is made | How to name a button |
|---|---|
| **Common code and lang files** | A `%s` in the line, filled with `Component.keybind("key.use")`. Every client draws the cap of its own binding |
| **Lines the server handles as plain words:** puzzle hints and boss answers, which Claude says and the model reads | `[use]`, `[attack]` or `[sneak]` in the lang line. `KeyCaps.fill` swaps them for the cap where the line is shown: Claude's box, the chat and speech bubbles (whose plain strings get the caps' font back through `KeyCaps.glyphs`). Another button needs a token there first |
| **Client code** | `KeyCaps.of(keyMapping)`, put into the line the same way |
| **Item texts** (COMBAT §3b) | Keep writing `LMB` and `RMB`: `ItemText` turns them into the caps of attack and use. The tests of the texts, and what the AI is told about an item, still read words |

- **Never write a key's letter or a button's name into a lang line** (item texts apart), and nothing like "right-click" or "the use key": it would be wrong for whoever bound it elsewhere.
- **Keep it a component.** The cap is a character in our own font, so a line turned into a plain string (`getString()`) loses it. On the server `getString()` of a keybind gives its id (`key.use`): text that is read there, such as what the model is told, says it in words.
- **No cap, the name:** a key we have no picture of, one bound with Ctrl or the like, and an unbound one are written out.
- **What has a cap:** letters, digits, F1 to F12, the usual named keys, the arrows, and the mouse with the meant button in clay. The picture is a bitmap font (`killclaude:keys`) drawn by `art/gui/keycaps.py`: change it there, never the PNG or the json.
- **No controller glyphs:** the game has no controller support. If it gets one, `KeyCaps` is where they go.
- The playground's labels need none: only testers read them.

## 2. Screen layout

```
+------------------------------------------------------------------------------+
| [party frames]             [ boss / wave bars ]            [ minimap, §3 ]  |
| [item procs]                                               [ difficulty   ]  |
|                                                            [ effects      ]  |
|                                   +                                         |
|                                                                              |
|                       [ short messages ]                                    |
|               ♥♥♥♥♥♥♥♥♥♥  (rows grow)  24  ▒▒▒▒▒▒▒▒▒▒ food                 |
|               [=====☻=========▣========]  locator bar (XP bar slot)        |
|   [tokens]    [ hotbar ]  [^^][|↗][↓][⌒]  mobility strip                   |
+------------------------------------------------------------------------------+
```

| Addition | Shows | Where | Look |
|---|---|---|---|
| Ammo | Iron's Arms `ammo_hud` | Its default. With more heart rows it may collide, so check at 3 rows | Iron's Arms |
| Tokens | Currency | Left of the hotbar, past the offhand slot | Only the letter block, small, and the number beside it, no box (james, b6); the block hops when you gain some. **Tokens are bits of text**, so a Token is a printer's block with a letter on it; dropped ones show a, e, &, ? or ! |
| Hookshot aim | Whether the hook would catch, and what | On the target itself, only while holding the Hookshot | §2l, [m2b/items.md](m2b/items.md) |
| Pickup card | Name + one-line flavour, "Synergy!" | Top centre, ~2 s | Toast-style panel (the advancement toast frame) |
| Difficulty | How hard the run has become | Top right | §2e |
| Party frames | Teammates' head, name, health; "Down" | Top left, others only | §2d |
| Boss and wave bars | Rounds, enemies left | Vanilla boss-bar slot | §2c |
| Item procs | An item did something | Top left, under the party frames | §2f |
| Short messages | What vanilla writes above the hotbar | Same place | In our box (`ActionLineMixin`) |
| Minimap | The ground around you, goals, teammates | Top right | §3 |
| Prices | A paid chest's cost in Tokens | Floating above the chest | With the loot work |
| Locator bar | Teammates and your next goals, by direction. The only waypoint there is | The vanilla XP bar's slot | §2a |
| Claude's offer | What he offers, the time it has left, a key for yes and one for no | Left edge, middle | §2o |
| Down, watching, run over | What you wait for; the verdict | Where the hotbar is; the whole screen | §2p |
| Branch or layer passed | That you passed it | Top, in the middle, under a boss bar; two or three seconds | §2x |
| Mobility strip | Double Jump, Wall Kick, Slam, Leap | Right of the hotbar | §2b |

## 2a. Locator bar (decided 2026-11-30)

The XP bar's slot holds a locator bar, after the one vanilla added in 1.21.6. We are on 1.21.1, so
it is ours (`client/hud/LocatorBar`, fed by `run/Locator`). The minimap answers "where am I"; the
locator answers "which way do I turn".

**What it shows** (user, 2026-12-26: only what is next, and useful from far away).
- **Your next goals** (`Run.goals`), each player their own:
  | You are | It points at |
  |---|---|
  | In a branch whose wool is taken | The nearest way back |
  | In a branch with a fight you walked away from, or at a way out it keeps shut | The enemies left, in red. Its bar stays on the screen too, and the way out says how many are left |
  | In any other branch | Nothing: the branch leads you |
  | In the main area while the party has a wool | The monument, and nothing else |
  | In the main area otherwise | The bell once two wools are placed, the big chest while it can be opened, and every branch **not done yet** in its wool's colour |
  | In the last fight | Nothing |
- **Teammates,** as their face. A downed one's border blinks red and draws on top. One in **another part of the layer** is shown, dimmed, at the way there: their branch's
  gate (next to its icon), or from inside a branch the nearest way out. Looking at them shows where they are.
- **In the hub, its places** (user, 2026-12-27: "no big waypoints in the hub only in the locator bar since there will be too many waypoints to mark"). Each is an item in
  a small box, and looking at one shows its **name** above the distance. The gate is always there; of the others the nearest seven that are ahead of you. A level names its
  places with `site.place(id, x, y, z, item)`, the most important first, and the name is `killclaude.hub.place.<id>` ([ROOM_KIT.md](ROOM_KIT.md) §7).
- Nothing to show → the bar is hidden.

**Nothing stands in the world** (**Decided**, james, playtest of 28 Dec: "waypoint always visible on screen only in the tracker bar at the bottom"). The signs that stood over
far goals are gone; the bar and the maps are the waypoints. With a single goal the distance number shows whichever way you look.

**Shops are on the maps only** (**Decided**, james, same playtest). Each shop of the level is one icon on the minimap and the big map, never on the bar and never in the world. **Each kind has its own**
(james asked; the drawings are **Claude's call**, `art/gui/hud_sprites.py`):

| On the map | Icon |
|---|---|
| The shopkeeper's shop | A stall with a yellow awning |
| Food | A red awning over a steaming bowl |
| The locals' shop | A teal awning, one of them looking over the counter |
| Shrine of Chance | A purple die |
| Copy Press | A card and its copy |
| Wild grove | A sprout |
| Combat shrine, once a Search found it | Crossed swords |
| Mountain shrine, once a Search found it | A snowy peak |

On the
minimap it shows once it is on the map: it is not held at the edge like a goal. (`SiteLoot.marks`, `LocatorPayload.FLAG_MAP_ONLY`.)

**A Search adds what is left to take** (a Subagent, [SUBAGENTS.md](SUBAGENTS.md) §2): each time it is called, the three nearest chests its owner hasn't opened and shrines nobody has used, hidden ones too, on the bar and the maps of the whole party. A chest goes from yours when you open it.
They never count as "the one goal" whose distance always shows, and the minimap shows them once they are on it (`FLAG_FIND`). Weapon shrines are not in it yet.

**How to read it.**
- The bar spans **90° either side** of where you look; the centre notch is straight ahead.
- Further round than that, a marker **pins to the bar's end** with a pointer, so you know which way to
  turn. Behind you still reads as "turn left" or "turn right".
- **Up/down arrow** when the target is more than 20° above or below and 3+ blocks off level.
- Teammates more than 48 blocks away are dimmed. Goals never are.
- **Distance in the level number's place.** Look straight at a marker (within 6 px of the centre) and
  its distance in blocks shows where the XP level number goes, in the vanilla outlined number style:
  teal for a teammate, red for a downed one or the Guardian, white otherwise. It's only a number,
  because that slot is narrow between the hearts and the food.

**Nothing hops.** A mark that follows something is drawn at whole pixels of the *screen* (`Ui.snap`), never rounded to gui pixels, which are two to four of those: that was
the jitter in playtest three. The marks are ours; Diorama's own waypoints are off, because they can't follow a goal the server decides.

**Data.** The server sends the list every 4 ticks while it isn't empty (`LocatorPayload`), then
one empty update. Teammates the client has loaded are drawn at their smooth client position.

## 2b. Mobility strip (decided 2026-11-30)

Movement state sits beside the items, not at the crosshair (user call): a row of icons level with the hotbar's items and
4 px to its right. **No slots or box around them** (james, b6: "out of big border boxed things... more minimalist"): an icon, its shadow, and a clay line under it when it is ready. For a left-handed player holding an offhand item, the strip
moves past the offhand slot.

**Your Subagent's face** (`subagent/client/AbilityHud`, [SUBAGENTS.md](SUBAGENTS.md) §3) stands between the hotbar and the strip, on the side away from the wool, with the sweep over it while it waits. While it is there the strip (for a left-handed player, the Tokens) stands that much further out. Once the face is moved, they go back.

**Slots, fixed order** so nothing shifts: Double Jump (always), then Wall Kick, Slam and Leap while
you carry their item or a branch lends them. Each slot has three looks:

| Look | Meaning |
|---|---|
| **Ready**: bright icon, a clay line under it. **Nothing swells or moves** (james, playtest four: it did with every jump, "annoying") | Your input would do it *right now* |
| **Idle**: icon at 75% | Owned, not possible this instant |
| **Spent**: icon at 30% | Used up (air jumps gone) or on cooldown |

| Move | Ready when | Extra |
|---|---|---|
| Double Jump | Airborne with jumps left | With more than 1 air jump, a stack-count number shows jumps left (red at 0) |
| Wall Kick | Airborne, touching a wall you didn't just kick off | |
| Slam | Airborne, 2+ blocks above the floor | Item-bar style height bar while airborne (teal once high enough, full at 12 blocks: the shockwave stops growing there) |
| Leap | On the ground, sprinting, off cooldown | Vanilla item-cooldown veil while on cooldown |

The strip also teaches the input combos. No move has a keybind, so a slot lighting up the moment a combo
becomes possible is how players find the moves. The Iron's Arms ammo counter sits in the bottom-right
corner; check at narrow GUI widths that it doesn't collide with a full strip.

## 2c. Boss and wave bars (`client/hud/FightBars`)

- **Boss:** grey riveted renovation plates over a friendly teal line, in three parts, one for each round. Damage takes the plates off;
  a star lights for each finished round. It says what the story says: you free them, you don't kill them.
- **Waves:** "Wave 2 of 3", one lamp for each enemy, which goes out when it falls, and the number left.
- Any other bar is a plain clay line. **A world that loads** (`run/LoadingBar`) also says how many percent stand.

They are still vanilla boss bars. `run/HudFeed` only tells the client what each one means.

## 2d. Party

- **Frames** (top left, one for each friend; james, playtest of b6: "should be improved"; the design is **Claude's call**): the face, the name, the weapon they hold as a small icon, a health bar and the number beside it.
  A name too long for the frame shrinks, then is cut. When a friend is in another part of the layer, its name follows theirs in grey. Under 30% the bar is red and the edge blinks. Down: the face goes dark, the frame red, *Down* in place of the number. There is no
  timer: they come back at the boss fight and when the branch is cleared (PLAYING_TOGETHER).
- **Who talks** ([VOICE.md](VOICE.md)): the frame of a friend who talks has an ivory edge, and three moving bars after the name. A crossed-out mark stands there for one who has voice off or is not connected.
  A pill under the frames is your own: the bars while you are heard, *Muted*, *Voice off*. Only with voice chat installed and company.
- **Party list** (hold the player list key): everyone's health, Tokens, weapons and tools, and every passive with its count. Works alone too.

## 2e. Difficulty

Claude's face and one word: **Hi!**, **Helpful**, **Eager**, **Keen**, **Clingy**, **Help.** One mood for each 0.25 of
difficulty from 1.0 (GAME_DESIGN §3). He blinks and looks about, jumps when his mood changes, and from Clingy on he can't keep still. While the clock stands still (nobody in
the main area) he naps. **Not built:** the hacking shows on this face too, more on every layer (STORY §2). The word and the clock stay readable through any glitch.

**The clock has to hurry you** (james, playtest of 28 Dec: "it doesnt really give a sense of urgency"; the design is **Claude's call**). Under the word:
- **One bar for the mood he is in,** in the colour of the next. When it is full he is worse. Six small marks under it say how far the whole run has come.
- **The next mood by name and the time until it,** counted down in minutes and seconds. The game only sends where the difficulty stands, so the HUD works the pace out from how fast it rises; a step all at once (a branch done, a new layer) doesn't count.
- **The last ten seconds** tick out loud, the time and the box's edge blink red, and he shakes.
- **When it turns,** a bell, and a title (§2v) for three seconds: *Claude is Eager*, *Everything just got harder. The clock keeps running.*
- **Stopped:** grey, and it says *Clock stopped*. **At the last mood** the bar stays full and red: *It only gets worse*.

**He speaks from here** (`client/hud/ClaudeBox`, 2026-12-28). A box opens under the word, the letters are typed with small beeps, his mouth moves, and he looks as he feels: smile, delighted, worried, smug, sad. A star
turns while he thinks about an answer. A tip has a gold edge, the copy's words are gray. Three lines wait at most, and the effect icons move down for the box. Chat keeps every line.

## 2f. Item procs

Late in a run a dozen items go off all the time, so each gets no more than a tile of 10 pixels with its icon and its tier's edge (Decided:
james, 28 Dec: much smaller, upper left). The tiles stand under the party frames, 8 to a row and as wide as those, 3 rows at most.

- **Nothing moves.** An item takes the first free place and keeps it until it has been quiet for 2.2 s. Going off again makes its tile
  blink, at most every 0.4 s. There is no count: nobody can read a dozen of them in a fight.
- **The first time since the game started** an item's name stands under the tiles, one name at a time.
- They are hidden behind our inventory and pause screen.

**Which items show one:** every item with a moment you could miss. `ProcFeed.show` is called each time and sends the same item at most 4
times a second, so what goes off with every bullet (Blast Radius, Critical Path) can call it too. What shows in the world itself, at the enemy or in front of you, is COMBAT §3d. Some have a rule of their own:

| Item | Shows |
|---|---|
| Lucky Seed, Cherry Pick | Only when a roll would have missed without that luck |
| High Confidence, Token Limit | Only when a crit wouldn't have been one without it |
| Fine-Tune, Backoff Anklet, Attention Head | From when they are at their strongest, for as long as they stay there |
| Air Gap | When you hit or are hit in the air |
| Retry | When a shot cost nothing. Iron's Arms' own line above the hotbar for that is left out while you carry one |
| Tail Call | When a jump kept your landing speed. The only one the client shows by itself |

Silent, because they only change a number all the time: Headroom, Low Latency, Shortcut, Turbo Button, Swap Space, Pretraining, Overfitting, Frozen Weights.

## 2g. Inventory (`client/hud/KcInventoryScreen`)

**Our own screen over Minecraft's slots, in the dark look** (**Decided**, james, 2026-12-28: "the dark mode ones look better"). Nothing is blurred or dimmed, because the game goes on.

- **Left, your items,** best tier first, with how many slots of the pack are taken. Under a line: bullets, then whatever else is in the pack. Empty slots don't show, except the three for ammo (a faint bullet, `items/client/PackSlots`)
  and one free slot while you carry something that fits there. The list gets wider, up to 9 columns, when it is long.
- **Middle, you,** with what you wear.
- **Right, one card** for the item you point at (`client/pack/ItemCard`): it stays in its place, so it never covers what you point at. Below it your stats; the part of a stat the item gives turns clay. A weapon with a lot to say takes the room of the stats.
  The card is two fifths of the window wide, between 128 and 200, and gives way to the list and to you in the middle (james, 2026-12-29: "maybe give it more space"). A sentence of several lines stands a little apart from the next, so
  what LMB does, what RMB does and what copies add can each be found; rows of numbers stay together.
- **The hotbar** is the HUD's own, at the same place, and works.
- **No off hand** (**Decided**, james, 2026-12-30). It is the wool's, and the game alone fills and empties it, so it has no slot here, with a wool or without, and the HUD's own beside the hotbar
  hides while the inventory is open (`mixin/client/HotbarHandMixin`). No click or key takes a wool out (`PackRules.isLocked`).
- The party, the map and the difficulty hide while it is open (`HudClient.covered`).

**What the mouse does** (james: "think about easy interaction for fast paced gameplay"):

| | Weapons, food, tools, everything on the hotbar | Items that work by being carried |
|---|---|---|
| Left button, drag | Minecraft's own | Picks it up only to look; dragged out of the window it is destroyed |
| Right button | Minecraft's own | Once marks it red, a second time destroys the whole stack |
| Q | Drops it | Marks it red |
| Number keys, F | Minecraft's own | Nothing |

There is no question "are you sure": the red edge is the question. An item can't be thrown out, traded or given.

**The code.** `KcInventoryScreen` extends Minecraft's `InventoryScreen` and moves its slots each frame (`mixin/client/SlotAccess`), so everything the server knows of stays as it was. `client/pack/PackGrid` (the list) and `ItemCard` are shared with the window for a full pack.

**The practice chest** is on the quay and on THE HUB board as *Practice chest*. The checklist uses your bound keys and ticks off opening the chest, reading its contents, taking both items and seeing them stack in the inventory. The 25 practice Tokens can only buy this chest. At the gate, a picture card shows both wools, the monument and the bell. It closes on use, when you walk away, or after twenty seconds.

**First-run cards** appear once per player at their first shop, offer and wool, when they are out of combat. One card shows at a time at the right edge, away from the offer HUD. Each closes after ten seconds or when the player buys, answers or places the wool. The HUD board has a button for each.


## 2h. The party's screen (`lobby/client/LobbyScreen`, [LOBBY.md](LOBBY.md))

Asked by james for 0.2.3 (2026-12-30): "seriously redo that party screen it should be much cooler this is something you see a lot every time you start a game", and before that, that the invite
"shouldn't crowd where the other party members would stand". The design is **Claude's call**.

**The picture is the port, and the screen stays out of it.** The camera stands on the landing's square and looks out to sea: the party on the quay, the jetty behind them, and the Context Window
with her smile beside whoever stands there, between two breakwaters and their beacons ([HUB.md](HUB.md) §2e). The sky and every body stay free. All of the screen is under the party's feet: a row of plates, and one dock along the bottom.

- **A plate under each place** in the row, joined to the feet above it by a tick: face, name, kit and its weapon. The star is the host, the bars whoever talks, a crossed mark whoever has voice off. Yours has an ivory edge.
- **Four places, and the empty ones show.** With company, the row has its four places from the start and a party fills them from the middle. A place nobody has yet is a dotted outline, so that it reads as room and not as a button.
- **The invite is the next friend's place** (host only). The plate of the first empty place is a button, and what it says is the state of the invite:
  *Getting code* with the star thinking; the **code** in clay over *Copy code*, and a click copies it; an ivory edge and *Copied!* for a moment each time; *No code yet* over **Try again**; and in a game that began as Singleplayer, **+ Invite friends**.
  Its tooltip is the only sentence about what to do with a code. When all four places are taken there is no invite.
- **Singleplayer has one plate and nothing else:** no empty places, no invite, and you stand in the middle.
- **The dock,** from left to right, is what you do, in the order you do it: the **kits** as a column of buttons (icon, name; the one you have gets an ivory edge and a star, not grey, because grey means "you can't press this");
  **what that kit is,** in a sentence, with every item it starts with beside it, each with its own tooltip; and **Play**, the one main action, the biggest button with the biggest word.
  Friends read *Waiting for host* on it until the host has gone in, late ones *Watch the run*.
- **The seats, only with more than four in the game:** a strip across the top, in the sky: a row of names who play, a row who watch, and **Sit out** / **Take a seat** at its end. The host clicks a name to move it. Nothing of it covers a body.
- **Voice chat** is a small button under Play, only with company and with Simple Voice Chat installed. It opens our voice menu ([VOICE.md](VOICE.md)).
- **Few words** (james, 2026-12-30: "less writing and recommendation text on our setup screens, more utilitarian"). No title, no captions, no line that explains a button.
- **The chat** stands over the party's heads on the left, on the sky: under them it would lie on the plates.
- **It fits every window.** The lowest the game has is 240 of the screen's own pixels: there the feet stand in the middle and plates and dock fill what is under them. A higher window gets more sky,
  because the camera looks less far down (`LobbyStage.pitch`). In a window too narrow for four plates under four pairs of feet (4:3) the plates narrow and share the width. A narrow dock puts the items under the sentence.
  Names and codes that are too long are drawn smaller, then cut (§2w).
- **Pictures of all of it:** `runMenuSelfTest -Ponly=lobby [-Psizes=...]` photographs a party of one to four with made-up friends and the invite in each state, at several windows ([LOBBY.md](LOBBY.md) §5).

## 2i. What an item in a chest does (`client/hud/ItemLine`)

Look at an item over an open chest, and a box where the short messages stand has its name in its tier's colour, **You have 2** if you carry it already, its short line (COMBAT §3b) and what the buttons do. The box is at most 320 wide, so the longest short line is two lines of it. A short message pushes it up.
The goods in a shop do the same (`world/shop/client/ShelfLook`). Hold sneak for the whole card beside the crosshair. If many hearts push the box up to the crosshair, it leaves the buttons out.

## 2j. Starting a run (`world/hub/gate/client`, [HUB.md](HUB.md) §8a)

- **The start screen** is one panel over the live view, nearly opaque because Claude and his name stand right behind it. From the top: Claude's face with his line, four seats with everybody's kit, your kit, then the difficulty, the Subagent and the modifiers in one row. A modifier that is on has a gold edge and a bright picture; in a run its picture stands left of Claude's face in the corner and on a line of the pause screen ([MODIFIERS.md](MODIFIERS.md) §2). Two buttons at the bottom, the one that goes on always right. With four or fewer in the game a third stands between them: **Spectate**, or **Play instead** for whoever watches.
- **The panel at the top:** what the gate is doing, a bar, and a face with a star for each player, full when ready. Under it is a chip with the cap of the key to press (§1b). It gets an ivory edge once only you are missing.
- **The light over the screen** is made of squares, 34 to the screen's height, in the colours of the gate. Titles are drawn over it, so the world's name can be read while it opens. The map goes once the light has reached its corner.

## 2k. No room (`items/swap/client/SwapScreen`)

Opens when there is no slot for what you want to take (COMBAT §2.2c). Made of the inventory's own list and card (`client/pack`), so it reads the same.
- **Left** what you could give for it, by tier; for a weapon the hotbar. **Right** two cards side by side with the same text the inventory's card has: **You lose** (what you point at, or pointed at last; "You lose all 3") and **You get**. Before you point at anything, the place of the first says what a click does.
- **Your stats above the cards** (james, 2026-12-30: both tooltips and the stat changes): the six of the inventory, and hearts, crit damage and luck when they change. What changes reads "100% → 110%", green for better and red for worse; a swap that changes none says **No stat change**. The server works them out (`items/StatPreview`: the items' own numbers on a copy of your sheet) and sends them again when they change.
- **Narrow windows** have your things on top and the rest under them. The two cards are drawn smaller before any of their text is left out.
- **Near the middle, not at the edges** like the inventory, because the mouse starts there. Nothing is dimmed and the game goes on.
- **One click swaps.** Esc or the inventory key leaves the new thing where it is. The first quarter of a second takes no click, so a double click on a chest destroys nothing.
- Playground: **Swap screen** on the page ITEMS. Each press offers something else.

## 2m. The rancher's book (`subagent/client/RanchBookScreen`, [RANCH.md](RANCH.md) §8)

One dark panel over the live view, the size and build of the start screen (§2j), because the meadow goes on behind it.
- **Top:** the rancher's face and one line, never more than two rows. It is the help: it changes with what the mouse is on. Under it the four tabs: **Pets, Ranch, Wanted, Skins**. Each is a `BookPage` of its own.
- **Pets, left:** a face for each Subagent, four to a row, scrolled by the wheel. Ivory edge for the one you picked, a star for the one that comes along, a bundle for a new one. Kinds you don't have are greyed and can be picked.
- **Pets, middle:** the one you picked as it is in the world, turning its head to the mouse. The mouse on it shows its record.
- **Pets, right:** three small tabs and two buttons. **Ability** is text. **Clothes** has the pieces you own, by where they are worn. **Skin** has this kind in every skin, and the three paints. Hats and scarves are drawn from their blocks, so a new piece needs no icon.
- **Ranch** (`ranch/client/RanchPage`): what you hold on top, then a card for each building with its level, what the next one gives, and its price.
- **Skins:** a row for each kind, a column for each skin, and the paints. A click on one you have turns to it.
- **The kitchen** (`ranch/food/client/KitchenScreen`) has a screen of its own, opened at the stove and built the same way. **Left:** the meals and treats, a star on what you can cook now, the level it needs on what you can't. **Middle:** the picked dish, what it needs and all you have. **Right:** what it gives (for the feast, the two you pick), whom it is for, the button, and what waits for your next run, each with an x that turns it into ingredients again. A friend's offer appears under it with *Take it* and *Keep mine*.
- **The sewing room's screen** (`ranch/sewing/client/SewingScreen`) is the same panel with its own four tabs, one for each thing in the room: **Outfits, Hats and scarves, Dye pot, Mirror**.
  - **Left, on every tab:** one of yours on a turntable, wearing whatever the mouse is on. Arrows go to the next one.
  - **Outfits:** a chip for each world with its cloth and crests, then a row for each piece and a column for each tier. Green edge: can be sewn now. Lit: the tier you have. A price is green where there is enough. The mouse on a column's name dresses the pet in the whole tier.
  - **Hats and scarves:** the same chips pick the cloth. **Dye pot:** what it has on, sixteen colours, *Wash*, and the three paints. **Mirror:** every piece there is; the ones not yours are dark, and can be tried on.
  - **Foot:** the room's level and what the next one adds.
- **The steps of the first visit** are a HUD box at the left edge (`RanchLessonHud`), built like the inventory's lesson (§2g): a pulsing star for the next step, green for what is done.
- **Holograms** (`ranch/client/Holo`): the ranch's one style for what floats in the world. A see-through slate panel with a clay line under it, the title in the display font, small gray rows, and icons with a number. It turns to you, stays as big on the screen up to 8 blocks away, and fades out from 11 to 16. What isn't built yet is a faint clay outline.

## 2n. Moving and sizing the HUD (`client/hud/HudLayout`, `HudLayoutScreen`)

**Decided** (james, playtest of 28 Dec: "scale with gui scale setting or maybe just let us adjust stuff independently like a drag and change size overlay menu"). Both.

- **GUI Scale sizes all of it.** Every part is placed in gui pixels. The layout screen has Minecraft's own GUI Scale button, so it is one place.
- **Thirteen parts move by themselves:** minimap, what to do next (§2u), Claude and the clock (with what he says), party frames, your voice, item tiles, moves, your Subagent's face (§2b), locator bar, Tokens, Claude's offers, the line for a branch or layer passed (§2x), the chat. Hearts, food, hotbar and boss bars stay Minecraft's.
- **The screen:** each part is a box. Drag it; scroll over it for 50% to 200% in steps of ten; right-click puts it back; *Reset all* puts everything back. In a world the real HUD shows under the boxes and follows at once, and the game goes on.
- **Buttons for the picked box** (**Claude's call**, asked for by james, 31 Dec): arrows move it a pixel (the arrow keys too, ten with Shift), − and + size it, *To front* and *To back* say what it lies over, *Reset* puts it back.
- **The panel can be put away** (james, 31 Dec): *Hide* or H, leaving one *Show panel* button in the middle. It also steps aside while a box is dragged.
- **What is not there stands in:** made-up friends (talking, hurt, down), your voice a few item tiles and a Subagent's face, so they can be placed alone or from the main menu.
- **Order:** untouched, every part lies where its GUI layer is. Once one is brought forward or sent back, all parts get depths of their own (`Part.raise`). Titles and screens stay over all of it. Vanilla's own parts can't be reordered.
- **Where it opens:** *HUD Layout...* in Minecraft's options, in the place of Telemetry Data, which this game has no use for (in a world and from the main menu); and the big one in the middle of the dial bench in the tinkerer's shed (`Dial.HUD`).
- **Kept** in `config/killclaude-hud.json`, as shares of the screen (and its layer), so another window size or GUI scale keeps a part where it was put. Never off the screen.
- **How:** a part's drawing stands between `Part.begin(g)` and `Part.end(g)`, which move and scale it about the corner or edge of the screen it belongs to. The minimap is Diorama's, so it is moved through its settings, and its sizes go in steps of 8.
- The voice and the item tiles stand under the party frames, as close as there are friends, until they are moved.
- Claude's box stands under the map while the map is where it always was. Once the map is moved, the box keeps its place and is moved by itself.
- Not moved with their part: vanilla's effect icons (they stay under where Claude's box is by default). Titles (§2v) don't move.

## 2o. Claude's offers (`client/hud/OfferHud`, [AI_DIRECTOR.md](AI_DIRECTOR.md) §4)

**Decided** (james, playtest of 28 Dec): the note that floats in the world stays, and the same offer also stands in the HUD "as a limited time reaction hotkey for accept or deny".

- A gold-edged box at the left edge: his heading, the offer in up to three lines, a line that runs out with the note (red and blinking for the last ten seconds), then the caps of the two keys (§1b; Y and N unless changed) with **Yes** and **No**. For what everybody must agree to, how many have.
- **The keys are ours** (`key.killclaude.offer.accept`, `.decline`, changeable in Controls). This is the one exception in a run to "no keybinds of our own" (COMBAT_AND_ITEMS §2), by james's ask. They only do something while an offer is open and no screen is.
- A key is as good as using the note or typing yes or no: the server checks that something waits for this player's answer (`Director.answer`). A dare needs no answer and gets no box.
- Only those it asks see it. It goes when the note goes.

## 2p. Down, watching, and the end of a run (`client/hud/GhostHud`, `RunOver`, `ResultsScreen`)

Asked for by james (playtest of 28 Dec): "improved ui for post game like dying and victory into credits screens. game over and ui for being dead temporarily and spectator mode". The design is **Claude's call**. These were vanilla titles and chat lines.

- **Down:** the screen's top and bottom go grey, and a red-edged box where the hotbar was says *You're down*, what brings you back (the server's own reason: the boss, the finished branch, the quiet), how many teammates are still up, and that you can fly meanwhile. The party frames stay.
- **Watching** (in a run you are not part of): the same box in oat, without the grey: *Watching*, and that the pause menu takes you back.
- **A layer is passed:** no ending and no title: a line at the top (§2x). The bands stayed far too long for something that is not an end (james, b6), and the title after them was still too much (james, 30 Dec).
- **The run is decided:** two dark bands close on the picture like the end of a film, with a line of the verdict's colour (gold for a win, red for a loss), the verdict four times the size between them, its second line under it, and a star that waits. A lost run's second line is what killed you (*Deleted by …*), each player their own; with nothing to name there is none (james, 31 Dec). It stays until the way out, eight seconds at most. On a win it clears when the Keeper conversation comes into view. Not for leaving, and not in the ending, which has its own.
- **Back in the hub, the page:** verdict and layer as the heading, then everything the chat says about the run (time, wools, rooms, enemies, chests, your damage and Tokens, finds, the seed) and *Continue*. Only after a win or a loss. The chat still gets the lines. **After a win the credits wait** for this page to be closed (§6a): they never open over another screen.
- One payload for these moments (`RunScreenPayload`: DOWN, OVER, RESULTS; PASSED is §2x).
- **Not built:** following a teammate's view by a key; a page with every player's numbers side by side.

## 2q. A hub person's screen (`client/hubscreen`)

The rancher's book (§2m) was the first. The storekeeper, the range's Claude, the museum's curator and the kit teachers get the same build ([HUB.md](HUB.md) §2b), from one kit, so they stay alike.

- **`HubScreen`** is the frame: the panel of 400 by 212, the person's face and one line, the gray foot, no pause, and it shuts when you walk off (`here()`). A screen draws its columns in `draw` and calls `about(...)` for whatever the mouse is on. **That line is the only help,** so everything that can be clicked says something.
- **`Grid`** is the left column: cells to pick from, the wheel, an ivory edge for the picked one, clay under the mouse, and a colour of your own for something rare.
- **`Parts`** has the rest: the `stage` in the middle with a `figure` that turns its head to the mouse or an `item` that turns (gray for what is not yours), its `captions`, `slot` with a question mark for what you don't own, rows of `text`, a `heading` and a `progress` bar for a task.
- **First seen on the practice range's screen** (HUB §2c). `Parts.item` had the item swinging out of sight and was fixed there. The figure, `slot` with a question mark and `progress` were still unseen then.
- **Built with it:** the storekeeper's ledger (`meta/unlock/client/LedgerScreen`: pages as a row of tabs over the grid, a switch for *all*, *to do*, *done*, an item on the stage, the task and its bar on the right) the kit teachers' screen (`world/hub/kits/client/KitScreen`: no grid, three stages side by side with a row of slots and a button under each) and the curator's bestiary (`world/hub/keepsakes/client/BestiaryScreen`: two pages as tabs, a figure in every cell and a cloth for who is still unknown). A robot has photographed all three. **The book is built on it too** since the ranch's step 1.
- **Tabs and buttons of ours** are a box of `SLATE_2` with the same edges as a cell: ivory for the one that is on, clay under the mouse. The ledger and the bestiary each draw their own for now; the next one is the moment to move them into `Parts`.

## 2v. Titles (`client/hud/Titles`)

**Decided** (james, playtest of b6: "one unified title presentation system"; Minecraft's titles clashed with our look, and the difficulty banner was drawn under other things).

- **One look for every big message:** a dark band a fifth of the way down the screen, an edge in the message's colour, the heading at twice the size, one line under it. It slides in and out.
- **Everything that was a Minecraft title is one of these,** without the sender changing: leaving a layer, waiting for the party, countdowns, the hub, the arena. The client stops Minecraft's title layer and draws what it was given, for as long as it was given.
- **Ours call it directly** (`Titles.show`): Claude getting worse. A branch or a layer passed is no title (§2x).
- **On top of everything:** above every other HUD layer, and over an open screen (inventory, map, chat).
- A newer title replaces the one showing.

## 2x. Passed (`client/hud/Passed`)

**Decided** (james, 30 Dec, of the titles for a wool and for a layer: "way to big and last too long i wasnt thinking of a whole thing covering it up it also makes it hard to see the keeper animation jumping out of the thing and hard to see to tfollow the keeper [...] more minimalist but still a celebration"). The look is **Claude's call**.

- **Nothing in the middle of the screen.** That is where the wool flies home and where the Keeper climbs out and walks off, and in third person where you stand. Both are one line at the top, in the middle, 30 gui pixels down: under one boss bar, over everything a title would cover.
- **A branch** (the wool lands in a hand): a dark strip 15 high and as wide as its words, *Line of Sight passed*, with a star and a rule under it in the wool's colour. **Two seconds.** A chime.
- **A layer** (the last boss is down): the same strip a notch grander: gold, bold, *The Terraces passed*, a star at each end, a gold rule running out to each side, and *Claude has more to show you* hanging under it, 26 high in all. **2.8 seconds.** The fanfare is the server's, as before.
- **How it moves:** it is stamped on a little too big, the words flash ivory, the star opens, the rule runs out from the middle; it fades upwards. It takes no input and is drawn under any open screen.
- **What it no longer says:** *Take it back to the monument*. The line under the minimap says that (§2u).
- It waits like a title while a crossing covers the screen (`Titles.hold`). It is a part of the layout (§2n). Everybody who is in the run or watching it gets it.
- **Sent as** `RunScreenPayload`: PASSED with the branch's name and colour, or OVER with the outcome NEXT.
- **Not this:** a run that is won or lost gets bands (§2p). On a win they give way when the Keeper conversation comes into view.
- **Seen by nobody yet.** It compiles; no robot photographs the HUD.

## 2y. People who talk (`client/SpeechBubble`, `talk`)

**Asked for** (james, 2026-12-31): "rework our npc dialog boxes to be more like our floating dialog boxes around the maps and just be better in general for conversations between npcs". How is **Claude's call**.

**The model** is the chat beside a build and the work order beside a damaged one (ROOM_KIT §4c, `ChatBubbles`): round light paper, dark letters, his star. Every box over a head is that now: Claude, the hub's people, shopkeepers, locals, Keepers, pets. Our dark box stays for what the game itself explains.

| Who | Paper | Before the name | Letters |
|---|---|---|---|
| Claude himself | Ivory | His star, in clay. Gray if the line began with the wrong face | Voice |
| Another Claude: the hub's people, shopkeepers | Oat | Their own face, from their skin | Body |
| A Keeper, a local, a pet | Oat | A green key, a brown house, a violet paw | Body |

- **The name stands over the line,** in Small, and a point under the box goes to the speaker's head.
- **Nobody covers anybody.** The newest line hangs over its speaker. The one before it slides up, as in a chat, or aside where the screen ends, and its paper fades a little. The rules are in `talk/BubbleLayout`, without Minecraft, so game tests hold them.
- **No name over a head** within six blocks of somebody who speaks: it was drawn into the middle of their line.
- **From behind** (CAMERA §3) the player's own head and back count as something in the way: a box goes aside or over them. In both views a box stays in the picture as long as its speaker's head is in it. In a Keeper conversation in first person, the held weapon also counts as something in the way.
- **A line is never cut off by the answer.** It has half a second for every ten letters and 1.7 seconds more, 2.5 at least. Then the next one speaks, and the line before stays three seconds longer.
- **It fits:** 124 font pixels wide, 190 if it would take more than four rows or brings its own (a haiku).
- **In shops,** price tags and floating stock cover dialogue where they overlap. The shelf item line and detail card also draw over dialogue. A box usually hangs a little towards the camera, and walls still cover it.

**In a scene, say a line with `Talk.say(who, line)`.** It answers how many ticks to wait before the next one. Don't hush whoever spoke before, and don't make up a time of your own. `hush()` is for a scene that is broken off. Who can speak is a `talk/Speaker`: Claude and the hub's people, locals, Keepers. Used by the first arrival (`Opening`), Claude and a Keeper (`WalkingClaude`) and the campfire.
**A new kind of speaker** calls `SpeechBubble.draw` at the end of its renderer, every frame, also with an empty line, and picks a `Look` or adds one.

**Trying it:** playground, page PEOPLE TALKING: **Claude and a Keeper**, **Claude and Porch**, **Three at once**. Robot: `KC_SELFTEST_ONLY=talk`, two minutes, pictures `talk_*.png` from behind and through your own eyes.

## 2w. Text has to fit

**Decided** (james, b6: "text not resizing to fit the window on different gui scales or just at all"). At GUI scale 4 in a small window the screen is 320 gui pixels wide, and a box made for 854 runs off it.

- **A box is never wider than the room it has:** `Ui.room(g, wanted, margin)`. Boxes at the left edge (Claude's offer, what he says) stop before the middle of the screen.
- **A line that must stay one line** is drawn with `Ui.fitted`: whole if it fits, shrunk down to 75% if that makes it fit, else cut with three dots. Anything longer than a label is wrapped instead.
- Used by titles, the party frames, the offer, down and watching, the end-of-run page, the layout screen. New HUD text uses them too; so do the chat and the item cards.

## 2t. Chat (`client/chat`)

Asked for by james (playtest of b6, 29 Dec): "write our own replacement for the minecraft chat that works with our ui and game so stuff doesnt overlap all the time with the out of place vanilla chat". How it looks is **Claude's call**.

- **Minecraft still receives, keeps and sends every message.** Only what is drawn is ours. So commands with their suggestions, the history on the arrow keys, links, other mods' lines (e4mc's, but for those our screens say already: [LOBBY.md](LOBBY.md) §3), typing to Claude and his lines all work as before. Enter opens it, slash opens it on a command (§6d).
- **The lines** stand bottom left, above the hotbar's row and under Claude's offers: 220 wide, at most 90 high, less on a small window. **In the small font** (§1a; james, 2026-12-30: "decrease the font size of chat but leave the chat window the same size so you can see more chat"): twelve lines where there were ten, and about a third more words in each before it wraps. Ivory with a shadow, nothing behind them (Minecraft's *text background opacity* still puts a dark bar there for whoever wants one, and *chat opacity* and *chat: hidden* still count). A line stays ten seconds and fades in the last one.
- **Open,** the lines get one of our dark boxes, which grows upward to twenty-six lines or the top of the screen, and the typing row sits under it with a clay edge and the star. What you type is in the body font, like every typing box. The wheel scrolls three lines (one with Shift), Page Up and Page Down a page; a clay mark on the right edge says how far up you are. Being a screen, the open chat may stand over the offer box and anything else.
- **Names:** a player's line reads `Name: words` with the name in teal, the way Claude's reads with his in clay (`Says.chat`). Minecraft's `<Name>` is gone.
- **It is a part of the HUD** (`HudLayout.Part.CHAT`, §2n): moved and sized in the layout screen, and the typing row and the list of commands come along. Minecraft's own chat width, height and scale settings do nothing any more.
- **Hidden** under our inventory and the pause menu, like the rest of the HUD. In the lobby it stays, lifted over the party's heads (§2h) (`CustomizeGuiOverlayEvent.Chat` is still asked, so whoever moved Minecraft's chat moves ours).
- **Not there:** the coloured bar and icon Minecraft puts beside unsigned or changed messages. This game is played with friends.
- **Playground:** HUD, **Chat** fills it with seven lines. `KC_SELFTEST_ONLY='chat'` does that, opens it, scrolls, moves and sizes it, about a minute.

## 2u. What to do next (`client/hud/GoalLine`)

**Decided** (james, 2026-12-29: "that small line below the minimap, a quest objective", after the first playtester asked what they were supposed to be doing).

- **One line under the minimap,** with a clay star: *Find a branch*, *Get the wool in here*, *Bring the wool back*, *Put the wool in the monument*, *Open the big chest*, *Find another branch*, *Ring the bell, or do the last branch*, *Ring the bell*, *Talk to the Keeper*. Claude's face moves down to make room.
- **One source.** The run writes it once (`Run.next`, sent in `RunStatusPayload.next`); this line and the pause screen's *Next:* (§6) both show it, so they can't disagree. A new step is a new `killclaude.pause.next.<id>` and a case there.
- **Inside a branch it is the branch's own goal** for the step the party is at: *Ring every bell once*, *Win the fight in the works*, *Beat The Grandfather*, *Take the wool on the balcony*. The branch writes them with its hints ([ROOMS_AND_PUZZLES.md](ROOMS_AND_PUZZLES.md) §4b); nearly every branch has them. One without says *Get the wool in The Firework Shed*, by its name. A goal says what to do and never how: that stays a hint, and is only given when asked for.
- **In the hub, before a first run,** the same line says the opening's errand (STORY §2c): *Talk to Claude*, *Talk to the ranch hand*, *Find Claude at the gate*. One mark on the locator bar goes with it, and the hub's places are left off the bar until then. It hides while the gate's card is up.
- **Playground:** HUD, **Goal lines** shows every written goal here, one a press. A robot read them all for length; **no person has seen them in a run.**
- **Only one thing at a time,** and the order is the one a first run should take: wool in hand comes before everything, then the big chest that the first wool opens, then the next branch.
- **It blinks ivory for two seconds when it changes.** Nothing while there is nothing to do: in a boss fight, in the ending, once the run is over.
- **A part of the HUD** (`HudLayout.Part.GOAL`, §2n). Once it is moved, the face goes back up.

## 2l. The crosshair (`client/hud/Crosshair`)

**Decided** (james, 2026-12-28): not Minecraft's crosshair any more, and the marks for tools go with the new one. The design is Claude's.

**A dot, and round it a frame that says what is in your hand.** Ivory with a slate edge, so it reads on snow and in a cave without Minecraft's inverted colours.

| In hand | Round the dot |
|---|---|
| Nothing, or anything not named here | Nothing |
| **A gun** | **Iron's Arms' own crosshair,** with nothing of ours on it: no dot, hit mark or bar (**Decided**, james, 2026-12-28: "get out of the way") |
| A blade or a whip | An edge on each side |
| A magic weapon | Four sparks |
| Something to throw | Two rungs below, to aim over |
| Tool Use | Four corners. Faint with nothing in reach, teal on what it can take (a loose object, or a Stub in the ground), closed in round what it holds. The server says which (`ToolGripPayload`), because only it knows what is loose and light enough |
| The Hookshot | One pixel. Its marks are on its targets, in the same corners: teal takes you there, **gold** brings it to you, a grey one with a number is too far, small diamonds are the other anchors |

- **You hit something:** four strokes flash across it. Ivory, gold for a critical hit, red and larger for a kill.
- **A thin bar below** fills while a magic weapon's big spell comes back, or any held thing with a wait of 0.8 seconds or more does.
- **No clay here.** Orange in the world is an enemy's attack (§1.5). That is why the Hookshot's second mark went from orange to gold.
- It is still Minecraft's own layer (`wrapLayer`). Seen from behind it stays in the middle, and the player's look is turned onto what it is on; a red point marks where a shot ends if something is in the eyes' way ([CAMERA.md](CAMERA.md) §3). Seen from the side it is the pointer the mouse moves, with four white corners round it and three pips leading to it from your head (`Crosshair.pointer`, [CAMERA.md](CAMERA.md) §3b).
- F3 still shows Minecraft's axes.
- **Art:** `art/gui/crosshair.py`; edit the script, not the PNGs. A resource pack can replace each part under `hud/crosshair`.
- **Test:** `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=crosshair scripts/cloud-client.sh` holds each kind of thing and takes pictures.

## 3. Minimap (2026-12-27)

[Diorama](research/DIORAMA.md) draws the ground as a small slanted model; we decide when it shows and how it looks at a place, and draw our frame and
marks over it (`client/map/Minimap`). No waypoints of its own, mob radar, text or compass letters, and no map outside combat zones, which the hub is one of.

- **Where:** top right, 72 pixels plus a dark and a clay line, so 76 like the difficulty box, which stands right under it. Not in a place seen from the side ([CAMERA.md](CAMERA.md) §3b). The effect icons go under both.
  When a boss bar needs the room, the map moves down and the rest follows.
- **North is up.** You are the arrow in the middle.
- **Marks** are what the locator bar has (§2a): your goals with their icons, teammates as their faces, dimmed when they are elsewhere, a downed one blinks red. What is off the map is held at
  its edge, in its direction. A goal you stand on is left out. The hub's places are not on it: too many for 72 pixels.
- **Two views, and the level says which** (`Site.mapInside`):
  | View | For | Shows |
  |---|---|---|
  | From the sky | Open levels | All the ground that is loaded, 72 blocks across |
  | Inside | Sealed branches, big buildings, caves | The level cut off 2 to 5 blocks above your head, and only what you have seen, 48 blocks across |

  The map can't tell by itself: it goes by the light, and most of our roofs are glass. **Whoever builds a sealed level sets `site.mapInside = true`; a big
  building or a cave in an open level gets a box in `site.mapInsides`.** Small houses don't need one.
  **A room that asks you to remember what is on the floor** gets a box in `site.mapHidden`: no minimap and no big map there (the Toy Chest's marble room).
- **The mail tubes show on both maps** (user, 2026-12-29), orange with a dark copper edge and a ball over each station (james, 2026-12-30: "orange lines on the map instead of white") (`client/map/MapTubes`). Diorama draws blocks and the
  tubes are none, so we draw them over its ground from the world's `TubeNet`: a new line or a moved station shows by itself. Not on the minimap under a roof.
  On the big map a station's name shows while you point at its ball.
- **Every run starts blank.** Levels stand in the same place each run, so the map is kept in memory only and dropped when a new run starts (`run/MapFeed`).
- **Yours alone:** what a teammate has seen inside a branch does not show on your map.
- **Cost:** pictures and times from `scripts/cloud-client.sh roomShots -Proom=map:<level>[/<spot>+<spot>]` (`client/dev/MapProbe`).

### The big map (user, 2026-12-27)

**M** opens it, in the hub and in a run, and closes it again (`client/map/LevelMapScreen`). In the hub the key stands in the minimap's corner, so you learn it there.

- **Only the level you are in** (user: "just make sure they can only see the zone they are in"). The map ends at the level's edge and can't be dragged past it. In a branch
  you see the branch, in the main area the main area.
- **Blank with every run,** as the minimap is: it is the same memory. Only what has been loaded shows, and inside only what you have seen.
- **Marks:** your goals and the hub's places as icons, teammates as their faces. **A name shows only while you point at its icon,** in every world (user, 2026-12-27): all of them at once hid the map.
- **In the hub, a click on a place's icon takes you there** (user, 2026-12-27). You arrive outside, looking at it. At the gate never in the gate itself. Only on this map,
  and only in a hub: the server checks (`Hub.travel`). A place says where you arrive with the `way` of `site.place`; the game test `mapsShowOneLevel` checks that you can stand there and walk on.
- Drag to move, scroll to zoom. It opens on you and everything that is marked. The game goes on behind it.
- **Ours, not Diorama's own full map:** that one has buttons for waypoints, dimensions, drawing, saving a picture and teleporting, and no way to keep it inside a level.
- **The key is Diorama's** "open map", so we still add none of our own (COMBAT_AND_ITEMS §2). It can be changed in Controls.

Not built: something a Layer Map item would add to it; a map that lies on the hijacked layer.

## 4. Iron's Arms HUD

Still open. How much of its ammo HUD and crosshair can be restyled through its client config, and how
much do we draw ourselves (hiding its `ammo_hud` layer)? Its default look is already close to vanilla,
so leave it alone unless it collides with three heart rows.

## 5. What exists

| Built | Not yet |
|---|---|
| The skin (§1), everything in §2a to §2g | Minimap (§3) |
| Token count, Hookshot aim | Pickup card |
| Damage numbers, hit effects | Spell effects redrawn at 16 pixels a block, hard edges, few colours (they are too detailed next to this) |
| Playground: the HUD console, with *Claude's offer*, *Game over*, *Victory* and *Down* | Items redrawn where they look off beside it |
| HUD layout (§2n), offers with keys (§2o), down, watching and end screens (§2p) | |
| Main menu, join screen, pause menu, invite lobby screen ([LOBBY.md](LOBBY.md)) | An edge colour for each layer |

`art/gui/ui_sprites.py` draws the skin, the faces and the Tokens; `art/gui/hud_sprites.py` the mobility and locator icons. Edit the scripts, not the PNGs.
To see all of it: `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=hud`.

## 6. Menus (2026-12-27)

Minecraft's own menus are replaced (`client/menu`). What each button
does is in GAME_DESIGN §2.1.

- **Main menu** (`MainMenuScreen`; **Decided**, james, 2026-12-28, out of four styles): **the floor plan.** Claude's drawing of a house lies on the left, white lines on
  blue paper, and every room is a button (`FloorPlan`). The room you point at turns clay and your own head walks into it. Language, accessibility, mods and What's new (§6c) are four icons on the sheet's edge, and in the corner
  stands who drew it. Only the main menu and the pause menu look like this; the screens behind them keep §1's buttons.
  - With a run to go on with, **Continue** takes the big room and Singleplayer moves to a smaller one. After the win there is one more, not built yet: *What should we build next?*
- **Behind it, Claude at his workbench** (`client/menu/workshop`), live: he builds the Terraces' garden block by block under a lamp and starts over when it is full.
  - **He answers what you point at.** He looks up and says something (`killclaude.menu.say.<room>`), and whoever would play stands on the little world: you, a party of four, the dummies. The lamp dims for Quit.
  - **The first time after starting the game** it is dark and says *Press any key*, which turns on the lamp. Singleplayer, Continue and Host Multiplayer fly into the little world.
  - **Before the win a gray block turns up** after a while, the lamp goes cold, and he says *"I didn't put that there."* He throws it out. It hints at Grok and never names him (STORY §2b).
  - It needs no world: boxes with our world models, players' skins and Minecraft's blocks, drawn with two shaders of its own (`shaders/core/workshop*`). It moves nothing when Minecraft's Panorama Scroll Speed is 0.
  - **The legal line stands under the plan,** as wide as it, on the dark and off the bench. Where the full size has no room it is written smaller, in whole screen pixels. Only a window with nothing left under the plan (854x480, 1280x720) keeps the old way: bottom right on the dark screen, and gone once the lamp is on.
  - **Nothing lies over anything else** (asked by james, 2026-12-29). Visitors stand in a row along the front edge of the lowest terrace, before the garden, so nobody is inside a tree whatever is planted.
    A room's tooltip opens under the room, never over Claude or his bubble. The name of a small icon is written in the corner, in place of who drew it. Your head stands between a room's drawing and its door; in a narrow room, and in the pause menu's low ones, it takes the drawing's place.
    Beside a plan that takes most of a narrow window (4:3, 5:4) the view steps back until the bench fits, and the bubble has shorter lines.
- **Two looks** (**Decided**, STORY §2a), picked from the save by `Menus.saved()`:
  | | Before Claude is saved | After |
  |---|---|---|
  | Logo | **ClaudeCraft**, painted by DALL-E Mini, an image model of 2021 that could not spell (**Decided**, james, 2026-12-28: the readable one of three) | **Kill Claude**, straight and warm |
  | Music | *Ward*, then *Taswell* on loop | *Wait*, then *Taswell* on loop |
  | Workshop | Night. The other worlds are under sheets, the Host Tower is in scaffolding | Morning. The sheets are off |
  | His first line | `killclaude.menu.line.before.<n>` | `killclaude.menu.line.after.<n>` |
  To add a line, add the next number to the lang file; nothing else needs changing.
- **Why ClaudeCraft** (user, 2026-12-27). It is the name of the place where Claude shows off what he has
  built, and Grok has redone the sign. After the win Claude renames it Kill Claude (STORY §2a).
  The window title and the mod name are Kill Claude throughout.
- **Music** (user, 2026-12-27). `sound/client/MenuMusic`: C418's tracks from the player's own Minecraft files; we ship no audio. It plays
  everywhere outside a world and in the invite lobby, under the Music slider. The song carries on from the
  menu into the lobby, through the loading screen, and stops when the party leaves for the game, where [SOUND.md](SOUND.md) §3 takes over. (Minecraft stops music when a world loads and
  when you change dimension; two mixins hold it back for our songs only.) Coming
  back from a game starts it over.
- **Never two songs at once** (`OneSong`), ours or Minecraft's. Plugging in headphones restarts the sound engine; the first song then starts again
  instead of giving way to *Taswell*. The menu robot listens to the sound channels all the way through and fails on two.
- **When it switches.** `Run` calls `Home.saveClaude` when a whole run is won, never in practice. Until the ending is
  in `Layers.ENDING`, that is the win of the last layer. The flag is in the host's save, so a guest's own menu does not change yet.
- **Join a friend** (`JoinFriendScreen`; asked by james, 2026-12-29: ours, not Minecraft's address screen). A second sheet of the blue paper lies where the plan lay, and the bench goes on behind it.
  One line to write on, **Paste**, **Join** and **Back** as rooms. An invite link that is already in the clipboard is filled in and said so; what is pasted loses its `https://`, brackets and spaces.
  Connecting is the inside of the gate with how far it is and Cancel (`mixin/client/ConnectScreenMixin`); a failed connection is still Minecraft's screen. `gradlew runMenuSelfTest -Ponly=join` checks it at four window sizes.
- **Continue** says which layer the run is in and how long it has taken, and leads straight back into it. With friends you go through Host Multiplayer and the hub's gate instead; its tip says so.
- **Pause menu** (`KcPauseScreen`; **Decided**, james, 2026-12-28). Left, a small floor plan like the main menu's: Back to game, Items, Map, Settings, Mods, Achievements ([ACHIEVEMENTS.md](ACHIEVEMENTS.md)), Invite friends or Copy address, with friends Players, and Save and quit (a guest: Leave the party).
  Someone who watches has Back to the hub instead of Items. No advancements, statistics or Open to LAN.
  - **Right, how the run stands** (`client/hud/RunPanel`): the layer, the mood and the temperature, the time, each branch with its wool, and one line that says what is next. Alone you see your items; with friends everyone's health, Tokens and items. In the hub it is shorter.
  - **Alone the game stops** and goes a little darker. With friends it goes on, says so, and nothing is dimmed.
  - The server tells the client once a second (`RunStatusPayload`, from `run/HudFeed`). Playground: *Pause screen* on the HUD board, then Escape; with *Party* it is the one for friends.
- Ours extend vanilla's `TitleScreen` and `PauseScreen`, so a widget can still be added from
  `ScreenEvent.Init.Post`. `Menus` swaps only the exact vanilla classes.
- **Art.** The logos come from `art/logo/make_logo.py`, which also says how ClaudeCraft was painted, and the plan's small drawings from `art/gui/menu_sprites.py`; edit the scripts, not the PNGs.
  Settings and the other vanilla screens have the Host Tower behind them: six faces taken in the real level and put in vanilla's own panorama files,
  `gradlew roomShots -Proom=level:terraces/shore -Ppanorama`. Take them again when the lake or the tower changes.
- The window is titled Kill Claude (`mixin/client/WindowTitleMixin`) and has our icon, the tower's face.
- **What else showed Minecraft** (`Leftovers`): tutorial, recipe and advancement pop-ups and the advancements screen never open, and advancements are never announced in the chat. Our own achievements: [ACHIEVEMENTS.md](ACHIEVEMENTS.md).
  Vanilla text that names Minecraft or its server list is overridden in `assets/minecraft/lang/en_us.json`. What NeoForge shows first, its own small window with the fox, stays: it is up before any mod runs.
- **While the game starts** (`client/loading/Startup`; asked by james, 2026-12-29). In place of Mojang's red screen, three logos go by as on the console editions, each out of black and back into it:
  Mojang's old red one for 0.9 seconds, **Microsoft Studios** for 1.1, then the studio that made this, **You're Absolutely Right! Games**, "a wholly owned subagent", for 2.4.
  **Our logo is the last screen** (james, 2026-12-30: the gate with its loading bar is gone). It stays for as long as something is left to load, and only then a thin clay bar comes up under it, so a
  machine that is done in time never sees a bar. Then it goes to black and the main menu comes out of it. The loading goes on behind the logos, so they cost no time on a slow machine.
  A later load (new resource packs, F3+T) has only our logo and the bar. Nothing on these screens may use the font, a sprite or a translation: those are what is loading.
  - **The logos are pixel art** (james, 2026-12-29). Ours is in a 5 by 7 alphabet of our own, from `art/gui/loading_logos.py`. The game draws them at whole multiples of their size.
    Microsoft Studios and Mojang are the logos the Xbox 360 Edition's trailer opens with, on white, each taken from a frame of it and made small (james, 2026-12-29: the real ones, and Mojang's old one, not the one in the game).
  - `mixin/client/StartupOverlayMixin` swaps the overlay as it is set; NeoForge's first window is closed at the end, as NeoForge would.
  - The menu robot keeps `startup_*.png` of each part.
- **A world that loads** (`client/loading/Loading`; asked by james, 2026-12-29: no vanilla loading screen after Play). Minecraft's four screens between Play and the hub, reading the save, leaving the world before (one frame, which `disconnect()` shows even from the menu and before connecting to a friend), starting the world and waiting for the land,
  are the inside of the gate (`Swirl`, the same picture as §2j) without a break: it starts bright and settles, and shows no words, chunk map or percent. After 2.5 seconds the star that means *wait* stands at the bottom.
  When the land around the player stands, or 1.5 seconds after the ground under them does, the light opens from the middle onto the place, as the gate does on a run.
  Saving and quitting has it with its words, and so has any change of world the gate or a crossing does not cover. `Loading` swaps only the exact vanilla classes and extends them.
  The menu robot takes `loading_*.png` of each and fails if one of Minecraft's own shows.
- **Dev builds** have two small buttons, top right: "Dev: worlds" opens other saves, and "Dev: flip look" shows the
  other version of the menu, music included, without winning.
- **Credits** stand in §6a, **What's new** in §6c.
- **Test:** `gradlew runMenuSelfTest` presses the buttons, opens the save both ways and takes screenshots
  of both looks. `-Ponly=menu` looks only at the menu itself, in about a minute.
  `-Ponly=photos` takes every state with every button pointed at, at twelve window sizes and GUI scales (`-Psizes=1920x1080@3,...` for others; without a screen `KC_SCREEN=3440x1440`). It checks nothing: look at the pictures after changing the menu.

### 6a. The credits

**Decided** (james, 2026-12-28): brief, skippable, and nearly everything is credited to Claude, over and over, as a certain kind of director does it. james is
**DrBiznes** there, never by another name. **Gemini Neon** is named for its world work. The rest is Claude's call.

- **The text is one file,** `assets/killclaude/texts/credits.txt`, beside where Minecraft keeps its own. Its top explains the format. It is not in the lang files, because order and layout are the point.
- **When:** 8 seconds after a winner arrives in the hub, on every win, and only for runs that count (`credits/Credits`). Never over a screen the player has open. Also behind **Credits** on the main menu, where a button leads on to Minecraft's own.
- **About 50 seconds.** Escape or **Skip** ends them, Space hurries them. Each player has their own and the world goes on behind them, so nobody waits for a friend.
- **No spoilers:** lines marked `!` (Grok) appear only once Claude is saved, and until then the logo is ClaudeCraft (STORY §2b).
- **Music:** *Wait*, as on the menu after the win. On the menu its own song goes on.
- New people or parts of the game: add a line. The last joke counts the Claudes by itself.

### 6b. The mouse cursor

**Decided** (james, 2026-12-28): our own cursor, on a mod that every player needs, in a resource pack that is on by itself.

- [Minecraft Cursor](research/MINECRAFT_CURSOR.md) shows it and picks the shape: an arrow, a hand over what can be clicked, a fist while dragging, a beam in text, a spark that turns while something loads,
  an arrow with a sign when a click would move a whole stack or does nothing.
- **The look:** ivory with a slate outline and one part in clay, the colours of the rest (§1). The three arrows point with the same corner, so nothing jumps when a sign appears.
- **The pack** is `src/main/resources/resourcepacks/cursors`, put in by `client/Cursors`. It is always on. A player's own cursor pack goes on top of it, and size and single
  shapes are in **Controls > Mouse Settings**, which the mod adds to.
- **Art:** `art/gui/cursors.py`; edit the script, not the PNGs.

### 6c. What's new

**Asked for** by james, 2026-12-28: a changelog in the game, behind a button on the main menu, as a screen and not a place in the hub. The rest is Claude's call.

- **The text is `docs/CHANGELOG.md`,** written by hand in words for players, and never a second time: the build (`changelogText` in `build.gradle`) puts it in the jar as
  `assets/killclaude/texts/changelog.md`, from its first version on. Not made from commit messages, which are written for us and would read badly. No network is needed.
  How to write a line stands at the top of that file.
- **`changelog/Changelog`** reads the Markdown: versions, headings (a line that is all bold), changes, changes under a change, sentences over several lines, bold, and the `**(fix)**` mark.
  It drops commit ids, brackets around them, and links into our docs. `ChangelogGameTests` holds it to that with the real file.
- **The button** is the fourth icon on the plan's edge, a page, beside the version it tells about. It has a clay dot until this version's notes have been opened once
  (`config/killclaude_notes_read.txt`).
- **The screen** (`changelog/client/ChangelogScreen`) is an ivory page (§1): versions down the left, newest first, with a star on the one you have; the chosen one on the right.
  It opens on yours. A version with several headings lists them under its name, a click scrolls there, and the one you are reading is marked.
  Wheel, a bar to drag, arrows, Page keys, Home and End scroll; left and right change the version. Fixes begin with a green *Fixed:*.
- **One entry per version.** The star is on the entry of the version you have, and the dot comes back with every new one. A build named `0.2.0-b5` still reads the entry `0.2.0`; from 0.2.1 on there are no such builds ([CHANGELOG.md](CHANGELOG.md)).
- **Test:** `gradlew runMenuSelfTest -Ponly=menu` opens it and takes `changelog*.png`.

### 6d. Starting options (`client/FirstOptions`, james, 2026-12-28)

Six of Minecraft's settings start differently in our game, and voice chat's keys ([VOICE.md](VOICE.md) §2, the fourth set):

| Setting | Minecraft | Ours | Why |
|---|---|---|---|
| Field of view | 70 | 75 | |
| Render distance | 12 chunks | 18 | What the worlds are built to be seen at (james, 2026-12-30) |
| Chat: text background opacity | 50% | 0% | No dark bars behind chat lines |
| Open chat | T | Enter | T sits beside the reload key and got pressed by accident. Slash still opens chat with a `/` |
| Sprint | Left Ctrl | Left Shift | As in most action games (james, 2026-12-28) |
| Sneak | Left Shift | Left Ctrl | The two swap, and only if both are still where Minecraft has them |

- **Set once per game folder,** on the first start, before the main menu. A file in `config/` (`killclaude-first-options.txt`) remembers it. Delete it and they are set again.
- **Only a setting that still has Minecraft's value is changed.** So a folder from an earlier playtest gets them once too, and whatever its player had changed stays.
  The one thing this can't tell apart is a player who chose Minecraft's value on purpose: they set it back once, and it stays.
- **After that the game never touches them.** The player's own changes hold.
- **A folder that had the earlier ones gets only what is new:** the file counts the sets. Render distance is the third.
- **The last lever in the tinkerer's shed** sets the bench's options to these again, whatever they are ([HUB_PEOPLE.md](HUB_PEOPLE.md) §5).
- **"Reset" in the controls screen gives our keys,** not Minecraft's (`KeyDefaultAccess`).
- **The game starts in a window,** as Minecraft does (james, 2026-12-31). A folder that was set to fullscreen before stays so.
- None of our own keys is on Enter or slash. Screens that take Enter (a name, an address, the playground's search) are open at the time, so chat's key doesn't reach them.
  The lobby screen opens chat on both keys itself.
- Nothing of ours reads Shift or Ctrl by themselves: hints say "sneak" or show the key that is set, and the game asks whether the player sneaks. Shift-click in a screen is Minecraft's and stays on Shift.
  The playground's Q doesn't open the menu while Ctrl is held, so not while sneaking.
- **The file counts the sets it has had** (`sets:2`). A later set of starting options reaches a folder that had the earlier ones without setting those again.

### 6e. First-time setup (`setup`, james, 2026-12-30, in 0.2.3)

The first start of a game folder opens on our own setup where the main menu would, and never on Minecraft's question about its narrator. Four short pages with a way back and a way on.
**They are controls, not reading** (james, 2026-12-30: "less writing and recommendation text, more utilitarian"): one plain line a page at most, and whatever else there is to say is a tooltip.
What a page sets is set at once.

| Page | What it asks | Why it is there |
|---|---|---|
| **Claude** | One line: what a layer costs on the normal model, his caps per run and per month, and that a stand-in plays him for free without a key. **Get a key**, which opens Anthropic's page for keys, and a box to paste one. Saving a key switches him on. **Not now** goes on without | He is the game's main feature and the only thing that needs an account elsewhere ([AI_DIRECTOR.md](AI_DIRECTOR.md) §8) |
| **Screen** | The size of menus and HUD, with ours picked already, fullscreen, brightness, and **Look at the HUD and move its parts** (§2n) | james: Minecraft's own size is "too cramped" |
| **Comfort** | First person or third person, field of view, volume of everything and of music, mouse sensitivity, and the way to the camera's movement and shake ([CAMERA.md](CAMERA.md) §5) | |
| **Voice chat** | On or off, open microphone or hold a key; both start as we recommend ([VOICE.md](VOICE.md) §1). Which microphone, with a bar that moves when it hears you. Only with Simple Voice Chat installed | james, 2026-12-30: set up the mic here |

- **The size we pick** (**Claude's call**; james asked for "3 or 2"): one gui pixel for every 360 of the window's height, never under 2 and never more than fits. That is 3 at 1080p, 2 at 720p, 4 at 1440p,
  where Minecraft's "auto" gives 4, 3 and 6. It is set when the setup opens, and only if the size still is "auto": a size somebody chose stays.
- **Once per game folder.** `config/killclaude-setup.txt` remembers that it was gone through to the end; delete it to see it again. Until then every start opens on it. On the first start there is no way out but through, and Escape does nothing.
- **Again at any time:** Options > **Setup...**, top left beside Camera. There Escape and Cancel leave it.
- **Robots and dev worlds never get it** (any `killclaude.dev.*` property set), nor Minecraft's question. `-Dkillclaude.dev.setup=true` shows it anyway. The plain `runClient` gets it, as a player would.
- **§6d still sets its starting options first,** with no questions.
- **The key box** takes only an Anthropic key (it starts with `sk-ant-`). Another provider is set up in the options, and the page says so.
- **Not there:** language (we have one), less flashing (no switch of ours that our effects obey yet), a picture for brightness, and Minecraft's narrator, whose question we took away:
  it is still in Options > Accessibility, and Ctrl+B switches it on from anywhere.
