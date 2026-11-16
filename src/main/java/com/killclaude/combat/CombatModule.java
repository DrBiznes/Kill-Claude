package com.killclaude.combat;

import net.neoforged.bus.api.IEventBus;

/** Combat core wiring. OWNER: combat-core agent. Must call {@link Combat#install}. */
public final class CombatModule {
    private CombatModule() {}

    public static void init(IEventBus modBus) {
    }
}
