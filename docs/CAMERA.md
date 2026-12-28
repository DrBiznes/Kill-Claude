# The camera

**Decided** (james, 2026-12-28): our own camera in place of the mod Camera Overhaul. Subtle, like the first person of an action game, and nothing for flying or
creative mode. A view over the shoulder on V, which leaves F5 alone. Films at the entrance, at the gate and when a boss comes in. The numbers and how each film
moves are Claude's call.

It is built on [Perspective API](research/PERSPECTIVE_API.md). In code: `camera` (the server only says what happens) and `camera/client` (everything that looks).

## 1. Moving

| What | How much |
|---|---|
| Lean into a step to the side | about 1° walking, 1.2° sprinting, never more than 2.3° (a dash) |
| Lean into a turn | up to 0.8° |
| Knees on landing | up to 15 cm down and back, by how far you fell |
| A nod when you start, stop, jump or fall | up to 0.7°, over in a moment |
| Standing still | a breath of 0.1°. In water a slow sway of 0.5° |

- **Nothing that lasts moves the point you aim at.** What lasts may only roll the view or shift it a few centimetres. Keep to this when adding to it.
- It goes by what the player really moved, so running into a wall leans nowhere. A seat halves it, and so does a view from outside.
- Off while flying, watching, sleeping and in a film.

## 2. Shaking

- One strength from 0 to 1 that fades within a second. A second hit on top adds only a quarter, so a volley never throws the view about. At most 1.7° of roll.
- **A boss's attack needs no line of its own.** The heavy sounds shake: mace slams, explosions, anvils, the sonic boom (`Shake.HEAVY`). Louder and deeper is
  stronger, farther off is weaker. So a new attack shakes as soon as it sounds heavy. What players do doesn't shake this way.
- Anything else: `CameraClient.shake` on the client, `Films.shake` on the server.
- The small kick when you hit something or are hit is older and stays in `client/fx/ImpactFx`.

## 3. Over the shoulder (V)

- 2.6 blocks behind the player's eyes and 0.75 to the right, or to the left in the options. A wall pushes the camera in at once, and it eases back out.
- **F5 is Minecraft's own.** V goes to our view and back to whatever F5 was on. F5 leaves our view.
- **The crosshair tells the truth.** Shots still leave from the player's eyes, so it sits on what those eyes look at instead of the middle of the screen. Guns keep their own crosshair; ours is in [HUD_AND_UI.md](HUD_AND_UI.md) §2l.
- Looking through a scope goes to first person for as long as it lasts. At the controls of a Guardian its own camera has the view.
- Code that wants another view for a while uses `CameraClient.vanilla(...)`, never `options.setCameraType`: that one is ours to set while a view of ours is on.

## 3a. The ship that rolls

In The Wreck ([Cache](layers/cache/README.md) §7a) a roll puts you into a copy of the ship that lies on another side. `ShipRoll` turns the view back by as much in the same moment, so the first picture is the one from before, and lets it go within 0.9 s: the ship seems to roll round you. The server starts it with `Films.roll`. Whoever has movement tilt at 0 gets a cut instead.

## 3b. From the side

Some places are a picture you walk about in: a strip three blocks deep in front of a wall, where in your own eyes you see nothing of the wall. There the camera stands off to one side and looks straight at it, level, like the stalls at a stage (**Claude's call**; the first is The Magic Lantern, [its page](layers/fine_print/MAGIC_LANTERN.md) §2a).

- The server says where such places are: `Films.sideViews(player, zones)` with a `SideZone` each (the box you stand in, where the camera is, which way it looks, the angle). `SideView` on the client does the rest, and goes back to your own view when you step out.
- Where the place is wider than the picture, the camera slides along with you and stops at the ends.
- **The keys go by the picture:** left and right along it, forward into it, back towards the camera. **The mouse still turns and tilts you,** so you aim as always, and the crosshair sits on what your eyes look at, as over the shoulder.
- It is above the view over the shoulder and below films. Looking through a scope leaves it.
- Nothing may stand between the camera and the place. The Magic Lantern keeps its cards and its lamp behind the camera for that.

## 4. Films

A film starts wherever the camera is and ends in the player's own view, so there is never a cut. Meanwhile the HUD is gone, bars close in, and the controls rest. Jump skips it.

| Film | When | What |
|---|---|---|
| `EntranceFilm`, 2.3 s | Going on from picking a class (LOBBY §1) | From in front of the party up over your shoulder and into your eyes, while you turn round to the hub |
| `GateFilm`, 3.4 s | The gate takes the party (HUB §8a) | Steps out of you, shows you before the light, then flies into it as it closes over the screen. If something is in the way, or the gate is far off, it only rises and looks. Can't be skipped |
| `ArrivalFilm`, 1.7 s | The light opens on the other side | From above and behind into your eyes. You can walk already. Left out under a low ceiling |
| `BossFilm`, 2 s (3 s for The Tutorial) | A boss comes in for the first time | Over to its front, low, a slow move past it, and back |

- **Nobody pays for a boss's film.** It lasts exactly as long as the boss takes to get up, when it does nothing and can't be hurt. Only players within 64 blocks who aren't watching get it.
- The last fight of the game keeps its own staging ([FINALE.md](FINALE.md)) and gets the shakes.
- A new film is a class that extends `Film`, played with `CameraClient.play`. What the server starts goes through `Films` and `FilmPayload`.

## 5. Options

**Options > Camera...**, for each player: movement tilt and shake (0 to 200%), boss intros, which shoulder. Minecraft's **Distortion Effects** turns tilt and shake down too.

## 6. Trying it

The playground's **CAMERA** board (Moves) has every shake and film on a button. `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=camera` presses V and F5, walks, stands
at a wall, plays and skips the films, and lets a boss come in. `KC_SELFTEST_ONLY=camera_use` plays with V on: guns and a wand that must hit, a scope, the chairlift, a Guardian. `camera_bodies` puts it beside a physics object. The entrance and the gate as they really are: `runHubSelfTest`.
