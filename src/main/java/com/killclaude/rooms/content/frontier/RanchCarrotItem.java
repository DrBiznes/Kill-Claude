package com.killclaude.rooms.content.frontier;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * The carrot's picture. Carrots were an item in a slot until 2026-12-29; now the horse carries them ({@link FrontierHorse#carrots()})
 * and the rider's sprint key feeds it one. What is here is how a game gives and takes them, by the rider.
 */
public class RanchCarrotItem extends Item implements com.killclaude.items.ItemKind.Kinded {
    @Override
    public com.killclaude.items.ItemKind kind() {
        return com.killclaude.items.ItemKind.CONSUMABLE;
    }

    public static final int MOST = FrontierHorse.MOST_CARROTS;

    public RanchCarrotItem(Properties properties) {
        super(properties);
    }

    private static FrontierHorse horse(ServerPlayer player) {
        return player.getVehicle() instanceof FrontierHorse horse ? horse : FrontierWalk.horseOrNull(player);
    }

    /** How many somebody's horse has. */
    public static int count(ServerPlayer player) {
        FrontierHorse horse = horse(player);
        return horse == null ? 0 : horse.carrots();
    }

    /** Up to {@link #MOST}. */
    public static void give(ServerPlayer player, int more) {
        FrontierHorse horse = horse(player);
        if (horse != null) horse.carrots(more);
    }

    public static void take(ServerPlayer player, int fewer) {
        give(player, -fewer);
    }

    /** The sprint key of somebody on a horse. */
    public static boolean spur(ServerPlayer player) {
        return player.getVehicle() instanceof FrontierHorse horse && horse.spur();
    }
}
