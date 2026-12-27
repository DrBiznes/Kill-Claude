# Sound and music: a brief for one thread

Part of the big round ([dev/BIG_ROUND.md](dev/BIG_ROUND.md)). One thread owns how the whole game sounds. Nothing below is built except the menu's music (HUD_AND_UI §6).

## 1. What james decided (2026-12-27)

- **The music is Minecraft's own,** picked track by track, as for the main menu.
- **It doesn't play all the time.** "it should be more like minecrafts default music system but also boss fights and waves and more reactive with what you can do with the built in sounds".
- **Sound effect passes** on items, weapons and the rest: one sound direction, together with the new UI and the enemies.
- **Sound Physics Remastered** is installed beside our mod. No special code and no mixins.

The rest is Claude's call.

## 2. First: Sound Physics Remastered

Before anything else, so that everything after it is chosen and mixed with it on.

- It adds echo, and muffles what is behind a wall. By a search on 2026-12-27 there are builds for NeoForge 1.21.1 (1.5.1 the newest seen) and Modrinth lists it as **GPL-3.0-only. Read the licence and
  the mod's page before deciding how it reaches players.** Until then: its own file beside ours, from its own page, never packed into our jar and no code copied.
- In development it is loaded for the client only, as e4mc is, with its version in `gradle.properties`. Our mod must also run without it.
- **Listen for three things:** a telegraph or a shot must stay clear round a pillar; the Host Tower and sealed branches must not drown in echo; no lost frames in a big fight. Its own config file can
  change that. If ours needs different values, say so to james, because that is a file on the player's side.

## 3. Music

| Moment | What plays |
|---|---|
| Menu, lobby, loading | As built: *Ward* before the first win, *Wait* after it, then *Taswell* |
| Playground | As built: *Aria Math*, then a minute or two of quiet. Claude's pick |
| The hub | A track now and then, long quiet between |
| Main area, exploring | **As in Minecraft: one calm track, then minutes of nothing but the place itself.** Each world has three to five tracks of its own |
| Going into a branch | Whatever plays fades out. Quiet at first, so that the branch has a sound of its own |
| Waves | No song for a small fight. A pulse made of built-in sounds that thickens with the Pacer's intensity, and stops on the last kill |
| **Boss, finale** | A track, always. It starts with the entrance, and each round changes something you hear. It ends on the last hit, not on a fade |
| After a win | A short quiet, then the calm track comes back |
| Taken-over layer | The tracks you know, wrong: slower, or cut off. (Both can be done with pitch and by stopping it) |
| Down, or everyone down | It thins out. No jingle |

- **Candidates** are chosen by listening. A cloud session can't hear, so it offers james **two or three per moment in the playground**, each with a button, and they pick.
- **We ship no audio.** `sounds.json` points at files the player already has in Minecraft. Only tracks that are in 1.21.1, and it's worth noting who wrote each.
- **What the built-in system can do:** volume and pitch over time, start, stop, fade, and several sounds at once. It can't cross-fade layers of one song or start in the middle. Check that before planning on more.
- **Every level carries a normal Minecraft biome** (ROOM_KIT §2f), and those bring music, a loop in the Nether ones, and cave noises in dark places. Our system replaces the music. Cave noises are off unless a level
  asks for them, above all in sealed branches, where they would come up in any dark corner. A biome's loop may stay if it suits the world.
- **The jukebox in the hub** (**Decided**, james, 2026-12-27): "as you play different layers you unlock the music tracks from those layers at the jukebox in the hub". So **every world has its list of tracks in one place in code,** with name and composer, and the music system and the jukebox both read it. **It only controls the music in the hub** (**Decided**, james), never in a run: it stops when a run starts. The rest is Claude's call:
  the menu's and the hub's songs are there from the start, visiting a world adds its tracks, a boss's track comes with beating it. The whole party hears the same song, and it takes the place of the hub's own music, so that there is never more than one. A locked track shows as a blank disc, without its world's name.
- **The Music slider rules it,** and at zero nothing is missed: no information is in the music alone.
- In code: one place decides what should play (`client/sound`), from the world, the fight and the round. `MenuMusic` and its mixins become part of it. The server only says what is going on.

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
- **So this thread changes how things sound without touching anyone's code.** The first job after §2 is the list of names and a small helper, `KcSounds`. New work by any thread uses it from then on: name the sound,
  point it at a Minecraft sound that is roughly right, done. The sound thread makes it good.
- Old calls are moved over one package at a time, agreed with the thread that owns it.
- Every name has a subtitle in `src/main/lang/en_us/`. Players who can't hear get the telegraphs too.
- Our own recordings: none for now. If a sound can't be built from Minecraft's, say so and ask james.

## 7. Jobs

| # | Job | Needs | Done when |
|---|---|---|---|
| S1 | Sound Physics Remastered: licence, version, how it ships | Nothing | It loads in the dev client, a run by the robot is clean with it and without it |
| S2 | Names, `KcSounds`, subtitles | The clean-up, part 2 | Another thread has used it without asking |
| S3 | Music system, tracks for layer 1, its bosses and finale | S1, and the run's events (clean-up, part 4) | james has picked the tracks |
| S4 | Passes: telegraphs and enemies first, then weapons and spells, loot and chests, UI | S2; each when that thread's lot is in | james has heard each lot in the playground |
| S5 | The director's moments | S2, harness D3 | §5, each told apart |
| S7 | The jukebox: a model two blocks tall, built by a script, in Claude's house, with a small screen of tracks. Its spot is `HubClaudeHouse.JUKEBOX`: one wide, two high, front to the south | S3's lists, and the player's profile (dev/BRIEFS §21). Until then with the menu's songs | A track is unlocked by visiting a world, everyone hears the same one, it stops the hub's music, and a run starts with its own music |
| S6 | The Sandbox's tracks and places | The layer stands together | |

**Playground:** a sound board with a button for every name by family, one for every piece of music, "a fight's worth at once", and before and after for each pass.

**What a cloud session can't do is hear.** So it checks that every name plays, isn't missing and isn't played too often, and says plainly that james's ears are the test.
