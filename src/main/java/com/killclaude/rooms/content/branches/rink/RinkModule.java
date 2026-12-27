package com.killclaude.rooms.content.branches.rink;

/** Entry point for The Rink branch's sliding mechanics and playground runner, wired in one line from {@code KillClaude}. */
public final class RinkModule {
    private RinkModule() {}

    public static void init() {
        IceSliding.init();
        RinkPlay.init();
    }
}
