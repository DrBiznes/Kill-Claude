# Working in one chat

For any agent, Claude included, that starts with this repository and nothing else: no project around the chat, no other threads, no memory of earlier chats. Most work is done this way now.

## 1. What is different

- **You remember nothing, and the next chat won't remember you.** What counts is in the repo. Something james tells you that should last goes into the doc that owns the subject ([docs/README.md](../README.md)), in the same pull request. Don't keep it in a note of your own.
- **You are every role.** Older pages speak of threads, a coordinator, a trunk keeper, an integrator and "the big round" ([BIG_ROUND.md](BIG_ROUND.md), [BRIEFS.md](BRIEFS.md), parts of [ROADMAP.md](../ROADMAP.md) and [ORCHESTRATION.md](ORCHESTRATION.md)). Those were chats in one Claude project. Alone, you build, check and open the pull request yourself. Where a page says "hand it to the trunk keeper", open a pull request into `main`. Where it says "tell thread 19", write it in the doc that thread owned.
- **A thread's name in a table is a past chat.** You can't reach it. Its work is in `main` or in an open pull request.
- **Helpers by model** (james, 2026-12-29): terrain, buildings and scenery go to Sonnet 5.6 helpers; branch puzzles, Sable physics and complex details to an Opus helper; direction stays on Opus 5.6 ([ORCHESTRATION.md](ORCHESTRATION.md) §1, "Which model").
- **Nobody answers but james.** Ask only what ROADMAP §4 says needs them. For the rest, pick what is easiest to undo and say so.

## 2. Before you start

1. [AGENTS.md](../../AGENTS.md): its table names the pages for your task. Read those, not everything.
2. [ROADMAP.md](../ROADMAP.md) §1 for where the game stands, §4 and §5 for what waits for james.
3. `gh pr list`: what is open. Don't build it a second time. A pull request that covers your task is where you go on.
4. Changing something james has played? What they said of it is in [PLAYTESTS.md](../PLAYTESTS.md).

A small fix james asked for needs no brief: read the code, fix it, test it (§4), open the pull request.

## 3. Where to work

- **The trunk is `main`** (james, 2026-12-29). Branch from it, and pull requests go into it. No other long-lived branch exists.
- **On james's PC** the folder `C:\hackerman\Kill-Claude` is where they play: don't switch its branch, pull, build or stop a program there unless asked. Make a worktree:

  ```bash
  git fetch origin
  git worktree add .claude/worktrees/<name> -b <agent>/<what> origin/main
  ```

- **Anywhere else,** a clone of your own. Without a screen: [CLOUD.md](CLOUD.md).
- **Branch names:** `<agent>/<what>`, for example `claude/hub-sitters`, `gemini/cold_storage-lake`, `codex/shop-prices`. Push to your own branch only. Never force-push over anybody's work.
- **Gradle on james's PC** can fail at once with `Unable to establish loopback connection`. The cure is at the end of [CLAUDE.md](../../CLAUDE.md), and works for any agent.
- **Blockbench** is one program for everyone. Use it only when james gave this chat a model to make ([ENEMIES.md](../ENEMIES.md) §8). Otherwise build on a stand-in and write the brief.
- **Not Claude?** [OTHER_AGENTS.md](OTHER_AGENTS.md) §2 says which code is yours to change, and §4 how to ask for the rest.

## 4. Checking

[ORCHESTRATION.md](ORCHESTRATION.md) §5a says what to run after which change. Test what you changed, not everything. Look at the pictures a robot took yourself: a check that passed is not a look that is right. Anything james should try gets a playground button ([PLAYGROUND.md](PLAYGROUND.md)).

## 5. Handing over

- **One slice, one pull request into `main`.** It says what a player will notice, which button to press, what you ran and its result, what no person has tried, and your questions.
- **james says what is merged.** Merge only when they tell you to, with "Create a merge commit". Never squash or rebase: branches that hold the same commits would clash afterwards.
- **A player notices it?** One line in [CHANGELOG.md](../CHANGELOG.md) under the version it ships in (AGENTS.md, "Versions").
- **The plan changed?** Rewrite the passage in the doc that owns it. Status goes in ROADMAP only.
- **Your last message to james:** the button to press, what was checked and by whom ("a robot crossed it, no person has"), what wasn't, and the pull request.
- **After the merge,** delete your branch, here and on GitHub, and remove your worktree. Leave other people's alone.
