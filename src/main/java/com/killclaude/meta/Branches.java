package com.killclaude.meta;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The branches a player has ever finished, by id ({@code Wings}), for the wool in the hub's workshop. Not how often: finishing one twice,
 * or going on with a run where it is done, changes nothing. A branch of a build this one doesn't know stays in here.
 */
public record Branches(Set<String> finished) {
    private static final int MAX = 256;

    public static final Branches NONE = new Branches(Set.of());

    public static final ProfilePart<Branches> PART = new ProfilePart<>("branches", 1,
            Codec.STRING.listOf().xmap(Branches::of, branches -> List.copyOf(branches.finished())), NONE);

    public Branches {
        Set<String> fine = new TreeSet<>();
        for (String id : finished) if (ProfileData.isId(id) && fine.size() < MAX) fine.add(id);
        finished = Collections.unmodifiableSet(fine);
    }

    /** The same id may be in a guest's list twice. */
    private static Branches of(Collection<String> ids) {
        return new Branches(new TreeSet<>(ids));
    }

    public boolean has(String branch) {
        return finished.contains(branch);
    }

    /** A player's party has finished this branch. On the server. */
    public static void finish(UUID player, String branch) {
        Profiles.change(player, PART, branches -> {
            Set<String> next = new TreeSet<>(branches.finished());
            next.add(branch);
            return new Branches(next);
        });
    }
}
