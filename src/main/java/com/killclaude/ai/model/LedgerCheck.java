package com.killclaude.ai.model;

import java.util.function.Consumer;

/** For the game tests, which live in another package and can't write to a {@link Ledger} themselves. */
public final class LedgerCheck {
    private LedgerCheck() {}

    public static void run(Consumer<String> fail) {
        Ledger ledger = Ledger.pretend();
        Model.Usage usage = new Model.Usage(100, 50, 10, 5);
        ledger.note(true, 0.5, usage, false);
        if (!ledger.runs(9).isEmpty()) fail.accept("a test before the first run counts as a run");
        ledger.begins(7);
        ledger.begins(8);
        ledger.note(true, 1, usage, false);
        ledger.note(true, 0, null, true);
        ledger.note(false, 4, usage, false);
        // The same seed again is another run, but going on with it is not.
        ledger.begins(8);
        ledger.note(true, 2, usage, false);
        ledger.begins(8);
        ledger.goesOn();
        ledger.note(true, 3, usage, false);
        if (!ledger.runs(9).equals(java.util.List.of(1.0, 5.0))) fail.accept("runs " + ledger.runs(9));
        Ledger.Sum sum = ledger.sum(30);
        if (sum.dollars != 10.5 || sum.calls != 6 || sum.failed != 1 || sum.read != 550 || sum.cached != 250 || sum.wrote != 25) fail.accept("counted $" + sum.dollars + ", " + sum.calls + " calls, " + sum.read + " read");
        if (ledger.days(3).size() != 3 || ledger.days(3).getLast() != 10.5) fail.accept("days " + ledger.days(3));
    }
}
