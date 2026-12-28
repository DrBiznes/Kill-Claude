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
| Playground | *Aria Math*, then a minute or two of quiet. Claude's pick |
| The hub | A track now and then, long quiet between |
| Main area, exploring | **As in Minecraft: one calm track, then minutes of nothing but the place itself.** Each world has three to five tracks of its own |
| Going into a branch | Whatever plays fades out. Quiet at first, so that the branch has a sound of its own |
| Waves | No song for a small fight. A pulse made of built-in sounds that thickens with the Pacer's intensity, and stops on the last kill |
| **Boss, finale** | A track, always. It starts with the entrance, and each round changes something you hear. It ends on the last hit, not on a fade |
| After a win | A short quiet, then the calm track comes back |
| Taken-over layer | The tracks you know, wrong: slower, or cut off. (Both can be done with pitch and by stopping it) |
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

Everything above except the taken-over layer. **The songs are Claude's proposals until james has heard them** (Proposed): board **MUSIC** in the playground.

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
| Gardener | *Cat* | *Mellohi*, *Far* |
| Firework bosses | *Strad* | *Pigstep*, *Mall* |
| The Tutorial | *Creator* | *Precipice*, *Pigstep* |

**The Sandbox,** a first list to pick from (S6). Its bosses don't exist yet, so these go by branch, and the jukebox shows none of them until runs go there: `open` in `Tracks`.

| Where | Plays | To choose from |
|---|---|---|
| Exploring | *Crescent Dunes*, *Echo in the Wind*, *A Familiar Room*, *Bromeliad* (Aaron Cherof) | The four by Lena Raine above, if The Terraces doesn't take them |
| The Hourglass | *Far* | *Stal* |
| The Toy Boat | *Mellohi* | *Mall* |
| High Noon | *Relic* | *Blocks* |
| The Toy Chest | *Creator (Music Box)* | *Cat* |
| Garbage Collection | *Strad* | *Chirp* |
| Pull Request | *Pigstep* | *otherside* |
| Finale | *Precipice* | *Creator* |

- **Quiet:** in a run the first song comes after about 25 seconds, then two to four minutes of nothing between songs. In the hub three to six minutes. Whoever comes into an area while a song plays waits for the next one.
- **A small fight** holds the calm song's breath: it fades, pauses, and goes on from the same note. Under the fight are four of the note block's drums, in five steps from a heartbeat to a full beat.
- **A boss's rounds:** the song sinks for a moment and comes back half a tone higher and faster.
- **Loudness** is evened out in `sounds.json`: the files were measured, calm songs brought to about -28 dB on average and bosses to -19. Nobody has listened to it yet.
- **The jukebox** is in Claude's house, and on the MUSIC plot. A song plays once, then the hub is quiet. Friends who come in later hear it from the start.
- **In code** (package `sound`): `Tracks` is the one list, for the music and the jukebox. `Conductor` decides on the server what each player should hear, `Quiet` is the clock of the calm songs, and `client/GameMusic` makes it sound. A new world is one entry in `Tracks`; a new song also needs a line in `sounds.json` and one in `lang/en_us/music.json`. A game test finds what is missing.
- **When james has picked,** the choice goes first in `Tracks` and the others are deleted.

## 4. One direction for all sounds

**The idea:** everything Claude made is wood, clay, bells and small wind-up things. Everything the renovation made is sheet metal, relays and hum. So you hear who built it, as you see it (STORY §3).

| Family | Made of | Rule |
|---|---|---|
| **UI** | Short, dry, soft clicks and one warm chime | Quiet, never twice in 0.1 s. The star's pulse makes no sound |
| **Loot** | Chime by tier: the same little motif, one note longer for each tier | You know a Rare with your eyes shut |
| **Weapons and spells** | One body for each class, and its own top note | The hit is louder than the shot. The fifth in a row must not tire |
| **Enemies** | A voice for each, a warning, a death | **The telegraph has its own sound, the same for the same kind of attack.** It is the loudest thing in a fight |
| **Bosses** | Entrance, round won, freed | Freed is Claude's side: wood and bells |
| **World** | Water, wind, machines at their place | The quiet between tracks belongs to it |

**What is loudest,** in this order: telegraph, damage to you, a friend down, your hit, your shot, enemies, loot, UI, music. With many of one kind at once, only the nearest few play.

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
  `killclaude.subtitle.<name>`. Done; the sound thread makes it good. So far only the jukebox's two are in it. The full list of names is S2.
- Old calls are moved over one package at a time, agreed with the thread that owns it.
- Every name has a subtitle in `src/main/lang/en_us/`. Players who can't hear get the telegraphs too.
- Our own recordings: none for now. If a sound can't be built from Minecraft's, say so and ask james.

## 7. Jobs

| # | Job | Needs | Done when |
|---|---|---|---|
| S2 | Names, `KcSounds`, subtitles | The clean-up, part 2 | Another thread has used it without asking |
| S3 | The picks: built, §3a | james's ears | james has picked the tracks |
| S4 | Passes: telegraphs and enemies first, then weapons and spells, loot and chests, UI | S2; each when that thread's lot is in | james has heard each lot in the playground |
| S5 | The director's moments | S2, harness D3 | §5, each told apart |
| S6 | The Sandbox's tracks: a first list is in, §3a. Its places' sounds | The layer stands together | james has picked, and every branch id in `Tracks` is the real one |

**Playground:** a sound board with a button for every name by family, one for every piece of music, "a fight's worth at once", and before and after for each pass.

**What a cloud session can't do is hear.** So it checks that every name plays, isn't missing and isn't played too often, and says plainly that james's ears are the test.
