package com.killclaude.run.together;

import java.util.Collection;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Getting the whole party through one place: a branch's door, the way out, a room that locks, the finale's bell. The host
 * leads: standing there starts the countdown and stepping away calls it off. At zero everyone goes, wherever they are.
 * Knows nothing of the world, so it can be tested alone; whoever owns the place ticks it, tells the players and moves them.
 */
public final class Gather {
    /** How long, in ticks. {@code alone} is for a party of one, who never waits for anybody. */
    public enum Kind {
        /** A door that takes you somewhere else. */
        DOOR(200, 60, 15),
        /** A room that locks. With everyone inside nobody is moved, so there is nothing to warn of. */
        FIGHT(100, 0, 0);

        final int missing, all, alone;

        Kind(int missing, int all, int alone) {
            this.missing = missing;
            this.all = all;
            this.alone = alone;
        }
    }

    public enum State {
        /** Nobody who counts is here. */
        EMPTY,
        /** Somebody is here, but not the one who leads. */
        NEEDS_LEADER,
        COUNTING,
        /** The leader stepped away, this tick. */
        CALLED_OFF,
        /** Now, everyone. The next tick starts over. */
        GO
    }

    /**
     * @param here   stands in the place
     * @param living not a ghost
     * @param idle   has not touched anything for {@link #IDLE_TICKS}
     */
    public record Member(UUID id, boolean here, boolean living, boolean idle) {}

    /** Someone who does nothing for this long is not waited for, and does not lead. */
    public static final int IDLE_TICKS = 1200;

    private final Kind kind;
    private @Nullable UUID leader;
    /** Ticks to go, or -1 while nothing is counting. */
    private int left = -1;
    private int here, awaited;

    public Gather(Kind kind) {
        this.kind = kind;
    }

    /** @param party everyone who is connected, ghosts too */
    public State tick(Collection<Member> party, UUID host) {
        here = 0;
        awaited = 0;
        for (Member member : party) {
            if (!member.living() || member.idle() && !member.here()) continue;
            awaited++;
            if (member.here()) here++;
        }
        UUID leads = leader(party, host);
        if (leads == null) {
            boolean counted = left >= 0;
            left = -1;
            leader = null;
            return counted ? State.CALLED_OFF : here > 0 ? State.NEEDS_LEADER : State.EMPTY;
        }
        leader = leads;
        int most = party.size() == 1 ? kind.alone : here == awaited ? kind.all : kind.missing;
        // Somebody walking off again doesn't make it longer: only the leader can stop it.
        left = left < 0 ? most : Math.min(left - 1, most);
        if (left > 0) return State.COUNTING;
        left = -1;
        return State.GO;
    }

    /** The host, if they are here. If they are a ghost, idle or gone, whoever began, or else the first one here. */
    private @Nullable UUID leader(Collection<Member> party, UUID host) {
        for (Member member : party) {
            if (member.id().equals(host) && member.living() && !(member.idle() && !member.here())) return member.here() ? host : null;
        }
        UUID first = null;
        for (Member member : party) {
            if (!member.here() || !member.living()) continue;
            if (member.id().equals(leader)) return leader;
            if (first == null) first = member.id();
        }
        // Whoever began it has stepped away: that calls it off, also with others still standing here.
        return left >= 0 ? null : first;
    }

    /** Who is leading, while it counts. */
    public @Nullable UUID leader() {
        return leader;
    }

    /** Whole seconds to show, from the last {@link #tick}. */
    public int seconds() {
        return left < 0 ? 0 : (left + 19) / 20;
    }

    /** How many of {@link #awaited} stand here. */
    public int here() {
        return here;
    }

    public int awaited() {
        return awaited;
    }
}
