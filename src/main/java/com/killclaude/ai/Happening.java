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
        ARRIVED("arrived"),
        LEFT("left the game"),
        ENTERED("went in"),
        FIGHT("a fight started"),
        FIGHT_WON("the fight was won"),
        LOW("nearly died"),
        DOWN("went down"),
        BACK("is back up"),
        CHEST("opened a chest"),
        WOOL("the wool was taken"),
        PLACED("a wool was placed"),
        MOUNTAIN("they made the finale harder"),
        BELL("the finale can be rung"),
        BET_WON("won your bet"),
        BET_LOST("lost your bet"),
        TRADED("took your trade"),
        RIVAL_DOWN("they beat your rival"),
        RULES_DONE("they won by your rules"),
        LET_GO("left your note hanging"),
        FINALE("the finale started"),
        WON("they won the layer"),
        WIPED("everybody went down"),
        HELPED("helped a lost Subagent, which now waits at the monument");

        public final String says;

        Kind(String says) {
            this.says = says;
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
