package com.killclaude.utility.pushtoprod;

import com.killclaude.utility.UtilityItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;

/** Push to Prod (docs/UTILITIES.md): marks where one looks. {@link Racks} does the rest. */
public final class PushToProdItem extends UtilityItem {
    public PushToProdItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        Racks.register();
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        Vec3 spot = Racks.aim(player);
        if (spot == null) return fail(player, "no_spot");
        return Racks.mark(player, spot) ? Use.SPENT : fail(player, "no_room");
    }

    private static Use fail(ServerPlayer player, String why) {
        player.displayClientMessage(Component.translatable("killclaude.push_to_prod." + why), true);
        return Use.FAILED;
    }
}
