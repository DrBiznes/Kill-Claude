package com.killclaude.utility.sudo.client;

import net.neoforged.bus.api.IEventBus;

/** What sudo draws on the client: its countdown ({@link TimerBar}, which the Free Trial's shares). */
public final class SudoClient {
    private SudoClient() {}

    public static void init(IEventBus modBus) {
        TimerBar.init(modBus);
    }
}
