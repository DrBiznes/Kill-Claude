# Ambient sound mods and newer Minecraft music

Asked by james, 2026-12-28: could a mod such as Euphonium or AmbientSounds be a dependency for the places' own sound, and could a mod or
resource pack that backports Minecraft's newer music give us more songs without packing 200 MB into our mod? Checked the same day on
Modrinth (project pages, version lists, the files themselves). Nothing was listened to: a cloud session can't hear.

**Proposed**, until james says otherwise: no new required mod. Newer songs are optional, from a resource pack the player has (built, [SOUND.md](../SOUND.md) §3d). AmbientSounds stays a thing to try by ear before anything is built on it.

## 1. Ambient sound mods

| Mod | NeoForge 1.21.1 | Licence | Size | Needs | Verdict |
|---|---|---|---|---|---|
| **AmbientSounds** (CreativeMD) | Yes, its own build. 6.4.1, 2026-12-19, still kept up | LGPL-3.0-only | 85 MB | CreativeCore | The only real candidate. Not adopted yet, see below |
| **Euphonium** (a fork of Charmonium) | Only through Sinytra Connector and Forgified Fabric API. 1.0.3, 2024-08-24, not touched since | LGPL-3.0-or-later | 44 MB | Connector, Fabric API | **Rejected.** Running a Fabric mod through a compatibility layer beside Sable and Iron's Arms is a risk for wind and birds |
| Dynamic Surroundings | Fabric first; the NeoForge ports are small unofficial ones | MIT | | | Rejected: it also changes footsteps, weather and adds effects, far more than we want |
| Presence Footsteps (NeoForge port) | Yes, unofficial | MIT | | | Footsteps only. Not what was asked; could be linked in the pack like Sound Physics if james likes it |

**AmbientSounds, what speaks for it:** real recordings, by biome, by how enclosed you are, by height and time. Client only, so a server never needs it. Its rules are data: resource files under `assets/ambientsounds/<engine>/` (dimensions, regions, sounds), which a mod like ours can add to without calling its code. A dimension entry can match our worlds by name (`dimension-names`) and has `mute`, and its options have a list of silent dimensions.

**What speaks against making it a dependency now:**

- **It doesn't know our rule of focus** ([SOUND.md](../SOUND.md) §4a, decided by james): in a branch the place steps back, in a fight it is nearly gone. AmbientSounds plays by biome whatever happens. Ducking it would mean calling its code from ours, which is the coupling we avoided with Sound Physics.
- **Our places aren't biomes.** A level carries a Minecraft biome only as a label (birch forest for The Fine Print, badlands for The Frontier). AmbientSounds would play a real birch forest in a pop-up book. To be right it needs regions written for each of our worlds, which is the same work as our own `Air` list, in somebody else's format.
- **Two things would sound at once**: its beds and our water and air. One of them has to go in our dimensions.
- 85 MB and a second mod on every player's side, for sound nobody has compared yet.

**So, in order:**

1. Now: nothing depends on it. Our own air and water stay, and the two new worlds have got theirs (SOUND §4a).
2. A listening test for james, no code needed: put AmbientSounds and CreativeCore in a dev client and walk The Terraces and Cold Storage. If its beds are clearly better than ours, the next step is 3.
3. If yes: an optional companion like Sound Physics, never required. Its data can mute it in our dimensions, but not only during fights, so the choice is between (a) muting it in our dimensions entirely, which keeps focus and gains nothing in a run, or (b) letting it play and turning our own air off when it is installed, and accepting that it doesn't step back in a fight. That is james's call after hearing it.

A third way, **using its recordings as a sound bank** (our `sounds.json` pointing at its files, with ours as a fallback for whoever doesn't have it), works technically the same way as §2 below. It would keep the rule of focus. It ties our sound to file names inside another mod, so it is only worth it if step 2 says its recordings are much better.

## 2. Newer music

**What 1.21.1 is missing is small.** The big backport packs are 185 to 290 MB because they pack every song again, back to 2011. Minecraft 1.21.1 already has all of those up to Tricky Trials. Compared file by file, only 13 songs are newer:

| From | Songs |
|---|---|
| 1.21.6, Amos Roddy | *Lilypad*, *Fireflies*, *O's Piano*, *Broken Clocks*, *Below and Above* (14 MB together) |
| Later drops, fingerspit | *Ebb*, *Home*, *Memories*, *Nightly*, *Shores* |
| Records | *Tears*, *Lava Chicken*, *Bounce* |

| Pack (Modrinth, resource packs) | Has | Size | Licence on its page |
|---|---|---|---|
| **1.21.6 Music Backport** (`chase-the-skies-music-backport`) | The five by Amos Roddy | 14 MB | MIT |
| **Music Backport** (`music-backport`), file `cc.1.20.2+` | Those five, the five by fingerspit, and Tricky Trials again | 185 MB | MIT |
| **Music Backport**, file `cts.1.21` | The five by Amos Roddy | 14 MB | MIT |
| **Music : Backported** (`music-backported`) | All 13, and everything older again | 289 MB | All rights reserved |
| v1.21 v1.21.6 Backport Music (`transplant-music`) | The five by Amos Roddy | 14 MB | MIT |

There is no mod that does this for NeoForge 1.21.1, only resource packs. The disc backport mods are for Forge 1.20 or single joke discs.

- **All of them use Minecraft's own file names** (`minecraft:sounds/music/game/lilypad.ogg` and so on), so our mod doesn't care which one a player has.
- **The licence on those pages covers the pack's own files, not the music.** The recordings belong to Mojang and the composers. A pack's author can't hand them on under MIT. That is the packs' matter as long as we only point at them.
- **We don't pack them into our mod** and don't commit them: our repository is public, and our own rule is that we ship no audio but Grok's voice ([LICENSING.md](../LICENSING.md)). This also answers the fallback james named. It would be about 30 MB, not 200, and it would still be Mojang's recordings in our jar.

**What is built** (SOUND §3d): a song can be marked as newer than our Minecraft, with the song that stands in for it. Whoever has a pack with its file hears it, everybody else hears the stand-in, and the game is whole without. Twelve of the 13 are in, measured for loudness from the pack. Nothing of theirs is in the repository.

**Decided** (james, 2026-12-28): not bundled, and a linked pack is good. He wants the fingerspit songs and above all *Bounce*, which only *Music : Backported* has. So that one is linked, 289 MB, and the game takes only its song files, because its `sounds.json` is a whole newer Minecraft's (1,945 sounds, 328 of them naming files 1.21.1 doesn't have). All 13 were measured from it; the 79 older songs it repeats are as loud and as long as 1.21.1's own. Where the songs play is in SOUND §3d.
