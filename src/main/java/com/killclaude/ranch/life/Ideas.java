package com.killclaude.ranch.life;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** Everything they may think of. */
public final class Ideas {
    private Ideas() {}

    private static final Map<String, Idea> ALL = new LinkedHashMap<>();
    private static final Map<String, Group> GROUPS = new LinkedHashMap<>();

    /** Ideas with one button on the playground's board. @param what a few words for the button */
    record Group(String id, String what, List<Idea> ideas) {}

    /** Call it from {@link LifeModule#init}. Two calls with one id add to one group. Rare ones have a button each besides. */
    static void group(String id, String what, Idea... ideas) {
        GROUPS.computeIfAbsent(id, key -> new Group(id, what, new ArrayList<>())).ideas.addAll(List.of(ideas));
        add(ideas);
    }

    static Collection<Group> groups() {
        return GROUPS.values();
    }

    private static void add(Idea... ideas) {
        for (Idea idea : ideas) if (ALL.put(idea.id(), idea) != null) throw new IllegalStateException("Two ideas are called " + idea.id());
    }

    public static Collection<Idea> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static @Nullable Idea get(String id) {
        return ALL.get(id);
    }
}
