package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.KcIds;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Makes people light for a while. It is never saved with them, and whoever leaves is heavy again on the next tick. */
final class Feather {
    private static final ResourceLocation ID = KcIds.id("ending_feather");

    private final Set<UUID> light = new HashSet<>();

    /** @param weight how much of theirs is left, 0 to 1. From now on it is these players and nobody else */
    void on(Collection<ServerPlayer> players, double weight) {
        this.light.clear();
        for (ServerPlayer player : players) {
            this.light.add(player.getUUID());
            AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
            if (gravity != null) gravity.addOrUpdateTransientModifier(new AttributeModifier(ID, weight - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    void off() {
        this.light.clear();
    }

    void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (this.light.contains(player.getUUID()) && player.level().dimension() == KcIds.RUN) {
                player.resetFallDistance();
                continue;
            }
            AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
            if (gravity != null) gravity.removeModifier(ID);
        }
    }

    void end(MinecraftServer server) {
        off();
        tick(server);
    }
}
