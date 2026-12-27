package com.killclaude.dev;

import com.killclaude.KillClaude;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.TestReporter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/** Writes why a game test failed. The game-test server itself only lists the names, and not until the end. */
public final class GameTestLog implements TestReporter {
    private GameTestLog() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerStartingEvent event) -> {
            if (event.getServer() instanceof GameTestServer) GlobalTestReporter.replaceWith(new GameTestLog());
        });
    }

    @Override
    public void onTestFailed(GameTestInfo test) {
        KillClaude.LOGGER.error("GAME TEST FAILED: {}: {}", test.getTestName(),
                test.getError() == null ? "no reason given" : test.getError().getMessage(), test.getError());
    }

    @Override
    public void onTestSuccess(GameTestInfo test) {}
}
