package com.killclaude.utility.freetrial;

import com.killclaude.utility.UtilityItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;

/** Free Trial (docs/UTILITIES.md): a Legendary melee weapon or wand in the slot it was in, for 10 s ({@link Loans}). */
public final class FreeTrialItem extends UtilityItem {
    public FreeTrialItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        Loans.init(modBus);
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (Loans.left(player) > 0) {
            player.displayClientMessage(Component.translatable("killclaude.free_trial.already"), true);
            return Use.FAILED;
        }
        if (player.getInventory().getSelected() != stack || Loans.pool().isEmpty()) return Use.FAILED;
        // The stack leaves the slot here; what is left of it rides on the lent weapon.
        Loans.lend(player, stack.getCount() - (player.getAbilities().instabuild ? 0 : 1));
        return Use.SPENT;
    }
}
