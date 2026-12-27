package com.killclaude.ai.model;

import java.time.YearMonth;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;

/**
 * What the game has spent, by its own count. Every call first puts its worst case aside and is refused if that could cross a cap;
 * when the answer is there, the real cost takes its place.
 */
public final class Money {
    private static final String FILE = "spent.json";

    private static final class Stored {
        String month = "";
        double thisMonth, total;
        /** What the last run has cost so far, so that leaving it in the middle doesn't start the count again. */
        long lastRun;
        double inRun;
    }

    private static final Money HOST = new Money(true);

    private final boolean kept;
    private @Nullable Stored stored;
    private double run, aside;
    /** Dollars put aside for a run that is over must not come back to the next one. */
    private int runs;

    /** One call's money. Given back exactly once. */
    private record Aside(double dollars, int run) {}

    private Money(boolean kept) {
        this.kept = kept;
    }

    /** The host's real money. */
    public static Money host() {
        return HOST;
    }

    /** Play money, for the pretend server. */
    public static Money pretend() {
        return new Money(false);
    }

    private Stored stored() {
        if (stored == null) {
            stored = kept ? HomeFiles.read(FILE, Stored.class) : null;
            if (stored == null) stored = new Stored();
        }
        String now = YearMonth.now().toString();
        if (!now.equals(stored.month)) {
            stored.month = now;
            stored.thisMonth = 0;
        }
        return stored;
    }

    /** @param id the run's seed */
    public synchronized void newRun(long id) {
        run = 0;
        aside = 0;
        runs++;
        stored().lastRun = id;
        stored().inRun = 0;
    }

    /** A run that was left goes on. What its save says can be a little behind what was really paid. */
    public synchronized void goOn(long id, double saved) {
        double paid = stored().lastRun == id ? stored().inRun : 0;
        newRun(id);
        run = Math.max(0, Math.max(saved, paid));
        stored().inRun = run;
    }

    /** Asks and pays. Doesn't ask at all, and says {@link Model.Problem#CAP}, if that could cross a cap. */
    public CompletableFuture<Model.Answer> ask(Model model, Model.Request request, Prices.Price price, double capRun, double capMonth) {
        double worst = price.worst(request);
        Aside put = put(worst, capRun, capMonth);
        if (put == null) return CompletableFuture.completedFuture(Model.Answer.failed(Model.Problem.CAP, null, false, ""));
        // The first request sets up encryption, which takes too long for the server thread.
        return CompletableFuture.supplyAsync(() -> model.send(request)).thenCompose(java.util.function.Function.identity()).whenComplete((answer, e) -> {
            // Nobody counted for us: then it cost what we feared.
            if (e != null || answer.billed() && answer.usage() == null) pay(put, worst);
            else pay(put, answer.billed() ? price.of(answer.usage()) : 0);
        });
    }

    /** @return null if this could cross a cap */
    private synchronized @Nullable Aside put(double worst, double capRun, double capMonth) {
        if (worst > 0 && (run + aside + worst > capRun || stored().thisMonth + aside + worst > capMonth)) return null;
        aside += worst;
        return new Aside(worst, runs);
    }

    private synchronized void pay(Aside put, double real) {
        if (put.run() == runs) {
            aside = Math.max(0, aside - put.dollars());
            run += real;
            stored().inRun = run;
        }
        if (real <= 0) return;
        Stored s = stored();
        s.thisMonth += real;
        s.total += real;
        if (kept) HomeFiles.write(FILE, s);
    }

    public synchronized double run() {
        return run;
    }

    public synchronized double month() {
        return stored().thisMonth;
    }

    public synchronized double total() {
        return stored().total;
    }

    public static String text(double dollars) {
        return String.format(java.util.Locale.ROOT, dollars > 0 && dollars < 0.1 ? "$%.4f" : "$%.2f", dollars);
    }
}
