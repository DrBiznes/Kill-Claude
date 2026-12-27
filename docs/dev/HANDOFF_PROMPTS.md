# Prompts for Antigravity

For james to paste. The rules live in the pages, not in the prompts, so that they can't disagree.

| Prompt | Ready? |
|---|---|
| **A. The Rink,** a trial | Complete. It doesn't depend on The Sandbox. Send it when you want to |
| **B. Cold Storage, C. The Cache** | Complete, but the pages are drafts until you have played The Sandbox. What is still open: [NEW_WORLD](../layers/NEW_WORLD.md) §3 |

**Order:** A first. It is small and shows how well the way of working holds. Then one world, and the second when the first one's land has been looked at.

**Before the first one**

- The pages have to be in the branch the prompt names. Today that is `claude/project-thread-d92x34` (PR 16). Once PR 16 is in `main`, write `main` instead, in all three.
- Antigravity needs access to the repository, and its machine has to reach the hosts in [CLOUD.md](CLOUD.md).
- Give it a folder of its own, never `C:\hackerman\Kill-Claude`.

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
You are building a world for Kill Claude, a co-op roguelite mod for Minecraft 1.21.1 (NeoForge, Java 21).
Repository: https://github.com/DrBiznes/Kill-Claude
Start from the branch claude/project-thread-d92x34. Open pull requests into it.

1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md, then docs/layers/NEW_WORLD.md, then your brief:
   docs/layers/cold_storage/README.md.
3. Look at the layer 2 world that came before yours, The Sandbox: docs/layers/sandbox/
   and rooms/content/sandbox. Yours is built the same way.
4. Run ./gradlew build and ./gradlew runGameTestServer before you change anything. If they fail, tell me why.
5. Before you write code, answer in ten lines: what the world's one idea is, which files you will create,
   what you will copy from The Sandbox, and what is unclear to you.
6. Then do the first step of the brief's "Order of work" that isn't done yet. One step, one draft
   pull request, with pictures and the results of the checks. Stop wherever the brief says stop.

Work on branches called gemini/cold_storage-<part>. Don't merge anything.
Models, enemies and final bosses come from Claude. Ask for them as OTHER_AGENTS §4 says and build on a stand-in.
```

## C. The Cache

The same as B, with `docs/layers/cache/README.md` in step 2 and `gemini/cache-<part>` as the branches.

## To go on, in a new conversation

```
Go on with your job in Kill Claude. Read AGENTS.md, docs/dev/OTHER_AGENTS.md and your brief
(<path>) again, then your open pull requests and the comments on them. Tell me in five lines what is done,
what is next and what you wait for. Then do the next step.
```

## When it comes back

Ask Claude to look at the pull request. Claude checks it against the brief, answers its requests and takes it into the build one piece at a time. Out of usage? Leave the pull request open and let Antigravity go on with the next part (NEW_WORLD §2). Playing it yourself needs no Claude: check out its branch in another folder and run `./gradlew runPlayground`.
