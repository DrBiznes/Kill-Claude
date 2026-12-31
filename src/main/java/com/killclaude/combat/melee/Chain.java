package com.killclaude.combat.melee;

import java.util.List;

/**
 * The hits a weapon goes through while LMB is held, and what it sounds like.
 *
 * @param loose how hard a hit pushes loose things ({@code combat/LooseHits})
 * @param pitch of its sweep: lower is heavier
 */
public record Chain(double loose, float pitch, List<Hit> hits) {
    /** After the recovery of a hit, so much longer until the chain begins anew. */
    static final int PATIENCE = 8;

    public static Chain of(double loose, double pitch, Hit... hits) {
        return new Chain(loose, (float) pitch, List.of(hits));
    }

    /** The whole chain on one enemy, a second, with nothing held back. */
    public double perSecond() {
        return hits.stream().mapToDouble(h -> h.damage).sum() * 20 / hits.stream().mapToInt(h -> h.ticks).sum();
    }
}
