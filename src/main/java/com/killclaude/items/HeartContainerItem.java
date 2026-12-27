package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** RMB: two more hearts for the rest of the run, and a full heal (COMBAT §2.10). */
public final class HeartContainerItem extends DescribedItem implements ItemKind.Kinded {
    public HeartContainerItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CombatZones.isCombatZone(player)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            Hearts.addContainer(server);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
