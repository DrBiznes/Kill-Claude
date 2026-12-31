package com.killclaude.utility.logicbomb;

import com.killclaude.utility.UtilityItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;

/** Logic Bomb (docs/UTILITIES.md). */
public final class LogicBombItem extends UtilityItem {
    public LogicBombItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {}

    @Override
    public boolean thrown() {
        return true;
    }

    /** RMB sets them off. */
    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        // Not built yet (docs/UTILITIES.md). A stub does nothing and is not used up.
        return Use.FAILED;
    }
}
