# Prompts for Antigravity

For james to paste. **DRAFT: don't send one before The Sandbox is finished and played,** and before the boxes at the end of the world's page (§13) are ticked. The rules live in the pages, not in the prompts, so that they can't disagree.

**Which first?** One branch, as a trial: J1. It is small, needs nothing from a new world, and shows how well the way of working holds. Then one world. The second world starts when the first one's land has been looked at.

## A combat branch or a room set

```
You are building one part of Kill Claude, a co-op roguelite mod for Minecraft 1.21.1 (NeoForge, Java 21).
Repository: https://github.com/DrBiznes/Kill-Claude, branch main.

1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md, then docs/layers/BRANCH_JOBS.md.
3. Your job is J1, The Rink. Read the pages its row names.
4. Before you write code, answer in ten lines: what the one idea is, which files you will create,
   which existing class you will copy the way from, and what is unclear to you.
5. Then build its first two rooms, put buttons for them in the playground, run the checks,
   and open a draft pull request with pictures. Stop there and wait for me.

Work on a branch called gemini/rink-<part>. Don't merge anything.
```

For another job, change the number and the name in step 3 and the branch name.

## A world

```
You are building a world for Kill Claude, a co-op roguelite mod for Minecraft 1.21.1 (NeoForge, Java 21).
Repository: https://github.com/DrBiznes/Kill-Claude, branch main.

1. List the rule files you have loaded. If AGENTS.md is not among them, read it now.
2. Read docs/dev/OTHER_AGENTS.md, then your brief: docs/layers/cold_storage/README.md.
3. Look at the finished layer 2 world, The Sandbox: docs/layers/sandbox/ and rooms/content/sandbox.
   Yours is built the same way.
4. Before you write code, answer in ten lines: what the world's one idea is, which files you will create,
   what you will copy from The Sandbox, and what is unclear to you.
5. Then do step 1 of the brief's "Order of work". One step, one draft pull request, with pictures
   and the results of the checks. Stop wherever the brief says stop, and wait for me.

Work on branches called gemini/cold_storage-<part>. Don't merge anything.
Models, enemies and final bosses come from Claude. Ask for them as OTHER_AGENTS §4 says and build on a stand-in.
```

For The Cache, change `cold_storage` to `cache` in both places.

## When it comes back

Ask Claude to look at the pull request. Claude checks it against the brief, answers the requests in it, and takes it into the build one piece at a time. What to change goes back to Antigravity as a comment you paste, or as a comment on the pull request if it reads those.
