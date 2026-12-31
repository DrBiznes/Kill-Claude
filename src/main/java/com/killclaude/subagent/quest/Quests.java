package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** All of them. Fork has none: everybody starts with it. */
public final class Quests {
    private Quests() {}

    public static final List<Quest> ALL = List.of(new SproutQuest(), new RocketQuest(), new BlackHoleQuest(), new DeliveryQuest(), new SawbladeQuest(), new DragonQuest(), new StormQuest(), new ParryQuest(), new SearchQuest());

    public static @Nullable Quest of(SubagentKind kind) {
        for (Quest quest : ALL) if (quest.kind() == kind) return quest;
        return null;
    }
}
