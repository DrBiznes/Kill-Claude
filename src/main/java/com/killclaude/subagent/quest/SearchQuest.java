package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class SearchQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.SEARCH;
    }

    @Override
    public String world() {
        return "fine_print";
    }
}
