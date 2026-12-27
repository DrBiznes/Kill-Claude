package com.killclaude.ai.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.jetbrains.annotations.Nullable;

/**
 * What {@link Money} was spent on, by day and by run, for the graphs in Claude's study (docs/HUB.md §10). Only numbers: no key, no
 * address and nothing anybody said. The caps never look here, so a lost file costs nothing but the graphs.
 */
public final class Ledger {
    private static final String FILE = "usage.json";
    private static final int DAYS = 62, RUNS = 24;

    /** Calls that went out, those that brought nothing, and tokens. What the cache wrote was read by him all the same. */
    public static final class Sum {
        public double dollars;
        public int calls, failed;
        public long read, cached, wrote;

        private void add(double real, Model.@Nullable Usage usage, boolean bad) {
            dollars += real;
            calls++;
            if (bad) failed++;
            if (usage == null) return;
            read += usage.in() + usage.cacheWrite();
            cached += usage.cacheRead();
            wrote += usage.out();
        }

        private void add(Sum other) {
            dollars += other.dollars;
            calls += other.calls;
            failed += other.failed;
            read += other.read;
            cached += other.cached;
            wrote += other.wrote;
        }
    }

    private static final class RunSum {
        long id;
        Sum sum = new Sum();
    }

    private static final class Stored {
        /** By date, as in 2026-12-27, so that they sort. */
        TreeMap<String, Sum> days = new TreeMap<>();
        List<RunSum> runs = new ArrayList<>();
    }

    private static final Ledger HOST = new Ledger(true);

    private final boolean kept;
    private @Nullable Stored stored;
    private @Nullable Long run;
    /** The run has no entry yet. It gets one with its first call, so runs without him leave none. */
    private boolean fresh;
    private volatile int version;

    private Ledger(boolean kept) {
        this.kept = kept;
    }

    public static Ledger host() {
        return HOST;
    }

    /** Never saved. */
    public static Ledger pretend() {
        return new Ledger(false);
    }

    /** Goes up with every change. */
    public int version() {
        return version;
    }

    private Stored stored() {
        if (stored == null) {
            stored = kept ? HomeFiles.read(FILE, Stored.class) : null;
            if (stored == null) stored = new Stored();
            // A file somebody has edited.
            if (stored.days == null) stored.days = new TreeMap<>();
            if (stored.runs == null) stored.runs = new ArrayList<>();
            stored.days.values().removeIf(java.util.Objects::isNull);
            stored.runs.removeIf(r -> r == null || r.sum == null);
        }
        return stored;
    }

    synchronized void begins(long id) {
        run = id;
        fresh = true;
    }

    /** The run that just began is one that was left. */
    synchronized void goesOn() {
        fresh = false;
    }

    /** @param inRun whether the call belongs to the run that is on, or was last */
    synchronized void note(boolean inRun, double real, Model.@Nullable Usage usage, boolean failed) {
        Stored s = stored();
        s.days.computeIfAbsent(LocalDate.now().toString(), k -> new Sum()).add(real, usage, failed);
        while (s.days.size() > DAYS) s.days.pollFirstEntry();
        if (inRun && run != null) {
            RunSum entry = null;
            if (!fresh) for (RunSum r : s.runs) if (r.id == run) entry = r;
            if (entry == null) {
                entry = new RunSum();
                entry.id = run;
                s.runs.add(entry);
                while (s.runs.size() > RUNS) s.runs.removeFirst();
            }
            fresh = false;
            entry.sum.add(real, usage, failed);
        }
        version++;
        if (kept) HomeFiles.write(FILE, s);
    }

    /** Dollars of each of the last days, today last. */
    public synchronized List<Double> days(int n) {
        List<Double> out = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = n - 1; i >= 0; i--) {
            Sum sum = stored().days.get(today.minusDays(i).toString());
            out.add(sum == null ? 0 : sum.dollars);
        }
        return out;
    }

    /** Dollars of each of the last runs he played in, the newest last. */
    public synchronized List<Double> runs(int n) {
        List<RunSum> all = stored().runs;
        return all.subList(Math.max(0, all.size() - n), all.size()).stream().map(r -> r.sum.dollars).toList();
    }

    /** Everything of the last days together. */
    public synchronized Sum sum(int days) {
        String from = LocalDate.now().minusDays(days - 1L).toString();
        Sum out = new Sum();
        stored().days.tailMap(from).values().forEach(out::add);
        return out;
    }
}
