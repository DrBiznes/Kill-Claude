# Minecraft Cursor (it shows our mouse cursor)

**Adopted 2026-12-28** as a required client dependency. james's pick, for [../HUD_AND_UI.md](../HUD_AND_UI.md) §6b.

- <https://modrinth.com/mod/minecraft-cursor>, by fishstiz. We use 3.11.3 for NeoForge 1.21.1.
- **"Cursors Extended" is the same mod under its new name.** That one starts at Minecraft 1.21.9. For 1.21.1 the same Modrinth page has the older line, with the old name, the mod id
  `minecraft_cursor` and textures under `minecraft-cursor`. A port to a newer Minecraft has to move our pack to the new names; the author has a converter.
- **License: MIT.** We don't bundle it: players install it, like our other dependencies.

## How we use it

- Only through a resource pack: twelve pictures, one `.mcmeta` for the spark that turns, and `atlases/cursors.json` with the pixel that points.
- Modrinth gives its Fabric and NeoForge files the same version number, so `gradle.properties` pins the file's id.
- It keeps its settings in `config/minecraft-cursor.json` and takes ours over whenever the pack's numbers change.
