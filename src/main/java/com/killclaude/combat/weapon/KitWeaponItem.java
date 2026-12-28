package com.killclaude.combat.weapon;

import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemText;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A kit weapon. All behaviour is in the server kit logic; the item only identifies what is held. */
public class KitWeaponItem extends Item implements ItemKind.Kinded {
    public KitWeaponItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.WEAPON;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemText.describe(stack, lines);
    }
}
