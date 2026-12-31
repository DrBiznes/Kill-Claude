# What is open and what is not

Kill Claude's **code is open source**. Its **art, models, levels, sound, music, writing and name are not**: you can look at them here, but they
stay ours.

## Open: the code

Everything in this repository that is not listed under "Reserved" or "Other people's work" is code, under the GNU General Public License,
version 3 ([LICENSE](LICENSE)), with the permission in [LICENSE-EXCEPTION.md](LICENSE-EXCEPTION.md).

## Reserved: Copyright (C) 2026 DrBiznes, all rights reserved

| What | Where |
|---|---|
| Art, models, animations, textures, sounds, music and voices | `art/` (with the scripts that draw them), `src/main/resources/assets/`, `src/main/resources/resourcepacks/` |
| Levels, rooms and worlds | `src/main/java/com/killclaude/rooms/content/`, `src/main/resources/data/`, `src/generated/resources/` |
| The game's text and story | `src/main/lang/`, any `lang/` folder |
| Design documents and pictures | `docs/`, and every picture elsewhere in the repository |
| The name | "Kill Claude", its logos and its characters |

Not every version of the repository has all of these folders. A branch or an older commit without this file gives no license at all.

**You may** read these files, build the game from this repository to play it or to work on a change for it, and show the game in videos,
streams, screenshots and reviews.

**You may not**, without written permission, copy them into something else, share them or a build that contains them, sell them, or publish a
game or mod under this name. A version of your own needs its own assets, levels, text and name.

## Other people's work

These keep their own licenses, and nothing above changes them:

| What | Where | License |
|---|---|---|
| Gradle wrapper | `gradlew`, `gradlew.bat`, `gradle/wrapper/` | Apache-2.0 |
| Rope drawing, adapted from the Simulated Project | `src/main/java/com/killclaude/rooms/lift/client/RopeMesh.java` | MIT, notice in `src/main/resources/META-INF/licenses/simulated-project.txt` |
| The fonts Silkscreen Bold and Tiny5 | `src/main/resources/assets/killclaude/font/*.ttf` | SIL Open Font License 1.1, each with its notice in `src/main/resources/META-INF/licenses/<font>-ofl.txt` |
| The font New Century Schoolbook, as pixels (Adobe and DEC, from X.Org) | `art/fonts/ncenR10.pcf.gz`, `src/main/resources/assets/killclaude/textures/font/voice.png` | The X.Org permissive notice, in `src/main/resources/META-INF/licenses/new-century-schoolbook.txt` |
| Touch'n Motion by STRadaT, a separate mod | `libs/touch-n-motion/` | GPL-3.0, with its source beside it |

The mods Kill Claude needs are not in this repository. Each has its own license.

## Not official

Kill Claude is a fan-made parody. It is not made, approved or sponsored by Anthropic, xAI, Mojang, Microsoft or any other company whose name or
product it mentions. Those names belong to their owners. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
