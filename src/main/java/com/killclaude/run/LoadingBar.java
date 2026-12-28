package com.killclaude.run;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

/**
 * At the top of the screen while a world is made: first planned off the server thread, then put down a slice at a time. Nobody knows
 * how far a plan is, so that part fills ever more slowly and never quite gets there. It never goes back.
 */
public final class LoadingBar {
    /** How much of the bar the plan gets, and how fast it gets there each tick. */
    private static final float PLAN = 0.35f, PACE = 0.02f;

    private final ServerBossEvent bar;

    public LoadingBar(Component name) {
        bar = new ServerBossEvent(name, BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(0);
    }

    /** "Loading" and the name of the place. */
    public static LoadingBar of(Component place) {
        return new LoadingBar(Component.translatable("killclaude.loading", place));
    }

    /** Another tick of planning. */
    public void planning() {
        if (bar.getProgress() < PLAN) bar.setProgress(bar.getProgress() + (PLAN - bar.getProgress()) * PACE);
    }

    /** @param share of the blocks that are down, 0 to 1 */
    public void building(double share) {
        bar.setProgress(Math.clamp((float) (PLAN + (1 - PLAN) * share), bar.getProgress(), 1));
    }

    public float progress() {
        return bar.getProgress();
    }

    public void show(ServerPlayer player) {
        bar.addPlayer(player);
    }

    public void hide(ServerPlayer player) {
        bar.removePlayer(player);
    }

    public void hide() {
        bar.removeAllPlayers();
    }
}
