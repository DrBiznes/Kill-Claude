# The playtest button

`scripts/playtest.cmd` does a whole playtest from one double-click on Windows. The file works from anywhere, such as the desktop. It

1. asks which version to play: the one in the checkout now, or the newest on the shared branch,
2. builds the `.mrpack` ([PLAYTEST_PACK.md](PLAYTEST_PACK.md)) and copies it to the Downloads folder,
3. starts the game from the main checkout, with the saves and unlocks that are there.

The window stays open while the game runs. Closing it closes the game.

| Command | |
|---|---|
| `playtest.cmd` | Asks |
| `playtest.cmd current` | The version in the checkout, without asking |
| `playtest.cmd newest` | Gets the newest version first, without asking |
| `playtest.cmd check` | Says what it finds (versions, an open game, Sodium, Downloads) and starts, builds and switches nothing |

A button in Claude Code should call one of the last three, so the steps stay in one place.

## What it won't do

- **Delete saves.** Before it changes the version it copies `run/saves` and the players folder to `run/save-backups/<time>-before-<commit>/`.
  Old copies stay until somebody deletes them.
- **Run beside an open game.** It stops if a client or a robot from this checkout or its worktrees is open, and never closes one.
- **Throw work away.** It doesn't change the version if the checkout has uncommitted changes, or commits that are on no branch.
- **Change `run/mods`.** It says so if Sodium is missing, because then the pack has no Sodium either.

If the pack can't be built, the game starts anyway and the window says so at the end.

The shared branch is named at the top of the script (`$branch`). Change it there when finished work goes somewhere else. The checkout is the one the file
lies in, or else `C:\hackerman\Kill-Claude`; `KC_REPO` names another.
