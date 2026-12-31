package com.killclaude.world.shop.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.KcIds;
import com.killclaude.client.hud.ItemLine;
import com.killclaude.rooms.block.RoomBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** What the shop's goods do, as you look at them: the same line and the same card as over a chest. */
public final class ShelfLook {
    private ShelfLook() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, KcIds.id("shelf_line"), (g, delta) -> draw(g)));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || mc.player == null || mc.player.isSpectator()) return;
        ItemStack stack = lookedAt(mc);
        if (stack.isEmpty()) return;
        Component buy = Component.translatable("killclaude.shop.hint", KeyCaps.of(mc.options.keyUse));
        if (mc.options.keyShift.isDown()) ItemLine.card(g, stack, stack.getCount(), buy);
        else ItemLine.draw(g, stack, stack.getCount(), ItemLine.more(buy));
    }

    /** The block only takes the click. What is for sale there is the item that floats in it. */
    private static ItemStack lookedAt(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return ItemStack.EMPTY;
        BlockPos at = hit.getBlockPos();
        if (!mc.level.getBlockState(at).is(RoomBlocks.SHOP_SPOT)) return ItemStack.EMPTY;
        for (Display.ItemDisplay shown : mc.level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at))) {
            Display.ItemDisplay.ItemRenderState state = shown.itemRenderState();
            if (state != null && shown.blockPosition().equals(at)) return state.itemStack();
        }
        return ItemStack.EMPTY;
    }
}
