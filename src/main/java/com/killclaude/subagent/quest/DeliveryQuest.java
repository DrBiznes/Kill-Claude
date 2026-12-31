package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;

/** docs/SUBAGENTS.md §4. Not built. */
final class DeliveryQuest implements Quest {
    @Override
    public SubagentKind kind() {
        return SubagentKind.DELIVERY;
    }

    @Override
    public String world() {
        return "frontier";
    }
}
