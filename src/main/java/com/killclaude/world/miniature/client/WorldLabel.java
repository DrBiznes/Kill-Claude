package com.killclaude.world.miniature.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Worlds;
import com.killclaude.rooms.text.client.FloatingBox;
import com.killclaude.world.miniature.MiniWorld;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/** What hangs over a worktable: an entry as in Minecraft's own list of worlds, with the picture, the name, and what the player at this computer has played. */
final class WorldLabel {
    /** Minecraft's picture for a world that has none. */
    private static final ResourceLocation NO_PICTURE = ResourceLocation.withDefaultNamespace("textures/misc/unknown_server.png");
    /** Over the highest model, in blocks above the ground. It grows upwards. */
    private static final double BOTTOM = 2.45;
    private static final double FADE_FROM = 12, GONE = 15;
    private static final int PICTURE = 32, PAD = 4, GAP = 5, LINE = 11;

    private final Font font;

    WorldLabel(Font font) {
        this.font = font;
    }

    /** @param played null for a world that is still covered */
    void draw(BlockEntity table, MiniWorld world, Worlds.@Nullable World played, PoseStack pose, MultiBufferSource buffers) {
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atLowerCornerWithOffset(table.getBlockPos(), 0.5, BOTTOM, 0.5));
        float alpha = FloatingBox.alpha(far, FADE_FROM, GONE);
        if (alpha == 0) return;
        List<Component> lines = played == null ? List.of(Component.translatable("killclaude.miniature.unknown"))
                : List.of(world.name(), Component.translatable("killclaude.miniature.played", time(played.seconds())), Component.translatable("killclaude.miniature.last", date(played.lastPlayed())));
        int text = 0;
        for (Component line : lines) text = Math.max(text, font.width(line));
        int wide = PAD + PICTURE + GAP + text + PAD + 1, high = PICTURE + PAD * 2, half = (wide + 1) / 2;
        float left = -half + PAD + PICTURE + GAP, first = (high - lines.size() * LINE) / 2f + 1.5f;
        pose.pushPose();
        pose.translate(0.5, BOTTOM, 0.5);
        FloatingBox.draw(pose, buffers, far, half, -high, high, false, alpha, at -> {
            picture(played == null ? NO_PICTURE : world.icon(), at, -half + PAD, PAD, alpha, buffers);
            for (int i = 0; i < lines.size(); i++) FloatingBox.write(font, lines.get(i), left, first + i * LINE, FloatingBox.fade(i == 0 ? Ui.IVORY : Ui.OAT_DARK, alpha), at, buffers);
        });
        pose.popPose();
    }

    private static void picture(ResourceLocation what, Matrix4f at, float x, float y, float alpha, MultiBufferSource buffers) {
        VertexConsumer to = buffers.getBuffer(RenderType.textPolygonOffset(what));
        int white = FloatingBox.fade(0xFFFFFFFF, alpha);
        for (int[] corner : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
            to.addVertex(at, x + corner[0] * PICTURE, y + corner[1] * PICTURE, 0).setColor(white).setUv(corner[0], corner[1]).setLight(LightTexture.FULL_BRIGHT);
        }
    }

    private static Component time(long seconds) {
        if (seconds < 60) return Component.translatable("killclaude.miniature.seconds");
        long minutes = seconds / 60;
        return minutes < 60 ? Component.translatable("killclaude.miniature.minutes", minutes) : Component.translatable("killclaude.miniature.hours", minutes / 60, minutes % 60);
    }

    /** As Minecraft writes it in its list. */
    private static String date(long millis) {
        return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }
}
