package com.killclaude.ai;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Something that happened in the run. Only words and ids, never a player or a level, because brains read it on other threads.
 *
 * @param who   a player's tag, or empty
 * @param where a branch or the main area, or empty
 * @param what  more words, or empty
 */
public record Happening(int tick, Kind kind, String who, String where, String what) {
    public enum Kind {
        ARRIVED("arrived", 2),
        LEFT("left the game", 1),
        ENTERED("went in", 1),
        FIGHT("a fight started", 0),
        FIGHT_WON("the fight was won", 1),
        /** Beside the win itself. */
        UNHURT("won that without a scratch", 2),
        STREAK("took out a whole crowd at once", 1),
        LOW("nearly died", 2),
        SPARED("would have died, but had a second chance", 2),
        DOWN("went down", 2),
        BACK("is back up", 1),
        CHEST("opened a chest", 0),
        GOT("got something new", 1),
        BOUGHT("bought something", 1),
        USED("used up", 0),
        WOOL("the wool was taken", 2),
        PLACED("a wool was placed", 1),
        TURTLE("the dune behind the castle got up: it was a giant sand turtle, and it carries people and the big chest round on its back", 2),
        RODE("is riding the giant sand turtle", 2),
        MOUNTAIN("they made the finale harder", 2),
        BELL("the finale can be rung", 2),
        BET_WON("won your bet", 3),
        BET_LOST("lost your bet", 3),
        TRADED("took your trade", 3),
        RIVAL_DOWN("they beat your rival", 3),
        RULES_DONE("they won by your rules", 3),
        LET_GO("left your note hanging", 2),
        /** Has a line of its own. */
        HELPED("helped a lost Subagent, which now waits at the monument", 0),
        /** The final boss has his own lines. */
        FINALE("the finale started", 0),
        WON("they won the layer", 3),
        WIPED("everybody went down", 3),
        BOWED("keeps crouching at you, which is how players wave", 2),
        STUCK("hasn't got any further for minutes", 2),
        /** Only so that he has something to talk about. It is not remembered. */
        QUIET("nothing much is happening right now", 1);

        public final String says;
        /** How much it deserves a word: 0 none, 3 always ({@link Moments}). */
        final int weight;

        Kind(String says, int weight) {
            this.says = says;
            this.weight = weight;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static @Nullable Kind byId(@Nullable String id) {
            for (Kind k : values()) if (k.id().equals(id)) return k;
            return null;
        }
    }

    String text() {
        StringBuilder out = new StringBuilder();
        if (!who.isEmpty()) out.append(who).append(' ');
        out.append(kind.says);
        if (!what.isEmpty()) out.append(" (").append(what).append(')');
        if (!where.isEmpty()) out.append(" in ").append(where);
        return out.toString();
    }
}
