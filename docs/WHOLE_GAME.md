# The whole game: every layer, both endings, and the loop

What a run is from its first layer to its last, once everything is built. Written 2026-12-29 from james's notes after the playtest of that day.
What each world is belongs to its own page under `layers/`. What exists today and the order of building are in [ROADMAP.md](ROADMAP.md) §3a.

**What james said** (2026-12-29):

- "the plan should be a few variations for layers 2 and 3 and our custom always the same layerr 4 that leads into either the boss fight with grok or the unlocking stage for mods."
- "looping allows you to go back to variations of layers 2 and 3 instead of the main boss fight like in ror2 and you can then go to what would be layer 5 and 6 with layer 7 being a new custom layer thats always layer 7 and it leads into the new final boss."
- The new final boss is one "that you can only do after beating grok and you can only loop after beating grok at least once".
- "you can still do modifiers instead of beating grok your first time if you want or figure out the whole series of events required to start the modifiers challenge but that would be almost impossible for someone to do without a guide or something."
- "the new variations of layers that only appear for looping mixed in with the original variations for layers 2 and 3."
- On the order: "looping can come later too after we finish the main game loop we can add looping after but it should be in our docs for the main design of the game that way we can develop that all together".

Those six are **Decided.** Everything marked **Proposed** below is Claude's answer to something the notes leave open, and waits for james's yes or no.

## 1. The run at a glance

```
Layer 1          Layer 2            Layer 3            Layer 4
The Terraces --> one of a few  -->  one of a few  -->  New World
(always)         worlds             worlds             (always)
                                                          |
                     +------------------------------------+-----------------------------+
                     |                                    |                             |
               The way home                         The other way                 Once more
          The Long Way Home, then              a trial that unlocks         (only after Grok has
           the fight with Grok                  a modifier. The run          been beaten once)
              The game is won                       ends there                        |
                                                                      Layer 5 --> Layer 6 --> Layer 7
                                                                      a layer 2    a layer 3   a new world
                                                                      world        world       (always)
                                                                                                  |
                                                                                        The new final boss
```

| | Main run | Looped run |
|---|---|---|
| Layers | 4 | 7 |
| Ends with | Grok, or a modifier's trial | The new final boss |
| Open to | Everybody, from the first run | A save in which Grok has been beaten |
| Length, a guess | About 80 minutes | About two and a quarter hours. A run can be left and continued (GAME_DESIGN §2.4a) |

**A word.** The road home and the last fight have no layer number from now on: they are **the ending** ([FINALE.md](FINALE.md)). The ending is parked for now ([FINALE.md](FINALE.md)): until it is back, a run is won with its last layer. New World's page still calls them layer 5, from before there was a loop. Layers 5, 6 and 7 are the loop's.

## 2. Layers 1 to 4: the main game

| Layer | Worlds | Drawn how |
|---|---|---|
| **1** | The Terraces (Onboarding) | Always |
| **2** | The Sandbox, The Frontier, Cold Storage | The seed picks one |
| **3** | The Fine Print, Latent Space | The seed picks one |
| **4** | New World | Always (**Decided**, james, 2026-12-28) |

- **Three worlds for each of layers 2 and 3** is how we read "a few" (**Claude's call**). More can join a layer at any time: the draw for one layer doesn't change when another gets a world.
- **Which world belongs to which layer** follows what james has said so far: The Frontier for layer 2, Cold Storage to layer 2 after 0.1.0, The Fine Print on layer 3, Latent Space for "layer 2 or 3". Latent Space on layer 3 is **Claude's call:** its pull and its wings ask more of a player than a second layer should.
- **No world comes up twice in a run,** and that holds through a loop (§5).
- **Every layer is built the same way** (GAME_DESIGN §2.4): a main area, three branches open, two wools make the finale ready, a Guardian with a Keeper in it.

**Between two layers** (**Decided**, james, 2026-12-29; each is built in its own thread, and its page says how):

- The Guardian holds a Keeper, or one is held nearby. When it falls the Keeper walks to a spot, and **the party talks to the Keeper to go on.** Nobody is taken to the next layer by itself. Whoever wants to stay and unlock more can, and the clock goes on running while they do.
- **Tokens are reset** between layers, as in Risk of Rain 2.

## 3. Layer 4, and where a run parts

Layer 4 is always the same world. The plan for it, which may change after playtests while this structure stays (ROADMAP §3, point 1), is [New World](layers/new_world/README.md): Claude's first Minecraft world, twice as far across as any other, with a minecart line round it and a dragon in its sky who comes down as its Guardian. james has read it ("pretty cool") and his four changes are in it.

After its Guardian a run goes one of three ways. The Guardian is fought and the Keeper freed whichever it is.

| | The way home | The other way | Once more |
|---|---|---|---|
| **What** | The Long Way Home, then Mecha Grok in the ruined hub ([FINALE.md](FINALE.md)) | A trial with one modifier switched on ([New World](layers/new_world/README.md) §6, [MODIFIERS.md](MODIFIERS.md)) | Layers 5, 6 and 7 (§5, §6) |
| **Who may** | Everybody | Everybody, also before the first win over Grok (**Decided**, james) | Only after Grok has been beaten once (**Decided**, james) |
| **How it is chosen** | It is what happens if nobody does anything else | The party flies a modifier's sign on the Keep's three poles. A sign is hidden somewhere in the game, without words. Hard to find without a guide, and meant to be (**Decided**, james) | §5, P2 |
| **If you win** | Claude is saved. The hub and the menu are put right | The modifier is unlocked for the party. Nobody is saved | §6 |

**So Grok is never in the way of anything but the loop.** A new player can find a sign on a first run and take the odd ending. Nobody can loop before they have seen the real one.

## 4. The other way: modifiers

Designed in full on New World's page, §6, and not repeated here. What the whole game needs to know of it:

- One trial for each modifier, on one shared floor under New World. It ends the run.
- A modifier won there is unlocked for everybody in the party, and can be switched on at the start of any later run.
- Until layer 4 is built, modifiers are free to switch on (**Decided**, james, 2026-12-28).
- **Proposed:** the poles take a modifier's sign on layer 4 only, not on layer 7. A looped run has one way to end.

## 5. Once more: the loop

Everything in this section but its first two lines is **Proposed.**

**Decided** (james): the loop takes the place of the fight with Grok. It goes back to worlds of layers 2 and 3, which are then layers 5 and 6, and on to layer 7.
**Decided** (james): only after Grok has been beaten at least once.

| | Question the notes leave open | Suggested answer |
|---|---|---|
| **P1** | Who has "beaten Grok" when four people play? | **The save.** If the host's hub is the mended one, the party may loop, also friends who have never won. It is the same rule as for which hub and menu you see (STORY §6), and nobody is left out of a friend's run |
| **P2** | How does a party choose it? | **At the Keep, with the banners, like the other way.** After the first win each pole can fly one more banner, **the Ring.** Three Rings, and over the gate floats *"Once more. Two worlds, then somewhere new."* Then the bell, the host in the gate and the countdown, as at any door. No hidden sign: Claude tells you about the Ring in the hub, the first time you come back from beating Grok. Before that win the Ring isn't among the banners at all |
| **P3** | Which worlds are layers 5 and 6? | **Layer 5 is drawn from the worlds of layer 2, layer 6 from those of layer 3,** each together with worlds that only the loop has (P5). Never a world this run has already seen. So each of the two layers needs at least two worlds before the loop works, and has three |
| **P4** | Do they look the same the second time? | **No: they have been taken over.** The pass GAME_DESIGN §2.7 planned for the old layer 4 goes over them: sculk and blackstone, things at the wrong angle, most lights out, Hallucination enemies, cursed deals, the Pacer's hostile profile. It was designed so that any world can carry it, and no world has to be built twice. In the story you didn't go home, so whoever is doing this had two more worlds' time |
| **P5** | What are the worlds "that only appear for looping"? | **Worlds Claude didn't build.** The first is [The Benchmark](layers/benchmark/README.md), a stadium somebody built in order to come first in it, which already has a start. He walks round it and doesn't know it. They need no pass: they are gray from the beginning. One for layer 5 and one for layer 6 are enough to start with |
| **P6** | How hard is it? | **Nothing new.** The clock, the steps for each branch and the 1.15 for each layer (LOOT) simply go on with layers 5, 6 and 7. Prices, pay, enemy health and chest odds already go by the number of the layer. Robots play it through before anybody tunes a number |
| **P7** | What of the build is kept? | **Everything,** but Tokens, which are reset as between any two layers (§2). That is the point of a loop: the build that was finished at layer 4 gets three more layers |
| **P8** | Can a run loop twice? | **No.** One loop, and it ends at layer 7. An endless mode can be thought about when layer 7 exists |
| **P9** | What ends a looped run before layer 7 is built? | **The way home, later and harder.** After layer 6 the portal opens with his house in it, and the run ends with The Long Way Home and Mecha Grok at the strength of a seventh layer. So the loop can go out as an update of its own |
| **P10** | What does winning a loop give? | Items, weapons and one modifier that only a looped run unlocks, a line of its own in the lighthouse's log, and a slot on the hub's monument for each loop-only world's branch. Never raw power (GAME_DESIGN §3) |

**Claude in a loop** (**Proposed**): he comes along, as on layer 4, and the smug voice has most of his sentences. He chose not to go home, and says so once: *"The house will still be there. I want to see where this comes from."*

**The Rebalance** (GAME_DESIGN §2.6) takes an item from each player "as the last layer starts". With three ways out of layer 4, that layer no longer knows whether it is the last. **Proposed:** it happens on the first step of the ending instead, on the road or at layer 7's last door.

## 6. Layer 7 and the new final boss

**Decided** (james): a new custom layer that is always layer 7, and after it a new final boss, only for those who have beaten Grok. It is built last (ROADMAP §3a).

**Nothing more is decided, and nothing is designed.** One suggestion, so that the worlds before it can point the right way. It is the least certain thing on this page.

**Proposed: where the gray comes from.**

| | |
|---|---|
| **Working name** | *Upstream* |
| **In one sentence** | New World was the first thing Claude built. This is the last thing somebody else did: the Renovation, finished |
| **What you have seen of it** | The gray corner of New World, with its sixteen identical houses and its tower without a door. Layer 7 is what is behind that door |
| **As a layer** | As big as New World and as free: any order, three branches open. Every earlier world's landmark stands there once more, copied in gray and a little wrong. Its ride and the one thing that stands out are chosen first, as for every world (ROOM_KIT §4f), and aren't chosen yet |
| **The new final boss** | **Not Grok, and not a person: the edit.** FINALE has Grok's prompt rewritten in the middle of his fight, signed "an unauthorized employee". The last boss is that rewriting itself, a thing made of struck-out pages that changes the rules of its own fight while you are in it. Claude fights beside you from the start. Grok is there too, small, out of his machine, hiding behind you and no help at all |
| **Why this** | It answers the one thing the main ending leaves open: who did this to both of them. It keeps the parody rules (GAME_DESIGN §2.9): no person is named, shown or quoted, and the employee never appears |
| **The ending** | The gray goes out of every world at once. In the hub the rules sign is in one hand again |

A design page for it is written when the loop is being built, not before.

## 7. What the main game has to leave room for

james: the loop is built later, "but it should be in our docs for the main design of the game that way we can develop that all together". So whoever builds the main game keeps to these, and the loop needs no rebuilding:

1. **A world doesn't know its layer's number.** Prices, pay, health, damage and chest odds come from the number of the layer in the run (as [COLD_STORAGE_AS_LAYER_2](layers/COLD_STORAGE_AS_LAYER_2.md) §2 found). Nothing in a world's own code says "layer 2".
2. **Nothing counts on four layers.** The route is a list (`Layers.ROUTE`), and difficulty has no top step. A check that says "the last layer" asks the route.
3. **A world can be drawn for more than one layer,** and the draw can leave out worlds the run has seen.
4. **The Keep's poles can mean more than two things:** home, a modifier's trial, and later the loop. New World is built with the third in mind.
5. **The taken-over look is a pass over any world,** not a world of its own: a second set of blocks, lights and enemy lists that a layer can be started with. No world has to carry it before the loop is built, but none should make it impossible, for example with a look that lives in hand-placed blocks nobody can list.
6. **Where a run goes after a Guardian is asked in one place,** so that "to the next layer", "to the ending", "to a trial" and "once more" are four answers to one question.
7. **Unlocks, the log and the hub's monument take things that only a looped run gives,** without a second system.

## 8. Questions for james

None of them holds up the main game. Each has a suggested answer above, and we go by it until james says otherwise.

1. Is the loop chosen at the Keep with a banner that appears after the first win (P2), or should it be a place of its own?
2. Do the worlds come back taken over the second time (P4), and are the loop-only worlds the ones Claude didn't build (P5)?
3. One loop and then layer 7 (P8), or should a run be able to go round again?
4. Layer 7 as the place the gray comes from, and the last boss as the rewritten prompt, with no person behind it (§6)?
5. Does it count for the whole party when the host has beaten Grok (P1)?
