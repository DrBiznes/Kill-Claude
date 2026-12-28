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

## 4. Open

- Slam, Leap, Wall Kick, the wands, eating and the Hookshot have no moves of their own yet.
- The glider and paper plane are poses only. There is no plane to sit in yet ([HUB.md](HUB.md) §3).
- Two robots saw each other's moves (2026-12-28). No two people have.
