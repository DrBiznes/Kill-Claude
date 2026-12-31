package com.killclaude.ranch.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/**
 * The one look of everything that floats at the ranch (docs/RANCH.md §8, docs/HUD_AND_UI.md §2m): a see-through panel that turns to whoever
 * looks, and the outline of something that isn't built yet. A panel is as big on the screen up to eight blocks away, and gone at
 * {@value #GONE}. Walls cover both.
 */
public final class Holo {
    private Holo() {}

    private static final double GONE = 16, FULL = 11, NEAR = 1.2, FAR = 8, CLOSER = 0.9, NEAREST = 0.5;
    /** How far up the screen reaches at one block, with some room to its edge. */
    private static final double SEEN = 0.6;
    private static final float PIXEL = 0.007f;
    private static final int PAD = 5, LINE = 10, ICON = 16;

    /** A thing with a number under it, such as a price. */
    public record Icon(ItemStack stack, String count) {}

    /**
     * What a panel says.
     *
     * @param title  in the display font
     * @param colour the title's
     * @param rows   gray, under it
     * @param icons  in a row at the bottom
     */
    public record Panel(Component title, int colour, List<Component> rows, List<Icon> icons) {
        public static Panel of(Component title) {
            return new Panel(title, Ui.IVORY, List.of(), List.of());
        }

        public Panel coloured(int other) {
            return new Panel(title, other, rows, icons);
        }

        public Panel row(Component row) {
            return new Panel(title, colour, plus(rows, row), icons);
        }

        public Panel icon(ItemStack stack, String count) {
            return new Panel(title, colour, rows, plus(icons, new Icon(stack, count)));
        }

        private static <T> List<T> plus(List<T> list, T one) {
            List<T> next = new ArrayList<>(list);
            next.add(one);
            return List.copyOf(next);
        }
    }

    /** From {@code RenderLevelStageEvent.Stage.AFTER_ENTITIES}: its lower edge hangs over that place in the world. */
    public static void panel(RenderLevelStageEvent event, Vec3 at, Panel panel) {
        Vec3 to = at.subtract(event.getCamera().getPosition());
        if (to.length() >= GONE) return;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        panel(pose, buffers, to.length(), 0, panel);
        pose.popPose();
        buffers.endBatch();
    }

    /**
     * From an entity's renderer: over where the pose is now.
     *
     * @param far  how many blocks from the camera that is
     * @param lift how many blocks over it, up on the screen, if there is room for that
     */
    public static void panel(PoseStack pose, MultiBufferSource buffers, double far, double lift, Panel panel) {
        float seen = Mth.clamp((float) ((GONE - far) / (GONE - FULL)), 0, 1);
        // A font takes less than this for "not see-through at all".
        if (seen < 0.05f) return;
        Font font = Minecraft.getInstance().font;
        List<Component> rows = new ArrayList<>();
        rows.add(Fonts.display(panel.title()));
        panel.rows().forEach(row -> rows.add(Fonts.small(row)));
        int wide = Math.max(rows.stream().mapToInt(font::width).max().orElse(0), panel.icons().size() * (ICON + 4) - 4) + 2 * PAD;
        int high = 2 * PAD - 2 + rows.size() * LINE + (panel.icons().isEmpty() ? 0 : ICON + 5);
        float pixel = PIXEL * (float) Mth.clamp(far, NEAR, FAR);
        pose.pushPose();
        // Nearer to the eye and as much smaller, which looks the same, or the thing it belongs to would stick out through it.
        float share = (float) Math.max(NEAREST, 1 - CLOSER / Math.max(far, 0.01));
        Vector3f from = pose.last().pose().getTranslation(new Vector3f());
        pose.last().pose().translateLocal(from.x * (share - 1), from.y * (share - 1), from.z * (share - 1));
        pose.scale(share, share, share);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // Whoever looks at one at their feet would have it over the edge of the screen: then it lies lower, over its hat.
        pose.translate(0, Math.clamp(far * SEEN - high * pixel, 0, lift), 0);
        pose.scale(pixel, -pixel, pixel);
        pose.translate(-wide / 2f, -high, 0);
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        rect(box, pose, 0, 0, wide, high, 0, fade(Ui.SLATE, 0.62f * seen));
        // A thin line above and a brighter one below, where the light comes from.
        rect(box, pose, 0, 0, wide, 1, 0.2f, fade(Ui.EDGE, 0.5f * seen));
        rect(box, pose, 0, high - 1, wide, high, 0.2f, fade(Ui.CLAY_LIGHT, seen));
        rect(box, pose, wide / 2f - 1, high, wide / 2f + 1, high + 5, 0.2f, fade(Ui.CLAY_LIGHT, 0.5f * seen));
        pose.translate(0, 0, 0.6f);
        int y = PAD;
        for (int i = 0; i < rows.size(); i++) {
            Component row = rows.get(i);
            font.drawInBatch(row, (wide - font.width(row)) / 2f, y, fade(i == 0 ? panel.colour() : Ui.OAT_DARK, seen), false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            y += LINE;
        }
        // Items can't be see-through, so they go before the rest does.
        if (!panel.icons().isEmpty() && seen > 0.6f) {
            Minecraft game = Minecraft.getInstance();
            // Lit from where one looks, as in a menu, whatever way that is.
            if (buffers instanceof MultiBufferSource.BufferSource all) all.endBatch();
            Vector3f light = new Vector3f(0, 0, 1).rotate(game.getEntityRenderDispatcher().cameraOrientation());
            RenderSystem.setShaderLights(light, light);
            float x = (wide - panel.icons().size() * (ICON + 4) + 4) / 2f;
            for (Icon icon : panel.icons()) {
                pose.pushPose();
                pose.translate(x + ICON / 2f, y + ICON / 2f, 0.5f);
                pose.scale(ICON, -ICON, 0.5f);
                Minecraft.getInstance().getItemRenderer().renderStatic(icon.stack(), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
                pose.popPose();
                pose.pushPose();
                pose.translate(0, 0, 1.2f);
                font.drawInBatch(icon.count(), x + ICON - font.width(icon.count()) + 1, y + 9, fade(Ui.IVORY, seen), true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
                pose.popPose();
                x += ICON + 4;
            }
            if (buffers instanceof MultiBufferSource.BufferSource all) all.endBatch();
            if (game.level.effects().constantAmbientLight()) Lighting.setupNetherLevel();
            else Lighting.setupLevel();
        }
        pose.popPose();
    }

    /**
     * What something would look like if it stood there: each box faintly filled, with its edges, slowly brighter and darker.
     *
     * @param boxes in the world. Together they are the shape of the thing
     */
    public static void outline(RenderLevelStageEvent event, Collection<AABB> boxes, int colour) {
        if (boxes.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float breath = 0.75f + 0.25f * Mth.sin(Util.getMillis() / 600f), red = (colour >> 16 & 255) / 255f, green = (colour >> 8 & 255) / 255f, blue = (colour & 255) / 255f;
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (AABB box : boxes) {
            // One at a time: the faces of two would be joined to each other.
            LevelRenderer.addChainedFilledBoxVertices(pose, buffers.getBuffer(RenderType.debugFilledBox()), box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, red, green, blue, 0.16f * breath);
            buffers.endBatch(RenderType.debugFilledBox());
        }
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (AABB box : boxes) LevelRenderer.renderLineBox(pose, lines, box, red, green, blue, 0.8f * breath);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    private static int fade(int colour, float share) {
        return (int) (255 * share) << 24 | colour & 0xFFFFFF;
    }

    private static void rect(VertexConsumer box, PoseStack pose, float x0, float y0, float x1, float y1, float z, int colour) {
        for (float[] p : new float[][] {{x0, y0}, {x0, y1}, {x1, y1}, {x1, y0}}) box.addVertex(pose.last(), p[0], p[1], z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
    }
}
