package com.killclaude.combat.arsenal;

import com.killclaude.combat.Combat;
import com.killclaude.combat.Stat;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemText;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An item that owns LMB (primary) and, if {@link #hasSecondary}, RMB while held in the main hand in a
 * combat zone. The client only sends press/release edges; every hook runs on the server thread.
 * Cooldowns are the vanilla item cooldown, so the hotbar shows the sweep.
 */
public abstract class ActionItem extends Item implements ItemKind.Kinded {
    protected ActionItem(Properties properties) {
        super(properties);
    }

    /** Most of them are weapons; what isn't says so. */
    @Override
    public ItemKind kind() {
        return ItemKind.WEAPON;
    }

    /** True when RMB belongs to this item. Otherwise RMB is left to vanilla (an offhand shield raises). */
    public boolean hasSecondary() {
        return false;
    }

    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {}

    /** @param heldTicks how long the button was held */
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {}

    /** Every tick while held. {@code primaryTicks} counts up from 1 while LMB is down, else 0. */
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {}

    /** The player switched away from this item (or left the zone, or died) with a button possibly down. */
    public void deselected(ServerPlayer player) {}

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ItemText.describe(stack, lines);
        // A Legendary's great move, if it has one beside what RMB does at a tap.
        ItemText.add(lines, stack.getDescriptionId() + ".big");
    }

    // --- helpers --------------------------------------------------------------------------------

    protected boolean ready(Player player) {
        return !player.getCooldowns().isOnCooldown(this);
    }

    /** An attack cooldown: shortened by the ATTACK_SPEED stat. */
    protected void attackCooldown(ServerPlayer player, int ticks) {
        double speed = Math.max(0.1, Combat.api().stats(player).get(Stat.ATTACK_SPEED));
        player.getCooldowns().addCooldown(this, Math.max(1, (int) Math.round(ticks / speed)));
    }

    /** A recharge cooldown: shortened by the COOLDOWN_RATE stat. */
    protected void rechargeCooldown(ServerPlayer player, int ticks) {
        // Under sudo a weapon's special starts no recharge.
        if (kind() == ItemKind.WEAPON && com.killclaude.utility.sudo.Sudo.active(player)) return;
        double rate = Math.max(0.1, Combat.api().stats(player).get(Stat.COOLDOWN_RATE));
        player.getCooldowns().addCooldown(this, Math.max(1, (int) Math.round(ticks / rate)));
    }

    /** Uses up one of a stack (scrolls, grenades), except in creative. */
    protected static void consume(ServerPlayer player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }
}
