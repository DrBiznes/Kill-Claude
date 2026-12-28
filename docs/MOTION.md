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

## 2. A new move

1. Draw it: a line in `art/motion/player_motions.py`, or in Blockbench as a GeckoLib animation, saved in `assets/killclaude/player_animations/`. Bones: `head`, `torso`, `right_arm`, `left_arm`, `right_leg`, `left_leg`, `right_item`, `left_item`, and `body` for all of them.
2. `Motions.play(player, name, ticks)` on the server, where the hit starts. Everybody near sees it. With 0 ticks it lasts as long as it was drawn.
3. Look at it: `KC_MOTION_SHOTS=1 scripts/cloud-client.sh` saves each move moment by moment as `run/screenshots/motion_*.png`.

- **A blow is through within 3 or 4 ticks.** The server hits at once, so a long wind-up would come after the hit. Legacy Code's is real: its blow lands at tick 6.
- **Bend the waist 30 degrees at most.** The head stays where it is, and past that one sees between it and the chest.
- **What we draw in a hand ourselves,** as the second sword of Tab and Shift, asks `MotionClient.tipItem` for its angle.
- **Its moments are those of the first-person swing,** so both views tell the same.

## 3. Trying it

The playground's **PLAYER MOVES** board (Moves). `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=motion` walks to every side, swings, presses the board and rides a tube.
The lobby's two robots ([LOBBY.md](LOBBY.md) §5) show them to each other: the guest saves what it sees of the host as `build/lobbytest/guest/screenshots/moves_*.png`.

## 4. Under a pack that animates the player

**Decided** (james, 2026-12-28), part of 0.2.0: Fresh Animations and Touch'n Motion do the everyday moves (walking, stairs, a hand on a lever), and ours go on top. So draw only what is ours: weapons, tools, rides.

- **The mods** come with Gradle, and with the playtest pack. EMF and ETF are required on the client. Touch'n Motion is a file in `libs/touch-n-motion`, because it has no Modrinth page yet.
- **The two resource packs** may not be in our jar. The playtest pack downloads them into `resourcepacks`, and `PlayerPacks` turns them on, always. If they are missing, a line in the log says so and the body moves as in plain Minecraft.

Such a pack runs through Entity Model Features (EMF) and moves every part of the body after our library has, so our moves were lost. `motion/client/emf/EmfBody` hooks into EMF's public API and lays them over the pack's pose once more.
What a move doesn't name goes on as the pack has it. A held gun keeps the arms Iron's Arms gave it. Only `motion/client/emf` imports EMF.

- **Seen with** EMF 3.3.17, ETF 7.2.11, Fresh Animations 1.11.3, Player Extension 1.1, EMF Compat Core 2.4.0, Touch'n Motion 1.0.5 and Sodium 0.8.13: moves, guns, scope, chairlift, all enemies, the hub's people, first person, and a second robot's screen (that one without Sodium).
- **The same mods without the bridge:** no swing, no hands on the glider, and the gun hangs down.
- **Cost:** in the cloud's slow software renderer, drawing one player took about 0.6 ms without the pack, 0.85 with it and 1.6 with Touch'n Motion. `[bodycost]` lines in the log (`client/dev/BodyCost`). Not measured on a real PC.
- **To look at it:** `KC_SELFTEST_ONLY=motion_film` takes a picture every 2 ticks: stairs, a lever, the Blade, glider and a gun, from behind and in front.

## 5. Open

- The frame rate with §4 on a real PC, and two real people with it.
- Slam, Leap, Wall Kick, the wands, eating and the Hookshot have no moves of their own yet.
- The glider and paper plane are poses only. There is no plane to sit in yet ([HUB.md](HUB.md) §3).
- Two robots saw each other's moves (2026-12-28). No two people have.
