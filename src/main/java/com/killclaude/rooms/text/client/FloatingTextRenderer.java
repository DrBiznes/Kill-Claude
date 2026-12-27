package com.killclaude.rooms.text.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.text.FloatingTextEntity;
import com.killclaude.rooms.text.TextModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/** Draws floating text as one of the UI's own boxes (docs/HUD_AND_UI.md §1), turned to whoever looks. Full bright, hidden behind walls. */
public final class FloatingTextRenderer implements BlockEntityRenderer<FloatingTextEntity> {
    /** Blocks per font pixel, close by. */
    private static final float PIXEL = 1 / 48f;
    /** It keeps its size on screen from the first distance on, until it is {@code GROWN} times as big. It fades out over the last two. */
    private static final double GROW_FROM = 7, FADE_FROM = 16, GONE = 20;
    private static final float GROWN = 1.8f;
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
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
        double far = camera.getPosition().distanceTo(Vec3.atLowerCornerWithOffset(text.getBlockPos(), 0.5, MIDDLE, 0.5));
        float alpha = (float) (Mth.clamp((GONE - far) / (GONE - FADE_FROM), 0, 1) * Mth.clamp((far - 0.5) / 0.7, 0, 1));
        // The font draws anything fainter than this at full strength.
        if (alpha < 0.05f) return;
        List<Component> lines = text.lines();
        while (!lines.isEmpty() && lines.getLast().getString().isEmpty()) lines.removeLast();
        if (lines.isEmpty()) return;
        int wide = 0;
        for (Component line : lines) wide = Math.max(wide, font.width(line));
        int w = wide / 2 + PAD_X, h = lines.size() * LINE - 1 + PAD_Y * 2;
        boolean paper = text.paper();

        pose.pushPose();
        pose.translate(0.5, MIDDLE, 0.5);
        pose.mulPose(camera.rotation());
        float scale = PIXEL * Mth.clamp((float) (far / GROW_FROM), 1, GROWN);
        pose.scale(scale, -scale, scale);
        pose.translate(0, -h / 2f, 0);
        Matrix4f at = pose.last().pose();
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        int edge = fade(paper ? Ui.OAT_DARK : Ui.EDGE, alpha), fill = fade(paper ? Ui.IVORY : Ui.SLATE, alpha * 0.92f);
        fill(box, at, -w, 0, w, h, fill);
        fill(box, at, -w - 1, -1, w + 1, 0, edge);
        fill(box, at, -w - 1, h, w + 1, h + 1, edge);
        fill(box, at, -w - 1, 0, -w, h, edge);
        fill(box, at, w, 0, w + 1, h, edge);
        int ink = fade(paper ? Ui.SLATE : Ui.IVORY, alpha);
        for (int i = 0; i < lines.size(); i++) {
            // The offset mode lifts the letters off the box, as vanilla's own text displays do.
            font.drawInBatch(lines.get(i), -font.width(lines.get(i)) / 2f, PAD_Y + i * LINE, ink, false, at, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static int fade(int argb, float alpha) {
        return Math.round((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
    }

    private static void fill(VertexConsumer box, Matrix4f at, float x0, float y0, float x1, float y1, int argb) {
        box.addVertex(at, x0, y0, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x0, y1, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x1, y1, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x1, y0, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public AABB getRenderBoundingBox(FloatingTextEntity text) {
        return new AABB(text.getBlockPos()).inflate(3, 1.5, 3);
    }

    @Override
    public int getViewDistance() {
        return (int) GONE + 2;
    }
}
