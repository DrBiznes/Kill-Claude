# Saving a run: what a builder has to do

A run can be left and picked up again ([GAME_DESIGN](../GAME_DESIGN.md) §2.4a). This page is for whoever adds something to a run. The code is `run/save`.

**When it is written** (`run/Saving`): in a quiet main area: as soon as a new run stands, within a second of anything that happened, every ten seconds for the packs, and right before a door, a fight or the finale. `Run.quietNow` decides. A fight the whole party has walked away from (80 blocks) doesn't hold it up, and starts over for whoever comes back. Quitting in any other moment leaves the last save as it is.
**When it is gone:** when the run is won or lost, when it is given up, and when a new one starts. Practice and the playground's shortcuts are never saved (`run.counts()`).
**Only in the same build** (**Decided** by james): a run saved by another build is dropped when the save is opened, and the menu doesn't offer Continue for it. So nothing here has to read what an older build wrote. Unlocks and hub progress have files of their own and stay ([PROFILE](PROFILE.md)).
**The way back** (`RunManager.resume`): the hub's gate, Continue on the main menu, or "Go on" on the playground's PLAY A RUN board. A run that was put aside ends as `Outcome.LEFT`, which is neither won nor lost, and `run.id()` stays the same.

**Where things are**

| What | Where |
|---|---|
| What happened at a spot of a level | `live.facts()`, which is `run.facts().at(site.id)` |
| What the party did in the run as a whole: wools, big chest, clock, results | `run/Progress`, plain fields, because the clock changes every tick |
| What a player has left in a chest, and the director's notes on lids | `rooms/chest/Chests`, one save part for each level: `chest_loot.<level>`. That they opened it is a fact, `loot_chest` or `supply` |
| What a level needs for the moment: a boss that is alive, when a button was last pressed | `live.memory()`. Never saved |

**Kinds in use:** `fight` (won), `chest` (level chests), `loot_chest`, `goods`, `supply` (each with the player; a money stash without), `shrine`, `chance` (a player's tries and wins at the Shrine of Chance, numbered), `smile`, `plate` (pressed for good; for a held plate, somebody went through its door: ROOM_KIT §5a), `trace` (lunch, fishing), `progress` (hook, garden), `lost` (the lost Subagent, helped; also with the player).
A new kind goes on this list. A game test checks that every spot has an id of its own.

## The idea

- **Facts, not the world.** The seed builds the same levels again. A save adds what the party did in them.
- **One place for facts.** `Facts` holds "this happened here", with a count or with who did it. All of it is saved. Content that notes its state there needs no save code.
- **One way to set up.** A level sets itself up from its facts. A new run has none, a run you return to has some. There is no second path for loading that could be forgotten.
- **Nothing is saved in a fight or a branch** (**Decided**, [PLAYING_TOGETHER](../PLAYING_TOGETHER.md)). Quitting there goes back to just before.

## What you do

| You add | You do |
|---|---|
| A chest, shrine, shop shelf, secret, anything used once | `live.facts().mark("chest", id)`, or with the player if each has their own. In setup, ask `has` and show it used |
| Something that is counted | `add("smile", "found", 1)` |
| A random choice | Draw it from the run's seed. If somebody else chose it, as the director does, it goes into a save part |
| A field in a class that holds run state | `@Saved("facts")` or `@NotSaved("why it may be lost")` on it. A test fails until one is there |
| State that is not a fact, like a plan | One `SavePart`: an id, a version, `save`, `load`. Hand it to `run.keep(part)` once, before you use it: if the run goes on from a save, it is loaded when `keep` returns |
| A door, a water level, anything a fact changes in the level | `site.onSetup.add(live -> ...)` puts it as the facts say. The doors of won fights and finished branches, used chests and shrines, and wools need nothing |
| Something that starts a fight | Think of leaving between the two: work out what comes next from the facts, so an unwon fight starts again (`GardenLessons.tick`) |
| An item | Nothing, if all it knows is in the stack's components. Otherwise it is state of the player and belongs in their pack |
| A move a branch lends | Nothing: `site.lend`. It comes from where a player is |
| An enemy, a boss, a fight | Nothing. Only the win is a fact |

**Rules**

1. **Names are authored ids,** never a block position, an entity id or a place in a list. Those change when a level is reworked. Don't rename one that is out.
2. **Note the fact in the same tick as what it pays.** Otherwise a save between the two gives it twice, or never.
3. **No effects on the way back.** Setting up something already done opens the door and says nothing: no title, no sound, no pay.
4. **`load` reads everything first and changes itself last.** If it throws, that part is left out and the run still opens.
5. **Never the API key,** in any part.
6. **The director's part** holds his plan, the cards he played and what he has spent. On coming back he is not asked, or paid for, again for what he already chose.
   **Built** (`ai/Director`): also what he has seen, so nothing is announced twice, and a bet somebody took. A note nobody has answered, and a plan still on its way, count as never made.

## Into the next layer

A won layer that isn't the last ends as `Outcome.NEXT`. Each layer is a `Run` of its own with the same `run.id()`, made from a save for the next layer. That save is written the moment the last fight is won, so quitting
there loses nothing. The levels are built while the party is still in the arena, and nobody passes through the hub.

- **`SavePart.carry()`** says what of a part goes along. Without it the part begins empty, which is right for everything that belongs to a level. The run's totals need one, or they start again at zero.
- Packs, results and the difficulty go along. Tokens, wools, facts, chests and the shop don't (`RunPack.broke`). Everybody arrives alive and healed.
- **The party stays until it talks to the Keeper** (`Run.keeperWaits`, `askKeeper`). The save for the next layer is written at the win and again at the crossing, so what was bought in between
  comes along unless the game is quit in between. While the Keeper waits the run ticks as before the fight: the clock runs, people can go down, and a wipe ends the run and deletes that save.
  Nothing leads into a branch any more, because the next layer is being built and may need a branch's ground. Stages of the ending don't wait for anybody.
- `progress.ticks` and the other results count over the whole run. `progress.placed` holds this layer's wools, `progress.woolsBefore` the number of all earlier ones.
- What is drawn from `run.seed()` differs in every layer. `run.runSeed()` is the one players see.
- The crossing waits for the party to be seen going (`Films.leave`, about 2 to 3 s; CAMERA §4d). The run ticks on meanwhile, and nothing is handed over before those ticks are up.
- `RunEvent.Over(NEXT)` is told at the crossing. If the party leaves before it, that is `Over(LEFT)`.

`runRunSelfTest -Players=2` plays two layers in each run, and leaves on the way in every second one. `-Pwhole` plays a run as the hub starts it, through all of `Layers.ROUTE` and the ending, and checks what the profile keeps.

## The ending

The stages after the last layer (`Layers.ENDING`, [FINALE](../FINALE.md)) are runs like a layer's, with `run.stage()` true. What differs:

- **Saved only as each stage begins,** by whoever won what came before it. A run left inside a stage starts that stage again.
- **`run.finishStage(ticks)`** ends one: `NEXT`, or `WON` after the last, which saves Claude at once and lets the party stay for so many ticks. The next stage is built while they play this one.
- `run.layer()` stays the number of the last layer, and the difficulty's clock stands still. `run.finalBoss()` is null; `run.beaten()` names the final bosses so far, in order.
- The dead wait for `run.reviveAll()`. They don't get up by themselves.
- A run started in the ending (`/killclaude run ending <stage>`) is practice. Practice never saves Claude.

**What a run leaves in the profile:** at each layer's end its world as beaten and its final boss as freed; branches as their wool is taken; at `WON` or `WIPED` a run played, at `WON` also a win; at `WON`, `WIPED` or `QUIT` one page in the lighthouse's log. A stage is no world: it gets no visits, wins or time.

## How it is stored

One file, `killclaude_run.dat`, in the host's save folder: format, build, the choices (`RunChoices`: the layers of the run and which one this is, seed, map, the branches as dealt, the final boss), the parts, and one pack for each player
(`PackTag`, the same `RunPack` that brings back somebody who dropped out). Written on its own thread to a new file that then
replaces the old one, so a crash leaves a whole save. No backup is kept, because it would bring back a party that died. A file that can't be read is put aside as `.broken`.

## Good to know

- What lies on the ground and belongs to somebody is saved (`run/Ground`) and is back at its owner's feet. What they put down themselves can still be taken by anyone, but not items (COMBAT §2.2c): those are their owner's alone, also in a save from before that rule.
- Whoever comes back has all their hearts before their health is set (`RunItems.giveBack`), or things that heal would be used up on hearts that were never missing.
- No save is written while a weapon is in the weapon shrine or an item hangs on somebody's cursor: they are in nobody's pack.
- The ranch has two (`ranch`, RANCH §12): `ranch_boosts`, everybody's boosts, goes along to the next layer; `ranch_paid`, what this layer paid for, doesn't. What a player ate and which branches their garden grows for is in no save: it is noted in their profile under the run's id (RANCH §12b), and `Run.kept()` tells whether a save has made it final.
- A shop's `ShopPlan` is a save part and not drawn from the seed again, because the director may have changed it.
- Whoever was in the run and isn't here can still join later, with what they had. A new friend comes in with their own starting set.
- Everyone stands where they stood, unless that is a doorway, the edge of a fight or not firm ground. Then it is the nearest entrance.
- Ghosts whose last living friend lost the connection go back to the save. Everybody dead is still the end.

## How it is tested

`runRunSelfTest -Psave` plays a run, leaves it at five moments and compares everything before and after: every part of the save, every item, every changed block of the levels.
It needs no change when you add something. `-Pwing=<branch>` goes through that branch first, `-Ptemperature=hot` or `cool` plays at that difficulty, `-Pguest` does it with two players. A new branch passes it before it is done.
