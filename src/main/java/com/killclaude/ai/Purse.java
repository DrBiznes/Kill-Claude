package com.killclaude.ai;

import com.killclaude.director.Economy;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.Saved;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What he has left in this layer: cards, plays, and what he may still pay. Server thread only. */
final class Purse {
    /** Between two cards. When someone tries out one card, there is no end of them. */
    static final int GAP = 150 * 20, REHEARSAL_GAP = 8 * 20;
    /** Tokens he may put up for one player in a layer, on the first ({@link Economy#pay}). */
    static final int TOKENS = Economy.DIRECTOR_MOST;

    @Saved(Director.PART)
    final List<Card> hand;
    @Saved(Director.PART)
    private int plays;
    @Saved(Director.PART)
    private int last = -GAP;
    @NotSaved("only for the moment a card is played")
    private int before = last;
    @Saved(Director.PART)
    private Legal inPlay;
    @NotSaved("a run for trying out one card goes on as an ordinary one that only has that card")
    private boolean rehearsal;
    @Saved(Director.PART)
    private final Map<String, Integer> promised = new HashMap<>();

    /** What a saved run has to keep. Ticks are the run's own. */
    record State(List<Card> hand, int plays, int last, @org.jetbrains.annotations.Nullable Legal inPlay, Map<String, Integer> promised) {}

    Purse(long seed) {
        hand = Card.deal(seed);
    }

    /** One card, over and over, for the playground. */
    Purse(Card only) {
        hand = List.of(only);
        rehearsal = true;
        last = 0;
    }

    Purse(State saved) {
        // A card that is no longer in the game reads as null.
        hand = saved.hand.stream().filter(java.util.Objects::nonNull).toList();
        plays = saved.plays;
        last = saved.last;
        inPlay = saved.inPlay;
        promised.putAll(saved.promised);
    }

    /** @param open whether the card in play is a note nobody has answered yet. Coming back, it is as if it had never been there */
    State saved(boolean open) {
        Map<String, Integer> owed = new TreeMap<>(promised);
        if (!open || inPlay == null) return new State(hand, plays, last, inPlay, owed);
        if (inPlay.pays() > 0) owed.merge(inPlay.who(), -inPlay.pays(), Integer::sum);
        return new State(hand, plays - 1, before, null, owed);
    }

    int left() {
        return rehearsal ? 1 : Card.PLAYS - plays;
    }

    boolean affords(String who, int tokens, int layer) {
        return rehearsal || promised.getOrDefault(who, 0) + tokens <= Economy.pay(TOKENS, layer);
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
