package com.killclaude.utility.launchpad;

import com.killclaude.utility.UtilityItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;

/** Launch Pad (docs/UTILITIES.md): thrown to where one looks, and only while a fight is on there. {@link LaunchPads} does the rest. */
public final class LaunchPadItem extends UtilityItem {
    public LaunchPadItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        LaunchPads.register();
    }

    @Override
    public boolean thrown() {
        return true;
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        Vec3 at = LaunchPads.aim(player);
        if (at == null) return fail(player, "no_floor");
        if (!LaunchPads.allowed(player.serverLevel(), at)) return fail(player, "no_fight");
        LaunchPads.deploy(player, at);
        return Use.SPENT;
    }

    private static Use fail(ServerPlayer player, String why) {
        player.displayClientMessage(Component.translatable("killclaude.launch_pad." + why), true);
        return Use.FAILED;
    }
}
