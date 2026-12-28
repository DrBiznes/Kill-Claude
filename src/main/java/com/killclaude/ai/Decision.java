package com.killclaude.ai;

import com.killclaude.run.Says.Face;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What a {@link Brain} answers. Ids are whatever it wrote, so they may be null or nonsense until {@link Referee#check} has seen them.
 *
 * @param note  to himself, for the next page
 * @param plays prepared cards; for an answer to a player at most one, at {@link Opening#NOW}
 * @param reply what he says to a player or about a moment. Null if he keeps quiet
 */
public record Decision(String note, List<Play> plays, @Nullable Reply reply) {
    public static final Decision NOTHING = new Decision("", List.of(), null);

    public record Play(@Nullable Opening opening, @Nullable Card card, String option, String who, String line) {}

    public record Reply(String text, @Nullable Face face, @Nullable Gesture gesture) {}
}
