package com.killclaude.world.shop.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.KcIds;
import com.killclaude.client.hud.ItemLine;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.talk.BubbleLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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

    /** The closest depth at which a dialogue box can sit behind the shelves it overlaps. */
    public static float dialogueDepth(Entity speaker, BubbleLayout.Box dialogue, Camera camera, Font font, float partialTick, float depth) {
        Vec3 forward = new Vec3(camera.getLookVector());
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        // Dialogue draws within twenty blocks and may pull nearly nine blocks toward the camera.
        for (Display shown : speaker.level().getEntitiesOfClass(Display.class, speaker.getBoundingBox().inflate(11))) {
            float halfWide, below, above, behind;
            if (shown instanceof Display.TextDisplay label && label.textRenderState() != null
                    && speaker.level().getBlockState(label.blockPosition().below()).is(RoomBlocks.SHOP_SPOT)) {
                var lines = label.cacheDisplay((text, width) -> {
                    var split = font.split(text, width).stream()
                            .map(row -> new Display.TextDisplay.CachedLine(row, font.width(row))).toList();
                    return new Display.TextDisplay.CachedInfo(split, split.stream().mapToInt(Display.TextDisplay.CachedLine::width).max().orElse(0));
                });
                // The price renderer uses a centered billboard of 0.025 world units per font pixel.
                halfWide = (lines.width() / 2f + 2) * 0.025f;
                below = 0.025f;
                above = (10 * lines.lines().size() + 1) * 0.025f;
                behind = 0.08f;
            } else if (shown instanceof Display.ItemDisplay item && item.itemRenderState() != null
                    && speaker.level().getBlockState(item.blockPosition()).is(RoomBlocks.SHOP_SPOT)) {
                // The stock model stands in one block and may rotate with the viewer.
                halfWide = below = above = behind = 0.75f;
            } else {
                continue;
            }
            Vec3 from = shown.getPosition(partialTick).subtract(camera.getPosition());
            float z = (float) from.dot(forward);
            if (z <= 0.3f || z + behind <= depth) continue;
            float y = (float) from.dot(up);
            BubbleLayout.Box shelf = new BubbleLayout.Box(-(float) from.dot(left) / z, (y - below) / z, halfWide / z, (below + above) / z, 0);
            if (dialogue.meets(shelf)) depth = z + behind;
        }
        return depth;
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
