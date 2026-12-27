package com.killclaude.ai.model;

import java.util.Map;

/** Dollars for a million tokens. From platform.claude.com/docs/en/about-claude/pricing, 2026-12-27. */
public final class Prices {
    private Prices() {}

    public static final String HAIKU = "claude-haiku-5-5", SONNET = "claude-sonnet-5-6", OPUS = "claude-opus-5-6";

    /** @param cacheWrite for an entry that lives an hour, which is what we ask for */
    public record Price(double in, double out, double cacheRead, double cacheWrite) {
        public double of(Model.Usage u) {
            return (u.in() * in + u.out() * out + u.cacheRead() * cacheRead + u.cacheWrite() * cacheWrite) / 1_000_000;
        }

        /** The most this can cost: nothing cached yet, everything written that may be written, and two letters to a token. */
        double worst(Model.Request r) {
            long fixed = r.fixed().length() / 2, rest = (r.persona().length() + r.fresh().length() + r.schema().toString().length()) / 2 + 500;
            return of(new Model.Usage(rest, 0, fixed, r.most()));
        }
    }

    static final Price FREE = new Price(0, 0, 0, 0);
    /** Until the host types in what it really costs. High on purpose, so that the cap still holds. */
    static final Price UNKNOWN = new Price(10, 50, 10, 10);

    private static final Map<String, Price> KNOWN = Map.of(
            HAIKU, new Price(0.10, 0.50, 0.01, 0.20),
            SONNET, new Price(2, 10, 0.10, 4),
            OPUS, new Price(4, 20, 0.20, 8));

    static Price of(String model) {
        return KNOWN.getOrDefault(model, UNKNOWN);
    }
}
