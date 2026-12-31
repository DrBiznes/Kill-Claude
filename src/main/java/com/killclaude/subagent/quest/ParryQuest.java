package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class ParryQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.PARRY;
    }

    @Override
    public String world() {
        return "fine_print";
    }
}
