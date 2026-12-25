package com.killclaude.items.tool;

import com.killclaude.KcIds;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The Hookshot (COMBAT §2.7). Hold RMB: fire, reel in and hang on. Let go, or jump, to drop off. */
public final class HookshotItem extends ActionItem {
    /** Blocks a hook bites into. The block itself is {@code killclaude:grapple_anchor}. */
    public static final TagKey<Block> ANCHORS = TagKey.create(Registries.BLOCK, KcIds.id("grapple_anchors"));

    public HookshotItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (!secondary || !ready(player) || HookEntity.live(player) != null) return;
        HookEntity.fire(player);
        player.swing(InteractionHand.MAIN_HAND, true);
        KitFx.sound(player, SoundEvents.CROSSBOW_SHOOT, 0.7f, 1.5f);
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        if (secondary) HookEntity.letGo(player);
    }

    @Override
    public void deselected(ServerPlayer player) {
        HookEntity.letGo(player);
    }

    /** Called when the hook is back. */
    void returned(ServerPlayer player) {
        rechargeCooldown(player, HookMotion.COOLDOWN_TICKS);
    }
}
