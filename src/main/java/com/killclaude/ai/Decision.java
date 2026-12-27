package com.killclaude.ai;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What a {@link Brain} answers. Ids are whatever it wrote, so they may be null or nonsense until {@link Referee#check} has seen them.
 *
 * @param note  to himself, for the next page
 * @param plays prepared cards; for an answer to a player at most one, at {@link Opening#NOW}
 * @param lines things to say when something happens
 * @param reply what he says back to a player, or null
 */
public record Decision(String note, List<Play> plays, List<Line> lines, @Nullable Reply reply) {
    public static final Decision NOTHING = new Decision("", List.of(), List.of(), null);

    public record Play(@Nullable Opening opening, @Nullable Card card, String option, String who, String line) {}

    /** @param who the player it is about, or empty for anyone */
    public record Line(@Nullable Happening.Kind on, String who, String text) {}

    public record Reply(String text, Face face) {}

    public enum Face { SMILE, DELIGHTED, WORRIED, SMUG, SAD }
}
