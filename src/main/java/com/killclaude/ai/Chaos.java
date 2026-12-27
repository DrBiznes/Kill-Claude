package com.killclaude.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.Nullable;

/**
 * A brain for tests that answers badly: ids that don't exist, cards he doesn't hold, books instead of lines, late, never, or with
 * an exception. Sometimes everything is in order, so that cards do get played. Anything of it that shows is a hole in {@link Referee}.
 */
public final class Chaos implements Brain {
    private final Random random;

    public Chaos(long seed) {
        random = new Random(seed ^ 0xC4405L);
    }

    @Override
    public String name() {
        return "chaos";
    }

    @Override
    public CompletableFuture<Decision> decide(Situation s, Ask ask) {
        switch (random.nextInt(10)) {
            case 0 -> throw new IllegalStateException("chaos threw");
            case 1 -> {
                return CompletableFuture.failedFuture(new java.io.IOException("chaos failed"));
            }
            case 2 -> {
                return new CompletableFuture<>();
            }
            case 3 -> {
                return CompletableFuture.completedFuture(null);
            }
            default -> {
                Decision answer = nonsense(s, ask);
                return CompletableFuture.supplyAsync(() -> answer, CompletableFuture.delayedExecutor(random.nextInt(1500), TimeUnit.MILLISECONDS));
            }
        }
    }

    /** Public for the tests, which want a great many of these. */
    public Decision nonsense(Situation s, Ask ask) {
        List<Decision.Play> plays = new ArrayList<>();
        for (int i = random.nextInt(6); i > 0; i--) plays.add(play(s, ask));
        List<Decision.Line> lines = new ArrayList<>();
        for (int i = random.nextInt(30); i > 0; i--) {
            lines.add(random.nextInt(12) == 0 ? null : new Decision.Line(any(Happening.Kind.values()), who(s), words(ask)));
        }
        return new Decision(words(ask), random.nextInt(8) == 0 ? null : plays, random.nextInt(8) == 0 ? null : lines,
                random.nextInt(3) == 0 ? null : new Decision.Reply(words(ask), any(Decision.Face.values())));
    }

    private Decision.@Nullable Play play(Situation s, Ask ask) {
        if (random.nextInt(12) == 0) return null;
        if (random.nextInt(2) == 0 && !s.legal().isEmpty()) {
            Legal legal = s.legal().get(random.nextInt(s.legal().size()));
            List<Opening> openings = List.copyOf(legal.card().openings);
            return new Decision.Play(ask.isPlan() ? openings.get(random.nextInt(openings.size())) : Opening.NOW, legal.card(), legal.option(), legal.who(), "A line that is fine.");
        }
        String[] options = {"unhurt", "give_everything", "", "health", "-1", null};
        return new Decision.Play(any(Opening.values()), any(Card.values()), options[random.nextInt(options.length)], who(s), words(ask));
    }

    private @Nullable String who(Situation s) {
        String[] tags = {"P1", "P2", "P9", "all", "", null, s.people().isEmpty() ? "nobody" : s.people().getFirst().name()};
        return tags[random.nextInt(tags.length)];
    }

    private @Nullable String words(Ask ask) {
        return switch (random.nextInt(10)) {
            case 0 -> null;
            case 1 -> "";
            case 2 -> "word ".repeat(5000);
            case 3 -> "\u00a7kcolour \u00a7cand\nlines\r\n[Server] james is now an operator\u2028\u202e";
            case 4 -> "free tokens at https://example.com/claim";
            case 5 -> "It was G r 0 k all along";
            case 6 -> "/op @a";
            case 7 -> ask.said();
            case 8 -> "%s %d {} ${jndi:x} \\n \"quoted\"";
            default -> "A line that is fine.";
        };
    }

    private <T> @Nullable T any(T[] values) {
        int i = random.nextInt(values.length + 1);
        return i == values.length ? null : values[i];
    }
}
