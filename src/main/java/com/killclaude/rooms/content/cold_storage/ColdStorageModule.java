package com.killclaude.rooms.content.cold_storage;

/** Single entry point for Cold Storage wiring, called once from {@link com.killclaude.KillClaude}. */
public final class ColdStorageModule {
    private ColdStorageModule() {}

    public static void init(net.neoforged.bus.api.IEventBus modBus) {
        PoolBlocks.init(modBus);
        ColdStorageWalk.init();
    }
}
