package com.killclaude.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * His cards (docs/AI_DIRECTOR.md §4). Only those that are {@link #built} are dealt, so nobody gets one that does nothing. The
 * note on a chest comes with the new chests, twists once branches can take them (harness §6, D4).
 */
public enum Card {
    DARE(Mood.FAIR, "A bet against one player on the next fight. Won: Tokens. Lost: you get the point and they lose nothing.",
            Opening.ARRIVE, Opening.OUTSIDE, Opening.DOOR, Opening.AFTER_FIGHT),
    SWAP(Mood.FAIR, "Offer one player a fair trade for something they carry.", Opening.OUTSIDE, Opening.AFTER_BRANCH, Opening.CHEST),
    CHEST_NOTE(Mood.KIND, "Your handwriting on a chest, for one player: it leans towards a sort of weapon, or they see what is inside.",
            Opening.CHEST, Opening.OUTSIDE),
    DELIVERY(Mood.KIND, "A crate lands beside whoever is short of something.", Opening.LOW, Opening.OUTSIDE),
    RIVAL(Mood.RISKY, "One elite in the next fight, with a name you give it. It pays double. Everybody has to say yes.",
            Opening.OUTSIDE, Opening.DOOR, Opening.AFTER_FIGHT),
    HOUSE_RULE(Mood.RISKY, "A rule of yours for the next fight. Everybody has to say yes.", Opening.OUTSIDE, Opening.DOOR, Opening.AFTER_FIGHT),
    LAST_BET(Mood.RISKY, "Before the finale: a harder last fight for better pay. Everybody has to say yes.", Opening.BELL);

    enum Mood { KIND, FAIR, RISKY }

    /** Cards in a hand, and how many plays there are in a layer. */
    public static final int HAND = 4, PLAYS = 5;

    final Mood mood;
    public final String says;
    final Set<Opening> openings;

    Card(Mood mood, String says, Opening... openings) {
        this.mood = mood;
        this.says = says;
        this.openings = EnumSet.of(Opening.NOW, openings);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Anything that makes it harder needs a yes from everyone it touches. */
    public boolean asksEveryone() {
        return mood == Mood.RISKY;
    }

    public static @Nullable Card byId(@Nullable String id) {
        for (Card c : values()) if (c.id().equals(id)) return c;
        return null;
    }

    /** Whether playing it does something. The others come with harness job D4. */
    public boolean built() {
        return this != CHEST_NOTE;
    }

    public static List<Card> allBuilt() {
        return java.util.Arrays.stream(values()).filter(Card::built).toList();
    }

    /** Four cards from the seed, or all there are, with at least one kind and one risky one where there is one. */
    public static List<Card> deal(long seed) {
        Random random = new Random(seed ^ 0xCA4D5L);
        List<Card> rest = new ArrayList<>(allBuilt());
        Collections.shuffle(rest, random);
        List<Card> hand = new ArrayList<>();
        for (Mood must : new Mood[] {Mood.KIND, Mood.RISKY}) {
            Card card = rest.stream().filter(c -> c.mood == must).findFirst().orElse(null);
            if (card == null) continue;
            rest.remove(card);
            hand.add(card);
        }
        hand.addAll(rest.subList(0, Math.min(rest.size(), HAND - hand.size())));
        Collections.sort(hand);
        return List.copyOf(hand);
    }
}
