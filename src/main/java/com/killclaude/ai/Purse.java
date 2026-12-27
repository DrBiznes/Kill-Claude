package com.killclaude.ai;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What he has left in this layer: cards, plays, and what he may still pay. Server thread only. */
final class Purse {
    /** Between two cards. When someone tries out one card, there is no end of them. */
    static final int GAP = 150 * 20, REHEARSAL_GAP = 8 * 20;
    /** Tokens he may put up for one player in a layer. */
    static final int TOKENS = 35;

    final List<Card> hand;
    private int plays;
    private int last = -GAP, before = last;
    private Legal inPlay;
    private boolean rehearsal;
    private final Map<String, Integer> promised = new HashMap<>();

    /** What a saved run has to keep. Ticks are the run's own. */
    record Saved(List<Card> hand, int plays, int last, @org.jetbrains.annotations.Nullable Legal inPlay, Map<String, Integer> promised) {}

    Purse(long seed) {
        hand = Card.deal(seed);
    }

    /** One card, over and over, for the playground. */
    Purse(Card only) {
        hand = List.of(only);
        rehearsal = true;
        last = 0;
    }

    Purse(Saved saved) {
        hand = List.copyOf(saved.hand);
        plays = saved.plays;
        last = saved.last;
        inPlay = saved.inPlay;
        promised.putAll(saved.promised);
    }

    Saved saved() {
        return new Saved(hand, plays, last, inPlay, Map.copyOf(promised));
    }

    int left() {
        return rehearsal ? 1 : Card.PLAYS - plays;
    }

    boolean affords(String who, int tokens) {
        return rehearsal || promised.getOrDefault(who, 0) + tokens <= TOKENS;
    }

    /** Whether a card may go on the table now, as far as he alone is concerned. */
    boolean ready(int tick) {
        return left() > 0 && inPlay == null && tick - last >= (rehearsal ? REHEARSAL_GAP : GAP);
    }

    void play(Legal card, int tick) {
        plays++;
        before = last;
        last = tick;
        inPlay = card;
        if (card.pays() > 0) promised.merge(card.who(), card.pays(), Integer::sum);
    }

    /** The card that was just played found no place. */
    void takeBack() {
        done(false, last);
        plays--;
        last = before;
    }

    /** @param owed whether he pays, or still might have to: a bet nobody won costs him nothing */
    void done(boolean owed, int tick) {
        if (inPlay == null) return;
        if (!owed && inPlay.pays() > 0) promised.merge(inPlay.who(), -inPlay.pays(), Integer::sum);
        inPlay = null;
        // Room to breathe between two cards also when the last one took long.
        if (rehearsal) last = tick;
    }

    String inPlay() {
        return inPlay == null ? "" : inPlay.card().id() + " " + inPlay.option() + " " + inPlay.who();
    }
}
