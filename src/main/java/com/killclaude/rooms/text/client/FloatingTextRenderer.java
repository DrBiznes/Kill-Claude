package com.killclaude.rooms.text.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.text.FloatingTextEntity;
import com.killclaude.rooms.text.TextModule;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws floating text in a {@link FloatingBox}, or as the bubbles of a {@link ChatBubbles}. */
public final class FloatingTextRenderer implements BlockEntityRenderer<FloatingTextEntity> {
    /** It fades out over the last blocks. */
    private static final double FADE_FROM = 16, GONE = 20;
    /** Its middle, above the bottom of the block. With the block one above the floor this is just over eye level. */
    private static final double MIDDLE = 0.75;
    private static final int LINE = 10, PAD_X = 5, PAD_Y = 4;

    private final Font font;

    private FloatingTextRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(TextModule.ENTITY.get(), FloatingTextRenderer::new));
    }

    @Override
    public void render(FloatingTextEntity text, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atLowerCornerWithOffset(text.getBlockPos(), 0.5, MIDDLE, 0.5));
        float alpha = FloatingBox.alpha(far, FADE_FROM, GONE);
        if (alpha == 0) return;
        if (text.chat()) {
            pose.pushPose();
            pose.translate(0.5, MIDDLE, 0.5);
            ChatBubbles.draw(font, text, pose, buffers, far, alpha);
            pose.popPose();
            return;
        }
        List<Component> lines = text.lines();
        while (!lines.isEmpty() && lines.getLast().getString().isEmpty()) lines.removeLast();
        if (lines.isEmpty()) return;
        int wide = 0;
        for (Component line : lines) wide = Math.max(wide, font.width(line));
        int h = lines.size() * LINE - 1 + PAD_Y * 2, ink = FloatingBox.fade(Ui.IVORY, alpha);
        pose.pushPose();
        pose.translate(0.5, MIDDLE, 0.5);
        FloatingBox.draw(pose, buffers, far, wide / 2 + PAD_X, -h / 2f, h, alpha, at -> {
            for (int i = 0; i < lines.size(); i++) FloatingBox.write(font, lines.get(i), -font.width(lines.get(i)) / 2f, PAD_Y + i * LINE, ink, at, buffers);
        });
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(FloatingTextEntity text) {
        return new AABB(text.getBlockPos()).inflate(3, 2, 3);
    }

    @Override
    public int getViewDistance() {
        return (int) GONE + 2;
    }
}
