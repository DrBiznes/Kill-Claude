package com.killclaude.rooms.content.cache;

/** Entry point for The Cache world's runtime listeners, wired in one line from {@code KillClaude}. */
public final class CacheModule {
    private CacheModule() {}

    public static void init() {
        Tide.init();
        CacheTidePlot.init();
        CacheWalk.init();
    }
}
