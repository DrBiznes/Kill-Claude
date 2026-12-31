package com.killclaude.ranch.life;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** Everything they may think of. */
public final class Ideas {
    private Ideas() {}

    private static final Map<String, Idea> ALL = new LinkedHashMap<>();

    /** Call it in {@link LifeModule#init}. */
    public static void add(Idea... ideas) {
        for (Idea idea : ideas) if (ALL.put(idea.id(), idea) != null) throw new IllegalStateException("Two ideas are called " + idea.id());
    }

    public static Collection<Idea> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static @Nullable Idea get(String id) {
        return ALL.get(id);
    }
}
