package com.killclaude.world.hub.people;

import com.killclaude.meta.ProfilePart;
import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Whom of the hub's people a player has met, by {@link Resident#id}: everybody introduces themselves once. */
public record Known(Set<String> people) {
    private static final int MAX = 128;

    public static final Known NOBODY = new Known(Set.of());

    public static final ProfilePart<Known> PART = new ProfilePart<>("people", 1, Codec.STRING.listOf().xmap(Known::of, known -> List.copyOf(known.people())), NOBODY);

    public Known {
        Set<String> fine = new TreeSet<>();
        for (String id : people) if (ProfilePart.isId(id) && fine.size() < MAX) fine.add(id);
        people = Collections.unmodifiableSet(fine);
    }

    private static Known of(Collection<String> people) {
        return new Known(new TreeSet<>(people));
    }

    Known with(String id) {
        Set<String> next = new TreeSet<>(people);
        next.add(id);
        return new Known(next);
    }
}
