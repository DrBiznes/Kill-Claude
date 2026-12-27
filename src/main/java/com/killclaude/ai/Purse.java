package com.killclaude.ai;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What he has left in this layer: cards, plays, and what he may still pay. Server thread only. */
final class Purse {
    /** Between two cards, and how long an offer stays. */
    static final int GAP = 150 * 20, OFFER = 30 * 20;
    /** Tokens he may put up for one player in a layer. */
    static final int TOKENS = 35;

    final List<Card> hand;
    private int plays;
    private int last = -GAP;
    private Legal inPlay;
    private final Map<String, Integer> promised = new HashMap<>();

    /** What a saved run has to keep. Ticks are the run's own. */
    record Saved(List<Card> hand, int plays, int last, @org.jetbrains.annotations.Nullable Legal inPlay, Map<String, Integer> promised) {}

    Purse(long seed) {
        hand = Card.deal(seed);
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
        return Card.PLAYS - plays;
    }

    boolean affords(String who, int tokens) {
        return promised.getOrDefault(who, 0) + tokens <= TOKENS;
    }

    /** Whether a card may go on the table now, as far as he alone is concerned. */
    boolean ready(int tick) {
        return left() > 0 && inPlay == null && tick - last >= GAP;
    }

    void play(Legal card, int tick) {
        plays++;
        last = tick;
        inPlay = card;
        if (card.pays() > 0) promised.merge(card.who(), card.pays(), Integer::sum);
    }

    /** @return the card whose time on the table has just run out, or null */
    Legal tick(int tick) {
        if (inPlay == null || tick - last < OFFER) return null;
        Legal gone = inPlay;
        inPlay = null;
        return gone;
    }

    String inPlay() {
        return inPlay == null ? "" : inPlay.card().id() + " " + inPlay.option() + " " + inPlay.who();
    }
}
