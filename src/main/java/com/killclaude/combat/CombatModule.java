package com.killclaude.combat;

import com.killclaude.combat.core.CombatCore;
import com.killclaude.combat.core.ZoneRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Combat core wiring. OWNER: combat-core agent. Must call {@link Combat#install}. */
public final class CombatModule {
    private CombatModule() {}

    public static void init(IEventBus modBus) {
        CombatCore core = new CombatCore();
        Combat.install(core);
        ZoneRules.register(NeoForge.EVENT_BUS, core);
    }
}
