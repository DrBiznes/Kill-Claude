# The playtest pack

`playtestPack` builds the mod and makes one file, a [Modrinth modpack](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack),
that gives a friend the same game you have:

```powershell
.\gradlew.bat playtestPack
```

In VS Code it is **pack** in the Gradle sidebar, under Tasks, **game**, beside **play** and **playground**.

The file is `build/playtest/killclaude-playtest-<version>-<commit>.mrpack`. Each run replaces the last one. A name ending in `-edited`
means the build had changes that were not committed.

## Playing together

1. Send the friend the file. They need Minecraft: Java Edition on their own account, and a launcher that takes `.mrpack` files, such as the
   Modrinth App or Prism Launcher.
2. They import it. The launcher installs the right Minecraft and NeoForge and downloads the mods.
3. You both start the same build. Safest is to install the same pack yourself. The mod's version number doesn't change with every build, so
   the game can't warn you when two builds differ: compare the commit in the pack's name.
4. Invite as always: Multiplayer, send the address, they press Join a friend ([LOBBY.md](../LOBBY.md)).

For a newer build, send a new pack.

## What is in it

| | Where it comes from |
|---|---|
| Kill Claude | Built when you run the command, and inside the file |
| The mods the game needs | The versions Gradle gives the dev client |
| Touch'n Motion | `libs/touch-n-motion`, inside the file with its license and source, because it isn't on Modrinth yet |
| Four resource packs | Fresh Animations and its Player Extension, Just Expressions for the eyes ([MOTION.md](../MOTION.md) §4a), and Music : Backported (289 MB) for the newer Minecraft songs ([SOUND.md](../SOUND.md) §3d), as links. The game turns them on by itself |
| Your extra mods | Whatever is in `run/mods` when you run the command |
| Settings | Only a render distance of 18, because the layer 1 peak fades out below that. The game sets its other starting options itself ([HUD_AND_UI.md](../HUD_AND_UI.md) §6d) |

Only our own jar and what lies in `libs` are inside the file. Everything else is links to Modrinth, because several of them don't allow passing their jars on. The task
finds each link by the hash of the jar you play with, so it is the same file down to the last byte. Any other jar that isn't on Modrinth stops the task and is named.

- **`run/mods` isn't in git,** so a pack made in another checkout, a worktree or a cloud session has no extra mods unless you put them there.
- **The pack is for players.** Don't make a dedicated server from it: e4all would put that server on the internet ([LOBBY.md](../LOBBY.md)).

The code is `gradle/playtest-pack.gradle`.
