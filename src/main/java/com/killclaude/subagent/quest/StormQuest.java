package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class StormQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.STORM;
    }

    @Override
    public String world() {
        return "cold_storage";
    }
}
