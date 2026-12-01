package com.killclaude.combat;

/** Service locator for the combat core. */
public final class Combat {
    private Combat() {}

    private static CombatApi api;

    public static CombatApi api() {
        if (api == null) throw new IllegalStateException("Combat core not installed (CombatModule.init must run first)");
        return api;
    }

    public static void install(CombatApi impl) {
        api = impl;
    }
}
