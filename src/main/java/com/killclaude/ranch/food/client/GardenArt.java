package com.killclaude.ranch.food.client;

import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;

/** What is ripe in the player's own garden and what waits on their table, in their own game only: up to four people walk the same beds, and each has other crops. */
final class GardenArt {
    private GardenArt() {}

    static void init(IEventBus bus) {}

    /** Whether a line is out. */
    static boolean casting() {
        return false;
    }

    /** The line goes out to there, something bites, and it is the player's. */
    static void cast(Vec3 to) {
        PacketDistributor.sendToServer(new Garden.Pick(Ingredient.FISH));
    }
}
