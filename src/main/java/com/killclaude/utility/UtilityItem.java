package com.killclaude.utility;

import com.killclaude.ai.Directors;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemText;
import com.killclaude.stats.Stats;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A utility item: a stack in the hotbar, one used up each time it does its job (docs/UTILITIES.md). */
public abstract class UtilityItem extends ActionItem {
    /** Ticks before the next of the same item. */
    private static final int COOLDOWN = 10;

    /** What a press came to. */
    protected enum Use {
        /** It worked and one is used up. */
        SPENT,
        /** It did something that costs nothing, such as setting off what is already out. */
        FREE,
        /** Nothing to do here. */
        FAILED
    }

    protected UtilityItem(Properties properties) {
        super(properties);
    }

    /** @param secondary RMB, only if {@link #hasSecondary}. Say why on {@link Use#FAILED} if it isn't plain to see. */
    protected abstract Use use(ServerPlayer player, ItemStack stack, boolean secondary);

    /** Whether it is thrown: the crosshair shows it. */
    public boolean thrown() {
        return false;
    }

    @Override
    public ItemKind kind() {
        return ItemKind.UTILITY;
    }

    @Override
    public final void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary && !hasSecondary() || stack.isEmpty()) return;
        // Setting off what is out doesn't wait for the next throw.
        if (!secondary && !ready(player)) return;
        Use came = use(player, stack, secondary);
        if (came == Use.FAILED) {
            KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.6f, 1.4f);
            player.getCooldowns().addCooldown(this, COOLDOWN);
            return;
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        if (came != Use.SPENT) return;
        player.getCooldowns().addCooldown(this, COOLDOWN);
        consume(player, stack);
        noteUse(player);
    }

    /** For the stats and the director: one of these did its job. */
    protected final void noteUse(ServerPlayer player) {
        String id = BuiltInRegistries.ITEM.getKey(this).getPath();
        Stats.utilityUsed(player, id);
        Directors.used(player, id);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemText.describe(stack, lines);
    }
}
