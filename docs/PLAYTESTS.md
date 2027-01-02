# Playtests: what james said, and what came of it

**Read this before you rework anything james has played.** It says what they liked, so you don't change it away, and what is still open.

One section per playtest, newest first. Each row is one thing james said, in the chat or in a thread.

| Word | Means |
|---|---|
| **Confirmed** | It was changed, and james played it again and liked it |
| **Built** | The change is in the build named by its commit or PR. Only robots have tried it, or james hasn't said anything about it since |
| **Waiting** | Finished on a branch, not in a build james can play yet |
| **Open** | Not done. The row says where it is planned |

**Keeping it.** Whoever hears feedback sends it to the thread "Clean up agent and plan docs", with james's words. Whoever fixes a row sends the commit. A row is only **Built** when a commit shows it,
and only **Confirmed** when james says so. Rules that come out of feedback live in the design docs; this page points to them.

## Utility items redesign, 2026-12-31

james's request, word for word:

> Let's do a ground-up redesign of the utility items that come out of our resupply chests. This is strictly for utility items (plus any related starting kit and resupply/utility chest adjustments, depending on what we decide).
>
> Because weapons are now rarer in our game, players are going to rely on and burn through utility items much more often. Instead of trying to salvage what we have, we want to wipe the slate clean—deleting all current utility items and building a fresh, genuinely fun roster from scratch.
>
> Here are the goals:
> 1. Delete all current utility items and aim for a tight, high-impact roster of around 10 total utility items (including scrolls, if we keep them). Every single item should feel fun, distinct, and worth popping in combat or exploration.
> 2. Get rid of tomes completely.
> 3. Figure out what to do with scrolls and our starting kit scroll—either keep scrolls as part of the ~10 utility items (preserving the starting kit scroll), OR cut scrolls completely and reskin/rework the starting kit item into something else that fits the new utility lineup.
> 4. Explore giving utility items a tier system (similar to weapons) so they scale and stay relevant at higher tiers instead of falling off late-game. Weigh the scope of updating our utility/resupply chests to support tiered utility drops so we can decide if it's worth doing.
>
> Constraints:
> - Keep the final roster around 10 distinct, memorable utilities—quality and fun factor over bloat.
> - Design them around the reality that weapons are scarcer, so utilities carry real gameplay weight.
>
> Workflow:
> Start by inspecting our current utility items, tomes, scrolls, starting kit items, and resupply/utility chest configs so we have a clear picture of everything that's being removed or touched. Then brainstorm with me first: let's decide whether to keep scrolls or replace the starting kit scroll and cut them, weigh whether tiered utilities + chest updates are worth the scope, and pitch concepts for the ~10-item lineup. Don't delete or edit anything yet—once we lock in the design, we'll plan how to split the cleanup, new item builds, starting kit updates, and chest changes across sub-agents.

Then, on the pitch: "Lock in this design", and "Start the build".

| james said | What was done | Now |
|---|---|---|
| The whole request | The design is [UTILITIES.md](UTILITIES.md). Step 1: the old utilities and tomes are deleted, the new ten are registered, only the Stop Button works | **Waiting** |
## Notes of 2026-12-31, on The Toy Chest, for 0.2.4

| james said | What was done | Now |
|---|---|---|
| "for the section where the marbles are falling from the ceiling can you put a few holes in the ground for people to fall into that way you have to remember where to walk since you will be looking up anyways thats the challenge of this room now" | Five holes in the marble room. A straight walk ends in one, a way round is always open, and whoever falls is back on the dry floor before that stretch with their crate ([NOON_AND_TOYS](layers/sandbox/NOON_AND_TOYS.md) §3) | **Waiting** |
| Jack is "too easy you just throw the box at him three times we gotta make it a times thing or something else with throwing the box and then him throwing it back and you gotta catch it" | A rally: he throws it back, you catch it and throw again before a clock runs out, two, three and four hits a round ([BOSSES](BOSSES.md) §38) | **Waiting** |

## Notes of 2026-12-31, on Pull Request

**Liked. Keep it:** "the basic concept is okay pulling the boss down", and it should not be "too similar to the other hookshot boss".

| james said | What was done | Now |
|---|---|---|
| "the platforms should go back in earlier you have too much time to mess up and jump between them right now" | The bridge stays 4 s (was 7), the step drawers 6 (11), the tray 3½ (6) | **Waiting** |
| The boss "needs its own model and a bit of a rework like the sliding and resseting platforms should be a part of it somehow" | Its own model. Four drawers in the walls, and its handle can only be pulled from up on one (BOSSES §24) | **Waiting** |
| "the bullet hell attacks are too high up to actually hit you" | The shots start at the height of whoever it aims at, floor or drawer | **Waiting** |

## Notes of 2026-12-31, on the King of the Castle

**Liked. Keep it:** the fight is "almost perfect".

| james said | What was done | Now |
|---|---|---|
| "his bullet hell attacks stop hitting you when you start jumping up the platforms so he should have attacks coming out at multiple layers all synced to dodge between them in a 3d space going up these platforms and then standing on the top one so that he jumps at you but dodging the new 3d bullet hell" | On the towers he throws lines of sand at the height of each step, one beat after another; on top they ask to jump, sneak or step into a gap ([BOSSES](BOSSES.md) §30) | **Waiting** |
| "he should take more time to jump up to you so that our bullet hell attacks are more threatening inbetween phases" | You last 6, 7.5 or 8.5 seconds on top before he comes, and his leap warns for 2 seconds in place of 1.3 | **Waiting** |

## Notes of 2026-12-31, on the sleds

| james | What was done | State |
|---|---|---|
| "you are invulnerable when on a sled [...] the challenge is then just staying on the track" | A rider takes no damage, on every ride. Snowballs still knock the sled back | **Waiting** |
| "improve the you get reset back to the start if you fail and fall off the track for The LIghthouse"; the floating courses are fine | A Lighthouse sled that stands on anything but ice, or is beside or under the track, is put back after 0.6 s, a little before where it left, as on the floating courses. Not to the very top | **Waiting** |
| "our custom 3d person view is also broken when riding the sled" | A rider has a view of its own: behind in the middle, turning with the sled | **Waiting** |
| "a few more barrels to unlock the lift and the trapdoor [...] open for shorter amount of time" | Five barrels, was three. The hatch stays open 2 s, was 3 | **Waiting** |

## Notes of 2026-12-31, on the sled rides

| james said | What was done | Now |
|---|---|---|
| "all of our sledding branches have invisible hazards maybe [...] i get damaged when goign down the track" | It was the sled: the physics damage took it for something that ran into its own rider. Sleds, the loose snow, the pins and the balls no longer count; a snowball still does its own 2 | **Waiting** |

## Notes of 2027-01-01, on Short Fuse

| james said | What was done | Now |
|---|---|---|
| "the short fuse branch in the frontier layer is broken and confusing", "the puzzle doesnt work i cant throw or dont know what to do with the dynamite" | Use throws a stick, sneak and use changes the fuse, both shown on screen with a countdown on each stick. Plainer room text, rocks further apart with a longer window, the cart stays on its plate. A robot solves it with real throws, no person has. In the playground: The Frontier, **Short Fuse** (README §5d) | **Waiting** |

## Note of 2027-01-01, on Few-Shot

| james said | What was done | Now |
|---|---|---|
| "the point totals you have to earn to pass each one is less right now it is too hard to complete that branch" | Marks 1,400 / 3,200 / 3,000 are now 1,000 / 2,200 / 2,000, and the Barker's stages came down with them ([GAMES_AND_FINALE](layers/frontier/GAMES_AND_FINALE.md)) | **Waiting** |
| "the barkers boss fight is broken hes rotated the wrong way and i cant figure out how to damage him" | He was drawn facing south, side-on to the counter, with his targets edge-on and away from where a shot counted. He faces the counter now; seen in the game by a robot, no person has shot at him since | **Waiting** |

## Notes of 2026-12-30, on 0.2.3, for 0.2.4

**Liked. Keep it:** the Derby is "almost perfect"; the piano's fight is "really good"; The Express is "pretty good [...] almost there"; The Fine Print is "looking really great"; the side view is "a great mode we should be able to reuse". Skipping a room with a lucky item is intended.

| james said | What was done | Now |
|---|---|---|
| "some of the hoops in the third heat are misaligned and direct you the wrong way near the intersection" | A hoop stands in the ranch gate on each pass, and near the gate only the hoops of the pass a rider is on ([GAMES_AND_FINALE](layers/frontier/GAMES_AND_FINALE.md)) | **Waiting** |
| The train "should be lowered by one block just delete the minecraft track blocks under it" | Done, with the Heist's door and steps | **Waiting** |
| "theres a cactus and a sign one block too low next to the spawn of the frontier" | The whole garden stands on its land | **Waiting** |
| "the shooting gallery should be much better with background settings and different target types", "more western shooting gallery music" | A set and targets of its own for each round, a curtain between them, and a rag on note blocks, which nobody has heard ([SOUND](SOUND.md) §3e) | **Waiting** |
| The last boss: "the wall mechanic should be improved more variation and complexity between the three phases", "a few more enemies and a bit more bullet hell" | The buffer moves in every round, each in its own way; more coals, sparks, crew. No walls between the levers: the next step if round 3 is still too open | **Waiting** |
| Last Call: "the gravity gun should be used in at least one puzzle room", "1st wave is the current 2nd wave you have to hit with two boxes and third wave incorporates the puzzle" | The stockroom, and the waves in that order. Wave 1 takes one keg as the old wave 2 did; the two kegs are wave 2 (README §5c) | **Waiting** |
| The Heist: "very confusing to have the mail bags they dont appear on you", "that whole boss fight is no good", "snatching something from the moving posts [...] is good maybe with the hookshot", "a hookshot combat branch", "a more complex puzzle since this is a layer 2" | Rebuilt as a Hookshot branch: real sacks off passing posts, the mail run in the flat cars' place, a new fight (README §5e) | **Waiting** |
| "the phase three attack where he just attacks forward and idk how to dodge that one" | Not known which attack it was. Both candidates are gone: the unseen gantry in the dark, and a ring with one gate on a narrow roof | **Waiting** |
| "the monument in the frontier looks so out of place", "redesign all the other monuments to fit the other layers" | One design a layer; The Terraces' is as it was ([MONUMENT](layers/onboarding/MONUMENT.md)) | **Waiting** |
| "improve our side scroller view and cursor mode [...] so it properly aims", reusable in other branches | The mouse is a pointer and the look goes onto it; any room can turn the view on ([CAMERA](CAMERA.md) §3b) | **Waiting** |
| "not quite clear whats going on with the shadows [...] i wasnt really sure what to do" | Each room has its own goal line, shadows have the colour of their plates, the first one shows itself once, and no move is a race ([MAGIC_LANTERN](layers/fine_print/MAGIC_LANTERN.md)) | **Waiting** |
## Notes of 2026-12-30, on The Snow Globe

| james said | What was done | Now |
|---|---|---|
| "its not clear what the timing window is on the snowglobe shake [...] idk if theres a cooldown [...] i can rarely get her while shes in the air", add camera shake when the shake works | The key went off 1.5 s after the pull, longer than she was in the air. With her it now answers at once, one turn a jump, and says so over itself. She glows while catchable, a catch shakes the camera, and the cooldown in the garden is counted down (cold_storage/README §4e) | **Waiting** |
| "the bullet hell is intense in there that is good" | Untouched | **Open**: keep it |
| "you go back outside for wave two and then back inside for the boss or you just shouldnt be able to go upstairs and start the fight until the waves are done" | The shelf comes down only when both waves are won | **Waiting** |

## Notes of 2026-12-30, on The Clock Tower

| james said | What was done | Now |
|---|---|---|
| "the second hand room with the combat in it the hands should be a different color it should be clear its not a puzzle and just a combat room" | Hands that sweep and hurt are black with red heads, on the fight floors and the boss's. The puzzle's stay dark oak and brass (CLOCK_TOWER §1) | **Waiting** |
| "we also dont need two of the same puzzle in the clocktower i think the top room should be reworked to a bigger combat with the spinning hands room instead" | Floor 3, the second bell puzzle, is the tower's biggest fight: two hands, eight bells, three waves. Read as the upper puzzle room, not The Grandfather's floor | **Waiting** |
## Notes of 2026-12-30, on what items say

| james said | What was done | Now |
|---|---|---|
| "a lot of the items descriptions arent clear. like thermal throttle says 'and take 15% more from you' 15% more what thats confusing?" | The short line had to fit 80 letters, and a test enforced it, so words like "damage" were cut. It may have 110 now, and all 86 items' texts are rewritten: every number says what it counts and who does it to whom (COMBAT §3b). The test still compares every number with the code. Nobody has read them in the game | **Waiting** |
| "maybe update shops and our tooltip display in shops to go with this" | The box over a chest or a shop's goods is wider, so the longer lines are still two lines, and it says **You have 2** when you carry the item already. Not seen on a screen yet | **Waiting** |
## Notes of 2026-12-30, on The Playhouse

| james said | What was done | Now |
|---|---|---|
| "the playhouse branch is close to perfect" | Nothing but the room under the stage was touched | |
| "propose other appropriate puzzles or minigames we could put down below [...] we can use the board as a screen and the pulleys as controls still" | Hecklers took the painted hill's place ([its page](layers/onboarding/PLAYHOUSE.md) §1a) | **Waiting** |
| "it dose make more sense to train the dropping a flat during its breath lesson in the puzzle so the boss make sense [...] but also make it fun" | A shutter only counts when it is pulled during the heckler's breath | **Waiting** |
| "dont just repeat the boss fight before it happens that spoils it the hecklers was a good idea" | No Prompter on the board: gray megaphones. A rule for every branch now: its puzzle may train what the boss asks, never show the boss | **Waiting** |
## Notes of 2026-12-30, on Line of Sight

**Liked. Keep it:** "The boss fight mechanic of pulling it with the hook shot is great".

| james said | What was done | Now |
|---|---|---|
| "You shouldnt be able to enter the boss room until beating the wave in the room before" | The door to the Stargazer is shut until the fight past the moving mast is won | **Waiting** |
| "the bosses attacks and telegraphing is bad" | All three are new or remade, each warned on the floor or on the anchor: a lamp beam that goes round like a skipping rope, a stamp that drops cracked slabs, a thread of light to the anchor it puts out (BOSSES §3) | **Waiting** |
| "the arena design could be incorporated in the fight more like platforms change during the fight more so you are encouraged to swing around more using the hookshot during the platform change and attacks reworked around that" | The floor is six slabs round a middle. Its stamp drops them and others come back: for a few seconds in rounds 2 and 3 there is no floor, only anchors, and it puts those out under you | **Waiting** |

## Notes of 2026-12-30, on money, chests and rarity

All of it is worked out and tested by robots; nobody has played it. The model is in [LOOT.md](LOOT.md), "The sums", and [TIERS.md](TIERS.md) §3b.

| james said | What was done | Now |
|---|---|---|
| "it should be difficult to buy every chest on a layer without doing all three branches and the shrine of combat" | A layer's chests cost 645 Tokens on layer 1, was 355. The shrine and two branches buy 72 to 79% of them, all three 102 to 110%, on every layer. A test fails when a world misses that | **Waiting** |
| "this should adjust for multiplayer too" | Nothing to adjust: everyone earns their own Tokens and pays for their own loot, so one of four earns and pays what somebody alone does. The test checks parties of one, two and four | **Waiting** |
| "shops should be factored into this too" | Shop prices are a quarter higher, the locals' a sixth. Everything a layer pays buys 84 to 91% of its chests and shops together, so a purchase is a chest left shut. Food costs what it did | **Waiting** |
| "figuring out branch boss token drops or rewards and adding that to the process it should be a big factor including the enemies in a branch" | A branch's boss pays a bounty when it falls: what the branch has left of its 200 but 10 for the wool, so 35 to 106 on layer 1. A branch still pays 200 in all, whatever it is made of | **Waiting** |
| "a decisision between time spent in a layer incerasing the diificulty vs getting all chests and more powerful with the luck potential for a really good item wiht the more expensive higher tier chests which should be rarer" | Two branches leave the golden chest shut. The third pays for it, 190 of its 200, and is one more step of difficulty. A third of a layer's Legendaries are in that chest | **Waiting** |
| "there might be too many rare chests on each layer right now more common and uncommon items should be recieved especially at the lower number layers" | Fourteen chests a layer, was ten or twelve: nine small ones, was four or five, and one weapon chest, was two. Three in four finds on layer 1 are Common or Uncommon | **Waiting** |
| "you shouldnt be seeing a red down there except very very rarely legendaries generally come later in the run like in ror2 ... but even then not too much more ... legendaries should feel like a real reward" | A layer keeps a tenth, two fifths or all of the Legendary odds. Whoever opens everything finds 0.09, 0.36 and 0.92 on layers 1 to 3: 1.4 in a run, was 5.4. The weapon shrine turns a Rare into a Legendary 2 to 10% of the time, was 25 to 35% | **Waiting** |

## Notes of 2026-12-30, on the HUD

| james said | What was done | Now |
|---|---|---|
| "the layer passed and branched passed hud screens are way to big and last too long i wasnt thinking of a whole thing covering it up" | Neither is a title any more. Each is one line at the top of the screen, 15 gui pixels high and as wide as its words: two seconds for a branch, 2.8 for a layer (HUD_AND_UI §2x). Nobody has seen it on a screen yet | **Waiting** |
| "it also makes it hard to see the keeper animation jumping out of the thing and hard to see to tfollow the keeper" | It stands 30 pixels from the top, where a boss bar ends, and nothing is drawn in the middle. It takes no input | **Waiting** |
| "change the passed screen make it better and more minimalist but still a celebration" | Stamped on, a star that opens, a rule in the wool's colour that runs out from the middle, a chime. The layer's is gold and bold with a star and a rule on each side and Claude's line under it. Both can be moved and sized in the HUD layout. In the playground: HUD, **Branch passed** and **Layer passed** | **Waiting** |
| "decreease the font size of chat but leave the chat window the same size so you can see more chat it has to wrap later" | The chat is written in a small font, Tiny5: twelve lines in the same box where there were ten, about a third more words in a line (HUD_AND_UI §2t) | **Waiting** |
| "introducing different multiple fonts for use in our game for better typhography and hierarachy and readabliity of our uis and tooltips and custom menus and dialog bubbles", then, from a page of candidates: "silkscreen bold, minecraft body, and tiny 5 and whatever you want your own voice font to be" | Four fonts with one job each, on every screen of ours: Silkscreen Bold for headings, Minecraft's for sentences, Tiny5 for labels and numbers, Newsreader for what Claude says (HUD_AND_UI §1a) | Voice font rejected, next row. The other three **Waiting** |
| "the new font we picked for claude dialog and claude writing in game is really out of place with our other fonts and the style of the game … pick it out like last time but try to fit with teh game more it doesnt need to be pixel art but so high resolution serif looks out of place" | Claude speaks in New Century Schoolbook at 10 pixels, a pixel serif on the same grid as the other fonts (HUD_AND_UI §1a) | **Waiting** |

## Notes of 2026-12-30, on the hub

| james said | What was done | Now |
|---|---|---|
| "the paper plane we added to the hub is great but sitting on top of it doesnt look great lets update it so that you hang from the bottom like botw glider" | You hold it over your head and hang from its fold. How it flies is unchanged (HUB §3a) | **Waiting** |
| "the middle dial shouldnt be temperature it should be replaced with our edit hud overlay button and in the hud overlay buttons place that should be a reset all to default but with a confirm" | The big one opens the HUD's layout. The last lever resets the bench's options and the layout on a second pull (HUB_PEOPLE §5). The temperature is picked at the gate | **Waiting** |
| "turn up default render distance to 18 sicne thats what weve designed our maps around" | Starts at 18 where it still had Minecraft's 12, once per game folder (HUD_AND_UI §8) | **Waiting** |
| "one of the horizontal struts is being replaced with a chain ... the chain should hang from the strut not replace it" | The crane's chain ends under the beam. A lamp that hung through a glass face hangs under a beam too | **Waiting** |
| "the windows as a part of the slanted roof is cool but it leaves a gap using panes and half slabs at the bottom" | The glass faces are full blocks, with a beam under each where the sky showed | **Waiting** |

## The Toy Chest, 2026-12-30, for 0.2.3

| james said | What was done | Now |
|---|---|---|
| "the toy chest branch is great" | **Keep.** | |
| It "has some issues with aiming with our third person camera" | Seen from behind the crosshair's line ended on the crate in your hand, so throws left about 17° beside it. Now it looks through what you hold, a throw lands on the crosshair and allows for its drop, and a square hit on a small enemy counts (COMBAT §2.7a) | **Waiting** |
| "it also needs a custom model and effect for our tool instead of just the placeholder" | A model, shut jaws while it holds, a beam and corner marks on what is held, dust for a grab, throw and shove (COMBAT §2.7a). Made by script: Blockbench could not be reached from the cloud session | **Waiting** |
| In its fight, an enemy "you can only kill with using the tool by pulling it out of the ground that works for hookshot and this" | The Stub (ENEMIES §4), a new enemy beside the Digger, in the playroom's last wave. Both tools pull it out. On the Digger's model until its own is made (S1) | **Waiting** |

## Notes of 2026-12-30, on 0.2.2

The Hourglass.

| james said | What was done | Now |
|---|---|---|
| "get rid of the second wave combat fight after exiting the bottom layer of the hour glass [...] you should just walk right up to the egg timer fight [...] the branch is good without it" | The flyers' fight on the stair is gone. The rest of the branch is as it was (sandbox/BRANCHES §1) | **Waiting** |

The rows of the thread on the hub's Old Town.

| james said | What was done | Now |
|---|---|---|
| "a detail pass on the path going through old town there are some ridges blocking enterences to houses [...] its opus 3 and sonnet 3.5 houses and maybe thats intentional" | It was not: the lane is cut lower than the land, and a rim one block high stood between it and both plots. A garden path leads from the lane to every door now, and the ground is graded to it (HUB §6) | **Waiting** |
| "a detail pass on old town instelf improving it especially the mail tube stations placement and integration with the old town" | The station stood 19 blocks off the lane behind Opus 3.5's sheet, with its back to everybody. It stands on the outside of the lane's bend now, where the lane points at it, with a bench, and each house has a letter box of its owner's making (HUB §6) | **Waiting** |
| "on the hub world map the mail tube lines shouldnt be white they should be orange like the main tubes themselves" | Orange with a dark copper edge, on the big map and the minimap (HUD_AND_UI §3) | **Waiting** |
## Items 2.0 in the playground, 2026-12-29

On the branch `worktree-items-pipeline`, not in a build yet. james played the ten remade worn items, the first six effects, and a bleed, a crit and a Fan-Out build with the first wave of new items.

| james said | What came of it |
|---|---|
| The ten remade worn models and the six effects "looked good" | **Keep.** It is the style for every item (`docs/m2b/items.md`, "Worn on the body"; COMBAT §3d) |
| "more variations in placement most of the agents went for back and torso items more stuff on the head and shoulders and legs" | **Confirmed** ("looks right", of the pictures). A plan with a limit for each part of the body; all 86 moved to fit it and all 50 old models remade (`cd7c5ec6`, `607d8f3d`); size follows rarity (`b53ff568`) |
| "I dont think the effects impressiveness scales with the rarity enough like fan out doesnt look that cool" | **Built** (`08071582`, `b53ff568`): a ladder from Common to Legendary (COMBAT §3d). james played it and gave no note on the ladder itself |
| "bleed also looked a bit weak" | **Built** (`08071582`): wounds, drips that grow with the bleeds, Segfault's spread. No word from james yet |
| "effects should be tied to items models and placement on the body like missiles should come out of the missile launcher ... when appropriate but not too much we dont want overwhelming the player model" | **Confirmed** ("looked good", of effects following a moving limb, `c580541e`). Some effects start at the worn model, never a constant glow on the body |
| "the items felt good maybe a bit too strong right now but we will have to do more extensive playtesting"; with a full bleed build "i didnt get kills on first hit but when the bleed kicked in they died quick so thats the goal" | **Keep the feel,** bleed that finishes what a hit started. james later: "i was wrong in testing it wasnt close to right yet it was too strong and fast i was using a machine gun", and "we can slow down bleed a bit on these super fast and fast guns". **Built,** robots only: a fast gun sets items off less with each hit (COMBAT §3e), and a bleed takes 5 seconds, not 4. The rest waits for whole runs |
## Cold Storage, 2026-12-29, on 0.2.2

The rows of the thread "Cold Storage changes". Liked as it is, so don't change it away: **the final boss fight** ("almost perfect"), **the barrels** ("the lighthouse barrel section is good"), and **how the sled rides** ("it feels good to go down", "its fun to go down the track with them").

| james said | What was done | Now |
|---|---|---|
| "when the boss is in his downed state you damage him and he sits up and down and up and down" | Every boss's `hurt` animation moves the same bone that `stunned` lays down. A boss that is down no longer plays it (`BossEntity.flinches`) | **Waiting** |
| The hoist "moves up to the top of the branch only after you pull a minecraft lever or something so you dont have to wait for it to come back down or if one of your party doesnt make it its a long wait" | It waits at the bottom. A lever on the shaft's wall sends it up, it comes back by itself 3 s after the last one steps off, and the lever calls it down too (cold_storage/README §4a) | **Waiting** |
| "the final wave of the top fight of the lighthouse should be a yeti custom miniboss it doesnt need three phases [...] just a strong enemy with custom moves" | The Yeti: one bar of health, three moves. It comes 3 s after the last wave (ENEMIES §4, `Site.Fight.endsWith`) | **Waiting** |
| "the wool grabbing it isnt obviious at the end because the door to the lighthouse is closed and the wool is sinside [...] this is confusing" | Landing opens the boathouse's door as well as the cage, and a title says so. Claude's call: a branch's door opens once the branch is done, and here that is the landing | **Waiting** |
| The sled: "the model is much too big [...] do it in blockbench with a sonnet agent" | Drawn in Blockbench, a block and a half wide and three long, was three by five. Only what is drawn bumps into things. Its weight and springs are as before (ROOM_KIT §4j) | **Waiting** |
| "its physics shouldnt start until someone gets on the sled right now at the top of the lightouse they are sliding backwards off the lightouse plateau" | An empty sled is held where it was put, at the top and wherever one is brought to somebody, until a player sits on it | **Waiting** |
| "the boost pads also arent obvious they are confusing they could look like hazards so those should be updated and hazards distinct in all branches that use the sleds" | Speed strips are green with white arrows that run the way they push, was an orange check. A red ring goes with every snowball. One rule for all rides: green helps, red hurts (ROOM_KIT §4j) | **Waiting** |
| "right at the spawn for cold storage there is a chest location that is intersecting with the house right next to spawn" | Houses keep off every chest's place: the town was built first and the chests cut into it after | **Waiting** |
## Notes of 2026-12-30, on the sand turtle's branch

| james said | What was done | Now |
|---|---|---|
| "the corner of the sandbox with the turtle and shelf looks weird like the sand isnt slopping up to it", "properly slopes up to the corner thing with sand and doesnt have nothing beneath it", "ignore the previous rules you can change the area and move stuff" | The pit under the seat was cut on purpose, so that nobody could jump up. It is gone: the corner is one dune with the seat lying on it, the climb has long dune backs beside it, the frame's raised boards are gone, the tower stands on four legs (sandbox/TURTLE §3) | **Waiting** |
| "change the reward for the lighthouse and the two sled branches so that you recieve the 200 tokens there too just because theres no boss doesnt mean you shouldnt get 200 tokens for beating the branch and getting the wool" | A branch without a boss still pays 200 in all, and 150 of it at the wool: its enemies pay less, and the coins on a sled course's ice count towards the 200, 1 each (LOOT, "Income"). james: "the boss is the usual pay out system for our branches at the end the big reward", he "just wanted to make sure the player gets rewarded properly"; a first try that paid 200 on top was wrong | **Waiting** |

## Notes of 2026-12-29, on 0.2.0

Only the rows of the thread "Balance weapon tiers and upgrades". The other threads of that round add their own.

| james said | What was done | Now |
|---|---|---|
| "i did blade and the new weapons are pretty powerful i got a legacy code and it was really strong through layer 3" | Melee was doing two to six times what guns and wands did. One number for each tier, melee and ranged, and every weapon set to it (TIERS §2a) | **Waiting** |
| "make the legendary and rarer ones stronger and v2 upgrades for early game weapons required to make them keep up with later layers" | Legendary is 60% over Common, was 40%. A version is worth 25%, was 15%, and enemy health rises with it, so an old weapon falls a fifth behind each layer (TIERS §2a) | **Waiting** |
| "try to get dps similar around tiers of wepaons for magic and melee and guns just generally so one starting kit doesnt feel overpowered" | Guns and wands do 70% of melee at each tier. The revolver went from 12 a second to 28, the Spark Wand from 18 to 24, the Blade stays at 42 | **Waiting** |
| "should we implement more weapons with lower tiers and higher tiers and make them compatible with the upgrade system like guns?" | Every weapon already has versions. Only wands had empty tiers: Prompt Wand (Common, since replaced by Hop Count) and Stack Overflow are new (MAGIC §2) | **Waiting** |
| The magic weapons' "tier placement doesn't match their coolness factor" | Ember and Stack Overflow are Rare, Floating Point and Overclock Legendary, Extended Thinking Common, damage set to match (MAGIC §2) | **Waiting** |
| "prompt wand needs to be reworked its annoying to use bad sounds and just boring design" | Replaced by Hop Count: bouncing marbles, a handful on RMB, new model and soft sounds (MAGIC §2) | **Waiting** |
| "there should also be a better transition between layers just a simple teleport disappear animation or something like ror2 does it after talking to the keeper and the loading is done" | The party is seen going, one after the other, into a beam, light closes over the screen, and they come down the same way in the next layer (CAMERA §4d) | **Waiting** |
| (2026-12-31) The crossing is "too derivitive of ror2". "disolve the player in some way and then black screen for loaidng and then reform the player"; "little world is the best and into cubes"; the miniatures "just need polish. like adding the weather and a bit more work". Then: "the item models of our passives that you wear on your player are a part of the animation too" | The Keeper unpacks the next world's miniature, the party goes into it as cubes with all they wear and hold, and is rebuilt after a black screen (CAMERA §4d). The five miniatures have weather and something moving (HUB §4a). Playground: CAMERA board, **The whole crossing** | **Waiting** |
| The sand yacht "feels very weak compared to the cool thing from the other levels" and "takes up a lot of space in the level with very little benefit". Of the turtle in the playground: "its great no notes so cool", "it being blocks is fine", it "could also move a bit faster", and it "needs to really be integrated into the sandbox terrain", perhaps with "a path that goes all around the map and to an area you couldnt get to before with some shrine of the mountain or something up there" | The sand turtle is in The Sandbox and the yacht is out. It wakes on the first wool with the big chest on its back, goes 5.5 blocks a second on average (was 4.3), and its round leads through the whole north and up to a corner seat with The Challenge of the Mountain ([layers/sandbox/TURTLE.md](layers/sandbox/TURTLE.md)) | **Waiting** |

### The Hotfix

The row of the thread "Turn healing into a drink".

| james said | What was done | Now |
|---|---|---|
| "healing tooltip is confusing and how you use the heal having to rpess it three times is confusing but there should be a time required to use it like in dark souls maybe change it into a potion or something to drink that way we can have a short drinking time using the vanilla minecraft drinking animation" | The Hotfix is a drink: hold RMB for 1 second, with Minecraft's drinking, at 60% of walking speed. Its text says so, and counts drinks instead of charges (COMBAT §2.9) | **Waiting** |

## Second playtest of 0.1.0, 2026-12-28

| james said | What was done | Now |
|---|---|---|
| "I really dont like our mysterbox or any of the shrines [...] everything isnt big enough" and "at least 2 blocks wide" | New models with animations, two to three blocks wide: the box with a hammer and reels, a gong, a mountain (CHESTS §5a) | **Waiting** |
| "all our chest models also need to be redesigned their sizes are fine its just the model and textures are no good" and "they arent cohesive at all" | A third set, all seven from one workshop, same sizes (CHESTS §5) | **Waiting** |
| "the opening animations are good except for the legendary opening animation thats no good" | The golden chest has a new opening, the others keep theirs (CHESTS §5) | **Waiting** |
| "lets make it so sprint isnt tied to hunger anymore" | You sprint at any hunger (COMBAT §2.9) | **Waiting** |
| "food shops should cost more i dont really have to think about the tradeoff after doing one branch" | A helping costs what a small chest does (LOOT, "The canteen") | **Waiting** |
| "maybe we just have it scale with an equation so we just fake the higher number and only balance for the first layer?" | One equation for everything earned and sold, and every branch pays the same (LOOT, "Income") | **Waiting** |
| The new train fight is good, "its intense". "still a little bit of issues using the basic revolver starting gun to hit the buckle when i used the shotgun i had it always worked" | One bullet flew through the buckle into the pole behind it; the shotgun's spread went round. Any shot aimed at it counts now, and the same for the Gardener's bloom (BOSSES §7) | **Waiting** |
| The Lighthouse "is very strange and seems broken [...] the barrels are a cool idea but the design of the ramps and parkour is a little strange and the copper lever is strange too [...] the waves didnt activate right when I enetered [...] the elevator [...] doesnt seem to come down" | The hall is rebuilt: stairs beside the barrels, the lever at the foot of the ramp beside the hatch it opens, the fight starts at the door, and a title when the hoist runs (cold_storage/README §4a) | **Waiting** |
| The Snow Globe: "i didnt know to go under the snow globe", "no descriptions of whats happening", "no notification that i did it right", "the lip is too high around the stairs" | A runner to the way in, text at every lever, a title when the stair opens. The stair was shut by the pond's ice and is open (cold_storage/README §4e) | **Waiting** |
| "coldfront all branches need serious revisions to make them playable" | The Ice Hotel and the sled rides say how they work, and Claude has hints for the Lighthouse, the globe and the hotel | **Waiting** |
| Cold Storage "needs another round of review on shop placement and shrine detailing and placement looks off but the terrain looks great" | The two shrines on the ice stand under pavilions with a walk out to them, the fishing-hut shop has a roof, an awning and a boardwalk. Nothing moved, the terrain is untouched | **Waiting** |
| "the knockback from barrels should also be improved just being hit by a barrel" | A rolling barrel throws you along its way and off your feet, further the faster it came | **Waiting** |
| "do another pass on chess placement and location now that they are two wide" | Every chest and shrine has free room in front, and the level checks ask for it. Cold Storage has new places in its new town | **Waiting** |
| "the main terrain of cold storage needs a complete redesign [...] old east coast really early america snowy harbor town", "we can also get rid of the sled system", "a real sable sled down a hill [...] like the mario 64 penguin sliding levels" | A harbor town, and a mountain with a lighthouse and a slide of 600 blocks as a branch of its own. The rope sled is gone (cold_storage/README) | **Waiting** |
| "a few hidden branch variations for cold storage replacing the gemini ones [...] custom floating in the void" | Slippery Slope and Gradient Descent, behind the doors. james played them (2026-12-29): "a lot of fun", "good to go". The Rink and Thaw are deleted | **Confirmed** |
| "I also dont see us using our custom modded blocks" | The town's walls and roofs are our clapboard and shingles. The other layers follow in their detail pass | **Waiting** |
| "in moving parts branch when the platforms reach the bottom they collide with the sides of the blocks at the bottom and lagg the game until they move up again" | What was left of removed platforms stuck to new ones as invisible blocks, so lifts slammed into their holes. That is cleared away now, and every platform on a path is a sixteenth of a block smaller for the physics, so it rests there quietly | **Waiting** |
| "the chains we created powered by sable [...] arent attached to anything at the ends", and on 12-29, playing 0.2.0-b6: "still dont have anchor points or any sort of hook block" | b6 drew a plate only within 0.3 of a block and 4 pixels thick: the hub gate's chains had none, the rest could not be seen. Now every end finds its block within 1.3, gets a bolted plate with a staple sized to the rope, and a level check fails for a loose end (ROOM_KIT §4k) | **Waiting**, for 0.2.1 |
| "ziplines also need to be seriously improved in the sandbox and anywhere else we use them", and a new one "from the shrine of the mountain area down to the canyon moat hidden branch entrance" | One builder for all of them: you hang from a trolley, it speeds up downhill, sneak lets go (ROOM_KIT §4f). The new line starts at the rim beside the mountain shrine | **Waiting** |
| Toy boat: "the ropes and the wheels arent modeled [...] or just arent clear that they are holding those blocks", "a more distinct block [...] our yellow paint", "a token enemy spawned in one of the earlier tilting platform rooms", "replace the barrels with tnt that you want to slide off" | A rope from each wheel to its trunk, goal marks, strays put back in the hold, powder kegs with long fuses (sandbox BRANCHES §2, ROOM_KIT §4m) | **Waiting** |
| "the sandbox shrine weapon upgrade shrine needs a location adjustment or just a rotation to face the path" | Turned south, to the path between castle and bucket | **Waiting** |
| "improve the coin stashes model in branches" | A strongbox with its lid thrown back, heaped with Tokens; empty once taken | **Waiting** |
| Playhouse: "a custom block model instead of colored wool for the end of the chain pulleys" | Pull handles in the ropes' colours, in the foyer, on the stage and under it (ROOM_KIT §4m) | **Waiting** |

## Playtest of 0.1.0, 2026-12-27

| james said | What was done | Now |
|---|---|---|
| "the first person view for our new melee weapons 3d models are off and look weird" | New poses that show the edge and the handle, and swings that turn about the hand (arsenal §3a) | **Waiting** |
| "Lets remove chakrams and chakram set starting kit from the game" | Gone, with the class (arsenal §0). Its bay in the class hall is a music corner | **Waiting** |
| "we can also get rid of force push" | Gone (arsenal §0) | **Waiting** |
| "maybe those shrines can become the weapon upgrade areas" | The Reroll Shrine is the weapon shrine now, and weapons have versions (COMBAT §2.2a) | **Waiting** |
| "right now we have too few weapons for decisions to be made" | All 41 guns drop: the 35 that were set aside are back (arsenal §2). Three melee weapons with chains and specials: Pointer, Tab and Shift, Legacy Code (arsenal §4c). Wands and guns of our own come next | **Waiting** |
| "we wanted weapon only slots are the hotbar [...] and then the inventory is for the ror2 style items and ammo" | Weapons, food, scrolls, grenades, spellbooks and tools only fit in the hotbar and the offhand. The pack takes items and ammo (COMBAT §2) | **Waiting** |
| "the sand yacht is fine its a somewhat cool thing but it needs to be more usefull faster and used for something" | About half as fast again, and it tears three crates out of the dunes and drags them to a landing. The real one is in The Sandbox now, not only its stand-in (ROOM_KIT §4h) | **Waiting** |
| "every layer needed to have something like the chairlift I meant something cool like a zipline or launch pad", "not two replicas of the same thing the sled and the sand yacht were basically the same thing" | Two rules since: getting around is fun, and one unique thing stands out in each layer, no kind twice (ROOM_KIT §4f). The torpedo tubes ("do sound cool though") were The Cache's and are free since it left (ROOM_KIT §4l) | **Waiting** |
| No zipline for The Terraces and no sand speeder in The Sandbox: "zipline and glider should be saved for other layers", the speeder "for another bigger open desert area more mesa style" | On the list for later layers (ROOM_KIT §4f) | **Waiting** |

## Playtest six

**Build:** `ef094060`, 2026-12-27. james is playing it.
**New to james in it:** every row below that says "for playtest six". Among them:
- **The new hub is the game's hub now,** with Old Town and its early Claudes, the miniature worlds and a difficulty dial.
- **The Greenhouse as one garden** with its new boss fight, **The Tutorial without tools,** and a clearer Stargazer.
- Seven kinds of chest, item kinds with ammo slots, the refillable Hotfix, difficulty levels, no armour.
- More enemies, modifiers, the live director's newest cards, the sand yacht in the playground, and a stats file for every run.

**Not in it yet:** movement as items, harder kegs for the Party Popper and the Firework Shed in runs (PR 89), the Hookshot branches (PR 92), music (PR 93), a run that crosses layers (PR 80).

| james said | What was done | Now |
|---|---|---|
| Picking classes on the new Singleplayer screen "sets the mouse back to the middle of the screen it shouldnt do that you should be able to switch classes smooth" | | **Open:** "Redesign the game's UI" |
| There, "more info like the exact items you get for each class and the ability to hover over them for tooltips and a brief description" | | **Open:** the same |
| On the hub's map "the names of waypoints shouldnt be visible until you hover over the icon same for all world maps we should do this globally" | A rule for every map | **Open:** "Add the Diorama minimap" |
| "remove starting kit selector at the start of layer 1 that should be only in the hub" | | **Open:** "Rebuild the hub world bigger" |
| The stand by the hub's portal, "the one with the thing about obsidian that is funny but it should be moved somewhere else it blocks the path up the hill to the future glider spot" | | **Open:** the same |
| **The new chests** "are just a bit boring" and "werent really what I was thinking they should fit minecraft style more but still be cool and have a coo unlock animation like ror2 or zelda". Their lighting "is a bit messed up", and the health chest needs a different look | Light (a gun on display left the menu's light on for the whole world), size, a shaft of light, an unlock moment, ten spots out of 34 (CHESTS §3) | **Built**, new models too (CHESTS §5) |
| The director: "we don't use it much just the cards and bets I've been offered is all I've seen so far. We wanna make you feel more dynamic like you're actually watching" | He reacts to what happens and answers in chat through Haiku, with a speech box under his face; dares start by themselves; boss tips are a nudge first, then plain (AI_DIRECTOR §5) | **Waiting** |
| **"there are too many text display entities now** some should be vanilla signs like shop signs". The worker notes "can be like messages in the anthropic chat message bubble style of requests for claude to build things kinda like it already is but new" | Notes and work orders are chats with Claude now, in two bubbles. Shops, lessons and places have vanilla signs. Floating text is left only where the game explains something (ROOM_KIT §4c) | **Built,** not played yet |

## Playtest five, 2026-12-27

**Build:** `700ee92`. Mostly in the playground.
**New to james in it:**
- **The Tutorial's three attacks of his own,** and his Line of Sight lesson without the Hookshot (buttons The Tutorial 1, 2 and 3 on the Play a run console).
- The base blade stands still when no movement key is held. Weapons, spells and kegs push loose things.
- A run can be left and continued.
- In the playground: the first lots of new weapons, items and enemies, the Firework Shed (the first set of generated combat rooms), the physics toys, and the new hub with its main places, mail tubes and Claude's study. The game itself still uses the old hub.

**Not in it yet:** every row below that says **Open** or **Waiting**. Movement still comes one move per layer, and the Greenhouse is the old one.

**Liked. Keep it:** the Firework Shed, "pretty fun". Its wheel boss, the Catherine Wheel, is "really good": "the attacks themselves and mechanics are great". Its other boss, the Party Popper, "is good".

| james said | What was done | Now |
|---|---|---|
| "disable api usage in the playground unless you use the button to turn it on explicity i dont want it urnning when i test bosses and weapons" | Off at every start, until you switch it on at the CLAUDE board (`eb8ba4c6`) | **Built**, for playtest six |
| The Catherine Wheel "just needs some animation and model detail work pass again" | A model of its own (`2d31069a`) | **Built**, for playtest six |
| **The Party Popper** is "a little too difficult to get tnt over to him maybe the tnt should move a bit more when you hit it or more tnt in the room idk" | Kegs are easier to get to him (PR 89) | **Waiting** |
| In that fight, "maybe more enemies or more damange it was a bit too easy damage wise" | He hits harder (PR 89) | **Waiting** |
| "im feeling like we should remove armor from the game no vanilla minecraft armor and just balance around our own damage system and ror2 style items" | **Decided** (COMBAT §2.9). It is gone from loot, slots and HUD (`b14bb3fd`, PR 84) | **Built**, for playtest six |
| "for the difficulty names we should use cool names like ror2" | They have names of their own (`fcdc29da`) | **Built**, for playtest six |
| "food is a hotbar item too right in our items change?" | Yes. All food goes on the hotbar first, like other consumables (`c235e20`) | **Built**, for playtest six |

## Playtest four, 2026-12-27

**Build:** `5594acc`. **Feedback is complete:** "okay that run was pretty good", "im done with playtest four".
**New to james in it:** every row below that says "for playtest four". Then the shopkeepers, the live director's first three cards, the new hub's bare land with the first mail tubes, and our own building blocks. The game itself still uses the old hub.

**Liked. Keep it:** the idea of the Greenhouse, and how its boss looks. The Hookshot: "really fun now". The Stargazer, Line of Sight's boss: "very good".

| james said | What was done | Now |
|---|---|---|
| The base blade: "if you are not holding a movement key it shouldnt leap anywhere" | It stands still then (`5e43824`) | **Built**, for playtest five |
| **The Greenhouse "needs some major work".** The boss "up top in the tiny arena is no good and really constricts the fight", its mechanics "are also not clear you need to introduce them earlier", "I just didnt know how to do this boss at all". Idea: one space for boss, fight and puzzle, the boss "just spawns in on a big central platform", and only the wool stays up top | One garden in a pond, 28 across, for flowers, fights and boss. Three thirsty flowers teach its three rounds first. Valves are wheels with a shape for each state, and react with a weapon in hand, which the old ones did not (BOSSES §13) | **Waiting:** "Rework the greenhouse and its boss" |
| "the water valve system is unclear or at least needs block models not just the lights thats super unclear" | Models: red wheel ready, gray one resting, roots across it when held | **Waiting:** "Rework the greenhouse and its boss" |
| After that boss you should be told to get the wool up there: "a waypoint or just a message from claude a hint if they are taking too long thats probably better" | The leaves light up and Claude says it, then again after 35 s | **Waiting:** "Rework the greenhouse and its boss" |
| Blocks round the wool stay waterlogged after the fight | Every block goes back as it was, and the wool is out of the water | **Waiting:** "Rework the greenhouse and its boss" |
| "double jump interaction with water is weird" | Water gives the double jump back, and you can jump off its surface | **Waiting:** "Rework the greenhouse and its boss" |
| Main menu: "Play" becomes "Singleplayer". It still leads to the party screen to pick a starting kit, just not open to LAN | It does (`5bca6e8f`) | **Built**, for playtest six |
| A song for the playground | It has one (`5bca6e8f`). It moves to the music thread later | **Built**, for playtest six |
| **Only weapons, consumables, utility and tools go on the hotbar.** Ammo and passive items go in the other slots and can't go on it. Ideas: a slot for ammo, or passive items that give an ammo pouch or two more slots | Every item has a kind that says where it may go, and there are slots for ammo (`3883b4fb`) | **Built**, for playtest six |
| **Healing and consumables done again:** fewer kinds of healing, better in use and design, perhaps with levels or items that improve it, and grenades and utility with it. "dont be afraid to remove stuff and redo all of it", "you decide" | One refillable Hotfix with charges, which gets better in five versions, with Patches and Updates for it and three passives (Backport, Hot Reload, Rollback). Consumables are down to Hard Reset, Rate Limiter and the Scroll of Interrupt (`1f9daed`, PR 73) | **Built**, for playtest six |
| **Difficulty levels as in Risk of Rain 2.** "check what they do and try to match our difficulty curve to theres but a little faster", since a run should take 30 to 45 minutes | Levels to choose from, with a curve like theirs (`0fbd29b7`) | **Built**, for playtest six |
| Drops favour the kind of weapon your starting kit has: "not guarenteed but more significantly more often" | They do (`e736e710`) | **Built**, for playtest six |
| Item rarity and chest rarity "should be paired better and matter more and chest type" | Seven kinds of chest, each with its own odds and loot (`e736e710`, CHESTS) | **Built**, for playtest six |
| Click a place on the hub's big map to teleport there. Only on the big map | A click on its icon or name takes you there (`f27509d`, HUD_AND_UI §3) | **Built**, for playtest six |
| Players see each other: on the locator bar, and as a head on the minimap and the map | Heads on all three. A friend in another branch is a dimmed head at its gate (`f27509d`) | **Built**, for playtest six |
| The double jump mark swelling with every jump "is annoying it should just flash or not even" | It stays calm (`1dedd6b6`) | **Built**, for playtest six |
| "Fewer signs and sign posts more floating text entity holograms" | A rule for everything we build (ROOM_KIT §4c), and the sign posts that stood are floating text now (`1dedd6b6`) | **Built**, for playtest six |
| "the hookshot is really fun now we should def have more harder hookshot branches for the later layers", one or two of them "as hidden options in layer 2" | Two for The Sandbox are built, Garbage Collection and Pull Request: board HOOK BRANCHES (PR 92). Ideas for later worlds are in ROOMS §2c | **Waiting** |
| The Hookshot "targets any sable moving platform as a valid hookshot block instead of just the top of the moving platform where the target block is" | Only the anchor block on a platform can be caught now (`b904946`, PR 71) | **Built**, for playtest six |
| **The Stargazer:** "telegraphing for what you need to do with the hookshot to beat him could be better or just better chat hints idk" | Clearer (`e94f58fa`) | **Built**, for playtest six |
| In that fight, "just one more" hanging hook "in the middle of the room high up" | There is one (`e94f58fa`) | **Built**, for playtest six |
| In that fight, "more enemy variety that should spawn not just tokens" | More than Tokens come now (`e94f58fa`) | **Built**, for playtest six |
| **The Tutorial:** "we are going to have to redesign the tutorial boss a lot again since we are getting rid of tool items outside of there rooms and we are redoing the greenhouse" | His lessons work without any tool, and the Greenhouse one follows the new Greenhouse (`7f8b281d`). His three new attacks stay | **Built**, for playtest six |
| Should all movement come from passive items "and not unlocks between layers? what do you think about this? it does limit our design freedom in later layers" | **Decided,** yes: "yeah okay that sounds good". Main paths need only basic movement, and a branch built round a move lends it. Three items, and the big chest is a choice of one from three (COMBAT §2.5) | **Waiting** |

## Playtest three, 2026-12-27

**Builds:** `3c4267a` first, then `8724249`. On james's PC with Sodium, Atmospherics, Camera Overhaul and Diorama.
**New to james in it:** both hubs, our own UI, the minimap, the chairlift, stacking and worn items, the canteen, the split double jump, The Tutorial, playground v2.
**Added in the second build:** redrawn item icons, inviting friends in the hub, coming back after a lost connection, and the live director as a watcher (off until it is switched on at the CLAUDE board).

**Feedback,** on `8724249`. james cleared Moving Parts first, then reached the finale and fought The Tutorial, but couldn't beat him. "im done with my playtest three": everything is in.

**Liked. Keep it:**
- **The Stationmaster,** the steam train boss in Moving Parts: "wow that was cool good job".
- **The glitchy Claudes with the wrong names:** "those are all good".
- **The minimap:** "other than that the minimap seems good", once the waypoints below are right.
- **The Tutorial's bullet hell** while he spins "was good".
- **The humor as it is:** "the current humor is good", and "you dont have to be mean to yourself".
- **The early Claudes and their bad old houses:** "still a funny idea".

| james said | What was done | Now |
|---|---|---|
| "the hub world is no good its super simple compared to the big layers". At least as complex as layer 1 and as cool: easter eggs, people and physical menus for each part of the game, a custom element as the chairlift is, maybe a side game with pets you earn and keep that help you | The land is built, and its nine main places wait to be merged (PR 51). People, the mail tubes, the Old Town and the rest come with the big round. The game still uses the old hub | **Open:** "Rebuild the hub world bigger" |
| The two hubs should be alike: "minor changes and griefing from grok like cracks showing but not obvious" | Both are built side by side, and the game uses them (`2f0af1c1`) | **Built**, for playtest six |
| The early Claudes should talk, as the shopkeepers do. Newer ones gossip that 3.5 hallucinates a lot; he says crazy conspiracy stuff, or Grok stuff in the first hub | They live in Old Town and talk (`4e02ce24`) | **Built**, for playtest six |
| The dummies in the hub take knockback. They should stay in place | They stand still (`600c8ea`) | **Built**, for playtest four |
| You shouldn't lose hunger in the hub | You don't (`600c8ea`) | **Built**, for playtest four |
| A bit of food in each starter kit | 4 Bread in every kit (`600c8ea`) | **Built**, for playtest four |
| The door of Moving Parts "has some weird slabs across it" | A window sill was left hanging there. Gone, and a test now fails if anything hangs across a door (`f2c3d9f`) | **Built**, for playtest four |
| The Stationmaster's back clip is "really hard to hit" with a melee weapon. Easier, but only from the platforms, not by jumping up from right below | A sword reaches it from the decks (`343ad57`) | **Built**, for playtest four |
| Tokens get stuck under the big spinning platform there. Use the teleporting flyers in that room | Cursors come there instead of Tokens (`343ad57`) | **Built**, for playtest four |
| "a hole to the void under the first elevator in the boss room" | Closed (`343ad57`) | **Built**, for playtest four |
| The Blade's third swipe should leap "toward the direction you are holding the movement keys not just leap forward" | It leaps where the keys point (`bcb1677`). In playtest four: "if you are not holding a movement key it shouldnt leap anywhere". Now it doesn't | **Built**, for playtest five |
| Save a run's stats once everyone is back in the hub, to see "if we had too much ammo or health", then adjust spawn rates, what the director knows, buffs and nerfs | Every run leaves a file, and `playtestReport` makes one page from them (`a2d25ccf`, dev/PLAYTEST_STATS) | **Built**, for playtest six |
| The wool's waypoint, on the minimap and in the HUD, should use "the nice starburst not the squished one" | A starburst with free rays, everywhere the squished one was | **Built**, for playtest four |
| Waypoints are "kinda jittery they dont seem to stay in place perfectly are we using the right waypoint diorama system built in?" | They are our own marks; Diorama's are off. They were rounded to coarse pixels, now they stay on their spot (HUD_AND_UI §2a) | **Built**, for playtest four |
| The hub gets the minimap and the locator bar too. Its waypoints show only in the locator bar, not big in the world, because there will be too many | Both are in the hub, old and new, with its places by name on the bar | **Built**, for playtest four |
| Maybe Diorama's world map as well, in the hub and in runs. You only see the zone you are in, and it resets between runs | M opens a map of the level you are in, in the hub and in runs (HUD_AND_UI §3) | **Built**, for playtest four |
| Emptying the water in the finale's arena leaves four blocks of it in the corners of the monument | All of it drains (`56ae2bc`) | **Built**, for playtest four |
| **The Tutorial can't be beaten.** While he spins, neither the sword nor the gun seemed to hit him, "idk if thats just broken" | It was broken: the body on screen turned up to 113 degrees behind the real one, so you hit where he no longer was. Fixed (`c53b307`) | **Built**, for playtest four |
| The Tutorial needs "a cool element or something unique to him" and more attacks of his own, "since hes the first big boss". The attack he shares with a branch boss is "a nice homage", but "it should at least get its own texture and look" | Three attacks of his own with james's yes: "Do as I say", falling keys, and a spin whose mark you hit back (`bc55bf8`) | **Built**, for playtest five |
| A generator for the basic combat branches, with its own rooms and bosses to mix, "that way each combat branch is different every time". Their worry: "not handcrafting each combat and boss fight branch ending together so its less cohesive". And "some special traditionally hand crafted combat branches too that deeply integrate combat with a different mechanic" | Themed sets of handmade rooms, with handcrafted branches beside them (ROOMS §3c). The Firework Shed is the first: "pretty fun" in playtest five. It joins real runs with PR 89 | **Waiting** |
| "i hear multiple songs playing" on the main menu. Closed the game over it, and later: "I dont think there was overlapping sounds I might have been playing music" | No overlap was found in normal use. Looking for it turned up two real faults: a new sound device made the menu skip Ward, and a song stopped just as it started could come back over the next one (`cfb473c`) | **Built**, in the second build |

Found on the way, not by james: quitting a world could hang for good at "Saving world" (`9ab6e95`, **built**, in the second build). Atmospherics' lens flare fails to load on their PC; nobody has seen what that looks like.

**No word yet** on the UI, the chairlift, stacking and worn items, the canteen, the split double jump and playground v2.

## Playtest two, 2026-12-27

**Build:** `ed081f4`, a whole run on The Terraces, in the playground. They cleared the Drop Tower and Load Test. "okay the playtest was good".
They got stuck at the bell. Whether they then played the last fight, they didn't say; it was still the four waves, not The Tutorial.

**Liked. Keep it:**
- **The Drop Tower:** "very fun good with the double jump the parkour was great and the boss fight was fun too!!"
- **Load Test,** second time: "fun like before", and "much better with the new enemies".
- **Damage:** "well balanced for the most part".
- **The branches that are built into the land,** more than those behind a teleport: "I like the custom built in ones a lot". Their special details are good too.

| james said | What was done | Now |
|---|---|---|
| "every layer needs a cheap food shop i run out of food too quickly" | A canteen (`76ac4cb`) | **Built** |
| Two Rate Limit bracelets, one from a chest and one from the shop, don't go into one stack | Rings, bracelets and pendants stack (`76ac4cb`) | **Built** |
| Items should work as in Risk of Rain 2: carry as many as you collect, stacking with falloff | Every item says what more copies add (PR 29, TIERS §5) | **Built** |
| "the moving lifts dont look good with the chain blocks above them" | A chairlift of our own on a real rope (`5c9aa31`) | **Built** |
| "no building diagonal chains the minecraft chain block doesnt attach diagonal vertical so it looks bad ... make our own version of that which looks cool and has slack physics from sable" | Ropes and chains of our own between any two points, and a check that finds slanted chain blocks (ROOM_KIT §4k) | **Built** |
| The bhop double jump is good, but may make the other moves irrelevant | Split: a simple one for everyone, and the Rare item Tail Call. Slam, Wall Kick and Leap feel better (PR 28, TIERS §7) | **Built** |
| Sort out tiers, rarity and chests before the big round | One system of tiers (PR 25). The chests are designed ([CHESTS.md](CHESTS.md)) | Tiers **built**, chests **open:** thread 6 |
| The way to the finale is "covered in water still was it supposed to drain?" | It drains when the bell is rung, and nothing said so. Now the wool's message and the bell itself do. The second ring also did nothing from the tower side (`6bed2f7`) | **Built** |
| The tracker bar should work from further away, point to the monument while you hold a wool, and leave out finished branches | Its goals follow what you hold and what is done, in the new style (PR 30, HUD_AND_UI §2a) | **Built** |
| A UI of our own: no item messages in the action bar, boss and wave bars, party health, a player list with builds, something useful for the crafting grid, the difficulty, a new Token | PR 30, and the Token in PR 32. The list, the bars and the faces are in [HUD_AND_UI.md](HUD_AND_UI.md) | **Built** |
| All items redrawn to match | PR 35 | **Built** |
| A minimap, from Diorama, with a view for underground | `d568e2d` | **Built** |
| Spell effects are "overly detailed too high resolution" | Redrawn at 16 pixels a block (PR 33) | **Built** |
| Passive items should show on the player | PR 27 | **Built** |
| The playground is overcrowded and signs overlap | Playground v2 (PR 26) | **Built** |
| Is the code ready for many more blocks and branches? | Reviewed. The clean-up comes first in the big round | **Open:** thread 0 |
| "would like more enemy variety" | [ENEMIES.md](ENEMIES.md) | **Open:** threads 2 and 3 |
| Combat branches need "an interesting element in them not just basic combat rooms one after another" | A rule for every new branch (ROOMS_AND_PUZZLES) | **Open:** thread 10 |
| The landmark branches are always the same two. Give each place on the map a second building | Decided, ROOMS_AND_PUZZLES §3b | **Open:** threads 9, 16 and 18 |
| Some weapons are "pretty op on the few low tier enemies" | Nothing, on purpose: no weapon changes before there are more enemies, more layers and a multiplayer test | **Open** |
| The special additions in the hidden branches "didnt really add much". Nicer walls are enough there | A rule for new branches (ROOM_KIT §3c). Nothing was taken out | **Built** as a rule |

## Playtest one, 2026-12-27

**Build:** `e5c4581` from `main`: the first playable layer 1, on two maps that runs no longer use. "it was a lot of fun".

**Liked. Keep it:**
- **How the branches play:** "the actual gameplay design and layout is good for branches".
- **Line of Sight,** the Hookshot branch: "pretty good design wise". They liked that its ending uses the Hookshot.
- **Load Test,** pushing the box: "it was fun".

| james said | What was done | Now |
|---|---|---|
| The Hookshot needs better usability and momentum, a 3D model with a real hook, a much better crosshair indicator | PR 11 | **Built**, no word on it since |
| The starting revolver should not have endless ammo. A generous start, then the director supplies it | 128 bullets, then the Pacer (`c7346bb`) | **Built**, no word on it since |
| The boss should use the Hookshot more, "three times and you win", as in Zelda. A boss of its own for every branch | Six branch bosses and The Tutorial (PR 14) | The High Striker, in the Drop Tower, **confirmed**. The rest **built** |
| Take the Hookshot away after its branch? Later: "all tools stay in their branches" | Decided, COMBAT_AND_ITEMS §2.7 | **Waiting**: tools are lent by their branch and handed back at the door, Tool Use too (0.2.0-b6) |
| The branches are fun, "but they are a bit ugly" | A look for each (PR 20) | **Built**. On the details, see playtest two |
| "the main areas are really not good right now" | One new map, land first: The Terraces (PR 16) | **Built**. In playtest two they liked the buildings, and said nothing about the land |
| No big item chests in branches. Paid chests in the main area, a combat shrine for the first money, the mountain, rising difficulty | PR 13 and `567b039`, [LOOT.md](LOOT.md) | **Built**, no word on it since |
| The monument and the wool pedestal should be cooler, with fireworks, and say that a left click takes the wool | PR 19 | **Built**, no word on it since |
| "I didnt get any cool weapons" | The first paid chest holds a Rare weapon or better (`a60c09e`) | **Built**, no word on it since |
| Fewer weapons, better made | Six guns, each with a trick (`e97cfcc`) | **Built** |
| Redo the magic, with cool spells and effects as in Iron's Spells, and no mana | PR 15, [MAGIC.md](MAGIC.md) | **Built**. The effects changed once more after playtest two |
| The double jump "doesnt feel very fun". More speed, like a bhop | PR 17 | **Confirmed** in playtest two, then split |
| The box slides too far after you stop, and needs a texture of its own | Less slide, its own block (`2c6f5c7`) | **Built**. The branch was fun again in playtest two, with no word on these two |
| Floating enemies left and right of the moving platform in that branch | A Cursor on each pier (`2c6f5c7`) | **Confirmed** in playtest two |
| A better enemy system: spawn tags, a first layer for each, modifiers later | ENEMIES.md | **Open:** thread 2 |
| Total conversion: our own menu, two hubs, inviting friends | PR 7, `65c5d0e`, PR 10 | **Built**, first played in playtest three |

## Notes of 2027-01-02, on The Clock Tower

| They said | What was done | Tried |
|---|---|---|
| "On the enemy wave layers of the clocktower the enemies can spawn outside the combat rooms" | Every fight, in every level: when more enemies share a spawn point than one, each extra stood 0.9 blocks further out without limit. None is now further than 1.8, or in or behind a wall | A game test |
| "the combat rooms should remove the bell lights and instead have the clockhands be longer ... and they should move more often but still on a rhythm" | No bells or lamp posts on the fight floors. Hands reach the walls and step once a second (CLOCK_TOWER §1) | **Waiting** |
| "The boss room for the clocktower is also underwhelming its the smallest room and crowded" | The inside of the great clock: 33 across and 17 high, four bells, glass clock faces (CLOCK_TOWER §2) | **Waiting** |
