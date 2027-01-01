package com.killclaude.utility;

import com.killclaude.director.Economy;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;

/** Utility damage grows as enemy health does, so that it stays worth popping late in a run (docs/UTILITIES.md). */
public final class UtilityPower {
    private UtilityPower() {}

    /** A damage number as written for layer 1, as it is now. Outside a run, as written. */
    public static double damage(double base) {
        Run run = RunManager.current();
        return run == null ? base : base * Economy.health(run.difficulty());
    }
}
