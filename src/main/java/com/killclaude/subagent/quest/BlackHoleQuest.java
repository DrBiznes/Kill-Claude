package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class BlackHoleQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.BLACK_HOLE;
    }

    @Override
    public String world() {
        return "sandbox";
    }
}
