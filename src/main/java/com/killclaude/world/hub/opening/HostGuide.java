package com.killclaude.world.hub.opening;

import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The hub's own Claude, away from the gate for once. */
record HostGuide(ClaudeEntity claude) implements Guide {
    /** @return null while the place is not awake yet */
    static @Nullable Guide at(ServerLevel hub, Vec3 at) {
        ClaudeEntity claude = Hub.hostAt(hub, at, 0);
        return claude == null ? null : new HostGuide(claude);
    }

    @Override
    public boolean here() {
        return claude.isAlive();
    }

    @Override
    public void walk(Vec3 to) {
        claude.walkTo(to);
    }

    @Override
    public Vec3 at() {
        return claude.position();
    }

    @Override
    public void say(Component line, int ticks) {
        claude.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
    }

    @Override
    public void face(ServerPlayer player) {
        claude.getLookControl().setLookAt(player);
    }

    /** At the gate he stays. Anywhere else he goes, and the hub puts him back at the gate. */
    @Override
    public void release() {
        if (claude.position().distanceToSqr(Opening.place(Stop.ALL.getLast())) > 3 * 3) claude.discard();
    }
}
