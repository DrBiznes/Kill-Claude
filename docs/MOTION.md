# The player's body

**Built, and part of 0.1.0** (**Decided**, james, 2026-12-28). The moves themselves are **Claude's call** until james has played with them. Which mods were looked at and why this one: [research/PLAYER_ANIMATION.md](research/PLAYER_ANIMATION.md).

What others see of you, and what you see of yourself over the shoulder (V, [CAMERA.md](CAMERA.md)). First person is not here: weapons in your own hand are `MeleeHandClient`'s.

## 1. Three layers, each over the one before

| Layer | What | In code |
|---|---|---|
| Steps | The chest goes where you look, only the legs go where you walk. Minecraft turns the whole body instead | `Footwork` |
| States | As long as something is so. Now: flat out in a mail tube, turned along the pipe | `MotionClient.StateLayer`, `TubePose` |
| Moves | Single ones the server names: every hit of the Blade, Reply All and the weapons with a chain (`Move.motion`) | `Motions.play` |

A bone that a move doesn't name keeps doing what it did, so legs go on running under a blow.

### 1a. Pushing a crate

**Claude's call** (0.2.3; james asked for it and left the way to us). Walking a loose body along (GAME_DESIGN §1b) shows as a state: leant 22 degrees into it, both hands flat against it at chest height, swaying with the steps. The legs are not named, so they walk as the pack or Minecraft has them.

- **Player Animation Library, not Touch'n Motion.** Touch'n Motion decides by itself, on each client, from the blocks around a hand; it has nothing the server can switch on, and a Sable body is not a block to it. Our state layer is where things that last already are, `EmfBody` lays it over the pack's walk, and others must see it, which needs the server's word anyway.
- **The server says who pushes** (`PlayerPush.pushing`, `PushingPayload`): on after 2 ticks with a body in hand, off after 4 without, and again every 10 ticks while it lasts, so somebody who comes near later sees it too. A client that hears nothing for 25 ticks takes it as over.
- **What wins:** a blow plays over it, as over any state. With a gun in the main hand, or while using something (a drink, a bow), there is no pose: those arms are busy and the crate goes on all the same. A blade or wand in hand goes along, pointing at the crate. A ride comes first.
- **Not in first person:** the library draws nothing there.
- **Try it:** PHYSICS TOYS, **Push a crate**. `KC_SELFTEST_ONLY=push` has a robot walk one along, straight and at a slant, with pictures from behind.

## 2. A new move

1. Draw it: a line in `art/motion/player_motions.py`, or in Blockbench as a GeckoLib animation, saved in `assets/killclaude/player_animations/`. Bones: `head`, `torso`, `right_arm`, `left_arm`, `right_leg`, `left_leg`, `right_item`, `left_item`, and `body` for all of them.
2. `Motions.play(player, name, ticks)` on the server, where the hit starts. Everybody near sees it. With 0 ticks it lasts as long as it was drawn.
3. Look at it: `KC_MOTION_SHOTS=1 scripts/cloud-client.sh` saves each move moment by moment as `run/screenshots/motion_*.png`.

- **A blow is through within 3 or 4 ticks.** The server hits at once, so a long wind-up would come after the hit. Legacy Code's is real: its blow lands at tick 6.
- **A weapon's blow is `swing` in the script,** not `blow`: wind-up, strike, follow-through, eased at both ends. No limb goes from one far side to the other (james, 2026-12-31). Each kind of weapon has moves of its own: sword, katana, two swords, daggers, rapier, spear, polearm, whip, flail, heavy, fists.
- **A turned item is moved back onto its grip** (`held` in the script, `MotionClient.tipItem` for what we draw ourselves): the library turns it about the end of the arm, and a big turn took the weapon out of the hand.
- **Bend the waist 30 degrees at most.** The head goes along with the neck but doesn't tip, so past that it looks broken.
- **What we draw in a hand ourselves,** as the second sword of Tab and Shift, asks `MotionClient.tipItem` for its angle.
- **Its moments are those of the first-person swing,** so both views tell the same.

## 3. Trying it

The playground's **PLAYER MOVES** board (Moves). `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=motion` walks to every side, swings, presses the board and rides a tube.
The lobby's two robots ([LOBBY.md](LOBBY.md) §5) show them to each other: the guest saves what it sees of the host as `build/lobbytest/guest/screenshots/moves_*.png`.

## 4. Under a pack that animates the player

**Decided** (james, 2026-12-28), part of 0.2.0: Fresh Animations and Touch'n Motion do the everyday moves (walking, stairs, a hand on a lever), and ours go on top. So draw only what is ours: weapons, tools, rides.

- **The mods** come with Gradle, and with the playtest pack. EMF and ETF are required on the client. Touch'n Motion is a file in `libs/touch-n-motion`, because it has no Modrinth page yet.
- **The resource packs** (Fresh Animations, its Player Extension, Just Expressions) may not be in our jar. The playtest pack downloads them into `resourcepacks`, and `PlayerPacks` turns them on, always. If they are missing, a line in the log says so and the body moves as in plain Minecraft.

Such a pack runs through Entity Model Features (EMF) and moves every part of the body after our library has, so our moves were lost. `motion/client/emf/EmfBody` hooks into EMF's public API and lays them over the pack's pose once more.
What a move doesn't name goes on as the pack has it. A held gun keeps the arms Iron's Arms gave it. Only `motion/client/emf` imports EMF.

**Anybody of ours drawn with the player's model gets the pack's pose too.** The hub's Claudes who sit ride nothing, so the pack stood them up and their legs were in the ground; `EmfSitters` puts the legs out again after the pack. A pose set in a model's `setupAnim` is lost the same way: lay it over in a hook there.

- **Head, chest and arms are moved on the chest as the pack has it.** Our library puts whatever hangs on the waist back where it is on a standing body. The pack lowers and leans the chest for a jump or a crouch, and the head with it, so a swing used to
  pull the chest out from under the head (james, 2026-12-29: "the head can phase through your body if you jump while attacking"). Now those parts are taken into the chest's own frame, moved there, and put back. The head also goes along with the neck when a move leans the chest. Legs stay as before. Each part takes the skin's outer layer along; the head's is `hat` in EMF's list of parts, not `headwear` as packs call it (james, 0.2.0-b6: hats and hair stayed behind).
- **EMF Compat's own way was tried beside it** (2026-12-29), through its Core as its Better Combat add-on uses it: it hands over the arms alone and lets them follow the chest. The head stays on, but the turn and lean of the chest in our swings are gone. Drawing a player cost the same in both, so ours stayed. Its code has no permission to link with Minecraft, which [LICENSING.md](LICENSING.md) asks for before copying, so none was copied.
- **Sneaking:** the pack tells a crouch by three numbers on the model that our library overwrites. EMF Compat Core, which comes with Touch'n Motion, puts them back before the pack reads them.
- **Seen with** EMF 3.3.17, ETF 7.2.11, Fresh Animations 1.11.3, Player Extension 1.1, EMF Compat Core 2.4.0 and Touch'n Motion 1.0.5: swings while standing, jumping, sneaking, running and riding, from the side and the front; and stairs, a lever, guns and the tube ride. A second robot saw them on its own screen too. Sodium, the scope, the chairlift, enemies and the hub's people were seen with the bridge as it was on 2026-12-28.
- **Cost:** in the cloud's slow software renderer, drawing one player takes about 1.1 to 2 ms with the pack and Touch'n Motion, of which our part is under 0.04 ms. Without the pack it was 0.6. `[bodycost]` lines in the log (`client/dev/BodyCost`). Not measured on a real PC.
- **To look at it:** `KC_SELFTEST_ONLY=motion_mix` swings while standing, jumping, sneaking, running and riding, with the camera at the side and then in front, a picture every 2 ticks. `motion_film` has stairs, a lever, the Blade, glider and a gun, from behind and in front.

### 4a. Eyes that blink and look: Just Expressions

**Decided** (james, 2026-12-30), part of 0.2.2: [Just Expressions](https://modrinth.com/resourcepack/just-expressions) 1.2.1 is a required pack like the two above. The Player Extension's body already asks for its face (`player_face.jpm`), so it lies under that one in `PlayerPacks`.

- **A face is switched on by painting a skin's unused corners.** The pack draws small boxes over the face and takes their colours from pixels vanilla never shows (x 0 to 7, 24 to 39 and 56 to 63 of the top 8 rows). A transparent pixel is a part that isn't there, so a skin without them looks as before. Which pixel is which part: read the boxes in the pack's `player_face.jpm`; its wiki shows only pictures.
- **It works on anybody of ours drawn with the player's model,** the hub's Claudes included. Seen in a cloud session, by `KC_FACE_SHOTS=host,gardener scripts/cloud-client.sh` (`client/dev/FaceShots`): pictures of faces moment by moment while the head turns, in `run/screenshots/face_*.png`.
- **A player's own skin** only keeps its corners if ETF's "Allow skin transparency" says "All skins"; otherwise they come out black. `motion/client/emf/EtfSkins` sets that at every start. Seen in the log and in ETF's file after a start in a cloud session; no skin from Mojang was looked at there, it can't fetch one.
- **Our Claudes have their own eyes, that now blink and look** (james, 2026-12-30: "looking dots"): the pack's 2 by 2 eye with a pupil of ink and a socket in the colour of the skin, so the face is the one it was. `Skin.eyes()` in `art/scripts/skinkit.py` paints it on every skin it saves, shopkeepers too. An eye not whole or not in its usual place stays still: the slid one of the renovated, the dummy's crosses, the last shopkeeper's. The face under an eye has no ink, or it shows black under the lid; so without the pack they have no eyes.
- **Where the pack doesn't reach, we draw the eyes ourselves from the same pixels:** the flat faces beside what somebody says (`Ui.claudeFace`: the gate, the study's offer, the ranch book, every `HubScreen`) and Claude at his workbench on the main menu (`Figure.eyes()`). The pupil's column goes where the ink was, the lid's pixel over it for a blink. Paint a face through these, never straight from the skin, or it has no eyes.
- **Seen** in a cloud session on ten of the hub's skins, hats, glasses and a renovated one among them. No shopkeeper was looked at, and no person has seen any.

## 5. Open

- The frame rate with §4 on a real PC, and two real people with it.
- Slam, Leap, Wall Kick, the wands, eating and the Hookshot have no moves of their own yet.
- The glider is a pose only. The paper plane's, hanging by both hands, is played while one carries you ([HUB.md](HUB.md) §3a).
- Two robots saw each other's moves (2026-12-28). No two people have.
