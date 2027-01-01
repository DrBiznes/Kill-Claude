# Claude comes along

james's idea (2026-12-28): the Claude from the hub follows you through every layer, tries to find out what is wrong with his worlds, and talks to the Keepers you free. Who he is and why he never fights: [STORY](STORY.md) §2. What he says live is the director's ([AI_DIRECTOR](AI_DIRECTOR.md)). His life in the hub: [HUB_PEOPLE](HUB_PEOPLE.md) §7. The rest of this page is **Claude's call**.

## What he does

- **One Claude for the whole party,** in every layer, the branches too. He walks with one player for as long as they are up, then with whoever is nearest.
- **Never in the way.** People, shots, hits and crosshairs go through him, no enemy goes for him and nothing hurts him. In a fight he keeps 11 to 17 blocks off, moves away from enemies within 7, and steps out of what anybody aims at. While your camera is inside him he isn't drawn.
- **He keeps up.** Over a jump, a rope or a wall he can't follow, he is simply there with a puff, behind you, once you stand on something. The same when he is more than 30 blocks off.
- **He looks at what is wrong.** Every work order within 16 blocks of you, once: he goes there, stands in front of it, says something. A fight, or you walking on, calls him back. At most one every 12 seconds.
- **A local stops him** on your first arrival in each world, and says what they saw him do (STORY §2c). He answers, a little less like himself in each layer, and then comes with you.
- **He runs to a Keeper who has just climbed out.** In five alternating lines he greets them, hears their reply, asks who did it, hears a clue, and sends them home. Each line gets time to read (HUD_AND_UI §2y). After layers 1 and 2 the Keeper waits for the scene before offering to go on. After layer 3 the run gives the scene time to finish before sending everyone home.
- **He is being hacked,** a little more in each layer (STORY §2): once near the end of layer 1 his face flickers, in layer 2 now and then, in layer 3 it is the wrong face for two to four seconds. Only his looks.
- **Not in the ending.** He is taken after the last layer.
- **Quiet in a fight.** Only at the first one he says why he doesn't help.

## In code

`follower/WalkingClaude` is his mind, one for each layer; `FollowerEntity` the body; `Sight` what he stops at. Nothing is saved: he is there again when a run goes on, and may look at a thing a second time.

| You want | You do |
|---|---|
| Him, in this run | `WalkingClaude.of(run)`. Null in the ending and once he is taken away; `body()` is null until he has appeared |
| Him to look, move his hands, or be the one who speaks | `lookAt`, `gesture(CHEER, COOKIE, POINT, KNOCK)`, `talking(ticks, face)`, `say` |
| Better words than his set lines | `WalkingClaude.listen((run, event) -> ...)`: true if you said something |
| Him to listen to somebody, and not wander off to a work order | `attend(who, ticks)`; `hush()` cuts his line off |
| Him gone, for a scene | `takeAway()` tells where he stood, and he stays away for that layer |
| Him to stop at something in your level that isn't a work order | `site.sights.put("<id>", at)` in the plan, on the ground in front of it |

**Events:** `arrive.<layer>`, `sees.<id>` (a work order's id is the last part of its sign key: `sees.flowers`, `sees.tower`, `sees.order_shed`), `no_fighting`, `after_fight`.
**Set lines** are in `follower.json`: `killclaude.follower.<event>.<n>`. Without a line for `sees.flowers` he takes one for `sees`. The Keeper conversation uses `killclaude.follower.keeper.<world>.<a|b>.<n>.<claude|keeper>`. The scene is picked once, then played in order through `Talk.say`. A world without its own scene uses `keeper.any.a`.
**With the director** (`Director.noticed`): what he says in the corner turns the body to you, with the same face, and his gestures are made by it too. His written lines are free, so they come whenever nothing better is on its way; the corner waits until he and a Keeper are done, and while the opening speaks he says nothing of his own.

**Trying it:** playground, board WALKING CLAUDE, **He comes along**, **First time here**, and **A Keeper comes out**. The last two let you choose a world, and the Keeper preview lets you choose scene A or B. **Robots:** `KC_SELFTEST_ONLY=follower` for both layers with a made-up Keeper; every `runRunSelfTest` also checks that he keeps up with it, is there once, and not in the ending (`FollowerCheck`).
