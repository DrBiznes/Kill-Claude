package com.killclaude.ai.model;

import com.google.gson.JsonObject;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;

/** A place that answers one page with one piece of text. */
public interface Model {
    /** Returns at once. The answer comes on another thread, within the request's time, and never as an exception. */
    CompletableFuture<Answer> send(Request request);

    /**
     * @param fixed   the same for a whole run, so that it can be cached
     * @param persona who he is for this answer
     * @param fresh   the page
     * @param schema  what the answer must look like
     * @param most    tokens it may write, thinking included
     * @param quick   somebody is waiting for it: no thinking where that can be switched off
     */
    record Request(String model, String fixed, String persona, String fresh, JsonObject schema, int most, boolean quick, Duration within) {}

    /** What was counted, in tokens. {@code in} leaves out what the cache read or wrote. */
    record Usage(long in, long cacheRead, long cacheWrite, long out) {}

    /** Why there is no answer. */
    enum Problem {
        /** No key, or a wrong one. */
        KEY,
        /** The account has no money left, or its own limit was reached. */
        BILL,
        /** Our cap for the run or the month. */
        CAP,
        /** Switched off, as always in the playground ({@link Paid}). */
        PLAYGROUND,
        /** Too many requests. */
        LIMIT,
        OVERLOADED,
        /** The model wouldn't answer. */
        DECLINED,
        /** The answer stopped half way, or isn't what we asked for. */
        CUT_OFF,
        SLOW,
        UNREACHABLE,
        /** The server didn't accept the request, for instance because it has no such model. */
        REFUSED,
        /** An answer that is no use. */
        NONSENSE;

        /** Asking again won't help until the host does something. */
        public boolean lasting() {
            return this == KEY || this == BILL || this == CAP || this == PLAYGROUND;
        }

        public String key() {
            return "killclaude.claude.problem." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * @param usage  null when the server didn't say
     * @param billed whether it may have cost something
     * @param detail the server's own words, for the log and the options page. Never holds the key
     */
    record Answer(@Nullable String text, @Nullable Usage usage, @Nullable Problem problem, boolean billed, String detail) {
        static Answer of(String text, @Nullable Usage usage) {
            return new Answer(text, usage, null, true, "");
        }

        static Answer failed(Problem problem, @Nullable Usage usage, boolean billed, String detail) {
            return new Answer(null, usage, problem, billed, detail);
        }
    }

    /** How a problem reaches whoever asked for a decision. */
    final class Failed extends RuntimeException {
        public final Problem problem;

        public Failed(Problem problem, String detail) {
            super(problem + (detail.isEmpty() ? "" : ": " + detail), null, false, false);
            this.problem = problem;
        }
    }
}
