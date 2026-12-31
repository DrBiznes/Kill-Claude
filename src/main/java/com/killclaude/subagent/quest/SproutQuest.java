package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class SproutQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.SPROUT;
    }

    @Override
    public String world() {
        return "terraces";
    }
}
