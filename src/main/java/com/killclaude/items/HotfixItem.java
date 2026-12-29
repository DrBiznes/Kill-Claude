package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.motion.Motions;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The one healing item (COMBAT §2.9), and a drink: hold the use button as for a vanilla potion, and it heals when the drink is
 * finished. Letting go or changing the slot before that costs nothing. What a drink does is in {@link Hotfix}.
 */
public final class HotfixItem extends DescribedItem implements ItemKind.Kinded, ItemKind.Bound {
    public HotfixItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return ItemTuning.HOTFIX_USE_TICKS;
    }

    /** Both sides decide the same from the stack and the hearts, so the hand never goes up for nothing. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CombatZones.isCombatZone(player)) return InteractionResultHolder.pass(stack);
        String why = Hotfix.of(stack).charges() == 0 ? "killclaude.hotfix.empty" : player.getHealth() >= player.getMaxHealth() ? "killclaude.item.full_health" : null;
        if (why != null) {
            if (player instanceof ServerPlayer server) {
                server.displayClientMessage(Component.translatable(why), true);
                KitFx.sound(server, SoundEvents.DISPENSER_FAIL, 0.5f, 1.4f);
                // A held button asks again every few ticks.
                server.getCooldowns().addCooldown(this, ItemTuning.HOTFIX_COOLDOWN);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        // Minecraft raises the flask only in the drinker's own view. This is what friends see, and they in the view over the shoulder.
        if (player instanceof ServerPlayer server) Motions.play(server, Motions.DRINK, 0);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            Hotfix.use(player, stack);
            // A moment before the next, so a held button is not two drinks.
            player.getCooldowns().addCooldown(this, ItemTuning.HOTFIX_COOLDOWN);
        }
        return stack;
    }

    /** Finished, let go or put away. */
    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int left) {
        if (entity instanceof ServerPlayer player) Motions.stop(player);
    }

    /** A new number of drinks is no new item: the hand stays up, and the drink goes on. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !before.is(after.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Hotfix.State now = Hotfix.of(stack);
        super.appendHoverText(stack, context, lines, flag);
        lines.add(ItemText.line("killclaude.hotfix.card", Hotfix.hearts(now.version()), now.charges(), Hotfix.capacity(now.version()), now.version()).withStyle(ChatFormatting.DARK_AQUA));
    }
}
