package com.killclaude.utility.stopbutton;

import com.killclaude.utility.UtilityItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;

/** Stop Button (docs/UTILITIES.md). */
public final class StopButtonItem extends UtilityItem {
    public StopButtonItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {}

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        com.killclaude.combat.spell.Spells.interrupt(player);
        return Use.SPENT;
    }
}
