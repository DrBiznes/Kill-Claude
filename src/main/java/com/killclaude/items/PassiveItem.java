package com.killclaude.items;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A {@link Passive} as an item: it does nothing in the hand and works from any inventory slot. */
public final class PassiveItem extends DescribedItem implements ItemKind.Kinded {
    private final Passive passive;

    public PassiveItem(Passive passive) {
        super(new Properties().rarity(passive.tier.rarity()).stacksTo(ItemTuning.PASSIVE_STACK));
        this.passive = passive;
    }

    @Override
    public ItemKind kind() {
        return ItemKind.PASSIVE;
    }

    public Passive passive() {
        return passive;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".stack").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(passive.accessory ? "killclaude.item.accessory" : "killclaude.item.passive")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
