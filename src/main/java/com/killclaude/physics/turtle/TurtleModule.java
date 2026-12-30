package com.killclaude.physics.turtle;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Wiring of the sand turtle. */
public final class TurtleModule {
    private TurtleModule() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) Turtle.tick(level);
        });
        // The bell rings as any bell does: the click goes on.
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND) Turtle.rung(player.serverLevel(), player, event.getPos());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Turtle.clear());
    }
}
