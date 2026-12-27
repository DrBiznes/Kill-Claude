package com.killclaude.items;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The one healing item (COMBAT §2.9): hold either button for a moment. It is an action item and not something you eat, so you
 * keep your full speed while it works. What it does is in {@link Hotfix}.
 */
public final class HotfixItem extends ActionItem implements ItemKind.Kinded, ItemKind.Bound {
    public HotfixItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (!ready(player)) return;
        String why = Hotfix.of(stack).charges() == 0 ? "killclaude.hotfix.empty" : player.getHealth() >= player.getMaxHealth() ? "killclaude.item.full_health" : null;
        if (why == null) return;
        player.displayClientMessage(Component.translatable(why), true);
        KitFx.sound(player, SoundEvents.DISPENSER_FAIL, 0.5f, 1.4f);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        int held = Math.max(primaryTicks, secondaryTicks);
        if (held == 0 || held > ItemTuning.HOTFIX_USE_TICKS || !ready(player) || Hotfix.of(stack).charges() == 0 || player.getHealth() >= player.getMaxHealth()) return;
        if (held < ItemTuning.HOTFIX_USE_TICKS) {
            // Three rising notes: you hear how far it is without looking.
            if (held % 4 == 1) {
                KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 0.7f, 0.8f + held * 0.06f);
                KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.position().add(0, 1, 0), 4, 0.3, 0);
            }
            return;
        }
        Hotfix.use(player, stack);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.getCooldowns().addCooldown(this, ItemTuning.HOTFIX_COOLDOWN);
    }

    /** A new charge count is no new item: the hand stays up. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Hotfix.State now = Hotfix.of(stack);
        lines.add(Component.translatable("killclaude.hotfix.card", now.version(), Hotfix.hearts(now.version()), now.charges(), Hotfix.capacity(now.version()))
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
