package com.killclaude.ai;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Picks what he says something about. Much happens at once in a run, and most of it isn't worth a word: every kind has a weight
 * ({@link Happening.Kind#weight}), a heavy one needs a shorter silence before it, and the same thing twice in a row weighs less.
 */
final class Moments {
    /** Older than this, a word about it comes too late. */
    static final int FRESH = 6 * 20;
    /** The same kind again within this weighs one less. */
    static final int AGAIN = 90 * 20;
    /** Silence needed since anybody of him last spoke, by weight. */
    private static final int[] GAP = {Integer.MAX_VALUE, 28 * 20, 13 * 20, 3 * 20};
    /** During a boss he leaves them their ears. */
    private static final int BOSS_GAP = 24 * 20;

    private final List<Happening> waiting = new ArrayList<>();
    private final Map<Happening.Kind, Integer> spoken = new EnumMap<>(Happening.Kind.class);

    void add(Happening happening) {
        if (happening.kind().weight > 0) waiting.add(happening);
    }

    private int weight(Happening h) {
        int weight = h.kind().weight;
        Integer last = spoken.get(h.kind());
        return weight < 3 && last != null && h.tick() - last < AGAIN ? weight - 1 : weight;
    }

    /**
     * @param lastLine when he last said anything
     * @param boss     whether they fight one
     * @return what to speak about now, or null
     */
    @Nullable Happening next(int now, int lastLine, boolean boss) {
        waiting.removeIf(h -> now - h.tick() > FRESH);
        Happening best = null;
        for (Happening h : waiting) if (weight(h) > 0 && (best == null || weight(h) >= weight(best))) best = h;
        if (best == null) return null;
        int weight = weight(best), gap = boss && weight < 3 ? BOSS_GAP : GAP[weight];
        if (boss && weight < 2 || now - lastLine < gap) return null;
        waiting.clear();
        spoken.put(best.kind(), now);
        return best;
    }
}
