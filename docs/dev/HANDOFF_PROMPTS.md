# Prompts for Antigravity

For james to paste. The rules live in the pages, not in the prompts, so that they can't disagree.

| Prompt | State |
|---|---|
| **A. The Rink,** a trial | Done: PR 107. Two good rooms, inside its own folder. james hasn't played them yet |
| **B. Cold Storage, C. The Cache** | Ready. Start both at the same time, each in a conversation of its own |

The pages are still drafts where [NEW_WORLD](../layers/NEW_WORLD.md) §3 says so: james hasn't played The Sandbox whole. That is why both prompts stop after the first look at the land.

**Before the first one**

- The pages have to be in the branch the prompt names. Today that is `claude/project-thread-d92x34` (PR 16). Once PR 16 is in `main`, write `main` instead, in all three.
- Antigravity needs access to the repository, and its machine has to reach the hosts in [CLOUD.md](CLOUD.md).
- Give it a folder of its own, never `C:\hackerman\Kill-Claude`. For two worlds at once: a new worktree for each conversation, or the cloud, where each conversation has its own machine.
- Its helpers use up the same allowance as the main chat. Say "use at most two helpers" if it runs low.

## A. The Rink

```
You are building one part of Kill Claude, a co-op roguelite mod for Minecraft 1.21.1 (NeoForge, Java 21).
Repository: https://github.com/DrBiznes/Kill-Claude
Start from the branch claude/project-thread-d92x34. Open pull requests into it.

1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md, then docs/layers/BRANCH_JOBS.md.
3. Your job is J1, The Rink. Read the pages its row names, and docs/layers/NEW_WORLD.md.
4. Run ./gradlew build and ./gradlew runGameTestServer before you change anything. If they fail, tell me why.
5. Before you write code, answer in ten lines: what the one idea is, which files you will create,
   which existing class you will copy the way from, and what is unclear to you.
6. Then build its first two rooms, put buttons for them in the playground, run the checks,
   and open a draft pull request with pictures. Stop there and wait for me.

Work on a branch called gemini/rink-rooms. Don't merge anything.
```

For another job, change the number and name in step 3 and the branch name.

## B. Cold Storage

```
You are the lead agent for Cold Storage, a world in Kill Claude, a co-op roguelite mod for Minecraft 1.21.1
(NeoForge, Java 21). Repository: https://github.com/DrBiznes/Kill-Claude
Start from the branch claude/project-thread-d92x34. Open pull requests into it.
Another chat builds The Cache at the same time. Never touch its files or branches.

FIRST, YOU ALONE
1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md (§8 is about leading helpers), docs/layers/NEW_WORLD.md,
   and your brief: docs/layers/cold_storage/README.md.
3. Look at the world that came before yours, The Sandbox: docs/layers/sandbox/ and rooms/content/sandbox.
   Yours is built the same way, on the game's own level and run code. Don't write a second copy of it.
4. Run ./gradlew build and ./gradlew runGameTestServer. If they fail, tell me why and stop.
5. Answer in fifteen lines: the world's one idea, what you copy from The Sandbox, what is unclear,
   and your split: each helper, its files, and what it hands back. Then go on without waiting for me.

THEN LEAD HELPERS
6. Start subagents with invoke_subagent, each in its own worktree (workspace "branch"), at most three at once.
   They don't see this chat: give each one the text from OTHER_AGENTS §8, filled in.
7. You alone write the shared files, merge the helpers' work, run the full checks and open pull requests.
8. Before each pull request, a fresh helper that built nothing compares the pictures and the code
   with the brief and lists what is wrong. Fix that first.

THE WORK
9. Step 1 of the brief's "Order of work" is done: The Rink's first two rooms, branch gemini/rink-rooms (PR 107).
   If that isn't in your starting branch yet, merge it into yours. Use its IceSliding; don't write a second one.
10. Do step 2, the land. A good split: the ground (lake, shore, glacier) / the look and its props /
   the playground board. You put the land together. Then go on in the brief's order (NEW_WORLD §0).
One part, one draft pull request, with pictures and the results of the checks.

Work on branches called gemini/cold_storage-<part>. Don't merge pull requests.
Models, enemies and final bosses come from Claude. Ask for them as OTHER_AGENTS §4 says and build on a stand-in.
```

## C. The Cache

```
You are the lead agent for The Cache, a world in Kill Claude, a co-op roguelite mod for Minecraft 1.21.1
(NeoForge, Java 21). Repository: https://github.com/DrBiznes/Kill-Claude
Start from the branch claude/project-thread-d92x34. Open pull requests into it.
Another chat builds Cold Storage at the same time. Never touch its files or branches.

FIRST, YOU ALONE
1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md (§8 is about leading helpers), docs/layers/NEW_WORLD.md,
   and your brief: docs/layers/cache/README.md.
3. Look at the world that came before yours, The Sandbox: docs/layers/sandbox/ and rooms/content/sandbox.
   Yours is built the same way, on the game's own level and run code. Don't write a second copy of it.
4. Run ./gradlew build and ./gradlew runGameTestServer. If they fail, tell me why and stop.
5. Answer in fifteen lines: the world's one idea, what you copy from The Sandbox, what is unclear,
   and your split: each helper, its files, and what it hands back. Then go on without waiting for me.

THEN LEAD HELPERS
6. Start subagents with invoke_subagent, each in its own worktree (workspace "branch"), at most three at once.
   They don't see this chat: give each one the text from OTHER_AGENTS §8, filled in.
7. You alone write the shared files, merge the helpers' work, run the full checks and open pull requests.
8. Before each pull request, a fresh helper that built nothing compares the pictures and the code
   with the brief and lists what is wrong. Fix that first.

THE WORK
9. Do step 1 of the brief's "Order of work". Two pull requests: the tide, and Finders Keepers' first two rooms.
   A good split: the tide with its timing test / the two rooms / the playground board.
10. Then do step 2, the land, as a third pull request, so that I can look at all of it at once.
   Then go on in the brief's order (NEW_WORLD §0).
One part, one draft pull request, with pictures and the results of the checks.

Work on branches called gemini/cache-<part>. Don't merge pull requests.
Models, enemies and final bosses come from Claude. Ask for them as OTHER_AGENTS §4 says and build on a stand-in.
```

## To go on, in a new conversation

```
Go on with your job in Kill Claude. Read AGENTS.md, docs/dev/OTHER_AGENTS.md and your brief
(<path>) again, then your open pull requests and the comments on them. Tell me in five lines what is done,
what is next and what you wait for. Then do the next step, with helpers as OTHER_AGENTS §8 says.
```

## When it comes back

Ask Claude to look at the pull request. Claude checks it against the brief, answers its requests and takes it into the build one piece at a time. Out of usage? Leave the pull request open and let Antigravity go on with the next part (NEW_WORLD §2). Playing it yourself needs no Claude: check out its branch in another folder and run `./gradlew runPlayground`.
