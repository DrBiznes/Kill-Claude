# The camera

**Decided** (james, 2026-12-28): our own camera in place of the mod Camera Overhaul. Subtle, like the first person of an action game, and nothing for flying or
creative mode. Films at the entrance, at the gate and when a boss comes in. The numbers and how each film moves are Claude's call.

**Decided** (james, 2026-12-30, for 0.2.2): "move the game towards being in third person by default with first person as the optional other view. but we should build the
game for both views". So the game starts in the view from behind (§3), V goes to the player's own eyes and back, and **everything is built and checked in both.**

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

## 3. From behind, and through your own eyes (V)

**The view from behind is what the game starts in.** V changes to the player's own eyes and back, and the game remembers which (`fromBehind` in `config/killclaude-client.toml`). No person has played the view as it is now. Robots have.

- **Where it stands:** 2.6 blocks behind the player's eyes and 0.75 to the right, or to the left in the options. A wall pushes the camera in at once, and it eases back out.
- **How far** is the player's own: 1.6 to 6 blocks, in the options, or **hold V and turn the mouse wheel** while playing (asked for by james, 2026-12-30). Then letting V go doesn't change the view.
- **On a sled,** or any seat that is part of a moving body, it stands in the middle, a little higher and 1.5 farther back, and turns with the sled. Nothing turns the rider's look there, so there is no aiming from beside: a rider's yaw is told from the seat.
- **F5 is Minecraft's own.** V goes to our view and back to whatever F5 was on. F5 leaves our view.
- Looking through a scope goes to the player's eyes for as long as it lasts. At the controls of a Guardian its own camera has the view.
- Code that wants another view for a while uses `CameraClient.vanilla(...)`, never `options.setCameraType`: that one is ours to set while a view of ours is on.

### The crosshair is the middle of the screen, and it is what you hit

**Asked for** (james, 2026-12-30): "better accuracy especially when using our physicallized world menus and in puzzles like hookshot branches". How is Claude's call.

Until 0.2.2 the camera looked the same way the player did, from 0.75 blocks beside them, so the two lines never met: the crosshair had to wander over the screen to stay on what the eyes looked at, and jumped at every edge. Now it is as in other games seen from behind:

- **The camera has angles of its own,** and the mouse turns those. Every frame, and before every tick, the player's look is turned onto the point the middle of the picture is on (`ShoulderAim`). Shots, the Hookshot, a click on a board in the world, a chest: all of them still go from the player's eyes along the player's look, on the client and on the server, and **need to know nothing of the camera.** Don't add a second way of aiming for the view from behind, and don't send the camera's line to the server. If something misses there, it is this that is wrong.
- **What the picture's middle is on:** the first thing that stops a shot, or somebody, from beside the player on. What stands between the camera and the player isn't aimed at. Grass and flowers are aimed through. A thing that only takes a click and stands free, a button on a post, counts within the player's reach.
- **Something in the way of the eyes that the camera sees past,** the top of a low wall: a small red point marks where the shot would end, as other games do it. The crosshair stays where it is.
- **The keys go by the picture.** Up close the player's look is turned a good way to one side of the camera's, and forward is still into the picture.
- **Guns keep Iron's Arms' own crosshair,** which is drawn in the middle of the screen and now belongs there. It and Minecraft's only draw in first person, so for that one layer of the HUD it is. Their recoil turns the player, and the camera goes with it. Ours is in [HUD_AND_UI.md](HUD_AND_UI.md) §2l.
- **When the server turns the player** (put down facing a door, a robot's aim), the camera turns so that the crosshair is on what the player was turned to (`ServerTurnMixin`). The same when the view comes back from a scope or from the player's eyes.
- **What you carry in front of you is looked through** (`CameraClient.through`). Tool Use holds a crate 2.5 blocks before your eyes, right on the line. The crosshair's line goes through that one body and ends on what is behind it, and that is where the throw goes (COMBAT §2.7a). Anything else a player holds in the air before them needs the same line.
- **What isn't aimed at the plain way says where the look should go** (`CameraClient.pull`). The Hookshot takes the anchor or enemy nearest the crosshair inside a small cone, not only one right under it: seen from behind, that cone is measured from the camera's line, and the look is turned onto what it catches (`HookAim.lookFor`), so the server, which knows only the look, takes the same one. A chest's offered items, an item on the ground there is no room for and the map of the mail tubes float where nothing stops a shot: the look goes onto the one the crosshair is on. **A new thing in the world that is clicked and neither stops a shot nor is somebody needs a line like theirs,** or from behind the click lands beside it.

## 3a. A room that rolls

**No branch uses it today:** it was built for The Wreck, a ship that went over, which left with The Cache. A roll puts you into a copy of the room that lies on another side. `ShipRoll` turns the view back by as much in the same moment, so the first picture is the one from before, and lets it go within 0.9 s: the ship seems to roll round you. The server starts it with `Films.roll`. Whoever has movement tilt at 0 gets a cut instead.

## 3b. From the side

Some places are a picture you walk about in: a strip three blocks deep in front of a wall, where in your own eyes you see nothing of the wall. There the camera stands off to one side and looks straight at it, level, like the stalls at a stage (**Claude's call**). The first is The Magic Lantern ([its page](layers/fine_print/MAGIC_LANTERN.md) §2a). It is a mode for any branch and any layer.

**Asked for** (james, after 0.2.3): "improve our side scroller view and cursor mode when on that view so it properly aims". Until then the mouse still turned the player as in first person, in a picture that can't turn: a move to the right swung the look round and into the wall or the camera, the crosshair wandered with the depth of whatever the look ended on, and a shot at an enemy beside you went where the body happened to face. Now:

- **The mouse moves a pointer over the picture,** and turns nobody (`SideAim`). The crosshair is that pointer: the game's own crosshair for what is in your hand, four white corners round it, and three pips that lead to it from your head.
- **You look at what the pointer is on,** before every tick and every frame, as from behind (§3). So guns, spells, the Hookshot, Tool Use, a throw, a swing and a click go there with no code of their own, on the client and on the server, and your body and what you hold face it. In this order:
  1. **Somebody** under the pointer: the look goes onto them, wherever in the depth of the strip they stand.
  2. **A block that takes a click,** within reach: a lever, a button, a `Site.Interact`, a `ClickBlock`, the tag `clicked_in_a_fight`. The look goes onto it, and the game draws its outline. Something of your own that is solid and clicked: `CameraClient.clicked(...)`.
  3. **What a `CameraClient.pull` names** (§3): the Hookshot's anchor nearest the pointer, a chest's items.
  4. **Else the point behind the pointer on the upright plane you stand in.** A shot at nothing flies along the picture, at any angle, to both sides, up and down, and never into the wall behind.
- **The keys go by the picture:** left and right along it, forward into it, back towards the camera, whichever way you face. Jump, dash and every other move are as always. Running needs you to face the way you go, as everywhere.
- **Coming and going:** the camera glides there and back in a quarter of a second. The pointer starts ahead of you, the way you looked. A screen (pause, inventory, chat) leaves it where it was. Stepping out of the place, dying, a film, a scope or leaving the world gives the mouse back to turning you, and you go on looking where the pointer was.
- **Each player has their own pointer.** Nothing of it is sent: the server gets the look, as from every view.
- Where the place is wider than the picture, the camera slides along with you and stops at the ends.
- **The minimap is away** meanwhile: the picture is the map, and a way out at its right would be under it.
- It is above the view from behind and below films.
- Nothing may stand between the camera and the place. What the pointer is on is looked for from where its line comes into the place's box, so a pane or a wall in front of that is nothing to it. The Magic Lantern keeps its cards and its lamp behind the camera.

**A new place that is seen from the side** says where it is, and that is all:

```java
// In a level, in its own coordinates. LiveSite tells whoever is there, and takes it back when the run ends.
AABB strip = Site.box(x0, floor - 1, 1, x1, floor + high, 4);      // where you walk. Its far side is the wall
site.sides.add(SideZone.stage(strip, floor, Direction.NORTH, 15, 70, 0.22));
//                            box    feet   camera looks    back fov  how far up the picture the floor lies

// Anywhere else: say it to a player, in the world's coordinates. An empty list ends it.
Films.sideViews(player, List.of(zone));
```

`SideZone.stage` puts the camera before the middle of the box. A `SideZone` of your own takes any eye, any of the four ways and any angle. What is solid in it hides what is just outside its edge, on the side away from the middle: keep signs and buttons a block or two off. Keep the strip shallow: 3 to 5 deep reads well, and deeper than that the picture lies about who is in front of whom. Whoever is within 0.75 of the box stays in the view, so a step over its edge doesn't flick it.

**Not built:** a pad's stick as the pointer; a way for a player to switch the view off.

**Try it:** playground, New things, **SIDE VIEW**: a white wall with seven targets to both sides, up and overhead, a lever, a button and two Hookshot anchors. Take any weapon from the menu. `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=side` puts the pointer on each target with a gun and a wand that shoots straight and wants every one hit, then a shot at nothing, a swing to each side, the Hookshot at an anchor, the lever, the keys, a pause and the inventory, and out and in again.

## 3c. Where somebody aims

**One place answers it: `camera.Aim`,** on the server and on the client. `Aim.from(player)` and `Aim.way(player)` are the line from their eyes along their look; `Aim.point(player, far)` is what their crosshair is on, the first thing on that line that stops a shot, or somebody. It is right in first person, from behind and from the side, because both of our views turn the look onto the crosshair before every tick (§3, §3b). Whatever does not fly from the player's own eyes and still has to end where they aim, a pet's shot, a mark on the ground, asks there. Don't read the camera, and don't send its line or the pointer to the server.

## 4. Films

A film starts wherever the camera is and ends in the view the player plays in, from behind or through their eyes, so there is never a cut. Meanwhile the HUD is gone, bars close in, and the controls rest. Only a boss's film can be skipped (§4a).

| Film | When | What |
|---|---|---|
| `EntranceFilm`, 2.3 s | Going on from picking a kit (LOBBY §1) | From in front of the party, half a circle round you and over your shoulder into your own view: from the sea to the island. You face the hub already. Can't be skipped: it is the way from the lobby's picture into your eyes |
| `GateFilm`, 3.4 s | The gate takes the party (HUB §8a) | Steps out of you, shows you before the light, then flies into it as it closes over the screen. If something is in the way, or the gate is far off, it only rises and looks. Can't be skipped |
| `ArrivalFilm`, 1.7 s | The light opens on the other side | From above and behind into your eyes. You can walk already. Left out under a low ceiling |
| `LeaveFilm`, 0.9 s and then as long as the screen is black | The party goes on to the next layer (§4d) | Steps out of you to where the party and the Keeper's model are both in view, also under a low roof. `ArrivalFilm` brings it back on the other side. Can't be skipped |
| `BossFilm`, about 4 s (6 s for The Tutorial) | A boss comes in for the first time | Three parts with cuts between them, different for every boss (§4a) |

- **Nobody pays for a boss's film.** The boss does nothing and can't be hurt until it is up, and nothing at all hurts whoever was shown the film until then (`Films.shielded`). Only players within 64 blocks who aren't watching get it.
- The last fight of the game keeps its own staging ([FINALE.md](FINALE.md)) and gets the shakes.
- A new film is a class that extends `Film`, played with `CameraClient.play`. What the server starts goes through `Films` and `FilmPayload`.

## 4a. A boss comes in

**Asked for** (james, 2026-12-28): the intros were "very weak", and the camera can do more than they used. He watches them with friends and on every run, so they stay short and can be skipped. How each is shot is Claude's call.

**The boss looks at the party.** Every picture is shot from the players' side of it, so when it comes in it is turned to where they stand (`BossEntity.facePartyFor`, from `Films.bossEnters` and before `BossBattle` adds it to the world). Until
2026-12-29 a level always put its boss down looking north, and whoever came from the north saw its back in every picture (james: "facing away from the camera when clearly they should be looking at the camera"). One that hangs on something goes
round it (`faceFilm`), and one that is only seen from one side stays as it was put.

**Three parts, and a cut between them.** A film still begins in the player's eyes and ends there without a cut. The cuts are inside it.

| Part | How long | What |
|---|---|---|
| The place | 1.3 s (1.8 s for a final boss) | The camera leaves the player and shows where it will be. **The boss isn't there yet** |
| It gets up | as long as its `spawn` animation: 2 s, 3 s for The Tutorial | One to three shots of its own. The cut to the first is the moment it appears |
| Its name | 0.9 s (1.2 s) | It stands, to the right of the middle. Its name comes down at the lower left with a small shake, with its line under it, and stays a moment after the film |

- **Every boss has a storyboard of its own** in `Storyboards`: one line, made of the shots below. It is shot the way the boss is fought. The Stargazer from your knees and up along it, the Dockhand from above like a crane, the Egg Timer's picture turns over, the Grandfather's swings like a pendulum, Jack's is nothing but a box for a long while. A boss without a line gets a plain one, so a new boss has a film at once.
- **The shots** use what the camera can do beyond standing somewhere: a crash zoom, a zoom against the camera's own move (the room closes in behind the boss), a crooked picture that comes straight, one that turns right over, a swing, a rush along the floor, a turn down from above.
- **A shot is two `Key`s** and how the camera gets from one to the other. Places are given in the boss's own sizes, measured on its model and not its hit box, so one shot fits a small boss and a tall one. Round the boss the camera goes in an arc.
- **Walls.** Every shot is checked from the boss to the camera. All of a film is mirrored if the other side is freer, and a shot that still doesn't fit is pulled in, but never into the boss.
- **A party skips together** (james, 2026-12-29: "it should wait for everyone to skip"). Jump is a say, not a skip. The corner reads how many of those watching have pressed it, and the film ends for all of them at once when that is everybody (`BossEntity.votes`, `Films.skip`). Alone, that is at once. Whoever has left, has died, has boss intros off or has seen it to its end isn't asked. Until then the boss waits out of sight, and afterwards with its name, only for as long as somebody still watches. This is the rule for any film a party watches together and can skip. The boss's is the only one so far. Two real games try it: `runRunSelfTest -Pguest=film` with `runRunGuest`.
- **The name** was one of Minecraft's titles before the boss was there. Now it belongs to the film (`BossCard`). Whoever skips before it, has intros off, is too far off or only watches gets the title as before.
- **A pose for the name.** In the last part the boss holds the wind-up of the attack it is known for (`Intro.pose`: its first attack, or the one named there). A boss that gets an animation made for this moment only needs its name in that list.
- **The name has a sound** (`NameSound`, [SOUND.md](SOUND.md) §4): a heavy blow and metal that rings on. Nobody has heard it yet.
- **The fight's song follows the film** ([SOUND.md](SOUND.md) §3c): silent for the place, it begins on the cut to the boss and is at full strength when the name comes down.
- **Checked in the real rooms** with `KC_SELFTEST_ONLY=intro_arenas`: a robot starts a run at every boss and walks in, or rings the bell. Three it can't start that way yet: the Drop Tower, The Snow Globe and The Ice Hotel. Their films were only seen on the playground.

## 4d. From one layer to the next

**Decided** (james, 2026-12-31): the beam copied Risk of Rain 2 too closely. The Keeper shows the next world as a little model, the party comes apart **into cubes** and streams into it, the screen goes black while loading, and they are put together again on the other side. **What you wear comes apart with you** (james, 2026-12-31). The workshop and the Keeper share one model of each world (HUB §4a). Numbers and staging are **Claude's call**. Built. No person has tried it.

1. **The Keeper is asked twice,** as before. Once the next layer is ready they turn to the party (0.5 s) and `unpack` (2 s): a pedestal appears on their right and the next world's model grows on it, 1.5 times its workshop size, with its weather. Nothing hurts the party from the moment the second answer is given until 3 s after they land.
2. **One after the other they come apart,** 0.2 s apart, top down, into small cubes. The cubes fly in an arc into the model's `intake` point. Everybody sees everybody go, in both views.
3. **The cubes have the colours of what they were:** your own skin, every worn item with all its copies, what is in your hands, both swords of Tab and Shift. They are read from what the game draws, so a new item needs nothing. Hats go first and come back last.
4. **Black closes over your screen** once your last cube is in, shut 0.7 s after the last of the party. Then the server moves the party.
5. **On the other side** the black waits until the land is drawn, 1.5 s at most, and opens in 0.9 s with `ArrivalFilm`. Cubes gather and stack feet first, one player after the other. No model or Keeper is needed there. You can walk at once.
6. **The layer's name** waits for the screen to open (`CameraClient.crossing()`).

- **The model is as the player has earned it:** a world never beaten shows `unfinished`, a beaten one `idle`, so two players may see different ones. A world with no model, the ending, shows the workshop's sheet.
- **Where the model stands:** on the Keeper's right, or their left if only that has room: solid ground, nothing in the way, no liquid. With no room, or between the ending's stages where there is no Keeper, the party leaves without it and the cubes fly to a point ahead.
- **A stuck load** still opens after 8 s, and a change of dimension forgets all of it.
- **Sounds** are vanilla: small stone clicks as cubes leave and land, rising and falling in pitch. Nobody has heard them yet.
- **Later, Proposed:** on layers 2 and 3 one gray cube goes wrong and corrects itself.

**In code,** the server says who and when (`camera.Ceremony`, `camera.Films`, `FilmPayload`). The pedestal and model are an entity, `world/miniature/ShownWorld` (`killclaude:shown_world`), which reads the `intake` bone's pivot from the model file. The cubes, the black and the films are in `camera/client`.

## 5. Options

**Options > Camera...**, for each player: the view (from behind or own eyes), how far behind, which shoulder, movement tilt and shake (0 to 200%), boss intros. Minecraft's **Distortion Effects** turns tilt and shake down too.

A screen on the first start that asks for the view among other things is planned for 0.3.0 ([HUD_AND_UI.md](HUD_AND_UI.md) §6e).

## 6. Trying it

The playground's **CAMERA** board (Moves) has the view, the camera nearer and farther, and every shake and film on a button, with **The whole crossing** for §4d where you stand, and **BOSS INTROS** (Worlds and bosses) has every boss's: it comes in where you look, with no fight. `KC_SELFTEST_ONLY=intros` plays them all and skips one (`KC_INTRO=<boss>` for a single one), `intro_arenas` plays each where the boss really comes in. `KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=camera` presses V and F5, moves the camera off and back, walks, stands
at a wall, plays and skips the films, and lets a boss come in. `KC_SELFTEST_ONLY=camera_use` plays with V on: guns and a wand that must hit, a scope, the chairlift, a Guardian. `camera_bodies` puts it beside a physics object, `camera_tool` grabs a crate with Tool Use from behind, looks past it and throws it at a mark. `side` is the view from the side (§3b). The entrance and the gate as they really are: `runHubSelfTest`.

**The playground's robot plays through its own eyes** until its script presses V, and keeps nothing it changes. `KC_SELFTEST_BEHIND=1` plays any part of it from behind instead: that is how to check something in both views. The robots that play the hub and whole runs are seen from behind, as a new player is.
