# Sound and music: a brief for one thread

Part of the big round ([dev/BIG_ROUND.md](dev/BIG_ROUND.md)). One thread owns how the whole game sounds. What is built says so: §2, §3a and §6.

## 1. What james decided (2026-12-27)

- **The music is Minecraft's own,** picked track by track, as for the main menu.
- **It doesn't play all the time.** "it should be more like minecrafts default music system but also boss fights and waves and more reactive with what you can do with the built in sounds".
- **Sound effect passes** on items, weapons and the rest: one sound direction, together with the new UI and the enemies.
- **Voices** (2026-12-28): Claude only beeps. Grok has recorded lines, on the road to the last fight and in it ([FINALE.md](FINALE.md) §2). They play on the *Voice/Speech* slider.
- **Sound Physics Remastered** is installed beside our mod. No special code and no mixins.

The rest is Claude's call.

## 2. Sound Physics Remastered

It adds echo, and muffles what is behind a wall. Checked 2026-12-27:

- **Version** 1.5.5 for NeoForge 1.21.1 (its page calls it a beta), pinned in `gradle.properties`. It needs no other mod.
- **Licence** GPL-3.0-only. So it is its own file beside ours, from its own page: never packed into our jar, no code copied, and no code of ours calls it. The playtest pack links to it like the other mods.
- **In development** every client has it, servers don't. `-PplainSound` leaves it out, to compare. Our mod runs with and without: a robot played a whole run with it, and a boss without.
- **It leaves our music alone.** It only touches sounds that come from a place.
- **Its settings are its own** (`config/sound_physics_remastered`), and we don't change them.

**Still to listen for,** by james: a telegraph or a shot must stay clear round a pillar; the Host Tower and sealed branches must not drown in echo; no lost frames in a big fight. If ours needs different values, that is a file on the player's side, so james decides.

## 3. Music

| Moment | What plays |
|---|---|
| Menu, lobby, loading | As built: *Ward* before the first win, *Wait* after it, then *Taswell* |
| The credits | *Wait*, for as long as they roll (HUD_AND_UI §6a) |
| Playground | *Aria Math*, *Biome Fest*, *Blind Spots*, *Haunt Muskie*, *Dreiton* and *Moog City 2* (C418) take turns, with a minute or two of quiet between. james asked for more songs (2026-12-28), the picks are Claude's |
| The hub | A track now and then, long quiet between |
| Main area, exploring | **As in Minecraft: one calm track, then minutes of nothing but the place itself.** Each world has three to five tracks of its own |
| Going into a branch | Whatever plays fades out. Quiet at first, so that the branch has a sound of its own |
| Waves | No song for a small fight. A pulse made of built-in sounds that thickens with the Pacer's intensity, and stops on the last kill |
| **Boss, finale** | A track, always. It starts with the boss's film (§3c), and each round changes something you hear. It ends on the last hit, not on a fade |
| **A wool on the monument** | A victory piece of our own, five seconds (§3b) |
| After a win | A short quiet, then the calm track comes back |
| The ending | A song for each part of the road and of the last fight. At first one you know, wrong: too slow |
| Out, watching the others | It thins out. No jingle |

- **Candidates** are chosen by listening. A cloud session can't hear, so it offers james **two or three per moment in the playground**, each with a button, and they pick.
- **We ship no audio.** `sounds.json` points at files the player already has in Minecraft. Only tracks that are in 1.21.1, and it's worth noting who wrote each.
- **What the built-in system can do:** volume and pitch over time, start, stop, fade, and several sounds at once. It can pause a song and go on from the same note. It can't cross-fade layers of one song or start in the middle.
- **Every level carries a normal Minecraft biome** (ROOM_KIT §2f), and those bring music, a loop in the Nether ones, and cave noises in dark places. Our system replaces the music. Cave noises are off unless a level
  asks for them, above all in sealed branches, where they would come up in any dark corner. A biome's loop may stay if it suits the world.
- **The jukebox in the hub** (**Decided**, james, 2026-12-27): "as you play different layers you unlock the music tracks from those layers at the jukebox in the hub". So **every world has its list of tracks in one place in code,** with name and composer, and the music system and the jukebox both read it. **It only controls the music in the hub** (**Decided**, james), never in a run: it stops when a run starts. The rest is Claude's call:
  the menu's and the hub's songs are there from the start, visiting a world adds its tracks, a boss's track comes with beating it. The whole party hears the same song, and it takes the place of the hub's own music, so that there is never more than one. A locked track shows as a blank disc, without its world's name.
- **The Music slider rules it,** and at zero nothing is missed: no information is in the music alone.

### 3a. What is built, and Claude's picks

Everything above. **The songs are Claude's proposals until james has heard them** (Proposed): board **MUSIC** in the playground.

**The idea:** C418 is home, so the menu, the hub and the playground are his. Every world gets somebody else for its calm tracks, so that you hear you are away. Bosses are records.

| Where | Plays | To choose from |
|---|---|---|
| The hub | *Sweden*, *Mice on Venus*, *Wet Hands*, *Haggstrom* (C418) | |
| The Terraces | *Floating Dream*, *Comforting Memories*, *An Ordinary Day*, *komorebi* (Kumi Tanioka) | *Stand Tall*, *Left to Bloom*, *One More Day*, *Wending* (Lena Raine); *Minecraft*, *Subwoofer Lullaby*, *Living Mice* (C418) |
| Stationmaster | *Blocks* | *Mall*, *Chirp* |
| Hall Monitor | *Chirp* | *Mellohi*, *Strad* |
| Dockhand | *Stal* | *Strad*, *Relic* |
| Stargazer | *otherside* | *Far*, *Relic* |
| High Striker | *Mall* | *Cat*, *Pigstep* |
| Grandfather | *Mellohi* | *Stal* |
| Prompter | *Relic* | *Far* |
| Gardener | *Cat* | *Mellohi*, *Far* |
| Firework bosses | *Strad* | *Pigstep*, *Mall* |
| The Tutorial | *Pigstep*. *Creator* was "very wrong, thats not the vibe" for the first boss fight (james, playtest of 2026-12-28): it wanders, and an opening boss wants a beat you can fight to | *Precipice*, *Creator* |

**The Sandbox,** by Aaron Cherof:

| Where | Plays | To choose from |
|---|---|---|
| Exploring | *Crescent Dunes*, *Echo in the Wind*, *A Familiar Room*, *Bromeliad* (Aaron Cherof) | *Stand Tall*, *Left to Bloom*, *One More Day*, *Wending* (Lena Raine) |
| Egg Timer | *Far* | *Stal* |
| Skipper | *Mellohi* | *Mall* |
| Sphinx | *Stal* | *Blocks* |
| Brain Freeze | *Relic* | *Blocks* |
| Jack | *Creator (Music Box)* | *Cat* |
| Sweeper | *Strad* | *Chirp* |
| Stacker | *Pigstep* | *otherside* |
| Castle King | *Precipice* | *Creator* |

**Layer 3.** Cold Storage is Lena Raine's. The records run out here, so most bosses get a loud game song. The three songs C418 wrote for Minecraft's sea, *Axolotl*, *Dragon Fish* and *Shuniji*, are free again since The Cache left: keep them for a world with a sea.

| Where | Plays | To choose from |
|---|---|---|
| Cold Storage, exploring | *Infinite Amethyst*, *Stand Tall*, *One More Day*, *Wending* | *Aerie*, *Ancestry*, *Left to Bloom* |
| Skater | *Puzzlebox* | *Creator (Music Box)* |
| The mountain slide | *Mall* | *Strad* |
| Slippery Slope | *otherside* | *Chirp* |
| Gradient Descent | *Pigstep* | *otherside* |
| Thermostat | *Rubedo* | *Labyrinthine* |

**The Fine Print** has what is left of 1.21.1's quiet songs that no other world uses: Kumi Tanioka's *yakusoku*, which means a promise, and three that C418 wrote for the menu. **The Frontier** has C418's oldest pieces, mostly piano, for "a piano somewhere". Both were stand-ins from other worlds until 2026-12-28. A song in **bold** is newer than our Minecraft (§3d): without its file, the next one in the row plays.

| Where | Plays | To choose from |
|---|---|---|
| The Fine Print, exploring | *yakusoku*, *Floating Trees*, *Beginning 2*, *Mutation*, **Lilypad**, **Fireflies** | *A Familiar Room*, *Shuniji*, *Bromeliad*; *Left to Bloom*, *Wending*, *Aerie* |
| Paper Dragon | *Relic* | *Firebugs* |
| Tall Tale | *Creator (Music Box)* | *Stal* |
| Stapler | *Chirp* | *pokopoko* |
| Ghostwriter | *Labyrinthine* | *Strad* |
| The Frontier, exploring | *Clark*, *Danny*, *Dry Hands*, **Memories**, **Nightly** | *Crescent Dunes*, *Echo in the Wind*, *Bromeliad* |
| The Derby (Odds-On) | *Chirp* | *Far*, *Mall* |
| Few-Shot (Barker) | *Creator (Music Box)* | *Cat* |
| Player Piano | **O's Piano** | *Ballad of the Cats*, *Cat* |
| Stamp Mill | *Mellohi* | *Dead Voxel*, *Relic* |
| Mail Hook | *Stal* | *Blocks* |
| The Express | **Broken Clocks** | *Precipice*, **Below and Above**, *Strad* |

- **Three old songs are too quiet to use:** *Key*, *Oxygène* and *Boss* (the dragon's) are 16 to 20 dB under the others, and a file can only be turned down. So The Express doesn't get *Boss*.
- *Ballad of the Cats* can't reach a boss's loudness either: it is at full and still about 9 dB under the records. For james's ears.
- **A game with a clock and no boss,** such as The Derby's heats and Few-Shot's rounds, asks for its branch's song on every tick from the countdown to the bell: `Conductor.game(run, branch, crew)`. It leaves a second after the calls stop.

**A ride has a song like a boss fight,** from the first push until 6 seconds after it, the same for everybody on the way: `Conductor.riding`.

**The ending** has a song for each part. Home comes back wrong at first, played too slowly, and right at the end.

| Part | Plays | To choose from |
|---|---|---|
| The road, two versions at once | *Sweden*, too slow | *Ancestry* |
| The road falls away | *Labyrinthine* | *otherside* |
| In the machines | *Precipice* | *Stal* |
| The shore, and the way down after the win | *Sweden*, as in the hub | *Home* (§3d) |
| "Claude" at the table | *Cat*, too slow | *Mellohi* |
| MechaGrok | *Bounce* for whoever has it (§3d), else *Pigstep* | *Eld Unknown* |
| The tower | *Endless* | *Tears* (§3d), *otherside* |
| "Are you sure?" | The music breaks off | |

A boss whose branch has no song yet gets one of three spare ones, and a game test says which line is missing. The jukebox doesn't have the ending's songs.

- **Quiet:** in a run the first song comes after about 25 seconds, then two to four minutes of nothing between songs. In the hub three to six minutes. Whoever comes into an area while a song plays waits for the next one.
- **A small fight** holds the calm song's breath: it fades, pauses, and goes on from the same note. Under the fight are four of the note block's drums, in five steps from a heartbeat to a full beat.
- **A boss's rounds:** the song sinks for a moment and comes back half a tone higher and faster.
- **Loudness** is evened out in `sounds.json`: the files were measured, calm songs brought to about -28 dB on average and bosses to -19. Nobody has listened to it yet.
- **The jukebox** is in Claude's house, and on the MUSIC plot. A song plays once, then the hub is quiet. Friends who come in later hear it from the start.
- **In code** (package `sound`): `Tracks` is the one list, for the music and the jukebox. `Conductor` decides on the server what each player should hear, `Quiet` is the clock of the calm songs, and `client/GameMusic` makes it sound. A new world is one entry in `Tracks`; a new song also needs a line in `sounds.json` and one in `lang/en_us/music.json`. A game test finds what is missing.
- **A part of the way with a song of its own,** as in the ending, asks for it: `Conductor.cue(run, moment, focus)`. It comes before all other music until the next cue or the end of the run.
- **When james has picked,** the choice goes first in `Tracks` and the others are deleted.

### 3c. A boss's song and its film

**Asked for** by james, 2026-12-28: the boss music should go with the boss's film ([CAMERA.md](CAMERA.md) §4a). How is **Claude's call**, and nobody has listened to it yet.

Before, the song began at full strength the moment the fight did, so it played over the empty room for a second and a half and the boss's name came down in the middle of a bar. Now it follows the film's three parts:

| Part of the film | Music |
|---|---|
| The place, without the boss | None. Whatever played leaves within 0.6 s, and only the entrance sound is there |
| It gets up | **The song begins on the cut to the boss,** at half strength, under the picture |
| Its name | Full strength within a third of a second, together with the blow and the shake |

- **Skipped,** the song is at full strength at once, wherever the film was. So is it for whoever has boss intros off, is too far off or only watches: they never get a film, and the song starts with the fight as before.
- Only a boss's song does this. A ride's and the ending's keep their own time.
- **In code** it is the client's: the film tells `GameMusic.entrance` where it is, and the server sends what it always sent. A film that never says it ended can't keep a fight silent: after ten seconds the song plays anyway.
- **Trying it:** the board BOSS INTROS now plays the boss's song with its film, for eight seconds after the name.

### 3d. Songs newer than our Minecraft

**Proposed** (2026-12-28, [research](research/SOUND_MODS.md) §2): 1.21.1 has no file for the songs Minecraft got later, and we ship no audio. A song can be marked as such in `Tracks` (`extra`), with the song that stands in for it.

- **Whoever has a resource pack that brings the file hears it.** Everybody else hears the stand-in. Any backport pack works, because they all use Minecraft's own file names.
- A party can be mixed: each player hears what their own computer has.
- The jukebox only shows a newer record to somebody who has its file. The stand-in's record opens with it.
- **james** (2026-12-28): not bundled, linked so that the launcher downloads it. The fingerspit songs "would be very good for our layers and bosses", *Bounce* "is the best one", not all of them have to be used now, and where they go is Claude's call.
- **Where they are** (Proposed, nobody has listened):

| Song | By, from | Where | Otherwise |
|---|---|---|---|
| *Lilypad*, *Fireflies* | Amos Roddy, 1.21.6 | The Fine Print, exploring | *yakusoku*, *Floating Trees* |
| *O's Piano* | | The Player Piano | *Ballad of the Cats* |
| *Broken Clocks* | | The Express | *Precipice* |
| *Below and Above* | | To choose from, for The Express | *Strad* |
| *Tears* (record) | | To choose from, for the tower in the last fight | *otherside* |
| *Ebb*, *Shores* | fingerspit, 26.2 | Free: they were The Cache's | *Axolotl*, *Dragon Fish* |
| *Memories*, *Nightly* | | The Frontier, exploring, at sundown | *Clark*, *Danny* |
| *Home* | | To choose from, for the shore at the end of the road. *Sweden* stays first there: it is the hub's, and that is the point | *Sweden* |
| **Bounce** (record) | | **MechaGrok** | *Pigstep* |

- *Lava Chicken* is left out: it is a film's joke with singing.
- **Layer 4 and whatever comes after have none yet,** on purpose. When they get music, these are the first to look at again.
- **The playtest pack links one** (james, 2026-12-28): *Music : Backported*, 289 MB, the only one with all 13, pinned in `gradle.properties`. The game turns it on by itself, like the packs that move the body, and a dev client has it too. `-PplainSound` leaves it out.
- **Only its song files are taken** (`motion/client/PlayerPacks`). It also carries a newer Minecraft's whole `sounds.json`, which would add to every Minecraft sound ours are made of and name hundreds of files 1.21.1 lacks. The older songs it packs again are the same as 1.21.1's, measured.
- Without a pack Minecraft writes one line per missing file into the log when it loads. That is all.
- In code: `Track.orElse`, and `client/Extras`, which asks Minecraft whether the sound has a file.

### 3b. The victory piece

**Asked for** by james, 2026-12-28: a calm song of the Terraces came on by chance as they placed a wool, and "it didnt fit for a victory". The piece is **Claude's call**, and nobody has listened to it yet.

- **Five seconds on the note block's instruments,** in step with the show on the monument: a run-up while the wool flies, the first chord as it lands, the four bells of the hours in the same key, then two chords up and home. The second wool plays it half a tone higher.
- **No song runs into it.** While the party carries a wool no calm song begins. One that already plays makes way when the wool is placed, and the next comes two to four minutes later. The drums of a fight wait for the last chord.
- **In code:** `Conductor` tells everybody in the main area, `client/Victory` holds the notes. Try it with *Wool placed* on the MUSIC plot.

### 3e. The shooting gallery's rag

**Asked for** by james, 2026-12-30: Few-Shot needs "different more western shooting gallery music". The piece is **Claude's call**, and **nobody has heard it**: it was written as notes and has only been checked as code.

- **We ship no audio,** and Minecraft has no saloon song, so this one is ours: *No Refunds Rag*, played note by note on the note block's instruments, as the victory piece is. A piano with a second string a shade flat, a banjo, a left hand that strides (a low note, then the chord) and a brush on the off beat.
- **Sixteen bars in C at 100 beats a minute, twice through,** 38 seconds, the banjo leading the second time. It begins again on the tick after its last, with no gap.
- **Only Few-Shot has it.** It is the first choice for the Barker's moment in `Tracks`, so it plays from the count to the bell, in a run and on the playground's walk, and on the MUSIC plot's *Barker*.
- **It waits** until whatever played before has left, and stops with the game: when the server stops asking, on leaving the world, at the main menu, for a wool's victory piece, and at once with the music volume at nothing. Its loudness is the Music slider's.
- **In code:** `sound/client/Rag` holds the notes, `GameMusic` starts and stops it, `Conductor.walkGame` asks for it where there is no run.

## 4. One direction for all sounds

**The idea:** everything Claude made is wood, clay, bells and small wind-up things. Everything the renovation made is sheet metal, relays and hum. So you hear who built it, as you see it (STORY §3).

| Family | Made of | Rule |
|---|---|---|
| **UI** | Short, dry, soft clicks and one warm chime | Quiet, never twice in 0.1 s. The star's pulse makes no sound |
| **Loot** | Chime by tier: the same little motif, one note longer for each tier | You know a Rare with your eyes shut |
| **Weapons and spells** | One body for each class, and its own top note | The hit is louder than the shot. The fifth in a row must not tire |
| **Enemies** | A voice by what it is made of (`enemy/EnemyVoice`), a warning, a death. Under every death the same click: it switches off | **The telegraph has its own sound, the same for the same kind of attack.** It is the loudest thing in a fight |
| **Bosses** | Entrance, the name in its film (a heavy blow and low struck metal, `NameSound`), round won, freed | Freed is Claude's side: wood and bells |
| **World** | Water, wind, machines at their place | The quiet between tracks belongs to it |

**What is loudest,** in this order: telegraph, damage to you, a friend down, your hit, your shot, enemies, loot, UI, music. With many of one kind at once, only the nearest few play.

## 4a. The place itself

**Decided** (james, 2026-12-28): ambient sounds for waterfalls, streams and the like in the layers, "but keep sound focused in branches and when in combat in the main layer worlds same with dynamic music". The rest is Claude's call. Nobody has listened to it yet: board **WATER AND AIR**.

- **Water is found, not placed.** The client looks at the blocks round the player, a little each tick: falling water is a waterfall, a long narrow surface is a stream, a wide one has a shore. So a new level needs nothing, and it stays right when a tide rises
  or a pool freezes. At most three falls, two streams and one shore sound at once. A big fall is louder and deeper, and carries 40 blocks.
- **Air:** every world has one quiet loop and a few things that come now and then (`sound/Air`). The Terraces: light wind, birds. The Sandbox: dry gusts, a creaking toy. Cold Storage: the loudest wind, cracking ice, the ship. Under the sea (`DEEP`, only the parked deep today): drips, bubbles, a whale far away.
  The Fine Print: hardly any wind, pages that turn, a small bell. The Frontier: wind over the mesa, a sign that creaks, and one or two notes of a piano from somewhere. Its dust storm is the land's to build.
  The road: hollow. The hub: birds, or the hollow wind before Claude is saved. It goes by the level's biome, and is almost gone indoors. A sealed branch without sky has none.
- **Focus.** Exploring you hear all of it. In a branch half of the water and a quarter of the air is left. In a fight nearly nothing: it goes in half a second and takes about six to come back. The music does its part already: calm songs fade out in a branch, and pause in a small fight.
- **The Ambient/Environment slider rules it.** It has no subtitles, because they would never leave the screen.

## 5. For the live director

He is approved (AI_DIRECTOR). He doesn't speak aloud, so these moments need a sound, few and unmistakable:

| Moment | Sound |
|---|---|
| He has something to say | One short, soft note, a little different for each face |
| He plays a card | Paper: a note unfolds. The same for every card, so players look up |
| You accept, or let it pass | Two different ones |
| Dare won, lost | A small win, a rueful one. Lost must not sting |
| Delivery | Something falls from high up, then lands. You turn towards it |
| Rival | A bell, and a heavier step than its kind has |
| House rule on, off | The same sound forwards and turned round |
| The hand is taken over | The paper sound, wrong. It stays wrong on layer 4 |
| Tearing off a work order | Paper torn. It should feel very good |

Thread 4 calls them by name (§6). Its cards work before the sounds are right.

## 6. In code

- **Sounds have names of ours.** Today about 270 places call a Minecraft sound directly, so nobody can tune them together. Instead: `killclaude:weapon.blade.swing`, `enemy.scraper.telegraph`, `ui.tab`,
  `director.card`. `sounds.json` says which Minecraft sounds each is made of, how loud and how high.
- **So this thread changes how things sound without touching anyone's code.** The helper is `sound/KcSounds`: one line there, an entry in `sounds.json` that points at a Minecraft sound that is roughly right, and a subtitle
  `killclaude.subtitle.<name>`. Done; the sound thread makes it good. So far the jukebox, the enemies' voices, the warnings and a boss's entrance and rescue are in it. The full list of names is S2.
- Old calls are moved over one package at a time, agreed with the thread that owns it.
- **Where they stand:** `src/main/sounds/sounds.json`, and a gun's own in `src/main/sounds/guns/<gun>.json`. The build joins all files there into the one Minecraft reads.
- Every name has a subtitle in `src/main/lang/en_us/`. Players who can't hear get the telegraphs too.
- **Warnings by kind** for new attacks: `KcSounds.WARN_SLAM` (it comes down), `WARN_LINE`, `WARN_THROW`, `WARN_BLAST`. Three layer 3 bosses use them. The others still call the Minecraft sound directly, often the same one.
- Our own recordings: none for now. If a sound can't be built from Minecraft's, say so and ask james.

## 7. Jobs

| # | Job | Needs | Done when |
|---|---|---|---|
| S2 | Names, `KcSounds`, subtitles | The clean-up, part 2 | Another thread has used it without asking |
| S3 | The picks: built, §3a | james's ears | james has picked the tracks |
| S4 | Passes: telegraphs and enemies first, then weapons and spells, loot and chests, UI | S2; each when that thread's lot is in | james has heard each lot in the playground |
| S5 | The director's moments | S2, harness D3 | §5, each told apart |
| S6 | Every world's tracks and air: built, §3a and §4a | james's ears | james has picked, and says the places are neither loud nor empty |

**Playground:** a sound board with a button for every name by family, one for every piece of music, "a fight's worth at once", and before and after for each pass.

**What a cloud session can't do is hear.** So it checks that every name plays, isn't missing and isn't played too often, and says plainly that james's ears are the test.
