package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class RocketQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.ROCKET;
    }

    @Override
    public String world() {
        return "sandbox";
    }
}
